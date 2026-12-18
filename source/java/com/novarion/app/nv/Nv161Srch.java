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


public final class Nv161Srch {
    private Nv161Srch() {}


    public static volatile String forceLyricQuery;


    public static SearchSummaryPage onSummary(OnlineSearchViewModel vm, SearchSummaryPage page,
                                              String query, String cacheKey, SearchFlags flags) {
        SearchSummaryPage p = Nv160Srch.onSummary(vm, page, query, cacheKey, flags);
        updateLyricForce(p, query);
        return p;
    }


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
