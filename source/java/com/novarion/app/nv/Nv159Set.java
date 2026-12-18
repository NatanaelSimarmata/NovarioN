package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.util.Log;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.23 r8 (worker set):
 *  #4 Efisien locks the theme as-is (r9: last-used theme stays, gallery photo included; only a
 *     video/live theme becomes Blue Frost — see Nv160Set) and the player views (Audio only), on
 *     top of the r7 locks in Nv158Set. Goal: 2 GB RAM phones.
 *  #14 Vinyl still appeared in Efisien + swipe-down tearing: the pill/overlay path never asked the
 *     Mode (see Nv159SetPure). Gates live in Nv147Pt / Nv145Pl / Nv105Theme / Nv110Bg / Nv145Th;
 *     this class owns the snapshot, the force/restore around a mode change, and switching a playing
 *     Video back to Audio. Saved choices are not overwritten while locked (effective-value gates),
 *     and the snapshot is written back on leaving Efisien so the restore is exact.
 */
public final class Nv159Set {
    private Nv159Set() {}

    static final String TAG = "NvSet159";
    static final String K_HAS = "nv159_pre_has";
    static final String K_CFG = "nv159_pre_cfg", K_TM = "nv159_pre_tm", K_PAL = "nv159_pre_pal";
    static final String K_HEX = "nv159_pre_hex", K_TABS = "nv159_pre_tabs", K_BG = "nv159_pre_bg";
    static final String K_LIVE = "nv159_pre_live", K_VIEW = "nv159_pre_view", K_VIDEO = "nv159_pre_video";
    static final String K_BREATH = "nv159_pre_breath", K_LAND = "nv159_pre_land";

    static {
        Nv105T.p("set159_audio_only", "Clasic view only in Efficient mode",
                "Tampilan Clasic saja di Mode Efisien",
                "Vue Clasic uniquement en mode Économe",
                "Csak Clasic nézet Takarékos módban",
                "省電力モードではClasic表示のみ",
                "省電模式下僅Clasic檢視");
    }

    static String t(String k) { return Nv105T.t(k); }
    public static boolean locked() { return Nv159SetPure.locked(Nv157Mode.mode()); }
    public static String themeNote() { return Nv160Set.themeNote(); }   // r9-set
    public static String audioNote() { return t("set159_audio_only"); }

    /** Locked-UI click guard: true = blocked (toast explains), like the r7 size/Waves/DI locks. */
    public static boolean guard() {
        if (!locked()) return false;
        Nv158Set.toastLocked();
        return true;
    }

    static SharedPreferences sp() { return NvCtx.prefs(); }

    static boolean hasSnapshot() {
        try { SharedPreferences p = sp(); return p != null && p.getBoolean(K_HAS, false); } catch (Throwable t) { return false; }
    }

    // ------------------------------------------------------------------ snapshot / restore
    static void snapshot() {
        try {
            SharedPreferences p = sp();
            boolean video = false;
            try { video = Nv147Pt.videoModeReal(); } catch (Throwable ignored) {}
            p.edit()
                    .putBoolean(K_CFG, p.contains("tm_mode"))
                    .putInt(K_TM, Nv159SetPure.themeMode(p.getInt("tm_mode", Nv105Theme.M_BLACK)))   // 217
                    .putInt(K_PAL, Nv159SetPure.themePal(p.getInt("tm_pal", Nv105Theme.P_SLATE)))
                    .putInt(K_HEX, p.getInt("tm_hex", 0xFF1E2A3A))
                    .putBoolean(K_TABS, p.getBoolean("tm_tabs", true))
                    .putBoolean(K_BG, p.getBoolean("bg_on", false))
                    .putInt(K_LIVE, Nv159SetPure.liveTheme(p.getInt(Nv145Th.K_LIVE, 0)))
                    .putInt(K_VIEW, Nv147Pt.rawView())
                    .putBoolean(K_VIDEO, video)
                    .putBoolean(K_BREATH, p.getBoolean("pl145_breath", true))
                    .putBoolean(K_LAND, p.getBoolean("pl145_land", true))
                    .putBoolean(K_HAS, true)
                    .commit();
            Log.i(TAG, "snapshot tm=" + p.getInt(K_TM, -1) + " pal=" + p.getInt(K_PAL, -1)
                    + " live=" + p.getInt(K_LIVE, 0) + " view=" + p.getInt(K_VIEW, -1) + " video=" + video);
        } catch (Throwable t) { Log.w(TAG, "snapshot", t); }
    }

