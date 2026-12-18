package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;
import java.util.LinkedHashMap;
import java.util.Map;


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

            int glass174 = Nv174UiPure.GLASS_DEFAULT, motion174 = Nv174UiPure.MOTION_DEFAULT;
            try { glass174 = Nv174Ui.glassMode(); motion174 = Nv174Ui.motionMode(); } catch (Throwable ignored) {}
            int glassAmt = 1; try { glassAmt = Nv174Ui.glassAmtMode(); } catch (Throwable ignored) {}
            if (Nv157Mode.efisien() || glassAmt == 2 || !Nv174UiPure.glassBlur(glass174)) off(ctx, m, "glassBlur"); else bool(ctx, m, "glassBlur");
            if (Nv157Mode.efisien() || glassAmt == 2 || !Nv174UiPure.glassLens(glass174)) off(ctx, m, "glassLens"); else bool(ctx, m, "glassLens");
            bool(ctx, m, "collapseNavOnScroll");
            if (Nv157Mode.efisien() || !Nv174UiPure.iosMotion(motion174)) off(ctx, m, "iosMotion"); else bool(ctx, m, "iosMotion");
            bool(ctx, m, "showStreakOnHome");
            bool(ctx, m, "enableLandscapeScaling");

            Boolean ex = null;
            try { ex = NvPrefs.bool(ctx, "experimentalLyrics"); } catch (Throwable ignored) {}
            if (ex == null || ex.booleanValue()) m.put("experimentalLyrics", Boolean.FALSE);


            off(ctx, m, "pauseListenHistory");
            off(ctx, m, "pauseSearchHistory");
            off(ctx, m, "disableScreenshot");
            off(ctx, m, "autoDownloadOnLike");
            off(ctx, m, "checkForUpdates");

            str(ctx, m, "lyricsAnimationStyle", "APPLE");
            bool(ctx, m, "lyricsGlowEffect");

            try {
                android.content.SharedPreferences p = NvCtx.prefs();
                if (!p.getBoolean(LYR_FLAG, false)) { putLyricDefaults(m); p.edit().putBoolean(LYR_FLAG, true).commit(); }
            } catch (Throwable ignored) {}
            try { Nv109.lock(ctx, m); } catch (Throwable t) { Log.w(NvCtx.TAG, "109 lock", t); }
            try { Nv110.lock(ctx, m); } catch (Throwable t) { Log.w(NvCtx.TAG, "110 lock", t); }
            try { Nv116.lock(ctx, m); } catch (Throwable t) { Log.w(NvCtx.TAG, "116 lock", t); }
            try { Nv133.lock(ctx, m); } catch (Throwable t) { Log.w(NvCtx.TAG, "133 lock", t); }
            try { Nv134.lock(ctx, m); } catch (Throwable t) { Log.w(NvCtx.TAG, "134 lock", t); }
            try { Nv158Set.lock(ctx, m); } catch (Throwable t) { Log.w(NvCtx.TAG, "158 lock", t); }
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
