package com.novarion.app.nv;

/**
 * 307 (Nova 2026-12-17 13:07): zoom manual Kartu (cubit dua jari)
 * + putar manual Piringan (seret melingkar). Klarifikasi Nova:
 * mode ambient BUKAN crossfade — gerakan ambient/ombak/breathing
 * tetap seperti semula, zoom/putar manual ini bukan crossfade
 * dan tidak mengubah transisi AutoMix Kartu (292) maupun morph
 * Piringan (246). Logika murni (tanpa Android), diuji di qa307;
 * pemakai: Nv145PlView.Face (sentuh + gambar).
 *
 * Zoom: cubit 0,8–2,5x mengikuti jari langsung, lepas TETAP di
 * zoom itu (bisa diperiksa), ketuk dua kali di kartu = reset
 * halus ke 1x (Animasi Penuh; Dikurangi/Mati/Efisien langsung
 * 1x tanpa animasi berat). Selama transisi putaran Kartu zoom
 * kembali ke 1x dan cubit dikunci bersama drag-rotasi 209.
 *
 * Putar: seret melingkar di cakram mengubah sudut mengikuti
 * jari persis (delta sudut ternormalisasi, tidak lompat di
 * batas ±180). Lepas: kecepatan seret diteruskan lalu ramp
 * spinInto lama menariknya ke kecepatan normal (48 dtk/s saat
 * main, 0 saat jeda) — sudut tidak pernah lompat. Dikurangi/
 * Mati/Efisien: tanpa lemparan, langsung kecepatan normal.
 */
public final class Nv307Pure {
    private Nv307Pure() {}

    // ---------------------------------------------------------- zoom Kartu
    public static final float ZOOM_MIN = 0.8f, ZOOM_MAX = 2.5f;

    /** Jepit zoom 0,8–2,5x; NaN/tidak valid = 1x (ukuran normal). */
    public static float clampZoom(float z) {
        if (Float.isNaN(z) || Float.isInfinite(z)) return 1f;
        return z < ZOOM_MIN ? ZOOM_MIN : (z > ZOOM_MAX ? ZOOM_MAX : z);
    }

