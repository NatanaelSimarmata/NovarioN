package com.novarion.app.nv;

import com.novarion.app.nv.Nv140Yt.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

import static com.novarion.app.nv.Nv140CoreJson.*;

/** 1.03 vc40 core: InnerTube WEB JSON -> Nv140Yt models. Handles old renderers (videoRenderer, gridVideoRenderer,
 *  compactVideoRenderer, playlistVideoRenderer, reelItemRenderer, richItemRenderer, commentThreadRenderer/commentRenderer)
 *  and new view models (lockupViewModel, shortsLockupViewModel, commentViewModel + frameworkUpdates entity payloads).
 *  Ads/promos/merch/statement renderers are skipped by Nv140CoreJson (never parsed). Pure Java; never throws. */
public final class Nv140CoreParse {
    private Nv140CoreParse() {}

    static final Set<String> VIDEO_KEYS = new HashSet<String>(java.util.Arrays.asList(
            "videoRenderer", "gridVideoRenderer", "compactVideoRenderer", "playlistVideoRenderer", "playlistPanelVideoRenderer",
            "reelItemRenderer", "shortsLockupViewModel", "lockupViewModel", "videoWithContextRenderer", "richGridMediaRenderer"));
    /** Subtrees that never hold feed items (menus, overlays, panels, topbar). */
    static final Set<String> SKIP_KEYS = new HashSet<String>(java.util.Arrays.asList(
            "menu", "topbar", "desktopTopbar", "engagementPanels", "playerOverlays", "frameworkUpdates", "responseContext",
            "trackingParams", "thumbnailOverlays", "onResponseReceivedActions_skip", "header_skip", "microformat", "metadata_skip",
            "unifiedSharePanelRenderer", "sheetViewModel", "overlay", "unserializedPrefetchData"));

    // ------------------------------------------------------------------ videos
    public static Page<Video> videos(Object root) {
        Page<Video> p = new Page<Video>();
        Set<String> seen = new HashSet<String>();
        walkVideos(root, p.items, seen);
        p.cont = pageCont(root);
        return p;
    }

    static void walkVideos(Object o, List<Video> out, Set<String> seen) {
        if (o instanceof JSONObject) {
            JSONObject j = (JSONObject) o;
            Iterator<String> it = j.keys();
            while (it.hasNext()) {
                String k = it.next();
                if (isAd(k) || SKIP_KEYS.contains(k)) continue;
                Object v = j.opt(k);
                if (VIDEO_KEYS.contains(k) && v instanceof JSONObject) {
                    Video x = video(k, (JSONObject) v);
                    if (x != null && x.id != null && seen.add(x.id + (x.shorts ? "s" : ""))) out.add(x);
                } else walkVideos(v, out, seen);
            }
        } else if (o instanceof JSONArray) {
            JSONArray a = (JSONArray) o;
            for (int i = 0; i < a.length(); i++) walkVideos(a.opt(i), out, seen);
        }
    }

    public static Video video(String kind, JSONObject r) {
        try {
            if ("lockupViewModel".equals(kind)) return lockup(r);
            if ("shortsLockupViewModel".equals(kind)) return shortsLockup(r);
            if ("reelItemRenderer".equals(kind)) {
                Video v = new Video();
                v.id = r.optString("videoId", null);
                v.title = text(r.opt("headline"));
                v.views = text(r.opt("viewCountText"));
                v.thumb = thumb(r.opt("thumbnail"));
                v.shorts = true;
                return v.id == null ? null : v;
            }
            if (r.has("adBadge") || r.has("adPlacements") || r.has("promotedVideoInlineMutedRenderer")) return null;
            Video v = new Video();
            v.id = r.optString("videoId", null);
            if (v.id == null) return null;
            v.title = text(r.opt("title"));
            if (v.title == null) v.title = text(r.opt("headline"));
            Object by = r.opt("longBylineText");
            if (by == null) by = r.opt("ownerText");
            if (by == null) by = r.opt("shortBylineText");
            v.channel = text(by);
            v.channelId = browseId(by);
            if (v.channelId == null) v.channelId = browseId(r.opt("channelThumbnailSupportedRenderers"));
            v.channelThumb = thumb(get(r, "channelThumbnailSupportedRenderers", "channelThumbnailWithLinkRenderer", "thumbnail"));
            if (v.channelThumb == null) v.channelThumb = thumb(r.opt("channelThumbnail"));
            if (v.channelThumb == null) v.channelThumb = thumb(findObj(r.opt("avatar"), "avatarViewModel"));
            v.thumb = thumb(r.opt("thumbnail"));
            v.duration = text(r.opt("lengthText"));
            if (v.duration == null) {
                JSONObject ts = findObj(r.opt("thumbnailOverlays"), "thumbnailOverlayTimeStatusRenderer");
                if (ts != null) {
                    String style = ts.optString("style", "");
                    if (style.contains("LIVE")) v.live = true;
                    else if (style.contains("SHORTS")) v.shorts = true;
                    else v.duration = text(ts.opt("text"));
                }
            }
            v.views = text(r.opt("viewCountText"));
            if (v.views == null) v.views = text(r.opt("shortViewCountText"));
            v.published = text(r.opt("publishedTimeText"));
            if ("playlistVideoRenderer".equals(kind) || v.views == null) {
                // playlistVideoRenderer.videoInfo: "1,2 jt x ditonton • 3 tahun yang lalu"
                String info = text(r.opt("videoInfo"));
                if (info != null) {
                    String[] parts = info.split("\\s*•\\s*");
                    if (parts.length > 0 && v.views == null) v.views = parts[0];
                    if (parts.length > 1 && v.published == null) v.published = parts[1];
                }
            }
            v.setVideoId = r.optString("setVideoId", null);
            v.feedbackToken = feedbackToken(r.opt("menu"));
            JSONArray badges = r.optJSONArray("badges");
            if (badges != null) for (int i = 0; i < badges.length(); i++) {
                String st = str(badges.opt(i), "metadataBadgeRenderer", "style");
                if (st != null && st.contains("LIVE_NOW")) v.live = true;
            }
            if (r.has("upcomingEventData")) v.upcoming = true;
            Object nav = r.opt("navigationEndpoint");
            if (nav != null && findFirst(nav, "reelWatchEndpoint") != null) v.shorts = true;
            if (v.live) v.duration = null;
            return v;
        } catch (Throwable t) { return null; }
    }

