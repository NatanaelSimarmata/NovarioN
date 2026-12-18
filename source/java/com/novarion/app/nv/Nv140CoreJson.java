package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** 1.03 vc40 core: shape-agnostic JSON helpers for InnerTube responses (pure Java + org.json, no Android).
 *  Also runs in the desktop harness qa140/core. Never throws. */
public final class Nv140CoreJson {
    private Nv140CoreJson() {}

    /** Ad / promo / merch / statement renderers: never descended into, never rendered. */
    static final String[] ADS = {
        "adSlotRenderer", "promotedVideoRenderer", "compactPromotedVideoRenderer", "promotedSparklesWebRenderer",
        "promotedSparklesTextSearchRenderer", "searchPyvRenderer", "inFeedAdLayoutRenderer", "adSlotAndLayoutRenderer",
        "statementBannerRenderer", "bannerPromoRenderer", "brandVideoSingletonRenderer", "brandVideoShelfRenderer",
        "merchandiseShelfRenderer", "merchandiseItemRenderer", "ticketShelfRenderer", "ticketEventRenderer",
        "movieOfferModuleRenderer", "primetimePromoRenderer", "mealbarPromoRenderer", "playerLegacyDesktopWatchAdsRenderer",
        "adPlacements", "playerAds", "adBreakHeartbeatParams", "adSignalsInfo", "actionCompanionAdRenderer",
        "displayAdRenderer", "companionSlot", "productListItemRenderer", "productListHeaderRenderer",
        "emergencyOneboxRenderer", "clarificationRenderer", "infoPanelContainerRenderer", "youThereRenderer",
        "premiumUpsellRenderer", "upsellDialogRenderer", "backgroundPromoRenderer"
    };

    static boolean isAd(String k) {
        if (k == null) return false;
        for (String a : ADS) if (a.equals(k)) return true;
        String l = k.toLowerCase();
        if (l.contains("promoted")) return true;
        return l.startsWith("ad") && !l.startsWith("add") && (l.endsWith("renderer") || l.endsWith("viewmodel"));
    }

    public static JSONObject obj(Object o, String... path) {
        Object v = get(o, path);
        return v instanceof JSONObject ? (JSONObject) v : null;
    }

    public static JSONArray arr(Object o, String... path) {
        Object v = get(o, path);
        return v instanceof JSONArray ? (JSONArray) v : null;
    }

    public static String str(Object o, String... path) {
        Object v = get(o, path);
        if (v == null || v == JSONObject.NULL) return null;
        if (v instanceof String) return (String) v;
        if (v instanceof Number || v instanceof Boolean) return String.valueOf(v);
        return null;
    }

    /** Path walk; numeric segments index arrays. */
    public static Object get(Object o, String... path) {
        Object cur = o;
        for (String p : path) {
            if (cur == null) return null;
            if (cur instanceof JSONObject) cur = ((JSONObject) cur).opt(p);
            else if (cur instanceof JSONArray) {
                try { cur = ((JSONArray) cur).opt(Integer.parseInt(p)); } catch (NumberFormatException e) { return null; }
            } else return null;
        }
        return cur;
    }

