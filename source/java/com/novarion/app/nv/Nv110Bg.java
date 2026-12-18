package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.Log;
import java.io.InputStream;

/**
 * NovarioN 1.10 item 6 (Nova 08:57): the 5 colour theme modes (Putih, Hitam, Krem, Blue Frost, Biru tua kehijauan) use the
 * 1.05 welcome-screen art as window background — photo cards (sunset, B&W flower, vinyl), swirls, sparkles and the bottom wave —
 * without any text / logo / buttons. Photos keep their colours; swirls, sparkles and wave are lightened on the dark modes.
 * Compose background/surface become transparent for these modes (same mechanism as the gallery photo mode).
 */
public final class Nv110Bg {
    private Nv110Bg() {}

    static Bitmap photos, deco, wave;
    /** 1.11 item 5: per-theme art (Putih, Hitam, Blue Frost, Biru tua kehijauan); Krem keeps the bg110 welcome art. */
    static final String[] KEY111 = {"putih", "hitam", null, "frost", "teal"};
    static final Bitmap[][] ART111 = new Bitmap[5][];

    /** true for the 5 colour modes when a theme is configured. */
    public static boolean on() {
        try {
            if (NvCtx.ctx() == null || !Nv105Theme.configured()) return false;
            if (Nv174Ui.glassAmtMode() == 2) return false;   // 220 Rendah polos tanpa art
            int m = Nv160Set.effMode();   // r9-set: art follows the effective theme, also in Efisien
            return m >= Nv105Theme.M_WHITE && m <= Nv105Theme.M_TEAL;
        } catch (Throwable t) { return false; }
    }

    static Bitmap asset(Context c, String n) {
        InputStream in = null;
        try {
            in = c.getAssets().open("nv105/" + n);
            return BitmapFactory.decodeStream(in);
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "110 bg asset " + n, t);
            return null;
        } finally { try { if (in != null) in.close(); } catch (Throwable ignored) {} }
    }

    static synchronized void load(Context c) {
        if (photos == null) photos = asset(c, "bg110_photos.webp");
        if (deco == null) deco = asset(c, "bg110_deco.webp");
        if (wave == null) wave = asset(c, "bg110_wave.webp");
    }

    /** {photos, deco, wave} for a colour mode; null entries = missing asset. */
    static synchronized Bitmap[] art(Context c, int m) {
        String k = (m >= 0 && m < KEY111.length) ? KEY111[m] : null;
        if (k == null) { load(c); return new Bitmap[]{photos, deco, wave}; }
        if (ART111[m] == null) {
            Bitmap[] b = {asset(c, "bg111_" + k + "_photos.webp"), asset(c, "bg111_" + k + "_deco.webp"), asset(c, "bg111_" + k + "_wave.webp")};
            if (b[0] == null) { load(c); return new Bitmap[]{photos, deco, wave}; }
            ART111[m] = b;
        }
        return ART111[m];
    }

    /** First instruction of NvBg.apply(Activity): true = handled (skip the gallery code). */
    public static boolean apply(Activity a) {
        try { if (Nv145Th.apply(a)) return true; } catch (Throwable t) { Log.w(NvCtx.TAG, "145 bg", t); }   // 1.08 live themes / gallery video
        // r9-set: no Efisien plain-bg override — colour themes keep their art below, a gallery-photo
        // theme falls through to NvBg's photo (locked as-is), video/live already became Blue Frost.
        try {
            if (a == null || !on()) return false;
            int m = Nv160Set.effMode();   // r9-set
            Bitmap[] b = art(a, m);
            Art d = new Art(Nv105Theme.MODE_BG[m], Nv105Theme.isDarkMode(m) && KEY111[m] == null, b);
            a.getWindow().setBackgroundDrawable(d);
            Nv111.attach(d);
            return true;
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "110 bg apply", t);
            return false;
        }
    }

    /** Also used by the Tentang screen preview etc. */
    static final class Art extends Drawable {
        final int bg; final boolean dark;
        final Paint pp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        final Paint dp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final Rect src = new Rect();
        final Bitmap photos, deco, wave;

        Art(int bg, boolean dark, Bitmap[] b) {
            this.bg = bg; this.dark = dark;
            this.photos = b[0]; this.deco = b[1]; this.wave = b[2];
            pp.setAlpha(dark ? 225 : 240);
            if (dark) {
                // swirls / sparkles / wave: 45 % original + 55 % soft light tint so they stay visible on black / dark teal
                int tint = bg == 0xFF000000 ? 0xFFF0B8C0 : 0xFFBFEDE4;
                float k = 0.45f, t = 0.55f;
                ColorMatrix cm = new ColorMatrix(new float[]{
                        k, 0, 0, 0, t * ((tint >> 16) & 255),
                        0, k, 0, 0, t * ((tint >> 8) & 255),
                        0, 0, k, 0, t * (tint & 255),
                        0, 0, 0, 1, 0});
                dp.setColorFilter(new ColorMatrixColorFilter(cm));
                dp.setAlpha(200);
            } else {
                dp.setAlpha(235);
            }
        }

        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            c.drawColor(bg);
            float w = b.width();
            if (w <= 0) return;
            float s = w / 835f;
            // top art (landscape: keep it at most ~60 % of the height)
            float th = 672f * s;
            float maxH = b.height() * 0.62f;
            float sc = th > maxH ? maxH / th : 1f;
            // 1.11 parallax: art is (1 + P) wide and slides left by px * P * w (Beranda = base)
            float k = 1f + Nv111.P, sh = Nv111.P * w * sc * Nv111.px;
            float aw = w * sc * k, ah = th * sc * k;
            float x0 = b.left + (w - aw) + Nv111.P * w * sc - sh;  // portrait: starts at the left edge; landscape: right side
            r.set(x0, b.top, x0 + aw, b.top + ah);
            if (deco != null) c.drawBitmap(deco, null, r, dp);
            if (photos != null) c.drawBitmap(photos, null, r, pp);
            if (wave != null) {
                float wh = 144f * s * (sc < 1f ? Math.max(0.6f, sc) : 1f);
                float wx = b.left - Nv111.P * w * Nv111.px;
                r.set(wx, b.bottom - wh, wx + w * (1f + Nv111.P), b.bottom);
                c.drawBitmap(wave, null, r, dp);
            }
        }

        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }
}
