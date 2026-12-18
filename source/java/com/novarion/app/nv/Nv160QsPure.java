package com.novarion.app.nv;

/**
 * 1.23 r9 (worker qs, r8 item 9 F): pure decisions for the QS tile background listen.
 *
 * r8 root cause: the transparent trampoline RecognitionLaunchActivity is singleTask +
 * translucent with NO android:taskAffinity, so it shares MainActivity's default affinity
 * (the package name). Launched with NEW_TASK while a NovarioN task exists, Android puts the
 * trampoline into that task and brings it to the front: MainActivity shows through the
 * translucent trampoline, and finish() reveals MainActivity — the app "opens" even though
 * listening itself is in the background service. patch160_qs.py gives the trampoline
 * taskAffinity="" (own task, same pattern as Nv146DiAct), so finishing it returns to the
 * app the user was in. No android.* here; tested in qa160/qs/.
 */
public final class Nv160QsPure {
    private Nv160QsPure() {}

    // Trampoline launch flags: NEW_TASK (required from TileService) | MULTIPLE_TASK (never
    // reuse/bring forward an existing task) | SINGLE_TOP (reuse a live trampoline instance).
    // Together with taskAffinity="" the trampoline is alone in its own task, translucent over
    // the user's current app; MainActivity's task is never brought forward.
    public static final int FLAG_NEW_TASK = 0x10000000;
    public static final int FLAG_MULTIPLE_TASK = 0x08000000;
    public static final int FLAG_SINGLE_TOP = 0x20000000;
    public static final int TRAMP_FLAGS = FLAG_NEW_TASK | FLAG_MULTIPLE_TASK | FLAG_SINGLE_TOP;

    /** Listen started by TileService.onClick calling startForegroundService directly (no activity). */
    public static final int ORIGIN_TILE_DIRECT = 3;

    // Synchronous start-attempt chain. The trampoline is first on every Android version: it is
    // the only way to collapse the QS panel (startActivityAndCollapse) and a visible activity
    // is the strongest while-in-use context for a microphone FGS on Android 14+. A direct
    // tile->FGS start cannot collapse the panel and a QS tile is not in the documented
    // while-in-use exemption list, so it is the fallback if the trampoline launch itself
    // throws, not the primary route. Asynchronous FGS refusal inside the service keeps the
    // r8 chain (Nv159Qs.startFailed): notification tap-start, then Kenali lagu notification,
    // then panel directly when notifications are off. Never a loop, never a dead end.
    public static final int ATTEMPT_TRAMPOLINE = 0;
    public static final int ATTEMPT_DIRECT = 1;
    public static final int ATTEMPT_NOTIF_TAP = 2;
    public static final int ATTEMPT_PANEL_NOTIF = 3;
    public static final int ATTEMPT_PANEL = 4;

    /** Next attempt after a synchronous failure of {@code stage}; ATTEMPT_PANEL is terminal. */
    public static int nextAfterSyncFail(int stage, boolean notificationsEnabled) {
        if (stage == ATTEMPT_TRAMPOLINE) return ATTEMPT_DIRECT;
        if (stage == ATTEMPT_DIRECT) return notificationsEnabled ? ATTEMPT_NOTIF_TAP : ATTEMPT_PANEL;
        if (stage == ATTEMPT_NOTIF_TAP) return notificationsEnabled ? ATTEMPT_PANEL_NOTIF : ATTEMPT_PANEL;
        return ATTEMPT_PANEL;
    }

    /**
     * True when the trampoline cannot land in MainActivity's task. A null affinity means the
     * default (package name), which MainActivity also uses -> same task -> r8 bug. An empty
     * affinity means no affinity -> always its own task.
     */
    public static boolean affinitySeparate(String trampolineAffinity, String mainAffinity, String packageName) {
        String tramp = trampolineAffinity == null ? packageName : trampolineAffinity;
        String main = mainAffinity == null ? packageName : mainAffinity;
        if (tramp.length() == 0) return true;
        return !tramp.equals(main);
    }
}
