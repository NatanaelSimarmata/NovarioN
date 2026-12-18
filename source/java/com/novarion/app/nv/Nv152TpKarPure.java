package com.novarion.app.nv;

/**
 * NovarioN 1.23 (C25–C27, worker r2): pure timing / layout math shared by the built-in template renderers
 * {@link Nv152TpKar} (Lirik Karakter), {@link Nv152TpRain} (Hujan Sinematik) and {@link Nv152TpCode} (Kode).
 * No android.* here so it can be unit-tested on the JVM (qa152/r2). Everything is allocation-free per call
 * (callers pass reusable output arrays) and never throws on null / short arrays.
 */
public final class Nv152TpKarPure {
    private Nv152TpKarPure() {}

    // ---------------------------------------------------------------- easing
    public static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
    public static float lerp(float a, float b, float f) { return a + (b - a) * f; }
    public static float smooth(float v) { v = clamp01(v); return v * v * (3f - 2f * v); }
    public static float easeOut(float v) { v = clamp01(v); float u = 1f - v; return 1f - u * u * u; }
    public static float easeInOut(float v) {
        v = clamp01(v);
        if (v < 0.5f) return 4f * v * v * v;
        float u = -2f * v + 2f;
        return 1f - u * u * u / 2f;
    }
    /** Small overshoot pop (0 → ~1.08 → 1). */
    public static float easeOutBack(float v) {
        v = clamp01(v);
        float c1 = 1.70158f, c3 = c1 + 1f, u = v - 1f;
        return 1f + c3 * u * u * u + c1 * u * u;
    }

    /** Global fade from / to black; 1 = fully visible. dur<=0 → no fade-out. */
    public static float fade(long t, long dur, long fadeIn, long fadeOut) {
        float a = fadeIn > 0 ? clamp01(t / (float) fadeIn) : 1f;
        if (dur > 0 && fadeOut > 0) a = Math.min(a, clamp01((dur - t) / (float) fadeOut));
        return a;
    }

    // ---------------------------------------------------------------- lyric lines
    /** Index of the last line with start <= t; -1 before the first line or when there are no lines. */
    public static int lineAt(long[] ls, long t) {
        if (ls == null || ls.length == 0 || t < ls[0]) return -1;
        int lo = 0, hi = ls.length - 1, r = -1;
        while (lo <= hi) {
            int m = (lo + hi) >>> 1;
            if (ls[m] <= t) { r = m; lo = m + 1; } else hi = m - 1;
        }
        return r;
    }

    /** Effective end of line i: le[i] when valid (> start), else the next start, else start + 4 s; never past the next start. */
    public static long lineEnd(long[] ls, long[] le, int i) {
        if (ls == null || i < 0 || i >= ls.length) return 0;
        long s = ls[i];
        long nx = i + 1 < ls.length ? ls[i + 1] : Long.MAX_VALUE;
        long e;
        if (le != null && i < le.length && le[i] > s) e = le[i];
        else e = nx == Long.MAX_VALUE ? s + 4000 : nx;
        if (nx > s && e > nx) e = nx;
        if (e <= s) e = s + 1;
        return e;
    }

    /** Alpha of a line shown over [s, e]: fades in over fi after s, fades out over fo after e. */
    public static float lineAlpha(long s, long e, long t, long fi, long fo) {
        if (t < s) return 0f;
        float a = fi > 0 ? clamp01((t - s) / (float) fi) : 1f;
        if (t > e) a *= 1f - (fo > 0 ? clamp01((t - e) / (float) fo) : 1f);
        return a;
    }

    /**
     * Start of the vocal "block" line i belongs to: walks back while the gap between a line's end and the next
     * line's start is below {@code gap} ms. Used for the entrance of the icon / first line after a pause.
     */
    public static int blockStart(long[] ls, long[] le, int i, long gap) {
        if (ls == null || i < 0 || i >= ls.length) return -1;
        int j = i;
        while (j > 0 && ls[j] - lineEnd(ls, le, j - 1) < gap) j--;
        return j;
    }

