package com.novarion.app.nv;

/**
 * 279 (Nova tes 1.18: tombol Back HP macet lagi): keputusan murni agar
 * Back tidak pernah mati permanen. Jalur T lama (ACTION_DOWN, menu dulu,
 * antrean dulu, lirik lebar, collapse terverifikasi + nudge 40 ms) tidak
 * diubah; yang ditambah hanya kedaluwarsa/guard pada keadaan yang bisa
 * menelan Back tanpa batas:
 *
 * - {@code Nv145Pl.following} dulu menelan Back selamanya bila loop
 *   follow overlay tidak pernah jalan lagi (view ter-detach/diganti
 *   attach(), jendela tak terlihat): ours() true tanpa syarat progres/
 *   umur, act() no-op. Sekarang following hanya menelan selama masih
 *   segar (<= batas followExpired 170: 3000 ms) DAN player masih di atas
 *   mini; lewat itu dianggap basi, dibersihkan, dan tekanan dinilai
 *   normal (collapse/navigasi seperti biasa).
 * - Lirik lebar yang terbuka tapi overlay-nya tidak terlihat tidak boleh
 *   menelan Back secara tak terlihat; flag dibersihkan dan Back lanjut
 *   ke collapse.
 * - Callback bounds mini scrub 274 berdenyut tiap frame selama sheet
 *   bergerak (collapse Back termasuk); post ke main thread digabung
 *   (coalesce) maks sekali per 120 ms, nilai terakhir yang dipakai.
 */
public final class Nv279BackPure {
    private Nv279BackPure() {}

    /** Batas segar following: sama dengan deadline followExpired (170). */
    public static final long FOLLOW_MAX_MS = 3000L;
    /** Di bawah ini player sudah mini: following tidak menelan Back. */
    public static final float FOLLOW_MIN_PROGRESS = 0.02f;
    /** Jarak minimum antar-post bounds strip mini ke main thread. */
    public static final long BOUNDS_POST_MS = 120L;

    /**
     * True hanya bila collapse benar-benar sedang berjalan sekarang.
     * Seretan jari yang masih ditahan (dragging) selalu segar: Back di
     * tengah seretan lambat tidak boleh melawan jari.
     */
    public static boolean followSwallows(boolean following, long sinceMs,
                                         long nowMs, float playerProgress,
                                         boolean dragging) {
        if (!following || playerProgress <= FOLLOW_MIN_PROGRESS) return false;
        if (dragging) return true;
        return sinceMs > 0L && nowMs - sinceMs <= FOLLOW_MAX_MS;
    }

    /** following yang tidak lagi menelan = basi, wajib dibersihkan. */
    public static boolean followStale(boolean following, long sinceMs,
                                      long nowMs, float playerProgress,
                                      boolean dragging) {
        return following && !followSwallows(following, sinceMs, nowMs,
                playerProgress, dragging);
    }

    /** Back menutup lirik lebar hanya bila mode itu benar-benar terlihat. */
    public static boolean wideConsumes(boolean lyricsOpen, boolean landscape,
                                       boolean overlayVisible, float overlayAlpha) {
        return lyricsOpen && !landscape && overlayVisible && overlayAlpha > 0.5f;
    }

    /** Post bounds baru hanya bila tidak ada yang menunggu dan jeda cukup. */
    public static boolean boundsPostDue(long lastPostMs, long nowMs, boolean pending) {
        return !pending && nowMs - lastPostMs >= BOUNDS_POST_MS;
    }
}
