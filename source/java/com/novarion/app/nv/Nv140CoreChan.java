package com.novarion.app.nv;

import com.novarion.app.nv.Nv140Yt.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

import static com.novarion.app.nv.Nv140CoreJson.*;

/**
 * 1.04 vc41 worker "chan": InnerTube WEB channel browse + parse (pure Java + org.json, no Android; also runs in the
 * desktop harness qa141/chan). Header (pageHeaderViewModel AND old c4TabbedHeaderRenderer), tabs from tabRenderer
 * endpoints (only the tabs the channel really has), sort chips (chipBarViewModel / feedFilterChipBar), Beranda
 * shelves, Video / Shorts / Live / Playlist / Postingan / Toko items, about sheet (aboutChannelViewModel), Gabung
 * (sponsor button) and the signed-in notification options. Ad / promo / merch-as-ad subtrees are never entered
 * (Nv140CoreJson.isAd); products are only read in the Toko tab. Transport is abstract (Tx) so the app uses
 * Nv140YtApi.call (signed-in cookie) and the harness uses Nv140CoreHttp.post directly. Never throws.
 */
public final class Nv140CoreChan {
    private Nv140CoreChan() {}

    // ================================================================== models (chan-private)
    /** Non-video row: kind = playlist | post | product | collection | channel. */
    public static final class Item {
        public String kind, id, title, sub, sub2, thumb, url, count;
        public String author, authorThumb, likes, published;
        public List<String> images = new ArrayList<String>();
        public List<String> poll = new ArrayList<String>();
        public Video video;              // post with a video attachment
    }
    /** Beranda shelf: title + horizontal items (Video / Item). */
    public static final class Shelf {
        public String title; public boolean shorts;
        public List<Object> items = new ArrayList<Object>();
    }
    public static final class Chip { public String title, cont; public boolean selected; }
    public static final class NotifOpt { public String label, params, icon; public boolean selected; }
    /** Channel + chan-only extras. */
    public static final class Info {
        public Channel ch;
        public String aboutCont;         // continuation for the about sheet (null = use what the header has)
        public String url;               // https://www.youtube.com/@handle
        public String linkUrl;           // first header link (attribution)
        public String searchParams;      // channel search tab params (null = no search)
        public String aboutVideos;       // "6.371 video" (exact, from about)
        public boolean aboutLoaded;
        public List<NotifOpt> notif = new ArrayList<NotifOpt>();
        public String notifIcon;         // current bell state icon name if known
        public transient JSONObject first; // first browse response (selected tab = Beranda / default), dropped after use
        public String firstKey;          // key of the selected tab in `first`
    }
    /** A page of tab rows: Video, Item or Shelf. */
    public static final class ChPage {
        public List<Object> items = new ArrayList<Object>();
        public String cont;
        public List<Chip> chips;
    }

    /** Transport. call() returns JSON (HTTP 2xx) or throws TxErr(code, message). */
    public interface Tx { JSONObject call(String ep, JSONObject body) throws TxErr; }
    public static final class TxErr extends Exception {
        public final String code;
        public TxErr(String code, String msg) { super(msg); this.code = code; }
    }

    /** Nova's tab order; only these keys are ever shown. */
    public static final String[] ORDER = {"home", "videos", "shorts", "live", "playlists", "posts", "store"};

    // ================================================================== calls
    public static Res<Info> info(Tx tx, String id) {
        try {
            if (id == null || id.length() == 0) return Res.err("parse", null);
            if (!id.startsWith("UC") && !id.startsWith("FE")) {     // @handle / vanity -> UC id
                String u = id.startsWith("http") ? id : "https://www.youtube.com/" + (id.startsWith("@") ? id : "@" + id);
                JSONObject r = tx.call("navigation/resolve_url", new JSONObject().put("url", u));
                String b = str(r, "endpoint", "browseEndpoint", "browseId");
                if (b != null) id = b;
            }
            JSONObject root = tx.call("browse", new JSONObject().put("browseId", id));
            Info in = header(root, id);
            in.first = root;
            in.firstKey = selectedKey(root);
            return Res.ok(in);
        } catch (TxErr e) { return Res.err(e.code, e.getMessage()); }
        catch (Throwable t) { return Res.err("parse", null); }
    }

