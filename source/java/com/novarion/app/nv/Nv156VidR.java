package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Region;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NovarioN 1.23 r5 (worker vid): renderer of the timed layers (photo / video overlays + own text layers), shared by the
 * preview and the MP4 export so both look the same. Everything is relative to the frame (W x H, U = min(W, H)) and to the
 * video time T, so any export resolution / FPS gives the same picture. One instance per thread (paint / layout caches).
 */
final class Nv156VidR {
    static final int P_BACK = 0, P_FRONT = 1, P_ALL = 2;

    /** What the renderer needs from its host (preview or export). */
    interface Ctx {
        String title(long T);
        String artist(long T);
        /** Current frame of video layer l at source ms (may be null = use the thumbnail). */
        Bitmap frame(Nv156VidLay l, long srcMs);
    }

    final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF r = new RectF();

    // ------------------------------------------------------------------ text helpers
    static String resolve(Nv156VidLay l, Ctx c, long T) {
        if (l.auto == Nv156VidLay.AUTO_TITLE) return nz(c.title(T));
        if (l.auto == Nv156VidLay.AUTO_ARTIST) return nz(c.artist(T));
        if (l.auto == Nv156VidLay.AUTO_NOW) {
            String ti = nz(c.title(T)), ar = nz(c.artist(T));
            if (ti.length() == 0) return "";
            return ar.length() > 0 ? Nv105T.f("vid156_now_fmt2", ti, ar) : Nv105T.f("vid156_now_fmt", ti);
        }
        return nz(l.tx);
    }
    static String nz(String s) { return s == null ? "" : s; }

    static Typeface face(int font) {
        if (font >= 0 && font < Nv122Font.N) return Nv122Font.get(font);
        return Typeface.create("sans-serif", Typeface.BOLD);
    }

    static Layout.Alignment al(int a) { return a == 0 ? Layout.Alignment.ALIGN_NORMAL : a == 2 ? Layout.Alignment.ALIGN_OPPOSITE : Layout.Alignment.ALIGN_CENTER; }

    /** Laid-out text of one layer (own TextPaint; colour / style are set before every draw pass). */
    static final class TL { TextPaint p; StaticLayout lay; float w, h; }
    final Map<String, TL> cache = new HashMap<String, TL>();

    TL layout(String s, Nv156VidLay l, int W, int H) {
        float U = Math.min(W, H);
        float px = Math.max(4f, U * 0.058f * l.s);
        int wrap = Math.max(16, Math.round(W * l.tw));
        String k = s + '\u0001' + l.font + '\u0001' + Math.round(px * 4) + '\u0001' + wrap + '\u0001' + l.align;
        TL t = cache.get(k);
        if (t != null) return t;
        if (cache.size() > 48) cache.clear();
        t = new TL();
        t.p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        t.p.setTypeface(face(l.font));
        t.p.setTextSize(px);
        StaticLayout m = new StaticLayout(s, t.p, wrap, al(l.align), 1.0f, 0f, false);
        float mw = 1;
        for (int i = 0; i < m.getLineCount(); i++) mw = Math.max(mw, m.getLineWidth(i));
        int lw = (int) Math.ceil(Math.min(wrap, mw)) + 1;
        t.lay = new StaticLayout(s, t.p, lw, al(l.align), 1.0f, 0f, false);
        t.w = lw; t.h = t.lay.getHeight();
        cache.put(k, t);
        return t;
    }

    static float pad(Nv156VidLay l, float U) { return U * 0.022f * Math.max(0.5f, l.s); }

    /** Unrotated size {w, h} in pixels of a layer on a W x H frame (hit test / selection box). Text includes its padding. */
    float[] size(Nv156VidLay l, int W, int H, Ctx c, long T) {
        float U = Math.min(W, H);
        if (!l.text()) return l.fw > 0 ? new float[]{l.fw * W, l.fh * H}   // r31 cover cell
                : new float[]{l.w(W, H), l.h(W, H)};
        String s = resolve(l, c, T);
        if (s.length() == 0) return new float[]{U * 0.42f * Math.max(0.5f, l.s), U * 0.09f * Math.max(0.5f, l.s)};
        TL t = layout(s, l, W, H);
        float p = pad(l, U);
        return new float[]{t.w + 2 * p, t.h + 1.2f * p};
    }

