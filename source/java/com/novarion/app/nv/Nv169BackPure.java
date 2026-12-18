package com.novarion.app.nv;

/**
 * NovarioN 1.23 r18 worker A: Back-shrink + Vinyl swipe at every Ukuran tampilan
 * (NOTES-169-back.md). Pure, no android.*, no strings, so qa169 can simulate every
 * display size. The armed gate itself lives in Nv166BackPure (r18: no upper cap —
 * bounds shrink when the density factor grows, leaving value > upper+2dp and
 * progress > 1 at a visibly full player, which used to disarm every Back layer).
 */
public final class Nv169BackPure {
    private Nv169BackPure() {}

    /**
     * Queue sheet counts as open (player Back yields to it, its own callback enabled)
     * only while visibly open. After a display-size increase the closed queue's value
     * sits a few dp above its new collapsed bound (inset dp shrank), progress small
     * but > 0.001: armed by the old gate, it ate Back invisibly. 0.02 is the same
     * "queue opening" threshold Nv145PlPure.overlayAlpha already uses.
     */
    public static boolean queueOpen(float progress) {
        return progress > 0.02f;
    }

    // ------------------------------------------------------------ verified collapse
    /**
     * Re-issue collapseSoft only when the sheet never moved: progress still > 0.9 and
     * never dropped below 0.5 since the request (first collapse cancelled/eaten by a
     * bounds-recreate animateTo, or issued while the gate was disarmed). If progress
     * dropped, the collapse is moving or the user intentionally re-expanded — never
     * fight either. At most 2 retries.
     */
    public static boolean shouldRetry(float progress, float minProgress, int retriesUsed) {
        return retriesUsed < 2 && progress > 0.9f && minProgress > 0.5f;
    }

    /** Verification ends at mini, or once the sheet demonstrably moved (see above). */
    public static boolean verifyDone(float progress, float minProgress) {
        if (Float.isNaN(progress)) return true;
        return progress <= 0.02f || minProgress < 0.5f;
    }
}
