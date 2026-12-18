package com.novarion.app.nv;

import java.util.TimeZone;
import java.util.TreeSet;


final class Nv147StPure {
    private Nv147StPure() {}

    static final int WH_DAYS = 137;
    static final int OPEN_MIN = 8 * 60 + 8;
    static final int CLOSE_MIN = 18 * 60 + 8;
    static final int MAX_N = 1000;

    static long epochDay(long ms, TimeZone z) { return Math.floorDiv(ms + z.getOffset(ms), 86400000L); }
    static int minuteOfDay(long ms, TimeZone z) { return (int) (Math.floorMod(ms + z.getOffset(ms), 86400000L) / 60000L); }
    static boolean inWindow(int min) { return min >= OPEN_MIN && min <= CLOSE_MIN; }
    static boolean eligibleRun(int L) { return L >= WH_DAYS && L % WH_DAYS == 0; }


    static final int OK = 0, GUEST = 1, OWNED = 2, NOT_ELIGIBLE = 3, NO_TIME = 4, WRONG_DAY = 5, BEFORE = 6, AFTER = 7;


    static int claim(boolean guest, boolean owned, int runToday, long runDay, long srvMs, String lockedTz, long devMs, TimeZone devTz) {
        if (guest) return GUEST;
        if (owned) return OWNED;
        if (!eligibleRun(runToday)) return NOT_ELIGIBLE;
        if (epochDay(devMs, devTz) != runDay) return NOT_ELIGIBLE;
        if (srvMs <= 0) return NO_TIME;
        TimeZone z = TimeZone.getTimeZone(lockedTz == null || lockedTz.isEmpty() ? "GMT" : lockedTz);
        if (epochDay(srvMs, z) != runDay) return WRONG_DAY;
        int min = minuteOfDay(srvMs, z);
        if (min < OPEN_MIN) return BEFORE;
        if (min > CLOSE_MIN) return AFTER;
        return OK;
    }


    static int hint(boolean guest, boolean owned, int runToday, long runDay, String lockedTz, long devMs, TimeZone devTz) {
        int c = claim(guest, owned, runToday, runDay, devMs, lockedTz, devMs, devTz);
        if (c == GUEST || c == OWNED || c == NOT_ELIGIBLE || c == NO_TIME) return -1;
        return c;
    }


    static TreeSet<Long> set(long[] a) { TreeSet<Long> s = new TreeSet<Long>(); if (a != null) for (long d : a) s.add(d); return s; }


    static final class Applied { TreeSet<Long> extra, syn; }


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


    static TreeSet<Long> restore(long[] curExtra, long[] syn) {
        TreeSet<Long> s = set(curExtra);
        if (syn != null) for (long d : syn) s.remove(d);
        return s;
    }


    static int runLen(TreeSet<Long> days, long e) {
        int L = 0;
        while (days.contains(e - L) && L < 100000) L++;
        return L;
    }


    static int runToday(TreeSet<Long> days, long today) { return days.contains(today) ? runLen(days, today) : 0; }


    static int streak(TreeSet<Long> days, long today) {
        if (days.contains(today)) return runLen(days, today);
        if (days.contains(today - 1)) return runLen(days, today - 1);
        return 0;
    }

    static int parseN(String s) {
        try { int v = Integer.parseInt(s == null ? "" : s.trim()); return v < 1 || v > MAX_N ? -1 : v; } catch (Throwable t) { return -1; }
    }
}
