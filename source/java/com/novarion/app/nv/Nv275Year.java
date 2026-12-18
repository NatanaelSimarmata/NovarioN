package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import androidx.compose.runtime.ParcelableSnapshotMutableFloatState;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 275 P0-6 (NOTES-273) — release year on artist Top Songs + Album Info.
 * SongItem carries no year, so the year is resolved honestly, in order:
 * the local song table, the existing Deezer info cache (lm120_info), then one
 * Deezer lookup per song (search -> album release_date), cached in prefs.
 * Unknown stays unknown: no year is ever invented and the row is untouched.
 * Only songs from an artist page's Top Songs section are enriched — the
 * ArtistPage constructor hook marks them, so search/home lists never trigger
 * lookups. Album Info (year / song count / total duration / genre / label,
 * only what metadata really has) is captured from AlbumPage and shown in the
 * album sheet header (Nv120LM); genre/label come from the same Deezer album
 * record when YouTube metadata has none.
 * Public statics are called from patched smali (patch275_year.py).
 */
public final class Nv275Year {
    private Nv275Year() {}
    static final String TAG = "Nv275Year";

    static {
        Nv105T.p("yr275_songs", "songs", "lagu", "titres", "dal", "曲", "首歌曲");
        Nv105T.p("yr275_info", "Album info", "Info album", "Infos de l'album", "Album információ", "アルバム情報", "專輯資訊");
    }

    // Compose recomposition bump: subtitle() reads VER during composition, so a
    // year that arrives async re-renders the row (same pattern as Nv242Audio.VER).
    static final ParcelableSnapshotMutableFloatState VER = new ParcelableSnapshotMutableFloatState(0f);
    static void bump() {
        try { NvUtil.MAIN.post(new Runnable() { public void run() {
            try { VER.setFloatValue(VER.getFloatValue() + 1f); } catch (Throwable ignored) {}
        } }); } catch (Throwable ignored) {}
    }

    static final ExecutorService IO = Executors.newFixedThreadPool(2);
    static final Map<String, Integer> YEARS = new HashMap<String, Integer>();       // id -> year (0 = looked up, unknown)
    static final Set<String> TOP = new HashSet<String>();                            // ids in a Top Songs section
    static final Set<String> ASKED = new HashSet<String>();
    static volatile boolean cacheLoaded;

    // last AlbumPage seen (for Album Info in the album sheet)
    static volatile String alId, alTitle, alArtist, alGenre, alLabel;
    static volatile int alYear, alCount;
    static volatile long alTotalSec;

    static SharedPreferences sp() {
        try { Context c = NvCtx.ctx(); return c == null ? null : c.getSharedPreferences("nv275_year", Context.MODE_PRIVATE); }
        catch (Throwable t) { return null; }
    }

