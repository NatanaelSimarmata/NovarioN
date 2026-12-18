package com.novarion.app.nv;


final class Nv155DiPure {
    private Nv155DiPure() {}

    static final float TOP_FRAC = 0.77f, TOP_FRAC_E = 0.92f;

    static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(Math.max(lo, hi), v)); }


    static float kw(int storedWdp) { return Nv148DiGeo.width(storedWdp) / (float) Nv148DiGeo.W_DEF; }

    static float kh(int storedHdp) { return Nv148DiGeo.height(storedHdp, 0) / (float) Nv148DiGeo.H_DEF; }


    static float capRadius(float r, float h) { return h <= 0 ? r : Math.min(r, h / 2f); }


    static Nv153DiPure.Top top(int screenW, float d, int statusBar, int cutCx, int cutCy, boolean expanded, int radPct,
                               int storedWdp, int storedHdp) {
        return top(screenW, 0, d, statusBar, cutCx, cutCy, expanded, radPct, storedWdp, storedHdp);
    }


    static Nv153DiPure.Top top(int screenW, int screenH, float d, int statusBar, int cutCx, int cutCy,
                               boolean expanded, int radPct, int storedWdp, int storedHdp) {
        return Nv153DiPure.top(screenW, screenH, d, statusBar, cutCx, cutCy, expanded, radPct, storedWdp, storedHdp);
    }


    static int sideNeed(int panelW, int cov, int sqW, float d) {
        int left = Math.round(7 * d) + cov + Math.round(6 * d);
        int right = sqRight(panelW, sqW, d) + Math.round(4 * d);
        return Math.max(left, right);
    }


    static int sqRight(int panelW, int sqW, float d) { return Math.max(Math.round(0.11f * panelW), sqW + Math.round(4 * d)); }


    static int floatMinW(int pillH, int gapPx, float d) {
        float tk = Nv152DiPure.textK(pillH / d);
        return Nv152DiPure.orbInset(pillH) + Nv152DiPure.orb(pillH) + Math.round(8 * d * tk) + Math.round(24 * d * tk)
                + gapPx + Math.round(4 * d * tk) + Math.round(40 * d * tk) + Math.round(6 * d * tk) + Nv152DiPure.waveW(pillH)
                + Nv152DiPure.padR(pillH);
    }


    static int floatW(int wantPx, int pillH, int gapPx, float d, int screenW) {
        int hi = screenW > 0 ? screenW - Math.round(16 * d) : Integer.MAX_VALUE;
        return Math.min(hi, Math.max(wantPx, floatMinW(pillH, gapPx, d)));
    }


    static float sideMinWdp(int storedHdp) { return 154f * Nv152DiPure.sideK(storedHdp); }


    static int sideWpx(int storedWdp, int storedHdp, float d, int screenW) {
        int w = Math.max(Math.round(Nv152DiPure.sideWdp(storedWdp) * d), (int) Math.ceil(sideMinWdp(storedHdp) * d));
        if (screenW > 0) w = Math.min(w, screenW - Math.round(16 * d));
        return w;
    }
}
