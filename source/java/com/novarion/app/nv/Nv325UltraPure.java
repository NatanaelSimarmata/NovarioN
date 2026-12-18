package com.novarion.app.nv;

/**
 * NovarioN patch325 (pekerja D) — fondasi audio Ultra, logika murni (tanpa android.*).
 *
 * Yang SUDAH ada dan TIDAK diduplikasi di sini: bit-perfect Android 14 (Nv148Bp),
 * driver USB eksklusif (Nv151Usb + libnvusb, DoP packer native), gerbang DSP
 * (Nv172BitPerfectPipeline), DSD/DST decode (Nv172DsdDecoder/libnvdsd + libnvff),
 * ALAC/WavPack/APE/TTA/WMA/AIFF decode (Nv149Ff/libnvff), AAudio exclusive
 * (Nv242Aaudio/libnvaaudio), sample rate native perangkat (Nv242Audio).
 * Celah yang diisi file ini: klasifikasi route output, label codec Bluetooth
 * (perkiraan jujur, BT tidak pernah bit-perfect), negosiasi sample rate tanpa
 * upsample diam-diam, hitung latency buffer, dan probe header format lossless.
 * Semua angka Bluetooth adalah perkiraan label, bukan hasil ukur perangkat.
 */
public final class Nv325UltraPure {
    private Nv325UltraPure() {}

    // ---- route (nilai AudioDeviceInfo.TYPE_* disalin sebagai angka agar pure) ----
    public static final int ROUTE_UNKNOWN = 0, ROUTE_SPEAKER = 1, ROUTE_WIRED = 2,
            ROUTE_BT = 3, ROUTE_USB = 4, ROUTE_HDMI = 5, ROUTE_LINE = 6, ROUTE_EARPIECE = 7;

    public static int classifyRoute(int audioDeviceType) {
        switch (audioDeviceType) {
            case 1: return ROUTE_EARPIECE;                    // BUILTIN_EARPIECE
            case 2: case 24: return ROUTE_SPEAKER;            // BUILTIN_SPEAKER(_SAFE)
            case 3: case 4: return ROUTE_WIRED;               // WIRED_HEADSET/HEADPHONES
            case 5: case 6: return ROUTE_LINE;                // LINE_ANALOG/DIGITAL
            case 7: case 8: case 23: case 26: case 27: case 30: return ROUTE_BT; // SCO/A2DP/HEARING_AID/BLE*
            case 9: case 10: case 29: return ROUTE_HDMI;      // HDMI(_ARC/_EARC)
            case 11: case 22: return ROUTE_USB;               // USB_DEVICE/USB_HEADSET
            default: return ROUTE_UNKNOWN;
        }
    }

    /** Prioritas tebakan route aktif bila OS tidak memberi tahu (USB>BT>HDMI>kabel>line>speaker). */
    public static int routePriority(int route) {
        switch (route) {
            case ROUTE_USB: return 60;
            case ROUTE_BT: return 50;
            case ROUTE_HDMI: return 40;
            case ROUTE_WIRED: return 30;
            case ROUTE_LINE: return 20;
            case ROUTE_SPEAKER: return 10;
            case ROUTE_EARPIECE: return 5;
            default: return 0;
        }
    }

    /** Indeks device yang paling mungkin aktif dari daftar type; -1 bila kosong. Tebakan, bukan fakta OS. */
    public static int guessActive(int[] audioDeviceTypes) {
        if (audioDeviceTypes == null) return -1;
        int best = -1, bestP = -1;
        for (int i = 0; i < audioDeviceTypes.length; i++) {
            int p = routePriority(classifyRoute(audioDeviceTypes[i]));
            if (p > bestP) { bestP = p; best = i; }
        }
        return best;
    }

    /** Bit-perfect hanya mungkin lewat USB DAC (driver/Android14) atau HDMI; BT/speaker/kabel analog tidak. */
    public static boolean bitPerfectPossible(int route) {
        return route == ROUTE_USB || route == ROUTE_HDMI;
    }

