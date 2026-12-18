package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN 1.23 vc23 C12 (Nova 2026-12-11 22:32): "Perbarui data" in Akun NovarioN › Akun Google (below
 * "Tertaut dengan Google ✓" + e-mail, Google-linked accounts only; guests see nothing).
 *  - button: uploads all synced parts now (Nv139Sync.upload), disabled + stage text while running (no double run)
 *  - "Terakhir diperbarui: <date time>" (local time, 6 languages)
 *  - subtle reminder line when not updated for 7+ days / never; at most one reminder toast per 7 days on opening the page
 *  - hint when the previous upload was cut off by a process death
 * The automatic background upload is OFF (Nv139Sync); restore on login stays automatic.
 *
 * 309 (Nova 2026-12-17 13:19): opt-in "Otomatis" switch under Perbarui data (default OFF, per Google account).
 * When on, one period choice shows (Perhari / Mingguan / Bulanan, remembered). The schedule is checked on the
 * existing app-open/background lifecycle (Nv139Sync.foreground/background, no new permission, no exact alarm);
 * when due it runs the exact same press() upload path (Nv139Sync.upload, all its merge/empty guards intact),
 * silently, and writes the same "Terakhir diperbarui" stamp. Manual button unchanged.
 */
public final class Nv152Sync {
    private Nv152Sync() {}

    static final String TAG = "Nv152Sync";

