package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * r12 worker A "srch" (r11 phone test: "Blinding Lights" original STILL absent).
 * Pure decision logic, no android.*. See NOTES-163-srch.md for the full root cause.
 *
 * Proven triple lock in r9-r11 (photo tasks/r11test-3-search.jpg: Top = "Blinding Lights
 * (Afro Soul)" / Ruve + Ruve artist row; Songs = Best Part+Slowed / Acoustic / Arabic Version):
 *  1. needsFetch never fired: coreTitle() strips "(Afro Soul)" so the cover scored EXACT
 *     (10000+150), and Ruve was a "known artist" because the cover's own artist row sat in
 *     Top result, so bestArtistKnown=true self-confirmed the cover as the original.
 *  2. Even if the Songs-filter fetch had fired, accept() rejected the original:
 *     candidate Weeknd 10150 < page best Afro Soul 10850 (exact + known-artist bonus).
 *  3. Even pickCandidate() preferred the cover: with known={ruve} the Afro Soul item
 *     (10850) beat the Weeknd original (10150) even when YouTube ranked the original #1.
 * "(Arabic Version)" also scored a clean-looking 10150: bracket stripping made every
 * parenthetical variant look exact and "version"/"arabic"/"afro soul" carried no penalty.
 * Live probe (unauthenticated WEB_REMIX, gl=ID hl=id, 2026-12-13): the Songs-filter list
 * itself ranks "Blinding Lights / The Weeknd" #1, so the fetch data was fine all along;
 * only the decision logic around it was locked. Region/language params were not the cause.
 *
 * Fix, in one idea: a title is only "clean exact" when the parts coreTitle stripped away
 * are filler (official audio/video, remaster, feat. ...) or words the user asked for.
 * Any other decoration (Afro Soul, Arabic Version, Techno Mix, Best Part, Live On ...)
 * demotes it below exact and it can neither satisfy needsFetch, nor earn the known-artist
 * bonus, nor be picked as the fetched candidate. The known-artist bonus only counts for
 * clean titles, so a cover can no longer confirm itself through its own artist row.
 */
public final class Nv163SrchPure {
    private Nv163SrchPure() {}

    /** Decoration words that do not make a title a variant. */
    private static final Set<String> FILLER = new HashSet<String>(Arrays.asList(
            "official", "video", "audio", "lyric", "lyrics", "visualizer", "mv", "hd", "4k",
            "remaster", "remastered", "single", "ep", "explicit", "clean", "mono", "stereo"));
    /** Variant words already penalised by Nv159SrchPure.variantPenalty (no double count). */
    private static final Set<String> VARIANT = new HashSet<String>(Arrays.asList(
            "cover", "covers", "slowed", "sped", "reverb", "acoustic", "remix", "remixed",
            "karaoke", "instrumental", "nightcore", "tribute", "remake", "mashup", "medley",
            "lofi", "8d", "chipmunk", "bassboosted", "live"));

    /**
     * Tokens coreTitle() removed from the title that are neither filler, nor variant words
     * (already penalised), nor words in the query, nor the artist's own name, nor numbers.
     * Only meaningful when the core title claims an exact match; otherwise the "extra"
     * tokens may be the real title and no penalty applies (returns empty).
     */
    public static List<String> decorationTokens(String query, String title, String[] artists) {
        List<String> out = new ArrayList<String>();
        if (query == null || title == null) return out;
        // Applies when the core title claims the query: exact, a typed prefix of it
        // (live suggestions, "blinding light"), or the query extends it ("... afro").
        String core = Nv159SrchPure.coreTitle(title);
        String qNorm = Nv159SrchPure.normalize(query);
        if (!coreExact(query, title, artists)
                && !(core.startsWith(qNorm) && qNorm.length() >= 3)
                && !qNorm.startsWith(core + " ")) {
            return out;
        }
        String cleaned = stripFeatSegments(title);
        List<String> extra = new ArrayList<String>(Nv159SrchPure.tokens(cleaned));
        for (String t : Nv159SrchPure.tokens(core)) extra.remove(t);
        // User asked for this decoration ("blinding lights afro"): no penalty at all.
        for (String t : extra) {
            if (Nv159SrchPure.tokens(query).contains(t) && !FILLER.contains(t)
                    && !VARIANT.contains(t)) {
                return out;
            }
        }
        // "(Single Version)" / "(Album Version)" are release tags, not variants.
        if (extra.size() == 2 && extra.contains("version")
                && (extra.contains("single") || extra.contains("album"))) return out;
        Set<String> q = new HashSet<String>(Nv159SrchPure.tokens(query));
        Set<String> artistToks = new HashSet<String>();
        if (artists != null) {
            for (String a : artists) artistToks.addAll(Nv159SrchPure.tokens(a));
        }
        for (String t : extra) {
            if (FILLER.contains(t) || VARIANT.contains(t) || q.contains(t)) continue;
            if (isNumber(t)) continue;
            if (artistToks.contains(t) || artistToks.contains(stripTrailingS(t))) continue;
            // "Taylor's Version": possessive of the artist + version is the artist's own cut.
            if (t.equals("version") && extra.size() <= 2) {
                boolean possessive = false;
                for (String e : extra) {
                    if (!e.equals("version") && artistToks.contains(stripTrailingS(e))) {
                        possessive = true;
                    }
                }
                if (possessive) continue;
            }
            if (!out.contains(t)) out.add(t);
        }
        return out;
    }

    /** Demotion for unasked decoration: enough to drop a bracket-exact cover below EXACT. */
    public static int decorationPenalty(String query, String title, String[] artists) {
        int n = decorationTokens(query, title, artists).size();
        if (n == 0) return 0;
        return Math.min(900 + 300 * (n - 1), 2400);
    }

    /** Core title equals the query, the query minus a named artist, or an asked variant. */
    public static boolean coreExact(String query, String title, String[] artists) {
        if (query == null || title == null) return false;
        String core = Nv159SrchPure.coreTitle(title);
        if (core.isEmpty()) return false;
        if (core.equals(Nv159SrchPure.normalize(query))) return true;
        List<String> q = Nv159SrchPure.tokens(query);
        if (artists != null) {
            for (String a : artists) {
                List<String> at = Nv159SrchPure.tokens(a);
                if (!at.isEmpty() && q.containsAll(at)) {
                    List<String> rest = new ArrayList<String>(q);
                    rest.removeAll(at);
                    if (core.equals(join(rest))) return true;
                }
            }
        }
        return Nv160SrchPure.askedVariantExact(query, title);
    }

    /**
     * The only kind of exact that counts as "the original is here": core-exact with no
     * unasked decoration and no unasked variant words. "(Afro Soul)", "(Arabic Version)",
     * "(Acoustic)" are not clean exact; "Blinding Lights" and "(Official Audio)" are.
     * An asked-for variant ("blinding lights slowed" -> "(Slowed)") is clean exact.
     */
    public static boolean cleanExact(String query, String title, String[] artists) {
        return coreExact(query, title, artists)
                && decorationPenalty(query, title, artists) == 0
                && Nv159SrchPure.variantPenalty(query, title) == 0;
    }

    /**
     * Ranking score: Nv159 score, minus decoration penalty, plus the known-artist bonus
     * ONLY for undecorated titles. A cover surfaced with its own artist row (Ruve) gets
     * no bonus and falls below EXACT; the clean original by a surfaced artist (The Weeknd
     * in Artists) keeps the bonus and beats a clean same-title cover.
     */
    public static int effectiveScore(String query, String title, String[] artists, int kind,
                                     Set<String> knownArtists) {
        int dec = decorationPenalty(query, title, artists);
        int s = Nv159SrchPure.score(query, title, artists, kind, null) - dec;
        if (dec == 0 && knownArtists != null && artists != null && s >= 2000) {
            for (String a : artists) {
                if (knownArtists.contains(Nv159SrchPure.normalize(a))) { s += 700; break; }
            }
        }
        return s;
    }

    /** Indices sorted best-first by effectiveScore; ties keep YouTube's order. */
    public static int[] order(String query, String[] titles, String[][] artists, int[] kinds,
                              Set<String> knownArtists) {
        int n = titles == null ? 0 : titles.length;
        final int[] scores = new int[n];
        List<Integer> idx = new ArrayList<Integer>(n);
        for (int i = 0; i < n; i++) {
            scores[i] = effectiveScore(query, titles[i],
                    artists == null ? null : artists[i],
                    kinds == null ? Nv159SrchPure.KIND_OTHER : kinds[i], knownArtists);
            idx.add(i);
        }
        java.util.Collections.sort(idx, new java.util.Comparator<Integer>() {
            public int compare(Integer a, Integer b) {
                if (scores[a] != scores[b]) return scores[b] - scores[a];
                return a - b;
            }
        });
        int[] out = new int[n];
        for (int i = 0; i < n; i++) out[i] = idx.get(i);
        return out;
    }

    /**
     * Fetch the Songs-filter list? Yes unless the page already proves the original is
     * shown: the user named the artist in the query and a clean-exact song by that artist
     * is present, or the Top result is exactly the queried artist. A clean-exact song by
     * an unnamed artist is NOT proof (clean covers exist: All Time Low / Leo / Teddy
     * Swims), and a decorated exact (Afro Soul) is not proof either; the Songs-filter
     * order is the popularity signal that separates original from cover, and accept()
     * below protects a page that already shows the better item. One extra request per
     * distinct query, cached; medleys, blanks and very long (lyric-fragment) queries skip.
     */
    public static boolean needsFetch(String query, boolean cleanExactByNamedArtist,
                                     boolean topExactArtist) {
        if (query == null || query.trim().isEmpty() || query.contains("/")) return false;
        if (topExactArtist || cleanExactByNamedArtist) return false;
        return Nv159SrchPure.tokens(query).size() <= 8;
    }

    /**
     * Index of the fetched candidate to merge, or -1. Clean-exact only (asked variants
     * count); decorated/variant items are never picked, however high they ranked.
     * Highest effective score wins (clean original by a page-surfaced artist beats a
     * clean cover), ties keep fetched order (YouTube's Songs ranking = popularity).
     */
    public static int pickCandidate(String query, String[] titles, String[][] artists,
                                    Set<String> knownArtists) {
        if (titles == null) return -1;
        int best = -1, bestScore = -1;
        for (int i = 0; i < titles.length; i++) {
            if (titles[i] == null) continue;
            String[] ar = artists == null ? null : artists[i];
            if (!cleanExact(query, titles[i], ar)) continue;
            int sc = effectiveScore(query, titles[i], ar, Nv159SrchPure.KIND_SONG, knownArtists);
            if (sc > bestScore) { bestScore = sc; best = i; }
        }
        return best;
    }

    /**
     * Merge the candidate over the page's current best song?
     * - Candidate must be clean-exact.
     * - Page has no clean-exact song (Afro Soul / Arabic / acoustic case): always merge.
     * - Page already has a clean-exact song: merge only if the candidate scores higher
     *   (original by a surfaced artist over a clean cover) or YouTube's own Songs order
     *   ranks the candidate above the page's item (candidateRank < pageBestRank), or the
     *   page's item is absent from the Songs list while the candidate sits in its top 3.
     *   Otherwise the page already shows the better item; leave it alone.
     * Ranks are positions in the fetched Songs list, -1 when absent/unknown.
     */
    public static boolean accept(boolean candidateClean, int candidateScore,
                                 int pageBestScore, boolean pageHasCleanExact,
                                 int candidateRank, int pageBestRank) {
        if (!candidateClean) return false;
        if (!pageHasCleanExact) return true;
        if (candidateScore > pageBestScore) return true;
        if (candidateRank >= 0 && pageBestRank > candidateRank) return true;
        return pageBestRank < 0 && candidateRank >= 0 && candidateRank <= 2
                && candidateScore >= pageBestScore;
    }

    /** Remove "(feat. X)" / "[ft. X]" segments and a " - feat. X" tail before diffing. */
    private static String stripFeatSegments(String title) {
        String t = title.replaceAll(
                "(?i)[\\(\\[\\{]\\s*(feat\\.?|ft\\.?|featuring)\\b[^\\)\\]\\}]*[\\)\\]\\}]", " ");
        int dash = t.indexOf(" - ");
        if (dash > 0) {
            String tail = Nv159SrchPure.normalize(t.substring(dash + 3));
            if (tail.startsWith("feat ") || tail.startsWith("ft ")
                    || tail.startsWith("featuring ")) {
                t = t.substring(0, dash);
            }
        }
        return t;
    }

    private static boolean isNumber(String t) {
        for (int i = 0; i < t.length(); i++) {
            if (!Character.isDigit(t.charAt(i))) return false;
        }
        return t.length() > 0;
    }

    private static String stripTrailingS(String t) {
        return t.length() > 2 && t.endsWith("s") ? t.substring(0, t.length() - 1) : t;
    }

    private static String join(List<String> toks) {
        StringBuilder b = new StringBuilder();
        for (String t : toks) { if (b.length() > 0) b.append(' '); b.append(t); }
        return b.toString();
    }
}
