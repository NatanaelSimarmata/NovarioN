package com.novarion.app.nv;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import com.metrolist.music.ui.component.BottomSheetState;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.23 r17 worker A: activity-level Back callback for the player/queue sheets
 * (NOTES-168-back.md), r19 determinism rework (NOTES-170-back.md). PUBLIC class +
 * touch(): called cross-package from patched smali (patch168_back.py, BottomSheetKt.
 * BottomSheet, right after Nv166Back.armed(state)).
 *
 * r19: ONE callback per sheet, keyed by the sheet's shared Animatable.
 * rememberBottomSheetState creates a NEW BottomSheetState instance on every bounds
 * change (display-size factor, system-bar insets, rotation) sharing Animatable/scope/
 * anchor; r17/r18 keyed slots by state instance, so each bounds change while armed
 * leaked an ENABLED callback capturing the stale state into the dispatcher deque and
 * touch() only disabled the newest one. A stale callback resolving first ate Back
 * silently — intermittently, by churn history. Now the slot tracks the LATEST state
 * instance, the callback reads it at press time, a press we do not act on yields
 * (disable self + redispatch, never a silent consume), queue-first is a direct
 * collapse (no registration-order dependence), menu yield also holds the queue
 * callback back, and deque head position is re-asserted on instance change, on a
 * throttled touch, and one-shot after expand settles (content handlers registering
 * after expand cannot permanently bury the sheet callback).
 *
 * Completed Back (button, or predictive gesture released past the system threshold)
 * -> verified collapse; cancelled gesture never reaches a plain callback -> sheet
 * stays full, no expandSoft snap (predictive handler disabled by patch168).
 * R8 merged OnBackPressedCallback into androidx.fragment.app.FragmentManager$1
 * (final; constructor(Function1) classId 1 -> onBackCompleted invokes the function;
 * setEnabled/remove public), used ONLY via reflection; if reflection fails the
 * Compose plain handlers remain as fallback. Dialogs/menu sheets/YouTube/editor
 * are separate windows, untouched.
 */
public final class Nv168Back {
    private Nv168Back() {}

    static final String TAG = "Nv168Back";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    static final class Slot {
        Object callback;                 // FragmentManager$1 (OnBackPressedCallback), via reflection
        WeakReference<Activity> activity;
        BottomSheetState state;          // LATEST instance for this sheet (bounds recreate swaps it)
        boolean wasArmed;
        boolean registered;
        long lastRegisterMs;
        int generation;                  // invalidates pending settle re-asserts
        int enabledApplied = -1;         // r20-171: -1 unknown, 0 disabled, 1 enabled (last setEnabled)
    }

    /** Key = the sheet's shared Animatable (stable across bounds recreate), not the state. */
    private static final Map<Object, Slot> SLOTS =
            Collections.synchronizedMap(new WeakHashMap<Object, Slot>());

    private static Object keyOf(BottomSheetState s) {
        return s != null && s.animatable != null ? (Object) s.animatable : (Object) s;
    }

    private static Slot slotFor(BottomSheetState s, boolean create) {
        synchronized (SLOTS) {
            Slot slot = SLOTS.get(keyOf(s));
            if (slot == null && create) { slot = new Slot(); SLOTS.put(keyOf(s), slot); }
            return slot;
        }
    }

    /** Latest state instance for the same sheet as {@code s} (itself if unknown). PUBLIC. */
    public static BottomSheetState latest(BottomSheetState s) {
        if (s == null) return null;
        try {
            Slot slot = slotFor(s, false);
            if (slot != null && slot.state != null) return slot.state;
        } catch (Throwable ignored) {}
        return s;
    }

