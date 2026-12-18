package com.novarion.app.nv;

/**
 * NovarioN 1.23 r18-perf (worker C, NOTES-169-perf.md): pure maths for the Dynamic Island
 * frame pacing / fluidity pass ("DI v+", reference-inspired only, presets untouched).
 * No android.* — VM-tested in qa169/perf.
 */
public final class Nv169PerfPure {
    private Nv169PerfPure() {}

    /**
     * Island art frame period. Playing = 33 ms (~30 fps, as before). Paused = 100 ms
     * breathing whether collapsed or expanded (before r18 an expanded card redrew at
     * 33 ms forever even while paused). Efisien doubling is applied by the caller
     * (Nv157Mode.frameDelay), exactly as before.
     */
    public static long framePeriodMs(boolean playing, boolean expanded) {
        return playing ? 33L : 100L;
    }

    /**
     * Spring easing: underdamped second-order step response (zeta 0.7, omega 8),
     * normalised to t in [0,1]. Zero start velocity, ~4.6% overshoot peaking near
     * t=0.55, settled by t=1. Exact endpoints so animations land precisely.
     * Replaces OvershootInterpolator(0.9/0.6) / DecelerateInterpolator on island
     * expand/collapse, top-panel grow and snap-back (durations unchanged).
     */
    public static float springEase(float t) {
        if (t <= 0f) return 0f;
        if (t >= 1f) return 1f;
        double zeta = 0.7, omega = 8.0;
        double wd = omega * Math.sqrt(1.0 - zeta * zeta);
        double env = Math.exp(-zeta * omega * t);
        double y = 1.0 - env * (Math.cos(wd * t) + (zeta / Math.sqrt(1.0 - zeta * zeta)) * Math.sin(wd * t));
        return (float) y;
    }

    /**
     * Time-based energy smoothing (was a fixed 0.08 step per Body/TopBg draw call, so
     * its speed depended on how many sub-views drew). Exponential approach with a
     * 220 ms time constant; dt clamped so a long stall cannot jump the value.
     */
    public static float energyStep(float cur, float target, long dtMs) {
        long dt = Math.max(0L, Math.min(250L, dtMs));
        if (dt == 0L) return cur;
        double k = 1.0 - Math.exp(-dt / 220.0);
        return (float) (cur + (target - cur) * k);
    }

    /** Waves edge-strip layout/insets re-check gate: at most once per 250 ms per strip. */
    public static boolean layoutCheckDue(long lastCheckMs, long nowMs) {
        return lastCheckMs == 0L || nowMs - lastCheckMs >= 250L || nowMs < lastCheckMs;
    }
}
