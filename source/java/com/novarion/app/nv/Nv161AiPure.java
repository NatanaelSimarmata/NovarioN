package com.novarion.app.nv;


public final class Nv161AiPure {
    private Nv161AiPure() {}


    public static final int STRIP_DP = 88;

    public static int stripPx(int densityMilli) {
        return Math.max(0, Math.round(STRIP_DP * Math.max(0, densityMilli) / 1000f));
    }


    public static int kbPad(int ime, int nav, int stripPx) {
        int n = Math.max(0, nav);
        if (ime <= 0) return n;
        return Math.max(n, ime + Math.max(0, stripPx));
    }


    public static int kbCap(int pad, int screenH, int baseH) {
        if (screenH <= 0) return Math.max(0, pad);
        return Math.min(Math.max(0, pad), Math.max(0, screenH - baseH / 3));
    }


    public static int kbHeight(int baseH, int pad, int nav, int screenH, int topInset) {
        int want = baseH + Math.max(0, pad - Math.max(0, nav));
        int cap = screenH > 0 ? Math.max(baseH, screenH - Math.max(0, topInset)) : want;
        return Math.max(baseH, Math.min(want, cap));
    }


    public static boolean shouldApply(int newPad, int curPad, int ime, int prevIme, int slackPx) {
        if (newPad == curPad) return false;
        if (ime <= 0 || prevIme <= 0) return true;
        return Math.abs(newPad - curPad) > Math.max(0, slackPx);
    }


    public static boolean scrollOnOpen(int ime, int prevIme) {
        return ime > 0 && prevIme <= 0;
    }
}
