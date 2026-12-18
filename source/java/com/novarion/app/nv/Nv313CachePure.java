package com.novarion.app.nv;


public final class Nv313CachePure {
    private Nv313CachePure() {}


    public static final int MAX_ROWS = 300;


    public static String songIdOf(String key) {
        if (key == null) return null;
        String k = key.trim();
        if (k.startsWith("nodl:")) k = k.substring(5);
        if (k.startsWith("nvaq:")) k = k.substring(5);
        if (k.length() == 0) return null;
        if (k.contains("://")) return null;
        return k;
    }


    public static boolean isAlt(String key) {
        if (key == null) return false;
        String k = key.trim();
        if (k.startsWith("nodl:")) k = k.substring(5);
        return k.startsWith("nvaq:") && k.length() > 5;
    }


    public static int percent(long cachedBytes, long totalBytes) {
        if (totalBytes <= 0) return -1;
        if (cachedBytes <= 0) return 0;
        long p = cachedBytes * 100L / totalBytes;
        return p > 100 ? 100 : (int) p;
    }


    public static boolean whole(long cachedBytes, long totalBytes, boolean isCachedWhole) {
        return isCachedWhole || (totalBytes > 0 && cachedBytes >= totalBytes);
    }


    public static int compareTouch(long aTouch, String aId, long bTouch, String bId) {
        if (aTouch != bTouch) return aTouch > bTouch ? -1 : 1;
        String x = aId == null ? "" : aId, y = bId == null ? "" : bId;
        return x.compareTo(y);
    }


    public static int shownRows(int totalSongs) {
        if (totalSongs <= 0) return 0;
        return Math.min(totalSongs, MAX_ROWS);
    }
}
