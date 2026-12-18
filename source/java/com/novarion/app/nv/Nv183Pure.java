package com.novarion.app.nv;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * NovarioN 1.23 r27 pure logic (qa183). No Android classes. Public: cross-package rule.
 *  1 chat preview TRUE fullscreen geometry (real display px, immune to display-size %)
 *  2 downloader: cookie jar parsing (TikTok CDN 403 root cause), quality choice
 *    480/720/1080/2K = nearest at-or-below, honest actual-quality label
 *  3 DI expanded card bounds (window y clamp; expand animation target scale)
 */
public final class Nv183Pure {
    private Nv183Pure() {}

    // ============================================================ 1 preview
    /**
     * r26 bug: preview floated in the top quarter. AlertDialog.setView puts the custom
     * root inside its panel (wrap-content height), so MATCH_PARENT children measured to
     * the media's intrinsic size. r27 uses a plain Dialog + explicit root/window size in
     * REAL display pixels. Display-size scaling (85/100/125/150%) only changes density,
     * never widthPixels/heightPixels, so px geometry is identical at every setting.
     * Prefer the real size (includes cutout/nav area); fall back to metrics size.
     */
    public static int[] previewSize(int realW, int realH, int dmW, int dmH) {
        int w = realW > 0 ? realW : dmW;
        int h = realH > 0 ? realH : dmH;
        return new int[]{Math.max(1, w), Math.max(1, h)};
    }
    /** Media rect inside the fullscreen root: full width, centred vertically (FIT_CENTER). */
    public static int[] mediaRect(int rootW, int rootH, int mediaW, int mediaH) {
        if (rootW <= 0 || rootH <= 0) return new int[]{0, 0, Math.max(1, rootW), Math.max(1, rootH)};
        if (mediaW <= 0 || mediaH <= 0) return new int[]{0, 0, rootW, rootH};
        float s = Math.min((float) rootW / mediaW, (float) rootH / mediaH);
        int w = Math.max(1, Math.round(mediaW * s)), h = Math.max(1, Math.round(mediaH * s));
        return new int[]{(rootW - w) / 2, (rootH - h) / 2, w, h};
    }

    // ============================================================ 2 cookies
    /**
     * TikTok root cause (proven locally 2026-12-14): the page fetch sets tt_chain_token /
     * ttwid cookies; the CDN (v16-webapp-prime…) answers 403 without them, 206 with them.
     * r25/r26 discarded Set-Cookie and sent none on download -> HTTP 403 / import fail.
     * Parse one Set-Cookie header into {domain, name, value}; domain from the Domain
     * attribute (leading dot stripped, lowercased) else the request host.
     */
    public static String[] parseSetCookie(String header, String reqHost) {
        if (header == null) return null;
        String[] parts = header.split(";");
        if (parts.length == 0) return null;
        int eq = parts[0].indexOf('=');
        if (eq <= 0) return null;
        String name = parts[0].substring(0, eq).trim();
        String value = parts[0].substring(eq + 1).trim();
        if (name.length() == 0) return null;
        String domain = reqHost == null ? "" : reqHost.toLowerCase(Locale.ROOT);
        for (int i = 1; i < parts.length; i++) {
            String p = parts[i].trim();
            if (p.toLowerCase(Locale.ROOT).startsWith("domain=")) {
                domain = p.substring(7).trim().toLowerCase(Locale.ROOT);
                if (domain.startsWith(".")) domain = domain.substring(1);
            }
        }
        return new String[]{domain, name, value};
    }
    /** Send a cookie only to its own domain or a subdomain of it (never leak across sites). */
    public static boolean cookieMatches(String cookieDomain, String host) {
        if (cookieDomain == null || host == null || cookieDomain.length() == 0) return false;
        String h = host.toLowerCase(Locale.ROOT);
        return h.equals(cookieDomain) || h.endsWith("." + cookieDomain);
    }

    // ============================================================ 2 quality choice
    public static final int[] QUALITIES = {480, 720, 1080, 1440};
    public static String qualityLabel(int cap) { return cap >= 1440 ? "2K" : cap + "p"; }

