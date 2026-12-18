package com.novarion.app.nv;

/**
 * NovarioN 1.23 r22 worker A (tasks 1-5) — pure rules for the Dynamic Island landscape/fullscreen +
 * "Menyatu di tepi" (merged/flush) position. No Android classes (unit-tested in qa175).
 *  1  DI stays alive in landscape and in ALL fullscreen apps (Nova B): never hidden for those reasons.
 *  2  4th position POS_MERGED (Nv148DiGeo): slim black pill fused flush to the top-centre screen edge,
 *     red dot, karaoke highlight (refs di-landscape-ref.jpg / di-merged-ref.mp4).
 *  3  Merged content: lyrics only / translation only / both; both auto-widens (and grows a second line).
 *  4  Merged is draggable in portrait (snap back flush to the top edge / centre when close, remembered
 *     as screen fractions); in landscape it follows the orientation (top-centre of the long edge).
 *  5  "Ikuti lanskap" setting: off = in landscape the island stays in portrait orientation at the
 *     portrait camera-area position (fused to the short edge where the camera now is, rotated).
 * All sizes in px unless the name says dp. Public: cross-package safety rule for new nv classes.
 */
public final class Nv175DiPure {
    private Nv175DiPure() {}

    // ================================================================== task 1: alive everywhere
    /** r22 Nova B: fullscreen (status bar hidden) and landscape NEVER hide the island any more. */
    public static boolean hidden(boolean statusBarHidden, boolean landscape, boolean demo) { return false; }

    // ================================================================== task 2/3: merged content
    public static final int C_LYR = 0, C_TR = 1, C_BOTH = 2, N_CONTENT = 3;
    public static int normContent(int v) { return v >= 0 && v < N_CONTENT ? v : C_LYR; }
    public static boolean needsTranslation(int content) { return normContent(content) != C_LYR; }
    public static boolean both(int content) { return normContent(content) == C_BOTH; }

    /**
     * {main, sub} lines to draw for one lyric line. Translation-only falls back to the original while the
     * translation is missing (never an empty pill); both = original on top, translation below (sub may be
     * null while loading). Blank original (instrumental) -> both null.
     */
    public static String[] linesFor(int content, String orig, String tr) {
        String o = orig == null ? null : orig.trim();
        if (o == null || o.length() == 0) return new String[]{null, null};
        String t = tr == null ? null : tr.trim();
        if (t != null && t.length() == 0) t = null;
        switch (normContent(content)) {
            case C_TR: return new String[]{t != null ? t : o, null};
            case C_BOTH: return new String[]{o, t};
            default: return new String[]{o, null};
        }
    }

    // ================================================================== task 2/3: merged geometry
    /** Slim single-line pill (ref: ~30 dp); both = two stacked lines. */
    public static int mergedH(float d, int content) { return Math.round((both(content) ? 42f : Nv185Pure.mergedHdp()) * d); }   // r29: slim like the reference

    /**
     * Pill width px: grows with the longest drawn line (textPx = measured text width, 0 = unknown),
     * clamped to the screen. Both auto-widens: wider minimum and wider cap than a single line, so the
     * original + translation pair is never squeezed into the single-line width.
     */
    public static int mergedW(int screenW, float d, int content, int textPx) {
        boolean b = both(content);
        int min = Math.round((b ? 300f : 210f) * d);
        // r23 task 3: portrait size even in landscape, never full width
        int cap = Math.min(Math.round(screenW * (b ? 0.96f : 0.92f)), Math.round((b ? 340f : 320f) * d));
        int chrome = Math.round(46f * d);          // r29: no red dot; gaps + equalizer + side pads
        int want = Math.max(min, textPx > 0 ? textPx + chrome : min);
        if (b) want = Math.max(want, Math.round(min * 1.0f));
        return Math.max(Math.min(min, cap), Math.min(cap, want));
    }

    /** Bottom corner radius of the fused pill (top corners are square: fused to the screen edge). */
    public static float mergedRadius(float d, int content) { return mergedH(d, content) / 2f; }

    // ================================================================== karaoke + lyric animation
    /** Index of the word being sung at pos (word starts wt, ends we may be null), -1 before the first. */
    public static int wordAt(long[] wt, long[] we, long pos) {
        if (wt == null || wt.length == 0) return -1;
        int idx = -1;
        for (int i = 0; i < wt.length; i++) if (pos >= wt[i]) idx = i; else break;
        if (idx >= 0 && we != null && idx < we.length && we[idx] > 0 && pos > we[idx] + 400) return idx; // hold last word briefly
        return idx;
    }

    /** 0..1 progress through the current line (for the karaoke sweep when no word timing exists). */
    public static float lineFrac(long start, long end, long pos) {
        if (end <= start) return pos >= start ? 1f : 0f;
        float f = (pos - start) / (float) (end - start);
        return f < 0f ? 0f : f > 1f ? 1f : f;
    }

    /** Characters highlighted by the karaoke sweep for a plain (untimed-word) line. */
    public static int karaokeChars(String text, float frac) {
        if (text == null) return 0;
        int n = Math.round(text.length() * Math.max(0f, Math.min(1f, frac)));
        return Math.max(0, Math.min(text.length(), n));
    }

