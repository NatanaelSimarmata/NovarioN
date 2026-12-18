package com.novarion.app.nv;


public final class Nv311RcPure {
    private Nv311RcPure() {}


    public static float clampLook(float look) {
        if (Float.isNaN(look)) return 0f;
        return Math.max(-1f, Math.min(1f, look));
    }


    public static float lookAmplitude(int motion) {
        if (motion >= 2) return 0f;
        return motion == 1 ? 0.35f : 1f;
    }

    public static boolean lookDragEnabled(int motion) { return lookAmplitude(motion) > 0f; }


    public static boolean isLookDrag(float dx, float dy, float slop) {
        float s = Math.max(1f, slop);
        return Math.abs(dx) > s && Math.abs(dx) >= Math.abs(dy);
    }


    public static float lookFromDrag(float startLook, float dxPx, float widthPx) {
        if (widthPx <= 0) return clampLook(startLook);
        return clampLook(startLook - dxPx / (widthPx * 0.5f));
    }


    public static float parallaxShift(float look, float depth, float maxShiftPx, int motion) {
        float d = Math.max(0f, Math.min(1f, depth));
        return -clampLook(look) * d * Math.max(0f, maxShiftPx) * lookAmplitude(motion);
    }


    public static int netKind(int friends) {
        if (friends < 0) return -1;
        return friends == 0 ? 0 : 1;
    }


    public static int netNodes(int friends) {
        if (friends <= 0) return 0;
        return Math.min(friends, 24);
    }
}
