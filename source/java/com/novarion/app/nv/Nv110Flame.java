package com.novarion.app.nv;

import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.Log;
import com.metrolist.music.utils.StreakTier;

/**
 * NovarioN 1.10 item 7 (Nova 08:58): new "Gaya api" — every streak tier has its own shape (not only another colour), animated.
 * Replaces FlameArt.draw everywhere (gallery, Home streak card, share poster). Streak logic / thresholds untouched.
 *  0 Padam = smoking wick, 1 Percikan = sparks, 2 Menyala = candle, 3 Membara = cracked ember, 4 Berkobar = twin flames,
 *  5 Inferno = flame + smoke ring, 6 Api Biru = crystal blue flame, 7 Plasma = purple electric flame,
 *  8 Legenda = golden crowned flame, 9 Abadi = cosmic phoenix flame.
 * phase: 0..1 animation cycle supplied by the caller. lit=false: locked tier, drawn in grey.
 */
public final class Nv110Flame {
    private Nv110Flame() {}

    static final float TAU = 6.2831855f;

    /** First instruction of FlameArt.draw: true = drawn here. */
    public static boolean draw(Canvas c, float w, float h, StreakTier t, boolean lit, float ph) {
        if (Nv113.isSecret(t)) { try { Nv113.drawSecret(c, w, h, lit, ph); } catch (Throwable ignored) {} return true; }
        try { if (Nv134.draw(c, w, h, t, lit, ph)) return true; } catch (Throwable e134) { Log.w(NvCtx.TAG, "134 flame", e134); }   // 1.22 vc33: Nova's flame video
        try {
            if (c == null || t == null || w <= 0 || h <= 0) return false;
            try { if (Nv112Flame.draw(c, w, h, t, lit)) return true; } catch (Throwable e112) { Log.w(NvCtx.TAG, "112 flame", e112); }
            int idx = t.index;
            if (idx < 0) idx = 0;
            if (idx > 9) idx = 9;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            float s = Math.min(w, h / 1.1f);           // unit size
            float cx = w / 2f, base = h * 0.92f;
            if (!lit) ph = 0.15f;                      // locked: calm
            switch (idx) {
                case 0: padam(c, p, cx, base, s, lit, ph); break;
                case 1: percikan(c, p, cx, base, s, lit, ph); break;
                case 2: menyala(c, p, cx, base, s, lit, ph); break;
                case 3: membara(c, p, cx, base, s, lit, ph); break;
                case 4: berkobar(c, p, cx, base, s, lit, ph); break;
                case 5: inferno(c, p, cx, base, s, lit, ph); break;
                case 6: apiBiru(c, p, cx, base, s, lit, ph); break;
                case 7: plasma(c, p, cx, base, s, lit, ph); break;
                case 8: legenda(c, p, cx, base, s, lit, ph); break;
                default: abadi(c, p, cx, base, s, lit, ph); break;
            }
            return true;
        } catch (Throwable e) {
            Log.w(NvCtx.TAG, "110 flame", e);
            return false;
        }
    }

    // ------------------------------------------------------------------ helpers
    static int g(int col, boolean lit) {
        if (lit) return col;
        int a = (col >>> 24) & 255, r = (col >> 16) & 255, gg = (col >> 8) & 255, b = col & 255;
        int l = (int) (r * 0.3f + gg * 0.59f + b * 0.11f);
        l = 70 + l * 110 / 255;
        return (a << 24) | (l << 16) | (l << 8) | l;
    }

    static int a(int col, float f) {
        int al = Math.max(0, Math.min(255, (int) (((col >>> 24) & 255) * f)));
        return (col & 0x00ffffff) | (al << 24);
    }

    static float sn(float x) { return (float) Math.sin(x); }

    /** Teardrop flame: base centre (x,y), height hgt, half width hw, tip sway. */
    static Path drop(float x, float y, float hgt, float hw, float sway) {
        Path q = new Path();
        float tx = x + sway, ty = y - hgt;
        q.moveTo(tx, ty);
        q.cubicTo(tx + hw * 0.25f, y - hgt * 0.62f, x + hw * 1.15f, y - hgt * 0.42f, x + hw, y - hgt * 0.18f);
        q.cubicTo(x + hw * 0.9f, y + hgt * 0.02f, x + hw * 0.4f, y + hgt * 0.06f, x, y + hgt * 0.06f);
        q.cubicTo(x - hw * 0.4f, y + hgt * 0.06f, x - hw * 0.9f, y + hgt * 0.02f, x - hw, y - hgt * 0.18f);
        q.cubicTo(x - hw * 1.15f, y - hgt * 0.42f, tx - hw * 0.25f, y - hgt * 0.62f, tx, ty);
        q.close();
        return q;
    }

