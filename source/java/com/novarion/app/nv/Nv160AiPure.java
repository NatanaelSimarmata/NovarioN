package com.novarion.app.nv;


public final class Nv160AiPure {
    private Nv160AiPure() {}


    public static int kbPad(int ime, int nav, int rootBottom, int visBottom, int inputBottom, int currentPad) {
        int p = Math.max(Math.max(0, ime), Math.max(0, nav));
        if (visBottom > 0 && rootBottom > 0) p = Math.max(p, rootBottom - visBottom);
        if (visBottom > 0 && inputBottom > visBottom) p = Math.max(p, Math.max(0, currentPad) + (inputBottom - visBottom));
        return Math.max(0, p);
    }


    public static int kbHold(int computed, int prevPad, int ime, int prevIme, int slackPx) {
        if (ime <= 0 || prevIme <= 0 || prevPad <= computed) return computed;
        if (ime + Math.max(0, slackPx) >= prevIme) return prevPad;
        return computed;
    }


    public static int kbCap(int pad, int screenH, int baseH) {
        if (screenH <= 0) return Math.max(0, pad);
        return Math.min(Math.max(0, pad), Math.max(0, screenH - baseH / 3));
    }


    public static int kbHeight(int baseH, int pad, int nav, int screenH, int topInset) {
        return Nv158AiPure.kbHeight(baseH, pad, nav, screenH, topInset);
    }


    public static final int CHIP_MIX = 0, CHIP_FAV = 1, CHIP_TOP = 2, CHIP_STYLE = 3, CHIP_AMBIENT = 4,
            CHIP_YT_FAV = 5, CHIP_YT_WL = 6, CHIP_YT_HIST = 7, CHIP_YT_SUBS = 8;


    public static final int[] MUSIC_CHIPS = {CHIP_MIX, CHIP_FAV, CHIP_TOP, CHIP_STYLE, CHIP_AMBIENT};

    public static final int[] YT_CHIPS = {CHIP_YT_FAV, CHIP_YT_WL, CHIP_YT_HIST, CHIP_YT_SUBS, CHIP_STYLE};

    public static int[] chips(boolean ytLayer) { return ytLayer ? YT_CHIPS : MUSIC_CHIPS; }


    public static Nv159AiPure.Dec chipDec(int chip, boolean ytLayer) {
        switch (chip) {
            case CHIP_MIX: return new Nv159AiPure.Dec(Nv159AiPure.T_MIX, 0, false, null);
            case CHIP_FAV: return ytLayer ? new Nv159AiPure.Dec(Nv159AiPure.T_YT, Nv159AiPure.YK_LIKED, false, null)
                                          : new Nv159AiPure.Dec(Nv159AiPure.T_MUSIC, Nv158AiPure.K_FAV, false, null);
            case CHIP_TOP: return new Nv159AiPure.Dec(Nv159AiPure.T_MUSIC, Nv158AiPure.K_TOP, false, null);
            case CHIP_YT_FAV: return new Nv159AiPure.Dec(Nv159AiPure.T_YT, Nv159AiPure.YK_LIKED, false, null);
            case CHIP_YT_WL: return new Nv159AiPure.Dec(Nv159AiPure.T_YT, Nv159AiPure.YK_WL, false, null);
            case CHIP_YT_HIST: return new Nv159AiPure.Dec(Nv159AiPure.T_YT, Nv159AiPure.YK_HIST, false, null);
            case CHIP_YT_SUBS: return new Nv159AiPure.Dec(Nv159AiPure.T_YT, Nv159AiPure.YK_SUBS, false, null);
            default: return null;
        }
    }
}
