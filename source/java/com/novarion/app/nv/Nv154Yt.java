package com.novarion.app.nv;

import android.util.Log;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavGraph;
import androidx.navigation.NavHostController;

/**
 * 1.23 r3 (vc23, fix build 3) worker "yt", item 3 (phone item 22 Nt): the YouTube-lobby ⚙ opens the MAIN Pengaturan tab hub
 * (route "you": Dengar bersama, Volume Suara & Equalizer, YouTube Music/Spotify cards (hidden in YouTube mode, 1.23 C3),
 * Akun NovarioN, Ubah, Tentang — the screen of the bottom-nav ⚙ tab) instead of the 'Ubah' 8-tile page (route "settings").
 *
 * The switch goes through the REAL bottom-nav click (Nv113.goTab, captured by patch113) so the NavHost does exactly what a tap
 * on the Pengaturan tab does (popUpTo start + saveState/restoreState, nav bar shows Pengaturan selected). If that tab had a page
 * open from before (restored [you, settings…]) we pop back to the hub root once, so the hub itself is always what shows.
 * Fallback when the nav-bar click is not captured yet: plain navigate("you") push (Back then lands on the page below).
 * Nv152Yt keeps the r2 behaviour around it (mode window hidden only when the hub is RESUMED, mini video moves above + keeps
 * playing, Back from the hub -> YouTube, YT Music/Spotify cards hidden).
 */
public final class Nv154Yt {
    private Nv154Yt() {}

    static final String TAG = "Nv154Yt";

    /** Give up waiting for the hub entry after this long (then the mode simply comes back, as in r2). */
    static final long DETECT_LIMIT_MS = 4000;

    /** Open the Pengaturan tab hub on the music NavHost. true = a navigation was issued. */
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

    /** A "you" entry exists in the back stack. */
    static boolean hubInQueue(NavHostController n) {
        if (n == null) return false;
        try {
            for (Object o : n.impl.backQueue)
                if (o instanceof NavBackStackEntry && Nv154YtPure.HUB.equals(Nv152Yt.route((NavBackStackEntry) o))) return true;
        } catch (Throwable t) { Log.w(TAG, "hubInQueue", t); }
        return false;
    }

    /** Pop the pages above the top-most hub entry (keeps the hub). Same as NavController.popBackStack("you", false). */
    static boolean popToHub(NavHostController n) {
        if (n == null) return false;
        try {
            boolean p = n.impl.popBackStackInternal$navigation_runtime_release(Nv154YtPure.HUB, false, false);
            if (p) n.impl.dispatchOnDestinationChanged$navigation_runtime_release();
            return p;
        } catch (Throwable t) { Log.w(TAG, "popToHub", t); return false; }
    }

    /** Id of the first real screen entry (tab root under the hub after the tab switch); graphs skipped. */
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
