package com.novarion.app.nv;

import java.io.IOException;

/**
 * NovarioN 1.12 vc49 (task 15, worker ff): audio-only FFmpeg (libnvff.so, FFmpeg 7.1.1 LGPL-2.1+) for DSD (.dsf/.dff incl. DST)
 * and formats Android can't decode itself (ALAC in .m4a/.caf, APE, WavPack, TTA, WMA, AIFF).
 * Exposes a virtual, seekable WAV stream so ExoPlayer plays it through the normal player (WavExtractor).
 * Library loads lazily; a missing ABI simply makes handles() return false (caller keeps its normal path).
 */
public final class Nv149Ff {
    private Nv149Ff() {}

    /** Extensions always routed to FFmpeg (Android/ExoPlayer has no decoder for them). */
    static final String[] EXT = {"dsf", "dff", "ape", "wv", "tta", "wma", "aif", "aiff", "aifc", "w64"};
    /** Containers that may hold ALAC (sniffed via handles(Nv149Ra)). */
    static final String[] ALAC_EXT = {"m4a", "mp4", "caf", "alac"};
    /** WAV data must stay below 4 GB: header sizes are 32-bit. */
    static final long WAV_MAX = 0xFFFFFFFFL - 64;

    private static volatile int lib; // 0 unknown, 1 loaded, -1 unavailable
    private static volatile String lastLabel;

    static native long nOpen(Nv149Ra ra, long length, int capRate);
    static native long[] nInfo(long h);
    static native String nCodec(long h);
    static native int nRead(long h, byte[] out, int off, int len);
    static native int nSeek(long h, long frame);
    static native void nClose(long h);

    /** true when libnvff.so is present for this ABI and loads. */
    public static boolean available() {
        int s = lib;
        if (s != 0) return s > 0;
        synchronized (Nv149Ff.class) {
            if (lib == 0) {
                try { System.loadLibrary("nvff"); lib = 1; } catch (Throwable t) { lib = -1; }
            }
            return lib > 0;
        }
    }

    static String ext(String fileName) {
        if (fileName == null) return "";
        String n = fileName;
        int q = n.indexOf('?'); if (q >= 0) n = n.substring(0, q);
        int s = n.lastIndexOf('/'); if (s >= 0) n = n.substring(s + 1);
        int d = n.lastIndexOf('.');
        return d < 0 ? "" : n.substring(d + 1).toLowerCase(java.util.Locale.ROOT);
    }

    static boolean in(String e, String[] list) {
        for (String x : list) if (x.equals(e)) return true;
        return false;
    }

    /** Name-only check (DSD/DST, APE, WavPack, TTA, WMA, AIFF). ALAC inside .m4a needs handles(Nv149Ra). */
    public static boolean handles(String fileName) {
        return in(ext(fileName), EXT) && available();
    }

    /** Like handles(name) but also sniffs .m4a/.mp4/.caf for an ALAC track (reads ≤ 512 KB: head + tail). */
    public static boolean handles(Nv149Ra src) {
        if (src == null) return false;
        String e = ext(src.name());
        if (in(e, EXT)) return available();
        if (!in(e, ALAC_EXT)) return false;
        if (!available()) return false;
        try { return sniffAlac(src); } catch (Throwable t) { return false; }
    }

    static boolean sniffAlac(Nv149Ra src) throws IOException {
        long len = src.length();
        int win = 256 * 1024;
        if (findAlac(src, 0, win)) return true;
        return len > win && findAlac(src, Math.max(win, len - win), win);
    }

    private static boolean findAlac(Nv149Ra src, long pos, int n) throws IOException {
        byte[] b = new byte[n];
        int got = 0;
        while (got < n) {
            int r = src.read(pos + got, b, got, n - got);
            if (r <= 0) break;
            got += r;
        }
        // sample entry: [size][ 'a''l''a''c' ] inside stsd (CAF: 'kuki'/'desc' format id 'alac')
        for (int i = 4; i + 4 <= got; i++) {
            if (b[i] == 'a' && b[i + 1] == 'l' && b[i + 2] == 'a' && b[i + 3] == 'c') {
                if (i >= 4) {
                    long sz = ((b[i - 4] & 0xffL) << 24) | ((b[i - 3] & 0xff) << 16) | ((b[i - 2] & 0xff) << 8) | (b[i - 1] & 0xff);
                    if (sz >= 8 && sz < 1 << 20) return true; // MP4 box
                }
                if (pos == 0 && got >= 4 && b[0] == 'c' && b[1] == 'a' && b[2] == 'f' && b[3] == 'f') return true; // CAF
            }
        }
        return false;
    }