    static void glow(Canvas c, Paint p, float x, float y, float r, int col, boolean lit) {
        if (r <= 0) return;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(x, y, r, new int[]{a(g(col, lit), lit ? 0.55f : 0.25f), a(g(col, lit), 0f)}, null, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        p.setShader(null);
    }

    static void fillGrad(Canvas c, Paint p, Path q, float top, float bot, int c1, int c2, int c3, boolean lit) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, top, 0, bot, new int[]{g(c1, lit), g(c2, lit), g(c3, lit)}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(q, p);
        p.setShader(null);
    }

    static void star4(Canvas c, Paint p, float x, float y, float r, int col) {
        Path q = new Path();
        q.moveTo(x, y - r); q.quadTo(x, y, x + r, y); q.quadTo(x, y, x, y + r); q.quadTo(x, y, x - r, y); q.quadTo(x, y, x, y - r); q.close();
        p.setStyle(Paint.Style.FILL); p.setShader(null); p.setColor(col);
        c.drawPath(q, p);
    }

    // ------------------------------------------------------------------ 0 Padam: smoking wick
    static void padam(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        // wick
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(s * 0.05f); p.setColor(g(0xFF3A2F2A, lit));
        Path w = new Path();
        w.moveTo(cx, base); w.quadTo(cx - s * 0.02f, base - s * 0.12f, cx + s * 0.04f, base - s * 0.2f);
        c.drawPath(w, p);
        // dying ember at the tip
        float pulse = 0.5f + 0.5f * sn(ph * TAU);
        glow(c, p, cx + s * 0.04f, base - s * 0.2f, s * (0.08f + 0.04f * pulse), 0xFFFF6A2A, lit);
        p.setStyle(Paint.Style.FILL); p.setColor(g(a(0xFFFF7A3A, 0.6f + 0.4f * pulse), lit));
        c.drawCircle(cx + s * 0.04f, base - s * 0.2f, s * 0.025f, p);
        // smoke curls rising
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.035f);
        for (int k = 0; k < 3; k++) {
            float t = (ph + k / 3f) % 1f;
            float y0 = base - s * 0.24f - t * s * 0.55f;
            p.setColor(a(g(0xFFB8B4B0, lit), (1f - t) * 0.75f));
            Path sm = new Path();
            float x0 = cx + s * 0.04f;
            sm.moveTo(x0, y0);
            sm.cubicTo(x0 + s * 0.12f, y0 - s * 0.06f, x0 - s * 0.12f, y0 - s * 0.14f, x0 + s * 0.05f * sn(t * TAU + k), y0 - s * 0.22f);
            c.drawPath(sm, p);
        }
    }

    // ------------------------------------------------------------------ 1 Percikan: sparks
    static void percikan(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        float cy = base - s * 0.38f;
        glow(c, p, cx, cy, s * 0.32f, 0xFFFF9A3C, lit);
        for (int k = 0; k < 9; k++) {
            float ang = k * TAU / 9f + 0.3f;
            float t = (ph * 1.3f + k * 0.37f) % 1f;
            float d = s * (0.06f + 0.36f * t);
            float x = cx + (float) Math.cos(ang) * d, y = cy + (float) Math.sin(ang) * d - t * s * 0.08f;
            float r = s * 0.055f * (1f - t * 0.8f);
            star4(c, p, x, y, r, a(g(k % 2 == 0 ? 0xFFFFD54A : 0xFFFF8A2A, lit), 1f - t * 0.7f));
        }
        star4(c, p, cx, cy, s * (0.11f + 0.02f * sn(ph * TAU * 2)), g(0xFFFFF1B8, lit));
    }

    // ------------------------------------------------------------------ 2 Menyala: candle
    static void menyala(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        float bw = s * 0.26f, top = base - s * 0.42f;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(cx - bw / 2, 0, cx + bw / 2, 0, new int[]{g(0xFFE9DCC8, lit), g(0xFFFFF8EC, lit), g(0xFFD8C6AC, lit)}, null, Shader.TileMode.CLAMP));
        c.drawRoundRect(cx - bw / 2, top, cx + bw / 2, base, s * 0.04f, s * 0.04f, p);
        p.setShader(null);
        // drip
        p.setColor(g(0xFFF4EADB, lit));
        c.drawRoundRect(cx + bw * 0.12f, top, cx + bw * 0.3f, top + s * 0.12f, s * 0.04f, s * 0.04f, p);
        // wick
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.02f); p.setColor(g(0xFF2E2622, lit));
        c.drawLine(cx, top, cx, top - s * 0.05f, p);
        float sway = s * 0.03f * sn(ph * TAU);
        float fy = top - s * 0.04f, fh = s * (0.42f + 0.03f * sn(ph * TAU * 2));
        glow(c, p, cx, fy - fh * 0.4f, s * 0.36f, 0xFFFFB347, lit);
        Path q = drop(cx, fy, fh, s * 0.1f, sway);
        fillGrad(c, p, q, fy - fh, fy, 0xFFFFF4C2, 0xFFFFB43A, 0xFFFF6A1A, lit);
        Path core = drop(cx, fy, fh * 0.45f, s * 0.045f, sway * 0.5f);
        p.setStyle(Paint.Style.FILL); p.setColor(g(0xCC4AA3FF, lit));
        c.drawPath(core, p);
    }

    // ------------------------------------------------------------------ 3 Membara: cracked ember
    static void membara(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        float cy = base - s * 0.24f;
        float pulse = 0.55f + 0.45f * sn(ph * TAU);
        glow(c, p, cx, cy, s * (0.45f + 0.05f * pulse), 0xFFFF3A1A, lit);
        Path rock = new Path();
        float[] rr = {0.36f, 0.3f, 0.38f, 0.33f, 0.4f, 0.31f, 0.35f, 0.29f};
        for (int i = 0; i < rr.length; i++) {
            float ang = i * TAU / rr.length;
            float x = cx + (float) Math.cos(ang) * s * rr[i], y = cy + (float) Math.sin(ang) * s * rr[i] * 0.72f;
            if (i == 0) rock.moveTo(x, y); else rock.lineTo(x, y);
        }
        rock.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, cy - s * 0.08f, s * 0.42f, new int[]{g(0xFF5A2A20, lit), g(0xFF241614, lit)}, null, Shader.TileMode.CLAMP));
        c.drawPath(rock, p);
        p.setShader(null);
        // glowing cracks
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
        float[][] cr = {{-0.22f, -0.05f, -0.06f, 0.02f, 0.04f, -0.1f, 0.2f, -0.04f}, {-0.1f, 0.15f, 0.0f, 0.03f, 0.12f, 0.12f}, {0.04f, -0.1f, 0.06f, -0.2f}};
        for (float[] l : cr) {
            Path q = new Path();
            q.moveTo(cx + l[0] * s, cy + l[1] * s);
            for (int i = 2; i < l.length; i += 2) q.lineTo(cx + l[i] * s, cy + l[i + 1] * s);
            p.setStrokeWidth(s * 0.06f); p.setColor(a(g(0xFFFF5A1A, lit), 0.35f * pulse));
            c.drawPath(q, p);
            p.setStrokeWidth(s * 0.022f); p.setColor(a(g(0xFFFFC04A, lit), 0.55f + 0.45f * pulse));
            c.drawPath(q, p);
        }
        // small flicker on top
        float fh = s * (0.2f + 0.05f * sn(ph * TAU * 2));
        Path f = drop(cx + s * 0.02f, cy - s * 0.2f, fh, s * 0.06f, s * 0.02f * sn(ph * TAU));
        fillGrad(c, p, f, cy - s * 0.2f - fh, cy - s * 0.2f, 0xFFFFE08A, 0xFFFF7A2A, 0xFFE0301A, lit);
    }

    // ------------------------------------------------------------------ 4 Berkobar: twin flames
    static void berkobar(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        glow(c, p, cx, base - s * 0.4f, s * 0.55f, 0xFFFF6A1A, lit);
        float h1 = s * (0.78f + 0.05f * sn(ph * TAU)), h2 = s * (0.66f + 0.05f * sn(ph * TAU + 2f));
        Path l = drop(cx - s * 0.14f, base, h2, s * 0.17f, -s * 0.06f + s * 0.03f * sn(ph * TAU + 1f));
        Path r = drop(cx + s * 0.14f, base, h1, s * 0.18f, s * 0.05f + s * 0.03f * sn(ph * TAU));
        fillGrad(c, p, l, base - h2, base, 0xFFFFD06A, 0xFFFF7A22, 0xFFD8261A, lit);
        fillGrad(c, p, r, base - h1, base, 0xFFFFE38A, 0xFFFF8A2A, 0xFFE0301A, lit);
        Path il = drop(cx - s * 0.12f, base, h2 * 0.5f, s * 0.07f, 0);
        Path ir = drop(cx + s * 0.13f, base, h1 * 0.5f, s * 0.08f, 0);
        p.setStyle(Paint.Style.FILL); p.setColor(g(0xEEFFF3C4, lit));
        c.drawPath(il, p); c.drawPath(ir, p);
    }

    // ------------------------------------------------------------------ 5 Inferno: flame + smoke ring
    static void inferno(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        float rot = ph * 360f;
        float ry = base - s * 0.42f;
        // back half of the smoke ring
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.07f);
        p.setColor(a(g(0xFF6E6460, lit), 0.55f));
        c.drawArc(cx - s * 0.5f, ry - s * 0.13f, cx + s * 0.5f, ry + s * 0.13f, 180f, 180f, false, p);
        glow(c, p, cx, base - s * 0.45f, s * 0.6f, 0xFFFF3A0A, lit);
        float hgt = s * (0.95f + 0.05f * sn(ph * TAU * 2));
        Path q = drop(cx, base, hgt, s * 0.3f, s * 0.05f * sn(ph * TAU));
        fillGrad(c, p, q, base - hgt, base, 0xFFFFE07A, 0xFFFF5A12, 0xFFB0100A, lit);
        Path q2 = drop(cx, base, hgt * 0.6f, s * 0.16f, s * 0.03f * sn(ph * TAU + 1f));
        fillGrad(c, p, q2, base - hgt * 0.6f, base, 0xFFFFFBE0, 0xFFFFC23A, 0xFFFF6A1A, lit);
        // front half of the ring with drifting puffs
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.08f);
        p.setColor(a(g(0xFF8C827C, lit), 0.8f));
        c.drawArc(cx - s * 0.5f, ry - s * 0.13f, cx + s * 0.5f, ry + s * 0.13f, 0f, 180f, false, p);
        p.setStyle(Paint.Style.FILL);
        for (int k = 0; k < 5; k++) {
            float ang = (float) Math.toRadians(rot + k * 72f);
            float x = cx + (float) Math.cos(ang) * s * 0.5f, y = ry + (float) Math.sin(ang) * s * 0.13f;
            boolean front = Math.sin(ang) > 0;
            p.setColor(a(g(0xFF9A908A, lit), front ? 0.85f : 0.4f));
            c.drawCircle(x, y, s * 0.06f, p);
        }
    }

    // ------------------------------------------------------------------ 6 Api Biru: crystal blue flame
    static void apiBiru(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        glow(c, p, cx, base - s * 0.45f, s * 0.58f, 0xFF2AA8FF, lit);
        float hgt = s * (0.92f + 0.03f * sn(ph * TAU));
        float sw = s * 0.04f * sn(ph * TAU);
        float[][] pts = {{0f + sw / s, -1f}, {0.2f, -0.62f}, {0.3f, -0.3f}, {0.22f, -0.04f}, {0f, 0.04f}, {-0.22f, -0.04f}, {-0.3f, -0.3f}, {-0.18f, -0.6f}};
        float[] xs = new float[pts.length], ys = new float[pts.length];
        for (int i = 0; i < pts.length; i++) { xs[i] = cx + pts[i][0] * s; ys[i] = base + pts[i][1] * hgt; }
        float mx = cx + sw * 0.4f, my = base - hgt * 0.42f;
        int[] facet = {0xFFBFF3FF, 0xFF6FD3FF, 0xFF2A8CFF, 0xFF1A5FE0, 0xFF3AA0FF, 0xFF7FE0FF, 0xFFA8ECFF, 0xFF4DB8FF};
        for (int i = 0; i < pts.length; i++) {
            int j = (i + 1) % pts.length;
            Path f = new Path();
            f.moveTo(mx, my); f.lineTo(xs[i], ys[i]); f.lineTo(xs[j], ys[j]); f.close();
            float tw = 0.85f + 0.15f * sn(ph * TAU * 2 + i);
            p.setStyle(Paint.Style.FILL); p.setColor(a(g(facet[i], lit), tw));
            c.drawPath(f, p);
        }
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.012f); p.setColor(a(g(0xFFFFFFFF, lit), 0.7f));
        Path out = new Path();
        out.moveTo(xs[0], ys[0]); for (int i = 1; i < pts.length; i++) out.lineTo(xs[i], ys[i]); out.close();
        c.drawPath(out, p);
        star4(c, p, cx + s * 0.28f, base - hgt * 0.85f, s * (0.05f + 0.03f * sn(ph * TAU * 2)), a(g(0xFFFFFFFF, lit), 0.9f));
    }

    // ------------------------------------------------------------------ 7 Plasma: purple electric flame
    static void plasma(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        glow(c, p, cx, base - s * 0.45f, s * 0.62f, 0xFFA040FF, lit);
        float hgt = s * (0.95f + 0.06f * sn(ph * TAU * 3));
        Path q = drop(cx, base, hgt, s * 0.28f, s * 0.06f * sn(ph * TAU * 2));
        fillGrad(c, p, q, base - hgt, base, 0xFFF4D8FF, 0xFFB050FF, 0xFF5A12C8, lit);
        Path q2 = drop(cx, base, hgt * 0.55f, s * 0.13f, 0);
        p.setStyle(Paint.Style.FILL); p.setColor(g(0xEEFFFFFF, lit)); c.drawPath(q2, p);
        // lightning bolts (re-shaped every ~1/6 cycle)
        int seed = (int) (ph * 6f);
        java.util.Random r = new java.util.Random(seed * 31 + 7);
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
        for (int k = 0; k < 3; k++) {
            float ang = (float) (-Math.PI / 2 + (k - 1) * 1.1f + (r.nextFloat() - 0.5f) * 0.4f);
            Path b = new Path();
            float x = cx + (float) Math.cos(ang) * s * 0.2f, y = base - s * 0.45f + (float) Math.sin(ang) * s * 0.2f;
            b.moveTo(x, y);
            for (int i = 0; i < 4; i++) {
                x += (float) Math.cos(ang) * s * 0.1f + (r.nextFloat() - 0.5f) * s * 0.12f;
                y += (float) Math.sin(ang) * s * 0.1f + (r.nextFloat() - 0.5f) * s * 0.12f;
                b.lineTo(x, y);
            }
            p.setStrokeWidth(s * 0.05f); p.setColor(a(g(0xFFB46CFF, lit), 0.4f)); c.drawPath(b, p);
            p.setStrokeWidth(s * 0.018f); p.setColor(g(0xFFF6EAFF, lit)); c.drawPath(b, p);
        }
    }

    // ------------------------------------------------------------------ 8 Legenda: golden crowned flame
    static void legenda(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        glow(c, p, cx, base - s * 0.5f, s * 0.62f, 0xFFFFC02A, lit);
        float hgt = s * (0.72f + 0.04f * sn(ph * TAU * 2));
        float fb = base - s * 0.26f;
        Path q = drop(cx, fb, hgt, s * 0.22f, s * 0.04f * sn(ph * TAU));
        fillGrad(c, p, q, fb - hgt, fb, 0xFFFFFBE0, 0xFFFFC53A, 0xFFD88A10, lit);
        Path q2 = drop(cx, fb, hgt * 0.5f, s * 0.1f, 0);
        p.setStyle(Paint.Style.FILL); p.setColor(g(0xEEFFFFFF, lit)); c.drawPath(q2, p);
        // crown holding the flame
        Path cr = new Path();
        float cw = s * 0.34f, ct = base - s * 0.34f;
        cr.moveTo(cx - cw, base);
        cr.lineTo(cx - cw, ct + s * 0.04f);
        cr.lineTo(cx - cw * 0.5f, ct + s * 0.13f);
        cr.lineTo(cx, ct - s * 0.02f);
        cr.lineTo(cx + cw * 0.5f, ct + s * 0.13f);
        cr.lineTo(cx + cw, ct + s * 0.04f);
        cr.lineTo(cx + cw, base);
        cr.close();
        p.setShader(new LinearGradient(0, ct, 0, base, new int[]{g(0xFFFFE680, lit), g(0xFFE0A21A, lit), g(0xFF9A6408, lit)}, null, Shader.TileMode.CLAMP));
        c.drawPath(cr, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.015f); p.setColor(g(0xFF7A4A04, lit)); c.drawPath(cr, p);
        p.setStyle(Paint.Style.FILL);
        float[] jx = {-cw, 0f, cw};
        float[] jy = {ct + s * 0.04f, ct - s * 0.02f, ct + s * 0.04f};
        for (int i = 0; i < 3; i++) { p.setColor(g(i == 1 ? 0xFFE8304A : 0xFF2A9CFF, lit)); c.drawCircle(cx + jx[i], jy[i], s * 0.035f, p); }
        p.setColor(g(0xFFFFF4C0, lit));
        c.drawRect(cx - cw, base - s * 0.07f, cx + cw, base - s * 0.04f, p);
        star4(c, p, cx - s * 0.3f, base - s * 0.85f, s * (0.04f + 0.03f * Math.max(0f, sn(ph * TAU))), a(g(0xFFFFF0A0, lit), 0.9f));
        star4(c, p, cx + s * 0.32f, base - s * 0.62f, s * (0.03f + 0.03f * Math.max(0f, sn(ph * TAU + 2f))), a(g(0xFFFFF0A0, lit), 0.9f));
    }

    // ------------------------------------------------------------------ 9 Abadi: cosmic phoenix flame
    static void abadi(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        glow(c, p, cx, base - s * 0.5f, s * 0.7f, 0xFFB040FF, lit);
        glow(c, p, cx, base - s * 0.35f, s * 0.45f, 0xFFFF7A2A, lit);
        float flap = sn(ph * TAU) * 0.08f;
        // wings
        for (int side = -1; side <= 1; side += 2) {
            Path wing = new Path();
            float wx = cx + side * s * 0.06f, wy = base - s * 0.42f;
            wing.moveTo(wx, wy);
            wing.cubicTo(wx + side * s * 0.25f, wy - s * (0.42f + flap), wx + side * s * 0.5f, wy - s * (0.38f + flap), wx + side * s * 0.56f, wy - s * (0.62f + flap));
            wing.cubicTo(wx + side * s * 0.5f, wy - s * (0.2f + flap * 0.5f), wx + side * s * 0.36f, wy - s * 0.06f, wx + side * s * 0.46f, wy + s * 0.05f);
            wing.cubicTo(wx + side * s * 0.3f, wy + s * 0.02f, wx + side * s * 0.16f, wy + s * 0.08f, wx, wy + s * 0.12f);
            wing.close();
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(wx, wy, wx + side * s * 0.56f, wy - s * 0.6f,
                    new int[]{g(0xFFFF8A2A, lit), g(0xFFFF3A8A, lit), g(0xFF7A4AFF, lit), g(0xFF3ADCFF, lit)}, null, Shader.TileMode.CLAMP));
            c.drawPath(wing, p);
            p.setShader(null);
            // feather lines
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.012f); p.setColor(a(g(0xFFFFFFFF, lit), 0.5f));
            for (int k = 1; k <= 3; k++) {
                float f = k / 4f;
                c.drawLine(wx + side * s * 0.08f * f, wy, wx + side * s * (0.2f + 0.32f * f), wy - s * (0.12f + 0.4f * f + flap), p);
            }
        }
        // body flame + tail
        float hgt = s * (0.86f + 0.05f * sn(ph * TAU * 2));
        Path q = drop(cx, base, hgt, s * 0.17f, s * 0.04f * sn(ph * TAU));
        fillGrad(c, p, q, base - hgt, base, 0xFFFFFFFF, 0xFFFFB03A, 0xFFE02A6A, lit);
        Path head = drop(cx, base - hgt * 0.55f, hgt * 0.42f, s * 0.07f, s * 0.03f);
        p.setStyle(Paint.Style.FILL); p.setColor(g(0xEEFFF6D8, lit)); c.drawPath(head, p);
        // stars
        for (int k = 0; k < 6; k++) {
            float t = (ph + k / 6f) % 1f;
            float x = cx + s * 0.62f * sn(k * 2.3f), y = base - s * (0.15f + 0.8f * ((k * 0.37f) % 1f));
            star4(c, p, x, y, s * 0.04f * (0.3f + 0.7f * sn(t * (float) Math.PI)), a(g(k % 2 == 0 ? 0xFFFFFFFF : 0xFF9AF0FF, lit), 0.9f));
        }
    }
}
