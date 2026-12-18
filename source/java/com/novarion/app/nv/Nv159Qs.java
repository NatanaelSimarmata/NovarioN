package com.novarion.app.nv;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.util.Log;
import androidx.navigation.NavHostController;
import com.metrolist.music.MainActivity;
import com.metrolist.music.recognition.RecognitionLaunchActivity;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;


public final class Nv159Qs {
    private Nv159Qs() {}

    static final String TAG = "Nv159Qs";
    static final String CH_LISTEN = "qs159_listen";
    static final String CH_RESULT = "qs159_result";
    static final String X_TILE = "qs159_tile";
    static final String X_ORIGIN = "qs159_origin";
    static final String X_QUERY = "qs159_query";
    static final String X_LABEL = "qs159_label";
    static final String X_TOKEN = "qs159_token";
    static final String X_CHIP_L = "qs159_chip_labels";
    static final String X_CHIP_Q = "qs159_chip_queries";

    static volatile boolean svcRunning;
    static volatile long openedToken;
    static volatile WeakReference<Activity> tramp = new WeakReference<Activity>(null);
    static volatile boolean trampPending;

    static {
        Nv105T.p("qs159_channel", "Song Search", "Penelusuran Lagu", "Recherche de titre", "Dal keresése", "曲を検索", "搜尋歌曲");
        Nv105T.p("qs159_listening", "Listening for a song…", "Mendengarkan lagu…", "Écoute d'un titre…",
                "Dal hallgatása…", "曲を聴いています…", "正在聆聽歌曲…");
        Nv105T.p("qs159_listening_sub", "Tap to stop · the result opens in NovarioN",
                "Ketuk untuk berhenti · hasil terbuka di NovarioN",
                "Touchez pour arrêter · le résultat s'ouvre dans NovarioN",
                "Koppints a leállításhoz · az eredmény a NovarioNban nyílik",
                "タップで停止 · 結果は NovarioN で開きます", "點選停止 · 結果會在 NovarioN 開啟");
        Nv105T.p("qs159_catch", "No match yet — catching the lyrics…", "Belum cocok — menangkap liriknya…",
                "Pas encore trouvé — j'écoute les paroles…", "Még nincs találat — a szöveget figyelem…",
                "まだ一致なし — 歌詞を聞き取っています…", "尚未比對成功 — 正在聽取歌詞…");
        Nv105T.p("qs159_stop", "Stop", "Berhenti", "Arrêter", "Leállítás", "停止", "停止");
        Nv105T.p("qs159_found", "Found: %s", "Ketemu: %s", "Trouvé : %s", "Megvan: %s", "見つかりました：%s", "找到了：%s");
        Nv105T.p("qs159_open_sub", "Tap to open in NovarioN Search", "Ketuk untuk membuka di Pencarian NovarioN",
                "Touchez pour ouvrir dans NovarioN", "Koppints a megnyitáshoz a NovarioNban",
                "タップして NovarioN で開く", "點選在 NovarioN 開啟");
        Nv105T.p("qs159_none_t", "No song recognized yet", "Lagu belum dikenali", "Aucun titre reconnu",
                "Még nincs felismert dal", "まだ曲を認識できません", "尚未辨識出歌曲");
        Nv105T.p("qs159_none_m", "Tap to type the title or a lyric in Search",
                "Ketuk untuk ketik judul atau potongan lirik di Pencarian",
                "Touchez pour taper le titre ou des paroles dans la recherche",
                "Koppints, és írd be a címet vagy egy szövegrészt a keresőbe",
                "タップして検索にタイトルか歌詞を入力", "點選在搜尋輸入歌名或歌詞");
        Nv105T.p("qs159_blocked_t", "Tap to start listening", "Ketuk untuk mulai mendengarkan",
                "Touchez pour commencer l'écoute", "Koppints a hallgatás indításához",
                "タップして聴き始める", "點選開始聆聽");
        Nv105T.p("qs159_blocked_m", "Android blocked listening in the background — tap this notification to listen without opening NovarioN",
                "Android memblokir dengar di latar belakang — ketuk notifikasi ini untuk mendengarkan tanpa membuka NovarioN",
                "Android a bloqué l'écoute en arrière-plan — touchez cette notification pour écouter sans ouvrir NovarioN",
                "Az Android letiltotta a háttérben hallgatást — koppints erre az értesítésre, hogy a NovarioN megnyitása nélkül hallgass",
                "Android がバックグラウンドの聴取をブロックしました — この通知をタップすると NovarioN を開かずに聴けます",
                "Android 封鎖了背景聆聽 — 點選此通知即可不開啟 NovarioN 直接聆聽");
        Nv105T.p("qs159_panel_t", "Tap to open Kenali lagu", "Ketuk untuk membuka Kenali lagu",
                "Touchez pour ouvrir la reconnaissance de titre", "Koppints a dalfelismerés megnyitásához",
                "タップして曲認識を開く", "點選開啟歌曲辨識");
        Nv105T.p("qs159_panel_m", "Background listening is blocked on this phone — Kenali lagu will listen in the app",
                "Dengar di latar belakang terblokir di HP ini — Kenali lagu akan mendengarkan di dalam aplikasi",
                "L'écoute en arrière-plan est bloquée sur ce téléphone — la reconnaissance écoutera dans l'app",
                "A háttérben hallgatás le van tiltva ezen a telefonon — a dalfelismerés az appban hallgat",
                "この端末ではバックグラウンド聴取がブロックされています — アプリ内で聴きます",
                "此手機封鎖背景聆聽 — 將在應用程式內聆聽");

        Nv105T.p("qs301_panel", "Listening in NovarioN — allow “display over other apps” for the effect outside the app",
                "Mendengarkan di NovarioN — izinkan “tampil di atas aplikasi lain” agar animasinya di luar aplikasi",
                "Écoute dans NovarioN — autorisez « afficher par-dessus les autres applis » pour l'effet hors de l'app",
                "Hallgatás a NovarioNban — engedélyezd a „megjelenítés más appok felett” opciót a külső animációhoz",
                "NovarioN 内で聴いています — アプリ外の演出には「他のアプリの上に表示」を許可してください",
                "正在 NovarioN 內聆聽 — 允許「顯示在其他應用程式上層」即可在應用程式外顯示動畫");
    }

