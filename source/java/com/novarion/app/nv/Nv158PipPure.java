package com.novarion.app.nv;

/**
 * Truth Final r7 #2/#3 (worker pip): pure decisions for YouTube video picture-in-picture and for dragging the
 * in-app mini player. No android.* — unit-tested in qa158/pip.
 */
public final class Nv158PipPure {
    private Nv158PipPure() {}

    /** Where the YouTube video currently lives. */
    public static final int SURFACE_NONE = 0;   // no watch page / Shorts / editor / settings hub on top
    public static final int SURFACE_WATCH = 1;  // full watch page (incl. fullscreen)
    public static final int SURFACE_MINI = 2;   // floating mini player (in the mode window or the activity)

    /** Android PiP aspect-ratio limits (PictureInPictureParams throws outside these). */
    public static final double MIN_RATIO = 1.0 / 2.39;
    public static final double MAX_RATIO = 2.39;

    /**
     * Enter PiP only when the user leaves the app with a YouTube (not local-file) video actually playing on the
     * watch page or in the mini player, the toggle is on, and the device/user allows PiP. Music-only playback,
     * paused/ended video, Shorts, editors and the settings hub (surface NONE / suspended) never trigger it.
     */
    public static boolean shouldEnter(boolean toggleOn, int sdk, boolean pipFeature, boolean pipAllowed,
                                      int surface, boolean playing, boolean ended, boolean localFile,
                                      boolean alreadyPip, boolean finishing, boolean settingsSuspended) {
        if (!toggleOn || sdk < 26 || !pipFeature || !pipAllowed) return false;
        if (surface != SURFACE_WATCH && surface != SURFACE_MINI) return false;
        if (!playing || ended || localFile) return false;
        if (alreadyPip || finishing || settingsSuspended) return false;
        return true;
    }

    /** PiP aspect ratio as {numerator, denominator}, clamped to Android's limits; bad sizes -> 16:9. */
    public static int[] aspect(int videoW, int videoH, float pixelAspect) {
        double w = videoW, h = videoH;
        if (pixelAspect > 0f && pixelAspect != 1f) w *= pixelAspect;
        if (!(w > 0) || !(h > 0)) return new int[]{16, 9};
        double r = w / h;
        if (r < MIN_RATIO) r = MIN_RATIO;
        if (r > MAX_RATIO) r = MAX_RATIO;
        int num = (int) Math.round(r * 100.0);
        if (num < 1) num = 1;
        return new int[]{num, 100};
    }

    public static int clamp(int v, int lo, int hi) { return hi < lo ? lo : Math.max(lo, Math.min(hi, v)); }

    /**
     * Allowed translation range {minTx, maxTx, minTy, maxTy} for the mini player, which is laid out
     * BOTTOM|END with the given end/bottom margins inside a host of hostW x hostH. The whole card must stay
     * inside the host with at least pad px to every edge, wherever the user drags it.
     */
    public static int[] miniBounds(int hostW, int hostH, int miniW, int miniH,
                                   int marginEnd, int marginBottom, int pad) {
        if (hostW <= 0 || hostH <= 0 || miniW <= 0 || miniH <= 0) return null;
        int left0 = hostW - marginEnd - miniW;          // laid-out left edge (translation 0)
        int top0 = hostH - marginBottom - miniH;        // laid-out top edge (translation 0)
        int minTx = pad - left0;
        int maxTx = (hostW - pad - miniW) - left0;
        int minTy = pad - top0;
        int maxTy = (hostH - pad - miniH) - top0;
        if (maxTx < minTx) { minTx = maxTx = clamp(0, minTx, maxTx); }
        if (maxTy < minTy) { minTy = maxTy = clamp(0, minTy, maxTy); }
        return new int[]{minTx, maxTx, minTy, maxTy};
    }

    /** Position as a fraction of the allowed range (stored, so rotation / another host keeps it on screen). */
    public static float toFrac(int v, int lo, int hi) {
        if (hi <= lo) return 0f;
        float f = (v - lo) / (float) (hi - lo);
        return f < 0f ? 0f : f > 1f ? 1f : f;
    }

    public static int fromFrac(float f, int lo, int hi) {
        if (hi <= lo) return lo;
        float c = f < 0f ? 0f : f > 1f ? 1f : f;
        return lo + Math.round(c * (hi - lo));
    }

    public static boolean isDrag(float dx, float dy, float slop) { return dx * dx + dy * dy > slop * slop; }
}
