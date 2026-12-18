package com.novarion.app.nv;

import java.util.Locale;

/**
 * NovarioN 1.23 r6 #2 (worker lyr) — pure decisions for the "Pilih dari lirik" Lyrics source sheet. No android.*.
 * Row states mirror the original app's LyricsSources.RowState (IDLE / LOADING / WORD / LINE / PLAIN / NOT_FOUND).
 */
final class Nv157LyrPure {
    private Nv157LyrPure() {}

    static final String AUTO = "auto";
    static final int IDLE = 0, LOADING = 1, WORD = 2, LINE = 3, PLAIN = 4, NOT_FOUND = 5;

    /** State of one provider answer (raw text, null = nothing). */
    static int stateOf(String raw) {
        if (!Nv147LyPure.usable(raw)) return NOT_FOUND;
        if (!Nv147LyPure.timed(raw)) return PLAIN;
        return Nv149LyPure.wordTimed(raw) ? WORD : LINE;
    }

    /** Only synced answers can drive the line picker / template timing. */
    static boolean selectable(int state) { return state == WORD || state == LINE; }

    /** Dimmed like the player's sheet: nothing usable for the picker. */
    static boolean dimmed(int state) { return state == NOT_FOUND || state == PLAIN; }

    /** String resource name of the original sheet for a state (same texts as the player). */
    static String resName(int state) {
        switch (state) {
            case LOADING: return "novarion_lyrics_source_loading";
            case WORD: return "novarion_lyrics_source_word";
            case LINE: return "novarion_lyrics_source_line";
            case PLAIN: return "novarion_lyrics_source_plain";
            case NOT_FOUND: return "novarion_lyrics_source_not_found";
            default: return "novarion_lyrics_source_idle";
        }
    }

    static String normKey(String k) { return k == null || k.length() == 0 ? AUTO : k; }

    /** Text used to match the same lyric line between two sources. */
    static String norm(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        String x = s.toLowerCase(Locale.ROOT);
        for (int i = 0; i < x.length(); i++) { char ch = x.charAt(i); if (Character.isLetterOrDigit(ch)) b.append(ch); }
        return b.toString();
    }

    /** First / last line index inside [start, end) with the picker's rule (t < end, lineEnd > start, t >= start - 400). */
    static int[] range(long[] t, long start, long end) {
        int a = -1, b = -1;
        int n = t == null ? 0 : t.length;
        for (int i = 0; i < n; i++) {
            long le = i + 1 < n ? t[i + 1] : t[i] + 5000;
            if (t[i] < end && le > start && t[i] >= start - 400) { if (a < 0) a = i; b = i; }
        }
        return new int[]{a, b};
    }

    /** Index in the new lyrics of old line i: same text (same occurrence number), else nearest same text, else nearest time. */
    static int map(long[] oT, String[] oX, long[] nT, String[] nX, int i) {
        if (nT == null || nT.length == 0 || i < 0 || i >= oT.length) return -1;
        String key = norm(oX[i]);
        if (key.length() > 0) {
            int occ = 0;
            for (int k = 0; k < i; k++) if (norm(oX[k]).equals(key)) occ++;
            int seen = 0, nearest = -1; long bestD = Long.MAX_VALUE;
            for (int j = 0; j < nT.length; j++) {
                if (!norm(nX[j]).equals(key)) continue;
                long d = Math.abs(nT[j] - oT[i]);
                if (d < bestD) { bestD = d; nearest = j; }
                if (seen == occ && d <= 20000) return j;
                seen++;
            }
            if (nearest >= 0 && bestD <= 20000) return nearest;
        }
        int best = 0; long bd = Long.MAX_VALUE;
        for (int j = 0; j < nT.length; j++) { long d = Math.abs(nT[j] - oT[i]); if (d < bd) { bd = d; best = j; } }
        return best;
    }

    /**
     * New {start, end} (song ms) for the chosen moment after the lyrics source changed: the first / last chosen line are
     * found again in the new lyrics and the edges move with them. Nothing chosen inside lyrics → unchanged.
     */
    static long[] remap(long[] oT, String[] oX, long[] nT, String[] nX, long start, long end) {
        long[] keep = {start, end};
        if (oT == null || nT == null || oT.length == 0 || nT.length == 0 || end <= start) return keep;
        int[] r = range(oT, start, end);
        if (r[0] < 0) return keep;
        int ma = map(oT, oX, nT, nX, r[0]);
        int mb = map(oT, oX, nT, nX, r[1]);
        if (ma < 0 || mb < 0) return keep;
        if (mb < ma) mb = ma;
        long s = Math.max(0, start + (nT[ma] - oT[r[0]]));
        long e = end + (nT[mb] - oT[r[1]]);
        if (e <= s) e = s + (end - start);
        return new long[]{s, e};
    }
}
