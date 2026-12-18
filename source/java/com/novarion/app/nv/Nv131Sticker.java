package com.novarion.app.nv;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * NovarioN 1.22 vc31 (Poster rev.): our own sticker set, drawn in code (no third-party art), so every sticker is sharp at
 * any export size and can move in "Poster hidup". 15 cosmos / void / crystal / music stickers x 3 styles (Neon, Kristal,
 * Emas). Neon follows the app theme accent. Drawn in a box of size s centred on (0, 0).
 */
final class Nv131Sticker {
    static final int N = 15;
    static final int ST_NEON = 0, ST_CRYSTAL = 1, ST_GOLD = 2, N_ST = 3;
    static final String[] KEY = {"sk131_sparkle", "sk131_planet", "sk131_moon", "sk131_yinyang", "sk131_gem", "sk131_notes", "sk131_heart",
            "sk131_comet", "sk131_eq", "sk131_vinyl", "sk131_crown", "sk131_galaxy", "sk131_bolt", "sk131_phones", "sk131_flame"};

    static {
        try {
            Nv105T.p("sk131_sparkle", "Sparkle", "Kilauan", "Étincelle", "Csillogás", "きらめき", "閃光");
            Nv105T.p("sk131_planet", "Planet", "Planet", "Planète", "Bolygó", "惑星", "行星");
            Nv105T.p("sk131_moon", "Crescent moon", "Bulan sabit", "Croissant de lune", "Holdsarló", "三日月", "新月");
            Nv105T.p("sk131_yinyang", "Void Yin-Yang", "Void Yin-Yang", "Void Yin-Yang", "Void Yin-Yang", "ヴォイド陰陽", "虛空陰陽");
            Nv105T.p("sk131_gem", "Crystal", "Kristal", "Cristal", "Kristály", "クリスタル", "水晶");
            Nv105T.p("sk131_notes", "Music notes", "Not musik", "Notes", "Hangjegyek", "音符", "音符");
            Nv105T.p("sk131_heart", "Cosmic heart", "Hati kosmik", "Cœur cosmique", "Kozmikus szív", "宇宙のハート", "宇宙之心");
            Nv105T.p("sk131_comet", "Comet", "Komet", "Comète", "Üstökös", "彗星", "彗星");
            Nv105T.p("sk131_eq", "Equalizer", "Equalizer", "Égaliseur", "Hangszínszabályzó", "イコライザー", "等化器");
            Nv105T.p("sk131_vinyl", "Vinyl", "Piringan hitam", "Vinyle", "Bakelit", "レコード", "黑膠");
            Nv105T.p("sk131_crown", "Void crown", "Mahkota void", "Couronne du vide", "Üresség koronája", "ヴォイドの王冠", "虛空王冠");
            Nv105T.p("sk131_galaxy", "Galaxy", "Galaksi", "Galaxie", "Galaxis", "銀河", "星系");
            Nv105T.p("sk131_bolt", "Lightning", "Petir", "Éclair", "Villám", "稲妻", "閃電");
            Nv105T.p("sk131_phones", "Headphones", "Headphone", "Casque", "Fejhallgató", "ヘッドホン", "耳機");
            Nv105T.p("sk131_flame", "Flame", "Api", "Flamme", "Láng", "炎", "火焰");
        } catch (Throwable ignored) {}
    }

    static void init() {}

