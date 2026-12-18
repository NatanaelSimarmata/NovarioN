package com.novarion.app.nv;


public final class Nv156EdPure {
    private Nv156EdPure() {}


    public static boolean stdRows(int std, boolean sRows) { return std == 0 || sRows; }

    public static boolean stdLyric(int std, boolean sLyr) { return std == 0 || sLyr; }


    public static boolean freshProject(String projId, boolean restored, boolean galleryParts, int clips) {
        return projId == null && !restored && !galleryParts && clips == 0;
    }


    public static boolean[] flip(int std, boolean sRows, boolean sLyr, boolean rowsPart) {
        boolean r = stdRows(std, sRows), l = stdLyric(std, sLyr);
        if (rowsPart) r = !r; else l = !l;
        return new boolean[]{r, l};
    }


    public static final int B_NONE = 0, B_CONSUMED = 1, B_EXIT = 2, B_ASK = 3;


    public static int back(boolean innerConsumed, boolean shellConsumed, boolean empty, boolean changed) {
        if (innerConsumed || shellConsumed) return B_CONSUMED;
        if (empty || !changed) return B_EXIT;
        return B_ASK;
    }


    public static int close(boolean empty, boolean changed) { return back(false, false, empty, changed); }


    public static boolean changed(String clean, String now) {
        if (clean == null || now == null) return true;
        return !clean.equals(now);
    }


    public static String nextClean(String clean, String snap, boolean userEdited) {
        if (snap == null) return clean;
        if (clean == null || !userEdited) return snap;
        return clean;
    }


    public static final long DEDUPE_MS = 250;
    public static boolean accept(long last, long now) { return last <= 0 || now - last >= DEDUPE_MS || now < last; }
}
