package com.novarion.app.nv;

import android.util.Log;
import androidx.navigation.NavBackStackEntry;
import kotlin.jvm.functions.Function2;


public final class Nv143LbSheets {
    private Nv143LbSheets() {}

    static final String TAG = "Nv143Lb";


    static boolean nestedCaller(StackTraceElement[] st) {
        if (st == null) return false;

        int n = Math.min(st.length, 10);
        for (int i = 0; i < n; i++) {
            String c = st[i] == null ? null : st[i].getClassName();
            if (c == null) continue;
            if (c.startsWith("com.metrolist.music.ui.player.")) return true;
            if (c.startsWith("com.metrolist.music.MainActivity")) return false;
        }
        return false;
    }


    static boolean blocked(boolean[] alive, float[] pr, boolean[] nested, boolean[] seen) {
        boolean anyRoot = false, nestedOpen = false, rootOpen = false;
        for (int i = 0; i < pr.length; i++) {
            if (!alive[i]) continue;
            boolean open;
            if (pr[i] <= 0.02f) { seen[i] = true; open = false; }
            else open = seen[i];
            if (nested[i]) { if (open) nestedOpen = true; continue; }
            anyRoot = true;
            if (open) rootOpen = true;
        }
        if (rootOpen) return true;
        return !anyRoot && nestedOpen;
    }

    static final Function2 FIND_JOB = new Function2() {
        public Object invoke(Object acc, Object el) { return acc == null && el instanceof kotlinx.coroutines.Job ? el : acc; }
    };


    static boolean alive(Object scope) {
        try {
            if (!(scope instanceof kotlinx.coroutines.CoroutineScope)) return true;
            kotlin.coroutines.CoroutineContext cx = ((kotlinx.coroutines.CoroutineScope) scope).getCoroutineContext();
            if (cx == null) return true;
            Object j = cx.fold(null, FIND_JOB);
            return !(j instanceof kotlinx.coroutines.Job) || ((kotlinx.coroutines.Job) j).isActive();
        } catch (Throwable t) { return true; }
    }

    static NavBackStackEntry top() {
        try { NavBackStackEntry e = Nv120Pg.top(); if (e != null) return e; } catch (Throwable ignored) {}
        try {
            androidx.navigation.NavHostController n = Nv110Lib.NAV.get();
            return n == null ? null : n.impl.getCurrentBackStackEntry$navigation_runtime_release();
        } catch (Throwable t) { return null; }
    }

    static String topId() { NavBackStackEntry e = top(); return e == null ? null : e.id; }

    static long lastLog;

    static void logBlocked() {
        long now = android.os.SystemClock.uptimeMillis();
        if (now - lastLog < 3000) return;
        lastLog = now;
        try { Log.i(TAG, "hotspot refused: bottom sheet open"); } catch (Throwable ignored) {}
    }
}
