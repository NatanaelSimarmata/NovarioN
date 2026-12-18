package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * NovarioN 1.23 r31 pure logic (qa187). No Android classes. Public: cross-package rule.
 *  1 DI "Menempel di atas" sizes unified with the other positions: collapsed =
 *    Mengambang effective pill width/height (Ukuran pulau sliders, same caps),
 *    expanded content = the shared expanded card width (same formula/cap as
 *    Mengambang/Menempel di samping/Menyatu di tepi) — no own constants.
 *  2 Template "Lirik Multi-UI & Koran Editorial 3D": scene plan scales with song
 *    length (short = the r30 9 scenes; longer = varied extra UI/print scenes
 *    interleaved, then variant repeats), boundaries snapped to lyric phrases.
 *  3 Import fidelity: layout/motion/grade/transition enums + cell geometry for
 *    per-slot recreation, and cut detection that also catches same-grade beat
 *    edits (adjacent-peak + reference-drift, sustained) — the r30 threshold
 *    missed every early cut of Nova's sepia collage source (first slot 8.5 s).
 */
public final class Nv187Pure {
    private Nv187Pure() {}

    // ============================================================ 1: DI sizes
    /**
     * THE expanded card width (px) for every DI position — the exact formula
     * Nv137Di.place() used for Mengambang/samping/Menyatu (short edge - 20 dp,
     * capped 300 dp landscape / 372 dp portrait). Menempel di atas now uses it
     * too (content width), so all four positions match exactly.
     */
    public static int expandedCardW(int screenW, int screenH, float d) {
        if (screenW <= 0 || d <= 0f) return Math.max(1, screenW);
        int shortEdge = screenH > 0 ? Math.min(screenW, screenH) : screenW;
        boolean landscape = screenH > 0 && screenW > screenH;
        int cap = Math.round((landscape ? 300f : 372f) * d);
        return Math.max(1, Math.min(shortEdge - Math.round(20f * d), cap));
    }

    /** Expanded Menempel-di-atas panel width: shared card + its 4+4 dp content inset. */
    public static int topExpandedPanelW(int screenW, int screenH, float d) {
        int w = expandedCardW(screenW, screenH, d) + Math.round(8f * d);
        return Math.max(1, Math.min(w, Math.max(1, screenW)));   // flare shrinks in geometry, content stays cardW
    }

    /**
     * Collapsed Menempel-di-atas panel width: exactly the Mengambang pill's
     * effective width for the same Ukuran pulau sliders (Nv155DiPure.floatW —
     * slider width, raised only to the row minimum, capped screen - 16 dp).
     */
    public static int topCollapsedPanelW(int screenW, float d, int storedWdp, int storedHdp) {
        int want = Math.round(Nv148DiGeo.width(storedWdp) * d);
        int pillH = Math.round(Nv148DiGeo.height(storedHdp, 0) * d);
        return Nv155DiPure.floatW(want, pillH, Math.round(10f * d), d, screenW);
    }

    /** Collapsed Menempel-di-atas panel height: exactly the Tinggi pulau slider. */
    public static int topCollapsedH(float d, int storedHdp) {
        return Math.round(Nv148DiGeo.height(storedHdp, 0) * d);
    }

    // ============================================================ 2: koran scenes
    // r30 scenes keep ids 0..8 (Nv186Pure); r31 extra scenes:
    public static final int SC_CAL = 9, SC_NOTES = 10, SC_WEATHER = 11, SC_CHAT = 12,
            SC_GALLERY = 13, SC_MAG = 14, SC_TICKET = 15, SC_STICKY = 16, SC_BROWSER = 17,
            SC_EXTRA_N = 9, SC_ALL_N = 18;
    static final int[] CORE = {Nv186Pure.SC_PLAYER, Nv186Pure.SC_SEARCH, Nv186Pure.SC_FILES,
            Nv186Pure.SC_CODE, Nv186Pure.SC_MAPS, Nv186Pure.SC_QUICK, Nv186Pure.SC_SOCIAL};
    static final int[] EXTRA = {SC_CAL, SC_NOTES, SC_WEATHER, SC_CHAT, SC_GALLERY,
            SC_MAG, SC_TICKET, SC_STICKY, SC_BROWSER};
    /** Songs up to this keep the exact r30 9-scene plan. */
    public static final long KORAN_SHORT_MS = 45000;
    /** Target seconds per scene once scaling (varied, not stiff). */
    static final long KORAN_SCENE_MS = 4500;
    public static final int KORAN_MAX_SCENES = 40;

