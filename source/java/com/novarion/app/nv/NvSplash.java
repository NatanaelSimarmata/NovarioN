package com.novarion.app.nv;

import android.app.Activity;
import android.app.Application;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import java.io.InputStream;
import java.util.Random;

/**
 * NovarioN 1.15 patch194/195 — themed splash animation overlay (background
 * follows the ACTIVE theme; hijau -> hijau, Blue Frost -> biru muda, hitam
 * -> gelap, krem -> krem, galeri/custom -> warna dominan/aksen).
 * 195: animation = Nova's final pick "gabungan 1" (tools/
 * make_splash_combo4.py variant 1, ~2.4 s): star particles converge from
 * all directions into the logo (0-1.2 s, fade 1.05-1.5 s), logo appears
 * growing from 0.65 s, one clean neon light sweep 0.95-1.95 s, "NovarioN"
 * letter by letter from 1.35 s. No ring/glow/rising particles.
 *
 * The overlay sits ON TOP of the old Compose splash (which finishes by
 * itself underneath in ~1.44 s); login/maintenance gates are Dialogs and
 * stay above it. Cold start only: skipped when the old splash already showed
 * this process or the intent is a deep link / share / voice search. Tap
 * anywhere skips; pause/destroy removes it. It never touches
 * NovarionSplashState.shown/appReady and does not consume Back. Every entry
 * point is try/catch: on any failure the old splash simply shows as before.
 *
 * Called from smali (patch194_splash.py) -> both entry points are PUBLIC.
 */
public final class NvSplash {
    private NvSplash() {}

    static {
        try {
            Nv105T.p("splash194_tag", "Music without limits", "Musik tanpa batas",
                    "La musique sans limites", "Zene határok nélkül", "限界のない音楽", "無界音樂");
        } catch (Throwable ignored) {}
    }

    private static volatile boolean done;

    /** Window background = active theme colour, set before setContent (anti-flash). */
    public static void windowBg(Activity a) {
        try {
            if (a == null) return;
            a.getWindow().setBackgroundDrawable(new ColorDrawable(colors()[0]));
        } catch (Throwable ignored) {}
    }

