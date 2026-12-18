package com.novarion.app.nv;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Base64;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner;
import androidx.navigation.NavHostController;

import com.metrolist.music.ui.component.SearchSourceSwitchKt;
import com.metrolist.music.ui.screens.search.LocalSearchScreenKt;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function3;

/**
 * NovarioN 1.06 item 8: Explore search tabs "YouTube | Spotify".
 *  - Spotify tab = Spotify's OFFICIAL Web API (client-credentials flow) with a Client ID + Client Secret the user enters
 *    in Settings > Account > Spotify (stored only in app-private prefs on the phone, sent only to accounts.spotify.com).
 *  - Search is international: no market parameter is sent (worldwide catalog, not the content country).
 *  - Playback = matched YouTube Music track; items without a confident match are marked and never played.
 *  - Local (device) search moved to Library: the Library row opens the search screen in "library mode"
 *    (bound to that one navigation entry), which shows the original LocalSearchScreen without the tabs.
 */
public final class Nv106Sp {
    private Nv106Sp() {}

    static final String TAG = "NovarioN";
    static final Handler MAIN = new Handler(Looper.getMainLooper());
    static final ExecutorService API = Executors.newSingleThreadExecutor();
    static final ExecutorService MATCH = Executors.newFixedThreadPool(3);
    static final int GREEN = 0xFF1DB954;