    /** Write the snapshot back verbatim (theme prefs, pill view, breath, landscape) and clear it. */
    static boolean restore() {
        try {
            SharedPreferences p = sp();
            if (!p.getBoolean(K_HAS, false)) return false;
            SharedPreferences.Editor e = p.edit();
            if (p.getBoolean(K_CFG, false)) {
                e.putInt("tm_mode", Nv159SetPure.themeMode(p.getInt(K_TM, Nv105Theme.M_FROST)));
                e.putInt("tm_pal", Nv159SetPure.themePal(p.getInt(K_PAL, Nv105Theme.P_SLATE)));
            } else {
                e.remove("tm_mode").remove("tm_pal");   // was never configured: back to unconfigured
            }
            e.putInt("tm_hex", p.getInt(K_HEX, 0xFF1E2A3A));
            e.putBoolean("tm_tabs", p.getBoolean(K_TABS, true));
            e.putBoolean("bg_on", p.getBoolean(K_BG, false));
            e.putInt(Nv145Th.K_LIVE, Nv159SetPure.liveTheme(p.getInt(K_LIVE, 0)));
            e.putInt("pt147_view", Nv147PtPure.view(p.getInt(K_VIEW, Nv147PtPure.VIEW_VINYL)));
            e.putBoolean("pl145_breath", p.getBoolean(K_BREATH, true));
            e.putBoolean("pl145_land", p.getBoolean(K_LAND, true));
            e.putBoolean(K_HAS, false);
            e.commit();
            Log.i(TAG, "restored theme/view");
            return true;
        } catch (Throwable t) { Log.w(TAG, "restore", t); return false; }
    }

    // ------------------------------------------------------------------ mode change (from Nv158Set.setMode)
    /** Before the Mode pref flips: entering Efisien snapshots theme/view/video as they are now. */
    public static void beforeMode(int oldMode, int newMode) {
        try {
            if (Nv159SetPure.transition(oldMode, newMode, hasSnapshot()) == Nv158SetPure.ACT_SAVE_AND_FORCE) snapshot();
        } catch (Throwable t) { Log.w(TAG, "beforeMode", t); }
    }

