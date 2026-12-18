package com.novarion.app.nv;

import java.io.IOException;

/**
 * NovarioN 1.23 r20 task 5 — dedicated DSD/DST native decoder library (libnvdsd, own JNI+C,
 * lib172/dsd). Uncompressed DSD in .dsf/.dff (1–2 channels) is decoded natively to PCM 24-bit
 * at 176.4/192 kHz and served as a virtual seekable WAV, exactly like the FFmpeg path, so the
 * normal player plays it. Honest limits: DST-compressed streams and multichannel DSD are
 * detected by libnvdsd but NOT decoded by it — wav() returns null and the caller falls back to
 * FFmpeg (libnvff), whose label then says DST · … · FFmpeg. No native-DSD-to-DAC (DoP) claim:
 * the DAC still receives PCM; that path is unproven without a real DAC.
 */
public final class Nv172DsdDecoder {
    private Nv172DsdDecoder() {}

    static final int CODEC_DSD = 1, CODEC_DST = 2;

    private static volatile int lib; // 0 unknown, 1 loaded, -1 unavailable
    private static volatile String lastLabel;

    static native long nOpen(Nv149Ra ra, long length);
    static native long[] nInfo(long h);
    static native int nRead(long h, byte[] out, int off, int len);
    static native int nSeek(long h, long frame);
    static native void nClose(long h);

    /** true when libnvdsd.so is present for this ABI and loads. */
    public static boolean available() {
        int s = lib;
        if (s != 0) return s > 0;
        synchronized (Nv172DsdDecoder.class) {
            if (lib == 0) {
                try { System.loadLibrary("nvdsd"); lib = 1; } catch (Throwable t) { lib = -1; }
            }
            return lib > 0;
        }
    }

    /** Name-only check: .dsf/.dff may be handled natively (DST/multichannel still fall back). */
    public static boolean handles(String fileName) {
        String e = Nv149Ff.ext(fileName);
        return ("dsf".equals(e) || "dff".equals(e)) && available();
    }

    /**
     * Virtual WAV (PCM 24-bit) view of a DSD file decoded by libnvdsd, seekable by byte position.
     * Returns null when the library is missing, the file is not DSF/DFF, or libnvdsd reports it
     * unsupported (DST / >2 channels) — in every null case the caller keeps ownership of src and
     * falls back to FFmpeg. On success the returned stream owns src.
     */
    public static Nv149Ra wav(Nv149Ra src) {
        if (src == null || !available() || !handles(src.name())) return null;
        long h = 0;
        try {
            h = nOpen(src, src.length());
            if (h == 0) return null;
            long[] i = nInfo(h);
            if (i == null || i[1] == 0) { nClose(h); return null; }   // DST / multichannel -> FFmpeg
            WavRa w = new WavRa(src, h, i);
            lastLabel = w.label;
            Nv149Ff.setLabel(w.label);   // Kualitas audio reads the shared label
            return w;
        } catch (Throwable t) {
            if (h != 0) try { nClose(h); } catch (Throwable ignored) {}
            return null;
        }
    }

    /** Label of the most recently opened libnvdsd stream, e.g. "DSD64 · 2.8 MHz → PCM 24-bit/176.4 kHz · libnvdsd". */
    public static String lastLabel() { return lastLabel; }

    // info: codec, supported, dsdRate, channels, outRate, outChannels, outBits, durationUs, totalFrames
    static String formatLabel(long[] i) {
        StringBuilder sb = new StringBuilder();
        long dsd = i[2];
        long base = dsd % 44100 == 0 ? 44100 : 48000;
        sb.append("DSD").append(dsd / base).append(" · ").append(Nv149Ff.mhz(dsd)).append(" MHz");
        sb.append(" → PCM ").append(i[6]).append("-bit/").append(Nv149Ff.khz(i[4])).append(" kHz");
        sb.append(" · libnvdsd");
        return sb.toString();
    }

    /** Seekable virtual WAV stream over a libnvdsd handle. One reader at a time (synchronized). */
    static final class WavRa implements Nv149Ra {
        final Nv149Ra src;
        long h;
        final int rate, ch, bits, ba;
        final long dataLen, total;
        final byte[] hdr;
        final String label, name;
        final byte[] buf = new byte[96 * 1024];
        long bufStart, nativePos;
        int bufLen;

        WavRa(Nv149Ra src, long h, long[] i) {
            this.src = src; this.h = h;
            rate = (int) i[4]; ch = (int) i[5]; bits = (int) i[6]; ba = ch * bits / 8;
            long tf = i[8];
            long dl = tf > 0 ? tf * ba : (Nv149Ff.WAV_MAX / ba) * ba;
            if (dl > Nv149Ff.WAV_MAX) dl = (Nv149Ff.WAV_MAX / ba) * ba;
            dataLen = dl;
            total = tf > 0 ? 44 + dl : -1;
            hdr = Nv149Ff.header(rate, ch, bits, dl);
            label = formatLabel(i);
            String n = src.name() == null ? "audio" : src.name();
            name = n + ".wav";
        }

        @Override public long length() { return total; }
        @Override public String name() { return name; }

        @Override public synchronized int read(long pos, byte[] b, int off, int len) throws IOException {
            if (h == 0) throw new IOException("closed");
            if (len <= 0) return 0;
            if (pos < 0) throw new IOException("bad pos");
            int done = 0;
            if (pos < 44) {
                int n = (int) Math.min(len, 44 - pos);
                System.arraycopy(hdr, (int) pos, b, off, n);
                done = n; pos += n; off += n; len -= n;
                if (len == 0) return done;
            }
            long d = pos - 44;
            if (d >= dataLen) return done > 0 ? done : -1;
            if (len > dataLen - d) len = (int) (dataLen - d);
            while (len > 0) {
                if (d < bufStart || d >= bufStart + bufLen) {
                    if (!fill(d)) break;
                    if (d >= bufStart + bufLen) break;
                }
                int o = (int) (d - bufStart);
                int n = Math.min(len, bufLen - o);
                System.arraycopy(buf, o, b, off, n);
                done += n; d += n; off += n; len -= n;
            }
            return done > 0 ? done : -1;
        }

        private boolean fill(long d) throws IOException {
            long frameStart = (d / ba) * ba;
            if (frameStart != nativePos) {
                if (frameStart < nativePos || frameStart - nativePos > (long) rate * ba / 4) {
                    if (nSeek(h, frameStart / ba) < 0) throw new IOException("seek failed");
                    nativePos = frameStart;
                } else {
                    while (nativePos < frameStart) {
                        int want = (int) Math.min(buf.length - buf.length % ba, frameStart - nativePos);
                        int r = nRead(h, buf, 0, want);
                        if (r <= 0) return false;
                        nativePos += r;
                    }
                }
            }
            int want = buf.length - buf.length % ba;
            int r = nRead(h, buf, 0, want);
            if (r <= 0) { bufLen = 0; return false; }
            bufStart = nativePos; bufLen = r; nativePos += r;
            return true;
        }

        @Override public synchronized void close() {
            if (h != 0) { try { nClose(h); } catch (Throwable ignored) {} h = 0; }
            try { src.close(); } catch (Throwable ignored) {}
        }
    }
}
