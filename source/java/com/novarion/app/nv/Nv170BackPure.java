package com.novarion.app.nv;


public final class Nv170BackPure {
    private Nv170BackPure() {}


    public static final int ACT_YIELD_NAV = 0;
    public static final int ACT_COLLAPSE_SELF = 1;
    public static final int ACT_COLLAPSE_QUEUE = 2;
    public static final int ACT_YIELD_MENU = 3;


    public static int decide(boolean armed, boolean isQueueSheet, boolean queueOpen,
                             boolean menuVisible) {
        if (!armed) return ACT_YIELD_NAV;
        if (menuVisible) return ACT_YIELD_MENU;
        if (isQueueSheet) return queueOpen ? ACT_COLLAPSE_SELF : ACT_YIELD_NAV;
        return queueOpen ? ACT_COLLAPSE_QUEUE : ACT_COLLAPSE_SELF;
    }


    public static boolean shouldReassert(boolean registered, boolean wasArmed, boolean armed,
                                         boolean instanceChanged, long msSinceRegister) {
        if (!registered) return true;
        if (!armed) return false;
        if (!wasArmed) return true;
        if (instanceChanged) return true;
        return msSinceRegister >= 2000L;
    }


    public static final long[] SETTLE_REASSERT_MS = {450L, 1600L};


    public static boolean shouldRetryStalled(float progress, float minProgress, int retriesUsed,
                                             long stallMs, long elapsedMs) {
        return retriesUsed < 3 && elapsedMs >= 300L && stallMs >= 280L
                && progress > 0.02f && minProgress > 0.5f && !Float.isNaN(progress);
    }


    public static boolean shouldSnap(float progress, float minProgress, long elapsedMs,
                                     boolean alreadySnapped) {
        return !alreadySnapped && elapsedMs >= 1600L
                && progress > 0.9f && minProgress > 0.5f;
    }


    public static boolean abortRising(float progress, float minProgress) {
        return minProgress < 0.85f && progress > minProgress + 0.25f;
    }


    public static boolean shouldRetryExpand(float progress, float startProgress, int retriesUsed,
                                            long stallMs, long elapsedMs, boolean dragging) {
        return !dragging && retriesUsed < 2 && elapsedMs >= 300L && stallMs >= 280L
                && progress < 0.9f && progress > startProgress - 0.15f
                && !Float.isNaN(progress);
    }

    public static boolean expandDone(float progress, float startProgress) {
        if (Float.isNaN(progress)) return true;
        return progress >= 0.98f || progress <= startProgress - 0.15f;
    }


    public static boolean followExpired(long startMs, long nowMs, boolean dragging) {
        return !dragging && startMs > 0L && nowMs - startMs > 3000L;
    }
}
