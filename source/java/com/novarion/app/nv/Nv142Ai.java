package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.media3.exoplayer.ExoPlayerImpl;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.novarion.app.nv.Nv142AiCore.*;

/**
 * NovarioN 1.05 vc42 — AI Gemini (Nova 2026-12-10 10:46 / 10:52 / 11:46 / 11:47, "Itu saja fitur AI nya").
 * Core: Firebase AI Logic REST (Gemini Developer API provider, free tier / Spark). No Gemini key in the APK:
 * the request carries the Firebase Web API key (already in the app, nv114_fbk) + the user's Firebase ID token.
 * Model comes from Firestore config/ai {enabled, model, models} (readable by signed-in users under rules 1.23,
 * no rules change); built-in fallbacks are tried in order on 404.
 *
 * Function calling (Music AI / voice): playSong, setVolume, setEq, setTempo, setPitch, setStyle (+ playback for
 * pause / resume / next / previous, only to support the controls). All map to EXISTING NovarioN controls:
 *  - setVolume -> NvSound volume page (vol 0-100, prefs "vol")
 *  - setEq     -> NvSound EQ presets (flat, rock, pop, bass, room, concert, jazz, classic, dangdut, vocal) / off
 *  - setTempo  -> Nv119Menu tempo (fx119_tempo 0.3-3.0)
 *  - setPitch  -> Nv119Menu pitch (fx119_semi -7..+7)
 *  - setStyle  -> Nv119Fx Sound Style (Normal, Nightcore, Daycore, Lo-fi, 3D, Concert, Bass Boosted, Next Room, Vinyl, Vocal Boost)
 *  - playSong  -> NvYtm.searchSongs + YouTubeQueue (song + its radio), directly, no Explore screen
 */
final class Nv142Ai {
    private Nv142Ai() {}

    static final String TAG = "Nv142Ai";
    static final String HOST = "https://firebasevertexai.googleapis.com/v1beta/projects/";
    static final String PROJECT = "novarion31";
    /** 1.06 vc43: built-in order moved to Nv143AiPure.DEF_MODELS (config/ai models first; quota/overload/404 -> next model). */
    static final String[] DEF_MODELS = Nv143AiPure.DEF_MODELS;
    static final String K_EX = "ai143_ex";   // exhausted models "model=untilMs;…" (until midnight America/Los_Angeles)

