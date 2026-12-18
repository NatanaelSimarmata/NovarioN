package com.novarion.app.nv;

import java.nio.ByteBuffer;

/** NovarioN 1.22 (vc22) task 3 — JNI entry points of libnvusb (lib151/usb). Loaded lazily; missing ABI -> available() false. */
public final class Nv151UsbN {
    private Nv151UsbN() {}
    private static volatile int state;   // 0 unknown, 1 loaded, -1 failed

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
    /** p = {ep_out, max_packet, interval_us, hs, fb_ep, fb_max, rate, dac_ch, subslot, bits, src_enc, src_ch, gain_q16, ring_ms, prime_ms, dop} */
    static native int nStart(long h, int[] p);
    static native int nWrite(long h, ByteBuffer direct, int pos, int len, int waitMs);
    static native int nWriteA(long h, byte[] a, int off, int len, int waitMs);
    static native int nWriteDop(long h, byte[] a, int off, int len, int waitMs);
    static native void nPause(long h, boolean paused);
    static native void nFlush(long h);
    static native int nDrain(long h, int ms);
    static native void nGain(long h, int q16);
    /** out = {err, underruns, fb_q16, fb_count, ring_ms, running} */
    static native int nStats(long h, int[] out);
    static native void nStop(long h);
    static native void nClose(long h);
}