    // ------------------------------------------------------------------ drawing
    /**
     * Draws the layers visible at T. pass: P_BACK = only layers set "behind the lyrics", P_FRONT = the others, P_ALL = all.
     * placeholder = preview only: an empty text layer shows a faint hint box when it is the selected one.
     */
    void draw(Canvas c, int W, int H, long T, List<Nv156VidLay> ls, int pass, Ctx ctx, int selectedId, boolean preview) {
        if (ls == null || ls.isEmpty()) return;
        for (int i = 0; i < ls.size(); i++) {
            Nv156VidLay l = ls.get(i);
            if (pass == P_BACK && !l.bk) continue;
            if (pass == P_FRONT && l.bk) continue;
            if (!Nv156VidPure.active(l.t0, l.t1, T)) continue;
            try {
                if (l.text()) drawText(c, W, H, T, l, ctx, preview && l.id == selectedId);
                else drawMedia(c, W, H, T, l, ctx);
            } catch (Throwable e) { android.util.Log.w("Nv156VidR", "layer", e); }
        }
    }

    /** r31 colour grade matrix (import fidelity), null = none. */
    static android.graphics.ColorMatrixColorFilter gradeFilter(int gr) {
        float[] m;
        switch (Nv187Pure.normGrade(gr)) {
            case Nv187Pure.GR_DARK_SEPIA:
                m = new float[]{0.55f, 0.42f, 0.14f, 0, -18, 0.44f, 0.52f, 0.12f, 0, -14,
                        0.30f, 0.34f, 0.42f, 0, -8, 0, 0, 0, 1, 0}; break;
            case Nv187Pure.GR_BW:
                m = new float[]{0.30f, 0.59f, 0.11f, 0, 0, 0.30f, 0.59f, 0.11f, 0, 0,
                        0.30f, 0.59f, 0.11f, 0, 0, 0, 0, 0, 1, 0}; break;
            case Nv187Pure.GR_VIVID:
                m = new float[]{1.28f, -0.14f, -0.14f, 0, 0, -0.14f, 1.28f, -0.14f, 0, 0,
                        -0.14f, -0.14f, 1.28f, 0, 0, 0, 0, 0, 1, 0}; break;
            case Nv187Pure.GR_WARM:
                m = new float[]{1.12f, 0.04f, 0, 0, 10, 0.02f, 1.02f, 0, 0, 4,
                        0, 0.02f, 0.88f, 0, -8, 0, 0, 0, 1, 0}; break;
            case Nv187Pure.GR_COOL:
                m = new float[]{0.90f, 0.02f, 0.04f, 0, -6, 0.02f, 1.0f, 0.04f, 0, 2,
                        0.04f, 0.06f, 1.14f, 0, 12, 0, 0, 0, 1, 0}; break;
            default: return null;
        }
        return new android.graphics.ColorMatrixColorFilter(m);
    }

