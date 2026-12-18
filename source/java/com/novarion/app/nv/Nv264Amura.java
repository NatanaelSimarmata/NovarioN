package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.zip.CRC32;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;

/**
 * NovarioN 264: Amura (Steam Audio by Valve) engine download, per device ABI.
 *
 * libphonon.so no longer ships in the APK (4 ABIs were 28.9 MB; NOTES-263).
 * Only this device's ABI downloads, SHA-256 pinned per ABI in
 * Nv264AmuraPure and verified before the file is ever loaded; the installed
 * copy is read-only (Android 14+ dynamic code rule, same as the AI engine
 * jar). Managed in Penyimpanan > Alat AI (Nv262AiTools) like every other
 * download; nowhere else duplicates it.
 *
 * 270: the "amura-1" release was not published yet, so 1.17's download
 * answered 404 and the old toast wrongly said "check the connection".
 * Source 1 is still amura-1 (stripped, ~7.0-7.4 MB); on 404 (or a hash
 * mismatch) source 2 fetches only this ABI's entry from Valve's official
 * Steam Audio 4.8.1 SDK zip with HTTP Range (~9.0-9.2 MB on the wire, not
 * the whole 181 MB zip), verifies size/CRC/SHA-256, strips the debug
 * sections and verifies the result again before installing. Failures are
 * classified (not published / HTTP / network / verify / storage), shown
 * specifically in the toast and on the Alat AI card, retried automatically
 * when transient, and Resonance keeps rendering meanwhile.
 *
 * Not downloaded yet: Amura is unavailable and Audio 3D honestly falls back
 * to Resonance (Nv152A3d.effectiveEngine) without touching the saved engine
 * choice. The first time Audio 3D is on with Amura chosen and the library
 * missing, a one-time permission dialog offers: download now, only on
 * Wi-Fi/unmetered, or later — never a silent download. After the background
 * download finishes, Amura becomes active by itself.
 */
public final class Nv264Amura {
    private Nv264Amura() {}

    static final String TAG = "Nv264Amura";
    static final String K_ASKED = "amura264_asked", K_WIFI = "amura264_wifi_only";
    static final String K_ERR = "amura270_err", K_ERR_HTTP = "amura270_err_http";

