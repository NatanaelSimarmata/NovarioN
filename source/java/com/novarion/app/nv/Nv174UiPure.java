package com.novarion.app.nv;


public final class Nv174UiPure {
    private Nv174UiPure() {}


    public static final int DENSITY_DEFAULT = 1;

    public static final int RADIUS_DEFAULT = 1;

    public static final int MOTION_DEFAULT = 0;

    public static final int GLASS_DEFAULT = 0;
    public static final boolean HAPTIC_DEFAULT = true;
    public static final boolean CONTRAST_DEFAULT = false;
    public static final boolean BIG_TOUCH_DEFAULT = false;


    public static int sanitize(int v, int def) {
        return (v >= 0 && v <= 2) ? v : def;
    }


    public static float densityFactor(int mode) {
        switch (sanitize(mode, DENSITY_DEFAULT)) {
            case 0: return 0.92f;
            case 2: return 1.08f;
            default: return 1.0f;
        }
    }


    public static float radiusScale(int mode) {
        switch (sanitize(mode, RADIUS_DEFAULT)) {
            case 0: return 0.55f;
            case 2: return 1.45f;
            default: return 1.0f;
        }
    }

    public static float scaledRadius(float rPx, int mode) {
        if (rPx <= 0f) return rPx;
        return rPx * radiusScale(mode);
    }


    public static boolean iosMotion(int motion) {
        return sanitize(motion, MOTION_DEFAULT) == 0;
    }


    public static boolean windowAnim(int motion) {
        return sanitize(motion, MOTION_DEFAULT) != 2;
    }


    public static boolean glassBlur(int glass) {
        return sanitize(glass, GLASS_DEFAULT) != 2;
    }


    public static boolean glassLens(int glass) {
        return sanitize(glass, GLASS_DEFAULT) == 0;
    }


    public static int minRowDp(boolean bigTouch) {
        return bigTouch ? 64 : 56;
    }
}
