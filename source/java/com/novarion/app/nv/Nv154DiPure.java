package com.novarion.app.nv;

/**
 * NovarioN 1.23 r3 item 2 (worker di): "Menempel di atas" panel height = wrap its content.
 *
 * Root cause (r2): the top panel background view (Nv137DiView.TopBg, a plain View) had height MATCH_PARENT inside the
 * island root FrameLayout, which lives in a WRAP_CONTENT overlay window. The window measures the root with
 * AT_MOST(screen height); FrameLayout measures a MATCH_PARENT child with AT_MOST(screen height) and View.getDefaultSize
 * returns the full spec size for AT_MOST -> the background measured the whole screen height -> the root / window became
 * as tall as the screen, and TopBg.onDraw grew the expanded panel to getHeight() ("hE = max(hC, full)") -> black panel down
 * to the navigation bar (Nova's r2 photo). The collapsed panel was drawn short (min(full, hC)) but its window was still
 * screen-tall and transparent, so it swallowed touches under it.
 *
 * Fix: TopBg is WRAP_CONTENT and measures exactly the panel body (+ shadow pad) computed here; the expanded body height is
 * contentT + measured card height + 6 dp (same formula as Nv153DiPure.expandedH). Pure, no android.*.
 */
final class Nv154DiPure {
    private Nv154DiPure() {}

    /** Panel body height (without the shadow pad): collapsed hC; expanded = content top + card height + 6 dp, never below hC. */
    static int bodyH(int hC, int contentT, int cardH, boolean cardShown, float d) {
        if (!cardShown || cardH <= 0) return hC;
        return Math.max(hC, contentT + cardH + Math.round(6 * d));
    }

    /** Drawn panel height for the grow animation f (0 collapsed .. 1 expanded). */
    static float drawnH(int hC, int hE, float f, boolean growing) {
        if (!growing || f <= 0f) return hC;
        if (f > 1f) f = 1f;
        return hC + (Math.max(hC, hE) - hC) * f;
    }

    // ---------------------------------------------------------------- model of the Android measure pass (for tests)
    static final int EXACTLY = 1, AT_MOST = 2, UNSPECIFIED = 0;
    static final int MATCH = -1, WRAP = -2;

    /** ViewGroup.getChildMeasureSpec (mode, size) for one child dimension. */
    static int[] childSpec(int mode, int size, int lp) {
        if (lp >= 0) return new int[]{EXACTLY, lp};
        if (mode == EXACTLY) return lp == MATCH ? new int[]{EXACTLY, size} : new int[]{AT_MOST, size};
        if (mode == AT_MOST) return new int[]{AT_MOST, size};
        return new int[]{UNSPECIFIED, 0};
    }

    /** View.getDefaultSize: plain View (r2 TopBg) -> AT_MOST returns the WHOLE spec size. */
    static int defaultSize(int min, int mode, int size) {
        return mode == UNSPECIFIED ? min : size;
    }

    /** View.resolveSize(want, spec) (r3 TopBg.onMeasure). */
    static int resolve(int want, int mode, int size) {
        if (mode == EXACTLY) return size;
        if (mode == AT_MOST) return Math.min(want, size);
        return want;
    }

    /**
     * Height of the island root (FrameLayout) in a WRAP_CONTENT window (AT_MOST screenH), top mode.
     * r2 = TopBg MATCH_PARENT + getDefaultSize; r3 = TopBg WRAP_CONTENT + resolve(body + pad).
     * otherH = tallest other child incl. margins (card + its margins, or the dif panel + topMargin), minH = setMinimumHeight.
     */
    static int rootH(boolean r3, int screenH, int body, int pad, int otherH, int minH) {
        int[] s = childSpec(AT_MOST, screenH, r3 ? WRAP : MATCH);
        int bg = r3 ? resolve(body + pad, s[0], s[1]) : defaultSize(0, s[0], s[1]);
        int h = Math.max(Math.max(bg, otherH), minH);
        return Math.min(h, screenH);
    }
}
