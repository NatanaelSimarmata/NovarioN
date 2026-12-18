package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 260: BTC chord recognition (Park et al., ISMIR 2019,
 * jayg996/BTC-ISMIR19) — pure maths, no Android (host-tested in qa260).
 *
 * The upstream repo is MIT and the pretrained checkpoints are committed in
 * that same MIT repo (test/btc_model_large_voca.pt, 12,229,576 B, 170-chord
 * vocabulary; test/btc_model.pt, 12,154,754 B, 25-chord). Honest caveat,
 * same class as Beat This! (NOTES-250/259): the training annotations
 * (Isophonics / Robbie Williams / UsPop2002) are CC BY-NC-SA research
 * corpora; the authors ship the weights under the repo MIT licence with no
 * separate weights terms. We follow the stated licence, keep the MIT text
 * with the download, credit in Lisensi, and record the residual risk in
 * NOTES-260-chord-btc.md instead of hiding it.
 *
 * Front-end reproduced from the upstream recipe (utils/mir_eval_modules.py,
 * read as text): mono 22050 Hz, librosa CQT n_bins=144, bins_per_octave=24,
 * hop_length=2048, fmin=C1, feature = log(|CQT| + 1e-6), windows of
 * timestep=108 frames, checkpoint mean/std normalisation. The mean/std are
 * baked into our ONNX export wrapper, so the engine here feeds raw log-CQT.
 * Upstream chunks the audio into 10 s pieces before the CQT; we run the CQT
 * over the whole song instead (same feature distribution, fewer boundary
 * artefacts, exact frame times = frame * 2048 / 22050 s).
 *
 * The Java CQT below is a direct constant-Q filterbank following librosa's
 * published construction (alpha/Q filter lengths, Hann-windowed complex
 * phasors, L1-normalised kernels, sqrt(length) response scaling), computed
 * per octave on progressively downsampled audio so every kernel stays
 * 365..730 taps. It is NOT bit-identical to librosa (different resampler,
 * no FFT-basis sparsification); qa260 measures the feature agreement
 * against librosa on synthetic audio and NOTES-260 records the numbers.
 */
final class Nv260BtcPure {
    private Nv260BtcPure() {}

    static final int RATE = 22050, HOP = 2048, NBINS = 144, BPO = 24;
    static final int TIMESTEP = 108, NCHORD = 170;
    static final double FMIN = 32.70319566257483;          // C1
    static final double FRAME_MS = HOP * 1000.0 / RATE;    // 92.88 ms

    // ---- model pack spec (separate download, hash-pinned like Nv259Beat) ----
    // 280: the chord-btc-1 GitHub release was never published (live 404), so
    // the model no longer depends on it. Primary source is now the OFFICIAL
    // upstream checkpoint itself (jayg996/BTC-ISMIR19, MIT, pinned commit):
    // test/btc_model_large_voca.pt, hash-pinned below. On the phone its
    // tensor bytes are spliced into the weightless ONNX skeleton shipped as
    // an APK asset (assets/nv280/btc-skeleton.onnx.gz, 109,180 B: our export
    // graph + masks/timing/mean/std with the 213 weight initializers
    // zeroed). 139 tensors copy verbatim, 74 Linear weights transpose
    // (float32 units, no arithmetic), and the result must hash to exactly
    // MODEL_SHA -- the same proven export -- or it is discarded. This is
    // the Amura-270 pattern (official source + deterministic transform +
    // hash pins at both ends); no pickle is ever executed or parsed, only
    // fixed offsets into a hash-verified file are read. The unpublished
    // release URL stays as a fallback if Nova publishes it one day and
    // upstream is unreachable. Licence text also comes from upstream.
    static final boolean MODEL_PINNED = true;
    static final String MODEL_NAME = "BTC large-voca";
    static final String MODEL_FILE = "nvai-btc-large.onnx";
    static final long MODEL_SIZE = 12649163L;
    static final String MODEL_SHA = "0b1881001f9eda6827620cae3c9539bed0d8f28804c9ee29d066f911c3f2b955";
    static final String MODEL_URL =
            "https://github.com/NatanaelSimarmata/NovarioN/releases/download/chord-btc-1/" + MODEL_FILE;
    static final String UPSTREAM_COMMIT = "2682317be668032e6e4b269ded36adaa2ad57df0";
    static final String CKPT_FILE = "btc_model_large_voca.pt";
    static final long CKPT_SIZE = 12229576L;
    static final String CKPT_SHA = "1673d23f8f9a55ae7f9e8b80a51da616debb22675b8d8b67ea6ce0ef37b0ab51";
    static final String CKPT_URL = "https://raw.githubusercontent.com/jayg996/BTC-ISMIR19/"
            + UPSTREAM_COMMIT + "/test/" + CKPT_FILE;
    static final String SKELETON_ASSET = "nv280/btc-skeleton.onnx.gz";
    static final long SKELETON_GZ_SIZE = 109180L;
    static final String SKELETON_GZ_SHA =
            "09ba53949ee21d25ad55904853ef28bbb3e4bc213f18fbe6126d18be12f4f383";
    static final String SKELETON_SHA =
            "569d83b329d698cec5733973f8c384e38542585a5f23c9eb28e7bfca43b479cc";
    static final String LICENSE_FILE = "LICENSE-btc.txt";
    static final long LICENSE_SIZE = 1070L;   // upstream LICENSE, commit 2682317
    static final String LICENSE_SHA = "7439cc22ff2efee600131dc5d800ab1204d8076a1a815d842a0319782520fc85";
    static final String LICENSE_URL = "https://raw.githubusercontent.com/jayg996/BTC-ISMIR19/"
            + UPSTREAM_COMMIT + "/LICENSE";
    static final String LICENSE_URL_FALLBACK =
            "https://github.com/NatanaelSimarmata/NovarioN/releases/download/chord-btc-1/" + LICENSE_FILE;

