package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * NovarioN 1.22: optional video effects (Nova 14:14: none on by default, each one a choice).
 * Bintang (stars), Kilau (glow), Pecah (shatter), Awan (clouds), Cahaya matahari (sun rays / light leak),
 * Pantulan air (water reflection; both project types since 1.22 vc30). Each has an on/off and a strength.
 */
final class Nv122Fx {
    static final int STARS = 0, GLOW = 1, SHATTER = 2, CLOUDS = 3, SUN = 4, WATER = 5, N = 6;
    static final String[] KEYS = {"fx122_stars", "fx122_glow", "fx122_shatter", "fx122_clouds", "fx122_sun", "fx122_water"};

    static {
        Nv105T.p("fx122_title", "Effects", "Efek", "Effets", "Effektek", "エフェクト", "效果");
        Nv105T.p("fx122_sub", "All off by default — turn on the ones you want", "Semua mati dulu — nyalakan yang kamu mau",
                "Tous désactivés par défaut — activez ceux que vous voulez", "Alapból mind ki van kapcsolva — kapcsold be, amit szeretnél",
                "初期状態はすべてオフ — 使いたいものをオンに", "預設全部關閉 — 開啟你想要的");
        Nv105T.p("fx122_stars", "Stars & sparkles", "Bintang & kilauan", "Étoiles & paillettes", "Csillagok & szikrák", "星＆きらめき", "星星與閃光");
        Nv105T.p("fx122_glow", "Glow", "Kilau", "Lueur", "Ragyogás", "グロー", "發光");
        Nv105T.p("fx122_shatter", "Shatter (lyric leaves as sparks)", "Pecah (lirik pecah jadi percikan)", "Éclat (les paroles se brisent en étincelles)",
                "Szétesés (a szöveg szikrákra hullik)", "砕け（歌詞が火花になって消える）", "碎裂（歌詞化為火花消失）");
        Nv105T.p("fx122_clouds", "Clouds", "Awan", "Nuages", "Felhők", "雲", "雲朵");
        Nv105T.p("fx122_sun", "Sunlight", "Cahaya matahari", "Lumière du soleil", "Napfény", "日差し", "陽光");
        Nv105T.p("fx122_water", "Water reflection", "Pantulan air", "Reflet dans l'eau", "Vízi tükröződés", "水面の反射", "水面倒影");
        Nv105T.p("fx122_on", "On", "Nyala", "Activé", "Be", "オン", "開");
        Nv105T.p("fx122_off", "Off", "Mati", "Désactivé", "Ki", "オフ", "關");
        Nv105T.p("fx122_amt", "Strength", "Kekuatan", "Intensité", "Erősség", "強さ", "強度");
    }

    final boolean[] on = new boolean[N];
    /** 1.22 vc33: redraw callbacks of the on/off rows (Sinematik switches Pantulan air on from outside). */
    final transient java.util.ArrayList<Runnable> redraws = new java.util.ArrayList<Runnable>();   // r5-fx: transient (UI callbacks, never part of the project JSON)
    /** r5-fx (item 9): the 14 new whole-frame effects (Nv156Fx*), all off; saved/undone with the project as "x". */
    Nv156FxSet x = new Nv156FxSet();
    void refreshRows() { for (Runnable r : new java.util.ArrayList<Runnable>(redraws)) { try { r.run(); } catch (Throwable ignored) {} } }
    final float[] amt = {0.6f, 0.6f, 0.6f, 0.5f, 0.5f, 0.6f};

    boolean is(int k) { return on[k]; }
    float a(int k) { return on[k] ? amt[k] : 0f; }

    Nv122Fx copy() { Nv122Fx f = new Nv122Fx(); System.arraycopy(on, 0, f.on, 0, N); System.arraycopy(amt, 0, f.amt, 0, N); f.x = x == null ? new Nv156FxSet() : x.copy(); return f; }   // r5-fx: + x

    // =================================================================== UI section
    static void section(final Nv122Ui ui, LinearLayout col, final Nv122Fx fx, boolean water, final Runnable changed) {
        // r5-fx (item 9, Nova 19:34): compact chip row (6 existing + 14 new) + "^" previews; the old tall rows stay as fallback
        if (water) try { fx.redraws.clear(); Nv156FxUi.build(ui, col, fx, true, changed); return; } catch (Throwable e) { android.util.Log.w("Nv122Fx", "r5-fx section", e); col.removeAllViews(); }
        col.addView(ui.head(Nv105T.t("fx122_title")));
        col.addView(ui.note(Nv105T.t("fx122_sub")));
        int[] order = water ? new int[]{STARS, GLOW, SHATTER, CLOUDS, SUN, WATER} : new int[]{STARS, GLOW, SHATTER, CLOUDS, SUN};
        rows(ui, col, fx, order, changed);
    }

