package com.novarion.app.nv;

/** NovarioN 1.08 (vc45): pure trim-window maths for Nv145Trim (no Android types -> VM-testable). Times in ms or us as named. */
public final class Nv145TrimMath {
    private Nv145TrimMath() {}

    /** Window length: the whole clip when it is shorter than max. */
    public static long window(long durMs, long maxMs) {
        if (durMs <= 0) return Math.max(0, maxMs);
        return Math.min(durMs, maxMs);
    }

    /** Clamp a window start so [start, start+win] stays inside [0, dur]. */
    public static long clampStart(long startMs, long durMs, long winMs) {
        long hi = Math.max(0, durMs - winMs);
        if (startMs < 0) return 0;
        return Math.min(startMs, hi);
    }

    /** Start after dragging the window by dxPx on a strip stripPx wide that represents durMs. */
    public static long drag(long startMs, float dxPx, float stripPx, long durMs, long winMs) {
        if (stripPx <= 0) return clampStart(startMs, durMs, winMs);
        long d = Math.round(dxPx / stripPx * durMs);
        return clampStart(startMs + d, durMs, winMs);
    }

    /** Start when the user taps at xPx: the window is centred on the tap. */
    public static long tap(float xPx, float stripPx, long durMs, long winMs) {
        if (stripPx <= 0) return 0;
        long c = Math.round(xPx / stripPx * durMs);
        return clampStart(c - winMs / 2, durMs, winMs);
    }

    /**
     * Keyframe-aligned cut start (no re-encode -> the first written sample must be a sync sample).
     * syncUs sorted ascending. Picks the sync sample nearest to startUs; a later sync is only allowed while
     * [key, key+win] still fits in the clip (small 50 ms tolerance), otherwise the previous one. Empty list -> 0.
     */
    public static long pickKey(long[] syncUs, long startUs, long durUs, long winUs) {
        if (syncUs == null || syncUs.length == 0) return 0;
        long prev = -1, next = -1;
        for (long s : syncUs) {
            if (s <= startUs) prev = s;
            else { next = s; break; }
        }
        boolean nextOk = next >= 0 && (durUs <= 0 || next + winUs <= durUs + 50_000L);
        if (prev < 0) return nextOk ? next : syncUs[0];
        if (!nextOk) return prev;
        return (next - startUs) < (startUs - prev) ? next : prev;
    }

    /** Exclusive end of the cut in source time. */
    public static long endUs(long keyUs, long winUs, long durUs) {
        long e = keyUs + winUs;
        return durUs > 0 ? Math.min(e, durUs) : e;
    }

    /** True when a sample at sampleUs belongs to the output [key, end). */
    public static boolean keep(long sampleUs, long keyUs, long endUs) { return sampleUs >= keyUs && sampleUs < endUs; }

    /** mm:ss,d label (Indonesian decimal comma is fine in all 6 languages here). */
    public static String label(long ms) {
        if (ms < 0) ms = 0;
        long s = ms / 1000, d = (ms % 1000) / 100;
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60) + "," + d;
    }
}
