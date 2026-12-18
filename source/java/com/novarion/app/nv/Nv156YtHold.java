package com.novarion.app.nv;

import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;


public final class Nv156YtHold {
    static final String TAG = "Nv156YtHold";

    static {
        try {

            Nv105T.p("yt156_hold", "2×", "2×", "2×", "2×", "2×", "2×");
        } catch (Throwable ignored) {}
    }

    final Nv140PlView v;
    final TextView pill;
    boolean on;
    float prev = 1f;
    long dtDown = -1;

    public Nv156YtHold(Nv140PlView view) {
        v = view;
        pill = Nv140PlKit.tv(view.a, t("yt156_hold"), 13, 0xFFFFFFFF, true);
        int d = Nv140PlKit.dp(view.a, 1);
        pill.setPadding(12 * d, 4 * d, 12 * d, 4 * d);
        pill.setBackground(Nv140PlKit.round(0x99000000, 14 * d));
        pill.setGravity(Gravity.CENTER);
        pill.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        lp.topMargin = 12 * d;
        view.addView(pill, lp);
    }

    static String t(String k) { try { return Nv105T.t(k); } catch (Throwable e) { return "2×"; } }


    public void doubleTapEvent(MotionEvent e) {
        try { if (e.getActionMasked() == MotionEvent.ACTION_DOWN) dtDown = e.getDownTime(); } catch (Throwable ignored) {}
    }


    public void longPress(MotionEvent e) {
        try {
            if (on) return;
            Nv140PlEngine g = v.eng;
            boolean err = v.errBox.getVisibility() == View.VISIBLE;
            if (!Nv156YtPure.canHold(v.minimal, v.mini, v.dragOn, g.isPlaying(), v.ended, err,
                    Nv156YtPure.afterDoubleTap(e.getDownTime(), dtDown))) return;
            float before = g.speed;
            if (g.requestSpeed(Nv156YtPure.HOLD) != 0) return;
            prev = before; on = true;
            if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
            try { v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) {}
            if (v.shown) v.showControls(false);
            refresh();
        } catch (Throwable t) { Log.w(TAG, "hold", t); }
    }


    public boolean touch(MotionEvent e) {
        if (!on) return false;
        if (Nv156YtPure.endsHold(e.getActionMasked())) end();
        return true;
    }


    public void tick() { if (on) refresh(); }

    void refresh() {
        boolean vis = Nv156YtPure.pillVisible(on, v.eng.speed);
        int want = vis ? View.VISIBLE : View.GONE;
        if (pill.getVisibility() != want) { pill.setVisibility(want); if (vis) pill.bringToFront(); }
    }


    public void end() {
        if (!on) return;
        on = false;
        pill.setVisibility(View.GONE);
        try {
            Nv140PlEngine g = v.eng;
            float target = Nv156YtPure.restoreSpeed(prev);
            if (Math.abs(g.speed - target) > 0.001f) {
                int r = g.requestSpeed(target);
                if (r != 0 && g.speed > 1.0001f && g.live) { g.speed = 1f; g.applySpeed(); }
            }
        } catch (Throwable t) { Log.w(TAG, "end", t); }
    }


    public static boolean back(long[] last) {
        long now = SystemClock.uptimeMillis();
        if (Nv156YtPure.backDuplicate(last[0], now)) return false;
        last[0] = now;
        return true;
    }
}