    // =================================================================== texts (en/en-GB, id, fr, hu, ja, zh-HK)
    static {
        Nv105T.p("sp_tab_hint", "Search a worldwide music catalog: songs, albums, artists and playlists.", "Cari di katalog musik seluruh dunia: lagu, album, artis, dan playlist.", "Recherchez dans un catalogue musical mondial : titres, albums, artistes et playlists.", "Keress egy világméretű zenei katalógusban: dalok, albumok, előadók és lejátszási listák.", "世界中の音楽カタログを検索：曲、アルバム、アーティスト、プレイリスト。", "搜尋全球音樂曲庫：歌曲、專輯、藝人和播放清單。");
        Nv105T.p("sp_nokey_title", "Spotify search needs a key", "Pencarian Spotify butuh kunci", "La recherche Spotify nécessite une clé", "A Spotify-kereséshez kulcs kell", "Spotify検索にはキーが必要です", "Spotify 搜尋需要金鑰");
        Nv105T.p("sp_nokey_body", "Enter your Spotify Client ID and Client Secret once. They are stored only on this phone.", "Masukkan Client ID dan Client Secret Spotify sekali saja. Disimpan hanya di HP ini.", "Saisissez une fois votre Client ID et votre Client Secret Spotify. Ils restent uniquement sur ce téléphone.", "Add meg egyszer a Spotify Client ID-t és Client Secretet. Csak ezen a telefonon tároljuk.", "SpotifyのClient IDとClient Secretを一度入力してください。この端末にのみ保存されます。", "輸入一次 Spotify Client ID 和 Client Secret，只會儲存在這部手機。");
        Nv105T.p("sp_set_key", "Enter Spotify key", "Masukkan kunci Spotify", "Saisir la clé Spotify", "Spotify-kulcs megadása", "Spotifyキーを入力", "輸入 Spotify 金鑰");
        Nv105T.p("sp_key_title", "Own Spotify key (optional)", "Kunci Spotify sendiri (opsional)", "Clé Spotify personnelle (facultatif)", "Saját Spotify-kulcs (opcionális)", "自分のSpotifyキー（任意）", "自己的 Spotify 金鑰（選用）");
        Nv105T.p("sp_key_help", "Optional, for advanced users. Without a key the Spotify tab uses the NovarioN server. With your own key (create an app at developer.spotify.com/dashboard, choose Web API, copy Client ID and Client Secret) the app talks to Spotify directly. Stored only on this phone.", "Opsional, untuk pengguna lanjutan. Tanpa kunci, tab Spotify memakai server NovarioN. Dengan kunci sendiri (buat app di developer.spotify.com/dashboard, pilih Web API, salin Client ID dan Client Secret) aplikasi langsung terhubung ke Spotify. Disimpan hanya di HP ini.", "Facultatif, pour utilisateurs avancés. Sans clé, l'onglet Spotify utilise le serveur NovarioN. Avec votre propre clé (créez une app sur developer.spotify.com/dashboard, Web API, copiez Client ID et Client Secret), l'app contacte Spotify directement. Stockée uniquement sur ce téléphone.", "Opcionális, haladóknak. Kulcs nélkül a Spotify lap a NovarioN szervert használja. Saját kulccsal (hozz létre alkalmazást a developer.spotify.com/dashboard oldalon, Web API, másold be a Client ID-t és Client Secretet) az app közvetlenül a Spotifyhoz kapcsolódik. Csak ezen a telefonon tároljuk.", "任意（上級者向け）。キーがなくてもSpotifyタブはNovarioNサーバーで動作します。自分のキー（developer.spotify.com/dashboardでアプリを作成しWeb APIを選択、Client IDとClient Secretをコピー）を使うと直接Spotifyに接続します。この端末にのみ保存されます。", "選用，進階使用者適用。沒有金鑰時 Spotify 分頁使用 NovarioN 伺服器。使用自己的金鑰（在 developer.spotify.com/dashboard 建立應用程式，選擇 Web API，複製 Client ID 和 Client Secret）時，應用程式會直接連線 Spotify。只會儲存在這部手機。");
        Nv105T.p("sp_key_set", "Key saved", "Kunci tersimpan", "Clé enregistrée", "Kulcs mentve", "キー保存済み", "已儲存金鑰");
        Nv105T.p("sp_key_none", "Not needed: the Spotify tab works through the NovarioN server", "Tidak wajib: tab Spotify jalan lewat server NovarioN", "Facultatif : l'onglet Spotify passe par le serveur NovarioN", "Nem szükséges: a Spotify lap a NovarioN szerveren keresztül működik", "不要：SpotifyタブはNovarioNサーバー経由で動作します", "不需要：Spotify 分頁透過 NovarioN 伺服器運作");
        Nv105T.p("sp_edit", "Set up", "Atur", "Configurer", "Beállítás", "設定", "設定");
        Nv105T.p("sp_show", "Show secret", "Tampilkan secret", "Afficher le secret", "Secret megjelenítése", "シークレットを表示", "顯示 Secret");
        Nv105T.p("sp_test", "Test", "Tes", "Tester", "Teszt", "テスト", "測試");
        Nv105T.p("sp_save", "Save", "Simpan", "Enregistrer", "Mentés", "保存", "儲存");
        Nv105T.p("sp_clear", "Clear", "Hapus", "Effacer", "Törlés", "消去", "清除");
        Nv105T.p("sp_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
        Nv105T.p("sp_testing", "Checking with Spotify…", "Mengecek ke Spotify…", "Vérification auprès de Spotify…", "Ellenőrzés a Spotifynál…", "Spotifyで確認中…", "正在向 Spotify 確認…");
        Nv105T.p("sp_ok", "Key works", "Kunci berfungsi", "La clé fonctionne", "A kulcs működik", "キーは有効です", "金鑰可用");
        Nv105T.p("sp_bad_key", "Spotify rejected this Client ID / Client Secret", "Spotify menolak Client ID / Client Secret ini", "Spotify a refusé ce Client ID / Client Secret", "A Spotify elutasította ezt a Client ID-t / Client Secretet", "SpotifyがこのClient ID / Client Secretを拒否しました", "Spotify 拒絕了此 Client ID / Client Secret");
        Nv105T.p("sp_fill", "Fill in both fields", "Isi kedua kolom", "Remplissez les deux champs", "Töltsd ki mindkét mezőt", "両方の欄を入力してください", "請填寫兩個欄位");
        Nv105T.p("sp_net", "Can't reach the music catalog. Check your connection.", "Tidak bisa terhubung ke katalog musik. Cek koneksimu.", "Impossible de joindre le catalogue musical. Vérifiez votre connexion.", "A zenei katalógus nem érhető el. Ellenőrizd a kapcsolatot.", "音楽カタログに接続できません。接続を確認してください。", "無法連線到音樂曲庫，請檢查網絡。");
        Nv105T.p("sp_rate", "Search is busy. Try again in %d s.", "Pencarian sedang sibuk. Coba lagi dalam %d detik.", "La recherche est occupée. Réessayez dans %d s.", "A keresés foglalt. Próbáld újra %d mp múlva.", "検索が混雑しています。%d秒後に再試行してください。", "搜尋繁忙，請於 %d 秒後再試。");
        Nv105T.p("sp_fail", "Search unavailable, try later", "Pencarian tidak tersedia, coba lagi nanti", "Recherche indisponible, réessayez plus tard", "A keresés nem érhető el, próbáld később", "検索は利用できません。後でお試しください", "搜尋暫時無法使用，請稍後再試");
        Nv105T.p("sp_premium", "Spotify search temporarily unavailable (app owner's Premium not active)", "Pencarian Spotify sementara tidak tersedia (Premium pemilik aplikasi belum aktif)", "Recherche Spotify temporairement indisponible (Premium du propriétaire de l'app inactif)", "A Spotify-keresés átmenetileg nem érhető el (az alkalmazás tulajdonosának Premiumja nem aktív)", "Spotify検索は一時的に利用できません（アプリ所有者のPremiumが有効ではありません）", "Spotify 搜尋暫時無法使用（應用程式擁有者的 Premium 未啟用）");
        Nv105T.p("sp_retry", "Retry", "Coba lagi", "Réessayer", "Újra", "再試行", "重試");
        Nv105T.p("sp_none", "No results", "Tidak ada hasil", "Aucun résultat", "Nincs találat", "結果がありません", "沒有結果");
        Nv105T.p("sp_songs", "Songs", "Lagu", "Titres", "Dalok", "曲", "歌曲");
        Nv105T.p("sp_albums", "Albums", "Album", "Albums", "Albumok", "アルバム", "專輯");
        Nv105T.p("sp_artists", "Artists", "Artis", "Artistes", "Előadók", "アーティスト", "藝人");
        Nv105T.p("sp_playlists", "Playlists", "Playlist", "Playlists", "Lejátszási listák", "プレイリスト", "播放清單");
        Nv105T.p("sp_k_song", "Song", "Lagu", "Titre", "Dal", "曲", "歌曲");
        Nv105T.p("sp_k_album", "Album", "Album", "Album", "Album", "アルバム", "專輯");
        Nv105T.p("sp_k_artist", "Artist", "Artis", "Artiste", "Előadó", "アーティスト", "藝人");
        Nv105T.p("sp_k_playlist", "Playlist", "Playlist", "Playlist", "Lejátszási lista", "プレイリスト", "播放清單");
        Nv105T.p("sp_tracks_n", "%d songs", "%d lagu", "%d titres", "%d dal", "%d曲", "%d 首歌曲");
        Nv105T.p("sp_matching", "Finding on YouTube Music…", "Mencari di YouTube Music…", "Recherche sur YouTube Music…", "Keresés a YouTube Musicban…", "YouTube Musicで検索中…", "正在 YouTube Music 尋找…");
        Nv105T.p("sp_matching_n", "Finding on YouTube Music… %d/%d", "Mencari di YouTube Music… %d/%d", "Recherche sur YouTube Music… %d/%d", "Keresés a YouTube Musicban… %d/%d", "YouTube Musicで検索中… %d/%d", "正在 YouTube Music 尋找… %d/%d");
        Nv105T.p("sp_nomatch", "Not found on YouTube Music", "Tidak ditemukan di YouTube Music", "Introuvable sur YouTube Music", "Nem található a YouTube Musicban", "YouTube Musicに見つかりません", "在 YouTube Music 找不到");
        Nv105T.p("sp_play_all", "Play all", "Putar semua", "Tout lire", "Összes lejátszása", "すべて再生", "全部播放");
        Nv105T.p("sp_popular", "Popular", "Populer", "Populaires", "Népszerű", "人気曲", "熱門");
        Nv105T.p("sp_pl_forbidden", "Spotify only lets this key read playlists owned by the key's account.", "Spotify hanya mengizinkan kunci ini membaca playlist milik akun pemilik kunci.", "Spotify ne permet à cette clé de lire que les playlists du compte propriétaire de la clé.", "A Spotify ezzel a kulccsal csak a kulcs fiókjához tartozó listákat engedi olvasni.", "このキーで読めるのは、キー所有アカウントのプレイリストだけです（Spotifyの制限）。", "Spotify 只允許此金鑰讀取金鑰擁有者帳戶的播放清單。");
        Nv105T.p("sp_empty_list", "No songs here.", "Tidak ada lagu di sini.", "Aucun titre ici.", "Itt nincs dal.", "曲がありません。", "這裡沒有歌曲。");
        Nv105T.p("sp_attr", "Data by Deezer", "Data dari Deezer", "Données fournies par Deezer", "Adatok: Deezer", "データ提供：Deezer", "資料由 Deezer 提供");
        Nv105T.p("sp_lib_search", "Search your library", "Cari di perpustakaanmu", "Rechercher dans votre bibliothèque", "Keresés a könyvtáradban", "ライブラリを検索", "搜尋你的音樂庫");
        Nv105T.p("sp_lib_sub", "Songs, albums, artists and playlists on this phone", "Lagu, album, artis, dan playlist di HP ini", "Titres, albums, artistes et playlists sur ce téléphone", "Dalok, albumok, előadók és listák ezen a telefonon", "この端末の曲、アルバム、アーティスト、プレイリスト", "此手機上的歌曲、專輯、藝人和播放清單");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    // =================================================================== key storage (app-private, phone only)
    static SharedPreferences kp() {
        Context c = NvCtx.ctx();
        return c.getSharedPreferences("nv106_spotify_key", Context.MODE_PRIVATE);
    }
    static String cid() { try { return kp().getString("cid", ""); } catch (Throwable e) { return ""; } }
    static String sec() { try { return kp().getString("sec", ""); } catch (Throwable e) { return ""; } }
    public static boolean hasKey() { return cid().length() > 0 && sec().length() > 0; }
    static void saveKey(String id, String s) {
        kp().edit().putString("cid", id.trim()).putString("sec", s.trim()).apply();
        synchronized (Nv106Sp.class) { token = null; tokenExp = 0; }
        RES.clear();
    }
    static void clearKey() {
        kp().edit().clear().apply();
        synchronized (Nv106Sp.class) { token = null; tokenExp = 0; }
        RES.clear();
    }

    // =================================================================== Web API
    static final class SpErr extends Exception {
        final int kind; final int wait; // kind: 1 bad key, 2 network, 3 rate limited, 4 forbidden, 5 other, 6 no key, 7 server, 8 owner Premium inactive
        SpErr(int kind, int wait, String m) { super(m); this.kind = kind; this.wait = wait; }
    }

    static volatile String token;
    static volatile long tokenExp;
    static volatile long blockedUntil;

    static String readAll(InputStream in) throws Exception {
        if (in == null) return "";
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[8192]; int r;
        try { while ((r = in.read(b)) > 0) bo.write(b, 0, r); } finally { try { in.close(); } catch (Throwable ignored) {} }
        return new String(bo.toByteArray(), "UTF-8");
    }

    /** Client-credentials token. Only place where the secret is used; it goes only to accounts.spotify.com. */
    static String fetchToken(String id, String secret) throws SpErr {
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL("https://accounts.spotify.com/api/token").openConnection();
            h.setConnectTimeout(12000); h.setReadTimeout(15000);
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            String basic = Base64.encodeToString((id.trim() + ":" + secret.trim()).getBytes("UTF-8"), Base64.NO_WRAP);
            h.setRequestProperty("Authorization", "Basic " + basic);
            h.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            OutputStream o = h.getOutputStream();
            o.write("grant_type=client_credentials".getBytes("UTF-8"));
            o.close();
            int code = h.getResponseCode();
            if (code == 429) throw rate(h);
            if (code == 400 || code == 401 || code == 403) throw new SpErr(1, 0, "token http " + code);
            if (code != 200) throw new SpErr(5, 0, "token http " + code);
            JSONObject j = new JSONObject(readAll(h.getInputStream()));
            String tk = j.optString("access_token", "");
            if (tk.length() == 0) throw new SpErr(1, 0, "no token");
            synchronized (Nv106Sp.class) {
                token = tk;
                tokenExp = System.currentTimeMillis() + Math.max(60, j.optInt("expires_in", 3600) - 60) * 1000L;
            }
            return tk;
        } catch (SpErr e) {
            throw e;
        } catch (java.io.IOException e) {
            throw new SpErr(2, 0, "network");
        } catch (Throwable e) {
            throw new SpErr(5, 0, "token");
        } finally {
            if (h != null) try { h.disconnect(); } catch (Throwable ignored) {}
        }
    }

    static SpErr rate(HttpURLConnection h) {
        int w = 30;
        try { String ra = h.getHeaderField("Retry-After"); if (ra != null) w = Math.max(1, Integer.parseInt(ra.trim())); } catch (Throwable ignored) {}
        blockedUntil = System.currentTimeMillis() + w * 1000L;
        return new SpErr(3, w, "429");
    }

    static String tok() throws SpErr {
        String tk = token;
        if (tk != null && System.currentTimeMillis() < tokenExp) return tk;
        if (!hasKey()) throw new SpErr(6, 0, "no key");
        return fetchToken(cid(), sec());
    }

    /** GET https://api.spotify.com/v1/... ; refreshes the token once on 401, stops on 429 (Retry-After). */
    /** 1.07: true when the Spotify tab can work without a user key (Nova's Cloudflare Worker proxy). */
    public static boolean workerOn() { return Nv107Cfg.workerBase() != null; }
    public static boolean usable() { return true; } // 1.07: Deezer public API, no key

    /** 1.07: GET {worker}/v1/... with NO Authorization header; the worker adds the Spotify token. */
    static JSONObject apiWorker(String pathAndQuery) throws SpErr {
        String base = Nv107Cfg.workerBase();
        if (base == null) throw new SpErr(6, 0, "no key");
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(base + "/v1/" + pathAndQuery).openConnection();
            h.setConnectTimeout(12000); h.setReadTimeout(15000);
            h.setRequestProperty("Accept", "application/json");
            int code = h.getResponseCode();
            if (code == 429) throw rate(h);
            if (code == 200) return new JSONObject(readAll(h.getInputStream()));
            String err = ""; String raw = "";
            try { raw = readAll(h.getErrorStream()); } catch (Throwable ignored) {}
            try { err = new JSONObject(raw).optString("error", ""); } catch (Throwable ignored) {}
            if (code == 403 && premiumErr(raw)) throw new SpErr(8, 0, "worker 403 premium");
            // server_not_configured (500), spotify_auth_failed (502), upstream 401 -> server-side problem
            if ("server_not_configured".equals(err) || "spotify_auth_failed".equals(err) || code == 401 || code >= 500) throw new SpErr(7, 0, "worker " + code + " " + err);
            if (code == 403 || code == 404) throw new SpErr(4, 0, "worker " + code);
            throw new SpErr(5, 0, "worker " + code);
        } catch (SpErr e) {
            throw e;
        } catch (java.io.IOException e) {
            throw new SpErr(2, 0, "network");
        } catch (Throwable e) {
            throw new SpErr(5, 0, "parse");
        } finally {
            if (h != null) try { h.disconnect(); } catch (Throwable ignored) {}
        }
    }