    static Video lockup(JSONObject r) {
        String ct = r.optString("contentType", "");
        if (!ct.isEmpty() && !ct.equals("LOCKUP_CONTENT_TYPE_VIDEO")) return null;   // playlists, mixes, podcasts
        if (findFirst(r, "adClientParams") != null) return null;
        Video v = new Video();
        v.id = r.optString("contentId", null);
        if (v.id == null) return null;
        JSONObject md = obj(r, "metadata", "lockupMetadataViewModel");
        v.title = textAt(md, "title");
        v.channelThumb = thumb(findObj(get(md, "image"), "avatarViewModel"));
        v.channelId = browseId(get(md, "image"));
        JSONArray rows = arr(md, "metadata", "contentMetadataViewModel", "metadataRows");
        if (rows != null) {
            for (int i = 0; i < rows.length(); i++) {
                JSONArray parts = arr(rows.opt(i), "metadataParts");
                if (parts == null) continue;
                for (int k = 0; k < parts.length(); k++) {
                    JSONObject pt = parts.optJSONObject(k);
                    if (pt == null) continue;
                    String txt = textAt(pt, "text");
                    String lab = pt.optString("accessibilityLabel", null);
                    if (txt == null) continue;
                    String cid = browseId(get(pt, "text", "commandRuns"));
                    boolean isViews = isViews(txt) || isViews(lab);
                    if (v.channel == null && (cid != null || (i == 0 && rows.length() >= 2 && !isViews))) {
                        v.channel = txt.trim();
                        if (cid != null && v.channelId == null) v.channelId = cid;
                    } else if (isViews && v.views == null) v.views = lab != null ? lab : txt;
                    else if (v.published == null && !isViews) v.published = lab != null ? lab : txt;
                }
            }
        }
        JSONObject ti = obj(r, "contentImage", "thumbnailViewModel");
        if (ti == null) ti = findObj(r.opt("contentImage"), "thumbnailViewModel");
        v.thumb = thumb(ti == null ? null : ti.opt("image"));
        for (Object b : findAll(ti == null ? null : ti.opt("overlays"), "thumbnailBadgeViewModel")) {
            String bt = str(b, "text"), bs = str(b, "badgeStyle");
            if ((bs != null && bs.contains("LIVE")) || "LIVE".equalsIgnoreCase(bt) || "LANGSUNG".equalsIgnoreCase(bt)) v.live = true;
            else if (bt != null && bt.matches("[0-9:.]+")) v.duration = bt;
            else if (bt != null && (bt.contains("Mendatang") || bt.toUpperCase().contains("UPCOMING"))) v.upcoming = true;
        }
        if (findFirst(r.opt("rendererContext"), "reelWatchEndpoint") != null) v.shorts = true;
        v.feedbackToken = feedbackToken(md == null ? null : md.opt("menuButton"));
        return v;
    }

    /** First feedbackEndpoint token inside an item menu (history items: "Hapus dari histori tontonan"). */
    static String feedbackToken(Object menu) {
        JSONObject fe = findObj(menu, "feedbackEndpoint");
        return fe == null ? null : fe.optString("feedbackToken", null);
    }

    static boolean isViews(String s) {
        if (s == null) return false;
        String l = s.toLowerCase();
        return l.contains("ditonton") || l.contains("tontonan") || l.contains("view") || l.contains("menonton") || l.contains("watching");
    }

    static Video shortsLockup(JSONObject r) {
        Video v = new Video();
        v.shorts = true;
        JSONObject rw = findObj(r.opt("onTap"), "reelWatchEndpoint");
        if (rw != null) v.id = rw.optString("videoId", null);
        if (v.id == null) { JSONObject we = findObj(r.opt("inlinePlayerData"), "watchEndpoint"); if (we != null) v.id = we.optString("videoId", null); }
        if (v.id == null) {
            String e = r.optString("entityId", "");
            int i = e.lastIndexOf("-item-");
            if (i >= 0) v.id = e.substring(i + 6);
        }
        if (v.id == null) return null;
        v.title = textAt(r, "overlayMetadata", "primaryText");
        v.views = textAt(r, "overlayMetadata", "secondaryText");
        if (v.views == null) {
            JSONArray parts = arr(r, "overlayMetadata", "secondRow", "metadataParts");
            if (parts != null && parts.length() > 0) v.views = textAt(parts.opt(0), "text");
        }
        if (v.title == null) v.title = r.optString("accessibilityText", null);
        v.thumb = thumb(findObj(r.opt("thumbnailViewModel"), "image"));
        if (v.thumb == null) v.thumb = thumb(findObj(r, "image"));
        v.feedbackToken = feedbackToken(r.opt("menuOnTap"));
        return v;
    }

