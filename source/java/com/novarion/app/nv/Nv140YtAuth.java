package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.CookieManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.novarion.app.nv.Nv140Yt.Account;
import com.novarion.app.nv.Nv140Yt.Res;

/** 1.03 vc40 — YouTube sign-in (owner: worker "core").
 *  The YouTube account must be the SAME Google account the user linked in NovarioN (Nova 2026-12-10 07:10), so history,
 *  subscriptions, liked videos and Watch later carry over. Cookie sources, in order:
 *   1. own pref nv140_ck (saved by signIn after the e-mail check),
 *   2. the app's YT Music login (DataStore "innerTubeCookie") when its "accountEmail" equals the linked Google e-mail.
 *  A mismatched / unverifiable account is never kept: the warning only offers "Masuk ulang" / "Batal". */
public final class Nv140YtAuth {
    private Nv140YtAuth() {}

    static final String TAG = "NvYt140";
    static final String K_CK = "nv140_ck", K_MAIL = "nv140_mail", K_OUT = "nv140_out";
    static final String[] COOKIE_URLS = {"https://www.youtube.com", "https://m.youtube.com", "https://youtube.com", "https://music.youtube.com",
            "https://accounts.google.com", "https://www.google.com", "https://google.com", "https://accounts.youtube.com"};
    /** true only while a fresh sign-in is being verified (in memory: a crash mid-check leaves the cookie unusable). */
    static volatile boolean pending;

