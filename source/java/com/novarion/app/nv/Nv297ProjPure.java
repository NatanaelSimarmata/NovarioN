package com.novarion.app.nv;

/**
 * 297 (Nova 2026-12-17): batas durasi editor Buat Proyek > Video.
 * Proyek/editing maks 10 menit, satu lagu (bagian/momen) maks 5 menit
 * di dalam video. Sebelumnya total maks 3 menit (Nv122Lv.maxTotal)
 * dan per lagu maks 1 menit (Nv122Ed.maxSeg), jadi kedua batas
 * DINAIKKAN ke angka Nova, bukan diturunkan.
 *
 * Semantik lama dipertahankan: batas per lagu adalah panjang di
 * VIDEO (out = len / tempo), jadi sumber boleh lebih panjang saat
 * tempo dipercepat dan harus lebih pendek saat tempo diperlambat —
 * persis cara segLim lama menghitung (maxSeg x speed).
 *
 * Murni, tanpa Android. Public: aturan akses lintas paket.
 * Pemakai: Nv122Lv (total), Nv122Ed (per lagu + clamp tambah/
 * restore/undo/setLen), Nv122LvR (total render), Nv138EdTpl
 * (durasi slot template galeri/impor). Cermin literal 300000 di
 * Nv186Pure/Nv180Pure/Nv181Pure/Nv181Imp (impor satu bagian lagu)
 * agar berkas murni lama tetap berdiri sendiri di QA-nya.
 */
public final class Nv297ProjPure {
    private Nv297ProjPure() {}

    /** Durasi proyek/timeline/ekspor maks: 10 menit. */
    public static final long MAX_TOTAL_MS = 600000L;
    /** Satu lagu/bagian maks di dalam video: 5 menit. */
    public static final long MAX_SONG_MS = 300000L;
    /** Minimum per bagian yang sudah ada (tidak diubah 297). */
    public static final long MIN_SEG_MS = 5000L;

    /** Span timeline dijepit ke batas proyek (negatif/nol -> 0). */
    public static long clampTotal(long spanMs) {
        if (spanMs <= 0) return 0;
        return Math.min(MAX_TOTAL_MS, spanMs);
    }

    /** Tempo aman: tidak valid/<=0 dianggap 1. */
    public static float speed(float sp) {
        return sp > 0f && !Float.isNaN(sp) && !Float.isInfinite(sp) ? sp : 1f;
    }

    /** Panjang sumber maks agar bagian di video tidak lewat 5 menit. */
    public static long maxSegSource(float sp) {
        return Math.max(1L, Math.round(MAX_SONG_MS * speed(sp)));
    }

    /**
     * Panjang sumber dijepit ke batas per lagu. Hanya memotong dari
     * atas (bagian pendek/template lama tidak diubah), lantai 1 ms
     * agar klip tidak jadi nol/negatif dari data rusak.
     */
    public static long clampSegLen(long lenMs, float sp) {
        if (lenMs <= 0) return 1L;
        return Math.min(lenMs, maxSegSource(sp));
    }

    /** true bila clampSegLen benar-benar memotong (untuk toast jujur). */
    public static boolean segCapped(long lenMs, float sp) {
        return lenMs > maxSegSource(sp);
    }

    /**
     * Durasi slot template (galeri/impor) yang aman: tidak lewat
     * batas proyek, dan bila ada bagian lagu, tidak lewat jumlah
     * panjang bagian yang sudah dijepit per lagu — slot di luar
     * durasi proyek tidak akan pernah tampil di ekspor.
     * partsSumMs <= 0 artinya tidak ada bagian (slot saja).
     */
    public static long clampTplDur(long durMs, long partsSumMs) {
        long d = clampTotal(durMs);
        if (partsSumMs > 0) d = Math.min(d, clampTotal(partsSumMs));
        return d;
    }
}