    /** Page continuation: only continuationItemRenderer items of top-level item lists (not reply/related sub-lists). */
    public static String pageCont(Object root) {
        String t = null;
        if (root instanceof JSONObject) {
            JSONObject j = (JSONObject) root;
            for (String k : new String[]{"onResponseReceivedActions", "onResponseReceivedCommands", "onResponseReceivedEndpoints"}) {
                JSONArray a = j.optJSONArray(k);
                if (a == null) continue;
                for (int i = 0; i < a.length(); i++) {
                    JSONObject act = a.optJSONObject(i);
                    if (act == null) continue;
                    JSONArray items = (JSONArray) firstArr(act, "continuationItems");
                    String c = lastItemCont(items);
                    if (c != null) t = c;
                }
            }
            if (t != null) return t;
        }
        // first page: the main grid/list holds the continuation at its end
        for (String k : new String[]{"richGridRenderer", "sectionListRenderer", "playlistVideoListRenderer", "gridRenderer", "secondaryResults"}) {
            Object g = findFirst(root, k);
            if (g == null) continue;
            JSONArray items = arr(g, "contents");
            if (items == null) items = arr(g, "items");
            if (items == null) items = arr(g, "results");
            if (items == null && g instanceof JSONObject && ((JSONObject) g).has("secondaryResults")) items = arr(g, "secondaryResults", "results");
            String c = lastItemCont(items);
            if (c == null && items != null) {
                // sectionListRenderer: [itemSectionRenderer{contents:[...]}, continuationItemRenderer]
                for (int i = 0; i < items.length(); i++) {
                    JSONArray inner = arr(items.opt(i), "itemSectionRenderer", "contents");
                    String ic = lastItemCont(inner);
                    if (ic != null) c = ic;
                    JSONArray pl = arr(findObj(items.opt(i), "playlistVideoListRenderer"), "contents");
                    String pc = lastItemCont(pl);
                    if (pc != null) c = pc;
                }
            }
            if (c != null) return c;
        }
        return null;
    }

    static Object firstArr(Object o, String key) {
        Object v = findFirst(o, key);
        return v instanceof JSONArray ? v : null;
    }

    static String lastItemCont(JSONArray items) {
        if (items == null) return null;
        String t = null;
        for (int i = 0; i < items.length(); i++) {
            JSONObject ci = obj(items.opt(i), "continuationItemRenderer");
            if (ci == null) continue;
            JSONObject cc = findObj(ci, "continuationCommand");
            if (cc != null && cc.optString("token", null) != null) t = cc.optString("token");
        }
        return t;
    }

    // ------------------------------------------------------------------ home
    public static Page<Video> home(JSONObject root) {
        Page<Video> p = videos(contentsOf(root));
        if (p.cont == null) p.cont = pageCont(root);
        List<Object> chips = findAll(root, "chipCloudChipRenderer");
        if (!chips.isEmpty()) {
            p.chips = new java.util.ArrayList<String>(); p.chipConts = new java.util.ArrayList<String>();
            for (Object c : chips) {
                String name = textAt(c, "text");
                JSONObject cc = findObj(get(c, "navigationEndpoint"), "continuationCommand");
                if (name == null) continue;
                // first chip = "Semua" (default feed): null -> home(c, null)
                p.chips.add(name); p.chipConts.add(p.chips.size() == 1 || cc == null ? null : cc.optString("token", null));
            }
        }
        JSONObject nudge = findObj(root, "feedNudgeRenderer");
        if (p.items.isEmpty() && nudge != null) {
            String a = textAt(nudge, "title"), b = textAt(nudge, "subtitle");
            p.note = a == null ? b : (b == null ? a : a + "\n" + b);
        }
        return p;
    }

    /** contents / continuation part of a response (skips header/topbar/frameworkUpdates). */
    static Object contentsOf(JSONObject root) {
        if (root == null) return null;
        JSONArray a = new JSONArray();
        for (String k : new String[]{"contents", "onResponseReceivedActions", "onResponseReceivedCommands", "onResponseReceivedEndpoints", "continuationContents"})
            if (root.has(k)) a.put(root.opt(k));
        return a;
    }