    static void loadCache() {
        if (cacheLoaded) return;
        cacheLoaded = true;
        try {
            SharedPreferences p = sp();
            if (p == null) return;
            String s = p.getString("years", "");
            if (s == null) return;
            for (String kv : s.split(";")) {
                int i = kv.lastIndexOf('=');
                if (i <= 0) continue;
                try { synchronized (YEARS) { YEARS.put(kv.substring(0, i), Integer.valueOf(kv.substring(i + 1))); } }
                catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
    }

    static void saveCache() {
        try {
            SharedPreferences p = sp();
            if (p == null) return;
            StringBuilder b = new StringBuilder();
            synchronized (YEARS) {
                int n = 0;
                for (Map.Entry<String, Integer> e : YEARS.entrySet()) {
                    if (++n > 2000) break;
                    if (b.length() > 0) b.append(';');
                    b.append(e.getKey()).append('=').append(e.getValue());
                }
            }
            p.edit().putString("years", b.toString()).apply();
        } catch (Throwable ignored) {}
    }

    // ============================================================ smali hooks
    /** ArtistPage constructor tail: mark the Top Songs section's song ids. */
    public static void onArtistPage(Object page) {
        try {
            List sections = (List) field(page, "sections");
            if (sections == null) return;
            List topItems = null, firstSongItems = null;
            for (Object sec : sections) {
                List items = (List) field(sec, "items");
                if (items == null || items.isEmpty()) continue;
                if (!isSong(items.get(0))) continue;
                if (firstSongItems == null) firstSongItems = items;
                if (Nv275Pure.isTopSongsTitle(str(field(sec, "title")))) { topItems = items; break; }
            }
            List use = topItems != null ? topItems : firstSongItems;
            if (use == null) return;
            synchronized (TOP) {
                if (TOP.size() > 400) TOP.clear();
                for (Object it : use) {
                    String id = str(field(it, "id"));
                    if (id != null && id.length() > 0) TOP.add(id);
                }
            }
        } catch (Throwable t) { Log.w(TAG, "artist " + t.getClass().getSimpleName()); }
    }

    /** AlbumPage constructor tail: capture Album Info facts + resolve genre/label. */
    public static void onAlbumPage(Object page) {
        try {
            Object album = field(page, "album");
            List songs = (List) field(page, "songs");
            if (album == null) return;
            alId = str(field(album, "browseId"));
            alTitle = str(field(album, "title"));
            alYear = Nv275Pure.year(field(album, "year"));
            alArtist = artistNames(field(album, "artists"));
            alGenre = ""; alLabel = "";
            alCount = songs == null ? 0 : songs.size();
            long total = 0;
            if (songs != null) for (Object s : songs) {
                Object d = field(s, "duration");
                if (d instanceof Number) total += ((Number) d).longValue();
            }
            alTotalSec = total;
            final String title = alTitle, artist = alArtist, id = alId;
            if (title != null && title.length() > 0) IO.execute(new Runnable() { public void run() {
                String[] g = deezerAlbumInfo(artist, title);
                if (g == null) return;
                if (!idEquals(id, alId)) return;   // a newer album page already replaced this one
                if (alYear <= 0) alYear = Nv275Pure.year(g[0]);
                alGenre = g[1]; alLabel = g[2];
            } });
        } catch (Throwable t) { Log.w(TAG, "album " + t.getClass().getSimpleName()); }
    }

    /**
     * YouTubeListItem SongItem subtitle tail: append the release year for
     * Top Songs rows only. Called during composition; never blocks, never throws.
     */
    public static String subtitle(String base, Object item) {
        try {
            try { VER.getFloatValue(); } catch (Throwable ignored) {}
            String id = str(field(item, "id"));
            if (id == null || id.length() == 0) return base;
            synchronized (TOP) { if (!TOP.contains(id)) return base; }
            loadCache();
            Integer y;
            synchronized (YEARS) { y = YEARS.get(id); }
            if (y != null) return Nv275Pure.withYear(base, y.intValue());
            resolve(id, artistNames(field(item, "artists")), str(field(item, "title")));
            return base;
        } catch (Throwable t) { return base; }
    }

    // ============================================================ Album Info for Nv120LM
    /**
     * Album Info line for the album sheet. DB album facts win when present
     * (openAlbum), otherwise the last AlbumPage with the same browseId
     * (openYtAlbum). Empty string = nothing honest to show.
     */
    static String albumInfo(String browseId, int dbYear, int dbCount, long dbDurSec, String title, String artist) {
        int year = dbYear > 0 ? dbYear : 0;
        int count = dbCount > 0 ? dbCount : 0;
        long total = dbDurSec > 0 ? dbDurSec : 0;
        String genre = "", label = "";
        if (browseId != null && browseId.equals(alId)) {
            if (year <= 0) year = alYear;
            if (count <= 0) count = alCount;
            if (total <= 0) total = alTotalSec;
            genre = alGenre; label = alLabel;
        }
        return Nv275Pure.albumInfo(year, count, total, genre, label, Nv105T.t("yr275_songs"));
    }

    // ============================================================ year resolution
    static void resolve(final String id, final String artist, final String title) {
        synchronized (ASKED) { if (!ASKED.add(id)) return; }
        IO.execute(new Runnable() { public void run() {
            int y = 0;
            try {
                // 1) local song table
                try {
                    List<String[]> r = Nv120.q("SELECT year FROM song WHERE id = ?", id);
                    if (!r.isEmpty()) y = Nv275Pure.year(r.get(0)[0]);
                } catch (Throwable ignored) {}
                // 2) existing Deezer info cache (Nv120List filter)
                if (y <= 0) y = cachedInfoYear(id);
                // 3) one Deezer lookup: search track -> album release_date
                if (y <= 0 && title != null && title.length() > 0) {
                    String[] g = deezerAlbumInfo(artist, title);
                    if (g != null) y = Nv275Pure.year(g[0]);
                }
            } catch (Throwable ignored) {}
            synchronized (YEARS) { YEARS.put(id, Integer.valueOf(y)); }
            saveCache();
            if (y > 0) bump();
        } });
    }

    static int cachedInfoYear(String id) {
        try {
            String s = NvCtx.prefs().getString("lm120_info", null);
            if (s == null) return 0;
            JSONArray v = new JSONObject(s).optJSONArray(id);
            return v == null ? 0 : Nv275Pure.year(Integer.valueOf(v.optInt(1, 0)));
        } catch (Throwable t) { return 0; }
    }

    /** Deezer (free, no key — same source Nv120List already uses): {year, genre, label} or null. */
    static String[] deezerAlbumInfo(String artist, String title) {
        try {
            String q = ((artist == null ? "" : artist) + " " + (title == null ? "" : title)).trim();
            if (q.length() == 0) return null;
            JSONObject s = getJson("https://api.deezer.com/search?limit=1&q=" + URLEncoder.encode(q, "UTF-8"));
            JSONArray d = s == null ? null : s.optJSONArray("data");
            if (d == null || d.length() == 0) return null;
            JSONObject al = d.getJSONObject(0).optJSONObject("album");
            long alId = al == null ? 0 : al.optLong("id");
            if (alId <= 0) return null;
            JSONObject a = getJson("https://api.deezer.com/album/" + alId);
            if (a == null) return null;
            String genre = "";
            JSONObject g = a.optJSONObject("genres");
            JSONArray ga = g == null ? null : g.optJSONArray("data");
            if (ga != null && ga.length() > 0) genre = ga.getJSONObject(0).optString("name", "");
            return Nv275Pure.deezerAlbum(a.optString("release_date", ""), genre, a.optString("label", ""));
        } catch (Throwable t) { return null; }
    }

    static JSONObject getJson(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000); c.setReadTimeout(8000);
            c.setRequestProperty("User-Agent", "NovarioN");
            if (c.getResponseCode() != 200) return null;
            BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String ln;
            while ((ln = r.readLine()) != null) sb.append(ln);
            r.close();
            return new JSONObject(sb.toString());
        } catch (Throwable t) { return null; }
        finally { if (c != null) try { c.disconnect(); } catch (Throwable ignored) {} }
    }

    // ============================================================ reflection helpers (model classes differ per dex)
    static Object field(Object o, String name) {
        if (o == null) return null;
        try {
            java.lang.reflect.Field f = o.getClass().getField(name);
            return f.get(o);
        } catch (Throwable t) { return null; }
    }
    static String str(Object o) { return o instanceof String ? (String) o : null; }
    static boolean idEquals(String a, String b) { return a == null ? b == null : a.equals(b); }
    static boolean isSong(Object o) {
        return o != null && o.getClass().getSimpleName().equals("SongItem");
    }
    static String artistNames(Object artists) {
        StringBuilder b = new StringBuilder();
        try {
            if (artists instanceof List) for (Object a : (List) artists) {
                String n = str(field(a, "name"));
                if (n == null || n.length() == 0) continue;
                if (b.length() > 0) b.append(", ");
                b.append(n);
            }
        } catch (Throwable ignored) {}
        return b.toString();
    }
}
