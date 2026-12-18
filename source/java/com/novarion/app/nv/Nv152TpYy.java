package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;

/**
 * NovarioN 1.23 C23: built-in Video template "Yin-Yang Split" (1:1). NovarioN's own drawing (reference video studied
 * for timing / layout only, nothing reused). Left half = series A, right half = series B (user photos / clips, each side
 * with its own colour style), thin centre line, black-white Yin-Yang on the line rotating all the time, both sides cut
 * together on the beat grid (~0.3–0.6 s), light zoom pulse / small shake on beats / short white flash on some cuts
 * (each toggleable), outro (last ~1 s): left white, right black, Yin-Yang still spinning, closing text right-bottom.
 * Geometry prototyped in qa152/vt/yy_proto.py (same constants).
 */
public final class Nv152TpYy implements Nv152Tpl.R {
    // geometry (fractions of the short side U)
    static final float YY_R = 0.125f;       // Yin-Yang radius
    static final float LINE_W = 0.0045f;    // centre line width
    static final float ROT_MS = 3600f;      // one turn
    static final float ZOOM = 0.07f;        // zoom pulse amount
    static final long ZOOM_MS = 260, SHAKE_MS = 160, FLASH_MS = 130;
    static final float SHAKE = 0.010f;
    static final long OUT_WIPE = 260;       // outro wipe

    final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final Path path = new Path();
    final RectF rf = new RectF();
    final ColorMatrixColorFilter[] cf = new ColorMatrixColorFilter[5];
    long[] cutsCache; long[] cutsBeats; long cutsTotal = -1;
    // r7-perf: outro text fit/ellipsize + empty-side gradients cached (were per frame)
    String outTxt, outStr; float outU = -1f, outSz;
    LinearGradient emptyGrad0, emptyGrad1; int emptyKey0, emptyKey1;

    public Nv152TpYy() {
        for (int i = 0; i < cf.length; i++) cf[i] = i == 0 ? null : new ColorMatrixColorFilter(style(i));
    }

    public String id() { return Nv152Tpl.YY; }
    public int[] aspect() { return new int[]{1, 1}; }
    public long defaults() { return (1L << Nv152Tpl.FX_ZOOM) | (1L << Nv152Tpl.FX_SHAKE) | (1L << Nv152Tpl.FX_FLASH); }
    public void release() { cutsCache = null; }

    /** Colour styles: 1 B&W high contrast, 2 warm tint, 3 cool tint, 4 red tint. */
    static ColorMatrix style(int k) {
        ColorMatrix m = new ColorMatrix();
        if (k <= 0) return m;
        ColorMatrix g = new ColorMatrix(); g.setSaturation(0f);
        if (k == 1) {
            float c = 1.45f, o = -0.225f * 255f;   // contrast around mid grey
            m.set(new float[]{c, 0, 0, 0, o, 0, c, 0, 0, o, 0, 0, c, 0, o, 0, 0, 0, 1, 0});
            g.postConcat(m);
            return g;
        }
        float[] tint = k == 2 ? new float[]{1.10f, 0.95f, 0.72f} : k == 3 ? new float[]{0.78f, 0.96f, 1.10f} : new float[]{1.18f, 0.55f, 0.52f};
        ColorMatrix t = new ColorMatrix();
        float c = 1.15f, o = -0.075f * 255f;
        t.set(new float[]{tint[0] * c, 0, 0, 0, o, 0, tint[1] * c, 0, 0, o, 0, 0, tint[2] * c, 0, o, 0, 0, 0, 1, 0});
        ColorMatrix s = new ColorMatrix(); s.setSaturation(0.35f);
        s.postConcat(t);
        return s;
    }

    /** Cut points of the whole video (before the outro). Same function used by the editor to decode the visible clip. */
    static long[] cutsFor(long[] beats, long total) {
        long end = Math.min(total, Nv152VtPure.outroStart(total));
        return Nv152VtPure.cuts(beats, 0, Math.max(0, end));
    }

    /** Picture index of a side for cut k (both sides change together). */
    static int pick(int cut, int n, int side) { return n <= 0 ? 0 : ((cut % n) + n) % n; }

    long[] cuts(Nv152Tpl.In in) {
        if (cutsCache == null || cutsBeats != in.beats || cutsTotal != in.dur) { cutsCache = cutsFor(in.beats, in.dur); cutsBeats = in.beats; cutsTotal = in.dur; }
        return cutsCache;
    }

    public void draw(Canvas c, Nv152Tpl.In in) {
        try { drawImpl(c, in); } catch (Throwable e) { try { c.drawColor(0xFF000000); } catch (Throwable ignored) {} }
    }

