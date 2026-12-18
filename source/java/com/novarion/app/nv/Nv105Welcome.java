package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import java.io.InputStream;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;

/** TUGAS 4: cream / dark-red "Make room for your sound." welcome screen (replaces "Your music, your way.").
 *  1.23 r5-acc: colours + art follow the current theme (default Blue Frost) via Nv156Acc; Krem = this original look. */
public final class Nv105Welcome {
    private Nv105Welcome() {}

    static final int CREAM = 0xFFF7EBDF;
    static final int RED = 0xFF5F0415;
    static final int RED2 = 0xFF7A0E1E;
    static final int INK = 0xFF15110F;
    static final int TEXT = 0xFF2A2420;
    static final int SUB = 0xFF4A433C;
    static final float MW = 835f, MH = 1800f; // mockup canvas (without system nav bar)

    static Bitmap top, wave;
    static Typeface serif, sans, sansMed;

    static Bitmap asset(Context c, String name) {
        try {
            InputStream in = c.getAssets().open("nv105/" + name);
            try { return BitmapFactory.decodeStream(in); } finally { in.close(); }
        } catch (Throwable t) { Log.w(NvCtx.TAG, "welcome asset " + name, t); return null; }
    }

    static Typeface font(Context c, String file, int wght, Typeface fb) {
        try {
            return new Typeface.Builder(c.getAssets(), "fonts/" + file).setFontVariationSettings("'wght' " + wght).build();
        } catch (Throwable t) {
            try { return Typeface.createFromAsset(c.getAssets(), "fonts/" + file); } catch (Throwable t2) { return fb; }
        }
    }

    static void load(Context c) {
        if (top == null) top = asset(c, "wl_top.webp");
        if (wave == null) wave = asset(c, "wl_wave.webp");
        if (serif == null) serif = font(c, "PlayfairDisplay.ttf", 700, Typeface.create(Typeface.SERIF, Typeface.BOLD));
        if (sans == null) sans = font(c, "Figtree.ttf", 400, Typeface.DEFAULT);
        if (sansMed == null) sansMed = font(c, "Figtree.ttf", 500, Typeface.DEFAULT);
    }

    // ------------------------------------------------------------------ compose entry
    public static void content(final Function0 signIn, final Function0 skip, Composer composer) {
        Function1 factory = new Function1() { public Object invoke(Object o) { return new Root((Context) o, signIn, skip); } };
        Function1 update = new Function1() { public Object invoke(Object o) {
            try { Root r = (Root) o; r.signIn = signIn; r.skip = skip; } catch (Throwable ignored) {}
            return Unit.INSTANCE;
        } };
        AndroidView_androidKt.AndroidView(factory, SizeKt.fillMaxSize(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), update, composer, 0, 0);
    }

    static final class Root extends FrameLayout {
        Function0 signIn, skip;
        int lastW, lastH, insetTop, insetBottom;
        boolean lightBarsSet;
        boolean prevLight;

        Root(Context c, Function0 a, Function0 b) {
            super(c);
            signIn = a; skip = b;
            try { NvCtx.init(c); } catch (Throwable ignored) {}
            int bgc = CREAM; try { bgc = Nv156Acc.palette()[Nv156AccPure.BG]; } catch (Throwable ignored) {}   // r5-acc: current theme (default Blue Frost)
            setBackgroundColor(bgc);
            load(c);
            setOnApplyWindowInsetsListener(new OnApplyWindowInsetsListener() {
                public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                    int t = in.getSystemWindowInsetTop(), bt = in.getSystemWindowInsetBottom();
                    if (t != insetTop || bt != insetBottom) { insetTop = t; insetBottom = bt; lastW = 0; requestLayout(); post(new Runnable() { public void run() { rebuild(); } }); }
                    return in;
                }
            });
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            Nv116.WEL = new java.lang.ref.WeakReference<Root>(this); // 1.16 (9): Google login finishes the welcome
            requestApplyInsets();
            boolean dk = false; try { dk = Nv156Acc.dark(Nv156Acc.palette()); } catch (Throwable ignored) {}   // r5-acc
            lightBars(true, !dk);
        }

        @Override protected void onDetachedFromWindow() {
            lightBars(false, false);
            super.onDetachedFromWindow();
        }

