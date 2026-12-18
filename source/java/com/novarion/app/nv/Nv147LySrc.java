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

/**
 * NovarioN 1.10 vc47 (worker ly, task 7) — lyrics sources for the floating lyrics panel.
 * 1.12 vc49: the registry holds the providers in the fixed best-first order (Nv149Ly); Otomatis = Nv149Ly.walk.
 * 251 (1.33): 20 providers + NovarioN AI last = 21 in the panel source list (manual pick included).
 *
 * Every provider of the app's own lyrics engine (LyricsProviderRegistry.providerMap, 12 in vc47) is asked directly
 * through LyricsProvider.getAllLyrics(context, id, title, artist, durationSec, album, callback, continuation) —
 * the same entry the player's "search lyrics" menu uses (LyricsHelper.getAllLyrics / LyricsMenuViewModel.search).
 * Kotlin names with '-' (getLyrics-bMdYcbs / fetch-0E7RQCE) are NOT callable from Java and are never referenced.
 * Nothing is written: results are only shown in the panel (the player's stored lyrics stay untouched).
 * All calls here are blocking; run them on a background thread.
 */
final class Nv147LySrc {
    static final String TAG = "Nv147Ly";
    private Nv147LySrc() {}

    static final class Src { String key, name; LyricsProvider prov; }

    /** Result: raw lyrics text (LRC or plain) + the provider that delivered it; raw == null = nothing. */
    static final class Res { String raw, from; boolean stored; }

    static volatile List<Src> cache;

    /** All providers in the fixed best-first order (Nv149LyPure.ORDER), then any extra registry entries. Never empty. */
    static List<Src> list() {
        List<Src> c = cache;
        if (c != null) return c;
        List<Src> o = new ArrayList<Src>();
        try {
            Map map = LyricsProviderRegistry.providerMap;
            List<String> present = new ArrayList<String>();
            if (map != null) for (Object k : map.keySet()) present.add(String.valueOf(k));
            List<String> order = Nv149LyPure.ordered(present);   // 1.12 vc49: fixed best-first order, no duplicates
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
        // 257/320: ekor daftar selalu ...NovarioN AI, Batak Simalungun (paling bawah), even if the
        // registry ever holds an unknown extra provider (ordered() appends unknowns after ORDER).
        // Fungsi walk tetap mencoba Batak sebelum gerbang AI (Nv149Ly.walk melewati AI di loop).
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

    // ------------------------------------------------------------------ request (like LyricsHelper.requestOf)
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

    /** Static String f(String) of the original app by reflection (cp.jar on the VM predates these helpers). */
    static String callStr(String cls, String method, String arg, String def) {
        try {
            java.lang.reflect.Method mm = Class.forName(cls).getMethod(method, String.class);
            Object o = mm.invoke(null, arg);
            return o instanceof String ? (String) o : def;
        } catch (Throwable t) { return def; }
    }

    // ------------------------------------------------------------------ one provider
    /** Blocking: every candidate the provider delivers within timeoutMs; stops early at the first timed one. */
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
            if (out != kotlin.coroutines.intrinsics.CoroutineSingletons.COROUTINE_SUSPENDED) done.countDown();   // finished synchronously
            done.await(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (Throwable t) { Log.w(TAG, "ask " + s.key, t); }
        synchronized (got) { return Nv147LyPure.pick(new ArrayList<String>(got)); }
    }

    static Res one(Context app, String key, MediaMetadata m) {
        Res o = new Res();
        Src s = find(key);
        if (s == null || m == null) return o;
        // 251: manual NovarioN AI pick needs generation time, not a 15 s HTTP-lookup budget
        // 254: manual YouTube Subtitle pick on a podcast/long episode gets 30 s (big transcript payload)
        long tmo = Nv149LyPure.AI_KEY.equals(key) ? Nv149LyPure.AI_STEP_MS
                : Nv149LyPure.SUBTITLE_KEY.equals(key) && Nv149LyPure.longForm(m.duration, m.title, null)
                        ? Nv149LyPure.SUB_STEP_MS : 15000;
        o.raw = ask(app, s, req(m), tmo);
        o.from = s.name;
        return o;
    }

    /** Request from plain strings (Nv121Lrc / lyric video paths have no MediaMetadata). 1.12 vc49. */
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

    /**
     * "Otomatis" (1.12 vc49, task 7): the song's stored lyrics when they are timed or hand-made ("Manual");
     * otherwise walk ALL providers in the fixed best-first order (Nv149LyPure.ORDER, ~7 s each; NovarioN AI
     * last, only when all 20 others failed), first timed
     * result wins; plain text (stored or from a provider) only when no provider had timed lyrics. Read-only.
     */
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
