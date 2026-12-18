package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;

/**
 * NovarioN 1.08 (vc45) task 6: the 3 LIVE theme backgrounds, drawn procedurally with Canvas (no video assets).
 * Every frame is a pure function of u = (time mod T) / T through Nv145ThMath, so the loop is seamless by construction.
 * Battery: frames are only requested from draw() (~30 fps, 33 ms), so nothing runs while the window is hidden or the app
 * is in the background (no draw -> no next frame); setVisible(false) cancels the pending frame. Reduced motion
 * (system animator scale 0) -> one still frame. A final dark scrim keeps the light theme text readable.
 */
public final class Nv145ThLive extends Drawable {
    public final int kind;
    final float dens;            // px per dp (smaller for the picker tiles)
    final boolean still;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint add = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path = new Path();
    final Matrix mx = new Matrix();
    final double[] o = new double[6];
    boolean pending;
    int w, h;
    Shader sky, glow1, glow2, scrim;
    Path hills1, hills2;
    final Path[] rocks = new Path[Nv145ThMath.N_AST];
    LinearGradient[] rays;
    static final int RAY_STEPS = 8;

    final Runnable next = new Runnable() { public void run() { pending = false; invalidateSelf(); } };

    public Nv145ThLive(Context c, int kind, float densScale) {
        this.kind = kind;
        this.dens = c.getResources().getDisplayMetrics().density * densScale;
        this.still = reducedMotion(c);
        add.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
    }

