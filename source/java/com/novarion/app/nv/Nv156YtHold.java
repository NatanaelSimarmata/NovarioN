package com.novarion.app.nv;

import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * 1.23 r5 worker "yt", item 4: press-and-hold on the playing YouTube NovarioN video = 2× while the finger stays down,
 * small "2×" pill at the top of the video (like official YouTube); finger up / gesture cancelled = back to the speed from
 * before (Nova's own speed setting is never changed: Nv152YtSheet.sessionSpeed is not touched, only the engine speed).
 * Hooks (Nv140PlView, all marked // r5-yt): constructor (create), GestureDetector onLongPress / onDoubleTapEvent,
 * onTouch (first line), tick(), onDetachedFromWindow. Decisions: Nv156YtPure.
 * Also item 2 helper: {@link #back(long[])} = one-press guard for the watch page Back (Nv140YtWatch.WPage).
 */
public final class Nv156YtHold {
    static final String TAG = "Nv156YtHold";

    static {
        try {
            // "2×" is a number + sign; same in every language (official YouTube shows "2x" everywhere)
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
        view.addView(pill, lp);   // added last = above controls scrim, captions and the error box
    }

    static String t(String k) { try { return Nv105T.t(k); } catch (Throwable e) { return "2×"; } }

    /** GestureDetector.onDoubleTapEvent: remember the double tap's second finger-down (that press must not become a hold). */
    public void doubleTapEvent(MotionEvent e) {
        try { if (e.getActionMasked() == MotionEvent.ACTION_DOWN) dtDown = e.getDownTime(); } catch (Throwable ignored) {}
    }

    /** GestureDetector.onLongPress. */
    public void longPress(MotionEvent e) {
        try {
            if (on) return;
            Nv140PlEngine g = v.eng;
            boolean err = v.errBox.getVisibility() == View.VISIBLE;
            if (!Nv156YtPure.canHold(v.minimal, v.mini, v.dragOn, g.isPlaying(), v.ended, err,
                    Nv156YtPure.afterDoubleTap(e.getDownTime(), dtDown))) return;
            float before = g.speed;
            if (g.requestSpeed(Nv156YtPure.HOLD) != 0) return;   // live at the edge / player refused: keep normal, show nothing
            prev = before; on = true;
            if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
            try { v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) {}
            if (v.shown) v.showControls(false);
            refresh();
        } catch (Throwable t) { Log.w(TAG, "hold", t); }
    }

    /** First line of the view's onTouch: true while holding (the event is consumed; up/cancel ends the hold). */
    public boolean touch(MotionEvent e) {
        if (!on) return false;
        if (Nv156YtPure.endsHold(e.getActionMasked())) end();
        return true;
    }

    /** View tick (500 ms): the pill follows the real engine speed (live auto-reset to 1× at the edge hides it). */
    public void tick() { if (on) refresh(); }

    void refresh() {
        boolean vis = Nv156YtPure.pillVisible(on, v.eng.speed);
        int want = vis ? View.VISIBLE : View.GONE;
        if (pill.getVisibility() != want) { pill.setVisibility(want); if (vis) pill.bringToFront(); }
    }

    /** Release: back to the speed from before the hold. Safe to call any time. */
    public void end() {
        if (!on) return;
        on = false;
        pill.setVisibility(View.GONE);
        try {
            Nv140PlEngine g = v.eng;
            float target = Nv156YtPure.restoreSpeed(prev);
            if (Math.abs(g.speed - target) > 0.001f) {
                int r = g.requestSpeed(target);
                if (r != 0 && g.speed > 1.0001f && g.live) { g.speed = 1f; g.applySpeed(); }   // live: never stay >1× at the edge
            }
        } catch (Throwable t) { Log.w(TAG, "end", t); }
    }

    // ------------------------------------------------------------------ item 2
    /** Watch page Back: false when this call is the second callback of the same press (already handled). */
    public static boolean back(long[] last) {
        long now = SystemClock.uptimeMillis();
        if (Nv156YtPure.backDuplicate(last[0], now)) return false;
        last[0] = now;
        return true;
    }
}
