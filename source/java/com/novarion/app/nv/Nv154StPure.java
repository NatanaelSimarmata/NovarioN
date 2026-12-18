package com.novarion.app.nv;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * 1.23 r3 (worker st, item 5 "Waktu habis") — pure logic, no Android / Metrolist / kotlinx types (unit-tested in qa154/st).
 *
 * Budgets (all ms). The resolver waits at most GATE_MS (ExtractionGate, patch109) and the quality guard (Nv152Aq) may
 * already have used up to AQ_WAIT_MS of it before the YouTube path starts. Metrolist's main extraction was cut at a
 * fixed 25 s, so a slow phone that needs PoToken + cipher (cold QuickJS) never got the remaining ~16 s of the gate.
 *  - main extraction:  MAIN_MS (36 s) = GATE 45 - AQ 3.8 - RESERVE ~5.2 (direct-client rescue fails/answers in < 1 s each).
 *  - alternative song: what is left of the gate after the main attempt, clamped to [ALT_MIN_MS, ALT_MAX_MS] (old fixed 25 s = max).
 *
 * Flights (carry-over): the main extraction runs as a detached job. When the waiter's budget ends, the job is NOT
 * cancelled (cancelling threw away the cold PoToken/cipher warm-up, so every retry started cold again); the next
 * request for the same song (ExoPlayer retry / tap again) joins it, or takes its result if it finished meanwhile.
 * Bounded: at most MAX_FLIGHTS live jobs, a job is joined only while younger than FLIGHT_MAX_MS, a finished result is
 * reused only within REUSE_MS and only when the excluded-client set is the same (a 401/403/410 rejection adds a client
 * to that set, so a rejected stream is never handed out again — Nova's rule "keep cached link unless 401/403/410").
 */
public final class Nv154StPure {
    public static final long GATE_MS = 45_000L;
    public static final long AQ_WAIT_MS = 3_800L;
    public static final long OLD_MAIN_MS = 25_000L;
    public static final long MAIN_MS = 36_000L;
    public static final long ALT_MIN_MS = 8_000L;
    public static final long ALT_MAX_MS = 25_000L;
    public static final long ALT_SAFETY_MS = 1_000L;
    public static final long FLIGHT_MAX_MS = 100_000L;
    public static final long REUSE_MS = 90_000L;
    public static final long MAIN_MARK_TTL_MS = 120_000L;
    public static final int MAX_FLIGHTS = 2;

    public static final int NEW = 0, JOIN = 1, REUSE = 2, INLINE = 3;

    /** Main extraction budget (replaces the fixed 25 s). Always >= the old value. */
    public static long mainMs() { return MAIN_MS; }

    /** Budget for the alternative-song attempt, given when the main attempt began (<=0 = unknown -> old 25 s). */
    public static long altMs(long mainStart, long now) {
        if (mainStart <= 0 || now < mainStart || now - mainStart > MAIN_MARK_TTL_MS) return ALT_MAX_MS;
        long left = GATE_MS - AQ_WAIT_MS - (now - mainStart) - ALT_SAFETY_MS;
        if (left < ALT_MIN_MS) return ALT_MIN_MS;
        if (left > ALT_MAX_MS) return ALT_MAX_MS;
        return left;
    }

    /** State of one detached main extraction, as seen by the caller (the job itself lives in Nv154St). */
    public static final class Flight {
        public final String key; public final Set<String> excluded; public final long started;
        public Object job;
        public Flight(String key, Set<String> excluded, long started) { this.key = key; this.excluded = excluded; this.started = started; }
    }

    /** What a new request should do. active/completedOk/failed describe f's job (f may be null). */
    public static int decide(Flight f, Set<String> excluded, long now, boolean active, boolean completedOk, int liveOthers) {
        if (f != null && sameSet(f.excluded, excluded)) {
            long age = now - f.started;
            if (active && age >= 0 && age < FLIGHT_MAX_MS) return JOIN;
            if (completedOk && age >= 0 && age < REUSE_MS) return REUSE;
        }
        if (liveOthers >= MAX_FLIGHTS) return INLINE;
        return NEW;
    }

    public static boolean sameSet(Set<String> a, Set<String> b) {
        boolean ae = a == null || a.isEmpty(), be = b == null || b.isEmpty();
        if (ae || be) return ae && be;
        return a.equals(b);
    }

    public static String key(String videoId, String hints) {
        return (videoId == null ? "" : videoId) + "|" + (hints == null ? "" : hints);
    }

    /** Main-start marks (videoId -> time), so the alternative attempt knows how much of the gate is left. */
    public static final class Marks {
        private final HashMap<String, Long> m = new HashMap<>();
        private String last; private long lastAt;
        public synchronized void mark(String videoId, long now) {
            prune(now);
            if (videoId != null) m.put(videoId, now);
            last = videoId; lastAt = now;
        }
        /** Most recent main start (the alternative attempt follows its own main attempt on the same coroutine). */
        public synchronized long lastStart(long now) {
            if (last == null || now - lastAt > MAIN_MARK_TTL_MS) return 0L;
            return lastAt;
        }
        public synchronized long start(String videoId, long now) {
            Long t = videoId == null ? null : m.get(videoId);
            return (t == null || now - t > MAIN_MARK_TTL_MS) ? 0L : t;
        }
        private void prune(long now) {
            Iterator<Map.Entry<String, Long>> it = m.entrySet().iterator();
            while (it.hasNext()) if (now - it.next().getValue() > MAIN_MARK_TTL_MS) it.remove();
            while (m.size() > 32) { it = m.entrySet().iterator(); it.next(); it.remove(); }
        }
    }
}
