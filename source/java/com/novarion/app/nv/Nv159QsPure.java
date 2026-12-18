package com.novarion.app.nv;

/**
 * 1.23 r8 #9 (worker qs): pure decisions for the QS tile "Penelusuran Lagu" background listen.
 * No android.* here; Nv159Qs / Nv159QsSvc execute the decisions. Tested in qa159/qs/.
 */
public final class Nv159QsPure {
    private Nv159QsPure() {}

    // what a tile tap does
    public static final int TAP_START = 0;        // mic granted: invisible trampoline -> microphone FGS, app stays closed
    public static final int TAP_STOP = 1;         // already listening in background: tap again cancels
    public static final int TAP_OPEN_PANEL = 2;   // no mic permission (or panel already listening): open Kenali lagu
    public static final int TAP_UNLOCK_START = 3; // locked phone: unlockAndRun first, then TAP_START
    public static final int TAP_UNLOCK_PANEL = 4; // locked + no mic: unlockAndRun first, then TAP_OPEN_PANEL

    /**
     * Tile tap decision. Stopping never needs unlock or the mic permission. Without RECORD_AUDIO a
     * microphone FGS cannot be created on Android 14+ (SecurityException) and would hear silence
     * before that, so the first-ever tap still opens the panel, whose own flow asks the permission;
     * every later tap listens in the background. If the in-app panel is already listening, bring it
     * forward instead of running a second microphone capture.
     */
    public static int tapAction(boolean svcRunning, boolean panelListening, boolean micGranted, boolean locked) {
        if (svcRunning) return TAP_STOP;
        if (panelListening || !micGranted) return locked ? TAP_UNLOCK_PANEL : TAP_OPEN_PANEL;
        return locked ? TAP_UNLOCK_START : TAP_START;
    }

    // where a listen attempt was started from
    public static final int ORIGIN_TRAMPOLINE = 0;   // tile -> transparent RecognitionLaunchActivity (visible activity)
    public static final int ORIGIN_NOTIFICATION = 1; // user tapped our fallback notification (while-in-use exemption)
    public static final int ORIGIN_PANEL = 2;        // reserved: never used to start the service today

    // what to do when the OS blocks the background listen (FGS start / startForeground / silenced mic)
    public static final int FAIL_NOTIFY_TAP_START = 0; // notification; tapping it starts the FGS (notification exemption)
    public static final int FAIL_NOTIFY_OPEN_PANEL = 1;// notification; tapping it opens Kenali lagu (never-reject)
    public static final int FAIL_OPEN_PANEL = 2;       // notifications off: open Kenali lagu directly (best effort)

    /**
     * One retry through a notification tap is worthwhile (interacting with a notification is an
     * explicit while-in-use exemption on Android 14+, unlike a QS tile). If even that is blocked,
     * do not loop: the next notification opens the Kenali lagu panel instead.
     */
    public static int failAction(int origin, boolean notificationsEnabled) {
        if (!notificationsEnabled) return FAIL_OPEN_PANEL;
        return origin == ORIGIN_NOTIFICATION ? FAIL_NOTIFY_OPEN_PANEL : FAIL_NOTIFY_TAP_START;
    }

    // background-listen phases (notification text + state machine)
    public static final int PH_AMBIENT = 0;  // Shazam attempts on ambient audio (Nv146Rc.Ambient, up to ~12 s)
    public static final int PH_CATCH = 1;    // no match: catch the lyrics still playing (SpeechRecognizer)
    public static final int PH_LOOKUP = 2;   // LRCLIB titles for the caught words
    public static final int PH_DONE = 3;

    // what an ambient finish leads to
    public static final int AMB_FOUND = 0;
    public static final int AMB_CATCH = 1;
    public static final int AMB_BLOCKED = 2; // mic delivered exact silence: OS silenced a background capture

    /**
     * Ambient result routing. Exact-zero level over a real capture window means Android handed us a
     * silenced microphone (background-capture muting), not a quiet room (a real mic always has some
     * noise floor) — retry via the notification/panel fallback instead of pretending to listen.
     */
    public static int ambientNext(boolean matched, float maxLevel, long capturedMs) {
        if (matched) return AMB_FOUND;
        if (capturedMs >= 3000 && maxLevel <= 0.0f) return AMB_BLOCKED;
        return AMB_CATCH;
    }

    /** Speech-catch routing: words -> LRCLIB lookup; nothing heard -> open Jelajahi honestly. */
    public static final int CATCH_LOOKUP = 0, CATCH_EXPLORE = 1;
    public static int catchNext(int alternatives) { return alternatives > 0 ? CATCH_LOOKUP : CATCH_EXPLORE; }

    // opening the result in Jelajahi from the service
    public static final int OPEN_WAIT = 0;    // direct launch sent, MainActivity has not confirmed yet
    public static final int OPEN_DONE = 1;    // handleIntent confirmed: no result notification needed
    public static final int OPEN_NOTIFY = 2;  // not confirmed in time (BAL blocked / gate): heads-up notification

    /** Background activity launch may be silently blocked; only a confirmed handleIntent counts. */
    public static int openNext(boolean confirmed, long waitedMs) {
        if (confirmed) return OPEN_DONE;
        return waitedMs >= OPEN_CONFIRM_MS ? OPEN_NOTIFY : OPEN_WAIT;
    }

    public static final long OPEN_CONFIRM_MS = 1800L;   // cold start + compose nav can take a while
    public static final long TRAMPOLINE_MS = 150L;      // let the transparent activity become visible first
    public static final long TRAMPOLINE_MAX_MS = 2500L; // finish it even if the service never confirms
    public static final long WATCHDOG_MS = 75000L;      // ambient+shazam+speech+LRCLIB hard cap
    public static final int FGS_TYPE_MICROPHONE = 128;  // ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE (API 29+)

    /** startForeground(id, notif, type) exists from API 29; older (Samsung A12 is 31, minSdk 26) untyped. */
    public static boolean typedForeground(int sdk) { return sdk >= 29; }

    /** Notification ids (own range, away from cast 149x / recognition widget ids). */
    public static final int NOTIF_LISTEN = 15901;
    public static final int NOTIF_RESULT = 15902;
    public static final int NOTIF_FALLBACK = 15903;
}
