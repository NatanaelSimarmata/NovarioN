package com.novarion.app.nv;

/**
 * NovarioN 1.23 r10 (worker lyr) — pure rules for the translation loading pill INSIDE the
 * lyrics settings sheet (LyricsMenu, shared by the Vinyl panel and the full-lyrics view).
 *
 * r9 bug (Nova Nt): the pill/dots lived only on the lyrics surface behind the sheet, and in
 * Vinyl the request itself only started after the sheet closed (the overlay is hidden while a
 * menu is visible, so Nv145PlView.bind/pollFx never ran). The sheet therefore showed nothing
 * while the user waited in it. r10: Nv161Lyr draws this pill in the sheet and Nv145Pl keeps
 * binding (fx poll) while the menu is visible, so the request starts on the tap.
 *
 * Episode arming (the sheet cannot see the translated lines, so arrival is inferred honestly):
 *  - arm on the tap itself (want false -> true while the sheet is open: instant feedback,
 *    before the helper even enters Translating) or on observing Translating (sheet opened
 *    while a translation is already running);
 *  - sheet opened with translation already on and not Translating = already arrived: HIDE,
 *    never flash a spinner for a finished/stored translation;
 *  - armed but Translating never comes and hasActiveTranslations turned on: a stored
 *    translation was loaded instead of requested -> HIDE after STORED_GRACE_MS;
 *  - Success after Translating = arrived -> HIDE; Error / never-started / hard cap ->
 *    FAILED briefly, then HIDE (Nv160LyrPure rules, no infinite spinner);
 *  - a retry that re-enters Translating after a shown failure re-arms; the same Translating
 *    that hit the hard cap does not.
 */
public final class Nv161LyrPure {
    private Nv161LyrPure() {}

    /** Armed, hasActive on, but no Translating within this window: stored translation loaded. */
    public static final long STORED_GRACE_MS = 3000L;

    /** Translation wanted as seen from the sheet: tapped ON for this song, already active,
     *  or the helper is translating right now; an OFF tap for this song wins over all. */
    public static boolean wantPanel(boolean latched, boolean hasActive, int status, boolean cleared) {
        return !cleared && (latched || hasActive || status == Nv160LyrPure.ST_TRANSLATING);
    }

    /** Sheet pill row height: collapsed to nothing while hidden (sheet layout unchanged). */
    public static int heightDp(int state) { return state == Nv160LyrPure.HIDE ? 0 : 44; }

    /** View tick: animation rate while shown, slower idle watch for the tap while hidden. */
    public static long tickMs(int state, boolean efisien) {
        return state == Nv160LyrPure.HIDE ? (efisien ? 250L : 150L) : Nv160LyrPure.frameMs(efisien);
    }

    /**
     * One decision for the sheet pill. armed/episodeMs/sawTranslating/sinceLeftMs/failShownMs/
     * doneLatch are the Episode bookkeeping below; status is Nv160LyrPure.ST_*.
     */
    public static int panelDecide(boolean armed, boolean want, boolean hasActive, int status,
                                  long episodeMs, boolean sawTranslating, long sinceLeftMs,
                                  long failShownMs, boolean doneLatch) {
        if (!want || doneLatch) return Nv160LyrPure.HIDE;
        if (status == Nv160LyrPure.ST_TRANSLATING) {
            return episodeMs > Nv160LyrPure.CAP_MS
                    ? Nv160LyrPure.failedOrHide(failShownMs) : Nv160LyrPure.LOADING;
        }
        if (!armed) return Nv160LyrPure.HIDE;   // opened already-on, not translating: arrived
        if (sawTranslating && status == Nv160LyrPure.ST_SUCCESS) return Nv160LyrPure.HIDE;
        if (!sawTranslating && hasActive && episodeMs >= STORED_GRACE_MS) return Nv160LyrPure.HIDE;
        return Nv160LyrPure.decide(true, false, status, episodeMs, sawTranslating,
                sinceLeftMs, failShownMs, false);
    }

    /** Mutable episode state for one sheet view; feed it the sheet-visible facts each tick. */
    public static final class Episode {
        boolean prevWantInit, prevWant, armed, sawTranslating, done;
        long since, leftAt, failAt;

        public void reset() {
            prevWantInit = false; prevWant = false; armed = false;
            sawTranslating = false; done = false; since = 0; leftAt = 0; failAt = 0;
        }

        /** Returns Nv160LyrPure.HIDE / LOADING / FAILED for this tick. */
        public int step(boolean want, boolean hasActive, int status, long nowMs) {
            if (!want) {   // toggle OFF (or another song): forget the episode at once
                reset();
                prevWantInit = true; prevWant = false;
                return Nv160LyrPure.HIDE;
            }
            if (!prevWantInit) {
                prevWantInit = true;   // sheet opened already-on: arm only via Translating below
            } else if (!prevWant) {
                armed = true; since = nowMs;   // the tap: show immediately, request may lag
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
                done = true;   // stay hidden for this episode (a real retry re-arms above)
            }
            return s;
        }
    }
}
