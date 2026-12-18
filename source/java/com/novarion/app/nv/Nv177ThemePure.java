package com.novarion.app.nv;


public final class Nv177ThemePure {
    private Nv177ThemePure() {}


    public static final int ART_NONE = 0;
    public static final int ART_COLOUR = 1;
    public static final int ART_GALLERY = 2;
    public static final int ART_LIVE = 3;


    public static int artKind(boolean configured, int mode, int live) {
        if (!configured || mode < 0) return ART_NONE;
        if (mode == 1 && live >= 1 && live <= 3) return ART_LIVE;
        if (mode >= 0 && mode <= 4) return ART_COLOUR;
        if (mode == 5) return ART_GALLERY;
        return ART_NONE;
    }


    public static int scrimAlpha(boolean dark) { return dark ? 72 : 64; }

    public static int scrimColor(int bg, boolean dark) {
        if (!dark) return bg | 0xFF000000;
        int r = (int) (((bg >> 16) & 255) * 0.70f), g = (int) (((bg >> 8) & 255) * 0.70f), b = (int) ((bg & 255) * 0.70f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }


    public static int worstSurface(int bg0, boolean dark) {
        int bg = scrimColor(bg0, dark);
        int a = scrimAlpha(dark);
        int art = dark ? 0xFFFFFFFF : 0xFF000000;
        int r = (((bg >> 16) & 255) * a + ((art >> 16) & 255) * (255 - a)) / 255;
        int g = (((bg >> 8) & 255) * a + ((art >> 8) & 255) * (255 - a)) / 255;
        int b = ((bg & 255) * a + (art & 255) * (255 - a)) / 255;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    static double lin(int v) {
        double s = v / 255.0;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }

    public static double contrast(int a, int b) {
        double x = 0.2126 * lin((a >> 16) & 255) + 0.7152 * lin((a >> 8) & 255) + 0.0722 * lin(a & 255);
        double y = 0.2126 * lin((b >> 16) & 255) + 0.7152 * lin((b >> 8) & 255) + 0.0722 * lin(b & 255);
        if (x < y) { double t = x; x = y; y = t; }
        return (x + 0.05) / (y + 0.05);
    }


    public static final int[][] HUB_GROUPS = {{0, 1}, {2, 3}, {4, 5}, {6, 7}};
    public static final String[] HUB_GROUP_KEYS = {"s177_g_audio", "s177_g_time", "s177_g_lang", "s177_g_store"};


    public static final int[] BADGE = {
            0xFF12B5A5, 0xFF2FA6FF, 0xFFF5A623, 0xFF3DF5C4,
            0xFFEC5464, 0xFF1E9E8A, 0xFF5B8DEF, 0xFFE8B93C};

    public static int badge(int i) { return BADGE[((i % BADGE.length) + BADGE.length) % BADGE.length]; }


    public static int hue(int argb) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        int mx = Math.max(r, Math.max(g, b)), mn = Math.min(r, Math.min(g, b));
        if (mx == mn) return -1;
        double d = mx - mn, h;
        if (mx == r) h = 60 * (((g - b) / d) % 6);
        else if (mx == g) h = 60 * ((b - r) / d + 2);
        else h = 60 * ((r - g) / d + 4);
        if (h < 0) h += 360;
        return (int) Math.round(h) % 360;
    }

    public static boolean isPurple(int argb) {
        int h = hue(argb);
        return h >= 245 && h <= 305;
    }


    public static int accountRows(int n) { return n <= 0 ? 0 : (n + 1) / 2; }
    public static boolean accountPair(int n) { return n >= 2; }


    public static final int COLS = 3;

    public static int rows(int n) { return n <= 0 ? 0 : (n + COLS - 1) / COLS; }
    public static int fillers(int n) { return n <= 0 ? 0 : (COLS - n % COLS) % COLS; }
    public static int colOf(int i) { return i % COLS; }
    public static boolean rowStart(int i) { return colOf(i) == 0; }


    public static float cardTextSp(float widthDp) {
        if (widthDp >= 170f) return 16.5f;
        if (widthDp >= 130f) return 14.5f;
        return 13f;
    }

    public static float cardPadDp(float widthDp) { return widthDp >= 150f ? 13f : 9f; }


    public static float cardRatio(float widthDp) { return widthDp >= 150f ? 0.58f : 0.66f; }
}
