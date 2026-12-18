package com.novarion.app.nv;


public final class Nv167BackPure {
    private Nv167BackPure() {}

    public static final int H_NONE = -1, H_NAV = 0, H_PLAYER_PLAIN = 1, H_PREDICTIVE = 2,
            H_SHEET = 3, H_CONTENT = 4, H_SCREEN = 5;

    public static final int OUT_NONE = 0, OUT_COLLAPSE = 1, OUT_EXPAND = 2, OUT_POP = 3,
            OUT_CONTENT = 4;


    public static int resolve(int[] registrationOrder, boolean[] enabledByHandler) {
        int winner = H_NONE;
        for (int h : registrationOrder) {
            if (h >= 0 && h < enabledByHandler.length && enabledByHandler[h]) winner = h;
        }
        return winner;
    }


    public static int[] r15Order() {
        return new int[]{H_NAV, H_PLAYER_PLAIN, H_SHEET, H_SCREEN, H_PREDICTIVE, H_CONTENT};
    }


    public static int[] r16Order() {
        return new int[]{H_NAV, H_PLAYER_PLAIN, H_SCREEN, H_PREDICTIVE, H_SHEET, H_CONTENT};
    }


    public static int outcome(int handler, boolean completed) {
        switch (handler) {
            case H_SHEET:
            case H_PLAYER_PLAIN:
                return completed ? OUT_COLLAPSE : OUT_NONE;
            case H_PREDICTIVE:
                return completed ? OUT_COLLAPSE : OUT_EXPAND;
            case H_CONTENT:
                return completed ? OUT_CONTENT : OUT_NONE;
            case H_NAV:
            case H_SCREEN:
                return completed ? OUT_POP : OUT_NONE;
            default:
                return OUT_NONE;
        }
    }


    public static float appliedDy(float dy, float heightPx) {
        if (Float.isNaN(dy) || dy < 0f) return 0f;
        if (heightPx > 0f && dy > heightPx) return heightPx;
        return dy;
    }


    public static float sheetDeltaPx(float prevAppliedDy, float dy, float heightPx) {
        return appliedDy(dy, heightPx) - appliedDy(prevAppliedDy, heightPx);
    }
}