    /** After the Mode pref flips (+ r7 force/restore): apply or lift the r8 locks. */
    public static void afterMode(Activity a, int oldMode, int newMode) {
        try {
            int act = Nv159SetPure.transition(oldMode, newMode, hasSnapshot());
            if (act == Nv158SetPure.ACT_SAVE_AND_FORCE) {
                // r9-set: restart only if the EFFECTIVE theme changes (video/live -> Blue Frost);
                // plain colour / gallery-photo / hex themes enter Efisien with no restart.
                int[] before = Nv160Set.tupleFor(false), after = Nv160Set.tupleFor(true);
                force(a);
                if (Nv160SetPure.restartNeeded(before, after)) Nv160Set.syncDsAndRestart(a);
            } else if (act == Nv158SetPure.ACT_RESTORE) {
                boolean wasVideo = false;
                try { SharedPreferences p = sp(); wasVideo = p != null && p.getBoolean(K_VIDEO, false); } catch (Throwable ignored) {}
                int[] before = Nv160Set.tupleFor(true);   // effective theme while locked
                boolean had = restore();
                refreshAll(a);
                // r9-set: back to Netral/Turbo restarts only if Blue Frost -> saved video/live theme
                if (had && Nv160SetPure.restartNeeded(before, Nv160Set.tupleFor(false))) Nv160Set.syncDsAndRestart(a);
                if (false) {   // 196: player Video deleted — never restore into Video
                    try {
                        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                            try { /* 196: never restore into Video */ } catch (Throwable t) { Log.w(TAG, "restore video", t); }
                        } }, 1200);
                    } catch (Throwable ignored) {}
                }
            }
        } catch (Throwable t) { Log.w(TAG, "afterMode", t); }
    }

    /** From Nv158Set.init: already Efisien at start (incl. r7 users with no r8 snapshot yet). */
    public static void init(Context c) {
        try {
            int act = Nv159SetPure.startAction(Nv157Mode.mode(), hasSnapshot());
            if (act == Nv158SetPure.ACT_SAVE_AND_FORCE) { snapshot(); force(null); }
            else if (act == Nv158SetPure.ACT_FORCE_ONLY) force(null);
            Nv160Set.syncDsOnly();   // r9-set: already-Efisien video/live theme -> DataStore keys = Blue Frost
        } catch (Throwable t) { Log.w(TAG, "init", t); }
    }

    /** Efisien force: Video -> Audio now, live/gallery video views removed, theme caches dropped.
     *  The gates themselves read the Mode directly, so they hold even before this runs. */
    static void force(Activity a) {
        tick();
        try { Nv105Theme.invalidate(); } catch (Throwable ignored) {}
        Activity act = a != null ? a : NvCtx.activity();
        if (act != null) { try { Nv145Th.apply(act); } catch (Throwable ignored) {} }   // removes live/gallery video
        refreshAll(act);
    }

    static void refreshAll(Activity a) {
        try { Nv105Theme.invalidate(); } catch (Throwable ignored) {}
        try { Nv147Pt.refresh(); } catch (Throwable ignored) {}
        try { Nv145Pl.changed(); } catch (Throwable ignored) {}   // rows + overlay loop re-evaluate
    }

    /** r9-set: Blue Frost default applied (login) while Efisien locks the theme: write it into the
     *  snapshot, not the live prefs, so the locked theme does not recolour mid-mode and leaving
     *  Efisien restores to the default. true = handled here (caller skips the normal apply). */
    public static boolean noteDefaultWhileLocked() {
        try {
            if (!locked() || !hasSnapshot()) return false;
            sp().edit()
                    .putBoolean(K_CFG, true)
                    .putInt(K_TM, Nv105Theme.M_FROST)
                    .putInt(K_PAL, Nv105Theme.P_SLATE)
                    .putBoolean(K_TABS, true)
                    .putBoolean(K_BG, false)
                    .putInt(K_LIVE, 0)
                    .commit();
            Log.i(TAG, "default theme noted in snapshot (Efisien locked)");
            return true;
        } catch (Throwable t) { Log.w(TAG, "noteDefault", t); return false; }
    }

    // ------------------------------------------------------------------ Video -> Audio enforcement
    static volatile long lastForceAt;

    static boolean safeVideoReal() {
        try { return Nv147Pt.videoModeReal(); } catch (Throwable t) { return false; }
    }

    /** From Nv147Pt.refresh (player loop): while Efisien, a Video controller (entered in Video, or
     *  auto-video on the next song) is switched back to Audio through its own onSelect. Cooldown
     *  1 s so a controller that cannot switch is not hammered. */
    public static void tick() {
        try {
            if (!safeVideoReal()) return;   // 196: force out of Video in every mode (migration + auto-video)
            long now = SystemClock.uptimeMillis();
            if (now - lastForceAt < 1000) return;
            lastForceAt = now;
            try { Nv149Pfx.cancel(); } catch (Throwable ignored) {}   // no pending Video tap / PiP either
            com.metrolist.music.video.VideoModeController c = Nv147Pt.live();
            Function1 f = c == null ? null : Nv147Pt.onSelectFor(c);
            if (f != null) {
                f.invoke(Integer.valueOf(Nv147PtPure.ORIG_AUDIO));
                Log.i(TAG, "196: Video -> Piringan (Audio)");
            }
        } catch (Throwable t) { Log.w(TAG, "tick", t); }
    }
}
