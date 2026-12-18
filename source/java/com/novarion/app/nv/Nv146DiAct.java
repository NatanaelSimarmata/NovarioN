package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;

import java.lang.ref.WeakReference;

/**
 * NovarioN 1.09 vc46 (worker di) — transparent "AI panel" activity for ✦ on the Dynamic Island card.
 * Manifest (patch146_di.py): exported=false, Theme.Translucent.NoTitleBar, excludeFromRecents, taskAffinity "" (own task),
 * launched with NEW_TASK from the overlay. It has no content of its own: only the AI sheet (Nv142AiUi, island + voice mode;
 * guests get the themed Google-link card) floats over whatever app is underneath. When the sheet / card closes, after an
 * answer (the sheet calls moveTaskToBack -> finish here), on Home / app switch, the activity finishes and Android returns to
 * the previous app. Music handling, Google-only rule, 8/day limit and local commands are the unchanged Nv142Ai* code.
 */
public final class Nv146DiAct extends Activity {

    static final String TAG = "Nv146DiAct";
    static volatile WeakReference<Nv146DiAct> CUR;

    boolean posted, closing;
    long shownAt;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { overridePendingTransition(0, 0); } catch (Throwable ignored) {}
        try { if (NvCtx.ctx() == null) NvCtx.init(getApplicationContext()); } catch (Throwable ignored) {}   // never NvCtx.init(this) (see NOTES-138)
        if (b != null) { close(); return; }   // re-created by the system (e.g. after process death): nothing to resume
        try { getWindow().setBackgroundDrawable(new ColorDrawable(0)); } catch (Throwable ignored) {}
        CUR = new WeakReference<Nv146DiAct>(this);
    }

    @Override protected void onResume() {
        super.onResume();
        if (posted || closing) return;
        posted = true;
        getWindow().getDecorView().post(new Runnable() { public void run() { show(); } });
    }

    void show() {
        if (closing || isFinishing()) return;
        try {
            Nv142AiUi.openMusic(this, true, true);   // voice at once, island mode; guests -> Nv137Guest card on this activity
        } catch (Throwable t) {
            Log.w(TAG, "open", t);
            try { Nv142AiVoice.resumeMusic(); } catch (Throwable ignored) {}
            close();
            return;
        }
        shownAt = SystemClock.uptimeMillis();
        // safety net: nothing visible after 1.5 s (e.g. the guest card failed) -> do not leave an invisible activity behind
        getWindow().getDecorView().postDelayed(new Runnable() { public void run() { if (hasWindowFocus()) maybeFinish(); } }, 1500);
    }

    boolean sheetShowing() {
        try { Nv142AiUi.Sheet o = Nv142AiUi.OPEN; return o != null && o.a == this && o.d.isShowing(); } catch (Throwable t) { return false; }
    }

    static boolean glinkBusy() { try { return Nv113Glink.opening != 0; } catch (Throwable t) { return false; } }

    @Override public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        // the activity window itself only gets focus back when no sheet / card is above it any more
        if (has) maybeFinish();
    }

    void maybeFinish() {
        if (closing || isFinishing()) return;
        if (glinkBusy() && shownAt != 0) {   // "Tautkan dengan Google" is opening the browser from this activity: wait for it
            getWindow().getDecorView().postDelayed(new Runnable() { public void run() { if (hasWindowFocus()) maybeFinish(); } }, 300);
            return;
        }
        if (Nv146DiPure.finishOnFocus(shownAt, SystemClock.uptimeMillis(), sheetShowing(), false)) close();
    }

    /** From Nv142AiUi.Sheet.onClose (any activity; only this one reacts). */
    static void sheetClosed(android.content.Context a) {   // 1.10 vc47: Context (the overlay sheet has no Activity)
        if (!(a instanceof Nv146DiAct)) return;
        final Nv146DiAct x = (Nv146DiAct) a;
        try { x.getWindow().getDecorView().postDelayed(new Runnable() { public void run() { x.maybeFinish(); } }, 150); } catch (Throwable ignored) {}
    }

    /** Sheet with the right dialog theme: the translucent activity theme is the old framework Theme, so use Material here. */
    static Dialog dialog(Activity a, boolean dark) {
        if (a instanceof Nv146DiAct) {
            try { return new Dialog(a, dark ? android.R.style.Theme_Material_Dialog_NoActionBar : android.R.style.Theme_Material_Light_Dialog_NoActionBar); }
            catch (Throwable ignored) {}
        }
        return new Dialog(a);
    }

    /** The island flow ends with a.moveTaskToBack(true) (1.05 code): here that means "go back to the previous app". */
    @Override public boolean moveTaskToBack(boolean nonRoot) { close(); return true; }

    @Override protected void onStop() {
        super.onStop();
        boolean voice = false;
        try { voice = Nv142AiVoice.pendingL != null; } catch (Throwable ignored) {}
        if (Nv146DiPure.finishOnStop(isChangingConfigurations(), isFinishing() || closing, voice, glinkBusy())) close();
    }

    @Override protected void onDestroy() {
        dismissSheet();
        try { WeakReference<Nv146DiAct> r = CUR; if (r != null && r.get() == this) CUR = null; } catch (Throwable ignored) {}
        super.onDestroy();
    }

    void dismissSheet() {
        try { Nv142AiUi.Sheet o = Nv142AiUi.OPEN; if (o != null && o.a == this && o.d.isShowing()) o.d.dismiss(); } catch (Throwable ignored) {}
    }

    void close() {
        if (closing) return;
        closing = true;
        dismissSheet();   // onClose: mic stops, music resumes (unless a command changed playback)
        try { finish(); } catch (Throwable ignored) {}
        try { overridePendingTransition(0, 0); } catch (Throwable ignored) {}
    }
}
