package com.novarion.app.nv;

/**
 * NovarioN Truth Final r7 item 17 (worker aud): pure maths for the editor Audio panel additions, no Android
 * (unit-tested in qa158/aud).
 *  (a) "Smart Auto Mix": per-boundary transition plan between two song segments — duration (tempo-snapped to whole
 *      beats when the player's Smart AutoMix analysis, Nv149MixPure, knows the BPM), curve, and level-matching
 *      gains so a quiet segment and a loud segment meet in the middle instead of jumping.
 *  (b) "Nyanyian dulu, musik menyusul" (vocals first, music joins later): when the music enters (user second,
 *      proportionally clamped for short segments), how long it fades in, and the stem blend
 *      out = vocal + g * instrumental, vocal = original - instrumental (so g = 1 is the original song exactly).
 */
final class Nv158AudPure {
    private Nv158AudPure() {}

    static final int DEF_STRENGTH = 60;
    static final int DEF_ENTRY_SEC = 15;
    static final int MIN_ENTRY_SEC = 1, MAX_ENTRY_SEC = 30;
    static final long MIN_DUR = 400, MAX_DUR = 6000;
    static final int C_LINEAR = 9;   // the editor's plain 800 ms fade (Nv122.mix), kept exact when Smart is off
    // stem sources for vocals-first: only stems derived from THIS recording can be subtracted from it
    static final int SRC_NONE = -1, SRC_AI = 0, SRC_CENTRE = 1, SRC_EXTERNAL = 2, SRC_UNAVAIL = 3;

    static int clampStrength(int s) { return s < 0 ? 0 : s > 100 ? 100 : s; }
    static int clampEntrySec(int s) { return s < MIN_ENTRY_SEC ? DEF_ENTRY_SEC : s > MAX_ENTRY_SEC ? MAX_ENTRY_SEC : s; }

    /** A stem can drive vocals-first only if it was separated from the same recording (AI pack or centre removal).
     *  An official/synced instrumental from another upload cannot be subtracted — that would be faking it. */
    static boolean stemUsable(int src) { return src == SRC_AI || src == SRC_CENTRE; }

    // =================================================================== (a) Smart Auto Mix plan
    static final class Plan {
        long durMs = 800;          // transition length, centred on the segment switch point
        int curve = C_LINEAR;      // Nv149MixPure C_* or C_LINEAR
        float outGainDb, inGainDb; // level-match correction reached at the middle/end of the window
        int beats;                 // whole beats the duration was snapped to (0 = not tempo-snapped)
        boolean tempoKnown, similar;
    }

    /**
     * Plan one boundary. rmsDb = RMS level (dBFS, <= -90 = unknown/silent) of the outgoing tail / incoming head as
     * they will be heard (after Gaya suara). bpm/conf come from Nv149MixPure.analyse (conf >= 0.08 = trusted, the
     * same threshold the player's alignDelta uses). xfOn/xfMs = the existing Crossfade setting (the base length
     * Smart grows from; Smart works with Crossfade on or off). Segment lengths cap the window so a transition
     * never swallows a whole short segment.
     */
    static Plan plan(int strength, boolean xfOn, long xfMs, float outDb, float inDb,
                     float outBpm, float outConf, float inBpm, float inConf, long outSegMs, long inSegMs) {
        Plan p = new Plan();
        int s = clampStrength(strength);
        long base = xfOn ? Math.max(500, Math.min(3000, xfMs)) : 800;
        boolean outOk = outBpm > 0 && outConf >= 0.08f, inOk = inBpm > 0 && inConf >= 0.08f;
        p.tempoKnown = outOk || inOk;
        p.similar = outOk && inOk && Nv149MixPure.similarTempo(outBpm, inBpm);
        // longer, smoother blend the stronger Smart is; tempo-matched songs can blend longest
        double target = base + (s / 100.0) * (p.similar ? 5200 : p.tempoKnown ? 4000 : 3200);
        long cap = Math.min(MAX_DUR, Math.max(MIN_DUR, (long) (0.6 * Math.min(outSegMs, inSegMs))));
        long dur = Math.max(MIN_DUR, Math.min(cap, Math.round(target)));
        // tempo-aware: snap to whole (preferably even) beats of the outgoing song, else the incoming one
        float bpm = outOk ? outBpm : inOk ? inBpm : 0;
        if (bpm > 0) {
            double period = 60000.0 / bpm;
            int beats = (int) Math.round(dur / period);
            if (beats >= 4) beats = Math.max(4, beats - (beats & 1));   // even beats land on the same beat of the bar
            beats = Math.max(2, Math.min(16, beats));
            while (beats > 2 && beats * period > cap) beats -= beats > 4 ? 2 : 1;
            long snapped = Math.round(beats * period);
            if (snapped >= MIN_DUR && snapped <= cap) { dur = snapped; p.beats = beats; }
        }
        p.durMs = dur;
        // level-aware: both sides move halfway (scaled by strength) towards each other's level, max +-6 dB
        if (outDb > -90f && inDb > -90f) {
            float half = (inDb - outDb) * 0.5f * (s / 100f);
            p.outGainDb = clampDb(half);
            p.inGainDb = clampDb(-half);
        }
        // curve: tempo-matched = smooth (equal-power smoothstep), both loud = equal-power, else smooth too when
        // the level jump is big (the gains above do the work, the curve must not add a dip or a bump)
        boolean bothLoud = outDb > -14f && inDb > -14f;
        p.curve = p.similar ? Nv149MixPure.C_SMOOTH : bothLoud ? Nv149MixPure.C_EQ : Nv149MixPure.C_SMOOTH;
        return p;
    }

