package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.12 vc49 worker "rc" (task 9): pure Recap logic (no android.*), unit-tested on the VM (qa149/rc).
 *  - streak gate: Recap Tahunan only from the Nyala Lilin flame (>= 7 days current Runtutan); owner preview unchanged.
 *  - "Jam dengarmu": pagi / siang / sore / malam split + busiest hour.
 *  - page order of the 10-page story.
 */
public final class Nv149RcPure {
    private Nv149RcPure() {}

    /** Ladder: Sumbu Berasap 1, Kilau Percik 3, Nyala Lilin 7 (tier 3), Gelombang Api 28, Api Petir 50, Kristal Es 100, Mahkota Emas 300. */
    public static final int GATE_TIER = 3;
    public static final int GATE_DAYS = 7;

    /** mode = Nv137Recap.mode(): null / "season" / "preview". Preview (owner, outside season) stays as before (no gate). */
    public static boolean unlocked(String mode, int streakDays) {
        if ("preview".equals(mode)) return true;
        if ("season".equals(mode)) return streakDays >= GATE_DAYS;
        return false;
    }

    // ------------------------------------------------------------------ Jam dengarmu
    /** 246 (Nova 10:23): 0 Pagi 00.00.01–06.00.00, 1 Siang 06.00.01–12.00.00,
     *  2 Sore 12.00.01–18.00.00, 3 Malam 18.00.01–24.00.00. */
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

    /** Whole percents that add up to exactly 100 (largest remainder); all 0 when there is no time. */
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

    /** index of the largest value (first on ties), -1 when all are 0. */
    public static int argMax(long[] v) {
        int b = -1; long bv = 0;
        if (v == null) return -1;
        for (int i = 0; i < v.length; i++) if (v[i] > bv) { bv = v[i]; b = i; }
        return b;
    }

    /** "21.00" (Indonesian) or "21:00". */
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

    // ------------------------------------------------------------------ pages
    public static final int P_INTRO = 2, P_MIN = 3, P_SONGS = 4, P_ARTISTS = 5, P_MONTH = 7, P_STREAK = 8, P_KAR = 9, P_SUMMARY = 10,
            P_FIRST = 11, P_HOURS = 12;

    /**
     * 1.12 order (10 pages with full data): Intro, Total menit, Lagu pertama & paling diulang, 5 Lagu, 5 Artis, Jam dengarmu,
     * Bulan, Runtutan, Karakter, Ringkasan. A page without data is skipped (never an empty page).
     */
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

    // ------------------------------------------------------------------ Recap music
    /**
     * Restore the previous playback on close only while the Recap music is still what plays
     * (our queue is still the service's queue, or the current song is one of the Recap songs).
     * If the user started something else meanwhile, leave it alone.
     */
    public static boolean shouldRestore(boolean ourQueueCurrent, String currentId, List<String> ourIds) {
        if (ourQueueCurrent) return true;
        return currentId != null && ourIds != null && ourIds.contains(currentId);
    }
}
