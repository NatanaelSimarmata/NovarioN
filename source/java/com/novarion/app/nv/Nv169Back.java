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

/**
 * NovarioN 1.23 r18 worker A: verified sheet collapse for Back + Vinyl swipe-down
 * (NOTES-169-back.md), r19 strengthened (NOTES-170-back.md). PUBLIC class +
 * collapseVerified(): called from Nv168Back (activity Back callback) and Nv145Pl
 * (Vinyl release / handle), same nv package, kept public so any future smali hook
 * can call it cross-package too.
 *
 * collapseSoft() alone can be cancelled before it moves the sheet: every sheet
 * bounds change (display-size factor, system-bar insets on expand/collapse)
 * recreates BottomSheetState and launches animateTo(anchorValue) on the shared
 * Animatable, cancelling the in-flight collapse spring. r18 re-issued only while
 * progress stayed > 0.9 (never moved), max 2 retries inside 1.4 s — a spring
 * cancelled after moving partway (sheet stuck mid), or churn outlasting the
 * window, still left the sheet up: intermittent. r19: checks every 80 ms for
 * 2.4 s, retries at 300/700/1200 ms on never-moved OR stalled progress (max 3),
 * resolves the LATEST state instance each tick (bounds recreate swaps it; stale
 * collapsedBound would settle off-anchor), snap-drives the remaining travel if
 * three springs never moved it at all, and aborts if the user re-expands.
 * A cancelled predictive Back gesture never reaches here, so it still does nothing.
 * expandVerified() is the symmetric guard for a Vinyl partial-swipe release.
 */
public final class Nv169Back {
    private Nv169Back() {}

    static final String TAG = "Nv169Back";

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    /** Key = shared Animatable: a bounds recreate must not orphan the verification. */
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

    /** Collapse this sheet to mini, re-issuing if the collapse is cancelled/stalled. Never throws. */
    public static void collapseVerified(final BottomSheetState state) {
        if (state == null) return;
        // r20-171: overlay follow + immediate controller kick BEFORE the
        // spring starts, so a Back minimise is visible from the next frame
        // (player sheet only; queue/at-mini collapses are filtered inside).
        Nv145Pl.onSheetCollapseStarted(state);
        try {
            Nv168Back.latest(state).collapse();   // r24 task 3: stiff spring (1500) = instant minimise, was 400/480 soft
        } catch (Throwable t) {
            Log.w(TAG, "collapse", t);
            return;
        }
        final int token = claimToken(state);
        final WeakReference<BottomSheetState> ref = new WeakReference<BottomSheetState>(state);
        final long start = System.currentTimeMillis();
        final float startProgress = progressOf(state);   // 204
        final float[] minProgress = {Float.MAX_VALUE};
        final float[] lastProgress = {Float.NaN};
        final long[] lastChangeMs = {start};
        final int[] retries = {0};
        final boolean[] snapped = {false};
        final boolean[] nudged = {false};   // 204
        MAIN.postDelayed(new Runnable() {
            public void run() {
                try {
                    BottomSheetState s0 = ref.get();
                    if (s0 == null || !tokenCurrent(s0, token)) return;   // superseded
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
                    // 204 (Nova 14:24: Back delay only at Ukuran tampilan 100%):
                    // at that density the bounds-recreate animateTo can cancel the
                    // collapse spring before it moves (known since r18, "broken at
                    // 100%+"), and the old 300 ms retry made it feel dead. If the
                    // sheet has not visibly moved by the first tick, drive it down
                    // a chunk immediately via the drag path so movement is seen on
                    // this press; the spring/verify loop settles the rest.
                    if (!nudged[0] && elapsed >= 40L && progress > 0.9f
                            && progress > startProgress - 0.02f) {
                        nudged[0] = true;
                        snapDown(s, 0.45f);
                        // 288 (video 1.22): nudge mendarat di progress ~0,55,
                        // zona mati — shouldRetry butuh >0,9, verifyDone
                        // butuh min<0,5 — jadi sheet diam di tengah sampai
                        // stall-retry 280/300 ms (freeze 0,33-0,42 dtk di
                        // video, dua kali). Terbitkan collapse() ulang
                        // SEKARANG pada state terbaru agar spring
                        // melanjutkan sisa perjalanan; ini panggilan yang
                        // sama yang dulu baru datang ~320 ms kemudian.
                        // Bila spring ini pun batal, stall-retry 288 di
                        // bawah tetap jadi pengaman.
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
                        s.collapse();   // settle exactly on the mini anchor after the snap
                        snapped[0] = false;
                        lastChangeMs[0] = now;
                    } else {
                        long retryAt = retries[0] == 0 ? 80L : retries[0] == 1 ? 300L : 700L;   // 204: instant retry
                        if (elapsed >= retryAt
                                && (Nv169BackPure.shouldRetry(progress, minProgress[0], retries[0])
                                    // 288: tanpa jari menyeret, diam 120 ms
                                    // sudah bukti spring batal; ambang lama
                                    // 280/300 ms hanya saat dragging.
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
        }, 40L);   // 204: first verify tick early (was 80 ms)
    }

    private static float progressOf(BottomSheetState s) {
        try { return s != null ? Nv168Back.latest(s).getProgress() : 0f; } catch (Throwable t) { return 0f; }
    }

    /**
     * Final fallback: drive the sheet down by exactly its remaining travel via
     * dispatchRawDelta (the drag snapTo path; anchor is already collapsed, and
     * the delta is capped at the travel so it cannot overshoot into dismissed).
     * Only with a known value/bound/density — otherwise skip rather than guess.
     */
    private static void snapDown(BottomSheetState s) { snapDown(s, 0.99f); }

    private static void snapDown(BottomSheetState s, float frac) {
        try {
            if (s.animatable == null) return;
            Object v = s.animatable.getValue();
            if (!(v instanceof androidx.compose.ui.unit.Dp)) return;
            float valueDp = ((androidx.compose.ui.unit.Dp) v).value;
            float travelDp = valueDp - s.collapsedBound;
            if (travelDp <= 0f) return;
            float pxPerDp = Nv145Pl.pxPerDp();   // r22 task 6: cached factor, no prefs read on the Back path
            if (pxPerDp <= 0f) return;
            s.dispatchRawDelta(travelDp * pxPerDp * frac);   // 204
        } catch (Throwable t) {
            Log.w(TAG, "snap", t);
        }
    }

    /** Expand this sheet to full, re-issuing if the release spring is cancelled/stalled. Never throws. */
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