    /** First page (cont == null) or next page of a tab. key "search" uses Info.searchParams + query. */
    public static Res<ChPage> tab(Tx tx, Info in, String key, String cont, String query) {
        try {
            if (cont != null) {
                JSONObject r = tx.call("browse", new JSONObject().put("continuation", unq(cont)));
                return Res.ok(parseCont(key, r));
            }
            if (in.first != null && key.equals(in.firstKey) && query == null) {   // already loaded with the header
                JSONObject r = in.first; in.first = null;
                return Res.ok(parseFirst(key, r));
            }
            String params = null;
            if ("search".equals(key)) params = in.searchParams;
            else for (Tab t : in.ch.tabs) if (key.equals(t.key)) params = t.params;
            if (params == null && !"home".equals(key)) return Res.err("parse", null);
            JSONObject b = new JSONObject().put("browseId", in.ch.id);
            if (params != null) b.put("params", unq(params));
            if (query != null) b.put("query", query);
            JSONObject r = tx.call("browse", b);
            return Res.ok(parseFirst(key, r));
        } catch (TxErr e) { return Res.err(e.code, e.getMessage()); }
        catch (Throwable t) { return Res.err("parse", null); }
    }

    /** About sheet: fills description, links, joinDate, totalViews, country, subs, videos. */
    public static Res<Info> about(Tx tx, Info in) {
        try {
            if (in.aboutCont != null && !in.aboutLoaded) {
                JSONObject r = tx.call("browse", new JSONObject().put("continuation", unq(in.aboutCont)));
                parseAbout(r, in);
            }
            in.aboutLoaded = true;
            return Res.ok(in);
        } catch (TxErr e) { return Res.err(e.code, e.getMessage()); }
        catch (Throwable t) { return Res.err("parse", null); }
    }

    /** Notification bell option (signed in): notification/modify_channel_preference. */
    public static Res<Boolean> notif(Tx tx, String params) {
        try {
            JSONObject r = tx.call("notification/modify_channel_preference", new JSONObject().put("params", unq(params)));
            return Res.ok(r != null);
        } catch (TxErr e) { return Res.err(e.code, e.getMessage()); }
        catch (Throwable t) { return Res.err("parse", null); }
    }

