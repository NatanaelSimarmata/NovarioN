package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;


final class Nv154DiFxPure {
    private Nv154DiFxPure() {}


    static final String R_INFO = "info", R_SHARE = "share", R_LT = "lt", R_AMB = "amb", R_AB = "ab", R_VOL = "vol",
            R_ADDPL = "addpl", R_COPY = "copy", R_ALBUM = "album", R_LIB = "lib", R_DL = "dl";


    static final int K_SUB = 1, K_ACT = 2, K_OFF = 3, K_SLIDER = 4;


    static List<String[]> plan(boolean hasAlbum) {
        List<String[]> cards = new ArrayList<String[]>();
        cards.add(new String[]{R_INFO, R_SHARE, R_AMB, R_AB});
        cards.add(new String[]{R_VOL});
        cards.add(hasAlbum ? new String[]{R_ADDPL, R_COPY, R_ALBUM, R_LIB, R_DL} : new String[]{R_ADDPL, R_COPY, R_LIB, R_DL});
        return cards;
    }


    static int kind(String row) {
        if (R_LT.equals(row) || R_AMB.equals(row) || R_ALBUM.equals(row)) return K_OFF;
        if (R_INFO.equals(row) || R_AB.equals(row) || R_ADDPL.equals(row)) return K_SUB;
        if (R_VOL.equals(row)) return K_SLIDER;
        return K_ACT;
    }


    static String volPct(float v) { return Math.round(Math.max(0f, Math.min(1f, v)) * 100) + "%"; }

    static String kbps(long bps) { return bps <= 0 ? null : Math.round(bps / 1000.0) + " kbps"; }

    static String khz(long hz) {
        if (hz <= 0) return null;
        double k = hz / 1000.0;
        return (Math.abs(k - Math.round(k)) < 0.05 ? String.valueOf(Math.round(k)) : String.format(Locale.US, "%.1f", k)) + " kHz";
    }

    static String size(long bytes) {
        if (bytes <= 0) return null;
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.0f KB", bytes / 1024.0);
        return String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0));
    }

    static String loud(String db) {
        if (db == null || db.length() == 0) return null;
        try { return String.format(Locale.US, "%.1f dB", Double.parseDouble(db)); } catch (Throwable t) { return null; }
    }

    static String clean(String s) { return s == null || s.trim().length() == 0 ? null : s.trim(); }

    static long num(String s) { try { return s == null ? 0 : Long.parseLong(s.trim()); } catch (Throwable t) { return 0; } }


    static String mime(String m) {
        m = clean(m);
        if (m == null) return null;
        int i = m.indexOf(';');
        return i > 0 ? m.substring(0, i).trim() : m;
    }


    static String newName(String title, String fallback) {
        String t = clean(title);
        if (t == null) t = clean(fallback);
        if (t == null) t = "Playlist";
        return t.length() > 100 ? t.substring(0, 100) : t;
    }


    static int nextPart(int saved) { return Math.max(0, saved) + 1; }


    static final float[] BARS = {0.45f, 0.7f, 0.9f, 0.6f, 0.4f, 0.55f, 0.8f, 0.65f, 0.5f, 0.35f};


    static float bar(int i, long t, boolean playing) {
        float base = BARS[Math.max(0, Math.min(BARS.length - 1, i))];
        if (!playing) return base;
        double w = 0.0021 + 0.00037 * ((i * 7) % 5), ph = i * 1.37;
        double v = Math.sin(t * w + ph) * 0.6 + Math.sin(t * w * 2.3 + ph * 0.5) * 0.4;
        float h = (float) (base * (1.0 + 0.22 * v));
        return Math.max(0.18f, Math.min(1f, h));
    }
}
