package com.novarion.app.nv;

/**
 * 1.23 r5 (vc23 fix build 5) worker "yt": pure decisions (no android.*) for
 *  - item 2: phone Back on the YouTube NovarioN watch page = ˅ (mini tab) also on Android 13+ (OnBackInvokedCallback path),
 *    with a guard so one Back press can never be handled twice (key listener + Dialog.onBackPressed);
 *  - item 4: press-and-hold on the playing video = 2× while held, release = the previous speed.
 * Tests: qa156/yt/TestYt156.java.
 */
public final class Nv156YtPure {
    private Nv156YtPure() {}

    /** Two Back callbacks closer than this belong to the same press (only one of them is acted on). */
    public static final long BACK_DEDUPE_MS = 350;

    /** Speed while the video is held. */
    public static final float HOLD = 2f;

    /** True when a Back callback at {@code now} is the duplicate of the one handled at {@code lastAt} (uptime ms; 0 = never). */
    public static boolean backDuplicate(long lastAt, long now) {
        return lastAt > 0 && now >= lastAt && now - lastAt < BACK_DEDUPE_MS;
    }

    /**
     * May a long press start the 2× hold? Only on the full watch-page player (not Shorts/minimal, not the floating mini),
     * while really playing, not during the swipe-down drag, not on the end/error screen, and not when the long press is
     * the second finger-down of a double tap (that one is a ±10 s seek).
     * The live rule (no >1× at the live edge) is decided by the engine (requestSpeed refuses -> no hold, nothing shown).
     */
    public static boolean canHold(boolean minimal, boolean mini, boolean dragging, boolean playing, boolean ended,
                                  boolean errorShown, boolean afterDoubleTap) {
        return !minimal && !mini && !dragging && playing && !ended && !errorShown && !afterDoubleTap;
    }

    /** The long press belongs to a double tap when its finger-down is the double tap's second finger-down. */
    public static boolean afterDoubleTap(long longPressDownTime, long lastDoubleTapDownTime) {
        return lastDoubleTapDownTime > 0 && longPressDownTime == lastDoubleTapDownTime;
    }

    /** Speed to go back to on release: the speed from before the hold (sane fallback 1×). */
    public static float restoreSpeed(float prev) {
        if (Float.isNaN(prev) || prev < 0.1f || prev > 4f) return 1f;
        return prev;
    }

    /** "2×" pill shown only while held AND the engine really runs at 2× (live: auto-reset to 1× at the edge hides it). */
    public static boolean pillVisible(boolean holding, float engineSpeed) {
        return holding && Math.abs(engineSpeed - HOLD) < 0.01f;
    }

    /** Touch actions that end the hold (finger up, gesture cancelled e.g. finger left / parent took over). */
    public static boolean endsHold(int actionMasked) {
        return actionMasked == 1 /* ACTION_UP */ || actionMasked == 3 /* ACTION_CANCEL */;
    }
}
