package com.novarion.app.nv;

/**
 * NovarioN 1.23 r20 worker A: Vinyl slow-drag jitter + Back minimise delay +
 * remaining lag (NOTES-171-back.md). Pure, no android.*, no strings.
 *
 * Proven Vinyl mechanism (source): Face.onTouchEvent measured the drag with
 * LOCAL coordinates (e.getY() - downY) while the overlay that contains Face
 * is itself translated down by the follow loop to track the sheet. Local y
 * therefore shrinks by exactly the overlay translation: dy_local =
 * dy_finger - translation. The sheet is driven by appliedDy(dy_local), so
 * as the overlay follows the sheet down, the measured dy collapses back
 * towards the touch slop, the next delta drives the sheet back UP, the
 * overlay follows up, local dy jumps down again — a feedback oscillation
 * around the slop point, i.e. the slow-drag vibrate/jitter Nova reports at
 * every display size (translation is in px, size factor only scales it).
 * A fast drag outruns the loop (dy grows faster than the follow frame can
 * cancel it) and the release thresholds still trip, which is why only the
 * slow drag visibly vibrates. The same local-coordinate error fed the
 * VelocityTracker, so release velocity was finger-minus-overlay velocity.
 * Fix: measure drag distance/velocity in RAW (screen) coordinates, which
 * the overlay translation cannot feed back into (the pattern Nv140PlView /
 * Nv137DiView already use for their drags).
 *
 * Proven Back-delay mechanism (source): on a completed Back the sheet
 * spring (collapseSoft, stiffness 400/480) starts immediately, but the
 * Vinyl overlay neither follows it nor re-derives alpha per frame: alpha
 * is sampled by the Nv145Pl controller step, which runs every 120 ms
 * while the overlay is up, and overlayAlpha only fades in the progress
 * band 0.90..1.00. So the overlay sits static and opaque for up to
 * 120 ms, then vanishes revealing a sheet that is already most of the way
 * down (critically damped spring, stiffness 400: ~69% travelled at
 * 120 ms) — perceived as "Back works but with delay, then jump". Fix:
 * a player-sheet collapse starts the existing per-frame follow loop and
 * kicks the controller immediately, so overlay+sheet move together from
 * the next vsync (the drag-release path already worked this way).
 *
 * Remaining lag in this path (source): Nv168Back.touch() runs on every
 * BottomSheet recomposition — armed(state) reads progress in composition,
 * so that is every frame of any sheet animation/drag — and it called
 * setEnabled/remove/addCallback through fresh reflection
 * (Class.getMethod search + invoke) every time, even when nothing
 * changed. Fix: fast path when nothing changed, cached Method objects,
 * setEnabled only on an actual enabled-state change.
 */
public final class Nv171BackPure {
    private Nv171BackPure() {}

    // ------------------------------------------------------------ Vinyl drag
    /** Drag distance from RAW screen coordinates: immune to overlay translation. */
    public static float rawDy(float rawY, float downRawY) { return rawY - downRawY; }

    public static float rawDx(float rawX, float downRawX) { return rawX - downRawX; }

    /**
     * What the r19 local-coordinate measurement saw: finger travel minus the
     * overlay translation that the follow loop applied meanwhile. Kept for
     * the qa171 feedback simulation that proves the oscillation.
     */
    public static float localDy(float fingerDy, float overlayTranslationY) {
        return fingerDy - overlayTranslationY;
    }

    /**
     * Sheet delta still owed to the sheet for this drag: total applied
     * offset for the current finger position minus what was already
     * dispatched. Frame-coalesced dispatch sums these; the total dispatched
     * over a drag always equals appliedDy(final dy), never more.
     */
    public static float owedDelta(float appliedTotal, float dispatchedTotal) {
        return appliedTotal - dispatchedTotal;
    }

    // ------------------------------------------------------------ Back collapse
    /**
     * Start the overlay follow loop + immediate controller step for this
     * collapse: only for the player sheet (queue collapse must not move the
     * player overlay), only while the sheet is visibly up (a collapse issued
     * at mini has nothing to follow), never for NaN progress.
     */
    public static boolean followOnCollapse(boolean isPlayerSheet, float progress) {
        return isPlayerSheet && !Float.isNaN(progress) && progress > 0.02f;
    }

    /**
     * Fraction of travel REMAINING for the collapseSoft spring (critically
     * damped, dampingRatio 1, stiffness k, zero initial velocity):
     * (1 + w t) e^(-w t), w = sqrt(k). Used by qa171 to quantify how far
     * the sheet had already travelled before the r19 120 ms controller
     * step first repainted the overlay.
     */
    public static float springRemaining(float stiffness, long tMs) {
        if (tMs <= 0 || stiffness <= 0f) return 1f;
        double w = Math.sqrt(stiffness);
        double wt = w * (tMs / 1000.0);
        return (float) ((1.0 + wt) * Math.exp(-wt));
    }

    // ------------------------------------------------------------ touch() fast path
    /**
     * Nv168Back.touch() may return immediately when this call changes
     * nothing: same state instance, same armed verdict as last time, the
     * callback is registered on the same activity with the enabled state
     * already applied, and the periodic deque-head re-assert is not due.
     * Any doubt (instance swap, armed flip, activity change, unregistered,
     * enabled unknown, re-assert due) takes the full r19 path, so the
     * determinism guarantees of NOTES-170 are untouched.
     */
    public static boolean touchFastPath(boolean registered, boolean sameInstance,
                                        boolean armed, boolean wasArmed,
                                        int enabledApplied, boolean sameActivity,
                                        long msSinceRegister) {
        if (!registered || !sameInstance || !sameActivity) return false;
        if (armed != wasArmed) return false;
        if (enabledApplied != (armed ? 1 : 0)) return false;
        return msSinceRegister < 2000L;
    }

    /** setEnabled only needs the reflective call when the value changes. */
    public static boolean enabledChangeDue(int enabledApplied, boolean armed) {
        return enabledApplied != (armed ? 1 : 0);
    }
}
