package com.novarion.app.nv;

/**
 * NovarioN 1.23 r8 (worker pl) — pure logic, no Android classes (unit-tested in qa159/pl).
 *
 * #5 Vinyl quality badge: the r7 spot (arc end + 38 dp) put the pill ON the curved progress line,
 * because the arc keeps descending to the left of its end point and the pill extends left from the
 * right edge — the wider the pill (network icon / "Lossless"), the higher the arc is at its left
 * edge. vinylBadgeCy lowers the pill until its top clears the arc at its own left edge.
 *
 * #6 Vinyl quick-lyrics translation: the sheet toggle does not write a preference. Tapping it ON
 * only emits LyricsTranslationHelper.manualTrigger (collected solely by the original lyrics
 * composition, which Vinyl replaces) and hasActiveTranslations only becomes true after
 * translateLyrics / loadTranslationsFromDatabase has run. Gating the Vinyl fx on
 * hasActiveTranslations alone is therefore a chicken-and-egg: in a Vinyl-first flow it never turns
 * true and translation is never requested or loaded. The want rule below adds the two signals the
 * original view effectively uses: the user's manual tap (latched per song, see Nv159Pl) and a
 * stored translation for this song/language/mode.
 */
public final class Nv159PlPure {
    private Nv159PlPure() {}

    // ================================================================== #5 badge geometry
    /** Y of the progress arc (circle centre cx,cy, radius ra) at x; cy when x is past the circle. */
    public static float arcYAt(float cx, float cy, float ra, float x) {
        float dx = x - cx;
        if (ra <= 0f || Math.abs(dx) >= ra) return cy;
        return cy + (float) Math.sqrt(ra * (double) ra - dx * (double) dx);
    }

    /**
     * Centre Y for the Vinyl badge pill: never higher than the r7 spot (arcEndY + oldOffset), lowered
     * so the pill top is at least gap below the arc at the pill's left edge (rightX - badgeW), and
     * capped so the pill bottom stays above maxBottom (the quick-lyrics bottom / mode pill) unless
     * even the r7 spot already crossed it. All px.
     */
    public static float vinylBadgeCy(float arcCx, float arcCy, float arcR, float arcEndY,
                                     float rightX, float badgeW, float badgeH, float gap,
                                     float oldOffset, float maxBottom) {
        float oldCy = arcEndY + oldOffset;
        float clearCy = arcYAt(arcCx, arcCy, arcR, rightX - Math.max(0f, badgeW)) + gap + badgeH / 2f;
        float cy = Math.max(oldCy, clearCy);
        if (maxBottom > 0f) cy = Math.max(oldCy, Math.min(cy, maxBottom - badgeH / 2f));
        return cy;
    }

    // ================================================================== #6 translation want / latch
    /** Stored translation belongs to the chosen language + mode (same check as loadTranslationsFromDatabase). */
    public static boolean storedMatches(String translated, String storedLang, String storedMode,
                                        String lang, String mode) {
        return translated != null && !translated.trim().isEmpty()
                && lang != null && lang.equals(storedLang)
                && mode != null && mode.equals(storedMode);
    }

    /** Show/request translation in Vinyl: already active, user tapped the sheet toggle for this
     *  song (latched), or a stored translation for this song/language/mode exists. */
    public static boolean wantTranslation(boolean active, boolean latchedForSong, boolean stored) {
        return active || latchedForSong || stored;
    }

    /** A stored translation is usable unless the user just tapped the toggle OFF for this song
     *  (the entity in hand may still carry the not-yet-cleared stored text for a poll or two). */
    public static boolean storedUsable(boolean stored, boolean clearedForSong) {
        return stored && !clearedForSong;
    }

    /**
     * The trigger flows are SharedFlows with replay = 1: a fresh collector immediately receives the
     * last tap from before it started (possibly another song / an earlier session). That first
     * emission is stale and must not latch translation on; later emissions are real taps.
     * hadReplay = the flow already held a value when collecting started.
     */
    public static boolean acceptEmission(int emissionIndex, boolean hadReplay) {
        return !(emissionIndex == 0 && hadReplay);
    }

    /** Latch state after a trigger: manual tap latches to that song, clear (toggle OFF) unlatches. */
    public static String latchAfter(String latchId, boolean manual, String songId) {
        return manual ? songId : null;
    }

    /** Is the latch for this song? "*" = tap seen but the song id could not be read at tap time;
     *  it binds to the song of the next fx poll (the sheet is over that song). */
    public static boolean latchedFor(String latchId, String songId) {
        return latchId != null && songId != null && (latchId.equals(songId) || "*".equals(latchId));
    }

    /**
     * Mirror the original lyrics view: loadTranslationsFromDatabase once per lyrics+language+mode
     * key so hasActiveTranslations (the sheet toggle) and the per-line flows match this song —
     * but never while the user just tapped ON for this song (it would flip the toggle back off
     * and clear the flows while the request is in flight), and never after an OFF tap for this
     * song (the entity in hand may still carry the stored text being cleared, which would flip
     * the toggle back on and resurrect the sub-line).
     */
    public static boolean shouldSyncDb(String syncedKey, String key, boolean latchedForSong, boolean clearedForSong) {
        return key != null && !key.equals(syncedKey) && !latchedForSong && !clearedForSong;
    }
}
