package com.novarion.app.nv;

/**
 * NovarioN 1.23 r2 (worker di) — pure rules for the Dynamic Island fix build (no android.*, VM-tested in qa153/di):
 *  task 4  visibility rules (foreground = a RESUMED NovarioN activity, fullscreen read from a probe window, reasons);
 *  task 5  "Mengambang" drag anywhere: clamp while dragging, magnetic snap on release, stored as screen fractions;
 *  task 6  "Menempel di atas" top panel geometry (panel hanging from the top edge, concave fillets, collapsed / expanded);
 *  task 20 defaults Dinamis + Menempel di atas + one-time migration (pref di153_mig1).
 * All sizes in px unless the name says dp.
 */
final class Nv153DiPure {
    private Nv153DiPure() {}

    // ================================================================== task 20 defaults + migration
    static final String K_MIG = "di153_mig1";
    static final String DEF_PRESET = Nv145DiPure.DINAMIS;
    static final int DEF_POS = Nv148DiGeo.POS_TOP;
    /** {preset, position} written once for everybody (new installs and existing users, like the C20 225 x 45 migration). */
    static Object[] migValues() { return new Object[]{DEF_PRESET, DEF_POS}; }
    static boolean needsMig(boolean flag) { return !flag; }

    // ================================================================== task 4 visibility
    /** NovarioN counts as "in front" only while one of its activities is RESUMED (STARTED lingers up to ~10 s after Home
     *  on some phones because onStop waits for the launcher to go idle -> the island was removed and never re-checked). */
    static boolean foreground(int resumed) { return resumed > 0; }

    static final int WHY_NONE = 0, WHY_SHOWN = 1, WHY_FULLSCREEN = 2, WHY_LAND = 3, WHY_NOPLAYER = 4, WHY_PAUSED = 5,
            WHY_USERHID = 6, WHY_PANEL = 7, WHY_FRONT = 8, WHY_ERROR = 9, WHY_NOPERM = 10;

    /** r22 task 1 (Nova B): the island stays ALIVE in landscape and in ALL fullscreen apps — never hidden
     *  for those reasons (Nv175DiPure.hidden). WHY_LAND / WHY_FULLSCREEN kept for old diag values only. */
    static boolean hidden(boolean statusBarHidden, boolean landscape, boolean demo) { return Nv175DiPure.hidden(statusBarHidden, landscape, demo); }
    static int hiddenWhy(boolean statusBarHidden, boolean landscape) { return WHY_SHOWN; }

    /** Show decision for one tick (the rest of tick() unchanged from 1.23). */
    static boolean show(boolean demo, boolean userHidden, boolean playing, boolean haveWin, long pausedFor) {
        if (demo) return true;
        if (userHidden) return false;
        if (playing) return true;
        return haveWin && pausedFor < 30000;
    }

    // ================================================================== task 5 "Mengambang" drag
    static final String K_FX = "di153_fx", K_FY = "di153_fy";   // centre x / top y as fractions of the screen; < 0 = not dragged yet

