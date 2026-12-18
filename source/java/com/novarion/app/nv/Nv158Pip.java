package com.novarion.app.nv;

import android.app.Activity;
import android.app.AppOpsManager;
import android.app.PendingIntent;
import android.app.PictureInPictureParams;
import android.app.RemoteAction;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.util.Log;
import android.util.Rational;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.ParcelableSnapshotMutableFloatState;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.graphics.painter.Painter;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.util.ArrayList;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;


public final class Nv158Pip {
    private Nv158Pip() {}

    static final String TAG = "Nv158Pip";
    static final String K_ON = "nv158_pip_on";
    static final String ACT = "com.NovarioN.app.PIP158";

    static {
        Nv105T.p("pip158_title", "Show YouTube video outside the app", "Tampilkan video YouTube di luar APK",
                "Afficher la vidéo YouTube hors de l'application", "YouTube-videó megjelenítése az alkalmazáson kívül",
                "YouTube動画をアプリの外に表示", "在應用程式外顯示 YouTube 影片");
        Nv105T.p("pip158_desc", "Leaving the app while a YouTube video plays keeps it in a small floating window",
                "Keluar aplikasi saat video YouTube diputar: video lanjut di jendela kecil melayang",
                "Quitter l'app pendant une vidéo YouTube la garde dans une petite fenêtre flottante",
                "Az alkalmazás elhagyásakor a YouTube-videó kis lebegő ablakban folytatódik",
                "YouTube動画の再生中にアプリを離れると、小さなフローティングウィンドウで続きます",
                "播放 YouTube 影片時離開應用程式，影片會在小浮動視窗中繼續");
        Nv105T.p("pip158_on", "On", "Aktif", "Activé", "Be", "オン", "開啟");
        Nv105T.p("pip158_off", "Off", "Nonaktif", "Désactivé", "Ki", "オフ", "關閉");
        Nv105T.p("pip158_play", "Play", "Putar", "Lire", "Lejátszás", "再生", "播放");
        Nv105T.p("pip158_pause", "Pause", "Jeda", "Pause", "Szünet", "一時停止", "暫停");
        Nv105T.p("pip158_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
    }

    static String t(String k) { return Nv105T.t(k); }

    public static boolean enabled() {
        try { return NvCtx.prefs().getBoolean(K_ON, true); } catch (Throwable ignored) { return true; }
    }


    static boolean inPip;
    static volatile boolean entering;
    static volatile boolean wasPlaying;
    static int pendingPauseGen;
    static boolean resumed;
    static boolean pendingShow;
    static int gen;
    static Activity act;
    static Nv140YtWatch.WPage page;
    static boolean wasMinimized, watchWasShowing, modeWasShowing;
    static FrameLayout host;
    static Rect lastHint;
    static boolean autoArmed;
    static Activity syncAct;
    static String lastSyncSig;
    static boolean syncLoopOn;
    static volatile boolean syncHasVideo;
    static volatile int pipFeature = -1;
    static BroadcastReceiver receiver;
    static final Handler MAIN = new Handler(Looper.getMainLooper());


    static final String NO_VIDEO_SIG = "false|0|false|178|null|null";


    public static boolean lifecyclePause(Activity a) {
        try {
            boolean actPip = a != null && a.isInPictureInPictureMode();
            if (Nv189APure.suppressLifecyclePause(inPip, entering, actPip)) return false;
            if (a != null && eligibleNow(a)) {
                entering = true;
                wasPlaying = true;
                final int g = ++pendingPauseGen;
                MAIN.postDelayed(new Runnable() { public void run() {
                    if (g != pendingPauseGen) return;
                    entering = false;
                    if (!inPip) pauseVideo();
                } }, 1200);
                return false;
            }
        } catch (Throwable t) { Log.w(TAG, "lifecyclePause", t); }
        return true;
    }


    static boolean eligibleNow(Activity a) {
        Nv140YtWatch.WPage p = Nv140YtWatch.CUR.get();
        int surf = surface(a, p);
        boolean playing = false, ended = true;
        if (p != null) { try { playing = p.pv.eng.wantsPlay(); ended = p.pv.ended; } catch (Throwable ignored) {} }
        boolean suspended = false;
        try { suspended = Nv152Yt.ytSettingsOpen(); } catch (Throwable ignored) {}
        return Nv158PipPure.shouldEnter(enabled(), Build.VERSION.SDK_INT,
                pipFeature(a), pipAllowed(a), surf, playing, ended,
                p != null && p.file != null, a.isInPictureInPictureMode(), a.isFinishing(), suspended);
    }


    public static boolean holdMiniDetach() { return inPip || entering; }

    public static void onUserLeaveHint(Activity a) {
        resumed = false;
        try {


            if (Nv161PipPure.manualEnterOnLeave(autoArmed, Build.VERSION.SDK_INT, inPip))
                enter(a, false);
        } catch (Throwable t) { Log.w(TAG, "leave", t); }
    }

    public static void onPipModeChanged(Activity a, boolean pip) {
        try {
            if (pip) {
                resumed = false;
                entering = false; pendingPauseGen++;


                try {
                    if (inPip && page != null) {
                        page.pv.eng.rebindSurface();
                        if (Nv189APure.resumeOnPipEntry(wasPlaying,
                                page.pv.eng.wantsPlay(), page.pv.ended)) page.pv.eng.play();
                    }
                } catch (Throwable ignored) {}


                if (!inPip) {
                    enter(a, true);
                    if (!inPip && a != null) try { a.moveTaskToBack(true); } catch (Throwable ignored) {}
                }
                return;
            }
            Nv160Pip.arm(page == null ? null : page.videoId);
            if (!inPip) return;
            final int g = ++gen;

            MAIN.postDelayed(new Runnable() { public void run() {
                if (g != gen || !inPip) return;
                if (resumed) restore(true);
                else { pauseVideo(); restore(false); pendingShow = true; }
            } }, 450);
        } catch (Throwable t) { Log.w(TAG, "modeChanged", t); }
    }

    public static void onResume(Activity a) {
        resumed = true;
        entering = false; pendingPauseGen++;
        try {
            if (inPip && a != null && !a.isInPictureInPictureMode()) {
                Nv160Pip.arm(page == null ? null : page.videoId);
                gen++; restore(true);
            }
            else if (pendingShow) { pendingShow = false; showDialogs(); }
            sync(a);
            startSyncLoop(a);
        } catch (Throwable t) { Log.w(TAG, "resume", t); }
    }


    public static void sync(Activity a) {
        try {
            if (a == null || inPip || Build.VERSION.SDK_INT < 26) return;
            syncAct = a;
            Nv140YtWatch.WPage p = Nv140YtWatch.CUR.get();
            syncHasVideo = p != null;


            if (p == null && NO_VIDEO_SIG.equals(lastSyncSig)) return;
            int surf = surface(a, p);
            boolean playing = false, ended = true;
            if (p != null) { try { playing = p.pv.eng.wantsPlay(); ended = p.pv.ended; } catch (Throwable ignored) {} }
            boolean suspended = false;
            try { suspended = Nv152Yt.ytSettingsOpen(); } catch (Throwable ignored) {}
            boolean eligible = Nv158PipPure.shouldEnter(enabled(), Build.VERSION.SDK_INT,
                    pipFeature(a),
                    pipAllowed(a), surf, playing, ended, p != null && p.file != null,
                    a.isInPictureInPictureMode(), a.isFinishing(), suspended);
            double aspect = p == null ? 16.0 / 9.0
                    : Nv160PipPure.pipAspect(p.pv.vw, p.pv.vh, p.pv.par);
            Rect hint = null;
            if (eligible && p != null)
                hint = Nv160Pip.hint(a, surf == Nv158PipPure.SURFACE_MINI ? p.mini : p.pv, aspect);
            String sig = eligible + "|" + surf + "|" + playing + "|" + Math.round(aspect * 100)
                    + "|" + (p == null ? null : p.videoId) + "|" + hint;
            if (sig.equals(lastSyncSig)) return;


            autoArmed = Nv161PipPure.autoEnterEnabled(eligible, Build.VERSION.SDK_INT);
            PictureInPictureParams full = null, minimal = null;
            try { full = params(a, hint, autoArmed, p); } catch (Throwable t) { Log.w(TAG, "sync params", t); }
            try { minimal = paramsMinimal(a, p); } catch (Throwable ignored) {}
            if (Nv161Pip.setParamsWithFallback(a, full, minimal)) lastSyncSig = sig;
            else lastSyncSig = null;
        } catch (Throwable t) { Log.w(TAG, "sync", t); }
    }


    public static void syncStored() { lastSyncSig = null; sync(syncAct); }

    static boolean pipFeature(Activity a) {
        int f = pipFeature;
        if (f < 0) {
            f = a.getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) ? 1 : 0;
            pipFeature = f;
        }
        return f == 1;
    }

