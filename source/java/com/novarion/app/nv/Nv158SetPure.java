package com.novarion.app.nv;

/**
 * NovarioN Truth Final r7 (worker set) — pure logic (no android.*):
 *  #8 Mode Efisien locks: Display Size forced 100 % (r13 label; same look as the old 125 % lock), Waves off, Dynamic Island off; the pre-Efisien
 *     state is remembered and restored when leaving Efisien (Netral or Turbo).
 *  #9 Back shrink: player Back handler enabled by sheet progress, not exact expanded-anchor equality.
 *  #15 report mail subject/body assembly (strings passed in, already localised).
 */
public final class Nv158SetPure {
    private Nv158SetPure() {}

    /** r13: Efisien locks new 100 % — the same actual look the old 125 % lock forced (NOTES-164). */
    public static final int EFISIEN_SIZE = 100;

    // ------------------------------------------------------------------ #8 transitions
    public static final int ACT_NONE = 0, ACT_SAVE_AND_FORCE = 1, ACT_RESTORE = 2, ACT_FORCE_ONLY = 3;

    /**
     * What a mode change must do to {Display Size, Waves, Dynamic Island}.
     * Entering Efisien from another mode: snapshot current state, then force.
     * Leaving Efisien (to Netral OR Turbo): restore the snapshot (Turbo = max performance, features back).
     * Already Efisien at app start (r6 user / restart): snapshot first if none stored, else just re-force.
     */
    public static int transition(int oldMode, int newMode, boolean hasSnapshot) {
        int o = Nv157SetPure.modeOrDefault(oldMode), n = Nv157SetPure.modeOrDefault(newMode);
        if (o == n) return ACT_NONE;
        if (n == Nv157SetPure.EFISIEN) return ACT_SAVE_AND_FORCE;
        if (o == Nv157SetPure.EFISIEN) return hasSnapshot ? ACT_RESTORE : ACT_NONE;
        return ACT_NONE;
    }

    /** App start while Efisien is already the saved mode. */
    public static int startAction(int mode, boolean hasSnapshot) {
        if (Nv157SetPure.modeOrDefault(mode) != Nv157SetPure.EFISIEN) return ACT_NONE;
        return hasSnapshot ? ACT_FORCE_ONLY : ACT_SAVE_AND_FORCE;
    }

    /** Effective Display Size: Efisien forces 100 % (old-125 look) whatever the saved choice is (the choice itself is kept). */
    public static int effectiveSize(int mode, int savedPct) {
        if (Nv157SetPure.modeOrDefault(mode) == Nv157SetPure.EFISIEN) return EFISIEN_SIZE;
        return Nv157SetPure.sizeOrDefault(savedPct);
    }

    public static boolean locked(int mode) { return Nv157SetPure.modeOrDefault(mode) == Nv157SetPure.EFISIEN; }

    // ------------------------------------------------------------------ #9 Back shrink
    /**
     * Player phone-Back handler enabled? (r7 #9, widened r14 — NOTES-165-back.md)
     * Old gate was BottomSheetState.isExpanded() = (sheet value == expanded bound) with exact float
     * equality. At scaled Display Sizes the bounds are fractional dp (maxHeight = px / scaled density)
     * and keep moving while the nav-bar height animates, so the settled value can sit a fraction off the
     * bound: isExpanded() stayed false, the non-predictive BackHandler never armed, and the remaining
     * predictive handler treats a Back-button press as a cancelled gesture -> expandSoft() (stays open).
     * r7 armed it at progress > 1/2, which fixed every settled size. r14 arms it whenever the sheet is
     * visibly above the collapsed (mini) anchor, because two paths still failed to shrink:
     *  - mid expand/collapse animation (progress <= 1/2): only the predictive handler was armed, so a
     *    Back-button press was a cancelled gesture -> expandSoft() (re-expanded instead of shrinking);
     *  - the "adjusting" window (bounds changed while resting: rotation, nav-bar, density change):
     *    progress is forced to 0 and isCollapsed() to true, so BOTH handlers were off and Back fell
     *    through to navigation/activity (pop/exit) with the player still full-screen. The value-based
     *    overload below sees through that window (value is still up at the expanded bound).
     * Fully collapsed (progress 0, value at the collapsed bound) stays off, so Back on the mini player
     * keeps its normal navigation meaning. Queue/menu/dialog handlers register later and still win.
     */
    public static boolean backEnabled(float progress) {
        // r18-169: no upper cap — progress > 1 is the bounds-shrink overshoot state
        // (display-size factor grew under a settled sheet), still a full player.
        // Floor 0.02: a visibly closed sheet sitting a few dp above its new collapsed
        // bound after a size increase must not arm (Back eaten at mini / queue closed).
        return progress > 0.02f;
    }

    /**
     * Same gate from the sheet's raw value/bounds (dp), for when progress is forced to 0 while adjusting.
     * Armed when the value sits above the collapsed anchor (0.5 dp epsilon for spring settle noise at the
     * mini anchor) and not beyond the expanded bound (+2 dp tolerance, as isExpanded). NaN/degenerate
     * bounds never arm.
     */
    public static boolean backEnabled(float progress, float valueDp, float collapsedDp, float upperDp) {
        if (backEnabled(progress)) return true;
        if (progress > 0.001f) return false;   // r18-169: near-mini / spurious closed offset
        // Adjusting window: arm only when genuinely up (>10% of travel), not the few-dp
        // offset a visibly closed sheet sits at after a display-size increase.
        return upperDp > collapsedDp
                && valueDp > collapsedDp + 0.10f * (upperDp - collapsedDp);
    }

    /** isExpanded with a small dp tolerance instead of exact equality (same root cause as above). */
    public static boolean expandedNear(float valueDp, float upperDp) {
        return upperDp > 0f && valueDp >= upperDp - 2f;
    }

    // ------------------------------------------------------------------ #15 report mail
    public static String reportSubject(String template, String version) {
        return fill(template, version, null, null);
    }

    public static String reportBody(String template, String version, String model, String android) {
        return fill(template, version, model, android);
    }

    static String fill(String template, String a, String b, String c) {
        if (template == null) return "";
        String s = template;
        s = s.replace("%1$s", a == null ? "-" : a);
        s = s.replace("%2$s", b == null ? "-" : b);
        s = s.replace("%3$s", c == null ? "-" : c);
        return s;
    }
}