    static float clampDb(float db) { return db < -6f ? -6f : db > 6f ? 6f : db; }
    static float dbGain(float db) { return (float) Math.pow(10, db / 20.0); }
    static float smooth(float u) { u = u < 0 ? 0 : u > 1 ? 1 : u; return u * u * (3 - 2 * u); }

    /** Outgoing gain at u (0 = window start, 1 = window end): curve fade-out x level ramp towards outGainDb. */
    static float gainOut(Plan p, float u) {
        u = u < 0 ? 0 : u > 1 ? 1 : u;
        float g = p.curve == C_LINEAR ? 1 - u : Nv149MixPure.gains(Math.round(u * 1000), 1000, p.curve)[0];
        return g * dbGain(p.outGainDb * smooth(u));
    }

    /** Incoming gain at u: curve fade-in x level ramp from inGainDb back to 0 dB. */
    static float gainIn(Plan p, float u) {
        u = u < 0 ? 0 : u > 1 ? 1 : u;
        float g = p.curve == C_LINEAR ? u : Nv149MixPure.gains(Math.round(u * 1000), 1000, p.curve)[1];
        return g * dbGain(p.inGainDb * (1 - smooth(u)));
    }

    /** RMS level in dBFS of interleaved stereo s16 frames [fromFrame, toFrame); -99 when empty/silent. */
    static float rmsDb(short[] s, int fromFrame, int toFrame) {
        if (s == null) return -99f;
        int a = Math.max(0, fromFrame), b = Math.min(s.length / 2, toFrame);
        if (b <= a) return -99f;
        double acc = 0;
        for (int i = a; i < b; i++) {
            double l = s[2 * i] / 32768.0, r = s[2 * i + 1] / 32768.0;
            acc += (l * l + r * r) * 0.5;
        }
        double ms = acc / (b - a);
        return ms <= 1e-12 ? -99f : (float) (10 * Math.log10(ms));
    }

    // =================================================================== (b) vocals first
    /**
     * Output ms (inside the segment as heard in the video) where the music starts entering. The user's second is
     * kept whenever at least ~1.5 s of full music still fits after it; a shorter segment gets the entry at 60% of
     * its length instead (proportional), always leaving a tail for the music to arrive in.
     */
    static long entryMs(int userSec, long segOutMs) {
        if (segOutMs <= 0) return 0;
        long want = clampEntrySec(userSec) * 1000L;
        if (want + 1500 <= segOutMs) return want;
        long e = Math.round(segOutMs * 0.6);
        if (segOutMs > 1600) e = Math.min(e, segOutMs - 800);
        return Math.max(0, e);
    }

    /** How long the music takes to come in fully (smooth, never a hard cut), finishing inside the segment. */
    static long fadeMs(long entryMs, long segOutMs) {
        long f = Math.max(600, Math.min(2000, segOutMs / 8));
        long room = segOutMs - entryMs;
        if (room > 0) f = Math.min(f, Math.max(400, room));
        return Math.max(1, f);
    }

    /** Instrumental gain at segment time tMs: 0 = singing alone, 1 = full song. Smoothstep, no click. */
    static float instGain(long tMs, long entryMs, long fadeMs) {
        if (tMs < entryMs) return 0f;
        if (fadeMs <= 0 || tMs >= entryMs + fadeMs) return 1f;
        return smooth((tMs - entryMs) / (float) fadeMs);
    }

    /** One sample: vocal (= orig - inst) + g * inst. g = 0 singing alone, g = 1 the original sample exactly. */
    static short blendSample(int orig, int inst, float g) {
        if (g >= 1f) return (short) orig;
        float v = orig - (1 - g) * inst;
        return (short) Math.max(-32768, Math.min(32767, Math.round(v)));
    }
}
