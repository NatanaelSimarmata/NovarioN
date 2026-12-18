package com.novarion.app.nv;

import java.nio.ByteBuffer;


public final class Nv152A3dN {
    private Nv152A3dN() {}
    private static volatile int state;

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


    static native long nCreate(int rate, int engine);
    static native void nDestroy(long h);
    static native void nReset(long h);

    static native int nProcess(long h, ByteBuffer in, int inPos, ByteBuffer out, int outPos, int frames, int enc, float g0, float g1);

    static native void nInfo(long h, int[] out);


    public static native int nSteamVersion();

    public static native void nSetSofaPath(String path);
}
