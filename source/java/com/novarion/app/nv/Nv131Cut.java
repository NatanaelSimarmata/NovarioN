package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;
import com.metrolist.music.poster.cutout.CutoutOutcome;
import com.metrolist.music.poster.cutout.PosterCutout;

/**
 * NovarioN 1.22 vc31 (Poster rev.): "Potong orang" in the new Poster. Runs the app's existing on-device person cut-out
 * (PosterCutout + bundled assets/poster/modnet_q.bin, the same engine the old poster used) behind our own UI.
 * PosterCutout.cut() is a Kotlin suspend function that never really suspends (it only checks the coroutine context), so it
 * is called synchronously on a worker thread with a plain context. Never call on the main thread.
 */
final class Nv131Cut {
    static final String TAG = NvCtx.TAG;
    static final int OK = 0, NO_SUBJECT = 1, FAILED = 2;
    static final int MAX_SIDE = 1280;

    interface Prog { void on(int pct); }

    static final class Res {
        int code = FAILED; Bitmap bmp;                    // cut-out, cropped to the person (+ small margin)
        float cropL, cropT, cropW, cropH;                 // crop rectangle as fractions of the source picture
    }

    static Res run(Context c, Bitmap src, final Prog prog) {
        Res r = new Res();
        Bitmap work = null;
        try {
            if (src == null || src.getWidth() < 8 || src.getHeight() < 8) return r;
            float k = Math.min(1f, MAX_SIDE / (float) Math.max(src.getWidth(), src.getHeight()));
            int w = Math.max(8, Math.round(src.getWidth() * k)), h = Math.max(8, Math.round(src.getHeight() * k));
            work = Bitmap.createScaledBitmap(src, w, h, true);
            if (work.getConfig() != Bitmap.Config.ARGB_8888) { Bitmap b = work.copy(Bitmap.Config.ARGB_8888, false); if (work != src) work.recycle(); work = b; }
            int[] px = new int[w * h];
            work.getPixels(px, 0, w, 0, 0, w, h);
            kotlin.jvm.functions.Function1 f = new kotlin.jvm.functions.Function1() {
                public Object invoke(Object o) {
                    try {
                        if (prog != null && o instanceof Number) {
                            float v = ((Number) o).floatValue();
                            prog.on(Math.max(0, Math.min(99, Math.round(v <= 1.0001f ? v * 100f : v))));
                        }
                    } catch (Throwable ignored) {}
                    return kotlin.Unit.INSTANCE;
                }
            };
            kotlin.coroutines.jvm.internal.ContinuationImpl cont =
                    new kotlin.coroutines.jvm.internal.ContinuationImpl(null, kotlin.coroutines.EmptyCoroutineContext.INSTANCE) {};
            Object out = PosterCutout.cut(c.getApplicationContext(), px, w, h, f, cont);
            if (out instanceof CutoutOutcome.NoSubject) { r.code = NO_SUBJECT; return r; }
            if (!(out instanceof CutoutOutcome.Done)) {
                if (out instanceof CutoutOutcome.Failed) Log.w(TAG, "cutout failed: " + ((CutoutOutcome.Failed) out).reason);
                return r;
            }
            CutoutOutcome.Done d = (CutoutOutcome.Done) out;
            byte[] al = d.alpha;
            if (al == null || al.length < d.w * d.h || d.w <= 0 || d.h <= 0) return r;
            // matte -> alpha (scale if the matte size differs)
            int minX = w, minY = h, maxX = -1, maxY = -1;
            for (int y = 0; y < h; y++) {
                int my = d.h == h ? y : Math.min(d.h - 1, y * d.h / h);
                for (int x = 0; x < w; x++) {
                    int mx = d.w == w ? x : Math.min(d.w - 1, x * d.w / w);
                    int a = al[my * d.w + mx] & 0xFF;
                    int i = y * w + x;
                    px[i] = (a << 24) | (px[i] & 0xFFFFFF);
                    if (a > 24) { if (x < minX) minX = x; if (x > maxX) maxX = x; if (y < minY) minY = y; if (y > maxY) maxY = y; }
                }
            }
            if (maxX < 0) { r.code = NO_SUBJECT; return r; }
            int m = Math.round(Math.max(w, h) * 0.03f);
            minX = Math.max(0, minX - m); minY = Math.max(0, minY - m); maxX = Math.min(w - 1, maxX + m); maxY = Math.min(h - 1, maxY + m);
            int cw = maxX - minX + 1, ch = maxY - minY + 1;
            Bitmap o = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888);
            o.setPixels(px, minY * w + minX, w, 0, 0, cw, ch);
            r.bmp = o; r.code = OK;
            r.cropL = minX / (float) w; r.cropT = minY / (float) h; r.cropW = cw / (float) w; r.cropH = ch / (float) h;
            return r;
        } catch (Throwable e) {
            Log.w(TAG, "cutout", e);
            r.code = FAILED; r.bmp = null;
            return r;
        } finally {
            if (work != null && work != src) try { work.recycle(); } catch (Throwable ignored) {}
        }
    }
}
