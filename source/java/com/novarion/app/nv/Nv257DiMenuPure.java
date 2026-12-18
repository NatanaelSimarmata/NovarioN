package com.novarion.app.nv;

/**
 * 257: geometry for the Dynamic Island waveform menu panel (Nv153DiFx) inside
 * the island overlay window. Pure logic, no Android classes.
 *
 * Regression this fixes: the panel was designed (r2/r3) for a WRAP_CONTENT
 * overlay window that grew to include the panel under the expanded card.
 * r28 task 4 made the expanded window EXPLICITLY card-sized
 * (Nv137Di.sizeExpandedWindow / top-mode bodyH), so the panel added below
 * the card fell outside the window surface: tapping the waveform opened an
 * invisible, untouchable panel (second tap closed it again).
 *
 * Scales: non-top modes scale the CARD view (root unscaled, card pivot
 * top-centre), top mode scales the ROOT view (window at natural size).
 * Panel layout coordinates are root coordinates in both cases.
 */
public final class Nv257DiMenuPure {
    private Nv257DiMenuPure() {}

    /** Panel top margin (root coords): just under the VISUAL card bottom. */
    public static int panelTop(int cardBottom, float cardScale, boolean topMode, int gapPx) {
        int bottom = topMode ? cardBottom : Math.round(cardBottom * Math.max(0.1f, cardScale));
        return Math.max(0, bottom) + Math.max(0, gapPx);
    }

    /** Panel width (root coords): the visual card width, clamped to the screen. */
    public static int panelWidth(int cardW, float cardScale, boolean topMode, int screenW, int dpPx) {
        int want = topMode ? cardW : Math.round(cardW * Math.max(0.1f, cardScale));
        // keep the old 320dp minimum only when it does not exceed the card's
        // own visual width by much (landscape shrink: match the card)
        want = Math.max(want, Math.min(320 * Math.max(1, dpPx), want + 24 * Math.max(1, dpPx)));
        int max = Math.max(1, screenW - 16 * Math.max(1, dpPx));
        return Math.max(1, Math.min(want, max));
    }

    /**
     * Fit the panel into the screen by growing the overlay window.
     * Returns {panelH to lay out (root coords), new window y, window height
     * (visual px)} or {-1, winY, 0} when not even minH fits.
     * The window is first shifted up (never above 0), then the panel height
     * is clamped; the panel body scrolls, so a clamped height stays usable.
     */
    public static int[] fit(int panelTop, int wantH, float rootScale, int winY,
                            int screenH, int padPx, int minH) {
        float sc = Math.max(0.1f, rootScale);
        int top = Math.max(0, panelTop);
        int h = Math.max(1, wantH);
        int avail = screenH - Math.max(0, padPx);          // visual px below y=0
        int y = Math.max(0, winY);
        int total = Math.round((top + h) * sc);
        if (y + total > avail) y = Math.max(0, avail - total);   // shift window up first
        if (y + total > avail) {                                  // still too tall: clamp panel
            h = (int) Math.floor((avail - y) / sc) - top;
            total = Math.round((top + h) * sc);
        }
        if (h < Math.max(1, minH)) return new int[]{-1, winY, 0};
        return new int[]{h, y, Math.max(1, total)};
    }
}
