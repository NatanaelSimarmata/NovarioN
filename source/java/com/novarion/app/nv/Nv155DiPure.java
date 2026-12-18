package com.novarion.app.nv;

/**
 * NovarioN 1.23 r4 (worker di) — Nova's suggestion (r3 test 17:37): "ukuran pulau bisa diatur lebar & tingginya".
 *
 * Evidence (r3 code): the "Ukuran pulau" sliders Lebar / Tinggi (prefs di148_w / di148_h, 151..300 / 40..70 dp, default
 * 225 x 45) already existed, but "Menempel di atas" — the DEFAULT position since 1.23 r2 — ignored them completely:
 * Nv153DiPure.top() used a fixed 77 % screen width and a fixed 64 dp height. In Mengambang / Menempel di samping they
 * worked, but at small widths the content was clipped (side card controls need 154 dp x k, the pill row needs room for
 * orb + title + camera gap + time + waveform).
 *
 * This class (pure, no android.*; VM-tested in qa155/di) maps the SAME two prefs onto every mode:
 *  - top panel: width x (W / 225), height x (H / 45); at 225 x 45 the geometry is identical to Nv153DiPure.top (tested);
 *  - floating pill: effective width never below what the row needs (no clipped text), never wider than the screen - 16 dp;
 *  - side card: never narrower than its controls row; never wider than the screen - 16 dp;
 *  - every corner radius <= half the height.
 * All sizes in px unless the name says dp.
 */
final class Nv155DiPure {
    private Nv155DiPure() {}

    static final float TOP_FRAC = 0.77f, TOP_FRAC_E = 0.92f;

    static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(Math.max(lo, hi), v)); }

    /** Width scale (1 at the 225 dp default; 0.67 .. 1.33 over the slider range). */
    static float kw(int storedWdp) { return Nv148DiGeo.width(storedWdp) / (float) Nv148DiGeo.W_DEF; }
    /** Height scale (1 at the 45 dp default; 0.89 .. 1.56 over the slider range). */
    static float kh(int storedHdp) { return Nv148DiGeo.height(storedHdp, 0) / (float) Nv148DiGeo.H_DEF; }

    /** Corner radius never larger than half the height (pill / panel stays a proper capsule). */
    static float capRadius(float r, float h) { return h <= 0 ? r : Math.min(r, h / 2f); }

    // ================================================================== "Menempel di atas"
    /**
     * Nv153DiPure.top with the size sliders applied (stored dp values, <= 0 = default). The camera pill keeps its height
     * proportional (28..48 dp, never smaller than the camera needs), the collapsed panel width follows "Lebar" but is
     * never too narrow for cover | pill | squiggle and never wider than the screen; the expanded panel is never narrower
     * than the collapsed one. The pill width/height are the same in both states (no jump while expanding).
     */
    static Nv153DiPure.Top top(int screenW, float d, int statusBar, int cutCx, int cutCy, boolean expanded, int radPct,
                               int storedWdp, int storedHdp) {
        return top(screenW, 0, d, statusBar, cutCx, cutCy, expanded, radPct, storedWdp, storedHdp);
    }

    /** r31: one unified geometry for every slider value (Nv153DiPure.top with
     *  Nv187Pure shared sizes) — sliders size Menempel di atas exactly like
     *  Mengambang (width/height direct), expanded card = shared card width
     *  scaled by Ukuran pulau in Nv137Di.shape like the other positions. */
    static Nv153DiPure.Top top(int screenW, int screenH, float d, int statusBar, int cutCx, int cutCy,
                               boolean expanded, int radPct, int storedWdp, int storedHdp) {
        return Nv153DiPure.top(screenW, screenH, d, statusBar, cutCx, cutCy, expanded, radPct, storedWdp, storedHdp);
    }

    /** Room each side of the camera pill must keep in the collapsed panel: cover (+7 / 6 dp) on the left, squiggle
     *  (11 % of the panel + 4 dp) on the right — the larger of both, since the pill sits in the middle. */
    static int sideNeed(int panelW, int cov, int sqW, float d) {
        int left = Math.round(7 * d) + cov + Math.round(6 * d);
        int right = sqRight(panelW, sqW, d) + Math.round(4 * d);
        return Math.max(left, right);
    }

    /** Distance of the squiggle's left edge from the panel's right edge: 11 % of the panel (r3), but the (scaled)
     *  squiggle always stays inside the panel. */
    static int sqRight(int panelW, int sqW, float d) { return Math.max(Math.round(0.11f * panelW), sqW + Math.round(4 * d)); }

    // ================================================================== "Mengambang" pill
    /** Minimum pill width (px) so the row (Nv137DiView.geometry: inset | orb | 8 | title | camera gap | 4 + time | 6 + wave
     *  | padR) shows at least ~24 dp x k of the title (marquee) and never clips the time / waveform. */
    static int floatMinW(int pillH, int gapPx, float d) {
        float tk = Nv152DiPure.textK(pillH / d);
        return Nv152DiPure.orbInset(pillH) + Nv152DiPure.orb(pillH) + Math.round(8 * d * tk) + Math.round(24 * d * tk)
                + gapPx + Math.round(4 * d * tk) + Math.round(40 * d * tk) + Math.round(6 * d * tk) + Nv152DiPure.waveW(pillH)
                + Nv152DiPure.padR(pillH);
    }

    /** Effective pill width (px) for the stored "Lebar" (px): >= floatMinW, <= screen - 16 dp. */
    static int floatW(int wantPx, int pillH, int gapPx, float d, int screenW) {
        int hi = screenW > 0 ? screenW - Math.round(16 * d) : Integer.MAX_VALUE;
        return Math.min(hi, Math.max(wantPx, floatMinW(pillH, gapPx, d)));
    }

    // ================================================================== "Menempel di samping" card
    /** Side card minimum width (dp): controls row 34 + 8 + 52 + 8 + 34 = 136 dp x k plus paddings 11 + 7 dp x k. */
    static float sideMinWdp(int storedHdp) { return 154f * Nv152DiPure.sideK(storedHdp); }

    /** Side card width px: 70 % of "Lebar" (Nv152DiPure.sideWdp), but never narrower than its controls, <= screen - 16 dp. */
    static int sideWpx(int storedWdp, int storedHdp, float d, int screenW) {
        int w = Math.max(Math.round(Nv152DiPure.sideWdp(storedWdp) * d), (int) Math.ceil(sideMinWdp(storedHdp) * d));
        if (screenW > 0) w = Math.min(w, screenW - Math.round(16 * d));
        return w;
    }
}