    /** How many scenes a song of dur ms gets (outro included in the count). */
    public static int koranSceneCount(long dur, boolean outroOn) {
        long d = Math.max(1000, dur);
        if (d <= KORAN_SHORT_MS) return Nv186Pure.SC_N;
        int n = (int) Math.round(d / (double) KORAN_SCENE_MS);
        return Math.max(Nv186Pure.SC_N + 1, Math.min(KORAN_MAX_SCENES, n));
    }

    /**
     * Scene sequence (ids) for dur: core UI scenes, extra scenes interleaved
     * after them in a fixed varied order, then variant repeats of core+extra
     * (renderer varies media/line per occurrence), newspaper near the end,
     * outro last. Short songs = r30 order exactly.
     */
    public static int[] koranSequence(long dur, boolean outroOn) {
        int n = koranSceneCount(dur, outroOn);
        int[] seq = new int[n];
        if (n == Nv186Pure.SC_N) {
            for (int i = 0; i < n; i++) seq[i] = i;
            return seq;
        }
        int tail = outroOn ? 2 : 1;                 // NEWS (+ OUTRO)
        int body = n - tail;
        // interleave core and extra: C E C E ... then remaining extras, then repeats
        List<Integer> pool = new ArrayList<Integer>();
        for (int i = 0; i < Math.max(CORE.length, EXTRA.length); i++) {
            if (i < CORE.length) pool.add(CORE[i]);
            if (i < EXTRA.length) pool.add(EXTRA[i]);
        }
        for (int i = 0; i < body; i++) seq[i] = pool.get(i % pool.size());
        seq[body] = Nv186Pure.SC_NEWS;
        if (outroOn) seq[body + 1] = Nv186Pure.SC_OUTRO;
        return seq;
    }

    /**
     * Scene plan {sceneIds, starts, ends} for dur. Boundaries are even by
     * weight (outro shorter, newspaper longer) then snapped to the nearest
     * lyric phrase start (lineStarts, may be null) within 35% of a scene
     * length, keeping order and a 1.2 s minimum scene.
     */
    public static long[][] koranPlan(long dur, boolean outroOn, long[] lineStarts) {
        long d = Math.max(1000, dur);
        int[] seq = koranSequence(d, outroOn);
        int n = seq.length;
        long[] ids = new long[n], s = new long[n], e = new long[n];
        if (n == Nv186Pure.SC_N) {                  // short: r30 bounds exactly
            long[][] b = Nv186Pure.bounds(d, outroOn);
            for (int i = 0; i < n; i++) { ids[i] = i; s[i] = b[0][i]; e[i] = b[1][i]; }
            return new long[][]{ids, s, e};
        }
        float[] w = new float[n];
        float sum = 0;
        for (int i = 0; i < n; i++) {
            w[i] = seq[i] == Nv186Pure.SC_OUTRO ? 0.7f : seq[i] == Nv186Pure.SC_NEWS ? 1.15f : 1f;
            sum += w[i];
        }
        float acc = 0;
        for (int i = 0; i < n; i++) {
            ids[i] = seq[i];
            s[i] = Math.round(d * acc / sum);
            acc += w[i];
            e[i] = Math.round(d * acc / sum);
        }
        e[n - 1] = d;
        // snap internal boundaries to lyric phrase starts
        if (lineStarts != null && lineStarts.length > 0) {
            long sceneLen = Math.max(1000, d / n);
            for (int i = 1; i < n; i++) {
                long want = s[i], best = -1, bestD = Long.MAX_VALUE;
                for (long ls : lineStarts) {
                    long dd = Math.abs(ls - want);
                    if (dd < bestD) { bestD = dd; best = ls; }
                }
                if (best > 0 && bestD <= sceneLen * 0.35f
                        && best >= s[i - 1] + 1200 && best <= e[i] - 1200) {
                    e[i - 1] = best;
                    s[i] = best;
                }
            }
        }
        return new long[][]{ids, s, e};
    }

    /** Plan index at t (clamped). */
    public static int koranAt(long[][] plan, long t) {
        int k = 0;
        for (int i = 0; i < plan[0].length; i++) if (t >= plan[1][i] && plan[2][i] > plan[1][i]) k = i;
        return k;
    }

