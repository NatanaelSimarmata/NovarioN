package com.novarion.app.nv;

import java.util.Locale;


public final class Nv158PlPure {
    private Nv158PlPure() {}


    public static final int Q_NONE = -1, Q_MEDIUM = 0, Q_HIGH = 1, Q_LOSSLESS = 2;

    public static final int NET_NONE = 0, NET_WIFI = 1, NET_CELL = 2;

    public static final int SRC_STREAM = 0,
            SRC_DOWNLOAD = 1,
            SRC_LOCAL = 2,
            SRC_OWNFILE = 3;


    public static int quality(int badgeKind, int decTier, int curTier, int src, boolean codecLossless, int bitrateKbps) {
        if (badgeKind == 2) return Q_LOSSLESS;
        if (codecLossless) return Q_LOSSLESS;
        if (badgeKind == 1) return Q_HIGH;
        if (src == SRC_LOCAL || src == SRC_DOWNLOAD || src == SRC_OWNFILE) {
            if (bitrateKbps >= 192) return Q_HIGH;
            if (bitrateKbps > 0) return Q_MEDIUM;
            return src == SRC_DOWNLOAD ? Q_HIGH : Q_NONE;
        }
        if (badgeKind < 0) return Q_NONE;
        int tier = decTier >= 0 ? decTier : curTier;
        return tier == 0 ? Q_MEDIUM : Q_HIGH;
    }


    public static boolean showBadge(int quality, boolean kartu) {
        if (quality == Q_NONE) return false;
        return kartu || quality == Q_LOSSLESS;
    }


    public static int netIcon(int src, boolean wifi, boolean ethernet, boolean cellular) {
        if (src != SRC_STREAM) return NET_NONE;
        if (wifi || ethernet) return NET_WIFI;
        if (cellular) return NET_CELL;
        return NET_NONE;
    }


    public static boolean losslessCodec(String mimeOrCodec) {
        if (mimeOrCodec == null) return false;
        String s = mimeOrCodec.toLowerCase(Locale.ROOT);
        return s.contains("flac") || s.contains("alac") || s.contains("wav") || s.contains("wave")
                || s.contains("aiff") || s.contains("dsd") || s.contains("ape") || s.contains("wavpack")
                || s.contains("tta") || s.contains("pcm") || s.contains("raw");
    }


    public static boolean losslessExt(String name) {
        if (name == null) return false;
        String s = name.toLowerCase(Locale.ROOT);
        int dot = s.lastIndexOf('.');
        if (dot < 0 || dot == s.length() - 1) return false;
        String e = s.substring(dot + 1);
        return e.equals("flac") || e.equals("wav") || e.equals("wave") || e.equals("aif") || e.equals("aiff")
                || e.equals("aifc") || e.equals("dsf") || e.equals("dff") || e.equals("ape") || e.equals("wv")
                || e.equals("tta") || e.equals("w64") || e.equals("caf");
    }


    public static int kbps(long sizeBytes, long durMs) {
        if (sizeBytes <= 0 || durMs <= 0) return 0;
        long v = sizeBytes * 8L / durMs;
        return v > 100000 ? 0 : (int) v;
    }


    public static final String CHORD_LOGO = "\uD83C\uDFB9";


    public static String defaultLogo(String name, String custom) {
        if (custom != null && custom.trim().length() > 0) return custom;
        return isChordPianoGuitar(name) ? CHORD_LOGO : null;
    }

    public static boolean isChordPianoGuitar(String name) {
        if (name == null) return false;
        String s = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z]+", " ").trim();
        if (s.length() == 0) return false;
        String[] w = s.split(" ");
        boolean chord = false, piano = false, guitar = false;
        for (int i = 0; i < w.length; i++) {
            if (w[i].equals("chord") || w[i].equals("chort") || w[i].equals("akord")) chord = true;
            else if (w[i].equals("piano")) piano = true;
            else if (w[i].equals("guitar") || w[i].equals("gitar")) guitar = true;
        }
        return chord && piano && guitar;
    }


    public static boolean shouldRetry(long reqAtMs, long nowMs, boolean anyTranslated) {
        if (anyTranslated || reqAtMs <= 0) return false;
        return nowMs - reqAtMs >= 45000L;
    }
}
