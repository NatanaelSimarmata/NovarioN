package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import com.metrolist.music.ui.component.BottomSheetState;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;


public final class Nv158Set {
    private Nv158Set() {}

    static final String TAG = "NvSet158";
    static final String K_HAS = "nv158_pre_has", K_PRE_SIZE = "nv158_pre_size";
    static final String K_PRE_LEGACY85 = "nv158_pre_legacy85";
    static final String K_PRE_WAVES = "nv158_pre_waves", K_PRE_DI = "nv158_pre_di";
    static final String SUPPORT = "novarion-support@googlegroups.com";

    static {
        Nv105T.p("set158_locked", "Locked in Efficient mode", "Terkunci di Mode Efisien", "Verrouillé en mode Économe", "Takarékos módban zárolva", "省電力モードでロック中", "省電模式下已鎖定");
        Nv105T.p("set158_locked_d", "Efficient mode locks this. Switch Mode to Neutral to change it again.",
                "Mode Efisien mengunci ini. Ganti Mode ke Netral untuk mengubahnya lagi.",
                "Le mode Économe verrouille ceci. Passez en mode Neutre pour le modifier.",
                "A Takarékos mód zárolja ezt. Válts Semleges módra a módosításhoz.",
                "省電力モードでロックされています。変更するには標準モードに切り替えてください。",
                "省電模式已鎖定此項。切換到標準模式即可再次更改。");
        Nv105T.p("set158_report", "Report a problem", "Laporkan masalah", "Signaler un problème", "Probléma jelentése", "問題を報告", "回報問題");
        Nv105T.p("set158_report_d", "Email us — app version and phone are filled in for you",
                "Kirim email ke kami — versi aplikasi dan HP sudah terisi otomatis",
                "Écrivez-nous — la version et le téléphone sont déjà remplis",
                "Írj nekünk — a verzió és a telefon már ki van töltve",
                "メールでお知らせください（バージョンと端末は入力済み）",
                "寄信給我們——版本與手機資訊已自動填好");
        Nv105T.p("set158_report_subj", "[NovarioN] Problem report — version %1$s", "[NovarioN] Laporan masalah — versi %1$s",
                "[NovarioN] Signalement de problème — version %1$s", "[NovarioN] Problémajelentés — %1$s verzió",
                "[NovarioN] 問題の報告 — バージョン %1$s", "[NovarioN] 問題回報 — 版本 %1$s");
        Nv105T.p("set158_report_body", "Hi NovarioN team,\n\nProblem:\n(describe what happened)\n\nSteps to reproduce:\n1. \n2. \n\n—\nApp version: %1$s\nPhone: %2$s\nAndroid: %3$s\n",
                "Halo tim NovarioN,\n\nMasalah:\n(jelaskan yang terjadi)\n\nLangkah untuk memunculkan lagi:\n1. \n2. \n\n—\nVersi aplikasi: %1$s\nHP: %2$s\nAndroid: %3$s\n",
                "Bonjour l'équipe NovarioN,\n\nProblème :\n(décrivez ce qui s'est passé)\n\nÉtapes pour reproduire :\n1. \n2. \n\n—\nVersion de l'app : %1$s\nTéléphone : %2$s\nAndroid : %3$s\n",
                "Szia NovarioN csapat,\n\nProbléma:\n(írd le, mi történt)\n\nÚjra előidézés lépései:\n1. \n2. \n\n—\nAlkalmazásverzió: %1$s\nTelefon: %2$s\nAndroid: %3$s\n",
                "NovarioN チームへ\n\n問題：\n（何が起きたか書いてください）\n\n再現手順：\n1. \n2. \n\n—\nアプリのバージョン：%1$s\n端末：%2$s\nAndroid：%3$s\n",
                "NovarioN 團隊您好，\n\n問題：\n（請說明發生了什麼）\n\n重現步驟：\n1. \n2. \n\n—\n應用程式版本：%1$s\n手機：%2$s\nAndroid：%3$s\n");
        Nv105T.p("set158_no_mail", "No email app found. Write to novarion-support@googlegroups.com (address copied).",
                "Aplikasi email tidak ditemukan. Kirim ke novarion-support@googlegroups.com (alamat sudah disalin).",
                "Aucune app e-mail trouvée. Écrivez à novarion-support@googlegroups.com (adresse copiée).",
                "Nincs e-mail alkalmazás. Írj ide: novarion-support@googlegroups.com (cím másolva).",
                "メールアプリが見つかりません。novarion-support@googlegroups.com へ送ってください（アドレスをコピーしました）。",
                "找不到郵件應用程式。請寄至 novarion-support@googlegroups.com（地址已複製）。");
    }

