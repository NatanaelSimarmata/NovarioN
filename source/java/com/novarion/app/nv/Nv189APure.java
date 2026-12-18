package com.novarion.app.nv;

/**
 * NovarioN 1.23 r33 worker A (189-a) pure logic, no android.* (unit-tested in qa189a):
 *  1) FLAC STREAMINFO header parse — a third-party stream is only ever called Lossless when the
 *     actual bytes start with fLaC and the header duration strictly matches the song.
 *  2) PiP lifecycle-pause decisions — entering PiP fires Activity.onPause; that pause must not
 *     pause the video (the r32 bug: video paused as soon as the app was left).
 *  3) Centre-vocal extraction for "Nyanyian dulu" without the AI pack — vocals taken directly
 *     from the centre channel, never original-minus-instrumental (that inverted the stereo
 *     sides back in as audible music: vocals+music together, Nova's F verdict).
 * Public per rule (called from Nv152Aq / Nv158Pip / Nv140PlEngine / Nv158Aud, same package).
 */
public final class Nv189APure {
    private Nv189APure() {}

    // ================================================================== 1) FLAC header
    /** Parsed STREAMINFO: {sampleRate, bitsPerSample, totalSamples} or null when not real FLAC. */
    public static long[] flacInfo(byte[] b, int len) {
        if (b == null || len < 42) return null;
        if (!(b[0] == 'f' && b[1] == 'L' && b[2] == 'a' && b[3] == 'C')) return null;
        // first metadata block must be STREAMINFO (type 0, 34 bytes) right after the magic
        if ((b[4] & 0x7F) != 0) return null;
        int blockLen = ((b[5] & 0xFF) << 16) | ((b[6] & 0xFF) << 8) | (b[7] & 0xFF);
        if (blockLen < 34 || 8 + blockLen > len) return null;
        int o = 8;   // STREAMINFO start; sample rate at +10 (20 bits), bps +12/+13, total +13..17 (36 bits)
        long sr = (((long) (b[o + 10] & 0xFF) << 12) | ((b[o + 11] & 0xFF) << 4) | ((b[o + 12] & 0xFF) >> 4));
        int bps = ((((b[o + 12] & 1) << 4) | ((b[o + 13] & 0xFF) >> 4)) + 1);
        long total = ((long) (b[o + 13] & 0x0F) << 32)
                | ((long) (b[o + 14] & 0xFF) << 24) | ((long) (b[o + 15] & 0xFF) << 16)
                | ((long) (b[o + 16] & 0xFF) << 8) | (b[o + 17] & 0xFF);
        if (sr < 8000 || sr > 384000 || bps < 8 || bps > 32 || total < 0) return null;
        // 320: total-samples=0 (streaming encoder) diterima bila bits/rate STREAMINFO terbukti;
        // durasi jadi tidak diketahui (flacDurMs -1), identitas dijaga gerbang judul+artis persis.
        return new long[]{sr, bps, total};
    }

    /** Exact duration in ms from STREAMINFO, or -1. */
    public static long flacDurMs(byte[] b, int len) {
        long[] i = flacInfo(b, len);
        return i == null || i[2] <= 0 ? -1 : i[2] * 1000L / i[0];
    }