    // ---- codec Bluetooth (BluetoothCodecConfig.SOURCE_CODEC_TYPE_*) ----
    public static final int BT_UNKNOWN = -1, BT_SBC = 0, BT_AAC = 1, BT_APTX = 2,
            BT_LDAC = 3, BT_APTX_HD = 4, BT_LC3 = 5, BT_APTX_ADAPTIVE = 6;

    public static String btCodecName(int codec) {
        switch (codec) {
            case BT_SBC: return "SBC";
            case BT_AAC: return "AAC";
            case BT_APTX: return "aptX";
            case BT_LDAC: return "LDAC";
            case BT_APTX_HD: return "aptX HD";
            case BT_LC3: return "LC3";
            case BT_APTX_ADAPTIVE: return "aptX Adaptive";
            default: return "";
        }
    }

    /** Perkiraan batas atas codec BT {sampleRateHz, bitrateKbps}; {0,0} = tidak diketahui. Label perkiraan. */
    public static int[] btCodecCeiling(int codec) {
        switch (codec) {
            case BT_SBC: return new int[]{48000, 345};
            case BT_AAC: return new int[]{48000, 320};
            case BT_APTX: return new int[]{48000, 352};
            case BT_APTX_HD: return new int[]{48000, 576};
            case BT_APTX_ADAPTIVE: return new int[]{96000, 420};
            case BT_LDAC: return new int[]{96000, 990};
            case BT_LC3: return new int[]{48000, 320};
            default: return new int[]{0, 0};
        }
    }

    // ---- negosiasi sample rate: persis > turun terdekat > (hanya bila terpaksa) naik terendah ----
    public static final int RATE_NONE = 0, RATE_EXACT = 1, RATE_DOWN = 2, RATE_UP_ONLY = 3;

    /** {rateTerpilih, jenis}. Tidak pernah memilih upsample bila ada rate <= stream. */
    public static int[] chooseRate(int streamRate, int[] supported) {
        if (streamRate <= 0 || supported == null || supported.length == 0)
            return new int[]{0, RATE_NONE};
        int down = 0, up = 0;
        for (int r : supported) {
            if (r <= 0) continue;
            if (r == streamRate) return new int[]{r, RATE_EXACT};
            if (r < streamRate && r > down) down = r;
            if (r > streamRate && (up == 0 || r < up)) up = r;
        }
        if (down > 0) return new int[]{down, RATE_DOWN};
        if (up > 0) return new int[]{up, RATE_UP_ONLY};
        return new int[]{0, RATE_NONE};
    }

    // ---- latency ----
    /** ms dari sejumlah frame pada sample rate tertentu; -1 bila tidak valid. */
    public static double latencyMs(int frames, int sampleRate) {
        if (frames < 0 || sampleRate <= 0) return -1;
        return frames * 1000.0 / sampleRate;
    }

    /** Perkiraan rentang latency route {minMs, maksMs} di luar buffer aplikasi. Perkiraan, bukan ukur. */
    public static int[] routeLatencyRangeMs(int route, int btCodec) {
        switch (route) {
            case ROUTE_USB: return new int[]{2, 15};
            case ROUTE_WIRED: case ROUTE_LINE: return new int[]{2, 20};
            case ROUTE_SPEAKER: case ROUTE_EARPIECE: return new int[]{10, 60};
            case ROUTE_HDMI: return new int[]{20, 120};
            case ROUTE_BT:
                if (btCodec == BT_APTX_ADAPTIVE || btCodec == BT_LC3) return new int[]{50, 120};
                if (btCodec == BT_LDAC) return new int[]{120, 300};
                return new int[]{120, 250};   // SBC/AAC/aptX/aptX HD/tidak diketahui
            default: return new int[]{0, 0};
        }
    }

    // ---- probe header format ----
    public static final int FMT_UNKNOWN = 0, FMT_FLAC = 1, FMT_ALAC = 2, FMT_WAVPACK = 3,
            FMT_DSF = 4, FMT_DFF = 5, FMT_WAV = 6, FMT_AAC_M4A = 7, FMT_OGG = 8, FMT_MP3 = 9;

