package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import static com.novarion.app.nv.Nv152TpKarPure.*;

/**
 * NovarioN 1.23 C25 "Lirik Karakter" (16:9, worker r2). Contract: {@link Nv152Tpl.R}.
 *
 * Layout (reference 1920×1080, everything × in.scale):
 *  - background in.a[0] cover-cropped full frame (no image → dusk gradient);
 *  - character in.fg on the right: aspect kept, bottom-anchored, height ≤ 90 % H, width ≤ 46 % W, right margin 2 % W;
 *    FX_RIM: soft halo + thin lit edge on the light side (top-left), tinted from the background's bright dominant colour,
 *    pre-baked once per (fg, size) into ALPHA_8 masks on a software canvas (so it also works on hardware canvases);
 *  - lyrics left (x = 12.5 % W, current-line baseline 50 % H, max width 50 % W): bold sans-serif, white with soft shadow,
 *    word-by-word karaoke fill in in.accent (word timing when given, else spread by word length); the next line waits
 *    faintly below (22 %) and slides up when it starts; the old line slides up and fades;
 *  - FX_ICON: two dots above the line, pop in when a vocal block starts, hidden in instrumental gaps;
 *  - credit bottom-left "_ <title>🎧 - <artist> _" (in.text overrides); watermark bottom-right (empty = off);
 *  - FX_FADE: fade in from black (0.8 s) and out to black (1.0 s).
 */
public final class Nv152TpKar implements Nv152Tpl.R {
    public Nv152TpKar() {
        pBmp.setFilterBitmap(true);
        pText.setColor(Color.WHITE);
        pText.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        pKar.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        pSmall.setColor(Color.WHITE);
        pSmall.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        pWm.setColor(Color.WHITE);
        pWm.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        pWm.setTextAlign(Paint.Align.RIGHT);
    }

    public String id() { return Nv152Tpl.KAR; }
    public int[] aspect() { return new int[]{16, 9}; }
    public long defaults() { return (1L << Nv152Tpl.FX_RIM) | (1L << Nv152Tpl.FX_ICON) | (1L << Nv152Tpl.FX_FADE); }

    // geometry constants (fractions of W/H or px at reference 1920)
    static final float LEFT = 0.125f, LINE_Y = 0.50f, MAXW = 0.50f;
    static final float FONT = 92f, CREDIT = 30f, WM = 26f;
    static final float FG_H = 0.90f, FG_W = 0.46f, FG_R = 0.02f;
    static final long FADE_IN = 800, FADE_OUT = 1000, SLIDE = 380, LINE_FO = 350, GAP = 450;

    private final Paint pBmp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pKar = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pSmall = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pWm = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pHalo = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pEdge = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect rs = new Rect();
    private final RectF rd = new RectF();
    private final RectF rd2 = new RectF();

    // fallback gradient
    private int gW = -1, gH = -1;
    private Shader gTop, gGlow;

    // dominant colour
    private Bitmap domSrc;
    private long domAt = Long.MIN_VALUE;
    private int dom = 0xFFFFD8A8;
    private Bitmap domBmp;
    private Canvas domCv;
    private final int[] domPx = new int[32 * 18];

    // rim masks (baked)
    private Bitmap rimFor;
    private int rimW = -1, rimH = -1;
    private Bitmap rimHalo, rimEdge;
    private final int[] haloOff = new int[2];
    private float haloScale = 1f;

    // lyric layout cache
    private String[] cLines;
    private long[] cLs;
    private String[][] cWords;
    private int cN;
    private float cFont = -1f, cMax = -1f;
    private String[][] lw;        // words per line
    private float[][] lx;         // x of word in its row
    private int[][] lr;           // row of word
    private float[][] lww;        // word width
    private int[][] llen;         // word length (chars)
    private float[] lsz;          // text size per line
    private int[] lrows;          // rows per line
    private int[] lblock;         // block start index per line
    private float[] prog = new float[64];
    // r7-perf: credit string + title fit + shadow layers cached (were rebuilt/measured/set per frame)
    private String crTi, crAr, crTx, crCached;
    private String tiCached; private float tiFont = -1f, tiMax = -1f, tiSize;
    private float shadowS = -1f;

