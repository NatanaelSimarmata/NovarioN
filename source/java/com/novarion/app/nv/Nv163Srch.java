package com.novarion.app.nv;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.metrolist.innertube.YouTube;
import com.metrolist.innertube.models.AlbumItem;
import com.metrolist.innertube.models.Artist;
import com.metrolist.innertube.models.ArtistItem;
import com.metrolist.innertube.models.SearchSuggestions;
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
 * r12 worker A "srch". Replaces the Nv159/160/161 search hooks (patch163_srch.py reroutes
 * them here; same signatures/registers, no Compose emission, no new permissions).
 *
 * Why r11 still missed the original (proven, NOTES-163-srch.md): "(Afro Soul)" bracket
 * stripping made the Ruve cover score exact, its own artist row made it "known artist",
 * so needsFetch never fired; accept() and pickCandidate() would have preferred the cover
 * anyway (10850 vs the Weeknd original's 10150). Nv163SrchPure fixes the scoring
 * (decoration penalty, known-artist bonus only for clean titles, clean-exact gate);
 * this glue re-ranks with it, fetches the Songs-filter list unless the page already
 * proves the original, and merges the clean-exact candidate as Top result #1 + Songs #1.
 * Live suggestions are re-ranked the same way, a cached/prefetched original is inserted
 * at the front while typing, and the lyric section gate (Nv161Srch.forceLyricQuery,
 * LRCLIB matched line) is maintained exactly as r10 left it. Fail-safe throughout.
 */
public final class Nv163Srch {
    private Nv163Srch() {}

    private static final String TAG = "Nv163Srch";
    private static final long OK_TTL_MS = 10 * 60 * 1000L;
    private static final long FAIL_TTL_MS = 2 * 60 * 1000L;
    private static final long PREFETCH_MIN_GAP_MS = 1200L;

    private static final class Entry {
        SongItem candidate;       // null = fetched, nothing acceptable (or fetch failed)
        long at;
        boolean failed;
        String cacheKey;          // summary cache key last seen for this query
        Set<String> knownArtists; // normalized, from the summary page
        SearchFlags flags;        // last flags seen for this query (may be null)
        int candidateRank = -1;   // position in the fetched Songs list
        int pageBestRank = -1;    // fetched position of the page best at fetch time
        String pageBestId;
    }

    private static final Map<String, Entry> CACHE = new HashMap<String, Entry>();
    private static final Set<String> IN_FLIGHT = new HashSet<String>();
    private static long lastPrefetchAt;

    // ------------------------------------------------------------------ hooks (patch163_srch.py)

    /** All tab, initial page + summary-cache hit. Same signature as Nv161Srch.onSummary. */
    public static SearchSummaryPage onSummary(OnlineSearchViewModel vm, SearchSummaryPage page,
                                              String query, String cacheKey, SearchFlags flags) {
        try {
            SearchSummaryPage p = rerankPage163(page, query);
            p = maybeFetch(vm, p, query, cacheKey, flags);
            updateLyricForce(p, query);
            return p;
        } catch (Throwable t) {
            Log.w(TAG, "onSummary", t);
            return page;
        }
    }

    /** All tab, enriched page. Same signature as Nv161Srch.onEnriched. */
    public static SearchSummaryPage onEnriched(OnlineSearchViewModel vm, SearchSummaryPage page,
                                               String query) {
        try {
            SearchSummaryPage p = rerankPage163(page, query);
            p = maybeFetch(vm, p, query, null, null);
            updateLyricForce(p, query);
            return p;
        } catch (Throwable t) {
            Log.w(TAG, "onEnriched", t);
            return page;
        }
    }

    /** Filtered tabs. Same signature as Nv160Srch.onFiltered. */
    public static List onFiltered(List items, String query, String filter) {
        try {
            Entry e = fresh(query);
            Set<String> known = e == null ? null : e.knownArtists;
            List out = rerankList163(items, query, known);
            if (e != null && e.candidate != null
                    && Nv160SrchPure.SONGS_FILTER.equals(filter) && out != null
                    && candidateAllowed(e.candidate, e.flags)) {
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

    /**
     * Live suggestions while typing. Same signature as Nv161Srch.onSuggestions.
     * Re-ranks recommended items with the decoration-aware score (clean original above
     * Afro Soul / Arabic / slowed / acoustic), inserts a cached or prefetched original
     * at the front when its title completes what is typed, and prefetches the Songs
     * list for the completed title a recommended item suggests, so the original can
     * appear before typing finishes and is already cached on submit.
     */
    public static SearchSuggestions onSuggestions(SearchSuggestions suggestions, String query) {
        try {
            if (suggestions == null || suggestions.recommendedItems == null
                    || query == null || query.trim().isEmpty() || query.contains("/")) {
                return suggestions;
            }
            List ranked = rerankList163(
                    new ArrayList(suggestions.recommendedItems), query, null);
            SongItem cached = cachedCandidateForTyped(query);
            if (cached != null) {
                List merged = new ArrayList(ranked.size() + 1);
                merged.add(cached);
                for (Object it : ranked) {
                    if (!cached.id.equals(idOf(it))) merged.add(it);
                }
                ranked = merged;
            } else {
                maybePrefetch(ranked, query);
            }
            if (ranked == suggestions.recommendedItems) return suggestions;
            return new SearchSuggestions(suggestions.queries, ranked);
        } catch (Throwable t) {
            return suggestions;
        }
    }

    // ------------------------------------------------------------------ re-ranking

    /** Re-order one section/tab/suggestion list best-first (stable, decoration-aware). */
    public static List rerankList163(List items, String query, Set<String> knownArtists) {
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
            int[] ord = Nv163SrchPure.order(query, titles, artists, kinds, knownArtists);
            List out = new ArrayList(n);
            for (int i = 0; i < n; i++) out.add(items.get(ord[i]));
            return out;
        } catch (Throwable t) {
            return items;
        }
    }

    /**
     * All tab: re-rank inside every section, then promote a clean-exact song from
     * Songs/Albums/Artists to Top result when the current top item is not clean-exact
     * (e.g. Afro Soul on top, original already in Songs) or scores clearly lower.
     * The displaced top song moves to the front of Songs, never dropped/duplicated.
     */
    public static SearchSummaryPage rerankPage163(SearchSummaryPage page, String query) {
        try {
            if (page == null || page.summaries == null || page.summaries.isEmpty()
                    || skip(query)) {
                return page;
            }
            Set<String> known = knownArtists(page);
            List<SearchSummary> sections = new ArrayList<SearchSummary>();
            List<List> items = new ArrayList<List>();
            for (Object o : page.summaries) {
                SearchSummary s = (SearchSummary) o;
                sections.add(s);
                items.add(s.items == null ? new ArrayList()
                        : rerankList163(new ArrayList(s.items), query, known));
            }
            int topIdx = -1, songsIdx = -1;
            for (int i = 0; i < sections.size(); i++) {
                if (sections.get(i).isTopResult && topIdx < 0) topIdx = i;
                if (sections.get(i).kind == SearchSectionKind.SONGS
                        && !sections.get(i).isTopResult && songsIdx < 0) songsIdx = i;
            }
            int bestSec = -1, bestPos = -1, bestScore = -1;
            boolean bestClean = false;
            for (int i = 0; i < sections.size(); i++) {
                SearchSectionKind k = sections.get(i).kind;
                if (sections.get(i).isTopResult) continue;
                if (k != SearchSectionKind.SONGS && k != SearchSectionKind.ALBUMS
                        && k != SearchSectionKind.ARTISTS) continue;
                List list = items.get(i);
                for (int j = 0; j < list.size(); j++) {
                    Object it = list.get(j);
                    int sc = scoreOf(query, it, known);
                    if (sc > bestScore) {
                        bestScore = sc;
                        bestSec = i; bestPos = j;
                        bestClean = it instanceof SongItem && Nv163SrchPure.cleanExact(
                                query, titleOf(it), artistsOf(it));
                    }
                }
            }
            Object topFirst = (topIdx >= 0 && !items.get(topIdx).isEmpty())
                    ? items.get(topIdx).get(0) : null;
            int topScore = topFirst == null ? -1 : scoreOf(query, topFirst, known);
            boolean topClean = topFirst instanceof SongItem && Nv163SrchPure.cleanExact(
                    query, titleOf(topFirst), artistsOf(topFirst));
            boolean promote = bestSec >= 0 && bestScore >= Nv159SrchPure.EXACT
                    && (bestScore > topScore + 500 || (bestClean && !topClean
                            && bestScore >= topScore));
            if (promote) {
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
                    if (bestId != null && bestId.equals(idOf(topItems.get(j)))) {
                        topItems.remove(j);
                    }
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

    /**
     * Candidate becomes Top result #1 and Songs #1 (deduped per section); the displaced
     * top song stays in Songs at its re-ranked position; artist row and other sections
     * are kept. Sections are created only if missing.
     */
    public static SearchSummaryPage mergeCandidate163(SearchSummaryPage page,
                                                      SongItem candidate, String query) {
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
            if (!items.get(topIdx).isEmpty()
                    && candidate.id.equals(idOf(items.get(topIdx).get(0)))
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
                        present = true; break;
                    }
                }
                if (!present) songs.add(displaced);
            }
            List rest = rerankList163(songs, query, knownArtists(page));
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

    // ------------------------------------------------------------------ decision + fetch

    private static final class PageBest {
        SongItem best;
        int bestScore = -1;
        boolean hasCleanExact;
        boolean cleanByNamedArtist;
        boolean topExactArtist;
        int lyricScore = -1;
    }

    private static PageBest analyse(SearchSummaryPage page, String query, Set<String> known) {
        PageBest pb = new PageBest();
        String key = Nv159SrchPure.normalize(query);
        List<String> qToks = Nv159SrchPure.tokens(query);
        for (Object o : page.summaries) {
            SearchSummary s = (SearchSummary) o;
            if (s.items == null) continue;
            for (Object it : s.items) {
                if (s.isTopResult && it instanceof ArtistItem
                        && Nv159SrchPure.normalize(((ArtistItem) it).title).equals(key)) {
                    pb.topExactArtist = true;
                }
                if (it instanceof SongItem
                        && (s.isTopResult || s.kind == SearchSectionKind.SONGS)) {
                    SongItem song = (SongItem) it;
                    String[] ar = artistNames(song);
                    int sc = Nv163SrchPure.effectiveScore(
                            query, song.title, ar, Nv159SrchPure.KIND_SONG, known);
                    if (sc > pb.bestScore) { pb.bestScore = sc; pb.best = song; }
                    // Lyric gate: a core-exact title (even decorated) means title search
                    // found the song; do not pollute it with a lyric section.
                    int lyric = Nv163SrchPure.coreExact(query, song.title, ar)
                            ? Math.max(sc, 9500) : sc;
                    if (lyric > pb.lyricScore) pb.lyricScore = lyric;
                    if (Nv163SrchPure.cleanExact(query, song.title, ar)) {
                        pb.hasCleanExact = true;
                        for (String a : ar) {
                            List<String> at = Nv159SrchPure.tokens(a);
                            if (!at.isEmpty() && qToks.containsAll(at)) {
                                pb.cleanByNamedArtist = true;
                            }
                        }
                    }
                }
            }
        }
        return pb;
    }

    private static SearchSummaryPage maybeFetch(OnlineSearchViewModel vm,
                                                SearchSummaryPage page, String query,
                                                String cacheKey, SearchFlags flags) {
        if (page == null || page.summaries == null || query == null) return page;
        String key = Nv159SrchPure.normalize(query);
        if (key.isEmpty()) return page;
        Set<String> known = knownArtists(page);
        PageBest pb = analyse(page, query, known);

        Entry e = fresh(query);
        if (e != null) {
            synchronized (CACHE) {
                if (cacheKey != null) e.cacheKey = cacheKey;
                if (flags != null) e.flags = flags;
                if (e.knownArtists == null) e.knownArtists = known;
            }
            if (e.candidate != null && candidateAllowed(e.candidate, flags != null ? flags : e.flags)
                    && !e.candidate.id.equals(pb.best == null ? null : pb.best.id)
                    && Nv163SrchPure.accept(
                            Nv163SrchPure.cleanExact(query, e.candidate.title,
                                    artistNames(e.candidate)),
                            Nv163SrchPure.effectiveScore(query, e.candidate.title,
                                    artistNames(e.candidate), Nv159SrchPure.KIND_SONG, known),
                            pb.bestScore, pb.hasCleanExact, e.candidateRank,
                            pb.best != null && pb.best.id.equals(e.pageBestId)
                                    ? e.pageBestRank : -1)) {
                return mergeCandidate163(page, e.candidate, query);
            }
            if (e.candidate != null
                    && e.candidate.id.equals(pb.best == null ? null : pb.best.id)) {
                return mergeCandidate163(page, e.candidate, query);
            }
            return page; // fresh fetch already done: nothing (better) to merge
        }
        if (!Nv163SrchPure.needsFetch(query, pb.cleanByNamedArtist, pb.topExactArtist)) {
            return page;
        }
        startFetch(vm, query, key, cacheKey, flags, known, pb);
        return page;
    }

    private static void startFetch(final OnlineSearchViewModel vm, final String query,
                                   final String key, final String cacheKey,
                                   final SearchFlags flags, final Set<String> known,
                                   final PageBest pb) {
        synchronized (CACHE) {
            if (IN_FLIGHT.contains(key)) return;
            IN_FLIGHT.add(key);
        }
        final WeakReference<OnlineSearchViewModel> vmRef =
                new WeakReference<OnlineSearchViewModel>(vm);
        new Thread(new Runnable() {
            public void run() {
                Entry e = new Entry();
                e.cacheKey = cacheKey;
                e.knownArtists = known;
                e.flags = flags;
                e.pageBestId = pb == null || pb.best == null ? null : pb.best.id;
                try {
                    fetchCandidate(query, flags, known, pb, e);
                } catch (Throwable t) {
                    e.failed = true;
                    Log.w(TAG, "fetch " + query, t);
                }
                e.at = System.currentTimeMillis();
                synchronized (CACHE) {
                    Entry old = CACHE.get(key);
                    if (e.cacheKey == null && old != null) e.cacheKey = old.cacheKey;
                    if (e.flags == null && old != null) e.flags = old.flags;
                    CACHE.put(key, e);
                    IN_FLIGHT.remove(key);
                }
                if (e.candidate != null) applyToUi(vmRef.get(), query, e);
            }
        }, "nv163-srch").start();
    }

    /** Songs-filter search via the app's own client; fills e.candidate/ranks or leaves null. */
    private static void fetchCandidate(String query, SearchFlags flags, Set<String> known,
                                       PageBest pb, Entry e) {
        Object r = AwaitKt.runBlockingK$default(new FetchSongs(query));
        Object value = r instanceof Result ? ((Result) r).value : r;
        if (value == null || value instanceof Throwable || !(value instanceof SearchResult)) {
            if (value instanceof Throwable) throw new RuntimeException((Throwable) value);
            return;
        }
        List items = ((SearchResult) value).items;
        if (items == null) return;
        List<SongItem> songs = new ArrayList<SongItem>();
        Set<String> seen = new HashSet<String>();
        for (Object it : items) {
            if (!(it instanceof SongItem)) continue;
            SongItem s = (SongItem) it;
            if (s.id == null || !seen.add(s.id)) continue;
            if (!candidateAllowed(s, flags)) continue;
            songs.add(s);
        }
        int n = songs.size();
        String[] titles = new String[n];
        String[][] artists = new String[n][];
        for (int i = 0; i < n; i++) {
            titles[i] = songs.get(i).title;
            artists[i] = artistNames(songs.get(i));
            if (e.pageBestId != null && e.pageBestId.equals(songs.get(i).id)) {
                e.pageBestRank = i;
            }
        }
        int pick = Nv163SrchPure.pickCandidate(query, titles, artists, known);
        if (pick < 0) return;
        SongItem cand = songs.get(pick);
        int candScore = Nv163SrchPure.effectiveScore(
                query, cand.title, artists[pick], Nv159SrchPure.KIND_SONG, known);
        boolean ok = pb == null || Nv163SrchPure.accept(true, candScore, pb.bestScore,
                pb.hasCleanExact, pick, e.pageBestRank);
        if (ok) {
            e.candidate = cand;
            e.candidateRank = pick;
        }
    }

    /** User flags: hideExplicit / hideVideoSongs / musicOnly, as the summary applies them. */
    private static boolean candidateAllowed(SongItem s, SearchFlags flags) {
        if (s == null) return false;
        if (flags == null) return true;
        if (flags.hideExplicit && s.explicit) return false;
        if (flags.hideVideoSongs && s.getLooksLikeVideo()) return false;
        if (flags.musicOnly) {
            List one = new ArrayList();
            one.add(s);
            if (SearchRanking.musicOnly(one).isEmpty()) return false;
        }
        return true;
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

    /** Fetch landed after first paint: merge into live page, summary cache and Songs tab. */
    private static void applyToUi(final OnlineSearchViewModel vm, final String query,
                                  final Entry e) {
        if (vm == null || e.candidate == null) return;
        Runnable apply = new Runnable() {
            public void run() {
                try {
                    if (!query.equals(vm.query)) return;
                    Object cur = vm.summaryPage$delegate.getValue();
                    if (cur instanceof SearchSummaryPage) {
                        SearchSummaryPage merged = mergeCandidate163(
                                rerankPage163((SearchSummaryPage) cur, query),
                                e.candidate, query);
                        vm.summaryPage$delegate.setValue(merged);
                        updateLyricForce(merged, query);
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

    // ------------------------------------------------------------------ suggestions prefetch

    /** Cached original whose title completes the typed text, or null. */
    private static SongItem cachedCandidateForTyped(String query) {
        String typed = Nv159SrchPure.normalize(query);
        if (typed.length() < 4) return null;
        long now = System.currentTimeMillis();
        synchronized (CACHE) {
            for (Map.Entry<String, Entry> en : CACHE.entrySet()) {
                Entry e = en.getValue();
                if (e.candidate == null || now - e.at >= OK_TTL_MS) continue;
                String core = Nv159SrchPure.coreTitle(e.candidate.title);
                if (core.equals(typed) || core.startsWith(typed + " ")
                        || en.getKey().equals(typed)) {
                    if (Nv163SrchPure.cleanExact(en.getKey(), e.candidate.title,
                            artistNames(e.candidate))) {
                        return e.candidate;
                    }
                }
            }
        }
        return null;
    }

    /**
     * A recommended song whose core title completes the typed text tells us the likely
     * full title ("blinding light" -> "blinding lights"); prefetch its Songs list
     * (rate-limited, cached) so the clean original is ready to insert on the next
     * suggestions refresh and merges synchronously on submit.
     */
    private static void maybePrefetch(List ranked, String query) {
        String typed = Nv159SrchPure.normalize(query);
        if (typed.length() < 6 || Nv159SrchPure.tokens(query).size() < 2) return;
        String completion = null;
        for (Object it : ranked) {
            if (!(it instanceof SongItem)) continue;
            String core = Nv159SrchPure.coreTitle(((SongItem) it).title);
            if (core.equals(typed) || core.startsWith(typed + " ")) {
                completion = core;
                break;
            }
        }
        if (completion == null || fresh(completion) != null) return;
        long now = System.currentTimeMillis();
        synchronized (CACHE) {
            if (now - lastPrefetchAt < PREFETCH_MIN_GAP_MS) return;
            if (IN_FLIGHT.contains(completion)) return;
            lastPrefetchAt = now;
        }
        PageBest pb = new PageBest();
        for (Object it : ranked) {
            if (!(it instanceof SongItem)) continue;
            SongItem song = (SongItem) it;
            String[] ar = artistNames(song);
            int sc = Nv163SrchPure.effectiveScore(
                    completion, song.title, ar, Nv159SrchPure.KIND_SONG, null);
            if (sc > pb.bestScore) { pb.bestScore = sc; pb.best = song; }
            if (Nv163SrchPure.cleanExact(completion, song.title, ar)) {
                pb.hasCleanExact = true;
            }
        }
        startFetch(null, completion, completion, null, null, null, pb);
    }

    // ------------------------------------------------------------------ lyric gate

    /** Maintain r10's lyric-section forcing, with the decoration-aware page analysis. */
    private static void updateLyricForce(SearchSummaryPage page, String query) {
        try {
            if (page == null || page.summaries == null || query == null) return;
            PageBest pb = analyse(page, query, knownArtists(page));
            Nv161Srch.forceLyricQuery = Nv161SrchPure.shouldLyricSearch(
                    query, pb.lyricScore, pb.topExactArtist) ? query : null;
        } catch (Throwable t) {
            // Lyric forcing must never break title search.
        }
    }

    // ------------------------------------------------------------------ helpers

    private static boolean skip(String query) {
        return query == null || query.trim().isEmpty() || query.contains("/");
    }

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

    private static String[] artistNames(SongItem s) {
        return artistsOf(s);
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

    private static int scoreOf(String query, Object item, Set<String> known) {
        return Nv163SrchPure.effectiveScore(
                query, titleOf(item), artistsOf(item), kindOf(item), known);
    }
}
