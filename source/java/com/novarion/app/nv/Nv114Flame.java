package com.novarion.app.nv;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * NovarioN 1.14 item 7: livelier first three Runtutan flames (6 s loop, same clock as Nv112Flame).
 *  0 Sumbu Berasap = curling smoke ribbons + blinking ember tip on a charred wick
 *  1 Kilau Percik  = sparks bursting out with light trails, falling and fading, three bursts per loop
 *  2 Nyala Lilin   = gently swaying candle flame with a pulsing warm halo and a melting, dripping candle
 * ph runs 0..1 over the loop; every motion uses whole multiples of the loop so it repeats seamlessly.
 */
final class Nv114Flame {
    private Nv114Flame() {}

    static final float TAU = Nv110Flame.TAU;

    static int g(int c, boolean lit) { return Nv110Flame.g(c, lit); }
    static int a(int c, float f) { return Nv110Flame.a(c, f); }
    static float sn(float x) { return (float) Math.sin(x); }
    static float cs(float x) { return (float) Math.cos(x); }
    static float clamp(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    // ------------------------------------------------------------------ 0 Sumbu Berasap
    static void sumbu(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        p.setShader(null);
        // charred little stump
        float sw = s * 0.2f, st = base - s * 0.1f;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, st, 0, base, g(0xFF4A3C34, lit), g(0xFF241C18, lit), Shader.TileMode.CLAMP));
        c.drawRoundRect(cx - sw / 2, st, cx + sw / 2, base, s * 0.04f, s * 0.04f, p);
        p.setShader(null);
        p.setColor(g(0xFF2A211C, lit));
        c.drawOval(cx - sw / 2, st - s * 0.02f, cx + sw / 2, st + s * 0.025f, p);
        // wick
        float tx = cx + s * 0.035f, ty = st - s * 0.15f;
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(s * 0.035f); p.setColor(g(0xFF1E1714, lit));
        Path w = new Path();
        w.moveTo(cx, st); w.quadTo(cx - s * 0.025f, st - s * 0.08f, tx, ty);
        c.drawPath(w, p);
        // ember tip: irregular blink (sum of sines, whole loop multiples) + brief flare twice per loop
        float bl = 0.55f + 0.25f * sn(ph * TAU * 5) + 0.2f * sn(ph * TAU * 13 + 1.3f);
        float fl = (float) Math.pow(Math.max(0, sn(ph * TAU * 2 + 0.4f)), 12);
        float e = clamp(bl + fl * 0.6f);
        Nv110Flame.glow(c, p, tx, ty, s * (0.07f + 0.07f * e), 0xFFFF5A1E, lit);
        p.setStyle(Paint.Style.FILL);
        p.setColor(g(a(0xFFFF6A2A, 0.45f + 0.55f * e), lit));
        c.drawCircle(tx, ty, s * (0.022f + 0.008f * e), p);
        p.setColor(g(a(0xFFFFE2A0, e * e), lit));
        c.drawCircle(tx, ty, s * 0.011f, p);
        // a tiny ember falls during the flare
        float ft = (ph * 2f) % 1f;
        if (lit && ft < 0.35f) {
            float k = ft / 0.35f;
            p.setColor(a(0xFFFF8A3A, 1f - k));
            c.drawCircle(tx + s * 0.03f * k, ty + s * 0.16f * k * k, s * 0.009f, p);
        }
        // curling smoke ribbons
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
        for (int k = 0; k < 5; k++) {
            float t = (ph * 2f + k / 5f) % 1f;          // rises twice per loop, 5 staggered ribbons
            float x0 = tx, y0 = ty - s * 0.02f;
            float len = s * (0.2f + 0.42f * t);
            Path sm = new Path();
            sm.moveTo(x0, y0);
            int n = 14;
            for (int i = 1; i <= n; i++) {
                float u = i / (float) n;
                float amp = s * (0.015f + 0.11f * u * (0.4f + t));
                float x = x0 + amp * sn(u * 5.2f + t * TAU + k * 1.7f) + s * 0.05f * u * sn(ph * TAU + k);
                float y = y0 - len * u;
                sm.lineTo(x, y);
            }
            float alpha = (1f - t) * (t < 0.12f ? t / 0.12f : 1f);
            p.setStrokeWidth(s * (0.05f + 0.06f * t));
            p.setColor(a(g(0xFF8E8A88, lit), 0.18f * alpha));
            c.drawPath(sm, p);
            p.setStrokeWidth(s * (0.02f + 0.025f * t));
            p.setColor(a(g(0xFFD2CECB, lit), 0.55f * alpha));
            c.drawPath(sm, p);
        }
    }

    // ------------------------------------------------------------------ 1 Kilau Percik
    static void percik(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        float cy = base - s * 0.42f;
        p.setShader(null);
        float bt = (ph * 3f) % 1f;                     // three bursts per loop
        int burst = (int) (ph * 3f) % 3;
        float flash = (float) Math.pow(1f - Math.min(1f, bt * 4f), 2);
        Nv110Flame.glow(c, p, cx, cy, s * (0.24f + 0.16f * flash), 0xFFFF9A3C, lit);
        int n = 14;
        for (int k = 0; k < n; k++) {
            float ang = k * TAU / n + burst * 0.7f + ((k * 53) % 7) * 0.05f;
            float sp = s * (0.30f + 0.14f * ((k * 29 + burst * 11) % 5) / 4f);
            // position along a ballistic arc (slows down, gravity pulls), sampled for the trail
            float x = 0, y = 0, px = 0, py = 0;
            int trail = 6;
            float life = 1f - bt;
            if (life <= 0.02f) continue;
            float prevX = Float.NaN, prevY = 0;
            for (int i = trail; i >= 0; i--) {
                float tt = Math.max(0f, bt - i * 0.028f);
                float d = sp * (1f - (float) Math.exp(-3.2f * tt));
                px = cx + cs(ang) * d;
                py = cy + sn(ang) * d * 0.85f + s * 0.34f * tt * tt;
                if (!Float.isNaN(prevX)) {
                    float fa = (1f - i / (float) (trail + 1)) * life;
                    p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
                    p.setStrokeWidth(s * 0.022f * (1f - i / (float) (trail + 2)));
                    p.setColor(a(g(k % 3 == 0 ? 0xFFFFE27A : (k % 3 == 1 ? 0xFFFF9A2E : 0xFFFF6A1E), lit), fa * 0.9f));
                    c.drawLine(prevX, prevY, px, py, p);
                }
                prevX = px; prevY = py;
            }
            x = px; y = py;
            float r = s * 0.045f * (0.35f + 0.65f * life);
            Nv110Flame.star4(c, p, x, y, r, a(g(0xFFFFF4C8, lit), life));
        }
        // twinkles hanging in the air
        for (int k = 0; k < 5; k++) {
            float t = (ph * 2f + k * 0.37f) % 1f;
            float tw = sn(t * TAU); if (tw <= 0) continue;
            float ang = k * 2.4f + 0.5f;
            Nv110Flame.star4(c, p, cx + cs(ang) * s * 0.36f, cy + sn(ang) * s * 0.3f, s * 0.03f * tw, a(g(0xFFFFD27A, lit), tw * 0.8f));
        }
        // hot core: pulses, flares on every burst
        float core = s * (0.09f + 0.02f * sn(ph * TAU * 6) + 0.05f * flash);
        Nv110Flame.star4(c, p, cx, cy, core * 1.5f, a(g(0xFFFFB347, lit), 0.6f));
        Nv110Flame.star4(c, p, cx, cy, core, g(0xFFFFF6D8, lit));
    }

    // ------------------------------------------------------------------ 2 Nyala Lilin
    static void lilin(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        float bw = s * 0.28f, top = base - s * 0.4f;
        p.setShader(null);
        // pulsing warm halo behind everything
        float halo = 0.5f + 0.5f * sn(ph * TAU * 2);
        float fy = top - s * 0.035f;
        p.setStyle(Paint.Style.FILL);
        if (lit) {
            p.setShader(new RadialGradient(cx, fy - s * 0.16f, s * (0.42f + 0.05f * halo),
                    new int[]{a(0xFFFFC870, 0.42f + 0.12f * halo), a(0xFFFF9A3C, 0.14f), 0x00FF9A3C}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, fy - s * 0.16f, s * (0.42f + 0.05f * halo), p);
            p.setShader(null);
        }
        // candle body
        p.setShader(new LinearGradient(cx - bw / 2, 0, cx + bw / 2, 0,
                new int[]{g(0xFFE6D6BE, lit), g(0xFFFFF9EE, lit), g(0xFFF2E6D2, lit), g(0xFFCDB898, lit)}, new float[]{0f, 0.35f, 0.7f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(cx - bw / 2, top, cx + bw / 2, base, s * 0.03f, s * 0.03f, p);
        p.setShader(null);
        // melted pool rim (uneven top) lit by the flame
        Path rim = new Path();
        rim.moveTo(cx - bw / 2, top + s * 0.012f);
        rim.cubicTo(cx - bw * 0.25f, top - s * 0.025f, cx + bw * 0.2f, top + s * 0.03f, cx + bw / 2, top);
        rim.lineTo(cx + bw / 2, top + s * 0.035f);
        rim.cubicTo(cx + bw * 0.2f, top + s * 0.06f, cx - bw * 0.25f, top + s * 0.01f, cx - bw / 2, top + s * 0.045f);
        rim.close();
        p.setColor(g(a(0xFFFFE9C4, 0.95f), lit));
        c.drawPath(rim, p);
        // two drips that slowly grow and slide down (each once per loop, offset)
        for (int k = 0; k < 2; k++) {
            float t = (ph + k * 0.5f) % 1f;
            float dx = k == 0 ? cx + bw * 0.28f : cx - bw * 0.3f;
            float grow = Math.min(1f, t * 1.6f);
            float slide = Math.max(0f, t - 0.6f) / 0.4f;
            float dl = s * (0.04f + 0.12f * grow);
            float dw = s * 0.035f;
            float y0 = top + s * 0.01f + s * 0.12f * slide;
            float al = 1f - slide;
            p.setColor(g(a(0xFFFBF1E0, 0.95f * al + 0.05f), lit));
            c.drawRoundRect(dx - dw / 2, y0, dx + dw / 2, y0 + dl, dw / 2, dw / 2, p);
            c.drawCircle(dx, y0 + dl, dw * 0.62f, p);
        }
        // wick
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(s * 0.018f); p.setColor(g(0xFF2A221E, lit));
        float sway = s * (0.028f * sn(ph * TAU) + 0.012f * sn(ph * TAU * 3 + 0.8f));
        c.drawLine(cx, top + s * 0.01f, cx + sway * 0.2f, fy, p);
        p.setStyle(Paint.Style.FILL);
        // flame: gentle sway + flicker in height
        float fh = s * (0.4f + 0.025f * sn(ph * TAU * 4) + 0.015f * sn(ph * TAU * 11 + 2f));
        Nv110Flame.glow(c, p, cx + sway, fy - fh * 0.45f, s * (0.24f + 0.03f * halo), 0xFFFFB347, lit);
        Path outer = Nv110Flame.drop(cx, fy, fh, s * 0.105f, sway);
        Nv110Flame.fillGrad(c, p, outer, fy - fh, fy, 0xFFFFF3C0, 0xFFFFAE34, 0xFFFF6A1A, lit);
        Path mid = Nv110Flame.drop(cx, fy, fh * 0.66f, s * 0.07f, sway * 0.7f);
        Nv110Flame.fillGrad(c, p, mid, fy - fh * 0.66f, fy, 0xFFFFFFFF, 0xFFFFE08A, 0xFFFFB347, lit);
        // blue base
        p.setShader(null);
        p.setColor(g(a(0xFF4AA3FF, 0.75f), lit));
        c.drawOval(cx - s * 0.035f, fy - s * 0.05f, cx + s * 0.035f, fy + s * 0.01f, p);
        // rising heat sparkles
        for (int k = 0; k < 3; k++) {
            float t = (ph * 2f + k / 3f) % 1f;
            float y = fy - fh - s * 0.25f * t;
            float x = cx + sway + s * 0.05f * sn(t * TAU + k * 2f);
            Nv110Flame.star4(c, p, x, y, s * 0.02f * (1f - t), a(g(0xFFFFE6A8, lit), (1f - t) * 0.85f));
        }
    }
}
