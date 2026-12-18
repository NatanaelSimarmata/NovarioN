package com.novarion.app.nv;

/**
 * NovarioN 1.23 (C23–C27) worker vt: beats / energy for the built-in templates from the project's mixed audio, using
 * the Smart AutoMix track analysis (Nv149MixPure.Feat / Track / analyse — read-only reuse). Each part's slice of the
 * mix is analysed on its own (songs may have different tempi); parts too short for a tempo (< ~5.3 s) get the
 * 120 BPM fallback grid. Energy: 2 Hz curve per part, 0..1.
 */
final class Nv152VtBeat {
    long[] beats = new long[0];
    float[] bpm;            // per part (0 = fallback)
    long[] ps;              // part switch starts (video ms)
    byte[][] energy;        // per part, 2 Hz, Nv149MixPure scale (+60 dB * 4)
    long[] eOrigin;         // per part: video ms of energy[0]
    boolean real;           // at least one part had a detected tempo
    Nv158VizPure.Spec spec; // r7-viz item 20: real spectrum of the whole mix (only when requested)

    /** Analyses pcm (whole video mix). outs = parts' lengths in the video, total = video length. */
    static Nv152VtBeat analyse(Nv121Audio.Pcm pcm, long[] outs, long xf, long total, java.util.concurrent.atomic.AtomicBoolean cancel) {
        return analyse(pcm, outs, xf, total, cancel, false);
    }

    /** r7-viz: wantSpec also precomputes the real spectrum (Visualizer) from the same mixed PCM. */
    static Nv152VtBeat analyse(Nv121Audio.Pcm pcm, long[] outs, long xf, long total, java.util.concurrent.atomic.AtomicBoolean cancel, boolean wantSpec) {
        Nv152VtBeat r = new Nv152VtBeat();
        int n = outs == null ? 0 : outs.length;
        long[][] w = Nv152VtPure.windows(outs, xf, total);
        r.ps = w[0];
        r.bpm = new float[n];
        r.energy = new byte[n][];
        r.eOrigin = new long[n];
        long[][] grids = new long[n][];
        for (int i = 0; i < n; i++) {
            long a = Nv152VtPure.offset(outs, xf, i), b = Math.min(total, a + outs[i]);
            long ws = w[0][i], we = w[1][i];
            Nv149MixPure.Result res = null;
            try { if (pcm != null && pcm.data != null && (cancel == null || !cancel.get())) res = slice(pcm, a, b); } catch (Throwable ignored) {}
            if (res != null && res.periodMs > 0) {
                grids[i] = Nv152VtPure.grid(res.beat0Ms, res.periodMs, a, ws, we);
                r.bpm[i] = res.bpm; r.real = true;
            } else grids[i] = Nv152VtPure.grid(0, 500, ws, ws, we);
            if (res != null) { r.energy[i] = res.energy; r.eOrigin[i] = a; }
        }
        r.beats = Nv152VtPure.concat(grids);
        // r7-viz item 20: spectrum of the WHOLE mix (parts + crossfades as heard), precomputed once here
        // so preview and export read identical values per video ms
        if (wantSpec && pcm != null && pcm.data != null && (cancel == null || !cancel.get())) {
            try { r.spec = Nv158VizPure.analyse(pcm.data, pcm.ch, pcm.rate, total, cancel); } catch (Throwable ignored) {}
        }
        return r;
    }

    static Nv149MixPure.Result slice(Nv121Audio.Pcm p, long fromMs, long toMs) {
        int ch = Math.max(1, p.ch), rate = p.rate;
        if (rate <= 0) return null;
        int f0 = (int) Math.max(0, fromMs * rate / 1000), f1 = (int) Math.min(p.data.length / ch, toMs * rate / 1000);
        if (f1 - f0 < rate * 2) return null;
        long dur = (f1 - f0) * 1000L / rate;
        final Nv149MixPure.Track t = new Nv149MixPure.Track("vt", dur);
        Nv149MixPure.Feat f = new Nv149MixPure.Feat(rate);
        final int[] slot = {0};
        Nv149MixPure.Sink sink = new Nv149MixPure.Sink() { public void slot(float all, float low, float vm, float vs) { t.put(slot[0]++, all, low, vm, vs); } };
        short[] d = p.data;
        for (int i = f0; i < f1; i++) {
            float l = d[i * ch] / 32768f, r = ch > 1 ? d[i * ch + 1] / 32768f : l;
            f.add((l + r) * 0.5f, (l - r) * 0.5f, sink);
        }
        return Nv149MixPure.analyse(t, dur);
    }

    /** r7-viz: interpolated spectrum at t into out/meta; false = no spectrum (synthetic fallback). */
    boolean specAt(long t, float[] out, float[] meta) { return Nv158VizPure.specInto(spec, t, out, meta); }

    /** Energy 0..1 at video ms t (0 when unknown). */
    float energyAt(long t) {
        if (ps == null || energy == null) return 0;
        int k = Nv152VtPure.partAt(ps, t);
        if (k < 0 || k >= energy.length || energy[k] == null || energy[k].length == 0) return 0;
        byte[] e = energy[k];
        float x = (t - eOrigin[k]) / 500f;
        int i = (int) Math.floor(x);
        float fr = x - i;
        int a = e[Math.max(0, Math.min(e.length - 1, i))] & 255, b = e[Math.max(0, Math.min(e.length - 1, i + 1))] & 255;
        float v = (a + (b - a) * fr) / 240f;
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    float bpmAt(long t) {
        if (ps == null || bpm == null) return 0;
        int k = Nv152VtPure.partAt(ps, t);
        return k >= 0 && k < bpm.length ? bpm[k] : 0;
    }
}
