package com.novarion.app.nv;


public final class Nv176PlayerPure {
    private Nv176PlayerPure() {}


    public static String shareText(String id) {
        return "https://music.youtube.com/watch?v=" + (id == null ? "" : id.trim());
    }


    public static String shareSubject(String title, String artist) {
        String t = title == null ? "" : title.trim();
        String a = artist == null ? "" : artist.trim();
        if (t.length() == 0) return a;
        return a.length() == 0 ? t : t + " \u2014 " + a;
    }


    public static boolean shareable(String id) {
        if (id == null) return false;
        String s = id.trim();
        if (s.length() == 0 || s.length() > 64) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c <= ' ' || c == '&' || c == '?' || c == '#' || c == '/') return false;
        }
        return true;
    }


    public static float ambientPillHalfDp() { return 84f; }

    private static final float[] AMBIENT_OFFSETS = {-54f, 0f, 54f};


    public static float[] ambientPillOffsetsDp() { return AMBIENT_OFFSETS; }


    public static float ambientHitDp() { return 26f; }


    public static float arcYAt(float x, float ra) {
        if (ra <= 0f) return 0f;
        float d = ra * ra - x * x;
        return d <= 0f ? 0f : (float) Math.sqrt(d);
    }


    public static boolean coveredByDisc(float x, float y, float ra, float margin) {
        float r = ra + Math.max(0f, margin);
        return x * x + y * y < r * r;
    }


    public static float lyricAnchorY(float panelTop, float panelBottom, float centerX,
                                     float arcRa, float margin, float lineH) {
        float anchor = panelTop + (panelBottom - panelTop) * 0.36f;
        float belowArc = arcYAt(centerX, arcRa) + Math.max(0f, margin);
        if (anchor < belowArc) anchor = belowArc;
        float maxAnchor = panelBottom - Math.max(0f, lineH);
        if (anchor > maxAnchor) anchor = Math.max(panelTop, maxAnchor);
        return anchor;
    }


    public static final long PX_PER_DP_TTL_MS = 1000L;

    public static boolean cacheFresh(long nowMs, long atMs, float value) {
        return value > 0f && atMs > 0L && nowMs - atMs >= 0L && nowMs - atMs < PX_PER_DP_TTL_MS;
    }


    public static float pxPerDp(float systemDensity, float factor) {
        if (systemDensity <= 0f || factor <= 0f) return 0f;
        return systemDensity * factor;
    }


    public static int effView(boolean efisienLocked, int rawView) {


        return efisienLocked ? Nv147PtPure.VIEW_GAMBAR : Nv147PtPure.view(rawView);
    }


    public static long efisienFrameMs(boolean efisien, boolean seeking) {
        return efisien && !seeking ? 500L : 0L;
    }
}
