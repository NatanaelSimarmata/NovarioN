package com.novarion.app.nv;

/**
 * NovarioN 1.23 r14 (worker I) — pitch (Nada) safety, pure logic (no Android), tested in qa165/pitch/.
 *
 * Bug (Nova 2026-12-13 17:55 WIB): Nada -5, -6, -7 -> audio dies and does not come back when Nada is
 * returned to 0; only relogin (player/AudioTrack recreation) restores sound.
 *
 * What the code proved:
 *  - The semitone mapping itself is correct: semi -7..+7 -> pitch factor 2^(semi/12) = 0.667..1.498,
 *    never <= 0 (Nv119Menu.applyParams). -4 = 0.794 works, -5 = 0.749 kills, so the failure threshold
 *    sits between pitch/speed ratios 0.794 and 0.749 (tempo 1, style Normal).
 *  - applyParams hands (speed, pitch) to ExoPlayer. The sink then either feeds SonicAudioProcessor
 *    (software, audioTrackPlaybackParams=false, the 1.23 migration default) or, when that setting is
 *    on, AudioTrack.setPlaybackParams with AUDIO_FALLBACK_MODE_FAIL (DefaultAudioSink smali:
 *    setAudioOutputPlaybackParameters, clamp only 0.1..8). Neither path clamps the pitch/speed
 *    (time-stretch) ratio to a device-safe band, and ExoPlayerImpl dedupes equal PlaybackParameters,
 *    so once the sink/track latches silent, re-applying (1,1) through the old early-return in
 *    applyParams could not flush it either.
 *  Hypothesis (labelled, not phone-proven): the device time-stretcher (AudioTrack/HAL path, or Sonic
 *  on this device/rate) stalls/mutes for pitch/speed ratios below ~0.75 (symmetrically above ~1.33)
 *  and the stall latches until the track is recreated.
 *
 * Fix: never send an out-of-band time-stretch ratio to the player. The ratio pitch/speed is clamped
 * to [SAFE_MIN, SAFE_MAX] = [0.78, 1/0.78] (inside the proven-working -4/+4 ratios 0.794/1.260, clear
 * of the killing -5 ratio 0.749), and the excess pitch shift q = ratio/ratioSafe is done by our own
 * granular pitch shifter (Shifter below, run inside Nv119Fx) so Nada -5/-6/-7 still sound
 * progressively deeper and +5/+6/+7 higher, at the exact requested pitch for tempo 1.
 * q is clamped to [0.5, 2.0] only for extreme tempo+pitch combinations, where pitch becomes
 * inexact rather than silent. Speed (tempo x style) is unchanged.
 */
public final class Nv165PitchPure {
    private Nv165PitchPure() {}

    public static final int SEMI_MIN = -7, SEMI_MAX = 7;
    /** Safe pitch/speed (time-stretch) ratio band sent to the player. Reciprocal-symmetric. */
    public static final float SAFE_MIN = 0.78f;
    public static final float SAFE_MAX = 1f / SAFE_MIN;
    /** Excess pitch shift done in our DSP; clamped only to stay sane at extreme tempo+pitch. */
    public static final float Q_MIN = 0.5f, Q_MAX = 2.0f;
    private static final float EPS = 0.001f;

    public static int clampSemi(int semi) { return Math.max(SEMI_MIN, Math.min(SEMI_MAX, semi)); }

    /** Exact pitch factor for a semitone offset: 2^(semi/12). */
    public static float semiFactor(int semi) { return (float) Math.pow(2, clampSemi(semi) / 12.0); }

    public static float clamp(float v, float lo, float hi) {
        if (Float.isNaN(v) || Float.isInfinite(v)) return 1f;
        return Math.max(lo, Math.min(hi, v));
    }

    /** Result of mapping (tempo, semi, styleK) to player parameters + DSP excess. */
    public static final class Map {
        public final float speed;       // PlaybackParameters.speed (tempo x style, unchanged)
        public final float pitch;       // PlaybackParameters.pitch (ratio-clamped)
        public final float q;           // excess pitch shift for Nv119Fx DSP (1 = inactive)
        public final float ratio;       // wanted pitch/speed ratio before clamping
        public final float ratioSafe;   // ratio actually sent to the player
        Map(float speed, float pitch, float q, float ratio, float ratioSafe) {
            this.speed = speed; this.pitch = pitch; this.q = q; this.ratio = ratio; this.ratioSafe = ratioSafe;
        }
        public boolean dspActive() { return Math.abs(q - 1f) > EPS; }
        /** Total pitch the listener hears: player pitch x DSP excess. */
        public float totalPitch() { return pitch * q; }
    }

    /**
     * tempo: user tempo (0.3..3), semi: Nada -7..+7, styleK: sound-style speed/pitch factor
     * (Nightcore 1.4, Daycore 0.8, Lo-fi 0.93, else 1). Note styleK cancels in the ratio:
     * ratio = 2^(semi/12) / tempo, so styles keep their exact speed+pitch character.
     */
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

    /** Bit-perfect / bypass: no tempo, no pitch, no DSP (settings kept, as before). */
    public static Map bypass() { return new Map(1f, 1f, 1f, 1f, 1f); }

    /**
     * True when returning from DSP-active (deep/high Nada) to inactive: the caller flushes the sink
     * once (seek to current position) so a latched-silent track recovers without relogin.
     */
    public static boolean needsRecoveryFlush(float prevQ, float newQ) {
        return Math.abs(prevQ - 1f) > EPS && Math.abs(newQ - 1f) <= EPS;
    }

    // ------------------------------------------------------------------ granular pitch shifter
    /**
     * Streaming pitch shifter (modulated-delay / harmonizer style), same frame count out as in.
     * Two read heads on a ring buffer, delays offset by half a grain, complementary sin^2 windows
     * (sum = 1). Delay ramps at (1-q) frames/frame, so read rate = q: q < 1 lowers pitch,
     * q > 1 raises it, duration unchanged. Phase (delay) is continuous across q changes, so
     * stepping Nada -7 -> 0 crossfades back to unity with no latch and no restart.
     * Latency is ~half a grain (~21 ms at 48 kHz) and only while q != 1 (caller bypasses at q = 1).
     */
    public static final class Shifter {
        private float[][] ring;   // [channel][grain*2]
        private int ch, grain, writePos;
        private double delay;     // current delay of head A in frames, 0..grain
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

        /** In-place pitch shift of frames[0..n) per channel. No-op when inactive/unconfigured. */
        public void process(float[][] frames, int n) {
            if (ring == null || frames == null || n <= 0 || !active()) return;
            int chans = Math.min(ch, frames.length);
            double step = 1.0 - q;   // delay ramp: read rate = 1 - step = q
            for (int i = 0; i < n; i++) {
                for (int c = 0; c < chans; c++) ring[c][writePos] = frames[c][i];
                double dA = delay;
                double dB = delay + grain / 2.0;
                if (dB >= grain) dB -= grain;
                double s = Math.sin(Math.PI * dA / grain);
                float wA = (float) (s * s);
                float wB = 1f - wA;
                for (int c = 0; c < chans; c++) {
                    // 1.15 makeup: sin^2 windows sum to 1 in amplitude but lose power when the two
                    // heads are decorrelated; clamp keeps full-scale input bounded.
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
