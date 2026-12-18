package com.novarion.app.nv;

import android.os.Build;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.ScrollView;


public final class Nv161Ai {
    private Nv161Ai() {}

    static final String TAG = "Nv161Ai";


    public static void kbFix(final View root, final Window w, final ScrollView sc, final View input) {
        if (root == null || w == null || Build.VERSION.SDK_INT < 30) return;
        try {
            if (input != null) {
                input.setFocusable(true);
                input.setFocusableInTouchMode(true);
            }
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
            w.setDecorFitsSystemWindows(false);
            final float density = root.getContext().getResources().getDisplayMetrics().density;
            final int screenH = root.getContext().getResources().getDisplayMetrics().heightPixels;
            final int base = Math.round(screenH * 0.66f);
            final int strip = Nv161AiPure.stripPx(Math.round(density * 1000f));
            final int slack = Math.round(8f * density);
            final int[] prevIme = {0};
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                    try {
                        int ime = in.getInsets(WindowInsets.Type.ime()).bottom;
                        int nav = in.getInsets(WindowInsets.Type.navigationBars()).bottom;
                        int top = in.getInsets(WindowInsets.Type.statusBars()).top;
                        int pad = Nv161AiPure.kbCap(Nv161AiPure.kbPad(ime, nav, strip), screenH, base);
                        if (Nv161AiPure.shouldApply(pad, root.getPaddingBottom(), ime, prevIme[0], slack)) {
                            root.setPadding(root.getPaddingLeft(), root.getPaddingTop(),
                                    root.getPaddingRight(), pad);
                            int want = Nv161AiPure.kbHeight(base, pad, nav, screenH, top);
                            WindowManager.LayoutParams lp = w.getAttributes();
                            if (lp.height != want) w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, want);

                            Log.d(TAG, "kb ime=" + ime + " nav=" + nav + " strip=" + strip
                                    + " pad=" + pad + " h=" + want);
                        }
                        if (Nv161AiPure.scrollOnOpen(ime, prevIme[0]) && sc != null)
                            sc.post(new Runnable() { public void run() { sc.fullScroll(View.FOCUS_DOWN); } });
                        prevIme[0] = ime;
                    } catch (Throwable ignored) {}
                    return in;
                }
            });
            root.post(new Runnable() { public void run() { root.requestApplyInsets(); } });
        } catch (Throwable t) { Log.w(TAG, "kbFix", t); }
    }
}
