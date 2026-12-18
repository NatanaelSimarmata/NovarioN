package com.novarion.app.nv;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;

/**
 * NovarioN 1.09 vc46 worker "ex": one Spotify-style picture card (Jelajahi moods + genres).
 * Rounded card; category colour block on the left (~28 %); the cover of the category's first YouTube Music playlist on
 * the right, duotone-tinted with the category colour and gradient-blended into the block; bold name top-left.
 * No cover (yet / offline / none) = colour gradient + an own vector icon. Cover fades in when it arrives.
 */
final class Nv146ExCard extends View {
    final Nv146Ex.Spec spec;
    Bitmap bmp;
    float imgA;           // 0..1 fade-in of the cover
    boolean requested;
    long retryAt;        // after a failed lookup (offline / nothing found): next try not before this time

    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pImg = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pBlend = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pIcon = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect src = new Rect();
    private final RectF dst = new RectF();
    private final Path path = new Path();
    private LinearGradient blendShader, bgShader;
    private int shaderW = -1;
    private String shownName;

    Nv146ExCard(Context c, Nv146Ex.Spec s) {
        super(c);
        spec = s;
        pImg.setColorFilter(new ColorMatrixColorFilter(Nv146ExPure.duotone(s.color)));
        pText.setColor(0xFFFFFFFF);
        pText.setTypeface(Typeface.DEFAULT_BOLD);
        pText.setTextSize(dp(13f));   // r22 task 12: sized per card width in onDraw (3 columns)
        pText.setShadowLayer(dp(3), 0, dp(1), 0x59000000);
        pIcon.setColor(0x47FFFFFF);
        pIcon.setStyle(Paint.Style.FILL);
        setClipToOutline(true);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(14)); }
        });
        setClickable(true);
        setFocusable(true);
        setContentDescription(Nv105T.f("ex146_cd", s.name()));
    }

    float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        float widthDp = w / getResources().getDisplayMetrics().density;
        setMeasuredDimension(w, Math.round(w * Nv177ThemePure.cardRatio(widthDp)));   // r22 task 12
    }

    void setBitmap(Bitmap b, boolean animate) {
        if (b == null || b == bmp) return;
        bmp = b;
        if (!animate) { imgA = 1f; invalidate(); return; }
        imgA = 0f;
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(260);
        va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) { imgA = (Float) a.getAnimatedValue(); invalidate(); }
        });
        va.start();
    }

    /** Re-read the name (mood English names arrive a little later -> Indonesian name may change). */
    void refreshName() {
        String n = spec.name();
        if (n != null && !n.equals(shownName)) { invalidate(); setContentDescription(Nv105T.f("ex146_cd", n)); }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: animate().scaleX(0.965f).scaleY(0.965f).setDuration(90).start(); break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: animate().scaleX(1f).scaleY(1f).setDuration(140).start(); break;
            default: break;
        }
        return super.onTouchEvent(e);
    }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        int col = spec.color;
        float split = w * 0.28f;
        if (shaderW != w) {
            shaderW = w;
            bgShader = new LinearGradient(0, 0, w, h, col, Nv146ExPure.darker(col, 0.72f), Shader.TileMode.CLAMP);
            // blend: solid colour at the block edge -> transparent ~40 % into the image
            blendShader = new LinearGradient(split - 1, 0, split + (w - split) * 0.42f, 0, col, col & 0x00FFFFFF, Shader.TileMode.CLAMP);
        }
        // 1. base: colour gradient (fallback look; also visible under the fading-in cover)
        pFill.setShader(bgShader);
        c.drawRect(0, 0, w, h, pFill);
        pFill.setShader(null);

        float a = bmp == null ? 0f : imgA;
        // 2. fallback icon (fades out while the cover fades in)
        if (a < 1f) drawIcon(c, w, h, 1f - a);
        // 3. cover, tinted, right side, centre-crop
        if (a > 0f && !bmp.isRecycled()) {
            float dw = w - split, dh = h;
            int bw = bmp.getWidth(), bh = bmp.getHeight();
            float scale = Math.max(dw / bw, dh / bh);
            int sw = Math.round(dw / scale), sh = Math.round(dh / scale);
            int sx = (bw - sw) / 2, sy = (bh - sh) / 2;
            src.set(sx, sy, sx + sw, sy + sh);
            dst.set(split, 0, w, h);
            pImg.setAlpha(Math.round(255 * a));
            c.drawBitmap(bmp, src, dst, pImg);
            // solid block left + gradient blend into the image
            pFill.setColor(col);
            pFill.setAlpha(Math.round(255 * a));
            c.drawRect(0, 0, split, h, pFill);
            pFill.setAlpha(255);
            pBlend.setShader(blendShader);
            pBlend.setAlpha(Math.round(255 * a));
            c.drawRect(split - 1, 0, w, h, pBlend);
        }
        // 239 Nova 21:13: gambar kartu mood/genre versi bubble kaca
        // pada Jumlah kaca Tinggi: cembung, tepi terang tebal, kilau
        // diagonal + sorotan atas; gambar dan teks tetap jelas.
        boolean bubble239 = false;
        try { bubble239 = Nv174Ui.glassAmtMode() == 0; } catch (Throwable ignored) {}
        if (bubble239) {
            float rr = dp(14);
            RectF card239 = new RectF(0, 0, w, h);
            Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
            // cembung: sorotan atas memudar ke tengah
            bp.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{0x59FFFFFF, 0x1AFFFFFF, 0x00000000, 0x26000000},
                    new float[]{0f, 0.32f, 0.62f, 1f}, Shader.TileMode.CLAMP));
            c.drawRoundRect(card239, rr, rr, bp);
            // kilau diagonal
            bp.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{0x40FFFFFF, 0x00FFFFFF, 0x14FFFFFF},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            c.drawRoundRect(card239, rr, rr, bp);
            bp.setShader(null);
            // sorotan elips atas
            bp.setColor(0x4DFFFFFF);
            c.drawOval(new RectF(w * 0.06f, h * 0.04f, w * 0.62f, h * 0.34f), bp);
            // tepi terang tebal + garis dalam halus
            bp.setStyle(Paint.Style.STROKE);
            bp.setStrokeWidth(dp(2.2f)); bp.setColor(0xD9FFFFFF);
            c.drawRoundRect(new RectF(dp(1.1f), dp(1.1f), w - dp(1.1f), h - dp(1.1f)), rr, rr, bp);
            bp.setStrokeWidth(dp(1f)); bp.setColor(0x66FFFFFF);
            c.drawRoundRect(new RectF(dp(3.2f), dp(3.2f), w - dp(3.2f), h - dp(3.2f)), rr, rr, bp);
        }
        // 4. name, bold, top-left
        String n = spec.name();
        shownName = n;
        if (n != null) {
            float widthDp = w / getResources().getDisplayMetrics().density;
            pText.setTextSize(dp(Nv177ThemePure.cardTextSp(widthDp)));   // r22 task 12: readable at 3 columns
            float pad = dp(Nv177ThemePure.cardPadDp(widthDp));
            CharSequence t = TextUtils.ellipsize(n, new android.text.TextPaint(pText), w - pad * 2, TextUtils.TruncateAt.END);
            c.drawText(t, 0, t.length(), pad, pad - pText.ascent(), pText);
        }
    }

    /** Own NovarioN vector icons, bottom-right, rotated like Spotify's tilted art. */
    private void drawIcon(Canvas c, int w, int h, float alpha) {
        float s = h * 0.58f;
        float cx = w - s * 0.52f, cy = h - s * 0.42f;
        pIcon.setAlpha(Math.round(0x47 * alpha));
        c.save();
        c.rotate(18f, cx, cy);
        float r = s / 2f;
        path.reset();
        switch (spec.icon) {
            case Nv146ExPure.IC_MOON: {
                path.addCircle(cx, cy, r * 0.8f, Path.Direction.CW);
                Path cut = new Path();
                cut.addCircle(cx + r * 0.38f, cy - r * 0.28f, r * 0.68f, Path.Direction.CW);
                path.op(cut, Path.Op.DIFFERENCE);
                break;
            }
            case Nv146ExPure.IC_HEART: {
                float k = r * 0.85f;
                path.moveTo(cx, cy + k * 0.85f);
                path.cubicTo(cx - k * 1.5f, cy - k * 0.1f, cx - k * 0.6f, cy - k * 1.15f, cx, cy - k * 0.4f);
                path.cubicTo(cx + k * 0.6f, cy - k * 1.15f, cx + k * 1.5f, cy - k * 0.1f, cx, cy + k * 0.85f);
                path.close();
                break;
            }
            case Nv146ExPure.IC_BOLT: {
                float k = r * 0.9f;
                path.moveTo(cx + k * 0.15f, cy - k);
                path.lineTo(cx - k * 0.55f, cy + k * 0.12f);
                path.lineTo(cx - k * 0.02f, cy + k * 0.12f);
                path.lineTo(cx - k * 0.2f, cy + k);
                path.lineTo(cx + k * 0.55f, cy - k * 0.15f);
                path.lineTo(cx + k * 0.02f, cy - k * 0.15f);
                path.close();
                break;
            }
            case Nv146ExPure.IC_PAD: {
                RectF b = new RectF(cx - r * 0.95f, cy - r * 0.45f, cx + r * 0.95f, cy + r * 0.5f);
                path.addRoundRect(b, r * 0.45f, r * 0.45f, Path.Direction.CW);
                Path hole = new Path();
                hole.addRect(cx - r * 0.62f, cy - r * 0.06f, cx - r * 0.26f, cy + r * 0.08f, Path.Direction.CW);
                hole.addRect(cx - r * 0.51f, cy - r * 0.17f, cx - r * 0.37f, cy + r * 0.19f, Path.Direction.CW);
                hole.addCircle(cx + r * 0.42f, cy - r * 0.08f, r * 0.1f, Path.Direction.CW);
                hole.addCircle(cx + r * 0.6f, cy + r * 0.1f, r * 0.1f, Path.Direction.CW);
                path.op(hole, Path.Op.DIFFERENCE);
                break;
            }
            case Nv146ExPure.IC_STAR: {
                for (int i = 0; i < 8; i++) {
                    double ang = Math.PI / 4 * i - Math.PI / 2;
                    float rr = (i % 2 == 0) ? r * 0.95f : r * 0.3f;
                    float x = cx + (float) Math.cos(ang) * rr, y = cy + (float) Math.sin(ang) * rr;
                    if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                }
                path.close();
                break;
            }
            case Nv146ExPure.IC_WAVE: {
                float t = r * 0.16f;
                for (int k = -1; k <= 1; k++) {
                    float y0 = cy + k * r * 0.48f;
                    Path wv = new Path();
                    wv.moveTo(cx - r, y0);
                    wv.cubicTo(cx - r * 0.5f, y0 - r * 0.35f, cx - r * 0.2f, y0 + r * 0.35f, cx + r * 0.2f, y0);
                    wv.cubicTo(cx + r * 0.5f, y0 - r * 0.3f, cx + r * 0.8f, y0 + r * 0.2f, cx + r, y0);
                    Paint ps = new Paint(pIcon);
                    ps.setStyle(Paint.Style.STROKE);
                    ps.setStrokeWidth(t);
                    ps.setStrokeCap(Paint.Cap.ROUND);
                    c.drawPath(wv, ps);
                }
                c.restore();
                return;
            }
            case Nv146ExPure.IC_TARGET: {
                path.addCircle(cx, cy, r * 0.9f, Path.Direction.CW);
                Path in = new Path();
                in.addCircle(cx, cy, r * 0.68f, Path.Direction.CW);
                path.op(in, Path.Op.DIFFERENCE);
                Path ring = new Path();
                ring.addCircle(cx, cy, r * 0.46f, Path.Direction.CW);
                Path ringIn = new Path();
                ringIn.addCircle(cx, cy, r * 0.26f, Path.Direction.CW);
                ring.op(ringIn, Path.Op.DIFFERENCE);
                path.op(ring, Path.Op.UNION);
                break;
            }
            case Nv146ExPure.IC_DROP: {
                path.moveTo(cx, cy - r * 0.95f);
                path.cubicTo(cx + r * 0.2f, cy - r * 0.5f, cx + r * 0.75f, cy - r * 0.05f, cx + r * 0.62f, cy + r * 0.4f);
                path.cubicTo(cx + r * 0.5f, cy + r * 0.95f, cx - r * 0.5f, cy + r * 0.95f, cx - r * 0.62f, cy + r * 0.4f);
                path.cubicTo(cx - r * 0.75f, cy - r * 0.05f, cx - r * 0.2f, cy - r * 0.5f, cx, cy - r * 0.95f);
                path.close();
                break;
            }
            case Nv146ExPure.IC_ROAD: {
                path.moveTo(cx - r * 0.35f, cy - r * 0.95f);
                path.lineTo(cx + r * 0.35f, cy - r * 0.95f);
                path.lineTo(cx + r * 0.9f, cy + r * 0.95f);
                path.lineTo(cx - r * 0.9f, cy + r * 0.95f);
                path.close();
                Path dash = new Path();
                for (int i = 0; i < 3; i++) {
                    float y = cy - r * 0.75f + i * r * 0.62f;
                    float hw = r * (0.05f + 0.03f * i);
                    dash.addRect(cx - hw, y, cx + hw, y + r * 0.32f, Path.Direction.CW);
                }
                path.op(dash, Path.Op.DIFFERENCE);
                break;
            }
            default: { // music note
                path.addOval(new RectF(cx - r * 0.75f, cy + r * 0.25f, cx - r * 0.05f, cy + r * 0.85f), Path.Direction.CW);
                path.addRect(cx - r * 0.17f, cy - r * 0.85f, cx - r * 0.03f, cy + r * 0.55f, Path.Direction.CW);
                Path flag = new Path();
                flag.moveTo(cx - r * 0.17f, cy - r * 0.85f);
                flag.cubicTo(cx + r * 0.25f, cy - r * 0.7f, cx + r * 0.55f, cy - r * 0.45f, cx + r * 0.42f, cy - r * 0.05f);
                flag.cubicTo(cx + r * 0.35f, cy - r * 0.35f, cx + r * 0.1f, cy - r * 0.45f, cx - r * 0.03f, cy - r * 0.45f);
                flag.close();
                path.op(flag, Path.Op.UNION);
                break;
            }
        }
        c.drawPath(path, pIcon);
        c.restore();
    }
}
