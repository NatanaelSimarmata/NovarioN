package com.novarion.app.nv;

/**
 * NovarioN 1.23 r19 worker A: Back + Vinyl determinism (NOTES-170-back.md).
 * Pure, no android.*, no strings, so qa170 can simulate churn/race timelines.
 *
 * Proven r18 intermittency source: rememberBottomSheetState creates a NEW
 * BottomSheetState instance on every bounds change (display-size factor,
 * system-bar insets on expand/collapse, rotation) while sharing the same
 * Animatable/scope/anchor. r17/r18 keyed the activity Back callback by state
 * instance, so every bounds change while armed leaked another ENABLED callback
 * capturing the stale state into the dispatcher deque; touch() only ever
 * disabled the newest instance's callback. A stale callback that resolved
 * first ate Back silently (ACT_NONE) at mini, or before the player/queue
 * callback at full — depending on churn history, i.e. "kadang-kadang".
 * r19 keys everything by the shared Animatable (one callback per sheet),
 * resolves the latest state instance, never silently consumes a Back it does
 * not act on (yield/redispatch instead), re-asserts deque head position after
 * expand settles, and strengthens verified collapse/expand.
 */
public final class Nv170BackPure {
    private Nv170BackPure() {}

    // ------------------------------------------------------------ press decision
    public static final int ACT_YIELD_NAV = 0;     // not ours: disable self, redispatch
    public static final int ACT_COLLAPSE_SELF = 1;
    public static final int ACT_COLLAPSE_QUEUE = 2; // queue first, directly (no order dependence)
    public static final int ACT_YIELD_MENU = 3;     // menu topmost: yield, queue held back too

    /**
     * What a completed Back does, decided from state at press time. Never a
     * silent consume: a callback that is enabled but whose sheet is not armed
     * (collapsed since touch, closed queue, stale enable) yields by disabling
     * itself and redispatching, so navigation/menu still gets the press.
     * Menu beats queue (menu renders above the queue sheet); a visibly open
     * queue beats the player and is collapsed directly, so queue-first does
     * not depend on callback registration order or enabled timing.
     */
    public static int decide(boolean armed, boolean isQueueSheet, boolean queueOpen,
                             boolean menuVisible) {
        if (!armed) return ACT_YIELD_NAV;
        if (menuVisible) return ACT_YIELD_MENU;
        if (isQueueSheet) return queueOpen ? ACT_COLLAPSE_SELF : ACT_YIELD_NAV;
        return queueOpen ? ACT_COLLAPSE_QUEUE : ACT_COLLAPSE_SELF;
    }

    // ------------------------------------------------------------ callback position
    /**
     * Re-register (remove+add = deque head) when: first registration, armed
     * rising edge (expand), the state instance changed while armed (bounds
     * recreate — content handlers may have registered after us meanwhile), or
     * armed and the last registration is stale (touch-driven, throttled).
     * A disarmed sheet never re-registers: its disabled callback must not
     * churn above the armed sheet's callback.
     */
    public static boolean shouldReassert(boolean registered, boolean wasArmed, boolean armed,
                                         boolean instanceChanged, long msSinceRegister) {
        if (!registered) return true;
        if (!armed) return false;
        if (!wasArmed) return true;
        if (instanceChanged) return true;
        return msSinceRegister >= 2000L;
    }

    /** One-shot settle re-asserts after an expand rising edge (ms delays). */
    public static final long[] SETTLE_REASSERT_MS = {450L, 1600L};

    // ------------------------------------------------------------ verified collapse
    /**
     * Stall retry: the collapse spring was cancelled after the sheet moved
     * partway (progress <= 0.9, so the r18 never-moved retry never fired) and
     * the sheet then sat still. Re-issue while it demonstrably never reached
     * near-mini (min > 0.5: user did not re-expand from mini) and progress has
     * been stable, so a finger holding the sheet mid-drag is not fought
     * (a held sheet that is perfectly still for 280 ms after a Back press is
     * indistinguishable from a cancelled spring; determinism wins, and the
     * retry is a spring the finger can still overpower by moving).
     */
    public static boolean shouldRetryStalled(float progress, float minProgress, int retriesUsed,
                                             long stallMs, long elapsedMs) {
        return retriesUsed < 3 && elapsedMs >= 300L && stallMs >= 280L
                && progress > 0.02f && minProgress > 0.5f && !Float.isNaN(progress);
    }

    /**
     * Snap fallback: three collapse springs in a row never moved the sheet at
     * all (still > 0.9 after 1.6 s). Drive it down by exactly the remaining
     * travel via dispatchRawDelta (snapTo path, anchor already collapsed),
     * then a final collapseSoft settles it on the mini anchor.
     */
    public static boolean shouldSnap(float progress, float minProgress, long elapsedMs,
                                     boolean alreadySnapped) {
        return !alreadySnapped && elapsedMs >= 1600L
                && progress > 0.9f && minProgress > 0.5f;
    }

    /**
     * Abort verification when the sheet is clearly being re-expanded by the
     * user (rose well above its lowest point after genuinely moving down):
     * never fight an intentional expand. Bounds-recreate animateTo targets
     * the collapsed anchor once collapseSoft ran, so a rise is not churn.
     */
    public static boolean abortRising(float progress, float minProgress) {
        return minProgress < 0.85f && progress > minProgress + 0.25f;
    }

    // ------------------------------------------------------------ verified expand (Vinyl partial release)
    /**
     * Re-issue expandSoft when a partial-swipe release spring was cancelled
     * and the sheet stalled below full, unless the user is dragging again or
     * something is collapsing it (progress fell well below the release point,
     * e.g. Back pressed during the spring — never fight that).
     */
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

    // ------------------------------------------------------------ Vinyl follow loop
    /** Follow loop hard deadline: a stuck sheet must not pin the overlay forever. */
    public static boolean followExpired(long startMs, long nowMs, boolean dragging) {
        return !dragging && startMs > 0L && nowMs - startMs > 3000L;
    }
}
