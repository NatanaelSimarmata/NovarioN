package com.novarion.app.nv;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import androidx.media3.exoplayer.ExoPlayerImpl;
import com.metrolist.music.models.MediaMetadata;
import java.lang.ref.WeakReference;
import java.util.HashSet;
import java.util.Set;

/**
 * NovarioN 1.00 vc37 (task 3): Dynamic Island WITHOUT Accessibility — an overlay window (TYPE_APPLICATION_OVERLAY,
 * permission SYSTEM_ALERT_WINDOW = "Tampil di atas aplikasi lain") at the top centre near the camera cutout.
 * Shown only while NovarioN is in the background and music plays; hidden while NovarioN is in front.
 * r22 task 1 (Nova B): stays alive in landscape and in ALL fullscreen apps. r22 tasks 2-5: 4th position
 * "Menyatu di tepi" merged lyric pill, draggable in portrait, Ikuti lanskap setting (Nv175Di). Tap = expand (prev / play-pause / next / open app), tap again = collapse,
 * long-press or swipe up = hide until the next song. Default OFF. Player state is read the same way as Nv119Ambient /
 * Nv119Menu (MusicService.currentMediaMetadata + ExoPlayerImpl), nothing in the media session / notification is touched.
 * Entry points: init(ctx) from Nv105.init; openSettings / enabled / summary for Pengaturan.
 * 1.23 vc23 (worker di): default size 225 x 45 dp (one-time migration Nv152Di), "Menempel di samping" (C19) replaces
 * "Menempel di bawah": side card docked to the left / right edge, dragged along / across, snaps + remembered.
 */
public final class Nv137Di {
    private Nv137Di() {}

    static final String TAG = "NovarioN";
    static final String K_ON = "di137_on", K_Y = "di137_y", K_X = "di137_x", K_WANT = "di137_want";

    static Context app;
    static volatile boolean inited;
    static final Set<Activity> STARTED = new HashSet<Activity>();
    /** 1.23 r2 task 4: RESUMED activities = "NovarioN in front" (STARTED lingers after Home until onStop, up to ~10 s). */
    static final Set<Activity> RESUMED = new HashSet<Activity>();
    /** 1.01 vc38: last created/started/resumed activity (NvCtx.activity() is "last activity that called NvCtx.init" —
     *  Akun / Obrolan / login screens overwrite it and after they finish it returns null => the DI row did nothing). */
    static volatile WeakReference<Activity> resumedRef;
    static long bgSince, pausedSince, demoUntil, collapseAt;   // collapseAt: 1.11 only for "Ciutkan kartu" = 5 detik
    static boolean screenWasOff;   // r15-perf: wake transition forces one redraw (draw loops were gated off)
    static volatile boolean wantExpanded;   // 1.11 vc48: user expanded the card -> bring it back expanded after the island was hidden
    static void touchedNow() { collapseAt = SystemClock.uptimeMillis() + Nv148DiGeo.AUTO_MS; }
    /** 1.11 vc48: size / position changed in settings -> rebuild the live island with the new geometry and show it. */
    static void regeom() { removeWin(); demo(); }
    static String hiddenId;
    static Nv137DiView win;
    static WindowManager.LayoutParams wlp;
    static long winSig;   // r32: geometry signature (real size/pos/sliders/follow) at window creation
    static boolean fsHidden, sbHidden;
    static WeakReference<Switch> curSwitch;
    static WeakReference<Runnable> curRefresh;

    static {
        p("di137_title", "Dynamic Island", "Dynamic Island");
        p("di137_desc", "A small island next to the camera shows the song that is playing while NovarioN runs in the background.",
                "Pulau kecil di dekat kamera yang menampilkan lagu yang sedang diputar saat NovarioN berjalan di latar belakang.");
        p("di137_how", "Tap: open the controls  \u2022  Hold or swipe up: hide until the next song  \u2022  Stays visible in landscape and fullscreen apps.",
                "Ketuk: buka kontrol  \u2022  Tahan atau geser ke atas: sembunyikan sampai lagu berikutnya  \u2022  Tetap tampil saat lanskap dan di aplikasi layar penuh.");
        p("di137_on", "On", "Aktif");
        p("di137_off", "Off", "Nonaktif");
        p("di137_need", "Permission needed", "Perlu izin");
        p("di137_vpos", "Vertical position", "Posisi vertikal");
        p("di137_hpos", "Horizontal position", "Posisi horizontal");
        p("di137_live", "Move a slider to see the position live on your screen.", "Geser slider untuk melihat posisinya langsung di layar.");
        p("di137_done", "Done", "Selesai");
        p("di137_perm_t", "Allow \u201cDisplay over other apps\u201d", "Izinkan \u201cTampil di atas aplikasi lain\u201d");
        p("di137_perm_b", "So that Dynamic Island can appear on top of other apps, NovarioN needs the \u201cDisplay over other apps\u201d permission. It is only used to draw the small island with the song that is playing \u2014 NovarioN does not read your screen or other apps.\n\nOn the next page, find NovarioN and turn the permission on, then come back.",
                "Agar Dynamic Island bisa muncul di atas aplikasi lain, NovarioN butuh izin \u201cTampil di atas aplikasi lain\u201d. Izin ini hanya dipakai untuk menampilkan pulau kecil berisi lagu yang sedang diputar \u2014 NovarioN tidak membaca isi layar atau aplikasi lain.\n\nDi halaman berikutnya, cari NovarioN lalu aktifkan izinnya, kemudian kembali ke sini.");
        p("di137_perm_go", "Open settings", "Buka pengaturan");
        p("di137_cancel", "Cancel", "Batal");
        p("di137_ok_on", "Dynamic Island is on", "Dynamic Island aktif");
        p("di137_no_perm", "Permission not given yet \u2014 Dynamic Island stays off", "Izin belum diberikan \u2014 Dynamic Island tetap nonaktif");
        p("di137_hidden", "Hidden until the next song", "Disembunyikan sampai lagu berikutnya");
        p("di137_fail", "Can't open the permission page on this phone", "Halaman izin tidak bisa dibuka di HP ini");
        // 1.01 vc38: the Pengaturan row must always react — reason toast instead of a silent no-op
        p("di138_noact", "Dynamic Island can't open: the app screen was not found. Close and reopen Pengaturan.",
                "Dynamic Island tidak bisa dibuka: layar aplikasi tidak ditemukan. Tutup lalu buka lagi Pengaturan.");
        p("di138_err", "Dynamic Island can't open: ", "Dynamic Island tidak bisa dibuka: ");
    }

