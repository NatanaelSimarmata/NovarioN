package com.novarion.app.nv;

import java.util.Set;


public final class Nv160SrchPure {
    private Nv160SrchPure() {}


    public static final String SONGS_FILTER = "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D";


    public static boolean needsFetch(String query, int bestSongScore, boolean bestArtistKnown,
                                     int knownCount, boolean topExactArtist) {
        if (query == null || query.trim().isEmpty() || query.contains("/")) return false;
        if (topExactArtist) return false;
        if (bestSongScore >= 11000) return false;
        if (bestSongScore >= Nv159SrchPure.EXACT && (bestArtistKnown || knownCount == 0)) return false;
        return true;
    }


    public static int pickCandidate(String query, String[] titles, String[][] artists,
                                    Set<String> knownArtists) {
        if (titles == null) return -1;
        int best = -1, bestScore = -1;
        for (int i = 0; i < titles.length; i++) {
            if (titles[i] == null) continue;
            if (Nv159SrchPure.variantPenalty(query, titles[i]) > 0) continue;
            int sc = Nv159SrchPure.score(query, titles[i],
                    artists == null ? null : artists[i], Nv159SrchPure.KIND_SONG, knownArtists);


            if (sc < Nv159SrchPure.EXACT && askedVariantExact(query, titles[i])) {
                sc = 10000 + 150;
            }
            if (sc >= Nv159SrchPure.EXACT && sc > bestScore) { bestScore = sc; best = i; }
        }
        return best;
    }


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
