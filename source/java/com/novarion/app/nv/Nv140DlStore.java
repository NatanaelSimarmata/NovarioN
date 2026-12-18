package com.novarion.app.nv;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 1.03 vc40 (worker "dl") — download storage + index.
 *  App      = app-private  <externalFiles>/Movies/NovarioN (fallback filesDir/yt_dl); plays offline in-app; shareable via the
 *             existing FileProvider (external-path ".").
 *  Movies   = public Movies/NovarioN through MediaStore (API 29+, RELATIVE_PATH, no permission). API 26-28: legacy
 *             public dir only if WRITE_EXTERNAL_STORAGE (maxSdk 28, already in manifest) is already granted, else App.
 *  Index    = filesDir/nv140_dl.json {"items":[...]}; Movies files created by this app are also found by a MediaStore scan.
 */
final class Nv140DlStore {
    private Nv140DlStore() {}

    static final String REL = "Movies/NovarioN";
    static final Object LOCK = new Object();

    static final class Item {
        String id, vid, title, channel, thumbUrl, thumbFile, quality, loc, path, uri, mime; long bytes, ts, durMs; int height;
        JSONObject json() {
            JSONObject o = new JSONObject();
            try {
                o.put("id", id).put("vid", vid).put("title", title).put("channel", channel).put("thumbUrl", thumbUrl).put("thumbFile", thumbFile)
                 .put("quality", quality).put("loc", loc).put("path", path).put("uri", uri).put("mime", mime)
                 .put("bytes", bytes).put("ts", ts).put("durMs", durMs).put("height", height);
            } catch (Throwable ignored) {}
            return o;
        }
        static Item of(JSONObject o) {
            Item i = new Item();
            i.id = s(o, "id"); i.vid = s(o, "vid"); i.title = s(o, "title"); i.channel = s(o, "channel"); i.thumbUrl = s(o, "thumbUrl");
            i.thumbFile = s(o, "thumbFile"); i.quality = s(o, "quality"); i.loc = s(o, "loc"); i.path = s(o, "path"); i.uri = s(o, "uri");
            i.mime = s(o, "mime"); i.bytes = o.optLong("bytes"); i.ts = o.optLong("ts"); i.durMs = o.optLong("durMs"); i.height = o.optInt("height");
            return i;
        }
        boolean movies() { return "movies".equals(loc); }
        File file() { return path == null ? null : new File(path); }
    }

    static String s(JSONObject o, String k) { return o.isNull(k) ? null : o.optString(k, null); }

    // ------------------------------------------------------------------ dirs
    static File appDir(Context c) {
        File d = null;
        try { d = c.getExternalFilesDir(Environment.DIRECTORY_MOVIES); } catch (Throwable ignored) {}
        d = d != null ? new File(d, "NovarioN") : new File(c.getFilesDir(), "yt_dl");
        d.mkdirs();
        return d;
    }

    /** Where Movies downloads are built before being copied into MediaStore. */
    static File workDir(Context c) { File d = new File(appDir(c), ".work"); d.mkdirs(); return d; }

    static File thumbDir(Context c) { File d = new File(c.getFilesDir(), "yt_dl_thumbs"); d.mkdirs(); return d; }

    static File index(Context c) { return new File(c.getFilesDir(), "nv140_dl.json"); }

    static boolean legacyWriteOk(Context c) {
        return Build.VERSION.SDK_INT < 29 && c.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") == PackageManager.PERMISSION_GRANTED;
    }

    /** Can "Internal (Movies)" be used on this device right now? */
    static boolean moviesOk(Context c) { return Build.VERSION.SDK_INT >= 29 || legacyWriteOk(c); }

    static long free(File dir) {
        try { return new android.os.StatFs(dir.getPath()).getAvailableBytes(); } catch (Throwable t) { return Long.MAX_VALUE; }
    }

    static String safeName(String t) {
        if (t == null || t.trim().length() == 0) t = "video";
        t = t.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
        if (t.length() > 80) t = t.substring(0, 80).trim();
        return t;
    }

    static File unique(File dir, String base, String ext) {
        File f = new File(dir, base + "." + ext);
        for (int i = 2; f.exists() && i < 999; i++) f = new File(dir, base + " (" + i + ")." + ext);
        return f;
    }

