package com.novarion.app.nv;

import java.util.Locale;

/**
 * NovarioN 1.12 vc49 (worker pfx): pure, Android-free logic (offline-tested in qa149/pfx).
 *  - player background colour: never transparent (task 2a)
 *  - cover choice for songs without a thumbnail (task 2b)
 *  - "Video" tap watchdog (task 1)
 */
public final class Nv149PfxPure {
    private Nv149PfxPure() {}

    // ================================================================== 2a background
    public static final int FALLBACK_BG = 0xFF0A0B10;   // same dark base as the vinyl overlay (Nv145PlView)

    /**
     * Player sheet background (ARGB). The theme's surface is transparent with the welcome art / gallery photo
     * (Nv105Theme ART / NvBg) -> with no cover the Beranda showed through. Opaque surface stays unchanged.
     */
    public static int bg(int surface, int background, int inverseOnSurface) {
        if ((surface >>> 24) >= 0xF0) return surface;
        if ((surface >>> 24) >= 0x80) return surface | 0xFF000000;
        if ((background >>> 24) >= 0x80) return background | 0xFF000000;
        if ((inverseOnSurface >>> 24) >= 0x80) return inverseOnSurface | 0xFF000000;
        return FALLBACK_BG;
    }

    // ================================================================== 2b covers
    public static boolean noThumb(String t) { return t == null || t.trim().length() == 0; }

    public static boolean isYtId(String s) { return s != null && s.matches("[A-Za-z0-9_-]{11}"); }

    /** YouTube video frame (always exists for a valid id; 4:3 with bars for music videos). */
    public static String ytThumb(String id) { return "https://i.ytimg.com/vi/" + id + "/hqdefault.jpg"; }

    /** YouTube Music art in a size good for the player (w60-h60 -> w544-h544). */
    public static String big(String u) {
        if (u == null) return null;
        return u.replaceAll("=w\\d+-h\\d+", "=w544-h544");
    }

    static String norm(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("\\(.*?\\)|\\[.*?\\]", " ").replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    /**
     * Cover for a song row without thumbnail. Search result (m*) is used when it is the same video or clearly the same
     * song (same normalized title + artist overlap); otherwise a YouTube id falls back to its video frame; else null.
     */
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

    // ================================================================== 1 video watchdog
    public static final int V_WAIT = 0, V_OK = 1, V_FAIL = 2;
    public static final long V_GRACE = 6000, V_MAX = 20000;

    /**
     * State of a pending "Video" tap after dt ms. mode = controller mode is VIDEO, showing = first frame drawn,
     * loading = controller is fetching, eligible = song still has a video (pillVisible).
     */
    public static int watch(long dt, boolean mode, boolean showing, boolean loading, boolean eligible) {
        if (mode && showing) return V_OK;
        if (dt < 1500) return V_WAIT;                 // controller may be (re)starting
        if (!eligible) return V_FAIL;
        if (dt < V_GRACE) return V_WAIT;
        if (mode && loading && dt < V_MAX) return V_WAIT;
        // mode VIDEO, not loading, no frame yet: give the surface 2 s more after the grace, then give up
        if (mode && !loading && dt < V_GRACE + 2000) return V_WAIT;
        return V_FAIL;
    }
}
