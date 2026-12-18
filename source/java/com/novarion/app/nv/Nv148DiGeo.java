package com.novarion.app.nv;


final class Nv148DiGeo {
    private Nv148DiGeo() {}

    static final String K_W = "di148_w", K_H = "di148_h", K_POS = "di148_pos", K_COL = "di148_col";
    static final int W_MIN = 151, W_MAX = 300, H_MIN = 40, H_MAX = 70;
    static final int W_DEF = 225, H_DEF = 45;
    static final int POS_FLOAT = 0, POS_TOP = 1, POS_SIDE = 2, POS_MERGED = 3;
    static final int COL_AUTO5 = 0, COL_TAP = 1;
    static final long AUTO_MS = 5000;

    static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    static int width(int stored) { return stored <= 0 ? W_DEF : clamp(stored, W_MIN, W_MAX); }

    static int height(int stored, int autoDp) { return stored <= 0 ? H_DEF : clamp(stored, H_MIN, H_MAX); }

    static int sliderW(int stored, int naturalDp) { return width(stored); }
    static int pos(int v) { return v == POS_TOP || v == POS_SIDE || v == POS_MERGED ? v : POS_FLOAT; }
    static int col(int v) { return v == COL_TAP ? COL_TAP : COL_AUTO5; }

    static boolean freeMove(int pos) { return pos(pos) == POS_FLOAT; }
    static boolean side(int pos) { return pos(pos) == POS_SIDE; }
    static boolean merged(int pos) { return pos(pos) == POS_MERGED; }


    static int[] anchor(int pos, int floatX, int floatY, int statusBar, int navBar, int margin) {
        switch (pos(pos)) {
            case POS_TOP: return new int[]{0, statusBar + margin, 0};
            case POS_SIDE: return new int[]{0, 0, 2};
            case POS_MERGED: return new int[]{0, 0, 3};
            default: return new int[]{floatX, floatY, 0};
        }
    }


    static boolean autoCollapse(int col, boolean expanded, long now, long collapseAt) {
        return col(col) == COL_AUTO5 && expanded && collapseAt > 0 && now > collapseAt;
    }
}