    static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);

    /** Main ink of a style: [light, mid, dark]. */
    static int[] ink(int style, int acc) {
        acc |= 0xFF000000;
        switch (style) {
            case ST_CRYSTAL: return new int[]{0xFFF4FEFF, Nv120.mix(0xFF8FE6FF, acc, 0.18f), 0xFF3A8FB8};
            case ST_GOLD: return new int[]{0xFFFFF3C4, 0xFFE8B03A, 0xFF8A5A12};
            default: return new int[]{Nv120.mix(0xFFFFFFFF, acc, 0.35f), acc, Nv120.mix(acc, 0xFF000000, 0.45f)};
        }
    }

    static int glowCol(int style, int acc) {
        switch (style) {
            case ST_CRYSTAL: return 0xFFA8EEFF;
            case ST_GOLD: return 0xFFFFC94A;
            default: return Nv120.mix(acc | 0xFF000000, 0xFFFFFFFF, 0.2f);
        }
    }

    /**
     * Draw sticker k centred on (0, 0) inside an s x s box. T = time (ms) for the moving stickers; live = animate.
     * glow = soft halo, outline = white rim (the layer's Pendar tepi / Garis tepi switches).
     */
    static void draw(Canvas c, int k, float s, int style, int acc, long T, boolean live, boolean glow, boolean outline) {
        if (k < 0 || k >= N) return;
        float R = s / 2f;
        float t = live ? T / 1000f : 1.2f;
        int[] in = ink(style, acc);
        Path p = shape(k, R, t);
        Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (glow) {
            fp.setColor(Nv120.alpha(glowCol(style, acc), 210));
            fp.setMaskFilter(new BlurMaskFilter(Math.max(1f, R * 0.22f), BlurMaskFilter.Blur.OUTER));
            c.drawPath(p, fp);
            fp.setMaskFilter(null);
        }
        if (outline) {
            fp.setStyle(Paint.Style.STROKE); fp.setStrokeJoin(Paint.Join.ROUND);
            fp.setStrokeWidth(R * 0.12f); fp.setColor(0xF2FFFFFF);
            c.drawPath(p, fp);
            fp.setStyle(Paint.Style.FILL);
        }
        // body: diagonal gradient of the style
        fp.setShader(new LinearGradient(-R, -R, R, R, in, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(p, fp);
        fp.setShader(null);
        details(c, k, R, t, style, acc, in, live);
        // soft rim so the sticker reads on any background
        fp.setStyle(Paint.Style.STROKE); fp.setStrokeWidth(Math.max(1f, R * 0.025f)); fp.setColor(Nv120.alpha(in[0], 170));
        c.drawPath(p, fp);
    }

    static Path star4(float cx, float cy, float r, float waist) {
        Path p = new Path();
        p.moveTo(cx, cy - r);
        p.quadTo(cx + r * waist, cy - r * waist, cx + r, cy);
        p.quadTo(cx + r * waist, cy + r * waist, cx, cy + r);
        p.quadTo(cx - r * waist, cy + r * waist, cx - r, cy);
        p.quadTo(cx - r * waist, cy - r * waist, cx, cy - r);
        p.close();
        return p;
    }

    /** The filled silhouette of sticker k (unit radius R). */
    static Path shape(int k, float R, float t) {
        Path p = new Path();
        switch (k) {
            case 0: {   // sparkle (twinkles)
                float tw = 0.85f + 0.15f * (float) Math.sin(t * 3.1);
                p.addPath(star4(-R * 0.12f, R * 0.08f, R * 0.82f * tw, 0.16f));
                p.addPath(star4(R * 0.58f, -R * 0.58f, R * 0.30f * (1.8f - tw), 0.2f));
                p.addPath(star4(R * 0.62f, R * 0.62f, R * 0.18f * tw, 0.2f));
                break;
            }
            case 1: {   // planet with ring
                p.addCircle(0, 0, R * 0.52f, Path.Direction.CW);
                Path ring = new Path();
                ring.addOval(new RectF(-R * 0.98f, -R * 0.24f, R * 0.98f, R * 0.24f), Path.Direction.CW);
                Path hole = new Path();
                hole.addOval(new RectF(-R * 0.74f, -R * 0.13f, R * 0.74f, R * 0.13f), Path.Direction.CW);
                ring.op(hole, Path.Op.DIFFERENCE);
                android.graphics.Matrix m = new android.graphics.Matrix(); m.setRotate(-18);
                ring.transform(m);
                p.op(ring, Path.Op.UNION);
                break;
            }
            case 2: {   // crescent moon + tiny star
                p.addCircle(0, 0, R * 0.80f, Path.Direction.CW);
                Path cut = new Path(); cut.addCircle(R * 0.36f, -R * 0.22f, R * 0.68f, Path.Direction.CW);
                p.op(cut, Path.Op.DIFFERENCE);
                p.addPath(star4(R * 0.52f, R * 0.18f, R * 0.20f * (0.8f + 0.2f * (float) Math.sin(t * 2.4)), 0.2f));
                break;
            }
            case 3: {   // void yin-yang disc (details draw the halves)
                p.addCircle(0, 0, R * 0.86f, Path.Direction.CW);
                break;
            }
            case 4: {   // crystal gem
                p.moveTo(-R * 0.55f, -R * 0.62f); p.lineTo(R * 0.55f, -R * 0.62f); p.lineTo(R * 0.90f, -R * 0.18f);
                p.lineTo(0, R * 0.90f); p.lineTo(-R * 0.90f, -R * 0.18f); p.close();
                break;
            }
            case 5: {   // two beamed eighth notes
                p.addOval(new RectF(-R * 0.86f, R * 0.30f, -R * 0.30f, R * 0.74f), Path.Direction.CW);
                p.addOval(new RectF(R * 0.20f, R * 0.12f, R * 0.76f, R * 0.56f), Path.Direction.CW);
                p.addRect(-R * 0.42f, -R * 0.56f, -R * 0.32f, R * 0.52f, Path.Direction.CW);
                p.addRect(R * 0.64f, -R * 0.74f, R * 0.74f, R * 0.34f, Path.Direction.CW);
                Path beam = new Path();
                beam.moveTo(-R * 0.42f, -R * 0.56f); beam.lineTo(R * 0.74f, -R * 0.86f); beam.lineTo(R * 0.74f, -R * 0.62f); beam.lineTo(-R * 0.42f, -R * 0.32f); beam.close();
                p.op(beam, Path.Op.UNION);
                break;
            }
            case 6: {   // heart (beats a little)
                float b = 1f + 0.05f * (float) Math.max(0, Math.sin(t * 5.0));
                float r = R * b;
                p.moveTo(0, r * 0.86f);
                p.cubicTo(-r * 1.25f, r * 0.05f, -r * 0.78f, -r * 0.98f, 0, -r * 0.42f);
                p.cubicTo(r * 0.78f, -r * 0.98f, r * 1.25f, r * 0.05f, 0, r * 0.86f);
                p.close();
                break;
            }
            case 7: {   // comet: head + tapered tail
                p.addCircle(R * 0.50f, -R * 0.50f, R * 0.30f, Path.Direction.CW);
                Path tail = new Path();
                tail.moveTo(R * 0.30f, -R * 0.75f); tail.quadTo(-R * 0.30f, -R * 0.10f, -R * 0.92f, R * 0.92f);
                tail.quadTo(-R * 0.05f, R * 0.05f, R * 0.75f, -R * 0.30f); tail.close();
                p.op(tail, Path.Op.UNION);
                break;
            }
            case 8: {   // equalizer bars (dance)
                float[] base = {0.45f, 0.80f, 1.0f, 0.65f, 0.38f};
                float bw = R * 0.26f, gap = R * 0.10f, x0 = -(5 * bw + 4 * gap) / 2f;
                for (int i = 0; i < 5; i++) {
                    float h = base[i] * (0.7f + 0.3f * (float) Math.abs(Math.sin(t * (2.2 + i * 0.7) + i)));
                    float x = x0 + i * (bw + gap);
                    p.addRoundRect(new RectF(x, R * 0.86f - h * R * 1.7f, x + bw, R * 0.86f), bw / 2, bw / 2, Path.Direction.CW);
                }
                break;
            }
            case 9: {   // vinyl disc
                p.addCircle(0, 0, R * 0.92f, Path.Direction.CW);
                break;
            }
            case 10: {  // void crown
                p.moveTo(-R * 0.86f, R * 0.56f); p.lineTo(-R * 0.94f, -R * 0.52f); p.lineTo(-R * 0.48f, -R * 0.06f);
                p.lineTo(0, -R * 0.78f); p.lineTo(R * 0.48f, -R * 0.06f); p.lineTo(R * 0.94f, -R * 0.52f); p.lineTo(R * 0.86f, R * 0.56f); p.close();
                p.addRoundRect(new RectF(-R * 0.86f, R * 0.62f, R * 0.86f, R * 0.84f), R * 0.06f, R * 0.06f, Path.Direction.CW);
                break;
            }
            case 11: {  // spiral galaxy (turns slowly)
                double rot = t * 0.35;
                for (int arm = 0; arm < 3; arm++) {
                    for (int i = 0; i < 26; i++) {
                        double f = i / 25.0, a = rot + arm * Math.PI * 2 / 3 + f * 4.2;
                        float rr = (float) (R * (0.10 + 0.82 * f)), d = R * (0.13f - 0.08f * (float) f);
                        p.addCircle((float) (Math.cos(a) * rr), (float) (Math.sin(a) * rr * 0.72), d, Path.Direction.CW);
                    }
                }
                p.addCircle(0, 0, R * 0.24f, Path.Direction.CW);
                break;
            }
            case 12: {  // lightning bolt
                p.moveTo(R * 0.20f, -R * 0.96f); p.lineTo(-R * 0.62f, R * 0.12f); p.lineTo(-R * 0.04f, R * 0.12f);
                p.lineTo(-R * 0.26f, R * 0.96f); p.lineTo(R * 0.64f, -R * 0.20f); p.lineTo(R * 0.06f, -R * 0.20f); p.close();
                break;
            }
            case 13: {  // headphones
                Path band = new Path();
                band.addArc(new RectF(-R * 0.80f, -R * 0.84f, R * 0.80f, R * 0.76f), 180, 180);
                Paint sp = new Paint(); sp.setStyle(Paint.Style.STROKE); sp.setStrokeWidth(R * 0.16f); sp.setStrokeCap(Paint.Cap.ROUND);
                Path bandFill = new Path(); sp.getFillPath(band, bandFill);
                p.addPath(bandFill);
                p.addRoundRect(new RectF(-R * 0.96f, -R * 0.06f, -R * 0.50f, R * 0.80f), R * 0.18f, R * 0.18f, Path.Direction.CW);
                p.addRoundRect(new RectF(R * 0.50f, -R * 0.06f, R * 0.96f, R * 0.80f), R * 0.18f, R * 0.18f, Path.Direction.CW);
                break;
            }
            default: {  // flame (flickers)
                float fl = 0.06f * (float) Math.sin(t * 7.0);
                p.moveTo(0, R * 0.92f);
                p.cubicTo(-R * 0.82f, R * 0.84f, -R * 0.80f, -R * 0.05f, -R * 0.26f, -R * 0.45f);
                p.cubicTo(-R * 0.30f, -R * 0.10f, -R * 0.06f, -R * 0.02f, -R * 0.02f, -R * 0.20f);
                p.cubicTo(R * (0.02f + fl), -R * 0.60f, R * 0.10f, -R * 0.78f, R * (0.04f + fl), -R * 0.96f);
                p.cubicTo(R * 0.62f, -R * 0.52f, R * 0.86f, R * 0.04f, R * 0.66f, R * 0.46f);
                p.cubicTo(R * 0.52f, R * 0.78f, R * 0.30f, R * 0.92f, 0, R * 0.92f);
                p.close();
            }
        }
        return p;
    }

    /** Inner details drawn over the body. */
    static void details(Canvas c, int k, float R, float t, int style, int acc, int[] in, boolean live) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        switch (k) {
            case 1: {   // planet shading band
                p.setColor(Nv120.alpha(in[2], 90));
                c.drawArc(new RectF(-R * 0.52f, -R * 0.52f, R * 0.52f, R * 0.52f), 20, 140, false, p);
                p.setColor(0x55FFFFFF); c.drawCircle(-R * 0.18f, -R * 0.22f, R * 0.12f, p);
                break;
            }
            case 3: {   // yin-yang halves (rotate in Poster hidup)
                int sv = c.save(); c.rotate(live ? t * 24f : 0);
                float r = R * 0.86f;
                RectF o = new RectF(-r, -r, r, r);
                p.setColor(0xF0100818); c.drawArc(o, 90, 180, true, p);
                c.drawCircle(0, r / 2, r / 2, p);
                p.setColor(in[0]); c.drawCircle(0, -r / 2, r / 2, p);
                p.setColor(0xF0100818); c.drawCircle(0, -r / 2, r / 7, p);
                p.setColor(in[0]); c.drawCircle(0, r / 2, r / 7, p);
                c.restoreToCount(sv);
                break;
            }
            case 4: {   // gem facets
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(R * 0.035f); p.setColor(Nv120.alpha(0xFFFFFFFF, 170));
                c.drawLine(-R * 0.90f, -R * 0.18f, R * 0.90f, -R * 0.18f, p);
                c.drawLine(-R * 0.28f, -R * 0.62f, -R * 0.40f, -R * 0.18f, p);
                c.drawLine(R * 0.28f, -R * 0.62f, R * 0.40f, -R * 0.18f, p);
                c.drawLine(-R * 0.40f, -R * 0.18f, 0, R * 0.90f, p);
                c.drawLine(R * 0.40f, -R * 0.18f, 0, R * 0.90f, p);
                p.setStyle(Paint.Style.FILL); p.setColor(0x66FFFFFF);
                Path hi = new Path(); hi.moveTo(-R * 0.55f, -R * 0.62f); hi.lineTo(-R * 0.28f, -R * 0.62f); hi.lineTo(-R * 0.40f, -R * 0.18f); hi.lineTo(-R * 0.90f, -R * 0.18f); hi.close();
                c.drawPath(hi, p);
                glint(c, R * 0.42f, -R * 0.40f, R * 0.22f, t, live);
                break;
            }
            case 6: {   // star inside the heart
                p.setColor(0xCCFFFFFF);
                c.drawPath(star4(-R * 0.28f, -R * 0.12f, R * 0.20f, 0.2f), p);
                break;
            }
            case 7: {   // comet head glow
                p.setShader(new RadialGradient(R * 0.50f, -R * 0.50f, R * 0.36f, 0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                c.drawCircle(R * 0.50f, -R * 0.50f, R * 0.36f, p);
                break;
            }
            case 9: {   // vinyl grooves + label + turning highlight
                p.setColor(0xF0121216); c.drawCircle(0, 0, R * 0.86f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, R * 0.012f)); p.setColor(0x33FFFFFF);
                for (float g = 0.40f; g < 0.84f; g += 0.07f) c.drawCircle(0, 0, R * g, p);
                p.setStyle(Paint.Style.FILL);
                int sv = c.save(); c.rotate(live ? t * 120f : 30f);
                p.setColor(0x30FFFFFF);
                c.drawArc(new RectF(-R * 0.86f, -R * 0.86f, R * 0.86f, R * 0.86f), -20, 40, true, p);
                c.drawArc(new RectF(-R * 0.86f, -R * 0.86f, R * 0.86f, R * 0.86f), 160, 40, true, p);
                c.restoreToCount(sv);
                p.setShader(new LinearGradient(-R * 0.3f, -R * 0.3f, R * 0.3f, R * 0.3f, in[0], in[1], Shader.TileMode.CLAMP));
                c.drawCircle(0, 0, R * 0.32f, p); p.setShader(null);
                p.setColor(0xFF121216); c.drawCircle(0, 0, R * 0.05f, p);
                break;
            }
            case 10: {  // crown gems
                p.setColor(0xF0100818);
                c.drawCircle(0, R * 0.20f, R * 0.13f, p);
                c.drawCircle(-R * 0.50f, R * 0.30f, R * 0.09f, p);
                c.drawCircle(R * 0.50f, R * 0.30f, R * 0.09f, p);
                p.setColor(Nv120.alpha(acc, 255)); c.drawCircle(0, R * 0.20f, R * 0.08f, p);
                glint(c, 0, -R * 0.78f, R * 0.20f, t, live);
                break;
            }
            case 11: {  // galaxy core
                p.setShader(new RadialGradient(0, 0, R * 0.36f, 0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                c.drawCircle(0, 0, R * 0.36f, p);
                break;
            }
            case 13: {  // headphone cushions
                p.setColor(Nv120.alpha(in[2], 160));
                c.drawRoundRect(new RectF(-R * 0.86f, R * 0.06f, -R * 0.60f, R * 0.68f), R * 0.1f, R * 0.1f, p);
                c.drawRoundRect(new RectF(R * 0.60f, R * 0.06f, R * 0.86f, R * 0.68f), R * 0.1f, R * 0.1f, p);
                break;
            }
            case 14: {  // inner flame
                p.setColor(Nv120.alpha(0xFFFFFFFF, 150));
                Path q = new Path();
                q.moveTo(0, R * 0.80f);
                q.cubicTo(-R * 0.40f, R * 0.72f, -R * 0.36f, R * 0.20f, -R * 0.02f, -R * 0.06f);
                q.cubicTo(R * 0.30f, R * 0.22f, R * 0.40f, R * 0.70f, 0, R * 0.80f);
                q.close();
                c.drawPath(q, p);
                break;
            }
            case 0: case 2: case 12:
                glint(c, R * 0.10f, -R * 0.30f, R * 0.14f, t, live);
                break;
            default:
        }
    }

    /** Small white 4-point glint; twinkles in Poster hidup. */
    static void glint(Canvas c, float x, float y, float r, float t, boolean live) {
        float k = live ? 0.55f + 0.45f * (float) Math.abs(Math.sin(t * 2.7 + x)) : 1f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Nv120.alpha(0xFFFFFFFF, Math.round(235 * k)));
        c.drawPath(star4(x, y, r * k, 0.14f), p);
    }

    /** Picker tile that draws sticker k. */
    static View thumb(Context a, final int k, final int style, final int acc) {
        View v = new View(a) {
            @Override protected void onDraw(Canvas c) {
                int w = getWidth(), h = getHeight();
                if (w <= 0 || h <= 0) return;
                int sv = c.save(); c.translate(w / 2f, h / 2f);
                Nv131Sticker.draw(c, k, Math.min(w, h) * 0.78f, style, acc, 1200, false, false, false);
                c.restoreToCount(sv);
            }
        };
        v.setContentDescription(Nv105T.t(KEY[k]));
        return v;
    }
}
