package com.novarion.app.nv;


public final class Nv293ClasicPure {
    private Nv293ClasicPure() {}

    public static final int MOT_PENUH = 0, MOT_DIKURANGI = 1, MOT_MATI = 2;


    public static final float SLIDE_W = 0.38f;

    public static final float TITLE_FROM = 0.78f;

    public static final float HOLD_UNTIL = 0.85f;


    public static boolean active(boolean transOn, float f, int mot, boolean efisien) {
        return transOn && f < 1f && !efisien && mot == MOT_PENUH;
    }

    static float smooth(float x) {
        if (x <= 0f) return 0f;
        if (x >= 1f) return 1f;
        return x * x * (3f - 2f * x);
    }


    public static float coverAlpha(float f) {
        return smooth(f);
    }


    public static float slideFrac(float f, int mot, boolean efisien) {
        if (efisien || mot != MOT_PENUH) return 0f;
        return SLIDE_W * (1f - smooth(f));
    }


    public static float titleFrac(float f) {
        return smooth((f - TITLE_FROM) / (1f - TITLE_FROM));
    }


    public static boolean holdOld(float f) {
        return f < HOLD_UNTIL;
    }


    public static int blend(int oldCol, int newCol, float f) {
        float e = coverAlpha(f);
        int a = ch(oldCol, 24) + Math.round((ch(newCol, 24) - ch(oldCol, 24)) * e);
        int r = ch(oldCol, 16) + Math.round((ch(newCol, 16) - ch(oldCol, 16)) * e);
        int g = ch(oldCol, 8) + Math.round((ch(newCol, 8) - ch(oldCol, 8)) * e);
        int b = ch(oldCol, 0) + Math.round((ch(newCol, 0) - ch(oldCol, 0)) * e);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    static int ch(int col, int shift) {
        return (col >>> shift) & 0xFF;
    }
}
