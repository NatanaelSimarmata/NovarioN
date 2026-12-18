package com.novarion.app.nv;


public final class Nv185Pure {
    private Nv185Pure() {}


    public static int seekProgressFromX(float x, int trackW) {
        if (trackW <= 0 || Float.isNaN(x)) return 0;
        float f = x / (float) trackW;
        if (f < 0f) f = 0f; if (f > 1f) f = 1f;
        return Math.round(f * 1000f);
    }

    public static int seekTargetMs(int progress, int durationMs) {
        if (durationMs <= 0) return 0;
        int p = Math.max(0, Math.min(1000, progress));
        int ms = (int) Math.round(durationMs * (p / 1000.0));
        if (p > 0 && ms <= 0) ms = 1;
        return Math.min(durationMs, ms);
    }

    public static boolean scrubSeekDue(long lastMs, long nowMs) {
        return lastMs <= 0 || nowMs - lastMs >= 150;
    }


    public static final int ST_DL = 0, ST_ANALYSE = 1, ST_GEMINI = 2, ST_PROJECT = 3, ST_DONE = 4;

    public static int[] stageRange(int stage) {
        switch (stage) {
            case ST_DL: return new int[]{0, 40};
            case ST_ANALYSE: return new int[]{40, 65};
            case ST_GEMINI: return new int[]{65, 90};
            case ST_PROJECT: return new int[]{90, 99};
            default: return new int[]{100, 100};
        }
    }

    public static int overallPct(int stage, int subPct) {
        int[] r = stageRange(stage);
        if (subPct < 0) return r[0];
        int s = Math.max(0, Math.min(100, subPct));
        return r[0] + Math.round((r[1] - r[0]) * s / 100f);
    }


    public static float creep(float shown, float target) {
        if (shown >= target) return shown;
        float gap = target - shown;
        float step = Math.max(0.35f, gap * 0.08f);
        return Math.min(target, shown + step);
    }

    public static int creepTarget(int stage) {
        int[] r = stageRange(stage);
        return Math.max(r[0], r[1] - 3);
    }


    public static float cardScale(float userScale, float landFactor) {
        float u = userScale <= 0f || Float.isNaN(userScale) ? 1f
                : Math.max(0.92f, Math.min(1.12f, userScale));
        float l = landFactor <= 0f || landFactor > 1f || Float.isNaN(landFactor) ? 1f : landFactor;
        return u * l;
    }

    public static int mergedHdp() { return 27; }

    public static int expandedWinH(int cardH, float scale, int safetyPx) {
        if (cardH <= 0) return Math.max(1, safetyPx);
        float sc = scale <= 0f || Float.isNaN(scale) ? 1f : scale;
        return Math.round(cardH * sc) + Math.max(0, safetyPx);
    }
}
