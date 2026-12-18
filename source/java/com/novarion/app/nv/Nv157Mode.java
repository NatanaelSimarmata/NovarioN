package com.novarion.app.nv;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Display;
import android.view.Window;
import android.view.WindowManager;

/**
 * NovarioN 1.23 r6 #4 (worker set): central "Mode" API (Pengaturan › Tampilan › Mode) — Efisien / Netral / Turbo.
 * Default Netral = exactly the 1.23 r5 behaviour: every query returns its input / the old value and the window is never touched.
 * Other code asks here (cheap, cached volatile int):
 *   mode(), efisien(), turbo(), animate(), animMs(base), frameDelay(base), blur(), lookahead(), imgUrl(url, px).
 */
public final class Nv157Mode {
    private Nv157Mode() {}

    static final String TAG = "NvMode157";
    static final String K_MODE = "nv157_mode";

    private static volatile int cached = -1;

    static SharedPreferences sp() { return NvCtx.prefs(); }

    /** Nv157SetPure.EFISIEN / NETRAL / TURBO. */
    public static int mode() {
        int c = cached;
        if (c >= 0) return c;
        int m = Nv157SetPure.MODE_DEFAULT;
        try { SharedPreferences p = sp(); if (p != null) m = Nv157SetPure.modeOrDefault(p.getInt(K_MODE, Nv157SetPure.MODE_DEFAULT)); } catch (Throwable ignored) {}
        cached = m;
        return m;
    }

    static void set(int m) {
        m = Nv157SetPure.modeOrDefault(m);
        try { sp().edit().putInt(K_MODE, m).apply(); } catch (Throwable t) { Log.w(TAG, "save", t); }
        cached = m;
    }

    public static boolean efisien() { return mode() == Nv157SetPure.EFISIEN; }
    public static boolean turbo() { return mode() == Nv157SetPure.TURBO; }
    public static boolean netral() { return mode() == Nv157SetPure.NETRAL; }
    /** false in Efisien: skip purely decorative animations (e.g. background parallax slide). */
    public static boolean animate() { return !efisien(); }
    /** Duration for our own animators (Efisien = half). */
    public static long animMs(long base) { return Nv157SetPure.animMs(mode(), base); }
    /** Redraw delay for our own animated views (Efisien = double delay = half fps). */
    public static long frameDelay(long base) { return Nv157SetPure.frameDelay(mode(), base); }
    /** false in Efisien: no RenderEffect blur / glass blur. */
    public static boolean blur() { return !efisien(); }
    /** Next songs whose lossless source is looked up ahead (Netral 2 = 1.23 behaviour, Efisien 0, Turbo 3). */
    public static int lookahead() { return Nv157SetPure.lookahead(mode()); }
    /** Thumbnail URL for NvUtil.image (Netral: unchanged). */
    public static String imgUrl(String url, int px) {
        try { return Nv157SetPure.img(mode(), url, px); } catch (Throwable t) { return url; }
    }

    // ------------------------------------------------------------------ refresh rate (window preference)
    private static boolean inited;
    /** true once we changed a window's preference (so switching back to Netral resets it once). */
    private static volatile boolean touched;

    /** From Nv105.init (MainActivity start). Registers the resume hook; applies to the current activity. */
    public static void init(Context c) {
        if (inited || c == null) return;
        inited = true;
        try {
            if (c instanceof Activity) apply((Activity) c);
            Context ac = c.getApplicationContext();
            Application ap = ac instanceof Application ? (Application) ac : (c instanceof Activity ? ((Activity) c).getApplication() : null);
            if (ap == null) return;
            ap.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                public void onActivityCreated(Activity a, Bundle b) {}
                public void onActivityStarted(Activity a) {}
                public void onActivityResumed(Activity a) { apply(a); }
                public void onActivityPaused(Activity a) {}
                public void onActivityStopped(Activity a) {}
                public void onActivitySaveInstanceState(Activity a, Bundle b) {}
                public void onActivityDestroyed(Activity a) {}
            });
        } catch (Throwable t) { Log.w(TAG, "init", t); }
    }

    /** Netral: nothing (unless we touched it before -> reset to "app has no preference"). */
    static void apply(Activity a) {
        if (a == null || Build.VERSION.SDK_INT < 23) return;
        try {
            int m = mode();
            Window w = a.getWindow();
            if (w == null) return;
            WindowManager.LayoutParams lp = w.getAttributes();
            if (m == Nv157SetPure.NETRAL) {
                if (!touched) return;
                if (lp.preferredDisplayModeId != 0 || lp.preferredRefreshRate != 0f) {
                    lp.preferredDisplayModeId = 0;
                    lp.preferredRefreshRate = 0f;
                    w.setAttributes(lp);
                }
                return;
            }
            Display d = Build.VERSION.SDK_INT >= 30 ? a.getDisplay() : a.getWindowManager().getDefaultDisplay();
            if (d == null) return;
            Display.Mode cur = d.getMode();
            Display.Mode[] ms = d.getSupportedModes();
            if (cur == null || ms == null || ms.length == 0) return;
            int n = ms.length;
            int[] ww = new int[n], hh = new int[n];
            float[] hz = new float[n];
            for (int i = 0; i < n; i++) { ww[i] = ms[i].getPhysicalWidth(); hh[i] = ms[i].getPhysicalHeight(); hz[i] = ms[i].getRefreshRate(); }
            int k = Nv157SetPure.pickMode(m, ww, hh, hz, cur.getPhysicalWidth(), cur.getPhysicalHeight());
            if (k < 0) return;
            int id = ms[k].getModeId();
            if (lp.preferredDisplayModeId == id) return;
            lp.preferredDisplayModeId = id;
            lp.preferredRefreshRate = hz[k];
            w.setAttributes(lp);
            touched = true;
            Log.i(TAG, "mode " + m + " -> display mode " + id + " " + hz[k] + " Hz");
        } catch (Throwable t) { Log.w(TAG, "apply", t); }
    }
}
