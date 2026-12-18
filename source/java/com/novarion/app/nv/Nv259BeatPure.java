package com.novarion.app.nv;


final class Nv259BeatPure {
    private Nv259BeatPure() {}

    static final int RATE = 22050, NFFT = 1024, HOP = 441, NMEL = 128, FPS = 50;
    static final int CHUNK = 1500, OVERLAP = 12, EDGE = 6;


    static final String HF = "https://huggingface.co/nilsbc/beat-this-onnx/resolve/main/";
    static final String[] MODEL_NAME = {"", "Beat This! small0", "Beat This! final0"};
    static final String[] MODEL_FILE = {"", "beat_this_small0.onnx", "beat_this_final0.onnx"};
    static final long[] MODEL_SIZE = {0L, 10555642L, 83162700L};
    static final String[] MODEL_SHA = {"",
            "53fda6e96afae7f44d898fa5f020272eda967a92839306bf7a3d0898fb8a0d9a",
            "a7e2c68b27f9db6a73416017f784ea8551a01373f4955a98db018827760c4a14"};
    static String modelUrl(int level) { return HF + MODEL_FILE[level]; }

    static final String LICENSE_FILE = "LICENSE-beat-this.txt";
    static final long LICENSE_SIZE = 1113L;
    static final String LICENSE_SHA = "909ab6549794a18e9bb243aacfadda4a5f308436fc2846f350755c53c4f06ae1";
    static final String LICENSE_URL = "https://raw.githubusercontent.com/CPJKU/beat_this/main/LICENSE";


    static final class Fft {
        final int n; final float[] cs, sn; final int[] rev;
        Fft(int n) {
            this.n = n; cs = new float[n / 2]; sn = new float[n / 2]; rev = new int[n];
            for (int i = 0; i < n / 2; i++) { cs[i] = (float) Math.cos(2 * Math.PI * i / n); sn[i] = (float) -Math.sin(2 * Math.PI * i / n); }
            int bits = Integer.numberOfTrailingZeros(n);
            for (int i = 0; i < n; i++) rev[i] = Integer.reverse(i) >>> (32 - bits);
        }
        void run(float[] re, float[] im) {
            for (int i = 0; i < n; i++) { int j = rev[i]; if (j > i) { float t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t; } }
            for (int len = 2; len <= n; len <<= 1) {
                int half = len >> 1, st = n / len;
                for (int i = 0; i < n; i += len) for (int k = 0; k < half; k++) {
                    float wr = cs[k * st], wi = sn[k * st];
                    int a = i + k, b = a + half;
                    float xr = re[b] * wr - im[b] * wi, xi = re[b] * wi + im[b] * wr;
                    re[b] = re[a] - xr; im[b] = im[a] - xi; re[a] += xr; im[a] += xi;
                }
            }
        }
    }

    static double hz2mel(double f) { return f < 1000 ? f / (200.0 / 3) : 15 + Math.log(Math.max(f, 1e-9) / 1000) / (Math.log(6.4) / 27); }
    static double mel2hz(double m) { return m < 15 ? m * (200.0 / 3) : 1000 * Math.exp((m - 15) * (Math.log(6.4) / 27)); }


    static float[][] melFb() {
        double lo = hz2mel(30), hi = hz2mel(11000);
        double[] pts = new double[NMEL + 2];
        for (int i = 0; i < pts.length; i++) pts[i] = mel2hz(lo + (hi - lo) * i / (NMEL + 1));
        float[][] fb = new float[NMEL][NFFT / 2 + 1];
        for (int i = 0; i < NMEL; i++) {
            double l = pts[i], c = pts[i + 1], r = pts[i + 2];
            for (int k = 0; k <= NFFT / 2; k++) {
                double f = k * (double) RATE / NFFT;
                double v = Math.min((f - l) / (c - l), (r - f) / (r - c));
                fb[i][k] = v > 0 ? (float) v : 0f;
            }
        }
        return fb;
    }


