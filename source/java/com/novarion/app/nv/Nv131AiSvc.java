package com.novarion.app.nv;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.os.Process;
import android.util.Log;

import java.io.File;
import java.io.InputStream;

/**
 * NovarioN 1.22 vc31 task 1: runs the AI vocal separation in its own process (android:process=":nvai"), so a native crash or an
 * out-of-memory there can never take NovarioN down — the editor just sees no result and falls back (Nv131Ai).
 * Protocol is plain files: in (.nvraw), out (.nvraw, written as .tmp then renamed), out.p = "done/total", out.x = cancel, out.err.
 */
public class Nv131AiSvc extends Service {
    static final String TAG = "Nv131AiSvc";
    static final java.util.concurrent.atomic.AtomicInteger JOBS = new java.util.concurrent.atomic.AtomicInteger();

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent it, int flags, final int startId) {
        final String in = it == null ? null : it.getStringExtra("in"), out = it == null ? null : it.getStringExtra("out");
        if (in == null || out == null) { stopSelf(startId); return START_NOT_STICKY; }
        JOBS.incrementAndGet();
        new Thread(new Runnable() { public void run() {
            try { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND); } catch (Throwable ignored) {}
            final File o = new File(out), prog = new File(out + ".p"), stop = new File(out + ".x"), tmp = new File(out + ".tmp");
            try {
                if (!inAiProc()) throw new Exception("not in the :nvai process");   // never run the model inside NovarioN itself
                Nv131Ai.writeText(prog, "0/1");
                // 260 BTC chord model pack: chord segments from the whole song
                // (Nv260BtcEng). in = mono 22050 Hz s16, plan = {jar, libs, model},
                // out = "startMs endMs idx conf" lines.
                if ("btc".equals(it.getStringExtra("mode"))) {
                    String pj = Nv131Ai.readFull(new File(it.getStringExtra("plan")));
                    org.json.JSONObject po = new org.json.JSONObject(pj);
                    short[] mono = Nv131Ai.readAll(new File(in));
                    int th = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1));
                    Nv260BtcEng.run(po.getString("jar"), po.getString("libs"), po.getString("model"),
                            mono, th,
                            new Nv131Ai.Prog() {
                                public void at(int d, int t) { Nv131Ai.writeText(prog, d + "/" + t); }
                                public boolean cancelled() { return stop.exists(); }
                            }, stop, tmp);
                    if (stop.exists()) throw new Exception("cancelled");
                    if (!tmp.renameTo(o)) throw new Exception("rename");
                    return;
                }
                // 259 Smart AutoMix model pack: beat/downbeat + key analysis (Nv259BeatEng).
                // in = mono 22050 Hz s16, plan = {jar, libs, model, startMs}, out = result text.
                if ("beat".equals(it.getStringExtra("mode"))) {
                    String pj = Nv131Ai.readFull(new File(it.getStringExtra("plan")));
                    org.json.JSONObject po = new org.json.JSONObject(pj);
                    short[] mono = Nv131Ai.readAll(new File(in));
                    int th = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1));
                    Nv259BeatEng.run(po.getString("jar"), po.getString("libs"), po.getString("model"),
                            mono, po.optLong("startMs", 0), th,
                            new Nv131Ai.Prog() {
                                public void at(int d, int t) { Nv131Ai.writeText(prog, d + "/" + t); }
                                public boolean cancelled() { return stop.exists(); }
                            }, stop, tmp);
                    if (stop.exists()) throw new Exception("cancelled");
                    if (!tmp.renameTo(o)) throw new Exception("rename");
                    return;
                }
                short[] pcm = Nv131Ai.readAll(new File(in));
                int th = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1));
                // 1.01 vc38 task 7: plan from Nv138Ai (one model, or several + ensemble); old vc32 intents without a plan = pack-1 SCNet
                String planPath = it.getStringExtra("plan");
                String pj = planPath == null ? null : Nv131Ai.readFull(new File(planPath));
                if (pj == null) {
                    File pk = Nv132Pack.dir(Nv131AiSvc.this);
                    if (!Nv132Pack.ready1(Nv131AiSvc.this)) throw new Exception("AI pack missing");
                    runOne("v1", new File(pk, Nv132Pack.ENGINE).getPath(), pk.getPath(), new File(pk, Nv132Pack.MODEL).getPath(), null, pcm, th, prog, stop, 0, 1, tmp);
                } else {
                    org.json.JSONObject po = new org.json.JSONObject(pj);
                    org.json.JSONArray jobs = po.getJSONArray("jobs");
                    int n = jobs.length();
                    if (n == 1) {
                        org.json.JSONObject j = jobs.getJSONObject(0);
                        runOne(j.getString("eng"), j.getString("jar"), po.getString("libs"), j.getString("model"), j.optJSONObject("params"), pcm, th, prog, stop, 0, 1, tmp);
                    } else {
                        File[] parts = new File[n];
                        try {
                            for (int k = 0; k < n; k++) {
                                org.json.JSONObject j = jobs.getJSONObject(k);
                                parts[k] = new File(out + ".m" + k);
                                runOne(j.getString("eng"), j.getString("jar"), po.getString("libs"), j.getString("model"), j.optJSONObject("params"), pcm, th, prog, stop, k, n + 1, parts[k]);
                                if (stop.exists()) throw new Exception("cancelled");
                                System.gc();
                            }
                            final int nn = n;
                            Nv138Mix.mix(parts, po.optString("ens", "avg"), pcm.length / 2, tmp, new Nv131Ai.Prog() {
                                public void at(int d, int t) { Nv131Ai.writeText(prog, (nn * 1000 + d * 1000 / Math.max(1, t)) + "/" + ((nn + 1) * 1000)); }
                                public boolean cancelled() { return stop.exists(); }
                            });
                        } finally { for (File x : parts) if (x != null) x.delete(); }
                    }
                }
                pcm = null;
                if (stop.exists()) throw new Exception("cancelled");
                if (!tmp.renameTo(o)) throw new Exception("rename");
            } catch (Throwable e) {
                if (e instanceof java.lang.reflect.InvocationTargetException && e.getCause() != null) e = e.getCause();
                Log.w(TAG, "separation failed", e);
                Nv131Ai.writeText(new File(out + ".err"), String.valueOf(e));
                tmp.delete();
            } finally {
                stopSelf(startId);
                // free the model memory: this process only ever runs the separation
                if (JOBS.decrementAndGet() == 0) { try { Thread.sleep(300); } catch (Throwable ignored) {} if (JOBS.get() == 0 && inAiProc()) Process.killProcess(Process.myPid()); }
            }
        }}, "nv131-ai").start();
        return START_NOT_STICKY;
    }

    static final java.util.HashMap<String, ClassLoader> LOADERS = new java.util.HashMap<String, ClassLoader>();

    /** Loads one engine jar (pack-1 "v1" = Nv132Eng, pack-2 "v2" = Nv138Eng) and runs one model; progress mapped into part k of n. */
    static void runOne(String eng, String jar, String libs, String model, org.json.JSONObject params, short[] pcm, int th,
                       final File prog, final File stop, final int k, final int n, File dst) throws Exception {
        File jf = new File(jar);
        jf.setReadOnly();   // Android 14+: dynamically loaded code must not be writable
        // one loader per jar: the ONNX Runtime JNI library can be bound to only one class loader per process
        ClassLoader cl;
        synchronized (LOADERS) {
            cl = LOADERS.get(jar);
            if (cl == null) { cl = new dalvik.system.DexClassLoader(jar, null, libs, Nv131AiSvc.class.getClassLoader()); LOADERS.put(jar, cl); }
        }
        Nv131Ai.Prog pg = new Nv131Ai.Prog() {
            public void at(int d, int t) { Nv131Ai.writeText(prog, (k * 1000 + d * 1000 / Math.max(1, t)) + "/" + (n * 1000)); }
            public boolean cancelled() { return stop.exists(); }
        };
        if ("v1".equals(eng)) {
            java.lang.reflect.Method m = cl.loadClass("com.novarion.app.nv.Nv132Eng")
                    .getMethod("run", String.class, short[].class, int.class, Nv131Ai.Prog.class, File.class);
            m.invoke(null, model, pcm, th, pg, dst);
        } else {
            java.util.HashMap<String, String> p = new java.util.HashMap<String, String>();
            if (params != null) for (java.util.Iterator<String> it = params.keys(); it.hasNext(); ) { String key = it.next(); p.put(key, String.valueOf(params.get(key))); }
            java.lang.reflect.Method m = cl.loadClass("com.novarion.app.nv.Nv138Eng")
                    .getMethod("run", String.class, java.util.Map.class, short[].class, int.class, Nv131Ai.Prog.class, File.class);
            m.invoke(null, model, p, pcm, th, pg, dst);
        }
    }

    /** True only in the separate ":nvai" process. */
    static boolean inAiProc() {
        try {
            byte[] b = new byte[256];
            java.io.FileInputStream f = new java.io.FileInputStream("/proc/self/cmdline");
            int n; try { n = f.read(b); } finally { f.close(); }
            int e = 0; while (e < n && b[e] != 0) e++;
            return new String(b, 0, e, "UTF-8").endsWith(":nvai");
        } catch (Throwable t) { return false; }
    }

    byte[] assetUnused(String name) throws Exception {
        InputStream is = getAssets().open(name);
        try {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(21 << 20);
            byte[] b = new byte[1 << 16]; int n;
            while ((n = is.read(b)) > 0) bo.write(b, 0, n);
            return bo.toByteArray();
        } finally { is.close(); }
    }
}
