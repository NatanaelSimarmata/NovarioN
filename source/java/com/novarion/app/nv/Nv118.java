package com.novarion.app.nv;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.webkit.MimeTypeMap;
import androidx.media3.datasource.cache.SimpleCache;
import androidx.media3.datasource.cache.SimpleCacheSpan;
import androidx.media3.exoplayer.offline.Download;
import com.metrolist.music.playback.DownloadUtil;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * NovarioN 1.18 — one copy routine for "Save to device" (song menu) and Smart Downloads (Penyimpanan Internal).
 *
 * Root cause (1.17 and the stock exporter): the file was named "….webm". Android's MediaProvider derives the
 * MIME type from the extension (.webm -> video/webm) and refuses video/* in the Audio collection, so the insert
 * into Music/NovarioN failed; the stock exporter then fell back to Download/NovarioN. Fix: WebM/Opus audio gets an
 * extension the phone maps to audio/* (.weba -> audio/webm, else .mka -> audio/x-matroska; WebM is Matroska).
 * Everything goes to Music/NovarioN; an existing file with the same name is skipped (no "(1)" copies).
 */
public final class Nv118 {
    private Nv118() {}

    static final String TAG = "NovarioN";
    static final String DIR = "Music/NovarioN";
    public static final int SAVED = 1, EXISTS = 0;

    static boolean audioExt(String e) {
        try {
            String m = MimeTypeMap.getSingleton().getMimeTypeFromExtension(e);
            return m != null && m.startsWith("audio/");
        } catch (Throwable t) { return false; }
    }

    static String mimeOf(String e, String fallback) {
        try {
            String m = MimeTypeMap.getSingleton().getMimeTypeFromExtension(e);
            if (m != null && m.startsWith("audio/")) return m;
        } catch (Throwable ignored) {}
        return fallback;
    }

    /** Candidate extensions for a container, best first; each maps to an audio/* MIME on this phone. */
    static List<String> exts(String kind) {
        List<String> out = new ArrayList<String>();
        if ("webm".equals(kind)) {
            if (audioExt("weba")) out.add("weba");
            if (audioExt("mka")) out.add("mka");
            if (out.isEmpty()) out.add("mka");
        } else if ("ogg".equals(kind)) { out.add("ogg"); }
        else out.add(kind);
        return out;
    }

    static String sniff(File f) {
        byte[] h = new byte[12];
        try { InputStream in = new FileInputStream(f); try { in.read(h); } finally { in.close(); } } catch (Throwable t) { return "m4a"; }
        if ((h[0] & 0xFF) == 0x1A && (h[1] & 0xFF) == 0x45 && (h[2] & 0xFF) == 0xDF && (h[3] & 0xFF) == 0xA3) return "webm";
        if (h[4] == 'f' && h[5] == 't' && h[6] == 'y' && h[7] == 'p') return "m4a";
        if (h[0] == 'O' && h[1] == 'g' && h[2] == 'g') return "ogg";
        if (h[0] == 'I' && h[1] == 'D' && h[2] == '3') return "mp3";
        return "m4a";
    }

    static String baseMime(String kind) {
        if ("webm".equals(kind)) return "audio/webm";
        if ("ogg".equals(kind)) return "audio/ogg";
        if ("mp3".equals(kind)) return "audio/mpeg";
        return "audio/mp4";
    }

    /** Fully cached contiguous span files of a download, or null. */
    static List<File> spans(SimpleCache cache, String key) {
        if (cache == null || key == null) return null;
        TreeSet set;
        try { set = cache.getCachedSpans(key); } catch (Throwable t) { return null; }
        if (set == null || set.isEmpty()) return null;
        List<File> files = new ArrayList<File>();
        long pos = 0;
        for (Object o : set) {
            SimpleCacheSpan s = (SimpleCacheSpan) o;
            if (!s.isCached || s.file == null || s.position != pos) return null;
            files.add(s.file);
            pos += s.length;
        }
        return pos > 0 ? files : null;
    }

