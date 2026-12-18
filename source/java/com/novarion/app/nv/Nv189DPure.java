package com.novarion.app.nv;

/**
 * NovarioN 1.23 r33 worker D: pure decisions (no android.*; qa189d).
 * 7 muted users, 11a task-clear, 11c Bluetooth resume, 11e keep-screen default.
 * Player states mirror Media3 Player: 1 IDLE, 2 BUFFERING, 3 READY, 4 ENDED.
 */
public final class Nv189DPure {
    private Nv189DPure() {}

    // ---- 7: Studio mute blocks chat/voice only, never joining Dengar Bersama
    public static boolean canJoinRoom(boolean muted) { return true; }
    public static boolean canChat(boolean muted) { return !muted; }
    public static boolean canVoice(boolean muted) { return !muted; }

    // ---- 11a: 'Hentikan musik saat aplikasi ditutup' OFF + task removed.
    // Media3 super.onTaskRemoved pauseAllPlayersAndStopSelf() unless the
    // notification manager startedInForeground AND a player isPlaying() at
    // that instant, so buffering / a momentary !isPlaying killed playback
    // despite OFF. Keep the service whenever playback is intended and live.
    public static boolean keepOnTaskClear(boolean playWhenReady, int state) {
        return playWhenReady && (state == 2 || state == 3);
    }

    // ---- 11c: 'Lanjutkan saat Bluetooth tersambung'
    // Resume when paused in READY, and also while BUFFERING (playWhenReady
    // then takes effect as soon as the buffer is ready). IDLE/ENDED: no.
    public static boolean btState(int state) { return state == 2 || state == 3; }

    /** AudioDeviceInfo types that count as Bluetooth/headset output. */
    public static boolean btType(int type) {
        return type == 7        // TYPE_BLUETOOTH_SCO
                || type == 8   // TYPE_BLUETOOTH_A2DP
                || type == 23  // TYPE_HEARING_AID
                || type == 26  // TYPE_BLE_HEADSET
                || type == 27  // TYPE_BLE_SPEAKER
                || type == 30; // TYPE_BLE_BROADCAST
    }

    // ---- 11e: 'Jaga layar tetap menyala' default OFF.
    // DataStore distinguishes unset (null) from an explicit choice, so only
    // fresh/unset users get OFF; an explicit ON/OFF is never overridden.
    public static boolean keepScreenOn(Boolean stored) {
        return stored != null && stored.booleanValue();
    }
}
