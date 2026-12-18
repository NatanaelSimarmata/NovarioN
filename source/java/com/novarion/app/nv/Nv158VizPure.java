package com.novarion.app.nv;

/**
 * NovarioN Truth Final r7 item 20 (worker viz): pure maths of the "Audio Visualizer &amp; Siluet Gelap"
 * video template (9:16). No android.* — unit-tested in qa158/viz.
 *
 * Real audio analysis: the whole mixed segment PCM is precomputed ONCE (preview mix and export mix go
 * through the same Nv152VtBeat.analyse, so preview == export) into a 30 Hz spectrum: Hann-windowed
 * 1024-point FFT per frame, 48 log bands 30 Hz–12 kHz (peak bin per band, dB mapped, treble tilt),
 * attack/release smoothing baked in, plus bass / bass-hit onset envelope / RMS level per frame.
 * The renderer only interpolates between stored frames by video time — no per-frame FFT, no
 * allocations, seeking back is exact. When no analysis exists yet (card preview, mix not ready) a
 * deterministic synthetic spectrum from the beat grid is used instead.
 */
public final class Nv158VizPure {
    private Nv158VizPure() {}

    public static final int BANDS = 48;
    public static final int FFT_N = 1024;
    public static final int FPS = 30;
    public static final float F_LO = 30f, F_HI = 12000f;
    /** Default theme colour: deep purple (Nova's reference), user-changeable in Overlay. */
    public static final int DEF_COL = 0xFF6A2BD8;

    public static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
    public static float smooth(float v) { v = clamp01(v); return v * v * (3f - 2f * v); }
    public static float lerp(float a, float b, float f) { return a + (b - a) * f; }

    /** Centre text: empty / blank = "NovarioN" (editable in Teks). */
    public static String centreText(String s) {
        return s == null || s.trim().length() == 0 ? "NovarioN" : s.trim();
    }

    /**
     * Centre text lines: an explicit space in a long text stacks into two lines (like the reference's
     * two stacked words); short text stays one line. Returns 1–2 lines.
     */
    public static String[] centreLines(String s) {
        String t = centreText(s);
        int sp = t.indexOf(' ');
        if (t.length() > 9 && sp > 0 && sp < t.length() - 1) {
            // split at the space nearest the middle
            int best = sp;
            for (int i = sp; i < t.length(); i++)
                if (t.charAt(i) == ' ' && Math.abs(i - t.length() / 2) < Math.abs(best - t.length() / 2)) best = i;
            String a = t.substring(0, best).trim(), b = t.substring(best + 1).trim();
            if (a.length() > 0 && b.length() > 0) return new String[]{a, b};
        }
        return new String[]{t};
    }

