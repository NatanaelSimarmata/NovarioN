package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.net.Uri;
import android.util.Log;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import java.io.File;


public final class Nv145ThVid {
    private Nv145ThVid() {}

    static final String TAG_BG = "nv145vid";
    static final int SCRIM = 0x9E000000;

    public static final class VidView extends TextureView implements TextureView.SurfaceTextureListener {
        File file; Uri uri;
        String asset;
        long loopStart, loopEnd;
        boolean parallax;
        boolean crop = true;
        float fy = 0.5f, sy = 0.5f;
        Runnable onFirst;
        MediaPlayer mp;
        Surface surface;
        boolean prepared, first, still;
        int vw, vh;
        float lastPx = -1f;
        final Runnable tick = new Runnable() { public void run() { loopCheck(); } };
        final Matrix fm = new Matrix();

        public VidView(Context c) { super(c); setSurfaceTextureListener(this); setOpaque(false); }

        public void setSource(File f) { file = f; uri = null; asset = null; reopen(); }
        public void setSource(Uri u) { uri = u; file = null; asset = null; reopen(); }

        public void setAsset(String path) { asset = path; file = null; uri = null; reopen(); }
        Runnable onAssetFail;


        public void setWindow(long s, long e) {
            loopStart = Math.max(0, s); loopEnd = e;
            if (mp != null && prepared) { try { mp.seekTo((int) loopStart); if (!still) mp.start(); } catch (Throwable ignored) {} }
            removeCallbacks(tick);
            if (loopEnd > 0) postDelayed(tick, 40);
        }

        void loopCheck() {
            removeCallbacks(tick);
            if (mp == null || loopEnd <= 0) return;


            long delay = 500;
            try {
                if (prepared && !still && getWindowVisibility() == View.VISIBLE && mp.isPlaying()) {
                    int pos = mp.getCurrentPosition();
                    if (pos >= loopEnd - 30 || pos < loopStart - 250) mp.seekTo((int) loopStart);
                    delay = loopEnd - pos > 500 ? 200 : 40;
                }
            } catch (Throwable ignored) {}
            postDelayed(tick, delay);
        }

        void reopen() { release(); SurfaceTexture st = getSurfaceTexture(); if (st != null) open(st); }

