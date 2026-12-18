package com.novarion.app.nv;


public final class Nv166BackPure {
    private Nv166BackPure() {}


    public static boolean armed(float progress, float valueDp, float collapsedDp, float upperDp) {


        if (progress > 0.02f) return true;
        if (progress > 0.001f) return false;


        return upperDp > collapsedDp
                && valueDp > collapsedDp + 0.10f * (upperDp - collapsedDp);
    }


    public static final int H_NONE = -1, H_NAV = 0, H_PLAYER_PLAIN = 1, H_PREDICTIVE = 2,
            H_SHEET166 = 3, H_CONTENT = 4;


    public static int resolve(boolean nav, boolean playerPlain, boolean predictive,
                              boolean sheet166, boolean content) {
        if (content) return H_CONTENT;
        if (sheet166) return H_SHEET166;
        if (predictive) return H_PREDICTIVE;
        if (playerPlain) return H_PLAYER_PLAIN;
        if (nav) return H_NAV;
        return H_NONE;
    }
}
