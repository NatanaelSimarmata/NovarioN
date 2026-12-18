package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import com.novarion.app.nv.Nv140Yt.*;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** 1.03 vc40 — InnerTube WEB client (owner: worker "core"). Signatures fixed by coordinator; bodies = core worker.
 *  All blocking, never throw. Uses the YouTube sign-in cookie (Nv140YtAuth). No ad endpoints/renderers ever used.
 *  Transport: Nv140CoreHttp (WEB client, hl=id gl=ID, cookie + SAPISIDHASH). Parsing: Nv140CoreParse. */
public final class Nv140YtApi {
    private Nv140YtApi() {}

    static final String TAG = "NvYt140";
    static final String K_VD = "nv140_vd", K_CV = "nv140_cv", K_CVT = "nv140_cv_t";
    static volatile boolean cvChecked;

    static {
        Nv105T.p("yc140_net", "No internet connection", "Tidak ada koneksi internet", "Pas de connexion Internet", "Nincs internetkapcsolat", "インターネットに接続できません", "沒有網絡連線");
        Nv105T.p("yc140_auth", "Sign in to YouTube first", "Masuk ke YouTube dulu", "Connectez-vous d'abord à YouTube", "Előbb jelentkezz be a YouTube-ba", "先にYouTubeにログインしてください", "請先登入 YouTube");
        Nv105T.p("yc140_expired", "YouTube session ended, sign in again", "Sesi YouTube berakhir, masuk ulang", "Session YouTube expirée, reconnectez-vous", "A YouTube-munkamenet lejárt, jelentkezz be újra", "YouTubeのセッションが切れました。再ログインしてください", "YouTube 工作階段已結束，請重新登入");
        Nv105T.p("yc140_busy", "Too many requests, try again later", "Terlalu banyak permintaan, coba lagi nanti", "Trop de requêtes, réessayez plus tard", "Túl sok kérés, próbáld később", "リクエストが多すぎます。後でもう一度お試しください", "請求過多，請稍後再試");
        Nv105T.p("yc140_fail", "YouTube refused the request (%s)", "YouTube menolak permintaan (%s)", "YouTube a refusé la requête (%s)", "A YouTube elutasította a kérést (%s)", "YouTubeがリクエストを拒否しました (%s)", "YouTube 拒絕了請求 (%s)");
        Nv105T.p("yc140_parse", "Could not read YouTube's answer", "Gagal membaca jawaban YouTube", "Réponse YouTube illisible", "Nem sikerült olvasni a YouTube válaszát", "YouTubeの応答を読み取れません", "無法讀取 YouTube 回應");
        Nv105T.p("yc140_nocomment", "Comments are turned off", "Komentar dinonaktifkan", "Commentaires désactivés", "A hozzászólások ki vannak kapcsolva", "コメントはオフになっています", "留言功能已關閉");
        Nv105T.p("yc140_noreply", "Can't reply to this comment", "Tidak bisa membalas komentar ini", "Impossible de répondre à ce commentaire", "Erre a hozzászólásra nem lehet válaszolni", "このコメントには返信できません", "無法回覆此留言");
        Nv105T.p("yc140_nochat", "Chat is not available", "Chat tidak tersedia", "Chat indisponible", "A csevegés nem érhető el", "チャットは利用できません", "聊天室無法使用");
        Nv105T.p("yc140_nohist", "Could not remove from history", "Gagal menghapus dari histori", "Impossible de retirer de l'historique", "Nem sikerült törölni az előzményekből", "履歴から削除できませんでした", "無法從記錄中移除");
        Nv105T.p("yc140_empty", "Text is empty", "Teks masih kosong", "Texte vide", "Üres a szöveg", "テキストが空です", "文字是空的");
    }

    static String t(String k) { return Nv105T.t(k); }

    // ------------------------------------------------------------------ plumbing
    static SharedPreferences prefs() { return NvCtx.prefs(); }

    static Nv140CoreHttp.Session session(Context c, boolean needAuth) {
        Nv157Yt.apply();   // r6-yt hl/gl/timezone from Pengaturan › Negara konten (+ app language)
        String ck = null;
        try { ck = Nv140YtAuth.cookie(c); } catch (Throwable ignored) {}
        if (needAuth && ck == null) return null;
        String vd = null;
        try { vd = prefs().getString(K_VD, null); } catch (Throwable ignored) {}
        Nv140CoreHttp.Session s = new Nv140CoreHttp.Session(ck, vd);
        ensureVersion(s);
        return s;
    }