    static {
        try {
            Nv105T.p("ai142_name", "NovarioN AI", "NovarioN AI", "NovarioN AI", "NovarioN AI", "NovarioN AI", "NovarioN AI");
            Nv105T.p("ai142_err_off", "NovarioN AI is not enabled yet by the developer. Please try again later.",
                    "AI NovarioN belum diaktifkan oleh pengembang. Coba lagi nanti ya.",
                    "L'IA NovarioN n'est pas encore activée par le développeur. Réessayez plus tard.",
                    "A NovarioN AI-t a fejlesztő még nem kapcsolta be. Próbáld később.",
                    "NovarioN AI はまだ開発者によって有効化されていません。後でもう一度お試しください。",
                    "NovarioN AI 尚未由開發者啟用,請稍後再試。");
            Nv105T.p("ai142_err_disabled", "NovarioN AI is turned off for now by the developer.",
                    "AI NovarioN sedang dimatikan oleh pengembang.",
                    "L'IA NovarioN est désactivée pour le moment par le développeur.",
                    "A NovarioN AI-t a fejlesztő jelenleg kikapcsolta.",
                    "NovarioN AI は現在開発者により停止されています。",
                    "NovarioN AI 目前已由開發者關閉。");
            Nv105T.p("ai142_err_quota", "Today's free AI quota is used up. Please try again later or tomorrow.",
                    "Kuota AI gratis hari ini sudah habis. Coba lagi nanti atau besok ya.",
                    "Le quota IA gratuit du jour est épuisé. Réessayez plus tard ou demain.",
                    "A mai ingyenes AI-keret elfogyott. Próbáld később vagy holnap.",
                    "本日の無料 AI 枠を使い切りました。後でまたは明日お試しください。",
                    "今天的免費 AI 額度已用完,請稍後或明天再試。");
            Nv105T.p("ai142_err_model", "The AI model is not available right now. Please try again later.",
                    "Model AI sedang tidak tersedia. Coba lagi nanti ya.",
                    "Le modèle IA n'est pas disponible pour le moment. Réessayez plus tard.",
                    "Az AI-modell most nem érhető el. Próbáld később.",
                    "AI モデルは現在利用できません。後でもう一度お試しください。",
                    "AI 模型目前無法使用,請稍後再試。");
            Nv105T.p("ai142_err_auth", "Your Google session has expired. Open Akun NovarioN and try again.",
                    "Sesi Google-mu habis. Buka Akun NovarioN lalu coba lagi.",
                    "Votre session Google a expiré. Ouvrez Akun NovarioN et réessayez.",
                    "A Google-munkamenet lejárt. Nyisd meg az Akun NovarioN-t, és próbáld újra.",
                    "Google セッションの有効期限が切れました。Akun NovarioN を開いて再試行してください。",
                    "你的 Google 工作階段已過期,請打開 Akun NovarioN 後再試。");
            Nv105T.p("ai142_err_net", "No internet connection.", "Tidak ada koneksi internet.", "Pas de connexion Internet.",
                    "Nincs internetkapcsolat.", "インターネットに接続されていません。", "沒有網路連線。");
            Nv105T.p("ai142_err_busy", "NovarioN AI is busy. Please try again in a moment.",
                    "AI NovarioN sedang sibuk. Coba lagi sebentar lagi ya.",
                    "L'IA NovarioN est occupée. Réessayez dans un instant.",
                    "A NovarioN AI foglalt. Próbáld újra egy pillanat múlva.",
                    "NovarioN AI は混雑しています。少し待ってから再試行してください。",
                    "NovarioN AI 忙碌中,請稍後再試。");
            Nv105T.p("ai142_err_empty", "The AI gave no answer. Please try again.", "AI tidak memberi jawaban. Coba lagi ya.",
                    "L'IA n'a pas répondu. Réessayez.", "Az AI nem válaszolt. Próbáld újra.",
                    "AI から回答がありませんでした。もう一度お試しください。", "AI 沒有回答,請再試一次。");
            Nv105T.p("ai142_err_song", "Song not found: %1$s", "Lagu tidak ditemukan: %1$s", "Titre introuvable : %1$s",
                    "Nem található dal: %1$s", "曲が見つかりません: %1$s", "找不到歌曲:%1$s");
            // 1.06 vc43: app-made confirmations (no second AI call after a function call)
            Nv105T.p("ai143_c_play", "▶ Playing %1$s", "▶ Memutar %1$s", "▶ Lecture : %1$s", "▶ Lejátszás: %1$s", "▶ 再生中: %1$s", "▶ 正在播放:%1$s");
            Nv105T.p("ai143_c_vol", "🔊 Volume %1$s%%", "🔊 Volume %1$s%%", "🔊 Volume %1$s %%", "🔊 Hangerő %1$s%%", "🔊 音量 %1$s%%", "🔊 音量 %1$s%%");
            Nv105T.p("ai143_c_eq", "🎚 EQ %1$s", "🎚 EQ %1$s", "🎚 EQ %1$s", "🎚 EQ %1$s", "🎚 EQ %1$s", "🎚 EQ %1$s");
            Nv105T.p("ai143_c_eqoff", "🎚 EQ off", "🎚 EQ dimatikan", "🎚 EQ désactivé", "🎚 EQ kikapcsolva", "🎚 EQ オフ", "🎚 EQ 已關閉");
            Nv105T.p("ai143_c_tempo", "⏩ Tempo %1$sx", "⏩ Tempo %1$sx", "⏩ Tempo %1$sx", "⏩ Tempó %1$sx", "⏩ テンポ %1$sx", "⏩ 速度 %1$sx");
            Nv105T.p("ai143_c_pitch", "🎵 Pitch %1$s", "🎵 Pitch %1$s", "🎵 Hauteur %1$s", "🎵 Hangmagasság %1$s", "🎵 ピッチ %1$s", "🎵 音高 %1$s");
            Nv105T.p("ai143_c_style", "✦ Sound style: %1$s", "✦ Gaya suara: %1$s", "✦ Style sonore : %1$s", "✦ Hangstílus: %1$s", "✦ サウンドスタイル: %1$s", "✦ 音效風格:%1$s");
            Nv105T.p("ai143_c_pause", "⏸ Paused", "⏸ Dijeda", "⏸ En pause", "⏸ Szüneteltetve", "⏸ 一時停止", "⏸ 已暫停");
            Nv105T.p("ai143_c_resume", "▶ Resumed", "▶ Dilanjutkan", "▶ Reprise", "▶ Folytatva", "▶ 再開", "▶ 繼續播放");
            Nv105T.p("ai143_c_next", "⏭ Next song", "⏭ Lagu berikutnya", "⏭ Titre suivant", "⏭ Következő dal", "⏭ 次の曲", "⏭ 下一首");
            Nv105T.p("ai143_c_prev", "⏮ Previous song", "⏮ Lagu sebelumnya", "⏮ Titre précédent", "⏮ Előző dal", "⏮ 前の曲", "⏮ 上一首");
            Nv105T.p("ai143_c_noplayer", "Nothing is playing yet.", "Belum ada lagu yang diputar.", "Rien n'est en lecture.", "Még nem szól semmi.", "まだ何も再生されていません。", "目前沒有播放任何歌曲。");
            Nv105T.p("ai143_err_quota_all", "All of today's free AI models are used up. Please try again after 15:00 WIB (reset) or tomorrow.",
                    "Kuota semua model AI gratis hari ini sudah habis. Coba lagi setelah reset (sekitar 15:00 WIB) atau besok ya.",
                    "Tous les modèles IA gratuits du jour sont épuisés. Réessayez après la réinitialisation ou demain.",
                    "A mai összes ingyenes AI-modell kerete elfogyott. Próbáld a visszaállítás után vagy holnap.",
                    "本日の無料 AI モデルの枠をすべて使い切りました。リセット後か明日お試しください。",
                    "今天所有免費 AI 模型的額度都已用完,請在重置後或明天再試。");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }

    static final Handler MAIN = new Handler(Looper.getMainLooper());

    // ================================================================== result types
    /** A finished AI turn. err != null = user-facing error text (already translated). */
    static final class Reply {
        String text, err; boolean apiOff, quota, badVideo; int code;
        boolean local, limit;                                // 1.06 vc43: local command (free) / daily limit reached
        final List<String> did = new ArrayList<String>();   // user-facing summaries of executed actions
        boolean changedPlayback;                             // a song was started / paused / skipped
        Context ctx; boolean ytLayer;                        // r8-ai #10: layer the sheet was opened in
    }

    interface Cb { void on(Reply r); }

    /** One chat history entry (role "user" / "model"). */
    static final class Msg {
        final String role; final JSONObject content;
        Msg(String role, JSONObject content) { this.role = role; this.content = content; }
    }

    // ================================================================== config (Firestore config/ai)
    static volatile long cfgAt; static volatile boolean cfgEnabled = true; static volatile String[] cfgModels;
    static volatile String okModel;   // the model that last answered (tried first next time)

    static void readConfig() {
        if (System.currentTimeMillis() - cfgAt < 10 * 60 * 1000L && cfgModels != null) return;
        List<String> ms = new ArrayList<String>();
        boolean en = true;
        try {
            String tok = NvFb.token();
            JSONObject r = NvFb.http("GET", NvFb.FS + "/config/ai", null, null, tok);
            int code = r == null ? 0 : r.optInt("_code", 200);
            if (r != null && code < 300 && r.has("fields")) {
                JSONObject f = r.optJSONObject("fields");
                JSONObject e = f.optJSONObject("enabled");
                if (e != null) en = e.optBoolean("booleanValue", true);
                addModels(ms, str(f, "model"));
                addModels(ms, str(f, "models"));
                Nv143AiCheck.cfgApp = str(f, "acApp");   // 1.06 vc43 App Check: Firebase Android app id (optional)
                String num = str(f, "acNum");
                if (num == null && f.optJSONObject("acNum") != null) num = f.optJSONObject("acNum").optString("integerValue", null);
                Nv143AiCheck.cfgNum = num;
            }
            if (r != null && (code < 300 || code == 404)) cfgAt = System.currentTimeMillis();
        } catch (Throwable t) { Log.w(TAG, "config", t); }
        for (String d : DEF_MODELS) if (!ms.contains(d)) ms.add(d);
        cfgEnabled = en; cfgModels = ms.toArray(new String[0]);
    }

    // ================================================================== http
    static volatile String certSha1;

    static String cert(Context c) {
        if (certSha1 != null) return certSha1;
        try {
            Signature[] sg;
            if (Build.VERSION.SDK_INT >= 28) {
                PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                sg = pi.signingInfo.getApkContentsSigners();
            } else {
                PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNATURES);
                sg = pi.signatures;
            }
            byte[] d = MessageDigest.getInstance("SHA-1").digest(sg[0].toByteArray());
            StringBuilder b = new StringBuilder();
            for (byte x : d) b.append(String.format(Locale.US, "%02X", x & 0xFF));
            certSha1 = b.toString();
        } catch (Throwable t) { certSha1 = ""; }
        return certSha1;
    }

