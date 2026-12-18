package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


public final class Nv163SrchPure {
    private Nv163SrchPure() {}


    private static final Set<String> FILLER = new HashSet<String>(Arrays.asList(
            "official", "video", "audio", "lyric", "lyrics", "visualizer", "mv", "hd", "4k",
            "remaster", "remastered", "single", "ep", "explicit", "clean", "mono", "stereo"));

    private static final Set<String> VARIANT = new HashSet<String>(Arrays.asList(
            "cover", "covers", "slowed", "sped", "reverb", "acoustic", "remix", "remixed",
            "karaoke", "instrumental", "nightcore", "tribute", "remake", "mashup", "medley",
            "lofi", "8d", "chipmunk", "bassboosted", "live"));


    public static List<String> decorationTokens(String query, String title, String[] artists) {
        List<String> out = new ArrayList<String>();
        if (query == null || title == null) return out;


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

        for (String t : extra) {
            if (Nv159SrchPure.tokens(query).contains(t) && !FILLER.contains(t)
                    && !VARIANT.contains(t)) {
                return out;
            }
        }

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


    public static int decorationPenalty(String query, String title, String[] artists) {
        int n = decorationTokens(query, title, artists).size();
        if (n == 0) return 0;
        return Math.min(900 + 300 * (n - 1), 2400);
    }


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


    public static boolean cleanExact(String query, String title, String[] artists) {
        return coreExact(query, title, artists)
                && decorationPenalty(query, title, artists) == 0
                && Nv159SrchPure.variantPenalty(query, title) == 0;
    }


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


    public static boolean needsFetch(String query, boolean cleanExactByNamedArtist,
                                     boolean topExactArtist) {
        if (query == null || query.trim().isEmpty() || query.contains("/")) return false;
        if (topExactArtist || cleanExactByNamedArtist) return false;
        return Nv159SrchPure.tokens(query).size() <= 8;
    }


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
