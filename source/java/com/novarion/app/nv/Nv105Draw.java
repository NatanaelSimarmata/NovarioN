package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Small vector drawing helpers (icons + neon boxes) for NovarioN 1.05 screens. */
public final class Nv105Draw {
    private Nv105Draw() {}

    public static final int CYAN = 0xFF27D8FF;
    public static final int CYAN2 = 0xFF6BE9FF;
    public static final int NAVY = 0xFF07111F;
    public static final int NAVY2 = 0xFF0C1B2E;

    static float dp(Context c, float v) { return v * c.getResources().getDisplayMetrics().density; }

    /** Rounded neon panel: glow, dark fill, cyan stroke. */
    public static final class Neon extends Drawable {
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float r, sw, gl, inset;
        int top, bottom, line, glowColor;
        public Neon(Context c, float radiusDp, int top, int bottom, int line, float strokeDp, float glowDp) {
            this.r = dp(c, radiusDp); this.sw = dp(c, strokeDp); this.gl = dp(c, glowDp);
            this.top = top; this.bottom = bottom; this.line = line; this.glowColor = line;
            this.inset = gl + sw;
            stroke.setStyle(Paint.Style.STROKE); stroke.setStrokeWidth(sw); stroke.setColor(line);
            glow.setStyle(Paint.Style.STROKE); glow.setStrokeWidth(sw * 2f);
        }
        public void set(int top, int bottom, int line) { this.top = top; this.bottom = bottom; this.line = line; this.glowColor = line; stroke.setColor(line); invalidateSelf(); }
        @Override public void draw(Canvas cv) {
            RectF b = new RectF(getBounds());
            b.inset(inset, inset);
            if (b.width() <= 0 || b.height() <= 0) return;
            if (gl > 0) {
                for (int i = 4; i >= 1; i--) {
                    glow.setColor((glowColor & 0xFFFFFF) | ((int) (22 * (5 - i) / 4f + 8) << 24));
                    glow.setStrokeWidth(sw + gl * i / 2f);
                    cv.drawRoundRect(b, r, r, glow);
                }
            }
            fill.setShader(new LinearGradient(0, b.top, 0, b.bottom, top, bottom, Shader.TileMode.CLAMP));
            cv.drawRoundRect(b, r, r, fill);
            // 224 gelembung kaca Tinggi: sorotan atas cembung + kilau
            // diagonal + tepi terang tebal, seperti contoh Nova
            boolean bubble = false;
            try { bubble = Nv174Ui.glassAmtMode() == 0; } catch (Throwable ignored) {}
            if (bubble) {
                cv.save();
                android.graphics.Path clip = new android.graphics.Path();
                clip.addRoundRect(b, r, r, android.graphics.Path.Direction.CW);
                cv.clipPath(clip);
                Paint hi = new Paint(Paint.ANTI_ALIAS_FLAG);
                hi.setColor(0x59FFFFFF);   // 225 sorotan lebih jelas
                cv.drawRoundRect(new RectF(b.left + 3, b.top + 2, b.right - 3,
                        b.top + b.height() * 0.46f), r, r, hi);
                hi.setColor(0x40FFFFFF);
                android.graphics.Path shine = new android.graphics.Path();
                shine.moveTo(b.left + b.width() * 0.08f, b.bottom);
                shine.lineTo(b.left + b.width() * 0.42f, b.top);
                shine.lineTo(b.left + b.width() * 0.62f, b.top);
                shine.lineTo(b.left + b.width() * 0.28f, b.bottom);
                shine.close(); cv.drawPath(shine, hi);
                hi.setColor(0x2EFFFFFF);
                cv.drawRoundRect(new RectF(b.left + 6, b.bottom - b.height() * 0.22f,
                        b.right - 6, b.bottom - 2), r, r, hi);
                cv.restore();
                Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
                edge.setStyle(Paint.Style.STROKE);
                edge.setStrokeWidth(Math.max(sw, 4.2f));
                edge.setColor(0xD9FFFFFF);
                cv.drawRoundRect(b, r, r, edge);
            }
            cv.drawRoundRect(b, r, r, stroke);
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Icon view drawn with paths. */
    public static final class Icon extends View {
        public String kind;
        public int color;
        public boolean glow = true;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        public Icon(Context c, String kind, int color) {
            super(c); this.kind = kind; this.color = color;
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            float s = Math.min(w, h);
            cv.save();
            cv.translate((w - s) / 2f, (h - s) / 2f);
            p.setColor(color);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            if (glow) p.setShadowLayer(s * 0.12f, 0, 0, (color & 0xFFFFFF) | 0xB0000000); else p.clearShadowLayer();
            drawIcon(cv, kind, s, p);
            cv.restore();
        }
    }

    static void stroke(Paint p, float w) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); }
    static void fill(Paint p) { p.setStyle(Paint.Style.FILL); }

