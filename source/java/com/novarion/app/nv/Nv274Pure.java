package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


final class Nv274Pure {
    private Nv274Pure() {}

    static final int MAX_RESULTS = 10;
    static final int DEBOUNCE_MS = 300;

    static final float CANCEL_DP = 48f;


    static boolean queryOk(String q) {
        return q != null && q.trim().length() > 0;
    }

    static String normQuery(String q) {
        return q == null ? "" : q.trim().replaceAll("\\s+", " ");
    }


    static boolean accept(int revision, int latest) {
        return revision == latest && revision > 0;
    }


    static List<String> dedupIds(List<String> ids) {
        List<String> out = new ArrayList<String>();
        if (ids == null) return out;
        Set<String> seen = new HashSet<String>();
        for (String id : ids) {
            if (id == null || id.trim().length() == 0) continue;
            if (!seen.add(id)) continue;
            out.add(id);
            if (out.size() >= MAX_RESULTS) break;
        }
        return out;
    }


    static boolean seeAllVisible(String q) { return queryOk(q); }


    static final int ANIM_OFF = 0, ANIM_REDUCED = 1, ANIM_FULL = 2;


    static int animTier(int glassAmt, int motion, boolean systemOff) {
        if (systemOff) return ANIM_OFF;
        if (glassAmt == 2) return ANIM_OFF;
        if (motion == 2) return ANIM_OFF;
        if (motion == 1) return ANIM_REDUCED;
        return ANIM_FULL;
    }


    static long enterMs(int tier, int glassAmt) {
        if (tier == ANIM_OFF) return 0L;
        if (tier == ANIM_REDUCED) return 160L;
        return glassAmt == 0 ? 290L : 250L;
    }


    static long exitMs(int tier) {
        if (tier == ANIM_OFF) return 0L;
        return tier == ANIM_REDUCED ? 140L : 190L;
    }


    static float enterScale(int tier, int glassAmt) {
        if (tier == ANIM_OFF) return 1f;


        if (tier == ANIM_REDUCED) return 0.985f;
        return glassAmt == 0 ? 0.90f : 0.93f;
    }


    static float exitScale(int tier) {
        if (tier == ANIM_OFF) return 1f;
        return tier == ANIM_REDUCED ? 0.99f : 0.94f;
    }


    static long rowDelayMs(int tier, int index) {
        if (tier == ANIM_OFF || index <= 0) return 0L;
        long step = tier == ANIM_REDUCED ? 18L : 32L;
        long cap = tier == ANIM_REDUCED ? 90L : 160L;
        return Math.min(cap, step * index);
    }


    static long rowMs(int tier) {
        if (tier == ANIM_OFF) return 0L;
        return tier == ANIM_REDUCED ? 150L : 210L;
    }


    static float fraction(float x, float width) {
        if (width <= 0f || Float.isNaN(x)) return 0f;
        float f = x / width;
        return f < 0f ? 0f : f > 1f ? 1f : f;
    }


    static long seekMs(float frac, long durationMs) {
        if (durationMs <= 0) return -1L;
        float f = frac < 0f ? 0f : frac > 1f ? 1f : frac;
        return Math.round(f * (double) durationMs);
    }


    static boolean cancelled(float dyDp) {
        return Math.abs(dyDp) > CANCEL_DP;
    }


    static boolean shouldSeek(boolean wasCancelled, long targetMs) {
        return !wasCancelled && targetMs >= 0;
    }


    static String fmt(long ms) {
        long s = ms <= 0 ? 0 : ms / 1000L;
        long h = s / 3600L, m = (s % 3600L) / 60L, sec = s % 60L;
        if (h > 0) return h + ":" + pad(m) + ":" + pad(sec);
        return m + ":" + pad(sec);
    }

    private static String pad(long v) { return v < 10 ? "0" + v : String.valueOf(v); }


    static String playingFrom(String queueTitle, String albumTitle) {
        String q = clean(queueTitle);
        if (q != null) return q;
        return clean(albumTitle);
    }

    static String clean(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.length() == 0) return null;
        return t.length() > 80 ? t.substring(0, 80).trim() : t;
    }


    static boolean autoplay(Boolean stored) {
        return stored == null || stored.booleanValue();
    }
}
