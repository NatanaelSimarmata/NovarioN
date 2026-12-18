package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.util.Base64;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.navigation.NavHostController;
import com.metrolist.music.MainActivity;
import com.metrolist.music.db.MusicDatabase;
import com.metrolist.music.db.entities.PlaylistEntity;
import com.metrolist.music.db.entities.PlaylistSongMap;
import com.metrolist.music.models.MediaMetadata;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import kotlin.jvm.functions.Function1;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.16 (vc19).
 *  (8-10) mandatory Google login: welcome button + one-time overlay for existing users, one browser pass,
 *         temporary empty account deleted (Firestore + its own Firebase Auth user), device recognition off
 *  (3)    rename: the username is claimed on the server first ("Username sudah dipakai" keeps the dialog open)
 *  (4)    restore of account settings + supporter code from the server; (5) locked join date (server value)
 *  (6)    .backup extra entries (NovarioN prefs, chat history, background photo)
 *  (7,14) Cadangan, Impor & Tautan in Akun NovarioN; (12) locked Suara & Pemutaran values
 *  (15,16) Spotify / Deezer / Apple Music / youtube-nocookie links + exact songs from pasted links
 */
public final class Nv116 {
    private Nv116() {}

    static final String TAG = NvCtx.TAG;
    static String t(String k) { return Nv105T.t(k); }

