package com.novarion.app.nv;

/**
 * Truth Final r7 #19 (worker qs): pure decisions for the "Penelusuran Lagu" Quick Settings tile.
 * No android.* — unit-tested in qa158/qs. Tile states mirror android.service.quicksettings.Tile
 * (STATE_UNAVAILABLE=0, STATE_INACTIVE=1, STATE_ACTIVE=2); add-result codes mirror
 * android.app.StatusBarManager (NOT_ADDED=0, ALREADY_ADDED=1, ADDED=2, errors 1000..1005).
 */
public final class Nv158QsPure {
    private Nv158QsPure() {}

    // how the Pengaturan row adds the tile
    public static final int ADD_REQUEST = 0;   // Android 13+ (API 33): StatusBarManager.requestAddTileService prompt
    public static final int ADD_MANUAL = 1;    // older (e.g. Samsung A12 / Android 12): show edit-panel instructions

    // what to tell the user after a requestAddTileService result
    public static final int RES_ADDED = 0, RES_ALREADY = 1, RES_MANUAL = 2;

    // tile subtitle kinds
    public static final int SUB_READY = 0, SUB_LISTENING = 1, SUB_RESULT = 2, SUB_MIC = 3;

    public static final int TILE_UNAVAILABLE = 0, TILE_INACTIVE = 1, TILE_ACTIVE = 2;
    public static final long RESULT_FRESH_MS = 90000L;   // result subtitle/state stays 90 s after a find

    // Intent flags for tile -> MainActivity (NEW_TASK | SINGLE_TOP, same as the old RecognitionLaunchActivity)
    public static final int LAUNCH_FLAGS = 0x10000000 | 0x20000000;
    // PendingIntent flags (UPDATE_CURRENT | IMMUTABLE; immutable is mandatory on Android 12+)
    public static final int PI_FLAGS = 0x08000000 | 0x04000000;

    public static int addMode(int sdk) { return sdk >= 33 ? ADD_REQUEST : ADD_MANUAL; }

    /** StatusBarManager result code -> user feedback. Anything unexpected falls back to manual instructions. */
    public static int resultAction(int code) {
        if (code == 2) return RES_ADDED;
        if (code == 1) return RES_ALREADY;
        return RES_MANUAL;   // 0 = user declined, 1000..1005 = errors, anything else
    }

    public static boolean resultFresh(long ageMs) { return ageMs >= 0 && ageMs < RESULT_FRESH_MS; }

    /**
     * Tile visual state. Never UNAVAILABLE: the tile is usable anytime — without the mic permission it
     * still opens Kenali lagu, whose own permission flow asks (typing a lyric works without the mic).
     */
    public static int tileState(boolean listening, long resultAgeMs) {
        return (listening || resultFresh(resultAgeMs)) ? TILE_ACTIVE : TILE_INACTIVE;
    }

    public static int subtitleKind(boolean listening, long resultAgeMs, boolean micGranted) {
        if (listening) return SUB_LISTENING;
        if (resultFresh(resultAgeMs)) return SUB_RESULT;
        return micGranted ? SUB_READY : SUB_MIC;
    }

    /**
     * Re-tap while the Kenali lagu panel is already open (launchSingleTop keeps the same panel):
     * restart listening only from idle / hand-off, never interrupt a running listen/catch/sing/say.
     * Panel states: 0 idle, 1 ambient, 2 catch-lyrics, 3 sing, 4 busy, 5 hand-off, 6 say-title.
     */
    public static boolean shouldRestart(int panelState) { return panelState == 0 || panelState == 5; }

    /** Tile subtitle label cap (result "Title – Artist" can be long); null-safe. */
    public static String clampLabel(String s, int max) {
        if (s == null) return "";
        s = s.trim();
        if (max < 4 || s.length() <= max) return s;
        return s.substring(0, max - 1).trim() + "…";
    }
}
