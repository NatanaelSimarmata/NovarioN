package com.novarion.app.nv;

/**
 * NovarioN 1.23 r5 (worker ex, item 11): pure logic of the video export settings (no android.*).
 * Options, output size per resolution step (aspect kept, encoder alignment), file-size estimate, encoder-support
 * evaluation (which steps are dimmed and why), remembered-choice encoding and the automatic fallback ladder.
 */
public final class Nv156ExPure {
    private Nv156ExPure() {}

    /** Resolution steps = short side in pixels. */
    public static final int[] RES = {720, 1080, 1440, 2160};
    public static final String[] RES_LABEL = {"720p", "1080p", "2K", "4K"};
    public static final int[] FPS = {24, 30, 45, 60, 120};
    public static final int[] MBPS = {7, 12, 15, 20};
    /** Defaults: 1080p / 30 FPS / 12 Mbps. */
    public static final int DEF_R = 1, DEF_F = 1, DEF_B = 1;
    /** AAC bitrate used by Nv121Export.encodeAudio. */
    public static final int AUDIO_BPS = 192000;

    /** Reasons (UI maps them to strings). */
    public static final int OK = 0, R_SIZE = 1, R_FPS = 2, R_BR = 3, R_MEM = 4;

    /** What the phone's H.264 encoder(s) can do. Implemented with MediaCodecInfo.VideoCapabilities on the phone. */
    public interface Caps {
        /** true when an encoder accepts w x h at fps (fps 0 = any rate) and bps (0 = any). */
        boolean ok(int w, int h, int fps, int bps);
        /** highest supported fps at w x h (0 = unknown). */
        int maxFps(int w, int h);
        /** highest supported bitrate in bps for w x h (0 = unknown). */
        int maxBps(int w, int h);
        /** enough heap for rendering frames of w x h. */
        boolean mem(int w, int h);
        /** size alignment (>= 2). */
        int align();
    }

    /** Caps that allow everything (caps query failed / unit tests). */
    public static final Caps ALL = new Caps() {
        public boolean ok(int w, int h, int fps, int bps) { return true; }
        public int maxFps(int w, int h) { return 0; }
        public int maxBps(int w, int h) { return 0; }
        public boolean mem(int w, int h) { return true; }
        public int align() { return 2; }
    };

    /** A chosen setting (indices into RES / FPS / MBPS). */
    public static final class Sel {
        public int r = DEF_R, f = DEF_F, b = DEF_B;
        /** 304: override bitrate eksak (bps) di luar langkah slider, mis. WA 1,3 Mbps; 0 = pakai MBPS[b].
         *  Tidak ikut enc()/dec(): bukan pilihan manual yang diingat, hanya arahan preset. */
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

    /** Rounds down to a multiple of a (a >= 2), never below a. */
    public static int floorA(int v, int a) { a = Math.max(2, a); int r = v / a * a; return Math.max(a, r); }
    /** Rounds to the nearest multiple of a (a >= 2), never below a. */
    public static int roundA(int v, int a) { a = Math.max(2, a); int r = (int) Math.round(v / (double) a) * a; return Math.max(a, r); }

    /**
     * Output size for a resolution step: the short side becomes RES[r] (aligned down), the long side keeps the
     * base aspect (rounded to the alignment). Returns {w, h}.
     */
    public static int[] size(int baseW, int baseH, int shortSide, int align) {
        if (baseW <= 0 || baseH <= 0) { baseW = 1080; baseH = 1920; }
        boolean land = baseW > baseH;
        int sMin = Math.min(baseW, baseH), sMax = Math.max(baseW, baseH);
        int s = floorA(shortSide, align);
        int l = roundA((int) Math.round(s * (double) sMax / sMin), align);
        if (sMin == sMax) l = s;
        return land ? new int[]{l, s} : new int[]{s, l};
    }

    /** Estimated MP4 size in bytes: (video + audio bitrate) x duration, plus ~1.5% container overhead. */
    public static long estimate(int videoBps, long durMs, boolean audio) {
        if (durMs <= 0) return 0;
        double bits = ((double) videoBps + (audio ? AUDIO_BPS : 0)) * durMs / 1000.0;
        return (long) (bits / 8.0 * 1.015);
    }

    /** Size text: "< 1 MB", "25 MB", "1.2 GB" (decimal separator given by the caller's language). */
    public static String sizeText(long bytes, char dec) {
        double mb = bytes / 1048576.0;
        if (mb < 1) return "< 1 MB";
        if (mb < 1000) return Math.round(mb) + " MB";
        long t = Math.round(mb / 1024.0 * 10);
        return (t / 10) + "" + dec + (t % 10) + " GB";
    }

    /** Proven combos (the pre-r5 export path ran at 1080 short side / 30 FPS on Nova's phones): never dimmed. */
    static boolean proven(int r, int f) { return r <= 1 && f <= 1; }

    /** Support result for one option row. */
    public static final class Eval {
        public final int[] res = new int[RES.length], fps = new int[FPS.length], br = new int[MBPS.length];
        /** extra numbers for the reason text: max fps at the current size, max Mbps. */
        public int maxFps, maxMbps;
    }

    /** Evaluates every option against the encoder for the CURRENT other selections (base size = editor canvas). */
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

    /** Nearest enabled index to want: the next lower first, else the next higher; -1 when none. */
    public static int nearest(int[] st, int want) {
        want = clampI(want, 0, st.length - 1);
        if (st[want] == OK) return want;
        for (int d = 1; d < st.length; d++) {
            if (want - d >= 0 && st[want - d] == OK) return want - d;
            if (want + d < st.length && st[want + d] == OK) return want + d;
        }
        return -1;
    }

    /** Moves a selection onto supported options (resolution, then fps at that size, then bitrate). Returns true if changed. */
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

    /**
     * Automatic fallback when the encoder still refuses a setting at export: the nearest LOWER setting.
     * Order: fps above 30 down one step, then resolution down, then bitrate down, then 30 -> 24 FPS. null = nothing lower.
     */
    public static Sel next(Sel s) {
        Sel n = s.copy();
        if (n.f > DEF_F) { n.f--; return n; }
        if (n.r > 0) { n.r--; return n; }
        // 304: override bitrate preset (WA 1,3 Mbps) diturunkan separuh, tidak
        // pernah melompat naik ke langkah slider (7 Mbps) saat fallback.
        if (n.bpsX > 100000) { n.bpsX = Math.max(100000, n.bpsX / 2); return n; }
        if (n.bpsX > 0) { if (n.f > 0) { n.f--; return n; } return null; }
        if (n.b > 0) { n.b--; return n; }
        if (n.f > 0) { n.f--; return n; }
        return null;
    }

    /** Remembered choice "r,f,b" (invalid -> defaults). */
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

    /** Pre-r5 bitrate (used when an export runs without a chosen setting). */
    public static int legacyBps(int w, int h) { return w * h >= 1080 * 1920 ? 10000000 : 7000000; }

    /** Presentation time of frame i in ns / us and the drawing time in ms, exact at any fps (no ms truncation drift). */
    public static long ptsNs(long i, int fps) { return i * 1000000000L / fps; }
    public static long ptsUs(long i, int fps) { return i * 1000000L / fps; }
    public static long relMs(long i, int fps) { return i * 1000L / fps; }
    /** Number of frames for lenMs at fps (>= 1). */
    public static int frames(long lenMs, int fps) { return (int) Math.max(1, lenMs * fps / 1000); }
    /** Background-composite grab interval in frames (~10 per second, like the old "every 3rd frame at 30"). */
    public static int grabEvery(int fps) { return Math.max(1, fps / 10); }
}