    static {
        Nv105T.p("amu264_name", "Amura engine (Steam Audio)", "Mesin Amura (Steam Audio)",
                "Moteur Amura (Steam Audio)", "Amura motor (Steam Audio)",
                "Amura エンジン（Steam Audio）", "Amura 引擎（Steam Audio）");
        Nv105T.p("amu264_d", "Audio 3D engine Amura for this device (%1$s), downloaded separately so the app stays small. Without it, Audio 3D uses Resonance.",
                "Mesin Audio 3D Amura untuk perangkat ini (%1$s), diunduh terpisah agar aplikasi tetap kecil. Tanpa ini, Audio 3D memakai Resonance.",
                "Moteur Audio 3D Amura pour cet appareil (%1$s), téléchargé séparément. Sans lui, l'Audio 3D utilise Resonance.",
                "Amura 3D hangmotor ehhez az eszközhöz (%1$s), külön letöltve. Nélküle a 3D hang Resonance-t használ.",
                "この端末用（%1$s）の Audio 3D エンジン Amura。別途ダウンロードします。ない場合は Resonance を使います。",
                "此裝置（%1$s）的 Audio 3D 引擎 Amura，另行下載。沒有時 Audio 3D 使用 Resonance。");
        Nv105T.p("amu264_size", "Engine ±%1$s · licence Apache 2.0 (Steam Audio by Valve)",
                "Mesin ±%1$s · lisensi Apache 2.0 (Steam Audio oleh Valve)",
                "Moteur ±%1$s · licence Apache 2.0 (Steam Audio de Valve)",
                "Motor ±%1$s · Apache 2.0 licenc (Steam Audio, Valve)",
                "エンジン ±%1$s・Apache 2.0 ライセンス（Valve の Steam Audio）",
                "引擎 ±%1$s · Apache 2.0 授權（Valve 的 Steam Audio）");
        Nv105T.p("amu264_missing", "Amura not downloaded yet · using Resonance · manage in Settings › Storage › AI tools",
                "Amura belum terunduh · memakai Resonance · kelola di Pengaturan › Penyimpanan › Alat AI",
                "Amura pas encore téléchargé · Resonance utilisé · gérer dans Réglages › Stockage › Outils IA",
                "Az Amura még nincs letöltve · Resonance szól · kezelés: Beállítások › Tárhely › MI-eszközök",
                "Amura 未ダウンロード・Resonance 使用中・設定 › ストレージ › AI ツールで管理",
                "Amura 尚未下載 · 使用 Resonance · 在設定 › 儲存空間 › AI 工具管理");
        Nv105T.p("amu264_dl_status", "Downloading Amura… %1$d%% · using Resonance for now",
                "Mengunduh Amura… %1$d%% · sementara memakai Resonance",
                "Téléchargement d'Amura… %1$d %% · Resonance en attendant",
                "Amura letöltése… %1$d%% · addig Resonance szól",
                "Amura ダウンロード中… %1$d%%・現在は Resonance 使用中",
                "下載 Amura 中… %1$d%% · 暫時使用 Resonance");
        Nv105T.p("amu264_fail_status", "Amura could not load · using Resonance · download it in Settings › Storage › AI tools, then restart the app",
                "Amura gagal dimuat · memakai Resonance · unduh di Pengaturan › Penyimpanan › Alat AI, lalu mulai ulang aplikasi",
                "Amura n'a pas pu se charger · Resonance utilisé · téléchargez-le dans Réglages › Stockage › Outils IA, puis redémarrez l'app",
                "Az Amura nem töltődött be · Resonance szól · töltsd le: Beállítások › Tárhely › MI-eszközök, majd indítsd újra az appot",
                "Amura を読み込めません・Resonance 使用中・設定 › ストレージ › AI ツールでダウンロード後、アプリを再起動してください",
                "Amura 載入失敗 · 使用 Resonance · 請在設定 › 儲存空間 › AI 工具下載後重新啟動應用程式");
        Nv105T.p("amu264_bundled", "Included in this version · no download needed",
                "Sudah termasuk di versi ini · tidak perlu diunduh",
                "Inclus dans cette version · aucun téléchargement nécessaire",
                "Ebben a verzióban benne van · nem kell letölteni",
                "このバージョンに含まれています・ダウンロード不要",
                "此版本已內含 · 無需下載");
        Nv105T.p("amu264_loaded_note", "Amura stays active until the app restarts",
                "Amura tetap aktif sampai aplikasi dimulai ulang",
                "Amura reste actif jusqu'au redémarrage de l'app",
                "Az Amura az app újraindításáig aktív marad",
                "アプリを再起動するまで Amura は有効です",
                "Amura 會保持啟用，直到重新啟動應用程式");
        Nv105T.p("amu264_na", "Amura is not available for this device's processor",
                "Amura tidak tersedia untuk prosesor perangkat ini",
                "Amura indisponible pour le processeur de cet appareil",
                "Az Amura nem érhető el ehhez a processzorhoz",
                "この端末のプロセッサでは Amura を利用できません",
                "此裝置的處理器不支援 Amura");
        Nv105T.p("amu264_ask_title", "Download the Amura engine?", "Unduh mesin Amura?",
                "Télécharger le moteur Amura ?", "Letöltöd az Amura motort?",
                "Amura エンジンをダウンロードしますか？", "要下載 Amura 引擎嗎？");
        Nv105T.p("amu264_ask_body", "Amura (Steam Audio) is now a separate download so the app stays small. Download ±%1$s for this device (%2$s) in the background? Resonance keeps playing until Amura is ready. If the NovarioN release is not available yet, the same engine is fetched from Valve's official Steam Audio SDK instead.",
                "Amura (Steam Audio) sekarang unduhan terpisah agar aplikasi tetap kecil. Unduh ±%1$s untuk perangkat ini (%2$s) di latar belakang? Resonance tetap jalan sampai Amura siap. Bila rilis NovarioN belum tersedia, mesin yang sama diambil dari SDK resmi Steam Audio milik Valve.",
                "Amura (Steam Audio) se télécharge séparément pour garder l'app légère. Télécharger ±%1$s pour cet appareil (%2$s) en arrière-plan ? Resonance continue jusqu'à ce qu'Amura soit prêt. Si la version NovarioN n'est pas encore disponible, le même moteur est récupéré depuis le SDK officiel Steam Audio de Valve.",
                "Az Amura (Steam Audio) most külön letöltés, hogy az app kicsi maradjon. Letöltöd a ±%1$s méretű fájlt ehhez az eszközhöz (%2$s) a háttérben? Addig Resonance szól. Ha a NovarioN-kiadás még nem érhető el, ugyanez a motor a Valve hivatalos Steam Audio SDK-jából érkezik.",
                "Amura（Steam Audio）はアプリを小さく保つため別途ダウンロードになりました。この端末用（%2$s）±%1$s をバックグラウンドでダウンロードしますか？準備できるまで Resonance が再生されます。NovarioN リリースがまだない場合は、同じエンジンを Valve 公式 Steam Audio SDK から取得します。",
                "Amura（Steam Audio）現在另行下載，讓應用程式保持輕巧。要在背景下載此裝置（%2$s）的 ±%1$s 嗎？Amura 就緒前會繼續使用 Resonance。若 NovarioN 發行版尚未提供，會改從 Valve 官方 Steam Audio SDK 取得相同引擎。");
        Nv105T.p("amu264_ask_metered", "This connection is metered (mobile data).",
                "Koneksi ini berkuota (data seluler).",
                "Cette connexion est limitée (données mobiles).",
                "Ez a kapcsolat forgalomkorlátos (mobiladat).",
                "この接続は従量制です（モバイルデータ）。",
                "此連線為計量連線（行動數據）。");
        Nv105T.p("amu264_ask_now", "Download now", "Unduh sekarang", "Télécharger maintenant",
                "Letöltés most", "今すぐダウンロード", "立即下載");
        Nv105T.p("amu264_ask_wifi", "Only on Wi-Fi", "Hanya saat Wi-Fi", "Wi-Fi uniquement",
                "Csak Wi-Fi-n", "Wi-Fi のときだけ", "僅限 Wi-Fi");
        Nv105T.p("amu264_ask_later", "Later", "Nanti", "Plus tard", "Később", "後で", "稍後");
        Nv105T.p("amu264_wifi_wait", "Amura will download when Wi-Fi is available · Resonance for now",
                "Amura akan diunduh saat Wi-Fi tersedia · sementara Resonance",
                "Amura se téléchargera quand le Wi-Fi sera disponible · Resonance en attendant",
                "Az Amura Wi-Fi esetén töltődik le · addig Resonance szól",
                "Wi-Fi が使えるときに Amura をダウンロードします・現在は Resonance",
                "Wi-Fi 可用時會下載 Amura · 暫時使用 Resonance");
        Nv105T.p("amu264_row_ready", "Amura downloaded \u2713 \u00b7 %1$s used",
                "Amura terunduh \u2713 \u00b7 terpakai %1$s",
                "Amura t\u00e9l\u00e9charg\u00e9 \u2713 \u00b7 %1$s utilis\u00e9s",
                "Amura let\u00f6ltve \u2713 \u00b7 %1$s haszn\u00e1latban",
                "Amura \u30c0\u30a6\u30f3\u30ed\u30fc\u30c9\u6e08\u307f \u2713\u30fb\u4f7f\u7528 %1$s",
                "Amura \u5df2\u4e0b\u8f09 \u2713 \u00b7 \u4f7f\u7528 %1$s");
        Nv105T.p("amu264_row_missing", "Amura not downloaded yet \u00b7 tap to manage",
                "Amura belum terunduh \u00b7 ketuk untuk kelola",
                "Amura pas encore t\u00e9l\u00e9charg\u00e9 \u00b7 touchez pour g\u00e9rer",
                "Az Amura m\u00e9g nincs let\u00f6ltve \u00b7 koppints a kezel\u00e9shez",
                "Amura \u672a\u30c0\u30a6\u30f3\u30ed\u30fc\u30c9\u30fb\u30bf\u30c3\u30d7\u3067\u7ba1\u7406",
                "Amura \u5c1a\u672a\u4e0b\u8f09 \u00b7 \u9ede\u6309\u7ba1\u7406");
        Nv105T.p("amu264_dl_start", "Downloading Amura in the background…",
                "Mengunduh Amura di latar belakang…",
                "Téléchargement d'Amura en arrière-plan…",
                "Amura letöltése a háttérben…",
                "Amura をバックグラウンドでダウンロード中…",
                "正在背景下載 Amura…");
        // 270: specific failure reasons (never a generic "check connection"
        // when the server actually answered), source note, approximate need
        Nv105T.p("amu270_err_404", "Amura download failed: the engine file is not on the server yet (HTTP 404) · using Resonance · tap Download to try again",
                "Unduh Amura gagal: berkas mesin belum ada di server (HTTP 404) · memakai Resonance · ketuk Unduh untuk coba lagi",
                "Échec du téléchargement d'Amura : le fichier du moteur n'est pas encore sur le serveur (HTTP 404) · Resonance utilisé · touchez Télécharger pour réessayer",
                "Az Amura letöltése sikertelen: a motorfájl még nincs a szerveren (HTTP 404) · Resonance szól · koppints a Letöltésre az újrapróbáláshoz",
                "Amura ダウンロード失敗：エンジンファイルがまだサーバーにありません（HTTP 404）・Resonance 使用中・ダウンロードをタップして再試行",
                "Amura 下載失敗：引擎檔案尚未在伺服器上（HTTP 404）· 使用 Resonance · 點按下載重試");
        Nv105T.p("amu270_err_http", "Amura download failed: the server answered HTTP %1$d · using Resonance · tap Download to try again",
                "Unduh Amura gagal: server menjawab HTTP %1$d · memakai Resonance · ketuk Unduh untuk coba lagi",
                "Échec du téléchargement d'Amura : le serveur a répondu HTTP %1$d · Resonance utilisé · touchez Télécharger pour réessayer",
                "Az Amura letöltése sikertelen: a szerver HTTP %1$d választ adott · Resonance szól · koppints a Letöltésre az újrapróbáláshoz",
                "Amura ダウンロード失敗：サーバーが HTTP %1$d を返しました・Resonance 使用中・ダウンロードをタップして再試行",
                "Amura 下載失敗：伺服器回應 HTTP %1$d · 使用 Resonance · 點按下載重試");
        Nv105T.p("amu270_err_net", "Amura download failed: the server could not be reached · using Resonance · tap Download to try again",
                "Unduh Amura gagal: server tidak terjangkau · memakai Resonance · ketuk Unduh untuk coba lagi",
                "Échec du téléchargement d'Amura : serveur injoignable · Resonance utilisé · touchez Télécharger pour réessayer",
                "Az Amura letöltése sikertelen: a szerver nem érhető el · Resonance szól · koppints a Letöltésre az újrapróbáláshoz",
                "Amura ダウンロード失敗：サーバーに接続できません・Resonance 使用中・ダウンロードをタップして再試行",
                "Amura 下載失敗：無法連線到伺服器 · 使用 Resonance · 點按下載重試");
        Nv105T.p("amu270_err_verify", "Amura download failed: the file did not match its official fingerprint and was discarded · using Resonance · tap Download to try again",
                "Unduh Amura gagal: berkas tidak cocok dengan sidik jari resminya dan dibuang · memakai Resonance · ketuk Unduh untuk coba lagi",
                "Échec du téléchargement d'Amura : le fichier ne correspondait pas à son empreinte officielle et a été rejeté · Resonance utilisé · touchez Télécharger pour réessayer",
                "Az Amura letöltése sikertelen: a fájl nem egyezett a hivatalos ujjlenyomattal, eldobtuk · Resonance szól · koppints a Letöltésre az újrapróbáláshoz",
                "Amura ダウンロード失敗：ファイルが公式フィンガープリントと一致せず破棄しました・Resonance 使用中・ダウンロードをタップして再試行",
                "Amura 下載失敗：檔案與官方指紋不符，已捨棄 · 使用 Resonance · 點按下載重試");
        Nv105T.p("amu270_err_io", "Amura download failed: the file could not be saved on this device · using Resonance · free up space, then tap Download to try again",
                "Unduh Amura gagal: berkas tidak bisa disimpan di perangkat ini · memakai Resonance · kosongkan ruang, lalu ketuk Unduh untuk coba lagi",
                "Échec du téléchargement d'Amura : impossible d'enregistrer le fichier sur cet appareil · Resonance utilisé · libérez de l'espace, puis touchez Télécharger",
                "Az Amura letöltése sikertelen: a fájl nem menthető erre az eszközre · Resonance szól · szabadíts fel helyet, majd koppints a Letöltésre",
                "Amura ダウンロード失敗：この端末にファイルを保存できません・Resonance 使用中・空き容量を確保して再試行してください",
                "Amura 下載失敗：無法在此裝置儲存檔案 · 使用 Resonance · 請釋放空間後點按下載重試");
        Nv105T.p("amu270_need", "Download ±%1$s", "Unduh ±%1$s", "Téléchargement ±%1$s",
                "Letöltés ±%1$s", "ダウンロード ±%1$s", "下載 ±%1$s");
        Nv105T.p("amu270_src", "Source: the NovarioN release, or Valve's official Steam Audio 4.8.1 SDK if that is not available yet",
                "Sumber: rilis NovarioN, atau SDK resmi Steam Audio 4.8.1 milik Valve bila rilis itu belum tersedia",
                "Source : la version NovarioN, ou le SDK officiel Steam Audio 4.8.1 de Valve si elle n'est pas encore disponible",
                "Forrás: a NovarioN-kiadás, vagy ha az még nem érhető el, a Valve hivatalos Steam Audio 4.8.1 SDK-ja",
                "取得元：NovarioN リリース、まだない場合は Valve 公式 Steam Audio 4.8.1 SDK",
                "來源：NovarioN 發行版，若尚未提供則改用 Valve 官方 Steam Audio 4.8.1 SDK");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }
    static void init() {}

