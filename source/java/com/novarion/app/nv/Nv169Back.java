package com.novarion.app.nv;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import com.metrolist.music.ui.component.BottomSheetState;
import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;


public final class Nv169Back {
    private Nv169Back() {}

    static final String TAG = "Nv169Back";

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static final Map<Object, Integer> TOKENS =
            Collections.synchronizedMap(new WeakHashMap<Object, Integer>());
    private static int nextToken;

    private static Object keyOf(BottomSheetState s) {
        return s != null && s.animatable != null ? (Object) s.animatable : (Object) s;
    }

    private static int claimToken(BottomSheetState state) {
        synchronized (TOKENS) {
            int token = ++nextToken;
            TOKENS.put(keyOf(state), Integer.valueOf(token));
            return token;
        }
    }

    private static boolean tokenCurrent(BottomSheetState state, int token) {
        synchronized (TOKENS) {
            Integer cur = TOKENS.get(keyOf(state));
            return cur != null && cur.intValue() == token;
        }
    }


    public static void collapseVerified(final BottomSheetState state) {
        if (state == null) return;


        Nv145Pl.onSheetCollapseStarted(state);
        try {
            Nv168Back.latest(state).collapse();
        } catch (Throwable t) {
            Log.w(TAG, "collapse", t);
            return;
        }
        final int token = claimToken(state);
        final WeakReference<BottomSheetState> ref = new WeakReference<BottomSheetState>(state);
        final long start = System.currentTimeMillis();
        final float startProgress = progressOf(state);
        final float[] minProgress = {Float.MAX_VALUE};
        final float[] lastProgress = {Float.NaN};
        final long[] lastChangeMs = {start};
        final int[] retries = {0};
        final boolean[] snapped = {false};
        final boolean[] nudged = {false};
        MAIN.postDelayed(new Runnable() {
            public void run() {
                try {
                    BottomSheetState s0 = ref.get();
                    if (s0 == null || !tokenCurrent(s0, token)) return;
                    BottomSheetState s = Nv168Back.latest(s0);
                    long now = System.currentTimeMillis();
                    long elapsed = now - start;
                    float progress = s.getProgress();
                    if (progress < minProgress[0]) minProgress[0] = progress;
                    if (Float.isNaN(lastProgress[0])
                            || Math.abs(progress - lastProgress[0]) > 0.005f) {
                        lastProgress[0] = progress;
                        lastChangeMs[0] = now;
                    }


                    if (!nudged[0] && elapsed >= 40L && progress > 0.9f
                            && progress > startProgress - 0.02f) {
                        nudged[0] = true;
                        snapDown(s, 0.45f);


                        try { Nv168Back.latest(s).collapse(); }
                        catch (Throwable t) { Log.w(TAG, "collapseAfterNudge", t); }
                        lastChangeMs[0] = now;
                    }
                    if (Nv169BackPure.verifyDone(progress, minProgress[0])) return;
                    if (Nv170BackPure.abortRising(progress, minProgress[0])) return;
                    if (elapsed >= 2400L) return;
                    long stallMs = now - lastChangeMs[0];
                    if (Nv170BackPure.shouldSnap(progress, minProgress[0], elapsed, snapped[0])) {
                        snapped[0] = true;
                        snapDown(s);
                    } else if (snapped[0] && elapsed >= 1850L && progress > 0.02f
                            && minProgress[0] > 0.5f) {
                        retries[0]++;
                        s.collapse();
                        snapped[0] = false;
                        lastChangeMs[0] = now;
                    } else {
                        long retryAt = retries[0] == 0 ? 80L : retries[0] == 1 ? 300L : 700L;
                        if (elapsed >= retryAt
                                && (Nv169BackPure.shouldRetry(progress, minProgress[0], retries[0])


                                    || Nv288BackPure.shouldRetryStalled(progress, minProgress[0],
                                            retries[0], stallMs, elapsed, Nv145Pl.dragging))) {
                            retries[0]++;
                            s.collapse();
                            lastChangeMs[0] = now;
                        }
                    }
                    MAIN.postDelayed(this, 80L);
                } catch (Throwable t) {
                    Log.w(TAG, "verify", t);
                }
            }
        }, 40L);
    }

    private static float progressOf(BottomSheetState s) {
        try { return s != null ? Nv168Back.latest(s).getProgress() : 0f; } catch (Throwable t) { return 0f; }
    }


    private static void snapDown(BottomSheetState s) { snapDown(s, 0.99f); }

    private static void snapDown(BottomSheetState s, float frac) {
        try {
            if (s.animatable == null) return;
            Object v = s.animatable.getValue();
            if (!(v instanceof androidx.compose.ui.unit.Dp)) return;
            float valueDp = ((androidx.compose.ui.unit.Dp) v).value;
            float travelDp = valueDp - s.collapsedBound;
            if (travelDp <= 0f) return;
            float pxPerDp = Nv145Pl.pxPerDp();
            if (pxPerDp <= 0f) return;
            s.dispatchRawDelta(travelDp * pxPerDp * frac);
        } catch (Throwable t) {
            Log.w(TAG, "snap", t);
        }
    }


    public static void expandVerified(final BottomSheetState state) {
        if (state == null) return;
        final float startProgress;
        try {
            BottomSheetState s = Nv168Back.latest(state);
            startProgress = s.getProgress();
            s.expandSoft();
        } catch (Throwable t) {
            Log.w(TAG, "expand", t);
            return;
        }
        final int token = claimToken(state);
        final WeakReference<BottomSheetState> ref = new WeakReference<BottomSheetState>(state);
        final long start = System.currentTimeMillis();
        final float[] lastProgress = {Float.NaN};
        final long[] lastChangeMs = {start};
        final int[] retries = {0};
        MAIN.postDelayed(new Runnable() {
            public void run() {
                try {
                    BottomSheetState s0 = ref.get();
                    if (s0 == null || !tokenCurrent(s0, token)) return;
                    BottomSheetState s = Nv168Back.latest(s0);
                    long now = System.currentTimeMillis();
                    long elapsed = now - start;
                    float progress = s.getProgress();
                    if (Float.isNaN(lastProgress[0])
                            || Math.abs(progress - lastProgress[0]) > 0.005f) {
                        lastProgress[0] = progress;
                        lastChangeMs[0] = now;
                    }
                    if (Nv170BackPure.expandDone(progress, startProgress)) return;
                    if (elapsed >= 1600L) return;
                    long retryAt = retries[0] == 0 ? 300L : 700L;
                    if (elapsed >= retryAt
                            && Nv170BackPure.shouldRetryExpand(progress, startProgress, retries[0],
                                    now - lastChangeMs[0], elapsed, Nv145Pl.dragging)) {
                        retries[0]++;
                        s.expandSoft();
                        lastChangeMs[0] = now;
                    }
                    MAIN.postDelayed(this, 80L);
                } catch (Throwable t) {
                    Log.w(TAG, "verifyExpand", t);
                }
            }
        }, 80L);
    }
}
