package com.novarion.app.nv;


public final class Nv288BackPure {
    private Nv288BackPure() {}


    public static final long STALL_MS_NO_DRAG = 120L;

    public static final long ELAPSED_MS_NO_DRAG = 160L;

    public static final long STALL_MS_DRAG = 280L;
    public static final long ELAPSED_MS_DRAG = 300L;


    public static boolean shouldRetryStalled(float progress, float minProgress,
                                             int retriesUsed, long stallMs,
                                             long elapsedMs, boolean dragging) {
        if (retriesUsed >= 3 || progress <= 0.02f || minProgress <= 0.5f
                || Float.isNaN(progress)) return false;
        if (dragging)
            return stallMs >= STALL_MS_DRAG && elapsedMs >= ELAPSED_MS_DRAG;
        return stallMs >= STALL_MS_NO_DRAG && elapsedMs >= ELAPSED_MS_NO_DRAG;
    }
}
