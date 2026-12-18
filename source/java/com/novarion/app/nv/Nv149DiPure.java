package com.novarion.app.nv;

/**
 * NovarioN 1.12 vc49 task 2 (Nova 2026-12-11 14:07/14:08) — pure logic for the Dynamic Island card's title + lyric line
 * (no Android classes, unit-tested in qa149/di).
 *  - Title and lyric line wrap to at most 2 lines, never marquee; the font shrinks step by step until the text fits
 *    2 lines; if it still does not fit at the smallest size the text is cut with "…" (title by TextView ellipsize,
 *    lyric by a cut copy of the line).
 *  - The lyric line uses the chosen "Animasi lirik" (pref ly147_anim, same 8 as the floating lyrics panel).
 *  - The lyric spot is a fixed 2-line slot, so the card never jumps when lyrics arrive / a line changes length.
 */
final class Nv149DiPure {
    private Nv149DiPure() {}

    // the same 8 animations as Nv122LvR / Nv147LyPure (Pudar, Ketik, Pop, Geser, Karaoke, Besar, 3 baris, Kotak)
    static final int A_FADE = 0, A_TYPE = 1, A_POP = 2, A_SLIDE = 3, A_KARAOKE = 4, A_BIG = 5, A_SCROLL = 6, A_BOX = 7, N_ANIM = 8;

    /** Lyric font sizes (sp) tried from big to small. */
    static final float LY_BASE_SP = 13.5f, LY_MIN_SP = 10.5f, LY_STEP_SP = 0.5f;
    /** Title font sizes (sp). */
    static final float TI_BASE_SP = 16f, TI_MIN_SP = 13f, TI_STEP_SP = 0.5f;
    static final int MAX_LINES = 2;
    /** "Besar" draws capitals a bit larger (editor uses 1.3x; the card has less room). */
    static final float BIG_SCALE = 1.12f;
    /** StaticLayout spacing multiplier used for the card's lyric (same as the editor's renderer). */
    static final float SPACING = 1.08f;

    static int normAnim(int a) { return a >= 0 && a < N_ANIM ? a : A_FADE; }

    /** Does `text` fit (<= 2 lines and, for the lyric, inside the slot height) at size sp and width px? */
    interface Fits { boolean ok(String text, float sp, int widthPx); }

    /** Largest size in [min, base] (step) at which text fits; min if nothing fits (caller then cuts the text). */
    static float fit(Fits m, String text, int widthPx, float base, float min, float step) {
        if (text == null || text.length() == 0 || widthPx <= 0) return base;
        for (float s = base; s >= min - 0.001f; s -= step) {
            if (m.ok(text, s, widthPx)) return s;
        }
        return min;
    }

    /** Height (px) of the fixed lyric slot: a 2-line layout at the base size plus top/bottom room. */
    static int slotPx(float twoLineLayoutHeightPx, float padPx) {
        return (int) Math.ceil(twoLineLayoutHeightPx + 2 * padPx);
    }

    /** Instrumental / empty markers ("♪", "…", "-", blank) are shown as an empty spot. */
    static boolean blank(String s) {
        if (s == null) return true;
        String a = s.replaceAll("\\s+", " ").trim();
        return a.length() == 0 || a.matches("^[\\u266A\\u266B\\u266C\\u2669\\s.\\u2026-]+$");
    }

    /** Should the smooth clock jump to the player's reported position? (seek, pause/play, drift > tolerance) */
    static boolean resync(long predicted, long reported, boolean playChanged, boolean idChanged) {
        return playChanged || idChanged || Math.abs(predicted - reported) > 220;
    }

    /** Song position now from the last reported position (base) and the uptime it was reported at. */
    static long posAt(long base, long baseAt, long now, boolean playing, long dur) {
        long p = playing ? base + Math.max(0, now - baseAt) : base;
        if (dur > 0 && p > dur) p = dur;
        return Math.max(0, p);
    }

    /** Next redraw delay (ms): ~30 fps while a line is on screen / about to start, slower otherwise, none when paused. */
    static long frameDelay(boolean playing, boolean lineVisible, long msToNextLine) {
        if (!playing) return -1;
        if (lineVisible) return 33;
        if (msToNextLine >= 0 && msToNextLine < 400) return 33;
        return 200;
    }

    /** Cut position for an over-long line: keep `end` chars, back off to the last space if it is not too far back. */
    static int cutAt(String text, int end) {
        if (text == null) return 0;
        end = Math.max(0, Math.min(text.length(), end));
        int sp = text.lastIndexOf(' ', Math.max(0, end - 1));
        if (sp > end * 0.6f) return sp;
        return end;
    }

    /** Clamps word char ranges to a cut text length (karaoke / Ketik / Besar timing on a cut copy of the line). */
    static int[] clampIdx(int[] a, int n) {
        if (a == null) return null;
        int[] r = new int[a.length];
        for (int i = 0; i < a.length; i++) r[i] = Math.max(0, Math.min(n, a[i]));
        return r;
    }
}
