package com.novarion.app.nv;

/** NovarioN 1.11 vc48 task 6 (Nova 12:50) — pure rules for the island size / position / collapse settings (no Android types).
 *  1.23 vc23 (worker di): C20 defaults Lebar 225 dp / Tinggi 45 dp (were "natural width" / camera height);
 *  C19 position 2 = "Menempel di samping" (Tempel samping, card docked to the left / right edge) REPLACES
 *  "Menempel di bawah" — the stored value 2 is reused, so old bottom users land on the side card automatically. */
final class Nv148DiGeo {
    private Nv148DiGeo() {}

    static final String K_W = "di148_w", K_H = "di148_h", K_POS = "di148_pos", K_COL = "di148_col";
    static final int W_MIN = 151, W_MAX = 300, H_MIN = 40, H_MAX = 70;
    static final int W_DEF = 225, H_DEF = 45;          // 1.23 C20 (Nova 23:46)
    static final int POS_FLOAT = 0, POS_TOP = 1, POS_SIDE = 2, POS_MERGED = 3;   // 1.23 C19: 2 was POS_BOTTOM; r22: 3 = Menyatu di tepi
    static final int COL_AUTO5 = 0, COL_TAP = 1;     // Nova 12:52 option A: "5 detik" (DEFAULT) / "Ketuk 1×" (task 4 behaviour)
    static final long AUTO_MS = 5000;

    static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
    /** Stored width (dp); <= 0 = not set -> the 1.23 default 225 dp. */
    static int width(int stored) { return stored <= 0 ? W_DEF : clamp(stored, W_MIN, W_MAX); }
    /** Stored height (dp); not set -> the 1.23 default 45 dp (autoDp kept for API compatibility, no longer used). */
    static int height(int stored, int autoDp) { return stored <= 0 ? H_DEF : clamp(stored, H_MIN, H_MAX); }
    /** Value the width slider shows. */
    static int sliderW(int stored, int naturalDp) { return width(stored); }
    static int pos(int v) { return v == POS_TOP || v == POS_SIDE || v == POS_MERGED ? v : POS_FLOAT; }
    static int col(int v) { return v == COL_TAP ? COL_TAP : COL_AUTO5; }
    /** Free positioning (Vertikal / Horizontal sliders) only while floating; top = centred; side = dragged along the edge. */
    static boolean freeMove(int pos) { return pos(pos) == POS_FLOAT; }
    static boolean side(int pos) { return pos(pos) == POS_SIDE; }
    static boolean merged(int pos) { return pos(pos) == POS_MERGED; }

    /** Window offsets {x, y} in px and the anchor (0 = top centre, 2 = side: the caller places it with Nv152DiPure). */
    static int[] anchor(int pos, int floatX, int floatY, int statusBar, int navBar, int margin) {
        switch (pos(pos)) {
            case POS_TOP: return new int[]{0, statusBar + margin, 0};
            case POS_SIDE: return new int[]{0, 0, 2};
            case POS_MERGED: return new int[]{0, 0, 3};   // r22: fused top-centre (dragged fractions in Nv137Di.place)
            default: return new int[]{floatX, floatY, 0};
        }
    }

    /** "5 detik": collapse when 5 s passed since the last touch (buttons, seek drag, lyrics / ✦; the timer is paused while
     *  a panel hides the island and restarts when the card comes back). "Ketuk 1×": never by itself. */
    static boolean autoCollapse(int col, boolean expanded, long now, long collapseAt) {
        return col(col) == COL_AUTO5 && expanded && collapseAt > 0 && now > collapseAt;
    }
}
