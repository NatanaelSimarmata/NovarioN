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

/** r6-yt (1.23 r6 item 3) — pure logic for the YouTube NovarioN Beranda filler + content-country resolution.
 *  No android.*; compiled on the desktop by qa157/yt/run.sh against json.jar with the real Nv140Yt/Nv140CoreJson/Nv140CoreParse.
 *
 *  Research 2026-12-12 (qa157/yt/*.json, anonymous WEB client): FEtrending answers HTTP 400 (YouTube removed the Trending page
 *  in 2025), FEexplore / FEpodcasts_destination 400 too. What works per country (context.gl wins over visitorData):
 *   - guide: "Jelajahi" entries per country (ID: Musik, Film & TV, Game; US/JP also Live, Podcasts)
 *   - destination pages UC4R8DWoMoI7CAwX8_LjQHig (Live), UCOpNcN46UbXVtpKMrmU4Abg (Gaming), UCYfdidRxbB8Qhf0Nx7ioOYw (News),
 *     UCEgdi0XIXXZ-qJOFPf4JSKw (Sports) — real video shelves for the requested gl
 *   - YouTube Music charts (WEB_REMIX FEmusic_charts + formData.selectedValues=[gl]): first carousel = video charts of that
 *     country: "Trending 20 <country>" (VLOLAK5uy_…) + "Video Musik Teratas Harian - <country>" (VLPL4fGSI1pDJn…); those playlists
 *     open with the normal WEB browse (playlistVideoRenderer). */
public final class Nv157YtPure {
    private Nv157YtPure() {}

    public static final String MUSIC_DEST = "UC-9-kyTW8ZkZNDHQJ6FgpwQ";
    public static final String LIVE_DEST = "UC4R8DWoMoI7CAwX8_LjQHig";
    public static final String GAMING_DEST = "UCOpNcN46UbXVtpKMrmU4Abg";
    public static final String NEWS_DEST = "UCYfdidRxbB8Qhf0Nx7ioOYw";
    public static final String SPORTS_DEST = "UCEgdi0XIXXZ-qJOFPf4JSKw";
    public static final String TOKEN = "nv157:";

