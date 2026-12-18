package com.novarion.app.nv;


public final class Nv169PerfPure {
    private Nv169PerfPure() {}


    public static long framePeriodMs(boolean playing, boolean expanded) {
        return playing ? 33L : 100L;
    }


    public static float springEase(float t) {
        if (t <= 0f) return 0f;
        if (t >= 1f) return 1f;
        double zeta = 0.7, omega = 8.0;
        double wd = omega * Math.sqrt(1.0 - zeta * zeta);
        double env = Math.exp(-zeta * omega * t);
        double y = 1.0 - env * (Math.cos(wd * t) + (zeta / Math.sqrt(1.0 - zeta * zeta)) * Math.sin(wd * t));
        return (float) y;
    }


    public static float energyStep(float cur, float target, long dtMs) {
        long dt = Math.max(0L, Math.min(250L, dtMs));
        if (dt == 0L) return cur;
        double k = 1.0 - Math.exp(-dt / 220.0);
        return (float) (cur + (target - cur) * k);
    }


    public static boolean layoutCheckDue(long lastCheckMs, long nowMs) {
        return lastCheckMs == 0L || nowMs - lastCheckMs >= 250L || nowMs < lastCheckMs;
    }
}
