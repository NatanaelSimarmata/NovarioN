package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;


final class Nv151LyPure {
    private Nv151LyPure() {}


    static final int[] QANIMS = {Nv149DiPure.A_FADE, Nv149DiPure.A_POP, Nv149DiPure.A_SLIDE, Nv149DiPure.A_KARAOKE,
            Nv149DiPure.A_TYPE, Nv149DiPure.A_BIG, Nv149DiPure.A_BOX};

    static int indexOf(int a) {
        for (int i = 0; i < QANIMS.length; i++) if (QANIMS[i] == a) return i;
        return -1;
    }


    static int normQuick(int a) { return indexOf(a) >= 0 ? a : Nv149DiPure.A_FADE; }


    static float motionFactor(int motionMode, boolean efisien) {
        if (efisien || motionMode == 2) return 0f;
        if (motionMode == 1) return 0.35f;
        return 1f;
    }


    static float arcLeftAt(float cx, float cy, float ra, float y, float margin, float minLeft) {
        float dy = y - cy;
        if (Math.abs(dy) >= ra) return minLeft;
        float x = cx + (float) Math.sqrt(ra * (double) ra - dy * (double) dy);
        return Math.max(minLeft, x + margin);
    }


    static int areaWidth(float cx, float cy, float ra, float bottom, float right, float h, float margin, float minLeft, float minW) {
        float top = bottom - h;
        float l = arcLeftAt(cx, cy, ra, top, margin, minLeft);
        return Math.round(Math.max(minW, right - l));
    }


    static List<String> romanizeOn(String pref) {
        if (pref == null || pref.trim().isEmpty()) return null;
        List<String> out = new ArrayList<String>();
        for (String part : pref.split(",")) {
            String[] kv = part.split(":");
            if (kv.length == 2 && "true".equalsIgnoreCase(kv[1].trim())) out.add(kv[0].trim());
        }
        return out;
    }


    static String[] mapStored(List<String> entryTexts, String stored) {
        if (stored == null || stored.trim().isEmpty() || entryTexts == null) return null;
        String[] tl = stored.split("\n", -1);
        int nonBlank = 0;
        for (String s : entryTexts) if (s != null && !s.trim().isEmpty()) nonBlank++;
        if (nonBlank == 0 || tl.length < nonBlank) return null;
        String[] out = new String[entryTexts.size()];
        int k = 0;
        for (int i = 0; i < entryTexts.size(); i++) {
            String s = entryTexts.get(i);
            if (s != null && !s.trim().isEmpty()) {
                String tr = tl[k++].trim();
                out[i] = tr.isEmpty() ? null : tr;
            }
        }
        return out;
    }


    static long lyricTime(long pos, int offsetMs) { return Math.max(0L, pos + offsetMs); }


    static String key(String id, String text, String provider) {
        return (id == null ? "" : id) + '|' + (text == null ? 0 : text.length()) + '|' + (text == null ? 0 : text.hashCode()) + '|' + provider;
    }
}
