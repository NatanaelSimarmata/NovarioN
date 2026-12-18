package com.novarion.app.nv;

/**
 * NovarioN 1.23 r22 worker C (tasks 10-12): pure logic, no Android classes, VM-testable (qa177).
 * 10 YouTube layer theme imagery kind + readability scrim, 11 settings hub card groups / account
 * pairing / badge colours (NovarioN mint-cyan-gold identity, never purple), 12 Jelajahi 3-column grid.
 */
public final class Nv177ThemePure {
    private Nv177ThemePure() {}

    // ------------------------------------------------------------------ 10: YouTube theme imagery
    public static final int ART_NONE = 0;    // unconfigured / hex: app itself is a solid colour there
    public static final int ART_COLOUR = 1;  // 5 colour modes: per-theme photos/deco/wave (leaf, CD, radio...)
    public static final int ART_GALLERY = 2; // gallery photo (or gallery-video poster)
    public static final int ART_LIVE = 3;    // live theme: cached poster still (no decoder in the YT layer)

    /** mode = effective theme mode (Nv160Set.effMode, -1 unconfigured); live = Nv145Th.live() 0..3. */
    public static int artKind(boolean configured, int mode, int live) {
        if (!configured || mode < 0) return ART_NONE;
        if (mode == 1 && live >= 1 && live <= 3) return ART_LIVE;   // Hitam + live theme
        if (mode >= 0 && mode <= 4) return ART_COLOUR;
        if (mode == 5) return ART_GALLERY;
        return ART_NONE;                                            // hex (6): solid, as in the app
    }

    /** Scrim of the theme bg colour over the imagery, so dense YouTube text stays readable.
     *  Dark themes also darken the scrim colour (teal bg alone is too light under white text). */
    public static int scrimAlpha(boolean dark) { return dark ? 72 : 64; }   // r23 task 8: was ~0.73 (looked blurred/washed); sharp imagery now

    public static int scrimColor(int bg, boolean dark) {
        if (!dark) return bg | 0xFF000000;
        int r = (int) (((bg >> 16) & 255) * 0.70f), g = (int) (((bg >> 8) & 255) * 0.70f), b = (int) ((bg & 255) * 0.70f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** Worst-case surface colour: scrim over a pure white (dark theme) / pure black (light) art pixel. */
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

    // ------------------------------------------------------------------ 11: settings hub groups
    /** Hub tiles 0..7 (Nv137Hub.GRID order) in card groups; every tile exactly once, order kept. */
    public static final int[][] HUB_GROUPS = {{0, 1}, {2, 3}, {4, 5}, {6, 7}};
    public static final String[] HUB_GROUP_KEYS = {"s177_g_audio", "s177_g_time", "s177_g_lang", "s177_g_store"};

    /** Badge accents per hub tile: mint / cyan / gold / teal / rose / blue identity, no purple. */
    public static final int[] BADGE = {
            0xFF12B5A5, 0xFF2FA6FF, 0xFFF5A623, 0xFF3DF5C4,
            0xFFEC5464, 0xFF1E9E8A, 0xFF5B8DEF, 0xFFE8B93C};

    public static int badge(int i) { return BADGE[((i % BADGE.length) + BADGE.length) % BADGE.length]; }

    /** Hue in degrees 0..359; -1 for grey. Purple/violet band is ~245..305. */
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

    /** Account cards side by side in pairs (YTM | Spotify); an odd last card keeps half width. */
    public static int accountRows(int n) { return n <= 0 ? 0 : (n + 1) / 2; }
    public static boolean accountPair(int n) { return n >= 2; }

    // ------------------------------------------------------------------ 12: Jelajahi grid, 3 columns
    public static final int COLS = 3;

    public static int rows(int n) { return n <= 0 ? 0 : (n + COLS - 1) / COLS; }
    public static int fillers(int n) { return n <= 0 ? 0 : (COLS - n % COLS) % COLS; }
    public static int colOf(int i) { return i % COLS; }
    public static boolean rowStart(int i) { return colOf(i) == 0; }

    /** Explore card name size for the card width (3 columns are narrower than the old 2). */
    public static float cardTextSp(float widthDp) {
        if (widthDp >= 170f) return 16.5f;
        if (widthDp >= 130f) return 14.5f;
        return 13f;
    }

    public static float cardPadDp(float widthDp) { return widthDp >= 150f ? 13f : 9f; }

    /** Card height ratio: a touch taller at 3 columns so name + icon keep breathing room. */
    public static float cardRatio(float widthDp) { return widthDp >= 150f ? 0.58f : 0.66f; }
}