    // ------------------------------------------------------------------ watch details
    public static Details details(JSONObject n, String videoId) {
        Details d = new Details();
        Video v = new Video(); v.id = videoId; d.video = v;
        v.thumb = "https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg";
        Object results = get(n, "contents", "twoColumnWatchNextResults", "results", "results", "contents");
        JSONObject pri = findObj(results, "videoPrimaryInfoRenderer");
        JSONObject sec = findObj(results, "videoSecondaryInfoRenderer");
        if (pri != null) {
            v.title = textAt(pri, "title");
            JSONObject vc = obj(pri, "viewCount", "videoViewCountRenderer");
            d.viewsFull = textAt(vc, "viewCount");
            v.views = textAt(vc, "shortViewCount");
            if (v.views == null) v.views = d.viewsFull;
            if (vc != null && vc.optBoolean("isLive", false)) d.live = true;
            d.dateText = textAt(pri, "dateText");
            v.published = textAt(pri, "relativeDateText");
            JSONObject lse = findObj(pri, "likeStatusEntity");
            String ls = lse == null ? findStr(pri, "likeStatus") : lse.optString("likeStatus", null);
            d.likeStatus = "LIKE".equals(ls) ? 1 : "DISLIKE".equals(ls) ? -1 : 0;
            JSONObject lce = findObj(pri, "likeCountEntity");
            if (lce != null) {
                String k = d.likeStatus == 1 ? "likeCountIfLiked" : d.likeStatus == -1 ? "likeCountIfDisliked" : "likeCountIfIndifferent";
                d.likes = textAt(lce, k);
            }
            if (d.likes == null) {
                JSONObject lb = findObj(pri, "likeButtonViewModel");
                JSONObject bvm = findObj(lb, "buttonViewModel");
                if (bvm != null) d.likes = bvm.optString("title", null);
            }
            d.likeParams = findStr(pri, "likeParams");
            d.dislikeParams = findStr(pri, "dislikeParams");
            d.removeLikeParams = findStr(pri, "removeLikeParams");
        }
        Channel ch = new Channel(); d.channel = ch;
        if (sec != null) {
            JSONObject own = findObj(sec.opt("owner"), "videoOwnerRenderer");
            if (own != null) {
                ch.name = textAt(own, "title");
                ch.id = browseId(own.opt("navigationEndpoint"));
                if (ch.id == null) ch.id = browseId(own.opt("title"));
                ch.thumb = thumb(own.opt("thumbnail"));
                ch.subs = textAt(own, "subscriberCountText");
                String cbu = str(findObj(own.opt("navigationEndpoint"), "browseEndpoint"), "canonicalBaseUrl");
                if (cbu != null && cbu.startsWith("/@")) ch.handle = cbu.substring(1);
                // vc41 watch: verified badge + membership ("Gabung") button
                for (Object b : findAll(own.opt("badges"), "metadataBadgeRenderer")) {
                    String bs = str(b, "style"), bi = str(b, "icon", "iconType");
                    if (bs != null && bs.contains("VERIFIED") || bi != null && bi.startsWith("CHECK")) ch.verified = true;
                }
                if (hasJoinButton(own.opt("membershipButton")) || hasJoinButton(own.opt("sponsorButton"))) ch.hasMembership = true;
            }
            if (!ch.hasMembership && hasJoinButton(sec.opt("sponsorButton"))) ch.hasMembership = true;
            JSONObject sb = findObj(sec.opt("subscribeButton"), "subscribeButtonRenderer");
            if (sb != null) {
                ch.subscribed = sb.optBoolean("subscribed", false);
                if (ch.id == null) ch.id = sb.optString("channelId", null);
                String np = findStr(sb.opt("notificationPreferenceButton"), "iconType");
                if (np != null) ch.notifyOn = np.contains("ACTIVE") || np.contains("NOTIFICATIONS_ACTIVE");
            }
            Boolean st = subState(n, ch.id);
            if (st != null) ch.subscribed = st;
            d.description = textAt(sec, "attributedDescription");
            if (d.description == null) d.description = textAt(sec, "description");
        }
        v.channel = ch.name; v.channelId = ch.id; v.channelThumb = ch.thumb;
        v.live = d.live;
        d.handle = ch.handle;                                                                       // vc41 watch
        if (ch.hasMembership && ch.id != null && ch.joinUrl == null) ch.joinUrl = "https://www.youtube.com/channel/" + ch.id + "/join";
        if (d.live) {   // "1.234 sedang menonton" stays in viewsFull; isLive also from the view-count renderer only
            if (v.views == null) v.views = d.viewsFull;
        }
        // comments
        for (Object is : findAll(results, "itemSectionRenderer")) {
            String sid = str(is, "sectionIdentifier");
            if ("comment-item-section".equals(sid) || "comments-entry-point".equals(sid)) {
                String c = lastItemCont(arr(is, "contents"));
                if (c != null) d.commentsCont = c;
            }
        }
        JSONArray eps = arr(n, "engagementPanels");
        if (eps != null) for (int i = 0; i < eps.length(); i++) {
            JSONObject ep = obj(eps.opt(i), "engagementPanelSectionListRenderer");
            if (ep == null) continue;
            String pid = ep.optString("panelIdentifier", "");
            if (pid.contains("comments")) {
                d.commentsCount = textAt(findObj(ep.opt("header"), "engagementPanelTitleHeaderRenderer"), "contextualInfo");
                if (d.commentsCont == null) d.commentsCont = cont(ep.opt("content"));
            }
        }
        // live chat (not for replays)
        JSONObject lc = findObj(get(n, "contents", "twoColumnWatchNextResults", "conversationBar"), "liveChatRenderer");
        if (lc != null && !lc.optBoolean("isReplay", false)) {
            Object c0 = get(lc, "continuations", "0");
            String t = str(findObj(c0, "reloadContinuationData"), "continuation");
            if (t == null) t = findStr(c0, "continuation");
            d.liveChatCont = t;
            if (t != null) d.live = true;
            v.live = d.live;
        }
        // related
        Object sr = get(n, "contents", "twoColumnWatchNextResults", "secondaryResults", "secondaryResults");
        if (sr != null) {
            Set<String> seen = new HashSet<String>(); seen.add(videoId);
            // vc41 watch: reelShelfRenderer -> Details.shortsShelf (horizontal shelf); everything else -> related
            JSONArray res = arr(sr, "results");
            if (res != null) {
                Set<String> sseen = new HashSet<String>();
                for (int i = 0; i < res.length(); i++) {
                    Object it = res.opt(i);
                    JSONObject shelf = obj(it, "reelShelfRenderer");
                    if (shelf != null) { walkVideos(shelf.opt("items"), d.shortsShelf, sseen); continue; }
                    walkVideos(it, d.related, seen);
                }
                for (Video x : d.shortsShelf) x.shorts = true;
            } else walkVideos(sr, d.related, seen);
            d.relatedCont = lastItemCont(arr(sr, "results"));
            if (d.relatedCont == null) d.relatedCont = cont(sr);
        }
        if (v.title == null) v.title = textAt(findObj(n, "playerOverlayVideoDetailsRenderer"), "title");
        return d;
    }

    /** vc41 watch: a real, enabled membership ("Gabung") button (timedAnimationButtonRenderer / buttonRenderer / buttonViewModel). */
    static boolean hasJoinButton(Object b) {
        if (b == null || b == JSONObject.NULL) return false;
        if (b instanceof JSONObject && ((JSONObject) b).length() == 0) return false;
        JSONObject br = findObj(b, "buttonRenderer");
        if (br != null) {
            JSONObject inner = br.optJSONObject("buttonRenderer");
            if (inner != null) br = inner;
            if (br.optBoolean("isDisabled", false)) return false;
            return true;
        }
        return findObj(b, "buttonViewModel") != null;
    }

    /** subscriptionStateEntity in frameworkUpdates (new shape). null = not present. */
    static Boolean subState(JSONObject root, String channelId) {
        JSONArray m = arr(root, "frameworkUpdates", "entityBatchUpdate", "mutations");
        if (m == null) return null;
        for (int i = 0; i < m.length(); i++) {
            JSONObject s = obj(m.opt(i), "payload", "subscriptionStateEntity");
            if (s != null && s.has("subscribed")) return s.optBoolean("subscribed");
        }
        return null;
    }

