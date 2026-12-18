package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 1.07 (Nova 15:04): Settings > Tampilan rows 1-10 were removed. Their values are locked here for everyone
 * (fresh install and existing users), on every start, written to DataStore only when they differ.
 * "Warna" (colorMode) is NOT forced: Tema &amp; Warna keeps controlling it (Nova 15:11).
 * High refresh rate: feature removed in smali, nothing is written.
 */
final class Nv107Lock {
    private Nv107Lock() {}

    static void apply(final Context ctx) {
        try {
            NvUtil.NET.execute(new Runnable() { public void run() { lockNow(ctx); } });
        } catch (Throwable t) { Log.w(NvCtx.TAG, "107 lock", t); }
    }

    static void lockNow(Context ctx) {
        try {
            NvPrefs.invalidate();
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            str(ctx, m, "uiStyle", "GLASS");
            str(ctx, m, "iconFamily", "IOS");
            // r21: Efek kaca / Animasi antarmuka (Nv174Ui) drive these; defaults = on, Efisien still forces off
            int glass174 = Nv174UiPure.GLASS_DEFAULT, motion174 = Nv174UiPure.MOTION_DEFAULT;
            try { glass174 = Nv174Ui.glassMode(); motion174 = Nv174Ui.motionMode(); } catch (Throwable ignored) {}
            int glassAmt = 1; try { glassAmt = Nv174Ui.glassAmtMode(); } catch (Throwable ignored) {}   // 219
            if (Nv157Mode.efisien() || glassAmt == 2 || !Nv174UiPure.glassBlur(glass174)) off(ctx, m, "glassBlur"); else bool(ctx, m, "glassBlur");
            if (Nv157Mode.efisien() || glassAmt == 2 || !Nv174UiPure.glassLens(glass174)) off(ctx, m, "glassLens"); else bool(ctx, m, "glassLens");
            bool(ctx, m, "collapseNavOnScroll");
            if (Nv157Mode.efisien() || !Nv174UiPure.iosMotion(motion174)) off(ctx, m, "iosMotion"); else bool(ctx, m, "iosMotion");
            bool(ctx, m, "showStreakOnHome");
            bool(ctx, m, "enableLandscapeScaling");
            // Lirik eksperimental removed (Nova 15:17): forced OFF
            Boolean ex = null;
            try { ex = NvPrefs.bool(ctx, "experimentalLyrics"); } catch (Throwable ignored) {}
            if (ex == null || ex.booleanValue()) m.put("experimentalLyrics", Boolean.FALSE);
            // 1.08: "Privasi dan riwayat" removed (Nova 17:06/17:28) -> history on, screenshots allowed;
            // "Unduh otomatis saat disukai" removed -> OFF; updater removed -> no automatic update check
            off(ctx, m, "pauseListenHistory");
            off(ctx, m, "pauseSearchHistory");
            off(ctx, m, "disableScreenshot");
            off(ctx, m, "autoDownloadOnLike");
            off(ctx, m, "checkForUpdates");
            // Gaya animasi kata per kata removed (15:22): APPLE; efek cahaya lirik removed (15:25): ON
            str(ctx, m, "lyricsAnimationStyle", "APPLE");
            bool(ctx, m, "lyricsGlowEffect");
            // Lyrics defaults (15:23), once after installing/updating to 1.07 (rows stay, user may change them)
            try {
                android.content.SharedPreferences p = NvCtx.prefs();
                if (!p.getBoolean(LYR_FLAG, false)) { putLyricDefaults(m); p.edit().putBoolean(LYR_FLAG, true).commit(); }
            } catch (Throwable ignored) {}
            try { Nv109.lock(ctx, m); } catch (Throwable t) { Log.w(NvCtx.TAG, "109 lock", t); }
            try { Nv110.lock(ctx, m); } catch (Throwable t) { Log.w(NvCtx.TAG, "110 lock", t); }
            try { Nv116.lock(ctx, m); } catch (Throwable t) { Log.w(NvCtx.TAG, "116 lock", t); }
            try { Nv133.lock(ctx, m); } catch (Throwable t) { Log.w(NvCtx.TAG, "133 lock", t); } // 1.22 vc32 (10) Konten rows
            try { Nv134.lock(ctx, m); } catch (Throwable t) { Log.w(NvCtx.TAG, "134 lock", t); } // 1.22 vc33 (8) locked values
            try { Nv158Set.lock(ctx, m); } catch (Throwable t) { Log.w(NvCtx.TAG, "158 lock", t); } // r7-set #8: Waves off in Efisien
            if (m.isEmpty()) return;
            boolean ok = NvDs.put(ctx, m);
            NvPrefs.invalidate();
            Log.i(NvCtx.TAG, "107 locked " + m.keySet() + " ok=" + ok);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "107 lockNow", t); }
    }

    static final String LYR_FLAG = "t107_lyrics_def";

    static void putLyricDefaults(Map<String, Object> m) {
        m.put("lyricsTextSize", Float.valueOf(31f));
        m.put("lyricsLineSpacing", Float.valueOf(1.1f));
        m.put("lyricsTextPosition", "CENTER");
    }

    /** After login (same moment the default theme is re-applied). Blocking. */
    static void lyricDefaultsNow(Context ctx) {
        try {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            putLyricDefaults(m);
            boolean ok = NvDs.put(ctx, m);
            NvPrefs.invalidate();
            Log.i(NvCtx.TAG, "107 lyric defaults after login ok=" + ok);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "107 lyric defaults", t); }
    }

    private static void str(Context ctx, Map<String, Object> m, String key, String val) {
        String cur = null;
        try { cur = NvPrefs.string(ctx, key); } catch (Throwable ignored) {}
        if (!val.equals(cur)) m.put(key, val);
    }

    /** Writes FALSE when the stored value is TRUE or missing (once; afterwards nothing is written). */
    private static void off(Context ctx, Map<String, Object> m, String key) {
        Boolean cur = null;
        try { cur = NvPrefs.bool(ctx, key); } catch (Throwable ignored) {}
        if (cur == null || cur.booleanValue()) m.put(key, Boolean.FALSE);
    }

    private static void bool(Context ctx, Map<String, Object> m, String key) {
        Boolean cur = null;
        try { cur = NvPrefs.bool(ctx, key); } catch (Throwable ignored) {}
        if (cur == null || !cur.booleanValue()) m.put(key, Boolean.TRUE);
    }
}