    static void startSyncLoop(final Activity a) {
        if (a == null) return;
        syncAct = a;
        if (syncLoopOn) return;
        syncLoopOn = true;
        MAIN.postDelayed(new Runnable() { public void run() {
            Activity act = syncAct;
            try {
                if (act == null || act.isFinishing()
                        || (Build.VERSION.SDK_INT >= 17 && act.isDestroyed())) { syncLoopOn = false; return; }
                sync(act);
            } catch (Throwable ignored) {}


            MAIN.postDelayed(this, Nv170PerfPure.pipSyncDelayMs(syncHasVideo, Nv166Perf.screenOn(act)));
        } }, 900);
    }


    static int surface(Activity a, Nv140YtWatch.WPage p) {
        if (p == null || p.a != a) return Nv158PipPure.SURFACE_NONE;
        if (p.minimized && p.mini != null && p.mini.isAttachedToWindow()
                && p.mini.getVisibility() == View.VISIBLE) return Nv158PipPure.SURFACE_MINI;
        if (!p.minimized && p.isShowing()) return Nv158PipPure.SURFACE_WATCH;
        return Nv158PipPure.SURFACE_NONE;
    }

    static boolean pipAllowed(Activity a) {
        try {
            if (!pipFeature(a)) return false;
            AppOpsManager ops = (AppOpsManager) a.getSystemService(Context.APP_OPS_SERVICE);
            if (ops == null) return true;
            int mode = Build.VERSION.SDK_INT >= 29
                    ? ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_PICTURE_IN_PICTURE, Process.myUid(), a.getPackageName())
                    : ops.checkOpNoThrow(AppOpsManager.OPSTR_PICTURE_IN_PICTURE, Process.myUid(), a.getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED || mode == AppOpsManager.MODE_DEFAULT;
        } catch (Throwable t) { return true; }
    }

