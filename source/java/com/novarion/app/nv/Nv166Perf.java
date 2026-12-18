package com.novarion.app.nv;

import android.content.Context;
import android.os.PowerManager;
import android.os.SystemClock;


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
