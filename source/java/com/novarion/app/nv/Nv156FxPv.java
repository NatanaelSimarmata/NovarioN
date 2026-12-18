package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.opengl.GLES20;
import android.opengl.GLUtils;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

/**
 * NovarioN 1.23 r5 (fx, item 9): editor preview of the 14 new effects + the "^" thumbnails.
 * The merged Video editor's preview is a stack of views (under canvas, background-video TextureView, layer views, over
 * canvas). When an effect is on, the stack is captured (main thread, software canvas at ≤720 px; TextureViews via
 * getBitmap + their transform) right after each real redraw, processed on an own GLES 2 thread with Nv156FxGl (the SAME
 * shaders and passes as the export) and shown in an overlay view on top. Touches pass through the overlay. With every
 * effect off the overlay is GONE and nothing runs.
 */
public final class Nv156FxPv {
    static final String TAG = "Nv156FxPv";
    static final int CAP = 720;          // preview processing size (long side)
    static final int THUMB = 220;        // thumbnail size (long side)

    static WeakReference<Nv156FxPv> CUR = new WeakReference<Nv156FxPv>(null);

    /** Hook (Nv122Ed.build, after the preview views exist): adds the overlay to the preview frame. Never throws. */
    public static void attach(Nv122Ed e) {
        try {
            if (e == null || e.frame == null) return;
            Nv156FxPv p = new Nv156FxPv(e);
            CUR = new WeakReference<Nv156FxPv>(p);
        } catch (Throwable x) { Log.w(TAG, "attach", x); }
    }

    /** The preview of the open editor (null when none / closed). */
    static Nv156FxPv current() {
        Nv156FxPv p = CUR.get();
        return p != null && !p.dead ? p : null;
    }

    final Nv122Ed e;
    final View ov;
    volatile boolean dead;
    Bitmap shown;                    // result on screen (rows bottom-up from GL → drawn flipped)
    long shownSig;
    boolean busy, again;
    int version;                     // bumps on every settings change (thumbnail cache)