    /** Client version: saved one, refreshed from youtube.com at most every 3 days (old versions keep working for months). */
    static void ensureVersion(Nv140CoreHttp.Session s) {
        if (cvChecked) return;
        cvChecked = true;
        try {
            SharedPreferences p = prefs();
            String cv = p.getString(K_CV, null);
            long at = p.getLong(K_CVT, 0);
            if (cv != null && cv.compareTo(Nv140CoreHttp.CV) > 0) Nv140CoreHttp.CV = cv;
            if (System.currentTimeMillis() - at > 3L * 86400000L || s.visitorData == null) {
                if (Nv140CoreHttp.refreshVersion(s))
                    p.edit().putString(K_CV, Nv140CoreHttp.CV).putLong(K_CVT, System.currentTimeMillis()).apply();
                if (s.visitorData != null) p.edit().putString(K_VD, s.visitorData).apply();
            }
        } catch (Throwable t) { Log.w(TAG, "cv", t); }
    }

    static void keepVd(Nv140CoreHttp.Session s) {
        try {
            if (s != null && s.visitorData != null && !s.visitorData.equals(prefs().getString(K_VD, null)))
                prefs().edit().putString(K_VD, s.visitorData).apply();
        } catch (Throwable ignored) {}
    }

    /** Raw call result: either json or an error. */
    static final class Call { JSONObject j; String code, err; }

    static Call call(Context c, String ep, JSONObject body, boolean needAuth) {
        Call r = new Call();
        Nv140CoreHttp.Session s = session(c, needAuth);
        if (s == null) { r.code = "auth"; r.err = t("yc140_auth"); return r; }
        JSONObject j = Nv140CoreHttp.post(ep, body, s);
        keepVd(s);
        if (j == null) { r.code = "net"; r.err = t("yc140_net"); return r; }
        int code = j.optInt("_code", 200);
        if (code == 401 || (code == 403 && s.cookie != null)) {
            Log.w(TAG, ep + " " + code + " " + Nv140CoreParse.errorText(j));
            r.code = "auth"; r.err = t("yc140_expired"); return r;
        }
        if (code == 429) { r.code = "net"; r.err = t("yc140_busy"); return r; }
        if (code >= 400) {
            Log.w(TAG, ep + " " + code + " " + Nv140CoreParse.errorText(j));
            r.code = "net"; r.err = Nv105T.f("yc140_fail", String.valueOf(code)); return r;
        }
        r.j = j;
        return r;
    }

    static <T> Res<T> fail(Call k) { return Res.err(k.code, k.err); }

    static JSONObject o() { return new JSONObject(); }

    static JSONObject browseBody(String browseId, String params, String cont) throws org.json.JSONException {
        JSONObject b = new JSONObject();
        if (cont != null) b.put("continuation", Nv140CoreJson.unq(cont));
        else { b.put("browseId", browseId); if (params != null) b.put("params", Nv140CoreJson.unq(params)); }
        return b;
    }

    static Res<Page<Video>> browseVideos(Context c, String browseId, String params, String cont, boolean auth) {
        try {
            Call k = call(c, "browse", browseBody(browseId, params, cont), auth);
            if (k.j == null) return fail(k);
            Page<Video> p = Nv140CoreParse.videos(cont == null ? Nv140CoreParse.selectedTab(k.j) : Nv140CoreParse.contentsOf(k.j));
            if (p.cont == null) p.cont = Nv140CoreParse.pageCont(k.j);
            if (!"FEhistory".equals(browseId)) for (Video v : p.items) v.feedbackToken = null;   // only history tokens mean "remove"
            return Res.ok(p);
        } catch (Throwable t) { Log.w(TAG, "browse " + browseId, t); return Res.err("parse", t("yc140_parse")); }
    }

