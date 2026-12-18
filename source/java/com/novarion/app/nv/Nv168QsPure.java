package com.novarion.app.nv;


public final class Nv168QsPure {
    private Nv168QsPure() {}


    public static final int BARS = 7;


    public static final long POLL_MS = 120L;


    public static final long START_GRACE_MS = 4000L;


    private static final double[] BASE = {0.34, 0.72, 0.52, 1.00, 0.62, 0.80, 0.40};


    public static double barHeight(int i, long tMs) {
        int idx = ((i % BARS) + BARS) % BARS;
        double phase = (tMs / 1000.0) * (2.6 + 0.45 * idx) + idx * 1.7;
        double wave = 0.5 + 0.5 * Math.sin(phase);
        double h = BASE[idx] * (0.45 + 0.55 * wave);
        if (h < 0.18) h = 0.18;
        if (h > 1.0) h = 1.0;
        return h;
    }


    public static double clampLevel(double level) {
        if (Double.isNaN(level) || level < 0) return 0;
        return level > 1 ? 1 : level;
    }


    public static double smoothLevel(double shown, double target) {
        double t = clampLevel(target);
        double s = clampLevel(shown);

        return s + (t - s) * (t > s ? 0.55 : 0.18);
    }


    public static double levelBarHeight(int i, long tMs, double level) {
        int idx = ((i % BARS) + BARS) % BARS;
        double lvl = clampLevel(level);
        double phase = (tMs / 1000.0) * (2.6 + 0.45 * idx) + idx * 1.7;
        double wave = 0.5 + 0.5 * Math.sin(phase);
        double h = BASE[idx] * (0.16 + 0.84 * lvl * (0.55 + 0.45 * wave))
                + 0.05 * wave * (1.0 - lvl);
        if (h < 0.12) h = 0.12;
        if (h > 1.0) h = 1.0;
        return h;
    }


    public static boolean shouldDismiss(boolean seenRunning, boolean svcRunning,
                                        boolean trampPending, long elapsedMs) {
        if (svcRunning || trampPending) return false;
        return seenRunning || elapsedMs >= START_GRACE_MS;
    }
}
