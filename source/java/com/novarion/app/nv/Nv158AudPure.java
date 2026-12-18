package com.novarion.app.nv;


final class Nv158AudPure {
    private Nv158AudPure() {}

    static final int DEF_STRENGTH = 60;
    static final int DEF_ENTRY_SEC = 15;
    static final int MIN_ENTRY_SEC = 1, MAX_ENTRY_SEC = 30;
    static final long MIN_DUR = 400, MAX_DUR = 6000;
    static final int C_LINEAR = 9;

    static final int SRC_NONE = -1, SRC_AI = 0, SRC_CENTRE = 1, SRC_EXTERNAL = 2, SRC_UNAVAIL = 3;

    static int clampStrength(int s) { return s < 0 ? 0 : s > 100 ? 100 : s; }
    static int clampEntrySec(int s) { return s < MIN_ENTRY_SEC ? DEF_ENTRY_SEC : s > MAX_ENTRY_SEC ? MAX_ENTRY_SEC : s; }


    static boolean stemUsable(int src) { return src == SRC_AI || src == SRC_CENTRE; }


    static final class Plan {
        long durMs = 800;
        int curve = C_LINEAR;
        float outGainDb, inGainDb;
        int beats;
        boolean tempoKnown, similar;
    }


    static Plan plan(int strength, boolean xfOn, long xfMs, float outDb, float inDb,
                     float outBpm, float outConf, float inBpm, float inConf, long outSegMs, long inSegMs) {
        Plan p = new Plan();
        int s = clampStrength(strength);
        long base = xfOn ? Math.max(500, Math.min(3000, xfMs)) : 800;
        boolean outOk = outBpm > 0 && outConf >= 0.08f, inOk = inBpm > 0 && inConf >= 0.08f;
        p.tempoKnown = outOk || inOk;
        p.similar = outOk && inOk && Nv149MixPure.similarTempo(outBpm, inBpm);

        double target = base + (s / 100.0) * (p.similar ? 5200 : p.tempoKnown ? 4000 : 3200);
        long cap = Math.min(MAX_DUR, Math.max(MIN_DUR, (long) (0.6 * Math.min(outSegMs, inSegMs))));
        long dur = Math.max(MIN_DUR, Math.min(cap, Math.round(target)));

        float bpm = outOk ? outBpm : inOk ? inBpm : 0;
        if (bpm > 0) {
            double period = 60000.0 / bpm;
            int beats = (int) Math.round(dur / period);
            if (beats >= 4) beats = Math.max(4, beats - (beats & 1));
            beats = Math.max(2, Math.min(16, beats));
            while (beats > 2 && beats * period > cap) beats -= beats > 4 ? 2 : 1;
            long snapped = Math.round(beats * period);
            if (snapped >= MIN_DUR && snapped <= cap) { dur = snapped; p.beats = beats; }
        }
        p.durMs = dur;

        if (outDb > -90f && inDb > -90f) {
            float half = (inDb - outDb) * 0.5f * (s / 100f);
            p.outGainDb = clampDb(half);
            p.inGainDb = clampDb(-half);
        }


        boolean bothLoud = outDb > -14f && inDb > -14f;
        p.curve = p.similar ? Nv149MixPure.C_SMOOTH : bothLoud ? Nv149MixPure.C_EQ : Nv149MixPure.C_SMOOTH;
        return p;
    }

    static float clampDb(float db) { return db < -6f ? -6f : db > 6f ? 6f : db; }
    static float dbGain(float db) { return (float) Math.pow(10, db / 20.0); }
    static float smooth(float u) { u = u < 0 ? 0 : u > 1 ? 1 : u; return u * u * (3 - 2 * u); }


    static float gainOut(Plan p, float u) {
        u = u < 0 ? 0 : u > 1 ? 1 : u;
        float g = p.curve == C_LINEAR ? 1 - u : Nv149MixPure.gains(Math.round(u * 1000), 1000, p.curve)[0];
        return g * dbGain(p.outGainDb * smooth(u));
    }


    static float gainIn(Plan p, float u) {
        u = u < 0 ? 0 : u > 1 ? 1 : u;
        float g = p.curve == C_LINEAR ? u : Nv149MixPure.gains(Math.round(u * 1000), 1000, p.curve)[1];
        return g * dbGain(p.inGainDb * (1 - smooth(u)));
    }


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


    static long entryMs(int userSec, long segOutMs) {
        if (segOutMs <= 0) return 0;
        long want = clampEntrySec(userSec) * 1000L;
        if (want + 1500 <= segOutMs) return want;
        long e = Math.round(segOutMs * 0.6);
        if (segOutMs > 1600) e = Math.min(e, segOutMs - 800);
        return Math.max(0, e);
    }


    static long fadeMs(long entryMs, long segOutMs) {
        long f = Math.max(600, Math.min(2000, segOutMs / 8));
        long room = segOutMs - entryMs;
        if (room > 0) f = Math.min(f, Math.max(400, room));
        return Math.max(1, f);
    }


    static float instGain(long tMs, long entryMs, long fadeMs) {
        if (tMs < entryMs) return 0f;
        if (fadeMs <= 0 || tMs >= entryMs + fadeMs) return 1f;
        return smooth((tMs - entryMs) / (float) fadeMs);
    }


    static short blendSample(int orig, int inst, float g) {
        if (g >= 1f) return (short) orig;
        float v = orig - (1 - g) * inst;
        return (short) Math.max(-32768, Math.min(32767, Math.round(v)));
    }
}
