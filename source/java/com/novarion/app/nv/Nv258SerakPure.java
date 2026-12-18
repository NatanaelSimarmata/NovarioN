package com.novarion.app.nv;


public final class Nv258SerakPure {
    private Nv258SerakPure() {}


    public static final long TR_BACKOFF_FIRST_MS = 45000L;

    public static final long TR_BACKOFF_MAX_MS = 300000L;


    public static long translationBackoffMs(int failures) {
        if (failures <= 0) return 0L;
        long d = TR_BACKOFF_FIRST_MS;
        for (int i = 1; i < failures && d < TR_BACKOFF_MAX_MS; i++) d *= 2L;
        return Math.min(d, TR_BACKOFF_MAX_MS);
    }


    public static boolean mayRequestTranslation(String req, String lastReq, long lastAtMs,
                                                int failures, boolean inFlight, long nowMs) {
        if (req == null) return false;
        if (inFlight) return false;
        if (!req.equals(lastReq)) return true;
        if (lastAtMs <= 0) return true;
        long wait = failures > 0 ? translationBackoffMs(failures) : TR_BACKOFF_FIRST_MS;
        return nowMs - lastAtMs >= wait;
    }


    public static final int ST_IDLE = 1, ST_BUFFERING = 2, ST_READY = 3, ST_ENDED = 4;

    public static final int WD_MAX_TRIES = 3;


    public static long watchdogDelayMs(int tries) {
        if (tries <= 0) return 12000L;
        if (tries == 1) return 25000L;
        return 45000L;
    }


    public static boolean resumableError(int errorCode) {
        return errorCode >= 2000 && errorCode < 3000;
    }


    public static boolean shouldResume(int playbackState, boolean sameSong, long posMs,
                                       long durMs, int tries) {
        if (playbackState != ST_IDLE) return false;
        if (!sameSong) return false;
        if (tries >= WD_MAX_TRIES) return false;
        if (durMs > 0 && posMs >= durMs - 2000L) return false;
        return true;
    }


    public static boolean floatOutputOk(int minBufferBytes, int rate, int ch) {
        if (minBufferBytes <= 0 || rate <= 0 || ch <= 0) return false;
        long oneSecond = (long) rate * ch * 4L;
        return minBufferBytes <= oneSecond;
    }


    public static boolean audioOutputError(int errorCode) {
        return errorCode >= 5000 && errorCode < 6000;
    }


    public static final float CEIL_KNEE = 0.98f;


    public static float softCeil(float x) {
        if (Float.isNaN(x) || Float.isInfinite(x)) return 0f;
        float a = Math.abs(x);
        if (a <= CEIL_KNEE) return x;
        float t = CEIL_KNEE + (float) Math.tanh((a - CEIL_KNEE) / (1f - CEIL_KNEE)) * (1f - CEIL_KNEE);
        if (t > 0.999f) t = 0.999f;
        return x < 0 ? -t : t;
    }
}
