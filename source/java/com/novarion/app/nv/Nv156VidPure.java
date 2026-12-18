package com.novarion.app.nv;

/**
 * NovarioN 1.23 r5 (worker vid, items 7+10+8): pure timing / animation maths of the timed layers (photo / video
 * overlays and own text layers) of the merged "Video" editor. No android.* — unit-tested in qa156/vid.
 *
 * Times are VIDEO milliseconds (0 = start of the exported video). A layer is visible for t0 <= T < t1.
 * Video overlays also carry src = source position (ms) shown at t0 and sd = source duration (-1 = unknown / photo / text):
 * the source frame at video time T is src + (T - t0); a video layer can never run past its source end.
 */
public final class Nv156VidPure {
    private Nv156VidPure() {}

    public static final long MIN_LEN = 300;          // shortest layer
    public static final long DEF_LEN = 5000;         // default length of a new photo / caption
    public static final int A_NONE = 0, A_FADE = 1, A_TYPE = 2, A_POP = 3, A_SLIDE = 4, N_ANIM = 5;
    public static final long ANIM_MS = 450;          // in / out animation length (Ketik: see typeMs)

    /** Timing of one layer (mutable; the editor's layer class keeps the same four numbers). */
    public static final class Tm {
        public long t0, t1, src, sd = -1;
        public Tm() {}
        public Tm(long t0, long t1, long src, long sd) { this.t0 = t0; this.t1 = t1; this.src = src; this.sd = sd; }
        public long len() { return t1 - t0; }
        public Tm copy() { return new Tm(t0, t1, src, sd); }
        boolean video() { return sd >= 0; }
    }

    public static boolean active(long t0, long t1, long T) { return T >= t0 && T < t1; }

    /** Source ms shown at video time T (clamped into the source). */
    public static long srcAt(Tm m, long T) {
        long s = m.src + Math.max(0, T - m.t0);
        if (m.sd > 0) s = Math.min(s, Math.max(0, m.sd - 1));
        return Math.max(0, s);
    }

    /**
     * Range of a new layer that starts at the playhead: {t0, t1}. span = video length (<= 0 = unknown, then no upper
     * limit), want = wished length (DEF_LEN, whole video = Long.MAX_VALUE), srcLeft = what the video source still has
     * (-1 = unlimited). Starts earlier when less than 1 s (or the whole length) would be left before the end.
     */
    public static long[] place(long head, long span, long want, long srcLeft) {
        long len = want;
        if (srcLeft >= 0) len = Math.min(len, Math.max(MIN_LEN, srcLeft));
        if (span <= 0) {
            long t0 = Math.max(0, head);
            if (len == Long.MAX_VALUE) len = DEF_LEN;
            return new long[]{t0, t0 + Math.max(MIN_LEN, len)};
        }
        if (want == Long.MAX_VALUE && srcLeft < 0) return new long[]{0, span};
        len = Math.min(len, span);
        long t0 = Math.max(0, Math.min(head, span - Math.min(len, 1000)));
        long t1 = Math.min(span, t0 + len);
        if (t1 - t0 < Math.min(MIN_LEN, span)) t0 = Math.max(0, t1 - MIN_LEN);
        return new long[]{t0, Math.max(t0 + 1, t1)};
    }

    /** Left trim handle dragged to nt0. Video: the source start moves with it (cannot go before source 0). */
    public static void trimL(Tm m, long nt0) {
        long lo = 0;
        if (m.video()) lo = Math.max(0, m.t0 - m.src);
        long hi = m.t1 - MIN_LEN;
        nt0 = Math.max(lo, Math.min(hi, nt0));
        if (m.video()) m.src = Math.max(0, m.src + (nt0 - m.t0));
        m.t0 = nt0;
    }

    /** Right trim handle dragged to nt1. span > 0 = cannot pass the video end; a video cannot pass its source end. */
    public static void trimR(Tm m, long nt1, long span) {
        long hi = Long.MAX_VALUE / 4;
        if (span > 0) hi = Math.max(m.t0 + MIN_LEN, span);
        if (m.video() && m.sd > 0) hi = Math.min(hi, m.t0 + Math.max(MIN_LEN, m.sd - m.src));
        nt1 = Math.max(m.t0 + MIN_LEN, Math.min(hi, nt1));
        m.t1 = nt1;
    }

    /** Whole layer dragged in time (length kept). */
    public static void move(Tm m, long nt0, long span) {
        long len = m.len();
        long hi = span > 0 ? Math.max(0, span - len) : Long.MAX_VALUE / 4;
        nt0 = Math.max(0, Math.min(hi, nt0));
        m.t0 = nt0; m.t1 = nt0 + len;
    }

    /** Split at video time at: {A, B} or null when a part would be shorter than MIN_LEN. B continues the source time. */
    public static Tm[] split(Tm m, long at) {
        if (at < m.t0 + MIN_LEN || at > m.t1 - MIN_LEN) return null;
        Tm a = new Tm(m.t0, at, m.src, m.sd);
        Tm b = new Tm(at, m.t1, m.src + (m.video() ? at - m.t0 : 0), m.sd);
        return new Tm[]{a, b};
    }