    /** 1.22 vc31 task 9: the same on/off + strength rows in any order (Poster: water, stars, clouds, sun, glow). */
    static void rows(final Nv122Ui ui, LinearLayout col, final Nv122Fx fx, int[] order, final Runnable changed) {
        for (final int k : order) {
            final LinearLayout box = new LinearLayout(ui.a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(ui.dp(14), ui.dp(8), ui.dp(10), ui.dp(8));
            box.setBackground(Nv120.box(ui.th.card, ui.dp(14), ui.th.line, 1));
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = ui.dp(8);
            col.addView(box, bl);
            final LinearLayout row = new LinearLayout(ui.a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            box.addView(row);
            final SeekBar sb = ui.seek(Math.round(fx.amt[k] * 100), new Nv120List.Cb<Integer>() { public void on(Integer v) { fx.amt[k] = Math.max(0.05f, v / 100f); changed.run(); } });
            final TextView sl = Nv120.tv(ui.a, Nv105T.t("fx122_amt"), 12, Nv120.on2(ui.th.card), false);
            box.addView(sl);
            box.addView(sb, new LinearLayout.LayoutParams(-1, ui.dp(36)));
            final Runnable[] draw = new Runnable[1];
            draw[0] = new Runnable() { public void run() {
                row.removeAllViews();
                row.addView(Nv120.one(ui.a, Nv105T.t(KEYS[k]), 15, Nv120.on(ui.th.card), false), new LinearLayout.LayoutParams(0, -2, 1f));
                TextView c = ui.pill(Nv105T.t(fx.on[k] ? "fx122_on" : "fx122_off"), fx.on[k]);
                c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { fx.on[k] = !fx.on[k]; draw[0].run(); changed.run(); } });
                row.addView(c);
                sl.setVisibility(fx.on[k] ? View.VISIBLE : View.GONE);
                sb.setVisibility(fx.on[k] ? View.VISIBLE : View.GONE);
            }};
            draw[0].run();
            fx.redraws.add(draw[0]);
        }
    }

    // =================================================================== drawing (deterministic: preview == export)
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    Bitmap cloud;

    static long rnd(long s) { return s * 6364136223846793005L + 1442695040888963407L; }
    static float u(long s) { return ((s >>> 33) & 0xFFFF) / 65535f; }

