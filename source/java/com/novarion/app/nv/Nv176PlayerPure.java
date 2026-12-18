package com.novarion.app.nv;

/**
 * NovarioN 1.23 r22 worker B (tasks 6-9): pure, Android-free logic for the player/menu/vinyl
 * changes, offline-tested in qa176.
 *  - "Bagi ke teman" share payload (direct Nv113Share launch, no share sheet)
 *  - Vinyl heart/headset/ambient pill geometry
 *  - Vinyl lyrics panel must not cover the spinning disc / progress arc: the panel is
 *    clipped outside the arc circle and the current line anchors below the arc
 *  - Back/collapse density cache freshness (r21 density hook made sheetOffsetPx re-read
 *    SharedPreferences several times per follow frame; the factor is cached instead)
 *  - Efisien player view: locked to Piringan (Audio tab removed), lightweight redraw rate
 */
public final class Nv176PlayerPure {
    private Nv176PlayerPure() {}

    // ================================================================== Bagi ke teman (task 7)
    /** YouTube Music link handed to Nv113Share as EXTRA_TEXT (its videoId regex reads v=). */
    public static String shareText(String id) {
        return "https://music.youtube.com/watch?v=" + (id == null ? "" : id.trim());
    }

    /** EXTRA_SUBJECT: "Title — Artist" (Nv113Share uses it as the title fallback). */
    public static String shareSubject(String title, String artist) {
        String t = title == null ? "" : title.trim();
        String a = artist == null ? "" : artist.trim();
        if (t.length() == 0) return a;
        return a.length() == 0 ? t : t + " \u2014 " + a;
    }

    /** A shareable song id (non-empty, no whitespace/control that would break the link). */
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

    // ================================================================== Vinyl ambient pill (task 8)
    /** Half-width (dp) of the heart | headset | ambient pill (was 62 for two icons). */
    public static float ambientPillHalfDp() { return 84f; }

    private static final float[] AMBIENT_OFFSETS = {-54f, 0f, 54f};

    /** Icon centre offsets (dp) from the pill centre: heart, headset, ambient (moon). Do not mutate. */
    public static float[] ambientPillOffsetsDp() { return AMBIENT_OFFSETS; }

    /** Hit radius (dp) per icon: neighbours must not overlap (spacing 54dp). */
    public static float ambientHitDp() { return 26f; }

    // ================================================================== Vinyl lyrics vs disc/arc (task 8)
    /** Y of the progress-arc circle (centre 0,0, radius ra) at x; 0 outside the circle. */
    public static float arcYAt(float x, float ra) {
        if (ra <= 0f) return 0f;
        float d = ra * ra - x * x;
        return d <= 0f ? 0f : (float) Math.sqrt(d);
    }

    /** Is point (x,y) inside the disc+arc circle (plus margin)? The lyrics panel is clipped out of it. */
    public static boolean coveredByDisc(float x, float y, float ra, float margin) {
        float r = ra + Math.max(0f, margin);
        return x * x + y * y < r * r;
    }

    /**
     * Anchor Y for the current lyric line in the Vinyl panel: the usual 36% anchor, pushed
     * below the arc at the panel centre (+ margin) so the sung line is never under the disc,
     * but never past the panel bottom minus one line.
     */
    public static float lyricAnchorY(float panelTop, float panelBottom, float centerX,
                                     float arcRa, float margin, float lineH) {
        float anchor = panelTop + (panelBottom - panelTop) * 0.36f;
        float belowArc = arcYAt(centerX, arcRa) + Math.max(0f, margin);
        if (anchor < belowArc) anchor = belowArc;
        float maxAnchor = panelBottom - Math.max(0f, lineH);
        if (anchor > maxAnchor) anchor = Math.max(panelTop, maxAnchor);
        return anchor;
    }

    // ================================================================== Back density cache (task 6)
    /** Cache TTL for the collapse px-per-dp factor: refreshed by the controller step, not per frame. */
    public static final long PX_PER_DP_TTL_MS = 1000L;

    public static boolean cacheFresh(long nowMs, long atMs, float value) {
        return value > 0f && atMs > 0L && nowMs - atMs >= 0L && nowMs - atMs < PX_PER_DP_TTL_MS;
    }

    /** Compose px per dp = system density x display-size/density factor; 0 when unknown. */
    public static float pxPerDp(float systemDensity, float factor) {
        if (systemDensity <= 0f || factor <= 0f) return 0f;
        return systemDensity * factor;
    }

    // ================================================================== Efisien view (task 8)
    /**
     * Effective pill view with the Audio tab removed: the only non-video view is Piringan.
     * A legacy saved Audio choice (pt147_view=0) maps to Piringan; Efisien is locked to
     * Piringan too (no pill, no Video — the controller is forced back to audio by Nv159Set,
     * which only stops the video surface, the Vinyl overlay stays).
     */
    public static int effView(boolean efisienLocked, int rawView) {
        // 212 (Nova 15:45): Efisien layer = Clasic only, Kartu/Piringan locked
        // (saved pt147_view kept untouched, restored on leaving Efisien).
        return efisienLocked ? Nv147PtPure.VIEW_GAMBAR : Nv147PtPure.view(rawView);
    }

    /** Vinyl redraw delay in Efisien (static disc, 4 fps progress/lyrics); 0 = per-vsync. */
    public static long efisienFrameMs(boolean efisien, boolean seeking) {
        return efisien && !seeking ? 500L : 0L;   // 214: 2 fps redraw Efisien
    }
}
