package com.novarion.app.nv;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;


public final class Nv152SetPure {
    private Nv152SetPure() {}


    public static final float GAP = 16f;


    public static final class Window {
        boolean active;
        int drawn;
        final Map<String, Boolean> mem = new HashMap<String, Boolean>();

        public void begin() { active = true; drawn = 0; }
        public void end() { active = false; }
        public boolean active() { return active; }
        public int drawn() { return drawn; }


        public boolean group(String key) {
            if (!active) {
                Boolean b = key == null ? null : mem.get(key);
                return b != null && b.booleanValue();
            }
            boolean pad = drawn > 0;
            drawn++;
            if (key != null) {
                if (mem.size() > 256) mem.clear();
                mem.put(key, Boolean.valueOf(pad));
            }
            return pad;
        }


        public float section(String key, boolean visible) {
            if (!visible) return 0f;
            return group(key) ? GAP : 0f;
        }
    }


    public static final float MAX_GAIN = 5.0f;


    public static float realPercent(float displayed) {
        if (!(displayed > 0f)) return 0f;
        if (displayed >= 200f) return displayed + 23f;
        final float[] x = {0f, 30f, 60f, 100f, 125f, 150f, 180f, 200f};
        final float[] o = {0f, 10f, 10f, 25f, 25f, 25f, 20f, 23f};
        for (int i = 0; i < x.length - 1; i++) {
            if (displayed <= x[i + 1]) {
                float t = (displayed - x[i]) / (x[i + 1] - x[i]);
                float s = t * t * (3f - 2f * t);
                return displayed + o[i] + (o[i + 1] - o[i]) * s;
            }
        }
        return displayed + 23f;
    }


    public static float gainFor(int vol, int boost, boolean max) {
        if (max) return MAX_GAIN;
        float displayed = vol * (100 + boost) / 100f;
        if (!(displayed > 0f)) return 0f;

        return Math.min(realPercent(displayed) / 100f, MAX_GAIN);
    }


    public static float gain(float normal, boolean max) {
        if (max) return MAX_GAIN;
        if (!(normal > 0f)) return 0f;
        return Math.min(realPercent(normal * 100f) / 100f, MAX_GAIN);
    }


    public static String label(String normal, boolean max, String maxLabel) {
        return max ? maxLabel : normal;
    }


    public static boolean chipSelected(boolean normalSel, boolean max) {
        return !max && normalSel;
    }


    public static final String MIG_FLAG = "set152_mig1";
    public static final String HW = "audioTrackPlaybackParams";
    public static final String[] QUEUE = {"persistentQueue", "novarionAutoplayNoRepeat", "disableLoadMoreWhenRepeatAll",
            "shufflePlaylistFirst", "preventDuplicateTracksInQueue", "autoSkipNextOnError"};


    public static Map<String, Object> migration() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put(HW, Boolean.FALSE);
        for (String k : QUEUE) m.put(k, Boolean.TRUE);
        return m;
    }


    public static final String[] LOCK_OFF = {"animatedArtwork", "spotifyCanvas", "hideVideoSongs"};
    public static final String[] LOCK_ON = {"videoModeEnabled3", "videoAutoFromSearch3"};


    public static Boolean lockValue(Boolean cur, boolean want) {
        if (cur != null && cur.booleanValue() == want) return null;
        return Boolean.valueOf(want);
    }
}
