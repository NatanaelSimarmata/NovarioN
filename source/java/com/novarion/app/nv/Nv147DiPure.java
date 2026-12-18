package com.novarion.app.nv;


final class Nv147DiPure {
    private Nv147DiPure() {}


    static float thumbR(float h, float dp) { return Math.min(h / 2f, 7.5f * dp); }


    static float fracAt(float x, float w, float h, float dp) {
        float r = thumbR(h, dp), span = w - 2f * r;
        if (span <= 1f) return 0f;
        float f = (x - r) / span;
        return f < 0f ? 0f : (f > 1f ? 1f : f);
    }


    static boolean dragStarts(float x, float left, float right, float slop, long durMs) {
        if (durMs <= 0) return false;
        return x >= left - slop && x <= right + slop;
    }


    static long seekMs(float frac, long durMs) {
        if (durMs <= 0) return 0;
        if (frac < 0f) frac = 0f; if (frac > 1f) frac = 1f;
        long ms = Math.round(frac * (double) durMs);
        long max = Math.max(0, durMs - 1000);
        return ms > max ? max : ms;
    }


    static final int MIC_NOMATCH = 1, MIC_PERM = 2, MIC_BLOCKED = 3;


    static int micError(int code, boolean wasReady) {
        if (code == 6 || code == 7) return MIC_NOMATCH;
        if (code == 9) return wasReady ? MIC_NOMATCH : MIC_BLOCKED;
        if (!wasReady) return MIC_BLOCKED;
        return MIC_NOMATCH;
    }


    static boolean autoListen(boolean micPermission, boolean blockedBefore) {
        return micPermission && !blockedBefore;
    }


    static boolean autoCloseAfterTurn(boolean err, boolean didSomething, int answerLen) {
        if (err) return false;
        if (!didSomething) return false;
        return answerLen <= 160;
    }


    static boolean autoCloseNow(int turnAtSchedule, int turnNow, int typedLen, boolean listening, boolean busy) {
        return turnAtSchedule == turnNow && typedLen == 0 && !listening && !busy;
    }

    static final long AUTO_CLOSE_MS = 2200;


    static final long LINK_WINDOW_MS = 15000;

    static boolean linkPending(long pendingAt, long now) {
        return pendingAt > 0 && now - pendingAt >= 0 && now - pendingAt <= LINK_WINDOW_MS;
    }


    static int bottomPad(int imeBottom, int navBottom) { return Math.max(Math.max(0, imeBottom), Math.max(0, navBottom)); }
}
