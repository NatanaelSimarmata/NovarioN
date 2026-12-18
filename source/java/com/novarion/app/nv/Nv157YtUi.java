package com.novarion.app.nv;

import android.app.Activity;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.AbsListView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.novarion.app.nv.Nv140Yt.Video;

/** r6-yt (1.23 r6 item 3) — YouTube NovarioN Beranda UI pieces: filler section headers / YouTube's note row,
 *  pull-to-refresh on the Beranda list, and reload when Negara konten changed while YouTube mode was in the background. */
public final class Nv157YtUi {
    private Nv157YtUi() {}

    static int dp(Activity a, float v) { return Nv140UiKit.dp(a, v); }

    /** Row for a header model (Video.nvHead != null): "note" = YouTube's message (+ content-country line), else a section title. */
    static View head(Activity a, Nv140UiKit.Pal p, Video v) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(0);   // r22 task 10: theme imagery shows through
        col.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
        if ("note".equals(v.nvHead)) {
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(dp(a, 24), dp(a, 20), dp(a, 24), dp(a, 12));
            if (v.title != null) {
                TextView tt = Nv140UiKit.tv(a, v.title, 17f, p.text, true);
                tt.setGravity(Gravity.CENTER);
                col.addView(tt, new LinearLayout.LayoutParams(-2, -2));
            }
            if (v.channel != null) {
                TextView st = Nv140UiKit.tv(a, v.channel, 14f, p.text2, false);
                st.setGravity(Gravity.CENTER); st.setLineSpacing(0f, 1.15f);
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2); l.topMargin = dp(a, 6);
                col.addView(st, l);
            }
            if (v.views != null) {
                TextView ct = Nv140UiKit.tv(a, v.views, 12f, p.text2, false);
                ct.setGravity(Gravity.CENTER); ct.setAlpha(0.85f);
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2); l.topMargin = dp(a, 10);
                col.addView(ct, l);
            }
            View line = new View(a); line.setBackgroundColor(p.line);
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 1))); ll.topMargin = dp(a, 16);
            col.addView(line, ll);
            return col;
        }
        col.setPadding(dp(a, 12), dp(a, 18), dp(a, 12), dp(a, 8));
        TextView tt = Nv140UiKit.lines(Nv140UiKit.tv(a, v.title, 20f, p.text, true), 2);
        col.addView(tt, new LinearLayout.LayoutParams(-1, -2));
        if (v.channel != null && !v.channel.equals(v.title)) {
            TextView st = Nv140UiKit.lines(Nv140UiKit.tv(a, v.channel, 13f, p.text2, false), 1);
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2); l.topMargin = dp(a, 4);
            col.addView(st, l);
        }
        return col;
    }

    /** Beranda list: pull down at the top (> 72 dp) and release = reload; window focus regained after Negara konten /
     *  app language changed = reload. Touch listener never consumes events (list scrolling/taps unchanged). */
    static void attach(final Nv140UiList list) {
        try {
            final Activity a = list.a;
            final float trigger = dp(a, 72);
            final TextView hint = Nv140UiKit.tv(a, Nv157Yt.t("yt157_pull"), 13f, list.p.text2, true);
            hint.setGravity(Gravity.CENTER);
            hint.setPadding(dp(a, 14), dp(a, 7), dp(a, 14), dp(a, 7));
            hint.setBackground(Nv140UiKit.round(list.p.chip, dp(a, 16)));
            hint.setVisibility(View.GONE);
            FrameLayout.LayoutParams hl = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            hl.topMargin = dp(a, 56);
            list.addView(hint, hl);
            final float[] st = {-1f};
            list.lv.setOnTouchListener(new View.OnTouchListener() {
                public boolean onTouch(View v, MotionEvent e) {
                    try {
                        switch (e.getActionMasked()) {
                            case MotionEvent.ACTION_DOWN: st[0] = atTop(list) ? e.getRawY() : -1f; break;
                            case MotionEvent.ACTION_MOVE:
                                if (st[0] < 0 && atTop(list)) st[0] = e.getRawY();
                                float d = st[0] < 0 ? 0 : e.getRawY() - st[0];
                                if (d > 0 && !atTop(list)) { st[0] = -1f; d = 0; }
                                hint.setVisibility(d > trigger * 0.5f ? View.VISIBLE : View.GONE);
                                hint.setAlpha(Math.min(1f, d / trigger));
                                break;
                            case MotionEvent.ACTION_UP:
                                boolean go = st[0] >= 0 && e.getRawY() - st[0] > trigger && atTop(list) && !list.loading;
                                st[0] = -1f; hint.setVisibility(View.GONE);
                                if (go) list.reload();
                                break;
                            case MotionEvent.ACTION_CANCEL: st[0] = -1f; hint.setVisibility(View.GONE); break;
                        }
                    } catch (Throwable ignored) {}
                    return false;
                }
            });
            if (android.os.Build.VERSION.SDK_INT >= 18) list.lv.getViewTreeObserver().addOnWindowFocusChangeListener(new ViewTreeObserver.OnWindowFocusChangeListener() {
                public void onWindowFocusChanged(boolean has) {
                    try { if (has && list.started && !list.loading && list.isShown() && Nv157Yt.changed()) list.reload(); } catch (Throwable ignored) {}
                }
            });
        } catch (Throwable t) { android.util.Log.w(Nv157Yt.TAG, "attach", t); }
    }

    static boolean atTop(Nv140UiList list) {
        AbsListView lv = list.lv;
        if (lv.getChildCount() == 0) return true;
        return lv.getFirstVisiblePosition() == 0 && lv.getChildAt(0).getTop() >= lv.getPaddingTop();
    }
}
