package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

/**
 * NovarioN 1.23 r5 (worker ex, item 11): step slider of the export settings sheet. Track with one tick per option,
 * filled up to the selected step, a round thumb, labels underneath. Disabled steps (encoder can't do them) are faded
 * and never selectable; touching one reports it so the sheet can show the reason.
 */
public final class Nv156ExStep extends View {
    public interface On { void sel(int i); void blocked(int i); }

    String[] labels = new String[0];
    int[] state = new int[0];
    int sel;
    On on;
    final int acc, fg, fg2, line;
    final Paint pTrack = new Paint(Paint.ANTI_ALIAS_FLAG), pFill = new Paint(Paint.ANTI_ALIAS_FLAG),
            pThumb = new Paint(Paint.ANTI_ALIAS_FLAG), pText = new Paint(Paint.ANTI_ALIAS_FLAG), pEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
    final float d;
    int downIdx = -1;

    public Nv156ExStep(Context c, int acc, int fg, int fg2, int line) {
        super(c);
        this.acc = acc; this.fg = fg; this.fg2 = fg2; this.line = line;
        d = c.getResources().getDisplayMetrics().density;
        pTrack.setStrokeCap(Paint.Cap.ROUND); pTrack.setStrokeWidth(3 * d); pTrack.setColor(Nv120.alpha(fg2, 0x55));
        pFill.setStrokeCap(Paint.Cap.ROUND); pFill.setStrokeWidth(3 * d); pFill.setColor(acc);
        pThumb.setColor(acc);
        pEdge.setStyle(Paint.Style.STROKE); pEdge.setStrokeWidth(2 * d); pEdge.setColor(0xFFFFFFFF);
        pText.setTextSize(12.5f * c.getResources().getDisplayMetrics().scaledDensity);
        pText.setTextAlign(Paint.Align.CENTER);
        setMinimumHeight((int) (58 * d));
    }

    public void set(String[] labels, int[] state, int sel) {
        this.labels = labels; this.state = state; this.sel = sel;
        StringBuilder cd = new StringBuilder();
        if (sel >= 0 && sel < labels.length) cd.append(labels[sel]);
        setContentDescription(cd);
        invalidate();
    }

    @Override protected void onMeasure(int ws, int hs) {
        setMeasuredDimension(MeasureSpec.getSize(ws), resolveSize((int) (58 * d), hs));
    }

    float pad() { return 22 * d; }
    float xOf(int i) {
        int n = Math.max(1, labels.length - 1);
        return pad() + (getWidth() - 2 * pad()) * i / (float) n;
    }
    boolean ok(int i) { return i >= 0 && i < state.length && state[i] == Nv156ExPure.OK; }

    @Override protected void onDraw(Canvas c) {
        int n = labels.length;
        if (n == 0) return;
        float y = 18 * d;
        c.drawLine(xOf(0), y, xOf(n - 1), y, pTrack);
        c.drawLine(xOf(0), y, xOf(sel), y, pFill);
        for (int i = 0; i < n; i++) {
            float x = xOf(i);
            Paint tp = i <= sel ? pFill : pTrack;
            if (i != sel) {
                Paint t = new Paint(tp); t.setStrokeWidth(2 * d);
                if (!ok(i)) t.setColor(Nv120.alpha(fg2, 0x40));
                c.drawLine(x, y - 5 * d, x, y + 5 * d, t);
            }
            pText.setColor(i == sel ? fg : ok(i) ? fg2 : Nv120.alpha(fg2, 0x55));
            pText.setFakeBoldText(i == sel);
            String s = labels[i];
            float tw = pText.measureText(s), tx = x;
            if (tx - tw / 2 < 0) tx = tw / 2; if (tx + tw / 2 > getWidth()) tx = getWidth() - tw / 2;
            c.drawText(s, tx, y + 26 * d, pText);
            if (!ok(i)) {   // small strike so a faded option reads as "not available", not as "not selected"
                Paint st = new Paint(Paint.ANTI_ALIAS_FLAG); st.setStrokeWidth(1.2f * d); st.setColor(Nv120.alpha(fg2, 0x80));
                c.drawLine(tx - tw / 2, y + 21.5f * d, tx + tw / 2, y + 21.5f * d, st);
            }
        }
        float tx = xOf(sel);
        c.drawCircle(tx, y, 10 * d, pThumb);
        c.drawCircle(tx, y, 10 * d, pEdge);
    }

    int nearest(float x) {
        int best = 0; float bd = Float.MAX_VALUE;
        for (int i = 0; i < labels.length; i++) { float dd = Math.abs(xOf(i) - x); if (dd < bd) { bd = dd; best = i; } }
        return best;
    }
    int nearestOk(float x) {
        int best = -1; float bd = Float.MAX_VALUE;
        for (int i = 0; i < labels.length; i++) { if (!ok(i)) continue; float dd = Math.abs(xOf(i) - x); if (dd < bd) { bd = dd; best = i; } }
        return best;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (labels.length == 0) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                downIdx = nearest(e.getX());
                if (ok(downIdx)) move(e.getX());
                return true;
            case MotionEvent.ACTION_MOVE:
                if (ok(downIdx) || ok(nearest(e.getX()))) { downIdx = Integer.MIN_VALUE; move(e.getX()); }
                return true;
            case MotionEvent.ACTION_UP:
                int raw = nearest(e.getX());
                if (!ok(raw) && raw == downIdx) { if (on != null) on.blocked(raw); }
                else if (ok(raw)) move(e.getX());
                downIdx = -1;
                return true;
            case MotionEvent.ACTION_CANCEL:
                downIdx = -1;
                return true;
        }
        return false;
    }

    void move(float x) {
        int i = nearestOk(x);
        if (i < 0 || i == sel) return;
        sel = i;
        invalidate();
        if (on != null) on.sel(i);
    }
}
