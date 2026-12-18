package com.novarion.app.nv;

/**
 * 288 (Nova video 1.22, Back lag): keputusan murni stall-retry collapse.
 *
 * Bukti video (contact sheet 4 fps + diff frame native): dua kali Back
 * dari player Clasic penuh polanya sama — sheet melompat satu frame ke
 * tengah (nudge snapDown 0,45 di tick 40 ms, Nv169Back 204), lalu DIAM
 * ~0,33-0,42 dtk di tengah layar, lalu melompat/spring ke mini.
 * Expand (tap mini) di video yang sama mulus tanpa diam, jadi bukan
 * main thread/glass blur yang membeku: spring collapse pertama batal
 * (bounds-recreate animateTo, sebab lama sejak r18), nudge memindahkan
 * sheet ke progress ~0,55, dan di titik itu tidak ada yang
 * menggerakkannya lagi:
 * - Nv169BackPure.shouldRetry butuh progress > 0,9 (gagal, sudah 0,55);
 * - Nv169BackPure.verifyDone butuh minProgress < 0,5 (gagal, min ~0,55);
 * - satu-satunya penyelamat Nv170BackPure.shouldRetryStalled menunggu
 *   diam >= 280 ms DAN elapsed >= 300 ms pada grid tick 80 ms, jadi
 *   freeze terasa 360-440 ms. Itulah lag-nya.
 *
 * Perbaikan di Nv169Back: tepat setelah nudge, collapse() diterbitkan
 * ulang pada state terbaru agar spring melanjutkan sisa perjalanan
 * saat itu juga (panggilan yang sama yang dulu baru datang ~320 ms
 * kemudian). Fungsi di sini adalah pengaman kedua bila spring kedua
 * pun batal di tengah: tanpa jari menyeret (dragging false) diam
 * 120 ms sudah cukup bukti spring mati — spring stiffness 1500 yang
 * hidup menggerakkan progress > 0,005 tiap tick 80 ms — jadi retry
 * tidak perlu menunggu 280 ms. Saat jari menyeret, ambang lama
 * 280/300 ms dipertahankan persis agar sheet yang ditahan jari tidak
 * dilawan. Jalur T tidak diubah: ACTION_DOWN, menu/antrean/lirik
 * lebar dulu, nudge 40 ms sebesar 0,45, batas retry/minProgress sama.
 */
public final class Nv288BackPure {
    private Nv288BackPure() {}

    /** Diam minimum sebelum retry bila jari tidak menyeret. */
    public static final long STALL_MS_NO_DRAG = 120L;
    /** Elapsed minimum sebelum retry bila jari tidak menyeret. */
    public static final long ELAPSED_MS_NO_DRAG = 160L;
    /** Ambang lama 170 saat jari menyeret: jangan lawan jari. */
    public static final long STALL_MS_DRAG = 280L;
    public static final long ELAPSED_MS_DRAG = 300L;

    /**
     * True bila collapse terbukti macet di tengah: belum dekat mini
     * (minProgress > 0,5, sama seperti 170 — pengguna tidak expand
     * ulang dari mini), progress masih di atas mini, retry belum
     * habis, dan progress diam melewati ambang sesuai keadaan jari.
     */
    public static boolean shouldRetryStalled(float progress, float minProgress,
                                             int retriesUsed, long stallMs,
                                             long elapsedMs, boolean dragging) {
        if (retriesUsed >= 3 || progress <= 0.02f || minProgress <= 0.5f
                || Float.isNaN(progress)) return false;
        if (dragging)
            return stallMs >= STALL_MS_DRAG && elapsedMs >= ELAPSED_MS_DRAG;
        return stallMs >= STALL_MS_NO_DRAG && elapsedMs >= ELAPSED_MS_NO_DRAG;
    }
}
