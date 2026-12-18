package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * NovarioN 1.00 vc37 task 5 + 6 (Nova 2026-12-09 20:12–20:16).
 *  (5) "Masuk sebagai tamu" on the first login screen: the guest types a name first (same rules as Nv122Id: not empty,
 *      max 30, 31 blocked names normalised, locked forever), then enters with the anonymous Firebase account every
 *      install already has (NvFb.auth, accounts:signUp, free Spark REST). A guest gets NO NovarioN ID (Nv112Friends.publish
 *      skips Nv122Id.ensure) until Google is linked ("Tautkan dengan Google" keeps the same uid, so nothing is reset).
 *      Locked for guests (short message + "Tautkan dengan Google"): Obrolan, Ikuti / teman / cari teman / QR,
 *      Dengar Bersama, Ultimate Supporter border (+ donation code), White Holes.
 *  (6) official "Sign in with Google" button: multicolour "G" drawn from Google's official SVG path data
 *      (developers.google.com/identity/branding-guidelines, sample button lt_rd_sl.svg, 20x20 logo box), light
 *      theme Fill #FFFFFF / Stroke #747775 1px inside / Text #1F1F1F, dark theme #131314 / #8E918F / #E3E3E3, pill.
 */
public final class Nv137Guest {
    private Nv137Guest() {}

    static final String TAG = "Nv137Guest";
    static final String K_GUEST = "nv137_guest";

