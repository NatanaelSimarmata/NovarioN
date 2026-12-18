package com.novarion.app.nv;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;

/**
 * NovarioN 1.12 vc49 task 11 (worker cast) — pure logic of the Google Cast sender (no Android types, unit-tested).
 *  - CastMessage protobuf (CASTV2) hand-encoded / decoded: fields 1 protocol_version, 2 source_id, 3 destination_id,
 *    4 namespace, 5 payload_type, 6 payload_utf8, 7 payload_binary. Framing = 4-byte big-endian length + message.
 *  - mime sniffing of the first bytes of a song, HTTP Range parsing, mirror sync decisions, device kind from the TXT model.
 */
final class Nv149CastPure {
    private Nv149CastPure() {}

    static final Charset UTF8 = Charset.forName("UTF-8");

    static final String NS_CONN = "urn:x-cast:com.google.cast.tp.connection";
    static final String NS_HEART = "urn:x-cast:com.google.cast.tp.heartbeat";
    static final String NS_RECV = "urn:x-cast:com.google.cast.receiver";
    static final String NS_MEDIA = "urn:x-cast:com.google.cast.media";
    static final String APP_DEFAULT = "CC1AD845";   // Default Media Receiver
    static final int MAX_FRAME = 1 << 20;

    // ------------------------------------------------------------------ protobuf
    static final class Msg {
        String src, dst, ns, payload;
        Msg(String src, String dst, String ns, String payload) { this.src = src; this.dst = dst; this.ns = ns; this.payload = payload; }
    }

    static void varint(ByteArrayOutputStream o, long v) {
        while ((v & ~0x7FL) != 0) { o.write((int) ((v & 0x7F) | 0x80)); v >>>= 7; }
        o.write((int) v);
    }

    static void str(ByteArrayOutputStream o, int field, String s) {
        byte[] b = s.getBytes(UTF8);
        varint(o, (field << 3) | 2);
        varint(o, b.length);
        o.write(b, 0, b.length);
    }

    /** Encoded CastMessage (without the length prefix). */
    static byte[] encode(Msg m) {
        ByteArrayOutputStream o = new ByteArrayOutputStream(64 + (m.payload == null ? 0 : m.payload.length() * 2));
        varint(o, (1 << 3)); varint(o, 0);                 // protocol_version CASTV2_1_0
        str(o, 2, m.src);
        str(o, 3, m.dst);
        str(o, 4, m.ns);
        varint(o, (5 << 3)); varint(o, 0);                 // payload_type STRING
        str(o, 6, m.payload == null ? "" : m.payload);
        return o.toByteArray();
    }

    /** Length-prefixed frame. */
    static byte[] frame(Msg m) {
        byte[] b = encode(m);
        byte[] f = new byte[b.length + 4];
        f[0] = (byte) (b.length >>> 24); f[1] = (byte) (b.length >>> 16); f[2] = (byte) (b.length >>> 8); f[3] = (byte) b.length;
        System.arraycopy(b, 0, f, 4, b.length);
        return f;
    }

    static int beInt(byte[] b) { return ((b[0] & 0xFF) << 24) | ((b[1] & 0xFF) << 16) | ((b[2] & 0xFF) << 8) | (b[3] & 0xFF); }

    /** Decode a CastMessage; unknown fields skipped; binary payloads ignored (payload stays null). Returns null if malformed. */
    static Msg decode(byte[] b, int len) {
        Msg m = new Msg("", "", "", null);
        int[] pos = {0};
        try {
            while (pos[0] < len) {
                long key = rvar(b, pos, len);
                int field = (int) (key >>> 3), wt = (int) (key & 7);
                if (wt == 0) { rvar(b, pos, len); continue; }
                if (wt == 2) {
                    int l = (int) rvar(b, pos, len);
                    if (l < 0 || pos[0] + l > len) return null;
                    if (field == 2 || field == 3 || field == 4 || field == 6) {
                        String s = new String(b, pos[0], l, UTF8);
                        if (field == 2) m.src = s; else if (field == 3) m.dst = s; else if (field == 4) m.ns = s; else m.payload = s;
                    }
                    pos[0] += l;
                    continue;
                }
                if (wt == 1) { pos[0] += 8; continue; }
                if (wt == 5) { pos[0] += 4; continue; }
                return null;
            }
        } catch (RuntimeException e) { return null; }
        return pos[0] == len ? m : null;
    }

    static long rvar(byte[] b, int[] pos, int len) {
        long r = 0; int sh = 0;
        while (true) {
            if (pos[0] >= len || sh > 63) throw new IllegalArgumentException("varint");
            int x = b[pos[0]++] & 0xFF;
            r |= (long) (x & 0x7F) << sh;
            if ((x & 0x80) == 0) return r;
            sh += 7;
        }
    }

    // ------------------------------------------------------------------ mime
    /** Mime type from the first bytes of a song file (what the Default Media Receiver needs as contentType). */
    static String sniff(byte[] b, int n) {
        if (n >= 12 && b[4] == 'f' && b[5] == 't' && b[6] == 'y' && b[7] == 'p') return "audio/mp4";
        if (n >= 4 && (b[0] & 0xFF) == 0x1A && (b[1] & 0xFF) == 0x45 && (b[2] & 0xFF) == 0xDF && (b[3] & 0xFF) == 0xA3) return "audio/webm";
        if (n >= 4 && b[0] == 'f' && b[1] == 'L' && b[2] == 'a' && b[3] == 'C') return "audio/flac";
        if (n >= 4 && b[0] == 'O' && b[1] == 'g' && b[2] == 'g' && b[3] == 'S') return "audio/ogg";
        if (n >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'A' && b[10] == 'V' && b[11] == 'E') return "audio/wav";
        if (n >= 3 && b[0] == 'I' && b[1] == 'D' && b[2] == '3') return "audio/mpeg";
        if (n >= 2 && (b[0] & 0xFF) == 0xFF && ((b[1] & 0xE0) == 0xE0)) {
            if ((b[1] & 0x06) == 0) return "audio/aac";          // ADTS (layer bits 00)
            return "audio/mpeg";
        }
        return null;
    }

