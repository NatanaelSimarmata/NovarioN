package com.novarion.app.nv;

/**
 * NovarioN 1.09 vc46 (worker di) — pure decisions for the Dynamic Island tap + the floating AI panel activity.
 * No Android types, so qa146/di can test it on the VM.
 */
final class Nv146DiPure {
    private Nv146DiPure() {}

    static final int EXPAND = 1, COLLAPSE = 2, IGNORE = 0;

    /** Taps on the card closer than this to the expand are the 2nd tap of a double tap (or a bounce) -> ignored. */
    static final long GUARD_MS = 450;

    /**
     * One finger-up tap (GestureDetector.onSingleTapUp, no double-tap wait).
     * collapsed -> EXPAND at once; expanded -> COLLAPSE unless it came within GUARD_MS of the expand.
     */
    static int tapAction(boolean expanded, long sinceExpandMs) {
        if (!expanded) return EXPAND;
        if (sinceExpandMs >= 0 && sinceExpandMs < GUARD_MS) return IGNORE;
        return COLLAPSE;
    }

    /** Focus events this soon after showing the panel are the activity's own first focus (before the dialog takes it). */
    static final long FOCUS_GRACE_MS = 400;

    /**
     * Should the transparent panel activity finish now?
     * shownAt == 0 -> panel not shown yet (never finish on early focus); a showing AI sheet / guest card keeps it;
     * a Google-link start in progress (Nv113Glink.opening) waits until the browser was launched.
     */
    static boolean finishOnFocus(long shownAt, long now, boolean sheetShowing, boolean glinkBusy) {
        if (shownAt == 0) return false;
        if (now - shownAt < FOCUS_GRACE_MS) return false;
        if (sheetShowing || glinkBusy) return false;
        return true;
    }

    /**
     * onStop of the panel activity (user pressed Home / switched app): finish so nothing is left behind,
     * except during a configuration change, while the system voice dialog is pending, or while Google link is opening.
     */
    static boolean finishOnStop(boolean changingConfig, boolean finishing, boolean voiceDialogPending, boolean glinkBusy) {
        if (changingConfig || finishing) return false;
        if (voiceDialogPending || glinkBusy) return false;
        return true;
    }
}
