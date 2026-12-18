package com.novarion.app.nv;

/**
 * NovarioN 1.23 r32 pure logic (qa188). No Android classes. Public: cross-package rule.
 *  1 Template Import removed from the UI (Nova cancelled): no entry point may
 *    reference the import dialog; gallery own/other templates + Pengunduh Video stay.
 *  2 DI landscape sizes EQUAL in all 4 positions. Root causes found in r31 photos
 *    (ML landscape): (a) geometry/scale read the app-context DisplayMetrics +
 *    Configuration, which stay portrait while another app is landscape, so
 *    Menempel-di-atas used the portrait 372dp card unshrunk while the other
 *    positions shrank by the 42%-of-height rule; (b) the top panel scaled the
 *    ROOT view AND shrank the window (double shrink / clip, buttons cut);
 *    (c) TopBg measured with getDefaultSize (AT_MOST = full screen width), so
 *    the collapsed top panel stretched almost full width. Fix: real display
 *    size (rotation-aware) everywhere + rebuild on size change, ONE expanded
 *    scale for every position (same cardW, same header allowance, fits the
 *    real screen, no 42% shrink), top window at natural size with root scale.
 *  3 Koran template camera: strong per-scene zoom/pan/tilt/skew (reference
 *    fills the frame, elements cropped at the edges, constant camera move),
 *    lyrics inside the UI elements, export floor 1080 for square templates.
 */
public final class Nv188Pure {
    private Nv188Pure() {}

    // ============================================================ 2: DI sizes
    /** Geometry signature: rebuild the island when any of these change (rotation in another app). */
    public static long diSig(int realW, int realH, int pos, int storedWdp, int storedHdp, boolean follow) {
        long s = realW * 1000003L ^ realH * 9176L ^ pos * 131L ^ storedWdp * 17L ^ storedHdp * 7L;
        return follow ? s ^ 0x5A5AL : s;
    }

    /**
     * THE expanded-card scale for every DI position (Mengambang / Menempel di
     * atas / Menempel di samping / Menyatu di tepi): Ukuran pulau user scale
     * (gentle 0.92..1.12, Nv185Pure.cardScale), capped only so the card plus
     * the top-panel header allowance fits the REAL screen. headerH is the same
     * allowance for all positions, so the visual card size is identical in
     * every position and orientation; buttons are never clipped because the
     * whole card (cardW x cardH) fits inside the window at this scale.
     */
    public static float expScale(float userScale, int cardW, int cardH, int headerH,
                                 int screenW, int screenH, float d) {
        if (cardW <= 0 || cardH <= 0 || screenW <= 0 || screenH <= 0 || d <= 0f) return 1f;
        float fitW = (screenW - 12f * d) / cardW;
        float fitH = (screenH - 12f * d) / Math.max(1, cardH + Math.max(0, headerH));
        float landF = Math.min(1f, Math.min(fitW, fitH));
        float sc = Nv185Pure.cardScale(userScale, landF);
        // hard fit cap (user scale > 1 must not push buttons off screen)
        sc = Math.min(sc, Math.min(fitW, fitH));
        return Math.max(0.40f, sc);
    }

    /** Visual expanded card width px (identical for all positions by construction). */
    public static int expVisualW(int cardW, float scale) {
        return Math.max(1, Math.round(cardW * scale));
    }

