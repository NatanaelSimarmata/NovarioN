package com.novarion.app.nv;

/** NovarioN 1.11 vc48 task 9 — Bit-perfect USB DAC pure rules (no Android types). */
final class Nv148BpPure {
    private Nv148BpPure() {}

    static final int OK = 0, R_OFF = 1, R_SDK = 2, R_NODAC = 3, R_NOBP = 4, R_RATE = 5;
    static final int BIT_PERFECT = 1;   // AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT
    static final int ENC_16 = 2, ENC_FLOAT = 4;

    /** Why the row is unavailable (OK = can be used). */
    static int reason(int sdk, boolean hasDac, boolean dacOffersBitPerfect) {
        if (sdk < 34) return R_SDK;
        if (!hasDac) return R_NODAC;
        if (!dacOffersBitPerfect) return R_NOBP;
        return OK;
    }

    /**
     * Pick the bit-perfect mixer config for the stream (rate Hz, encoding). behaviors/rates/encs = the DAC's offered list.
     * Exact rate + encoding first, then exact rate with the other PCM encoding; -1 = DAC cannot play this rate bit-perfect.
     */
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

    /** "48 kHz", "44.1 kHz", "96 kHz". */
    static String khz(int rate) {
        if (rate <= 0) return "";
        if (rate % 1000 == 0) return (rate / 1000) + " kHz";
        return String.format(java.util.Locale.ROOT, "%.1f kHz", rate / 1000f);
    }

    /** All NovarioN DSP (EQ, Gaya suara, Suara Spasial, tempo/pitch) is skipped only while bit-perfect is really applied. */
    static boolean bypass(boolean on, boolean applied, boolean dacPresent) { return on && applied && dacPresent; }
}
