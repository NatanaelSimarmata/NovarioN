package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * NovarioN 1.23 r2 task 21 (worker dic) — pure rules for the Dynamic Island expanded-card lyric settings.
 * No Android classes (unit-tested in qa153/dic).
 *  - 'Animasi lirik' for the card: the same 8 animations (Nv149DiPure A_FADE..A_BOX, incl. '3 baris').
 *  - 'Lirik / Terjemahan / Keduanya' (mode), 'Bahasa terjemahan' (the 7 codes of NovarionLocale.aiTargetCodes, the
 *    player's 'Bahasa target' picker), 'Warna lirik' (presets + custom).
 *  - Translation helpers: unique-line list, mapping back to every line, Google gtx response parser (same response
 *    shape GoogleTranslateService.parse reads), target-code mapping identical to GoogleTranslateService.fetchLine,
 *    cache key.
 */
final class Nv153DiCardPure {
    private Nv153DiCardPure() {}

    // ------------------------------------------------------------------ mode
    static final int M_LYR = 0, M_TR = 1, M_BOTH = 2, N_MODE = 3;

    static int normMode(int m) { return m >= 0 && m < N_MODE ? m : M_LYR; }

    /** Nova 13:10: 'Bahasa terjemahan' row shows for Terjemahan AND Keduanya. */
    static boolean showLang(int mode) { return normMode(mode) != M_LYR; }

    static boolean needsTranslation(int mode) { return normMode(mode) != M_LYR; }

    // ------------------------------------------------------------------ animation (card)
    /** Stored card animation (-1 = never chosen -> follows the floating panel's ly147_anim, the 1.12-1.23 behaviour). */
    static int cardAnim(int stored, int panelAnim) {
        if (stored >= 0 && stored < Nv149DiPure.N_ANIM) return stored;
        return Nv149DiPure.normAnim(panelAnim);
    }

    // ------------------------------------------------------------------ languages (the 7 choices of the player's 'Bahasa target')
    /** Exactly NovarionLocale.aiTargetCodes() (smali_classes4/com/novarion/music/utils/NovarionLocale.smali), same order. */
    static final String[] LANGS = {"id", "en", "en-GB", "fr", "hu", "ja", "zh-HK"};
    /** Native names (shown the same in every app language, like a language list). */
    static final String[] LANG_NAMES = {"Bahasa Indonesia", "English (US)", "English (UK)", "Fran\u00e7ais", "Magyar",
            "\u65e5\u672c\u8a9e", "\u4e2d\u6587\uff08\u9999\u6e2f\uff09"};

    static int langIndex(String code) {
        if (code == null) return -1;
        for (int i = 0; i < LANGS.length; i++) if (LANGS[i].equals(code)) return i;
        return -1;
    }

    /** Same as NovarionLocale.aiTarget: a known code stays, anything else -> "id". */
    static String normLang(String code) { return langIndex(code) >= 0 ? code : "id"; }

    /** DI language: own choice if set, else the player's translateLanguage (normalized), else "id". */
    static String effectiveLang(String own, String player) {
        if (langIndex(own) >= 0) return own;
        return normLang(player);
    }

    static String langName(String code) { int i = langIndex(code); return i < 0 ? LANG_NAMES[0] : LANG_NAMES[i]; }

    /** tl parameter exactly like GoogleTranslateService.fetchLine (he->iw, zh-hant/zh-tw->zh-TW, zh-hans/zh-cn->zh-CN, others as-is). */
    static String gtxTarget(String code) {
        if (code == null) return "id";
        String l = code.toLowerCase(Locale.ROOT);
        // first the 1.13 NovarioN mapping applied to the engine (Nv112.gtl): zh-HK -> zh-TW, en-XX -> en
        if (l.equals("zh-hk") || l.equals("zh_hk") || l.equals("zh-rhk")) return "zh-TW";
        if (l.startsWith("en-")) return "en";
        if (l.equals("he")) return "iw";
        if (l.equals("zh-hant") || l.equals("zh-tw")) return "zh-TW";
        if (l.equals("zh-hans") || l.equals("zh-cn") || l.equals("zh")) return "zh-CN";
        return code;
    }

    // ------------------------------------------------------------------ colours
    /** 0 = Bawaan (the card's 1.12-1.23 colour 0xF2FFFFFF). */
    static final int DEFAULT_COLOR = 0xF2FFFFFF;
    static final int[] PRESETS = {DEFAULT_COLOR, 0xFFFFE07A, 0xFF7DF9E1, 0xFF8FD3FF, 0xFFFF9ECF, 0xFFC9A7FF, 0xFFFFB067, 0xFFA8F07A};
    static final String[] PRESET_KEYS = {"dic153_c_def", "dic153_c_gold", "dic153_c_mint", "dic153_c_sky", "dic153_c_pink",
            "dic153_c_violet", "dic153_c_orange", "dic153_c_lime"};

    /** Stored colour: 0 = never chosen -> default. Alpha forced to at least 0xCC so lyrics stay readable. */
    static int normColor(int stored) {
        if (stored == 0) return DEFAULT_COLOR;
        int a = (stored >>> 24) & 0xFF;
        if (a < 0xCC) stored = (stored & 0x00FFFFFF) | 0xF2000000;
        return stored;
    }

    static int presetIndex(int color) {
        int c = normColor(color);
        for (int i = 0; i < PRESETS.length; i++) if (PRESETS[i] == c) return i;
        return -1;
    }

    /** HSV (h 0..360, s 0..1, v 0..1) -> opaque ARGB. Pure version of android.graphics.Color.HSVToColor. */
    static int hsv(float h, float s, float v) {
        h = ((h % 360f) + 360f) % 360f;
        s = Math.max(0f, Math.min(1f, s)); v = Math.max(0f, Math.min(1f, v));
        float c = v * s, x = c * (1 - Math.abs((h / 60f) % 2 - 1)), m = v - c;
        float r, g, b;
        if (h < 60) { r = c; g = x; b = 0; } else if (h < 120) { r = x; g = c; b = 0; } else if (h < 180) { r = 0; g = c; b = x; }
        else if (h < 240) { r = 0; g = x; b = c; } else if (h < 300) { r = x; g = 0; b = c; } else { r = c; g = 0; b = x; }
        int R = Math.round((r + m) * 255), G = Math.round((g + m) * 255), B = Math.round((b + m) * 255);
        return 0xFF000000 | (R << 16) | (G << 8) | B;
    }

    /** ARGB -> {h, s, v}. */
    static float[] toHsv(int col) {
        float r = ((col >> 16) & 255) / 255f, g = ((col >> 8) & 255) / 255f, b = (col & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        float h = 0;
        if (d > 0) {
            if (max == r) h = 60 * (((g - b) / d) % 6); else if (max == g) h = 60 * ((b - r) / d + 2); else h = 60 * ((r - g) / d + 4);
        }
        if (h < 0) h += 360;
        return new float[]{h, max == 0 ? 0 : d / max, max};
    }

    static String hex(int col) { return String.format(Locale.ROOT, "#%06X", col & 0xFFFFFF); }

    // ------------------------------------------------------------------ Keduanya sizes
    /** Keduanya: original 12 -> 9.5 sp (max 2 lines), translation 0.86 x original size (max 2 lines). */
    static final float BOTH_BASE_SP = 12f, BOTH_MIN_SP = 9.5f, BOTH_SUB_K = 0.86f;
    static final int BOTH_MAX_MAIN = 2, BOTH_MAX_SUB = 2;

    /** Slot height in Keduanya = 2 lines main + 2 lines translation (base sizes) + gap + room: fixed, so no jump per line. */
    static int bothSlotPx(float twoMainPx, float twoSubPx, float gapPx, float padPx) {
        return (int) Math.ceil(twoMainPx + twoSubPx + gapPx + 2 * padPx);
    }

    // ------------------------------------------------------------------ translation helpers
    /** Lines worth translating: not blank, not instrumental markers. */
    static boolean translatable(String s) { return !Nv149DiPure.blank(s) && s.trim().length() > 0; }

    /** Unique translatable texts (trimmed) in first-seen order; repeated choruses are sent once. */
    static List<String> unique(List<String> texts) {
        List<String> out = new ArrayList<String>();
        HashMap<String, Boolean> seen = new HashMap<String, Boolean>();
        for (String s : texts) {
            if (!translatable(s)) continue;
            String k = s.trim();
            if (seen.containsKey(k)) continue;
            seen.put(k, Boolean.TRUE);
            out.add(k);
        }
        return out;
    }

    /** Maps unique translations back to every line (null where blank / not translated). */
    static String[] mapBack(List<String> texts, Map<String, String> tr) {
        String[] out = new String[texts.size()];
        for (int i = 0; i < out.length; i++) {
            String s = texts.get(i);
            if (!translatable(s)) continue;
            String t = tr.get(s.trim());
            out[i] = t == null || t.trim().length() == 0 ? null : clean(t);
        }
        return out;
    }

    /** One display line: newlines -> space, collapsed spaces. */
    static String clean(String s) { return s == null ? null : s.replaceAll("[\\r\\n]+", " ").replaceAll("\\s{2,}", " ").trim(); }

    static int countMissing(List<String> texts, String[] tr) {
        int n = 0;
        for (int i = 0; i < texts.size(); i++) if (translatable(texts.get(i)) && (tr == null || i >= tr.length || tr[i] == null)) n++;
        return n;
    }

    /** Stable content hash of the lyric texts (FNV-1a 64), so a changed lyric source is a new cache entry. */
    static long textHash(List<String> texts) {
        long h = 0xcbf29ce484222325L;
        for (String s : texts) {
            String x = s == null ? "" : s;
            for (int i = 0; i < x.length(); i++) { h ^= x.charAt(i); h *= 0x100000001b3L; }
            h ^= 0x1F; h *= 0x100000001b3L;
        }
        return h;
    }

    static String cacheKey(String songId, String lang, List<String> texts) {
        return (songId == null ? "" : songId) + "|" + normLang(lang) + "|" + Long.toHexString(textHash(texts)) + "|" + texts.size();
    }

    /** File name for the disk cache (only [A-Za-z0-9_-]). */
    static String fileName(String key) {
        long h = 0xcbf29ce484222325L;
        for (int i = 0; i < key.length(); i++) { h ^= key.charAt(i); h *= 0x100000001b3L; }
        return "t" + Long.toHexString(h) + ".txt";
    }

    /** Disk format: line 1 "v1|key|n", then n lines (empty = none). Translations never contain newlines (clean()). */
    static String encode(String key, String[] tr) {
        StringBuilder sb = new StringBuilder();
        sb.append("v1|").append(key.replace('\n', ' ')).append('|').append(tr.length).append('\n');
        for (String s : tr) sb.append(s == null ? "" : clean(s)).append('\n');
        return sb.toString();
    }

    /** null if the file is for another key / malformed. */
    static String[] decode(String key, String data) {
        if (data == null) return null;
        String[] rows = data.split("\n", -1);
        if (rows.length < 1) return null;
        String head = rows[0];
        String want = "v1|" + key.replace('\n', ' ') + "|";
        if (!head.startsWith(want)) return null;
        int n;
        try { n = Integer.parseInt(head.substring(want.length()).trim()); } catch (Throwable t) { return null; }
        if (n < 0 || rows.length < n + 1) return null;
        String[] out = new String[n];
        for (int i = 0; i < n; i++) out[i] = rows[i + 1].length() == 0 ? null : rows[i + 1];
        return out;
    }

    // ------------------------------------------------------------------ gtx response parser
    /**
     * Same result as GoogleTranslateService.parse(json, fallback, false): concatenation of element[0] of every
     * sub-array of the first top-level array, trimmed; null if empty / not that shape. Minimal JSON reader (strings
     * with escapes, nested arrays, numbers, null/true/false).
     */
    static String parseGtx(String json) {
        if (json == null) return null;
        try {
            int[] p = {0};
            Object root = val(json, p);
            if (!(root instanceof List)) return null;
            List r = (List) root;
            if (r.isEmpty() || !(r.get(0) instanceof List)) return null;
            StringBuilder sb = new StringBuilder();
            for (Object seg : (List) r.get(0)) {
                if (seg instanceof List && !((List) seg).isEmpty() && ((List) seg).get(0) instanceof String) sb.append((String) ((List) seg).get(0));
            }
            String s = sb.toString().trim();
            return s.length() == 0 ? null : s;
        } catch (Throwable t) { return null; }
    }

    private static void ws(String s, int[] p) { while (p[0] < s.length() && Character.isWhitespace(s.charAt(p[0]))) p[0]++; }

    private static Object val(String s, int[] p) {
        ws(s, p);
        if (p[0] >= s.length()) throw new IllegalArgumentException("eof");
        char c = s.charAt(p[0]);
        if (c == '[') {
            p[0]++;
            List<Object> l = new ArrayList<Object>();
            ws(s, p);
            if (p[0] < s.length() && s.charAt(p[0]) == ']') { p[0]++; return l; }
            while (true) {
                ws(s, p);
                if (p[0] < s.length() && (s.charAt(p[0]) == ',' || s.charAt(p[0]) == ']')) l.add(null);   // sparse ",,"
                else l.add(val(s, p));
                ws(s, p);
                if (p[0] >= s.length()) throw new IllegalArgumentException("eof");
                char d = s.charAt(p[0]++);
                if (d == ']') return l;
                if (d != ',') throw new IllegalArgumentException("sep");
            }
        }
        if (c == '{') {   // objects are skipped (not used by the gtx text segments)
            int depth = 0; boolean str = false;
            for (; p[0] < s.length(); p[0]++) {
                char d = s.charAt(p[0]);
                if (str) { if (d == '\\') p[0]++; else if (d == '"') str = false; continue; }
                if (d == '"') str = true; else if (d == '{') depth++; else if (d == '}') { depth--; if (depth == 0) { p[0]++; return null; } }
            }
            throw new IllegalArgumentException("eof");
        }
        if (c == '"') {
            p[0]++;
            StringBuilder sb = new StringBuilder();
            while (p[0] < s.length()) {
                char d = s.charAt(p[0]++);
                if (d == '"') return sb.toString();
                if (d == '\\') {
                    char e = s.charAt(p[0]++);
                    switch (e) {
                        case 'n': sb.append('\n'); break;
                        case 't': sb.append('\t'); break;
                        case 'r': sb.append('\r'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'u': sb.append((char) Integer.parseInt(s.substring(p[0], p[0] + 4), 16)); p[0] += 4; break;
                        default: sb.append(e);
                    }
                } else sb.append(d);
            }
            throw new IllegalArgumentException("eof");
        }
        int st = p[0];
        while (p[0] < s.length() && ",]}".indexOf(s.charAt(p[0])) < 0 && !Character.isWhitespace(s.charAt(p[0]))) p[0]++;
        String tok = s.substring(st, p[0]);
        if (tok.equals("null")) return null;
        if (tok.equals("true")) return Boolean.TRUE;
        if (tok.equals("false")) return Boolean.FALSE;
        return Double.valueOf(tok);
    }

    // ------------------------------------------------------------------ request pacing
    /** Retry delay after a failed line (ms): 0.5 s, 1.5 s; null = give up (2 tries + first). */
    static long retryDelay(int attempt) { return attempt == 0 ? 500 : attempt == 1 ? 1500 : -1; }

    /** After a failed/partial song: when may it be tried again in this session (ms after the failure)? max 3 rounds. */
    static long againAfter(int rounds) { return rounds <= 0 ? 0 : rounds == 1 ? 60000L : rounds == 2 ? 300000L : -1; }
}
