package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

/**
 * NovarioN 1.23 C24: built-in Video template "Profil" (16:9). NovarioN's own drawing in the style of an Instagram
 * profile list (reference studied for layout / timing only; no image, audio or logo reused, the check badge is an own
 * generic drawing). Dark starry background with fine dust + warm ambient glow on the right; vertical list with the
 * current part's slot centred, previous / next slots partly visible at the top / bottom edge; left: circular avatar
 * (song cover by default, user photo / clip) inside a glowing story-gradient ring; right: bold account name + blue check
 * (toggleable); lyric line of the current part (synced, fade + subtle zoom); between parts a fast vertical whip scroll
 * with motion blur and a warm light leak (each toggleable). Geometry prototyped in qa152/vt/prof_proto.py.
 */
public final class Nv152TpProf implements Nv152Tpl.R {
    // geometry as fractions of H (reference 1920x1080 / 1280x720 frame measured at 640x360)
    static final float PITCH = 0.61f;        // slot distance
    static final float CY = 0.478f;          // centre of the active slot
    static final float AX = 0.289f;          // avatar centre x (fraction of W)
    static final float RING_R = 0.286f;      // ring radius (centre of the stroke)
    static final float RING_W = 0.017f;      // ring stroke
    static final float PHOTO_R = 0.258f;     // photo radius
    static final float NAME_X = 0.445f;      // name left x (fraction of W)
    static final float NAME_DY = -0.205f;    // name baseline relative to slot centre
    static final float NAME_SZ = 0.068f;
    static final float LYR_X = 0.598f;       // lyric centre x (fraction of W)
    static final float LYR_W = 0.30f;        // lyric box width (fraction of W)
    static final float LYR_SZ = 0.037f;
    static final long WHIP = 520;            // whip scroll duration
    static final long INTRO = 700, OUTRO = 600;

    static final int[] RING = {0xFFC060B0, 0xFFF07850, 0xFFF8D060, 0xFFFA9060, 0xFFF0507A, 0xFFD040C0, 0xFFA050F0, 0xFFC060B0};
    static final float[] RING_POS = {0f, 0.17f, 0.33f, 0.5f, 0.6f, 0.78f, 0.92f, 1f};

    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    final TextPaint np = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final TextPaint lp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final Path path = new Path();
    final RectF rf = new RectF();
    final Matrix mx = new Matrix();
    int lastW, lastH; SweepGradient sweep; float[] stars; float glowR = -1; BlurMaskFilter blur; float blurR;
    // lyric layout cache
    String lyrText; StaticLayout lyrLay; float lyrSz; int lyrFont = -2;   // r8-tmpl
    // r7-perf: motion blur draws the list 7x/frame; name ellipsize/measure, avatar BitmapShader and
    // background gradients were rebuilt every copy. Caches below (same values).
    final Matrix mx2 = new Matrix();
    final Bitmap[] shSrc = new Bitmap[12];
    final android.graphics.BitmapShader[] shCache = new android.graphics.BitmapShader[12];
    String[] nameSrc, nameOut; float[] nameW; int nameH = -1, nameWp = -1;
    android.graphics.RadialGradient bgGrad1, bgGrad2; int bgKey;

    public Nv152TpProf() {
        np.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        np.setColor(0xFFFFFFFF);
        lp.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        lp.setColor(0xFFFFFFFF);
    }

    public String id() { return Nv152Tpl.PROF; }
    public int[] aspect() { return new int[]{16, 9}; }
    public long defaults() { return (1L << Nv152Tpl.FX_BLUR) | (1L << Nv152Tpl.FX_LEAK) | (1L << Nv152Tpl.FX_BADGE); }
    public void release() { stars = null; sweep = null; lyrLay = null; }

    public void draw(Canvas c, Nv152Tpl.In in) {
        try { drawImpl(c, in); } catch (Throwable e) { try { c.drawColor(0xFF050A0D); } catch (Throwable ignored) {} }
    }

