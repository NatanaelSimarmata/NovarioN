package com.novarion.app.nv;

import android.app.Activity;
import android.app.PictureInPictureParams;
import android.util.Log;


public final class Nv161Pip {
    private Nv161Pip() {}

    static final String TAG = "Nv158Pip";


    public static boolean enterWithFallback(Activity a, PictureInPictureParams full,
                                            PictureInPictureParams minimal) {
        if (a == null) return false;
        try { if (a.isInPictureInPictureMode()) return true; } catch (Throwable ignored) {}
        if (full != null) {
            try {
                if (a.enterPictureInPictureMode(full)) return true;
                Log.w(TAG, "enter full params refused, trying minimal");
            } catch (Throwable t) { Log.w(TAG, "enter full params", t); }
        }
        if (minimal != null) {
            try {
                if (a.enterPictureInPictureMode(minimal)) return true;
                Log.w(TAG, "enter minimal params refused, trying plain");
            } catch (Throwable t) { Log.w(TAG, "enter minimal params", t); }
        }
        try {


            a.enterPictureInPictureMode();
            return true;
        } catch (Throwable t) { Log.w(TAG, "enter plain", t); return false; }
    }


    public static boolean setParamsWithFallback(Activity a, PictureInPictureParams full,
                                                PictureInPictureParams minimal) {
        if (a == null) return false;
        if (full != null) {
            try { a.setPictureInPictureParams(full); return true; }
            catch (Throwable t) { Log.w(TAG, "setParams full", t); }
        }
        if (minimal != null) {
            try { a.setPictureInPictureParams(minimal); return true; }
            catch (Throwable t) { Log.w(TAG, "setParams minimal", t); }
        }
        return false;
    }
}