    /** Blocking POST. Returns {"_code": n, ...body} ("_net": true on network failure). */
    static JSONObject post(Context c, String model, JSONObject body, String key, String tok) { return post(c, model, body, key, tok, null); }

    static JSONObject post(Context c, String model, JSONObject body, String key, String tok, String appCheck) {
        HttpURLConnection h = null;
        JSONObject out;
        try {
            URL u = new URL(HOST + PROJECT + "/models/" + model + ":generateContent");
            h = (HttpURLConnection) u.openConnection();
            h.setRequestMethod("POST");
            h.setConnectTimeout(20000);
            h.setReadTimeout(90000);
            h.setDoOutput(true);
            for (String[] kv : headers(c, key, tok)) h.setRequestProperty(kv[0], kv[1]);
            if (appCheck != null && appCheck.length() > 0) h.setRequestProperty("X-Firebase-AppCheck", appCheck);   // 1.06 vc43: only when a token exists
            byte[] b = body.toString().getBytes("UTF-8");
            OutputStream os = h.getOutputStream();
            os.write(b); os.close();
            int code = h.getResponseCode();
            InputStream in = code < 400 ? h.getInputStream() : h.getErrorStream();
            String s = read(in);
            try { out = s.length() > 0 && s.trim().startsWith("{") ? new JSONObject(s) : new JSONObject().put("_raw", s); }
            catch (Throwable pe) { out = new JSONObject().put("_raw", s); }
            out.put("_code", code);
        } catch (Throwable t) {
            Log.w(TAG, "post", t);
            out = new JSONObject();
            try { out.put("_code", 0).put("_net", true); } catch (Throwable ignored) {}
        } finally { try { if (h != null) h.disconnect(); } catch (Throwable ignored) {} }
        return out;
    }

    /** Request headers (same set the Firebase AI Logic SDKs send). Package-visible for the VM test. */
    static List<String[]> headers(Context c, String key, String tok) {
        List<String[]> l = new ArrayList<String[]>();
        l.add(new String[]{"Content-Type", "application/json"});
        l.add(new String[]{"x-goog-api-client", "gl-java/ fire/novarion-1.06"});
        if (key != null) l.add(new String[]{"x-goog-api-key", key});
        if (tok != null) l.add(new String[]{"Authorization", "Firebase " + tok});
        if (c != null) {
            l.add(new String[]{"X-Android-Package", c.getPackageName()});
            String cs = cert(c);
            if (cs != null && cs.length() > 0) l.add(new String[]{"X-Android-Cert", cs});
        }
        return l;
    }

