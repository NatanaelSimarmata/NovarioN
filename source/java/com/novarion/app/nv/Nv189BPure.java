package com.novarion.app.nv;


public final class Nv189BPure {
    private Nv189BPure() {}


    public static float[] videoGeom(float w, float h, float insetT, float insetB, float dp) {
        float d = dp <= 0f ? 1f : dp;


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


    public static float videoAlpha(boolean alive, float sheetProgress, float queueProgress, boolean hasSong) {
        if (!alive || !hasSong || queueProgress > 0.02f) return 0f;
        float a = (sheetProgress - 0.90f) / 0.10f;
        return a < 0f ? 0f : (a > 1f ? 1f : a);
    }


    public static float[] videoFill(float viewW, float viewH, float viewCx, float viewCy,
                                    float screenW, float screenH) {
        if (viewW <= 0f || viewH <= 0f || screenW <= 0f || screenH <= 0f)
            return new float[]{1f, 0f, 0f};
        float s = Math.max(screenW / viewW, screenH / viewH);
        if (s < 1f) s = 1f;
        return new float[]{s, screenW / 2f - viewCx, screenH / 2f - viewCy};
    }


    public static float[] videoContain(float viewW, float viewH, float viewCx, float viewCy,
                                       float screenW, float winTop, float winBottom) {
        if (viewW <= 0f || viewH <= 0f || screenW <= 0f || winBottom <= winTop)
            return new float[]{1f, 0f, 0f};
        float s = Math.min(screenW / viewW, (winBottom - winTop) / viewH);
        return new float[]{s, screenW / 2f - viewCx, (winTop + winBottom) / 2f - viewCy};
    }


    public static boolean followStepSkip(boolean following, boolean dragging, float sheetProgress) {
        return following && !dragging && sheetProgress > 0.02f;
    }

    public static boolean freezeFace(boolean following, boolean dragging) {
        return following && !dragging;
    }


    public static final long SHARE_ARM_MS = 30000L;


    public static boolean shareGuard(long armedAtMs, long nowMs, float sheetProgress, int layout) {
        if (armedAtMs <= 0L || layout == Nv145PlPure.LAYOUT_NONE) return false;
        long age = nowMs - armedAtMs;
        return age >= 0L && age < SHARE_ARM_MS && sheetProgress > 0.9f;
    }


    public static long loopDelay(boolean turbo, boolean overlayShown, long base) {
        if (!turbo) return base;
        return overlayShown ? Math.min(base, 60L) : Math.min(base, 200L);
    }


    public static long lyricsFallbackMs(boolean turbo) { return turbo ? 1500L : 4000L; }


    public static int blurPx(boolean turbo) { return turbo ? 480 : 240; }


    public static int coverPx(boolean turbo) { return turbo ? 1080 : 544; }
}
