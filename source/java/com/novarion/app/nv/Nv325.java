package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.os.SystemClock;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * NovarioN 1.20 task 325 (pekerja B) — AutoEQ pintar + Audiophile Profile.
 *
 * AutoEQ: parametric EQ from a ParametricEQ.txt the user imports (AutoEq).
 * Headphone measurements are NOT invented here: a profile exists only because
 * the user pasted/imported its file. The DSP maths live in Nv325Pure
 * (pekerja A); this class owns prefs, current-device detection, the engine
 * hook into Nv242Audio.process (before convolution, limiter runs while on)
 * and the sheet UI. The old 5-band EQ (NvSound) is untouched and independent.
 *
 * Audiophile Profile: a named snapshot of the Audio Lanjutan settings for one
 * device (AutoEQ on/active/auto, precision, resampling, dither, convolution,
 * ReplayGain, loudness norm, skip-silence, mute-speaker, chosen USB DAC).
 * Bit-perfect (bp148_on) is stored in the snapshot but NEVER switched on by
 * applying a profile — full-scale DAC output must stay a deliberate manual
 * choice (volume safety); applying only switches it off when the snapshot
 * had it off.
 */
public final class Nv325 {
    private Nv325() {}
    static final String TAG = "Nv325";

    // preference keys (nv325_*)
    static final String K_ON = "nv325_on", K_PROFILES = "nv325_profiles",
            K_ACTIVE = "nv325_active", K_AUTO = "nv325_autoDevice",
            K_APROFILES = "nv325_aprofiles", K_AACTIVE = "nv325_aactive";

    static void reg(String k, String en, String id) { Nv105T.p(k, en, id, en, en, en, en); }

    static {
        reg("au325_title", "Smart AutoEQ + Audiophile Profile", "AutoEQ pintar + Audiophile Profile");
        reg("au325_desc",
                "Import a ParametricEQ.txt file from AutoEq for your headphone. Headphone measurements are not invented here — a profile comes only from the file you import.",
                "Impor file ParametricEQ.txt dari AutoEq untuk headphone kamu. Pengukuran headphone tidak dibuat-buat di sini — profil hanya berasal dari file yang kamu impor.");
        reg("au325_row_off", "Off · import a ParametricEQ.txt from AutoEq",
                "Nonaktif · impor ParametricEQ.txt dari AutoEq");
        reg("au325_row_noprof", "On, but no profile yet", "Aktif, tapi belum ada profil");
        reg("au325_on", "Smart AutoEQ", "AutoEQ pintar");
        reg("au325_on_d",
                "Parametric EQ from the active imported profile, applied before convolution (limiter guards peaks). Off = audio untouched by AutoEQ. Skipped while a bit-perfect path is really engaged.",
                "EQ parametrik dari profil impor yang aktif, diterapkan sebelum konvolusi (limiter menjaga puncak). Nonaktif = audio tidak disentuh AutoEQ. Dilewati saat jalur bit-perfect benar-benar aktif.");
        reg("au325_auto", "Automatic per device", "Otomatis per perangkat");
        reg("au325_auto_d",
                "When the current output device matches a profile's device, that profile is used. Tapping a profile (or importing one) switches this off: your manual choice wins.",
                "Bila perangkat output kini cocok dengan perangkat sebuah profil, profil itu yang dipakai. Mengetuk profil (atau mengimpor) mematikan ini: pilihan manualmu yang menang.");
        reg("au325_device", "Current device", "Perangkat kini");
        reg("au325_speaker", "Phone speaker", "Speaker ponsel");
        reg("au325_wired", "Wired headphones", "Headphone kabel");
        reg("au325_external", "External output", "Output eksternal");
        reg("au325_profiles", "AutoEQ profiles", "Profil AutoEQ");
        reg("au325_none",
                "No profile yet. Get a ParametricEQ.txt for your headphone model from AutoEq (autoeq.app), then import it below.",
                "Belum ada profil. Ambil ParametricEQ.txt untuk model headphone kamu dari AutoEq (autoeq.app), lalu impor di bawah.");
        reg("au325_prof_d", "%1$d filters · preamp %2$s dB", "%1$d filter · preamp %2$s dB");
        reg("au325_prof_auto", " · chosen automatically for this device",
                " · dipilih otomatis untuk perangkat ini");
        reg("au325_curve", "Active profile response (from its filters, %1$d Hz)",
                "Respons profil aktif (dari filternya, %1$d Hz)");
        reg("au325_import", "Import ParametricEQ", "Impor ParametricEQ");
        reg("au325_import_d",
                "Paste the contents of a ParametricEQ.txt from AutoEq. The imported profile becomes active right away (manual mode).",
                "Tempel isi ParametricEQ.txt dari AutoEq. Profil impor langsung aktif (mode manual).");
        reg("au325_name", "Profile name", "Nama profil");
        reg("au325_devfield", "Device (headphone / output name)", "Perangkat (nama headphone / output)");
        reg("au325_paste", "Paste ParametricEQ.txt contents here",
                "Tempel isi ParametricEQ.txt di sini");
        reg("au325_save", "Save", "Simpan");
        reg("au325_cancel", "Cancel", "Batal");
        reg("au325_close", "Close", "Tutup");
        reg("au325_badfile",
                "No filters found in that text. Paste a ParametricEQ.txt from AutoEq (lines like \"Filter 1: ON PK Fc 100 Hz Gain -3.0 dB Q 1.00\").",
                "Tidak ada filter di teks itu. Tempel ParametricEQ.txt dari AutoEq (baris seperti \"Filter 1: ON PK Fc 100 Hz Gain -3.0 dB Q 1.00\").");
        reg("au325_imported", "Profile saved and active", "Profil tersimpan dan aktif");
        reg("au325_delete_t", "Delete profile?", "Hapus profil?");
        reg("au325_delete", "Delete", "Hapus");
        reg("au325_deleted", "Profile deleted", "Profil dihapus");
        reg("au325_aprof", "Audiophile Profile", "Audiophile Profile");
        reg("au325_aprof_d",
                "One tap applies a saved set of Advanced Audio settings for a device (AutoEQ, precision, resampling, dither, convolution, loudness, DAC choice). Bit-perfect is never switched on automatically — that stays a manual choice for volume safety.",
                "Satu ketuk menerapkan setelan Audio Lanjutan tersimpan untuk sebuah perangkat (AutoEQ, presisi, resampling, dither, konvolusi, kenyaringan, pilihan DAC). Bit-perfect tidak pernah dihidupkan otomatis — itu tetap pilihan manual demi keamanan volume.");
        reg("au325_anone", "No Audiophile Profile yet. Set Advanced Audio the way you like for this device, then save it below.",
                "Belum ada Audiophile Profile. Atur Audio Lanjutan sesuai seleramu untuk perangkat ini, lalu simpan di bawah.");
        reg("au325_asave", "Save profile for this device", "Simpan profil perangkat ini");
        reg("au325_asaved", "Audiophile Profile saved", "Audiophile Profile tersimpan");
        reg("au325_aapplied", "Audiophile Profile applied", "Audiophile Profile diterapkan");
        reg("au325_aapplied_bp",
                "Applied. The snapshot had bit-perfect on, but it was NOT switched on automatically — enable it manually in Advanced Audio if you want it.",
                "Diterapkan. Snapshot menyimpan bit-perfect aktif, tapi TIDAK dihidupkan otomatis — aktifkan manual di Audio Lanjutan bila mau.");
        reg("au325_hold", "Tap to use · hold to delete", "Ketuk untuk memakai · tahan untuk menghapus");
    }
    static String t(String k) { return Nv105T.t(k); }

