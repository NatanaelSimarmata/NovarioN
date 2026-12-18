package com.novarion.app.nv;

/**
 * 1.23 r8 #1 (worker pip): pure PiP sizing. No android.* — unit-tested in qa159/pip.
 *
 * Why r7 PiP filled the bottom half of the screen: MainActivity's manifest carried the original
 * {@code <layout android:minWidth="280dip" android:minHeight="320dip" .../>}. Android's PiP size spec
 * (PipBoundsAlgorithm.getMinimalSize -> PipSizeSpecHandler) treats that min size as the activity's
 * preferred PiP size: the DEFAULT PiP size is that rectangle adjusted to the video aspect ratio
 * (adjustOverrideMinSizeToAspectRatio: the dimension that keeps both edges >= the min size is fixed).
 * For a 16:9 video: min aspect 280/320=0.875 < 1.778, so height stays 320dp and width becomes
 * 320*16/9 = 569dp — wider than the phone, so the system clamps it to (almost) the full screen width
 * at 320dp tall. That is exactly Nova's r7 screenshot (window ~96% of screen width, ~320dp tall).
 * Neither the aspect ratio nor the source-rect hint we passed was wrong; the manifest min size was.
 *
 * Fix (patch159_pip.py): minWidth/minHeight become a square {@link #MIN_EDGE_DP}dp. The same AOSP
 * formula then yields a mini-sized window for every aspect: the shorter edge is 108dp, e.g.
 * 16:9 -> 192x108dp (the in-app Back/^ mini is ~50% of screen width, 176-206dp wide x 99-116dp tall
 * on Nova's phones), 9:16 -> 108x192dp, 4:3 -> 144x108dp, 21:9 -> 252x108dp. defaultWidth/Height
 * (420x700dp, freeform launch size) are untouched.
 *
 * Second lever: the source-rect hint. r7 passed the full-width watch player (or the mini card).
 * AOSP only animates from the hint, but some OEM PiP implementations also size/place from it, so the
 * hint is now a mini-sized rectangle (same width formula as Nv140WtMini.attachTo) anchored at the
 * source view's bottom-right corner — entering PiP from the mini keeps the hint on the mini itself.
 */
public final class Nv159PipPure {
    private Nv159PipPure() {}

    /** Manifest <layout> minWidth/minHeight (dp) after patch159_pip.py; square on purpose (see above). */
    public static final int MIN_EDGE_DP = 108;

    /** Old r7 manifest min size (dp), kept only so tests can prove the r7 window size. */
    public static final int OLD_MIN_W_DP = 280;
    public static final int OLD_MIN_H_DP = 320;

    /**
     * Model of AOSP PipSizeSpecHandler.adjustOverrideMinSizeToAspectRatio, which is also the DEFAULT
     * PiP size when an override min size exists: if the min rectangle is wider (in aspect) than the
     * video, width is fixed and height grows; otherwise height is fixed and width grows.
     * Returns {width, height} in the same unit as minW/minH; aspect clamped to Android's PiP limits.
     */
    public static int[] pipSizeFromMin(int minW, int minH, double aspect) {
        if (minW <= 0 || minH <= 0) return null;
        double a = aspect;
        if (!(a > 0)) a = 16.0 / 9.0;
        if (a < Nv158PipPure.MIN_RATIO) a = Nv158PipPure.MIN_RATIO;
        if (a > Nv158PipPure.MAX_RATIO) a = Nv158PipPure.MAX_RATIO;
        double minAspect = minW / (double) minH;
        if (minAspect > a) return new int[]{minW, (int) (minW / a)};
        return new int[]{(int) (minH * a), minH};
    }

    /** Video aspect (w/h) with pixel aspect applied, clamped; bad sizes -> 16:9. */
    public static double aspectOf(int videoW, int videoH, float pixelAspect) {
        double w = videoW, h = videoH;
        if (pixelAspect > 0f && pixelAspect != 1f) w *= pixelAspect;
        if (!(w > 0) || !(h > 0)) return 16.0 / 9.0;
        double a = w / h;
        if (a < Nv158PipPure.MIN_RATIO) a = Nv158PipPure.MIN_RATIO;
        if (a > Nv158PipPure.MAX_RATIO) a = Nv158PipPure.MAX_RATIO;
        return a;
    }

    /**
     * Mini-player width in px for a host/screen width in px: exactly Nv140WtMini.attachTo's formula
     * (50% of host width, clamped to 176-320dp), so the PiP hint matches the Back/^ mini card.
     */
    public static int miniWidthPx(int hostWpx, float density) {
        if (hostWpx <= 0 || !(density > 0f)) return 0;
        int lo = Math.round(176f * density), hi = Math.round(320f * density);
        return Math.max(lo, Math.min(hi, Math.round(hostWpx * 0.5f)));
    }

    /**
     * Target PiP/hint size {w,h} in px: mini width at the video aspect, but never taller than 40% of
     * the screen height (portrait video) and never wider than 92% of the screen width (ultrawide /
     * small screens); the other edge follows the aspect. Null on bad input.
     */
    public static int[] targetSizePx(int screenWpx, int screenHpx, float density, double aspect) {
        if (screenWpx <= 0 || screenHpx <= 0 || !(density > 0f)) return null;
        double a = aspect;
        if (!(a > 0)) a = 16.0 / 9.0;
        if (a < Nv158PipPure.MIN_RATIO) a = Nv158PipPure.MIN_RATIO;
        if (a > Nv158PipPure.MAX_RATIO) a = Nv158PipPure.MAX_RATIO;
        int w = miniWidthPx(screenWpx, density);
        int h = Math.round(w / (float) a);
        int maxH = Math.round(screenHpx * 0.40f);
        if (h > maxH) { h = maxH; w = Math.round(h * (float) a); }
        int maxW = Math.round(screenWpx * 0.92f);
        if (w > maxW) { w = maxW; h = Math.round(w / (float) a); }
        if (w < 1 || h < 1) return null;
        return new int[]{w, h};
    }

    /**
     * Source-rect hint {left, top, right, bottom} in screen px: target size anchored at the source
     * view's bottom-right corner, clamped fully on screen. From the mini card this reproduces (about)
     * the card itself; from the full-width watch player / fullscreen it is a mini-sized rect at the
     * player's bottom-right instead of the whole player. Null on bad input (caller then omits the hint,
     * as r7 did when the source rect was unavailable).
     */
    public static int[] hintRect(int srcL, int srcT, int srcR, int srcB,
                                 int screenWpx, int screenHpx, float density, double aspect) {
        if (srcR <= srcL || srcB <= srcT) return null;
        int[] size = targetSizePx(screenWpx, screenHpx, density, aspect);
        if (size == null) return null;
        int w = size[0], h = size[1];
        int right = Nv158PipPure.clamp(srcR, w, screenWpx);
        int bottom = Nv158PipPure.clamp(srcB, h, screenHpx);
        return new int[]{right - w, bottom - h, right, bottom};
    }
}
