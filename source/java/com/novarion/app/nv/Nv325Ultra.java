package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.graphics.painter.Painter;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;

/**
 * NovarioN patch325 (pekerja D) — "Fondasi Ultra": satu sheet status jujur fondasi
 * audio Ultra. TIDAK menggantikan apa pun: exclusive/bit-perfect tetap milik
 * Nv148Bp (Android 14) + Nv151Usb (driver USB) + Nv242Aaudio (AAudio), gerbang
 * DSP Nv172BitPerfectPipeline, decode ALAC/WavPack/DSD Nv149Ff/Nv172DsdDecoder.
 * Yang baru di sini hanya pembacaan status yang belum ada: route output aktif
 * (speaker/kabel/Bluetooth+codec/USB DAC+vid:pid/HDMI), sample rate + frames
 * per buffer perangkat -> perkiraan latency, peringatan Bluetooth tidak
 * bit-perfect, dan matriks format lossless. Tanpa DAC fisik semua jalur
 * exclusive/USB/DSD tetap P (belum terbukti di perangkat) — sheet mengatakannya.
 */
public final class Nv325Ultra {
    private Nv325Ultra() {}
    static final String TAG = "Nv325Ultra";

    static {
        // ID + EN asli; fr/hu/ja/zh fallback EN (keputusan patch325).
        Nv105T.p("u325_title", "Ultra foundation", "Fondasi Ultra", "Ultra foundation", "Ultra foundation", "Ultra foundation", "Ultra foundation");
        Nv105T.p("u325_sub", "Output route, sample rate, latency and lossless formats — honest status",
                "Route output, sample rate, latency dan format lossless — status jujur",
                "Output route, sample rate, latency and lossless formats — honest status",
                "Output route, sample rate, latency and lossless formats — honest status",
                "Output route, sample rate, latency and lossless formats — honest status",
                "Output route, sample rate, latency and lossless formats — honest status");
        Nv105T.p("u325_route", "Active output", "Output aktif", "Active output", "Active output", "Active output", "Active output");
        Nv105T.p("u325_route_guess", " (estimated, OS did not report the route)", " (perkiraan, OS tidak melaporkan route)",
                " (estimated, OS did not report the route)", " (estimated, OS did not report the route)",
                " (estimated, OS did not report the route)", " (estimated, OS did not report the route)");
        Nv105T.p("u325_speaker", "Phone speaker", "Speaker HP", "Phone speaker", "Phone speaker", "Phone speaker", "Phone speaker");
        Nv105T.p("u325_wired", "Wired headphones", "Headphone kabel", "Wired headphones", "Wired headphones", "Wired headphones", "Wired headphones");
        Nv105T.p("u325_bt", "Bluetooth", "Bluetooth", "Bluetooth", "Bluetooth", "Bluetooth", "Bluetooth");
        Nv105T.p("u325_usb", "USB DAC", "USB DAC", "USB DAC", "USB DAC", "USB DAC", "USB DAC");
        Nv105T.p("u325_hdmi", "HDMI", "HDMI", "HDMI", "HDMI", "HDMI", "HDMI");
        Nv105T.p("u325_line", "Line out", "Line out", "Line out", "Line out", "Line out", "Line out");
        Nv105T.p("u325_earpiece", "Earpiece", "Earpiece", "Earpiece", "Earpiece", "Earpiece", "Earpiece");
        Nv105T.p("u325_unknown", "Unknown", "Tidak diketahui", "Unknown", "Unknown", "Unknown", "Unknown");
        Nv105T.p("u325_bt_warn", "Bluetooth is never bit-perfect: audio is re-encoded with a lossy codec, even for Lossless/Extreme songs.",
                "Bluetooth tidak pernah bit-perfect: audio di-encode ulang dengan codec lossy, bahkan untuk lagu Lossless/Extreme.",
                "Bluetooth is never bit-perfect: audio is re-encoded with a lossy codec, even for Lossless/Extreme songs.",
                "Bluetooth is never bit-perfect: audio is re-encoded with a lossy codec, even for Lossless/Extreme songs.",
                "Bluetooth is never bit-perfect: audio is re-encoded with a lossy codec, even for Lossless/Extreme songs.",
                "Bluetooth is never bit-perfect: audio is re-encoded with a lossy codec, even for Lossless/Extreme songs.");
        Nv105T.p("u325_bt_codec", "Bluetooth codec: %s (approx. up to %s · %s kbps)",
                "Codec Bluetooth: %s (perkiraan maks %s · %s kbps)",
                "Bluetooth codec: %s (approx. up to %s · %s kbps)",
                "Bluetooth codec: %s (approx. up to %s · %s kbps)",
                "Bluetooth codec: %s (approx. up to %s · %s kbps)",
                "Bluetooth codec: %s (approx. up to %s · %s kbps)");
        Nv105T.p("u325_bt_codec_unknown", "Bluetooth codec: could not be read on this phone",
                "Codec Bluetooth: tidak bisa dibaca di HP ini",
                "Bluetooth codec: could not be read on this phone",
                "Bluetooth codec: could not be read on this phone",
                "Bluetooth codec: could not be read on this phone",
                "Bluetooth codec: could not be read on this phone");
        Nv105T.p("u325_device_rate", "Device output: %s · buffer %s frames (≈%s ms)",
                "Output perangkat: %s · buffer %s frame (≈%s ms)",
                "Device output: %s · buffer %s frames (≈%s ms)",
                "Device output: %s · buffer %s frames (≈%s ms)",
                "Device output: %s · buffer %s frames (≈%s ms)",
                "Device output: %s · buffer %s frames (≈%s ms)");
        Nv105T.p("u325_latency", "Estimated route latency: %s–%s ms (estimate, not measured)",
                "Perkiraan latency route: %s–%s ms (perkiraan, bukan hasil ukur)",
                "Estimated route latency: %s–%s ms (estimate, not measured)",
                "Estimated route latency: %s–%s ms (estimate, not measured)",
                "Estimated route latency: %s–%s ms (estimate, not measured)",
                "Estimated route latency: %s–%s ms (estimate, not measured)");
        Nv105T.p("u325_exclusive", "Exclusive / bit-perfect", "Eksklusif / bit-perfect",
                "Exclusive / bit-perfect", "Exclusive / bit-perfect", "Exclusive / bit-perfect", "Exclusive / bit-perfect");
        Nv105T.p("u325_path_off", "Off", "Mati", "Off", "Off", "Off", "Off");
        Nv105T.p("u325_path_driver", "Driver NovarioN engaged (exclusive USB)", "Driver NovarioN aktif (USB eksklusif)",
                "Driver NovarioN engaged (exclusive USB)", "Driver NovarioN engaged (exclusive USB)",
                "Driver NovarioN engaged (exclusive USB)", "Driver NovarioN engaged (exclusive USB)");
        Nv105T.p("u325_path_a14", "Android 14 bit-perfect applied", "Bit-perfect Android 14 diterapkan",
                "Android 14 bit-perfect applied", "Android 14 bit-perfect applied",
                "Android 14 bit-perfect applied", "Android 14 bit-perfect applied");
        Nv105T.p("u325_path_aaudio", "Oboe exclusive engaged", "Oboe eksklusif aktif",
                "Oboe exclusive engaged", "Oboe exclusive engaged", "Oboe exclusive engaged", "Oboe exclusive engaged");
        // patch327: Google Oboe asli, exclusive + low-latency, grant dibaca balik
        Nv105T.p("u326_aa_title", "Google Oboe exclusive low-latency (SharingMode::Exclusive + PerformanceMode::LowLatency; status below is the OS grant, not the request)",
                "Google Oboe eksklusif low-latency (SharingMode::Exclusive + PerformanceMode::LowLatency; status di bawah adalah grant OS, bukan permintaan)",
                "Google Oboe exclusive low-latency (SharingMode::Exclusive + PerformanceMode::LowLatency; status below is the OS grant, not the request)",
                "Google Oboe exclusive low-latency (SharingMode::Exclusive + PerformanceMode::LowLatency; status below is the OS grant, not the request)",
                "Google Oboe exclusive low-latency (SharingMode::Exclusive + PerformanceMode::LowLatency; status below is the OS grant, not the request)",
                "Google Oboe exclusive low-latency (SharingMode::Exclusive + PerformanceMode::LowLatency; status below is the OS grant, not the request)");
        Nv105T.p("u326_aa_on", "Engaged: %s", "Aktif: %s", "Engaged: %s", "Engaged: %s", "Engaged: %s", "Engaged: %s");
        Nv105T.p("u326_aa_shared", "Not engaged: the phone downgraded Oboe to shared mode, so normal Android output is used (fallback, not bit-perfect).",
                "Tidak aktif: HP menurunkan Oboe ke mode shared, jadi output Android biasa dipakai (fallback, tidak bit-perfect).",
                "Not engaged: the phone downgraded Oboe to shared mode, so normal Android output is used (fallback, not bit-perfect).",
                "Not engaged: the phone downgraded Oboe to shared mode, so normal Android output is used (fallback, not bit-perfect).",
                "Not engaged: the phone downgraded Oboe to shared mode, so normal Android output is used (fallback, not bit-perfect).",
                "Not engaged: the phone downgraded Oboe to shared mode, so normal Android output is used (fallback, not bit-perfect).");
        Nv105T.p("u326_aa_rate", "Not engaged: the OS granted a different sample rate/format than the song, so normal Android output is used (fallback, not bit-perfect).",
                "Tidak aktif: OS memberi sample rate/format berbeda dari lagu, jadi output Android biasa dipakai (fallback, tidak bit-perfect).",
                "Not engaged: the OS granted a different sample rate/format than the song, so normal Android output is used (fallback, not bit-perfect).",
                "Not engaged: the OS granted a different sample rate/format than the song, so normal Android output is used (fallback, not bit-perfect).",
                "Not engaged: the OS granted a different sample rate/format than the song, so normal Android output is used (fallback, not bit-perfect).",
                "Not engaged: the OS granted a different sample rate/format than the song, so normal Android output is used (fallback, not bit-perfect).");
        Nv105T.p("u326_aa_fail", "Not engaged: the exclusive Oboe stream was refused or AAudio is unavailable on this phone (fallback, not bit-perfect).",
                "Tidak aktif: stream eksklusif Oboe ditolak atau AAudio tidak tersedia di HP ini (fallback, tidak bit-perfect).",
                "Not engaged: the exclusive Oboe stream was refused or AAudio is unavailable on this phone (fallback, not bit-perfect).",
                "Not engaged: the exclusive Oboe stream was refused or AAudio is unavailable on this phone (fallback, not bit-perfect).",
                "Not engaged: the exclusive Oboe stream was refused or AAudio is unavailable on this phone (fallback, not bit-perfect).",
                "Not engaged: the exclusive Oboe stream was refused or AAudio is unavailable on this phone (fallback, not bit-perfect).");
        Nv105T.p("u326_aa_wait", "Selected, waiting for playback: engagement is only proven once a song plays and the OS grants the exclusive stream.",
                "Dipilih, menunggu pemutaran: status aktif hanya terbukti saat lagu diputar dan OS memberi stream eksklusif.",
                "Selected, waiting for playback: engagement is only proven once a song plays and the OS grants the exclusive stream.",
                "Selected, waiting for playback: engagement is only proven once a song plays and the OS grants the exclusive stream.",
                "Selected, waiting for playback: engagement is only proven once a song plays and the OS grants the exclusive stream.",
                "Selected, waiting for playback: engagement is only proven once a song plays and the OS grants the exclusive stream.");
        Nv105T.p("u325_path_fallback", "Fallback · normal Android output, not bit-perfect",
                "Fallback · output Android biasa, tidak bit-perfect",
                "Fallback · normal Android output, not bit-perfect",
                "Fallback · normal Android output, not bit-perfect",
                "Fallback · normal Android output, not bit-perfect",
                "Fallback · normal Android output, not bit-perfect");
        Nv105T.p("u325_p_note", "Exclusive USB / DSD to a real DAC is not yet proven on a physical DAC (P). Engagement above is what the OS/driver reported, not a DAC measurement.",
                "USB eksklusif / DSD ke DAC asli belum terbukti di DAC fisik (P). Status di atas adalah laporan OS/driver, bukan pengukuran DAC.",
                "Exclusive USB / DSD to a real DAC is not yet proven on a physical DAC (P). Engagement above is what the OS/driver reported, not a DAC measurement.",
                "Exclusive USB / DSD to a real DAC is not yet proven on a physical DAC (P). Engagement above is what the OS/driver reported, not a DAC measurement.",
                "Exclusive USB / DSD to a real DAC is not yet proven on a physical DAC (P). Engagement above is what the OS/driver reported, not a DAC measurement.",
                "Exclusive USB / DSD to a real DAC is not yet proven on a physical DAC (P). Engagement above is what the OS/driver reported, not a DAC measurement.");
        Nv105T.p("u325_formats", "Lossless formats", "Format lossless", "Lossless formats", "Lossless formats", "Lossless formats", "Lossless formats");
        Nv105T.p("u325_fmt_body", "FLAC · WAV — Android decoder\nALAC (.m4a/.caf) · WavPack (.wv) — NovarioN FFmpeg\nDSD DSF/DFF — native decoder, DST/multichannel via FFmpeg; played as PCM 24-bit (DoP to DAC not proven, P)",
                "FLAC · WAV — decoder Android\nALAC (.m4a/.caf) · WavPack (.wv) — FFmpeg NovarioN\nDSD DSF/DFF — decoder native, DST/multichannel via FFmpeg; diputar sebagai PCM 24-bit (DoP ke DAC belum terbukti, P)",
                "FLAC · WAV — Android decoder\nALAC (.m4a/.caf) · WavPack (.wv) — NovarioN FFmpeg\nDSD DSF/DFF — native decoder, DST/multichannel via FFmpeg; played as PCM 24-bit (DoP to DAC not proven, P)",
                "FLAC · WAV — Android decoder\nALAC (.m4a/.caf) · WavPack (.wv) — NovarioN FFmpeg\nDSD DSF/DFF — native decoder, DST/multichannel via FFmpeg; played as PCM 24-bit (DoP to DAC not proven, P)",
                "FLAC · WAV — Android decoder\nALAC (.m4a/.caf) · WavPack (.wv) — NovarioN FFmpeg\nDSD DSF/DFF — native decoder, DST/multichannel via FFmpeg; played as PCM 24-bit (DoP to DAC not proven, P)",
                "FLAC · WAV — Android decoder\nALAC (.m4a/.caf) · WavPack (.wv) — NovarioN FFmpeg\nDSD DSF/DFF — native decoder, DST/multichannel via FFmpeg; played as PCM 24-bit (DoP to DAC not proven, P)");
    }
    static String t(String k) { return Nv105T.t(k); }

