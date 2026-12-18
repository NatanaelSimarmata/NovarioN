package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.SurfaceTexture;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.opengl.EGL14;
import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import android.os.HandlerThread;
import android.util.Log;
import android.view.Surface;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.23 r5 (worker vid): frames of the video OVERLAYS for the MP4 export, as Bitmaps, so the overlays are drawn by
 * the same Canvas renderer as the preview (exact time range, transform, opacity and z-order with photos / texts).
 *
 * Runs on the export thread inside Nv121Export's Frame.draw(), where Nv121Export's EGL context is current: each decoder
 * renders MediaCodec output (SurfaceTexture) into its own small FBO and reads it back (size capped to the overlay's size on
 * the output, never above the source). It only decodes forward; a jump back / far ahead seeks to the previous sync frame.
 * GL state touched here (framebuffer, viewport, program, blend) is restored for Nv121Export (framebuffer 0, viewport W x H).
 * Without a current EGL context a slow MediaMetadataRetriever fallback is used. Decoders are pooled per Uri so a split
 * part 2 (which continues the source time) reuses part 1's decoder.
 */
final class Nv156VidDec implements SurfaceTexture.OnFrameAvailableListener {
    static final String TAG = "Nv156VidDec";

    // ------------------------------------------------------------------ pool (one per export)
    static final class Pool {
        final Context c; final List<Nv156VidDec> all = new ArrayList<Nv156VidDec>();
        final java.util.Map<Integer, Nv156VidDec> byLayer = new java.util.HashMap<Integer, Nv156VidDec>();
        final java.util.Map<Integer, MediaMetadataRetriever> mmr = new java.util.HashMap<Integer, MediaMetadataRetriever>();
        final java.util.Set<Integer> used = new java.util.HashSet<Integer>();
        final java.util.Map<Integer, Bitmap> fbBmp = new java.util.HashMap<Integer, Bitmap>();
        Boolean gl; int vpW, vpH; long lastRel = -1, stepUs = 33333;
        Pool(Context c) { this.c = c; }

        void begin(long rel, int W, int H) {
            used.clear(); vpW = W; vpH = H;
            if (lastRel >= 0 && rel > lastRel) stepUs = Math.max(4000, Math.min(100000, (rel - lastRel) * 1000L));
            lastRel = rel;
            if (gl == null) {
                boolean g = false;
                try { g = EGL14.eglGetCurrentContext() != null && !EGL14.eglGetCurrentContext().equals(EGL14.EGL_NO_CONTEXT); } catch (Throwable ignored) {}
                gl = g;
            }
        }

