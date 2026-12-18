package com.novarion.app.nv;


public final class Nv160QsPure {
    private Nv160QsPure() {}


    public static final int FLAG_NEW_TASK = 0x10000000;
    public static final int FLAG_MULTIPLE_TASK = 0x08000000;
    public static final int FLAG_SINGLE_TOP = 0x20000000;
    public static final int TRAMP_FLAGS = FLAG_NEW_TASK | FLAG_MULTIPLE_TASK | FLAG_SINGLE_TOP;


    public static final int ORIGIN_TILE_DIRECT = 3;


    public static final int ATTEMPT_TRAMPOLINE = 0;
    public static final int ATTEMPT_DIRECT = 1;
    public static final int ATTEMPT_NOTIF_TAP = 2;
    public static final int ATTEMPT_PANEL_NOTIF = 3;
    public static final int ATTEMPT_PANEL = 4;


    public static int nextAfterSyncFail(int stage, boolean notificationsEnabled) {
        if (stage == ATTEMPT_TRAMPOLINE) return ATTEMPT_DIRECT;
        if (stage == ATTEMPT_DIRECT) return notificationsEnabled ? ATTEMPT_NOTIF_TAP : ATTEMPT_PANEL;
        if (stage == ATTEMPT_NOTIF_TAP) return notificationsEnabled ? ATTEMPT_PANEL_NOTIF : ATTEMPT_PANEL;
        return ATTEMPT_PANEL;
    }


    public static boolean affinitySeparate(String trampolineAffinity, String mainAffinity, String packageName) {
        String tramp = trampolineAffinity == null ? packageName : trampolineAffinity;
        String main = mainAffinity == null ? packageName : mainAffinity;
        if (tramp.length() == 0) return true;
        return !tramp.equals(main);
    }
}
