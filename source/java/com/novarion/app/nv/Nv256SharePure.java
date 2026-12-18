package com.novarion.app.nv;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public final class Nv256SharePure {
    private Nv256SharePure() {}

    public static final String TIKTOK = "tiktok", INSTAGRAM = "instagram", YOUTUBE = "youtube";

    private static final Pattern URL = Pattern.compile("https?://[^\\s\"'<>]+");


    public static String urlOf(String text) {
        if (text == null) return "";
        Matcher m = URL.matcher(text);
        if (!m.find()) return "";
        String u = m.group();
        while (u.length() > 0 && ".,;:!?)]".indexOf(u.charAt(u.length() - 1)) >= 0)
            u = u.substring(0, u.length() - 1);
        return u;
    }


    public static String hostOf(String url) {
        String u = urlOf(url);
        if (u.length() == 0) u = url == null ? "" : url.trim();
        int i = u.indexOf("://");
        if (i < 0) return "";
        u = u.substring(i + 3).toLowerCase(Locale.ROOT);
        int j = u.indexOf('/');
        if (j >= 0) u = u.substring(0, j);
        j = u.indexOf('?');
        if (j >= 0) u = u.substring(0, j);
        j = u.indexOf(':');
        if (j >= 0) u = u.substring(0, j);
        j = u.indexOf('@');
        if (j >= 0) u = u.substring(j + 1);
        return u.startsWith("www.") ? u.substring(4) : u;
    }

    static boolean hostIs(String host, String domain) {
        return host.equals(domain) || host.endsWith("." + domain);
    }


    public static String siteOf(String textOrUrl) {
        String h = hostOf(textOrUrl);
        if (h.length() == 0) return "";
        if (hostIs(h, "tiktok.com")) return TIKTOK;
        if (hostIs(h, "instagram.com")) return INSTAGRAM;
        if (hostIs(h, "youtube.com") || hostIs(h, "youtube-nocookie.com") || h.equals("youtu.be"))
            return YOUTUBE;
        return "";
    }

    public static boolean supported(String textOrUrl) { return siteOf(textOrUrl).length() > 0; }

    public static String siteLabel(String site) {
        if (TIKTOK.equals(site)) return "TikTok";
        if (INSTAGRAM.equals(site)) return "Instagram";
        if (YOUTUBE.equals(site)) return "YouTube";
        return "Link";
    }


    public static String failKind(int httpCode, String message) {
        String m = message == null ? "" : message.toLowerCase(Locale.ROOT);
        if (httpCode == 401 || m.contains("http 401") || m.contains("login") || m.contains("sign in"))
            return "login";
        if (httpCode == 403 || m.contains("http 403")) return "http403";
        if (httpCode == 404 || httpCode == 410 || m.contains("http 404") || m.contains("http 410"))
            return "gone";
        if (m.contains("private")) return "private";
        if (m.contains("cancelled") || m.contains("canceled")) return "cancelled";
        if (m.contains("no audio")) return "noaudio";
        if (m.contains("too big")) return "toobig";
        if (m.contains("unknownhost") || m.contains("timed out") || m.contains("timeout")
                || m.contains("failed to connect") || m.contains("unable to resolve"))
            return "network";
        return "none";
    }


    public static String titleOf(String resolved, String subject, String site) {
        String t = clean(resolved);
        if (t.length() > 0 && !t.equals(siteLabel(site))) return t;
        String s = clean(subject);

        if (s.length() > 0 && s.length() <= 90 && !s.toLowerCase(Locale.ROOT).contains("http"))
            return s;
        return t.length() > 0 ? t : siteLabel(site);
    }

    static String clean(String s) {
        if (s == null) return "";
        String t = s.replaceAll("\\s+", " ").trim();

        t = URL.matcher(t).replaceAll("").replaceAll("\\s+", " ").trim();
        return t;
    }


    public static String fileName(String title, String site, String ext) {
        String t = clean(title).replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ")
                .replaceAll("\\s+", " ").trim();
        if (t.length() == 0) t = siteLabel(site);
        if (t.length() > 56) t = t.substring(0, 56).trim();
        String e = ext == null ? "m4a" : ext.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        if (e.length() == 0) e = "m4a";
        return t + " (" + siteLabel(site) + ")." + e;
    }


    public static String keyOf(String url) {
        String u = urlOf(url);
        if (u.length() == 0) u = url == null ? "" : url.trim();
        String base = u, query = "";
        int q = u.indexOf('?');
        if (q >= 0) { base = u.substring(0, q); query = u.substring(q + 1); }
        StringBuilder keep = new StringBuilder();
        for (String kv : query.split("&")) {
            String k = kv.split("=", 2)[0].toLowerCase(Locale.ROOT);
            if (k.equals("v") || k.equals("list")) {
                if (keep.length() > 0) keep.append('&');
                keep.append(kv);
            }
        }
        String canon = base.toLowerCase(Locale.ROOT) + (keep.length() > 0 ? "?" + keep : "");
        int h = 0;
        for (int i = 0; i < canon.length(); i++) h = h * 31 + canon.charAt(i);
        return "nv256_" + Integer.toHexString(h) + "_" + canon.length();
    }


    public static String playId(long msId, String ext) {
        return "LOCAL_" + msId;
    }


    public static long frameDurUs(String mime, int sampleRate) {
        String m = mime == null ? "" : mime.toLowerCase(Locale.ROOT);
        int sr = sampleRate > 0 ? sampleRate : 44100;
        if (m.contains("mp4a") || m.contains("aac")) return 1024L * 1000000L / sr;
        if (m.contains("mpeg") || m.contains("mp3")) return 1152L * 1000000L / sr;
        if (m.contains("opus")) return 20000L;
        if (m.contains("amr")) return 20000L;
        if (m.contains("vorbis")) return 23220L;
        return 23220L;
    }


    public static boolean muxableMime(String mime, int sdk) {
        String m = mime == null ? "" : mime.toLowerCase(Locale.ROOT);
        if (m.equals("audio/mp4a-latm") || m.equals("audio/3gpp") || m.equals("audio/amr-wb"))
            return true;
        return m.equals("audio/opus") && sdk >= 29;
    }


    public static final class PtsFix {
        long shift, prevOut = -1, frameUs;
        boolean started;
        public PtsFix(long frameUs) { this.frameUs = frameUs > 0 ? frameUs : 23220L; }
        public long fix(long ptsUs) {
            if (!started) { started = true; shift = ptsUs; prevOut = 0; return 0; }
            long out = ptsUs - shift;
            long gap = out - prevOut;
            if (gap <= 0 || gap > Math.max(4L * frameUs, 250000L)) {
                out = prevOut + frameUs;
                shift = ptsUs - out;
            } else if (gap >= 5000L && gap < frameUs) {
                frameUs = gap;
            }
            prevOut = out;
            return out;
        }
    }
}