    static void enter(Activity a, boolean alreadyPip) {
        if (a == null || inPip || Build.VERSION.SDK_INT < 26) return;
        Nv140YtWatch.WPage p = Nv140YtWatch.CUR.get();
        int surf = surface(a, p);
        boolean playing = false, ended = true;
        if (p != null) { try { playing = p.pv.eng.wantsPlay(); ended = p.pv.ended; } catch (Throwable ignored) {} }
        boolean suspended = false;
        try { suspended = Nv152Yt.ytSettingsOpen(); } catch (Throwable ignored) {}
        if (!Nv158PipPure.shouldEnter(enabled(), Build.VERSION.SDK_INT,
                a.getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE),
                pipAllowed(a), surf, playing, ended, p != null && p.file != null,
                !alreadyPip && a.isInPictureInPictureMode(), a.isFinishing(), suspended)) return;

        entering = true; wasPlaying = playing; pendingPauseGen++;
        View content = a.findViewById(android.R.id.content);
        if (!(content instanceof FrameLayout)) { entering = false; return; }

        View srcView = surf == Nv158PipPure.SURFACE_MINI ? p.mini : p.pv;
        Rect src = Nv160Pip.hint(a, srcView, Nv160PipPure.pipAspect(p.pv.vw, p.pv.vh, p.pv.par));
        lastHint = src;

        act = a; page = p;
        wasMinimized = surf == Nv158PipPure.SURFACE_MINI;
        watchWasShowing = !wasMinimized && p.isShowing();
        Nv140YtMode.Mode mode = Nv140YtMode.CUR.get();
        modeWasShowing = mode != null && mode.isShowing();

        host = new FrameLayout(a);
        host.setBackgroundColor(0xFF000000);
        ((FrameLayout) content).addView(host, new FrameLayout.LayoutParams(-1, -1));
        if (p.pv.getParent() instanceof ViewGroup) ((ViewGroup) p.pv.getParent()).removeView(p.pv);
        host.addView(p.pv, new FrameLayout.LayoutParams(-1, -1));
        p.pv.setMini(true);
        if (wasMinimized && p.mini != null) p.mini.setVisibility(View.GONE);