    // Splice table, 5 ints per initializer: checkpoint offset, skeleton
    // offset, byte length, rows, cols. rows=0: copy verbatim. Otherwise the
    // checkpoint tensor is [rows][cols] float32 and the ONNX initializer is
    // its transpose [cols][rows]. Derived host-side by matching every
    // initializer of the proven export against the checkpoint tensors
    // (qa280 re-derives the byte-exact result from the real files).
    static final int[] SPLICE = {
            3075304,882560,196608,0,0, 2811584,1079277,512,0,0, 3666208,1079907,196608,0,0, 2614432,1276624,512,0,0,
            1552912,1277222,512,0,0, 1882176,1277819,512,0,0, 3862824,1278417,512,0,0, 3863344,1279014,512,0,0,
            1685560,1279653,196608,0,0, 1552392,1476379,512,0,0, 1882696,1477018,196608,0,0, 2540176,1673744,512,0,0,
            2210392,1674351,512,0,0, 2210912,1674957,512,0,0, 2211432,1675564,512,0,0, 1618976,1676170,512,0,0,
            1619496,1676748,512,0,0, 2877648,1677378,196608,0,0, 3994952,1874095,512,0,0, 2277496,1874725,196608,0,0,
            2474112,2071442,512,0,0, 3074264,2072040,512,0,0, 3074784,2072637,512,0,0, 3337464,2073235,512,0,0,
            3337984,2073832,512,0,0, 3469592,2074471,196608,0,0, 4126560,2271197,512,0,0, 10580760,2271836,196608,0,0,
            9855664,2468562,512,0,0, 7748984,2469169,512,0,0, 8606232,2469775,512,0,0, 10777376,2470382,512,0,0,
            10252544,2470988,512,0,0, 7949256,2471566,512,0,0, 9198712,2472196,196608,0,0, 9395328,2668913,512,0,0,
            9395848,2669543,196608,0,0, 8540168,2866260,512,0,0, 11305344,2866858,512,0,0, 11040056,2867455,512,0,0,
            11304824,2868053,512,0,0, 11437472,2868650,512,0,0, 11437992,2869289,196608,0,0, 11436952,3066015,512,0,0,
            11635648,3066654,196608,0,0, 11634608,3263380,512,0,0, 11040576,3263987,512,0,0, 11304304,3264593,512,0,0,
            11635128,3265200,512,0,0, 11041096,3265806,512,0,0, 11303784,3266384,512,0,0, 6693048,3267014,196608,0,0,
            4457384,3463731,512,0,0, 6166640,3464361,196608,0,0, 4192624,3661078,512,0,0, 7614256,3661676,512,0,0,
            6626464,3662273,512,0,0, 6428800,3662871,512,0,0, 4193144,3663468,512,0,0, 6889664,3664107,196608,0,0,
            5049336,3860833,512,0,0, 5706824,3861472,196608,0,0, 4193664,4058198,512,0,0, 5247008,4058805,512,0,0,
            7613736,4059411,512,0,0, 6429320,4060018,512,0,0, 7086280,4060624,512,0,0, 7680320,4061202,512,0,0,
            4194184,4061832,196608,0,0, 7547672,4258549,512,0,0, 4523968,4259179,196608,0,0, 7481088,4455896,512,0,0,
            4917208,4456494,512,0,0, 5903440,4457091,512,0,0, 4390800,4457689,512,0,0, 7152344,4458286,512,0,0,
            7218408,4458925,196608,0,0, 6166120,4655651,512,0,0, 5969504,4656290,196608,0,0, 6692528,4853016,512,0,0,
            7480568,4853623,512,0,0, 4457904,4854229,512,0,0, 4391320,4854836,512,0,0, 7481608,4855442,512,0,0,
            4917728,4856020,512,0,0, 5313072,4856650,196608,0,0, 5180944,5053367,512,0,0, 5509688,5053997,196608,0,0,
            5706304,5250714,512,0,0, 7680840,5251312,512,0,0, 7681880,5251909,512,0,0, 7682400,5252507,512,0,0,
            7681360,5253104,512,0,0, 10384144,5253743,196608,0,0, 8606752,5450469,512,0,0, 9592464,5451108,196608,0,0,
            7881112,5647834,512,0,0, 7881632,5648441,512,0,0, 8935512,5649047,512,0,0, 7949776,5649654,512,0,0,
            10119904,5650260,512,0,0, 9789080,5650838,512,0,0, 10777896,5651468,196608,0,0, 8607272,5848185,512,0,0,
            8015840,5848815,196608,0,0, 7749504,6045532,512,0,0, 9855144,6046130,512,0,0, 7882152,6046727,512,0,0,
            9856184,6047325,512,0,0, 7948216,6047922,512,0,0, 8936032,6048561,196608,0,0, 7948736,6245287,512,0,0,
            9922768,6245926,196608,0,0, 9132648,6442652,512,0,0, 9856704,6443259,512,0,0, 10119384,6443865,512,0,0,
            10120424,6444472,512,0,0, 10120944,6445078,512,0,0, 7682920,6445656,512,0,0, 1021824,6446286,196608,0,0,
            1285544,6643003,512,0,0, 212632,6643633,196608,0,0, 1354728,6840350,512,0,0, 146048,6840948,512,0,0,
            1355248,6841545,512,0,0, 1286584,6842143,512,0,0, 146568,6842740,512,0,0, 409248,6843379,196608,0,0,
            605864,7040105,512,0,0, 825208,7040744,196608,0,0, 1219480,7237470,512,0,0, 1286064,7238077,512,0,0,
            1218440,7238683,512,0,0, 1354208,7239290,512,0,0, 1287624,7239896,512,0,0, 1218960,7240474,512,0,0,
            1287104,7241038,512,0,0, 1288144,7241601,512,0,0, 758976,7242167,680,0,0, 2540696,7242882,73728,128,144,
            1553432,7316645,65536,128,128, 3271920,7382216,65536,128,128, 4127080,7447787,65536,128,128, 3404048,7513358,65536,128,128,
            2746040,7578929,65536,128,128, 2812104,7644500,65536,128,128, 1620016,7710071,65536,128,128, 2614952,7775642,65536,128,128,
            2079312,7841213,131072,128,256, 3863864,7972320,65536,128,128, 2211952,8037891,65536,128,128, 2680496,8103462,65536,128,128,
            3929408,8169033,65536,128,128, 3338504,8234604,65536,128,128, 3995472,8300175,65536,128,128, 2474632,8365746,65536,128,128,
            4061016,8431317,65536,128,128, 8278000,8496888,131072,128,256, 7750024,8627995,65536,128,128, 8409080,8693566,65536,128,128,
            9133168,8759137,65536,128,128, 7815568,8824708,65536,128,128, 11371408,8890279,65536,128,128, 11107160,8955850,65536,128,128,
            10974512,9021421,65536,128,128, 11041616,9086992,65536,128,128, 11172704,9152563,131072,128,256, 11305864,9283670,65536,128,128,
            4720584,9349241,65536,128,128, 4391840,9414812,65536,128,128, 6363256,9480383,65536,128,128, 7482128,9545954,65536,128,128,
            7614776,9611525,65536,128,128, 6626984,9677096,65536,128,128, 7086800,9742667,65536,128,128, 6429840,9808238,131072,128,256,
            5181464,9939345,65536,128,128, 6560920,10004916,65536,128,128, 7548192,10070487,65536,128,128, 7415024,10136058,65536,128,128,
            5115400,10201629,65536,128,128, 4458424,10267200,65536,128,128, 5903960,10332771,65536,128,128, 7152864,10398342,65536,128,128,
            4786128,10463913,131072,128,256, 5247528,10595020,65536,128,128, 4983792,10660591,65536,128,128, 4918248,10726162,65536,128,128,
            5049856,10791733,65536,128,128, 8869968,10857304,65536,128,128, 9857224,10922875,65536,128,128, 8540688,10988446,65536,128,128,
            8212456,11054017,65536,128,128, 10253064,11119588,131072,128,256, 9789600,11250695,65536,128,128, 8474624,11316266,65536,128,128,
            7950296,11381837,65536,128,128, 7882672,11447408,65536,128,128, 8607792,11512979,65536,128,128, 8673336,11578550,65536,128,128,
            8738880,11644121,65536,128,128, 8804424,11709692,65536,128,128, 10121464,11775263,131072,128,256, 7683440,11906370,65536,128,128,
            1220000,11971941,65536,128,128, 693432,12037512,65536,128,128, 80504,12103083,65536,128,128, 759664,12168654,65536,128,128,
            1288664,12234225,65536,128,128, 1355768,12299796,65536,128,128, 147088,12365367,65536,128,128, 1421312,12430938,131072,128,256,
            606384,12562045,87040,170,128,
    };

