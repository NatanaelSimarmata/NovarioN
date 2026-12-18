package com.novarion.app.nv;

/**
 * NovarioN 1.23 r8 (worker tmpl, items 7 + 8 + Nova 12:27): pure logic, no android.* — unit-tested
 * in qa159/tmpl.
 *
 * Item 7: the export sheet's INITIAL frame rate for lyric (built-in) templates is 120 FPS. It is a
 * separate remembered choice ("sel_lyr" in Nv156Ex): the first lyric-template export opens at 120,
 * whatever the user then picks is remembered for lyric templates, and the normal export choice
 * (Standar / Gaya Spotify / Poster / old lyric video) keeps its old default (30) untouched.
 *
 * Nova 12:27: every template's lyrics are adjustable (on/off, font, colour, size, vertical
 * position). Defaults are neutral (template's own look); Yin-Yang had no lyrics at all, so its
 * lyric line is opt-in (default off, old projects look unchanged). The Visualizer's r7 lyric
 * toggle (fx bit 28) stays honoured: lyrics show only when both allow it.
 *
 * Item 8: Visualizer redo geometry — a rounder ring whose bass spike points UP (like the
 * reference) instead of a tall oval, longer radial spectrum bars, a much stronger bass shake,
 * a background photo that stays clearly visible (brightness adjustable), a bigger silhouette and
 * far subtler fog / foreground petals (r7's fog ellipses covered the scene).
 */
public final class Nv159TmplPure {
    private Nv159TmplPure() {}

    // ------------------------------------------------------------------ item 7: export FPS default
    /** Index of 120 in Nv156ExPure.FPS {24,30,45,60,120}. */
    public static final int FPS120_IDX = 4;

    /**
     * Initial export selection. saved = the remembered string for THIS kind of export (null = never
     * chosen). Lyric template + nothing saved yet -> 1080p / 120 FPS / 12 Mbps; anything else ->
     * exactly the old behaviour (saved choice, else 1080p / 30 FPS / 12 Mbps).
     */
    public static Nv156ExPure.Sel initialSel(boolean lyricTpl, String saved) {
        if (saved != null && saved.trim().length() > 0) return Nv156ExPure.dec(saved);
        Nv156ExPure.Sel s = new Nv156ExPure.Sel();
        if (lyricTpl) s.f = FPS120_IDX;
        return s;
    }

    /** Preference key holding the remembered choice of this kind of export. */
    public static String selKey(boolean lyricTpl) { return lyricTpl ? "sel_lyr" : "sel"; }

    // ------------------------------------------------------------------ lyric settings (all templates)
    public static final int LYR_UNSET = -1, LYR_OFF = 0, LYR_ON = 1;
    public static final int SIZE_MIN = 50, SIZE_MAX = 200, SIZE_DEF = 100;
    public static final int Y_MIN = -30, Y_MAX = 30;   // percent of frame height

    /** Templates that drew lyrics before r8 (default on). Yin-Yang gains an opt-in lyric line. */
    public static boolean lyricDefaultOn(String id) { return !"yy".equals(id); }

    /**
     * Effective lyric visibility. lyrOn = user choice (-1 unset / 0 off / 1 on); vizFxOn = the
     * Visualizer's r7 fx-bit-28 toggle (pass true for every other template).
     */
    public static boolean lyricOn(String id, int lyrOn, boolean vizFxOn) {
        if (!vizFxOn) return false;
        if (lyrOn == LYR_OFF) return false;
        if (lyrOn == LYR_ON) return true;
        return lyricDefaultOn(id);
    }

    /** Font index: -1 = the template's own font, 0..6 = bundled lyric fonts (Nv122Font). */
    public static int normFont(int f) { return f >= 0 && f < 7 ? f : -1; }
    /** Lyric size percent, clamped. */
    public static int normSize(int v) { return v < SIZE_MIN ? SIZE_MIN : v > SIZE_MAX ? SIZE_MAX : v; }
    /** Vertical offset percent of H, clamped. */
    public static int normY(int v) { return v < Y_MIN ? Y_MIN : v > Y_MAX ? Y_MAX : v; }
    public static float sizeScale(int v) { return normSize(v) / 100f; }
    public static float yFrac(int v) { return normY(v) / 100f; }

    /** Colour: 0 = template's own colour; any picked colour is forced opaque. */
    public static int normCol(int c) { return c == 0 ? 0 : c | 0xFF000000; }
    /** Picked colour or the template default. */
    public static int colOr(int picked, int def) { return picked == 0 ? def : picked | 0xFF000000; }

