package com.novarion.app.nv;

/**
 * NovarioN 1.08 vc45 (worker di): pure logic of the Dynamic Island presets (no android.*, VM-tested in qa145/di).
 * Presets (exactly 5, Nova 2026-12-10 20:32): Runtutan, Yin-Yang, Meleleh, Dinamis, Neon.
 * 1.23 vc23 (C22, Nova 2026-12-11 23:55): "Meleleh" REPLACED by the water theme "Ombak" (same slot / theme id 2);
 * a stored "meleleh" (old pref, restored backup) always resolves to Ombak.
 * Runtutan = sub-themes per flame: Tingkat 3 Nyala Lilin, 4 Gelombang Api, 5 Api Petir, 7 Mahkota Emas.
 * 257 (Nova 2026-12-16 16:39): the Tingkat 6 Kristal Es and Tingkat 8 White Holes DI PRESETS are DELETED
 * (the Runtutan ladder / White Holes achievement itself is untouched). A stored sub 6/8 migrates on read to the
 * highest remaining unlocked sub-theme, or to Dinamis when none is unlocked (Nv145Di.migrateRemoved).
 * A flame sub-theme unlocks once the streak has EVER reached that flame and stays unlocked after a break (highest flame
 * ever reached is stored); guests: everything in Runtutan locked.
 */
final class Nv145DiPure {
    private Nv145DiPure() {}

    static final String RUNTUTAN = "runtutan", YINYANG = "yinyang", OMBAK = "ombak", DINAMIS = "dinamis", NEON = "neon";
    /** 1.23: old id of the replaced preset (only read for the migration / normalisation, never offered). */
    static final String OLD_MELELEH = "meleleh";
    static final String[] PRESETS = {RUNTUTAN, YINYANG, OMBAK, DINAMIS, NEON};
    static final String DEFAULT_PRESET = DINAMIS;   // 1.23 r2 task 20 (Nova): Dinamis is the default (was Yin-Yang); existing users once via Nv153Di.migrate

    /** Theme ids used by the art. 13/14/15/17 = Runtutan Tingkat 3/4/5/7 (257: 16/18 deleted, never produced). */
    static final int TH_YINYANG = 1, TH_OMBAK = 2, TH_DINAMIS = 3, TH_NEON = 4;   // 1.23: id 2 was Meleleh
    static final int SUB_MIN = 3, SUB_MAX = 7;
    /** 257: Runtutan sub-themes still offered as DI presets (6 Kristal Es / 8 White Holes deleted; gap at 6 is intentional,
     *  the Tingkat numbers of the remaining tiers do not change). */
    static final int[] SUBS = {3, 4, 5, 7};

    /** Flame thresholds (days): index 0 none, 1 Sumbu Berasap .. 7 Mahkota Emas (same as Nv134.DAYS). */
    static final int[] DAYS = {0, 1, 3, 7, 28, 50, 100, 300};

    static int tierOf(int days) {
        int k = 0;
        for (int i = 0; i < DAYS.length; i++) if (days >= DAYS[i]) k = i;
        return k;
    }

    /** Longest run of consecutive epoch days in a sorted (ascending) array; duplicates tolerated. */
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

    /** New stored "highest flame ever" (0..7). Never goes down; guests don't change it (their streak is not counted). */
    static int newHigh(int stored, int curDays, int bestRunDays, boolean guest) {
        int s = Math.max(0, Math.min(7, stored));
        if (guest) return s;
        return Math.max(s, Math.max(tierOf(Math.max(0, curDays)), tierOf(Math.max(0, bestRunDays))));
    }

    /** 257: sub-themes whose DI preset was deleted (stored prefs / restored backups may still carry them). */
    static boolean removedSub(int sub) { return sub == 6 || sub == 8; }

    static boolean offeredSub(int sub) { for (int s : SUBS) if (s == sub) return true; return false; }

    /** wh kept in the signature for callers; White Holes ownership no longer unlocks any DI preset (257). */
    static boolean subUnlocked(int sub, int hi, boolean wh, boolean guest) {
        if (guest || !offeredSub(sub)) return false;
        return hi >= sub;
    }

    /** Highest unlocked Runtutan sub-theme still offered, 0 = none. */
    static int bestSub(int hi, boolean wh, boolean guest) {
        for (int i = SUBS.length - 1; i >= 0; i--) if (subUnlocked(SUBS[i], hi, wh, guest)) return SUBS[i];
        return 0;
    }

    /** 257 migration target for a stored sub: a deleted sub (6/8) moves to the highest remaining unlocked
     *  sub-theme (0 = none unlocked, caller falls back to Dinamis); any other stored value is kept as-is. */
    static int migrateSub(int sub, int hi, boolean wh, boolean guest) {
        return removedSub(sub) ? bestSub(hi, wh, guest) : sub;
    }

    static boolean anySub(int hi, boolean wh, boolean guest) { return bestSub(hi, wh, guest) > 0; }

    static String normPreset(String p) {
        if (OLD_MELELEH.equals(p)) return OMBAK;   // 1.23 C22: Meleleh users move to Ombak
        if (p != null) for (String s : PRESETS) if (s.equals(p)) return s;
        return DEFAULT_PRESET;
    }

    /** Sub-theme actually used for Runtutan: the chosen one if unlocked, else the highest unlocked, else 0. */
    static int effectiveSub(int sub, int hi, boolean wh, boolean guest) {
        if (subUnlocked(sub, hi, wh, guest)) return sub;
        return bestSub(hi, wh, guest);
    }

    /** Theme id for the art. A Runtutan choice that is (no longer) usable falls back to Yin-Yang. */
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

    static boolean isRuntutan(int theme) { return offeredSub(theme - 10); }   // 257: th16/th18 no longer Runtutan looks

    /** Days needed for an offered flame sub-theme, -1 otherwise (incl. the deleted Tingkat 6/8 presets). */
    static int daysFor(int sub) { return offeredSub(sub) ? DAYS[sub] : -1; }

    static int clampPct(int p) { return Math.max(0, Math.min(100, p)); }

    /** Corner radius for "Kelengkungan sudut" pct (0..100) between minR and maxR. */
    static float radius(int pct, float minR, float maxR) {
        float f = clampPct(pct) / 100f;
        return minR + (maxR - minR) * f;
    }

    /** Frame delay for animations: ~30 fps while visible + playing, slow breathing when paused, none when hidden. */
    static long frameDelay(boolean visible, boolean playing, boolean expanded) {
        if (!visible) return -1;
        if (playing || expanded) return 33;
        return 100;
    }

    /** Lyric pair for position ms: {current line, next line} from sorted start times; null entries = none. */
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
