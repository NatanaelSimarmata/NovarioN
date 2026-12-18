package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.Log;
import java.io.InputStream;

/**
 * NovarioN 1.22 vc30 (Nova 21:14–21:16): "Pantulan air" with a real water surface.
 * The surface is a seamlessly tiling ocean height/slope map (assets/nv122/nv122_water.png, 256 px; physically based
 * Tessendorf/Phillips-spectrum ocean generated for NovarioN, see assets/nv122/WATER-texture.txt). Two copies of it scroll
 * in different directions and sizes (with perspective: small far away at the water line, bigger near the viewer) and
 * refract the mirrored scene above the water line per pixel, so the water has real rolling waves instead of line bands.
 * Colours always come from what is above the water (photo, background, list, lyrics). Strength slider (k): left = clear,
 * faint reflection; right = strong, clear reflection taking on those colours.
 * Shared by "Video gaya daftar putar" and "Video lirik", preview and export. One instance per surface; not thread-safe.
 */
final class Nv122Water {
    static final float TOP = 0.74f;        // water line (fraction of H)
    static final float SQUASH = 0.9f;      // reflection slightly flatter than the original (perspective)
    static final int TN = 256;
    static volatile int[] TEX;             // per texel: (sx << 16) | (sy << 8) | h, each 0..255, 128 = 0
    static volatile boolean tried;

    final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Rect rs = new Rect(), rd = new Rect();
    Bitmap mir, out, diff; Canvas mc, dc;
    int[] src, dst;
    // r7-perf: reused per frame (were new RectF/BlurMaskFilter/LinearGradient/float[3] every frame)
    final RectF rf = new RectF();
    BlurMaskFilter blur; float blurR = -1f;
    LinearGradient melt; int meltY0 = -1; float meltH = -1f;

    static synchronized int[] tex() {
        if (TEX != null || tried) return TEX;
        tried = true;
        try {
            Context c = Nv120.ctx();
            if (c == null) { tried = false; return null; }
            InputStream in = c.getAssets().open("nv122/nv122_water.png");
            Bitmap b = BitmapFactory.decodeStream(in);
            in.close();
            if (b == null || b.getWidth() != TN || b.getHeight() != TN) return null;
            int[] p = new int[TN * TN];
            b.getPixels(p, 0, TN, 0, 0, TN, TN);
            b.recycle();
            for (int i = 0; i < p.length; i++) p[i] &= 0xFFFFFF;
            TEX = p;
        } catch (Throwable e) { Log.w("Nv122Water", "texture", e); }
        return TEX;
    }

    static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    // bilinear sample of the slope map at texel coords (u, v) (wraps); returns sx, sy in o[0], o[1] (-1..1), h in o[2] (-1..1)
    static void sample(int[] t, float u, float v, float[] o) {
        float fu = (float) (u - Math.floor(u / TN) * TN), fv = (float) (v - Math.floor(v / TN) * TN);
        int x0 = (int) fu, y0 = (int) fv;
        float ax = fu - x0, ay = fv - y0;
        int x1 = (x0 + 1) & (TN - 1), y1 = (y0 + 1) & (TN - 1);
        x0 &= TN - 1; y0 &= TN - 1;
        int a = t[y0 * TN + x0], b = t[y0 * TN + x1], c = t[y1 * TN + x0], d = t[y1 * TN + x1];
        float w00 = (1 - ax) * (1 - ay), w10 = ax * (1 - ay), w01 = (1 - ax) * ay, w11 = ax * ay;
        o[0] = (((a >> 16) & 255) * w00 + ((b >> 16) & 255) * w10 + ((c >> 16) & 255) * w01 + ((d >> 16) & 255) * w11) / 127.5f - 1f;
        o[1] = (((a >> 8) & 255) * w00 + ((b >> 8) & 255) * w10 + ((c >> 8) & 255) * w01 + ((d >> 8) & 255) * w11) / 127.5f - 1f;
        o[2] = ((a & 255) * w00 + (b & 255) * w10 + (c & 255) * w01 + (d & 255) * w11) / 127.5f - 1f;
    }

    /** Draws the water over the bottom part of c. scene = the full composed picture (W x H) of what is above the water. */
    void draw(Canvas c, Bitmap scene, int W, int H, float k, long T) { draw(c, scene, W, H, k, T, TOP); }

    // r7-tmpl item 16: same Pantulan air code path with a caller-chosen water line (CD template: lower line).
    void draw(Canvas c, Bitmap scene, int W, int H, float k, long T, float topFrac) {
        draw(c, scene, W, H, k, T, topFrac, 1f);
    }

