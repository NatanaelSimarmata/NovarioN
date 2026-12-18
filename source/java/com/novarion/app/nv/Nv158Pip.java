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

/**
 * Truth Final r7 #2 (worker pip): "Tampilkan video YouTube di luar APK" — official Android picture-in-picture.
 *
 * The YouTube watch page / mini player live in Dialogs over MainActivity, so PiP (an Activity window) cannot
 * show them as they are. On leaving the app (Home / recents gesture -> MainActivity.onUserLeaveHint, hooked in
 * patch158_pip.py) with a YouTube video playing, the SAME player view (Nv140PlView, playback untouched) is
 * moved into a black full-size host inside the activity content, the watch/mode dialogs are really
 * dismiss()ed under pipHold (state kept; hide()/show() skipped the PiP window resize, so the restored
 * dialogs kept the PiP size), and the activity enters PiP: the small OS window shows video only and is
 * draggable by the system. Restore re-show()s mode then watch, re-applies insets and rebinds the surface.
 * Expanding PiP (tap) restores everything exactly (watch page or mini, mode tab/scroll, fullscreen).
 * Dismissing PiP pauses the video and restores the UI structure silently; the dialogs are shown again on the
 * next onResume. Removing the app from recents destroys the activity, which releases the engine as before.
 * Music-only playback, paused/ended video, local files, Shorts and the settings hub never enter PiP.
 * Toggle default ON (Nova asked for the feature; one tap in Pengaturan › Pemutar › Sampul & video turns it off).
 * No new permission: PiP needs only supportsPictureInPicture in the manifest (patch158_pip.py).
 */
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

    // ------------------------------------------------------------------ state
    static boolean inPip;                 // we moved the player into the activity and entered PiP
    static volatile boolean entering;     // 189-a: PiP entry in flight (leave hint / lifecycle pause race)
    static volatile boolean wasPlaying;   // 189-a: playing when the user left (resume on entry if paused)
    static int pendingPauseGen;           // 189-a: delayed lifecycle pause, cancelled by PiP/resume
    static boolean resumed;               // MainActivity resumed since we left (expand vs dismiss)
    static boolean pendingShow;           // PiP dismissed: dialogs restored on next onResume
    static int gen;                       // guards the delayed expand/dismiss check
    static Activity act;
    static Nv140YtWatch.WPage page;
    static boolean wasMinimized, watchWasShowing, modeWasShowing;
    static FrameLayout host;
    static Rect lastHint;                 // r8-pip: mini-sized source-rect hint of the current PiP entry
    static boolean autoArmed;             // r9-pip auto-enter flag; r10-pip: always false (manual enter only)
    static Activity syncAct;              // r9-pip: activity the params sync loop watches
    static String lastSyncSig;            // r9-pip: last params signature pushed (avoid spamming the system)
    static boolean syncLoopOn;            // r9-pip
    static volatile boolean syncHasVideo; // r19-perf: a watch/mini page exists (loop cadence)
    static volatile int pipFeature = -1;  // r19-perf: FEATURE_PICTURE_IN_PICTURE never changes
    static BroadcastReceiver receiver;
    static final Handler MAIN = new Handler(Looper.getMainLooper());
    // r19-perf: the exact signature sync() computes when no watch page exists
    // (eligible=false, surf=NONE=0, playing=false, aspect 16:9 -> 178, id/hint null)
    static final String NO_VIDEO_SIG = "false|0|false|178|null|null";

    // ------------------------------------------------------------------ hooks from MainActivity smali (patch158_pip.py)
    /**
     * 189-a (r33): the video engine pauses on Activity.onPause, but entering PiP itself fires
     * onPause (activity paused, still visible) — that was pausing the video the moment Nova
     * left the app, PiP window or not. Returns true when the engine should pause now.
     * In PiP / entering / already PiP: never. Otherwise, when this pause could be the leave
     * gesture (eligible playing video), hold the pause briefly: onUserLeaveHint enters PiP
     * synchronously in the same gesture, and if no PiP happens the delayed pause still lands.
     * Public: called from Nv140PlEngine's lifecycle callback.
     */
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
                    if (!inPip) pauseVideo();   // no PiP happened: background pause as before
                } }, 1200);
                return false;
            }
        } catch (Throwable t) { Log.w(TAG, "lifecyclePause", t); }
        return true;
    }

    /** Same eligibility enter() checks, without side effects (189-a lifecycle race). */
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

    /** 247 root cause PiP mini hitam+berhenti+video hilang: enter() men-dismiss
     * dialog mode, mini player ikut detach, onDetachedWhileMini menganggap mode
     * ditutup lalu cleanup() me-release engine + CUR. Selama PiP masuk/aktif,
     * detach mini adalah bagian PiP, bukan penutupan. */
    public static boolean holdMiniDetach() { return inPip || entering; }

    public static void onUserLeaveHint(Activity a) {
        resumed = false;
        try {
            // r10-pip: ALWAYS enter manually and synchronously here (the r7/r8 path proven on
            // Nova's TECNO). r9 suppressed this while auto-enter was "armed" and fell back
            // 700 ms later, by which time the task is backgrounded and PiP entry is refused;
            // auto-enter itself never produced a window on HiOS, so r9 PiP vanished entirely.
            // Root cause + evidence: Nv161PipPure / NOTES-161-pip.md.
            if (Nv161PipPure.manualEnterOnLeave(autoArmed, Build.VERSION.SDK_INT, inPip))
                enter(a, false);
        } catch (Throwable t) { Log.w(TAG, "leave", t); }
    }

    public static void onPipModeChanged(Activity a, boolean pip) {
        try {
            if (pip) {
                resumed = false;
                entering = false; pendingPauseGen++;   // 189-a: entry landed, cancel held pause
                // 189-a: if a lifecycle pause still slipped through before entry, undo it —
                // the user left while playing, PiP must keep playing. User pause inside PiP
                // is untouched (this only runs on the entry transition).
                try {
                    if (inPip && page != null) {
                        page.pv.eng.rebindSurface();   // 247: pv pindah parent ke host PiP, surface baru
                        if (Nv189APure.resumeOnPipEntry(wasPlaying,
                                page.pv.eng.wantsPlay(), page.pv.ended)) page.pv.eng.play();
                    }
                } catch (Throwable ignored) {}
                // r9-pip: auto-enter fired before we could move the player out of the dialogs:
                // do the same move now (activity is already the PiP window). If eligibility went
                // stale (e.g. paused after the last sync) enter() refuses and the PiP window would
                // show the plain app UI, so send the task back instead of leaving that on screen.
                if (!inPip) {
                    enter(a, true);
                    if (!inPip && a != null) try { a.moveTaskToBack(true); } catch (Throwable ignored) {}
                }
                return;
            }
            Nv160Pip.arm(page == null ? null : page.videoId);   // r9-pip: expand = same video only
            if (!inPip) return;
            final int g = ++gen;
            // Expand: onResume follows at once. Dismiss (swipe/X): activity stays stopped -> pause + silent restore.
            MAIN.postDelayed(new Runnable() { public void run() {
                if (g != gen || !inPip) return;
                if (resumed) restore(true);
                else { pauseVideo(); restore(false); pendingShow = true; }
            } }, 450);
        } catch (Throwable t) { Log.w(TAG, "modeChanged", t); }
    }

    public static void onResume(Activity a) {
        resumed = true;
        entering = false; pendingPauseGen++;   // 189-a: back in app, held lifecycle pause cancelled
        try {
            if (inPip && a != null && !a.isInPictureInPictureMode()) {
                Nv160Pip.arm(page == null ? null : page.videoId);   // r9-pip
                gen++; restore(true);
            }
            else if (pendingShow) { pendingShow = false; showDialogs(); }
            sync(a);          // r9-pip: params fresh before any leave gesture
            startSyncLoop(a); // r9-pip: keep auto-enter eligibility honest (play/pause/surface)
        } catch (Throwable t) { Log.w(TAG, "resume", t); }
    }

    // ------------------------------------------------------------------ r9-pip params sync
    /**
     * Push up-to-date PiP params to the system BEFORE the user leaves: aspect (r9: landscape/
     * square floored to 16:9), mini-sized source-rect hint, actions. r10: setAutoEnterEnabled
     * is always false — entry is the synchronous manual enter in onUserLeaveHint (r7/r8 path);
     * r9's auto-enter bet is what made PiP vanish on HiOS. Signature-guarded so the 900 ms loop
     * only calls the system on real change, and the signature is cached only after a push
     * succeeds (full params, else minimal aspect-only params).
     */
    public static void sync(Activity a) {
        try {
            if (a == null || inPip || Build.VERSION.SDK_INT < 26) return;
            syncAct = a;
            Nv140YtWatch.WPage p = Nv140YtWatch.CUR.get();
            syncHasVideo = p != null;   // r19-perf
            // r19-perf: no video page => eligibility is false by construction
            // (surface NONE) and the signature is constant; once that state
            // has been pushed, every later sync is a no-op. Before this the
            // 900 ms loop ran enabled()+hasSystemFeature x2+AppOps binder
            // check+hint+sig build forever, even with no video ever opened.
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
            // r10-pip: auto-enter is never armed (it is what made r9 PiP vanish; entry is the
            // synchronous manual enter in onUserLeaveHint). Pre-set params still carry the
            // mini aspect/hint/actions. Cache the signature ONLY after a push actually
            // succeeds — r9 cached it before the call, so one throw disabled PiP silently.
            autoArmed = Nv161PipPure.autoEnterEnabled(eligible, Build.VERSION.SDK_INT);
            PictureInPictureParams full = null, minimal = null;
            try { full = params(a, hint, autoArmed, p); } catch (Throwable t) { Log.w(TAG, "sync params", t); }
            try { minimal = paramsMinimal(a, p); } catch (Throwable ignored) {}
            if (Nv161Pip.setParamsWithFallback(a, full, minimal)) lastSyncSig = sig;
            else lastSyncSig = null;   // retry on the next sync tick instead of staying broken
        } catch (Throwable t) { Log.w(TAG, "sync", t); }
    }

    /** Sync against the last activity seen (settings toggle has no activity of its own). */
    public static void syncStored() { lastSyncSig = null; sync(syncAct); }

    static boolean pipFeature(Activity a) {   // r19-perf: cached (was 2x per sync)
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
            // r19-perf: 900 ms only while a video page exists and the screen
            // is on; otherwise a 4.5 s heartbeat (was 900 ms forever). Page
            // open/mini/onResume call sync() directly, so a leave gesture
            // still sees fresh params.
            MAIN.postDelayed(this, Nv170PerfPure.pipSyncDelayMs(syncHasVideo, Nv166Perf.screenOn(act)));
        } }, 900);
    }

    // ------------------------------------------------------------------ enter
    static int surface(Activity a, Nv140YtWatch.WPage p) {
        if (p == null || p.a != a) return Nv158PipPure.SURFACE_NONE;
        if (p.minimized && p.mini != null && p.mini.isAttachedToWindow()
                && p.mini.getVisibility() == View.VISIBLE) return Nv158PipPure.SURFACE_MINI;
        if (!p.minimized && p.isShowing()) return Nv158PipPure.SURFACE_WATCH;
        return Nv158PipPure.SURFACE_NONE;
    }

    static boolean pipAllowed(Activity a) {
        try {
            if (!pipFeature(a)) return false;   // r19-perf: cached
            AppOpsManager ops = (AppOpsManager) a.getSystemService(Context.APP_OPS_SERVICE);
            if (ops == null) return true;
            int mode = Build.VERSION.SDK_INT >= 29
                    ? ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_PICTURE_IN_PICTURE, Process.myUid(), a.getPackageName())
                    : ops.checkOpNoThrow(AppOpsManager.OPSTR_PICTURE_IN_PICTURE, Process.myUid(), a.getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED || mode == AppOpsManager.MODE_DEFAULT;
        } catch (Throwable t) { return true; }
    }

    static void enter(Activity a, boolean alreadyPip) {   // r9-pip: alreadyPip = auto-enter fired first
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

        entering = true; wasPlaying = playing; pendingPauseGen++;   // 189-a: hold lifecycle pause
        View content = a.findViewById(android.R.id.content);
        if (!(content instanceof FrameLayout)) { entering = false; return; }
        // r8-pip mini-sized hint, at the r9 aspect so hint and window shape agree (Nv160PipPure)
        View srcView = surf == Nv158PipPure.SURFACE_MINI ? p.mini : p.pv;
        Rect src = Nv160Pip.hint(a, srcView, Nv160PipPure.pipAspect(p.pv.vw, p.pv.vh, p.pv.par));
        lastHint = src;   // r8-pip: reused by the RemoteAction params update below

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
        p.pv.setMini(true);                                   // video only: no controls, small captions
        if (wasMinimized && p.mini != null) p.mini.setVisibility(View.GONE);
        // Real dismiss, not hide(): a hidden dialog window misses the PiP resize and comes back
        // at PiP size. pipHold makes onDismiss keep page/mode state alive for the restore show().
        if (watchWasShowing) try { p.pipHold = true; p.dismiss(); } catch (Throwable ignored) {}
        if (modeWasShowing && mode != null) try { mode.pipHold = true; mode.dismiss(); } catch (Throwable ignored) {}
        register(a);
        inPip = true;
        boolean ok = alreadyPip;   // r9-pip: auto-enter already put the activity in PiP
        if (!ok) {
            // r10-pip: full params -> minimal (aspect only) -> plain enter, all synchronous in
            // the leave-hint foreground window; a params rejection can no longer mean no PiP.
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
            // r9-pip floor (landscape/square 16:9, portrait kept) + r10-pip clamp strictly
            // inside Android's aspect limits, so the params can never be boundary-rejected.
            int[] ar = Nv161PipPure.safeAspectRatio(pg.pv.vw, pg.pv.vh, pg.pv.par);
            aspect = ar[0] / (double) ar[1];
            try { b.setAspectRatio(new Rational(ar[0], ar[1])); } catch (Throwable ignored) {}
        }
        if (src != null) {
            // r10-pip: only a provably sane hint (non-empty, on screen, shape == aspect) is
            // handed over; anything else is dropped rather than risking params rejection.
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
            // r10-pip: auto-enter forced OFF whatever the caller passes (manual enter only)
            try { b.setAutoEnterEnabled(false); } catch (Throwable ignored) {}
            try { b.setSeamlessResizeEnabled(true); } catch (Throwable ignored) {}   // video content
        }
        if (Build.VERSION.SDK_INT >= 33)   // r9-pip: system X = our Tutup (pause + silent restore)
            try { b.setCloseAction(action(a, android.R.drawable.ic_menu_close_clear_cancel, t("pip158_close"), 2)); }
            catch (Throwable ignored) {}
        try { return b.build(); } catch (Throwable t) { Log.w(TAG, "params build", t); return paramsMinimal(a, pg); }
    }

    /** r10-pip minimal params: aspect only (no hint/actions/close/seamless/auto-enter). */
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
                        // r8-pip: keep the mini hint; r10-pip: minimal fallback if rejected
                        PictureInPictureParams full = null, minimal = null;
                        try { full = params(act, lastHint); } catch (Throwable ignored) {}
                        try { minimal = paramsMinimal(act, page); } catch (Throwable ignored) {}
                        Nv161Pip.setParamsWithFallback(act, full, minimal);
                    }
                } else if (cmd == 2) {
                    pauseVideo();
                    restore(false);
                    pendingShow = true;
                    if (a != null) a.moveTaskToBack(true);   // leaves PiP without bringing the app forward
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

    // ------------------------------------------------------------------ restore
    /** Player back to the watch page / mini card, PiP host removed; dialogs shown only when asked. */
    static void restore(boolean show) {
        if (!inPip) return;
        inPip = false;
        entering = false; wasPlaying = false; pendingPauseGen++;   // 189-a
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
        lastSyncSig = null;   // r9-pip: re-arm/disarm auto-enter for the next leave
        sync(act);
    }

    static void showDialogs() {
        Nv140YtMode.Mode mode = Nv140YtMode.CUR.get();
        try {
            // Real show(), mode first so the watch page stacks above it. No isShowing() gate:
            // the dialogs were really dismissed on PiP entry, so isShowing() is false here.
            if (modeWasShowing && mode != null) {
                mode.show();
                mode.root.requestApplyInsets();
            }
            if (watchWasShowing && page != null) {
                page.show();
                page.root.requestApplyInsets();
            }
            // Player view is back in its dialog/mini window at a new size: rebind the video
            // surface after the show/layout pass instead of trusting the PiP-sized surface.
            if (page != null) {
                final Nv140YtWatch.WPage p = page;
                p.pv.post(new Runnable() { public void run() {
                    try { p.pv.eng.rebindSurface(); } catch (Throwable ignored) {}
                } });
            }
        } catch (Throwable t) { Log.w(TAG, "show", t); }
        finally {
            // Always release the hold, even if a show() threw or a dialog was not re-shown
            // (minimized watch): a stuck pipHold would swallow the next real dismiss cleanup.
            if (mode != null) mode.pipHold = false;
            if (page != null) page.pipHold = false;
            modeWasShowing = false; watchWasShowing = false;
        }
    }

    // ------------------------------------------------------------------ settings row (Sampul & video)
    static final ParcelableSnapshotMutableFloatState VER = new ParcelableSnapshotMutableFloatState(0f);
    private static List<Object> rows;

    static Function2 text(final String key) {
        return new Function2() { public Object invoke(Object c, Object i) { com.novarion.app.nvc.NvC.text(t(key), (Composer) c); return Unit.INSTANCE; } };
    }

    /** Hook in Nv137Hub.filterPlayer (Sampul & video only): one toggle row, never twice, empty list untouched. */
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
                                syncStored();   // r9-pip: auto-enter follows the toggle at once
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
