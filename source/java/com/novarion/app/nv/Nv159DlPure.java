package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * r8 worker "dl" (#2 Smart Download count still wrong). Pure logic, no android.*.
 *
 * Root cause (r7 code, proven by Nova's video + Nv158DlPure.plan): the want set was the FIRST n ids of the
 * source and every song already downloaded inside that set counted toward n. Nova had 5 downloads, set Smart
 * Download "How Much" to 6 (Liked Songs): 5 of the first 6 liked songs were already downloaded, so sync added
 * only 1 new song and the total showed 6 instead of 5 + 6 = 11. Raising to 7 then 8 added 1 each (total 7, 8),
 * exactly the video. The Perpustakaan counter / Unduhan list were not wrong (both isDownloaded = 1, which the
 * DownloadUtil listener sets for manual and Smart downloads alike); Smart simply never downloaded the other 5.
 *
 * Fix: "How Much" n is the number of Smart-downloaded songs ON TOP of what is already downloaded.
 *  - baseline: ids already downloaded when the run started (manual or an older Smart run), plus manual
 *    downloads seen later. Baseline/manual songs are skipped during selection (never re-downloaded, never
 *    counted toward n, never deleted), so selection continues down the source until n other songs are picked.
 *    Overlap therefore cannot double-count: a song already present is in the total once, as baseline.
 *  - owned: ids this run has Smart-downloaded (persisted across syncs, count changes and the auto-off after
 *    completion). Owned songs present count toward n, so repeated syncs are idempotent and raising n from
 *    6 to 7 adds exactly 1. Lowering n only untracks the excess (r7 rule: never delete); raising it back
 *    re-adopts the still-present owned songs instead of downloading replacements.
 *  - fresh run (user turns Smart on when no run is active): baseline = everything present now, owned = empty,
 *    so enabling with n always adds n new songs: 5 existing + 6 = 11.
 *  - continue run with no saved state (r7 run still on at upgrade): owned = legacy tracked, baseline = the
 *    other present downloads, so an upgrade alone downloads nothing extra.
 * A sync still never deletes a download (remove is always empty).
 */
public final class Nv159DlPure {
    private Nv159DlPure() {}

    /** Media3 Download.STATE_FAILED: not downloaded, may be (re)downloaded by Smart. */
    public static final int STATE_FAILED = 4;

    public static final class Plan {
        /** Smart quota for this sync, source order, size <= n; excludes baseline/manual songs. */
        public final List<String> want = new ArrayList<String>();
        /** Want ids that still need a download (absent, or present but FAILED). */
        public final List<String> add = new ArrayList<String>();
        /** Previously tracked ids outside the want set: forget only, do NOT delete (r7 rule). */
        public final List<String> untrack = new ArrayList<String>();
        /** Downloads this sync deletes. Always empty — kept explicit so tests pin the invariant. */
        public final List<String> remove = new ArrayList<String>();
        /** Baseline set to persist after this sync (pre-existing + manual ids, excluded from the quota). */
        public final Set<String> baseline = new LinkedHashSet<String>();
        /** Owned set to persist after this sync (Smart-downloaded ids of this run). */
        public final Set<String> owned = new LinkedHashSet<String>();
        /** Source ids skipped because already downloaded outside Smart (baseline/manual overlap). */
        public final List<String> skipped = new ArrayList<String>();
    }

    /**
     * @param sourceIds source order (may contain nulls/duplicates)
     * @param haveState id -> Media3 download state for every download in the index/live list
     * @param tracked   legacy tracked ids (ad_ids): the previous want set; only used to seed a continue run
     * @param baseline  persisted baseline ids, or null if no run state was saved
     * @param owned     persisted owned ids, or null if no run state was saved
     * @param exported  ids already copied to Music/NovarioN (ad_exp118); only counted when internal
     * @param internal  Alamat Unduhan = Penyimpanan Internal
     * @param fresh     true = new run: everything present now is baseline, quota starts empty
     * @param n         "Berapa Banyak" quota of Smart songs on top of existing downloads (<=0 = no want)
     */
    public static Plan plan(List<String> sourceIds, Map<String, Integer> haveState, Set<String> tracked,
                            Set<String> baseline, Set<String> owned, Set<String> exported,
                            boolean internal, boolean fresh, int n) {
        Plan p = new Plan();
        Set<String> present = presentIds(haveState, exported, internal);

        if (fresh || baseline == null || owned == null) {
            if (fresh) {
                p.baseline.addAll(present);
            } else {
                // Continue a pre-r8 run: legacy tracked songs are the Smart quota already downloaded,
                // every other present download is manual/baseline. Nothing extra is downloaded.
                if (tracked != null) for (String id : tracked) if (id != null && id.length() > 0) p.owned.add(id);
                for (String id : present) if (!p.owned.contains(id)) p.baseline.add(id);
            }
        } else {
            for (String id : baseline) if (id != null && id.length() > 0) p.baseline.add(id);
            for (String id : owned) if (id != null && id.length() > 0) p.owned.add(id);
        }
        // Manual downloads made after the run started join the baseline: they count in the total once,
        // never toward the Smart quota, and deleting one later must not make Smart re-download it.
        for (String id : present) if (!p.owned.contains(id)) p.baseline.add(id);
        p.baseline.removeAll(p.owned);

        Set<String> seen = new HashSet<String>();
        if (sourceIds != null && n > 0) {
            for (String id : sourceIds) {
                if (id == null || id.length() == 0 || !seen.add(id)) continue;
                if (p.baseline.contains(id)) { p.skipped.add(id); continue; } // already have it: total +0, quota +0
                if (p.want.size() >= n) break;
                p.want.add(id);
                p.owned.add(id);
                if (!present.contains(id)) p.add.add(id); // absent or FAILED: download (again)
            }
        }

        if (tracked != null) {
            Set<String> wantSet = new HashSet<String>(p.want);
            for (String id : tracked) if (id != null && !wantSet.contains(id)) p.untrack.add(id);
            Collections.sort(p.untrack);
        }
        // Prune owned ids that are gone and no longer wanted (user deleted an excess Smart song):
        // keeping them would only grow the set; a wanted-but-gone owned song stays and is re-added above.
        Set<String> wantSet = new HashSet<String>(p.want);
        p.owned.retainAll(union(present, wantSet));
        return p;
    }

    /** Ids that count as downloaded now: present with a non-FAILED state, plus exported when internal. */
    public static Set<String> presentIds(Map<String, Integer> haveState, Set<String> exported, boolean internal) {
        Set<String> out = new LinkedHashSet<String>();
        if (haveState != null) {
            for (Map.Entry<String, Integer> e : haveState.entrySet()) {
                if (e.getKey() == null || e.getKey().length() == 0) continue;
                if (e.getValue() != null && e.getValue().intValue() == STATE_FAILED) continue;
                out.add(e.getKey());
            }
        }
        if (internal && exported != null) {
            for (String id : exported) if (id != null && id.length() > 0) out.add(id);
        }
        return out;
    }

    /** Total downloaded after the plan runs (existing present + newly added; nothing is removed). */
    public static int totalAfter(Set<String> presentIds, Plan p) {
        Set<String> all = new LinkedHashSet<String>();
        if (presentIds != null) all.addAll(presentIds);
        if (p != null) { all.addAll(p.add); all.removeAll(p.remove); }
        return all.size();
    }

    private static Set<String> union(Set<String> a, Set<String> b) {
        Set<String> out = new HashSet<String>(a);
        out.addAll(b);
        return out;
    }
}
