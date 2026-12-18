package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** 258 — login Google/YouTube di WebView dalam aplikasi (foto Nova 2026-12-16 16:03:
 *  accounts.google.com "browser tidak mendukung JavaScript" di browser EKSTERNAL).
 *  Root cause: Nv113Glink.begin membuka halaman worker (Firebase/OAuth, butuh JS)
 *  lewat ACTION_VIEW ke browser default HP; kalau JavaScript browser itu mati /
 *  browsernya bukan Chrome, Google menolak login dan tautkan Google gagal total,
 *  padahal tidak ada hubungannya dengan akun/server. Perbaikan: semua jalur login
 *  (tautkan Google, YouTube, YT Music LoginScreen) memakai WebView in-app yang
 *  dikonfigurasi di sini — JavaScript + DOM storage + cookie pihak ketiga aktif,
 *  user-agent tanpa penanda "; wv"/"Version/4.0" (penanda WebView yang ditolak
 *  Google sebagai embedded browser), popup OAuth dimuat di WebView yang sama,
 *  dan skema non-http (novarion://glink) dicegat di dalam aplikasi — tidak pernah
 *  dilempar ke browser eksternal. Kelas + method public: dipanggil juga dari
 *  smali LoginScreen (paket lain) lewat patch258_login.py.
 *
 *  272 — layar putih stuck "Tautkan ke Google" (1.17 sesudah uninstall, header
 *  hitam Tutup + body putih kosong): worker /cb menjawab 302 ke
 *  intent://glink?t=…#Intent;scheme=novarion;package=com.NovarioN.app;end.
 *  Di browser eksternal Chrome menerjemahkannya jadi intent aplikasi; di
 *  WebView tidak ada yang menerjemahkan dan intercept lama hanya mengenal
 *  "novarion://glink" — skema "intent" diblokir diam-diam, token hilang,
 *  halaman sesudah form_post Google tertinggal putih selamanya (tidak ada
 *  onReceivedError/timeout/retry). Sekarang intent balik yang sah
 *  diterjemahkan (Nv272LoginPure, scheme+package wajib cocok), dan setiap
 *  kegagalan muat (error jaringan/SSL/renderer mati/timeout 45 dtk) tampil
 *  sebagai pesan jujur + Coba lagi/Tutup — tidak pernah putih diam.
 *  Keamanan tidak dilonggarkan: SSL tetap dibatalkan (tidak pernah proceed),
 *  skema asing tetap diblokir, fallback_url intent tidak pernah dibuka.
 *
 *  277 — tes 1.18: masih putih, pesan 272 tampil "net::ERR_CONNECTION_ABORTED".
 *  Itu error transport Chromium -103 (koneksi putus, ACK tidak diterima),
 *  bukan intercept: shouldInterceptRequest di sini selalu return null (tidak
 *  pernah mengembalikan WebResourceResponse kosong untuk main frame; dicek
 *  juga di smali hasil build), worker hidup menjawab 302 ke Google, dan
 *  penolakan UA/cookie/mixed-content tampil sebagai halaman HTTP/SSL, bukan
 *  -103. Cacat kode yang membuat satu abort transien jadi stuck: tidak ada
 *  retry otomatis, error prefetch/non-http ikut jadi layar error, overlay
 *  error tidak dibersihkan navigasi sukses berikutnya, dan popup
 *  about:blank diteruskan ke WebView utama (menimpa halaman Google).
 *  Sekarang: abort transien main-frame diulang otomatis maks 2x dari awal
 *  (state s sama, nonce worker baru — sah), prefetch/non-http diabaikan,
 *  overlay dibersihkan navigasi http baru, popup hanya meneruskan
 *  http/https, dan intercept tidak menyentuh request http/https main frame
 *  sama sekali. SSL/skema asing/token-log tetap seperti 272.
 *
 *  286 — tes 1.22 Nova: masih nyangkut layar putih. Akar terbukti kode:
 *  jalur Custom Tab 284 TIDAK PERNAH terpicu. openCustomTab/
 *  customTabAvailable menggerbangi startActivity dengan resolveActivity(),
 *  padahal targetSdk 36 + package visibility Android 11+: paket lain yang
 *  tidak dideklarasikan di <queries> manifest (isinya hanya speech, panel
 *  audio, gearhead — dicek work/AndroidManifest.xml) tidak terlihat oleh
 *  query, jadi resolveActivity selalu null walau Chrome terpasang, dan
 *  login selalu jatuh ke WebView cadangan. Tombol "Buka di Chrome" di
 *  overlay pun tidak pernah tampil (gerbang yang sama). Dispatch
 *  startActivity sendiri TIDAK difilter visibility — sekarang tiap paket
 *  browser dicoba langsung, ActivityNotFound = lanjut paket berikut.
 *  Cadangan WebView juga diperbaiki: halaman selesai-tapi-kosong (putih)
 *  kini terdeteksi (Nv272LoginPure.pageState) -> overlay pesan + Coba
 *  lagi + Buka di browser; lapisan Memuat tidak turun sebelum ada teks
 *  nyata, jadi tidak ada lagi putih diam. SSL/state/skema tetap utuh. */
public final class Nv258LoginWeb {
    private Nv258LoginWeb() {}

    static final String TAG = "NvLogin258";
    // 283: 45 dtk terlalu lama menatap putih (video Nova 07:33) — 20 dtk
    // tanpa selesai = tampilkan Coba lagi (halaman tetap jalan di belakang,
    // overlay hilang sendiri kalau akhirnya selesai).
    static final long LOAD_TIMEOUT_MS = 20000;

    static {
        Nv105T.p("login258_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
        Nv105T.p("login283_loading", "Loading the Google sign-in page…", "Memuat halaman login Google…", "Chargement de la page de connexion Google…", "A Google bejelentkezési oldal betöltése…", "Google ログインのページを読み込んでいます…", "正在載入 Google 登入頁面…");
        Nv105T.p("login272_retry", "Try again", "Coba lagi", "Réessayer", "Újra", "再試行", "再試一次");
        Nv105T.p("login284_chrome", "Open in Chrome", "Buka di Chrome", "Ouvrir dans Chrome", "Megnyitás Chrome-ban", "Chrome で開く", "在 Chrome 開啟");
        Nv105T.p("login286_browser", "Open in browser", "Buka di browser", "Ouvrir dans le navigateur", "Megnyitás böngészőben", "ブラウザで開く", "在瀏覽器開啟");
        Nv105T.p("login286_opened", "Sign-in opened in your browser — pick your Google account, then you'll return to NovarioN automatically.",
                "Login dibuka di browser — pilih akun Google, lalu kamu kembali ke NovarioN otomatis.",
                "Connexion ouverte dans le navigateur — choisis ton compte Google, tu reviendras ensuite automatiquement dans NovarioN.",
                "A bejelentkezés megnyílt a böngészőben — válaszd ki a Google-fiókodat, utána automatikusan visszatérsz a NovarioN-ba.",
                "ブラウザでログインを開きました — Google アカウントを選ぶと自動で NovarioN に戻ります。",
                "已在瀏覽器開啟登入 — 選擇 Google 帳戶後會自動回到 NovarioN。");
        Nv105T.p("login286_nobrowser", "No browser could be opened on this phone. Try again, or install Chrome and retry.",
                "Tidak ada browser yang bisa dibuka di HP ini. Coba lagi, atau pasang Chrome lalu ulangi.",
                "Aucun navigateur n'a pu être ouvert sur ce téléphone. Réessaie, ou installe Chrome puis recommence.",
                "Egyetlen böngészőt sem sikerült megnyitni ezen a telefonon. Próbáld újra, vagy telepítsd a Chrome-ot.",
                "このスマホではブラウザを開けませんでした。再試行するか、Chrome を入れてからやり直してください。",
                "這支手機無法開啟任何瀏覽器。請再試一次,或安裝 Chrome 後重試。");
        Nv105T.p("login272_err", "The Google sign-in page failed to load (%s). Check your connection, then try again — sign-in restarts from the beginning.",
                "Halaman login Google gagal dimuat (%s). Periksa koneksimu, lalu coba lagi — login diulang dari awal.",
                "La page de connexion Google n'a pas pu se charger (%s). Vérifie ta connexion, puis réessaie — la connexion repart du début.",
                "A Google bejelentkezési oldal nem töltődött be (%s). Ellenőrizd a kapcsolatot, majd próbáld újra — a bejelentkezés elölről indul.",
                "Google ログインのページを読み込めませんでした (%s)。接続を確認して再試行してください — ログインは最初からやり直しになります。",
                "Google 登入頁面載入失敗 (%s)。請檢查連線後再試 — 登入會從頭重新開始。");
        Nv105T.p("login272_timeout", "The Google sign-in page is taking too long to load. Check your connection, then try again — sign-in restarts from the beginning.",
                "Halaman login Google terlalu lama dimuat. Periksa koneksimu, lalu coba lagi — login diulang dari awal.",
                "La page de connexion Google met trop de temps à se charger. Vérifie ta connexion, puis réessaie — la connexion repart du début.",
                "A Google bejelentkezési oldal túl lassan töltődik. Ellenőrizd a kapcsolatot, majd próbáld újra — a bejelentkezés elölről indul.",
                "Google ログインのページの読み込みに時間がかかりすぎています。接続を確認して再試行してください — ログインは最初からやり直しになります。",
                "Google 登入頁面載入太久。請檢查連線後再試 — 登入會從頭重新開始。");
        Nv105T.p("login272_ssl", "The connection to Google could not be verified (certificate error), so sign-in was stopped for your safety. Check your connection and device date/time, then try again.",
                "Koneksi ke Google tidak bisa diverifikasi (error sertifikat), jadi login dihentikan demi keamananmu. Periksa koneksi dan tanggal/jam HP, lalu coba lagi.",
                "La connexion à Google n'a pas pu être vérifiée (erreur de certificat), la connexion a donc été arrêtée pour ta sécurité. Vérifie ta connexion et la date/heure de l'appareil, puis réessaie.",
                "A Google-kapcsolatot nem sikerült ellenőrizni (tanúsítványhiba), ezért a bejelentkezés biztonsági okból leállt. Ellenőrizd a kapcsolatot és a készülék dátumát/idejét, majd próbáld újra.",
                "Google への接続を検証できませんでした (証明書エラー) ので、安全のためログインを停止しました。接続と端末の日時を確認して再試行してください。",
                "無法驗證與 Google 的連線 (憑證錯誤),為安全起見已停止登入。請檢查連線與裝置日期/時間後再試。");
    }

    /** Dipanggil saat WebView menavigasi ke URL balik (mis. novarion://glink?t=…&s=…). */
    public interface Cb { void onReturn(Uri u); }

    // 284 — foto Nova 2026-12-17 07:55: 1.20 login Google stuck di halaman
    // Google sendiri "Memproses permintaan Anda…" (spinner biru, tidak maju).
    // Itu halaman interstitial accounts.google.com di WebView tertanam (UA
    // disamarkan): pemeriksaan sesi/cookie Google tidak pernah selesai di
    // sana, dan watchdog lama sudah mati karena onPageFinished halaman itu
    // sukses — stuck selamanya tanpa jalan keluar. Jalur yang benar untuk
    // OAuth Google adalah browser asli (Custom Tab Chrome): sesi Google +
    // JavaScript Chrome sungguhan, dan baliknya intent://glink dari worker
    // diterjemahkan Chrome jadi intent aplikasi (desain awal worker).
    // WebView tetap cadangan bila tidak ada browser Custom Tab, kini dengan
    // detektor stuck "Memproses…" + tombol Buka di Chrome di overlay error.
    static final String[] CT_PACKAGES = {
            "com.android.chrome", "com.chrome.beta", "com.chrome.dev", "com.chrome.canary",
            "com.brave.browser", "com.microsoft.emmx", "org.mozilla.firefox",
            "com.sec.android.app.sbrowser"};

    /** 286: TIDAK bisa dijawab jujur lewat query — package visibility
     *  Android 11+ (targetSdk 36, <queries> manifest tanpa browser) membuat
     *  resolveActivity/queryIntentActivities selalu kosong walau Chrome
     *  terpasang; itulah akar Custom Tab 284 tidak pernah terpicu di 1.22.
     *  Satu-satunya uji yang benar adalah mencoba startActivity-nya
     *  (dispatch tidak difilter visibility). Pemanggil lama yang memakai
     *  ini sebagai gerbang tampil kini selalu menampilkan tombolnya;
     *  kegagalan buka ditangani saat tombol diketuk. */
    public static boolean customTabAvailable(android.content.Context c) {
        return true;
    }

    /** Buka URL login di Custom Tab browser asli. true = terlaunch.
     *  286: tanpa gerbang resolveActivity (lihat di atas) — tiap paket
     *  dicoba langsung; tidak terpasang/nonaktif = ActivityNotFound,
     *  lanjut paket berikut. */
    public static boolean openCustomTab(Activity a, String url) {
        for (String p : CT_PACKAGES) {
            try {
                android.content.Intent i = new android.content.Intent(
                        android.content.Intent.ACTION_VIEW, Uri.parse(url));
                i.addCategory(android.content.Intent.CATEGORY_BROWSABLE);
                i.setPackage(p);
                android.os.Bundle extras = new android.os.Bundle();
                extras.putBinder("android.support.customtabs.extra.SESSION", null);
                i.putExtras(extras);
                i.putExtra("android.support.customtabs.extra.TOOLBAR_COLOR",
                        Color.parseColor("#0F0F0F"));
                i.putExtra("android.support.customtabs.extra.TITLE_VISIBILITY", 1);
                i.putExtra("android.support.customtabs.extra.ENABLE_INSTANT_APPS", false);
                a.startActivity(i);
                Log.i(TAG, "286 custom tab " + p);
                return true;
            } catch (Throwable t) { Log.w(TAG, "286 custom tab " + p + " " + t); }
        }
        return false;
    }

    /** 286: jalan keluar overlay error — Custom Tab dulu, terakhir browser
     *  sistem apa pun (ACTION_VIEW tanpa paket; dispatch-nya juga tidak
     *  difilter package visibility). true = ada browser terlaunch.
     *  Hanya untuk URL https login; baliknya tetap intent aplikasi worker
     *  yang divalidasi state-nya di Nv113Glink.process(). */
    public static boolean openInBrowser(Activity a, String url) {
        if (url == null || !url.startsWith("https://")) return false;
        if (openCustomTab(a, url)) return true;
        try {
            android.content.Intent i = new android.content.Intent(
                    android.content.Intent.ACTION_VIEW, Uri.parse(url));
            i.addCategory(android.content.Intent.CATEGORY_BROWSABLE);
            a.startActivity(i);
            Log.i(TAG, "286 system browser");
            return true;
        } catch (Throwable t) { Log.w(TAG, "286 system browser " + t); return false; }
    }

    /** Konfigurasi wajib WebView login: JS, DOM storage, cookie pihak ketiga, UA bersih. */
    public static void configure(WebView w) {
        try {
            WebSettings s = w.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setDatabaseEnabled(true);
            s.setJavaScriptCanOpenWindowsAutomatically(true);
            s.setSupportMultipleWindows(true);
            s.setLoadsImagesAutomatically(true);
            s.setCacheMode(WebSettings.LOAD_DEFAULT);
            s.setUseWideViewPort(true);
            s.setLoadWithOverviewMode(true);
            s.setTextZoom(100);
            s.setAllowFileAccess(false);
            s.setAllowContentAccess(false);
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
            try { s.setSafeBrowsingEnabled(true); } catch (Throwable ignored) {}
            // UA default WebView mengandung "; wv" + "Version/4.0" -> Google
            // menolaknya (embedded browser / halaman "JavaScript tidak aktif").
            // Buang kedua penanda itu saja; model HP + versi Android/Chrome asli tetap.
            String ua = s.getUserAgentString();
            if (ua != null) {
                String clean = ua.replace("; wv", "").replace("Version/4.0 ", "");
                if (!clean.equals(ua)) s.setUserAgentString(clean);
            }
            CookieManager cm = CookieManager.getInstance();
            cm.setAcceptCookie(true);
            cm.setAcceptThirdPartyCookies(w, true);
            // Popup OAuth (window.open) dimuat di WebView yang sama, bukan hilang /
            // membuka browser eksternal. WebChromeClient lama (mis. progress
            // LoginScreen YT Music) tetap diteruskan, tidak ditimpa diam-diam.
            final WebChromeClient prev = w.getWebChromeClient();
            w.setWebChromeClient(new WebChromeClient() {
                @Override public void onProgressChanged(WebView v, int p) {
                    if (prev != null) prev.onProgressChanged(v, p);
                }
                @Override public void onReceivedTitle(WebView v, String t) {
                    if (prev != null) prev.onReceivedTitle(v, t);
                }
                @Override public void onReceivedIcon(WebView v, android.graphics.Bitmap i) {
                    if (prev != null) prev.onReceivedIcon(v, i);
                }
                @Override public boolean onCreateWindow(WebView view, boolean isDialog,
                        boolean isUserGesture, Message resultMsg) {
                    try {
                        WebView child = new WebView(view.getContext());
                        configure(child);
                        child.setWebViewClient(new WebViewClient() {
                            // 272: hanya http/https yang diteruskan ke WebView utama.
                            // loadUrl tidak melewati shouldOverrideUrlLoading, jadi
                            // intent:// / skema asing dari popup tidak boleh lolos
                            // ke sana mentah-mentah (token balik hanya lewat
                            // intercept dialog utama).
                            boolean fwd(String u) {
                                if (u == null) return true;
                                // 277: hanya http/https. about:blank/data: dari
                                // window.open kosong tidak boleh dimuat ke utama:
                                // itu meng-abort halaman Google yang sedang jalan
                                // dan meninggalkannya putih. Popup tetap hidup,
                                // navigasi http berikutnya tetap diteruskan.
                                if (Nv272LoginPure.popupForward(u)) {
                                    view.loadUrl(u);
                                } else {
                                    Log.w(TAG, "popup not forwarded scheme " + Uri.parse(u).getScheme());
                                }
                                return true;
                            }
                            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                                return fwd(req == null || req.getUrl() == null ? null : req.getUrl().toString());
                            }
                            @Override public boolean shouldOverrideUrlLoading(WebView v, String u) {
                                return fwd(u);
                            }
                        });
                        WebView.WebViewTransport tr = (WebView.WebViewTransport) resultMsg.obj;
                        tr.setWebView(child);
                        resultMsg.sendToTarget();
                        return true;
                    } catch (Throwable t) { Log.w(TAG, "popup", t); return false; }
                }
            });
        } catch (Throwable t) { Log.w(TAG, "configure", t); }
    }

    /** true = URL sudah ditangani di dalam aplikasi (balik / skema asing diblokir).
     *  Boleh dipanggil dari thread mana pun (shouldInterceptRequest = background):
     *  dismiss + callback selalu di UI thread, sekali saja (done terkunci). */
    static boolean intercept(String url, String returnPrefix, final Dialog d, final Cb cb, final boolean[] done) {
        if (url == null) return false;
        String target = url;
        if (returnPrefix != null && !url.startsWith(returnPrefix)) {
            // 272: /cb worker balik lewat intent://glink?…#Intent;scheme=novarion;
            // package=com.NovarioN.app;end — terjemahkan hanya yang sah persis.
            String own = null;
            try { own = d.getContext().getPackageName(); } catch (Throwable ignored) {}
            String conv = Nv272LoginPure.intentReturn(url, returnPrefix, own);
            if (conv != null) target = conv;
        }
        if (returnPrefix != null && target.startsWith(returnPrefix)) {
            final String back = target;
            boolean first;
            synchronized (done) { first = !done[0]; done[0] = true; }
            if (first) {
                new Handler(Looper.getMainLooper()).post(new Runnable() { public void run() {
                    try { CookieManager.getInstance().flush(); } catch (Throwable ignored) {}
                    try { d.dismiss(); } catch (Throwable ignored) {}
                    if (cb != null) try { cb.onReturn(Uri.parse(back)); } catch (Throwable t) { Log.w(TAG, "onReturn", t); }
                }});
            }
            return true;
        }
        String scheme = Uri.parse(url).getScheme();
        if (scheme != null && !scheme.equals("http") && !scheme.equals("https")
                && !scheme.equals("about") && !scheme.equals("data")) {
            // intent:// asing, market://, novarion:// lain, dll: jangan pernah
            // keluar ke browser/aplikasi eksternal dari tengah login.
            // Hanya skema yang dicatat — URL balik membawa token, jangan di-log.
            Log.w(TAG, "blocked scheme " + scheme);
            return true;
        }
        return false;
    }

    /** Dialog login fullscreen in-app. returnPrefix (mis. "novarion://glink") dicegat
     *  dan diteruskan ke cb; http/https tetap di WebView ini. UI thread. */
    public static void show(final Activity a, String title, final String url,
            final String returnPrefix, final Cb cb) {
        final Dialog d = new Dialog(a, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen);
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        // 283: jendela Dialog tidak otomatis hardware-accelerated seperti
        // Activity — WebView di dalamnya bisa termuat tapi tidak terlukis
        // (putih permanen) di sebagian HP. Nyalakan eksplisit.
        try {
            d.getWindow().setFlags(android.view.WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                    android.view.WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
        } catch (Throwable ignored) {}
        final int dp = Math.max(1, Math.round(a.getResources().getDisplayMetrics().density));
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0F0F0F"));
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(16 * dp, 10 * dp, 8 * dp, 10 * dp);
        TextView tv = new TextView(a);
        tv.setText(title == null ? "Google" : title);
        tv.setTextColor(Color.WHITE); tv.setTextSize(17);
        tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        bar.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView close = new TextView(a);
        close.setText(Nv105T.t("login258_close"));
        close.setTextColor(Color.parseColor("#3EA6FF")); close.setTextSize(15);
        close.setPadding(12 * dp, 8 * dp, 12 * dp, 8 * dp);
        bar.addView(close);
        root.addView(bar);
        final ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        pb.setIndeterminate(true);
        root.addView(pb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 3 * dp));
        final FrameLayout box = new FrameLayout(a);
        root.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // 272: lapisan error jujur di atas WebView — gagal muat tidak lagi
        // tertinggal sebagai layar putih diam.
        final LinearLayout errBox = new LinearLayout(a);
        errBox.setOrientation(LinearLayout.VERTICAL);
        errBox.setGravity(Gravity.CENTER);
        errBox.setBackgroundColor(Color.parseColor("#0F0F0F"));
        errBox.setPadding(28 * dp, 28 * dp, 28 * dp, 28 * dp);
        errBox.setVisibility(View.GONE);
        final TextView errTv = new TextView(a);
        errTv.setTextColor(Color.WHITE); errTv.setTextSize(15);
        errTv.setGravity(Gravity.CENTER);
        errBox.addView(errTv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView retry = new TextView(a);
        retry.setText(Nv105T.t("login272_retry"));
        retry.setTextColor(Color.parseColor("#3EA6FF")); retry.setTextSize(16);
        retry.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        retry.setGravity(Gravity.CENTER);
        retry.setPadding(16 * dp, 14 * dp, 16 * dp, 14 * dp);
        errBox.addView(retry, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        // 284/286: jalan keluar dari WebView yang stuck — browser asli.
        final TextView chromeBtn = new TextView(a);
        chromeBtn.setText(Nv105T.t("login286_browser"));
        chromeBtn.setTextColor(Color.parseColor("#3EA6FF")); chromeBtn.setTextSize(16);
        chromeBtn.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        chromeBtn.setGravity(Gravity.CENTER);
        chromeBtn.setPadding(16 * dp, 14 * dp, 16 * dp, 14 * dp);
        chromeBtn.setVisibility(View.GONE);
        errBox.addView(chromeBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 283: lapisan "Memuat…" gelap sampai halaman benar-benar terlukis —
        // tidak pernah lagi layar putih kosong yang terlihat macet.
        final LinearLayout loadBox = new LinearLayout(a);
        loadBox.setOrientation(LinearLayout.VERTICAL);
        loadBox.setGravity(Gravity.CENTER);
        loadBox.setBackgroundColor(Color.parseColor("#0F0F0F"));
        loadBox.setPadding(28 * dp, 28 * dp, 28 * dp, 28 * dp);
        ProgressBar spin = new ProgressBar(a);
        loadBox.addView(spin, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView loadTv = new TextView(a);
        loadTv.setText(Nv105T.t("login283_loading"));
        loadTv.setTextColor(Color.WHITE); loadTv.setTextSize(15);
        loadTv.setGravity(Gravity.CENTER);
        loadTv.setPadding(0, 16 * dp, 0, 0);
        loadBox.addView(loadTv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final boolean[] done = {false};
        final boolean[] gone = {false};          // renderer WebView mati
        final int[] gen = {0};                   // generasi navigasi (watchdog)
        final int[] curGen = {0};                // 277: generasi navigasi berjalan
        final int[] errGen = {-1};               // 277: generasi yang error
        final int[] autoRetry = {0};             // 277: retry otomatis terpakai
        final boolean[] retryPending = {false};  // 277: satu jadwal retry saja
        final Runnable[] loadRef = new Runnable[1];
        final int[] errReason = {0};             // 0 tidak ada, 1 error, 2 timeout
        final long[] procSince = {0};            // 284: sejak kapan halaman "Memproses…"
        final long[] blankSince = {0};           // 286: sejak kapan halaman selesai tapi kosong (putih)
        final WebView[] wref = new WebView[1];
        final Handler main = new Handler(Looper.getMainLooper());

        // Err.show(reason, msg): aman dari thread mana pun, tampil di UI thread.
        final class Err {
            void show(final int reason, final String msg) {
                main.post(new Runnable() { public void run() {
                    if (done[0] || !d.isShowing()) return;
                    errReason[0] = reason;
                    errTv.setText(msg);
                    // 284/286: tombol browser hanya bila baliknya lewat
                    // intent aplikasi (glink). Ketersediaan browser tidak
                    // digerbangi query (package visibility membuatnya selalu
                    // "tidak ada" — akar 1.22); dicoba saat diketuk.
                    chromeBtn.setVisibility(returnPrefix != null ? View.VISIBLE : View.GONE);
                    pb.setVisibility(View.INVISIBLE);
                    loadBox.setVisibility(View.GONE);
                    errBox.setVisibility(View.VISIBLE);
                    errBox.bringToFront();
                }});
            }
        }
        final Err err = new Err();

        final WebViewClient[] cref = new WebViewClient[1];
        cref[0] = new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                String u = req == null || req.getUrl() == null ? null : req.getUrl().toString();
                return intercept(u, returnPrefix, d, cb, done);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, String u) {
                return intercept(u, returnPrefix, d, cb, done);
            }
            // Redirect server (302 /cb -> intent://) tidak selalu melewati
            // shouldOverrideUrlLoading; tangkap juga di sini (background thread,
            // intercept sudah aman thread) dan di onPageStarted.
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                // 277: SELALU null — tidak pernah mengembalikan respons kosong
                // untuk main frame (itu bisa meng-abort navigasi). Request
                // http/https main frame tidak disentuh sama sekali; hanya
                // skema balik/asing (redirect 302 /cb -> intent://) yang
                // diterjemahkan/diblokir lewat intercept().
                try {
                    if (req != null && req.isForMainFrame() && req.getUrl() != null) {
                        String u = req.getUrl().toString();
                        if (!Nv272LoginPure.isHttp(u)
                                || (returnPrefix != null && u.startsWith(returnPrefix))) {
                            intercept(u, returnPrefix, d, cb, done);
                        }
                    }
                } catch (Throwable ignored) {}
                return null;
            }
            @Override public void onPageStarted(WebView v, String u, android.graphics.Bitmap f) {
                pb.setVisibility(View.VISIBLE);
                if (intercept(u, returnPrefix, d, cb, done)) return;
                // 277: navigasi http baru menggantikan error sebelumnya —
                // overlay lama tidak boleh menutupi halaman yang sedang jalan.
                if (Nv272LoginPure.isHttp(u) && errReason[0] != 0) {
                    errReason[0] = 0; errBox.setVisibility(View.GONE);
                }
                final int g = ++gen[0];
                curGen[0] = g;
                procSince[0] = 0; blankSince[0] = 0;   // 286: navigasi baru, detektor mulai bersih
                main.postDelayed(new Runnable() { public void run() {
                    // Masih navigasi yang sama dan belum selesai 45 dtk:
                    // jangan biarkan putih diam — tawarkan coba lagi.
                    if (!done[0] && gen[0] == g && errReason[0] == 0 && d.isShowing()) {
                        err.show(2, Nv105T.t("login272_timeout"));
                    }
                }}, LOAD_TIMEOUT_MS);
            }
            @Override public void onPageFinished(WebView v, String u) {
                pb.setVisibility(View.INVISIBLE);
                // 286: lapisan Memuat TIDAK turun hanya karena halaman
                // "selesai" — halaman selesai-tapi-kosong itulah layar putih
                // 1.22. Lapisan turun saat detektor di bawah melihat teks
                // nyata (pilihan akun/password/Memproses); selama kosong,
                // yang terlihat lapisan gelap Memuat, bukan putih.
                gen[0]++;   // watchdog navigasi ini selesai
                // 277: timeout selalu dibersihkan halaman selesai; error hanya
                // bila yang selesai navigasi LAIN (onPageFinished kompatibilitas
                // sesudah onReceivedError untuk navigasi yang sama tidak boleh
                // menghapus pesan errornya).
                if (errReason[0] == 2
                        || (errReason[0] == 1 && Nv272LoginPure.isHttp(u) && errGen[0] != curGen[0])) {
                    errReason[0] = 0; errBox.setVisibility(View.GONE);
                }
                intercept(u, returnPrefix, d, cb, done);
                // 284/286: detektor halaman selesai-tapi-stuck. 284: interstitial
                // Google "Memproses permintaan Anda…" (foto Nova 07:55) tidak
                // maju. 286: halaman selesai tapi KOSONG (putih 1.22) tidak
                // mengandung teks itu, jadi detektor lama menjadwal ulang
                // dirinya selamanya tanpa overlay. Sekarang tiap halaman http
                // selesai dipantau teksnya (Nv272LoginPure.pageState):
                // kosong >15 dtk / Memproses >18 dtk = overlay pesan + Coba
                // lagi + Buka di browser; teks nyata (akun/password) tidak
                // pernah diganggu, menurunkan lapisan Memuat, dan membersihkan
                // overlay timeout bila halaman akhirnya maju sendiri.
                if (Nv272LoginPure.isHttp(u)) {
                    final int g = gen[0];
                    procSince[0] = 0;
                    // Dianggap kosong sejak selesai sampai terbukti ada teks:
                    // JS yang tidak pernah menjawab pun kena overlay, bukan putih.
                    blankSince[0] = System.currentTimeMillis();
                    final Runnable[] tick = new Runnable[1];
                    tick[0] = new Runnable() { public void run() {
                        if (done[0] || !d.isShowing() || gen[0] != g || errReason[0] == 1) return;
                        // Jadwal berikutnya dipasang dulu: callback JS yang
                        // hilang tidak boleh mematikan detektor.
                        main.postDelayed(tick[0], 4000);
                        if (errReason[0] == 0 && Nv272LoginPure.pageStuck(
                                blankSince[0], procSince[0], System.currentTimeMillis())) {
                            Log.w(TAG, "286 stuck page blank=" + (blankSince[0] > 0)
                                    + " proc=" + (procSince[0] > 0));
                            err.show(2, Nv105T.t("login272_timeout"));
                        }
                        if (wref[0] == null) return;
                        try {
                            wref[0].evaluateJavascript(
                                    "(function(){return document.body?document.body.innerText.slice(0,300):''})()",
                                    new android.webkit.ValueCallback<String>() {
                                public void onReceiveValue(String s) {
                                    if (done[0] || !d.isShowing() || gen[0] != g) return;
                                    long now = System.currentTimeMillis();
                                    int st = Nv272LoginPure.pageState(s);
                                    if (st == Nv272LoginPure.PAGE_OK) {
                                        blankSince[0] = 0; procSince[0] = 0;
                                        loadBox.setVisibility(View.GONE);
                                        if (errReason[0] == 2) {
                                            errReason[0] = 0; errBox.setVisibility(View.GONE);
                                        }
                                    } else if (st == Nv272LoginPure.PAGE_PROCESSING) {
                                        blankSince[0] = 0;
                                        if (procSince[0] == 0) procSince[0] = now;
                                        loadBox.setVisibility(View.GONE);
                                    } else {
                                        procSince[0] = 0;
                                        if (blankSince[0] == 0) blankSince[0] = now;
                                        // Tutupi putihnya dengan lapisan gelap
                                        // Memuat (errBox tetap di atasnya).
                                        if (errReason[0] == 0) loadBox.setVisibility(View.VISIBLE);
                                    }
                                }
                            });
                        } catch (Throwable ignored) {}
                    }};
                    main.postDelayed(tick[0], 1500);
                }
            }
            // 277: satu pintu error muat. Prefetch + skema non-http bukan
            // kegagalan halaman yang terlihat -> abaikan. Abort transien
            // (ERR_CONNECTION_ABORTED dll) diulang otomatis maks 2x dari awal
            // login sebelum layar error tampil; sesudah itu pesan 272 + manual.
            void loadError(String desc, String url, java.util.Map<String, String> headers) {
                if (done[0]) return;
                if (!Nv272LoginPure.isHttp(url) || Nv272LoginPure.isPrefetch(headers)) {
                    Log.w(TAG, "load error ignored " + desc);
                    return;
                }
                errGen[0] = curGen[0];
                // Hanya host yang dicatat — URL bisa membawa token, jangan di-log.
                Log.w(TAG, "load error " + desc + " host=" + Uri.parse(url).getHost()
                        + " autoRetry=" + autoRetry[0]);
                if (retryPending[0]) return;   // error beruntun satu navigasi: satu jadwal saja
                if (Nv272LoginPure.shouldAutoRetry(desc, url, headers, autoRetry[0])) {
                    retryPending[0] = true;
                    final int n = ++autoRetry[0];
                    main.postDelayed(new Runnable() { public void run() {
                        if (done[0] || !d.isShowing() || loadRef[0] == null) return;
                        Log.w(TAG, "auto retry " + n);
                        loadRef[0].run();
                    }}, 1500L * n);
                    return;
                }
                err.show(1, Nv105T.f("login272_err", desc));
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError e) {
                if (req == null || !req.isForMainFrame()) return;
                String desc = e == null || e.getDescription() == null ? "?" : e.getDescription().toString();
                loadError(desc, req.getUrl() == null ? null : req.getUrl().toString(),
                        req.getRequestHeaders());
            }
            @Override @SuppressWarnings("deprecation")
            public void onReceivedError(WebView v, int code, String desc, String failingUrl) {
                // Hanya dipanggil WebView lama; failingUrl tidak dicatat (bisa bawa token).
                loadError(desc == null ? String.valueOf(code) : desc, failingUrl, null);
            }
            @Override public void onReceivedHttpError(WebView v, WebResourceRequest req, WebResourceResponse r) {
                // 5xx halaman utama saja: 4xx Google (mis. halaman penolakan)
                // tetap ditampilkan apa adanya, tidak ditimpa pesan kita.
                // 277: 5xx prefetch juga bukan halaman yang terlihat.
                if (req == null || !req.isForMainFrame() || r == null || r.getStatusCode() < 500) return;
                if (Nv272LoginPure.isPrefetch(req.getRequestHeaders())) return;
                errGen[0] = curGen[0];
                Log.w(TAG, "http error " + r.getStatusCode());
                err.show(1, Nv105T.f("login272_err", "HTTP " + r.getStatusCode()));
            }
            @Override public void onReceivedSslError(WebView v, SslErrorHandler h, SslError e) {
                // Tidak pernah proceed: sertifikat tidak valid = login berhenti.
                try { h.cancel(); } catch (Throwable ignored) {}
                Log.w(TAG, "ssl error " + (e == null ? -1 : e.getPrimaryError()));
                err.show(1, Nv105T.t("login272_ssl"));
            }
            @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail detail) {
                // Renderer mati = WebView putih permanen kalau tidak ditangani.
                gone[0] = true;
                Log.w(TAG, "render process gone crash=" + (detail != null && detail.didCrash()));
                err.show(1, Nv105T.f("login272_err", "WebView"));
                return true;
            }
        };

        final Runnable load = new Runnable() { public void run() {
            retryPending[0] = false;
            errReason[0] = 0;
            errBox.setVisibility(View.GONE);
            pb.setVisibility(View.VISIBLE);
            loadBox.setVisibility(View.VISIBLE);
            if (gone[0] || wref[0] == null) {
                // WebView lama (renderer mati) dibuang, buat yang baru.
                if (wref[0] != null) {
                    try { box.removeView(wref[0]); wref[0].destroy(); } catch (Throwable ignored) {}
                }
                WebView w = new WebView(a);
                configure(w);
                // 283: layer hardware + latar gelap sebelum halaman terlukis.
                try { w.setLayerType(View.LAYER_TYPE_HARDWARE, null); } catch (Throwable ignored) {}
                w.setBackgroundColor(Color.parseColor("#0F0F0F"));
                w.setWebViewClient(cref[0]);
                box.addView(w, 0, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                if (loadBox.getParent() == null) {
                    box.addView(loadBox, new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                }
                if (errBox.getParent() == null) {
                    box.addView(errBox, new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                }
                wref[0] = w;
                gone[0] = false;
            }
            // 286: lapisan Memuat TIDAK lagi turun di frame pertama terlukis
            // (283) — frame pertama halaman kosong juga "terlukis", dan
            // itulah putih 1.22. Lapisan turun hanya saat detektor halaman
            // melihat teks nyata; overlay timeout/error menutupinya bila gagal.
            procSince[0] = 0; blankSince[0] = 0;
            // Coba lagi memuat URL awal yang sama: state s masih tersimpan di
            // aplikasi, jadi itu login ulang dari awal yang sah.
            wref[0].loadUrl(url);
        }};
        loadRef[0] = load;
        // 277: Coba lagi manual = jatah retry otomatis penuh lagi.
        retry.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            autoRetry[0] = 0; load.run();
        } });
        chromeBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            // 286: Custom Tab, terakhir browser sistem. Gagal total =
            // pesan jujur di overlay yang sama, bukan tombol mati.
            if (openInBrowser(a, url)) d.dismiss();
            else errTv.setText(Nv105T.t("login286_nobrowser"));
        } });
        close.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        d.setOnDismissListener(new DialogInterface.OnDismissListener() { public void onDismiss(DialogInterface di) {
            synchronized (done) { done[0] = true; }
            gen[0]++;
            try { CookieManager.getInstance().flush(); } catch (Throwable ignored) {}
            try { if (wref[0] != null) { wref[0].stopLoading(); wref[0].destroy(); } } catch (Throwable ignored) {}
        }});
        d.setContentView(root);
        d.setOnKeyListener(new DialogInterface.OnKeyListener() { public boolean onKey(DialogInterface di, int code, android.view.KeyEvent e) {
            if (code != android.view.KeyEvent.KEYCODE_BACK) return false;
            if (e.getAction() == android.view.KeyEvent.ACTION_UP) {
                if (errBox.getVisibility() == View.VISIBLE) d.dismiss();
                else if (wref[0] != null && wref[0].canGoBack()) wref[0].goBack();
                else d.dismiss();
            }
            return true;
        }});
        d.show();
        load.run();
    }
}
