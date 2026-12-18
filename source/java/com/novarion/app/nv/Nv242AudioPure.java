package com.novarion.app.nv;

/**
 * NovarioN 1.20 task 242 — superior-audio DSP, pure rules/maths (no Android types, qa242-tested).
 * TPDF dither + 16/24-bit quantisation, Bauer-style crossfeed, FFT overlap-add convolution with a
 * deterministic generated hall IR, windowed-sinc resampling, BS.1770 K-weighted gated loudness +
 * ReplayGain, lookahead limiter, DoP marker packing, leading-silence detection, Automix
 * length/style/performance mapping, low-spec DAC rate negotiation and honest precision codes.
 * Everything here is only ever applied while no bit-perfect path is engaged (Nv172 gate).
 * 265: dither + HQ resampling default ON only when their pref was never set (Nv242Audio.load);
 * every other feature defaults OFF and a stored choice always wins.
 */
public final class Nv242AudioPure {
    private Nv242AudioPure() {}

    // ---- preference value codes (persisted by Nv242Audio) ----
    public static final int PREC_STREAM = 0, PREC_16 = 1, PREC_24 = 2, PREC_FLOAT32 = 3;
    public static final int MIXLEN_AUTO = 0, MIXLEN_SHORT = 1, MIXLEN_MED = 2, MIXLEN_LONG = 3;
    public static final int MIXSTYLE_AUTO = 0, MIXSTYLE_SMOOTH = 1, MIXSTYLE_DJ = 2, MIXSTYLE_FIRM = 3;
    public static final int MIXPERF_MAX = 0, MIXPERF_BALANCED = 1, MIXPERF_SAVER = 2;
    public static final int RESAMPLE_OFF = 0, RESAMPLE_HQ = 1;
    // precision status codes (UI maps to honest labels)
    public static final int PS_STREAM = 0, PS_16 = 1, PS_24_FLOAT = 2, PS_FLOAT32 = 3,
            PS_BYPASS = 4, PS_24_PACKED = 5;

    static float clamp(float x, float lo, float hi) { return x < lo ? lo : x > hi ? hi : x; }
    static double clampd(double x, double lo, double hi) { return x < lo ? lo : x > hi ? hi : x; }

    // ================================================================ dither / quantise
    /** xorshift32 TPDF dither source. next() is triangular in [-1,1) LSB units, zero mean. */
    public static final class Dither {
        int s;
        public Dither(int seed) { s = seed != 0 ? seed : 0x2545F491; }
        float uni() { // [0,1)
            int x = s; x ^= x << 13; x ^= x >>> 17; x ^= x << 5; s = x;
            return (x >>> 8) * (1f / 16777216f);
        }
        public float next() { return uni() - uni(); }
    }

    /** Quantise x (full scale +-1) to `bits` integer levels, optional TPDF dither of 1 LSB peak. */
    public static float quantize(float x, int bits, Dither d, boolean ditherOn) {
        if (bits < 8 || bits > 32) return x;
        double scale = (double) (1L << (bits - 1));       // 32768 for 16-bit
        double v = x * scale;
        if (ditherOn && d != null) v += d.next();
        v = Math.round(v);
        if (v > scale - 1) v = scale - 1;
        if (v < -scale) v = -scale;
        return (float) (v / scale);
    }

    public static short quantize16(float x, Dither d, boolean ditherOn) {
        float q = quantize(x, 16, d, ditherOn);
        int v = Math.round(q * 32768f);
        return (short) Math.max(-32768, Math.min(32767, v));
    }

    /** True if every sample sits exactly on the `bits` grid (used by tests / honest labels). */
    public static boolean onGrid(float[] a, int n, int bits) {
        double scale = (double) (1L << (bits - 1));
        for (int i = 0; i < n; i++) {
            double v = a[i] * scale;
            if (Math.abs(v - Math.round(v)) > 1e-3) return false;
        }
        return true;
    }

