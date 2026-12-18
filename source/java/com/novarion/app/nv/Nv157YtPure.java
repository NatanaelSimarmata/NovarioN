package com.novarion.app.nv;

import com.novarion.app.nv.Nv140Yt.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

import static com.novarion.app.nv.Nv140CoreJson.*;


public final class Nv157YtPure {
    private Nv157YtPure() {}

    public static final String MUSIC_DEST = "UC-9-kyTW8ZkZNDHQJ6FgpwQ";
    public static final String LIVE_DEST = "UC4R8DWoMoI7CAwX8_LjQHig";
    public static final String GAMING_DEST = "UCOpNcN46UbXVtpKMrmU4Abg";
    public static final String NEWS_DEST = "UCYfdidRxbB8Qhf0Nx7ioOYw";
    public static final String SPORTS_DEST = "UCEgdi0XIXXZ-qJOFPf4JSKw";
    public static final String TOKEN = "nv157:";


    public static boolean cc(String s) {
        if (s == null || s.length() != 2) return false;
        for (int i = 0; i < 2; i++) { char ch = s.charAt(i); if (!((ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z'))) return false; }
        return true;
    }


    public static String country(String pref, String deviceCountry, String appGl, String fallback) {
        if (cc(pref)) return pref.toUpperCase(Locale.ROOT);
        if (cc(deviceCountry)) return deviceCountry.toUpperCase(Locale.ROOT);
        if (cc(appGl)) return appGl.toUpperCase(Locale.ROOT);
        return cc(fallback) ? fallback.toUpperCase(Locale.ROOT) : "US";
    }


    public static String hl(String appHl) {
        if (appHl == null) return "id";
        String h = appHl.trim();
        if (h.length() < 2 || h.length() > 8) return "id";
        for (int i = 0; i < h.length(); i++) { char ch = h.charAt(i); if (!(Character.isLetter(ch) || ch == '-')) return "id"; }
        return h;
    }


    public static int utcMin(long offsetMs) { return (int) (offsetMs / 60000L); }


    public static final int K_TREND = 1, K_POP = 2, K_DEST = 3;


    public static final class Sec {
        public int kind; public String browseId, title, sub;
        public boolean own;
        public Sec(int kind, String browseId, String title, String sub) { this.kind = kind; this.browseId = browseId; this.title = title; this.sub = sub; }
        public String toString() { return kind + ":" + browseId + ":" + title + (sub == null ? "" : " / " + sub); }
    }


    public static String[] charts(JSONObject root) {
        String[] r = new String[4];
        if (root == null) return r;
        List<Object> shelves = findAll(root, "musicCarouselShelfRenderer");
        for (Object sh : shelves) {
            List<Object> items = findAll(sh, "musicTwoRowItemRenderer");
            int trendAt = -1;
            for (int i = 0; i < items.size(); i++) {
                String b = str(items.get(i), "navigationEndpoint", "browseEndpoint", "browseId");
                if (b != null && b.startsWith("VLOLAK5uy_")) { trendAt = i; r[0] = b; r[1] = textAt(items.get(i), "title"); break; }
            }
            if (trendAt < 0) continue;
            for (int pass = 0; pass < 2 && r[2] == null; pass++)
                for (int i = pass == 0 ? trendAt + 1 : 0; i < items.size(); i++) {
                    String b = str(items.get(i), "navigationEndpoint", "browseEndpoint", "browseId");
                    if (b != null && b.startsWith("VLPL")) { r[2] = b; r[3] = textAt(items.get(i), "title"); break; }
                }
            break;
        }
        return r;
    }


    public static List<Sec> dests(JSONObject guide, String newsTitle, String sportsTitle) {
        List<Sec> out = new ArrayList<Sec>();
        Set<String> ids = new HashSet<String>();
        if (guide != null) for (Object e : findAll(guide, "guideEntryRenderer")) {
            String b = str(e, "navigationEndpoint", "browseEndpoint", "browseId");
            if (b == null || !b.startsWith("UC") || MUSIC_DEST.equals(b) || !destEntry(e, b) || !ids.add(b)) continue;
            String t = textAt(e, "formattedTitle");
            if (t == null) t = str(e, "accessibility", "accessibilityData", "label");
            if (t == null || t.trim().length() == 0) continue;
            out.add(new Sec(K_DEST, b, t.trim(), null));
        }
        if (!ids.contains(NEWS_DEST)) { Sec x = new Sec(K_DEST, NEWS_DEST, newsTitle, null); x.own = true; out.add(x); }
        if (!ids.contains(SPORTS_DEST)) { Sec x = new Sec(K_DEST, SPORTS_DEST, sportsTitle, null); x.own = true; out.add(x); }
        return out;
    }


    static boolean destEntry(Object e, String id) {
        if (LIVE_DEST.equals(id) || GAMING_DEST.equals(id) || NEWS_DEST.equals(id) || SPORTS_DEST.equals(id)) return true;
        if (!(e instanceof JSONObject) || ((JSONObject) e).has("thumbnail")) return false;
        String icon = str(e, "icon", "iconType");
        return icon != null && icon.length() > 0;
    }


    public static List<Sec> plan(String[] charts, List<Sec> dests, String trendTitle, String popTitle) {
        List<Sec> p = new ArrayList<Sec>();
        if (charts != null && charts[0] != null) p.add(new Sec(K_TREND, charts[0], trendTitle, charts[1]));
        if (charts != null && charts[2] != null) p.add(new Sec(K_POP, charts[2], popTitle, charts[3]));
        if (dests != null) p.addAll(dests);
        return p;
    }


    public static String pageTitle(JSONObject root) {
        if (root == null) return null;
        String t = str(root, "header", "pageHeaderRenderer", "pageTitle");
        if (t == null) t = text(get(root, "header", "pageHeaderRenderer", "content", "pageHeaderViewModel", "title", "dynamicTextViewModel", "text"));
        return t == null || t.trim().length() == 0 ? null : t.trim();
    }


    public static List<Video> pick(JSONObject root, int maxLong, int maxShorts, Set<String> seen) {
        List<Video> out = new ArrayList<Video>();
        if (root == null) return out;
        Page<Video> p = Nv140CoreParse.videos(Nv140CoreParse.selectedTab(root));
        List<Video> shorts = new ArrayList<Video>();
        int nl = 0;
        for (Video v : p.items) {
            if (v == null || v.id == null || v.upcoming) continue;
            if (seen != null && seen.contains(v.id)) continue;
            v.feedbackToken = null;
            if (v.shorts) { if (shorts.size() < maxShorts) shorts.add(v); }
            else if (nl < maxLong) { out.add(v); nl++; }
        }
        out.addAll(shorts);
        if (seen != null) for (Video v : out) seen.add(v.id);
        return out;
    }


    public static String secTitle(Sec s, JSONObject page) {
        if (s == null) return null;
        if (s.kind == K_DEST && s.own) { String t = pageTitle(page); if (t != null) return t; }
        return s.title;
    }


    public static String[] splitNote(String note) {
        if (note == null) return new String[]{null, null};
        int i = note.indexOf('\n');
        return i < 0 ? new String[]{note, null} : new String[]{note.substring(0, i), note.substring(i + 1)};
    }


    public static Video head(String kind, String title, String sub) {
        Video v = new Video();
        v.nvHead = kind; v.title = title; v.channel = sub;
        return v;
    }


    public static String token(int gen, int idx) { return TOKEN + gen + ":" + idx; }

    public static boolean mine(String cont) { return cont != null && cont.startsWith(TOKEN); }


    public static int[] parse(String cont) {
        if (!mine(cont)) return null;
        String[] a = cont.substring(TOKEN.length()).split(":");
        if (a.length != 2) return null;
        try { return new int[]{Integer.parseInt(a[0]), Integer.parseInt(a[1])}; } catch (NumberFormatException e) { return null; }
    }


    public static final int FIRST_MIN = 8, MAX_LONG_CHART = 12, MAX_LONG_DEST = 8, MAX_SHORTS = 10;
}