    /** Attach the animation overlay as the topmost content view (cold start only). */
    public static void attach(Activity a) {
        try {
            if (a == null || done) return;
            done = true; // one cold-start attempt per process, whatever happens next
            if (a.isFinishing() || a.isDestroyed()) return;
            if (oldSplashShown()) return;
            String action = null;
            try { if (a.getIntent() != null) action = a.getIntent().getAction(); } catch (Throwable ignored) {}
            if (NvSplashPure.skipAction(action)) return;

            Bitmap logo = loadLogo();
            if (logo == null) return; // old splash stays
            int[] c = colors();
            SplashView v = new SplashView(a, logo, c[0], c[1], c[2], c[3]);
            a.addContentView(v, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            v.arm(a);
        } catch (Throwable ignored) {}
    }

    /** {bg, accent, ink, logoAcc} for the effective theme (NvSplashPure.resolve). */
    private static int[] colors() {
        int mode = -1, pal = 6, hex = 0xFF1E2A3A, bgAcc = 0, bgAcc2 = 0, live = 0;
        try { mode = Nv160Set.effMode(); } catch (Throwable ignored) {}
        try { pal = Nv160Set.effPal(); } catch (Throwable ignored) {}
        try { hex = Nv105Theme.hex(); } catch (Throwable ignored) {}
        try { live = Nv145Th.live(); } catch (Throwable ignored) {}
        try {
            SharedPreferences p = NvCtx.prefs();
            if (p != null) {
                bgAcc = p.getInt("bg_acc", 0);
                bgAcc2 = p.getInt("bg_acc2", 0);
            }
        } catch (Throwable ignored) {}
        int[] palette;
        try { palette = Nv156Acc.palette(); }
        catch (Throwable t) { palette = Nv156AccPure.palette(NvSplashPure.M_FROST, hex, false); }
        return NvSplashPure.resolve(mode, pal, hex, bgAcc, bgAcc2, live, palette);
    }

    private static boolean oldSplashShown() {
        try {
            Class<?> cls;
            try { cls = Class.forName("com.novarion.music.ui.component.NovarionSplashState"); }
            catch (Throwable t) { cls = Class.forName("com.metrolist.music.ui.component.NovarionSplashState"); }
            return cls.getField("shown").getBoolean(null);
        } catch (Throwable t) {
            return false; // the static `done` guard still limits us to one overlay per process
        }
    }

    private static Bitmap loadLogo() {
        InputStream in = null;
        try {
            ClassLoader cl = NvSplash.class.getClassLoader();
            if (cl == null) return null;
            in = cl.getResourceAsStream("novarion_logo.png");
            if (in == null) return null;
            return BitmapFactory.decodeStream(in);
        } catch (Throwable t) {
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
        }
    }

    // ================================================================== overlay view
    static final class SplashView extends View implements Application.ActivityLifecycleCallbacks {
        private final Bitmap logo;
        private final Bitmap glow; // logo downscaled once; drawn enlarged = soft blur
        private final int bg, accent, ink, logoAcc;
        private final long start = SystemClock.uptimeMillis();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF rect = new RectF();
        private final Path clip = new Path();

        // 195 converge particles (seeded): start angle/radius, end offset
        // around the logo centre, colour slot 0 accent / 1 logoAcc / 2 ink.
        private static final int NP = 100;
        private final float[] pAng = new float[NP], pRad = new float[NP],
                pEx = new float[NP], pEy = new float[NP];
        private final int[] pCol = new int[NP];

        private Activity act;
        private boolean dismissing, removed;
        private final Runnable safety = new Runnable() {
            @Override public void run() { dismiss(); }
        };

        // cached layout for the current size
        private int lw, lh;
        private float cx, cy, logoSize, unit, wordY, subY, wordX;
        private final float[] letterW = new float[8];
        private RadialGradient grad;

        SplashView(Activity a, Bitmap logo, int bg, int accent, int ink, int logoAcc) {
            super(a);
            this.logo = logo;
            this.bg = bg; this.accent = accent; this.ink = ink; this.logoAcc = logoAcc;
            Bitmap g = null;
            try { g = Bitmap.createScaledBitmap(logo, 96, 96, true); } catch (Throwable ignored) {}
            this.glow = g;
            Random rnd = new Random(42);
            for (int i = 0; i < NP; i++) {
                pAng[i] = rnd.nextFloat() * 6.283f;
                pRad[i] = 240f + rnd.nextFloat() * 190f;      // 240..430 (ref 540 wide)
                pEx[i] = -155f + rnd.nextFloat() * 310f;
                pEy[i] = -155f + rnd.nextFloat() * 310f;
                pCol[i] = rnd.nextInt(3);
            }
            setClickable(true);   // tap = skip (only); not focusable, Back stays normal
            setFocusable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void arm(Activity a) {
            act = a;
            try { a.getApplication().registerActivityLifecycleCallbacks(this); } catch (Throwable ignored) {}
            postDelayed(safety, 3000); // never outstay the animation, even if frames stall
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) dismiss();
            return true;
        }

        void dismiss() {
            if (dismissing || removed) return;
            dismissing = true;
            try {
                animate().alpha(0f).setDuration(200).withEndAction(new Runnable() {
                    @Override public void run() { removeNow(); }
                }).start();
            } catch (Throwable t) {
                removeNow();
            }
        }

        void removeNow() {
            if (removed) return;
            removed = true;
            removeCallbacks(safety);
            try { if (act != null) act.getApplication().unregisterActivityLifecycleCallbacks(this); }
            catch (Throwable ignored) {}
            try {
                ViewGroup parent = (ViewGroup) getParent();
                if (parent != null) parent.removeView(this);
            } catch (Throwable ignored) {}
            setVisibility(GONE);
        }

        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            removeCallbacks(safety);
            try { if (act != null) act.getApplication().unregisterActivityLifecycleCallbacks(this); }
            catch (Throwable ignored) {}
        }

        // pause/destroy: leave at once, never hold the app hostage
        @Override public void onActivityPaused(Activity a) { if (a == act) removeNow(); }
        @Override public void onActivityDestroyed(Activity a) { if (a == act) removeNow(); }
        @Override public void onActivityCreated(Activity a, Bundle b) {}
        @Override public void onActivityStarted(Activity a) {}
        @Override public void onActivityResumed(Activity a) {}
        @Override public void onActivityStopped(Activity a) {}
        @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}

        private void layout(int w, int h) {
            if (w == lw && h == lh) return;
            lw = w; lh = h;
            boolean portrait = h >= w;
            logoSize = portrait ? Math.min(w * 0.78f, h * 0.44f) : Math.min(h * 0.56f, w * 0.42f);
            unit = logoSize / 880f; // reference frame: 1080x1920, logo 880
            cx = w / 2f;
            cy = portrait ? h * 0.427f : h * 0.40f;
            wordY = cy + logoSize * 0.58f + 92f * unit;
            subY = wordY + 78f * unit;
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(92f * unit);
            String word = "NovarioN";
            float total = 0f;
            for (int i = 0; i < 8; i++) {
                letterW[i] = paint.measureText(word, i, i + 1);
                total += letterW[i] + (i < 7 ? 6f * unit : 0f);
            }
            wordX = (w - total) / 2f;
            int centre = NvSplashPure.mix(bg, 0xFFFFFFFF, 0.12f);
            grad = new RadialGradient(cx, cy, Math.max(w, h) * 0.78f,
                    centre, bg, Shader.TileMode.CLAMP);
        }

        @Override protected void onDraw(Canvas cv) {
            try {
                drawSplash(cv);
            } catch (Throwable t) {
                removeNow(); // drawing must never break entry; old splash is underneath
                return;
            }
            if (!removed) postInvalidateOnAnimation();
        }

