package com.novarion.app.nv;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.usb.UsbConstants;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbEndpoint;
import android.hardware.usb.UsbInterface;
import android.hardware.usb.UsbManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.media3.exoplayer.ExoPlayerImpl;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * NovarioN 1.22 (vc22) task 3 — "Driver NovarioN": NovarioN's own USB Audio Class 1/2 driver (like BitChord's libbitchord_usb).
 *
 * Volume Suara & Equalizer › Kualitas audio › "Bit-perfect USB DAC" (one row, default OFF) gets a mode line:
 *   [Android 14] = 1.11 vc48 setPreferredMixerAttributes (Nv148Bp)   [Driver NovarioN] = this class.
 * Driver path: UsbManager permission dialog -> openDevice -> raw descriptors (Nv151UsbPure) -> claimInterface(force) on the
 * AudioControl + AudioStreaming interfaces (kernel driver detached = exclusive, Android mixer bypassed, no root, any Android
 * version the app supports) -> alt setting + sample rate (UAC1 endpoint SET_CUR / UAC2 clock source SET_CUR, clock selector)
 * -> libnvusb iso streaming (explicit feedback for async DACs) fed by Nv151UsbTap (last processor of the player chain), which
 * outputs silence to AudioTrack so the player clock / position keep working. DAC hardware volume via the Feature Unit follows
 * Android media volume; DACs without volume control get a software gain (bit-perfect only at full volume).
 * ANY failure (no DAC, permission denied, unsupported descriptors / rate, transfer error, stall) -> engaged=false, interfaces
 * released (Android's own USB audio comes back), the tap passes PCM through again = normal Android path, music keeps playing,
 * short toast. Unplugging the DAC pauses like unplugging any headphones (Android would send AUDIO_BECOMING_NOISY).
 * Native DSD/DoP: libnvusb has a DoP packer (nWriteDop) but the player only delivers PCM (FFmpeg converts DSD -> PCM 24/176.4),
 * so 1.22 plays DSD files as that PCM through the driver.
 */
public final class Nv151Usb {
    private Nv151Usb() {}
    static final String TAG = "Nv151Usb";
    static final String K_MODE = "usb151_mode";   // 0 = Android 14 bit-perfect, 1 = Driver NovarioN
    static final String ACT_PERM = "com.novarion.app.nv.USB151_PERMISSION";
    static final int RING_MS = 400, PRIME_MS = 150, WRITE_WAIT_MS = 20;

    static final int R_IDLE = 0, R_NODAC = 1, R_PERM = 2, R_DENIED = 3, R_UNSUP = 4, R_RATE = 5, R_FAIL = 6, R_OK = 7, R_READY = 8, R_NOLIB = 9;

    static {
        Nv105T.p("usb151_android", "Android 14", "Android 14", "Android 14", "Android 14", "Android 14", "Android 14");
        Nv105T.p("usb151_driver", "Driver NovarioN", "Driver NovarioN", "Driver NovarioN", "Driver NovarioN", "Driver NovarioN", "Driver NovarioN");
        Nv105T.p("usb151_mode", "Mode", "Mode", "Mode", "Mód", "モード", "模式");
        Nv105T.p("usb151_active", "Driver NovarioN · %s · exclusive", "Driver NovarioN · %s · eksklusif", "Driver NovarioN · %s · exclusif", "Driver NovarioN · %s · kizárólagos", "Driver NovarioN · %s · 排他", "Driver NovarioN · %s · 獨佔");
        Nv105T.p("usb151_ready", "Driver NovarioN · starts with the next song", "Driver NovarioN · mulai di lagu berikutnya", "Driver NovarioN · dès le prochain titre", "Driver NovarioN · a következő dalnál indul", "Driver NovarioN · 次の曲から", "Driver NovarioN · 從下一首開始");
        Nv105T.p("usb151_perm", "Allow USB access in the dialog", "Izinkan akses USB di dialog", "Autorisez l'accès USB dans la fenêtre", "Engedélyezd az USB-hozzáférést", "ダイアログで USB アクセスを許可", "請在對話框允許 USB 存取");
        Nv105T.p("usb151_denied", "USB access denied · normal audio", "Akses USB ditolak · audio biasa", "Accès USB refusé · audio normal", "USB-hozzáférés megtagadva · normál hang", "USB アクセス拒否 · 通常の音声", "USB 存取被拒 · 一般音訊");
        Nv105T.p("usb151_unsup", "This DAC isn't supported by the driver · normal audio", "DAC ini tidak didukung driver · audio biasa", "DAC non pris en charge par le pilote · audio normal", "Ezt a DAC-ot a driver nem támogatja · normál hang", "この DAC はドライバー非対応 · 通常の音声", "驅動不支援此 DAC · 一般音訊");
        Nv105T.p("usb151_rate", "DAC can't play %s · normal audio", "DAC tidak bisa memutar %s · audio biasa", "Le DAC ne lit pas %s · audio normal", "A DAC nem tud %s-et · normál hang", "DAC は %s 非対応 · 通常の音声", "DAC 無法播放 %s · 一般音訊");
        Nv105T.p("usb151_fail", "USB driver stopped · normal audio continues", "Driver USB berhenti · audio biasa berlanjut", "Pilote USB arrêté · l'audio normal continue", "USB driver leállt · normál hang folytatódik", "USB ドライバー停止 · 通常の音声で継続", "USB 驅動已停止 · 改用一般音訊");
        Nv105T.p("usb151_unplug", "USB DAC unplugged · paused", "USB DAC dicabut · dijeda", "DAC USB débranché · en pause", "USB DAC kihúzva · szünet", "USB DAC が外れました · 一時停止", "USB DAC 已拔除 · 已暫停");
        Nv105T.p("usb151_nolib", "Driver not available on this phone", "Driver tidak tersedia di HP ini", "Pilote indisponible sur ce téléphone", "A driver nem érhető el ezen a telefonon", "この端末ではドライバーを使えません", "此手機無法使用驅動");
        Nv105T.p("usb151_hw", "DAC volume", "volume DAC", "volume DAC", "DAC hangerő", "DAC 音量", "DAC 音量");
        Nv105T.p("usb151_sw", "software volume", "volume software", "volume logiciel", "szoftveres hangerő", "ソフト音量", "軟體音量");
        Nv105T.p("usb151_note", "Driver NovarioN talks to the DAC directly (exclusive, also below Android 14). Volume buttons control the DAC. Experimental: if anything fails, normal audio takes over.",
                "Driver NovarioN bicara langsung ke DAC (eksklusif, juga di bawah Android 14). Tombol volume mengatur DAC. Eksperimental: kalau gagal, audio biasa langsung mengambil alih.",
                "Driver NovarioN parle directement au DAC (exclusif, aussi sous Android 14). Les touches de volume règlent le DAC. Expérimental : en cas d'échec, l'audio normal reprend.",
                "A Driver NovarioN közvetlenül a DAC-cal beszél (kizárólagos, Android 14 alatt is). A hangerőgombok a DAC-ot állítják. Kísérleti: hiba esetén a normál hang veszi át.",
                "Driver NovarioN は DAC と直接通信します（排他、Android 14 未満も可）。音量ボタンで DAC を調整。試験的：失敗時は通常の音声に切り替わります。",
                "Driver NovarioN 直接與 DAC 通訊（獨佔，Android 14 以下也可）。音量鍵控制 DAC。實驗性：失敗時自動改用一般音訊。");
    }

    static String t(String k) { return Nv105T.t(k); }

    // ------------------------------------------------------------------ state
    static volatile Context app;
    /** true while the native stream runs for the current format: the tap sends PCM to the DAC (read on the audio thread). */
    public static volatile boolean engaged;
    static volatile int modeCache = -1;
    static volatile int lastReason = R_IDLE;
    static volatile String label = "";
    static volatile long zeroUntil, muteNoisyUntil;
    static volatile boolean streaming;   // engaged + a song is flowing (for unplug -> pause)

    static final Object LOCK = new Object();   // device / stream setup
    static final Object IO = new Object();     // native handle lifetime vs. nWrite
    static UsbDevice dev;
    static UsbDeviceConnection conn;
    static Nv151UsbPure.Dev desc;
    static UsbInterface acIntf, asIdle;
    static long h;
    static int speed = -1;
    static Nv151UsbPure.Alt alt;
    static int curRate, curCh, curEnc;
    static final Map<Integer, int[]> ranges = new HashMap<>();
    static Nv151UsbPure.Ent fu;
    static int[] volCh = new int[0];
    static int volMin, volMax, lastVolIdx = -2;
    static boolean hwVol, hwMute;
    static int failCount; static String failDev;
    static final Set<Integer> toastedRates = new HashSet<>();
    static byte[] scratch;

    static HandlerThread wt; static Handler wh;
    static Handler worker() {
        if (wh == null) synchronized (Nv151Usb.class) {
            if (wh == null) { wt = new HandlerThread("nv151usb"); wt.start(); wh = new Handler(wt.getLooper()); }
        }
        return wh;
    }

    static SharedPreferences sp() { try { return NvCtx.prefs(); } catch (Throwable t) { return null; } }
    static Context ctx() { Context c = app; if (c == null) try { c = NvCtx.ctx(); } catch (Throwable ignored) {} return c; }
    static UsbManager um() { Context c = ctx(); return c == null ? null : (UsbManager) c.getSystemService(Context.USB_SERVICE); }

    static int mode() {
        int m = modeCache;
        if (m < 0) { SharedPreferences p = sp(); m = p == null ? 0 : p.getInt(K_MODE, 0); modeCache = m; }
        return m;
    }

    static void setMode(int m) {
        SharedPreferences p = sp(); if (p != null) p.edit().putInt(K_MODE, m).apply();
        modeCache = m;
        if (m != 1) worker().post(new Runnable() { public void run() { release(false); Nv148Bp.apply(); } });
        else { Nv148Bp.apply(); worker().post(new Runnable() { public void run() { askIfNeeded(); } }); }
    }

    /** Audio thread: the switch is on and the driver mode is chosen (cheap: volatile reads). */
    static boolean wanted() { return Nv148Bp.onCache && mode() == 1; }

    // ------------------------------------------------------------------ device discovery / permission
    static boolean isDac(UsbDevice d) {
        try {
            for (int i = 0; i < d.getInterfaceCount(); i++) {
                UsbInterface f = d.getInterface(i);
                if (f.getInterfaceClass() != UsbConstants.USB_CLASS_AUDIO || f.getInterfaceSubclass() != 2) continue;
                for (int e = 0; e < f.getEndpointCount(); e++) {
                    UsbEndpoint ep = f.getEndpoint(e);
                    if (ep.getType() == UsbConstants.USB_ENDPOINT_XFER_ISOC && ep.getDirection() == UsbConstants.USB_DIR_OUT) return true;
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    static UsbDevice findDac() {
        try {
            UsbManager m = um(); if (m == null) return null;
            // 1.20 task 242: honour the chosen DAC (vid:pid) when it is attached;
            // if the chosen one is absent, fall back to the first DAC as before.
            String pref = "";
            try { pref = Nv242Audio.dacPref(); } catch (Throwable ignored) {}
            UsbDevice first = null;
            for (UsbDevice d : m.getDeviceList().values()) {
                if (!isDac(d)) continue;
                if (pref.length() > 0 && pref.equals(d.getVendorId() + ":" + d.getProductId())) return d;
                if (first == null) first = d;
            }
            return first;
        } catch (Throwable ignored) {}
        return null;
    }

    /** Settings: a USB audio device is attached (the driver could be used). */
    static boolean dacPresent() { return findDac() != null; }

    static long lastAsk; static String lastAskDev;
    static void requestPermission(UsbDevice d) {
        try {
            long now = SystemClock.elapsedRealtime();
            if (d.getDeviceName().equals(lastAskDev) && now - lastAsk < 15000) return;   // one dialog at a time
            lastAsk = now; lastAskDev = d.getDeviceName();
            Context c = ctx();
            Intent i = new Intent(ACT_PERM).setPackage(c.getPackageName());
            PendingIntent pi = PendingIntent.getBroadcast(c, 151, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            um().requestPermission(d, pi);   // result: we re-check hasPermission() in the receiver (no extras needed)
            lastReason = R_PERM;
        } catch (Throwable t) { Log.w(TAG, "perm " + t); lastReason = R_DENIED; }
    }

    /** Worker: if the driver is wanted and a DAC without permission is attached, show the system dialog. */
    static void askIfNeeded() {
        if (!wanted()) return;
        UsbDevice d = findDac();
        if (d == null) { lastReason = R_NODAC; return; }
        try { if (!um().hasPermission(d)) { final UsbDevice dd = d; NvUtil.MAIN.post(new Runnable() { public void run() { requestPermission(dd); } }); } else if (!engaged) lastReason = R_READY; }
        catch (Throwable ignored) {}
    }

    static final BroadcastReceiver RX = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            final String a = i.getAction();
            final UsbDevice d = i.getParcelableExtra(UsbManager.EXTRA_DEVICE);
            worker().post(new Runnable() { public void run() {
                try {
                    if (ACT_PERM.equals(a)) {
                        UsbDevice x = findDac();
                        boolean ok = x != null && um().hasPermission(x);
                        lastReason = ok ? R_READY : R_DENIED;
                        if (!ok && wanted()) toast(t("usb151_denied"));
                    } else if (UsbManager.ACTION_USB_DEVICE_ATTACHED.equals(a)) {
                        if (d != null && isDac(d)) { failCount = 0; askIfNeeded(); }
                    } else if (UsbManager.ACTION_USB_DEVICE_DETACHED.equals(a)) {
                        if (d != null && dev != null && d.getDeviceName().equals(dev.getDeviceName())) unplugged();
                        else if (findDac() == null && lastReason != R_IDLE) lastReason = R_NODAC;
                    }
                } catch (Throwable t) { Log.w(TAG, "rx " + t); }
            } });
        }
    };

    /** From Nv148Bp.init (Nv105.init): receivers. Never throws. */
    static void init(Context c) {
        if (app != null || c == null) return;
        app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        try {
            IntentFilter f = new IntentFilter();
            f.addAction(ACT_PERM);
            f.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);
            f.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
            if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(RX, f, 4 /* Context.RECEIVER_NOT_EXPORTED */);
            else app.registerReceiver(RX, f);
        } catch (Throwable t) { Log.w(TAG, "init " + t); }
    }

    /** From Nv148Bp's AudioDeviceCallback: Android's own USB output is back after a fallback -> stop silencing AudioTrack. */
    static void onUsbAudioAdded() { zeroUntil = 0; }

    /** AudioBecomingNoisyReceiver hook (patch151_usb.py): our own claim / release makes Android see the DAC vanish — not a real unplug. */
    public static boolean muteNoisy() {
        return engaged || SystemClock.elapsedRealtime() < muteNoisyUntil;
    }

    // ------------------------------------------------------------------ open / configure (LOCK held)
    static UsbInterface intf(UsbDevice d, int id, int altSetting) {
        for (int i = 0; i < d.getInterfaceCount(); i++) {
            UsbInterface f = d.getInterface(i);
            if (f.getId() == id && f.getAlternateSetting() == altSetting) return f;
        }
        return null;
    }

    static boolean ensureOpen() {
        UsbDevice d = findDac();
        if (d == null) { if (conn != null) release(false); lastReason = R_NODAC; return false; }
        UsbManager m = um();
        if (!m.hasPermission(d)) {
            final UsbDevice dd = d;
            NvUtil.MAIN.post(new Runnable() { public void run() { requestPermission(dd); } });
            return false;
        }
        if (conn != null && dev != null && dev.getDeviceName().equals(d.getDeviceName())) return true;
        if (conn != null) release(false);
        if (d.getDeviceName().equals(failDev) && failCount >= 3) return false;   // this DAC failed 3x: Android path until replug
        if (!Nv151UsbN.available()) { lastReason = R_NOLIB; return false; }
        UsbDeviceConnection c = m.openDevice(d);
        if (c == null) { lastReason = R_FAIL; return false; }
        Nv151UsbPure.Dev ds = Nv151UsbPure.parse(c.getRawDescriptors());
        if (ds.ok()) {   // keep only the first playback interface
            int ifn = ds.alts.get(0).ifnum;
            for (Iterator<Nv151UsbPure.Alt> it = ds.alts.iterator(); it.hasNext(); ) if (it.next().ifnum != ifn) it.remove();
        }
        UsbInterface ac = ds.ok() ? intf(d, ds.acIf, 0) : null, as0 = ds.ok() ? intf(d, ds.alts.get(0).ifnum, 0) : null;
        if (!ds.ok() || ac == null || as0 == null) { c.close(); lastReason = R_UNSUP; Log.i(TAG, "unsupported " + (ds.ok() ? "intf" : "desc")); return false; }
        muteNoisyUntil = SystemClock.elapsedRealtime() + 4000;
        if (!c.claimInterface(ac, true) || !c.claimInterface(as0, true)) {
            try { c.releaseInterface(ac); c.releaseInterface(as0); } catch (Throwable ignored) {}
            c.close(); lastReason = R_FAIL; Log.i(TAG, "claim refused"); return false;
        }
        long hh = Nv151UsbN.nOpen(c.getFileDescriptor());
        if (hh == 0) { try { c.releaseInterface(as0); c.releaseInterface(ac); } catch (Throwable ignored) {} c.close(); lastReason = R_FAIL; return false; }
        dev = d; conn = c; desc = ds; acIntf = ac; asIdle = as0;
        synchronized (IO) { h = hh; }
        speed = Nv151UsbN.nSpeed(hh);
        ranges.clear();
        c.setInterface(as0);
        initVolume();
        Log.i(TAG, "open " + Integer.toHexString(ds.vid) + ":" + Integer.toHexString(ds.pid) + " uac" + ds.uac + " speed " + speed + " alts " + ds.alts + " hwVol " + hwVol);
        return true;
    }

    static int ct(int type, int req, int value, int index, byte[] buf, int len) {
        try { return conn.controlTransfer(type, req, value, index, buf, len, 400); } catch (Throwable t) { return -1; }
    }

    static int[] clockRanges(int clock) {
        int[] r = ranges.get(clock);
        if (r != null) return r.length == 0 ? null : r;
        byte[] b = new byte[2];
        int idx = (clock << 8) | desc.acIf;
        int[] out = null;
        if (ct(0xA1, 0x02, 0x0100, idx, b, 2) == 2) {
            int n = Math.min((b[0] & 0xFF) | ((b[1] & 0xFF) << 8), 64);
            if (n > 0) {
                byte[] f = new byte[2 + 12 * n];
                int got = ct(0xA1, 0x02, 0x0100, idx, f, f.length);
                if (got >= 14) out = Nv151UsbPure.parseRange(f, got);
            }
        }
        ranges.put(clock, out == null ? new int[0] : out);
        return out;
    }

    static boolean setClock(Nv151UsbPure.Alt a, int rate) {
        List<Integer> srcs = Nv151UsbPure.clockSources(desc, a);
        if (srcs.isEmpty()) return false;
        int sel = Nv151UsbPure.clockSelector(desc, a);
        int pick = -1;
        for (int k = 0; k < srcs.size() && pick < 0; k++) {
            int[] r = clockRanges(srcs.get(k));
            if (r == null || Nv151UsbPure.inRanges(r, rate)) pick = k;
        }
        if (pick < 0) return false;
        if (sel >= 0 && srcs.size() > 1) ct(0x21, 0x01, 0x0100, (sel << 8) | desc.acIf, new byte[]{(byte) (pick + 1)}, 1);
        int clk = srcs.get(pick);
        byte[] v = {(byte) rate, (byte) (rate >> 8), (byte) (rate >> 16), (byte) (rate >> 24)};
        int w = ct(0x21, 0x01, 0x0100, (clk << 8) | desc.acIf, v, 4);
        byte[] g = new byte[4];
        if (ct(0xA1, 0x01, 0x0100, (clk << 8) | desc.acIf, g, 4) == 4) {
            int cur = (g[0] & 0xFF) | ((g[1] & 0xFF) << 8) | ((g[2] & 0xFF) << 16) | ((g[3] & 0xFF) << 24);
            if (cur != rate) { Log.i(TAG, "clock reports " + cur + " for " + rate); return false; }
            return true;
        }
        return w == 4;   // fixed clocks may refuse SET_CUR; then GET_CUR decided above
    }

    static void setEpRate(Nv151UsbPure.Alt a, int rate) {
        byte[] v = {(byte) rate, (byte) (rate >> 8), (byte) (rate >> 16)};
        int r = ct(0x22, 0x01, 0x0100, a.epOut, v, 3);
        if (r != 3 && (a.rates.length > 1 || a.rmin > 0)) Log.i(TAG, "uac1 SET_CUR rate " + r);
    }

    // ------------------------------------------------------------------ volume
    static void initVolume() {
        hwVol = false; hwMute = false; volCh = new int[0]; lastVolIdx = -2;
        try {
            fu = Nv151UsbPure.volumeUnit(desc, desc.alts.get(0));
            volCh = Nv151UsbPure.volumeChannels(desc, fu);
            if (volCh.length == 0) return;
            int idx = (fu.id << 8) | desc.acIf, wv = 0x0200 | volCh[0];
            byte[] b = new byte[8];
            if (desc.uac == 2) {
                if (ct(0xA1, 0x02, wv, idx, b, 8) >= 8) { volMin = (short) ((b[2] & 0xFF) | (b[3] << 8)); volMax = (short) ((b[4] & 0xFF) | (b[5] << 8)); }
                else return;
            } else {
                if (ct(0xA1, 0x82, wv, idx, b, 2) != 2) return;
                volMin = (short) ((b[0] & 0xFF) | (b[1] << 8));
                if (ct(0xA1, 0x83, wv, idx, b, 2) != 2) return;
                volMax = (short) ((b[0] & 0xFF) | (b[1] << 8));
            }
            if (volMax <= volMin) return;
            hwVol = true;
            hwMute = Nv151UsbPure.hasMute(desc, fu);
        } catch (Throwable t) { hwVol = false; }
    }

    /** LOCK held. Applies Android media volume (index/max) to the DAC (Feature Unit) or as software gain. */
    static void applyVolume(int index, int max) {
        if (index == lastVolIdx || conn == null) return;
        lastVolIdx = index;
        if (hwVol) {
            int v = Nv151UsbPure.volume256(index, max, volMin, volMax);
            int idx = (fu.id << 8) | desc.acIf;
            boolean mute = v == Integer.MIN_VALUE;
            if (mute) v = volMin;
            for (int c : volCh) ct(0x21, 0x01, 0x0200 | c, idx, new byte[]{(byte) v, (byte) (v >> 8)}, 2);
            if (hwMute) ct(0x21, 0x01, 0x0100, idx, new byte[]{(byte) (mute ? 1 : 0)}, 1);
            synchronized (IO) { if (h != 0) Nv151UsbN.nGain(h, 65536); }
        } else {
            synchronized (IO) { if (h != 0) Nv151UsbN.nGain(h, Nv151UsbPure.gainQ16(index, max)); }
        }
    }

    static int[] mediaVolume() {
        try {
            AudioManager a = (AudioManager) ctx().getSystemService(Context.AUDIO_SERVICE);
            return new int[]{a.getStreamVolume(AudioManager.STREAM_MUSIC), a.getStreamMaxVolume(AudioManager.STREAM_MUSIC)};
        } catch (Throwable t) { return new int[]{1, 1}; }
    }

    // ------------------------------------------------------------------ stream (called by Nv151UsbTap on the playback thread)
    /**
     * Tap.onFlush: the format of the audio that follows. Same format while running = seek -> drop queued audio. New format ->
     * play out the previous song's tail, pick alt / rate, restart. Returns engaged. Never throws.
     */
    static boolean prepare(int rate, int ch, int enc) {
        synchronized (LOCK) {
            try {
                if (!wanted()) { if (conn != null) release(false); return false; }
                if (engaged && h != 0 && rate == curRate && ch == curCh && enc == curEnc) {
                    synchronized (IO) { Nv151UsbN.nFlush(h); }
                    return true;
                }
                int bits = Nv151UsbPure.srcBits(enc);
                if (bits == 0 || rate <= 0) return false;
                if (!ensureOpen()) return false;
                if (engaged) { int left; synchronized (IO) { left = Nv151UsbN.nDrain(h, RING_MS + 100); } stopStream(); if (left > 0) Log.i(TAG, "tail cut " + left); }
                int[] r2 = null;
                if (desc.uac == 2) {
                    List<Integer> srcs = Nv151UsbPure.clockSources(desc, desc.alts.get(0));
                    for (int s : srcs) { int[] rr = clockRanges(s); if (rr == null) { r2 = null; break; } r2 = merge(r2, rr); }
                }
                Nv151UsbPure.Alt a = Nv151UsbPure.choose(desc, rate, bits, ch, speed, r2);
                if (a == null) {
                    lastReason = Nv151UsbPure.rawDsd(desc) != null || !desc.alts.isEmpty() ? R_RATE : R_UNSUP;
                    if (toastedRates.add(rate)) toast(t("usb151_rate").replace("%s", Nv148BpPure.khz(rate)));
                    release(false);   // give the DAC back to Android for this song
                    return false;
                }
                UsbInterface ai = intf(dev, a.ifnum, a.alt);
                if (ai == null) { lastReason = R_UNSUP; release(false); return false; }
                conn.setInterface(asIdle);
                if (desc.uac == 2 && !setClock(a, rate)) {
                    lastReason = R_RATE;
                    if (toastedRates.add(rate)) toast(t("usb151_rate").replace("%s", Nv148BpPure.khz(rate)));
                    release(false); return false;
                }
                if (!conn.setInterface(ai)) { fail(R_FAIL, "setInterface"); return false; }
                if (desc.uac == 1) setEpRate(a, rate);
                boolean hs = Nv151UsbPure.isHs(speed, a.uac);
                int ivl = Nv151UsbPure.intervalUs(speed, a.uac, a.epInterval);
                int fbEp = a.fbEp >= 0 && a.sync() == Nv151UsbPure.SYNC_ASYNC ? (a.fbEp & 0x0F) : 0;
                int[] p = {a.epOut, a.epMax, ivl, hs ? 1 : 0, fbEp, a.fbMax, rate, a.ch, a.subslot, a.bits, enc, ch, 65536, RING_MS, PRIME_MS, 0};
                int st;
                synchronized (IO) { st = Nv151UsbN.nStart(h, p); }
                if (st != 0) { fail(R_FAIL, "start " + st); return false; }
                alt = a; curRate = rate; curCh = ch; curEnc = enc;
                lastVolIdx = -2;
                int[] mv = mediaVolume();
                applyVolume(mv[0], mv[1]);
                label = Nv151UsbPure.label(rate, a);
                lastReason = R_OK;
                engaged = true; streaming = true;
                zeroUntil = 0;
                Log.i(TAG, "stream " + label + " via " + a + " ivl " + ivl + "us fb " + fbEp);
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    try { Nv148Bp.apply(); } catch (Throwable ignored) {}
                    try { Nv119Menu.applyParams(); } catch (Throwable ignored) {}
                    startWatch();
                } });
                return true;
            } catch (Throwable t) {
                Log.w(TAG, "prepare " + t);
                fail(R_FAIL, "prepare " + t.getClass().getSimpleName());
                return false;
            }
        }
    }

    static int[] merge(int[] a, int[] b) {
        if (a == null) return b;
        int[] r = new int[a.length + b.length];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
    }

    /** Tap.queueInput: bytes consumed (0 = ring full, try later) or -1 = the driver failed (tap passes PCM through). */
    static int write(ByteBuffer in, int len) {
        int r;
        synchronized (IO) {
            if (!engaged || h == 0) return -1;
            if (in.isDirect()) r = Nv151UsbN.nWrite(h, in, in.position(), len, WRITE_WAIT_MS);
            else {
                byte[] s = scratch;
                if (s == null || s.length < len) scratch = s = new byte[Math.max(len, 16384)];
                int pos = in.position();
                in.get(s, 0, len);
                in.position(pos);
                r = Nv151UsbN.nWriteA(h, s, 0, len, WRITE_WAIT_MS);
            }
        }
        if (r < 0) {
            final int e = -r;
            engaged = false;
            worker().post(new Runnable() { public void run() {
                synchronized (LOCK) { if (e == 19 /* ENODEV */) unplugged(); else fail(R_FAIL, "stream errno " + e); }
            } });
            return -1;
        }
        return r;
    }

    /** Tap: after a failure keep AudioTrack silent until Android's USB output is back (max 2.5 s) — no speaker blast. */
    static boolean zeroing() { return zeroUntil != 0 && SystemClock.elapsedRealtime() < zeroUntil; }

    /** Tap.onReset (player released / sink reset): stop streaming; give the DAC back if nothing restarts within 5 s. */
    static void streamReset() {
        worker().post(new Runnable() { public void run() {
            synchronized (LOCK) { if (engaged) { stopStream(); } }
        } });
        worker().postDelayed(new Runnable() { public void run() {
            synchronized (LOCK) { if (!engaged && conn != null) release(false); }
        } }, 5000);
    }

    /** LOCK held. Stops the native stream, keeps the claim. */
    static void stopStream() {
        engaged = false; streaming = false;
        synchronized (IO) { if (h != 0) Nv151UsbN.nStop(h); }
        try { if (conn != null && asIdle != null) conn.setInterface(asIdle); } catch (Throwable ignored) {}
        curRate = 0;
    }

    /** LOCK held (or worker). Releases everything; Android re-attaches its own USB audio driver on releaseInterface. */
    static void release(boolean gone) {
        engaged = false; streaming = false;
        stopWatch();
        long hh;
        synchronized (IO) { hh = h; h = 0; }
        if (hh != 0) { try { Nv151UsbN.nStop(hh); Nv151UsbN.nClose(hh); } catch (Throwable ignored) {} }
        UsbDeviceConnection c = conn;
        conn = null;
        if (c != null) {
            muteNoisyUntil = SystemClock.elapsedRealtime() + 4000;
            if (!gone) {
                try { if (asIdle != null) c.setInterface(asIdle); } catch (Throwable ignored) {}
                try { if (asIdle != null) c.releaseInterface(asIdle); } catch (Throwable ignored) {}
                try { if (acIntf != null) c.releaseInterface(acIntf); } catch (Throwable ignored) {}
            }
            try { c.close(); } catch (Throwable ignored) {}
        }
        dev = null; desc = null; acIntf = null; asIdle = null; alt = null; curRate = 0;
        NvUtil.MAIN.post(new Runnable() { public void run() { try { Nv119Menu.applyParams(); } catch (Throwable ignored) {} } });
    }

    /** Any driver failure -> Android path, music continues. */
    static void fail(int reason, String why) {
        boolean was = engaged || conn != null;
        Log.w(TAG, "fail " + why);
        String dn = dev != null ? dev.getDeviceName() : null;
        if (dn != null) { if (dn.equals(failDev)) failCount++; else { failDev = dn; failCount = 1; } }
        zeroUntil = SystemClock.elapsedRealtime() + 2500;
        release(false);
        lastReason = reason;
        if (was) toast(t("usb151_fail"));
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() { try { Nv148Bp.apply(); } catch (Throwable ignored) {} } }, 1500);
    }

    /** DAC unplugged while the driver had it: release, pause like any headphone unplug. */
    static void unplugged() {
        boolean was = streaming || engaged;
        zeroUntil = 0;
        release(true);
        lastReason = R_NODAC;
        failCount = 0;
        if (was) {
            NvUtil.MAIN.post(new Runnable() { public void run() {
                try { ExoPlayerImpl p = Nv119Menu.player(); if (p != null && p.getPlayWhenReady()) p.pause(); } catch (Throwable ignored) {}
            } });
            toast(t("usb151_unplug"));
        }
    }

    // ------------------------------------------------------------------ watcher (main thread): pause, volume, idle release, errors
    static final int[] stats = new int[6];
    static long pausedSince;
    static boolean lastPaused;
    static final Runnable WATCH = new Runnable() { public void run() {
        if (!engaged) return;
        try {
            ExoPlayerImpl p = Nv119Menu.player();
            int ps = p == null ? 1 : p.getPlaybackState();
            boolean playing = p != null && ((p.getPlayWhenReady() && ps == 3) || ps == 4);   // ENDED: let the ring play out the last song's tail
            if (playing != !lastPaused) {
                lastPaused = !playing;
                synchronized (IO) { if (h != 0) Nv151UsbN.nPause(h, !playing); }
                pausedSince = playing ? 0 : SystemClock.elapsedRealtime();
            }
            if (!playing && pausedSince > 0 && SystemClock.elapsedRealtime() - pausedSince > 120000) {   // give the DAC back after 2 min pause
                worker().post(new Runnable() { public void run() { synchronized (LOCK) { if (engaged) release(false); } } });
                return;
            }
            final int[] mv = mediaVolume();
            if (mv[0] != lastVolIdx) worker().post(new Runnable() { public void run() { synchronized (LOCK) { if (engaged) applyVolume(mv[0], mv[1]); } } });
            int err;
            synchronized (IO) { err = h != 0 && Nv151UsbN.nStats(h, stats) == 0 ? stats[0] : 0; }
            if (err != 0) {
                final int e = err;
                engaged = false;
                worker().post(new Runnable() { public void run() { synchronized (LOCK) { if (e == 19) unplugged(); else fail(R_FAIL, "watch errno " + e); } } });
                return;
            }
        } catch (Throwable t) { Log.w(TAG, "watch " + t); }
        NvUtil.MAIN.postDelayed(this, 250);
    } };

    static void startWatch() { NvUtil.MAIN.removeCallbacks(WATCH); lastPaused = false; pausedSince = 0; NvUtil.MAIN.postDelayed(WATCH, 250); }
    static void stopWatch() { try { NvUtil.MAIN.removeCallbacks(WATCH); } catch (Throwable ignored) {} }

    static void toast(final String s) {
        NvUtil.MAIN.post(new Runnable() { public void run() {
            try { Context c = ctx(); if (c != null) Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
        } });
    }

    // ------------------------------------------------------------------ settings (Nv147Aq K_BP row)
    /** Row subtitle while the switch is on and the driver mode is chosen. */
    static String state() {
        switch (lastReason) {
            case R_OK: {
                String hw = hwVol ? t("usb151_hw") : t("usb151_sw");
                return engaged ? t("usb151_active").replace("%s", label) + " · " + hw : t("usb151_ready");
            }
            case R_PERM: return t("usb151_perm");
            case R_DENIED: return t("usb151_denied");
            case R_UNSUP: return t("usb151_unsup");
            case R_RATE: return t("usb151_rate").replace("%s", Nv148BpPure.khz(Nv148Bp.streamRate));
            case R_FAIL: return t("usb151_fail");
            case R_NOLIB: return t("usb151_nolib");
            case R_NODAC: return Nv148Bp.t("bp148_nodac");
            default: return dacPresent() ? t("usb151_ready") : Nv148Bp.t("bp148_nodac");
        }
    }

    /** Settings: the switch was turned on (or the mode changed) — ask for USB permission right away. */
    static void onEnabled() { worker().post(new Runnable() { public void run() { askIfNeeded(); } }); }

    /**
     * The mode line under "Bit-perfect USB DAC" (shown only while the switch is on): Mode  [Android 14] [Driver NovarioN] + note.
     * One row, two choices — nothing duplicated. Android 14 chip disabled below Android 14 (reason toast).
     */
    static View modeRow(final Activity a, final Runnable refresh) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Nv147Aq.dp(a, 62), 0, Nv147Aq.dp(a, 14), Nv147Aq.dp(a, 10));
        LinearLayout line = new LinearLayout(a);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        TextView lb = Nv147Aq.text(a, t("usb151_mode"), 12.5f, Nv147Aq.MUTED, false);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-2, -2);
        ll.rightMargin = Nv147Aq.dp(a, 8);
        line.addView(lb, ll);
        final TextView cAuto = chip(a, Nv172BitPerfectPipeline.t("bp172_auto")),
                c0 = chip(a, t("usb151_android")), c1 = chip(a, t("usb151_driver"));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, Nv147Aq.dp(a, 30));
        cl.rightMargin = Nv147Aq.dp(a, 6);
        line.addView(cAuto, cl);
        LinearLayout.LayoutParams cl0 = new LinearLayout.LayoutParams(-2, Nv147Aq.dp(a, 30));
        cl0.rightMargin = Nv147Aq.dp(a, 6);
        line.addView(c0, cl0);
        line.addView(c1, new LinearLayout.LayoutParams(-2, Nv147Aq.dp(a, 30)));
        box.addView(line);
        final TextView note = Nv147Aq.text(a, t("usb151_note"), 11.5f, Nv147Aq.MUTED, false);
        note.setPadding(0, Nv147Aq.dp(a, 6), 0, 0);
        box.addView(note);
        final Runnable paint = new Runnable() { public void run() {
            int m = Nv172BitPerfectPipeline.mode();   // 1.23 r20: Otomatis / Android 14 / Driver NovarioN
            style(a, cAuto, m == Nv172BitPerfectPure.MODE_AUTO, true);
            style(a, c0, m == Nv172BitPerfectPure.MODE_ANDROID14, Build.VERSION.SDK_INT >= 34);
            style(a, c1, m == Nv172BitPerfectPure.MODE_DRIVER, true);
            note.setText(m == Nv172BitPerfectPure.MODE_AUTO ? Nv172BitPerfectPipeline.t("bp172_note_auto")
                    : m == Nv172BitPerfectPure.MODE_ANDROID14 ? Nv172BitPerfectPipeline.t("bp172_note_a14")
                    : t("usb151_note"));
            note.setVisibility(View.VISIBLE);
        } };
        cAuto.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv172BitPerfectPipeline.setMode(Nv172BitPerfectPure.MODE_AUTO); onEnabled(); paint.run(); if (refresh != null) refresh.run();
        } });
        c0.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if (Build.VERSION.SDK_INT < 34) { Toast.makeText(a, Nv148Bp.t("bp148_sdk"), Toast.LENGTH_SHORT).show(); return; }
            Nv172BitPerfectPipeline.setMode(Nv172BitPerfectPure.MODE_ANDROID14); paint.run(); if (refresh != null) refresh.run();
        } });
        c1.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv172BitPerfectPipeline.setMode(Nv172BitPerfectPure.MODE_DRIVER); onEnabled(); paint.run(); if (refresh != null) refresh.run();
        } });
        box.setTag(paint);
        paint.run();
        return box;
    }

    static TextView chip(Activity a, String s) {
        TextView v = Nv147Aq.text(a, s, 12.5f, Nv147Aq.TXT, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(Nv147Aq.dp(a, 12), 0, Nv147Aq.dp(a, 12), 0);
        v.setSingleLine(true);
        return v;
    }

    static void style(Activity a, TextView v, boolean sel, boolean enabled) {
        GradientDrawable g = new Nv225Gd();
        g.setCornerRadius(Nv147Aq.dp(a, 15));
        if (sel) { g.setColor(Nv147Aq.CYAN); v.setTextColor(Nv147Aq.NAVY); }
        else { g.setColor(0x00000000); g.setStroke(Math.max(1, Nv147Aq.dp(a, 1)), 0x8078AAE6); v.setTextColor(Nv147Aq.TXT); }
        v.setBackground(g);
        v.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        v.setAlpha(enabled ? 1f : 0.45f);
    }
}