    static String t(String k) { return Nv105T.t(k); }
    public static String lockedNote() { return t("set158_locked"); }
    public static void toastLocked() { try { NvUtil.toast(t("set158_locked_d")); } catch (Throwable ignored) {} }
    public static boolean locked() { return Nv158SetPure.locked(Nv157Mode.mode()); }


    public static boolean backEnabled(BottomSheetState s) {


        return Nv166Back.armed(s);
    }


    static SharedPreferences sp() { return NvCtx.prefs(); }

    static boolean hasSnapshot() {
        try { SharedPreferences p = sp(); return p != null && p.getBoolean(K_HAS, false); } catch (Throwable t) { return false; }
    }

    static boolean wavesOn() {
        try {
            Context c = NvCtx.ctx();
            Boolean b = c == null ? null : NvPrefs.bool(c, "nvWaves");
            return b == null || b.booleanValue();
        } catch (Throwable t) { return true; }
    }

    static boolean diOn() {
        try { SharedPreferences p = sp(); return p != null && p.getBoolean("di137_on", false); } catch (Throwable t) { return false; }
    }

    static void snapshot() {
        try {
            sp().edit()
                    .putInt(K_PRE_SIZE, Nv157Set.sizePct())
                    .putBoolean(K_PRE_LEGACY85, Nv157Set.legacy85())
                    .putBoolean(K_PRE_WAVES, wavesOn())
                    .putBoolean(K_PRE_DI, diOn())
                    .putBoolean(K_HAS, true)
                    .commit();
            Log.i(TAG, "snapshot size=" + Nv157Set.sizePct() + " waves=" + wavesOn() + " di=" + diOn());
        } catch (Throwable t) { Log.w(TAG, "snapshot", t); }
    }

    static void setWaves(final boolean on) {
        final Context c = NvCtx.ctx();
        if (c == null) return;
        try {
            NvUtil.NET.execute(new Runnable() { public void run() {
                try {
                    Map<String, Object> m = new LinkedHashMap<String, Object>();
                    m.put("nvWaves", Boolean.valueOf(on));
                    NvDs.put(c, m);
                    NvPrefs.invalidate();
                    try { NvVis.Out.check(); } catch (Throwable ignored) {}
                    try { NvVis.Engine.kick(); } catch (Throwable ignored) {}
                } catch (Throwable t) { Log.w(TAG, "waves " + on, t); }
            } });
        } catch (Throwable t) { Log.w(TAG, "waves", t); }
    }


    static void force() {
        setWaves(false);
        try { Nv137Di.modeForce(false); } catch (Throwable t) { Log.w(TAG, "di force", t); }
    }

    static void restore() {
        try {
            SharedPreferences p = sp();
            int size = Nv157SetPure.sizeOrDefault(p.getInt(K_PRE_SIZE, Nv157SetPure.SIZE_DEFAULT));
            boolean waves = p.getBoolean(K_PRE_WAVES, true);
            boolean di = p.getBoolean(K_PRE_DI, false);
            p.edit().putInt(Nv157Set.K_SIZE, size)
                    .putBoolean(Nv157Set.K_LEGACY85, p.getBoolean(K_PRE_LEGACY85, false))
                    .putBoolean(K_HAS, false).apply();
            setWaves(waves);
            try { Nv137Di.modeForce(di); } catch (Throwable t) { Log.w(TAG, "di restore", t); }
            Log.i(TAG, "restored size=" + size + " waves=" + waves + " di=" + di);
        } catch (Throwable t) { Log.w(TAG, "restore", t); }
    }


    public static void setMode(Activity a, int newMode) {
        int old = Nv157Mode.mode();
        int act = Nv158SetPure.transition(old, newMode, hasSnapshot());
        if (act == Nv158SetPure.ACT_SAVE_AND_FORCE) snapshot();
        Nv159Set.beforeMode(old, newMode);
        Nv157Mode.set(newMode);
        Nv174Ui.applyModePreset(newMode);
        if (act == Nv158SetPure.ACT_SAVE_AND_FORCE) force();
        else if (act == Nv158SetPure.ACT_RESTORE) restore();
        Nv159Set.afterMode(a, old, newMode);
        try { if (a != null) Nv157Mode.apply(a); } catch (Throwable t) { Log.w(TAG, "apply", t); }
        Nv157Set.changed();
        Nv157Set.relock();
    }


