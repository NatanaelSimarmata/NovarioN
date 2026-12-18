package com.novarion.app.nv;

/**
 * NovarioN 1.23 (vc23) C15 — pure logic of "Dol by Amura" › Audio 3D (no Android types; unit-tested in qa152/a3d).
 * Decides whether the 3D engine may run for the current buffer, and drives the fade state machine of Nv152A3dTap
 * (fade out the current path -> switch path -> fade in; every change is click-free and never jumps in level).
 */
public final class Nv152A3dPure {
    private Nv152A3dPure() {}

    public static final int ENGINE_RESONANCE = 0, ENGINE_OPENAL = 1, ENGINE_STEAM = 2;   // 249 (1.32): Steam Audio (Valve), UI name "Amura"
    public static final int ENC_PCM16 = 2, ENC_FLOAT = 4;   // media3 C.ENCODING_PCM_16BIT / C.ENCODING_PCM_FLOAT

    /** Why Audio 3D is (not) running. Order = priority shown in the sheet. */
    public static final int ST_OFF = 0, ST_ON = 1, ST_BITEXACT = 2, ST_BYPASS = 3, ST_SYSTEM = 4, ST_NOLIB = 5,
            ST_FORMAT = 6, ST_ENGINE_FAIL = 7, ST_IDLE = 8, ST_STYLE3D = 9;

    public static int engine(int v) { return v == ENGINE_OPENAL || v == ENGINE_STEAM ? v : ENGINE_RESONANCE; }

    /** Processor accepts the format at all (stereo PCM16/float, sane rate). Everything else = inactive (zero cost). */
    public static boolean formatOk(int enc, int ch, int rate) {
        return (enc == ENC_PCM16 || enc == ENC_FLOAT) && ch == 2 && rate >= 8000 && rate <= 384000;
    }

    /**
     * State for the current stream. on = user switch; bitExact = Lossless bit-exact playback (aq);
     * bypass = Nv148Bp.bypass() (bit-perfect USB / Driver NovarioN); system = Android Spatializer already spatializes;
     * style3d = "Sound style" 3D (Nv119Fx.D3) chosen in the player (never two 3D effects at once);
     * libOk = native library loaded; engineFail = the chosen engine could not start at this rate.
     */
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

    /** Fade length in frames (20 ms, at least 64 frames). */
    public static int fadeFrames(int rate) { return Math.max(64, rate / 50); }

    /**
     * Gain at the end of a buffer of n frames, moving toward target (0 or 1) by n/fade.
     */
    public static float step(float g, float target, int n, int fade) {
        float d = fade <= 0 ? 1f : (float) n / fade;
        if (target > g) { g += d; if (g > target) g = target; }
        else if (target < g) { g -= d; if (g < target) g = target; }
        return g;
    }

    /** Path machine. path: 0 dry, 1 wet. Returns the new path given the gain at the START of the buffer. */
    public static final int DRY = 0, WET = 1;

    /**
     * One decision for a buffer. Inputs: current path + gain, desired path, whether the wet handle must change
     * (engine/rate switch while wet). Output in out[0]=path to use for this buffer, out[1]=target gain (0/1),
     * out[2]=1 if the native state must be reset before use (fresh entry into wet).
     */
    public static void decide(int path, float g, int want, boolean handleChange, int[] out, float[] tgt) {
        boolean leave = path != want || (path == WET && handleChange);
        if (leave) {
            if (g > 0f) { out[0] = path; tgt[0] = 0f; out[2] = 0; return; }   // fade the old path out first
            out[0] = want; tgt[0] = 1f; out[2] = want == WET ? 1 : 0; return;   // gain 0: switch now, fade in
        }
        out[0] = path; tgt[0] = 1f; out[2] = 0;
    }

    /**
     * 265 (Nova 2026-12-16): Audio 3D is ON by default for a fresh install / a pref that was
     * never set, with Amura (ENGINE_STEAM) as the default engine (seeded by Nv152A3d before
     * load() reads K_ENGINE; Resonance fallback when Amura is unavailable is the other
     * worker's steamOk/load path). A stored choice always wins: hasNewKey -> newValue as-is,
     * so a user who turned Audio 3D off stays off. oldSpatial (1.09 "Suara Spasial") is kept
     * in the signature for the existing load() call but no longer decides anything.
     */
    public static boolean initialOn(boolean hasNewKey, boolean newValue, boolean oldSpatial) {
        return !hasNewKey || newValue;
    }

    /** 265: default engine when K_ENGINE was never set (Amura). A stored engine always wins. */
    public static final int DEFAULT_ENGINE = ENGINE_STEAM;

    /** Source of native handles (Nv152A3d.take on the phone; a fake in the unit test). 0 = not ready yet. */
    public interface Taker { long take(int rate, int eng); }

    /**
     * Per-stream state machine of Nv152A3dTap, kept here so it is unit-tested exactly as it runs.
     * Call step() once per buffer, then (if the wet path failed) fail(); perform rel0/rel1 releases; use path/g0/g1/reset.
     */
    public static final class Machine {
        public int path = DRY;
        public float g = 1f;
        public long h, next;
        public int hRate = -1, hEng = -1, nRate = -1, nEng = -1;
        public boolean broken;
        // outputs of step()
        public int use;          // path for this buffer
        public float g0, g1;     // gain ramp for this buffer
        public boolean reset;    // native reset before processing
        public long rel0, rel1;  // handles the caller must release (0 = none)
        public long idle;        // dry frames while holding a handle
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
                    if (next != 0) change = true;      // a matching handle is ready: switch (fade the old path first)
                    else if (h == 0) want = DRY;       // nothing ready: stay dry (an old wet engine keeps playing)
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

        /** The wet path could not process this buffer: output silence now, fade dry in afterwards. */
        public void fail() { broken = true; use = DRY; g0 = 0f; g1 = 0f; }

        /** After the buffer: commit; returns a handle to release when dry for longer than maxIdle frames (else 0). */
        public long commit(int frames, long maxIdle) {
            path = use; g = g1;
            if (use == DRY && h != 0 && (idle += frames) > maxIdle) { long x = h; h = 0; hRate = -1; hEng = -1; idle = 0; return x; }
            return 0;
        }

        /** Flush (seek / new song / format). Returns handles to release (in rel0/rel1). */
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

        /** Player released: everything goes. */
        public void resetAll() {
            rel0 = h; rel1 = next; h = 0; next = 0; hRate = hEng = nRate = nEng = -1;
            path = DRY; g = 1f; broken = false; idle = 0;
        }

        public boolean wetAudible() { return path == WET && g > 0f; }
    }
}