    // ================================================================== header
    public static Info header(JSONObject root, String id) {
        Info in = new Info();
        Channel c = Nv140CoreParse.channel(root, id);
        in.ch = c;
        if (c.id == null) c.id = id;
        JSONObject h = root == null ? null : root.optJSONObject("header");
        JSONObject ph = findObj(h, "pageHeaderViewModel");
        if (ph != null) {
            JSONObject dt = findObj(ph.opt("title"), "dynamicTextViewModel");
            String lab = str(dt, "rendererContext", "accessibilityContext", "label");
            if (lab != null && (lab.contains("Terverifikasi") || lab.toLowerCase().contains("verified"))) c.verified = true;
            for (Object ar : findAll(get(dt, "text", "attachmentRuns"), "imageName")) {
                String n = String.valueOf(ar);
                if (n.contains("CHECK_CIRCLE") || n.contains("VERIFIED") || n.contains("OFFICIAL_ARTIST")) c.verified = true;
            }
            JSONArray rows = arr(findObj(ph.opt("metadata"), "contentMetadataViewModel"), "metadataRows");
            if (rows != null) for (int i = 0; i < rows.length(); i++) {
                JSONArray parts = arr(rows.opt(i), "metadataParts");
                if (parts == null) continue;
                for (int k = 0; k < parts.length(); k++) {
                    String t = clean(textAt(parts.opt(k), "text"));
                    String al = str(parts.opt(k), "accessibilityLabel");
                    if (t == null) continue;
                    String l = t.toLowerCase();
                    if (t.startsWith("@")) { if (c.handle == null) c.handle = t; }
                    else if (l.contains("subscriber") || (al != null && al.toLowerCase().contains("subscriber"))) { if (c.subs == null) c.subs = t; }
                    else if (l.contains("video") && c.videoCount == null) c.videoCount = t;
                }
            }
            JSONObject dp = findObj(ph.opt("description"), "descriptionPreviewViewModel");
            if (dp != null) {
                String d = textAt(dp, "description");
                if (d != null && d.trim().length() > 0) c.description = d.trim();
                in.aboutCont = firstToken(dp);
            }
            JSONObject at = findObj(ph.opt("attribution"), "attributionViewModel");
            if (at != null) {
                String a = textAt(at, "text"), s = textAt(at, "suffix");
                a = a == null ? null : a.trim();
                if (a != null && a.length() > 0) c.linkSummary = s == null || s.trim().length() == 0 ? a : a + " " + s.trim();
                JSONObject ue = findObj(get(at, "text"), "urlEndpoint");
                if (ue != null) in.linkUrl = realUrl(ue.optString("url", null));
                if (in.aboutCont == null) in.aboutCont = firstToken(at.opt("suffix"));
            }
            for (Object b : findAll(ph.opt("actions"), "buttonViewModel")) if (isJoin(b)) c.hasMembership = true;
        }
        JSONObject c4 = findObj(h, "c4TabbedHeaderRenderer");
        if (c4 != null) {
            if (c.videoCount == null) c.videoCount = clean(textAt(c4, "videosCountText"));
            if (c.subs != null) c.subs = clean(c.subs);
            JSONArray badges = c4.optJSONArray("badges");
            if (badges != null) for (int i = 0; i < badges.length(); i++) {
                String st = str(badges.opt(i), "metadataBadgeRenderer", "style");
                if (st != null && (st.contains("VERIFIED"))) c.verified = true;
            }
            if (c4.has("sponsorButton")) c.hasMembership = true;
            JSONObject tg = findObj(c4.opt("tagline"), "channelTaglineRenderer");
            if (tg != null) {
                if (c.description == null) c.description = str(tg, "content");
                if (in.aboutCont == null) in.aboutCont = firstToken(tg.opt("moreEndpoint"));
            }
            JSONObject hl = findObj(c4.opt("headerLinks"), "channelHeaderLinksViewModel");
            if (hl != null && c.linkSummary == null) {
                String a = textAt(hl, "firstLink"), m = textAt(hl, "more");
                if (a != null) c.linkSummary = m == null ? a.trim() : a.trim() + " " + m.trim();
                JSONObject ue = findObj(hl.opt("firstLink"), "urlEndpoint");
                if (ue != null) in.linkUrl = realUrl(ue.optString("url", null));
                if (in.aboutCont == null) in.aboutCont = firstToken(hl.opt("more"));
            }
        }
        if (c.subs != null) c.subs = clean(c.subs);
        if (findObj(h, "sponsorButtonRenderer") != null) c.hasMembership = true;
        parseNotif(h, in);
        // canonical url + tabs
        String base = null;
        JSONObject md = obj(root, "metadata", "channelMetadataRenderer");
        if (md != null) {
            String v = md.optString("vanityChannelUrl", null);
            if (v != null && v.contains("/@")) base = v.substring(v.indexOf("/@"));
        }
        JSONArray tabs = arr(root, "contents", "twoColumnBrowseResultsRenderer", "tabs");
        List<Tab> found = new ArrayList<Tab>();
        if (tabs != null) for (int i = 0; i < tabs.length(); i++) {
            JSONObject tr = obj(tabs.opt(i), "tabRenderer");
            JSONObject ex = obj(tabs.opt(i), "expandableTabRenderer");
            JSONObject t = tr != null ? tr : ex;
            if (t == null) continue;
            String url = str(t, "endpoint", "commandMetadata", "webCommandMetadata", "url");
            String params = str(t, "endpoint", "browseEndpoint", "params");
            if (base == null) { String cb = str(t, "endpoint", "browseEndpoint", "canonicalBaseUrl"); if (cb != null && cb.startsWith("/@")) base = cb; }
            String key = keyOf(url);
            if (ex != null || "search".equals(key)) { in.searchParams = params; continue; }
            if (key == null) continue;
            Tab tb = new Tab(); tb.key = key; tb.title = t.optString("title", null); tb.params = params;
            boolean dup = false; for (Tab o : found) if (o.key.equals(key)) dup = true;
            if (!dup) found.add(tb);
        }
        for (String k : ORDER) for (Tab t : found) if (t.key.equals(k)) c.tabs.add(t);
        if (base == null && c.handle != null && c.handle.startsWith("@")) base = "/" + c.handle;
        in.url = base != null ? "https://www.youtube.com" + base : "https://www.youtube.com/channel/" + c.id;
        if (c.hasMembership) c.joinUrl = c.id != null && c.id.startsWith("UC") ? "https://www.youtube.com/channel/" + c.id + "/join" : in.url + "/join";
        return in;
    }

