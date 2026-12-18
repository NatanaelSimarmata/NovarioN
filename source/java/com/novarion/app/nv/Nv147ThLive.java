package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import java.io.File;
import java.io.InputStream;

/**
 * NovarioN 1.10 (vc47) task 3: the three live themes ("Tema Hidup") are Nova's own videos (visuals only, no audio track):
 *   1 Alam = autumn forest with falling leaves, 2 Bintang-bintang & Asteroid = night sky with a shooting star,
 *   3 Aurora = aurora over snowy peaks + lake. assets/nv147/*.mp4 (H.264 Main, 30 fps, ~6 s, stored uncompressed: mp4 is
 *   in apktool doNotCompress) played at 1x straight from the APK (openFd) through Nv145ThVid.VidView (muted, looping, no
 *   audio focus -> music keeps playing, pauses when the window is hidden, released on detach, Nv111 parallax).
 * Replaces the 1.08 procedural drawables (Nv145ThLive, now unused for these themes) and the 1.09 Pexels Alam (removed).
 *  - Window background = Poster (first frame, same cover/focus maths) -> no black flash before the first video frame,
 *    and the still image when system animations are off (reduced motion) or if the video cannot play.
 *  - Landscape: scale-to-cover with a vertical focus per theme (Nv147ThMath), never stretched, no black bars.
 *  - A dark gradient scrim per theme keeps the light Hitam text readable.
 * Storage unchanged (tm_mode Hitam + th145_live 1..3), so an existing selection simply shows the new video.
 */
public final class Nv147ThLive {
    private Nv147ThLive() {}

    static final String TAG_BOX = "nv147live";
    static final String TAG_OLD146 = "nv146alam";
    static final Bitmap[] FULL = new Bitmap[4];
    static final Bitmap[] SMALL = new Bitmap[4];
    static boolean cleaned;

