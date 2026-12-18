package com.novarion.app.nv;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.ConcurrentHashMap;

/**
 * NovarioN 1.12 vc49 task 13 (worker mix): Smart AutoMix analysis tap. Called from Nv119Fx (the app's own audio processor,
 * already in every player's chain) on the player's playback thread — READ ONLY (absolute gets, buffer position untouched),
 * only while Smart AutoMix is on. Features go into a per-thread state; the main-thread tick (Nv149Mix) tells each state
 * which song it belongs to and where slot 0 sits in the song (exact after a crossfade swap, else estimated with the learned
 * decode-ahead latency).
 */
final class Nv149MixTap {
    private Nv149MixTap() {}

    static volatile boolean on;

    static final int PEND = 3000;   // 60 s of slots kept until the mapping is known

    static final class St implements Nv149MixPure.Sink {
        final Thread th;
        Nv149MixPure.Feat feat;
        int rate, ch, enc, stride = 1;   // 1.20 task 242: Automix performance stride
        volatile long framesSinceFlush;     // input frames since the last flush
        volatile int slotsSinceFlush;       // feature slots since the last flush
        volatile int flushGen;
        volatile long createdAt = System.currentTimeMillis();
        volatile long flushAt = createdAt;   // wall time of the last flush (anchor check)
        // mapping: media slot = slot index since flush + offset, for track (set on the main thread)
        volatile Nv149MixPure.Track track;
        volatile int offset;
        volatile int mapGen = -1;           // flushGen the mapping belongs to
        volatile boolean anchored;
        final float[] pa = new float[PEND], pl = new float[PEND], pm = new float[PEND], ps = new float[PEND];
        volatile int lastSlotMedia = -1;
        // 259 model pack capture: mono 22050 Hz s16 of the stream since flush (cap 150 s
        // = 6.6 MB), only while Tinggi/Ultra + downloaded model + AutoMix on. The Beat
        // This! analysis runs on this in the :nvai process; without a model nothing is
        // captured and the tap behaves exactly as before.
        static final int CAP_MAX = 150 * 22050;
        short[] cap;
        volatile int capN;
        volatile long capStartFrame = -1;   // input frames since flush at capture sample 0
        double capStep, capNext;
        float capPrev;
        long capFrameIdx;
        St(Thread t) { th = t; }

        synchronized void capReset() {
            capN = 0; capStartFrame = -1; capNext = 0; capFrameIdx = 0; capPrev = 0;
        }

        /** Playback thread: one mono input frame (full scale +-1) at this.rate. */
        void capAdd(float mono, long frameSinceFlush) {
            if (capN >= CAP_MAX) return;
            if (capStartFrame < 0) {
                capStartFrame = frameSinceFlush;
                capStep = rate / 22050.0;
                capNext = 0; capFrameIdx = 0; capPrev = mono;
                if (cap == null) cap = new short[22050 * 30];
            }
            while (capNext <= capFrameIdx && capN < CAP_MAX) {
                double frac = capNext - Math.floor(capNext);
                float v = (float) (capPrev * (1 - frac) + mono * frac);
                if (capN >= cap.length) {
                    short[] bigger = new short[Math.min(CAP_MAX, cap.length * 2)];
                    System.arraycopy(cap, 0, bigger, 0, capN);
                    cap = bigger;
                }
                cap[capN++] = (short) Math.max(-32768, Math.min(32767, Math.round(v * 32767f)));
                capNext += capStep;
            }
            capPrev = mono;
            capFrameIdx++;
        }

        synchronized short[] capSnapshot() {
            if (cap == null || capN == 0) return null;
            short[] o = new short[capN];
            System.arraycopy(cap, 0, o, 0, capN);
            return o;
        }

        @Override public void slot(float all, float low, float vm, float vs) {
            int i = slotsSinceFlush;
            Nv149MixPure.Track t = track;
            if (t != null && mapGen == flushGen) {
                int m = i + offset;
                t.put(m, all, low, vm, vs);
                lastSlotMedia = m;
            } else if (i < PEND) { pa[i] = all; pl[i] = low; pm[i] = vm; ps[i] = vs; }
            slotsSinceFlush = i + 1;
        }

        /** Main thread: map this stream to track with media slot = since-flush slot + off; replays the pending slots. */
        synchronized void map(Nv149MixPure.Track t, int off, boolean anch) {
            track = t; offset = off; anchored = anch;
            int n = Math.min(slotsSinceFlush, PEND);
            if (mapGen != flushGen) for (int i = 0; i < n; i++) t.put(i + off, pa[i], pl[i], pm[i], ps[i]);
            mapGen = flushGen;
        }
    }

    static final ConcurrentHashMap<Thread, St> ST = new ConcurrentHashMap<Thread, St>();

    /** enc 2 = 16-bit PCM, 4 = float PCM. */
    static void tap(ByteBuffer in, int enc, int ch, int rate) {
        if (!on || ch <= 0 || rate <= 0 || (enc != 2 && enc != 4)) return;
        Thread th = Thread.currentThread();
        St s = ST.get(th);
        if (s == null) { s = new St(th); ST.put(th, s); }
        int stride = 1;
        try { stride = Nv242Audio.mixPerfStride(); } catch (Throwable ignored) {}
        if (s.feat == null || s.rate != rate || s.stride != stride) {
            // Feat at rate/stride keeps slot timing exact while analysing fewer frames
            s.feat = new Nv149MixPure.Feat(Math.max(4000, rate / stride));
            s.rate = rate; s.stride = stride;
        }
        s.ch = ch; s.enc = enc;
        int pos = in.position(), lim = in.limit();
        int bps = enc == 2 ? 2 : 4, frame = bps * ch;
        ByteOrder o = in.order();
        in.order(ByteOrder.nativeOrder());
        long n = 0;
        boolean capture = stride == 1 && s.capN < St.CAP_MAX && Nv259Beat.captureWanted();
        try {
            for (int p = pos; p + frame <= lim; p += frame * stride) {
                float l = enc == 2 ? in.getShort(p) / 32768f : in.getFloat(p);
                float r = ch > 1 ? (enc == 2 ? in.getShort(p + bps) / 32768f : in.getFloat(p + bps)) : l;
                s.feat.add((l + r) * 0.5f, (l - r) * 0.5f, s);
                if (capture) s.capAdd((l + r) * 0.5f, s.framesSinceFlush + n);
                n++;
            }
            n = (lim - pos) / frame;   // framesSinceFlush counts real frames, not analysed ones
        } finally { in.order(o); }
        s.framesSinceFlush += n;
    }

    /** From Nv119Fx.onFlush (seek / new item after a seek / re-prepare), playback thread. */
    static void flush() {
        if (!on) return;
        St s = ST.get(Thread.currentThread());
        if (s == null) return;
        synchronized (s) {
            s.framesSinceFlush = 0;
            s.slotsSinceFlush = 0;
            s.flushGen++;
            s.flushAt = System.currentTimeMillis();
            s.lastSlotMedia = -1;
            s.capReset();   // 259: seek / new stream = capture starts over
            if (s.feat != null) s.feat.resetPartial();
        }
    }
}
