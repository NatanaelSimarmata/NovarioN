package com.novarion.app.nv;

import java.util.Set;

/**
 * r9 worker "srch" (r8 item 13 F "sama ae"). Pure decision logic, no android.*.
 *
 * Proven cause (NOTES-160-srch.md): for "blinding lights" YouTube's summary page does not contain
 * the original at all (Songs = Starboy / slowed / All Time Low cover / acoustic; The Weeknd only
 * appears in Artists). r8 re-ranking (Nv159Srch) can only reorder items already on the page, so the
 * best it could do was promote the All Time Low cover to Top result — still not the original, hence
 * "sama ae" on the phone. Fix: when the summary has no exact-title song by an artist the page itself
 * surfaced, fetch the Songs-filter search (where the original does appear), pick the exact-title
 * clean candidate, and merge it into Top result + Songs. This class decides fetch / pick / accept;
 * Nv160Srch does the network + page surgery.
 */
public final class Nv160SrchPure {
    private Nv160SrchPure() {}

    /** YouTube Music Songs chip filter (same value the Songs tab sends, OnlineSearchViewModel$1$1). */
    public static final String SONGS_FILTER = "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D";

    /**
     * Fetch the Songs-filter list? Only when the summary cannot already show the original:
     * no exact title+artist song, and no exact-title song by a known (page-surfaced) artist.
     * An exact-title song by an unknown artist while the page surfaced other artists (the photo:
     * All Time Low exact, Artists = The Weeknd) is exactly the cover-instead-of-original case.
     * Artist searches (Top result is the exact artist) and medley "a / b / c" never fetch.
     */
    public static boolean needsFetch(String query, int bestSongScore, boolean bestArtistKnown,
                                     int knownCount, boolean topExactArtist) {
        if (query == null || query.trim().isEmpty() || query.contains("/")) return false;
        if (topExactArtist) return false;
        if (bestSongScore >= 11000) return false;               // exact title + artist named in query
        if (bestSongScore >= Nv159SrchPure.EXACT && (bestArtistKnown || knownCount == 0)) return false;
        return true;
    }

    /**
     * Index of the candidate to merge from a fetched Songs list, or -1. Exact-title only
     * (score >= EXACT), no unasked variant words (cover/slowed/acoustic/live/...; asked-for
     * variants have penalty 0 and stay eligible). Highest score wins, ties keep fetched order
     * (YouTube's own Songs ranking = popularity signal).
     */
    public static int pickCandidate(String query, String[] titles, String[][] artists,
                                    Set<String> knownArtists) {
        if (titles == null) return -1;
        int best = -1, bestScore = -1;
        for (int i = 0; i < titles.length; i++) {
            if (titles[i] == null) continue;
            if (Nv159SrchPure.variantPenalty(query, titles[i]) > 0) continue;
            int sc = Nv159SrchPure.score(query, titles[i],
                    artists == null ? null : artists[i], Nv159SrchPure.KIND_SONG, knownArtists);
            // Asked-for variant ("blinding lights slowed"): core title == query minus the
            // variant words counts as exact, matching the demote-unless-asked rule.
            if (sc < Nv159SrchPure.EXACT && askedVariantExact(query, titles[i])) {
                sc = 10000 + 150;
            }
            if (sc >= Nv159SrchPure.EXACT && sc > bestScore) { bestScore = sc; best = i; }
        }
        return best;
    }

    /**
     * Merge the candidate over the page's current best song? Candidate must be exact and at
     * least as good as the page best (a tie means an exact song the summary omitted, fetched
     * first by the Songs filter — the original the cover was standing in for).
     */
    private static final java.util.Set<String> VARIANT_WORDS =
            new java.util.HashSet<String>(java.util.Arrays.asList(
                    "cover", "covers", "slowed", "sped", "up", "reverb", "acoustic", "remix",
                    "remixed", "karaoke", "instrumental", "nightcore", "tribute", "remake",
                    "mashup", "medley", "lofi", "8d", "chipmunk", "live", "version"));

    static boolean askedVariantExact(String query, String title) {
        java.util.List<String> q = Nv159SrchPure.tokens(query);
        java.util.List<String> rest = new java.util.ArrayList<String>();
        for (String t : q) if (!VARIANT_WORDS.contains(t)) rest.add(t);
        if (rest.isEmpty() || rest.size() == q.size()) return false;
        // The title itself must carry an asked-for variant word (else it is the plain original).
        java.util.Set<String> titleToks =
                new java.util.HashSet<String>(Nv159SrchPure.tokens(title));
        boolean carries = false;
        for (String t : q) if (VARIANT_WORDS.contains(t) && titleToks.contains(t)) carries = true;
        if (!carries) return false;
        StringBuilder b = new StringBuilder();
        for (String t : rest) { if (b.length() > 0) b.append(' '); b.append(t); }
        return Nv159SrchPure.coreTitle(title).equals(b.toString());
    }

    public static boolean accept(int candidateScore, int pageBestScore) {
        return candidateScore >= Nv159SrchPure.EXACT && candidateScore >= pageBestScore;
    }
}
