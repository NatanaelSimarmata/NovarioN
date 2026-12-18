package com.novarion.app.nv;


public final class Nv158QsPure {
    private Nv158QsPure() {}


    public static final int ADD_REQUEST = 0;
    public static final int ADD_MANUAL = 1;


    public static final int RES_ADDED = 0, RES_ALREADY = 1, RES_MANUAL = 2;


    public static final int SUB_READY = 0, SUB_LISTENING = 1, SUB_RESULT = 2, SUB_MIC = 3;

    public static final int TILE_UNAVAILABLE = 0, TILE_INACTIVE = 1, TILE_ACTIVE = 2;
    public static final long RESULT_FRESH_MS = 90000L;


    public static final int LAUNCH_FLAGS = 0x10000000 | 0x20000000;

    public static final int PI_FLAGS = 0x08000000 | 0x04000000;

    public static int addMode(int sdk) { return sdk >= 33 ? ADD_REQUEST : ADD_MANUAL; }


    public static int resultAction(int code) {
        if (code == 2) return RES_ADDED;
        if (code == 1) return RES_ALREADY;
        return RES_MANUAL;
    }

    public static boolean resultFresh(long ageMs) { return ageMs >= 0 && ageMs < RESULT_FRESH_MS; }


    public static int tileState(boolean listening, long resultAgeMs) {
        return (listening || resultFresh(resultAgeMs)) ? TILE_ACTIVE : TILE_INACTIVE;
    }

    public static int subtitleKind(boolean listening, long resultAgeMs, boolean micGranted) {
        if (listening) return SUB_LISTENING;
        if (resultFresh(resultAgeMs)) return SUB_RESULT;
        return micGranted ? SUB_READY : SUB_MIC;
    }


    public static boolean shouldRestart(int panelState) { return panelState == 0 || panelState == 5; }


    public static String clampLabel(String s, int max) {
        if (s == null) return "";
        s = s.trim();
        if (max < 4 || s.length() <= max) return s;
        return s.substring(0, max - 1).trim() + "…";
    }
}
