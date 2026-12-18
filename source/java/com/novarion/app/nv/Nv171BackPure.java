package com.novarion.app.nv;


public final class Nv171BackPure {
    private Nv171BackPure() {}


    public static float rawDy(float rawY, float downRawY) { return rawY - downRawY; }

    public static float rawDx(float rawX, float downRawX) { return rawX - downRawX; }


    public static float localDy(float fingerDy, float overlayTranslationY) {
        return fingerDy - overlayTranslationY;
    }


    public static float owedDelta(float appliedTotal, float dispatchedTotal) {
        return appliedTotal - dispatchedTotal;
    }


    public static boolean followOnCollapse(boolean isPlayerSheet, float progress) {
        return isPlayerSheet && !Float.isNaN(progress) && progress > 0.02f;
    }


    public static float springRemaining(float stiffness, long tMs) {
        if (tMs <= 0 || stiffness <= 0f) return 1f;
        double w = Math.sqrt(stiffness);
        double wt = w * (tMs / 1000.0);
        return (float) ((1.0 + wt) * Math.exp(-wt));
    }


    public static boolean touchFastPath(boolean registered, boolean sameInstance,
                                        boolean armed, boolean wasArmed,
                                        int enabledApplied, boolean sameActivity,
                                        long msSinceRegister) {
        if (!registered || !sameInstance || !sameActivity) return false;
        if (armed != wasArmed) return false;
        if (enabledApplied != (armed ? 1 : 0)) return false;
        return msSinceRegister < 2000L;
    }


    public static boolean enabledChangeDue(int enabledApplied, boolean armed) {
        return enabledApplied != (armed ? 1 : 0);
    }
}
