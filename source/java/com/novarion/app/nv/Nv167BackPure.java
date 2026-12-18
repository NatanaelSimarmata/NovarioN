package com.novarion.app.nv;

/**
 * NovarioN 1.23 r16 worker B: Back-shrink registration-order model + Vinyl drag math
 * (NOTES-167-back.md). Pure, no android.*, no strings.
 *
 * Proven r15 defect: registration order is NOT code order. NavigationEventDispatcher
 * addHandler$default does defaultHandlers.addFirst (LIFO: last registered, first enabled
 * wins), and a handler registers when its DisposableEffect first runs — i.e. when it
 * ENTERS composition, not where it sits in the source. The r15 sheet handler was
 * unconditional, so it registered once at mini-player time; BottomSheet's
 * PredictiveBackHandler is conditional (!isCollapsed && !isDismissed), so it entered
 * later, on expand, registered after the r15 handler and always won. Its coroutine is
 * the sticky path: cancelled gesture / mid-gesture removal -> CancellationException ->
 * expandSoft() (sheet re-expands; on the phone the Vinyl overlay alpha follows progress,
 * so the player visibly flips Vinyl <-> original and stays full).
 *
 * r16: the sheet handler itself is conditional on Nv166Back.armed(state), composed after
 * the predictive block. It therefore enters composition on expand — after every handler
 * that already existed (nav, screen, PlayerKt plain, predictive) — and registers last.
 * Content handlers opened later (queue menu, lyrics selection) still register after it
 * and win. At mini it is not composed at all, so Back keeps its navigation meaning.
 */
public final class Nv167BackPure {
    private Nv167BackPure() {}

    public static final int H_NONE = -1, H_NAV = 0, H_PLAYER_PLAIN = 1, H_PREDICTIVE = 2,
            H_SHEET = 3, H_CONTENT = 4, H_SCREEN = 5;

    public static final int OUT_NONE = 0, OUT_COLLAPSE = 1, OUT_EXPAND = 2, OUT_POP = 3,
            OUT_CONTENT = 4;

    /** Last-registered enabled handler wins (addFirst deque, first enabled resolved). */
    public static int resolve(int[] registrationOrder, boolean[] enabledByHandler) {
        int winner = H_NONE;
        for (int h : registrationOrder) {
            if (h >= 0 && h < enabledByHandler.length && enabledByHandler[h]) winner = h;
        }
        return winner;
    }

    /** r15 timeline at full player: sheet handler registered at mini time, predictive on expand. */
    public static int[] r15Order() {
        return new int[]{H_NAV, H_PLAYER_PLAIN, H_SHEET, H_SCREEN, H_PREDICTIVE, H_CONTENT};
    }

    /** r16 timeline at full player: conditional sheet handler enters on expand, after predictive. */
    public static int[] r16Order() {
        return new int[]{H_NAV, H_PLAYER_PLAIN, H_SCREEN, H_PREDICTIVE, H_SHEET, H_CONTENT};
    }

    /** What a resolved handler does with a completed / cancelled Back. */
    public static int outcome(int handler, boolean completed) {
        switch (handler) {
            case H_SHEET:
            case H_PLAYER_PLAIN:
                return completed ? OUT_COLLAPSE : OUT_NONE;   // plain: cancel = nothing, no snap
            case H_PREDICTIVE:
                return completed ? OUT_COLLAPSE : OUT_EXPAND; // collect -> collapse, cancel -> expandSoft
            case H_CONTENT:
                return completed ? OUT_CONTENT : OUT_NONE;
            case H_NAV:
            case H_SCREEN:
                return completed ? OUT_POP : OUT_NONE;
            default:
                return OUT_NONE;
        }
    }

    // ------------------------------------------------------------------ Vinyl swipe-down
    /** Overlay/sheet offset for a downward drag: never above the start, never past the screen. */
    public static float appliedDy(float dy, float heightPx) {
        if (Float.isNaN(dy) || dy < 0f) return 0f;
        if (heightPx > 0f && dy > heightPx) return heightPx;
        return dy;
    }

    /** Incremental px delta to dispatch to the sheet so it tracks the finger exactly. */
    public static float sheetDeltaPx(float prevAppliedDy, float dy, float heightPx) {
        return appliedDy(dy, heightPx) - appliedDy(prevAppliedDy, heightPx);
    }
}
