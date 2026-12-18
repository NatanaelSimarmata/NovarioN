package com.novarion.app.nv;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.12 vc49 (worker ly, task 7) — our extra lyrics providers (free, no login, no key, no cookies).
 * Verified live from the VM on 2026-12-11 (NOTES-149-ly.md): NetEase (word yrc / line LRC), QQ Music (line),
 * JOOX (line), lyrics.ovh (plain), JioSaavn (plain).
 * 251 (1.33, NOTES-251-lirik20.md): + Lrcmux (word via Deezer/Musixmatch; duplicate upstream results rejected),
 * Megalobiz (line, official free API, no key), Genius (plain, public search + song page), and NovarioN AI
 * (plain, existing Firebase AI Logic / Gemini path Nv142Ai.generate, quota-counted like Chord AI) as the
 * LAST fallback — the walk only calls it when all 20 others failed; manual panel pick is explicit.
 *
 * Called from the smali glue class Nv149LyGlue (implements com.metrolist.music.lyrics.LyricsProvider, written by
 * patch149_ly.py because "getLyrics-bMdYcbs" can't be declared in Java): getLyrics-bMdYcbs -> lyrics(...).
 * Blocking; the app's lyrics engine calls providers on its IO coroutine scope. Main thread -> null (never block UI).
 * Result: lyrics text (LRC with optional word rows, or plain) or null (= Result.failure in the glue).
 */
public final class Nv149LyNet {
    private Nv149LyNet() {}

    static final String TAG = "Nv149Ly";
    static final String UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36";

    // 258: honest, specific NovarioN AI lyrics failure reasons. The provider interface can only
    // return lyrics-or-null (null = "Lyrics not found" in the glue), so without these every AI
    // failure — quota, login, App Check, timeout, refusal — looked like "Tidak ditemukan /
    // tidak ada internet" even with working internet (Nova 1.34). ai() now toasts the real
    // reason (and logs the classify code); the sheet row itself still shows Missing/Failed.
    static {
        try {
            Nv105T.p("ly258_ai_offline", "NovarioN AI: no internet connection, so AI lyrics can't be fetched (not counted).",
                    "NovarioN AI: tidak ada koneksi internet, lirik AI tidak bisa diambil (tidak dihitung).",
                    "NovarioN AI : pas de connexion Internet, paroles IA impossibles (non compté).",
                    "NovarioN AI: nincs internet, az AI-dalszöveg nem kérhető le (nem számít bele).",
                    "NovarioN AI:インターネット接続がないため AI 歌詞を取得できません(回数に含まれません)。",
                    "NovarioN AI:沒有網路連線,無法取得 AI 歌詞(不計次數)。");
            Nv105T.p("ly258_ai_login", "NovarioN AI: log in to your NovarioN/Google account first, then try the AI lyrics again.",
                    "NovarioN AI: masuk dulu ke akun NovarioN/Google-mu, lalu coba lirik AI lagi.",
                    "NovarioN AI : connecte-toi d'abord à ton compte NovarioN/Google, puis réessaie.",
                    "NovarioN AI: előbb jelentkezz be a NovarioN/Google-fiókodba, majd próbáld újra.",
                    "NovarioN AI:まず NovarioN/Google アカウントにログインしてから再試行してください。",
                    "NovarioN AI:請先登入 NovarioN/Google 帳號,再重試 AI 歌詞。");
            Nv105T.p("ly258_ai_appcheck", "NovarioN AI: app verification (App Check) was rejected. Try again later; if it keeps happening, update the app.",
                    "NovarioN AI: verifikasi aplikasi (App Check) ditolak. Coba lagi nanti; kalau terus begitu, perbarui aplikasi.",
                    "NovarioN AI : vérification de l'app (App Check) refusée. Réessaie plus tard ou mets l'app à jour.",
                    "NovarioN AI: az app-ellenőrzést (App Check) elutasították. Próbáld később, vagy frissítsd az appot.",
                    "NovarioN AI:アプリ認証(App Check)が拒否されました。後で再試行するか、アプリを更新してください。",
                    "NovarioN AI:應用程式驗證(App Check)被拒絕。請稍後再試,或更新應用程式。");
            Nv105T.p("ly258_ai_timeout", "NovarioN AI: the AI took too long to answer (timeout, not counted). Try again.",
                    "NovarioN AI: AI terlalu lama menjawab (timeout, tidak dihitung). Coba lagi ya.",
                    "NovarioN AI : l'IA a mis trop longtemps à répondre (délai dépassé, non compté). Réessaie.",
                    "NovarioN AI: az AI túl sokáig válaszolt (időtúllépés, nem számít bele). Próbáld újra.",
                    "NovarioN AI:AI の応答が遅すぎました(タイムアウト、回数に含まれません)。もう一度お試しください。",
                    "NovarioN AI:AI 回應太久(逾時,不計次數),請再試一次。");
            Nv105T.p("ly258_ai_net", "NovarioN AI: couldn't reach the AI server. Your internet may be fine — try again in a moment (not counted).",
                    "NovarioN AI: server AI tidak terjangkau. Internetmu mungkin baik-baik saja — coba lagi sebentar lagi (tidak dihitung).",
                    "NovarioN AI : serveur IA injoignable. Ton Internet va peut-être bien — réessaie dans un instant (non compté).",
                    "NovarioN AI: az AI-szerver nem érhető el. Az interneted rendben lehet — próbáld újra egy pillanat múlva (nem számít bele).",
                    "NovarioN AI:AI サーバーに接続できませんでした。ネットは正常かもしれません。少し待って再試行してください(回数に含まれません)。",
                    "NovarioN AI:無法連到 AI 伺服器。你的網路可能正常,請稍後再試(不計次數)。");
            Nv105T.p("ly258_ai_unknown", "NovarioN AI doesn't know this song's lyrics for sure, so it won't invent them (not counted).",
                    "NovarioN AI tidak tahu pasti lirik lagu ini, jadi tidak mengarangnya (tidak dihitung).",
                    "NovarioN AI ne connaît pas ces paroles avec certitude et ne les inventera pas (non compté).",
                    "NovarioN AI nem ismeri biztosan ennek a dalnak a szövegét, ezért nem találja ki (nem számít bele).",
                    "NovarioN AI はこの曲の歌詞を確実には知らないため、作りません(回数に含まれません)。",
                    "NovarioN AI 不確定這首歌的歌詞,因此不會編造(不計次數)。");
            Nv105T.p("ly258_ai_refused", "NovarioN AI can't provide this song's lyrics (blocked/refused by the AI, not counted).",
                    "NovarioN AI tidak bisa memberikan lirik lagu ini (diblokir/ditolak AI, tidak dihitung).",
                    "NovarioN AI ne peut pas fournir ces paroles (bloqué/refusé par l'IA, non compté).",
                    "NovarioN AI nem tudja megadni ennek a dalnak a szövegét (az AI blokkolta/elutasította, nem számít bele).",
                    "NovarioN AI はこの曲の歌詞を提供できません(AI にブロック/拒否されました、回数に含まれません)。",
                    "NovarioN AI 無法提供這首歌的歌詞(被 AI 封鎖/拒絕,不計次數)。");
            Nv105T.p("ly258_ai_cut", "NovarioN AI: the lyrics answer was cut off before it finished (not counted). Try again.",
                    "NovarioN AI: jawaban lirik terpotong sebelum selesai (tidak dihitung). Coba lagi ya.",
                    "NovarioN AI : la réponse a été coupée avant la fin (non compté). Réessaie.",
                    "NovarioN AI: a dalszöveg-válasz félbeszakadt (nem számít bele). Próbáld újra.",
                    "NovarioN AI:歌詞の回答が途中で切れました(回数に含まれません)。もう一度お試しください。",
                    "NovarioN AI:歌詞回答在完成前被截斷(不計次數),請再試一次。");
        } catch (Throwable ignored) {}
    }

    /** Display name for the glue's getName(). */
    public static String name(int k) {
        return k >= 0 && k < Nv149LyPure.K_COUNT ? Nv149LyPure.NEW_NAMES[k] : "Lyrics";
    }

    /** Hard budget of one provider call (the engine's coroutine timeouts can't stop blocking I/O, so we stop ourselves). */
    static final long BUDGET_MS = 6500;
    /** 321: Batak (tampil "Velora Lyrics") — KlikBatak lambat terukur 1,6-5,6 dtk/query dan
     *  Doding fallback berurutan sering kehabisan budget 6,5 dtk (Nova: lirik tidak muncul).
     *  Budget khusus 14 dtk + dua sumber ditanya paralel di batak(). */
    static final long BUDGET_BATAK_MS = 14000;
    /**
     * 251: AI generation is slower than an HTTP lookup; still hard-capped so the panel never hangs forever.
     * 258: 45 s -> 70 s. One AI lyrics call is config read + App Check (Play Integrity can take seconds)
     * + model fallback + generating a whole song; 45 s regularly cut a healthy request, and the player
     * sheet cut it at 9 s before that (Nv149Ly.fetchTimeoutMs). Callers wait AI_STEP_MS = 75 s, so this
     * budget fires first and its honest timeout toast is what the user sees.
     */
    static final long BUDGET_AI_MS = 70000;

    static final java.util.concurrent.ExecutorService POOL = java.util.concurrent.Executors.newCachedThreadPool(new java.util.concurrent.ThreadFactory() {
        public Thread newThread(Runnable r) { Thread t = new Thread(r, "nv149ly"); t.setDaemon(true); return t; }
    });

    /** Glue entry (blocking, at most BUDGET_MS / BUDGET_AI_MS). Never throws. null = not found / timeout. */
    public static String lyrics(final int k, final Context ctx, final String id, final String title, final String artist, final int durSec, final String album) {
        try {
            if (Looper.myLooper() == Looper.getMainLooper()) return null;
            // 258: the AI deadline travels with the call so a late answer (after this budget gave up
            // and the result is discarded) never burns daily quota in ai()'s commit.
            final long deadline = System.currentTimeMillis() + (k == Nv149LyPure.K_AI ? BUDGET_AI_MS
                    : k == Nv149LyPure.K_BATAK ? BUDGET_BATAK_MS : BUDGET_MS);
            java.util.concurrent.Future<String> f = POOL.submit(new java.util.concurrent.Callable<String>() {
                public String call() { return run(k, ctx, title, artist, durSec, album, deadline); }
            });
            try { return f.get(Math.max(1L, deadline - System.currentTimeMillis()), java.util.concurrent.TimeUnit.MILLISECONDS); }
            catch (java.util.concurrent.TimeoutException te) {
                f.cancel(true);
                Log.i(TAG, name(k) + " timeout");
                if (k == Nv149LyPure.K_AI) aiToast(ctx, "ly258_ai_timeout");
                return null;
            }
        } catch (Throwable e) {
            Log.w(TAG, "provider " + k + " " + e);
            return null;
        }
    }

    static String run(int k, Context ctx, String title, String artist, int durSec, String album, long deadline) {
        try {
            if (title == null || title.trim().length() == 0) return null;
            String t = Nv149LyPure.searchTitle(title);
            if (t.length() == 0) t = title.trim();
            String a = artist == null ? "" : artist;
            switch (k) {
                case Nv149LyPure.K_NETEASE: return netease(t, a, durSec);
                case Nv149LyPure.K_QQ: return qq(t, a, durSec);
                case Nv149LyPure.K_JOOX: return joox(t, a, durSec);
                case Nv149LyPure.K_OVH: return ovh(t, a);
                case Nv149LyPure.K_SAAVN: return saavn(t, a);
                case Nv149LyPure.K_LRCMUX: return lrcmux(t, a, durSec, album);
                case Nv149LyPure.K_MEGALOBIZ: return megalobiz(t, a, durSec);
                case Nv149LyPure.K_GENIUS: return genius(t, a);
                case Nv149LyPure.K_AI: return ai(ctx, title.trim(), a, album, durSec, deadline);
                case Nv149LyPure.K_BATAK: return batak(t, a, deadline);
                default: return null;
            }
        } catch (Throwable e) {
            Log.w(TAG, "provider " + k + " " + e);
            return null;
        }
    }

    // ------------------------------------------------------------------ HTTP
    /** Test seam only (qa149/ly/t/LiveNet fetches through curl on the VM); always null in the app. */
    interface Http { String get(String url, String referer); }
    static volatile Http testHttp;

    static String get(String url, String referer) { return get(url, referer, UA); }

    static String get(String url, String referer, String ua) {
        Http th = testHttp;
        if (th != null) return th.get(url, referer);
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(4000);
            c.setReadTimeout(5000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", ua == null ? UA : ua);
            c.setRequestProperty("Accept", "application/json, text/plain, */*");
            if (referer != null) c.setRequestProperty("Referer", referer);
            int code = c.getResponseCode();
            if (code != 200) { Log.i(TAG, "http " + code + " " + host(url)); return null; }
            InputStream in = c.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) {
                bo.write(b, 0, n);
                if (bo.size() > 2_000_000) break;
            }
            in.close();
            return new String(bo.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            Log.i(TAG, "get " + host(url) + " " + t);
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    static String host(String u) { try { return new URL(u).getHost(); } catch (Throwable t) { return "?"; } }

    static String enc(String s) { try { return URLEncoder.encode(s == null ? "" : s, "UTF-8"); } catch (Throwable t) { return ""; } }

    /** JSON object inside a JSONP / wrapped response. */
    static JSONObject obj(String s) {
        if (s == null) return null;
        int a = s.indexOf('{'), b = s.lastIndexOf('}');
        if (a < 0 || b <= a) return null;
        try { return new JSONObject(s.substring(a, b + 1)); } catch (Throwable t) { return null; }
    }

    static String query(String t, String a) {
        String fa = Nv149LyPure.firstArtist(a);
        return fa.length() > 0 ? t + " " + fa : t;
    }

    /** Artist check: empty wanted artist accepts; else any listed artist overlaps the wanted first artist. */
    static boolean artistOk(String want, JSONArray names) {
        String w = Nv149LyPure.norm(Nv149LyPure.firstArtist(want));
        if (w.length() == 0 || names == null || names.length() == 0) return true;
        for (int i = 0; i < names.length(); i++) {
            String g = Nv149LyPure.norm(names.optString(i, ""));
            if (g.length() > 0 && (g.contains(w) || w.contains(g))) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ NetEase Cloud Music
    static String netease(String t, String a, int dur) throws Exception {
        JSONObject r = obj(get("https://music.163.com/api/cloudsearch/pc?type=1&limit=10&s=" + enc(query(t, a)), "https://music.163.com/"));
        JSONArray songs = r == null || r.optJSONObject("result") == null ? null : r.optJSONObject("result").optJSONArray("songs");
        if (songs == null) return null;
        long id = -1;
        for (int i = 0; i < songs.length() && id < 0; i++) {
            JSONObject s = songs.optJSONObject(i);
            if (s == null || !Nv149LyPure.titleOk(t, s.optString("name"))) continue;
            JSONArray ar = s.optJSONArray("ar"), names = new JSONArray();
            if (ar != null) for (int j = 0; j < ar.length(); j++) names.put(ar.optJSONObject(j) == null ? "" : ar.optJSONObject(j).optString("name"));
            if (!artistOk(a, names)) continue;
            if (!Nv149LyPure.durOk(dur, s.optLong("dt") / 1000.0)) continue;
            id = s.optLong("id", -1);
        }
        if (id < 0) return null;
        JSONObject l = obj(get("https://music.163.com/api/song/lyric/v1?id=" + id + "&lv=-1&kv=-1&tv=-1&yv=-1", "https://music.163.com/"));
        if (l == null) return null;
        JSONObject y = l.optJSONObject("yrc");
        String word = y == null ? null : Nv149LyPure.yrcToApp(y.optString("lyric", ""));
        if (word != null) return word;
        JSONObject lrc = l.optJSONObject("lrc");
        return lrc == null ? null : Nv149LyPure.cleanLrc(lrc.optString("lyric", ""), t);
    }

    // ------------------------------------------------------------------ QQ Music
    static String qq(String t, String a, int dur) throws Exception {
        JSONObject r = obj(get("https://c.y.qq.com/soso/fcgi-bin/client_search_cp?format=json&p=1&n=10&cr=1&w=" + enc(query(t, a)), "https://y.qq.com/"));
        JSONObject data = r == null ? null : r.optJSONObject("data");
        JSONObject song = data == null ? null : data.optJSONObject("song");
        JSONArray list = song == null ? null : song.optJSONArray("list");
        if (list == null) return null;
        String mid = null;
        for (int i = 0; i < list.length() && mid == null; i++) {
            JSONObject s = list.optJSONObject(i);
            if (s == null || !Nv149LyPure.titleOk(t, s.optString("songname"))) continue;
            JSONArray si = s.optJSONArray("singer"), names = new JSONArray();
            if (si != null) for (int j = 0; j < si.length(); j++) names.put(si.optJSONObject(j) == null ? "" : si.optJSONObject(j).optString("name"));
            if (!artistOk(a, names)) continue;
            if (!Nv149LyPure.durOk(dur, s.optDouble("interval", 0))) continue;
            mid = s.optString("songmid", null);
        }
        if (mid == null || mid.length() == 0) return null;
        JSONObject l = obj(get("https://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg?format=json&nobase64=1&g_tk=5381&songmid=" + enc(mid), "https://y.qq.com/"));
        return l == null ? null : Nv149LyPure.cleanLrc(l.optString("lyric", ""), t);
    }

    // ------------------------------------------------------------------ JOOX
    static String joox(String t, String a, int dur) throws Exception {
        JSONObject r = obj(get("https://cache.api.joox.com/openjoox/v2/search_type?country=id&lang=id&type=0&key=" + enc(query(t, a)), null));
        JSONArray groups = r == null ? null : r.optJSONArray("tracks");
        if (groups == null) return null;
        String id = null;
        int seen = 0;
        for (int i = 0; i < groups.length() && id == null && seen < 12; i++) {
            Object g = groups.opt(i);
            JSONArray items = g instanceof JSONArray ? (JSONArray) g : new JSONArray().put(g);
            for (int j = 0; j < items.length() && id == null; j++, seen++) {
                JSONObject s = items.optJSONObject(j);
                if (s == null || !Nv149LyPure.titleOk(t, s.optString("name"))) continue;
                JSONArray al = s.optJSONArray("artist_list"), names = new JSONArray();
                if (al != null) for (int k = 0; k < al.length(); k++) names.put(al.optJSONObject(k) == null ? "" : al.optJSONObject(k).optString("name"));
                if (!artistOk(a, names)) continue;
                if (!Nv149LyPure.durOk(dur, s.optDouble("play_duration", 0))) continue;
                id = s.optString("id", null);
            }
        }
        if (id == null) return null;
        JSONObject l = obj(get("https://api.joox.com/web-fcgi-bin/web_lyric?lang=id&country=id&musicid=" + enc(id), null));
        String b64 = l == null ? "" : l.optString("lyric", "");
        if (b64.length() == 0) return null;
        String lrc = new String(Base64.decode(b64, Base64.DEFAULT), "UTF-8");
        return Nv149LyPure.cleanLrc(lrc, t);
    }

    // ------------------------------------------------------------------ lyrics.ovh (plain)
    static String ovh(String t, String a) throws Exception {
        String fa = Nv149LyPure.firstArtist(a);
        if (fa.length() == 0) return null;
        JSONObject r = obj(get("https://api.lyrics.ovh/v1/" + enc(fa).replace("+", "%20") + "/" + enc(t).replace("+", "%20"), null));
        return r == null ? null : Nv149LyPure.cleanPlain(r.optString("lyrics", ""));
    }

    // ------------------------------------------------------------------ JioSaavn (plain)
    static String saavn(String t, String a) throws Exception {
        JSONObject r = obj(get("https://www.jiosaavn.com/api.php?__call=search.getResults&_format=json&_marker=0&api_version=4&ctx=web6dot0&n=8&q=" + enc(query(t, a)), null));
        JSONArray res = r == null ? null : r.optJSONArray("results");
        if (res == null) return null;
        for (int i = 0; i < res.length(); i++) {
            JSONObject s = res.optJSONObject(i);
            if (s == null || !Nv149LyPure.titleOk(t, s.optString("title"))) continue;
            JSONObject mi = s.optJSONObject("more_info");
            if (mi == null || !"true".equals(mi.optString("has_lyrics"))) continue;
            JSONObject l = obj(get("https://www.jiosaavn.com/api.php?__call=lyrics.getLyrics&_format=json&ctx=web6dot0&api_version=4&lyrics_id=" + enc(s.optString("id")), null));
            String p = l == null ? null : Nv149LyPure.cleanPlain(l.optString("lyrics", ""));
            if (p != null) return p;
        }
        return null;
    }

    // ------------------------------------------------------------------ 251: Lrcmux (word; Deezer/Musixmatch only)
    /**
     * api.lrcmux.dev/get — free, no key (60 req/min per its docs). Asks word timing as JSON; the response is
     * {track{title,artist,duration}, meta{level,source{id,name}}, lines[{text,start,end,words[{text,start,end}]}]}
     * (ms). Duplicate upstreams NovarioN already asks directly are rejected (Nv149LyPure.lrcmuxDup), so this
     * step only adds Deezer/Musixmatch word sync. If the service ever answers LRC text instead of JSON, that
     * text is used as-is (still gated by the source check when JSON is present).
     */
    static String lrcmux(String t, String a, int dur, String album) throws Exception {
        StringBuilder u = new StringBuilder("https://api.lrcmux.dev/get?title=").append(enc(t))
                .append("&artist=").append(enc(Nv149LyPure.firstArtist(a)))
                .append("&format=json&level=word&sources=deezer,musixmatch");
        if (album != null && album.trim().length() > 0) u.append("&album=").append(enc(album.trim()));
        if (dur > 0) u.append("&duration=").append(dur);
        String raw = get(u.toString(), "https://lrcmux.dev/");
        if (raw == null) return null;
        JSONObject r = obj(raw);
        if (r == null) return Nv149LyPure.cleanLrc(raw, t);   // LRC-text answer
        JSONObject meta = r.optJSONObject("meta");
        if (meta != null && meta.optBoolean("instrumental", false)) return null;
        JSONObject src = meta == null ? null : meta.optJSONObject("source");
        String srcId = src == null ? null : src.optString("id", null);
        if (Nv149LyPure.lrcmuxDup(srcId)) { Log.i(TAG, "Lrcmux dup source " + srcId); return null; }
        JSONObject tr = r.optJSONObject("track");
        if (tr != null) {
            String tt = tr.optString("title", ""), ta = tr.optString("artist", "");
            if (tt.length() > 0 && !Nv149LyPure.titleOk(t, tt)) return null;
            if (ta.length() > 0 && !artistOk(a, new JSONArray().put(ta))) return null;
            double td = tr.optDouble("duration", 0);
            if (td > 10000) td = td / 1000.0;   // ms-shaped duration
            if (td > 0 && !Nv149LyPure.durOk(dur, td)) return null;
        }
        JSONArray lines = r.optJSONArray("lines");
        if (lines == null || lines.length() == 0) return null;
        StringBuilder out = new StringBuilder(), plain = new StringBuilder();
        int timed = 0;
        for (int i = 0; i < lines.length(); i++) {
            JSONObject ln = lines.optJSONObject(i);
            if (ln == null) continue;
            String text = ln.optString("text", "").trim();
            JSONArray words = ln.optJSONArray("words");
            StringBuilder wrow = new StringBuilder();
            if (words != null) {
                for (int j = 0; j < words.length(); j++) {
                    JSONObject w = words.optJSONObject(j);
                    if (w == null) continue;
                    String wt = w.optString("text", "").trim().replace("|", "/").replace(">", "").replace("<", "");
                    long ws = w.optLong("start", -1), we = w.optLong("end", -1);
                    if (wt.length() == 0 || ws < 0 || we < ws) continue;
                    if (wrow.length() > 0) wrow.append('|');
                    wrow.append(wt).append(':').append(Nv149LyPure.sec(ws)).append(':').append(Nv149LyPure.sec(we));
                }
            }
            if (text.length() == 0 && wrow.length() == 0) continue;
            if (text.length() > 0) plain.append(text).append('\n');
            long start = ln.optLong("start", -1);
            if (start < 0) continue;
            out.append(Nv149LyPure.lrcTime(start)).append(text).append('\n');
            if (wrow.length() > 0) out.append('<').append(wrow).append(">\n");
            timed++;
        }
        if (timed >= 3) return out.toString().trim();
        return Nv149LyPure.cleanPlain(plain.toString());   // level=none answer: honest plain, still beats AI
    }

    // ------------------------------------------------------------------ 251: Megalobiz (line, official free API)
    /**
     * api.megalobiz.com/api/public/v1 — free without a key (30/min, 1000/day per IP; fair use: descriptive
     * User-Agent, personal/non-commercial, attribution = provider name "Megalobiz" shown in the panel).
     * Search picks by title+artist+duration, then /lrc/{id} gives the .lrc text (lines[] as fallback).
     */
    static final String UA_NV = "NovarioN/1.30 (https://natanaelsimarmata.github.io/)";

    static String megalobiz(String t, String a, int dur) throws Exception {
        StringBuilder u = new StringBuilder("https://api.megalobiz.com/api/public/v1/search?title=").append(enc(t))
                .append("&artist=").append(enc(Nv149LyPure.firstArtist(a))).append("&limit=10");
        if (dur > 0) u.append("&duration=").append(dur);
        JSONObject r = obj(get(u.toString(), "https://megalobiz.com/developers", UA_NV));
        JSONArray res = r == null ? null : r.optJSONArray("results");
        if (res == null) return null;
        long id = -1;
        for (int i = 0; i < res.length() && id < 0; i++) {
            JSONObject s = res.optJSONObject(i);
            if (s == null || !Nv149LyPure.titleOk(t, s.optString("title"))) continue;
            if (!artistOk(a, new JSONArray().put(s.optString("artist", "")))) continue;
            double sd = s.optDouble("duration", 0);
            if (sd > 0 && !Nv149LyPure.durOk(dur, sd)) continue;
            id = s.optLong("id", -1);
        }
        if (id < 0) return null;
        JSONObject l = obj(get("https://api.megalobiz.com/api/public/v1/lrc/" + id, "https://megalobiz.com/developers", UA_NV));
        if (l == null) return null;
        String lrc = Nv149LyPure.cleanLrc(l.optString("lrc", ""), t);
        if (lrc != null) return lrc;
        JSONArray lines = l.optJSONArray("lines");
        if (lines == null) return null;
        StringBuilder out = new StringBuilder();
        int n = 0;
        for (int i = 0; i < lines.length(); i++) {
            JSONObject ln = lines.optJSONObject(i);
            if (ln == null) continue;
            String text = ln.optString("text", "").trim();
            long ms = ln.optLong("time_ms", -1);
            if (text.length() == 0 || ms < 0) continue;
            out.append(Nv149LyPure.lrcTime(ms)).append(text).append('\n');
            n++;
        }
        return n >= 3 ? out.toString().trim() : null;
    }

    // ------------------------------------------------------------------ 251: Genius (plain)
    /**
     * Public web search (genius.com/api/search/multi, no token — the same endpoint BitChord uses) to find the
     * song page, then the page's data-lyrics-container text. Plain only; title+artist gated. Genius may
     * rate-limit/block (403/429) — then this step simply fails and the fallback moves on.
     */
    static String genius(String t, String a) throws Exception {
        JSONObject r = obj(get("https://genius.com/api/search/multi?per_page=10&q=" + enc(query(t, a)), "https://genius.com/"));
        JSONObject resp = r == null ? null : r.optJSONObject("response");
        JSONArray sections = resp == null ? null : resp.optJSONArray("sections");
        if (sections == null) return null;
        String url = null;
        for (int i = 0; i < sections.length() && url == null; i++) {
            JSONObject sec = sections.optJSONObject(i);
            if (sec == null || !"song".equals(sec.optString("type"))) continue;
            JSONArray hits = sec.optJSONArray("hits");
            if (hits == null) continue;
            for (int j = 0; j < hits.length() && url == null; j++) {
                JSONObject hit = hits.optJSONObject(j);
                JSONObject s = hit == null ? null : hit.optJSONObject("result");
                if (s == null || !Nv149LyPure.titleOk(t, s.optString("title"))) continue;
                JSONObject pa = s.optJSONObject("primary_artist");
                if (pa != null && !artistOk(a, new JSONArray().put(pa.optString("name", "")))) continue;
                String u = s.optString("url", "");
                if (u.startsWith("https://genius.com/")) url = u;
            }
        }
        if (url == null) return null;
        return Nv149LyPure.geniusPlain(get(url, "https://genius.com/"));
    }


    // ------------------------------------------------------------------ 320: Batak Simalungun (plain, tampil paling bawah, dicoba sebelum AI)
    /**
     * Lirik Batak Simalungun dari sumber publik tanpa kunci/login, berurutan dalam satu penyedia:
     * (1) KlikBatak.com WP REST publik, (2) miss -> feed Blogger Doding Simalungun. Gerbang ketat
     * Nv149LyPure.batakPostOk (judul post simalungun/simalangun untuk KlikBatak + segmen judul lagu
     * + artis cocok; Doding blog khusus Simalungun jadi kata itu tidak wajib di judul post-nya).
     * Hasil plain + baris atribusi sumber+link di depan (syarat disclaimer KlikBatak). Budget sama
     * penyedia lain (6,5 dtk lewat lyrics()); 403/429 -> get() null -> miss jujur. UA deskriptif
     * NovarioN. Cache sesi per judul+artis (termasuk miss) agar race player tidak menembak situs
     * kecil ini berulang untuk lagu yang sama.
     */
    static final java.util.concurrent.ConcurrentHashMap<String, String> BATAK_CACHE =
            new java.util.concurrent.ConcurrentHashMap<String, String>();
    static final String BATAK_MISS = "\u0000miss";

    static String batak(final String t, final String a, long deadline) throws Exception {
        String key = Nv149LyPure.norm(t) + "|" + Nv149LyPure.norm(Nv149LyPure.firstArtist(a));
        String hit = BATAK_CACHE.get(key);
        if (hit != null) return BATAK_MISS.equals(hit) ? null : hit;
        final String q = query(t, a);
        // 321: dua sumber PARALEL (dulu berurutan dalam 6,5 dtk: KlikBatak lambat membuat
        // Doding tidak kebagian waktu -> lirik tidak muncul di HP Nova). KlikBatak tetap
        // diutamakan bila keduanya ketemu; miss hanya di-cache bila keduanya benar ditanya.
        java.util.concurrent.Future<String[]> fKb = POOL.submit(new java.util.concurrent.Callable<String[]>() {
            public String[] call() { return batakKlik(t, a, q); }
        });
        java.util.concurrent.Future<String[]> fDo = POOL.submit(new java.util.concurrent.Callable<String[]>() {
            public String[] call() { return batakDoding(t, a, q); }
        });
        String[] kb = batakWait(fKb, deadline), dor = null;
        if (kb == null || kb[0] == null) dor = batakWait(fDo, deadline);
        else fDo.cancel(true);
        String out = kb != null && kb[0] != null ? kb[0] : (dor != null ? dor[0] : null);
        boolean complete = kb != null && kb[1] != null && (out != null || (dor != null && dor[1] != null));
        if (BATAK_CACHE.size() > 400) BATAK_CACHE.clear();
        if (out != null || complete) BATAK_CACHE.put(key, out == null ? BATAK_MISS : out);
        return out;
    }

    /** {lirik|null, "asked"|null} — asked null = sumber error/timeout, miss tidak boleh di-cache. */
    static String[] batakWait(java.util.concurrent.Future<String[]> f, long deadline) {
        try {
            long left = deadline - System.currentTimeMillis();
            if (left <= 0) { f.cancel(true); return null; }
            return f.get(left, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (Throwable e) { f.cancel(true); return null; }
    }

    static String[] batakKlik(String t, String a, String q) {
        String raw = get("https://klikbatak.com/wp-json/wp/v2/posts?search=" + enc(q)
                + "&per_page=10&_fields=title,link,slug,content", "https://klikbatak.com/", UA_NV);
        if (raw == null) return new String[]{null, null};
        try {
            JSONArray posts = new JSONArray(raw);
            for (int i = 0; i < posts.length(); i++) {
                JSONObject post = posts.optJSONObject(i);
                if (post == null) continue;
                JSONObject title = post.optJSONObject("title"), content = post.optJSONObject("content");
                String pt = title == null ? "" : title.optString("rendered", "");
                String html = content == null ? "" : content.optString("rendered", "");
                if (!Nv149LyPure.batakPostOk(t, a, pt, html, true)) continue;
                String plain = Nv149LyPure.klikBatakPlain(html);
                if (plain == null) continue;
                String link = post.optString("link", "");
                return new String[]{"\u2014 Lirik dari KlikBatak.com \u2014"
                        + (link.startsWith("https://klikbatak.com/") ? "\n" + link : "") + "\n\n" + plain, "asked"};
            }
        } catch (Throwable ignored) {}
        return new String[]{null, "asked"};
    }

    static String[] batakDoding(String t, String a, String q) {
        String feed = get("https://dodingsimalungun.blogspot.com/feeds/posts/default?alt=json&q=" + enc(q),
                "https://dodingsimalungun.blogspot.com/", UA_NV);
        if (feed == null) return new String[]{null, null};
        JSONObject root = obj(feed);
        JSONObject f = root == null ? null : root.optJSONObject("feed");
        JSONArray entries = f == null ? null : f.optJSONArray("entry");
        if (entries != null) {
            for (int i = 0; i < entries.length(); i++) {
                JSONObject e = entries.optJSONObject(i);
                if (e == null) continue;
                JSONObject title = e.optJSONObject("title"), content = e.optJSONObject("content");
                String pt = title == null ? "" : title.optString("$t", "");
                String html = content == null ? "" : content.optString("$t", "");
                if (!Nv149LyPure.batakPostOk(t, a, pt, html, false)) continue;
                String plain = Nv149LyPure.klikBatakPlain(html);
                if (plain == null) continue;
                String link = "";
                JSONArray links = e.optJSONArray("link");
                if (links != null) for (int j = 0; j < links.length(); j++) {
                    JSONObject l = links.optJSONObject(j);
                    if (l != null && "alternate".equals(l.optString("rel"))) link = l.optString("href", "");
                }
                return new String[]{"\u2014 Lirik dari Doding Simalungun (dodingsimalungun.blogspot.com) \u2014"
                        + (link.startsWith("https://dodingsimalungun.blogspot.com/") ? "\n" + link : "") + "\n\n" + plain, "asked"};
            }
        }
        return new String[]{null, "asked"};
    }

    // ------------------------------------------------------------------ 251: NovarioN AI (plain, LAST)
    /**
     * Existing AI path (Firebase AI Logic / Gemini, Nv142Ai.generate — blocking, model fallback, App Check),
     * counted against the same 8/day quota as chat/Chord AI (Nv143AiUse check/commit, ∞ unlimited; a failed
     * or unusable answer is not counted). Plain text only — the model is never asked to invent timestamps.
     * Unknown song -> TIDAK_TAHU -> null. Result carries the honest "bisa tidak akurat" first line.
     */
    /** 258: show the real AI failure reason (main thread). Never throws; the row still shows Missing/Failed. */
    static void aiToast(Context ctx, final String key) {
        try {
            final Context c = ctx != null ? ctx : NvCtx.ctx();
            if (c == null) return;
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                public void run() {
                    try { Toast.makeText(c, Nv105T.t(key), Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {}
                }
            });
        } catch (Throwable ignored) {}
    }

    /** 258: log + toast one specific AI failure, return null (provider contract). */
    static String aiFail(Context ctx, String key, String why) {
        Log.w(TAG, "NovarioN AI lyrics failed: " + why);
        aiToast(ctx, key);
        return null;
    }

    static String ai(Context ctx, String title, String artist, String album, int durSec, long deadline) throws Exception {
        // 254: podcast/long-form — the model cannot hear the audio, so asking it for a "transcript" would
        // only fabricate episode content from the title. Return the honest notice instead: no AI call,
        // no quota burned, works offline. (Caption transcript itself is YouTube Subtitle, asked first
        // in the long-form walk; this step only runs after all 20 failed, or on a manual AI pick.)
        if (Nv149LyPure.longForm(durSec, title, artist)) return Nv149LyPure.podcastNotice();
        // 258: a null provider context used to fail silently as "not found"; fall back to the app context.
        if (ctx == null) ctx = NvCtx.ctx();
        if (ctx == null) return aiFail(null, "ly258_ai_net", "no context");
        // 258: positively-offline only (Nv144AiNet scans all networks now); say so honestly.
        if (!Nv144AiNet.online(ctx)) return aiFail(ctx, "ly258_ai_offline", "offline");
        // 258: Firebase AI Logic needs the user's ID token (App Check is enforced on it). Without a
        // login the request would only come back 401/403 and read as "not found" — name it instead,
        // before burning any time/quota. (generate() re-reads the same token for the request itself.)
        String tok = null;
        try { tok = NvFb.token(); } catch (Throwable ignored) {}
        if (tok == null || tok.length() == 0) return aiFail(ctx, "ly258_ai_login", "no Firebase ID token (not logged in)");
        Nv144AiCount.Ticket tk = Nv143AiUse.check();
        if (!tk.allow) return aiFail(ctx, "ai143_limit", "daily AI allowance used up (8/8)");
        StringBuilder q = new StringBuilder("Tulis lirik lengkap lagu \"").append(title).append('"');
        if (artist != null && artist.trim().length() > 0) q.append(" oleh ").append(artist.trim());
        if (album != null && album.trim().length() > 0) q.append(" (album ").append(album.trim()).append(')');
        q.append(". Hanya teks liriknya saja, satu baris per baris, bait dipisah baris kosong. "
                + "Tanpa timestamp, tanpa penjelasan, tanpa judul. "
                + "Kalau kamu tidak tahu persis lagu ini atau liriknya, jawab persis: TIDAK_TAHU");
        java.util.List<JSONObject> contents = new java.util.ArrayList<JSONObject>();
        contents.add(Nv142AiCore.userText(q.toString()));
        JSONObject body = Nv142AiCore.body(
                "You are NovarioN AI. You write song lyrics from memory only when you know the exact song; "
                        + "otherwise you answer TIDAK_TAHU. Never invent lyrics for a song you do not know.",
                contents, null);
        // 258: a whole song needs more room than a chat answer — the shared 2048-token cap could cut
        // long lyrics (or be eaten by model thinking) and the truncated text was shown as complete.
        // Lower temperature too: lyrics are recall, not creativity.
        try {
            JSONObject gc = body.optJSONObject("generationConfig");
            if (gc != null) gc.put("temperature", 0.2).put("maxOutputTokens", 4096);
        } catch (Throwable ignored) {}
        JSONObject resp = Nv142Ai.generate(ctx, body);
        // 258: classify BEFORE parsing. Before, an error body (quota/auth/App Check/model/offline)
        // simply had no candidate text, so every failure collapsed into null = "Tidak ditemukan".
        if (resp != null && resp.optBoolean("_disabled", false))
            return aiFail(ctx, "ai142_err_disabled", "config/ai enabled=false");
        int e = Nv142AiCore.classify(resp);
        if (e != Nv142AiCore.E_OK) {
            int code = resp == null ? 0 : resp.optInt("_code", 0);
            String why = "classify=" + e + " http=" + code + " model=" + (resp == null ? null : resp.optString("_model", null));
            if (e == Nv142AiCore.E_NET) return aiFail(ctx, "ly258_ai_net", why + " (online check passed; server unreachable/timeout)");
            if (e == Nv142AiCore.E_AUTH) {
                String s = resp == null ? "" : resp.toString().toLowerCase(java.util.Locale.US);
                if (s.contains("app check") || s.contains("appcheck"))
                    return aiFail(ctx, "ly258_ai_appcheck", why + " app-check rejected");
                return aiFail(ctx, "ly258_ai_login", why + " auth rejected");
            }
            // quota / API off / model gone / busy: reuse the chat AI's exact honest wording.
            Log.w(TAG, "NovarioN AI lyrics failed: " + why);
            aiToast(ctx, e == Nv142AiCore.E_QUOTA ? "ai143_err_quota_all"
                    : e == Nv142AiCore.E_OFF ? "ai142_err_off"
                    : e == Nv142AiCore.E_MODEL ? "ai142_err_model" : "ai142_err_busy");
            return null;
        }
        // 258: a 200 can still carry no usable lyrics: prompt blocked, safety/recitation stop, or a
        // MAX_TOKENS cut. Name each instead of "not found"; none of them is counted.
        String block = null, finish = null;
        try {
            JSONObject pf = resp.optJSONObject("promptFeedback");
            if (pf != null) block = pf.optString("blockReason", null);
            JSONArray cs = resp.optJSONArray("candidates");
            JSONObject c0 = cs == null ? null : cs.optJSONObject(0);
            if (c0 != null) finish = c0.optString("finishReason", null);
        } catch (Throwable ignored) {}
        if (block != null && block.length() > 0 && !"BLOCK_REASON_UNSPECIFIED".equals(block))
            return aiFail(ctx, "ly258_ai_refused", "promptFeedback blockReason=" + block);
        if ("SAFETY".equals(finish) || "RECITATION".equals(finish) || "BLOCKLIST".equals(finish)
                || "PROHIBITED_CONTENT".equals(finish) || "SPII".equals(finish))
            return aiFail(ctx, "ly258_ai_refused", "finishReason=" + finish);
        if ("MAX_TOKENS".equals(finish))
            return aiFail(ctx, "ly258_ai_cut", "finishReason=MAX_TOKENS (truncated lyrics not shown as complete)");
        // 258: parse like chat AI (Nv143AiPure.answer): Gemma fallback models put reasoning in earlier
        // parts — concatenating every part (Nv142AiCore.text) polluted/rejected the lyrics.
        String raw = Nv143AiPure.answer(resp, Nv143AiPure.isGemma(resp.optString("_model", null)));
        if (raw == null || raw.trim().length() == 0)
            return aiFail(ctx, "ai142_err_empty", "200 with no text, finishReason=" + finish);
        String p = Nv149LyPure.aiPlain(raw);
        if (p == null) {
            String low = raw.trim().toLowerCase(java.util.Locale.ROOT);
            boolean refused = low.startsWith("maaf") || low.startsWith("sorry")
                    || low.contains("tidak dapat memberikan") || low.contains("can't provide")
                    || low.contains("cannot provide");
            return aiFail(ctx, refused ? "ly258_ai_refused" : "ly258_ai_unknown",
                    refused ? "model refusal text" : "TIDAK_TAHU / unusable answer");
        }
        // 258: the caller already gave up at the budget deadline and discarded this result — do not
        // burn one of the 8 daily AI requests for lyrics nobody received.
        if (System.currentTimeMillis() > deadline) {
            Log.w(TAG, "NovarioN AI lyrics arrived after deadline; not counted, result discarded");
            return null;
        }
        Nv143AiUse.commit(tk);   // count only on a usable answer, like Chord AI
        return p;
    }
}