    static boolean isJoin(Object b) {
        if (!(b instanceof JSONObject)) return false;
        JSONObject j = (JSONObject) b;
        String ic = j.optString("iconName", ""), aid = j.optString("accessibilityId", ""), tid = j.optString("targetId", "");
        return ic.contains("SPONSORSHIP") || aid.contains("sponsor") || tid.contains("sponsorships");
    }

    /** Signed-in bell options (Semua / Dipersonalisasi / Tidak ada): any menu item carrying a modify-preference endpoint. */
    static void parseNotif(JSONObject h, Info in) {
        if (h == null) return;
        Set<String> seen = new HashSet<String>();
        for (Object o : findAll(h, "menuServiceItemRenderer")) {
            JSONObject e = findObj(o, "modifyChannelNotificationPreferenceEndpoint");
            if (e == null) continue;
            NotifOpt n = new NotifOpt();
            n.label = textAt(o, "text"); n.params = e.optString("params", null); n.icon = str(o, "icon", "iconType");
            n.selected = ((JSONObject) o).optBoolean("isSelected", false);
            if (n.label != null && n.params != null && seen.add(n.label)) in.notif.add(n);
        }
        for (Object o : findAll(h, "listItemViewModel")) {
            JSONObject e = findObj(o, "modifyChannelNotificationPreferenceEndpoint");
            if (e == null) continue;
            NotifOpt n = new NotifOpt();
            n.label = textAt(o, "title"); n.params = e.optString("params", null);
            Object im = findFirst(((JSONObject) o).opt("leadingImage"), "imageName");
            n.icon = im instanceof String ? (String) im : null;
            n.selected = ((JSONObject) o).optBoolean("isSelected", false);
            if (n.label != null && n.params != null && seen.add(n.label)) in.notif.add(n);
        }
        // current state (old toggle button): currentStateId -> states[].state icon
        JSONObject tg = findObj(h, "subscriptionNotificationToggleButtonRenderer");
        if (tg != null) {
            int cur = tg.optInt("currentStateId", -1);
            JSONArray st = tg.optJSONArray("states");
            if (st != null) for (int i = 0; i < st.length(); i++) {
                JSONObject s = st.optJSONObject(i);
                if (s != null && s.optInt("stateId", -2) == cur) in.notifIcon = str(findObj(s, "icon"), "iconType");
            }
        }
        for (NotifOpt n : in.notif) if (n.selected && in.notifIcon == null) in.notifIcon = n.icon;
    }

    static String keyOf(String url) {
        if (url == null) return null;
        int q = url.indexOf('?'); if (q >= 0) url = url.substring(0, q);
        if (url.endsWith("/featured")) return "home";
        if (url.endsWith("/videos")) return "videos";
        if (url.endsWith("/shorts")) return "shorts";
        if (url.endsWith("/streams")) return "live";
        if (url.endsWith("/playlists")) return "playlists";
        if (url.endsWith("/posts") || url.endsWith("/community")) return "posts";
        if (url.endsWith("/store")) return "store";
        if (url.endsWith("/search")) return "search";
        return null;   // releases, podcasts, courses, events, membership: not in Nova's list
    }

