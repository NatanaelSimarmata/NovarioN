package com.novarion.app.nv;

/**
 * 311: pure logic for the Recap location stage (drag look-around parallax) and the
 * "Jaringan Musikmu" page (real mutual-friend count). No android.*, unit-tested on
 * the VM (qa311). Public: patched smali may call into the nv package, so new entry
 * points stay public.
 */
public final class Nv311RcPure {
    private Nv311RcPure() {}

    // ------------------------------------------------------------------ look-around
    /** Viewpoint offset, -1 (looking fully left) .. +1 (looking fully right). */
    public static float clampLook(float look) {
        if (Float.isNaN(look)) return 0f;
        return Math.max(-1f, Math.min(1f, look));
    }

    /**
     * Motion levels follow Nv302RcPure.motionLevel: 0 Penuh, 1 Dikurangi, 2 Mati/Efisien.
     * Parallax amplitude: full, reduced, or none. At Mati the scene is a still frame and
     * a horizontal drag on it keeps the old swipe behaviour instead of looking around.
     */
    public static float lookAmplitude(int motion) {
        if (motion >= 2) return 0f;
        return motion == 1 ? 0.35f : 1f;
    }

    public static boolean lookDragEnabled(int motion) { return lookAmplitude(motion) > 0f; }

    /**
     * A drag becomes look-around only once it is clearly horizontal, so taps, holds
     * (pause) and vertical drags on the scene keep their existing meaning.
     */
    public static boolean isLookDrag(float dx, float dy, float slop) {
        float s = Math.max(1f, slop);
        return Math.abs(dx) > s && Math.abs(dx) >= Math.abs(dy);
    }

    /**
     * Dragging left looks right (and vice versa), like pulling a panorama:
     * half a screen-width of drag sweeps the whole viewpoint range.
     */
    public static float lookFromDrag(float startLook, float dxPx, float widthPx) {
        if (widthPx <= 0) return clampLook(startLook);
        return clampLook(startLook - dxPx / (widthPx * 0.5f));
    }

    /**
     * Horizontal shift of one parallax layer. {@code depth} 0 = far background
     * (barely moves), 1 = nearest foreground (moves most). Looking right moves
     * the scene left, near layers more than far ones — that difference is the 3D.
     */
    public static float parallaxShift(float look, float depth, float maxShiftPx, int motion) {
        float d = Math.max(0f, Math.min(1f, depth));
        return -clampLook(look) * d * Math.max(0f, maxShiftPx) * lookAmplitude(motion);
    }

    // ------------------------------------------------------------------ jaringan musik
    /** Friend-count state: -1 unknown (not loaded / load failed, never shown as 0), 0 none, 1 connected. */
    public static int netKind(int friends) {
        if (friends < 0) return -1;
        return friends == 0 ? 0 : 1;
    }

    /** Friend nodes drawn around the centre of the network visual (real count, capped for legibility). */
    public static int netNodes(int friends) {
        if (friends <= 0) return 0;
        return Math.min(friends, 24);
    }
}