    /** Duplicate: right after the original when it still fits into the video (and the source), else the same time. */
    public static Tm dup(Tm m, long span) {
        long len = m.len();
        if (span > 0 && m.t1 + len <= span) return new Tm(m.t1, m.t1 + len, m.src, m.sd);
        return m.copy();
    }

    /** Nearest target within tol (else t). */
    public static long snap(long t, long[] targets, long tol) {
        long best = t, bd = tol + 1;
        if (targets != null) for (long x : targets) { long d = Math.abs(x - t); if (d <= tol && d < bd) { bd = d; best = x; } }
        return best;
    }

    /** Snap a rotation (degrees) to 0 / 90 / 180 / 270 within tol degrees. */
    public static float snapRot(float r, float tol) {
        float n = r % 360f; if (n < 0) n += 360f;
        for (int k = 0; k <= 4; k++) { float q = k * 90f; if (Math.abs(n - q) <= tol) return r - n + q; }
        return r;
    }

    // ------------------------------------------------------------------ animation
    /** Ketik (typewriter) reveal length: 55 ms per character, 300..1600 ms, never more than 45 % of the layer. */
    public static long typeMs(int nChars, long len) {
        long t = Math.max(300, Math.min(1600, 55L * Math.max(1, nChars)));
        return Math.max(1, Math.min(t, (long) (len * 0.45)));
    }

    static float clamp01(float x) { return x < 0 ? 0 : x > 1 ? 1 : x; }
    static float easeOut(float x) { x = clamp01(x); return 1 - (1 - x) * (1 - x) * (1 - x); }

    /**
     * Animation state at video time T: {alpha 0..1, scale, dy (fraction of the short side, + = down), chars shown (-1 = all)}.
     * in / out = A_*; outside [t0, t1) alpha is 0.
     */
    public static float[] anim(int in, int out, long T, long t0, long t1, int nChars) {
        float[] o = {1f, 1f, 0f, -1f};
        if (T < t0 || T >= t1) { o[0] = 0f; return o; }
        long len = t1 - t0;
        long dIn = in == A_TYPE ? typeMs(nChars, len) : Math.min(ANIM_MS, len / 2);
        long dOut = out == A_TYPE ? typeMs(nChars, len) : Math.min(ANIM_MS, len / 2);
        if (in != A_TYPE && out != A_TYPE) { dIn = Math.min(dIn, len / 2); dOut = Math.min(dOut, len / 2); }
        float pin = in == A_NONE ? 1f : clamp01((T - t0) / (float) Math.max(1, dIn));
        float pout = out == A_NONE ? 1f : clamp01((t1 - T) / (float) Math.max(1, dOut));
        apply(in, pin, nChars, o);
        apply(out, pout, nChars, o);
        return o;
    }

    static void apply(int kind, float p, int nChars, float[] o) {
        if (p >= 1f) return;
        float e = easeOut(p);
        switch (kind) {
            case A_FADE: o[0] *= e; break;
            case A_TYPE: {
                int n = Math.max(0, Math.min(nChars, (int) Math.floor(p * nChars + 1e-4)));
                o[3] = o[3] < 0 ? n : Math.min(o[3], n);
                break;
            }
            case A_POP: {
                // 0.55 -> 1.08 -> 1.0 (overshoot), fades in during the first 40 %
                float s = p < 0.7f ? 0.55f + (1.08f - 0.55f) * easeOut(p / 0.7f) : 1.08f - 0.08f * easeOut((p - 0.7f) / 0.3f);
                o[1] *= s; o[0] *= clamp01(p / 0.4f);
                break;
            }
            case A_SLIDE: o[2] += (1 - e) * 0.08f; o[0] *= e; break;
            default: break;
        }
    }

    // ------------------------------------------------------------------ z-order helpers (indices into one shared list)
    /** Index for a new overlay: just above the last overlay (texts stay on top), or 0 when there is none. kinds: true = text. */
    public static int overlayInsert(boolean[] isText) {
        int last = -1;
        for (int i = 0; i < isText.length; i++) if (!isText[i]) last = i;
        return last + 1;
    }

    /** Moves index i one step forward (+1) or back (-1); returns the new index. */
    public static int step(int i, int dir, int n) { int j = i + dir; return j < 0 || j >= n ? i : j; }

    /** Short duration label like CapCut: "10.0s" / "1:05". */
    public static String dur(long ms) {
        if (ms < 60000) { long d = Math.max(0, ms) / 100; return (d / 10) + "." + (d % 10) + "s"; }
        long s = ms / 1000; return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    /** Readback size of a video overlay frame for export: the layer's size on the output, never above the source, max 1920. */
    public static int[] decodeSize(int vw, int vh, float layerW, float layerH) {
        if (vw <= 0 || vh <= 0) return new int[]{16, 16};
        float want = Math.max(64f, Math.min(1920f, Math.max(layerW, layerH)));
        float k = Math.min(1f, want / Math.max(vw, vh));
        int w = Math.max(16, Math.round(vw * k)), h = Math.max(16, Math.round(vh * k));
        return new int[]{w, h};
    }
}
