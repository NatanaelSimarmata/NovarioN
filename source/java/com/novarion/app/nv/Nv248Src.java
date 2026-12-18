package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.compose.ui.graphics.painter.Painter;

import com.metrolist.music.ui.component.Material3SettingsItem;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

import kotlin.Unit;
import kotlin.jvm.functions.Function0;

/**
 * 1.31 (248, Nova 11:55): "Sumber" in Pengaturan > Perangkat, modelled on the reference photo.
 * Order tried: 1 JioSaavn (toggle, wrong-version risk) 2 YouTube Music (always on) + own addon server.
 * WebDAV/SMB rows open the real Musik lokal server manager (same stored servers, used by playback).
 * Track-length tolerance is read by Nv152Aq matching; addon is consulted in the source chain.
 */
public final class Nv248Src {
    private Nv248Src() {}
    static final String TAG = "nv248src";
    static boolean reg;
    static Object row;

    static synchronized void texts() {
        if (reg) return; reg = true;
        Nv105T.p("src248_t", "Sources", "Sumber", "Sources", "Források", "ソース", "來源");
        Nv105T.p("src248_d", "Lossless first: your addon, GD Studio, Internet Archive; then JioSaavn, YouTube Music last. WebDAV/SMB for your own files",
                "Lossless dulu: addon pilihanmu, GD Studio, Internet Archive; lalu JioSaavn, terakhir YouTube Music. WebDAV/SMB untuk file sendiri", // 323
                "Essayées dans cet ordre", "Ebben a sorrendben próbálva", "この順で試行", "依此順序嘗試");
        Nv105T.p("src248_order", "SOURCES", "SUMBER", "SOURCES", // 323
                "FORRÁSOK, EBBEN A SORRENDBEN", "ソース（この順で試行）", "來源（依此順序嘗試）");
        Nv105T.p("src248_js_d", "May match the wrong version of a song. Enable at your own risk.",
                "Bisa cocok dengan versi lagu yang salah. Aktifkan dengan risiko sendiri.",
                "Peut correspondre à une mauvaise version. À vos risques.", "Rossz verziót találhat. Saját felelősségre.",
                "違うバージョンに一致する場合があります。自己責任で有効化してください。", "可能配對到錯誤版本，啟用風險自負。");
        Nv105T.p("src248_yt_d", "Lossy · Full catalogue · Radio", "Lossy · Katalog penuh · Radio",
                "Avec perte · Catalogue complet · Radio", "Veszteséges · Teljes katalógus · Rádió",
                "非可逆 · フルカタログ · ラジオ", "有損 · 完整目錄 · 電台");
        Nv105T.p("src248_always", "Always on", "Selalu aktif", "Toujours actif", "Mindig be", "常時オン", "一律開啟");
        Nv105T.p("src248_addon", "Add an addon", "Tambah addon", "Ajouter un addon", "Addon hozzáadása", "アドオンを追加", "新增外掛");
        Nv105T.p("src248_addon_d", "Paste an addon root or manifest.json URL you host or were given (several: comma separated, tried in order)",
                "Tempel root addon atau URL manifest.json milikmu / yang diberikan (beberapa: pisah koma, dicoba urut)",
                "Collez la racine ou le manifest.json d'un addon", "Addon gyökér vagy manifest.json URL",
                "アドオンのルートか manifest.json URL を貼る", "貼上 外掛根目錄或 manifest.json URL");
        Nv105T.p("src248_bc_auth", "This addon only accepts its official app (auth) — NovarioN cannot use it",
                "Addon ini hanya menerima aplikasi resmi pembuatnya (auth) — NovarioN tidak bisa memakainya",
                "Cet addon n'accepte que son application officielle", "Ez az addon csak a hivatalos alkalmazását fogadja",
                "このアドオンは公式アプリのみ受け付けます", "此外掛只接受其官方應用程式");
        Nv105T.p("src248_bc_q", "Addon quality", "Kualitas addon", "Qualité de l'addon",
                "Addon minőség", "アドオン品質", "外掛品質");
        Nv105T.p("src248_fb", "If a source does not have a track or cannot be reached, NovarioN tries the next one. Sources above YouTube can replace its recording when they return a better version.",
                "Bila sumber tidak punya lagu atau tidak terjangkau, NovarioN mencoba sumber berikutnya. Sumber di atas YouTube bisa mengganti rekamannya bila memberi versi lebih baik.",
                "Si une source n'a pas le titre, la suivante est essayée.", "Ha egy forrásnak nincs meg a dal, a következő jön.",
                "ソースに曲がなければ次を試します。", "來源沒有該曲時會嘗試下一個。");
        Nv105T.p("src248_ll", "Built-in lossless is tried from GD Studio and Internet Archive when a match exists. Add an addon, WebDAV or SMB for your own lossless files.",
                "Lossless bawaan dicoba dari GD Studio dan Internet Archive bila ada yang cocok. Tambah addon, WebDAV, atau SMB untuk file lossless sendiri.", // 323
                "Aucune source lossless active.", "Nincs aktív lossless forrás.", "有効なロスレスソースがありません。", "尚無可提供無損的來源。");
        Nv105T.p("src248_ll_on", "Your lossless source is connected (addon/WebDAV/SMB), plus built-in GD Studio and Internet Archive. Lossless plays without transcoding when it matches.",
                "Sumber lossless sendiri tersambung (addon/WebDAV/SMB), plus bawaan GD Studio dan Internet Archive. Lossless diputar tanpa transcode bila cocok.", // 323
                "Source lossless connectée.", "Lossless forrás csatlakoztatva.", "ロスレスソース接続済み。", "已連接無損來源。");
        Nv105T.p("src248_dav_d", "Connect a server under Sources", "Sambungkan server di Sumber",
                "Connecter un serveur", "Szerver csatlakoztatása", "サーバーを接続", "連接伺服器");
        Nv105T.p("src248_dav_x", "Point NovarioN at a WebDAV music folder — your Nextcloud Music directory or any server speaking WebDAV.",
                "Arahkan NovarioN ke folder musik WebDAV — direktori Nextcloud Music atau server WebDAV apa pun.",
                "Dossier musique WebDAV.", "WebDAV zenei mappa.", "WebDAV の音楽フォルダー。", "WebDAV 音樂資料夾。");
        Nv105T.p("src248_smb_d", "Connect a share under Sources", "Sambungkan share di Sumber",
                "Connecter un partage", "Megosztás csatlakoztatása", "共有を接続", "連接共用資料夾");
        Nv105T.p("src248_smb_x", "Point NovarioN at a shared music folder — a NAS or Windows share speaking SMB.",
                "Arahkan NovarioN ke folder musik bersama — NAS atau share Windows yang berbicara SMB.",
                "Dossier partagé SMB.", "SMB megosztott mappa.", "SMB の共有フォルダー。", "SMB 共用音樂資料夾。");
        Nv105T.p("src248_match", "SOURCE MATCHING", "PENCOCOKAN SUMBER", "CORRESPONDANCE", "EGYEZTETÉS", "ソース照合", "來源配對");
        Nv105T.p("src248_tol", "Track length tolerance", "Toleransi panjang trek", "Tolérance de durée",
                "Hossztűrés", "長さの許容差", "長度容差");
        Nv105T.p("src248_tol_d", "Maximum duration difference allowed for a replacement source. Larger accepts more matches; smaller is stricter.",
                "Selisih durasi maksimum untuk sumber pengganti. Lebih besar menerima lebih banyak kecocokan; lebih kecil lebih ketat.",
                "Différence de durée maximale.", "Maximális hosszkülönbség.", "置換ソースの最大長さ差。", "替代來源允許的最大長度差。");
        Nv105T.p("src248_test", "Test connection", "Tes sambungan", "Tester", "Teszt", "接続テスト", "測試連接");
        Nv105T.p("src248_save", "Save", "Simpan", "Enregistrer", "Mentés", "保存", "儲存");
        Nv105T.p("src248_ok", "Connected ✓", "Tersambung ✓", "Connecté ✓", "Csatlakozva ✓", "接続済み ✓", "已連接 ✓");
        Nv105T.p("src248_fail", "Could not connect", "Tidak bisa tersambung", "Connexion impossible", "Nem sikerült", "接続できません", "無法連接");
        Nv105T.p("src248_none", "No server yet", "Belum ada server", "Aucun serveur", "Nincs szerver", "サーバーなし", "尚無伺服器");
        Nv105T.p("src248_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
        // 329 katalog addon NovarioN (tanpa pool akun): bawaan + addon sendiri
        Nv105T.p("src329_cat", "NOVARION ADDON CATALOG", "KATALOG ADDON NOVARION", "CATALOGUE D'ADDONS NOVARION",
                "NOVARION ADDON-KATALÓGUS", "NOVARION アドオンカタログ", "NOVARION 外掛目錄");
        Nv105T.p("src329_gd_d", "Built-in · FLAC from NetEase/JOOX catalogues, header-proven, rate-limited politely",
                "Bawaan · FLAC katalog NetEase/JOOX, terbukti header, dibatasi sopan",
                "Intégré · FLAC des catalogues NetEase/JOOX, en-tête vérifié, limité poliment",
                "Beépített · FLAC NetEase/JOOX katalógusból, fejléc-ellenőrzött, udvariasan korlátozott",
                "内蔵 · NetEase/JOOX カタログの FLAC、ヘッダー検証済み",
                "內建 · NetEase/JOOX 目錄 FLAC，標頭驗證");
        Nv105T.p("src329_ia_d", "Built-in · legal open/live recordings, FLAC/WAV/DSD header-proven",
                "Bawaan · rekaman terbuka/live legal, FLAC/WAV/DSD terbukti header",
                "Intégré · enregistrements libres/live légaux, FLAC/WAV/DSD vérifiés",
                "Beépített · legális nyílt/live felvételek, FLAC/WAV/DSD ellenőrzött",
                "内蔵 · 合法なオープン/ライブ録音、FLAC/WAV/DSD 検証済み",
                "內建 · 合法開放/現場錄音，FLAC/WAV/DSD 驗證");
        Nv105T.p("src329_own", "Your own addon (self-hosted)", "Addon sendiri (hosting sendiri)",
                "Votre propre addon (auto-hébergé)", "Saját addon (saját hosztolás)",
                "自分のアドオン（セルフホスト）", "自己的外掛（自行架設）");
        Nv105T.p("src329_own_d", "Tap: fill a home-network example, then edit the address. Format: manifest.json + /search + /stream, your files, your server",
                "Ketuk: isi contoh jaringan rumah, lalu ubah alamatnya. Format: manifest.json + /search + /stream, file Anda, server Anda",
                "Toucher : exemple réseau domestique, puis modifiez l'adresse. Format : manifest.json + /search + /stream",
                "Koppintás: otthoni példa, majd szerkessze a címet. Formátum: manifest.json + /search + /stream",
                "タップ: ホームネットワーク例を入力してアドレスを編集。形式: manifest.json + /search + /stream",
                "點按：填入家用網路範例，再修改地址。格式：manifest.json + /search + /stream");
    }
    static String t(String k) { texts(); return Nv105T.t(k); }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("nv248src", Context.MODE_PRIVATE); }
    public static boolean jioSaavnOn(Context c) { try { return c == null || prefs(c).getBoolean("js", true); } catch (Throwable e) { return true; } }
    public static int toleranceSec(Context c) {
        try { int v = c == null ? 5 : prefs(c).getInt("tol", 5); return Math.max(1, Math.min(30, v)); }
        catch (Throwable e) { return 5; }
    }
    public static String addonUrl(Context c) { try { return c == null ? "" : prefs(c).getString("addon", ""); } catch (Throwable e) { return ""; } }