    /** Text of simpleText / runs / content / plain string. */
    public static String text(Object o) {
        if (o == null || o == JSONObject.NULL) return null;
        if (o instanceof String) return (String) o;
        if (!(o instanceof JSONObject)) return null;
        JSONObject j = (JSONObject) o;
        if (j.has("simpleText")) return j.optString("simpleText", null);
        if (j.has("content") && j.opt("content") instanceof String) return j.optString("content", null);
        JSONArray runs = j.optJSONArray("runs");
        if (runs != null) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < runs.length(); i++) {
                JSONObject r = runs.optJSONObject(i);
                if (r == null) continue;
                if (r.has("text")) b.append(r.optString("text"));
                else if (r.has("emoji")) {
                    JSONObject e = r.optJSONObject("emoji");
                    JSONArray sc = e == null ? null : e.optJSONArray("shortcuts");
                    String id = e == null ? null : e.optString("emojiId", null);
                    if (id != null && !id.contains("/") && id.length() <= 8) b.append(id);
                    else if (sc != null && sc.length() > 0) b.append(sc.optString(0));
                }
            }
            return b.length() == 0 ? null : b.toString();
        }
        return null;
    }

    public static String textAt(Object o, String... path) { return text(get(o, path)); }

    /** Best (widest) thumbnail URL from {thumbnails:[...]} / {sources:[...]} / {image:{sources}} / array. */
    public static String thumb(Object o) {
        if (o == null) return null;
        JSONArray a = null;
        if (o instanceof JSONArray) a = (JSONArray) o;
        else if (o instanceof JSONObject) {
            JSONObject j = (JSONObject) o;
            a = j.optJSONArray("thumbnails");
            if (a == null) a = j.optJSONArray("sources");
            if (a == null && j.optJSONObject("image") != null) return thumb(j.optJSONObject("image"));
            if (a == null && j.optJSONObject("thumbnail") != null) return thumb(j.optJSONObject("thumbnail"));
        }
        if (a == null || a.length() == 0) return null;
        String best = null; int bw = -1;
        for (int i = 0; i < a.length(); i++) {
            JSONObject t = a.optJSONObject(i);
            if (t == null) continue;
            String u = t.optString("url", null);
            if (u == null) continue;
            int w = t.optInt("width", 0);
            if (w >= bw) { bw = w; best = u; }
        }
        return fixUrl(best);
    }

    static String fixUrl(String u) {
        if (u == null) return null;
        if (u.startsWith("//")) return "https:" + u;
        return u;
    }

    /** First value under key anywhere in the tree (depth-first, ads skipped). */
    public static Object findFirst(Object o, String key) {
        if (o instanceof JSONObject) {
            JSONObject j = (JSONObject) o;
            if (j.has(key)) return j.opt(key);
            Iterator<String> it = j.keys();
            while (it.hasNext()) {
                String k = it.next();
                if (isAd(k)) continue;
                Object r = findFirst(j.opt(k), key);
                if (r != null) return r;
            }
        } else if (o instanceof JSONArray) {
            JSONArray a = (JSONArray) o;
            for (int i = 0; i < a.length(); i++) {
                Object r = findFirst(a.opt(i), key);
                if (r != null) return r;
            }
        }
        return null;
    }

    public static JSONObject findObj(Object o, String key) {
        Object v = findFirst(o, key);
        return v instanceof JSONObject ? (JSONObject) v : null;
    }

    public static String findStr(Object o, String key) {
        Object v = findFirst(o, key);
        return v instanceof String ? (String) v : null;
    }

    /** All values under key (not descending into matches), ads skipped. */
    public static List<Object> findAll(Object o, String key) {
        List<Object> out = new ArrayList<Object>();
        findAll(o, key, out);
        return out;
    }

    static void findAll(Object o, String key, List<Object> out) {
        if (o instanceof JSONObject) {
            JSONObject j = (JSONObject) o;
            Iterator<String> it = j.keys();
            while (it.hasNext()) {
                String k = it.next();
                if (isAd(k)) continue;
                Object v = j.opt(k);
                if (k.equals(key)) out.add(v);
                else findAll(v, key, out);
            }
        } else if (o instanceof JSONArray) {
            JSONArray a = (JSONArray) o;
            for (int i = 0; i < a.length(); i++) findAll(a.opt(i), key, out);
        }
    }

    /** Browse id from a navigationEndpoint-ish object (any depth). */
    public static String browseId(Object o) {
        JSONObject be = findObj(o, "browseEndpoint");
        return be == null ? null : be.optString("browseId", null);
    }

    /** Last continuation token in a tree: continuationItemRenderer / nextContinuationData / continuationCommand. */
    public static String cont(Object o) {
        List<Object> l = findAll(o, "continuationItemRenderer");
        String t = null;
        for (Object x : l) {
            String s = str(x, "continuationEndpoint", "continuationCommand", "token");
            if (s == null) { Object cc = findFirst(x, "continuationCommand"); s = str(cc, "token"); }
            if (s != null) t = s;
        }
        if (t != null) return t;
        Object n = findFirst(o, "nextContinuationData");
        if (n != null) return str(n, "continuation");
        return null;
    }

    public static String unq(String s) {
        if (s == null) return null;
        try { return java.net.URLDecoder.decode(s, "UTF-8"); } catch (Throwable t) { return s; }
    }
}