    // ================================================================== country / language
    /** true = two ASCII letters (ISO 3166 alpha-2). "SYSTEM_DEFAULT", "", null, "419" -> false. */
    public static boolean cc(String s) {
        if (s == null || s.length() != 2) return false;
        for (int i = 0; i < 2; i++) { char ch = s.charAt(i); if (!((ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z'))) return false; }
        return true;
    }

    /** Content country for YouTube mode: the app setting (Pengaturan › Negara konten) when it is a country; "system default"
     *  (any non-country value) -> the device (system) locale's country; then the music client's gl; then fallback. Upper case. */
    public static String country(String pref, String deviceCountry, String appGl, String fallback) {
        if (cc(pref)) return pref.toUpperCase(Locale.ROOT);
        if (cc(deviceCountry)) return deviceCountry.toUpperCase(Locale.ROOT);
        if (cc(appGl)) return appGl.toUpperCase(Locale.ROOT);
        return cc(fallback) ? fallback.toUpperCase(Locale.ROOT) : "US";
    }

    /** hl for YouTube: app language code (NvCtx.hl(): id/en/fr/hu/ja/zh-TW) — only sane BCP-47-ish codes, else "id". */
    public static String hl(String appHl) {
        if (appHl == null) return "id";
        String h = appHl.trim();
        if (h.length() < 2 || h.length() > 8) return "id";
        for (int i = 0; i < h.length(); i++) { char ch = h.charAt(i); if (!(Character.isLetter(ch) || ch == '-')) return "id"; }
        return h;
    }

    /** Minutes east of UTC for a raw offset in ms (InnerTube utcOffsetMinutes). */
    public static int utcMin(long offsetMs) { return (int) (offsetMs / 60000L); }

    // ================================================================== filler plan
    public static final int K_TREND = 1, K_POP = 2, K_DEST = 3;

    /** One filler section: a chart playlist (VL…) or a destination page (UC…). */
    public static final class Sec {
        public int kind; public String browseId, title, sub;
        public boolean own;   // title is our own fallback string (News/Sports not in the guide): the page's own title replaces it
        public Sec(int kind, String browseId, String title, String sub) { this.kind = kind; this.browseId = browseId; this.title = title; this.sub = sub; }
        public String toString() { return kind + ":" + browseId + ":" + title + (sub == null ? "" : " / " + sub); }
    }

    /** From a WEB_REMIX FEmusic_charts response: {trendingVL, trendingTitle, popularVL, popularTitle} (entries may be null).
     *  Trending = first VLOLAK5uy_ item of the first carousel that has one; popular = first VLPL item AFTER it in the same
     *  carousel (ID: Trending, Harian, 100; US: Live, Trending, Harian, 100 -> Harian in both), else the first VLPL item. */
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

    /** Category destinations: the country's guide "Jelajahi" entries that are destination channels (UC…), except Music
     *  (covered by the chart sections) — order as YouTube lists them; then News and Sports when the guide lacks them.
     *  Titles = YouTube's localized guide titles; News/Sports titles come from the caller (own strings) and are replaced by
     *  the page's own title when it loads. FEstorefront (Film & TV = paid movies) is left out: not playable here. */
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

    /** A guide entry is a YouTube destination (not a subscribed channel): a known destination id, or an entry with an icon
     *  and no channel thumbnail (logged-in guides list subscriptions as UC… entries WITH a thumbnail). */
    static boolean destEntry(Object e, String id) {
        if (LIVE_DEST.equals(id) || GAMING_DEST.equals(id) || NEWS_DEST.equals(id) || SPORTS_DEST.equals(id)) return true;
        if (!(e instanceof JSONObject) || ((JSONObject) e).has("thumbnail")) return false;
        String icon = str(e, "icon", "iconType");
        return icon != null && icon.length() > 0;
    }

    /** Whole filler plan in display order. */
    public static List<Sec> plan(String[] charts, List<Sec> dests, String trendTitle, String popTitle) {
        List<Sec> p = new ArrayList<Sec>();
        if (charts != null && charts[0] != null) p.add(new Sec(K_TREND, charts[0], trendTitle, charts[1]));
        if (charts != null && charts[2] != null) p.add(new Sec(K_POP, charts[2], popTitle, charts[3]));
        if (dests != null) p.addAll(dests);
        return p;
    }

    /** Page title of a destination page (pageHeaderRenderer.pageTitle / view model title), else null. */
    public static String pageTitle(JSONObject root) {
        if (root == null) return null;
        String t = str(root, "header", "pageHeaderRenderer", "pageTitle");
        if (t == null) t = text(get(root, "header", "pageHeaderRenderer", "content", "pageHeaderViewModel", "title", "dynamicTextViewModel", "text"));
        return t == null || t.trim().length() == 0 ? null : t.trim();
    }

    /** Videos of a section page: normal (incl. live) videos first, then Shorts (shown by the list as one Shorts shelf).
     *  Upcoming premieres and ids already shown in an earlier section are skipped. */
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

    /** Section title shown: guide titles stay; own fallback titles are replaced by the page's own title when it has one. */
    public static String secTitle(Sec s, JSONObject page) {
        if (s == null) return null;
        if (s.kind == K_DEST && s.own) { String t = pageTitle(page); if (t != null) return t; }
        return s.title;
    }

    /** YouTube's feedNudge note "title\nsubtitle" -> {title, subtitle}. */
    public static String[] splitNote(String note) {
        if (note == null) return new String[]{null, null};
        int i = note.indexOf('\n');
        return i < 0 ? new String[]{note, null} : new String[]{note.substring(0, i), note.substring(i + 1)};
    }

    /** Header row model (Video with nvHead set; id stays null so nothing else treats it as a video). */
    public static Video head(String kind, String title, String sub) {
        Video v = new Video();
        v.nvHead = kind; v.title = title; v.channel = sub;
        return v;
    }

    // ================================================================== continuation tokens
    public static String token(int gen, int idx) { return TOKEN + gen + ":" + idx; }

    public static boolean mine(String cont) { return cont != null && cont.startsWith(TOKEN); }

    /** {gen, idx} or null. */
    public static int[] parse(String cont) {
        if (!mine(cont)) return null;
        String[] a = cont.substring(TOKEN.length()).split(":");
        if (a.length != 2) return null;
        try { return new int[]{Integer.parseInt(a[0]), Integer.parseInt(a[1])}; } catch (NumberFormatException e) { return null; }
    }

    /** First page = YouTube's message + first sections until at least minItems videos; the rest come as continuation. */
    public static final int FIRST_MIN = 8, MAX_LONG_CHART = 12, MAX_LONG_DEST = 8, MAX_SHORTS = 10;
}
