package com.novarion.app.nv;

import android.util.Log;
import androidx.media3.datasource.cache.ContentMetadata;
import androidx.media3.datasource.cache.SimpleCache;
import com.metrolist.music.playback.DownloadUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 1.23 r2 task 17: phantom Unduhan entries.
 *
 * Root cause (see Nv153FixDlPure): MusicService.markCachedIfFullyDownloaded stamps song.dateDownload on every song
 * that was played completely into the PLAYER cache (Metrolist's "cached" marker; isDownloaded stays 0). NovarioN's own
 * Unduhan list + Perpustakaan counter selected "isDownloaded = 1 OR dateDownload IS NOT NULL", so the song played before the
 * current one appeared as "Lagu diunduh 1 lagu" without any download; it plays offline from the player cache.
 *
 * Fix: Unduhan/counter use isDownloaded = 1 only (= Media3 download COMPLETED, set by DownloadUtil's listener).
 * Cached-only rows are left untouched in song.db (no audio deleted, Metrolist's own cache logic unchanged) and are shown
 * in the 'Tersedia offline' shelf when the whole song is still in the player cache.
 * Safety heal (every app start, once per process): a Media3 COMPLETED download whose row says isDownloaded = 0
 * (song.db restored/merged) is set back to isDownloaded = 1, so no real download can vanish from Unduhan.
 */
public final class Nv153FixDl {
    private Nv153FixDl() {}
    static final String TAG = "NovarioN";
    static final String K_MIG = "fix153_dl_v1";
    static volatile boolean healed;

    /** Kicks the heal off the main thread a few seconds after start (DownloadUtil is created lazily). */
    public static void kick() {
        try {
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                try { Nv120.IO.execute(new Runnable() { public void run() { healOnce(); } }); } catch (Throwable ignored) {}
            }}, 8000);
        } catch (Throwable t) { Log.w(TAG, "153 dl kick", t); }
    }

    /** Off main. Once per process when the Media3 index is available; also writes the one-time migration log flag. */
    public static void healOnce() {
        if (healed) return;
        try {
            DownloadUtil u = Nv105Dl.util();
            if (u == null || u.downloadManager == null) return;          // try again on the next call
            Set<String> done = Nv144Of.completed();
            if (done == null) return;
            healed = true;
            List<String> ids = new ArrayList<String>(done);
            try { ids.removeAll(Nv121Audio.TEMP); } catch (Throwable ignored) {}   // lyric-video temp downloads are removed again
            List<String> notDl = new ArrayList<String>();
            for (int i = 0; i < ids.size(); i += 400) {
                List<String> part = ids.subList(i, Math.min(ids.size(), i + 400));
                StringBuilder sb = new StringBuilder("SELECT id FROM song WHERE isDownloaded = 0 AND id IN (");
                for (int k = 0; k < part.size(); k++) sb.append(k == 0 ? "?" : ",?");
                sb.append(")");
                for (String[] r : Nv120.q(sb.toString(), part.toArray(new String[0]))) notDl.add(r[0]);
            }
            List<String> fix = Nv153FixDlPure.heal(done, notDl);
            if (!fix.isEmpty()) {
                String[] sql = new String[fix.size()];
                Object[][] args = new Object[fix.size()][];
                for (int i = 0; i < fix.size(); i++) { sql[i] = "UPDATE song SET isDownloaded = 1 WHERE id = ? AND isDownloaded = 0"; args[i] = new Object[]{fix.get(i)}; }
                boolean ok = Nv120.w(sql, args);
                Log.i(TAG, "153 dl heal: " + fix.size() + " real downloads re-marked ok=" + ok);
            }
            if (!NvCtx.prefs().getBoolean(K_MIG, false)) {
                List<String[]> c = Nv120.q("SELECT COUNT(*) FROM song s WHERE " + Nv153FixDlPure.CACHED_WHERE_S);
                Log.i(TAG, "153 dl migration: cached-only rows no longer listed in Unduhan = " + (c.isEmpty() ? "?" : c.get(0)[0])
                        + ", real downloads healed = " + fix.size() + " (no audio deleted)");
                NvCtx.prefs().edit().putBoolean(K_MIG, true).apply();
            }
        } catch (Throwable t) { healed = false; Log.w(TAG, "153 dl heal", t); }
    }

    /**
     * Off main. Songs completely in the player cache that are not downloads (for 'Tersedia offline').
     * Verified against the player cache (it is an LRU cache: evicted songs are not offered). Empty when unknown.
     */
    static List<Nv120.Row> cachedRows(int max) {
        List<Nv120.Row> out = new ArrayList<Nv120.Row>();
        try {
            DownloadUtil u = Nv105Dl.util();
            SimpleCache pc = u == null ? null : u.playerCache;
            if (pc == null) return out;
            List<String[]> rs = Nv120.q("SELECT " + Nv120.ROW_COLS + ", (SELECT f.contentLength FROM format f WHERE f.id = s.id) FROM song s WHERE "
                    + Nv153FixDlPure.CACHED_WHERE_S + " ORDER BY s.dateDownload DESC LIMIT " + Math.max(1, Math.min(500, max * 3)));
            for (String[] r : rs) {
                if (out.size() >= max) break;
                Nv120.Row row = Nv120.row(r, 0);
                if (row.id == null) continue;
                long len = -1;
                try { if (r[8] != null) len = Long.parseLong(r[8]); } catch (Throwable ignored) {}
                if (len <= 0) {
                    try { len = ContentMetadata.getContentLength(pc.getContentMetadata(row.id)); } catch (Throwable ignored) {}
                }
                boolean whole = false;
                if (len > 0) { try { whole = pc.isCached(0L, len, row.id); } catch (Throwable ignored) {} }
                if (Nv153FixDlPure.cachedUsable(len, whole)) out.add(row);
            }
        } catch (Throwable t) { Log.w(TAG, "153 cached rows", t); }
        return out;
    }
}
