package com.novarion.app.nv;

/** NovarioN 1.23 r33 worker C: pure logic (settings outer, account, version, storage limits). */
public final class Nv189Pure {
    private Nv189Pure() {}

    // ---- storage limits (task 10): choices in MB, same for image + song/video cache
    public static final int[] CHOICES_MB = {256, 512, 1024, 2048, 3072, 5120};
    public static final int DEF_IMG_MB = 512;
    public static final int DEF_SONG_MB = 1024;

    public static boolean isChoice(int mb) {
        for (int c : CHOICES_MB) if (c == mb) return true;
        return false;
    }

    /** Stored value -> a valid choice (unknown/old forced values fall back to the default). */
    public static int normalize(int mb, int def) { return isChoice(mb) ? mb : def; }

    public static String label(int mb) {
        if (mb >= 1024 && mb % 1024 == 0) return (mb / 1024) + " GB";
        return mb + " MB";
    }

    public static long bytes(int mb) { return (long) mb * 1024L * 1024L; }

    /**
     * Eviction plan: sizesOldestFirst = entry sizes oldest -> newest.
     * Returns how many oldest entries to remove so the rest fits limitBytes.
     * The newest entry is never removed by this plan (it is the one in use).
     */
    public static int evictCount(long[] sizesOldestFirst, long limitBytes) {
        if (sizesOldestFirst == null || limitBytes < 0) return 0;
        long total = 0;
        for (long s : sizesOldestFirst) if (s > 0) total += s;
        int n = 0;
        while (total > limitBytes && n < sizesOldestFirst.length - 1) {
            if (sizesOldestFirst[n] > 0) total -= sizesOldestFirst[n];
            n++;
        }
        return n;
    }

    // ---- settings outer (task 5): no YouTube Music card once Google is logged in
    // (auto-connected); without Google the card stays so login is still reachable, once.
    public static boolean showYtm(boolean googleLoggedIn) { return !googleLoggedIn; }

    // ---- version (task 6): plain "1.15", nothing beside it
    public static String plainVersion(String v) {
        if (v == null) return "1.15";
        String s = v.trim();
        int i = 0;
        while (i < s.length()) {
            char ch = s.charAt(i);
            if ((ch >= '0' && ch <= '9') || ch == '.') i++; else break;
        }
        String core = s.substring(0, i);
        while (core.endsWith(".")) core = core.substring(0, core.length() - 1);
        return core.length() == 0 ? "1.15" : core;
    }
}