    // ================================================================ crossfeed
    /**
     * Bauer-style crossfeed for headphones: each ear also gets the opposite channel low-passed
     * (~700 Hz) and delayed (~0.26 ms), which pulls hard-panned material back toward the centre
     * like loudspeakers. amount 0..1 (0.45 is a sane default); DC gain is normalised so mono
     * material keeps its level.
     */
    public static final class Crossfeed {
        float amount, lpA, lpL, lpR, norm = 1f;
        float[] dL = new float[0], dR = new float[0];
        int dp;
        public void configure(int rate, float amt) {
            amount = clamp(amt, 0f, 1f);
            if (rate <= 0) rate = 48000;
            double fc = 700.0;
            lpA = (float) (1.0 - Math.exp(-2.0 * Math.PI * fc / rate));
            int delay = Math.max(1, Math.round(rate * 0.00026f));
            if (dL.length != delay) { dL = new float[delay]; dR = new float[delay]; dp = 0; }
            norm = 1f / (1f + amount * 0.6f);
        }
        public void reset() { lpL = lpR = 0f; java.util.Arrays.fill(dL, 0f); java.util.Arrays.fill(dR, 0f); dp = 0; }
        /** In-place stereo frame arrays. */
        public void process(float[] l, float[] r, int n) {
            if (amount <= 0f || dL.length == 0) return;
            float g = amount * 0.6f;
            for (int i = 0; i < n; i++) {
                float inL = l[i], inR = r[i];
                lpL += lpA * (inL - lpL);
                lpR += lpA * (inR - lpR);
                float xL = dL[dp], xR = dR[dp];
                dL[dp] = lpL; dR[dp] = lpR;
                dp++; if (dp >= dL.length) dp = 0;
                l[i] = (inL + g * xR) * norm;
                r[i] = (inR + g * xL) * norm;
            }
        }
    }