    /** smali hook in BottomSheet(): keep this sheet's activity callback in sync. Never throws. */
    public static void touch(final BottomSheetState state, boolean armed) {
        if (state == null) return;
        // Keep Nv145Pl's player/queue refs on the latest instance too: dragSheet /
        // sheetOffsetPx / collapse through a stale instance use stale collapsedBound
        // and a stale captured density in its onDelta (Vinyl intermittency).
        try {
            BottomSheetState q = Nv145Pl.QUEUE.get();
            if (q != null && q != state && keyOf(q) == keyOf(state))
                Nv145Pl.QUEUE = new WeakReference<BottomSheetState>(state);
            BottomSheetState p = Nv145Pl.PLAYER.get();
            if (p != null && p != state && keyOf(p) == keyOf(state))
                Nv145Pl.PLAYER = new WeakReference<BottomSheetState>(state);
        } catch (Throwable ignored) {}
        // r18-169: a visibly closed queue sheet must not eat Back. After a display-size
        // increase its value sits a few dp above the new collapsed bound (progress small
        // but armed); only a visibly open queue (progress > 0.02) keeps its callback.
        try {
            BottomSheetState q = Nv145Pl.QUEUE.get();
            if (armed && q != null && keyOf(q) == keyOf(state)
                    && !Nv169BackPure.queueOpen(state.getProgress())) armed = false;
        } catch (Throwable ignored) {}
        try {
            Slot slot = slotFor(state, true);
            boolean instanceChanged = slot.state != null && slot.state != state;
            Activity a = NvCtx.activity();
            long now = SystemClock.uptimeMillis();
            boolean sameActivity = a != null && slot.activity != null && slot.activity.get() == a;
            // r20-171: touch() runs on every BottomSheet recomposition (every
            // frame of a sheet animation/drag, armed() reads progress in
            // composition). When nothing changed, return before any
            // reflection; the full path below is byte-for-byte the r19 logic.
            if (Nv171BackPure.touchFastPath(slot.registered, slot.state == state,
                    armed, slot.wasArmed, slot.enabledApplied, sameActivity,
                    now - slot.lastRegisterMs)) return;
            slot.state = state;
            if (a == null || a.isFinishing()) { slot.wasArmed = armed; return; }
            if (slot.callback == null || !sameActivity) {
                slot.callback = newCallback(slot);
                slot.activity = new WeakReference<Activity>(a);
                slot.registered = false;
                slot.wasArmed = false;
                slot.enabledApplied = -1;   // fresh callback: enabled state unknown
            }
            if (slot.callback == null) { slot.wasArmed = armed; return; }  // reflection failed: fallback layers only
            boolean rising = Nv168BackPure.risingEdge(slot.wasArmed, armed);
            if (Nv170BackPure.shouldReassert(slot.registered, slot.wasArmed, armed,
                    instanceChanged, now - slot.lastRegisterMs)) {
                // remove+add: last-registered enabled handler wins a completed Back
                if (slot.registered) callRemove(slot.callback);
                slot.registered = addCallback(a, slot.callback);
                slot.lastRegisterMs = now;
            }
            applyEnabled(slot, Nv168BackPure.enabled(armed));
            if (rising) scheduleSettleReassert(slot);
            if (!armed) slot.generation++;   // cancel pending settle re-asserts
            slot.wasArmed = armed;
        } catch (Throwable t) {
            Log.w(TAG, "touch", t);
        }
    }

    /** After expand settles, reclaim deque head from handlers content registered meanwhile. */
    private static void scheduleSettleReassert(final Slot slot) {
        final int gen = ++slot.generation;
        for (long delay : Nv170BackPure.SETTLE_REASSERT_MS) {
            MAIN.postDelayed(new Runnable() {
                public void run() {
                    try {
                        if (slot.generation != gen || !slot.wasArmed || slot.callback == null
                                || !slot.registered || slot.state == null) return;
                        if (!Nv166Back.armed(slot.state)) return;
                        Activity a = NvCtx.activity();
                        if (a == null || a.isFinishing()) return;
                        callRemove(slot.callback);
                        slot.registered = addCallback(a, slot.callback);
                        slot.lastRegisterMs = SystemClock.uptimeMillis();
                        applyEnabled(slot, true);
                    } catch (Throwable t) {
                        Log.w(TAG, "reassert", t);
                    }
                }
            }, delay);
        }
    }

    /** Completed Back on this sheet: collapse, or yield to an inner layer open right now. */
    static void onBack(final Slot slot) {
        try {
            BottomSheetState state = slot != null ? slot.state : null;
            if (state == null) return;
            BottomSheetState queue = latest(Nv145Pl.QUEUE.get());
            boolean isQueue = queue != null && keyOf(queue) == keyOf(state);
            // 201: visibly open queue only (>0.5). A closed queue sitting a
            // little above its collapsed bound must never eat the player Back
            // (Nova video 2026-12-15 13:47: repeated presses, seconds delay).
            boolean queueOpen = queue != null && queue.getProgress() > 0.5f;
            boolean menu = false;
            try { menu = Nv151Ly.menuVisible(); } catch (Throwable ignored) {}
            boolean armed = Nv166Back.armed(state);
            int act = Nv170BackPure.decide(armed, isQueue, queueOpen, menu);
            // 261: wide lyrics close first (menu/queue priority unchanged)
            if (act == Nv170BackPure.ACT_COLLAPSE_SELF && Nv145Pl.closeWideLyrics()) return;
            if (act == Nv170BackPure.ACT_COLLAPSE_QUEUE) state = queue;   // queue first, directly
            if (act == Nv170BackPure.ACT_COLLAPSE_SELF
                    || act == Nv170BackPure.ACT_COLLAPSE_QUEUE) {
                Nv169Back.collapseVerified(state);   // r18-169: re-issue if it never moves
            } else {
                yield(slot, act == Nv170BackPure.ACT_YIELD_MENU ? queue : null);
            }
        } catch (Throwable t) {
            Log.w(TAG, "onBack", t);
        }
    }

