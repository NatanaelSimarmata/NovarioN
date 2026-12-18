package com.novarion.app.nv;


public final class Nv242AudioPure {
    private Nv242AudioPure() {}


    public static final int PREC_STREAM = 0, PREC_16 = 1, PREC_24 = 2, PREC_FLOAT32 = 3;
    public static final int MIXLEN_AUTO = 0, MIXLEN_SHORT = 1, MIXLEN_MED = 2, MIXLEN_LONG = 3;
    public static final int MIXSTYLE_AUTO = 0, MIXSTYLE_SMOOTH = 1, MIXSTYLE_DJ = 2, MIXSTYLE_FIRM = 3;
    public static final int MIXPERF_MAX = 0, MIXPERF_BALANCED = 1, MIXPERF_SAVER = 2;
    public static final int RESAMPLE_OFF = 0, RESAMPLE_HQ = 1;

    public static final int PS_STREAM = 0, PS_16 = 1, PS_24_FLOAT = 2, PS_FLOAT32 = 3,
            PS_BYPASS = 4, PS_24_PACKED = 5;

    static float clamp(float x, float lo, float hi) { return x < lo ? lo : x > hi ? hi : x; }
    static double clampd(double x, double lo, double hi) { return x < lo ? lo : x > hi ? hi : x; }


    public static final class Dither {
        int s;
        public Dither(int seed) { s = seed != 0 ? seed : 0x2545F491; }
        float uni() {
            int x = s; x ^= x << 13; x ^= x >>> 17; x ^= x << 5; s = x;
            return (x >>> 8) * (1f / 16777216f);
        }
        public float next() { return uni() - uni(); }
    }