    public static void init(Context c) {
        try {
            Nv157Set.migrate164();
            int act = Nv158SetPure.startAction(Nv157Mode.mode(), hasSnapshot());
            if (act == Nv158SetPure.ACT_SAVE_AND_FORCE) { snapshot(); force(); }
            else if (act == Nv158SetPure.ACT_FORCE_ONLY) force();
            if (locked()) Nv174Ui.applyModePreset(Nv157SetPure.EFISIEN);
            Nv159Set.init(c);
        } catch (Throwable t) { Log.w(TAG, "init", t); }
    }


    public static void lock(Context ctx, Map<String, Object> m) {
        if (!locked() || ctx == null || m == null) return;
        Boolean cur = null;
        try { cur = NvPrefs.bool(ctx, "nvWaves"); } catch (Throwable ignored) {}
        if (cur == null || cur.booleanValue()) m.put("nvWaves", Boolean.FALSE);
    }


    public static boolean lockRows(List<Object> out) {
        if (out == null || !locked()) return false;
        try {
            for (int i = 0; i < out.size(); i++) {
                Object o = out.get(i);
                if (!(o instanceof Material3SettingsItem)) continue;
                final Material3SettingsItem it = (Material3SettingsItem) o;
                if (!Nv109W.isWavesTitle(it.title)) continue;
                Function2 desc = new Function2() {
                    public Object invoke(Object c, Object x) {
                        com.novarion.app.nvc.NvC.text(lockedNote(), (androidx.compose.runtime.Composer) c);
                        return Unit.INSTANCE;
                    }
                };
                out.set(i, new Material3SettingsItem(it.icon, it.title, desc, (ComposableLambdaImpl) null,
                        false, false, false, new Function0() {
                            public Object invoke() { toastLocked(); return Unit.INSTANCE; }
                        }, 0));
                return true;
            }
        } catch (Throwable t) { Log.w(TAG, "lockRows", t); }
        return false;
    }


    public static AlertDialog.Builder builder(Context c) {
        boolean dark = true;
        try { dark = Nv120.th(c).dark; } catch (Throwable ignored) {}
        return new AlertDialog.Builder(c, dark ? android.R.style.Theme_Material_Dialog_Alert
                : android.R.style.Theme_Material_Light_Dialog_Alert);
    }


    public static AlertDialog showThemed(AlertDialog d, Context c) {
        try {
            d.show();
            Nv120.Th th = Nv120.th(c);
            Window w = d.getWindow();
            if (w != null) w.setBackgroundDrawable(Nv120.box(th.card, Nv120.dp(c, 24), th.line | 0x40000000, Math.max(1, Nv120.dp(c, 1))));
            int[] btns = {DialogInterface.BUTTON_POSITIVE, DialogInterface.BUTTON_NEGATIVE, DialogInterface.BUTTON_NEUTRAL};
            for (int b : btns) {
                android.widget.Button btn = d.getButton(b);
                if (btn != null) btn.setTextColor(th.accFg);
            }
        } catch (Throwable t) { Log.w(TAG, "showThemed", t); try { d.show(); } catch (Throwable ignored) {} }
        return d;
    }