        void open(SurfaceTexture st) {
            if (file == null && uri == null && asset == null) return;
            try {
                surface = new Surface(st);
                mp = new MediaPlayer();
                if (asset != null) {
                    android.content.res.AssetFileDescriptor fd = null;
                    try {
                        fd = getContext().getAssets().openFd(asset);
                        mp.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
                    } catch (Throwable t) {
                        Log.w(NvCtx.TAG, "146 asset fd", t);
                        release();
                        if (onAssetFail != null) post(onAssetFail);
                        return;
                    } finally { try { if (fd != null) fd.close(); } catch (Throwable ignored) {} }
                } else if (file != null) mp.setDataSource(file.getPath()); else mp.setDataSource(getContext(), uri);
                mp.setSurface(surface);
                mp.setVolume(0f, 0f);
                mp.setLooping(loopEnd <= 0);
                mp.setOnVideoSizeChangedListener(new MediaPlayer.OnVideoSizeChangedListener() {
                    public void onVideoSizeChanged(MediaPlayer m, int w, int h) { vw = w; vh = h; fit(); }
                });
                mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                    public void onPrepared(MediaPlayer m) {
                        prepared = true;
                        try {
                            if (loopStart > 0) m.seekTo((int) loopStart);
                            if (!still && getWindowVisibility() == View.VISIBLE) m.start();
                            else m.seekTo((int) loopStart);
                        } catch (Throwable ignored) {}
                        if (loopEnd > 0) { removeCallbacks(tick); postDelayed(tick, 40); }
                    }
                });
                mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                    public boolean onError(MediaPlayer m, int what, int extra) { Log.w(NvCtx.TAG, "145 vid err " + what + "/" + extra); return true; }
                });
                mp.prepareAsync();
            } catch (Throwable t) { Log.w(NvCtx.TAG, "145 vid open", t); release(); }
        }

        void release() {
            removeCallbacks(tick);
            prepared = false; first = false;
            try { if (mp != null) mp.release(); } catch (Throwable ignored) {}
            mp = null;
            try { if (surface != null) surface.release(); } catch (Throwable ignored) {}
            surface = null;
        }

        void fit() {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0 || vw <= 0 || vh <= 0) return;
            float P = parallax ? Nv111.P : 0f, px = parallax ? Nv111.px : 0f;
            float tw = w * (1f + P);

            float s = crop ? Math.max(tw / vw, h / (float) vh) : Math.min(w / (float) vw, h / (float) vh);
            float bw = vw * s, bh = vh * s;
            Matrix m = fm;
            m.setScale(bw / w, bh / h);
            float x = crop ? -(bw - w - P * w) / 2f - px * P * w : (w - bw) / 2f;
            float y = (h - bh) / 2f;
            if (crop) { y = sy * h - fy * bh; if (y > 0f) y = 0f; if (y < h - bh) y = h - bh; }
            m.postTranslate(x, y);
            setTransform(m);
            lastPx = px;
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); fit(); }

        @Override protected void onWindowVisibilityChanged(int v) {
            super.onWindowVisibilityChanged(v);
            if (v != View.VISIBLE) removeCallbacks(tick);
            else if (loopEnd > 0) { removeCallbacks(tick); postDelayed(tick, 40); }
            if (mp == null || !prepared) return;
            try { if (v == View.VISIBLE) { if (!still) mp.start(); } else if (mp.isPlaying()) mp.pause(); } catch (Throwable ignored) {}
        }

        @Override protected void onDetachedFromWindow() { release(); super.onDetachedFromWindow(); }

        public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) { open(st); }
        public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) { fit(); }
        public boolean onSurfaceTextureDestroyed(SurfaceTexture st) { release(); return true; }
        public void onSurfaceTextureUpdated(SurfaceTexture st) {
            if (!first) { first = true; if (onFirst != null) try { onFirst.run(); } catch (Throwable ignored) {} }
            if (parallax && Nv111.px != lastPx) fit();
        }
    }


    static void attach(android.app.Activity a, File f, boolean still) {
        try {
            ViewGroup content = (ViewGroup) a.findViewById(android.R.id.content);
            if (content == null) return;
            View old = content.findViewWithTag(TAG_BG);
            if (old != null) {
                if (old.getParent() == content && content.indexOfChild(old) == 0) return;
                ((ViewGroup) old.getParent()).removeView(old);
            }
            final FrameLayout box = new FrameLayout(a);
            box.setTag(TAG_BG);
            box.setClickable(false); box.setFocusable(false);
            box.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            final VidView v = new VidView(a);
            v.parallax = true; v.still = still;
            final View scrim = new View(a);
            scrim.setBackgroundColor(SCRIM);
            scrim.setVisibility(View.INVISIBLE);
            v.onFirst = new Runnable() { public void run() { scrim.setVisibility(View.VISIBLE); } };
            box.addView(v, new FrameLayout.LayoutParams(-1, -1));
            box.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
            content.addView(box, 0, new FrameLayout.LayoutParams(-1, -1));
            v.setSource(f);

            NvUtil.NET.execute(new Runnable() { public void run() {
                final long d = Nv145Trim.durationMs(v.getContext(), Uri.fromFile(v.file));
                if (d > Nv145Trim.MAX_MS + 400) NvUtil.MAIN.post(new Runnable() { public void run() { v.setWindow(0, Nv145Trim.MAX_MS); } });
            }});
        } catch (Throwable t) { Log.w(NvCtx.TAG, "145 vid attach", t); }
    }

    static void remove(android.app.Activity a) {
        try {
            ViewGroup content = (ViewGroup) a.findViewById(android.R.id.content);
            if (content == null) return;
            View old = content.findViewWithTag(TAG_BG);
            if (old != null) ((ViewGroup) old.getParent()).removeView(old);
        } catch (Throwable ignored) {}
    }
}
