package com.novarion.app.nv;


final class Nv146DiPure {
    private Nv146DiPure() {}

    static final int EXPAND = 1, COLLAPSE = 2, IGNORE = 0;


    static final long GUARD_MS = 450;


    static int tapAction(boolean expanded, long sinceExpandMs) {
        if (!expanded) return EXPAND;
        if (sinceExpandMs >= 0 && sinceExpandMs < GUARD_MS) return IGNORE;
        return COLLAPSE;
    }


    static final long FOCUS_GRACE_MS = 400;


    static boolean finishOnFocus(long shownAt, long now, boolean sheetShowing, boolean glinkBusy) {
        if (shownAt == 0) return false;
        if (now - shownAt < FOCUS_GRACE_MS) return false;
        if (sheetShowing || glinkBusy) return false;
        return true;
    }


    static boolean finishOnStop(boolean changingConfig, boolean finishing, boolean voiceDialogPending, boolean glinkBusy) {
        if (changingConfig || finishing) return false;
        if (voiceDialogPending || glinkBusy) return false;
        return true;
    }
}
