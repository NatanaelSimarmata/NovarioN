package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;
import com.metrolist.music.lyrics.LyricsProvider;
import com.metrolist.music.lyrics.LyricsProviderRegistry;
import com.metrolist.music.models.MediaMetadata;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;


final class Nv147LySrc {
    static final String TAG = "Nv147Ly";
    private Nv147LySrc() {}

    static final class Src { String key, name; LyricsProvider prov; }


    static final class Res { String raw, from; boolean stored; }

    static volatile List<Src> cache;


    static List<Src> list() {
        List<Src> c = cache;
        if (c != null) return c;
        List<Src> o = new ArrayList<Src>();
        try {
            Map map = LyricsProviderRegistry.providerMap;
            List<String> present = new ArrayList<String>();
            if (map != null) for (Object k : map.keySet()) present.add(String.valueOf(k));
            List<String> order = Nv149LyPure.ordered(present);
            for (String k : order) {
                Object p = map == null ? null : map.get(k);
                if (!(p instanceof LyricsProvider)) continue;
                Src s = new Src();
                s.key = k; s.prov = (LyricsProvider) p;
                try { s.name = s.prov.getName(); } catch (Throwable t) { s.name = null; }
                if (s.name == null || s.name.trim().length() == 0) s.name = Nv147LyPure.fallbackName(k);
                o.add(s);
            }
        } catch (Throwable t) { Log.w(TAG, "registry", t); }


        Src aiSrc = null, batakSrc = null;
        for (int i = o.size() - 1; i >= 0; i--) {
            if (Nv149LyPure.AI_KEY.equals(o.get(i).key)) aiSrc = o.remove(i);
            else if (Nv149LyPure.BATAK_KEY.equals(o.get(i).key)) batakSrc = o.remove(i);
        }
        if (aiSrc != null) o.add(aiSrc);
        if (batakSrc != null) o.add(batakSrc);
        if (o.isEmpty()) {
            for (String k : Nv147LyPure.PROVIDERS) { Src s = new Src(); s.key = k; s.name = Nv147LyPure.fallbackName(k); o.add(s); }
        } else cache = o;
        return o;
    }

    static List<String> keys() {
        List<String> k = new ArrayList<String>();
        for (Src s : list()) k.add(s.key);
        return k;
    }

    static Src find(String key) {
        for (Src s : list()) if (s.key.equals(key)) return s;
        return null;
    }

    static String nameOf(String key) {
        Src s = key == null ? null : find(key);
        return s != null ? s.name : Nv147LyPure.fallbackName(key);
    }


    static final class Req { String id, title, searchTitle, artist, album; int dur; }

    static Req req(MediaMetadata m) {
        Req r = new Req();
        r.id = m.id;
        String raw = m.title == null ? "" : m.title;
        r.title = callStr("com.metrolist.music.lyrics.LyricsQuery", "title", raw, raw);
        String st = callStr("com.metrolist.music.lyrics.LyricsUtils", "cleanTitleForSearch", raw, null);
        if (st == null || st.trim().length() == 0) { st = Nv121Lrc.cleanTitle(raw); if (st.length() == 0) st = raw.trim(); }
        r.searchTitle = st;
        String a = "";
        try { a = Nv119Menu.artists(m); } catch (Throwable ignored) {}
        r.artist = a == null ? "" : a;
        r.dur = Math.max(0, m.duration);
        try { r.album = m.album != null ? m.album.title : null; } catch (Throwable ignored) {}
        return r;
    }


    static String callStr(String cls, String method, String arg, String def) {
        try {
            java.lang.reflect.Method mm = Class.forName(cls).getMethod(method, String.class);
            Object o = mm.invoke(null, arg);
            return o instanceof String ? (String) o : def;
        } catch (Throwable t) { return def; }
    }


