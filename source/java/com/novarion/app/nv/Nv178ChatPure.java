package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.23 r22 task 13: pure protocol for the IG-style DM redesign.
 * Transport stays the existing Firestore mailbox (profiles/{u}/mail, rules 1.27):
 * fields from/name/text/song/type/ref/at, type in [msg,del], text<=2000, song<=2000.
 * Media therefore travels as base64 chunks: one mail doc per chunk, the chunk data in
 * text (<=1800 chars) and a small JSON envelope in song. Reactions and locations are a
 * single mail doc with an envelope in song and ref = target message id (reactions).
 * No new permission, no new Firestore path, delivery semantics unchanged.
 */
public final class Nv178ChatPure {
    private Nv178ChatPure() {}

    public static final int CHUNK_B64 = 1800;          // chars of base64 per mail doc (text limit 2000)
    public static final int MAX_CHUNKS = 48;           // hard cap: <=48 mail docs per media message
    public static final int MAX_MEDIA_BYTES = 64800;   // 48 chunks x 1800 b64 chars = 86400 chars -> 64800 bytes max
    public static final int MAX_CAPTION = 200;
    public static final int MAX_VOICE_SEC = 45;
    public static final String[] REACTIONS = {"\u2764\uFE0F", "\uD83D\uDE02", "\uD83D\uDE2E", "\uD83D\uDE22", "\uD83D\uDE21", "\uD83D\uDC4D"};
    public static final String[] STICKERS = {
        "\uD83D\uDE00", "\uD83D\uDE02", "\uD83E\uDD23", "\uD83D\uDE0D", "\uD83E\uDD70", "\uD83D\uDE18",
        "\uD83D\uDE0E", "\uD83E\uDD29", "\uD83D\uDE34", "\uD83E\uDD14", "\uD83D\uDE31", "\uD83E\uDD2F",
        "\uD83D\uDE22", "\uD83D\uDE2D", "\uD83D\uDE21", "\uD83E\uDD2C", "\uD83E\uDD73", "\uD83E\uDD7A",
        "\u2764\uFE0F", "\uD83D\uDD25", "\uD83C\uDFB5", "\uD83C\uDFB6", "\uD83D\uDC4D", "\uD83D\uDC4F",
        "\uD83D\uDE4F", "\uD83D\uDCAA", "\u2728", "\uD83C\uDF19", "\u2600\uFE0F", "\uD83C\uDF08",
        "\uD83D\uDC31", "\uD83D\uDC36", "\uD83E\uDD8A", "\uD83D\uDC3C", "\uD83C\uDF82", "\uD83C\uDF89"
    };

    /** Media kinds that travel chunked. vidprev = video thumbnail preview (video too large for the mailbox). */
    public static boolean isMediaKind(String k) {
        return "img".equals(k) || "vid".equals(k) || "vidprev".equals(k) || "voice".equals(k);
    }

    public static boolean mimeOk(String kind, String mime) {
        if (mime == null) return false;
        if ("img".equals(kind) || "vidprev".equals(kind)) return "image/jpeg".equals(mime) || "image/png".equals(mime);
        if ("vid".equals(kind)) return "video/mp4".equals(mime) || "video/3gpp".equals(mime) || "video/webm".equals(mime);
        if ("voice".equals(kind)) return "audio/ogg".equals(mime) || "audio/amr".equals(mime) || "audio/mp4".equals(mime);
        return false;
    }

    public static String extFor(String mime) {
        if ("image/jpeg".equals(mime)) return "jpg";
        if ("image/png".equals(mime)) return "png";
        if ("video/mp4".equals(mime)) return "mp4";
        if ("video/3gpp".equals(mime)) return "3gp";
        if ("video/webm".equals(mime)) return "webm";
        if ("audio/ogg".equals(mime)) return "ogg";
        if ("audio/amr".equals(mime)) return "amr";
        if ("audio/mp4".equals(mime)) return "m4a";
        return "bin";
    }

