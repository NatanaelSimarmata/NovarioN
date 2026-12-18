package com.novarion.app.nv;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

/**
 * NovarioN 259: Beat This! inference, runs ONLY in the ":nvai" process (called by
 * Nv131AiSvc beat mode) so a native crash / OOM can never take the player down.
 * Reuses the downloadable AI pack's ONNX Runtime: the engine jar (which carries
 * the ai.onnxruntime Java classes) is loaded with a DexClassLoader exactly like
 * the separation engines, and ORT is driven reflectively — the APK itself gains
 * no runtime, no model and no size. Mel front-end + peak picking + grid + key
 * DSP are Nv259BeatPure (in the APK, host-tested).
 *
 * In : mono 22050 Hz s16 PCM (short[]), startMs = media time of sample 0.
 * Out: text file "bpm=..;b0=..;per=..;d0=..;conf=..;beats=..;downs=..;kroot=..;kmin=..;kconf=.."
 * with beat0/down0 already shifted to media time.
 */
public final class Nv259BeatEng {
    private Nv259BeatEng() {}

    // Shared with Nv131AiSvc: the ONNX Runtime JNI library can bind to only one
    // class loader per process, so beat analysis and vocal separation must load
    // the engine jar through the very same DexClassLoader when they overlap.
    static final java.util.HashMap<String, ClassLoader> LOADERS = Nv131AiSvc.LOADERS;

    public static void run(String jar, String libs, String model, short[] pcm, long startMs,
                           int threads, Nv131Ai.Prog prog, File stop, File out) throws Exception {
        float[] x = new float[pcm.length];
        for (int i = 0; i < pcm.length; i++) x[i] = pcm[i] / 32768f;
        double[] chroma = new double[12];
        float[] mel = Nv259BeatPure.mel(x, chroma);
        x = null;
        int frames = mel.length / Nv259BeatPure.NMEL;
        if (frames < 250) throw new Exception("too short: " + frames + " frames");   // < 5 s: no honest grid
        if (prog != null) prog.at(1, 10);

        File jf = new File(jar);
        jf.setReadOnly();   // Android 14+: dynamically loaded code must not be writable
        ClassLoader cl;
        synchronized (LOADERS) {
            cl = LOADERS.get(jar);
            if (cl == null) {
                cl = new dalvik.system.DexClassLoader(jar, null, libs, Nv259BeatEng.class.getClassLoader());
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

        float[] beatLogits = new float[frames], downLogits = new float[frames];
        float[] cnt = new float[frames];
        try {
            int chunks = 0;
            for (int st = 0; st < frames; st += Nv259BeatPure.CHUNK - Nv259BeatPure.OVERLAP) chunks++;
            int ci = 0;
            for (int st = 0; st < frames; st += Nv259BeatPure.CHUNK - Nv259BeatPure.OVERLAP, ci++) {
                if (stop != null && stop.exists()) throw new InterruptedException("cancel");
                int len = Math.min(Nv259BeatPure.CHUNK, frames - st);
                if (len < 50 && ci > 0) break;
                FloatBuffer inB = ByteBuffer.allocateDirect(4 * len * Nv259BeatPure.NMEL)
                        .order(ByteOrder.nativeOrder()).asFloatBuffer();
                inB.put(mel, st * Nv259BeatPure.NMEL, len * Nv259BeatPure.NMEL);
                inB.rewind();
                Object inT = createTensor.invoke(null, env, inB, new long[]{1, len, Nv259BeatPure.NMEL});
                Object result = null;
                try {
                    Map<String, Object> ins = new HashMap<String, Object>();
                    ins.put("mel", inT);
                    result = runM.invoke(sess, ins);
                    Method getM = result.getClass().getMethod("get", int.class);
                    Object bv = getM.invoke(result, 0), dv = getM.invoke(result, 1);
                    float[][] bl = (float[][]) bv.getClass().getMethod("getValue").invoke(bv);
                    float[][] dl = (float[][]) dv.getClass().getMethod("getValue").invoke(dv);
                    int a = st == 0 ? 0 : Nv259BeatPure.EDGE;
                    int b = st + len >= frames ? len : len - Nv259BeatPure.EDGE;
                    for (int i = a; i < b; i++) {
                        beatLogits[st + i] += bl[0][i];
                        downLogits[st + i] += dl[0][i];
                        cnt[st + i] += 1f;
                    }
                } finally {
                    if (result != null) try { result.getClass().getMethod("close").invoke(result); } catch (Throwable ignored) {}
                    try { tensorClose.invoke(inT); } catch (Throwable ignored) {}
                }
                if (prog != null) prog.at(1 + ci * 8 / Math.max(1, chunks), 10);
            }
        } finally {
            try { closeM.invoke(sess); } catch (Throwable ignored) {}
            try { optC.getMethod("close").invoke(opts); } catch (Throwable ignored) {}
        }
        for (int i = 0; i < frames; i++) if (cnt[i] > 0) { beatLogits[i] /= cnt[i]; downLogits[i] /= cnt[i]; }

        float[] beats = Nv259BeatPure.peaks(beatLogits);
        float[] downs = Nv259BeatPure.peaks(downLogits);
        Nv259BeatPure.Grid g = Nv259BeatPure.grid(beats, downs);
        Nv259BeatPure.Key key = Nv259BeatPure.keyOf(chroma);
        if (!g.ok()) throw new Exception("no beat grid: beats=" + beats.length);
        String s = "bpm=" + g.bpm + ";b0=" + (g.beat0Ms + startMs) + ";per=" + g.periodMs
                + ";d0=" + (g.down0Ms + startMs) + ";conf=" + g.conf
                + ";beats=" + g.beats + ";downs=" + g.downs
                + ";kroot=" + key.root + ";kmin=" + (key.minor ? 1 : 0) + ";kconf=" + key.conf;
        Nv131Ai.writeText(out, s);
        if (prog != null) prog.at(10, 10);
    }
}
