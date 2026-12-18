package com.novarion.app.nv;

import java.util.Locale;

/** NovarioN 1.23 r24 pure logic (qa180). Public: cross-package safety rule. */
public final class Nv180Pure {
    private Nv180Pure() {}

    // Task 1: portrait-lock window. r23 swapped window w/h (ph x pw) so the pill was
    // measured into a ph-wide window and squeezed/clipped invisible in landscape.
    // r24: window keeps the pill's own pw x ph; only the view rotates +-90 around its
    // centre. Window centre sits ph/2 from the camera short edge, vertically centred.
    // rotation 3 (ROTATION_270) = camera edge RIGHT, else LEFT.
    // Returns {x, y, viewRotationDeg} for gravity TOP|LEFT.
    public static int[] portraitLockWindow(int rotation, int pw, int ph, int screenW, int screenH) {
        boolean right = rotation == 3;
        int cx = right ? screenW - ph / 2 : ph / 2;
        int cy = screenH / 2;
        return new int[]{cx - pw / 2, cy - ph / 2, right ? 90 : -90};
    }
    /** Rotated bounds must stay on screen: width ph, height pw, flush to camera edge. */
    public static boolean lockOnScreen(int rotation, int pw, int ph, int screenW, int screenH) {
        int[] w = portraitLockWindow(rotation, pw, ph, screenW, screenH);
        int cx = w[0] + pw / 2, cy = w[1] + ph / 2;
        return cx - ph / 2 >= 0 && cx + ph / 2 <= screenW && cy - pw / 2 >= 0 && cy + pw / 2 <= screenH;
    }

    // Task 4: share sheet bottom padding = nav inset + breathing room (never cut off).
    public static int shareBottomPad(int navInsetPx, int basePx) {
        return Math.max(basePx, Math.max(0, navInsetPx) + basePx);
    }
    // Task 5: sleep timer custom minutes clamp 1..720; 0 = off / end of song handled separately.
    public static int sleepCustomMin(int min) { return min <= 0 ? 0 : Math.min(720, min); }
    public static boolean sleepEndOfSong(int min) { return min < 0; }

    // Task 6: live theme motion (visible but calm): zoom 1.06..1.20, pan fractions.
    public static float liveZoom(float phase) {
        return 1.13f + 0.07f * (float) Math.sin(phase * 2 * Math.PI);
    }
    public static float livePanX(float phase) { return (float) Math.sin(phase * 2 * Math.PI) * 0.35f; }
    public static float livePanY(float phase) { return (float) Math.cos(phase * 2 * Math.PI) * 0.25f; }

    // Task 7: chat bubble fixed widths (dp) so interaction/reaction never squashes.
    public static int chatBubbleDp(String kind, boolean song, int screenDp) {
        int cap = Math.max(200, (int) (screenDp * 0.78f));
        if ("img".equals(kind) || "vid".equals(kind) || "vidprev".equals(kind)) return Math.min(228, cap);
        if (song) return Math.min(276, cap);
        if ("voice".equals(kind)) return Math.min(248, cap);
        if ("loc".equals(kind)) return Math.min(248, cap);
        return cap; // text: max width only, wraps
    }
    /** Media height from real aspect inside maxW x maxH, exact ratio (no squash). */
    public static int[] mediaSize(int w, int h, int maxW, int maxH) {
        if (w <= 0 || h <= 0) return new int[]{maxW, Math.round(maxW * 0.75f)};
        float s = Math.min((float) maxW / w, (float) maxH / h);
        return new int[]{Math.max(1, Math.round(w * s)), Math.max(1, Math.round(h * s))};
    }

    // Task 8: Galeri Template import link classification.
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
    /** Vertical sources default 9:16 slots; YouTube 16:9 unless shorts. */
    public static boolean importVertical(String url) {
        String s = importSource(url);
        if ("YouTube".equals(s)) return url != null && url.toLowerCase(Locale.ROOT).contains("/shorts/");
        return !"".equals(s);
    }
    public static long importDurMs(long durMs) {
        if (durMs <= 0) return 15000L;
        return Math.max(3000L, Math.min(300000L, durMs));   // 297: impor = satu bagian lagu, maks 5 menit (dulu 3)
    }
    public static String importTitle(String title, String source) {
        String t = title == null ? "" : title.replaceAll("\\s+", " ").trim();
        if (t.length() > 60) t = t.substring(0, 60).trim();
        return t.length() == 0 ? ("Template " + (source == null || source.length() == 0 ? "Import" : source)) : t;
    }
    /** Parts for an imported template: 3 replaceable song/media slots splitting duration. */
    public static long[] importParts(long durMs) {
        long d = importDurMs(durMs);
        long a = d / 3, b = d / 3;
        return new long[]{a, b, d - a - b};
    }
}