    // ------------------------------------------------------------------ comments
    public static Page<Comment> comments(JSONObject root) {
        Page<Comment> p = new Page<Comment>();
        Map<String, JSONObject> ents = entities(root);
        Object body = contentsOf(root);
        walkComments(body, ents, p.items, new HashSet<String>());
        p.cont = pageCont(root);
        JSONObject hdr = findObj(body, "commentsHeaderRenderer");
        if (hdr != null) {
            p.countText = textAt(hdr, "countText");
            if (p.countText == null) p.countText = textAt(hdr, "commentsCount");
            p.createParams = findStr(hdr, "createCommentParams");
        }
        return p;
    }

    static Map<String, JSONObject> entities(JSONObject root) {
        Map<String, JSONObject> m = new HashMap<String, JSONObject>();
        JSONArray a = arr(root, "frameworkUpdates", "entityBatchUpdate", "mutations");
        if (a == null) return m;
        for (int i = 0; i < a.length(); i++) {
            JSONObject mu = a.optJSONObject(i);
            if (mu == null) continue;
            JSONObject pl = mu.optJSONObject("payload");
            if (pl == null) continue;
            Iterator<String> it = pl.keys();
            if (!it.hasNext()) continue;
            JSONObject v = pl.optJSONObject(it.next());
            if (v == null) continue;
            String k = mu.optString("entityKey", v.optString("key", null));
            if (k != null) m.put(k, v);
            String k2 = v.optString("key", null);
            if (k2 != null) m.put(k2, v);
        }
        return m;
    }

    static void walkComments(Object o, Map<String, JSONObject> ents, List<Comment> out, Set<String> seen) {
        if (o instanceof JSONObject) {
            JSONObject j = (JSONObject) o;
            Iterator<String> it = j.keys();
            while (it.hasNext()) {
                String k = it.next();
                if (isAd(k)) continue;
                Object v = j.opt(k);
                if (!(v instanceof JSONObject) && !(v instanceof JSONArray)) continue;
                Comment c = null;
                if (k.equals("commentThreadRenderer")) c = thread((JSONObject) v, ents);
                else if (k.equals("commentViewModel") && v instanceof JSONObject) c = fromVm((JSONObject) v, ents);
                else if (k.equals("commentRenderer") && v instanceof JSONObject) c = oldComment((JSONObject) v);
                else { walkComments(v, ents, out, seen); continue; }
                if (c != null && c.id != null && seen.add(c.id)) out.add(c);
            }
        } else if (o instanceof JSONArray) {
            JSONArray a = (JSONArray) o;
            for (int i = 0; i < a.length(); i++) walkComments(a.opt(i), ents, out, seen);
        }
    }

    static Comment thread(JSONObject t, Map<String, JSONObject> ents) {
        Comment c = null;
        JSONObject vm = t.optJSONObject("commentViewModel");
        if (vm != null) c = fromVm(vm, ents);
        if (c == null) { JSONObject old = findObj(t.opt("comment"), "commentRenderer"); if (old != null) c = oldComment(old); }
        if (c == null) return null;
        JSONObject rep = findObj(t.opt("replies"), "commentRepliesRenderer");
        if (rep != null) {
            String rc = lastItemCont(arr(rep, "contents"));
            if (rc == null) rc = cont(rep);
            c.repliesCont = rc;
        }
        return c;
    }

    static Comment fromVm(JSONObject vm, Map<String, JSONObject> ents) {
        if (vm.has("commentViewModel") && vm.optJSONObject("commentViewModel") != null) vm = vm.optJSONObject("commentViewModel");
        JSONObject e = ents.get(vm.optString("commentKey", ""));
        if (e == null) return null;
        Comment c = new Comment();
        JSONObject pr = e.optJSONObject("properties");
        c.id = str(pr, "commentId");
        if (c.id == null) c.id = vm.optString("commentId", null);
        c.text = textAt(pr, "content");
        c.published = str(pr, "publishedTime");
        JSONObject au = e.optJSONObject("author");
        c.author = str(au, "displayName");
        c.authorThumb = str(au, "avatarThumbnailUrl");
        c.authorChannelId = str(au, "channelId");
        c.byOwner = au != null && au.optBoolean("isCreator", false);
        JSONObject tb = e.optJSONObject("toolbar");
        JSONObject st = ents.get(vm.optString("toolbarStateKey", str(pr, "toolbarStateKey") == null ? "" : str(pr, "toolbarStateKey")));
        if (st != null) {
            c.liked = "TOOLBAR_LIKE_STATE_LIKED".equals(st.optString("likeState"));
            c.hearted = "TOOLBAR_HEART_STATE_HEARTED".equals(st.optString("heartState"));
        }
        c.likes = str(tb, c.liked ? "likeCountLiked" : "likeCountNotliked");
        if (c.likes != null && c.likes.trim().isEmpty()) c.likes = null;
        c.replyCount = count(str(tb, "replyCount"));
        c.pinned = vm.has("pinnedText");
        JSONObject sf = ents.get(vm.optString("toolbarSurfaceKey", ""));
        if (sf != null) {
            c.actionParamsLike = actionOf(sf.opt("likeCommand"));
            c.actionParamsUnlike = actionOf(sf.opt("unlikeCommand"));
            c.replyParams = findStr(sf.opt("replyCommand"), "createReplyParams");
        }
        if (c.replyParams == null) c.replyParams = findStr(vm, "createReplyParams");
        return c;
    }

    static String actionOf(Object cmd) {
        JSONObject pe = findObj(cmd, "performCommentActionEndpoint");
        if (pe != null) return pe.optString("action", null);
        JSONArray acts = arr(findObj(cmd, "performCommentActionEndpoint"), "actions");
        return acts == null ? null : acts.optString(0, null);
    }

