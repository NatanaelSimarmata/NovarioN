package com.novarion.app.nv;

import java.io.IOException;


public final class Nv149Ff {
    private Nv149Ff() {}


    static final String[] EXT = {"dsf", "dff", "ape", "wv", "tta", "wma", "aif", "aiff", "aifc", "w64"};

    static final String[] ALAC_EXT = {"m4a", "mp4", "caf", "alac"};

    static final long WAV_MAX = 0xFFFFFFFFL - 64;

    private static volatile int lib;
    private static volatile String lastLabel;

    static native long nOpen(Nv149Ra ra, long length, int capRate);
    static native long[] nInfo(long h);
    static native String nCodec(long h);
    static native int nRead(long h, byte[] out, int off, int len);
    static native int nSeek(long h, long frame);
    static native void nClose(long h);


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


    public static boolean handles(String fileName) {
        return in(ext(fileName), EXT) && available();
    }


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

        for (int i = 4; i + 4 <= got; i++) {
            if (b[i] == 'a' && b[i + 1] == 'l' && b[i + 2] == 'a' && b[i + 3] == 'c') {
                if (i >= 4) {
                    long sz = ((b[i - 4] & 0xffL) << 24) | ((b[i - 3] & 0xff) << 16) | ((b[i - 2] & 0xff) << 8) | (b[i - 1] & 0xff);
                    if (sz >= 8 && sz < 1 << 20) return true;
                }
                if (pos == 0 && got >= 4 && b[0] == 'c' && b[1] == 'a' && b[2] == 'f' && b[3] == 'f') return true;
            }
        }
        return false;
    }


    public static Nv149Ra wav(Nv149Ra src) {
        if (src == null || !available()) return null;
        try {
            long len = src.length();
            long h = nOpen(src, len, 0);
            if (h == 0) return null;
            long[] i = nInfo(h);
            if (i != null && i[8] > 0 && i[8] * (i[6] / 8) * i[5] > WAV_MAX) {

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


    public static String formatLabel(Nv149Ra wavStream) {
        return wavStream instanceof WavRa ? ((WavRa) wavStream).label : null;
    }


    public static String lastLabel() {
        return lastLabel;
    }


    static void setLabel(String s) { lastLabel = s; }


    public static void clearLabel() {
        lastLabel = null;
    }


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
        if (dsd > 0) sb.append(" \u00b7 FFmpeg");
        return sb.toString();
    }

    static String mhz(long hz) {
        long t = Math.round(hz / 100000.0);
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


    static final class WavRa implements Nv149Ra {
        final Nv149Ra src;
        long h;
        final int rate, ch, bits, ba;
        final long dataLen, total;
        final byte[] hdr;
        final String label, name;
        final byte[] buf = new byte[96 * 1024];
        long bufStart;
        int bufLen;
        long nativePos;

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
