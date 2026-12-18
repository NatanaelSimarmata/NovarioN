package com.novarion.app.nv;

import java.util.Locale;

/** NovarioN 1.23 r2 task 22 (worker dic) — pure helpers of the island's Detail/Equalizer/Gaya suara panel (qa153/dic). */
final class Nv153DiFxPure {
    private Nv153DiFxPure() {}

    /** Panel width: full width minus 12 dp each side, max 520 dp (tablets / landscape). */
    static int panelW(int screenW, int dp) { return Math.max(1, Math.min(screenW - 24 * dp, 520 * dp)); }

    /** Panel inside the island window: card width, at least 320 dp, never wider than the screen minus 16 dp. */
    static int panelWOnCard(int cardW, int screenW, int dp) {
        int w = Math.max(cardW, 320 * dp);
        return Math.max(1, Math.min(w, screenW - 16 * dp));
    }

    /** Panel height: 62 % of the screen, at least 360 dp when the screen allows, never more than screen - 120 dp. */
    static int panelH(int screenH, int dp) {
        int h = Math.round(screenH * 0.62f);
        h = Math.max(h, Math.min(360 * dp, screenH - 120 * dp));
        return Math.max(1, Math.min(h, screenH - 120 * dp));
    }

    /** Band slider: -12..+12 dB in 0.5 dB steps (48 steps), like NvSound's ±12 dB bands. */
    static final int BAND_STEPS = 48;
    static float bandDb(int p) { return Math.max(-12f, Math.min(12f, (p - BAND_STEPS / 2) * 0.5f)); }
    static int bandProgress(float db) { return Math.max(0, Math.min(BAND_STEPS, Math.round(db * 2f) + BAND_STEPS / 2)); }

    static String dbText(float db) {
        if (Math.abs(db) < 0.05f) return "0 dB";
        return String.format(Locale.US, db > 0 ? "+%.1f dB" : "%.1f dB", db).replace(".0 ", " ");
    }

    static String hz(double f) {
        if (f >= 1000) {
            double k = f / 1000.0;
            return (Math.abs(k - Math.round(k)) < 0.05 ? String.valueOf(Math.round(k)) : String.format(Locale.US, "%.1f", k)) + " kHz";
        }
        return Math.round(f) + " Hz";
    }

    /** Same steps as Nv119Menu.style: tempo in 0.1 steps 0.3..3.0, pitch -7..+7 semitones. */
    static float tempoStep(float tempo, int dir) {
        int tv10 = Math.round(tempo * 10) + dir;
        tv10 = Math.max(3, Math.min(30, tv10));
        return tv10 / 10f;
    }

    static int semiStep(int s, int dir) { return Math.max(-7, Math.min(7, s + dir)); }

    /** Download states counted as "downloaded / in progress" by Nv119Menu (queued 0, downloading 2, completed 3). */
    static boolean hasDownload(int state) { return state == 0 || state == 2 || state == 3; }

    static String mmss(int seconds) {
        if (seconds < 0) seconds = 0;
        int h = seconds / 3600, m = (seconds % 3600) / 60, s = seconds % 60;
        return h > 0 ? String.format(Locale.US, "%d:%02d:%02d", h, m, s) : String.format(Locale.US, "%d:%02d", m, s);
    }
}
