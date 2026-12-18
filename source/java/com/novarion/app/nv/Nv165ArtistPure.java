package com.novarion.app.nv;

/**
 * 1.23 r14 worker B — pure rules for the artist-page id fix (see Nv165Artist).
 *
 * Only a "UC…" browseId (length >= 20, same rule as Nv153FixArtPure.isChannel) is a real
 * YouTube Music artist page. Metrolist's fake local ids ("LA…", minted when a song was saved
 * without a browseId) and any other non-channel id make YouTube.artist() fail (browse of an
 * "LA…" id is HTTP 400, probed live 2026-12-13), which is what showed
 * "Artist page could not be loaded" from Explore > Your favourite artists (grey circles =
 * thumbnailUrl NULL on those same rows). "LOCAL_ARTIST_…" device artists are a real local
 * page and must never be sent to YouTube.
 */
public final class Nv165ArtistPure {
    private Nv165ArtistPure() {}

    public static final int NONE = 0;     // null / empty id: nothing to resolve, original flow
    public static final int CHANNEL = 1;  // UC… browseId: real artist page, original flow
    public static final int LOCAL = 2;    // LOCAL_ARTIST_… device artist: original flow
    public static final int BAD = 3;      // LA… / other non-channel id: resolve by name on demand

    public static int classify(String id) {
        if (id == null || id.trim().length() == 0) return NONE;
        if (id.startsWith("LOCAL_ARTIST_")) return LOCAL;
        if (Nv153FixArtPure.isChannel(id)) return CHANNEL;
        return BAD;
    }

    /** Only BAD ids get the on-demand name -> channel resolve; everything else keeps the old flow. */
    public static boolean shouldResolve(String id) { return classify(id) == BAD; }

    /**
     * The fetch-coroutine failure hook carries no ViewModel, so a failure is swallowed only
     * while a BAD-id resolve for the page still on top is in flight (or just finished):
     * that resolve navigates to the real page or shows the honest dialog itself.
     * A stale pending entry, or the user having moved to another page, must not eat the
     * genuine failure dialog of a UC… artist opened afterwards.
     */
    public static boolean swallowFailed(boolean hasPendingBad, long pendingAgeMs, boolean topIsBadPage) {
        return hasPendingBad && topIsBadPage && pendingAgeMs >= 0 && pendingAgeMs < 60000L;
    }

    /**
     * Navigate / dialog only if the bad artist page is still on top: same captured entry,
     * or the top entry's artistId argument is still the bad id (covers the entry being
     * captured just before navigation committed, or re-opened as a new entry).
     */
    public static boolean stillOnPage(String capturedEntryId, String topEntryId, String badId, String topArtistId) {
        if (capturedEntryId != null && capturedEntryId.equals(topEntryId)) return true;
        return badId != null && badId.equals(topArtistId);
    }

    /**
     * Negative-cache a name only when search actually answered with candidates and none
     * matched exactly. An empty answer (transient / region / rate limit) must not poison
     * the artist for 7 days — that is one way the r2 background repair could stay broken.
     */
    public static boolean negCacheable(int resultCount, boolean exactFound) {
        return resultCount > 0 && !exactFound;
    }

    /**
     * Stamp the 6 h repair-run gate only when the run proved the network path works
     * (at least one successful request) or there was nothing to repair. A run where every
     * request failed must be retried at the next kick, not 6 h later.
     */
    public static boolean stampRun(int okNet, boolean hadWork) {
        return okNet > 0 || !hadWork;
    }
}
