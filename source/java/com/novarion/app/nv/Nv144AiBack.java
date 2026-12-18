package com.novarion.app.nv;

import android.view.View;

import java.util.Map;
import java.util.WeakHashMap;


final class Nv144AiBack {
    private Nv144AiBack() {}

    interface Fn {  boolean onBack(); }

    static final Map<View, Fn> MAP = new WeakHashMap<View, Fn>();

    static synchronized void set(View page, Fn fn) { if (page != null) { if (fn == null) MAP.remove(page); else MAP.put(page, fn); } }


    static boolean consume(View top) {
        if (top == null) return false;
        Fn f;
        synchronized (Nv144AiBack.class) { f = MAP.get(top); }
        if (f == null) return false;
        try { return f.onBack(); } catch (Throwable t) { return false; }
    }
}
