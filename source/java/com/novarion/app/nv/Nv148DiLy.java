package com.novarion.app.nv;

import android.content.Context;
import android.os.SystemClock;
import android.util.Log;
import com.metrolist.music.models.MediaMetadata;

/**
 * NovarioN 1.11 vc48 task 3 (Nova 2026-12-11 12:30) — the Dynamic Island expanded card fetches its own lyrics.
 *
 * vc45 only read the song's lyrics already STORED by the player screen (Nv145Di.lyrics), so the line under the artist
 * stayed empty for songs whose lyrics screen was never opened. Now, as soon as a song plays while the island is on,
 * the same source as the floating lyrics panel ("Sumber lirik", pref ly147_src, default Otomatis = stored lyrics
 * first, then every provider) is asked once in the background; results share the panel's in-memory cache
 * (Nv147Ly.CACHE, same key), nothing is written. Only TIMED lyrics give a line; otherwise the spot stays empty.
 */
final class Nv148DiLy {
    private Nv148DiLy() {}
    static final String TAG = "Nv148DiLy";

    static volatile String curId, curSrc;
    static volatile int state = Nv148DiLyPure.ST_NONE, tries;
    static volatile long lastTry;
    static volatile long[] starts;
    static volatile String[] texts;
    static volatile Nv121Lrc.Lyrics lyr;   // 1.12 vc49: parsed timed lyrics for the card's animated line (Nv149DiLy)
    static volatile int token;

    /** Called on every island tick (collapsed or expanded) for the playing song. Cheap; never throws. */
    static void prefetch(final MediaMetadata m, Context c) {
        try {
            if (m == null) return;
            final String src = Nv147Ly.savedSrc();
            long now = SystemClock.uptimeMillis();
            if (!Nv148DiLyPure.needFetch(curId, curSrc, state, tries, lastTry, now, m.id, src)) return;
            if (!m.id.equals(curId) || !Nv148DiLyPure.eq(src, curSrc)) { tries = 0; starts = null; texts = null; lyr = null; }
            curId = m.id; curSrc = src;
            state = Nv148DiLyPure.ST_LOADING; lastTry = now; tries++;
            final int tok = ++token;
            final String key = Nv147LyPure.key(m.id, src);
            Nv147LySrc.Res hit;
            synchronized (Nv147Ly.CACHE) { hit = Nv147Ly.CACHE.get(key); }
            if (hit != null && hit.raw != null) { apply(tok, hit, m); return; }
            final Context app = c == null ? null : c.getApplicationContext();
            if (app == null) { state = Nv148DiLyPure.ST_FAILED; return; }
            new Thread(new Runnable() { public void run() {
                Nv147LySrc.Res r = null;
                try { r = Nv147LyPure.AUTO.equals(src) ? Nv147LySrc.auto(app, m) : Nv147LySrc.one(app, src, m); }
                catch (Throwable t) { Log.w(TAG, "fetch", t); }
                if (r != null && r.raw != null) { synchronized (Nv147Ly.CACHE) { Nv147Ly.CACHE.put(key, r); } }
                apply(tok, r, m);
            }}, "nv148-di-ly").start();
        } catch (Throwable t) { Log.w(TAG, "prefetch", t); }
    }

    static void apply(int tok, Nv147LySrc.Res r, MediaMetadata m) {
        if (tok != token) return;                                  // song/source changed meanwhile
        if (r == null || !Nv147LyPure.usable(r.raw)) { state = r == null || r.raw == null ? Nv148DiLyPure.ST_FAILED : Nv148DiLyPure.ST_NOSYNC; return; }
        try {
            if (Nv147LyPure.timed(r.raw)) {
                long dur = m.duration > 0 ? m.duration * 1000L : 0;
                Nv121Lrc.Lyrics L = Nv121Lrc.parse(r.raw, dur);
                if (L != null && L.synced && !L.estimated && !L.empty()) {
                    long[] ts = new long[L.lines.size()];
                    String[] tx = new String[ts.length];
                    for (int i = 0; i < ts.length; i++) { ts[i] = L.lines.get(i).t; tx[i] = L.lines.get(i).text; }
                    if (tok != token) return;
                    texts = tx; starts = ts; lyr = L; state = Nv148DiLyPure.ST_SYNCED;
                    return;
                }
            }
        } catch (Throwable t) { Log.w(TAG, "parse", t); }
        state = Nv148DiLyPure.ST_NOSYNC;                           // plain lyrics only -> no line
    }

    /** 1.12 vc49: the song's timed lyrics for the card (null = not loaded / not synced / other song). */
    static Nv121Lrc.Lyrics lyrics(String id) {
        try {
            if (id == null || !id.equals(curId) || state != Nv148DiLyPure.ST_SYNCED) return null;
            return lyr;
        } catch (Throwable t) { return null; }
    }

    /** Current line for the card, or null (no synced lyrics / not loaded yet / instrumental gap). */
    static String line(String id, long pos) {
        try {
            if (id == null || !id.equals(curId) || state != Nv148DiLyPure.ST_SYNCED) return null;
            return Nv148DiLyPure.current(starts, texts, pos);
        } catch (Throwable t) { return null; }
    }
}
