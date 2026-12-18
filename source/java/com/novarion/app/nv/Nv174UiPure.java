package com.novarion.app.nv;

/**
 * NovarioN 1.23 r21: pure mapping for the "Tampilan & antarmuka" (UI/UX) settings.
 * No Android imports so qa174 can unit-test every mapping/default on the JVM.
 * Defaults always reproduce the pre-r21 look (Nyaman / Lembut / Penuh / Penuh).
 */
public final class Nv174UiPure {
    private Nv174UiPure() {}

    // Kepadatan tampilan (density): 0 Rapat, 1 Nyaman (default), 2 Lega.
    public static final int DENSITY_DEFAULT = 1;
    // Sudut kartu (corner radius): 0 Tajam, 1 Lembut (default), 2 Bulat.
    public static final int RADIUS_DEFAULT = 1;
    // Animasi antarmuka: 0 Penuh (default), 1 Dikurangi, 2 Mati.
    public static final int MOTION_DEFAULT = 0;
    // Efek kaca: 0 Penuh (default), 1 Lembut, 2 Mati.
    public static final int GLASS_DEFAULT = 0;
    public static final boolean HAPTIC_DEFAULT = true;
    public static final boolean CONTRAST_DEFAULT = false;
    public static final boolean BIG_TOUCH_DEFAULT = false;

    /** Clamp a stored 0..2 choice; anything else (corrupt/future value) falls back to the default. */
    public static int sanitize(int v, int def) {
        return (v >= 0 && v <= 2) ? v : def;
    }

    /** Multiplier on top of Ukuran tampilan density (Nv157Set.density). Rapat packs more in, Lega breathes. */
    public static float densityFactor(int mode) {
        switch (sanitize(mode, DENSITY_DEFAULT)) {
            case 0: return 0.92f;
            case 2: return 1.08f;
            default: return 1.0f;
        }
    }

    /** Multiplier for own-code card/sheet corner radii (Nv120.box). 0 stays 0 (square dividers untouched). */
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

    /** iOS-style motion preference (DataStore iosMotion): only full motion keeps it on. */
    public static boolean iosMotion(int motion) {
        return sanitize(motion, MOTION_DEFAULT) == 0;
    }

    /** Own sheet/dialog window animations: removed only when motion is fully off. */
    public static boolean windowAnim(int motion) {
        return sanitize(motion, MOTION_DEFAULT) != 2;
    }

    /** Glass blur (DataStore glassBlur): Lembut keeps blur, Mati removes it. */
    public static boolean glassBlur(int glass) {
        return sanitize(glass, GLASS_DEFAULT) != 2;
    }

    /** Glass lens/refraction (DataStore glassLens): only full glass keeps it. */
    public static boolean glassLens(int glass) {
        return sanitize(glass, GLASS_DEFAULT) == 0;
    }

    /** Minimum row height (dp) for own-code settings/menu rows: always >= 48dp touch target. */
    public static int minRowDp(boolean bigTouch) {
        return bigTouch ? 64 : 56;
    }
}
