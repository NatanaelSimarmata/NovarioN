package com.novarion.app.nv;

import java.util.Locale;


final class Nv153DiFxPure {
    private Nv153DiFxPure() {}


    static int panelW(int screenW, int dp) { return Math.max(1, Math.min(screenW - 24 * dp, 520 * dp)); }


    static int panelWOnCard(int cardW, int screenW, int dp) {
        int w = Math.max(cardW, 320 * dp);
        return Math.max(1, Math.min(w, screenW - 16 * dp));
    }


    static int panelH(int screenH, int dp) {
        int h = Math.round(screenH * 0.62f);
        h = Math.max(h, Math.min(360 * dp, screenH - 120 * dp));
        return Math.max(1, Math.min(h, screenH - 120 * dp));
    }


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


    static float tempoStep(float tempo, int dir) {
        int tv10 = Math.round(tempo * 10) + dir;
        tv10 = Math.max(3, Math.min(30, tv10));
        return tv10 / 10f;
    }

    static int semiStep(int s, int dir) { return Math.max(-7, Math.min(7, s + dir)); }


    static boolean hasDownload(int state) { return state == 0 || state == 2 || state == 3; }

    static String mmss(int seconds) {
        if (seconds < 0) seconds = 0;
        int h = seconds / 3600, m = (seconds % 3600) / 60, s = seconds % 60;
        return h > 0 ? String.format(Locale.US, "%d:%02d:%02d", h, m, s) : String.format(Locale.US, "%d:%02d", m, s);
    }
}