    static Comment oldComment(JSONObject r) {
        Comment c = new Comment();
        c.id = r.optString("commentId", null);
        c.author = textAt(r, "authorText");
        c.authorThumb = thumb(r.opt("authorThumbnail"));
        c.authorChannelId = browseId(r.opt("authorEndpoint"));
        c.text = textAt(r, "contentText");
        c.published = textAt(r, "publishedTimeText");
        c.likes = textAt(r, "voteCount");
        c.replyCount = r.optInt("replyCount", 0);
        c.byOwner = r.optBoolean("authorIsChannelOwner", false);
        c.pinned = r.has("pinnedCommentBadge");
        c.liked = r.optBoolean("isLiked", false);
        c.hearted = findFirst(r.opt("actionButtons"), "creatorHeart") != null && findFirst(r, "isHearted") == Boolean.TRUE;
        c.replyParams = findStr(r.opt("actionButtons"), "createReplyParams");
        Object like = findFirst(r.opt("actionButtons"), "likeButton");
        c.actionParamsLike = findStr(get(like, "toggleButtonRenderer", "defaultServiceEndpoint"), "action");
        c.actionParamsUnlike = findStr(get(like, "toggleButtonRenderer", "toggledServiceEndpoint"), "action");
        return c;
    }

    /** "757" / "1,2 rb" / "3 jt" / "1.2K" -> int. */
    static int count(String s) {
        if (s == null) return 0;
        String t = s.trim().toLowerCase().replace('\u00a0', ' ');
        if (t.isEmpty()) return 0;
        double mul = 1;
        if (t.contains("rb") || t.endsWith("k")) mul = 1000; else if (t.contains("jt") || t.endsWith("m")) mul = 1000000;
        String num = t.replaceAll("[^0-9,.]", "");
        if (num.isEmpty()) return 0;
        try {
            if (mul > 1) return (int) (Double.parseDouble(num.replace(',', '.')) * mul);
            return Integer.parseInt(num.replace(".", "").replace(",", ""));
        } catch (Throwable e) { return 0; }
    }

    // ------------------------------------------------------------------ live chat
    public static ChatPage chat(JSONObject root) {
        ChatPage p = new ChatPage();
        JSONObject lcc = obj(root, "continuationContents", "liveChatContinuation");
        if (lcc == null) return p;
        JSONArray cs = lcc.optJSONArray("continuations");
        if (cs != null && cs.length() > 0) {
            JSONObject c0 = cs.optJSONObject(0);
            Iterator<String> it = c0 == null ? null : c0.keys();
            if (it != null && it.hasNext()) {
                JSONObject cd = c0.optJSONObject(it.next());
                if (cd != null) {
                    p.cont = cd.optString("continuation", null);
                    long ms = cd.optLong("timeoutMs", 0);
                    // invalidationContinuationData = youtube.com waits for a push (10 s timeout); we have no push -> poll every 4 s
                    long cap = c0.has("invalidationContinuationData") ? 4000 : 15000;
                    if (ms > 0) p.pollMs = Math.max(1000, Math.min(ms, cap));
                }
            }
        }
        JSONArray acts = lcc.optJSONArray("actions");
        if (acts != null) for (int i = 0; i < acts.length(); i++) {
            JSONObject item = obj(acts.opt(i), "addChatItemAction", "item");
            if (item == null) item = obj(findObj(acts.opt(i), "replayChatItemAction"), "actions", "0", "addChatItemAction", "item");
            if (item == null) continue;
            ChatMsg m = chatMsg(item);
            if (m != null) p.items.add(m);
        }
        JSONObject ap = lcc.optJSONObject("actionPanel");
        if (ap != null) {
            JSONObject inp = ap.optJSONObject("liveChatMessageInputRenderer");
            JSONObject send = inp == null ? null : findObj(inp, "sendLiveChatMessageEndpoint");
            if (send != null) p.sendParams = send.optString("params", null);
            if (p.sendParams == null) {
                String why = textAt(findObj(ap, "liveChatRestrictedParticipationRenderer"), "message");
                if (why == null) why = textAt(findObj(ap, "messageRenderer"), "text");
                if (why == null) why = textAt(findObj(ap, "buttonRenderer"), "text");
                p.sendBlockedReason = why;
            }
        }
        return p;
    }

    static ChatMsg chatMsg(JSONObject item) {
        Iterator<String> it = item.keys();
        if (!it.hasNext()) return null;
        String k = it.next();
        JSONObject r = item.optJSONObject(k);
        if (r == null) return null;
        boolean text = k.equals("liveChatTextMessageRenderer");
        boolean paid = k.equals("liveChatPaidMessageRenderer") || k.equals("liveChatPaidStickerRenderer");
        boolean member = k.equals("liveChatMembershipItemRenderer");
        if (!text && !paid && !member) return null;   // placeholders, engagement/system banners, tickers
        ChatMsg m = new ChatMsg();
        m.id = r.optString("id", null);
        m.author = textAt(r, "authorName");
        m.authorThumb = thumb(r.opt("authorPhoto"));
        m.text = textAt(r, "message");
        if (m.text == null && member) m.text = textAt(r, "headerSubtext");
        try { m.tsUsec = Long.parseLong(r.optString("timestampUsec", "0")); } catch (Throwable ignored) {}
        if (paid) { m.superChat = true; m.amount = textAt(r, "purchaseAmountText"); }
        if (member) m.member = true;
        JSONArray badges = r.optJSONArray("authorBadges");
        if (badges != null) for (int i = 0; i < badges.length(); i++) {
            JSONObject b = obj(badges.opt(i), "liveChatAuthorBadgeRenderer");
            if (b == null) continue;
            String ic = str(b, "icon", "iconType");
            if ("OWNER".equals(ic)) m.owner = true;
            else if ("MODERATOR".equals(ic)) m.moderator = true;
            else if (b.has("customThumbnail")) m.member = true;
        }
        return m;
    }