    void prep(int W, int H, long seed) {
        if (W == lastW && H == lastH && stars != null) return;
        lastW = W; lastH = H;
        int n = 220;
        stars = new float[n * 4];
        for (int i = 0; i < n; i++) {
            stars[i * 4] = Nv152VtPure.rnd(seed ^ 0x51L, i * 4L) * W;
            stars[i * 4 + 1] = Nv152VtPure.rnd(seed ^ 0x51L, i * 4L + 1) * H;
            float s = Nv152VtPure.rnd(seed ^ 0x51L, i * 4L + 2);
            stars[i * 4 + 2] = (0.6f + s * s * 2.2f) * H / 1080f;   // radius
            stars[i * 4 + 3] = Nv152VtPure.rnd(seed ^ 0x51L, i * 4L + 3) * 6.283f;   // twinkle phase
        }
        sweep = null;
        blur = null;
    }

    void drawImpl(Canvas c, Nv152Tpl.In in) {
        int W = in.W, H = in.H;
        long t = in.t;
        prep(W, H, in.seed);
        background(c, W, H, t, in);
        int parts = Math.max(1, in.parts);
        float s = Nv152VtPure.profScroll(in.part, parts, t, in.partStart, in.partEnd, WHIP);
        float vel = Nv152VtPure.profVel(in.part, parts, t, in.partStart, in.partEnd, WHIP);   // slots / ms
        // intro: list rises in; outro: fades
        float intro = Math.min(1f, t / (float) INTRO);
        float ie = 1 - (1 - intro) * (1 - intro) * (1 - intro);
        s -= (1 - ie) * 0.55f;
        float P = PITCH * H;
        boolean mb = in.fx(Nv152Tpl.FX_BLUR) && Math.abs(vel) * 16f * P > H * 0.006f;
        if (mb) {
            // motion blur: the list drawn at 6 positions spread over the shutter (~1 frame at 30 fps)
            float span = vel * 40f;   // slots covered during ~40 ms
            int N = 6;
            for (int k = 0; k < N; k++) {
                float o = (k / (float) (N - 1) - 0.5f) * span;
                list(c, in, W, H, s + o, k == N / 2 ? 0.40f : 0.12f, false);
            }
            list(c, in, W, H, s, 0.30f, true);
        } else list(c, in, W, H, s, 1f, true);
        // light leak between parts
        if (in.fx(Nv152Tpl.FX_LEAK)) leak(c, W, H, t, in);
        // fade in / out
        float a = 0;
        if (t < INTRO) a = 1 - ie;
        if (in.dur > 0 && t > in.dur - OUTRO) a = Math.max(a, Math.min(1f, (t - (in.dur - OUTRO)) / (float) OUTRO));
        if (a > 0.001f) { p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(0xFF000000); p.setAlpha(Math.round(255 * a)); c.drawRect(0, 0, W, H, p); p.setAlpha(255); }
    }

