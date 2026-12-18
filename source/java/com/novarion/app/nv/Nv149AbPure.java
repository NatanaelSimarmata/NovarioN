package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;


final class Nv149AbPure {
    private Nv149AbPure() {}

    static final int MAX = 30;
    static final long MIN_LEN = 300;
    static final long PAST_B = 1500;

    static final class Loop {
        String name; long a, b;
        Loop(String n, long a, long b) { name = n; this.a = a; this.b = b; }
        @Override public String toString() { return name + "[" + a + "-" + b + "]"; }
    }

    static String clean(String n) {
        if (n == null) return "";
        String s = n.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim();
        while (s.contains("  ")) s = s.replace("  ", " ");
        return s.length() > 40 ? s.substring(0, 40) : s;
    }

    static List<Loop> parse(String s) {
        List<Loop> l = new ArrayList<Loop>();
        if (s == null || s.length() == 0) return l;
        for (String row : s.split("\n")) {
            String[] p = row.split("\t");
            if (p.length != 3) continue;
            try {
                long a = Long.parseLong(p[1]), b = Long.parseLong(p[2]);
                if (valid(a, b)) l.add(new Loop(p[0], a, b));
            } catch (Throwable ignored) {}
        }
        return l;
    }

    static String format(List<Loop> l) {
        StringBuilder b = new StringBuilder();
        for (Loop x : l) {
            if (b.length() > 0) b.append('\n');
            b.append(clean(x.name)).append('\t').append(x.a).append('\t').append(x.b);
        }
        return b.toString();
    }


    static String add(String s, String name, long a, long b) {
        List<Loop> l = parse(s);
        if (!valid(a, b)) return format(l);
        l.add(new Loop(clean(name), a, b));
        while (l.size() > MAX) l.remove(0);
        return format(l);
    }

    static String remove(String s, int idx) {
        List<Loop> l = parse(s);
        if (idx >= 0 && idx < l.size()) l.remove(idx);
        return format(l);
    }

    static boolean valid(long a, long b) { return a >= 0 && b - a >= MIN_LEN; }

    static boolean shouldJump(long pos, long a, long b) { return pos >= b - 15 && pos <= b + PAST_B; }


    static long nextCheck(long pos, long a, long b, float speed) {
        float sp = speed <= 0.05f ? 1f : speed;
        if (pos >= b) return 15;
        long left = (long) ((b - pos) / sp);
        if (left > 600) return Math.min(1000, left - 300);
        return Math.max(5, Math.min(15, left / 2));
    }


    static long[] lineRange(long[] starts, int i, int j, long durMs) {
        if (starts == null || starts.length == 0) return null;
        int lo = Math.max(0, Math.min(i, j)), hi = Math.min(starts.length - 1, Math.max(i, j));
        long a = starts[lo];
        long b = hi + 1 < starts.length ? starts[hi + 1] : (durMs > a ? durMs : a + 5000);
        if (hi + 1 >= starts.length && b - a > 15000) b = a + 8000;
        return new long[]{a, Math.max(b, a + MIN_LEN)};
    }

    static String time(long ms) {
        if (ms < 0) return "–";
        long t = ms / 100;
        return (t / 600) + ":" + String.format(java.util.Locale.US, "%02d", (t / 10) % 60) + "." + (t % 10);
    }
}
