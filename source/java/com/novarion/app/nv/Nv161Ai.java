package com.novarion.app.nv;

import android.os.Build;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.ScrollView;

/**
 * NovarioN 1.23 r10 worker "ai" — fix-only: r9 typed text never appeared in the AI input
 * (in-app sheet AND Dynamic Island overlay; Nova video tasks/r9test-2-keyboard.mp4).
 * Pure decisions in Nv161AiPure (qa161/ai). Chips (r9 T) stay in Nv160Ai, untouched.
 * No new strings, so no TEXT_CLASSES entry needed.
 *
 * Root cause (full analysis in Nv161AiPure): r9's ADJUST_PAN + visible-frame-measured pad,
 * re-applied on every global layout with a monotonic hold, made pan and padding fight —
 * continuous setPadding + Window.setLayout relayouts under the IME (video shows the steady
 * double-lift: input far above the keyboard), restarting the input connection so composing
 * text never committed. r7/r8 typed fine under ADJUST_NOTHING with inset-only padding.
 *
 * Fix: ADJUST_NOTHING again on BOTH surfaces; pad = IME content inset + fixed Gboard
 * toolbar-strip allowance (88dp, video-measured; the strip is exposed by no inset API),
 * window grown by the cover so results stay visible; insets listener only — no global-layout
 * listener, no visible-frame measurement, no focus-delay re-applies; pad/height written only
 * on real change beyond hysteresis (Nv161AiPure.shouldApply), so steady typing causes zero
 * window manipulation. API <30: untouched (sheet keeps ADJUST_RESIZE, as r7/r8; untested,
 * Nova's phones are API 31/35).
 */
public final class Nv161Ai {
    private Nv161Ai() {}

    static final String TAG = "Nv161Ai";

    /**
     * Sheet window (in-app AND Dynamic Island overlay): ADJUST_NOTHING + inset padding.
     * input = the EditText that must stay focusable and end above the keyboard.
     */
    public static void kbFix(final View root, final Window w, final ScrollView sc, final View input) {
        if (root == null || w == null || Build.VERSION.SDK_INT < 30) return;   // older: ADJUST_RESIZE stays (r7/r8)
        try {
            if (input != null) {   // defence: nothing may leave the field unfocusable in touch mode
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
                            // one line per real change: a failing test proves ime vs strip vs pad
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