    // ------------------------------------------------------------------ colour helpers (ARGB ints)
    public static int withAlpha(int c, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (c & 0x00FFFFFF);
    }
    public static int scale(int c, float f) {
        int r = Math.min(255, Math.round(((c >> 16) & 255) * f));
        int g = Math.min(255, Math.round(((c >> 8) & 255) * f));
        int b = Math.min(255, Math.round((c & 255) * f));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
    public static int mix(int a, int b, float f) {
        f = clamp01(f);
        int r = Math.round(lerp((a >> 16) & 255, (b >> 16) & 255, f));
        int g = Math.round(lerp((a >> 8) & 255, (b >> 8) & 255, f));
        int bl = Math.round(lerp(a & 255, b & 255, f));
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    // ------------------------------------------------------------------ spectrum precompute
    /** Precomputed spectrum of the whole segment: frames at FPS, BANDS bytes each + bass/hit/level. */
    public static final class Spec {
        public int frames;
        public byte[] bands;   // frames * BANDS, 0..255
        public byte[] bass, hit, level;
        public boolean ok() { return frames > 0 && bands != null && bands.length >= frames * BANDS; }
    }

    /** Band centre frequency (log scale). */
    public static float bandFreq(int b) {
        float f = BANDS <= 1 ? 0f : b / (float) (BANDS - 1);
        return (float) (F_LO * Math.pow(F_HI / F_LO, f));
    }

    /** Iterative radix-2 FFT, in place. re/im length must be a power of two. */
    public static void fft(float[] re, float[] im) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j ^= bit;
            if (i < j) {
                float tr = re[i]; re[i] = re[j]; re[j] = tr;
                float ti = im[i]; im[i] = im[j]; im[j] = ti;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = -2 * Math.PI / len;
            float wr = (float) Math.cos(ang), wi = (float) Math.sin(ang);
            int half = len >> 1;
            for (int i = 0; i < n; i += len) {
                float cr = 1f, ci = 0f;
                for (int k = 0; k < half; k++) {
                    int a = i + k, b = a + half;
                    float vr = re[b] * cr - im[b] * ci;
                    float vi = re[b] * ci + im[b] * cr;
                    re[b] = re[a] - vr; im[b] = im[a] - vi;
                    re[a] += vr; im[a] += vi;
                    float ncr = cr * wr - ci * wi;
                    ci = cr * wi + ci * wr; cr = ncr;
                }
            }
        }
    }

    /**
     * Analyses mixed PCM (interleaved shorts) into a Spec covering totalMs of video time.
     * cancel (nullable) aborts early and returns null. Deterministic for the same PCM.
     */
    public static Spec analyse(short[] data, int ch, int rate, long totalMs,
                               java.util.concurrent.atomic.AtomicBoolean cancel) {
        if (data == null || rate <= 0 || totalMs <= 0) return null;
        ch = Math.max(1, ch);
        int frames = (int) Math.max(1, (totalMs * FPS + 999) / 1000 + 1);
        Spec s = new Spec();
        s.frames = frames;
        s.bands = new byte[frames * BANDS];
        s.bass = new byte[frames]; s.hit = new byte[frames]; s.level = new byte[frames];
        float[] re = new float[FFT_N], im = new float[FFT_N], win = new float[FFT_N];
        double winSum = 0;
        for (int i = 0; i < FFT_N; i++) {
            win[i] = (float) (0.5 - 0.5 * Math.cos(2 * Math.PI * i / (FFT_N - 1)));
            winSum += win[i];
        }
        // bin range per band (peak bin inside), precomputed once
        int[] bLo = new int[BANDS], bHi = new int[BANDS];
        for (int b = 0; b < BANDS; b++) {
            float f0 = bandFreq(b), f1 = b + 1 < BANDS ? bandFreq(b + 1) : F_HI * 1.18f;
            bLo[b] = Math.max(1, Math.round(f0 * FFT_N / rate));
            bHi[b] = Math.min(FFT_N / 2 - 1, Math.max(bLo[b], Math.round(f1 * FFT_N / rate)));
        }
        int totalSamples = data.length / ch;
        float[] prev = new float[BANDS];
        float prevBass = 0f, hitEnv = 0f, bassAvg = 0f;
        for (int fr = 0; fr < frames; fr++) {
            if (cancel != null && (fr & 63) == 0 && cancel.get()) return null;
            long centre = (long) fr * rate / FPS;              // sample index of frame centre
            long start = centre - FFT_N / 2;
            double rms = 0;
            for (int i = 0; i < FFT_N; i++) {
                long idx = start + i;
                float v = 0f;
                if (idx >= 0 && idx < totalSamples) {
                    int o = (int) idx * ch;
                    v = data[o] / 32768f;
                    if (ch > 1) v = (v + data[o + 1] / 32768f) * 0.5f;
                }
                rms += v * v;
                re[i] = v * win[i]; im[i] = 0f;
            }
            fft(re, im);
            float bass = 0f;
            for (int b = 0; b < BANDS; b++) {
                float peak = 0f;
                for (int k = bLo[b]; k <= bHi[b]; k++) {
                    float m = (float) Math.sqrt(re[k] * re[k] + im[k] * im[k]);
                    if (m > peak) peak = m;
                }
                float amp = (float) (2.0 * peak / winSum);      // ≈ sine amplitude 0..1
                float db = (float) (20 * Math.log10(amp + 1e-7));
                float tilt = 0.14f * b / (BANDS - 1);           // treble reads lower: lift it a little
                float v = clamp01((db + 56f) / 48f + tilt);
                v = (float) Math.pow(v, 1.25);                  // keep quiet parts dark, hits aggressive
                float p = prev[b];
                v = v > p ? p + (v - p) * 0.88f : p + (v - p) * 0.42f;   // fast attack, slower release
                prev[b] = v;
                s.bands[fr * BANDS + b] = (byte) Math.round(v * 255f);
                if (b < 6 && v > bass) bass = v;
            }
            // bass-hit onset envelope: positive jump over the recent bass average, decaying
            float onset = Math.max(0f, bass - Math.max(prevBass, bassAvg)) * 2.6f;
            hitEnv = Math.max(clamp01(onset), hitEnv * 0.80f);
            bassAvg = bassAvg * 0.92f + bass * 0.08f;
            prevBass = bass;
            float rmsDb = (float) (10 * Math.log10(rms / FFT_N + 1e-9));
            s.bass[fr] = (byte) Math.round(bass * 255f);
            s.hit[fr] = (byte) Math.round(hitEnv * 255f);
            s.level[fr] = (byte) Math.round(clamp01((rmsDb + 42f) / 36f) * 255f);
        }
        return s;
    }

    /**
     * Interpolated spectrum at video ms t into out[BANDS]; meta = {bass, hit, level} (nullable).
     * Pure function of t (seek-safe). Returns false when spec is unusable.
     */
    public static boolean specInto(Spec s, long t, float[] out, float[] meta) {
        if (s == null || !s.ok() || out == null || out.length < BANDS) return false;
        float x = Math.max(0f, t * FPS / 1000f);
        int i = (int) x;
        if (i >= s.frames - 1) { i = s.frames - 1; x = i; }
        float f = x - i;
        int j = Math.min(s.frames - 1, i + 1);
        for (int b = 0; b < BANDS; b++) {
            float a = (s.bands[i * BANDS + b] & 255) / 255f;
            float c = (s.bands[j * BANDS + b] & 255) / 255f;
            out[b] = a + (c - a) * f;
        }
        if (meta != null && meta.length >= 3) {
            meta[0] = lerp((s.bass[i] & 255) / 255f, (s.bass[j] & 255) / 255f, f);
            meta[1] = lerp((s.hit[i] & 255) / 255f, (s.hit[j] & 255) / 255f, f);
            meta[2] = lerp((s.level[i] & 255) / 255f, (s.level[j] & 255) / 255f, f);
        }
        return true;
    }

    // ------------------------------------------------------------------ synthetic fallback (no analysis yet)
    /** Deterministic 0..1 hash of (seed, key). */
    public static float hash(long seed, long key) {
        long x = seed * 0x9E3779B97F4A7C15L + key * 0xBF58476D1CE4E5B9L + 0x94D049BB133111EBL;
        x ^= x >>> 30; x *= 0xBF58476D1CE4E5B9L; x ^= x >>> 27; x *= 0x94D049BB133111EBL; x ^= x >>> 31;
        return ((x >>> 11) & ((1L << 53) - 1)) / (float) (1L << 53);
    }

    /**
     * Fallback spectrum before the real analysis lands (card preview / mix not ready): lobes driven by
     * the beat phase (0 = on the beat) + energy, jitter quantised to 90 ms so it feels like a spectrum,
     * not a sine wave. Same t = same frame.
     */
    public static void synth(long t, long seed, float energy, float beatPhase, float[] out, float[] meta) {
        float e = 0.35f + 0.65f * clamp01(energy);
        float pulse = (float) Math.exp(-3.2f * clamp01(beatPhase));
        long q = t / 90;
        for (int b = 0; b < BANDS; b++) {
            float bf = b / (float) (BANDS - 1);
            float wave = 0.5f + 0.5f * (float) Math.sin(t / 310.0 + b * 0.55 + Math.sin(t / 977.0 + b * 0.13) * 2.2);
            float jit = hash(seed, q * 131L + b);
            float v = e * (0.22f + 0.78f * pulse * (1f - bf * 0.55f)) * (0.45f + 0.55f * wave) * (0.55f + 0.45f * jit);
            out[b] = clamp01(v);
        }
        if (meta != null && meta.length >= 3) {
            meta[0] = clamp01(e * pulse);
            meta[1] = clamp01(pulse * pulse * e);
            meta[2] = clamp01(energy);
        }
    }

    // ------------------------------------------------------------------ ring geometry
    /**
     * Band position 0..1 around the ring. p = 0 at the top, clockwise. Left/right symmetrical
     * (bandPos(p) == bandPos(1-p)); bass (0) at top and bottom, treble (1) at the sides — the big
     * lobes of the reference sit top/bottom/side like this.
     */
    public static float bandPos(float p) {
        p = p - (float) Math.floor(p);
        float m = p < 0.5f ? p * 2f : (1f - p) * 2f;            // 0 top, 1 bottom, both sides
        return m < 0.5f ? m * 2f : (1f - m) * 2f;                // 0 top/bottom, 1 sides
    }

    /** Smoothed band value at ring position p (neighbour blend so lobes are round, not spiky). */
    public static float sample(float[] bands, float p) {
        float x = bandPos(p) * (BANDS - 1);
        int i = (int) x;
        float f = x - i;
        float a = bands[Math.max(0, i - 1)], b = bands[i];
        float c = bands[Math.min(BANDS - 1, i + 1)], d = bands[Math.min(BANDS - 1, i + 2)];
        float v = b + (c - b) * f;
        float w = a * 0.18f + v * 0.64f + d * 0.18f;
        return clamp01(w);
    }

    /** Ring radius for band value v: aggressive — a full hit more than half again the base radius. */
    public static float ringR(float baseR, float v, float hit) {
        return baseR * (1f + 0.62f * (float) Math.pow(clamp01(v), 1.3) + 0.05f * clamp01(hit));
    }

    // ------------------------------------------------------------------ camera / sweep / fade
    /** Zoom pulse on bass hits (1 = rest). */
    public static float zoom(float hit, float level) {
        return 1f + 0.045f * clamp01(hit) + 0.012f * clamp01(level);
    }

    /** Light camera shake offset (fractions of W) into out[2]; value noise, scaled by the hit envelope. */
    public static void shake(long seed, long t, float hit, float[] out) {
        float amp = 0.0045f * clamp01(hit);
        out[0] = (noise(seed, t, 1) - 0.5f) * 2f * amp;
        out[1] = (noise(seed, t, 2) - 0.5f) * 2f * amp;
    }
    static float noise(long seed, long t, long k) {
        long step = 55;
        long i = t / step;
        float f = smooth((t - i * step) / (float) step);
        return lerp(hash(seed, i * 17 + k), hash(seed, (i + 1) * 17 + k), f);
    }

    /**
     * Light-sweep position across the centre text: -0.25..1.25 while sweeping, then parked off-text.
     * One sweep every periodMs (2 beats), sweeping during the first 45% — synced to the rhythm.
     */
    public static float sweepX(long t, long periodMs) {
        if (periodMs < 200) periodMs = 1000;
        float ph = (t % periodMs) / (float) periodMs;
        if (ph > 0.45f) return 1.3f;
        return -0.25f + 1.55f * smooth(ph / 0.45f);
    }

    /** Fade in/out from black (same feel as the other templates). */
    public static float fade(long t, long dur) {
        float a = clamp01(t / 450f);
        if (dur > 0) a = Math.min(a, clamp01((dur - t) / 550f));
        return a;
    }

    // ------------------------------------------------------------------ particles + fog (toward camera)
    public static final int PARTICLES = 72;
    public static final int FOG = 6;

    /**
     * Particle i at t into out = {x, y (fractions of W/H), size (fraction of W), alpha, rotationDeg,
     * foreground 0/1}. Deterministic cycles: each particle spawns near the centre, flies outward and
     * grows (toward the camera), fading in/out. A few are big soft foreground petals like the reference.
     */
    public static void particle(int i, long seed, long t, float[] out) {
        float r0 = hash(seed, i * 7L + 1), r1 = hash(seed, i * 7L + 2), r2 = hash(seed, i * 7L + 3);
        float r3 = hash(seed, i * 7L + 4), r4 = hash(seed, i * 7L + 5);
        boolean fg = i >= PARTICLES - 9;
        long life = fg ? 2600 + (long) (r0 * 2200) : 3000 + (long) (r0 * 3200);
        long tt = t + (long) (r1 * 20000);
        long cycle = tt / life;
        float ph = (tt - cycle * life) / (float) life;
        float ang = (float) (hash(seed, i * 977L + cycle) * Math.PI * 2);
        float dist = 0.06f + 0.62f * ph * ph * (0.55f + 0.45f * r2);
        float cx = 0.5f, cy = 0.38f;
        out[0] = cx + (float) Math.cos(ang) * dist * 0.72f;
        out[1] = cy + (float) Math.sin(ang) * dist;
        float grow = 0.25f + 1.9f * ph * ph;
        out[2] = (fg ? 0.10f + 0.13f * r3 : 0.006f + 0.020f * r3) * grow;
        float aIn = clamp01(ph / 0.16f), aOut = clamp01((1f - ph) / 0.30f);
        out[3] = Math.min(aIn, aOut) * (fg ? 0.50f : 0.85f);
        out[4] = r4 * 360f + ph * (r2 > 0.5f ? 140f : -140f);
        out[5] = fg ? 1f : 0f;
    }

    /** Fog bank i at t into out = {x, y, rx, ry (fractions), alpha}: thin, slow, drifting sideways. */
    public static void fog(int i, long seed, long t, float[] out) {
        float r0 = hash(seed, 5000 + i * 3L), r1 = hash(seed, 5001 + i * 3L), r2 = hash(seed, 5002 + i * 3L);
        float drift = ((t * (0.006f + 0.010f * r2) / 1000f + r0 * 2f) % 2.4f) - 0.7f;
        out[0] = drift;
        out[1] = 0.16f + 0.72f * r1 + 0.02f * (float) Math.sin(t / 4200.0 + i * 1.9);
        out[2] = 0.42f + 0.30f * r2;
        out[3] = 0.045f + 0.05f * r0;
        out[4] = 0.05f + 0.07f * r1;
    }
}
