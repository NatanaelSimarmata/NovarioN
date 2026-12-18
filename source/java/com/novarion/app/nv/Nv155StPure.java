package com.novarion.app.nv;

/**
 * 1.23 r4 (worker st) — "Waktu habis" for made-for-kids songs (e.g. CQrDAtkTezQ "I Want a Hamburger"), pure logic only
 * (no Android / kotlinx types; unit-tested in qa155/st).
 *
 * Race between the normal extraction ("main", Metrolist's full client list incl. the slow PoToken/cipher web clients) and
 * the "fast" direct path (one override request with the IOS_PRODUCER identity, no PoToken, no cipher, no n-transform).
 *  - main is started first, exactly as before (normal songs keep their usual client).
 *  - fast starts when main has not delivered within GRACE_MS, or immediately when main fails, or at once when the song
 *    is already known to be kids content (ContentHints.isKidsContent == TRUE).
 *  - first usable result wins; if fast wins, main is cancelled (frees CPU: BotGuard WebView / QuickJS).
 *  - if fast fails, everything is as in r3: we keep waiting for main (and main's own error/null is what the caller sees).
 */
public final class Nv155StPure {
    private Nv155StPure() {}

    /** Wait this long for the normal path before starting the direct path in parallel. */
    public static final long GRACE_MS = 4_000L;
    /** A finished winning result may be reused for the same song/excluded-set for this long (like r3 REUSE). */
    public static final long REUSE_MS = 90_000L;
    /** A race older than this is never joined again (r3 FLIGHT_MAX_MS equivalent). */
    public static final long RACE_MAX_MS = 100_000L;
    /** Catalog slot whose YouTubeClient constant patch155_st.py turns into the IOS_PRODUCER identity. */
    public static final String FAST_PROFILE = "ANDROID_PRODUCER";
    public static final String FAST_CLIENT_NAME = "IOS_PRODUCER";

    // actions
    public static final int NONE = 0, START_FAST = 1, WIN_MAIN = 2, WIN_FAST = 3, FAIL_MAIN = 4;

    /** Should a fast attempt exist at all for this request? */
    public static boolean eligible(boolean wantVideo, String overrideId, boolean fastExcluded) {
        return !wantVideo && (overrideId == null || overrideId.length() == 0) && !fastExcluded;
    }

    /** Is the fast client excluded for this song (stream URL rejected 401/403/410 -> Metrolist's excluded set)? */
    public static boolean fastExcluded(java.util.Collection<?> excluded) {
        if (excluded == null) return false;
        for (Object o : excluded) {
            String s = String.valueOf(o);
            if (s.equals(FAST_CLIENT_NAME) || s.equals(FAST_PROFILE) || s.startsWith(FAST_PROFILE + "__") || s.startsWith(FAST_CLIENT_NAME + "_")) return true;
        }
        return false;
    }

    /** Grace before the fast path: 0 for known kids content. */
    public static long grace(Boolean isKids) {
        return Boolean.TRUE.equals(isKids) ? 0L : GRACE_MS;
    }

    /** Race state machine (synchronized; every event returns the action(s) the caller must perform). */
    public static final class Race {
        public final boolean fastAllowed;
        boolean mainDone, mainOk, fastStarted, fastDone, fastOk, decided;
        public int winner = NONE;
        public final long started;

        public Race(boolean fastAllowed, long now) { this.fastAllowed = fastAllowed; this.started = now; }

        public synchronized boolean decided() { return decided; }
        public synchronized boolean fastStarted() { return fastStarted; }

        /** Grace timer fired (or immediate for kids). */
        public synchronized int onGrace() {
            if (decided || fastStarted || !fastAllowed || mainDone) return NONE;
            fastStarted = true;
            return START_FAST;
        }

        /** main finished; ok = returned a non-null result. */
        public synchronized int onMain(boolean ok) {
            if (mainDone) return NONE;
            mainDone = true; mainOk = ok;
            if (decided) return NONE;
            if (ok) { decided = true; winner = WIN_MAIN; return WIN_MAIN; }
            if (fastDone) { decided = true; winner = fastOk ? WIN_FAST : FAIL_MAIN; return winner; }
            if (fastStarted) return NONE;                       // wait for fast
            if (fastAllowed) { fastStarted = true; return START_FAST; }
            decided = true; winner = FAIL_MAIN; return FAIL_MAIN;
        }

        /** fast finished; ok = returned a non-null result. */
        public synchronized int onFast(boolean ok) {
            if (fastDone) return NONE;
            fastDone = true; fastOk = ok;
            if (decided) return NONE;
            if (ok) { decided = true; winner = WIN_FAST; return WIN_FAST; }
            if (mainDone) { decided = true; winner = mainOk ? WIN_MAIN : FAIL_MAIN; return winner; }
            return NONE;                                        // keep waiting for main (r3 behaviour)
        }
    }

    /** Join an existing race for this key? (same excluded set, still running or finished with a winner recently). */
    public static boolean reusable(long started, long now, boolean outActive, boolean outOk) {
        long age = now - started;
        if (outActive) return age <= RACE_MAX_MS;
        return outOk && age <= REUSE_MS;
    }
}
