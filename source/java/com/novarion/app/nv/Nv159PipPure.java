package com.novarion.app.nv;


public final class Nv159PipPure {
    private Nv159PipPure() {}


    public static final int MIN_EDGE_DP = 108;


    public static final int OLD_MIN_W_DP = 280;
    public static final int OLD_MIN_H_DP = 320;


    public static int[] pipSizeFromMin(int minW, int minH, double aspect) {
        if (minW <= 0 || minH <= 0) return null;
        double a = aspect;
        if (!(a > 0)) a = 16.0 / 9.0;
        if (a < Nv158PipPure.MIN_RATIO) a = Nv158PipPure.MIN_RATIO;
        if (a > Nv158PipPure.MAX_RATIO) a = Nv158PipPure.MAX_RATIO;
        double minAspect = minW / (double) minH;
        if (minAspect > a) return new int[]{minW, (int) (minW / a)};
        return new int[]{(int) (minH * a), minH};
    }


    public static double aspectOf(int videoW, int videoH, float pixelAspect) {
        double w = videoW, h = videoH;
        if (pixelAspect > 0f && pixelAspect != 1f) w *= pixelAspect;
        if (!(w > 0) || !(h > 0)) return 16.0 / 9.0;
        double a = w / h;
        if (a < Nv158PipPure.MIN_RATIO) a = Nv158PipPure.MIN_RATIO;
        if (a > Nv158PipPure.MAX_RATIO) a = Nv158PipPure.MAX_RATIO;
        return a;
    }


    public static int miniWidthPx(int hostWpx, float density) {
        if (hostWpx <= 0 || !(density > 0f)) return 0;
        int lo = Math.round(176f * density), hi = Math.round(320f * density);
        return Math.max(lo, Math.min(hi, Math.round(hostWpx * 0.5f)));
    }


    public static int[] targetSizePx(int screenWpx, int screenHpx, float density, double aspect) {
        if (screenWpx <= 0 || screenHpx <= 0 || !(density > 0f)) return null;
        double a = aspect;
        if (!(a > 0)) a = 16.0 / 9.0;
        if (a < Nv158PipPure.MIN_RATIO) a = Nv158PipPure.MIN_RATIO;
        if (a > Nv158PipPure.MAX_RATIO) a = Nv158PipPure.MAX_RATIO;
        int w = miniWidthPx(screenWpx, density);
        int h = Math.round(w / (float) a);
        int maxH = Math.round(screenHpx * 0.40f);
        if (h > maxH) { h = maxH; w = Math.round(h * (float) a); }
        int maxW = Math.round(screenWpx * 0.92f);
        if (w > maxW) { w = maxW; h = Math.round(w / (float) a); }
        if (w < 1 || h < 1) return null;
        return new int[]{w, h};
    }


    public static int[] hintRect(int srcL, int srcT, int srcR, int srcB,
                                 int screenWpx, int screenHpx, float density, double aspect) {
        if (srcR <= srcL || srcB <= srcT) return null;
        int[] size = targetSizePx(screenWpx, screenHpx, density, aspect);
        if (size == null) return null;
        int w = size[0], h = size[1];
        int right = Nv158PipPure.clamp(srcR, w, screenWpx);
        int bottom = Nv158PipPure.clamp(srcB, h, screenHpx);
        return new int[]{right - w, bottom - h, right, bottom};
    }
}
