package com.novarion.app.nv;


final class Nv148DiTap {
    private Nv148DiTap() {}
    static final int NONE = 0, EXPAND = 1, COLLAPSE = 2, OPEN_PLAYER = 3;


    static int onTapUp(boolean expanded) { return expanded ? NONE : EXPAND; }


    static int onTapConfirmed(boolean expanded, long sinceExpandMs) {
        if (!expanded) return NONE;
        return Nv146DiPure.tapAction(true, sinceExpandMs) == Nv146DiPure.COLLAPSE ? COLLAPSE : NONE;
    }


    static int onDoubleTap(boolean expanded, long sinceExpandMs) {
        if (!expanded) return EXPAND;
        if (sinceExpandMs >= 0 && sinceExpandMs < Nv146DiPure.GUARD_MS) return NONE;
        return OPEN_PLAYER;
    }
}
