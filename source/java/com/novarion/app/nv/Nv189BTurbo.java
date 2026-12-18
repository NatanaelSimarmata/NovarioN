package com.novarion.app.nv;

import android.app.Activity;
import android.os.Build;
import android.util.Log;
import android.view.Display;
import android.view.Window;
import android.view.WindowManager;
import java.lang.ref.WeakReference;


public final class Nv189BTurbo {
    private Nv189BTurbo() {}

    static final String TAG = "Nv189BTurbo";
    private static WeakReference<Activity> LAST = new WeakReference<Activity>(null);
    private static boolean touched;
    private static int lastMode = -1;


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
