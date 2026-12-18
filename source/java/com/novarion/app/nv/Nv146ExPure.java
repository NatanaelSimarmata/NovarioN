package com.novarion.app.nv;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * NovarioN 1.09 vc46 worker "ex" (task 9, Jelajahi picture cards): pure logic, no Android classes, so it is testable
 * on the VM (qa146/ex). Category colours, Indonesian/6-language mood names, fallback icon choice, cover-cache entries,
 * duotone tint parameters and the "near the screen" test used for lazy loading.
 */
public final class Nv146ExPure {
    private Nv146ExPure() {}

    // ------------------------------------------------------------------ colours
    /** Rich Spotify-like colours (white bold text stays readable on all of them). */
    static final int[] PALETTE = {
            0xFFE13300, 0xFF1E3264, 0xFF8D67AB, 0xFFE8115B, 0xFF148A08, 0xFFBA5D07, 0xFF509BF5, 0xFF27856A,
            0xFFAF2896, 0xFF0D73EC, 0xFF777777, 0xFFDC148C, 0xFF477D95, 0xFFE91429, 0xFF8C1932, 0xFF006450,
            0xFFB49BC8, 0xFF7358FF, 0xFFF59B23, 0xFF608108};

    /** Fixed colours for the built-in genre tiles (GenreTile.label is a constant, language independent). */
    static final Map<String, Integer> GENRE = new HashMap<String, Integer>();
    static {
        g("pop", 0xFFE8115B); g("dangdut", 0xFFE13300); g("hip hop", 0xFFBA5D07); g("rock", 0xFFE91429);
        g("indie", 0xFF608108); g("jazz", 0xFF1E3264); g("r&b", 0xFF8C1932); g("k-pop", 0xFFDC148C);
        g("j-pop", 0xFF509BF5); g("edm", 0xFF7358FF); g("koplo", 0xFFF59B23); g("reggae", 0xFF27856A);
        g("blues", 0xFF0D73EC); g("country", 0xFFA56752); g("akustik", 0xFF477D95); g("acoustic", 0xFF477D95);
        g("metal", 0xFF5F5F5F); g("klasik", 0xFF7D4B32); g("classical", 0xFF7D4B32); g("latin", 0xFFE1118C);
        g("soundtrack", 0xFF283EA3); g("lo-fi", 0xFF9C7FBF); g("keroncong", 0xFF006450);
    }
    private static void g(String k, int c) { GENRE.put(k, c); }

