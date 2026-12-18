package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import androidx.media3.exoplayer.ExoPlayerImpl;
import com.metrolist.music.models.MediaMetadata;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * NovarioN 1.11 vc48 task 8 (Nova 13:06) — ListenBrainz scrobbling (own code, beside the app's Last.fm scrobbler, independent of it).
 * - Pengaturan: row "ListenBrainz" (hub card next to Tautan / Tentang) -> sheet: on/off switch + user-token paste field,
 *   validated with GET /1/validate-token before it is saved.
 * - Token: own private prefs file "nv148_lb" on this phone only. Never sent anywhere except the configured
 *   ListenBrainz-compatible endpoint (275 P0-4: api.listenbrainz.org by default, or a custom HTTPS endpoint the
 *   user typed and validated) in the Authorization header, never logged, never synced, never in Cadangkan.
 * - 275 P0-4: during an AutoMix/crossfade overlap both songs accrue played time and playing_now waits until the
 *   fade ends (Nv275Pure.Tracker), so listens are never attributed to the wrong song.
 * - Player poll (main thread, 2 s, only while the switch is on + token saved): "playing_now" when a song starts,
 *   "single" listen once it played >= half / 4 min (ListenBrainz rule). Failed submits go to an offline queue (newest 500)
 *   and are retried with back-off and whenever a new listen is sent.
 */
public final class Nv148Lb {
    private Nv148Lb() {}
    static final String TAG = "Nv148Lb";
    static final String F = "nv148_lb", K_ON = "on", K_TOK = "tok", K_USER = "user", K_Q = "queue", K_EP = "endpoint";
    static final String API = Nv275Pure.DEFAULT_API;

    static {
        Nv105T.p("lb148_title", "ListenBrainz", "ListenBrainz", "ListenBrainz", "ListenBrainz", "ListenBrainz", "ListenBrainz");
        Nv105T.p("lb148_off", "Scrobble to ListenBrainz · off", "Scrobble ke ListenBrainz · mati", "Scrobbler vers ListenBrainz · désactivé", "Scrobble ListenBrainzre · ki", "ListenBrainz にスクロブル · オフ", "記錄到 ListenBrainz · 關閉");
        Nv105T.p("lb148_on", "On · %s", "Aktif · %s", "Activé · %s", "Be · %s", "オン · %s", "開啟 · %s");
        Nv105T.p("lb148_sw", "Scrobble to ListenBrainz", "Scrobble ke ListenBrainz", "Scrobbler vers ListenBrainz", "Scrobble ListenBrainzre", "ListenBrainz にスクロブル", "記錄到 ListenBrainz");
        Nv105T.p("lb148_tok", "User token", "Token pengguna", "Jeton utilisateur", "Felhasználói token", "ユーザートークン", "使用者權杖");
        Nv105T.p("lb148_tok_h", "Paste it from listenbrainz.org › Settings", "Tempel dari listenbrainz.org › Settings", "Collez-le depuis listenbrainz.org › Settings", "Másold be: listenbrainz.org › Settings", "listenbrainz.org › Settings から貼り付け", "從 listenbrainz.org › Settings 貼上");
        Nv105T.p("lb148_save", "Check & save", "Periksa & simpan", "Vérifier et enregistrer", "Ellenőrzés és mentés", "確認して保存", "檢查並儲存");
        Nv105T.p("lb148_checking", "Checking…", "Memeriksa…", "Vérification…", "Ellenőrzés…", "確認中…", "檢查中…");
        Nv105T.p("lb148_ok", "Connected as %s", "Terhubung sebagai %s", "Connecté en tant que %s", "Csatlakozva: %s", "%s として接続", "已連線為 %s");
        Nv105T.p("lb148_bad", "Token not valid", "Token tidak valid", "Jeton non valide", "Érvénytelen token", "トークンが無効です", "權杖無效");
        Nv105T.p("lb148_net", "No connection — try again", "Tidak ada koneksi — coba lagi", "Pas de connexion — réessayez", "Nincs kapcsolat — próbáld újra", "接続なし — もう一度", "沒有連線 — 請重試");
        Nv105T.p("lb148_remove", "Remove token", "Hapus token", "Supprimer le jeton", "Token törlése", "トークンを削除", "移除權杖");
        Nv105T.p("lb148_note", "A song counts after half of it or 4 minutes. Offline listens are sent later. The token stays on this phone only.", "Lagu dihitung setelah diputar setengahnya atau 4 menit. Lagu saat offline dikirim nanti. Token hanya disimpan di HP ini.", "Un titre compte après la moitié ou 4 minutes. Les écoutes hors ligne sont envoyées plus tard. Le jeton reste sur ce téléphone.", "Egy dal a fele vagy 4 perc után számít. Az offline hallgatások később mennek el. A token csak ezen a telefonon marad.", "曲の半分または 4 分で 1 回と数えます。オフライン分は後で送信。トークンはこの端末だけに保存。", "播放一半或 4 分鐘後計入。離線紀錄稍後送出。權杖只存在這支手機。");
        Nv105T.p("lb148_queue", "%d waiting to be sent", "%d menunggu dikirim", "%d en attente d'envoi", "%d küldésre vár", "送信待ち %d 件", "%d 筆等待送出");
        Nv105T.p("lb275_ep", "Custom endpoint (optional)", "Endpoint kustom (opsional)", "Point de terminaison personnalisé (optionnel)", "Egyéni végpont (opcionális)", "カスタムエンドポイント（任意）", "自訂端點（選填）");
        Nv105T.p("lb275_ep_h", "Empty = listenbrainz.org · e.g. https://example.com", "Kosong = listenbrainz.org · mis. https://example.com", "Vide = listenbrainz.org · ex. https://example.com", "Üres = listenbrainz.org · pl. https://example.com", "空欄 = listenbrainz.org · 例 https://example.com", "留空 = listenbrainz.org · 例 https://example.com");
        Nv105T.p("lb275_ep_bad", "Endpoint must be a full https:// address", "Endpoint harus alamat https:// lengkap", "Le point de terminaison doit être une adresse https:// complète", "A végpontnak teljes https:// címnek kell lennie", "エンドポイントは https:// の完全なアドレスにしてください", "端點必須是完整的 https:// 位址");
        Nv105T.p("lb275_ep_note", "For a self-hosted ListenBrainz-compatible server. The token is checked against that server and only ever sent there. Empty uses listenbrainz.org.", "Untuk server kompatibel ListenBrainz milik sendiri. Token diperiksa ke server itu dan hanya dikirim ke sana. Kosong memakai listenbrainz.org.", "Pour un serveur compatible ListenBrainz auto-hébergé. Le jeton est vérifié auprès de ce serveur et n'y est envoyé que là. Vide = listenbrainz.org.", "Saját ListenBrainz-kompatibilis szerverhez. A tokent az a szerver ellenőrzi, és csak oda küldjük. Üresen listenbrainz.org.", "セルフホストの ListenBrainz 互換サーバー用。トークンはそのサーバーで確認し、そこにだけ送信します。空欄は listenbrainz.org。", "適用於自架的 ListenBrainz 相容伺服器。權杖會向該伺服器驗證，且只送往該處。留空使用 listenbrainz.org。");
        Nv105T.p("lb148_need", "Save a valid token first", "Simpan token yang valid dulu", "Enregistrez d'abord un jeton valide", "Előbb ments egy érvényes tokent", "先に有効なトークンを保存してください", "請先儲存有效的權杖");
    }

    static String t(String k) { return Nv105T.t(k); }
    static volatile Context app;
    static final ExecutorService NET = Executors.newSingleThreadExecutor();

    static volatile SharedPreferences spCache;   // r19-perf: was getSharedPreferences() 3x per 2 s tick
    static SharedPreferences sp() {
        SharedPreferences p = spCache;
        if (p != null) return p;
        Context c = app != null ? app : NvCtx.ctx();
        if (c == null) return null;
        p = c.getSharedPreferences(F, Context.MODE_PRIVATE);
        spCache = p;
        return p;
    }
    static boolean on() { SharedPreferences p = sp(); return p != null && p.getBoolean(K_ON, false) && token().length() > 0; }
    static String token() { SharedPreferences p = sp(); return p == null ? "" : p.getString(K_TOK, ""); }
    static String user() { SharedPreferences p = sp(); return p == null ? "" : p.getString(K_USER, ""); }
    /** 275: configured API base; a stored value is always normalised, empty = default. */
    static String apiBase() {
        SharedPreferences p = sp();
        String raw = p == null ? "" : p.getString(K_EP, "");
        String base = Nv275Pure.endpointBase(raw == null ? "" : raw);
        return base == null ? API : base;
    }
    static int queued() { SharedPreferences p = sp(); return p == null ? 0 : Nv148LbPure.parseQueue(p.getString(K_Q, "")).size(); }

    // ================================================================== player poll
    static volatile boolean started;
    static long lastTick;
    static long nextRetry; static int fails;

    /** From Nv105.init (app start). Never throws. */
    public static void init(Context c) {
        if (started || c == null) return;
        started = true;
        app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        NvUtil.MAIN.postDelayed(TICK, 5000);
    }

    static final Runnable TICK = new Runnable() { public void run() {
        long next = 2000;
        try { if (on()) tick(); else { TRACKER.reset(); lastTick = 0; next = 10000; } } catch (Throwable t) { Log.w(TAG, "tick " + t.getClass().getSimpleName()); }
        NvUtil.MAIN.postDelayed(this, next);
    } };

    static final Nv275Pure.Tracker TRACKER = new Nv275Pure.Tracker();
    static final java.util.Map<String, String[]> META = new java.util.HashMap<String, String[]>();   // id -> {artist,title,album,durMs}

    static void tick() {
        long now = SystemClock.uptimeMillis();
        ExoPlayerImpl p = null; MediaMetadata m = null;
        try { p = Nv119Menu.player(); } catch (Throwable ignored) {}
        try { m = Nv119Ambient.now(); } catch (Throwable ignored) {}
        if (p == null || m == null || m.id == null) { lastTick = now; return; }
        boolean playing = false;
        try { int st = p.getPlaybackState(); playing = p.getPlayWhenReady() && st == 3; } catch (Throwable ignored) {}
        long dur = m.duration > 0 ? m.duration * 1000L : 0;
        synchronized (META) {
            META.put(m.id, new String[]{artist(m), m.title, album(m), String.valueOf(dur)});
            if (META.size() > 8) {   // keep cur + outgoing only in practice
                java.util.Iterator<String> it = META.keySet().iterator();
                while (META.size() > 8 && it.hasNext()) { String k = it.next(); if (!k.equals(m.id)) it.remove(); }
            }
        }
        // 275: overlap = AutoMix lock (knows from/next) or a plain crossfade in progress
        boolean overlap = false; String fromId = null, nextId = null; long lockAt = 0;
        try {
            Nv149MixPure.Plan l = Nv149Mix.lockNow();
            if (l != null) { overlap = true; fromId = l.fromId; nextId = l.nextId; lockAt = Nv149Mix.lockAt; }
        } catch (Throwable ignored) {}
        if (!overlap) {
            try {
                com.metrolist.music.playback.MusicService svc = Nv119Menu.service();
                if (svc != null && svc.isCrossfading) overlap = true;
            } catch (Throwable ignored) {}
        }
        long d = lastTick == 0 ? 0 : now - lastTick; lastTick = now;
        List<Nv275Pure.Tracker.Act> acts = TRACKER.tick(m.id, dur, playing, d, overlap, fromId, nextId, lockAt,
                System.currentTimeMillis() / 1000L);
        boolean queuedListen = false;
        for (Nv275Pure.Tracker.Act a : acts) {
            String[] meta;
            synchronized (META) { meta = META.get(a.id); }
            if (meta == null) continue;
            long mdur = 0;
            try { mdur = Long.parseLong(meta[3]); } catch (Throwable ignored) {}
            if (a.type == Nv275Pure.Tracker.NOW) {
                send("playing_now", Nv148LbPure.listen(0, meta[0], meta[1], meta[2], mdur, a.id), false);
            } else {
                enqueue(Nv148LbPure.listen(a.startedAtSec, meta[0], meta[1], meta[2], mdur, a.id));
                queuedListen = true;
            }
        }
        if (queuedListen) flush();
        else if (now >= nextRetry && queued() > 0) flush();
    }

    static String artist(MediaMetadata m) { try { return Nv119Menu.artists(m); } catch (Throwable t) { return ""; } }
    static String album(MediaMetadata m) { try { return m.album != null ? m.album.title : null; } catch (Throwable t) { return null; } }

    static synchronized void enqueue(String listen) {
        SharedPreferences p = sp(); if (p == null) return;
        List<String> q = Nv148LbPure.parseQueue(p.getString(K_Q, ""));
        q.add(listen);
        p.edit().putString(K_Q, Nv148LbPure.joinQueue(q)).apply();
    }

    static volatile boolean flushing;
    /** Sends queued listens (up to 50 per request); keeps them on failure. */
    static void flush() {
        if (flushing) return;
        flushing = true;
        nextRetry = SystemClock.uptimeMillis() + 15000;
        NET.execute(new Runnable() { public void run() {
            try {
                SharedPreferences p = sp(); if (p == null) return;
                List<String> q;
                synchronized (Nv148Lb.class) { q = Nv148LbPure.parseQueue(p.getString(K_Q, "")); }
                if (q.isEmpty()) return;
                List<String> batch = new ArrayList<String>(q.subList(0, Math.min(Nv148LbPure.BATCH, q.size())));
                int http = post("submit-listens", Nv148LbPure.payload(batch.size() == 1 ? "single" : "import", batch));
                int o = Nv148LbPure.outcome(http);
                if (o == Nv148LbPure.DONE || o == Nv148LbPure.DROP) {
                    synchronized (Nv148Lb.class) {
                        List<String> q2 = Nv148LbPure.parseQueue(p.getString(K_Q, ""));
                        q2.removeAll(batch);
                        p.edit().putString(K_Q, Nv148LbPure.joinQueue(q2)).apply();
                    }
                    fails = 0; nextRetry = 0;
                } else {
                    fails++;
                    nextRetry = SystemClock.uptimeMillis() + Nv148LbPure.backoff(fails);
                }
            } catch (Throwable t) { Log.w(TAG, "flush " + t.getClass().getSimpleName()); }
            finally { flushing = false; }
        } });
    }

    static void send(final String type, final String listen, boolean ignored) {
        NET.execute(new Runnable() { public void run() {
            List<String> one = new ArrayList<String>(); one.add(listen);
            try { post("submit-listens", Nv148LbPure.payload(type, one)); } catch (Throwable t) { /* playing_now is best effort */ }
        } });
    }

    /** POST with the saved token; returns HTTP code or -1 when offline. The token is never logged. */
    static int post(String path, String body) {
        HttpURLConnection c = null;
        try {
            String tok = token();
            if (tok.length() == 0) return 401;
            c = (HttpURLConnection) new URL(apiBase() + path).openConnection();
            c.setConnectTimeout(15000); c.setReadTimeout(20000);
            c.setRequestMethod("POST"); c.setDoOutput(true);
            c.setRequestProperty("Authorization", "Token " + tok);
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            OutputStream os = c.getOutputStream(); os.write(body.getBytes("UTF-8")); os.close();
            return c.getResponseCode();
        } catch (Throwable t) { return -1; }
        finally { if (c != null) try { c.disconnect(); } catch (Throwable ignored) {} }
    }

    /** GET validate-token with the candidate token at the candidate base: user name, "" = invalid, null = network error. */
    static String validate(String tok, String base) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(base + "validate-token").openConnection();
            c.setConnectTimeout(15000); c.setReadTimeout(20000);
            c.setRequestProperty("Authorization", "Token " + tok);
            int code = c.getResponseCode();
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            if (in != null) { byte[] b = new byte[4096]; int n; while ((n = in.read(b)) > 0) bo.write(b, 0, n); in.close(); }
            String u = Nv148LbPure.validUser(bo.toString("UTF-8"));
            return u == null ? "" : (u.length() == 0 ? "ListenBrainz" : u);
        } catch (Throwable t) { return null; }
        finally { if (c != null) try { c.disconnect(); } catch (Throwable ignored) {} }
    }

    // ================================================================== settings
    static String summary() {
        if (!on()) return t("lb148_off");
        String s = t("lb148_on").replace("%s", user().length() > 0 ? user() : "ListenBrainz");
        String base = apiBase();
        if (Nv275Pure.isCustom(base)) s += " · " + Nv275Pure.endpointHost(base);
        return s;
    }

    /** Pengaturan row (Nv137Hub) -> sheet. */
    static void open(final Activity a) {
        try {
            if (a == null) return;
            if (app == null) init(a);
            final Nv120.Th th = Nv120.th(a);
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            int pd = Nv120.dp(a, 20);
            col.setPadding(pd, pd, pd, Nv120.dp(a, 28));
            col.addView(Nv120.tv(a, t("lb148_title"), 21f, th.fg, true));
            LinearLayout sr = new LinearLayout(a);
            sr.setGravity(Gravity.CENTER_VERTICAL);
            sr.setPadding(0, Nv120.dp(a, 14), 0, Nv120.dp(a, 6));
            sr.addView(Nv120.tv(a, t("lb148_sw"), 16f, th.fg, false), new LinearLayout.LayoutParams(0, -2, 1f));
            final Switch sw = new Switch(a);
            sr.addView(sw);
            col.addView(sr);
            col.addView(Nv120.tv(a, t("lb148_tok"), 14f, th.fg2, true));
            final EditText et = new EditText(a);
            et.setSingleLine(true);
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            et.setHint(t("lb148_tok_h"));
            et.setTextColor(th.fg); et.setHintTextColor(th.fg2);
            if (token().length() > 0) et.setText(token());
            col.addView(et, new LinearLayout.LayoutParams(-1, -2));
            // 275 P0-4: custom ListenBrainz-compatible endpoint (empty = listenbrainz.org)
            TextView epL = Nv120.tv(a, t("lb275_ep"), 14f, th.fg2, true);
            epL.setPadding(0, Nv120.dp(a, 12), 0, 0);
            col.addView(epL);
            final EditText ep = new EditText(a);
            ep.setSingleLine(true);
            ep.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            ep.setHint(t("lb275_ep_h"));
            ep.setTextColor(th.fg); ep.setHintTextColor(th.fg2);
            SharedPreferences sp0 = sp();
            String epSaved = sp0 == null ? "" : sp0.getString(K_EP, "");
            if (epSaved != null && epSaved.length() > 0) ep.setText(epSaved);
            col.addView(ep, new LinearLayout.LayoutParams(-1, -2));
            final TextView status = Nv120.tv(a, "", 13.5f, th.acc, false);
            col.addView(status);
            TextView save = Nv120.tv(a, t("lb148_save"), 15f, th.onAcc, true);
            save.setGravity(Gravity.CENTER);
            save.setPadding(0, Nv120.dp(a, 11), 0, Nv120.dp(a, 11));
            save.setBackground(Nv120.box(th.acc, Nv120.dp(a, 22), 0, 0));
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2); sl.topMargin = Nv120.dp(a, 10);
            col.addView(save, sl);
            final TextView rm = Nv120.tv(a, t("lb148_remove"), 14f, th.fg2, false);
            rm.setGravity(Gravity.CENTER);
            rm.setPadding(0, Nv120.dp(a, 12), 0, Nv120.dp(a, 4));
            col.addView(rm, new LinearLayout.LayoutParams(-1, -2));
            TextView note = Nv120.tv(a, t("lb148_note") + "\n\n" + t("lb275_ep_note"), 12.5f, th.fg2, false);
            note.setPadding(0, Nv120.dp(a, 10), 0, 0);
            col.addView(note);
            final Runnable refresh = new Runnable() { public void run() {
                SharedPreferences p = sp();
                sw.setOnCheckedChangeListener(null);
                sw.setChecked(p != null && p.getBoolean(K_ON, false) && token().length() > 0);
                String s = token().length() > 0 ? t("lb148_ok").replace("%s", user().length() > 0 ? user() : "ListenBrainz") : "";
                int q = queued();
                if (q > 0) s = (s.length() > 0 ? s + " · " : "") + Nv105T.f("lb148_queue", q);
                status.setText(s);
                rm.setVisibility(token().length() > 0 ? View.VISIBLE : View.GONE);
                sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                    public void onCheckedChanged(android.widget.CompoundButton b, boolean v) {
                        SharedPreferences p2 = sp(); if (p2 == null) return;
                        if (v && token().length() == 0) { b.setChecked(false); status.setText(t("lb148_need")); return; }
                        p2.edit().putBoolean(K_ON, v).apply();
                        if (v) flush();
                    }
                });
            } };
            refresh.run();
            save.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                final String tok = Nv148LbPure.cleanToken(String.valueOf(et.getText()));
                if (!Nv148LbPure.looksLikeToken(tok)) { status.setText(t("lb148_bad")); return; }
                final String epRaw = String.valueOf(ep.getText()).trim();
                final String base = Nv275Pure.endpointBase(epRaw);
                if (base == null) { status.setText(t("lb275_ep_bad")); return; }
                status.setText(t("lb148_checking"));
                NET.execute(new Runnable() { public void run() {
                    final String u = validate(tok, base);
                    NvUtil.MAIN.post(new Runnable() { public void run() {
                        if (u == null) { status.setText(t("lb148_net")); return; }
                        if (u.length() == 0) { status.setText(t("lb148_bad")); return; }
                        SharedPreferences p = sp(); if (p == null) return;
                        p.edit().putString(K_TOK, tok).putString(K_USER, u).putString(K_EP, Nv275Pure.isCustom(base) ? epRaw : "").putBoolean(K_ON, true).apply();
                        refresh.run();
                        flush();
                    } });
                } });
            } });
            rm.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                SharedPreferences p = sp(); if (p == null) return;
                p.edit().remove(K_TOK).remove(K_USER).remove(K_EP).putBoolean(K_ON, false).apply();
                et.setText(""); ep.setText("");
                refresh.run();
            } });
            Dialog d = Nv120Pl.sheet(a, th, col);
            if (!d.isShowing()) d.show();
        } catch (Throwable t) { Log.w(TAG, "open " + t.getClass().getSimpleName()); }
    }
}