    // ================================================================ prefs (cached volatiles)
    static SharedPreferences sp() { try { return NvCtx.prefs(); } catch (Throwable t) { return null; } }
    static volatile boolean loaded;
    static volatile boolean onCache, autoCache = true;
    static volatile List<Nv325Pure.Profile> profilesCache = new ArrayList<Nv325Pure.Profile>();
    static volatile int activeCache, aactiveCache;
    static volatile List<AProf> aprofCache = new ArrayList<AProf>();
    static volatile long gen;
    static volatile boolean broken;   // DSP threw once: stay out of the audio path

    static final class AProf {
        String name = "", device = "", snap = "";
    }

    static void load() {
        if (loaded) return;
        synchronized (Nv325.class) {
            if (loaded) return;
            boolean on = false, auto = true;
            int active = 0, aactive = 0;
            List<Nv325Pure.Profile> profs = new ArrayList<Nv325Pure.Profile>();
            List<AProf> aprofs = new ArrayList<AProf>();
            SharedPreferences p = sp();
            if (p != null) {
                on = p.getBoolean(K_ON, false);
                auto = p.getBoolean(K_AUTO, true);
                active = p.getInt(K_ACTIVE, 0);
                aactive = p.getInt(K_AACTIVE, 0);
                String s = p.getString(K_PROFILES, "");
                if (s != null && s.length() > 0) {
                    for (String line : s.split("\n")) {
                        if (line.trim().length() == 0) continue;
                        try {
                            Nv325Pure.Profile pr = Nv325Pure.parseProfile(line);
                            if (pr != null) profs.add(pr);
                        } catch (Throwable ignored) {}
                    }
                }
                String as = p.getString(K_APROFILES, "");
                if (as != null && as.length() > 0) {
                    for (String line : as.split("\n")) {
                        AProf ap = parseAProf(line);
                        if (ap != null) aprofs.add(ap);
                    }
                }
            }
            onCache = on;
            autoCache = auto;
            activeCache = active;
            aactiveCache = aactive;
            profilesCache = profs;
            aprofCache = aprofs;
            loaded = true;
        }
    }

    /** Any pref change: drop caches so the audio path re-resolves profile/device. */
    public static void bump() {
        synchronized (Nv325.class) {
            loaded = false;
            gen++;
            resCache = null;
        }
        try { Nv242Audio.bump(); } catch (Throwable ignored) {}
    }

    /** True only when AutoEQ can really run (on + a profile exists + not broken). */
    public static boolean on() {
        try {
            if (broken) return false;
            load();
            return onCache && !profilesCache.isEmpty();
        } catch (Throwable t) { return false; }
    }
    static boolean prefOn() { load(); return onCache; }

    static String clean(String s) {
        if (s == null) return "";
        return s.replace('|', ' ').replace('\n', ' ').replace('\r', ' ').trim();
    }

    static void saveProfiles(List<Nv325Pure.Profile> profs, int active) {
        StringBuilder b = new StringBuilder();
        for (Nv325Pure.Profile pr : profs) {
            String line = null;
            try { line = Nv325Pure.serialize(pr); } catch (Throwable ignored) {}
            if (line == null || line.length() == 0) continue;
            if (b.length() > 0) b.append('\n');
            b.append(line.replace('\n', ' '));
        }
        SharedPreferences p = sp();
        if (p != null) p.edit().putString(K_PROFILES, b.toString())
                .putInt(K_ACTIVE, active).apply();
        bump();
    }