        /** Frame of layer l at source ms (null = not available; the renderer then shows the thumbnail). */
        Bitmap frame(Nv156VidLay l, long srcMs, int outW, int outH) {
            used.add(l.id);
            if (l.u == null) return null;
            int[] ds = Nv156VidPure.decodeSize(Math.max(1, l.iw), Math.max(1, l.ih), l.w(outW, outH), l.h(outW, outH));
            if (gl != null && gl) {
                Nv156VidDec d = byLayer.get(l.id);
                if (d == null || d.broken) {
                    if (d != null) { byLayer.remove(l.id); }
                    d = acquire(l.u, srcMs * 1000L);
                    if (d != null) byLayer.put(l.id, d);
                }
                if (d != null && !d.broken) {
                    // the exporter's GL state is put back exactly as it was (framebuffer, viewport, program, clear colour, blend)
                    int[] vp = new int[4], fbB = new int[1], pr = new int[1]; float[] cc = new float[4]; boolean bl = true;
                    try {
                        GLES20.glGetIntegerv(GLES20.GL_VIEWPORT, vp, 0);
                        GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, fbB, 0);
                        GLES20.glGetIntegerv(GLES20.GL_CURRENT_PROGRAM, pr, 0);
                        GLES20.glGetFloatv(GLES20.GL_COLOR_CLEAR_VALUE, cc, 0);
                        bl = GLES20.glIsEnabled(GLES20.GL_BLEND);
                    } catch (Throwable ignored) { vp[2] = vpW; vp[3] = vpH; }
                    try {
                        Bitmap b = d.frameAt(srcMs * 1000L, ds[0], ds[1], stepUs);
                        if (b != null) return b;
                    } catch (InterruptedException e) { throw new RuntimeException(e); }
                    catch (Throwable e) { Log.w(TAG, "gl frame", e); d.broken = true; }
                    finally {
                        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbB[0]);
                        GLES20.glViewport(vp[0], vp[1], vp[2] > 0 ? vp[2] : vpW, vp[3] > 0 ? vp[3] : vpH);
                        GLES20.glUseProgram(pr[0]);
                        GLES20.glClearColor(cc[0], cc[1], cc[2], cc[3]);
                        if (bl) GLES20.glEnable(GLES20.GL_BLEND); else GLES20.glDisable(GLES20.GL_BLEND);
                    }
                }
            }
            // fallback: MediaMetadataRetriever (slow, exact frame)
            try {
                MediaMetadataRetriever r = mmr.get(l.id);
                if (r == null) { r = new MediaMetadataRetriever(); r.setDataSource(c, l.u); mmr.put(l.id, r); }
                Bitmap nb = Nv152VtMedia.frameAt(r, srcMs, Math.max(ds[0], ds[1]), true);
                if (nb != null) { Bitmap old = fbBmp.put(l.id, nb); if (old != null && old != nb) old.recycle(); }
                return nb != null ? nb : fbBmp.get(l.id);
            } catch (Throwable e) { Log.w(TAG, "mmr frame", e); return null; }
        }

        /** Free decoder of the same Uri whose position is just before t (split part 2), else a new one. */
        Nv156VidDec acquire(Uri u, long tUs) {
            Nv156VidDec best = null;
            for (Nv156VidDec d : all) {
                if (d.broken || byLayer.containsValue(d) || !u.equals(d.u)) continue;
                if (d.lastPts <= tUs && tUs - d.lastPts < 3000000L) { best = d; break; }
                if (best == null) best = d;
            }
            if (best != null) return best;
            try { Nv156VidDec d = new Nv156VidDec(c, u); all.add(d); return d; }
            catch (Throwable e) { Log.w(TAG, "decoder", e); return null; }
        }

        /** After a frame: layers that were not drawn give their decoder back; decoders nobody needs any more are released. */
        void end(List<Nv156VidLay> ls, long rel) {
            java.util.Iterator<java.util.Map.Entry<Integer, Nv156VidDec>> it = byLayer.entrySet().iterator();
            while (it.hasNext()) { java.util.Map.Entry<Integer, Nv156VidDec> e = it.next(); if (!used.contains(e.getKey())) it.remove(); }
            java.util.Iterator<Nv156VidDec> di = all.iterator();
            while (di.hasNext()) {
                Nv156VidDec d = di.next();
                if (byLayer.containsValue(d)) continue;
                boolean future = false;
                if (!d.broken) for (Nv156VidLay l : ls) if (l.video() && d.u.equals(l.u) && l.t1 > rel) { future = true; break; }
                if (!future) { d.release(); di.remove(); }
            }
            java.util.Iterator<java.util.Map.Entry<Integer, MediaMetadataRetriever>> mi = mmr.entrySet().iterator();
            while (mi.hasNext()) {
                java.util.Map.Entry<Integer, MediaMetadataRetriever> e = mi.next();
                if (used.contains(e.getKey())) continue;
                boolean future = false;
                for (Nv156VidLay l : ls) if (l.id == e.getKey() && l.t1 > rel) future = true;
                if (!future) { try { e.getValue().release(); } catch (Throwable ignored) {} mi.remove(); }
            }
        }

        void releaseAll() {
            for (Nv156VidDec d : all) d.release();
            all.clear(); byLayer.clear();
            for (MediaMetadataRetriever r : mmr.values()) try { r.release(); } catch (Throwable ignored) {}
            mmr.clear();
            for (Bitmap b : fbBmp.values()) if (b != null) b.recycle();
            fbBmp.clear();
        }
    }

    // ------------------------------------------------------------------ one decoder
    static final String VS = "attribute vec4 aPos; attribute vec4 aTex; uniform mat4 uTex; varying vec2 v;\n"
            + "void main(){ gl_Position = aPos; v = (uTex * aTex).xy; }";
    static final String FS = "#extension GL_OES_EGL_image_external : require\nprecision mediump float; varying vec2 v; uniform samplerExternalOES s;\n"
            + "void main(){ gl_FragColor = texture2D(s, v); }";
    // upside-down quad: glReadPixels starts at the bottom row, so the bitmap comes out upright
    static final float[] POS_FLIP = {-1, 1, 1, 1, -1, -1, 1, -1};
    static final float[] TEX = {0, 0, 1, 0, 0, 1, 1, 1};

    final Uri u;
    MediaExtractor ex; MediaCodec dec; SurfaceTexture st; Surface sf; HandlerThread ht;
    int tex, prog, fbo, fboTex, fw, fh;
    long durUs, lastPts = -1, shownPts = -2;
    boolean inEos, outEos, broken; int timeouts;
    float vw = 1, vh = 1;
    final Object lock = new Object(); boolean avail;
    final MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
    final float[] stM = new float[16];
    ByteBuffer buf; Bitmap out;
    FloatBuffer posB, texB;

    Nv156VidDec(Context c, Uri u) throws Exception {
        this.u = u;
        int[] t = new int[1];
        GLES20.glGenTextures(1, t, 0); tex = t[0];
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, tex);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        try {
            ht = new HandlerThread("nv156-vd"); ht.start();
            st = new SurfaceTexture(tex);
            st.setOnFrameAvailableListener(this, new android.os.Handler(ht.getLooper()));
            sf = new Surface(st);
            ex = new MediaExtractor();
            ex.setDataSource(c, u, null);
            int tr = -1;
            for (int i = 0; i < ex.getTrackCount(); i++) { String m = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME); if (m != null && m.startsWith("video/")) { tr = i; break; } }
            if (tr < 0) throw new Exception("NO_VIDEO");
            ex.selectTrack(tr);
            MediaFormat f = ex.getTrackFormat(tr);
            durUs = f.containsKey(MediaFormat.KEY_DURATION) ? f.getLong(MediaFormat.KEY_DURATION) : 0;
            int rot = f.containsKey("rotation-degrees") ? f.getInteger("rotation-degrees") : 0;
            vw = f.getInteger(MediaFormat.KEY_WIDTH); vh = f.getInteger(MediaFormat.KEY_HEIGHT);
            if (rot == 90 || rot == 270) { float x = vw; vw = vh; vh = x; }
            dec = MediaCodec.createDecoderByType(f.getString(MediaFormat.KEY_MIME));
            dec.configure(f, sf, null, 0);   // same as Nv121Export.Vid: rotation applied through the SurfaceTexture matrix
            dec.start();
            prog = program();
            posB = fb(POS_FLIP); texB = fb(TEX);
        } catch (Exception e) { release(); throw e; }
    }

    public void onFrameAvailable(SurfaceTexture s) { synchronized (lock) { avail = true; lock.notifyAll(); } }

    boolean awaitFrame() throws Exception {
        synchronized (lock) {
            long end = System.currentTimeMillis() + 2500;
            while (!avail) { long w = end - System.currentTimeMillis(); if (w <= 0) break; lock.wait(w); }
            boolean got = avail; avail = false;
            if (got) st.updateTexImage();
            return got;
        }
    }

    /** Decodes forward until the frame shown at source time tUs is on the texture; returns the read-back bitmap. */
    Bitmap frameAt(long tUs, int w, int h, long stepUs) throws Exception {
        if (broken) return null;
        long half = Math.max(2000, stepUs / 2);
        if (durUs > 0) tUs = Math.min(tUs, Math.max(0, durUs - 1000));
        // jump back, or far ahead: seek to the sync frame before the target
        if ((lastPts >= 0 && tUs < lastPts - half) || (tUs - Math.max(0, lastPts) > 2500000L) || (lastPts < 0 && tUs > 500000L)) {
            ex.seekTo(tUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
            dec.flush(); inEos = false; outEos = false; lastPts = -1;
        }
        int guard = 0;
        while (!outEos && lastPts < tUs - half) {
            if (++guard > 6000) break;
            if (!inEos) {
                int ii = dec.dequeueInputBuffer(5000);
                if (ii >= 0) {
                    int n = ex.readSampleData(dec.getInputBuffer(ii), 0);
                    if (n < 0) { dec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inEos = true; }
                    else { dec.queueInputBuffer(ii, 0, n, ex.getSampleTime(), 0); ex.advance(); }
                }
            }
            int oi = dec.dequeueOutputBuffer(bi, 5000);
            if (oi >= 0) {
                boolean eos = (bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                long pts = bi.presentationTimeUs;
                boolean show = bi.size > 0 && pts >= tUs - stepUs;
                dec.releaseOutputBuffer(oi, show);
                if (show) {
                    if (awaitFrame()) { timeouts = 0; lastPts = pts; }
                    else if (++timeouts >= 3) { broken = true; return null; }
                } else if (bi.size > 0) lastPts = Math.max(lastPts, pts);
                if (eos) { outEos = true; break; }   // past the source end: keep the last frame
            }
        }
        if (out != null && shownPts == lastPts && fw == w && fh == h) return out;
        if (lastPts < 0 && out == null) return null;
        render(w, h);
        shownPts = lastPts;
        return out;
    }

    void render(int w, int h) {
        if (fbo == 0 || fw != w || fh != h) {
            freeFbo();
            fw = w; fh = h;
            int[] t = new int[1];
            GLES20.glGenTextures(1, t, 0); fboTex = t[0];
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, fboTex);
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
            GLES20.glGenFramebuffers(1, t, 0); fbo = t[0];
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo);
            GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, fboTex, 0);
            if (GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER) != GLES20.GL_FRAMEBUFFER_COMPLETE) { broken = true; throw new RuntimeException("fbo"); }
            buf = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder());
            if (out != null) out.recycle();
            out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo);
        GLES20.glViewport(0, 0, w, h);
        GLES20.glDisable(GLES20.GL_BLEND);
        GLES20.glClearColor(0, 0, 0, 1);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
        st.getTransformMatrix(stM);
        GLES20.glUseProgram(prog);
        int aPos = GLES20.glGetAttribLocation(prog, "aPos"), aTex = GLES20.glGetAttribLocation(prog, "aTex");
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 0, posB);
        GLES20.glEnableVertexAttribArray(aTex);
        GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 0, texB);
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(prog, "uTex"), 1, false, stM, 0);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, tex);
        GLES20.glUniform1i(GLES20.glGetUniformLocation(prog, "s"), 0);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
        buf.clear();
        GLES20.glReadPixels(0, 0, w, h, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf);
        buf.rewind();
        out.copyPixelsFromBuffer(buf);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
    }

    static FloatBuffer fb(float[] a) { FloatBuffer b = ByteBuffer.allocateDirect(a.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); b.put(a).position(0); return b; }

    static int shader(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src); GLES20.glCompileShader(s);
        int[] ok = new int[1]; GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("shader: " + GLES20.glGetShaderInfoLog(s));
        return s;
    }

    static int program() {
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, shader(GLES20.GL_VERTEX_SHADER, VS));
        GLES20.glAttachShader(p, shader(GLES20.GL_FRAGMENT_SHADER, FS));
        GLES20.glLinkProgram(p);
        int[] ok = new int[1]; GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("link: " + GLES20.glGetProgramInfoLog(p));
        return p;
    }

    void freeFbo() {
        try { if (fbo != 0) GLES20.glDeleteFramebuffers(1, new int[]{fbo}, 0); } catch (Throwable ignored) {}
        try { if (fboTex != 0) GLES20.glDeleteTextures(1, new int[]{fboTex}, 0); } catch (Throwable ignored) {}
        fbo = 0; fboTex = 0;
    }

    void release() {
        try { if (dec != null) dec.stop(); } catch (Throwable ignored) {}
        try { if (dec != null) dec.release(); } catch (Throwable ignored) {}
        try { if (ex != null) ex.release(); } catch (Throwable ignored) {}
        try { if (sf != null) sf.release(); } catch (Throwable ignored) {}
        try { if (st != null) st.release(); } catch (Throwable ignored) {}
        try { if (ht != null) ht.quitSafely(); } catch (Throwable ignored) {}
        freeFbo();
        try { if (tex != 0) GLES20.glDeleteTextures(1, new int[]{tex}, 0); } catch (Throwable ignored) {}
        try { if (prog != 0) GLES20.glDeleteProgram(prog); } catch (Throwable ignored) {}
        dec = null; ex = null; sf = null; st = null; ht = null; tex = 0; prog = 0;
        if (out != null) { out.recycle(); out = null; }
        broken = true;
    }
}
