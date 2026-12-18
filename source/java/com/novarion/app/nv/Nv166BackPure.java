package com.novarion.app.nv;

/**
 * NovarioN 1.23 r15 worker C: phone Back shrinks the full player to mini (NOTES-166-back.md).
 * Pure gate + handler-resolution model, no android.* so qa166 can test every display size/state.
 *
 * Proven r14 defects this replaces:
 *  - Registration order was the opposite of the r7/r14 notes: PlayerKt's plain BackHandler is
 *    composed BEFORE BottomSheet() (Player.kt line 766 vs the BottomSheet call at the end of
 *    BottomSheetPlayer), and NavigationEventDispatcher.addHandler uses addFirst (LIFO), so the
 *    BottomSheet PredictiveBackHandler always won while composed+enabled. Widening the plain
 *    handler's gate (r14) therefore changed nothing in the settled state; the predictive
 *    coroutine (collect -> collapseSoft, CancellationException -> expandSoft) was the sole path.
 *  - The r14 adjusting-window fallback called BottomSheetState.getValue_D9Ej5fM() (underscore),
 *    but the real method is getValue-D9Ej5fM() (dash, Kotlin name mangling): NoSuchMethodError,
 *    swallowed by the catch-all, fallback always false.
 *
 * r15: patch166_back.py inserts ONE plain BackHandler inside BottomSheet() right after the
 * PredictiveBackHandler block and before the sheet content is composed. Registration order is
 * then: nav/home < PlayerKt plain < predictive < THIS handler < sheet content (queue menu /
 * lyrics-selection handlers inside the content still win). Dialogs, menu sheets, the YouTube
 * watch page and the editor are separate windows/dispatchers and are untouched. A completed
 * Back (button, or predictive gesture released past the system threshold) runs collapseSoft()
 * directly; a cancelled gesture runs nothing (sheet stays full, no expandSoft snap-back).
 */
public final class Nv166BackPure {
    private Nv166BackPure() {}

    /**
     * Armed whenever the sheet is visibly above its collapsed (mini) anchor, at every display
     * size: progress is a dp ratio (density cancels), and the raw value/bounds fallback sees
     * through the "adjusting" window where progress is forced to 0. Overshoot above the
     * expanded bound (bounds shrank under a settled value, r18) still arms. Fully
     * collapsed/dismissed, NaN and degenerate bounds never arm, so Back on the mini
     * player keeps its normal meaning.
     */
    public static boolean armed(float progress, float valueDp, float collapsedDp, float upperDp) {
        // r18-169: NO upper cap, but a near-mini floor. When the display-size factor
        // grows, sheet bounds (dp) shrink and the animatable value is still in old dp:
        // value > upper+2 and progress > 1 at a visibly full player — the old caps
        // disarmed every Back layer exactly then (85% worked, 100/125/150 broken).
        // Conversely a visibly closed sheet (mini player / queue) can sit a few dp
        // above its new collapsed bound, progress in (0.001, 0.02]: that must NOT arm,
        // or Back at mini / Back with queue closed is eaten invisibly. The adjusting
        // window (progress forced to 0, value still up) arms via the value fallback.
        if (progress > 0.02f) return true;
        if (progress > 0.001f) return false;
        // Adjusting window: a visibly closed sheet (anchor collapsed) also sits here
        // after a size increase, value a few dp above the new collapsed bound — only
        // arm when the value is genuinely up (>10% of travel), not that offset.
        return upperDp > collapsedDp
                && valueDp > collapsedDp + 0.10f * (upperDp - collapsedDp);
    }

    // Handler-resolution model for qa166: indices into a registration-order list, LIFO wins.
    public static final int H_NONE = -1, H_NAV = 0, H_PLAYER_PLAIN = 1, H_PREDICTIVE = 2,
            H_SHEET166 = 3, H_CONTENT = 4;

    /** Which handler a completed Back reaches, given which are enabled (r15 order). */
    public static int resolve(boolean nav, boolean playerPlain, boolean predictive,
                              boolean sheet166, boolean content) {
        if (content) return H_CONTENT;          // queue menu / lyrics selection inside content
        if (sheet166) return H_SHEET166;        // r15 authoritative shrink
        if (predictive) return H_PREDICTIVE;
        if (playerPlain) return H_PLAYER_PLAIN;
        if (nav) return H_NAV;
        return H_NONE;
    }
}
