package com.novarion.app.nv;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;


public final class Nv153LocMp3 {
    static volatile int loaded;

    public static boolean available() {
        if (loaded == 0) {
            synchronized (Nv153LocMp3.class) {
                if (loaded == 0) {
                    try { System.loadLibrary("nvlame"); loaded = 1; } catch (Throwable t) { loaded = -1; }
                }
            }
        }
        return loaded == 1;
    }


    public static String version() { try { return available() ? nVersion() : ""; } catch (Throwable t) { return ""; } }

    static native long nOpen(int inRate, int ch, int outRate, int kbps, int vbrQ);
    static native int nOutRate(long h);
    static native int nEncode(long h, short[] pcm, int frames, byte[] out);
    static native int nFlush(long h, byte[] out);
    static native int nTag(long h, byte[] out);
    static native void nClose(long h);
    static native String nVersion();

    final RandomAccessFile f;
    final int ch, inRate;
    final long audioStart;
    long h;
    byte[] buf = new byte[0];
    long frames;
    boolean finished;


    public Nv153LocMp3(File out, int inRate, int ch, String title, String artist) throws IOException {
        this(out, inRate, ch, title, artist, Nv153LocPure.KBPS, -1);
    }


    public Nv153LocMp3(File out, int inRate, int ch, String title, String artist, int kbps, int vbrQ) throws IOException {
        if (!available()) throw new IOException("MP3 encoder missing");
        if (ch < 1 || ch > 2) throw new IOException("channels " + ch);
        if (!Nv325Pure.validVbrQ(vbrQ)) vbrQ = -1;
        if (!Nv325Pure.validKbps(kbps)) kbps = Nv153LocPure.KBPS;
        this.ch = ch; this.inRate = inRate;
        h = nOpen(inRate, ch, Nv153LocPure.outRate(inRate), kbps, vbrQ);
        if (h == 0) throw new IOException("MP3 encoder: unsupported format " + inRate + " Hz / " + ch + " ch");
        RandomAccessFile r = null;
        try {
            r = new RandomAccessFile(out, "rw");
            r.setLength(0);
            byte[] tag = Nv153LocPure.id3(title, artist, "LAME " + version());
            r.write(tag);
            audioStart = tag.length;
        } catch (IOException e) {
            if (r != null) try { r.close(); } catch (Throwable ignored) {}
            nClose(h); h = 0;
            throw e;
        }
        f = r;
    }

    public int outRate() { return h == 0 ? 0 : nOutRate(h); }


    public void write(short[] pcm, int n) throws IOException {
        if (h == 0 || finished) throw new IOException("closed");
        int off = 0;
        while (off < n) {
            int k = Math.min(n - off, 16384);
            short[] part = pcm;
            if (off > 0) { part = new short[k * ch]; System.arraycopy(pcm, off * ch, part, 0, k * ch); }
            int need = Nv153LocPure.mp3Buf(k);
            if (buf.length < need) buf = new byte[need];
            int w = nEncode(h, part, k, buf);
            if (w < 0) throw new IOException("MP3 encoder error " + w);
            if (w > 0) f.write(buf, 0, w);
            off += k;
        }
        frames += n;
    }


    public void finish() throws IOException {
        if (h == 0 || finished) return;
        finished = true;
        if (buf.length < 7200) buf = new byte[7200];
        int w = nFlush(h, buf);
        if (w < 0) throw new IOException("MP3 flush error " + w);
        if (w > 0) f.write(buf, 0, w);
        byte[] tag = new byte[4096];
        int t = nTag(h, tag);
        if (t < 0) { tag = new byte[-t]; t = nTag(h, tag); }
        if (t > 0) { long end = f.getFilePointer(); f.seek(audioStart); f.write(tag, 0, t); f.seek(end); }
    }

    public long frames() { return frames; }

    public void close() {
        if (h != 0) { try { nClose(h); } catch (Throwable ignored) {} h = 0; }
        try { f.close(); } catch (Throwable ignored) {}
    }
}