    static {
        Nv105T.p("wl_google", "Sign in with Google", "Masuk dengan Google", "Se connecter avec Google", "Bejelentkezés Google-lel", "Google でログイン", "用 Google 登入");
        Nv105T.p("wl_must", "A NovarioN account is required. Internet is only needed to sign in.", "Akun NovarioN wajib. Internet hanya perlu saat masuk.",
                "Un compte NovarioN est requis. Internet n'est nécessaire que pour la connexion.", "NovarioN-fiók szükséges. Internet csak a bejelentkezéshez kell.",
                "NovarioN アカウントが必要です。インターネットはログイン時のみ必要です。", "需要 NovarioN 帳戶。只有登入時需要網絡。");
        Nv105T.p("lg116_title", "Sign in to continue", "Masuk untuk melanjutkan", "Connectez-vous pour continuer", "Jelentkezz be a folytatáshoz", "続けるにはログインしてください", "登入以繼續");
        // 1.00 vc37 guest: Google is no longer mandatory (Masuk sebagai tamu)
        Nv105T.p("lg116_d", "Sign in with Google for every feature, or continue as a guest. Your current data stays.",
                "Masuk dengan Google untuk semua fitur, atau masuk sebagai tamu. Data kamu yang sekarang tetap ada.",
                "Connectez-vous avec Google pour toutes les fonctions, ou continuez en tant qu'invité. Vos données actuelles sont conservées.",
                "Jelentkezz be Google-lel az összes funkcióhoz, vagy folytasd vendégként. A mostani adataid megmaradnak.",
                "すべての機能を使うには Google でログイン、またはゲストとして続けてください。今のデータはそのまま残ります。",
                "用 Google 登入就可以用全部功能，或者以訪客身分繼續。你現有嘅資料會保留。");
        Nv105T.p("gl116_busy", "Server is busy, try again later", "Server sedang sibuk, coba lagi nanti", "Serveur occupé, réessayez plus tard",
                "A szerver foglalt, próbáld később", "サーバーが混雑しています。後でもう一度お試しください", "伺服器繁忙，請稍後再試");
        Nv105T.p("gl116_wait", "Signing in…", "Sedang masuk…", "Connexion…", "Bejelentkezés…", "ログイン中…", "登入中…");
        Nv105T.p("gl116_both_t", "Two accounts", "Dua akun", "Deux comptes", "Két fiók", "2 つのアカウント", "兩個帳戶");
        Nv105T.p("gl116_both",
                "This Google account already belongs to %1$s, this phone uses %2$s. Both have data.\n\nUse %1$s: this phone switches to %1$s (%2$s stays on the server).\nKeep %2$s: Google moves to %2$s (%1$s stays on the server without Google).",
                "Akun Google ini sudah milik %1$s, HP ini memakai %2$s. Keduanya punya data.\n\nPakai %1$s: HP ini pindah ke %1$s (%2$s tetap tersimpan di server).\nTetap %2$s: Google dipindah ke %2$s (%1$s tetap di server tanpa Google).",
                "Ce compte Google appartient déjà à %1$s, ce téléphone utilise %2$s. Les deux ont des données.\n\nUtiliser %1$s : ce téléphone passe à %1$s (%2$s reste sur le serveur).\nGarder %2$s : Google passe à %2$s (%1$s reste sur le serveur sans Google).",
                "Ez a Google-fiók már %1$s fiókhoz tartozik, ez a telefon %2$s fiókot használja. Mindkettőben vannak adatok.\n\n%1$s használata: a telefon átvált %1$s fiókra (%2$s a szerveren marad).\n%2$s megtartása: a Google %2$s fiókhoz kerül (%1$s Google nélkül a szerveren marad).",
                "この Google アカウントはすでに %1$s のもので、このスマホは %2$s を使っています。どちらにもデータがあります。\n\n%1$s を使う：このスマホは %1$s に切り替わります（%2$s はサーバーに残ります）。\n%2$s のまま：Google は %2$s に移ります（%1$s は Google なしでサーバーに残ります）。",
                "呢個 Google 帳戶已屬於 %1$s，呢部手機用緊 %2$s。兩個都有資料。\n\n用 %1$s：手機轉用 %1$s（%2$s 保留喺伺服器）。\n保留 %2$s：Google 轉去 %2$s（%1$s 冇 Google 保留喺伺服器）。");
        Nv105T.p("gl116_use_g", "Use %s", "Pakai %s", "Utiliser %s", "%s használata", "%s を使う", "用 %s");
        Nv105T.p("gl116_keep", "Keep %s", "Tetap %s", "Garder %s", "%s megtartása", "%s のまま", "保留 %s");
        Nv105T.p("gl116_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("nm116_taken", "Username already taken", "Username sudah dipakai", "Nom d'utilisateur déjà pris", "A felhasználónév foglalt", "このユーザー名は使われています", "用戶名稱已被使用");
        Nv105T.p("nm116_ok", "Username saved", "Username disimpan", "Nom d'utilisateur enregistré", "Felhasználónév mentve", "ユーザー名を保存しました", "已儲存用戶名稱");
        Nv105T.p("nm116_check", "Checking…", "Memeriksa…", "Vérification…", "Ellenőrzés…", "確認中…", "檢查中…");
        Nv105T.p("ci116_title", "Backup, Import & Links", "Cadangan, Impor & Tautan", "Sauvegarde, import et liens", "Mentés, importálás és hivatkozások", "バックアップ・インポート・リンク", "備份、匯入及連結");
        Nv105T.p("ci116_d", "Back up or restore your library, import playlists and choose which links open in NovarioN",
                "Cadangkan atau pulihkan perpustakaan, impor playlist, dan atur tautan yang dibuka di NovarioN",
                "Sauvegardez ou restaurez votre bibliothèque, importez des playlists et choisissez les liens ouverts dans NovarioN",
                "Könyvtár mentése vagy visszaállítása, lejátszási listák importálása és a NovarioN-ben megnyíló hivatkozások",
                "ライブラリのバックアップ／復元、プレイリストのインポート、NovarioN で開くリンクの設定",
                "備份或還原資料庫、匯入播放清單，並設定喺 NovarioN 開啟嘅連結");
        Nv105T.p("ci116_backup", "Backup & Import", "Cadangan & Impor", "Sauvegarde et import", "Mentés és importálás", "バックアップとインポート", "備份及匯入");
        Nv105T.p("ci116_links", "Links", "Tautan", "Liens", "Hivatkozások", "リンク", "連結");
        Nv105T.p("ci116_info", "About links", "Tentang tautan", "À propos des liens", "A hivatkozásokról", "リンクについて", "關於連結");
        Nv105T.p("ci116_info_d",
                "Android lets only one app open each kind of link.\n\n1. Open Settings › Apps › YouTube › Open by default and turn off 'Open supported links'.\n2. Do the same for YouTube Music.\n3. Back in NovarioN tap Links, tick the links and tap Add.\n\nNote: youtube.com video links will then also open in NovarioN.",
                "Android hanya mengizinkan satu aplikasi untuk setiap tautan.\n\n1. Buka Setelan › Aplikasi › YouTube › Buka secara default, lalu matikan 'Buka tautan yang didukung'.\n2. Lakukan hal yang sama untuk YouTube Music.\n3. Kembali ke NovarioN, ketuk Tautan, centang tautannya, lalu ketuk Tambahkan.\n\nCatatan: setelah itu tautan video youtube.com juga akan terbuka di NovarioN.",
                "Android ne permet qu'une seule application par type de lien.\n\n1. Ouvrez Paramètres › Applications › YouTube › Ouvrir par défaut et désactivez « Ouvrir les liens compatibles ».\n2. Faites de même pour YouTube Music.\n3. Dans NovarioN, touchez Liens, cochez les liens puis touchez Ajouter.\n\nRemarque : les liens vidéo youtube.com s'ouvriront alors aussi dans NovarioN.",
                "Az Android minden hivatkozástípushoz csak egy alkalmazást enged.\n\n1. Nyisd meg: Beállítások › Alkalmazások › YouTube › Megnyitás alapértelmezés szerint, és kapcsold ki a „Támogatott linkek megnyitása” opciót.\n2. Ugyanezt tedd meg a YouTube Music esetén.\n3. A NovarioN-ben koppints a Hivatkozások gombra, jelöld be a linkeket, majd koppints a Hozzáadás gombra.\n\nMegjegyzés: ezután a youtube.com videólinkek is a NovarioN-ben nyílnak meg.",
                "Android では、リンクの種類ごとに開けるアプリは 1 つだけです。\n\n1. 設定 › アプリ › YouTube › デフォルトで開く で「対応リンクを開く」をオフにします。\n2. YouTube Music でも同じ操作をします。\n3. NovarioN に戻って「リンク」をタップし、リンクにチェックを入れて「追加」をタップします。\n\n注：その後は youtube.com の動画リンクも NovarioN で開きます。",
                "Android 每種連結只可以由一個 App 開啟。\n\n1. 打開 設定 › 應用程式 › YouTube › 預設開啟，關閉「開啟支援的連結」。\n2. YouTube Music 都照做一次。\n3. 返回 NovarioN，㩒「連結」，剔選連結，再㩒「新增」。\n\n注意：之後 youtube.com 嘅影片連結都會喺 NovarioN 開啟。");
        Nv105T.p("ci116_ok", "OK", "OK", "OK", "OK", "OK", "確定");
        Nv105T.p("imp116_read", "Reading links…", "Membaca tautan…", "Lecture des liens…", "Hivatkozások beolvasása…", "リンクを読み込み中…", "讀取連結中…");
        Nv105T.p("imp116_found", "%d songs found", "%d lagu ditemukan", "%d titres trouvés", "%d dal található", "%d 曲が見つかりました", "搵到 %d 首歌");
        Nv105T.p("imp116_save", "Save as playlist", "Simpan sebagai playlist", "Enregistrer en playlist", "Mentés lejátszási listaként", "プレイリストとして保存", "儲存為播放清單");
        Nv105T.p("imp116_play", "Play", "Putar", "Lire", "Lejátszás", "再生", "播放");
        Nv105T.p("imp116_name", "Playlist name", "Nama playlist", "Nom de la playlist", "Lejátszási lista neve", "プレイリスト名", "播放清單名稱");
        Nv105T.p("imp116_saved", "Playlist \"%1$s\" created (%2$d songs)", "Playlist \"%1$s\" dibuat (%2$d lagu)", "Playlist « %1$s » créée (%2$d titres)",
                "„%1$s” lejátszási lista létrehozva (%2$d dal)", "プレイリスト「%1$s」を作成しました（%2$d 曲）", "已建立播放清單「%1$s」（%2$d 首歌）");
        Nv105T.p("imp116_none", "No songs found in these links", "Tidak ada lagu yang ditemukan dari tautan ini", "Aucun titre trouvé dans ces liens",
                "Ezekben a hivatkozásokban nincs dal", "これらのリンクに曲が見つかりません", "呢啲連結搵唔到歌");
        Nv105T.p("lk116_copy", "Link copied — tap Paste", "Tautan disalin — ketuk Tempel", "Lien copié — touchez Coller", "Hivatkozás másolva — koppints a Beillesztés gombra", "リンクをコピーしました — 貼り付けをタップ", "已複製連結 — 㩒貼上");
        Nv105T.p("lk116_playing", "Playing: %s", "Memutar: %s", "Lecture : %s", "Lejátszás: %s", "再生中：%s", "播放緊：%s");
    }

    static SharedPreferences prefs() { return NvCtx.prefs(); }

    // ================================================================== (8-10) mandatory Google login
    static volatile WeakReference<Nv105Welcome.Root> WEL = new WeakReference<Nv105Welcome.Root>(null);
    static Dialog gateDlg;
    static boolean devOff;

    static boolean loggedIn() {
        try { String g = prefs().getString("nv113_gmail", null); return g != null && g.length() > 0; } catch (Throwable t) { return true; }
    }

    /** 1.16: device recognition (deviceSecrets) re-merged reinstalls into old accounts (Studio "Online" on the old
     *  @novarion). The Google account is the only way to restore now -> restoreBlocking is a no-op. */
    public static boolean noDevRestore() {
        if (!devOff) {
            devOff = true;
            try { NvFb.p().edit().putBoolean("restore_done", true).putBoolean("restore_pending", false).apply(); } catch (Throwable ignored) {}
        }
        return true;
    }

    /** First in NvGate.tick (main thread, every second). true = app blocked (no name dialog etc.). */
    public static boolean gate() {
        try {
            noDevRestore();
            try { Nv156Acc.watch(NvCtx.ctx()); } catch (Throwable ignored) {}   // r5-acc: network back -> refresh at once (all devices)
            try { Nv143Ac.audit(); } catch (Throwable ignored) {}   // 1.06 vc43: stale nv113_gmail of a gone uid + one-time recovery
            try { Nv158Ai.welcomeTick(); } catch (Throwable ignored) {}   // r7-ai #14: one-time welcome card, new users only
            if (NvFb.disabled()) { dismissGate(); return false; }
            if (loggedIn() || Nv137Guest.chosen()) { dismissGate(); return false; }   // 1.00 vc37 guest
            try { if (Nv156Acc.heal()) { dismissGate(); return false; } } catch (Throwable ignored) {}   // r5-acc: Google session still there -> no gate
            Activity a = NvCtx.activity();
            if (!(a instanceof MainActivity)) return true;
            Nv105Welcome.Root w = WEL.get();
            if (w != null && w.isAttachedToWindow()) return true; // the welcome screen has the button
            if (!Boolean.TRUE.equals(NvPrefs.bool(a, "onboarding_done"))) return true; // welcome still composing
            showGate(a);
            return true;
        } catch (Throwable t) { Log.w(TAG, "116 gate", t); return false; }
    }

    static void dismissGate() {
        Dialog d = gateDlg;
        if (d != null) { try { d.dismiss(); } catch (Throwable ignored) {} gateDlg = null; }
    }

    static void showGate(final Activity a) {
        if (gateDlg != null && gateDlg.isShowing()) return;
        try {
            final Dialog d = new Dialog(a, android.R.style.Theme_DeviceDefault_Light_NoActionBar);
            d.setCancelable(false);
            d.setOnKeyListener(new android.content.DialogInterface.OnKeyListener() {
                public boolean onKey(android.content.DialogInterface di, int k, KeyEvent e) {
                    if (k == KeyEvent.KEYCODE_BACK && e.getAction() == KeyEvent.ACTION_UP) { try { a.moveTaskToBack(true); } catch (Throwable ignored) {} return true; }
                    return k == KeyEvent.KEYCODE_BACK;
                }
            });
            float dn = a.getResources().getDisplayMetrics().density;
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            int pad = Math.round(28 * dn);
            col.setPadding(pad, pad, pad, pad);
            col.setBackgroundColor(Nv105Welcome.CREAM);
            TextView brand = new TextView(a); brand.setText("NovarioN"); brand.setTextSize(34f); brand.setTextColor(Nv105Welcome.RED);
            brand.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD)); brand.setGravity(Gravity.CENTER);
            col.addView(brand);
            TextView ti = new TextView(a); ti.setText(t("lg116_title")); ti.setTextSize(22f); ti.setTextColor(Nv105Welcome.INK);
            ti.setTypeface(Typeface.DEFAULT_BOLD); ti.setGravity(Gravity.CENTER); ti.setPadding(0, Math.round(24 * dn), 0, 0);
            col.addView(ti);
            TextView de = new TextView(a); de.setText(t("lg116_d")); de.setTextSize(15f); de.setTextColor(Nv105Welcome.SUB);
            de.setGravity(Gravity.CENTER); de.setPadding(0, Math.round(10 * dn), 0, Math.round(28 * dn));
            col.addView(de);
            // 1.00 vc37 guest: official Google pill (task 6) + "Masuk sebagai tamu" (task 5)
            View b = Nv137Guest.googleButton(a, false, Math.round(48 * dn), new View.OnClickListener() { public void onClick(View v) { Nv113Glink.begin(a, "login"); } });
            col.addView(b, new LinearLayout.LayoutParams(-1, Math.round(48 * dn)));
            View gb = Nv137Guest.guestButton(a, Math.round(44 * dn), Nv105Welcome.RED2, new View.OnClickListener() { public void onClick(View v) { Nv137Guest.start(v); } });
            LinearLayout.LayoutParams gbl = new LinearLayout.LayoutParams(-1, Math.round(44 * dn)); gbl.topMargin = Math.round(12 * dn);
            col.addView(gb, gbl);
            TextView m = new TextView(a); m.setText(t("gs137_note")); m.setTextSize(13f); m.setTextColor(Nv105Welcome.SUB);
            m.setGravity(Gravity.CENTER); m.setPadding(0, Math.round(16 * dn), 0, 0);
            col.addView(m);
            // r5-acc: non-Krem themes (default Blue Frost) get the themed gate (same texts / buttons / actions)
            View themed = null; android.graphics.drawable.Drawable tbg = null;
            try { themed = Nv156Acc.gate(a); tbg = themed == null ? null : Nv156Acc.gateBg(a); } catch (Throwable t) { themed = null; }
            if (themed != null && tbg != null) d.setContentView(themed); else d.setContentView(col);
            Window w = d.getWindow();
            if (w != null) { w.setLayout(-1, -1); if (themed != null && tbg != null) w.setBackgroundDrawable(tbg); }
            d.show();
            gateDlg = d;
        } catch (Throwable t) { Log.w(TAG, "116 gate dialog", t); }
    }

    /** Welcome "Masuk dengan Google". */
    static void login(View v) {
        Activity a = Nv112.act(v.getContext());
        if (a == null) a = NvCtx.activity();
        if (a != null) Nv113Glink.begin(a, "login");
    }

    /** After a successful link / restore (any thread). */
    static void afterLogin() {
        noDevRestore();
        NvUtil.MAIN.post(new Runnable() { public void run() {
            dismissGate();
            try {
                Nv105Welcome.Root w = WEL.get();
                if (w != null && w.isAttachedToWindow() && w.skip != null) w.skip.invoke();
            } catch (Throwable t) { Log.w(TAG, "116 welcome done", t); }
            try { NvName.dirty = true; NvFb.kick(); } catch (Throwable ignored) {}
        }});
    }

    static void busy(Context c) {
        try { Toast.makeText(c, t("gl116_busy"), Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {}
    }

    static boolean reachable(String url) {
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(url).openConnection();
            h.setConnectTimeout(5000); h.setReadTimeout(5000);
            h.setInstanceFollowRedirects(false);
            int c = h.getResponseCode();
            return c > 0 && c < 500;
        } catch (Throwable t) { return false; }
        finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
    }

    // ================================================================== server data (background threads)
    static boolean bool(JSONObject doc, String k) {
        JSONObject f = doc == null ? null : doc.optJSONObject("fields");
        JSONObject v = f == null ? null : f.optJSONObject(k);
        return v != null && v.optBoolean("booleanValue", false);
    }

    static JSONObject get(String path, String tok) {
        try { return NvFb.http("GET", NvFb.FS + "/" + path, null, null, tok); } catch (Throwable t) { return null; }
    }

    static boolean ok(JSONObject r) { return r != null && r.optInt("_code", 200) < 300 && r.has("fields"); }

    /** Name of profiles/{id} (or users/{id}), null when the account has no data. */
    static String profileName(String id, String tok) {
        if (id == null || tok == null) return null;
        JSONObject r = get("profiles/" + id, tok);
        String n = ok(r) ? Nv112Friends.fs(r, "name") : null;
        if (n != null && n.trim().length() > 0) return n.trim();
        r = get("users/" + id, tok);
        n = ok(r) ? Nv112Friends.fs(r, "name") : null;
        return n != null && n.trim().length() > 0 ? n.trim() : null;
    }

    static long iso(String s) {
        if (s == null) return 0;
        try {
            String x = s.replaceAll("\\.\\d+", "").replace("Z", "+0000");
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.ROOT);
            f.setTimeZone(TimeZone.getTimeZone("UTC"));
            return f.parse(x).getTime();
        } catch (Throwable t) { return 0; }
    }

    static long firstInstall() {
        try { Context c = NvCtx.ctx(); return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).firstInstallTime; }
        catch (Throwable t) { return 0; }
    }

    static long minPos(long... v) { long m = 0; for (long x : v) if (x > 0 && (m == 0 || x < m)) m = x; return m; }

    /** (5) Join date for profiles/{me}: the locked server value, or the earliest known date before the lock. */
    static final long FLOOR = 1793491200000L; // 2026-11-01 UTC (rules 1.17 use the same value)

    /** 1.12 vc49 (task 8): the ∞ (creator) account shows 08 Nov 2008 (REC_JOINED) ALWAYS. The publish still sends the
     *  value the rules accept (server-locked value, = REC_JOINED once fixed); Nv149Acct.joinFix then PATCHes the profile to
     *  REC_JOINED with the rules-1.24 creator update if the server holds anything else. */
    static long serverJoined(String me) {
        long v = serverJoined0(me);
        try {
            if (Nv143Ac.isCreatorToken()) {
                Nv149Acct.enforceLocalJoined();
                Nv149Acct.joinFixSoon();
            }
        } catch (Throwable ignored) {}
        return v;
    }

    static long serverJoined0(String me) {
        long cached = prefs().getLong("nv116_joined", 0);
        try {
            String tok = Nv112Friends.token();
            JSONObject r = get("profiles/" + me, tok);
            long j = 0; boolean jl = false;
            if (ok(r)) { j = Nv112Friends.fl(r, "joined"); jl = bool(r, "jl"); }
            if (jl && j > 0) { if (j != cached) prefs().edit().putLong("nv116_joined", j).apply(); return j; }
            // 1.06 vc43 (DIAG §3): the creator never locks a newer date when a locked creator profile (ids/∞ owner) is older
            long oc = Nv122Id.isAdmin() ? creatorJoined(me, tok) : 0;
            long created = 0;
            JSONObject u = get("users/" + me, tok);
            if (ok(u)) {
                JSONObject f = u.getJSONObject("fields").optJSONObject("createdAt");
                if (f != null) created = iso(f.optString("timestampValue", null));
            }
            long e = minPos(j, created, cached, firstInstall());
            // rules 1.17: before the lock the date must be between 1 Nov 2026 and now
            if (e > 0 && e < FLOOR) e = FLOOR;
            long e2 = Nv143AcPure.joinedFor(true, false, 0, e, oc);
            if (e2 != e) { Log.w(TAG, "143 creator join date kept from the older creator profile"); return e2; }
            if (e > 0 && e != cached) prefs().edit().putLong("nv116_joined", e).apply();
            return e;
        } catch (Throwable t) { return cached; }
    }

    /** 1.06 vc43: locked join date of the profile ids/∞ points to, if that is another account (0 = none). */
    static long creatorJoined(String me, String tok) {
        try {
            JSONObject i = get("ids/" + URLEncoder.encode(Nv122Id.INF, "UTF-8"), tok);
            String o = ok(i) ? Nv112Friends.fs(i, "uid") : null;
            if (o == null || o.equals(me)) return 0;
            JSONObject r = get("profiles/" + o, tok);
            return ok(r) && bool(r, "jl") ? Nv112Friends.fl(r, "joined") : 0;
        } catch (Throwable t) { return 0; }
    }

    /** (4) Account settings + photo back from the server (new phone / reinstall). */
    static void restoreFromServer(final Context c, String userId) {
        try {
            String tok = NvFb.token();
            JSONObject r = get("profiles/" + userId, tok);
            SharedPreferences.Editor e = prefs().edit();
            if (ok(r)) {
                String n = Nv112Friends.fs(r, "name");
                if (n != null && NvName.valid(n) && !Nv122Id.isPlaceholder(n)) { NvName.set(n.trim()); e.putString("nv112_name_key", Nv112Friends.key(n)); }
                // 1.22 vc30: this account's NovarioN ID comes back too
                String nid = Nv112Friends.fs(r, "nid");
                if (nid != null && nid.matches("[0-9]{9}")) e.putString(Nv122Id.K_ID, nid).putBoolean(Nv122Id.K_OK, true);
                long nla = Nv112Friends.fl(r, "nla");
                if (nla > 0) e.putLong(Nv122Id.K_NLA, nla);
                String av = Nv112Friends.fs(r, "avatar");
                if (av != null && av.length() > 0) {
                    byte[] img = Base64.decode(av, Base64.DEFAULT);
                    File f = Nv112.avatarFile(c);
                    OutputStream o = new FileOutputStream(f);
                    try { o.write(img); } finally { o.close(); }
                    NvUtil.MAIN.post(new Runnable() { public void run() { try { Nv112.avatarChanged(); } catch (Throwable ignored) {} } });
                }
                e.putBoolean("nv113_private", bool(r, "private"));
                String ip = Nv112Friends.fs(r, "invitePolicy"); if ("none".equals(ip) || "mutual".equals(ip)) e.putString("nv113_invite", ip);
                String mp = Nv112Friends.fs(r, "msgPolicy"); if ("none".equals(mp) || "mutual".equals(mp)) e.putString("nv113_msg", mp);
                long j = Nv112Friends.fl(r, "joined");
                if (j > 0) e.putLong("nv116_joined", j); else e.remove("nv116_joined");   // 1.06 vc43: never keep the previous account's date
                if ("gold".equals(Nv112Friends.fs(r, "frame"))) e.putBoolean("nv113_frame", true);
            }
            JSONObject pv = get("private/" + userId, tok);
            boolean code = false;
            if (ok(pv)) {
                String sc = Nv112Friends.fs(pv, "sc");
                if (sc != null && sc.matches("NV-[A-Z0-9]{6}")) { e.putString("nv113_code", sc).remove("nv113_sup"); code = true; }
                String set = Nv112Friends.fs(pv, "set");
                if (set != null && set.startsWith("{")) {
                    JSONObject s = new JSONObject(set);
                    if (s.has("st")) e.putBoolean("nv113_status", s.optBoolean("st", true));
                    if (s.has("fr")) e.putBoolean("nv113_frame", s.optBoolean("fr", true));
                    try { Nv134.restoreSettings(s, e); } catch (Throwable ignored) {}   // 1.22 vc33
                }
            }
            e.commit();
            try { if (Nv143Ac.isCreatorToken()) Nv149Acct.enforceLocalJoined(); } catch (Throwable ignored) {}   // 1.12 vc49 task 8
            if (code) { try { Nv113.checkSupporter(true); } catch (Throwable ignored) {} }
            Nv113.lastGraph = 0;
        } catch (Throwable t) { Log.w(TAG, "116 restore", t); }
    }

    /** Fully deletes the temporary (empty) account of this install. 1.06 vc43: only through Nv143Ac.deleteAccount, which
     *  refuses Google-linked / unknown accounts (accounts:lookup) — a Google-linked account is never deleted. */
    static void deleteTemp(String key, String uid, String me, String tok) {
        Nv143Ac.deleteAccount(key, uid, me, tok, null);
    }

    /** (4) private/{me}: supporter code + account settings that are not in the public profile. */
    static String settingsJson() {
        try {
            JSONObject o = new JSONObject().put("st", Nv113Social.showStatus()).put("fr", prefs().getBoolean("nv113_frame", true));
            try { Nv134.putSettings(o); } catch (Throwable ignored) {}   // 1.22 vc33: White Holes, locked timezone, photo mode
            return o.toString();
        } catch (Throwable t) { return "{}"; }
    }

    static String privSig() {
        String c = prefs().getString("nv113_code", "");
        return (c == null ? "" : c) + settingsJson();
    }

    static boolean privExtra(JSONObject f) {
        try {
            String c = prefs().getString("nv113_code", null);
            if (c != null && c.matches("NV-[A-Z0-9]{6}")) f.put("sc", Nv115.sv(c));
            f.put("set", Nv115.sv(settingsJson()));
            return true;
        } catch (Throwable t) { return false; }
    }

    // ================================================================== (3) rename: claim first
    public static void saveName(final EditText et, final Dialog d, final Runnable run) {
        try {
            final String n = et.getText().toString().trim();
            if (!NvName.valid(n)) return;
            // 1.22 vc30: no usernames; a typed name is locked, blocked names refused (dialog no longer shown anyway)
            if (Nv122Id.hasName() || Nv122Id.check(n) != null) { if (!Nv122Id.hasName()) et.setError(t(Nv122Id.check(n))); else { try { d.dismiss(); } catch (Throwable ignored) {} } return; }
            if (true) { NvName.set(n); try { d.dismiss(); } catch (Throwable ignored) {} if (run != null) run.run(); Nv114.SOC.execute(new Runnable() { public void run() { try { Nv112Friends.publish(NvCtx.ctx()); } catch (Throwable ignored) {} } }); return; }
            String cur = NvName.get();
            if (n.equals(cur) && prefs().getString("nv112_name_key", "").equals(Nv112Friends.key(n))) {
                try { d.dismiss(); } catch (Throwable ignored) {}
                if (run != null) run.run();
                return;
            }
            final Context c = et.getContext();
            et.setEnabled(false);
            try { Toast.makeText(c, t("nm116_check"), Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
            Nv114.SOC.execute(new Runnable() { public void run() {
                final int res = claim(n);
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    et.setEnabled(true);
                    if (res == 0) {
                        NvName.set(n);
                        try { d.dismiss(); } catch (Throwable ignored) {}
                        Toast.makeText(c, t("nm116_ok"), Toast.LENGTH_SHORT).show();
                        if (run != null) { try { run.run(); } catch (Throwable t) { Log.w(TAG, "116 name cb", t); } }
                        Nv114.SOC.execute(new Runnable() { public void run() { try { Nv112Friends.publish(NvCtx.ctx()); } catch (Throwable ignored) {} } });
                    } else if (res == 1) {
                        et.setError(t("nm116_taken"));
                        et.requestFocus();
                        Toast.makeText(c, t("nm116_taken"), Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(c, t("gl116_busy"), Toast.LENGTH_LONG).show();
                    }
                }});
            }});
        } catch (Throwable t) { Log.w(TAG, "116 save name", t); }
    }

    /** 0 = names/{lower} is (now) ours, 1 = taken by another account, -1 = server not reachable. */
    static int claim(String name) {
        try {
            String me = Nv112Friends.me();
            String k = Nv112Friends.key(name);
            String url = Nv112Friends.FS() + "/names/" + k;
            JSONObject r = Nv112Friends.call("GET", url, null);
            int code = Nv112Friends.code(r);
            if (code == 404) {
                JSONObject body = new JSONObject().put("fields", new JSONObject().put("uid", Nv112Friends.sv(me)));
                JSONObject cr = null;
                try { cr = Nv112Friends.call("POST", Nv112Friends.FS() + "/names?documentId=" + k, body); } catch (Nv112Friends.NotReady e) { if (e.code != 403) throw e; }
                if (cr == null || Nv112Friends.code(cr) >= 300) {
                    JSONObject again = Nv112Friends.call("GET", url, null);
                    String owner = Nv112Friends.fs(again, "uid");
                    if (owner == null || !owner.equals(me)) return owner == null ? -1 : 1;
                }
            } else if (code < 300) {
                String owner = Nv112Friends.fs(r, "uid");
                if (owner != null && !owner.equals(me)) return 1;
            } else return -1;
            String old = prefs().getString("nv112_name_key", null);
            if (old != null && !old.equals(k)) {
                try { Nv112Friends.call("DELETE", Nv112Friends.FS() + "/names/" + old, null); } catch (Throwable ignored) {}
            }
            prefs().edit().putString("nv112_name_key", k).apply();
            return 0;
        } catch (Throwable t) { Log.w(TAG, "116 claim " + t); return -1; }
    }

    // ================================================================== (12) Suara & Pemutaran locks
    static void lock(Context ctx, Map<String, Object> m) {
        want(ctx, m, "skipSilence", false);
        want(ctx, m, "skipSilenceInstant", false);
        want(ctx, m, "audioNormalization", true);
        want(ctx, m, "enableOffload", false);
        String ll = null;
        try { ll = NvPrefs.string(ctx, "loudnessLevel"); } catch (Throwable ignored) {}
        if (!"BALANCED".equals(ll)) m.put("loudnessLevel", "BALANCED");
        // no float reader in NvPrefs: written once (the row is gone, nobody can change it afterwards)
        if (!prefs().getBoolean("nv116_hd", false)) { m.put("historyDuration", Float.valueOf(3f)); prefs().edit().putBoolean("nv116_hd", true).apply(); }
    }

    static void want(Context ctx, Map<String, Object> m, String key, boolean v) {
        Boolean cur = null;
        try { cur = NvPrefs.bool(ctx, key); } catch (Throwable ignored) {}
        if (cur == null || cur.booleanValue() != v) m.put(key, Boolean.valueOf(v));
    }

    static final Set<String> HIDE_SEARCH = new HashSet<String>(Arrays.asList(
            "history_duration", "skip_silence", "skip_silence_instant", "skip_silence_instant_desc",
            "audio_normalization", "loudness", "loudness_level", "audio_offload", "hub_cat_backup", "hub_cat_links"));

    static boolean hideSearch(String route, String n) {
        if (route != null && (route.startsWith("settings/backup_restore") || route.startsWith("action:default_links"))) return true;
        return n != null && HIDE_SEARCH.contains(n);
    }

    // ================================================================== (7, 14) Cadangan, Impor & Tautan
    static volatile WeakReference<NavHostController> NAV = new WeakReference<NavHostController>(null);

    static void openBackup(Activity from) {
        try { from.finish(); } catch (Throwable ignored) {}
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
            try {
                NavHostController n = NAV.get();
                if (n == null) n = Nv110Lib.NAV.get();
                if (n != null) NavHostController.navigate$default(n, "settings/backup_restore", null, 6);
            } catch (Throwable t) { Log.w(TAG, "116 open backup", t); }
        }}, 120);
    }

    static void openLinks(Activity a) {
        Uri u = Uri.parse("package:" + a.getPackageName());
        try {
            if (Build.VERSION.SDK_INT >= 31) { a.startActivity(new Intent("android.settings.APP_OPEN_BY_DEFAULT_SETTINGS", u)); return; }
        } catch (Throwable ignored) {}
        try { a.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, u)); } catch (Throwable t) { Log.w(TAG, "116 links", t); }
    }

    static void linksInfo(final Activity a) {
        try {
            new AlertDialog.Builder(a).setTitle(t("ci116_info")).setMessage(t("ci116_info_d"))
                    .setPositiveButton(t("ci116_ok"), null)
                    .setNeutralButton(t("ci116_links"), new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int w) { openLinks(a); }
                    }).show();
        } catch (Throwable t) { Log.w(TAG, "116 info", t); }
    }

    // ================================================================== (6) .backup extras
    static final String[] PREF_FILES = {NvCtx.PREFS, "nv_sound", "novarion_v5_neg", "novarion_v5_search"};
    /** Account / identity / login keys stay out of the backup (the Google account restores those). */
    static final String[] DENY = {"nv113_g", "nv113_code", "nv113_sup", "nv112_name_key", "nv115_", "nv116_", "ks_", "user_name", "nv122_nid", "nv122_nla", "nv122_first",
            "crash_log", "uid", "idt", "rt", "exp", "user_id", "reg_user", "restore_", "rules104", "created_", "dev_created_"};

    static boolean denied(String k) {
        for (String d : DENY) if (k.equals(d) || k.startsWith(d)) return true;
        return false;
    }

    /** Called right after Metrolist opens the ZipOutputStream (our entries go first). Never throws. */
    public static void backupExtras(Context c, ZipOutputStream z) {
        try {
            JSONObject all = new JSONObject();
            for (String file : PREF_FILES) {
                Map<String, ?> m = c.getSharedPreferences(file, 0).getAll();
                JSONObject o = new JSONObject();
                for (Map.Entry<String, ?> e : m.entrySet()) {
                    String k = e.getKey(); Object v = e.getValue();
                    if (k == null || v == null || (file.equals(NvCtx.PREFS) && denied(k))) continue;
                    JSONObject x = new JSONObject();
                    if (v instanceof Boolean) x.put("t", "b"); else if (v instanceof Integer) x.put("t", "i"); else if (v instanceof Long) x.put("t", "l");
                    else if (v instanceof Float) x.put("t", "f"); else if (v instanceof String) x.put("t", "s");
                    else if (v instanceof Set) { x.put("t", "ss"); x.put("v", new JSONArray(new ArrayList<Object>((Set<?>) v))); o.put(k, x); continue; }
                    else continue;
                    x.put("v", v);
                    o.put(k, x);
                }
                all.put(file, o);
            }
            z.putNextEntry(new ZipEntry("novarion/prefs.json"));
            z.write(all.toString().getBytes("UTF-8"));
            z.closeEntry();
            try { SQLiteDatabase db = Nv113Chat.db(); db.rawQuery("PRAGMA wal_checkpoint(FULL)", null).close(); } catch (Throwable ignored) {}
            putFile(z, c.getDatabasePath("nv113chat.db"), "novarion/nv113chat.db");
            putFile(z, NvBg.file(c), "novarion/nv_bg.jpg");
            Log.i(TAG, "116 backup extras ok");
        } catch (Throwable t) { Log.w(TAG, "116 backup extras", t); }
    }

    static void putFile(ZipOutputStream z, File f, String name) throws Exception {
        if (f == null || !f.isFile()) return;
        z.putNextEntry(new ZipEntry(name));
        InputStream in = new FileInputStream(f);
        try { byte[] b = new byte[16384]; int n; while ((n = in.read(b)) > 0) z.write(b, 0, n); } finally { in.close(); }
        z.closeEntry();
    }

    /** First in BackupRestoreViewModel.restore: reads only our leading entries, then Metrolist restores the rest. */
    public static void restoreExtras(Context c, Uri uri) {
        ZipInputStream zin = null;
        try {
            InputStream in = c.getContentResolver().openInputStream(uri);
            if (in == null) return;
            zin = new ZipInputStream(in);
            ZipEntry e;
            while ((e = zin.getNextEntry()) != null) {
                String n = e.getName();
                if (!n.startsWith("novarion/")) break; // ours are written first
                byte[] data = readAll(zin);
                if (n.equals("novarion/prefs.json")) restorePrefs(c, new JSONObject(new String(data, "UTF-8")));
                else if (n.equals("novarion/nv113chat.db")) {
                    synchronized (Nv113Chat.class) {
                        try { if (Nv113Chat.DB != null) Nv113Chat.DB.close(); } catch (Throwable ignored) {}
                        Nv113Chat.DB = null;
                        File f = c.getDatabasePath("nv113chat.db");
                        writeFile(f, data);
                        new File(f.getPath() + "-wal").delete();
                        new File(f.getPath() + "-shm").delete();
                    }
                } else if (n.equals("novarion/nv_bg.jpg")) writeFile(NvBg.file(c), data);
            }
            Log.i(TAG, "116 restore extras ok");
        } catch (Throwable t) { Log.w(TAG, "116 restore extras", t); }
        finally { if (zin != null) try { zin.close(); } catch (Throwable ignored) {} }
    }

    static void restorePrefs(Context c, JSONObject all) throws Exception {
        Iterator<String> fi = all.keys();
        while (fi.hasNext()) {
            String file = fi.next();
            boolean main = file.equals(NvCtx.PREFS);
            if (!main && !Arrays.asList(PREF_FILES).contains(file)) continue;
            JSONObject o = all.getJSONObject(file);
            SharedPreferences.Editor ed = c.getSharedPreferences(file, 0).edit();
            if (!main) ed.clear();
            Iterator<String> ki = o.keys();
            while (ki.hasNext()) {
                String k = ki.next();
                if (main && denied(k)) continue;
                JSONObject x = o.getJSONObject(k);
                String ty = x.optString("t");
                if ("b".equals(ty)) ed.putBoolean(k, x.optBoolean("v"));
                else if ("i".equals(ty)) ed.putInt(k, x.optInt("v"));
                else if ("l".equals(ty)) ed.putLong(k, x.optLong("v"));
                else if ("f".equals(ty)) ed.putFloat(k, (float) x.optDouble("v"));
                // 253: cadangan lama tidak boleh menimpa/menyusutkan artis disukai yang
                // sekarang ada — union, tidak pernah berkurang karena restore.
                else if ("s".equals(ty) && main && Nv114Artists.KEY.equals(k))
                    ed.putString(k, Nv114Artists.unionJson(
                            c.getSharedPreferences(file, 0).getString(k, "[]"), x.optString("v")));
                else if ("s".equals(ty)) ed.putString(k, x.optString("v"));
                else if ("ss".equals(ty)) {
                    JSONArray a = x.optJSONArray("v"); Set<String> s = new HashSet<String>();
                    if (a != null) for (int i = 0; i < a.length(); i++) s.add(a.optString(i));
                    ed.putStringSet(k, s);
                }
            }
            ed.commit();
        }
    }

    static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[16384]; int n;
        while ((n = in.read(b)) > 0) o.write(b, 0, n);
        return o.toByteArray();
    }

    static void writeFile(File f, byte[] data) throws Exception {
        File tmp = new File(f.getPath() + ".nv116");
        OutputStream o = new FileOutputStream(tmp);
        try { o.write(data); } finally { o.close(); }
        if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f); }
    }

    // ================================================================== (15, 16) links
    static final class Link { String kind, id, url; Link(String k, String i, String u) { kind = k; id = i; url = u; } }

    static final Pattern URL = Pattern.compile("(https?://\\S+|spotify:\\S+)");
    static final Pattern YT_V = Pattern.compile("[?&]v=([A-Za-z0-9_-]{11})");
    static final Pattern YT_PATH = Pattern.compile("(?:youtu\\.be/|/embed/|/shorts/|/live/|/v/)([A-Za-z0-9_-]{11})");
    static final Pattern SP_TRACK = Pattern.compile("(?:open\\.spotify\\.com/(?:intl-[a-z]{2}/)?track/|spotify:track:)([A-Za-z0-9]{22})");
    static final Pattern DZ_TRACK = Pattern.compile("deezer\\.com/(?:[a-z]{2}(?:-[a-z]{2})?/)?track/(\\d+)");
    static final Pattern AM_SONG = Pattern.compile("music\\.apple\\.com/.*?(?:[?&]i=(\\d+)|/song/[^/?]*/(\\d+))");

    /** kind: yt (exact video id), sp / dz / am (track id), list (playlist/album -> import flow), short (needs resolving). */
    static Link classify(String u) {
        if (u == null) return null;
        String l = u.toLowerCase(Locale.ROOT);
        Matcher m;
        if (l.contains("youtube.com/") || l.contains("youtu.be/") || l.contains("youtube-nocookie.com/")) {
            m = YT_V.matcher(u); if (m.find()) return new Link("yt", m.group(1), u);
            m = YT_PATH.matcher(u); if (m.find()) return new Link("yt", m.group(1), u);
            return new Link("list", null, u);
        }
        m = SP_TRACK.matcher(u); if (m.find()) return new Link("sp", m.group(1), u);
        m = DZ_TRACK.matcher(u); if (m.find()) return new Link("dz", m.group(1), u);
        m = AM_SONG.matcher(u); if (m.find()) return new Link("am", m.group(1) != null ? m.group(1) : m.group(2), u);
        if (l.contains("spotify.link/") || l.contains("link.deezer.com/") || l.contains("deezer.page.link/") || l.contains("dzr.page.link/"))
            return new Link("short", null, u);
        if (l.contains("spotify.com/") || l.startsWith("spotify:") || l.contains("deezer.com/") || l.contains("music.apple.com/"))
            return new Link("list", null, u);
        return null;
    }

    /** Follows redirects of short links (spotify.link, link.deezer.com, deezer.page.link). */
    static String expand(String u) {
        String cur = u;
        for (int i = 0; i < 6; i++) {
            HttpURLConnection h = null;
            try {
                h = (HttpURLConnection) new URL(cur).openConnection();
                h.setInstanceFollowRedirects(false);
                h.setConnectTimeout(8000); h.setReadTimeout(8000);
                h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) NovarioN");
                int c = h.getResponseCode();
                String loc = h.getHeaderField("Location");
                if (c / 100 == 3 && loc != null) { cur = new URL(new URL(cur), loc).toString(); continue; }
                if (c / 100 == 2) {
                    String body = new String(readAll(h.getInputStream()), "UTF-8");
                    Matcher m = Pattern.compile("https?://(?:open\\.spotify\\.com|www\\.deezer\\.com|deezer\\.com)/[A-Za-z0-9/_?=&.-]+").matcher(body);
                    if (m.find() && classify(m.group()) != null && !"short".equals(classify(m.group()).kind)) return m.group();
                }
                return cur;
            } catch (Throwable t) { return cur; }
            finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
        }
        return cur;
    }

    static JSONObject json(String url) {
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(url).openConnection();
            h.setConnectTimeout(8000); h.setReadTimeout(10000);
            h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) NovarioN");
            if (h.getResponseCode() != 200) return null;
            return new JSONObject(new String(readAll(h.getInputStream()), "UTF-8"));
        } catch (Throwable t) { return null; }
        finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
    }

    static String html(String url) {
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(url).openConnection();
            h.setConnectTimeout(8000); h.setReadTimeout(10000);
            h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) NovarioN");
            if (h.getResponseCode() != 200) return null;
            return new String(readAll(h.getInputStream()), "UTF-8");
        } catch (Throwable t) { return null; }
        finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
    }

    static String meta(String page, String prop) {
        if (page == null) return null;
        Matcher m = Pattern.compile("<meta[^>]+(?:property|name)=\"" + Pattern.quote(prop) + "\"[^>]+content=\"([^\"]*)\"").matcher(page);
        return m.find() ? unesc(m.group(1)) : null;
    }

    static String unesc(String s) {
        return s == null ? null : s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&#x27;", "'").replace("&lt;", "<").replace("&gt;", ">");
    }

    static String norm(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("\\(.*?\\)|\\[.*?\\]", " ").replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    /** Best YouTube Music song for title + artist (title match preferred over the first result). */
    static NvYtm.Item match(String title, String artist) throws Exception {
        if (title == null || title.trim().length() == 0) return null;
        List<NvYtm.Item> r = NvYtm.searchSongs((artist == null ? "" : artist + " ") + title);
        if (r == null || r.isEmpty()) return null;
        String nt = norm(title), na = norm(artist);
        for (NvYtm.Item it : r) {
            String it1 = norm(it.title), ia = norm(it.artistName != null ? it.artistName : it.subtitle);
            if (it1.equals(nt) && (na.length() == 0 || ia.contains(na) || na.contains(ia))) return it;
        }
        for (NvYtm.Item it : r) { if (norm(it.title).equals(nt)) return it; }
        return r.get(0);
    }

    /** Exact item for a song link (background thread). */
    static NvYtm.Item resolve(Link k) {
        try {
            if ("short".equals(k.kind)) { Link x = classify(expand(k.url)); if (x == null || "short".equals(x.kind) || "list".equals(x.kind)) return null; k = x; }
            if ("yt".equals(k.kind)) {
                NvYtm.Item it = new NvYtm.Item();
                it.kind = "song"; it.id = k.id;
                JSONObject o = json("https://www.youtube.com/oembed?format=json&url=" + URLEncoder.encode("https://www.youtube.com/watch?v=" + k.id, "UTF-8"));
                it.title = o != null ? o.optString("title", k.id) : k.id;
                String au = o != null ? o.optString("author_name", null) : null;
                if (au != null && au.endsWith(" - Topic")) au = au.substring(0, au.length() - 8);
                it.artistName = au;
                it.thumb = "https://i.ytimg.com/vi/" + k.id + "/hqdefault.jpg";
                return it;
            }
            if ("dz".equals(k.kind)) {
                JSONObject o = json("https://api.deezer.com/track/" + k.id);
                if (o == null || o.has("error")) return null;
                JSONObject ar = o.optJSONObject("artist");
                return match(o.optString("title"), ar == null ? null : ar.optString("name"));
            }
            if ("am".equals(k.kind)) {
                JSONObject o = json("https://itunes.apple.com/lookup?id=" + k.id);
                JSONArray a = o == null ? null : o.optJSONArray("results");
                JSONObject s = a != null && a.length() > 0 ? a.optJSONObject(0) : null;
                if (s == null) return null;
                return match(s.optString("trackName"), s.optString("artistName"));
            }
            if ("sp".equals(k.kind)) {
                String page = html("https://open.spotify.com/track/" + k.id);
                String title = meta(page, "og:title");
                String desc = meta(page, "og:description"); // "Artist · Album · Song · 2024"
                String artist = desc != null && desc.contains(" · ") ? desc.substring(0, desc.indexOf(" · ")) : null;
                if (title == null) {
                    JSONObject o = json("https://open.spotify.com/oembed?url=" + URLEncoder.encode("https://open.spotify.com/track/" + k.id, "UTF-8"));
                    title = o == null ? null : o.optString("title", null);
                }
                return match(title, artist);
            }
        } catch (Throwable t) { Log.w(TAG, "116 resolve " + k.kind, t); }
        return null;
    }

    /** First in MainActivity.handleDeepLinkIntent. true = handled here. */
    public static boolean deepLink(final Activity a, Intent i, NavHostController nav) {
        try {
            if (nav != null) NAV = new WeakReference<NavHostController>(nav);
            Uri d = i == null ? null : i.getData();
            if (d == null || d.getHost() == null) return false;
            if (Nv120List.openLink(a, d)) { i.setData(null); return true; } // 1.20: shared list / shortcut links
            String host = d.getHost().toLowerCase(Locale.ROOT);
            final String url = d.toString();
            if (host.endsWith("youtube-nocookie.com")) {
                Link k = classify(url);
                if (k != null && "yt".equals(k.kind)) i.setData(Uri.parse("https://music.youtube.com/watch?v=" + k.id));
                return false; // Metrolist plays it
            }
            if (!(host.endsWith("spotify.com") || host.equals("spotify.link") || host.endsWith("deezer.com") || host.equals("deezer.page.link")
                    || host.equals("music.apple.com"))) return false;
            final Link k = classify(url);
            if (k == null) return false;
            if ("list".equals(k.kind)) { NvUtil.MAIN.postDelayed(new Runnable() { public void run() { importList(a, url); } }, 400); return true; }
            Toast.makeText(a, t("imp116_read"), Toast.LENGTH_SHORT).show();
            Nv114.SOC.execute(new Runnable() { public void run() {
                Link x = k;
                if ("short".equals(x.kind)) {
                    final String full = expand(x.url);
                    final Link y = classify(full);
                    if (y != null && "list".equals(y.kind)) { NvUtil.MAIN.post(new Runnable() { public void run() { importList(a, full); } }); return; }
                    if (y == null || "short".equals(y.kind)) { NvUtil.toast(t("imp116_none")); return; }
                    x = y;
                }
                NvYtm.Item it = resolve(x);
                if (it == null) { NvUtil.toast(t("imp116_none")); return; }
                List<NvYtm.Item> l = new ArrayList<NvYtm.Item>(); l.add(it);
                NvUtil.toast(Nv105T.f("lk116_playing", it.title));
                NvUtil.play(l, 0, it.title);
            }});
            return true;
        } catch (Throwable t) { Log.w(TAG, "116 deep link", t); return false; }
    }

    /** Playlist / album link -> the Impor flow (Spotify / Apple via Metrolist's importer, Deezer via NvImport). */
    static void importList(Activity a, String url) {
        try {
            NvImport.Src s = NvImport.detect(url);
            if (s == NvImport.Src.DEEZER || ((s == NvImport.Src.SPOTIFY || s == NvImport.Src.APPLE) && NvImport.vm() != null)) {
                NvImport.start(a, new Dialog(a), url, null);
                return;
            }
            ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("NovarioN", url));
            NvImport.show();
            Toast.makeText(a, t("lk116_copy"), Toast.LENGTH_LONG).show();
        } catch (Throwable t) { Log.w(TAG, "116 import list", t); }
    }

    /** (16) First in NvImport.start. true = handled: song links (and the other lines) become exact songs. */
    public static boolean importStart(final Activity a, Dialog dlg, String link, String list) {
        try {
            final List<Object> work = new ArrayList<Object>(); // Link or String[]{artist,title}
            boolean anySong = false;
            String all = (link == null ? "" : link) + "\n" + (list == null ? "" : list);
            Link lf = classify(NvImport.firstUrl(link));
            if (lf != null && "list".equals(lf.kind)) return false; // playlist/album link in the link field: old flow
            for (String line : all.split("\\r?\\n")) {
                String ln = line.trim();
                if (ln.length() == 0) continue;
                Matcher m = URL.matcher(ln);
                if (m.find()) {
                    Link k = classify(m.group(1));
                    if (k == null || "list".equals(k.kind)) continue;
                    work.add(k); anySong = true;
                } else {
                    String[] at = NvImport.artistTitle(ln);
                    if (at != null) work.add(at);
                }
            }
            if (!anySong) return false;
            try { dlg.dismiss(); } catch (Throwable ignored) {}
            Toast.makeText(a, t("imp116_read"), Toast.LENGTH_SHORT).show();
            Nv114.SOC.execute(new Runnable() { public void run() {
                final List<NvYtm.Item> out = new ArrayList<NvYtm.Item>();
                Set<String> seen = new HashSet<String>();
                for (Object o : work) {
                    NvYtm.Item it = null;
                    try {
                        if (o instanceof Link) it = resolve((Link) o);
                        else { String[] at = (String[]) o; it = match(NvImport.clean(at[1]), NvImport.clean(at[0])); }
                    } catch (Throwable t) { Log.w(TAG, "116 import item", t); }
                    if (it != null && it.id != null && seen.add(it.id)) out.add(it);
                }
                NvUtil.MAIN.post(new Runnable() { public void run() { importResult(a, out); } });
            }});
            return true;
        } catch (Throwable t) { Log.w(TAG, "116 import", t); return false; }
    }

    static void importResult(final Activity a, final List<NvYtm.Item> items) {
        if (items.isEmpty()) { Toast.makeText(a, t("imp116_none"), Toast.LENGTH_LONG).show(); return; }
        try { if (Nv144FxDlg.importResult(a, items)) return; } catch (Throwable ignored) {}   // 1.07 vc44 (worker fix): themed sheet; old dialog = fallback
        try {
            float dn = a.getResources().getDisplayMetrics().density;
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            int p = Math.round(20 * dn);
            col.setPadding(p, Math.round(8 * dn), p, 0);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < items.size() && i < 12; i++) {
                NvYtm.Item it = items.get(i);
                sb.append(i + 1).append(". ").append(it.title);
                if (it.artistName != null && it.artistName.length() > 0) sb.append(" — ").append(it.artistName);
                sb.append('\n');
            }
            if (items.size() > 12) sb.append("…\n");
            TextView tv = new TextView(a); tv.setText(sb.toString().trim()); tv.setTextSize(14f);
            col.addView(tv);
            final EditText name = new EditText(a);
            name.setHint(t("imp116_name"));
            name.setSingleLine(true);
            name.setText(items.size() == 1 ? items.get(0).title : Nv105T.t("tx152_imp") + " " + new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date()));
            col.addView(name);
            // 1.19 (task 3): also "Simpan ke Favorit" -> likes the songs (shown in Favorit & Lagu)
            android.widget.Button fav = new android.widget.Button(a);
            fav.setText(Nv105T.t("imp119_fav")); fav.setAllCaps(false);
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            flp.topMargin = Math.round(10 * dn);
            col.addView(fav, flp);
            final AlertDialog[] dlg = new AlertDialog[1];
            fav.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) {
                try { if (dlg[0] != null) dlg[0].dismiss(); } catch (Throwable ignored) {}
                Nv119.likeAll(a, items);
            }});
            dlg[0] = new AlertDialog.Builder(a).setTitle(Nv105T.f("imp116_found", items.size())).setView(col)
                    .setPositiveButton(t("imp116_save"), new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int w) {
                            // 1.20 task 1: picker — "Buat playlist baru" (name) or one of the existing playlists
                            List<MediaMetadata> mds = new ArrayList<MediaMetadata>();
                            for (NvYtm.Item it : items) mds.add(Nv120.md(it));
                            String nm = name.getText().toString().trim();
                            Nv120Pl.pickTarget(a, nm.length() == 0 ? Nv105T.t("tx152_imp") : nm, mds);
                        }
                    })
                    .setNeutralButton(t("imp116_play"), new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int w) { NvUtil.play(items, 0, name.getText().toString()); }
                    })
                    .setNegativeButton(t("gl116_cancel"), null).create();
            dlg[0].show();
        } catch (Throwable t) { Log.w(TAG, "116 import dialog", t); }
    }

    static void savePlaylist(final Activity a, String nm, final List<NvYtm.Item> items) {
        final String name = nm.length() == 0 ? Nv105T.t("tx152_imp") : nm;
        final MusicDatabase db = a instanceof MainActivity ? ((MainActivity) a).database : null;
        if (db == null) { NvUtil.toast(NvText.t("imp_fail")); return; }
        Nv114.SOC.execute(new Runnable() { public void run() {
            try {
                PlaylistEntity pl = new PlaylistEntity(null, name, null, null, null, false, null, null, null, null, null, null, 0xFFD);
                db.insert(pl);
                Function1 same = new Function1() { public Object invoke(Object o) { return o; } };
                int pos = 0;
                for (NvYtm.Item it : items) {
                    List<MediaMetadata.Artist> ar = new ArrayList<MediaMetadata.Artist>();
                    if (it.artistName != null) ar.add(new MediaMetadata.Artist(it.artistId, it.artistName));
                    MediaMetadata.Album al = it.albumId == null ? null : new MediaMetadata.Album(it.albumId, it.albumName == null ? "" : it.albumName);
                    MediaMetadata md = new MediaMetadata(it.id, it.title == null ? it.id : it.title, ar, it.duration > 0 ? it.duration : -1, it.thumb, al,
                            (String) null, (String) null, false, (String) null, (String) null, (String) null, false, (String) null);
                    try { db.insert(md, same); } catch (Throwable t) { Log.w(TAG, "116 song insert", t); }
                    db.insert(new PlaylistSongMap(0, pl.id, it.id, pos++, null));
                }
                NvUtil.toast(Nv105T.f("imp116_saved", name, items.size()));
            } catch (Throwable t) { Log.w(TAG, "116 save playlist", t); NvUtil.toast(NvText.t("imp_fail")); }
        }});
    }
}
