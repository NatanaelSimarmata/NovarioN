package com.novarion.app.nv;

import android.content.Context;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.media.MediaDataSource;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.util.Log;
import com.metrolist.music.models.MediaMetadata;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.json.JSONObject;

/**
 * NovarioN 1.12 vc49 (worker lm) — Musik lokal library: MediaStore scan (chosen folders), extra folders picked with
 * the system picker (SAF: files MediaStore does not index, e.g. .dsf/.dff), tag overrides (Edit info), duplicates,
 * covers + tags (MediaMetadataRetriever, also over a WebDAV/SMB stream), ContentObserver auto-refresh (3 s debounce).
 * Everything heavy runs on Nv149LmLib.IO (own single thread, so the shared Nv120.IO is never blocked by a NAS).
 */
final class Nv149LmLib {
    static final String TAG = "Nv149Lm";
    static final java.util.concurrent.ExecutorService IO = java.util.concurrent.Executors.newSingleThreadExecutor();
    static final java.util.concurrent.ExecutorService NET = java.util.concurrent.Executors.newSingleThreadExecutor();

    private Nv149LmLib() {}

    static final class Song {
        String id, title, artist, album, genre, folder, name, cover, srv;
        long durMs, size, msId = -1, albumId = -1;
        boolean edited;
        String artistLabel() { return artist == null || artist.length() == 0 || "<unknown>".equals(artist) ? Nv105T.t("lm149_unknown") : artist; }
        String albumLabel() { return album == null || album.length() == 0 || "<unknown>".equals(album) ? Nv105T.t("lm149_unknown") : album; }
    }

    // =================================================================== snapshot (built on IO, read on main)
    static volatile List<Song> SONGS = new ArrayList<Song>();
    static volatile List<String> ALL_FOLDERS = new ArrayList<String>();
    static volatile boolean loaded, dirty = true;
    static final List<Runnable> LISTENERS = new ArrayList<Runnable>();

