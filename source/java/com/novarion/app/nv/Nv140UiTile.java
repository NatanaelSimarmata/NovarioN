package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import androidx.navigation.NavBackStackEntry;
import java.io.InputStream;
import java.lang.ref.WeakReference;

/**
 * 1.03 vc40 worker "ui": the floating YouTube tile on Beranda (Duolingo-style, LEFT edge, below the greeting/profile
 * header). Nova's cracked-stone play button + candles (assets/nv140/yt_tile.png, transparent, no "YouTube" label).
 *
 * Hook (zero smali): Nv112.homeView -> Nv140UiTile.attach(c, headerFrame). The tile itself lives in the Activity's
 * window decor (Compose layers would swallow taps). Visible only while Beranda's root screen is the current
 * NavHost entry (entry id remembered when the header attaches; header-shown fallback before the nav controller is
 * known), no expanded player / bottom sheet, YouTube mode closed. Another tab or a page pushed from Beranda hides it.
 * Tap: guest / no Google link -> the existing "Perlu akun Google / Tautkan dengan Google" prompt; else the YouTube mode.
 */
public final class Nv140UiTile {
    private Nv140UiTile() {}

    static final String TAG = "Nv140UiTile";
    static final String TILE_TAG = "nv140_yt_tile";
    static final float SIZE_DP = 58f, LEFT_DP = 6f, GAP_DP = 12f;
    static final String K_Y = "nv140_tile_y";

    static volatile WeakReference<View> HEADER = new WeakReference<View>(null);
    static volatile String homeEntryId;
    /** Tile top in SCREEN coordinates (shared with the return tile inside the YouTube mode). */
    static volatile int screenY = -1;