    static void saveAProfiles(List<AProf> aprofs, int aactive) {
        StringBuilder b = new StringBuilder();
        for (AProf ap : aprofs) {
            if (b.length() > 0) b.append('\n');
            b.append(clean(ap.name)).append('|').append(clean(ap.device))
                    .append('|').append(ap.snap == null ? "" : ap.snap);
        }
        SharedPreferences p = sp();
        if (p != null) p.edit().putString(K_APROFILES, b.toString())
                .putInt(K_AACTIVE, aactive).apply();
        bump();
    }

    static AProf parseAProf(String line) {
        if (line == null || line.trim().length() == 0) return null;
        String[] parts = line.split("\\|", 3);
        AProf ap = new AProf();
        ap.name = parts.length > 0 ? parts[0].trim() : "";
        ap.device = parts.length > 1 ? parts[1].trim() : "";
        ap.snap = parts.length > 2 ? parts[2].trim() : "";
        return ap.name.length() == 0 && ap.snap.length() == 0 ? null : ap;
    }

    // ================================================================ current device
    static volatile String devNameCache, devKeyCache;
    static volatile long devAt;

    /**
     * Current output device as {friendly name, stable key}: USB DAC
     * (name + vid:pid, same pattern as Nv242Audio.dacRow), Bluetooth A2DP
     * product name, wired, speaker. Cached 2 s so the audio thread can ask.
     */
    public static String[] currentDevice(Context c) {
        long now = SystemClock.uptimeMillis();
        String n = devNameCache, k = devKeyCache;
        if (n != null && now - devAt < 2000) return new String[]{n, k};
        return currentDeviceFresh(c);
    }

