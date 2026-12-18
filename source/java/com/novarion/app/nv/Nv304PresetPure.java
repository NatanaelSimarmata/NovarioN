package com.novarion.app.nv;


public final class Nv304PresetPure {
    private Nv304PresetPure() {}

    public static final int NONE = 0, OBX = 1, WA = 2, IG = 3;


    public static final int WA_W = 720, WA_H = 1280, WA_BPS = 1300000;
    public static final long WA_MAX_MS = 90000L;

    public static final int IG_W = 1080, IG_H = 1920, IG_BPS = 20000000;

    public static boolean valid(int p) { return p >= NONE && p <= IG; }


    public static int migrate(boolean hasPreset, int savedPreset, boolean savedObx) {
        if (hasPreset) return valid(savedPreset) ? savedPreset : NONE;
        return savedObx ? OBX : NONE;
    }


    public static int[] exactSize(int p) {
        if (p == WA) return new int[]{WA_W, WA_H};
        if (p == IG) return new int[]{IG_W, IG_H};
        return null;
    }


    public static long maxDurMs(int p) { return p == WA ? WA_MAX_MS : 0L; }


    public static long cutMs(long durMs, int p) {
        long cap = maxDurMs(p);
        return cap > 0 && durMs > cap ? cap : durMs;
    }

    public static boolean cuts(long durMs, int p) { return cutMs(durMs, p) != durMs; }


    public static boolean[] directs(int p) {
        if (p == WA) return new boolean[]{true, true, true};
        if (p == IG) return new boolean[]{true, false, true};
        if (p == OBX) return new boolean[]{true, true, false};
        return new boolean[]{false, false, false};
    }


    public static void direct(Nv156ExPure.Sel s, int p) {
        if (s == null) return;
        if (p == WA) {
            s.r = 0;
            s.f = 1;
            s.b = 0;
            s.bpsX = WA_BPS;
        } else if (p == IG) {
            s.r = 1;
            s.b = 3;
            s.bpsX = 0;
        } else if (p == OBX) {
            s.r = 1;
            s.f = 3;
            s.bpsX = 0;
        } else {
            s.bpsX = 0;
        }
    }


    public static int trimSamples(int dataLen, int rate, int ch, long lenMs) {
        if (dataLen <= 0 || rate <= 0 || ch <= 0 || lenMs <= 0) return Math.max(0, dataLen);
        long frames = lenMs * rate / 1000L;
        long n = frames * ch;
        if (n >= dataLen) return dataLen;
        return (int) Math.max(0, n);
    }
}