    // 281/296/299: ampMul = pengali amplitudo perpindahan ombak
    // Kartu (Nv281KartuPure.ampMul, maks 5,8 sejak 299 TSUNAMI).
    // Bawaan 1f untuk semua pemakai template video. foam turunan
    // ampMul (Nv281KartuPure.foam, 0 saat ampMul=1) menambah
    // buih/whitecap (ambang spec turun, gain naik), kontras lereng,
    // dan bobot lapisan chop yang sudah ada — tanpa blur/sampling
    // per piksel baru, konstanta diangkat keluar loop. Dibatasi
    // 0,25..6,0; px/py di bawah mirrorWrap segitiga sejati (299)
    // sehingga perpindahan tsunami berkali lebar bitmap tetap di
    // dalam batas tanpa coretan jepit tepi; rentang lama/template
    // identik dengan cermin sekali sebelumnya.
    void draw(Canvas c, Bitmap scene, int W, int H, float k, long T, float topFrac, float ampMul) {
        if (Float.isNaN(ampMul)) ampMul = 1f;
        ampMul = Math.max(0.25f, Math.min(6.0f, ampMul)); // 299
        k = clamp(k);
        float U = Math.min(W, H);
        int y0 = Math.round(H * (topFrac > 0.3f && topFrac < 0.97f ? topFrac : TOP));
        int hh = H - y0;
        if (hh <= 4 || scene == null) return;
        int srcH = Math.min(y0, Math.round(hh / SQUASH));
        int srcTop = y0 - srcH;
        float ts = T / 1000f;

        // 1) diffuse colour of what is above (blurred + mirrored): the water "follows" the colours above
        int dw = Math.max(8, W / 28), dh = Math.max(4, srcH / 28);
        if (diff == null || diff.getWidth() != dw || diff.getHeight() != dh) {
            if (diff != null) diff.recycle();
            diff = Bitmap.createBitmap(dw, dh, Bitmap.Config.ARGB_8888);
            dc = new Canvas(diff);
        }
        diff.eraseColor(0xFF000000);
        rs.set(0, srcTop, W, y0); rd.set(0, 0, dw, dh);
        dc.drawBitmap(scene, rs, rd, bp);
        int sv = c.save();
        c.clipRect(0, y0, W, H);
        c.translate(0, y0 + hh);
        c.scale(1, -1);
        bp.setAlpha(Math.round(255 * (0.12f + 0.70f * k)));
        rf.set(0, 0, W, hh); c.drawBitmap(diff, null, rf, bp);   // r7-perf
        c.restoreToCount(sv);
        bp.setAlpha(255);

        int[] t = tex();
        int mw = Math.max(64, W / 2), mh = Math.max(16, hh / 2);
        if (mir == null || mir.getWidth() != mw || mir.getHeight() != mh) {
            if (mir != null) mir.recycle();
            if (out != null) out.recycle();
            mir = Bitmap.createBitmap(mw, mh, Bitmap.Config.ARGB_8888);
            out = Bitmap.createBitmap(mw, mh, Bitmap.Config.ARGB_8888);
            mc = new Canvas(mir);
            src = new int[mw * mh]; dst = new int[mw * mh];
        }
        // 2) mirrored scene (row 0 = the line just above the water)
        mir.eraseColor(0xFF000000);
        int s2 = mc.save();
        mc.scale(1, -1, 0, mh / 2f);
        rs.set(0, srcTop, W, y0); rd.set(0, 0, mw, mh);
        mc.drawBitmap(scene, rs, rd, bp);
        mc.restoreToCount(s2);
        mir.getPixels(src, 0, mw, 0, 0, mw, mh);

        // 3) per pixel: refract the mirror through two scrolling copies of the ocean surface (perspective-correct)
        // r7-perf: same formula/pixels as before, but u/v are affine in x per row (incremental instead of
        // recomputed), the bilinear sample is inlined, row constants (alpha, spec scale, amplitudes) are
        // hoisted and no float[3] is allocated. VM harness qa158/perf: ~17.3 -> ~11.6 ms/frame at 960x110,
        // differences only where px/py rounding flips to the neighbouring mirror pixel.
        int[] tt = t != null ? t : FLAT;
        float rq = clamp((k - 0.6f) / 0.4f);
        float rough = rq * rq * (3f - 2f * rq);
        float tall = 1f + 1.6f * rough;
        float ampX = mw * 0.035f * tall * ampMul, ampY = mh * 0.090f * tall * ampMul;   // 281/296/299
        float foam = Nv281KartuPure.foam(ampMul);   // 0 = template/bass lemah, 1 = Kartu bass puncak tsunami
        float chopW = 0.75f * rough * (1f + 1.10f * foam);   // 299 puncak x2,10 (296: x1,45)
        float specGain = 2.6f + 3.4f * foam, shK = 0.28f + 0.42f * foam;   // 299 puncak 6,0 / 0,70
        for (int y = 0; y < mh; y++) {
            float f = y / (float) (mh - 1);                 // 0 = water line (far), 1 = bottom (near)
            float z = 1f / (f + 0.10f);                     // distance along the water plane
            float vv = z * 26f;                             // texel rows: compressed far away
            float scaleU = z * 0.55f;                       // texels per mirror pixel across
            float depth = 0.12f + f;                        // waves look bigger near the viewer
            float a = (0.22f + 0.73f * k) * (1f - 0.40f * f);
            float dark = 1f - 0.32f * f * (1f - 0.4f * k);
            int row = y * mw;
            int al = Math.round(255 * a) << 24;
            float du = scaleU * 0.25f, uu0 = (-mw * 0.5f) * du;
            float u1 = uu0 + ts * 9f, v1 = vv - ts * 21f;                       // main swell, towards the viewer
            float u2 = uu0 * 1.9f - vv * 0.45f - ts * 15f, v2 = vv * 1.7f + uu0 * 0.3f - ts * 6f;   // cross chop
            float u3 = uu0 * 3.7f + vv * 0.6f + ts * 23f, v3 = vv * 3.1f - uu0 * 0.5f - ts * 31f;   // rough ripples
            float d2 = du * 1.9f, dv2 = du * 0.3f, d3 = du * 3.7f, dv3 = -du * 0.5f;
            float axd = ampX * depth, ayd = ampY * depth * 0.6f, ahd = ampY * 0.25f * depth;
            float th = 0.62f - 0.14f * rough - 0.38f * foam;   // 299: puncak th 0,10, buih di mana-mana
            float specK = (0.35f + 0.65f * k) * (1f - 0.5f * f) * 255f;
            for (int x = 0; x < mw; x++, u1 += du, u2 += d2, v2 += dv2, u3 += d3, v3 += dv3) {
                float fu = u1 - (float) Math.floor(u1 * 0.00390625f) * 256f, fv = v1 - (float) Math.floor(v1 * 0.00390625f) * 256f;
                int x0 = (int) fu, vy0 = (int) fv; float ax = fu - x0, ay = fv - vy0;
                int x1 = (x0 + 1) & 255, vy1 = (vy0 + 1) & 255; x0 &= 255; vy0 &= 255;
                int A = tt[vy0 * 256 + x0], B = tt[vy0 * 256 + x1], C = tt[vy1 * 256 + x0], D = tt[vy1 * 256 + x1];
                float w00 = (1 - ax) * (1 - ay), w10 = ax * (1 - ay), w01 = (1 - ax) * ay, w11 = ax * ay;
                float sx = (((A >> 16) & 255) * w00 + ((B >> 16) & 255) * w10 + ((C >> 16) & 255) * w01 + ((D >> 16) & 255) * w11) / 127.5f - 1f;
                float sy = (((A >> 8) & 255) * w00 + ((B >> 8) & 255) * w10 + ((C >> 8) & 255) * w01 + ((D >> 8) & 255) * w11) / 127.5f - 1f;
                float hh2 = ((A & 255) * w00 + (B & 255) * w10 + (C & 255) * w01 + (D & 255) * w11) / 127.5f - 1f;
                fu = u2 - (float) Math.floor(u2 * 0.00390625f) * 256f; fv = v2 - (float) Math.floor(v2 * 0.00390625f) * 256f;
                x0 = (int) fu; vy0 = (int) fv; ax = fu - x0; ay = fv - vy0;
                x1 = (x0 + 1) & 255; vy1 = (vy0 + 1) & 255; x0 &= 255; vy0 &= 255;
                A = tt[vy0 * 256 + x0]; B = tt[vy0 * 256 + x1]; C = tt[vy1 * 256 + x0]; D = tt[vy1 * 256 + x1];
                w00 = (1 - ax) * (1 - ay); w10 = ax * (1 - ay); w01 = (1 - ax) * ay; w11 = ax * ay;
                sx += 0.55f * ((((A >> 16) & 255) * w00 + ((B >> 16) & 255) * w10 + ((C >> 16) & 255) * w01 + ((D >> 16) & 255) * w11) / 127.5f - 1f);
                sy += 0.55f * ((((A >> 8) & 255) * w00 + ((B >> 8) & 255) * w10 + ((C >> 8) & 255) * w01 + ((D >> 8) & 255) * w11) / 127.5f - 1f);
                hh2 += 0.4f * (((A & 255) * w00 + (B & 255) * w10 + (C & 255) * w01 + (D & 255) * w11) / 127.5f - 1f);
                if (rough > 0f) {   // fine, fast choppy ripples on top (only near the max)
                    fu = u3 - (float) Math.floor(u3 * 0.00390625f) * 256f; fv = v3 - (float) Math.floor(v3 * 0.00390625f) * 256f;
                    x0 = (int) fu; vy0 = (int) fv; ax = fu - x0; ay = fv - vy0;
                    x1 = (x0 + 1) & 255; vy1 = (vy0 + 1) & 255; x0 &= 255; vy0 &= 255;
                    A = tt[vy0 * 256 + x0]; B = tt[vy0 * 256 + x1]; C = tt[vy1 * 256 + x0]; D = tt[vy1 * 256 + x1];
                    w00 = (1 - ax) * (1 - ay); w10 = ax * (1 - ay); w01 = (1 - ax) * ay; w11 = ax * ay;
                    sx += chopW * ((((A >> 16) & 255) * w00 + ((B >> 16) & 255) * w10 + ((C >> 16) & 255) * w01 + ((D >> 16) & 255) * w11) / 127.5f - 1f);
                    sy += chopW * ((((A >> 8) & 255) * w00 + ((B >> 8) & 255) * w10 + ((C >> 8) & 255) * w01 + ((D >> 8) & 255) * w11) / 127.5f - 1f);
                }
                int px = x + Math.round(sx * axd);
                int py = y + Math.round(sy * ayd + hh2 * ahd);
                // 299: cermin segitiga sejati hanya saat keluar batas
                // (perpindahan tsunami); dalam batas = tanpa biaya,
                // rentang lama/template identik cermin sekali lama.
                if (px < 0 || px >= mw) px = Nv281KartuPure.mirrorWrap(px, mw);
                if (py < 0 || py >= mh) py = Nv281KartuPure.mirrorWrap(py, mh);
                int s = src[py * mw + px];
                float sh = dark * (1f + shK * sy);             // kontras lereng naik bersama foam
                if (sh < 0f) sh = 0f;   // 299: lereng tsunami curam jangan sampai warna negatif/rusak alpha (template sh selalu >0)
                float spec = sx * -0.35f + sy * -0.55f;        // glints: sparse, only on the steepest facets
                spec = spec > th ? (spec - th) * specGain : 0f; // 296/299
                if (spec > 1f) spec = 1f;
                spec *= specK;
                int r = Math.min(255, Math.round(((s >> 16) & 255) * sh + spec));
                int g = Math.min(255, Math.round(((s >> 8) & 255) * sh + spec));
                int b = Math.min(255, Math.round((s & 255) * sh + spec));
                dst[row + x] = al | (r << 16) | (g << 8) | b;
            }
        }
        out.setPixels(dst, 0, mw, 0, 0, mw, mh);
        rf.set(0, y0, W, H); c.drawBitmap(out, null, rf, bp);   // r7-perf

        // 4) soft water line (neutral white, blurred: no hard band)
        fp.setColor(0x66FFFFFF);
        float br = Math.max(1f, U * 0.010f);   // r7-perf: cached filter/gradient (same values)
        if (blur == null || br != blurR) { blur = new BlurMaskFilter(br, BlurMaskFilter.Blur.NORMAL); blurR = br; }
        fp.setMaskFilter(blur);
        c.drawRect(0, y0 - U * 0.0015f, W, y0 + U * 0.0025f, fp);
        fp.setMaskFilter(null);
        // 5) the far edge melts into the scene (no hard edge at the water line)
        if (melt == null || y0 != meltY0 || hh != meltH) { melt = new LinearGradient(0, y0, 0, y0 + hh * 0.10f, 0x22FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP); meltY0 = y0; meltH = hh; }   // r7-perf
        fp.setShader(melt);
        c.drawRect(0, y0, W, y0 + hh * 0.10f, fp);
        fp.setShader(null);
    }

    static final int[] FLAT = flat();
    static int[] flat() { int[] f = new int[TN * TN]; java.util.Arrays.fill(f, 0x808080); return f; }

    void release() {
        if (mir != null) { mir.recycle(); mir = null; mc = null; }
        if (out != null) { out.recycle(); out = null; }
        if (diff != null) { diff.recycle(); diff = null; dc = null; }
        src = null; dst = null;
    }
}
