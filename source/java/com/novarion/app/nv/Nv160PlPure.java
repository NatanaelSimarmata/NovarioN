package com.novarion.app.nv;


public final class Nv160PlPure {
    private Nv160PlPure() {}


    public static final int B_NONE = -1, B_YT = 0, B_JS = 1, B_LOSSLESS = 2, B_LOCALFILE = 3;

    public static final int DEC_YT = 0, DEC_JS = 1, DEC_IA = 2, DEC_LOCAL = 3, DEC_GD = 4;


    public static String pickId(String playerId, String curId) {
        if (playerId != null && playerId.length() > 0) return playerId;
        return curId != null && curId.length() > 0 ? curId : null;
    }

    public static boolean isLocalId(String id) {
        return id != null && (id.startsWith("LOCAL_") || id.startsWith("nvl:"));
    }


    public static int kindFor(String id, boolean hasDec, int decSrc, boolean decFailed) {
        if (id == null || id.length() == 0) return B_NONE;
        if (isLocalId(id)) return B_LOCALFILE;
        if (hasDec && !decFailed) {
            if (decSrc == DEC_IA || decSrc == DEC_LOCAL || decSrc == DEC_GD) return B_LOSSLESS;
            if (decSrc == DEC_JS) return B_JS;
        }
        return B_YT;
    }


    public static int netIcon(int src, boolean wifi, boolean ethernet, boolean cellular,
                              boolean hasNetwork, boolean metered) {
        if (src != Nv158PlPure.SRC_STREAM) return Nv158PlPure.NET_NONE;
        if (wifi || ethernet) return Nv158PlPure.NET_WIFI;
        if (cellular) return Nv158PlPure.NET_CELL;
        if (!hasNetwork) return Nv158PlPure.NET_NONE;
        return metered ? Nv158PlPure.NET_CELL : Nv158PlPure.NET_WIFI;
    }
}
