package com.novarion.app.nv;

/**
 * NovarioN 1.09 vc46 task 8 (worker aq): pure logic of the audio-quality tiers (no Android types -> unit-tested in qa146/aq).
 * Tiers (1.23 vc23): MEDIUM = best available Opus (highest audio/webm); HIGH / ULTRA = YouTube best (highest bitrate) as the
 * fallback of the per-song JioSaavn / Lossless chain (Nv152Aq). Every choice falls back to the nearest available candidate, never to "nothing".
 */
final class Nv146AqPure {
    private Nv146AqPure() {}

    static final int MEDIUM = 0, HIGH = 1, ULTRA = 2, EXTREME = 3, IMPOSSIBLE = 4;   // 315 Nova: 5 tingkat persis
    static final int DEF_WIFI = ULTRA, DEF_CELL = ULTRA;   // 265 Nova 2026-12-16 22:37: Ultra Wi-Fi + Ultra data seluler (instalasi baru/pref belum diset; pilihan tersimpan tidak ditimpa). Kuota Ultra ~333 MB/jam bila FLAC tersedia.

    static int tier(int v, int def) { return v >= MEDIUM && v <= IMPOSSIBLE ? v : def; }

    /** 315: Ultra/Extreme/Impossible all run the lossless source chain; Extreme prefers 24-bit hi-res,
     *  Impossible prefers DSD/DXD master, both fall back honestly to the best lossless actually found. */
    static boolean losslessTier(int t) { return t >= ULTRA; }

    /** Rank of a proven lossless file for a tier (higher = closer to the tier spec). bits/rate 0 = unknown. */
    static int losslessRank(int tier, boolean dsd, int bits, int rate) {
        if (tier >= IMPOSSIBLE) {
            if (dsd) return 100;
            if (rate >= 352800 || bits >= 32) return 90;
            if (bits >= 24 && rate >= 96000) return 70;
            if (bits >= 24) return 60;
            if (rate > 48000) return 50;
            return 10;
        }
        if (tier >= EXTREME) {
            if (dsd) return 80;
            if (bits >= 24 && rate >= 96000) return 100;
            if (bits >= 24 && rate >= 48000) return 90;   // 316 Nova: Extreme = 24-bit/48-192 kHz (tabel Hi-Res)
            if (bits >= 24) return 70;
            if (rate > 48000) return 60;
            return 10;
        }
        return 10;
    }

    /** Does a decision detail prove the tier spec (for honest badge/detail labelling)? */
    static boolean tierProven(int tier, String detail) {
        if (tier < EXTREME) return true;
        if (detail == null) return false;
        String d = detail.toLowerCase(java.util.Locale.ROOT);
        if (tier >= IMPOSSIBLE) return d.contains("dsd") || d.contains("dxd") || d.contains("352") || d.contains("384 khz") || d.contains("32-bit");
        return d.contains("dsd") || (d.contains("24-bit") && (d.contains("48 khz") || d.contains("88 khz") || d.contains("96 khz") || d.contains("176 khz") || d.contains("192 khz")));   // 316 ambang Extreme 24-bit/48-192
    }

    /**
     * Index of the format to play among candidates (all already eligible: audio, same track / DRC / url kind as the original pick).
     * origIdx = the format Metrolist's own selector chose (always a valid fallback). Returns origIdx when nothing better fits.
     */
    static int choose(int tier, int[] itag, int[] bitrate, String[] mime, int origIdx) {
        int n = itag == null ? 0 : itag.length;
        if (n == 0) return origIdx;
        // 1.23 vc23 (C13/C14): Medium = "Best available Opus"; High / Ultra = YouTube best (their JioSaavn / Lossless sources
        // are chosen per song in Nv152Aq; this selector is the YouTube fallback). Unknown bitrates -> Metrolist's own pick.
        if (tier == MEDIUM) {
            int i = highestMime(bitrate, mime, "audio/webm");
            if (i >= 0) return i;
            i = highest(bitrate);
            return i >= 0 ? i : origIdx;
        }
        int i = highest(bitrate);
        return i >= 0 ? i : origIdx;
    }

