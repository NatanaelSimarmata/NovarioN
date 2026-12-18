package com.novarion.app.nv;


public final class Nv166PerfPure {
    private Nv166PerfPure() {}


    public static long diTickMs(boolean screenOn, boolean expanded) {
        if (!screenOn) return 1000;
        return expanded ? 250 : 1000;
    }


    public static long lockTickMs(boolean screenOn) {
        return screenOn ? 300 : 700;
    }


    public static long badgePollMs(boolean screenOn) {
        return screenOn ? 750 : 3000;
    }


    public static long resumeCycleDelayMs() { return 2500; }


    public static final long BUFFER_FLOOR_US_OLD = 250000;
    public static final long BUFFER_CEIL_US_OLD = 750000;
    public static final long BUFFER_FLOOR_US = 500000;
    public static final long BUFFER_CEIL_US = 1000000;


    public static long durationBytes(long durationUs, int sampleRate, int bytesPerFrame) {
        return durationUs * sampleRate * bytesPerFrame / 1000000L;
    }


    public static long audioBufferBytes(int minBufferSize, int sampleRate, int bytesPerFrame) {
        long want = 4L * minBufferSize;
        long floor = durationBytes(BUFFER_FLOOR_US, sampleRate, bytesPerFrame);
        long ceil = durationBytes(BUFFER_CEIL_US, sampleRate, bytesPerFrame);
        return Math.max(floor, Math.min(ceil, want));
    }


    public static long audioBufferBytesOld(int minBufferSize, int sampleRate, int bytesPerFrame) {
        long want = 4L * minBufferSize;
        long floor = durationBytes(BUFFER_FLOOR_US_OLD, sampleRate, bytesPerFrame);
        long ceil = durationBytes(BUFFER_CEIL_US_OLD, sampleRate, bytesPerFrame);
        return Math.max(floor, Math.min(ceil, want));
    }


    public static long bufferMs(long bytes, int sampleRate, int bytesPerFrame) {
        if (sampleRate <= 0 || bytesPerFrame <= 0) return 0;
        return bytes * 1000L / ((long) sampleRate * bytesPerFrame);
    }
}
