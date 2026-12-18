package com.novarion.app.nv;


final class Nv149DiPure {
    private Nv149DiPure() {}


    static final int A_FADE = 0, A_TYPE = 1, A_POP = 2, A_SLIDE = 3, A_KARAOKE = 4, A_BIG = 5, A_SCROLL = 6, A_BOX = 7, N_ANIM = 8;


    static final float LY_BASE_SP = 13.5f, LY_MIN_SP = 10.5f, LY_STEP_SP = 0.5f;

    static final float TI_BASE_SP = 16f, TI_MIN_SP = 13f, TI_STEP_SP = 0.5f;
    static final int MAX_LINES = 2;

    static final float BIG_SCALE = 1.12f;

    static final float SPACING = 1.08f;

    static int normAnim(int a) { return a >= 0 && a < N_ANIM ? a : A_FADE; }


    interface Fits { boolean ok(String text, float sp, int widthPx); }


    static float fit(Fits m, String text, int widthPx, float base, float min, float step) {
        if (text == null || text.length() == 0 || widthPx <= 0) return base;
        for (float s = base; s >= min - 0.001f; s -= step) {
            if (m.ok(text, s, widthPx)) return s;
        }
        return min;
    }


    static int slotPx(float twoLineLayoutHeightPx, float padPx) {
        return (int) Math.ceil(twoLineLayoutHeightPx + 2 * padPx);
    }


    static boolean blank(String s) {
        if (s == null) return true;
        String a = s.replaceAll("\\s+", " ").trim();
        return a.length() == 0 || a.matches("^[\\u266A\\u266B\\u266C\\u2669\\s.\\u2026-]+$");
    }


    static boolean resync(long predicted, long reported, boolean playChanged, boolean idChanged) {
        return playChanged || idChanged || Math.abs(predicted - reported) > 220;
    }


    static long posAt(long base, long baseAt, long now, boolean playing, long dur) {
        long p = playing ? base + Math.max(0, now - baseAt) : base;
        if (dur > 0 && p > dur) p = dur;
        return Math.max(0, p);
    }


    static long frameDelay(boolean playing, boolean lineVisible, long msToNextLine) {
        if (!playing) return -1;
        if (lineVisible) return 33;
        if (msToNextLine >= 0 && msToNextLine < 400) return 33;
        return 200;
    }


    static int cutAt(String text, int end) {
        if (text == null) return 0;
        end = Math.max(0, Math.min(text.length(), end));
        int sp = text.lastIndexOf(' ', Math.max(0, end - 1));
        if (sp > end * 0.6f) return sp;
        return end;
    }


    static int[] clampIdx(int[] a, int n) {
        if (a == null) return null;
        int[] r = new int[a.length];
        for (int i = 0; i < a.length; i++) r[i] = Math.max(0, Math.min(n, a[i]));
        return r;
    }
}