    // ------------------------------------------------------------------ feeds
    /** Beranda (FEwhat_to_watch). cont may also be a chip continuation from Page.chipConts. Without a YouTube login
     *  (or with watch history off) YouTube returns an empty home; Page.note then carries YouTube's own message. */
    public static Res<Page<Video>> home(Context c, String cont) {
        if (Nv157Yt.mine(cont)) return Nv157Yt.more(c, cont);   // r6-yt filler continuation
        try {
            Call k = call(c, "browse", browseBody("FEwhat_to_watch", null, cont), false);
            if (k.j == null) return fail(k);
            Page<Video> p = Nv140CoreParse.home(k.j);
            if (cont == null) { Nv157Yt.loaded(); if (p.items.isEmpty()) p = Nv157Yt.fill(c, p); }   // r6-yt empty Beranda filler
            return Res.ok(p);
        } catch (Throwable t) { Log.w(TAG, "home", t); return Res.err("parse", t("yc140_parse")); }
    }

    public static Res<Page<Video>> subscriptionsFeed(Context c, String cont) { return browseVideos(c, "FEsubscriptions", null, cont, true); }

    public static Res<Page<Channel>> subscribedChannels(Context c, String cont) {
        try {
            Call k = call(c, "browse", browseBody("FEchannels", null, cont), true);
            if (k.j == null) return fail(k);
            Page<Channel> p = Nv140CoreParse.channels(k.j);
            if (p.items.isEmpty() && cont == null) {
                Call g = call(c, "guide", o(), true);
                if (g.j != null) { Page<Channel> gp = Nv140CoreParse.guideChannels(g.j); if (!gp.items.isEmpty()) return Res.ok(gp); }
            }
            return Res.ok(p);
        } catch (Throwable t) { Log.w(TAG, "channels", t); return Res.err("parse", t("yc140_parse")); }
    }

    public static Res<Page<Video>> history(Context c, String cont) { return browseVideos(c, "FEhistory", null, cont, true); }
    /** Removes one item from the YouTube watch history (Video.feedbackToken from history()). added by core */
    public static Res<Boolean> removeHistory(Context c, Video v) {
        try {
            if (v == null || v.feedbackToken == null) return Res.err("rules", t("yc140_nohist"));
            JSONObject b = new JSONObject().put("feedbackTokens", new JSONArray().put(v.feedbackToken))
                    .put("isFeedbackTokenUnencrypted", false).put("shouldMerge", false);
            Call k = call(c, "feedback", b, true);
            if (k.j == null) return fail(k);
            JSONArray fr = k.j.optJSONArray("feedbackResponses");
            boolean ok = fr == null || fr.length() == 0 || fr.optJSONObject(0) == null || fr.optJSONObject(0).optBoolean("isProcessed", true);
            return ok ? Res.ok(Boolean.TRUE) : Res.err("rules", t("yc140_nohist"));
        } catch (Throwable t) { return Res.err("parse", t("yc140_parse")); }
    }

    public static Res<Page<Video>> watchLater(Context c, String cont) { return browseVideos(c, "VLWL", null, cont, true); }
    public static Res<Page<Video>> liked(Context c, String cont) { return browseVideos(c, "VLLL", null, cont, true); }

    public static Res<Page<Video>> search(Context c, String query, String cont) { return search(c, query, null, cont); }

    /** Search with raw InnerTube filter params (e.g. "EgJAAQ==" = live now; null = none). added by core */
    public static Res<Page<Video>> search(Context c, String query, String params, String cont) {
        try {
            JSONObject b = new JSONObject();
            if (cont != null) b.put("continuation", Nv140CoreJson.unq(cont));
            else {
                if (query == null || query.trim().isEmpty()) return Res.err("parse", t("yc140_empty"));
                b.put("query", query.trim());
                if (params != null) b.put("params", Nv140CoreJson.unq(params));
            }
            Call k = call(c, "search", b, false);
            if (k.j == null) return fail(k);
            Page<Video> p = Nv140CoreParse.videos(Nv140CoreParse.contentsOf(k.j));
            p.cont = Nv140CoreParse.pageCont(k.j);
            return Res.ok(p);
        } catch (Throwable t) { Log.w(TAG, "search", t); return Res.err("parse", t("yc140_parse")); }
    }

