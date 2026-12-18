package com.novarion.app.nv;

/** NovarioN 1.11 vc48 task 5 (Nova 12:35) — pure gesture decisions for the Dynamic Island (no Android types). */
final class Nv148DiTap {
    private Nv148DiTap() {}
    static final int NONE = 0, EXPAND = 1, COLLAPSE = 2, OPEN_PLAYER = 3;

    /** Finger-up of the first tap: only the collapsed pill reacts at once (expand, no wait — unchanged since vc46). */
    static int onTapUp(boolean expanded) { return expanded ? NONE : EXPAND; }

    /** Single tap confirmed (no 2nd tap within the double-tap window, ~300 ms): expanded card -> collapse,
     *  unless it is the pill tap that just expanded it (guard). */
    static int onTapConfirmed(boolean expanded, long sinceExpandMs) {
        if (!expanded) return NONE;
        return Nv146DiPure.tapAction(true, sinceExpandMs) == Nv146DiPure.COLLAPSE ? COLLAPSE : NONE;
    }

    /** Double tap: collapsed pill -> expand (old behaviour); 2nd tap of the pill's double tap (card only just opened)
     *  -> nothing (unchanged); double tap on an already-open card -> open NovarioN's now-playing screen + collapse. */
    static int onDoubleTap(boolean expanded, long sinceExpandMs) {
        if (!expanded) return EXPAND;
        if (sinceExpandMs >= 0 && sinceExpandMs < Nv146DiPure.GUARD_MS) return NONE;
        return OPEN_PLAYER;
    }
}
