package com.novarion.app.nv;

/** NovarioN 1.11 vc48 task 3 — pure logic for the Dynamic Island card's own lyric line (no Android classes). */
final class Nv148DiLyPure {
    private Nv148DiLyPure() {}

    static final int ST_NONE = 0, ST_LOADING = 1, ST_SYNCED = 2, ST_NOSYNC = 3, ST_FAILED = 4;
    static final long RETRY_MS = 60000L;   // network failure -> try again after 60 s
    static final int MAX_TRIES = 3;

    /** Should the card start a lyrics fetch for (id, src) now? */
    static boolean needFetch(String curId, String curSrc, int state, int tries, long lastTry, long now, String id, String src) {
        if (id == null || id.length() == 0 || id.startsWith("~")) return false;          // "~demo" previews never fetch
        if (!id.equals(curId) || !eq(src, curSrc)) return true;                            // new song or other source
        if (state == ST_LOADING || state == ST_SYNCED || state == ST_NOSYNC) return false;
        if (state == ST_FAILED) return tries < MAX_TRIES && now - lastTry >= RETRY_MS;
        return true;                                                                        // ST_NONE
    }

    static boolean eq(String a, String b) { return a == null ? b == null : a.equals(b); }

    /** The single line shown on the card for position ms: the line being sung, null before the first / on blank lines. */
    static String current(long[] starts, String[] texts, long ms) {
        String a = Nv145DiPure.lyricPair(starts, texts, ms)[0];
        if (a == null) return null;
        a = a.replaceAll("\\s+", " ").trim();
        if (a.length() == 0 || a.matches("^[\\u266A\\u266B\\u266C\\u2669\\s.\\u2026-]+$")) return null;   // "♪", "…" = instrumental
        return a;
    }

    /** 1.11 vc48 task 4: re-open the card after the island was re-created/hidden, only if the user left it expanded
     *  (no timeout ever collapses it; only a tap on the card does). Never while the island is hidden (fullscreen/landscape). */
    static boolean restoreExpand(boolean wantExpanded, boolean expanded, boolean hidden) {
        return wantExpanded && !expanded && !hidden;
    }
}
