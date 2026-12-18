package com.novarion.app.nv;

/** NovarioN 1.23 r14 (worker J): pure logic for lock-screen lyrics translation + animation. */
public final class Nv165LockPure {
    private Nv165LockPure() {}

    public static final int ANIM_NONE = 0, ANIM_FADE = 1, ANIM_SLIDE = 2, ANIM_POP = 3, ANIM_KARAOKE = 4;
    public static final int ANIM_DEFAULT = ANIM_FADE;
    public static final int ANIM_COUNT = 5;

    /** Any stored value -> a valid animation id (default fade). */
    public static int anim(int v) { return v >= 0 && v < ANIM_COUNT ? v : ANIM_DEFAULT; }

    /** Index of the line active at pos (last start <= pos), or -1 before the first / no lines. */
    public static int currentIndex(long[] starts, long pos) {
        if (starts == null || starts.length == 0 || pos < starts[0]) return -1;
        int lo = 0, hi = starts.length - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (starts[mid] <= pos) lo = mid; else hi = mid - 1;
        }
        return lo;
    }

    /** Words of a line to highlight in karaoke mode at pos within [start,end). 0..words. */
    public static int karaokeWords(int words, long start, long end, long pos) {
        if (words <= 0) return 0;
        if (end <= start) return pos >= start ? words : 0;
        if (pos <= start) return 0;
        if (pos >= end) return words;
        long n = (pos - start) * (long) words / (end - start);
        if (n < 0) n = 0;
        if (n > words) n = words;
        return (int) n;
    }

    /** Translation pill visible only when the toggle is on and there is text for this line. */
    public static boolean showPill(boolean on, String text) {
        return on && text != null && text.trim().length() > 0;
    }

    /** Same line text as before -> no entrance animation replay. */
    public static boolean lineChanged(String prevKey, String key) {
        if (key == null) return prevKey != null;
        return !key.equals(prevKey);
    }
}
