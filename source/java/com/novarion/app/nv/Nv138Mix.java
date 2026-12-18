package com.novarion.app.nv;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * NovarioN 1.01 vc38 task 7: "Gabungkan (hasil terbaik)" — combines the instrumentals of several models (raw 44.1 kHz stereo s16)
 * into one, streaming (memory independent of the song length). Runs in the ":nvai" process (Nv131AiSvc).
 *   avg      sample average (MSST avg_wave)
 *   min_fft  per STFT bin keep the model with the SMALLEST magnitude (MSST min_fft: most aggressive against vocal leftovers)
 *   max_fft  per bin the largest magnitude (fullest instrumental)
 *   avg_fft  average of the complex spectra (= avg, kept for manifest compatibility)
 * Optional weights not used yet. STFT: Hann 2048, hop 512, weighted overlap-add.
 */
final class Nv138Mix {
    static final int N = 2048, H = 512, FB = N / 2 + 1;

    static void mix(File[] in, String mode, int L, File out, Nv131Ai.Prog p) throws Exception {
        if ("min_fft".equals(mode) || "max_fft".equals(mode)) spec(in, "min_fft".equals(mode), L, out, p);
        else avg(in, L, out, p);
    }

    static int rd(InputStream is) throws Exception {
        int a = is.read(), b = is.read();
        if (a < 0 || b < 0) return 0;
        return (short) ((a & 0xff) | (b << 8));
    }

    static void avg(File[] in, int L, File out, Nv131Ai.Prog p) throws Exception {
        int n = in.length;
        InputStream[] is = new InputStream[n];
        BufferedOutputStream os = null;
        try {
            for (int k = 0; k < n; k++) is[k] = new BufferedInputStream(new FileInputStream(in[k]), 1 << 16);
            os = new BufferedOutputStream(new FileOutputStream(out), 1 << 16);
            for (int i = 0; i < L; i++) {
                if ((i & 0xffff) == 0 && p != null) { if (p.cancelled()) throw new InterruptedException("cancel"); p.at(i, L); }
                for (int c = 0; c < 2; c++) {
                    int s = 0;
                    for (int k = 0; k < n; k++) s += rd(is[k]);
                    int v = Math.round(s / (float) n);
                    os.write(v & 0xff); os.write((v >> 8) & 0xff);
                }
            }
        } finally {
            for (InputStream x : is) if (x != null) try { x.close(); } catch (Throwable ignored) {}
            if (os != null) os.close();
        }
        if (p != null) p.at(L, L);
    }

    // ------------------------------------------------------------------------------------------- spectral min / max
    static final float[] W = new float[N], CS = new float[N / 2], SN = new float[N / 2];
    static final int[] REV = new int[N];
    static {
        for (int i = 0; i < N; i++) W[i] = (float) (0.5 - 0.5 * Math.cos(2 * Math.PI * i / N));
        for (int i = 0; i < N / 2; i++) { CS[i] = (float) Math.cos(2 * Math.PI * i / N); SN[i] = (float) -Math.sin(2 * Math.PI * i / N); }
        int bits = Integer.numberOfTrailingZeros(N);
        for (int i = 0; i < N; i++) REV[i] = Integer.reverse(i) >>> (32 - bits);
    }

    static void fft(float[] re, float[] im) {
        for (int i = 0; i < N; i++) { int j = REV[i]; if (j > i) { float t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t; } }
        for (int len = 2; len <= N; len <<= 1) {
            int half = len >> 1, st = N / len;
            for (int i = 0; i < N; i += len) for (int k = 0; k < half; k++) {
                float wr = CS[k * st], wi = SN[k * st];
                int a = i + k, b = a + half;
                float xr = re[b] * wr - im[b] * wi, xi = re[b] * wi + im[b] * wr;
                re[b] = re[a] - xr; im[b] = im[a] - xi; re[a] += xr; im[a] += xi;
            }
        }
    }

    static void spec(File[] in, boolean min, int L, File out, Nv131Ai.Prog p) throws Exception {
        final int n = in.length;
        InputStream[] is = new InputStream[n];
        float[][][] buf = new float[n][2][N];          // sliding analysis window per model / channel (sample j at index j - (t*H - N/2))
        float[][] ola = new float[2][N], br = new float[n][N], bi = new float[n][N];
        float[] env = new float[N], re = new float[N], im = new float[N];
        BufferedOutputStream os = null;
        try {
            for (int k = 0; k < n; k++) is[k] = new BufferedInputStream(new FileInputStream(in[k]), 1 << 16);
            os = new BufferedOutputStream(new FileOutputStream(out), 1 << 16);
            // frame 0 covers [-N/2, N/2): first half zeros, then N/2 samples
            for (int k = 0; k < n; k++) for (int j = N / 2; j < N; j++) for (int c = 0; c < 2; c++) buf[k][c][j] = rd(is[k]);
            int written = 0;
            for (int t = 0; written < L; t++) {
                if ((t & 127) == 0 && p != null) { if (p.cancelled()) throw new InterruptedException("cancel"); p.at(written, L); }
                for (int c = 0; c < 2; c++) {
                    for (int k = 0; k < n; k++) {
                        float[] b = buf[k][c], r = br[k], q = bi[k];
                        for (int j = 0; j < N; j++) { r[j] = b[j] * W[j]; q[j] = 0f; }
                        fft(r, q);
                    }
                    for (int f = 0; f < FB; f++) {
                        int best = 0; float bm = br[0][f] * br[0][f] + bi[0][f] * bi[0][f];
                        for (int k = 1; k < n; k++) {
                            float m = br[k][f] * br[k][f] + bi[k][f] * bi[k][f];
                            if (min ? m < bm : m > bm) { bm = m; best = k; }
                        }
                        re[f] = br[best][f]; im[f] = -bi[best][f];
                    }
                    im[0] = 0f; im[N / 2] = 0f;
                    for (int f = FB; f < N; f++) { re[f] = re[N - f]; im[f] = -im[N - f]; }
                    fft(re, im);   // conj trick, real part
                    float[] o = ola[c];
                    for (int j = 0; j < N; j++) o[j] += re[j] / N * W[j];
                    if (c == 0) for (int j = 0; j < N; j++) env[j] += W[j] * W[j];
                }
                int start = t * H - N / 2;   // first H samples of the OLA buffer are final
                for (int j = 0; j < H; j++) {
                    int g = start + j;
                    if (g >= 0 && g < L && g == written) {
                        for (int c = 0; c < 2; c++) {
                            int v = Math.max(-32768, Math.min(32767, Math.round(ola[c][j] / Math.max(env[j], 1e-3f))));
                            os.write(v & 0xff); os.write((v >> 8) & 0xff);
                        }
                        written++;
                    }
                }
                for (int c = 0; c < 2; c++) { System.arraycopy(ola[c], H, ola[c], 0, N - H); java.util.Arrays.fill(ola[c], N - H, N, 0f); }
                System.arraycopy(env, H, env, 0, N - H); java.util.Arrays.fill(env, N - H, N, 0f);
                for (int k = 0; k < n; k++) for (int c = 0; c < 2; c++) {
                    float[] b = buf[k][c];
                    System.arraycopy(b, H, b, 0, N - H);
                }
                for (int k = 0; k < n; k++) for (int j = N - H; j < N; j++) for (int c = 0; c < 2; c++) buf[k][c][j] = rd(is[k]);
            }
        } finally {
            for (InputStream x : is) if (x != null) try { x.close(); } catch (Throwable ignored) {}
            if (os != null) os.close();
        }
        if (p != null) p.at(L, L);
    }
}