    /** Key of the tab selected in a browse response. */
    static String selectedKey(JSONObject root) {
        JSONArray tabs = arr(root, "contents", "twoColumnBrowseResultsRenderer", "tabs");
        if (tabs == null) return null;
        for (int i = 0; i < tabs.length(); i++) {
            JSONObject t = obj(tabs.opt(i), "tabRenderer");
            if (t == null) t = obj(tabs.opt(i), "expandableTabRenderer");
            if (t != null && t.optBoolean("selected", false)) return keyOf(str(t, "endpoint", "commandMetadata", "webCommandMetadata", "url"));
        }
        return null;
    }

    // ================================================================== about
    public static void parseAbout(JSONObject r, Info in) {
        JSONObject a = findObj(r, "aboutChannelViewModel");
        if (a == null) return;
        Channel c = in.ch;
        String d = a.optString("description", null);
        if (d != null && d.trim().length() > 0) c.description = d.trim();
        c.country = nz(a.optString("country", null));
        String s = clean(nz(a.optString("subscriberCountText", null))); if (s != null) c.subs = s;
        c.totalViews = clean(nz(a.optString("viewCountText", null)));
        c.joinDate = clean(text(a.opt("joinedDateText")));
        in.aboutVideos = clean(nz(a.optString("videoCountText", null)));
        String cu = a.optString("canonicalChannelUrl", null);
        if (cu != null) in.url = cu.replace("http://", "https://");
        c.links.clear();
        JSONArray ls = a.optJSONArray("links");
        if (ls != null) for (int i = 0; i < ls.length(); i++) {
            JSONObject l = obj(ls.opt(i), "channelExternalLinkViewModel");
            if (l == null) continue;
            String t = textAt(l, "title"), shown = textAt(l, "link");
            JSONObject ue = findObj(l.opt("link"), "urlEndpoint");
            String u = ue == null ? null : realUrl(ue.optString("url", null));
            if (u == null && shown != null) u = shown.startsWith("http") ? shown : "https://" + shown;
            if (u != null) c.links.add(new String[]{t == null ? shown : t, u, shown == null ? u : shown});
        }
    }

    // ================================================================== tab content
    static ChPage parseFirst(String key, JSONObject root) {
        Object content = Nv140CoreParse.selectedTab(root);
        ChPage p = new ChPage();
        if ("home".equals(key)) homeRows(content, p.items);
        else walk(content, key, p.items, new HashSet<String>());
        p.cont = Nv140CoreParse.pageCont(content);
        if ("videos".equals(key) || "shorts".equals(key) || "live".equals(key)) p.chips = chips(content);
        return p;
    }

    static ChPage parseCont(String key, JSONObject root) {
        Object content = Nv140CoreParse.contentsOf(root);
        ChPage p = new ChPage();
        if ("home".equals(key)) homeRows(content, p.items);
        else walk(content, key, p.items, new HashSet<String>());
        p.cont = Nv140CoreParse.pageCont(root);
        return p;
    }

    /** Sort chips: chipBarViewModel (2025+) or feedFilterChipBarRenderer (older). */
    public static List<Chip> chips(Object content) {
        List<Chip> out = new ArrayList<Chip>();
        for (Object o : findAll(content, "chipViewModel")) {
            Chip c = new Chip();
            c.title = str(o, "text"); c.selected = ((JSONObject) o).optBoolean("selected", false);
            JSONObject cc = findObj(((JSONObject) o).opt("tapCommand"), "continuationCommand");
            c.cont = cc == null ? null : cc.optString("token", null);
            if (c.title != null) out.add(c);
        }
        if (out.isEmpty()) for (Object o : findAll(content, "chipCloudChipRenderer")) {
            Chip c = new Chip();
            c.title = textAt(o, "text"); c.selected = ((JSONObject) o).optBoolean("isSelected", false);
            JSONObject cc = findObj(((JSONObject) o).opt("navigationEndpoint"), "continuationCommand");
            c.cont = cc == null ? null : cc.optString("token", null);
            if (c.title != null) out.add(c);
        }
        return out.isEmpty() ? null : out;
    }