    /**
     * 314: download tiers (Smart Download "Kualitas download"). Downloads are YouTube-only (the JioSaavn/Lossless
     * chain lives in the playback resolver), so the playback choose() above cannot be reused: there Medium = best
     * Opus and High = Ultra = highest, i.e. all three tiles downloaded the same file. Here the tiers really differ:
     * Medium = AAC closest to 128 kbps (itag 140), High = Opus itag 251 (~160 kbps), Ultra = highest available
     * (AAC 256 / Opus 256 Premium when present, otherwise the same file as High). Every tier falls back to the
     * nearest available format, never to nothing; unknown bitrates keep Metrolist's own pick.
     */
    static int chooseDownload(int tier, int[] itag, int[] bitrate, String[] mime, int origIdx) {
        int n = itag == null ? 0 : itag.length;
        if (n == 0) return origIdx;
        if (tier == MEDIUM) {
            int i = closest(bitrate, mime, "audio/mp4", 128000);
            if (i >= 0) return i;
            i = closest(bitrate, mime, null, 128000);
            return i >= 0 ? i : origIdx;
        }
        if (tier == HIGH) {
            int i = find(itag, 251);
            if (i >= 0) return i;
            i = highestMime(bitrate, mime, "audio/webm");
            if (i >= 0) return i;
            i = highest(bitrate);
            return i >= 0 ? i : origIdx;
        }
        int i = highest(bitrate);   // ULTRA/EXTREME/IMPOSSIBLE download = best YouTube file (hi-res/master is playback-source only)
        return i >= 0 ? i : origIdx;
    }

    /** Highest bitrate among formats whose mime starts with prefix (bitrate <= 0 ignored), or -1. */
    static int highestMime(int[] br, String[] mime, String prefix) {
        int best = -1;
        for (int i = 0; i < br.length; i++) {
            if (br[i] <= 0 || mime == null || mime[i] == null || !mime[i].startsWith(prefix)) continue;
            if (best < 0 || br[i] > br[best]) best = i;
        }
        return best;
    }

    static int find(int[] itag, int want) {
        for (int i = 0; i < itag.length; i++) if (itag[i] == want) return i;
        return -1;
    }

    /** Closest bitrate to target (ties -> higher bitrate); mimePrefix null = any. Bitrate <= 0 ignored. */
    static int closest(int[] br, String[] mime, String mimePrefix, int target) {
        int best = -1; long bd = Long.MAX_VALUE;
        for (int i = 0; i < br.length; i++) {
            if (br[i] <= 0) continue;
            if (mimePrefix != null && (mime == null || mime[i] == null || !mime[i].startsWith(mimePrefix))) continue;
            long d = Math.abs((long) br[i] - target);
            if (d < bd || (d == bd && best >= 0 && br[i] > br[best])) { bd = d; best = i; }
        }
        return best;
    }

    static int highest(int[] br) {
        int best = -1;
        for (int i = 0; i < br.length; i++) if (br[i] > 0 && (best < 0 || br[i] > br[best])) best = i;
        return best;
    }

    /** Which list applies: true = "Saat data seluler". VPN/unknown transports: cellular only if metered and not Wi-Fi/Ethernet. */
    static boolean cellular(boolean wifi, boolean ethernet, boolean cell, boolean metered) {
        if (wifi || ethernet) return false;
        if (cell) return true;
        return metered;
    }

    /** Old Metrolist AudioQuality value -> {wifi, cell}. LOW/HIGH keep the old user's choice; AUTO/none = the 265 defaults (Ultra/Ultra). */
    static int[] migrate(String old) {
        if ("LOW".equals(old)) return new int[]{MEDIUM, MEDIUM};
        if ("HIGH".equals(old)) return new int[]{ULTRA, HIGH};   // "always best": Ultra on Wi-Fi, High (Opus 160) on data
        return new int[]{DEF_WIFI, DEF_CELL};
    }

    /**
     * Sound-style DSP actually run by Nv119Fx. A chosen "Gaya suara" always wins (no double processing); Suara Spasial only fills in
     * the NovarioN 3D style when the style is Normal AND Android's own spatializer is not handling this output.
     */
    static int dsp(int style, int normal, int d3, boolean spatialOn, boolean systemSpatial) {
        if (style != normal) return style;
        if (spatialOn && !systemSpatial) return d3;
        return style;
    }
}