    public static Res<List<String>> suggest(Context c, String prefix) {
        try {
            if (prefix == null || prefix.trim().isEmpty()) return Res.ok((List<String>) new java.util.ArrayList<String>());
            String url = "https://suggestqueries-clients6.youtube.com/complete/search?client=youtube&ds=yt&hl=" + Nv157Yt.hl() + "&gl=" + Nv157Yt.gl().toLowerCase(java.util.Locale.ROOT) + "&q="   // r6-yt
                    + java.net.URLEncoder.encode(prefix, "UTF-8");
            String body = Nv140CoreHttp.get(url, null);
            if (body == null) return Res.err("net", t("yc140_net"));
            return Res.ok(Nv140CoreParse.suggestions(body));
        } catch (Throwable t) { return Res.err("parse", t("yc140_parse")); }
    }

    // ------------------------------------------------------------------ channel
    static final java.util.Map<String, String> VIDEO_TAB = new java.util.concurrent.ConcurrentHashMap<String, String>();
    static final java.util.Map<String, String[]> CH_NAME = new java.util.concurrent.ConcurrentHashMap<String, String[]>();
    static final String VIDEOS_PARAMS = "EgZ2aWRlb3PyBgQKAjoA";

    public static Res<Channel> channel(Context c, String channelId) {
        try {
            Call k = call(c, "browse", browseBody(channelId, null, null), false);
            if (k.j == null) return fail(k);
            Channel ch = Nv140CoreParse.channel(k.j, channelId);
            String vp = Nv140CoreParse.tabParams(k.j, "/videos");
            if (vp != null) VIDEO_TAB.put(channelId, vp);
            if (ch.name != null) CH_NAME.put(channelId, new String[]{ch.name, ch.thumb});
            return Res.ok(ch);
        } catch (Throwable t) { Log.w(TAG, "channel", t); return Res.err("parse", t("yc140_parse")); }
    }

    public static Res<Page<Video>> channelVideos(Context c, String channelId, String cont) {
        String p = VIDEO_TAB.get(channelId);
        Res<Page<Video>> r = browseVideos(c, channelId, p == null ? VIDEOS_PARAMS : p, cont, false);
        if (r.ok) {   // the channel's own tab has no byline: fill it from the header
            String[] n = CH_NAME.get(channelId);
            for (Video v : r.v.items) {
                if (v.channelId == null) v.channelId = channelId;
                if (v.channel == null && n != null) { v.channel = n[0]; if (v.channelThumb == null) v.channelThumb = n[1]; }
            }
        }
        return r;
    }

    // ------------------------------------------------------------------ watch
    public static Res<Details> details(Context c, String videoId) {
        try {
            if (videoId == null) return Res.err("parse", t("yc140_parse"));
            JSONObject b = new JSONObject().put("videoId", videoId).put("racyCheckOk", true).put("contentCheckOk", true);
            Call k = call(c, "next", b, false);
            if (k.j == null) return fail(k);
            return Res.ok(Nv140CoreParse.details(k.j, videoId));
        } catch (Throwable t) { Log.w(TAG, "details", t); return Res.err("parse", t("yc140_parse")); }
    }

    public static Res<Page<Video>> related(Context c, String cont) {
        try {
            if (cont == null) return Res.ok(new Page<Video>());
            Call k = call(c, "next", new JSONObject().put("continuation", Nv140CoreJson.unq(cont)), false);
            if (k.j == null) return fail(k);
            Page<Video> p = Nv140CoreParse.videos(Nv140CoreParse.contentsOf(k.j));
            p.cont = Nv140CoreParse.pageCont(k.j);
            return Res.ok(p);
        } catch (Throwable t) { return Res.err("parse", t("yc140_parse")); }
    }

    /** Shorts: items after the first usually come WITHOUT title/channel (YouTube only prefetches the first);
     *  call details(c, short.id) for the visible short (works for Shorts too: title, channel, like, comments). */
    /** Shorts: first call videoId = seed (may be null for a fresh feed); returns next shorts.
     *  Without seed: one short from Beranda (signed in) or a "#shorts" search becomes the first item. */
    public static Res<Page<Video>> shorts(Context c, String seedVideoId, String cont) {
        try {
            Video first = null;
            JSONObject b = new JSONObject();
            if (cont != null) b.put("continuation", Nv140CoreJson.unq(cont));
            else {
                if (seedVideoId == null) {
                    first = seedShort(c);
                    if (first == null) return Res.err("net", t("yc140_net"));
                    seedVideoId = first.id;
                }
                b.put("sequenceParams", Nv140CoreParse.seqParams(seedVideoId));
            }
            Call k = call(c, "reel/reel_watch_sequence", b, false);
            if (k.j == null) return fail(k);
            Page<Video> p = Nv140CoreParse.reelSequence(k.j);
            if (first != null) p.items.add(0, first);
            return Res.ok(p);
        } catch (Throwable t) { Log.w(TAG, "shorts", t); return Res.err("parse", t("yc140_parse")); }
    }