    static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(Math.max(lo, hi), v)); }
    static float clampF(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }

    /** Centre x (screen px) while dragging: follows the finger, the pill never leaves the screen (margin m). */
    static int dragCx(int startCx, float dx, int screenW, int pillW, int m) {
        return clamp(Math.round(startCx + dx), m + pillW / 2, screenW - m - pillW / 2);
    }
    /** Top y (screen px) while dragging: from the very top (over the camera, like before) down to above the navigation bar. */
    static int dragY(int startY, float dy, int pillH, int topMin, int bottomMax) {
        return clamp(Math.round(startY + dy), topMin, bottomMax - pillH);
    }
    /** Release: magnetic snap of the centre to the camera / screen centre or to the left / right edge when close (snap px). */
    static int snapCx(int cx, int screenW, int pillW, int m, int homeCx, int snap) {
        int lo = m + pillW / 2, hi = screenW - m - pillW / 2;
        cx = clamp(cx, lo, hi);
        if (Math.abs(cx - homeCx) <= snap) return clamp(homeCx, lo, hi);
        if (Math.abs(cx - screenW / 2) <= snap) return clamp(screenW / 2, lo, hi);
        if (cx - lo <= snap) return lo;
        if (hi - cx <= snap) return hi;
        return cx;
    }
    /** Release: snap the top to the camera row (home) or the top edge when close. */
    static int snapY(int y, int yHome, int snap, int topMin, int bottomMax, int pillH) {
        y = clamp(y, topMin, bottomMax - pillH);
        if (Math.abs(y - yHome) <= snap) return yHome;
        if (y - topMin <= snap) return topMin;
        return y;
    }
    static float frac(int v, int size) { return size <= 0 ? -1f : clampF(v / (float) size, 0f, 1f); }
    static boolean dragged(float fx, float fy) { return fx >= 0f && fy >= 0f && !Float.isNaN(fx) && !Float.isNaN(fy); }
    /** Window x for gravity TOP|CENTER_HORIZONTAL (offset of the pill centre from the screen centre). */
    static int winX(int cx, int screenW) { return cx - screenW / 2; }
    static int cxOf(int winX, int screenW) { return winX + screenW / 2; }

    // ================================================================== task 6 "Menempel di atas" top panel
    /**
     * Geometry of the panel hanging from the top edge (all px, in the coordinates of the overlay window, which is
     * centred horizontally at y = 0, i.e. it lies under the status bar layer; the system clock / icons draw over it).
     * Proportions after Nova's reference (1080 px wide screen): collapsed panel 77 % of the width, 64 dp high, long
     * camera pill in the middle 37.5 % x 35 dp, cover at the left under the clock row; expanded 92 % wide, grows down.
     */
    static final class Top {
        int viewW, panelL, panelR, panelW, flare, rBottom, h;           // window / view width, panel body x range, heights
        int pillL, pillT, pillW, pillH;                                  // camera pill (relative to the view)
        int covL, covT, cov;                                             // collapsed cover
        int sqL, sqT, sqW, sqH;                                          // small themed squiggle under the status icons
        int contentL, contentT, contentW;                                // expanded content (the card body without its own background)
    }

    static Top top(int screenW, float d, int statusBar, int cutCx, int cutCy, boolean expanded, int radPct) {
        return top(screenW, 0, d, statusBar, cutCx, cutCy, expanded, radPct, 0, 0);
    }

    /**
     * r31 (Nova Nt1): Menempel di atas sizes MATCH the other positions exactly —
     * collapsed panel = Mengambang pill effective width x Tinggi slider height,
     * expanded content = the shared expanded card width (Nv187Pure). No own
     * 77%/92%/300dp/64dp constants any more (they made the small panel too big
     * and the expanded card clip in landscape).
     */
    static Top top(int screenW, int screenH, float d, int statusBar, int cutCx, int cutCy,
                   boolean expanded, int radPct, int storedWdp, int storedHdp) {
        Top t = new Top();
        t.flare = Math.round(14 * d);
        t.panelW = expanded ? Nv187Pure.topExpandedPanelW(screenW, screenH, d)
                : Nv187Pure.topCollapsedPanelW(screenW, d, storedWdp, storedHdp);
        // r31: flare shrinks before the panel does, so expanded content stays
        // exactly the shared card width even on narrow portrait screens
        if (expanded) t.flare = Math.min(t.flare, Math.max(0, (screenW - t.panelW) / 2));
        t.viewW = Math.min(screenW, t.panelW + 2 * t.flare);
        t.panelW = t.viewW - 2 * t.flare;
        t.panelL = t.flare; t.panelR = t.viewW - t.flare;
        t.rBottom = Math.round(Nv145DiPure.radius(radPct, 12 * d, 30 * d));
        int hc = Nv187Pure.topCollapsedH(d, storedHdp);   // = Tinggi pulau, like Mengambang
        float kh = Nv155DiPure.kh(storedHdp);
        t.pillH = Math.max(Math.round(24 * d),
                Math.min(clamp(Math.round(35 * d * kh), Math.round(28 * d), Math.round(48 * d)), hc - Math.round(8 * d)));
        int pcy = cutCy > 0 ? cutCy : hc / 2;
        t.pillT = clamp(pcy - t.pillH / 2, Math.round(2 * d), Math.max(Math.round(2 * d), hc - t.pillH - Math.round(2 * d)));
        t.cov = Math.round(hc * 0.41f);
        t.covL = t.panelL + Math.round(7 * d);
        t.covT = Math.max(0, (hc - t.cov) / 2);
        t.sqW = Math.round(22 * d * kh); t.sqH = Math.round(10 * d * kh);
        t.sqL = t.panelR - Nv155DiPure.sqRight(t.panelW, t.sqW, d);
        t.sqT = Math.max(0, (hc - t.sqH) / 2);
        int pw0 = clamp(Math.round(screenW * 0.375f), Math.round(120 * d), Math.round(190 * d));
        int fit = t.panelW - 2 * Nv155DiPure.sideNeed(t.panelW, t.cov, t.sqW, d);
        t.pillW = Math.max(Math.round(64 * d), Math.min(pw0, fit));
        int off = (screenW - t.viewW) / 2;
        boolean centred = cutCx > 0 && Math.abs(cutCx - screenW / 2) < Math.round(40 * d);
        int pcx = (centred ? cutCx : screenW / 2) - off;
        t.pillL = clamp(pcx - t.pillW / 2, t.panelL + Math.round(4 * d),
                Math.max(t.panelL + Math.round(4 * d), t.panelR - Math.round(4 * d) - t.pillW));
        t.contentL = t.panelL + Math.round(4 * d);
        t.contentW = t.panelW - Math.round(8 * d);
        t.contentT = hc + Math.round(2 * d);
        t.h = hc;
        return t;
    }

    /** Expanded panel height for a measured card body height. */
    static int expandedH(Top t, int cardH, float d) { return t.contentT + cardH + Math.round(6 * d); }

    /** True when a point (view coords) is inside the panel body (for touch: the concave fillets / margins pass through). */
    static boolean inPanel(Top t, float x, float y, int h) {
        return x >= t.panelL && x <= t.panelR && y >= 0 && y <= h;
    }
}
