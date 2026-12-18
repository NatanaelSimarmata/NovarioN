package com.novarion.app.nv;

/**
 * 308 (Nova 2026-12-17 13:12): lagu Lossless tidak bisa disukai — logika murni.
 *
 * Akar (terbukti di smali): MusicService.toggleLike() membaca
 * currentSong.first(); currentSong = database.song(currentMediaMetadata.id).
 * Bila baris lagu belum ada di DB, currentSong null dan toggleLike diam-diam
 * batal (hati overlay sempat membalik optimistis lalu kembali). Baris lagu
 * lokal biasa (LOCAL_<id>) dibuat LocalLibrarySync, tetapi lagu lossless
 * lokal/server memakai id nvl: (ALAC/APE/WV/DSF via FFmpeg, SAF, WebDAV/SMB
 * — Nv149LmLib/Nv149LmPure) dan tidak pernah di-insert ke DB; lagu streaming
 * Lossless (FLAC GD/IA/own-file, id YouTube sama) juga bisa belum berbaris
 * bila dimainkan dari permukaan yang tidak meng-insert. Jalur menu lagu
 * (Nv120Song.like, Nv252Sel.likeAllSync) sudah ensure-insert dulu — hati
 * pemutar satu-satunya yang tidak.
 */
public final class Nv308Pure {
    private Nv308Pure() {}

    /** Id lagu lokal/server kita: LOCAL_<mediaStoreId> atau nvl:m:/d:/s:. */
    public static boolean isLocalId(String id) {
        return id != null && (id.startsWith("LOCAL_") || id.startsWith("nvl:"));
    }

    /**
     * Ensure baris saat lagu mulai diputar hanya untuk id lokal: lagu lokal
     * memang milik perpustakaan DB (LOCAL_ sudah disinkronkan ke sana),
     * sedangkan lagu streaming tidak di-insert paksa di sini (perilaku
     * riwayat/DB lagu biasa tidak berubah) — hatinya ditangani toggle().
     */
    public static boolean ensureOnPlay(String id) { return isLocalId(id); }

    /** Baris sudah ada -> delegasi toggleLike lama persis; belum -> insert dulu. */
    public static boolean needInsert(boolean rowExists) { return !rowExists; }

    /**
     * Setelah insert, toggleLike lama hanya aman didelegasikan bila lagu yang
     * sama masih yang diputar dan flow currentSong sudah memuat barisnya
     * (kalau tidak, toggleLike membaca null / lagu lain).
     */
    public static boolean canDelegate(String tappedId, String currentId, String flowSongId) {
        return tappedId != null && tappedId.equals(currentId) && tappedId.equals(flowSongId);
    }
}
