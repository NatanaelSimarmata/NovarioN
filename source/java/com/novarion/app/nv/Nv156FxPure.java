package com.novarion.app.nv;


public final class Nv156FxPure {
    private Nv156FxPure() {}

    public static final int SHATTER = 0, RETRO = 1, EDGE = 2, HDR = 3, RIPPLE = 4, LUMA = 5, CHROMA = 6, EMBERS = 7, SNOW = 8,
            PRISM = 9, SOFT = 10, VHS = 11, GRAIN = 12, BOKEH = 13, N = 14;


    public static final String[] KEYS = {"fx156_shatter", "fx156_retro", "fx156_edge", "fx156_hdr", "fx156_ripple", "fx156_luma",
            "fx156_chroma", "fx156_embers", "fx156_snow", "fx156_prism", "fx156_soft", "fx156_vhs", "fx156_grain", "fx156_bokeh"};


    public static final float[] DEF = {0.6f, 0.7f, 0.6f, 0.55f, 0.5f, 0.6f, 0.5f, 0.6f, 0.6f, 0.6f, 0.55f, 0.6f, 0.5f, 0.6f};


    public static final int[] ORDER = {RIPPLE, SHATTER, HDR, LUMA, RETRO, EDGE, SOFT, CHROMA, BOKEH, EMBERS, SNOW, PRISM, VHS, GRAIN};


    public static boolean needsBlur(int id) { return id == HDR || id == LUMA || id == SOFT || id == BOKEH; }

    public static final float MIN = 0.05f, MAX = 1f;

    public static float clampAmt(float a) { return a != a ? DEF[0] : a < MIN ? MIN : a > MAX ? MAX : a; }


    public static float fromSlider(int v) { return clampAmt(v / 100f); }
    public static int toSlider(float a) { return Math.round(clampAmt(a) * 100f); }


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


    public static int[] tap(boolean on, int id, int selected) {
        if (!on) return new int[]{1, id};
        if (selected != id) return new int[]{1, id};
        return new int[]{0, -1};
    }


    public static float seconds(long ms) {
        if (ms < 0) ms = 0;
        return (ms % 7_200_000L) / 1000f;
    }


    public static final int BLUR_SHORT = 270;
    public static int[] blurSize(int W, int H) {
        int s = Math.min(W, H);
        if (s <= 0) return new int[]{1, 1};
        float k = Math.min(1f, BLUR_SHORT / (float) s);
        return new int[]{Math.max(1, Math.round(W * k)), Math.max(1, Math.round(H * k))};
    }


    public static int[][] downChain(int W, int H) {
        int[] t = blurSize(W, H);
        java.util.ArrayList<int[]> l = new java.util.ArrayList<int[]>();
        int w = W, h = H;
        while (w / 2 >= t[0] * 1.5f && h / 2 >= t[1] * 1.5f) { w /= 2; h /= 2; l.add(new int[]{w, h}); }
        l.add(t);
        return l.toArray(new int[0][]);
    }


    public static int[] capSize(int vw, int vh, int cap) {
        if (vw <= 0 || vh <= 0) return new int[]{0, 0};
        float k = Math.min(1f, cap / (float) Math.max(vw, vh));
        int w = Math.max(2, Math.round(vw * k) & ~1), h = Math.max(2, Math.round(vh * k) & ~1);
        return new int[]{w, h};
    }


    public static boolean fits(int W, int H, int maxTex) { return W > 0 && H > 0 && W <= maxTex && H <= maxTex; }


    public static int cols(int widthDp) { return widthDp >= 520 ? 5 : 4; }


    public static String thumbKey(long tMs, int version, int w, int h) { return (Math.max(0, tMs) / 250) + ":" + version + ":" + w + "x" + h; }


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
