package com.novarion.app.nv;


final class Nv148DiLyPure {
    private Nv148DiLyPure() {}

    static final int ST_NONE = 0, ST_LOADING = 1, ST_SYNCED = 2, ST_NOSYNC = 3, ST_FAILED = 4;
    static final long RETRY_MS = 60000L;
    static final int MAX_TRIES = 3;


    static boolean needFetch(String curId, String curSrc, int state, int tries, long lastTry, long now, String id, String src) {
        if (id == null || id.length() == 0 || id.startsWith("~")) return false;
        if (!id.equals(curId) || !eq(src, curSrc)) return true;
        if (state == ST_LOADING || state == ST_SYNCED || state == ST_NOSYNC) return false;
        if (state == ST_FAILED) return tries < MAX_TRIES && now - lastTry >= RETRY_MS;
        return true;
    }

    static boolean eq(String a, String b) { return a == null ? b == null : a.equals(b); }


    static String current(long[] starts, String[] texts, long ms) {
        String a = Nv145DiPure.lyricPair(starts, texts, ms)[0];
        if (a == null) return null;
        a = a.replaceAll("\\s+", " ").trim();
        if (a.length() == 0 || a.matches("^[\\u266A\\u266B\\u266C\\u2669\\s.\\u2026-]+$")) return null;
        return a;
    }


    static boolean restoreExpand(boolean wantExpanded, boolean expanded, boolean hidden) {
        return wantExpanded && !expanded && !hidden;
    }
}
