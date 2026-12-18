package com.novarion.app.nv;


public final class Nv161SrchPure {
    private Nv161SrchPure() {}


    public static boolean shouldLyricSearch(String query, int bestTitleScore,
                                            boolean topExactArtist) {
        if (query == null || query.trim().isEmpty() || query.contains("/")) return false;
        if (Nv105LyricsCore.lyricLike(query)) return true;
        if (topExactArtist) return false;
        if (Nv159SrchPure.tokens(query).size() < 2) return false;
        return bestTitleScore < Nv159SrchPure.EXACT;
    }
}
