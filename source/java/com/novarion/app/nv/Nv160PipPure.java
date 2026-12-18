package com.novarion.app.nv;

/**
 * 1.23 r9 (worker pip): pure PiP decisions after the r8 phone test. No android.* — unit-tested in qa160/pip.
 *
 * What the r8 evidence video (tasks/r8test-1-pip.mp4) actually shows, frame by frame:
 *  - the in-app mini is small and 16:9 (fixed slot, Nv140WtMini.attachTo: w*9/16);
 *  - the video itself (Blinding Lights audio video) is SQUARE 1:1 — pillarboxed in the 16:9 watch
 *    player — so r8 passed aspect ratio ~1:1 to PiP and the Home window came up near-square;
 *  - that window measures ~69% of screen width x ~34% of screen height, i.e. ~274x306dp on Nova's
 *    TECNO (~392x893dp), aspect ~0.89 — suspiciously close to the OLD manifest min 280x320dp
 *    (aspect 0.875), not to the r8 min 108x108dp (which through the AOSP formula would have given
 *    108x108dp at 1:1). So on HiOS the r8 min-size change alone did not decide the window size:
 *    either HiOS sizes PiP from the still-untouched defaultWidth/defaultHeight 420x700dp, or it
 *    restored the remembered r7 PiP bounds, or its own default/min floor is ~280x320dp. Which one
 *    cannot be proven without the phone; r9 therefore pulls every remaining lever at once (see
 *    NOTES-160-pip.md): manifest default 192x108dp, landscape/square aspect floored to 16:9,
 *    params pre-set + setAutoEnterEnabled on API 31+ (the documented Android 12+ path; r7/r8 only
 *    handed params to enterPictureInPictureMode inside onUserLeaveHint, after the leave gesture).
 */
public final class Nv160PipPure {
    private Nv160PipPure() {}

    /** Manifest <layout> after patch160_pip.py (dp): mini-sized default, r8 square min kept. */
    public static final int DEFAULT_W_DP = 192;
    public static final int DEFAULT_H_DP = 108;
    public static final int MIN_EDGE_DP = 108;

    /** How long an expand (mini tap / PiP expand) blocks opening a DIFFERENT video (tap-through guard). */
    public static final long GUARD_MS = 900;

    /**
     * PiP window aspect for a video. Portrait videos keep their real aspect (9:16 stays 9:16).
     * Landscape and square videos are floored to 16:9: the watch player box and the mini slot are
     * both fixed 16:9 with the video letter/pillarboxed inside, so a square audio video must not
     * turn the PiP window into a big square — it should look like the mini Nova compared it to.
     * Ultrawide keeps its aspect up to Android's 2.39 limit. Bad sizes -> 16:9.
     */
    public static double pipAspect(int videoW, int videoH, float pixelAspect) {
        double w = videoW, h = videoH;
        if (pixelAspect > 0f && pixelAspect != 1f) w *= pixelAspect;
        if (!(w > 0) || !(h > 0)) return 16.0 / 9.0;
        double a = w / h;
        if (a >= 1.0 && a < 16.0 / 9.0) a = 16.0 / 9.0;
        if (a < Nv158PipPure.MIN_RATIO) a = Nv158PipPure.MIN_RATIO;
        if (a > Nv158PipPure.MAX_RATIO) a = Nv158PipPure.MAX_RATIO;
        return a;
    }

    /** pipAspect as {numerator, denominator} for Rational, same rounding as Nv158PipPure.aspect. */
    public static int[] pipAspectRatio(int videoW, int videoH, float pixelAspect) {
        double r = pipAspect(videoW, videoH, pixelAspect);
        int num = (int) Math.round(r * 100.0);
        if (num < 1) num = 1;
        return new int[]{num, 100};
    }

    /**
     * Model of an OEM sizing PiP from the manifest default rectangle adjusted to the aspect
     * (same adjust rule as Nv159PipPure.pipSizeFromMin): the dimension that keeps both edges
     * >= the rectangle is fixed. r8 default 420x700dp at the square video's 1:1 -> 700x700dp,
     * clamped by the system to the screen — a giant near-square. r9 default 192x108dp at the
     * floored 16:9 -> exactly 192x108dp. (Portrait 9:16 through this model gives 192x341dp;
     * through the AOSP min model it gives 108x192dp — which one HiOS uses is unproven, see notes.)
     */
    public static int[] pipSizeFromDefault(int defW, int defH, double aspect) {
        return Nv159PipPure.pipSizeFromMin(defW, defH, aspect);
    }

    /**
     * Tap-through guard: expanding the mini / PiP must return to the SAME video. In the r8 video
     * the expand opened a different feed video (Windah Basudara) while the old frame was still on
     * the surface — the tap that expands also reached the feed item under the mini, whose open()
     * expands AND loads that item. So for GUARD_MS after an expand starts, opening a different
     * video id is ignored (the user can simply tap again); opening the same id is never blocked.
     */
    public static boolean shouldBlockOpen(long nowMs, long guardUntilMs, String guardId, String newId) {
        if (guardId == null || newId == null || guardId.equals(newId)) return false;
        return nowMs < guardUntilMs;
    }
}