    void drawImpl(Canvas c, Nv152Tpl.In in) {
        int W = in.W, H = in.H;
        float U = Math.min(W, H), cx = W / 2f, cy = H / 2f;
        long t = in.t;
        long outS = Nv152VtPure.outroStart(in.dur);
        long[] cuts = cuts(in);
        int k = Nv152VtPure.cutIndex(cuts, Math.min(t, outS - 1));
        // beat pulse (zoom / shake) from the beat grid (fallback 120 BPM)
        int bi = Nv152Tpl.beatIndex(in.beats, t, 0);
        long bt = Nv152Tpl.beatTime(in.beats, bi, 0);
        long since = t - bt; if (since < 0) since = 100000;
        float zoom = in.fx(Nv152Tpl.FX_ZOOM) ? 1f + ZOOM * decay(since, ZOOM_MS) : 1f;
        float sx = 0, sy = 0;
        if (in.fx(Nv152Tpl.FX_SHAKE) && since < SHAKE_MS) {
            float a = decay(since, SHAKE_MS) * SHAKE * U;
            sx = (Nv152VtPure.rnd(in.seed, bi * 2L) - 0.5f) * 2 * a;
            sy = (Nv152VtPure.rnd(in.seed, bi * 2L + 1) - 0.5f) * 2 * a;
        }
        c.drawColor(0xFF000000);
        // ---- halves
        c.save();
        c.translate(sx, sy);
        side(c, in, in.a, k, 0, 0, 0, cx, H, zoom);
        side(c, in, in.b, k, 1, cx, 0, W, H, zoom);
        c.restore();
        // ---- flash on some cuts (every 4th + seeded extra), not on the first picture
        if (in.fx(Nv152Tpl.FX_FLASH) && k > 0 && t < outS) {
            long cs = Nv152VtPure.cutStart(cuts, k, 0), d = t - cs;
            boolean fl = k % 4 == 0 || Nv152VtPure.rnd(in.seed ^ 0x5A5AL, k) < 0.18f;
            if (fl && d >= 0 && d < FLASH_MS) {
                fp.setShader(null); fp.setStyle(Paint.Style.FILL);
                fp.setColor(0xFFFFFFFF); fp.setAlpha(Math.round(215 * (1f - d / (float) FLASH_MS)));
                c.drawRect(0, 0, W, H, fp);
            }
        }
        // ---- outro: left white, right black (wipe in), closing text right-bottom
        if (t >= outS) {
            float p = Math.min(1f, (t - outS) / (float) OUT_WIPE);
            float e = 1 - (1 - p) * (1 - p) * (1 - p);
            fp.setShader(null); fp.setStyle(Paint.Style.FILL); fp.setAlpha(255);
            fp.setColor(0xFFF7F7F7);
            c.drawRect(0, 0, cx * e, H, fp);
            fp.setColor(0xFF000000);
            c.drawRect(W - (W - cx) * e, 0, W, H, fp);
            String txt = in.text == null ? "" : in.text.trim();
            if (txt.length() > 0) {
                float ta = Math.max(0, Math.min(1f, (t - outS - 180) / 260f));
                tp.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
                tp.setColor(0xFFFFFFFF); tp.setAlpha(Math.round(255 * ta));
                tp.setTextAlign(Paint.Align.CENTER);
                tp.setLetterSpacing(0.04f);
                float maxW = (W - cx) * 0.86f;
                if (!txt.equals(outTxt) || outU != U) {
                    outTxt = txt; outU = U;
                    float sz = 0.030f * U;
                    tp.setTextSize(sz);
                    float tw = tp.measureText(txt);
                    if (tw > maxW) { sz = Math.max(0.016f * U, sz * maxW / tw); tp.setTextSize(sz); }
                    outSz = sz;
                    String s2 = txt;
                    if (tp.measureText(s2) > maxW) s2 = android.text.TextUtils.ellipsize(s2, tp, maxW, android.text.TextUtils.TruncateAt.END).toString();
                    outStr = s2;
                }
                tp.setTextSize(outSz);
                c.drawText(outStr, cx + (W - cx) / 2f, 0.83f * H, tp);
            }
        }
        // ---- centre line
        fp.setShader(null); fp.setStyle(Paint.Style.FILL);
        float lw = Math.max(1.5f, LINE_W * U);
        fp.setColor(0x55000000); c.drawRect(cx - lw / 2 - lw * 0.6f, 0, cx + lw / 2 + lw * 0.6f, H, fp);
        fp.setColor(0xFFFFFFFF); c.drawRect(cx - lw / 2, 0, cx + lw / 2, H, fp);
        // ---- Yin-Yang
        float ang = (t % (long) ROT_MS) / ROT_MS * 360f;
        yinYang(c, cx, cy, YY_R * U, ang);
        // r8-tmpl (Nova 12:27): opt-in synced lyric line (default OFF — Yin-Yang had no lyrics,
        // old projects look unchanged; turn it on in the Lirik panel). Hidden during the outro.
        if (in.lyrOn && t < outS && in.lines != null && in.ls != null) {
            int li = Nv152VtPure.active(in.ls, in.le, t);
            if (li >= 0 && li < in.lines.length && in.lines[li] != null && in.lines[li].trim().length() > 0) {
                float la = Nv152VtPure.lineAlpha(t, in.ls[li], in.le[li], 220);
                if (la > 0.01f) {
                    float sz = 0.042f * U * in.lyrSize;
                    tp.setTypeface(Nv159Tmpl.lyrTypeface(in, Nv159Tmpl.TF_SANS_BOLD));
                    tp.setTextAlign(Paint.Align.CENTER);
                    tp.setLetterSpacing(0f);
                    tp.setTextSize(sz);
                    String txt = in.lines[li].trim();
                    float tw = tp.measureText(txt), maxW = W * 0.88f;
                    if (tw > maxW) { sz = Math.max(0.018f * U, sz * maxW / tw); tp.setTextSize(sz); }
                    float y = (0.86f + in.lyrY) * H;
                    tp.setColor(Nv159TmplPure.colOr(in.lyrCol, 0xFFFFFFFF));
                    tp.setAlpha(Math.round(255 * la));
                    tp.setShadowLayer(sz * 0.22f, 0, sz * 0.05f, 0xCC000000);
                    c.drawText(txt, cx, y, tp);
                    tp.clearShadowLayer();
                    tp.setAlpha(255);
                }
            }
        }
        // ---- end: soft fade (last 220 ms)
        if (in.dur > 0 && t > in.dur - 220) {
            fp.setColor(0xFF000000); fp.setAlpha(Math.round(140 * Math.min(1f, (t - (in.dur - 220)) / 220f)));
            c.drawRect(0, 0, W, H, fp);
        }
    }