    static boolean hasPerm(Context c) {
        String p = Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_AUDIO" : "android.permission.READ_EXTERNAL_STORAGE";
        return c.checkSelfPermission(p) == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    static String perm() { return Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_AUDIO" : "android.permission.READ_EXTERNAL_STORAGE"; }

    /** Reload in the background; listeners run on the main thread afterwards. */
    static void reload(final Context c0) {
        final Context c = c0.getApplicationContext();
        IO.execute(new Runnable() { public void run() {
            try {
                List<String> folders = new ArrayList<String>();
                List<Song> l = scan(c, folders);
                SONGS = l; ALL_FOLDERS = folders; loaded = true; dirty = false;
            } catch (Throwable t) { Log.w(TAG, "scan", t); loaded = true; }
            fire();
            observe(c);
        }});
    }

    static void fire() {
        NvUtil.MAIN.post(new Runnable() { public void run() {
            List<Runnable> l;
            synchronized (LISTENERS) { l = new ArrayList<Runnable>(LISTENERS); }
            for (Runnable r : l) try { r.run(); } catch (Throwable t) { Log.w(TAG, "listener", t); }
        }});
    }

    static List<Song> scan(Context c, List<String> foldersOut) {
        List<Song> out = new ArrayList<Song>();
        JSONObject ovr = Nv149LmStore.overrides(c);
        Set<String> hidden252 = Nv252Sel.hidden(c);   // 252: disembunyikan dari daftar saja (file tetap ada)
        Set<String> chosen = new HashSet<String>(Nv149LmStore.list(c, "folders"));   // empty = every folder
        TreeSet<String> all = new TreeSet<String>(Nv149LmPure.NATURAL);
        if (hasPerm(c)) {
            Cursor cu = null;
            try {
                List<String> cols = new ArrayList<String>();
                Collections.addAll(cols, MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST,
                        MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.ALBUM_ID, MediaStore.Audio.Media.DURATION,
                        MediaStore.Audio.Media.DISPLAY_NAME, MediaStore.Audio.Media.SIZE, MediaStore.Audio.Media.IS_MUSIC);
                boolean q = Build.VERSION.SDK_INT >= 29, g = Build.VERSION.SDK_INT >= 30;
                cols.add(q ? "relative_path" : MediaStore.Audio.Media.DATA);
                if (g) cols.add("genre");
                cu = c.getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cols.toArray(new String[0]),
                        "is_ringtone = 0 AND is_notification = 0 AND is_alarm = 0", null, null);
                while (cu != null && cu.moveToNext()) {
                    String name = cu.getString(6);
                    boolean ff = ffName(name);
                    long dur = cu.getLong(5);
                    // 256: audio share tersimpan (Music/NovarioN) boleh <10 dtk (klip TikTok/IG)
                    boolean nv256 = false;
                    try { String rp = q ? cu.getString(9) : cu.getString(9); nv256 = rp != null && rp.replace('\\', '/').contains("NovarioN"); } catch (Throwable ignored) {}
                    if (!ff && !nv256 && (cu.getInt(8) == 0 || dur < 10000)) continue;   // voice notes, ringtones, short clips
                    if (!ff && nv256 && dur <= 0) continue;
                    String folder;
                    if (q) folder = Nv149LmPure.folderOf(cu.getString(9));
                    else { String d = cu.getString(9); folder = d == null ? "/" : Nv149LmPure.folderOf(Nv149LmPure.parentPath(d.replaceFirst("^/storage/emulated/0/", ""))); }
                    all.add(folder);
                    if (!chosen.isEmpty() && !inChosen(folder, chosen)) continue;
                    Song s = new Song();
                    s.msId = cu.getLong(0);
                    s.name = name;
                    // 257 fix macet-macetan: .m4a di folder NovarioN hasil
                    // share/unduh kita AAC biasa (bukan ALAC) -> LOCAL_
                    // (content:// + cache player), bukan nvl:m: jalur
                    // FFmpeg/ALAC. Sniff ALAC dulu; ALAC asli tetap nvl:m:.
                    // .m4a folder lain tidak berubah (bisa ALAC iTunes).
                    boolean alac = alacExt(name) && (!nv256 || isAlac(c, s.msId, name, cu.getLong(7)));
                    s.id = ff || alac ? Nv149LmPure.idMs(s.msId) : "LOCAL_" + s.msId;
                    s.title = cu.getString(1); s.artist = cu.getString(2); s.album = cu.getString(3); s.albumId = cu.getLong(4);
                    s.durMs = dur; s.size = cu.getLong(7); s.folder = folder;
                    if (g) s.genre = cu.getString(10);
                    if (s.title == null || s.title.length() == 0) s.title = Nv149LmPure.titleFromFile(name);
                    apply(ovr, s);
                    if (!hidden252.contains(s.id)) out.add(s);   // 252
                }
            } catch (Throwable t) { Log.w(TAG, "mediastore", t); }
            finally { if (cu != null) cu.close(); }
        }
        // extra folders (SAF)
        for (String tree : Nv149LmStore.list(c, "trees")) {
            try { scanTree(c, Uri.parse(tree), out, ovr, all, hidden252); } catch (Throwable t) { Log.w(TAG, "tree", t); }   // 252
        }
        foldersOut.addAll(all);
        Collections.sort(out, BY_TITLE);
        return out;
    }

    static boolean inChosen(String folder, Set<String> chosen) {
        for (String f : chosen) if (folder.equals(f) || folder.startsWith(f + "/")) return true;
        return false;
    }

    static boolean ffName(String name) { try { return Nv149Ff.handles(name == null ? "" : name); } catch (Throwable t) { return false; } }

    static final java.util.Map<Long, Boolean> ALAC_CACHE = new HashMap<Long, Boolean>();

    /** Sniff ALAC satu file MediaStore (scan thread IO saja); ragu/gagal -> true (jalur lama aman). */
    static boolean isAlac(Context c, long msId, String name, long size) {
        long key = msId * 1000003L + size;
        synchronized (ALAC_CACHE) {
            Boolean b = ALAC_CACHE.get(key);
            if (b != null) return b;
        }
        boolean r = true;
        Nv149Ra ra = null;
        try {
            ra = Nv149LmSrc.fd(c, android.content.ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, msId), name);
            r = Nv149Ff.handles(ra);
        } catch (Throwable ignored) {
        } finally { if (ra != null) try { ra.close(); } catch (Throwable ignored) {} }
        synchronized (ALAC_CACHE) { if (ALAC_CACHE.size() > 512) ALAC_CACHE.clear(); ALAC_CACHE.put(key, r); }
        return r;
    }

