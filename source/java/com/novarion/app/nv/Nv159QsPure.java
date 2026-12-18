package com.novarion.app.nv;


public final class Nv159QsPure {
    private Nv159QsPure() {}


    public static final int TAP_START = 0;
    public static final int TAP_STOP = 1;
    public static final int TAP_OPEN_PANEL = 2;
    public static final int TAP_UNLOCK_START = 3;
    public static final int TAP_UNLOCK_PANEL = 4;


    public static int tapAction(boolean svcRunning, boolean panelListening, boolean micGranted, boolean locked) {
        if (svcRunning) return TAP_STOP;
        if (panelListening || !micGranted) return locked ? TAP_UNLOCK_PANEL : TAP_OPEN_PANEL;
        return locked ? TAP_UNLOCK_START : TAP_START;
    }


    public static final int ORIGIN_TRAMPOLINE = 0;
    public static final int ORIGIN_NOTIFICATION = 1;
    public static final int ORIGIN_PANEL = 2;


    public static final int FAIL_NOTIFY_TAP_START = 0;
    public static final int FAIL_NOTIFY_OPEN_PANEL = 1;
    public static final int FAIL_OPEN_PANEL = 2;


    public static int failAction(int origin, boolean notificationsEnabled) {
        if (!notificationsEnabled) return FAIL_OPEN_PANEL;
        return origin == ORIGIN_NOTIFICATION ? FAIL_NOTIFY_OPEN_PANEL : FAIL_NOTIFY_TAP_START;
    }


    public static final int PH_AMBIENT = 0;
    public static final int PH_CATCH = 1;
    public static final int PH_LOOKUP = 2;
    public static final int PH_DONE = 3;


    public static final int AMB_FOUND = 0;
    public static final int AMB_CATCH = 1;
    public static final int AMB_BLOCKED = 2;


    public static int ambientNext(boolean matched, float maxLevel, long capturedMs) {
        if (matched) return AMB_FOUND;
        if (capturedMs >= 3000 && maxLevel <= 0.0f) return AMB_BLOCKED;
        return AMB_CATCH;
    }


    public static final int CATCH_LOOKUP = 0, CATCH_EXPLORE = 1;
    public static int catchNext(int alternatives) { return alternatives > 0 ? CATCH_LOOKUP : CATCH_EXPLORE; }


    public static final int OPEN_WAIT = 0;
    public static final int OPEN_DONE = 1;
    public static final int OPEN_NOTIFY = 2;


    public static int openNext(boolean confirmed, long waitedMs) {
        if (confirmed) return OPEN_DONE;
        return waitedMs >= OPEN_CONFIRM_MS ? OPEN_NOTIFY : OPEN_WAIT;
    }

    public static final long OPEN_CONFIRM_MS = 1800L;
    public static final long TRAMPOLINE_MS = 150L;
    public static final long TRAMPOLINE_MAX_MS = 2500L;
    public static final long WATCHDOG_MS = 75000L;
    public static final int FGS_TYPE_MICROPHONE = 128;


    public static boolean typedForeground(int sdk) { return sdk >= 29; }


    public static final int NOTIF_LISTEN = 15901;
    public static final int NOTIF_RESULT = 15902;
    public static final int NOTIF_FALLBACK = 15903;
}