    // ------------------------------------------------------------------ device / files
    public static int abiIndex() {
        try { return Nv264AmuraPure.pickAbi(Build.SUPPORTED_ABIS); }
        catch (Throwable t) { return -1; }
    }

    public static boolean supported() { return abiIndex() >= 0; }

    public static String abiName() {
        int i = abiIndex();
        return i >= 0 ? Nv264AmuraPure.ABIS[i] : "";
    }

    public static File dir(Context c) {
        File d = new File(c.getFilesDir(), "nv264amura");
        d.mkdirs();
        return d;
    }

    public static File libFile(Context c) { return new File(dir(c), Nv264AmuraPure.LIB_FILE); }
    static File licenseFile(Context c) { return new File(dir(c), Nv264AmuraPure.LICENSE_FILE); }

    /** Downloaded libphonon.so, exact size + SHA-256 verified, or null. */
    public static File verifiedLib(Context c) {
        if (c == null) return null;
        int i = abiIndex();
        if (i < 0) return null;
        File x = libFile(c);
        if (!x.exists()) return null;
        String sha = Nv264AmuraPure.shaForSize(i, x.length());   // either source's pinned variant
        if (sha == null) return null;
        return Nv138Ai.verified(c, x, sha) ? x : null;
    }

    /** libphonon.so still inside this APK (builds up to 1.37): no download needed. */
    public static boolean bundled(Context c) {
        try {
            String d = c.getApplicationInfo().nativeLibraryDir;
            return d != null && new File(d, Nv264AmuraPure.LIB_FILE).exists();
        } catch (Throwable t) { return false; }
    }

