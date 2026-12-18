package com.novarion.app.nv;

/**
 * r10 worker "srch" pure decisions, no android.*.
 *
 * BitChord search (Nova: "Tiru BitChord ketika mencari lagu", clarified: search songs by
 * TITLE and by LYRICS). NovarioN already had both halves: title search with accuracy
 * re-ranking (Nv159/Nv160: original top, covers demoted) and a "Lagu yang cocok dengan
 * lirik" section (Nv105Lyrics: LRCLIB full-text lyric search, matched line shown under the
 * song, resolved to a playable YouTube Music song). The gap was the gate: the lyric section
 * only ran for lyricLike queries (>=4 words, or >=3 long words), so a short lyric fragment
 * ("hello darkness", "i love you" when no exact title exists) never searched lyrics, while
 * a long title search always did. shouldLyricSearch widens it the BitChord way -- title and
 * lyrics both searched -- without polluting good title searches: lyric search runs when the
 * query looks like lyrics OR when title search found no exact-title song (and the query is
 * at least two words and not an exact artist search).
 */
public final class Nv161SrchPure {
    private Nv161SrchPure() {}

    /**
     * @param bestTitleScore best Nv159SrchPure score of a Top/Songs song on the summary page
     *                       (after re-rank/merge), or -1 when the page has no song
     * @param topExactArtist Top result is exactly the queried artist
     */
    public static boolean shouldLyricSearch(String query, int bestTitleScore,
                                            boolean topExactArtist) {
        if (query == null || query.trim().isEmpty() || query.contains("/")) return false;
        if (Nv105LyricsCore.lyricLike(query)) return true;
        if (topExactArtist) return false;
        if (Nv159SrchPure.tokens(query).size() < 2) return false;
        return bestTitleScore < Nv159SrchPure.EXACT;
    }
}
