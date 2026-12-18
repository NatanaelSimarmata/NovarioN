package com.novarion.app.nv;

import java.util.Locale;


public final class Nv149PfxPure {
    private Nv149PfxPure() {}


    public static final int FALLBACK_BG = 0xFF0A0B10;


    public static int bg(int surface, int background, int inverseOnSurface) {
        if ((surface >>> 24) >= 0xF0) return surface;
        if ((surface >>> 24) >= 0x80) return surface | 0xFF000000;
        if ((background >>> 24) >= 0x80) return background | 0xFF000000;
        if ((inverseOnSurface >>> 24) >= 0x80) return inverseOnSurface | 0xFF000000;
        return FALLBACK_BG;
    }


    public static boolean noThumb(String t) { return t == null || t.trim().length() == 0; }

    public static boolean isYtId(String s) { return s != null && s.matches("[A-Za-z0-9_-]{11}"); }


    public static String ytThumb(String id) { return "https://i.ytimg.com/vi/" + id + "/hqdefault.jpg"; }


    public static String big(String u) {
        if (u == null) return null;
        return u.replaceAll("=w\\d+-h\\d+", "=w544-h544");
    }

    static String norm(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("\\(.*?\\)|\\[.*?\\]", " ").replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }


    public static String pick(String id, String title, String artist, String mId, String mTitle, String mArtist, String mThumb) {
        if (!noThumb(mThumb)) {
            if (id != null && id.equals(mId)) return big(mThumb);
            String nt = norm(title), na = norm(artist), mt = norm(mTitle), ma = norm(mArtist);
            boolean sameTitle = nt.length() > 0 && nt.equals(mt);
            boolean artistOk = na.length() == 0 || (ma.length() > 0 && (ma.contains(na) || na.contains(ma)));
            if (sameTitle && artistOk) return big(mThumb);
        }
        return isYtId(id) ? ytThumb(id) : null;
    }


    public static final int V_WAIT = 0, V_OK = 1, V_FAIL = 2;
    public static final long V_GRACE = 6000, V_MAX = 20000;


    public static int watch(long dt, boolean mode, boolean showing, boolean loading, boolean eligible) {
        if (mode && showing) return V_OK;
        if (dt < 1500) return V_WAIT;
        if (!eligible) return V_FAIL;
        if (dt < V_GRACE) return V_WAIT;
        if (mode && loading && dt < V_MAX) return V_WAIT;

        if (mode && !loading && dt < V_GRACE + 2000) return V_WAIT;
        return V_FAIL;
    }
}