        int prevFlags;
        /** r5-acc: on = apply (light = dark icons for a light page, light icons for a dark theme page); off = restore. */
        void lightBars(boolean on, boolean light) {
            try {
                Context c = getContext();
                while (c instanceof android.content.ContextWrapper && !(c instanceof Activity)) c = ((android.content.ContextWrapper) c).getBaseContext();
                if (!(c instanceof Activity)) return;
                Window w = ((Activity) c).getWindow();
                View d = w.getDecorView();
                int f = d.getSystemUiVisibility();
                final int LB = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                if (on) {
                    prevLight = (f & View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) != 0;
                    prevFlags = f & LB;
                    d.setSystemUiVisibility(light ? (f | LB) : (f & ~LB));
                    lightBarsSet = true;
                } else if (lightBarsSet) {
                    d.setSystemUiVisibility((f & ~LB) | prevFlags);   // r5-acc: exactly the flags from before the welcome
                    lightBarsSet = false;
                }
            } catch (Throwable ignored) {}
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            if (w > 0 && h > 0 && (w != lastW || h != lastH)) {
                post(new Runnable() { public void run() { rebuild(); } });
            }
        }

        void rebuild() {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            if (w == lastW && h == lastH && getChildCount() > 0) return;
            lastW = w; lastH = h;
            removeAllViews();
            try { build(this, w, h - insetBottom); } catch (Throwable t) { Log.w(NvCtx.TAG, "welcome build", t); }
        }
    }

    static float px(float mock, float s) { return mock * s; }

    static TextView tv(Context c, CharSequence s, float sizePx, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        if (tf != null) t.setTypeface(tf);
        return t;
    }

    static LinearLayout.LayoutParams lp(int w, int h, int left, int top) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(w, h);
        l.leftMargin = left; l.topMargin = top;
        return l;
    }

    static void build(final Root root, int W, int H) {
        final Context c = root.getContext();
        int[] P; try { P = Nv156Acc.palette(); } catch (Throwable t) { P = Nv156AccPure.CREAM.clone(); }   // r5-acc: theme colours (Krem = original)
        final boolean dk = P[Nv156AccPure.DARK] != 0;
        float sw = W / MW;
        float s = Math.min(sw, H / MH);
        if (s < sw * 0.80f) s = sw * 0.80f; // very short screens scroll instead of shrinking too much
        final float S = s;
        int side = Math.round((W - MW * s) / 2f); // horizontal offset when vertically constrained

        ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        FrameLayout page = new FrameLayout(c);
        page.setBackground(new Deco(s, side, P));
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);

        // top art (photo cards, swirls, sparkles, N logo + wordmark)
        ImageView art = new ImageView(c);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Bitmap topArt = top; try { topArt = Nv156Acc.top(c, P); } catch (Throwable t) { Log.w(NvCtx.TAG, "156 top", t); }   // r5-acc
        if (topArt != null) art.setImageBitmap(topArt);
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        col.addView(art, new LinearLayout.LayoutParams(-1, Math.round(672 * Math.max(s, sw * 0.92f))));

        int x0 = side + Math.round(70 * s);
        // headline with "sound." in dark red
        String head = Nv105T.t("wl_head"), hl = Nv105T.t("wl_hl");
        SpannableString sp = new SpannableString(head);
        int at = head.lastIndexOf(hl);
        if (at >= 0) sp.setSpan(new ForegroundColorSpan(P[Nv156AccPure.HL]), at, at + hl.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        float hs = 100 * s;
        if (head.length() > 30) hs = 84 * s;
        if (head.length() > 40) hs = 74 * s;
        TextView h1 = tv(c, sp, hs, P[Nv156AccPure.INK], serif);
        h1.setLineSpacing(0, 0.92f);
        h1.setLetterSpacing(-0.01f);
        col.addView(h1, lp(Math.round(730 * s), -2, x0, Math.round(10 * s)));

        View bar = new View(c);
        bar.setBackgroundColor(P[Nv156AccPure.BAR]);
        col.addView(bar, lp(Math.round(118 * s), Math.max(2, Math.round(3 * s)), x0, Math.round(24 * s)));

        TextView sub = tv(c, Nv105T.t("wl_sub"), 28 * s, P[Nv156AccPure.SUB], sans);
        col.addView(sub, lp(Math.round(720 * s), -2, x0, Math.round(26 * s)));

        // three pill rows
        String[] keys = {"wl_f1", "wl_f2", "wl_f3"};
        String[] icons = {"notecircle", "people", "download"};
        for (int i = 0; i < 3; i++) {
            FrameLayout pill = new FrameLayout(c);
            pill.setBackground(new Pill(s, P));
            LinearLayout r = new LinearLayout(c);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            Nv105Draw.Icon ic = new Nv105Draw.Icon(c, icons[i], P[Nv156AccPure.ICON]);
            ic.glow = false;
            r.addView(ic, lp(Math.round(64 * s), Math.round(64 * s), Math.round(37 * s), 0));
            View div = new View(c);
            div.setBackgroundColor(P[Nv156AccPure.DIV]);
            r.addView(div, lp(Math.max(2, Math.round(2.5f * s)), Math.round(40 * s), Math.round(44 * s), 0));
            TextView t = tv(c, Nv105T.t(keys[i]), 31 * s, P[Nv156AccPure.TEXT], sans);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams tl = lp(0, -2, Math.round(32 * s), 0);
            tl.weight = 1f; tl.rightMargin = Math.round(20 * s);
            r.addView(t, tl);
            pill.addView(r, new FrameLayout.LayoutParams(-1, -1));
            col.addView(pill, lp(Math.round(616 * s), Math.round(108 * s), side + Math.round(72 * s), Math.round(i == 0 ? 62 * s : 9 * s)));
        }

        // flexible gap so the buttons + wave sit at the bottom on tall screens
        View gap = new View(c);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, 0, 1f);
        gl.height = Math.round(28 * s);   // 1.00 vc37 guest: was 58 (room for the second button)
        col.addView(gap, gl);

        // 1.00 vc37 guest: official "Masuk dengan Google" pill (task 6) + "Masuk sebagai tamu" under it (task 5).
        LinearLayout conn = Nv137Guest.googleButton(c, dk, Math.round(96 * s), new View.OnClickListener() { public void onClick(View v) {
            try { Nv116.login(root); } catch (Throwable t) { Log.w(NvCtx.TAG, "welcome google", t); }
        } });
        col.addView(conn, lp(Math.round(715 * s), Math.round(96 * s), side + Math.round(60 * s), 0));
        TextView guest = Nv137Guest.guestButton(c, Math.round(88 * s), P[Nv156AccPure.GUEST], new View.OnClickListener() { public void onClick(View v) {
            try { Nv137Guest.start(v); } catch (Throwable t) { Log.w(NvCtx.TAG, "welcome guest", t); }
        } });
        col.addView(guest, lp(Math.round(715 * s), Math.round(88 * s), side + Math.round(60 * s), Math.round(18 * s)));
        TextView later = tv(c, Nv105T.t("gs137_note"), 22 * s, P[Nv156AccPure.NOTE], sans);   // replaces "Akun NovarioN wajib…"
        later.setGravity(Gravity.CENTER_HORIZONTAL);
        later.setLineSpacing(0, 1.1f);
        col.addView(later, lp(Math.round(715 * s), -2, side + Math.round(60 * s), Math.round(16 * s)));

        // "You can connect later" over the dark-red wave
        FrameLayout bottom = new FrameLayout(c);
        ImageView wv = new ImageView(c);
        wv.setScaleType(ImageView.ScaleType.FIT_XY);
        Bitmap wvb = wave; try { wvb = Nv156Acc.wave(c); wv.setImageAlpha(Nv156Acc.waveAlpha()); } catch (Throwable t) { Log.w(NvCtx.TAG, "156 wave", t); }   // r5-acc
        if (wvb != null) wv.setImageBitmap(wvb);
        bottom.addView(wv, new FrameLayout.LayoutParams(-1, -1));
        col.addView(bottom, new LinearLayout.LayoutParams(-1, Math.round(144 * W / MW)));

        page.addView(col, new FrameLayout.LayoutParams(-1, -1));
        sv.addView(page, new FrameLayout.LayoutParams(-1, -1));
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        // area behind the navigation bar continues the wave colour
        if (root.insetBottom > 0) {
            View nav = new View(c);
            int navc = 0xFF3A0610; try { navc = Nv156Acc.navColor(wvb, P); } catch (Throwable ignored) {}   // r5-acc
            nav.setBackgroundColor(navc);
            root.addView(nav, new FrameLayout.LayoutParams(-1, root.insetBottom, Gravity.BOTTOM));
        }
    }

    // ------------------------------------------------------------------ drawables
    /** Cream page with faint line swirls on the right like the mockup. */
    static final class Deco extends Drawable {
        final float s; final int side;
        final int[] P;   // r5-acc palette
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Deco(float s, int side, int[] P) { this.s = s; this.side = side; this.P = P; }
        @Override public void draw(Canvas cv) {
            cv.drawColor(P[Nv156AccPure.BG]);
            float w = getBounds().width();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, 1.1f * s));
            for (int i = 0; i < 9; i++) {
                p.setColor(P[Nv156AccPure.SW1]);
                Path path = new Path();
                float y = (985 + i * 9) * s;
                path.moveTo(w - 250 * s, y + 150 * s);
                path.cubicTo(w - 170 * s, y + 40 * s, w - 90 * s, y - 20 * s, w + 10, y - 60 * s + i * 3 * s);
                cv.drawPath(path, p);
            }
            for (int i = 0; i < 6; i++) {
                p.setColor(P[Nv156AccPure.SW2]);
                Path path = new Path();
                float y = (1240 + i * 10) * s;
                path.moveTo(w - 230 * s, y + 140 * s);
                path.cubicTo(w - 180 * s, y + 20 * s, w - 80 * s, y - 30 * s, w + 10, y - 40 * s);
                cv.drawPath(path, p);
            }
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(android.graphics.ColorFilter f) {}
        @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
    }

    /** Soft beige pill that fades to the right. */
    static final class Pill extends Drawable {
        final float s;
        final int[] P;   // r5-acc palette
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Pill(float s, int[] P) { this.s = s; this.P = P; }
        @Override public void draw(Canvas cv) {
            RectF r = new RectF(getBounds());
            float rad = r.height() / 2f;
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(r.left, 0, r.right, 0, new int[]{P[Nv156AccPure.PILL0], P[Nv156AccPure.PILL1], P[Nv156AccPure.PILL2]}, new float[]{0f, 0.72f, 1f}, Shader.TileMode.CLAMP));
            cv.drawRoundRect(r, rad, rad, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, 1.2f * s));
            p.setShader(new LinearGradient(r.left, 0, r.right, 0, new int[]{0x40FFFFFF, 0x30FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            cv.drawRoundRect(new RectF(r.left + s, r.top + s, r.right - s, r.bottom - s), rad, rad, p);
            p.setShader(null);
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(android.graphics.ColorFilter f) {}
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    static final class Btn extends Drawable {
        final float s; final boolean filled;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Btn(float s, boolean filled) { this.s = s; this.filled = filled; }
        @Override public void draw(Canvas cv) {
            RectF r = new RectF(getBounds());
            if (filled) {
                float m = 8 * s;
                r = new RectF(r.left + m, r.top + m * 0.6f, r.right - m, r.bottom - m * 1.4f);
                float rad = r.height() / 2f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF5F0415);
                p.setShadowLayer(10 * s, 0, 5 * s, 0x553A0008);
                cv.drawRoundRect(r, rad, rad, p);
                p.clearShadowLayer();
                p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, 0xFF730A1D, 0xFF4E0210, Shader.TileMode.CLAMP));
                cv.drawRoundRect(r, rad, rad, p);
                p.setShader(null);
            } else {
                float sw = Math.max(1.5f, 2.2f * s);
                r.inset(sw / 2f, sw / 2f);
                float rad = r.height() / 2f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x14FFFFFF);
                cv.drawRoundRect(r, rad, rad, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(sw);
                p.setColor(0xFF2B211E);
                cv.drawRoundRect(r, rad, rad, p);
            }
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(android.graphics.ColorFilter f) {}
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    // 1.00 vc37: the old hand-drawn "G" (GLogo) was replaced by the official one in Nv137Guest.GLogo.

    static final class YtLogo extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        YtLogo(Context c) { super(c); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            RectF r = new RectF(0, 0, w, h);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFF0000);
            cv.drawRoundRect(r, h * 0.28f, h * 0.28f, p);
            p.setColor(0xFFFFFFFF);
            Path t = new Path();
            t.moveTo(w * 0.40f, h * 0.27f);
            t.lineTo(w * 0.66f, h * 0.50f);
            t.lineTo(w * 0.40f, h * 0.73f);
            t.close();
            cv.drawPath(t, p);
        }
    }
}
