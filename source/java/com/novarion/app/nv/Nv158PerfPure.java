package com.novarion.app.nv;

/**
 * NovarioN Truth Final r7 item 18 (worker perf): pure helpers for the lyric-template renderers.
 * No android.* so qa158/perf can test them on the JVM. Everything here is allocation-free per call
 * (callers pass reusable output arrays) and must reproduce the pre-r7-perf math exactly where it
 * replaces existing code (windows), or only decide culling/cache slots (no visual change).
 */
public final class Nv158PerfPure {
    private Nv158PerfPure() {}

    /** Lines above the cursor line that can be on screen: anchor ay px from top, zoom Z, line height lh, plus tilt margin. */
    public static int linesAbove(float ay, float zoom, float lh, int margin) {
        if (lh <= 0f || zoom <= 0f) return margin;
        return (int) Math.ceil(ay / (zoom * lh)) + margin;
    }

    /** Lines below the cursor line that can be on screen (anchor ay px from top of an H px frame). */
    public static int linesBelow(float ay, float h, float zoom, float lh, int margin) {
        if (lh <= 0f || zoom <= 0f) return margin;
        return (int) Math.ceil(Math.max(0f, h - ay) / (zoom * lh)) + margin;
    }

    /** True when a text run [x0, x1] (world px) intersects the visible world window [vis0, vis1]. */
    public static boolean runVisible(float x0, float x1, float vis0, float vis1) {
        return x1 >= vis0 && x0 <= vis1;
    }

    /** Ring slot for a cached line strip: same line always maps to the same slot for a given capacity. */
    public static int cacheSlot(int line, int cap) {
        if (cap <= 0) return -1;
        int m = line % cap;
        return m < 0 ? m + cap : m;
    }

    /** Quantised glow strength for cache keys (slider steps of 0.05; same bake reused inside a step). */
    public static int glowKey(float glow) {
        if (glow <= 0f) return 0;
        if (glow >= 1f) return 20;
        return Math.round(glow * 20f);
    }

    /**
     * Part switch windows into caller-owned arrays — byte-for-byte the same math as
     * {@link Nv152VtPure#windows(long[], long, long)} (which allocates 3 arrays per call; the
     * preview/export fill path runs it every frame). starts/ends must hold outs.length entries.
     */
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

    /** Font size that fits width w into max (same rule as the templates' fitSize, given a measured w). */
    public static float fitSize(float measuredW, float size, float max) {
        return measuredW > max && measuredW > 0f ? Math.max(size * 0.6f, size * max / measuredW) : size;
    }
}