    /**
     * Virtual WAV (RIFF PCM 16/24-bit) view of src, decoded on demand and seekable by byte position.
     * Returns null if the library is missing or FFmpeg can't open the file (caller falls back to its normal path).
     * Closing the returned stream also closes src.
     */
    public static Nv149Ra wav(Nv149Ra src) {
        if (src == null || !available()) return null;
        try {
            long len = src.length();
            long h = nOpen(src, len, 0);
            if (h == 0) return null;
            long[] i = nInfo(h);
            if (i != null && i[8] > 0 && i[8] * (i[6] / 8) * i[5] > WAV_MAX) {
                // very long file: lower the output rate until it fits a 32-bit WAV (e.g. DSD album in one .dff)
                int cap = (int) i[4];
                while (i != null && cap > 44100 && i[8] * (i[6] / 8) * i[5] > WAV_MAX) {
                    nClose(h);
                    cap /= 2;
                    h = nOpen(src, len, cap);
                    if (h == 0) return null;
                    i = nInfo(h);
                }
            }
            if (i == null) { nClose(h); return null; }
            WavRa w = new WavRa(src, h, i, nCodec(h));
            lastLabel = w.label;
            return w;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Label for the Kualitas audio status of a stream returned by wav(), e.g. "DSD64 · 2.8 MHz → PCM 24-bit/176.4 kHz". */
    public static String formatLabel(Nv149Ra wavStream) {
        return wavStream instanceof WavRa ? ((WavRa) wavStream).label : null;
    }

    /** Label of the most recently opened FFmpeg stream (null if none yet) — for UIs that don't hold the stream. */
    public static String lastLabel() {
        return lastLabel;
    }

    /** 1.23 r20: libnvdsd (Nv172DsdDecoder) shares this label slot for Kualitas audio. */
    static void setLabel(String s) { lastLabel = s; }

    /** Forget lastLabel (call when playback moves to a non-FFmpeg song). */
    public static void clearLabel() {
        lastLabel = null;
    }

    // info: inRate, dsdRate, inChannels, inBits, outRate, outChannels, outBits, durationUs, totalFrames
    static String formatLabel(long[] i, String codec) {
        StringBuilder sb = new StringBuilder();
        long dsd = i[1];
        if (dsd > 0) {
            if ("dst".equals(codec)) sb.append("DST \u00b7 ");
            long base = dsd % 44100 == 0 ? 44100 : 48000;
            sb.append("DSD").append(dsd / base).append(" \u00b7 ").append(mhz(dsd)).append(" MHz");
        } else {
            sb.append(codecName(codec));
            if (i[3] > 0) sb.append(' ').append(i[3]).append("-bit/");
            else sb.append(' ');
            sb.append(khz(i[0])).append(" kHz");
        }
        if (i[2] > 2) sb.append(" \u00b7 ").append(i[2]).append("ch\u21922ch");
        sb.append(" \u2192 PCM ").append(i[6]).append("-bit/").append(khz(i[4])).append(" kHz");
        if (dsd > 0) sb.append(" \u00b7 FFmpeg");   // 1.23 r20: DSD/DST via FFmpeg fallback (libnvdsd label says libnvdsd)
        return sb.toString();
    }

    static String mhz(long hz) {
        long t = Math.round(hz / 100000.0); // tenths of MHz
        return (t / 10) + "." + (t % 10);
    }

    static String khz(long hz) {
        if (hz % 1000 == 0) return String.valueOf(hz / 1000);
        long t = Math.round(hz / 100.0);
        return (t / 10) + "." + (t % 10);
    }

    static String codecName(String c) {
        if (c == null) return "Audio";
        if (c.startsWith("pcm_")) return "PCM";
        if (c.startsWith("wmav")) return "WMA";
        if (c.startsWith("mp3")) return "MP3";
        switch (c) {
            case "alac": return "ALAC";
            case "ape": return "APE";
            case "wavpack": return "WavPack";
            case "tta": return "TTA";
            case "flac": return "FLAC";
            case "vorbis": return "Vorbis";
            case "opus": return "Opus";
            case "aac": return "AAC";
            default: return c.toUpperCase(java.util.Locale.ROOT);
        }
    }

    /** RIFF/WAVE header (PCM, format tag 1) for the given PCM parameters and data size. */
    static byte[] header(int rate, int ch, int bits, long dataLen) {
        int ba = ch * bits / 8;
        byte[] h = new byte[44];
        put4cc(h, 0, "RIFF"); le32(h, 4, 36 + dataLen); put4cc(h, 8, "WAVE");
        put4cc(h, 12, "fmt "); le32(h, 16, 16); le16(h, 20, 1); le16(h, 22, ch); le32(h, 24, rate);
        le32(h, 28, (long) rate * ba); le16(h, 32, ba); le16(h, 34, bits);
        put4cc(h, 36, "data"); le32(h, 40, dataLen);
        return h;
    }

    private static void put4cc(byte[] b, int o, String s) { for (int k = 0; k < 4; k++) b[o + k] = (byte) s.charAt(k); }
    private static void le16(byte[] b, int o, int v) { b[o] = (byte) v; b[o + 1] = (byte) (v >> 8); }
    private static void le32(byte[] b, int o, long v) { b[o] = (byte) v; b[o + 1] = (byte) (v >> 8); b[o + 2] = (byte) (v >> 16); b[o + 3] = (byte) (v >> 24); }

    /** Seekable virtual WAV stream over a native decoder handle. One reader at a time (methods synchronized). */
    static final class WavRa implements Nv149Ra {
        final Nv149Ra src;
        long h;
        final int rate, ch, bits, ba;
        final long dataLen, total;
        final byte[] hdr;
        final String label, name;
        final byte[] buf = new byte[96 * 1024];
        long bufStart; // data offset of buf[0]
        int bufLen;
        long nativePos; // data offset of next native byte

        WavRa(Nv149Ra src, long h, long[] i, String codec) {
            this.src = src; this.h = h;
            rate = (int) i[4]; ch = (int) i[5]; bits = (int) i[6]; ba = ch * bits / 8;
            long tf = i[8];
            long dl = tf > 0 ? tf * ba : (WAV_MAX / ba) * ba;
            if (dl > WAV_MAX) dl = (WAV_MAX / ba) * ba;
            dataLen = dl;
            total = tf > 0 ? 44 + dl : -1;
            hdr = header(rate, ch, bits, dl);
            label = formatLabel(i, codec);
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

        /** Load buf so that it contains data offset d (sequential refill, or native seek for jumps). */
        private boolean fill(long d) throws IOException {
            long frameStart = (d / ba) * ba;
            if (frameStart != nativePos) {
                // keep sequential reads cheap: small forward skips are decoded through, everything else seeks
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
