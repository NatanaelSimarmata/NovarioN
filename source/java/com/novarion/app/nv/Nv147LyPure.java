package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;


final class Nv147LyPure {
    private Nv147LyPure() {}


    static final String AUTO = "auto";


    static final String[] PROVIDERS = Nv149LyPure.ORDER;


    static final String[] NAMES = Nv149LyPure.NAMES;

    static String fallbackName(String key) {
        if (key == null) return "";
        for (int i = 0; i < PROVIDERS.length; i++) if (PROVIDERS[i].equals(key)) return NAMES[i];
        return key;
    }


    static final int ANIM_COUNT = 8;
    static final int A_FADE = 0, A_SCROLL = 6;

    static final String[] ANIM_KEYS = {"lv121_a_fade", "lv121_a_type", "lv121_a_pop", "lv121_a_slide", "lv121_a_karaoke",
            "an122_big", "an122_scroll", "an122_box"};
    static final int DEFAULT_ANIM = A_FADE;


    static String normSrc(String saved, List<String> keys) {
        if (saved == null || saved.length() == 0 || AUTO.equals(saved)) return AUTO;
        if (keys != null) for (String k : keys) if (saved.equals(k)) return saved;
        return AUTO;
    }

    static int normAnim(int a) { return a >= 0 && a < ANIM_COUNT ? a : DEFAULT_ANIM; }


    static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");

    static boolean timed(String s) { return s != null && STAMP.matcher(s).find(); }


    static boolean usable(String s) {
        if (s == null) return false;
        String t = s.trim();
        if (t.length() == 0) return false;
        if (t.startsWith("LYRICS_NOT_FOUND") || t.startsWith("STORED_NOT_FOUND")) return false;
        String l = t.toLowerCase(java.util.Locale.ROOT);
        return !(l.equals("not found") || l.equals("null"));
    }


    static String pick(List<String> c) {
        if (c == null) return null;
        String plain = null;
        for (String s : c) {
            if (!usable(s)) continue;
            if (timed(s)) return s;
            if (plain == null) plain = s;
        }
        return plain;
    }


    static List<String> plainRows(String raw) {
        List<String> o = new ArrayList<String>();
        if (raw == null) return o;
        for (String r : raw.replace("\r", "").split("\n")) {
            String t = r.trim();
            if (t.length() == 0) continue;
            if (t.matches("^\\[[a-zA-Z]+:.*\\]$")) continue;
            if (t.startsWith("<") && t.endsWith(">")) continue;
            t = STAMP.matcher(t).replaceAll("").replaceAll("\\{[^}]*\\}", "").replaceFirst("^\\s*v\\d+:\\s*", "").trim();
            if (t.length() > 0) o.add(t);
        }
        return o;
    }


    static int lineAt(long[] starts, long ms) {
        if (starts == null || starts.length == 0 || ms < starts[0]) return -1;
        int lo = 0, hi = starts.length - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (starts[mid] <= ms) lo = mid; else hi = mid - 1;
        }
        return lo;
    }


    static final long USER_SCROLL_HOLD_MS = 3000;
    static boolean autoScroll(long lastUserTouch, long now) { return lastUserTouch <= 0 || now - lastUserTouch >= USER_SCROLL_HOLD_MS; }


    static long frameDelay(boolean visible, boolean playing) {
        if (!visible) return -1;
        return playing ? 33 : 250;
    }


    static int scrollFor(int rowTop, int rowH, int viewH, int contentH) {
        int y = rowTop + rowH / 2 - Math.round(viewH * 0.4f);
        int max = Math.max(0, contentH - viewH);
        return y < 0 ? 0 : (y > max ? max : y);
    }


    static long seekFor(long lineStart) { return Math.max(0L, lineStart); }


    static String key(String songId, String src) { return (songId == null ? "" : songId) + "\u0001" + (src == null ? AUTO : src); }
}