    void drawMedia(Canvas c, int W, int H, long T, Nv156VidLay l, Ctx ctx) {
        float U = Math.min(W, H);
        float[] an = Nv156VidPure.anim(l.ain, l.aout, T, l.t0, l.t1, 0);
        float alpha = l.op * an[0];
        if (alpha <= 0.004f) return;
        Bitmap b = null;
        if (l.video() && !l.missing) b = ctx.frame(l, Nv156VidPure.srcAt(l.tm(), T));
        if (b == null || b.isRecycled()) b = l.bmp;
        boolean cell = l.fw > 0 && l.fh > 0;   // r31 cover cell (import layout)
        float w = cell ? l.fw * W : l.w(W, H), h = cell ? l.fh * H : l.h(W, H);
        // r31 continuous motion by slot progress (same preview + export)
        float prog = l.t1 > l.t0 ? Math.max(0f, Math.min(1f, (T - l.t0) / (float) (l.t1 - l.t0))) : 0f;
        float moScale = 1f, moDx = 0f, moDy = 0f, flashA = 0f;
        switch (Nv187Pure.normMotion(l.mo)) {
            case Nv187Pure.MO_ZOOM_IN: moScale = 1f + 0.13f * prog; break;
            case Nv187Pure.MO_ZOOM_OUT: moScale = 1.13f - 0.13f * prog; break;
            case Nv187Pure.MO_PAN_L: moScale = 1.10f; moDx = (0.5f - prog) * 0.06f * W; break;
            case Nv187Pure.MO_PAN_R: moScale = 1.10f; moDx = (prog - 0.5f) * 0.06f * W; break;
            case Nv187Pure.MO_FLASH: {
                long dt = T - l.t0;
                flashA = dt < 220 ? 0.75f * (1f - dt / 220f) : 0f;
                moScale = 1f + 0.05f * prog;
                break;
            }
            case Nv187Pure.MO_SHAKE: {
                long dt = T - l.t0;
                float amp = dt < 450 ? (1f - dt / 450f) : 0f;
                moDx = (float) Math.sin(T * 0.09f) * 0.012f * W * amp;
                moDy = (float) Math.cos(T * 0.11f) * 0.010f * H * amp;
                moScale = 1.04f;
                break;
            }
            case Nv187Pure.MO_GLITCH: {
                long dt = T - l.t0;
                float amp = dt < 350 ? (1f - dt / 350f) : 0f;
                moDx = ((T / 50) % 2 == 0 ? 1f : -1f) * 0.014f * W * amp;
                moScale = 1.05f;
                break;
            }
            default: break;
        }
        int sv = c.save();
        c.translate(l.cx * W, l.cy * H + an[2] * U);
        c.rotate(l.rot);
        if (cell) c.clipRect(-w / 2, -h / 2, w / 2, h / 2);   // motion never spills out of its cell
        float scAll = an[1] * moScale;
        if (scAll != 1f || moDx != 0f || moDy != 0f) { c.translate(moDx, moDy); c.scale(scAll, scAll); }
        r.set(-w / 2, -h / 2, w / 2, h / 2);
        if (alpha < 0.999f) {
            float m = l.glow ? U * 0.16f : U * 0.02f;
            c.saveLayerAlpha(r.left - m, r.top - m, r.right + m, r.bottom + m, Math.round(alpha * 255));
        }
        if (l.glow) {
            int s2 = c.save();
            c.clipRect(r, Region.Op.DIFFERENCE);
            fp.setStyle(Paint.Style.FILL);
            fp.setColor(0xCCFFFFFF);
            fp.setMaskFilter(new BlurMaskFilter(U * 0.05f, BlurMaskFilter.Blur.OUTER));
            c.drawRect(r, fp);
            fp.setColor(0x80FFE9C4);
            fp.setMaskFilter(new BlurMaskFilter(U * 0.11f, BlurMaskFilter.Blur.OUTER));
            c.drawRect(r, fp);
            fp.setMaskFilter(null);
            c.restoreToCount(s2);
        }
        bp.setColorFilter(gradeFilter(l.gr));   // r31 grade (null = none)
        if (b != null && !b.isRecycled()) {
            if (cell) {
                // cover-crop into the cell (focal point = layer centre offset)
                float bs = Math.max(w / Math.max(1, b.getWidth()), h / Math.max(1, b.getHeight()))
                        * Math.max(1f, Math.min(3f, l.crz));   // r31 Crop zoom
                float dw = b.getWidth() * bs, dh = b.getHeight() * bs;
                float ox = Math.max(-1f, Math.min(1f, l.crx)) * Math.max(0f, (dw - w) / 2f);
                float oy = Math.max(-1f, Math.min(1f, l.cry)) * Math.max(0f, (dh - h) / 2f);
                r.set(-dw / 2 - ox, -dh / 2 - oy, dw / 2 - ox, dh / 2 - oy);
                c.drawBitmap(b, null, r, bp);
                r.set(-w / 2, -h / 2, w / 2, h / 2);
            } else c.drawBitmap(b, null, r, bp);
        } else { fp.setStyle(Paint.Style.FILL); fp.setColor(0x66808080); c.drawRect(r, fp); }
        bp.setColorFilter(null);
        if (flashA > 0.01f) {
            fp.setStyle(Paint.Style.FILL); fp.setColor(0xFFFFFFFF);
            fp.setAlpha(Math.round(255 * flashA));
            c.drawRect(r, fp); fp.setAlpha(255);
        }
        if (l.outline) {
            fp.setStyle(Paint.Style.STROKE); fp.setStrokeWidth(U * 0.008f); fp.setColor(0xFFFFFFFF);
            c.drawRect(r, fp);
            fp.setStyle(Paint.Style.FILL);
        }
        c.restoreToCount(sv);
    }

