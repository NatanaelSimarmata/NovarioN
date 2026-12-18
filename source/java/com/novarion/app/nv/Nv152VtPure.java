package com.novarion.app.nv;


final class Nv152VtPure {
    private Nv152VtPure() {}


    static final String[] IDS = {"yy", "prof", "kar", "rain", "code", "cd", "viz", "koran"};


    static int idx(String id) {
        if (id == null) return -1;
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return i;
        return -1;
    }

    static boolean isNew(String id) { return idx(id) >= 0; }


    static int ratioOf(String id) {
        switch (idx(id)) {
            case 0: case 7: return 1;
            case 1: case 2: case 3: case 5: return 2;
            case 4: case 6: return 0;
            default: return -1;
        }
    }


    static int ratioOf(int[] asp, String id) {
        if (asp != null && asp.length == 2 && asp[0] > 0 && asp[1] > 0) {
            if (asp[0] == asp[1]) return 1;
            return asp[0] > asp[1] ? 2 : 0;
        }
        return ratioOf(id);
    }


    static int maxParts(String id) { return "prof".equals(id) || "cd".equals(id) ? 10 : 5; }


    static int[] fxOf(String id) {
        switch (idx(id)) {
            case 0: return new int[]{0, 1, 2};
            case 1: return new int[]{3, 4, 5};
            case 2: return new int[]{6, 7, 17};
            case 3: return new int[]{8, 9, 10, 11, 17};
            case 4: return new int[]{12, 13, 14, 15};
            case 5: return new int[]{18, 19, 20, 21, 22, 17};
            case 6: return new int[]{23, 24, 25, 26, 28, 17};
            case 7: return new int[]{29, 30, 31};
            default: return new int[0];
        }
    }


    static long fxDefault(String id) {
        long m = 0;
        for (int b : fxOf(id)) m |= 1L << b;
        return m;
    }


    static long fxClean(String id, long fx) {
        long m = fxDefault(id);
        return fx & m;
    }


    static long[][] windows(long[] outs, long xf, long total) {
        int n = outs == null ? 0 : outs.length;
        long[] s = new long[n], e = new long[n];
        long off = 0;
        for (int i = 0; i < n; i++) {
            s[i] = i == 0 ? 0 : off + xf / 2;
            off += outs[i] - xf;
        }
        for (int i = 0; i < n; i++) e[i] = i + 1 < n ? s[i + 1] : Math.max(s[i] + 1, total);
        return new long[][]{s, e};
    }


    static long offset(long[] outs, long xf, int k) {
        long t = 0;
        for (int i = 0; i < k && i < outs.length; i++) t += outs[i] - xf;
        return Math.max(0, t);
    }


    static int partAt(long[] starts, long T) {
        if (starts == null || starts.length == 0) return -1;
        int k = 0;
        for (int i = 1; i < starts.length; i++) if (T >= starts[i]) k = i;
        return k;
    }


    static long toVideo(long songMs, long clipStart, float speed, long off) {
        if (speed <= 0) speed = 1f;
        return off + Math.round((songMs - clipStart) / speed);
    }


    static int[] linesIn(long[] t, long[] end, long clipStart, long len) {
        if (t == null) return new int[0];
        int n = 0;
        int[] tmp = new int[t.length];
        for (int i = 0; i < t.length; i++) {
            long e = end != null && i < end.length && end[i] > t[i] ? end[i] : (i + 1 < t.length ? t[i + 1] : t[i] + 4000);
            if (t[i] < clipStart + len && e > clipStart) tmp[n++] = i;
        }
        int[] o = new int[n];
        System.arraycopy(tmp, 0, o, 0, n);
        return o;
    }


    static long lineEnd(long[] t, long[] end, int i) {
        long e = end != null && i < end.length && end[i] > t[i] ? end[i] : (i + 1 < t.length ? t[i + 1] : t[i] + 4000);
        return Math.min(e, t[i] + 8000);
    }


    static int active(long[] ls, long[] le, long t) {
        if (ls == null) return -1;
        int k = -1;
        for (int i = 0; i < ls.length; i++) if (ls[i] <= t && t < le[i]) k = i;
        return k;
    }


    static long[] grid(float beat0, float period, long origin, long ws, long we) {
        if (we <= ws) return new long[0];
        if (period < 200 || period > 2000) { period = 500; beat0 = 0; origin = ws; }
        double first = origin + beat0;

        if (first < ws) first += Math.ceil((ws - first) / period) * period;
        else if (first - period >= ws) first -= Math.floor((first - ws) / period) * period;
        int n = (int) Math.max(0, Math.ceil((we - first) / period));
        long[] o = new long[n];
        int k = 0;
        for (int i = 0; i < n; i++) { long v = Math.round(first + i * period); if (v >= ws && v < we) o[k++] = v; }
        if (k == n) return o;
        long[] r = new long[k]; System.arraycopy(o, 0, r, 0, k); return r;
    }

