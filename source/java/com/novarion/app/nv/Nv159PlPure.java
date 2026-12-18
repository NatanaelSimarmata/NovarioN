package com.novarion.app.nv;


public final class Nv159PlPure {
    private Nv159PlPure() {}


    public static float arcYAt(float cx, float cy, float ra, float x) {
        float dx = x - cx;
        if (ra <= 0f || Math.abs(dx) >= ra) return cy;
        return cy + (float) Math.sqrt(ra * (double) ra - dx * (double) dx);
    }


    public static float vinylBadgeCy(float arcCx, float arcCy, float arcR, float arcEndY,
                                     float rightX, float badgeW, float badgeH, float gap,
                                     float oldOffset, float maxBottom) {
        float oldCy = arcEndY + oldOffset;
        float clearCy = arcYAt(arcCx, arcCy, arcR, rightX - Math.max(0f, badgeW)) + gap + badgeH / 2f;
        float cy = Math.max(oldCy, clearCy);
        if (maxBottom > 0f) cy = Math.max(oldCy, Math.min(cy, maxBottom - badgeH / 2f));
        return cy;
    }


    public static boolean storedMatches(String translated, String storedLang, String storedMode,
                                        String lang, String mode) {
        return translated != null && !translated.trim().isEmpty()
                && lang != null && lang.equals(storedLang)
                && mode != null && mode.equals(storedMode);
    }


    public static boolean wantTranslation(boolean active, boolean latchedForSong, boolean stored) {
        return active || latchedForSong || stored;
    }


    public static boolean storedUsable(boolean stored, boolean clearedForSong) {
        return stored && !clearedForSong;
    }


    public static boolean acceptEmission(int emissionIndex, boolean hadReplay) {
        return !(emissionIndex == 0 && hadReplay);
    }


    public static String latchAfter(String latchId, boolean manual, String songId) {
        return manual ? songId : null;
    }


    public static boolean latchedFor(String latchId, String songId) {
        return latchId != null && songId != null && (latchId.equals(songId) || "*".equals(latchId));
    }


    public static boolean shouldSyncDb(String syncedKey, String key, boolean latchedForSong, boolean clearedForSong) {
        return key != null && !key.equals(syncedKey) && !latchedForSong && !clearedForSong;
    }
}
