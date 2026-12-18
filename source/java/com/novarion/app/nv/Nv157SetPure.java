package com.novarion.app.nv;


public final class Nv157SetPure {
    private Nv157SetPure() {}


    public static final float BASE = 0.85f;
    public static final int[] SIZES = {85, 100, 125, 150};

    public static final int SIZE_DEFAULT = 100;

    public static final float LEGACY_85_DENSITY = BASE * 85 / 100f;

    public static int sizeOrDefault(int pct) {
        for (int s : SIZES) if (s == pct) return pct;
        return SIZE_DEFAULT;
    }


    public static int actualPct(int pct) {
        switch (sizeOrDefault(pct)) {
            case 85: return 100;
            case 125: return 150;
            case 150: return 175;
            default: return 125;
        }
    }


    public static float density(int pct) {
        int a = actualPct(pct);
        if (a == 100) return BASE;
        return BASE * a / 100f;
    }


    public static int migrateOldSize(int oldPct) {
        switch (oldPct) {
            case 85: return 85;
            case 125: return 100;
            case 150: return 125;
            default: return 85;
        }
    }

    public static boolean migrateOldLegacy(int oldPct) { return oldPct == 85; }

    public static int sizeIndex(int pct) {
        int p = sizeOrDefault(pct);
        for (int i = 0; i < SIZES.length; i++) if (SIZES[i] == p) return i;
        return 1;
    }


    public static final int EFISIEN = 0, NETRAL = 1, TURBO = 2;
    public static final int MODE_DEFAULT = NETRAL;

    public static int modeOrDefault(int m) { return m == EFISIEN || m == TURBO ? m : NETRAL; }


    public static long frameDelay(int mode, long base) {
        if (base <= 0) return base;
        if (modeOrDefault(mode) == EFISIEN) return Math.max(base * 2, 66);
        return base;
    }


    public static long animMs(int mode, long base) {
        if (base <= 0) return base;
        return modeOrDefault(mode) == EFISIEN ? base / 2 : base;
    }


    public static int lookahead(int mode) {
        switch (modeOrDefault(mode)) {
            case EFISIEN: return 0;
            case TURBO: return 3;
            default: return 2;
        }
    }


    public static String img(int mode, String url, int px) {
        if (url == null) return null;
        int m = modeOrDefault(mode);
        if (m == NETRAL) return url;
        if (!(url.startsWith("http://") || url.startsWith("https://"))) return url;
        String u = url;
        java.util.regex.Matcher wh = java.util.regex.Pattern.compile("=w(\\d+)-h(\\d+)").matcher(u);
        if (wh.find()) {
            int w, h;
            try { w = Integer.parseInt(wh.group(1)); h = Integer.parseInt(wh.group(2)); } catch (NumberFormatException e) { return url; }
            int big = Math.max(w, h);
            int want = big;
            if (m == EFISIEN) want = Math.min(big, Math.max(px <= 0 ? 226 : px, 120));
            else if (m == TURBO) want = Math.max(big, 544);
            if (want != big && big > 0) {
                int nw = Math.max(1, Math.round(w * (want / (float) big)));
                int nh = Math.max(1, Math.round(h * (want / (float) big)));
                u = u.substring(0, wh.start()) + "=w" + nw + "-h" + nh + u.substring(wh.end());
            }
            return u;
        }
        if (u.contains("i.ytimg.com/vi/")) {
            if (m == EFISIEN && px > 0 && px <= 320) u = u.replaceFirst("/(hqdefault|sddefault|maxresdefault)\\.jpg", "/mqdefault.jpg");
            else if (m == TURBO) u = u.replaceFirst("/(default|mqdefault)\\.jpg", "/hqdefault.jpg");
        }
        return u;
    }


    public static int pickMode(int mode, int[] w, int[] h, float[] hz, int curW, int curH) {
        int m = modeOrDefault(mode);
        if (m == NETRAL || w == null || h == null || hz == null) return -1;
        int best = -1;
        for (int i = 0; i < hz.length && i < w.length && i < h.length; i++) {
            if (w[i] != curW || h[i] != curH) continue;
            if (best < 0) { best = i; continue; }
            if (m == TURBO) { if (hz[i] > hz[best] + 0.01f) best = i; }
            else {
                boolean okI = hz[i] >= 59f, okB = hz[best] >= 59f;
                if (okI && !okB) best = i;
                else if (okI == okB && hz[i] < hz[best] - 0.01f) best = i;
            }
        }
        return best;
    }
}