    static final Set<String> SKIP = new HashSet<String>(java.util.Arrays.asList(
            "menu", "topbar", "frameworkUpdates", "responseContext", "trackingParams", "thumbnailOverlays", "header",
            "unifiedSharePanelRenderer", "sheetViewModel", "overlay", "continuationItemRenderer", "chipBarViewModel",
            "feedFilterChipBarRenderer", "recognitionShelfRenderer", "actionMenu", "actionButtons", "commentActionButtonsRenderer",
            "expandButton", "collapseButton", "loggingDirectives", "accessibility"));

    /** Rows of a tab in document order: Video / Item. Products only in the Toko tab (elsewhere merch = ad). */
    static void walk(Object o, String key, List<Object> out, Set<String> seen) {
        if (o instanceof JSONArray) {
            JSONArray a = (JSONArray) o;
            for (int i = 0; i < a.length(); i++) walk(a.opt(i), key, out, seen);
            return;
        }
        if (!(o instanceof JSONObject)) return;
        JSONObject j = (JSONObject) o;
        Iterator<String> it = j.keys();
        while (it.hasNext()) {
            String k = it.next();
            if (isAd(k) || SKIP.contains(k)) continue;
            Object v = j.opt(k);
            if (!(v instanceof JSONObject)) { if (v instanceof JSONArray) walk(v, key, out, seen); continue; }
            JSONObject r = (JSONObject) v;
            Object row = null;
            if ("lockupViewModel".equals(k)) row = lockupRow(r, key);
            else if (Nv140CoreParse.VIDEO_KEYS.contains(k)) {
                Video x = Nv140CoreParse.video(k, r);
                if (x != null && "shorts".equals(key)) x.shorts = true;
                row = x;
            }
            else if ("backstagePostRenderer".equals(k) || "postRenderer".equals(k)) row = post(r);
            else if ("sharedPostRenderer".equals(k)) row = post(r.optJSONObject("originalPost") != null ? findObj(r.opt("originalPost"), "backstagePostRenderer") : r);
            else if ("verticalProductCardRenderer".equals(k)) row = "store".equals(key) ? product(r) : "";
            else if ("gridChannelRenderer".equals(k) || "channelRenderer".equals(k)) row = channelItem(r);
            else if ("gridPlaylistRenderer".equals(k) || "playlistRenderer".equals(k)) row = oldPlaylist(r);
            else { walk(r, key, out, seen); continue; }
            if (row instanceof Video) { Video x = (Video) row; if (x.id != null && seen.add("v" + x.id)) out.add(x); }
            else if (row instanceof Item) { Item x = (Item) row; if (seen.add(x.kind + (x.id != null ? x.id : x.url + "|" + x.title))) out.add(x); }
        }
    }

