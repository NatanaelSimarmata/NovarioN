package com.novarion.app.nv;


final class Nv145DiPure {
    private Nv145DiPure() {}

    static final String RUNTUTAN = "runtutan", YINYANG = "yinyang", OMBAK = "ombak", DINAMIS = "dinamis", NEON = "neon";

    static final String OLD_MELELEH = "meleleh";
    static final String[] PRESETS = {RUNTUTAN, YINYANG, OMBAK, DINAMIS, NEON};
    static final String DEFAULT_PRESET = DINAMIS;


    static final int TH_YINYANG = 1, TH_OMBAK = 2, TH_DINAMIS = 3, TH_NEON = 4;
    static final int SUB_MIN = 3, SUB_MAX = 7;


    static final int[] SUBS = {3, 4, 5, 7};


    static final int[] DAYS = {0, 1, 3, 7, 28, 50, 100, 300};

    static int tierOf(int days) {
        int k = 0;
        for (int i = 0; i < DAYS.length; i++) if (days >= DAYS[i]) k = i;
        return k;
    }


    static int longestRun(long[] d) {
        if (d == null || d.length == 0) return 0;
        int best = 1, run = 1;
        for (int i = 1; i < d.length; i++) {
            if (d[i] == d[i - 1]) continue;
            run = d[i] == d[i - 1] + 1 ? run + 1 : 1;
            if (run > best) best = run;
        }
        return best;
    }


    static int newHigh(int stored, int curDays, int bestRunDays, boolean guest) {
        int s = Math.max(0, Math.min(7, stored));
        if (guest) return s;
        return Math.max(s, Math.max(tierOf(Math.max(0, curDays)), tierOf(Math.max(0, bestRunDays))));
    }


    static boolean removedSub(int sub) { return sub == 6 || sub == 8; }

    static boolean offeredSub(int sub) { for (int s : SUBS) if (s == sub) return true; return false; }


    static boolean subUnlocked(int sub, int hi, boolean wh, boolean guest) {
        if (guest || !offeredSub(sub)) return false;
        return hi >= sub;
    }


    static int bestSub(int hi, boolean wh, boolean guest) {
        for (int i = SUBS.length - 1; i >= 0; i--) if (subUnlocked(SUBS[i], hi, wh, guest)) return SUBS[i];
        return 0;
    }


    static int migrateSub(int sub, int hi, boolean wh, boolean guest) {
        return removedSub(sub) ? bestSub(hi, wh, guest) : sub;
    }

    static boolean anySub(int hi, boolean wh, boolean guest) { return bestSub(hi, wh, guest) > 0; }

    static String normPreset(String p) {
        if (OLD_MELELEH.equals(p)) return OMBAK;
        if (p != null) for (String s : PRESETS) if (s.equals(p)) return s;
        return DEFAULT_PRESET;
    }


    static int effectiveSub(int sub, int hi, boolean wh, boolean guest) {
        if (subUnlocked(sub, hi, wh, guest)) return sub;
        return bestSub(hi, wh, guest);
    }


    static int resolve(String preset, int sub, int hi, boolean wh, boolean guest) {
        String p = normPreset(preset);
        if (RUNTUTAN.equals(p)) {
            int s = effectiveSub(sub, hi, wh, guest);
            return s > 0 ? 10 + s : TH_YINYANG;
        }
        if (OMBAK.equals(p)) return TH_OMBAK;
        if (DINAMIS.equals(p)) return TH_DINAMIS;
        if (NEON.equals(p)) return TH_NEON;
        return TH_YINYANG;
    }

    static boolean isRuntutan(int theme) { return offeredSub(theme - 10); }


    static int daysFor(int sub) { return offeredSub(sub) ? DAYS[sub] : -1; }

    static int clampPct(int p) { return Math.max(0, Math.min(100, p)); }


    static float radius(int pct, float minR, float maxR) {
        float f = clampPct(pct) / 100f;
        return minR + (maxR - minR) * f;
    }


    static long frameDelay(boolean visible, boolean playing, boolean expanded) {
        if (!visible) return -1;
        if (playing || expanded) return 33;
        return 100;
    }


    static String[] lyricPair(long[] starts, String[] texts, long ms) {
        if (starts == null || texts == null || starts.length == 0) return new String[]{null, null};
        int k = -1;
        for (int i = 0; i < starts.length; i++) { if (starts[i] <= ms) k = i; else break; }
        if (k < 0) return new String[]{null, nonEmpty(texts, 0)};
        String a = texts[k];
        if (a != null && a.trim().length() == 0) a = null;
        return new String[]{a, nonEmpty(texts, k + 1)};
    }

    static String nonEmpty(String[] t, int from) {
        for (int i = from; i < t.length && i < from + 3; i++) if (t[i] != null && t[i].trim().length() > 0) return t[i];
        return null;
    }
}