    /** Effective resolution of a format: min(w,h), else "720p" in the label, else 0. */
    public static int fmtRes(Nv181Pure.Fmt f) {
        if (f == null) return 0;
        int r = Math.min(f.w, f.h);
        if (r > 0) return r;
        Matcher m = Pattern.compile("(\\d{3,4})p").matcher(f.label == null ? "" : f.label);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }
    /** Honest actual-quality text for UI/history; never claims the requested cap. */
    public static String actualLabel(Nv181Pure.Fmt f) {
        int r = fmtRes(f);
        return r > 0 ? qualityLabel(r >= 1440 ? 1440 : r) : "kualitas asli";
    }
    /**
     * Pick for a quality cap: muxed no-watermark video preferred; highest resolution at
     * or below the cap; if every known resolution is above the cap, the lowest above
     * (labelled honestly by actualLabel); unknown-resolution formats are the last resort.
     * cap <= 0 = best available. Returns null when no video format exists.
     */
    public static Nv181Pure.Fmt pickForQuality(List<Nv181Pure.Fmt> formats, int cap) {
        Nv181Pure.Fmt bestBelow = null, bestAbove = null, unknown = null;
        for (Nv181Pure.Fmt f : formats) {
            if (!"video".equals(f.kind) && !"videoOnly".equals(f.kind)) continue;
            int r = fmtRes(f);
            if (r == 0) { if (unknown == null || better(f, unknown)) unknown = f; continue; }
            if (cap <= 0 || r <= cap) { if (bestBelow == null || betterRes(f, bestBelow)) bestBelow = f; }
            else if (bestAbove == null || r < fmtRes(bestAbove)
                    || (r == fmtRes(bestAbove) && better(f, bestAbove))) bestAbove = f;
        }
        if (bestBelow != null) return bestBelow;
        if (bestAbove != null) return bestAbove;
        return unknown;
    }
    static boolean better(Nv181Pure.Fmt a, Nv181Pure.Fmt b) {
        int sa = ("video".equals(a.kind) ? 2 : 0) + (a.noWm ? 1 : 0);
        int sb = ("video".equals(b.kind) ? 2 : 0) + (b.noWm ? 1 : 0);
        return sa > sb || (sa == sb && a.br > b.br);
    }
    static boolean betterRes(Nv181Pure.Fmt a, Nv181Pure.Fmt b) {
        int ra = fmtRes(a), rb = fmtRes(b);
        if (ra != rb) return ra > rb;
        return better(a, b);
    }
    /** Best audio format (direct audio track), or null -> caller extracts from video. */
    public static Nv181Pure.Fmt pickAudio(List<Nv181Pure.Fmt> formats) {
        Nv181Pure.Fmt best = null;
        for (Nv181Pure.Fmt f : formats)
            if ("audio".equals(f.kind) && (best == null || f.br > best.br)) best = f;
        return best;
    }

    // ============================================================ 5 Vinyl lyrics
    /**
     * r27 task 5: Vinyl lyrics were covered by the disc/progress arc (panel overlapped
     * the disc and was clipped by its circle; previous lines hid under it). The panel
     * now sits FULLY below the arc: panelTop >= arc radius + margin (arc centre is the
     * top-left corner, so its lowest point is ra at x=0), achieved by capping the disc
     * radius while lyrics are open. All sizes are px derived from dp at draw time, so
     * every display-size % keeps the same clearance.
     */
    public static float lyricsPanelTop(float panelBottom, float screenH, float minH, float maxH) {
        return lyricsPanelTop(panelBottom, screenH, minH, maxH, 0f);
    }
    /** minTop = lowest allowed panel top (arc of the minimum disc + margin); panel shrinks, never overlaps. */
    public static float lyricsPanelTop(float panelBottom, float screenH, float minH, float maxH, float minTop) {
        float h = Math.max(minH, Math.min(maxH, screenH * 0.36f));
        return Math.max(Math.max(0f, minTop), panelBottom - h);
    }
    /** Disc radius cap so arc radius (1.075R) + margin stays above panelTop. */
    public static float discCapBelowArc(float panelTop, float margin) {
        return Math.max(0f, (panelTop - Math.max(0f, margin)) / 1.075f);
    }
    /** Arc circle y at x (centre 0,0). */
    public static float arcYAt(float x, float ra) {
        float d = ra * ra - x * x;
        return d <= 0f ? 0f : (float) Math.sqrt(d);
    }
    /** Quick-lyrics block top: below the arc at the block's left edge, keeping minH. */
    public static float quickLyricsTop(float top0, float leftX, float ra, float margin,
                                       float bottom, float minH) {
        float need = arcYAt(leftX, ra) + Math.max(0f, margin);
        float top = Math.max(top0, need);
        return Math.min(top, Math.max(top0, bottom - Math.max(0f, minH)));
    }

    // ============================================================ 3 DI bounds
    /**
     * r25/r26 bug: expanded card clipped in landscape (follow OFF, float/side/merged).
     * shape() shrank the card (scale sc) and sized the window to the shrunk card, but
     * setExpanded then animated scaleX/scaleY to 1.0, so the full-size card overflowed
     * its shrunk window. The animation must end at the shrink scale, not 1.
     */
    public static float expandTargetScale(boolean expanded, boolean landscape, float shrink) {
        if (!expanded || !landscape) return 1f;
        if (shrink <= 0f || shrink > 1f || Float.isNaN(shrink)) return 1f;
        return shrink;
    }
    /** Expanded window top clamped so the whole card stays inside the screen. */
    public static int clampWinY(int y, int winH, int screenH, int margin) {
        int hi = Math.max(0, screenH - Math.max(1, winH) - Math.max(0, margin));
        return Math.max(0, Math.min(y, hi));
    }
    public static int clampWinX(int x, int winW, int screenW, int margin) {
        int hi = Math.max(0, screenW - Math.max(1, winW) - Math.max(0, margin));
        return Math.max(0, Math.min(x, hi));
    }
}