    static boolean exists(ContentResolver cr, String name) {
        Cursor c = null;
        try {
            c = cr.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, new String[]{"_id"},
                    "relative_path=? AND _display_name=?", new String[]{DIR + "/", name}, null);
            return c != null && c.moveToFirst();
        } catch (Throwable t) { return false; }
        finally { if (c != null) c.close(); }
    }

    /** Copy one finished download to Music/NovarioN. Returns SAVED or EXISTS; throws on failure. */
    public static int copy(Context ctx, SimpleCache cache, Download d) throws Exception {
        String id = d.request.id;
        List<File> files = spans(cache, id);
        if (files == null && d.request.customCacheKey != null) files = spans(cache, d.request.customCacheKey);
        if (files == null) throw new Exception("NOT_CACHED " + id);
        String kind = sniff(files.get(0));
        String[] meta = Nv105Dl.songMeta(ctx, id);
        String base = Nv105Dl.clean((meta[1] != null && meta[1].length() > 0 ? meta[1] + " - " : "") + meta[0]);
        if (base.length() > 120) base = base.substring(0, 120).trim();
        if (base.length() == 0) base = "NovarioN " + Nv105Dl.clean(id);

        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = ctx.getContentResolver();
            Exception last = null;
            for (String ext : exts(kind)) {
                String name = base + "." + ext;
                if (exists(cr, name)) { Log.i(TAG, "118 save exists " + name); return EXISTS; }
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                v.put(MediaStore.MediaColumns.MIME_TYPE, mimeOf(ext, baseMime(kind)));
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, DIR);
                v.put(MediaStore.MediaColumns.TITLE, meta[0]);
                if (meta[1] != null) v.put("artist", meta[1]);
                v.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri uri;
                try { uri = cr.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, v); }
                catch (Exception e) { Log.w(TAG, "118 insert ." + ext, e); last = e; continue; }
                if (uri == null) { last = new Exception("insert null ." + ext); continue; }
                try {
                    OutputStream out = cr.openOutputStream(uri);
                    if (out == null) throw new java.io.IOException("Cannot open the output file");
                    try { Nv105Dl.copy(files, out); } finally { out.close(); }
                    ContentValues v2 = new ContentValues();
                    v2.put(MediaStore.MediaColumns.IS_PENDING, 0);
                    cr.update(uri, v2, null, null);
                    Log.i(TAG, "118 saved " + DIR + "/" + name);
                    return SAVED;
                } catch (Exception e) {
                    try { cr.delete(uri, null, null); } catch (Throwable ignored) {}
                    throw e;
                }
            }
            throw last != null ? last : new Exception("no audio extension");
        } else {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "NovarioN");
            if (!dir.exists() && !dir.mkdirs()) throw new java.io.IOException("mkdirs");
            String ext = exts(kind).get(0);
            File f = new File(dir, base + "." + ext);
            if (f.exists()) return EXISTS;
            try {
                OutputStream out = new FileOutputStream(f);
                try { Nv105Dl.copy(files, out); } finally { out.close(); }
                MediaScannerConnection.scanFile(ctx, new String[]{f.getPath()}, new String[]{mimeOf(ext, baseMime(kind))}, null);
                return SAVED;
            } catch (Exception e) { f.delete(); throw e; }
        }
    }

    static Download find(DownloadUtil u, String id) {
        try {
            for (Object o : new ArrayList<Object>(u.downloadManager.downloads)) {
                Download d = (Download) o;
                if (id.equals(d.request.id)) return d;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    /** Song menu "Save to device" (replaces DownloadExporter.export in SongMenu). Returns Unit or Result.Failure. */
    public static Object save(Context ctx, DownloadUtil u, String id) {
        try {
            if (u == null) u = Nv105Dl.util();
            if (u == null || u.downloadManager == null || id == null) throw new Exception("NO_UTIL");
            Download d = find(u, id);
            if (d == null || d.state != 3) throw new Exception("NOT_DOWNLOADED");
            Context c = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
            copy(c, u.downloadCache, d);
            return kotlin.Unit.INSTANCE;
        } catch (Throwable t) {
            Log.w(TAG, "118 save to device", t);
            try { // kotlin.Result$Failure (javac can't see the nested class in cp.jar)
                return Class.forName("kotlin.Result$Failure").getDeclaredConstructor(Throwable.class).newInstance(t);
            } catch (Throwable e) { return new Exception("save failed"); }
        }
    }
}
