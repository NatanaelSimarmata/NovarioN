package com.novarion.app.nv;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * r6-mp: saves an Android Motion Photo ("Live Photo" chip in Poster) = JPEG still + XMP + appended MP4 (with its audio if it has one) into
 * Pictures/NovarioN as image/jpeg "NovarioN_<ts>.MP.jpg". Same storage path/permission logic as Nv131Poster.saveImage (no new permission).
 * Call from a background thread (the poster export Job). Returns the gallery Uri (content:// on Android 10+, file:// on 8–9) or null on failure.
 */
public final class Nv157Mp {
    private Nv157Mp() {}

    /** Long side cap of the still JPEG (the video keeps the size chosen by the export). */
    static final int STILL_MAX = 2160;
    static final int JPEG_Q = 92;

    /** API for ps (Poster). displayName is only used for the log/title; the file name follows the Motion Photo convention. */
    public static Uri save(Activity a, File mp4, Bitmap still, long stillUs, String displayName) {
        return save(a == null ? null : a.getApplicationContext(), mp4, still, stillUs, displayName);
    }

    /** Same without a still time (reader uses the middle of the video, -1 = unset per the spec). */
    public static Uri save(Activity a, File mp4, Bitmap still, String displayName) {
        return save(a, mp4, still, -1L, displayName);
    }

    public static Uri save(Context c, File mp4, Bitmap still, long stillUs, String displayName) {
        if (c == null || mp4 == null || still == null || still.isRecycled()) return null;
        File tmp = null;
        try {
            if (!Nv157MpPure.mp4Ok(mp4)) return null;
            byte[] jpeg = jpeg(still);
            tmp = new File(c.getCacheDir(), "nv157mp-" + System.currentTimeMillis() + ".jpg");
            OutputStream o = new FileOutputStream(tmp);
            try { Nv157MpPure.write(jpeg, mp4, stillUs, o); } finally { o.close(); }
            return store(c, tmp, Nv157MpPure.fileName(System.currentTimeMillis(), null));
        } catch (Throwable e) {
            try { android.util.Log.w("Nv157Mp", "save failed " + (displayName == null ? "" : displayName), e); } catch (Throwable ignored) {}
            return null;
        } finally { if (tmp != null) tmp.delete(); }
    }

    static byte[] jpeg(Bitmap b) {
        Bitmap s = b;
        int w = b.getWidth(), h = b.getHeight(), mx = Math.max(w, h);
        if (mx > STILL_MAX) {
            float k = STILL_MAX / (float) mx;
            s = Bitmap.createScaledBitmap(b, Math.max(1, Math.round(w * k)), Math.max(1, Math.round(h * k)), true);
        }
        ByteArrayOutputStream o = new ByteArrayOutputStream(1 << 20);
        s.compress(Bitmap.CompressFormat.JPEG, JPEG_Q, o);
        if (s != b) s.recycle();
        return o.toByteArray();
    }

    static Uri store(Context c, File f, String disp) throws Exception {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, disp);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/NovarioN");
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri u = cr.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
            if (u == null) throw new Exception("INSERT");
            try {
                copy(f, cr.openOutputStream(u));
                ContentValues dn = new ContentValues(); dn.put(MediaStore.MediaColumns.IS_PENDING, 0);
                cr.update(u, dn, null, null);
                return u;
            } catch (Exception e) { try { cr.delete(u, null, null); } catch (Throwable ignored) {} throw e; }
        }
        // Android 8–9: public Pictures/NovarioN when storage access was granted, else the app's own Pictures folder (as Nv131Poster.saveImage)
        File dir;
        if (c.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") == android.content.pm.PackageManager.PERMISSION_GRANTED)
            dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "NovarioN");
        else dir = new File(c.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "NovarioN");
        dir.mkdirs();
        File dst = new File(dir, disp);
        copy(f, new FileOutputStream(dst));
        try { android.media.MediaScannerConnection.scanFile(c, new String[]{dst.getAbsolutePath()}, new String[]{"image/jpeg"}, null); } catch (Throwable ignored) {}
        return Uri.fromFile(dst);
    }

    static void copy(File f, OutputStream o) throws Exception {
        if (o == null) throw new Exception("STREAM");
        java.io.InputStream i = new java.io.FileInputStream(f);
        try { byte[] b = new byte[65536]; int n; while ((n = i.read(b)) > 0) o.write(b, 0, n); } finally { i.close(); o.close(); }
    }
}
