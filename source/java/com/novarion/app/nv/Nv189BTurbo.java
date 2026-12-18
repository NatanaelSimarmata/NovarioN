package com.novarion.app.nv;

import android.app.Activity;
import android.os.Build;
import android.util.Log;
import android.view.Display;
import android.view.Window;
import android.view.WindowManager;
import java.lang.ref.WeakReference;

/**
 * NovarioN 1.23 r33 worker B task 14: Turbo = max performance, battery be
 * damned — everything the APP can really do, nothing faked:
 *  - Window.setSustainedPerformanceMode(true) (API 24+): asks the SoC for
 *    sustained peak clocks instead of thermal/battery-saver throttling.
 *  - Highest display refresh rate at the current resolution re-asserted on
 *    every player step (Nv157Mode.apply only runs on activity resume; a
 *    system battery-saver cap applied later is overridden by the request —
 *    the OS may still cap it, that part is not ours to disable).
 *  - Faster controller loop, sooner lyrics fallback, sharper cover/blur
 *    (Nv189BPure, wired in Nv145Pl/Nv145PlView) + existing Turbo lookahead
 *    (3 next songs, Nv157Mode) and image upscale.
 * Honest limits: no new permission; the system Battery Saver itself cannot
 * be turned off by an app; ExoPlayer LoadControl is built by the original
 * MusicService and is not rebuilt here (that would restart playback), so
 * stream buffer durations are unchanged. Leaving Turbo restores the window
 * exactly (sustained off, refresh preference cleared if we set it).
 * PUBLIC: called from Nv145Pl.
 */
public final class Nv189BTurbo {
    private Nv189BTurbo() {}

    static final String TAG = "Nv189BTurbo";
    private static WeakReference<Activity> LAST = new WeakReference<Activity>(null);
    private static boolean touched;
    private static int lastMode = -1;

    /** Called from the player controller step; no-ops unless mode/activity changed. */
    public static void apply(Activity a) {
        try {
            if (a == null || a.isFinishing()) return;
            int mode = Nv157Mode.mode();
            if (a == LAST.get() && mode == lastMode && (mode != Nv157SetPure.TURBO || touched)) return;
            LAST = new WeakReference<Activity>(a);
            lastMode = mode;
            Window w = a.getWindow();
            if (w == null) return;
            if (mode == Nv157SetPure.TURBO) {
                if (Build.VERSION.SDK_INT >= 24) w.setSustainedPerformanceMode(true);
                WindowManager.LayoutParams lp = w.getAttributes();
                Display d = Build.VERSION.SDK_INT >= 30 ? a.getDisplay()
                        : a.getWindowManager().getDefaultDisplay();
                if (d != null) {
                    Display.Mode cur = d.getMode();
                    Display.Mode[] ms = d.getSupportedModes();
                    if (cur != null && ms != null) {
                        int n = ms.length;
                        int[] ww = new int[n], hh = new int[n];
                        float[] hz = new float[n];
                        for (int i = 0; i < n; i++) {
                            ww[i] = ms[i].getPhysicalWidth();
                            hh[i] = ms[i].getPhysicalHeight();
                            hz[i] = ms[i].getRefreshRate();
                        }
                        int k = Nv157SetPure.pickMode(mode, ww, hh, hz,
                                cur.getPhysicalWidth(), cur.getPhysicalHeight());
                        if (k >= 0 && (lp.preferredDisplayModeId != ms[k].getModeId()
                                || lp.preferredRefreshRate != hz[k])) {
                            lp.preferredDisplayModeId = ms[k].getModeId();
                            lp.preferredRefreshRate = hz[k];
                            w.setAttributes(lp);
                        }
                    }
                }
                touched = true;
                Log.i(TAG, "turbo window: sustained + max refresh");
            } else if (touched) {
                if (Build.VERSION.SDK_INT >= 24) w.setSustainedPerformanceMode(false);
                WindowManager.LayoutParams lp = w.getAttributes();
                if (lp.preferredDisplayModeId != 0 || lp.preferredRefreshRate != 0f) {
                    lp.preferredDisplayModeId = 0;
                    lp.preferredRefreshRate = 0f;
                    w.setAttributes(lp);
                }
                touched = false;
                Log.i(TAG, "turbo window restored");
            }
        } catch (Throwable t) {
            Log.w(TAG, "apply", t);
        }
    }
}
