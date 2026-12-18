package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.View;
import java.io.File;

/**
 * NovarioN 1.23 r22 task 10: the YouTube layer gets the FULL app theme imagery, not only its main
 * colour — the same per-theme art as the Music layer (photo cards with leaf / CD / radio etc, deco
 * swirls + sparkles, bottom wave), the gallery photo, or a live theme's poster still.
 *
 * Perf: bitmaps come from the existing caches (Nv110Bg.art, Nv147ThLive.poster, NvBg.bmp) and are
 * decoded at most once per theme; a fresh lightweight Drawable per view only shares those bitmaps
 * (a shared Drawable instance would fight over bounds). draw() allocates nothing. A theme-colour
 * scrim (Nv177ThemePure.scrimAlpha) keeps dense YouTube text readable over the imagery.
 * Any failure falls back to the previous solid theme colour. No new permissions.
 */
public final class Nv177YtTheme {
    private Nv177YtTheme() {}

    /** Set view's background to the themed imagery (or solid bg when the theme has no imagery). */
    public static void apply(View v, int bg, boolean dark) {
        if (v == null) return;
        try { v.setBackground(background(v.getContext(), bg, dark)); }
        catch (Throwable t) { try { v.setBackgroundColor(bg); } catch (Throwable ignored) {} }
    }

    /** Themed background drawable for a window/root; never null. */
    public static Drawable background(Context c, int bg, boolean dark) {
        try {
            if (c == null) return new ColorDrawable(bg);
            int mode = Nv160Set.effMode();
            int live = 0;
            try { live = Nv145Th.live(); } catch (Throwable ignored) {}
            // Efisien substitutes Blue Frost for live/video (effMode), so live art only when really live
            int kind = Nv177ThemePure.artKind(Nv105Theme.configured(), mode, mode == Nv105Theme.M_BLACK ? live : 0);
            switch (kind) {
                case Nv177ThemePure.ART_COLOUR: {
                    Bitmap[] b = Nv110Bg.art(c, mode);   // cached decode, shared bitmaps
                    if (b == null || (b[0] == null && b[1] == null && b[2] == null)) break;
                    Drawable art = new Nv110Bg.Art(bg, Nv105Theme.isDarkMode(mode) && Nv110Bg.KEY111[mode] == null, b);
                    return new Scrim(art, bg, dark);
                }
                case Nv177ThemePure.ART_LIVE: {
                    Bitmap bmp = Nv147ThLive.poster(c, live, false);
                    if (bmp == null || bmp.isRecycled()) break;
                    // r23 task 8: live theme actually moves in the YouTube layer (animated
                    // pan/zoom + light sweep over the poster; pauses when not visible/Efisien)
                    boolean anim = true;
                    try { anim = Nv159SetPure.heavyThemeAllowed(Nv157Mode.mode()) && !Nv145ThLive.reducedMotion(c); } catch (Throwable ignored) {}
                    return new Scrim(new Nv179Live(bg, bmp, anim), bg, dark);
                }
                case Nv177ThemePure.ART_GALLERY: {
                    Bitmap bmp = gallery(c);
                    if (bmp == null || bmp.isRecycled()) break;
                    return new Scrim(new Cover(bg, bmp), bg, dark);
                }
                default:
                    break;
            }
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "177 yt theme", t);
        }
        return new ColorDrawable(bg);
    }

    // gallery photo: prefer the already-decoded NvBg bitmap; else decode the file once, downsampled,
    // cached by (path,lastModified,length) so a new pick is seen and scrolling never decodes.
    private static volatile Bitmap galBmp;
    private static volatile String galKey;

    static Bitmap gallery(Context c) {
        try { Bitmap b = NvBg.bmp; if (b != null && !b.isRecycled()) return b; } catch (Throwable ignored) {}
        try {
            File f = NvBg.file(c);
            if (f == null || !f.exists()) return null;
            String k = f.getAbsolutePath() + "|" + f.lastModified() + "|" + f.length();
            Bitmap b = galBmp;
            if (k.equals(galKey) && b != null && !b.isRecycled()) return b;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            int s = 1;
            while (o.outWidth / (s * 2) >= 720 && o.outHeight / (s * 2) >= 720) s *= 2;
            o.inJustDecodeBounds = false;
            o.inSampleSize = s;
            b = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            if (b != null) { galBmp = b; galKey = k; }
            return b;
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "177 gallery", t);
            return null;
        }
    }

    /** Centre-crop cover bitmap over the solid theme colour (gallery / live poster). */
    static final class Cover extends Drawable {
        final int bg;
        final Bitmap bmp;
        final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        final Rect src = new Rect();

        Cover(int bg, Bitmap bmp) { this.bg = bg; this.bmp = bmp; }

        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            c.drawColor(bg);
            int w = b.width(), h = b.height();
            if (w <= 0 || h <= 0 || bmp.isRecycled()) return;
            float scale = Math.max((float) w / bmp.getWidth(), (float) h / bmp.getHeight());
            int sw = Math.min(bmp.getWidth(), Math.round(w / scale));
            int sh = Math.min(bmp.getHeight(), Math.round(h / scale));
            int sx = (bmp.getWidth() - sw) / 2, sy = (bmp.getHeight() - sh) / 2;
            src.set(sx, sy, sx + sw, sy + sh);
            c.drawBitmap(bmp, src, b, p);
        }

        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    /** Imagery + theme-colour scrim. r24 task 6 ROOT CAUSE: inner animated drawable
     *  never got a Callback (only the Scrim did), so scheduleSelf/invalidateSelf were
     *  no-ops and the live theme froze as a poster. Forward callback + visibility. */
    static final class Scrim extends Drawable implements Drawable.Callback {
        final Drawable art;
        final Paint p = new Paint();

        Scrim(Drawable art, int bg, boolean dark) {
            this.art = art;
            art.setCallback(this);   // r24: Drawable.setCallback is final; wire inner here
            p.setColor((Nv177ThemePure.scrimColor(bg, dark) & 0x00FFFFFF) | (Nv177ThemePure.scrimAlpha(dark) << 24));
        }

        @Override public boolean setVisible(boolean visible, boolean restart) {
            boolean r = super.setVisible(visible, restart);
            art.setVisible(visible, restart);
            return r;
        }
        public void invalidateDrawable(Drawable who) { invalidateSelf(); }
        public void scheduleDrawable(Drawable who, Runnable what, long when) {
            Callback cb = getCallback();
            if (cb != null) cb.scheduleDrawable(this, what, when);
        }
        public void unscheduleDrawable(Drawable who, Runnable what) {
            Callback cb = getCallback();
            if (cb != null) cb.unscheduleDrawable(this, what);
        }
        @Override protected void onBoundsChange(Rect bounds) { art.setBounds(bounds); }

        @Override public void draw(Canvas c) {
            art.draw(c);
            c.drawRect(getBounds(), p);
        }

        @Override public void setAlpha(int a) { art.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { art.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }
}