    /** SHA-256 hex of a byte array ("" on failure). */
    static String sha256(byte[] b) {
        try {
            byte[] d = java.security.MessageDigest.getInstance("SHA-256").digest(b);
            StringBuilder sb = new StringBuilder();
            for (byte x : d) sb.append(String.format("%02x", x & 0xff));
            return sb.toString();
        } catch (Throwable t) { return ""; }
    }

    /**
     * Splice checkpoint tensor bytes into the weightless skeleton.
     * Both inputs must already be hash-verified by the caller; returns the
     * finished ONNX bytes, or null on any inconsistency (wrong sizes,
     * out-of-range table entry, non-zero skeleton slot, or the result not
     * hashing to MODEL_SHA). Never returns a partially-filled model.
     */
    static byte[] splice(byte[] skeleton, byte[] ckpt) {
        if (skeleton == null || ckpt == null) return null;
        if (skeleton.length != MODEL_SIZE || ckpt.length != CKPT_SIZE) return null;
        if (!SKELETON_SHA.equals(sha256(skeleton))) return null;
        if (!CKPT_SHA.equals(sha256(ckpt))) return null;
        byte[] out = skeleton.clone();
        for (int i = 0; i + 4 < SPLICE.length; i += 5) {
            int ckOff = SPLICE[i], slot = SPLICE[i + 1], len = SPLICE[i + 2];
            int rows = SPLICE[i + 3], cols = SPLICE[i + 4];
            if (ckOff < 0 || slot < 0 || len <= 0 || (len & 3) != 0) return null;
            if (ckOff + len > ckpt.length || slot + len > out.length) return null;
            for (int k = 0; k < len; k++) if (out[slot + k] != 0) return null;
            if (rows == 0) {
                System.arraycopy(ckpt, ckOff, out, slot, len);
            } else {
                if (cols <= 0 || (long) rows * cols * 4L != len) return null;
                for (int r = 0; r < rows; r++)
                    for (int c = 0; c < cols; c++)
                        System.arraycopy(ckpt, ckOff + (r * cols + c) * 4,
                                out, slot + (c * rows + r) * 4, 4);
            }
        }
        return MODEL_SHA.equals(sha256(out)) ? out : null;
    }

