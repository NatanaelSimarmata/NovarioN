package com.novarion.app.nv;

import android.app.Dialog;
import android.os.Build;
import android.util.Log;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

/**
 * 1.23 r5 worker "yt", item 2: explicit Back callback for the YouTube NovarioN watch page (Nv140YtWatch.WPage) on Android 13+.
 * The app manifest has android:enableOnBackInvokedCallback="true" (original Metrolist manifest), so on API 33+ the phone
 * Back never reaches Dialog key listeners; it goes to the window's OnBackInvokedDispatcher, whose system default callback
 * cancels (= closes) the dialog. A PRIORITY_DEFAULT callback outranks that system callback, so Back runs goBack() (˅ mini tab).
 * Registered in WPage.onStart (the dispatcher is cleared when the dialog window is removed), unregistered in onStop.
 * Only loaded on API 33+ (callers check {@link #supported()} first).
 */
public final class Nv156YtBack {
    private Nv156YtBack() {}

    public static boolean supported() { return Build.VERSION.SDK_INT >= 33; }

    /** Returns the registered callback (keep it for {@link #unregister}) or null. */
    public static Object register(Dialog d, final Runnable r) {
        if (!supported() || d == null || r == null) return null;
        try {
            OnBackInvokedCallback cb = new OnBackInvokedCallback() { public void onBackInvoked() { r.run(); } };
            d.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb);
            return cb;
        } catch (Throwable t) { Log.w("Nv156YtBack", "register", t); return null; }
    }

    public static void unregister(Dialog d, Object cb) {
        if (!supported() || d == null || !(cb instanceof OnBackInvokedCallback)) return;
        try { d.getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback((OnBackInvokedCallback) cb); }
        catch (Throwable t) { Log.w("Nv156YtBack", "unregister", t); }
    }
}
