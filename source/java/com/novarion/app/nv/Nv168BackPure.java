package com.novarion.app.nv;

/**
 * NovarioN 1.23 r17 worker A: Back-shrink + Vinyl swipe decision logic (NOTES-168-back.md).
 * Pure, no android.*, no strings, so qa168 can test every state/display size.
 *
 * Why this exists: r14 assumed code order = handler priority, r15 assumed a handler composed
 * after PredictiveBackHandler registers after it, r16 assumed a conditional handler entering
 * on expand registers last. All three were F on the TECNO. Proven from smali: the predictive
 * coroutine is the only cancel->expandSoft path, and completed Back resolves to the
 * last-registered enabled handler in NavigationEventDispatcher's addFirst deque — but which
 * Compose handler that is depends on DisposableEffect/LifecycleStartEffect apply order that
 * cannot be observed from smali. r17 therefore (1) disables the predictive handler in
 * BottomSheet (patch168_back.py) and (2) registers an activity-level OnBackPressedCallback
 * re-registered on every armed rising edge, so it is last-registered by construction.
 */
public final class Nv168BackPure {
    private Nv168BackPure() {}

    /** Callback enabled exactly while its sheet is armed (above the mini anchor). */
    public static boolean enabled(boolean armed) { return armed; }

    /** Re-register (remove+add) only on the armed rising edge: expand, not every recomposition. */
    public static boolean risingEdge(boolean wasArmed, boolean armed) { return armed && !wasArmed; }

    /**
     * At press time the player callback yields to an inner layer that is open right now:
     * the queue sheet (its own callback, registered later, should win — yield is the belt
     * to that braces) or the compose menu sheet. The queue sheet's own callback yields
     * only to the menu. Dialogs/YouTube/editor are separate windows and never reach here.
     */
    public static boolean shouldYield(boolean isQueueSheet, boolean queueArmed, boolean menuVisible) {
        if (menuVisible) return true;
        return !isQueueSheet && queueArmed;
    }

    public static final int ACT_NONE = 0, ACT_COLLAPSE = 1, ACT_YIELD = 2;

    /** What a completed Back does. A cancelled gesture never reaches the callback at all. */
    public static int action(boolean armed, boolean isQueueSheet, boolean queueArmed, boolean menuVisible) {
        if (!armed) return ACT_NONE;                 // mini player: normal navigation
        if (shouldYield(isQueueSheet, queueArmed, menuVisible)) return ACT_YIELD;
        return ACT_COLLAPSE;
    }

    // ------------------------------------------------------------------ Vinyl swipe-down
    /**
     * Overlay offset while dragging/releasing: follow the SHEET's actual offset, never the
     * finger. The sheet is driven by async snapTo coroutines (dispatchRawDelta), so an
     * overlay translated synchronously by finger dy leads the sheet and reveals a strip of
     * the still-expanded original player (the r15/r16 seam). Offset from progress:
     * (1-progress) * travel, travel = (upper-collapsed)dp in px. pxPerDp is the compose
     * density (system density x display-size factor); if unknown, fall back to the view
     * height ratio. Result clamped to [0, heightPx].
     */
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

    /** Follow loop ends when not dragging and the sheet has settled at either anchor. */
    public static boolean followDone(boolean dragging, float progress) {
        if (dragging) return false;
        return progress >= 0.999f || progress <= 0.001f;
    }

    /** Overlay stays opaque while following a drag/release, until the sheet is at mini. */
    public static boolean forceOpaque(boolean dragging, boolean following, float progress) {
        return (dragging || following) && progress > 0.001f;
    }
}
