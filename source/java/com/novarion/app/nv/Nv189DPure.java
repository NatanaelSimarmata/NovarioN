package com.novarion.app.nv;


public final class Nv189DPure {
    private Nv189DPure() {}


    public static boolean canJoinRoom(boolean muted) { return true; }
    public static boolean canChat(boolean muted) { return !muted; }
    public static boolean canVoice(boolean muted) { return !muted; }


    public static boolean keepOnTaskClear(boolean playWhenReady, int state) {
        return playWhenReady && (state == 2 || state == 3);
    }


    public static boolean btState(int state) { return state == 2 || state == 3; }


    public static boolean btType(int type) {
        return type == 7
                || type == 8
                || type == 23
                || type == 26
                || type == 27
                || type == 30;
    }


    public static boolean keepScreenOn(Boolean stored) {
        return stored != null && stored.booleanValue();
    }
}
