package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.FileObserver;
import android.util.Log;
import com.metrolist.music.ui.screens.settings.SettingsSearchEntry;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public final class Nv105 {
    private Nv105() {}

    static final String DEF_FLAG = "t8_def_v110";
    static final String LOGGED = "t8_logged";
    static volatile boolean started;
    static FileObserver watcher;

    public static void init(Context c) {
        if (started) return;
        started = true;
        final Context ctx = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        try { NvCtx.init(ctx); } catch (Throwable ignored) {}
        try { Nv121.init(ctx); } catch (Throwable ignored) {}
        try { Nv137Di.init(c); } catch (Throwable ignored) {}
        try { Nv159Pl.ensureStarted(); } catch (Throwable ignored) {}
        try { Nv157Mode.init(c); } catch (Throwable ignored) {}
        try { Nv158Set.init(c); } catch (Throwable ignored) {}
        try { Nv148Lb.init(c); } catch (Throwable ignored) {}
        try { Nv148Bp.init(c); } catch (Throwable ignored) {}
        try { Nv242Audio.initVolLock(); } catch (Throwable ignored) {}
        try { Nv139Sync.init(c); } catch (Throwable ignored) {}
        try { Nv142AiVoice.init(c); } catch (Throwable ignored) {}

        try {
            SharedPreferences p = NvCtx.prefs();
            final boolean logged = loggedIn(ctx);
            if (!p.getBoolean(DEF_FLAG, false)) {
                p.edit().putBoolean(DEF_FLAG, true).putBoolean(LOGGED, logged).commit();
                String before = null;
                try { before = NvPrefs.string(ctx, "darkMode"); } catch (Throwable ignored) {}
                final boolean needRestart = before != null && !"OFF".equals(before);

                p.edit().putInt("tm_mode", Nv105Theme.M_BLACK).putInt("tm_pal", Nv105Theme.P_SLATE)
                        .putBoolean("bg_on", false).putBoolean("tm_tabs", true).commit();
                Nv105Theme.invalidate();
                NvUtil.NET.execute(new Runnable() { public void run() { Nv105Theme.applyDefault(ctx, needRestart); } });
            } else if (!p.contains(LOGGED)) {
                p.edit().putBoolean(LOGGED, logged).apply();
            }
        } catch (Throwable t) { Log.w(NvCtx.TAG, "105 default theme", t); }

        try { Nv112.countryUS(ctx, false); } catch (Throwable t) { Log.w(NvCtx.TAG, "112 us", t); }

        try {
            final SharedPreferences p6 = NvCtx.prefs();
            if (!p6.getBoolean(FIX_FLAG, false)) {
                NvUtil.NET.execute(new Runnable() { public void run() {
                    if (forceFixed(ctx)) p6.edit().putBoolean(FIX_FLAG, true).apply();
                }});
            }
        } catch (Throwable t) { Log.w(NvCtx.TAG, "106 fixed shade/font", t); }

        try { Nv107Lock.apply(ctx); } catch (Throwable t) { Log.w(NvCtx.TAG, "107 lock", t); }

        try { watchLogin(ctx); } catch (Throwable t) { Log.w(NvCtx.TAG, "105 login watch", t); }
        try { Nv189Ytm.maybeRefresh(ctx); } catch (Throwable ignored) {}

        try { Nv105Home.prefetch(); } catch (Throwable ignored) {}
    }

    static final String FIX_FLAG = "t106_fixed_shade_font";


    static boolean forceFixed(Context ctx) {
        try {
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<String, Object>();
            m.put("coverShade", "OFF");
            m.put("appFont", "STYLE");
            m.put("appFontWeightShift", Integer.valueOf(0));
            boolean ok = NvDs.put(ctx, m);
            Log.i(NvCtx.TAG, "106 fixed shade/font ok=" + ok);
            return ok;
        } catch (Throwable t) { Log.w(NvCtx.TAG, "106 fixed", t); return false; }
    }

    static boolean loggedIn(Context ctx) {
        try {
            NvPrefs.invalidate();
            String ck = NvPrefs.string(ctx, "innerTubeCookie");
            return ck != null && ck.contains("SAPISID");
        } catch (Throwable t) { return false; }
    }

    static void watchLogin(final Context ctx) {
        File dir = new File(ctx.getFilesDir(), "datastore");
        if (!dir.exists()) dir.mkdirs();
        watcher = new FileObserver(dir.getPath(), FileObserver.CLOSE_WRITE | FileObserver.MOVED_TO | FileObserver.CREATE) {
            long last;
            @Override public void onEvent(int event, String path) {
                if (path == null || !path.endsWith(".preferences_pb")) return;
                long now = System.currentTimeMillis();
                if (now - last < 400) return;
                last = now;
                NvUtil.NET.execute(new Runnable() { public void run() { checkLogin(ctx); } });
            }
        };
        watcher.startWatching();
    }

    static synchronized void checkLogin(Context ctx) {
        try {
            SharedPreferences p = NvCtx.prefs();
            boolean now = loggedIn(ctx);
            boolean before = p.getBoolean(LOGGED, false);
            if (now == before) return;
            p.edit().putBoolean(LOGGED, now).commit();
            if (now) {
                Log.i(NvCtx.TAG, "login detected -> default theme");
                try { Nv189Ytm.onYtmLogin(ctx); } catch (Throwable ignored) {}
                try { Nv107Lock.lyricDefaultsNow(ctx); } catch (Throwable ignored) {}
                try { Nv112.countryUS(ctx, true); } catch (Throwable ignored) {}
                Nv105Theme.applyDefault(ctx, true);
            }
        } catch (Throwable t) { Log.w(NvCtx.TAG, "login check", t); }
    }


    static final java.util.Set<String> HIDDEN107 = new java.util.HashSet<String>(java.util.Arrays.asList(
            "ui_style_title", "icon_family_title", "glass_blur_title", "glass_lens_title", "collapse_nav_on_scroll_title",
            "ios_motion_title", "novarion_streak_home_setting", "enable_high_refresh_rate", "enable_landscape_scaling",
            "color_mode_title", "experimental_lyrics",
            "lyrics_animation_style_title", "lyrics_glow_effect",

            "show_liked_playlist", "show_downloaded_playlist", "show_top_playlist", "show_cached_playlist", "show_uploaded_playlist", "auto_playlists"));


    public static List search(List list) {
        if (list == null) return null;
        try {
            Context c = NvCtx.ctx();
            ArrayList<Object> out = new ArrayList<Object>(list.size());
            for (Object o : list) {
                if (o instanceof SettingsSearchEntry) {
                    SettingsSearchEntry e = (SettingsSearchEntry) o;
                    if (e.route != null && (e.route.contains("dynamic_island") || e.route.contains("sync_pc"))) continue;
                    if (Nv108.hideRoute(e.route)) continue;
                    if ("history".equals(e.route) || "stats".equals(e.route)) continue;
                    String n = name(c, e.title);
                    if (Nv116.hideSearch(e.route, n)) continue;
                    if (n != null && (n.startsWith("dynamic_island") || n.startsWith("widget_settings") || n.startsWith("widget_config")
                            || n.contains("recognize") || n.contains("identify") || n.startsWith("recognition")
                            || n.startsWith("novarion_cover_shade") || n.startsWith("font_")
                            || HIDDEN107.contains(n) || Nv108.HIDDEN108.contains(n) || Nv109.HIDDEN109.contains(n) || Nv110.hidden(n))) continue;
                    Object moved = null;
                    try { moved = Nv110.relocate(e, n); } catch (Throwable ignored) {}
                    if (moved != null) { out.add(moved); continue; }
                    try { moved = Nv109.searchEntry(c, e, n); } catch (Throwable ignored) {}
                    if (moved != null) { out.add(moved); continue; }
                }
                out.add(o);
            }
            return Collections.unmodifiableList(out);
        } catch (Throwable t) {
            return list;
        }
    }

    static String name(Context c, int id) {
        try { return c == null ? null : c.getResources().getResourceEntryName(id); } catch (Throwable t) { return null; }
    }
}
