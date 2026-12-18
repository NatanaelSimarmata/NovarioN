package com.novarion.app.nv;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import androidx.compose.material3.ColorScheme;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.List;


public final class Nv111 {
    private Nv111() {}

    static volatile ColorScheme CS;

    static long c(int argb) { return NvTheme.c(argb); }
    static int argb(long v) { return NvTheme.argb(v); }
    static float lum(int col) { try { return NvBg.luminance(col | 0xFF000000); } catch (Throwable t) { return 0.5f; } }

    static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return 0xFF000000 | (Math.round(ar + (br - ar) * t) << 16) | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
    }


    static ColorScheme note(ColorScheme cs) { if (cs != null) CS = cs; return cs; }


    static int page(ColorScheme cs) {
        try {
            int b = argb(cs.background);
            if ((b >>> 24) == 0xFF) return b;
            int m = Nv160Set.effMode();
            if (m >= Nv105Theme.M_WHITE && m <= Nv105Theme.M_TEAL) return Nv105Theme.MODE_BG[m];

            return lum(argb(cs.onSurface)) < 0.5f ? 0xFFF4F4F4 : 0xFF101018;
        } catch (Throwable t) { return 0xFF101018; }
    }


    static int card(ColorScheme cs) {
        try {
            int p = page(cs), k = argb(cs.surfaceContainer);
            float a = ((k >>> 24) & 255) / 255f;
            return mix(p, k | 0xFF000000, a);
        } catch (Throwable t) { return 0xFF202428; }
    }

    static int on(int surface) { return lum(surface) < 0.5f ? 0xFFFFFFFF : 0xFF14161A; }
    static int onV(int surface) { return lum(surface) < 0.5f ? 0xC8FFFFFF : 0xB314161A; }
    static int onO(int surface) { return lum(surface) < 0.5f ? 0x99FFFFFF : 0x8014161A; }


    public static long onCard(ColorScheme cs) { try { return c(on(card(cs))); } catch (Throwable t) { return cs.onSurface; } }
    public static long onCardV(ColorScheme cs) { try { return c(onV(card(cs))); } catch (Throwable t) { return cs.onSurfaceVariant; } }
    public static long onCardO(ColorScheme cs) { try { return c(onO(card(cs))); } catch (Throwable t) { return cs.outline; } }
    public static long onPage(ColorScheme cs) { try { return c(on(page(cs))); } catch (Throwable t) { return cs.onSurface; } }
    public static long onPageV(ColorScheme cs) { try { return c(onV(page(cs))); } catch (Throwable t) { return cs.onSurfaceVariant; } }


    static ColorScheme cs() { return CS; }
    static int cardArgb(int fallback) { ColorScheme s = CS; return s == null ? fallback : card(s); }
    static int pageArgb(int fallback) { ColorScheme s = CS; return s == null ? fallback : page(s); }


    static boolean transparent() {
        try {
            if (Nv110Bg.on()) return true;
            return Nv105Theme.configured() && Nv160Set.effMode() == Nv105Theme.M_GALLERY && NvBg.active();
        } catch (Throwable t) { return false; }
    }


    public static float titleAlpha(float a, boolean present) {
        try {
            if (!transparent()) return a;
            if (present) return 0f;
            Nv110Lib.Dash d = Nv110Lib.CUR.get();
            if (d != null && d.isAttachedToWindow() && d.isShown()) return 0f;
        } catch (Throwable ignored) {}
        return a;
    }


    static final float P = 0.16f;
    static volatile float px;
    static float target = -1f;
    static ValueAnimator anim;
    static volatile WeakReference<Drawable> BG = new WeakReference<Drawable>(null);

    static void attach(Drawable d) { BG = new WeakReference<Drawable>(d); }


    public static void tab(List tabs, int i) {
        try {
            int n = tabs == null ? 4 : tabs.size();
            if (i < 0 || n < 2) return;
            go(Math.min(1f, i / (float) (n - 1)));
        } catch (Throwable t) { Log.w(NvCtx.TAG, "111 tab", t); }
    }


    public static void rail(List tabs, String route) {
        try {
            if (tabs == null || route == null) return;
            for (int i = 0; i < tabs.size(); i++) {
                Object o = tabs.get(i);
                if (o != null && hasString(o, route)) { tab(tabs, i); return; }
            }
        } catch (Throwable t) { Log.w(NvCtx.TAG, "111 rail", t); }
    }

    static boolean hasString(Object o, String s) {
        for (Class<?> k = o.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (f.getType() != String.class || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                try { f.setAccessible(true); if (s.equals(f.get(o))) return true; } catch (Throwable ignored) {}
            }
        }
        return false;
    }

    static void go(final float t) {
        if (Math.abs(t - target) < 0.001f) return;
        boolean first = target < 0f;
        target = t;
        if (anim != null) { anim.cancel(); anim = null; }
        if (first || !Nv157Mode.animate()) { px = t; inval(); return; }
        ValueAnimator a = ValueAnimator.ofFloat(px, t);
        a.setDuration(480);
        a.setInterpolator(new DecelerateInterpolator(1.6f));
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator v) { px = (Float) v.getAnimatedValue(); inval(); }
        });
        anim = a;
        a.start();
    }

    static void inval() {
        Drawable d = BG.get();
        if (d != null) d.invalidateSelf();
    }


    public static Drawable gallery(Bitmap b) {
        Drawable d = new Gallery(b);
        attach(d);
        return d;
    }

    static final class Gallery extends Drawable {
        final Bitmap b;
        final Matrix m = new Matrix();
        final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        Gallery(Bitmap b) { this.b = b; }

        @Override public void draw(Canvas c) {
            Rect r = getBounds();
            int w = r.width(), h = r.height();
            if (w <= 0 || h <= 0 || b == null) return;
            c.drawColor(0xFF000000);
            float tw = w * (1f + P);
            float s = Math.max(tw / b.getWidth(), h / (float) b.getHeight());
            float bw = b.getWidth() * s, bh = b.getHeight() * s;
            float excess = bw - w;
            float x = r.left - (excess - P * w) / 2f - px * P * w;
            float y = r.top + (h - bh) / 2f;
            m.reset();
            m.postScale(s, s);
            m.postTranslate(x, y);
            c.drawBitmap(b, m, p);
        }

        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }
}
