package com.novarion.app.nv;

import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.util.Log;
import java.nio.ByteBuffer;


public final class Nv242Aaudio {
    private Nv242Aaudio() {}
    static final String TAG = "Nv242Aaudio";

    static final int R_IDLE = 0, R_OK = 1, R_NOLIB = 2, R_SHARED = 3, R_RATE = 4, R_FAIL = 5, R_OFF = 6, R_ROUTE = 7;
    static volatile boolean engaged;
    static volatile int lastReason = R_IDLE;
    static volatile int curRate, curCh, curEnc, curDevice;
    static volatile int bufCapacity, bufSize, burst, xruns;
    static volatile int perfMode = -1;
    static volatile int reqDevice;
    static volatile long framesWritten, tsFrames;
    static int writeCount;
    static long handle;
    static volatile boolean libTried, libOk;
    static volatile String diag = "";
    static volatile int diagRouteType = -1;
    static int generation;
    static boolean retryArmed;

    static native boolean nAvailable();
    static native long nOpen(int rate, int channels, int format, int deviceId);
    static native void nInfo(long handle, int[] out);
    static native int nWrite(long handle, ByteBuffer buf, int pos, int frames);
    static native void nClose(long handle);
    static native void nStats(long handle, long[] out);
    static native int nSetBuffer(long handle, int frames);

    static synchronized boolean load() {
        if (libTried) return libOk;
        libTried = true;
        try {
            System.loadLibrary("nvaaudio");
            libOk = nAvailable();
        } catch (Throwable t) {
            libOk = false;
            Log.w(TAG, "lib " + t.getClass().getSimpleName());
        }
        return libOk;
    }


    static boolean wanted() {
        try {
            return Nv148Bp.onCache
                    && Nv172BitPerfectPipeline.mode() == Nv172BitPerfectPure.MODE_AAUDIO;
        } catch (Throwable t) { return false; }
    }

    static int aaudioFormat(int enc) { return enc == 2 ? 1 : enc == 4 ? 2 : 0; }


