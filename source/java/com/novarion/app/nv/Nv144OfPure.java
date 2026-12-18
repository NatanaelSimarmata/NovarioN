package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;


public final class Nv144OfPure {
    private Nv144OfPure() {}


    public static String routeOf(String destToString) {
        if (destToString == null) return null;
        int i = destToString.indexOf(" route=");
        if (i < 0) return null;
        String r = destToString.substring(i + 7);
        int l = r.indexOf(" label=");
        if (l >= 0) r = r.substring(0, l);
        r = r.trim();
        return r.length() == 0 ? null : r;
    }

    static final String[] EXACT = {"search_input", "spotify", "mood_and_genres", "listen_together"};
    static final String[] PREFIX = {"search/", "browse/", "youtube_browse/", "online_playlist/", "mood_and_genres/", "spotify/"};


    public static boolean onlineOnly(String route) {
        if (route == null) return false;
        for (String e : EXACT) if (e.equals(route)) return true;
        for (String p : PREFIX) if (route.startsWith(p)) return true;
        return false;
    }


    public static boolean isHome(String route) { return "home".equals(route); }


    public static final int HIDDEN = 0, OFFLINE = 1, BACK = 2;
    public static final long OFF_DELAY = 1500;
    public static final long BACK_MS = 2500;


    public static final class Ind {
        boolean online = true;
        long offSince = -1;
        boolean shown;
        long backUntil = -1;


        public void net(boolean on, long now) {
            if (on == online) return;
            online = on;
            if (!on) { offSince = now; shown = false; backUntil = -1; }
            else {
                if (shown) backUntil = now + BACK_MS;
                offSince = -1; shown = false;
            }
        }

        public int mode(long now) {
            if (!online) {
                if (offSince >= 0 && now - offSince >= OFF_DELAY) { shown = true; return OFFLINE; }
                return HIDDEN;
            }
            if (backUntil >= 0 && now < backUntil) return BACK;
            backUntil = -1;
            return HIDDEN;
        }


        public boolean confirmedOffline(long now) { return mode(now) == OFFLINE; }
    }


    public static boolean cardWanted(boolean offline, String route, String entryId, String dismissedEntry, boolean sheetOpen) {
        if (!offline || sheetOpen) return false;
        if (!onlineOnly(route)) return false;
        return entryId == null || !entryId.equals(dismissedEntry);
    }


    public static boolean pillWanted(int mode, boolean sheetOpen, boolean cardShown) {
        if (mode == HIDDEN || sheetOpen) return false;
        return !(mode == OFFLINE && cardShown);
    }


    public static <T> List<T> head(List<T> l, int n) {
        List<T> o = new ArrayList<T>();
        if (l == null) return o;
        for (int i = 0; i < l.size() && i < n; i++) o.add(l.get(i));
        return o;
    }


    public static List<String> completeOnly(List<String> ids, java.util.Set<String> done) {
        List<String> o = new ArrayList<String>();
        if (ids == null) return o;
        for (String id : ids) if (id != null && (done == null || done.contains(id))) o.add(id);
        return o;
    }
}