    public static void choice(final Activity a, String title, final String[] titles, final String[] subs,
                              final int selected, final DialogInterface.OnClickListener cb) {
        if (a == null || titles == null) return;
        try {
            final Nv120.Th th = Nv120.th(a);
            LinearLayout col = Nv120Pl.col(a);
            col.setPadding(0, Nv120.dp(a, 10), 0, Nv120.dp(a, 18));
            View handle = new View(a);
            handle.setBackground(Nv120.box(Nv120.alpha(th.fg2, 0x66), Nv120.dp(a, 3), 0, 0));
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(Nv120.dp(a, 36), Nv120.dp(a, 4));
            hl.gravity = Gravity.CENTER_HORIZONTAL;
            hl.bottomMargin = Nv120.dp(a, 14);
            col.addView(handle, hl);
            if (title != null) {
                TextView tt = Nv120.tv(a, title, 19f, th.fg, true);
                tt.setPadding(Nv120.dp(a, 20), 0, Nv120.dp(a, 20), Nv120.dp(a, 10));
                col.addView(tt);
            }
            final Dialog[] dlg = new Dialog[1];
            for (int i = 0; i < titles.length; i++) {
                final int idx = i;
                LinearLayout row = new LinearLayout(a);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(Nv120.dp(a, 20), Nv120.dp(a, 13), Nv120.dp(a, 20), Nv120.dp(a, 13));
                row.setMinimumHeight(Nv120.dp(a, Nv174Ui.minRowDp()));
                row.setContentDescription(titles[i]);
                if (idx == selected) row.setBackground(Nv120.box(th.card2, Nv120.dp(a, 16), 0, 0));
                LinearLayout tx = Nv120Pl.col(a);
                tx.addView(Nv120.tv(a, titles[i], 16f, th.fg, idx == selected));
                if (subs != null && i < subs.length && subs[i] != null && subs[i].length() > 0) {
                    TextView sub = Nv120.tv(a, subs[i], 13.5f, th.fg2, false);
                    sub.setLineSpacing(0, 1.2f);
                    sub.setPadding(0, Nv120.dp(a, 2), 0, 0);
                    tx.addView(sub);
                }
                row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
                if (idx == selected) row.addView(Nv120.tv(a, "✓", 18f, th.accFg, true));
                row.setClickable(true);
                row.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        Nv174Ui.haptic(v);
                        Nv120Pl.dismiss(dlg[0]);
                        if (cb != null) cb.onClick(null, idx);
                    }
                });
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
                rl.leftMargin = Nv120.dp(a, 8);
                rl.rightMargin = Nv120.dp(a, 8);
                col.addView(row, rl);
            }
            dlg[0] = Nv120Pl.sheet(a, th, col);
            dlg[0].show();
        } catch (Throwable t) { Log.w(TAG, "choice", t); }
    }


    static String version() {
        try { return Nv135Ver.name(); } catch  (Throwable t) { return "-"; }
    }

    static String model() {
        String m = (Build.MANUFACTURER == null ? "" : Build.MANUFACTURER) + " " + (Build.MODEL == null ? "" : Build.MODEL);
        return m.trim().length() == 0 ? "-" : m.trim();
    }

    public static void report(Context c) {
        if (c == null) return;
        String subj = Nv158SetPure.reportSubject(t("set158_report_subj"), version());
        String body = Nv158SetPure.reportBody(t("set158_report_body"), version(), model(),
                Build.VERSION.RELEASE == null ? "-" : Build.VERSION.RELEASE);
        try {
            Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + SUPPORT));
            i.putExtra(Intent.EXTRA_SUBJECT, subj);
            i.putExtra(Intent.EXTRA_TEXT, body);
            if (!(c instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Throwable t) {
            Log.w(TAG, "report mail", t);
            try {
                ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("NovarioN", SUPPORT));
            } catch (Throwable ignored) {}
            try { NvUtil.toast(t("set158_no_mail")); } catch (Throwable ignored) {}
        }
    }


    public static View reportRow(final Context c) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        int dp = Math.round(c.getResources().getDisplayMetrics().density);
        r.setPadding(16 * dp, 12 * dp, 16 * dp, 12 * dp);
        GradientDrawable g = new Nv225Gd();
        g.setColor(0xB0121530);
        g.setCornerRadius(20 * dp);
        g.setStroke(Math.max(1, dp), 0x553F5BFF);
        r.setBackground(g);
        TextView ic = new TextView(c);
        ic.setText("✉");
        ic.setTextSize(24f);
        ic.setTextColor(0xFF9FB4FF);
        ic.setGravity(Gravity.CENTER);
        r.addView(ic, new LinearLayout.LayoutParams(46 * dp, 46 * dp));
        LinearLayout tx = new LinearLayout(c);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView t1 = new TextView(c);
        t1.setText(t("set158_report"));
        t1.setTextSize(17f);
        t1.setTextColor(0xFFFFFFFF);
        tx.addView(t1);
        TextView t2 = new TextView(c);
        t2.setText(t("set158_report_d"));
        t2.setTextSize(14f);
        t2.setTextColor(0xFFA9AED6);
        tx.addView(t2);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.leftMargin = 18 * dp;
        r.addView(tx, tl);
        TextView chev = new TextView(c);
        chev.setText("›");
        chev.setTextSize(28f);
        chev.setTextColor(0xFFFFFFFF);
        r.addView(chev);
        r.setClickable(true);
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { report(v.getContext()); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = 10 * dp;
        r.setLayoutParams(lp);
        return r;
    }
}