    void background(Canvas c, int W, int H, long t, Nv152Tpl.In in) {
        c.drawColor(0xFF050B0E);
        // warm ambient glow right (breathing slowly)
        float br = 0.85f + 0.15f * (float) Math.sin(t / 2600.0);
        p.setStyle(Paint.Style.FILL);
        int bk = (W * 73856093) ^ (H * 19349663) ^ Math.round(br * 64f);   // r7-perf: breathing in 1/64 steps
        if (bgGrad1 == null || bk != bgKey) {
            bgKey = bk;
            bgGrad1 = new RadialGradient(W * 0.86f, H * 0.18f, H * 0.95f, new int[]{argb(0.30f * br, 0xFF5A1E14), argb(0.10f * br, 0xFF3A1410), 0x00000000},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
            bgGrad2 = new RadialGradient(W * 0.10f, H * 0.95f, H * 0.8f, new int[]{0x22102830, 0x00000000}, null, Shader.TileMode.CLAMP);
        }
        p.setShader(bgGrad1);
        c.drawRect(0, 0, W, H, p);
        p.setShader(bgGrad2);
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
        // fine dust / stars, slow drift + twinkle
        float[] st = stars;
        if (st == null) return;
        float drift = (t / 1000f) * H * 0.004f;
        for (int i = 0; i < st.length / 4; i++) {
            float x = st[i * 4], y = (st[i * 4 + 1] - drift * (0.4f + (i % 5) * 0.15f)) % H;
            if (y < 0) y += H;
            float tw = 0.45f + 0.55f * (0.5f + 0.5f * (float) Math.sin(t / 900.0 + st[i * 4 + 3]));
            p.setColor(0xFFFFFFFF);
            p.setAlpha(Math.round(150 * tw * (i % 7 == 0 ? 1f : 0.55f)));
            c.drawCircle(x, y, st[i * 4 + 2], p);
        }
        p.setAlpha(255);
    }

    static int argb(float a, int rgb) { return (Math.round(Math.max(0, Math.min(1, a)) * 255) << 24) | (rgb & 0xFFFFFF); }

    /** The slot list at scroll position s (slot index centred). alpha = whole list opacity (motion blur copies). */
    void list(Canvas c, Nv152Tpl.In in, int W, int H, float s, float alpha, boolean lyric) {
        int parts = Math.max(1, in.parts);
        float P = PITCH * H, cy0 = CY * H;
        int first = (int) Math.floor(s - 1.2f), last = (int) Math.ceil(s + 1.2f);
        for (int j = Math.max(0, first); j <= Math.min(parts - 1, last); j++) {
            float y = cy0 + (j - s) * P;
            if (y < -P * 0.75f || y > H + P * 0.75f) continue;
            slot(c, in, W, H, j, y, alpha, lyric && j == in.part);
        }
    }

    void slot(Canvas c, Nv152Tpl.In in, int W, int H, int j, float y, float alpha, boolean lyric) {
        float x = AX * W;
        int A = Math.round(255 * alpha);
        // ring glow + ring
        float rr = RING_R * H, rw = RING_W * H;
        if (sweep == null) {
            sweep = new SweepGradient(0, 0, RING, RING_POS);
        }
        mx.reset(); mx.setTranslate(x, y);
        sweep.setLocalMatrix(mx);
        if (alpha > 0.2f) {
            float bR = rw * 2.4f;
            if (blur == null || blurR != bR) { blur = new BlurMaskFilter(Math.max(1f, bR), BlurMaskFilter.Blur.NORMAL); blurR = bR; }
            glow.setShader(sweep); glow.setStyle(Paint.Style.STROKE); glow.setStrokeWidth(rw * 1.8f); glow.setMaskFilter(blur);
            glow.setAlpha(Math.round(150 * alpha));
            c.drawCircle(x, y, rr, glow);
            glow.setMaskFilter(null);
        }
        ring.setShader(sweep); ring.setStyle(Paint.Style.STROKE); ring.setStrokeWidth(rw); ring.setAlpha(A);
        c.drawCircle(x, y, rr, ring);
        // avatar
        float pr = PHOTO_R * H;
        Bitmap av = in.avatars != null && j < in.avatars.length ? in.avatars[j] : null;
        p.setShader(null); p.setStyle(Paint.Style.FILL);
        if (av != null && !av.isRecycled()) {
            int shSlot = j % shSrc.length;   // r7-perf
            if (shSrc[shSlot] != av || shCache[shSlot] == null) {
                shSrc[shSlot] = av;
                shCache[shSlot] = new BitmapShader(av, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            }
            BitmapShader bs = shCache[shSlot];
            float sc = Math.max(2 * pr / av.getWidth(), 2 * pr / av.getHeight());
            mx2.setScale(sc, sc);
            mx2.postTranslate(x - av.getWidth() * sc / 2f, y - av.getHeight() * sc / 2f);
            bs.setLocalMatrix(mx2);
            p.setShader(bs); p.setAlpha(A);
            c.drawCircle(x, y, pr, p);
            p.setShader(null);
        } else {
            p.setColor(0xFF1A2228); p.setAlpha(A);
            c.drawCircle(x, y, pr, p);
            // music note glyph
            p.setColor(0x66FFFFFF); p.setAlpha(Math.round(102 * alpha));
            float u = pr * 0.32f;
            c.drawCircle(x - u * 0.45f, y + u * 0.75f, u * 0.42f, p);
            c.drawRect(x - u * 0.45f + u * 0.30f, y - u * 0.95f, x - u * 0.45f + u * 0.42f, y + u * 0.75f, p);
            c.drawRect(x - u * 0.45f + u * 0.30f, y - u * 0.95f, x + u * 0.75f, y - u * 0.65f, p);
        }
        p.setAlpha(255);
        // name + badge
        String name = in.names != null && j < in.names.length && in.names[j] != null ? in.names[j] : "";
        float nx = NAME_X * W, nsz = NAME_SZ * H;
        np.setTextSize(nsz);
        float maxW = W * 0.38f;
        // r7-perf: ellipsised name + width cached per slot (motion blur copies reuse it)
        if (nameSrc == null || nameSrc.length < Math.max(1, in.parts) || nameH != H || nameWp != W) {
            int nn = Math.max(1, in.parts);
            nameSrc = new String[nn]; nameOut = new String[nn]; nameW = new float[nn]; nameH = H; nameWp = W;
        }
        float nameWid;
        if (j < nameSrc.length && name.equals(nameSrc[j])) {
            name = nameOut[j]; nameWid = nameW[j];
        } else {
            if (np.measureText(name) > maxW) name = android.text.TextUtils.ellipsize(name, np, maxW, android.text.TextUtils.TruncateAt.END).toString();
            nameWid = np.measureText(name);
            if (j < nameSrc.length) { nameSrc[j] = in.names != null && j < in.names.length && in.names[j] != null ? in.names[j] : ""; nameOut[j] = name; nameW[j] = nameWid; }
        }
        float ny = y + NAME_DY * H;
        np.setShadowLayer(nsz * 0.12f, 0, nsz * 0.04f, 0x99000000);
        np.setAlpha(A);
        c.drawText(name, nx, ny, np);
        np.clearShadowLayer();
        if (in.fx(Nv152Tpl.FX_BADGE) && name.length() > 0) badge(c, nx + nameWid + nsz * 0.62f, ny - nsz * 0.36f, nsz * 0.36f, alpha);
        // lyric (current part only) — r8-tmpl: shared lyric settings (on/font/colour/size/position)
        if (lyric && in.lyrOn && in.lines != null && in.ls != null) {
            int k = Nv152VtPure.active(in.ls, in.le, in.t);
            if (k >= 0) {
                float la = Nv152VtPure.lineAlpha(in.t, in.ls[k], in.le[k], 220) * alpha;
                float z = 0.96f + 0.04f * Math.min(1f, (in.t - in.ls[k]) / 400f);
                lp.setTypeface(Nv159Tmpl.lyrTypeface(in, Nv159Tmpl.TF_SANS_BOLD));
                lp.setColor(Nv159TmplPure.colOr(in.lyrCol, 0xFFFFFFFF));
                drawLyric(c, in.lines[k], LYR_X * W, y + in.lyrY * H, LYR_W * W, LYR_SZ * H * in.lyrSize, la, z);
            }
        }
    }

    void drawLyric(Canvas c, String s, float cx, float cy, float bw, float sz, float a, float z) {
        if (s == null || a <= 0.003f) return;
        int lf = lp.getTypeface() == null ? -1 : System.identityHashCode(lp.getTypeface());   // r8-tmpl: font in cache key
        if (!s.equals(lyrText) || lyrSz != sz || lyrFont != lf || lyrLay == null) {
            lyrFont = lf;
            lp.setTextSize(sz);
            lyrLay = new StaticLayout(s, lp, Math.max(10, Math.round(bw)), Layout.Alignment.ALIGN_CENTER, 1.05f, 0f, false);
            if (lyrLay.getLineCount() > 3) {   // long line: smaller so it fits in 3 lines
                lp.setTextSize(sz * 0.8f);
                lyrLay = new StaticLayout(s, lp, Math.max(10, Math.round(bw)), Layout.Alignment.ALIGN_CENTER, 1.05f, 0f, false);
            }
            lyrText = s; lyrSz = sz;
        }
        lp.setAlpha(Math.round(255 * Math.min(1f, a)));
        lp.setShadowLayer(sz * 0.18f, 0, sz * 0.05f, 0xAA000000);
        c.save();
        c.translate(cx, cy);
        c.scale(z, z);
        c.translate(-bw / 2f, -lyrLay.getHeight() / 2f);
        lyrLay.draw(c);
        c.restore();
        lp.clearShadowLayer();
    }

    /** Own generic "verified" badge: blue scalloped seal + white check. */
    void badge(Canvas c, float x, float y, float r, float alpha) {
        path.reset();
        int n = 12;
        for (int i = 0; i <= n * 2; i++) {
            double a = Math.PI * i / n - Math.PI / 2;
            float rad = i % 2 == 0 ? r : r * 0.86f;
            float px = x + (float) Math.cos(a) * rad, py = y + (float) Math.sin(a) * rad;
            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
        }
        path.close();
        p.setShader(null); p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF2E8BF0); p.setAlpha(Math.round(255 * alpha));
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * 0.22f); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(0xFFFFFFFF); p.setAlpha(Math.round(255 * alpha));
        path.reset();
        path.moveTo(x - r * 0.42f, y + r * 0.02f);
        path.lineTo(x - r * 0.10f, y + r * 0.32f);
        path.lineTo(x + r * 0.45f, y - r * 0.30f);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT); p.setAlpha(255);
    }

    /** Warm light leak / bokeh sweeping through the frame around each part switch (and softly in the intro). */
    void leak(Canvas c, int W, int H, long t, Nv152Tpl.In in) {
        float k = 0; float dir = 1;
        long h = 700;
        if (in.part > 0 && t < in.partStart + h) { k = 1 - Math.abs(t - in.partStart) / (float) h; dir = (t - in.partStart) / (float) h; }
        else if (in.part + 1 < in.parts && t > in.partEnd - h) { k = 1 - Math.abs(t - in.partEnd) / (float) h; dir = (t - in.partEnd) / (float) h; }
        else if (t < 1400) { k = 0.65f * (1 - t / 1400f); dir = t / 1400f - 0.5f; }
        if (k <= 0.01f) return;
        k = k * k * (3 - 2 * k);
        float cx = W * (0.30f + 0.12f * dir), cy = H * (0.5f - 0.9f * dir);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, cy, H * 0.75f, new int[]{argb(0.62f * k, 0xFFFF9A3C), argb(0.30f * k, 0xFFE0402A), 0x00000000},
                new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
        // a few bokeh discs
        for (int i = 0; i < 5; i++) {
            float bx = W * (0.15f + 0.5f * Nv152VtPure.rnd(in.seed ^ 0xB0L, i * 2L + in.part * 31L));
            float by = cy + H * (Nv152VtPure.rnd(in.seed ^ 0xB0L, i * 2L + 1 + in.part * 31L) - 0.5f) * 0.9f;
            float br = H * (0.05f + 0.07f * Nv152VtPure.rnd(in.seed ^ 0xB1L, i));
            p.setShader(new RadialGradient(bx, by, br, new int[]{argb(0.35f * k, 0xFFFFC27A), argb(0.18f * k, 0xFFFF8A50), 0x00000000},
                    new float[]{0f, 0.7f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(bx, by, br, p);
        }
        p.setShader(null);
    }
}