    static float decay(long since, long len) {
        if (since < 0 || since >= len) return 0;
        float x = 1f - since / (float) len;
        return x * x;
    }

    /** One half: picture of cut k (cover-cropped, zoom around the half's centre, colour style). */
    void side(Canvas c, Nv152Tpl.In in, Bitmap[] ser, int k, int sideNo, float l, float t, float r, float b, float zoom) {
        c.save();
        c.clipRect(l, t, r, b);
        Bitmap bm = null;
        if (ser != null && ser.length > 0) bm = ser[pick(k, ser.length, sideNo)];
        if (bm == null && ser != null) for (Bitmap x : ser) if (x != null) { bm = x; break; }
        if (bm == null) bm = in.cover;
        int st = sideNo == 0 ? in.styleA : in.styleB;
        if (bm == null || bm.isRecycled()) {
            // empty side: soft gradient so the layout is still readable
            fp.setStyle(Paint.Style.FILL);
            int ek = (Math.round(l) * 73856093) ^ (Math.round(t) * 19349663) ^ (Math.round(r) * 83492791) ^ Math.round(b);
            if (sideNo == 0) {
                if (emptyGrad0 == null || ek != emptyKey0) { emptyKey0 = ek; emptyGrad0 = new LinearGradient(l, t, r, b, 0xFF3A3A3A, 0xFF8A8A8A, Shader.TileMode.CLAMP); }
                fp.setShader(emptyGrad0);
            } else {
                if (emptyGrad1 == null || ek != emptyKey1) { emptyKey1 = ek; emptyGrad1 = new LinearGradient(l, t, r, b, 0xFF1C1C1C, 0xFF050505, Shader.TileMode.CLAMP); }
                fp.setShader(emptyGrad1);
            }
            c.drawRect(l, t, r, b, fp);
            fp.setShader(null);
        } else {
            float w = r - l, h = b - t;
            float s = Math.max(w / bm.getWidth(), h / bm.getHeight()) * zoom;
            float dw = bm.getWidth() * s, dh = bm.getHeight() * s;
            float mx = (l + r) / 2f, my = (t + b) / 2f;
            rf.set(mx - dw / 2, my - dh / 2, mx + dw / 2, my + dh / 2);
            bp.setColorFilter(st > 0 && st < cf.length ? cf[st] : null);
            c.drawBitmap(bm, null, rf, bp);
            bp.setColorFilter(null);
        }
        c.restore();
    }

    /** Classic taijitu: right half black, left white, rotated by ang degrees, thin black rim + soft shadow. */
    void yinYang(Canvas c, float x, float y, float R, float ang) {
        fp.setShader(null);
        fp.setStyle(Paint.Style.FILL);
        fp.setColor(0x40000000);
        c.drawCircle(x, y + R * 0.04f, R * 1.06f, fp);
        c.save();
        c.rotate(ang, x, y);
        fp.setColor(0xFFFFFFFF);
        c.drawCircle(x, y, R, fp);
        fp.setColor(0xFF000000);
        path.reset();
        rf.set(x - R, y - R, x + R, y + R);
        path.arcTo(rf, -90, 180, true);     // right half
        path.close();
        c.drawPath(path, fp);
        fp.setColor(0xFF000000); c.drawCircle(x, y - R / 2, R / 2, fp);   // top bulge black
        fp.setColor(0xFFFFFFFF); c.drawCircle(x, y + R / 2, R / 2, fp);   // bottom bulge white
        fp.setColor(0xFFFFFFFF); c.drawCircle(x, y - R / 2, R * 0.14f, fp);
        fp.setColor(0xFF000000); c.drawCircle(x, y + R / 2, R * 0.14f, fp);
        c.restore();
        fp.setStyle(Paint.Style.STROKE);
        fp.setStrokeWidth(Math.max(1.5f, R * 0.045f));
        fp.setColor(0xFF000000);
        c.drawCircle(x, y, R, fp);
        fp.setStyle(Paint.Style.FILL);
    }
}