    static boolean alacExt(String name) {
        String e = Nv149LmPure.ext(name);
        return e.equals("m4a") || e.equals("caf") || e.equals("alac");
    }

    static boolean playable(String name) { return Nv149LmPure.playableExt(Nv149LmPure.ext(name)) || ffName(name); }

    static void apply(JSONObject ovr, Song s) {
        JSONObject o = ovr.optJSONObject(s.id);
        if (o == null) return;
        if (o.has("t")) s.title = o.optString("t");
        if (o.has("a")) s.artist = o.optString("a");
        if (o.has("l")) s.album = o.optString("l");
        s.edited = true;
    }

    static final Comparator<Song> BY_TITLE = new Comparator<Song>() {
        public int compare(Song a, Song b) { return Nv149LmPure.NATURAL.compare(a.title == null ? "" : a.title, b.title == null ? "" : b.title); }
    };

    // ------------------------------------------------------------------- SAF folders (cached tags per document)
    static void scanTree(Context c, Uri tree, List<Song> out, JSONObject ovr, Set<String> all, Set<String> hidden252) {   // 252
        JSONObject cache = tagCache(c);
        String rootDoc = DocumentsContract.getTreeDocumentId(tree);
        String rootLabel = "SAF:" + Nv149LmPure.fileName(rootDoc.replace(':', '/'));
        ArrayList<String[]> stack = new ArrayList<String[]>();
        stack.add(new String[]{rootDoc, rootLabel});
        int guard = 0;
        boolean changed = false;
        while (!stack.isEmpty() && guard++ < 5000) {
            String[] cur = stack.remove(stack.size() - 1);
            Uri ch = DocumentsContract.buildChildDocumentsUriUsingTree(tree, cur[0]);
            Cursor cu = null;
            try {
                cu = c.getContentResolver().query(ch, new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE, DocumentsContract.Document.COLUMN_LAST_MODIFIED}, null, null, null);
                while (cu != null && cu.moveToNext()) {
                    String doc = cu.getString(0), name = cu.getString(1), mime = cu.getString(2);
                    if (name == null || name.startsWith(".")) continue;
                    if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) { stack.add(new String[]{doc, cur[1] + "/" + name}); continue; }
                    if (!playable(name)) continue;
                    Uri u = DocumentsContract.buildDocumentUriUsingTree(tree, doc);
                    Song s = new Song();
                    s.id = Nv149LmPure.idDoc(u.toString());
                    s.name = name; s.size = cu.getLong(3); s.folder = cur[1];
                    all.add(cur[1]);
                    String key = s.id + "|" + s.size + "|" + cu.getLong(4);
                    JSONObject t = cache.optJSONObject(key);
                    if (t == null) {
                        t = new JSONObject();
                        try {
                            MediaMetadataRetriever r = new MediaMetadataRetriever();
                            try { r.setDataSource(c, u); fill(r, t, s.id, c); } finally { try { r.release(); } catch (Throwable ignored) {} }
                        } catch (Throwable e) { Log.w(TAG, "saf tags " + name + ": " + e.getClass().getSimpleName()); }
                        try { cache.put(key, t); changed = true; } catch (Throwable ignored) {}
                    }
                    fromTags(s, t);
                    apply(ovr, s);
                    if (!hidden252.contains(s.id)) out.add(s);   // 252
                }
            } catch (Throwable e) { Log.w(TAG, "saf list", e); }
            finally { if (cu != null) cu.close(); }
        }
        if (changed) saveTagCache(c, cache);
    }

    // =================================================================== tags + covers
    static JSONObject TAGS;

    static synchronized JSONObject tagCache(Context c) {
        if (TAGS != null) return TAGS;
        try {
            File f = new File(c.getFilesDir(), "nv149_lm_tags.json");
            if (f.exists()) { byte[] b = java.nio.file.Files.readAllBytes(f.toPath()); TAGS = new JSONObject(new String(b, "UTF-8")); }
        } catch (Throwable t) { Log.w(TAG, "tags load", t); }
        if (TAGS == null) TAGS = new JSONObject();
        return TAGS;
    }

    static synchronized void saveTagCache(Context c, JSONObject o) {
        try {
            File f = new File(c.getFilesDir(), "nv149_lm_tags.json"), tmp = new File(c.getFilesDir(), "nv149_lm_tags.tmp");
            FileOutputStream fo = new FileOutputStream(tmp);
            try { fo.write(o.toString().getBytes("UTF-8")); } finally { fo.close(); }
            if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f); }
        } catch (Throwable t) { Log.w(TAG, "tags save", t); }
    }

    /** Reads tags (+ embedded cover → cache file) from MMR into t: t a l g d c. */
    static void fill(MediaMetadataRetriever r, JSONObject t, String id, Context c) throws Exception {
        put(t, "t", r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE));
        String ar = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
        if (ar == null) ar = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST);
        put(t, "a", ar);
        put(t, "l", r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM));
        put(t, "g", r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE));
        put(t, "d", r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
        byte[] pic = r.getEmbeddedPicture();
        if (pic != null && pic.length > 0) {
            File f = coverFile(c, id);
            try {
                Bitmap bm = decodeSmall(pic, 600);
                if (bm != null) { FileOutputStream o = new FileOutputStream(f); try { bm.compress(Bitmap.CompressFormat.JPEG, 88, o); } finally { o.close(); } t.put("c", 1); }
            } catch (Throwable e) { Log.w(TAG, "cover save", e); }
        }
    }

    static void put(JSONObject t, String k, String v) throws Exception { if (v != null && v.trim().length() > 0) t.put(k, v.trim()); }

    static void fromTags(Song s, JSONObject t) {
        String ti = t.optString("t", null);
        s.title = ti != null && ti.length() > 0 ? ti : Nv149LmPure.titleFromFile(s.name);
        s.artist = t.optString("a", null); s.album = t.optString("l", null); s.genre = t.optString("g", null);
        try { s.durMs = Long.parseLong(t.optString("d", "0")); } catch (NumberFormatException e) { s.durMs = 0; }
        if (t.optInt("c", 0) == 1) s.cover = "file://" + coverFile(Nv120.ctx(), s.id).getAbsolutePath();
    }

    static Bitmap decodeSmall(byte[] b, int max) {
        android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        android.graphics.BitmapFactory.decodeByteArray(b, 0, b.length, o);
        int s = 1;
        while (o.outWidth / (s * 2) >= max && o.outHeight / (s * 2) >= max) s *= 2;
        o.inJustDecodeBounds = false; o.inSampleSize = s;
        return android.graphics.BitmapFactory.decodeByteArray(b, 0, b.length, o);
    }

    static File coverDir(Context c) { File d = new File(c.getCacheDir(), "nv149_lm_cov"); d.mkdirs(); return d; }

    static File coverFile(Context c, String id) {
        return new File(coverDir(c), Integer.toHexString(id.hashCode()) + "_" + Integer.toHexString(id.length()) + ".jpg");
    }

    /** Cover url of a song (file://…) or null; device songs: MediaStore thumbnail / embedded art, cached. Off main thread. */
    static String cover(Context c, Song s) {
        if (s.cover != null) return s.cover.length() == 0 ? null : s.cover;
        File f = coverFile(c, s.id), none = new File(f.getPath() + ".none");
        if (f.exists()) return s.cover = "file://" + f.getAbsolutePath();
        if (none.exists() || s.msId < 0) { s.cover = ""; return null; }
        try {
            Uri u = android.content.ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, s.msId);
            Bitmap bm = null;
            if (Build.VERSION.SDK_INT >= 29) {
                try { bm = c.getContentResolver().loadThumbnail(u, new android.util.Size(512, 512), null); } catch (Throwable ignored) {}
            }
            if (bm == null) {
                MediaMetadataRetriever r = new MediaMetadataRetriever();
                try { r.setDataSource(c, u); byte[] p = r.getEmbeddedPicture(); if (p != null) bm = decodeSmall(p, 600); }
                finally { try { r.release(); } catch (Throwable ignored) {} }
            }
            if (bm != null) {
                FileOutputStream o = new FileOutputStream(f);
                try { bm.compress(Bitmap.CompressFormat.JPEG, 88, o); } finally { o.close(); }
                return s.cover = "file://" + f.getAbsolutePath();
            }
            none.createNewFile();
        } catch (Throwable t) { Log.w(TAG, "cover " + s.id + ": " + t.getClass().getSimpleName()); }
        s.cover = "";
        return null;
    }

    /** Tags of a server file, read from the stream (MediaDataSource over Nv149Ra), cached by id+size. NET thread. */
    static JSONObject netTags(Context c, String id, long size, Nv149LmNet.Client cl, String path) {
        JSONObject cache = tagCache(c);
        String key = id + "|" + size;
        JSONObject t = cache.optJSONObject(key);
        if (t != null) return t;
        t = new JSONObject();
        Nv149Ra ra = null;
        try {
            ra = cl.open(path);
            final Nv149Ra src = ra;
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            try {
                r.setDataSource(new MediaDataSource() {
                    public int readAt(long pos, byte[] b, int off, int len) throws IOException { return src.read(pos, b, off, len); }
                    public long getSize() throws IOException { return src.length(); }
                    public void close() {}
                });
                fill(r, t, id, c);
            } finally { try { r.release(); } catch (Throwable ignored) {} }
        } catch (Throwable e) { Log.w(TAG, "net tags: " + e.getClass().getSimpleName()); }
        finally { if (ra != null) ra.close(); }
        try { cache.put(key, t); } catch (Throwable ignored) {}
        return t;
    }

    // =================================================================== groupings
    static Map<String, List<Song>> group(List<Song> l, int by) {
        Map<String, List<Song>> m = new LinkedHashMap<String, List<Song>>();
        for (Song s : l) {
            String k = by == 1 ? s.albumLabel() : by == 2 ? s.artistLabel() : by == 3 ? s.folder : (s.genre == null || s.genre.length() == 0 ? null : s.genre);
            if (k == null) continue;
            List<Song> g = m.get(k);
            if (g == null) { g = new ArrayList<Song>(); m.put(k, g); }
            g.add(s);
        }
        List<String> keys = new ArrayList<String>(m.keySet());
        Collections.sort(keys, Nv149LmPure.NATURAL);
        Map<String, List<Song>> out = new LinkedHashMap<String, List<Song>>();
        for (String k : keys) out.put(k, m.get(k));
        return out;
    }

    static boolean hasGenre(List<Song> l) { for (Song s : l) if (s.genre != null && s.genre.length() > 0) return true; return false; }

    /** Duplicate groups (same title + artist, durations within 2 s), each sorted, biggest file first. */
    static List<List<Song>> duplicates(List<Song> l) {
        List<String> t = new ArrayList<String>(), a = new ArrayList<String>();
        List<Long> d = new ArrayList<Long>();
        for (Song s : l) { t.add(s.title); a.add(s.artist); d.add(s.durMs); }
        List<List<Song>> out = new ArrayList<List<Song>>();
        for (List<Integer> g : Nv149LmPure.duplicates(t, a, d)) {
            List<Song> x = new ArrayList<Song>();
            for (int i : g) x.add(l.get(i));
            out.add(x);
        }
        return out;
    }

    // =================================================================== playback
    static MediaMetadata md(Song s) {
        List<MediaMetadata.Artist> ar = new ArrayList<MediaMetadata.Artist>();
        if (s.artist != null && s.artist.length() > 0 && !"<unknown>".equals(s.artist)) ar.add(new MediaMetadata.Artist(null, s.artist));
        String thumb = s.cover != null && s.cover.length() > 0 ? s.cover : null;
        return new MediaMetadata(s.id, s.title == null ? s.name : s.title, ar, s.durMs > 0 ? (int) (s.durMs / 1000) : -1, thumb, null,
                (String) null, (String) null, false, (String) null, (String) null, (String) null, false, (String) null);
    }

    /** Resolves covers (IO thread), then starts the real player queue on the main thread. */
    static void play(final String title, final List<Song> l, final int start, final boolean shuffle, final int mode) {
        final Context c = Nv120.ctx();
        if (c == null || l.isEmpty()) return;
        IO.execute(new Runnable() { public void run() {
            final List<MediaMetadata> mds = new ArrayList<MediaMetadata>();
            int i = 0;
            for (Song s : l) {
                if (i++ < 300) try { cover(c, s); } catch (Throwable ignored) {}   // big folders: first 300 get art now
                mds.add(md(s));
            }
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (mode == 1) Nv120.playNext(mds);
                else if (mode == 2) Nv120.addQueue(mds);
                else Nv120.playAll(title, mds, start, shuffle);
            }});
        }});
    }

    // =================================================================== auto refresh
    static ContentObserver OBS;
    static final Runnable DEBOUNCED = new Runnable() { public void run() { Context c = Nv120.ctx(); if (c != null) reload(c); } };

    static synchronized void observe(final Context c) {
        if (OBS != null || !hasPerm(c)) return;
        try {
            OBS = new ContentObserver(NvUtil.MAIN) {
                @Override public void onChange(boolean self) {
                    dirty = true;
                    NvUtil.MAIN.removeCallbacks(DEBOUNCED);
                    NvUtil.MAIN.postDelayed(DEBOUNCED, 3000);
                }
            };
            c.getContentResolver().registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, OBS);
        } catch (Throwable t) { Log.w(TAG, "observe", t); OBS = null; }
    }

    /** Pindai ulang: asks MediaStore to rescan the music folders, forgets cached SAF tags, reloads. */
    static void rescan(final Context c0) {
        final Context c = c0.getApplicationContext();
        IO.execute(new Runnable() { public void run() {
            try {
                synchronized (Nv149LmLib.class) { TAGS = new JSONObject(); }
                new File(c.getFilesDir(), "nv149_lm_tags.json").delete();
                File[] cov = coverDir(c).listFiles();
                if (cov != null) for (File f : cov) if (f.getName().endsWith(".none")) f.delete();
                List<String> paths = new ArrayList<String>();
                File root = android.os.Environment.getExternalStorageDirectory();
                for (String d : new String[]{"Music", "Download", "Downloads"}) { File f = new File(root, d); if (f.isDirectory()) collect(f, paths, 0); }
                if (!paths.isEmpty()) android.media.MediaScannerConnection.scanFile(c, paths.toArray(new String[0]), null, null);
            } catch (Throwable t) { Log.w(TAG, "rescan", t); }
            Nv149LmDs.flush();
            reload(c);
        }});
    }

    static void collect(File d, List<String> out, int depth) {
        if (depth > 6 || out.size() > 4000) return;
        File[] fs = d.listFiles();   // may be null on Android 11+ without all-files access: then MediaStore's own scan counts
        if (fs == null) return;
        for (File f : fs) {
            if (f.getName().startsWith(".")) continue;
            if (f.isDirectory()) collect(f, out, depth + 1);
            else if (playable(f.getName())) out.add(f.getAbsolutePath());
        }
    }

    static String ellip(String s, int n) { return s == null ? "" : s.length() <= n ? s : s.substring(0, n - 1) + "…"; }

    static String lc(String s) { return s == null ? "" : s.toLowerCase(Locale.ROOT); }

    static Map<String, Integer> counts(List<Song> l) { Map<String, Integer> m = new HashMap<String, Integer>(); for (Song s : l) { Integer v = m.get(s.folder); m.put(s.folder, v == null ? 1 : v + 1); } return m; }
}