    static float[] mel(float[] x, double[] chromaOut) {
        int nfr = 1 + x.length / HOP;
        float[] out = new float[nfr * NMEL];
        float[][] fb = melFb();
        Fft fft = new Fft(NFFT);
        float[] win = new float[NFFT];
        for (int i = 0; i < NFFT; i++) win[i] = (float) (0.5 - 0.5 * Math.cos(2 * Math.PI * i / NFFT));
        float[] re = new float[NFFT], im = new float[NFFT], mag = new float[NFFT / 2 + 1];
        int[] pc = null;
        if (chromaOut != null) {
            pc = new int[NFFT / 2 + 1];
            for (int k = 0; k < pc.length; k++) {
                double f = k * (double) RATE / NFFT;
                pc[k] = f < 55 || f > 4000 ? -1 : (int) Math.round(69 + 12 * Math.log(f / 440) / Math.log(2)) % 12;
                if (pc[k] < 0 && f >= 55 && f <= 4000) pc[k] += 12;
            }
        }
        for (int t = 0; t < nfr; t++) {
            int c0 = t * HOP - NFFT / 2;
            for (int i = 0; i < NFFT; i++) re[i] = reflect(x, c0 + i) * win[i];
            java.util.Arrays.fill(im, 0f);
            fft.run(re, im);
            for (int k = 0; k <= NFFT / 2; k++) mag[k] = (float) (Math.sqrt(re[k] * re[k] + im[k] * im[k]) / 32.0);
            if (pc != null) for (int k = 0; k < pc.length; k++) if (pc[k] >= 0) chromaOut[pc[k]] += mag[k];
            for (int m = 0; m < NMEL; m++) {
                float[] row = fb[m];
                double s = 0;
                for (int k = 0; k < row.length; k++) if (row[k] != 0f) s += row[k] * mag[k];
                out[t * NMEL + m] = (float) Math.log1p(1000 * s);
            }
        }
        return out;
    }

    static float reflect(float[] x, int i) {
        int n = x.length;
        if (n == 0) return 0f;
        if (n == 1) return x[0];
        int per = 2 * (n - 1);
        i %= per; if (i < 0) i += per;
        return i < n ? x[i] : x[per - i];
    }