    // ============================================================ 3: koran camera
    /**
     * Camera move for a koran scene: {scale, dxFrac, dyFrac, rotDeg, skewX}.
     * Reference feel: the UI fills/crops the frame, camera pushes in or pulls
     * back while panning across the element and tilting slightly (3D editorial),
     * never a static centred card. Deterministic per scene+occurrence; prog is
     * eased so the move is fast at the cut and settles (whip/zoom feel).
     * zoomOn=false (FX off) = gentle 1.06 fill only, no pan/tilt.
     */
    public static float[] cam(int scene, int occ, float prog, boolean zoomOn) {
        float p = Nv186Pure.ease(Math.max(0f, Math.min(1f, prog)));
        if (!zoomOn) return new float[]{1.06f, 0f, 0f, 0f, 0f};
        // {scaleFrom, scaleTo, dxFrom, dxTo, dyFrom, dyTo, rotFrom, rotTo, skew}
        float[] m;
        switch (scene) {
            case Nv186Pure.SC_PLAYER:  m = new float[]{1.22f, 1.46f, -0.05f, 0.04f, -0.03f, 0.03f, -1.6f, 0.8f, 0.035f}; break;
            case Nv186Pure.SC_SEARCH:  m = new float[]{1.58f, 1.28f, 0.03f, -0.02f, 0.10f, -0.02f, 1.2f, -0.6f, -0.03f}; break;
            case Nv186Pure.SC_FILES:   m = new float[]{1.30f, 1.52f, 0.06f, -0.04f, -0.04f, 0.04f, -2.0f, 1.0f, 0.04f}; break;
            case Nv186Pure.SC_CODE:    m = new float[]{1.24f, 1.55f, -0.04f, 0.05f, 0.02f, -0.05f, 1.4f, -0.8f, -0.045f}; break;
            case Nv186Pure.SC_MAPS:    m = new float[]{1.18f, 1.48f, 0.05f, -0.03f, 0.05f, -0.04f, -2.4f, 1.2f, 0.03f}; break;
            case Nv186Pure.SC_QUICK:   m = new float[]{1.42f, 1.24f, -0.03f, 0.03f, -0.06f, 0.02f, 2.0f, -1.0f, -0.035f}; break;
            case Nv186Pure.SC_SOCIAL:  m = new float[]{1.12f, 1.30f, 0.02f, -0.02f, 0.03f, -0.03f, -1.0f, 0.6f, 0.02f}; break;
            case Nv186Pure.SC_NEWS:    m = new float[]{1.38f, 1.10f, -0.02f, 0.01f, 0.06f, -0.01f, 1.8f, -0.4f, -0.025f}; break;
            case Nv186Pure.SC_OUTRO:   m = new float[]{1.05f, 1.00f, 0f, 0f, 0f, 0f, 0f, 0f, 0f}; break; // scOutro pulls back itself
            default: { // extra scenes rotate 4 camera patterns by scene+occurrence
                int k = Math.abs(scene + occ) % 4;
                if (k == 0)      m = new float[]{1.26f, 1.50f, -0.05f, 0.04f, 0.03f, -0.03f, -1.8f, 0.9f, 0.04f};
                else if (k == 1) m = new float[]{1.52f, 1.26f, 0.04f, -0.03f, -0.05f, 0.03f, 1.6f, -0.8f, -0.04f};
                else if (k == 2) m = new float[]{1.20f, 1.44f, 0.06f, -0.05f, -0.02f, 0.05f, -2.2f, 1.1f, 0.03f};
                else             m = new float[]{1.46f, 1.22f, -0.04f, 0.03f, 0.06f, -0.02f, 2.0f, -1.0f, -0.03f};
                break;
            }
        }
        float dir = occ % 2 == 0 ? 1f : -1f;   // variant repeats pan the other way
        return new float[]{
                m[0] + (m[1] - m[0]) * p,
                dir * (m[2] + (m[3] - m[2]) * p),
                m[4] + (m[5] - m[4]) * p,
                dir * (m[6] + (m[7] - m[6]) * p),
                dir * m[8] * (1f - 0.55f * p)};
    }

    /** Stronger whip-pan {dxFrac, streakAlpha} at scene boundaries (440 ms window). */
    public static float[] whip(long[][] plan, long t) {
        long best = Long.MAX_VALUE;
        for (int i = 1; i < plan[0].length; i++) {
            if (plan[2][i] <= plan[1][i]) continue;
            long dt = t - plan[1][i];
            if (Math.abs(dt) < Math.abs(best)) best = dt;
        }
        if (best == Long.MAX_VALUE || Math.abs(best) > 220) return new float[]{0f, 0f};
        float x = best / 220f;
        float dx = 0.17f * (x < 0 ? -Nv186Pure.ease(-x) : Nv186Pure.ease(x));
        float a = 1f - Math.abs(x);
        return new float[]{dx, a * a};
    }

    /**
     * Export fallback floor: a square template chosen at >=1080 must never be
     * silently dropped below 1080x1080 by the encoder fallback ladder (fps /
     * bitrate drop first; below-floor = honest failure, not a 368/720 file).
     * Returns the minimum encoder short side allowed for this export.
     */
    public static int exportFloor(int w, int h) {
        int s = Math.min(w, h);
        boolean square = w > 0 && h > 0 && Math.abs(w - h) <= Math.max(2, s / 50);
        return square && s >= 1080 ? 1080 : 0;
    }
}
