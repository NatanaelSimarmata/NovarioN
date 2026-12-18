package com.novarion.app.nv;


public final class Nv156VidPure {
    private Nv156VidPure() {}

    public static final long MIN_LEN = 300;
    public static final long DEF_LEN = 5000;
    public static final int A_NONE = 0, A_FADE = 1, A_TYPE = 2, A_POP = 3, A_SLIDE = 4, N_ANIM = 5;
    public static final long ANIM_MS = 450;


    public static final class Tm {
        public long t0, t1, src, sd = -1;
        public Tm() {}
        public Tm(long t0, long t1, long src, long sd) { this.t0 = t0; this.t1 = t1; this.src = src; this.sd = sd; }
        public long len() { return t1 - t0; }
        public Tm copy() { return new Tm(t0, t1, src, sd); }
        boolean video() { return sd >= 0; }
    }

    public static boolean active(long t0, long t1, long T) { return T >= t0 && T < t1; }


    public static long srcAt(Tm m, long T) {
        long s = m.src + Math.max(0, T - m.t0);
        if (m.sd > 0) s = Math.min(s, Math.max(0, m.sd - 1));
        return Math.max(0, s);
    }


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


    public static void trimL(Tm m, long nt0) {
        long lo = 0;
        if (m.video()) lo = Math.max(0, m.t0 - m.src);
        long hi = m.t1 - MIN_LEN;
        nt0 = Math.max(lo, Math.min(hi, nt0));
        if (m.video()) m.src = Math.max(0, m.src + (nt0 - m.t0));
        m.t0 = nt0;
    }


    public static void trimR(Tm m, long nt1, long span) {
        long hi = Long.MAX_VALUE / 4;
        if (span > 0) hi = Math.max(m.t0 + MIN_LEN, span);
        if (m.video() && m.sd > 0) hi = Math.min(hi, m.t0 + Math.max(MIN_LEN, m.sd - m.src));
        nt1 = Math.max(m.t0 + MIN_LEN, Math.min(hi, nt1));
        m.t1 = nt1;
    }


    public static void move(Tm m, long nt0, long span) {
        long len = m.len();
        long hi = span > 0 ? Math.max(0, span - len) : Long.MAX_VALUE / 4;
        nt0 = Math.max(0, Math.min(hi, nt0));
        m.t0 = nt0; m.t1 = nt0 + len;
    }


    public static Tm[] split(Tm m, long at) {
        if (at < m.t0 + MIN_LEN || at > m.t1 - MIN_LEN) return null;
        Tm a = new Tm(m.t0, at, m.src, m.sd);
        Tm b = new Tm(at, m.t1, m.src + (m.video() ? at - m.t0 : 0), m.sd);
        return new Tm[]{a, b};
    }


    public static Tm dup(Tm m, long span) {
        long len = m.len();
        if (span > 0 && m.t1 + len <= span) return new Tm(m.t1, m.t1 + len, m.src, m.sd);
        return m.copy();
    }


    public static long snap(long t, long[] targets, long tol) {
        long best = t, bd = tol + 1;
        if (targets != null) for (long x : targets) { long d = Math.abs(x - t); if (d <= tol && d < bd) { bd = d; best = x; } }
        return best;
    }


    public static float snapRot(float r, float tol) {
        float n = r % 360f; if (n < 0) n += 360f;
        for (int k = 0; k <= 4; k++) { float q = k * 90f; if (Math.abs(n - q) <= tol) return r - n + q; }
        return r;
    }


    public static long typeMs(int nChars, long len) {
        long t = Math.max(300, Math.min(1600, 55L * Math.max(1, nChars)));
        return Math.max(1, Math.min(t, (long) (len * 0.45)));
    }

    static float clamp01(float x) { return x < 0 ? 0 : x > 1 ? 1 : x; }
    static float easeOut(float x) { x = clamp01(x); return 1 - (1 - x) * (1 - x) * (1 - x); }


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

                float s = p < 0.7f ? 0.55f + (1.08f - 0.55f) * easeOut(p / 0.7f) : 1.08f - 0.08f * easeOut((p - 0.7f) / 0.3f);
                o[1] *= s; o[0] *= clamp01(p / 0.4f);
                break;
            }
            case A_SLIDE: o[2] += (1 - e) * 0.08f; o[0] *= e; break;
            default: break;
        }
    }


    public static int overlayInsert(boolean[] isText) {
        int last = -1;
        for (int i = 0; i < isText.length; i++) if (!isText[i]) last = i;
        return last + 1;
    }


    public static int step(int i, int dir, int n) { int j = i + dir; return j < 0 || j >= n ? i : j; }


    public static String dur(long ms) {
        if (ms < 60000) { long d = Math.max(0, ms) / 100; return (d / 10) + "." + (d % 10) + "s"; }
        long s = ms / 1000; return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }


    public static int[] decodeSize(int vw, int vh, float layerW, float layerH) {
        if (vw <= 0 || vh <= 0) return new int[]{16, 16};
        float want = Math.max(64f, Math.min(1920f, Math.max(layerW, layerH)));
        float k = Math.min(1f, want / Math.max(vw, vh));
        int w = Math.max(16, Math.round(vw * k)), h = Math.max(16, Math.round(vh * k));
        return new int[]{w, h};
    }
}
