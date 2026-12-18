package com.novarion.app.nv;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * Truth Final r7 worker "ai" (#5, #7, #14) — pure logic, no android.* (VM-tested qa158/ai).
 *
 * #5: a play command / AI playSong query that names one of the user's OWN collections resolves to that
 * collection, never to a title search. Matching is EXACT (whole remainder after stripping the play verb,
 * possessives and shuffle words) so "putar Dear My favorit Music" stays a song search while
 * "putar My Favorite Music" is Favorit. User playlist names also match exactly (optionally wrapped in
 * the word "playlist").
 * #7: keyboard inset maths for the AI sheet.
 * #14: welcome-card decision (new users once, existing users never).
 */
final class Nv158AiPure {
    private Nv158AiPure() {}

    // ================================================================== #5 collections
    static final int K_NONE = 0, K_FAV = 1, K_WEEK = 2, K_MONTH = 3, K_TOP = 4, K_DL = 5, K_LOCAL = 6,
            K_HIST = 7, K_UP = 8, K_LIB = 9, K_PL_GENERIC = 10, K_PL_NAMED = 11;

    static final class Hit {
        final int kind; final boolean shuffle; final String plName;   // plName: matched user playlist name (K_PL_NAMED)
        Hit(int kind, boolean shuffle, String plName) { this.kind = kind; this.shuffle = shuffle; this.plName = plName; }
        public String toString() { return "Hit(" + kind + (shuffle ? ",shuffle" : "") + (plName != null ? "," + plName : "") + ")"; }
    }

    /** lower case, accents removed, punctuation -> space, collapsed. */
    static String norm(String s) {
        if (s == null) return "";
        String x = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        x = x.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        return x.replaceAll("\\s+", " ");
    }

    // exact aliases per kind (already normalised; possessive-stripped forms included via stripPossessive)
    static final String[][] ALIAS = {
        {},
        // K_FAV
        {"favorit", "favorite", "favourite", "favorites", "favourites", "lagu favorit", "favorite music",
         "favourite music", "musik favorit", "lagu disukai", "disukai", "liked", "liked songs", "lagu kesukaan",
         "kesukaan", "my favorite music", "my favourite music", "favorit saya", "lagu favorit saya"},
        // K_WEEK
        {"mingguan", "terpopuler mingguan", "weekly", "weekly top", "top mingguan", "playlist mingguan",
         "terpopuler minggu ini", "minggu ini", "weekly most played", "most played this week"},
        // K_MONTH
        {"bulanan", "terpopuler bulanan", "monthly", "monthly top", "top bulanan", "playlist bulanan",
         "terpopuler bulan ini", "bulan ini", "monthly most played", "most played this month"},
        // K_TOP
        {"teratas", "teratas 70", "teratas saya", "top 70", "my top 70", "lagu teratas", "top songs",
         "terpopuler", "paling sering diputar", "most played", "top"},
        // K_DL
        {"unduhan", "downloads", "downloaded", "downloaded songs", "lagu unduhan", "lagu diunduh", "diunduh",
         "lagu offline", "offline", "download"},
        // K_LOCAL
        {"musik lokal", "local music", "lagu lokal", "di perangkat", "musik di perangkat", "lagu di perangkat",
         "on device", "device songs", "local songs", "musik di hp", "lagu di hp"},
        // K_HIST
        {"riwayat", "history", "riwayat putar", "riwayat pemutaran", "recently played", "terakhir diputar",
         "baru diputar", "lagu terakhir diputar", "recent"},
        // K_UP
        {"diunggah", "uploaded", "unggahan", "uploaded songs", "lagu diunggah"},
        // K_LIB
        {"perpustakaan", "library", "lagu saya", "my songs", "koleksi saya", "my library", "semua lagu saya"},
        // K_PL_GENERIC
        {"playlist", "playlist saya", "my playlist", "my playlists", "playlists", "playlist buatan",
         "playlist buatanku", "buatan saya", "playlistku", "daftar putar", "daftar putar saya"},
    };

    static int aliasKind(String n) {
        for (int k = 1; k < ALIAS.length; k++)
            for (String a : ALIAS[k]) if (a.equals(n)) return k;
        return K_NONE;
    }

    /** Removes possessives ("saya", "my", "ku" suffix handled by aliases) and filler "lagu/musik/song/the" at the edges. */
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

    /**
     * Parses a user command ("putar My Favorite Music", "play my downloads shuffled", "acak playlist Galau").
     * playlistNames: the user's own playlist names (may be null). Returns null = not a collection command
     * (song search / AI decides, exactly as before).
     */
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

    /**
     * Matches an AI playSong query / playCollection name (no verb expected, but tolerated).
     * Exact aliases and exact user-playlist names only.
     */
    static Hit matchQuery(String query, List<String> playlistNames) {
        if (query == null) return null;
        String s = norm(query);
        for (String v : VERBS) if (s.startsWith(v + " ")) { s = s.substring(v.length()).trim(); break; }
        return matchRemainder(s, playlistNames, true);
    }

    static Hit matchRemainder(String s0, List<String> playlistNames, boolean verb) {
        String s = s0;
        boolean shuffle = false;
        // shuffle words anywhere at the edges ("acak favorit", "favorit acak", "shuffle my favorites")
        for (String w : new String[]{"acak", "shuffle", "shuffled", "random", "secara acak"}) {
            if (s.equals(w)) return null;
            if (s.startsWith(w + " ")) { shuffle = true; s = s.substring(w.length()).trim(); }
            if (s.endsWith(" " + w)) { shuffle = true; s = s.substring(0, s.length() - w.length()).trim(); }
        }
        // leading filler after the verb: "lagu favorit" is an alias itself, so only strip when it helps
        String[] tries = {s, stripPossessive(s)};
        for (String t : tries) {
            int k = aliasKind(t);
            if (k != K_NONE) return new Hit(k, shuffle, null);
        }
        // "the favorit" / "lagu playlist galau" style wrappers
        String t = s;
        for (String p : new String[]{"the ", "lagu ", "musik ", "song ", "songs "})
            if (t.startsWith(p) && aliasKind(t.substring(p.length())) == K_NONE && matchPlaylist(t.substring(p.length()), playlistNames) == null)
                t = t.substring(p.length()).trim();
        if (!t.equals(s)) {
            int k = aliasKind(stripPossessive(t));
            if (k != K_NONE) return new Hit(k, shuffle, null);
        }
        // user playlist by exact name, optionally "playlist <name>" / "<name> playlist"
        if (verb) {
            String name = matchPlaylist(s, playlistNames);
            if (name == null && !t.equals(s)) name = matchPlaylist(t, playlistNames);
            if (name != null) return new Hit(K_PL_NAMED, shuffle, name);
        }
        return null;
    }

    /** Exact (normalised) playlist-name match; returns the original name or null. */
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

    // ================================================================== #7 keyboard maths
    /** Bottom padding that lifts the input row above keyboard + nav bar. */
    static int kbPad(int imeBottom, int navBottom) { return Math.max(Math.max(0, imeBottom), Math.max(0, navBottom)); }

    /**
     * Sheet window height while the keyboard is up: grow by the keyboard height so the message list keeps
     * its size and the input sits right above the keyboard; never taller than the space below the status
     * bar (screenH - topInset), never below the base height.
     */
    static int kbHeight(int baseH, int pad, int navBottom, int screenH, int topInset) {
        int want = baseH + Math.max(0, pad - Math.max(0, navBottom));
        int cap = screenH > 0 ? Math.max(baseH, screenH - Math.max(0, topInset)) : want;
        return Math.max(baseH, Math.min(want, cap));
    }

    // ================================================================== #14 welcome card
    static final int W_WAIT = 0, W_SHOW = 1, W_SUPPRESS = 2;   // suppress = mark seen, never show
    static final long NEW_USER_MS = 7L * 24 * 3600 * 1000;     // joined within a week = new account
    static final long UNKNOWN_WAIT_MS = 3L * 24 * 3600 * 1000; // joined unknown: wait this long after first login

    /**
     * seen: card already shown/dismissed or suppressed. baselineFresh: at the first r7 gate tick the user
     * was NOT logged in (fresh install / logged out); false = already logged in when r7 first ran
     * (existing user updating -> never show). loggedIn now. joinedMs: account join time (0 = unknown yet).
     * firstLoginMs: when this install first saw the login (0 = not yet).
     */
    static int welcome(boolean seen, boolean baselineKnown, boolean baselineFresh, boolean loggedIn,
                       long joinedMs, long firstLoginMs, long now) {
        if (seen) return W_WAIT;
        if (!baselineKnown) return W_WAIT;                 // baseline is recorded first (see Nv158Ai)
        if (!baselineFresh) return W_SUPPRESS;             // was already logged in before r7: existing user
        if (!loggedIn) return W_WAIT;                      // show only after the first login
        if (joinedMs > 0) return now - joinedMs <= NEW_USER_MS ? W_SHOW : W_SUPPRESS;   // old account on a fresh install
        if (firstLoginMs > 0 && now - firstLoginMs > UNKNOWN_WAIT_MS) return W_SHOW;    // joined never arrived
        return W_WAIT;
    }
}
