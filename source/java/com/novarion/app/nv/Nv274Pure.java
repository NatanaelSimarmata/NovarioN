package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 274 P0 (NOTES-273 bagian 1-3): keputusan murni Quick Search overlay,
 * scrub mini-player, dan header antrean. Tanpa android.* agar bisa diuji
 * di host (qa274). Ide fitur terinspirasi BitChord Desktop Revived
 * (GPL-3.0, kredit di Lisensi & kredit); tidak ada kode mereka disalin.
 */
final class Nv274Pure {
    private Nv274Pure() {}

    static final int MAX_RESULTS = 10;
    static final int DEBOUNCE_MS = 300;
    /** Seret keluar pita sejauh ini (dp) = batal, lepas tidak seek. */
    static final float CANCEL_DP = 48f;

    // ------------------------------------------------------------ Quick Search
    /** Query layak dicari: sesudah trim minimal 1 karakter. */
    static boolean queryOk(String q) {
        return q != null && q.trim().length() > 0;
    }

    static String normQuery(String q) {
        return q == null ? "" : q.trim().replaceAll("\\s+", " ");
    }

    /** Respons hanya dipakai bila revision-nya masih yang terbaru. */
    static boolean accept(int revision, int latest) {
        return revision == latest && revision > 0;
    }

    /**
     * Dedup per videoId, urutan asli dipertahankan, maks MAX_RESULTS.
     * Item tanpa id dibuang. Mengembalikan daftar id yang lolos; pemanggil
     * memetakan kembali ke item-nya (Pure tidak tahu tipe item).
     */
    static List<String> dedupIds(List<String> ids) {
        List<String> out = new ArrayList<String>();
        if (ids == null) return out;
        Set<String> seen = new HashSet<String>();
        for (String id : ids) {
            if (id == null || id.trim().length() == 0) continue;
            if (!seen.add(id)) continue;
            out.add(id);
            if (out.size() >= MAX_RESULTS) break;
        }
        return out;
    }

    /** "Lihat semua" tampil hanya bila ada query yang bisa dibuka penuh. */
    static boolean seeAllVisible(String q) { return queryOk(q); }

    // ------------------------------------------------- 278 animasi overlay
    // Tingkat animasi Quick Search: 0 mati (instan), 1 dikurangi, 2 penuh.
    static final int ANIM_OFF = 0, ANIM_REDUCED = 1, ANIM_FULL = 2;

    /**
     * Gerbang animasi overlay (278). glassAmt = Nv269Glass.amt()
     * (0 Tinggi, 1 Normal, 2 Rendah/Efisien — Efisien sudah dipetakan ke
     * 2 di sana); motion = Animasi antarmuka Nv174Ui.motionMode()
     * (0 Penuh, 1 Dikurangi, 2 Mati); systemOff = skala durasi animator
     * sistem 0 (animasi dimatikan di opsi pengembang/aksesibilitas).
     * Rendah/Efisien, Mati, atau sistem mati = tanpa animasi sama sekali
     * (instan, persis perilaku lama); Dikurangi = gerak kecil & singkat;
     * selebihnya penuh. Nilai rusak jatuh ke Normal/Penuh, bukan mati.
     */
    static int animTier(int glassAmt, int motion, boolean systemOff) {
        if (systemOff) return ANIM_OFF;
        if (glassAmt == 2) return ANIM_OFF; // Rendah / Efisien: polos & ringan
        if (motion == 2) return ANIM_OFF;   // Animasi antarmuka: Mati
        if (motion == 1) return ANIM_REDUCED;
        return ANIM_FULL;
    }

    /** Durasi buka (ms). Tinggi (glassAmt 0) sedikit lebih terasa dari Normal. */
    static long enterMs(int tier, int glassAmt) {
        if (tier == ANIM_OFF) return 0L;
        if (tier == ANIM_REDUCED) return 160L;
        return glassAmt == 0 ? 290L : 250L;
    }