    static Video seedShort(Context c) {
        try {
            Res<Page<Video>> h = home(c, null);
            if (h.ok) for (Video v : h.v.items) if (v.shorts) return v;
            Res<Page<Video>> s = search(c, "#shorts", null);
            if (s.ok) for (Video v : s.v.items) if (v.shorts) return v;
        } catch (Throwable ignored) {}
        return null;
    }

    // ------------------------------------------------------------------ comments
    /** cont = Details.commentsCont (page 1), Page.cont (next pages) or Comment.repliesCont (replies). */
    public static Res<Page<Comment>> comments(Context c, String cont) {
        try {
            if (cont == null) return Res.err("rules", t("yc140_nocomment"));
            Call k = call(c, "next", new JSONObject().put("continuation", Nv140CoreJson.unq(cont)), false);
            if (k.j == null) return fail(k);
            return Res.ok(Nv140CoreParse.comments(k.j));
        } catch (Throwable t) { Log.w(TAG, "comments", t); return Res.err("parse", t("yc140_parse")); }
    }

    public static Res<Comment> addComment(Context c, String videoId, String text) {
        try {
            if (text == null || text.trim().isEmpty()) return Res.err("parse", t("yc140_empty"));
            if (Nv140YtAuth.cookie(c) == null) return Res.err("auth", t("yc140_auth"));
            String params = null;
            Res<Details> d = details(c, videoId);
            if (d.ok && d.v.commentsCont == null) return Res.err("rules", t("yc140_nocomment"));
            if (d.ok) {
                Res<Page<Comment>> p = comments(c, d.v.commentsCont);
                if (p.ok) params = p.v.createParams;
            }
            if (params == null) params = defaultCreateParams(videoId);
            Call k = call(c, "comment/create_comment", new JSONObject().put("commentText", text.trim()).put("createCommentParams", Nv140CoreJson.unq(params)), true);
            if (k.j == null) return fail(k);
            String st = k.j.optString("status", "STATUS_SUCCEEDED");
            if (!"STATUS_SUCCEEDED".equals(st)) return Res.err("rules", Nv105T.f("yc140_fail", st));
            Comment cm = Nv140CoreParse.createdComment(k.j);
            if (cm == null) cm = local(text);
            cm.videoId = videoId;
            return Res.ok(cm);
        } catch (Throwable t) { Log.w(TAG, "addComment", t); return Res.err("parse", t("yc140_parse")); }
    }

    /** createCommentParams as youtube.com builds it: {2: videoId, 5: {1: 0}, 10: 1}. Used only when the header lacks it. */
    static String defaultCreateParams(String videoId) {
        try {
            byte[] id = videoId.getBytes("UTF-8");
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            b.write(0x12); b.write(id.length); b.write(id);
            b.write(new byte[]{0x2a, 0x02, 0x08, 0x00, 0x50, 0x01});
            return Nv140CoreParse.b64(b.toByteArray());
        } catch (Throwable t) { return null; }
    }

    static Comment local(String text) {
        Comment cm = new Comment();
        cm.id = "local-" + System.currentTimeMillis();
        cm.text = text.trim();
        cm.published = Nv105T.t("tx152_yt_justnow");
        Account a = cachedAccount;
        if (a != null) { cm.author = a.handle != null ? a.handle : a.name; cm.authorThumb = a.thumb; cm.authorChannelId = a.channelId; }
        return cm;
    }

    public static Res<Comment> reply(Context c, Comment parent, String text) {
        try {
            if (text == null || text.trim().isEmpty()) return Res.err("parse", t("yc140_empty"));
            if (parent == null || parent.replyParams == null) return Res.err("rules", t("yc140_noreply"));
            Call k = call(c, "comment/create_comment_reply", new JSONObject().put("commentText", text.trim()).put("createReplyParams", Nv140CoreJson.unq(parent.replyParams)), true);
            if (k.j == null) return fail(k);
            String st = k.j.optString("status", "STATUS_SUCCEEDED");
            if (!"STATUS_SUCCEEDED".equals(st)) return Res.err("rules", Nv105T.f("yc140_fail", st));
            Comment cm = Nv140CoreParse.createdComment(k.j);
            if (cm == null) cm = local(text);
            cm.videoId = parent.videoId;
            return Res.ok(cm);
        } catch (Throwable t) { Log.w(TAG, "reply", t); return Res.err("parse", t("yc140_parse")); }
    }