    static synchronized Bitmap poster(Context c, int k, boolean small) {
        k = Nv147ThMath.kind(k);
        Bitmap[] cache = small ? SMALL : FULL;
        if (cache[k] != null && !cache[k].isRecycled()) return cache[k];
        if (!small) for (int i = 1; i <= 3; i++) if (i != k) FULL[i] = null;   // keep one full-size poster in memory
        InputStream in = null;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            if (small) { o.inSampleSize = k == 2 ? 2 : 4; o.inPreferredConfig = Bitmap.Config.RGB_565; }
            in = c.getAssets().open(small ? Nv147ThMath.TILE[k] : Nv147ThMath.POSTER[k]);
            cache[k] = BitmapFactory.decodeStream(in, null, o);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "147 th poster " + k, t); cache[k] = null; }
        finally { try { if (in != null) in.close(); } catch (Throwable ignored) {} }
        return cache[k];
    }

    /** One-time: delete the 1.09 openFd-fallback copy of the removed Pexels clip (up to 2.6 MB). */
    static void cleanup146(Context c) {
        if (cleaned) return;
        cleaned = true;
        try {
            File d = c.getFilesDir();
            File f = new File(d, "nv146_alam.mp4"); if (f.exists()) f.delete();
            File t = new File(d, "nv146_alam.tmp"); if (t.exists()) t.delete();
        } catch (Throwable ignored) {}
    }

    static String tag(int k) { return TAG_BOX + ":" + k; }

    static final Poster[] POSTERS = new Poster[4];   // r19-perf: was a new Poster + window-bg swap per onResume

    /** Called from Nv145Th.apply while a live theme is on (every onResume). */
    static void attach(Activity a, int kind) {
        final int k = Nv147ThMath.kind(kind);
        try {
            Poster bg = POSTERS[k];
            if (bg == null || bg.bmp != poster(a, k, false)) { bg = new Poster(a, k); POSTERS[k] = bg; }
            a.getWindow().setBackgroundDrawable(bg);
            Nv111.attach(bg);
            ViewGroup content = (ViewGroup) a.findViewById(android.R.id.content);
            if (content == null) return;
            // keep the running box of the same theme; drop other kinds and the 1.09 Alam box
            for (int i = content.getChildCount() - 1; i >= 0; i--) {
                View ch = content.getChildAt(i);
                Object t = ch.getTag();
                if (!(t instanceof String)) continue;
                String s = (String) t;
                if (s.equals(tag(k)) && i == 0) {
                    // r23 task 8: a kept box whose video never prepared / was released showed a
                    // still poster forever. Restart it; only keep a genuinely playing box.
                    boolean alive = false;
                    if (ch instanceof ViewGroup) {
                        ViewGroup vg = (ViewGroup) ch;
                        for (int j = 0; j < vg.getChildCount(); j++)
                            if (vg.getChildAt(j) instanceof Nv145ThVid.VidView) {
                                Nv145ThVid.VidView vv = (Nv145ThVid.VidView) vg.getChildAt(j);
                                alive = vv.mp != null && vv.prepared;
                                if (alive && !vv.still) { try { if (!vv.mp.isPlaying()) vv.mp.start(); } catch (Throwable ignored) {} }
                            }
                    }
                    if (alive || Nv145ThLive.reducedMotion(a)) return;
                    content.removeView(ch);   // fall through: rebuild the box below
                    break;
                }
                if (s.startsWith(TAG_BOX) || s.equals(TAG_OLD146)) content.removeView(ch);
            }
            boolean still = Nv145ThLive.reducedMotion(a);
            FrameLayout box = new FrameLayout(a);
            box.setTag(tag(k));
            box.setClickable(false); box.setFocusable(false);
            box.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            if (!still) {
                Nv145ThVid.VidView v = new Nv145ThVid.VidView(a);
                v.parallax = true;
                v.fy = Nv147ThMath.FY[k]; v.sy = Nv147ThMath.SY[k];
                // no copy fallback: if openFd fails the poster simply stays (still the same picture)
                box.addView(v, new FrameLayout.LayoutParams(-1, -1));
                v.setAsset(Nv147ThMath.ASSET[k]);
            }
            View scrim = new View(a);
            scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, Nv147ThMath.SCRIM[k]));
            box.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
            content.addView(box, 0, new FrameLayout.LayoutParams(-1, -1));
        } catch (Throwable t) { Log.w(NvCtx.TAG, "147 th attach", t); }
    }

    static void remove(Activity a) {
        try {
            ViewGroup content = (ViewGroup) a.findViewById(android.R.id.content);
            if (content == null) return;
            for (int i = content.getChildCount() - 1; i >= 0; i--) {
                Object t = content.getChildAt(i).getTag();
                if (t instanceof String && (((String) t).startsWith(TAG_BOX) || TAG_OLD146.equals(t))) content.removeViewAt(i);
            }
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------ poster (window background, parallax + focus aware)
    static final class Poster extends Drawable {
        final Bitmap bmp;
        final int k;
        final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        final Matrix m = new Matrix();
        final float[] cov = new float[5];   // r14-perf: reused cover() result
        Poster(Context c, int k) { this.k = k; bmp = poster(c, k, false); }
        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            int w = b.width(), h = b.height();
            if (w <= 0 || h <= 0) return;
            c.drawColor(Nv147ThMath.BASE[k]);
            if (bmp != null) {
                Nv147ThMath.coverInto(cov, w, h, bmp.getWidth(), bmp.getHeight(), Nv111.P, Nv111.px, Nv147ThMath.FY[k], Nv147ThMath.SY[k]);
                m.setScale(cov[0], cov[0]);
                m.postTranslate(b.left + cov[1], b.top + cov[2]);
                c.drawBitmap(bmp, m, p);
            }
        }
        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter cf) { p.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    // ------------------------------------------------------------------ round preview tile on the theme screen
    /** Same contract as Nv145ThLive.Tile (sel, ring): the theme's real first frame with a slow seamless breathing zoom. */
    static final class Tile extends View {
        boolean sel; int ring;
        final int k;
        final Bitmap bmp;
        final boolean still;
        final Paint bp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        final Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path clip = new Path();
        final Matrix m = new Matrix();
        static final long T = 12000L;
        /** clip row shown in the middle of the circle (Alam trees, Bintang sky+ridge, Aurora peaks+aurora) */
        static final float[] TY = {0.5f, 0.45f, 0.62f, 0.5f};

        Tile(Context c, int kind) { super(c); k = Nv147ThMath.kind(kind); bmp = poster(c, k, true); still = Nv145ThLive.reducedMotion(c); }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            float s = Math.min(w, h), in = s * 0.07f;
            clip.reset();
            clip.addCircle(w / 2f, h / 2f, s / 2f - in, Path.Direction.CW);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h), in = s * 0.07f, r = s / 2f - in;
            c.save(); c.clipPath(clip);
            c.drawColor(Nv147ThMath.BASE[k]);
            if (bmp != null) {
                double u = still ? 0 : (SystemClock.uptimeMillis() % T) / (double) T;
                float z = 1.12f + 0.05f * (float) Math.sin(2 * Math.PI * u);   // breathing zoom, seamless
                float sc = Math.max(2 * r / bmp.getWidth(), 2 * r / bmp.getHeight()) * z;
                float bh = bmp.getHeight() * sc;
                float y = h / 2f - TY[k] * bh;
                y = Math.min(h / 2f - r, Math.max(h / 2f + r - bh, y));
                m.setScale(sc, sc);
                m.postTranslate(w / 2f - bmp.getWidth() * sc / 2f, y);
                c.drawBitmap(bmp, m, bp);
                if (k == 1) c.drawColor(0x22000000);
            }
            c.restore();
            rp.setStyle(Paint.Style.STROKE);
            rp.setStrokeWidth(Math.max(1f, s * 0.02f));
            rp.setColor((ring & 0xFFFFFF) | 0x5A000000);
            c.drawCircle(w / 2f, h / 2f, r, rp);
            if (sel) {
                rp.setColor(ring);
                rp.setStrokeWidth(s * 0.055f);
                c.drawCircle(w / 2f, h / 2f, s / 2f - in * 0.45f, rp);
            }
            if (!still && bmp != null && getWindowVisibility() == VISIBLE && isAttachedToWindow()) postInvalidateDelayed(Nv157Mode.frameDelay(50));   // r14-perf: Efisien half rate
        }

        @Override protected void onWindowVisibilityChanged(int v) { super.onWindowVisibilityChanged(v); if (v == VISIBLE) invalidate(); }
    }
}
