package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


final class Nv152VtMedia {
    static final String TAG = "Nv152VtMedia";

    static final class Item {
        final String key; final Uri u; final boolean video;
        volatile Bitmap still;
        volatile long durMs;
        volatile int frames;
        volatile boolean failed, loading;

        volatile long want = -1, have = -1; volatile Bitmap cur;
        Item(String key, Uri u, boolean video) { this.key = key; this.u = u; this.video = video; }
    }

    final Context c;
    final Map<String, Item> items = new HashMap<String, Item>();
    volatile Runnable onChange;
    volatile boolean closed;
    int maxSide = 1280, prevSide = 640;

    Nv152VtMedia(Context c) { this.c = c.getApplicationContext(); }


    synchronized Item get(final Nv152VtMed m, final int maxPx) {
        if (m == null || m.u == null) return null;
        String k = m.key() + (m.video ? "#v" : "#p");
        Item it = items.get(k);
        if (it != null) return it;
        final Item n = new Item(k, m.u, m.video);
        items.put(k, n);
        n.loading = true;
        LOAD.execute(new Runnable() { public void run() {
            try {
                if (n.video) loadVideo(n, maxPx); else n.still = fit(Nv122Ui.loadPhoto(c, n.u, maxPx), maxPx);
                if (n.still == null) n.failed = true;
            } catch (Throwable e) { n.failed = true; Log.w(TAG, "load", e); }
            n.loading = false;
            Runnable r = onChange; if (r != null && !closed) NvUtil.MAIN.post(r);
        }});
        return it == null ? n : it;
    }

    static final java.util.concurrent.ExecutorService LOAD = java.util.concurrent.Executors.newSingleThreadExecutor();