        if (watchWasShowing) try { p.pipHold = true; p.dismiss(); } catch (Throwable ignored) {}
        if (modeWasShowing && mode != null) try { mode.pipHold = true; mode.dismiss(); } catch (Throwable ignored) {}
        register(a);
        inPip = true;
        boolean ok = alreadyPip;
        if (!ok) {


            PictureInPictureParams full = null, minimal = null;
            try { full = params(a, src, false, p); } catch (Throwable t) { Log.w(TAG, "enter params", t); }
            try { minimal = paramsMinimal(a, p); } catch (Throwable ignored) {}
            ok = Nv161Pip.enterWithFallback(a, full, minimal);
        }
        if (!ok) { Log.w(TAG, "enter refused"); entering = false; restore(true); pauseVideo(); }
    }

    static PictureInPictureParams params(Activity a, Rect src) { return params(a, src, false, page); }

    static PictureInPictureParams params(Activity a, Rect src, boolean autoEnter, Nv140YtWatch.WPage pg) {
        PictureInPictureParams.Builder b = new PictureInPictureParams.Builder();
        double aspect = 16.0 / 9.0;
        if (pg != null) {


            int[] ar = Nv161PipPure.safeAspectRatio(pg.pv.vw, pg.pv.vh, pg.pv.par);
            aspect = ar[0] / (double) ar[1];
            try { b.setAspectRatio(new Rational(ar[0], ar[1])); } catch (Throwable ignored) {}
        }
        if (src != null) {


            boolean usable = false;
            try {
                android.util.DisplayMetrics dm = a.getResources().getDisplayMetrics();
                usable = Nv161PipPure.hintUsable(src.left, src.top, src.right, src.bottom,
                        dm.widthPixels, dm.heightPixels, aspect);
            } catch (Throwable ignored) {}
            if (usable) try { b.setSourceRectHint(src); } catch (Throwable ignored) {}
        }
        try { b.setActions(actions(a, pg)); } catch (Throwable ignored) {}
        if (Build.VERSION.SDK_INT >= 31) {

            try { b.setAutoEnterEnabled(false); } catch (Throwable ignored) {}
            try { b.setSeamlessResizeEnabled(true); } catch (Throwable ignored) {}
        }
        if (Build.VERSION.SDK_INT >= 33)
            try { b.setCloseAction(action(a, android.R.drawable.ic_menu_close_clear_cancel, t("pip158_close"), 2)); }
            catch (Throwable ignored) {}
        try { return b.build(); } catch (Throwable t) { Log.w(TAG, "params build", t); return paramsMinimal(a, pg); }
    }


    static PictureInPictureParams paramsMinimal(Activity a, Nv140YtWatch.WPage pg) {
        try {
            PictureInPictureParams.Builder b = new PictureInPictureParams.Builder();
            int[] ar = pg == null ? new int[]{16, 9}
                    : Nv161PipPure.safeAspectRatio(pg.pv.vw, pg.pv.vh, pg.pv.par);
            try { b.setAspectRatio(new Rational(ar[0], ar[1])); } catch (Throwable ignored) {}
            if (Build.VERSION.SDK_INT >= 31)
                try { b.setAutoEnterEnabled(false); } catch (Throwable ignored) {}
            return b.build();
        } catch (Throwable t) {
            Log.w(TAG, "paramsMinimal", t);
            return new PictureInPictureParams.Builder().build();
        }
    }

    static List<RemoteAction> actions(Activity a, Nv140YtWatch.WPage pg) {
        List<RemoteAction> l = new ArrayList<RemoteAction>();
        boolean playing = pg != null && pg.pv.eng.wantsPlay();
        l.add(action(a, playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                t(playing ? "pip158_pause" : "pip158_play"), 1));
        l.add(action(a, android.R.drawable.ic_menu_close_clear_cancel, t("pip158_close"), 2));
        return l;
    }

    static RemoteAction action(Activity a, int icon, String title, int cmd) {
        Intent i = new Intent(ACT).setPackage(a.getPackageName()).putExtra("cmd", cmd);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(a, cmd, i, flags);
        return new RemoteAction(Icon.createWithResource(a, icon), title, title, pi);
    }

    static void register(final Activity a) {
        if (receiver != null) return;
        receiver = new BroadcastReceiver() { public void onReceive(Context c, Intent i) {
            try {
                int cmd = i == null ? 0 : i.getIntExtra("cmd", 0);
                if (!inPip || page == null) return;
                if (cmd == 1) {
                    page.pv.eng.toggle();
                    if (act != null && act.isInPictureInPictureMode()) {

                        PictureInPictureParams full = null, minimal = null;
                        try { full = params(act, lastHint); } catch (Throwable ignored) {}
                        try { minimal = paramsMinimal(act, page); } catch (Throwable ignored) {}
                        Nv161Pip.setParamsWithFallback(act, full, minimal);
                    }
                } else if (cmd == 2) {
                    pauseVideo();
                    restore(false);
                    pendingShow = true;
                    if (a != null) a.moveTaskToBack(true);
                }
            } catch (Throwable t) { Log.w(TAG, "action", t); }
        } };
        try {
            IntentFilter f = new IntentFilter(ACT);
            if (Build.VERSION.SDK_INT >= 33) a.registerReceiver(receiver, f, Context.RECEIVER_NOT_EXPORTED);
            else a.registerReceiver(receiver, f);
        } catch (Throwable t) { Log.w(TAG, "register", t); receiver = null; }
    }

    static void unregister() {
        if (receiver != null && act != null) try { act.unregisterReceiver(receiver); } catch (Throwable ignored) {}
        receiver = null;
    }

    static void pauseVideo() { try { if (page != null) page.pv.eng.pause(); } catch (Throwable ignored) {} }


    static void restore(boolean show) {
        if (!inPip) return;
        inPip = false;
        entering = false; wasPlaying = false; pendingPauseGen++;
        gen++;
        try {
            Nv140YtWatch.WPage p = page;
            if (p != null) {
                if (p.pv.getParent() instanceof ViewGroup) ((ViewGroup) p.pv.getParent()).removeView(p.pv);
                if (wasMinimized && p.mini != null) {
                    p.mini.slot.addView(p.pv, new FrameLayout.LayoutParams(-1, -1));
                    p.pv.setMini(true);
                    p.mini.setVisibility(View.VISIBLE);
                    p.mini.refresh();
                } else {
                    p.playerBox.addView(p.pv, 0, new FrameLayout.LayoutParams(-1, -1));
                    p.pv.setMini(false);
                }
            }
            if (host != null && host.getParent() instanceof ViewGroup)
                ((ViewGroup) host.getParent()).removeView(host);
        } catch (Throwable t) { Log.w(TAG, "restore", t); }
        host = null;
        unregister();
        if (show) showDialogs();
        lastSyncSig = null;
        sync(act);
    }

    static void showDialogs() {
        Nv140YtMode.Mode mode = Nv140YtMode.CUR.get();
        try {


            if (modeWasShowing && mode != null) {
                mode.show();
                mode.root.requestApplyInsets();
            }
            if (watchWasShowing && page != null) {
                page.show();
                page.root.requestApplyInsets();
            }


            if (page != null) {
                final Nv140YtWatch.WPage p = page;
                p.pv.post(new Runnable() { public void run() {
                    try { p.pv.eng.rebindSurface(); } catch (Throwable ignored) {}
                } });
            }
        } catch (Throwable t) { Log.w(TAG, "show", t); }
        finally {


            if (mode != null) mode.pipHold = false;
            if (page != null) page.pipHold = false;
            modeWasShowing = false; watchWasShowing = false;
        }
    }


    static final ParcelableSnapshotMutableFloatState VER = new ParcelableSnapshotMutableFloatState(0f);
    private static List<Object> rows;

    static Function2 text(final String key) {
        return new Function2() { public Object invoke(Object c, Object i) { com.novarion.app.nvc.NvC.text(t(key), (Composer) c); return Unit.INSTANCE; } };
    }


    public static List addRow(List out) {
        if (out == null || out.isEmpty()) return out;
        try {
            Painter icon = null;
            for (Object o : out) {
                if (rows != null && rows.contains(o)) return out;
                if (icon == null && o instanceof Material3SettingsItem) icon = ((Material3SettingsItem) o).icon;
            }
            if (rows == null) {
                rows = new ArrayList<Object>();
                rows.add(new Material3SettingsItem(icon, text("pip158_title"),
                        new Function2() { public Object invoke(Object c, Object i) {
                            try { VER.getFloatValue(); } catch (Throwable ignored) {}
                            com.novarion.app.nvc.NvC.text((enabled() ? t("pip158_on") : t("pip158_off")) + " · " + t("pip158_desc"), (Composer) c);
                            return Unit.INSTANCE;
                        } },
                        (ComposableLambdaImpl) null, false, false, true,
                        new Function0() { public Object invoke() {
                            try {
                                NvCtx.prefs().edit().putBoolean(K_ON, !enabled()).apply();
                                VER.setFloatValue(VER.getFloatValue() + 1f);
                                syncStored();
                            } catch (Throwable t) { Log.w(TAG, "toggle", t); }
                            return Unit.INSTANCE;
                        } }, 0));
            }
            ArrayList<Object> r = new ArrayList<Object>(out.size() + 1);
            r.addAll(out);
            r.addAll(rows);
            return r;
        } catch (Throwable t) { Log.w(TAG, "row", t); return out; }
    }
}
