package com.novarion.app.nv;

/**
 * 1.23 r17 worker D (QS tile visuals ONLY): pure math for the listening effect shown over the
 * user's app while the Penelusuran Lagu tile service listens (reference screenshot
 * tasks/r17-penelusuran-effect.jpg: centred white soundwave bars of varying heights, soft glow,
 * dimmed background, "Sebentar lagi..." below). No android.* here; Nv168Qs draws it.
 * Recognition/service/flow logic is untouched — this only decides bar heights and when the
 * visual may go away, mirroring the existing flow's own state flags.
 */
public final class Nv168QsPure {
    private Nv168QsPure() {}

    /** Bars in the reference effect. */
    public static final int BARS = 7;

    /** Poll cadence for the dismiss check (visual only; far below any flow timing). */
    public static final long POLL_MS = 120L;

    /**
     * If the service never confirmed foreground and the trampoline timeout (2.5 s, existing
     * TRAMPOLINE_MAX_MS) also somehow did not finish the activity, the effect still goes away
     * after this grace instead of covering the screen forever. The service watchdog (75 s)
     * bounds the normal listening case long before this matters.
     */
    public static final long START_GRACE_MS = 4000L;

    // Base heights (fraction of max) left-to-right, shaped like the reference: short, tall,
    // medium, tallest centre, medium-tall, tall, short.
    private static final double[] BASE = {0.34, 0.72, 0.52, 1.00, 0.62, 0.80, 0.40};

    /**
     * Height fraction (0.18..1.0) of bar {@code i} at {@code tMs} since the effect appeared.
     * Each bar breathes on its own phase so the row reads as a live soundwave, never flat and
     * never collapsing to nothing. Deterministic; safe for any i/t (clamped/wrapped).
     */
    public static double barHeight(int i, long tMs) {
        int idx = ((i % BARS) + BARS) % BARS;
        double phase = (tMs / 1000.0) * (2.6 + 0.45 * idx) + idx * 1.7;
        double wave = 0.5 + 0.5 * Math.sin(phase);          // 0..1
        double h = BASE[idx] * (0.45 + 0.55 * wave);
        if (h < 0.18) h = 0.18;
        if (h > 1.0) h = 1.0;
        return h;
    }

    /** Clamp a microphone level to 0..1 (NaN counts as silence). */
    public static double clampLevel(double level) {
        if (Double.isNaN(level) || level < 0) return 0;
        return level > 1 ? 1 : level;
    }

    /** Smooth a displayed level toward the newest real microphone level. */
    public static double smoothLevel(double shown, double target) {
        double t = clampLevel(target);
        double s = clampLevel(shown);
        // rise fast (sound is heard at once), fall slower (no flicker)
        return s + (t - s) * (t > s ? 0.55 : 0.18);
    }

    /**
     * 298: height fraction of bar {@code i} driven by the REAL microphone
     * {@code level} (0 silence .. 1 loud, RMS from Nv146RcPure.level):
     * silence = short idle bars, stronger/clearer sound = longer bars
     * (Google Song Search look). Monotonic in level for fixed i/t.
     */
    public static double levelBarHeight(int i, long tMs, double level) {
        int idx = ((i % BARS) + BARS) % BARS;
        double lvl = clampLevel(level);
        double phase = (tMs / 1000.0) * (2.6 + 0.45 * idx) + idx * 1.7;
        double wave = 0.5 + 0.5 * Math.sin(phase);          // 0..1
        double h = BASE[idx] * (0.16 + 0.84 * lvl * (0.55 + 0.45 * wave))
                + 0.05 * wave * (1.0 - lvl);
        if (h < 0.12) h = 0.12;
        if (h > 1.0) h = 1.0;
        return h;
    }

    /**
     * May the effect dismiss itself now? Exactly when the existing flow is done listening:
     * the service is no longer running AND no trampoline start is still pending, and either we
     * actually saw the service running (normal finish/stop/blocked/result — svcRunning flips
     * false in finishOpen/cancelRun/stopListening/AMB_BLOCKED) or the start grace elapsed
     * without it ever running (start refused; the fallback notification/panel owns the flow).
     * While starting (trampPending) or listening (svcRunning) the effect always stays.
     */
    public static boolean shouldDismiss(boolean seenRunning, boolean svcRunning,
                                        boolean trampPending, long elapsedMs) {
        if (svcRunning || trampPending) return false;
        return seenRunning || elapsedMs >= START_GRACE_MS;
    }
}
