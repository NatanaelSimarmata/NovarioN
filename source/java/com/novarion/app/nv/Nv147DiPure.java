package com.novarion.app.nv;

/**
 * NovarioN 1.10 vc47 (worker di) — pure decisions for the draggable island progress bar and the in-place AI overlay panel.
 * No Android types, so qa147/di can test it on the VM.
 */
final class Nv147DiPure {
    private Nv147DiPure() {}

    // ------------------------------------------------------------------ progress drag (Nv137DiView card)
    /** Thumb radius used by Nv145DiArt.progress (non-thin): min(h/2, 7.5 dp). Track runs from R to w-R. */
    static float thumbR(float h, float dp) { return Math.min(h / 2f, 7.5f * dp); }

    /** Finger x (in the progress view's coordinates) -> fraction 0..1, same geometry as the drawn track. */
    static float fracAt(float x, float w, float h, float dp) {
        float r = thumbR(h, dp), span = w - 2f * r;
        if (span <= 1f) return 0f;
        float f = (x - r) / span;
        return f < 0f ? 0f : (f > 1f ? 1f : f);
    }

    /** May a drag start at x? Only on (or within slop of) the track, and only when the duration is known. */
    static boolean dragStarts(float x, float left, float right, float slop, long durMs) {
        if (durMs <= 0) return false;
        return x >= left - slop && x <= right + slop;
    }

    /** Seek target for a fraction, clamped so a drag to the very end does not skip the song (stays 1 s before the end). */
    static long seekMs(float frac, long durMs) {
        if (durMs <= 0) return 0;
        if (frac < 0f) frac = 0f; if (frac > 1f) frac = 1f;
        long ms = Math.round(frac * (double) durMs);
        long max = Math.max(0, durMs - 1000);
        return ms > max ? max : ms;
    }

    // ------------------------------------------------------------------ AI overlay panel
    static final int MIC_NOMATCH = 1, MIC_PERM = 2, MIC_BLOCKED = 3;

    /**
     * SpeechRecognizer error from the overlay (no Activity, so no system voice dialog fallback):
     * 6 speech timeout / 7 no match -> "didn't catch that"; 9 insufficient permissions -> permission text;
     * anything else before onReadyForSpeech = the phone did not let a background app use the mic -> BLOCKED
     * (type instead); after ready -> nothing usable heard.
     */
    static int micError(int code, boolean wasReady) {
        if (code == 6 || code == 7) return MIC_NOMATCH;
        if (code == 9) return wasReady ? MIC_NOMATCH : MIC_BLOCKED;
        if (!wasReady) return MIC_BLOCKED;
        return MIC_NOMATCH;
    }

    /** Start listening as soon as the overlay opens? Not when the mic was blocked over other apps last time (then: keyboard). */
    static boolean autoListen(boolean micPermission, boolean blockedBefore) {
        return micPermission && !blockedBefore;
    }

    /**
     * Auto-close of the overlay panel after a turn. Only when a command was actually executed (did / playback changed)
     * and the answer is short; a plain AI answer stays open so it can be read. Errors keep the panel open (user may retype).
     */
    static boolean autoCloseAfterTurn(boolean err, boolean didSomething, int answerLen) {
        if (err) return false;
        if (!didSomething) return false;
        return answerLen <= 160;
    }

    /** When the delayed auto-close fires: still the same turn, nothing typed, not listening / busy. */
    static boolean autoCloseNow(int turnAtSchedule, int turnNow, int typedLen, boolean listening, boolean busy) {
        return turnAtSchedule == turnNow && typedLen == 0 && !listening && !busy;
    }

    static final long AUTO_CLOSE_MS = 2200;

    /** "Tautkan dengan Google" from the overlay guest card opens NovarioN; the link starts on its resume within this window. */
    static final long LINK_WINDOW_MS = 15000;

    static boolean linkPending(long pendingAt, long now) {
        return pendingAt > 0 && now - pendingAt >= 0 && now - pendingAt <= LINK_WINDOW_MS;
    }

    /** Bottom padding of the overlay panel: the keyboard or the navigation bar, whichever is taller. */
    static int bottomPad(int imeBottom, int navBottom) { return Math.max(Math.max(0, imeBottom), Math.max(0, navBottom)); }
}
