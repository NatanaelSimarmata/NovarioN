package com.novarion.app.nv;


public final class Nv257DiMenuPure {
    private Nv257DiMenuPure() {}


    public static int panelTop(int cardBottom, float cardScale, boolean topMode, int gapPx) {
        int bottom = topMode ? cardBottom : Math.round(cardBottom * Math.max(0.1f, cardScale));
        return Math.max(0, bottom) + Math.max(0, gapPx);
    }


    public static int panelWidth(int cardW, float cardScale, boolean topMode, int screenW, int dpPx) {
        int want = topMode ? cardW : Math.round(cardW * Math.max(0.1f, cardScale));


        want = Math.max(want, Math.min(320 * Math.max(1, dpPx), want + 24 * Math.max(1, dpPx)));
        int max = Math.max(1, screenW - 16 * Math.max(1, dpPx));
        return Math.max(1, Math.min(want, max));
    }


    public static int[] fit(int panelTop, int wantH, float rootScale, int winY,
                            int screenH, int padPx, int minH) {
        float sc = Math.max(0.1f, rootScale);
        int top = Math.max(0, panelTop);
        int h = Math.max(1, wantH);
        int avail = screenH - Math.max(0, padPx);
        int y = Math.max(0, winY);
        int total = Math.round((top + h) * sc);
        if (y + total > avail) y = Math.max(0, avail - total);
        if (y + total > avail) {
            h = (int) Math.floor((avail - y) / sc) - top;
            total = Math.round((top + h) * sc);
        }
        if (h < Math.max(1, minH)) return new int[]{-1, winY, 0};
        return new int[]{h, y, Math.max(1, total)};
    }
}
