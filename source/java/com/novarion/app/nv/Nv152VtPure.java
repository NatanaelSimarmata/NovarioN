package com.novarion.app.nv;

/**
 * NovarioN 1.23 (C7, C23–C27) worker vt: pure logic of the built-in Video templates (no android.*), unit-tested in qa152/vt.
 * Times are video ms unless stated otherwise.
 */
final class Nv152VtPure {
    private Nv152VtPure() {}

    /** Template ids in chooser order (after Standar / Gaya Spotify). */
    static final String[] IDS = {"yy", "prof", "kar", "rain", "code", "cd", "viz", "koran"};   // r30 koran appended   // r7-tmpl + CD, r7-viz + Visualizer (appended: old fxs indices unchanged)

    /** Index of id in IDS, -1 for std / spot / unknown. */
    static int idx(String id) {
        if (id == null) return -1;
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return i;
        return -1;
    }

    static boolean isNew(String id) { return idx(id) >= 0; }

    /** Video size index of Nv122LvR.St (0 = 9:16, 1 = 1:1, 2 = 16:9) forced by the template, -1 = free. */
    static int ratioOf(String id) {
        switch (idx(id)) {
            case 0: case 7: return 1;   // r30 koran 1:1
            case 1: case 2: case 3: case 5: return 2;   // r7-tmpl: CD 16:9
            case 4: case 6: return 0;   // r7-viz: Visualizer 9:16
            default: return -1;
        }
    }

    /** Size index from an {w,h} aspect (renderer's R.aspect()); falls back to ratioOf(id). */
    static int ratioOf(int[] asp, String id) {
        if (asp != null && asp.length == 2 && asp[0] > 0 && asp[1] > 0) {
            if (asp[0] == asp[1]) return 1;
            return asp[0] > asp[1] ? 2 : 0;
        }
        return ratioOf(id);
    }

    /** Parts allowed: Profil 1 slot = 1 song, up to 10 (C24); everything else keeps the Playlist limit 5. */
    static int maxParts(String id) { return "prof".equals(id) || "cd".equals(id) ? 10 : 5; }   // r7-tmpl: CD slots default 5, add/remove up to 10

    /** Effect bits each template offers (Nv152Tpl.FX_*), in display order. */
    static int[] fxOf(String id) {
        switch (idx(id)) {
            case 0: return new int[]{0, 1, 2};                 // zoom, shake, flash
            case 1: return new int[]{3, 4, 5};                 // whip blur, light leak, badge
            case 2: return new int[]{6, 7, 17};                // rim, icon, fade
            case 3: return new int[]{8, 9, 10, 11, 17};        // rain, bloom, sway, dof, fade
            case 4: return new int[]{12, 13, 14, 15};          // popup, warn, status, tilt (270: terminal always on, no toggle)
            case 5: return new int[]{18, 19, 20, 21, 22, 17};  // r7-tmpl CD: water, glow, glitch, opening, swap, fade
            case 6: return new int[]{23, 24, 25, 26, 28, 17};  // r7-viz: particles, fog, bass pulse, sweep, lyrics, fade
            case 7: return new int[]{29, 30, 31};              // r30 koran: whip-pan, match-cut zoom, outro
            default: return new int[0];
        }
    }

    /** Fallback default mask when a renderer class is missing (all offered effects on). */
    static long fxDefault(String id) {
        long m = 0;
        for (int b : fxOf(id)) m |= 1L << b;
        return m;
    }

    /** Keeps only the bits the template offers (a crafted gallery template cannot set others). */
    static long fxClean(String id, long fx) {
        long m = fxDefault(id);
        return fx & m;
    }

    // ------------------------------------------------------------------ parts on the video timeline
    /**
     * Part windows. outs = each part's length in the video (Clip.out()), xf = overlap between parts (Nv122.XF).
     * Part k is "current" from its switch time (start + xf/2 for k > 0, 0 for the first) to the next switch time
     * (or the total for the last) — the same rule as Nv122.clipAt. Returns {start[], end[]} (switch times).
     */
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

    /** Raw offset of part k (where its audio starts, Nv122.offset). */
    static long offset(long[] outs, long xf, int k) {
        long t = 0;
        for (int i = 0; i < k && i < outs.length; i++) t += outs[i] - xf;
        return Math.max(0, t);
    }

    /** Current part at T by switch times (binary search over starts), -1 when none. */
    static int partAt(long[] starts, long T) {
        if (starts == null || starts.length == 0) return -1;
        int k = 0;
        for (int i = 1; i < starts.length; i++) if (T >= starts[i]) k = i;
        return k;
    }

    // ------------------------------------------------------------------ lyrics: song ms -> video ms
    /**
     * Song time songMs of part (clipStart, speed) that starts (audio) at video ms off -> video ms.
     * Matches Nv122.Clip.songT inverse: songT(dt) = start + dt * speed.
     */
    static long toVideo(long songMs, long clipStart, float speed, long off) {
        if (speed <= 0) speed = 1f;
        return off + Math.round((songMs - clipStart) / speed);
    }

    /**
     * Lines of a part inside its song window [clipStart, clipStart + len). t[] / end[] in song ms.
     * Returns indices of lines that overlap the window (start < winEnd && end > winStart), in order.
     */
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

    /** Line end: its own end when valid, else next line start, else +4 s; never longer than 8 s after start. */
    static long lineEnd(long[] t, long[] end, int i) {
        long e = end != null && i < end.length && end[i] > t[i] ? end[i] : (i + 1 < t.length ? t[i + 1] : t[i] + 4000);
        return Math.min(e, t[i] + 8000);
    }