    /** Like / unlike a comment (Comment.actionParamsLike / Unlike, signed in only). added by core */
    public static Res<Boolean> likeComment(Context c, Comment cm, boolean on) {
        try {
            String a = cm == null ? null : (on ? cm.actionParamsLike : cm.actionParamsUnlike);
            if (a == null) return Res.err("auth", t("yc140_auth"));
            Call k = call(c, "comment/perform_comment_action", new JSONObject().put("actions", new JSONArray().put(Nv140CoreJson.unq(a))), true);
            if (k.j == null) return fail(k);
            return Res.ok(Boolean.TRUE);
        } catch (Throwable t) { return Res.err("parse", t("yc140_parse")); }
    }

    // ------------------------------------------------------------------ actions
    /** status: 1 like, -1 dislike, 0 remove. */
    public static Res<Boolean> rate(Context c, String videoId, int status) {
        try {
            String ep = status > 0 ? "like/like" : status < 0 ? "like/dislike" : "like/removelike";
            Call k = call(c, ep, new JSONObject().put("target", new JSONObject().put("videoId", videoId)), true);
            if (k.j == null) return fail(k);
            return Res.ok(Boolean.TRUE);
        } catch (Throwable t) { return Res.err("parse", t("yc140_parse")); }
    }

    public static Res<Boolean> subscribe(Context c, String channelId, boolean on) {
        try {
            JSONObject b = new JSONObject().put("channelIds", new JSONArray().put(channelId)).put("params", on ? "EgIIAhgA" : "CgIIAhgA");
            Call k = call(c, on ? "subscription/subscribe" : "subscription/unsubscribe", b, true);
            if (k.j == null) return fail(k);
            return Res.ok(Boolean.TRUE);
        } catch (Throwable t) { return Res.err("parse", t("yc140_parse")); }
    }

    public static Res<List<Playlist>> playlistsFor(Context c, String videoId) {
        try {
            JSONObject b = new JSONObject().put("videoIds", new JSONArray().put(videoId)).put("excludeWatchLater", false);
            Call k = call(c, "playlist/get_add_to_playlist", b, true);
            if (k.j == null) return fail(k);
            List<Playlist> l = Nv140CoreParse.addToPlaylists(k.j);
            boolean hasWL = false;
            for (Playlist p : l) if (p.isWL) { hasWL = true; p.title = Nv105T.t("yt140_wl"); }
            if (!hasWL) { Playlist wl = new Playlist(); wl.id = "WL"; wl.isWL = true; wl.title = Nv105T.t("yt140_wl"); l.add(0, wl); }
            return Res.ok(l);
        } catch (Throwable t) { Log.w(TAG, "playlistsFor", t); return Res.err("parse", t("yc140_parse")); }
    }

    /** playlistId "WL" = Tonton nanti. add==false removes. */
    public static Res<Boolean> saveTo(Context c, String playlistId, String videoId, boolean add) {
        try {
            String pid = playlistId != null && playlistId.startsWith("VL") ? playlistId.substring(2) : playlistId;
            JSONObject act = add ? new JSONObject().put("action", "ACTION_ADD_VIDEO").put("addedVideoId", videoId)
                    : new JSONObject().put("action", "ACTION_REMOVE_VIDEO_BY_VIDEO_ID").put("removedVideoId", videoId);
            JSONObject b = new JSONObject().put("playlistId", pid).put("actions", new JSONArray().put(act));
            Call k = call(c, "browse/edit_playlist", b, true);
            if (k.j == null) return fail(k);
            String st = k.j.optString("status", "STATUS_SUCCEEDED");
            if (!"STATUS_SUCCEEDED".equals(st)) return Res.err("rules", Nv105T.f("yc140_fail", st));
            return Res.ok(Boolean.TRUE);
        } catch (Throwable t) { return Res.err("parse", t("yc140_parse")); }
    }

