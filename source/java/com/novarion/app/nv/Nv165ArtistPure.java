package com.novarion.app.nv;


public final class Nv165ArtistPure {
    private Nv165ArtistPure() {}

    public static final int NONE = 0;
    public static final int CHANNEL = 1;
    public static final int LOCAL = 2;
    public static final int BAD = 3;

    public static int classify(String id) {
        if (id == null || id.trim().length() == 0) return NONE;
        if (id.startsWith("LOCAL_ARTIST_")) return LOCAL;
        if (Nv153FixArtPure.isChannel(id)) return CHANNEL;
        return BAD;
    }


    public static boolean shouldResolve(String id) { return classify(id) == BAD; }


    public static boolean swallowFailed(boolean hasPendingBad, long pendingAgeMs, boolean topIsBadPage) {
        return hasPendingBad && topIsBadPage && pendingAgeMs >= 0 && pendingAgeMs < 60000L;
    }


    public static boolean stillOnPage(String capturedEntryId, String topEntryId, String badId, String topArtistId) {
        if (capturedEntryId != null && capturedEntryId.equals(topEntryId)) return true;
        return badId != null && badId.equals(topArtistId);
    }


    public static boolean negCacheable(int resultCount, boolean exactFound) {
        return resultCount > 0 && !exactFound;
    }


    public static boolean stampRun(int okNet, boolean hadWork) {
        return okNet > 0 || !hadWork;
    }
}