    static JSONObject api(String pathAndQuery) throws SpErr {
        long now = System.currentTimeMillis();
        if (now < blockedUntil) throw new SpErr(3, (int) ((blockedUntil - now + 999) / 1000), "blocked");
        if (!hasKey() && workerOn()) return apiWorker(pathAndQuery);
        for (int attempt = 0; attempt < 2; attempt++) {
            String tk = tok();
            HttpURLConnection h = null;
            try {
                h = (HttpURLConnection) new URL("https://api.spotify.com/v1/" + pathAndQuery).openConnection();
                h.setConnectTimeout(12000); h.setReadTimeout(15000);
                h.setRequestProperty("Authorization", "Bearer " + tk);
                h.setRequestProperty("Accept", "application/json");
                int code = h.getResponseCode();
                if (code == 401 && attempt == 0) {
                    synchronized (Nv106Sp.class) { token = null; tokenExp = 0; }
                    continue;
                }
                if (code == 429) throw rate(h);
                if (code == 401) throw new SpErr(1, 0, "api 401");
                if (code == 403) { String raw = ""; try { raw = readAll(h.getErrorStream()); } catch (Throwable ignored) {} if (premiumErr(raw)) throw new SpErr(8, 0, "api 403 premium"); }
                if (code == 403 || code == 404) throw new SpErr(4, 0, "api " + code);
                if (code != 200) throw new SpErr(5, 0, "api " + code);
                return new JSONObject(readAll(h.getInputStream()));
            } catch (SpErr e) {
                throw e;
            } catch (java.io.IOException e) {
                throw new SpErr(2, 0, "network");
            } catch (Throwable e) {
                throw new SpErr(5, 0, "parse");
            } finally {
                if (h != null) try { h.disconnect(); } catch (Throwable ignored) {}
            }
        }
        throw new SpErr(1, 0, "api 401");
    }

    /** 1.07: Spotify dev-mode apps answer 403 "Active premium subscription required for the owner of the app". */
    static boolean premiumErr(String raw) {
        if (raw == null) return false;
        String l = raw.toLowerCase(java.util.Locale.ROOT);
        return l.contains("premium") && (l.contains("owner") || l.contains("subscription"));
    }

    static String enc(String s) { try { return URLEncoder.encode(s, "UTF-8").replace("+", "%20"); } catch (Throwable e) { return s; } }

    // =================================================================== model + parsing (pure Java, unit-tested offline)
    public static final class It {
        public String kind;   // track | album | artist | playlist
        public String id, name, sub, img;
        public List<String> artists = new ArrayList<String>();
        public int durMs;
        public String album;
        public int total = -1;
        public String imgL, isrc;
    }

    public static final class Res {
        public final List<It> tracks = new ArrayList<It>(), albums = new ArrayList<It>(), artists = new ArrayList<It>(), playlists = new ArrayList<It>();
        public boolean empty() { return tracks.isEmpty() && albums.isEmpty() && artists.isEmpty() && playlists.isEmpty(); }
    }

    static String img(JSONArray imgs, boolean small) {
        if (imgs == null || imgs.length() == 0) return null;
        // Spotify lists images largest first; pick ~300px for rows
        String best = null; int bestD = Integer.MAX_VALUE;
        for (int i = 0; i < imgs.length(); i++) {
            JSONObject o = imgs.optJSONObject(i);
            if (o == null) continue;
            String u = o.optString("url", null);
            if (u == null || u.length() == 0) continue;
            int w = o.optInt("width", 0);
            int d = w <= 0 ? 5000 : Math.abs(w - (small ? 300 : 640));
            if (best == null || d < bestD) { best = u; bestD = d; }
        }
        return best;
    }