    static final double[] PROF_MAJ = {6.35, 2.23, 3.48, 2.33, 4.38, 4.09, 2.52, 5.19, 2.39, 3.66, 2.29, 2.88};
    static final double[] PROF_MIN = {6.33, 2.68, 3.52, 5.38, 2.60, 3.53, 2.54, 4.75, 3.98, 2.69, 3.34, 3.17};
    static final String[] KEY_NAME = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};

    static final class Key {
        int root = -1; boolean minor; float conf;
        String label() { return root < 0 ? "?" : KEY_NAME[root] + (minor ? "m" : ""); }

        int sig() {
            if (root < 0) return 0;
            int rel = minor ? (root + 3) % 12 : root;
            int s = (rel * 7) % 12;
            return s > 6 ? s - 12 : s;
        }
    }

    static Key keyOf(double[] chroma) {
        Key k = new Key();
        if (chroma == null || chroma.length < 12) return k;
        double max = 0;
        for (int i = 0; i < 12; i++) max = Math.max(max, chroma[i]);
        if (max <= 0) return k;
        double[] c = new double[12];
        for (int i = 0; i < 12; i++) c[i] = chroma[i] / max;
        double best = -2;
        for (int root = 0; root < 12; root++) for (int mode = 0; mode < 2; mode++) {
            double[] prof = mode == 0 ? PROF_MAJ : PROF_MIN;
            double[] p = new double[12];
            for (int i = 0; i < 12; i++) p[i] = prof[(i - root + 12) % 12];
            double corr = pearson(c, p);
            if (corr > best) { best = corr; k.root = root; k.minor = mode == 1; }
        }
        k.conf = (float) Math.max(0, Math.min(1, best));
        if (k.conf < 0.5f) k.root = -1;
        return k;
    }

    static double pearson(double[] a, double[] b) {
        double ma = 0, mb = 0;
        for (int i = 0; i < a.length; i++) { ma += a[i]; mb += b[i]; }
        ma /= a.length; mb /= b.length;
        double num = 0, da = 0, db = 0;
        for (int i = 0; i < a.length; i++) { num += (a[i] - ma) * (b[i] - mb); da += (a[i] - ma) * (a[i] - ma); db += (b[i] - mb) * (b[i] - mb); }
        return da <= 0 || db <= 0 ? 0 : num / Math.sqrt(da * db);
    }


    static int keyCompat(int rootA, boolean minA, float confA, int rootB, boolean minB, float confB) {
        if (rootA < 0 || rootB < 0 || confA < 0.65f || confB < 0.65f) return -1;
        Key a = new Key(); a.root = rootA; a.minor = minA;
        Key b = new Key(); b.root = rootB; b.minor = minB;
        int d = Math.abs(a.sig() - b.sig());
        if (d > 6) d = 12 - d;
        return d <= 1 ? 2 : d == 2 ? 1 : 0;
    }


    static float[] peaks(float[] logits) {
        if (logits == null || logits.length == 0) return new float[0];
        float[] p = new float[logits.length];
        for (int i = 0; i < p.length; i++) p[i] = (float) (1.0 / (1.0 + Math.exp(-logits[i])));
        java.util.ArrayList<Float> out = new java.util.ArrayList<Float>();
        int win = 3;
        for (int i = 0; i < p.length; i++) {
            if (p[i] <= 0.5f) continue;
            boolean max = true;
            for (int j = Math.max(0, i - win); j <= Math.min(p.length - 1, i + win); j++)
                if (p[j] > p[i] || (p[j] == p[i] && j < i)) { max = false; break; }
            if (!max) continue;
            if (!out.isEmpty() && i - out.get(out.size() - 1) * FPS / 1000f <= win) continue;
            float off = 0;
            if (i > 0 && i < p.length - 1) {
                float d = p[i - 1] - 2 * p[i] + p[i + 1];
                if (d != 0) off = Math.max(-1f, Math.min(1f, 0.5f * (p[i - 1] - p[i + 1]) / d));
            }
            out.add((i + off) * 1000f / FPS);
        }
        float[] r = new float[out.size()];
        for (int i = 0; i < r.length; i++) r[i] = out.get(i);
        return r;
    }

    static final class Grid {
        float bpm, beat0Ms, periodMs, down0Ms, conf;
        int beats, downs;
        boolean ok() { return periodMs > 0 && beats >= 8; }
    }


    static Grid grid(float[] beatMs, float[] downMs) {
        Grid g = new Grid();
        if (beatMs == null || beatMs.length < 8) return g;
        float[] iv = new float[beatMs.length - 1];
        int n = 0;
        for (int i = 1; i < beatMs.length; i++) {
            float d = beatMs[i] - beatMs[i - 1];
            if (d >= 250 && d <= 1500) iv[n++] = d;
        }
        if (n < 6) return g;
        float[] s = java.util.Arrays.copyOf(iv, n);
        java.util.Arrays.sort(s);
        float period = s[n / 2];

        double sum = 0; int cnt = 0;
        for (int i = 0; i < n; i++) if (Math.abs(s[i] - period) < period * 0.06f) { sum += s[i]; cnt++; }
        if (cnt >= 4) period = (float) (sum / cnt);
        g.periodMs = period;
        g.bpm = 60000f / period;
        g.beat0Ms = phase(beatMs, period);
        g.beats = beatMs.length;
        int hit = 0;
        for (float t : beatMs) {
            double r = ((t - g.beat0Ms) % period + period) % period;
            if (Math.min(r, period - r) <= 70) hit++;
        }
        g.conf = hit / (float) beatMs.length;
        if (downMs != null && downMs.length >= 2) {
            g.down0Ms = phase(downMs, period * 4);

            double r = ((g.down0Ms - g.beat0Ms) % period + period) % period;
            if (r > period / 2) r -= period;
            g.down0Ms -= (float) r;
            g.downs = downMs.length;
        } else g.down0Ms = g.beat0Ms;
        return g;
    }


    static float phase(float[] times, float period) {
        double sx = 0, sy = 0;
        for (float t : times) {
            double a = 2 * Math.PI * (((t % period) + period) % period) / period;
            sx += Math.cos(a); sy += Math.sin(a);
        }
        double a = Math.atan2(sy, sx);
        if (a < 0) a += 2 * Math.PI;
        return (float) (a / (2 * Math.PI) * period);
    }
}
