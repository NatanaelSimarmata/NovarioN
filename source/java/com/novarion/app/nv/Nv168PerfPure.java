package com.novarion.app.nv;


public final class Nv168PerfPure {
    private Nv168PerfPure() {}


    public static final long NONEMPTY_CACHE_MS = 10L * 60L * 1000L;


    public static boolean skipLibraryCheck(long now, long lastNonEmptyAt) {
        return lastNonEmptyAt > 0 && now >= lastNonEmptyAt
                && now - lastNonEmptyAt < NONEMPTY_CACHE_MS;
    }


    public static Boolean emptyFromExists(String likedExists, String playlistExists) {
        if (likedExists == null || playlistExists == null) return null;
        try {
            return Boolean.valueOf(Integer.parseInt(likedExists.trim()) == 0
                    && Integer.parseInt(playlistExists.trim()) == 0);
        } catch (Throwable t) {
            return null;
        }
    }


    public static long retryDelayMs(int consecutiveFailures) {
        if (consecutiveFailures <= 3) return 2L * 60L * 1000L;
        if (consecutiveFailures <= 5) return 10L * 60L * 1000L;
        return 30L * 60L * 1000L;
    }
}
