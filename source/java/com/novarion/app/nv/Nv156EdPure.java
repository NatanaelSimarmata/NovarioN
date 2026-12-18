package com.novarion.app.nv;

/**
 * NovarioN 1.23 r5 (worker ed) — pure decisions (no android.*), unit-tested in qa156/ed.
 *
 * Item 5  (Template Standar starts empty): which parts of the old playlist layout the Standar look draws.
 *   std = 0 : project saved before r5 (field missing in its JSON)  -> list + lyric exactly as before (old projects unchanged)
 *   std = 1 : r5 "builder" Standar                                 -> only what the user switched on (both off at start)
 *   Gaya Spotify / built-in templates are never affected (they use their own renderers).
 *
 * Item 13 (Back = same question as X): order of a Back press and the "changed since open" rule.
 */
public final class Nv156EdPure {
    private Nv156EdPure() {}

    // ------------------------------------------------------------------ item 5
    /** Standar draws the song list rows (+ glowing lines). */
    public static boolean stdRows(int std, boolean sRows) { return std == 0 || sRows; }
    /** Standar draws the synced lyric line. */
    public static boolean stdLyric(int std, boolean sLyr) { return std == 0 || sLyr; }

    /**
     * A brand-new Video project (Buat Proyek > Video): nothing restored from a saved project, no Galeri Template parts,
     * no song yet. Only then the Standar look starts empty (std = 1).
     */
    public static boolean freshProject(String projId, boolean restored, boolean galleryParts, int clips) {
        return projId == null && !restored && !galleryParts && clips == 0;
    }

    /** Flipping a Standar part of an old (std 0) project: both parts become explicit (on) first, then the flip applies. */
    public static boolean[] flip(int std, boolean sRows, boolean sLyr, boolean rowsPart) {
        boolean r = stdRows(std, sRows), l = stdLyric(std, sLyr);
        if (rowsPart) r = !r; else l = !l;
        return new boolean[]{r, l};
    }

    // ------------------------------------------------------------------ item 13
    public static final int B_NONE = 0, B_CONSUMED = 1, B_EXIT = 2, B_ASK = 3;

    /**
     * What a Back press (or X) does after the inner layers had their chance.
     * @param innerConsumed a selection / expanded grid / sub-mode registered by a tool consumed it
     * @param shellConsumed the editor shell closed fullscreen preview or the open tool panel
     * @param empty         nothing in the project at all (no song, no layer, never saved)
     * @param changed       state differs from the state at open (or last save)
     */
    public static int back(boolean innerConsumed, boolean shellConsumed, boolean empty, boolean changed) {
        if (innerConsumed || shellConsumed) return B_CONSUMED;
        if (empty || !changed) return B_EXIT;
        return B_ASK;
    }

    /** X button: same as Back but never closes a panel first (the X is always "leave the editor"). */
    public static int close(boolean empty, boolean changed) { return back(false, false, empty, changed); }

    /** Unknown state counts as changed (never discard silently). */
    public static boolean changed(String clean, String now) {
        if (clean == null || now == null) return true;
        return !clean.equals(now);
    }

    /**
     * The "clean" reference moves only while the user has not edited anything yet (song loading, auto start on the densest
     * lyrics, restoring media are not edits). After the first real edit it stays the state at open.
     */
    public static String nextClean(String clean, String snap, boolean userEdited) {
        if (snap == null) return clean;
        if (clean == null || !userEdited) return snap;
        return clean;
    }

    /** One physical Back can arrive twice (key event + OnBackInvokedCallback on some ROMs): ignore a repeat within 250 ms. */
    public static final long DEDUPE_MS = 250;
    public static boolean accept(long last, long now) { return last <= 0 || now - last >= DEDUPE_MS || now < last; }
}