    /** True when the time arrays carry valid per-word timing for n words. */
    public static boolean wordTimed(long[] ws, long[] we, int n) {
        if (ws == null || we == null || n <= 0 || ws.length < n || we.length < n) return false;
        for (int k = 0; k < n; k++) if (we[k] < ws[k]) return false;
        return true;
    }

    /**
     * Karaoke progress per word (0..1) into out[0..n-1]. With valid word timing uses ws/we; otherwise spreads the
     * words across [s, s + 0.92·(e−s)] proportionally to their length (+1 for the space) so the fill finishes just
     * before the line ends.
     */
    public static void wordProgress(int n, int[] len, long[] ws, long[] we, long s, long e, long t, float[] out) {
        if (out == null) return;
        if (n > out.length) n = out.length;
        if (n <= 0) return;
        if (wordTimed(ws, we, n)) {
            for (int k = 0; k < n; k++) {
                long d = we[k] - ws[k];
                out[k] = d <= 0 ? (t >= ws[k] ? 1f : 0f) : clamp01((t - ws[k]) / (float) d);
            }
            return;
        }
        int total = 0;
        for (int k = 0; k < n; k++) total += Math.max(1, len == null || k >= len.length ? 1 : len[k]) + 1;
        float span = Math.max(1f, (e - s) * 0.92f);
        float pos = (t - s) / span * total; // in "chars"
        int acc = 0;
        for (int k = 0; k < n; k++) {
            int w = Math.max(1, len == null || k >= len.length ? 1 : len[k]) + 1;
            out[k] = clamp01((pos - acc) / w);
            acc += w;
        }
    }

    /** Splits on whitespace (any run), dropping empty pieces. Never null. */
    public static String[] splitWords(String s) {
        if (s == null) return new String[0];
        String tr = s.trim();
        if (tr.length() == 0) return new String[0];
        return tr.split("\\s+");
    }

    /**
     * Greedy wrap of n words (widths w, space width sp) into rows of at most max width.
     * rowOut[k] = row of word k, xOut[k] = x offset of word k inside its row; rowW[r] = row width (may be null).
     * Returns the row count (>=1 when n>0). A single word wider than max gets its own row.
     */
    public static int wrap(float[] w, int n, float sp, float max, int[] rowOut, float[] xOut, float[] rowW) {
        if (n <= 0 || w == null) return 0;
        int row = 0;
        float x = 0f;
        for (int k = 0; k < n; k++) {
            float ww = w[k];
            if (k > 0 && x > 0f && x + sp + ww > max) {
                if (rowW != null && row < rowW.length) rowW[row] = x;
                row++;
                x = 0f;
            }
            if (x > 0f) x += sp;
            if (xOut != null) xOut[k] = x;
            if (rowOut != null) rowOut[k] = row;
            x += ww;
        }
        if (rowW != null && row < rowW.length) rowW[row] = x;
        return row + 1;
    }

    // ---------------------------------------------------------------- rhythm
    /** Mean beat period in ms (beats spacing, else 60000/bpm, else 500 = 120 BPM). Clamped 250..2000. */
    public static float beatPeriod(long[] beats, float bpm) {
        float p;
        if (beats != null && beats.length >= 2 && beats[beats.length - 1] > beats[0]) p = (beats[beats.length - 1] - beats[0]) / (float) (beats.length - 1);
        else if (bpm > 0f) p = 60000f / bpm;
        else p = 500f;
        return Math.max(250f, Math.min(2000f, p));
    }

    /** Time of the last beat <= t (fallback grid from origin when beats null/empty). Long.MIN_VALUE if none yet. */
    public static long lastBeat(long[] beats, long t, long origin, float bpm) {
        if (beats == null || beats.length == 0) {
            float p = beatPeriod(null, bpm);
            if (t < origin) return Long.MIN_VALUE;
            long i = (long) ((t - origin) / p);
            return origin + (long) (i * p);
        }
        if (t < beats[0]) return Long.MIN_VALUE;
        int lo = 0, hi = beats.length - 1, r = 0;
        while (lo <= hi) {
            int m = (lo + hi) >>> 1;
            if (beats[m] <= t) { r = m; lo = m + 1; } else hi = m - 1;
        }
        return beats[r];
    }

