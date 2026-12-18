package com.novarion.app.nv;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN 1.22 vc31 task 1 (main process side; vc32: engine + model come from the downloadable AI pack, Nv132Pack): decode the song, hand it to Nv131AiSvc (":nvai" process), wait for the
 * instrumental. Any failure / timeout / process death / cancel -> null, and the caller falls back to the old centre cancellation.
 * Results are cached per song file, so a second card / reopening the editor is instant.
 */
public final class Nv131Ai {
    static final String TAG = "Nv131Ai", EXT = ".nvraw";
    static final int RATE = 44100;
    static final long MAX_MS = 7 * 60 * 1000L;           // songs longer than 7 min: first 7 min only (memory)
    static final long STALL_MS = 150 * 1000L;            // no progress for 2.5 min -> give up
    static final Object LOCK = new Object();             // one separation at a time (memory)

    public interface Cb { void progress(int pct); }
    /** 1.22 vc32: progress / cancel contract shared with the downloadable engine (Nv132Eng, loaded from the AI pack). */
    public interface Prog { void at(int done, int total); boolean cancelled(); }

    static File dir(Context c) { File d = new File(c.getCacheDir(), "nvai"); d.mkdirs(); return d; }

    /** The instrumental of `song` as a raw file (from second 0), or null. Blocks; call off the main thread. */
    static File separateVf(Context ac, File song, int durS, Cb cb, AtomicBoolean cancel, AtomicBoolean stop) { return separateX(ac, song, durS, cb, cancel, stop, true); }
    static File separate(Context ac, File song, int durS, Cb cb, AtomicBoolean cancel, AtomicBoolean stop) { return separateX(ac, song, durS, cb, cancel, stop, false); }
    static File separateX(Context ac, File song, int durS, Cb cb, AtomicBoolean cancel, AtomicBoolean stop, boolean vf) {
        if (song == null || !song.exists()) return null;
        // 1.01 vc38 task 7: the chosen model(s) from the manifest registry (Nv138Ai); none downloaded -> old method
        final java.util.List<Nv138Ai.Model> plan = Nv138Ai.plan(ac);
        if (plan.isEmpty()) return null;
        final String pj = Nv138Ai.planJson(ac, plan, vf);
        if (pj == null) return null;
        synchronized (LOCK) {
            RUNNING.set(true);
            try { return separate0(ac, song, durS, cb, cancel, stop, pj, Nv138Ai.planKey(plan, Nv138Ai.man(ac)) + (vf ? "/vfbeta0" : "")); } finally { RUNNING.set(false); }
        }
    }

    static final AtomicBoolean RUNNING = new AtomicBoolean();
    /** 1.01 vc38: a separation is running (models must not be deleted meanwhile). */
    static boolean running() { return RUNNING.get(); }

    static File separate0(Context ac, File song, int durS, Cb cb, AtomicBoolean cancel, AtomicBoolean stop, String planJson, String planKey) {
        {
            File d = dir(ac);
            String key = Integer.toHexString((song.getName() + "/" + song.length() + "/" + planKey).hashCode());
            File out = new File(d, "acc_" + key + EXT);
            if (out.exists() && out.length() > 0) return out;
            File in = new File(d, "in_" + key + EXT), prog = new File(out + ".p"), x = new File(out + ".x"), err = new File(out + ".err");
            prog.delete(); x.delete(); err.delete(); new File(out + ".tmp").delete();
            try {
                long ms = durS > 0 ? Math.min(MAX_MS, durS * 1000L + 1500) : MAX_MS;
                short[] pcm = Nv122.seg(song, 0, ms, cancel);
                if (durS <= 0) pcm = trimTail(pcm);
                if (cancel.get() || stop.get()) return null;
                writeAll(in, pcm);
                pcm = null;
                writeText(new File(in + ".plan"), planJson);
                Intent it = new Intent(ac, Nv131AiSvc.class).putExtra("in", in.getPath()).putExtra("out", out.getPath()).putExtra("plan", in.getPath() + ".plan");
                ac.startService(it);
                long last = System.currentTimeMillis(); String lastP = "";
                while (true) {
                    if (cancel.get() || stop.get()) { writeText(x, "1"); return null; }
                    if (out.exists()) return out;
                    if (err.exists()) { Log.w(TAG, "AI failed: " + readText(err)); return null; }
                    String p = readText(prog);
                    long now = System.currentTimeMillis();
                    if (p != null && !p.equals(lastP)) { lastP = p; last = now; report(p, cb); }
                    if (now - last > STALL_MS) { Log.w(TAG, "AI stalled / process gone"); writeText(x, "1"); return null; }
                    Thread.sleep(300);
                }
            } catch (Throwable e) {
                Log.w(TAG, "separate", e);
                return null;
            } finally {
                in.delete(); new File(in + ".plan").delete(); prog.delete(); err.delete();
                if (!out.exists()) x.delete();
            }
        }
    }

