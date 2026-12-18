package com.novarion.app.nv;


public final class Nv152A3dPure {
    private Nv152A3dPure() {}

    public static final int ENGINE_RESONANCE = 0, ENGINE_OPENAL = 1, ENGINE_STEAM = 2;
    public static final int ENC_PCM16 = 2, ENC_FLOAT = 4;


    public static final int ST_OFF = 0, ST_ON = 1, ST_BITEXACT = 2, ST_BYPASS = 3, ST_SYSTEM = 4, ST_NOLIB = 5,
            ST_FORMAT = 6, ST_ENGINE_FAIL = 7, ST_IDLE = 8, ST_STYLE3D = 9;

    public static int engine(int v) { return v == ENGINE_OPENAL || v == ENGINE_STEAM ? v : ENGINE_RESONANCE; }


    public static boolean formatOk(int enc, int ch, int rate) {
        return (enc == ENC_PCM16 || enc == ENC_FLOAT) && ch == 2 && rate >= 8000 && rate <= 384000;
    }


    public static int state(boolean on, boolean bitExact, boolean bypass, boolean style3d, boolean system, boolean libOk,
                            boolean fmtOk, boolean engineFail) {
        if (!on) return ST_OFF;
        if (bitExact) return ST_BITEXACT;
        if (bypass) return ST_BYPASS;
        if (style3d) return ST_STYLE3D;
        if (system) return ST_SYSTEM;
        if (!libOk) return ST_NOLIB;
        if (!fmtOk) return ST_FORMAT;
        if (engineFail) return ST_ENGINE_FAIL;
        return ST_ON;
    }

    public static boolean wantWet(int st) { return st == ST_ON; }


    public static int fadeFrames(int rate) { return Math.max(64, rate / 50); }


    public static float step(float g, float target, int n, int fade) {
        float d = fade <= 0 ? 1f : (float) n / fade;
        if (target > g) { g += d; if (g > target) g = target; }
        else if (target < g) { g -= d; if (g < target) g = target; }
        return g;
    }


    public static final int DRY = 0, WET = 1;


    public static void decide(int path, float g, int want, boolean handleChange, int[] out, float[] tgt) {
        boolean leave = path != want || (path == WET && handleChange);
        if (leave) {
            if (g > 0f) { out[0] = path; tgt[0] = 0f; out[2] = 0; return; }
            out[0] = want; tgt[0] = 1f; out[2] = want == WET ? 1 : 0; return;
        }
        out[0] = path; tgt[0] = 1f; out[2] = 0;
    }


    public static boolean initialOn(boolean hasNewKey, boolean newValue, boolean oldSpatial) {
        return !hasNewKey || newValue;
    }


    public static final int DEFAULT_ENGINE = ENGINE_STEAM;


    public interface Taker { long take(int rate, int eng); }


    public static final class Machine {
        public int path = DRY;
        public float g = 1f;
        public long h, next;
        public int hRate = -1, hEng = -1, nRate = -1, nEng = -1;
        public boolean broken;

        public int use;
        public float g0, g1;
        public boolean reset;
        public long rel0, rel1;
        public long idle;
        final int[] dec = new int[3];
        final float[] tg = new float[1];

        public void step(int st, int eng, int rate, int frames, int fade, Taker taker) {
            rel0 = 0; rel1 = 0; reset = false;
            if (broken && st == ST_ON) st = ST_ENGINE_FAIL;
            int want = wantWet(st) ? WET : DRY;
            boolean change = false;
            if (want == WET) {
                boolean cur = h != 0 && hRate == rate && hEng == eng;
                if (!cur) {
                    if (next == 0 || nRate != rate || nEng != eng) {
                        if (next != 0) { rel0 = next; next = 0; }
                        long c = taker == null ? 0 : taker.take(rate, eng);
                        if (c != 0) { next = c; nRate = rate; nEng = eng; }
                    }
                    if (next != 0) change = true;
                    else if (h == 0) want = DRY;
                }
            }
            decide(path, g, want, change, dec, tg);
            if (dec[0] == WET && next != 0 && (h == 0 || change) && g <= 0f) {
                if (h != 0) rel1 = h;
                h = next; hRate = nRate; hEng = nEng; next = 0;
                dec[2] = 1;
            }
            if (dec[0] == WET && h == 0) { dec[0] = DRY; tg[0] = 1f; }
            use = dec[0];
            reset = dec[2] == 1 && use == WET;
            g0 = g;
            g1 = Nv152A3dPure.step(g, tg[0], frames, fade);
            if (use == WET) idle = 0;
        }


        public void fail() { broken = true; use = DRY; g0 = 0f; g1 = 0f; }


        public long commit(int frames, long maxIdle) {
            path = use; g = g1;
            if (use == DRY && h != 0 && (idle += frames) > maxIdle) { long x = h; h = 0; hRate = -1; hEng = -1; idle = 0; return x; }
            return 0;
        }


        public void flush(int rate) {
            rel0 = 0; rel1 = 0;
            broken = false;
            if (h != 0 && hRate != rate) { rel0 = h; h = 0; hRate = -1; hEng = -1; }
            if (next != 0 && nRate != rate) { rel1 = next; next = 0; }
            reset = false;
            if (path == WET) {
                if (h != 0) { reset = true; g = 0f; }
                else { path = DRY; g = 0f; }
            }
        }


        public void resetAll() {
            rel0 = h; rel1 = next; h = 0; next = 0; hRate = hEng = nRate = nEng = -1;
            path = DRY; g = 1f; broken = false; idle = 0;
        }

        public boolean wetAudible() { return path == WET && g > 0f; }
    }
}