    // ============================================================ route reading
    static final class Route {
        int route = Nv325UltraPure.ROUTE_UNKNOWN;
        String name = "";
        boolean guessed = true;
        int[] sampleRates;
    }

    static AudioManager am(Context c) {
        try { return c == null ? null : (AudioManager) c.getSystemService(Context.AUDIO_SERVICE); }
        catch (Throwable t) { return null; }
    }

    /** Route aktif: Android 14 getAudioDevicesForAttributes bila ada, else tebakan prioritas (ditandai). */
    static Route activeRoute(Context c) {
        Route r = new Route();
        try {
            AudioManager a = am(c);
            if (a == null) return r;
            AudioDeviceInfo picked = null;
            if (Build.VERSION.SDK_INT >= 34) {
                try {
                    AudioAttributes attrs = new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
                    Method m = AudioManager.class.getMethod("getAudioDevicesForAttributes", AudioAttributes.class);
                    Object res = m.invoke(a, attrs);
                    if (res instanceof List && !((List) res).isEmpty()) {
                        picked = (AudioDeviceInfo) ((List) res).get(0);
                        r.guessed = false;
                    }
                } catch (Throwable ignored) {}
            }
            if (picked == null) {
                AudioDeviceInfo[] devs = a.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
                int[] types = new int[devs.length];
                for (int i = 0; i < devs.length; i++) types[i] = devs[i].getType();
                int idx = Nv325UltraPure.guessActive(types);
                if (idx >= 0) picked = devs[idx];
            }
            if (picked != null) {
                r.route = Nv325UltraPure.classifyRoute(picked.getType());
                try {
                    CharSequence pn = picked.getProductName();
                    if (pn != null) r.name = pn.toString().trim();
                } catch (Throwable ignored) {}
                try { r.sampleRates = picked.getSampleRates(); } catch (Throwable ignored) {}
            }
        } catch (Throwable t) { Log.w(TAG, "route " + t.getClass().getSimpleName()); }
        return r;
    }

