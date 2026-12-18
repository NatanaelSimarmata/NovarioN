package com.novarion.app.nv;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.metrolist.innertube.YouTube;
import com.metrolist.innertube.models.Artist;
import com.metrolist.innertube.models.ArtistItem;
import com.metrolist.innertube.models.SongItem;
import com.metrolist.innertube.models.YTItem;
import com.metrolist.innertube.pages.SearchRanking;
import com.metrolist.innertube.pages.SearchResult;
import com.metrolist.innertube.pages.SearchSectionKind;
import com.metrolist.innertube.pages.SearchSummary;
import com.metrolist.innertube.pages.SearchSummaryPage;
import com.metrolist.music.models.ItemsPage;
import com.metrolist.music.utils.TimedLruCacheKt;
import com.metrolist.music.viewmodels.OnlineSearchViewModel;
import com.metrolist.music.viewmodels.SearchFlags;
import com.metrolist.music.viewmodels.SearchResultCache;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import kotlin.Result;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.jvm.internal.SuspendLambda;
import kotlin.jvm.functions.Function2;
import kotlinx.coroutines.AwaitKt;
import kotlinx.coroutines.CoroutineScope;

/**
 * r9 worker "srch" (r8 item 13 F). The summary page often lacks the original entirely
 * ("blinding lights": no The Weeknd in Songs), so r8 re-ranking alone could never surface it.
 * When Nv160SrchPure.needsFetch says the summary cannot show the original, fetch the Songs-filter
 * search in the background (same call the Songs tab makes, history off), pick the exact-title
 * clean candidate, and merge it as Top result #1 and Songs #1. Cached per query so the enriched
 * page, the summary cache and the Songs tab all converge on the merged result whichever lands
 * first. Every entry point is fail-safe: any error returns the input unchanged.
 */
public final class Nv160Srch {
    private Nv160Srch() {}

    private static final String TAG = "Nv160Srch";
    private static final long OK_TTL_MS = 10 * 60 * 1000L;
    private static final long FAIL_TTL_MS = 2 * 60 * 1000L;

    private static final class Entry {
        SongItem candidate;          // null = fetched, nothing acceptable (or fetch failed)
        long at;
        boolean failed;
        String cacheKey;             // summary cache key last seen for this query
        Set<String> knownArtists;    // normalized, from the summary page
    }

    private static final Map<String, Entry> CACHE = new HashMap<String, Entry>();
    private static final Set<String> IN_FLIGHT = new HashSet<String>();

    // ------------------------------------------------------------------ hooks (patch160_srch.py)

    /** All tab, initial page + summary-cache hit (loadSummaryPage). */
    public static SearchSummaryPage onSummary(OnlineSearchViewModel vm, SearchSummaryPage page,
                                              String query, String cacheKey, SearchFlags flags) {
        try {
            SearchSummaryPage p = Nv159Srch.rerankPage(page, query);
            return maybeFetch(vm, p, query, cacheKey, flags);
        } catch (Throwable t) {
            Log.w(TAG, "onSummary", t);
            return page;
        }
    }

    /** All tab, enriched page (enrichSummary$2): merge synchronously if the fetch already landed,
     *  so the caller's setValue + summary-cache put store the merged page. */
    public static SearchSummaryPage onEnriched(OnlineSearchViewModel vm, SearchSummaryPage page,
                                               String query) {
        try {
            SearchSummaryPage p = Nv159Srch.rerankPage(page, query);
            return maybeFetch(vm, p, query, null, null);
        } catch (Throwable t) {
            Log.w(TAG, "onEnriched", t);
            return page;
        }
    }

    /** Filtered tabs: r8 re-rank, plus the fetched original pinned first on the Songs tab. */
    public static List onFiltered(List items, String query, String filter) {
        try {
            Entry e = fresh(query);
            Set<String> known = e == null ? null : e.knownArtists;
            List out = Nv159Srch.rerankList(items, query, known);
            if (e != null && e.candidate != null
                    && Nv160SrchPure.SONGS_FILTER.equals(filter) && out != null) {
                List merged = new ArrayList(out.size() + 1);
                merged.add(e.candidate);
                for (Object it : out) {
                    if (!e.candidate.id.equals(idOf(it))) merged.add(it);
                }
                return merged;
            }
            return out;
        } catch (Throwable t) {
            Log.w(TAG, "onFiltered", t);
            return items;
        }
    }

