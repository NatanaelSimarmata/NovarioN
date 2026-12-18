package com.novarion.app.nv;


public final class Nv156ExPure {
    private Nv156ExPure() {}


    public static final int[] RES = {720, 1080, 1440, 2160};
    public static final String[] RES_LABEL = {"720p", "1080p", "2K", "4K"};
    public static final int[] FPS = {24, 30, 45, 60, 120};
    public static final int[] MBPS = {7, 12, 15, 20};

    public static final int DEF_R = 1, DEF_F = 1, DEF_B = 1;

    public static final int AUDIO_BPS = 192000;


    public static final int OK = 0, R_SIZE = 1, R_FPS = 2, R_BR = 3, R_MEM = 4;


    public interface Caps {

        boolean ok(int w, int h, int fps, int bps);

        int maxFps(int w, int h);

        int maxBps(int w, int h);

        boolean mem(int w, int h);

        int align();
    }


    public static final Caps ALL = new Caps() {
        public boolean ok(int w, int h, int fps, int bps) { return true; }
        public int maxFps(int w, int h) { return 0; }
        public int maxBps(int w, int h) { return 0; }
        public boolean mem(int w, int h) { return true; }
        public int align() { return 2; }
    };


    public static final class Sel {
        public int r = DEF_R, f = DEF_F, b = DEF_B;


        public int bpsX;
        public Sel() {}
        public Sel(int r, int f, int b) { this.r = r; this.f = f; this.b = b; }
        public Sel copy() { Sel s = new Sel(r, f, b); s.bpsX = bpsX; return s; }
        public int fps() { return FPS[f]; }
        public int bps() { return bpsX > 0 ? bpsX : MBPS[b] * 1000000; }
        public boolean same(Sel o) { return o != null && o.r == r && o.f == f && o.b == b && o.bpsX == bpsX; }
        public String toString() { return RES_LABEL[r] + "/" + FPS[f] + "/" + (bpsX > 0 ? bpsX : MBPS[b] * 1000000); }
    }

    static int clampI(int v, int lo, int hi) { return v < lo ? lo : v > hi ? hi : v; }


    public static int floorA(int v, int a) { a = Math.max(2, a); int r = v / a * a; return Math.max(a, r); }

    public static int roundA(int v, int a) { a = Math.max(2, a); int r = (int) Math.round(v / (double) a) * a; return Math.max(a, r); }


    public static int[] size(int baseW, int baseH, int shortSide, int align) {
        if (baseW <= 0 || baseH <= 0) { baseW = 1080; baseH = 1920; }
        boolean land = baseW > baseH;
        int sMin = Math.min(baseW, baseH), sMax = Math.max(baseW, baseH);
        int s = floorA(shortSide, align);
        int l = roundA((int) Math.round(s * (double) sMax / sMin), align);
        if (sMin == sMax) l = s;
        return land ? new int[]{l, s} : new int[]{s, l};
    }


    public static long estimate(int videoBps, long durMs, boolean audio) {
        if (durMs <= 0) return 0;
        double bits = ((double) videoBps + (audio ? AUDIO_BPS : 0)) * durMs / 1000.0;
        return (long) (bits / 8.0 * 1.015);
    }


    public static String sizeText(long bytes, char dec) {
        double mb = bytes / 1048576.0;
        if (mb < 1) return "< 1 MB";
        if (mb < 1000) return Math.round(mb) + " MB";
        long t = Math.round(mb / 1024.0 * 10);
        return (t / 10) + "" + dec + (t % 10) + " GB";
    }


    static boolean proven(int r, int f) { return r <= 1 && f <= 1; }


    public static final class Eval {
        public final int[] res = new int[RES.length], fps = new int[FPS.length], br = new int[MBPS.length];

        public int maxFps, maxMbps;
    }


    public static Eval eval(Caps c, int baseW, int baseH, Sel s) {
        Eval e = new Eval();
        int al = c.align();
        for (int i = 0; i < RES.length; i++) {
            int[] wh = size(baseW, baseH, RES[i], al);
            if (proven(i, 0)) { e.res[i] = OK; continue; }
            if (!c.ok(wh[0], wh[1], 24, 0)) e.res[i] = R_SIZE;
            else if (!c.mem(wh[0], wh[1])) e.res[i] = R_MEM;
        }
        int[] cur = size(baseW, baseH, RES[s.r], al);
        for (int j = 0; j < FPS.length; j++)
            e.fps[j] = proven(s.r, j) || c.ok(cur[0], cur[1], FPS[j], 0) ? OK : R_FPS;
        for (int k = 0; k < MBPS.length; k++)
            e.br[k] = (proven(s.r, s.f) && k <= 1) || c.ok(cur[0], cur[1], 0, MBPS[k] * 1000000) ? OK : R_BR;
        e.maxFps = c.maxFps(cur[0], cur[1]);
        int mb = c.maxBps(cur[0], cur[1]);
        e.maxMbps = mb <= 0 ? 0 : mb / 1000000;
        return e;
    }


    public static int nearest(int[] st, int want) {
        want = clampI(want, 0, st.length - 1);
        if (st[want] == OK) return want;
        for (int d = 1; d < st.length; d++) {
            if (want - d >= 0 && st[want - d] == OK) return want - d;
            if (want + d < st.length && st[want + d] == OK) return want + d;
        }
        return -1;
    }


    public static boolean fix(Caps c, int baseW, int baseH, Sel s) {
        Sel o = s.copy();
        Eval e = eval(c, baseW, baseH, s);
        int r = nearest(e.res, s.r); if (r >= 0) s.r = r;
        e = eval(c, baseW, baseH, s);
        int f = nearest(e.fps, s.f); if (f >= 0) s.f = f;
        e = eval(c, baseW, baseH, s);
        int b = nearest(e.br, s.b); if (b >= 0) s.b = b;
        return !o.same(s);
    }


    public static Sel next(Sel s) {
        Sel n = s.copy();
        if (n.f > DEF_F) { n.f--; return n; }
        if (n.r > 0) { n.r--; return n; }


        if (n.bpsX > 100000) { n.bpsX = Math.max(100000, n.bpsX / 2); return n; }
        if (n.bpsX > 0) { if (n.f > 0) { n.f--; return n; } return null; }
        if (n.b > 0) { n.b--; return n; }
        if (n.f > 0) { n.f--; return n; }
        return null;
    }


    public static String enc(Sel s) { return s.r + "," + s.f + "," + s.b; }
    public static Sel dec(String v) {
        Sel s = new Sel();
        if (v == null) return s;
        String[] p = v.split(",");
        if (p.length != 3) return s;
        try {
            int r = Integer.parseInt(p[0].trim()), f = Integer.parseInt(p[1].trim()), b = Integer.parseInt(p[2].trim());
            if (r < 0 || r >= RES.length || f < 0 || f >= FPS.length || b < 0 || b >= MBPS.length) return s;
            s.r = r; s.f = f; s.b = b;
        } catch (NumberFormatException ignored) {}
        return s;
    }


    public static int legacyBps(int w, int h) { return w * h >= 1080 * 1920 ? 10000000 : 7000000; }


    public static long ptsNs(long i, int fps) { return i * 1000000000L / fps; }
    public static long ptsUs(long i, int fps) { return i * 1000000L / fps; }
    public static long relMs(long i, int fps) { return i * 1000L / fps; }

    public static int frames(long lenMs, int fps) { return (int) Math.max(1, lenMs * fps / 1000); }

    public static int grabEvery(int fps) { return Math.max(1, fps / 10); }
}