    // ------------------------------------------------------------------ item 8: Visualizer redo
    /** Background-photo brightness percent (Overlay slider): 100 = photo as-is, 0 = almost black. */
    public static final int VIZ_BG_DEF = 75, VIZ_BG_MIN = 10, VIZ_BG_MAX = 100;
    /** Silhouette size percent (Overlay slider). */
    public static final int VIZ_SIL_DEF = 100, VIZ_SIL_MIN = 60, VIZ_SIL_MAX = 140;

    public static int normVizBg(int v) { return v < VIZ_BG_MIN ? VIZ_BG_MIN : v > VIZ_BG_MAX ? VIZ_BG_MAX : v; }
    public static int normVizSil(int v) { return v < VIZ_SIL_MIN ? VIZ_SIL_MIN : v > VIZ_SIL_MAX ? VIZ_SIL_MAX : v; }

    /**
     * Darkening overlay alpha (0..255) over the background photo for a brightness percent.
     * r7 stacked alpha 150 + 105 (~199 effective) and washed the photo out; the default 75 now
     * gives ~64, so the photo stays clearly visible behind the silhouette/ring, and 100 gives 0.
     */
    public static int vizBgShade(int brightnessPct) {
        int b = normVizBg(brightnessPct);
        return Math.round((100 - b) / 100f * 255f);
    }

    /**
     * Ring radius for band value v at ring position p (0 = top, clockwise). The reference blob is
     * round with ONE tall sharp bass spike at the top and modest undulations elsewhere; r7 mapped
     * bass to top AND bottom with +62%, making a tall narrow oval. Now: a compressed all-round
     * lift (+30% max) plus a top-only spike (+55% of the bass value, falling off with angular
     * distance from the top) so the silhouette of the ring matches the reference.
     */
    public static float ringR(float baseR, float v, float bass, float hit, float p) {
        float vv = Nv158VizPure.clamp01(v);
        float lift = 0.30f * (float) Math.pow(vv, 1.25);
        float d = Math.min(p, 1f - p);                    // angular distance from the top, 0..0.5
        float spike = 0.55f * (float) Math.pow(Nv158VizPure.clamp01(bass), 1.4)
                * (float) Math.exp(-(d * d) / (2f * 0.055f * 0.055f));
        return baseR * (1f + lift + spike + 0.04f * Nv158VizPure.clamp01(hit));
    }

    /** Radial spectrum bar length (fraction of base R) for band value v: long and aggressive. */
    public static float barLen(float v) {
        return 0.10f + 0.62f * (float) Math.pow(Nv158VizPure.clamp01(v), 1.15);
    }

    /** Number of radial bars around the ring. */
    public static final int BARS = 72;

    /** Zoom pulse on bass hits (r7: 4.5% — Nova felt no shake; r8: up to ~8%). */
    public static float zoom(float hit, float level) {
        return 1f + 0.068f * Nv158VizPure.clamp01(hit) + 0.016f * Nv158VizPure.clamp01(level);
    }

    /**
     * Camera shake offset (fractions of W) into out[2]: value noise scaled by the hit envelope.
     * r7 amplitude was 0.45% of W (invisible); r8 is 1.35% of W at a full hit (~15 px at 1080 wide)
     * with a faster noise step so it reads as a shake, not a drift. Still 0 without a bass hit.
     */
    public static void shake(long seed, long t, float hit, float[] out) {
        float amp = 0.0135f * Nv158VizPure.clamp01(hit);
        out[0] = (noise(seed, t, 1) - 0.5f) * 2f * amp;
        out[1] = (noise(seed, t, 2) - 0.5f) * 2f * amp;
    }
    /** Small rotational shake (degrees) on bass hits, same noise family. */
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

    /**
     * Fog strength multiplier vs r7. r7 drew 6 banks of rx up to 0.72W with layered alpha summing
     * to ~0.35 — huge opaque ellipses covering the silhouette. r8 fog is a thin low haze.
     */
    public static float fogAlpha(float base, boolean front) {
        return base * (front ? 0.30f : 0.45f);
    }
    /** Foreground petal alpha multiplier vs r7 (petals stay, but no longer cover the ring). */
    public static float petalAlpha(float base) { return base * 0.55f; }

    // ------------------------------------------------------------------ audit tables (Nova 12:27)
    /** Every template card id in chooser order (mirrors Nv152VtUi.CARDS). */
    public static final String[] ALL_TEMPLATES = {"std", "spot", "yy", "prof", "kar", "rain", "code", "cd", "viz", "koran"};   // r30

    /** Built-in (lyric) template = gets the 120 FPS initial export default + shared lyric controls. */
    public static boolean isLyricTemplate(String id) {
        return id != null && !"std".equals(id) && !"spot".equals(id)
                && java.util.Arrays.asList(ALL_TEMPLATES).contains(id);
    }
}
