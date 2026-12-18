package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.23 r5 (worker vid): the timed-layer lanes inside the editor timeline (Nv138EdTl). One lane per layer:
 * text layers under the text track, photo / video overlays under the overlay track. Own NovarioN drawing (theme colours,
 * rounded blocks); CapCut only as a reference for the behaviour:
 *   tap a block = select it (tap the selected one again = open its panel) · tap an empty lane = unselect
 *   selected block: drag the white handles = trim start / end, drag the block = move it in time (snaps to the playhead,
 *   0, the video end, song boundaries and other layers' edges) · duration label (e.g. 10.0s) on every block.
 */
final class Nv156VidTl {
    final Nv156Vid v; final Nv138EdTl tl; final float D;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF r = new RectF();
    final float laneH, gap;
    /** Block rectangles of the last draw (content coordinates), parallel to blkLay. */
    final List<RectF> blk = new ArrayList<RectF>();
    final List<Nv156VidLay> blkLay = new ArrayList<Nv156VidLay>();
    float yTxt0 = -1, yTxt1 = -1, yOv0 = -1, yOv1 = -1;

    Nv156VidTl(Nv156Vid v, Nv138EdTl tl) {
        this.v = v; this.tl = tl;
        D = tl.getResources().getDisplayMetrics().density;
        laneH = 30 * D; gap = 4 * D;
    }

    int count(boolean text) { int n = 0; for (Nv156VidLay l : v.ls) if (l.text() == text) n++; return n; }
    float lanesH(boolean text) { int n = count(text); return n == 0 ? 0 : n * (laneH + gap) + 2 * D; }

    /** Lanes of one kind starting at y0 (content coordinates). Called from Nv138EdTl.onDraw. */
    void draw(Canvas c, boolean text, float y0, float W) {
        if (text) { blk.clear(); blkLay.clear(); }
        float y = y0;
        int base = text ? 0xFFFFB84D : 0xFFB06CFF;
        Nv120.Th th = tl.th;
        int k = 0;
        for (Nv156VidLay l : v.ls) {
            if (l.text() != text) continue;
            k++;
            float x0 = tl.x(l.t0, W), x1 = Math.max(x0 + 6 * D, tl.x(l.t1, W));
            RectF b = new RectF(x0, y, x1, y + laneH);
            blk.add(b); blkLay.add(l);
            boolean sel = l.id == v.selId;
            if (!(x1 < -20 * D || x0 > W + 20 * D)) {
                p.setStyle(Paint.Style.FILL); p.setColor(Nv120.mix(th.bg, base, sel ? 0.62f : 0.40f));
                c.drawRoundRect(b, 7 * D, 7 * D, p);
                c.save(); c.clipRect(b);
                float tx = Math.max(b.left, 0) + 5 * D;
                Bitmap th0 = l.bmp;
                if (!text && th0 != null && !th0.isRecycled()) {
                    // filmstrip: the thumbnail repeated along the block (cheap: one bitmap)
                    float s = laneH - 4 * D, w = s * Math.max(0.5f, Math.min(2f, th0.getWidth() / (float) Math.max(1, th0.getHeight())));
                    for (float xx = b.left + 2 * D; xx < Math.min(b.right, W + w); xx += w + 1 * D) {
                        if (xx + w < 0) continue;
                        r.set(xx, b.top + 2 * D, xx + w, b.top + 2 * D + s);
                        c.drawBitmap(th0, null, r, p);
                    }
                    p.setColor(0x55000000); c.drawRect(b, p);
                }
                tp.setFakeBoldText(true); tp.setTextSize(10 * D); tp.setColor(0xFFFFFFFF);
                String dl = Nv156VidPure.dur(l.len());
                float dw = tp.measureText(dl) + 8 * D;
                r.set(tx - 2 * D, b.top + 2 * D, tx - 2 * D + dw, b.top + 14 * D);
                p.setColor(0x99000000); c.drawRoundRect(r, 4 * D, 4 * D, p);
                c.drawText(dl, tx + 2 * D, b.top + 11.5f * D, tp);
                tp.setFakeBoldText(false); tp.setTextSize(11 * D); tp.setColor(text ? Nv120.on(Nv120.mix(th.bg, base, 0.5f)) : 0xFFFFFFFF);
                String lb = v.label(l, k);
                c.drawText(tl.ell(lb, b.right - tx - 6 * D), tx, b.bottom - 5 * D, tp);
                c.restore();
                if (sel) {
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * D); p.setColor(0xFFFFFFFF);
                    c.drawRoundRect(b, 7 * D, 7 * D, p);
                    p.setStyle(Paint.Style.FILL);
                    handle(c, b.left - 11 * D, b.top, b.left, b.bottom);
                    handle(c, b.right, b.top, b.right + 11 * D, b.bottom);
                    if (mode != M_NONE) {   // live time while dragging
                        String s = Nv138EdTl.mmss(l.t0) + "\u2013" + Nv138EdTl.mmss(l.t1);
                        tp.setTextSize(11 * D); tp.setFakeBoldText(true);
                        float sw = tp.measureText(s) + 12 * D, sx = Math.max(2 * D, Math.min(W - sw - 2 * D, b.centerX() - sw / 2));
                        r.set(sx, b.top - 17 * D, sx + sw, b.top - 2 * D);
                        p.setColor(0xE6000000); c.drawRoundRect(r, 6 * D, 6 * D, p);
                        tp.setColor(0xFFFFFFFF); c.drawText(s, sx + 6 * D, b.top - 5.5f * D, tp);
                        tp.setFakeBoldText(false);
                    }
                }
            }
            y += laneH + gap;
        }
        if (text) { yTxt0 = y0; yTxt1 = y; } else { yOv0 = y0; yOv1 = y; }
    }

    void handle(Canvas c, float l, float t, float rr, float b) {
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
        r.set(l, t, rr, b); c.drawRoundRect(r, 4 * D, 4 * D, p);
        p.setColor(0xFF555555); p.setStrokeWidth(1.6f * D);
        float cx = (l + rr) / 2f; c.drawLine(cx, t + laneH * 0.32f, cx, b - laneH * 0.32f, p);
    }

    boolean inLanes(float y) { return (y >= yTxt0 && y < yTxt1) || (y >= yOv0 && y < yOv1); }

    /** Tap (content coordinates). true = handled. */
    boolean tap(float x, float y) {
        for (int i = blk.size() - 1; i >= 0; i--) {
            RectF b = blk.get(i);
            if (y >= b.top && y <= b.bottom && x >= b.left - 4 * D && x <= b.right + 4 * D) {
                Nv156VidLay l = blkLay.get(i);
                if (l.id == v.selId) v.openPanelFor(l); else v.select(l, true);
                return true;
            }
        }
        if (inLanes(y)) { v.select(null, false); return true; }
        return false;
    }

    // ------------------------------------------------------------------ drag (trim / move) of the selected block
    static final int M_NONE = 0, M_L = 1, M_R = 2, M_MOVE = 3;
    int mode = M_NONE; float downX, downY; boolean moved; Nv156VidPure.Tm orig; Nv156VidLay dl;

    /** Called first by Nv138EdTl.onTouchEvent. true = this gesture belongs to the layer drag. */
    boolean touch(MotionEvent e) {
        float x = e.getX(), y = e.getY() + tl.vy;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                mode = M_NONE; dl = null;
                Nv156VidLay s = v.sel();
                if (s == null || tl.h.playing()) return false;
                int i = blkLay.indexOf(s);
                if (i < 0) return false;
                RectF b = blk.get(i);
                if (y < b.top - 4 * D || y > b.bottom + 4 * D) return false;
                if (x >= b.left - 20 * D && x <= b.left + Math.min(12 * D, b.width() / 3)) mode = M_L;
                else if (x >= b.right - Math.min(12 * D, b.width() / 3) && x <= b.right + 20 * D) mode = M_R;
                else if (x > b.left && x < b.right) mode = M_MOVE;
                else return false;
                dl = s; orig = s.tm(); downX = x; downY = y; moved = false;
                tl.getParent().requestDisallowInterceptTouchEvent(true);
                tl.invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (mode == M_NONE || dl == null) return false;
                if (!moved && Math.abs(x - downX) < 6 * D) return true;
                moved = true;
                long dt = Math.round((x - downX) / tl.pps * 1000);
                long span = v.span();
                long tol = Math.round(9 * D / tl.pps * 1000);
                long[] tg = v.snapTargets(dl, tl.headT());
                Nv156VidPure.Tm m = orig.copy();
                if (mode == M_L) Nv156VidPure.trimL(m, Nv156VidPure.snap(orig.t0 + dt, tg, tol));
                else if (mode == M_R) Nv156VidPure.trimR(m, Nv156VidPure.snap(orig.t1 + dt, tg, tol), span);
                else {
                    long nt0 = orig.t0 + dt;
                    long s0 = Nv156VidPure.snap(nt0, tg, tol), s1 = Nv156VidPure.snap(nt0 + orig.len(), tg, tol);
                    if (s0 != nt0) nt0 = s0; else if (s1 != nt0 + orig.len()) nt0 = s1 - orig.len();
                    Nv156VidPure.move(m, nt0, span);
                }
                dl.tm(m);
                v.layerTimeChanged(dl, false);
                tl.invalidate();
                return true;
            }
            case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: {
                if (mode == M_NONE) return false;
                boolean tapIt = !moved && e.getActionMasked() == MotionEvent.ACTION_UP;
                Nv156VidLay l = dl;
                mode = M_NONE; dl = null;
                if (tapIt && l != null) v.openPanelFor(l);
                else if (l != null) v.layerTimeChanged(l, true);
                tl.invalidate();
                return true;
            }
            default: return mode != M_NONE;
        }
    }
}
