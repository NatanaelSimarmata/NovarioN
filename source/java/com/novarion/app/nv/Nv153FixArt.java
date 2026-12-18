package com.novarion.app.nv;

import android.content.SharedPreferences;
import android.util.Log;
import android.widget.ImageView;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

/**
 * 1.23 r2 task 23: Jelajahi › 'Artis favorit' grey circles + "Halaman artis tidak bisa dimuat", picker grey circles.
 *
 * Cause (see Nv153FixArtPure): artist rows with Metrolist's fake local id "LA…" (no browseId when the song was saved) and
 * real "UC…" rows saved from song metadata without thumbnailUrl. Perpustakaan › Artis showed Alan Walker fine because the
 * picker saved the real UC… row with photo; Jelajahi lists the most-played LA… row of the same name.
 *
 * Repair (background, online only, <= 24 YouTube requests per run, at most every 6 h, also right after start):
 *  A) LA…/other non-channel rows: name -> YouTube Music artist search (same Nv113.searchArtists Perpustakaan/picker use),
 *     exact normalized name match only -> insert/keep the UC… row (photo, channelId, bookmark carried over),
 *     move song_artist_map/album_artist_map to it, delete the fake row. Future id-less songs then reuse the UC… row,
 *     because Metrolist's insert looks the artist up by name first (artistByName).
 *  B) UC… rows without photo: artist page header thumbnail -> thumbnailUrl.
 * All writes go through Room's connection (Nv120.w) so Jelajahi / Perpustakaan refresh live. Nothing is sent anywhere except
 * read-only YouTube Music search/browse requests the app already makes.
 */
public final class Nv153FixArt {
    private Nv153FixArt() {}
    static final String TAG = "NovarioN";
    // r14: keys bumped so a poisoned r2-r13 run/negative cache cannot keep blocking repair
    static final String P_RUN = "fix165_art_run", P_NEG = "fix165_art_neg_";
    static volatile boolean running;
    static final java.util.Set<String> TRIED = new java.util.HashSet<String>();

    static SharedPreferences p() { return NvCtx.prefs(); }

