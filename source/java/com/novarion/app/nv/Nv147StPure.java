package com.novarion.app.nv;

import java.util.TimeZone;
import java.util.TreeSet;

/**
 * NovarioN 1.10 vc47 "st" (task 9 + Nova 07:38 claim rule) — pure logic, no Android (unit-tested in qa147/st).
 *  - White Holes is NEVER auto-granted: on an eligible day (unbroken run ending TODAY = 137·k) the White Holes tile shows
 *    "Klaim", usable only 08:08:00–18:08:59 in the timezone locked at first login, checked against trusted time.
 *  - "Atur runtutan (uji)" (∞ account only): synthetic listening days so the app's own streak = N with today = day N.
 */
final class Nv147StPure {
    private Nv147StPure() {}

    static final int WH_DAYS = 137;
    static final int OPEN_MIN = 8 * 60 + 8;     // 08:08
    static final int CLOSE_MIN = 18 * 60 + 8;   // 18:08 (the whole minute 18:08 still counts; 18:09 = closed)
    static final int MAX_N = 1000;

    static long epochDay(long ms, TimeZone z) { return Math.floorDiv(ms + z.getOffset(ms), 86400000L); }
    static int minuteOfDay(long ms, TimeZone z) { return (int) (Math.floorMod(ms + z.getOffset(ms), 86400000L) / 60000L); }
    static boolean inWindow(int min) { return min >= OPEN_MIN && min <= CLOSE_MIN; }
    static boolean eligibleRun(int L) { return L >= WH_DAYS && L % WH_DAYS == 0; }

    // ------------------------------------------------------------------ claim decision
    static final int OK = 0, GUEST = 1, OWNED = 2, NOT_ELIGIBLE = 3, NO_TIME = 4, WRONG_DAY = 5, BEFORE = 6, AFTER = 7;

    /**
     * @param runToday length of the run ending on runDay (0 if runDay is not a listening day)
     * @param runDay   the streak manager's "today" (device-local epoch day) when runToday was computed
     * @param srvMs    trusted time (Google Date header), &lt;= 0 = unknown
     * @param lockedTz timezone id locked at first login
     * @param devMs    device clock, devTz device timezone (only used to drop stale state from an earlier day)
     */
    static int claim(boolean guest, boolean owned, int runToday, long runDay, long srvMs, String lockedTz, long devMs, TimeZone devTz) {
        if (guest) return GUEST;
        if (owned) return OWNED;
        if (!eligibleRun(runToday)) return NOT_ELIGIBLE;
        if (epochDay(devMs, devTz) != runDay) return NOT_ELIGIBLE;   // state computed on an earlier day
        if (srvMs <= 0) return NO_TIME;
        TimeZone z = TimeZone.getTimeZone(lockedTz == null || lockedTz.isEmpty() ? "GMT" : lockedTz);
        if (epochDay(srvMs, z) != runDay) return WRONG_DAY;          // clock/date tampering or locked-day ≠ streak day
        int min = minuteOfDay(srvMs, z);
        if (min < OPEN_MIN) return BEFORE;
        if (min > CLOSE_MIN) return AFTER;
        return OK;
    }

    /** What the tile shows (device clock as a hint; the tap re-checks with trusted time). -1 = no Klaim at all. */
    static int hint(boolean guest, boolean owned, int runToday, long runDay, String lockedTz, long devMs, TimeZone devTz) {
        int c = claim(guest, owned, runToday, runDay, devMs, lockedTz, devMs, devTz);
        if (c == GUEST || c == OWNED || c == NOT_ELIGIBLE || c == NO_TIME) return -1;
        return c;   // OK = active button; BEFORE / AFTER / WRONG_DAY = disabled + "Bisa diklaim 08:08–18:08"
    }

    // ------------------------------------------------------------------ Atur runtutan (uji)
    static TreeSet<Long> set(long[] a) { TreeSet<Long> s = new TreeSet<Long>(); if (a != null) for (long d : a) s.add(d); return s; }

    /** Result of an apply: new extra listening days + the days this tool added (for Kembalikan). */
    static final class Applied { TreeSet<Long> extra, syn; }

    /**
     * curExtra = extra listening days now (Nv139Sync "days"), prevSyn = days added by an earlier apply.
     * New run = [today-n+1 .. today]; earlier synthetic days are removed first, so re-applying is idempotent.
     */
    static Applied apply(long[] curExtra, long[] prevSyn, long today, int n) {
        n = Math.max(1, Math.min(MAX_N, n));
        TreeSet<Long> clean = set(curExtra);
        for (long d : (prevSyn == null ? new long[0] : prevSyn)) clean.remove(d);
        Applied r = new Applied();
        r.syn = new TreeSet<Long>();
        r.extra = new TreeSet<Long>(clean);
        for (long d = today - n + 1; d <= today; d++) { if (!clean.contains(d)) r.syn.add(d); r.extra.add(d); }
        return r;
    }

    /** Kembalikan: current extra days minus the synthetic ones (real/merged days stay). */
    static TreeSet<Long> restore(long[] curExtra, long[] syn) {
        TreeSet<Long> s = set(curExtra);
        if (syn != null) for (long d : syn) s.remove(d);
        return s;
    }

    /** Same rule as Nv134.runLen / the streak manager: consecutive days ending at e (listening or recovered). */
    static int runLen(TreeSet<Long> days, long e) {
        int L = 0;
        while (days.contains(e - L) && L < 100000) L++;
        return L;
    }

    /** Run ending today, or 0 if today is not counted yet (the streak manager then shows the run ending yesterday). */
    static int runToday(TreeSet<Long> days, long today) { return days.contains(today) ? runLen(days, today) : 0; }

    /** Displayed streak: run ending today, else run ending yesterday (WAITING), else 0. */
    static int streak(TreeSet<Long> days, long today) {
        if (days.contains(today)) return runLen(days, today);
        if (days.contains(today - 1)) return runLen(days, today - 1);
        return 0;
    }

    static int parseN(String s) {
        try { int v = Integer.parseInt(s == null ? "" : s.trim()); return v < 1 || v > MAX_N ? -1 : v; } catch (Throwable t) { return -1; }
    }
}
