package com.novarion.app.nv;


public final class Nv161ChordPure {
    private Nv161ChordPure() {}

    public static final float LOGO_R = 17f;
    public static final float LOGO_HIT = 21f;
    public static final float TITLE_RESERVE = 170f;


    public static float logoCx(float w) { return w - 58f; }


    public static float logoCy(float yTitle) { return yTitle - 8f; }


    public static float titleRight(float w) { return w / 2f + (w - TITLE_RESERVE) / 2f; }


    public static boolean clears(float w, float yTitle, float quickBottom, float pillTop) {
        float cx = logoCx(w), cy = logoCy(yTitle);
        if (cx - LOGO_R < titleRight(w) + 6f) return false;
        if (cx + LOGO_R > w - 35f) return false;
        if (cy - LOGO_R < quickBottom + 6f) return false;
        if (cy + LOGO_R > pillTop - 6f) return false;
        if (cx - LOGO_HIT < 56f) return false;
        return true;
    }
}
