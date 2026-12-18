package com.novarion.app.nv;


final class Nv156PsPure {
    private Nv156PsPure() {}

    static final float EPS = 1e-4f;

    static final float K_W = 440f, K_H = 660f, K_PAD = 120f;
    static final float KS_MIN = 0.5f, KS_MAX = 1.5f;


    static float keep(float cur, float oldDef, float newDef) { return Math.abs(cur - oldDef) <= EPS ? newDef : cur; }
    static int keep(int cur, int oldDef, int newDef) { return cur == oldDef ? newDef : cur; }
    static boolean keep(boolean cur, boolean oldDef, boolean newDef) { return cur == oldDef ? newDef : cur; }


    static float clampKs(float v) { return v < KS_MIN ? KS_MIN : v > KS_MAX ? KS_MAX : v; }
    static float clampOff(float v) { return v < -1f ? -1f : v > 1f ? 1f : v; }
    static float normRot(float r) { r %= 360f; if (r > 180f) r -= 360f; if (r < -180f) r += 360f; return r; }


    static float[] place(float l, float t, float r, float b, float rot, float dx, float dy, float ks, float drot, int W, int H) {
        float k = clampKs(ks);
        float cx = (l + r) / 2f + dx * W, cy = (t + b) / 2f + dy * H, hw = (r - l) / 2f * k, hh = (b - t) / 2f * k;
        return new float[]{cx - hw, cy - hh, cx + hw, cy + hh, rot + drot};
    }


    static boolean inRot(float px, float py, float cx, float cy, float w, float h, float rotDeg, float slop) {
        double a = Math.toRadians(-rotDeg);
        float dx = px - cx, dy = py - cy;
        float qx = (float) (dx * Math.cos(a) - dy * Math.sin(a)), qy = (float) (dx * Math.sin(a) + dy * Math.cos(a));
        return Math.abs(qx) <= w / 2f + slop && Math.abs(qy) <= h / 2f + slop;
    }


    static float[] corners(float cx, float cy, float w, float h, float rotDeg) {
        double a = Math.toRadians(rotDeg);
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        float[] u = {-w / 2, -h / 2, w / 2, -h / 2, w / 2, h / 2, -w / 2, h / 2}, o = new float[8];
        for (int i = 0; i < 4; i++) { o[i * 2] = cx + u[i * 2] * c - u[i * 2 + 1] * s; o[i * 2 + 1] = cy + u[i * 2] * s + u[i * 2 + 1] * c; }
        return o;
    }


    static int hit(float[][] quads, float px, float py, float slop) {
        for (int i = quads.length - 1; i >= 0; i--) {
            float[] q = quads[i];
            if (q != null && q[2] > 1 && q[3] > 1 && inRot(px, py, q[0], q[1], q[2], q[3], q[4], slop)) return i;
        }
        return -1;
    }


    static float klasikAspect() { return K_W / K_H; }

    static float[] klasikDst(float l, float t, float r, float b) {
        float k = (r - l) / K_W;
        return new float[]{l - K_PAD * k, t - K_PAD * k, r + K_PAD * k, b + K_PAD * k};
    }

    static int[] klasikBitmap(int bucket) {
        float F = bucket / K_W;
        return new int[]{Math.round((K_W + 2 * K_PAD) * F), Math.round((K_H + 2 * K_PAD) * F)};
    }

    static int klasikBucket(int wantW) { return Math.max(160, Math.min(1024, (wantW + 63) / 64 * 64)); }


    static int eff(int perCard, int group) { return perCard != 0 ? perCard : group; }
    static double lum(int argb) {
        double r = ((argb >> 16) & 255) / 255.0, g = ((argb >> 8) & 255) / 255.0, b = (argb & 255) / 255.0;
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b);
    }
    static double lin(double c) { return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4); }
    static boolean light(int argb) { return lum(argb) > 0.36; }

    static int ink(int bg) { return light(bg) ? 0xFF1E1B25 : 0xFFFFFFFF; }
    static int ink2(int bg) { return light(bg) ? 0xFF4A4552 : 0xCCFFFFFF; }
    static int dark(int c, float k) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return 0xFF000000 | (Math.round(r * (1 - k)) << 16) | (Math.round(g * (1 - k)) << 8) | Math.round(b * (1 - k));
    }

    static int ksToSeek(float ks) { return Math.round((clampKs(ks) - KS_MIN) / (KS_MAX - KS_MIN) * 100f); }
    static float seekToKs(int v) { return clampKs(KS_MIN + (KS_MAX - KS_MIN) * Math.max(0, Math.min(100, v)) / 100f); }
}
