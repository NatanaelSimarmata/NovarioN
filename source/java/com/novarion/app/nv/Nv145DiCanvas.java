package com.novarion.app.nv;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;

/** NovarioN 1.08 vc45 (worker di): Android Canvas implementation of Nv145DiG (one reusable instance per view). */
final class Nv145DiCanvas implements Nv145DiG {
    Canvas c;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Path ap = new Path();
    final RectF rf = new RectF();
    final RectF emblemRf = new RectF();   // r18-perf: was a new RectF per emblem draw
    final Matrix m = new Matrix();
    int col = 0xFFFFFFFF;
    boolean shader;
    float alpha = 1f;
    final float[] alphaStack = new float[24];
    int depth;

    Nv145DiCanvas() { p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); }

    Nv145DiCanvas on(Canvas cv) { c = cv; alpha = 1f; depth = 0; p.setStyle(Paint.Style.FILL); p.setShader(null); shader = false; return this; }

    void apply() {
        if (shader) p.setAlpha(Math.round(255 * Math.max(0f, Math.min(1f, alpha))));
        else { int al = Math.round(((col >>> 24) & 255) * Math.max(0f, Math.min(1f, alpha))); p.setColor((al << 24) | (col & 0x00FFFFFF)); }
    }

    public void color(int argb) { col = argb; shader = false; p.setShader(null); }

    // r19-perf: exact-match gradient cache. The island art creates ~10-20
    // Shader objects (each with a native peer) per frame at 30 fps; most
    // are identical frame to frame (body base, sheen, rim, orb rings) and
    // only the moving band/glow colours change. A cached shader is reused
    // ONLY on an exact type+geometry+colours+positions match
    // (Nv170PerfPure.shaderKeyEq), so the drawn result is identical by
    // construction. Direct-mapped, bounded; a miss replaces the slot.
    // Colour/position arrays are copied into the slot because callers pass
    // fresh arrays per frame (the Shader constructor copies them too).
    static final int SH_SLOTS = 24;
    final Shader[] shCache = new Shader[SH_SLOTS];
    final int[] shType = new int[SH_SLOTS];
    final float[] shA = new float[SH_SLOTS], shB = new float[SH_SLOTS],
            shC = new float[SH_SLOTS], shD = new float[SH_SLOTS];
    final int[][] shCols = new int[SH_SLOTS][];
    final float[][] shPos = new float[SH_SLOTS][];

    Shader cached(int type, float a, float b, float c, float d, int[] cs, float[] pos) {
        int slot = (Nv170PerfPure.shaderHash(type, a, b, c, d, cs, pos) & 0x7fffffff) % SH_SLOTS;
        Shader hit = shCache[slot];
        if (hit != null && Nv170PerfPure.shaderKeyEq(type, a, b, c, d, cs, pos,
                shType[slot], shA[slot], shB[slot], shC[slot], shD[slot], shCols[slot], shPos[slot]))
            return hit;
        Shader made;
        if (type == 0) made = new LinearGradient(a, b, c, d, cs, pos, Shader.TileMode.CLAMP);
        else if (type == 1) made = new RadialGradient(a, b, Math.max(0.5f, c), cs, pos, Shader.TileMode.CLAMP);
        else {
            SweepGradient sg = new SweepGradient(a, b, cs, pos);
            m.setRotate(c, a, b);
            sg.setLocalMatrix(m);
            made = sg;
        }
        shCache[slot] = made; shType[slot] = type;
        shA[slot] = a; shB[slot] = b; shC[slot] = c; shD[slot] = d;
        shCols[slot] = cs == null ? null : cs.clone();
        shPos[slot] = pos == null ? null : pos.clone();
        return made;
    }

    public void linear(float x0, float y0, float x1, float y1, int[] cs, float[] pos) {
        if (Math.abs(x0 - x1) < 0.01f && Math.abs(y0 - y1) < 0.01f) { color(cs[cs.length - 1]); return; }
        p.setShader(cached(0, x0, y0, x1, y1, cs, pos)); shader = true;
    }
    public void radial(float cx, float cy, float r, int[] cs, float[] pos) {
        p.setShader(cached(1, cx, cy, Math.max(0.5f, r), 0f, cs, pos)); shader = true;
    }
    public void sweep(float cx, float cy, float rot, int[] cs, float[] pos) {
        p.setShader(cached(2, cx, cy, rot, 0f, cs, pos)); shader = true;
    }
    public void fill() { p.setStyle(Paint.Style.FILL); }
    public void stroke(float w) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); }
    public void alpha(float a) { alpha = a; }

    public void rect(float l, float t, float r, float b) { apply(); c.drawRect(l, t, r, b, p); }
    public void rrect(float l, float t, float r, float b, float rad) { apply(); rf.set(l, t, r, b); c.drawRoundRect(rf, rad, rad, p); }
    public void circle(float cx, float cy, float r) { if (r <= 0) return; apply(); c.drawCircle(cx, cy, r, p); }
    public void oval(float l, float t, float r, float b) { apply(); rf.set(l, t, r, b); c.drawOval(rf, p); }
    public void line(float x0, float y0, float x1, float y1) {
        Paint.Style s = p.getStyle();
        p.setStyle(Paint.Style.STROKE);
        apply(); c.drawLine(x0, y0, x1, y1, p);
        p.setStyle(s);
    }
    public void path(P q) {
        ap.rewind();
        int k = 0;
        for (int i = 0; i < q.n; i++) switch (q.op[i]) {
            case P.M: ap.moveTo(q.v[k], q.v[k + 1]); k += 2; break;
            case P.L: ap.lineTo(q.v[k], q.v[k + 1]); k += 2; break;
            case P.Q: ap.quadTo(q.v[k], q.v[k + 1], q.v[k + 2], q.v[k + 3]); k += 4; break;
            case P.C: ap.cubicTo(q.v[k], q.v[k + 1], q.v[k + 2], q.v[k + 3], q.v[k + 4], q.v[k + 5]); k += 6; break;
            case P.Z: ap.close(); break;
        }
        apply(); c.drawPath(ap, p);
    }
    public void save() { if (depth < alphaStack.length) alphaStack[depth] = alpha; depth++; c.save(); }
    public void restore() { c.restore(); depth = Math.max(0, depth - 1); if (depth < alphaStack.length) alpha = alphaStack[depth]; }
    public void clipRRect(float l, float t, float r, float b, float rad) {
        ap.rewind(); rf.set(l, t, r, b); ap.addRoundRect(rf, rad, rad, Path.Direction.CW); c.clipPath(ap);
    }
    public void clipCircle(float cx, float cy, float r) { ap.rewind(); ap.addCircle(cx, cy, Math.max(0.5f, r), Path.Direction.CW); c.clipPath(ap); }
    public void translate(float dx, float dy) { c.translate(dx, dy); }
    public void rotate(float deg, float px, float py) { c.rotate(deg, px, py); }
    public void scale(float sx, float sy, float px, float py) { c.scale(sx, sy, px, py); }
    public void emblem(int tier, float l, float t, float r, float b, boolean grey) {
        try {
            String n = tier == 8 ? "whitehole.nvf" : "flame_" + tier + ".nvf";
            emblemRf.set(l, t, r, b);
            Nv134.drawPack(c, n, emblemRf, grey, grey ? 170 : 255);   // r18-perf: reused RectF
        } catch (Throwable ignored) {}
    }
}
