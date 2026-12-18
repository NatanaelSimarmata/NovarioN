package com.novarion.app.nv;

/**
 * NovarioN 1.23 r29 pure logic (qa185). No Android classes. Public: cross-package rule.
 *  2 chat video seek: exact target from bar fraction (tap/drag to middle = middle)
 *  3 Import animated progress: stage ranges + creeping percent (never backwards,
 *    never past the stage cap until the stage really finishes)
 *  4 DI expanded card normal size + merged pill slim/lyrics-only geometry
 */
public final class Nv185Pure {
    private Nv185Pure() {}

    // ============================================================ 2: seek target
    /** Tap/drag position on the seek track (x px within trackW) -> 0..1000 progress. */
    public static int seekProgressFromX(float x, int trackW) {
        if (trackW <= 0 || Float.isNaN(x)) return 0;
        float f = x / (float) trackW;
        if (f < 0f) f = 0f; if (f > 1f) f = 1f;
        return Math.round(f * 1000f);
    }
    /** Exact seek target ms for a bar progress; never 0 unless the bar is at 0. */
    public static int seekTargetMs(int progress, int durationMs) {
        if (durationMs <= 0) return 0;
        int p = Math.max(0, Math.min(1000, progress));
        int ms = (int) Math.round(durationMs * (p / 1000.0));
        if (p > 0 && ms <= 0) ms = 1;
        return Math.min(durationMs, ms);
    }
    /** Live-scrub throttle: seek at most every 150 ms while dragging. */
    public static boolean scrubSeekDue(long lastMs, long nowMs) {
        return lastMs <= 0 || nowMs - lastMs >= 150;
    }

    // ============================================================ 3: import progress
    public static final int ST_DL = 0, ST_ANALYSE = 1, ST_GEMINI = 2, ST_PROJECT = 3, ST_DONE = 4;
    /** {start, cap} percent range per stage; the bar creeps toward cap, stage end jumps to next start. */
    public static int[] stageRange(int stage) {
        switch (stage) {
            case ST_DL: return new int[]{0, 40};
            case ST_ANALYSE: return new int[]{40, 65};
            case ST_GEMINI: return new int[]{65, 90};
            case ST_PROJECT: return new int[]{90, 99};
            default: return new int[]{100, 100};
        }
    }
    /** Overall percent for a stage with a known sub-percent (download bytes), -1 = unknown. */
    public static int overallPct(int stage, int subPct) {
        int[] r = stageRange(stage);
        if (subPct < 0) return r[0];
        int s = Math.max(0, Math.min(100, subPct));
        return r[0] + Math.round((r[1] - r[0]) * s / 100f);
    }
    /**
     * One animation tick (~120 ms): move shown toward target, fast when far, slow
     * creep near the cap so it always looks alive but never claims a stage is done.
     * Never backwards. target is clamped to the stage cap by the caller.
     */
    public static float creep(float shown, float target) {
        if (shown >= target) return shown;
        float gap = target - shown;
        float step = Math.max(0.35f, gap * 0.08f);
        return Math.min(target, shown + step);
    }
    /** Creep target while a stage runs with unknown sub-progress: cap minus a margin. */
    public static int creepTarget(int stage) {
        int[] r = stageRange(stage);
        return Math.max(r[0], r[1] - 3);
    }

    // ============================================================ 4: DI sizes
    /**
     * Expanded card scale: "Ukuran pulau" still sizes it, but gently around the
     * normal card (0.92..1.12) so it is never tiny (r28) nor huge; the landscape
     * shrink factor (<=1) still caps it. landFactor <= 0 or > 1 = no shrink.
     */
    public static float cardScale(float userScale, float landFactor) {
        float u = userScale <= 0f || Float.isNaN(userScale) ? 1f
                : Math.max(0.92f, Math.min(1.12f, userScale));
        float l = landFactor <= 0f || landFactor > 1f || Float.isNaN(landFactor) ? 1f : landFactor;
        return u * l;
    }
    /** Merged pill height dp: slim single lyric line like the reference (was 46 with translation). */
    public static int mergedHdp() { return 27; }
    /** Window height for the expanded card: scaled card + small safety so buttons never clip. */
    public static int expandedWinH(int cardH, float scale, int safetyPx) {
        if (cardH <= 0) return Math.max(1, safetyPx);
        float sc = scale <= 0f || Float.isNaN(scale) ? 1f : scale;
        return Math.round(cardH * sc) + Math.max(0, safetyPx);
    }
}
