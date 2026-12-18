package com.novarion.app.nv;

/**
 * NovarioN 1.23 r20 task 4 — BitPerfect pipeline pure rules (no Android types, qa172-tested).
 * Modes follow the BitChord-style settings split: one switch, an explicit mode choice, DSP bypass
 * only while a bit-perfect path is really engaged, DAC format negotiation that never silently
 * resamples, and an honest fallback state when neither path can play the stream bit-perfect.
 */
public final class Nv172BitPerfectPure {
    private Nv172BitPerfectPure() {}

    // Persisted mode (bp172_mode). AUTO = Driver NovarioN first, Android 14 mixer bit-perfect as
    // fallback, then plain Android output labelled as fallback (never called bit-perfect).
    public static final int MODE_AUTO = 0, MODE_ANDROID14 = 1, MODE_DRIVER = 2, MODE_AAUDIO = 3;   // 1.20 task 242: AAudio exclusive built-in
    // What is actually carrying the audio right now.
    public static final int PATH_OFF = 0, PATH_ANDROID14 = 1, PATH_DRIVER = 2, PATH_FALLBACK = 3, PATH_AAUDIO = 4;
    public static final int BIT_PERFECT = 1;   // AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT
    // Android AudioFormat encodings used here.
    public static final int ENC_PCM16 = 2, ENC_PCM_FLOAT = 4, ENC_PCM24 = 21, ENC_PCM32 = 22;

    /** Migration: no bp172_mode yet -> the old usb151_mode (0 Android 14 / 1 Driver) becomes that explicit mode. */
    public static int migrateMode(int stored172, int oldUsb151Mode) {
        if (stored172 >= MODE_AUTO && stored172 <= MODE_AAUDIO) return stored172;
        return oldUsb151Mode == 1 ? MODE_DRIVER : MODE_ANDROID14;
    }

    /** Driver NovarioN may engage in AUTO and DRIVER modes; never in ANDROID14-only mode. */
    public static boolean driverAllowed(int mode) { return mode == MODE_AUTO || mode == MODE_DRIVER; }

    /** Android 14 mixer bit-perfect may engage in AUTO and ANDROID14 modes; never in DRIVER-only mode. */
    public static boolean android14Allowed(int mode) { return mode == MODE_AUTO || mode == MODE_ANDROID14; }

    /**
     * The path carrying audio now. Fallback is explicit: switch on but neither bit-perfect path
     * engaged (no DAC, DAC refuses the rate, driver failed, old Android) = PATH_FALLBACK, and the
     * UI must say so instead of claiming bit-perfect.
     */
    public static int path(boolean on, int mode, boolean driverEngaged, boolean android14Applied) {
        return path(on, mode, driverEngaged, android14Applied, false);
    }

    /** 1.20 task 242: AAudio exclusive is its own explicit mode; engaged only counts there. */
    public static boolean aaudioAllowed(int mode) { return mode == MODE_AAUDIO; }

    public static int path(boolean on, int mode, boolean driverEngaged, boolean android14Applied,
                           boolean aaudioEngaged) {
        if (!on) return PATH_OFF;
        if (aaudioEngaged && aaudioAllowed(mode)) return PATH_AAUDIO;
        if (driverEngaged && driverAllowed(mode)) return PATH_DRIVER;
        if (android14Applied && android14Allowed(mode)) return PATH_ANDROID14;
        return PATH_FALLBACK;
    }

    /**
     * All NovarioN DSP is skipped only while a bit-perfect path is really engaged: EQ (NvSound +
     * CustomEqualizer), Gaya suara / Suara Spasial / Audio 3D, volume normalisation, crossfade,
     * Smart AutoMix and tempo/pitch. In fallback the user's DSP settings apply again untouched.
     * bitExact = lossless source played untouched (1.23 C14) also bypasses, independent of the DAC.
     */
    public static boolean dspBypass(boolean on, int mode, boolean driverEngaged, boolean android14Applied, boolean bitExact) {
        return dspBypass(on, mode, driverEngaged, android14Applied, bitExact, false);
    }

    public static boolean dspBypass(boolean on, int mode, boolean driverEngaged, boolean android14Applied,
                                    boolean bitExact, boolean aaudioEngaged) {
        int p = path(on, mode, driverEngaged, android14Applied, aaudioEngaged);
        return p == PATH_DRIVER || p == PATH_ANDROID14 || p == PATH_AAUDIO || bitExact;
    }

    /**
     * DAC format negotiation over the offered mixer attributes. Bit-perfect means NO resampling:
     * only an exact sample-rate + channel-count bit-perfect entry qualifies; among those the
     * encoding closest to the stream wins (exact, then 32-bit, 24-bit packed, float, 16-bit).
     * Returns -1 when the DAC cannot play this stream bit-perfect (caller falls back honestly).
     */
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

    /** "176.4 kHz", "48 kHz", "44.1 kHz". */
    public static String khz(int rate) {
        if (rate <= 0) return "";
        if (rate % 1000 == 0) return (rate / 1000) + " kHz";
        return String.format(java.util.Locale.ROOT, "%.1f kHz", rate / 1000f);
    }

    /** Negotiated format label, e.g. "176.4 kHz · 24-bit · 2ch" (float marked as float). */
    public static String formatLabel(int rate, int enc, int ch) {
        StringBuilder sb = new StringBuilder(khz(rate));
        if (enc == ENC_PCM_FLOAT) sb.append(" · float32");
        else if (encBits(enc) > 0) sb.append(" · ").append(encBits(enc)).append("-bit");
        if (ch > 0) sb.append(" · ").append(ch).append("ch");
        return sb.toString();
    }
}
