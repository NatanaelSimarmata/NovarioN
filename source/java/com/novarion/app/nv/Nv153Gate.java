package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/**
 * NovarioN 1.23 r2 (task 13): 'Pembaruan Aplikasi' block screen for the exact-version gate (config/app3).
 *  - message 1 (automatic, translated): update needed + two tappable buttons GitHub releases / website (user picks one)
 *  - message 2: Nova's own text from Studio (app3.msg), auto-translated into the app language through the same free keyless
 *    Google endpoint the app already uses (YtL / lyrics translation: translate.googleapis.com client=gtx), cached per text+language;
 *    original text when translation fails. Never shown when empty.
 *  - Coba lagi = NvFb.retryConfig() (same as the old maintenance screen).
 * Hook: patch153_gate.py puts `if (Nv153Gate.show(activity)) return;` at the top of NvGate.showMaint, which NvGate.tick calls
 * every second while ks_disabled is set (playback pause and dismissal stay NvGate's job: this dialog is stored in NvGate.maint).
 */
public final class Nv153Gate {
    private Nv153Gate() {}

    public static final String P_EXACT = "nv153_exact", P_MSG = "nv153_msg";
    static final String GITHUB = "https://github.com/NatanaelSimarmata/NovarioN/releases";
    static final String WEB = "https://natanaelsimarmata.github.io/";
    static final String TAG = "NovarioN";

    static {
        Nv105T.p("gate153_title", "App update", "Pembaruan Aplikasi", "Mise à jour de l'application", "Alkalmazásfrissítés", "アプリのアップデート", "應用程式更新");
        Nv105T.p("gate153_body",
                "This version of NovarioN can no longer be used. Please install the latest version — choose where to download it:",
                "Versi NovarioN ini sudah tidak bisa dipakai. Silakan pasang versi terbaru — pilih tempat mengunduhnya:",
                "Cette version de NovarioN ne peut plus être utilisée. Installez la dernière version — choisissez où la télécharger :",
                "A NovarioN ezen verziója már nem használható. Telepítsd a legújabb verziót — válaszd ki, honnan töltöd le:",
                "このバージョンの NovarioN は使用できなくなりました。最新版をインストールしてください。ダウンロード先を選んでください:",
                "此版本的 NovarioN 已無法使用。請安裝最新版本,選擇下載位置:");
        Nv105T.p("gate153_gh", "GitHub", "GitHub", "GitHub", "GitHub", "GitHub", "GitHub");
        Nv105T.p("gate153_web", "Website", "Situs web", "Site web", "Weboldal", "ウェブサイト", "網站");
        Nv105T.p("gate153_dev", "Message from the developer", "Pesan dari pengembang", "Message du développeur", "Üzenet a fejlesztőtől", "開発者からのメッセージ", "開發者訊息");
        Nv105T.p("gate153_retry", "Try again", "Coba lagi", "Réessayer", "Újra", "再試行", "再試一次");
        Nv105T.p("gate153_checking", "Checking…", "Memeriksa…", "Vérification…", "Ellenőrzés…", "確認中…", "檢查中…");
        Nv105T.p("gate153_nobrowser", "No browser found to open the link", "Tidak ada browser untuk membuka tautan", "Aucun navigateur pour ouvrir le lien", "Nincs böngésző a link megnyitásához", "リンクを開くブラウザがありません", "沒有可開啟連結的瀏覽器");
    }

    static String t(String k) { return Nv105T.t(k); }

    static Dialog dlg;
    static Activity owner;
    static TextView devBody;
    static View devCard;
    static String shownSrc;

    static SharedPreferences p() { return NvFb.p(); }

    static boolean active() {
        try { return NvFb.disabled() && p().getBoolean(P_EXACT, false); } catch (Throwable t) { return false; }
    }

    /** Top of NvGate.showMaint (main thread). true = handled here (the old maintenance dialog is skipped). */
    public static boolean show(Activity a) {
        try {
            if (!active()) { close(); return false; }
            if (a == null) return true;
            Dialog d = dlg;
            if (d != null && d.isShowing() && owner == a) { refreshMsg(); setMaint(d); return true; }
            close();
            if (a.isFinishing()) return true;
            try { if (NvName.isShowing()) return true; } catch (Throwable ignored) {}
            build(a);
            return true;
        } catch (Throwable t) { Log.w(TAG, "153 gate show", t); return false; }
    }