    private static boolean eq(String a, String b) { return a == b || (a != null && a.equals(b)); }   // r7-perf

    public void draw(Canvas c, Nv152Tpl.In in) {
        try {
            draw0(c, in);
        } catch (Throwable e) {
            try { c.drawColor(Color.BLACK); } catch (Throwable ignored) {}
        }
    }

    private void draw0(Canvas c, Nv152Tpl.In in) {
        final int W = in.W > 0 ? in.W : c.getWidth(), H = in.H > 0 ? in.H : c.getHeight();
        final float s = in.scale > 0 ? in.scale : W / 1920f;
        final long t = in.t;
        Bitmap bg = in.a != null && in.a.length > 0 ? in.a[0] : null;
        if (bg != null && bg.isRecycled()) bg = null;
        Bitmap fg = in.fg != null && !in.fg.isRecycled() ? in.fg : null;

        // 1. background
        if (bg != null) {
            coverRect(bg.getWidth(), bg.getHeight(), W, H, rs);
            rd.set(0, 0, W, H);
            pBmp.setAlpha(255);
            pBmp.setColorFilter(null);
            c.drawBitmap(bg, rs, rd, pBmp);
            updateDom(bg, t);
        } else {
            drawFallback(c, W, H);
            dom = 0xFFFFC48A;
        }

        // 2. character + rim light
        if (fg != null) drawCharacter(c, in, fg, W, H, s);

        // 3. lyrics / title — r8-tmpl: shared lyric settings; off = no lyric block (credit stays)
        float textA = in.lyrOn ? drawLyrics(c, in, W, H, s, t) : 0f;

        // 4. credit + watermark
        if (crCached == null || !eq(in.title, crTi) || !eq(in.artist, crAr) || !eq(in.text, crTx)) {
            crTi = in.title; crAr = in.artist; crTx = in.text;
            crCached = credit(in.title, in.artist, in.text);
        }
        String cr = crCached;
        if (shadowS != s) {
            shadowS = s;
            pSmall.setShadowLayer(6f * s, 0, 2f * s, 0x88000000);
            pWm.setShadowLayer(4f * s, 0, 1f * s, 0x66000000);
        }
        if (cr.length() > 0) {
            pSmall.setTextSize(CREDIT * s);
            pSmall.setAlpha(242);
            c.drawText(cr, LEFT * W, 0.905f * H, pSmall);
        }
        if (in.watermark != null && in.watermark.trim().length() > 0) {
            pWm.setTextSize(WM * s);   // r7-perf: shadow above
            pWm.setAlpha(120);
            c.drawText(in.watermark.trim(), W - 0.025f * W, H - 0.035f * H, pWm);
        }

        // 5. fade from / to black
        if (in.fx(Nv152Tpl.FX_FADE)) {
            float a = fade(t, in.dur, FADE_IN, FADE_OUT);
            if (a < 1f) {
                pFill.setShader(null);
                pFill.setColor(Color.BLACK);
                pFill.setAlpha(Math.round((1f - a) * 255));
                c.drawRect(0, 0, W, H, pFill);
            }
        }
    }

    static void coverRect(int bw, int bh, int W, int H, Rect out) {
        if (bw <= 0 || bh <= 0) { out.set(0, 0, 1, 1); return; }
        float sc = Math.max(W / (float) bw, H / (float) bh);
        float sw = W / sc, sh = H / sc;
        int l = Math.round((bw - sw) / 2f), tp = Math.round((bh - sh) / 2f);
        out.set(l, tp, Math.round(l + sw), Math.round(tp + sh));
    }

