package com.novarion.app.nv;


public final class Nv300MixPure {
    private Nv300MixPure() {}


    public static int framesForMs(long ms, int rate) {
        if (ms <= 0 || rate <= 0) return 0;
        long f = ms * (long) rate / 1000L;
        return clampFrames(f);
    }


    public static int clampFrames(long frames) {
        if (frames <= 0) return 0;
        long max = (Integer.MAX_VALUE - 8L) / 2L;
        return frames > max ? (int) max : (int) frames;
    }


    public static int chunkEnd(int start, int total, int chunk) {
        if (total <= 0) return 0;
        if (start < 0) start = 0;
        if (start >= total) return total;
        int c = chunk > 0 ? chunk : total;
        long end = (long) start + c;
        return end > total ? total : (int) end;
    }


    public static void addSat(short[] acc, int idx, short sample, float gain) {
        if (acc == null || idx < 0 || idx >= acc.length || gain == 0f) return;
        float v = acc[idx] + sample * gain;
        if (v > 32767f) v = 32767f;
        else if (v < -32768f) v = -32768f;
        acc[idx] = (short) Math.round(v);
    }


    public static final class StreamPcm {
        private final int dstRate;
        private final int pad;
        private final int cap;
        private final boolean fixed;
        private short[] buf;
        private int written;
        private int srcRate = -1;
        private double step = 1.0;
        private long srcIdx = -1;
        private short prevL, prevR;
        private boolean havePrev;

        public StreamPcm(int dstRate, int padFrames, int capFrames, boolean fixed) {
            this.dstRate = dstRate > 0 ? dstRate : 44100;
            this.pad = Math.max(0, padFrames);
            this.cap = Math.max(0, capFrames);
            this.fixed = fixed;
            int frames = fixed ? pad + cap : Math.min(pad + cap, pad + this.dstRate * 30);
            this.buf = new short[Math.max(0, frames) * 2];
        }

        public int written() { return written; }

        private void ensure(int frames) {
            int need = (pad + frames) * 2;
            if (need <= buf.length) return;
            int want = Math.max(need, buf.length * 2);
            int max = (pad + cap) * 2;
            if (want > max) want = max;
            short[] nb = new short[want];
            System.arraycopy(buf, 0, nb, 0, buf.length);
            buf = nb;
        }

        private void put(int frame, short l, short r) {
            if (frame < 0 || frame >= cap) return;
            ensure(frame + 1);
            buf[(pad + frame) * 2] = l;
            buf[(pad + frame) * 2 + 1] = r;
            if (frame + 1 > written) written = frame + 1;
        }


        public void feed(short[] s, int offSamples, int frames, int ch, int rate) {
            if (s == null || frames <= 0 || cap <= 0) return;
            if (ch < 1) ch = 1;
            if (srcRate < 0) {
                srcRate = rate > 0 ? rate : dstRate;
                step = srcRate / (double) dstRate;
            }
            for (int i = 0; i < frames; i++) {
                int p = offSamples + i * ch;
                if (p < 0 || p >= s.length) break;
                short l = s[p];
                short r = ch > 1 && p + 1 < s.length ? s[p + 1] : l;
                srcIdx++;
                if (srcRate == dstRate) {
                    if (srcIdx < cap) put((int) srcIdx, l, r);
                    continue;
                }
                if (havePrev) {

                    long base = srcIdx - 1;
                    int oi = (int) Math.ceil(base / step);
                    if (oi < 0) oi = 0;

                    while (oi > 0 && (long) Math.floor((oi - 1) * step) >= base) oi--;
                    while ((long) Math.floor(oi * step) < base) oi++;
                    while (oi < cap && (long) Math.floor(oi * step) == base) {
                        double x = oi * step;
                        float fr = (float) (x - base);
                        short ol = (short) (prevL * (1 - fr) + l * fr);
                        short or = (short) (prevR * (1 - fr) + r * fr);
                        put(oi, ol, or);
                        oi++;
                    }
                }
                prevL = l; prevR = r; havePrev = true;
            }
        }


        public short[] finish() {
            int need = (pad + written) * 2;
            if (buf.length == need) return buf;
            short[] o = new short[need];
            System.arraycopy(buf, 0, o, 0, Math.min(need, buf.length));
            return o;
        }


        public short[] finishPadded() {
            int need = (pad + cap) * 2;
            if (buf.length == need) return buf;
            short[] o = new short[need];
            System.arraycopy(buf, 0, o, 0, Math.min(need, buf.length));
            return o;
        }
    }
}