    /** Amura can really run: verified download present, or bundled in this build. */
    public static boolean ready(Context c) {
        return c != null && (verifiedLib(c) != null || bundled(c));
    }

    /** Downloaded file on disk at the exact pinned size (card state). */
    public static boolean filePresent(Context c) {
        int i = abiIndex();
        if (c == null || i < 0) return false;
        File x = libFile(c);
        return x.exists() && Nv264AmuraPure.shaForSize(i, x.length()) != null;
    }

    static boolean licenseOk(Context c) {
        File lic = licenseFile(c);
        return lic.exists() && lic.length() == Nv264AmuraPure.LICENSE_SIZE;
    }

    /** Storage actually used by the Amura download folder (exact bytes). */
    public static long installedBytes(Context c) {
        long s = 0;
        File x = libFile(c);
        if (x.exists()) s += x.length();
        File lic = licenseFile(c);
        if (lic.exists()) s += lic.length();
        return s;
    }

    /** Exact bytes still to download for this device's ABI. */
    public static long needBytes(Context c) {
        return Nv264AmuraPure.needBytes(abiIndex(), verifiedLib(c) != null, licenseOk(c));
    }

    public static long libSize() {
        int i = abiIndex();
        return i >= 0 ? Math.max(Nv264AmuraPure.SIZES[i], Nv264AmuraPure.STRIP_SIZES[i]) : 0;
    }

    // ------------------------------------------------------------------ download / delete
    static volatile Nv259Beat.Job job;
    static volatile Nv138Ai.Job carrier;   // progress/cancel bridge into Nv138Ai.fetch
    public interface Cb { void done(boolean ok); }

    public static boolean downloading() { return job != null; }
    public static int downloadPct() { Nv259Beat.Job j = job; return j == null ? 0 : j.pct; }
    public static void cancelDownload() {
        Nv259Beat.Job j = job; if (j != null) j.cancel.set(true);
        Nv138Ai.Job c = carrier; if (c != null) c.cancel.set(true);
    }

    /** One classified download failure (270: specific, never generic). */
    static final class DlFail extends Exception {
        final int err, http;
        DlFail(int err, int http) { super("amura err=" + err + " http=" + http); this.err = err; this.http = http; }
    }

    static String errorText(int err, int http) {
        switch (err) {
            case Nv264AmuraPure.ERR_NOT_PUBLISHED: return t("amu270_err_404");
            case Nv264AmuraPure.ERR_HTTP: return f("amu270_err_http", http);
            case Nv264AmuraPure.ERR_NETWORK: return t("amu270_err_net");
            case Nv264AmuraPure.ERR_VERIFY: return t("amu270_err_verify");
            default: return t("amu270_err_io");
        }
    }

    /** Last failure, kept for the Alat AI card (null when none / ready). */
    public static String lastErrorText(Context c) {
        SharedPreferences p = sp(c);
        if (p == null) return null;
        int err = p.getInt(K_ERR, 0);
        return err == 0 ? null : errorText(err, p.getInt(K_ERR_HTTP, 0));
    }

    static void storeError(Context c, int err, int http) {
        SharedPreferences p = sp(c);
        if (p != null) p.edit().putInt(K_ERR, err).putInt(K_ERR_HTTP, http).apply();
    }