    // ------------------------------------------------------------------ decision + fetch

    private static SearchSummaryPage maybeFetch(OnlineSearchViewModel vm, SearchSummaryPage page,
                                                String query, String cacheKey, SearchFlags flags) {
        if (page == null || page.summaries == null || query == null) return page;
        String key = Nv159SrchPure.normalize(query);
        if (key.isEmpty()) return page;

        Set<String> known = knownArtists(page);
        SongItem best = null;
        int bestScore = -1;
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
                    int sc = score(query, (SongItem) it, known);
                    if (sc > bestScore) { bestScore = sc; best = (SongItem) it; }
                }
            }
        }
        boolean bestKnown = best != null && artistKnown(best, known);

        Entry e = fresh(query);
        if (e != null) {
            synchronized (CACHE) { if (cacheKey != null) e.cacheKey = cacheKey; }
            if (e.candidate != null
                    && Nv160SrchPure.accept(score(query, e.candidate, known), bestScore)) {
                return mergeCandidate(page, e.candidate, query);
            }
            return page;   // fresh fetch already done: nothing (better) to merge
        }
        if (!Nv160SrchPure.needsFetch(query, bestScore, bestKnown, known.size(), topExactArtist)) {
            return page;
        }
        startFetch(vm, query, key, cacheKey, flags, known, bestScore);
        return page;
    }

    private static void startFetch(final OnlineSearchViewModel vm, final String query,
                                   final String key, final String cacheKey,
                                   final SearchFlags flags, final Set<String> known,
                                   final int pageBestScore) {
        synchronized (CACHE) {
            if (IN_FLIGHT.contains(key)) return;
            IN_FLIGHT.add(key);
        }
        final WeakReference<OnlineSearchViewModel> vmRef =
                new WeakReference<OnlineSearchViewModel>(vm);
        new Thread(new Runnable() {
            public void run() {
                SongItem candidate = null;
                boolean failed = false;
                try {
                    candidate = fetchCandidate(query, flags, known, pageBestScore);
                } catch (Throwable t) {
                    failed = true;
                    Log.w(TAG, "fetch " + query, t);
                }
                Entry e = new Entry();
                e.candidate = candidate;
                e.failed = failed;
                e.at = System.currentTimeMillis();
                e.cacheKey = cacheKey;
                e.knownArtists = known;
                synchronized (CACHE) {
                    Entry old = CACHE.get(key);
                    if (e.cacheKey == null && old != null) e.cacheKey = old.cacheKey;
                    CACHE.put(key, e);
                    IN_FLIGHT.remove(key);
                }
                if (candidate != null) applyToUi(vmRef.get(), query, e);
            }
        }, "nv160-srch").start();
    }

    /** Songs-filter search via the app's own client; exact clean candidate or null. */
    private static SongItem fetchCandidate(String query, SearchFlags flags,
                                           Set<String> known, int pageBestScore) {
        Object r = AwaitKt.runBlockingK$default(new FetchSongs(query));
        Object value = r instanceof Result ? ((Result) r).value : r;
        if (value == null || value instanceof Throwable || !(value instanceof SearchResult)) {
            if (value instanceof Throwable) throw new RuntimeException((Throwable) value);
            return null;
        }
        List items = ((SearchResult) value).items;
        if (items == null) return null;
        List<SongItem> songs = new ArrayList<SongItem>();
        Set<String> seen = new HashSet<String>();
        for (Object it : items) {
            if (!(it instanceof SongItem)) continue;
            SongItem s = (SongItem) it;
            if (s.id == null || !seen.add(s.id)) continue;
            if (flags != null && flags.hideExplicit && s.explicit) continue;
            if (flags != null && flags.hideVideoSongs && s.getLooksLikeVideo()) continue;
            songs.add(s);
        }
        if (flags != null && flags.musicOnly) {
            List only = SearchRanking.musicOnly(new ArrayList(songs));
            songs.retainAll(only);
        }
        int n = songs.size();
        String[] titles = new String[n];
        String[][] artists = new String[n][];
        for (int i = 0; i < n; i++) {
            titles[i] = songs.get(i).title;
            artists[i] = artistNames(songs.get(i));
        }
        int pick = Nv160SrchPure.pickCandidate(query, titles, artists, known);
        if (pick < 0) return null;
        SongItem cand = songs.get(pick);
        return Nv160SrchPure.accept(score(query, cand, known), pageBestScore) ? cand : null;
    }

    /** Suspend lambda: YouTube.search(query, SONGS_FILTER, saveHistory=false). */
    private static final class FetchSongs extends SuspendLambda implements Function2 {
        private final String query;
        private boolean label;

        FetchSongs(String query) { this(query, null); }

        private FetchSongs(String query, Continuation cont) {
            super(2, cont);
            this.query = query;
        }

        public Continuation create(Object scope, Continuation cont) {
            return new FetchSongs(query, cont);
        }

        public Object invoke(Object scope, Object cont) {
            return ((FetchSongs) create((CoroutineScope) scope, (Continuation) cont))
                    .invokeSuspend(Unit.INSTANCE);
        }

        public Object invokeSuspend(Object result) {
            if (!label) {
                label = true;
                return YouTube.INSTANCE.search_MVsJJCw(
                        query, Nv160SrchPure.SONGS_FILTER, false, this);
            }
            return result;
        }
    }

    /** Fetch landed after first paint: merge into the live page, summary cache and Songs tab. */
    private static void applyToUi(final OnlineSearchViewModel vm, final String query,
                                  final Entry e) {
        if (vm == null || e.candidate == null) return;
        Runnable apply = new Runnable() {
            public void run() {
                try {
                    if (!query.equals(vm.query)) return;
                    Object cur = vm.summaryPage$delegate.getValue();
                    if (cur instanceof SearchSummaryPage) {
                        SearchSummaryPage merged = mergeCandidate(
                                Nv159Srch.rerankPage((SearchSummaryPage) cur, query),
                                e.candidate, query);
                        vm.summaryPage$delegate.setValue(merged);
                        String ck;
                        synchronized (CACHE) { ck = e.cacheKey; }
                        if (ck != null) {
                            TimedLruCacheKt.putIfComplete(
                                    SearchResultCache.summaries, ck, merged, true);
                        }
                    }
                    Object tab = vm.viewStateMap.get(Nv160SrchPure.SONGS_FILTER);
                    if (tab instanceof ItemsPage) {
                        ItemsPage ip = (ItemsPage) tab;
                        List merged = new ArrayList(ip.items.size() + 1);
                        merged.add(e.candidate);
                        for (Object it : ip.items) {
                            if (!e.candidate.id.equals(idOf(it))) merged.add(it);
                        }
                        vm.viewStateMap.put(Nv160SrchPure.SONGS_FILTER,
                                new ItemsPage(merged, ip.continuation));
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "apply", t);
                }
            }
        };
        try {
            new Handler(Looper.getMainLooper()).post(apply);
        } catch (Throwable t) {
            apply.run();
        }
    }

    // ------------------------------------------------------------------ page surgery

    /**
     * Candidate becomes Top result #1 and Songs #1 (deduped inside each section). The displaced
     * top song is kept in Songs at its re-ranked position, never dropped; other Top items
     * (artist row) stay. Sections are created only if missing, mirroring arrange()/Nv159Srch.
     */
    public static SearchSummaryPage mergeCandidate(SearchSummaryPage page, SongItem candidate,
                                                   String query) {
        try {
            if (page == null || page.summaries == null || candidate == null) return page;
            List<SearchSummary> sections = new ArrayList<SearchSummary>();
            List<List> items = new ArrayList<List>();
            int topIdx = -1, songsIdx = -1;
            for (Object o : page.summaries) {
                SearchSummary s = (SearchSummary) o;
                if (s.isTopResult && topIdx < 0) topIdx = sections.size();
                if (s.kind == SearchSectionKind.SONGS && !s.isTopResult && songsIdx < 0) {
                    songsIdx = sections.size();
                }
                sections.add(s);
                items.add(s.items == null ? new ArrayList() : new ArrayList(s.items));
            }
            if (topIdx < 0) {
                sections.add(0, new SearchSummary("Top result", new ArrayList(), true,
                        SearchSectionKind.TOP));
                items.add(0, new ArrayList());
                topIdx = 0;
                if (songsIdx >= 0) songsIdx++;
            }
            if (songsIdx < 0) {
                sections.add(topIdx + 1, new SearchSummary("Songs", new ArrayList(), false,
                        SearchSectionKind.SONGS));
                items.add(topIdx + 1, new ArrayList());
                songsIdx = topIdx + 1;
            }
            // Already merged (enriched page after first-paint merge): unchanged.
            if (!items.get(topIdx).isEmpty() && candidate.id.equals(idOf(items.get(topIdx).get(0)))
                    && !items.get(songsIdx).isEmpty()
                    && candidate.id.equals(idOf(items.get(songsIdx).get(0)))) {
                return page;
            }
            Object displaced = null;
            List top = items.get(topIdx);
            for (int j = top.size() - 1; j >= 0; j--) {
                if (candidate.id.equals(idOf(top.get(j)))) top.remove(j);
            }
            if (!top.isEmpty() && top.get(0) instanceof SongItem) displaced = top.remove(0);
            top.add(0, candidate);

            List songs = items.get(songsIdx);
            for (int j = songs.size() - 1; j >= 0; j--) {
                if (candidate.id.equals(idOf(songs.get(j)))) songs.remove(j);
            }
            if (displaced != null) {
                boolean present = false;
                for (Object it : songs) {
                    if (idOf(displaced) != null && idOf(displaced).equals(idOf(it))) {
                        present = true;
                        break;
                    }
                }
                if (!present) songs.add(displaced);
            }
            List rest = Nv159Srch.rerankList(songs, query, knownArtists(page));
            List mergedSongs = new ArrayList(rest.size() + 1);
            mergedSongs.add(candidate);
            mergedSongs.addAll(rest);
            items.set(songsIdx, mergedSongs);

            List<SearchSummary> out = new ArrayList<SearchSummary>();
            for (int i = 0; i < sections.size(); i++) {
                out.add(SearchSummary.copy$default(sections.get(i), items.get(i)));
            }
            return new SearchSummaryPage(out);
        } catch (Throwable t) {
            Log.w(TAG, "merge", t);
            return page;
        }
    }

    // ------------------------------------------------------------------ helpers

    private static Entry fresh(String query) {
        if (query == null) return null;
        synchronized (CACHE) {
            Entry e = CACHE.get(Nv159SrchPure.normalize(query));
            if (e == null) return null;
            long ttl = e.failed ? FAIL_TTL_MS : OK_TTL_MS;
            return System.currentTimeMillis() - e.at < ttl ? e : null;
        }
    }

    private static Set<String> knownArtists(SearchSummaryPage page) {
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
        return known;
    }

    private static String[] artistNames(SongItem s) {
        if (s.artists == null || s.artists.isEmpty()) return new String[0];
        List<String> names = new ArrayList<String>();
        for (Object o : s.artists) {
            if (o instanceof Artist && ((Artist) o).name != null) names.add(((Artist) o).name);
        }
        return names.toArray(new String[0]);
    }

    private static boolean artistKnown(SongItem s, Set<String> known) {
        for (String a : artistNames(s)) {
            if (known.contains(Nv159SrchPure.normalize(a))) return true;
        }
        return false;
    }

    private static int score(String query, SongItem s, Set<String> known) {
        return Nv159SrchPure.score(query, s.title, artistNames(s),
                Nv159SrchPure.KIND_SONG, known);
    }

    private static String idOf(Object item) {
        return item instanceof YTItem ? ((YTItem) item).getId() : null;
    }
}
