package com.novarion.app.nv;


public final class Nv165PitchPure {
    private Nv165PitchPure() {}

    public static final int SEMI_MIN = -7, SEMI_MAX = 7;

    public static final float SAFE_MIN = 0.78f;
    public static final float SAFE_MAX = 1f / SAFE_MIN;

    public static final float Q_MIN = 0.5f, Q_MAX = 2.0f;
    private static final float EPS = 0.001f;

    public static int clampSemi(int semi) { return Math.max(SEMI_MIN, Math.min(SEMI_MAX, semi)); }


    public static float semiFactor(int semi) { return (float) Math.pow(2, clampSemi(semi) / 12.0); }

    public static float clamp(float v, float lo, float hi) {
        if (Float.isNaN(v) || Float.isInfinite(v)) return 1f;
        return Math.max(lo, Math.min(hi, v));
    }


    public static final class Map {
        public final float speed;
        public final float pitch;
        public final float q;
        public final float ratio;
        public final float ratioSafe;
        Map(float speed, float pitch, float q, float ratio, float ratioSafe) {
            this.speed = speed; this.pitch = pitch; this.q = q; this.ratio = ratio; this.ratioSafe = ratioSafe;
        }
        public boolean dspActive() { return Math.abs(q - 1f) > EPS; }

        public float totalPitch() { return pitch * q; }
    }


    public static Map map(float tempo, int semi, float styleK) {
        float t = clamp(tempo, 0.1f, 8f);
        float k = clamp(styleK, 0.1f, 8f);
        float speed = clamp(t * k, 0.1f, 8f);
        float wantedPitch = semiFactor(semi) * k;
        float ratio = wantedPitch / speed;
        float ratioSafe = clamp(ratio, SAFE_MIN, SAFE_MAX);
        float pitch = speed * ratioSafe;
        float q = clamp(ratio / ratioSafe, Q_MIN, Q_MAX);
        if (Math.abs(q - 1f) <= EPS) q = 1f;
        return new Map(speed, pitch, q, ratio, ratioSafe);
    }


    public static Map bypass() { return new Map(1f, 1f, 1f, 1f, 1f); }


    public static boolean needsRecoveryFlush(float prevQ, float newQ) {
        return Math.abs(prevQ - 1f) > EPS && Math.abs(newQ - 1f) <= EPS;
    }


    public static final class Shifter {
        private float[][] ring;
        private int ch, grain, writePos;
        private double delay;
        private volatile float q = 1f;

        public void configure(int sampleRate, int channels) {
            ch = Math.max(1, Math.min(2, channels));
            int rate = sampleRate > 0 ? sampleRate : 48000;
            grain = Math.max(1024, Math.min(8192, rate * 2048 / 48000));
            ring = new float[ch][grain * 2];
            reset();
        }

        public void reset() {
            if (ring != null) for (int c = 0; c < ring.length; c++) java.util.Arrays.fill(ring[c], 0f);
            writePos = 0;
            delay = grain / 2.0;
        }

        public void setQ(float nq) { q = clamp(nq, Q_MIN, Q_MAX); }
        public float q() { return q; }
        public boolean active() { return Math.abs(q - 1f) > EPS; }
        public int grain() { return grain; }

        private float read(int c, double d) {
            int len = ring[c].length;
            double pos = writePos - d;
            int i0 = (int) Math.floor(pos);
            float frac = (float) (pos - i0);
            int a = ((i0 % len) + len) % len;
            int b = a + 1 == len ? 0 : a + 1;
            return ring[c][a] * (1f - frac) + ring[c][b] * frac;
        }


        public void process(float[][] frames, int n) {
            if (ring == null || frames == null || n <= 0 || !active()) return;
            int chans = Math.min(ch, frames.length);
            double step = 1.0 - q;
            for (int i = 0; i < n; i++) {
                for (int c = 0; c < chans; c++) ring[c][writePos] = frames[c][i];
                double dA = delay;
                double dB = delay + grain / 2.0;
                if (dB >= grain) dB -= grain;
                double s = Math.sin(Math.PI * dA / grain);
                float wA = (float) (s * s);
                float wB = 1f - wA;
                for (int c = 0; c < chans; c++) {


                    float y = (read(c, dA) * wA + read(c, dB) * wB) * 1.15f;
                    frames[c][i] = y > 1f ? 1f : (y < -1f ? -1f : y);
                }
                writePos++;
                if (writePos >= ring[0].length) writePos = 0;
                delay += step;
                if (delay >= grain) delay -= grain;
                else if (delay < 0) delay += grain;
            }
        }
    }
}
