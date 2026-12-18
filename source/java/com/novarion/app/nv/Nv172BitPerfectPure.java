package com.novarion.app.nv;


public final class Nv172BitPerfectPure {
    private Nv172BitPerfectPure() {}


    public static final int MODE_AUTO = 0, MODE_ANDROID14 = 1, MODE_DRIVER = 2, MODE_AAUDIO = 3;

    public static final int PATH_OFF = 0, PATH_ANDROID14 = 1, PATH_DRIVER = 2, PATH_FALLBACK = 3, PATH_AAUDIO = 4;
    public static final int BIT_PERFECT = 1;

    public static final int ENC_PCM16 = 2, ENC_PCM_FLOAT = 4, ENC_PCM24 = 21, ENC_PCM32 = 22;


    public static int migrateMode(int stored172, int oldUsb151Mode) {
        if (stored172 >= MODE_AUTO && stored172 <= MODE_AAUDIO) return stored172;
        return oldUsb151Mode == 1 ? MODE_DRIVER : MODE_ANDROID14;
    }


    public static boolean driverAllowed(int mode) { return mode == MODE_AUTO || mode == MODE_DRIVER; }


    public static boolean android14Allowed(int mode) { return mode == MODE_AUTO || mode == MODE_ANDROID14; }


    public static int path(boolean on, int mode, boolean driverEngaged, boolean android14Applied) {
        return path(on, mode, driverEngaged, android14Applied, false);
    }


    public static boolean aaudioAllowed(int mode) { return mode == MODE_AAUDIO; }

    public static int path(boolean on, int mode, boolean driverEngaged, boolean android14Applied,
                           boolean aaudioEngaged) {
        if (!on) return PATH_OFF;
        if (aaudioEngaged && aaudioAllowed(mode)) return PATH_AAUDIO;
        if (driverEngaged && driverAllowed(mode)) return PATH_DRIVER;
        if (android14Applied && android14Allowed(mode)) return PATH_ANDROID14;
        return PATH_FALLBACK;
    }


    public static boolean dspBypass(boolean on, int mode, boolean driverEngaged, boolean android14Applied, boolean bitExact) {
        return dspBypass(on, mode, driverEngaged, android14Applied, bitExact, false);
    }

    public static boolean dspBypass(boolean on, int mode, boolean driverEngaged, boolean android14Applied,
                                    boolean bitExact, boolean aaudioEngaged) {
        int p = path(on, mode, driverEngaged, android14Applied, aaudioEngaged);
        return p == PATH_DRIVER || p == PATH_ANDROID14 || p == PATH_AAUDIO || bitExact;
    }


    public static int negotiate(int[] behaviors, int[] rates, int[] encs, int[] chans,
                                int rate, int enc, int ch) {
        if (behaviors == null || rates == null || encs == null || chans == null || rate <= 0 || ch <= 0) return -1;
        int best = -1, bestScore = Integer.MAX_VALUE;
        int n = Math.min(behaviors.length, Math.min(rates.length, Math.min(encs.length, chans.length)));
        for (int i = 0; i < n; i++) {
            if (behaviors[i] != BIT_PERFECT || rates[i] != rate || chans[i] != ch) continue;
            int s = encScore(encs[i], enc);
            if (s < bestScore) { bestScore = s; best = i; }
        }
        return best;
    }

    static int encScore(int offered, int streamEnc) {
        if (offered == streamEnc) return 0;
        switch (offered) {
            case ENC_PCM32: return 1;
            case ENC_PCM24: return 2;
            case ENC_PCM_FLOAT: return 3;
            case ENC_PCM16: return 4;
            default: return 5;
        }
    }

    public static boolean offersBitPerfect(int[] behaviors) {
        if (behaviors == null) return false;
        for (int b : behaviors) if (b == BIT_PERFECT) return true;
        return false;
    }

    public static int encBits(int enc) {
        switch (enc) {
            case ENC_PCM16: return 16;
            case ENC_PCM24: return 24;
            case ENC_PCM32: return 32;
            case ENC_PCM_FLOAT: return 32;
            default: return 0;
        }
    }


    public static String khz(int rate) {
        if (rate <= 0) return "";
        if (rate % 1000 == 0) return (rate / 1000) + " kHz";
        return String.format(java.util.Locale.ROOT, "%.1f kHz", rate / 1000f);
    }


    public static String formatLabel(int rate, int enc, int ch) {
        StringBuilder sb = new StringBuilder(khz(rate));
        if (enc == ENC_PCM_FLOAT) sb.append(" · float32");
        else if (encBits(enc) > 0) sb.append(" · ").append(encBits(enc)).append("-bit");
        if (ch > 0) sb.append(" · ").append(ch).append("ch");
        return sb.toString();
    }
}
