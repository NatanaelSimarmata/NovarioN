package com.novarion.app.nv;


public final class Nv168BackPure {
    private Nv168BackPure() {}


    public static boolean enabled(boolean armed) { return armed; }


    public static boolean risingEdge(boolean wasArmed, boolean armed) { return armed && !wasArmed; }


    public static boolean shouldYield(boolean isQueueSheet, boolean queueArmed, boolean menuVisible) {
        if (menuVisible) return true;
        return !isQueueSheet && queueArmed;
    }

    public static final int ACT_NONE = 0, ACT_COLLAPSE = 1, ACT_YIELD = 2;


    public static int action(boolean armed, boolean isQueueSheet, boolean queueArmed, boolean menuVisible) {
        if (!armed) return ACT_NONE;
        if (shouldYield(isQueueSheet, queueArmed, menuVisible)) return ACT_YIELD;
        return ACT_COLLAPSE;
    }


    public static float sheetOffsetPx(float progress, float travelDp, float pxPerDp, float heightPx) {
        if (Float.isNaN(progress)) return 0f;
        float p = progress < 0f ? 0f : (progress > 1f ? 1f : progress);
        float off;
        if (travelDp > 0f && pxPerDp > 0f) off = (1f - p) * travelDp * pxPerDp;
        else if (heightPx > 0f) off = (1f - p) * heightPx;
        else return 0f;
        if (off < 0f) return 0f;
        if (heightPx > 0f && off > heightPx) return heightPx;
        return off;
    }


    public static boolean followDone(boolean dragging, float progress) {
        if (dragging) return false;
        return progress >= 0.999f || progress <= 0.001f;
    }


    public static boolean forceOpaque(boolean dragging, boolean following, float progress) {
        return (dragging || following) && progress > 0.001f;
    }
}
