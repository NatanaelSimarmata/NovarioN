package com.novarion.app.nv;


public final class Nv297ProjPure {
    private Nv297ProjPure() {}


    public static final long MAX_TOTAL_MS = 600000L;

    public static final long MAX_SONG_MS = 300000L;

    public static final long MIN_SEG_MS = 5000L;


    public static long clampTotal(long spanMs) {
        if (spanMs <= 0) return 0;
        return Math.min(MAX_TOTAL_MS, spanMs);
    }


    public static float speed(float sp) {
        return sp > 0f && !Float.isNaN(sp) && !Float.isInfinite(sp) ? sp : 1f;
    }


    public static long maxSegSource(float sp) {
        return Math.max(1L, Math.round(MAX_SONG_MS * speed(sp)));
    }


    public static long clampSegLen(long lenMs, float sp) {
        if (lenMs <= 0) return 1L;
        return Math.min(lenMs, maxSegSource(sp));
    }


    public static boolean segCapped(long lenMs, float sp) {
        return lenMs > maxSegSource(sp);
    }


    public static long clampTplDur(long durMs, long partsSumMs) {
        long d = clampTotal(durMs);
        if (partsSumMs > 0) d = Math.min(d, clampTotal(partsSumMs));
        return d;
    }
}