    // dukungan decode yang sudah ada di NovarioN (Nv149Ff/libnvff, Nv172DsdDecoder, Android)
    public static final int SUP_NONE = 0, SUP_ANDROID = 1, SUP_FFMPEG = 2, SUP_DSD_NATIVE = 3;

    public static int support(int fmt) {
        switch (fmt) {
            case FMT_FLAC: case FMT_WAV: case FMT_AAC_M4A: case FMT_OGG: case FMT_MP3:
                return SUP_ANDROID;
            case FMT_ALAC: case FMT_WAVPACK:
                return SUP_FFMPEG;                 // Nv149Ff/libnvff
            case FMT_DSF: case FMT_DFF:
                return SUP_DSD_NATIVE;             // libnvdsd, DST/multichannel fallback libnvff
            default: return SUP_NONE;
        }
    }

    public static boolean isLossless(int fmt) {
        return fmt == FMT_FLAC || fmt == FMT_ALAC || fmt == FMT_WAVPACK
                || fmt == FMT_DSF || fmt == FMT_DFF || fmt == FMT_WAV;
    }

    public static String fmtName(int fmt) {
        switch (fmt) {
            case FMT_FLAC: return "FLAC";
            case FMT_ALAC: return "ALAC";
            case FMT_WAVPACK: return "WavPack";
            case FMT_DSF: return "DSD (DSF)";
            case FMT_DFF: return "DSD (DFF)";
            case FMT_WAV: return "WAV";
            case FMT_AAC_M4A: return "AAC (M4A)";
            case FMT_OGG: return "Ogg";
            case FMT_MP3: return "MP3";
            default: return "";
        }
    }

    private static boolean tag(byte[] b, int off, String s) {
        if (b == null || off < 0 || b.length < off + s.length()) return false;
        for (int i = 0; i < s.length(); i++) if (b[off + i] != (byte) s.charAt(i)) return false;
        return true;
    }

    /** Cari box 'alac' (sample entry: [size 4B]['alac']) dalam jendela terbatas. */
    static boolean scanAlacBox(byte[] b, int limit) {
        if (b == null) return false;
        int n = Math.min(b.length, limit);
        for (int i = 4; i + 4 <= n; i++) {
            if (tag(b, i, "alac")) {
                int size = ((b[i - 4] & 0xff) << 24) | ((b[i - 3] & 0xff) << 16)
                        | ((b[i - 2] & 0xff) << 8) | (b[i - 1] & 0xff);
                if (size >= 36 && size <= 4096) return true;   // ukuran sample entry ALAC masuk akal
            }
        }
        return false;
    }

    /**
     * Probe dari potongan awal berkas (disarankan >= 64 KB untuk M4A agar 'moov' awal ketemu;
     * moov di ekor tidak terlihat dari head saja -> AAC_M4A/UNKNOWN, jujur tidak ditebak ALAC).
     */
    public static int probeFormat(byte[] head) {
        if (head == null || head.length < 4) return FMT_UNKNOWN;
        if (tag(head, 0, "fLaC")) return FMT_FLAC;
        if (tag(head, 0, "wvpk")) return FMT_WAVPACK;
        if (tag(head, 0, "DSD ")) return FMT_DSF;
        if (tag(head, 0, "FRM8") && tag(head, 12, "DSD ")) return FMT_DFF;
        if (tag(head, 0, "RIFF") && tag(head, 8, "WAVE")) return FMT_WAV;
        if (tag(head, 0, "OggS")) return FMT_OGG;
        if (tag(head, 0, "ID3") || (head[0] == (byte) 0xff && (head[1] & 0xe0) == 0xe0)) return FMT_MP3;
        if (tag(head, 0, "caff")) return scanAlacBox(head, 8192) || containsTag(head, "alac", 8192)
                ? FMT_ALAC : FMT_UNKNOWN;   // CAF: format id 'alac' di desc/kuki
        if (tag(head, 4, "ftyp")) {
            if (scanAlacBox(head, 262144)) return FMT_ALAC;
            return FMT_AAC_M4A;             // kontainer MP4/M4A tanpa bukti ALAC di head
        }
        return FMT_UNKNOWN;
    }