    void loadVideo(Item n, int maxPx) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(c, n.u);
            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            n.durMs = d == null ? 0 : Long.parseLong(d);
            if (Build.VERSION.SDK_INT >= 28) {
                String fc = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT);
                try { n.frames = fc == null ? 0 : Integer.parseInt(fc); } catch (Throwable ignored) {}
            }
            n.still = frameAt(r, 0, maxPx, false);
        } catch (Throwable e) { Log.w(TAG, "video", e); }
        finally { try { r.release(); } catch (Throwable ignored) {} }
    }


    static Bitmap fit(Bitmap b, int max) {
        if (b == null) return null;
        int w = b.getWidth(), h = b.getHeight(), m = Math.max(w, h);
        if (m <= max) return b;
        float s = max / (float) m;
        try { return Bitmap.createScaledBitmap(b, Math.max(1, Math.round(w * s)), Math.max(1, Math.round(h * s)), true); }
        catch (Throwable t) { return b; }
    }

    static Bitmap frameAt(MediaMetadataRetriever r, long ms, int max, boolean exact) {
        long us = Math.max(0, ms) * 1000L;
        int opt = exact ? MediaMetadataRetriever.OPTION_CLOSEST : MediaMetadataRetriever.OPTION_CLOSEST_SYNC;
        Bitmap b = null;
        try {
            if (Build.VERSION.SDK_INT >= 27) b = r.getScaledFrameAtTime(us, opt, max, max);
            else b = fit(r.getFrameAtTime(us, opt), max);
        } catch (Throwable e) { Log.w(TAG, "frame", e); }
        if (b == null && exact) try { b = fit(r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC), max); } catch (Throwable ignored) {}
        return b;
    }


    final Map<String, MediaMetadataRetriever> mmr = new HashMap<String, MediaMetadataRetriever>();
    Thread dec;
    final Object lock = new Object();


    Bitmap preview(Item it, long localMs, boolean exact) {
        if (it == null) return null;
        if (!it.video) return it.still;
        long l = Nv152VtPure.loop(localMs, it.durMs);
        if (!exact) l = l / 66 * 66;
        if (it.want != l) {
            it.want = l;
            synchronized (lock) { lock.notifyAll(); }
            ensureThread();
        }
        Bitmap b = it.cur;
        return b != null ? b : it.still;
    }

    void ensureThread() {
        if (dec != null || closed) return;
        dec = new Thread(new Runnable() { public void run() {
            while (!closed) {
                Item todo = null;
                synchronized (Nv152VtMedia.this) {
                    for (Item it : items.values()) if (it.video && it.want >= 0 && it.want != it.have && !it.failed) { todo = it; break; }
                }
                if (todo == null) {
                    synchronized (lock) { try { lock.wait(400); } catch (InterruptedException e) { return; } }
                    continue;
                }
                long w = todo.want;
                try {
                    MediaMetadataRetriever r = mmr.get(todo.key);
                    if (r == null) {
                        if (mmr.size() >= 4) { for (MediaMetadataRetriever x : mmr.values()) try { x.release(); } catch (Throwable ignored) {} mmr.clear(); }
                        r = new MediaMetadataRetriever(); r.setDataSource(c, todo.u); mmr.put(todo.key, r);
                    }
                    Bitmap b = frameAt(r, w, prevSide, true);
                    if (b != null) todo.cur = b;
                } catch (Throwable e) { Log.w(TAG, "preview frame", e); }
                todo.have = w;
                Runnable rr = onChange; if (rr != null && !closed) NvUtil.MAIN.post(rr);
            }
            for (MediaMetadataRetriever x : mmr.values()) try { x.release(); } catch (Throwable ignored) {}
            mmr.clear();
        }}, "nv152-vt-dec");
        dec.setPriority(Thread.MIN_PRIORITY + 1);
        dec.start();
    }

    void close() {
        closed = true;
        synchronized (lock) { lock.notifyAll(); }
        onChange = null;
    }


    static final class Seq {
        final Context c; final Item it; final int max;
        MediaMetadataRetriever r; boolean idxOk = Build.VERSION.SDK_INT >= 28;
        int b0 = -1; Bitmap[] batch; long lastMs = -1; Bitmap last;
        Seq(Context c, Item it, int max) { this.c = c; this.it = it; this.max = max; }

        Bitmap at(long localMs) {
            if (it == null) return null;
            if (!it.video) return it.still;
            long l = Nv152VtPure.loop(localMs, it.durMs);
            if (l == lastMs && last != null) return last;
            try {
                if (r == null) { r = new MediaMetadataRetriever(); r.setDataSource(c, it.u); }
                Bitmap b = null;
                if (idxOk && it.frames > 0) {
                    int fi = Nv152VtPure.frameIndex(l, it.durMs, it.frames);
                    if (batch == null || fi < b0 || fi >= b0 + batch.length) {
                        try {
                            int n = Math.min(6, it.frames - fi);
                            MediaMetadataRetriever.BitmapParams p = new MediaMetadataRetriever.BitmapParams();
                            p.setPreferredConfig(Bitmap.Config.RGB_565);
                            List<Bitmap> got = r.getFramesAtIndex(fi, Math.max(1, n), p);
                            Bitmap[] bb = new Bitmap[got.size()];
                            for (int i = 0; i < bb.length; i++) { Bitmap g = got.get(i); bb[i] = fit(g, max); if (bb[i] != g) g.recycle(); }
                            batch = bb; b0 = fi;
                        } catch (Throwable e) { Log.w(TAG, "frames idx", e); idxOk = false; batch = null; }
                    }
                    if (batch != null && fi - b0 < batch.length) b = batch[fi - b0];
                }
                if (b == null) b = frameAt(r, l, max, true);
                if (b != null) { last = b; lastMs = l; }
            } catch (Throwable e) { Log.w(TAG, "seq", e); }
            return last != null ? last : it.still;
        }

        void release() { try { if (r != null) r.release(); } catch (Throwable ignored) {} r = null; batch = null; }
    }


    static void drawThumb(Canvas c, Bitmap b, RectF r, Paint p) {
        if (b == null) return;
        float s = Math.max(r.width() / b.getWidth(), r.height() / b.getHeight());
        float w = b.getWidth() * s, h = b.getHeight() * s;
        c.save(); c.clipRect(r);
        c.drawBitmap(b, null, new RectF(r.centerX() - w / 2, r.centerY() - h / 2, r.centerX() + w / 2, r.centerY() + h / 2), p);
        c.restore();
    }
}