    /** Durasi tutup (ms): selalu lebih cepat dari buka, tidak menahan pengguna. */
    static long exitMs(int tier) {
        if (tier == ANIM_OFF) return 0L;
        return tier == ANIM_REDUCED ? 140L : 190L;
    }

    /** Skala awal kartu saat membuka (dari arah FAB); 1 = tanpa skala. */
    static float enterScale(int tier, int glassAmt) {
        if (tier == ANIM_OFF) return 1f;
        // Pivot jauh di bawah kartu (arah FAB), jadi skala dikurangi harus
        // sangat dekat 1 agar gesernya tetap kecil & tenang.
        if (tier == ANIM_REDUCED) return 0.985f;
        return glassAmt == 0 ? 0.90f : 0.93f;
    }

    /** Skala akhir kartu saat menutup (menyusut kembali ke arah FAB). */
    static float exitScale(int tier) {
        if (tier == ANIM_OFF) return 1f;
        return tier == ANIM_REDUCED ? 0.99f : 0.94f;
    }

    /**
     * Jeda muncul baris hasil ke-i (ms): bertahap halus tapi dibatasi,
     * baris terakhir tidak menunggu lama. Mati = 0 (semua instan).
     */
    static long rowDelayMs(int tier, int index) {
        if (tier == ANIM_OFF || index <= 0) return 0L;
        long step = tier == ANIM_REDUCED ? 18L : 32L;
        long cap = tier == ANIM_REDUCED ? 90L : 160L;
        return Math.min(cap, step * index);
    }

    /** Durasi muncul satu baris hasil (ms). */
    static long rowMs(int tier) {
        if (tier == ANIM_OFF) return 0L;
        return tier == ANIM_REDUCED ? 150L : 210L;
    }

    // ------------------------------------------------------------ mini scrub
    /** Fraksi posisi jari di pita, dijepit 0..1. Lebar <=0 = 0. */
    static float fraction(float x, float width) {
        if (width <= 0f || Float.isNaN(x)) return 0f;
        float f = x / width;
        return f < 0f ? 0f : f > 1f ? 1f : f;
    }

    /** Tujuan seek (ms) dari fraksi; durasi tak diketahui (<=0) = -1. */
    static long seekMs(float frac, long durationMs) {
        if (durationMs <= 0) return -1L;
        float f = frac < 0f ? 0f : frac > 1f ? 1f : frac;
        return Math.round(f * (double) durationMs);
    }

    /** Batal bila jari keluar pita vertikal lebih dari CANCEL_DP. */
    static boolean cancelled(float dyDp) {
        return Math.abs(dyDp) > CANCEL_DP;
    }

    /** Lepas jari: seek sekali hanya bila tidak batal dan tujuan sah. */
    static boolean shouldSeek(boolean wasCancelled, long targetMs) {
        return !wasCancelled && targetMs >= 0;
    }

    /** m:ss, atau h:mm:ss bila >= 1 jam. Negatif = 0:00. */
    static String fmt(long ms) {
        long s = ms <= 0 ? 0 : ms / 1000L;
        long h = s / 3600L, m = (s % 3600L) / 60L, sec = s % 60L;
        if (h > 0) return h + ":" + pad(m) + ":" + pad(sec);
        return m + ":" + pad(sec);
    }

    private static String pad(long v) { return v < 10 ? "0" + v : String.valueOf(v); }

    // ------------------------------------------------------------ antrean
    /**
     * Sumber "Diputar dari": judul antrean (album/playlist/radio yang
     * benar-benar diputar) didahulukan; kosong = judul album lagu ini;
     * keduanya kosong = null (baris tidak ditampilkan, tidak mengarang).
     */
    static String playingFrom(String queueTitle, String albumTitle) {
        String q = clean(queueTitle);
        if (q != null) return q;
        return clean(albumTitle);
    }

    static String clean(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.length() == 0) return null;
        return t.length() > 80 ? t.substring(0, 80).trim() : t;
    }

    /** AutoPlay: pref belum pernah ditulis = hidup (perilaku lama terkunci ON). */
    static boolean autoplay(Boolean stored) {
        return stored == null || stored.booleanValue();
    }
}