    static {
        try {
            Nv105T.p("gs137_btn", "Continue as guest", "Masuk sebagai tamu", "Continuer en tant qu'invité", "Folytatás vendégként", "ゲストとして続ける", "以訪客身分繼續");
            // 1.02 vc39 guest: Buat Proyek is no longer open to guests (note + locked list updated)
            Nv105T.p("gs137_note", "Guests can play music, use the library and in-app downloads. Link Google any time for the other features.",
                    "Tamu bisa memutar musik, memakai Perpustakaan dan unduhan di aplikasi. Tautkan Google kapan saja untuk fitur lainnya.",
                    "Les invités peuvent écouter de la musique, utiliser la bibliothèque et les téléchargements dans l'app. Associez Google à tout moment pour les autres fonctions.",
                    "Vendégként zenét hallgathatsz, használhatod a könyvtárat és az alkalmazáson belüli letöltéseket. A többi funkcióhoz bármikor összekapcsolhatod a Google-t.",
                    "ゲストは音楽再生、ライブラリ、アプリ内ダウンロードを使えます。その他の機能はいつでも Google を連携して使えます。",
                    "訪客可以播放音樂、使用資料庫同 App 內下載。隨時連結 Google 就可以用其他功能。");
            Nv105T.p("gs137_name_t", "Your name", "Nama kamu", "Votre nom", "A neved", "あなたの名前", "你的名字");
            Nv105T.p("gs137_name_d", "Type a name to enter as a guest. The name can't be changed again.",
                    "Ketik nama untuk masuk sebagai tamu. Nama tidak bisa diubah lagi.",
                    "Saisissez un nom pour entrer en tant qu'invité. Le nom ne pourra plus être modifié.",
                    "Írj be egy nevet a vendégként való belépéshez. A nevet később nem lehet megváltoztatni.",
                    "ゲストとして入るには名前を入力してください。名前は後から変更できません。",
                    "輸入名字以訪客身分進入。名字之後無法再更改。");
            Nv105T.p("gs137_locked", "Locked for guests: Obrolan, Ikuti & teman, Dengar Bersama, Ultimate Supporter, White Holes, Buat Proyek, Simpan ke perangkat, Recap Tahunan and Runtutan & Pencapaian.",
                    "Terkunci untuk tamu: Obrolan, Ikuti & teman, Dengar Bersama, Ultimate Supporter, White Holes, Buat Proyek, Simpan ke perangkat, Recap Tahunan dan Runtutan & Pencapaian.",
                    "Verrouillé pour les invités : Obrolan, Ikuti & teman, Dengar Bersama, Ultimate Supporter, White Holes, Buat Proyek, Simpan ke perangkat, Recap Tahunan et Runtutan & Pencapaian.",
                    "Vendégeknek zárolva: Obrolan, Ikuti & teman, Dengar Bersama, Ultimate Supporter, White Holes, Buat Proyek, Simpan ke perangkat, Recap Tahunan és Runtutan & Pencapaian.",
                    "ゲストはロック中：Obrolan、Ikuti & teman、Dengar Bersama、Ultimate Supporter、White Holes、Buat Proyek、Simpan ke perangkat、Recap Tahunan、Runtutan & Pencapaian。",
                    "訪客鎖定：Obrolan、Ikuti & teman、Dengar Bersama、Ultimate Supporter、White Holes、Buat Proyek、Simpan ke perangkat、Recap Tahunan 同 Runtutan & Pencapaian。");   // 1.02 vc39 guest
            Nv105T.p("gs137_enter", "Enter", "Masuk", "Entrer", "Belépés", "入る", "進入");
            Nv105T.p("gs137_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
            Nv105T.p("gs137_enter_t", "Enter as a guest?", "Masuk sebagai tamu?", "Entrer en tant qu'invité ?", "Belépés vendégként?", "ゲストとして入りますか？", "以訪客身分進入？");
            Nv105T.p("gs137_block_t", "Needs a Google account", "Perlu akun Google", "Compte Google requis", "Google-fiók szükséges", "Google アカウントが必要です", "需要 Google 帳戶");
            Nv105T.p("gs137_block", "%s is only for accounts linked to Google. Your data stays when you link.",
                    "%s hanya untuk akun yang tertaut ke Google. Data kamu tetap aman saat ditautkan.",
                    "%s est réservé aux comptes associés à Google. Vos données sont conservées lors de l'association.",
                    "A(z) %s csak Google-lel összekapcsolt fiókoknak érhető el. Az adataid megmaradnak az összekapcsoláskor.",
                    "%s は Google と連携したアカウント専用です。連携してもデータはそのまま残ります。",
                    "%s 只限連結咗 Google 嘅帳戶。連結之後資料會保留。");
            Nv105T.p("gs137_link", "Link with Google", "Tautkan dengan Google", "Associer à Google", "Összekapcsolás Google-lel", "Google と連携", "連結 Google");
            Nv105T.p("gs137_later", "Later", "Nanti", "Plus tard", "Később", "あとで", "稍後");
            Nv105T.p("gs137_chat", "Obrolan", "Obrolan", "Obrolan", "Obrolan", "Obrolan", "Obrolan");
            Nv105T.p("gs137_friends", "Follow & friends", "Ikuti & teman", "Suivre et amis", "Követés és barátok", "フォローと友だち", "追蹤同朋友");
            Nv105T.p("gs137_lt", "Dengar Bersama", "Dengar Bersama", "Dengar Bersama", "Dengar Bersama", "Dengar Bersama", "Dengar Bersama");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }
    /** Never translated (Nova 2026-12-09 14:13). */
    public static final String US = "Ultimate Supporter", WH = "White Holes";
    public static String chat() { return t("gs137_chat"); }
    public static String friends() { return t("gs137_friends"); }
    public static String lt() { return t("gs137_lt"); }

    // ================================================================== state
    static boolean google() {
        try { String g = NvCtx.prefs().getString("nv113_gmail", null); return g != null && g.length() > 0; } catch (Throwable t) { return true; }
    }

    /** The user tapped "Masuk sebagai tamu" (and typed a name) on this install. */
    public static boolean chosen() {
        try { return NvCtx.prefs().getBoolean(K_GUEST, false); } catch (Throwable t) { return false; }
    }

    /** true = no Google link yet (guest). THE CREATORS (old admin uid / verified creator mail) are never guests. */
    public static boolean isGuest() {
        if (google()) return false;
        try { if (Nv122Id.isAdmin()) return false; } catch (Throwable ignored) {}
        return true;
    }

    /** Guard for a locked entry point. true = blocked (message shown, caller must stop). */
    public static boolean block(Activity a, String what) {
        if (!isGuest()) return false;
        show(a, what);
        return true;
    }

    public static boolean block(Context c, String what) {
        if (!isGuest()) return false;
        Activity a = c == null ? null : Nv112.act(c);
        if (a == null) a = NvCtx.activity();
        show(a, what);
        return true;
    }

    /** 1.04 vc41 (Nova 10:32 S: "jangan warna putih polos"): themed card in the app theme instead of the plain white AlertDialog. */
    static void show(final Activity a, String what) {
        try {
            if (a == null || a.isFinishing()) return;
            Nv120.Th th = Nv120.th(a);
            float dn = a.getResources().getDisplayMetrics().density;
            final android.app.Dialog d = new android.app.Dialog(a);
            d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
            LinearLayout l = new LinearLayout(a);
            l.setOrientation(LinearLayout.VERTICAL);
            l.setGravity(Gravity.CENTER_HORIZONTAL);
            int pd = Math.round(22 * dn);
            l.setPadding(pd, pd, pd, Math.round(18 * dn));
            GradientDrawable bg = new Nv225Gd();
            bg.setColor(th.card);
            bg.setCornerRadius(26 * dn);
            bg.setStroke(Math.max(1, Math.round(dn)), (th.acc & 0x00FFFFFF) | 0x66000000);
            l.setBackground(bg);
            FrameLayout ring = new FrameLayout(a);
            GradientDrawable rg = new Nv225Gd(); rg.setShape(GradientDrawable.OVAL); rg.setColor((th.acc & 0x00FFFFFF) | 0x2E000000);
            ring.setBackground(rg);
            ring.addView(new LockIcon(a, th.acc), new FrameLayout.LayoutParams(Math.round(34 * dn), Math.round(34 * dn), Gravity.CENTER));
            l.addView(ring, new LinearLayout.LayoutParams(Math.round(64 * dn), Math.round(64 * dn)));
            TextView ti = new TextView(a);
            ti.setText(t("gs137_block_t")); ti.setTextSize(20f); ti.setTypeface(Typeface.DEFAULT_BOLD); ti.setTextColor(th.fg); ti.setGravity(Gravity.CENTER);
            ti.setPadding(0, Math.round(14 * dn), 0, 0);
            l.addView(ti);
            TextView de = new TextView(a);
            de.setText(Nv105T.f("gs137_block", what)); de.setTextSize(15f); de.setTextColor(th.fg2); de.setGravity(Gravity.CENTER);
            de.setLineSpacing(0, 1.15f);
            de.setPadding(0, Math.round(8 * dn), 0, Math.round(20 * dn));
            l.addView(de);
            TextView b = new TextView(a);
            b.setText(t("gs137_link")); b.setTextSize(16f); b.setTypeface(Typeface.DEFAULT_BOLD); b.setTextColor(th.onAcc); b.setGravity(Gravity.CENTER);
            b.setPadding(Math.round(20 * dn), Math.round(13 * dn), Math.round(20 * dn), Math.round(13 * dn));
            GradientDrawable g = new Nv225Gd(); g.setColor(th.acc); g.setCornerRadius(26 * dn); b.setBackground(g);
            b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} link(a); } });
            l.addView(b, new LinearLayout.LayoutParams(-1, -2));
            TextView later = new TextView(a);
            later.setText(t("gs137_later")); later.setTextSize(15f); later.setTextColor(th.fg2); later.setGravity(Gravity.CENTER);
            later.setPadding(0, Math.round(12 * dn), 0, Math.round(4 * dn));
            later.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} } });
            l.addView(later, new LinearLayout.LayoutParams(-1, -2));
            FrameLayout wrap = new FrameLayout(a);
            int m = Math.round(28 * dn);
            wrap.setPadding(m, 0, m, 0);
            wrap.addView(l, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
            d.setContentView(wrap);
            android.view.Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
                w.setLayout(-1, -2);
                w.setDimAmount(0.6f);
            }
            d.setCanceledOnTouchOutside(true);
            d.show();
        } catch (Throwable t) {
            Log.w(TAG, "block", t);
            try {   // fallback: the old dialog
                new AlertDialog.Builder(a).setTitle(t("gs137_block_t")).setMessage(Nv105T.f("gs137_block", what))
                        .setNegativeButton(t("gs137_later"), null)
                        .setPositiveButton(t("gs137_link"), new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface di, int wh) { link(a); }
                        }).show();
            } catch (Throwable ignored) {}
        }
    }

    static void link(Activity a) {
        try { Nv113Glink.begin(a, "link"); } catch (Throwable t) { Log.w(TAG, "link", t); }
    }

    /** Full-page lock (Obrolan tab, Dengar Bersama): title, message, "Tautkan dengan Google". */
    public static View lockedView(final Context c, String what, int fg, int fg2, int acc, int onAcc) {
        float dn = c.getResources().getDisplayMetrics().density;
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        int pd = Math.round(24 * dn);
        l.setPadding(pd, pd, pd, pd);
        View lock = new LockIcon(c, acc);
        l.addView(lock, new LinearLayout.LayoutParams(Math.round(56 * dn), Math.round(56 * dn)));
        TextView ti = new TextView(c);
        ti.setText(what); ti.setTextSize(22f); ti.setTypeface(Typeface.DEFAULT_BOLD); ti.setTextColor(fg); ti.setGravity(Gravity.CENTER);
        ti.setPadding(0, Math.round(14 * dn), 0, 0);
        l.addView(ti);
        TextView de = new TextView(c);
        de.setText(Nv105T.f("gs137_block", what)); de.setTextSize(15f); de.setTextColor(fg2); de.setGravity(Gravity.CENTER);
        de.setPadding(0, Math.round(8 * dn), 0, Math.round(20 * dn));
        l.addView(de);
        TextView b = new TextView(c);
        b.setText(t("gs137_link")); b.setTextSize(16f); b.setTypeface(Typeface.DEFAULT_BOLD); b.setTextColor(onAcc); b.setGravity(Gravity.CENTER);
        b.setPadding(Math.round(22 * dn), Math.round(12 * dn), Math.round(22 * dn), Math.round(12 * dn));
        GradientDrawable g = new Nv225Gd(); g.setColor(acc); g.setCornerRadius(26 * dn); b.setBackground(g);
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Activity a = Nv112.act(v.getContext()); if (a == null) a = NvCtx.activity(); if (a != null) link(a);
        } });
        l.addView(b, new LinearLayout.LayoutParams(-2, -2));
        return l;
    }

    static final class LockIcon extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final int col;
        LockIcon(Context c, int col) { super(c); this.col = col; }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), m = Math.min(w, h);
            float cx = w / 2f, top = (h - m) / 2f;
            p.setColor(col);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(m * 0.09f); p.setStrokeCap(Paint.Cap.ROUND);
            cv.drawArc(new RectF(cx - m * 0.22f, top + m * 0.08f, cx + m * 0.22f, top + m * 0.52f), 180, 180, false, p);
            cv.drawLine(cx - m * 0.22f, top + m * 0.30f, cx - m * 0.22f, top + m * 0.46f, p);
            cv.drawLine(cx + m * 0.22f, top + m * 0.30f, cx + m * 0.22f, top + m * 0.46f, p);
            p.setStyle(Paint.Style.FILL);
            cv.drawRoundRect(new RectF(cx - m * 0.34f, top + m * 0.44f, cx + m * 0.34f, top + m * 0.94f), m * 0.08f, m * 0.08f, p);
        }
    }

    // ================================================================== Dengar Bersama overlay
    /** Called by the Dengar Bersama marker (Nv113.ltMarker) when it attaches: covers the screen for guests. */
    static View ltCover(Activity a) {
        if (!isGuest()) return null;
        try {
            Nv120.Th th = Nv120.th(a);
            FrameLayout f = new FrameLayout(a);
            f.setBackgroundColor(th.bg);
            f.setClickable(true);   // taps never reach the Dengar Bersama screen below
            f.addView(lockedView(a, lt(), th.fg, th.fg2, th.acc, th.onAcc), new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
            ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
            decor.addView(f, new FrameLayout.LayoutParams(-1, -1));
            return f;
        } catch (Throwable t) { Log.w(TAG, "lt cover", t); return null; }
    }

    // ================================================================== guest flow (welcome + gate)
    static volatile boolean asking;

    /** "Masuk sebagai tamu": name (if none yet) -> confirm -> enter. */
    public static void start(View from) {
        Activity a = from == null ? null : Nv112.act(from.getContext());
        if (a == null) a = NvCtx.activity();
        if (a == null || a.isFinishing() || asking) return;
        asking = true;
        try {
            Nv122Id.hasName();   // loads the id122_* texts
            if (Nv122Id.hasName()) confirmOnly(a);   // existing name stays locked
            else askName(a);
        } catch (Throwable t) { asking = false; Log.w(TAG, "start", t); }
    }

    static void confirmOnly(final Activity a) {
        AlertDialog d = new AlertDialog.Builder(a).setTitle(t("gs137_enter_t"))
                .setMessage(Nv122Id.realName() + "\n\n" + t("gs137_locked"))
                .setNegativeButton(t("gs137_cancel"), null)
                .setPositiveButton(t("gs137_enter"), new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface di, int w) { enter(); }
                }).create();
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface di) { asking = false; } });
        d.show();
    }

    static void askName(final Activity a) {
        float dn = a.getResources().getDisplayMetrics().density;
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        int pd = Math.round(20 * dn);
        l.setPadding(pd, Math.round(8 * dn), pd, 0);
        TextView d0 = new TextView(a);
        d0.setText(t("gs137_name_d"));
        d0.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        l.addView(d0);
        final EditText e = new EditText(a);
        e.setSingleLine(true);
        e.setHint(t("id122_title"));
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(30)});
        l.addView(e);
        final Nv153Acct.NameWatch nw = Nv153Acct.nameWatch(a, e, l);   // 1.23 r2 acct: live x/28 counter
        TextView w = new TextView(a);
        w.setText(t("gs137_locked"));
        w.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        w.setPadding(0, Math.round(8 * dn), 0, 0);
        l.addView(w);
        final AlertDialog d = new AlertDialog.Builder(a).setTitle(t("gs137_name_t")).setView(l)
                .setNegativeButton(t("gs137_cancel"), null)
                .setPositiveButton(t("gs137_enter"), null).create();
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface di) { asking = false; } });
        d.setOnShowListener(new android.content.DialogInterface.OnShowListener() { public void onShow(android.content.DialogInterface di) {
            Button ok = d.getButton(AlertDialog.BUTTON_POSITIVE);
            nw.bind(ok);   // 1.23 r2 acct: confirm disabled while invalid
            ok.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                final String n = Nv153AcctPure.trim(e.getText().toString());   // 1.23 r2 acct: Unicode trim
                String bad = Nv122Id.check(n);   // empty / >30 / 31 blocked names (normalised) / "Pengguna <ID>"
                if (bad != null) { e.setError(t(bad)); e.requestFocus(); return; }
                new AlertDialog.Builder(a).setTitle(t("id122_confirm_t")).setMessage(Nv105T.f("id122_confirm", n))
                        .setNegativeButton(t("id122_back"), null)
                        .setPositiveButton(t("id122_yes"), new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface x, int which) {
                                if (!Nv122Id.hasName()) {   // write-once: never overwrite a name
                                    NvCtx.prefs().edit().putLong(Nv122Id.K_NLA, System.currentTimeMillis()).apply();
                                    NvName.set(n);
                                }
                                try { d.dismiss(); } catch (Throwable ignored) {}
                                enter();
                            }
                        }).show();
            }});
        }});
        d.show();
    }

    /** Guest chosen: welcome / gate closes, anonymous Firebase account + profile in the background (no ID). */
    static void enter() {
        asking = false;
        try { Nv143Ac.onAccountSwitch(NvCtx.ctx(), Nv154AcctPure.W_GUEST); } catch (Throwable ignored) {}   // 1.23 r3: reason for 'Terakhir keluar akun'; 1.06 vc43: no identity (∞, Google) of an earlier account
        try { NvCtx.prefs().edit().putBoolean(K_GUEST, true).apply(); } catch (Throwable ignored) {}
        Nv113Glink.GL.execute(new Runnable() { public void run() {
            try { NvFb.auth(); } catch (Throwable ignored) {}
            try { Nv112Friends.publish(NvCtx.ctx()); } catch (Throwable t) { Log.w(TAG, "guest publish " + t); }
        } });
        Nv116.afterLogin();
        try { Nv112.avatarChanged(); } catch (Throwable ignored) {}
    }

    /** After a successful Google link of this uid (Nv113Glink.linked): the NovarioN ID is claimed now (Nv122Id.ensure
     *  via publish). Same uid, same data - nothing is reset. */
    static void linked() {
        Nv139Guest.markLinked();   // 1.02 vc39 guest: Runtutan starts counting from today (before the guest flag is cleared)
        try { NvCtx.prefs().edit().remove(K_GUEST).apply(); } catch (Throwable ignored) {}
        try {
            Nv114.SOC.execute(new Runnable() { public void run() {
                try { Nv112Friends.publish(NvCtx.ctx()); } catch (Throwable t) { Log.w(TAG, "link publish " + t); }
            } });
        } catch (Throwable ignored) {}
    }

    // ================================================================== (6) official Google button
    /** Official Google "G" (Sign in with Google branding, 20x20 logo box of lt_rd_sl.svg, translated to 0,0). */
    static final String[] G_PATHS = {
            "M19.6 10.2273C19.6 9.5182 19.5364 8.8364 19.4182 8.1818H10V12.05H15.3818C15.15 13.3 14.4455 14.3591 13.3864 15.0682V17.5773H16.6182C18.5091 15.8364 19.6 13.2727 19.6 10.2273Z",
            "M10 20C12.7 20 14.9636 19.1045 16.6181 17.5773L13.3863 15.0682C12.4909 15.6682 11.3454 16.0227 10 16.0227C7.3954 16.0227 5.1909 14.2636 4.4045 11.9H1.0636V14.4909C2.7091 17.7591 6.0909 20 10 20Z",
            "M4.4045 11.9C4.2045 11.3 4.0909 10.6591 4.0909 10C4.0909 9.3409 4.2045 8.7 4.4045 8.1V5.5091H1.0636C0.3864 6.8591 0 8.3864 0 10C0 11.6136 0.3864 13.1409 1.0636 14.4909L4.4045 11.9Z",
            "M10 3.9773C11.4681 3.9773 12.7863 4.4818 13.8227 5.4727L16.6909 2.6045C14.9591 0.9909 12.6954 0 10 0C6.0909 0 2.7091 2.2409 1.0636 5.5091L4.4045 8.1C5.1909 5.7364 7.3954 3.9773 10 3.9773Z"};
    /** Colours exactly as in the official SVG (Google's current asset uses #FBBC04 / #E94235). */
    static final int[] G_COLORS = {0xFF4285F4, 0xFF34A853, 0xFFFBBC04, 0xFFE94235};
    static Path[] gPaths;

    /** Tiny SVG path parser for the absolute commands used above (M L H V C Z). */
    static Path parse(String d) {
        Path p = new Path();
        int i = 0, n = d.length();
        char cmd = 'M';
        float x = 0, y = 0;
        float[] a = new float[6];
        while (i < n) {
            char ch = d.charAt(i);
            if (Character.isLetter(ch)) { cmd = ch; i++; if (cmd == 'Z' || cmd == 'z') { p.close(); } continue; }
            if (ch == ' ' || ch == ',') { i++; continue; }
            int cnt = cmd == 'C' ? 6 : (cmd == 'H' || cmd == 'V') ? 1 : 2;
            for (int k = 0; k < cnt; k++) {
                while (i < n && (d.charAt(i) == ' ' || d.charAt(i) == ',')) i++;
                int s = i;
                if (i < n && (d.charAt(i) == '-' || d.charAt(i) == '+')) i++;
                boolean dot = false;
                while (i < n) {
                    char c2 = d.charAt(i);
                    if (Character.isDigit(c2)) i++;
                    else if (c2 == '.' && !dot) { dot = true; i++; }
                    else break;
                }
                a[k] = Float.parseFloat(d.substring(s, i));
            }
            switch (cmd) {
                case 'M': x = a[0]; y = a[1]; p.moveTo(x, y); cmd = 'L'; break;
                case 'L': x = a[0]; y = a[1]; p.lineTo(x, y); break;
                case 'H': x = a[0]; p.lineTo(x, y); break;
                case 'V': y = a[0]; p.lineTo(x, y); break;
                case 'C': p.cubicTo(a[0], a[1], a[2], a[3], a[4], a[5]); x = a[4]; y = a[5]; break;
                default: break;
            }
        }
        return p;
    }

    static synchronized Path[] gPaths() {
        if (gPaths == null) {
            Path[] r = new Path[G_PATHS.length];
            for (int k = 0; k < r.length; k++) r[k] = parse(G_PATHS[k]);
            gPaths = r;
        }
        return gPaths;
    }

    /** The official "G" scaled into a square (aspect kept). */
    public static final class GLogo extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        public GLogo(Context c) { super(c); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), m = Math.min(w, h);
            if (m <= 0) return;
            Path[] ps = gPaths();
            cv.save();
            cv.translate((w - m) / 2f, (h - m) / 2f);
            cv.scale(m / 20f, m / 20f);
            p.setStyle(Paint.Style.FILL);
            for (int k = 0; k < ps.length; k++) { p.setColor(G_COLORS[k]); cv.drawPath(ps[k], p); }
            cv.restore();
        }
    }

    /** Pill background: fill + 1px (scaled) stroke inside. */
    static final class GBg extends Drawable {
        final int fill, stroke; final float sw;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        GBg(boolean dark, float sw) { fill = dark ? 0xFF131314 : 0xFFFFFFFF; stroke = dark ? 0xFF8E918F : 0xFF747775; this.sw = sw; }
        @Override public void draw(Canvas cv) {
            RectF r = new RectF(getBounds());
            float rad = r.height() / 2f;
            p.setStyle(Paint.Style.FILL); p.setColor(fill);
            cv.drawRoundRect(r, rad, rad, p);
            r.inset(sw / 2f, sw / 2f);
            rad = r.height() / 2f;
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setColor(stroke);
            cv.drawRoundRect(r, rad, rad, p);
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(android.graphics.ColorFilter f) {}
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /**
     * Official-style "Masuk dengan Google" pill. heightPx = button height; logo = 20/40 of it, 10/40 gap after the logo,
     * text 14/40 (Google Sans Medium is not bundled -> sans-serif-medium = Roboto Medium, the font of the older guideline).
     */
    public static LinearLayout googleButton(Context c, boolean dark, int heightPx, View.OnClickListener click) {
        float u = heightPx / 40f;
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER);
        b.setBackground(new GBg(dark, Math.max(1f, u)));
        b.setPadding(Math.round(12 * u), 0, Math.round(12 * u), 0);
        GLogo g = new GLogo(c);
        b.addView(g, new LinearLayout.LayoutParams(Math.round(20 * u), Math.round(20 * u)));
        TextView tx = new TextView(c);
        tx.setText(t("wl_google"));
        tx.setTextColor(dark ? 0xFFE3E3E3 : 0xFF1F1F1F);
        tx.setTextSize(TypedValue.COMPLEX_UNIT_PX, 14 * u);
        tx.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tx.setIncludeFontPadding(false);
        tx.setSingleLine(true);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.leftMargin = Math.round(10 * u);
        b.addView(tx, tl);
        b.setContentDescription(t("wl_google"));
        b.setClickable(true);
        b.setFocusable(true);
        if (click != null) b.setOnClickListener(click);
        return b;
    }

    /** Secondary "Masuk sebagai tamu" pill (outlined, NovarioN red on the cream welcome). */
    public static TextView guestButton(Context c, int heightPx, int color, View.OnClickListener click) {
        float u = heightPx / 40f;
        TextView b = new TextView(c);
        b.setText(t("gs137_btn"));
        b.setTextColor(color);
        b.setTextSize(TypedValue.COMPLEX_UNIT_PX, 14 * u);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        b.setSingleLine(true);
        GradientDrawable g = new Nv225Gd();
        g.setColor(0x00000000);
        g.setCornerRadius(heightPx / 2f);
        g.setStroke(Math.max(1, Math.round(1.2f * u)), color);
        b.setBackground(g);
        b.setClickable(true);
        b.setFocusable(true);
        if (click != null) b.setOnClickListener(click);
        return b;
    }
}