    private static boolean containsTag(byte[] b, String s, int limit) {
        int n = Math.min(b.length, limit);
        for (int i = 0; i + s.length() <= n; i++) if (tag(b, i, s)) return true;
        return false;
    }

    // ---- AAudio exclusive low-latency (patch326) ----
    // Nilai ABI AAudio (AAudio.h): sharing EXCLUSIVE=0/SHARED=1; performance
    // NONE=10/POWER_SAVING=11/LOW_LATENCY=12; format PCM_I16=1/PCM_FLOAT=2.
    // Di Android modern Oboe membungkus AAudio untuk jalur ini; NovarioN memakai
    // AAudio langsung (libnvaaudio dlopen), BUKAN library Oboe — label harus jujur.
    public static final int AA_SHARING_EXCLUSIVE = 0, AA_SHARING_SHARED = 1;
    public static final int AA_PERF_NONE = 10, AA_PERF_POWER_SAVING = 11, AA_PERF_LOW_LATENCY = 12;

    /** Engaged jujur: exclusive DAN rate/channel/format persis seperti diminta. */
    public static boolean aaExactGrant(int reqRate, int reqCh, int reqFmt,
                                       int gotRate, int gotCh, int gotFmt, int sharing) {
        return reqRate > 0 && reqCh > 0 && reqFmt > 0
                && sharing == AA_SHARING_EXCLUSIVE
                && gotRate == reqRate && gotCh == reqCh && gotFmt == reqFmt;
    }

    /**
     * 328: probe parameter native perangkat (rate perangkat/stereo/PCM16) hanya berguna
     * bila berbeda dari parameter lagu; bila sama, percobaan exact sudah membuktikannya.
     */
    public static boolean aaNativeProbeDiffers(int songRate, int songCh, int songFmt, int nativeRate) {
        return nativeRate > 0 && (songRate != nativeRate || songCh != 2 || songFmt != 1);
    }

    /** Low-latency hanya bila OS benar-benar memberi performance mode itu (diminta != diberikan). */
    public static boolean aaLowLatencyGranted(int perfMode) {
        return perfMode == AA_PERF_LOW_LATENCY;
    }

    /** Buffer awal low-latency: 2 burst, tidak melebihi kapasitas (capacity<=0 = tidak diketahui). */
    public static int aaInitialBuffer(int burst, int capacity) {
        if (burst <= 0) return 0;
        int want = burst * 2;
        return capacity > 0 ? Math.min(want, capacity) : want;
    }

    /**
     * Tuning adaptif ala Oboe (tuneBufferSizeOnXruns): xrun naik -> buffer tumbuh
     * 1 burst per kejadian tuning, dibatasi kapasitas; tanpa xrun baru buffer
     * tidak berubah (tidak pernah mengecil sendiri, hindari osilasi crackle).
     */
    public static int aaTuneBuffer(int curSize, int burst, int capacity, int xrunDelta) {
        if (curSize <= 0 || burst <= 0 || xrunDelta <= 0) return curSize;
        int want = curSize + burst;
        if (capacity > 0) want = Math.min(want, capacity);
        return Math.max(want, curSize);
    }

    /**
     * Latency stream dari timestamp AAudio: frame yang sudah ditulis tapi belum
     * terdengar = framesWritten - timestampFrames. -1 bila tidak valid
     * (timestamp belum ada / mundur). Ini perkiraan dari laporan OS, bukan ukur akustik.
     */
    public static double aaTimestampLatencyMs(long framesWritten, long timestampFrames, int sampleRate) {
        if (sampleRate <= 0 || timestampFrames <= 0 || framesWritten < timestampFrames) return -1;
        return (framesWritten - timestampFrames) * 1000.0 / sampleRate;
    }

    public static String khz(int rate) {
        if (rate <= 0) return "?";
        if (rate % 1000 == 0) return (rate / 1000) + " kHz";
        String s = String.valueOf(rate / 1000.0);
        return s + " kHz";
    }
}