    static Object lockupRow(JSONObject r, String key) {
        String ct = r.optString("contentType", "");
        if (ct.isEmpty() || ct.equals("LOCKUP_CONTENT_TYPE_VIDEO")) {
            Video v = Nv140CoreParse.video("lockupViewModel", r);
            if (v != null && "shorts".equals(key)) v.shorts = true;
            return v;
        }
        JSONObject md = obj(r, "metadata", "lockupMetadataViewModel");
        Item it = new Item();
        it.title = textAt(md, "title");
        JSONObject ti = findObj(r.opt("contentImage"), "thumbnailViewModel");
        it.thumb = thumb(ti == null ? null : ti.opt("image"));
        for (Object b : findAll(ti == null ? null : ti.opt("overlays"), "thumbnailBadgeViewModel")) { String t = str(b, "text"); if (t != null && it.count == null) it.count = t; }
        if (ct.contains("SHOPPING_COLLECTION")) {
            if (!"store".equals(key)) return "";
            it.kind = "collection";
            String u = str(findObj(r.opt("rendererContext"), "webCommandMetadata"), "url");
            it.url = u == null ? null : (u.startsWith("http") ? u : "https://www.youtube.com" + u);
            return it.title == null ? null : it;
        }
        if (ct.contains("PLAYLIST") || ct.contains("PODCAST") || ct.contains("ALBUM")) {
            it.kind = "playlist";
            it.id = r.optString("contentId", null);
            JSONArray rows = arr(md, "metadata", "contentMetadataViewModel", "metadataRows");
            StringBuilder sb = new StringBuilder();
            if (rows != null) for (int i = 0; i < rows.length(); i++) {
                JSONArray parts = arr(rows.opt(i), "metadataParts");
                if (parts == null) continue;
                for (int k = 0; k < parts.length(); k++) {
                    String t = textAt(parts.opt(k), "text");
                    String bid = browseId(get(parts.opt(k), "text", "commandRuns"));
                    if (t == null) continue;
                    if (bid != null && bid.startsWith("VL")) { if (it.sub2 == null) it.sub2 = t; continue; }   // "Lihat playlist lengkap"
                    if (sb.length() > 0) sb.append(" \u00B7 ");
                    sb.append(t);
                }
            }
            it.sub = sb.length() == 0 ? null : sb.toString();
            return it.id == null ? null : it;
        }
        return null;   // mixes etc.
    }

    static Item post(JSONObject r) {
        if (r == null) return null;
        Item it = new Item();
        it.kind = "post";
        it.id = r.optString("postId", null);
        it.author = text(r.opt("authorText"));
        it.authorThumb = thumb(r.opt("authorThumbnail"));
        it.title = text(r.opt("contentText"));
        it.published = text(r.opt("publishedTimeText"));
        it.likes = text(r.opt("voteCount"));
        JSONObject att = r.optJSONObject("backstageAttachment");
        if (att != null) {
            JSONObject one = att.optJSONObject("backstageImageRenderer");
            if (one != null) { String u = thumb(one.opt("image")); if (u != null) it.images.add(u); }
            JSONArray many = arr(att, "postMultiImageRenderer", "images");
            if (many != null) for (int i = 0; i < many.length(); i++) {
                String u = thumb(get(many.opt(i), "backstageImageRenderer", "image"));
                if (u != null) it.images.add(u);
            }
            JSONObject vr = att.optJSONObject("videoRenderer");
            if (vr != null) it.video = Nv140CoreParse.video("videoRenderer", vr);
            JSONArray ch = arr(att, "pollRenderer", "choices");
            if (ch != null) for (int i = 0; i < ch.length(); i++) { String t = textAt(ch.opt(i), "text"); if (t != null) it.poll.add(t); }
            if (ch != null) it.sub = textAt(att, "pollRenderer", "totalVotes");
        }
        if (it.id == null && it.title == null && it.images.isEmpty()) return null;
        return it;
    }

    static Item product(JSONObject r) {
        Item it = new Item();
        it.kind = "product";
        Object t = r.opt("title");
        it.title = t instanceof String ? (String) t : text(t);
        it.thumb = thumb(r.opt("thumbnail"));
        Object pr = r.opt("price");
        it.sub = pr instanceof String ? (String) pr : text(pr);
        it.sub2 = nz(r.optString("merchantName", null));
        JSONObject ue = findObj(r.opt("navigationEndpoint"), "urlEndpoint");
        it.url = ue == null ? null : realUrl(ue.optString("url", null));
        return it.title == null ? null : it;
    }

    static Item channelItem(JSONObject r) {
        Item it = new Item();
        it.kind = "channel";
        it.id = r.optString("channelId", null);
        it.title = text(r.opt("title"));
        it.thumb = thumb(r.opt("thumbnail"));
        it.sub = text(r.opt("subscriberCountText"));
        if (it.sub == null) it.sub = text(r.opt("videoCountText"));
        return it.id == null ? null : it;
    }

