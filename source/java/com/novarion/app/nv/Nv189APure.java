package com.novarion.app.nv;


public final class Nv189APure {
    private Nv189APure() {}


    public static long[] flacInfo(byte[] b, int len) {
        if (b == null || len < 42) return null;
        if (!(b[0] == 'f' && b[1] == 'L' && b[2] == 'a' && b[3] == 'C')) return null;

        if ((b[4] & 0x7F) != 0) return null;
        int blockLen = ((b[5] & 0xFF) << 16) | ((b[6] & 0xFF) << 8) | (b[7] & 0xFF);
        if (blockLen < 34 || 8 + blockLen > len) return null;
        int o = 8;
        long sr = (((long) (b[o + 10] & 0xFF) << 12) | ((b[o + 11] & 0xFF) << 4) | ((b[o + 12] & 0xFF) >> 4));
        int bps = ((((b[o + 12] & 1) << 4) | ((b[o + 13] & 0xFF) >> 4)) + 1);
        long total = ((long) (b[o + 13] & 0x0F) << 32)
                | ((long) (b[o + 14] & 0xFF) << 24) | ((long) (b[o + 15] & 0xFF) << 16)
                | ((long) (b[o + 16] & 0xFF) << 8) | (b[o + 17] & 0xFF);
        if (sr < 8000 || sr > 384000 || bps < 8 || bps > 32 || total < 0) return null;


        return new long[]{sr, bps, total};
    }


    public static long flacDurMs(byte[] b, int len) {
        long[] i = flacInfo(b, len);
        return i == null || i[2] <= 0 ? -1 : i[2] * 1000L / i[0];
    }


    public static long[] aiffInfo(byte[] b, int len) {
        if (b == null || len < 54) return null;
        if (!(b[0] == 'F' && b[1] == 'O' && b[2] == 'R' && b[3] == 'M')) return null;
        if (!((b[8] == 'A' && b[9] == 'I' && b[10] == 'F' && (b[11] == 'F' || b[11] == 'C')))) return null;
        for (int i = 12; i + 26 <= len; ) {
            long sz = ((long) (b[i + 4] & 0xFF) << 24) | ((b[i + 5] & 0xFF) << 16) | ((b[i + 6] & 0xFF) << 8) | (b[i + 7] & 0xFF);
            if (b[i] == 'C' && b[i + 1] == 'O' && b[i + 2] == 'M' && b[i + 3] == 'M') {
                int o = i + 8;
                int bits = ((b[o + 6] & 0xFF) << 8) | (b[o + 7] & 0xFF);
                int exp = (((b[o + 8] & 0x7F) << 8) | (b[o + 9] & 0xFF)) - 16383;
                long mant = 0;
                for (int k = 0; k < 8; k++) mant = (mant << 8) | (b[o + 10 + k] & 0xFFL);
                if (exp < 0 || exp > 30 || bits < 8 || bits > 32) return null;

                double frac = (mant & Long.MAX_VALUE) / 9223372036854775808.0;
                long rate = Math.round((1.0 + frac) * Math.pow(2, exp));
                return rate >= 8000 && rate <= 768000 ? new long[]{rate, bits} : null;
            }
            if (sz < 0 || sz > len) return null;
            i += 8 + (int) sz + (int) (sz & 1);
        }
        return null;
    }


    public static long[] alacInfo(byte[] b, int len) {
        if (b == null || len < 32) return null;
        long[] rates = {8000, 11025, 16000, 22050, 24000, 32000, 44100, 48000, 88200, 96000, 176400, 192000, 352800, 384000};
        for (int i = 0; i + 4 <= len; i++) {
            if (!(b[i] == 'a' && b[i + 1] == 'l' && b[i + 2] == 'a' && b[i + 3] == 'c')) continue;
            for (int o = i + 4; o + 28 <= Math.min(len, i + 260); o++) {
                long frameLen = ((long) (b[o] & 0xFF) << 24) | ((b[o + 1] & 0xFF) << 16) | ((b[o + 2] & 0xFF) << 8) | (b[o + 3] & 0xFF);
                int bitDepth = b[o + 5] & 0xFF, channels = b[o + 9] & 0xFF;
                long rate = ((long) (b[o + 24] & 0xFF) << 24) | ((b[o + 25] & 0xFF) << 16) | ((b[o + 26] & 0xFF) << 8) | (b[o + 27] & 0xFF);
                if (frameLen < 256 || frameLen > 65536) continue;
                if (!(bitDepth == 16 || bitDepth == 20 || bitDepth == 24 || bitDepth == 32)) continue;
                if (channels < 1 || channels > 8) continue;
                for (long r : rates) if (r == rate) return new long[]{rate, bitDepth};
            }
        }
        return null;
    }


    public static boolean flacMatches(byte[] b, int len, int refSec, int tolSec) {
        long d = flacDurMs(b, len);
        return d > 0 && refSec > 0 && Math.abs(d - refSec * 1000L) <= tolSec * 1000L;
    }


    public static boolean suppressLifecyclePause(boolean inPip, boolean entering, boolean activityInPip) {
        return inPip || entering || activityInPip;
    }


    public static boolean resumeOnPipEntry(boolean wasPlaying, boolean wantsPlayNow, boolean ended) {
        return wasPlaying && !wantsPlayNow && !ended;
    }


    public static short[] centreVocals(short[] raw, int rate) {
        if (raw == null) return new short[0];
        int n = raw.length / 2;
        short[] out = new short[n * 2];
        if (rate <= 0) rate = 44100;
        Bq a = Bq.lp(rate, 150, 0.707), b = Bq.lp(rate, 150, 0.707);
        for (int i = 0; i < n; i++) {
            float l = raw[2 * i] / 32768f, r = raw[2 * i + 1] / 32768f;
            float mid = (l + r) * 0.5f;
            float vocal = mid - b.run(a.run(mid));
            short v = (short) Math.max(-32768, Math.min(32767, Math.round(vocal * 32767f)));
            out[2 * i] = v;
            out[2 * i + 1] = v;
        }
        return out;
    }


    public static short vocalBlendSample(int orig, int vocal, float g) {
        if (g >= 1f) return (short) orig;
        if (g <= 0f) return (short) vocal;
        float v = (1 - g) * vocal + g * orig;
        return (short) Math.max(-32768, Math.min(32767, Math.round(v)));
    }


    static final class Bq {
        double b0 = 1, b1, b2, a1, a2, x1, x2, y1, y2;
        float run(float x) {
            double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = x; y2 = y1; y1 = y;
            if (Math.abs(y) < 1e-20) y = 0;
            return (float) y;
        }
        static Bq lp(int sr, double f, double q) {
            Bq b = new Bq();
            double w = 2 * Math.PI * f / sr, c = Math.cos(w), al = Math.sin(w) / (2 * q);
            double a0 = 1 + al;
            b.b0 = ((1 - c) / 2) / a0; b.b1 = (1 - c) / a0; b.b2 = ((1 - c) / 2) / a0;
            b.a1 = (-2 * c) / a0; b.a2 = (1 - al) / a0;
            return b;
        }
    }
}
