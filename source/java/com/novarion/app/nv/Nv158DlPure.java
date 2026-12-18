package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


public final class Nv158DlPure {
    private Nv158DlPure() {}


    public static final int STATE_FAILED = 4;

    public static final class Plan {

        public final List<String> want = new ArrayList<String>();

        public final List<String> add = new ArrayList<String>();

        public final List<String> untrack = new ArrayList<String>();

        public final List<String> remove = new ArrayList<String>();
    }


    public static Plan plan(List<String> sourceIds, Map<String, Integer> haveState,
                            Set<String> tracked, Set<String> exported, boolean internal, int n) {
        Plan p = new Plan();
        Set<String> seen = new HashSet<String>();
        if (sourceIds != null && n > 0) {
            for (String id : sourceIds) {
                if (p.want.size() >= n) break;
                if (id == null || id.length() == 0 || !seen.add(id)) continue;
                p.want.add(id);
                if (internal && exported != null && exported.contains(id)) continue;
                Integer st = haveState == null ? null : haveState.get(id);
                if (st != null && st.intValue() != STATE_FAILED) continue;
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


    public static int totalAfter(Set<String> haveIds, Plan p) {
        Set<String> all = new LinkedHashSet<String>();
        if (haveIds != null) all.addAll(haveIds);
        if (p != null) { all.addAll(p.add); all.removeAll(p.remove); }
        return all.size();
    }


    public static final class SongStat {
        public final String id, title;
        public final int plays;
        public final long ms;
        public SongStat(String id, String title, int plays, long ms) {
            this.id = id; this.title = title; this.plays = plays; this.ms = ms;
        }
    }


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


    public static List<SongStat> topSongs(List<SongStat> in, int limit) {
        List<SongStat> out = new ArrayList<SongStat>();
        if (in != null) for (SongStat s : in) if (s != null && s.id != null) out.add(s);
        Collections.sort(out, TOP_SONGS);
        if (limit > 0 && out.size() > limit) return new ArrayList<SongStat>(out.subList(0, limit));
        return out;
    }
}
