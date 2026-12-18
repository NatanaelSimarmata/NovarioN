package com.novarion.app.nv;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import com.metrolist.music.utils.StreakTier;

/**
 * NovarioN 1.12 item 11 (Nova 16:53, video tasks/tugas112-11-api-streak.mp4): "Gaya api" redesign.
 *  3 Membara = orange flame + ripple rings, 4 Berkobar = orange flame + orbiting ring with glowing dots,
 *  5 Inferno = purple flame + small lightning sparks, 6 Api Biru = blue ice-crystal cluster,
 *  7 Plasma = violet flame + circling electric arcs + pulsing bright core (clearly different from Inferno),
 *  8 Legenda = golden flame on a crown with light rays, 9 Abadi = rainbow/white phoenix wings.
 *  0-2 (not in the video) keep the polished smoking wick / sparks / candle, only slower.
 * Every loop is longer than 1.10: own clock, 6 s cycle (1.10 followed the caller's ~1-2 s phase).
 * Called from Nv110Flame.draw (the FlameArt.draw hook) so gallery, Home card and share poster all use it.
 */
final class Nv112Flame {
    private Nv112Flame() {}

    static final float TAU = Nv110Flame.TAU;
    static final long LOOP_MS = 6000L;

    static int g(int c, boolean lit) { return Nv110Flame.g(c, lit); }
    static int a(int c, float f) { return Nv110Flame.a(c, f); }
    static float sn(float x) { return (float) Math.sin(x); }
    static float cs(float x) { return (float) Math.cos(x); }

    static boolean draw(Canvas c, float w, float h, StreakTier t, boolean lit) {
        int idx = Math.max(0, Math.min(9, t.index));
        float ph = lit ? (SystemClock.uptimeMillis() % LOOP_MS) / (float) LOOP_MS : 0.15f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float s = Math.min(w, h / 1.1f);
        float cx = w / 2f, base = h * 0.92f;
        switch (idx) {
            case 0: Nv114Flame.sumbu(c, p, cx, base, s, lit, ph); break;
            case 1: Nv114Flame.percik(c, p, cx, base, s, lit, ph); break;
            case 2: Nv114Flame.lilin(c, p, cx, base, s, lit, ph); break;
            case 3: membara(c, p, cx, base, s, lit, ph); break;
            case 4: berkobar(c, p, cx, base, s, lit, ph); break;
            case 5: inferno(c, p, cx, base, s, lit, ph); break;
            case 6: apiBiru(c, p, cx, base, s, lit, ph); break;
            case 7: plasma(c, p, cx, base, s, lit, ph); break;
            case 8: legenda(c, p, cx, base, s, lit, ph); break;
            default: abadi(c, p, cx, base, s, lit, ph); break;
        }
        return true;
    }

    // ------------------------------------------------------------------ shared: layered cartoon flame
    /** Flame with two side tongues + main body + bright core. cols = outer, mid, inner, core. */
    static void flame(Canvas c, Paint p, float cx, float by, float hgt, float hw, float ph, int[] cols, boolean lit) {
        float sw = hw * 0.35f * sn(ph * TAU);
        float sw2 = hw * 0.3f * sn(ph * TAU * 2 + 1f);
        Nv110Flame.glow(c, p, cx, by - hgt * 0.42f, hgt * 0.85f, cols[1], lit);
        // side tongues
        Path l = Nv110Flame.drop(cx - hw * 0.55f, by - hgt * 0.06f, hgt * (0.58f + 0.05f * sn(ph * TAU * 3)), hw * 0.42f, -hw * 0.35f + sw2);
        Path r = Nv110Flame.drop(cx + hw * 0.55f, by - hgt * 0.06f, hgt * (0.62f + 0.05f * sn(ph * TAU * 3 + 2f)), hw * 0.42f, hw * 0.35f - sw2);
        Nv110Flame.fillGrad(c, p, l, by - hgt * 0.7f, by, cols[1], cols[0], cols[0], lit);
        Nv110Flame.fillGrad(c, p, r, by - hgt * 0.7f, by, cols[1], cols[0], cols[0], lit);
        Path m = Nv110Flame.drop(cx, by, hgt, hw, sw);
        Nv110Flame.fillGrad(c, p, m, by - hgt, by, cols[1], cols[0], a(cols[0], 0.95f), lit);
        Path mid = Nv110Flame.drop(cx, by - hgt * 0.02f, hgt * 0.72f, hw * 0.7f, sw * 0.7f);
        Nv110Flame.fillGrad(c, p, mid, by - hgt * 0.72f, by, cols[2], cols[1], cols[1], lit);
        Path core = Nv110Flame.drop(cx, by - hgt * 0.04f, hgt * 0.42f, hw * 0.42f, sw * 0.4f);
        Nv110Flame.fillGrad(c, p, core, by - hgt * 0.45f, by, cols[3], cols[3], cols[2], lit);
    }

