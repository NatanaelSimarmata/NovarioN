package com.novarion.app.nv;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;


final class Nv158AiPure {
    private Nv158AiPure() {}


    static final int K_NONE = 0, K_FAV = 1, K_WEEK = 2, K_MONTH = 3, K_TOP = 4, K_DL = 5, K_LOCAL = 6,
            K_HIST = 7, K_UP = 8, K_LIB = 9, K_PL_GENERIC = 10, K_PL_NAMED = 11;

    static final class Hit {
        final int kind; final boolean shuffle; final String plName;
        Hit(int kind, boolean shuffle, String plName) { this.kind = kind; this.shuffle = shuffle; this.plName = plName; }
        public String toString() { return "Hit(" + kind + (shuffle ? ",shuffle" : "") + (plName != null ? "," + plName : "") + ")"; }
    }


    static String norm(String s) {
        if (s == null) return "";
        String x = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        x = x.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        return x.replaceAll("\\s+", " ");
    }


    static final String[][] ALIAS = {
        {},

        {"favorit", "favorite", "favourite", "favorites", "favourites", "lagu favorit", "favorite music",
         "favourite music", "musik favorit", "lagu disukai", "disukai", "liked", "liked songs", "lagu kesukaan",
         "kesukaan", "my favorite music", "my favourite music", "favorit saya", "lagu favorit saya"},

        {"mingguan", "terpopuler mingguan", "weekly", "weekly top", "top mingguan", "playlist mingguan",
         "terpopuler minggu ini", "minggu ini", "weekly most played", "most played this week"},

        {"bulanan", "terpopuler bulanan", "monthly", "monthly top", "top bulanan", "playlist bulanan",
         "terpopuler bulan ini", "bulan ini", "monthly most played", "most played this month"},

        {"teratas", "teratas 70", "teratas saya", "top 70", "my top 70", "lagu teratas", "top songs",
         "terpopuler", "paling sering diputar", "most played", "top"},

        {"unduhan", "downloads", "downloaded", "downloaded songs", "lagu unduhan", "lagu diunduh", "diunduh",
         "lagu offline", "offline", "download"},

        {"musik lokal", "local music", "lagu lokal", "di perangkat", "musik di perangkat", "lagu di perangkat",
         "on device", "device songs", "local songs", "musik di hp", "lagu di hp"},

        {"riwayat", "history", "riwayat putar", "riwayat pemutaran", "recently played", "terakhir diputar",
         "baru diputar", "lagu terakhir diputar", "recent"},

        {"diunggah", "uploaded", "unggahan", "uploaded songs", "lagu diunggah"},

        {"perpustakaan", "library", "lagu saya", "my songs", "koleksi saya", "my library", "semua lagu saya"},

        {"playlist", "playlist saya", "my playlist", "my playlists", "playlists", "playlist buatan",
         "playlist buatanku", "buatan saya", "playlistku", "daftar putar", "daftar putar saya"},
    };

    static int aliasKind(String n) {
        for (int k = 1; k < ALIAS.length; k++)
            for (String a : ALIAS[k]) if (a.equals(n)) return k;
        return K_NONE;
    }


    static String stripPossessive(String n) {
        String s = " " + n + " ";
        s = s.replace(" saya ", " ").replace(" my ", " ").replace(" milik saya ", " ").replace(" aku ", " ");
        s = s.trim().replaceAll("\\s+", " ");
        if (s.endsWith("ku") && s.length() > 3 && aliasKind(s) == K_NONE) {
            String t = s.substring(0, s.length() - 2).trim();
            if (aliasKind(t) != K_NONE) s = t;
        }
        return s;
    }

    static final String[] VERBS = {"putarkan", "putar", "puterin", "putarin", "mainkan", "play", "open", "buka",
            "setel", "nyalakan", "dengarkan", "listen to", "putar lagu", "play song"};


