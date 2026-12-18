package com.novarion.app.nv;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavHostController;
import com.metrolist.music.utils.SearchRoutes;
import com.metrolist.music.viewmodels.OnlineSearchViewModel;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

/**
 * NovarioN 1.09 vc46 worker "fx", task 1: offline search RESULTS page (Nova's photo 22:23: endless faded skeleton after
 * submitting "top one" offline, no card).
 *
 * Cause: OnlineSearchViewModel loads the summary once; on failure summaryPage stays null -> skeleton forever. The phone in
 * the photo still showed mobile signal and no Offline pill, i.e. Android reported a network (INTERNET capability) without
 * working internet, so the 1.07/1.08 card (which needs a confirmed offline) never appeared.
 *
 * Fix (overlay in MainActivity's decor, nothing in Compose touched):
 *  - on route search/{query}, read the page's OnlineSearchViewModel (NavBackStackEntry.getViewModelStore().map): loaded =
 *    summaryPage != null or a filter page exists.
 *  - not loaded + (offline confirmed, or after 5 s a generate_204 probe fails) -> a centred themed "Kamu sedang offline"
 *    card over the results area (panel hides the skeleton) with Buka Unduhan / Putar acak and "Menunggu koneksi…".
 *  - while shown: probe every 3 s (never while confirmed offline); once it answers 204 -> "Kembali online — mencari lagi…",
 *    the same search is opened again (pop + navigate SearchRoutes.resultRoute(vm.query)) and the card disappears.
 *  - the 1.08 bottom / above-keyboard card (Nv144Of) hides while this card shows: only one card at a time.
 */
public final class Nv146FxSr {
    private Nv146FxSr() {}

    static final String TAG = "Nv146FxSr";
    static final String[] PROBES = {"https://www.youtube.com/generate_204", "https://connectivitycheck.gstatic.com/generate_204"};

    static boolean inited;
    static int resumed;
    static WeakReference<Activity> ACT = new WeakReference<Activity>(null);
    static boolean ticking;

    // page state (main thread)
    static String entry; static long since;
    static volatile boolean probing;
    static long lastProbe = -1;
    static volatile boolean unreachable;
    static boolean probeOkAfterCard;
    static boolean centerShown, rerunDone;
    static String query;
    static View panel; static TextView status, subT, shuffleB; static ObjectAnimator pulse;
    static int panelKey;
    static boolean noDl, lastLoaded = true;

