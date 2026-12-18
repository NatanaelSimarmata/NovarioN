package com.novarion.app.nv;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.SurfaceTexture;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLExt;
import android.opengl.EGLSurface;
import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import android.opengl.GLUtils;
import android.os.Build;
import android.os.Environment;
import android.os.HandlerThread;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Surface;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN 1.21: MP4 export of the lyric video, all on the phone.
 * Video: H.264 from the encoder's input Surface via EGL/GLES (background video frames decoded to a SurfaceTexture,
 * the Canvas overlay uploaded as a texture). Audio: the song segment decoded to PCM and encoded to AAC.
 */
final class Nv121Export {
    static final String TAG = "Nv121Export";
    static final int FPS = 30;   // pre-r5 default (still used when an export runs without a chosen setting)
    // r5-ex: frame rate of the export running on this thread (frame code reads it via fps())
    static final ThreadLocal<int[]> ACT = new ThreadLocal<int[]>();
    /** r5-ex: fps of the export currently running on this thread (30 outside an export). */
    public static int fps() { int[] v = ACT.get(); return v != null && v[0] > 0 ? v[0] : FPS; }

    interface Frame { /** Draws frame (relative ms) into the bitmap; drawBg=false when a video background is underneath. */
        void draw(Canvas c, Bitmap b, long relMs, boolean drawBg); }
    interface Prog { void on(int pct); }
    /** 1.22c: a frame that also wants the composed background (video + video layers), downscaled and upright. */
    interface GrabFrame extends Frame { boolean want(int frameNo); void got(Bitmap small); }

    // ------------------------------------------------------------------ GL helpers
    static final String VS = "attribute vec4 aPos; attribute vec4 aTex; uniform mat4 uTex; varying vec2 v;\n"
            + "void main(){ gl_Position = aPos; v = (uTex * aTex).xy; }";
    static final String FS_2D = "precision mediump float; varying vec2 v; uniform sampler2D s;\nvoid main(){ gl_FragColor = texture2D(s, v); }";
    static final String FS_OES = "#extension GL_OES_EGL_image_external : require\nprecision mediump float; varying vec2 v; uniform samplerExternalOES s;\n"
            + "void main(){ gl_FragColor = texture2D(s, v); }";

