package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Log;
import android.widget.ImageView;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * NovarioN 1.20 vc24 fix 5: playlist covers picked from the gallery are local files
 * ("file:///…/nv_covers/x.jpg?v=<mtime>"). NvUtil.image's network fetcher could not open them (query string, file
 * scheme), so only the placeholder box showed. Local files are decoded here (sampled, off the main thread).
 */
public final class Nv120Img {
    private Nv120Img() {}

    static final String TAG = "Nv120Img";
    static final ExecutorService IO = Executors.newSingleThreadExecutor();
    static final android.util.LruCache<String, Bitmap> MEM = new android.util.LruCache<String, Bitmap>(8 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };

    /** First in NvUtil.image(ImageView, String, int). true = handled here. */
    public static boolean file(final ImageView iv, final String url, final int size) {
        if (iv == null || url == null) return false;
        try { String m157 = Nv157Mode.imgUrl(url, size); if (m157 != null && !m157.equals(url)) { NvUtil.image(iv, m157, size); return true; } } catch (Throwable ignored) {}   // r6-set: Mode thumbnail size (Netral unchanged; mapping is idempotent)
        final String path = path(url);
        if (path == null) return false;
        try {
            iv.setTag(url);
            Bitmap c = MEM.get(url);
            if (c != null) { iv.setImageBitmap(c); return true; }
            iv.setImageDrawable(null);
            IO.execute(new Runnable() { public void run() {
                Bitmap hit = MEM.get(url);   // r14-perf: a twin request may have decoded it while queued
                final Bitmap b = hit != null ? hit : decode(path, size <= 0 ? 512 : size);
                if (b == null) return;
                MEM.put(url, b);
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (url.equals(iv.getTag())) iv.setImageBitmap(b);
                }});
            }});
        } catch (Throwable t) { Log.w(TAG, "file", t); }
        return true;
    }

    static String path(String url) {
        try {
            if (url.startsWith("file://")) {
                String p = Uri.parse(url).getPath();
                return p == null || p.length() == 0 ? null : p;
            }
            if (url.startsWith("/")) {
                int q = url.indexOf('?');
                return q >= 0 ? url.substring(0, q) : url;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    static Bitmap decode(String path, int want) {
        try {
            File f = new File(path);
            if (!f.isFile()) return null;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, o);
            int s = 1;
            int w = Math.max(64, Math.min(want * 2, 1080));
            while (o.outWidth / (s * 2) >= w && o.outHeight / (s * 2) >= w) s *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = s;
            return BitmapFactory.decodeFile(path, o2);
        } catch (Throwable t) { Log.w(TAG, "decode " + path, t); return null; }
    }
}