    /** Starts the background download (this device's ABI only). False when it
     *  could not start (unsupported ABI, already running, another AI download). */
    public static boolean download(final Context c, final Cb cb) {
        if (c == null || job != null) return false;
        final int idx = abiIndex();
        if (idx < 0) { NvUtil.toast(t("amu264_na")); return false; }
        // one download at a time on the Alat AI page, like the AI models
        if (Nv138Ai.job != null || Nv259Beat.job != null || Nv260Btc.downloading()) {
            NvUtil.toast(Nv105T.t("ai262_wait"));
            return false;
        }
        final Nv259Beat.Job j = new Nv259Beat.Job(0);
        job = j;
        setWifiOnly(c, false);
        storeError(c, 0, 0);
        final Context ac = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        new Thread(new Runnable() { public void run() {
            boolean ok = false;
            int err = 0, http = 0;
            try {
                long total = Math.max(1, needBytes(ac));
                if (verifiedLib(ac) == null) {
                    try {
                        fetchAmura(ac, idx, j, total);
                    } catch (DlFail f) {
                        // 270: amura-1 not published (404) or its file does not
                        // match the pin -> the same official engine from Valve.
                        // Network/5xx failures stay on source 1 (resume + retry)
                        // instead of silently spending another ~9 MB.
                        if (f.err != Nv264AmuraPure.ERR_NOT_PUBLISHED
                                && f.err != Nv264AmuraPure.ERR_VERIFY) throw f;
                        Log.i(TAG, "amura-1 unavailable (err=" + f.err + "), using Valve SDK");
                        fetchUpstream(ac, idx, j, total);
                    }
                    libFile(ac).setReadOnly();   // Android 14+: loaded code must not be writable
                }
                installLicense(ac);
                ok = ready(ac);
                if (!ok) { err = Nv264AmuraPure.ERR_VERIFY; }
            } catch (InterruptedException ie) {
                Log.i(TAG, "download cancelled");
            } catch (DlFail f) {
                err = f.err; http = f.http;
                Log.w(TAG, "download failed err=" + err + " http=" + http);
            } catch (Throwable ex) {
                err = Nv264AmuraPure.ERR_STORAGE;
                Log.w(TAG, "download", ex);
            }
            final boolean fok = ok, cancelled = j.cancel.get();
            final int ferr = err, fhttp = http;
            if (fok) j.pct = 100;
            job = null; carrier = null;
            storeError(ac, fok || cancelled ? 0 : ferr, fhttp);
            if (fok) {
                markAsked(ac);
                Nv152A3d.noteAmuraReady();
            } else if (!cancelled) {
                // honest fallback: Resonance renders, saved choice untouched
                Nv152A3d.noteAmuraGone(bundled(ac));
            }
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (!cancelled) NvUtil.toast(fok
                        ? Nv105T.f("bt259_ok", Nv264AmuraPure.NAME)
                        : errorText(ferr, fhttp));
                if (cb != null) try { cb.done(fok); } catch (Throwable ignored) {}
            }});
        }}, "nv264-dl").start();
        return true;
    }

    /** Source 1: stripped libphonon-<abi>.so from the amura-1 release, with
     *  resume (Nv138Ai.fetch Range) and retries on transient failures. */
    static void fetchAmura(Context ac, int idx, Nv259Beat.Job j, long total) throws Exception {
        File part = new File(dir(ac), Nv264AmuraPure.LIB_FILE + ".part");
        DlFail last = new DlFail(Nv264AmuraPure.ERR_NETWORK, 0);
        for (int attempt = 0; attempt < 3; attempt++) {
            if (j.cancel.get()) throw new InterruptedException("cancel");
            if (attempt > 0) Thread.sleep(1500L * attempt);
            Nv138Ai.Job prog = new Nv138Ai.Job("nv270");
            carrier = prog;
            try {
                Nv138Ai.fetch(Nv264AmuraPure.libUrl(idx), part, Nv264AmuraPure.SIZES[idx],
                        new long[]{0, total}, prog, false);
            } catch (InterruptedException ie) {
                throw ie;
            } catch (Throwable ex) {
                last = classify(ex);
                Log.w(TAG, "amura-1 fetch #" + attempt + " err=" + last.err + " http=" + last.http);
                if (!Nv264AmuraPure.retryable(last.err, last.http)) throw last;
                continue;
            } finally {
                j.pct = Math.min(99, prog.pct);
                carrier = null;
            }
            if (part.length() != Nv264AmuraPure.SIZES[idx]
                    || !Nv264AmuraPure.SHAS[idx].equals(Nv132Pack.sha(part))) {
                part.delete();
                throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
            }
            installLib(ac, part, Nv264AmuraPure.SHAS[idx]);
            return;
        }
        throw last;
    }

    /** Classify a fetch exception: "http NNN" from Nv138Ai.fetch, IO errors
     *  are network, anything else is storage/local. */
    static DlFail classify(Throwable ex) {
        String m = ex.getMessage();
        if (m != null && m.startsWith("http ")) {
            try {
                int code = Integer.parseInt(m.substring(5).trim());
                return new DlFail(Nv264AmuraPure.classifyHttp(code), code);
            } catch (NumberFormatException ignored) {}
        }
        if (ex instanceof IOException) return new DlFail(Nv264AmuraPure.ERR_NETWORK, 0);
        return new DlFail(Nv264AmuraPure.ERR_STORAGE, 0);
    }

    /** Move a verified .part into place as libphonon.so. */
    static void installLib(Context ac, File part, String sha) throws Exception {
        File fin = libFile(ac);
        fin.setWritable(true); fin.delete();
        if (!part.renameTo(fin)) throw new DlFail(Nv264AmuraPure.ERR_STORAGE, 0);
        Nv138Ai.verified(ac, fin, sha);
    }

    // ---------------------------------------------------- source 2: Valve SDK
    /** Fetch only this ABI's libphonon.so entry from Valve's official
     *  steamaudio_4.8.1.zip via HTTP Range, verify, strip, verify, install. */
    static void fetchUpstream(Context ac, int idx, Nv259Beat.Job j, long total) throws Exception {
        long[] fetched = {0};
        byte[] tail = rangeBytes(Nv264AmuraPure.UP_ZIP_SIZE - Nv264AmuraPure.UP_TAIL,
                Nv264AmuraPure.UP_ZIP_SIZE - 1, j, fetched, total);
        long[] eocd = Nv264AmuraPure.parseEocd(tail, Nv264AmuraPure.UP_ZIP_SIZE);
        if (eocd == null) throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
        byte[] cd = rangeBytes(eocd[0], eocd[0] + eocd[1] - 1, j, fetched, total);
        Nv264AmuraPure.ZipEntry e = Nv264AmuraPure.findEntry(cd, Nv264AmuraPure.upEntry(idx));
        if (e == null || e.method != 8 || e.comp != Nv264AmuraPure.UP_COMP[idx]
                || e.uncomp != Nv264AmuraPure.UP_UNCOMP[idx] || e.crc != Nv264AmuraPure.UP_CRC[idx])
            throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
        byte[] lh = rangeBytes(e.localOff, e.localOff + 29, j, fetched, total);
        int skip = Nv264AmuraPure.localDataSkip(lh);
        if (skip < 0) throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
        long dataStart = e.localOff + skip;

        File up = new File(dir(ac), Nv264AmuraPure.LIB_FILE + ".uppart");
        if (up.length() > e.comp) up.delete();
        if (up.length() < e.comp)
            rangeToFile(dataStart, dataStart + e.comp - 1, up, j, fetched, total);
        if (up.length() != e.comp) throw new DlFail(Nv264AmuraPure.ERR_NETWORK, 0);

        File raw = new File(dir(ac), Nv264AmuraPure.LIB_FILE + ".raw");
        try {
            inflateVerify(up, raw, idx, j);
            File part = new File(dir(ac), Nv264AmuraPure.LIB_FILE + ".part");
            stripFile(raw, part, j);
            if (part.length() != Nv264AmuraPure.STRIP_SIZES[idx]
                    || !Nv264AmuraPure.STRIP_SHAS[idx].equals(Nv132Pack.sha(part))) {
                part.delete();
                throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
            }
            installLib(ac, part, Nv264AmuraPure.STRIP_SHAS[idx]);
        } finally {
            up.delete(); raw.delete();
        }
    }

    /** Inflate the compressed entry to raw, verifying size + CRC + SHA-256
     *  of the official upstream file while streaming (no 21 MB heap copy). */
    static void inflateVerify(File up, File raw, int idx, Nv259Beat.Job j) throws Exception {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = new InflaterInputStream(new FileInputStream(up), new Inflater(true), 65536);
            out = new FileOutputStream(raw);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            CRC32 crc = new CRC32();
            byte[] b = new byte[65536];
            long n = 0;
            int r;
            while ((r = in.read(b)) > 0) {
                if (j.cancel.get()) throw new InterruptedException("cancel");
                out.write(b, 0, r);
                md.update(b, 0, r);
                crc.update(b, 0, r);
                n += r;
                if (n > Nv264AmuraPure.UP_UNCOMP[idx]) throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
            }
            out.flush();
            StringBuilder hex = new StringBuilder();
            for (byte x : md.digest()) hex.append(String.format("%02x", x & 0xff));
            if (n != Nv264AmuraPure.UP_UNCOMP[idx] || crc.getValue() != Nv264AmuraPure.UP_CRC[idx]
                    || !Nv264AmuraPure.UP_SHAS[idx].equals(hex.toString()))
                throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
        } catch (DlFail | InterruptedException e) {
            throw e;
        } catch (IOException e) {
            // corrupt deflate stream / truncated entry: the bytes are wrong,
            // not the network (they were already fully downloaded)
            throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
        } finally {
            try { if (out != null) out.close(); } catch (Throwable ignored) {}
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
        }
    }

    /** Apply the pure strip plan file-to-file (prefix copied streaming). */
    static void stripFile(File raw, File part, Nv259Beat.Job j) throws Exception {
        RandomAccessFile raf = null;
        OutputStream out = null;
        try {
            raf = new RandomAccessFile(raw, "r");
            byte[] eh = new byte[64];
            raf.readFully(eh);
            long shoff = Nv264AmuraPure.elfShOff(eh);
            int ent = Nv264AmuraPure.elfShEntSize(eh), num = Nv264AmuraPure.elfShNum(eh);
            if (shoff <= 0 || ent <= 0 || num <= 0 || shoff + (long) num * ent > raf.length())
                throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
            byte[] sh = new byte[num * ent];
            raf.seek(shoff); raf.readFully(sh);
            long[] r = Nv264AmuraPure.shstrRange(eh, sh);
            if (r == null || r[0] < 0 || r[1] <= 0 || r[1] > 1048576 || r[0] + r[1] > raf.length())
                throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
            byte[] shstr = new byte[(int) r[1]];
            raf.seek(r[0]); raf.readFully(shstr);
            Nv264AmuraPure.StripPlan plan = Nv264AmuraPure.stripPlan(eh, sh, shstr);
            if (plan == null || plan.prefixEnd > raf.length())
                throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
            out = new FileOutputStream(part);
            out.write(Nv264AmuraPure.patchedHeader(eh, plan));
            raf.seek(64);
            byte[] b = new byte[65536];
            long left = plan.prefixEnd - 64;
            while (left > 0) {
                if (j.cancel.get()) throw new InterruptedException("cancel");
                int r2 = raf.read(b, 0, (int) Math.min(b.length, left));
                if (r2 <= 0) throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
                out.write(b, 0, r2);
                left -= r2;
            }
            out.write(plan.tail);
            out.flush();
        } finally {
            try { if (out != null) out.close(); } catch (Throwable ignored) {}
            try { if (raf != null) raf.close(); } catch (Throwable ignored) {}
        }
    }

    /** One Range GET (manual https redirects, host allowlist like every AI
     *  download). Expects 206: a 200 would mean downloading the whole
     *  181 MB zip, so it aborts before reading the body. */
    static HttpURLConnection rangeConn(long start, long end) throws Exception {
        String url = Nv264AmuraPure.UP_URL;
        for (int hop = 0; hop < 6; hop++) {
            if (!Nv138Ai.hostOk(url)) throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
            HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
            h.setInstanceFollowRedirects(false);
            h.setConnectTimeout(20000); h.setReadTimeout(30000);
            h.setRequestProperty("User-Agent", "NovarioN");
            h.setRequestProperty("Range", "bytes=" + start + "-" + end);
            int code;
            try { code = h.getResponseCode(); }
            catch (IOException e) { h.disconnect(); throw new DlFail(Nv264AmuraPure.ERR_NETWORK, 0); }
            if (code >= 300 && code < 400) {
                String loc = h.getHeaderField("Location");
                h.disconnect();
                if (loc == null || !loc.startsWith("https://"))
                    throw new DlFail(Nv264AmuraPure.ERR_VERIFY, 0);
                url = loc;
                continue;
            }
            if (code == 206) return h;
            h.disconnect();
            if (code == 200) throw new DlFail(Nv264AmuraPure.ERR_HTTP, 200);   // Range ignored
            throw new DlFail(Nv264AmuraPure.classifyHttp(code), code);
        }
        throw new DlFail(Nv264AmuraPure.ERR_HTTP, 0);
    }

    static void progress(Nv259Beat.Job j, long[] fetched, long total, long add) {
        fetched[0] += add;
        j.pct = (int) Math.min(99, fetched[0] * 100 / Math.max(1, total));
    }

    /** Range-fetch a small slice into memory, retrying transient failures. */
    static byte[] rangeBytes(long start, long end, Nv259Beat.Job j,
                             long[] fetched, long total) throws Exception {
        int want = (int) (end - start + 1);
        DlFail last = new DlFail(Nv264AmuraPure.ERR_NETWORK, 0);
        for (int attempt = 0; attempt < 3; attempt++) {
            if (j.cancel.get()) throw new InterruptedException("cancel");
            if (attempt > 0) Thread.sleep(1500L * attempt);
            HttpURLConnection h = null;
            try {
                h = rangeConn(start, end);
                InputStream in = h.getInputStream();
                byte[] buf = new byte[want];
                int got = 0;
                while (got < want) {
                    if (j.cancel.get()) throw new InterruptedException("cancel");
                    int r = in.read(buf, got, want - got);
                    if (r <= 0) break;
                    got += r;
                }
                in.close();
                if (got != want) { last = new DlFail(Nv264AmuraPure.ERR_NETWORK, 0); continue; }
                progress(j, fetched, total, want);
                return buf;
            } catch (DlFail f) {
                last = f;
                if (!Nv264AmuraPure.retryable(f.err, f.http)) throw f;
            } catch (IOException e) {
                last = new DlFail(Nv264AmuraPure.ERR_NETWORK, 0);
            } finally {
                if (h != null) h.disconnect();
            }
        }
        throw last;
    }

    /** Range-fetch the compressed entry into a file (append = resume),
     *  retrying transient failures from wherever the file left off. */
    static void rangeToFile(long start, long end, File dest, Nv259Beat.Job j,
                            long[] fetched, long total) throws Exception {
        long want = end - start + 1;
        DlFail last = new DlFail(Nv264AmuraPure.ERR_NETWORK, 0);
        for (int attempt = 0; attempt < 3; attempt++) {
            if (j.cancel.get()) throw new InterruptedException("cancel");
            if (attempt > 0) Thread.sleep(1500L * attempt);
            long done0 = dest.length();   // slice bytes already on disk (resume)
            if (done0 >= want) return;
            HttpURLConnection h = null;
            OutputStream out = null;
            try {
                h = rangeConn(start + done0, end);
                InputStream in = h.getInputStream();
                out = new FileOutputStream(dest, true);
                byte[] b = new byte[65536];
                long got = done0;
                int r;
                while (got < want && (r = in.read(b, 0, (int) Math.min(b.length, want - got))) > 0) {
                    if (j.cancel.get()) throw new InterruptedException("cancel");
                    out.write(b, 0, r);
                    got += r;
                    progress(j, fetched, total, r);
                }
                out.flush();
                in.close();
                if (got == want) return;
                last = new DlFail(Nv264AmuraPure.ERR_NETWORK, 0);
            } catch (DlFail f) {
                last = f;
                if (!Nv264AmuraPure.retryable(f.err, f.http)) throw f;
            } catch (IOException e) {
                // write-side failures are storage, read-side are network;
                // dest length tells them apart only roughly, so keep network
                // (a full disk then fails again on retry and is reported)
                last = new DlFail(Nv264AmuraPure.ERR_NETWORK, 0);
            } finally {
                try { if (out != null) out.close(); } catch (Throwable ignored) {}
                if (h != null) h.disconnect();
            }
        }
        throw last;
    }

    /** Licence next to the library: copied from the APK assets (the same
     *  text as the Lisensi page), verified; amura-1 copy as a fallback.
     *  Never blocks the engine itself. */
    static void installLicense(Context ac) {
        if (licenseOk(ac)) return;
        File lic = licenseFile(ac);
        InputStream in = null;
        OutputStream out = null;
        try {
            in = ac.getAssets().open(Nv264AmuraPure.LICENSE_ASSET);
            out = new FileOutputStream(lic);
            byte[] b = new byte[8192];
            int r;
            while ((r = in.read(b)) > 0) out.write(b, 0, r);
            out.flush();
        } catch (Throwable e) {
            Log.w(TAG, "licence from assets", e);
        } finally {
            try { if (out != null) out.close(); } catch (Throwable ignored) {}
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
        }
        if (lic.length() == Nv264AmuraPure.LICENSE_SIZE
                && Nv264AmuraPure.LICENSE_SHA.equals(Nv132Pack.sha(lic))) return;
        lic.delete();
        try {
            Nv138Ai.Job prog = new Nv138Ai.Job("nv270-lic");
            File part = new File(dir(ac), Nv264AmuraPure.LICENSE_FILE + ".part");
            Nv138Ai.fetch(Nv264AmuraPure.LICENSE_URL, part, Nv264AmuraPure.LICENSE_SIZE,
                    new long[]{0, 1}, prog, false);
            if (part.length() == Nv264AmuraPure.LICENSE_SIZE
                    && Nv264AmuraPure.LICENSE_SHA.equals(Nv132Pack.sha(part))) part.renameTo(lic);
            else part.delete();
        } catch (Throwable e) {
            Log.w(TAG, "licence download", e);
        }
    }

    public static void delete(Context c) {
        File x = libFile(c);
        if (x.exists()) { x.setWritable(true); x.delete(); }
        new File(dir(c), Nv264AmuraPure.LIB_FILE + ".part").delete();
        new File(dir(c), Nv264AmuraPure.LIB_FILE + ".uppart").delete();
        new File(dir(c), Nv264AmuraPure.LIB_FILE + ".raw").delete();
        storeError(c, 0, 0);
        File lic = licenseFile(c);
        if (lic.exists()) { lic.setWritable(true); lic.delete(); }
        new File(dir(c), Nv264AmuraPure.LICENSE_FILE + ".part").delete();
        setWifiOnly(c, false);
        // if the library is already loaded in this process Amura keeps working
        // until restart; otherwise the Resonance fallback takes over at once
        Nv152A3d.noteAmuraGone(bundled(c));
        NvUtil.toast(Nv105T.f("bt259_del", Nv264AmuraPure.NAME));
    }

    // ------------------------------------------------------------------ first-time permission
    static SharedPreferences sp(Context c) {
        try { return NvCtx.prefs(); } catch (Throwable t) { return null; }
    }

    static boolean asked(Context c) {
        SharedPreferences p = sp(c);
        return p != null && p.getBoolean(K_ASKED, false);
    }

    static void markAsked(Context c) {
        SharedPreferences p = sp(c);
        if (p != null) p.edit().putBoolean(K_ASKED, true).apply();
    }

    static boolean wifiOnly(Context c) {
        SharedPreferences p = sp(c);
        return p != null && p.getBoolean(K_WIFI, false);
    }

    static void setWifiOnly(Context c, boolean v) {
        SharedPreferences p = sp(c);
        if (p != null) p.edit().putBoolean(K_WIFI, v).apply();
        if (!v) unregisterWifiWatch(c);
    }

    static boolean metered(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            return cm != null && cm.isActiveNetworkMetered();
        } catch (Throwable t) { return false; }
    }

    /**
     * Background state check (called when Audio 3D settings load / Amura is
     * chosen / Audio 3D is switched on): refresh the ready state off the main
     * thread, honour a pending Wi-Fi-only choice, and show the one-time
     * permission dialog when it is due. Never downloads without permission.
     */
    public static void checkAsync() {
        new Thread(new Runnable() { public void run() {
            try {
                Context c = NvCtx.ctx();
                if (c == null) return;
                boolean r = ready(c);
                if (r) Nv152A3d.noteAmuraReady();
                if (!r && wifiOnly(c) && !downloading()) {
                    if (!metered(c)) startBackground(c);
                    else watchWifi(c);
                }
                NvUtil.MAIN.postDelayed(new Runnable() { public void run() { maybeAsk(false); } }, 2000);
            } catch (Throwable t) { Log.w(TAG, "check", t); }
        }}, "nv264-check").start();
    }

    static void startBackground(final Context c) {
        NvUtil.MAIN.post(new Runnable() { public void run() {
            if (download(c, null)) NvUtil.toast(t("amu264_dl_start"));
        }});
    }

    /** One-time permission dialog (force = the user just tapped Amura). Main thread. */
    public static void maybeAsk(boolean force) {
        try {
            Context c = NvCtx.ctx();
            if (c == null || !supported() || downloading()) return;
            if (!Nv152A3d.on() || Nv152A3d.engine() != Nv152A3d.ENGINE_STEAM) return;
            if (Nv152A3d.amuraState() == 1) return;
            if (Nv152A3d.amuraState() < 0 && ready(c)) { Nv152A3d.noteAmuraReady(); return; }
            if (!force && asked(c)) return;
            if (wifiOnly(c)) return;   // already chose: download waits for Wi-Fi
            Activity a = NvCtx.activity();
            if (a == null || a.isFinishing()) return;   // asked flag stays unset; sheet re-checks
            ask(a);
        } catch (Throwable t) { Log.w(TAG, "maybeAsk", t); }
    }

    static void ask(final Activity a) {
        markAsked(a);
        Nv120.Th th = Nv120.th(a);
        LinearLayout col = Nv120Pl.col(a);
        col.setPadding(Nv120.dp(a, 22), Nv120.dp(a, 20), Nv120.dp(a, 22), Nv120.dp(a, 16));
        col.addView(Nv120.tv(a, t("amu264_ask_title"), 19f, th.fg, true));
        TextView body = Nv120.tv(a, f("amu264_ask_body",
                Nv262AiToolsPure.exact(needBytes(a)), abiName()), 14.5f, th.fg2, false);
        body.setPadding(0, Nv120.dp(a, 8), 0, 0);
        col.addView(body);
        if (metered(a)) {
            TextView m = Nv120.tv(a, t("amu264_ask_metered"), 14.5f, th.fg, true);
            m.setPadding(0, Nv120.dp(a, 8), 0, 0);
            col.addView(m);
        }
        final Dialog[] d = new Dialog[1];
        LinearLayout btns = new LinearLayout(a);
        btns.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2);
        bl.topMargin = Nv120.dp(a, 16);
        col.addView(btns, bl);
        TextView now = Nv120Pl.pill(a, th, t("amu264_ask_now") + " · "
                + Nv262AiToolsPure.shortSize(needBytes(a)), true);
        TextView wifi = Nv120Pl.pill(a, th, t("amu264_ask_wifi"), false);
        TextView later = Nv120Pl.pill(a, th, t("amu264_ask_later"), false);
        btns.addView(now, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(-1, -2);
        wl.topMargin = Nv120.dp(a, 8);
        btns.addView(wifi, wl);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, -2);
        ll.topMargin = Nv120.dp(a, 8);
        btns.addView(later, ll);
        btns.setGravity(Gravity.CENTER_HORIZONTAL);
        d[0] = Nv120Pl.sheet(a, th, col);
        now.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv120Pl.dismiss(d[0]);
            if (download(a, null)) NvUtil.toast(t("amu264_dl_start"));
        }});
        wifi.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv120Pl.dismiss(d[0]);
            if (!metered(a)) {
                if (download(a, null)) NvUtil.toast(t("amu264_dl_start"));
            } else {
                setWifiOnly(a, true);
                watchWifi(a);
                NvUtil.toast(t("amu264_wifi_wait"));
            }
        }});
        later.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv120Pl.dismiss(d[0]);
        }});
        d[0].show();
    }

    // ------------------------------------------------------------------ Wi-Fi-only waiting
    static volatile ConnectivityManager.NetworkCallback wifiCb;

    static void watchWifi(final Context c) {
        if (wifiCb != null) return;
        try {
            final ConnectivityManager cm =
                    (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return;
            ConnectivityManager.NetworkCallback cb = new ConnectivityManager.NetworkCallback() {
                @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities caps) {
                    try {
                        if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                            Context ctx = NvCtx.ctx();
                            if (ctx != null && wifiOnly(ctx) && !ready(ctx)) startBackground(ctx);
                        }
                    } catch (Throwable ignored) {}
                }
            };
            wifiCb = cb;
            cm.registerDefaultNetworkCallback(cb);
        } catch (Throwable t) { wifiCb = null; Log.w(TAG, "watchWifi", t); }
    }

    static void unregisterWifiWatch(Context c) {
        ConnectivityManager.NetworkCallback cb = wifiCb;
        wifiCb = null;
        if (cb == null || c == null) return;
        try {
            ConnectivityManager cm =
                    (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) cm.unregisterNetworkCallback(cb);
        } catch (Throwable ignored) {}
    }
}