    static String read(InputStream in) throws Exception {
        if (in == null) return "";
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192]; int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        return bo.toString("UTF-8");
    }

    static String errText(int e) {
        switch (e) {
            case E_OFF: return t("ai142_err_off");
            case E_QUOTA: return t("ai143_err_quota_all");
            case E_MODEL: return t("ai142_err_model");
            case E_AUTH: return t("ai142_err_auth");
            case E_NET: return t("ai142_err_net");
            case E_BUSY: return t("ai142_err_busy");
            default: return t("ai142_err_busy");
        }
    }

    // ================================================================== generic call with model fallback
    static Map<String, Long> exMap() { return Nv143AiPure.parseEx(sp().getString(K_EX, null), System.currentTimeMillis()); }

    static synchronized void markExhausted(String model, long until) {
        try {
            Map<String, Long> m = exMap();
            m.put(model, until);
            sp().edit().putString(K_EX, Nv143AiPure.fmtEx(m)).apply();
        } catch (Throwable ignored) {}
    }

    static JSONObject generate(Context c, JSONObject body) { return generate(c, body, false); }

    static boolean allExhausted() { return Nv143AiPure.order(okModel, cfgModels, exMap(), System.currentTimeMillis()).isEmpty(); }

    /**
     * Blocking. 1.06 vc43 (Nova 2026-12-10 14:47 "B"): config/ai models first, then Nv143AiPure.DEF_MODELS.
     * Quota (429 / RESOURCE_EXHAUSTED) -> remember the model as exhausted (daily: until the next midnight
     * America/Los_Angeles; per-minute: retryDelay) and try the NEXT model. Overloaded / 5xx / 404 -> next model.
     * Only when every model failed on quota the user sees "kuota habis". The answering model name is put in "_model".
     * noGemma = request with a YouTube URL (Gemma cannot read fileData).
     */
    static JSONObject generate(Context c, JSONObject body, boolean noGemma) {
        readConfig();
        if (!cfgEnabled) { JSONObject r = new JSONObject(); try { r.put("_code", -1).put("_disabled", true); } catch (Throwable ignored) {} return r; }
        String key = null, tok = null, ac = null;
        try { key = Nv113Glink.apiKey(c); } catch (Throwable ignored) {}
        try { tok = NvFb.token(); } catch (Throwable ignored) {}
        try { ac = Nv143AiCheck.token(c); } catch (Throwable ignored) {}
        final Context fc = c; final JSONObject fb = body; final String fk = key, ft = tok, fa = ac;
        List<String> order = Nv143AiPure.order(okModel, cfgModels, exMap(), System.currentTimeMillis());
        JSONObject r = Nv143AiPure.fallback(order, noGemma,
                new Nv143AiPure.Poster() { public JSONObject post(String m, boolean merged) {
                    JSONObject b = fb;
                    if (merged) { try { b = Nv143AiPure.mergeSystem(fb); } catch (Throwable ignored) {} }
                    JSONObject x = Nv142Ai.post(fc, m, b, fk, ft, fa);
                    int e = classify(x);
                    if (e != E_OK) Log.w(TAG, "model " + m + " -> " + e + " " + x.optInt("_code"));
                    return x;
                }},
                new Nv143AiPure.ExStore() { public void mark(String m, long until) { markExhausted(m, until); } },
                new Nv143AiPure.Clock() { public long now() { return System.currentTimeMillis(); } });
        String m = r == null ? null : r.optString("_model", null);
        if (m != null && m.length() > 0) okModel = m;
        if (r != null && ac != null && (classify(r) == E_AUTH || classify(r) == E_OFF) && r.toString().toLowerCase(Locale.US).contains("app check")) Nv143AiCheck.clear();
        return r;
    }

    static Reply fail(JSONObject r) {
        Reply x = new Reply();
        x.code = r == null ? 0 : r.optInt("_code", 0);
        if (r != null && r.optBoolean("_disabled", false)) { x.err = t("ai142_err_disabled"); x.apiOff = true; return x; }
        int e = classify(r);
        x.apiOff = e == E_OFF; x.quota = e == E_QUOTA; x.badVideo = e == E_BADREQ;
        x.err = errText(e);
        try { Log.w(TAG, "fail " + (r == null ? "null" : r.toString().substring(0, Math.min(600, r.toString().length())))); } catch (Throwable ignored) {}
        return x;
    }

    static void bg(final Runnable r) { new Thread(new Runnable() { public void run() { try { r.run(); } catch (Throwable t) { Log.w(TAG, "bg", t); } } }, "nv142ai").start(); }
    static void ui(Runnable r) { MAIN.post(r); }

    // ================================================================== Music AI (chat sheet + voice): one turn with tools
    static String musicSystem(boolean ytLayer) {   // r8-ai #10
        StringBuilder b = new StringBuilder();
        b.append("You are NovarioN AI inside the NovarioN Music app. Answer briefly and friendly in the user's language ")
         .append("(Bahasa Indonesia if they write Indonesian). You can control the music with the given functions: ")
         .append("play a song directly (playSong), volume, equalizer preset, tempo, pitch, sound style (3D, Lo-fi, Nightcore, ...), ")
         .append("pause/resume/next/previous. When the user asks to open/play a song (e.g. 'Hai, open Faded by Alan'), call playSong at once ")
         .append("with title + artist (complete well-known artist names, e.g. Alan -> Alan Walker). Never invent other features. ")
         .append("For a command, call the function(s) only; the app shows its own confirmation.\n")
         // r7-ai #5
         .append("IMPORTANT: when the user asks to play one of their OWN collections (Favorit/favorites/My Favorite Music, ")
         .append("their own playlist by name, Mingguan/weekly, Bulanan/monthly, Teratas 70/top 70, Unduhan/downloads, ")
         .append("Musik lokal/local music, Riwayat/history), call playCollection — NEVER playSong with that name as a search query.\n")
         .append(Nv159Ai.systemLine(ytLayer));   // r8-ai #10
        try {
            String[] s = NvFb.currentSong();
            if (s != null && s.length > 0 && s[0] != null) b.append("Now playing: ").append(s[0]).append(s.length > 1 && s[1] != null ? " - " + s[1] : "").append('\n');
        } catch (Throwable ignored) {}
        try {
            int st = Nv119Fx.style();
            b.append("Current: style=").append(st >= 0 && st < STYLES.length ? STYLES[st] : "normal")
             .append(", tempo=").append(Nv119Menu.tempo()).append(", pitch=").append(Nv119Menu.semis());
            NvSound.load();
            b.append(", volume=").append(NvSound.vol).append("%, eq=").append(NvSound.eqOn ? NvSound.preset : "off").append('\n');
        } catch (Throwable ignored) {}
        return b.toString();
    }

    /** Runs a music turn off the main thread; history is updated (user + model turns). cb on the main thread. */
    static void music(final Context c, final List<JSONObject> history, final String userText, final boolean ytLayer, final Cb cb) {   // r8-ai #10
        bg(new Runnable() { public void run() {
            final Reply out = musicBlocking(c, history, userText, ytLayer);
            ui(new Runnable() { public void run() { cb.on(out); } });
        }});
    }

    /**
     * 1.06 vc43: (1) simple commands are parsed locally (Nv143AiCmd) and run directly — no AI call, no quota, not
     * counted; (2) real AI requests check the user's 8/day first and are counted only after a usable answer (1.07 vc44,
     * Nv143AiUse.check/commit; ∞ = unlimited); (3) ONE AI call:
     * function calls are executed and confirmed with app-made text — the old second "summarize" round is gone;
     * reasoning text Gemma puts before a functionCall is ignored.
     */
    static Reply musicBlocking(Context c, List<JSONObject> history, String userText, boolean ytLayer) {   // r8-ai #10
        Reply rep = new Reply();
        rep.ctx = c; rep.ytLayer = ytLayer;   // r8-ai #10
        try {
            // r7-ai #5: own collections first, locally (no quota) — never a similarly-titled searched song
            if (Nv159Ai.tryLocal(userText, rep)) {   // r8-ai #10 (delegates music to r7)
                rep.local = true;
                rep.text = rep.did.isEmpty() ? null : join(rep.did);
                if (rep.text == null) rep.err = t("ai142_err_empty");
                remember(history, userText, rep.text);
                return rep;
            }
            Nv143AiCmd.Cmd cmd = Nv143AiCmd.parse(userText);
            if (cmd != null) {
                runLocal(c, cmd, rep);
                rep.local = true;
                rep.text = rep.did.isEmpty() ? null : join(rep.did);
                if (rep.text == null) rep.err = t("ai142_err_empty");
                remember(history, userText, rep.text);
                return rep;
            }
            // 1.07 vc44: offline -> no AI call (not counted), friendly hint; local commands above still ran
            if (!Nv144AiNet.online(c)) { Nv144AiNet.init(); rep.err = t("ai144_off_ai"); rep.limit = true; return rep; }
            readConfig();
            if (!cfgEnabled) return fail(new JSONObject().put("_code", -1).put("_disabled", true));
            if (allExhausted()) return fail(new JSONObject().put("_code", 429).put("_allQuota", true));   // no count when no model is left
            // 1.07 vc44: check before (8/8 -> limit, no AI call), count only after a usable answer (commit below)
            Nv144AiCount.Ticket tk = Nv143AiUse.check();
            if (!tk.allow) { rep.err = t("ai143_limit"); rep.limit = true; return rep; }
            List<JSONObject> conv = new ArrayList<JSONObject>(history);
            conv.add(userText(userText));
            JSONObject r = generate(c, body(musicSystem(ytLayer), conv, musicTools()));   // r8-ai #10
            if (classify(r) != E_OK) return fail(r);                     // failed request: not counted
            List<JSONObject> cl = calls(r);
            if (cl.isEmpty()) {
                rep.text = Nv143AiPure.answer(r, Nv143AiPure.isGemma(r.optString("_model", null)));
                if (rep.text == null) rep.err = t("ai142_err_empty");    // empty answer: not counted
                else Nv143AiUse.commit(tk);
                remember(history, userText, rep.text);
                return rep;
            }
            Nv143AiUse.commit(tk);                                        // usable function call(s): counted
            for (JSONObject call : cl) {   // any text parts (Gemma reasoning) are ignored when there is a functionCall
                JSONObject args = call.optJSONObject("args");
                exec(c, call.optString("name"), args == null ? new JSONObject() : args, rep);
            }
            rep.text = rep.did.isEmpty() ? null : join(rep.did);
            if (rep.text == null) rep.err = t("ai142_err_empty");
            remember(history, userText, rep.text);
        } catch (Throwable t) { Log.w(TAG, "music", t); rep.err = t("ai142_err_busy"); }
        return rep;
    }

    /** History keeps plain text turns only (no functionCall without functionResponse). */
    static void remember(List<JSONObject> history, String user, String answer) {
        try {
            if (answer == null) return;
            history.add(userText(user));
            history.add(new JSONObject().put("role", "model").put("parts", new JSONArray().put(textPart(answer))));
            while (history.size() > 16) history.remove(0);
        } catch (Throwable ignored) {}
    }

    /** Local command -> the same exec() the function-call path uses. */
    static void runLocal(Context c, Nv143AiCmd.Cmd m, Reply rep) throws Exception {
        JSONObject a = new JSONObject();
        if ("playSong".equals(m.fn)) { a.put("query", m.s); if (m.artist != null) a.put("artist", m.artist); }
        else if ("setVolume".equals(m.fn)) {
            int p = (int) m.v;
            if (m.rel != 0) { int cur = 100; try { NvSound.load(); cur = NvSound.vol; } catch (Throwable ignored) {} p = clamp(cur + m.rel * (int) m.v, 0, 100); }
            a.put("percent", p);
        }
        else if ("setEq".equals(m.fn)) a.put("preset", m.s);
        else if ("setTempo".equals(m.fn)) a.put("value", m.v);
        else if ("setPitch".equals(m.fn)) a.put("semitones", (int) m.v);
        else if ("setStyle".equals(m.fn)) a.put("style", m.s);
        else if ("playback".equals(m.fn)) a.put("action", m.s);
        exec(c, m.fn, a, rep);
    }

    // ================================================================== function execution (maps to existing NovarioN controls)
    static JSONObject exec(final Context c, String name, JSONObject a, Reply rep) {
        JSONObject r = new JSONObject();
        try {
            // r7-ai #5: playCollection + playSong queries naming an own collection/playlist play that collection
            if ("playCollection".equals(name)) {
                boolean okc = Nv159Ai.tryKind(a.optString("kind", ""), a.optString("name", ""), a.optBoolean("shuffle", false), rep);
                return r.put("ok", okc);
            }
            if ("playSong".equals(name)) {
                String q = a.optString("query", "").trim();
                if (q.length() == 0) return r.put("ok", false).put("error", "empty query");
                if (Nv159Ai.tryQuery(q, rep)) return r.put("ok", true).put("collection", true);   // r7-ai #5
                List<NvYtm.Item> items = null;
                try { items = NvYtm.searchSongs(q); } catch (Throwable t) { Log.w(TAG, "search", t); }
                NvYtm.Item it = null;
                if (items != null) for (NvYtm.Item x : items) { if (x != null && x.id != null) { it = x; break; } }
                // 1.07 vc44: "putar Faded by Alan" -> the result whose artist starts with / has a word starting with "Alan"
                String want = a.optString("artist", "").trim();
                if (want.length() > 0 && items != null) {
                    List<NvYtm.Item> ok = new ArrayList<NvYtm.Item>();
                    List<String[]> cand = new ArrayList<String[]>();
                    for (NvYtm.Item x : items) if (x != null && x.id != null) {
                        ok.add(x);
                        String line = x.artistName != null && x.artistName.length() > 0 ? x.artistName : x.subtitle;
                        cand.add(new String[]{x.title, line});
                    }
                    int k = Nv144AiPick.pick(cand, want);
                    if (k >= 0) it = ok.get(k);   // else: top result as before
                }
                if (it == null && !Nv144AiNet.online(c)) { Nv144AiNet.init(); rep.did.add(Nv105T.f("ai144_off_song", q)); return r.put("ok", false).put("error", "offline"); }   // 1.07 vc44
                if (it == null) { rep.did.add(Nv105T.f("ai142_err_song", q)); return r.put("ok", false).put("error", "not found"); }
                final NvYtm.Item song = it;
                final boolean[] ok = {false};
                runMain(new Runnable() { public void run() { ok[0] = play(song); } });
                if (!ok[0]) return r.put("ok", false).put("error", "player not ready");
                rep.changedPlayback = true;
                rep.did.add(Nv105T.f("ai143_c_play", Nv144AiPick.label(song.title, song.artistName)));
                return r.put("ok", true).put("title", song.title).put("artist", song.artistName == null ? "" : song.artistName);
            }
            if ("setVolume".equals(name)) {
                final int p = clamp((int) Math.round(a.optDouble("percent", 100)), 0, 100);
                runMain(new Runnable() { public void run() { try { NvSound.load(); NvSound.set(p, NvSound.boost); } catch (Throwable t) { Log.w(TAG, "vol", t); } } });
                rep.did.add(Nv105T.f("ai143_c_vol", String.valueOf(p)));
                return r.put("ok", true).put("volume", p);
            }
            if ("setEq".equals(name)) {
                final String k = a.optString("preset", "flat").toLowerCase(Locale.US);
                final boolean[] ok = {false};
                runMain(new Runnable() { public void run() { ok[0] = eq(k); } });
                rep.did.add("off".equals(k) ? t("ai143_c_eqoff") : Nv105T.f("ai143_c_eq", eqLabel(k)));
                return r.put("ok", ok[0]).put("preset", k);
            }
            if ("setTempo".equals(name)) {
                double v = a.optDouble("value", 1.0);
                final int t10 = clamp((int) Math.round(v * 10), 3, 30);
                runMain(new Runnable() { public void run() { try { NvCtx.prefs().edit().putFloat("fx119_tempo", t10 / 10f).apply(); Nv119Menu.applyParams(); } catch (Throwable t) { Log.w(TAG, "tempo", t); } } });
                rep.did.add(Nv105T.f("ai143_c_tempo", String.valueOf(t10 / 10f)));
                return r.put("ok", true).put("tempo", t10 / 10.0);
            }
            if ("setPitch".equals(name)) {
                final int s = clamp((int) Math.round(a.optDouble("semitones", 0)), -7, 7);
                runMain(new Runnable() { public void run() { try { NvCtx.prefs().edit().putInt("fx119_semi", s).apply(); Nv119Menu.applyParams(); } catch (Throwable t) { Log.w(TAG, "pitch", t); } } });
                rep.did.add(Nv105T.f("ai143_c_pitch", (s > 0 ? "+" : "") + s));
                return r.put("ok", true).put("semitones", s);
            }
            if ("setStyle".equals(name)) {
                final int k = styleIndex(a.optString("style", "normal"));
                if (k < 0) return r.put("ok", false).put("error", "unknown style");
                runMain(new Runnable() { public void run() { try { Nv119Fx.style = k; NvCtx.prefs().edit().putInt("fx119_style", k).apply(); Nv119Menu.applyParams(); } catch (Throwable t) { Log.w(TAG, "style", t); } } });
                rep.did.add(Nv105T.f("ai143_c_style", Nv119Menu.ST_T[k]));
                return r.put("ok", true).put("style", Nv119Menu.ST_T[k]);
            }
            if ("playback".equals(name)) {
                final String act = a.optString("action", "");
                final boolean[] ok = {false};
                runMain(new Runnable() { public void run() {
                    try {
                        ExoPlayerImpl p = Nv119Menu.player();
                        if (p == null) return;
                        if ("pause".equals(act)) p.pause();
                        else if ("resume".equals(act)) p.play();
                        else if ("next".equals(act)) p.seekToNext();
                        else if ("previous".equals(act)) p.seekToPrevious();
                        else return;
                        ok[0] = true;
                    } catch (Throwable t) { Log.w(TAG, "playback", t); }
                }});
                if (ok[0]) { rep.changedPlayback = true; rep.did.add(t("pause".equals(act) ? "ai143_c_pause" : "resume".equals(act) ? "ai143_c_resume" : "next".equals(act) ? "ai143_c_next" : "ai143_c_prev")); }
                else rep.did.add(t("ai143_c_noplayer"));
                return r.put("ok", ok[0]);
            }
            return r.put("ok", false).put("error", "unknown function");
        } catch (Throwable t) {
            Log.w(TAG, "exec " + name, t);
            try { return r.put("ok", false).put("error", "failed"); } catch (Throwable ignored) { return r; }
        }
    }

    static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    static String eqLabel(String k) {
        try { String s = NvText.t("eq_p_" + k); if (s != null && s.length() > 0 && !s.startsWith("eq_p_")) return s; } catch (Throwable ignored) {}
        return k.substring(0, 1).toUpperCase(Locale.US) + k.substring(1);
    }

    /** Main thread. */
    static boolean eq(String k) {
        try {
            NvSound.load();
            if ("off".equals(k)) { NvSound.eqOn = false; }
            else {
                boolean known = false;
                for (String x : NvSound.PRESET_KEYS) if (x.equals(k)) known = true;
                if (!known || "custom".equals(k)) return false;
                NvSound.applyPreset(k);
                NvSound.eqOn = true;
            }
            NvSound.saveEq();
            NvSound.pushEq();
            return true;
        } catch (Throwable t) { Log.w(TAG, "eq", t); return false; }
    }

    /** Main thread: song + its radio (like tapping a song), straight into the player. */
    static boolean play(NvYtm.Item it) {
        try {
            com.metrolist.music.playback.PlayerConnection pc = Nv120.pc();
            com.metrolist.music.models.MediaMetadata md = Nv120.md(it);
            com.metrolist.innertube.models.WatchEndpoint we = new com.metrolist.innertube.models.WatchEndpoint(0, it.id, null, null);
            com.metrolist.music.playback.queues.YouTubeQueue q = new com.metrolist.music.playback.queues.YouTubeQueue(we, md);
            if (pc != null) { pc.playQueueSafely(q); return true; }
            com.metrolist.music.playback.MusicService s = Nv119Menu.service();
            if (s != null) { pcLess(s, q); return true; }
        } catch (Throwable t) { Log.w(TAG, "play", t); }
        return false;
    }

    static void pcLess(com.metrolist.music.playback.MusicService s, com.metrolist.music.playback.queues.YouTubeQueue q) throws Exception {
        // no PlayerConnection (no MainActivity): MusicService.playQueue(queue, playWhenReady, ...) via reflection-free path not exposed -> reflection
        for (java.lang.reflect.Method m : s.getClass().getMethods()) {
            if (m.getName().equals("playQueue") && m.getParameterTypes().length >= 1) {
                Class<?>[] pt = m.getParameterTypes();
                Object[] args = new Object[pt.length];
                args[0] = q;
                for (int i = 1; i < pt.length; i++) args[i] = pt[i] == boolean.class ? Boolean.TRUE : pt[i] == int.class ? 0 : null;
                m.invoke(s, args);
                return;
            }
        }
        throw new IllegalStateException("no playQueue");
    }

    /** Runs r on the main thread and waits (max 5 s). From the main thread: runs directly. */
    static void runMain(final Runnable r) {
        if (Looper.myLooper() == Looper.getMainLooper()) { r.run(); return; }
        final Object lock = new Object();
        final boolean[] done = {false};
        MAIN.post(new Runnable() { public void run() {
            try { r.run(); } catch (Throwable t) { Log.w(TAG, "main", t); }
            synchronized (lock) { done[0] = true; lock.notifyAll(); }
        }});
        synchronized (lock) { long end = System.currentTimeMillis() + 5000; while (!done[0]) { long w = end - System.currentTimeMillis(); if (w <= 0) break; try { lock.wait(w); } catch (InterruptedException e) { break; } } }
    }

    // ================================================================== Tanya AI (YouTube watch page)
    static String videoSystem() {
        return "You are NovarioN AI on a YouTube video page. Answer in the user's language (Bahasa Indonesia if they write Indonesian), "
             + "concise, using short paragraphs or bullet points. When you refer to a moment in the video ALWAYS write its timestamp "
             + "as MM:SS (or H:MM:SS), e.g. 03:15, so the user can tap it. Only use timestamps that really exist in the video. "
             + "If something is not in the video, say so.";
    }

    /**
     * One Tanya AI turn. history holds the conversation for this video (first entry = the video turn).
     * mode: 0 = try the URL (first turn only), 1 = text fallback already in use.
     */
    static final class VideoChat {
        final String videoId; String title, channel, desc; List<Nv140WtCc.Track> tracks; String ua;
        final List<JSONObject> history = new ArrayList<JSONObject>();
        boolean textMode; String transcript; boolean transcriptTried;
        VideoChat(String id) { videoId = id; }
    }

    static void video(final Context c, final VideoChat v, final String q, final Cb cb) {
        bg(new Runnable() { public void run() {
            final Reply out = videoBlocking(c, v, q);
            ui(new Runnable() { public void run() { cb.on(out); } });
        }});
    }

    static Reply videoBlocking(Context c, VideoChat v, String q) {
        try {
            String sys = videoSystem();
            if (!Nv144AiNet.online(c)) { Nv144AiNet.init(); Reply x = new Reply(); x.err = t("ai144_off_ai"); x.limit = true; return x; }   // 1.07 vc44
            // 1.06 vc43: one user question = 1 of the 8 daily AI requests (∞ = unlimited)
            readConfig();
            if (!cfgEnabled) return fail(new JSONObject().put("_code", -1).put("_disabled", true));
            if (allExhausted()) return fail(new JSONObject().put("_code", 429).put("_allQuota", true));   // no count when no model is left
            // 1.07 vc44: check before, count (commit) only after a usable answer
            Nv144AiCount.Ticket tk = Nv143AiUse.check();
            if (!tk.allow) { Reply x = new Reply(); x.err = t("ai143_limit"); x.limit = true; return x; }
            if (v.history.isEmpty() && !v.textMode) {
                List<JSONObject> conv = new ArrayList<JSONObject>();
                JSONObject first = videoUrlTurn(v.videoId, q);
                conv.add(first);
                JSONObject r = generate(c, body(sys, conv, null), true);   // Gemma cannot read YouTube URLs -> skipped here
                int e = classify(r);
                String a0 = e == E_OK ? Nv143AiPure.answer(r, false) : null;
                if (a0 != null) {
                    Nv143AiUse.commit(tk);
                    v.history.add(first); addModel(v.history, r);
                    Reply x = new Reply(); x.text = a0; return x;
                }
                // quota / not available for video / not public -> title + description + transcript (only when the API itself works)
                if (e == E_OFF || e == E_AUTH || e == E_NET || (r != null && r.optBoolean("_disabled", false))) return fail(r);
                v.textMode = true;
            }
            if (v.textMode && !v.transcriptTried) {
                v.transcriptTried = true;
                v.transcript = loadTranscript(v);
            }
            List<JSONObject> conv = new ArrayList<JSONObject>(v.history);
            JSONObject turn = v.history.isEmpty() ? videoTextTurn(v.title, v.channel, v.desc, v.transcript, q) : userText(q);
            conv.add(turn);
            JSONObject r = generate(c, body(sys, conv, null));
            if (classify(r) != E_OK) return fail(r);
            String s = Nv143AiPure.answer(r, Nv143AiPure.isGemma(r.optString("_model", null)));
            if (s == null) { Reply x = new Reply(); x.err = t("ai142_err_empty"); return x; }
            Nv143AiUse.commit(tk);
            v.history.add(turn); addModel(v.history, r);
            while (v.history.size() > 14) v.history.remove(1);   // keep the first (video) turn
            Reply x = new Reply(); x.text = s; return x;
        } catch (Throwable t) { Log.w(TAG, "video", t); Reply x = new Reply(); x.err = t("ai142_err_busy"); return x; }
    }

    static void addModel(List<JSONObject> h, JSONObject r) throws Exception {
        // 1.06 vc43: plain answer text only (no thought / Gemma reasoning parts, model-independent history)
        String a = Nv143AiPure.answer(r, Nv143AiPure.isGemma(r.optString("_model", null)));
        h.add(new JSONObject().put("role", "model").put("parts", new JSONArray().put(textPart(a == null ? "" : a))));
    }

    static String loadTranscript(VideoChat v) {
        try {
            if (v.tracks == null || v.tracks.isEmpty()) return null;
            String lang = "id";
            try { String l = NvCtx.lang(); if (l != null && l.length() >= 2) lang = l.substring(0, 2); } catch (Throwable ignored) {}
            Nv140WtCc.Track t = Nv140WtCc.pick(v.tracks, lang, false);
            if (t == null) t = Nv140WtCc.pick(v.tracks, "en", false);
            if (t == null) t = Nv140WtCc.pick(v.tracks, lang, true);
            if (t == null) for (Nv140WtCc.Track x : v.tracks) if (!x.asr) { t = x; break; }
            if (t == null) t = v.tracks.get(0);
            return transcript(Nv140WtCc.load(t, v.ua));
        } catch (Throwable t) { Log.w(TAG, "transcript", t); return null; }
    }

    static SharedPreferences sp() { return NvCtx.prefs(); }
}