    /** Message ids we generate/accept: short, filename-safe (used as local media filename). */
    public static boolean idOk(String id) {
        if (id == null || id.length() < 6 || id.length() > 40) return false;
        for (int i = 0; i < id.length(); i++) {
            char c = id.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '-' || c == '_')) return false;
        }
        return true;
    }

    public static boolean b64Ok(String s) {
        if (s == null || s.length() == 0 || s.length() > CHUNK_B64) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '+' || c == '/' || c == '=')) return false;
        }
        return true;
    }

    /** Chunks needed for a base64 string, or -1 when it exceeds the cap. */
    public static int chunkCount(int b64Len) {
        if (b64Len <= 0) return -1;
        int n = (b64Len + CHUNK_B64 - 1) / CHUNK_B64;
        return n > MAX_CHUNKS ? -1 : n;
    }

    public static List<String> split(String b64) {
        List<String> out = new ArrayList<String>();
        if (chunkCount(b64 == null ? 0 : b64.length()) < 0) return out;
        for (int i = 0; i < b64.length(); i += CHUNK_B64) out.add(b64.substring(i, Math.min(b64.length(), i + CHUNK_B64)));
        return out;
    }

    /** Validate one incoming chunk envelope before storing anything. */
    public static boolean chunkOk(String mid, String kind, String mime, int idx, int n, String data, String cap) {
        return idOk(mid) && isMediaKind(kind) && mimeOk(kind, mime)
                && n >= 1 && n <= MAX_CHUNKS && idx >= 0 && idx < n
                && b64Ok(data) && (cap == null || cap.length() <= MAX_CAPTION);
    }

    /** Decoded size estimate of assembled base64; -1 when over the media cap. */
    public static int decodedSizeOk(int b64Len) {
        if (b64Len <= 0 || b64Len > MAX_CHUNKS * CHUNK_B64) return -1;
        int bytes = b64Len / 4 * 3;
        return bytes > MAX_MEDIA_BYTES ? -1 : bytes;
    }

    public static boolean reactionOk(String e) {
        if (e == null || e.length() == 0 || e.length() > 8) return false;
        for (String r : REACTIONS) if (r.equals(e)) return true;
        return false;
    }

    /** A message that is only emoji (1-3 pictographs) renders as a big sticker, IG-style. */
    public static boolean isStickerText(String s) {
        if (s == null) return false;
        String t = s.trim();
        if (t.length() == 0 || t.length() > 24) return false;
        int pict = 0;
        for (int i = 0; i < t.length();) {
            int cp = t.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == 0xFE0F || cp == 0x200D || (cp >= 0x1F3FB && cp <= 0x1F3FF)) continue;
            if ((cp >= 0x1F300 && cp <= 0x1FAFF) || (cp >= 0x2600 && cp <= 0x27BF) || cp == 0x2764 || cp == 0x2728) pict++;
            else return false;
        }
        return pict >= 1 && pict <= 3;
    }

    /** Parse "lat,lng" typed by the user; returns {lat,lng} or null. Range-checked. */
    public static double[] parseLatLng(String s) {
        if (s == null) return null;
        String[] p = s.trim().split("[,\\s]+");
        if (p.length != 2) return null;
        try {
            double la = Double.parseDouble(p[0]), lo = Double.parseDouble(p[1]);
            if (la < -90 || la > 90 || lo < -180 || lo > 180) return null;
            if (la == 0 && lo == 0) return null;
            return new double[]{la, lo};
        } catch (Throwable t) { return null; }
    }

    public static boolean latLngOk(double la, double lo) {
        return la >= -90 && la <= 90 && lo >= -180 && lo <= 180 && !(la == 0 && lo == 0)
                && !Double.isNaN(la) && !Double.isNaN(lo);
    }

    public static String fmtDur(int sec) {
        if (sec < 0) sec = 0;
        return (sec / 60) + ":" + (sec % 60 < 10 ? "0" : "") + (sec % 60);
    }

    /** Envelope kind from a song-field JSON string without a JSON parser: "" for a plain song card. */
    public static String envKind(String song) {
        if (song == null || song.length() == 0) return "";
        int i = song.indexOf("\"k\"");
        if (i < 0) return "";
        int a = song.indexOf('"', song.indexOf(':', i) + 1);
        if (a < 0) return "";
        int b = song.indexOf('"', a + 1);
        return b < 0 ? "" : song.substring(a + 1, b);
    }

    /** Chat-list preview glyph for an envelope kind (caption appended by caller). */
    public static String previewGlyph(String kind) {
        if ("img".equals(kind)) return "\uD83D\uDDBC\uFE0F ";
        if ("vid".equals(kind) || "vidprev".equals(kind)) return "\uD83C\uDFAC ";
        if ("voice".equals(kind)) return "\uD83C\uDFA4 ";
        if ("loc".equals(kind)) return "\uD83D\uDCCD ";
        return "";
    }
}