    static int usbDeviceId() {
        try {
            Context c = NvCtx.ctx();
            if (c == null) return 0;
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return 0;
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                int ty = d.getType();
                if (ty == AudioDeviceInfo.TYPE_USB_DEVICE || ty == AudioDeviceInfo.TYPE_USB_HEADSET)
                    return d.getId();
            }
        } catch (Throwable ignored) {}
        return 0;
    }


    static int[] routeDevice() {
        try {
            Context c = NvCtx.ctx();
            if (c == null) return new int[]{0, -1};
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return new int[]{0, -1};
            AudioDeviceInfo[] devs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
            for (AudioDeviceInfo d : devs) {
                int ty = d.getType();
                if (ty == AudioDeviceInfo.TYPE_USB_DEVICE || ty == AudioDeviceInfo.TYPE_USB_HEADSET)
                    return new int[]{d.getId(), ty};
            }
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                try {
                    android.media.AudioAttributes attrs = new android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build();
                    java.lang.reflect.Method m = AudioManager.class.getMethod(
                            "getAudioDevicesForAttributes", android.media.AudioAttributes.class);
                    Object res = m.invoke(am, attrs);
                    if (res instanceof java.util.List && !((java.util.List) res).isEmpty()) {
                        AudioDeviceInfo d = (AudioDeviceInfo) ((java.util.List) res).get(0);
                        return new int[]{d.getId(), d.getType()};
                    }
                } catch (Throwable ignored) {}
            }
            int[] types = new int[devs.length];
            for (int i = 0; i < devs.length; i++) types[i] = devs[i].getType();
            int idx = Nv325UltraPure.guessActive(types);
            if (idx >= 0) return new int[]{devs[idx].getId(), devs[idx].getType()};
        } catch (Throwable ignored) {}
        return new int[]{0, -1};
    }


    static int nativeRate() {
        try {
            Context c = NvCtx.ctx();
            if (c == null) return 0;
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            String v = am == null ? null : am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE);
            return v == null ? 0 : Integer.parseInt(v.trim());
        } catch (Throwable t) { return 0; }
    }

    static String fmtName(int fmt) { return fmt == 1 ? "PCM16" : fmt == 2 ? "float" : "fmt" + fmt; }


    static long attempt(int rate, int ch, int fmt, int dev, String label, StringBuilder dg) {
        long h = nOpen(rate, ch, fmt, dev);
        String req = label + " " + rate + "Hz/" + ch + "ch/" + fmtName(fmt) + "/dev" + dev;
        if (h == 0) {
            dg.append(req).append(" -> refused\n");
            if (lastReason != R_SHARED) lastReason = R_FAIL;
            Log.i(TAG, req + " refused");
            return 0;
        }
        int[] info = new int[10];
        nInfo(h, info);
        dg.append(req).append(" -> ")
          .append(info[3] == Nv325UltraPure.AA_SHARING_EXCLUSIVE ? "exclusive" : "shared")
          .append(" ").append(info[0]).append("Hz/").append(info[1]).append("ch/")
          .append(fmtName(info[2])).append("/dev").append(info[4])
          .append("/perf").append(info[9]).append("\n");
        Log.i(TAG, req + " granted sharing=" + info[3] + " " + info[0] + "/" + info[1] + "/" + info[2]);
        if (info[3] != Nv325UltraPure.AA_SHARING_EXCLUSIVE) {
            nClose(h); lastReason = R_SHARED; return 0;
        }
        if (!Nv325UltraPure.aaExactGrant(rate, ch, fmt, info[0], info[1], info[2], info[3])) {
            nClose(h);
            if (lastReason != R_SHARED) lastReason = R_RATE;
            return 0;
        }
        bufCapacity = info[5]; bufSize = info[6]; burst = info[7]; xruns = info[8];
        perfMode = info[9]; curDevice = info[4];
        return h;
    }


    static synchronized void prepare(int rate, int ch, int enc) {
        prepare328(rate, ch, enc, true);
    }

    static synchronized void prepare328(int rate, int ch, int enc, boolean mayRetry) {
        try {
            if (!wanted() || rate <= 0 || ch <= 0 || ch > 2 || aaudioFormat(enc) == 0) {
                closeLocked(R_OFF);
                return;
            }
            int[] route = routeDevice();
            int dev = route[0];

            if (engaged && handle != 0 && rate == curRate && ch == curCh && enc == curEnc
                    && dev == reqDevice) return;
            closeLocked(R_IDLE);
            generation++;
            if (!load()) { lastReason = R_NOLIB; return; }
            diagRouteType = route[1];
            int fmt = aaudioFormat(enc);
            StringBuilder dg = new StringBuilder();
            dg.append("route type ").append(route[1]).append(", song ")
              .append(rate).append("Hz/").append(ch).append("ch/").append(fmtName(fmt)).append("\n");
            long h = attempt(rate, ch, fmt, dev, "exact+route", dg);
            if (h == 0 && dev != 0) h = attempt(rate, ch, fmt, 0, "exact+default", dg);
            if (h == 0) {


                int nr = nativeRate();
                if (Nv325UltraPure.aaNativeProbeDiffers(rate, ch, fmt, nr)) {
                    long ph = attempt(nr, 2, 1, dev, "native-probe", dg);
                    if (ph != 0) {
                        nClose(ph);
                        dg.append("native probe: exclusive granted at device params only; ")
                          .append("song params differ, not engaged (would need conversion)\n");
                        if (lastReason == R_SHARED) lastReason = R_RATE;
                    } else {
                        dg.append("native probe: no exclusive grant on this route even at device params\n");
                    }
                }
                diag = dg.toString().trim();
                Log.i(TAG, "fallback diag:\n" + diag);
                if (mayRetry && !retryArmed) {
                    retryArmed = true;
                    final int gen = generation, r = rate, c2 = ch, e = enc;
                    Thread t = new Thread(new Runnable() { public void run() {
                        try { Thread.sleep(800); } catch (Throwable ignored) {}
                        synchronized (Nv242Aaudio.class) {
                            retryArmed = false;
                            if (gen == generation && !engaged) prepare328(r, c2, e, false);
                        }
                    } }, "nv-oboe-retry");
                    t.setDaemon(true);
                    t.start();
                }
                return;
            }
            handle = h;
            curRate = rate; curCh = ch; curEnc = enc; reqDevice = dev;
            framesWritten = 0; tsFrames = 0; writeCount = 0;
            engaged = true;
            lastReason = R_OK;
            diag = dg.toString().trim();
            Log.i(TAG, "exclusive engaged " + rate + "Hz ch" + ch + " enc" + enc + " dev" + curDevice
                    + " perf" + perfMode + " buf" + bufSize + "/" + bufCapacity + " burst" + burst);
        } catch (Throwable t) {
            Log.w(TAG, "prepare " + t.getClass().getSimpleName());
            closeLocked(R_FAIL);
        }
    }

    static synchronized void closeLocked(int reason) {
        engaged = false;
        generation++;
        if (reason == R_OFF) diag = "";
        if (handle != 0) {
            try { nClose(handle); } catch (Throwable ignored) {}
            handle = 0;
        }
        curRate = curCh = curEnc = curDevice = reqDevice = 0;
        bufCapacity = bufSize = burst = xruns = 0;
        perfMode = -1; framesWritten = 0; tsFrames = 0; writeCount = 0;
        lastReason = reason;
    }

    static void streamReset() { synchronized (Nv242Aaudio.class) { closeLocked(R_IDLE); } }


    static void onModeChanged() {
        if (!wanted()) streamReset();

    }


    static void refreshStats() {
        synchronized (Nv242Aaudio.class) {
            if (!engaged || handle == 0) return;
            try {
                long[] st = new long[8];
                nStats(handle, st);
                int newXruns = (int) st[0];
                if (st[1] > 0) bufSize = (int) st[1];
                if (st[2] > 0) bufCapacity = (int) st[2];
                if (st[3] > 0) burst = (int) st[3];
                perfMode = (int) st[4];
                framesWritten = st[5]; tsFrames = st[6];
                if (newXruns >= 0) {
                    int delta = newXruns - xruns;
                    xruns = newXruns;
                    int want = Nv325UltraPure.aaTuneBuffer(bufSize, burst, bufCapacity, delta);
                    if (want > bufSize) {
                        int got = nSetBuffer(handle, want);
                        if (got > 0) {
                            Log.i(TAG, "xrun +" + delta + " buffer " + bufSize + " -> " + got);
                            bufSize = got;
                        }
                    }
                }
            } catch (Throwable t) { Log.w(TAG, "stats " + t.getClass().getSimpleName()); }
        }
    }


    static double timestampLatencyMs() {
        return Nv325UltraPure.aaTimestampLatencyMs(framesWritten, tsFrames, curRate);
    }


    static int write(ByteBuffer in, int len) {
        long h;
        int ch, enc;
        synchronized (Nv242Aaudio.class) { h = handle; ch = curCh; enc = curEnc; }
        if (!engaged || h == 0 || ch <= 0) return -1;
        int frame = ch * (enc == 2 ? 2 : 4);
        int frames = len / frame;
        if (frames <= 0) return 0;
        try {
            ByteBuffer buf = in;
            int pos = in.position();
            if (!in.isDirect()) {
                buf = ByteBuffer.allocateDirect(len);
                ByteBuffer dup = in.duplicate();
                dup.limit(pos + len);
                buf.put(dup);
                buf.flip();
                pos = 0;
            }
            int w = nWrite(h, buf, pos, frames);
            if (w > 0 && (++writeCount & 63) == 0) refreshStats();
            if (w < 0) {
                Log.w(TAG, "write error " + w + " -> fallback");
                streamReset();
                lastReason = R_FAIL;
                return -1;
            }
            return w * frame;
        } catch (Throwable t) {
            Log.w(TAG, "write " + t.getClass().getSimpleName());
            streamReset();
            lastReason = R_FAIL;
            return -1;
        }
    }

    static String state() {
        if (!engaged) return "";
        refreshStats();
        String s = Nv172BitPerfectPure.formatLabel(curRate, curEnc, curCh);
        s += Nv325UltraPure.aaLowLatencyGranted(perfMode) ? " · low-latency" : " · perf " + perfMode;
        if (bufSize > 0 && curRate > 0)
            s += " · buffer " + bufSize + " frame ("
                    + String.format(java.util.Locale.US, "%.1f", Nv325UltraPure.latencyMs(bufSize, curRate)) + " ms)"
                    + (burst > 0 ? " · burst " + burst : "") + " · xrun " + xruns;
        double lat = timestampLatencyMs();
        if (lat >= 0) s += " · latency ≈" + String.format(java.util.Locale.US, "%.1f", lat) + " ms";
        return s;
    }
}
