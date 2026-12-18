package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;
import java.util.TimeZone;
import java.util.TreeSet;

/**
 * NovarioN 1.10 vc47 "st" (task 9, Nova 2026-12-11 07:35 + 07:38).
 *  (a) White Holes "Klaim" button for the White Holes tile (all users; decision in Nv147StPure, grant in Nv134.grantWH).
 *  (b) "Atur runtutan (uji)": ONLY the ∞ account (Nv122Id.isAdmin, never guests). Sets the app's own streak to N with
 *      today = day N by writing synthetic listening days into the existing "extra listening days" store
 *      (prefs nv139sync/days — the same store the streak hook Nv139Sync.days and the Google sync upload read), so
 *      the normal sync uploads it later. Nothing is written to Firebase from here. "Kembalikan" removes exactly the
 *      days this tool added. Recoveries/flames are NOT hand-set: Nv134.left recomputes them from the new run.
 */
final class Nv147St {
    private Nv147St() {}

    static final String TAG = NvCtx.TAG;
    static final String K_SYN = "st147_syn", K_N = "st147_n", K_DAY = "st147_day", K_FROM_BK = "st147_from_bk";
    static final Object LOCK = new Object();

    static {
        Nv105T.p("st147_title", "Set streak (test)", "Atur runtutan (uji)", "Définir la série (test)", "Sorozat beállítása (teszt)", "連続記録を設定（テスト）", "設定連續紀錄（測試）");
        Nv105T.p("st147_badge", "TEST", "UJI", "TEST", "TESZT", "テスト", "測試");
        Nv105T.p("st147_sub", "Only visible to the \u221E account. Writes local listening days so today is day N; listening tomorrow makes N+1.",
                "Hanya terlihat oleh akun \u221E. Menulis hari dengar lokal sehingga hari ini = hari ke-N; mendengarkan besok jadi N+1.",
                "Visible uniquement pour le compte \u221E. Écrit des jours d'écoute locaux : aujourd'hui = jour N, écouter demain donne N+1.",
                "Csak a \u221E fiók látja. Helyi hallgatási napokat ír: ma = N. nap, holnapi hallgatással N+1.",
                "\u221E アカウントにのみ表示。ローカルの再生日を書き込み、今日 = N 日目、明日再生すると N+1。",
                "僅 \u221E 帳號可見。寫入本機收聽日，今天 = 第 N 天，明天收聽即為 N+1。");
        Nv105T.p("st147_days", "Days", "Hari", "Jours", "Nap", "日数", "天數");
        Nv105T.p("st147_apply", "Apply", "Terapkan", "Appliquer", "Alkalmaz", "適用", "套用");
        Nv105T.p("st147_restore", "Restore", "Kembalikan", "Restaurer", "Visszaállítás", "元に戻す", "還原");
        Nv105T.p("st147_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("st147_confirm_t", "Set streak to %1$d days?", "Atur runtutan jadi %1$d hari?", "Définir la série à %1$d jours ?", "Sorozat beállítása %1$d napra?", "連続記録を %1$d 日にしますか？", "將連續紀錄設為 %1$d 天？");
        Nv105T.p("st147_confirm", "Today becomes day %1$d (local test data). Listening tomorrow makes it day %2$d. Your real records stay and can be restored with Restore.",
                "Hari ini menjadi hari ke-%1$d (data uji lokal). Mendengarkan besok menjadikannya hari ke-%2$d. Data aslimu tetap ada dan bisa dikembalikan dengan Kembalikan.",
                "Aujourd'hui devient le jour %1$d (données de test locales). Écouter demain donne le jour %2$d. Vos vraies données restent et peuvent être restaurées.",
                "A mai nap lesz a(z) %1$d. nap (helyi tesztadat). Holnapi hallgatással %2$d. nap. A valódi adatok megmaradnak, visszaállíthatók.",
                "今日が %1$d 日目になります（ローカルのテストデータ）。明日再生すると %2$d 日目。実際の記録は残り、「元に戻す」で復元できます。",
                "今天將成為第 %1$d 天（本機測試資料）。明天收聽即為第 %2$d 天。真實紀錄保留，可用「還原」恢復。");
        Nv105T.p("st147_restore_t", "Restore the real streak?", "Kembalikan runtutan asli?", "Restaurer la vraie série ?", "Visszaállítod a valódi sorozatot?", "実際の連続記録に戻しますか？", "還原真實連續紀錄？");
        Nv105T.p("st147_restore_m", "Removes only the test days added here. White Holes stays if it was already claimed.",
                "Hanya menghapus hari uji yang ditambahkan di sini. White Holes tetap dimiliki kalau sudah diklaim.",
                "Supprime uniquement les jours de test ajoutés ici. White Holes reste si déjà réclamé.",
                "Csak az itt hozzáadott tesztnapokat törli. A már igényelt White Holes megmarad.",
                "ここで追加したテスト日だけを削除します。受け取り済みの White Holes はそのままです。",
                "只刪除在此新增的測試天數。已領取的 White Holes 會保留。");
        Nv105T.p("st147_done", "Streak set: %1$d days", "Runtutan diatur: %1$d hari", "Série définie : %1$d jours", "Sorozat beállítva: %1$d nap", "連続記録を設定: %1$d 日", "已設定連續紀錄：%1$d 天");
        Nv105T.p("st147_restored", "Real streak restored", "Runtutan asli dikembalikan", "Vraie série restaurée", "Valódi sorozat visszaállítva", "実際の連続記録に戻しました", "已還原真實連續紀錄");
        Nv105T.p("st147_bad", "Enter a number from 1 to 1000", "Masukkan angka 1–1000", "Saisissez un nombre de 1 à 1000", "Adj meg egy számot 1 és 1000 között", "1〜1000 の数字を入力", "請輸入 1–1000 的數字");
        Nv105T.p("st147_claim", "Claim", "Klaim", "Réclamer", "Igénylés", "受け取る", "領取");
        Nv105T.p("st147_window", "Can be claimed %1$s", "Bisa diklaim %1$s", "Réclamable %1$s", "Igényelhető: %1$s", "受け取り可能 %1$s", "可領取時間 %1$s");
        Nv105T.p("st147_checking", "Checking time\u2026", "Memeriksa waktu\u2026", "Vérification de l'heure\u2026", "Idő ellenőrzése\u2026", "時刻を確認中\u2026", "正在確認時間\u2026");
        Nv105T.p("st147_e_time", "Internet is needed to check the time. Try again.", "Perlu internet untuk cek waktu. Coba lagi.", "Internet requis pour vérifier l'heure. Réessayez.", "Az idő ellenőrzéséhez internet kell. Próbáld újra.", "時刻の確認にインターネットが必要です。もう一度お試しください。", "需要網路確認時間，請再試一次。");
        Nv105T.p("st147_e_day", "Today is not the claim day (check the phone's date and time).", "Hari ini bukan hari klaim (cek tanggal dan jam HP).", "Ce n'est pas le jour de réclamation (vérifiez la date et l'heure).", "Ma nem igénylési nap (ellenőrizd a dátumot és az időt).", "今日は受け取り日ではありません（日付と時刻を確認）。", "今天不是領取日（請檢查手機日期與時間）。");
        Nv105T.p("st147_e_no", "Not claimable today.", "Belum bisa diklaim hari ini.", "Pas réclamable aujourd'hui.", "Ma nem igényelhető.", "今日は受け取れません。", "今天無法領取。");
    }

    static String t(String k) { return Nv105T.t(k); }
    static SharedPreferences prefs() { return NvCtx.prefs(); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    /** ∞ account only; never guests. */
    static boolean visible() {
        try { return !Nv137Guest.isGuest() && Nv122Id.isAdmin(); } catch (Throwable t) { return false; }
    }

    static long today() { long n = System.currentTimeMillis(); return Math.floorDiv(n + TimeZone.getDefault().getOffset(n), 86400000L); }

    /** DataStore change -> ListeningStreakManager combine re-emits -> streak + Nv134.left recomputed (same trick as Nv139Sync). */
    static void kick() {
        NvUtil.NET.execute(new Runnable() { public void run() {
            try { NvDs.put(NvCtx.ctx(), "st147At", String.valueOf(System.currentTimeMillis())); } catch (Throwable t) { Log.w(TAG, "147 kick", t); }
        } });
    }

    static void toast(String s) { try { Toast.makeText(NvCtx.ctx(), s, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {} }

    // ================================================================== (a) Klaim
    static String windowText() {
        String z = "";
        try {
            TimeZone tz = TimeZone.getTimeZone(Nv134.lockedTz());
            z = tz.getDisplayName(tz.inDaylightTime(new java.util.Date()), TimeZone.SHORT, Locale.getDefault());
        } catch (Throwable ignored) {}
        return Nv105T.f("st147_window", "08:08\u201318:08" + (z.length() > 0 ? " " + z : ""));
    }

    static void claimToast(int code) {
        if (code == Nv147StPure.NO_TIME) toast(t("st147_e_time"));
        else if (code == Nv147StPure.BEFORE || code == Nv147StPure.AFTER) toast(windowText());
        else if (code == Nv147StPure.WRONG_DAY) toast(t("st147_e_day"));
        else if (code == Nv147StPure.NOT_ELIGIBLE) toast(t("st147_e_no"));
    }

    /** Inside the White Holes tile: active "Klaim" (state OK) or disabled "Klaim" + window text. */
    static View claimButton(final Context c, int state, final Nv134.Gallery g) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(0, dp(c, 8), 0, 0);
        int card = Nv110Lib.cardC(c), fg2 = Nv111.onV(card);
        final int acc = Nv110Lib.acc() | 0xFF000000;
        final TextView b = new TextView(c);
        b.setText(t("st147_claim"));
        b.setTextSize(14.5f); b.setTypeface(Typeface.DEFAULT_BOLD); b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 22), dp(c, 8), dp(c, 22), dp(c, 8));
        GradientDrawable bg = new Nv225Gd(); bg.setCornerRadius(dp(c, 20));
        final boolean on = state == Nv147StPure.OK;
        if (on) { bg.setColor(acc); b.setTextColor(Nv111.on(acc)); }
        else { bg.setColor(0x00000000); bg.setStroke(dp(c, 1), fg2); b.setTextColor(fg2); b.setAlpha(0.55f); }
        b.setBackground(bg);
        b.setEnabled(on);
        if (on) b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            b.setEnabled(false);
            b.setText(t("st147_checking"));
            Nv134.claim(new Runnable() { public void run() { try { if (g != null) g.rebind(); } catch (Throwable ignored) {} } });
        } });
        box.addView(b, new LinearLayout.LayoutParams(-2, -2));
        if (!on) {
            TextView w = new TextView(c);
            w.setText(windowText());
            w.setTextSize(11.5f); w.setTextColor(fg2); w.setGravity(Gravity.CENTER);
            w.setPadding(0, dp(c, 4), 0, 0);
            box.addView(w, new LinearLayout.LayoutParams(-1, -2));
        }
        return box;
    }

    // ================================================================== (b) Atur runtutan (uji)
    static boolean hasBackup() { String s = prefs().getString(K_SYN, ""); return s != null && s.length() > 0; }

    static View panel(final Context c, final Nv134.Gallery g) {
        int card = Nv110Lib.cardC(c), fg = Nv111.on(card), fg2 = Nv111.onV(card);
        final int acc = Nv110Lib.acc() | 0xFF000000;
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        GradientDrawable bg = new Nv225Gd();
        bg.setColor(card); bg.setCornerRadius(dp(c, 18));
        bg.setStroke(dp(c, 1.5f), acc, dp(c, 6), dp(c, 4));   // dashed = clearly a test tool
        v.setBackground(bg);

        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(c);
        title.setText(t("st147_title")); title.setTextSize(14f); title.setTypeface(Typeface.DEFAULT_BOLD); title.setTextColor(fg);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView badge = new TextView(c);
        badge.setText(t("st147_badge")); badge.setTextSize(10.5f); badge.setTypeface(Typeface.DEFAULT_BOLD); badge.setTextColor(acc);
        badge.setPadding(dp(c, 8), dp(c, 2), dp(c, 8), dp(c, 2));
        GradientDrawable bb = new Nv225Gd(); bb.setCornerRadius(dp(c, 10)); bb.setStroke(dp(c, 1), acc);
        badge.setBackground(bb);
        head.addView(badge);
        v.addView(head);

        TextView sub = new TextView(c);
        sub.setText(t("st147_sub")); sub.setTextSize(11.5f); sub.setTextColor(fg2);
        sub.setPadding(0, dp(c, 4), 0, dp(c, 8));
        v.addView(sub);

        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        final EditText num = new EditText(c);
        num.setInputType(InputType.TYPE_CLASS_NUMBER);
        num.setText(String.valueOf(prefs().getInt(K_N, 136)));
        num.setSingleLine(true); num.setTextSize(15f); num.setTextColor(fg); num.setHintTextColor(fg2);
        num.setHint(t("st147_days")); num.setGravity(Gravity.CENTER);
        num.setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6));
        GradientDrawable nb = new Nv225Gd(); nb.setCornerRadius(dp(c, 12)); nb.setStroke(dp(c, 1), fg2);
        num.setBackground(nb);
        row.addView(num, new LinearLayout.LayoutParams(dp(c, 84), -2));
        TextView ap = pill(c, t("st147_apply"), acc, true);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-2, -2); al.leftMargin = dp(c, 10);
        row.addView(ap, al);
        if (hasBackup()) {
            TextView rs = pill(c, t("st147_restore"), fg2, false);
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-2, -2); rl.leftMargin = dp(c, 8);
            row.addView(rs, rl);
            rs.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { confirmRestore(c, g); } });
        }
        v.addView(row);
        ap.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
            int n = Nv147StPure.parseN(String.valueOf(num.getText()));
            if (n < 1) { toast(t("st147_bad")); return; }
            confirmApply(c, n, g);
        } });
        return v;
    }

    static TextView pill(Context c, String s, int col, boolean filled) {
        TextView b = new TextView(c);
        b.setText(s); b.setTextSize(13.5f); b.setTypeface(Typeface.DEFAULT_BOLD); b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 16), dp(c, 8), dp(c, 16), dp(c, 8));
        GradientDrawable d = new Nv225Gd(); d.setCornerRadius(dp(c, 18));
        if (filled) { d.setColor(col); b.setTextColor(Nv111.on(col)); } else { d.setStroke(dp(c, 1), col); b.setTextColor(col); }
        b.setBackground(d);
        return b;
    }

    static Context dlgCtx(Context c) { if (c instanceof Activity) return c; Activity a = NvCtx.activity(); return a != null ? a : c; }

    static void confirmApply(final Context c, final int n, final Nv134.Gallery g) {
        try {
            new AlertDialog.Builder(dlgCtx(c)).setTitle(Nv105T.f("st147_confirm_t", n)).setMessage(Nv105T.f("st147_confirm", n, n + 1))
                    .setNegativeButton(t("st147_cancel"), null)
                    .setPositiveButton(t("st147_apply"), new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) { apply(n, g); } })
                    .show();
        } catch (Throwable e) { Log.w(TAG, "147 confirm", e); }
    }

    static void confirmRestore(final Context c, final Nv134.Gallery g) {
        try {
            new AlertDialog.Builder(dlgCtx(c)).setTitle(t("st147_restore_t")).setMessage(t("st147_restore_m"))
                    .setNegativeButton(t("st147_cancel"), null)
                    .setPositiveButton(t("st147_restore"), new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) { restore(g); } })
                    .show();
        } catch (Throwable e) { Log.w(TAG, "147 confirm", e); }
    }

    static TreeSet<Long> eventDays() {
        TreeSet<Long> s = new TreeSet<Long>();
        try { for (String[] r : Nv120.q("SELECT DISTINCT timestamp / 86400000 FROM event")) s.add(Nv139Sync.l(r[0])); } catch (Throwable t) { Log.w(TAG, "147 ev", t); }
        return s;
    }

    static void after(final Nv134.Gallery g, final String msg) {
        kick();
        NvUtil.MAIN.post(new Runnable() { public void run() { toast(msg); } });
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() { try { if (g != null) g.rebind(); } catch (Throwable ignored) {} } }, 1500);
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() { try { if (g != null) g.rebind(); } catch (Throwable ignored) {} } }, 4000);
    }

    static void apply(final int n, final Nv134.Gallery g) {
        if (!visible()) return;   // re-check at the moment of writing
        NvUtil.NET.execute(new Runnable() { public void run() {
            try {
                int exp;
                synchronized (LOCK) {
                    SharedPreferences sp = Nv139Sync.sp();
                    long td = today();
                    Nv147StPure.Applied a = Nv147StPure.apply(Nv139Sync.rangesToDays(sp.getString("days", "")),
                            Nv139Sync.rangesToDays(prefs().getString(K_SYN, "")), td, n);
                    long from = Nv139Guest.startDay();
                    if (from > td - n + 1) {   // ex-guest start day would cut the run: keep the old value for Kembalikan
                        if (!prefs().contains(K_FROM_BK)) prefs().edit().putLong(K_FROM_BK, from).commit();
                        Nv139Guest.clearStart();
                    }
                    sp.edit().putString("days", Nv139Sync.days2ranges(a.extra, 3000)).commit();
                    Nv139Sync.EXTRA = null;
                    prefs().edit().putString(K_SYN, Nv139Sync.days2ranges(a.syn, 3000)).putInt(K_N, n).putLong(K_DAY, td).commit();
                    TreeSet<Long> all = eventDays(); all.addAll(a.extra);
                    exp = Nv147StPure.streak(all, td);
                }
                Log.i(TAG, "147 st set " + n + " -> " + exp);
                after(g, Nv105T.f("st147_done", exp));
            } catch (Throwable t) { Log.w(TAG, "147 apply", t); }
        } });
    }

    static void restore(final Nv134.Gallery g) {
        NvUtil.NET.execute(new Runnable() { public void run() {
            try {
                synchronized (LOCK) {
                    SharedPreferences sp = Nv139Sync.sp();
                    TreeSet<Long> r = Nv147StPure.restore(Nv139Sync.rangesToDays(sp.getString("days", "")),
                            Nv139Sync.rangesToDays(prefs().getString(K_SYN, "")));
                    sp.edit().putString("days", Nv139Sync.days2ranges(r, 3000)).commit();
                    Nv139Sync.EXTRA = null;
                    SharedPreferences.Editor e = prefs().edit().remove(K_SYN).remove(K_DAY);
                    if (prefs().contains(K_FROM_BK)) e.putLong(Nv139Guest.K_FROM, prefs().getLong(K_FROM_BK, 0L)).remove(K_FROM_BK);
                    e.commit();
                }
                after(g, t("st147_restored"));
            } catch (Throwable t) { Log.w(TAG, "147 restore", t); }
        } });
    }
}
