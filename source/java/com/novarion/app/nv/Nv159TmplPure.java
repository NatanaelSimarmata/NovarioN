package com.novarion.app.nv;


public final class Nv159TmplPure {
    private Nv159TmplPure() {}


    public static final int FPS120_IDX = 4;


    public static Nv156ExPure.Sel initialSel(boolean lyricTpl, String saved) {
        if (saved != null && saved.trim().length() > 0) return Nv156ExPure.dec(saved);
        Nv156ExPure.Sel s = new Nv156ExPure.Sel();
        if (lyricTpl) s.f = FPS120_IDX;
        return s;
    }


    public static String selKey(boolean lyricTpl) { return lyricTpl ? "sel_lyr" : "sel"; }


    public static final int LYR_UNSET = -1, LYR_OFF = 0, LYR_ON = 1;
    public static final int SIZE_MIN = 50, SIZE_MAX = 200, SIZE_DEF = 100;
    public static final int Y_MIN = -30, Y_MAX = 30;


    public static boolean lyricDefaultOn(String id) { return !"yy".equals(id); }


    public static boolean lyricOn(String id, int lyrOn, boolean vizFxOn) {
        if (!vizFxOn) return false;
        if (lyrOn == LYR_OFF) return false;
        if (lyrOn == LYR_ON) return true;
        return lyricDefaultOn(id);
    }


    public static int normFont(int f) { return f >= 0 && f < 7 ? f : -1; }

    public static int normSize(int v) { return v < SIZE_MIN ? SIZE_MIN : v > SIZE_MAX ? SIZE_MAX : v; }

    public static int normY(int v) { return v < Y_MIN ? Y_MIN : v > Y_MAX ? Y_MAX : v; }
    public static float sizeScale(int v) { return normSize(v) / 100f; }
    public static float yFrac(int v) { return normY(v) / 100f; }


    public static int normCol(int c) { return c == 0 ? 0 : c | 0xFF000000; }

    public static int colOr(int picked, int def) { return picked == 0 ? def : picked | 0xFF000000; }


    public static final int VIZ_BG_DEF = 75, VIZ_BG_MIN = 10, VIZ_BG_MAX = 100;

    public static final int VIZ_SIL_DEF = 100, VIZ_SIL_MIN = 60, VIZ_SIL_MAX = 140;

    public static int normVizBg(int v) { return v < VIZ_BG_MIN ? VIZ_BG_MIN : v > VIZ_BG_MAX ? VIZ_BG_MAX : v; }
    public static int normVizSil(int v) { return v < VIZ_SIL_MIN ? VIZ_SIL_MIN : v > VIZ_SIL_MAX ? VIZ_SIL_MAX : v; }


    public static int vizBgShade(int brightnessPct) {
        int b = normVizBg(brightnessPct);
        return Math.round((100 - b) / 100f * 255f);
    }


    public static float ringR(float baseR, float v, float bass, float hit, float p) {
        float vv = Nv158VizPure.clamp01(v);
        float lift = 0.30f * (float) Math.pow(vv, 1.25);
        float d = Math.min(p, 1f - p);
        float spike = 0.55f * (float) Math.pow(Nv158VizPure.clamp01(bass), 1.4)
                * (float) Math.exp(-(d * d) / (2f * 0.055f * 0.055f));
        return baseR * (1f + lift + spike + 0.04f * Nv158VizPure.clamp01(hit));
    }


    public static float barLen(float v) {
        return 0.10f + 0.62f * (float) Math.pow(Nv158VizPure.clamp01(v), 1.15);
    }


    public static final int BARS = 72;


    public static float zoom(float hit, float level) {
        return 1f + 0.068f * Nv158VizPure.clamp01(hit) + 0.016f * Nv158VizPure.clamp01(level);
    }


    public static void shake(long seed, long t, float hit, float[] out) {
        float amp = 0.0135f * Nv158VizPure.clamp01(hit);
        out[0] = (noise(seed, t, 1) - 0.5f) * 2f * amp;
        out[1] = (noise(seed, t, 2) - 0.5f) * 2f * amp;
    }

    public static float shakeDeg(long seed, long t, float hit) {
        return (noise(seed, t, 3) - 0.5f) * 2f * 0.9f * Nv158VizPure.clamp01(hit);
    }
    static float noise(long seed, long t, long k) {
        long step = 42;
        long i = t / step;
        float f = Nv158VizPure.smooth((t - i * step) / (float) step);
        return Nv158VizPure.lerp(Nv158VizPure.hash(seed, i * 17 + k),
                Nv158VizPure.hash(seed, (i + 1) * 17 + k), f);
    }


    public static float fogAlpha(float base, boolean front) {
        return base * (front ? 0.30f : 0.45f);
    }

    public static float petalAlpha(float base) { return base * 0.55f; }


    public static final String[] ALL_TEMPLATES = {"std", "spot", "yy", "prof", "kar", "rain", "code", "cd", "viz", "koran"};


    public static boolean isLyricTemplate(String id) {
        return id != null && !"std".equals(id) && !"spot".equals(id)
                && java.util.Arrays.asList(ALL_TEMPLATES).contains(id);
    }
}