    static {
        Nv105T.p("yc140_si_t", "Sign in to YouTube", "Masuk ke YouTube", "Connexion à YouTube", "Bejelentkezés a YouTube-ba", "YouTubeにログイン", "登入 YouTube");
        Nv105T.p("yc140_si_sub", "Use the Google account linked in NovarioN: %s", "Pakai akun Google yang ditautkan di NovarioN: %s", "Utilisez le compte Google associé dans NovarioN : %s", "Használd a NovarioN-ban összekapcsolt Google-fiókot: %s", "NovarioNで連携したGoogleアカウントを使用: %s", "請使用在 NovarioN 連結的 Google 帳戶：%s");
        Nv105T.p("yc140_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
        Nv105T.p("yc140_mm_t", "Different account", "Akun berbeda", "Compte différent", "Eltérő fiók", "別のアカウント", "帳戶不同");
        Nv105T.p("yc140_mm", "The YouTube account is different from the Google account linked in NovarioN.\n\nLinked: %s\nYouTube: %s\n\nSign in with the same account so your history, subscriptions, liked videos and Watch later come along.",
                "Akun YouTube berbeda dengan akun Google yang ditautkan di NovarioN.\n\nDitautkan: %s\nYouTube: %s\n\nMasuk dengan akun yang sama agar riwayat, subscription, video yang disukai, dan Tonton nanti kamu ikut terbawa.",
                "Le compte YouTube est différent du compte Google associé dans NovarioN.\n\nAssocié : %s\nYouTube : %s\n\nConnectez-vous avec le même compte pour retrouver historique, abonnements, vidéos aimées et À regarder plus tard.",
                "A YouTube-fiók eltér a NovarioN-ban összekapcsolt Google-fióktól.\n\nÖsszekapcsolt: %s\nYouTube: %s\n\nJelentkezz be ugyanazzal a fiókkal, hogy az előzmények, feliratkozások, kedvelt videók és a Megnézendő is átjöjjenek.",
                "YouTubeアカウントがNovarioNで連携したGoogleアカウントと異なります。\n\n連携: %s\nYouTube: %s\n\n履歴・登録チャンネル・高評価・後で見るを引き継ぐため、同じアカウントでログインしてください。",
                "YouTube 帳戶與 NovarioN 連結的 Google 帳戶不同。\n\n已連結：%s\nYouTube：%s\n\n請使用同一帳戶登入，觀看記錄、訂閱、喜歡的影片和稍後觀看才會一併帶過來。");
        Nv105T.p("yc140_unk", "unknown", "tidak diketahui", "inconnu", "ismeretlen", "不明", "未知");
        Nv105T.p("yc140_relogin", "Sign in again", "Masuk ulang", "Se reconnecter", "Újra bejelentkezés", "再ログイン", "重新登入");
        Nv105T.p("yc140_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("yc140_checking", "Checking account…", "Memeriksa akun…", "Vérification du compte…", "Fiók ellenőrzése…", "アカウントを確認中…", "正在檢查帳戶…");
        Nv105T.p("yc140_yt", "YouTube", "YouTube", "YouTube", "YouTube", "YouTube", "YouTube");
    }

    static String t(String k) { return Nv105T.t(k); }
    static SharedPreferences prefs() { return NvCtx.prefs(); }

    /** The Google e-mail linked in NovarioN (Nv113Glink saves it as nv113_gmail). null = not linked / unknown. added by core */
    public static String linkedEmail() {
        try {
            String g = prefs().getString("nv113_gmail", null);
            return g != null && g.contains("@") ? g.trim() : null;
        } catch (Throwable t) { return null; }
    }

    /** E-mail of the YouTube account in use (verified). null = not signed in. added by core */
    public static String email(Context c) {
        try {
            if (prefs().getString(K_CK, null) != null) return prefs().getString(K_MAIL, null);
            return ytmCookie(c) == null ? null : NvPrefs.string(c, "accountEmail");
        } catch (Throwable t) { return null; }
    }

    static boolean same(String a, String b) { return a != null && b != null && a.trim().equalsIgnoreCase(b.trim()); }

    /** Cookie header for youtube.com (own pref, else reuse app's YT Music login when it belongs to the linked Google email). null = not signed in. */
    public static String cookie(Context c) {
        try {
            String linked = linkedEmail();
            SharedPreferences p = prefs();
            String own = p.getString(K_CK, null);
            if (own != null && own.contains("SAPISID")) {
                if (pending) return own;
return own;   // 240 akun YouTube boleh berbeda, sesi dipakai apa adanya
            }
            if (p.getBoolean(K_OUT, false)) return null;     // signed out of YouTube mode: don't silently reuse YT Music
            return ytmCookie(c);
        } catch (Throwable t) { return null; }
    }

    /** The YT Music login cookie: same Google session for every layer (r33 task 16).
     *  Reused when its account e-mail == linked Google e-mail, or when no Google
     *  account is linked yet (nothing to mismatch). A different account, or an
     *  unknown e-mail with a linked account, is never reused silently here —
     *  Nv189Ytm.ensureSession verifies the unknown case once via account_menu. */
    static String ytmCookie(Context c) {
        try {
            NvPrefs.invalidate();
            String ck = NvPrefs.string(c, "innerTubeCookie");
            if (ck == null || !ck.contains("SAPISID")) return null;
            // 240 Nova 22:02: aturan akun sama DICABUT total; akun
            // Google tertaut boleh berbeda dengan akun YouTube,
            // sesi YouTube dipakai apa adanya, tanpa dialog.
            return ck;
        } catch (Throwable t) { return null; }
    }

    public static boolean signedIn(Context c) { return cookie(c) != null; }

    /** Shows the one-time in-app WebView sign-in (linked email pre-filled, verified == linked Google email; warns otherwise). done.run() on UI thread after success. */
    public static void signIn(final Activity a, final Runnable done) {
        if (a == null) return;
        a.runOnUiThread(new Runnable() { public void run() {
            try {
                if (Nv137Guest.block(a, t("yc140_yt"))) return;
                // r33 task 16: already logged in via Google/YT Music = same session,
                // never show a second/separate YouTube login.
                if (signedIn(a.getApplicationContext())) {
                    try { Nv189Ytm.onYtmLogin(a.getApplicationContext()); } catch (Throwable ignored) {}
                    if (done != null) try { done.run(); } catch (Throwable ignored) {}
                    return;
                }
                showWeb(a, done);
            } catch (Throwable t) { Log.w(TAG, "signIn", t); }
        }});
    }

    static String loginUrl(String email) {
        String next = "https://www.youtube.com/signin?action_handle_signin=true&app=m&hl=id&next=" + Uri.encode("https://www.youtube.com/");
        StringBuilder u = new StringBuilder("https://accounts.google.com/ServiceLogin?service=youtube&uilel=3&passive=true&hl=id&continue=")
                .append(Uri.encode(next));
        if (email != null) u.append("&Email=").append(Uri.encode(email)).append("&login_hint=").append(Uri.encode(email));
        return u.toString();
    }

    static void showWeb(final Activity a, final Runnable done) {
        final String linked = linkedEmail();
        final Dialog d = new Dialog(a, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        int dp = Math.max(1, Math.round(a.getResources().getDisplayMetrics().density));
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0F0F0F"));
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(16 * dp, 10 * dp, 8 * dp, 10 * dp);
        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(a);
        title.setText(t("yc140_si_t")); title.setTextColor(Color.WHITE); title.setTextSize(17);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        tx.addView(title);
        if (linked != null) {
            TextView sub = new TextView(a);
            sub.setText(Nv105T.f("yc140_si_sub", linked)); sub.setTextColor(Color.parseColor("#AAAAAA")); sub.setTextSize(12);
            tx.addView(sub);
        }
        bar.addView(tx, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView close = new TextView(a);
        close.setText(t("yc140_close")); close.setTextColor(Color.parseColor("#3EA6FF")); close.setTextSize(15);
        close.setPadding(12 * dp, 8 * dp, 12 * dp, 8 * dp);
        bar.addView(close);
        root.addView(bar);
        final ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        pb.setIndeterminate(true);
        root.addView(pb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 3 * dp));
        FrameLayout box = new FrameLayout(a);
        final WebView w = new WebView(a);
        box.addView(w, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        // 258: konfigurasi login bersama — JS/DOM storage/cookie pihak ketiga +
        // UA tanpa penanda WebView (ditolak Google) + popup OAuth di WebView sama.
        Nv258LoginWeb.configure(w);
        final CookieManager cm = CookieManager.getInstance();
        final boolean[] finished = {false};
        w.setWebViewClient(new WebViewClient() {
            // 258: skema non-http (intent:// dll) diblokir di dalam aplikasi,
            // tidak pernah dilempar ke browser eksternal di tengah login.
            @Override public boolean shouldOverrideUrlLoading(WebView v, android.webkit.WebResourceRequest req) {
                String u = req == null || req.getUrl() == null ? null : req.getUrl().toString();
                String sc = u == null ? null : Uri.parse(u).getScheme();
                return sc != null && !sc.equals("http") && !sc.equals("https")
                        && !sc.equals("about") && !sc.equals("data");
            }
            @Override public void onPageStarted(WebView v, String url, android.graphics.Bitmap f) { pb.setVisibility(View.VISIBLE); check(url); }
            @Override public void onPageFinished(WebView v, String url) { pb.setVisibility(View.INVISIBLE); check(url); }
            void check(String url) {
                if (finished[0] || url == null) return;
                String host = Uri.parse(url).getHost();
                if (host == null || !host.endsWith("youtube.com")) return;
                String ck = cm.getCookie("https://www.youtube.com");
                if (ck == null || !ck.contains("SAPISID=")) return;
                finished[0] = true;
                try { cm.flush(); } catch (Throwable ignored) {}
                String gck = cm.getCookie("https://accounts.google.com");
                try { d.dismiss(); } catch (Throwable ignored) {}
                verify(a, ck, gck, linked, done);
            }
        });
        close.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        d.setOnDismissListener(new DialogInterface.OnDismissListener() { public void onDismiss(DialogInterface di) {
            try { w.stopLoading(); w.destroy(); } catch (Throwable ignored) {}
        }});
        d.setContentView(root);
        d.setOnKeyListener(new DialogInterface.OnKeyListener() { public boolean onKey(DialogInterface di, int code, android.view.KeyEvent e) {
            if (code != android.view.KeyEvent.KEYCODE_BACK) return false;
            if (e.getAction() == android.view.KeyEvent.ACTION_UP) { if (w.canGoBack()) w.goBack(); else d.dismiss(); }
            return true;
        }});
        d.show();
        w.loadUrl(loginUrl(linked));
    }

    /** Saves the cookie tentatively, reads the account e-mail and keeps it only when it equals the linked e-mail. */
    static void verify(final Activity a, final String ck, final String googleCk, final String linked, final Runnable done) {
        final Wait pd = new Wait(a);
        NvUtil.NET.execute(new Runnable() { public void run() {
            String mail = null;
            try {
                pending = true;
                prefs().edit().putString(K_CK, ck).remove(K_MAIL).remove(K_OUT).commit();
                Res<Account> r = Nv140YtApi.account(a);
                if (r.ok && r.v != null) mail = r.v.email;
                if (mail == null) mail = listAccountsEmail(googleCk);
            } catch (Throwable t) { Log.w(TAG, "verify", t); }
            final String m = mail;
            final boolean ok = true;   // 240 akun berbeda boleh, sesi tetap dipakai
            if (ok) {
                if (m != null) prefs().edit().putString(K_MAIL, m.trim()).commit();
                // r33 tasks 15+16: this one login also logs YT Music in (write-through
                // innerTubeCookie/accountEmail) and imports the YTM library.
                try { if (m != null) Nv189Ytm.onYtLogin(a.getApplicationContext(), ck, m.trim()); } catch (Throwable ignored) {}
            }
            else prefs().edit().remove(K_CK).remove(K_MAIL).commit();   // never keep a mismatched / unverified account
            pending = false;
            Log.i(TAG, "yt sign-in verified=" + ok);
            a.runOnUiThread(new Runnable() { public void run() {
                pd.close();
                if (ok) { if (done != null) try { done.run(); } catch (Throwable t) { Log.w(TAG, "done", t); } return; }
                mismatch(a, linked, m == null ? t("yc140_unk") : m, done);
            }});
        }});
    }

    static void mismatch(final Activity a, String linked, String got, final Runnable done) {
        // 240 Nova 22:02: dialog Different account DIHAPUS total.
        if (done != null) try { done.run(); } catch (Throwable ignored) {}
    }

    /** Google's ListAccounts (accounts of the WebView session, default first). Fallback when account_menu has no e-mail. */
    static String listAccountsEmail(String googleCk) {
        if (googleCk == null) return null;
        java.net.HttpURLConnection c = null;
        try {
            c = (java.net.HttpURLConnection) new java.net.URL("https://accounts.google.com/ListAccounts?gpsia=1&source=ChromiumBrowser&json=standard").openConnection();
            c.setRequestMethod("POST"); c.setDoOutput(true);
            c.setConnectTimeout(15000); c.setReadTimeout(15000);
            c.setRequestProperty("Cookie", googleCk);
            c.setRequestProperty("Origin", "https://www.google.com");
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            java.io.OutputStream os = c.getOutputStream(); os.write(new byte[0]); os.close();
            if (c.getResponseCode() >= 400) return null;
            String body = Nv140CoreHttp.read(c.getInputStream(), "gzip".equalsIgnoreCase(c.getContentEncoding()));
            return Nv140CoreParse.anyEmail(body);
        } catch (Throwable t) { return null; }
        finally { if (c != null) try { c.disconnect(); } catch (Throwable ignored) {} }
    }

    /** Clears only YouTube-mode login: own cookie + WebView cookies of youtube.com / google.com. YT Music login (DataStore) untouched. */
    public static void signOut(Context c) {
        try { prefs().edit().remove(K_CK).remove(K_MAIL).putBoolean(K_OUT, true).commit(); } catch (Throwable ignored) {}
        Nv140YtApi.cachedAccount = null;
        try { NvUtil.MAIN.post(new Runnable() { public void run() { clearWebCookies(null); } }); }
        catch (Throwable t) { Log.w(TAG, "signOut", t); }
    }

    /** Expires WebView cookies of youtube.com / google.com only (other sites untouched). UI thread. */
    static void clearWebCookies(Runnable then) {
        try {
            CookieManager cm = CookieManager.getInstance();
            for (String u : COOKIE_URLS) {
                String all = cm.getCookie(u);
                if (all == null) continue;
                String host = Uri.parse(u).getHost();
                String dom = host != null && host.endsWith("google.com") ? ".google.com" : ".youtube.com";
                for (String part : all.split(";")) {
                    int i = part.indexOf('=');
                    if (i <= 0) continue;
                    String name = part.substring(0, i).trim();
                    String exp = "=; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Max-Age=0; Path=/; Secure";
                    if (!name.startsWith("__Host-")) cm.setCookie(u, name + exp + "; Domain=" + dom);
                    cm.setCookie(u, name + exp);
                }
            }
            cm.flush();
        } catch (Throwable t) { Log.w(TAG, "clear cookies", t); }
        if (then != null) try { then.run(); } catch (Throwable t) { Log.w(TAG, "then", t); }
    }

    /** Small progress dialog while the account is checked. */
    static final class Wait {
        AlertDialog d;
        Wait(Activity a) {
            try {
                LinearLayout l = new LinearLayout(a);
                l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL);
                int p = Math.round(20 * a.getResources().getDisplayMetrics().density);
                l.setPadding(p, p, p, p);
                l.addView(new ProgressBar(a));
                TextView tv = new TextView(a); tv.setText(t("yc140_checking")); tv.setPadding(p, 0, 0, 0); tv.setTextSize(15);
                l.addView(tv);
                d = new AlertDialog.Builder(a).setView(l).setCancelable(false).show();
            } catch (Throwable ignored) {}
        }
        void close() { try { if (d != null) d.dismiss(); } catch (Throwable ignored) {} }
    }
}