    /**
     * Lyric-animation transform for the merged pill, same 8 animations as the card (Nv149DiPure
     * A_FADE..A_BOX). t01 = 0..1 through the line's entrance (first ~350 ms) / line progress for
     * typewriter+karaoke. Returns {alpha 0..1, dyPx, scale, charsShown (-1 = all)}.
     */
    public static float[] animFx(int anim, float t01, float d, int textLen) {
        float t = Math.max(0f, Math.min(1f, t01));
        float ease = 1f - (1f - t) * (1f - t);
        switch (Nv149DiPure.normAnim(anim)) {
            case Nv149DiPure.A_TYPE:  // Ketik: characters appear over the first 60% of the line
                return new float[]{1f, 0f, 1f, textLen <= 0 ? -1 : Math.max(1, Math.round(textLen * Math.min(1f, t / 0.6f)))};
            case Nv149DiPure.A_POP:   // Pop
                return new float[]{ease, 0f, 0.82f + 0.18f * ease, -1};
            case Nv149DiPure.A_SLIDE: // Geser: rises into place
                return new float[]{ease, (1f - ease) * 10f * d, 1f, -1};
            case Nv149DiPure.A_BIG:   // Besar
                return new float[]{ease, 0f, 1f + 0.10f * ease, -1};
            case Nv149DiPure.A_SCROLL: // 3 baris: gentle settle from below
                return new float[]{ease, (1f - ease) * 6f * d, 1f, -1};
            case Nv149DiPure.A_BOX:   // Kotak: quick fade, no move (the box is drawn by the view)
                return new float[]{Math.min(1f, t * 2f), 0f, 1f, -1};
            case Nv149DiPure.A_KARAOKE: // Karaoke: steady, highlight does the work
                return new float[]{1f, 0f, 1f, -1};
            default:                  // Pudar
                return new float[]{ease, 0f, 1f, -1};
        }
    }

    // ================================================================== task 4: merged drag (portrait)
    public static final String K_MFX = "di175_mfx", K_MFY = "di175_mfy";   // centre x / top y fractions; <0 = fused home
    public static boolean mergedDragged(float fx, float fy) {
        return fx >= 0f && fy >= 0f && !Float.isNaN(fx) && !Float.isNaN(fy);
    }
    public static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(Math.max(lo, hi), v)); }

    /** Centre x while dragging: follows the finger, pill stays on screen. */
    public static int dragCx(int startCx, float dx, int screenW, int pillW) {
        return clamp(Math.round(startCx + dx), pillW / 2, screenW - pillW / 2);
    }
    /** Top y while dragging: from fused to the top edge (0) down to above the bottom bound. */
    public static int dragY(int startY, float dy, int pillH, int bottomMax) {
        return clamp(Math.round(startY + dy), 0, bottomMax - pillH);
    }
    /** Release: snap centre to the screen centre when close (fused home), else keep (clamped). */
    public static int snapCx(int cx, int screenW, int pillW, int snap) {
        cx = clamp(cx, pillW / 2, screenW - pillW / 2);
        if (Math.abs(cx - screenW / 2) <= snap) return screenW / 2;
        return cx;
    }
    /** Release: snap top back flush to the top edge when close (fused), else keep (clamped). */
    public static int snapY(int y, int snap, int bottomMax, int pillH) {
        y = clamp(y, 0, bottomMax - pillH);
        return y <= snap ? 0 : y;
    }
    /** True when the released position is the fused home (centre + flush top): forget the drag. */
    public static boolean isHome(int cx, int y, int screenW) { return y == 0 && cx == screenW / 2; }
    public static float frac(int v, int size) { return size <= 0 ? -1f : Math.max(0f, Math.min(1f, v / (float) size)); }

    // ================================================================== task 5: follow landscape
    public static final String K_FOLLOW = "di175_follow";   // default true
    /** Portrait-locked only in landscape with the setting off. */
    public static boolean portraitLocked(boolean landscape, boolean follow) { return landscape && !follow; }

    /**
     * Portrait-locked placement in landscape: the island stays in portrait orientation at the portrait
     * camera-area position. rotation = Surface rotation (1 = ROTATION_90, device turned counter-clockwise,
     * portrait top/camera edge is now the LEFT short edge; 3 = ROTATION_270, camera edge is RIGHT).
     * Returns {side (0 left, 1 right), windowW, windowH, viewRotationDeg} for a pill of pillW x pillH:
     * the window is the swapped rect fused to the camera edge, vertically centred by the caller.
     */
    public static int[] portraitLock(int rotation, int pillW, int pillH) {
        boolean right = rotation == 3;
        return new int[]{right ? 1 : 0, pillH, pillW, right ? 90 : -90};
    }

    /** Window y (top) centring a portrait-locked pill (height = pillW) on the landscape screen. */
    public static int portraitLockY(int screenH, int pillW) { return clamp((screenH - pillW) / 2, 0, Math.max(0, screenH - pillW)); }
    /** r23 task 3: expanded card width cap (dp) — smaller in landscape, never covers the screen. */
    public static int cardCapDp(boolean landscape) { return landscape ? 300 : 372; }   // r25 task 2: portrait-proportioned
    /** r23 task 2: follow-landscape applies to every position (0 float,1 side,2 top,3 merged). */
    public static boolean followApplies(int pos) { return pos >= 0 && pos <= 3; }
}