    private void drawFallback(Canvas c, int W, int H) {
        if (gW != W || gH != H || gTop == null) {
            gW = W; gH = H;
            gTop = new LinearGradient(0, 0, 0, H, new int[]{0xFF2B3A67, 0xFFB9617A, 0xFFF2A65A, 0xFF1A1A24},
                    new float[]{0f, 0.38f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            gGlow = new RadialGradient(W * 0.32f, H * 0.52f, W * 0.45f, new int[]{0x99FFE3A3, 0x00FFE3A3}, null, Shader.TileMode.CLAMP);
        }
        pFill.setShader(gTop);
        pFill.setAlpha(255);
        c.drawRect(0, 0, W, H, pFill);
        pFill.setShader(gGlow);
        c.drawRect(0, 0, W, H, pFill);
        pFill.setShader(null);
    }

    /** Bright-weighted dominant colour of the background, refreshed on a new bitmap or every second of video time. */
    private void updateDom(Bitmap bg, long t) {
        if (bg == domSrc && Math.abs(t - domAt) < 1000) return;
        domSrc = bg;
        domAt = t;
        try {
            if (domBmp == null) { domBmp = Bitmap.createBitmap(32, 18, Bitmap.Config.ARGB_8888); domCv = new Canvas(domBmp); }
            domBmp.eraseColor(0);
            rd2.set(0, 0, 32, 18);
            pBmp.setAlpha(255);
            domCv.drawBitmap(bg, null, rd2, pBmp);
            domBmp.getPixels(domPx, 0, 32, 0, 0, 32, 18);
            dom = tintFrom(domPx, 32 * 18, 0xFFFFD8A8);
        } catch (Throwable ignored) {}
    }

    private void drawCharacter(Canvas c, Nv152Tpl.In in, Bitmap fg, int W, int H, float s) {
        int fw = fg.getWidth(), fh = fg.getHeight();
        if (fw <= 0 || fh <= 0) return;
        float sc = Math.min(FG_H * H / fh, FG_W * W / fw);
        int dw = Math.max(1, Math.round(fw * sc)), dh = Math.max(1, Math.round(fh * sc));
        float right = W - FG_R * W;
        rd.set(right - dw, H - dh, right, H);
        boolean rim = in.fx(Nv152Tpl.FX_RIM);
        if (rim) ensureRim(fg, dw, dh, s);
        if (rim && rimHalo != null) {
            // ALPHA_8 masks are drawn with the paint colour
            pHalo.setColor(withAlpha(dom, 110 / 255f));
            rd2.set(rd.left + haloOff[0] * haloScale, rd.top + haloOff[1] * haloScale,
                    rd.left + haloOff[0] * haloScale + rimHalo.getWidth() * haloScale,
                    rd.top + haloOff[1] * haloScale + rimHalo.getHeight() * haloScale);
            c.drawBitmap(rimHalo, null, rd2, pHalo);
        }
        pBmp.setAlpha(255);
        c.drawBitmap(fg, null, rd, pBmp);
        if (rim && rimEdge != null) {
            pEdge.setColor(withAlpha(lighten(dom), 200 / 255f));
            c.drawBitmap(rimEdge, null, rd, pEdge);
        }
    }

    static int lighten(int c) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        r = r + (255 - r) / 2; g = g + (255 - g) / 2; b = b + (255 - b) / 2;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /**
     * Bakes (once per fg + draw size) the halo (blurred outer alpha, at half resolution) and the lit edge
     * (mask minus the mask shifted down-right → band on the top-left edges, slightly blurred).
     */
    private void ensureRim(Bitmap fg, int dw, int dh, float s) {
        if (fg == rimFor && dw == rimW && dh == rimH && (rimHalo != null || rimEdge != null)) return;
        freeRim();
        rimFor = fg; rimW = dw; rimH = dh;
        Bitmap scaled = null, band = null;
        try {
            // halo at half size
            int hw = Math.max(1, dw / 2), hh = Math.max(1, dh / 2);
            scaled = Bitmap.createScaledBitmap(fg, hw, hh, true);
            Paint bp = new Paint();
            bp.setMaskFilter(new BlurMaskFilter(Math.max(2f, 16f * s), BlurMaskFilter.Blur.NORMAL));
            rimHalo = scaled.extractAlpha(bp, haloOff);
            haloScale = dw / (float) hw;
            scaled.recycle();
            scaled = null;
            // edge band at full draw size
            Bitmap full = Bitmap.createBitmap(dw, dh, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(full);
            Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
            RectF r = new RectF(0, 0, dw, dh);
            cv.drawBitmap(fg, null, r, p);
            float off = Math.max(2f, 7f * s);
            p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
            r.offset(off, off * 0.7f);
            cv.drawBitmap(fg, null, r, p);
            band = full.extractAlpha();
            full.recycle();
            // soften the band a little and keep it inside the original silhouette
            Bitmap soft = Bitmap.createBitmap(dw, dh, Bitmap.Config.ARGB_8888);
            Canvas sc = new Canvas(soft);
            Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
            sp.setMaskFilter(new BlurMaskFilter(Math.max(1.5f, 3f * s), BlurMaskFilter.Blur.NORMAL));
            sp.setColor(Color.WHITE);
            sc.drawBitmap(band, 0, 0, sp);
            Paint keep = new Paint(Paint.FILTER_BITMAP_FLAG);
            keep.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            sc.drawBitmap(fg, null, new RectF(0, 0, dw, dh), keep);
            rimEdge = soft.extractAlpha();
            soft.recycle();
            band.recycle();
            band = null;
        } catch (Throwable e) {
            if (scaled != null) try { scaled.recycle(); } catch (Throwable ignored) {}
            if (band != null) try { band.recycle(); } catch (Throwable ignored) {}
            // out of memory etc. → draw without rim
        }
    }

    private void freeRim() {
        if (rimHalo != null) { try { rimHalo.recycle(); } catch (Throwable ignored) {} rimHalo = null; }
        if (rimEdge != null) { try { rimEdge.recycle(); } catch (Throwable ignored) {} rimEdge = null; }
        rimFor = null; rimW = rimH = -1;
    }

    // ------------------------------------------------------------------ lyrics
    private int cLyrFont = -2;   // r8-tmpl: lyric font in the layout cache key
    private void layout(Nv152Tpl.In in, float font, float max) {
        String[] lines = in.lines;
        int n = lines == null ? 0 : lines.length;
        if (lines == cLines && in.ls == cLs && in.words == cWords && n == cN && font == cFont && max == cMax && in.lyrFont == cLyrFont && lw != null) return;   // r8-tmpl
        cLyrFont = in.lyrFont;
        cLs = in.ls; cWords = in.words;
        cLines = lines; cN = n; cFont = font; cMax = max;
        lw = new String[n][]; lx = new float[n][]; lr = new int[n][]; lww = new float[n][]; llen = new int[n][];
        lsz = new float[n]; lrows = new int[n]; lblock = new int[n];
        int maxWords = 1;
        for (int i = 0; i < n; i++) {
            String[] w = in.words != null && i < in.words.length && in.words[i] != null && in.words[i].length > 0 ? trimWords(in.words[i]) : splitWords(lines[i]);
            lw[i] = w;
            int m = w.length;
            maxWords = Math.max(maxWords, m);
            lx[i] = new float[m]; lr[i] = new int[m]; lww[i] = new float[m]; llen[i] = new int[m];
            // size: shrink up to 72 % to fit one row, else wrap at that size
            pText.setTextSize(font);
            float sp = pText.measureText(" ");
            float tot = 0;
            for (int k = 0; k < m; k++) { lww[i][k] = pText.measureText(w[k]); llen[i][k] = w[k].length(); tot += lww[i][k] + (k > 0 ? sp : 0); }
            float f = 1f;
            if (tot > max) f = Math.max(0.72f, max / tot);
            lsz[i] = font * f;
            for (int k = 0; k < m; k++) lww[i][k] *= f;
            lrows[i] = Math.max(1, wrap(lww[i], m, sp * f, max * 1.002f + 1f, lr[i], lx[i], null)); // tolerance: a line shrunk to exactly max must not wrap
            lblock[i] = blockStart(in.ls, in.le, i, GAP);
        }
        if (prog.length < maxWords) prog = new float[maxWords];
    }

    static String[] trimWords(String[] w) {
        int m = 0;
        for (String x : w) if (x != null && x.trim().length() > 0) m++;
        String[] o = new String[m];
        int k = 0;
        for (String x : w) if (x != null && x.trim().length() > 0) o[k++] = x.trim();
        return o;
    }

    /** Draws the lyric block; returns the visibility (0..1) of the current line. */
    private float drawLyrics(Canvas c, Nv152Tpl.In in, int W, int H, float s, long t) {
        // r8-tmpl: picked lyric font applies to lyric + karaoke paints (default = bold sans)
        android.graphics.Typeface tf = Nv159Tmpl.lyrTypeface(in, Nv159Tmpl.TF_SANS_BOLD);
        pText.setTypeface(tf); pKar.setTypeface(tf);
        pText.setColor(Nv159TmplPure.colOr(in.lyrCol, Color.WHITE));   // r8-tmpl
        float font = FONT * s * in.lyrSize, max = MAXW * W, x0 = LEFT * W, y0 = (LINE_Y + in.lyrY) * H;   // r8-tmpl
        boolean icon = in.fx(Nv152Tpl.FX_ICON);
        if (in.lines == null || in.lines.length == 0 || in.ls == null || in.ls.length < in.lines.length) {
            // no lyrics: title + artist in the lyric style
            float a = clamp01((t - 600) / 600f);
            if (a <= 0f) return 0f;
            String ti = in.title == null ? "" : in.title.trim(), ar = in.artist == null ? "" : in.artist.trim();
            if (!ti.equals(tiCached) || tiFont != font || tiMax != max) {   // r7-perf
                tiCached = ti; tiFont = font; tiMax = max;
                pText.setTextSize(font);
                float tw = pText.measureText(ti);
                tiSize = tw > max ? Math.max(font * 0.55f, font * max / tw) : font;
            }
            pText.setTextSize(tiSize);
            pText.setShadowLayer(10f * s, 0, 3f * s, 0x66000000);
            pText.setAlpha(Math.round(255 * a));
            if (ti.length() > 0) c.drawText(ti, x0, y0, pText);
            if (ar.length() > 0) {
                pText.setTextSize(font * 0.45f);
                pText.setAlpha(Math.round(220 * a));
                c.drawText(ar, x0, y0 + font * 0.7f, pText);
            }
            if (icon) drawDots(c, x0, y0 - font * 1.25f, s, a, 1f);
            return a;
        }
        layout(in, font, max);
        long[] ls = in.ls, le = in.le;
        int n = in.lines.length;
        int cur = lineAt(ls, t);
        if (cur < 0) return 0f;
        if (cur >= n) cur = n - 1;
        long e = lineEnd(ls, le, cur);
        float vis = lineAlpha(ls[cur], e, t, 1, LINE_FO);
        if (vis <= 0.001f) return 0f;
        if (!in.vocal && t > e) return 0f;
        float rowH = 1.12f * lsz[cur];
        // entrance: from the "next" slot when the previous line was still visible, else plain fade
        boolean chained = cur > 0 && ls[cur] - lineEnd(ls, le, cur - 1) < LINE_FO;
        float pIn = easeOut((t - ls[cur]) / (float) SLIDE);
        float nextSlot = cur > 0 ? rowsH(cur - 1, 1.12f * lsz[cur - 1]) + 0.25f * lsz[cur] : 0f;
        float yCur = y0 + (chained ? (1f - pIn) * nextSlot : (1f - pIn) * 0.18f * lsz[cur]);
        float aCur = vis * (chained ? lerp(0.22f, 1f, pIn) : pIn);
        // previous line moving up / out
        if (chained && pIn < 1f) {
            int p = cur - 1;
            float a = 1f - smooth((t - ls[cur]) / 200f); // gone in 200 ms, before it reaches the dots
            float yp = y0 - pIn * (rowsH(p, 1.12f * lsz[p]) + 0.2f * lsz[p]);
            drawLine(c, in, p, x0, yp, a, 1f, s, t, true);
        }
        drawLine(c, in, cur, x0, yCur, aCur, vis, s, t, false);
        // next line waiting faintly below
        if (cur + 1 < n && ls[cur + 1] - e < 1500 && t <= e + LINE_FO) {
            float yn = yCur + rowsH(cur, rowH) + 0.25f * lsz[cur + 1];
            float an = 0.22f * vis * pIn;
            boolean room = yn + (lrows[cur + 1] - 1) * 1.12f * lsz[cur + 1] < 0.84f * H; // never into the credit line
            if (an > 0.01f && room) drawLine(c, in, cur + 1, x0, yn, an, 0f, s, t, false);
        }
        if (icon) {
            int bs = lblock[cur] < 0 ? cur : lblock[cur];
            float pop = easeOutBack((t - ls[bs] + 150) / 320f);
            drawDots(c, x0, Math.min(yCur, y0) - lsz[cur] * 1.18f, s, vis * clamp01((t - ls[bs] + 150) / 200f), Math.max(0.01f, pop));
        }
        return vis;
    }

    private float rowsH(int i, float rowH) {
        if (i < 0 || lrows == null || i >= lrows.length) return rowH;
        return lrows[i] * rowH;
    }

    /**
     * One lyric line at baseline y (first row). fillMode: done = fully filled (outgoing line);
     * fillAlpha 0 = no karaoke (preview).
     */
    private void drawLine(Canvas c, Nv152Tpl.In in, int i, float x0, float y, float a, float fillAlpha, float s, long t, boolean done) {
        if (a <= 0.004f || i < 0 || i >= lw.length) return;
        String[] w = lw[i];
        int m = w.length;
        if (m == 0) return;
        float sz = lsz[i], rowH = 1.12f * sz;
        pText.setTextSize(sz);
        pText.setShadowLayer(10f * s, 0, 3f * s, 0x73000000);
        pText.setColor(Nv159TmplPure.colOr(in.lyrCol, Color.WHITE));   // r8-tmpl
        pText.setAlpha(Math.round(255 * a));
        pKar.setTextSize(sz);
        pKar.setColor(in.accent | 0xFF000000);
        pKar.setAlpha(Math.round(255 * a));
        if (fillAlpha > 0f) {
            long[] ws = in.ws != null && i < in.ws.length ? in.ws[i] : null;
            long[] we = in.we != null && i < in.we.length ? in.we[i] : null;
            if (done) for (int k = 0; k < m; k++) prog[k] = 1f;
            else wordProgress(m, llen[i], ws, we, in.ls[i], lineEnd(in.ls, in.le, i), t, prog);
        }
        float top = -sz * 0.95f, bot = sz * 0.3f;
        for (int k = 0; k < m; k++) {
            float x = x0 + lx[i][k], yy = y + lr[i][k] * rowH;
            c.drawText(w[k], x, yy, pText);
            if (fillAlpha > 0f) {
                float f = prog[k];
                if (f <= 0f) continue;
                if (f >= 1f) c.drawText(w[k], x, yy, pKar);
                else {
                    c.save();
                    c.clipRect(x - 2f * s, yy + top, x + lww[i][k] * f, yy + bot);
                    c.drawText(w[k], x, yy, pKar);
                    c.restore();
                }
            }
        }
    }

    private void drawDots(Canvas c, float x, float y, float s, float a, float sc) {
        if (a <= 0.01f) return;
        float r = 13f * s * sc, gap = 34f * s * sc;
        pFill.setShader(null);
        pFill.setColor(Color.WHITE);
        pFill.setAlpha(Math.round(225 * a));
        c.drawCircle(x + r, y, r, pFill);
        c.drawCircle(x + r + gap, y, r, pFill);
    }

    public void release() {
        freeRim();
        if (domBmp != null) { try { domBmp.recycle(); } catch (Throwable ignored) {} domBmp = null; domCv = null; }
        domSrc = null;
        cLines = null; lw = null; lx = null; lr = null; lww = null; llen = null;
        gTop = gGlow = null; gW = gH = -1;
    }
}
