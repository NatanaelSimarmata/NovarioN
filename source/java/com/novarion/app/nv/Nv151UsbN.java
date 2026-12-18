package com.novarion.app.nv;

import java.nio.ByteBuffer;


public final class Nv151UsbN {
    private Nv151UsbN() {}
    private static volatile int state;

    static boolean available() {
        if (state == 0) {
            synchronized (Nv151UsbN.class) {
                if (state == 0) {
                    try { System.loadLibrary("nvusb"); state = 1; } catch (Throwable t) { state = -1; }
                }
            }
        }
        return state == 1;
    }

    static native long nOpen(int fd);
    static native int nSpeed(long h);

    static native int nStart(long h, int[] p);
    static native int nWrite(long h, ByteBuffer direct, int pos, int len, int waitMs);
    static native int nWriteA(long h, byte[] a, int off, int len, int waitMs);
    static native int nWriteDop(long h, byte[] a, int off, int len, int waitMs);
    static native void nPause(long h, boolean paused);
    static native void nFlush(long h);
    static native int nDrain(long h, int ms);
    static native void nGain(long h, int q16);

    static native int nStats(long h, int[] out);
    static native void nStop(long h);
    static native void nClose(long h);
}