    // ------------------------------------------------------------------ 322: addon BitChord (manifest HTTP)
    private static final java.util.concurrent.ConcurrentHashMap<String, Object[]> MF_CACHE =
            new java.util.concurrent.ConcurrentHashMap<String, Object[]>();   // base -> {Manifest, atMs}
    private static final java.util.concurrent.ConcurrentHashMap<String, Long> AUTH_COOLDOWN =
            new java.util.concurrent.ConcurrentHashMap<String, Long>();      // base -> untilMs (401/403)

    /** Manifest addon (cache 10 menit, sama seperti BitChord). Null = bukan addon manifest. */
    public static Nv322BcPure.Manifest manifest(String base) {
        Object[] hit = MF_CACHE.get(base);
        if (hit != null && System.currentTimeMillis() - (Long) hit[1] < 10L * 60 * 1000)
            return (Nv322BcPure.Manifest) hit[0];
        String[] r = getResp(base + "/manifest.json", 5000);
        Nv322BcPure.Manifest mf = r != null && "200".equals(r[0]) ? Nv322BcPure.manifest(r[1]) : null;
        if (mf != null) MF_CACHE.put(base, new Object[]{mf, System.currentTimeMillis()});
        return mf;
    }

    public static String addonQualityPick(Context c) {
        try { return c == null ? "" : prefs(c).getString("addonq", ""); } catch (Throwable e) { return ""; }
    }

