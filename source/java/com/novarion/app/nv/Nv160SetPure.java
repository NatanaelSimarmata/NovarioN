package com.novarion.app.nv;


public final class Nv160SetPure {
    private Nv160SetPure() {}


    public static final int M_WHITE = 0, M_BLACK = 1, M_CREAM = 2, M_FROST = 3, M_TEAL = 4, M_GALLERY = 5, M_HEX = 6;
    public static final int P_DYN = 0, P_DEF = 1, P_SLATE = 6;
    public static final int M_NONE = -1;

    static final int[] MODE_BG = {0xFFFFFFFF, 0xFF000000, 0xFFF6EADE, 0xFFB6D3EB, 0xFF014D4E, 0xFF101018, 0xFF202020};
    static final int[] PAL_SEED = {0xFFC2623F, 0xFFEC5464, 0xFFF5C451, 0xFFA98BFF, 0xFFC2566B, 0xFF3DF5C4, 0xFF8FA3B8};

    public static int clampMode(int m) { return m < 0 ? 0 : (m > 6 ? 6 : m); }
    public static int clampPal(int p) { return p < 0 ? 0 : (p > 6 ? 6 : p); }
    public static int clampLive(int v) { return v >= 1 && v <= 3 ? v : 0; }


    public static boolean heavySaved(int tmMode, int live, boolean galleryVideo) {
        int m = clampMode(tmMode);
        return (m == M_BLACK && clampLive(live) > 0) || (m == M_GALLERY && galleryVideo);
    }


    public static int effMode(boolean locked, boolean configured, int tmMode, int live, boolean galleryVideo) {
        if (!configured) return M_NONE;
        if (locked && heavySaved(tmMode, live, galleryVideo)) return M_FROST;
        return clampMode(tmMode);
    }


    public static int effPal(boolean locked, boolean configured, int tmMode, int tmPal, int live, boolean galleryVideo) {
        if (configured && locked && heavySaved(tmMode, live, galleryVideo)) return P_SLATE;
        return clampPal(tmPal);
    }


    public static int effLive(boolean locked, int live) { return locked ? 0 : clampLive(live); }


    public static boolean effGalleryVideo(boolean locked, boolean galleryVideo) { return !locked && galleryVideo; }


    public static boolean effGalleryPhoto(int effMode) { return effMode == M_GALLERY; }


    public static boolean effDark(int effMode, boolean hexDark, boolean systemDark) {
        switch (effMode) {
            case M_BLACK: case M_TEAL: case M_GALLERY: return true;
            case M_WHITE: case M_CREAM: case M_FROST: return false;
            case M_HEX: return hexDark;
            default: return systemDark;
        }
    }


    public static int[] tuple(boolean locked, boolean configured, int tmMode, int tmPal, int hex,
                              int live, boolean galleryVideo, boolean bgOn) {
        int m = effMode(locked, configured, tmMode, live, galleryVideo);
        return new int[]{
                configured ? 1 : 0,
                m,
                configured ? effPal(locked, configured, tmMode, tmPal, live, galleryVideo) : 0,
                m == M_HEX ? (hex | 0xFF000000) : 0,
                configured ? effLive(locked, live) : 0,
                configured && effGalleryVideo(locked, galleryVideo) ? 1 : 0,
                m == M_GALLERY && bgOn ? 1 : 0,
        };
    }

    public static boolean sameTheme(int[] a, int[] b) {
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }


    public static boolean restartNeeded(int[] before, int[] after) { return !sameTheme(before, after); }


    public static final int Y_BG = 0, Y_BAR = 1, Y_SHEET = 2, Y_TEXT = 3, Y_TEXT2 = 4, Y_LINE = 5,
            Y_CHIP = 6, Y_CHIP_ON = 7, Y_CHIP_ON_TEXT = 8, Y_PH = 9, Y_PRESS = 10, Y_GREY = 11,
            Y_GREY_TEXT = 12, Y_ACCENT = 13, Y_ON_ACCENT = 14, Y_DARK = 15, Y_N = 16;