    Nv156FxPv(Nv122Ed ed) {
        e = ed;
        final Paint bp = new Paint(Paint.FILTER_BITMAP_FLAG);
        ov = new View(ed.a) {
            @Override protected void onDraw(Canvas c) {
                Bitmap b = shown;
                if (b == null || b.isRecycled() || !active()) return;
                c.save();
                c.scale(1, -1, getWidth() / 2f, getHeight() / 2f);   // GL rows start at the bottom
                c.drawBitmap(b, null, new Rect(0, 0, getWidth(), getHeight()), bp);
                c.restore();
            }
        };
        ov.setClickable(false);
        ov.setFocusable(false);
        ov.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        ov.setVisibility(View.GONE);
        ed.frame.addView(ov, new FrameLayout.LayoutParams(-1, -1));
        final ViewTreeObserver.OnPreDrawListener pre = new ViewTreeObserver.OnPreDrawListener() {
            public boolean onPreDraw() { try { preDraw(); } catch (Throwable x) { Log.w(TAG, "pre", x); } return true; }
        };
        ov.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            public void onViewAttachedToWindow(View v) { v.getViewTreeObserver().addOnPreDrawListener(pre); }
            public void onViewDetachedFromWindow(View v) {
                try { v.getViewTreeObserver().removeOnPreDrawListener(pre); } catch (Throwable ignored) {}
                stop();
            }
        });
        if (ov.isAttachedToWindow()) ov.getViewTreeObserver().addOnPreDrawListener(pre);
    }

    Nv156FxSet set() { Nv122Fx f = e.st.fx; if (f == null) return null; if (f.x == null) f.x = new Nv156FxSet(); return f.x; }
    boolean active() { Nv156FxSet x = set(); return !dead && x != null && x.any(); }

    /** Settings changed in the panel: re-render now (and invalidate thumbnails). */
    void changed() {
        version++;
        if (!active()) { ov.setVisibility(View.GONE); return; }
        request();
    }

    long lastT = Long.MIN_VALUE;

    void preDraw() {
        if (dead) return;
        if (!active()) { if (ov.getVisibility() != View.GONE) ov.setVisibility(View.GONE); return; }
        boolean dirty = false;
        for (int i = 0; i < e.frame.getChildCount(); i++) { View c = e.frame.getChildAt(i); if (c != ov && c.isDirty()) { dirty = true; break; } }
        long t = e.nowT();
        Nv156FxSet x = set();
        if (dirty || t != lastT || x.sig() != shownSig || shown == null) request();
    }

    void request() {
        if (busy) { again = true; return; }
        ov.post(new Runnable() { public void run() { capture(); } });   // after the current traversal: capture what was drawn
        busy = true;
    }

    // ------------------------------------------------------------------ capture (main thread)
    Bitmap cap; Bitmap tvBmp;
    final Paint cp = new Paint(Paint.FILTER_BITMAP_FLAG);

    void capture() {
        if (dead || !active()) { busy = false; again = false; return; }
        int vw = e.frame.getWidth(), vh = e.frame.getHeight();
        int[] sz = Nv156FxPure.capSize(vw, vh, CAP);
        if (sz[0] <= 0) { busy = false; return; }
        try {
            if (cap == null || cap.getWidth() != sz[0] || cap.getHeight() != sz[1]) cap = Bitmap.createBitmap(sz[0], sz[1], Bitmap.Config.ARGB_8888);
            snapshot(cap, vw, vh);
        } catch (Throwable x) { Log.w(TAG, "capture", x); busy = false; return; }
        final long t = e.nowT();
        final Nv156FxSet x = set().copy();
        x.sanitize();
        final Bitmap in = cap;
        cap = null;   // the GL thread owns it until it comes back
        gl().post(new Runnable() { public void run() {
            Bitmap reuse = spare; spare = null;
            final Bitmap res = process(main, in, x, t, reuse);
            ov.post(new Runnable() { public void run() {
                if (cap == null) cap = in;
                busy = false;
                if (dead) return;
                if (res != null) {
                    Bitmap old = shown;
                    shown = res; shownSig = x.sig(); lastT = t;
                    spare = old;
                    if (active()) { ov.setVisibility(View.VISIBLE); ov.invalidate(); }
                }
                if (again) { again = false; if (active()) request(); }
            }});
        }});
    }

    /** Draws the preview stack (except the overlay) into dst, scaled from vw×vh. */
    void snapshot(Bitmap dst, int vw, int vh) {
        dst.eraseColor(0xFF000000);
        Canvas c = new Canvas(dst);
        c.scale(dst.getWidth() / (float) vw, dst.getHeight() / (float) vh);
        group(c, e.frame, dst.getWidth() / (float) vw);
    }

    void group(Canvas c, ViewGroup g, float scale) {
        for (int i = 0; i < g.getChildCount(); i++) {
            View ch = g.getChildAt(i);
            if (ch == ov || ch.getVisibility() != View.VISIBLE || ch.getWidth() <= 0 || ch.getHeight() <= 0) continue;
            int sc = c.save();
            c.translate(ch.getLeft() - g.getScrollX(), ch.getTop() - g.getScrollY());
            Matrix m = ch.getMatrix();
            if (m != null && !m.isIdentity()) c.concat(m);
            if (ch.getAlpha() < 0.999f) c.saveLayerAlpha(0, 0, ch.getWidth(), ch.getHeight(), Math.round(255 * ch.getAlpha()));
            try {
                if (ch instanceof TextureView) texture(c, (TextureView) ch, scale);
                else if (ch instanceof ViewGroup && hasTexture((ViewGroup) ch)) {
                    if (ch.getBackground() != null) ch.getBackground().draw(c);
                    group(c, (ViewGroup) ch, scale);
                } else ch.draw(c);
            } catch (Throwable x) { Log.w(TAG, "child " + ch.getClass().getSimpleName(), x); }
            c.restoreToCount(sc);
        }
    }

    static boolean hasTexture(ViewGroup g) {
        for (int i = 0; i < g.getChildCount(); i++) {
            View v = g.getChildAt(i);
            if (v instanceof TextureView) return true;
            if (v instanceof ViewGroup && hasTexture((ViewGroup) v)) return true;
        }
        return false;
    }

    void texture(Canvas c, TextureView tv, float scale) {
        if (!tv.isAvailable()) return;
        int w = tv.getWidth(), h = tv.getHeight();
        int bw = Math.max(2, Math.round(w * scale)), bh = Math.max(2, Math.round(h * scale));
        Bitmap b = tv == e.bgTv ? tvBmp : null;
        if (b == null || b.getWidth() != bw || b.getHeight() != bh) b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        b = tv.getBitmap(b);
        if (b == null) return;
        if (tv == e.bgTv) tvBmp = b;
        int sc = c.save();
        Matrix m = tv.getTransform(null);   // getBitmap() returns the untransformed surface content
        if (m != null && !m.isIdentity()) c.concat(m);
        c.drawBitmap(b, null, new Rect(0, 0, w, h), cp);
        c.restoreToCount(sc);
    }

    // ------------------------------------------------------------------ GL thread
    HandlerThread ht; Handler gh;
    EGLDisplay dpy = EGL14.EGL_NO_DISPLAY; EGLContext ctx = EGL14.EGL_NO_CONTEXT; EGLSurface surf = EGL14.EGL_NO_SURFACE;
    boolean glFailed;
    int inTex;
    volatile Bitmap spare;

    Handler gl() {
        if (gh == null) { ht = new HandlerThread("nv156fx"); ht.start(); gh = new Handler(ht.getLooper()); }
        return gh;
    }

    boolean egl() {
        if (ctx != EGL14.EGL_NO_CONTEXT) return true;
        if (glFailed) return false;
        try {
            dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
            int[] ver = new int[2];
            if (!EGL14.eglInitialize(dpy, ver, 0, ver, 1)) throw new Exception("init");
            int[] attr = {EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT, EGL14.EGL_NONE};
            EGLConfig[] cfg = new EGLConfig[1]; int[] num = new int[1];
            if (!EGL14.eglChooseConfig(dpy, attr, 0, cfg, 0, 1, num, 0) || num[0] < 1) throw new Exception("config");
            ctx = EGL14.eglCreateContext(dpy, cfg[0], EGL14.EGL_NO_CONTEXT, new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE}, 0);
            if (ctx == null || ctx == EGL14.EGL_NO_CONTEXT) throw new Exception("context");
            surf = EGL14.eglCreatePbufferSurface(dpy, cfg[0], new int[]{EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE}, 0);
            if (!EGL14.eglMakeCurrent(dpy, surf, surf, ctx)) throw new Exception("current");
            return true;
        } catch (Throwable x) {
            Log.w(TAG, "egl", x);
            glFailed = true;
            releaseEgl();
            return false;
        }
    }

    /** One processing size (preview / thumbnails) with its own targets, so switching never recompiles. */
    static final class Slot { Nv156FxGl fx; int outFbo, outTex, w, h; ByteBuffer rb; }
    final Slot main = new Slot(), small = new Slot();

    /** GL thread: effects on bitmap in (row 0 = top) at time t → result (rows bottom-up) in reuse/new bitmap, or null. */
    Bitmap process(Slot sl, Bitmap in, Nv156FxSet x, long t, Bitmap reuse) {
        if (dead || !egl()) return null;
        try {
            int W = in.getWidth(), H = in.getHeight();
            if (sl.fx == null || sl.fx.W != W || sl.fx.H != H) {
                if (sl.fx != null) sl.fx.release();
                sl.fx = new Nv156FxGl(W, H);
                if (!sl.fx.ok) { sl.fx.release(); sl.fx = null; return null; }
            }
            if (sl.outFbo == 0 || sl.w != W || sl.h != H) {
                freeOut(sl);
                int[] r = Nv156FxGl.target(W, H);
                if (r == null) return null;
                sl.outFbo = r[0]; sl.outTex = r[1]; sl.w = W; sl.h = H;
                sl.rb = ByteBuffer.allocateDirect(W * H * 4).order(ByteOrder.nativeOrder());
            }
            if (inTex == 0) {
                int[] tt = new int[1]; GLES20.glGenTextures(1, tt, 0); inTex = tt[0];
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, inTex);
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            }
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, inTex);
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, in, 0);
            sl.fx.loadUpright(inTex);
            sl.fx.end(t, x, sl.outFbo);
            Bitmap out = reuse;
            if (out == null || out.isRecycled() || out.getWidth() != W || out.getHeight() != H) out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, sl.outFbo);
            sl.rb.clear();
            GLES20.glReadPixels(0, 0, W, H, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, sl.rb);
            sl.rb.rewind();
            out.copyPixelsFromBuffer(sl.rb);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
            return out;
        } catch (Throwable e2) { Log.w(TAG, "process", e2); return null; }
    }

    static void freeOut(Slot sl) {
        if (sl.outFbo != 0) { GLES20.glDeleteFramebuffers(1, new int[]{sl.outFbo}, 0); GLES20.glDeleteTextures(1, new int[]{sl.outTex}, 0); }
        sl.outFbo = 0; sl.outTex = 0;
    }

    // ------------------------------------------------------------------ thumbnails ("^" grid)
    interface Thumbs { void on(Bitmap[] fresh, Bitmap[] old); }

    /**
     * Small previews of the current frame: fresh[id] = each new effect alone (its own strength when on, else its default),
     * old[k] = the editor's existing effect k forced on (only when withOld; Standar / Gaya Spotify). Upright bitmaps.
     */
    void thumbs(final boolean withOld, final Thumbs cb) {
        if (dead) return;
        int vw = e.frame.getWidth(), vh = e.frame.getHeight();
        int[] sz = Nv156FxPure.capSize(vw, vh, THUMB);
        if (sz[0] <= 0) return;
        final Bitmap base;
        try { base = Bitmap.createBitmap(sz[0], sz[1], Bitmap.Config.ARGB_8888); snapshot(base, vw, vh); }
        catch (Throwable x) { Log.w(TAG, "thumb capture", x); return; }
        final long t = e.nowT();
        final Nv156FxSet cur = set().copy();
        // old effects: own renderer on a copy of the state (the editor's own objects are never touched off the main thread)
        final Nv122LvR.St st0 = withOld ? e.st.copy() : null;
        final List<Nv122.Clip> clips = withOld ? new java.util.ArrayList<Nv122.Clip>(e.clips) : null;
        final Bitmap video = withOld && e.st.bg == Nv122LvR.BG_VIDEO ? tvFrame(sz[0], sz[1]) : null;
        gl().post(new Runnable() { public void run() {
            final Bitmap[] fresh = new Bitmap[Nv156FxPure.N];
            for (int id = 0; id < Nv156FxPure.N; id++) {
                if (dead) return;
                Nv156FxSet solo = new Nv156FxSet();
                solo.on[id] = true;
                solo.amt[id] = cur.on[id] ? Nv156FxPure.clampAmt(cur.amt[id]) : Nv156FxPure.DEF[id];
                Bitmap r = process(small, base, solo, t, null);
                fresh[id] = r == null ? null : upright(r);
                if (r != null) r.recycle();
            }
            final Bitmap[] old = withOld ? oldThumbs(st0, clips, video, base, t) : null;
            ov.post(new Runnable() { public void run() { if (!dead) cb.on(fresh, old); } });
        }});
    }

    Bitmap tvFrame(int w, int h) {
        try {
            if (e.bgTv == null || !e.bgTv.isAvailable()) return null;
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            c.scale(w / (float) e.bgTv.getWidth(), h / (float) e.bgTv.getHeight());
            texture(c, e.bgTv, w / (float) e.bgTv.getWidth());
            return b;
        } catch (Throwable x) { return null; }
    }

    static Bitmap upright(Bitmap glRows) {
        Bitmap u = Bitmap.createBitmap(glRows.getWidth(), glRows.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(u);
        c.scale(1, -1, u.getWidth() / 2f, u.getHeight() / 2f);
        c.drawBitmap(glRows, 0, 0, null);
        return u;
    }

    static final int[] OLD = {Nv122Fx.STARS, Nv122Fx.GLOW, Nv122Fx.SHATTER, Nv122Fx.CLOUDS, Nv122Fx.SUN, Nv122Fx.WATER};

    /** Existing effects drawn by the editor's own renderer (Nv122PvR) at thumbnail size; falls back to the plain frame. */
    static Bitmap[] oldThumbs(Nv122LvR.St st0, List<Nv122.Clip> clips, Bitmap video, Bitmap base, long t) {
        Bitmap[] o = new Bitmap[Nv122Fx.N];
        int W = base.getWidth(), H = base.getHeight();
        Nv122PvR r = null;
        try {
            r = new Nv122PvR();
            for (int k : OLD) {
                Nv122LvR.St s = st0.copy();
                s.fx.on[k] = true;
                if (s.tp != null && s.tp.on()) { o[k] = null; continue; }
                Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(b);
                boolean bgUnder = s.bg != Nv122LvR.BG_VIDEO;
                if (bgUnder) r.under(c, W, H, s, t); else { c.drawColor(0xFF000000); if (video != null) c.drawBitmap(video, 0, 0, null); r.vbg = video; }
                r.over(c, W, H, s, clips, t, bgUnder);
                o[k] = b;
            }
        } catch (Throwable x) { Log.w(TAG, "old thumbs", x); }
        finally { try { if (r != null) r.release(); } catch (Throwable ignored) {} }
        for (int k = 0; k < o.length; k++) if (o[k] == null) o[k] = base;
        return o;
    }

    // ------------------------------------------------------------------ stop
    void stop() {
        if (dead) return;
        dead = true;
        if (gh != null) gh.post(new Runnable() { public void run() {
            for (Slot sl : new Slot[]{main, small}) { try { if (sl.fx != null) sl.fx.release(); freeOut(sl); } catch (Throwable ignored) {} sl.fx = null; }
            try { if (inTex != 0) GLES20.glDeleteTextures(1, new int[]{inTex}, 0); } catch (Throwable ignored) {}
            releaseEgl();
            try { ht.quitSafely(); } catch (Throwable ignored) {}
        }});
    }

    void releaseEgl() {
        try {
            if (dpy != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
                if (surf != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(dpy, surf);
                if (ctx != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(dpy, ctx);
            }
        } catch (Throwable ignored) {}
        surf = EGL14.EGL_NO_SURFACE; ctx = EGL14.EGL_NO_CONTEXT; dpy = EGL14.EGL_NO_DISPLAY;
    }
}
