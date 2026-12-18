package com.novarion.app.nv;

/**
 * 1.23 r18 worker D (QS listening effect, non-pausing): pure mode decision for where the
 * Penelusuran Lagu listening effect may live. Phone evidence r17: the effect hosted on the
 * trampoline activity paused/killed the TikTok video underneath (the trampoline stayed the
 * top resumed activity for the whole listen), while before the effect existed TikTok kept
 * playing — so the recognition logic is correct and untouched, only the effect surface moves.
 *
 * The only full-screen surface that does not pause the app underneath is a WindowManager
 * overlay window: it is not an activity, so the underlying activity stays resumed, and with
 * FLAG_NOT_FOCUSABLE it does not even take key/window focus. SYSTEM_ALERT_WINDOW is already
 * declared in the manifest (original Metrolist dec/, used by Dynamic Island), so this needs
 * no new permission (still 19). If the user has not granted "draw over other apps", the
 * r18 decision was mode NONE: listening ran exactly like pre-r17 (invisible trampoline
 * finishes on FGS confirm + small notification), proven non-pausing but with NO on-screen
 * animation at all — 301 supersedes that half: Nova's 1.21 test had the QS listen working
 * (T) with no animation on screen, so when the overlay cannot be shown the listen moves
 * into the in-app Kenali lagu panel (MODE_PANEL, same real-mic bars, panel owns the mic
 * and the found->Search routing; the QS service is not started, so no double capture).
 * The overlay path itself is unchanged. No android.* here; Nv169Qs uses the real Android
 * constants, these mirrored values exist so the decision/flags are unit-testable.
 */
public final class Nv169QsPure {
    private Nv169QsPure() {}

    /** No on-screen effect; listening continues with the notification only (non-pausing). */
    public static final int MODE_NONE = 0;
    /** Effect as a TYPE_APPLICATION_OVERLAY window over the user's app (non-pausing). */
    public static final int MODE_OVERLAY = 1;
    /** 301: overlay unavailable -> in-app Kenali lagu panel shows the same bars instead. */
    public static final int MODE_PANEL = 2;

    // WindowManager.LayoutParams values mirrored for tests (Nv169Qs uses the real constants).
    public static final int TYPE_APPLICATION_OVERLAY = 2038;
    public static final int TYPE_PHONE = 2002;
    public static final int FLAG_NOT_FOCUSABLE = 0x00000008;
    public static final int FLAG_NOT_TOUCHABLE = 0x00000010;
    public static final int FLAG_NOT_TOUCH_MODAL = 0x00000020;
    public static final int FLAG_LAYOUT_IN_SCREEN = 0x00000200;
    public static final int FLAG_HARDWARE_ACCELERATED = 0x01000000;

    /**
     * Overlay only when the draw-over-apps grant is actually present. Anything else is NONE
     * for the overlay window itself: never a permission prompt mid-listen (opening Settings
     * would pause the video the user wants recognized). 301: NONE no longer means invisible
     * listening — the caller routes to the panel via surface() below.
     */
    public static int mode(boolean canDrawOverlays) {
        return canDrawOverlays ? MODE_OVERLAY : MODE_NONE;
    }

    /**
     * 301: which surface shows the listening animation. Overlay actually up -> keep the
     * proven non-pausing QS path exactly as before. Overlay not up (grant absent or
     * addView failed) -> the in-app panel, which always can show: there is no longer a
     * listening state with no animation on screen.
     */
    public static int surface(boolean overlayShown) {
        return overlayShown ? MODE_OVERLAY : MODE_PANEL;
    }

    /** Overlay window type for an SDK level, same split Dynamic Island uses (Nv137Di). */
    public static int windowType(int sdkInt) {
        return sdkInt >= 26 ? TYPE_APPLICATION_OVERLAY : TYPE_PHONE;
    }

    /**
     * Window flags: NOT_FOCUSABLE so the app underneath keeps focus (Back goes to it, as if
     * the effect were not there — the deliberate trade for non-pausing; stop stays on the X,
     * the tile and the notification), NOT_TOUCH_MODAL + LAYOUT_IN_SCREEN + hardware
     * acceleration like the DI overlay. Deliberately NOT FLAG_NOT_TOUCHABLE: the X and the
     * tap-to-hide affordance need touches.
     */
    public static int windowFlags() {
        return FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL | FLAG_LAYOUT_IN_SCREEN
                | FLAG_HARDWARE_ACCELERATED;
    }
}
