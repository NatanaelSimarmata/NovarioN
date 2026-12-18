package com.novarion.app.nv;

import android.app.Activity;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import androidx.navigation.NavHostController;
import androidx.navigation.Navigator;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.21 bug 8: a tap made while a screen transition is running landed on the OUTGOING screen (it is still drawn
 * on top while it animates out, and Pengaturan rows share positions). Now:
 *  - a touch that STARTS during a NavHost transition is never given to the outgoing screen; the gesture is held and
 *    delivered as soon as the transition ends, so it lands on the new screen;
 *  - no fixed timer: release happens on the frame the transition finishes, and at the latest after 400 ms (lag-safe),
 *    and a transition state that never clears (stuck) is ignored after 1.2 s, so touch can never stay blocked;
 *  - touches outside transitions are passed straight through (zero cost).
 * Called from MainActivity.dispatchTouchEvent (patch121).
 */
public final class Nv121Touch {
    static final String TAG = "Nv121Touch";
    static final long MAX_HOLD = 400, STUCK = 1200;
    private Nv121Touch() {}

    static final List<MotionEvent> Q = new ArrayList<MotionEvent>();
    static boolean holding, replaying;
    static long holdStart;
    static Activity holdAct;
    static Object stuckSet; static long stuckSince;

    public static boolean gate(Activity a, MotionEvent e) {
        try {
            if (replaying) return false;
            if (holding) {
                Q.add(MotionEvent.obtain(e));
                return true;
            }
            if (e.getActionMasked() != MotionEvent.ACTION_DOWN) return false;
            if (!transitioning()) return false;
            holding = true; holdAct = a; holdStart = SystemClock.uptimeMillis();
            Q.add(MotionEvent.obtain(e));
            NvUtil.MAIN.post(CHECK);
            return true;
        } catch (Throwable t) { Log.w(TAG, "gate", t); release(); return false; }
    }

    static final Runnable CHECK = new Runnable() { public void run() {
        if (!holding) return;
        boolean busy;
        try { busy = transitioning(); } catch (Throwable t) { busy = false; }
        if (!busy || SystemClock.uptimeMillis() - holdStart >= MAX_HOLD) flush();
        else NvUtil.MAIN.postDelayed(this, 8);
    }};

    static void flush() {
        Activity a = holdAct;
        List<MotionEvent> l = new ArrayList<MotionEvent>(Q);
        Q.clear(); holding = false; holdAct = null;
        replaying = true;
        try {
            for (MotionEvent m : l) {
                try { if (a != null && !a.isFinishing()) a.dispatchTouchEvent(m); } catch (Throwable t) { Log.w(TAG, "replay", t); }
                m.recycle();
            }
        } finally { replaying = false; }
    }

    static void release() {
        for (MotionEvent m : Q) try { m.recycle(); } catch (Throwable ignored) {}
        Q.clear(); holding = false; holdAct = null;
    }

    /** True while the NavHost's ComposeNavigator has entries in transition (enter/exit animation running). */
    static boolean transitioning() {
        NavHostController nav = Nv120Pg.navc();
        if (nav == null || nav.impl == null) return false;
        java.util.Map m = nav.impl._navigatorProvider._navigators;
        if (m == null) return false;
        for (Object o : m.values()) {
            if (!(o instanceof androidx.navigation.compose.ComposeNavigator)) continue;
            Navigator n = (Navigator) o;
            if (!n.isAttached) continue;
            Object v = n.getState()._transitionsInProgress.getValue();
            if (!(v instanceof java.util.Set) || ((java.util.Set) v).isEmpty()) { stuckSet = null; return false; }
            long now = SystemClock.uptimeMillis();
            if (v != stuckSet) { stuckSet = v; stuckSince = now; return true; }
            return now - stuckSince < STUCK;
        }
        return false;
    }
}
