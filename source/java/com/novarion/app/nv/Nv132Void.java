package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.media.Image;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;

/**
 * NovarioN 1.22 vc32 (task 8): Poster template "Void Yin-Yang" = Nova's own yin-yang video
 * (assets/nv132/void.mp4: H.264, no audio, 1084x720, 30 fps, 299 frames, grid lines removed; looped).
 * The clip is black/white only, so the luma (Y) plane is used directly as an ALPHA_8 mask drawn in white on the
 * frame's background colour. The backgrounds are solid, so the clip is fitted so the whole circle stays visible
 * and the rest of the canvas is filled with the same colour (no seam) for all 8 sizes.
 * Still PNG/JPG uses one representative frame (assets/nv132/void-still.jpg).
 */
final class Nv132Void {
    static final String TAG = "NvVoid";
    static final int VW = 1084, VH = 720, N = 299, FPS = 30;
    static final float CX = 540f, CY = 352f, DIAM = 660f;   // circle centre and diameter incl. glow, in clip pixels

    MediaExtractor ex; MediaCodec dec; boolean eos, inEos; int cur = -1; long fails;
    Bitmap mask; byte[] row; ByteBuffer buf; int bg = 0xFF000000;
    static Bitmap still; static int stillBg = 0xFF000000;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    static File file(Context c) throws Exception {
        File f = new File(c.getCacheDir(), "nv132-void-1.mp4");
        if (f.exists() && f.length() > 0) return f;
        File tmp = new File(f.getPath() + ".tmp");
        InputStream in = c.getAssets().open("nv132/void.mp4");
        OutputStream o = new FileOutputStream(tmp);
        try { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); } finally { in.close(); o.close(); }
        if (!tmp.renameTo(f)) throw new IllegalStateException("rename");
        return f;
    }

    /** Draws the template background for time T (ms); still = representative frame. */
    void draw(Canvas c, int W, int H, long T, boolean stillFrame) {
        Context ctx = NvCtx.ctx();
        Bitmap b = null; int col = 0xFF000000; boolean alpha = true;
        if (!stillFrame && ctx != null && fails < 3) {
            try { int idx = (int) ((T * FPS / 1000L) % N); if (idx < 0) idx += N; if (frame(ctx, idx)) { b = mask; col = bg; } }
            catch (Throwable e) { fails++; Log.w(TAG, "void frame", e); closeCodec(); }
        }
        if (b == null) {
            if (still == null && ctx != null) {
                try {
                    InputStream in = ctx.getAssets().open("nv132/void-still.jpg");
                    try { still = BitmapFactory.decodeStream(in); } finally { in.close(); }
                    if (still != null) stillBg = (still.getPixel(20, 20) & 0xFF) > 127 ? 0xFFFFFFFF : 0xFF000000;
                } catch (Throwable e) { Log.w(TAG, "void still", e); }
            }
            b = still; col = stillBg; alpha = false;
        }
        c.drawColor(col);
        if (b == null) return;
        boolean wide = W >= H;
        float s = Math.max(W / (float) VW, H / (float) VH);                 // cover
        s = Math.min(s, Math.min(W, H) * (wide ? 1.0f : 0.96f) / DIAM);   // ... but never cut the yin-yang
        float x = W * 0.5f - CX * s, y = (wide ? H * 0.5f : H * 0.40f) - CY * s;
        Matrix m = new Matrix(); m.setScale(s, s); m.postTranslate(x, y);
        if (alpha) {
            // luma mask: black under the clip, then white * mask -> exact grey levels; outside = background colour
            android.graphics.RectF r = new android.graphics.RectF(0, 0, VW, VH); m.mapRect(r);
            p.setColor(0xFF000000); c.drawRect(r, p);
            p.setColor(0xFFFFFFFF);
        } else p.setColor(0xFFFFFFFF);
        c.drawBitmap(b, m, p);
    }

    boolean frame(Context ctx, int idx) throws Exception {
        if (idx == cur && mask != null) return true;
        if (dec == null || idx < cur || idx > cur + 45) open(ctx);
        while (cur < idx) {
            if (!step()) { open(ctx); if (!step()) return false; }
        }
        return mask != null;
    }

    void open(Context ctx) throws Exception {
        closeCodec();
        ex = new MediaExtractor();
        ex.setDataSource(file(ctx).getPath());
        int tr = -1; MediaFormat f = null;
        for (int i = 0; i < ex.getTrackCount(); i++) {
            MediaFormat g = ex.getTrackFormat(i);
            String mm = g.getString(MediaFormat.KEY_MIME);
            if (mm != null && mm.startsWith("video/")) { tr = i; f = g; break; }
        }
        if (tr < 0) throw new IllegalStateException("no video track");
        ex.selectTrack(tr);
        dec = MediaCodec.createDecoderByType(f.getString(MediaFormat.KEY_MIME));
        f.setInteger(MediaFormat.KEY_COLOR_FORMAT, android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
        dec.configure(f, null, null, 0);
        dec.start();
        eos = false; inEos = false; cur = -1;
    }

    /** Decodes the next frame into mask. */
    boolean step() {
        MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
        for (int guard = 0; guard < 400 && !eos; guard++) {
            if (!inEos) {
                int ii = dec.dequeueInputBuffer(2000);
                if (ii >= 0) {
                    ByteBuffer ib = dec.getInputBuffer(ii);
                    int n = ex.readSampleData(ib, 0);
                    if (n < 0) { dec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inEos = true; }
                    else { dec.queueInputBuffer(ii, 0, n, ex.getSampleTime(), 0); ex.advance(); }
                }
            }
            int oi = dec.dequeueOutputBuffer(bi, 4000);
            if (oi >= 0) {
                if ((bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) eos = true;
                boolean got = false;
                if (bi.size > 0) {
                    Image im = dec.getOutputImage(oi);
                    if (im != null) { try { copyY(im); got = true; } finally { im.close(); } }
                }
                dec.releaseOutputBuffer(oi, false);
                if (got) { cur++; return true; }
            }
        }
        return false;
    }

    void copyY(Image im) {
        Image.Plane y = im.getPlanes()[0];
        ByteBuffer src = y.getBuffer();
        int rs = y.getRowStride(), ps = y.getPixelStride();
        int w = Math.min(VW, im.getWidth()), h = Math.min(VH, im.getHeight());
        if (mask == null) { mask = Bitmap.createBitmap(VW, VH, Bitmap.Config.ALPHA_8); buf = ByteBuffer.allocateDirect(VW * VH); row = new byte[Math.max(rs, VW)]; }
        if (mask.getRowBytes() != VW) throw new IllegalStateException("rowBytes " + mask.getRowBytes());
        buf.clear();
        for (int r = 0; r < VH; r++) {
            int rr = Math.min(r, h - 1);
            src.position(rr * rs);
            if (ps == 1) {
                src.get(row, 0, Math.min(w, src.remaining()));
            } else {
                for (int i = 0; i < w; i++) row[i] = src.get(rr * rs + i * ps);
            }
            // limited range (16..235) -> full range
            for (int i = 0; i < VW; i++) {
                int v = ((row[Math.min(i, w - 1)] & 0xFF) - 16) * 255 / 219;
                row[i] = (byte) (v < 0 ? 0 : v > 255 ? 255 : v);
            }
            buf.put(row, 0, VW);
            if (r == 20) bg = (row[540] & 0xFF) > 127 ? 0xFFFFFFFF : 0xFF000000;
        }
        buf.flip();
        mask.copyPixelsFromBuffer(buf);
    }

    void closeCodec() {
        try { if (dec != null) { dec.stop(); } } catch (Throwable ignored) {}
        try { if (dec != null) { dec.release(); } } catch (Throwable ignored) {}
        try { if (ex != null) ex.release(); } catch (Throwable ignored) {}
        dec = null; ex = null; cur = -1;
    }

    void release() {
        closeCodec();
        if (mask != null) { mask.recycle(); mask = null; }
    }
}
