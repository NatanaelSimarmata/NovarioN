package com.novarion.app.nv;


public final class Nv158PerfPure {
    private Nv158PerfPure() {}


    public static int linesAbove(float ay, float zoom, float lh, int margin) {
        if (lh <= 0f || zoom <= 0f) return margin;
        return (int) Math.ceil(ay / (zoom * lh)) + margin;
    }


    public static int linesBelow(float ay, float h, float zoom, float lh, int margin) {
        if (lh <= 0f || zoom <= 0f) return margin;
        return (int) Math.ceil(Math.max(0f, h - ay) / (zoom * lh)) + margin;
    }


    public static boolean runVisible(float x0, float x1, float vis0, float vis1) {
        return x1 >= vis0 && x0 <= vis1;
    }


    public static int cacheSlot(int line, int cap) {
        if (cap <= 0) return -1;
        int m = line % cap;
        return m < 0 ? m + cap : m;
    }


    public static int glowKey(float glow) {
        if (glow <= 0f) return 0;
        if (glow >= 1f) return 20;
        return Math.round(glow * 20f);
    }


    public static void windowsInto(long[] outs, long xf, long total, long[] starts, long[] ends) {
        int n = outs == null ? 0 : outs.length;
        if (starts == null || ends == null) return;
        if (n > starts.length) n = starts.length;
        if (n > ends.length) n = ends.length;
        long off = 0;
        for (int i = 0; i < n; i++) {
            starts[i] = i == 0 ? 0 : off + xf / 2;
            off += outs[i] - xf;
        }
        for (int i = 0; i < n; i++) ends[i] = i + 1 < n ? starts[i + 1] : Math.max(starts[i] + 1, total);
    }


    public static float fitSize(float measuredW, float size, float max) {
        return measuredW > max && measuredW > 0f ? Math.max(size * 0.6f, size * max / measuredW) : size;
    }
}
