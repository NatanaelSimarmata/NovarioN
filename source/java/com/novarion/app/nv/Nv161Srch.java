package com.novarion.app.nv;

import com.metrolist.innertube.models.Artist;
import com.metrolist.innertube.models.ArtistItem;
import com.metrolist.innertube.models.SearchSuggestions;
import com.metrolist.innertube.models.SongItem;
import com.metrolist.innertube.pages.SearchSectionKind;
import com.metrolist.innertube.pages.SearchSummary;
import com.metrolist.innertube.pages.SearchSummaryPage;
import com.metrolist.music.viewmodels.OnlineSearchViewModel;
import com.metrolist.music.viewmodels.SearchFlags;

import java.util.ArrayList;
import java.util.List;

/**
 * r10 worker "srch" fix-only.
 * 1) The r9 VerifyError fix itself is smali-only (patch161_srch.py): patch160 stashed this$0 from
 *    p0 right before SearchRanking.arrange(), but p0 had already been overwritten with the boolean
 *    $musicOnly (iget-boolean p0, p0, ...$musicOnly:Z), so ART rejected the class
 *    ("instance field access on object that has non-reference type Boolean"). patch161 stashes the
 *    ViewModel into v8 earlier, from v0, while v0 still holds this$0.
 * 2) BitChord search (Nova: "Tiru BitChord ketika mencari lagu" = search by TITLE and by LYRICS).
 *    Title: Nv159/Nv160 accuracy ranking stays exactly as-is (original Top+Songs #1, unasked
 *    cover/slowed/sped/acoustic demoted); onSummary/onEnriched below are thin wrappers around the
 *    Nv160 hooks with identical signatures. Lyrics: the existing "Lagu yang cocok dengan lirik"
 *    section (Nv105Lyrics, LRCLIB full-text search, matched line shown under each song, resolved
 *    to a playable song) only ran for lyricLike queries (>=4 words); the wrappers now also force
 *    it when title search found no exact-title song and the query has >=2 words
 *    (Nv161SrchPure.shouldLyricSearch), so short lyric fragments find their song too, while good
 *    title/artist searches are not polluted. Live results while typing are re-ranked with the
 *    same accuracy order (onSuggestions); matching was already accent-insensitive
 *    (Nv159SrchPure.normalize). Every entry point is fail-safe.
 */
public final class Nv161Srch {
    private Nv161Srch() {}

    /** Query whose lyric section must run even if not lyricLike; read by Nv105Lyrics.Section. */
    public static volatile String forceLyricQuery;

    /** Smali entry point (public): All tab initial + cache hit. Wraps Nv160Srch.onSummary. */
    public static SearchSummaryPage onSummary(OnlineSearchViewModel vm, SearchSummaryPage page,
                                              String query, String cacheKey, SearchFlags flags) {
        SearchSummaryPage p = Nv160Srch.onSummary(vm, page, query, cacheKey, flags);
        updateLyricForce(p, query);
        return p;
    }

    /** Smali entry point (public): All tab enriched. Wraps Nv160Srch.onEnriched. */
    public static SearchSummaryPage onEnriched(OnlineSearchViewModel vm, SearchSummaryPage page,
                                               String query) {
        SearchSummaryPage p = Nv160Srch.onEnriched(vm, page, query);
        updateLyricForce(p, query);
        return p;
    }

    private static void updateLyricForce(SearchSummaryPage page, String query) {
        try {
            if (page == null || page.summaries == null || query == null) return;
            String key = Nv159SrchPure.normalize(query);
            int best = -1;
            boolean topExactArtist = false;
            for (Object o : page.summaries) {
                SearchSummary s = (SearchSummary) o;
                if (s.items == null) continue;
                for (Object it : s.items) {
                    if (s.isTopResult && it instanceof ArtistItem
                            && Nv159SrchPure.normalize(((ArtistItem) it).title).equals(key)) {
                        topExactArtist = true;
                    }
                    if (it instanceof SongItem
                            && (s.isTopResult || s.kind == SearchSectionKind.SONGS)) {
                        SongItem song = (SongItem) it;
                        int sc = Nv159SrchPure.score(query, song.title, artistNames(song),
                                Nv159SrchPure.KIND_SONG, null);
                        if (sc > best) best = sc;
                    }
                }
            }
            forceLyricQuery = Nv161SrchPure.shouldLyricSearch(query, best, topExactArtist)
                    ? query : null;
        } catch (Throwable t) {
            // Lyric forcing must never break title search.
        }
    }

    private static String[] artistNames(SongItem s) {
        if (s.artists == null || s.artists.isEmpty()) return new String[0];
        List<String> names = new ArrayList<String>();
        for (Object o : s.artists) {
            if (o instanceof Artist && ((Artist) o).name != null) names.add(((Artist) o).name);
        }
        return names.toArray(new String[0]);
    }

    /** Smali entry point (public): re-rank live recommended items for the typed query. */
    public static SearchSuggestions onSuggestions(SearchSuggestions suggestions, String query) {
        try {
            if (suggestions == null || suggestions.recommendedItems == null
                    || suggestions.recommendedItems.size() < 2
                    || query == null || query.trim().isEmpty() || query.contains("/")) {
                return suggestions;
            }
            List ranked = Nv159Srch.rerankFiltered(suggestions.recommendedItems, query);
            if (ranked == null || ranked == suggestions.recommendedItems) return suggestions;
            return new SearchSuggestions(suggestions.queries, ranked);
        } catch (Throwable t) {
            return suggestions;
        }
    }
}