        private void drawSplash(Canvas cv) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            layout(w, h);
            float t = (SystemClock.uptimeMillis() - start) / 1000f;
            if (t >= NvSplashPure.DUR && !dismissing) dismiss();

            // background: radial theme gradient + soft waves at the bottom
            paint.setShader(grad);
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(255);
            cv.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
            int wave = NvSplashPure.mix(bg, accent, 0.18f);
            paint.setColor(NvSplashPure.withAlpha(wave, 110));
            rect.set(-w * 0.28f, h * 0.865f, w * 1.28f, h + h * 0.22f);
            cv.drawOval(rect, paint);
            paint.setColor(NvSplashPure.withAlpha(wave, 80));
            rect.set(-w * 0.28f, h * 0.911f, w * 1.28f, h + h * 0.26f);
            cv.drawOval(rect, paint);

            // 195 converge particles 0-1.2 s, fade out 1.05-1.5 s (ref 540x960)
            float u = w / 540f;
            float pFade = 1f - NvSplashPure.phase(t, 1.05f, 0.45f);
            if (pFade > 0f) {
                float pt = NvSplashPure.ease(NvSplashPure.phase(t, 0f, 1.2f));
                paint.setStyle(Paint.Style.FILL);
                for (int i = 0; i < NP; i++) {
                    float sx = cx + pRad[i] * u * (float) Math.cos(pAng[i]);
                    float sy = cy + pRad[i] * u * 1.25f * (float) Math.sin(pAng[i]);
                    float ex = cx + pEx[i] * u, ey = cy + pEy[i] * u;
                    int col = pCol[i] == 0 ? accent : pCol[i] == 1 ? logoAcc : ink;
                    paint.setColor(NvSplashPure.withAlpha(col, (int) (225f * pFade)));
                    cv.drawCircle(sx + (ex - sx) * pt, sy + (ey - sy) * pt,
                            Math.max(1f, 2.3f * u), paint);
                }
            }

            // logo appears growing from 0.65 s (scale 0.76 -> 1.00, fade 0.6 s)
            float lt = NvSplashPure.ease(NvSplashPure.phase(t, 0.65f, 0.75f));
            float size = logoSize * (0.76f + 0.24f * lt);
            int logoAlpha = (int) (255f * NvSplashPure.phase(t, 0.65f, 0.6f));
            float half = size / 2f;
            rect.set(cx - half, cy - half, cx + half, cy + half);
            float radius = size * 0.22f;
            if (logoAlpha > 0) {
                int save = cv.save();
                clip.reset();
                clip.addRoundRect(rect, radius, radius, Path.Direction.CW);
                cv.clipPath(clip);
                bmpPaint.setAlpha(logoAlpha);
                cv.drawBitmap(logo, null, rect, bmpPaint);
                cv.restoreToCount(save);
            }

            // one clean neon light sweep 0.95-1.95 s across the logo area
            if (t > 0.95f && t < 1.95f) {
                float st = (t - 0.95f) / 1.0f;
                float sx = cx - 300f * u + 600f * u * st;
                float top = cy - 260f * u, bot = cy + 260f * u;
                for (int k = 2; k >= 0; k--) {
                    float spread = (k + 1) * 22f * u;
                    paint.setColor(NvSplashPure.withAlpha(0xFFFFFFFF, 85 / (k + 1)));
                    Path sweep = new Path();
                    sweep.moveTo(sx - 70f * u - spread, top);
                    sweep.lineTo(sx + 25f * u + spread, top);
                    sweep.lineTo(sx - 85f * u + spread, bot);
                    sweep.lineTo(sx - 180f * u - spread, bot);
                    sweep.close();
                    cv.drawPath(sweep, paint);
                }
            }
            bmpPaint.setAlpha(255);

            // wordmark letter by letter from 1.35 s, INK then LOGO_ACC
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(92f * unit);
            String word = "NovarioN";
            float x = wordX;
            for (int i = 0; i < 8; i++) {
                float ct = NvSplashPure.phase(t, 1.35f + i * 0.06f, 0.3f);
                if (ct > 0f) {
                    paint.setColor(NvSplashPure.withAlpha(i < 4 ? ink : logoAcc, (int) (255f * ct)));
                    cv.drawText(word, i, i + 1, x, wordY + (1f - ct) * 12f * unit, paint);
                }
                x += letterW[i] + 6f * unit;
            }

            // subtitle from 2.1 s
            float sa = NvSplashPure.phase(t, 2.1f, 0.4f);
            if (sa > 0f) {
                String sub = null;
                try { sub = Nv105T.t("splash194_tag"); } catch (Throwable ignored) {}
                if (sub == null || sub.length() == 0) sub = "Musik tanpa batas";
                paint.setTypeface(Typeface.DEFAULT);
                paint.setTextSize(34f * unit);
                paint.setColor(NvSplashPure.withAlpha(ink, (int) (200f * sa)));
                float tw = paint.measureText(sub);
                cv.drawText(sub, (w - tw) / 2f, subY, paint);
            }
        }
    }
}