    /** Occurrence number of plan[idx]'s scene id up to idx (0 = first showing). */
    public static int koranOcc(long[][] plan, int idx) {
        int occ = 0;
        for (int i = 0; i < idx && i < plan[0].length; i++) if (plan[0][i] == plan[0][idx]) occ++;
        return occ;
    }

    /** Whip-pan {dxFrac, streakAlpha} near the nearest plan boundary (320 ms window). */
    public static float[] koranWhip(long[][] plan, long t) {
        long best = Long.MAX_VALUE;
        for (int i = 1; i < plan[0].length; i++) {
            if (plan[2][i] <= plan[1][i]) continue;
            long dt = t - plan[1][i];
            if (Math.abs(dt) < Math.abs(best)) best = dt;
        }
        if (best == Long.MAX_VALUE || Math.abs(best) > 160) return new float[]{0f, 0f};
        float x = best / 160f;
        float dx = 0.06f * (x < 0 ? -Nv186Pure.ease(-x) : Nv186Pure.ease(x));
        float a = 1f - Math.abs(x);
        return new float[]{dx, a * a};
    }

    /** Fade-to-black alpha from the plan's outro (or last 700 ms without outro). */
    public static float koranFade(long[][] plan, long t, long dur, boolean outroOn) {
        if (dur <= 0) return 0f;
        if (outroOn && plan[0].length > 0) {
            int last = plan[0].length - 1;
            long s = plan[1][last], len = Math.max(1, dur - s);
            float p = (t - s) / (float) len;
            return p <= 0.55f ? 0f : Math.min(1f, (p - 0.55f) / 0.45f);
        }
        long left = dur - t;
        return left >= 700 ? 0f : Math.min(1f, (700 - left) / 700f);
    }

    // ============================================================ 3: import enums
    public static final int L_FULL = 0, L_LETTER = 1, L_SPLIT_H = 2, L_SPLIT_V = 3,
            L_COLLAGE3 = 4, L_COLLAGE4 = 5, L_PIP = 6, L_CENTER = 7, L_N = 8;
    public static final int MO_NONE = 0, MO_ZOOM_IN = 1, MO_ZOOM_OUT = 2, MO_PAN_L = 3,
            MO_PAN_R = 4, MO_FLASH = 5, MO_SHAKE = 6, MO_GLITCH = 7, MO_N = 8;
    public static final int GR_NONE = 0, GR_DARK_SEPIA = 1, GR_BW = 2, GR_VIVID = 3,
            GR_WARM = 4, GR_COOL = 5, GR_N = 6;
    public static final int TR_NONE = 0, TR_FADE = 1, TR_ZOOM = 2, TR_SLIDE = 3,
            TR_FLASH = 4, TR_GLITCH = 5, TR_N = 6;