    static String t(String k) { return Nv105T.t(k); }


    static void tileClick(final TileService svc) {
        boolean panel = panelListening();
        boolean mic = Nv158Qs.micGranted(svc);
        boolean locked = false;
        try { locked = svc.isLocked(); } catch (Throwable ignored) {}
        int act = Nv159QsPure.tapAction(svcRunning, panel, mic, locked);
        Log.i(TAG, "tap act=" + act + " running=" + svcRunning + " panel=" + panel + " mic=" + mic + " locked=" + locked);
        if (act == Nv159QsPure.TAP_STOP) { stopListening(svc); return; }


        final boolean panelOnly = panel && (act == Nv159QsPure.TAP_OPEN_PANEL || act == Nv159QsPure.TAP_UNLOCK_PANEL);
        Runnable go = new Runnable() { public void run() {
            if (panelOnly) { Nv158Qs.launch(svc); return; }
            optimisticTile(svc);
            launchTrampoline(svc);
        } };
        if (act == Nv159QsPure.TAP_UNLOCK_START || act == Nv159QsPure.TAP_UNLOCK_PANEL) {
            try { svc.unlockAndRun(go); return; } catch (Throwable e) { Log.w(TAG, "unlockAndRun", e); }
        }
        go.run();
    }

    static void optimisticTile(TileService svc) {
        Nv158Qs.listening = true;
        try {
            Tile tile = svc.getQsTile();
            if (tile != null) {
                tile.setState(Tile.STATE_ACTIVE);
                if (Build.VERSION.SDK_INT >= 29) tile.setSubtitle(Nv158Qs.t("qs158_sub_listening"));
                tile.updateTile();
            }
        } catch (Throwable ignored) {}
    }