    // ------------------------------------------------------------------ channel
    public static Channel channel(JSONObject root, String id) {
        Channel c = new Channel(); c.id = id;
        JSONObject h = root == null ? null : root.optJSONObject("header");
        JSONObject ph = findObj(h, "pageHeaderViewModel");
        if (ph != null) {
            c.name = textAt(findObj(ph.opt("title"), "dynamicTextViewModel"), "text");
            c.thumb = thumb(findObj(ph.opt("image"), "avatarViewModel"));
            c.banner = thumb(findObj(ph.opt("banner"), "imageBannerViewModel"));
            JSONArray rows = arr(findObj(ph.opt("metadata"), "contentMetadataViewModel"), "metadataRows");
            if (rows != null) for (int i = 0; i < rows.length(); i++) {
                JSONArray parts = arr(rows.opt(i), "metadataParts");
                if (parts == null) continue;
                for (int k = 0; k < parts.length(); k++) {
                    String t = textAt(parts.opt(k), "text");
                    if (t == null) continue;
                    if (t.startsWith("@") && c.handle == null) c.handle = t;
                    else if (t.toLowerCase().contains("subscriber") && c.subs == null) c.subs = t;
                }
            }
            c.description = textAt(findObj(ph.opt("description"), "descriptionPreviewViewModel"), "description");
        }
        JSONObject c4 = findObj(h, "c4TabbedHeaderRenderer");
        if (c4 != null) {
            if (c.name == null) c.name = textAt(c4, "title");
            if (c.thumb == null) c.thumb = thumb(c4.opt("avatar"));
            if (c.banner == null) c.banner = thumb(c4.opt("banner"));
            if (c.subs == null) c.subs = textAt(c4, "subscriberCountText");
            if (c.handle == null) c.handle = textAt(c4, "channelHandleText");
        }
        JSONObject sb = findObj(h, "subscribeButtonRenderer");
        if (sb != null) c.subscribed = sb.optBoolean("subscribed", false);
        Boolean st = subState(root, id);
        if (st != null) c.subscribed = st;
        JSONObject md = obj(root, "metadata", "channelMetadataRenderer");
        if (md != null) {
            if (c.name == null) c.name = md.optString("title", null);
            if (c.description == null) c.description = md.optString("description", null);
            if (c.thumb == null) c.thumb = thumb(md.opt("avatar"));
            String ext = md.optString("externalId", null);
            if (ext != null) c.id = ext;
        }
        if (c.banner != null && c.banner.startsWith("//")) c.banner = "https:" + c.banner;
        return c;
    }

    /** Selected tab content of a browse response (channel videos tab, playlists). */
    static Object selectedTab(JSONObject root) {
        JSONArray tabs = arr(root, "contents", "twoColumnBrowseResultsRenderer", "tabs");
        if (tabs == null) return contentsOf(root);
        for (int i = 0; i < tabs.length(); i++) {
            JSONObject tr = obj(tabs.opt(i), "tabRenderer");
            if (tr == null) tr = obj(tabs.opt(i), "expandableTabRenderer");
            if (tr != null && tr.optBoolean("selected", false)) return tr.opt("content");
        }
        return contentsOf(root);
    }

    /** Params of a channel tab by its endpoint url suffix ("/videos"). null = not found. */
    static String tabParams(JSONObject root, String suffix) {
        JSONArray tabs = arr(root, "contents", "twoColumnBrowseResultsRenderer", "tabs");
        if (tabs == null) return null;
        for (int i = 0; i < tabs.length(); i++) {
            JSONObject tr = obj(tabs.opt(i), "tabRenderer");
            if (tr == null) continue;
            String url = str(tr, "endpoint", "commandMetadata", "webCommandMetadata", "url");
            if (url != null && url.endsWith(suffix)) return str(tr, "endpoint", "browseEndpoint", "params");
        }
        return null;
    }

    public static Page<Channel> channels(JSONObject root) {
        Page<Channel> p = new Page<Channel>();
        Set<String> seen = new HashSet<String>();
        Object body = contentsOf(root);
        for (String k : new String[]{"channelRenderer", "gridChannelRenderer"})
            for (Object o : findAll(body, k)) {
                JSONObject r = (JSONObject) (o instanceof JSONObject ? o : null);
                if (r == null) continue;
                Channel c = new Channel();
                c.id = r.optString("channelId", null);
                c.name = textAt(r, "title");
                c.thumb = thumb(r.opt("thumbnail"));
                String a = textAt(r, "subscriberCountText"), b = textAt(r, "videoCountText");
                // web puts the @handle into subscriberCountText and the subscriber count into videoCountText
                if (a != null && a.startsWith("@")) { c.handle = a; c.subs = b; } else { c.subs = a; }
                JSONObject sb = findObj(r.opt("subscriptionButton"), "subscribeButtonRenderer");
                if (sb == null) sb = findObj(r.opt("subscribeButton"), "subscribeButtonRenderer");
                c.subscribed = sb == null || sb.optBoolean("subscribed", true);
                if (c.id != null && seen.add(c.id)) p.items.add(c);
            }
        p.cont = pageCont(root);
        return p;
    }

    /** guide endpoint: subscriptions section entries. */
    public static Page<Channel> guideChannels(JSONObject root) {
        Page<Channel> p = new Page<Channel>();
        JSONObject sec = findObj(root, "guideSubscriptionsSectionRenderer");
        if (sec == null) return p;
        Set<String> seen = new HashSet<String>();
        for (Object o : findAll(sec, "guideEntryRenderer")) {
            String id = browseId(get(o, "navigationEndpoint"));
            if (id == null || !id.startsWith("UC") || !seen.add(id)) continue;
            Channel c = new Channel();
            c.id = id;
            c.name = str(o, "formattedTitle", "simpleText");
            if (c.name == null) c.name = textAt(o, "title");
            c.thumb = thumb(get(o, "thumbnail"));
            c.subscribed = true;
            p.items.add(c);
        }
        return p;
    }

