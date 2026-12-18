package com.novarion.app.nv;

import android.app.Activity;
import android.graphics.Outline;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;

/**
 * 1.04 vc41 worker "watch": floating mini player (ref screenshot image/27/27ccfd96…, like NovarioN's music mini player).
 * Lives as a View inside the YouTube-mode window (Nv140YtMode.layerHost()), bottom-right above the mode's bottom nav,
 * so it disappears together with the mode and never outlives it: when the mode closes (return tile) the view is
 * detached and the watch page releases its player (no leak). The SAME Nv140PlView (TextureView + engine) is moved here
 * from the watch page, so playback simply continues. Tap = expand back to the watch page, ▶/❚❚ = play/pause, ✕ = stop + release.
 */
final class Nv140WtMini extends FrameLayout {
    interface Cb { void onExpand(); void onClose(); void onDetachedWhileMini(); }

    final Activity a;
    final Nv140PlView pv;
    final Cb cb;
    final FrameLayout slot;
    final Nv140PlKit.Ic playIc;
    boolean leaving;       // expanding / closing on purpose: detach is expected
    // r19-perf: 400 ms visible (unchanged); window hidden = skip refresh
    // (icon check + PiP sync binder work) and heartbeat at 1.5 s.
    final Runnable poll = new Runnable() { public void run() {
        boolean vis = getWindowVisibility() == View.VISIBLE;
        if (vis) refresh();
        postDelayed(this, Nv170PerfPure.miniPollMs(vis));
    } };