    public static Res<Playlist> createPlaylist(Context c, String title, String videoId) {
        try {
            if (title == null || title.trim().isEmpty()) return Res.err("parse", t("yc140_empty"));
            JSONObject b = new JSONObject().put("title", title.trim()).put("privacyStatus", "PRIVATE");
            if (videoId != null) b.put("videoIds", new JSONArray().put(videoId));
            Call k = call(c, "playlist/create", b, true);
            if (k.j == null) return fail(k);
            String id = k.j.optString("playlistId", null);
            if (id == null) return Res.err("parse", t("yc140_parse"));
            Playlist p = new Playlist(); p.id = id; p.title = title.trim(); p.containsVideo = videoId != null; p.count = videoId != null ? "1" : "0";
            return Res.ok(p);
        } catch (Throwable t) { return Res.err("parse", t("yc140_parse")); }
    }

    // ------------------------------------------------------------------ live chat
    /** cont = Details.liveChatCont first, then ChatPage.cont; poll again after ChatPage.pollMs. */
    public static Res<ChatPage> liveChat(Context c, String cont) {
        try {
            if (cont == null) return Res.err("rules", t("yc140_nochat"));
            Call k = call(c, "live_chat/get_live_chat", new JSONObject().put("continuation", Nv140CoreJson.unq(cont)), false);
            if (k.j == null) return fail(k);
            if (Nv140CoreJson.obj(k.j, "continuationContents", "liveChatContinuation") == null) return Res.err("rules", t("yc140_nochat"));
            return Res.ok(Nv140CoreParse.chat(k.j));
        } catch (Throwable t) { Log.w(TAG, "chat", t); return Res.err("parse", t("yc140_parse")); }
    }

    public static Res<Boolean> sendChat(Context c, String sendParams, String text) {
        try {
            if (text == null || text.trim().isEmpty()) return Res.err("parse", t("yc140_empty"));
            if (sendParams == null) return Res.err("rules", t("yc140_nochat"));
            JSONObject b = new JSONObject().put("params", Nv140CoreJson.unq(sendParams))
                    .put("richMessage", new JSONObject().put("textSegments", new JSONArray().put(new JSONObject().put("text", text.trim()))))
                    .put("clientMessageId", "nv" + Long.toHexString(System.nanoTime()) + Integer.toHexString((int) (Math.random() * 0xffff)));
            Call k = call(c, "live_chat/send_message", b, true);
            if (k.j == null) return fail(k);
            return Res.ok(Boolean.TRUE);
        } catch (Throwable t) { return Res.err("parse", t("yc140_parse")); }
    }

    // ------------------------------------------------------------------ account / player
    static volatile Account cachedAccount;

    public static Res<Account> account(Context c) {
        try {
            Call k = call(c, "account/account_menu", o(), true);
            if (k.j == null) return fail(k);
            Account a = Nv140CoreParse.account(k.j);
            if (a == null) return Res.err("auth", t("yc140_expired"));
            if (a.email == null) {
                Call l = call(c, "account/accounts_list", o(), true);
                if (l.j != null) a.email = Nv140CoreParse.selectedEmail(l.j);
            }
            cachedAccount = a;
            return Res.ok(a);
        } catch (Throwable t) { Log.w(TAG, "account", t); return Res.err("parse", t("yc140_parse")); }
    }

    /** Raw /player JSON (WEB/other client) for the stream worker; may be used by Nv140YtStream.
     *  Ad fields (adPlacements, playerAds, adSlots, adBreakHeartbeatParams) are removed before returning. */
    public static Res<JSONObject> playerJson(Context c, String videoId) {
        try {
            JSONObject b = new JSONObject().put("videoId", videoId).put("racyCheckOk", true).put("contentCheckOk", true)
                    .put("playbackContext", new JSONObject().put("contentPlaybackContext", new JSONObject().put("html5Preference", "HTML5_PREF_WANTS")));
            Call k = call(c, "player", b, false);
            if (k.j == null) return fail(k);
            for (String a : new String[]{"adPlacements", "playerAds", "adSlots", "adBreakHeartbeatParams", "adParams"}) k.j.remove(a);
            return Res.ok(k.j);
        } catch (Throwable t) { return Res.err("parse", t("yc140_parse")); }
    }
}