    static boolean reducedMotion(Context c) {
        try { return Settings.Global.getFloat(c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f; }
        catch (Throwable t) { return false; }
    }

    @Override protected void onBoundsChange(Rect b) {
        super.onBoundsChange(b);
        w = b.width(); h = b.height();
        build();
    }

    void build() {
        if (w <= 0 || h <= 0) return;
        if (kind == Nv145ThMath.K_ALAM) {
            sky = new LinearGradient(0, 0, 0, h, new int[]{0xFF0B2420, 0xFF143B2E, 0xFF1C4A33, 0xFF0A1C15}, new float[]{0f, 0.45f, 0.72f, 1f}, Shader.TileMode.CLAMP);
            glow1 = new RadialGradient(w * 0.78f, h * 0.18f, Math.max(w, h) * 0.55f, new int[]{0x55FFD58A, 0x22FFB36B, 0x00FFB36B}, new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP);
            hills1 = hill(0.66f, 0.05f, 1.3, 0.4);
            hills2 = hill(0.74f, 0.04f, 2.1, 1.9);
        } else if (kind == Nv145ThMath.K_SPACE) {
            sky = new LinearGradient(0, 0, w * 0.3f, h, new int[]{0xFF04050E, 0xFF0B0A22, 0xFF120B2C, 0xFF05060F}, new float[]{0f, 0.4f, 0.7f, 1f}, Shader.TileMode.CLAMP);
            glow1 = new RadialGradient(w * 0.25f, h * 0.30f, Math.max(w, h) * 0.45f, new int[]{0x3A7A4BFF, 0x154B2D9E, 0x00000000}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            glow2 = new RadialGradient(w * 0.85f, h * 0.70f, Math.max(w, h) * 0.40f, new int[]{0x302FA6FF, 0x101F5FA0, 0x00000000}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            for (int i = 0; i < rocks.length; i++) rocks[i] = rock(i);
        } else {
            sky = new LinearGradient(0, 0, 0, h, new int[]{0xFF01040C, 0xFF041027, 0xFF071A30, 0xFF0B1F2A}, new float[]{0f, 0.45f, 0.8f, 1f}, Shader.TileMode.CLAMP);
            glow1 = new RadialGradient(w * 0.5f, h * 1.05f, Math.max(w, h) * 0.6f, new int[]{0x2A1FCF8F, 0x0A1FCF8F, 0x00000000}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            hills1 = hill(0.86f, 0.03f, 1.7, 0.2);
            rays = new LinearGradient[RAY_STEPS];
            for (int k = 0; k < RAY_STEPS; k++) {
                int c = mixC(0xFF35FFA0, 0xFFB466FF, k / (float) (RAY_STEPS - 1));
                // unit gradient 0..1 (top -> bottom edge): faint top, bright lower edge (real aurora rays)
                rays[k] = new LinearGradient(0, 0, 0, 1, new int[]{c & 0x00FFFFFF, (c & 0xFFFFFF) | 0x40000000, (c & 0xFFFFFF) | 0xC0000000, (mixC(c, 0xFFFFFFFF, 0.35f) & 0xFFFFFF) | 0xE0000000, c & 0x00FFFFFF},
                        new float[]{0f, 0.45f, 0.86f, 0.94f, 1f}, Shader.TileMode.CLAMP);
            }
        }
        scrim = new LinearGradient(0, 0, 0, h, new int[]{0x55000000, 0x22000000, 0x22000000, 0x66000000}, new float[]{0f, 0.25f, 0.7f, 1f}, Shader.TileMode.CLAMP);
    }

    static int mixC(int a, int b, float f) {
        int r = (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * f);
        int g = (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * f);
        int bl = (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f);
        return Color.argb(255, r, g, bl);
    }

    /** Static silhouette (periodic in x so it tiles). */
    Path hill(float baseY, float amp, double f, double ph) {
        Path pa = new Path();
        pa.moveTo(0, h);
        int n = 48;
        for (int i = 0; i <= n; i++) {
            double x = i / (double) n;
            double y = baseY + amp * Math.sin(Nv145ThMath.TAU * f * x + ph) + amp * 0.4 * Math.sin(Nv145ThMath.TAU * f * 2.7 * x + ph * 2);
            if (i == 0) pa.lineTo(0, (float) (y * h)); else pa.lineTo((float) (x * w), (float) (y * h));
        }
        pa.lineTo(w, h);
        pa.close();
        return pa;
    }

    /** Irregular asteroid outline in unit radius. */
    Path rock(int i) {
        Path pa = new Path();
        int n = 11;
        for (int k = 0; k < n; k++) {
            double a = Nv145ThMath.TAU * k / n;
            double r = 0.72 + 0.28 * Nv145ThMath.rnd(i * 31 + k, 77);
            float x = (float) (Math.cos(a) * r), y = (float) (Math.sin(a) * r * (0.78 + 0.2 * Nv145ThMath.rnd(i, 78)));
            if (k == 0) pa.moveTo(x, y); else pa.lineTo(x, y);
        }
        pa.close();
        return pa;
    }

    double shift() { try { return Nv111.px * Nv111.P; } catch (Throwable t) { return 0; } }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        if (w <= 0 || h <= 0) return;
        c.save();
        c.translate(b.left, b.top);
        double u = still ? 0.15 : Nv145ThMath.u(SystemClock.uptimeMillis(), kind);
        double sh = shift();
        try {
            if (kind == Nv145ThMath.K_ALAM) alam(c, u, sh);
            else if (kind == Nv145ThMath.K_SPACE) space(c, u, sh);
            else aurora(c, u, sh);
            p.setShader(scrim); c.drawRect(0, 0, w, h, p); p.setShader(null);
        } finally { c.restore(); }
        if (!still && isVisible() && !pending) { pending = true; scheduleSelf(next, SystemClock.uptimeMillis() + 33); }
    }

    @Override public boolean setVisible(boolean visible, boolean restart) {
        boolean ch = super.setVisible(visible, restart);
        if (!visible) { unscheduleSelf(next); pending = false; }
        else if (ch) invalidateSelf();
        return ch;
    }

    // ------------------------------------------------------------------ Alam
    static final int[] LEAF = {0xFF8BCB6E, 0xFFC4DE72, 0xFFE8B04F, 0xFF62B067};

    void alam(Canvas c, double u, double sh) {
        p.setShader(sky); c.drawRect(0, 0, w, h, p);
        p.setShader(glow1); c.drawRect(0, 0, w, h, p); p.setShader(null);
        p.setColor(0xFF10301F); c.drawPath(hills1, p);
        p.setColor(0xFF0C2618); c.drawPath(hills2, p);
        // fireflies / pollen behind the grass
        for (int i = 0; i < Nv145ThMath.N_FLY; i++) {
            Nv145ThMath.fly(i, u, sh, o);
            float x = (float) (o[0] * w), y = (float) (o[1] * h), a = (float) o[2];
            if (a <= 0.01f) continue;
            add.setColor(0xFFFFE89A); add.setAlpha((int) (60 * a)); c.drawCircle(x, y, 7 * dens, add);
            add.setAlpha((int) (200 * a)); c.drawCircle(x, y, 1.8f * dens, add);
        }
        // grass: thin curved blades rooted at the bottom
        float gh = h;
        for (int j = 0; j < Nv145ThMath.N_GRASS; j++) {
            Nv145ThMath.grass(j, u, sh, o);
            float x = (float) (o[0] * w), hh = (float) (o[1] * Math.min(gh, w * 2.2f)), bend = (float) o[2];
            float bw = (2.2f + 1.6f * (j % 3)) * dens;
            float tx = x + (float) Math.sin(bend) * hh, ty = h - (float) Math.cos(bend) * hh;
            float cx = x + (float) Math.sin(bend * 0.45f) * hh * 0.55f, cy = h - hh * 0.55f;
            path.reset();
            path.moveTo(x - bw, h);
            path.quadTo(cx - bw * 0.5f, cy, tx, ty);
            path.quadTo(cx + bw * 0.5f, cy, x + bw, h);
            path.close();
            p.setColor((j % 4 == 0) ? 0xFF2E6B3A : (j % 4 == 1) ? 0xFF3F8A45 : (j % 4 == 2) ? 0xFF24592F : 0xFF4E9A4C);
            p.setAlpha(j % 2 == 0 ? 235 : 200);
            c.drawPath(path, p);
        }
        p.setAlpha(255);
        // drifting leaves
        float ls = Math.min(w, h) * 0.028f;
        for (int i = 0; i < Nv145ThMath.N_LEAF; i++) {
            Nv145ThMath.leaf(i, u, sh, o);
            float x = (float) (o[0] * w), y = (float) (o[1] * h), s = (float) (ls * o[3] + 4 * dens);
            c.save();
            c.translate(x, y);
            c.rotate((float) Math.toDegrees(o[2]));
            c.scale((float) (0.25 + 0.75 * Math.abs(o[4])), 1f);
            path.reset();
            path.moveTo(0, -s);
            path.cubicTo(s * 0.75f, -s * 0.45f, s * 0.6f, s * 0.55f, 0, s);
            path.cubicTo(-s * 0.6f, s * 0.55f, -s * 0.75f, -s * 0.45f, 0, -s);
            int col = LEAF[(int) o[5]];
            p.setColor(o[4] < 0 ? mixC(col, 0xFF000000, 0.25f) : col);
            p.setAlpha(215);
            c.drawPath(path, p);
            p.setColor(0x66FFFFFF); p.setStrokeWidth(Math.max(1f, s * 0.08f)); p.setStyle(Paint.Style.STROKE);
            c.drawLine(0, -s * 0.85f, 0, s * 0.95f, p);
            p.setStyle(Paint.Style.FILL);
            c.restore();
        }
        p.setAlpha(255);
    }

    // ------------------------------------------------------------------ Bintang-bintang & Asteroid
    void space(Canvas c, double u, double sh) {
        p.setShader(sky); c.drawRect(0, 0, w, h, p);
        p.setShader(glow1); c.drawRect(0, 0, w, h, p);
        p.setShader(glow2); c.drawRect(0, 0, w, h, p); p.setShader(null);
        stars(c, u, sh, Nv145ThMath.N_STAR, 1f);
        // shooting stars (2 per loop, alpha 0 at both ends)
        for (int i = 0; i < 2; i++) {
            Nv145ThMath.meteor2(i, u, o);
            if (o[2] <= 0.01) continue;
            float hx = (float) (o[0] * w), hy = (float) (o[1] * h), a = (float) o[2];
            float dx = -0.30f * w * 0.35f, dy = -0.16f * h * 0.35f;
            for (int k = 0; k < 6; k++) {
                float f0 = k / 6f, f1 = (k + 1) / 6f;
                add.setColor(0xFFE6F0FF); add.setAlpha((int) (220 * a * (1 - f0)));
                add.setStrokeWidth((2.2f - 1.6f * f0) * dens);
                c.drawLine(hx + dx * f0, hy + dy * f0, hx + dx * f1, hy + dy * f1, add);
            }
        }
        // asteroids
        float base = Math.min(w, h) * 0.075f;
        for (int i = 0; i < Nv145ThMath.N_AST; i++) {
            Nv145ThMath.asteroid(i, u, sh, o);
            float x = (float) (o[0] * w), y = (float) (o[1] * h), s = (float) (base * o[3] + 6 * dens);
            c.save();
            c.translate(x, y);
            c.rotate((float) Math.toDegrees(o[2]));
            c.scale(s, s);
            p.setColor(0xFF4A4152); c.drawPath(rocks[i], p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.07f); p.setColor(0xAA9A8CB0); c.drawPath(rocks[i], p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF2A2430);
            c.drawCircle(-0.25f, -0.15f, 0.18f, p); c.drawCircle(0.3f, 0.2f, 0.12f, p); c.drawCircle(0.05f, 0.38f, 0.08f, p);
            // lit rim (light from top-left)
            p.setColor(0x33FFFFFF); c.drawCircle(-0.3f, -0.35f, 0.25f, p);
            c.restore();
        }
    }

    void stars(Canvas c, double u, double sh, int n, float alphaMul) {
        for (int i = 0; i < n; i++) {
            Nv145ThMath.star(i, u, sh, o);
            float x = (float) (o[0] * w), y = (float) (o[1] * h), a = (float) o[2] * alphaMul;
            float r = (float) ((0.5 + 1.3 * o[3] * o[3]) * dens);
            add.setColor(i % 7 == 0 ? 0xFFCFE0FF : i % 11 == 0 ? 0xFFFFE4C4 : 0xFFFFFFFF);
            add.setAlpha((int) (255 * a));
            c.drawCircle(x, y, r, add);
            if (o[3] > 0.82 && a > 0.6f) {   // sparkle cross on the brightest stars
                add.setAlpha((int) (120 * (a - 0.6f) / 0.4f));
                add.setStrokeWidth(0.8f * dens);
                float L = r * 4.5f;
                c.drawLine(x - L, y, x + L, y, add); c.drawLine(x, y - L, x, y + L, add);
            }
        }
    }

    // ------------------------------------------------------------------ Aurora
    void aurora(Canvas c, double u, double sh) {
        p.setShader(sky); c.drawRect(0, 0, w, h, p);
        p.setShader(glow1); c.drawRect(0, 0, w, h, p); p.setShader(null);
        stars(c, u, sh, 70, 0.8f);
        int N = 64;
        float cw = w / (float) N;
        for (int r = Nv145ThMath.N_AUR - 1; r >= 0; r--) {
            for (int i = 0; i < N; i++) {
                double x = (i + 0.5) / N;
                float top = (float) (Nv145ThMath.auroraTop(r, x, u, sh) * h);
                float len = (float) (Nv145ThMath.auroraLen(r, x, u, sh) * h);
                float in = (float) Nv145ThMath.auroraInt(r, x, u, sh);
                int k = (int) Math.round(Nv145ThMath.auroraHue(r, x, u, sh) * (RAY_STEPS - 1));
                if (len <= 1f || in <= 0.01f) continue;
                add.setShader(rays[k]);   // unit-height gradient; canvas scale instead of mutating the shader (no per-ray native shader rebuild)
                add.setAlpha((int) (255 * in * (r == 0 ? 0.55f : 0.40f)));
                c.save();
                c.translate(0, top);
                c.scale(1f, len);
                c.drawRect((float) (x * w) - cw, 0f, (float) (x * w) + cw, 1f, add);   // exactly 2 columns overlap everywhere -> no stripes
                c.restore();
            }
        }
        add.setShader(null);
        add.setAlpha(255);
        p.setColor(0xFF020910); c.drawPath(hills1, p);
    }

    @Override public void setAlpha(int a) {}
    @Override public void setColorFilter(ColorFilter f) {}
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }

    // ------------------------------------------------------------------ picker tile
    /** Round animated preview for the theme screen (animates only while attached and its window is visible). */
    static final class Tile extends View {
        final Nv145ThLive d;
        boolean sel; int ring;
        final Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path clip = new Path();

        Tile(Context c, int kind) {
            super(c);
            d = new Nv145ThLive(c, kind, 0.45f);
            d.setCallback(this);
        }

        @Override protected boolean verifyDrawable(Drawable who) { return who == d || super.verifyDrawable(who); }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            float s = Math.min(w, h), in = s * 0.07f;
            d.setBounds((int) ((w - s) / 2f + in), (int) ((h - s) / 2f + in), (int) ((w + s) / 2f - in), (int) ((h + s) / 2f - in));
            clip.reset();
            clip.addCircle(w / 2f, h / 2f, s / 2f - in, Path.Direction.CW);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h), in = s * 0.07f;
            c.save(); c.clipPath(clip); d.draw(c); c.restore();
            rp.setStyle(Paint.Style.STROKE);
            rp.setStrokeWidth(Math.max(1f, s * 0.02f));
            rp.setColor((ring & 0xFFFFFF) | 0x5A000000);
            c.drawCircle(w / 2f, h / 2f, s / 2f - in, rp);
            if (sel) {
                rp.setColor(ring);
                rp.setStrokeWidth(s * 0.055f);
                c.drawCircle(w / 2f, h / 2f, s / 2f - in * 0.45f, rp);
            }
        }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); d.setVisible(getWindowVisibility() == VISIBLE, false); invalidate(); }
        @Override protected void onDetachedFromWindow() { d.setVisible(false, false); super.onDetachedFromWindow(); }
        @Override protected void onWindowVisibilityChanged(int v) { super.onWindowVisibilityChanged(v); d.setVisible(v == VISIBLE, false); }
    }
}
