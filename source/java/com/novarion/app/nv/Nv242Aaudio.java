package com.novarion.app.nv;

import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.util.Log;
import java.nio.ByteBuffer;

/**
 * NovarioN patch327 — Google Oboe 1.10.0 exclusive low-latency output (libnvaaudio.so, Oboe static-linked).
 * Engaged ONLY when the OS really granted an exclusive stream at the stream's exact rate and
 * format; a silent downgrade to shared mode (common on phones) closes the stream and the UI
 * says fallback — DSP then applies again (Nv172 gate reads `engaged`). Audio reaches here from
 * Nv151UsbTap (last processor): bytes go to AAudio, AudioTrack gets the same count of silence
 * so the player clock/position keep working, exactly like the USB driver path.
 * Honest P: no device here has proven an exclusive grant yet; that needs Nova's phone/DAC test.
 * patch327: real Oboe stream (SharingMode::Exclusive + PerformanceMode::LowLatency,
 * conversion forbidden); granted sharing/perf/rate/format read back from Oboe/OS, live
 * xrun/buffer/timestamp stats, adaptive buffer growth on xrun, reopen on USB route change.
 * Downgrade/refusal closes the stream and falls back to normal Android output.
 * patch328 (Nova phone test 2026-12-18: TECNO LI7 speaker downgraded to shared):
 * root cause in patch327 was a single open attempt with the exact song params and
 * deviceId=0 on non-USB routes, no native-parameter probe, no retry. AAudio MMAP
 * exclusive additionally needs a HAL MMAP profile (typically PCM16/48kHz/stereo)
 * and a shareable dmabuf; many phone HALs never grant it on the speaker route.
 * Now: retry ladder, every attempt Exclusive+LowLatency with conversion forbidden —
 * (1) exact song params + explicit active-route deviceId, (2) exact + default route,
 * (3) native-device probe (device rate/stereo/PCM16, explicit device) to prove
 * whether this route grants exclusive at all, (4) one delayed retry after 800 ms
 * (route/AudioTrack may not be stable at onFlush). Engagement still requires the
 * exact song rate/channels/format; a native-only grant is reported, never relabelled
 * bit-perfect, and the probe stream is closed. Diag per attempt is shown in the
 * Ultra foundation card so the next screenshot proves which step the OS refused.
 */
public final class Nv242Aaudio {
    private Nv242Aaudio() {}
    static final String TAG = "Nv242Aaudio";

    static final int R_IDLE = 0, R_OK = 1, R_NOLIB = 2, R_SHARED = 3, R_RATE = 4, R_FAIL = 5, R_OFF = 6, R_ROUTE = 7;
    static volatile boolean engaged;
    static volatile int lastReason = R_IDLE;
    static volatile int curRate, curCh, curEnc, curDevice;
    static volatile int bufCapacity, bufSize, burst, xruns;   // 243 buffer stats (live since 326)
    static volatile int perfMode = -1;      // 326: AA_PERF_* granted, -1 = OS did not report
    static volatile int reqDevice;          // 326: USB device id asked for (route-change check)
    static volatile long framesWritten, tsFrames;   // 326: timestamp latency inputs
    static int writeCount;                  // guarded by class lock via refreshStats callers
    static long handle;
    static volatile boolean libTried, libOk;
    static volatile String diag = "";        // 328: per-attempt requested->granted, shown in Ultra card
    static volatile int diagRouteType = -1;  // 328: AudioDeviceInfo type of route tried
    static int generation;                   // 328: invalidates delayed retries (class lock)
    static boolean retryArmed;               // 328: one delayed retry per prepare (class lock)

    static native boolean nAvailable();
    static native long nOpen(int rate, int channels, int format, int deviceId);
    static native void nInfo(long handle, int[] out);
    static native int nWrite(long handle, ByteBuffer buf, int pos, int frames);
    static native void nClose(long handle);
    static native void nStats(long handle, long[] out);        // 326
    static native int nSetBuffer(long handle, int frames);     // 326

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

    /** Mode AAudio chosen + bit-perfect switch on. Cheap volatile/pref reads. */
    static boolean wanted() {
        try {
            return Nv148Bp.onCache
                    && Nv172BitPerfectPipeline.mode() == Nv172BitPerfectPure.MODE_AAUDIO;
        } catch (Throwable t) { return false; }
    }

    static int aaudioFormat(int enc) { return enc == 2 ? 1 : enc == 4 ? 2 : 0; }   // PCM16 / float

    /** USB output device id if one is attached (preferred DAC route), else 0 = default route. */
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

    /** 328: explicit active-route output device {id,type}; USB DAC first, then the
     *  OS-reported media route (API 34+), then wired/speaker guess. {0,-1} = default. */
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

    /** 328: native device output rate reported by the OS (usually 48000), 0 = unknown. */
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

    /**
     * 328: one Exclusive+LowLatency open attempt. Returns the handle only on an exact
     * exclusive grant of (rate,ch,fmt); otherwise closes and appends requested->granted
     * to diag. Sets lastReason on failure (R_SHARED wins over R_RATE/R_FAIL).
     */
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

    /**
     * From Nv151UsbTap.onFlush (playback thread, like Nv151Usb.prepare): (re)open the exclusive
     * stream for this format. Any failure leaves engaged=false -> plain Android path + DSP back.
     * 328 retry ladder, see class doc. Engagement = exact song params only.
     */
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
            // same format + same route already engaged -> keep (route-change reopen, 326)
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
                // 328 native probe: does this route grant exclusive at the HAL's own
                // parameters (device rate/stereo/PCM16)? Probe only — closed right
                // after; a native-only grant is evidence, not a bit-perfect claim.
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
        generation++;   // 328: stale delayed retry must not reopen after close/reset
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

    /** Mode/switch changed in settings: drop the stream unless AAudio is still the chosen path. */
    static void onModeChanged() {
        if (!wanted()) streamReset();
        // wanted: the next onFlush/prepare opens it; nothing to force mid-buffer here.
    }

    /**
     * 326: pull live xrun/buffer/perf/timestamp from the OS and grow the buffer by one
     * burst when xruns appeared since the last check (capped at capacity). Called from
     * the write path every 64 writes and from state()/sheet. Never throws.
     */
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

    /** 326: stream latency from AAudio timestamp, ms; -1 = not reported yet. */
    static double timestampLatencyMs() {
        return Nv325UltraPure.aaTimestampLatencyMs(framesWritten, tsFrames, curRate);
    }

    /**
     * Nv151UsbTap: write `len` bytes from in (position untouched). Returns bytes consumed
     * (>=0; 0 = timeout, sink retries) or -1 on failure (caller falls through to Android path).
     */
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
            if (w > 0 && (++writeCount & 63) == 0) refreshStats();   // 326 xrun tuning, ~1/64 writes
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
        refreshStats();   // 326: live numbers, not the frozen open-time snapshot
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
