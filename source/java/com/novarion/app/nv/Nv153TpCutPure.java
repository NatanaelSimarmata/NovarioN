package com.novarion.app.nv;


final class Nv153TpCutPure {
    private Nv153TpCutPure() {}

    static final int TOL_MIN = 0, TOL_MAX = 100, TOL_DEF = 35;


    static float threshold(int tol) {
        int t = Math.max(TOL_MIN, Math.min(TOL_MAX, tol));
        return 10f + t * 1.1f;
    }

    static int r(int c) { return (c >> 16) & 255; }
    static int g(int c) { return (c >> 8) & 255; }
    static int b(int c) { return c & 255; }
    static int a(int c) { return (c >>> 24); }

    static float dist(int c, int k) {
        int dr = r(c) - r(k), dg = g(c) - g(k), db = b(c) - b(k);
        return (float) Math.sqrt(dr * dr + dg * dg + db * db);
    }


    static int[] borderColours(int[] px, int w, int h) {
        if (px == null || w <= 0 || h <= 0 || px.length < w * h) return new int[0];
        int[] cnt = new int[4096];
        long[] sr = new long[4096], sg = new long[4096], sb = new long[4096];
        int n = 0;
        int step = Math.max(1, (2 * (w + h)) / 4000);
        for (int i = 0, k = 0; i < w; i++, k++) { if (k % step == 0) { n += add(px[i], cnt, sr, sg, sb); n += add(px[(h - 1) * w + i], cnt, sr, sg, sb); } }
        for (int j = 1, k = 0; j < h - 1; j++, k++) { if (k % step == 0) { n += add(px[j * w], cnt, sr, sg, sb); n += add(px[j * w + w - 1], cnt, sr, sg, sb); } }
        if (n == 0) return new int[0];
        int[] out = new int[4];
        int m = 0;
        boolean[] used = new boolean[4096];
        while (m < 4) {
            int best = -1;
            for (int q = 0; q < 4096; q++) if (!used[q] && cnt[q] > 0 && (best < 0 || cnt[q] > cnt[best])) best = q;
            if (best < 0 || cnt[best] * 100 < n * 8) break;
            used[best] = true;

            long R = sr[best], G = sg[best], B = sb[best]; int C = cnt[best];
            int br = best >> 8, bg = (best >> 4) & 15, bb = best & 15;
            for (int dr = -1; dr <= 1; dr++) for (int dg = -1; dg <= 1; dg++) for (int db = -1; db <= 1; db++) {
                int rr = br + dr, gg = bg + dg, b2 = bb + db;
                if (rr < 0 || gg < 0 || b2 < 0 || rr > 15 || gg > 15 || b2 > 15) continue;
                int q = (rr << 8) | (gg << 4) | b2;
                if (used[q] && q != best) continue;
                if (q != best && cnt[q] > 0) { used[q] = true; R += sr[q]; G += sg[q]; B += sb[q]; C += cnt[q]; }
            }
            out[m++] = 0xFF000000 | ((int) (R / C) << 16) | ((int) (G / C) << 8) | (int) (B / C);
        }
        int[] o = new int[m];
        System.arraycopy(out, 0, o, 0, m);
        return o;
    }

    private static int add(int c, int[] cnt, long[] sr, long[] sg, long[] sb) {
        if (a(c) < 128) return 0;
        int q = ((r(c) >> 4) << 8) | ((g(c) >> 4) << 4) | (b(c) >> 4);
        cnt[q]++; sr[q] += r(c); sg[q] += g(c); sb[q] += b(c);
        return 1;
    }


    static float borderMatch(int[] px, int w, int h, int[] bgs, int tol) {
        if (px == null || bgs == null || bgs.length == 0 || w <= 0 || h <= 0) return 0f;
        float T = threshold(tol);
        int n = 0, ok = 0;
        for (int i = 0; i < w; i++) for (int e = 0; e < 2; e++) {
            int c = px[(e == 0 ? 0 : h - 1) * w + i];
            if (a(c) < 128) continue;
            n++; if (near(c, bgs) <= T) ok++;
        }
        for (int j = 1; j < h - 1; j++) for (int e = 0; e < 2; e++) {
            int c = px[j * w + (e == 0 ? 0 : w - 1)];
            if (a(c) < 128) continue;
            n++; if (near(c, bgs) <= T) ok++;
        }
        return n == 0 ? 0f : ok / (float) n;
    }


    static float near(int c, int[] bgs) {
        float d = Float.MAX_VALUE;
        for (int k : bgs) { float x = dist(c, k); if (x < d) d = x; }
        return d;
    }


    static boolean plainBorder(int[] px, int w, int h) {
        int[] bgs = borderColours(px, w, h);
        if (bgs.length == 0) return false;
        return borderMatch(px, w, h, bgs, TOL_DEF) >= 0.60f;
    }


    static final class Res {
        int[] px;
        int removed;
        int minX, minY, maxX, maxY = -1;
    }