    static Item oldPlaylist(JSONObject r) {
        Item it = new Item();
        it.kind = "playlist";
        it.id = r.optString("playlistId", null);
        it.title = text(r.opt("title"));
        it.thumb = thumb(r.opt("thumbnail"));
        if (it.thumb == null) it.thumb = thumb(findObj(r.opt("thumbnails"), "thumbnails"));
        it.count = text(r.opt("videoCountShortText"));
        if (it.count == null) it.count = text(r.opt("videoCountText"));
        return it.id == null ? null : it;
    }

    /** Beranda: featured video (channelVideoPlayerRenderer) + shelves. Post shelves are skipped (Postingan tab has them:
     *  no double), merch/ticket/recognition shelves are never read. */
    static void homeRows(Object content, List<Object> out) {
        Set<String> seen = new HashSet<String>();
        for (Object sec : findAll(content, "itemSectionRenderer")) {
            JSONArray cs = arr(sec, "contents");
            if (cs == null) continue;
            for (int i = 0; i < cs.length(); i++) {
                JSONObject c = cs.optJSONObject(i);
                if (c == null) continue;
                JSONObject fv = c.optJSONObject("channelVideoPlayerRenderer");
                JSONObject sh = c.optJSONObject("shelfRenderer");
                JSONObject rs = c.optJSONObject("reelShelfRenderer");
                if (fv != null) {
                    Video v = new Video();
                    v.id = fv.optString("videoId", null);
                    v.title = text(fv.opt("title"));
                    v.views = text(fv.opt("viewCountText"));
                    v.published = text(fv.opt("publishedTimeText"));
                    if (v.id != null) { v.thumb = "https://i.ytimg.com/vi/" + v.id + "/hqdefault.jpg"; if (seen.add("f" + v.id)) out.add(v); }
                } else if (sh != null || rs != null) {
                    JSONObject s = sh != null ? sh : rs;
                    Shelf f = new Shelf();
                    f.title = text(s.opt("title"));
                    f.shorts = rs != null;
                    walk(sh != null ? s.opt("content") : s.opt("items"), f.shorts ? "shorts" : "home", f.items, new HashSet<String>());
                    boolean posts = false;
                    for (Object x : f.items) if (x instanceof Item && "post".equals(((Item) x).kind)) posts = true;
                    if (posts || f.items.isEmpty()) continue;
                    if (!f.shorts) { boolean allShorts = true; for (Object x : f.items) if (!(x instanceof Video) || !((Video) x).shorts) allShorts = false; f.shorts = allShorts; }
                    out.add(f);
                } else {
                    String k0 = c.keys().hasNext() ? c.keys().next() : "";
                    if (isAd(k0) || SKIP.contains(k0)) continue;
                    List<Object> rows = new ArrayList<Object>();
                    walk(c, "home", rows, new HashSet<String>());
                    for (Object x : rows) if (!(x instanceof Item && "post".equals(((Item) x).kind))) out.add(x);
                }
            }
        }
    }

    // ================================================================== helpers
    static String firstToken(Object o) {
        JSONObject cc = findObj(o, "continuationCommand");
        return cc == null ? null : cc.optString("token", null);
    }

    /** youtube.com/redirect?...&q=<real> -> real url. */
    public static String realUrl(String u) {
        if (u == null) return null;
        try {
            if (u.contains("youtube.com/redirect")) {
                int i = u.indexOf("&q="); if (i < 0) i = u.indexOf("?q=");
                if (i >= 0) {
                    String q = u.substring(i + 3);
                    int e = q.indexOf('&'); if (e >= 0) q = q.substring(0, e);
                    return java.net.URLDecoder.decode(q, "UTF-8");
                }
            }
            if (u.startsWith("/")) return "https://www.youtube.com" + u;
        } catch (Throwable ignored) {}
        return u;
    }

    static String clean(String s) { return s == null ? null : s.replace('\u00A0', ' ').trim(); }
    static String nz(String s) { return s == null || s.trim().length() == 0 ? null : s; }
}