    static Hit parseCommand(String raw, List<String> playlistNames) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        if (trimmed.endsWith("?") || trimmed.length() > 120) return null;
        String s = norm(Nv143AiCmd.norm(raw));
        if (s.length() == 0) return null;
        if (s.matches("^(apa|apakah|kenapa|mengapa|siapa|bagaimana|gimana|berapa|kapan|dimana|di mana|what|who|why|how|when|where|which|can you|bisakah)\\b.*")) return null;
        boolean verb = false;
        for (String v : VERBS) {
            if (s.equals(v)) return null;
            if (s.startsWith(v + " ")) { s = s.substring(v.length()).trim(); verb = true; break; }
        }
        return matchRemainder(s, playlistNames, verb);
    }


    static Hit matchQuery(String query, List<String> playlistNames) {
        if (query == null) return null;
        String s = norm(query);
        for (String v : VERBS) if (s.startsWith(v + " ")) { s = s.substring(v.length()).trim(); break; }
        return matchRemainder(s, playlistNames, true);
    }

    static Hit matchRemainder(String s0, List<String> playlistNames, boolean verb) {
        String s = s0;
        boolean shuffle = false;

        for (String w : new String[]{"acak", "shuffle", "shuffled", "random", "secara acak"}) {
            if (s.equals(w)) return null;
            if (s.startsWith(w + " ")) { shuffle = true; s = s.substring(w.length()).trim(); }
            if (s.endsWith(" " + w)) { shuffle = true; s = s.substring(0, s.length() - w.length()).trim(); }
        }

        String[] tries = {s, stripPossessive(s)};
        for (String t : tries) {
            int k = aliasKind(t);
            if (k != K_NONE) return new Hit(k, shuffle, null);
        }

        String t = s;
        for (String p : new String[]{"the ", "lagu ", "musik ", "song ", "songs "})
            if (t.startsWith(p) && aliasKind(t.substring(p.length())) == K_NONE && matchPlaylist(t.substring(p.length()), playlistNames) == null)
                t = t.substring(p.length()).trim();
        if (!t.equals(s)) {
            int k = aliasKind(stripPossessive(t));
            if (k != K_NONE) return new Hit(k, shuffle, null);
        }

        if (verb) {
            String name = matchPlaylist(s, playlistNames);
            if (name == null && !t.equals(s)) name = matchPlaylist(t, playlistNames);
            if (name != null) return new Hit(K_PL_NAMED, shuffle, name);
        }
        return null;
    }


    static String matchPlaylist(String s, List<String> names) {
        if (names == null || s.length() == 0) return null;
        String core = s;
        if (core.startsWith("playlist ")) core = core.substring(9).trim();
        if (core.endsWith(" playlist")) core = core.substring(0, core.length() - 9).trim();
        if (core.startsWith("daftar putar ")) core = core.substring(13).trim();
        core = stripPossessive(core);
        for (String n : names) {
            if (n == null) continue;
            String nn = norm(n);
            if (nn.length() > 0 && (nn.equals(s) || nn.equals(core))) return n;
        }
        return null;
    }


    static int kbPad(int imeBottom, int navBottom) { return Math.max(Math.max(0, imeBottom), Math.max(0, navBottom)); }


    static int kbHeight(int baseH, int pad, int navBottom, int screenH, int topInset) {
        int want = baseH + Math.max(0, pad - Math.max(0, navBottom));
        int cap = screenH > 0 ? Math.max(baseH, screenH - Math.max(0, topInset)) : want;
        return Math.max(baseH, Math.min(want, cap));
    }


    static final int W_WAIT = 0, W_SHOW = 1, W_SUPPRESS = 2;
    static final long NEW_USER_MS = 7L * 24 * 3600 * 1000;
    static final long UNKNOWN_WAIT_MS = 3L * 24 * 3600 * 1000;


    static int welcome(boolean seen, boolean baselineKnown, boolean baselineFresh, boolean loggedIn,
                       long joinedMs, long firstLoginMs, long now) {
        if (seen) return W_WAIT;
        if (!baselineKnown) return W_WAIT;
        if (!baselineFresh) return W_SUPPRESS;
        if (!loggedIn) return W_WAIT;
        if (joinedMs > 0) return now - joinedMs <= NEW_USER_MS ? W_SHOW : W_SUPPRESS;
        if (firstLoginMs > 0 && now - firstLoginMs > UNKNOWN_WAIT_MS) return W_SHOW;
        return W_WAIT;
    }
}
