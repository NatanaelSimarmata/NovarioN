package com.novarion.app.nv;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public final class Nv183Pure {
    private Nv183Pure() {}


    public static int[] previewSize(int realW, int realH, int dmW, int dmH) {
        int w = realW > 0 ? realW : dmW;
        int h = realH > 0 ? realH : dmH;
        return new int[]{Math.max(1, w), Math.max(1, h)};
    }

    public static int[] mediaRect(int rootW, int rootH, int mediaW, int mediaH) {
        if (rootW <= 0 || rootH <= 0) return new int[]{0, 0, Math.max(1, rootW), Math.max(1, rootH)};
        if (mediaW <= 0 || mediaH <= 0) return new int[]{0, 0, rootW, rootH};
        float s = Math.min((float) rootW / mediaW, (float) rootH / mediaH);
        int w = Math.max(1, Math.round(mediaW * s)), h = Math.max(1, Math.round(mediaH * s));
        return new int[]{(rootW - w) / 2, (rootH - h) / 2, w, h};
    }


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

    public static boolean cookieMatches(String cookieDomain, String host) {
        if (cookieDomain == null || host == null || cookieDomain.length() == 0) return false;
        String h = host.toLowerCase(Locale.ROOT);
        return h.equals(cookieDomain) || h.endsWith("." + cookieDomain);
    }


    public static final int[] QUALITIES = {480, 720, 1080, 1440};
    public static String qualityLabel(int cap) { return cap >= 1440 ? "2K" : cap + "p"; }


    public static int fmtRes(Nv181Pure.Fmt f) {
        if (f == null) return 0;
        int r = Math.min(f.w, f.h);
        if (r > 0) return r;
        Matcher m = Pattern.compile("(\\d{3,4})p").matcher(f.label == null ? "" : f.label);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    public static String actualLabel(Nv181Pure.Fmt f) {
        int r = fmtRes(f);
        return r > 0 ? qualityLabel(r >= 1440 ? 1440 : r) : "kualitas asli";
    }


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

    public static Nv181Pure.Fmt pickAudio(List<Nv181Pure.Fmt> formats) {
        Nv181Pure.Fmt best = null;
        for (Nv181Pure.Fmt f : formats)
            if ("audio".equals(f.kind) && (best == null || f.br > best.br)) best = f;
        return best;
    }


    public static float lyricsPanelTop(float panelBottom, float screenH, float minH, float maxH) {
        return lyricsPanelTop(panelBottom, screenH, minH, maxH, 0f);
    }

    public static float lyricsPanelTop(float panelBottom, float screenH, float minH, float maxH, float minTop) {
        float h = Math.max(minH, Math.min(maxH, screenH * 0.36f));
        return Math.max(Math.max(0f, minTop), panelBottom - h);
    }

    public static float discCapBelowArc(float panelTop, float margin) {
        return Math.max(0f, (panelTop - Math.max(0f, margin)) / 1.075f);
    }

    public static float arcYAt(float x, float ra) {
        float d = ra * ra - x * x;
        return d <= 0f ? 0f : (float) Math.sqrt(d);
    }

    public static float quickLyricsTop(float top0, float leftX, float ra, float margin,
                                       float bottom, float minH) {
        float need = arcYAt(leftX, ra) + Math.max(0f, margin);
        float top = Math.max(top0, need);
        return Math.min(top, Math.max(top0, bottom - Math.max(0f, minH)));
    }


    public static float expandTargetScale(boolean expanded, boolean landscape, float shrink) {
        if (!expanded || !landscape) return 1f;
        if (shrink <= 0f || shrink > 1f || Float.isNaN(shrink)) return 1f;
        return shrink;
    }

    public static int clampWinY(int y, int winH, int screenH, int margin) {
        int hi = Math.max(0, screenH - Math.max(1, winH) - Math.max(0, margin));
        return Math.max(0, Math.min(y, hi));
    }
    public static int clampWinX(int x, int winW, int screenW, int margin) {
        int hi = Math.max(0, screenW - Math.max(1, winW) - Math.max(0, margin));
        return Math.max(0, Math.min(x, hi));
    }
}