    static void ellipseRing(Canvas c, Paint p, float cx, float cy, float rx, float ry, float sw, int col) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(sw);
        p.setColor(col);
        c.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, p);
    }

    static void dot(Canvas c, Paint p, float x, float y, float r, int col, boolean lit) {
        Nv110Flame.glow(c, p, x, y, r * 3.2f, col, lit);
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(g(0xFFFFFFFF, lit));
        c.drawCircle(x, y, r, p);
    }

    static void sparkles(Canvas c, Paint p, float cx, float cy, float s, float ph, int col, int n, boolean lit) {
        for (int k = 0; k < n; k++) {
            float t = (ph * 2f + k * 0.61f) % 1f;
            float ang = k * 2.39f;
            float d = s * (0.32f + 0.12f * ((k * 37) % 5) / 5f);
            float x = cx + cs(ang) * d, y = cy + sn(ang) * d * 0.9f;
            float tw = sn(t * TAU);
            if (tw <= 0) continue;
            Nv110Flame.star4(c, p, x, y, s * 0.035f * tw, a(g(col, lit), tw));
        }
    }

    // ------------------------------------------------------------------ 3 Membara: orange flame + ripple rings
    static final int[] ORANGE = {0xFFE8401A, 0xFFFF8A1E, 0xFFFFC23A, 0xFFFFF6D8};

    static void membara(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        float gy = base - s * 0.06f;
        for (int k = 0; k < 3; k++) {
            float t = (ph * 2f + k / 3f) % 1f;
            ellipseRing(c, p, cx, gy, s * (0.16f + 0.34f * t), s * (0.04f + 0.085f * t), s * 0.018f * (1f - t * 0.6f), a(g(0xFFFF9A3C, lit), (1f - t) * 0.85f));
        }
        flame(c, p, cx, gy, s * 0.74f, s * 0.2f, ph * 2f, ORANGE, lit);
        sparkles(c, p, cx, base - s * 0.45f, s, ph, 0xFFFFD27A, 4, lit);
    }

    // ------------------------------------------------------------------ 4 Berkobar: orange flame + orbiting ring with glowing dots
    static void berkobar(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        float ry = base - s * 0.2f, rx = s * 0.44f, rh = s * 0.1f;
        // back half of the ring
        p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.03f);
        p.setColor(a(g(0xFFFFE3C0, lit), 0.55f));
        c.drawArc(cx - rx, ry - rh, cx + rx, ry + rh, 180f, 180f, false, p);
        orbitDots(c, p, cx, ry, rx, rh, s, ph, lit, true);
        flame(c, p, cx, base - s * 0.08f, s * 0.82f, s * 0.22f, ph * 2f, ORANGE, lit);
        // front half
        p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.034f);
        p.setColor(a(g(0xFFFFF3E0, lit), 0.95f));
        c.drawArc(cx - rx, ry - rh, cx + rx, ry + rh, 0f, 180f, false, p);
        orbitDots(c, p, cx, ry, rx, rh, s, ph, lit, false);
        sparkles(c, p, cx, base - s * 0.5f, s, ph, 0xFFFFE0A0, 4, lit);
    }

    static void orbitDots(Canvas c, Paint p, float cx, float cy, float rx, float rh, float s, float ph, boolean lit, boolean back) {
        for (int k = 0; k < 3; k++) {
            float ang = ph * TAU + k * TAU / 3f;
            float sy = sn(ang);
            if ((sy < 0) != back) continue;
            dot(c, p, cx + cs(ang) * rx, cy + sy * rh, s * 0.032f, 0xFFFFE6B0, lit);
        }
    }

    // ------------------------------------------------------------------ 5 Inferno: purple flame + small lightning sparks
    static final int[] PURPLE = {0xFF6A1FD8, 0xFFA552FF, 0xFFD9A8FF, 0xFFFFFFFF};

    static void inferno(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        flame(c, p, cx, base - s * 0.05f, s * 0.86f, s * 0.24f, ph * 2f, PURPLE, lit);
        // small lightning sparks that flash briefly at a few spots
        for (int k = 0; k < 3; k++) {
            float t = (ph * 3f + k * 0.37f) % 1f;
            if (t > 0.22f) continue;
            float al = 1f - t / 0.22f;
            float ang = 2.2f + k * 1.9f;
            float x = cx + cs(ang) * s * 0.33f, y = base - s * 0.36f + sn(ang) * s * 0.22f;
            bolt(c, p, x, y, s * 0.13f, ang + 1.2f, a(g(0xFFE7CCFF, lit), al), s * 0.014f);
        }
        sparkles(c, p, cx, base - s * 0.45f, s, ph, 0xFFE2C4FF, 3, lit);
    }

    static void bolt(Canvas c, Paint p, float x, float y, float len, float ang, int col, float sw) {
        Path q = new Path();
        float dx = cs(ang), dy = sn(ang), nx = -dy, ny = dx;
        q.moveTo(x, y);
        q.lineTo(x + dx * len * 0.4f + nx * len * 0.18f, y + dy * len * 0.4f + ny * len * 0.18f);
        q.lineTo(x + dx * len * 0.55f - nx * len * 0.12f, y + dy * len * 0.55f - ny * len * 0.12f);
        q.lineTo(x + dx * len, y + dy * len);
        p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(sw * 2.6f); p.setColor(a(col, 0.35f)); c.drawPath(q, p);
        p.setStrokeWidth(sw); p.setColor(col); c.drawPath(q, p);
    }

    // ------------------------------------------------------------------ 6 Api Biru: blue ice crystal cluster
    static void apiBiru(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        float by = base - s * 0.08f;
        float pulse = 0.5f + 0.5f * sn(ph * TAU);
        Nv110Flame.glow(c, p, cx, by - s * 0.35f, s * (0.55f + 0.05f * pulse), 0xFF5CB8FF, lit);
        // shards: angle (deg from vertical), length, half width, x offset
        float[][] sh = {
                {-62, 0.36f, 0.06f, -0.05f}, {62, 0.36f, 0.06f, 0.05f},
                {-40, 0.5f, 0.075f, -0.04f}, {40, 0.52f, 0.075f, 0.04f},
                {-18, 0.64f, 0.085f, -0.02f}, {20, 0.62f, 0.085f, 0.02f},
                {0, 0.8f, 0.1f, 0f}};
        for (float[] d : sh) shard(c, p, cx + d[3] * s, by, (float) Math.toRadians(d[0]), d[1] * s, d[2] * s, lit, ph);
        // twinkles at shard tips + glints
        sparkles(c, p, cx, by - s * 0.4f, s, ph, 0xFFDDF2FF, 5, lit);
        float gl = (ph * 1.5f) % 1f;
        if (gl < 0.3f) Nv110Flame.star4(c, p, cx - s * 0.02f, by - s * (0.3f + gl), s * 0.05f * sn(gl / 0.3f * 3.14159f), a(g(0xFFFFFFFF, lit), 0.95f));
    }

    static void shard(Canvas c, Paint p, float x, float y, float ang, float len, float hw, boolean lit, float ph) {
        float dx = sn(ang), dy = -cs(ang), nx = -dy, ny = dx;
        float tx = x + dx * len, ty = y + dy * len;
        float mx = x + dx * len * 0.72f, my = y + dy * len * 0.72f;
        Path left = new Path();
        left.moveTo(x, y); left.lineTo(mx - nx * hw, my - ny * hw); left.lineTo(tx, ty); left.close();
        Path right = new Path();
        right.moveTo(x, y); right.lineTo(mx + nx * hw, my + ny * hw); right.lineTo(tx, ty); right.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(tx, ty, x, y, new int[]{g(0xFFF2FBFF, lit), g(0xFF7FC8FF, lit), g(0xFF2D6FE0, lit)}, null, Shader.TileMode.CLAMP));
        c.drawPath(left, p);
        p.setShader(new LinearGradient(tx, ty, x, y, new int[]{g(0xFFFFFFFF, lit), g(0xFFB3E1FF, lit), g(0xFF4C8FF0, lit)}, null, Shader.TileMode.CLAMP));
        c.drawPath(right, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, hw * 0.12f));
        p.setColor(a(g(0xFFFFFFFF, lit), 0.7f));
        c.drawLine(x, y, tx, ty, p);
    }

    // ------------------------------------------------------------------ 7 Plasma: violet flame + circling electric arcs + pulsing core
    static final int[] VIOLET = {0xFF4B1FB8, 0xFF8A4BFF, 0xFFC7A6FF, 0xFFFFFFFF};

    static void plasma(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        float cy = base - s * 0.34f;
        float pulse = 0.5f + 0.5f * sn(ph * TAU * 3);
        // pulsing plasma core sphere behind the flame
        p.setStyle(Paint.Style.FILL);
        float cr = s * (0.26f + 0.04f * pulse);
        p.setShader(new RadialGradient(cx, cy, cr * 1.8f, new int[]{a(g(0xFFF0E2FF, lit), 0.9f), a(g(0xFF9B5CFF, lit), 0.45f), a(g(0xFF5A2AE0, lit), 0f)}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, cr * 1.8f, p);
        p.setShader(null);
        flame(c, p, cx, base - s * 0.05f, s * 0.8f, s * 0.22f, ph * 2f, VIOLET, lit);
        // electric arcs circling around (two tilted orbits)
        for (int o = 0; o < 2; o++) {
            float rot = o == 0 ? 0.35f : -0.35f;
            float start = ph * TAU * (o == 0 ? 1f : -1f) + o * 2f;
            arc(c, p, cx, cy, s * 0.42f, s * 0.15f, rot, start, 1.6f, s, ph, lit, o);
        }
        // orbiting energy orbs
        for (int k = 0; k < 2; k++) {
            float ang = -ph * TAU * 2 + k * 3.14159f;
            dot(c, p, cx + cs(ang) * s * 0.4f, cy + sn(ang) * s * 0.14f, s * 0.026f, 0xFFC9A8FF, lit);
        }
        // bright pulsing core
        Nv110Flame.glow(c, p, cx, base - s * 0.2f, s * (0.12f + 0.06f * pulse), 0xFFFFFFFF, lit);
    }

    /** Jagged electric arc along an ellipse segment. */
    static void arc(Canvas c, Paint p, float cx, float cy, float rx, float ry, float rot, float start, float span, float s, float ph, boolean lit, int seed) {
        Path q = new Path();
        int n = 14;
        float cr = cs(rot), sr = sn(rot);
        for (int i = 0; i <= n; i++) {
            float t = start + span * i / n;
            float jit = (i == 0 || i == n) ? 0f : s * 0.025f * sn(i * 7.3f + seed * 3f + ph * TAU * 9f);
            float ex = cs(t) * (rx + jit), ey = sn(t) * (ry + jit);
            float x = cx + ex * cr - ey * sr, y = cy + ex * sr + ey * cr;
            if (i == 0) q.moveTo(x, y); else q.lineTo(x, y);
        }
        p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(s * 0.045f); p.setColor(a(g(0xFF9E6BFF, lit), 0.35f)); c.drawPath(q, p);
        p.setStrokeWidth(s * 0.014f); p.setColor(a(g(0xFFF3EAFF, lit), 0.95f)); c.drawPath(q, p);
    }

    // ------------------------------------------------------------------ 8 Legenda: golden flame on a crown with light rays
    static final int[] GOLD = {0xFFFF8A00, 0xFFFFC21A, 0xFFFFE680, 0xFFFFFFF0};

    static void legenda(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        float cy = base - s * 0.16f;
        // light rays
        p.setShader(null); p.setStyle(Paint.Style.FILL);
        for (int k = 0; k < 10; k++) {
            float ang = k * TAU / 10f + ph * TAU * 0.25f;
            float len = s * (0.5f + 0.08f * sn(ph * TAU * 2 + k));
            Path r = new Path();
            r.moveTo(cx, cy - s * 0.2f);
            r.lineTo(cx + cs(ang - 0.06f) * len, cy - s * 0.2f + sn(ang - 0.06f) * len);
            r.lineTo(cx + cs(ang + 0.06f) * len, cy - s * 0.2f + sn(ang + 0.06f) * len);
            r.close();
            p.setColor(a(g(0xFFFFE9A0, lit), 0.22f));
            c.drawPath(r, p);
        }
        // horizontal lens flare
        p.setShader(new LinearGradient(cx - s * 0.6f, 0, cx + s * 0.6f, 0, new int[]{a(0xFFFFE08A, 0f), a(g(0xFFFFF2C0, lit), 0.8f), a(0xFFFFE08A, 0f)}, null, Shader.TileMode.CLAMP));
        c.drawRect(cx - s * 0.6f, cy - s * 0.012f, cx + s * 0.6f, cy + s * 0.012f, p);
        p.setShader(null);
        flame(c, p, cx, cy - s * 0.04f, s * 0.76f, s * 0.22f, ph * 2f, GOLD, lit);
        crown(c, p, cx, base, s, lit, ph);
        sparkles(c, p, cx, base - s * 0.5f, s, ph, 0xFFFFF0B0, 5, lit);
    }

    static void crown(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        float w = s * 0.5f, top = base - s * 0.26f, bot = base - s * 0.04f;
        Path q = new Path();
        q.moveTo(cx - w / 2, bot);
        q.lineTo(cx - w / 2 - s * 0.02f, top);
        q.lineTo(cx - w * 0.25f, top + s * 0.1f);
        q.lineTo(cx, top - s * 0.04f);
        q.lineTo(cx + w * 0.25f, top + s * 0.1f);
        q.lineTo(cx + w / 2 + s * 0.02f, top);
        q.lineTo(cx + w / 2, bot);
        q.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, top, 0, bot, new int[]{g(0xFFFFF0A8, lit), g(0xFFFFC233, lit), g(0xFFC97A00, lit)}, null, Shader.TileMode.CLAMP));
        c.drawPath(q, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.012f); p.setColor(g(0xFFFFF6D0, lit));
        c.drawPath(q, p);
        // band + gems
        p.setStyle(Paint.Style.FILL); p.setColor(g(0xFFE29A10, lit));
        c.drawRect(cx - w / 2, bot - s * 0.05f, cx + w / 2, bot, p);
        float tw = 0.5f + 0.5f * sn(ph * TAU * 2);
        int[] gem = {0xFFFF4D6A, 0xFF4DC3FF, 0xFFFF4D6A};
        for (int k = -1; k <= 1; k++) {
            p.setColor(g(gem[k + 1], lit));
            c.drawCircle(cx + k * w * 0.3f, bot - s * 0.025f, s * 0.018f, p);
        }
        Nv110Flame.star4(c, p, cx, top - s * 0.04f, s * 0.04f * (0.6f + 0.4f * tw), a(g(0xFFFFFFFF, lit), 0.9f));
    }

    // ------------------------------------------------------------------ 9 Abadi: rainbow/white phoenix wings
    static final int[] RAINBOW = {0xFFFF6EC7, 0xFFFFB36B, 0xFFFFF27A, 0xFF7CFFB2, 0xFF6EC8FF, 0xFFB38CFF};

    static void abadi(Canvas c, Paint p, float cx, float base, float s, boolean lit, float ph) {
        float cy = base - s * 0.42f;
        float flap = sn(ph * TAU * 1.5f);
        Nv110Flame.glow(c, p, cx, cy, s * 0.62f, 0xFFFFFFFF, lit);
        for (int side = -1; side <= 1; side += 2) wing(c, p, cx, cy, s, side, flap, lit, ph);
        // body: white flame-like phoenix body + tail
        Path body = Nv110Flame.drop(cx, cy + s * 0.2f, s * 0.42f, s * 0.07f, 0f);
        Nv110Flame.fillGrad(c, p, body, cy - s * 0.22f, cy + s * 0.2f, 0xFFFFFFFF, 0xFFF4F0FF, 0xFFD9D2FF, lit);
        Path tail = new Path();
        float ty = cy + s * 0.18f;
        tail.moveTo(cx - s * 0.06f, ty);
        tail.lineTo(cx - s * 0.1f, ty + s * 0.26f);
        tail.lineTo(cx, ty + s * 0.18f);
        tail.lineTo(cx + s * 0.1f, ty + s * 0.26f);
        tail.lineTo(cx + s * 0.06f, ty);
        tail.close();
        Nv110Flame.fillGrad(c, p, tail, ty, ty + s * 0.26f, 0xFFFFFFFF, 0xFFE6DEFF, 0xFFB8A6FF, lit);
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(g(0xFFFFFFFF, lit));
        c.drawCircle(cx, cy - s * 0.2f, s * 0.045f, p);
        Nv110Flame.glow(c, p, cx, cy - s * 0.02f, s * 0.18f, 0xFFFFFFFF, lit);
        sparkles(c, p, cx, cy, s, ph, 0xFFFFFFFF, 6, lit);
    }

    static void wing(Canvas c, Paint p, float cx, float cy, float s, int side, float flap, boolean lit, float ph) {
        int n = 6;
        float lift = flap * 0.12f;
        for (int i = 0; i < n; i++) {
            // feathers fanning out from the shoulder, outer ones longer and higher
            float f = i / (float) (n - 1);
            float ang = (float) Math.toRadians(-70 + 62 * f) - lift; // from up-out to out-down
            float len = s * (0.56f - 0.2f * f);
            float wdt = s * 0.07f;
            float sx = cx + side * s * 0.05f, sy = cy - s * 0.05f + f * s * 0.08f;
            float dx = cs(ang) * side, dy = sn(ang);
            float tx = sx + dx * len, ty = sy + dy * len;
            float nx = -dy, ny = dx;
            Path q = new Path();
            q.moveTo(sx, sy);
            q.quadTo(sx + dx * len * 0.5f + nx * wdt * side, sy + dy * len * 0.5f + ny * wdt * side, tx, ty);
            q.quadTo(sx + dx * len * 0.5f - nx * wdt * 0.4f * side, sy + dy * len * 0.5f - ny * wdt * 0.4f * side, sx, sy + s * 0.03f);
            q.close();
            int col = RAINBOW[i % RAINBOW.length];
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(sx, sy, tx, ty, new int[]{g(0xFFFFFFFF, lit), g(0xFFFFFFFF, lit), g(col, lit)}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            c.drawPath(q, p);
        }
        p.setShader(null);
    }
}