    /** Draws icon `k` into a square of size s. */
    public static void drawIcon(Canvas c, String k, float s, Paint p) {
        float u = s / 24f;
        Path path = new Path();
        switch (k) {
            case "hex": { // hexagon outline + download arrow
                stroke(p, 1.6f * u);
                hexPath(path, s / 2f, s / 2f, s * 0.46f);
                c.drawPath(path, p);
                Path in = new Path(); hexPath(in, s / 2f, s / 2f, s * 0.38f);
                Paint q = new Paint(p); q.setStrokeWidth(0.8f * u); q.setAlpha(150); c.drawPath(in, q);
                stroke(p, 2.0f * u);
                c.drawLine(12 * u, 6.5f * u, 12 * u, 13.8f * u, p);
                path.reset(); path.moveTo(8.6f * u, 10.8f * u); path.lineTo(12 * u, 14.2f * u); path.lineTo(15.4f * u, 10.8f * u);
                c.drawPath(path, p);
                path.reset(); path.moveTo(7.2f * u, 14.6f * u); path.lineTo(7.2f * u, 17.2f * u); path.lineTo(16.8f * u, 17.2f * u); path.lineTo(16.8f * u, 14.6f * u);
                c.drawPath(path, p);
                break;
            }
            case "wifi": {
                stroke(p, 2f * u);
                RectF r1 = new RectF(2.5f * u, 5 * u, 21.5f * u, 24 * u);
                c.drawArc(r1, 225, 90, false, p);
                RectF r2 = new RectF(6 * u, 8.6f * u, 18 * u, 20.6f * u);
                c.drawArc(r2, 225, 90, false, p);
                fill(p); c.drawCircle(12 * u, 17.6f * u, 1.9f * u, p);
                break;
            }
            case "sync": {
                stroke(p, 2f * u);
                RectF r = new RectF(4.5f * u, 4.5f * u, 19.5f * u, 19.5f * u);
                c.drawArc(r, 200, 130, false, p);
                c.drawArc(r, 20, 130, false, p);
                fill(p);
                path.moveTo(18.6f * u, 3.6f * u); path.lineTo(20.4f * u, 9.2f * u); path.lineTo(14.8f * u, 8.2f * u); path.close();
                path.moveTo(5.4f * u, 20.4f * u); path.lineTo(3.6f * u, 14.8f * u); path.lineTo(9.2f * u, 15.8f * u); path.close();
                c.drawPath(path, p);
                break;
            }
            case "heart": {
                stroke(p, 1.9f * u);
                path.moveTo(12 * u, 20 * u);
                path.cubicTo(4 * u, 14.5f * u, 2.6f * u, 11 * u, 3.2f * u, 8.2f * u);
                path.cubicTo(4 * u, 4.6f * u, 9.4f * u, 3.6f * u, 12 * u, 7.6f * u);
                path.cubicTo(14.6f * u, 3.6f * u, 20 * u, 4.6f * u, 20.8f * u, 8.2f * u);
                path.cubicTo(21.4f * u, 11 * u, 20 * u, 14.5f * u, 12 * u, 20 * u);
                c.drawPath(path, p);
                break;
            }
            case "note": {
                fill(p);
                c.drawOval(new RectF(4.2f * u, 15 * u, 10.2f * u, 20 * u), p);
                c.drawOval(new RectF(13.8f * u, 13.2f * u, 19.8f * u, 18.2f * u), p);
                stroke(p, 2f * u);
                path.moveTo(9.4f * u, 17.4f * u); path.lineTo(9.4f * u, 6.2f * u); path.lineTo(19 * u, 4.2f * u); path.lineTo(19 * u, 15.6f * u);
                c.drawPath(path, p);
                c.drawLine(9.4f * u, 9.4f * u, 19 * u, 7.4f * u, p);
                break;
            }
            case "mix": { // diamond with four arrow points
                stroke(p, 1.8f * u);
                path.moveTo(12 * u, 6.5f * u); path.lineTo(17.5f * u, 12 * u); path.lineTo(12 * u, 17.5f * u); path.lineTo(6.5f * u, 12 * u); path.close();
                c.drawPath(path, p);
                fill(p);
                Path a = new Path();
                a.moveTo(12 * u, 1.6f * u); a.lineTo(14.4f * u, 4.4f * u); a.lineTo(9.6f * u, 4.4f * u); a.close();
                a.moveTo(12 * u, 22.4f * u); a.lineTo(14.4f * u, 19.6f * u); a.lineTo(9.6f * u, 19.6f * u); a.close();
                a.moveTo(1.6f * u, 12 * u); a.lineTo(4.4f * u, 9.6f * u); a.lineTo(4.4f * u, 14.4f * u); a.close();
                a.moveTo(22.4f * u, 12 * u); a.lineTo(19.6f * u, 9.6f * u); a.lineTo(19.6f * u, 14.4f * u); a.close();
                c.drawPath(a, p);
                break;
            }
            case "folder": {
                stroke(p, 1.8f * u);
                path.moveTo(3 * u, 7 * u); path.lineTo(3 * u, 18.5f * u); path.lineTo(21 * u, 18.5f * u); path.lineTo(21 * u, 8.5f * u);
                path.lineTo(11.5f * u, 8.5f * u); path.lineTo(9.5f * u, 5.5f * u); path.lineTo(3 * u, 5.5f * u); path.close();
                c.drawPath(path, p);
                c.drawLine(12 * u, 10.5f * u, 12 * u, 16 * u, p);
                c.drawLine(9.6f * u, 13.8f * u, 12 * u, 16.2f * u, p);
                c.drawLine(14.4f * u, 13.8f * u, 12 * u, 16.2f * u, p);
                break;
            }
            case "star": {
                stroke(p, 1.7f * u);
                starPath(path, 12 * u, 12.6f * u, 9.6f * u, 4.2f * u);
                c.drawPath(path, p);
                break;
            }
            case "x": {
                stroke(p, 2f * u);
                c.drawLine(6 * u, 6 * u, 18 * u, 18 * u, p);
                c.drawLine(18 * u, 6 * u, 6 * u, 18 * u, p);
                break;
            }
            case "q": {
                stroke(p, 1.6f * u);
                c.drawCircle(12 * u, 12 * u, 9 * u, p);
                Paint t = new Paint(p); fill(t); t.setTextAlign(Paint.Align.CENTER); t.setTextSize(12 * u); t.setFakeBoldText(true);
                c.drawText("?", 12 * u, 16.2f * u, t);
                break;
            }
            case "radio_on": {
                stroke(p, 1.8f * u); c.drawCircle(12 * u, 12 * u, 8 * u, p);
                fill(p); c.drawCircle(12 * u, 12 * u, 4.4f * u, p);
                break;
            }
            case "radio_off": {
                stroke(p, 1.8f * u); c.drawCircle(12 * u, 12 * u, 8 * u, p);
                break;
            }
            case "minus": { stroke(p, 2.4f * u); c.drawLine(6 * u, 12 * u, 18 * u, 12 * u, p); break; }
            case "plus": { stroke(p, 2.4f * u); c.drawLine(6 * u, 12 * u, 18 * u, 12 * u, p); c.drawLine(12 * u, 6 * u, 12 * u, 18 * u, p); break; }
            case "chev": { stroke(p, 2f * u); path.moveTo(9 * u, 6 * u); path.lineTo(15 * u, 12 * u); path.lineTo(9 * u, 18 * u); c.drawPath(path, p); break; }
            case "arrow": {
                stroke(p, 2f * u);
                c.drawLine(4 * u, 12 * u, 19 * u, 12 * u, p);
                path.moveTo(13.5f * u, 6.5f * u); path.lineTo(19.5f * u, 12 * u); path.lineTo(13.5f * u, 17.5f * u);
                c.drawPath(path, p);
                break;
            }
            case "mic": {
                stroke(p, 2f * u);
                c.drawRoundRect(new RectF(9 * u, 3 * u, 15 * u, 14.5f * u), 3 * u, 3 * u, p);
                c.drawArc(new RectF(5.5f * u, 6.5f * u, 18.5f * u, 17.5f * u), 20, 140, false, p);
                c.drawLine(12 * u, 17.6f * u, 12 * u, 21 * u, p);
                c.drawLine(8.5f * u, 21 * u, 15.5f * u, 21 * u, p);
                break;
            }
            case "people": {
                fill(p);
                c.drawCircle(12 * u, 7.6f * u, 3.3f * u, p);
                c.drawCircle(5.4f * u, 9 * u, 2.4f * u, p);
                c.drawCircle(18.6f * u, 9 * u, 2.4f * u, p);
                c.drawRoundRect(new RectF(6.8f * u, 12 * u, 17.2f * u, 19.5f * u), 4 * u, 4 * u, p);
                c.drawRoundRect(new RectF(1.4f * u, 12.6f * u, 9 * u, 18.4f * u), 3 * u, 3 * u, p);
                c.drawRoundRect(new RectF(15 * u, 12.6f * u, 22.6f * u, 18.4f * u), 3 * u, 3 * u, p);
                break;
            }
            case "download": {
                stroke(p, 2.1f * u);
                c.drawLine(12 * u, 3.5f * u, 12 * u, 15 * u, p);
                path.moveTo(7.2f * u, 10.5f * u); path.lineTo(12 * u, 15.3f * u); path.lineTo(16.8f * u, 10.5f * u);
                c.drawPath(path, p);
                path.reset(); path.moveTo(4 * u, 15.5f * u); path.lineTo(4 * u, 20 * u); path.lineTo(20 * u, 20 * u); path.lineTo(20 * u, 15.5f * u);
                c.drawPath(path, p);
                break;
            }
            case "notecircle": {
                fill(p); c.drawCircle(12 * u, 12 * u, 11 * u, p);
                int old = p.getColor();
                p.setColor(0xFFFFFFFF); p.clearShadowLayer();
                c.drawOval(new RectF(7.4f * u, 14.2f * u, 11 * u, 17.2f * u), p);
                c.drawOval(new RectF(13.4f * u, 12.8f * u, 17 * u, 15.8f * u), p);
                stroke(p, 1.6f * u);
                path.moveTo(10.6f * u, 15.8f * u); path.lineTo(10.6f * u, 7.6f * u); path.lineTo(16.6f * u, 6.4f * u); path.lineTo(16.6f * u, 14.4f * u);
                c.drawPath(path, p);
                c.drawLine(10.6f * u, 9.8f * u, 16.6f * u, 8.6f * u, p);
                p.setColor(old);
                break;
            }
            case "check": { stroke(p, 2.4f * u); path.moveTo(5 * u, 12.5f * u); path.lineTo(10 * u, 17.5f * u); path.lineTo(19 * u, 7 * u); c.drawPath(path, p); break; }
            case "palette": {
                fill(p);
                path.addCircle(12 * u, 12 * u, 9.5f * u, Path.Direction.CW);
                c.drawPath(path, p);
                int old = p.getColor();
                p.setColor(0xFFFFFFFF); p.clearShadowLayer();
                c.drawCircle(8 * u, 9.5f * u, 1.6f * u, p);
                c.drawCircle(12 * u, 7 * u, 1.6f * u, p);
                c.drawCircle(16 * u, 9.5f * u, 1.6f * u, p);
                c.drawCircle(15.5f * u, 15 * u, 2.2f * u, p);
                p.setColor(old);
                break;
            }
            case "image": {
                stroke(p, 1.8f * u);
                c.drawRoundRect(new RectF(3 * u, 5 * u, 21 * u, 19 * u), 2.5f * u, 2.5f * u, p);
                path.moveTo(4.5f * u, 17 * u); path.lineTo(9.5f * u, 11.5f * u); path.lineTo(13 * u, 15 * u); path.lineTo(15.5f * u, 12.5f * u); path.lineTo(19.5f * u, 17 * u);
                c.drawPath(path, p);
                fill(p); c.drawCircle(16 * u, 8.8f * u, 1.6f * u, p);
                break;
            }
            case "hash": {
                stroke(p, 1.8f * u);
                c.drawLine(9.5f * u, 4 * u, 7.5f * u, 20 * u, p);
                c.drawLine(16.5f * u, 4 * u, 14.5f * u, 20 * u, p);
                c.drawLine(4.5f * u, 9 * u, 20 * u, 9 * u, p);
                c.drawLine(4 * u, 15 * u, 19.5f * u, 15 * u, p);
                break;
            }
            default:
                break;
        }
    }

    public static void hexPath(Path path, float cx, float cy, float r) {
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(60 * i - 90);
            float x = cx + (float) (r * Math.cos(a)), y = cy + (float) (r * Math.sin(a));
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
    }

    public static void starPath(Path path, float cx, float cy, float ro, float ri) {
        for (int i = 0; i < 10; i++) {
            double a = Math.toRadians(36 * i - 90);
            float r = (i % 2 == 0) ? ro : ri;
            float x = cx + (float) (r * Math.cos(a)), y = cy + (float) (r * Math.sin(a));
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
    }
}