    static String key(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    /** Gemini layout wording -> L_* (unknown = full frame, never a generic collage). */
    public static int layoutOf(String s) {
        String k = key(s);
        if (k.contains("collage4") || k.contains("grid4") || k.contains("quad")) return L_COLLAGE4;
        if (k.contains("collage") || k.contains("grid") || k.contains("mosaic")) return L_COLLAGE3;
        if (k.contains("splith") || k.contains("topbottom") || k.contains("stack")) return L_SPLIT_H;
        if (k.contains("splitv") || k.contains("sidebyside") || k.contains("leftright")) return L_SPLIT_V;
        if (k.contains("split")) return L_SPLIT_H;
        if (k.contains("pip") || k.contains("pictureinpicture") || k.contains("inset")) return L_PIP;
        if (k.contains("letterbox") || k.contains("bars") || k.contains("cinematic")) return L_LETTER;
        if (k.contains("center") || k.contains("tile") || k.contains("card") || k.contains("framed")) return L_CENTER;
        return L_FULL;
    }

    public static int motionOf(String s) {
        String k = key(s);
        if (k.contains("zoomin") || k.contains("pushin") || k.contains("grow") || k.contains("scaleup")) return MO_ZOOM_IN;
        if (k.contains("zoomout") || k.contains("pullout") || k.contains("shrink") || k.contains("scaledown")) return MO_ZOOM_OUT;
        if (k.contains("panleft") || k.contains("slideleft") || k.contains("kenburnsleft")) return MO_PAN_L;
        if (k.contains("panright") || k.contains("slideright") || k.contains("kenburns")) return MO_PAN_R;
        if (k.contains("flash") || k.contains("strobe") || k.contains("flicker")) return MO_FLASH;
        if (k.contains("shake") || k.contains("vibrat")) return MO_SHAKE;
        if (k.contains("glitch") || k.contains("rgb")) return MO_GLITCH;
        if (k.contains("zoom") || k.contains("scale")) return MO_ZOOM_IN;
        if (k.contains("pan")) return MO_PAN_R;
        return MO_NONE;
    }

    public static int gradeOf(String s) {
        String k = key(s);
        if (k.contains("sepia") || k.contains("dark") || k.contains("moody") || k.contains("vintage")
                || k.contains("brown") || k.contains("film")) return GR_DARK_SEPIA;
        if (k.contains("bw") || k.contains("blackwhite") || k.contains("mono") || k.contains("grayscale")) return GR_BW;
        if (k.contains("vivid") || k.contains("saturat") || k.contains("colorful") || k.contains("neon")) return GR_VIVID;
        if (k.contains("warm") || k.contains("golden") || k.contains("orange")) return GR_WARM;
        if (k.contains("cool") || k.contains("blue") || k.contains("cold")) return GR_COOL;
        return GR_NONE;
    }

    public static int transOf(String s) {
        String k = key(s);
        if (k.contains("flash") || k.contains("strobe") || k.contains("white")) return TR_FLASH;
        if (k.contains("glitch")) return TR_GLITCH;
        if (k.contains("zoom") || k.contains("scale") || k.contains("punch")) return TR_ZOOM;
        if (k.contains("slide") || k.contains("whip") || k.contains("pan") || k.contains("swipe")) return TR_SLIDE;
        if (k.contains("fade") || k.contains("dissolve") || k.contains("cross")) return TR_FADE;
        if (k.contains("cut") || k.contains("hard") || k.contains("none")) return TR_NONE;
        return TR_NONE;
    }

    public static int normLayout(int v) { return v >= 0 && v < L_N ? v : L_FULL; }
    public static int normMotion(int v) { return v >= 0 && v < MO_N ? v : MO_NONE; }
    public static int normGrade(int v) { return v >= 0 && v < GR_N ? v : GR_NONE; }
    public static int normTrans(int v) { return v >= 0 && v < TR_N ? v : TR_NONE; }

    /**
     * Media cells {x, y, w, h} (frame fractions) a layout expands into; each
     * cell becomes one replaceable slot layer, cover-cropped into its cell.
     * cx/cy = classified media centre (used by CENTER/PIP).
     */
    public static float[][] cells(int layout, float cx, float cy, float s) {
        float g = 0.012f;   // gutter between collage cells
        switch (normLayout(layout)) {
            case L_SPLIT_H:
                return new float[][]{{0, 0, 1, 0.5f - g / 2}, {0, 0.5f + g / 2, 1, 0.5f - g / 2}};
            case L_SPLIT_V:
                return new float[][]{{0, 0, 0.5f - g / 2, 1}, {0.5f + g / 2, 0, 0.5f - g / 2, 1}};
            case L_COLLAGE3:
                return new float[][]{{0, 0, 0.62f - g / 2, 1},
                        {0.62f + g / 2, 0, 0.38f - g / 2, 0.5f - g / 2},
                        {0.62f + g / 2, 0.5f + g / 2, 0.38f - g / 2, 0.5f - g / 2}};
            case L_COLLAGE4:
                return new float[][]{{0, 0, 0.5f - g / 2, 0.5f - g / 2},
                        {0.5f + g / 2, 0, 0.5f - g / 2, 0.5f - g / 2},
                        {0, 0.5f + g / 2, 0.5f - g / 2, 0.5f - g / 2},
                        {0.5f + g / 2, 0.5f + g / 2, 0.5f - g / 2, 0.5f - g / 2}};
            case L_PIP:
                return new float[][]{{0, 0, 1, 1}, {0.58f, 0.62f, 0.38f, 0.30f}};
            case L_LETTER:
                return new float[][]{{0, 0.16f, 1, 0.68f}};
            case L_CENTER: {
                float w = Math.max(0.2f, Math.min(1f, s <= 0 ? 0.82f : s));
                float h = Math.max(0.2f, Math.min(1f, w * 1.15f));
                float x = Math.max(0f, Math.min(1f - w, cx - w / 2f));
                float y = Math.max(0f, Math.min(1f - h, cy - h / 2f));
                return new float[][]{{x, y, w, h}};
            }
            default:
                return new float[][]{{0, 0, 1, 1}};
        }
    }

    /** Layer in-animation (Nv156VidPure A_*) for a transition enum. */
    public static int ainOf(int trans) {
        switch (normTrans(trans)) {
            case TR_FADE: case TR_FLASH: case TR_GLITCH: return 1;   // A_FADE
            case TR_ZOOM: return 3;                                    // A_POP
            case TR_SLIDE: return 4;                                   // A_SLIDE
            default: return 0;                                         // A_NONE (hard cut)
        }
    }

    /** Continuous motion for a transition when Gemini gave no motion. */
    public static int motionForTrans(int trans) {
        switch (normTrans(trans)) {
            case TR_FLASH: return MO_FLASH;
            case TR_GLITCH: return MO_GLITCH;
            case TR_ZOOM: return MO_ZOOM_IN;
            default: return MO_NONE;
        }
    }

    /**
     * DSP-only grade from a slot's mean colour (0..255): dark warm = sepia,
     * near-grey = bw, strong blue = cool, else none. Honest on-device guess
     * used only when Gemini classification is unavailable.
     */
    public static int gradeFromMean(float r, float g, float b) {
        float mx = Math.max(r, Math.max(g, b)), mn = Math.min(r, Math.min(g, b));
        if (mx <= 0) return GR_NONE;
        if (mx - mn < 12f && mx < 200f) return GR_BW;
        if (r > b * 1.28f && mx < 175f) return GR_DARK_SEPIA;
        if (b > r * 1.25f) return GR_COOL;
        if (r > b * 1.35f) return GR_WARM;
        return GR_NONE;
    }

    // ============================================================ 3b: cut detection
    /** Frame difference 0..1 of two same-length grayscale thumbnails. */
    public static float frameDiff(int[] a, int[] b) {
        if (a == null || b == null || a.length == 0 || a.length != b.length) return 0f;
        long sum = 0;
        for (int i = 0; i < a.length; i++) sum += Math.abs(a[i] - b[i]);
        return sum / (255f * a.length);
    }

    /**
     * Cut times (ms) from grayscale thumbnails sampled every stepMs.
     * Two detectors merged (min gap 300 ms):
     *  - adjacent-frame peaks above an adaptive threshold (floor lowered from
     *    r30's 0.16 — same-grade edits peak at 0.09..0.14);
     *  - reference drift: frame stays >0.10 away from the slot's first frame
     *    for 2 samples (catches collage builds / crossfades / slow zooms that
     *    never spike; a 1-sample flash does not trigger it).
     * Verified on Nova's r30 videos: source sepia collage cuts at
     * 0.8/1.6/2.4/3.2 s... (r30 found nothing before 8.3 s).
     */
    public static List<Long> detectCuts(List<int[]> frames, long stepMs, long durMs) {
        List<Long> out = new ArrayList<Long>();
        if (frames == null || frames.size() < 3 || stepMs <= 0 || durMs <= 0) return out;
        int n = frames.size();
        float[] diffs = new float[n - 1];
        for (int i = 0; i < n - 1; i++) diffs[i] = frameDiff(frames.get(i), frames.get(i + 1));
        float[] sorted = diffs.clone();
        java.util.Arrays.sort(sorted);
        float med = sorted[sorted.length / 2];
        float[] dev = new float[sorted.length];
        for (int i = 0; i < sorted.length; i++) dev[i] = Math.abs(sorted[i] - med);
        java.util.Arrays.sort(dev);
        float mad = dev[dev.length / 2];
        float thr = Math.max(0.08f, med + Math.max(0.05f, 4f * mad));
        List<Long> cand = new ArrayList<Long>();
        for (int i = 0; i < diffs.length; i++) {
            if (diffs[i] < thr) continue;
            float prev = i > 0 ? diffs[i - 1] : 0f;
            float next = i + 1 < diffs.length ? diffs[i + 1] : 0f;
            if (diffs[i] >= prev && diffs[i] >= next) cand.add((i + 1) * stepMs);
        }
        int ref = 0, last = 0;
        for (int i = 1; i < n - 1; i++) {
            if (i - last >= 3 && frameDiff(frames.get(ref), frames.get(i)) > 0.10f
                    && frameDiff(frames.get(ref), frames.get(i + 1)) > 0.085f) {
                cand.add(i * stepMs);
                ref = i;
                last = i;
                i += 2;
            }
        }
        Collections.sort(cand);
        for (long t : cand) {
            if (t < 300 || t > durMs - 300) continue;
            if (!out.isEmpty() && t - out.get(out.size() - 1) < 300) continue;
            out.add(t);
        }
        return out;
    }
}
