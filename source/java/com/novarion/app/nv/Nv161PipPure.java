package com.novarion.app.nv;

/**
 * 1.23 r10 (worker pip): pure PiP decisions after the r9 phone test. No android.* — qa161/pip.
 *
 * r9 regression (Nova, TECNO LI7 / Android 15 HiOS): PiP did not appear AT ALL on Home/app-switch
 * while a YouTube video played; the video itself played (T). r7/r8 PiP appeared (giant), so the
 * synchronous manual enter inside onUserLeaveHint is proven on this phone. The one r9 change that
 * can remove the window entirely is the auto-enter switch-over in Nv158Pip:
 *  - sync() set autoArmed=true and cached the params signature BEFORE setPictureInPictureParams()
 *    ran, so if that call threw (new r9 params: setAutoEnterEnabled/setSeamlessResizeEnabled/
 *    setCloseAction/hint-at-floored-aspect), autoArmed stayed true, the signature guard blocked
 *    every retry, and the system never received auto-enter params at all;
 *  - onUserLeaveHint then deliberately did NOT enter synchronously while autoArmed, betting on
 *    system auto-enter (which on HiOS evidently did not fire for Home/app-switch, or never got
 *    valid params) plus a fallback enter 700 ms later — by then the task is already in the
 *    background, where enterPictureInPictureMode is refused (PiP entry must start while the
 *    activity is leaving the foreground, which is exactly the onUserLeaveHint window r7/r8 used).
 * Either way the result is the same: no window, video keeps playing in the background. The r9
 * size levers (manifest default 192x108dp + min 108x108dp, aspect floor 16:9, mini hint) were
 * never actually exercised, because no PiP window was created to size.
 *
 * r10 fix: manual synchronous enter on leave is again the ONLY entry path (auto-enter always
 * disabled in the pre-set params), keeping every r9 size lever. Params are defensive: a rejected
 * full params set falls back to minimal (aspect only), then to plain enterPictureInPictureMode().
 */
public final class Nv161PipPure {
    private Nv161PipPure() {}

    /** Enter attempts, in order: full params, minimal params, plain no-arg enter. */
    public static final int ATTEMPT_FULL = 0;
    public static final int ATTEMPT_MINIMAL = 1;
    public static final int ATTEMPT_PLAIN = 2;

    /**
     * r10: always enter manually and synchronously from onUserLeaveHint, whatever the pre-set
     * params claim. autoArmed/sdk are accepted (and ignored) so the r9 decision stays explicit
     * and testable: trusting auto-enter is what made PiP vanish in r9.
     */
    public static boolean manualEnterOnLeave(boolean autoArmed, int sdk, boolean inPip) {
        return !inPip;
    }

    /** Auto-enter is never armed in r10: pre-set params carry size/aspect/actions only. */
    public static boolean autoEnterEnabled(boolean eligible, int sdk) {
        return false;
    }

    /** Retry with the next, simpler attempt only while attempts remain and none succeeded. */
    public static boolean shouldRetry(int attempt, boolean ok) {
        return !ok && attempt < ATTEMPT_PLAIN;
    }

    /**
     * PiP aspect as {numerator, denominator}: r9 floor (landscape/square -> 16:9, portrait kept)
     * via Nv160PipPure, then clamped strictly INSIDE Android's 1/2.39..2.39 limits (0.42..2.38)
     * so no OEM validator can reject the exact boundary value (r9 could pass 239/100).
     */
    public static int[] safeAspectRatio(int videoW, int videoH, float pixelAspect) {
        double a = Nv160PipPure.pipAspect(videoW, videoH, pixelAspect);
        if (!(a > 0)) a = 16.0 / 9.0;
        if (a < 0.42) a = 0.42;
        if (a > 2.38) a = 2.38;
        int num = (int) Math.round(a * 100.0);
        if (num < 42) num = 42;
        if (num > 238) num = 238;
        return new int[]{num, 100};
    }

    /**
     * A source-rect hint is only handed to the system when it is provably sane: non-empty, fully
     * on screen, and its shape matches the PiP aspect (Android requires hint bounds to match the
     * aspect ratio; a mismatched/off-screen hint is dropped instead of risking params rejection).
     * Tolerance 3% absorbs px rounding in Nv159PipPure.hintRect.
     */
    public static boolean hintUsable(int left, int top, int right, int bottom,
                                     int screenW, int screenH, double aspect) {
        if (screenW <= 0 || screenH <= 0 || !(aspect > 0)) return false;
        if (right <= left || bottom <= top) return false;
        if (left < 0 || top < 0 || right > screenW || bottom > screenH) return false;
        double hintAspect = (right - left) / (double) (bottom - top);
        return Math.abs(hintAspect - aspect) <= aspect * 0.03;
    }
}
