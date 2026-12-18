package com.novarion.app.nv;


public final class Nv292KartuPure {
    private Nv292KartuPure() {}

    public static final int MOT_PENUH = 0, MOT_DIKURANGI = 1, MOT_MATI = 2;


    public static boolean rotates(int mot, boolean efisien) {
        return !efisien && mot == MOT_PENUH;
    }


    public static float frac(long elapsedMs, long durMs) {
        if (durMs <= 0 || elapsedMs <= 0) return elapsedMs > 0 && durMs <= 0 ? 1f : 0f;
        float f = elapsedMs / (float) durMs;
        return f >= 1f ? 1f : f;
    }

    static float smooth(float x) {
        if (x <= 0f) return 0f;
        if (x >= 1f) return 1f;
        return x * x * (3f - 2f * x);
    }


    public static float rotY(float f, int mot, boolean efisien) {
        if (!rotates(mot, efisien) || f <= 0f || f >= 1f) return 0f;
        if (f < 0.5f) return 90f * smooth(f * 2f);
        return -90f + 90f * smooth((f - 0.5f) * 2f);
    }


    public static boolean showNew(float f) {
        return f >= 0.5f;
    }


    public static boolean locked(boolean transOn, float f, int mot, boolean efisien) {
        return transOn && f < 1f && rotates(mot, efisien);
    }


    public static long msToSwap(long elapsedMs, long durMs) {
        if (durMs <= 0) return 0L;
        long left = durMs / 2L - elapsedMs;
        return left > 0L ? left : 0L;
    }
}