    static void close() {
        Dialog d = dlg;
        dlg = null; owner = null; devBody = null; devCard = null; shownSrc = null;
        if (d != null) {
            try { if (getMaint() == d) setMaint(null); } catch (Throwable ignored) {}
            try { d.dismiss(); } catch (Throwable ignored) {}
        }
    }

    // NvGate.maint (private static Dialog): NvGate.tick dismisses it when the block ends, Nv152Yt.maintenance() reads it.
    static Object getMaint() {
        try { java.lang.reflect.Field f = NvGate.class.getDeclaredField("maint"); f.setAccessible(true); return f.get(null); }
        catch (Throwable t) { return null; }
    }
    static void setMaint(Dialog d) {
        try { java.lang.reflect.Field f = NvGate.class.getDeclaredField("maint"); f.setAccessible(true); f.set(null, d); }
        catch (Throwable t) { Log.w(TAG, "153 gate maint " + t); }
    }

    static int dp(Activity a, float v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }

    static void build(final Activity a) {
        boolean dark = false; try { dark = NvUtil.dark(a); } catch (Throwable ignored) {}
        int bg; try { bg = Nv120Ui.bgLight(); } catch (Throwable t) { bg = dark ? 0xFF1B1B1F : 0xFFF7F7FA; }
        int fg = dark ? 0xFFF2F2F5 : 0xFF16161A, fg2 = dark ? 0xFFB9B9C2 : 0xFF55555E;
        try { fg = NvUtil.fg(a); fg2 = NvUtil.fg2(a); } catch (Throwable ignored) {}
        int card = dark ? 0x22FFFFFF : 0x0F000000;
        final int accent = 0xFF22D3B6;   // Cyber Mint (NovarioN website colour)

        final Dialog d = new Dialog(a, android.R.style.Theme_DeviceDefault_NoActionBar);
        d.setCancelable(false);
        d.setOnKeyListener(new android.content.DialogInterface.OnKeyListener() {
            public boolean onKey(android.content.DialogInterface di, int k, KeyEvent e) {
                if (k == KeyEvent.KEYCODE_BACK && e.getAction() == KeyEvent.ACTION_UP) { try { a.moveTaskToBack(true); } catch (Throwable ignored) {} return true; }
                return k == KeyEvent.KEYCODE_BACK;
            }
        });
        ScrollView sv = new ScrollView(a);
        sv.setFillViewport(true);
        sv.setBackgroundColor(bg);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL);
        int pad = dp(a, 26);
        col.setPadding(pad, dp(a, 40), pad, dp(a, 32));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView icon = new TextView(a);
        icon.setText("\u2B07");   // down arrow (text glyph, no emoji)
        icon.setTextSize(34); icon.setTextColor(accent); icon.setGravity(Gravity.CENTER);
        col.addView(icon, wrapCenter());

        TextView title = new TextView(a);
        title.setText(t("gate153_title")); title.setTextSize(22); title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(fg); title.setGravity(Gravity.CENTER); title.setPadding(0, dp(a, 8), 0, dp(a, 10));
        col.addView(title, wrapCenter());

