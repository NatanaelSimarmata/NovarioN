package com.novarion.app.nv;

/**
 * NovarioN 1.23 r33 worker B (tasks 4/12/13/14): pure, Android-free logic,
 * offline-tested in qa189b. (Nv189Pure is worker C's settings pure class.)
 *  - 4  Video view 4C geometry (mockup tasks/video-4c-mockup.webp): fullscreen
 *       video under glass pills / lyric line / centred Piringan|Video pill /
 *       big glass card / progress+times / bottom icons. Px values, dp from caller.
 *  - 12 Back minimise: freeze Face redraw while following the collapse spring.
 *  - 13 Share-to-friend return guard window (stuck menu gate ignored).
 *  - 14 Turbo in-app steps (controller/lyrics/cover quality).
 */
public final class Nv189BPure {
    private Nv189BPure() {}

    // ================================================================== 4: Video 4C layout
    /**
     * Geometry bottom-up from the mockup proportions.
     * {cardTop, cardBottom, pillCy, lyricY, progressCy, bottomCy, cardH, topPillCy}
     * Clamped inside [insetT, h-insetB]; card shrinks on short screens instead
     * of overlapping pill/lyric/top pills.
     */
    public static float[] videoGeom(float w, float h, float insetT, float insetB, float dp) {
        float d = dp <= 0f ? 1f : dp;
        // very short screens (split-screen / 150% on a short phone): shrink the
        // whole bottom block uniformly instead of overlapping pill/lyric/card
        float u = d * clamp((h / d) / 640f, 0.72f, 1f);
        float bottomCy = h - insetB - 30f * u;
        float progressCy = bottomCy - 46f * u;
        float cardBottom = progressCy - 24f * u;
        float cardH = clamp(0.255f * h, 168f * u, 212f * u);
        float maxCardH = cardBottom - (insetT + 150f * u);
        if (cardH > maxCardH) cardH = Math.max(150f * u, maxCardH);
        float cardTop = cardBottom - cardH;
        float pillCy = cardTop - 32f * u;
        float lyricY = pillCy - 46f * u;
        float topPillCy = insetT + 36f * d;
        if (lyricY < topPillCy + 34f * d) lyricY = Math.min(topPillCy + 34f * d, pillCy - 28f * u);
        return new float[]{cardTop, cardBottom, pillCy, lyricY, progressCy, bottomCy, cardH, topPillCy};
    }

    public static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /** Overlay alpha in Video mode: same sheet-progress band as Vinyl (0.90..1.00). */
    public static float videoAlpha(boolean alive, float sheetProgress, float queueProgress, boolean hasSong) {
        if (!alive || !hasSong || queueProgress > 0.02f) return 0f;
        float a = (sheetProgress - 0.90f) / 0.10f;
        return a < 0f ? 0f : (a > 1f ? 1f : a);
    }

    /**
     * Centre-crop fill for the original TextureView: {scale, tx, ty}, pivot =
     * view centre, tx/ty move the centre to the screen centre. Never shrinks
     * the original box; identity when sizes are unknown.
     */
    public static float[] videoFill(float viewW, float viewH, float viewCx, float viewCy,
                                    float screenW, float screenH) {
        if (viewW <= 0f || viewH <= 0f || screenW <= 0f || screenH <= 0f)
            return new float[]{1f, 0f, 0f};
        float s = Math.max(screenW / viewW, screenH / viewH);
        if (s < 1f) s = 1f;
        return new float[]{s, screenW / 2f - viewCx, screenH / 2f - viewCy};
    }

    /**
     * 195 contain-fit for the original TextureView inside the Video window
     * (full width, between the top pills and the lyric line): the WHOLE
     * frame stays visible with correct aspect (no centre-crop cutting
     * letters, no half-height slice). {scale, tx, ty}, pivot = view centre.
     * Identity when sizes are unknown.
     */
    public static float[] videoContain(float viewW, float viewH, float viewCx, float viewCy,
                                       float screenW, float winTop, float winBottom) {
        if (viewW <= 0f || viewH <= 0f || screenW <= 0f || winBottom <= winTop)
            return new float[]{1f, 0f, 0f};
        float s = Math.min(screenW / viewW, (winBottom - winTop) / viewH);
        return new float[]{s, screenW / 2f - viewCx, (winTop + winBottom) / 2f - viewCy};
    }

    // ================================================================== 12: Back minimise freeze
    /**
     * While following a collapse/expand spring (not a finger drag) the Face
     * must not redraw per vsync: full-canvas redraw (blurred-cover bitmap +
     * disc gradients) starved the sheet spring frames on the main thread, so
     * Back felt delayed, then jumped. Frozen hardware-layer translation is
     * compositor-only.
     */
    /** 199 (port 192): while the overlay rides the collapse spring, the
     *  controller step must not bind/invalidate (Now.read + Face redraw
     *  starved the spring = Back delay). Follow loop owns translation. */
    public static boolean followStepSkip(boolean following, boolean dragging, float sheetProgress) {
        return following && !dragging && sheetProgress > 0.02f;
    }

    public static boolean freezeFace(boolean following, boolean dragging) {
        return following && !dragging;
    }

    // ================================================================== 13: share return
    public static final long SHARE_ARM_MS = 30000L;

    /**
     * Share-return guard: armed recently + sheet expanded + real overlay
     * layout wanted. In that window a stuck menuVisible gate must not hide
     * the overlay (menu was dismissed to launch Bagi ke teman; the Piringan
     * tab then showed the full original cover).
     */
    public static boolean shareGuard(long armedAtMs, long nowMs, float sheetProgress, int layout) {
        if (armedAtMs <= 0L || layout == Nv145PlPure.LAYOUT_NONE) return false;
        long age = nowMs - armedAtMs;
        return age >= 0L && age < SHARE_ARM_MS && sheetProgress > 0.9f;
    }

    // ================================================================== 14: Turbo
    /** Controller step delay: Turbo reacts faster. */
    public static long loopDelay(boolean turbo, boolean overlayShown, long base) {
        if (!turbo) return base;
        return overlayShown ? Math.min(base, 60L) : Math.min(base, 200L);
    }

    /** Lyrics fallback wait: Turbo asks sooner. */
    public static long lyricsFallbackMs(boolean turbo) { return turbo ? 1500L : 4000L; }

    /** Blurred-cover bitmap edge: Turbo renders the backdrop sharper. */
    public static int blurPx(boolean turbo) { return turbo ? 480 : 240; }

    /** Cover request edge hint for Nv157Mode.imgUrl. */
    public static int coverPx(boolean turbo) { return turbo ? 1080 : 544; }
}