    static void launchTrampoline(TileService svc) {
        Intent i = new Intent(svc, RecognitionLaunchActivity.class);
        i.putExtra(X_TILE, true);
        i.setFlags(Nv160QsPure.TRAMP_FLAGS);
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                PendingIntent pi = PendingIntent.getActivity(svc, 15919, i, Nv158QsPure.PI_FLAGS);
                svc.startActivityAndCollapse(pi);
            } else {
                svc.startActivityAndCollapse(i);
            }
        } catch (Throwable e) {
            Log.w(TAG, "trampoline launch", e);
            tryDirect(svc);
        }
    }


    static void tryDirect(TileService svc) {


        if (!Nv169Qs.canOverlay(svc)) {
            Log.i(TAG, "301 direct fallback: no overlay grant, opening panel");
            toast301(svc);
            Nv158Qs.launch(svc);
            return;
        }
        try {
            Intent s = new Intent(svc, Nv159QsSvc.class);
            s.setAction(Nv159QsSvc.ACT_START);
            s.putExtra(X_ORIGIN, Nv160QsPure.ORIGIN_TILE_DIRECT);
            svc.startForegroundService(s);
            Log.i(TAG, "direct tile FGS start accepted");
        } catch (Throwable e) {
            Log.w(TAG, "direct tile FGS start", e);
            Nv158Qs.notifyListening(svc, false);
            startFailed(svc, Nv160QsPure.ORIGIN_TILE_DIRECT, null);
        }
    }


    static void toast301(Context c) {
        try {
            android.widget.Toast.makeText(c, t("qs301_panel"), android.widget.Toast.LENGTH_LONG).show();
        } catch (Throwable ignored) {}
    }

    static boolean panelListening() {
        try {
            Nv146Rc.Panel p = Nv146Rc.LIVE.get();
            return p != null && p.isAttachedToWindow()
                    && (p.state == Nv146Rc.ST_AMBIENT || p.state == Nv146Rc.ST_CATCH
                    || p.state == Nv146Rc.ST_SING || p.state == Nv146Rc.ST_SAY);
        } catch (Throwable e) { return false; }
    }

    static void stopListening(Context c) {
        svcRunning = false;
        try { c.stopService(new Intent(c, Nv159QsSvc.class)); } catch (Throwable ignored) {}
        Nv158Qs.notifyListening(c, false);
    }


    public static boolean trampoline(final Activity a) {
        try {
            Intent i = a.getIntent();
            if (i == null || !i.getBooleanExtra(X_TILE, false)) return false;
            if (trampPending) return true;
            if (svcRunning) { finishTramp(a); return true; }
            if (panelListening()) { openPanel(a); finishTramp(a); return true; }
            if (!Nv158Qs.micGranted(a)) {


                Intent pi = new Intent(a, MainActivity.class);
                pi.setAction(Nv158Qs.ACT_RECOGNITION);
                pi.putExtra("auto_start_recognition", true);
                pi.setFlags(Nv158QsPure.LAUNCH_FLAGS);
                boolean card = Nv169Qs.showPrompt(a, t("qs159_panel_t"), t("qs158_sub_mic"), pi);
                if (!card) openPanel(a);
                finishTramp(a);
                return true;
            }


            boolean overlay = Nv169Qs.show(a);
            if (Nv169QsPure.surface(overlay) == Nv169QsPure.MODE_PANEL) {
                Log.i(TAG, "301 overlay unavailable, opening in-app panel");
                toast301(a);
                if (openPanel(a)) { finishTramp(a); return true; }
                Log.w(TAG, "301 panel open failed, invisible service fallback");
            }
            final int origin = i.getIntExtra(X_ORIGIN, Nv159QsPure.ORIGIN_TRAMPOLINE);
            trampPending = true;
            tramp = new WeakReference<Activity>(a);


            Runnable start = new Runnable() { public void run() { startService(a, origin); } };
            try { a.getWindow().getDecorView().postDelayed(start, Nv159QsPure.TRAMPOLINE_MS); }
            catch (Throwable e) { NvUtil.MAIN.postDelayed(start, Nv159QsPure.TRAMPOLINE_MS); }
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                if (trampPending) { trampPending = false; finishTramp(a); }
            } }, Nv159QsPure.TRAMPOLINE_MAX_MS);
            return true;
        } catch (Throwable e) {
            Log.w(TAG, "trampoline", e);
            return false;
        }
    }

    static void startService(Activity a, int origin) {
        try {
            Intent s = new Intent(a, Nv159QsSvc.class);
            s.setAction(Nv159QsSvc.ACT_START);
            s.putExtra(X_ORIGIN, origin);
            a.startForegroundService(s);

        } catch (Throwable e) {
            Log.w(TAG, "startForegroundService", e);
            trampPending = false;
            Nv158Qs.notifyListening(a, false);
            startFailed(a, origin, a);
            finishTramp(a);
        }
    }


    static void serviceForeground() {
        trampPending = false;
        Nv169Qs.onServiceForeground(svcRunning);
        Activity a = tramp.get();
        tramp = new WeakReference<Activity>(null);
        if (a != null) finishTramp(a);
    }

    static void finishTramp(Activity a) {
        try {


            if (Build.VERSION.SDK_INT >= 21 && a.isTaskRoot()) a.finishAndRemoveTask();
            else a.finish();
        } catch (Throwable ignored) {
            try { a.finish(); } catch (Throwable ignored2) {}
        }
        try { a.overridePendingTransition(0, 0); } catch (Throwable ignored) {}
    }


    static boolean openPanel(Context c) {
        Intent i = new Intent(c, MainActivity.class);
        i.setAction(Nv158Qs.ACT_RECOGNITION);
        i.putExtra("auto_start_recognition", true);
        i.setFlags(Nv158QsPure.LAUNCH_FLAGS);
        try { c.startActivity(i); return true; }
        catch (Throwable e) { Log.w(TAG, "openPanel", e); return false; }
    }


    static void startFailed(Context c, int origin, Activity from) {
        boolean notif = notificationsEnabled(c);
        int act = Nv159QsPure.failAction(origin, notif);
        Log.w(TAG, "startFailed origin=" + origin + " notif=" + notif + " act=" + act);
        Nv158Qs.notifyListening(c, false);
        if (act == Nv159QsPure.FAIL_OPEN_PANEL) {
            if (from != null) openPanel(from); else openPanel(c);
            return;
        }
        ensureChannels(c);
        Notification.Builder b = new Notification.Builder(c, CH_RESULT)
                .setSmallIcon(icon(c))
                .setAutoCancel(true)
                .setVisibility(Notification.VISIBILITY_PRIVATE);
        if (act == Nv159QsPure.FAIL_NOTIFY_TAP_START) {


            Intent s = new Intent(c, RecognitionLaunchActivity.class);
            s.putExtra(X_TILE, true);
            s.putExtra(X_ORIGIN, Nv159QsPure.ORIGIN_NOTIFICATION);
            s.setFlags(Nv160QsPure.TRAMP_FLAGS);
            PendingIntent pi = PendingIntent.getActivity(c, 15921, s, Nv158QsPure.PI_FLAGS);
            b.setContentTitle(t("qs159_blocked_t")).setContentText(t("qs159_blocked_m"))
                    .setStyle(new Notification.BigTextStyle().bigText(t("qs159_blocked_m")))
                    .setContentIntent(pi);
        } else {
            Intent i = new Intent(c, MainActivity.class);
            i.setAction(Nv158Qs.ACT_RECOGNITION);
            i.putExtra("auto_start_recognition", true);
            i.setFlags(Nv158QsPure.LAUNCH_FLAGS);
            PendingIntent pi = PendingIntent.getActivity(c, 15922, i, Nv158QsPure.PI_FLAGS);
            b.setContentTitle(t("qs159_panel_t")).setContentText(t("qs159_panel_m"))
                    .setStyle(new Notification.BigTextStyle().bigText(t("qs159_panel_m")))
                    .setContentIntent(pi);
        }
        notify(c, Nv159QsPure.NOTIF_FALLBACK, b.build());
    }


    static Intent resultIntent(Context c, String query, String label, List<Nv146RcPure.Chip> chips, long token) {
        Intent i = new Intent(c, MainActivity.class);
        i.setAction(Nv158Qs.ACT_RECOGNITION);
        i.putExtra("auto_start_recognition", false);
        i.putExtra(X_TOKEN, token);
        if (query != null) i.putExtra(X_QUERY, query);
        if (label != null) i.putExtra(X_LABEL, label);
        if (chips != null && !chips.isEmpty()) {
            String[] ls = new String[chips.size()], qs = new String[chips.size()];
            for (int k = 0; k < chips.size(); k++) { ls[k] = chips.get(k).label; qs[k] = chips.get(k).query; }
            i.putExtra(X_CHIP_L, ls);
            i.putExtra(X_CHIP_Q, qs);
        }
        i.setFlags(Nv158QsPure.LAUNCH_FLAGS);
        return i;
    }


    static void launchResult(Context c, Intent i) {
        try { c.startActivity(i); } catch (Throwable e) { Log.w(TAG, "launchResult", e); }
    }

    static void resultNotification(Context c, Intent i, String query, String label) {
        ensureChannels(c);
        PendingIntent pi = PendingIntent.getActivity(c, 15923, i, Nv158QsPure.PI_FLAGS);
        Notification.Builder b = new Notification.Builder(c, CH_RESULT)
                .setSmallIcon(icon(c))
                .setAutoCancel(true)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(pi);
        if (query != null) {
            b.setContentTitle(Nv105T.f("qs159_found", label == null ? query : label))
                    .setContentText(t("qs159_open_sub"));
        } else {
            b.setContentTitle(t("qs159_none_t")).setContentText(t("qs159_none_m"));
        }
        notify(c, Nv159QsPure.NOTIF_RESULT, b.build());
    }


    public static boolean handleIntent(Intent i, NavHostController nav) {
        try {
            if (i == null || !i.hasExtra(X_TOKEN)) return false;
            long token = i.getLongExtra(X_TOKEN, 0);
            String query = i.getStringExtra(X_QUERY);
            String label = i.getStringExtra(X_LABEL);
            String[] ls = i.getStringArrayExtra(X_CHIP_L);
            String[] qs = i.getStringArrayExtra(X_CHIP_Q);

            i.setAction(null);
            i.removeExtra(X_TOKEN); i.removeExtra(X_QUERY); i.removeExtra(X_LABEL);
            i.removeExtra(X_CHIP_L); i.removeExtra(X_CHIP_Q); i.removeExtra("auto_start_recognition");
            if (nav != null) Nv146Rc.NAV = new WeakReference<NavHostController>(nav);
            openedToken = token;
            Context c = null;
            try { c = NvCtx.activity(); } catch (Throwable ignored) {}
            if (c != null) { cancel(c, Nv159QsPure.NOTIF_RESULT); cancel(c, Nv159QsPure.NOTIF_LISTEN); }
            if (query != null && query.trim().length() > 0) {
                List<Nv146RcPure.Chip> chips = new ArrayList<Nv146RcPure.Chip>();
                if (ls != null && qs != null) {
                    for (int k = 0; k < Math.min(ls.length, qs.length); k++) {
                        if (qs[k] != null) chips.add(new Nv146RcPure.Chip(ls[k] == null ? qs[k] : ls[k], qs[k]));
                    }
                }
                Nv147Rc.results(query, label == null ? query : label, chips);
                try { Nv158Qs.notifyResult(c, label == null ? query : label); } catch (Throwable ignored) {}
            } else {
                Nv147Rc.searchPage(t("qs159_none_m"));
            }
            return true;
        } catch (Throwable e) {
            Log.w(TAG, "handleIntent", e);
            return false;
        }
    }


    static int icon(Context c) {
        try {
            int id = c.getResources().getIdentifier("mic", "drawable", c.getPackageName());
            if (id != 0) return id;
        } catch (Throwable ignored) {}
        return c.getApplicationInfo().icon;
    }

    static boolean notificationsEnabled(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            return nm != null && nm.areNotificationsEnabled();
        } catch (Throwable e) { return false; }
    }

    static void ensureChannels(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (nm.getNotificationChannel(CH_LISTEN) == null) {
                NotificationChannel ch = new NotificationChannel(CH_LISTEN, t("qs159_channel"),
                        NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
            if (nm.getNotificationChannel(CH_RESULT) == null) {
                NotificationChannel ch = new NotificationChannel(CH_RESULT, t("qs159_channel"),
                        NotificationManager.IMPORTANCE_HIGH);
                ch.setShowBadge(false);
                ch.setSound(null, null);
                ch.enableVibration(false);
                nm.createNotificationChannel(ch);
            }
        } catch (Throwable e) { Log.w(TAG, "channels", e); }
    }

    static void notify(Context c, int id, Notification n) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(id, n);
        } catch (Throwable e) { Log.w(TAG, "notify", e); }
    }

    static void cancel(Context c, int id) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(id);
        } catch (Throwable ignored) {}
    }
}