    static String[] currentDeviceFresh(Context c) {
        String name = t("au325_speaker"), key = "speaker";
        try {
            Context ctx = c != null ? c : NvCtx.ctx();
            AudioManager am = ctx == null ? null
                    : (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
            AudioDeviceInfo routed = null;
            if (am != null) {
                // Android 11+: ask the OS which device media really routes to.
                if (Build.VERSION.SDK_INT >= 30) {
                    try {
                        List<AudioDeviceInfo> r = am.getAudioDevicesForAttributes(
                                new AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_MEDIA)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                        .build());
                        if (r != null && !r.isEmpty()) routed = r.get(0);
                    } catch (Throwable ignored) {}
                }
                if (routed == null) {
                    int bestScore = -1;
                    for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                        int s = routeScore(d.getType());
                        if (s > bestScore) { bestScore = s; routed = d; }
                    }
                }
            }
            if (routed != null) {
                String prod = productName(routed);
                switch (routed.getType()) {
                    case AudioDeviceInfo.TYPE_USB_DEVICE:
                    case AudioDeviceInfo.TYPE_USB_HEADSET: {
                        String id = "", usbName = "";
                        try {
                            UsbManager m = ctx == null ? null
                                    : (UsbManager) ctx.getSystemService(Context.USB_SERVICE);
                            if (m != null) for (UsbDevice dev : m.getDeviceList().values()) {
                                if (!Nv151Usb.isDac(dev)) continue;
                                id = dev.getVendorId() + ":" + dev.getProductId();
                                String pn = dev.getProductName();
                                if (pn != null && pn.trim().length() > 0) usbName = pn.trim();
                                break;
                            }
                        } catch (Throwable ignored) {}
                        name = usbName.length() > 0 ? usbName
                                : prod.length() > 0 ? prod : "USB DAC";
                        if (id.length() > 0) name = name + " (" + id + ")";
                        key = id.length() > 0 ? "usb:" + id : "usb:" + deviceKey(name);
                        break;
                    }
                    case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
                    case AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
                        name = prod.length() > 0 ? prod : "Bluetooth";
                        key = "bt:" + deviceKey(name);
                        break;
                    case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
                    case AudioDeviceInfo.TYPE_WIRED_HEADSET:
                        name = prod.length() > 0 ? prod : t("au325_wired");
                        key = prod.length() > 0 ? "wired:" + deviceKey(name) : "wired";
                        break;
                    case AudioDeviceInfo.TYPE_HDMI:
                    case AudioDeviceInfo.TYPE_LINE_ANALOG:
                    case AudioDeviceInfo.TYPE_LINE_DIGITAL:
                        name = prod.length() > 0 ? prod : t("au325_external");
                        key = "ext:" + deviceKey(name);
                        break;
                    case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER:
                    case AudioDeviceInfo.TYPE_BUILTIN_EARPIECE:
                        name = t("au325_speaker");
                        key = "speaker";
                        break;
                    default:
                        name = prod.length() > 0 ? prod : t("au325_external");
                        key = "ext:" + deviceKey(name);
                        break;
                }
            }
        } catch (Throwable th) { Log.w(TAG, "device", th); }
        devNameCache = name;
        devKeyCache = key;
        devAt = SystemClock.uptimeMillis();
        return new String[]{name, key};
    }

    static int routeScore(int type) {
        switch (type) {
            case AudioDeviceInfo.TYPE_USB_DEVICE:
            case AudioDeviceInfo.TYPE_USB_HEADSET: return 50;
            case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP: return 40;
            case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
            case AudioDeviceInfo.TYPE_WIRED_HEADSET: return 30;
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO: return 20;
            case AudioDeviceInfo.TYPE_HDMI:
            case AudioDeviceInfo.TYPE_LINE_ANALOG:
            case AudioDeviceInfo.TYPE_LINE_DIGITAL: return 10;
            case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER: return 1;
            default: return 0;
        }
    }

    static String productName(AudioDeviceInfo d) {
        try {
            CharSequence cs = d.getProductName();
            return cs == null ? "" : cs.toString().trim();
        } catch (Throwable t) { return ""; }
    }

    static String deviceKey(String raw) {
        try {
            String k = Nv325Pure.deviceKey(raw == null ? "" : raw);
            return k == null ? "" : k;
        } catch (Throwable t) { return raw == null ? "" : raw.toLowerCase(Locale.ROOT); }
    }

    // ================================================================ active profile + DSP
    static volatile Nv325Pure.Profile resCache;
    static volatile long resAt, resGen = -1;
    static volatile int resIndex = -1;
    static volatile boolean resAuto;

    /** Index of the profile in use, or -1. Auto-device match wins over the manual index. */
    static int activeIndex() {
        load();
        List<Nv325Pure.Profile> profs = profilesCache;
        if (profs.isEmpty()) return -1;
        long now = SystemClock.uptimeMillis();
        if (resCache != null && resGen == gen && now - resAt < 2000) return resIndex;
        int idx = -1;
        boolean auto = false;
        if (autoCache) {
            String[] dev = currentDevice(null);
            String[] devices = new String[profs.size()];
            for (int i = 0; i < profs.size(); i++) {
                String dv = profs.get(i).device;
                devices[i] = dv == null ? "" : dv;
            }
            idx = bestIndex(devices, dev[0]);
            if (idx < 0) idx = bestIndex(devices, dev[1]);
            if (idx < 0) {   // USB name without the "(vid:pid)" suffix
                String bare = dev[0].replaceAll("\\s*\\([^)]*\\)\\s*$", "");
                if (!bare.equals(dev[0])) idx = bestIndex(devices, bare);
            }
            auto = idx >= 0;
        }
        if (idx < 0) idx = Math.max(0, Math.min(activeCache, profs.size() - 1));
        resIndex = idx;
        resAuto = auto;
        resCache = profs.get(idx);
        resGen = gen;
        resAt = now;
        return idx;
    }

    static int bestIndex(String[] devices, String current) {
        try {
            int i = Nv325Pure.bestProfileIndex(devices, current == null ? "" : current);
            return i >= 0 && i < devices.length ? i : -1;
        } catch (Throwable t) { return -1; }
    }

    /** Profile currently in use (auto-device match, else the manual choice), or null. */
    public static Nv325Pure.Profile activeProfile() {
        try {
            int i = activeIndex();
            return i < 0 ? null : profilesCache.get(i);
        } catch (Throwable t) { return null; }
    }

    static final class Holder {
        final Nv325Pure.EqEngine eng = new Nv325Pure.EqEngine();
        Nv325Pure.Profile prof;
        int rate;
    }
    static final ThreadLocal<Holder> HOLDER = new ThreadLocal<Holder>();

    /** In-place AutoEQ from Nv242Audio.process (before convolution). No-op while off. */
    public static void process(float[] l, float[] r, int n, int rate) {
        if (broken || l == null || r == null || n <= 0) return;
        try {
            load();
            if (!onCache) return;
            Nv325Pure.Profile p = activeProfile();
            if (p == null) return;
            Holder h = HOLDER.get();
            if (h == null) { h = new Holder(); HOLDER.set(h); }
            if (h.prof != p || h.rate != rate) {
                h.eng.configure(p, rate);
                h.prof = p;
                h.rate = rate;
            }
            h.eng.process(l, r, n);
        } catch (Throwable t) {
            broken = true;   // never take the whole DSP chain down with us
            Log.w(TAG, "process disabled", t);
        }
    }

    /** Nv242Audio.onFlush: clear filter state between songs. */
    public static void resetEngine() {
        try {
            Holder h = HOLDER.get();
            if (h != null) h.eng.reset();
        } catch (Throwable ignored) {}
    }

    static int filterCount(Nv325Pure.Profile p) {
        return p == null || p.filters == null ? 0 : p.filters.length;
    }

    // ================================================================ Audiophile snapshot
    static String snapshot() {
        load();
        Nv242Audio.load();
        StringBuilder b = new StringBuilder();
        kv(b, "eqOn", onCache ? 1 : 0);
        kv(b, "eqActive", activeCache);
        kv(b, "eqAuto", autoCache ? 1 : 0);
        kv(b, "prec", Nv242Audio.prec);
        kv(b, "resample", Nv242Audio.resample);
        kv(b, "dither", Nv242Audio.dither ? 1 : 0);
        kv(b, "conv", Nv242Audio.conv ? 1 : 0);
        kv(b, "convWet", Nv242Audio.convWet);
        kv(b, "rg", Nv242Audio.rg ? 1 : 0);
        kv(b, "norm", Nv242Audio.norm ? 1 : 0);
        kv(b, "skip", Nv242Audio.skipSilence ? 1 : 0);
        kv(b, "muteSpk", Nv242Audio.muteSpk ? 1 : 0);
        if (b.length() > 0) b.append(';');
        b.append("dac=").append(Nv242Audio.dacPref == null ? "" : Nv242Audio.dacPref);
        kv(b, "bp", Nv148Bp.on() ? 1 : 0);
        return b.toString();
    }

    static void kv(StringBuilder b, String k, int v) {
        if (b.length() > 0) b.append(';');
        b.append(k).append('=').append(v);
    }

    static Map<String, String> parseSnap(String snap) {
        Map<String, String> m = new HashMap<String, String>();
        if (snap == null) return m;
        for (String part : snap.split(";")) {
            int eq = part.indexOf('=');
            if (eq > 0) m.put(part.substring(0, eq).trim(), part.substring(eq + 1).trim());
        }
        return m;
    }

    static void putSnapInt(SharedPreferences.Editor e, Map<String, String> m, String k, String pref) {
        String v = m.get(k);
        if (v == null) return;
        try { e.putInt(pref, Integer.parseInt(v)); } catch (Throwable ignored) {}
    }

    static void putSnapBool(SharedPreferences.Editor e, Map<String, String> m, String k, String pref) {
        String v = m.get(k);
        if (v == null) return;
        e.putBoolean(pref, "1".equals(v) || "true".equalsIgnoreCase(v));
    }

    /**
     * Apply an Audiophile Profile. Returns true when the snapshot had
     * bit-perfect on but it was deliberately NOT switched on (volume safety).
     */
    static boolean applyAProfile(int idx) {
        load();
        if (idx < 0 || idx >= aprofCache.size()) return false;
        Map<String, String> m = parseSnap(aprofCache.get(idx).snap);
        SharedPreferences p = sp();
        boolean bpHeld = false;
        if (p != null) {
            SharedPreferences.Editor e = p.edit();
            putSnapBool(e, m, "eqOn", K_ON);
            putSnapInt(e, m, "eqActive", K_ACTIVE);
            putSnapBool(e, m, "eqAuto", K_AUTO);
            putSnapInt(e, m, "prec", Nv242Audio.K_PREC);
            putSnapInt(e, m, "resample", Nv242Audio.K_RESAMPLE);
            putSnapBool(e, m, "dither", Nv242Audio.K_DITHER);
            putSnapBool(e, m, "conv", Nv242Audio.K_CONV);
            putSnapInt(e, m, "convWet", Nv242Audio.K_CONV_WET);
            putSnapBool(e, m, "rg", Nv242Audio.K_RG);
            putSnapBool(e, m, "norm", Nv242Audio.K_NORM);
            putSnapBool(e, m, "skip", Nv242Audio.K_SILENCE);
            putSnapBool(e, m, "muteSpk", Nv242Audio.K_MUTE_SPK);
            String dac = m.get("dac");
            if (dac != null && dac.matches("[0-9]*(:[0-9]*)?"))
                e.putString(Nv242Audio.K_DAC, dac);
            e.putInt(K_AACTIVE, idx);
            e.apply();
        }
        String bp = m.get("bp");
        if ("0".equals(bp)) {
            try { Nv148Bp.set(false); } catch (Throwable ignored) {}
        } else if ("1".equals(bp) && !Nv148Bp.on()) {
            bpHeld = true;   // stored on, never auto-enabled
        }
        bump();
        Nv242Audio.loaded = false;
        Nv242Audio.load();
        Nv242Audio.applyNow();
        return bpHeld;
    }

    // ================================================================ row in Audio Lanjutan
    public static String title() { return t("au325_title"); }

    public static String rowDesc() {
        try {
            load();
            if (!onCache) return t("au325_row_off");
            Nv325Pure.Profile p = activeProfile();
            if (p == null) return t("au325_row_noprof");
            String s = p.name == null ? "" : p.name;
            if (p.device != null && p.device.length() > 0) s += " · " + p.device;
            return s;
        } catch (Throwable t) { return t("au325_row_off"); }
    }

    // ================================================================ sheet UI
    static Dialog dlg;
    static ScrollView sheetSc;

    public static void sheet(final Activity a, final Dialog parent) {
        if (a == null) return;
        load();
        sheetSc = null;
        final Dialog d = new Dialog(a);
        dlg = d;
        d.setContentView(sheetContent(a, parent, d));
        d.setCanceledOnTouchOutside(true);
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface di) {
                // the Audio Lanjutan row behind us shows AutoEQ status: refresh it
                try { Nv242Audio.refreshSheet(a, parent); } catch (Throwable ignored) {}
            }
        });
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    (int) (a.getResources().getDisplayMetrics().heightPixels * 0.92f));
            w.setDimAmount(0.55f);
        }
        d.show();
    }

    static void refresh(final Activity a, final Dialog parent, final Dialog d) {
        if (d == null) return;
        final int y = sheetSc == null ? 0 : sheetSc.getScrollY();
        try { d.setContentView(sheetContent(a, parent, d)); } catch (Throwable ignored) {}
        if (sheetSc != null && y > 0)
            sheetSc.post(new Runnable() { public void run() {
                try { sheetSc.scrollTo(0, y); } catch (Throwable ignored) {}
            } });
    }

    static View sheetContent(final Activity a, final Dialog parent, final Dialog d) {
        load();
        Nv120.Th th = Nv120.th(a);
        ScrollView sc = sheetSc;
        if (sc == null || sc.getContext() != a) sc = new ScrollView(a);
        sheetSc = sc;
        sc.setBackground(Nv242Audio.solidBox(th.bg, Nv120.dp(a, 24), th.line));
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Nv120.dp(a, 18), Nv120.dp(a, 18), Nv120.dp(a, 18), Nv120.dp(a, 24));
        sc.removeAllViews();
        sc.addView(root);

        root.addView(Nv120.tv(a, t("au325_title"), 20, th.fg, true));
        TextView sub = Nv120.tv(a, t("au325_desc"), 13, th.fg2, false);
        sub.setPadding(0, Nv120.dp(a, 4), 0, Nv120.dp(a, 6));
        root.addView(sub);

        toggleRow(root, a, th, t("au325_on"), t("au325_on_d"), onCache,
                new Tog() { public void set(boolean v) {
                    SharedPreferences p = sp();
                    if (p != null) p.edit().putBoolean(K_ON, v).apply();
                    bump();
                    refresh(a, parent, d);
                } });
        toggleRow(root, a, th, t("au325_auto"), t("au325_auto_d"), autoCache,
                new Tog() { public void set(boolean v) {
                    SharedPreferences p = sp();
                    if (p != null) p.edit().putBoolean(K_AUTO, v).apply();
                    bump();
                    refresh(a, parent, d);
                } });

        String[] dev = currentDeviceFresh(a);
        root.addView(Nv242Audio.rowBase(a, th, t("au325_device"),
                dev[0] + "\n" + dev[1], null));

        // ---- AutoEQ profiles
        Nv242Audio.group(root, a, th, t("au325_profiles").toUpperCase(Locale.ROOT));
        List<Nv325Pure.Profile> profs = profilesCache;
        int act = activeIndex();
        if (profs.isEmpty()) {
            TextView none = Nv120.tv(a, t("au325_none"), 13, th.fg2, false);
            none.setPadding(Nv120.dp(a, 4), 0, Nv120.dp(a, 4), Nv120.dp(a, 8));
            root.addView(none);
        }
        for (int i = 0; i < profs.size(); i++) {
            final int idx = i;
            Nv325Pure.Profile pr = profs.get(i);
            String desc = (pr.device == null ? "" : pr.device + " · ")
                    + Nv105T.f("au325_prof_d", filterCount(pr),
                            String.format(Locale.ROOT, "%+.1f", (double) pr.preamp))
                    + (idx == act && resAuto ? t("au325_prof_auto") : "")
                    + "\n" + t("au325_hold");
            LinearLayout row = Nv242Audio.rowBase(a, th,
                    (idx == act ? "●  " : "○  ") + (pr.name == null ? "" : pr.name),
                    desc, null);
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    // manual choice wins over auto-device matching
                    SharedPreferences p = sp();
                    if (p != null) p.edit().putInt(K_ACTIVE, idx)
                            .putBoolean(K_AUTO, false).putBoolean(K_ON, true).apply();
                    bump();
                    refresh(a, parent, d);
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    confirmDelete(a, profs.get(idx).name, new Runnable() {
                        public void run() {
                            load();
                            List<Nv325Pure.Profile> copy =
                                    new ArrayList<Nv325Pure.Profile>(profilesCache);
                            if (idx < copy.size()) copy.remove(idx);
                            int na = activeCache;
                            if (idx < na) na--;
                            if (na >= copy.size()) na = Math.max(0, copy.size() - 1);
                            saveProfiles(copy, na);
                            toast(a, t("au325_deleted"));
                            refresh(a, parent, d);
                        }
                    });
                    return true;
                }
            });
            root.addView(row);
        }

        // real response of the active profile, computed from its filters
        Nv325Pure.Profile ap = act >= 0 ? profs.get(act) : null;
        if (ap != null) {
            int rate = Nv242Audio.deviceNativeRate();
            if (rate <= 0) rate = 48000;
            TextView curve = Nv120.tv(a, curveText(ap, rate), 12.5f, th.fg2, false);
            curve.setTypeface(Typeface.MONOSPACE);
            curve.setPadding(Nv120.dp(a, 4), Nv120.dp(a, 2), Nv120.dp(a, 4), Nv120.dp(a, 8));
            root.addView(curve);
        }

        button(root, a, th, t("au325_import"), true, new View.OnClickListener() {
            public void onClick(View v) { importDialog(a, parent, d); }
        });
        TextView impD = Nv120.tv(a, t("au325_import_d"), 12, th.fg2, false);
        impD.setPadding(Nv120.dp(a, 4), Nv120.dp(a, 4), Nv120.dp(a, 4), Nv120.dp(a, 8));
        root.addView(impD);

        // ---- Audiophile Profile
        Nv242Audio.group(root, a, th, t("au325_aprof").toUpperCase(Locale.ROOT));
        TextView ad = Nv120.tv(a, t("au325_aprof_d"), 12.5f, th.fg2, false);
        ad.setPadding(Nv120.dp(a, 4), 0, Nv120.dp(a, 4), Nv120.dp(a, 8));
        root.addView(ad);
        List<AProf> aprofs = aprofCache;
        if (aprofs.isEmpty()) {
            TextView none = Nv120.tv(a, t("au325_anone"), 13, th.fg2, false);
            none.setPadding(Nv120.dp(a, 4), 0, Nv120.dp(a, 4), Nv120.dp(a, 8));
            root.addView(none);
        }
        for (int i = 0; i < aprofs.size(); i++) {
            final int idx = i;
            AProf aprof = aprofs.get(i);
            LinearLayout row = Nv242Audio.rowBase(a, th,
                    (idx == aactiveCache ? "●  " : "○  ") + aprof.name,
                    (aprof.device.length() > 0 ? aprof.device + "\n" : "") + t("au325_hold"),
                    null);
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    boolean bpHeld = applyAProfile(idx);
                    toast(a, t(bpHeld ? "au325_aapplied_bp" : "au325_aapplied"));
                    refresh(a, parent, d);
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    confirmDelete(a, aprofs.get(idx).name, new Runnable() {
                        public void run() {
                            load();
                            List<AProf> copy = new ArrayList<AProf>(aprofCache);
                            if (idx < copy.size()) copy.remove(idx);
                            int na = aactiveCache;
                            if (idx < na) na--;
                            if (na >= copy.size()) na = Math.max(0, copy.size() - 1);
                            saveAProfiles(copy, na);
                            toast(a, t("au325_deleted"));
                            refresh(a, parent, d);
                        }
                    });
                    return true;
                }
            });
            root.addView(row);
        }
        button(root, a, th, t("au325_asave"), false, new View.OnClickListener() {
            public void onClick(View v) { saveAProfileDialog(a, parent, d); }
        });

        TextView close = Nv120.tv(a, t("au325_close"), 15, th.onAcc, true);
        close.setGravity(Gravity.CENTER);
        close.setBackground(Nv242Audio.solidBox(th.acc, Nv120.dp(a, 22), 0));
        close.setPadding(0, Nv120.dp(a, 12), 0, Nv120.dp(a, 12));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.topMargin = Nv120.dp(a, 20);
        close.setLayoutParams(cl);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} }
        });
        root.addView(close);
        return sc;
    }

    /** dB at the usual octave centres, straight from Nv325Pure.responseDb. */
    static String curveText(Nv325Pure.Profile p, int rate) {
        int[] freqs = {31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000};
        StringBuilder b = new StringBuilder();
        b.append(Nv105T.f("au325_curve", rate));
        for (int i = 0; i < freqs.length; i++) {
            if (i % 5 == 0) b.append('\n');
            double db = 0;
            try { db = Nv325Pure.responseDb(p, freqs[i], rate); } catch (Throwable ignored) {}
            String fl = freqs[i] >= 1000 ? (freqs[i] / 1000) + "k" : "" + freqs[i];
            b.append(fl).append(' ')
                    .append(String.format(Locale.ROOT, "%+.1f", db)).append("dB");
            if (i % 5 != 4 && i != freqs.length - 1) b.append(" · ");
        }
        return b.toString();
    }

    interface Tog { void set(boolean v); }

    static void toggleRow(LinearLayout root, final Activity a, Nv120.Th th,
                          String title, String desc, final boolean on, final Tog tog) {
        TextView chip = Nv120.tv(a, on ? Nv105T.t("au242_on") : Nv105T.t("au242_off"),
                13, on ? th.onAcc : th.fg2, true);
        chip.setBackground(Nv242Audio.solidBox(on ? th.acc : th.card2, Nv120.dp(a, 14), th.line));
        chip.setPadding(Nv120.dp(a, 12), Nv120.dp(a, 6), Nv120.dp(a, 12), Nv120.dp(a, 6));
        LinearLayout row = Nv242Audio.rowBase(a, th, title, desc, chip);
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try { tog.set(!on); } catch (Throwable t) { Log.w(TAG, "toggle", t); }
            }
        });
        root.addView(row);
    }

    static void button(LinearLayout root, Activity a, Nv120.Th th, String label,
                       boolean primary, View.OnClickListener click) {
        TextView btn = Nv120.tv(a, label, 15, primary ? th.onAcc : th.fg, true);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Nv242Audio.solidBox(primary ? th.acc : th.card2,
                Nv120.dp(a, 18), th.line));
        btn.setPadding(0, Nv120.dp(a, 12), 0, Nv120.dp(a, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Nv120.dp(a, 6);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(click);
        root.addView(btn);
    }

    static EditText field(Activity a, Nv120.Th th, String hint, String value, boolean multi) {
        EditText e = new EditText(a);
        e.setHint(hint);
        if (value != null && value.length() > 0) e.setText(value);
        e.setTextColor(th.fg);
        e.setHintTextColor(th.fg2);
        e.setTextSize(14);
        e.setBackground(Nv242Audio.solidBox(th.card2, Nv120.dp(a, 12), th.line));
        e.setPadding(Nv120.dp(a, 14), Nv120.dp(a, 12), Nv120.dp(a, 14), Nv120.dp(a, 12));
        if (multi) {
            e.setSingleLine(false);
            e.setMinLines(7);
            e.setGravity(Gravity.TOP | Gravity.START);
            e.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            e.setTypeface(Typeface.MONOSPACE);
        } else {
            e.setSingleLine(true);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Nv120.dp(a, 10);
        e.setLayoutParams(lp);
        return e;
    }

    static Dialog bottomDialog(Activity a, LinearLayout root) {
        final Dialog d = new Dialog(a);
        ScrollView sc = new ScrollView(a);
        sc.addView(root);
        d.setContentView(sc);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.55f);
        }
        return d;
    }

    static LinearLayout dialogRoot(Activity a, Nv120.Th th, String title) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Nv242Audio.solidBox(th.bg, Nv120.dp(a, 24), th.line));
        root.setPadding(Nv120.dp(a, 20), Nv120.dp(a, 20), Nv120.dp(a, 20), Nv120.dp(a, 16));
        root.addView(Nv120.tv(a, title, 17, th.fg, true));
        return root;
    }

    static void dialogButtons(final Activity a, Nv120.Th th, LinearLayout root,
                              final Dialog d, String okLabel, final Runnable ok) {
        button(root, a, th, okLabel, true, new View.OnClickListener() {
            public void onClick(View v) { ok.run(); }
        });
        TextView ca = Nv120.tv(a, t("au325_cancel"), 15, th.fg, true);
        ca.setGravity(Gravity.CENTER);
        ca.setPadding(0, Nv120.dp(a, 14), 0, Nv120.dp(a, 8));
        ca.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} }
        });
        root.addView(ca);
    }

    static void importDialog(final Activity a, final Dialog parent, final Dialog sheet) {
        Nv120.Th th = Nv120.th(a);
        LinearLayout root = dialogRoot(a, th, t("au325_import"));
        TextView desc = Nv120.tv(a, t("au325_desc"), 12.5f, th.fg2, false);
        desc.setPadding(0, Nv120.dp(a, 6), 0, 0);
        root.addView(desc);
        String[] dev = currentDeviceFresh(a);
        final EditText nameF = field(a, th, t("au325_name"), "", false);
        final EditText devF = field(a, th, t("au325_devfield"), dev[0], false);
        final EditText textF = field(a, th, t("au325_paste"), "", true);
        root.addView(nameF);
        root.addView(devF);
        root.addView(textF);
        final TextView err = Nv120.tv(a, "", 12.5f, th.accFg, false);
        err.setPadding(Nv120.dp(a, 4), Nv120.dp(a, 8), Nv120.dp(a, 4), 0);
        err.setVisibility(View.GONE);
        root.addView(err);
        final Dialog d = bottomDialog(a, root);
        dialogButtons(a, th, root, d, t("au325_save"), new Runnable() {
            public void run() {
                String name = clean(nameF.getText().toString());
                String device = clean(devF.getText().toString());
                String text = textF.getText().toString();
                if (name.length() == 0) name = device.length() > 0 ? device : "AutoEQ";
                Nv325Pure.Profile p = null;
                try { p = Nv325Pure.parseAutoEq(name, device, text); }
                catch (Throwable th2) { Log.w(TAG, "parse", th2); }
                if (p == null || (filterCount(p) == 0 && (double) p.preamp == 0)) {
                    err.setText(t("au325_badfile"));
                    err.setVisibility(View.VISIBLE);
                    return;
                }
                if ((double) p.preamp == 0) {
                    // file had no preamp: pull peaks down by the biggest boost
                    try {
                        double ap = Nv325Pure.autoPreamp(p.filters);
                        if (ap < -0.01) p.preamp = ap;
                    } catch (Throwable ignored) {}
                }
                load();
                List<Nv325Pure.Profile> copy =
                        new ArrayList<Nv325Pure.Profile>(profilesCache);
                copy.add(p);
                SharedPreferences prefs = sp();
                if (prefs != null) prefs.edit().putBoolean(K_ON, true)
                        .putBoolean(K_AUTO, false).apply();
                saveProfiles(copy, copy.size() - 1);
                try { d.dismiss(); } catch (Throwable ignored) {}
                toast(a, t("au325_imported"));
                refresh(a, parent, sheet);
            }
        });
        d.show();
    }

    static void saveAProfileDialog(final Activity a, final Dialog parent, final Dialog sheet) {
        Nv120.Th th = Nv120.th(a);
        LinearLayout root = dialogRoot(a, th, t("au325_asave"));
        final String[] dev = currentDeviceFresh(a);
        final EditText nameF = field(a, th, t("au325_name"), dev[0], false);
        root.addView(nameF);
        TextView devT = Nv120.tv(a, t("au325_device") + ": " + dev[0], 12.5f, th.fg2, false);
        devT.setPadding(Nv120.dp(a, 4), Nv120.dp(a, 8), Nv120.dp(a, 4), 0);
        root.addView(devT);
        final Dialog d = bottomDialog(a, root);
        dialogButtons(a, th, root, d, t("au325_save"), new Runnable() {
            public void run() {
                String name = clean(nameF.getText().toString());
                if (name.length() == 0) name = dev[0];
                load();
                List<AProf> copy = new ArrayList<AProf>(aprofCache);
                AProf ap = new AProf();
                ap.name = name;
                ap.device = dev[0];
                ap.snap = snapshot();
                int idx = -1;
                for (int i = 0; i < copy.size(); i++) {
                    AProf o = copy.get(i);
                    if (o.name.equalsIgnoreCase(ap.name)
                            && o.device.equalsIgnoreCase(ap.device)) { idx = i; break; }
                }
                if (idx >= 0) copy.set(idx, ap);
                else { copy.add(ap); idx = copy.size() - 1; }
                saveAProfiles(copy, idx);
                try { d.dismiss(); } catch (Throwable ignored) {}
                toast(a, t("au325_asaved"));
                refresh(a, parent, sheet);
            }
        });
        d.show();
    }

    static void confirmDelete(final Activity a, String name, final Runnable ok) {
        Nv120.Th th = Nv120.th(a);
        LinearLayout root = dialogRoot(a, th, t("au325_delete_t"));
        TextView nm = Nv120.tv(a, name == null ? "" : name, 14, th.fg2, false);
        nm.setPadding(0, Nv120.dp(a, 8), 0, Nv120.dp(a, 4));
        root.addView(nm);
        final Dialog d = bottomDialog(a, root);
        dialogButtons(a, th, root, d, t("au325_delete"), new Runnable() {
            public void run() {
                try { d.dismiss(); } catch (Throwable ignored) {}
                ok.run();
            }
        });
        d.show();
    }

    static void toast(Activity a, String s) {
        try { Toast.makeText(a, s, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {}
    }
}
