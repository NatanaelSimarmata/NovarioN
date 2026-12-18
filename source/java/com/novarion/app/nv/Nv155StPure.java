package com.novarion.app.nv;


public final class Nv155StPure {
    private Nv155StPure() {}


    public static final long GRACE_MS = 4_000L;

    public static final long REUSE_MS = 90_000L;

    public static final long RACE_MAX_MS = 100_000L;

    public static final String FAST_PROFILE = "ANDROID_PRODUCER";
    public static final String FAST_CLIENT_NAME = "IOS_PRODUCER";


    public static final int NONE = 0, START_FAST = 1, WIN_MAIN = 2, WIN_FAST = 3, FAIL_MAIN = 4;


    public static boolean eligible(boolean wantVideo, String overrideId, boolean fastExcluded) {
        return !wantVideo && (overrideId == null || overrideId.length() == 0) && !fastExcluded;
    }


    public static boolean fastExcluded(java.util.Collection<?> excluded) {
        if (excluded == null) return false;
        for (Object o : excluded) {
            String s = String.valueOf(o);
            if (s.equals(FAST_CLIENT_NAME) || s.equals(FAST_PROFILE) || s.startsWith(FAST_PROFILE + "__") || s.startsWith(FAST_CLIENT_NAME + "_")) return true;
        }
        return false;
    }


    public static long grace(Boolean isKids) {
        return Boolean.TRUE.equals(isKids) ? 0L : GRACE_MS;
    }


    public static final class Race {
        public final boolean fastAllowed;
        boolean mainDone, mainOk, fastStarted, fastDone, fastOk, decided;
        public int winner = NONE;
        public final long started;

        public Race(boolean fastAllowed, long now) { this.fastAllowed = fastAllowed; this.started = now; }

        public synchronized boolean decided() { return decided; }
        public synchronized boolean fastStarted() { return fastStarted; }


        public synchronized int onGrace() {
            if (decided || fastStarted || !fastAllowed || mainDone) return NONE;
            fastStarted = true;
            return START_FAST;
        }


        public synchronized int onMain(boolean ok) {
            if (mainDone) return NONE;
            mainDone = true; mainOk = ok;
            if (decided) return NONE;
            if (ok) { decided = true; winner = WIN_MAIN; return WIN_MAIN; }
            if (fastDone) { decided = true; winner = fastOk ? WIN_FAST : FAIL_MAIN; return winner; }
            if (fastStarted) return NONE;
            if (fastAllowed) { fastStarted = true; return START_FAST; }
            decided = true; winner = FAIL_MAIN; return FAIL_MAIN;
        }


        public synchronized int onFast(boolean ok) {
            if (fastDone) return NONE;
            fastDone = true; fastOk = ok;
            if (decided) return NONE;
            if (ok) { decided = true; winner = WIN_FAST; return WIN_FAST; }
            if (mainDone) { decided = true; winner = mainOk ? WIN_MAIN : FAIL_MAIN; return winner; }
            return NONE;
        }
    }


    public static boolean reusable(long started, long now, boolean outActive, boolean outOk) {
        long age = now - started;
        if (outActive) return age <= RACE_MAX_MS;
        return outOk && age <= REUSE_MS;
    }
}
