package com.novarion.app.nv;


final class Nv148BpPure {
    private Nv148BpPure() {}

    static final int OK = 0, R_OFF = 1, R_SDK = 2, R_NODAC = 3, R_NOBP = 4, R_RATE = 5;
    static final int BIT_PERFECT = 1;
    static final int ENC_16 = 2, ENC_FLOAT = 4;


    static int reason(int sdk, boolean hasDac, boolean dacOffersBitPerfect) {
        if (sdk < 34) return R_SDK;
        if (!hasDac) return R_NODAC;
        if (!dacOffersBitPerfect) return R_NOBP;
        return OK;
    }


    static int choose(int[] behaviors, int[] rates, int[] encs, int rate, int enc) {
        if (behaviors == null || rate <= 0) return -1;
        int alt = -1;
        for (int i = 0; i < behaviors.length; i++) {
            if (behaviors[i] != BIT_PERFECT || rates[i] != rate) continue;
            if (encs[i] == enc) return i;
            if (alt < 0) alt = i;
        }
        return alt;
    }

    static boolean offers(int[] behaviors) {
        if (behaviors == null) return false;
        for (int b : behaviors) if (b == BIT_PERFECT) return true;
        return false;
    }


    static String khz(int rate) {
        if (rate <= 0) return "";
        if (rate % 1000 == 0) return (rate / 1000) + " kHz";
        return String.format(java.util.Locale.ROOT, "%.1f kHz", rate / 1000f);
    }


    static boolean bypass(boolean on, boolean applied, boolean dacPresent) { return on && applied && dacPresent; }
}