    static String ext(String mime) {
        if (mime == null) return "bin";
        if (mime.equals("audio/mp4")) return "m4a";
        if (mime.equals("audio/webm")) return "webm";
        if (mime.equals("audio/flac")) return "flac";
        if (mime.equals("audio/ogg")) return "ogg";
        if (mime.equals("audio/wav")) return "wav";
        if (mime.equals("audio/aac")) return "aac";
        if (mime.equals("audio/mpeg")) return "mp3";
        return "bin";
    }

    /** Formats Chromecast's Default Media Receiver can play (DSD/ALAC/APE... are not in the list). */
    static boolean castable(String mime) {
        return mime != null && (mime.equals("audio/mp4") || mime.equals("audio/webm") || mime.equals("audio/flac") || mime.equals("audio/ogg")
                || mime.equals("audio/wav") || mime.equals("audio/aac") || mime.equals("audio/mpeg"));
    }

    // ------------------------------------------------------------------ HTTP Range
    /** "bytes=a-b" -> {a, b}; b = -1 if open; {-1,-1} if absent/unsupported (suffix and multi ranges are treated as absent). */
    static long[] range(String h) {
        long[] r = {-1, -1};
        if (h == null) return r;
        String s = h.trim().toLowerCase();
        if (!s.startsWith("bytes=") || s.indexOf(',') >= 0) return r;
        s = s.substring(6).trim();
        int d = s.indexOf('-');
        if (d <= 0) return r;
        try {
            long a = Long.parseLong(s.substring(0, d).trim());
            String e = s.substring(d + 1).trim();
            long b = e.length() == 0 ? -1 : Long.parseLong(e);
            if (a < 0 || (b >= 0 && b < a)) return r;
            r[0] = a; r[1] = b;
        } catch (NumberFormatException ex) { return new long[]{-1, -1}; }
        return r;
    }

    /** Response plan: {status, start, count(-1 = to end/unknown)}; 416 when start is past the end. */
    static long[] plan(long[] rg, long total) {
        if (rg[0] < 0) return new long[]{200, 0, total};
        if (total >= 0 && rg[0] >= total) return new long[]{416, 0, 0};
        long end = rg[1];
        if (total >= 0 && (end < 0 || end >= total)) end = total - 1;
        long cnt = end < 0 ? -1 : end - rg[0] + 1;
        return new long[]{206, rg[0], cnt};
    }

    // ------------------------------------------------------------------ mirror sync
    /** Phone position jumped (user seek / scrub) — not explained by normal playback since the last sample. */
    static boolean userSeek(long lastPos, long lastAt, boolean wasPlaying, long pos, long now, long tolMs) {
        if (lastPos < 0) return false;
        long exp = lastPos + (wasPlaying ? Math.max(0, now - lastAt) : 0);
        return Math.abs(pos - exp) > tolMs;
    }

    /** Receiver position now, extrapolated from its last status. */
    static long castPos(long statusPosMs, long statusAt, boolean playing, long now, long durMs) {
        long p = statusPosMs + (playing ? Math.max(0, now - statusAt) : 0);
        if (durMs > 0 && p > durMs) p = durMs;
        return Math.max(0, p);
    }

    /** Phone must be pulled to the receiver position (receiver is the clock while it plays). */
    static boolean needSync(long phonePos, long castPos, long tolMs) { return Math.abs(phonePos - castPos) > tolMs; }

    /** Receiver volume level 0..1 from the phone music stream volume. */
    static double level(int vol, int max) {
        if (max <= 0) return 1.0;
        double l = vol / (double) max;
        return l < 0 ? 0 : l > 1 ? 1 : Math.round(l * 100) / 100.0;
    }

    // ------------------------------------------------------------------ devices
    static final int KIND_TV = 0, KIND_SPEAKER = 1, KIND_GROUP = 2;

    /** From the mDNS TXT "md" (model) value. */
    static int kind(String model) {
        String m = model == null ? "" : model.toLowerCase();
        if (m.contains("group")) return KIND_GROUP;
        if (m.contains("audio") || m.contains("speaker") || m.contains("home") || m.contains("nest mini") || m.contains("nest audio")
                || m.contains("soundbar") || m.contains("mini")) return KIND_SPEAKER;
        return KIND_TV;
    }

    /** Friendly name: TXT fn, else the service name without the "-<hex id>" suffix. */
    static String name(String fn, String service) {
        if (fn != null && fn.trim().length() > 0) return fn.trim();
        if (service == null) return "Chromecast";
        String s = service;
        int d = s.lastIndexOf('-');
        if (d > 0 && s.length() - d - 1 >= 16) s = s.substring(0, d);
        s = s.replace('-', ' ').trim();
        return s.length() == 0 ? "Chromecast" : s;
    }

    /** IPv6 literal -> [addr] for URLs. */
    static String host(String h) { return h != null && h.indexOf(':') >= 0 && !h.startsWith("[") ? "[" + h + "]" : h; }
}
