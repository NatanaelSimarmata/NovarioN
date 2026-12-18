package com.novarion.app.nv;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * NovarioN 1.23 vc23 (worker set) — pure logic (no Android), unit-tested in qa152/set/.
 *
 * (C2) Settings sub-page spacing: one "window" per settings screen pass (opened at the screen's top spacer, closed at its
 *      bottom spacer). Inside the window the first group that is really drawn gets no extra top space, every later group
 *      gets exactly GAP dp. Outside a window (partial recomposition, other screens such as You) the decision of the last
 *      full pass is reused per group key; unknown keys get none (= unchanged behaviour).
 * (C16) Volume "∆! Max (Beta)": gain / knob label / chip selection.
 * (267) Volume mapping (Nova 2026-12-16 22:40): the display stays exactly as before (Bisu/30/60/100/125/150/175/200 %,
 *       Max), but the real output gain is higher — originally displayed 0/30/60/100/125/150/175/200 % -> real
 *       0/40/70/111/130.5/150/175/200 %, Max 500 %.
 * (287) Volume mapping raised (Nova 2026-12-17): lower anchors kept (0->0, 30->40, 60->70), then
 *       100->125, 125->150, 150->175, 180->200, 200->223 %; Max stays 500 %. See realPercent().
 * (C17/C18/C21) migration + lock values.
 */
public final class Nv152SetPure {
    private Nv152SetPure() {}

    /** Uniform gap between section cards (dp). The card header already has its own top padding. */
    public static final float GAP = 16f;

    // ------------------------------------------------------------------ (C2) window
    public static final class Window {
        boolean active;
        int drawn;
        final Map<String, Boolean> mem = new HashMap<String, Boolean>();

        public void begin() { active = true; drawn = 0; }
        public void end() { active = false; }
        public boolean active() { return active; }
        public int drawn() { return drawn; }

        /** A group is about to be drawn: true = add the GAP above it. */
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

        /** A section drawn outside Material3SettingsGroup-via-Nv109 (Alarm): gap height before it, counts as drawn. */
        public float section(String key, boolean visible) {
            if (!visible) return 0f;
            return group(key) ? GAP : 0f;
        }
    }

    // ------------------------------------------------------------------ (C16) volume
    /** Max (Beta) = 500 % total gain. The slider/knob/presets stay limited to 200 % (vol 100 + boost 100). */
    public static final float MAX_GAIN = 5.0f;

    /**
     * (267, raised by 287) Real output percent for a displayed percent. Display/labels are NOT changed anywhere:
     * NvSound.vol, NvSound.boost and NvSound.percent() keep their old values, only the gain handed to
     * NvSound$Proc is mapped.
     *
     * Anchors (displayed -> real): 0->0 (Bisu), 30->40, 60->70 (kept from 267), then Nova 2026-12-17:
     * 100->125, 125->150, 150->175, 180->200, 200->223. (Preset 175 is not an anchor: it interpolates to
     * ~195.37.) Between anchors the OFFSET (real - displayed: 0, +10, +10, +25, +25, +25, +20, +23 at
     * 0/30/60/100/125/150/180/200) is interpolated with smoothstep s(t) = t*t*(3-2t), so the curve is
     * C1-smooth (slope 1 at every anchor, no kink when the slider/knob crosses a preset value) and strictly
     * monotone: real slope per segment stays within [0.75, 1.5625] (steepest rise 60->100, offset +10->+25;
     * only fall 150->180, offset +25->+20, min slope 1 - 5*1.5/30 = 0.75). Real >= displayed everywhere.
     * Above 200 % (unreachable from vol/boost, both capped at 100) the last offset +23 is held so the curve
     * never drops back; gainFor()/gain() additionally cap at MAX_GAIN, and Max (500 %) is handled separately.
     * The soft limiter in NvSound$Proc (knee 0.89, tanh) is unchanged and guards every real gain above 100 %
     * (now including displayed 90 % -> real ~112.66 %); bit-perfect bypass returns the buffer untouched
     * before gain is ever read, so it is unaffected.
     */
    public static float realPercent(float displayed) {
        if (!(displayed > 0f)) return 0f;              // Bisu (and NaN/negative can never raise the volume)
        if (displayed >= 200f) return displayed + 23f; // 200->223; hold offset above (unreachable via vol/boost)
        final float[] x = {0f, 30f, 60f, 100f, 125f, 150f, 180f, 200f};
        final float[] o = {0f, 10f, 10f, 25f, 25f, 25f, 20f, 23f}; // offset real-displayed at each anchor
        for (int i = 0; i < x.length - 1; i++) {
            if (displayed <= x[i + 1]) {
                float t = (displayed - x[i]) / (x[i + 1] - x[i]);
                float s = t * t * (3f - 2f * t);
                return displayed + o[i] + (o[i + 1] - o[i]) * s;
            }
        }
        return displayed + 23f;
    }

    /**
     * Real gain for the displayed vol/boost pair (both 0..100; displayed percent = vol * (100 + boost) / 100, exact
     * for every preset). This is the single mapping point: preset chips, slider, knob, AI volume command and load()
     * all end in Nv152Set.applyGain(), which recomputes from vol/boost, so repeated calls can never double-map.
     */
    public static float gainFor(int vol, int boost, boolean max) {
        if (max) return MAX_GAIN;
        float displayed = vol * (100 + boost) / 100f;
        if (!(displayed > 0f)) return 0f;
        // (287) cap at Max: displayed 200 % -> 2.23, so the cap only bites on out-of-range vol/boost.
        return Math.min(realPercent(displayed) / 100f, MAX_GAIN);
    }

    /** NvSound.gain after its own computation (vol/100 * (1 + boost/100) = displayed percent / 100), mapped by (267/287). */
    public static float gain(float normal, boolean max) {
        if (max) return MAX_GAIN;
        if (!(normal > 0f)) return 0f;
        return Math.min(realPercent(normal * 100f) / 100f, MAX_GAIN);
    }

    /** Knob label: "[¿]" while Max is active, else the label NvSound already set ("Mute" / "NN%"). */
    public static String label(String normal, boolean max, String maxLabel) {
        return max ? maxLabel : normal;
    }

    /** Chip state while Max is active: none of the 8 presets is selected (the 200 % preset has the same vol/boost). */
    public static boolean chipSelected(boolean normalSel, boolean max) {
        return !max && normalSel;
    }

    // ------------------------------------------------------------------ (C17/C18) one-time defaults
    public static final String MIG_FLAG = "set152_mig1";
    public static final String HW = "audioTrackPlaybackParams";
    public static final String[] QUEUE = {"persistentQueue", "novarionAutoplayNoRepeat", "disableLoadMoreWhenRepeatAll",
            "shufflePlaylistFirst", "preventDuplicateTracksInQueue", "autoSkipNextOnError"};

    /** Values written once (fresh install and existing users alike); afterwards the user's choice is respected. */
    public static Map<String, Object> migration() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put(HW, Boolean.FALSE);
        for (String k : QUEUE) m.put(k, Boolean.TRUE);
        return m;
    }

    // ------------------------------------------------------------------ (C21) locks (every start, written only when different)
    public static final String[] LOCK_OFF = {"animatedArtwork", "spotifyCanvas", "hideVideoSongs"}; // 323
    public static final String[] LOCK_ON = {"videoModeEnabled3", "videoAutoFromSearch3"};

    /** cur = current value (null = not set). Returns the value to write, or null when nothing has to be written. */
    public static Boolean lockValue(Boolean cur, boolean want) {
        if (cur != null && cur.booleanValue() == want) return null;
        return Boolean.valueOf(want);
    }
}
