package com.novarion.app.nv;


public final class Nv169QsPure {
    private Nv169QsPure() {}


    public static final int MODE_NONE = 0;

    public static final int MODE_OVERLAY = 1;

    public static final int MODE_PANEL = 2;


    public static final int TYPE_APPLICATION_OVERLAY = 2038;
    public static final int TYPE_PHONE = 2002;
    public static final int FLAG_NOT_FOCUSABLE = 0x00000008;
    public static final int FLAG_NOT_TOUCHABLE = 0x00000010;
    public static final int FLAG_NOT_TOUCH_MODAL = 0x00000020;
    public static final int FLAG_LAYOUT_IN_SCREEN = 0x00000200;
    public static final int FLAG_HARDWARE_ACCELERATED = 0x01000000;


    public static int mode(boolean canDrawOverlays) {
        return canDrawOverlays ? MODE_OVERLAY : MODE_NONE;
    }


    public static int surface(boolean overlayShown) {
        return overlayShown ? MODE_OVERLAY : MODE_PANEL;
    }


    public static int windowType(int sdkInt) {
        return sdkInt >= 26 ? TYPE_APPLICATION_OVERLAY : TYPE_PHONE;
    }


    public static int windowFlags() {
        return FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL | FLAG_LAYOUT_IN_SCREEN
                | FLAG_HARDWARE_ACCELERATED;
    }
}
