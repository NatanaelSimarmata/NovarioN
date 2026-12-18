package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.util.Log;
import kotlin.jvm.functions.Function1;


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
    public static String themeNote() { return Nv160Set.themeNote(); }
    public static String audioNote() { return t("set159_audio_only"); }


    public static boolean guard() {
        if (!locked()) return false;
        Nv158Set.toastLocked();
        return true;
    }

    static SharedPreferences sp() { return NvCtx.prefs(); }

    static boolean hasSnapshot() {
        try { SharedPreferences p = sp(); return p != null && p.getBoolean(K_HAS, false); } catch (Throwable t) { return false; }
    }


    static void snapshot() {
        try {
            SharedPreferences p = sp();
            boolean video = false;
            try { video = Nv147Pt.videoModeReal(); } catch (Throwable ignored) {}
            p.edit()
                    .putBoolean(K_CFG, p.contains("tm_mode"))
                    .putInt(K_TM, Nv159SetPure.themeMode(p.getInt("tm_mode", Nv105Theme.M_BLACK)))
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


    static boolean restore() {
        try {
            SharedPreferences p = sp();
            if (!p.getBoolean(K_HAS, false)) return false;
            SharedPreferences.Editor e = p.edit();
            if (p.getBoolean(K_CFG, false)) {
                e.putInt("tm_mode", Nv159SetPure.themeMode(p.getInt(K_TM, Nv105Theme.M_FROST)));
                e.putInt("tm_pal", Nv159SetPure.themePal(p.getInt(K_PAL, Nv105Theme.P_SLATE)));
            } else {
                e.remove("tm_mode").remove("tm_pal");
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


    public static void beforeMode(int oldMode, int newMode) {
        try {
            if (Nv159SetPure.transition(oldMode, newMode, hasSnapshot()) == Nv158SetPure.ACT_SAVE_AND_FORCE) snapshot();
        } catch (Throwable t) { Log.w(TAG, "beforeMode", t); }
    }


    public static void afterMode(Activity a, int oldMode, int newMode) {
        try {
            int act = Nv159SetPure.transition(oldMode, newMode, hasSnapshot());
            if (act == Nv158SetPure.ACT_SAVE_AND_FORCE) {


                int[] before = Nv160Set.tupleFor(false), after = Nv160Set.tupleFor(true);
                force(a);
                if (Nv160SetPure.restartNeeded(before, after)) Nv160Set.syncDsAndRestart(a);
            } else if (act == Nv158SetPure.ACT_RESTORE) {
                boolean wasVideo = false;
                try { SharedPreferences p = sp(); wasVideo = p != null && p.getBoolean(K_VIDEO, false); } catch (Throwable ignored) {}
                int[] before = Nv160Set.tupleFor(true);
                boolean had = restore();
                refreshAll(a);

                if (had && Nv160SetPure.restartNeeded(before, Nv160Set.tupleFor(false))) Nv160Set.syncDsAndRestart(a);
                if (false) {
                    try {
                        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                            try {  } catch (Throwable t) { Log.w(TAG, "restore video", t); }
                        } }, 1200);
                    } catch (Throwable ignored) {}
                }
            }
        } catch (Throwable t) { Log.w(TAG, "afterMode", t); }
    }


    public static void init(Context c) {
        try {
            int act = Nv159SetPure.startAction(Nv157Mode.mode(), hasSnapshot());
            if (act == Nv158SetPure.ACT_SAVE_AND_FORCE) { snapshot(); force(null); }
            else if (act == Nv158SetPure.ACT_FORCE_ONLY) force(null);
            Nv160Set.syncDsOnly();
        } catch (Throwable t) { Log.w(TAG, "init", t); }
    }


    static void force(Activity a) {
        tick();
        try { Nv105Theme.invalidate(); } catch (Throwable ignored) {}
        Activity act = a != null ? a : NvCtx.activity();
        if (act != null) { try { Nv145Th.apply(act); } catch (Throwable ignored) {} }
        refreshAll(act);
    }

    static void refreshAll(Activity a) {
        try { Nv105Theme.invalidate(); } catch (Throwable ignored) {}
        try { Nv147Pt.refresh(); } catch (Throwable ignored) {}
        try { Nv145Pl.changed(); } catch (Throwable ignored) {}
    }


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


    static volatile long lastForceAt;

    static boolean safeVideoReal() {
        try { return Nv147Pt.videoModeReal(); } catch (Throwable t) { return false; }
    }


    public static void tick() {
        try {
            if (!safeVideoReal()) return;
            long now = SystemClock.uptimeMillis();
            if (now - lastForceAt < 1000) return;
            lastForceAt = now;
            try { Nv149Pfx.cancel(); } catch (Throwable ignored) {}
            com.metrolist.music.video.VideoModeController c = Nv147Pt.live();
            Function1 f = c == null ? null : Nv147Pt.onSelectFor(c);
            if (f != null) {
                f.invoke(Integer.valueOf(Nv147PtPure.ORIG_AUDIO));
                Log.i(TAG, "196: Video -> Piringan (Audio)");
            }
        } catch (Throwable t) { Log.w(TAG, "tick", t); }
    }
}
