package com.novarion.app.nv;

/**
 * 313 (Nova 2026-12-17, foto Penyimpanan): "Penyimpanan buat lagu
 * tersimpan di cache" — aturan murni daftar lagu di cache lagu
 * (playerCache SimpleCache), tanpa Android, diuji di qa313.
 *
 * Akar kunci cache (terbukti dari smali base/):
 *  - MediaItemExtKt.toMediaItem: customCacheKey = MediaMetadata.id.
 *  - CacheFormatPin.playerLayerKeys (id 13): kunci playerCache =
 *    DataSpec.key tanpa awalan "nodl:", atau URI bila key kosong.
 *  - Nv152Aq: aliran kualitas tinggi/lossless memakai kunci
 *    "nvaq:<id>" agar byte-nya terpisah dari byte YouTube lagu sama.
 * Jadi satu lagu bisa punya dua kunci (<id> + nvaq:<id>); daftar
 * mengelompokkannya jadi satu baris. Kunci URI / tak dikenal bukan
 * lagu yang bisa diberi judul — dihitung sebagai data cache lain.
 */
public final class Nv313CachePure {
    private Nv313CachePure() {}

    /** Batas baris yang digambar di halaman (terbaru dulu); hapus-semua tetap semua. */
    public static final int MAX_ROWS = 300;

    /** Kunci cache -> id lagu, atau null bila bukan kunci lagu (URI/kosong). */
    public static String songIdOf(String key) {
        if (key == null) return null;
        String k = key.trim();
        if (k.startsWith("nodl:")) k = k.substring(5);
        if (k.startsWith("nvaq:")) k = k.substring(5);
        if (k.length() == 0) return null;
        if (k.contains("://")) return null;   // kunci URI: bukan id lagu
        return k;
    }

    /** True untuk salinan kualitas tinggi/lossless (kunci nvaq:<id>). */
    public static boolean isAlt(String key) {
        if (key == null) return false;
        String k = key.trim();
        if (k.startsWith("nodl:")) k = k.substring(5);
        return k.startsWith("nvaq:") && k.length() > 5;
    }

    /** Persen tersimpan 0..100, atau -1 bila panjang total tidak diketahui. */
    public static int percent(long cachedBytes, long totalBytes) {
        if (totalBytes <= 0) return -1;
        if (cachedBytes <= 0) return 0;
        long p = cachedBytes * 100L / totalBytes;
        return p > 100 ? 100 : (int) p;
    }

    /** Utuh hanya bila SimpleCache.isCached membuktikan, atau byte >= total yang diketahui. */
    public static boolean whole(long cachedBytes, long totalBytes, boolean isCachedWhole) {
        return isCachedWhole || (totalBytes > 0 && cachedBytes >= totalBytes);
    }

    /** Urutan daftar: sentuhan terakhir terbaru dulu, id sebagai penentu seri. */
    public static int compareTouch(long aTouch, String aId, long bTouch, String bId) {
        if (aTouch != bTouch) return aTouch > bTouch ? -1 : 1;
        String x = aId == null ? "" : aId, y = bId == null ? "" : bId;
        return x.compareTo(y);
    }

    /** Baris yang digambar dari total lagu dikenal (tidak pernah negatif / melebihi total). */
    public static int shownRows(int totalSongs) {
        if (totalSongs <= 0) return 0;
        return Math.min(totalSongs, MAX_ROWS);
    }
}
