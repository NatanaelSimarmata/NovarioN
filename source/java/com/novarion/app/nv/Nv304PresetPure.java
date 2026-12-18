package com.novarion.app.nv;

/**
 * 304 (Nova 2026-12-17): preset tujuan ekspor Buat Proyek Video — pilihan
 * tunggal yang saling eksklusif: tanpa preset / Siap TikTok (OBX, 303) /
 * WhatsApp Status / Instagram. Logika murni (tanpa android.*) supaya bisa
 * diuji di host; UI + prefs ada di Nv156Ex.
 *
 * Preset hanya MENGARAHKAN pilihan seperti OBX: sesudah preset dipilih,
 * slider manual tetap bisa diubah (sentuhan slider membatalkan bagian
 * preset itu: resolusi -> ukuran eksak lepas, bitrate -> override lepas).
 * Label jujur di sheet: preset membantu, platform tetap bisa mengompres,
 * tidak dijamin lossless.
 */
public final class Nv304PresetPure {
    private Nv304PresetPure() {}

    public static final int NONE = 0, OBX = 1, WA = 2, IG = 3;

    /** WhatsApp Status: 720x1280, 30 FPS, bitrate video <= 1,3 Mbps, maks 90 detik. */
    public static final int WA_W = 720, WA_H = 1280, WA_BPS = 1300000;
    public static final long WA_MAX_MS = 90000L;
    /** Instagram: 1080x1920, H.264 (encoder ekspor memang AVC), bitrate tinggi 20 Mbps. */
    public static final int IG_W = 1080, IG_H = 1920, IG_BPS = 20000000;

    public static boolean valid(int p) { return p >= NONE && p <= IG; }

    /**
     * Pilihan tersimpan: kunci baru preset304 menang; bila belum ada (build
     * sebelum 304), toggle OBX lama (obx303) menjadi preset OBX. Bawaan NONE.
     */
    public static int migrate(boolean hasPreset, int savedPreset, boolean savedObx) {
        if (hasPreset) return valid(savedPreset) ? savedPreset : NONE;
        return savedObx ? OBX : NONE;
    }

    /** Ukuran eksak preset {w,h}; null = ikut aspek proyek (NONE/OBX). */
    public static int[] exactSize(int p) {
        if (p == WA) return new int[]{WA_W, WA_H};
        if (p == IG) return new int[]{IG_W, IG_H};
        return null;
    }

    /** Batas durasi ekspor preset (ms); 0 = tanpa batas preset. */
    public static long maxDurMs(int p) { return p == WA ? WA_MAX_MS : 0L; }

    /**
     * Durasi ekspor efektif: WA memotong ekspor ke 90 detik pertama bila
     * proyek lebih panjang (proyeknya sendiri tidak diubah); preset lain
     * tidak memotong. durMs <= 0 diteruskan apa adanya.
     */
    public static long cutMs(long durMs, int p) {
        long cap = maxDurMs(p);
        return cap > 0 && durMs > cap ? cap : durMs;
    }

    public static boolean cuts(long durMs, int p) { return cutMs(durMs, p) != durMs; }

    /** Baris slider yang diarahkan preset: {resolusi, fps, bitrate}. */
    public static boolean[] directs(int p) {
        if (p == WA) return new boolean[]{true, true, true};
        if (p == IG) return new boolean[]{true, false, true};    // FPS tidak disebut Nova: jangan disentuh
        if (p == OBX) return new boolean[]{true, true, false};   // 303: 1080p60, bitrate manual
        return new boolean[]{false, false, false};
    }

    /**
     * Arahkan pilihan ke preset (indeks slider + override bitrate eksak).
     * WA bitrate 1,3 Mbps tidak ada di langkah slider (7/12/15/20), jadi
     * dibawa sebagai Sel.bpsX dan slider bitrate diparkir di langkah
     * terendah; menyentuh slider bitrate melepas override (manual menang).
     * IG 20 Mbps = langkah slider teratas, tanpa override.
     */
    public static void direct(Nv156ExPure.Sel s, int p) {
        if (s == null) return;
        if (p == WA) {
            s.r = 0;        // 720p -> eksak 720x1280
            s.f = 1;        // 30 FPS
            s.b = 0;        // parkir; bitrate asli di bpsX
            s.bpsX = WA_BPS;
        } else if (p == IG) {
            s.r = 1;        // 1080p -> eksak 1080x1920
            s.b = 3;        // 20 Mbps
            s.bpsX = 0;
        } else if (p == OBX) {
            s.r = 1;        // 1080p (303)
            s.f = 3;        // 60 FPS (303)
            s.bpsX = 0;
        } else {
            s.bpsX = 0;
        }
    }

    /**
     * Jumlah sample PCM interleaved untuk lenMs (potong audio mengikuti
     * potongan video WA, supaya durasi MP4 tidak lebih panjang dari video).
     * Tidak pernah melebihi data yang ada; lenMs <= 0 = tidak dipotong.
     */
    public static int trimSamples(int dataLen, int rate, int ch, long lenMs) {
        if (dataLen <= 0 || rate <= 0 || ch <= 0 || lenMs <= 0) return Math.max(0, dataLen);
        long frames = lenMs * rate / 1000L;
        long n = frames * ch;
        if (n >= dataLen) return dataLen;
        return (int) Math.max(0, n);
    }
}