    static String norm(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    /** Stable FNV-1a hash (String.hashCode would also be stable, but FNV spreads short keys better). */
    static int fnv(String s) {
        int h = 0x811C9DC5;
        for (int i = 0; i < s.length(); i++) { h ^= s.charAt(i); h *= 0x01000193; }
        return h;
    }

    static int paletteColor(String key) {
        int i = (fnv(norm(key)) & 0x7FFFFFFF) % PALETTE.length;
        return PALETTE[i];
    }

    /** YouTube Music gives moods a "leftStripeColor" (stored by NvYtm.navButton as decimal text in Item.subtitle). */
    static int ytColor(String subtitle) {
        if (subtitle == null) return 0;
        try {
            long v = Long.parseLong(subtitle.trim());
            if (v == 0) return 0;
            int c = (int) v;
            if ((c & 0xFF000000) == 0) c |= 0xFF000000;
            return c;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Mood colour: YouTube's own colour when present, else hash palette of the stable key. */
    static int moodColor(String ytSubtitle, String key) {
        int c = ytColor(ytSubtitle);
        return c != 0 ? c : paletteColor(key);
    }

    static int genreColor(String label) {
        Integer c = GENRE.get(norm(label));
        return c != null ? c : paletteColor("genre:" + label);
    }

    // ------------------------------------------------------------------ mood names (en, id, fr, hu, ja, zh)
    static final Map<String, String[]> MOOD = new HashMap<String, String[]>();
    static final Map<String, String> ALIAS = new HashMap<String, String>();
    static {
        m("chill", "Chill", "Santai", "Détente", "Lazítás", "チル", "放鬆心情");
        m("commute", "Commute", "Bepergian", "Trajets", "Ingázás", "通勤", "通勤");
        m("energize", "Energize", "Semangat!", "Énergie", "Energia", "元気が出る", "提神醒腦");
        m("feel good", "Feel good", "Merasa senang", "Bonne humeur", "Jókedv", "気分を上げる", "輕鬆愉快");
        m("focus", "Focus", "Fokus", "Concentration", "Fókusz", "集中", "專注");
        m("gaming", "Gaming", "Gaming", "Jeux vidéo", "Gaming", "ゲーム", "打機");
        m("party", "Party", "Pesta", "Fête", "Buli", "パーティー", "派對");
        m("romance", "Romance", "Romantis", "Romance", "Romantika", "ロマンス", "浪漫愛情");
        m("sad", "Sad", "Sedih", "Tristesse", "Szomorú", "切ない気分", "傷感");
        m("sleep", "Sleep", "Tidur", "Sommeil", "Alvás", "睡眠", "舒眠");
        m("workout", "Workout", "Olah Raga", "Sport", "Edzés", "ワークアウト", "健身");
        m("christmas", "Christmas", "Natal", "Noël", "Karácsony", "クリスマス", "聖誕節");
        m("hanukkah", "Hanukkah", "Hanukkah", "Hanoukka", "Hanuka", "ハヌカ", "光明節");
        m("summer", "Summer", "Musim panas", "Été", "Nyár", "夏", "夏日");
        m("travel", "Travel", "Perjalanan", "Voyage", "Utazás", "旅行", "旅行");
        m("happy", "Happy", "Bahagia", "Joyeux", "Vidám", "ハッピー", "快樂");
        m("relax", "Relax", "Rileks", "Relax", "Pihenés", "リラックス", "放鬆");
        m("study", "Study", "Belajar", "Étudier", "Tanulás", "勉強", "學習");   // r23 task 10: 12th mood
        // best-effort aliases: titles YouTube may already return localized (when the English name is not known yet)
        a("energy", "energize"); a("energise", "energize"); a("feel-good", "feel good"); a("feelgood", "feel good");
        a("santai", "chill"); a("bepergian", "commute"); a("perjalanan pulang pergi", "commute");
        a("energi", "energize"); a("semangat", "energize"); a("semangat!", "energize"); a("penyemangat", "energize");
        a("merasa senang", "feel good"); a("suasana hati baik", "feel good"); a("ceria", "feel good"); a("bikin senang", "feel good");
        a("fokus", "focus"); a("konsentrasi", "focus"); a("game", "gaming"); a("main game", "gaming");
        a("pesta", "party"); a("romantis", "romance"); a("romansa", "romance"); a("cinta", "romance");
        a("sedih", "sad"); a("galau", "sad"); a("tidur", "sleep"); a("olahraga", "workout"); a("olah raga", "workout");
        a("latihan", "workout"); a("natal", "christmas");
    }
    private static void m(String k, String en, String id, String fr, String hu, String ja, String zh) {
        MOOD.put(k, new String[]{en, id, fr, hu, ja, zh});
    }
    private static void a(String alias, String k) { ALIAS.put(alias, k); }

    /** Canonical mood key for an English name (preferred) or a title; null when unknown. */
    static String moodKey(String english, String title) {
        String e = norm(english);
        if (MOOD.containsKey(e)) return e;
        if (ALIAS.containsKey(e)) return ALIAS.get(e);
        String t = norm(title);
        if (MOOD.containsKey(t)) return t;
        if (ALIAS.containsKey(t)) return ALIAS.get(t);
        return null;
    }

    /** col: 0 en, 1 id, 2 fr, 3 hu, 4 ja, 5 zh (Nv105T.col()). null = unknown mood (caller keeps its old logic). */
    static String moodName(String english, String title, int col) {
        String k = moodKey(english, title);
        if (k == null) return null;
        String[] v = MOOD.get(k);
        if (col < 0 || col >= v.length) col = 0;
        return v[col];
    }

    // ------------------------------------------------------------------ fallback icons (drawn by Nv146ExCard)
    static final int IC_NOTE = 0, IC_MOON = 1, IC_HEART = 2, IC_BOLT = 3, IC_PAD = 4, IC_STAR = 5, IC_WAVE = 6,
            IC_TARGET = 7, IC_DROP = 8, IC_ROAD = 9;

    static int icon(String key) {
        String k = moodKey(key, key);
        if (k == null) k = norm(key);
        if (k.equals("sleep")) return IC_MOON;
        if (k.equals("romance") || k.equals("r&b")) return IC_HEART;
        if (k.equals("workout") || k.equals("energize") || k.equals("edm") || k.equals("metal") || k.equals("rock")) return IC_BOLT;
        if (k.equals("gaming")) return IC_PAD;
        if (k.equals("party") || k.equals("feel good") || k.equals("happy") || k.equals("christmas") || k.equals("k-pop")
                || k.equals("j-pop") || k.equals("pop") || k.equals("dangdut") || k.equals("koplo")) return IC_STAR;
        if (k.equals("chill") || k.equals("relax") || k.equals("lo-fi") || k.equals("reggae") || k.equals("summer")) return IC_WAVE;
        if (k.equals("focus")) return IC_TARGET;
        if (k.equals("sad") || k.equals("blues")) return IC_DROP;
        if (k.equals("commute") || k.equals("travel") || k.equals("country")) return IC_ROAD;
        return IC_NOTE;
    }

    // ------------------------------------------------------------------ cover cache entries ("<ts>|<url>", url "-" = failed)
    static final long OK_TTL = 3L * 24 * 3600 * 1000;   // a found cover is reused for 3 days
    static final long FAIL_TTL = 2L * 60 * 1000;         // a failed/empty lookup is retried after 2 minutes

    static String encode(String url, long ts) { return ts + "|" + (url == null || url.isEmpty() ? "-" : url); }

    /** Returns {tsString, url} or null if malformed. url "-" means failed. */
    static String[] decode(String s) {
        if (s == null) return null;
        int i = s.indexOf('|');
        if (i <= 0 || i == s.length() - 1) return null;
        try { Long.parseLong(s.substring(0, i)); } catch (NumberFormatException e) { return null; }
        return new String[]{s.substring(0, i), s.substring(i + 1)};
    }

    /** Usable entry: the cover url ("" = known failure still fresh); null = must (re)fetch. */
    static String fresh(String entry, long now) {
        String[] d = decode(entry);
        if (d == null) return null;
        long ts = Long.parseLong(d[0]);
        boolean fail = "-".equals(d[1]);
        long age = now - ts;
        if (age < 0) return null;                       // clock went back: refetch
        if (fail) return age < FAIL_TTL ? "" : null;
        return age < OK_TTL ? d[1] : null;
    }

    /** YouTube thumbnail url resized to px (same rule as NvUtil.big, testable here). */
    static String sized(String url, int px) {
        if (url == null) return null;
        return url.replaceAll("=w\\d+-h\\d+", "=w" + px + "-h" + px);
    }

    // ------------------------------------------------------------------ drawing math
    /** Duotone tint: 4x5 ColorMatrix rows mapping luminance 0..1 to colour*0.16 .. mix(colour, white, 0.30). */
    static float[] duotone(int color) {
        float[] m = new float[20];
        int[] ch = {(color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF};
        for (int r = 0; r < 3; r++) {
            float lo = ch[r] * 0.16f;
            float hi = ch[r] + (255 - ch[r]) * 0.30f;
            float k = (hi - lo) / 255f;
            m[r * 5] = 0.299f * k;
            m[r * 5 + 1] = 0.587f * k;
            m[r * 5 + 2] = 0.114f * k;
            m[r * 5 + 3] = 0f;
            m[r * 5 + 4] = lo;
        }
        m[18] = 1f; // alpha unchanged
        return m;
    }

    /** Apply the duotone matrix to one opaque RGB pixel (tests). */
    static int applyDuotone(float[] m, int rgb) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        int[] o = new int[3];
        for (int i = 0; i < 3; i++) {
            float v = m[i * 5] * r + m[i * 5 + 1] * g + m[i * 5 + 2] * b + m[i * 5 + 4];
            o[i] = Math.max(0, Math.min(255, Math.round(v)));
        }
        return 0xFF000000 | (o[0] << 16) | (o[1] << 8) | o[2];
    }

    static int darker(int c, float f) {
        int r = Math.round(((c >> 16) & 0xFF) * f), g = Math.round(((c >> 8) & 0xFF) * f), b = Math.round((c & 0xFF) * f);
        return (c & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    /** Lazy load window: card top (screen y) and height vs screen height; one card of look-ahead each way. */
    static boolean nearScreen(int top, int h, int screenH) {
        if (h <= 0 || screenH <= 0) return false;
        return top < screenH + h && top + h > -h;
    }

    /** Card height from width (reference cards are ~314 x 182). */
    static int cardHeight(int w) { return Math.round(w * 0.58f); }

    /** Strip a leading emoji/symbol run (NvGenre.header() = "🎵 Semua Musik"). */
    static String plainHeader(String s) {
        if (s == null) return "";
        int i = 0;
        while (i < s.length()) {
            int cp = s.codePointAt(i);
            if (Character.isLetterOrDigit(cp)) break;
            i += Character.charCount(cp);
        }
        return s.substring(i).trim();
    }
}