    Nv140WtMini(Activity act, Nv140PlView view, Cb c) {
        super(act);
        a = act; pv = view; cb = c;
        final int r = Nv140PlKit.dp(act, 10);
        setBackgroundColor(0xFF000000);
        setOutlineProvider(new ViewOutlineProvider() { @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r); } });
        setClipToOutline(true);
        setElevation(Nv140PlKit.dp(act, 10));
        setKeepScreenOn(true);
        slot = new FrameLayout(act);
        addView(slot, new LayoutParams(-1, -1));
        if (pv.getParent() instanceof ViewGroup) ((ViewGroup) pv.getParent()).removeView(pv);
        slot.addView(pv, new LayoutParams(-1, -1));

        // touch layer above the video: tap = expand, drag = move the card anywhere (r7-pip #3, position remembered)
        View tap = new View(act);
        tap.setOnTouchListener(new OnTouchListener() { public boolean onTouch(View v, MotionEvent e) { return dragTouch(e); } });
        tap.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (!leaving) cb.onExpand(); } });   // accessibility tap (touch is consumed above)
        addView(tap, new LayoutParams(-1, -1));

        int bs = Nv140PlKit.dp(act, 34), m = Nv140PlKit.dp(act, 6);
        FrameLayout pw = new FrameLayout(act);
        pw.setBackground(Nv140PlKit.round(0x99000000, 999));
        playIc = Nv140PlKit.icon(act, "pause", 0xFFFFFFFF);
        pw.addView(playIc, new LayoutParams(Nv140PlKit.dp(act, 20), Nv140PlKit.dp(act, 20), Gravity.CENTER));
        LayoutParams plp = new LayoutParams(bs, bs, Gravity.TOP | Gravity.START); plp.setMargins(m, m, 0, 0);
        addView(pw, plp);
        pw.setOnClickListener(new OnClickListener() { public void onClick(View v) { pv.eng.toggle(); refresh(); } });

        FrameLayout cw = new FrameLayout(act);
        cw.setBackground(Nv140PlKit.round(0x99000000, 999));
        cw.addView(Nv140PlKit.icon(act, "close", 0xFFFFFFFF), new LayoutParams(Nv140PlKit.dp(act, 18), Nv140PlKit.dp(act, 18), Gravity.CENTER));
        LayoutParams clp = new LayoutParams(bs, bs, Gravity.TOP | Gravity.END); clp.setMargins(0, m, m, 0);
        addView(cw, clp);
        cw.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (!leaving) { leaving = true; cb.onClose(); } } });
        pv.setMini(true);
    }

    /** Adds the mini player to the mode window: bottom-right, above the 52 dp bottom nav (host already pads system bars). */
    void attachTo(FrameLayout host) { attachTo(host, false); }

    /**
     * 1.07 vc44 (ai): outside = the host is the Activity's own content (watch page opened outside the YouTube mode):
     * sits higher (above NovarioN's bottom bar + music mini player) and adds the navigation-bar inset itself.
     */
    void attachTo(FrameLayout host, boolean outside) {
        int hw = host.getWidth() > 0 ? host.getWidth() : a.getResources().getDisplayMetrics().widthPixels;
        int w = Math.max(Nv140PlKit.dp(a, 176), Math.min(Nv140PlKit.dp(a, 320), Math.round(hw * 0.5f)));
        int h = w * 9 / 16;
        LayoutParams lp = new LayoutParams(w, h, Gravity.BOTTOM | Gravity.END);
        int bottom = Nv140PlKit.dp(a, 52 + 10);
        if (outside) {
            int nav = 0;
            try { android.view.WindowInsets wi = host.getRootWindowInsets(); if (wi != null) nav = wi.getSystemWindowInsetBottom(); } catch (Throwable ignored) {}
            bottom = nav + Nv140PlKit.dp(a, OUTSIDE_BOTTOM_DP);
        }
        lp.setMargins(0, 0, Nv140PlKit.dp(a, 8), bottom);
        host.addView(this, lp);
        setAlpha(0f); setScaleX(0.85f); setScaleY(0.85f);
        animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180).start();
        // r7-pip #3: restore the dragged position (fractions, so another host/rotation stays on screen)
        post(new Runnable() { public void run() { applySaved(); } });
    }

    /** dp above the bottom edge (plus nav inset) when living in the Activity content: NovarioN bottom bar + music mini player. */
    static final int OUTSIDE_BOTTOM_DP = 150;

    /** 1.07 vc44 (ai): move the whole mini card to another host (e.g. into the YouTube mode when it opens) without releasing. */
    boolean moveTo(FrameLayout host, boolean outside) {
        if (host == null || getParent() == host) return false;
        leaving = true;
        try { if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this); } catch (Throwable ignored) {}
        leaving = false;
        attachTo(host, outside);
        return true;
    }

    /** Takes the player view back out (expand); the caller re-parents it. */
    Nv140PlView release() {
        leaving = true;
        removeCallbacks(poll);
        try { slot.removeView(pv); } catch (Throwable ignored) {}
        try { if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this); } catch (Throwable ignored) {}
        return pv;
    }

    String lastIc;
    void refresh() {
        // r14-perf: Ic.set() invalidates unconditionally; only call it when the icon actually changes
        try { String ic = pv.eng.wantsPlay() ? "pause" : "play"; if (!ic.equals(lastIc)) { lastIc = ic; playIc.set(ic, 0xFFFFFFFF); } } catch (Throwable ignored) {}
        Nv158Pip.sync(a);   // r9-pip: 400 ms poll keeps PiP params/auto-enter fresh while mini shows
    }

    // ------------------------------------------------------------------ r7-pip #3: draggable mini card
    // Tap still expands; a move beyond the touch slop drags the whole card (translation), clamped fully inside
    // its host; on release the position is stored as fractions of the allowed range (Nv158PipPure.miniBounds).
    // The play/close buttons keep their own taps (a drag starting exactly on them does not move the card).
    static final String K_FX = "nv158_mini_fx", K_FY = "nv158_mini_fy";
    float dDownX, dDownY, dStartTx, dStartTy;
    boolean dDown, dDragging;

    int[] dragBounds() {
        try {
            ViewGroup parent = (ViewGroup) getParent();
            if (parent == null) return null;
            LayoutParams lp = (LayoutParams) getLayoutParams();
            int w = getWidth() > 0 ? getWidth() : lp.width, h = getHeight() > 0 ? getHeight() : lp.height;
            return Nv158PipPure.miniBounds(parent.getWidth(), parent.getHeight(), w, h,
                    lp.rightMargin, lp.bottomMargin, Nv140PlKit.dp(a, 8));
        } catch (Throwable t) { return null; }
    }

    void applySaved() {
        try {
            if (dDown) return;
            int[] b = dragBounds();
            if (b == null) return;
            float fx = NvCtx.prefs().getFloat(K_FX, -1f), fy = NvCtx.prefs().getFloat(K_FY, -1f);
            if (fx < 0f || fy < 0f) {   // never dragged: default bottom-right, just keep it inside
                setTranslationX(Nv158PipPure.clamp(Math.round(getTranslationX()), b[0], b[1]));
                setTranslationY(Nv158PipPure.clamp(Math.round(getTranslationY()), b[2], b[3]));
                return;
            }
            setTranslationX(Nv158PipPure.fromFrac(fx, b[0], b[1]));
            setTranslationY(Nv158PipPure.fromFrac(fy, b[2], b[3]));
        } catch (Throwable ignored) {}
    }

    boolean dragTouch(MotionEvent e) {
        try {
            float slop = ViewConfiguration.get(a).getScaledTouchSlop() * 1.2f;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    Nv160Pip.armCurrent();   // r9-pip: this tap expands THIS video; block feed tap-through
                    dDown = true; dDragging = false;
                    dDownX = e.getRawX(); dDownY = e.getRawY();
                    dStartTx = getTranslationX(); dStartTy = getTranslationY();
                    bringToFront();
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    if (!dDown) return true;
                    float dx = e.getRawX() - dDownX, dy = e.getRawY() - dDownY;
                    if (!dDragging && Nv158PipPure.isDrag(dx, dy, slop)) {
                        dDragging = true;
                        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    if (dDragging) {
                        int[] b = dragBounds();
                        float tx = dStartTx + dx, ty = dStartTy + dy;
                        if (b != null) {
                            tx = Nv158PipPure.clamp(Math.round(tx), b[0], b[1]);
                            ty = Nv158PipPure.clamp(Math.round(ty), b[2], b[3]);
                        }
                        setTranslationX(tx); setTranslationY(ty);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    boolean wasDrag = dDragging;
                    boolean tap = e.getActionMasked() == MotionEvent.ACTION_UP && !dDragging && dDown;
                    dDown = false; dDragging = false;
                    if (wasDrag) {
                        int[] b = dragBounds();
                        if (b != null) {
                            int tx = Nv158PipPure.clamp(Math.round(getTranslationX()), b[0], b[1]);
                            int ty = Nv158PipPure.clamp(Math.round(getTranslationY()), b[2], b[3]);
                            setTranslationX(tx); setTranslationY(ty);
                            try {
                                NvCtx.prefs().edit()
                                        .putFloat(K_FX, Nv158PipPure.toFrac(tx, b[0], b[1]))
                                        .putFloat(K_FY, Nv158PipPure.toFrac(ty, b[2], b[3])).apply();
                            } catch (Throwable ignored) {}
                        }
                    } else if (tap && !leaving) cb.onExpand();
                    return true;
                }
                default: return true;
            }
        } catch (Throwable t) { dDown = false; dDragging = false; return false; }
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); removeCallbacks(poll); post(poll); }
    @Override protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        if (v == View.VISIBLE) { removeCallbacks(poll); post(poll); }   // r19-perf: fresh on return
    }
    // r7-pip #3: rotation / host resize -> re-apply the saved fraction so the card never ends up off screen
    @Override protected void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        post(new Runnable() { public void run() { applySaved(); } });
    }
    @Override protected void onDetachedFromWindow() {
        removeCallbacks(poll);
        super.onDetachedFromWindow();
        // 247: detach karena dialog mode di-dismiss untuk PiP bukan mode ditutup;
        // jangan cleanup engine, dan jangan tandai leaving (detach asli nanti tetap cleanup)
        if (Nv158Pip.holdMiniDetach()) return;
        if (!leaving) { leaving = true; try { cb.onDetachedWhileMini(); } catch (Throwable ignored) {} }
    }
}