    static Res clean(int[] src, int w, int h, int tol) {
        if (src == null || w <= 0 || h <= 0 || src.length < w * h) return null;
        int N = w * h;
        int[] bgs = borderColours(src, w, h);
        float T = threshold(tol);

        float[] d = new float[N];
        for (int i = 0; i < N; i++) {
            int c = src[i];
            d[i] = a(c) < 16 ? 0f : bgs.length == 0 ? Float.MAX_VALUE : near(c, bgs);
        }
        byte[] st = new byte[N];
        int[] q = new int[N];
        int qh = 0, qt = 0;
        for (int x = 0; x < w; x++) { qt = seed(x, d, st, q, qt, T); qt = seed((h - 1) * w + x, d, st, q, qt, T); }
        for (int y = 1; y < h - 1; y++) { qt = seed(y * w, d, st, q, qt, T); qt = seed(y * w + w - 1, d, st, q, qt, T); }
        while (qh < qt) {
            int i = q[qh++];
            int x = i % w, y = i / w;
            if (x > 0) qt = seed(i - 1, d, st, q, qt, T);
            if (x < w - 1) qt = seed(i + 1, d, st, q, qt, T);
            if (y > 0) qt = seed(i - w, d, st, q, qt, T);
            if (y < h - 1) qt = seed(i + w, d, st, q, qt, T);
        }

        boolean[] edge = new boolean[N];
        if (bgs.length > 0) for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int i = y * w + x; if (st[i] == 0 && touches(st, x, y, w, h)) edge[i] = true; }
        Res r = new Res();
        int[] o = new int[N];
        r.minX = w; r.minY = h; r.maxX = -1; r.maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                int c = src[i];
                int al;
                if (st[i] == 1) { o[i] = c & 0x00FFFFFF; r.removed++; continue; }
                al = a(c);
                if (edge[i]) {


                    int bg = nearest(c, bgs);
                    float k = coverage(src, d, st, edge, x, y, w, h, c, bg, T);
                    al = Math.round(al * k);
                    c = decontaminate(c, bg, k);
                }
                o[i] = (al << 24) | (c & 0x00FFFFFF);
                if (al > 24) { if (x < r.minX) r.minX = x; if (x > r.maxX) r.maxX = x; if (y < r.minY) r.minY = y; if (y > r.maxY) r.maxY = y; }
            }
        }
        r.px = o;
        return r;
    }


    static float coverage(int[] src, float[] d, byte[] st, boolean[] edge, int x, int y, int w, int h, int c, int bg, float T) {
        float best = -1f;
        for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) {
            int xx = x + dx, yy = y + dy;
            if (xx < 0 || yy < 0 || xx >= w || yy >= h) continue;
            int j = yy * w + xx;
            if (st[j] != 0 || edge[j] || a(src[j]) < 128) continue;
            float f = dist(src[j], bg);
            if (f > best) best = f;
        }
        float k;
        if (best > T) k = dist(c, bg) / best;
        else k = (d[y * w + x] - T) / Math.max(1f, T);
        k = Math.max(0f, Math.min(1f, k));
        return 0.15f + 0.85f * k;
    }

    private static int seed(int i, float[] d, byte[] st, int[] q, int qt, float T) {
        if (st[i] != 0 || d[i] > T) return qt;
        st[i] = 1;
        q[qt++] = i;
        return qt;
    }

    private static boolean touches(byte[] st, int x, int y, int w, int h) {
        for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
            if (dx == 0 && dy == 0) continue;
            int xx = x + dx, yy = y + dy;
            if (xx < 0 || yy < 0 || xx >= w || yy >= h) continue;
            if (st[yy * w + xx] == 1) return true;
        }
        return false;
    }

    static int nearest(int c, int[] bgs) {
        int best = bgs[0]; float d = Float.MAX_VALUE;
        for (int k : bgs) { float x = dist(c, k); if (x < d) { d = x; best = k; } }
        return best;
    }


    static int decontaminate(int c, int bg, float k) {
        if (k >= 0.999f) return c;
        float kk = Math.max(0.15f, k);
        int R = clamp(Math.round((r(c) - (1 - kk) * r(bg)) / kk)), G = clamp(Math.round((g(c) - (1 - kk) * g(bg)) / kk)),
                B = clamp(Math.round((b(c) - (1 - kk) * b(bg)) / kk));
        return (c & 0xFF000000) | (R << 16) | (G << 8) | B;
    }

    static int clamp(int v) { return v < 0 ? 0 : v > 255 ? 255 : v; }


    static int[] crop(Res r, int w, int h) {
        if (r == null || r.maxY < 0 || r.maxX < 0) return null;
        int m = Math.max(1, Math.round(Math.max(w, h) * 0.02f));
        int x0 = Math.max(0, r.minX - m), y0 = Math.max(0, r.minY - m), x1 = Math.min(w - 1, r.maxX + m), y1 = Math.min(h - 1, r.maxY + m);
        return new int[]{x0, y0, x1 - x0 + 1, y1 - y0 + 1};
    }


    static boolean useful(Res r, int w, int h) {
        if (r == null || r.maxY < 0) return false;
        long N = (long) w * h;
        return r.removed >= N / 100 && r.removed <= N * 97 / 100;
    }


    static String fileName(String origKey, int mode, int tol) {
        long hsh = 1125899906842597L;
        String s = (origKey == null ? "" : origKey) + "|" + mode + "|" + tol;
        for (int i = 0; i < s.length(); i++) hsh = 31 * hsh + s.charAt(i);
        return "cut_" + Long.toHexString(hsh) + ".png";
    }
}
