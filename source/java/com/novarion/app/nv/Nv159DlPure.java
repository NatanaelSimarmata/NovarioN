package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


public final class Nv159DlPure {
    private Nv159DlPure() {}


    public static final int STATE_FAILED = 4;

    public static final class Plan {

        public final List<String> want = new ArrayList<String>();

        public final List<String> add = new ArrayList<String>();

        public final List<String> untrack = new ArrayList<String>();

        public final List<String> remove = new ArrayList<String>();

        public final Set<String> baseline = new LinkedHashSet<String>();

        public final Set<String> owned = new LinkedHashSet<String>();

        public final List<String> skipped = new ArrayList<String>();
    }


    public static Plan plan(List<String> sourceIds, Map<String, Integer> haveState, Set<String> tracked,
                            Set<String> baseline, Set<String> owned, Set<String> exported,
                            boolean internal, boolean fresh, int n) {
        Plan p = new Plan();
        Set<String> present = presentIds(haveState, exported, internal);

        if (fresh || baseline == null || owned == null) {
            if (fresh) {
                p.baseline.addAll(present);
            } else {


                if (tracked != null) for (String id : tracked) if (id != null && id.length() > 0) p.owned.add(id);
                for (String id : present) if (!p.owned.contains(id)) p.baseline.add(id);
            }
        } else {
            for (String id : baseline) if (id != null && id.length() > 0) p.baseline.add(id);
            for (String id : owned) if (id != null && id.length() > 0) p.owned.add(id);
        }


        for (String id : present) if (!p.owned.contains(id)) p.baseline.add(id);
        p.baseline.removeAll(p.owned);

        Set<String> seen = new HashSet<String>();
        if (sourceIds != null && n > 0) {
            for (String id : sourceIds) {
                if (id == null || id.length() == 0 || !seen.add(id)) continue;
                if (p.baseline.contains(id)) { p.skipped.add(id); continue; }
                if (p.want.size() >= n) break;
                p.want.add(id);
                p.owned.add(id);
                if (!present.contains(id)) p.add.add(id);
            }
        }

        if (tracked != null) {
            Set<String> wantSet = new HashSet<String>(p.want);
            for (String id : tracked) if (id != null && !wantSet.contains(id)) p.untrack.add(id);
            Collections.sort(p.untrack);
        }


        Set<String> wantSet = new HashSet<String>(p.want);
        p.owned.retainAll(union(present, wantSet));
        return p;
    }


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