    /** Twinkling stars + a few cross sparkles (ref1 feel). */
    void stars(Canvas c, int W, int H, long t) {
        float k = a(STARS);
        if (k <= 0) return;
        float U = Math.min(W, H);
        int n = 18 + Math.round(50 * k);
        long s = 77;
        p.setShader(null); p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < n; i++) {
            s = rnd(s); float rx = u(s); s = rnd(s); float ry = u(s); s = rnd(s); float rv = u(s);
            float ph = (float) Math.sin(t / (500.0 + 500 * rv) + i * 1.7);
            float y = (ry * H - (t * 0.006f * (0.4f + rx))) % H;
            if (y < 0) y += H;
            p.setColor(Nv120.alpha(0xFFFFFFFF, Math.round((60 + 150 * Math.max(0, ph)) * Math.min(1f, 0.4f + k))));
            c.drawCircle(rx * W, y, U * (0.0016f + 0.0022f * rv) * (1 + Math.max(0, ph)), p);
        }
        int crosses = 2 + Math.round(5 * k);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < crosses; i++) {
            s = rnd(s); float rx = u(s); s = rnd(s); float ry = u(s);
            float ph = (float) Math.max(0, Math.sin(t / 900.0 + i * 2.3));
            if (ph < 0.05f) continue;
            float L = U * 0.018f * ph, x = rx * W, y = ry * H;
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(U * 0.0022f);
            p.setColor(Nv120.alpha(0xFFFFFFFF, Math.round(200 * ph)));
            c.drawLine(x - L, y, x + L, y, p); c.drawLine(x, y - L, x, y + L, p);
            p.setStyle(Paint.Style.FILL);
        }
    }

    Bitmap cloudBmp() {
        if (cloud != null) return cloud;
        // 1.22b: denser puff (solid white core + soft rim + light grey underside) so clouds read on dark, light and photo backgrounds
        Bitmap b = Bitmap.createBitmap(512, 240, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        float[][] puffs = {{120, 150, 78}, {205, 112, 98}, {305, 118, 92}, {392, 150, 74}, {255, 165, 90}, {165, 172, 70}, {345, 176, 70}};
        for (float[] f : puffs) {
            q.setShader(new RadialGradient(f[0], f[1], f[2], new int[]{0xFFFFFFFF, 0xEEFFFFFF, 0x99F2F4F8, 0x00FFFFFF}, new float[]{0f, 0.45f, 0.75f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(f[0], f[1], f[2], q);
        }
        q.setShader(new android.graphics.LinearGradient(0, 150, 0, 240, 0x00000000, 0x33505A6E, Shader.TileMode.CLAMP));
        q.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_ATOP));
        c.drawRect(0, 0, 512, 240, q);
        cloud = b;
        return b;
    }

    /**
     * Soft clouds drifting sideways. 1.22b: drawn above photo/video layers (below the text), already spread over the frame at
     * t = 0, faster drift and stronger opacity so they are clearly visible in preview and export.
     */
    void clouds(Canvas c, int W, int H, long t) {
        float k = a(CLOUDS);
        if (k <= 0) return;
        Bitmap b = cloudBmp();
        float[] ys = {0.10f, 0.30f, 0.55f, 0.80f, 0.20f};
        float[] sc = {0.95f, 0.70f, 1.05f, 0.80f, 0.55f};
        float[] sp = {0.030f, 0.045f, 0.022f, 0.036f, 0.055f};    // frame widths per second
        float[] x0 = {0.05f, 0.55f, 0.30f, 0.75f, 0.15f};
        p.setShader(null);
        for (int i = 0; i < ys.length; i++) {
            float w = W * sc[i], h = w * b.getHeight() / b.getWidth();
            float span = W + w;
            float x = ((x0[i] * W + w + t / 1000f * sp[i] * W) % span) - w;
            float base = 0.55f + 0.45f * k;
            p.setAlpha(Math.round(255 * Math.min(1f, base * (i == 4 ? 0.75f : 0.95f))));
            c.drawBitmap(b, null, new RectF(x, ys[i] * H - h / 2, x + w, ys[i] * H + h / 2), p);
        }
        p.setAlpha(255);
    }

    final Path ray = new Path();

    /** Warm sun glow in the top corner with slowly turning rays, plus a light leak. */
    void sun(Canvas c, int W, int H, long t) {
        float k = a(SUN);
        if (k <= 0) return;
        float cx = W * 0.86f, cy = H * 0.05f, R = Math.max(W, H) * 1.15f;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, cy, Math.max(W, H) * 0.75f, new int[]{Nv120.alpha(0xFFFFE6B0, Math.round(190 * k)), Nv120.alpha(0xFFFFB866, Math.round(70 * k)), 0x00FFB866},
                new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(new RadialGradient(cx, cy, R, new int[]{Nv120.alpha(0xFFFFF3D6, Math.round(110 * k)), 0x00FFF3D6}, null, Shader.TileMode.CLAMP));
        double base = Math.toRadians(100 + (t / 1000.0) * 2.0);
        for (int i = 0; i < 9; i++) {
            double ang = base + i * Math.toRadians(13 + (i % 3) * 3), wd = Math.toRadians(3 + (i % 4));
            ray.reset();
            ray.moveTo(cx, cy);
            ray.lineTo(cx + (float) (Math.cos(ang - wd) * R), cy + (float) (Math.sin(ang - wd) * R));
            ray.lineTo(cx + (float) (Math.cos(ang + wd) * R), cy + (float) (Math.sin(ang + wd) * R));
            ray.close();
            c.drawPath(ray, p);
        }
        float pulse = 0.6f + 0.4f * (float) Math.sin(t / 1300.0);
        p.setShader(new LinearGradient(0, H, W * 0.6f, H * 0.55f, Nv120.alpha(0xFFFF8A3D, Math.round(80 * k * pulse)), 0x00FF8A3D, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
    }

    /** Text glow radius / alpha factor for a given unit size. */
    float glowR(float U) { return U * (0.010f + 0.028f * a(GLOW)); }
}