    static String routeLabel(Route r) {
        String base;
        switch (r.route) {
            case Nv325UltraPure.ROUTE_SPEAKER: base = t("u325_speaker"); break;
            case Nv325UltraPure.ROUTE_WIRED: base = t("u325_wired"); break;
            case Nv325UltraPure.ROUTE_BT: base = t("u325_bt"); break;
            case Nv325UltraPure.ROUTE_USB: base = t("u325_usb"); break;
            case Nv325UltraPure.ROUTE_HDMI: base = t("u325_hdmi"); break;
            case Nv325UltraPure.ROUTE_LINE: base = t("u325_line"); break;
            case Nv325UltraPure.ROUTE_EARPIECE: base = t("u325_earpiece"); break;
            default: base = t("u325_unknown"); break;
        }
        if (r.name.length() > 0 && !base.equalsIgnoreCase(r.name)) base = base + " · " + r.name;
        return base;
    }

    /** "vid:pid" DAC USB audio pertama (hex), "" bila tidak ada/tidak terbaca. */
    static String usbVidPid(Context c) {
        try {
            UsbManager um = (UsbManager) c.getSystemService(Context.USB_SERVICE);
            if (um == null) return "";
            for (UsbDevice d : um.getDeviceList().values()) {
                boolean audio = d.getDeviceClass() == 1;   // USB_CLASS_AUDIO
                for (int i = 0; !audio && i < d.getInterfaceCount(); i++)
                    audio = d.getInterface(i).getInterfaceClass() == 1;
                if (audio) return String.format("%04x:%04x", d.getVendorId(), d.getProductId());
            }
        } catch (Throwable ignored) {}
        return "";
    }