    static List<String> artistNames(JSONArray a) {
        List<String> r = new ArrayList<String>();
        if (a == null) return r;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && o.optString("name", "").length() > 0) r.add(o.optString("name"));
        }
        return r;
    }

    public static It track(JSONObject o, String albumImg, String albumName) {
        if (o == null || o.isNull("id") || o.optString("id", "").length() == 0) return null;
        if ("episode".equals(o.optString("type", "track"))) return null;
        It t = new It();
        t.kind = "track";
        t.id = o.optString("id");
        t.name = o.optString("name", "");
        t.artists = artistNames(o.optJSONArray("artists"));
        t.durMs = o.optInt("duration_ms", 0);
        JSONObject al = o.optJSONObject("album");
        t.album = al != null ? al.optString("name", albumName) : albumName;
        t.img = al != null ? img(al.optJSONArray("images"), true) : null;
        if (t.img == null) t.img = albumImg;
        t.sub = TextUtils.join(", ", t.artists);
        return t;
    }

    public static Res parseSearch(JSONObject j) {
        Res r = new Res();
        JSONArray a = j.optJSONObject("tracks") != null ? j.optJSONObject("tracks").optJSONArray("items") : null;
        if (a != null) for (int i = 0; i < a.length(); i++) { It t = track(a.optJSONObject(i), null, null); if (t != null) r.tracks.add(t); }
        a = j.optJSONObject("albums") != null ? j.optJSONObject("albums").optJSONArray("items") : null;
        if (a != null) for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i); if (o == null || o.optString("id", "").length() == 0) continue;
            It t = new It(); t.kind = "album"; t.id = o.optString("id"); t.name = o.optString("name", "");
            t.artists = artistNames(o.optJSONArray("artists")); t.img = img(o.optJSONArray("images"), true);
            t.total = o.optInt("total_tracks", -1);
            String yr = o.optString("release_date", ""); if (yr.length() >= 4) yr = yr.substring(0, 4);
            t.sub = TextUtils.join(", ", t.artists) + (yr.length() == 4 ? " • " + yr : "");
            r.albums.add(t);
        }
        a = j.optJSONObject("artists") != null ? j.optJSONObject("artists").optJSONArray("items") : null;
        if (a != null) for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i); if (o == null || o.optString("id", "").length() == 0) continue;
            It t = new It(); t.kind = "artist"; t.id = o.optString("id"); t.name = o.optString("name", "");
            t.img = img(o.optJSONArray("images"), true); t.sub = "";
            r.artists.add(t);
        }
        a = j.optJSONObject("playlists") != null ? j.optJSONObject("playlists").optJSONArray("items") : null;
        if (a != null) for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i); if (o == null || o.optString("id", "").length() == 0) continue; // Spotify returns null entries here
            It t = new It(); t.kind = "playlist"; t.id = o.optString("id"); t.name = o.optString("name", "");
            t.img = img(o.optJSONArray("images"), true);
            JSONObject ow = o.optJSONObject("owner");
            JSONObject tr = o.optJSONObject("items") != null ? o.optJSONObject("items") : o.optJSONObject("tracks");
            t.total = tr != null ? tr.optInt("total", -1) : -1;
            t.sub = ow != null ? ow.optString("display_name", "") : "";
            r.playlists.add(t);
        }
        return r;
    }

    /** Tracks of a list response: album tracks (items = tracks) or playlist items (items[].item / items[].track). */
    public static List<It> parseTracks(JSONObject j, String albumImg, String albumName) {
        List<It> r = new ArrayList<It>();
        JSONArray a = j.optJSONArray("items");
        if (a == null && j.optJSONArray("tracks") != null) a = j.optJSONArray("tracks"); // artist top-tracks
        if (a == null) return r;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            JSONObject inner = o.optJSONObject("item") != null ? o.optJSONObject("item") : o.optJSONObject("track");
            It t = track(inner != null ? inner : o, albumImg, albumName);
            if (t != null) r.add(t);
        }
        return r;
    }

    static final Map<String, Res> RES = new LinkedHashMap<String, Res>(32, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, Res> e) { return size() > 30; }
    };

    // =================================================================== DEEZER_107: catalog from api.deezer.com (free, no key, no login)
    static final ExecutorService DZP = Executors.newFixedThreadPool(4);
    static final String DZ = "https://api.deezer.com/";

    /** GET api.deezer.com; Deezer reports errors as HTTP 200 + {"error":{code,...}}. code 4 = quota (50 req / 5 s). */
    static JSONObject dz(String pathAndQuery) throws SpErr {
        long now = System.currentTimeMillis();
        if (now < blockedUntil) throw new SpErr(3, (int) ((blockedUntil - now + 999) / 1000), "blocked");
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(DZ + pathAndQuery).openConnection();
            h.setConnectTimeout(12000); h.setReadTimeout(15000);
            h.setRequestProperty("Accept", "application/json");
            int code = h.getResponseCode();
            if (code == 429) throw rate(h);
            if (code != 200) throw new SpErr(code >= 500 ? 7 : 5, 0, "dz " + code);
            JSONObject j = new JSONObject(readAll(h.getInputStream()));
            JSONObject e = j.optJSONObject("error");
            if (e != null) {
                int ec = e.optInt("code", 0);
                if (ec == 4) { blockedUntil = System.currentTimeMillis() + 5000L; throw new SpErr(3, 5, "dz quota"); }
                if (ec == 800 || ec == 801 || ec == 802) throw new SpErr(4, 0, "dz no data");
                throw new SpErr(5, 0, "dz err " + ec);
            }
            return j;
        } catch (SpErr e) {
            throw e;
        } catch (java.io.IOException e) {
            throw new SpErr(2, 0, "network");
        } catch (Throwable e) {
            throw new SpErr(5, 0, "parse");
        } finally {
            if (h != null) try { h.disconnect(); } catch (Throwable ignored) {}
        }
    }

    static String s(JSONObject o, String k) { if (o == null || o.isNull(k)) return ""; return o.optString(k, ""); }
    static String id(JSONObject o) { if (o == null) return ""; Object v = o.opt("id"); return v == null || o.isNull("id") ? "" : String.valueOf(v); }

    public static It dzTrack(JSONObject o, String albumImg, String albumImgL, String albumName) {
        if (o == null || id(o).length() == 0) return null;
        if (o.has("readable") && !o.optBoolean("readable", true) && o.optString("title", "").length() == 0) return null;
        It t = new It();
        t.kind = "track"; t.id = "dz" + id(o);
        t.name = s(o, "title");
        if (t.name.length() == 0) return null;
        JSONObject ar = o.optJSONObject("artist");
        if (ar != null && s(ar, "name").length() > 0) t.artists.add(s(ar, "name"));
        JSONArray contrib = o.optJSONArray("contributors");
        if (contrib != null) for (int i = 0; i < contrib.length(); i++) { String n = s(contrib.optJSONObject(i), "name"); if (n.length() > 0 && !t.artists.contains(n)) t.artists.add(n); }
        t.durMs = o.optInt("duration", 0) * 1000;
        t.isrc = s(o, "isrc");
        JSONObject al = o.optJSONObject("album");
        t.album = al != null ? s(al, "title") : (albumName == null ? "" : albumName);
        t.img = al != null ? s(al, "cover_medium") : "";
        t.imgL = al != null ? s(al, "cover_xl") : "";
        if (t.img.length() == 0) t.img = albumImg;
        if (t.imgL == null || t.imgL.length() == 0) t.imgL = albumImgL != null ? albumImgL : t.img;
        t.sub = TextUtils.join(", ", t.artists);
        return t;
    }

    public static List<It> dzTracks(JSONObject j, String albumImg, String albumImgL, String albumName) {
        List<It> r = new ArrayList<It>();
        JSONArray a = j == null ? null : j.optJSONArray("data");
        if (a == null) return r;
        for (int i = 0; i < a.length(); i++) { It t = dzTrack(a.optJSONObject(i), albumImg, albumImgL, albumName); if (t != null) r.add(t); }
        return r;
    }

    public static List<It> dzAlbums(JSONObject j, String artistName) {
        List<It> r = new ArrayList<It>();
        JSONArray a = j == null ? null : j.optJSONArray("data");
        if (a == null) return r;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i); if (o == null || id(o).length() == 0) continue;
            It t = new It(); t.kind = "album"; t.id = id(o); t.name = s(o, "title");
            JSONObject ar = o.optJSONObject("artist");
            String an = ar != null ? s(ar, "name") : (artistName == null ? "" : artistName);
            if (an.length() > 0) t.artists.add(an);
            t.img = s(o, "cover_medium"); t.imgL = s(o, "cover_xl");
            t.total = o.optInt("nb_tracks", -1);
            String yr = s(o, "release_date"); if (yr.length() >= 4) yr = yr.substring(0, 4);
            t.sub = an + (yr.length() == 4 ? (an.length() > 0 ? " • " : "") + yr : "");
            r.add(t);
        }
        return r;
    }

    public static List<It> dzArtists(JSONObject j) {
        List<It> r = new ArrayList<It>();
        JSONArray a = j == null ? null : j.optJSONArray("data");
        if (a == null) return r;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i); if (o == null || id(o).length() == 0) continue;
            It t = new It(); t.kind = "artist"; t.id = id(o); t.name = s(o, "name");
            t.img = s(o, "picture_medium"); t.imgL = s(o, "picture_xl"); t.sub = "";
            r.add(t);
        }
        return r;
    }

    public static List<It> dzPlaylists(JSONObject j) {
        List<It> r = new ArrayList<It>();
        JSONArray a = j == null ? null : j.optJSONArray("data");
        if (a == null) return r;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i); if (o == null || id(o).length() == 0) continue;
            It t = new It(); t.kind = "playlist"; t.id = id(o); t.name = s(o, "title");
            t.img = s(o, "picture_medium"); t.imgL = s(o, "picture_xl");
            t.total = o.optInt("nb_tracks", -1);
            JSONObject u = o.optJSONObject("user"); if (u == null) u = o.optJSONObject("creator");
            t.sub = u != null ? s(u, "name") : "";
            r.add(t);
        }
        return r;
    }

    static Res search(final String q) throws SpErr {
        String k = q.trim().toLowerCase();
        synchronized (RES) { Res c = RES.get(k); if (c != null) return c; }
        // international: Deezer search has no country parameter here (worldwide catalog)
        final String e = enc(q.trim());
        final String[] paths = {"search?q=" + e + "&limit=25", "search/artist?q=" + e + "&limit=10", "search/album?q=" + e + "&limit=25", "search/playlist?q=" + e + "&limit=25"};
        final JSONObject[] out = new JSONObject[4];
        final SpErr[] errs = new SpErr[4];
        java.util.List<java.util.concurrent.Future<?>> fs = new ArrayList<java.util.concurrent.Future<?>>();
        for (int i = 0; i < 4; i++) {
            final int n = i;
            fs.add(DZP.submit(new Runnable() { public void run() { try { out[n] = dz(paths[n]); } catch (SpErr x) { errs[n] = x; } } }));
        }
        for (java.util.concurrent.Future<?> f : fs) { try { f.get(); } catch (Throwable ignored) {} }
        if (out[0] == null && out[1] == null && out[2] == null && out[3] == null) throw errs[0] != null ? errs[0] : new SpErr(5, 0, "dz");
        Res r = new Res();
        r.tracks.addAll(dzTracks(out[0], null, null, null));
        r.artists.addAll(dzArtists(out[1]));
        r.albums.addAll(dzAlbums(out[2], null));
        r.playlists.addAll(dzPlaylists(out[3]));
        synchronized (RES) { RES.put(k, r); }
        return r;
    }

    static final class ListData { List<It> tracks = new ArrayList<It>(); List<It> albums = new ArrayList<It>(); int msg; }

    static final int MAX_LIST = 200;

    /** Follows Deezer's "next" links (same host only) up to MAX_LIST tracks. */
    static List<It> dzPaged(String first, String img, String imgL, String albumName) throws SpErr {
        List<It> r = new ArrayList<It>();
        String path = first;
        int pages = 0;
        while (path != null && r.size() < MAX_LIST && pages < 5) {
            JSONObject j = dz(path);
            r.addAll(dzTracks(j, img, imgL, albumName));
            pages++;
            String nx = j.optString("next", "");
            path = nx.startsWith(DZ) ? nx.substring(DZ.length()) : null;
        }
        if (r.size() > MAX_LIST) r = new ArrayList<It>(r.subList(0, MAX_LIST));
        return r;
    }

    static ListData load(It it) throws SpErr {
        ListData d = new ListData();
        if ("album".equals(it.kind)) {
            d.tracks = dzPaged("album/" + it.id + "/tracks?limit=100", it.img, it.imgL, it.name);
        } else if ("playlist".equals(it.kind)) {
            try { d.tracks = dzPaged("playlist/" + it.id + "/tracks?limit=100", null, null, null); }
            catch (SpErr e) { if (e.kind != 4) throw e; }
        } else if ("artist".equals(it.kind)) {
            try { d.tracks = dzTracks(dz("artist/" + it.id + "/top?limit=50"), null, null, null); }
            catch (SpErr e) { if (e.kind != 4) throw e; }
            try { d.albums = dzAlbums(dz("artist/" + it.id + "/albums?limit=25"), it.name); }
            catch (SpErr e) { if (e.kind != 4) throw e; }
        }
        return d;
    }

    /** Tab label = the one string resource search_source_device (currently "Spotify"). */
    static String brand(Context c) {
        try { int r = c.getResources().getIdentifier("search_source_device", "string", c.getPackageName()); if (r != 0) return c.getString(r); } catch (Throwable ignored) {}
        return "Spotify";
    }

    static TextView attr(Context c) {
        TextView a = new TextView(c);
        a.setText(t("sp_attr")); a.setTextColor(fg2(c)); a.setTextSize(11); a.setAlpha(0.7f); a.setGravity(Gravity.CENTER);
        a.setPadding(dp(c, 16), dp(c, 18), dp(c, 16), dp(c, 8));
        return a;
    }

    // =================================================================== YouTube Music matching
    static final Map<String, NvYtm.Item> MATCHED = new HashMap<String, NvYtm.Item>();
    static final Set<String> UNMATCHED = new HashSet<String>();

    public static String norm(String s) {
        if (s == null) return "";
        String x = s.toLowerCase();
        x = java.text.Normalizer.normalize(x, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        x = x.replace('&', ' ').replaceAll("[^\\p{L}\\p{N} ]+", " ").replaceAll("\\s+", " ").trim();
        return x;
    }

    /** Title without "(feat. …)", "[…]", " - Remastered 2011" etc. */
    public static String core(String s) {
        if (s == null) return "";
        String x = s.replaceAll("\\([^)]*\\)", " ").replaceAll("\\[[^\\]]*\\]", " ");
        int i = x.indexOf(" - ");
        if (i > 0) x = x.substring(0, i);
        return norm(x);
    }

    static double dice(String a, String b) {
        if (a.length() == 0 || b.length() == 0) return 0;
        if (a.equals(b)) return 1;
        List<String> x = Arrays.asList(a.split(" ")), y = new ArrayList<String>(Arrays.asList(b.split(" ")));
        int hit = 0;
        for (String w : x) if (y.remove(w)) hit++;
        return 2.0 * hit / (x.size() + b.split(" ").length);
    }

    public static double score(It sp, String ytTitle, String ytArtists, int ytDurSec) {
        double ts = Math.max(dice(core(sp.name), core(ytTitle)), dice(norm(sp.name), norm(ytTitle)));
        String ya = " " + norm(ytArtists) + " ";
        boolean ah = false;
        for (String a : sp.artists) {
            String na = norm(a);
            if (na.length() > 0 && (ya.contains(" " + na + " ") || (ya.trim().length() > 0 && (" " + na + " ").contains(ya)))) { ah = true; break; }
        }
        double s = ts * 0.6 + (ah ? 0.35 : 0);
        boolean durKnown = ytDurSec > 0 && sp.durMs > 0;
        int d = durKnown ? Math.abs(ytDurSec - sp.durMs / 1000) : -1;
        if (durKnown) { if (d <= 4) s += 0.15; else if (d <= 10) s += 0.05; else if (d > 30) s -= 0.3; }
        if (ts < 0.7) return 0;
        if (!ah && !(ts >= 0.9 && durKnown && d <= 4)) return 0;
        return s;
    }

    static final double ACCEPT = 0.62;

    /** Returns the matched YouTube Music song, or null (= never play something else). Runs on a worker thread. */
    static NvYtm.Item match(It sp) {
        synchronized (MATCHED) {
            NvYtm.Item m = MATCHED.get(sp.id);
            if (m != null) return m;
            if (UNMATCHED.contains(sp.id)) return null;
        }
        NvYtm.Item best = null; double bs = 0;
        String a0 = sp.artists.isEmpty() ? "" : sp.artists.get(0);
        String[] qs = {sp.name + " " + a0, core(sp.name) + " " + a0};
        for (int qi = 0; qi < qs.length && best == null; qi++) {
            if (qi == 1 && core(sp.name).equals(norm(sp.name))) break;
            try {
                List<NvYtm.Item> list = NvYtm.searchSongs(qs[qi].trim());
                int n = 0;
                for (NvYtm.Item y : list) {
                    if (++n > 10) break;
                    if (y.id == null) continue;
                    double s = score(sp, y.title, (y.artistName == null ? "" : y.artistName) + " " + (y.subtitle == null ? "" : y.subtitle), y.duration);
                    if (s > bs) { bs = s; best = y; }
                }
            } catch (Throwable e) { Log.w(TAG, "sp match"); }
            if (bs < ACCEPT) best = null;
        }
        synchronized (MATCHED) { if (best != null) MATCHED.put(sp.id, best); else UNMATCHED.add(sp.id); }
        return best;
    }

    // =================================================================== search screen hooks
    static volatile WeakReference<NavHostController> NAV = new WeakReference<NavHostController>(null);
    static volatile long libPendingAt;
    static volatile WeakReference<Object> libOwner = new WeakReference<Object>(null);

    /** Patched into MainActivity.handleRecognitionIntent / SearchScreen.handleSearch: remember the NavHostController. */
    public static void nav(Object n) {
        try { if (n instanceof NavHostController) NAV = new WeakReference<NavHostController>((NavHostController) n); } catch (Throwable ignored) {}
    }

    static boolean isLib(Composer c) {
        Object owner = null;
        try { owner = LocalViewModelStoreOwner.getCurrent(c); } catch (Throwable ignored) {}
        if (owner == null) return false;
        if (libPendingAt > 0 && System.currentTimeMillis() - libPendingAt < 8000L) {
            libOwner = new WeakReference<Object>(owner);
            libPendingAt = 0;
        }
        return owner == libOwner.get();
    }

    /** Replaces SearchSourceSwitch(...) in the search screen: hidden in library mode. */
    public static void sourceSwitch(List list, int idx, Function1 onSel, androidx.compose.ui.Modifier mod, Composer c, int flags) {
        if (isLib(c)) return;
        SearchSourceSwitchKt.SearchSourceSwitch(list, idx, onSel, mod, c, flags);
    }

    /** Replaces searchSource.ordinal(): library mode always shows local (device) search. */
    public static int mode(Enum e, Composer c) {
        if (isLib(c)) return 0;
        return e.ordinal();
    }

    static volatile String Q = "";

    /** Replaces LocalSearchScreen(...) in the search screen: Spotify tab, or the real local search in library mode. */
    public static void content(String q, Function0 back, boolean z, Object vm, Composer c, int flags) {
        if (isLib(c)) {
            LocalSearchScreenKt.LocalSearchScreen(q, back, z, null, c, flags);
            return;
        }
        Q = q == null ? "" : q;
        // r19 (NOTES-170): fresh update lambda per recomposition. The old
        // static SP_UPDATE made AndroidView skip forever after first
        // composition (skippable on factory/modifier/update identity), so
        // typing on the Spotify tab never re-bound the query — only
        // submit (onSubmit) searched. bind() itself debounces/dedupes.
        final String fq = Q;
        AndroidView_androidKt.AndroidView(SP_FACTORY, SizeKt.fillMaxSize(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f),
                new Function1() { public Object invoke(Object o) { try { ((SpView) o).bind(fq, false); } catch (Throwable ignored) {} return Unit.INSTANCE; } },
                c, 0, 0);
    }

    static final Function1 SP_FACTORY = new Function1() { public Object invoke(Object o) { SpView v = new SpView((Context) o); v.bind(Q, false); return v; } };

    static volatile WeakReference<SpView> CUR = new WeakReference<SpView>(null);

    /** Patched at the top of SearchScreen.handleSearch: keyboard "search" on the Spotify tab searches Spotify instead of opening YouTube results. */
    public static boolean onSubmit(String q) {
        try {
            SpView v = CUR.get();
            if (v != null && v.isAttachedToWindow() && v.isShown()) { v.bind(q, true); v.hideKb(); return true; }
        } catch (Throwable ignored) {}
        return false;
    }

    // =================================================================== Library row -> library search
    static final Function1 LIB_FACTORY = new Function1() { public Object invoke(Object o) { return libRow((Context) o); } };
    static final Function1 LIB_UPDATE = new Function1() { public Object invoke(Object o) { return Unit.INSTANCE; } };
    public static final ComposableLambdaImpl LIB = new ComposableLambdaImpl(true, 0x4e5d1061, new Function3() {
        public Object invoke(Object scope, Object composer, Object flags) {
            AndroidView_androidKt.AndroidView(LIB_FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), LIB_UPDATE, (Composer) composer, 0, 0);
            return Unit.INSTANCE;
        }
    });

    static boolean dark(Context c) {
        if (Nv163Search.isSearchMode()) return true;   // r12: Search menu is black regardless of theme
        try { return Nv160Set.effDark(NvUtil.dark(c)); } catch (Throwable e) { return NvUtil.dark(c); }   // r9-set
    }
    static int fg(Context c) { return dark(c) ? 0xFFFFFFFF : 0xFF1A1C20; }
    static int fg2(Context c) { return dark(c) ? 0xB3FFFFFF : 0x99141820; }
    static int cardC(Context c) { return dark(c) ? 0x26FFFFFF : 0x14000000; }
    static int dp(Context c, float v) { return NvUtil.dp(c, v); }

    static View libRow(final Context c) {
        try { NvCtx.init(c); } catch (Throwable ignored) {}
        FrameLayout wrap = new FrameLayout(c);
        int pad = dp(c, 12);
        wrap.setPadding(pad, dp(c, 6), pad, dp(c, 2));
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new Nv225Gd();
        bg.setCornerRadius(dp(c, 26)); bg.setColor(cardC(c));
        row.setBackground(bg);
        row.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
        TextView ic = new TextView(c);
        ic.setText("\u2315"); ic.setTextSize(20); ic.setTextColor(fg(c)); ic.setGravity(Gravity.CENTER);
        row.addView(ic, new LinearLayout.LayoutParams(dp(c, 28), dp(c, 28)));
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView a = new TextView(c);
        a.setText(t("sp_lib_search")); a.setTextColor(fg(c)); a.setTextSize(15.5f); a.setTypeface(Typeface.DEFAULT_BOLD);
        TextView b = new TextView(c);
        b.setText(t("sp_lib_sub")); b.setTextColor(fg2(c)); b.setTextSize(12.5f); b.setSingleLine(true); b.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(a); col.addView(b);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.leftMargin = dp(c, 12);
        row.addView(col, lp);
        row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openLibSearch(); } });
        wrap.addView(row, new FrameLayout.LayoutParams(-1, -2));
        return wrap;
    }

    static void openLibSearch() {
        NavHostController n = NAV.get();
        if (n == null) { Toast.makeText(NvCtx.ctx(), t("sp_fail"), Toast.LENGTH_SHORT).show(); return; }
        try {
            libPendingAt = System.currentTimeMillis();
            Nv163Search.arm(Nv163SearchPure.SRC_LIBRARY, false);   // r12: Perpustakaan in the Search menu
            NavHostController.navigate$default(n, "search_input", null, 6);
        } catch (Throwable e) {
            libPendingAt = 0;
            Log.w(TAG, "lib search nav", e);
        }
    }

    // =================================================================== Settings > Account > Spotify: key card
    static final Function1 KEY_FACTORY = new Function1() { public Object invoke(Object o) { return keyCardView((Context) o); } };
    static final Function1 KEY_UPDATE = new Function1() { public Object invoke(Object o) { try { refreshKeyCard((View) o); } catch (Throwable ignored) {} return Unit.INSTANCE; } };

    /** Inserted at the end of SpotifyConnectContent's column. */
    public static void keyCard(Composer c) {
        if (true) return; // 1.07: tab uses Deezer, no Spotify key card
        try {
            AndroidView_androidKt.AndroidView(KEY_FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), KEY_UPDATE, c, 0, 0);
        } catch (Throwable e) { Log.w(TAG, "key card", e); }
    }

    static View keyCardView(final Context c) {
        try { NvCtx.init(c); } catch (Throwable ignored) {}
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(c, 20), 0, dp(c, 8));
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new Nv225Gd();
        bg.setCornerRadius(dp(c, 16)); bg.setColor(cardC(c));
        card.setBackground(bg);
        card.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView ti = new TextView(c);
        ti.setText(t("sp_key_title")); ti.setTextColor(fg(c)); ti.setTextSize(16); ti.setTypeface(Typeface.DEFAULT_BOLD);
        TextView st = new TextView(c);
        st.setTag("st"); st.setTextSize(13);
        col.addView(ti); col.addView(st);
        top.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView btn = pill(c, t("sp_edit"), true);
        btn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { keyDialog(v.getContext(), null); } });
        top.addView(btn);
        card.addView(top);
        TextView help = new TextView(c);
        help.setText(t("sp_key_help")); help.setTextColor(fg2(c)); help.setTextSize(12.5f);
        help.setPadding(0, dp(c, 8), 0, 0);
        card.addView(help);
        box.addView(card, new LinearLayout.LayoutParams(-1, -2));
        KEYROOT = new WeakReference<View>(box);
        refreshKeyCard(box);
        return box;
    }

    static void refreshKeyCard(View v) {
        TextView st = (TextView) v.findViewWithTag("st");
        if (st == null) return;
        Context c = v.getContext();
        boolean k = hasKey();
        st.setText(k ? t("sp_key_set") + " • Client ID " + mask(cid()) : t("sp_key_none"));
        st.setTextColor(k ? GREEN : fg2(c));
    }

    static String mask(String id) {
        if (id == null || id.length() < 6) return "…";
        return id.substring(0, 4) + "…" + id.substring(id.length() - 2);
    }

    static TextView pill(Context c, String text, boolean filled) {
        TextView b = new TextView(c);
        b.setText(text);
        b.setTextSize(14); b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 16), dp(c, 9), dp(c, 16), dp(c, 9));
        GradientDrawable g = new Nv225Gd();
        g.setCornerRadius(dp(c, 22));
        if (filled) { g.setColor(GREEN); b.setTextColor(0xFF07140B); }
        else { g.setColor(0x00000000); g.setStroke(dp(c, 1.2f), fg2(c)); b.setTextColor(fg(c)); }
        b.setBackground(g);
        b.setClickable(true);
        return b;
    }

    static void keyDialog(final Context c, final Runnable after) {
        final Dialog d = new Dialog(c);
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        final boolean dk = dark(c);
        final int fg = dk ? 0xFFFFFFFF : 0xFF1A1C20, fg2 = dk ? 0xB3FFFFFF : 0x99141820;
        ScrollView sv = new ScrollView(c);
        LinearLayout p = new LinearLayout(c);
        p.setOrientation(LinearLayout.VERTICAL);
        int pp = dp(c, 20);
        p.setPadding(pp, pp, pp, pp);
        GradientDrawable bg = new Nv225Gd();
        bg.setCornerRadius(dp(c, 22)); bg.setColor(dk ? 0xFF15181D : 0xFFFFFFFF);
        p.setBackground(bg);
        TextView ti = new TextView(c);
        ti.setText(t("sp_key_title")); ti.setTextColor(fg); ti.setTextSize(19); ti.setTypeface(Typeface.DEFAULT_BOLD);
        p.addView(ti);
        TextView help = new TextView(c);
        help.setText(t("sp_key_help")); help.setTextColor(fg2); help.setTextSize(13);
        help.setPadding(0, dp(c, 6), 0, dp(c, 12));
        p.addView(help);
        final EditText id = field(c, "Client ID", fg, fg2, dk);
        id.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        id.setText(cid());
        p.addView(id, new LinearLayout.LayoutParams(-1, -2));
        final EditText sc = field(c, "Client Secret", fg, fg2, dk);
        final int hidden = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
        final int shown = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD;
        sc.setInputType(hidden);
        sc.setText(sec());
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(c, 10);
        p.addView(sc, slp);
        CheckBox show = new CheckBox(c);
        show.setText(t("sp_show")); show.setTextColor(fg2);
        show.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean on) { int s = sc.getSelectionEnd(); sc.setInputType(on ? shown : hidden); try { sc.setSelection(Math.max(0, s)); } catch (Throwable ignored) {} }
        });
        p.addView(show);
        final TextView status = new TextView(c);
        status.setTextSize(13.5f); status.setTextColor(fg2);
        status.setPadding(0, dp(c, 6), 0, dp(c, 6));
        p.addView(status);
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        TextView clear = pill(c, t("sp_clear"), false);
        TextView test = pill(c, t("sp_test"), false);
        TextView save = pill(c, t("sp_save"), true);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
        blp.leftMargin = dp(c, 8);
        row.addView(clear, blp); row.addView(test, blp); row.addView(save, blp);
        p.addView(row, new LinearLayout.LayoutParams(-1, -2));
        TextView close = new TextView(c);
        close.setText(t("sp_close")); close.setTextColor(fg2); close.setTextSize(14);
        close.setGravity(Gravity.CENTER); close.setPadding(0, dp(c, 14), 0, 0);
        p.addView(close, new LinearLayout.LayoutParams(-1, -2));

        test.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            final String a = id.getText().toString().trim(), b = sc.getText().toString().trim();
            if (a.length() == 0 || b.length() == 0) { status.setText(t("sp_fill")); status.setTextColor(0xFFE5484D); return; }
            status.setText(t("sp_testing")); status.setTextColor(fg2);
            API.execute(new Runnable() { public void run() {
                String msg; int col;
                try { probe(a, b); msg = t("sp_ok"); col = GREEN; }
                catch (SpErr e) { msg = errText(e); col = 0xFFE5484D; }
                final String m = msg; final int cc = col;
                MAIN.post(new Runnable() { public void run() { status.setText(m); status.setTextColor(cc); } });
            }});
        }});
        save.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            String a = id.getText().toString().trim(), b = sc.getText().toString().trim();
            if (a.length() == 0 || b.length() == 0) { status.setText(t("sp_fill")); status.setTextColor(0xFFE5484D); return; }
            saveKey(a, b);
            Toast.makeText(c, t("sp_key_set"), Toast.LENGTH_SHORT).show();
            d.dismiss();
        }});
        clear.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            clearKey(); id.setText(""); sc.setText(""); status.setText(t("sp_key_none")); status.setTextColor(fg2);
        }});
        close.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface di) {
            try { if (after != null) after.run(); } catch (Throwable ignored) {}
            try { View root = KEYROOT.get(); if (root != null) refreshKeyCard(root); } catch (Throwable ignored) {}
        }});
        sv.addView(p);
        FrameLayout outer = new FrameLayout(c);
        outer.setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16));
        outer.addView(sv, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        d.setContentView(outer);
        try {
            d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            d.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        } catch (Throwable ignored) {}
        d.show();
    }
    static volatile WeakReference<View> KEYROOT = new WeakReference<View>(null);

    /** Test = get a token with the typed key and run one tiny search (does not touch the saved key). */
    static void probe(String id, String secret) throws SpErr {
        String saveTok = token; long saveExp = tokenExp;
        String tk = fetchToken(id, secret);
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL("https://api.spotify.com/v1/search?q=a&type=track&limit=1").openConnection();
            h.setConnectTimeout(12000); h.setReadTimeout(15000);
            h.setRequestProperty("Authorization", "Bearer " + tk);
            int code = h.getResponseCode();
            if (code == 429) throw rate(h);
            if (code == 403) { String raw = ""; try { raw = readAll(h.getErrorStream()); } catch (Throwable ignored) {} if (premiumErr(raw)) throw new SpErr(8, 0, "probe 403 premium"); }
            if (code == 401 || code == 403) throw new SpErr(1, 0, "probe " + code);
            if (code != 200) throw new SpErr(5, 0, "probe " + code);
        } catch (SpErr e) { throw e; }
        catch (java.io.IOException e) { throw new SpErr(2, 0, "network"); }
        finally {
            if (h != null) try { h.disconnect(); } catch (Throwable ignored) {}
            synchronized (Nv106Sp.class) { if (!id.trim().equals(cid())) { token = saveTok; tokenExp = saveExp; } }
        }
    }

    static String errText(SpErr e) {
        switch (e.kind) {
            case 1: return t("sp_bad_key");
            case 2: return t("sp_net");
            case 3: return f("sp_rate", e.wait);
            case 6: return t("sp_nokey_title");
            case 8: return t("sp_premium");
            default: return t("sp_fail");
        }
    }

    static EditText field(Context c, String hint, int fg, int fg2, boolean dk) {
        EditText e = new EditText(c);
        e.setHint(hint); e.setSingleLine(true);
        e.setTextColor(fg); e.setHintTextColor(fg2); e.setTextSize(15);
        e.setTypeface(Typeface.MONOSPACE);
        GradientDrawable g = new Nv225Gd();
        g.setCornerRadius(dp(c, 12)); g.setColor(dk ? 0x1FFFFFFF : 0x0F000000); g.setStroke(dp(c, 1), dk ? 0x33FFFFFF : 0x22000000);
        e.setBackground(g);
        e.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        return e;
    }

    // =================================================================== Spotify tab view
    static final class SpView extends FrameLayout {
        final ScrollView sv;
        final LinearLayout list;
        String shown = null;     // query whose results are on screen
        String want = "";
        final AtomicInteger gen = new AtomicInteger();
        boolean pending;
        final Runnable deb = new Runnable() { public void run() { pending = false; go(want); } };

        SpView(Context c) {
            super(c);
            try { NvCtx.init(c); } catch (Throwable ignored) {}
            sv = new ScrollView(c);
            sv.setClipToPadding(false);
            sv.setFillViewport(true);
            list = new LinearLayout(c);
            list.setOrientation(LinearLayout.VERTICAL);
            list.setPadding(0, dp(c, 4), 0, dp(c, 160));
            sv.addView(list, new FrameLayout.LayoutParams(-1, -2));
            addView(sv, new FrameLayout.LayoutParams(-1, -1));
        }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); CUR = new WeakReference<SpView>(this); if (shown == null) bind(want, false); }
        @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); MAIN.removeCallbacks(deb); pending = false; }

        void hideKb() {
            try { ((InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(getWindowToken(), 0); } catch (Throwable ignored) {}
        }

        void bind(String q, boolean now) {
            CUR = new WeakReference<SpView>(this);
            String n = q == null ? "" : q.trim();
            if (!usable()) { if (!"#nokey".equals(shown)) showNoKey(); return; }
            if (n.length() < 2) { if (!"#hint".equals(shown)) showHint(); want = n; MAIN.removeCallbacks(deb); pending = false; gen.incrementAndGet(); return; }
            if (!now && n.equals(want) && shown != null && !"#hint".equals(shown) && !"#nokey".equals(shown)) return;
            if (!now && n.equals(want) && pending) return;
            want = n;
            MAIN.removeCallbacks(deb); pending = false;
            if (now) go(n); else { pending = true; MAIN.postDelayed(deb, 750); }
        }

        void go(final String q) {
            final int g = gen.incrementAndGet();
            final Context c = getContext();
            synchronized (RES) { Res r = RES.get(q.toLowerCase()); if (r != null) { showRes(q, r); return; } }
            showLoading();
            API.execute(new Runnable() { public void run() {
                if (g != gen.get()) return;
                Res r = null; SpErr err = null;
                try { r = search(q); } catch (SpErr e) { err = e; }
                final Res rr = r; final SpErr ee = err;
                MAIN.post(new Runnable() { public void run() {
                    if (g != gen.get()) return;
                    if (rr != null) showRes(q, rr); else showErr(ee);
                }});
            }});
        }

        void clear(String tag) { list.removeAllViews(); shown = tag; }

        TextView text(String s, float sz, int col, boolean bold) {
            TextView v = new TextView(getContext());
            v.setText(s); v.setTextSize(sz); v.setTextColor(col);
            if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
            return v;
        }

        LinearLayout center() {
            Context c = getContext();
            LinearLayout b = new LinearLayout(c);
            b.setOrientation(LinearLayout.VERTICAL);
            b.setGravity(Gravity.CENTER_HORIZONTAL);
            b.setPadding(dp(c, 28), dp(c, 48), dp(c, 28), dp(c, 24));
            list.addView(b, new LinearLayout.LayoutParams(-1, -2));
            return b;
        }

        void showHint() {
            try { Nv108Browse.show(this); return; } catch (Throwable e) { Log.w(TAG, "browse108", e); } // 1.08: global browse page
            clear("#hint");
            Context c = getContext();
            LinearLayout b = center();
            TextView logo = text(brand(c), 22, GREEN, true);
            b.addView(logo);
            TextView h = text(t("sp_tab_hint"), 14, fg2(c), false);
            h.setGravity(Gravity.CENTER); h.setPadding(0, dp(c, 8), 0, 0);
            b.addView(h);
        }

        void showNoKey() {
            clear("#nokey");
            Context c = getContext();
            LinearLayout b = center();
            b.addView(text("Spotify", 22, GREEN, true));
            TextView ti = text(t("sp_nokey_title"), 17, fg(c), true);
            ti.setGravity(Gravity.CENTER); ti.setPadding(0, dp(c, 10), 0, 0);
            b.addView(ti);
            TextView bd = text(t("sp_nokey_body"), 14, fg2(c), false);
            bd.setGravity(Gravity.CENTER); bd.setPadding(0, dp(c, 6), 0, dp(c, 16));
            b.addView(bd);
            TextView btn = pill(c, t("sp_set_key"), true);
            btn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                keyDialog(v.getContext(), new Runnable() { public void run() { shown = null; bind(want, true); } });
            }});
            b.addView(btn);
        }

        void showLoading() {
            clear("#loading");
            LinearLayout b = center();
            b.addView(new ProgressBar(getContext()));
        }

        void showErr(SpErr e) {
            clear("#err");
            Context c = getContext();
            LinearLayout b = center();
            TextView m = text(e == null ? t("sp_fail") : errText(e), 15, fg(c), false);
            m.setGravity(Gravity.CENTER);
            b.addView(m);
            TextView r = pill(c, t("sp_retry"), true);
            final boolean keyIssue = false;
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (keyIssue) keyDialog(v.getContext(), new Runnable() { public void run() { shown = null; bind(want, true); } });
                else go(want);
            }});
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.topMargin = dp(c, 16);
            b.addView(r, lp);
        }

        void showRes(String q, Res r) {
            clear(q);
            Context c = getContext();
            if (r.empty()) { LinearLayout b = center(); b.addView(text(t("sp_none"), 15, fg2(c), false)); return; }
            section(t("sp_songs"), r.tracks);
            section(t("sp_artists"), r.artists);
            section(t("sp_albums"), r.albums);
            section(t("sp_playlists"), r.playlists);
            list.addView(attr(c));
            sv.scrollTo(0, 0);
        }

        void section(String title, final List<It> items) {
            if (items.isEmpty()) return;
            Context c = getContext();
            TextView h = text(title, 18, fg(c), true);
            h.setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 6));
            list.addView(h);
            for (int i = 0; i < items.size(); i++) list.addView(row(c, items, i, null));
        }
    }

    /** One result row (Spotify's own name + artwork). Tracks play via their matched YouTube Music song. */
    static View row(final Context c, final List<It> items, final int i, final ListCtl ctl) {
        final It it = items.get(i);
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(c, 16), dp(c, 7), dp(c, 16), dp(c, 7));
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable bg = new Nv225Gd();
        boolean round = "artist".equals(it.kind);
        if (round) bg.setShape(GradientDrawable.OVAL); else bg.setCornerRadius(dp(c, 6));
        bg.setColor(0x22888888);
        iv.setBackground(bg);
        iv.setClipToOutline(true);
        int sz = dp(c, 52);
        r.addView(iv, new LinearLayout.LayoutParams(sz, sz));
        try { NvUtil.image(iv, it.img, sz); } catch (Throwable ignored) {}
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView tt = new TextView(c);
        tt.setText(it.name); tt.setTextColor(fg(c)); tt.setTextSize(15.5f); tt.setSingleLine(true); tt.setEllipsize(TextUtils.TruncateAt.END);
        TextView st = new TextView(c);
        String kindLabel = "track".equals(it.kind) ? t("sp_k_song") : "album".equals(it.kind) ? t("sp_k_album") : "artist".equals(it.kind) ? t("sp_k_artist") : t("sp_k_playlist");
        String sub = kindLabel + (it.sub != null && it.sub.length() > 0 ? " • " + it.sub : "");
        if (("album".equals(it.kind) || "playlist".equals(it.kind)) && it.total > 0) sub += " • " + f("sp_tracks_n", it.total);
        st.setText(sub); st.setTextColor(fg2(c)); st.setTextSize(13); st.setSingleLine(true); st.setEllipsize(TextUtils.TruncateAt.END);
        final TextView flag = new TextView(c);
        flag.setText(t("sp_nomatch")); flag.setTextColor(0xFFE5484D); flag.setTextSize(12);
        boolean un; synchronized (MATCHED) { un = UNMATCHED.contains(it.id); }
        flag.setVisibility("track".equals(it.kind) && un ? View.VISIBLE : View.GONE);
        col.addView(tt); col.addView(st); col.addView(flag);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.leftMargin = dp(c, 14);
        r.addView(col, lp);
        if ("track".equals(it.kind) && it.durMs > 0) {
            TextView du = new TextView(c);
            int s = it.durMs / 1000;
            du.setText(s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60);
            du.setTextColor(fg2(c)); du.setTextSize(12.5f);
            du.setPadding(dp(c, 8), 0, 0, 0);
            r.addView(du);
        }
        r.setTag(it.id);
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if ("track".equals(it.kind)) {
                if (ctl != null) ctl.play(i);
                else playOne(c, it, flag);
            } else {
                openList(c, it);
            }
        }});
        android.util.TypedValue tv = new android.util.TypedValue();
        try { if (c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true)) r.setForeground(c.getDrawable(tv.resourceId)); } catch (Throwable ignored) {}
        return r;
    }

    static void playOne(final Context c, final It it, final TextView flag) {
        Toast.makeText(c, t("sp_matching"), Toast.LENGTH_SHORT).show();
        MATCH.execute(new Runnable() { public void run() {
            final NvYtm.Item y = match(it);
            MAIN.post(new Runnable() { public void run() {
                if (y == null) {
                    if (flag != null) flag.setVisibility(View.VISIBLE);
                    Toast.makeText(c, t("sp_nomatch"), Toast.LENGTH_SHORT).show();
                    return;
                }
                List<NvYtm.Item> l = new ArrayList<NvYtm.Item>();
                l.add(y);
                NvUtil.play(l, 0, brand(c) + " • " + it.name);
            }});
        }});
    }

    // =================================================================== album / artist / playlist screen
    static final class ListCtl {
        final Context c; final It src; final List<It> tracks; final LinearLayout box; final TextView status;
        boolean busy;
        ListCtl(Context c, It src, List<It> tracks, LinearLayout box, TextView status) { this.c = c; this.src = src; this.tracks = tracks; this.box = box; this.status = status; }

        /** Match the whole list (max 50, 3 at a time), then play from the tapped song; unmatched songs are marked and skipped. */
        void play(final int from) {
            if (busy) return;
            busy = true;
            final int n0 = tracks.size();
            final int base = from >= 0 ? from : 0;
            final int n = Math.min(n0, base + 50);
            final NvYtm.Item[] out = new NvYtm.Item[n];
            final AtomicInteger done = new AtomicInteger();
            status.setVisibility(View.VISIBLE);
            final int total = n - base;
            status.setText(f("sp_matching_n", 0, total));
            // the tapped song first, so a single miss is reported quickly
            final List<Integer> order = new ArrayList<Integer>();
            if (from >= 0) order.add(from);
            for (int k = base; k < n; k++) if (k != from) order.add(k);
            for (final Integer k : order) {
                MATCH.execute(new Runnable() { public void run() {
                    out[k] = match(tracks.get(k));
                    final int d = done.incrementAndGet();
                    MAIN.post(new Runnable() { public void run() {
                        status.setText(f("sp_matching_n", d, total));
                        if (out[k] == null) { View row = box.findViewWithTag(tracks.get(k).id); if (row != null) markRow(row); }
                        if (d == total) finish(out, from);
                    }});
                }});
            }
        }

        void finish(NvYtm.Item[] out, int from) {
            busy = false;
            status.setVisibility(View.GONE);
            if (from >= 0 && out[from] == null) { Toast.makeText(c, t("sp_nomatch"), Toast.LENGTH_SHORT).show(); return; }
            List<NvYtm.Item> l = new ArrayList<NvYtm.Item>();
            int idx = 0;
            for (int k = 0; k < out.length; k++) {
                if (out[k] == null) continue;
                if (k == from) idx = l.size();
                l.add(out[k]);
            }
            if (l.isEmpty()) { Toast.makeText(c, t("sp_nomatch"), Toast.LENGTH_SHORT).show(); return; }
            NvUtil.play(l, idx, brand(c) + " • " + src.name);
        }
    }

    static void markRow(View row) {
        if (!(row instanceof LinearLayout)) return;
        LinearLayout r = (LinearLayout) row;
        for (int i = 0; i < r.getChildCount(); i++) {
            View ch = r.getChildAt(i);
            if (ch instanceof LinearLayout && ((LinearLayout) ch).getChildCount() == 3) { ((LinearLayout) ch).getChildAt(2).setVisibility(View.VISIBLE); return; }
        }
    }

    static void openList(final Context c0, final It it) {
        final Context c = NvCtx.activity() != null ? NvCtx.activity() : c0;
        final Dialog d = new Dialog(c, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        final boolean dk = dark(c);
        FrameLayout root = new FrameLayout(c);
        root.setBackgroundColor(dk ? 0xFF0F1115 : 0xFFF7F7F9);
        ScrollView sv = new ScrollView(c);
        final LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(c, 8), 0, dp(c, 120));
        sv.addView(box);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout bar = new LinearLayout(c);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(c, 8), dp(c, 8), dp(c, 16), dp(c, 8));
        TextView back = new TextView(c);
        back.setText("\u2190"); back.setTextSize(24); back.setTextColor(fg(c)); back.setGravity(Gravity.CENTER);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        bar.addView(back, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));
        TextView brand = new TextView(c);
        brand.setText(brand(c)); brand.setTextColor(GREEN); brand.setTextSize(15); brand.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(brand);
        box.addView(bar);

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        head.setPadding(dp(c, 24), dp(c, 4), dp(c, 24), dp(c, 12));
        ImageView art = new ImageView(c);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable ab = new Nv225Gd();
        if ("artist".equals(it.kind)) ab.setShape(GradientDrawable.OVAL); else ab.setCornerRadius(dp(c, 10));
        ab.setColor(0x22888888);
        art.setBackground(ab); art.setClipToOutline(true);
        int asz = dp(c, 190);
        head.addView(art, new LinearLayout.LayoutParams(asz, asz));
        try { NvUtil.image(art, it.imgL != null && it.imgL.length() > 0 ? it.imgL : it.img, asz); } catch (Throwable ignored) {}
        TextView ti = new TextView(c);
        ti.setText(it.name); ti.setTextColor(fg(c)); ti.setTextSize(22); ti.setTypeface(Typeface.DEFAULT_BOLD); ti.setGravity(Gravity.CENTER);
        ti.setPadding(0, dp(c, 14), 0, 0);
        head.addView(ti);
        if (it.sub != null && it.sub.length() > 0) {
            TextView su = new TextView(c);
            su.setText(it.sub); su.setTextColor(fg2(c)); su.setTextSize(14); su.setGravity(Gravity.CENTER);
            head.addView(su);
        }
        final TextView playAll = pill(c, t("sp_play_all"), true);
        playAll.setVisibility(View.GONE);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2); plp.topMargin = dp(c, 14);
        head.addView(playAll, plp);
        final TextView status = new TextView(c);
        status.setTextColor(fg2(c)); status.setTextSize(13); status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(c, 8), 0, 0);
        status.setVisibility(View.GONE);
        head.addView(status);
        box.addView(head);
        final LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        box.addView(body);
        final ProgressBar pb = new ProgressBar(c);
        LinearLayout.LayoutParams pblp = new LinearLayout.LayoutParams(-2, -2); pblp.gravity = Gravity.CENTER_HORIZONTAL; pblp.topMargin = dp(c, 24);
        body.addView(pb, pblp);

        d.setContentView(root);
        d.show();

        API.execute(new Runnable() { public void run() {
            ListData ld = null; SpErr err = null;
            try { ld = load(it); } catch (SpErr e) { err = e; }
            final ListData L = ld; final SpErr E = err;
            MAIN.post(new Runnable() { public void run() {
                body.removeAllViews();
                if (L == null) { body.addView(msg(c, E == null ? t("sp_fail") : errText(E))); return; }
                if (L.msg == 1) body.addView(msg(c, t("sp_pl_forbidden")));
                if (!L.tracks.isEmpty()) {
                    if ("artist".equals(it.kind)) body.addView(hdr(c, t("sp_popular")));
                    final ListCtl ctl = new ListCtl(c, it, L.tracks, body, status);
                    for (int i = 0; i < L.tracks.size(); i++) body.addView(row(c, L.tracks, i, ctl));
                    playAll.setVisibility(View.VISIBLE);
                    playAll.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { ctl.play(-1); } });
                } else if (L.msg == 0 && L.albums.isEmpty()) {
                    body.addView(msg(c, t("sp_empty_list")));
                }
                if (!L.albums.isEmpty()) {
                    body.addView(hdr(c, t("sp_albums")));
                    for (int i = 0; i < L.albums.size(); i++) body.addView(row(c, L.albums, i, null));
                }
                body.addView(attr(c));
            }});
        }});
    }

    static TextView hdr(Context c, String s) {
        TextView h = new TextView(c);
        h.setText(s); h.setTextColor(fg(c)); h.setTextSize(18); h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 6));
        return h;
    }

    static TextView msg(Context c, String s) {
        TextView m = new TextView(c);
        m.setText(s); m.setTextColor(fg2(c)); m.setTextSize(14); m.setGravity(Gravity.CENTER);
        m.setPadding(dp(c, 28), dp(c, 20), dp(c, 28), dp(c, 12));
        return m;
    }
}
