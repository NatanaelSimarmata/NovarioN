package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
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
 * NovarioN 1.23 C26 "Hujan Sinematik" (16:9, worker r2). Contract: {@link Nv152Tpl.R}.
 *
 * Pipeline per frame (reference 1920×1080, sizes × in.scale). 1.23 r2 fix build (worker tpl, Nova task 8): the background is a
 * COLOUR only (in.bg); the user picture in.a[0] is the "Karakter / adegan" scene placed on the RIGHT; the old full-screen photo /
 * clip background and the foreground PNG layer (in.fg) are gone (Nova's explicit deletion; in.fg is ignored here).
 *  1. colour + soft lifted light behind the scene; in.a[0] cover-cropped into [SX·W, W] with a mild cinematic grade (sat 0.82,
 *     cool tint) + a light wash of the colour; FX_SWAY: slow breathing zoom + float (period = 8 beats, from beats/bpm,
 *     fallback 120 BPM), max ±0.8 % W / ±0.6 % H, ±0.35°;
 *  2. the same picture renders into quarter / 1/8 / 1/16 / 1/32 resolution buffers (reused, no per-frame allocation):
 *     they feed the centre→left blur, the bloom and the rain refraction;
 *  3. FX_DOF: blur increasing from the centre to the left (1/8 buffer from B1A→B1B, 1/16 buffer from B2A→B2B, each one
 *     saveLayer limited to the left part + DST_IN gradient); then the scene fades into the colour (FA→FB, always),
 *     a darker colour edge on the far left and a top shade;
 *  5. FX_BLOOM: highlights (threshold colour matrix) of the 1/16 + 1/32 buffers screened on top; pulses on beats,
 *     stronger with energy and when no vocal is active (drop);
 *  6. FX_RAIN: ~110 static drops + 9 sliding drops with trails, deterministic from seed + t; every drop shows the scene
 *     flipped and minified through a BitmapShader (fake refraction) plus a baked rim/specular sprite;
 *  7. header (title bold + artist) top-left, lyrics middle-left with soft shadow + glow, per-line fade (word reveal when
 *     word timing exists), hidden when in.vocal == false; watermark (cursive) bottom-right; FX_FADE from/to black.
 */
public final class Nv152TpRain implements Nv152Tpl.R {
    public Nv152TpRain() {
        Typeface cond = Typeface.create("sans-serif-condensed", Typeface.BOLD);
        pTitle.setTypeface(cond);
        pTitle.setColor(Color.WHITE);
        pArtist.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        pArtist.setColor(Color.WHITE);
        pLyric.setTypeface(cond);
        pLyric.setColor(Color.WHITE);
        pGlow.setTypeface(cond);
        pGlow.setColor(Color.WHITE);
        pWm.setTypeface(Typeface.create("cursive", Typeface.NORMAL));
        pWm.setColor(Color.WHITE);
        pWm.setTextAlign(Paint.Align.RIGHT);
        ColorMatrix g = new ColorMatrix();
        g.setSaturation(0.82f);
        ColorMatrix tint = new ColorMatrix(new float[]{
                0.94f, 0, 0, 0, 0,
                0, 0.99f, 0, 0, 0,
                0, 0, 1.07f, 0, 6,
                0, 0, 0, 1, 0});
        g.postConcat(tint);
        pBg.setColorFilter(new ColorMatrixColorFilter(g));
        // highlight threshold for bloom: out = 2.6·in − 390 (≈ keeps > 150/255)
        pBloom.setColorFilter(new ColorMatrixColorFilter(new float[]{
                2.6f, 0, 0, 0, -390,
                0, 2.6f, 0, 0, -390,
                0, 0, 2.6f, 0, -380,
                0, 0, 0, 1, 0}));
        pBloom.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
        pMask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
    }

    public String id() { return Nv152Tpl.RAIN; }
    public int[] aspect() { return new int[]{16, 9}; }
    public long defaults() {
        return (1L << Nv152Tpl.FX_RAIN) | (1L << Nv152Tpl.FX_BLOOM) | (1L << Nv152Tpl.FX_SWAY) | (1L << Nv152Tpl.FX_DOF) | (1L << Nv152Tpl.FX_FADE);
    }

    static final float TEXT_X = 0.06f, LYR_Y = 0.50f, LYR_MAXW = 0.40f;
    /** 1.23 r2 (task 8) composition, same constants as qa153/tpl/proto_rain153.py: scene region start, blur ramps, fade into colour. */
    static final float SX = 0.30f, B1A = 0.66f, B1B = 0.50f, B2A = 0.56f, B2B = 0.36f, FA = 0.52f, FB = 0.33f;
    public static final int DEF_BG = 0xFF33424E;
    static final float TITLE = 52f, ARTIST = 27f, LYRIC = 56f, WM = 44f;
    static final int N_STATIC = 110, N_RUN = 9;
    static final long FADE_IN = 900, FADE_OUT = 1200, L_FI = 350, L_FO = 450;

    private final Paint pBmp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pBg = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pBloom = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint pDrop = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pSprite = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pTitle = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pArtist = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pLyric = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pGlow = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pWm = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Matrix mBg = new Matrix(), mFg = new Matrix(), mSh = new Matrix(), mTmp = new Matrix();
    private final Rect rs = new Rect();
    private final RectF rd = new RectF();

    // buffers
    private int bW = -1, bH = -1;
    private Bitmap q1, q2, q3, q4;           // 1/4, 1/8, 1/16, 1/32
    private Canvas c1, c2, c3, c4;
    private BitmapShader refr;
    private Shader shLeft, shTop, shCol, shLight, shM1, shM2;
    private int shFor = 0;                  // colour the colour shaders were built for
    private final Paint pMask = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Bitmap sprite, trail;

    // lyric cache
    private String[] cLines;
    private String[][] cWords;
    private float cSize = -1f;
    private int cLyrFont = -2;   // r8-tmpl
    private String[][] lw;
    private float[][] lx, lww;
    private int[][] lr;
    private int[] lrows;
    private float[] alphaW = new float[64];
    // r7-perf: drop life/phase precomputed per seed (was 2 rnd per drop per frame), header fit sizes
    // cached per title/artist/scale, shadow layers set once per scale.
    private long dropSeed = Long.MIN_VALUE;
    private final float[] dropL = new float[N_STATIC], dropPhase = new float[N_STATIC];
    private final float[] runP = new float[N_RUN], runPhase = new float[N_RUN];
    private String fitTi, fitAr; private float fitS = -1f, fitTiSz, fitArSz;
    private float shadowS = -1f;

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
        Bitmap bg = in.a != null && in.a.length > 0 ? in.a[0] : null;   // 1.23 r2: the scene (right side)
        if (bg != null && bg.isRecycled()) bg = null;
        int col = (in.bg >>> 24) == 0 ? DEF_BG : (in.bg | 0xFF000000);
        ensureBuffers(W, H, s);
        ensureColour(col, W, H);

        // sway transform (screen space, around the centre)
        float period = beatPeriod(in.beats, in.bpm) * 8f;
        float ph = (t - in.partStart) / period * (float) (2 * Math.PI);
        float zoom = 1.045f, dx = 0, dy = 0, rot = 0;
        if (in.fx(Nv152Tpl.FX_SWAY)) {
            zoom = 1.045f + 0.012f * (float) Math.sin(ph * 0.5f);
            dx = 0.008f * W * (float) Math.sin(ph);
            dy = 0.006f * H * (float) Math.sin(ph * 0.73f + 1.3f);
            rot = 0.35f * (float) Math.sin(ph * 0.41f + 0.7f);
        }

        // 1. colour + light + scene on the right (+ the same into the small buffers)
        if (bg != null) {
            sceneMatrix(bg.getWidth(), bg.getHeight(), W, H, mBg);
            float pcx = (SX * W + W) / 2f;
            mBg.postScale(zoom, zoom, pcx, H / 2f);
            mBg.postRotate(rot, pcx, H / 2f);
            mBg.postTranslate(dx, dy);
        }
        base(c, W, H, col, bg);
        // r7-perf: the quarter-size scene + blur pyramid only feed rain refraction / DOF / bloom.
        boolean needQ = in.fx(Nv152Tpl.FX_RAIN) || in.fx(Nv152Tpl.FX_BLOOM) || (bg != null && in.fx(Nv152Tpl.FX_DOF));
        if (q1 != null && needQ) {
            c1.save();
            c1.scale(q1.getWidth() / (float) W, q1.getHeight() / (float) H);
            base(c1, W, H, col, bg);
            c1.restore();
            downscale();
        }

        // 2. blur increasing from the centre to the left (depth), then the scene melts into the colour
        if (bg != null && in.fx(Nv152Tpl.FX_DOF) && q2 != null && q3 != null) {
            blurBand(c, q2, shM1, B1A * W, H);
            blurBand(c, q3, shM2, B2A * W, H);
        }
        pFill.setAlpha(255);
        pFill.setShader(shCol);
        c.drawRect(0, 0, FA * W + 2, H, pFill);

        // 3. far-left colour edge + top shade
        pFill.setShader(shLeft);
        c.drawRect(0, 0, W * 0.2f + 2, H, pFill);
        pFill.setShader(shTop);
        c.drawRect(0, 0, W, H * 0.3f, pFill);
        pFill.setShader(null);

        // 4. bloom
        if (in.fx(Nv152Tpl.FX_BLOOM) && q3 != null) {
            float pulse = beatPulse(in.beats, t, in.partStart, in.bpm, 220f);
            float en = in.energy > 0f ? clamp01(in.energy) : 0.5f;
            boolean drop = !in.vocal && en > 0.45f;
            float k = 0.22f + pulse * (0.20f + 0.35f * en) * (drop ? 1.7f : 1f) + (drop ? 0.12f : 0f);
            k = Math.min(0.95f, k);
            rd.set(0, 0, W, H);
            pBloom.setAlpha(Math.round(255 * k));
            c.drawBitmap(q4, null, rd, pBloom);
            pBloom.setAlpha(Math.round(255 * k * 0.6f));
            c.drawBitmap(q3, null, rd, pBloom);
        }

        // 5. rain on glass
        if (in.fx(Nv152Tpl.FX_RAIN) && refr != null && sprite != null) drawRain(c, in, W, H, s, t);

        // 6. header
        String ti = in.title == null ? "" : in.title.trim(), ar = in.artist == null ? "" : in.artist.trim();
        float hx = TEXT_X * W;
        if (shadowS != s) {   // r7-perf
            shadowS = s;
            pTitle.setShadowLayer(12f * s, 0, 0, 0x88FFFFFF);
            pArtist.setShadowLayer(6f * s, 0, 1f * s, 0x99000000);
            pWm.setShadowLayer(4f * s, 0, 1f * s, 0x55000000);
            pGlow.setShadowLayer(16f * s, 0, 0, 0xB3FFFFFF);
            pLyric.setShadowLayer(9f * s, 0, 3f * s, 0xB0000000);
        }
        if (!ti.equals(fitTi) || !ar.equals(fitAr) || fitS != s) {
            fitTi = ti; fitAr = ar; fitS = s;
            fitTiSz = ti.length() > 0 ? fitSize(pTitle, ti, TITLE * s, 0.5f * W) : TITLE * s;
            fitArSz = ar.length() > 0 ? fitSize(pArtist, ar, ARTIST * s, 0.5f * W) : ARTIST * s;
        }
        if (ti.length() > 0) {
            pTitle.setTextSize(fitTiSz);
            pTitle.setAlpha(245);
            c.drawText(ti, hx, 0.095f * H, pTitle);
        }
        if (ar.length() > 0) {
            pArtist.setTextSize(fitArSz);
            pArtist.setAlpha(225);
            c.drawText(ar, hx, 0.095f * H + 40f * s, pArtist);
        }

        // 7. lyrics
        drawLyrics(c, in, W, H, s, t);

        // 8. watermark
        if (in.watermark != null && in.watermark.trim().length() > 0) {
            pWm.setTextSize(WM * s);   // r7-perf: shadow set with shadowS above
            pWm.setAlpha(105);
            c.drawText(in.watermark.trim(), W - 0.022f * W, H - 0.035f * H, pWm);
        }

        // 9. fade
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

    static float fitSize(Paint p, String s, float size, float max) {
        p.setTextSize(size);
        float w = p.measureText(s);
        return w > max ? Math.max(size * 0.6f, size * max / w) : size;
    }

    static void coverMatrix(int bw, int bh, int W, int H, Matrix m) {
        m.reset();
        if (bw <= 0 || bh <= 0) return;
        float sc = Math.max(W / (float) bw, H / (float) bh);
        m.setScale(sc, sc);
        m.postTranslate((W - bw * sc) / 2f, (H - bh * sc) / 2f);
    }

    /** Scene cover-cropped into the right region [SX·W, W] × [0, H] (1.23 r2 task 8). */
    static void sceneMatrix(int bw, int bh, int W, int H, Matrix m) {
        m.reset();
        if (bw <= 0 || bh <= 0) return;
        float rw = W * (1f - SX), sc = Math.max(rw / (float) bw, H / (float) bh);
        m.setScale(sc, sc);
        m.postTranslate(SX * W + (rw - bw * sc) / 2f, (H - bh * sc) / 2f);
    }

    /** Colour, lifted light behind the scene, the graded scene (mBg) and a light colour wash over it. */
    private void base(Canvas c, int W, int H, int col, Bitmap scene) {
        c.drawColor(col);
        pFill.setShader(shLight);
        pFill.setAlpha(255);
        c.drawRect(0, 0, W, H, pFill);
        pFill.setShader(null);
        if (scene != null) {
            c.drawBitmap(scene, mBg, pBg);
            pFill.setColor(col);
            pFill.setAlpha(0x22);
            c.drawRect(SX * W - 0.05f * W, 0, W, H, pFill);
            pFill.setAlpha(255);
        }
    }

    /** One blur step: the blurred buffer over [0, right], faded by the mask gradient (opaque on the left). */
    private void blurBand(Canvas c, Bitmap q, Shader mask, float right, int H) {
        rd.set(0, 0, right, H);
        int sc = c.saveLayer(rd, null);
        rd.set(0, 0, bW, H);
        pBmp.setAlpha(255);
        c.drawBitmap(q, null, rd, pBmp);
        pMask.setShader(mask);
        c.drawRect(0, 0, right, H, pMask);
        c.restoreToCount(sc);
    }

    /** Shaders that depend on the background colour (rebuilt when the colour or the size changes). */
    private void ensureColour(int col, int W, int H) {
        if (col == shFor && shCol != null && W == bW && H == bH) return;
        shFor = col;
        int c0 = col & 0x00FFFFFF;
        shCol = new LinearGradient(FB * W, 0, FA * W, 0, new int[]{0xFF000000 | c0, 0xB0000000 | c0, 0x00000000 | c0},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        int dk = scaleRgb(col, 0.62f) & 0x00FFFFFF;
        shLeft = new LinearGradient(0, 0, W * 0.2f, 0, new int[]{0xCC000000 | dk, 0x00000000 | dk}, null, Shader.TileMode.CLAMP);
        int li = liftRgb(col) & 0x00FFFFFF;
        shLight = new RadialGradient(W * 0.80f, H * 0.18f, W * 0.48f, new int[]{0x99000000 | li, 0x33000000 | li, 0x00000000 | li},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        shM1 = new LinearGradient(B1B * W, 0, B1A * W, 0, 0xFF000000, 0x00000000, Shader.TileMode.CLAMP);
        shM2 = new LinearGradient(B2B * W, 0, B2A * W, 0, 0xFF000000, 0x00000000, Shader.TileMode.CLAMP);
    }

    static int scaleRgb(int c, float k) {
        int r = Math.round(((c >> 16) & 255) * k), g = Math.round(((c >> 8) & 255) * k), b = Math.round((c & 255) * k);
        return 0xFF000000 | (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
    }

    /** Lighter version of the colour for the light behind the scene (×1.6 + 30, like the prototype). */
    static int liftRgb(int c) {
        int r = Math.round(((c >> 16) & 255) * 1.6f + 30), g = Math.round(((c >> 8) & 255) * 1.6f + 30), b = Math.round((c & 255) * 1.6f + 30);
        return 0xFF000000 | (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
    }

    private void ensureBuffers(int W, int H, float s) {
        if (W == bW && H == bH && q1 != null) return;
        freeBuffers();
        bW = W; bH = H;
        try {
            q1 = Bitmap.createBitmap(Math.max(4, W / 4), Math.max(4, H / 4), Bitmap.Config.ARGB_8888);
            q2 = Bitmap.createBitmap(Math.max(2, W / 8), Math.max(2, H / 8), Bitmap.Config.ARGB_8888);
            q3 = Bitmap.createBitmap(Math.max(2, W / 16), Math.max(2, H / 16), Bitmap.Config.ARGB_8888);
            q4 = Bitmap.createBitmap(Math.max(2, W / 32), Math.max(2, H / 32), Bitmap.Config.ARGB_8888);
            c1 = new Canvas(q1); c2 = new Canvas(q2); c3 = new Canvas(q3); c4 = new Canvas(q4);
            refr = new BitmapShader(q1, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            pDrop.setShader(refr);
        } catch (Throwable e) {
            freeBuffers();
        }
        shTop = new LinearGradient(0, 0, 0, H * 0.3f, new int[]{0x8C03060C, 0x0003060C}, null, Shader.TileMode.CLAMP);
        shCol = null;   // colour shaders follow the new size
        makeSprites();
    }

    /** q1 → q2 → q3 → q4, each a 2× bilinear step (box-like average) — cheap blur pyramid. */
    private void downscale() {
        q2.eraseColor(Color.BLACK); q3.eraseColor(Color.BLACK); q4.eraseColor(Color.BLACK);
        rd.set(0, 0, q2.getWidth(), q2.getHeight());
        c2.drawBitmap(q1, null, rd, pBmp);
        rd.set(0, 0, q3.getWidth(), q3.getHeight());
        c3.drawBitmap(q2, null, rd, pBmp);
        rd.set(0, 0, q4.getWidth(), q4.getHeight());
        c4.drawBitmap(q3, null, rd, pBmp);
    }

    /** Drop rim/specular sprite (64 px) and trail sprite (8×128), baked once. */
    private void makeSprites() {
        try {
            int S = 64;
            sprite = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(sprite);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            float r = S / 2f;
            // dark lower rim (shadow of the drop on the glass)
            p.setShader(new RadialGradient(r, r * 0.9f, r, new int[]{0x00000000, 0x00000000, 0x66000000, 0x00000000},
                    new float[]{0f, 0.72f, 0.93f, 1f}, Shader.TileMode.CLAMP));
            cv.drawCircle(r, r, r, p);
            // bright upper-left edge
            p.setShader(new RadialGradient(r * 1.1f, r * 1.15f, r, new int[]{0x00FFFFFF, 0x00FFFFFF, 0x55FFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.78f, 0.95f, 1f}, Shader.TileMode.CLAMP));
            cv.drawCircle(r, r, r, p);
            // specular dot
            p.setShader(new RadialGradient(r * 0.68f, r * 0.62f, r * 0.22f, new int[]{0xE6FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            cv.drawCircle(r * 0.68f, r * 0.62f, r * 0.22f, p);
            trail = Bitmap.createBitmap(8, 128, Bitmap.Config.ARGB_8888);
            Canvas tv = new Canvas(trail);
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
            tp.setShader(new LinearGradient(0, 0, 0, 128, new int[]{0x00FFFFFF, 0x1FFFFFFF, 0x38FFFFFF}, new float[]{0f, 0.7f, 1f}, Shader.TileMode.CLAMP));
            tv.drawRoundRect(new RectF(1, 0, 7, 128), 3, 3, tp);
        } catch (Throwable e) {
            sprite = null; trail = null;
        }
    }

    // ------------------------------------------------------------------ rain
    private void drawRain(Canvas c, Nv152Tpl.In in, int W, int H, float s, long t) {
        long seed = in.seed;
        if (seed != dropSeed) {   // r7-perf
            dropSeed = seed;
            for (int i = 0; i < N_STATIC; i++) { dropL[i] = 6000f + 8000f * rnd(seed, i * 11 + 1); dropPhase[i] = rnd(seed, i * 11 + 2) * dropL[i]; }
            for (int j = 0; j < N_RUN; j++) { runP[j] = 2600f + 3800f * rnd(seed, 5000 + j * 13); runPhase[j] = rnd(seed, 5001 + j * 13) * runP[j]; }
        }
        float qx = q1.getWidth() / (float) W, qy = q1.getHeight() / (float) H;
        pSprite.setAlpha(255);
        // static drops: each lives L ms, appears (grow 400 ms), fades out (300 ms), respawns elsewhere
        for (int i = 0; i < N_STATIC; i++) {
            float L = dropL[i];
            float phase = dropPhase[i];
            long gen = (long) Math.floor((t + phase) / L);
            float local = (t + phase) - gen * L;
            long k = i * 131L + gen * 7919L;
            float x = rnd(seed, k + 3) * W, y = rnd(seed, k + 4) * H;
            float u = rnd(seed, k + 5);
            float r = (3.5f + 12f * u * u) * s;
            float a = clamp01(local / 400f) * clamp01((L - local) / 300f);
            if (a <= 0.02f) continue;
            r *= 0.6f + 0.4f * clamp01(local / 400f);
            drop(c, x, y, r, r * 1.08f, a, qx, qy);
        }
        // sliding drops with trails
        for (int j = 0; j < N_RUN; j++) {
            float P = runP[j];
            float phase = runPhase[j];
            long gen = (long) Math.floor((t + phase) / P);
            float p = ((t + phase) - gen * P) / P; // 0..1
            long k = 9000L + j * 97L + gen * 6007L;
            float x0 = (0.04f + 0.92f * rnd(seed, k)) * W;
            float y0 = -0.1f * H + rnd(seed, k + 1) * 0.35f * H;
            float len = (0.7f + 0.6f * rnd(seed, k + 2)) * H;
            float wob = rnd(seed, k + 3) * 6.28f;
            // stick–slip: monotonic (derivative 1 + 0.785·cos > 0)
            float f = p + 0.025f * (float) Math.sin(p * 31.4f + wob);
            float y = y0 + len * f;
            float x = x0 + 0.004f * W * (float) Math.sin(p * 9f + wob);
            float r = (7f + 6f * rnd(seed, k + 4)) * s;
            float a = clamp01(p / 0.08f) * clamp01((1f - p) / 0.12f);
            if (a <= 0.02f) continue;
            // trail
            if (trail != null) {
                float ty = Math.max(y0, y - 0.32f * H);
                rd.set(x - r * 0.33f, ty, x + r * 0.33f, y);
                pSprite.setAlpha(Math.round(255 * a));
                c.drawBitmap(trail, null, rd, pSprite);
                // little droplets left behind
                for (int d = 0; d < 4; d++) {
                    float fy = y - (0.05f + 0.07f * d) * H * (0.6f + 0.8f * rnd(seed, k + 10 + d));
                    if (fy < y0) continue;
                    float dr = r * (0.22f + 0.12f * rnd(seed, k + 20 + d));
                    drop(c, x + (rnd(seed, k + 30 + d) - 0.5f) * r * 0.6f, fy, dr, dr, a * 0.9f, qx, qy);
                }
            }
            drop(c, x, y, r, r * 1.25f, a, qx, qy);
        }
        pSprite.setAlpha(255);
    }

    /** One drop: scene flipped + minified ×3 around the drop through the refraction shader, then rim sprite. */
    private void drop(Canvas c, float x, float y, float rx, float ry, float a, float qx, float qy) {
        // bitmap (q1) px b → screen: P = b / q; u = x + (P − x)·(−1/3)
        mSh.setScale(1f / qx, 1f / qy);
        mSh.postTranslate(-x, -y);
        mSh.postScale(-1f / 3f, -1f / 3f);
        mSh.postTranslate(x, y);
        refr.setLocalMatrix(mSh);
        pDrop.setAlpha(Math.round(235 * a));
        rd.set(x - rx, y - ry, x + rx, y + ry);
        c.drawOval(rd, pDrop);
        pSprite.setAlpha(Math.round(255 * a));
        c.drawBitmap(sprite, null, rd, pSprite);
    }

    // ------------------------------------------------------------------ lyrics
    private void layout(Nv152Tpl.In in, float size, float max) {
        String[] lines = in.lines;
        if (lines == cLines && in.words == cWords && size == cSize && in.lyrFont == cLyrFont && lw != null) return;   // r8-tmpl
        cLyrFont = in.lyrFont;
        cWords = in.words;
        cLines = lines; cSize = size;
        int n = lines.length;
        lw = new String[n][]; lx = new float[n][]; lww = new float[n][]; lr = new int[n][]; lrows = new int[n];
        pLyric.setTextSize(size);
        float sp = pLyric.measureText(" ");
        int maxW = 1;
        for (int i = 0; i < n; i++) {
            String[] w = in.words != null && i < in.words.length && in.words[i] != null && in.words[i].length > 0
                    ? Nv152TpKar.trimWords(in.words[i]) : splitWords(lines[i]);
            lw[i] = w;
            int m = w.length;
            maxW = Math.max(maxW, m);
            lx[i] = new float[m]; lww[i] = new float[m]; lr[i] = new int[m];
            for (int k = 0; k < m; k++) lww[i][k] = pLyric.measureText(w[k]);
            lrows[i] = Math.max(1, wrap(lww[i], m, sp, max, lr[i], lx[i], null));
        }
        if (alphaW.length < maxW) alphaW = new float[maxW];
    }

    private void drawLyrics(Canvas c, Nv152Tpl.In in, int W, int H, float s, long t) {
        if (!in.lyrOn) return;   // r8-tmpl: shared lyric on/off
        if (in.lines == null || in.lines.length == 0 || in.ls == null || in.ls.length < in.lines.length) return;
        if (!in.vocal) return; // instrumental / drop: lyrics hidden
        // r8-tmpl: picked lyric font/colour (default condensed bold white)
        android.graphics.Typeface tf = Nv159Tmpl.lyrTypeface(in, Nv159Tmpl.TF_COND_BOLD);
        pLyric.setTypeface(tf); pGlow.setTypeface(tf);
        pLyric.setColor(Nv159TmplPure.colOr(in.lyrCol, Color.WHITE));
        pGlow.setColor(Nv159TmplPure.colOr(in.lyrCol, Color.WHITE));
        float size = LYRIC * s * in.lyrSize, max = LYR_MAXW * W;   // r8-tmpl size
        layout(in, size, max);
        int cur = lineAt(in.ls, t);
        if (cur < 0 || cur >= lw.length) return;
        long st = in.ls[cur];
        // the previous line, when it ran straight into this one, fades out quickly while drifting up
        if (cur > 0 && st - lineEnd(in.ls, in.le, cur - 1) < L_FO) {
            float pa = 1f - clamp01((t - st) / 260f);
            if (pa > 0.01f) drawLine(c, in, cur - 1, W, H, s, t, pa, -easeOut((t - st) / 260f) * 18f * s, true);
        }
        float a = lineAlpha(st, lineEnd(in.ls, in.le, cur), t, L_FI, L_FO);
        if (a <= 0.01f) return;
        float rise = (1f - easeOut((t - st) / (float) L_FI)) * 14f * s;
        drawLine(c, in, cur, W, H, s, t, a, rise, false);
    }

    private void drawLine(Canvas c, Nv152Tpl.In in, int i, int W, int H, float s, long t, float a, float yOff, boolean done) {
        String[] w = lw[i];
        int m = w.length;
        if (m == 0) return;
        float size = cSize, rowH = size * 1.22f;
        float y = (LYR_Y + in.lyrY) * H - (lrows[i] - 1) * rowH / 2f + size * 0.35f + yOff;   // r8-tmpl position
        float x0 = TEXT_X * W;
        long[] ws = in.ws != null && i < in.ws.length ? in.ws[i] : null;
        long[] we = in.we != null && i < in.we.length ? in.we[i] : null;
        boolean timed = !done && wordTimed(ws, we, m);
        for (int k = 0; k < m; k++) alphaW[k] = timed ? smooth((t - ws[k] + 60) / 220f) : 1f;
        pGlow.setTextSize(size);   // r7-perf: shadows set once per scale in draw0
        pLyric.setTextSize(size);
        for (int k = 0; k < m; k++) {
            float aa = a * alphaW[k];
            if (aa <= 0.01f) continue;
            float x = x0 + lx[i][k], yy = y + lr[i][k] * rowH;
            pGlow.setAlpha(Math.round(90 * aa));
            c.drawText(w[k], x, yy, pGlow);
            pLyric.setAlpha(Math.round(250 * aa));
            c.drawText(w[k], x, yy, pLyric);
        }
    }

    private void freeBuffers() {
        Bitmap[] all = {q1, q2, q3, q4, sprite, trail};
        for (Bitmap b : all) if (b != null) try { b.recycle(); } catch (Throwable ignored) {}
        q1 = q2 = q3 = q4 = sprite = trail = null;
        c1 = c2 = c3 = c4 = null;
        refr = null;
        pDrop.setShader(null);
        bW = bH = -1;
    }

    public void release() {
        freeBuffers();
        shCol = null; shFor = 0;
        cLines = null; lw = null; lx = null; lww = null; lr = null;
    }
}
