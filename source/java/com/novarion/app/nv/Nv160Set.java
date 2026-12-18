package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

/**
 * NovarioN 1.23 r9 (worker set): the single source of truth for the EFFECTIVE theme.
 *
 * A) Efisien no longer restarts into the plain original/white theme. Effective theme = the user's
 *    last-used theme, locked as-is (gallery-photo theme stays that photo theme); only a video/live
 *    theme (looping decoder) becomes Blue Frost + Slate Mist while Efisien lasts. Saved prefs are
 *    untouched here — Nv159Set's snapshot/restore still returns Netral/Turbo to the exact
 *    pre-Efisien state — and a UI restart happens only when the effective theme actually changes.
 * B) Music and YouTube follow each other because both read this class: Nv105Theme.adjust/panel,
 *    Nv110Bg art, Nv120.th, welcome/login Nv156Acc, and the YouTube palettes (Nv140UiKit.Pal,
 *    Nv140PlKit.Pal, Nv140YtDl.Pal, Nv142AiUi palYt) all resolve through effMode()/ytPalette().
 *    One theme panel only (Nv105Theme.content); no duplicate entry in the YouTube layer.
 *
 * When the substitution applies, the original app's DataStore theme keys (darkMode /
 * selectedThemeColor / colorMode, written by Nv105Theme.commitLive) are synced to the effective
 * theme too, so unthemed original surfaces and status-bar darkness agree; leaving Efisien writes
 * the restored theme's keys back. Plain/gallery/hex themes need no DataStore change and no restart.
 */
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

    /** Saved gallery theme media is a video (ignores the Efisien gate; Nv145Th.videoOn is the gated one). */
    static boolean savedGalleryVideo() {
        try {
            Context c = NvCtx.ctx();
            return c != null && Nv145Th.savedVideoOn(c);
        } catch (Throwable t) { return false; }
    }

    static boolean savedBgOn() {
        try { SharedPreferences p = sp(); return p != null && p.getBoolean("bg_on", false); } catch (Throwable t) { return false; }
    }

    // ------------------------------------------------------------------ effective theme (all layers)
    /** Effective theme mode now (Nv160SetPure.M_NONE = unconfigured/original). */
    public static int effMode() {
        return Nv160SetPure.effMode(locked(), configured(), savedMode(), savedLive(), savedGalleryVideo());
    }

    public static int effPal() {
        return Nv160SetPure.effPal(locked(), configured(), savedMode(), savedPal(), savedLive(), savedGalleryVideo());
    }

    public static boolean effConfigured() { return configured(); }

    /** Blue Frost substitution is in effect right now (Efisien + saved video/live theme). */
    public static boolean substituted() {
        return locked() && configured() && Nv160SetPure.heavySaved(savedMode(), savedLive(), savedGalleryVideo());
    }

    static boolean hexDark() {
        try { return Nv105Theme.isDarkMode(Nv105Theme.M_HEX); } catch (Throwable t) { return true; }
    }

    /** Dark effective theme; systemDark is only the unconfigured fallback. */
    public static boolean effDark(boolean systemDark) {
        return Nv160SetPure.effDark(effMode(), hexDark(), systemDark);
    }

    /** YouTube-layer palette (Nv160SetPure Y_* slots) from the same effective theme as Music. */
    public static int[] ytPalette(boolean systemDark) {
        return Nv160SetPure.ytPalette(effMode(), effPal(), savedHex(), hexDark(), systemDark);
    }

    /** Effective-theme tuple as if the Efisien lock were {@code asLocked} (restart decision). */
    public static int[] tupleFor(boolean asLocked) {
        return Nv160SetPure.tuple(asLocked, configured(), savedMode(), savedPal(), savedHex(),
                savedLive(), savedGalleryVideo(), savedBgOn());
    }

    // ------------------------------------------------------------------ DataStore sync + restart
    /**
     * Sync the original DataStore theme keys to the effective theme, then restart the UI (the theme
     * picker's own mechanism). Called only when the effective theme actually changed across a mode
     * switch (video/live <-> Blue Frost), so plain/gallery themes never restart. The restart is
     * posted after the DataStore write so the recreated UI reads the synced darkMode/seed.
     */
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

    /** Already-Efisien at start with a video/live theme: sync DataStore keys, no restart (the scheme
     *  adjust already shows Blue Frost; decor darkness catches up on the next natural recreate). */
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
