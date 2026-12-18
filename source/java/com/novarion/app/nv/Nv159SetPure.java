package com.novarion.app.nv;


public final class Nv159SetPure {
    private Nv159SetPure() {}

    public static boolean locked(int mode) { return Nv158SetPure.locked(mode); }


    public static int transition(int oldMode, int newMode, boolean has159) {
        return Nv158SetPure.transition(oldMode, newMode, has159);
    }

    public static int startAction(int mode, boolean has159) {
        return Nv158SetPure.startAction(mode, has159);
    }


    public static int effView(int mode, int rawView) {
        if (locked(mode)) return Nv147PtPure.VIEW_GAMBAR;
        return Nv147PtPure.view(rawView);
    }


    public static boolean pillVisible(int mode, boolean origVisible, boolean vinylOn) {
        if (locked(mode)) return false;
        return Nv147PtPure.pillVisible(origVisible, vinylOn);
    }


    public static boolean vinylOn(int mode, boolean settingVinyl) {
        return !locked(mode) && settingVinyl;
    }


    public static int effStyle(int mode, int settingStyle, int view, boolean videoMode) {
        if (locked(mode)) return Nv145PlPure.STYLE_DEFAULT;
        return Nv147PtPure.effStyle(settingStyle, view, videoMode);
    }


    public static int layout(int mode, int effStyle, boolean landscape, boolean landscapeOn, boolean videoMode) {
        if (locked(mode)) return Nv145PlPure.LAYOUT_NONE;
        return Nv147PtPure.layout(effStyle, landscape, landscapeOn, videoMode);
    }


    public static boolean forceAudio(int mode, boolean videoModeReal) {
        return locked(mode) && videoModeReal;
    }


    public static boolean restoreVideo(boolean has159, boolean wasVideo, boolean nowVideo) {
        return has159 && wasVideo && !nowVideo;
    }


    public static boolean breath(int mode, boolean saved) { return !locked(mode) && saved; }


    public static boolean landscapeOn(int mode, boolean saved) { return !locked(mode) && saved; }


    public static boolean themeOriginal(int mode) { return false; }


    public static boolean heavyThemeAllowed(int mode) { return !locked(mode); }


    public static boolean restartForTheme(boolean enteringOrLeavingEfisien, boolean themeConfigured) {
        return enteringOrLeavingEfisien && themeConfigured;
    }


    public static int themeMode(int raw) { return raw < 0 ? 0 : (raw > 6 ? 6 : raw); }
    public static int themePal(int raw) { return raw < 0 ? 0 : (raw > 6 ? 6 : raw); }
    public static int liveTheme(int raw) { return raw >= 1 && raw <= 3 ? raw : 0; }


    public static long loopDelay(int mode, long base) {
        if (!locked(mode)) return base;
        return base < 250L ? 250L : base;
    }
}