    // ------------------------------------------------------------------ index
    static List<Item> load(Context c) {
        List<Item> out = new ArrayList<Item>();
        synchronized (LOCK) {
            try {
                File f = index(c);
                if (!f.exists()) return out;
                byte[] b = new byte[(int) f.length()];
                FileInputStream in = new FileInputStream(f);
                try { int o = 0, n; while (o < b.length && (n = in.read(b, o, b.length - o)) > 0) o += n; } finally { in.close(); }
                JSONArray a = new JSONObject(new String(b, "UTF-8")).optJSONArray("items");
                if (a != null) for (int i = 0; i < a.length(); i++) out.add(Item.of(a.getJSONObject(i)));
            } catch (Throwable t) { android.util.Log.w("NovarioN", "140 dl index", t); }
        }
        return out;
    }

    static void save(Context c, List<Item> items) {
        synchronized (LOCK) {
            try {
                JSONArray a = new JSONArray();
                for (Item i : items) a.put(i.json());
                File f = index(c), tmp = new File(f.getPath() + ".tmp");
                java.io.FileOutputStream o = new java.io.FileOutputStream(tmp);
                try { o.write(new JSONObject().put("v", 1).put("items", a).toString().getBytes("UTF-8")); } finally { o.close(); }
                if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f); }
            } catch (Throwable t) { android.util.Log.w("NovarioN", "140 dl save", t); }
        }
    }

    static void add(Context c, Item it) {
        synchronized (LOCK) { List<Item> l = load(c); l.add(0, it); save(c, l); }
    }

    static void remove(Context c, String id) {
        synchronized (LOCK) {
            List<Item> l = load(c);
            for (int i = l.size() - 1; i >= 0; i--) if (id.equals(l.get(i).id)) l.remove(i);
            save(c, l);
        }
    }

    // ------------------------------------------------------------------ publish to Movies/NovarioN
    /** Copies a finished file into Movies/NovarioN; fills it.uri/path. The work file is deleted on success. */
    static boolean publishMovies(Context c, File src, Item it) {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            Uri col = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, src.getName());
            v.put(MediaStore.MediaColumns.MIME_TYPE, it.mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, REL);
            v.put(MediaStore.MediaColumns.TITLE, it.title);
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri u = null;
            try {
                u = cr.insert(col, v);
                if (u == null) return false;
                OutputStream o = cr.openOutputStream(u, "w");
                InputStream in = new FileInputStream(src);
                try { byte[] b = new byte[1 << 16]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); }
                finally { in.close(); o.close(); }
                ContentValues v2 = new ContentValues();
                v2.put(MediaStore.MediaColumns.IS_PENDING, 0);
                cr.update(u, v2, null, null);
                String name = src.getName();
                Cursor q = cr.query(u, new String[]{MediaStore.MediaColumns.DISPLAY_NAME}, null, null, null);
                if (q != null) { try { if (q.moveToFirst()) name = q.getString(0); } finally { q.close(); } }
                it.uri = u.toString();
                it.path = new File(Environment.getExternalStorageDirectory(), REL + "/" + name).getPath();
                src.delete();
                return true;
            } catch (Throwable t) {
                android.util.Log.w("NovarioN", "140 publish", t);
                if (u != null) try { cr.delete(u, null, null); } catch (Throwable ignored) {}
                return false;
            }
        }
        if (!legacyWriteOk(c)) return false;
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "NovarioN");
            dir.mkdirs();
            String n = src.getName(); int d = n.lastIndexOf('.');
            File dst = unique(dir, d > 0 ? n.substring(0, d) : n, d > 0 ? n.substring(d + 1) : "mp4");
            if (!src.renameTo(dst)) {
                InputStream in = new FileInputStream(src); OutputStream o = new java.io.FileOutputStream(dst);
                try { byte[] b = new byte[1 << 16]; int k; while ((k = in.read(b)) > 0) o.write(b, 0, k); } finally { in.close(); o.close(); }
                src.delete();
            }
            it.path = dst.getPath(); it.uri = null;
            try { MediaScannerConnection.scanFile(c, new String[]{dst.getPath()}, new String[]{it.mime}, null); } catch (Throwable ignored) {}
            return true;
        } catch (Throwable t) { android.util.Log.w("NovarioN", "140 publish legacy", t); return false; }
    }

    // ------------------------------------------------------------------ listing
    /** Index items whose file still exists + Movies/NovarioN videos created by this app that are not indexed. Background thread. */
    static List<Item> list(Context c) {
        List<Item> idx = load(c), out = new ArrayList<Item>();
        boolean changed = false;
        Set<String> seen = new HashSet<String>();
        for (Item i : idx) {
            boolean alive;
            if (i.movies() && i.uri != null) alive = uriAlive(c, i.uri);
            else alive = i.file() != null && i.file().exists();
            if (!alive) { changed = true; continue; }
            out.add(i);
            if (i.uri != null) seen.add(i.uri);
            if (i.path != null) seen.add(i.path);
        }
        if (changed) save(c, out);
        Nv140YtDl.gcMeta(c, out); // vc41: drop metadata of downloads removed outside the app
        if (Build.VERSION.SDK_INT >= 29) {
            Cursor q = null;
            try {
                Uri col = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
                q = c.getContentResolver().query(col, new String[]{MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME,
                        MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.MIME_TYPE, MediaStore.MediaColumns.DATE_ADDED, MediaStore.MediaColumns.RELATIVE_PATH},
                        MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?", new String[]{REL + "%"}, MediaStore.MediaColumns.DATE_ADDED + " DESC");
                while (q != null && q.moveToNext()) {
                    Uri u = android.content.ContentUris.withAppendedId(col, q.getLong(0));
                    if (seen.contains(u.toString())) continue;
                    String name = q.getString(1);
                    Item it = new Item();
                    it.id = "ms_" + q.getLong(0); it.loc = "movies"; it.uri = u.toString();
                    String rel = q.getString(5); if (rel == null) rel = REL + "/";
                    it.path = new File(Environment.getExternalStorageDirectory(), rel + name).getPath();
                    if (seen.contains(it.path)) continue;
                    int d = name == null ? -1 : name.lastIndexOf('.');
                    it.title = d > 0 ? name.substring(0, d) : name;
                    it.bytes = q.getLong(2); it.mime = q.getString(3); it.ts = q.getLong(4) * 1000L;
                    out.add(it);
                }
            } catch (Throwable t) { android.util.Log.w("NovarioN", "140 scan", t); }
            finally { if (q != null) try { q.close(); } catch (Throwable ignored) {} }
        }
        java.util.Collections.sort(out, new java.util.Comparator<Item>() {
            public int compare(Item a, Item b) { return a.ts == b.ts ? 0 : (a.ts > b.ts ? -1 : 1); }
        });
        return out;
    }

    static boolean uriAlive(Context c, String uri) {
        Cursor q = null;
        try {
            q = c.getContentResolver().query(Uri.parse(uri), new String[]{MediaStore.MediaColumns._ID}, null, null, null);
            return q != null && q.moveToFirst();
        } catch (Throwable t) { return true; } // unknown -> keep
        finally { if (q != null) try { q.close(); } catch (Throwable ignored) {} }
    }

    // ------------------------------------------------------------------ actions
    /** true = gone. */
    static boolean delete(Context c, Item it) {
        boolean ok = false;
        try {
            if (it.movies() && it.uri != null) {
                try { ok = c.getContentResolver().delete(Uri.parse(it.uri), null, null) > 0; } catch (Throwable t) { android.util.Log.w("NovarioN", "140 del uri", t); }
                if (!ok && it.path != null) { File f = new File(it.path); ok = !f.exists() || f.delete(); }
            } else if (it.path != null) {
                File f = new File(it.path); ok = !f.exists() || f.delete();
                if (it.movies()) try { MediaScannerConnection.scanFile(c, new String[]{it.path}, null, null); } catch (Throwable ignored) {}
            }
            if (ok) {
                if (it.thumbFile != null) try { new File(it.thumbFile).delete(); } catch (Throwable ignored) {}
                if (it.id != null) remove(c, it.id);
                if (it.vid != null) Nv140YtDl.dropMetaIfUnused(c, it.vid); // vc41: metadata + cached images
            }
        } catch (Throwable t) { android.util.Log.w("NovarioN", "140 del", t); }
        return ok;
    }

    static Uri shareUri(Context c, Item it) {
        if (it.uri != null) return Uri.parse(it.uri);
        File f = it.file();
        if (f == null || !f.exists()) return null;
        try { return androidx.core.content.FileProvider.getUriForFile(c, f, c.getPackageName() + ".FileProvider"); }
        catch (Throwable t) {
            try { // filesDir fallback is not in provider_paths -> share a cache copy (cache-path ".")
                File cp = new File(new File(c.getCacheDir(), "share140"), f.getName());
                cp.getParentFile().mkdirs();
                InputStream in = new FileInputStream(f); OutputStream o = new java.io.FileOutputStream(cp);
                try { byte[] b = new byte[1 << 16]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); } finally { in.close(); o.close(); }
                return androidx.core.content.FileProvider.getUriForFile(c, cp, c.getPackageName() + ".FileProvider");
            } catch (Throwable t2) { return null; }
        }
    }

    static Intent viewIntent(Item it) {
        if (it.uri == null) return null;
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(Uri.parse(it.uri), it.mime == null ? "video/*" : it.mime);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return i;
    }
}
