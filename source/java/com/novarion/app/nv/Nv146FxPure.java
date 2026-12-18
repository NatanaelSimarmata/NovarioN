package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


public final class Nv146FxPure {
    private Nv146FxPure() {}


    public static final long GRACE_MS = 5000;

    public static final long PROBE_WAIT_MS = 4000;

    public static final long PROBE_CARD_MS = 3000;


    public static boolean isResults(String route) { return route != null && route.startsWith("search/"); }


    public static boolean wantCenter(boolean offline, boolean unreachable, boolean loaded, boolean sheetOpen) {
        return (offline || unreachable) && !loaded && !sheetOpen;
    }


    public static boolean needProbe(long now, long since, long lastProbe, boolean probing, boolean loaded, boolean offline, boolean centerShown) {
        if (loaded || probing || offline) return false;
        if (centerShown) return lastProbe < 0 || now - lastProbe >= PROBE_CARD_MS;
        return now - since >= GRACE_MS && (lastProbe < 0 || now - lastProbe >= PROBE_WAIT_MS);
    }


    public static boolean rerun(boolean centerWasShown, boolean offline, boolean probeOkAfterCard, boolean loaded) {
        return centerWasShown && !offline && probeOkAfterCard && !loaded;
    }


    public static int areaBottom(int imePx, int basePx, int gapPx) { return Nv145FxPure.cardBottom(imePx, basePx, gapPx); }


    public static boolean isYtId(String s) { return s != null && s.matches("[A-Za-z0-9_-]{11}"); }

    public static final int KEEP = 0, SEARCH = 1, SKIP = 2;


    public static int plan(String id, boolean isLocal, String title) {
        if (isLocal && id != null && id.length() > 0) return KEEP;
        if (isYtId(id)) return KEEP;
        if (title != null && title.trim().length() > 0) return SEARCH;
        return SKIP;
    }


    public static String query(String title, String artists) {
        String t = title == null ? "" : title.trim(), a = artists == null ? "" : artists.trim();
        return a.length() == 0 ? t : a + " " + t;
    }


    public static List<String> uniq(List<String> ids) { return Nv145FxPure.toAdd(null, ids); }


    public static String favKey(int added, int already) {
        if (added < 0) return "fx146_fail";
        if (added == 0 && already > 0) return "fx146_fav_all";
        if (added == 0) return "fx146_fail";
        return already > 0 ? "fx146_fav_skip" : "fx146_fav_ok";
    }


    public static String name(String suggested) {
        String s = suggested == null ? "" : suggested.trim();
        if (s.length() == 0) return "Impor";
        int dot = s.lastIndexOf('.');
        if (dot > 0) {
            String ext = s.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
            if (ext.equals("m3u") || ext.equals("m3u8") || ext.equals("csv")) s = s.substring(0, dot).trim();
        }
        return s.length() == 0 ? "Impor" : s;
    }


    public static final int PASS = 0, HIDE = 1, START = 2;

    public static final class Gate {
        boolean started;
        public int on(boolean visible, int size) {
            if (!visible) { started = false; return PASS; }
            if (started) return HIDE;
            if (size <= 0) return HIDE;
            started = true;
            return START;
        }

        public void failed() { started = false; }
        public boolean started() { return started; }
    }


    public static int missing(int total, int found) { return Math.max(0, total - found); }


    static Set<String> set(String... s) { Set<String> o = new HashSet<String>(); for (String x : s) o.add(x); return o; }
    static List<String> list(String... s) { List<String> o = new ArrayList<String>(); for (String x : s) o.add(x); return o; }
}
