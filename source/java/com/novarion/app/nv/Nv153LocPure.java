package com.novarion.app.nv;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Locale;


public final class Nv153LocPure {
    private Nv153LocPure() {}


    public static final int KBPS = 192;


    public static String baseName(String displayName) {
        String n = displayName == null ? "" : displayName;
        int s = Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\'));
        n = n.substring(s + 1);
        int d = n.lastIndexOf('.');
        if (d > 0) n = n.substring(0, d);
        n = n.trim();
        return n.length() == 0 ? "NovarioN audio" : n;
    }


    public static String mp3Name(String displayName) {
        String b = baseName(displayName);
        StringBuilder o = new StringBuilder();
        for (int i = 0; i < b.length(); i++) {
            char c = b.charAt(i);
            if (c < 0x20 || c == 0x7f || "\\/:*?\"<>|".indexOf(c) >= 0) o.append('_'); else o.append(c);
        }
        String r = o.toString().trim();
        while (r.startsWith(".")) r = r.substring(1);
        if (r.length() > 120) {
            r = r.substring(0, 120);
            if (Character.isHighSurrogate(r.charAt(r.length() - 1))) r = r.substring(0, r.length() - 1);
            r = r.trim();
        }
        if (r.length() == 0) r = "NovarioN audio";
        return r + ".mp3";
    }


    public static String uniqueName(String name, Collection<String> taken) {
        if (!containsIgnoreCase(taken, name)) return name;
        String b = name.endsWith(".mp3") ? name.substring(0, name.length() - 4) : name;
        for (int i = 2; i < 10000; i++) {
            String n = b + " (" + i + ").mp3";
            if (!containsIgnoreCase(taken, n)) return n;
        }
        return b + " (" + System.currentTimeMillis() + ").mp3";
    }

    static boolean containsIgnoreCase(Collection<String> c, String s) {
        if (c == null) return false;
        for (String x : c) if (x != null && x.equalsIgnoreCase(s)) return true;
        return false;
    }


    public static boolean sameLength(long aMs, long bMs) { return aMs > 0 && bMs > 0 && Math.abs(aMs - bMs) <= 2000; }


    public static int outRate(int in) {
        if (in >= 44100 && in % 11025 == 0) return 44100;
        if (in >= 48000 && in % 8000 == 0) return 48000;
        if (in == 32000) return 32000;
        if (in > 48000) return 48000;
        if (in > 44100) return 44100;
        return 0;
    }


    public static int outChannels(int ch) { return ch <= 1 ? 1 : 2; }


    public static int mp3Buf(int frames) { return (int) Math.min(Integer.MAX_VALUE - 16, 5L * frames / 4 + 7200); }


    public static int downmix(short[] in, int n, int ch, short[] out) {
        if (ch <= 0) return 0;
        int frames = n / ch;
        if (ch == 1 || ch == 2) { System.arraycopy(in, 0, out, 0, frames * ch); return frames; }
        final float k = 0.70710678f;
        float norm;
        if (ch >= 5) norm = 1f / (1f + 2f * k);
        else if (ch == 3) norm = 1f / (1f + k);
        else norm = 1f / (1f + k);
        for (int f = 0; f < frames; f++) {
            int b = f * ch;
            float l = in[b], r = in[b + 1];
            if (ch == 3) { float c = in[b + 2] * k; l += c; r += c; }
            else if (ch == 4) { l += in[b + 2] * k; r += in[b + 3] * k; }
            else { float c = in[b + 2] * k; l += c + in[b + 4] * k; r += c + in[b + 5] * k; }
            out[2 * f] = clip(l * norm); out[2 * f + 1] = clip(r * norm);
        }
        return frames;
    }

    static short clip(float v) { int x = Math.round(v); return (short) (x > 32767 ? 32767 : x < -32768 ? -32768 : x); }


    public static int toS16(byte[] b, int off, int len, int bits, short[] out) {
        int bps = bits / 8;
        if (bps < 2 || bps > 4) return 0;
        int n = len / bps;
        for (int i = 0; i < n; i++) {
            int p = off + i * bps;
            out[i] = (short) ((b[p + bps - 2] & 0xff) | (b[p + bps - 1] << 8));
        }
        return n;
    }