    static long[] concat(long[][] parts) {
        int n = 0;
        for (long[] p : parts) if (p != null) n += p.length;
        long[] o = new long[n];
        int k = 0;
        long last = Long.MIN_VALUE;
        for (long[] p : parts) if (p != null) for (long v : p) { if (v > last) { o[k++] = v; last = v; } }
        if (k == n) return o;
        long[] r = new long[k]; System.arraycopy(o, 0, r, 0, k); return r;
    }


    static long[] cuts(long[] beats, long from, long to) {
        if (to <= from) return new long[0];
        long[] b = beats;
        if (b == null || b.length == 0) b = grid(0, 500, from, from, to);
        long[] tmp = new long[b.length * 4 + 4];
        int n = 0;
        long prev = from;
        for (int i = 0; i <= b.length; i++) {
            long cur = i < b.length ? b[i] : to;
            if (cur <= from) { prev = from; continue; }
            if (cur > to) cur = to;
            long gap = cur - prev;
            if (gap > 600) {
                int parts = (int) Math.ceil(gap / 500.0);
                for (int k = 1; k < parts; k++) { long v = prev + gap * k / parts; if (n < tmp.length && v > from && v < to) tmp[n++] = v; }
            }
            boolean add = i < b.length && cur > from && cur < to && cur - prev >= 150;
            if (add && n < tmp.length) tmp[n++] = cur;
            if (add || gap > 600) prev = cur;
            if (cur >= to) break;
        }
        long[] o = new long[n];
        System.arraycopy(tmp, 0, o, 0, n);
        java.util.Arrays.sort(o);
        return o;
    }


    static int cutIndex(long[] cuts, long t) {
        if (cuts == null) return 0;
        int lo = 0, hi = cuts.length - 1, r = -1;
        while (lo <= hi) { int m = (lo + hi) >>> 1; if (cuts[m] <= t) { r = m; lo = m + 1; } else hi = m - 1; }
        return r + 1;
    }


    static long cutStart(long[] cuts, int k, long from) {
        if (k <= 0 || cuts == null || cuts.length == 0) return from;
        return cuts[Math.min(k, cuts.length) - 1];
    }


    static long outroStart(long dur) { return dur >= 3000 ? dur - 1000 : Long.MAX_VALUE; }


    static float rnd(long seed, long k) {
        long x = seed * 0x9E3779B97F4A7C15L + k * 0xBF58476D1CE4E5B9L + 0x94D049BB133111EBL;
        x ^= x >>> 30; x *= 0xBF58476D1CE4E5B9L; x ^= x >>> 27; x *= 0x94D049BB133111EBL; x ^= x >>> 31;
        return ((x >>> 11) & ((1L << 53) - 1)) / (float) (1L << 53);
    }


    static long loop(long local, long durMs) {
        if (durMs <= 0) return Math.max(0, local);
        long v = local % durMs;
        return v < 0 ? v + durMs : v;
    }


    static int frameIndex(long localMs, long durMs, int frameCount) {
        if (frameCount <= 0 || durMs <= 0) return 0;
        long l = loop(localMs, durMs);
        int i = (int) (l * frameCount / durMs);
        return Math.max(0, Math.min(frameCount - 1, i));
    }


    static float ease(float x) {
        x = x < 0 ? 0 : x > 1 ? 1 : x;
        return x < 0.5f ? 4 * x * x * x : 1 - (float) Math.pow(-2 * x + 2, 3) / 2;
    }


    static float profScroll(int part, int parts, long t, long ps, long pe, long whip) {
        float s = part;
        long h = whip / 2;
        if (part > 0 && t < ps + h) s = part - 1 + ease((t - ps + h) / (float) whip);
        else if (part + 1 < parts && t > pe - h) s = part + ease((t - pe + h) / (float) whip);
        return s;
    }


    static float profVel(int part, int parts, long t, long ps, long pe, long whip) {
        return (profScroll(part, parts, t + 8, ps, pe, whip) - profScroll(part, parts, t - 8, ps, pe, whip)) / 16f;
    }


    static float lineAlpha(long t, long ls, long le, long fadeMs) {
        if (t < ls || t >= le) return 0;
        float a = Math.min(1f, (t - ls) / (float) fadeMs);
        float b = Math.min(1f, (le - t) / (float) fadeMs);
        return Math.max(0, Math.min(a, b));
    }


    static String[] GAL_KEEP = {"id", "fxs", "styleA", "styleB", "accent", "lang", "bgc", "efx", "vizCol",
            "lyrOn", "lyrFont", "lyrCol", "lyrSize", "lyrY", "vizBg", "vizSil"};
}
