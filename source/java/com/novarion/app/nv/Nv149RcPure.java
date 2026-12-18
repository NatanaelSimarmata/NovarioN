package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;


public final class Nv149RcPure {
    private Nv149RcPure() {}


    public static final int GATE_TIER = 3;
    public static final int GATE_DAYS = 7;


    public static boolean unlocked(String mode, int streakDays) {
        if ("preview".equals(mode)) return true;
        if ("season".equals(mode)) return streakDays >= GATE_DAYS;
        return false;
    }


    public static int partOf(int hour) {
        if (hour < 6) return 0;
        if (hour < 12) return 1;
        if (hour < 18) return 2;
        return 3;
    }

    public static final int[] PART_FROM = {0, 6, 12, 18};
    public static final int[] PART_TO = {6, 12, 18, 24};

    public static long[] parts(long[] hourMs) {
        long[] p = new long[4];
        if (hourMs == null) return p;
        for (int h = 0; h < 24 && h < hourMs.length; h++) p[partOf(h)] += Math.max(0, hourMs[h]);
        return p;
    }


    public static int[] percents(long[] v) {
        int n = v.length;
        int[] out = new int[n];
        long tot = 0;
        for (long x : v) tot += Math.max(0, x);
        if (tot <= 0) return out;
        double[] rem = new double[n];
        int sum = 0;
        for (int i = 0; i < n; i++) {
            double e = 100.0 * Math.max(0, v[i]) / tot;
            out[i] = (int) Math.floor(e);
            rem[i] = e - out[i];
            sum += out[i];
        }
        while (sum < 100) {
            int b = 0;
            for (int i = 1; i < n; i++) if (rem[i] > rem[b]) b = i;
            out[b]++; rem[b] = -1; sum++;
        }
        return out;
    }


    public static int argMax(long[] v) {
        int b = -1; long bv = 0;
        if (v == null) return -1;
        for (int i = 0; i < v.length; i++) if (v[i] > bv) { bv = v[i]; b = i; }
        return b;
    }


    public static String hourText(int h, boolean dot) {
        if (h < 0) return "–";
        String s = (h < 10 ? "0" : "") + h;
        return s + (dot ? ".00" : ":00");
    }

    public static String rangeText(int part, boolean dot) {
        String sep = dot ? "." : ":";
        String a = (PART_FROM[part] < 10 ? "0" : "") + PART_FROM[part] + sep + "00" + sep + "01";
        String b = (PART_TO[part] < 10 ? "0" : "") + PART_TO[part] + sep + "00" + sep + "00";
        return a + "\u2013" + b;
    }


    public static final int P_INTRO = 2, P_MIN = 3, P_SONGS = 4, P_ARTISTS = 5, P_MONTH = 7, P_STREAK = 8, P_KAR = 9, P_SUMMARY = 10,
            P_FIRST = 11, P_HOURS = 12;


    public static List<Integer> pages(boolean first, boolean songs, boolean artists, boolean hours, boolean month) {
        List<Integer> l = new ArrayList<Integer>();
        l.add(P_INTRO); l.add(P_MIN);
        if (first) l.add(P_FIRST);
        if (songs) l.add(P_SONGS);
        if (artists) l.add(P_ARTISTS);
        if (hours) l.add(P_HOURS);
        if (month) l.add(P_MONTH);
        l.add(P_STREAK); l.add(P_KAR); l.add(P_SUMMARY);
        return l;
    }


    public static boolean shouldRestore(boolean ourQueueCurrent, String currentId, List<String> ourIds) {
        if (ourQueueCurrent) return true;
        return currentId != null && ourIds != null && ourIds.contains(currentId);
    }
}