    static int deviceRate(Context c) {
        try {
            AudioManager a = am(c);
            String v = a == null ? null : a.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE);
            return v == null ? 0 : Integer.parseInt(v.trim());
        } catch (Throwable t) { return 0; }
    }

    static int deviceFramesPerBuffer(Context c) {
        try {
            AudioManager a = am(c);
            String v = a == null ? null : a.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER);
            return v == null ? 0 : Integer.parseInt(v.trim());
        } catch (Throwable t) { return 0; }
    }

    static String exclusiveLabel() {
        try {
            switch (Nv172BitPerfectPipeline.path()) {
                case Nv172BitPerfectPure.PATH_DRIVER: return t("u325_path_driver");
                case Nv172BitPerfectPure.PATH_ANDROID14: return t("u325_path_a14");
                case Nv172BitPerfectPure.PATH_AAUDIO: return t("u325_path_aaudio");
                case Nv172BitPerfectPure.PATH_FALLBACK: return t("u325_path_fallback");
                default: return t("u325_path_off");
            }
        } catch (Throwable t) { return t("u325_unknown"); }
    }

    /** Ringkasan satu baris untuk subtitle baris pengaturan. */
    static String summary(Context c) {
        Route r = activeRoute(c);
        StringBuilder sb = new StringBuilder(routeLabel(r));
        int rate = deviceRate(c);
        if (rate > 0) sb.append(" · ").append(Nv325UltraPure.khz(rate));
        return sb.toString();
    }

    // ============================================================ Bluetooth codec (refleksi aman, async)
    interface CodecCb { void onCodec(int codec); }

    /**
     * Codec A2DP aktif via refleksi BluetoothA2dp.getCodecStatus (hidden API; di banyak
     * HP ditolak). Gagal/izin tidak ada -> BT_UNKNOWN, jujur "tidak bisa dibaca".
     * Tidak pernah meminta izin baru.
     */
    static void readBtCodec(final Context c, final CodecCb cb) {
        try {
            if (Build.VERSION.SDK_INT >= 31
                    && c.checkSelfPermission("android.permission.BLUETOOTH_CONNECT") != PackageManager.PERMISSION_GRANTED) {
                cb.onCodec(Nv325UltraPure.BT_UNKNOWN); return;
            }
            BluetoothManager bm = (BluetoothManager) c.getSystemService(Context.BLUETOOTH_SERVICE);
            BluetoothAdapter ad = bm == null ? null : bm.getAdapter();
            if (ad == null || !ad.isEnabled()) { cb.onCodec(Nv325UltraPure.BT_UNKNOWN); return; }
            boolean ok = ad.getProfileProxy(c, new BluetoothProfile.ServiceListener() {
                public void onServiceConnected(int profile, BluetoothProfile proxy) {
                    int codec = Nv325UltraPure.BT_UNKNOWN;
                    try {
                        List<BluetoothDevice> devs = proxy.getConnectedDevices();
                        if (devs != null && !devs.isEmpty()) {
                            Method m = proxy.getClass().getMethod("getCodecStatus", BluetoothDevice.class);
                            Object status = m.invoke(proxy, devs.get(0));
                            if (status != null) {
                                Object cfg = status.getClass().getMethod("getCodecConfig").invoke(status);
                                if (cfg != null) {
                                    Object ct = cfg.getClass().getMethod("getCodecType").invoke(cfg);
                                    if (ct instanceof Integer) codec = (Integer) ct;
                                }
                            }
                        }
                    } catch (Throwable ignored) {}
                    try {
                        BluetoothManager bm2 = (BluetoothManager) c.getSystemService(Context.BLUETOOTH_SERVICE);
                        if (bm2 != null && bm2.getAdapter() != null)
                            bm2.getAdapter().closeProfileProxy(BluetoothProfile.A2DP, proxy);
                    } catch (Throwable ignored) {}
                    cb.onCodec(codec);
                }
                public void onServiceDisconnected(int profile) { cb.onCodec(Nv325UltraPure.BT_UNKNOWN); }
            }, BluetoothProfile.A2DP);
            if (!ok) cb.onCodec(Nv325UltraPure.BT_UNKNOWN);
        } catch (Throwable t) { cb.onCodec(Nv325UltraPure.BT_UNKNOWN); }
    }

    // ============================================================ sheet
    public static void sheet(final Activity a) {
        if (a == null) return;
        try {
            final Nv120.Th th = Nv120.th(a);
            LinearLayout col = Nv120Pl.col(a);
            col.setPadding(0, Nv120.dp(a, 10), 0, Nv120.dp(a, 18));
            View handle = new View(a);
            handle.setBackground(Nv120.box(Nv120.alpha(th.fg2, 0x66), Nv120.dp(a, 3), 0, 0));
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(Nv120.dp(a, 36), Nv120.dp(a, 4));
            hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = Nv120.dp(a, 14);
            col.addView(handle, hl);

            TextView title = Nv120.one(a, t("u325_title"), 20f, th.fg, true);
            title.setPadding(Nv120.dp(a, 20), 0, Nv120.dp(a, 20), 0);
            col.addView(title);
            TextView sub = Nv120.tv(a, t("u325_sub"), 13f, th.fg2, false);
            sub.setPadding(Nv120.dp(a, 20), Nv120.dp(a, 2), Nv120.dp(a, 20), Nv120.dp(a, 10));
            col.addView(sub);

            final Route r = activeRoute(a);
            String routeTxt = t("u325_route") + ": " + routeLabel(r)
                    + (r.route == Nv325UltraPure.ROUTE_USB && usbVidPid(a).length() > 0
                            ? " · " + usbVidPid(a) : "")
                    + (r.guessed ? t("u325_route_guess") : "");
            col.addView(card(a, th, routeTxt));

            final TextView btCard = card(a, th, "");
            if (r.route == Nv325UltraPure.ROUTE_BT) {
                btCard.setText(t("u325_bt_warn") + "\n" + t("u325_bt_codec_unknown"));
                col.addView(btCard);
                readBtCodec(a, new CodecCb() {
                    public void onCodec(final int codec) {
                        a.runOnUiThread(new Runnable() { public void run() {
                            String name = Nv325UltraPure.btCodecName(codec);
                            if (name.length() == 0) return;   // tetap "tidak bisa dibaca"
                            int[] ceil = Nv325UltraPure.btCodecCeiling(codec);
                            btCard.setText(t("u325_bt_warn") + "\n" + t("u325_bt_codec")
                                    .replaceFirst("%s", name)
                                    .replaceFirst("%s", Nv325UltraPure.khz(ceil[0]))
                                    .replaceFirst("%s", String.valueOf(ceil[1])));
                        } });
                    }
                });
            }

            int rate = deviceRate(a), frames = deviceFramesPerBuffer(a);
            if (rate > 0) {
                double ms = Nv325UltraPure.latencyMs(frames, rate);
                String msTxt = ms < 0 ? "?" : String.format(java.util.Locale.US, "%.1f", ms);
                col.addView(card(a, th, t("u325_device_rate")
                        .replaceFirst("%s", Nv325UltraPure.khz(rate))
                        .replaceFirst("%s", String.valueOf(frames))
                        .replaceFirst("%s", msTxt)));
            }
            int[] lat = Nv325UltraPure.routeLatencyRangeMs(r.route, Nv325UltraPure.BT_UNKNOWN);
            if (lat[1] > 0) col.addView(card(a, th, t("u325_latency")
                    .replaceFirst("%s", String.valueOf(lat[0]))
                    .replaceFirst("%s", String.valueOf(lat[1]))));

            col.addView(card(a, th, t("u325_exclusive") + ": " + exclusiveLabel() + "\n" + t("u325_p_note")));
            String aa = aaudioCardText();   // patch326
            if (aa.length() > 0) col.addView(card(a, th, aa));
            col.addView(card(a, th, t("u325_formats") + "\n" + t("u325_fmt_body")));

            ScrollView sv = new ScrollView(a);
            sv.addView(col);
            Dialog d = Nv120Pl.sheet(a, th, sv);
            d.show();
        } catch (Throwable t) { Log.w(TAG, "sheet", t); }
    }

    /** patch326: kartu AAudio hanya bila mode itu dipilih/aktif; angka live dari Nv242Aaudio.state(). */
    static String aaudioCardText() {
        try {
            boolean chosen = Nv172BitPerfectPipeline.mode() == Nv172BitPerfectPure.MODE_AAUDIO;
            if (!chosen && !Nv242Aaudio.engaged) return "";
            String body;
            if (Nv242Aaudio.engaged) body = t("u326_aa_on").replaceFirst("%s", Nv242Aaudio.state());
            else if (Nv242Aaudio.lastReason == Nv242Aaudio.R_SHARED) body = t("u326_aa_shared");
            else if (Nv242Aaudio.lastReason == Nv242Aaudio.R_RATE) body = t("u326_aa_rate");
            else if (Nv242Aaudio.lastReason == Nv242Aaudio.R_FAIL
                    || Nv242Aaudio.lastReason == Nv242Aaudio.R_NOLIB) body = t("u326_aa_fail");
            else body = t("u326_aa_wait");
            String dg = Nv242Aaudio.diag;   // 328: requested->granted per attempt + route
            return t("u326_aa_title") + "\n" + body
                    + (dg != null && dg.length() > 0 ? "\n" + dg : "");
        } catch (Throwable t) { return ""; }
    }

    private static TextView card(Activity a, Nv120.Th th, String text) {
        TextView v = Nv120.tv(a, text, 14f, th.fg, false);
        v.setLineSpacing(0, 1.15f);
        v.setPadding(Nv120.dp(a, 16), Nv120.dp(a, 12), Nv120.dp(a, 16), Nv120.dp(a, 12));
        v.setBackground(Nv120.box(th.card2, Nv120.dp(a, 16), 0, 0));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(Nv120.dp(a, 16), Nv120.dp(a, 6), Nv120.dp(a, 16), 0);
        v.setLayoutParams(lp);
        return v;
    }

    // ============================================================ settings row (Suara)
    private static List<Object> rows;

    /** Menambah baris "Fondasi Ultra" sekali (pola Nv184Focus.addRow, tidak pernah double). */
    public static List addRow(List out) {
        if (out == null || out.isEmpty()) return out;
        try {
            Painter icon = null;
            for (Object o : out) {
                if (rows != null && rows.contains(o)) return out;
                if (icon == null && o instanceof Material3SettingsItem) icon = ((Material3SettingsItem) o).icon;
            }
            if (rows == null) {
                rows = new ArrayList<Object>();
                rows.add(new Material3SettingsItem(icon,
                        new Function2() { public Object invoke(Object c, Object i) {
                            com.novarion.app.nvc.NvC.text(t("u325_title"), (Composer) c);
                            return Unit.INSTANCE;
                        } },
                        new Function2() { public Object invoke(Object c, Object i) {
                            String s = t("u325_sub");
                            try {
                                Context ctx = NvCtx.ctx();
                                if (ctx != null) s = summary(ctx);
                            } catch (Throwable ignored) {}
                            com.novarion.app.nvc.NvC.text(s, (Composer) c);
                            return Unit.INSTANCE;
                        } },
                        (ComposableLambdaImpl) null, false, false, true,
                        new Function0() { public Object invoke() {
                            try { sheet(NvCtx.activity()); } catch (Throwable t) { Log.w(TAG, "open", t); }
                            return Unit.INSTANCE;
                        } }, 0));
            }
            ArrayList<Object> r = new ArrayList<Object>(out.size() + 1);
            r.addAll(out);
            r.addAll(rows);
            return r;
        } catch (Throwable t) { Log.w(TAG, "row", t); return out; }
    }
}
