package com.novarion.app.nv;

import android.content.Context;
import android.os.PowerManager;
import android.os.SystemClock;

/**
 * NovarioN 1.23 r15 (worker D): screen state for the perf gates (Nv166PerfPure).
 * PowerManager.isInteractive() is a binder call, so the result is cached for
 * 400 ms — callers are draw/tick loops that run far more often than that.
 * Fail-open: any error (or no context yet) reports screen ON, so a gate can
 * never hide or freeze a visible feature.
 */
public final class Nv166Perf {
    private Nv166Perf() {}

    private static volatile boolean cachedOn = true;
    private static volatile long cachedAt;

    public static boolean screenOn(Context c) {
        long now = SystemClock.uptimeMillis();
        if (now - cachedAt < 400) return cachedOn;
        boolean on = true;
        try {
            Context ctx = c != null ? c : NvCtx.ctx();
            if (ctx != null) {
                PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
                if (pm != null) on = pm.isInteractive();
            }
        } catch (Throwable ignored) { on = true; }
        cachedOn = on;
        cachedAt = now;
        return on;
    }
}