    /** Called from Nv112.homeView (Beranda header AndroidView). */
    public static void attach(final Context c, final View header) {
        try {
            if (header == null) return;
            header.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                public void onViewAttachedToWindow(View v) {
                    try {
                        HEADER = new WeakReference<View>(v);
                        String id = topId();
                        if (id != null) homeEntryId = id;
                        Activity a = Nv112.act(v.getContext());
                        if (a != null) ensure(a);
                    } catch (Throwable t) { Log.w(TAG, "attach", t); }
                }
                public void onViewDetachedFromWindow(View v) {}
            });
        } catch (Throwable t) { Log.w(TAG, "attach", t); }
    }

    // ------------------------------------------------------------------ Beranda detection
    static NavBackStackEntry top() {
        try { NavBackStackEntry e = Nv120Pg.top(); if (e != null) return e; } catch (Throwable ignored) {}
        try {
            androidx.navigation.NavHostController n = Nv110Lib.NAV.get();
            return n == null ? null : n.impl.getCurrentBackStackEntry$navigation_runtime_release();
        } catch (Throwable t) { return null; }
    }

    static String topId() { NavBackStackEntry e = top(); return e == null ? null : e.id; }

    static boolean headerShown() {
        View h = HEADER.get();
        return h != null && h.isAttachedToWindow() && h.isShown();
    }

    static boolean onBeranda() {
        String cur = topId(), home = homeEntryId;
        // nav controller became known after the header attached: learn Beranda's entry while its header is on screen
        if (home == null && cur != null && headerShown()) { homeEntryId = home = cur; }
        if (cur != null && home != null) return cur.equals(home);
        return headerShown();
    }

    static boolean shouldShow() {
        try {
            if (Nv140YtMode.isActive()) return false;           // 1.23 vc23: also while the mode is suspended in its settings view
            if (!onBeranda()) return false;
            // 298 root cause: Nv112.sheetOpen() counts the COLLAPSED
            // miniplayer as open (progress > 0.02), so the tile vanished
            // whenever music played and Nova had to clear the queue.
            // Hide only for a genuinely expanded sheet (full player /
            // menu), the same check the search FAB uses since r14.
            if (Nv163Search.fabSheetBlocks()) return false;
            return true;
        } catch (Throwable t) { return false; }
    }

    // ------------------------------------------------------------------ the tile view
    static void ensure(Activity a) {
        ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
        if (decor.findViewWithTag(TILE_TAG) != null) return;
        Tile t = new Tile(a);
        t.setTag(TILE_TAG);
        int s = Nv140UiKit.dp(a, SIZE_DP);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(s, s, Gravity.TOP | Gravity.START);
        decor.addView(t, lp);
    }

    static Bitmap ICON;
    static Bitmap icon(Context c) {
        if (ICON == null) {
            InputStream in = null;
            try { in = c.getAssets().open("nv140/yt_tile.png"); ICON = BitmapFactory.decodeStream(in); }
            catch (Throwable t) { Log.w(TAG, "icon", t); }
            finally { try { if (in != null) in.close(); } catch (Throwable ignored) {} }
        }
        return ICON;
    }

    static int defaultY(Context c) {
        try { int y = NvCtx.prefs().getInt(K_Y, -1); if (y > 0) return y; } catch (Throwable ignored) {}
        return Nv140UiKit.dp(c, 24 + 64 + GAP_DP);   // status bar + greeting header (approx.) until measured
    }

    /** Tile top (screen px) for the return tile in the YouTube mode. */
    static int tileScreenY(Context c) { return screenY > 0 ? screenY : defaultY(c); }

    static final class Tile extends ImageView {
        final int[] xy = new int[2], dxy = new int[2];
        final Rect vis = new Rect();
        boolean running;
        int lastY = -2;
        final Nv152YtDrag drag;   // 1.23 vc23 C5b: draggable anywhere, position remembered, never removable
        // r19-perf: window hidden (backgrounded) = skip update() entirely
        // (header rect/location, route/sheet checks, drag prefs read) and
        // heartbeat at 1 s; visibility change below wakes it at once.
        final Runnable tick = new Runnable() { public void run() {
            boolean vis = getWindowVisibility() == View.VISIBLE;
            if (vis) update();
            if (running) postDelayed(this, Nv170PerfPure.tileTickMs(vis));
        } };

        Tile(Activity a) {
            super(a);
            setScaleType(ScaleType.FIT_CENTER);
            setImageBitmap(icon(a));
            setContentDescription(Nv140UiKit.t("yt140_open_yt"));
            setVisibility(View.GONE);
            setElevation(Nv140UiKit.dp(a, 3));
            setOnClickListener(new OnClickListener() { public void onClick(View v) { tap((Activity) getContext()); } });
            drag = new Nv152YtDrag(this, Nv152Yt.K_TILE_FX, Nv152Yt.K_TILE_FY, BOUNDS);
        }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); running = true; post(tick); }
        @Override protected void onWindowVisibilityChanged(int v) {
            super.onWindowVisibilityChanged(v);
            if (v == View.VISIBLE && running) { removeCallbacks(tick); post(tick); }   // r19-perf: fresh on return
        }
        @Override protected void onDetachedFromWindow() { running = false; removeCallbacks(tick); super.onDetachedFromWindow(); }

        void update() {
            try {
                // measure the header bottom while it is fully on screen (Beranda scrolled to the top)
                View h = HEADER.get();
                if (h != null && h.isAttachedToWindow() && h.isShown() && h.getHeight() > 0 && h.getGlobalVisibleRect(vis) && vis.height() >= h.getHeight()) {
                    h.getLocationOnScreen(xy);
                    int y = xy[1] + h.getHeight() + Nv140UiKit.dp(getContext(), GAP_DP);
                    // accept a value only when stable for two ticks (no enter animation / scroll in progress)
                    if (y == lastY && y != screenY) {
                        screenY = y;
                        try { NvCtx.prefs().edit().putInt(K_Y, y).apply(); } catch (Throwable ignored) {}
                    }
                    lastY = y;
                }
                int sy = tileScreenY(getContext());
                View decor = (View) getParent();
                if (decor != null) decor.getLocationOnScreen(dxy);
                if (!drag.busy() && !drag.apply()) {          // dragged by the user -> stored place; else the automatic place
                    setTranslationX(Nv140UiKit.dp(getContext(), LEFT_DP));
                    setTranslationY(sy - dxy[1]);
                }
                boolean show = shouldShow();
                int want = show ? View.VISIBLE : View.GONE;
                if (getVisibility() != want) {
                    setVisibility(want);
                    if (show) { setAlpha(0f); setScaleX(0.85f); setScaleY(0.85f); animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(160).start(); }
                }
                if (show && decor instanceof ViewGroup) {
                    ViewGroup g = (ViewGroup) decor;
                    if (g.getChildAt(g.getChildCount() - 1) != this) bringToFront();
                }
            } catch (Throwable t) { Log.w(TAG, "update", t); }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: animate().scaleX(0.92f).scaleY(0.92f).setDuration(80).start(); break;
                case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: animate().scaleX(1f).scaleY(1f).setDuration(120).start(); break;
                default: break;
            }
            return super.onTouchEvent(e);
        }
    }

    /** C5b: the whole window minus system bars (6 dp margin). */
    static final Nv152YtDrag.Bounds BOUNDS = new Nv152YtDrag.Bounds() { public int[] get(View v) {
        View d = (View) v.getParent();
        if (d == null || d.getWidth() == 0) return null;
        int s = v.getWidth() > 0 ? v.getWidth() : Nv140UiKit.dp(v.getContext(), SIZE_DP);
        int m = Nv140UiKit.dp(v.getContext(), 6);
        int l = m, t = m, r = m, b = m;
        try {
            android.view.WindowInsets in = d.getRootWindowInsets();
            if (in != null) { l += in.getSystemWindowInsetLeft(); t += in.getSystemWindowInsetTop(); r += in.getSystemWindowInsetRight(); b += in.getSystemWindowInsetBottom(); }
        } catch (Throwable ignored) {}
        // 298: while the miniplayer is present (sheetOpen = collapsed or
        // expanded), keep the tile's bottom edge above miniplayer+nav
        // (FAB_BOTTOM_DP above the content bottom) so a remembered drag
        // position never overlaps them; no music = full area as before.
        int reserve = 0;
        try {
            if (Nv112.sheetOpen()) reserve = Nv140UiKit.dp(v.getContext(),
                    Nv163SearchPure.FAB_BOTTOM_DP);
        } catch (Throwable ignored) {}
        int maxY = d.getHeight() - s - b - reserve;
        if (maxY < t) maxY = d.getHeight() - s - b;
        return new int[]{l, d.getWidth() - s - r, t, maxY};
    }};

    static void tap(Activity a) {
        try {
            if (Nv137Guest.block(a, "YouTube")) return;
            Nv140YtMode.open(a);
        } catch (Throwable t) { Log.w(TAG, "tap", t); }
    }
}
