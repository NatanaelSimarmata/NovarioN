package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.GapComposer;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavHostController;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function4;

/**
 * NovarioN 1.20 (vc24) fix 2: the Playlist Kamu / Favorit / playlist pages are a normal NavHost screen (route "nv120page")
 * instead of a full-screen window, so the mini player, Buat poster and every other screen/sheet sit above / around it
 * like on any other page. Keeps the Dialog API (show / dismiss / isShowing / setOnDismissListener) so callers are unchanged.
 * If the NavHost is not reachable it falls back to the old full-screen window.
 */
public final class Nv120Pg extends Dialog {
    static final String TAG = "Nv120Pg";
    public static final String ROUTE = "nv120page";
    static final HashMap<String, Nv120Pg> BY_ID = new HashMap<String, Nv120Pg>();
    static volatile Nv120Pg pending;
    static volatile WeakReference<NavHostController> NAVH = new WeakReference<NavHostController>(null);

    final Activity a;
    final Nv120.Th th;
    final FrameLayout holder;
    String entryId;
    boolean alive, dead, fallback, fired;
    android.content.DialogInterface.OnDismissListener odl;

    Nv120Pg(Activity a, Nv120.Th th) {
        super(a, th.dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        this.a = a;
        this.th = th;
        holder = new FrameLayout(a);
        holder.setBackgroundColor(th.bg);
        holder.setClickable(true); // touches never fall through to the screen below
    }

    static int dp(Context c, float v) { return Nv120.dp(c, v); }

    static int navBar(Context c) {
        try {
            int id = c.getResources().getIdentifier("navigation_bar_height", "dimen", "android");
            if (id > 0) return c.getResources().getDimensionPixelSize(id);
        } catch (Throwable ignored) {}
        return dp(c, 24);
    }

    @Override public void setContentView(View v) {
        holder.removeAllViews();
        try { if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v); } catch (Throwable ignored) {}
        holder.addView(v, new FrameLayout.LayoutParams(-1, -1));
    }

    @Override public void setOnDismissListener(android.content.DialogInterface.OnDismissListener l) { odl = l; }

    @Override public boolean isShowing() { return fallback ? super.isShowing() : (alive && !dead) || pending == this; }

    @Override public void show() {
        if (alive || dead) return;
        // page padding: below the status bar; at the bottom room for the mini player + navigation bar
        holder.setPadding(0, Nv120.statusBar(a), 0, navBar(a) + dp(a, 76));
        pending = this;
        boolean ok = false;
        try { ok = Nv119Menu.nav(ROUTE); } catch (Throwable t) { Log.w(TAG, "nav", t); }
        if (!ok) {
            try {
                NavHostController n = NAVH.get();
                if (n == null) n = Nv110Lib.NAV.get();
                if (n != null) { NavHostController.navigate$default(n, ROUTE, null, 6); ok = true; }
            } catch (Throwable t) { Log.w(TAG, "nav2", t); }
        }
        if (!ok) { pending = null; showWindow(); }
    }

    /** 1.11 vc48 task 7: open as its own full-screen window ABOVE a dialog that is already on screen (e.g. the
     *  "Volume Suara & Equalizer" window). The NavHost route would be drawn in the activity BEHIND that dialog, so the
     *  page was only visible after Back closed the EQ screen. A window: on top at once, Back closes only this page. */
    public void showAbove() {
        if (alive || dead) return;
        if (pending == this) pending = null;
        showWindow();
    }

