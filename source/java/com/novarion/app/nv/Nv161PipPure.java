package com.novarion.app.nv;


public final class Nv161PipPure {
    private Nv161PipPure() {}


    public static final int ATTEMPT_FULL = 0;
    public static final int ATTEMPT_MINIMAL = 1;
    public static final int ATTEMPT_PLAIN = 2;


    public static boolean manualEnterOnLeave(boolean autoArmed, int sdk, boolean inPip) {
        return !inPip;
    }


    public static boolean autoEnterEnabled(boolean eligible, int sdk) {
        return false;
    }


    public static boolean shouldRetry(int attempt, boolean ok) {
        return !ok && attempt < ATTEMPT_PLAIN;
    }


    public static int[] safeAspectRatio(int videoW, int videoH, float pixelAspect) {
        double a = Nv160PipPure.pipAspect(videoW, videoH, pixelAspect);
        if (!(a > 0)) a = 16.0 / 9.0;
        if (a < 0.42) a = 0.42;
        if (a > 2.38) a = 2.38;
        int num = (int) Math.round(a * 100.0);
        if (num < 42) num = 42;
        if (num > 238) num = 238;
        return new int[]{num, 100};
    }


    public static boolean hintUsable(int left, int top, int right, int bottom,
                                     int screenW, int screenH, double aspect) {
        if (screenW <= 0 || screenH <= 0 || !(aspect > 0)) return false;
        if (right <= left || bottom <= top) return false;
        if (left < 0 || top < 0 || right > screenW || bottom > screenH) return false;
        double hintAspect = (right - left) / (double) (bottom - top);
        return Math.abs(hintAspect - aspect) <= aspect * 0.03;
    }
}
