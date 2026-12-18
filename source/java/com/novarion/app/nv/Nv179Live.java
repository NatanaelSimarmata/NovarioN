package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

/**
 * r23 task 8: animated live-theme background for surfaces that only take a Drawable
 * (YouTube layer). Slow pan/zoom (Ken Burns) + drifting light sweep over the live
 * theme poster, ~20 fps, self-scheduling only while bounds are non-empty and the
 * drawable is visible; static in Efisien / reduced motion (animate=false).
 */
public final class Nv179Live extends Drawable implements Runnable {
    final int bg; final Bitmap bmp; final boolean animate;
    final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    final Paint sweep = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Matrix m = new Matrix();
    boolean scheduled;

    public Nv179Live(int bg, Bitmap bmp, boolean animate) {
        this.bg = bg; this.bmp = bmp; this.animate = animate;
    }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        c.drawColor(bg);
        int w = b.width(), h = b.height();
        if (w <= 0 || h <= 0 || bmp == null || bmp.isRecycled()) return;
        float phase = Nv179Pure.livePhase(SystemClock.uptimeMillis(), animate);
        float zoom = Nv180Pure.liveZoom(phase);   // r24: visible motion 1.06..1.20
        float scale = Math.max((float) w / bmp.getWidth(), (float) h / bmp.getHeight()) * zoom;
        float bw = bmp.getWidth() * scale, bh = bmp.getHeight() * scale;
        float panX = Nv180Pure.livePanX(phase) * Math.max(0f, bw - w);
        float panY = Nv180Pure.livePanY(phase) * Math.max(0f, bh - h);
        m.setScale(scale, scale);
        m.postTranslate(b.left + (w - bw) / 2f + panX, b.top + (h - bh) / 2f + panY);
        c.drawBitmap(bmp, m, p);
        if (animate) {
            float x = b.left + ((phase * 1.4f) % 1.4f - 0.2f) * w;
            sweep.setShader(new LinearGradient(x - w * 0.18f, b.top, x + w * 0.18f, b.bottom,
                    new int[]{0x00000000, 0x22FFFFFF, 0x00000000}, null, Shader.TileMode.CLAMP));
            c.drawRect(b, sweep);
            schedule();
        }
    }

    void schedule() {
        if (scheduled || !animate) return;
        scheduled = true;
        scheduleSelf(this, SystemClock.uptimeMillis() + 40);   // ~25 fps, Efisien-safe via animate flag
    }

    @Override public void run() {
        scheduled = false;
        Rect b = getBounds();
        if (animate && isVisible() && b.width() > 0 && b.height() > 0) invalidateSelf();
    }

    @Override public boolean setVisible(boolean visible, boolean restart) {
        boolean r = super.setVisible(visible, restart);
        if (visible) invalidateSelf(); else { unscheduleSelf(this); scheduled = false; }
        return r;
    }

    @Override public void setAlpha(int a) { p.setAlpha(a); }
    @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
