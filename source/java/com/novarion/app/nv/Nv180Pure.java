package com.novarion.app.nv;

import java.util.Locale;


public final class Nv180Pure {
    private Nv180Pure() {}


    public static int[] portraitLockWindow(int rotation, int pw, int ph, int screenW, int screenH) {
        boolean right = rotation == 3;
        int cx = right ? screenW - ph / 2 : ph / 2;
        int cy = screenH / 2;
        return new int[]{cx - pw / 2, cy - ph / 2, right ? 90 : -90};
    }

    public static boolean lockOnScreen(int rotation, int pw, int ph, int screenW, int screenH) {
        int[] w = portraitLockWindow(rotation, pw, ph, screenW, screenH);
        int cx = w[0] + pw / 2, cy = w[1] + ph / 2;
        return cx - ph / 2 >= 0 && cx + ph / 2 <= screenW && cy - pw / 2 >= 0 && cy + pw / 2 <= screenH;
    }


    public static int shareBottomPad(int navInsetPx, int basePx) {
        return Math.max(basePx, Math.max(0, navInsetPx) + basePx);
    }

    public static int sleepCustomMin(int min) { return min <= 0 ? 0 : Math.min(720, min); }
    public static boolean sleepEndOfSong(int min) { return min < 0; }


    public static float liveZoom(float phase) {
        return 1.13f + 0.07f * (float) Math.sin(phase * 2 * Math.PI);
    }
    public static float livePanX(float phase) { return (float) Math.sin(phase * 2 * Math.PI) * 0.35f; }
    public static float livePanY(float phase) { return (float) Math.cos(phase * 2 * Math.PI) * 0.25f; }


    public static int chatBubbleDp(String kind, boolean song, int screenDp) {
        int cap = Math.max(200, (int) (screenDp * 0.78f));
        if ("img".equals(kind) || "vid".equals(kind) || "vidprev".equals(kind)) return Math.min(228, cap);
        if (song) return Math.min(276, cap);
        if ("voice".equals(kind)) return Math.min(248, cap);
        if ("loc".equals(kind)) return Math.min(248, cap);
        return cap;
    }

    public static int[] mediaSize(int w, int h, int maxW, int maxH) {
        if (w <= 0 || h <= 0) return new int[]{maxW, Math.round(maxW * 0.75f)};
        float s = Math.min((float) maxW / w, (float) maxH / h);
        return new int[]{Math.max(1, Math.round(w * s)), Math.max(1, Math.round(h * s))};
    }


    public static String importSource(String url) {
        if (url == null) return "";
        String u = url.trim().toLowerCase(Locale.ROOT);
        if (!(u.startsWith("http://") || u.startsWith("https://"))) return "";
        if (u.contains("capcut")) return "CapCut";
        if (u.contains("alight") || u.contains("alightmotion")) return "Alight Motion";
        if (u.contains("tiktok")) return "TikTok";
        if (u.contains("youtube") || u.contains("youtu.be")) return "YouTube";
        if (u.contains("templateviral")) return "TemplateViral";
        return "Link";
    }
    public static boolean importUrlOk(String url) { return importSource(url).length() > 0; }

    public static boolean importVertical(String url) {
        String s = importSource(url);
        if ("YouTube".equals(s)) return url != null && url.toLowerCase(Locale.ROOT).contains("/shorts/");
        return !"".equals(s);
    }
    public static long importDurMs(long durMs) {
        if (durMs <= 0) return 15000L;
        return Math.max(3000L, Math.min(300000L, durMs));
    }
    public static String importTitle(String title, String source) {
        String t = title == null ? "" : title.replaceAll("\\s+", " ").trim();
        if (t.length() > 60) t = t.substring(0, 60).trim();
        return t.length() == 0 ? ("Template " + (source == null || source.length() == 0 ? "Import" : source)) : t;
    }

    public static long[] importParts(long durMs) {
        long d = importDurMs(durMs);
        long a = d / 3, b = d / 3;
        return new long[]{a, b, d - a - b};
    }
}