    public static float quantize(float x, int bits, Dither d, boolean ditherOn) {
        if (bits < 8 || bits > 32) return x;
        double scale = (double) (1L << (bits - 1));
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


    public static boolean onGrid(float[] a, int n, int bits) {
        double scale = (double) (1L << (bits - 1));
        for (int i = 0; i < n; i++) {
            double v = a[i] * scale;
            if (Math.abs(v - Math.round(v)) > 1e-3) return false;
        }
        return true;
    }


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


    public static float[][] hallIr(int rate) {
        if (rate <= 0) rate = 48000;
        int len = Math.min(16384, Math.max(1024, rate / 4));
        float[][] ir = new float[2][len];
        double[] earlyMs = {11, 17, 23, 31, 43};
        for (int c = 0; c < 2; c++) {
            Dither rng = new Dither(0x24200 + c * 7919);
            double tau = rate * (c == 0 ? 0.085 : 0.078);
            double lp = 0;
            for (int i = 0; i < len; i++) {
                double env = Math.exp(-i / tau);
                double white = rng.uni() * 2 - 1;
                lp += 0.32 * (white - lp);
                double damp = 1.0 - 0.55 * i / len;
                ir[c][i] = (float) (lp * env * damp * 0.55);
            }
            for (int e = 0; e < earlyMs.length; e++) {
                int p = (int) (earlyMs[e] * rate / 1000.0) + c * 37;
                if (p < len) ir[c][p] += (float) (0.34 * Math.exp(-e * 0.45) * ((e & 1) == 0 ? 1 : -1));
            }

            double e2 = 0;
            for (float v : ir[c]) e2 += (double) v * v;
            float g = e2 > 0 ? (float) (1.0 / Math.sqrt(e2)) : 1f;
            for (int i = 0; i < len; i++) ir[c][i] *= g;
        }
        return ir;
    }


    public static final class Conv {
        public static final int BLOCK = 1024;


        static final int FFTN = BLOCK * 2;
        int fftN, irLen, parts, head;
        float[][][] irRe = new float[2][][], irIm = new float[2][][];
        float[][][] xRe = new float[2][][], xIm = new float[2][][];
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


    public static final class Resampler {
        static final int HALF = 32;
        final int inRate, outRate;
        float[] hist = new float[HALF * 2 + 4096];
        int histLen;
        double pos;


        final int phases;
        final double[][] table;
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
            if (TABLES.size() > 8) TABLES.clear();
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

        public int process(float[] in, int n, float[] out) {
            if (inRate == outRate) {
                int k = Math.min(n, out.length);
                System.arraycopy(in, 0, out, 0, k);
                return k;
            }
            if (histLen + n > hist.length) {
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
                    if (ph >= phases) { ph -= phases; centre++; }
                    if (Math.abs(frac - (double) ph / phases) < 1e-6 || ph == 0) row = table[ph];
                }
                if (row != null) {
                    norm = row[HALF * 2];
                    int base = centre - HALF + 1;
                    if (base >= 0 && base + HALF * 2 - 1 < histLen) {
                        for (int t = 0; t < HALF * 2; t++) acc += hist[base + t] * row[t];
                    } else {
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


    public static float[] resample(float[] in, int inRate, int outRate) {
        Resampler r = new Resampler(inRate, outRate);
        float[] out = new float[r.outFrames(in.length) + Resampler.HALF * 2];
        int n = r.process(in, in.length, out);

        float[] pad = new float[Resampler.HALF * 2];
        float[] tail = new float[r.outFrames(pad.length) + 4];
        int m = r.process(pad, pad.length, tail);
        float[] res = new float[n + m];
        System.arraycopy(out, 0, res, 0, n);
        System.arraycopy(tail, 0, res, n, m);
        return res;
    }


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


    static Biquad kShelf(int rate) {
        double f0 = 1681.974450955533, g = 3.999843853973347, q = 0.7071752369554196;
        double k = Math.tan(Math.PI * f0 / rate);
        double vh = Math.pow(10, g / 20), vb = Math.pow(vh, 0.4996667741545416);
        double a0 = 1 + k / q + k * k;
        return new Biquad((vh + vb * k / q + k * k) / a0, 2 * (k * k - vh) / a0,
                (vh - vb * k / q + k * k) / a0, 2 * (k * k - 1) / a0, (1 - k / q + k * k) / a0);
    }

    static Biquad kHp(int rate) {
        double f0 = 38.13547087602444, q = 0.5003270373238773;
        double k = Math.tan(Math.PI * f0 / rate);
        double a0 = 1 + k / q + k * k;
        return new Biquad(1, -2, 1, 2 * (k * k - 1) / a0, (1 - k / q + k * k) / a0);
    }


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
                    subs[subCount++] = subSum / subLen;
                    subSum = 0; subFill = 0;
                }
            }
        }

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


    public static float replayGainDb(double lufs, float peak, double targetLufs) {
        if (Double.isNaN(lufs) || Double.isInfinite(lufs)) return 0f;
        double g = clampd(targetLufs - lufs, -15, 12);
        if (peak > 0) {
            double maxG = -1.0 - 20 * Math.log10(peak);
            if (g > maxG) g = maxG;
        }
        return (float) g;
    }

    public static float dbToLin(float db) { return (float) Math.pow(10, db / 20.0); }


    static float softOver(float x, float ceiling) {
        if (Float.isNaN(x) || Float.isInfinite(x)) return 0f;
        float a = Math.abs(x);
        if (a <= ceiling) return x;
        float head = 1f - ceiling;
        float t = ceiling + (float) Math.tanh((a - ceiling) / head) * head;
        return x < 0 ? -t : t;
    }


    public static final class Limiter {
        float ceiling = 0.891f;
        float[] dL = new float[0], dR = new float[0];
        int dp, look;
        float gain = 1f, attack, release;
        public void configure(int rate) {
            if (rate <= 0) rate = 48000;
            look = Math.max(8, rate * 5 / 1000);
            dL = new float[look]; dR = new float[look]; dp = 0; gain = 1f;
            attack = (float) (1.0 - Math.exp(-1.0 / (rate * 0.001)));
            release = (float) (1.0 - Math.exp(-1.0 / (rate * 0.120)));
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


                l[i] = softOver(oL * gain, ceiling);
                r[i] = softOver(oR * gain, ceiling);
            }
        }
    }


    public static final int DOP_MARKER_A = 0x05, DOP_MARKER_B = 0xFA;

    public static int dopCarrierRate(int dsdRate) { return dsdRate > 0 ? dsdRate / 16 : 0; }


    public static int packDoP24(int dsdByte0, int dsdByte1, boolean phase) {
        int marker = phase ? DOP_MARKER_B : DOP_MARKER_A;
        return (marker << 16) | ((dsdByte0 & 0xFF) << 8) | (dsdByte1 & 0xFF);
    }
    public static boolean dopMarkerOk(int frame24, boolean phase) {
        int marker = (frame24 >> 16) & 0xFF;
        return marker == (phase ? DOP_MARKER_B : DOP_MARKER_A);
    }
    public static int dopData16(int frame24) { return frame24 & 0xFFFF; }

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


    public static final class Silence {
        public static final float THRESH = 0.00316f;
        boolean armed = true, fired;
        long silentFromMs = -1;
        public void reset() { armed = true; fired = false; silentFromMs = -1; }

        public long feed(float peak, long posMs, long durMs) {
            if (!armed || fired) return -1;
            if (posMs > 15000) { armed = false; return -1; }
            if (peak < THRESH) {
                if (silentFromMs < 0) {
                    if (posMs > 400) { armed = false; return -1; }
                    silentFromMs = posMs;
                }
                return -1;
            }

            armed = false;
            if (silentFromMs >= 0 && posMs - silentFromMs > 1000 && posMs <= 15000) {
                fired = true;
                return Math.max(0, posMs - 200);
            }
            return -1;
        }
    }


    public static long leadingSilenceMs(float[] mono, int rate, long capMs) {
        if (mono == null || rate <= 0) return 0;
        int cap = (int) Math.min(mono.length, capMs * rate / 1000);
        int i = 0;
        while (i < cap && Math.abs(mono[i]) < Silence.THRESH) i++;
        return i * 1000L / rate;
    }


    public static float mixLenMultiplier(int pref) {
        switch (pref) {
            case MIXLEN_SHORT: return 0.5f;
            case MIXLEN_MED: return 1.0f;
            case MIXLEN_LONG: return 1.75f;
            default: return 1.0f;
        }
    }
    public static long mixOverlapMs(long planOverlapMs, int lenPref) {
        long v = Math.round(planOverlapMs * mixLenMultiplier(lenPref));
        return Math.max(1500, Math.min(20000, v));
    }

    public static int mixCurve(int stylePref, int planCurve) {
        switch (stylePref) {
            case MIXSTYLE_SMOOTH: return 3;
            case MIXSTYLE_DJ: return 1;
            case MIXSTYLE_FIRM: return 2;
            default: return planCurve;
        }
    }

    public static int mixPerfStride(int perfPref) {
        switch (perfPref) {
            case MIXPERF_BALANCED: return 2;
            case MIXPERF_SAVER: return 4;
            default: return 1;
        }
    }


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


    public static int precisionStatus(int precPref, int streamEnc, boolean bypass, int negotiatedEnc) {
        if (bypass) return negotiatedEnc == 21 ? PS_24_PACKED : PS_BYPASS;
        switch (precPref) {
            case PREC_16: return PS_16;
            case PREC_24: return PS_24_FLOAT;
            case PREC_FLOAT32: return PS_FLOAT32;
            default: return PS_STREAM;
        }
    }

    public static int precisionEnc(int precPref, int streamEnc, boolean bypass) {
        if (bypass) return streamEnc;
        switch (precPref) {
            case PREC_16: return 2;
            case PREC_24: return 4;
            case PREC_FLOAT32: return 4;
            default: return streamEnc;
        }
    }
}
