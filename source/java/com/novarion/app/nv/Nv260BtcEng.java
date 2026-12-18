package com.novarion.app.nv;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NovarioN 260: BTC chord inference, runs ONLY in the ":nvai" process
 * (Nv131AiSvc mode "btc") so a native crash / OOM can never take the player
 * down. Same reflective ONNX Runtime loading as Nv259BeatEng (shared
 * classloader with the separation/beat engines).
 *
 * In : mono 22050 Hz s16 PCM of the whole song (cap enforced by the client).
 * Model contract (our export of btc_model_large_voca.pt): input "features"
 * float32 [batch, 108, 144] raw log-CQT (checkpoint mean/std normalisation
 * baked into the graph), output "logits" float32 [batch, 108, 170].
 * Out: text lines "startMs endMs idx conf" per chord segment
 * (Nv260BtcPure.segments), idx 169 = no chord.
 */
public final class Nv260BtcEng {
    private Nv260BtcEng() {}

    static final java.util.HashMap<String, ClassLoader> LOADERS = Nv131AiSvc.LOADERS;
    static final int BATCH = 8;   // 8 windows = 864 frames ~ 80 s per model call

    public static void run(String jar, String libs, String model, short[] pcm,
                           int threads, Nv131Ai.Prog prog, File stop, File out) throws Exception {
        // 295: Nova explicitly asked for this analysis; the service
        // thread starts at background priority, raise it for BTC.
        try { android.os.Process.setThreadPriority(
                android.os.Process.THREAD_PRIORITY_DEFAULT); }
        catch (Throwable ignored) {}
        float[] x = new float[pcm.length];
        for (int i = 0; i < pcm.length; i++) x[i] = pcm[i] / 32768f;
        // 295: real progress out of 100 -- CQT per finished bin (1..50,
        // parallel across bins), session load 55, inference batches
        // 55..98. Before this CQT was one silent block between 10% and
        // 30%, indistinguishable from a hung process.
        if (prog != null) prog.at(1, 100);
        final Nv131Ai.Prog fprog = prog;
        final int[] lastSent = { 1 };
        float[] feat = Nv260BtcPure.logCqt(x, new Nv260BtcPure.CqtProg() {
            public void at(int doneBins, int totalBins) {
                // called from CQT worker threads: forward monotonically,
                // one writer at a time (the progress file is not atomic)
                int v = 1 + doneBins * 49 / Math.max(1, totalBins);
                synchronized (lastSent) {
                    if (fprog != null && v > lastSent[0]) {
                        lastSent[0] = v;
                        fprog.at(v, 100);
                    }
                }
            }
        }, Math.max(1, threads));
        x = null;
        int frames = feat.length / Nv260BtcPure.NBINS;
        if (frames < 108) throw new Exception("too short: " + frames + " frames");
        if (stop != null && stop.exists()) throw new InterruptedException("cancel");
        if (prog != null) prog.at(52, 100);

        File jf = new File(jar);
        jf.setReadOnly();   // Android 14+: dynamically loaded code must not be writable
        ClassLoader cl;
        synchronized (LOADERS) {
            cl = LOADERS.get(jar);
            if (cl == null) {
                cl = new dalvik.system.DexClassLoader(jar, null, libs, Nv260BtcEng.class.getClassLoader());
                LOADERS.put(jar, cl);
            }
        }
        Class<?> envC = cl.loadClass("ai.onnxruntime.OrtEnvironment");
        Class<?> sessC = cl.loadClass("ai.onnxruntime.OrtSession");
        Class<?> optC = cl.loadClass("ai.onnxruntime.OrtSession$SessionOptions");
        Class<?> tensorC = cl.loadClass("ai.onnxruntime.OnnxTensor");
        Object env = envC.getMethod("getEnvironment").invoke(null);
        Object opts = optC.getDeclaredConstructor().newInstance();
        optC.getMethod("setIntraOpNumThreads", int.class).invoke(opts, Math.max(1, threads));
        Object sess = envC.getMethod("createSession", String.class, optC).invoke(env, model, opts);
        Method createTensor = tensorC.getMethod("createTensor", envC, FloatBuffer.class, long[].class);
        Method runM = sessC.getMethod("run", Map.class);
        Method closeM = sessC.getMethod("close");
        Method tensorClose = tensorC.getMethod("close");

        if (prog != null) prog.at(55, 100);
        int windows = (frames + Nv260BtcPure.TIMESTEP - 1) / Nv260BtcPure.TIMESTEP;
        float[] logits = new float[frames * Nv260BtcPure.NCHORD];
        try {
            for (int w0 = 0; w0 < windows; w0 += BATCH) {
                if (stop != null && stop.exists()) throw new InterruptedException("cancel");
                int bw = Math.min(BATCH, windows - w0);
                int inLen = bw * Nv260BtcPure.TIMESTEP * Nv260BtcPure.NBINS;
                FloatBuffer inB = ByteBuffer.allocateDirect(4 * inLen)
                        .order(ByteOrder.nativeOrder()).asFloatBuffer();
                for (int w = 0; w < bw; w++) {
                    int f0 = (w0 + w) * Nv260BtcPure.TIMESTEP;
                    int have = Math.min(Nv260BtcPure.TIMESTEP, frames - f0);
                    inB.put(feat, f0 * Nv260BtcPure.NBINS, have * Nv260BtcPure.NBINS);
                    // tail window: repeat the last real frame instead of zeros
                    // (upstream zero-pads after normalisation; repeating the
                    // last frame is the closest equivalent before it)
                    for (int p = have; p < Nv260BtcPure.TIMESTEP; p++)
                        inB.put(feat, (frames - 1) * Nv260BtcPure.NBINS, Nv260BtcPure.NBINS);
                }
                inB.rewind();
                Object inT = createTensor.invoke(null, env, inB,
                        new long[]{bw, Nv260BtcPure.TIMESTEP, Nv260BtcPure.NBINS});
                Object result = null;
                try {
                    Map<String, Object> ins = new HashMap<String, Object>();
                    ins.put("features", inT);
                    result = runM.invoke(sess, ins);
                    Method getM = result.getClass().getMethod("get", int.class);
                    Object lv = getM.invoke(result, 0);
                    float[][][] lo = (float[][][]) lv.getClass().getMethod("getValue").invoke(lv);
                    for (int w = 0; w < bw; w++) {
                        int f0 = (w0 + w) * Nv260BtcPure.TIMESTEP;
                        int have = Math.min(Nv260BtcPure.TIMESTEP, frames - f0);
                        for (int t = 0; t < have; t++)
                            System.arraycopy(lo[w][t], 0, logits,
                                    (f0 + t) * Nv260BtcPure.NCHORD, Nv260BtcPure.NCHORD);
                    }
                } finally {
                    if (result != null) try { result.getClass().getMethod("close").invoke(result); } catch (Throwable ignored) {}
                    try { tensorClose.invoke(inT); } catch (Throwable ignored) {}
                }
                if (prog != null) prog.at(55 + (w0 + bw) * 43 / Math.max(1, windows), 100);
            }
        } finally {
            try { closeM.invoke(sess); } catch (Throwable ignored) {}
            try { optC.getMethod("close").invoke(opts); } catch (Throwable ignored) {}
        }

        List<Nv260BtcPure.Seg> segs = Nv260BtcPure.segments(logits, frames);
        StringBuilder b = new StringBuilder();
        for (Nv260BtcPure.Seg s : segs)
            b.append(s.startMs).append(' ').append(s.endMs).append(' ')
             .append(s.idx).append(' ').append(s.conf).append('\n');
        Nv131Ai.writeText(out, b.toString());
        if (prog != null) prog.at(100, 100);
    }
}