    /**
     * Addon lookup used by the playback source chain. 322: BitChord manifest protocol first
     * (manifest.json -> /search?q=&quality= -> strict match -> /stream/{id}?quality=),
     * legacy NovarioN addon format as fallback. Returns {url, format, addonName} or null.
     * Several addons may be pasted comma/newline separated; tried in user order.
     */
    public static String[] addonLookup(Context c, String title, String artist, int durSec) {
        return addonLookup(c, title, artist, durSec, Nv146AqPure.ULTRA);
    }

    public static String[] addonLookup(Context c, String title, String artist, int durSec, int tier) {
        if (title == null) return null;
        for (String base : Nv322BcPure.bases(addonUrl(c))) {
            String[] hit = addonOne(c, base, title, artist, durSec, tier);
            if (hit != null) return hit;
        }
        return null;
    }

    static String[] addonOne(Context c, String base, String title, String artist, int durSec, int tier) {
        try {
            Long cool = AUTH_COOLDOWN.get(base);
            if (cool != null && System.currentTimeMillis() < cool) return null;
            Nv322BcPure.Manifest mf = manifest(base);
            if (mf != null && mf.hasSearch) {
                String q = Nv322BcPure.qualityFor(mf, tier, addonQualityPick(c));
                StringBuilder extra = new StringBuilder();
                for (java.util.Map.Entry<String, String> e : mf.defaults.entrySet())
                    extra.append('&').append(URLEncoder.encode(e.getKey(), "UTF-8"))
                            .append('=').append(URLEncoder.encode(e.getValue(), "UTF-8"));
                String query = title + (artist == null || artist.length() == 0 ? "" : " " + artist);
                String[] sr = getResp(base + "/search?q=" + URLEncoder.encode(query, "UTF-8")
                        + "&quality=" + URLEncoder.encode(q, "UTF-8") + "&atmos=auto" + extra, 6000);
                if (sr != null && ("401".equals(sr[0]) || "403".equals(sr[0]))) {
                    // bitchordAuth: addon hanya menerima BitChord resmi. Hormati, jangan palsukan.
                    AUTH_COOLDOWN.put(base, System.currentTimeMillis() + 10L * 60 * 1000);
                    Log.i(TAG, "addon " + mf.name + " menolak klien non-BitChord (" + sr[0] + ")");
                    return null;
                }
                if (sr != null && "200".equals(sr[0])) {
                    java.util.List<Nv322BcPure.Track> tracks = Nv322BcPure.tracks(sr[1]);
                    int i = Nv322BcPure.pick(tracks, title, artist, durSec, toleranceSec(c));
                    if (i >= 0) {
                        Nv322BcPure.Track t = tracks.get(i);
                        if (mf.hasStream) {
                            String[] st = getResp(base + "/stream/"
                                    + URLEncoder.encode(t.id, "UTF-8").replace("+", "%20")
                                    + "?quality=" + URLEncoder.encode(q, "UTF-8") + "&atmos=auto" + extra, 6000);
                            if (st != null && ("401".equals(st[0]) || "403".equals(st[0]))) {
                                AUTH_COOLDOWN.put(base, System.currentTimeMillis() + 10L * 60 * 1000);
                                return null;
                            }
                            String[] stream = st != null && "200".equals(st[0]) ? Nv322BcPure.stream(st[1]) : null;
                            if (stream != null)
                                return new String[]{stream[0], stream[1].length() > 0 ? stream[1] : t.format, mf.name};
                        }
                        if (t.streamUrl.startsWith("https://") || t.streamUrl.startsWith("http://"))
                            return new String[]{t.streamUrl, t.format, mf.name};
                    }
                    return null;   // addon manifest menjawab tapi lagu tidak cocok: jangan jatuh ke format lama
                }
                return null;
            }
            // Format addon lama NovarioN: GET {addon}/search?title=&artist=&dur=
            // expects JSON {"url":"https://...","format":"flac","duration":213}.
            String u = base + "/search?title=" + URLEncoder.encode(title, "UTF-8")
                    + "&artist=" + URLEncoder.encode(artist == null ? "" : artist, "UTF-8") + "&dur=" + durSec;
            String body = get(u, 4000);
            if (body == null) return null;
            String url = jsonStr(body, "url");
            if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) return null;
            String fmt = jsonStr(body, "format");
            double d = jsonNum(body, "duration");
            if (d > 0 && durSec > 0 && Math.abs(d - durSec) > toleranceSec(c)) return null;
            return new String[]{url, fmt == null ? "" : fmt, ""};
        } catch (Throwable e) { Log.w(TAG, "addon", e); return null; }
    }

    static String jsonStr(String b, String k) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"" + k + "\"\\s*:\\s*\"([^\"]+)\"").matcher(b);
        return m.find() ? m.group(1).replace("\\/", "/") : null;
    }
    static double jsonNum(String b, String k) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"" + k + "\"\\s*:\\s*([0-9.]+)").matcher(b);
        try { return m.find() ? Double.parseDouble(m.group(1)) : -1; } catch (Throwable e) { return -1; }
    }
    /** {statusCode, body} or null on transport error. Body capped 512 KB. */
    static String[] getResp(String u, int timeoutMs) {
        HttpURLConnection cn = null;
        try {
            cn = (HttpURLConnection) new URL(u).openConnection();
            cn.setConnectTimeout(timeoutMs); cn.setReadTimeout(timeoutMs);
            cn.setRequestProperty("User-Agent", "NovarioN");
            cn.setRequestProperty("Accept", "application/json");
            int code = cn.getResponseCode();
            java.io.InputStream in = code / 100 == 2 ? cn.getInputStream() : cn.getErrorStream();
            StringBuilder sb = new StringBuilder();
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                String line;
                while ((line = r.readLine()) != null && sb.length() < 524288) sb.append(line);
                r.close();
            }
            return new String[]{String.valueOf(code), sb.toString()};
        } catch (Throwable e) { return null; }
        finally { if (cn != null) cn.disconnect(); }
    }
    static String get(String u, int timeoutMs) {
        String[] r = getResp(u, timeoutMs);
        return r != null && r[0].startsWith("2") ? r[1] : null;
    }

    /** Perangkat row (same pattern as the QS tile row). */
    public static List addRow(List out) {
        if (out == null || out.isEmpty()) return out;
        try {
            texts();
            Painter icon = null;
            for (Object o : out) {
                if (o == row && row != null) return out;
                if (icon == null && o instanceof Material3SettingsItem) icon = ((Material3SettingsItem) o).icon;
            }
            if (row == null) {
                row = new Material3SettingsItem(icon, Nv109.label("src248_t"), Nv109.label("src248_d"),
                        (androidx.compose.runtime.internal.ComposableLambdaImpl) null, false, false, true,
                        new Function0() { public Object invoke() {
                            try { open(NvCtx.activity()); } catch (Throwable e) { Log.w(TAG, "row", e); }
                            return Unit.INSTANCE;
                        } }, 0);
            }
            ArrayList<Object> r = new ArrayList<Object>(out.size() + 1);
            r.addAll(out); r.add(row);
            return r;
        } catch (Throwable e) { Log.w(TAG, "addRow", e); return out; }
    }

    static int dp(Activity a, float v) { return Nv120.dp(a, v); }

    static TextView addonQRow;
    /** 322: tampilkan opsi kualitas manifest; ketuk = opsi berikutnya (tersimpan per perangkat). */
    static void refreshAddonQuality(final Activity a, final Nv322BcPure.Manifest mf) {
        if (a == null || mf == null || mf.qualityValues.size() < 2) return;
        a.runOnUiThread(new Runnable() { public void run() {
            try {
                if (addonQRow == null) return;
                final Nv120.Th th = Nv120.th(a);
                String pick = addonQualityPick(a);
                int i = mf.qualityValues.indexOf(pick);
                if (i < 0) i = 0;
                addonQRow.setText(t("src248_bc_q") + ": " + mf.qualityLabels.get(i) + "  ›");
                addonQRow.setTextColor(th.acc);
                addonQRow.setVisibility(View.VISIBLE);
                final int cur = i;
                addonQRow.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        int next = (cur + 1) % mf.qualityValues.size();
                        prefs(a).edit().putString("addonq", mf.qualityValues.get(next)).apply();
                        refreshAddonQuality(a, mf);
                    }
                });
            } catch (Throwable e) { Log.w(TAG, "addonq", e); }
        } });
    }

    public static void open(final Activity a) {
        if (a == null) return;
        texts();
        final Nv120.Th th = Nv120.th(a);
        final Dialog d = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ScrollView sv = new ScrollView(a);
        sv.setBackgroundColor(th.bg);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(a, 16), dp(a, 20), dp(a, 16), dp(a, 24));
        sv.addView(root);

        TextView h = Nv120.tv(a, "⇄  " + t("src248_t"), 22, th.fg, true);
        root.addView(h);
        root.addView(label(a, th, t("src248_order")));

        LinearLayout card = card(a, th);
        // 1 JioSaavn toggle
        final boolean[] js = {jioSaavnOn(a)};
        final TextView jsState = state(a, th, js[0]);
        card.addView(row(a, th, "", "≋", "JioSaavn", t("src248_js_d"), jsState, new View.OnClickListener() { // 323: nomor urutan lama menyesatkan
            public void onClick(View v) {
                js[0] = !js[0];
                prefs(a).edit().putBoolean("js", js[0]).apply();
                jsState.setText(js[0] ? "●" : "○");
                jsState.setTextColor(js[0] ? th.acc : th.fg2);
            }
        }));
        card.addView(div(a, th));
        // 2 YouTube Music always on
        TextView always = Nv120.tv(a, t("src248_always"), 13, th.fg2, false);
        card.addView(row(a, th, "", "▶", "YouTube Music", t("src248_yt_d"), always, null)); // 323
        card.addView(div(a, th));
        // + addon
        final EditText addonIn = new EditText(a);
        addonIn.setHint("https://addon.example.com/manifest.json");
        addonIn.setText(addonUrl(a));
        addonIn.setTextColor(th.fg); addonIn.setHintTextColor(th.fg2); addonIn.setTextSize(14);
        addonIn.setSingleLine(true);
        card.addView(row(a, th, "", "＋", t("src248_addon"), t("src248_addon_d"), null, null));
        LinearLayout addonBox = new LinearLayout(a);
        addonBox.setOrientation(LinearLayout.VERTICAL);
        addonBox.setPadding(dp(a, 58), 0, dp(a, 14), dp(a, 12));
        addonBox.addView(addonIn);
        LinearLayout btns = new LinearLayout(a);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        final TextView testRes = Nv120.tv(a, "", 13, th.fg2, false);
        btns.addView(pill(a, th, t("src248_save"), new View.OnClickListener() {
            public void onClick(View v) {
                prefs(a).edit().putString("addon", addonIn.getText().toString().trim()).apply();
                Toast.makeText(a, t("src248_save") + " ✓", Toast.LENGTH_SHORT).show();
            }
        }));
        btns.addView(pill(a, th, t("src248_test"), new View.OnClickListener() {
            public void onClick(View v) {
                final String u = addonIn.getText().toString().trim();
                prefs(a).edit().putString("addon", u).apply();
                testRes.setText("…");
                new Thread(new Runnable() { public void run() {
                    // 322: tes = baca manifest.json addon pertama; tampilkan nama/versi,
                    // dan peringatkan jujur bila addon hanya menerima BitChord resmi.
                    String msg;
                    java.util.List<String> bases = Nv322BcPure.bases(u);
                    if (bases.isEmpty()) msg = t("src248_fail") + " · " + t("src248_none");
                    else {
                        Nv322BcPure.Manifest mf = manifest(bases.get(0));
                        if (mf != null) {
                            msg = t("src248_ok") + " · " + (mf.name.length() > 0 ? mf.name : mf.id)
                                    + (mf.version.length() > 0 ? " " + mf.version : "")
                                    + (mf.auth ? "\n" + t("src248_bc_auth") : "");
                            refreshAddonQuality(a, mf);
                        } else {
                            boolean ok = get(bases.get(0) + "/search?title=test&artist=&dur=0", 5000) != null;
                            msg = ok ? t("src248_ok") : t("src248_fail");
                        }
                    }
                    final String fmsg = msg;
                    a.runOnUiThread(new Runnable() { public void run() { testRes.setText(fmsg); } });
                } }).start();
            }
        }));
        addonBox.addView(btns);
        addonBox.addView(testRes);
        // 322: kualitas addon dari manifest (ketuk untuk ganti, tersimpan; kosong = opsi pertama/terbaik)
        addonQRow = Nv120.tv(a, "", 13.5f, th.fg, true);
        addonQRow.setPadding(0, dp(a, 8), 0, dp(a, 2));
        addonQRow.setVisibility(View.GONE);
        addonBox.addView(addonQRow);
        card.addView(addonBox);
        // muat manifest addon tersimpan di latar supaya baris kualitas tampil tanpa tes dulu
        final java.util.List<String> savedBases = Nv322BcPure.bases(addonUrl(a));
        if (!savedBases.isEmpty()) new Thread(new Runnable() { public void run() {
            final Nv322BcPure.Manifest mf = manifest(savedBases.get(0));
            if (mf != null) refreshAddonQuality(a, mf);
        } }).start();
        root.addView(card);

        // 329 katalog addon NovarioN: sumber bawaan nyata + addon sendiri.
        // Tidak ada pool akun bersama; kualitas selalu dari header file terbukti.
        root.addView(label(a, th, t("src329_cat")));
        LinearLayout cat = card(a, th);
        cat.addView(row(a, th, "", "◆", "GD Studio", t("src329_gd_d"),
                Nv120.tv(a, t("src248_always"), 13, th.fg2, false), null));
        cat.addView(div(a, th));
        cat.addView(row(a, th, "", "❦", "Internet Archive", t("src329_ia_d"),
                Nv120.tv(a, t("src248_always"), 13, th.fg2, false), null));
        cat.addView(div(a, th));
        cat.addView(row(a, th, "", "⌂", t("src329_own"), t("src329_own_d"), chev(a, th),
                new View.OnClickListener() { public void onClick(View v) {
                    addonIn.setText("http://192.168.1.10:8080/manifest.json");
                    addonIn.requestFocus();
                    addonIn.setSelection(addonIn.getText().length());
                    Toast.makeText(a, t("src329_own_d"), Toast.LENGTH_LONG).show();
                } }));
        root.addView(cat);

        root.addView(note(a, th, t("src248_fb")));
        boolean ll = addonUrl(a).length() > 0;
        try { if (!Nv149LmStore.servers(a).isEmpty()) ll = true; } catch (Throwable ignored) {}
        root.addView(note(a, th, t(ll ? "src248_ll_on" : "src248_ll")));

        // WEBDAV
        root.addView(label(a, th, "WEBDAV"));
        LinearLayout davCard = card(a, th);
        davCard.addView(row(a, th, "", "☁", "WebDAV", t("src248_dav_d"), chev(a, th), new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); try { Nv149Lm.servers(a); } catch (Throwable e) { Log.w(TAG, "dav", e); } }
        }));
        root.addView(davCard);
        root.addView(note(a, th, t("src248_dav_x")));

        // SMB
        root.addView(label(a, th, "SMB"));
        LinearLayout smbCard = card(a, th);
        smbCard.addView(row(a, th, "", "▤", "SMB", t("src248_smb_d"), chev(a, th), new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); try { Nv149Lm.servers(a); } catch (Throwable e) { Log.w(TAG, "smb", e); } }
        }));
        root.addView(smbCard);
        root.addView(note(a, th, t("src248_smb_x")));

        // SOURCE MATCHING
        root.addView(label(a, th, t("src248_match")));
        LinearLayout mCard = card(a, th);
        final int[] tol = {toleranceSec(a)};
        final TextView tolVal = Nv120.tv(a, tol[0] + " s", 15, th.fg, true);
        mCard.addView(row(a, th, "", "☰", t("src248_tol"), t("src248_tol_d"), tolVal, new View.OnClickListener() {
            public void onClick(View v) {
                int[] opts = {1, 2, 3, 5, 8, 10, 15, 30};
                int i = 0; while (i < opts.length && opts[i] != tol[0]) i++;
                tol[0] = opts[(i + 1) % opts.length];
                prefs(a).edit().putInt("tol", tol[0]).apply();
                tolVal.setText(tol[0] + " s");
            }
        }));
        root.addView(mCard);

        TextView close = Nv120.tv(a, t("src248_close"), 15, th.onAcc, true);
        close.setGravity(Gravity.CENTER);
        close.setBackground(Nv120.box(th.acc, dp(a, 22), 0, 0));
        close.setPadding(0, dp(a, 12), 0, dp(a, 12));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.topMargin = dp(a, 20);
        close.setLayoutParams(cl);
        close.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        root.addView(close);

        d.setContentView(sv);
        d.show();
    }

    static LinearLayout card(Activity a, Nv120.Th th) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Nv120.box(th.card, dp(a, 18), th.line, Math.max(1, dp(a, 1))));
        c.setPadding(0, dp(a, 4), 0, dp(a, 4));
        return c;
    }
    static TextView label(Activity a, Nv120.Th th, String s) {
        TextView v = Nv120.tv(a, s, 12, th.fg2, true);
        v.setLetterSpacing(0.08f);
        v.setPadding(dp(a, 4), dp(a, 18), dp(a, 4), dp(a, 8));
        return v;
    }
    static TextView note(Activity a, Nv120.Th th, String s) {
        TextView v = Nv120.tv(a, s, 13.5f, th.fg2, false);
        v.setPadding(dp(a, 4), dp(a, 12), dp(a, 4), 0);
        v.setLineSpacing(0, 1.25f);
        return v;
    }
    static View div(Activity a, Nv120.Th th) {
        View v = new View(a);
        v.setBackgroundColor(th.line);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 0.7f)));
        lp.leftMargin = dp(a, 58);
        v.setLayoutParams(lp);
        return v;
    }
    static TextView state(Activity a, Nv120.Th th, boolean on) {
        TextView v = Nv120.tv(a, on ? "●" : "○", 22, on ? th.acc : th.fg2, false);
        return v;
    }
    static TextView chev(Activity a, Nv120.Th th) { return Nv120.tv(a, "›", 22, th.fg2, false); }
    static TextView pill(Activity a, Nv120.Th th, String s, View.OnClickListener l) {
        TextView v = Nv120.tv(a, s, 13, th.fg, true);
        v.setBackground(Nv120.box(th.card2, dp(a, 18), th.line, Math.max(1, dp(a, 1))));
        v.setPadding(dp(a, 14), dp(a, 8), dp(a, 14), dp(a, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = dp(a, 8); lp.topMargin = dp(a, 8); lp.bottomMargin = dp(a, 6);
        v.setLayoutParams(lp);
        v.setOnClickListener(l);
        return v;
    }
    static View row(Activity a, Nv120.Th th, String num, String icon, String title, String sub,
                    View end, View.OnClickListener click) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
        if (num.length() > 0) {
            TextView n = Nv120.tv(a, num, 15, th.fg2, false);
            n.setGravity(Gravity.CENTER);
            r.addView(n, new LinearLayout.LayoutParams(dp(a, 20), -2));
        }
        TextView ic = Nv120.tv(a, icon, 20, th.fg, false);
        ic.setGravity(Gravity.CENTER);
        r.addView(ic, new LinearLayout.LayoutParams(dp(a, 38), -2));
        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Nv120.tv(a, title, 16, th.fg, true));
        if (sub != null && sub.length() > 0) tx.addView(Nv120.tv(a, sub, 13, th.fg2, false));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.rightMargin = dp(a, 8);
        r.addView(tx, tl);
        if (end != null) r.addView(end);
        if (click != null) r.setOnClickListener(click);
        return r;
    }
}