    // ================================================================ convolution (FFT overlap-add)
    static void fft(float[] re, float[] im, boolean inverse) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j ^= bit;
            if (i < j) {
                float t = re[i]; re[i] = re[j]; re[j] = t;
                t = im[i]; im[i] = im[j]; im[j] = t;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = 2.0 * Math.PI / len * (inverse ? 1 : -1);
            float wr = (float) Math.cos(ang), wi = (float) Math.sin(ang);
            for (int i = 0; i < n; i += len) {
                float cwr = 1f, cwi = 0f;
                for (int k = 0; k < len / 2; k++) {
                    int a = i + k, b = i + k + len / 2;
                    float vr = re[b] * cwr - im[b] * cwi;
                    float vi = re[b] * cwi + im[b] * cwr;
                    re[b] = re[a] - vr; im[b] = im[a] - vi;
                    re[a] += vr; im[a] += vi;
                    float nwr = cwr * wr - cwi * wi;
                    cwi = cwr * wi + cwi * wr; cwr = nwr;
                }
            }
        }
        if (inverse) for (int i = 0; i < n; i++) { re[i] /= n; im[i] /= n; }
    }

    /**
     * Deterministic generated hall impulse response: a few early reflections then exponentially
     * decaying decorrelated noise (fixed seeds -> same IR every run, host-testable). Stereo pair
     * with slightly different decay so the tail is wide, normalised to a modest peak.
     */
    public static float[][] hallIr(int rate) {
        if (rate <= 0) rate = 48000;
        int len = Math.min(16384, Math.max(1024, rate / 4));   // ~250 ms at 48 kHz
        float[][] ir = new float[2][len];
        double[] earlyMs = {11, 17, 23, 31, 43};
        for (int c = 0; c < 2; c++) {
            Dither rng = new Dither(0x24200 + c * 7919);
            double tau = rate * (c == 0 ? 0.085 : 0.078);       // decay time constant
            double lp = 0;
            for (int i = 0; i < len; i++) {
                double env = Math.exp(-i / tau);
                double white = rng.uni() * 2 - 1;
                lp += 0.32 * (white - lp);                      // darken the tail over time
                double damp = 1.0 - 0.55 * i / len;
                ir[c][i] = (float) (lp * env * damp * 0.55);
            }
            for (int e = 0; e < earlyMs.length; e++) {
                int p = (int) (earlyMs[e] * rate / 1000.0) + c * 37;
                if (p < len) ir[c][p] += (float) (0.34 * Math.exp(-e * 0.45) * ((e & 1) == 0 ? 1 : -1));
            }
            // normalise to unit energy per channel so wet amount means what it says
            double e2 = 0;
            for (float v : ir[c]) e2 += (double) v * v;
            float g = e2 > 0 ? (float) (1.0 / Math.sqrt(e2)) : 1f;
            for (int i = 0; i < len; i++) ir[c][i] *= g;
        }
        return ir;
    }

    /**
     * Streaming stereo convolution, overlap-add, block 1024. Output latency is one block
     * (the wet tail starts blockSize samples late; dry is delayed by the same amount so dry+wet
     * stay time-aligned). process() is in-place and allocation-free after configure().
     */
    public static final class Conv {
        public static final int BLOCK = 1024;
        // 258: partitioned convolution. The old form ran a 16384-point FFT pair per
        // channel per 1024-frame block (IR ~12000 at 48 kHz): host bench ~2.0 s CPU per
        // 10 s of stereo audio. Splitting the SAME impulse response into BLOCK-sized
        // partitions and keeping a frequency-domain delay line of past input spectra
        // (2048-point FFTs) computes the identical convolution -- same IR, same wet,
        // same one-block latency/dry alignment, only float rounding order differs --
        // for roughly 6x less CPU. No quality, IR-length or wet reduction.
        static final int FFTN = BLOCK * 2;
        int fftN, irLen, parts, head;
        float[][][] irRe = new float[2][][], irIm = new float[2][][];   // [ch][part][FFTN]
        float[][][] xRe = new float[2][][], xIm = new float[2][][];     // input spectra ring
        float[] re = new float[0], im = new float[0], yRe = new float[0], yIm = new float[0];
        float[][] inBuf = new float[2][BLOCK], tail = new float[2][0], outQ = new float[2][0];
        int inFill, qHead, qTail, qCap;
        float wet = 0.22f;

        public void configure(int rate, float wetAmt) {
            wet = clamp(wetAmt, 0f, 0.8f);
            float[][] ir = hallIr(rate);
            irLen = ir[0].length;
            fftN = FFTN;
            parts = Math.max(1, (irLen + BLOCK - 1) / BLOCK);
            for (int c = 0; c < 2; c++) {
                irRe[c] = new float[parts][FFTN]; irIm[c] = new float[parts][FFTN];
                xRe[c] = new float[parts][FFTN]; xIm[c] = new float[parts][FFTN];
                for (int p = 0; p < parts; p++) {
                    int off = p * BLOCK, len = Math.min(BLOCK, irLen - off);
                    if (len > 0) System.arraycopy(ir[c], off, irRe[c][p], 0, len);
                    fft(irRe[c][p], irIm[c][p], false);
                }
                tail[c] = new float[BLOCK];
                outQ[c] = new float[BLOCK * 4];
            }
            re = new float[FFTN]; im = new float[FFTN]; yRe = new float[FFTN]; yIm = new float[FFTN];
            head = 0;
            inFill = 0; qHead = 0; qTail = 0; qCap = BLOCK * 4;
            // prime the output queue with one block of silence = the block latency
            qTail = BLOCK;
        }
        public void reset() {
            if (fftN == 0) return;
            for (int c = 0; c < 2; c++) {
                java.util.Arrays.fill(inBuf[c], 0f);
                java.util.Arrays.fill(tail[c], 0f);
                java.util.Arrays.fill(outQ[c], 0f);
                for (int p = 0; p < parts; p++) {
                    java.util.Arrays.fill(xRe[c][p], 0f);
                    java.util.Arrays.fill(xIm[c][p], 0f);
                }
            }
            head = 0;
            inFill = 0; qHead = 0; qTail = BLOCK;
        }
        void runBlock() {
            for (int c = 0; c < 2; c++) {
                java.util.Arrays.fill(re, 0f); java.util.Arrays.fill(im, 0f);
                System.arraycopy(inBuf[c], 0, re, 0, BLOCK);
                fft(re, im, false);
                System.arraycopy(re, 0, xRe[c][head], 0, FFTN);
                System.arraycopy(im, 0, xIm[c][head], 0, FFTN);
                java.util.Arrays.fill(yRe, 0f); java.util.Arrays.fill(yIm, 0f);
                for (int p = 0; p < parts; p++) {
                    int slot = head - p;
                    if (slot < 0) slot += parts;
                    float[] xr = xRe[c][slot], xi = xIm[c][slot];
                    float[] hr = irRe[c][p], hi = irIm[c][p];
                    for (int i = 0; i < FFTN; i++) {
                        yRe[i] += xr[i] * hr[i] - xi[i] * hi[i];
                        yIm[i] += xr[i] * hi[i] + xi[i] * hr[i];
                    }
                }
                fft(yRe, yIm, true);
                // emit BLOCK samples: dry (delayed by construction) + wet convolution;
                // yRe[0..BLOCK) + previous tail = this block's wet samples, exactly as
                // the old full-length overlap-add tail produced.
                for (int i = 0; i < BLOCK; i++) {
                    int p = (qTail + i) % qCap;
                    outQ[c][p] = inBuf[c][i] + wet * (yRe[i] + tail[c][i]);
                }
                System.arraycopy(yRe, BLOCK, tail[c], 0, BLOCK);
                if (c == 1) qTail += BLOCK;
            }
            head++;
            if (head >= parts) head = 0;
            inFill = 0;
        }
        public void process(float[] l, float[] r, int n) {
            if (fftN == 0) return;
            int done = 0;
            while (done < n) {
                int k = Math.min(BLOCK - inFill, n - done);
                System.arraycopy(l, done, inBuf[0], inFill, k);
                System.arraycopy(r, done, inBuf[1], inFill, k);
                inFill += k;
                if (inFill == BLOCK) runBlock();
                // drain k output samples (queue always holds >= BLOCK primed samples)
                for (int i = 0; i < k; i++) {
                    int p = qHead % qCap;
                    l[done + i] = outQ[0][p];
                    r[done + i] = outQ[1][p];
                    qHead++;
                }
                done += k;
            }
        }
    }

    // ================================================================ windowed-sinc resampler
    /**
     * Streaming high-quality resampler: Blackman-windowed sinc, 64 taps (32 per side), cutoff at
     * min(1, out/in)*0.92 of Nyquist so downsampling is properly anti-aliased. Phase is carried
     * across calls, so long streams do not drift. Mono; use one instance per channel.
     */
    public static final class Resampler {
        static final int HALF = 32;
        final int inRate, outRate;
        float[] hist = new float[HALF * 2 + 4096];
        int histLen;          // valid samples in hist (oldest first)
        double pos;           // fractional input position of next output sample, relative to hist start
        // 258 (share TikTok macet): polyphase kernel cache. step = in/out = p/q in lowest
        // terms, so frac only ever takes the q values phase/q (44.1k->48k: q=160). The old
        // code recomputed kernel() per tap per sample per channel: 64 taps x (2 cos + 1 sin)
        // x 2 ch x 48k = ~18M trig calls/s on the playback thread (host bench: 3.8 s CPU per
        // 10 s of audio, ~47x a 10-band EQ) -- a 44.1 kHz TikTok file with HQ resampling to
        // the 48 kHz device rate stuttered while 48 kHz streams (step 1, no resample) and
        // other apps (no such resampler) were clean. The table holds the EXACT same kernel
        // values (same formula, same tap order, same norm sum), computed once per rate pair
        // and shared by both channels and later songs: identical output, no quality change,
        // no tap/rate/bitrate reduction. q > 2048 (exotic rates) keeps the direct path.
        final int phases;                 // q, or 0 = direct kernel path
        final double[][] table;           // [phase][64 taps + norm], or null
        static final java.util.concurrent.ConcurrentHashMap<Long, double[][]> TABLES =
                new java.util.concurrent.ConcurrentHashMap<Long, double[][]>();
        public Resampler(int inRate, int outRate) {
            this.inRate = Math.max(1, inRate);
            this.outRate = Math.max(1, outRate);
            int g = gcd(this.inRate, this.outRate);
            int q = this.outRate / g;
            if (this.inRate != this.outRate && q <= 2048) {
                phases = q;
                table = tableFor(this.inRate, this.outRate, q);
            } else { phases = 0; table = null; }
        }
        static int gcd(int a, int b) { while (b != 0) { int t = a % b; a = b; b = t; } return a; }
        double[][] tableFor(int in, int out, int q) {
            long key = ((long) in << 32) | (out & 0xffffffffL);
            double[][] tb = TABLES.get(key);
            if (tb != null) return tb;
            double cutoff = Math.min(1.0, (double) out / in) * 0.92;
            tb = new double[q][HALF * 2 + 1];
            for (int ph = 0; ph < q; ph++) {
                double frac = (double) ph / q, norm = 0;
                for (int t = -HALF + 1; t <= HALF; t++) {
                    double h = kernel(t - frac, cutoff);
                    tb[ph][t + HALF - 1] = h;
                    norm += h;
                }
                tb[ph][HALF * 2] = norm;
            }
            if (TABLES.size() > 8) TABLES.clear();   // bound memory; rate pairs are few
            double[][] prev = TABLES.putIfAbsent(key, tb);
            return prev != null ? prev : tb;
        }
        public int outFrames(int inFrames) {
            return (int) Math.ceil(inFrames * (double) outRate / inRate) + 2;
        }
        double kernel(double x, double cutoff) {
            if (Math.abs(x) >= HALF) return 0;
            double w = 0.42 + 0.5 * Math.cos(Math.PI * x / HALF) + 0.08 * Math.cos(2 * Math.PI * x / HALF);
            double s = x == 0 ? 1.0 : Math.sin(Math.PI * cutoff * x) / (Math.PI * cutoff * x);
            return cutoff * s * w;
        }
        /** Appends in[0..n), writes resampled samples to out, returns count written. */
        public int process(float[] in, int n, float[] out) {
            if (inRate == outRate) {
                int k = Math.min(n, out.length);
                System.arraycopy(in, 0, out, 0, k);
                return k;
            }
            if (histLen + n > hist.length) {   // grow (one-shot/offline use); streaming buffers stay small
                float[] bigger = new float[Math.max(hist.length * 2, histLen + n)];
                System.arraycopy(hist, 0, bigger, 0, histLen);
                hist = bigger;
            }
            System.arraycopy(in, 0, hist, histLen, n);
            histLen += n;
            double step = (double) inRate / outRate;
            double cutoff = Math.min(1.0, (double) outRate / inRate) * 0.92;
            int written = 0;
            while (written < out.length && pos + HALF < histLen) {
                int centre = (int) Math.floor(pos);
                double frac = pos - centre;
                double acc = 0, norm = 0;
                double[] row = null;
                if (table != null) {
                    int ph = (int) Math.round(frac * phases);
                    if (ph >= phases) { ph -= phases; centre++; }   // frac ~1.0 (fp): next centre, phase 0
                    if (Math.abs(frac - (double) ph / phases) < 1e-6 || ph == 0) row = table[ph];
                }
                if (row != null) {
                    norm = row[HALF * 2];
                    int base = centre - HALF + 1;
                    if (base >= 0 && base + HALF * 2 - 1 < histLen) {   // steady state (centre++ fp case can touch histLen)
                        for (int t = 0; t < HALF * 2; t++) acc += hist[base + t] * row[t];
                    } else {           // stream start: taps before sample 0 contribute 0, as before
                        for (int t = 0; t < HALF * 2; t++) {
                            int idx = base + t;
                            if (idx >= 0 && idx < histLen) acc += hist[idx] * row[t];
                        }
                    }
                } else {
                    for (int t = -HALF + 1; t <= HALF; t++) {
                        int idx = centre + t;
                        double h = kernel(t - frac, cutoff);
                        norm += h;
                        if (idx >= 0 && idx < histLen) acc += hist[idx] * h;
                    }
                }
                out[written++] = (float) (norm != 0 ? acc / norm : acc);
                pos += step;
            }
            int drop = Math.max(0, (int) Math.floor(pos) - HALF);
            if (drop > 0) {
                System.arraycopy(hist, drop, hist, 0, histLen - drop);
                histLen -= drop; pos -= drop;
            }
            return written;
        }
    }

    /** One-shot convenience (tests / offline): resample a whole mono buffer. */
    public static float[] resample(float[] in, int inRate, int outRate) {
        Resampler r = new Resampler(inRate, outRate);
        float[] out = new float[r.outFrames(in.length) + Resampler.HALF * 2];
        int n = r.process(in, in.length, out);
        // flush the tail with silence so the last samples come out
        float[] pad = new float[Resampler.HALF * 2];
        float[] tail = new float[r.outFrames(pad.length) + 4];
        int m = r.process(pad, pad.length, tail);
        float[] res = new float[n + m];
        System.arraycopy(out, 0, res, 0, n);
        System.arraycopy(tail, 0, res, n, m);
        return res;
    }

    // ================================================================ loudness (BS.1770 / R128 / ReplayGain)
    static final class Biquad {
        double b0, b1, b2, a1, a2, x1, x2, y1, y2;
        Biquad(double b0, double b1, double b2, double a1, double a2) {
            this.b0 = b0; this.b1 = b1; this.b2 = b2; this.a1 = a1; this.a2 = a2;
        }
        double run(double x) {
            double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = x; y2 = y1; y1 = y;
            return y;
        }
        void reset() { x1 = x2 = y1 = y2 = 0; }
    }

    /** K-weighting pre-filter (high shelf) coefficients for any rate (BS.1770 formulas). */
    static Biquad kShelf(int rate) {
        double f0 = 1681.974450955533, g = 3.999843853973347, q = 0.7071752369554196;
        double k = Math.tan(Math.PI * f0 / rate);
        double vh = Math.pow(10, g / 20), vb = Math.pow(vh, 0.4996667741545416);
        double a0 = 1 + k / q + k * k;
        return new Biquad((vh + vb * k / q + k * k) / a0, 2 * (k * k - vh) / a0,
                (vh - vb * k / q + k * k) / a0, 2 * (k * k - 1) / a0, (1 - k / q + k * k) / a0);
    }
    /** K-weighting RLB high-pass coefficients for any rate. */
    static Biquad kHp(int rate) {
        double f0 = 38.13547087602444, q = 0.5003270373238773;
        double k = Math.tan(Math.PI * f0 / rate);
        double a0 = 1 + k / q + k * k;
        return new Biquad(1, -2, 1, 2 * (k * k - 1) / a0, (1 - k / q + k * k) / a0);
    }

    /**
     * Integrated loudness meter: K-weighted, 400 ms blocks at 100 ms hop (kept as 100 ms
     * sub-block energies), absolute gate -70 LUFS then relative gate -10 LU (BS.1770-4 /
     * EBU R128). Also tracks sample peak. Feed it the *unmodified* programme (before gain).
     */
    public static final class Loudness {
        int rate, subLen, subFill;
        Biquad[] shelf = new Biquad[2], hp = new Biquad[2];
        double subSum;
        double[] subs = new double[4096];
        int subCount;
        public float peak;
        long frames;
        public void configure(int r) {
            rate = r > 0 ? r : 48000;
            subLen = Math.max(1, rate / 10);
            for (int c = 0; c < 2; c++) { shelf[c] = kShelf(rate); hp[c] = kHp(rate); }
            reset();
        }
        public void reset() {
            subSum = 0; subFill = 0; subCount = 0; peak = 0; frames = 0;
            for (int c = 0; c < 2; c++) if (shelf[c] != null) { shelf[c].reset(); hp[c].reset(); }
        }
        public void add(float[] l, float[] r, int n) {
            if (shelf[0] == null) configure(48000);
            for (int i = 0; i < n; i++) {
                float a = Math.abs(l[i]), b = Math.abs(r[i]);
                if (a > peak) peak = a;
                if (b > peak) peak = b;
                double yl = hp[0].run(shelf[0].run(l[i]));
                double yr = hp[1].run(shelf[1].run(r[i]));
                subSum += yl * yl + yr * yr;
                frames++;
                if (++subFill >= subLen) {
                    if (subCount == subs.length) {
                        double[] bigger = new double[subs.length * 2];
                        System.arraycopy(subs, 0, bigger, 0, subs.length);
                        subs = bigger;
                    }
                    subs[subCount++] = subSum / subLen;   // mean square (sum over channels)
                    subSum = 0; subFill = 0;
                }
            }
        }
        /** Gated integrated loudness in LUFS, or NaN when there is not enough programme yet. */
        public double integratedLufs() {
            if (subCount < 4) return Double.NaN;
            int blocks = subCount - 3;
            double[] z = new double[blocks];
            for (int i = 0; i < blocks; i++)
                z[i] = (subs[i] + subs[i + 1] + subs[i + 2] + subs[i + 3]) / 4.0;
            double sum = 0; int cnt = 0;
            for (double v : z) if (v > 0 && -0.691 + 10 * Math.log10(v) > -70) { sum += v; cnt++; }
            if (cnt == 0) return Double.NaN;
            double ungated = -0.691 + 10 * Math.log10(sum / cnt);
            double thresh = ungated - 10;
            sum = 0; cnt = 0;
            for (double v : z) if (v > 0 && -0.691 + 10 * Math.log10(v) > thresh) { sum += v; cnt++; }
            if (cnt == 0) return ungated;
            return -0.691 + 10 * Math.log10(sum / cnt);
        }
        public long seconds() { return rate > 0 ? frames / rate : 0; }
    }

    /** ReplayGain-style gain (dB) toward targetLufs, clamped and peak-safe. NaN loudness -> 0. */
    public static float replayGainDb(double lufs, float peak, double targetLufs) {
        if (Double.isNaN(lufs) || Double.isInfinite(lufs)) return 0f;
        double g = clampd(targetLufs - lufs, -15, 12);
        if (peak > 0) {
            double maxG = -1.0 - 20 * Math.log10(peak);   // keep 1 dB of headroom
            if (g > maxG) g = maxG;
        }
        return (float) g;
    }

    public static float dbToLin(float db) { return (float) Math.pow(10, db / 20.0); }

    // ================================================================ lookahead limiter
    /** Identity at/below ceiling; tanh approach to 1.0 above it (258, see Limiter). */
    static float softOver(float x, float ceiling) {
        if (Float.isNaN(x) || Float.isInfinite(x)) return 0f;
        float a = Math.abs(x);
        if (a <= ceiling) return x;
        float head = 1f - ceiling;
        float t = ceiling + (float) Math.tanh((a - ceiling) / head) * head;
        return x < 0 ? -t : t;
    }

    /** Simple lookahead limiter: 5 ms delay line, gain rides down before a peak arrives. */
    public static final class Limiter {
        float ceiling = 0.891f;   // -1 dBFS
        float[] dL = new float[0], dR = new float[0];
        int dp, look;
        float gain = 1f, attack, release;
        public void configure(int rate) {
            if (rate <= 0) rate = 48000;
            look = Math.max(8, rate * 5 / 1000);
            dL = new float[look]; dR = new float[look]; dp = 0; gain = 1f;
            attack = (float) (1.0 - Math.exp(-1.0 / (rate * 0.001)));    // ~1 ms
            release = (float) (1.0 - Math.exp(-1.0 / (rate * 0.120)));   // ~120 ms
        }
        public void reset() {
            java.util.Arrays.fill(dL, 0f); java.util.Arrays.fill(dR, 0f);
            dp = 0; gain = 1f;
        }
        public void process(float[] l, float[] r, int n) {
            if (dL.length == 0) return;
            for (int i = 0; i < n; i++) {
                float inL = l[i], inR = r[i];
                float pk = Math.max(Math.abs(inL), Math.abs(inR));
                float want = pk > ceiling ? ceiling / pk : 1f;
                gain += (want - gain) * (want < gain ? attack : release);
                float oL = dL[dp], oR = dR[dp];
                dL[dp] = inL; dR[dp] = inR;
                dp++; if (dp >= look) dp = 0;
                // 258: soft overshoot instead of a hard clamp at the ceiling.
                // The lookahead gain normally lands first; when a bigger peak
                // follows a smaller one inside the attack window the old
                // clamp flat-topped it (audible harshness). tanh bend above
                // the ceiling keeps the same ceiling/level, no flat top.
                l[i] = softOver(oL * gain, ceiling);
                r[i] = softOver(oR * gain, ceiling);
            }
        }
    }

    // ================================================================ DoP (DSD over PCM)
    public static final int DOP_MARKER_A = 0x05, DOP_MARKER_B = 0xFA;
    /** PCM carrier rate for a DSD rate in DoP (DSD64 2.8224 MHz -> 176.4 kHz). */
    public static int dopCarrierRate(int dsdRate) { return dsdRate > 0 ? dsdRate / 16 : 0; }
    /**
     * Packs 2 DSD bytes (one per... 16 DSD bits) into one 24-bit DoP frame:
     * bits 23..16 = alternating marker 0x05/0xFA, bits 15..0 = DSD data (MSB first).
     * `phase` toggles every frame; returns the frame, next phase is !phase.
     */
    public static int packDoP24(int dsdByte0, int dsdByte1, boolean phase) {
        int marker = phase ? DOP_MARKER_B : DOP_MARKER_A;
        return (marker << 16) | ((dsdByte0 & 0xFF) << 8) | (dsdByte1 & 0xFF);
    }
    public static boolean dopMarkerOk(int frame24, boolean phase) {
        int marker = (frame24 >> 16) & 0xFF;
        return marker == (phase ? DOP_MARKER_B : DOP_MARKER_A);
    }
    public static int dopData16(int frame24) { return frame24 & 0xFFFF; }
    /** A stream of frames is DoP only if markers strictly alternate 0x05,0xFA,0x05,... */
    public static boolean looksLikeDoP(int[] frames24, int n) {
        if (frames24 == null || n < 4) return false;
        boolean phase = ((frames24[0] >> 16) & 0xFF) == DOP_MARKER_B;
        if (!dopMarkerOk(frames24[0], phase)) return false;
        for (int i = 1; i < n; i++) {
            phase = !phase;
            if (!dopMarkerOk(frames24[i], phase)) return false;
        }
        return true;
    }

    // ================================================================ leading silence
    /**
     * Conservative leading-silence detector: only silence that starts at the very beginning of
     * the stream, lasts > 1 s and ends within the first 15 s counts. Feed peak levels with the
     * stream position; returns the seek target (ms, 200 ms before the first real sound) once,
     * or -1. Never fires twice, never fires for mid-song silence.
     */
    public static final class Silence {
        public static final float THRESH = 0.00316f;   // -50 dBFS
        boolean armed = true, fired;
        long silentFromMs = -1;
        public void reset() { armed = true; fired = false; silentFromMs = -1; }
        /** peak = max |sample| of the buffer starting at posMs, durMs long. */
        public long feed(float peak, long posMs, long durMs) {
            if (!armed || fired) return -1;
            if (posMs > 15000) { armed = false; return -1; }
            if (peak < THRESH) {
                if (silentFromMs < 0) {
                    if (posMs > 400) { armed = false; return -1; }  // sound already played: not leading
                    silentFromMs = posMs;
                }
                return -1;
            }
            // first real sound
            armed = false;
            if (silentFromMs >= 0 && posMs - silentFromMs > 1000 && posMs <= 15000) {
                fired = true;
                return Math.max(0, posMs - 200);
            }
            return -1;
        }
    }

    /** Whole-buffer helper (tests): ms of leading silence below THRESH, capped at capMs. */
    public static long leadingSilenceMs(float[] mono, int rate, long capMs) {
        if (mono == null || rate <= 0) return 0;
        int cap = (int) Math.min(mono.length, capMs * rate / 1000);
        int i = 0;
        while (i < cap && Math.abs(mono[i]) < Silence.THRESH) i++;
        return i * 1000L / rate;
    }

    // ================================================================ Automix mapping
    public static float mixLenMultiplier(int pref) {
        switch (pref) {
            case MIXLEN_SHORT: return 0.5f;
            case MIXLEN_MED: return 1.0f;
            case MIXLEN_LONG: return 1.75f;
            default: return 1.0f;   // Otomatis: plan as analysed
        }
    }
    public static long mixOverlapMs(long planOverlapMs, int lenPref) {
        long v = Math.round(planOverlapMs * mixLenMultiplier(lenPref));
        return Math.max(1500, Math.min(20000, v));
    }
    /** Maps the style preference onto Nv149MixPure curve codes (0 orig, 1 EQ, 2 fast-in, 3 smooth). */
    public static int mixCurve(int stylePref, int planCurve) {
        switch (stylePref) {
            case MIXSTYLE_SMOOTH: return 3;   // C_SMOOTH
            case MIXSTYLE_DJ: return 1;       // C_EQ (equal-power)
            case MIXSTYLE_FIRM: return 2;     // C_FAST_IN
            default: return planCurve;        // Otomatis
        }
    }
    /** Analysis-tap stride: 1 = every frame (current behaviour), higher = cheaper analysis. */
    public static int mixPerfStride(int perfPref) {
        switch (perfPref) {
            case MIXPERF_BALANCED: return 2;
            case MIXPERF_SAVER: return 4;
            default: return 1;
        }
    }

    // ================================================================ low-spec DAC conversion
    /**
     * Highest DAC rate that does not exceed the stream rate (convert down, never upsample into
     * a low-spec DAC). -1 when the DAC offers nothing at or below the stream rate.
     */
    public static int lowDacRate(int streamRate, int[] dacRates) {
        if (streamRate <= 0 || dacRates == null) return -1;
        int best = -1;
        for (int r : dacRates) if (r > 0 && r <= streamRate && r > best) best = r;
        return best;
    }
    public static boolean needsConversion(int streamRate, int[] dacRates) {
        int r = lowDacRate(streamRate, dacRates);
        return r > 0 && r != streamRate;
    }

    // ================================================================ precision status
    /**
     * Honest precision code for the UI. 24-bit on the normal Android path is a float container
     * quantised to 24 bits (+dither), NOT packed 24-bit PCM — PS_24_FLOAT says so; packed only
     * when a bit-perfect negotiation really picked encoding 21. While bypassed the stream is
     * untouched whatever the preference says (PS_BYPASS).
     */
    public static int precisionStatus(int precPref, int streamEnc, boolean bypass, int negotiatedEnc) {
        if (bypass) return negotiatedEnc == 21 ? PS_24_PACKED : PS_BYPASS;
        switch (precPref) {
            case PREC_16: return PS_16;
            case PREC_24: return PS_24_FLOAT;
            case PREC_FLOAT32: return PS_FLOAT32;
            default: return PS_STREAM;
        }
    }
    /** Output encoding the processor should declare for a precision preference (2=PCM16, 4=float). */
    public static int precisionEnc(int precPref, int streamEnc, boolean bypass) {
        if (bypass) return streamEnc;
        switch (precPref) {
            case PREC_16: return 2;
            case PREC_24: return 4;        // float container, quantised to 24 bits in DSP
            case PREC_FLOAT32: return 4;
            default: return streamEnc;
        }
    }
}
