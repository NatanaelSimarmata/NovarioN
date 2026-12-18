package com.novarion.app.nv;


public final class Nv279BackPure {
    private Nv279BackPure() {}


    public static final long FOLLOW_MAX_MS = 3000L;

    public static final float FOLLOW_MIN_PROGRESS = 0.02f;

    public static final long BOUNDS_POST_MS = 120L;


    public static boolean followSwallows(boolean following, long sinceMs,
                                         long nowMs, float playerProgress,
                                         boolean dragging) {
        if (!following || playerProgress <= FOLLOW_MIN_PROGRESS) return false;
        if (dragging) return true;
        return sinceMs > 0L && nowMs - sinceMs <= FOLLOW_MAX_MS;
    }


    public static boolean followStale(boolean following, long sinceMs,
                                      long nowMs, float playerProgress,
                                      boolean dragging) {
        return following && !followSwallows(following, sinceMs, nowMs,
                playerProgress, dragging);
    }


    public static boolean wideConsumes(boolean lyricsOpen, boolean landscape,
                                       boolean overlayVisible, float overlayAlpha) {
        return lyricsOpen && !landscape && overlayVisible && overlayAlpha > 0.5f;
    }


    public static boolean boundsPostDue(long lastPostMs, long nowMs, boolean pending) {
        return !pending && nowMs - lastPostMs >= BOUNDS_POST_MS;
    }
}
