package com.novarion.app.nv;


public final class Nv156YtPure {
    private Nv156YtPure() {}


    public static final long BACK_DEDUPE_MS = 350;


    public static final float HOLD = 2f;


    public static boolean backDuplicate(long lastAt, long now) {
        return lastAt > 0 && now >= lastAt && now - lastAt < BACK_DEDUPE_MS;
    }


    public static boolean canHold(boolean minimal, boolean mini, boolean dragging, boolean playing, boolean ended,
                                  boolean errorShown, boolean afterDoubleTap) {
        return !minimal && !mini && !dragging && playing && !ended && !errorShown && !afterDoubleTap;
    }


    public static boolean afterDoubleTap(long longPressDownTime, long lastDoubleTapDownTime) {
        return lastDoubleTapDownTime > 0 && longPressDownTime == lastDoubleTapDownTime;
    }


    public static float restoreSpeed(float prev) {
        if (Float.isNaN(prev) || prev < 0.1f || prev > 4f) return 1f;
        return prev;
    }


    public static boolean pillVisible(boolean holding, float engineSpeed) {
        return holding && Math.abs(engineSpeed - HOLD) < 0.01f;
    }


    public static boolean endsHold(int actionMasked) {
        return actionMasked == 1  || actionMasked == 3 ;
    }
}
