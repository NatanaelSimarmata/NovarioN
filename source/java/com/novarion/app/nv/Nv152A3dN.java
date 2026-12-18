package com.novarion.app.nv;

import java.nio.ByteBuffer;

/** NovarioN 1.23 (vc23) C15 — JNI entry points of libnva3d (lib152/a3d). Loaded lazily; missing ABI -> available() false. */
public final class Nv152A3dN {
    private Nv152A3dN() {}
    private static volatile int state;   // 0 unknown, 1 loaded, -1 failed

    public static boolean available() {
        if (state == 0) {
            synchronized (Nv152A3dN.class) {
                if (state == 0) {
                    try { System.loadLibrary("nva3d"); state = 1; } catch (Throwable t) { state = -1; }
                }
            }
        }
        return state == 1;
    }
    static boolean failed() { return state == -1; }

    /** engine 0 Resonance, 1 OpenAL Soft, 2 Steam Audio (libphonon, dlopen). 0 = could not start. Slow: never on the audio thread. */
    static native long nCreate(int rate, int engine);
    static native void nDestroy(long h);
    static native void nReset(long h);
    /** Direct buffers, byte positions, stereo frames, enc 2 (PCM16) / 4 (float), output gain ramp g0 -> g1. Returns frames or -1. */
    static native int nProcess(long h, ByteBuffer in, int inPos, ByteBuffer out, int outPos, int frames, int enc, float g0, float g1);
    /** out = {engine status, glitches, level gain*1000, limiter min*1000, latency frames, ok} */
    static native void nInfo(long h, int[] out);
    /** 249: Steam Audio support in this libnva3d build: packed version (major<<16|minor<<8|patch), 0 = absent.
     *  Guards against an old libnva3d silently rendering Resonance under the Amura name. PUBLIC (smali-safe). */
    public static native int nSteamVersion();
    /** 249: custom HRTF (.sofa) file for the Steam engine, or null for the built-in HRTF. PUBLIC (smali-safe). */
    public static native void nSetSofaPath(String path);
}
