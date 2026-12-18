package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Truth Final r7 worker "dl" (#4 Smart Download count, #12 Recap top songs). Pure logic, no android.*.
 *
 * #4 root cause (proven from Nv105Dl.sync): the want set is the first count() ids of the chosen source, and every
 * previously Smart-Downloaded (tracked) song outside that set was REMOVED with
 * DownloadService.sendRemoveDownload. So with 8 tracked songs downloaded and a new run wanting 7 other songs
 * (count lowered to 7, source switched, or the source order changed), sync deleted the old 8 and added the new 7:
 * total 8 -> 7, a drop of 1 instead of an increase. Fix: a sync NEVER deletes an existing download. Songs that fall
 * out of the want set are only untracked (Smart Downloads forgets them; they stay in Unduhan until the user deletes
 * them by hand), so downloading more can only keep or raise the total.
 */
public final class Nv158DlPure {
    private Nv158DlPure() {}

    /** Media3 Download.STATE_FAILED (re-download it); every other present state counts as already having the song. */
    public static final int STATE_FAILED = 4;

    public static final class Plan {
        /** Want set in source order (first n unique ids), incl. songs already downloaded/exported. */
        public final List<String> want = new ArrayList<String>();
        /** Want ids that still need a download (not present, or present but FAILED). */
        public final List<String> add = new ArrayList<String>();
        /** Tracked ids outside the want set: forget them, do NOT delete the download. */
        public final List<String> untrack = new ArrayList<String>();
        /** Downloads this sync deletes. Always empty since r7 (#4) — kept explicit so tests pin the invariant. */
        public final List<String> remove = new ArrayList<String>();
    }

    /**
     * @param sourceIds source order (may contain nulls/duplicates)
     * @param haveState id -> Media3 download state for every download in the index/live list
     * @param tracked   ids Smart Downloads downloaded earlier (ad_tracked)
     * @param exported  ids already copied to Music/NovarioN (ad_exp118); only counted when internal
     * @param internal  Alamat Unduhan = Penyimpanan Internal
     * @param n         "Berapa Banyak" target (clamped 1..300 by the caller; <=0 means no want set)
     */
    public static Plan plan(List<String> sourceIds, Map<String, Integer> haveState,
                            Set<String> tracked, Set<String> exported, boolean internal, int n) {
        Plan p = new Plan();
        Set<String> seen = new HashSet<String>();
        if (sourceIds != null && n > 0) {
            for (String id : sourceIds) {
                if (p.want.size() >= n) break;
                if (id == null || id.length() == 0 || !seen.add(id)) continue;
                p.want.add(id);
                if (internal && exported != null && exported.contains(id)) continue; // already in Music/NovarioN: counts, no re-download
                Integer st = haveState == null ? null : haveState.get(id);
                if (st != null && st.intValue() != STATE_FAILED) continue; // queued/downloading/done (own or manual): counts
                p.add.add(id);
            }
        }
        if (tracked != null) {
            Set<String> wantSet = new HashSet<String>(p.want);
            for (String id : tracked) if (id != null && !wantSet.contains(id)) p.untrack.add(id);
        }
        Collections.sort(p.untrack);
        return p;
    }

    /** Total downloaded after the plan runs (existing finished/queued + newly added; nothing is removed). */
    public static int totalAfter(Set<String> haveIds, Plan p) {
        Set<String> all = new LinkedHashSet<String>();
        if (haveIds != null) all.addAll(haveIds);
        if (p != null) { all.addAll(p.add); all.removeAll(p.remove); }
        return all.size();
    }

    // ------------------------------------------------------------------ #12 Recap top songs
    /** One Recap song row for sorting: play count first, then listening time, then title (stable, deterministic). */
    public static final class SongStat {
        public final String id, title;
        public final int plays;
        public final long ms;
        public SongStat(String id, String title, int plays, long ms) {
            this.id = id; this.title = title; this.plays = plays; this.ms = ms;
        }
    }

    /** Most-played first (#12: "lagu favorit" = top/most played this year, not list start / most minutes). */
    public static final Comparator<SongStat> TOP_SONGS = new Comparator<SongStat>() {
        public int compare(SongStat a, SongStat b) {
            if (a.plays != b.plays) return b.plays - a.plays;
            if (a.ms != b.ms) return a.ms < b.ms ? 1 : -1;
            String ta = a.title == null ? "" : a.title, tb = b.title == null ? "" : b.title;
            int c = ta.compareToIgnoreCase(tb);
            if (c != 0) return c;
            String ia = a.id == null ? "" : a.id, ib = b.id == null ? "" : b.id;
            return ia.compareTo(ib);
        }
    };

    /** Sorted copy, truncated to limit (limit <= 0 = all). Input is not modified. */
    public static List<SongStat> topSongs(List<SongStat> in, int limit) {
        List<SongStat> out = new ArrayList<SongStat>();
        if (in != null) for (SongStat s : in) if (s != null && s.id != null) out.add(s);
        Collections.sort(out, TOP_SONGS);
        if (limit > 0 && out.size() > limit) return new ArrayList<SongStat>(out.subList(0, limit));
        return out;
    }
}
