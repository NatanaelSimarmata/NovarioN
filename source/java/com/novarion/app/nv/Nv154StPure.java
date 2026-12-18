package com.novarion.app.nv;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;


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


    public static long mainMs() { return MAIN_MS; }


    public static long altMs(long mainStart, long now) {
        if (mainStart <= 0 || now < mainStart || now - mainStart > MAIN_MARK_TTL_MS) return ALT_MAX_MS;
        long left = GATE_MS - AQ_WAIT_MS - (now - mainStart) - ALT_SAFETY_MS;
        if (left < ALT_MIN_MS) return ALT_MIN_MS;
        if (left > ALT_MAX_MS) return ALT_MAX_MS;
        return left;
    }


    public static final class Flight {
        public final String key; public final Set<String> excluded; public final long started;
        public Object job;
        public Flight(String key, Set<String> excluded, long started) { this.key = key; this.excluded = excluded; this.started = started; }
    }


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


    public static final class Marks {
        private final HashMap<String, Long> m = new HashMap<>();
        private String last; private long lastAt;
        public synchronized void mark(String videoId, long now) {
            prune(now);
            if (videoId != null) m.put(videoId, now);
            last = videoId; lastAt = now;
        }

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