    /** 320: AIFF/AIFF-C header -> {sampleRate, bitsPerSample} dari chunk COMM, atau null.
     *  Rate = float 80-bit extended (sign+exponent 15 bit bias 16383, mantissa 64 bit). */
    public static long[] aiffInfo(byte[] b, int len) {
        if (b == null || len < 54) return null;
        if (!(b[0] == 'F' && b[1] == 'O' && b[2] == 'R' && b[3] == 'M')) return null;
        if (!((b[8] == 'A' && b[9] == 'I' && b[10] == 'F' && (b[11] == 'F' || b[11] == 'C')))) return null;
        for (int i = 12; i + 26 <= len; ) {
            long sz = ((long) (b[i + 4] & 0xFF) << 24) | ((b[i + 5] & 0xFF) << 16) | ((b[i + 6] & 0xFF) << 8) | (b[i + 7] & 0xFF);
            if (b[i] == 'C' && b[i + 1] == 'O' && b[i + 2] == 'M' && b[i + 3] == 'M') {
                int o = i + 8;   // channels(2) frames(4) sampleSize(2) sampleRate(10)
                int bits = ((b[o + 6] & 0xFF) << 8) | (b[o + 7] & 0xFF);
                int exp = (((b[o + 8] & 0x7F) << 8) | (b[o + 9] & 0xFF)) - 16383;
                long mant = 0;
                for (int k = 0; k < 8; k++) mant = (mant << 8) | (b[o + 10 + k] & 0xFFL);
                if (exp < 0 || exp > 30 || bits < 8 || bits > 32) return null;
                // mantissa unsigned 64-bit, bit teratas = bit integer: nilai = (1 + fraksi) * 2^exp
                double frac = (mant & Long.MAX_VALUE) / 9223372036854775808.0;
                long rate = Math.round((1.0 + frac) * Math.pow(2, exp));
                return rate >= 8000 && rate <= 768000 ? new long[]{rate, bits} : null;
            }
            if (sz < 0 || sz > len) return null;
            i += 8 + (int) sz + (int) (sz & 1);
        }
        return null;
    }

    /** 320: ALAC (m4a/caf) -> {sampleRate, bitDepth} dari ALACSpecificConfig sesudah fourcc 'alac',
     *  atau null. Config: frameLength(4) compat(1) bitDepth(1) pb/mb/kb(3) channels(1) maxRun(2)
     *  maxFrameBytes(4) avgBitRate(4) sampleRate(4). Dicari di jendela 256 byte sesudah fourcc dan
     *  hanya diterima bila semua field masuk akal (rate dikenal, bitDepth 16/20/24/32, kanal 1-8). */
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

    /** Strict: real FLAC bytes whose own duration matches the song within tolSec. */
    public static boolean flacMatches(byte[] b, int len, int refSec, int tolSec) {
        long d = flacDurMs(b, len);
        return d > 0 && refSec > 0 && Math.abs(d - refSec * 1000L) <= tolSec * 1000L;
    }

    // ================================================================== 2) PiP pause guard
    /** True = an Activity.onPause right now is the PiP transition (or PiP itself): do not pause. */
    public static boolean suppressLifecyclePause(boolean inPip, boolean entering, boolean activityInPip) {
        return inPip || entering || activityInPip;
    }

    /** On PiP entry completion: resume only when it was playing before leaving and something paused it. */
    public static boolean resumeOnPipEntry(boolean wasPlaying, boolean wantsPlayNow, boolean ended) {
        return wasPlaying && !wantsPlayNow && !ended;
    }

    // ================================================================== 3) centre vocals
    /**
     * Vocals-only stem from a stereo s16 buffer without AI separation: centre channel
     * (L+R)/2 with the bass (< ~150 Hz, kick/bass guitar) removed by two low-pass biquads —
     * the same bass split Nv122Snd.removeCentre keeps for the instrumental, taken from the
     * other side. Stereo-side music (guitars/pads panned out) is excluded entirely instead
     * of being inverted back in. Centre-panned instruments still leak a little (the card
     * already labels this source "kurang bersih"); the AI stem stays the clean path.
     * Returns a new interleaved stereo buffer (mono vocal on both channels), raw untouched.
     */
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

    /** Vocals-first sample from a vocal stem: (1-g)*vocal + g*original. g=0 vocals only, g=1 original exactly. */
    public static short vocalBlendSample(int orig, int vocal, float g) {
        if (g >= 1f) return (short) orig;
        if (g <= 0f) return (short) vocal;
        float v = (1 - g) * vocal + g * orig;
        return (short) Math.max(-32768, Math.min(32767, Math.round(v)));
    }

    /** Minimal RBJ low-pass biquad (same coefficients as Nv119Fx.Bq.lp, kept pure here). */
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