    /**
     * Yield this press: disable self (and, for a menu yield, the queue callback too,
     * so the menu — visually topmost — wins the redispatch), re-dispatch through the
     * activity dispatcher, then re-enable whatever is still armed/open. A press we
     * do not act on is therefore never silently consumed (r19: stale-enabled
     * callbacks used to eat Back at mini / before the player).
     */
    private static void yield(final Slot slot, BottomSheetState holdQueue) {
        final Activity a = NvCtx.activity();
        if (a == null || slot == null || slot.callback == null) return;
        final Slot queueSlot = holdQueue != null ? slotFor(holdQueue, false) : null;
        final boolean holdQueueCb = queueSlot != null && queueSlot != slot
                && queueSlot.callback != null;
        applyEnabled(slot, false);
        if (holdQueueCb) applyEnabled(queueSlot, false);
        try { a.onBackPressed(); } catch (Throwable t) { Log.w(TAG, "yield", t); }
        a.getWindow().getDecorView().post(new Runnable() {
            public void run() {
                try {
                    if (slot.state != null && Nv166Back.armed(slot.state))
                        applyEnabled(slot, true);
                    if (holdQueueCb && queueSlot.state != null
                            && queueSlot.state.getProgress() > 0.02f)
                        applyEnabled(queueSlot, true);
                } catch (Throwable ignored) {}
            }
        });
    }

    // ------------------------------------------------------------------ reflection glue
    private static Object newCallback(final Slot slot) {
        try {
            Class<?> cls = Class.forName("androidx.fragment.app.FragmentManager$1");
            Constructor<?> ctor = cls.getConstructor(Function1.class);
            Function1 fn = new Function1() {
                public Object invoke(Object arg) { onBack(slot); return Unit.INSTANCE; }
            };
            return ctor.newInstance(fn);
        } catch (Throwable t) {
            Log.w(TAG, "newCallback", t);
            return null;
        }
    }

    // r20-171: cached reflection. touch() is per-recomposition; the r19 code
    // re-ran Class.getMethod (a linear search over public methods) plus a
    // varargs/array allocation on every call, on the main thread, during
    // sheet animations. Methods are resolved once per declaring class.
    private static volatile Method mSetEnabled, mRemove, mGetDispatcher, mAddCallback;
    private static volatile Class<?> mAddCallbackOwner;

    private static boolean addCallback(Activity a, Object callback) {
        try {
            Method getDisp = mGetDispatcher;
            if (getDisp == null || !getDisp.getDeclaringClass().isInstance(a)) {
                getDisp = a.getClass().getMethod("getOnBackPressedDispatcher");
                mGetDispatcher = getDisp;
            }
            Object disp = getDisp.invoke(a);
            if (disp == null) return false;
            Method add = mAddCallback;
            if (add == null || mAddCallbackOwner != disp.getClass()) {
                add = null;
                for (Method m : disp.getClass().getMethods()) {
                    if ("addCallback".equals(m.getName()) && m.getParameterTypes().length == 2) { add = m; break; }
                }
                if (add == null) return false;
                mAddCallback = add;
                mAddCallbackOwner = disp.getClass();
            }
            add.invoke(disp, callback, a);   // (callback, lifecycleOwner = activity)
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "addCallback", t);
            return false;
        }
    }

    /** setEnabled via cached Method, only when the applied value changes. */
    private static void applyEnabled(Slot slot, boolean enabled) {
        if (slot == null || slot.callback == null) return;
        if (!Nv171BackPure.enabledChangeDue(slot.enabledApplied, enabled)) return;
        try {
            Method m = mSetEnabled;
            if (m == null || !m.getDeclaringClass().isInstance(slot.callback)) {
                m = slot.callback.getClass().getMethod("setEnabled", boolean.class);
                mSetEnabled = m;
            }
            m.invoke(slot.callback, Boolean.valueOf(enabled));
            slot.enabledApplied = enabled ? 1 : 0;
        } catch (Throwable t) {
            slot.enabledApplied = -1;   // unknown: next touch retries the full path
            Log.w(TAG, "setEnabled", t);
        }
    }

    private static void callRemove(Object callback) {
        try {
            Method m = mRemove;
            if (m == null || !m.getDeclaringClass().isInstance(callback)) {
                m = callback.getClass().getMethod("remove");
                mRemove = m;
            }
            m.invoke(callback);
        } catch (Throwable t) {
            Log.w(TAG, "remove", t);
        }
    }
}
