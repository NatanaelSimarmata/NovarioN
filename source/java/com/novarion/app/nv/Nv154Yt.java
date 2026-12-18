package com.novarion.app.nv;

import android.util.Log;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavGraph;
import androidx.navigation.NavHostController;


public final class Nv154Yt {
    private Nv154Yt() {}

    static final String TAG = "Nv154Yt";


    static final long DETECT_LIMIT_MS = 4000;


    static boolean openHub(NavHostController n) {
        boolean ok = false;
        try { ok = Nv113.goTab(Nv154YtPure.HUB); } catch (Throwable t) { Log.w(TAG, "goTab", t); }
        if (ok) return true;
        try { ok = Nv119Menu.nav(Nv154YtPure.HUB); } catch (Throwable t) { Log.w(TAG, "nav1", t); }
        if (ok) return true;
        if (n == null) return false;
        try { NavHostController.navigate$default(n, Nv154YtPure.HUB, null, 6); return true; } catch (Throwable t) { Log.w(TAG, "nav2", t); }
        return false;
    }


    static boolean hubInQueue(NavHostController n) {
        if (n == null) return false;
        try {
            for (Object o : n.impl.backQueue)
                if (o instanceof NavBackStackEntry && Nv154YtPure.HUB.equals(Nv152Yt.route((NavBackStackEntry) o))) return true;
        } catch (Throwable t) { Log.w(TAG, "hubInQueue", t); }
        return false;
    }


    static boolean popToHub(NavHostController n) {
        if (n == null) return false;
        try {
            boolean p = n.impl.popBackStackInternal$navigation_runtime_release(Nv154YtPure.HUB, false, false);
            if (p) n.impl.dispatchOnDestinationChanged$navigation_runtime_release();
            return p;
        } catch (Throwable t) { Log.w(TAG, "popToHub", t); return false; }
    }


    static String firstScreenId(NavHostController n) {
        if (n == null) return null;
        try {
            for (Object o : n.impl.backQueue) {
                if (!(o instanceof NavBackStackEntry)) continue;
                NavBackStackEntry e = (NavBackStackEntry) o;
                if (e.destination instanceof NavGraph) continue;
                return e.id;
            }
        } catch (Throwable t) { Log.w(TAG, "root", t); }
        return null;
    }
}