    static void p(String k, String en, String id) { Nv105T.p(k, en, id, null, null, null, null); }
    static String t(String k) { return Nv105T.t(k); }
    static SharedPreferences sp() { return NvCtx.prefs(); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    static Context ctx() { if (app != null) return app; try { return NvCtx.ctx(); } catch (Throwable e) { return null; } }

    // ================================================================== public API (Pengaturan)
    public static boolean enabled() {
        try { return !Nv158Set.locked() && sp().getBoolean(K_ON, false) && canDraw(); } catch (Throwable e) { return false; }   // r7-set #8
    }

    /** r7-set #8: Mode Efisien force off / restore previous state (Nv158Set). */
    public static void modeForce(boolean on) {
        try {
            sp().edit().putBoolean(K_ON, on).putBoolean(K_WANT, false).apply();
            if (!on) removeWin();
            Nv144Fx.diBump();
            kick(0);
            Runnable r = curRefresh == null ? null : curRefresh.get();
            if (r != null) r.run();
        } catch (Throwable t) { Log.w(TAG, "158 modeForce", t); }
    }

    public static String summary() {
        Nv144Fx.diRead();   // 1.07 vc44: snapshot read -> the Tampilan row recomposes on Nv144Fx.diBump()
        try {
            if (!sp().getBoolean(K_ON, false)) return t("di137_off");
            return canDraw() ? t("di137_on") : t("di137_need");
        } catch (Throwable e) { return t("di137_off"); }
    }

    static boolean canDraw() {
        Context c = ctx();
        if (c == null) return false;
        if (Build.VERSION.SDK_INT < 23) return true;
        try { return Settings.canDrawOverlays(c); } catch (Throwable e) { return false; }
    }

    // ================================================================== lifecycle
    /** Called once from Nv105.init (MainActivity.onCreate path). c may be the Activity being created. */
    public static void init(Context c) {
        if (inited || c == null) return;
        inited = true;
        try {
            app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
            try { Nv152Di.migrate(); } catch (Throwable ignored) {}   // 1.23 C19/C20/C22 one-time migration
            try { Nv153Di.migrate(); } catch (Throwable ignored) {}   // 1.23 r2 task 20: Dinamis + Menempel di atas (once)
            if (c instanceof Activity) { STARTED.add((Activity) c); track((Activity) c); } // its own onStart may already have been dispatched
            Application ap = app instanceof Application ? (Application) app : (c instanceof Activity ? ((Activity) c).getApplication() : null);
            if (ap == null) return;
            ap.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                public void onActivityCreated(Activity a, Bundle b) { track(a); }
                public void onActivityStarted(Activity a) { track(a); STARTED.add(a); bgSince = 0; kick(0); try { Nv147Di.onStarted(a); } catch (Throwable ignored) {} }   // 1.10 vc47: NovarioN in front -> overlay AI panel closes
                public void onActivityResumed(Activity a) { track(a); STARTED.add(a); RESUMED.add(a); bgSince = 0; checkWant(); kick(0); Nv144Fx.diBump(); try { Nv147Di.onResumed(a); } catch (Throwable ignored) {} }
                public void onActivityPaused(Activity a) { RESUMED.remove(a); kick(750); }   // 1.23 r2: Home / recents -> re-check at once
                public void onActivityStopped(Activity a) { STARTED.remove(a); RESUMED.remove(a); kick(800); }
                public void onActivitySaveInstanceState(Activity a, Bundle b) {}
                public void onActivityDestroyed(Activity a) { STARTED.remove(a); RESUMED.remove(a); kick(800); }
            });
        } catch (Throwable t) { Log.w(TAG, "137 di init", t); }
    }

    static void track(Activity a) { if (a != null) resumedRef = new WeakReference<Activity>(a); }

    static boolean alive(Activity a) {
        if (a == null) return false;
        try { return !a.isFinishing() && !(Build.VERSION.SDK_INT >= 17 && a.isDestroyed()); } catch (Throwable e) { return false; }
    }

    /** 1.01 vc38: the Activity to show the settings sheet on — resumed one first, then any started one, then NvCtx. */
    public static Activity top() {
        WeakReference<Activity> r = resumedRef;
        Activity a = r == null ? null : r.get();
        if (alive(a)) return a;
        try { for (Activity s : STARTED) if (alive(s)) return s; } catch (Throwable ignored) {}
        try { a = NvCtx.activity(); if (alive(a)) return a; } catch (Throwable ignored) {}
        return null;
    }

    /** 1.01 vc38: entry for the Pengaturan row / search result. Always on the main thread; a toast explains any failure. */
    public static void openFromSettings(final Context hint, long delayMs) {
        Runnable go = new Runnable() { public void run() {
            Activity a = null;
            try {
                Context c = hint;
                while (c instanceof android.content.ContextWrapper && !(c instanceof Activity)) {
                    Context b = ((android.content.ContextWrapper) c).getBaseContext();
                    if (b == c) break;
                    c = b;
                }
                if (c instanceof Activity && alive((Activity) c)) a = (Activity) c;
            } catch (Throwable ignored) {}
            if (a == null) a = top();
            if (a == null) { NvUtil.toast(t("di138_noact")); Log.w(TAG, "138 di: no activity"); return; }
            String err = openSettingsOrError(a);
            if (err != null) NvUtil.toast(t("di138_err") + err);
        } };
        if (delayMs <= 0 && android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) go.run();
        else NvUtil.MAIN.postDelayed(go, Math.max(0, delayMs));
    }

    static boolean foreground() {
        // 1.23 r2 task 4: only a RESUMED NovarioN activity counts (Nv153DiPure.foreground). With STARTED the island was
        // removed right after Home (onStop not dispatched yet) and that branch scheduled no further tick.
        int n = 0;
        java.util.Iterator<Activity> it = RESUMED.iterator();
        while (it.hasNext()) {
            Activity a = it.next();
            if (a == null || a.isDestroyed() || a.isFinishing()) { it.remove(); continue; }
            n++;
        }
        java.util.Iterator<Activity> it2 = STARTED.iterator();
        while (it2.hasNext()) { Activity a = it2.next(); if (a == null || a.isDestroyed()) it2.remove(); }
        return Nv153DiPure.foreground(n);
    }

    static final Runnable TICK = new Runnable() { public void run() { tick(); } };
    static String artistId, artistCache = "";   // r18-perf: tick artist cache

    static void kick(long ms) {
        try { NvUtil.MAIN.removeCallbacks(TICK); NvUtil.MAIN.postDelayed(TICK, Math.max(0, ms)); } catch (Throwable ignored) {}
    }

    static void tick() {
        try {
            long now = SystemClock.uptimeMillis();
            boolean on = sp().getBoolean(K_ON, false) && !Nv158Set.locked();   // r7-set #8: never in Efisien
            if (!on) { removeWin(); return; }                                // off: no loop
            if (!canDraw()) { if (!foreground()) Nv153Di.why(Nv153DiPure.WHY_NOPERM); removeWin(); return; }   // permission revoked
            boolean demo = now < demoUntil;
            // r15-perf: screen off -> heartbeat only. No update/lyrics/battery work and (via
            // Nv137DiView.anim) no ~30 fps invalidate loops while nobody can see the island;
            // the window stays attached and the first tick after wake redraws + resumes.
            if (!demo && !Nv166Perf.screenOn(ctx())) { screenWasOff = true; kick(Nv166PerfPure.diTickMs(false, win != null && win.expanded)); return; }
            if (screenWasOff) { screenWasOff = false; if (win != null) win.invalidateAll(); }
            if (!demo && (Nv147Di.showing() || Nv147Ly.showing())) { Nv153Di.why(Nv153DiPure.WHY_PANEL); removeWin(); kick(1000); return; }   // 1.10 vc47: AI / lyrics panel floating over the app -> no island above it
            boolean fg = foreground();
            if (fg && !demo) { removeWin(); bgSince = 0; kick(1500); return; }   // NovarioN in front: no island (1.23 r2: keep a slow re-check, cheap)
            if (!fg) {
                if (bgSince == 0) bgSince = now;
                if (!demo && now - bgSince < 700) { kick(750); return; }      // config change / quick switch debounce
            }
            ExoPlayerImpl p = null;
            MediaMetadata m = null;
            try { p = Nv119Menu.player(); } catch (Throwable ignored) {}
            try { m = Nv119Ambient.now(); } catch (Throwable ignored) {}
            if (p == null || m == null) {
                if (demo) {
                    ensureWin();
                    if (win != null) {
                        win.update("~demo", "NovarioN", "Novarion Cosmos", null, true, 83000, 214000);
                        if (win.sideMode) { try { int[] b = Nv152Di.battery(ctx()); win.setBattery(b[0], b[1]); } catch (Throwable ignored) {} }
                    }
                    kick(400); return;
                }
                Nv153Di.why(Nv153DiPure.WHY_NOPLAYER);
                removeWin(); kick(4000); return;
            }
            int st = 1;
            try { st = p.getPlaybackState(); } catch (Throwable ignored) {}
            boolean playing = p.getPlayWhenReady() && st != 1 && st != 4;
            if (playing) pausedSince = 0; else if (pausedSince == 0) pausedSince = now;
            if (hiddenId != null && !hiddenId.equals(m.id)) hiddenId = null;
            boolean userHid = m.id != null && m.id.equals(hiddenId);
            boolean show = Nv153DiPure.show(demo, userHid, playing, win != null, pausedSince == 0 ? 0 : now - pausedSince);   // paused: keep it 30 s
            if (!show) { Nv153Di.why(userHid ? Nv153DiPure.WHY_USERHID : Nv153DiPure.WHY_PAUSED); removeWin(); kick(playing ? 1000 : 2500); return; }
            if (win != null && curSig(ctx(), wm()) != winSig) removeWin();   // r32: rotation/size changed -> fresh equal geometry
            ensureWin();
            if (win == null) { Nv153Di.why(Nv153DiPure.WHY_ERROR); kick(5000); return; }
            if (portraitLockedNow() && !win.expanded) applyPortraitLock();   // r24: survive rotation/fullscreen churn
            else if (win.lockMode && !win.expanded) shape();   // r25: follow toggled on / back to portrait -> unlock
            if (hiddenNow() != fsHidden) applyHidden();   // 1.23 r2 task 4: re-evaluated every tick (was only on a change -> stale after the demo)
            if (!demo) Nv153Di.why(fsHidden ? Nv153DiPure.hiddenWhy(sbHidden, landNow()) : Nv153DiPure.WHY_SHOWN);
            long pos = 0, dur = 0;
            try { pos = p.getCurrentPosition(); } catch (Throwable ignored) {}
            try { dur = p.getDuration(); } catch (Throwable ignored) {}
            if (dur <= 0 && m.duration > 0) dur = m.duration * 1000L;
            if (dur < 0) dur = 0;
            // r18-perf: artist string cached per song (was rebuilt every 250/1000 ms tick)
            if (m.id == null || !m.id.equals(artistId)) {
                artistId = m.id;
                try { artistCache = Nv119Menu.artists(m); } catch (Throwable ignored) { artistCache = ""; }
            }
            String artist = artistCache;
            win.update(m.id, m.title, artist, m.thumbnailUrl, playing, pos, dur);
            if (win.sideMode) { try { int[] b = Nv152Di.battery(ctx()); win.setBattery(b[0], b[1]); } catch (Throwable ignored) {} }   // 1.23 C19
            // 1.11 vc48 (Nova 12:34): the card NEVER auto-collapses (no 7 s timeout); it stays open until the user taps the card.
            // It comes back expanded after the island was hidden/re-created (AI / lyrics panel, NovarioN in front, fullscreen).
            // 1.11 task 6: "Ciutkan kartu" = 5 detik (default) -> collapse 5 s after the last touch; Ketuk 1× -> only a tap collapses
            int colMode = Nv148DiGeo.col(sp().getInt(Nv148DiGeo.K_COL, 0));
            if (Nv148DiGeo.autoCollapse(colMode, win.expanded, now, collapseAt)) { wantExpanded = false; win.setExpanded(false); }
            else if (Nv148DiLyPure.restoreExpand(wantExpanded, win.expanded, fsHidden)) { win.setExpanded(true); touchedNow(); }
            try { Nv148DiLy.prefetch(m, ctx()); } catch (Throwable ignored) {}   // 1.11 vc48: card fetches its own lyrics as the song starts
            if (win.expanded || win.mergedMode) { try { win.setLyricsTimed(m.id, Nv153DiHook.map(m.id, Nv148DiLy.lyrics(m.id)), pos, playing, dur); } catch (Throwable ignored) {} }   // 1.23 r2 dic hook; r22 merged pill sings collapsed
            kick(Nv166PerfPure.diTickMs(true, win.expanded));   // r15-perf: same 250/1000 on screen
        } catch (Throwable t) { Log.w(TAG, "137 di tick", t); kick(3000); }
    }

    // ================================================================== overlay window
    static WindowManager wm() { Context c = ctx(); return c == null ? null : (WindowManager) c.getSystemService(Context.WINDOW_SERVICE); }

    static void ensureWin() {
        if (win != null) return;
        Context c = ctx();
        WindowManager w = wm();
        if (c == null || w == null) return;
        try {
            final Nv137DiView v = new Nv137DiView(c, false);
            int[] g = place(c, w);
            int acc = 0xFF8A5CFF;
            try { acc = Nv120.th(c).acc; } catch (Throwable ignored) {}
            v.pillW = g[6];   // 1.11 vc48 (1.23: fromBottom removed, "Menempel di bawah" -> "Menempel di samping")
            v.geometry(g[0], g[1], g[2], acc);
            final boolean sideM = g[7] == 1;   // 1.23 C19
            v.setSide(sideM, (g[5] & Gravity.HORIZONTAL_GRAVITY_MASK) != Gravity.LEFT, sp().getInt(Nv148DiGeo.K_W, 0), sp().getInt(Nv148DiGeo.K_H, 0));
            // r32: geometry from the REAL display size; portrait-locked uses portrait dims
            int[] rs = realSize(c, w);
            int effW = portraitLockedNow() ? Math.min(rs[0], rs[1]) : rs[0];
            if (g[7] == 2) { int[] ti = topInfo(c, w);
                int effH = portraitLockedNow() ? Math.max(rs[0], rs[1]) : rs[1];
                v.setTop(true, effW, effH, ti[1], ti[2], ti[3]); }   // top panel, shared sizes
            if (g[7] == 3) v.setMerged(true, effW);        // r22 task 2
            v.floatDrag = g[7] == 0;                                                                // 1.23 r2 task 5
            v.onShape = new Runnable() { public void run() { shape(); } };   // r22: side + merged + portrait-lock
            try { Nv145Di.hi(false); v.setTheme(Nv145Di.theme(), Nv145Di.radPct()); } catch (Throwable t145) { Log.w(TAG, "145 di theme", t145); }   // 1.08 vc45 presets
            v.act = new Nv137DiView.Act() {
                public void tap() {
                    // 1.09 vc46: a tap only expands / collapses (AI voice moved to ✦ on the card, Nv146Di)
                    touched(); v.setExpanded(!v.expanded); wantExpanded = v.expanded; kick(50);   // 1.11: remembered until the next tap
                }
                public void hide() { hiddenId = v.lastId; wantExpanded = false; removeWin(); try { NvUtil.toast(t("di137_hidden")); } catch (Throwable ignored) {} }
                public void touched() { collapseAt = SystemClock.uptimeMillis() + Nv148DiGeo.AUTO_MS; }   // 1.11: only used by "5 detik"
                public void prev() { ExoPlayerImpl p = Nv119Menu.player(); if (p != null) p.seekToPrevious(); kick(200); }
                public void next() { ExoPlayerImpl p = Nv119Menu.player(); if (p != null) p.seekToNext(); kick(200); }
                public void pp() {
                    ExoPlayerImpl p = Nv119Menu.player();
                    if (p != null) { if (p.getPlayWhenReady()) p.pause(); else p.play(); }
                    kick(150);
                }
                public void ai() {   // 1.09 vc46: ✦ on the card -> floating AI panel over the current app (Nv146DiAct); guests: Google card there
                    try {
                        if (Nv146Di.ai(ctx())) { removeWin(); return; }
                        if (Nv137Guest.isGuest()) NvUtil.toast(Nv145Di.t("di145_ai_g"));
                    } catch (Throwable t146) { Log.w(TAG, "146 di ai", t146); }
                    touched();
                }
                public void seek(long ms) {   // 1.10 vc47: card progress dragged + released
                    try { ExoPlayerImpl p = Nv119Menu.player(); if (p != null) p.seekTo(Math.max(0L, ms)); } catch (Throwable t) { Log.w(TAG, "147 di seek", t); }
                    touched(); kick(150);
                }
                public void lyrics() {   // 1.10 vc47: lyrics panel over the current app (Nv147Ly, worker ly); old behaviour = open NovarioN
                    if (Nv147Di.lyrics(ctx())) { touched(); return; }
                    open();
                }   // 1.08 vc45: opens NovarioN (the player's lyrics screen has no external entry point)
                public void openPlayer() {   // 1.11 vc48: double tap on the open card -> NovarioN now-playing screen, card collapses
                    wantExpanded = false;
                    try { v.setExpanded(false); } catch (Throwable ignored) {}
                    open();
                    Nv148DiTap2.expandPlayerSoon();
                }
                public void sideDrag(int phase, float dx, float dy) { Nv137Di.sideDrag(phase, dx, dy); }   // 1.23 C19
                public void floatDrag(int phase, float dx, float dy) { Nv137Di.floatDrag(phase, dx, dy); }   // 1.23 r2 task 5
                public void open() {
                    try {
                        Context cc = ctx();
                        Intent i = cc.getPackageManager().getLaunchIntentForPackage(cc.getPackageName());
                        if (i != null) i.putExtra("nv152_norestore", true);   // 1.23 C6
                        if (i != null) {
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                            cc.startActivity(i);
                        }
                    } catch (Throwable t) { Log.w(TAG, "137 di open", t); }
                    removeWin();
                }
            };
            int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                    type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.TRANSLUCENT);
            lp.gravity = g[5];   // 1.11 vc48: TOP (1.23: TOP|LEFT / TOP|RIGHT for "Menempel di samping")
            lp.x = g[3]; lp.y = g[4];
            lp.setTitle("NovarioN Dynamic Island");
            if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = Build.VERSION.SDK_INT >= 30 ? 3 /* ALWAYS */ : 1 /* SHORT_EDGES */;
            if (Build.VERSION.SDK_INT >= 30) { try { lp.setFitInsetsTypes(0); } catch (Throwable ignored) {} }
            // Fullscreen apps: status bar hidden -> island hidden (and fully transparent + untouchable, so touches pass through).
            if (Build.VERSION.SDK_INT >= 30) {
                v.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                    public WindowInsets onApplyWindowInsets(View vv, WindowInsets in) {
                        try { if (!Nv153Di.probeOn()) setSbHidden(!in.isVisible(WindowInsets.Type.statusBars())); } catch (Throwable ignored) {}   // 1.23 r2: probe window decides when attached
                        return in;
                    }
                });
            } else {
                v.setOnSystemUiVisibilityChangeListener(new View.OnSystemUiVisibilityChangeListener() {
                    public void onSystemUiVisibilityChange(int vis) { setSbHidden((vis & View.SYSTEM_UI_FLAG_FULLSCREEN) != 0); }
                });
            }
            v.setAlpha(0f);
            if (g[7] != 1) Nv153Di.probeAttach(c, w);   // 1.23 r2 task 4 (the side card sits mid-screen and reads it itself)
            w.addView(v, lp);
            win = v; wlp = lp; winSig = curSig(c, w);   // r32
            applyPortraitLock();   // r22 task 5 (no-op unless landscape + Ikuti lanskap off + collapsed)
            collapseAt = 0;
            applyHidden();
            v.animate().alpha(fsHidden ? 0f : 1f).setDuration(220).start();
        } catch (Throwable t) {
            Log.w(TAG, "137 di add", t);
            win = null; wlp = null;
        }
    }

    static void setSbHidden(boolean h) {
        if (sbHidden == h) return;
        sbHidden = h;
        applyHidden();
    }

    static void applyHidden() {
        try {
            if (win == null || wlp == null) return;
            Context c = ctx();
            boolean h = hiddenNow();
            fsHidden = h;
            if (h) wlp.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE; else wlp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            wlp.alpha = h ? 0f : 1f; // Android 12+: untouchable overlays must be <= 0.8 opaque to let touches through
            win.setAlpha(h ? 0f : 1f);
            try { win.setAnimOn(!h); } catch (Throwable ignored) {}   // 1.08 vc45: no animation frames while hidden
            if (h && win.expanded) win.setExpanded(false);
            WindowManager w = wm();
            if (w != null) w.updateViewLayout(win, wlp);
        } catch (Throwable t) { Log.w(TAG, "137 di hidden", t); }
    }

    /** r32: REAL display size in the current rotation. The app-context metrics/config
     *  stay portrait while another app (game/video) is landscape — that stale size was
     *  the root cause of Menempel-di-atas being huge while other positions shrank. */
    static int[] realSize(Context c, WindowManager w) {
        try {
            DisplayMetrics rm = new DisplayMetrics();
            w.getDefaultDisplay().getRealMetrics(rm);
            if (rm.widthPixels > 0 && rm.heightPixels > 0) return new int[]{rm.widthPixels, rm.heightPixels};
        } catch (Throwable ignored) {}
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        return new int[]{dm.widthPixels, dm.heightPixels};
    }
    static long curSig(Context c, WindowManager w) {
        int[] r = realSize(c, w);
        return Nv188Pure.diSig(r[0], r[1], Nv148DiGeo.pos(sp().getInt(Nv148DiGeo.K_POS, 0)),
                sp().getInt(Nv148DiGeo.K_W, 0), sp().getInt(Nv148DiGeo.K_H, 0), Nv175Di.followLandscape());
    }
    static boolean landNow() {
        Context c = ctx();
        try { int[] r = realSize(c, wm()); return r[0] > r[1]; } catch (Throwable e) { return false; }
    }

    /** 1.23 r2: the hide rule in one place (Nv153DiPure.hidden). */
    static boolean hiddenNow() { return Nv153DiPure.hidden(sbHidden, landNow(), SystemClock.uptimeMillis() < demoUntil); }

    static void removeWin() {
        try { Nv153Di.probeDetach(wm()); } catch (Throwable ignored) {}
        try { if (snapAnim != null) snapAnim.cancel(); } catch (Throwable ignored) {}
        snapAnim = null;
        Nv137DiView v = win;
        win = null; wlp = null; lockSig = 0;
        if (v == null) return;
        try { WindowManager w = wm(); if (w != null) w.removeViewImmediate(v); } catch (Throwable t) { Log.w(TAG, "137 di remove", t); }
    }

    /** Rotation / screen size changed: rebuild with fresh geometry on the next tick. */
    static void onWinConfig() {
        NvUtil.MAIN.post(new Runnable() { public void run() { removeWin(); kick(100); } });
    }

    /** {pillH, gap, cardW, x, y} in px from the camera cutout + user offsets. */
    static int[] place(Context c, WindowManager w) {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        int[] rs = realSize(c, w);   // r32: real rotation-aware size, not stale app metrics
        int W = rs[0];
        Rect cut = null;
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                android.view.DisplayCutout dc = w.getDefaultDisplay().getCutout();
                if (dc != null) for (Rect r : dc.getBoundingRects()) {
                    if (r.top > dp(c, 6) || r.width() > W / 2) continue;
                    if (cut == null || Math.abs(r.centerX() - W / 2) < Math.abs(cut.centerX() - W / 2)) cut = r;
                }
            } catch (Throwable ignored) {}
        }
        int pillH = cut != null ? cut.height() + dp(c, 8) : dp(c, 32);
        pillH = Math.max(dp(c, 28), Math.min(dp(c, 40), pillH));
        // 1.11 vc48: "Tinggi pulau" 40..70 dp (not set = the old automatic height, clamped into the range)
        pillH = dp(c, Nv148DiGeo.height(sp().getInt(Nv148DiGeo.K_H, 0), Math.round(pillH / dm.density)));
        boolean centered = cut != null && Math.abs(cut.centerX() - W / 2) < dp(c, 40);
        int gap = centered ? cut.width() + dp(c, 14) : dp(c, 10);
        int sb = dp(c, 24);
        try { sb = Nv120.statusBar(c); } catch (Throwable ignored) {}
        int top = cut != null ? Math.max(0, cut.centerY() - pillH / 2) : Math.max(dp(c, 2), (sb - pillH) / 2);
        int cardW = Nv187Pure.expandedCardW(W, rs[1], dm.density);   // THE shared expanded card width, all positions (r32 real size)
        int ox = sp().getInt(K_X, 0), oy = sp().getInt(K_Y, 0);
        int x = (centered ? cut.centerX() - W / 2 : 0) + dp(c, ox);
        int y = top + dp(c, oy);
        // 1.11 vc48: "Posisi" Mengambang (as before) / Menempel di atas / di bawah (centred, outside status / nav bar)
        int pos = Nv148DiGeo.pos(sp().getInt(Nv148DiGeo.K_POS, 0));
        int nav = 0;
        try { int id = c.getResources().getIdentifier("navigation_bar_height", "dimen", "android"); if (id > 0) nav = c.getResources().getDimensionPixelSize(id); } catch (Throwable ignored) {}
        // 1.23 r2 task 5: a finger-dragged floating position (fractions of the screen) replaces the camera anchor; the
        // sliders stay as a fine-tune on top of it (they are zeroed when a drag ends)
        if (pos == Nv148DiGeo.POS_FLOAT && Nv153DiPure.dragged(Nv153Di.fx(), Nv153Di.fy())) {
            int[] b = sideBounds(c, w);
            int pwp = Nv155DiPure.floatW(dp(c, Nv148DiGeo.width(sp().getInt(Nv148DiGeo.K_W, 0))), pillH, gap, dm.density, W);   // 1.23 r4: same effective width as the view
            int cx = Nv153DiPure.clamp(Math.round(Nv153Di.fx() * b[3]) + dp(c, ox), dp(c, 4) + pwp / 2, b[3] - dp(c, 4) - pwp / 2);
            x = Nv153DiPure.winX(cx, W);
            y = Nv153DiPure.clamp(Math.round(Nv153Di.fy() * b[2]) + dp(c, oy), 0, b[1] - pillH);
        }
        int[] an = Nv148DiGeo.anchor(pos, x, y, sb, nav, dp(c, 6));
        if (pos == Nv148DiGeo.POS_TOP)   // 1.23 r2 task 6: panel hanging from the top edge, window at y = 0 (under the status bar layer)
            return new int[]{pillH, dp(c, 10), cardW, 0, 0, Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, 2};
        if (pos == Nv148DiGeo.POS_MERGED) {   // r22 task 2/4: fused flush top-centre; dragged portrait position remembered
            int mx = 0, my = 0;
            boolean land = rs[0] > rs[1];   // r32 real
            if (!land && Nv175DiPure.mergedDragged(Nv175Di.mfx(), Nv175Di.mfy())) {
                int[] b = sideBounds(c, w);
                int mw = Nv175DiPure.mergedW(W, dm.density, Nv175Di.content(), 0);
                int mh = Nv175DiPure.mergedH(dm.density, Nv175Di.content());
                int cx = Nv175DiPure.clamp(Math.round(Nv175Di.mfx() * b[3]), mw / 2, b[3] - mw / 2);
                mx = cx - W / 2;
                my = Nv175DiPure.clamp(Math.round(Nv175Di.mfy() * b[2]), 0, b[1] - mh);
            }
            return new int[]{pillH, dp(c, 10), cardW, mx, my, Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, 3};
        }
        if (pos != Nv148DiGeo.POS_FLOAT) gap = dp(c, 10);   // away from the camera: no camera gap inside the pill
        int pw = Nv148DiGeo.width(sp().getInt(Nv148DiGeo.K_W, 0));
        if (an[2] == 2) {   // 1.23 C19 "Menempel di samping": docked to the remembered edge, y from the remembered centre
            int[] b = sideBounds(c, w);
            int sh = Math.round(Nv152DiPure.sideHdp(sp().getInt(Nv148DiGeo.K_H, 0)) * dm.density);
            int sy = Nv152DiPure.sideY(Nv152Di.frac(), b[2], sh, b[0], b[1]);
            return new int[]{pillH, gap, cardW, 0, sy, Gravity.TOP | (Nv152Di.right() ? Gravity.RIGHT : Gravity.LEFT), dp(c, pw), 1};
        }
        return new int[]{pillH, gap, cardW, an[0], an[1], Gravity.TOP | Gravity.CENTER_HORIZONTAL, pw > 0 ? dp(c, pw) : 0, 0};
    }

    // ================================================================== 1.23 C19 side card window
    static android.animation.ValueAnimator snapAnim;
    static int dragX0, dragY0;
    static boolean dragRight;

    /** {topMin, bottomMax, screenH, screenW} in px: below the status bar, above the navigation bar. */
    static int[] sideBounds(Context c, WindowManager w) {
        DisplayMetrics rm = new DisplayMetrics();
        try { w.getDefaultDisplay().getRealMetrics(rm); } catch (Throwable t) { rm = c.getResources().getDisplayMetrics(); }
        int sb = dp(c, 24);
        try { sb = Nv120.statusBar(c); } catch (Throwable ignored) {}
        int nav = 0;
        try { int id = c.getResources().getIdentifier("navigation_bar_height", "dimen", "android"); if (id > 0) nav = c.getResources().getDimensionPixelSize(id); } catch (Throwable ignored) {}
        return new int[]{sb + dp(c, 6), rm.heightPixels - nav - dp(c, 6), rm.heightPixels, rm.widthPixels};
    }


    /** r28 task 4: "Ukuran pulau" scale for the expanded card (every position). */
    static float userScale() {
        try { return Nv184Pure.diUserScale(sp().getInt(Nv148DiGeo.K_W, 0), sp().getInt(Nv148DiGeo.K_H, 0)); }
        catch (Throwable ignored) { return 1f; }
    }
    /** r28 task 7: landscape portrait-lock symmetry shift px (0 when not locked). */
    static int symShift(Context c) {
        try {
            if (!portraitLockedNow()) return 0;
            return Nv184Pure.diSymShift(realSize(c, wm())[0],   // r32 real
                    c.getResources().getDisplayMetrics().density);
        } catch (Throwable ignored) { return 0; }
    }
    static boolean lockRightEdge() {
        try { WindowManager w = wm(); return w != null && w.getDefaultDisplay().getRotation() == 3; }
        catch (Throwable ignored) { return false; }
    }
    /**
     * r28 task 4 root-cause guard: the expanded window is sized EXPLICITLY to the
     * scaled card (was WRAP_CONTENT, which in side/merged mode could keep the
     * collapsed pill/side width and clip the card edges — AI logo / lyrics icon
     * missing). Full expanded content (same card as Mengambang) in all positions.
     */
    static void sizeExpandedWindow(Context c, Nv137DiView v, float scale) {
        int cw = v.cardW > 0 ? v.cardW : dp(c, 320);
        v.ensureCardControls();   // r29: controls visible BEFORE measuring (r28 measured first)
        v.card.measure(View.MeasureSpec.makeMeasureSpec(cw, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int ch = Math.max(1, v.card.getMeasuredHeight());
        int[] rs = realSize(c, wm());   // r32 real size
        int SW = rs[0], SH = rs[1];
        float sc = scale;   // r32: Nv188Pure.expScale already fit-capped, identical all positions
        v.card.setPivotX(cw / 2f); v.card.setPivotY(0f);
        v.card.setScaleX(sc); v.card.setScaleY(sc);
        v.expScale = sc;
        // r29 root cause of clipped buttons: at scale < 1 the window is shorter
        // than the card's natural height, so the card was laid out capped at the
        // window height and its bottom row (buttons) was cut off. Lay the card
        // out at its exact natural size (exact lp height wins over the parent
        // cap) and don't clip children to the window; the scaled drawing then
        // fits the window exactly with every button visible.
        android.widget.FrameLayout.LayoutParams lp =
                (android.widget.FrameLayout.LayoutParams) v.card.getLayoutParams();
        if (lp != null && (lp.width != cw || lp.height != ch)) {
            lp.width = cw; lp.height = ch;
            v.card.setLayoutParams(lp);
        }
        v.setClipChildren(false); v.setClipToPadding(false);
        int[] win = Nv184Pure.expandedWindow(cw, ch, sc, SW, SH);
        wlp.width = win[0];
        wlp.height = Math.min(SH, Nv185Pure.expandedWinH(ch, sc, dp(c, 2)));
    }
    /**
     * 257: waveform menu panel (Nv153DiFx) lives below the expanded card inside
     * this window. Since r28 the expanded window is explicitly card-sized, so
     * the panel was clipped outside the window surface and the waveform tap
     * looked dead. Grow the window to fit the panel (shift up / clamp height
     * to the real screen, Nv257DiMenuPure.fit); returns the panel height to
     * lay out in root coordinates, or -1 when it cannot fit. diPanelClosed()
     * restores the card-sized window through shape().
     */
    static boolean panelClosing;
    static int fitDiPanel(int panelTop, int wantH, int wantW) {
        try {
            Nv137DiView v = win;
            WindowManager w = wm();
            Context c = ctx();
            if (v == null || wlp == null || w == null || c == null || !v.expanded) return -1;
            float rootScale = v.topMode ? Math.max(0.1f, v.getScaleX()) : 1f;   // top mode scales the root
            int[] rs = realSize(c, w);
            int[] fit = Nv257DiMenuPure.fit(panelTop, wantH, rootScale, wlp.y, rs[1], dp(c, 6), dp(c, 140));
            if (fit[0] <= 0) return -1;
            wlp.y = fit[1];
            wlp.width = Math.max(wlp.width, Math.round(wantW * rootScale));
            wlp.height = Math.max(wlp.height, fit[2]);
            v.setClipChildren(false); v.setClipToPadding(false);
            w.updateViewLayout(v, wlp);
            return fit[0];
        } catch (Throwable t) { Log.w(TAG, "257 fitDiPanel", t); return -1; }
    }

    /** 257: panel closed -> back to the card-sized (or collapsed) window. No-op for a stale host. */
    static void diPanelClosed(Object hostView) {
        try {
            if (panelClosing) return;              // shape() is already restoring
            if (hostView == null || hostView != win) return;
            shape();
        } catch (Throwable t) { Log.w(TAG, "257 diPanelClosed", t); }
    }

    /** r29: undo the exact-height card layout on collapse (wrap again). */
    static void restoreCardLayout(Nv137DiView v) {
        try {
            android.widget.FrameLayout.LayoutParams lp =
                    (android.widget.FrameLayout.LayoutParams) v.card.getLayoutParams();
            if (lp != null && lp.height > 0 && !v.topMode) {
                lp.height = android.widget.FrameLayout.LayoutParams.WRAP_CONTENT;
                v.card.setLayoutParams(lp);
            }
        } catch (Throwable ignored) {}
    }

    /** r32: top-panel header allowance, same for every position (equal expanded size). */
    static int headerH(Context c) { return dp(c, Nv148DiGeo.height(sp().getInt(Nv148DiGeo.K_H, 0), 0) + 14); }
    /** r32: THE expanded scale — identical formula/inputs in all 4 positions. */
    static float expScaleFor(Context c, int cardW, int cardH) {
        int[] rs = realSize(c, wm());
        return Nv188Pure.expScale(userScale(), cardW, cardH, headerH(c), rs[0], rs[1],
                c.getResources().getDisplayMetrics().density);
    }

    /** r22: collapsed <-> expanded re-place for side / merged / portrait-locked windows. */
    static void shape() {
        try {
            Nv137DiView v = win;
            if (v == null || wlp == null) return;
            // 257: collapsing closes the waveform menu panel at once (its sync tick
            // would close it up to 500 ms later, leaving a panel-sized window behind)
            if (!v.expanded && !panelClosing) {
                panelClosing = true;
                try { Nv153DiHook.closePanel(); } finally { panelClosing = false; }
            }
            if (v.sideMode) {
                if (v.expanded) { v.setRotation(0f); wlp.width = WindowManager.LayoutParams.WRAP_CONTENT; wlp.height = WindowManager.LayoutParams.WRAP_CONTENT; }
                sideShape(); applyPortraitLock(); return;
            }
            if (portraitLockedNow() && !v.expanded) { applyPortraitLock(); return; }
            // expanded (or back to collapsed): normal landscape/portrait placement, no rotation
            Context c = ctx(); WindowManager w = wm();
            if (c == null || w == null) return;
            int[] g = place(c, w);
            lockSig = 0;
            v.clearLock();   // r25 task 1
            v.setRotation(0f);
            wlp.width = WindowManager.LayoutParams.WRAP_CONTENT;
            wlp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            wlp.gravity = g[5];
            wlp.x = v.expanded && v.mergedMode ? 0 : g[3];
            wlp.y = g[4];
            if (v.expanded && v.topMode && v.topE != null) {
                // r31 (Nova Nt1): Menempel di atas expanded gets the SAME treatment as the
                // other positions — Ukuran pulau card scale + landscape shrink + explicit
                // window — instead of its own unscaled panel that clipped in landscape
                // fullscreen. Content width already = shared cardW (Nv187Pure).
                v.ensureCardControls();
                int cw = v.topE.contentW;
                v.card.measure(View.MeasureSpec.makeMeasureSpec(cw, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                int ch = Math.max(1, v.card.getMeasuredHeight());
                int bodyH = v.topE.contentT + ch + dp(c, 12);
                float sc = expScaleFor(c, cw, ch);   // r32: same scale as every other position
                v.setClipChildren(false); v.setClipToPadding(false);
                v.setPivotX(v.topE.viewW / 2f); v.setPivotY(0f);
                v.setScaleX(sc); v.setScaleY(sc);
                v.expScale = sc;
                // r32: window stays NATURAL size; root scale shrinks the drawing inside it.
                // (r31 also shrank the window -> double shrink + clipped buttons.)
                wlp.width = Math.max(1, v.topE.viewW);
                wlp.height = bodyH + dp(c, 6);
                wlp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
                wlp.x = Nv184Pure.expandedShiftX(symShift(c), lockRightEdge());
                wlp.y = 0;
            } else if (v.expanded && !v.topMode) {
                // r28 task 4: Ukuran pulau sizes the expanded card in EVERY position
                // (Mengambang / Menempel di samping / Menyatu di tepi; Menempel di atas
                // is already slider-sized by its panel geometry). r25 landscape shrink
                // still caps it; r27: expand animation ends at expScale (clipping fix).
                int cw = v.cardW > 0 ? v.cardW : dp(c, 320);
                v.card.measure(View.MeasureSpec.makeMeasureSpec(cw, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                int ch = Math.max(1, v.card.getMeasuredHeight());
                float sc = expScaleFor(c, cw, ch);   // r32 unified
                sizeExpandedWindow(c, v, sc);
                wlp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
                // r28 task 7: landscape follow-OFF, card shifts toward the pill edge
                wlp.x = Nv184Pure.expandedShiftX(symShift(c), lockRightEdge());
                wlp.y = Nv183Pure.clampWinY(wlp.y, wlp.height, realSize(c, w)[1], dp(c, 6));   // r32 real
            } else if (!v.expanded) {
                if (v.topMode && v.topC != null) {   // r32: explicit collapsed size = Mengambang pill size
                    wlp.width = v.topC.viewW; wlp.height = v.topC.h + dp(c, 6);
                    wlp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL; wlp.x = 0; wlp.y = 0;
                }
                v.setScaleX(1f); v.setScaleY(1f);   // undo top-panel expanded scale
                v.card.setScaleX(1f); v.card.setScaleY(1f);
                v.expScale = 1f;
                restoreCardLayout(v);   // r29
            }
            w.updateViewLayout(v, wlp);
            applyPortraitLock();
        } catch (Throwable t) { Log.w(TAG, "175 di shape", t); }
    }

    static long lockSig;   // r24: portrait-lock placement signature (tick re-apply guard)
    static boolean portraitLockedNow() {
        return Nv175DiPure.portraitLocked(landNow(), Nv175Di.followLandscape());
    }

    /**
     * r22 task 5, Ikuti lanskap OFF: in landscape the collapsed island stays in portrait orientation at
     * the portrait camera-area position — fused to the short edge where the camera now is, rotated so it
     * reads in portrait. Expanded card opens normally (landscape, unrotated); collapsing re-locks.
     * No-op in portrait or when following landscape.
     */
    static void applyPortraitLock() {
        try {
            Nv137DiView v = win;
            WindowManager w = wm();
            Context c = ctx();
            if (v == null || wlp == null || w == null || c == null) return;
            if (!portraitLockedNow() || v.expanded) return;
            int pw, ph;
            if (v.mergedMode) { pw = v.merged.wantW > 0 ? v.merged.wantW : dp(c, 210); ph = Nv175DiPure.mergedH(c.getResources().getDisplayMetrics().density, Nv175Di.content()); }
            else if (v.sideMode) { pw = v.sideW; ph = v.sideH; }
            else if (v.topMode && v.topC != null) { pw = v.topC.viewW; ph = v.topC.h; }
            else { pw = v.pill.getWidth() > 0 ? v.pill.getWidth() : dp(c, 225); ph = v.pillH > 0 ? v.pillH : dp(c, 45); }
            // r25 task 1 ROOT CAUSE (tiny sliver in ML, follow OFF): r24 kept the window
            // pw x ph and rotated the root view +-90 inside it; the window SURFACE clips
            // drawing, so only a ph-tall strip of the rotated pill survived. Fix: window =
            // swapped rect ph x pw flush to the camera short edge (full portrait size,
            // vertically centred, all 4 positions, fullscreen included), children keep
            // portrait coordinates and the canvas rotates inside the window
            // (Nv137DiView.setLock/dispatchDraw) — nothing is clipped or squeezed.
            int[] rs = realSize(c, w);   // r32 real
            int SW = rs[0], SH = rs[1];
            pw = Nv181Pure.lockPw(pw, SH, dp(c, 8), dp(c, 160));
            if (ph <= 0) ph = dp(c, 40);
            v.setAlpha(1f); v.setVisibility(View.VISIBLE);
            try { v.setClipChildren(false); v.setClipToPadding(false); } catch (Throwable ignored) {}
            int rot = 1;
            try { rot = w.getDefaultDisplay().getRotation(); } catch (Throwable ignored) {}
            int[] lk = Nv181Pure.lockWindow(rot, pw, ph, SW, SH);
            long sig = ((long) rot << 56) ^ ((long) pw << 32) ^ ((long) ph << 16) ^ SW ^ SH ^ ((long) symShift(c) << 8);   // r28 symmetry
            if (sig == lockSig && v.lockMode && v.lockDeg == lk[4]) return;   // already placed (tick re-apply is free)
            lockSig = sig;
            v.card.setScaleX(1f); v.card.setScaleY(1f);
            v.setLock(pw, ph, lk[4]);
            wlp.width = lk[2]; wlp.height = lk[3];
            wlp.gravity = Gravity.TOP | Gravity.LEFT;
            // r28 task 7: pill moves inward (toward centre) by the symmetry shift
            wlp.x = Nv184Pure.lockShiftX(lk[0], lk[2], SW, symShift(c), rot == 3);
            wlp.y = lk[1];
            wlp.alpha = 1f;
            wlp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            w.updateViewLayout(v, wlp);
            // rotated child may overflow the swapped window: root tap = expand, hold = hide
            v.setOnTouchListener(new View.OnTouchListener() {
                long downAt; float dx0, dy0;
                public boolean onTouch(View vv, android.view.MotionEvent e) {
                    if (!portraitLockedNow() || win == null || win.expanded) return false;
                    switch (e.getActionMasked()) {
                        case android.view.MotionEvent.ACTION_DOWN:
                            downAt = SystemClock.uptimeMillis(); dx0 = e.getRawX(); dy0 = e.getRawY(); return true;
                        case android.view.MotionEvent.ACTION_UP:
                            long dt = SystemClock.uptimeMillis() - downAt;
                            float mv = Math.max(Math.abs(e.getRawX() - dx0), Math.abs(e.getRawY() - dy0));
                            if (win != null && win.act != null && mv < dp(ctx(), 24)) {
                                if (dt > 550) win.act.hide(); else win.act.tap();
                            }
                            return true;
                        default: return true;
                    }
                }
            });
        } catch (Throwable t) { Log.w(TAG, "175 di portrait lock", t); }
    }

    /** Collapsed <-> expanded in side mode: the full card opens centred at the side card's height; collapsing docks it again. */
    static void sideShape() {
        try {
            Nv137DiView v = win;
            WindowManager w = wm();
            Context c = ctx();
            if (v == null || wlp == null || w == null || c == null || !v.sideMode) return;
            if (snapAnim != null) { snapAnim.cancel(); snapAnim = null; }
            int[] b = sideBounds(c, w);
            int sy = Nv152DiPure.sideY(Nv152Di.frac(), b[2], v.sideH, b[0], b[1]);
            if (v.expanded) {
                v.clearLock();   // r25 task 1
                int ch = v.card.getMeasuredHeight();
                if (ch <= 0) {
                    v.card.measure(View.MeasureSpec.makeMeasureSpec(v.cardW, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                    ch = v.card.getMeasuredHeight();
                }
                // r28 task 4: Ukuran pulau sizes the expanded card here too; explicit
                // window = scaled card (WRAP could clip AI logo / lyrics at the edges).
                // r25 landscape shrink still caps it; r27 animation ends at expScale.
                float sc = expScaleFor(c, v.cardW, Math.max(1, ch));   // r32 unified
                sizeExpandedWindow(c, v, sc);
                ch = wlp.height;
                wlp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
                // r28 task 7: landscape follow-OFF symmetry shift toward the pill edge
                wlp.x = c != null ? Nv184Pure.expandedShiftX(symShift(c), lockRightEdge()) : 0;
                wlp.y = Nv183Pure.clampWinY(Nv152DiPure.cardY(sy, v.sideH, ch, b[0], b[1]),
                        Math.max(1, ch), b[2], dp(ctx(), 6));   // r27: whole card on screen
            } else {
                v.card.setScaleX(1f); v.card.setScaleY(1f);
                restoreCardLayout(v);   // r29
                wlp.width = WindowManager.LayoutParams.WRAP_CONTENT;   // r25: undo lock window size
                wlp.height = WindowManager.LayoutParams.WRAP_CONTENT;
                wlp.gravity = Gravity.TOP | (v.sideRight ? Gravity.RIGHT : Gravity.LEFT);
                wlp.x = 0;
                wlp.y = sy;
            }
            w.updateViewLayout(v, wlp);
        } catch (Throwable t) { Log.w(TAG, "152 di shape", t); }
    }

    /** Side card drag: phase 0 start / 1 move / 2 release (snap to the nearest edge with a short slide, remembered). */
    static void sideDrag(int phase, float dx, float dy) {
        try {
            final Nv137DiView v = win;
            final WindowManager w = wm();
            Context c = ctx();
            if (v == null || wlp == null || w == null || c == null || !v.sideMode || v.expanded) return;
            int[] b = sideBounds(c, w);
            if (phase == 0) {
                if (snapAnim != null) { snapAnim.cancel(); snapAnim = null; }
                dragX0 = wlp.x; dragY0 = wlp.y; dragRight = v.sideRight;
                touchedNow();
                return;
            }
            int side = dragRight ? Nv152DiPure.SIDE_RIGHT : Nv152DiPure.SIDE_LEFT;
            int x = Nv152DiPure.dragX(side, dx + (dragRight ? -dragX0 : dragX0), b[3], v.sideW);
            int y = Nv152DiPure.dragY(dragY0, dy, v.sideH, b[0], b[1]);
            if (phase == 1) {
                wlp.x = x; wlp.y = y;
                w.updateViewLayout(v, wlp);
                return;
            }
            // release: snap
            int ns = Nv152DiPure.snapSide(Nv152DiPure.centreX(side, x, b[3], v.sideW), b[3]);
            final boolean right = ns == Nv152DiPure.SIDE_RIGHT;
            if (right != dragRight) {
                x = Nv152DiPure.flipX(x, b[3], v.sideW);
                v.setSide(true, right, sp().getInt(Nv148DiGeo.K_W, 0), sp().getInt(Nv148DiGeo.K_H, 0));
                wlp.gravity = Gravity.TOP | (right ? Gravity.RIGHT : Gravity.LEFT);
            }
            wlp.x = x; wlp.y = y;
            w.updateViewLayout(v, wlp);
            Nv152Di.save(right, Nv152DiPure.fracOf(y, v.sideH, b[2]));
            final android.animation.ValueAnimator va = android.animation.ValueAnimator.ofInt(x, 0);
            va.setDuration(Math.min(320, 120 + x / 3));
            va.setInterpolator(Nv169Perf.SPRING);   // r18-perf: spring snap-back, same duration
            va.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(android.animation.ValueAnimator a) {
                    try { if (win != v || wlp == null) { a.cancel(); return; } wlp.x = (Integer) a.getAnimatedValue(); w.updateViewLayout(v, wlp); } catch (Throwable ignored) {}
                }
            });
            snapAnim = va;
            va.start();
        } catch (Throwable t) { Log.w(TAG, "152 di drag", t); }
    }

    /** 1.23 r2 task 6: {screen width, status bar height, camera centre x (0 = none), camera centre y (0 = none)} px. */
    static int[] topInfo(Context c, WindowManager w) {
        int W = realSize(c, w)[0];   // r32 real
        int sb = dp(c, 24);
        try { sb = Nv120.statusBar(c); } catch (Throwable ignored) {}
        int cx = 0, cy = 0;
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                android.view.DisplayCutout dc = w.getDefaultDisplay().getCutout();
                if (dc != null) for (Rect r : dc.getBoundingRects()) {
                    if (r.top > dp(c, 6) || r.width() > W / 2) continue;
                    if (cx == 0 || Math.abs(r.centerX() - W / 2) < Math.abs(cx - W / 2)) { cx = r.centerX(); cy = r.centerY(); }
                }
            } catch (Throwable ignored) {}
        }
        return new int[]{W, sb, cx, cy};
    }

    // ================================================================== 1.23 r2 task 5: "Mengambang" finger drag
    static int fCx0, fY0;

    /** Floating pill drag: phase 0 start / 1 move (follows the finger anywhere) / 2 release (magnetic snap + remembered). */
    static void floatDrag(int phase, float dx, float dy) {
        try {
            final Nv137DiView v = win;
            final WindowManager w = wm();
            Context c = ctx();
            if (v == null || wlp == null || w == null || c == null || v.sideMode || v.topMode || v.expanded) return;
            if (portraitLockedNow()) return;   // r22 task 5: no drag while portrait-locked in landscape (axes rotated)
            int[] b = sideBounds(c, w);   // {topMin, bottomMax, screenH, screenW}
            int W = b[3];   // r32 real width
            int pw = v.mergedMode ? (v.merged.wantW > 0 ? v.merged.wantW : dp(c, 210))
                    : v.pill.getWidth() > 0 ? v.pill.getWidth() : v.pillW;
            int ph = v.mergedMode ? Nv175DiPure.mergedH(c.getResources().getDisplayMetrics().density, Nv175Di.content())
                    : v.pill.getHeight() > 0 ? v.pill.getHeight() : v.pillH;
            int m = dp(c, 4);
            if (phase == 0) {
                if (snapAnim != null) { snapAnim.cancel(); snapAnim = null; }
                fCx0 = Nv153DiPure.cxOf(wlp.x, W); fY0 = wlp.y;
                touchedNow();
                return;
            }
            int cx = v.mergedMode ? Nv175DiPure.dragCx(fCx0, dx, W, pw) : Nv153DiPure.dragCx(fCx0, dx, W, pw, m);
            int y = v.mergedMode ? Nv175DiPure.dragY(fY0, dy, ph, b[1]) : Nv153DiPure.dragY(fY0, dy, ph, 0, b[1]);
            if (phase == 1) { wlp.x = Nv153DiPure.winX(cx, W); wlp.y = y; w.updateViewLayout(v, wlp); return; }
            // release: snap to the camera / centre / edges and the camera row, then remember
            int[] home = homeFloat(c, w, ph);
            int snap = dp(c, 18);
            final int tx = v.mergedMode ? Nv175DiPure.snapCx(cx, W, pw, snap) : Nv153DiPure.snapCx(cx, W, pw, m, home[0], snap);
            final int ty = v.mergedMode ? Nv175DiPure.snapY(y, snap, b[1], ph) : Nv153DiPure.snapY(y, home[1], snap, 0, b[1], ph);
            if (v.mergedMode) Nv175Di.saveMerged(Nv175DiPure.frac(tx, b[3]), Nv175DiPure.frac(ty, b[2]), Nv175DiPure.isHome(tx, ty, W));   // r22 task 4
            else Nv153Di.saveFloat(Nv153DiPure.frac(tx, b[3]), Nv153DiPure.frac(ty, b[2]));
            final int sx = cx, sy = y;
            final android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
            va.setDuration(180);
            va.setInterpolator(Nv169Perf.SPRING);   // r18-perf: spring snap-back, same duration
            final int Wf = W;
            va.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(android.animation.ValueAnimator a) {
                    try {
                        if (win != v || wlp == null) { a.cancel(); return; }
                        float f = (Float) a.getAnimatedValue();
                        wlp.x = Nv153DiPure.winX(Math.round(sx + (tx - sx) * f), Wf); wlp.y = Math.round(sy + (ty - sy) * f);
                        w.updateViewLayout(v, wlp);
                    } catch (Throwable ignored) {}
                }
            });
            snapAnim = va;
            va.start();
            refreshDialog();   // the page's sliders show 0 again
        } catch (Throwable t) { Log.w(TAG, "153 di drag", t); }
    }

    /** {centre x, top y} px of the original camera-anchored floating position (snap target). */
    static int[] homeFloat(Context c, WindowManager w, int pillH) {
        int[] ti = topInfo(c, w);
        int W = ti[0];   // r32 real
        int cx = ti[2] > 0 && Math.abs(ti[2] - W / 2) < dp(c, 40) ? ti[2] : W / 2;
        int y = ti[3] > 0 ? Math.max(0, ti[3] - pillH / 2) : Math.max(dp(c, 2), (ti[1] - pillH) / 2);
        return new int[]{cx, y};
    }

    /** 1.08 vc45: preset / corner radius changed -> restyle the live island (and show it briefly when asked). */
    static void restyle(boolean show) {
        try { if (win != null) win.setTheme(Nv145Di.theme(), Nv145Di.radPct()); } catch (Throwable t) { Log.w(TAG, "145 di restyle", t); }
        if (show) demo();
    }

    /** Settings sliders: move the live island (re-place) and keep it visible for a moment even while NovarioN is open. */
    static void demo() {
        if (!sp().getBoolean(K_ON, false) || !canDraw()) return;
        demoUntil = SystemClock.uptimeMillis() + 2500;
        try {
            if (win != null && wlp != null) {
                Context c = ctx();
                int[] g = place(c, wm());
                if (g[7] != win.mode() || curSig(c, wm()) != winSig) { removeWin(); kick(0); return; }   // r32: mode/size changed -> rebuild
                if (!win.expanded && !win.fDragging) { wlp.x = g[3]; wlp.y = g[4]; wlp.gravity = g[5]; }
                if (win.mergedMode) { win.merged.setScreenW(realSize(c, wm())[0]); win.merged.measureWant(); win.merged.invalidate(); }   // r32 real
                applyHidden();
                applyPortraitLock();   // r22 task 5
            }
        } catch (Throwable ignored) {}
        kick(0);
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() { kick(0); } }, 2600);
    }

    // ================================================================== permission
    static void checkWant() {
        try {
            if (!sp().getBoolean(K_WANT, false)) return;
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                try {
                    if (!sp().getBoolean(K_WANT, false)) return;
                    sp().edit().putBoolean(K_WANT, false).apply();
                    if (canDraw()) {
                        sp().edit().putBoolean(K_ON, true).apply();
                        NvUtil.toast(t("di137_ok_on"));
                    } else NvUtil.toast(t("di137_no_perm"));
                    refreshDialog();
                    Nv144Fx.diBump();   // 1.07 vc44: row "· Aktif" after the permission screen
                } catch (Throwable ignored) {}
            } }, 450); // Android 8 reports the new permission a moment late
        } catch (Throwable ignored) {}
    }

    static void refreshDialog() {
        try {
            Runnable r = curRefresh == null ? null : curRefresh.get();
            if (r != null) r.run();
        } catch (Throwable ignored) {}
    }

    static void askPermission(final Activity a) {
        final Nv120.Th th = Nv120.th(a);
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(a, 22), dp(a, 22), dp(a, 22), dp(a, 14));
        col.setBackground(Nv120.box(th.card, dp(a, 24), th.line, 1));
        TextView tt = Nv120.tv(a, t("di137_perm_t"), 18f, th.fg, true);
        col.addView(tt);
        TextView b = Nv120.tv(a, t("di137_perm_b"), 14.5f, th.fg2, false);
        b.setLineSpacing(0f, 1.15f);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(a, 10);
        col.addView(b, bl);
        LinearLayout btns = new LinearLayout(a);
        btns.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        TextView no = Nv120.tv(a, t("di137_cancel"), 15f, th.fg2, true);
        no.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
        TextView go = Nv120.tv(a, t("di137_perm_go"), 15f, th.onAcc, true);
        go.setPadding(dp(a, 18), dp(a, 10), dp(a, 18), dp(a, 10));
        go.setBackground(Nv120.box(th.acc, dp(a, 20), 0, 0));
        btns.addView(no);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, -2); gl.leftMargin = dp(a, 8);
        btns.addView(go, gl);
        LinearLayout.LayoutParams btl = new LinearLayout.LayoutParams(-1, -2); btl.topMargin = dp(a, 16);
        col.addView(btns, btl);
        no.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            d.dismiss();
            try {
                sp().edit().putBoolean(K_WANT, true).apply();
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.getPackageName()));
                a.startActivity(i);
            } catch (Throwable t) {
                try {
                    a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
                } catch (Throwable t2) { sp().edit().putBoolean(K_WANT, false).apply(); NvUtil.toast(t("di137_fail")); }
            }
        } });
        d.setContentView(col);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(Math.min(a.getResources().getDisplayMetrics().widthPixels - dp(a, 32), dp(a, 420)), -2);
        }
        d.show();
    }

    // ================================================================== settings sheet
    public static void openSettings(final Activity a) {
        String e = openSettingsOrError(a);
        if (e != null) { try { NvUtil.toast(t("di138_err") + e); } catch (Throwable ignored) {} }
    }

    /** null = sheet shown; otherwise a short reason (shown in a toast by the caller). */
    static String openSettingsOrError(final Activity a) {
        if (a == null) return "activity null";
        try { init(a); } catch (Throwable ignored) {}
        try { track(a); } catch (Throwable ignored) {}
        try { return Nv145Di.page(a); } catch (Throwable t145) { Log.w(TAG, "145 di page -> old sheet", t145); }   // 1.08 vc45: page "Dynamic Island" (1.23: was "Dynamic Island dan widget")
        try {
            final Nv120.Th th = Nv120.th(a);
            final Dialog d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dp(a, 20), dp(a, 14), dp(a, 20), dp(a, 18));
            GradientDrawable bg = new Nv225Gd();
            bg.setColor(th.bg);
            float r = dp(a, 26);
            bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
            col.setBackground(bg);
            // grab handle
            View hnd = new View(a);
            hnd.setBackground(Nv120.box(th.line | 0x40000000, dp(a, 3), 0, 0));
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(a, 38), dp(a, 5)); hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = dp(a, 12);
            col.addView(hnd, hl);
            col.addView(Nv120.tv(a, t("di137_title"), 21f, th.fg, true));
            TextView desc = Nv120.tv(a, t("di137_desc"), 14f, th.fg2, false);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, -2); dl.topMargin = dp(a, 4);
            col.addView(desc, dl);

            // ---- preview: a mock phone top edge with the camera and our pill
            final FrameLayout pv = new FrameLayout(a);
            pv.setBackground(Nv120.box(th.card2, dp(a, 22), 0, 0));
            pv.setClipChildren(true);
            View cam = new View(a);
            cam.setBackground(Nv120.box(0xFF000000, dp(a, 6), 0x33FFFFFF, 1));
            FrameLayout.LayoutParams caml = new FrameLayout.LayoutParams(dp(a, 12), dp(a, 12), Gravity.TOP | Gravity.CENTER_HORIZONTAL); caml.topMargin = dp(a, 14);
            final Nv137DiView prev = new Nv137DiView(a, true);
            prev.geometry(dp(a, 26), dp(a, 22), dp(a, 300), th.acc);
            prev.title.setTextSize(10f);
            try { prev.cover.setImageDrawable(a.getPackageManager().getApplicationIcon(a.getPackageName())); } catch (Throwable ignored) {}
            prev.update("~demo", "NovarioN", "Novarion Cosmos", null, true, 83000, 214000);
            final FrameLayout.LayoutParams prl = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL); prl.topMargin = dp(a, 7);
            pv.addView(prev, prl);
            pv.addView(cam, caml);
            LinearLayout.LayoutParams pvl = new LinearLayout.LayoutParams(-1, dp(a, 82)); pvl.topMargin = dp(a, 14);
            col.addView(pv, pvl);

            // ---- rows card
            LinearLayout rows = new LinearLayout(a);
            rows.setOrientation(LinearLayout.VERTICAL);
            rows.setBackground(Nv120.box(th.card, dp(a, 22), 0, 0));
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = dp(a, 14);
            col.addView(rows, rl);
            LinearLayout sr = new LinearLayout(a);
            sr.setGravity(Gravity.CENTER_VERTICAL);
            sr.setPadding(dp(a, 18), dp(a, 14), dp(a, 14), dp(a, 14));
            LinearLayout stx = new LinearLayout(a); stx.setOrientation(LinearLayout.VERTICAL);
            stx.addView(Nv120.tv(a, t("di137_title"), 17f, th.fg, false));
            final TextView ssum = Nv120.tv(a, summary(), 13.5f, th.fg2, false);
            stx.addView(ssum);
            sr.addView(stx, new LinearLayout.LayoutParams(0, -2, 1f));
            final Switch sw = new Switch(a);
            try {
                int[][] states = {{android.R.attr.state_checked}, {}};
                sw.setThumbTintList(new android.content.res.ColorStateList(states, new int[]{th.acc, th.dark ? 0xFFBDBDBD : 0xFFF5F5F5}));
                sw.setTrackTintList(new android.content.res.ColorStateList(states, new int[]{(th.acc & 0x00FFFFFF) | 0x88000000, th.dark ? 0x55FFFFFF : 0x40000000}));
            } catch (Throwable ignored) {}
            sr.addView(sw);
            rows.addView(sr);
            final LinearLayout sliders = new LinearLayout(a);
            sliders.setOrientation(LinearLayout.VERTICAL);
            sliders.setPadding(dp(a, 18), 0, dp(a, 18), dp(a, 12));
            View div = new View(a); div.setBackgroundColor(th.line);
            sliders.addView(div, new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 1))));
            final TextView vv = slider(a, sliders, th, t("di137_vpos"), 0, 40, sp().getInt(K_Y, 0), K_Y, 0, prev, prl);
            final TextView hv = slider(a, sliders, th, t("di137_hpos"), 0, 80, sp().getInt(K_X, 0) + 40, K_X, -40, prev, prl);
            TextView live = Nv120.tv(a, t("di137_live"), 12.5f, th.fg2, false);
            LinearLayout.LayoutParams lvl = new LinearLayout.LayoutParams(-1, -2); lvl.topMargin = dp(a, 6);
            sliders.addView(live, lvl);
            rows.addView(sliders);
            TextView how = Nv120.tv(a, t("di137_how"), 12.5f, th.fg2, false);
            how.setLineSpacing(0f, 1.15f);
            LinearLayout.LayoutParams hw = new LinearLayout.LayoutParams(-1, -2); hw.topMargin = dp(a, 12);
            col.addView(how, hw);
            TextView done = Nv120.tv(a, t("di137_done"), 15.5f, th.onAcc, true);
            done.setGravity(Gravity.CENTER);
            done.setPadding(0, dp(a, 12), 0, dp(a, 12));
            done.setBackground(Nv120.box(th.acc, dp(a, 24), 0, 0));
            LinearLayout.LayoutParams dnl = new LinearLayout.LayoutParams(-1, -2); dnl.topMargin = dp(a, 16);
            col.addView(done, dnl);
            done.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });

            final boolean[] busy = {false};
            final Runnable refresh = new Runnable() { public void run() {
                busy[0] = true;
                boolean lk = Nv158Set.locked();   // r7-set #8: switch dimmed + note in Efisien
                boolean on = !lk && sp().getBoolean(K_ON, false) && canDraw();
                sw.setChecked(on);
                sw.setEnabled(!lk);
                sw.setAlpha(lk ? 0.45f : 1f);
                ssum.setText(lk ? Nv158Set.lockedNote() : summary());
                sliders.setAlpha(on ? 1f : 0.45f);
                for (int i = 0; i < sliders.getChildCount(); i++) setEnabledDeep(sliders.getChildAt(i), on);
                busy[0] = false;
            } };
            curRefresh = new WeakReference<Runnable>(refresh);
            refresh.run();
            sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(android.widget.CompoundButton b, boolean v) {
                    if (busy[0]) return;
                    if (Nv158Set.locked()) { refresh.run(); Nv158Set.toastLocked(); return; }   // r7-set #8
                    if (v && !canDraw()) {
                        refresh.run(); // stays off until the permission is granted
                        askPermission(a);
                        return;
                    }
                    sp().edit().putBoolean(K_ON, v).putBoolean(K_WANT, false).apply();
                    if (!v) removeWin(); else demo();
                    refresh.run();
                    Nv144Fx.diBump();   // 1.07 vc44
                    kick(0);
                }
            });
            sr.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (Nv158Set.locked()) Nv158Set.toastLocked(); else sw.toggle(); } });   // r7-set #8
            d.setContentView(col);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                w.setLayout(-1, -2);
                w.setGravity(Gravity.BOTTOM);
                WindowManager.LayoutParams lp = w.getAttributes(); lp.dimAmount = 0.3f; w.setAttributes(lp);
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            }
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                public void onDismiss(android.content.DialogInterface di) { curRefresh = null; }
            });
            d.show();
            return null;
        } catch (Throwable t) {
            Log.w(TAG, "137 di settings", t);
            String m = t.getMessage();
            return t.getClass().getSimpleName() + (m == null ? "" : ": " + (m.length() > 80 ? m.substring(0, 80) : m));
        }
    }

    static void setEnabledDeep(View v, boolean e) {
        v.setEnabled(e);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) setEnabledDeep(g.getChildAt(i), e);
        }
    }

    /** Label row + SeekBar; stores progress + shift (dp) into key and moves the preview + live island. */
    static TextView slider(final Activity a, LinearLayout parent, Nv120.Th th, String label, int min, int max, int val, final String key, final int shift,
                           final Nv137DiView prev, final FrameLayout.LayoutParams prl) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(a, 12), 0, 0);
        r.addView(Nv120.tv(a, label, 15f, th.fg, false), new LinearLayout.LayoutParams(0, -2, 1f));
        final TextView vt = Nv120.tv(a, fmt(val + shift), 13.5f, th.fg2, false);
        r.addView(vt);
        parent.addView(r);
        SeekBar sb = new SeekBar(a);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, Math.min(max - min, val - min)));
        try {
            sb.setProgressTintList(android.content.res.ColorStateList.valueOf(th.acc));
            sb.setThumbTintList(android.content.res.ColorStateList.valueOf(th.acc));
        } catch (Throwable ignored) {}
        parent.addView(sb, new LinearLayout.LayoutParams(-1, -2));
        movePreview(a, prev, prl);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                int dpv = v + shift;
                vt.setText(fmt(dpv));
                if (!user) return;
                sp().edit().putInt(key, dpv).apply();
                movePreview(a, prev, prl);
                demo();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) { demo(); }
        });
        return vt;
    }

    static String fmt(int dpv) { return (dpv > 0 && dpv != 0 ? "+" : "") + dpv + " dp"; }

    static void movePreview(Context a, Nv137DiView prev, FrameLayout.LayoutParams prl) {
        try {
            if (!Nv148DiGeo.freeMove(sp().getInt(Nv148DiGeo.K_POS, 0))) { prev.setTranslationX(0f); prev.setTranslationY(0f); return; }   // 1.11: stuck = centred
            prev.setTranslationY(dp(a, sp().getInt(K_Y, 0)) * 0.9f);
            prev.setTranslationX(dp(a, sp().getInt(K_X, 0)));
        } catch (Throwable ignored) {}
    }
}
