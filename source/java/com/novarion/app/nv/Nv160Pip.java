package com.novarion.app.nv;

import android.app.Activity;
import android.graphics.Rect;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.View;


public final class Nv160Pip {
    private Nv160Pip() {}


    static String guardId;
    static long guardUntilMs;


    public static void arm(String videoId) {
        if (videoId == null) return;
        guardId = videoId;
        guardUntilMs = SystemClock.uptimeMillis() + Nv160PipPure.GUARD_MS;
    }


    public static void armCurrent() {
        try {
            Nv140YtWatch.WPage p = Nv140YtWatch.CUR.get();
            if (p != null) arm(p.videoId);
        } catch (Throwable ignored) {}
    }


    public static boolean blocked(String newId) {
        return Nv160PipPure.shouldBlockOpen(SystemClock.uptimeMillis(), guardUntilMs, guardId, newId);
    }


    public static Rect hint(Activity a, View srcView, double aspect) {
        try {
            if (a == null || srcView == null) return null;
            Rect src = new Rect();
            if (!srcView.getGlobalVisibleRect(src) || src.width() <= 0 || src.height() <= 0) return null;
            DisplayMetrics dm = a.getResources().getDisplayMetrics();
            int[] r = Nv159PipPure.hintRect(src.left, src.top, src.right, src.bottom,
                    dm.widthPixels, dm.heightPixels, dm.density, aspect);
            return r == null ? null : new Rect(r[0], r[1], r[2], r[3]);
        } catch (Throwable t) { return null; }
    }
}