    void drawText(Canvas c, int W, int H, long T, Nv156VidLay l, Ctx ctx, boolean hint) {
        float U = Math.min(W, H);
        String s = resolve(l, ctx, T);
        if (s.length() == 0) {
            if (!hint) return;
            float[] sz = size(l, W, H, ctx, T);
            int sv = c.save();
            c.translate(l.cx * W, l.cy * H); c.rotate(l.rot);
            fp.setStyle(Paint.Style.FILL); fp.setColor(0x33FFFFFF);
            r.set(-sz[0] / 2, -sz[1] / 2, sz[0] / 2, sz[1] / 2);
            c.drawRoundRect(r, U * 0.02f, U * 0.02f, fp);
            TextPaint hp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            hp.setColor(0xCCFFFFFF); hp.setTextSize(U * 0.034f);
            String k = Nv105T.t("vid156_tx_hint");
            c.drawText(k, -hp.measureText(k) / 2, hp.getTextSize() * 0.35f, hp);
            c.restoreToCount(sv);
            return;
        }
        int nCp = s.codePointCount(0, s.length());
        float[] an = Nv156VidPure.anim(l.ain, l.aout, T, l.t0, l.t1, nCp);
        float alpha = l.op * an[0];
        if (alpha <= 0.004f) return;
        TL t = layout(s, l, W, H);
        StaticLayout lay = t.lay;
        if (an[3] >= 0) {
            int n = (int) an[3];
            if (n <= 0) return;
            if (n < nCp) {
                String vis = s.substring(0, s.offsetByCodePoints(0, n));
                lay = new StaticLayout(vis, t.p, Math.max(1, (int) t.w), al(l.align), 1.0f, 0f, false);
            }
        }
        float p = pad(l, U);
        int sv = c.save();
        c.translate(l.cx * W, l.cy * H + an[2] * U);
        c.rotate(l.rot);
        if (an[1] != 1f) c.scale(an[1], an[1]);
        c.translate(-t.w / 2, -t.h / 2);
        if (alpha < 0.999f) c.saveLayerAlpha(-p - U * 0.06f, -p - U * 0.06f, t.w + p + U * 0.06f, t.h + p + U * 0.06f, Math.round(alpha * 255));
        if (l.box) {
            fp.setStyle(Paint.Style.FILL);
            fp.setColor(Nv120.alpha(l.boxc, Math.round(255 * l.boxa / 100f)));
            r.set(-p, -0.6f * p, t.w + p, t.h + 0.6f * p);
            c.drawRoundRect(r, p * 0.8f, p * 0.8f, fp);
        }
        TextPaint tp = t.p;
        float sc = Math.max(0.5f, l.s);
        if (l.gl) {
            tp.setStyle(Paint.Style.FILL);
            tp.setColor(l.glc | 0xFF000000);
            tp.setShadowLayer(U * 0.035f * sc, 0, 0, Nv120.alpha(l.glc, 235));
            lay.draw(c);
            tp.setShadowLayer(U * 0.016f * sc, 0, 0, Nv120.alpha(l.glc, 255));
            lay.draw(c);
            tp.clearShadowLayer();
        }
        if (l.ol && l.olw > 0) {
            tp.setStyle(Paint.Style.STROKE);
            tp.setStrokeJoin(Paint.Join.ROUND);
            tp.setStrokeWidth(U * (0.002f + 0.012f * l.olw / 100f) * sc);
            tp.setColor(l.olc | 0xFF000000);
            if (l.sh && !l.gl) tp.setShadowLayer(U * 0.01f * sc, U * 0.003f, U * 0.005f, 0x99000000);
            lay.draw(c);
            tp.clearShadowLayer();
        }
        tp.setStyle(Paint.Style.FILL);
        tp.setColor(l.color | 0xFF000000);
        if (l.sh && !l.gl && !(l.ol && l.olw > 0)) tp.setShadowLayer(U * 0.01f * sc, U * 0.003f, U * 0.005f, 0x99000000);
        lay.draw(c);
        tp.clearShadowLayer();
        c.restoreToCount(sv);
    }

    /** Dashed frame around the selected layer (preview only, not while playing). */
    void drawSel(Canvas c, int W, int H, Nv156VidLay l, long T, Ctx ctx) {
        if (l == null) return;
        float U = Math.min(W, H);
        float[] sz = size(l, W, H, ctx, T);
        int sv = c.save();
        c.translate(l.cx * W, l.cy * H);
        c.rotate(l.rot);
        fp.setStyle(Paint.Style.STROKE); fp.setStrokeWidth(Math.max(2f, U * 0.005f)); fp.setColor(0xE6FFFFFF);
        fp.setPathEffect(new DashPathEffect(new float[]{U * 0.02f, U * 0.012f}, 0));
        r.set(-sz[0] / 2, -sz[1] / 2, sz[0] / 2, sz[1] / 2);
        c.drawRect(r, fp);
        fp.setPathEffect(null);
        fp.setStyle(Paint.Style.FILL);
        float k = Math.max(4f, U * 0.012f);
        c.drawCircle(r.left, r.top, k, fp); c.drawCircle(r.right, r.top, k, fp);
        c.drawCircle(r.left, r.bottom, k, fp); c.drawCircle(r.right, r.bottom, k, fp);
        c.restoreToCount(sv);
    }

    /** true when (x, y) lies on layer l (rotation applied, finger slack in px). */
    boolean hit(Nv156VidLay l, int W, int H, Ctx ctx, long T, float x, float y, float slack) {
        float[] sz = size(l, W, H, ctx, T);
        double rr = Math.toRadians(-l.rot);
        float dx = x - l.cx * W, dy = y - l.cy * H;
        float qx = (float) (dx * Math.cos(rr) - dy * Math.sin(rr)), qy = (float) (dx * Math.sin(rr) + dy * Math.cos(rr));
        return Math.abs(qx) <= sz[0] / 2 + slack && Math.abs(qy) <= sz[1] / 2 + slack;
    }

    void release() { cache.clear(); }
}
