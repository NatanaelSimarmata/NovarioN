package com.novarion.app.nv;

import android.app.Activity;
import android.graphics.Rect;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.View;

/**
 * 1.23 r9 (worker pip): expand tap-through guard + PiP source-rect hint at the r9 aspect.
 * Public: called from Nv140WtMini / Nv140YtWatch / Nv158Pip (same package, but kept public per rule).
 * Decisions live in Nv160PipPure; rationale + evidence in NOTES-160-pip.md.
 */
public final class Nv160Pip {
    private Nv160Pip() {}

    // ------------------------------------------------------------------ expand guard
    static String guardId;
    static long guardUntilMs;

    /** An expand of this video just started (mini tap down / PiP expand): block other-video opens briefly. */
    public static void arm(String videoId) {
        if (videoId == null) return;
        guardId = videoId;
        guardUntilMs = SystemClock.uptimeMillis() + Nv160PipPure.GUARD_MS;
    }

    /** Arm for whatever video the watch page currently holds (mini touch down, before expand runs). */
    public static void armCurrent() {
        try {
            Nv140YtWatch.WPage p = Nv140YtWatch.CUR.get();
            if (p != null) arm(p.videoId);
        } catch (Throwable ignored) {}
    }

    /** True when opening newId right now would be the expand tap leaking into the feed/related list. */
    public static boolean blocked(String newId) {
        return Nv160PipPure.shouldBlockOpen(SystemClock.uptimeMillis(), guardUntilMs, guardId, newId);
    }

    // ------------------------------------------------------------------ hint at r9 aspect
    /**
     * Mini-sized source-rect hint like Nv159Pip.hint, but at the r9 PiP aspect (landscape/square
     * floored to 16:9) so hint, aspect ratio and window shape agree — Android's docs require the
     * hint bounds to match the aspect ratio for the transition. Null when not computable.
     */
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
