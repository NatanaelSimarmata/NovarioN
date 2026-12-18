package com.novarion.app.nv;


final class Nv146AqPure {
    private Nv146AqPure() {}

    static final int MEDIUM = 0, HIGH = 1, ULTRA = 2, EXTREME = 3, IMPOSSIBLE = 4;
    static final int DEF_WIFI = ULTRA, DEF_CELL = ULTRA;

    static int tier(int v, int def) { return v >= MEDIUM && v <= IMPOSSIBLE ? v : def; }


    static boolean losslessTier(int t) { return t >= ULTRA; }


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
            if (bits >= 24 && rate >= 48000) return 90;
            if (bits >= 24) return 70;
            if (rate > 48000) return 60;
            return 10;
        }
        return 10;
    }


    static boolean tierProven(int tier, String detail) {
        if (tier < EXTREME) return true;
        if (detail == null) return false;
        String d = detail.toLowerCase(java.util.Locale.ROOT);
        if (tier >= IMPOSSIBLE) return d.contains("dsd") || d.contains("dxd") || d.contains("352") || d.contains("384 khz") || d.contains("32-bit");
        return d.contains("dsd") || (d.contains("24-bit") && (d.contains("48 khz") || d.contains("88 khz") || d.contains("96 khz") || d.contains("176 khz") || d.contains("192 khz")));
    }


    static int choose(int tier, int[] itag, int[] bitrate, String[] mime, int origIdx) {
        int n = itag == null ? 0 : itag.length;
        if (n == 0) return origIdx;


        if (tier == MEDIUM) {
            int i = highestMime(bitrate, mime, "audio/webm");
            if (i >= 0) return i;
            i = highest(bitrate);
            return i >= 0 ? i : origIdx;
        }
        int i = highest(bitrate);
        return i >= 0 ? i : origIdx;
    }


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
        int i = highest(bitrate);
        return i >= 0 ? i : origIdx;
    }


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


    static boolean cellular(boolean wifi, boolean ethernet, boolean cell, boolean metered) {
        if (wifi || ethernet) return false;
        if (cell) return true;
        return metered;
    }


    static int[] migrate(String old) {
        if ("LOW".equals(old)) return new int[]{MEDIUM, MEDIUM};
        if ("HIGH".equals(old)) return new int[]{ULTRA, HIGH};
        return new int[]{DEF_WIFI, DEF_CELL};
    }


    static int dsp(int style, int normal, int d3, boolean spatialOn, boolean systemSpatial) {
        if (style != normal) return style;
        if (spatialOn && !systemSpatial) return d3;
        return style;
    }
}
