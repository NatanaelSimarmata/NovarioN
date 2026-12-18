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


public final class Nv168Back {
    private Nv168Back() {}

    static final String TAG = "Nv168Back";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    static final class Slot {
        Object callback;
        WeakReference<Activity> activity;
        BottomSheetState state;
        boolean wasArmed;
        boolean registered;
        long lastRegisterMs;
        int generation;
        int enabledApplied = -1;
    }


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


    public static BottomSheetState latest(BottomSheetState s) {
        if (s == null) return null;
        try {
            Slot slot = slotFor(s, false);
            if (slot != null && slot.state != null) return slot.state;
        } catch (Throwable ignored) {}
        return s;
    }


    public static void touch(final BottomSheetState state, boolean armed) {
        if (state == null) return;


        try {
            BottomSheetState q = Nv145Pl.QUEUE.get();
            if (q != null && q != state && keyOf(q) == keyOf(state))
                Nv145Pl.QUEUE = new WeakReference<BottomSheetState>(state);
            BottomSheetState p = Nv145Pl.PLAYER.get();
            if (p != null && p != state && keyOf(p) == keyOf(state))
                Nv145Pl.PLAYER = new WeakReference<BottomSheetState>(state);
        } catch (Throwable ignored) {}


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
                slot.enabledApplied = -1;
            }
            if (slot.callback == null) { slot.wasArmed = armed; return; }
            boolean rising = Nv168BackPure.risingEdge(slot.wasArmed, armed);
            if (Nv170BackPure.shouldReassert(slot.registered, slot.wasArmed, armed,
                    instanceChanged, now - slot.lastRegisterMs)) {

                if (slot.registered) callRemove(slot.callback);
                slot.registered = addCallback(a, slot.callback);
                slot.lastRegisterMs = now;
            }
            applyEnabled(slot, Nv168BackPure.enabled(armed));
            if (rising) scheduleSettleReassert(slot);
            if (!armed) slot.generation++;
            slot.wasArmed = armed;
        } catch (Throwable t) {
            Log.w(TAG, "touch", t);
        }
    }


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


    static void onBack(final Slot slot) {
        try {
            BottomSheetState state = slot != null ? slot.state : null;
            if (state == null) return;
            BottomSheetState queue = latest(Nv145Pl.QUEUE.get());
            boolean isQueue = queue != null && keyOf(queue) == keyOf(state);


            boolean queueOpen = queue != null && queue.getProgress() > 0.5f;
            boolean menu = false;
            try { menu = Nv151Ly.menuVisible(); } catch (Throwable ignored) {}
            boolean armed = Nv166Back.armed(state);
            int act = Nv170BackPure.decide(armed, isQueue, queueOpen, menu);

            if (act == Nv170BackPure.ACT_COLLAPSE_SELF && Nv145Pl.closeWideLyrics()) return;
            if (act == Nv170BackPure.ACT_COLLAPSE_QUEUE) state = queue;
            if (act == Nv170BackPure.ACT_COLLAPSE_SELF
                    || act == Nv170BackPure.ACT_COLLAPSE_QUEUE) {
                Nv169Back.collapseVerified(state);
            } else {
                yield(slot, act == Nv170BackPure.ACT_YIELD_MENU ? queue : null);
            }
        } catch (Throwable t) {
            Log.w(TAG, "onBack", t);
        }
    }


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
            add.invoke(disp, callback, a);
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "addCallback", t);
            return false;
        }
    }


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
            slot.enabledApplied = -1;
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
