package com.novarion.app.nv;

/**
 * NovarioN 1.23 r5 (fx, item 9): pure logic of the 14 new video effects (no android.*; VM-tested in qa156/fx).
 * Ids are stable (saved in projects as array positions) and follow Nova's list order, which is also the chip order.
 */
public final class Nv156FxPure {
    private Nv156FxPure() {}

    public static final int SHATTER = 0, RETRO = 1, EDGE = 2, HDR = 3, RIPPLE = 4, LUMA = 5, CHROMA = 6, EMBERS = 7, SNOW = 8,
            PRISM = 9, SOFT = 10, VHS = 11, GRAIN = 12, BOKEH = 13, N = 14;

    /** String keys (Nv105T, prefix fx156_). */
    public static final String[] KEYS = {"fx156_shatter", "fx156_retro", "fx156_edge", "fx156_hdr", "fx156_ripple", "fx156_luma",
            "fx156_chroma", "fx156_embers", "fx156_snow", "fx156_prism", "fx156_soft", "fx156_vhs", "fx156_grain", "fx156_bokeh"};

    /** Default strength of each effect (used when switched on the first time and for the preview thumbnails). */
    public static final float[] DEF = {0.6f, 0.7f, 0.6f, 0.55f, 0.5f, 0.6f, 0.5f, 0.6f, 0.6f, 0.6f, 0.55f, 0.6f, 0.5f, 0.6f};

    /**
     * Render order of the passes (different from the chip order): geometry first, then tone, then light, then particles
     * and frames, then tape/film texture last so it sits on top of everything.
     */
    public static final int[] ORDER = {RIPPLE, SHATTER, HDR, LUMA, RETRO, EDGE, SOFT, CHROMA, BOKEH, EMBERS, SNOW, PRISM, VHS, GRAIN};

    /** Effects that read the small blurred frame (sampler b). */
    public static boolean needsBlur(int id) { return id == HDR || id == LUMA || id == SOFT || id == BOKEH; }

    public static final float MIN = 0.05f, MAX = 1f;

    public static float clampAmt(float a) { return a != a ? DEF[0] : a < MIN ? MIN : a > MAX ? MAX : a; }

    /** Strength from a 0..100 slider value. */
    public static float fromSlider(int v) { return clampAmt(v / 100f); }
    public static int toSlider(float a) { return Math.round(clampAmt(a) * 100f); }

    /** Enabled ids in render order (empty array = nothing to do). Bad / short arrays are tolerated. */
    public static int[] plan(boolean[] on) {
        if (on == null) return new int[0];
        int n = 0;
        for (int id : ORDER) if (id < on.length && on[id]) n++;
        int[] p = new int[n];
        int k = 0;
        for (int id : ORDER) if (id < on.length && on[id]) p[k++] = id;
        return p;
    }

    public static boolean any(boolean[] on) { return plan(on).length > 0; }

    public static boolean planNeedsBlur(int[] plan) { for (int id : plan) if (needsBlur(id)) return true; return false; }

    /**
     * Chip tap (Nova: one row of on/off chips, the selected one shows its strength). Returns {newOn, newSelected}:
     * off → on + selected; on but not selected → selected; on and selected → off (nothing selected).
     */
    public static int[] tap(boolean on, int id, int selected) {
        if (!on) return new int[]{1, id};
        if (selected != id) return new int[]{1, id};
        return new int[]{0, -1};
    }

    /** Video time (ms) → shader seconds. Wrapped every 2 h so float precision stays good (songs are far shorter). */
    public static float seconds(long ms) {
        if (ms < 0) ms = 0;
        return (ms % 7_200_000L) / 1000f;
    }

    /** Size of the blur target: short side BLUR_SHORT px (never larger than the frame), aspect kept. */
    public static final int BLUR_SHORT = 270;
    public static int[] blurSize(int W, int H) {
        int s = Math.min(W, H);
        if (s <= 0) return new int[]{1, 1};
        float k = Math.min(1f, BLUR_SHORT / (float) s);
        return new int[]{Math.max(1, Math.round(W * k)), Math.max(1, Math.round(H * k))};
    }

    /** Down-sampling chain sizes from W×H to the blur size (each step halves, last step lands on the blur size). */
    public static int[][] downChain(int W, int H) {
        int[] t = blurSize(W, H);
        java.util.ArrayList<int[]> l = new java.util.ArrayList<int[]>();
        int w = W, h = H;
        while (w / 2 >= t[0] * 1.5f && h / 2 >= t[1] * 1.5f) { w /= 2; h /= 2; l.add(new int[]{w, h}); }
        l.add(t);
        return l.toArray(new int[0][]);
    }

    /** Preview capture size: the preview view scaled so the long side is at most cap px (never upscaled), even sizes. */
    public static int[] capSize(int vw, int vh, int cap) {
        if (vw <= 0 || vh <= 0) return new int[]{0, 0};
        float k = Math.min(1f, cap / (float) Math.max(vw, vh));
        int w = Math.max(2, Math.round(vw * k) & ~1), h = Math.max(2, Math.round(vh * k) & ~1);
        return new int[]{w, h};
    }

    /** Whether a full-size frame fits the GPU (texture + FBO limit). */
    public static boolean fits(int W, int H, int maxTex) { return W > 0 && H > 0 && W <= maxTex && H <= maxTex; }

    /** Thumbnail grid: columns for the given panel width (dp), 4 on phones, 5 on wide panels. */
    public static int cols(int widthDp) { return widthDp >= 520 ? 5 : 4; }

    /** Cache key of the thumbnails: frame time bucket (250 ms) + state version + size. */
    public static String thumbKey(long tMs, int version, int w, int h) { return (Math.max(0, tMs) / 250) + ":" + version + ":" + w + "x" + h; }

    /** Settings fingerprint (on bits + strengths in 1 % steps) used to skip identical preview renders. */
    public static long sig(boolean[] on, float[] amt) {
        long s = 1469598103934665603L;
        for (int i = 0; i < N; i++) {
            boolean o = on != null && i < on.length && on[i];
            int a = amt != null && i < amt.length ? toSlider(amt[i]) : 0;
            s = (s ^ (o ? 1 : 0)) * 1099511628211L;
            s = (s ^ (o ? a : 0)) * 1099511628211L;
        }
        return s;
    }
}