    /** Active line index in video-ms arrays (ls <= t < le), -1 = none. */
    static int active(long[] ls, long[] le, long t) {
        if (ls == null) return -1;
        int k = -1;
        for (int i = 0; i < ls.length; i++) if (ls[i] <= t && t < le[i]) k = i;
        return k;
    }

    // ------------------------------------------------------------------ beats
    /**
     * Beat times of a part from a grid (beat0 / period in part-local ms, from the Smart AutoMix analysis of the part's
     * audio slice), limited to [ws, we) of the video. period <= 0 -> 120 BPM grid from ws.
     */
    static long[] grid(float beat0, float period, long origin, long ws, long we) {
        if (we <= ws) return new long[0];
        if (period < 200 || period > 2000) { period = 500; beat0 = 0; origin = ws; }
        double first = origin + beat0;
        // move first to the first beat >= ws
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

    // ------------------------------------------------------------------ Yin-Yang Split cuts
    /**
     * Cut points for the Yin-Yang Split: every beat, with gaps longer than 600 ms split evenly so that a picture stays
     * ~0.3–0.6 s (C23: rapid cuts ~0.3–0.5 s). beats null -> 120 BPM grid (0.5 s). Only points in (from, to).
     */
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
            if (add || gap > 600) prev = cur;   // a beat too close to the previous cut is skipped (prev stays)
            if (cur >= to) break;
        }
        long[] o = new long[n];
        System.arraycopy(tmp, 0, o, 0, n);
        java.util.Arrays.sort(o);
        return o;
    }

    /** Number of cut points <= t (= picture index before modulo). */
    static int cutIndex(long[] cuts, long t) {
        if (cuts == null) return 0;
        int lo = 0, hi = cuts.length - 1, r = -1;
        while (lo <= hi) { int m = (lo + hi) >>> 1; if (cuts[m] <= t) { r = m; lo = m + 1; } else hi = m - 1; }
        return r + 1;
    }

    /** Start time of cut segment k (0 = from). */
    static long cutStart(long[] cuts, int k, long from) {
        if (k <= 0 || cuts == null || cuts.length == 0) return from;
        return cuts[Math.min(k, cuts.length) - 1];
    }

    /** Outro start of the Yin-Yang Split: the last ~1 s (needs at least 3 s of video). */
    static long outroStart(long dur) { return dur >= 3000 ? dur - 1000 : Long.MAX_VALUE; }

    /** Deterministic 0..1 hash of (seed, k). */
    static float rnd(long seed, long k) {
        long x = seed * 0x9E3779B97F4A7C15L + k * 0xBF58476D1CE4E5B9L + 0x94D049BB133111EBL;
        x ^= x >>> 30; x *= 0xBF58476D1CE4E5B9L; x ^= x >>> 27; x *= 0x94D049BB133111EBL; x ^= x >>> 31;
        return ((x >>> 11) & ((1L << 53) - 1)) / (float) (1L << 53);
    }

    // ------------------------------------------------------------------ video clips
    /** Clip-local time (ms) looped over the clip duration. */
    static long loop(long local, long durMs) {
        if (durMs <= 0) return Math.max(0, local);
        long v = local % durMs;
        return v < 0 ? v + durMs : v;
    }

    /** Frame index for clip-local ms with frameCount frames over durMs (constant frame rate assumption). */
    static int frameIndex(long localMs, long durMs, int frameCount) {
        if (frameCount <= 0 || durMs <= 0) return 0;
        long l = loop(localMs, durMs);
        int i = (int) (l * frameCount / durMs);
        return Math.max(0, Math.min(frameCount - 1, i));
    }

    // ------------------------------------------------------------------ Profil scroll (C24)
    static float ease(float x) {   // easeInOutCubic
        x = x < 0 ? 0 : x > 1 ? 1 : x;
        return x < 0.5f ? 4 * x * x * x : 1 - (float) Math.pow(-2 * x + 2, 3) / 2;
    }

    /**
     * Scroll position (in slots) of the Profil list at t. part / partStart / partEnd = current part and its switch
     * window; whip D ms centred on each switch time. Returns a float: k = slot k centred.
     */
    static float profScroll(int part, int parts, long t, long ps, long pe, long whip) {
        float s = part;
        long h = whip / 2;
        if (part > 0 && t < ps + h) s = part - 1 + ease((t - ps + h) / (float) whip);
        else if (part + 1 < parts && t > pe - h) s = part + ease((t - pe + h) / (float) whip);
        return s;
    }

    /** Scroll speed (slots per ms) for the motion blur. */
    static float profVel(int part, int parts, long t, long ps, long pe, long whip) {
        return (profScroll(part, parts, t + 8, ps, pe, whip) - profScroll(part, parts, t - 8, ps, pe, whip)) / 16f;
    }

    /** Fade 0..1 of a lyric line (fade in / out fadeMs). */
    static float lineAlpha(long t, long ls, long le, long fadeMs) {
        if (t < ls || t >= le) return 0;
        float a = Math.min(1f, (t - ls) / (float) fadeMs);
        float b = Math.min(1f, (le - t) / (float) fadeMs);
        return Math.max(0, Math.min(a, b));
    }

    // ------------------------------------------------------------------ gallery template structure
    /** Sanitised template block for the Galeri Template: id + effect flags + style numbers only. */
    static String[] GAL_KEEP = {"id", "fxs", "styleA", "styleB", "accent", "lang", "bgc", "efx", "vizCol",
            "lyrOn", "lyrFont", "lyrCol", "lyrSize", "lyrY", "vizBg", "vizSil"};   // r8-tmpl: lyric style + viz sliders are structure
}
