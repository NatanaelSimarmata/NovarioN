package com.novarion.app.nv;


final class Nv154DiPure {
    private Nv154DiPure() {}


    static int bodyH(int hC, int contentT, int cardH, boolean cardShown, float d) {
        if (!cardShown || cardH <= 0) return hC;
        return Math.max(hC, contentT + cardH + Math.round(6 * d));
    }


    static float drawnH(int hC, int hE, float f, boolean growing) {
        if (!growing || f <= 0f) return hC;
        if (f > 1f) f = 1f;
        return hC + (Math.max(hC, hE) - hC) * f;
    }


    static final int EXACTLY = 1, AT_MOST = 2, UNSPECIFIED = 0;
    static final int MATCH = -1, WRAP = -2;


    static int[] childSpec(int mode, int size, int lp) {
        if (lp >= 0) return new int[]{EXACTLY, lp};
        if (mode == EXACTLY) return lp == MATCH ? new int[]{EXACTLY, size} : new int[]{AT_MOST, size};
        if (mode == AT_MOST) return new int[]{AT_MOST, size};
        return new int[]{UNSPECIFIED, 0};
    }


    static int defaultSize(int min, int mode, int size) {
        return mode == UNSPECIFIED ? min : size;
    }


    static int resolve(int want, int mode, int size) {
        if (mode == EXACTLY) return size;
        if (mode == AT_MOST) return Math.min(want, size);
        return want;
    }


    static int rootH(boolean r3, int screenH, int body, int pad, int otherH, int minH) {
        int[] s = childSpec(AT_MOST, screenH, r3 ? WRAP : MATCH);
        int bg = r3 ? resolve(body + pad, s[0], s[1]) : defaultSize(0, s[0], s[1]);
        int h = Math.max(Math.max(bg, otherH), minH);
        return Math.min(h, screenH);
    }
}