    public static long[] wav(byte[] h, int len) {
        if (len < 44 || !"RIFF".equals(ascii(h, 0)) || !"WAVE".equals(ascii(h, 8))) return null;
        int p = 12; long rate = 0, ch = 0, bits = 0; boolean fmt = false;
        while (p + 8 <= len) {
            String id = ascii(h, p);
            long sz = u32(h, p + 4);
            if ("fmt ".equals(id)) {
                if (p + 24 > len) return null;
                int tag = u16(h, p + 8);
                if (tag != 1 && tag != 0xFFFE) return null;
                ch = u16(h, p + 10); rate = u32(h, p + 12); bits = u16(h, p + 22); fmt = true;
            } else if ("data".equals(id)) {
                if (!fmt || ch < 1 || rate < 1 || (bits != 16 && bits != 24 && bits != 32)) return null;
                return new long[]{rate, ch, bits, p + 8, sz == 0xFFFFFFFFL || sz == 0 ? -1 : sz};
            }
            p += 8 + sz + (sz & 1);
        }
        return null;
    }

    static String ascii(byte[] b, int p) { return new String(b, p, 4, StandardCharsets.ISO_8859_1); }
    static int u16(byte[] b, int p) { return (b[p] & 0xff) | ((b[p + 1] & 0xff) << 8); }
    static long u32(byte[] b, int p) { return (b[p] & 0xffL) | ((b[p + 1] & 0xffL) << 8) | ((b[p + 2] & 0xffL) << 16) | ((b[p + 3] & 0xffL) << 24); }


    public static int pct(long done, long total) {
        if (total <= 0) return -1;
        long p = done * 100 / total;
        return (int) Math.max(0, Math.min(99, p));
    }


    public static byte[] id3(String title, String artist, String encoder) {
        ByteArrayOutputStream f = new ByteArrayOutputStream();
        frame(f, "TIT2", title);
        frame(f, "TPE1", artist);
        frame(f, "TSSE", encoder);
        byte[] body = f.toByteArray();
        int size = body.length;
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        o.write('I'); o.write('D'); o.write('3'); o.write(3); o.write(0); o.write(0);
        o.write((size >> 21) & 0x7f); o.write((size >> 14) & 0x7f); o.write((size >> 7) & 0x7f); o.write(size & 0x7f);
        o.write(body, 0, body.length);
        return o.toByteArray();
    }

    static void frame(ByteArrayOutputStream o, String id, String text) {
        if (text == null || text.trim().length() == 0) return;
        byte[] t = text.trim().getBytes(StandardCharsets.UTF_16LE);
        int len = 1 + 2 + t.length + 2;
        for (int i = 0; i < 4; i++) o.write(id.charAt(i));
        o.write((len >> 24) & 0xff); o.write((len >> 16) & 0xff); o.write((len >> 8) & 0xff); o.write(len & 0xff);
        o.write(0); o.write(0);
        o.write(1); o.write(0xFF); o.write(0xFE);
        o.write(t, 0, t.length);
        o.write(0); o.write(0);
    }


    public static String videoSub(long durMs, long size, String folder) {
        StringBuilder b = new StringBuilder();
        if (durMs > 0) b.append(mmss(durMs));
        if (size > 0) { if (b.length() > 0) b.append(" · "); b.append(size(size)); }
        if (folder != null && folder.length() > 0 && !"/".equals(folder)) { if (b.length() > 0) b.append(" · "); b.append(folder); }
        return b.toString();
    }

    public static String mmss(long ms) {
        long s = Math.max(0, ms / 1000);
        return s >= 3600 ? String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60) : String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    public static String size(long b) {
        if (b >= 1024L * 1024 * 1024) return String.format(Locale.ROOT, "%.1f GB", b / 1073741824.0);
        if (b >= 1024L * 1024) return String.format(Locale.ROOT, "%d MB", Math.round(b / 1048576.0));
        return String.format(Locale.ROOT, "%d KB", Math.max(1, Math.round(b / 1024.0)));
    }


    public static boolean isDeviceId(String id) {
        if (id == null) return false;
        if (id.startsWith("LOCAL_")) return id.length() > 6 && id.substring(6).matches("\\d{1,19}");
        return id.startsWith("nvl:m:") || id.startsWith("nvl:d:");
    }


    public static String srcPrefix(String cleanId) { return "src-" + cleanId + "."; }


    public static String cacheExt(String name) {
        String n = name == null ? "" : name;
        int d = n.lastIndexOf('.');
        String e = d < 0 ? "" : n.substring(d + 1).toLowerCase(Locale.ROOT);
        return e.matches("[a-z0-9]{1,5}") ? e : "bin";
    }
}
