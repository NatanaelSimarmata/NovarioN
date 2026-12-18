package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;


public final class Nv160Set {
    private Nv160Set() {}

    static final String TAG = "NvSet160";

    static {
        Nv105T.p("set160_theme_keep", "Your last theme stays in Efficient mode (video/live themes become Blue Frost)",
                "Tema terakhirmu tetap dipakai di Mode Efisien (tema video/live menjadi Blue Frost)",
                "Ton dernier thème reste en mode Économe (les thèmes vidéo/live deviennent Blue Frost)",
                "Az utolsó témád marad Takarékos módban (a videós/élő témák Blue Frost lesznek)",
                "省電力モードでも最後のテーマのまま(動画/ライブテーマはBlue Frostになります)",
                "省電模式保留你上次嘅主題(影片/動態主題會變成Blue Frost)");
    }

    public static String themeNote() { return Nv105T.t("set160_theme_keep"); }

    static SharedPreferences sp() { return NvCtx.prefs(); }
    static boolean locked() { return Nv159Set.locked(); }

    static boolean configured() {
        try { SharedPreferences p = sp(); return p != null && p.contains("tm_mode"); } catch (Throwable t) { return false; }
    }

    static int savedMode() { try { return Nv105Theme.mode(); } catch (Throwable t) { return Nv160SetPure.M_FROST; } }
    static int savedPal() { try { return Nv105Theme.pal(); } catch (Throwable t) { return Nv160SetPure.P_SLATE; } }
    static int savedHex() { try { return Nv105Theme.hex(); } catch (Throwable t) { return 0xFF1E2A3A; } }
    static int savedLive() { try { return Nv145Th.live(); } catch (Throwable t) { return 0; } }


    static boolean savedGalleryVideo() {
        try {
            Context c = NvCtx.ctx();
            return c != null && Nv145Th.savedVideoOn(c);
        } catch (Throwable t) { return false; }
    }

    static boolean savedBgOn() {
        try { SharedPreferences p = sp(); return p != null && p.getBoolean("bg_on", false); } catch (Throwable t) { return false; }
    }


    public static int effMode() {
        return Nv160SetPure.effMode(locked(), configured(), savedMode(), savedLive(), savedGalleryVideo());
    }

    public static int effPal() {
        return Nv160SetPure.effPal(locked(), configured(), savedMode(), savedPal(), savedLive(), savedGalleryVideo());
    }

    public static boolean effConfigured() { return configured(); }


    public static boolean substituted() {
        return locked() && configured() && Nv160SetPure.heavySaved(savedMode(), savedLive(), savedGalleryVideo());
    }

    static boolean hexDark() {
        try { return Nv105Theme.isDarkMode(Nv105Theme.M_HEX); } catch (Throwable t) { return true; }
    }


    public static boolean effDark(boolean systemDark) {
        return Nv160SetPure.effDark(effMode(), hexDark(), systemDark);
    }


    public static int[] ytPalette(boolean systemDark) {
        return Nv160SetPure.ytPalette(effMode(), effPal(), savedHex(), hexDark(), systemDark);
    }


    public static int[] tupleFor(boolean asLocked) {
        return Nv160SetPure.tuple(asLocked, configured(), savedMode(), savedPal(), savedHex(),
                savedLive(), savedGalleryVideo(), savedBgOn());
    }


    public static void syncDsAndRestart(final Activity a) {
        final int m = effMode(), pl = effPal();
        final Context ctx = NvCtx.ctx();
        if (!configured() || m == Nv160SetPure.M_NONE || ctx == null) { restartDelayed(a); return; }
        try { Nv105Theme.invalidate(); } catch (Throwable ignored) {}
        NvUtil.NET.execute(new Runnable() { public void run() {
            try { NvDs.put(ctx, Nv105Theme.dsFor(m, pl)); } catch (Throwable t) { Log.w(TAG, "ds sync", t); }
            try { Nv105Theme.invalidate(); } catch (Throwable ignored) {}
            NvUtil.MAIN.post(new Runnable() { public void run() {
                Activity act = a != null ? a : NvCtx.activity();
                if (act != null) { try { Nv102.restart(act); } catch (Throwable t) { Log.w(TAG, "restart", t); } }
            }});
        }});
        Log.i(TAG, "effective theme -> mode=" + m + " pal=" + pl + " (ds sync + restart)");
    }


    public static void syncDsOnly() {
        try {
            if (!substituted()) return;
            final Context ctx = NvCtx.ctx();
            if (ctx == null) return;
            final int m = effMode(), pl = effPal();
            NvUtil.NET.execute(new Runnable() { public void run() {
                try { NvDs.put(ctx, Nv105Theme.dsFor(m, pl)); Nv105Theme.invalidate(); }
                catch (Throwable t) { Log.w(TAG, "ds sync init", t); }
            }});
        } catch (Throwable t) { Log.w(TAG, "syncDsOnly", t); }
    }

    static void restartDelayed(final Activity a) {
        try {
            final Activity act = a != null ? a : NvCtx.activity();
            if (act == null) return;
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                try { Nv102.restart(act); } catch (Throwable t) { Log.w(TAG, "restart", t); }
            } }, 350);
        } catch (Throwable t) { Log.w(TAG, "restartDelayed", t); }
    }
}
