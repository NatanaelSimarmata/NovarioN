package com.novarion.app.nv;

/**
 * NovarioN 1.23 r17 worker C (lag regression r16) — pure logic, no android.*,
 * unit-tested in qa168/perf/. See NOTES-168-perf.md for the evidence.
 *
 * r16 added a force re-merge recovery path (empty local library -> re-merge
 * from the server regardless of m_). Two costs came with it:
 *  - the empty check (DB open + COUNT scans) ran on EVERY foreground for every
 *    merged Google user, because the prefs throttle was checked after the
 *    query and never stamped when the library was non-empty;
 *  - a still-empty library retried the full fetch+parse+apply merge every
 *    2 minutes forever, with no backoff.
 * This class holds the throttles that remove those costs without weakening
 * data safety: an EMPTY result is never cached (recovery checks stay fresh),
 * the first merge retries keep r16's 2-minute cadence (documented recovery),
 * and only repeated failures back off, capped at the pre-r16 30-minute gap.
 */
public final class Nv168PerfPure {
    private Nv168PerfPure() {}

    /** How long a known-non-empty library may skip the force-check DB query.
     *  Same as the force-merge gap: at most one check per gap, and the first
     *  foreground of a process (start / login / reinstall) always checks. */
    public static final long NONEMPTY_CACHE_MS = 10L * 60L * 1000L;

    /** May the force-check skip its DB query? Only when the library was seen
     *  non-empty recently in this process. lastNonEmptyAt <= 0 (never seen,
     *  or invalidated by snapshot/forgetSync) always checks fresh. */
    public static boolean skipLibraryCheck(long now, long lastNonEmptyAt) {
        return lastNonEmptyAt > 0 && now >= lastNonEmptyAt
                && now - lastNonEmptyAt < NONEMPTY_CACHE_MS;
    }

    /** Empty-library verdict from EXISTS probes. null = unknown (query
     *  failed): unknown is never empty, exactly as r16 libraryEmpty(). */
    public static Boolean emptyFromExists(String likedExists, String playlistExists) {
        if (likedExists == null || playlistExists == null) return null;
        try {
            return Boolean.valueOf(Integer.parseInt(likedExists.trim()) == 0
                    && Integer.parseInt(playlistExists.trim()) == 0);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Merge-retry delay after the n-th consecutive failure (n >= 1).
     *  Failures 1-3 keep r16's 2 min (Nova's documented recovery: reopen /
     *  wait ~2 min), then 10 min, then the pre-r16 30 min cap. A successful
     *  merge or a non-empty library resets the streak (see Nv139Sync). */
    public static long retryDelayMs(int consecutiveFailures) {
        if (consecutiveFailures <= 3) return 2L * 60L * 1000L;
        if (consecutiveFailures <= 5) return 10L * 60L * 1000L;
        return 30L * 60L * 1000L;
    }
}
