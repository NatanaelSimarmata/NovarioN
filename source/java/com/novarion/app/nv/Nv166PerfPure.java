package com.novarion.app.nv;

/**
 * NovarioN 1.23 r15 (worker D, Nova r14 Nt 11: audio stutter/crackle on screen-off /
 * entering-leaving the app, then normal; app still laggy). Pure decisions for the
 * screen-off / background work gates + the AudioTrack buffer sizing patched by
 * patch166_perf.py. No Android deps (qa166/perf).
 *
 * Rule: nothing visible is slowed. Screen-off gates only stop work whose result
 * cannot be seen (overlay redraws, lock-pill text, badge poll) and every gate is a
 * heartbeat, so the feature resumes by itself within one heartbeat of screen-on.
 */
public final class Nv166PerfPure {
    private Nv166PerfPure() {}

    // ------------------------------------------------------------ tick delays
    /** Dynamic Island tick: expanded 250 ms / collapsed 1000 ms on screen (unchanged);
     *  screen off = 1000 ms heartbeat, no update/draw work in between. */
    public static long diTickMs(boolean screenOn, boolean expanded) {
        if (!screenOn) return 1000;
        return expanded ? 250 : 1000;
    }

    /** Lock-screen translation pill tick: 300 ms on screen (unchanged);
     *  screen off = 700 ms heartbeat (pill is invisible; resumes <=700 ms after wake). */
    public static long lockTickMs(boolean screenOn) {
        return screenOn ? 300 : 700;
    }

    /** Quality badge re-poll invalidate: 750 ms on screen (unchanged);
     *  screen off = 3000 ms (badge invisible; quality can still refresh on wake). */
    public static long badgePollMs(boolean screenOn) {
        return screenOn ? 750 : 3000;
    }

    /** Social/chat cycle after resume: deferred so it does not compete with the
     *  enter-app transition (recomposition, image reload, DI hide). Periodic 30 s
     *  cycle unchanged; only the resume kick waits. */
    public static long resumeCycleDelayMs() { return 2500; }

    // ------------------------------------------------------------ AudioTrack buffer
    // Media3 AudioTrackAudioOutputProvider, PCM branch (pre-r15):
    //   bufferBytes = constrain(4 * minBufferSize, 250 ms, 750 ms)  (in bytes)
    // r15 (patch166_perf.py): floor 250 -> 500 ms, ceiling 750 -> 1000 ms.
    // A larger AudioTrack buffer absorbs transient CPU stalls (governor ramp on
    // screen-off, transition bursts) that otherwise underrun into crackle.
    // Cost: DSP/style/EQ changes are heard up to ~0.5 s later (already-buffered
    // audio); pause/seek/volume stay immediate (AudioTrack pause/flush/mixer gain).
    public static final long BUFFER_FLOOR_US_OLD = 250000;
    public static final long BUFFER_CEIL_US_OLD = 750000;
    public static final long BUFFER_FLOOR_US = 500000;
    public static final long BUFFER_CEIL_US = 1000000;

    /** Bytes for a duration: durationUs * sampleRate * bytesPerFrame / 1e6 (provider maths). */
    public static long durationBytes(long durationUs, int sampleRate, int bytesPerFrame) {
        return durationUs * sampleRate * bytesPerFrame / 1000000L;
    }

    /** Provider clamp with the r15 floor/ceiling. */
    public static long audioBufferBytes(int minBufferSize, int sampleRate, int bytesPerFrame) {
        long want = 4L * minBufferSize;
        long floor = durationBytes(BUFFER_FLOOR_US, sampleRate, bytesPerFrame);
        long ceil = durationBytes(BUFFER_CEIL_US, sampleRate, bytesPerFrame);
        return Math.max(floor, Math.min(ceil, want));
    }

    /** Same clamp with the pre-r15 floor/ceiling (for comparison in tests/notes). */
    public static long audioBufferBytesOld(int minBufferSize, int sampleRate, int bytesPerFrame) {
        long want = 4L * minBufferSize;
        long floor = durationBytes(BUFFER_FLOOR_US_OLD, sampleRate, bytesPerFrame);
        long ceil = durationBytes(BUFFER_CEIL_US_OLD, sampleRate, bytesPerFrame);
        return Math.max(floor, Math.min(ceil, want));
    }

    /** Buffered duration in ms for a byte count (0 when format unknown). */
    public static long bufferMs(long bytes, int sampleRate, int bytesPerFrame) {
        if (sampleRate <= 0 || bytesPerFrame <= 0) return 0;
        return bytes * 1000L / ((long) sampleRate * bytesPerFrame);
    }
}
