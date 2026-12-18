package com.novarion.app.nv;


public final class Nv281KartuPure {
    private Nv281KartuPure() {}

    public static final int MOT_PENUH = 0, MOT_DIKURANGI = 1, MOT_MATI = 2;

    static float clamp01(float v) {
        if (Float.isNaN(v) || v <= 0f) return 0f;
        return v >= 1f ? 1f : v;
    }


    public static float target(float bassAmp, float kickV, int mot, boolean animate) {
        if (!animate || mot == MOT_MATI) return 0f;
        float raw = Math.max(clamp01(bassAmp), clamp01(kickV) * 0.95f);
        float x = clamp01((raw - 0.04f) / 0.96f);
        float shaped = (float) Math.pow(x, 0.58);
        return mot == MOT_DIKURANGI ? shaped * 0.06f : shaped;
    }


    public static float smooth(float cur, float tgt, long dtMs) {
        float c = clamp01(cur), t = clamp01(tgt);
        if (dtMs <= 0) return c;
        long dt = dtMs > 64 ? 64 : dtMs;
        double tau = t > c ? 12.0 : 380.0;
        float k = (float) (1.0 - Math.exp(-dt / tau));
        return clamp01(c + (t - c) * k);
    }


    public static float waterK(float bass) {
        return 0.50f + 0.50f * (float) Math.pow(clamp01(bass), 0.60);
    }


    public static float ampMul(float bass) {
        float s = clamp01((clamp01(bass) - 0.18f) / 0.82f);
        float sm = s * s * (3f - 2f * s);
        return 1f + 4.8f * sm;
    }


    public static float foam(float ampMul) {
        return clamp01((ampMul - 1f) / 4.8f);
    }


    public static int mirrorWrap(int v, int n) {
        if (n <= 1) return 0;
        int period = 2 * n - 2;
        int m = v % period;
        if (m < 0) m += period;
        return m < n ? m : period - m;
    }


    public static float speed(float bass, int mot, boolean animate) {
        if (!animate || mot == MOT_MATI) return 0f;
        if (mot == MOT_DIKURANGI) return 0.22f;
        float b = clamp01(bass);
        return 0.65f + 2.2f * b + 4.8f * b * b;
    }
}
