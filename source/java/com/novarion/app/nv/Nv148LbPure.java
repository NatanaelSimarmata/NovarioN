package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;


final class Nv148LbPure {
    private Nv148LbPure() {}

    static final long FOUR_MIN = 240000L;
    static final int QUEUE_MAX = 500, BATCH = 50;


    static long threshold(long durMs) { return durMs > 0 ? Math.min(durMs / 2, FOUR_MIN) : FOUR_MIN; }
    static boolean counts(long playedMs, long durMs) { return playedMs >= threshold(durMs); }


    static String cleanToken(String s) {
        if (s == null) return "";
        s = s.trim();
        if (s.regionMatches(true, 0, "Token ", 0, 6)) s = s.substring(6).trim();
        return s;
    }
    static boolean looksLikeToken(String s) { return s != null && s.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"); }

    static String esc(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default: if (c < 0x20) b.append(String.format("\\u%04x", (int) c)); else b.append(c);
            }
        }
        return b.toString();
    }


    static String listen(long listenedAtSec, String artist, String title, String album, long durMs, String videoId) {
        StringBuilder b = new StringBuilder("{");
        if (listenedAtSec > 0) b.append("\"listened_at\":").append(listenedAtSec).append(',');
        b.append("\"track_metadata\":{\"artist_name\":\"").append(esc(artist)).append("\",\"track_name\":\"").append(esc(title)).append('"');
        if (album != null && album.length() > 0) b.append(",\"release_name\":\"").append(esc(album)).append('"');
        b.append(",\"additional_info\":{\"media_player\":\"NovarioN\",\"submission_client\":\"NovarioN\",\"music_service\":\"youtube.com\"");
        if (durMs > 0) b.append(",\"duration_ms\":").append(durMs);
        if (videoId != null && videoId.length() > 0 && !videoId.startsWith("~")) b.append(",\"origin_url\":\"https://music.youtube.com/watch?v=").append(esc(videoId)).append('"');
        b.append("}}}");
        return b.toString();
    }

    static String payload(String type, List<String> listens) {
        StringBuilder b = new StringBuilder("{\"listen_type\":\"").append(type).append("\",\"payload\":[");
        for (int i = 0; i < listens.size(); i++) { if (i > 0) b.append(','); b.append(listens.get(i)); }
        return b.append("]}").toString();
    }


    static List<String> parseQueue(String s) {
        List<String> l = new ArrayList<String>();
        if (s == null) return l;
        for (String x : s.split("\n")) if (x.startsWith("{") && x.endsWith("}")) l.add(x);
        return l;
    }
    static String joinQueue(List<String> l) {
        int from = Math.max(0, l.size() - QUEUE_MAX);
        StringBuilder b = new StringBuilder();
        for (int i = from; i < l.size(); i++) { if (b.length() > 0) b.append('\n'); b.append(l.get(i)); }
        return b.toString();
    }


    static String validUser(String json) {
        if (json == null || !json.replace(" ", "").contains("\"valid\":true")) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"user_name\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }


    static final int DONE = 0, RETRY = 1, DROP = 2, BAD_TOKEN = 3;
    static int outcome(int http) {
        if (http >= 200 && http < 300) return DONE;
        if (http == 401) return BAD_TOKEN;
        if (http == 400) return DROP;
        return RETRY;
    }


    static long backoff(int n) { long d = 30000L << Math.min(6, Math.max(0, n)); return Math.min(d, 1800000L); }
}
