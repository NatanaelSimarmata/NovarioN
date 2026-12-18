package com.novarion.app.nv;


public final class Nv169BackPure {
    private Nv169BackPure() {}


    public static boolean queueOpen(float progress) {
        return progress > 0.02f;
    }


    public static boolean shouldRetry(float progress, float minProgress, int retriesUsed) {
        return retriesUsed < 2 && progress > 0.9f && minProgress > 0.5f;
    }


    public static boolean verifyDone(float progress, float minProgress) {
        if (Float.isNaN(progress)) return true;
        return progress <= 0.02f || minProgress < 0.5f;
    }
}