    static {
        Nv105T.p("sync152_btn", "Update data", "Perbarui data", "Mettre à jour les données", "Adatok frissítése", "データを更新", "更新資料");
        Nv105T.p("sync152_st1", "Checking…", "Memeriksa…", "Vérification…", "Ellenőrzés…", "確認中…", "檢查中…");
        Nv105T.p("sync152_st2", "Collecting data…", "Mengumpulkan data…", "Collecte des données…", "Adatok összegyűjtése…", "データを収集中…", "收集資料中…");
        Nv105T.p("sync152_st3", "Uploading…", "Mengunggah…", "Envoi…", "Feltöltés…", "アップロード中…", "上載中…");
        Nv105T.p("sync152_last", "Last updated: %s", "Terakhir diperbarui: %s", "Dernière mise à jour : %s", "Utoljára frissítve: %s", "最終更新：%s", "最後更新：%s");
        Nv105T.p("sync152_never", "Not updated yet", "Belum pernah diperbarui", "Jamais mis à jour", "Még nem volt frissítve", "まだ更新されていません", "仲未更新過");
        Nv105T.p("sync152_old", "Not updated for %d days — tap Update data to save it to your Google account.",
                "Belum diperbarui %d hari — tekan Perbarui data agar tersimpan di akun Google.",
                "Pas de mise à jour depuis %d jours — touchez Mettre à jour les données pour l'enregistrer dans votre compte Google.",
                "%d napja nem frissült — koppints az Adatok frissítése gombra a Google-fiókba mentéshez.",
                "%d日間更新されていません。「データを更新」をタップして Google アカウントに保存してください。",
                "已經 %d 日冇更新 — 撳「更新資料」儲存到 Google 帳戶。");
        Nv105T.p("sync152_first", "Your data isn't saved to your Google account yet — tap Update data.",
                "Datamu belum tersimpan di akun Google — tekan Perbarui data.",
                "Vos données ne sont pas encore enregistrées dans votre compte Google — touchez Mettre à jour les données.",
                "Az adataid még nincsenek a Google-fiókodban — koppints az Adatok frissítése gombra.",
                "データはまだ Google アカウントに保存されていません。「データを更新」をタップしてください。",
                "你嘅資料仲未儲存到 Google 帳戶 — 撳「更新資料」。");
        Nv105T.p("sync152_cut", "The last update was interrupted — tap Update data again.",
                "Pembaruan terakhir terputus — tekan Perbarui data lagi.",
                "La dernière mise à jour a été interrompue — touchez à nouveau Mettre à jour les données.",
                "Az utolsó frissítés megszakadt — koppints újra az Adatok frissítése gombra.",
                "前回の更新が中断されました。もう一度「データを更新」をタップしてください。",
                "上次更新中斷咗 — 請再撳「更新資料」。");
        Nv105T.p("sync152_ok", "Data updated in your Google account", "Data berhasil diperbarui ke akun Google", "Données mises à jour dans votre compte Google",
                "Adatok frissítve a Google-fiókodban", "Google アカウントのデータを更新しました", "已更新 Google 帳戶嘅資料");
        Nv105T.p("sync152_offline", "No internet connection. Connect and try again.", "Tidak ada koneksi internet. Sambungkan lalu coba lagi.",
                "Pas de connexion Internet. Connectez-vous puis réessayez.", "Nincs internetkapcsolat. Csatlakozz, majd próbáld újra.",
                "インターネットに接続されていません。接続してからもう一度お試しください。", "冇網絡連線。請連線後再試。");
        Nv105T.p("sync152_net", "Couldn't reach the server. Check your connection and try again.", "Tidak bisa menghubungi server. Periksa koneksi lalu coba lagi.",
                "Impossible de joindre le serveur. Vérifiez votre connexion et réessayez.", "Nem sikerült elérni a szervert. Ellenőrizd a kapcsolatot, és próbáld újra.",
                "サーバーに接続できませんでした。接続を確認してもう一度お試しください。", "連唔到伺服器。請檢查網絡再試。");
        Nv105T.p("sync152_rules", "The server refused the update. Try again later.", "Server menolak pembaruan. Coba lagi nanti.",
                "Le serveur a refusé la mise à jour. Réessayez plus tard.", "A szerver elutasította a frissítést. Próbáld újra később.",
                "サーバーが更新を拒否しました。後でもう一度お試しください。", "伺服器拒絕咗更新。請稍後再試。");
        Nv105T.p("sync152_busy", "The server is busy. Try again in a few minutes.", "Server sedang sibuk. Coba lagi beberapa menit lagi.",
                "Le serveur est occupé. Réessayez dans quelques minutes.", "A szerver foglalt. Próbáld újra pár perc múlva.",
                "サーバーが混み合っています。数分後にもう一度お試しください。", "伺服器繁忙。請過幾分鐘再試。");
        Nv105T.p("sync152_guest", "Link Google first to save your data.", "Tautkan Google dulu untuk menyimpan data.",
                "Associez d'abord Google pour enregistrer vos données.", "Előbb kapcsold össze a Google-fiókodat az adatok mentéséhez.",
                "データを保存するには、まず Google と連携してください。", "請先連結 Google 先可以儲存資料。");
        Nv105T.p("sync152_merge", "Your data is still being restored from the server. Try again in a moment.",
                "Data dari server masih dipulihkan. Coba lagi sebentar lagi.",
                "Vos données sont encore en cours de restauration depuis le serveur. Réessayez dans un instant.",
                "Az adataid visszaállítása a szerverről még folyamatban van. Próbáld újra kicsit később.",
                "サーバーからデータを復元中です。少ししてからもう一度お試しください。", "仲喺度由伺服器還原資料。請稍後再試。");
        Nv105T.p("sync152_err", "Update failed. Try again.", "Pembaruan gagal. Coba lagi.", "Échec de la mise à jour. Réessayez.",
                "A frissítés nem sikerült. Próbáld újra.", "更新に失敗しました。もう一度お試しください。", "更新失敗。請再試。");
        // r16 upload guard: empty local parts were not uploaded, so the server copy cannot be wiped
        Nv105T.p("sync152_guard", "Some data is empty on this phone, so it was NOT uploaded — your server copy is safe. Reopen the app / sign in again to restore it, then try again.",
                "Sebagian data kosong di HP ini, jadi TIDAK diunggah agar data di server tidak hilang. Buka lagi aplikasi / masuk ulang untuk memulihkannya, lalu coba lagi.",
                "Certaines données sont vides sur ce téléphone, elles n'ont donc PAS été envoyées — votre copie serveur est en sécurité. Rouvrez l'app / reconnectez-vous pour la restaurer, puis réessayez.",
                "Néhány adat üres ezen a telefonon, ezért NEM töltöttük fel — a szerveren lévő másolat biztonságban van. Nyisd meg újra az appot / jelentkezz be újra a visszaállításhoz, majd próbáld újra.",
                "このスマホで一部のデータが空のため、アップロードしませんでした。サーバーのコピーは安全です。アプリを開き直す／再ログインして復元してから、もう一度お試しください。",
                "呢部手機有啲資料係空嘅,所以冇上載 — 伺服器嘅副本好安全。請重新開 App / 再登入嚟還原,然後再試。");
        // 309 Otomatis (opt-in automatic Perbarui data)
        Nv105T.p("sync309_auto", "Automatic", "Otomatis", "Automatique", "Automatikus", "自動", "自動");
        Nv105T.p("sync309_auto_d", "Update Google data automatically on this schedule, checked when the app opens",
                "Perbarui data Google secara otomatis sesuai jadwal ini, dicek saat aplikasi dibuka",
                "Mettre à jour les données Google automatiquement selon ce rythme, vérifié à l'ouverture de l'app",
                "A Google-adatok automatikus frissítése e szerint az ütemezés szerint, az app megnyitásakor ellenőrizve",
                "この間隔で Google データを自動更新します。アプリを開いたときに確認します",
                "按呢個時間表自動更新 Google 資料,開 App 嗰陣檢查");
        Nv105T.p("sync309_daily", "Daily", "Perhari", "Quotidien", "Napi", "毎日", "每日");
        Nv105T.p("sync309_weekly", "Weekly", "Mingguan", "Hebdomadaire", "Heti", "毎週", "每週");
        Nv105T.p("sync309_monthly", "Monthly", "Bulanan", "Mensuel", "Havi", "毎月", "每月");
    }