        TextView body = new TextView(a);
        body.setText(t("gate153_body")); body.setTextSize(15); body.setTextColor(fg2); body.setGravity(Gravity.CENTER);
        body.setLineSpacing(0, 1.15f);
        col.addView(body, wrapCenter());

        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(a, 18), 0, dp(a, 6));
        row.addView(btn(a, t("gate153_gh"), accent, true, GITHUB), weight(a, 0));
        row.addView(btn(a, t("gate153_web"), accent, true, WEB), weight(a, 10));
        col.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout dc = new LinearLayout(a);
        dc.setOrientation(LinearLayout.VERTICAL);
        int cp = dp(a, 16);
        dc.setPadding(cp, cp, cp, cp);
        GradientDrawable cb = new Nv225Gd(); cb.setColor(card); cb.setCornerRadius(dp(a, 16));
        dc.setBackground(cb);
        TextView dh = new TextView(a);
        dh.setText(t("gate153_dev")); dh.setTextSize(13); dh.setTypeface(Typeface.DEFAULT_BOLD); dh.setTextColor(accent);
        dc.addView(dh);
        TextView db = new TextView(a);
        db.setTextSize(15); db.setTextColor(fg); db.setPadding(0, dp(a, 6), 0, 0); db.setLineSpacing(0, 1.15f);
        db.setTextIsSelectable(true);
        dc.addView(db);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(a, 18);
        col.addView(dc, dlp);

        final TextView retry = btn(a, t("gate153_retry"), accent, false, null);
        retry.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            retry.setText(t("gate153_checking")); retry.setEnabled(false);
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() { retry.setText(t("gate153_retry")); retry.setEnabled(true); } }, 3000);
            new Thread(new Runnable() { public void run() { try { NvFb.retryConfig(); } catch (Throwable ignored) {} } }, "nv153-retry").start();
        }});
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(a, 22);
        col.addView(retry, rlp);

        d.setContentView(sv);
        Window w = d.getWindow();
        if (w != null) w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        dlg = d; owner = a; devBody = db; devCard = dc; shownSrc = null;
        refreshMsg();
        d.show();
        setMaint(d);
    }

    static LinearLayout.LayoutParams wrapCenter() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        return lp;
    }

    static LinearLayout.LayoutParams weight(Activity a, int leftMarginDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = dp(a, leftMarginDp);
        return lp;
    }

    static TextView btn(final Activity a, String label, int accent, boolean filled, final String url) {
        TextView b = new TextView(a);
        b.setText(label); b.setTextSize(15); b.setTypeface(Typeface.DEFAULT_BOLD); b.setGravity(Gravity.CENTER);
        b.setAllCaps(false);
        int v = dp(a, 13);
        b.setPadding(dp(a, 10), v, dp(a, 10), v);
        GradientDrawable g = new Nv225Gd(); g.setCornerRadius(dp(a, 14));
        if (filled) { g.setColor(accent); b.setTextColor(0xFF06201C); }
        else { g.setColor(0x00000000); g.setStroke(dp(a, 1.5f), accent); b.setTextColor(accent); }
        b.setBackground(g);
        b.setClickable(true); b.setFocusable(true);
        if (url != null) b.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { open(a, url); } });
        return b;
    }

    static void open(Activity a, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addCategory(Intent.CATEGORY_BROWSABLE);
            a.startActivity(i);
        } catch (Throwable t) {
            try { Toast.makeText(a, t("gate153_nobrowser"), Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {}
        }
    }

    // ------------------------------------------------------------------ Nova's message (auto-translated)
    static void refreshMsg() {
        final TextView db = devBody; View dc = devCard;
        if (db == null || dc == null) return;
        String src = "";
        try { src = p().getString(P_MSG, ""); } catch (Throwable ignored) {}
        src = src == null ? "" : src.trim();
        if (src.equals(shownSrc)) return;
        shownSrc = src;
        if (src.length() == 0) { dc.setVisibility(View.GONE); return; }
        dc.setVisibility(View.VISIBLE);
        final String lang = target();
        String cached = cached(src, lang);
        db.setText(cached != null ? cached : src);
        if (cached != null || lang == null) return;
        final String s = src;
        new Thread(new Runnable() { public void run() {
            final String tr = translate(s, lang);
            if (tr == null) return;
            try { p().edit().putString(key(s, lang), tr).apply(); } catch (Throwable ignored) {}
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (devBody == db && s.equals(shownSrc)) db.setText(tr);
            }});
        }}, "nv153-tr").start();
    }

    /** Google target code for the app language (Traditional Chinese for zh, like the app's zh texts). */
    static String target() {
        String l = "en";
        try { l = NvCtx.lang(); } catch (Throwable ignored) {}
        return Nv153GateText.target(l);
    }

    static String key(String src, String lang) { return "nv153_tr_" + lang + "_" + Integer.toHexString(src.hashCode()) + "_" + src.length(); }

    static String cached(String src, String lang) {
        if (lang == null) return null;
        try { return p().getString(key(src, lang), null); } catch (Throwable t) { return null; }
    }

    /** Free keyless endpoint (same as YtL / LyricsTranslationHelper); null on failure -> original text stays. */
    static String translate(String src, String lang) {
        HttpURLConnection h = null;
        try {
            String u = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=" + URLEncoder.encode(lang, "UTF-8")
                    + "&dt=t&q=" + URLEncoder.encode(src, "UTF-8");
            h = (HttpURLConnection) new URL(u).openConnection();
            h.setConnectTimeout(8000); h.setReadTimeout(10000);
            h.setRequestProperty("User-Agent", "Mozilla/5.0");
            if (h.getResponseCode() != 200) return null;
            InputStream in = h.getInputStream();
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[4096]; int n;
            while ((n = in.read(b)) > 0) o.write(b, 0, n);
            in.close();
            return Nv153GateText.parseGtx(new String(o.toByteArray(), "UTF-8"));
        } catch (Throwable t) { Log.w(TAG, "153 gate tr " + t); return null; }
        finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
    }
}
