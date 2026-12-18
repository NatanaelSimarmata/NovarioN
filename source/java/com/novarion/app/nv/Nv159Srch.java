package com.novarion.app.nv;

import com.metrolist.innertube.models.AlbumItem;
import com.metrolist.innertube.models.Artist;
import com.metrolist.innertube.models.ArtistItem;
import com.metrolist.innertube.models.SongItem;
import com.metrolist.innertube.models.YTItem;
import com.metrolist.innertube.pages.SearchSectionKind;
import com.metrolist.innertube.pages.SearchSummary;
import com.metrolist.innertube.pages.SearchSummaryPage;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


public final class Nv159Srch {
    private Nv159Srch() {}

    private static boolean skip(String query) {

        return query == null || query.trim().isEmpty() || query.contains("/");
    }

    private static String[] artistsOf(Object item) {
        List list = null;
        if (item instanceof SongItem) list = ((SongItem) item).artists;
        else if (item instanceof AlbumItem) list = ((AlbumItem) item).artists;
        if (list == null || list.isEmpty()) return new String[0];
        List<String> names = new ArrayList<String>();
        for (Object o : list) {
            if (o instanceof Artist && ((Artist) o).name != null) names.add(((Artist) o).name);
        }
        return names.toArray(new String[0]);
    }

    private static int kindOf(Object item) {
        if (item instanceof SongItem) return Nv159SrchPure.KIND_SONG;
        if (item instanceof AlbumItem) return Nv159SrchPure.KIND_ALBUM;
        if (item instanceof ArtistItem) return Nv159SrchPure.KIND_ARTIST;
        return Nv159SrchPure.KIND_OTHER;
    }

    private static String titleOf(Object item) {
        return item instanceof YTItem ? ((YTItem) item).getTitle() : null;
    }

    private static String idOf(Object item) {
        return item instanceof YTItem ? ((YTItem) item).getId() : null;
    }


    public static List rerankList(List items, String query, Set<String> knownArtists) {
        try {
            if (items == null || items.size() < 2 || skip(query)) return items;
            int n = items.size();
            String[] titles = new String[n];
            String[][] artists = new String[n][];
            int[] kinds = new int[n];
            for (int i = 0; i < n; i++) {
                Object it = items.get(i);
                titles[i] = titleOf(it);
                artists[i] = artistsOf(it);
                kinds[i] = kindOf(it);
            }
            int[] ord = Nv159SrchPure.order(query, titles, artists, kinds, knownArtists);
            List out = new ArrayList(n);
            for (int i = 0; i < n; i++) out.add(items.get(ord[i]));
            return out;
        } catch (Throwable t) {
            return items;
        }
    }


    public static List rerankFiltered(List items, String query) {
        return rerankList(items, query, null);
    }

    private static int scoreOf(String query, Object item, Set<String> known) {
        return Nv159SrchPure.score(query, titleOf(item), artistsOf(item), kindOf(item), known);
    }


    public static SearchSummaryPage rerankPage(SearchSummaryPage page, String query) {
        try {
            if (page == null || page.summaries == null || page.summaries.isEmpty() || skip(query)) {
                return page;
            }

            Set<String> known = new HashSet<String>();
            for (Object o : page.summaries) {
                SearchSummary s = (SearchSummary) o;
                if (s.items == null) continue;
                if (s.kind == SearchSectionKind.ARTISTS || s.isTopResult) {
                    for (Object it : s.items) {
                        if (it instanceof ArtistItem) {
                            known.add(Nv159SrchPure.normalize(((ArtistItem) it).title));
                        }
                    }
                }
            }

            List<SearchSummary> sections = new ArrayList<SearchSummary>();
            List<List> items = new ArrayList<List>();
            for (Object o : page.summaries) {
                SearchSummary s = (SearchSummary) o;
                sections.add(s);
                items.add(s.items == null ? new ArrayList()
                        : rerankList(new ArrayList(s.items), query, known));
            }

            int topIdx = -1, songsIdx = -1;
            for (int i = 0; i < sections.size(); i++) {
                if (sections.get(i).isTopResult && topIdx < 0) topIdx = i;
                if (sections.get(i).kind == SearchSectionKind.SONGS
                        && !sections.get(i).isTopResult && songsIdx < 0) songsIdx = i;
            }


            int bestSec = -1, bestPos = -1, bestScore = -1;
            for (int i = 0; i < sections.size(); i++) {
                SearchSectionKind k = sections.get(i).kind;
                if (sections.get(i).isTopResult) continue;
                if (k != SearchSectionKind.SONGS && k != SearchSectionKind.ALBUMS
                        && k != SearchSectionKind.ARTISTS) continue;
                List list = items.get(i);
                for (int j = 0; j < list.size(); j++) {
                    int sc = scoreOf(query, list.get(j), known);
                    if (sc > bestScore) { bestScore = sc; bestSec = i; bestPos = j; }
                }
            }

            Object topFirst = (topIdx >= 0 && !items.get(topIdx).isEmpty())
                    ? items.get(topIdx).get(0) : null;
            int topScore = topFirst == null ? -1 : scoreOf(query, topFirst, known);

            if (bestSec >= 0 && bestScore >= Nv159SrchPure.EXACT && bestScore > topScore + 500) {
                Object best = items.get(bestSec).remove(bestPos);
                String bestId = idOf(best);
                if (topIdx < 0) {
                    sections.add(0, new SearchSummary("Top result", new ArrayList(), true,
                            SearchSectionKind.TOP));
                    items.add(0, new ArrayList());
                    topIdx = 0;
                    if (songsIdx >= 0) songsIdx++;
                    if (bestSec >= 0) bestSec++;
                }

                List topItems = items.get(topIdx);
                for (int j = topItems.size() - 1; j >= 0; j--) {
                    if (bestId != null && bestId.equals(idOf(topItems.get(j)))) topItems.remove(j);
                }
                Object displaced = topItems.isEmpty() ? null : topItems.get(0);
                topItems.add(0, best);


                if (displaced instanceof SongItem && songsIdx >= 0) {
                    List songs = items.get(songsIdx);
                    boolean present = false;
                    for (Object it : songs) {
                        if (idOf(displaced) != null && idOf(displaced).equals(idOf(it))) {
                            present = true; break;
                        }
                    }
                    if (!present) songs.add(0, displaced);
                    topItems.remove(displaced);
                }
            }

            List<SearchSummary> out = new ArrayList<SearchSummary>();
            for (int i = 0; i < sections.size(); i++) {
                if (items.get(i).isEmpty() && sections.get(i).items != null
                        && !sections.get(i).items.isEmpty()) continue;
                out.add(SearchSummary.copy$default(sections.get(i), items.get(i)));
            }
            return new SearchSummaryPage(out);
        } catch (Throwable t) {
            return page;
        }
    }
}
