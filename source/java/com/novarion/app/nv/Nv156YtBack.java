package com.novarion.app.nv;

import android.app.Dialog;
import android.os.Build;
import android.util.Log;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;


public final class Nv156YtBack {
    private Nv156YtBack() {}

    public static boolean supported() { return Build.VERSION.SDK_INT >= 33; }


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
