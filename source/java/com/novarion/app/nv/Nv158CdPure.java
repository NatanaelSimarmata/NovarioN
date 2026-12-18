package com.novarion.app.nv;


public final class Nv158CdPure {
    private Nv158CdPure() {}


    public static final float WATER_TOP = 0.795f;

    public static final float WATER_K = 0.82f;

    public static final float SPIN_DPS = 55f;

    public static final float SWAP_SPIN = 540f, OPEN_SPIN = 720f;

    public static final long SWAP_PRE = 450, SWAP_POST = 550;

    public static final long OPEN_MS = 3400, OPEN_ONE_MS = 1100;

    public static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
    public static float smooth(float v) { v = clamp01(v); return v * v * (3f - 2f * v); }
    public static float easeOut(float v) { v = clamp01(v); float u = 1f - v; return 1f - u * u * u; }
    public static float easeInOut(float v) {
        v = clamp01(v);
        if (v < 0.5f) return 4f * v * v * v;
        float u = -2f * v + 2f;
        return 1f - u * u * u / 2f;
    }


    public static long openDur(int parts, long firstLineMs, long partEnd) {
        long d = parts >= 2 ? OPEN_MS : OPEN_ONE_MS;
        if (firstLineMs > 0 && firstLineMs < d) d = Math.max(650, firstLineMs - 120);
        if (partEnd > 0) d = Math.min(d, Math.max(500, partEnd / 2));
        return Math.max(0, d);
    }


    public static int openCover(long t, long openDur, int parts) {
        if (parts <= 0) return -1;
        if (t < 0 || openDur <= 0 || t >= openDur) return -1;
        int slots = parts >= 2 ? parts + 1 : 1;
        int k = (int) (t * slots / openDur);
        if (k >= slots) k = slots - 1;
        return k % parts;
    }


    public static float[] openState(long t, long openDur, int count) {
        if (count <= 0 || t < 0 || openDur <= 0 || t >= openDur) return new float[]{-1, 0, 0};
        int slots = count + 1;
        float slot = openDur / (float) slots;
        int k = Math.min(slots - 1, (int) (t / slot));
        float prog = clamp01((t - k * slot) / slot);
        return k >= count ? new float[]{0, 1, prog} : new float[]{k, 0, prog};
    }


    public static float insertX(float progInSlot) {
        return 1f - easeOut(clamp01(progInSlot / 0.55f));
    }


    public static float openZoom(long t, long openDur) {
        if (openDur <= 0 || t >= openDur) return 1f;
        if (t <= 0) return 1.85f;
        return 1f + 0.85f * (1f - easeOut(t / (float) openDur));
    }


    public static float openLyricAlpha(long t, long openDur) {
        if (openDur <= 0) return 1f;
        return clamp01((t - (openDur - 350)) / 350f);
    }


    public static float[] swap(long t, long[] starts, int part) {
        if (starts != null) {
            for (int k = 1; k < starts.length; k++) {
                long a = starts[k] - SWAP_PRE, b = starts[k] + SWAP_POST;
                if (t >= a && t < b) return new float[]{k - 1, k, (t - a) / (float) (b - a)};
            }
        }
        return new float[]{-1, Math.max(0, part), 0f};
    }


    public static float spinDeg(long t, long[] starts, long openDur, boolean swapOn, boolean openOn) {
        if (t <= 0) return 0f;
        float deg = SPIN_DPS * t / 1000f;
        if (openOn && openDur > 0) deg += OPEN_SPIN * smooth(t / (float) openDur);
        if (swapOn && starts != null) {
            for (int k = 1; k < starts.length; k++) {
                long a = starts[k] - SWAP_PRE, b = starts[k] + SWAP_POST;
                if (t > a) deg += SWAP_SPIN * smooth((t - a) / (float) (b - a));
            }
        }
        return deg;
    }


