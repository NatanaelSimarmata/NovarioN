package com.novarion.app.nv;

/**
 * NovarioN 1.23 r9 (worker lyr, S6) — pure rules for the lyrics-translation loading animation.
 *
 * One honest state machine shared by the Vinyl quick lyrics / lyrics panel (Nv151LyFx feeds it)
 * and documented for the full-lyrics header row (there the original composition already branches
 * on TranslationStatus$Translating, so the row exists exactly while translating):
 *  - LOADING only while a translation is wanted, none has arrived yet, and the episode is young;
 *  - FAILED (briefly, then HIDE) on a real Error status, on a finished-but-empty result, when the
 *    request never starts, or after the hard cap — never an infinite spinner;
 *  - HIDE as soon as any translated line arrives or translation is no longer wanted.
 * A stale status from a previous song/request must not flash FAILED: Error/Success only count
 * once Translating was seen inside this episode (sawTranslating).
 */
public final class Nv160LyrPure {
    private Nv160LyrPure() {}

    public static final int HIDE = 0, LOADING = 1, FAILED = 2;
    public static final int ST_IDLE = 0, ST_TRANSLATING = 1, ST_SUCCESS = 2, ST_ERROR = 3;

    /** Hard cap for one pending episode (covers the fx 45 s retry once: 45 + 45). */
    public static final long CAP_MS = 90000L;
    /** Wanted but the helper never entered Translating (no DB / no entity / dead request). */
    public static final long NO_START_MS = 12000L;
    /** After leaving Translating, give published lines a moment to land before calling it empty. */
    public static final long SETTLE_MS = 3000L;
    /** How long the honest failure pill stays before disappearing. */
    public static final long FAIL_SHOW_MS = 8000L;

    /**
     * @param want            translation wanted for this song (active / latched / stored)
     * @param anyTranslated   at least one translated line is available for display
     * @param status          ST_* from LyricsTranslationHelper.status
     * @param episodeMs       ms since this pending episode started (first want with nothing arrived)
     * @param sawTranslating  Translating was observed inside this episode
     * @param sinceLeftMs     ms since status left Translating in this episode, -1 if it never did
     * @param failShownMs     ms since FAILED was first shown for this episode, -1 if not shown yet
     * @param doneLatch       a previous FAILED already expired for this episode (stay hidden)
     */
    public static int decide(boolean want, boolean anyTranslated, int status, long episodeMs,
                             boolean sawTranslating, long sinceLeftMs, long failShownMs, boolean doneLatch) {
        if (!want || anyTranslated) return HIDE;
        if (doneLatch) return HIDE;
        if (status == ST_TRANSLATING) {
            return episodeMs > CAP_MS ? failedOrHide(failShownMs) : LOADING;
        }
        if (status == ST_ERROR && sawTranslating) return failedOrHide(failShownMs);
        if (sawTranslating) {
            // Success / Idle after Translating: lines may still be landing; after the settle
            // window with nothing arrived the result was empty/cancelled — say so, briefly.
            if (sinceLeftMs >= 0 && sinceLeftMs < SETTLE_MS) return LOADING;
            return failedOrHide(failShownMs);
        }
        // Not started yet (just tapped, request about to be sent) — spin, but not forever.
        if (episodeMs > NO_START_MS) return failedOrHide(failShownMs);
        return LOADING;
    }

    static int failedOrHide(long failShownMs) {
        return failShownMs >= 0 && failShownMs >= FAIL_SHOW_MS ? HIDE : FAILED;
    }

    /** Redraw step for the dots. Efisien: half the rate, still clearly moving. */
    public static long frameMs(boolean efisien) { return efisien ? 180L : 90L; }

    /** Dot bounce phase 0..1 for dot i (0..2) at time nowMs; Efisien quantises to frame steps. */
    public static float dotPhase(long nowMs, int i, boolean efisien) {
        long t = efisien ? (nowMs / 180L) * 180L : nowMs;
        double p = ((t % 1080L) / 1080.0) - i * 0.16;
        p = p - Math.floor(p);
        return (float) (0.5 - 0.5 * Math.cos(p * 2.0 * Math.PI));
    }

    /** Dot alpha 90..255 following the same wave. */
    public static int dotAlpha(long nowMs, int i, boolean efisien) {
        return 90 + Math.round(165f * dotPhase(nowMs, i, efisien));
    }
}
