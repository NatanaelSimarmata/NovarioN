package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.util.Log;
import android.view.Surface;
import android.view.TextureView;
import java.io.File;

/**
 * NovarioN 1.08 vc45 task 8 (worker pl): muted looping video for the vinyl centre (user's own clip, already ≤ 7.3 s
 * thanks to Nv145Trim). TextureView + android.media.MediaPlayer (no media3 coupling with the music player), centre-crop,
 * paused while the overlay is hidden, released when detached.
 */
final class Nv145PlVid extends TextureView implements TextureView.SurfaceTextureListener {
    static final String TAG = "Nv145Pl";
    MediaPlayer mp;
    Surface surface;
    File file;
    boolean want;     // should be playing (overlay visible)
    volatile boolean frameReady;   // 247: first frame arrived; until then cover fallback shows
    int vw, vh;
    // 305: crop Sampul Kartu (zoom + pusat); bawaan 1 / 0,5 / 0,5 =
    // crop tengah lama persis, tengah Piringan tidak berubah.
    float cropZoom = 1f, cropCx = 0.5f, cropCy = 0.5f;

    void setCrop305(float zoom, float cx, float cy) {
        cropZoom = zoom; cropCx = cx; cropCy = cy;
        crop();
    }

    Nv145PlVid(Context c) {
        super(c);
        setSurfaceTextureListener(this);
        setOpaque(false);
    }

    void setFile(File f) {
        if (f == null ? file == null : (file != null && f.getPath().equals(file.getPath()) && f.lastModified() == stamp)) return;
        file = f; frameReady = false;
        stamp = f == null ? 0 : f.lastModified();
        release();
        if (surface != null) open();
    }
    long stamp;

    void setPlaying(boolean on) {
        want = on;
        try {
            if (mp == null) { if (on && surface != null) open(); return; }
            if (on && !mp.isPlaying()) mp.start();
            else if (!on && mp.isPlaying()) mp.pause();
        } catch (Throwable t) { Log.w(TAG, "vid play", t); }
    }

    void open() {
        if (file == null || !file.exists() || surface == null) return;
        try {
            MediaPlayer m = new MediaPlayer();
            m.setDataSource(file.getPath());
            m.setSurface(surface);
            m.setLooping(true);
            m.setVolume(0f, 0f);
            m.setOnVideoSizeChangedListener(new MediaPlayer.OnVideoSizeChangedListener() {
                public void onVideoSizeChanged(MediaPlayer p, int w, int h) { vw = w; vh = h; crop(); }
            });
            m.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                public void onPrepared(MediaPlayer p) { try { if (want) p.start(); } catch (Throwable ignored) {} }
            });
            m.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                public boolean onError(MediaPlayer p, int what, int extra) { frameReady = false; Log.w(TAG, "vid error " + what + "/" + extra); return true; }
            });
            m.prepareAsync();
            mp = m;
        } catch (Throwable t) { Log.w(TAG, "vid open", t); release(); }
    }

    void crop() {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0 || vw <= 0 || vh <= 0) return;
        // 305: transform murni; zoom 1 pusat 0,5 = crop tengah lama
        float[] tr = Nv305KartuPure.texTransform(w, h, vw, vh, cropZoom, cropCx, cropCy);
        Matrix mx = new Matrix();
        mx.setScale(tr[0], tr[1]);
        mx.postTranslate(tr[2], tr[3]);
        setTransform(mx);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); crop(); }

    void release() {
        MediaPlayer m = mp;
        mp = null;
        if (m != null) { try { m.release(); } catch (Throwable ignored) {} }
    }

    public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
        surface = new Surface(st);
        open();
    }

    public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) { crop(); }

    public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
        release();
        if (surface != null) { try { surface.release(); } catch (Throwable ignored) {} surface = null; }
        return true;
    }

    public void onSurfaceTextureUpdated(SurfaceTexture st) { frameReady = true; }
}
