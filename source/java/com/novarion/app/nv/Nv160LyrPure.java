package com.novarion.app.nv;


public final class Nv160LyrPure {
    private Nv160LyrPure() {}

    public static final int HIDE = 0, LOADING = 1, FAILED = 2;
    public static final int ST_IDLE = 0, ST_TRANSLATING = 1, ST_SUCCESS = 2, ST_ERROR = 3;


    public static final long CAP_MS = 90000L;

    public static final long NO_START_MS = 12000L;

    public static final long SETTLE_MS = 3000L;

    public static final long FAIL_SHOW_MS = 8000L;


    public static int decide(boolean want, boolean anyTranslated, int status, long episodeMs,
                             boolean sawTranslating, long sinceLeftMs, long failShownMs, boolean doneLatch) {
        if (!want || anyTranslated) return HIDE;
        if (doneLatch) return HIDE;
        if (status == ST_TRANSLATING) {
            return episodeMs > CAP_MS ? failedOrHide(failShownMs) : LOADING;
        }
        if (status == ST_ERROR && sawTranslating) return failedOrHide(failShownMs);
        if (sawTranslating) {


            if (sinceLeftMs >= 0 && sinceLeftMs < SETTLE_MS) return LOADING;
            return failedOrHide(failShownMs);
        }

        if (episodeMs > NO_START_MS) return failedOrHide(failShownMs);
        return LOADING;
    }

    static int failedOrHide(long failShownMs) {
        return failShownMs >= 0 && failShownMs >= FAIL_SHOW_MS ? HIDE : FAILED;
    }


    public static long frameMs(boolean efisien) { return efisien ? 180L : 90L; }


    public static float dotPhase(long nowMs, int i, boolean efisien) {
        long t = efisien ? (nowMs / 180L) * 180L : nowMs;
        double p = ((t % 1080L) / 1080.0) - i * 0.16;
        p = p - Math.floor(p);
        return (float) (0.5 - 0.5 * Math.cos(p * 2.0 * Math.PI));
    }


    public static int dotAlpha(long nowMs, int i, boolean efisien) {
        return 90 + Math.round(165f * dotPhase(nowMs, i, efisien));
    }
}