    static int shader(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src); GLES20.glCompileShader(s);
        int[] ok = new int[1]; GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("shader: " + GLES20.glGetShaderInfoLog(s));
        return s;
    }
    static int program(String fs) {
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, shader(GLES20.GL_VERTEX_SHADER, VS));
        GLES20.glAttachShader(p, shader(GLES20.GL_FRAGMENT_SHADER, fs));
        GLES20.glLinkProgram(p);
        int[] ok = new int[1]; GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("link: " + GLES20.glGetProgramInfoLog(p));
        return p;
    }
    static FloatBuffer fb(float[] a) {
        FloatBuffer b = ByteBuffer.allocateDirect(a.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        b.put(a).position(0); return b;
    }
    static final FloatBuffer POS = fb(new float[]{-1, -1, 1, -1, -1, 1, 1, 1});

    static void quad(int prog, int target, int tex, float[] texCoords, float[] mtx) { quadP(prog, target, tex, POS, texCoords, mtx); }

    /** 1.22: quad at given NDC corners (bottom-left, bottom-right, top-left, top-right). */
    static void quadP(int prog, int target, int tex, FloatBuffer pos, float[] texCoords, float[] mtx) {
        GLES20.glUseProgram(prog);
        int aPos = GLES20.glGetAttribLocation(prog, "aPos"), aTex = GLES20.glGetAttribLocation(prog, "aTex");
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 0, pos);
        GLES20.glEnableVertexAttribArray(aTex);
        GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 0, fb(texCoords));
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(prog, "uTex"), 1, false, mtx, 0);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(target, tex);
        GLES20.glUniform1i(GLES20.glGetUniformLocation(prog, "s"), 0);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
    }

    static float[] ident() { float[] m = new float[16]; android.opengl.Matrix.setIdentityM(m, 0); return m; }

    // ------------------------------------------------------------------ background video decoder (to a SurfaceTexture)
    static final class Vid implements SurfaceTexture.OnFrameAvailableListener {
        MediaExtractor ex; MediaCodec dec; SurfaceTexture st; Surface sf; HandlerThread ht;
        int tex; long durUs; long loopBase; long lastPts = -1; boolean inEos;
        final Object lock = new Object(); boolean avail;
        float vw = 1, vh = 1;
        int fps = FPS;   // r5-ex: export frame rate (frame tolerance when stepping the clip)
        final MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();

        Vid(Context c, Uri u) throws Exception {
            int[] t = new int[1];
            GLES20.glGenTextures(1, t, 0); tex = t[0];
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, tex);
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            ht = new HandlerThread("nv121-st"); ht.start();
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
            dec.configure(f, sf, null, 0);
            dec.start();
        }

        public void onFrameAvailable(SurfaceTexture s) { synchronized (lock) { avail = true; lock.notifyAll(); } }

        void awaitFrame() throws Exception {
            synchronized (lock) {
                long end = System.currentTimeMillis() + 2500;
                while (!avail) { long w = end - System.currentTimeMillis(); if (w <= 0) break; lock.wait(w); }
                boolean got = avail; avail = false;
                if (got) st.updateTexImage();
            }
        }

        /** Advance the decoder until the frame shown at time tUs (looping the clip) is on the texture. */
        void seekTo(long tUs, AtomicBoolean cancel) throws Exception {
            long target = tUs;
            long frame = 1000000L / Math.max(1, fps);   // r5-ex
            int guard = 0;
            while (lastPts < target - frame / 2) {
                if (cancel.get()) throw new InterruptedException("cancel");
                if (++guard > 4000) break;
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
                    long pts = loopBase + bi.presentationTimeUs;
                    boolean show = bi.size > 0 && pts >= target - frame;
                    dec.releaseOutputBuffer(oi, show);
                    if (show) { awaitFrame(); lastPts = pts; }
                    if (eos) {
                        // loop the clip
                        long d = durUs > 0 ? durUs : Math.max(frame, bi.presentationTimeUs + frame);
                        loopBase += d;
                        ex.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC);
                        dec.flush(); inEos = false;
                        if (lastPts < 0) lastPts = 0;
                    }
                }
            }
        }

        /** Texture coords for a centre crop into W x H. */
        float[] coords(int W, int H) {
            float a = vw / vh, b = W / (float) H, x0 = 0, x1 = 1, y0 = 0, y1 = 1;
            if (a > b) { float k = b / a; x0 = (1 - k) / 2; x1 = 1 - x0; } else { float k = a / b; y0 = (1 - k) / 2; y1 = 1 - y0; }
            return new float[]{x0, y0, x1, y0, x0, y1, x1, y1};
        }

        void release() {
            try { dec.stop(); } catch (Throwable ignored) {}
            try { dec.release(); } catch (Throwable ignored) {}
            try { ex.release(); } catch (Throwable ignored) {}
            try { sf.release(); st.release(); } catch (Throwable ignored) {}
            try { ht.quitSafely(); } catch (Throwable ignored) {}
        }
    }

    // ------------------------------------------------------------------ export
    static final class Sample { ByteBuffer buf; MediaCodec.BufferInfo info; }

    /** Worker thread. Writes an MP4 to out. */
    static void run(Context c, File out, int W, int H, long lenMs, Nv121Audio.Pcm pcm, Uri video, Frame frame,
                    AtomicBoolean cancel, Prog prog) throws Exception {
        run(c, out, W, H, lenMs, pcm, video, null, null, frame, cancel, prog);
    }

    /** 1.22: a video drawn as a layer, corners in output pixels (image top-left, top-right, bottom-left, bottom-right). */
    static final class VL {
        Uri u; float[] px = new float[8];
        // 1.22 vc31 task 5: optional layer animation (corners + alpha recomputed per frame)
        Nv131Anim.Set an; int seed; float pcx, pcy, U; long tot;
    }

    /**
     * 1.22: layered export. Order per frame: under (background canvas, only when there is no background video) →
     * background video → video layers → frame (overlay canvas).
     */
    static void run(Context c, File out, int W, int H, long lenMs, Nv121Audio.Pcm pcm, Uri video, List<VL> layers, Frame under, Frame frame,
                    AtomicBoolean cancel, Prog prog) throws Exception {
        // ---- audio first (AAC, kept in memory: <= 60 s is ~1.5 MB)
        List<Sample> aac = new ArrayList<Sample>();
        MediaFormat aFmt = pcm == null ? null : encodeAudio(pcm, aac, cancel);
        if (prog != null) prog.on(3);

        // r5-ex: chosen setting (Nv156Ex sheet) or the pre-r5 defaults
        Nv156Ex.Pick pick = Nv156Ex.take();
        Nv156ExPure.Sel want = pick != null ? pick.sel.copy() : null, used = want == null ? null : want.copy();
        int FR = pick != null ? pick.fps : FPS;
        int BR = pick != null ? pick.bps : Nv156ExPure.legacyBps(W, H);
        int EW = W, EH = H;   // encoder size; frames are still drawn at W x H and scaled by GL if a fallback lowers it
        MediaCodec enc = null; EGLDisplay dpy = EGL14.EGL_NO_DISPLAY; EGLContext ctx = EGL14.EGL_NO_CONTEXT; EGLSurface surf = EGL14.EGL_NO_SURFACE;
        Surface in = null; MediaMuxer mux = null; Vid vid = null; Bitmap bmp = null; List<Vid> vids = null;
        ByteBuffer grabBuf = null; Bitmap grabFull = null;
        boolean muxStarted = false;
        ACT.set(new int[]{FR});   // r5-ex
        try {
            // r5-ex: W/H/FPS/bitrate are parameters; if the encoder refuses, step down to the nearest lower setting
            while (true) {
                try {
                    MediaFormat f = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, EW, EH);
                    f.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
                    f.setInteger(MediaFormat.KEY_BIT_RATE, BR);
                    f.setInteger(MediaFormat.KEY_FRAME_RATE, FR);
                    f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
                    String cn = pick != null ? Nv156Ex.codecFor(EW, EH, FR, BR) : null;
                    enc = null;
                    if (cn != null) try { enc = MediaCodec.createByCodecName(cn); } catch (Throwable e) { enc = null; }
                    if (enc == null) enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
                    enc.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
                    in = enc.createInputSurface();
                    enc.start();
                    break;
                } catch (Exception e) {
                    Log.w(TAG, "encoder " + EW + "x" + EH + "@" + FR + " " + BR, e);
                    try { if (in != null) in.release(); } catch (Throwable ignored) {}
                    in = null;
                    try { if (enc != null) enc.release(); } catch (Throwable ignored) {}
                    enc = null;
                    Nv156ExPure.Sel nx = used == null ? null : Nv156ExPure.next(used);
                    if (nx == null) throw e;
                    // 304: preset ukuran eksak (WA/IG) diskala proporsional dari ukuran
                    // eksaknya, bukan aspek proyek, supaya fallback tidak meregangkan gambar
                    int[] wh;
                    if (pick.exact) {
                        int sh = Nv156ExPure.RES[nx.r];
                        int lg = Math.max(2, (int) Math.round(sh * (double) Math.max(pick.w, pick.h) / Math.min(pick.w, pick.h)) / 2 * 2);
                        wh = pick.w <= pick.h ? new int[]{sh, lg} : new int[]{lg, sh};
                    } else wh = Nv156ExPure.size(pick.baseW, pick.baseH, Nv156ExPure.RES[nx.r], 2);
                    // r32: square template chosen >=1080 never drops below 1080x1080
                    // silently (fps/bitrate already dropped first in next()).
                    int floor = Nv188Pure.exportFloor(W, H);
                    if (floor > 0 && Math.min(wh[0], wh[1]) < floor) {
                        // skip the resolution drop: try lower bitrate/fps at 1080 instead
                        Nv156ExPure.Sel alt = used.copy();
                        if (alt.b > 0) alt.b--; else if (alt.f > 0) alt.f--; else throw e;
                        nx = alt;
                        wh = new int[]{EW, EH};
                    }
                    used = nx;
                    if (wh[0] * (long) wh[1] < EW * (long) EH) { EW = wh[0]; EH = wh[1]; }
                    FR = used.fps(); BR = used.bps();
                    ACT.set(new int[]{FR});
                }
            }
            if (want != null && !want.same(used)) Nv156Ex.fellBack(want, used);

            dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
            int[] ver = new int[2];
            if (!EGL14.eglInitialize(dpy, ver, 0, ver, 1)) throw new Exception("EGL init");
            int[] attr = {EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, 0x3142 /* EGL_RECORDABLE_ANDROID */, 1, EGL14.EGL_NONE};
            EGLConfig[] cfg = new EGLConfig[1]; int[] num = new int[1];
            if (!EGL14.eglChooseConfig(dpy, attr, 0, cfg, 0, 1, num, 0) || num[0] < 1) throw new Exception("EGL config");
            ctx = EGL14.eglCreateContext(dpy, cfg[0], EGL14.EGL_NO_CONTEXT, new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE}, 0);
            surf = EGL14.eglCreateWindowSurface(dpy, cfg[0], in, new int[]{EGL14.EGL_NONE}, 0);
            if (!EGL14.eglMakeCurrent(dpy, surf, surf, ctx)) throw new Exception("EGL current");

            boolean anyVid = video != null || (layers != null && !layers.isEmpty());
            int p2d = program(FS_2D), pOes = anyVid ? program(FS_OES) : 0;
            int[] t = new int[1];
            GLES20.glGenTextures(1, t, 0);
            int ovl = t[0];
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ovl);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0);
            Canvas cv = new Canvas(bmp);
            if (video != null) { vid = new Vid(c, video); vid.fps = FR; }   // r5-ex
            List<Vid> lv = new ArrayList<Vid>();
            List<FloatBuffer> lpos = new ArrayList<FloatBuffer>();
            final List<VL> lvl = new ArrayList<VL>();
            if (layers != null) for (VL l : layers) {
                try {
                    Vid lvx = new Vid(c, l.u); lvx.fps = FR; lv.add(lvx);   // r5-ex
                    lvl.add(l);
                    float[] q = l.px, n = new float[8];
                    // ndc order BL, BR, TL, TR  <-  pixel corners TL, TR, BL, BR
                    int[] map = {4, 6, 0, 2};
                    for (int k = 0; k < 4; k++) { n[2 * k] = q[map[k]] / W * 2f - 1f; n[2 * k + 1] = 1f - q[map[k] + 1] / H * 2f; }
                    lpos.add(fb(n));
                } catch (Throwable e) { Log.w(TAG, "layer video", e); }
            }
            vids = lv;
            float[] lfull = {0, 0, 1, 0, 0, 1, 1, 1};
            float[] full = {0, 1, 1, 1, 0, 0, 1, 0};   // bitmap row 0 is the top
            float[] I = ident(), stM = new float[16];

            mux = new MediaMuxer(out.getPath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            int vTrack = -1;
            MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            int frames = Nv156ExPure.frames(lenMs, FR);   // r5-ex
            GLES20.glViewport(0, 0, EW, EH);   // r5-ex: encoder size (== W x H unless a fallback lowered it)
            final Nv156FxGl fxg = Nv156FxGl.take(EW, EH);   // r5-fx: whole-frame effects of this export (null = none)
            for (int i = 0; i <= frames; i++) {
                if (cancel.get()) throw new InterruptedException("cancel");
                boolean last = i == frames;
                if (!last) {
                    long rel = Nv156ExPure.relMs(i, FR), relUs = Nv156ExPure.ptsUs(i, FR);   // r5-ex: exact at any fps
                    if (fxg != null) fxg.begin();   // r5-fx: the frame is composed into the effects target
                    GLES20.glClearColor(0, 0, 0, 1);
                    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
                    if (under != null && vid == null) {
                        bmp.eraseColor(0);
                        under.draw(cv, bmp, rel, true);
                        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ovl);
                        GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, bmp);
                        GLES20.glDisable(GLES20.GL_BLEND);
                        quad(p2d, GLES20.GL_TEXTURE_2D, ovl, full, I);
                    }
                    if (vid != null) {
                        vid.seekTo(relUs, cancel);
                        vid.st.getTransformMatrix(stM);
                        GLES20.glDisable(GLES20.GL_BLEND);
                        // SurfaceTexture coords: origin bottom-left, same order as POS; centre crop is symmetric
                        quad(pOes, GLES11Ext.GL_TEXTURE_EXTERNAL_OES, vid.tex, vid.coords(W, H), stM);
                    }
                    for (int k = 0; k < lv.size(); k++) {
                        Vid x = lv.get(k);
                        x.seekTo(relUs, cancel);
                        x.st.getTransformMatrix(stM);
                        VL vl = lvl.get(k);
                        if (vl.an != null && vl.an.any()) {
                            float[] q = new float[8], al = new float[1];
                            if (!Nv131Anim.corners(vl.an, rel, vl.tot, vl.seed, vl.px, vl.pcx, vl.pcy, vl.U, q, al)) continue;
                            float[] n = new float[8];
                            int[] map = {4, 6, 0, 2};
                            for (int z = 0; z < 4; z++) { n[2 * z] = q[map[z]] / W * 2f - 1f; n[2 * z + 1] = 1f - q[map[z] + 1] / H * 2f; }
                            if (al[0] < 0.999f) {
                                GLES20.glEnable(GLES20.GL_BLEND);
                                GLES20.glBlendColor(0, 0, 0, al[0]);
                                GLES20.glBlendFunc(GLES20.GL_CONSTANT_ALPHA, GLES20.GL_ONE_MINUS_CONSTANT_ALPHA);
                            } else GLES20.glDisable(GLES20.GL_BLEND);
                            quadP(pOes, GLES11Ext.GL_TEXTURE_EXTERNAL_OES, x.tex, fb(n), lfull, stM);
                            GLES20.glDisable(GLES20.GL_BLEND);
                            continue;
                        }
                        GLES20.glDisable(GLES20.GL_BLEND);
                        quadP(pOes, GLES11Ext.GL_TEXTURE_EXTERNAL_OES, x.tex, lpos.get(k), lfull, stM);
                    }
                    if (frame instanceof GrabFrame && (vid != null || !lv.isEmpty()) && ((GrabFrame) frame).want(i)) {
                        try {
                            if (grabBuf == null) { grabBuf = ByteBuffer.allocateDirect(EW * EH * 4).order(ByteOrder.nativeOrder()); grabFull = Bitmap.createBitmap(EW, EH, Bitmap.Config.ARGB_8888); }   // r5-ex: EW/EH
                            grabBuf.clear();
                            GLES20.glReadPixels(0, 0, EW, EH, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, grabBuf);
                            grabBuf.rewind();
                            grabFull.copyPixelsFromBuffer(grabBuf);
                            int sw = Math.max(16, W / 3), sh = Math.max(16, H / 3);
                            Bitmap small = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
                            Canvas gc = new Canvas(small);
                            gc.scale(1, -1, sw / 2f, sh / 2f);   // GL rows start at the bottom
                            gc.drawBitmap(grabFull, null, new android.graphics.RectF(0, 0, sw, sh), new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG));
                            ((GrabFrame) frame).got(small);
                        } catch (Throwable e) { Log.w(TAG, "grab", e); }
                    }
                    bmp.eraseColor(0);
                    frame.draw(cv, bmp, rel, vid == null && under == null);
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ovl);
                    GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, bmp);
                    GLES20.glEnable(GLES20.GL_BLEND);
                    GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA);
                    quad(p2d, GLES20.GL_TEXTURE_2D, ovl, full, I);
                    if (fxg != null) fxg.end(rel);   // r5-fx: effects -> encoder surface
                    EGLExt.eglPresentationTimeANDROID(dpy, surf, Nv156ExPure.ptsNs(i, FR));   // r5-ex
                    EGL14.eglSwapBuffers(dpy, surf);
                } else enc.signalEndOfInputStream();
                // drain
                while (true) {
                    int oi = enc.dequeueOutputBuffer(bi, last ? 10000 : 0);
                    if (oi == MediaCodec.INFO_TRY_AGAIN_LATER) { if (!last) break; else continue; }
                    if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        vTrack = mux.addTrack(enc.getOutputFormat());
                        int aTrack = aFmt != null ? mux.addTrack(aFmt) : -1;
                        mux.start(); muxStarted = true;
                        if (aTrack >= 0) for (Sample s : aac) mux.writeSampleData(aTrack, s.buf, s.info);
                        aac.clear();
                        continue;
                    }
                    if (oi < 0) continue;
                    ByteBuffer ob = enc.getOutputBuffer(oi);
                    if ((bi.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) bi.size = 0;
                    if (bi.size > 0 && muxStarted) { ob.position(bi.offset); ob.limit(bi.offset + bi.size); mux.writeSampleData(vTrack, ob, bi); }
                    enc.releaseOutputBuffer(oi, false);
                    if ((bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                }
                if (prog != null && i % 6 == 0) prog.on(3 + (int) (95L * i / frames));
            }
        } finally {
            ACT.remove();   // r5-ex
            try { if (vid != null) vid.release(); } catch (Throwable ignored) {}
            if (vids != null) for (Vid x : vids) try { x.release(); } catch (Throwable ignored) {}
            try { if (enc != null) { enc.stop(); enc.release(); } } catch (Throwable ignored) {}
            try { if (muxStarted) mux.stop(); } catch (Throwable e) { Log.w(TAG, "mux stop", e); }
            try { if (mux != null) mux.release(); } catch (Throwable ignored) {}
            try {
                if (dpy != EGL14.EGL_NO_DISPLAY) {
                    EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
                    if (surf != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(dpy, surf);
                    if (ctx != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(dpy, ctx);
                    EGL14.eglReleaseThread(); EGL14.eglTerminate(dpy);
                }
            } catch (Throwable ignored) {}
            try { if (in != null) in.release(); } catch (Throwable ignored) {}
            if (bmp != null) bmp.recycle();
            if (grabFull != null) grabFull.recycle();
        }
        if (!muxStarted) throw new Exception("NO_VIDEO_OUTPUT");
    }

    static MediaFormat encodeAudio(Nv121Audio.Pcm p, List<Sample> outList, AtomicBoolean cancel) throws Exception {
        MediaFormat f = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, p.rate, p.ch);
        f.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        f.setInteger(MediaFormat.KEY_BIT_RATE, 192000);
        f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384);
        MediaCodec enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
        MediaFormat outFmt = null;
        try {
            enc.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            enc.start();
            MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            int pos = 0, total = p.data.length; boolean inEos = false;
            while (true) {
                if (cancel.get()) throw new InterruptedException("cancel");
                if (!inEos) {
                    int ii = enc.dequeueInputBuffer(10000);
                    if (ii >= 0) {
                        ByteBuffer b = enc.getInputBuffer(ii);
                        b.clear();
                        int n = Math.min(total - pos, Math.min(b.remaining() / 2, 4096 * p.ch));
                        long pts = (long) (pos / p.ch) * 1000000L / p.rate;
                        if (n <= 0) { enc.queueInputBuffer(ii, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inEos = true; }
                        else {
                            b.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(p.data, pos, n);
                            enc.queueInputBuffer(ii, 0, n * 2, pts, 0);
                            pos += n;
                        }
                    }
                }
                int oi = enc.dequeueOutputBuffer(bi, 10000);
                if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) outFmt = enc.getOutputFormat();
                else if (oi >= 0) {
                    if ((bi.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bi.size > 0) {
                        ByteBuffer ob = enc.getOutputBuffer(oi);
                        ob.position(bi.offset); ob.limit(bi.offset + bi.size);
                        Sample s = new Sample();
                        s.buf = ByteBuffer.allocateDirect(bi.size); s.buf.put(ob); s.buf.flip();
                        s.info = new MediaCodec.BufferInfo(); s.info.set(0, bi.size, bi.presentationTimeUs, bi.flags & ~MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                        outList.add(s);
                    }
                    enc.releaseOutputBuffer(oi, false);
                    if ((bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                }
            }
        } finally { try { enc.stop(); } catch (Throwable ignored) {} enc.release(); }
        return outFmt;
    }

    // ------------------------------------------------------------------ save to Movies/NovarioN
    /** Returns a content Uri (Android 10+) or file Uri of the saved video. */
    static Uri save(Context c, File mp4, String name) throws Exception {
        String disp = Nv105Dl.clean(name);
        if (disp.length() > 90) disp = disp.substring(0, 90).trim();
        disp = disp + " " + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.ROOT).format(new java.util.Date()) + ".mp4";
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, disp);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/NovarioN");
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri u = cr.insert(MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
            if (u == null) throw new Exception("INSERT");
            try {
                OutputStream o = cr.openOutputStream(u);
                InputStream i = new FileInputStream(mp4);
                try { byte[] b = new byte[65536]; int n; while ((n = i.read(b)) > 0) o.write(b, 0, n); } finally { i.close(); o.close(); }
                ContentValues d = new ContentValues(); d.put(MediaStore.MediaColumns.IS_PENDING, 0);
                cr.update(u, d, null, null);
                return u;
            } catch (Exception e) { try { cr.delete(u, null, null); } catch (Throwable ignored) {} throw e; }
        }
        // Android 8–9: public Movies/NovarioN when storage access was granted, else the app's own Movies folder
        File dir;
        if (c.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") == android.content.pm.PackageManager.PERMISSION_GRANTED)
            dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "NovarioN");
        else dir = new File(c.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "NovarioN");
        dir.mkdirs();
        File dst = new File(dir, disp);
        InputStream i = new FileInputStream(mp4);
        OutputStream o = new java.io.FileOutputStream(dst);
        try { byte[] b = new byte[65536]; int n; while ((n = i.read(b)) > 0) o.write(b, 0, n); } finally { i.close(); o.close(); }
        try { android.media.MediaScannerConnection.scanFile(c, new String[]{dst.getPath()}, new String[]{"video/mp4"}, null); } catch (Throwable ignored) {}
        return Uri.fromFile(dst);
    }
}