    /** Beat pulse 1 on the beat decaying exponentially with time constant tau ms; 0 before the first beat. */
    public static float beatPulse(long[] beats, long t, long origin, float bpm, float tau) {
        long b = lastBeat(beats, t, origin, bpm);
        if (b == Long.MIN_VALUE) return 0f;
        float d = (t - b);
        if (d < 0f) return 0f;
        return (float) Math.exp(-d / Math.max(1f, tau));
    }

    // ---------------------------------------------------------------- deterministic random
    /** splitmix64-based hash → [0,1). Same (seed, i) always gives the same value. */
    public static float rnd(long seed, long i) {
        long z = seed + 0x9E3779B97F4A7C15L * (i + 1);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return (z >>> 40) / (float) (1L << 24);
    }

    // ---------------------------------------------------------------- colour
    /** Average of ARGB pixels (alpha-weighted), then saturation boosted and lifted so it can serve as a light tint. */
    public static int tintFrom(int[] px, int n, int fallback) {
        if (px == null || n <= 0) return fallback;
        double r = 0, g = 0, b = 0, wsum = 0;
        for (int k = 0; k < n && k < px.length; k++) {
            int c = px[k];
            double a = ((c >>> 24) & 255) / 255.0;
            if (a <= 0) continue;
            int cr = (c >> 16) & 255, cg = (c >> 8) & 255, cb = c & 255;
            // favour bright pixels: the light source colour matters for a rim light
            double lum = (0.299 * cr + 0.587 * cg + 0.114 * cb) / 255.0;
            double w = a * (0.25 + lum * lum * 2.0);
            r += cr * w; g += cg * w; b += cb * w; wsum += w;
        }
        if (wsum <= 0) return fallback;
        float fr = (float) (r / wsum / 255.0), fg = (float) (g / wsum / 255.0), fb = (float) (b / wsum / 255.0);
        // to HSV-ish: boost saturation x1.35, value to >= 0.92
        float mx = Math.max(fr, Math.max(fg, fb)), mn = Math.min(fr, Math.min(fg, fb));
        if (mx <= 0.001f) return fallback;
        float sat = (mx - mn) / mx;
        float nsat = Math.min(0.75f, sat * 1.35f);
        float val = Math.max(0.92f, mx);
        float[] o = new float[]{fr, fg, fb};
        for (int k = 0; k < 3; k++) {
            float rel = sat > 0.0001f ? (mx - o[k]) / (mx - mn + 1e-6f) : 0f; // 0 for the max channel, 1 for the min
            o[k] = val * (1f - nsat * rel);
        }
        int R = Math.round(clamp01(o[0]) * 255), G = Math.round(clamp01(o[1]) * 255), B = Math.round(clamp01(o[2]) * 255);
        return 0xFF000000 | (R << 16) | (G << 8) | B;
    }

    /** Multiplies the alpha of an ARGB colour by a (0..1). */
    public static int withAlpha(int c, float a) {
        int al = Math.round(((c >>> 24) & 255) * clamp01(a));
        return (al << 24) | (c & 0x00FFFFFF);
    }

    /** Credit line for Lirik Karakter: "_ <title>🎧 - <artist> _"; override (non-empty) wins; "" when nothing to show. */
    public static String credit(String title, String artist, String override) {
        if (override != null && override.trim().length() > 0) return override.trim();
        String ti = title == null ? "" : title.trim(), ar = artist == null ? "" : artist.trim();
        if (ti.length() == 0 && ar.length() == 0) return "";
        StringBuilder sb = new StringBuilder("_ ");
        if (ti.length() > 0) sb.append(ti).append("\uD83C\uDFA7");
        if (ar.length() > 0) { if (ti.length() > 0) sb.append(" - "); sb.append(ar); }
        sb.append(" _");
        return sb.toString();
    }
}
