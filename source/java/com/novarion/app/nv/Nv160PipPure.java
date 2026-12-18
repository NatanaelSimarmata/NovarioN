package com.novarion.app.nv;


public final class Nv160PipPure {
    private Nv160PipPure() {}


    public static final int DEFAULT_W_DP = 192;
    public static final int DEFAULT_H_DP = 108;
    public static final int MIN_EDGE_DP = 108;


    public static final long GUARD_MS = 900;


    public static double pipAspect(int videoW, int videoH, float pixelAspect) {
        double w = videoW, h = videoH;
        if (pixelAspect > 0f && pixelAspect != 1f) w *= pixelAspect;
        if (!(w > 0) || !(h > 0)) return 16.0 / 9.0;
        double a = w / h;
        if (a >= 1.0 && a < 16.0 / 9.0) a = 16.0 / 9.0;
        if (a < Nv158PipPure.MIN_RATIO) a = Nv158PipPure.MIN_RATIO;
        if (a > Nv158PipPure.MAX_RATIO) a = Nv158PipPure.MAX_RATIO;
        return a;
    }


    public static int[] pipAspectRatio(int videoW, int videoH, float pixelAspect) {
        double r = pipAspect(videoW, videoH, pixelAspect);
        int num = (int) Math.round(r * 100.0);
        if (num < 1) num = 1;
        return new int[]{num, 100};
    }


    public static int[] pipSizeFromDefault(int defW, int defH, double aspect) {
        return Nv159PipPure.pipSizeFromMin(defW, defH, aspect);
    }


    public static boolean shouldBlockOpen(long nowMs, long guardUntilMs, String guardId, String newId) {
        if (guardId == null || newId == null || guardId.equals(newId)) return false;
        return nowMs < guardUntilMs;
    }
}
