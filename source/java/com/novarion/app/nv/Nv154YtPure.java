package com.novarion.app.nv;


public final class Nv154YtPure {
    private Nv154YtPure() {}


    public static final String HUB = "you";

    public static final String UBAH = "settings";

    public static final int WAIT = 0, FOUND = 1, POP_TO_HUB = 2, GIVE_UP = 3;


    public static int detect(String topRoute, boolean hubInQueue, boolean popTried, long elapsedMs, long limitMs) {
        if (HUB.equals(topRoute)) return FOUND;
        if (elapsedMs > limitMs) return GIVE_UP;
        if (hubInQueue && !popTried) return POP_TO_HUB;
        return WAIT;
    }

    public static final int KEEP = 0, RESUME = 1, END = 2;


    public static int afterHidden(boolean hubInQueue, String topId, String belowId, String rootId) {
        if (hubInQueue) return KEEP;
        if (topId == null) return KEEP;
        if (topId.equals(belowId) || topId.equals(rootId)) return RESUME;
        return END;
    }


    public static String rootFor(String firstEntryId, String hubId) {
        if (firstEntryId == null || firstEntryId.equals(hubId)) return null;
        return firstEntryId;
    }
}