    /** Start-up / screen entry: runs the repair in the background when due. Safe to call often. */
    public static void kick(final long delayMs) {
        try {
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                try { NvUtil.NET.execute(new Runnable() { public void run() { repair(false); } }); } catch (Throwable ignored) {}
            }}, Math.max(0, delayMs));
        } catch (Throwable t) { Log.w(TAG, "153 art kick", t); }
    }

    /** Off main. force = ignore the 6 h spacing (still online-only and capped). */
    static void repair(boolean force) {
        synchronized (Nv153FixArt.class) { if (running) return; running = true; }
        try {
            long now = System.currentTimeMillis();
            if (!force && !Nv153FixArtPure.runDue(p().getLong(P_RUN, 0), now)) return;
            if (Nv144Of.isOffline()) return;
            int net = 0, fixed = 0, photos = 0, okNet = 0; boolean hadWork = false;
            // A) fake / non-channel ids that are actually used (songs) or followed
            List<String[]> bad = Nv120.q("SELECT a.id, a.name, a.isLocal, a.isPodcastChannel FROM artist a WHERE a.id NOT LIKE 'UC%' "
                    + "AND (a.bookmarkedAt IS NOT NULL OR EXISTS (SELECT 1 FROM song_artist_map m WHERE m.artistId = a.id)) "
                    + "ORDER BY IFNULL((SELECT SUM(s.totalPlayTime) FROM song_artist_map m JOIN song s ON s.id = m.songId WHERE m.artistId = a.id), 0) DESC, a.bookmarkedAt IS NOT NULL DESC LIMIT 80");   // r14: most-played (favourite artists) first
            for (String[] r : bad) {
                if (net >= Nv153FixArtPure.MAX_NET) break;
                String id = r[0], name = r[1];
                if (!Nv153FixArtPure.needsRepair(id, name, "1".equals(r[2]), "1".equals(r[3]))) continue;
                String nk = P_NEG + Integer.toHexString(Nv153FixArtPure.norm(name).hashCode());
                if (Nv153FixArtPure.negFresh(p().getLong(nk, 0), now)) continue;
                net++; hadWork = true;
                NvYtm.Item hit = null; int cand = 0;
                try {
                    List<NvYtm.Item> res = Nv113.searchArtists(name);
                    cand = res.size(); if (cand > 0) okNet++;
                    List<String> ids = new ArrayList<String>(), titles = new ArrayList<String>();
                    for (NvYtm.Item it : res) { ids.add(it.id); titles.add(it.title); }
                    int k = Nv153FixArtPure.pick(name, ids, titles);
                    if (k >= 0) hit = res.get(k);
                } catch (Throwable t) { Log.w(TAG, "153 art search " + name, t); if (Nv144Of.isOffline()) break; continue; }
                // r14: empty answer = transient, never negative-cache it for 7 days
                if (hit == null) { if (Nv165ArtistPure.negCacheable(cand, false)) p().edit().putLong(nk, now).apply(); continue; }
                if (remap(id, hit.id, Nv153FixArtPure.bigThumb(hit.thumb))) fixed++;
                pause();
            }
            // B) real channel rows without photo (used or followed)
            List<String[]> noPic = Nv120.q("SELECT a.id FROM artist a WHERE a.id LIKE 'UC%' AND (a.thumbnailUrl IS NULL OR a.thumbnailUrl = '') AND a.isPodcastChannel = 0 "
                    + "AND (a.bookmarkedAt IS NOT NULL OR EXISTS (SELECT 1 FROM song_artist_map m WHERE m.artistId = a.id)) "
                    + "ORDER BY a.bookmarkedAt IS NOT NULL DESC, IFNULL((SELECT SUM(s.totalPlayTime) FROM song_artist_map m JOIN song s ON s.id = m.songId WHERE m.artistId = a.id), 0) DESC LIMIT 60");
            for (String[] r : noPic) {
                if (net >= Nv153FixArtPure.MAX_NET) break;
                String id = r[0];
                if (!Nv153FixArtPure.isChannel(id)) continue;
                String nk = P_NEG + "p" + id;
                if (Nv153FixArtPure.negFresh(p().getLong(nk, 0), now)) continue;
                net++; hadWork = true;
                String th = null;
                try { th = headerThumb(id); if (th != null) okNet++; } catch (Throwable t) { Log.w(TAG, "153 art thumb " + id, t); if (Nv144Of.isOffline()) break; continue; }
                if (th == null) { p().edit().putLong(nk, now).apply(); continue; }
                if (saveThumb(id, th)) photos++;
                pause();
            }
            // r14: a run where every request failed must not stamp the 6 h gate
            if (Nv165ArtistPure.stampRun(okNet, hadWork)) p().edit().putLong(P_RUN, now).apply();
            Log.i(TAG, "153 art repair: ids fixed=" + fixed + " photos=" + photos + " requests=" + net + " ok=" + okNet);
        } catch (Throwable t) { Log.w(TAG, "153 art repair", t); }
        finally { running = false; }
    }

    static void pause() { try { Thread.sleep(350); } catch (Throwable ignored) {} }

    /** Off main. Moves everything from the fake id to the channel id (one transaction). */
    static boolean remap(String bad, String uc, String thumb) {
        if (bad == null || uc == null || bad.equals(uc) || !Nv153FixArtPure.isChannel(uc)) return false;
        List<String> sql = new ArrayList<String>();
        List<Object[]> args = new ArrayList<Object[]>();
        sql.add("INSERT OR IGNORE INTO artist (id, name, thumbnailUrl, channelId, lastUpdateTime, bookmarkedAt, isLocal, isPodcastChannel) "
                + "SELECT ?, name, ?, ?, lastUpdateTime, bookmarkedAt, 0, 0 FROM artist WHERE id = ?");
        args.add(new Object[]{uc, thumb, uc, bad});
        if (thumb != null) { sql.add("UPDATE artist SET thumbnailUrl = ? WHERE id = ? AND thumbnailUrl IS NULL"); args.add(new Object[]{thumb, uc}); }
        sql.add("UPDATE artist SET bookmarkedAt = (SELECT b.bookmarkedAt FROM artist b WHERE b.id = ?) WHERE id = ? AND bookmarkedAt IS NULL");
        args.add(new Object[]{bad, uc});
        sql.add("UPDATE OR IGNORE song_artist_map SET artistId = ? WHERE artistId = ?"); args.add(new Object[]{uc, bad});
        sql.add("DELETE FROM song_artist_map WHERE artistId = ?"); args.add(new Object[]{bad});
        sql.add("UPDATE OR IGNORE album_artist_map SET artistId = ? WHERE artistId = ?"); args.add(new Object[]{uc, bad});
        sql.add("DELETE FROM album_artist_map WHERE artistId = ?"); args.add(new Object[]{bad});
        sql.add("DELETE FROM artist WHERE id = ? AND EXISTS (SELECT 1 FROM artist u WHERE u.id = ?)"); args.add(new Object[]{bad, uc});
        boolean ok = Nv120.w(sql.toArray(new String[0]), args.toArray(new Object[0][]));
        Log.i(TAG, "153 art remap " + bad + " -> " + uc + " ok=" + ok);
        return ok;
    }

    /** Off main. Fills a missing photo (never overwrites an existing one). */
    static boolean saveThumb(String id, String thumb) {
        if (id == null || thumb == null) return false;
        return Nv120.w(new String[]{"UPDATE artist SET thumbnailUrl = ? WHERE id = ? AND thumbnailUrl IS NULL"}, new Object[][]{{thumb, id}});
    }

    /** Off main. Artist page header avatar (musicImmersiveHeaderRenderer / musicVisualHeaderRenderer). */
    static String headerThumb(String id) throws Exception {
        JSONObject r = NvYtm.browse(id, null, null);
        JSONObject h = r == null ? null : r.optJSONObject("header");
        if (h == null) return null;
        String u = Nv114Artists.bestThumb(h);
        return Nv153FixArtPure.bigThumb(u);
    }

    /** Picker tile without photo: fetch the header photo in the background, show + store it. */
    static void fillTile(final ImageView iv, final Nv114Artists.A a, final int sz) {
        if (iv == null || a == null || !Nv153FixArtPure.isChannel(a.id) || Nv144Of.isOffline()) return;
        synchronized (TRIED) { if (TRIED.size() >= 40 || !TRIED.add(a.id)) return; }   // at most 40 photo lookups per app run
        try {
            Nv114.SOC.execute(new Runnable() { public void run() {
                try {
                    final String th = headerThumb(a.id);
                    if (th == null) return;
                    saveThumb(a.id, th);
                    NvUtil.MAIN.post(new Runnable() { public void run() {
                        try { if (a.thumb == null) { a.thumb = th; NvUtil.image(iv, th, sz); } } catch (Throwable ignored) {}
                    }});
                } catch (Throwable t) { Log.w(TAG, "153 art tile " + a.id, t); }
            }});
        } catch (Throwable ignored) {}
    }

    /** Picker: a search/related result has the photo the stored row lacks -> keep it (and store it). */
    static void adoptThumb(final Nv114Artists.A known, String thumb) {
        if (known == null || known.thumb != null || thumb == null) return;
        known.thumb = thumb;
        final String id = known.id, th = thumb;
        try { Nv114.SOC.execute(new Runnable() { public void run() { saveThumb(id, th); } }); } catch (Throwable ignored) {}
    }
}