    /** Old behaviour (1.20 vc23): full-screen window. Only when the NavHost cannot be reached. */
    void showWindow() {
        fallback = true;
        holder.setPadding(0, Nv120.statusBar(a), 0, navBar(a));
        super.setContentView(holder);
        Window w = getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(th.bg));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            try { w.setStatusBarColor(th.bg); w.setNavigationBarColor(th.bg); } catch (Throwable ignored) {}
        }
        super.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface x) { fire(); }
        });
        super.show();
    }

    void fire() {
        if (fired) return;
        fired = true;
        try { if (odl != null) odl.onDismiss(this); } catch (Throwable ignored) {}
    }

    @Override public void dismiss() {
        if (fallback) { try { super.dismiss(); } catch (Throwable ignored) {} return; }
        if (pending == this) pending = null;
        if (dead) return;
        dead = true;
        // vc25 bug 1: pop our own entry when it is on top (the "<" button and every dismiss(page) call). When it is not on
        // top (another screen above it), it is popped later only once it is on top again (see content()).
        if (alive) popIfTop(entryId);
        fire();
    }

    /**
     * vc25 root cause (bugs 1, 2, 6, 7): NavHostController.getBackStackEntry() in this R8 build is not the "current entry"
     * getter - it is an inlined getBackStackEntry("search_input") lookup, so isTop() was always false: the "<" button never
     * popped the page (dead page stayed on screen), and content() later posted a blind popBackStack() that popped whatever
     * screen was on top at that moment (tab jumped back to Pengaturan, blank / blended tab screens, faded page after a
     * new cover). Now: the real current entry (NavControllerImpl.getCurrentBackStackEntry) and pops only of our own entry.
     */
    static NavHostController navc() {
        NavHostController n = NAVH.get();
        if (n == null) {
            try {
                Object c = Nv119Menu.NAVC.get();
                if (c instanceof androidx.navigation.internal.NavControllerImpl) n = ((androidx.navigation.internal.NavControllerImpl) c).navController;
            } catch (Throwable ignored) {}
        }
        return n;
    }

    static NavBackStackEntry top() {
        try {
            NavHostController n = navc();
            return n == null ? null : n.impl.getCurrentBackStackEntry$navigation_runtime_release();
        } catch (Throwable t) { return null; }
    }

    static boolean popIfTop(String id) {
        if (id == null) return false;
        try {
            NavHostController n = navc();
            NavBackStackEntry e = top();
            if (n != null && e != null && id.equals(e.id)) return n.popBackStack();
        } catch (Throwable t) { Log.w(TAG, "pop", t); }
        return false;
    }

    boolean isTop() {
        NavBackStackEntry e = top();
        return e != null && entryId != null && entryId.equals(e.id);
    }

    /** Same page entry, new content (e.g. Playlist Kamu refreshed after creating a playlist). */
    boolean replace(View content) {
        if (fallback ? !super.isShowing() : (dead || !(alive || pending == this))) return false;
        setContentView(content);
        return true;
    }

    // =================================================================== NavHost content of "nv120page"
    static Nv120Pg bind(String id, NavBackStackEntry e) {
        Nv120Pg p = BY_ID.get(id);
        if (p == null && pending != null) {
            p = pending;
            pending = null;
            p.entryId = id;
            p.alive = true;
            BY_ID.put(id, p);
            final Nv120Pg fp = p;
            final String fid = id;
            try {
                e.getLifecycle().addObserver(new androidx.lifecycle.DefaultLifecycleObserver() {
                    public void onCreate(androidx.lifecycle.LifecycleOwner o) {}
                    public void onStart(androidx.lifecycle.LifecycleOwner o) {}
                    public void onResume(androidx.lifecycle.LifecycleOwner o) {}
                    public void onPause(androidx.lifecycle.LifecycleOwner o) {}
                    public void onStop(androidx.lifecycle.LifecycleOwner o) {}
                    public void onDestroy(androidx.lifecycle.LifecycleOwner o) {
                        BY_ID.remove(fid);
                        fp.alive = false;
                        fp.dead = true;
                        fp.fire();
                    }
                });
            } catch (Throwable t) { Log.w(TAG, "lifecycle", t); }
        }
        return p;
    }

    static final Function1 UPDATE = new Function1() { public Object invoke(Object o) { return Unit.INSTANCE; } };

    static void content(NavHostController nav, Object entry, Composer composer) {
        if (nav != null) {
            NAVH = new WeakReference<NavHostController>(nav);
            try { if (Nv110Lib.NAV.get() == null) Nv110Lib.NAV = new WeakReference<NavHostController>(nav); } catch (Throwable ignored) {}
        }
        GapComposer g = (GapComposer) composer;
        g.startReplaceGroup(0x4e563230);
        try {
            NavBackStackEntry e = (NavBackStackEntry) entry;
            final Nv120Pg p = bind(e.id, e);
            if (p == null || p.dead) {
                // restored after the app was closed, or already dismissed: leave the empty page
                // vc25: only ever pop OUR entry, and only while it is still the top screen when the post runs
                final String eid = e.id;
                NvUtil.MAIN.post(new Runnable() { public void run() { popIfTop(eid); } });
            }
            final View v = p != null ? p.holder : null;
            Function1 factory = new Function1() { public Object invoke(Object o) {
                if (v == null) return new View((Context) o);
                try { if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v); } catch (Throwable ignored) {}
                return v;
            }};
            AndroidView_androidKt.AndroidView(factory, SizeKt.fillMaxSize(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), UPDATE, composer, 0, 0);
        } catch (Throwable t) { Log.w(TAG, "content", t); }
        g.end(false);
    }

    /** Function4 registered for the route (scope, entry, composer, changed). */
    public static final class Host implements Function4 {
        final NavHostController nav;
        public Host(NavHostController nav) { this.nav = nav; }
        public Object invoke(Object scope, Object entry, Object composer, Object changed) {
            content(nav, entry, (Composer) composer);
            return Unit.INSTANCE;
        }
    }
}
