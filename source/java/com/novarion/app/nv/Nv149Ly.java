package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;
import com.metrolist.music.lyrics.LyricsProvider;
import com.metrolist.music.lyrics.LyricsProviderRegistry;
import com.metrolist.music.ui.screens.settings.SettingsSearchEntry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public final class Nv149Ly {
    private Nv149Ly() {}

    static final String TAG = "Nv149Ly";
    static final String GLUE = "com.novarion.app.nv.Nv149LyGlue";


    public static Map registry(Map orig) {
        if (orig == null) return null;
        try {
            Map<Object, Object> all = new LinkedHashMap<Object, Object>();
            for (Object e : orig.entrySet()) { Map.Entry me = (Map.Entry) e; all.put(me.getKey(), me.getValue()); }
            try {
                java.lang.reflect.Method mk = Class.forName(GLUE).getMethod("make", int.class);
                for (int k = 0; k < Nv149LyPure.K_COUNT; k++) {
                    String key = Nv149LyPure.NEW_KEYS[k];
                    if (all.containsKey(key)) continue;
                    Object p = mk.invoke(null, k);
                    if (p instanceof LyricsProvider) all.put(key, p);
                }
            } catch (Throwable t) { Log.w(TAG, "glue", t); }
            List<String> keys = new ArrayList<String>();
            for (Object k : all.keySet()) keys.add(String.valueOf(k));
            Map<Object, Object> out = new LinkedHashMap<Object, Object>();
            for (String k : Nv149LyPure.ordered(keys)) out.put(k, all.get(k));
            Log.i(TAG, "lyrics providers " + out.size());
            return Collections.unmodifiableMap(out);
        } catch (Throwable t) {
            Log.w(TAG, "registry", t);
            return orig;
        }
    }


    public static List order() {
        List<String> o = new ArrayList<String>();
        try {
            Map m = LyricsProviderRegistry.providerMap;
            List<String> keys = new ArrayList<String>();
            if (m != null) for (Object k : m.keySet()) keys.add(String.valueOf(k));
            o.addAll(Nv149LyPure.ordered(keys));
        } catch (Throwable t) { Log.w(TAG, "order", t); }
        if (o.isEmpty()) for (String k : Nv147LyPure.PROVIDERS) o.add(k);
        return o;
    }


    public static ArrayList providers() { return providers(false); }


    public static ArrayList sheetProviders() { return providers(true); }

    private static ArrayList providers(boolean includeAi) {
        ArrayList<Object> o = new ArrayList<Object>();
        Object ai = null, batak = null;
        try {
            Map m = LyricsProviderRegistry.providerMap;
            for (Object k : order()) {
                Object p = m == null ? null : m.get(k);
                if (!(p instanceof LyricsProvider) || o.contains(p)) continue;
                if (Nv149LyPure.AI_KEY.equals(k)) { ai = p; continue; }
                if (Nv149LyPure.BATAK_KEY.equals(k)) { batak = p; continue; }
                o.add(p);
            }
        } catch (Throwable t) { Log.w(TAG, "providers", t); }


        if (includeAi && ai != null) o.add(ai);
        if (batak != null) o.add(batak);
        return o;
    }


    public static long fetchTimeoutMs(String providerName) {
        if ("NovarioN AI".equals(providerName)) return Nv149LyPure.AI_STEP_MS;

        if ("Velora Lyrics".equals(providerName)) return 16000L;
        return 9000L;
    }


    public static boolean onlineNow() {
        try { return Nv144AiNet.online(NvCtx.ctx()); } catch (Throwable t) { return true; }
    }


    public static List search(List list) {
        if (list == null) return null;
        try {
            Context c = NvCtx.ctx();
            ArrayList<Object> out = new ArrayList<Object>(list.size());
            boolean changed = false;
            for (Object o : list) {
                if (o instanceof SettingsSearchEntry) {
                    String n = Nv105.name(c, ((SettingsSearchEntry) o).title);
                    if (Nv149LyPure.hideSearch(n)) { changed = true; continue; }
                }
                out.add(o);
            }
            return changed ? Collections.unmodifiableList(out) : list;
        } catch (Throwable t) {
            return list;
        }
    }


    static String[] walk(Context app, Nv147LySrc.Req r, boolean timedOnly) {
        if (app == null || r == null) return null;
        String plain = null, plainFrom = null;
        boolean lng = Nv149LyPure.longForm(r.dur, r.title, r.artist);
        long until = System.currentTimeMillis() + (lng ? Nv149LyPure.LONG_WALK_CAP_MS : Nv149LyPure.WALK_CAP_MS);
        java.util.List<Nv147LySrc.Src> all = new ArrayList<Nv147LySrc.Src>(Nv147LySrc.list());
        if (lng) {
            for (int i = 0; i < all.size(); i++) {
                if (Nv149LyPure.SUBTITLE_KEY.equals(all.get(i).key)) { all.add(0, all.remove(i)); break; }
            }
        }


        int nonAi = 0, tried = 0;
        for (Nv147LySrc.Src s : all) if (!Nv149LyPure.AI_KEY.equals(s.key)) nonAi++;


        final Nv147LySrc.Src batakSrc = Nv147LySrc.find(Nv149LyPure.BATAK_KEY);
        java.util.concurrent.Future<String> batakFut = null;
        if (batakSrc != null && !lng) {
            final Context appF = app; final Nv147LySrc.Req rF = r;
            batakFut = Nv149LyNet.POOL.submit(new java.util.concurrent.Callable<String>() {
                public String call() { return Nv147LySrc.ask(appF, batakSrc, rF, Nv149LyNet.BUDGET_BATAK_MS + 2000L); }
            });
            tried++;
        }
        for (Nv147LySrc.Src s : all) {
            if (Nv149LyPure.AI_KEY.equals(s.key)) continue;
            if (Nv149LyPure.BATAK_KEY.equals(s.key) && batakFut != null) continue;
            long left = until - System.currentTimeMillis();
            if (left <= 500) break;
            tried++;
            long step = lng ? (Nv149LyPure.SUBTITLE_KEY.equals(s.key) ? Nv149LyPure.SUB_STEP_MS : Nv149LyPure.LONG_STEP_MS)
                    : Nv149LyPure.STEP_MS;
            String x = Nv147LySrc.ask(app, s, r, Math.min(step, left));
            int g = Nv149LyPure.grade(x);
            if (g == 2) return new String[]{x, s.name};
            if (g == 1 && plain == null) { plain = x; plainFrom = s.name; }
        }
        if (batakFut != null) {
            String bx = null;
            try { bx = batakFut.get(16000L, java.util.concurrent.TimeUnit.MILLISECONDS); }
            catch (Throwable e) { batakFut.cancel(true); }
            int bg = Nv149LyPure.grade(bx);
            if (bg == 2 || (bg == 1 && !timedOnly)) return new String[]{bx, batakSrc.name};
        }
        if (plain == null && !timedOnly && tried >= nonAi && nonAi > 0) {
            Nv147LySrc.Src ai = Nv147LySrc.find(Nv149LyPure.AI_KEY);
            if (ai != null) {
                String x = Nv147LySrc.ask(app, ai, r, Nv149LyPure.AI_STEP_MS);
                if (Nv149LyPure.grade(x) == 1) return new String[]{x, ai.name};
            }
        }
        if (timedOnly || plain == null) return null;
        return new String[]{plain, plainFrom};
    }
}
