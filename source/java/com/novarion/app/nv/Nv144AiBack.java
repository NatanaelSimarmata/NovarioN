package com.novarion.app.nv;

import android.view.View;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * NovarioN 1.07 vc44 (worker "ai") — page-level Back handlers for the YouTube-mode page stack.
 * A page (e.g. the channel page with its in-channel search open) registers a handler; the hosts
 * (Nv140YtMode.Mode / PageDialog) ask the TOP page first on hardware/gesture Back. Weak keys: no leaks.
 */
final class Nv144AiBack {
    private Nv144AiBack() {}

    interface Fn { /** true = Back consumed by the page (host must not pop). */ boolean onBack(); }

    static final Map<View, Fn> MAP = new WeakHashMap<View, Fn>();

    static synchronized void set(View page, Fn fn) { if (page != null) { if (fn == null) MAP.remove(page); else MAP.put(page, fn); } }

    /** true when the given top page consumed the Back press. Never throws. */
    static boolean consume(View top) {
        if (top == null) return false;
        Fn f;
        synchronized (Nv144AiBack.class) { f = MAP.get(top); }
        if (f == null) return false;
        try { return f.onBack(); } catch (Throwable t) { return false; }
    }
}
