package com.novarion.app.nv;

import java.util.Locale;

/**
 * NovarioN Truth Final r7 (worker pl) — pure logic for:
 *  #11 player quality + network badge (actual source, honest label),
 *  #6  "Chord Piano & Guitar" default logo,
 *  #13 lyrics-translation retry rule (vinyl panel).
 * No android.* — tested in qa158/pl.
 */
public final class Nv158PlPure {
    private Nv158PlPure() {}

    // ================================================================== #11 badge
    // quality shown on the badge
    public static final int Q_NONE = -1, Q_MEDIUM = 0, Q_HIGH = 1, Q_LOSSLESS = 2;
    // network icon shown on the badge
    public static final int NET_NONE = 0, NET_WIFI = 1, NET_CELL = 2;
    // where the playing audio actually comes from
    public static final int SRC_STREAM = 0,      // network stream (YouTube / JioSaavn / Internet Archive)
            SRC_DOWNLOAD = 1,                    // completed download on this phone
            SRC_LOCAL = 2,                       // Musik lokal file on this phone
            SRC_OWNFILE = 3;                     // user's own lossless file routed by Ultra (Nv152Aq SRC_LOCAL)

    /**
     * Badge quality from the real source.
     *  badgeKind = Nv152Aq.B_* (-1 none, 0 YouTube, 1 JioSaavn, 2 Lossless, 3 local file)
     *  decTier   = tier the playing stream was actually decided under (Nv152AqPure.Dec.tier), -1 = no decision yet
     *  curTier   = tier of the current network (Nv146Aq.currentTier), used only before a decision exists
     *  codecLossless / bitrateKbps = actual decoder format of the playing track (local / download), 0 = unknown
     * Medium = best Opus tier, High = JioSaavn 320 or YouTube-best tier, Lossless only for a real lossless source.
     * A local/downloaded lossy file is High from 192 kbps up, Medium below it; unknown bitrate -> High only when
     * the source is a download (downloads are fetched at the best available quality), else Medium is not claimed
     * either: Q_NONE hides the badge rather than guessing. Callers pass a measured/estimated bitrate for local
     * files (size/duration) so Q_NONE is rare.
     */
    public static int quality(int badgeKind, int decTier, int curTier, int src, boolean codecLossless, int bitrateKbps) {
        if (badgeKind == 2) return Q_LOSSLESS;                    // Nv152Aq.B_LOSSLESS (own file / Internet Archive)
        if (codecLossless) return Q_LOSSLESS;                     // local FLAC/ALAC/WAV/DSD actually playing
        if (badgeKind == 1) return Q_HIGH;                        // JioSaavn 320
        if (src == SRC_LOCAL || src == SRC_DOWNLOAD || src == SRC_OWNFILE) {
            if (bitrateKbps >= 192) return Q_HIGH;
            if (bitrateKbps > 0) return Q_MEDIUM;
            return src == SRC_DOWNLOAD ? Q_HIGH : Q_NONE;
        }
        if (badgeKind < 0) return Q_NONE;                         // nothing playing
        int tier = decTier >= 0 ? decTier : curTier;              // YouTube stream: the tier it was chosen under
        return tier == 0 ? Q_MEDIUM : Q_HIGH;                     // Nv146AqPure.MEDIUM=0, HIGH=1, ULTRA=2 (YT fallback = best)
    }

    /**
     * 306 (Nova 2026-12-17 13:04): badge kualitas per mode pemutar.
     * Kartu (kartu=true, stiker belakang kartu + ambient kartu): Medium/High/Lossless
     * tetap tampil seperti sebelumnya. Piringan/Clasic (kartu=false): Medium dan High
     * DIHAPUS dari tampilan, hanya Lossless yang tampil. Q_NONE tidak tampil di mode
     * mana pun. Ini hanya gerbang tampilan; quality()/download tidak berubah.
     */
    public static boolean showBadge(int quality, boolean kartu) {
        if (quality == Q_NONE) return false;
        return kartu || quality == Q_LOSSLESS;
    }

    /**
     * Network icon: only while streaming over that network. Downloads, local files and the user's own
     * lossless file never get an icon. wifi/ethernet wins over cellular (same rule as Nv146AqPure.cellular:
     * the tier lists treat Wi-Fi as the unmetered side). No transport at all (offline / cached) -> no icon.
     */
    public static int netIcon(int src, boolean wifi, boolean ethernet, boolean cellular) {
        if (src != SRC_STREAM) return NET_NONE;
        if (wifi || ethernet) return NET_WIFI;
        if (cellular) return NET_CELL;
        return NET_NONE;
    }

    /** Lossless audio codec from a decoder mime type / codec string ("audio/flac", "alac", "audio/x-wav", "dsd"…). */
    public static boolean losslessCodec(String mimeOrCodec) {
        if (mimeOrCodec == null) return false;
        String s = mimeOrCodec.toLowerCase(Locale.ROOT);
        return s.contains("flac") || s.contains("alac") || s.contains("wav") || s.contains("wave")
                || s.contains("aiff") || s.contains("dsd") || s.contains("ape") || s.contains("wavpack")
                || s.contains("tta") || s.contains("pcm") || s.contains("raw");
    }

    /** Lossless by file-name extension (local file before the decoder format is known). m4a/mp4 = AAC, not lossless. */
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

    /** Average kbps of a local file from size + duration (0 = unknown). */
    public static int kbps(long sizeBytes, long durMs) {
        if (sizeBytes <= 0 || durMs <= 0) return 0;
        long v = sizeBytes * 8L / durMs;                          // bits per ms = kbps
        return v > 100000 ? 0 : (int) v;
    }

    // ================================================================== #6 default logo
    public static final String CHORD_LOGO = "\uD83C\uDFB9";       // 🎹

    /**
     * Default logo for a named item (playlist/tool) whose name is "Chord Piano & Guitar" (Nova's spelling
     * "Chort" included, any case/spacing, & or "and"). A user-chosen custom logo/cover always wins and is
     * returned unchanged; any other name keeps its current default (null = caller draws its usual tile).
     */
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

    // ================================================================== #13 translation retry
    /** Re-request a lyrics translation that produced nothing for 45 s (helper results can be dropped when
     *  the original lyrics composition disposes and flips isCompositionActive off mid-flight). */
    public static boolean shouldRetry(long reqAtMs, long nowMs, boolean anyTranslated) {
        if (anyTranslated || reqAtMs <= 0) return false;
        return nowMs - reqAtMs >= 45000L;
    }
}