    /** Jarak dua jari (px). */
    public static float span(float x0, float y0, float x1, float y1) {
        float dx = x1 - x0, dy = y1 - y0;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    /**
     * Zoom cubit dari zoom+span awal cubit ke span sekarang.
     * Span awal/sekarang tidak valid (0/NaN) = zoom awal terjepit,
     * tidak pernah melompat.
     */
    public static float pinchZoom(float startZoom, float startSpan, float curSpan) {
        if (!(startSpan > 0f) || !(curSpan > 0f)
                || Float.isNaN(startSpan) || Float.isNaN(curSpan))
            return clampZoom(startZoom);
        return clampZoom(startZoom * curSpan / startSpan);
    }

    /**
     * Langkah zoom menuju target (reset ketuk-dua-kali / kembali
     * 1x saat transisi). animate=false (Dikurangi/Mati/Efisien)
     * = langsung target, tanpa animasi berat. Cubit sendiri
     * tidak lewat sini: zoom mengikuti jari langsung.
     */
    public static float easeZoom(float cur, float target, long dtMs, boolean animate) {
        float tgt = clampZoom(target);
        if (!animate) return tgt;
        if (dtMs <= 0) return clampZoom(cur);
        if (dtMs > 250) dtMs = 250;   // jeda gambar: tidak lompat jauh
        float k = (float) (1 - Math.exp(-dtMs / 140.0));
        float n = cur + (tgt - cur) * k;
        return Math.abs(n - tgt) < 0.001f ? tgt : clampZoom(n);
    }

    /** Ketuk dua kali: jeda 1–350 ms dan titik dekat ketukan pertama. */
    public static boolean isDoubleTap(long dtMs, float distPx, float maxDistPx) {
        return dtMs > 0 && dtMs <= 350 && distPx >= 0f && distPx <= maxDistPx;
    }

    /**
     * Cubit boleh mulai: hanya Kartu, panel lirik tertutup, tidak
     * selama kunci transisi putaran 292. Efek 3D Normal/Nonaktif
     * dan Dikurangi tetap boleh (zoom bukan efek 3D/ambient).
     */
    public static boolean pinchAllowed(boolean kartuLayout, boolean lyricsOpen,
                                       boolean transitionLocked) {
        return kartuLayout && !lyricsOpen && !transitionLocked;
    }

    // ---------------------------------------------------------- putar Piringan
    /** Sudut titik terhadap pusat cakram, derajat layar (y ke bawah). */
    public static float angleDeg(float cx, float cy, float x, float y) {
        return (float) Math.toDegrees(Math.atan2(y - cy, x - cx));
    }

    /** Selisih sudut terpendek prev->cur, (-180, 180]; batas ±180 tidak lompat. */
    public static float deltaAngle(float prev, float cur) {
        float d = (cur - prev) % 360f;
        if (d > 180f) d -= 360f;
        else if (d <= -180f) d += 360f;
        return Float.isNaN(d) ? 0f : d;
    }

    /** Sudut dinormalisasi ke [0, 360) seperti spinA lama. */
    public static float norm360(float a) {
        float n = a % 360f;
        if (n < 0f) n += 360f;
        return Float.isNaN(n) ? 0f : n;
    }

    /**
     * Titik sentuh di cakram yang bisa diputar: di dalam radius
     * cakram (busur seek di 1,075R dicek lebih dulu oleh pemakai)
     * dan tidak terlalu dekat pusat (sudut di pusat tidak stabil).
     */
    public static boolean onDisc(float distPx, float radiusPx, float minDistPx) {
        return radiusPx > 0f && distPx >= minDistPx && distPx <= radiusPx;
    }

    /**
     * Seretan di cakram mulai memutar: jari sudah bergerak lewat
     * slop DAN sudut terkumpul cukup (≥2 derajat) — ketukan dan
     * geseran lurus kecil tidak memutar cakram.
     */
    public static boolean discEngages(float movePx, float slopPx, float accumDeg) {
        return movePx > slopPx && Math.abs(accumDeg) >= 2f;
    }

    /**
     * Tarik ke bawah yang jelas dari cakram = maksud menutup
     * pemutar (gestur lama), bukan memutar: serahkan kembali ke
     * gestur sheet selama putaran belum terkumpul banyak.
     */
    public static boolean collapseIntent(float dx, float dy, float slopPx,
                                         float accumDeg) {
        return dy > slopPx * 2f && dy > Math.abs(dx) * 1.6f
                && Math.abs(accumDeg) < 6f;
    }

    /** Kecepatan sudut sesaat (derajat/detik), dijepit wajar. */
    public static float instVel(float deltaDeg, long dtMs) {
        if (dtMs <= 0) return 0f;
        float v = deltaDeg * 1000f / dtMs;
        if (Float.isNaN(v)) return 0f;
        return v < -1440f ? -1440f : (v > 1440f ? 1440f : v);
    }

    /** Haluskan kecepatan seret (bobot baru 0,35). */
    public static float smoothVel(float vel, float inst) {
        return vel * 0.65f + inst * 0.35f;
    }

    /**
     * Kecepatan awal sesudah lepas (spinV, derajat/detik).
     * Animasi Penuh: lemparan jari diteruskan (jepit ±720),
     * ramp spinInto lama menariknya halus ke normal — sudut
     * menerus, tidak lompat. Dikurangi/Mati/Efisien: langsung
     * kecepatan normal (main = SPIN lama, jeda/Efisien = 0).
     */
    public static float releaseVel(float velDegPerSec, boolean playing,
                                   boolean fullAnim, boolean efisien) {
        if (!fullAnim || efisien)
            return playing && !efisien ? Nv145PlPure.SPIN_DEG_PER_S : 0f;
        if (Float.isNaN(velDegPerSec)) return playing ? Nv145PlPure.SPIN_DEG_PER_S : 0f;
        return velDegPerSec < -720f ? -720f
                : (velDegPerSec > 720f ? 720f : velDegPerSec);
    }
}
