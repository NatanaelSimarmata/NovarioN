package com.novarion.app.nv;

/**
 * NovarioN 1.08 vc45 (worker di): tiny drawing surface used by the Dynamic Island art (Nv145DiArt).
 * Android implementation = Nv145DiCanvas (android.graphics.Canvas); the VM preview harness (qa145/di) implements the
 * same interface with java.awt so the exact same art code can be rendered to PNG and checked without a phone.
 * Pure Java: no android.* types here.
 */
interface Nv145DiG {
    // ---- paint (applies to the next shape)
    void color(int argb);
    void linear(float x0, float y0, float x1, float y1, int[] colors, float[] pos);
    void radial(float cx, float cy, float r, int[] colors, float[] pos);
    /** Conic gradient around (cx, cy), start rotated by rotDeg (clockwise, 0 = 3 o'clock like Android SweepGradient). */
    void sweep(float cx, float cy, float rotDeg, int[] colors, float[] pos);
    void fill();
    void stroke(float width);
    /** Global alpha multiplier 0..1 for the next shapes (reset by save/restore or alpha(1)). */
    void alpha(float a);

    // ---- shapes
    void rect(float l, float t, float r, float b);
    void rrect(float l, float t, float r, float b, float rad);
    void circle(float cx, float cy, float r);
    void oval(float l, float t, float r, float b);
    void path(P p);
    void line(float x0, float y0, float x1, float y1);

    // ---- state
    void save();
    void restore();
    void clipRRect(float l, float t, float r, float b, float rad);
    void clipCircle(float cx, float cy, float r);
    void translate(float dx, float dy);
    void rotate(float deg, float px, float py);
    void scale(float sx, float sy, float px, float py);

    /** Bitmap emblems from Nova's own Runtutan video (assets nv134): tier 3..7 = flame pack, 8 = White Hole. */
    void emblem(int tier, float l, float t, float r, float b, boolean grey);

    /** Path as a list of ops (pure). Android/AWT surfaces convert and may cache by identity + version. */
    final class P {
        static final int M = 0, L = 1, Q = 2, C = 3, Z = 4;
        int[] op = new int[32];
        float[] v = new float[128];
        int n, nv, version;

        P reset() { n = 0; nv = 0; version++; return this; }
        private void o(int k) { if (n == op.length) op = java.util.Arrays.copyOf(op, n * 2); op[n++] = k; }
        private void f(float x) { if (nv == v.length) v = java.util.Arrays.copyOf(v, nv * 2); v[nv++] = x; }
        P moveTo(float x, float y) { o(M); f(x); f(y); version++; return this; }
        P lineTo(float x, float y) { o(L); f(x); f(y); version++; return this; }
        P quadTo(float x1, float y1, float x, float y) { o(Q); f(x1); f(y1); f(x); f(y); version++; return this; }
        P cubicTo(float x1, float y1, float x2, float y2, float x, float y) { o(C); f(x1); f(y1); f(x2); f(y2); f(x); f(y); version++; return this; }
        P close() { o(Z); version++; return this; }

        /** Polyline along an ellipse arc (degrees), optionally rotated by rot degrees around the centre. */
        P ellipseArc(float cx, float cy, float rx, float ry, float rot, float startDeg, float sweepDeg, int seg, boolean move) {
            double cr = Math.cos(Math.toRadians(rot)), sr = Math.sin(Math.toRadians(rot));
            for (int i = 0; i <= seg; i++) {
                double a = Math.toRadians(startDeg + sweepDeg * i / seg);
                double ex = rx * Math.cos(a), ey = ry * Math.sin(a);
                float x = (float) (cx + ex * cr - ey * sr), y = (float) (cy + ex * sr + ey * cr);
                if (i == 0 && move) moveTo(x, y); else lineTo(x, y);
            }
            return this;
        }
    }
}
