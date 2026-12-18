package com.novarion.app.nv;

/**
 * NovarioN 258 (serak) — pure rules for the Blinding Lights report (Piringan,
 * Medium, 4G): audio chopped into ~2 s bursts with silence between, the
 * translation pill cycling Menerjemahkan -> Terjemahan gagal -> Menerjemahkan,
 * then playback stopping by itself at 0:21.
 *
 * Frame/audio analysis of Nova's screen recording: peaks ~0.39 (no clipping),
 * bursts of sound separated by 0.6-2.4 s of digital silence, and the position
 * advancing only 0:17 -> 0:21 during 14 s of video. That is stream starvation
 * (rebuffering), not DSP distortion: bufferForPlaybackAfterRebufferMs was
 * 2000, so on a marginal link playback resumed with only 2 s buffered, drained
 * it, stalled, resumed — the "serak" chopping. patch258_serak.py raises the
 * resume thresholds (quality/bitrate untouched); the rules below cover the
 * two software loops that made it worse and the final hard stop:
 *  - translation requests: shared backoff so duplicate callers (Vinyl fx +
 *    lock pill fx are separate Nv151LyFx instances, plus the original lyrics
 *    composition) cannot cancel/restart each other every few seconds;
 *  - stream watchdog: after a network/IO player error that the built-in
 *    recovery gave up on (player left IDLE mid-song), resume from the same
 *    position a bounded number of times instead of staying stopped;
 *  - soft ceiling: DSP paths (convolution wet added on dry, loudness gain)
 *    can exceed 1.0 and were hard-clipped at encode; only peaks above the
 *    knee are softened, everything below is bit-identical.
 */
public final class Nv258SerakPure {
    private Nv258SerakPure() {}

    // ------------------------------------------------------------ translation backoff
    /** First retry delay after a failed translation request. */
    public static final long TR_BACKOFF_FIRST_MS = 45000L;
    /** Backoff cap: a dead provider is retried at most every 5 minutes. */
    public static final long TR_BACKOFF_MAX_MS = 300000L;

    /** Delay before retry number `failures` (1 = first failure): 45s, 90s, 180s, 300s cap. */
    public static long translationBackoffMs(int failures) {
        if (failures <= 0) return 0L;
        long d = TR_BACKOFF_FIRST_MS;
        for (int i = 1; i < failures && d < TR_BACKOFF_MAX_MS; i++) d *= 2L;
        return Math.min(d, TR_BACKOFF_MAX_MS);
    }

    /**
     * May a new translation request for `req` be sent now?
     * lastReq/lastAt/failures describe the shared (static) previous request for
     * the same song+language+mode+provider; inFlight = helper status is
     * Translating (sending again would cancel the running job and clear every
     * translated line — LyricsTranslationHelper.translateLyrics does exactly
     * that, which is how duplicate callers kept it failing forever).
     */
    public static boolean mayRequestTranslation(String req, String lastReq, long lastAtMs,
                                                int failures, boolean inFlight, long nowMs) {
        if (req == null) return false;
        if (inFlight) return false;
        if (!req.equals(lastReq)) return true;
        if (lastAtMs <= 0) return true;
        long wait = failures > 0 ? translationBackoffMs(failures) : TR_BACKOFF_FIRST_MS;
        return nowMs - lastAtMs >= wait;
    }

    // ------------------------------------------------------------ stream watchdog
    /** Player states (androidx.media3.common.Player): IDLE=1, BUFFERING=2, READY=3, ENDED=4. */
    public static final int ST_IDLE = 1, ST_BUFFERING = 2, ST_READY = 3, ST_ENDED = 4;
    /** Bounded auto-resumes per song; reset when the song changes or progress is made. */
    public static final int WD_MAX_TRIES = 3;

    /** Delay before watchdog check number `tries` (0-based): give the built-in
     *  PlaybackRecovery its chance first, then back off. */
    public static long watchdogDelayMs(int tries) {
        if (tries <= 0) return 12000L;
        if (tries == 1) return 25000L;
        return 45000L;
    }

    /** Network/IO-ish ExoPlayer error codes worth resuming from (2xxx = IO). */
    public static boolean resumableError(int errorCode) {
        return errorCode >= 2000 && errorCode < 3000;
    }

    /**
     * Resume now? Only when the player is sitting IDLE (the error-stop state;
     * a user pause leaves it READY, buffering/recovery leaves it BUFFERING,
     * a finished song is ENDED — none of those are touched), still on the
     * same song, not at the end, and tries remain.
     */
    public static boolean shouldResume(int playbackState, boolean sameSong, long posMs,
                                       long durMs, int tries) {
        if (playbackState != ST_IDLE) return false;
        if (!sameSong) return false;
        if (tries >= WD_MAX_TRIES) return false;
        if (durMs > 0 && posMs >= durMs - 2000L) return false;
        return true;
    }

    // ------------------------------------------------------------ 32-bit float output
    /**
     * Nova 19:52: with Audio Lanjutan 32-bit float active on the TECNO LI7,
     * playback lagged and stopped with "the phone's audio output is not
     * responding" (AUDIO_OUTPUT). Declaring float to the sink makes
     * AudioFlinger/HAL run a float AudioTrack; on this class of device that
     * path can underrun/write-timeout even though the DSP itself is cheap.
     * Probe first: a usable float output reports a positive min buffer no
     * larger than ~1 s of audio. Anything else (error, absurd buffer) means
     * fall back honestly to 16-bit PCM output — DSP stays float internally
     * and the encode uses TPDF dither, so quality does not drop audibly
     * (the source decode is not float-precision material to begin with).
     */
    public static boolean floatOutputOk(int minBufferBytes, int rate, int ch) {
        if (minBufferBytes <= 0 || rate <= 0 || ch <= 0) return false;
        long oneSecond = (long) rate * ch * 4L;
        return minBufferBytes <= oneSecond;
    }

    /** Renderer/audio-output ExoPlayer error codes (5xxx): float fallback trigger. */
    public static boolean audioOutputError(int errorCode) {
        return errorCode >= 5000 && errorCode < 6000;
    }

    // ------------------------------------------------------------ soft ceiling
    /** Knee: samples at/below this pass through unchanged. */
    public static final float CEIL_KNEE = 0.98f;

    /**
     * Soft ceiling for DSP output only (never the passthrough/bit-perfect
     * path): identity below the knee, tanh approach to 1.0 above it, so a
     * convolution/loudness overshoot bends instead of flat-topping (hard
     * clipping is the harsh "serak" edge). NaN/Inf collapse to 0 rather than
     * blasting full scale.
     */
    public static float softCeil(float x) {
        if (Float.isNaN(x) || Float.isInfinite(x)) return 0f;
        float a = Math.abs(x);
        if (a <= CEIL_KNEE) return x;
        float t = CEIL_KNEE + (float) Math.tanh((a - CEIL_KNEE) / (1f - CEIL_KNEE)) * (1f - CEIL_KNEE);
        if (t > 0.999f) t = 0.999f;   // tanh saturates to exactly 1.0 in float
        return x < 0 ? -t : t;
    }
}