    // ------------------------------------------------------------------ shorts
    public static Page<Video> reelSequence(JSONObject root) {
        Page<Video> p = new Page<Video>();
        JSONArray es = root == null ? null : root.optJSONArray("entries");
        if (es != null) for (int i = 0; i < es.length(); i++) {
            JSONObject e = es.optJSONObject(i);
            if (e == null || findFirst(e, "adClientParams") != null || findFirst(e, "adSlotRenderer") != null) continue;
            JSONObject rw = findObj(e.opt("command"), "reelWatchEndpoint");
            if (rw == null) continue;
            Video v = new Video();
            v.shorts = true;
            v.id = rw.optString("videoId", null);
            if (v.id == null) continue;
            v.thumb = thumb(rw.opt("thumbnail"));
            JSONObject vd = obj(rw, "unserializedPrefetchData", "playerResponse", "videoDetails");
            if (vd != null) {
                v.title = vd.optString("title", null);
                v.channel = vd.optString("author", null);
                v.channelId = vd.optString("channelId", null);
                String vc = vd.optString("viewCount", null);
                if (vc != null) v.views = vc;
                v.live = vd.optBoolean("isLive", false);
            }
            p.items.add(v);
        }
        p.cont = str(root, "continuationEndpoint", "continuationCommand", "token");
        return p;
    }

    /** sequenceParams for reel/reel_watch_sequence from a seed short (same bytes as youtube.com/shorts/ID). */
    public static String seqParams(String videoId) {
        try {
            byte[] id = videoId.getBytes("UTF-8");
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            b.write(0x0a); b.write(id.length); b.write(id);
            b.write(new byte[]{0x2a, 0x02, 0x18, 0x0c});
            return b64(b.toByteArray());
        } catch (Throwable t) { return null; }
    }

    static String b64(byte[] d) {
        final String A = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < d.length; i += 3) {
            int n = (d[i] & 0xff) << 16 | (i + 1 < d.length ? (d[i + 1] & 0xff) << 8 : 0) | (i + 2 < d.length ? d[i + 2] & 0xff : 0);
            sb.append(A.charAt(n >> 18 & 63)).append(A.charAt(n >> 12 & 63));
            sb.append(i + 1 < d.length ? A.charAt(n >> 6 & 63) : '=');
            sb.append(i + 2 < d.length ? A.charAt(n & 63) : '=');
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ account / playlists
    public static Account account(JSONObject root) {
        JSONObject h = findObj(root, "activeAccountHeaderRenderer");
        if (h == null) return null;
        Account a = new Account();
        a.name = textAt(h, "accountName");
        a.email = textAt(h, "email");
        a.handle = textAt(h, "channelHandle");
        a.thumb = thumb(h.opt("accountPhoto"));
        for (Object o : findAll(root, "browseEndpoint")) {
            String id = str(o, "browseId");
            if (id != null && id.startsWith("UC")) { a.channelId = id; break; }
        }
        if (a.email == null) a.email = anyEmail(root);
        return a;
    }

    static final java.util.regex.Pattern EMAIL = java.util.regex.Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");

    /** First e-mail-looking string in a response (accounts_list byline etc.). */
    static String anyEmail(Object o) {
        if (o instanceof String) {
            java.util.regex.Matcher m = EMAIL.matcher((String) o);
            return m.find() ? m.group() : null;
        }
        if (o instanceof JSONObject) {
            Iterator<String> it = ((JSONObject) o).keys();
            while (it.hasNext()) { String r = anyEmail(((JSONObject) o).opt(it.next())); if (r != null) return r; }
        } else if (o instanceof JSONArray) {
            JSONArray a = (JSONArray) o;
            for (int i = 0; i < a.length(); i++) { String r = anyEmail(a.opt(i)); if (r != null) return r; }
        }
        return null;
    }

    /** account/accounts_list: e-mail of the selected account. */
    public static String selectedEmail(JSONObject root) {
        for (Object o : findAll(root, "accountItem")) {
            if (o instanceof JSONObject && ((JSONObject) o).optBoolean("isSelected", false)) {
                String e = anyEmail(o);
                if (e != null) return e;
            }
        }
        for (Object o : findAll(root, "accountItemRenderer")) {
            if (o instanceof JSONObject && ((JSONObject) o).optBoolean("isSelected", false)) {
                String e = anyEmail(o);
                if (e != null) return e;
            }
        }
        return null;
    }

    public static List<Playlist> addToPlaylists(JSONObject root) {
        List<Playlist> out = new java.util.ArrayList<Playlist>();
        for (Object o : findAll(root, "playlistAddToOptionRenderer")) {
            Playlist p = new Playlist();
            p.id = str(o, "playlistId");
            p.title = textAt(o, "title");
            p.containsVideo = "ALL".equals(str(o, "containsSelectedVideos"));
            p.isWL = "WL".equals(p.id);
            if (p.id != null) out.add(p);
        }
        return out;
    }

    /** create_comment(_reply) response -> the new comment (or null). */
    public static Comment createdComment(JSONObject root) {
        Map<String, JSONObject> ents = entities(root);
        List<Comment> l = new java.util.ArrayList<Comment>();
        JSONArray a = root == null ? null : root.optJSONArray("actions");
        walkComments(a, ents, l, new HashSet<String>());
        return l.isEmpty() ? null : l.get(0);
    }

    /** suggestqueries JSONP -> suggestions. */
    public static List<String> suggestions(String body) {
        List<String> out = new java.util.ArrayList<String>();
        if (body == null) return out;
        try {
            int a = body.indexOf('('), b = body.lastIndexOf(')');
            String js = a >= 0 && b > a ? body.substring(a + 1, b) : body;
            JSONArray arr = new JSONArray(js);
            JSONArray list = arr.optJSONArray(1);
            if (list != null) for (int i = 0; i < list.length(); i++) {
                Object x = list.opt(i);
                String s = x instanceof JSONArray ? ((JSONArray) x).optString(0, null) : x instanceof String ? (String) x : null;
                if (s != null) out.add(s);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    /** YouTube error text of a failed response, if any. */
    public static String errorText(JSONObject r) {
        if (r == null) return null;
        String m = str(r, "error", "message");
        if (m != null) return m;
        return null;
    }
}
