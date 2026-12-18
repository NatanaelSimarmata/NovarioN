package com.novarion.app.nv;

/**
 * NovarioN 1.15 patch194 — pure colour/timing logic for the themed splash
 * overlay (NvSplash). No android.* so it can be unit-tested on the JVM.
 * Mode/palette ids mirror Nv105Theme; palette slots mirror Nv156AccPure
 * (BG 0, INK 1, LOGO_INK 15, LOGO_ACC 16, DARK 17).
 */
public final class NvSplashPure {
    private NvSplashPure() {}

    static final int M_WHITE = 0, M_BLACK = 1, M_CREAM = 2, M_FROST = 3, M_TEAL = 4, M_GALLERY = 5, M_HEX = 6;
    static final int P_DYN = 0, P_DEF = 1, P_MINT = 5;

    static final int BG = 0, INK = 1, LOGO_INK = 15, LOGO_ACC = 16;

    /** Nv105Theme.PAL_SEED (Mint Siber index 5 = #3DF5C4). */
    static final int[] PAL_SEED = {0xFFC2623F, 0xFFEC5464, 0xFFF5C451, 0xFFA98BFF, 0xFFC2566B, 0xFF3DF5C4, 0xFF8FA3B8};

    // live theme kinds (Nv145Th th145_live): 1 Alam, 2 Bintang, 3 Aurora
    static final int LIVE_ALAM = 0xFF3DF5C4, LIVE_BINTANG = 0xFF6AD1F2, LIVE_AURORA = 0xFF8BE6D6;

    public static final float DUR = 2.4f;  // 195 gabungan 1 pilihan Nova

    /**
     * Resolve splash colours {bg, accent, ink, logoAcc} for the effective theme.
     * mode = Nv160Set.effMode() (-1 = never configured -> Blue Frost),
     * pal = Nv160Set.effPal(), hex = tm_hex, bgAcc/bgAcc2 = gallery dominant/
     * accent (0 = none), live = th145_live (only meaningful on Hitam),
     * p = Nv156Acc.palette() (contrast-checked slots).
     */
    static int[] resolve(int mode, int pal, int hex, int bgAcc, int bgAcc2, int live, int[] p) {
        int m = mode < 0 ? M_FROST : Math.max(0, Math.min(6, mode));
        int pl = Math.max(0, Math.min(6, pal));
        boolean liveOn = live >= 1 && live <= 3 && m == M_BLACK;

        int bg = p[BG] | 0xFF000000;
        if (m == M_HEX) bg = hex | 0xFF000000;
        if (m == M_GALLERY) bg = bgAcc != 0 ? mix(bgAcc | 0xFF000000, 0xFF000000, 0.45f) : 0xFF101018;
        if (liveOn) bg = 0xFF000000;

        // Dinamis/Bawaan follow the contrast-checked logo accent; named palettes use their seed.
        int accent = (pl == P_DYN || pl == P_DEF) ? (p[LOGO_ACC] | 0xFF000000) : PAL_SEED[pl];
        if (m == M_GALLERY && bgAcc2 != 0) accent = bgAcc2 | 0xFF000000;
        if (liveOn) accent = live == 1 ? LIVE_ALAM : (live == 3 ? LIVE_AURORA : LIVE_BINTANG);

        int ink = p[INK] | 0xFF000000;
        int logoAcc = p[LOGO_ACC] | 0xFF000000;
        if (m == M_GALLERY) {
            // background comes from the photo, not the palette: re-check contrast against it
            ink = Nv156AccPure.ensure(ink, bg, 7.0);
            logoAcc = Nv156AccPure.ensure(logoAcc, bg, 3.0);
        }
        if (liveOn) logoAcc = Nv156AccPure.ensure(accent, bg, 3.0);
        return new int[]{bg, accent, ink, logoAcc};
    }

    /** Cold starts that are not a plain launcher open skip the overlay. */
    static boolean skipAction(String action) {
        if (action == null) return false;
        return action.equals("android.intent.action.VIEW")
                || action.equals("android.intent.action.SEND")
                || action.equals("android.intent.action.SEND_MULTIPLE")
                || action.equals("android.media.action.MEDIA_PLAY_FROM_SEARCH")
                || action.equals("android.intent.action.RECOGNITION");
    }

    static int mix(int a, int b, float f) {
        f = clamp01(f);
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255, aa = a >>> 24;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255, ba = b >>> 24;
        return (Math.round(aa + (ba - aa) * f) << 24) | (Math.round(ar + (br - ar) * f) << 16)
                | (Math.round(ag + (bg - ag) * f) << 8) | Math.round(ab + (bb - ab) * f);
    }

    static int withAlpha(int c, int a) {
        return (c & 0x00FFFFFF) | (Math.max(0, Math.min(255, a)) << 24);
    }

    static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }

    /** Ease-out cubic, same curve as the reference splash video. */
    static float ease(float t) {
        t = clamp01(t);
        float u = 1f - t;
        return 1f - u * u * u;
    }

    /** 0..1 progress of a phase starting at {@code start} lasting {@code len} seconds. */
    static float phase(float t, float start, float len) {
        return clamp01((t - start) / len);
    }
}