    public static int[] ytPalette(int effMode, int effPal, int hex, boolean hexDark, boolean systemDark) {
        int[] y = new int[Y_N];
        if (effMode == M_NONE) {
            boolean d = systemDark;
            y[Y_BG] = d ? 0xFF181818 : 0xFFF9F9F9;
            y[Y_BAR] = d ? 0xFF212121 : 0xFFFFFFFF;
            y[Y_SHEET] = y[Y_BAR];
            y[Y_TEXT] = d ? 0xFFFFFFFF : 0xFF030303;
            y[Y_TEXT2] = d ? 0xFFAAAAAA : 0xFF606060;
            y[Y_LINE] = d ? 0xFF303030 : 0xFFE5E5E5;
            y[Y_CHIP] = d ? 0xFF373737 : 0xFFF2F2F2;
            y[Y_CHIP_ON] = d ? 0xFFF1F1F1 : 0xFF606060;
            y[Y_CHIP_ON_TEXT] = d ? 0xFF0F0F0F : 0xFFFFFFFF;
            y[Y_PH] = d ? 0xFF303030 : 0xFFE0E0E0;
            y[Y_PRESS] = d ? 0x33FFFFFF : 0x1F000000;
            y[Y_GREY] = d ? 0xFF303030 : 0xFFECECEC;
            y[Y_GREY_TEXT] = 0xFFAAAAAA; if (!d) y[Y_GREY_TEXT] = 0xFF606060;
            y[Y_ACCENT] = d ? 0xFF3EA6FF : 0xFF065FD4;
            y[Y_ON_ACCENT] = d ? 0xFF0F0F0F : 0xFFFFFFFF;
            y[Y_DARK] = d ? 1 : 0;
            return y;
        }
        int m = clampMode(effMode);
        int bg = m == M_HEX ? (hex | 0xFF000000) : MODE_BG[m];
        boolean dark = effDark(m, hexDark, systemDark);
        int fg = dark ? 0xFFF2F4F7 : 0xFF17181C;
        fg = ensure(fg, bg, 7.0);
        int text2 = ensure(mix(fg, bg, 0.38f), bg, 4.5);
        int accent = PAL_SEED[clampPal(effPal)] | 0xFF000000;
        accent = ensure(accent, bg, 3.0);
        int sheet = dark ? mix(bg, 0xFFFFFFFF, 0.09f) : mix(bg, 0xFFFFFFFF, 0.55f);
        int chip = mix(bg, fg, 0.10f);
        y[Y_BG] = bg;
        y[Y_BAR] = sheet;
        y[Y_SHEET] = sheet;
        y[Y_TEXT] = fg;
        y[Y_TEXT2] = text2;
        y[Y_LINE] = mix(bg, fg, 0.16f);
        y[Y_CHIP] = chip;
        y[Y_CHIP_ON] = fg;
        y[Y_CHIP_ON_TEXT] = bg;
        y[Y_PH] = mix(bg, fg, 0.16f);
        y[Y_PRESS] = (fg & 0x00FFFFFF) | (dark ? 0x33000000 : 0x1F000000);
        y[Y_GREY] = chip;
        y[Y_GREY_TEXT] = text2;
        y[Y_ACCENT] = accent;
        y[Y_ON_ACCENT] = contrast(0xFF000000, accent) >= contrast(0xFFFFFFFF, accent) ? 0xFF000000 : 0xFFFFFFFF;
        y[Y_DARK] = dark ? 1 : 0;
        return y;
    }


    public static int mix(int a, int b, float f) {
        int r = Math.round(((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * f);
        int g = Math.round(((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * f);
        int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    static double rl(int c) {
        double r = lin((c >> 16) & 255), g = lin((c >> 8) & 255), b = lin(c & 255);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    static double lin(int v) {
        double s = v / 255.0;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }

    public static double contrast(int a, int b) {
        double x = rl(a), y = rl(b);
        if (x < y) { double t = x; x = y; y = t; }
        return (x + 0.05) / (y + 0.05);
    }


    static int ensure(int c, int bg, double min) {
        int ext = contrast(0xFF000000, bg) >= contrast(0xFFFFFFFF, bg) ? 0xFF000000 : 0xFFFFFFFF;
        int out = c | 0xFF000000;
        for (int i = 0; i < 24 && contrast(out, bg) < min; i++) out = mix(out, ext, 0.12f);
        return out;
    }
}