    static String t(String k) { return Nv146Fx.t(k); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    /** true while the centred card is visible (Nv144Of then hides its bottom card and the pill). */
    public static boolean centerShown() { return centerShown; }

    /** true while a results page is open whose search has NOT loaded: that page belongs to this card, not to the 1.08 bottom card. */
    public static boolean ownsPage() { return centerShown || (entry != null && !lastLoaded); }

    /** Called from Nv144Of.init (same start-up hook). */
    static void init(Context c) {
        if (inited || c == null) return;
        inited = true;
        try {
            Context app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
            Application ap = app instanceof Application ? (Application) app : (c instanceof Activity ? ((Activity) c).getApplication() : null);
            if (c instanceof Activity && isMain((Activity) c)) { ACT = new WeakReference<Activity>((Activity) c); resumed = 1; kick(); }
            if (ap != null) ap.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                public void onActivityCreated(Activity a, Bundle b) {}
                public void onActivityStarted(Activity a) {}
                public void onActivityResumed(Activity a) {
                    if (!isMain(a)) return;
                    if (ACT.get() != a) { hide(); panel = null; }
                    ACT = new WeakReference<Activity>(a); resumed = 1; kick();
                }
                public void onActivityPaused(Activity a) { if (isMain(a)) resumed = 0; }
                public void onActivityStopped(Activity a) {}
                public void onActivitySaveInstanceState(Activity a, Bundle b) {}
                public void onActivityDestroyed(Activity a) { if (ACT.get() == a) { ACT = new WeakReference<Activity>(null); panel = null; centerShown = false; } }
            });
            Nv144Of.LISTENERS.add(new Runnable() { public void run() { lastProbe = -1; kick(); } });   // offline <-> online: check now
        } catch (Throwable t) { Log.w(TAG, "init", t); }
    }

    static boolean isMain(Activity a) { return a != null && "com.metrolist.music.MainActivity".equals(a.getClass().getName()); }

    static void kick() {
        if (ticking) return;
        ticking = true;
        NvUtil.MAIN.post(TICK);
    }

    static final Runnable TICK = new Runnable() { public void run() {
        ticking = false;
        try { step(); } catch (Throwable t) { Log.w(TAG, "step", t); }
        if (resumed > 0) { ticking = true; NvUtil.MAIN.postDelayed(this, 700); }
    }};

    static void step() {
        Activity a = ACT.get();
        if (a == null) return;
        NavBackStackEntry e = null;
        try { e = Nv143LbSheets.top(); } catch (Throwable ignored) {}
        String route = e == null ? null : Nv144OfPure.routeOf(String.valueOf(e.destination));
        if (!Nv146FxPure.isResults(route)) { if (entry != null) { entry = null; lastLoaded = true; hide(); } return; }
        long now = SystemClock.elapsedRealtime();
        if (!Nv144Of.eq(entry, e.id)) {
            entry = e.id; since = now; lastProbe = -1; unreachable = false; probeOkAfterCard = false; rerunDone = false; query = null;
            hide();
        }
        OnlineSearchViewModel vm = vm(e);
        if (vm != null && vm.query != null) query = vm.query;
        boolean loaded = loaded(vm);
        lastLoaded = loaded;
        boolean off = Nv144Of.isOffline();
        boolean sheet = false;
        try { sheet = Nv112.sheetOpen(); } catch (Throwable ignored) {}
        if (Nv146FxPure.needProbe(now, since, lastProbe, probing, loaded, off, centerShown)) probe();
        if (loaded) unreachable = false;
        if (Nv146FxPure.rerun(centerShown, off, probeOkAfterCard, loaded) && !rerunDone) {
            rerunDone = true;
            if (status != null) status.setText(t("fx146_sr_back"));
            final String id = entry, q = query;
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() { rerun(id, q); } }, 650);
            return;
        }
        if (rerunDone) return;   // waiting for the new page
        boolean want = Nv146FxPure.wantCenter(off, unreachable, loaded, sheet);
        if (want) show(a); else hide();
    }

    /** The results page's view model (Hilt, scoped to the NavBackStackEntry). */
    static OnlineSearchViewModel vm(NavBackStackEntry e) {
        try {
            for (Object o : e.getViewModelStore().map.values()) if (o instanceof OnlineSearchViewModel) return (OnlineSearchViewModel) o;
        } catch (Throwable ignored) {}
        return null;
    }

    /** Summary page loaded, or a filter (Lagu / Video / …) page loaded. Unknown view model -> treat as loaded (never cover real results). */
    static boolean loaded(OnlineSearchViewModel vm) {
        if (vm == null) return true;
        try {
            if (vm.summaryPage$delegate.getValue() != null) return true;
            return vm.viewStateMap != null && !vm.viewStateMap.isEmpty();
        } catch (Throwable t) { return true; }
    }

    /** One reachability check (background). OK only on HTTP 204 (a captive portal answers 200/302). */
    static void probe() {
        probing = true;
        lastProbe = SystemClock.elapsedRealtime();
        final boolean afterCard = centerShown;
        new Thread(new Runnable() { public void run() {
            boolean ok = false;
            for (String u : PROBES) {
                HttpURLConnection c = null;
                try {
                    c = (HttpURLConnection) new URL(u).openConnection();
                    c.setConnectTimeout(3500); c.setReadTimeout(3500);
                    c.setInstanceFollowRedirects(false);
                    c.setUseCaches(false);
                    if (c.getResponseCode() == 204) { ok = true; break; }
                } catch (Throwable ignored) {
                } finally { try { if (c != null) c.disconnect(); } catch (Throwable ignored) {} }
            }
            final boolean fok = ok;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                probing = false;
                unreachable = !fok;
                if (fok && afterCard) probeOkAfterCard = true;
                kick();
            }});
        }}, "nv146-probe").start();
    }

    /** Opens the same search again (new page = new view model = new request). Only if that page is still on top. */
    static void rerun(String id, String q) {
        try {
            NavBackStackEntry e = Nv143LbSheets.top();
            NavHostController n = Nv120Pg.navc();
            if (n == null || e == null || id == null || !id.equals(e.id) || q == null || q.length() == 0) { rerunDone = false; return; }
            hide();
            n.popBackStack();
            NavHostController.navigate$default(n, SearchRoutes.resultRoute(q), null, 6);
        } catch (Throwable t) { Log.w(TAG, "rerun", t); rerunDone = false; }
    }

    // ================================================================== view
    static void show(Activity a) {
        try {
            int key = Nv144Of.card(a) * 31 + Nv144Of.acc();
            if (panel == null || panel.getParent() == null || key != panelKey) {
                if (panel != null && panel.getParent() instanceof ViewGroup) ((ViewGroup) panel.getParent()).removeView(panel);
                panel = build(a);
                panelKey = key;
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -1);
                ((ViewGroup) a.getWindow().getDecorView()).addView(panel, lp);
            }
            place(a);
            String sub = query != null && query.length() > 0 ? String.format(t("fx146_sr_sub"), query) : t("fx146_sr_sub0");
            if (noDl) sub = sub + "\n" + Nv144Of.t("of144_none");
            if (!sub.contentEquals(subT.getText())) subT.setText(sub);
            if (!centerShown) {
                centerShown = true;
                status.setText(t("fx146_sr_wait"));
                panel.setVisibility(View.VISIBLE);
                panel.setAlpha(0f);
                panel.animate().alpha(1f).setDuration(220).start();
                panel.bringToFront();
                if (pulse != null) pulse.start();
                refreshCount();
                Nv144Of.kick();   // hide the 1.08 bottom card + pill now
            }
        } catch (Throwable t) { Log.w(TAG, "show", t); }
    }

    static void hide() {
        if (!centerShown) return;
        centerShown = false;
        try { if (pulse != null) pulse.cancel(); if (panel != null) panel.setVisibility(View.GONE); } catch (Throwable ignored) {}
        try { Nv144Of.kick(); } catch (Throwable ignored) {}
    }

    static void place(Activity a) {
        View area = panel.findViewWithTag("area");
        if (area == null) return;
        int ime = 0;
        try {
            android.view.WindowInsets wi = a.getWindow().getDecorView().getRootWindowInsets();
            if (wi != null && android.os.Build.VERSION.SDK_INT >= 30) ime = wi.getInsets(android.view.WindowInsets.Type.ime()).bottom;
        } catch (Throwable ignored) {}
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) area.getLayoutParams();
        int top = Nv144Of.statusBar(a) + dp(a, 112);
        int bottom = Nv146FxPure.areaBottom(ime, Nv144Of.navBar(a) + dp(a, 150), dp(a, 10));
        if (lp.topMargin != top || lp.bottomMargin != bottom) { lp.topMargin = top; lp.bottomMargin = bottom; area.setLayoutParams(lp); }
    }

    static View build(final Activity a) {
        int cd = Nv144Of.card(a), ac = Nv144Of.acc(), pg = Nv144Of.page(a);
        int fg = Nv111.on(cd), fg2 = Nv111.onV(cd);
        FrameLayout root = new FrameLayout(a);   // full decor; only the area below the search bar + chips takes touches
        root.setVisibility(View.GONE);
        FrameLayout area = new FrameLayout(a);
        area.setTag("area");
        GradientDrawable bg = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{(pg & 0x00FFFFFF) | 0x99000000, (pg & 0x00FFFFFF) | 0xEE000000, (pg & 0x00FFFFFF) | 0xF2000000});
        float r = dp(a, 26);
        bg.setCornerRadii(new float[]{r, r, r, r, r, r, r, r});
        area.setBackground(bg);
        area.setClickable(true);   // the skeleton below never gets taps
        FrameLayout.LayoutParams al = new FrameLayout.LayoutParams(-1, -1);
        al.leftMargin = dp(a, 8); al.rightMargin = dp(a, 8);
        root.addView(area, al);

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(a, 22), dp(a, 24), dp(a, 22), dp(a, 20));
        card.setBackground(Nv144Of.box(a, cd, 26, Nv111.mix(cd, ac, 0.45f), 1.2f));
        card.setElevation(dp(a, 10));

        FrameLayout badge = new FrameLayout(a);
        GradientDrawable ring = new Nv225Gd();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(Nv111.mix(cd, ac, 0.16f));
        ring.setStroke(Math.max(1, dp(a, 1.5f)), Nv111.mix(cd, ac, 0.55f));
        badge.setBackground(ring);
        int gp = dp(a, 16);
        FrameLayout.LayoutParams glp = new FrameLayout.LayoutParams(-1, -1); glp.setMargins(gp, gp, gp, gp);
        badge.addView(new Nv144Of.Glyph(a, ac), glp);
        card.addView(badge, new LinearLayout.LayoutParams(dp(a, 72), dp(a, 72)));

        TextView title = Nv144Of.tv(a, Nv144Of.t("of144_title"), 20f, fg, true, true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(a, 14), 0, 0);
        card.addView(title, new LinearLayout.LayoutParams(-1, -2));
        subT = Nv144Of.tv(a, "", 14f, fg2, false, false);
        subT.setGravity(Gravity.CENTER);
        subT.setLineSpacing(0, 1.12f);
        subT.setPadding(dp(a, 4), dp(a, 8), dp(a, 4), 0);
        card.addView(subT, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout st = new LinearLayout(a);
        st.setGravity(Gravity.CENTER);
        st.setPadding(0, dp(a, 12), 0, dp(a, 16));
        View dot = new View(a);
        GradientDrawable dd = new Nv225Gd(); dd.setShape(GradientDrawable.OVAL); dd.setColor(0xFFFF9F1C);
        dot.setBackground(dd);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(a, 8), dp(a, 8)); dl.rightMargin = dp(a, 8);
        st.addView(dot, dl);
        status = Nv144Of.tv(a, t("fx146_sr_wait"), 12.5f, fg2, true, true);
        st.addView(status);
        card.addView(st, new LinearLayout.LayoutParams(-1, -2));
        pulse = ObjectAnimator.ofFloat(dot, "alpha", 1f, 0.25f);
        pulse.setDuration(800);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.setRepeatCount(ValueAnimator.INFINITE);

        LinearLayout btns = new LinearLayout(a);
        btns.setGravity(Gravity.CENTER);
        TextView open = Nv144Of.button(a, Nv144Of.t("of144_open"), true);
        open.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv144Of.openDownloads(v.getContext()); } });
        btns.addView(open, new LinearLayout.LayoutParams(-2, -2));
        shuffleB = Nv144Of.button(a, "\u21C4  " + Nv144Of.t("of144_shuffle"), false);
        shuffleB.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv144Of.shuffleAll(); } });
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2); sl.leftMargin = dp(a, 10);
        btns.addView(shuffleB, sl);
        card.addView(btns, new LinearLayout.LayoutParams(-1, -2));

        int w = Math.min(a.getResources().getDisplayMetrics().widthPixels - dp(a, 44), dp(a, 420));
        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(w, -2, Gravity.CENTER);
        area.addView(card, cl);
        return root;
    }

    static void refreshCount() {
        Nv144Of.loadDownloaded(new Nv144Of.Rows() { public void got(List<Nv120.Row> rows) {
            if (shuffleB != null) shuffleB.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
            noDl = rows.isEmpty();
            kick();
        }});
    }
}