    static String t(String k) { return Nv105T.t(k); }

    static final AtomicBoolean RUN = new AtomicBoolean();
    static volatile int stage;

    /** Views of the row currently on screen (the account page rebuilds itself on every onResume). */
    static final class Row {
        final WeakReference<Activity> a;
        TextView btn, info, warn;
        LinearLayout autoBox;          // 309 period chips, visible only while Otomatis is on
        TextView[] chips;
        int acc, cfg2;
        Row(Activity x) { a = new WeakReference<Activity>(x); }
    }
    static volatile WeakReference<Row> ROW;

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static boolean visibleFor() {
        try { return !Nv137Guest.isGuest(); } catch (Throwable t) { return false; }
    }

    /**
     * Called by Nv113Acct.build() inside the "Akun Google" card, right after the e-mail line, only in the linked branch.
     * cfg2 = secondary card text colour, acc = accent (same colours as Nv113Acct.desc / btn(filled)).
     */
    public static void addTo(Activity a, LinearLayout g, int cfg2, int acc) {
        try {
            if (a == null || g == null || !visibleFor()) return;
            Row r = new Row(a);
            r.acc = acc; r.cfg2 = cfg2;
            TextView b = new TextView(a);
            b.setTextSize(14f); b.setTypeface(Typeface.DEFAULT_BOLD); b.setGravity(Gravity.CENTER);
            b.setTextColor(Nv111.on(acc));
            b.setPadding(dp(a, 12), dp(a, 10), dp(a, 12), dp(a, 10));
            b.setBackground(Nv110Lib.box(a, acc, 14, 0));
            b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { press(v.getContext()); } });
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2); blp.topMargin = dp(a, 12);
            g.addView(b, blp);
            TextView info = new TextView(a);
            info.setTextSize(12.5f); info.setTextColor(cfg2); info.setGravity(Gravity.CENTER_HORIZONTAL);
            info.setPadding(0, dp(a, 6), 0, 0);
            g.addView(info, new LinearLayout.LayoutParams(-1, -2));
            TextView warn = new TextView(a);
            warn.setTextSize(12.5f); warn.setTextColor(acc); warn.setGravity(Gravity.CENTER_HORIZONTAL);
            warn.setPadding(0, dp(a, 2), 0, 0);
            g.addView(warn, new LinearLayout.LayoutParams(-1, -2));
            r.btn = b; r.info = info; r.warn = warn;
            addAuto(a, g, r);   // 309 Otomatis switch + period chips (below Terakhir diperbarui)
            ROW = new WeakReference<Row>(r);
            render(r);
            maybeToast(a);
            maybeAuto(a, 0);    // 309 opening this page is an app-open check too (gated: off/not due = no-op)
        } catch (Throwable t) { Log.w(TAG, "addTo", t); }
    }

    // ================================================================== 309 Otomatis (opt-in, default off)
    // Per Google account in the nv139sync store (same file as the last-updated stamp; a different account
    // never inherits the switch, and a Cadangkan restore cannot fake it). Keys: auto_on_<me>,
    // auto_period_<me> (1 daily / 2 weekly / 3 monthly), auto_try_<me> (last failed automatic attempt).
    static boolean autoOn() {
        try {
            String me = Nv139Sync.localMe();
            return me != null && Nv139Sync.sp().getBoolean("auto_on_" + me, false);
        } catch (Throwable t) { return false; }
    }

    static int autoPeriod() {
        try {
            String me = Nv139Sync.localMe();
            return Nv152SyncPure.autoPeriod(me == null ? 0 : Nv139Sync.sp().getInt("auto_period_" + me, 0));
        } catch (Throwable t) { return Nv152SyncPure.AUTO_DAILY; }
    }

    static void setAuto(boolean on, int period) {
        try {
            String me = Nv139Sync.localMe();
            if (me == null) return;
            SharedPreferences.Editor e = Nv139Sync.sp().edit().putBoolean("auto_on_" + me, on);
            if (period > 0) e.putInt("auto_period_" + me, Nv152SyncPure.autoPeriod(period));
            e.apply();
        } catch (Throwable t) { Log.w(TAG, "309 setAuto", t); }
    }

    /** Switch row "Otomatis" + description + period chips (chips only while the switch is on). */
    static void addAuto(final Activity a, LinearLayout g, final Row r) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2); rlp.topMargin = dp(a, 12);
        TextView nm = new TextView(a);
        nm.setText(t("sync309_auto")); nm.setTextSize(15f); nm.setTypeface(Typeface.DEFAULT_BOLD);
        nm.setTextColor(Nv110Lib.cfg(a));
        row.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
        Switch sw = new Switch(a);
        sw.setChecked(autoOn());
        sw.setContentDescription(t("sync309_auto"));
        try {   // same switch colours as Nv113Acct.styledSwitch (Mode Privat / Status aktivitas above)
            int[][] states = {{android.R.attr.state_checked}, {}};
            sw.setThumbTintList(new android.content.res.ColorStateList(states, new int[]{0xFFFFFFFF, 0xFFFFFFFF}));
            sw.setTrackTintList(new android.content.res.ColorStateList(states, new int[]{0xFF2EC4B6, 0xFFB9C4CC}));
        } catch (Throwable ignored) {}
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean on) {
                setAuto(on, on ? autoPeriod() : 0);   // turning on remembers the shown period (daily first time)
                if (r.autoBox != null) r.autoBox.setVisibility(on ? View.VISIBLE : View.GONE);
                renderChips(r);
            }
        });
        row.addView(sw);
        g.addView(row, rlp);
        TextView d = new TextView(a);
        d.setText(t("sync309_auto_d")); d.setTextSize(12.5f); d.setTextColor(r.cfg2);
        d.setPadding(0, dp(a, 2), 0, 0); d.setLineSpacing(0, 1.15f);
        g.addView(d, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(-1, -2); blp2.topMargin = dp(a, 10);
        String[] keys = {"sync309_daily", "sync309_weekly", "sync309_monthly"};
        r.chips = new TextView[3];
        for (int i = 0; i < 3; i++) {
            final int period = i + 1;
            TextView chip = new TextView(a);
            chip.setText(t(keys[i])); chip.setTextSize(13.5f); chip.setTypeface(Typeface.DEFAULT_BOLD);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(a, 6), dp(a, 9), dp(a, 6), dp(a, 9));
            chip.setContentDescription(t(keys[i]));
            chip.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                setAuto(true, period);
                renderChips(r);
            } });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i > 0) clp.leftMargin = dp(a, 8);
            box.addView(chip, clp);
            r.chips[i] = chip;
        }
        box.setVisibility(autoOn() ? View.VISIBLE : View.GONE);
        g.addView(box, blp2);
        r.autoBox = box;
        renderChips(r);
    }

    static void renderChips(Row r) {
        if (r == null || r.chips == null) return;
        Activity a = r.a.get();
        if (a == null) return;
        int sel = autoPeriod();
        for (int i = 0; i < r.chips.length; i++) {
            TextView chip = r.chips[i];
            if (chip == null) continue;
            boolean on = sel == i + 1;
            chip.setTextColor(on ? Nv111.on(r.acc) : r.cfg2);
            chip.setBackground(Nv110Lib.box(a, on ? r.acc : (r.cfg2 & 0x00FFFFFF) | 0x1F000000, 14, on ? 0 : r.cfg2));
        }
    }

    static void render(Row r) {
        if (r == null || r.btn == null) return;
        boolean run = RUN.get();
        int s = stage;
        r.btn.setText(run ? t(s >= 3 ? "sync152_st3" : s == 2 ? "sync152_st2" : "sync152_st1") : t("sync152_btn"));
        r.btn.setEnabled(!run);
        r.btn.setAlpha(run ? 0.6f : 1f);
        long last = Nv139Sync.lastAt(), now = System.currentTimeMillis();
        r.info.setText(last > 0 ? Nv105T.f("sync152_last", Nv152SyncPure.fmt(last, TimeZone.getDefault(), Nv105T.col())) : t("sync152_never"));
        String w = null;
        if (!run) {
            if (Nv139Sync.interrupted()) w = t("sync152_cut");
            else if (Nv152SyncPure.remind(last, now) && (last > 0 || Nv139Sync.merged()))   // before restore: time unknown
                w = last > 0 ? Nv105T.f("sync152_old", Nv152SyncPure.daysSince(last, now)) : t("sync152_first");
        }
        r.warn.setText(w == null ? "" : w);
        r.warn.setVisibility(w == null ? View.GONE : View.VISIBLE);
    }

    static void renderCur() {
        NvUtil.MAIN.post(new Runnable() { public void run() {
            try {
                WeakReference<Row> w = ROW;
                Row r = w == null ? null : w.get();
                Activity a = r == null ? null : r.a.get();
                if (r != null && a != null && !a.isFinishing()) render(r);
            } catch (Throwable t) { Log.w(TAG, "render", t); }
        } });
    }

    static void toast(final Context c, final String s) {
        NvUtil.MAIN.post(new Runnable() { public void run() {
            try { Toast.makeText(c.getApplicationContext(), s, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {}
        } });
    }

    /** Button press: one run at a time (button disabled + AtomicBoolean), work on the Nv139Sync thread. */
    static void press(Context c) { run(c, true); }

    /**
     * The one and only Perbarui data run (309: manual press and due automatic update share it exactly —
     * Nv139Sync.upload with its merge-first / empty-guard rules, same Terakhir diperbarui stamp).
     * Manual: result toast as before. Automatic: silent (log only), a network-reaching failure marks
     * auto_try_<me> so the next app-open/background check waits AUTO_RETRY_MS instead of hammering;
     * offline never marks, so reconnecting + reopening retries at once.
     */
    static void run(final Context c, final boolean manual) {
        if (c == null) return;
        if (!Nv144AiNet.online(c)) { if (manual) toast(c, t("sync152_offline")); return; }   // clear message, button stays usable
        if (!RUN.compareAndSet(false, true)) return;
        stage = 1;
        renderCur();
        try {
            Nv139Sync.EX.execute(new Runnable() { public void run() {
                int res = Nv152SyncPure.ERR;
                try {
                    res = Nv139Sync.upload(new Nv139Sync.Progress() { public void stage(int s) { Nv152Sync.stage = s; renderCur(); } });
                } catch (Throwable t) { Log.w(TAG, "upload", t); }
                finally {
                    RUN.set(false);
                    stage = 0;
                    renderCur();
                    if (manual) toast(c, t(Nv152SyncPure.msgKey(res)));
                    else {
                        Log.i(TAG, "309 automatic update result " + res);
                        if (res != Nv152SyncPure.OK && res != Nv152SyncPure.OFFLINE) {
                            try {
                                String me = Nv139Sync.localMe();
                                if (me != null) Nv139Sync.sp().edit().putLong("auto_try_" + me, System.currentTimeMillis()).apply();
                            } catch (Throwable ignored) {}
                        }
                    }
                }
            } });
        } catch (Throwable t) {   // executor refused (should not happen): never leave the button disabled
            RUN.set(false); stage = 0; renderCur(); if (manual) toast(c, t("sync152_err"));
        }
    }

    static final AtomicBoolean AUTO_QUEUED = new AtomicBoolean();

    /**
     * 309 schedule check, called from the existing lifecycle only: Nv139Sync.foreground (app opened,
     * delayed so the restore/merge lands first), Nv139Sync.background (app left, immediate), and opening
     * this account page. No new permission, no exact alarm. Cheap no-op unless Otomatis is on for the
     * current Google account, the period since the last successful update has passed, and a failed
     * attempt is not still in its retry gap. The upload itself is run(c, false) — the manual path.
     */
    public static void maybeAuto(final Context c, int delaySec) {
        try {
            if (c == null || RUN.get() || !visibleFor() || !autoOn()) return;
            long now = System.currentTimeMillis();
            if (!Nv152SyncPure.autoDue(Nv139Sync.lastAt(), autoPeriod(), now, TimeZone.getDefault())) return;
            String me = Nv139Sync.localMe();
            if (me == null) return;
            if (!Nv152SyncPure.autoRetryOk(Nv139Sync.sp().getLong("auto_try_" + me, 0), now)) return;
            if (delaySec <= 0) { run(c, false); return; }
            if (!AUTO_QUEUED.compareAndSet(false, true)) return;
            Nv139Sync.EX.schedule(new Runnable() { public void run() {
                AUTO_QUEUED.set(false);
                maybeAuto(c, 0);   // re-check everything at fire time (switch may have been turned off)
            } }, delaySec, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Throwable t) { Log.w(TAG, "309 maybeAuto", t); }
    }

    /** At most once per 7 days, when the reminder is due, on opening the account page. */
    static void maybeToast(Activity a) {
        try {
            if (RUN.get()) return;
            String me = Nv139Sync.localMe();
            if (me == null) return;
            SharedPreferences p = Nv139Sync.sp();
            if (!p.getBoolean("m_" + me, false)) return;   // restore from the server not finished yet: time unknown
            long now = System.currentTimeMillis();
            if (!Nv152SyncPure.toastDue(Nv139Sync.lastAt(), p.getLong("rt_" + me, 0), now)) return;
            p.edit().putLong("rt_" + me, now).apply();
            long last = Nv139Sync.lastAt();
            toast(a, last > 0 ? Nv105T.f("sync152_old", Nv152SyncPure.daysSince(last, now)) : t("sync152_first"));
        } catch (Throwable t) { Log.w(TAG, "toast", t); }
    }
}
