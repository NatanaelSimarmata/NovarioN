package com.novarion.app.nv;


final class Nv153DiPure {
    private Nv153DiPure() {}


    static final String K_MIG = "di153_mig1";
    static final String DEF_PRESET = Nv145DiPure.DINAMIS;
    static final int DEF_POS = Nv148DiGeo.POS_TOP;

    static Object[] migValues() { return new Object[]{DEF_PRESET, DEF_POS}; }
    static boolean needsMig(boolean flag) { return !flag; }


    static boolean foreground(int resumed) { return resumed > 0; }

    static final int WHY_NONE = 0, WHY_SHOWN = 1, WHY_FULLSCREEN = 2, WHY_LAND = 3, WHY_NOPLAYER = 4, WHY_PAUSED = 5,
            WHY_USERHID = 6, WHY_PANEL = 7, WHY_FRONT = 8, WHY_ERROR = 9, WHY_NOPERM = 10;


    static boolean hidden(boolean statusBarHidden, boolean landscape, boolean demo) { return Nv175DiPure.hidden(statusBarHidden, landscape, demo); }
    static int hiddenWhy(boolean statusBarHidden, boolean landscape) { return WHY_SHOWN; }


    static boolean show(boolean demo, boolean userHidden, boolean playing, boolean haveWin, long pausedFor) {
        if (demo) return true;
        if (userHidden) return false;
        if (playing) return true;
        return haveWin && pausedFor < 30000;
    }


    static final String K_FX = "di153_fx", K_FY = "di153_fy";

    static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(Math.max(lo, hi), v)); }
    static float clampF(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }


    static int dragCx(int startCx, float dx, int screenW, int pillW, int m) {
        return clamp(Math.round(startCx + dx), m + pillW / 2, screenW - m - pillW / 2);
    }

    static int dragY(int startY, float dy, int pillH, int topMin, int bottomMax) {
        return clamp(Math.round(startY + dy), topMin, bottomMax - pillH);
    }

    static int snapCx(int cx, int screenW, int pillW, int m, int homeCx, int snap) {
        int lo = m + pillW / 2, hi = screenW - m - pillW / 2;
        cx = clamp(cx, lo, hi);
        if (Math.abs(cx - homeCx) <= snap) return clamp(homeCx, lo, hi);
        if (Math.abs(cx - screenW / 2) <= snap) return clamp(screenW / 2, lo, hi);
        if (cx - lo <= snap) return lo;
        if (hi - cx <= snap) return hi;
        return cx;
    }

    static int snapY(int y, int yHome, int snap, int topMin, int bottomMax, int pillH) {
        y = clamp(y, topMin, bottomMax - pillH);
        if (Math.abs(y - yHome) <= snap) return yHome;
        if (y - topMin <= snap) return topMin;
        return y;
    }
    static float frac(int v, int size) { return size <= 0 ? -1f : clampF(v / (float) size, 0f, 1f); }
    static boolean dragged(float fx, float fy) { return fx >= 0f && fy >= 0f && !Float.isNaN(fx) && !Float.isNaN(fy); }

    static int winX(int cx, int screenW) { return cx - screenW / 2; }
    static int cxOf(int winX, int screenW) { return winX + screenW / 2; }


    static final class Top {
        int viewW, panelL, panelR, panelW, flare, rBottom, h;
        int pillL, pillT, pillW, pillH;
        int covL, covT, cov;
        int sqL, sqT, sqW, sqH;
        int contentL, contentT, contentW;
    }

    static Top top(int screenW, float d, int statusBar, int cutCx, int cutCy, boolean expanded, int radPct) {
        return top(screenW, 0, d, statusBar, cutCx, cutCy, expanded, radPct, 0, 0);
    }


    static Top top(int screenW, int screenH, float d, int statusBar, int cutCx, int cutCy,
                   boolean expanded, int radPct, int storedWdp, int storedHdp) {
        Top t = new Top();
        t.flare = Math.round(14 * d);
        t.panelW = expanded ? Nv187Pure.topExpandedPanelW(screenW, screenH, d)
                : Nv187Pure.topCollapsedPanelW(screenW, d, storedWdp, storedHdp);


        if (expanded) t.flare = Math.min(t.flare, Math.max(0, (screenW - t.panelW) / 2));
        t.viewW = Math.min(screenW, t.panelW + 2 * t.flare);
        t.panelW = t.viewW - 2 * t.flare;
        t.panelL = t.flare; t.panelR = t.viewW - t.flare;
        t.rBottom = Math.round(Nv145DiPure.radius(radPct, 12 * d, 30 * d));
        int hc = Nv187Pure.topCollapsedH(d, storedHdp);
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


    static int expandedH(Top t, int cardH, float d) { return t.contentT + cardH + Math.round(6 * d); }


    static boolean inPanel(Top t, float x, float y, int h) {
        return x >= t.panelL && x <= t.panelR && y >= 0 && y <= h;
    }
}