    // =================================================================== vocabulary
    // Upstream root_list / quality_list: idx = root * 14 + quality, 168 = X
    // (unknown), 169 = N (no chord). Roots are sharp-spelled upstream.
    static final String[] ROOT = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};
    static final String[] ROOT_FLAT = {"C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B"};
    static final String[] QUALITY = {"min", "maj", "dim", "aug", "min6", "maj6", "min7",
            "minmaj7", "maj7", "7", "dim7", "hdim7", "sus2", "sus4"};
    static final String[] QUALITY_DISP = {"m", "", "dim", "aug", "m6", "6", "m7",
            "mmaj7", "maj7", "7", "dim7", "m7b5", "sus2", "sus4"};
    // Pitch classes of each quality relative to the root (for key estimation).
    static final int[][] QUALITY_PCS = {
            {0, 3, 7}, {0, 4, 7}, {0, 3, 6}, {0, 4, 8}, {0, 3, 7, 9}, {0, 4, 7, 9},
            {0, 3, 7, 10}, {0, 3, 7, 11}, {0, 4, 7, 11}, {0, 4, 7, 10}, {0, 3, 6, 9},
            {0, 3, 6, 10}, {0, 2, 7}, {0, 5, 7}};

    static boolean isChord(int idx) { return idx >= 0 && idx < 168; }
    static int rootOf(int idx) { return idx / 14; }
    static int qualityOf(int idx) { return idx % 14; }

    /** Display name, e.g. 10*14+0 -> "A#m" (sharp) or "Bbm" (flat spelling). */
    static String display(int idx, boolean flats) {
        if (!isChord(idx)) return "N";
        return (flats ? ROOT_FLAT : ROOT)[rootOf(idx)] + QUALITY_DISP[qualityOf(idx)];
    }

    // =================================================================== CQT front-end
    /**
     * Log-CQT features of mono 22050 Hz audio (full scale +-1):
     * flat [frames * 144], frames = 1 + len / 2048, frame t centred at
     * sample t * 2048. Mirrors librosa.cqt defaults used upstream
     * (fmin C1, 144 bins, 24/octave, hop 2048, Hann, norm=1, scale=True)
     * then log(|CQT| + 1e-6).
     */
    interface CqtProg { void at(int doneBins, int totalBins); }

    static float[] logCqt(float[] x) { return logCqt(x, null, 1); }

    /**
     * 295: bins are independent, so they run on up to `threads` workers
     * (disjoint output columns: the result is identical for any thread
     * count) and progress is reported per finished bin. Before this the
     * whole CQT was one silent single-thread double-precision block:
     * 13.4 s for a 329 s song on the host bench (qa295), several times
     * that on a phone, with the model progress frozen the entire time --
     * indistinguishable from a hung :nvai process.
     */
    static float[] logCqt(final float[] x, final CqtProg prog, int threads) {
        final int frames = 1 + x.length / HOP;
        final float[] out = new float[frames * NBINS];
        double alpha = (Math.pow(2, 2.0 / BPO) - 1) / (Math.pow(2, 2.0 / BPO) + 1);
        final double q = 1.0 / alpha;                      // filter_scale = 1
        // Per-octave signals: octave 5 (top) at full rate, each lower octave
        // on audio downsampled by another factor of two. Kernel lengths then
        // stay in the same 365..730 tap range at every octave.
        final float[][] levels = new float[6][];
        levels[5] = x;
        for (int o = 4; o >= 0; o--) levels[o] = downsample2(levels[o + 1]);
        final java.util.concurrent.atomic.AtomicInteger nextBin =
                new java.util.concurrent.atomic.AtomicInteger();
        final java.util.concurrent.atomic.AtomicInteger doneBins =
                new java.util.concurrent.atomic.AtomicInteger();
        int workers = Math.max(1, Math.min(8, threads));
        if (frames < 64) workers = 1;
        Thread[] pool = new Thread[workers];
        for (int w = 0; w < workers; w++) {
            pool[w] = new Thread(new Runnable() { public void run() {
                int bin;
                while ((bin = nextBin.getAndIncrement()) < NBINS) {
                    int oct = bin / BPO;
                    int lvl = 5 - oct;                     // downsample exponent
                    float[] sig = levels[oct];
                    double sr = RATE / (double) (1 << lvl);
                    double freq = FMIN * Math.pow(2, bin / (double) BPO);
                    double ilen = q * sr / freq;
                    int len = 2 * (int) (ilen / 2);        // upstream: arange(-ilen//2, ilen//2)
                    if (len < 4) len = 4;
                    float[] kre = new float[len], kim = new float[len];
                    double norm = 0;
                    for (int i = 0; i < len; i++) {
                        int n = i - len / 2;
                        double win = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / len);   // Hann (periodic)
                        double ph = 2 * Math.PI * freq * n / sr;
                        kre[i] = (float) (win * Math.cos(ph));
                        kim[i] = (float) (win * Math.sin(ph));
                        norm += Math.hypot(kre[i], kim[i]);
                    }
                    // L1 norm + sqrt(length); the 2^(lvl/2) factor compensates the
                    // per-octave downsampling (measured against librosa in qa260:
                    // without it each lower octave reads ln(sqrt(2)) too low).
                    float scale = (float) (Math.sqrt(ilen) * Math.pow(2, lvl / 2.0)
                            / Math.max(1e-12, norm));
                    int hop = HOP >> lvl;
                    for (int t = 0; t < frames; t++) {
                        int centre = t * hop;
                        int start = centre - len / 2;
                        float re = 0, im = 0;
                        int i0 = Math.max(0, -start), i1 = Math.min(len, sig.length - start);
                        int base = start + i0;
                        for (int i = i0; i < i1; i++) {
                            float v = sig[base + (i - i0)];
                            re += v * kre[i];
                            im += v * kim[i];
                        }
                        double mag = Math.hypot(re, im) * scale;
                        out[t * NBINS + bin] = (float) Math.log(mag + 1e-6);
                    }
                    int d = doneBins.incrementAndGet();
                    if (prog != null) prog.at(d, NBINS);
                }
            } }, "nv295cqt");
            pool[w].start();
        }
        for (int w = 0; w < workers; w++) {
            try { pool[w].join(); } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
        }
        return out;
    }

    /** Halve the sample rate with a windowed-sinc lowpass (cutoff 0.45 * new sr). */
    static float[] downsample2(final float[] x) {
        int taps = 127, half = taps / 2;
        final float[] h = new float[taps];
        double sum = 0;
        double[] hd = new double[taps];
        for (int i = 0; i < taps; i++) {
            double n = i - half;
            double sinc = n == 0 ? 0.9 : Math.sin(Math.PI * 0.9 * n) / (Math.PI * n);
            double w = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / (taps - 1));
            hd[i] = sinc * w;
            sum += hd[i];
        }
        for (int i = 0; i < taps; i++) h[i] = (float) (hd[i] / sum);
        final int nOut = (x.length + 1) / 2;
        final float[] out = new float[nOut];
        final int fHalf = half, fTaps = taps;
        // 295: float kernel/accumulation (was double) and output-range
        // parallelism for song-length inputs; each output is independent,
        // so the result is identical for any worker count.
        int workers = nOut > 200000
                ? Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors())) : 1;
        Thread[] pool = new Thread[workers];
        for (int w = 0; w < workers; w++) {
            final int lo = (int) ((long) nOut * w / workers);
            final int hi = (int) ((long) nOut * (w + 1) / workers);
            pool[w] = new Thread(new Runnable() { public void run() {
                for (int i = lo; i < hi; i++) {
                    int c = i * 2;
                    float s = 0;
                    int i0 = Math.max(0, fHalf - c), i1 = Math.min(fTaps, x.length - c + fHalf);
                    int base = c - fHalf;
                    for (int k = i0; k < i1; k++) s += h[k] * x[base + k];
                    out[i] = s;
                }
            } }, "nv295ds");
            pool[w].start();
        }
        for (int w = 0; w < workers; w++) {
            try { pool[w].join(); } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
        }
        return out;
    }

    /**
     * 295: streaming polyphase windowed-sinc resampler to RATE (22050).
     * The old whole-song resampleToRate recomputed sin+cos in double for
     * every one of 65 taps of every output sample: 71.7 s for a 329 s
     * 48 kHz song on the host bench (qa295) -- on a phone that alone
     * could eat the entire analysis budget, silently, after decode had
     * already reported 100%. Here the kernel is a 512-phase table built
     * once (same cutoff 0.92*ratio, same Hann window, same +-32 input
     * sample span, per-phase normalised), each output is 64 float
     * multiply-adds, and input is consumed in decode-sized chunks so the
     * full-rate song is never materialised (the old path held the song
     * as float blocks + a float copy + the resampled float + s16).
     * Chunked and whole input give identical output (qa295).
     */
    static final class Resampler {
        private static final int PHASES = 512, HALF = 32, TAPS = 2 * HALF;
        private final boolean passthrough;
        private final double step;                 // input samples per output
        private final float[] table;               // [PHASES][TAPS], rows sum to 1
        private float[] pend = new float[8192];    // input not yet consumed
        private int pHead = 0, pTail = 0;
        private long base = 0;                     // input index of pend[pHead]
        private long inCount = 0;
        private double nextPos = 0;                // input index of next output centre
        private float[] out = new float[1 << 15];
        private int outLen = 0;
        private float[] monoTmp = new float[4096];

        Resampler(int inRate) {
            passthrough = inRate == RATE;
            step = (double) inRate / RATE;
            if (passthrough) { table = null; return; }
            double ratio = (double) RATE / inRate;
            double cutoff = Math.min(1.0, ratio) * 0.92;
            table = new float[PHASES * TAPS];
            for (int phase = 0; phase < PHASES; phase++) {
                double frac = phase / (double) PHASES;
                double sum = 0;
                for (int k = 0; k < TAPS; k++) {
                    double d = (k - (HALF - 1)) - frac;   // sample offset from centre
                    double sinc = Math.abs(d) < 1e-9 ? cutoff
                            : Math.sin(Math.PI * cutoff * d) / (Math.PI * d);
                    double w = 0.5 - 0.5 * Math.cos(Math.PI * (d / HALF + 1));
                    double v = sinc * w;
                    table[phase * TAPS + k] = (float) v;
                    sum += v;
                }
                for (int k = 0; k < TAPS; k++)
                    table[phase * TAPS + k] = (float) (table[phase * TAPS + k] / sum);
            }
        }

        long inCount() { return inCount; }
        int outCount() { return outLen; }

        /** Push mono float samples in [-1, 1]. */
        void push(float[] mono, int n) {
            if (n <= 0) return;
            inCount += n;
            if (passthrough) { appendOut(mono, 0, n); return; }
            if (pTail + n > pend.length) {
                int live = pTail - pHead;
                if (live + n <= pend.length) {
                    System.arraycopy(pend, pHead, pend, 0, live);
                } else {
                    float[] bigger = new float[Math.max(pend.length * 2, live + n)];
                    System.arraycopy(pend, pHead, bigger, 0, live);
                    pend = bigger;
                }
                pHead = 0; pTail = live;
            }
            System.arraycopy(mono, 0, pend, pTail, n);
            pTail += n;
            emit(false);
        }

        /** Push interleaved s16, mixed to mono. n = total samples (frames * ch). */
        void pushShorts(short[] s, int n, int ch) {
            int frames = n / Math.max(1, ch);
            if (monoTmp.length < frames) monoTmp = new float[frames];
            float inv = 1f / (32768f * Math.max(1, ch));
            for (int i = 0; i < frames; i++) {
                int acc = 0;
                for (int k = 0; k < ch; k++) acc += s[i * ch + k];
                monoTmp[i] = acc * inv;
            }
            push(monoTmp, frames);
        }

        private void appendOut(float[] src, int off, int n) {
            if (outLen + n > out.length) {
                float[] bigger = new float[Math.max(out.length * 2, outLen + n)];
                System.arraycopy(out, 0, bigger, 0, outLen);
                out = bigger;
            }
            System.arraycopy(src, off, out, outLen, n);
            outLen += n;
        }

        private void appendOut(float v) {
            if (outLen == out.length) {
                float[] bigger = new float[out.length * 2];
                System.arraycopy(out, 0, bigger, 0, outLen);
                out = bigger;
            }
            out[outLen++] = v;
        }

        private void emit(boolean flush) {
            while (true) {
                long ci = (long) Math.floor(nextPos);
                if (flush) { if (nextPos >= inCount) break; }
                else if (ci + HALF > inCount - 1) break;   // window not fully here yet
                double frac = nextPos - ci;
                int phase = (int) Math.round(frac * PHASES);
                if (phase == PHASES) { phase = 0; ci++; }
                long startIdx = ci - HALF + 1;
                int off = (int) (startIdx - base) + pHead;
                int tOff = phase * TAPS;
                float s = 0;
                if (startIdx >= 0 && ci + HALF < inCount) {
                    for (int k = 0; k < TAPS; k++) s += pend[off + k] * table[tOff + k];
                } else {
                    // song edges: renormalise over the taps that exist,
                    // exactly like the old whole-song resampler did
                    float wsum = 0;
                    for (int k = 0; k < TAPS; k++) {
                        long idx = startIdx + k;
                        if (idx < 0 || idx >= inCount) continue;
                        float w = table[tOff + k];
                        s += pend[off + k] * w;
                        wsum += w;
                    }
                    s = wsum != 0 ? s / wsum : 0;
                }
                appendOut(s);
                nextPos += step;
            }
            // drop input no future window can touch
            long keepFrom = (long) Math.floor(nextPos) - HALF + 1;
            if (keepFrom > base) {
                int drop = (int) Math.min(pTail - pHead, keepFrom - base);
                pHead += drop;
                base += drop;
                if (pHead == pTail) { pHead = 0; pTail = 0; }
            }
        }

        /** Flush the tail and return mono 22050 Hz s16. */
        short[] finish() {
            if (!passthrough) emit(true);
            short[] pcm = new short[outLen];
            for (int i = 0; i < outLen; i++)
                pcm[i] = (short) Math.max(-32768,
                        Math.min(32767, Math.round(out[i] * 32767f)));
            return pcm;
        }

        float[] finishFloat() {
            if (!passthrough) emit(true);
            float[] r = new float[outLen];
            System.arraycopy(out, 0, r, 0, outLen);
            return r;
        }
    }

    /** Windowed-sinc resample mono audio to RATE (22050) from any input rate. */
    static float[] resampleToRate(float[] x, int fromRate) {
        if (fromRate == RATE) return x;
        Resampler r = new Resampler(fromRate);
        r.push(x, x.length);
        return r.finishFloat();
    }

    /**
     * 295: analysis time budgets in ms, scaled by song length and split
     * into an absolute cap plus a no-progress (stall) limit per stage:
     * {total, fetchAbs, fetchStall, decodeAbs, decodeStall, modelStall}.
     * Nova picked BTC explicitly, so a stage that is visibly progressing
     * is never cut by a small fixed budget (the 290 fixed 30 s decode cap
     * killed Teardrop at 32% on his phone, then fell back to AI); only a
     * stage that stops progressing, or exceeds a generous duration-scaled
     * cap, is a genuine failure. durSec <= 0 (unknown) uses 240 s.
     */
    static long[] budgetsMs(int durSec) {
        int dur = durSec > 0 ? durSec : 240;
        if (dur < 30) dur = 30;
        if (dur > 720) dur = 720;
        long total = dur * 1500L + 120000L;
        if (total < 360000L) total = 360000L;
        if (total > 900000L) total = 900000L;
        return new long[]{ total, 180000L, 90000L,
                60000L + dur * 500L, 30000L, 90000L };
    }

    // =================================================================== decoding segments
    static final class Seg {
        long startMs, endMs;
        int idx;          // 0..169
        float conf;       // mean softmax probability of idx over the segment
    }

    /**
     * Frame logits [frames * 170] -> chord segments. Logits are smoothed
     * with a centred 9-frame moving average (~0.84 s, the same order of
     * post-smoothing other BTC ports use; upstream test.py argmaxes raw and
     * flickers), argmaxed, merged, and segments shorter than 350 ms are
     * absorbed into their longer neighbour. X (unknown) is treated as N.
     */
    static List<Seg> segments(float[] logits, int frames) {
        List<Seg> out = new ArrayList<Seg>();
        if (logits == null || frames <= 0) return out;
        int[] label = new int[frames];
        float[] prob = new float[frames];
        float[] sm = new float[NCHORD];
        for (int t = 0; t < frames; t++) {
            java.util.Arrays.fill(sm, 0f);
            int a = Math.max(0, t - 4), b = Math.min(frames - 1, t + 4);
            for (int u = a; u <= b; u++)
                for (int k = 0; k < NCHORD; k++) sm[k] += logits[u * NCHORD + k];
            int best = 0;
            float mx = sm[0];
            for (int k = 1; k < NCHORD; k++) if (sm[k] > mx) { mx = sm[k]; best = k; }
            double den = 0;
            for (int k = 0; k < NCHORD; k++) den += Math.exp(sm[k] - mx);
            label[t] = best == 168 ? 169 : best;
            prob[t] = (float) (1.0 / den);
        }
        // merge equal neighbours
        List<int[]> runs = new ArrayList<int[]>();   // {startFrame, endFrameExcl, idx}
        List<Float> confs = new ArrayList<Float>();
        for (int t = 0; t < frames; t++) {
            if (!runs.isEmpty() && runs.get(runs.size() - 1)[2] == label[t]) {
                runs.get(runs.size() - 1)[1] = t + 1;
                confs.set(confs.size() - 1, confs.get(confs.size() - 1) + prob[t]);
            } else {
                runs.add(new int[]{t, t + 1, label[t]});
                confs.add(prob[t]);
            }
        }
        // absorb flicker runs (< 4 frames ~ 370 ms) into the longer neighbour
        boolean changed = true;
        while (changed && runs.size() > 1) {
            changed = false;
            for (int i = 0; i < runs.size(); i++) {
                int len = runs.get(i)[1] - runs.get(i)[0];
                if (len >= 4) continue;
                int into = i == 0 ? 1 : i == runs.size() - 1 ? i - 1
                        : (runs.get(i - 1)[1] - runs.get(i - 1)[0]
                           >= runs.get(i + 1)[1] - runs.get(i + 1)[0] ? i - 1 : i + 1);
                runs.get(into)[0] = Math.min(runs.get(into)[0], runs.get(i)[0]);
                runs.get(into)[1] = Math.max(runs.get(into)[1], runs.get(i)[1]);
                confs.set(into, confs.get(into) + confs.get(i));
                runs.remove(i);
                confs.remove(i);
                changed = true;
                break;
            }
        }
        // re-merge after absorption
        for (int i = 0; i < runs.size(); i++) {
            int[] r = runs.get(i);
            if (!out.isEmpty() && out.get(out.size() - 1).idx == r[2]) {
                Seg s = out.get(out.size() - 1);
                float wOld = (s.endMs - s.startMs), wNew = (r[1] - r[0]) * (float) FRAME_MS;
                s.conf = (s.conf * wOld + (confs.get(i) / (r[1] - r[0])) * wNew) / (wOld + wNew);
                s.endMs = Math.round(r[1] * FRAME_MS);
            } else {
                Seg s = new Seg();
                s.startMs = Math.round(r[0] * FRAME_MS);
                s.endMs = Math.round(r[1] * FRAME_MS);
                s.idx = r[2];
                s.conf = confs.get(i) / (r[1] - r[0]);
                out.add(s);
            }
        }
        return out;
    }

    /** Segment sounding at ms, or null. */
    static Seg at(List<Seg> segs, long ms) {
        if (segs == null) return null;
        for (Seg s : segs) if (ms >= s.startMs && ms < s.endMs) return s;
        return segs.isEmpty() ? null : ms < segs.get(0).startMs ? segs.get(0) : segs.get(segs.size() - 1);
    }

    /**
     * Estimated key from duration-weighted chord tones (Krumhansl-Schmuckler
     * via Nv259BeatPure). Returns {rootPc, minor?1:0, conf*1000} or null when
     * there is too little chord material to claim a key.
     */
    static int[] estimateKey(List<Seg> segs) {
        double[] chroma = new double[12];
        long total = 0;
        if (segs != null) for (Seg s : segs) {
            if (!isChord(s.idx)) continue;
            long d = s.endMs - s.startMs;
            total += d;
            for (int pc : QUALITY_PCS[qualityOf(s.idx)])
                chroma[(rootOf(s.idx) + pc) % 12] += d * (pc == 0 ? 1.5 : 1.0);
        }
        if (total < 8000) return null;
        Nv259BeatPure.Key k = Nv259BeatPure.keyOf(chroma);
        if (k.root < 0) return null;
        return new int[]{k.root, k.minor ? 1 : 0, Math.round(k.conf * 1000)};
    }

    /** Flat spelling when the key signature is flat-side (Bbm not A#m). */
    static boolean preferFlats(int[] key) {
        if (key == null) return false;
        Nv259BeatPure.Key k = new Nv259BeatPure.Key();
        k.root = key[0];
        k.minor = key[1] == 1;
        return k.sig() < 0;
    }

    static String keyName(int[] key, boolean flats) {
        if (key == null) return "?";
        return (flats ? ROOT_FLAT : ROOT)[key[0]] + (key[1] == 1 ? "m" : "");
    }

    // =================================================================== sheet building
    /**
     * Build a chord Sheet from BTC segments + synced lyric line times.
     * lineStarts/lineEnds are ms per lyric line (same order as texts);
     * wordCounts = words per line. The chord sounding at a line start is
     * placed on word 0; chord changes inside a line are placed on the word
     * proportional to their time inside the line. N/X spans place nothing
     * (fill() later carries the previous chord, paler). Intro = distinct
     * consecutive chords before the first lyric line. prog = the most
     * common consecutive 4-chord cycle by total duration (display only).
     * Returns null when fewer than half the lines got a real chord — the
     * caller then honestly falls back to the web/AI path.
     */
    static Nv160ChordPure.Sheet sheet(List<Seg> segs, long[] lineStarts, long[] lineEnds,
                                      int[] wordCounts) {
        if (segs == null || segs.isEmpty() || lineStarts == null || lineStarts.length == 0)
            return null;
        int[] key = estimateKey(segs);
        boolean flats = preferFlats(key);
        Nv160ChordPure.Sheet sh = new Nv160ChordPure.Sheet();
        sh.key = keyName(key, flats);
        sh.refNote = "btc";
        long firstLine = lineStarts[0];
        String lastIntro = null;
        for (Seg s : segs) {
            if (s.startMs >= firstLine) break;
            if (!isChord(s.idx)) continue;
            String d = display(s.idx, flats);
            if (!d.equals(lastIntro)) { sh.intro.add(d); lastIntro = d; }
        }
        int placed = 0;
        for (int i = 0; i < lineStarts.length; i++) {
            long ls = lineStarts[i];
            long le = lineEnds != null && i < lineEnds.length && lineEnds[i] > ls
                    ? lineEnds[i] : ls + 3000;
            int wc = wordCounts != null && i < wordCounts.length ? Math.max(1, wordCounts[i]) : 1;
            List<Nv160ChordPure.Place> places = new ArrayList<Nv160ChordPure.Place>();
            Seg first = at(segs, ls + 120);
            String last = null;
            if (first != null && isChord(first.idx)) {
                last = display(first.idx, flats);
                places.add(new Nv160ChordPure.Place(last, 0));
            }
            for (Seg s : segs) {
                if (s.startMs <= ls + 250 || s.startMs >= le - 150) continue;
                if (!isChord(s.idx)) continue;
                String d = display(s.idx, flats);
                if (d.equals(last)) continue;
                int word = (int) Math.round((s.startMs - ls) * (double) wc / (le - ls));
                word = Math.max(1, Math.min(wc - 1, word));
                if (!places.isEmpty() && places.get(places.size() - 1).word >= word) continue;
                places.add(new Nv160ChordPure.Place(d, word));
                last = d;
            }
            if (!places.isEmpty()) { sh.lines.put(i, places); placed++; }
        }
        if (placed * 2 < lineStarts.length) return null;
        // main progression: longest-duration run of 4 distinct consecutive chords
        List<String> seq = new ArrayList<String>();
        List<Long> dur = new ArrayList<Long>();
        for (Seg s : segs) {
            if (!isChord(s.idx)) continue;
            String d = display(s.idx, flats);
            if (!seq.isEmpty() && seq.get(seq.size() - 1).equals(d))
                dur.set(dur.size() - 1, dur.get(dur.size() - 1) + (s.endMs - s.startMs));
            else { seq.add(d); dur.add(s.endMs - s.startMs); }
        }
        int bestAt = -1;
        long bestScore = -1;
        for (int i = 0; i + 3 < seq.size(); i++) {
            long score = dur.get(i) + dur.get(i + 1) + dur.get(i + 2) + dur.get(i + 3);
            if (score > bestScore) { bestScore = score; bestAt = i; }
        }
        if (bestAt >= 0) for (int i = bestAt; i < bestAt + 4; i++) sh.prog.add(seq.get(i));
        else sh.prog.addAll(seq.size() > 8 ? seq.subList(0, 8) : seq);
        return sh;
    }

    /** Mean confidence over chord segments, 0..1 (UI honesty label). */
    static float meanConf(List<Seg> segs) {
        double w = 0, s = 0;
        if (segs != null) for (Seg g : segs) {
            if (!isChord(g.idx)) continue;
            double d = g.endMs - g.startMs;
            w += d;
            s += d * g.conf;
        }
        return w <= 0 ? 0f : (float) (s / w);
    }
}
