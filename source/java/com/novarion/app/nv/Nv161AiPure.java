package com.novarion.app.nv;

/**
 * NovarioN 1.23 r10 worker "ai" — pure logic, no android.* (VM-tested qa161/ai).
 * Fix-only: r9 typed text never appeared in the AI input (both surfaces).
 *
 * What r9 changed vs r8 (proven from the trees): r8 in-app = ADJUST_NOTHING + pad from the IME
 * content inset (+ blind visible-frame terms, identically 0), overlay = styleWindow
 * ADJUST_NOTHING + pad max(ime, nav); typing worked on both, input sat behind Gboard's
 * translate toolbar strip. r9 = ADJUST_PAN + pad measured against the live visible frame
 * (rootBottom/inputBottom vs visBottom, kbHold ratchet) re-applied on insets + EVERY global
 * layout + focus delays, on both surfaces. Nova's r9 video (tasks/r9test-2-keyboard.mp4):
 * sheet rises but double-lifted (input ~25% of screen height above the keyboard, huge empty
 * padded area, greeting clipped), no cursor, placeholder stays, Gboard translate strip empty
 * while keys are pressed — the IME connection / composing text never lands.
 * Mechanism (hypothesis, consistent with all evidence): pan and measured padding fight —
 * pan shifts the window, measurement reads the shifted positions, kbHold ratchets the pad,
 * every step calls setPadding + Window.setLayout (window relayout) from the global-layout
 * listener, and Gboard strip/inset changes while typing keep re-triggering it. Continuous
 * window relayouts restart the IME input connection, wiping composing text before it commits.
 * No TextWatcher/key interception/focus-flag change exists in the r9 delta (checked), and the
 * EditText itself was not replaced — the window manipulation loop is the only new actor.
 *
 * r10 therefore removes the loop, not just the symptom: back to ADJUST_NOTHING (the proven
 * typing mode of r7/r8), pad depends ONLY on insets (no visible-frame measurement, no pan
 * feedback, no global-layout listener, no focus-delay re-applies), and pad/height are only
 * written when they actually change beyond a small hysteresis — in steady state typing
 * triggers zero window manipulation. The one thing r8 lacked was the Gboard toolbar strip
 * above the IME content inset; that strip is not exposed by any inset API, so it is covered
 * by a fixed allowance measured from Nova's videos (translate bar top to keys top =
 * 120/1312 of screen height ≈ 86dp on his 420dpi phone; r7/r8/r9 videos all show the same
 * bar). Allowance only while the keyboard is up; without a translate bar the input simply
 * floats that far above the keyboard (cosmetic, never hidden).
 */
public final class Nv161AiPure {
    private Nv161AiPure() {}

    /** Gboard visible strip above the IME content inset (translate toolbar), dp. Video-measured. */
    public static final int STRIP_DP = 88;

    public static int stripPx(int densityMilli) {
        return Math.max(0, Math.round(STRIP_DP * Math.max(0, densityMilli) / 1000f));
    }

    /**
     * Bottom padding: keyboard up -> IME content inset + toolbar strip allowance;
     * keyboard closed -> nav inset only (no allowance, sheet sits at the bottom as before).
     */
    public static int kbPad(int ime, int nav, int stripPx) {
        int n = Math.max(0, nav);
        if (ime <= 0) return n;
        return Math.max(n, ime + Math.max(0, stripPx));
    }

    /** Never pad away the whole sheet (broken inset values must not blank the UI). */
    public static int kbCap(int pad, int screenH, int baseH) {
        if (screenH <= 0) return Math.max(0, pad);
        return Math.min(Math.max(0, pad), Math.max(0, screenH - baseH / 3));
    }

    /** Sheet height while typing: grow by the cover, capped below the status bar, never below base. */
    public static int kbHeight(int baseH, int pad, int nav, int screenH, int topInset) {
        int want = baseH + Math.max(0, pad - Math.max(0, nav));
        int cap = screenH > 0 ? Math.max(baseH, screenH - Math.max(0, topInset)) : want;
        return Math.max(baseH, Math.min(want, cap));
    }

    /**
     * Churn guard (the r9 lesson): write pad/height only on a real change. While the keyboard
     * stays up, small inset jitter (suggestion strip toggling per keystroke) must NOT relayout
     * the window under the IME. Keyboard open (from closed) and close always apply.
     */
    public static boolean shouldApply(int newPad, int curPad, int ime, int prevIme, int slackPx) {
        if (newPad == curPad) return false;
        if (ime <= 0 || prevIme <= 0) return true;               // open / close transition
        return Math.abs(newPad - curPad) > Math.max(0, slackPx); // steady typing: hysteresis
    }

    /** Scroll results to bottom only when the keyboard opens, not on every insets change. */
    public static boolean scrollOnOpen(int ime, int prevIme) {
        return ime > 0 && prevIme <= 0;
    }
}