    static String ask(Context app, final Src s, Req r, long timeoutMs) {
        if (s == null || s.prov == null || app == null) return null;
        final List<String> got = new ArrayList<String>();
        final CountDownLatch done = new CountDownLatch(1);
        try {
            kotlin.jvm.functions.Function1 cb = new kotlin.jvm.functions.Function1() {
                public Object invoke(Object o) {
                    try {
                        if (o instanceof CharSequence) {
                            String x = o.toString();
                            synchronized (got) { got.add(x); }
                            if (Nv147LyPure.usable(x) && Nv147LyPure.timed(x)) done.countDown();
                        }
                    } catch (Throwable ignored) {}
                    return kotlin.Unit.INSTANCE;
                }
            };
            final kotlin.coroutines.Continuation sink = new kotlin.coroutines.Continuation() {
                public kotlin.coroutines.CoroutineContext getContext() { return kotlin.coroutines.EmptyCoroutineContext.INSTANCE; }
                public void resumeWith(Object res) { done.countDown(); }
            };
            kotlin.coroutines.jvm.internal.ContinuationImpl cont = new kotlin.coroutines.jvm.internal.ContinuationImpl(sink, kotlin.coroutines.EmptyCoroutineContext.INSTANCE) {
                @Override public Object invokeSuspend(Object o) { return o; }
            };
            boolean full = false;
            try { full = s.prov.getWantsFullTitle(); } catch (Throwable ignored) {}
            Object out = s.prov.getAllLyrics(app, r.id, full ? r.title : r.searchTitle, r.artist, r.dur, r.album, cb, cont);
            if (out != kotlin.coroutines.intrinsics.CoroutineSingletons.COROUTINE_SUSPENDED) done.countDown();
            done.await(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (Throwable t) { Log.w(TAG, "ask " + s.key, t); }
        synchronized (got) { return Nv147LyPure.pick(new ArrayList<String>(got)); }
    }

    static Res one(Context app, String key, MediaMetadata m) {
        Res o = new Res();
        Src s = find(key);
        if (s == null || m == null) return o;


        long tmo = Nv149LyPure.AI_KEY.equals(key) ? Nv149LyPure.AI_STEP_MS
                : Nv149LyPure.SUBTITLE_KEY.equals(key) && Nv149LyPure.longForm(m.duration, m.title, null)
                        ? Nv149LyPure.SUB_STEP_MS : 15000;
        o.raw = ask(app, s, req(m), tmo);
        o.from = s.name;
        return o;
    }


    static Req req(String id, String title, String artist, int durSec, String album) {
        Req r = new Req();
        r.id = id == null ? "" : id;
        String raw = title == null ? "" : title;
        r.title = callStr("com.metrolist.music.lyrics.LyricsQuery", "title", raw, raw);
        String st = callStr("com.metrolist.music.lyrics.LyricsUtils", "cleanTitleForSearch", raw, null);
        if (st == null || st.trim().length() == 0) { st = Nv121Lrc.cleanTitle(raw); if (st.length() == 0) st = raw.trim(); }
        r.searchTitle = st;
        r.artist = artist == null ? "" : artist;
        r.dur = Math.max(0, durSec);
        r.album = album;
        return r;
    }


    static Res auto(Context app, MediaMetadata m) {
        Res o = new Res();
        if (m == null) return o;
        String[] st = null;
        try { st = Nv121Lrc.stored(m.id); } catch (Throwable t) { Log.w(TAG, "stored", t); }
        boolean stUsable = st != null && Nv147LyPure.usable(st[0]);
        if (stUsable && (Nv147LyPure.timed(st[0]) || "Manual".equals(st[1]))) { o.raw = st[0]; o.from = st[1]; o.stored = true; return o; }
        if (st != null && "Manual".equals(st[1])) return o;
        String[] w = null;
        try { w = Nv149Ly.walk(app, req(m), stUsable); } catch (Throwable t) { Log.w(TAG, "walk", t); }
        if (w != null) { o.raw = w[0]; o.from = w[1]; return o; }
        if (stUsable) { o.raw = st[0]; o.from = st[1]; o.stored = true; }
        return o;
    }
}
