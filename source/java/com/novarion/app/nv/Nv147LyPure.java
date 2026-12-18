package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * NovarioN 1.10 vc47 (worker ly, task 7) — pure decisions for the floating lyrics panel (Nv147Ly).
 * No Android types, so qa147/ly can test it on the VM.
 */
final class Nv147LyPure {
    private Nv147LyPure() {}

    /** "Sumber lirik" default = what the app's player shows (stored lyrics of the song). */
    static final String AUTO = "auto";

    /**
     * Fallback list of the lyrics providers (registry keys) in the fixed best-first order of 1.12 vc49 (17 = 12 original
     * + 5 ours). At runtime the live registry (providerMap, already in this order via Nv149Ly.registry) is used.
     */
    static final String[] PROVIDERS = Nv149LyPure.ORDER;

    /** Display names = each provider's getName() (used if getName() can't be called). */
    static final String[] NAMES = Nv149LyPure.NAMES;

    static String fallbackName(String key) {
        if (key == null) return "";
        for (int i = 0; i < PROVIDERS.length; i++) if (PROVIDERS[i].equals(key)) return NAMES[i];
        return key;
    }

    /** Animations of Buat Proyek › Video (Nv122LvR.A_FADE..A_BOX, N_ANIM = 8), same order as the editor chips. */
    static final int ANIM_COUNT = 8;
    static final int A_FADE = 0, A_SCROLL = 6;
    /** Name keys of the editor chips (Nv122Ed.animRow), so the names are exactly the editor's. */
    static final String[] ANIM_KEYS = {"lv121_a_fade", "lv121_a_type", "lv121_a_pop", "lv121_a_slide", "lv121_a_karaoke",
            "an122_big", "an122_scroll", "an122_box"};
    static final int DEFAULT_ANIM = A_FADE;   // the editor's default (St.anim = A_FADE)

    /** Saved source -> valid source: unknown / removed provider -> AUTO. */
    static String normSrc(String saved, List<String> keys) {
        if (saved == null || saved.length() == 0 || AUTO.equals(saved)) return AUTO;
        if (keys != null) for (String k : keys) if (saved.equals(k)) return saved;
        return AUTO;
    }

    static int normAnim(int a) { return a >= 0 && a < ANIM_COUNT ? a : DEFAULT_ANIM; }

    // ------------------------------------------------------------------ lyric text
    static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");

    static boolean timed(String s) { return s != null && STAMP.matcher(s).find(); }

    /** Same idea as Nv121Lrc.notFound: empty or the app's "not found" marker. */
    static boolean usable(String s) {
        if (s == null) return false;
        String t = s.trim();
        if (t.length() == 0) return false;
        if (t.startsWith("LYRICS_NOT_FOUND") || t.startsWith("STORED_NOT_FOUND")) return false;
        String l = t.toLowerCase(java.util.Locale.ROOT);
        return !(l.equals("not found") || l.equals("null"));
    }

    /** Best of several candidates from one provider: first timed one, else first usable plain text, else null. */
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

    /** Plain lyrics -> rows (LRC tags, word rows and blank lines removed, stray stamps stripped). */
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

    // ------------------------------------------------------------------ playback following
    /** Index of the line playing at ms (-1 before the first line). starts ascending. Binary search. */
    static int lineAt(long[] starts, long ms) {
        if (starts == null || starts.length == 0 || ms < starts[0]) return -1;
        int lo = 0, hi = starts.length - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (starts[mid] <= ms) lo = mid; else hi = mid - 1;
        }
        return lo;
    }

    /** Auto-scroll to the current line unless the user scrolled the list in the last 3 s. */
    static final long USER_SCROLL_HOLD_MS = 3000;
    static boolean autoScroll(long lastUserTouch, long now) { return lastUserTouch <= 0 || now - lastUserTouch >= USER_SCROLL_HOLD_MS; }

    /** Frame delay: ~30 fps while visible and playing, 4 fps paused, none when closed (-1 = stop). */
    static long frameDelay(boolean visible, boolean playing) {
        if (!visible) return -1;
        return playing ? 33 : 250;
    }

    /** Scroll y that puts a row (top y, height h) at ~40 % of the viewport. */
    static int scrollFor(int rowTop, int rowH, int viewH, int contentH) {
        int y = rowTop + rowH / 2 - Math.round(viewH * 0.4f);
        int max = Math.max(0, contentH - viewH);
        return y < 0 ? 0 : (y > max ? max : y);
    }

    /** Seek target for a tapped line (never negative). */
    static long seekFor(long lineStart) { return Math.max(0L, lineStart); }

    /** Cache key per song + source. */
    static String key(String songId, String src) { return (songId == null ? "" : songId) + "\u0001" + (src == null ? AUTO : src); }
}