    public static int linePick(long[] ls, long[] le, long t) {
        if (ls == null) return -1;
        int next = -1;
        for (int i = 0; i < ls.length; i++) {
            long e = le != null && i < le.length ? le[i] : ls[i] + 4000;
            if (ls[i] <= t && t < e) return i;
            if (ls[i] > t && next < 0) next = i;
        }
        return next;
    }

    public static boolean lineActive(long[] ls, long[] le, int i, long t) {
        if (ls == null || i < 0 || i >= ls.length) return false;
        long e = le != null && i < le.length ? le[i] : ls[i] + 4000;
        return ls[i] <= t && t < e;
    }


    public static void lit(int n, int[] len, long[] ws, long[] we, long ls, long le, long t, float[] out) {
        if (out == null) return;
        if (n > out.length) n = out.length;
        if (n <= 0) return;
        boolean timed = ws != null && we != null && ws.length >= n && we.length >= n;
        if (timed) {
            for (int k = 0; k < n; k++) {
                long d = we[k] - ws[k];
                out[k] = d <= 0 ? (t >= ws[k] ? 1f : 0f) : clamp01((t - ws[k]) / (float) d);
            }
            return;
        }
        int total = 0;
        for (int k = 0; k < n; k++) total += Math.max(1, len == null || k >= len.length ? 1 : len[k]) + 1;
        float span = Math.max(1f, (le - ls) * 0.94f);
        float pos = (t - ls) / span * total;
        int acc = 0;
        for (int k = 0; k < n; k++) {
            int w = Math.max(1, len == null || k >= len.length ? 1 : len[k]) + 1;
            out[k] = clamp01((pos - acc) / w);
            acc += w;
        }
    }


    public static float bright(float lit) { return 0.30f + 0.70f * smooth(lit); }


    public static float lineAlpha(long ls, long le, long t, boolean active) {
        if (!active) return t < ls ? 0.55f : 0f;
        float a = clamp01((t - ls) / 220f);
        float b = clamp01((le - t) / 300f);
        return Math.max(0.12f, Math.min(a, b));
    }


    public static float hash(long seed, long key) {
        long x = seed * 0x9E3779B97F4A7C15L + key * 0xBF58476D1CE4E5B9L + 0x94D049BB133111EBL;
        x ^= x >>> 30; x *= 0xBF58476D1CE4E5B9L; x ^= x >>> 27; x *= 0x94D049BB133111EBL; x ^= x >>> 31;
        return ((x >>> 11) & ((1L << 53) - 1)) / (float) (1L << 53);
    }


    public static float glitch(long seed, long lineStart, long dt) {
        if (dt < 0 || dt > 260) return 0f;
        if (hash(seed, lineStart) >= 0.34f) return 0f;
        float d = 1f - dt / 260f;

        float jolt = (dt % 90) < 45 ? 1f : 0.45f;
        return d * d * jolt;
    }


    public static int glitchSign(long seed, long lineStart, int band) {
        float h = hash(seed ^ 0x51AB, lineStart + band * 7919L);
        return h < 0.38f ? -1 : h > 0.62f ? 1 : 0;
    }


    public static int blend(int a, int b, float f) {
        f = clamp01(f);
        int r = Math.round(((a >> 16) & 255) * (1f - f) + ((b >> 16) & 255) * f);
        int g = Math.round(((a >> 8) & 255) * (1f - f) + ((b >> 8) & 255) * f);
        int bl = Math.round((a & 255) * (1f - f) + (b & 255) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    public static int withAlpha(int argb, float a) {
        return (Math.round(255f * clamp01(a)) << 24) | (argb & 0x00FFFFFF);
    }


    public static String watermark(String s) {
        String v = s == null ? "" : s.trim();
        return v.length() > 0 ? v : "NovarioN";
    }


    public static float fade(long t, long dur) {
        float a = clamp01(t / 700f);
        if (dur > 0) a = Math.min(a, clamp01((dur - t) / 1000f));
        return a;
    }
}
