package com.novarion.app.nv;

import android.app.Activity;
import android.app.PictureInPictureParams;
import android.util.Log;

/**
 * 1.23 r10 (worker pip): defensive PiP entry / params push. Public per rule (called from
 * Nv158Pip, same package). Decisions + root cause in Nv161PipPure / NOTES-161-pip.md.
 *
 * PiP params must never be able to kill the window: if the full params (hint/actions/close
 * action/seamless resize) are rejected by the system/OEM, retry with minimal params (aspect
 * only), then with the plain no-arg enterPictureInPictureMode(). Every attempt is synchronous,
 * so all of them run inside the onUserLeaveHint foreground window r7/r8 proved on Nova's TECNO.
 */
public final class Nv161Pip {
    private Nv161Pip() {}

    static final String TAG = "Nv158Pip";

    /**
     * Enter PiP now: full params -> minimal params -> plain enter. Null params skip that attempt.
     * Returns true only when the system accepted an attempt (or the activity is already in PiP).
     */
    public static boolean enterWithFallback(Activity a, PictureInPictureParams full,
                                            PictureInPictureParams minimal) {
        if (a == null) return false;
        try { if (a.isInPictureInPictureMode()) return true; } catch (Throwable ignored) {}
        if (full != null) {
            try {
                if (a.enterPictureInPictureMode(full)) return true;
                Log.w(TAG, "enter full params refused, trying minimal");
            } catch (Throwable t) { Log.w(TAG, "enter full params", t); }
        }
        if (minimal != null) {
            try {
                if (a.enterPictureInPictureMode(minimal)) return true;
                Log.w(TAG, "enter minimal params refused, trying plain");
            } catch (Throwable t) { Log.w(TAG, "enter minimal params", t); }
        }
        try {
            // Plain no-arg enter (deprecated since API 26, still functional, returns void):
            // last resort so a params rejection can never again mean "no PiP window at all"
            // as in r9. No throw = request accepted; the mode change itself is async, so do
            // not second-guess it with isInPictureInPictureMode() here (that would tear down
            // a PiP that is still entering). If it silently did not enter, onResume restores.
            a.enterPictureInPictureMode();
            return true;
        } catch (Throwable t) { Log.w(TAG, "enter plain", t); return false; }
    }

    /**
     * Push pre-set params (size/aspect/actions; auto-enter always off in r10): full -> minimal.
     * Returns true only when a push actually succeeded, so callers cache their signature only
     * then (r9 cached before the call, so one throw silently disabled PiP until the sig changed).
     */
    public static boolean setParamsWithFallback(Activity a, PictureInPictureParams full,
                                                PictureInPictureParams minimal) {
        if (a == null) return false;
        if (full != null) {
            try { a.setPictureInPictureParams(full); return true; }
            catch (Throwable t) { Log.w(TAG, "setParams full", t); }
        }
        if (minimal != null) {
            try { a.setPictureInPictureParams(minimal); return true; }
            catch (Throwable t) { Log.w(TAG, "setParams minimal", t); }
        }
        return false;
    }
}
