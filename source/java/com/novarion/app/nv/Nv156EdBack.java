package com.novarion.app.nv;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * NovarioN 1.23 r5 (worker ed) item 13: phone Back (button AND gesture) in every editor = the same as the top-left X
 * (Simpan / Batalkan proyek / Lanjut edit, Nv132Proj.exitAsk), after closing what is open (fullscreen, tool panel, a
 * tool's own sub-mode).
 *
 * Root cause of "Back discards immediately": the app manifest has android:enableOnBackInvokedCallback="true" (targetSdk 36).
 * From Android 13 the system then delivers Back as an OnBackInvokedCallback and NOT as a KEYCODE_BACK key event; a plain
 * android.app.Dialog registers its own default callback = Dialog.onBackPressed() -> cancel() -> dismiss(). The editors only
 * had a DialogInterface.OnKeyListener, which never runs there, so the editor dialog was dismissed without the question.
 * On Android 12 and older (Nova's Samsung A12) the key listener still works.
 *
 * Fix: install() keeps the key listener (Android <= 12) AND registers an OnBackInvokedCallback with PRIORITY_DEFAULT on the
 * editor dialog's window (above the Dialog's system-priority default), Android 13+. When that registration succeeded the dialog
 * is also made non-cancelable, so the framework's default can never dismiss it silently. One press arriving through both
 * paths is handled once (250 ms).
 *
 * Tools (other workers) with their own sub-mode (selected layer, expanded "^" grid, ...) can push a handler: Back asks the
 * newest handler first; true = consumed.
 */
public final class Nv156EdBack {
    private Nv156EdBack() {}
    static final String TAG = "Nv156EdBack";

    public interface Fn { /** true = Back consumed (the editor must not go further). */ boolean onBack(); }

    static final Map<Dialog, List<Fn>> INNER = new WeakHashMap<Dialog, List<Fn>>();
    static final Map<Dialog, long[]> LAST = new WeakHashMap<Dialog, long[]>();
    static final Map<Object, String> CLEAN = new WeakHashMap<Object, String>();

    /** A tool's own Back layer (e.g. "deselect the overlay"). Call remove() when it is gone. Main thread. */
    public static void push(Dialog d, Fn f) {
        if (d == null || f == null) return;
        List<Fn> l = INNER.get(d);
        if (l == null) { l = new ArrayList<Fn>(); INNER.put(d, l); }
        l.remove(f); l.add(f);
    }
    public static void remove(Dialog d, Fn f) { List<Fn> l = d == null ? null : INNER.get(d); if (l != null) l.remove(f); }

    /** true when a pushed tool handler consumed the press (newest first). */
    static boolean inner(Dialog d) {
        List<Fn> l = INNER.get(d);
        if (l == null) return false;
        for (int i = l.size() - 1; i >= 0; i--) {
            Fn f = l.get(i);
            try { if (f.onBack()) return true; } catch (Throwable t) { Log.w(TAG, "inner", t); }
        }
        return false;
    }

    /** One Back press: inner handlers, then the editor's own order (onBack = "if (!sh.back()) askExit();"). */
    public static void fire(Dialog d, Runnable onBack) {
        long now = SystemClock.uptimeMillis();
        long[] last = LAST.get(d);
        if (last == null) { last = new long[1]; LAST.put(d, last); }
        if (!Nv156EdPure.accept(last[0], now)) return;
        last[0] = now;
        if (inner(d)) return;
        try { onBack.run(); } catch (Throwable t) { Log.w(TAG, "back", t); }
    }

    /** Replaces the editor dialog's Back handling (call once, before or right after show()). Never throws. */
    public static void install(final Dialog d, final Runnable onBack) {
        if (d == null || onBack == null) return;
        d.setOnKeyListener(new DialogInterface.OnKeyListener() {
            public boolean onKey(DialogInterface x, int k, KeyEvent e) {
                if (k != KeyEvent.KEYCODE_BACK) return false;
                if (e.getAction() == KeyEvent.ACTION_UP && !e.isCanceled()) fire(d, onBack);
                return true;
            }
        });
        if (Build.VERSION.SDK_INT >= 33) {
            boolean ok = false;
            try { ok = Api33.register(d, onBack); } catch (Throwable t) { Log.w(TAG, "register", t); }
            if (ok) { try { d.setCancelable(false); } catch (Throwable ignored) {} }
        }
    }

    /** Separate class: only loaded on Android 13+ (android.window.* does not exist below). */
    static final class Api33 {
        static boolean register(final Dialog d, final Runnable onBack) {
            android.window.OnBackInvokedDispatcher disp = d.getOnBackInvokedDispatcher();
            if (disp == null) return false;
            disp.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    new android.window.OnBackInvokedCallback() { public void onBackInvoked() { fire(d, onBack); } });
            return true;
        }
    }

    // ------------------------------------------------------------------ "changed since open / last save"
    /** Called from the editor's baseline(): snap = state now, userEdited = the undo stack has a user step. */
    public static void baseline(Object editor, String snap, boolean userEdited) {
        if (editor == null) return;
        CLEAN.put(editor, Nv156EdPure.nextClean(CLEAN.get(editor), snap, userEdited));
    }
    /** After a successful save without leaving (not used by the current editors: Simpan closes them). */
    public static void saved(Object editor, String snap) { if (editor != null && snap != null) CLEAN.put(editor, snap); }
    /** Unknown = changed. */
    public static boolean changed(Object editor, String now) { return Nv156EdPure.changed(editor == null ? null : CLEAN.get(editor), now); }
}
