package com.novarion.app.nv;


public final class Nv161LyrPure {
    private Nv161LyrPure() {}


    public static final long STORED_GRACE_MS = 3000L;


    public static boolean wantPanel(boolean latched, boolean hasActive, int status, boolean cleared) {
        return !cleared && (latched || hasActive || status == Nv160LyrPure.ST_TRANSLATING);
    }


    public static int heightDp(int state) { return state == Nv160LyrPure.HIDE ? 0 : 44; }


    public static long tickMs(int state, boolean efisien) {
        return state == Nv160LyrPure.HIDE ? (efisien ? 250L : 150L) : Nv160LyrPure.frameMs(efisien);
    }


    public static int panelDecide(boolean armed, boolean want, boolean hasActive, int status,
                                  long episodeMs, boolean sawTranslating, long sinceLeftMs,
                                  long failShownMs, boolean doneLatch) {
        if (!want || doneLatch) return Nv160LyrPure.HIDE;
        if (status == Nv160LyrPure.ST_TRANSLATING) {
            return episodeMs > Nv160LyrPure.CAP_MS
                    ? Nv160LyrPure.failedOrHide(failShownMs) : Nv160LyrPure.LOADING;
        }
        if (!armed) return Nv160LyrPure.HIDE;
        if (sawTranslating && status == Nv160LyrPure.ST_SUCCESS) return Nv160LyrPure.HIDE;
        if (!sawTranslating && hasActive && episodeMs >= STORED_GRACE_MS) return Nv160LyrPure.HIDE;
        return Nv160LyrPure.decide(true, false, status, episodeMs, sawTranslating,
                sinceLeftMs, failShownMs, false);
    }


    public static final class Episode {
        boolean prevWantInit, prevWant, armed, sawTranslating, done;
        long since, leftAt, failAt;

        public void reset() {
            prevWantInit = false; prevWant = false; armed = false;
            sawTranslating = false; done = false; since = 0; leftAt = 0; failAt = 0;
        }


        public int step(boolean want, boolean hasActive, int status, long nowMs) {
            if (!want) {
                reset();
                prevWantInit = true; prevWant = false;
                return Nv160LyrPure.HIDE;
            }
            if (!prevWantInit) {
                prevWantInit = true;
            } else if (!prevWant) {
                armed = true; since = nowMs;
                sawTranslating = false; done = false; leftAt = 0; failAt = 0;
            }
            prevWant = true;
            if (status == Nv160LyrPure.ST_TRANSLATING) {
                boolean newWork = !armed || (done && (!sawTranslating || leftAt != 0));
                if (newWork) { armed = true; done = false; since = nowMs; failAt = 0; }
                sawTranslating = true; leftAt = 0;
            } else if (sawTranslating && leftAt == 0) {
                leftAt = nowMs;
            }
            int s = panelDecide(armed, true, hasActive, status, armed ? nowMs - since : 0,
                    sawTranslating, leftAt == 0 ? -1 : nowMs - leftAt,
                    failAt == 0 ? -1 : nowMs - failAt, done);
            if (s == Nv160LyrPure.FAILED && failAt == 0) failAt = nowMs;
            if (s == Nv160LyrPure.HIDE && armed && (failAt != 0
                    || (!sawTranslating && hasActive && nowMs - since >= STORED_GRACE_MS)
                    || (sawTranslating && status == Nv160LyrPure.ST_SUCCESS))) {
                done = true;
            }
            return s;
        }
    }
}
