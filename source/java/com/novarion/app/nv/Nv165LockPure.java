package com.novarion.app.nv;


public final class Nv165LockPure {
    private Nv165LockPure() {}

    public static final int ANIM_NONE = 0, ANIM_FADE = 1, ANIM_SLIDE = 2, ANIM_POP = 3, ANIM_KARAOKE = 4;
    public static final int ANIM_DEFAULT = ANIM_FADE;
    public static final int ANIM_COUNT = 5;


    public static int anim(int v) { return v >= 0 && v < ANIM_COUNT ? v : ANIM_DEFAULT; }


    public static int currentIndex(long[] starts, long pos) {
        if (starts == null || starts.length == 0 || pos < starts[0]) return -1;
        int lo = 0, hi = starts.length - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (starts[mid] <= pos) lo = mid; else hi = mid - 1;
        }
        return lo;
    }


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


    public static boolean showPill(boolean on, String text) {
        return on && text != null && text.trim().length() > 0;
    }


    public static boolean lineChanged(String prevKey, String key) {
        if (key == null) return prevKey != null;
        return !key.equals(prevKey);
    }
}