    static void report(String p, Cb cb) {
        try {
            int s = p.indexOf('/');
            int d = Integer.parseInt(p.substring(0, s).trim()), t = Integer.parseInt(p.substring(s + 1).trim());
            if (cb != null && t > 0) cb.progress(Math.max(0, Math.min(99, d * 100 / t)));
        } catch (Throwable ignored) {}
    }

    static short[] trimTail(short[] s) {
        int e = s.length;
        while (e > 2 && s[e - 1] == 0 && s[e - 2] == 0) e -= 2;
        if (e == s.length) return s;
        short[] o = new short[Math.max(2, e)];
        System.arraycopy(s, 0, o, 0, o.length);
        return o;
    }

    // ------------------------------------------------------------------ raw files (44.1 kHz stereo s16 little-endian)
    static void writeAll(File f, short[] s) throws Exception {
        FileOutputStream os = new FileOutputStream(f);
        try {
            ByteBuffer b = ByteBuffer.allocate(1 << 16).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < s.length; i++) {
                b.putShort(s[i]);
                if (!b.hasRemaining()) { os.write(b.array(), 0, b.position()); b.clear(); }
            }
            if (b.position() > 0) os.write(b.array(), 0, b.position());
        } finally { os.close(); }
    }

    static short[] readAll(File f) throws Exception {
        long len = f.length();
        short[] s = new short[(int) (len / 2)];
        FileInputStream is = new FileInputStream(f);
        try {
            byte[] b = new byte[1 << 16]; int k = 0, n, carry = -1;
            while ((n = is.read(b)) > 0) {
                int i = 0;
                if (carry >= 0 && n > 0) { s[k++] = (short) ((carry & 0xff) | (b[0] << 8)); i = 1; carry = -1; }
                for (; i + 1 < n; i += 2) s[k++] = (short) ((b[i] & 0xff) | (b[i + 1] << 8));
                if (i < n) carry = b[i];
            }
        } finally { is.close(); }
        return s;
    }

    /** Same contract as Nv122.seg: exactly (toMs - fromMs) of audio, zero-padded past the end. */
    static short[] readRaw(File f, long fromMs, long toMs) throws Exception {
        long want = Math.max(0, (toMs - fromMs) * RATE / 1000L);
        short[] o = new short[(int) want * 2];
        long off = fromMs * RATE / 1000L * 4L;
        RandomAccessFile r = new RandomAccessFile(f, "r");
        try {
            long avail = Math.max(0, r.length() - off);
            int bytes = (int) Math.min(avail, (long) o.length * 2);
            if (bytes <= 0) return o;
            byte[] b = new byte[bytes];
            r.seek(off); r.readFully(b);
            for (int i = 0; i + 1 < bytes; i += 2) o[i >> 1] = (short) ((b[i] & 0xff) | (b[i + 1] << 8));
        } finally { r.close(); }
        return o;
    }

    static void writeText(File f, String s) {
        try { FileOutputStream os = new FileOutputStream(f); try { os.write(s.getBytes("UTF-8")); } finally { os.close(); } } catch (Throwable ignored) {}
    }

    static String readFull(File f) {
        try { return Nv138Ai.readAll(f); } catch (Throwable t) { return null; }
    }

    static String readText(File f) {
        try {
            if (!f.exists()) return null;
            FileInputStream is = new FileInputStream(f);
            try { byte[] b = new byte[512]; int n = is.read(b); return n <= 0 ? "" : new String(b, 0, n, "UTF-8"); } finally { is.close(); }
        } catch (Throwable t) { return null; }
    }
}
