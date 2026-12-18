package com.novarion.app.nv;

/**
 * 292 (Nova 2026-12-17 10:32, video transisi Kartu): selama
 * AutoMix/Crossfade kartu berputar 3D sampai sampul tidak terlihat
 * dari depan (edge-on), sampul+tema ditukar saat edge-on, lalu kartu
 * membuka lagi ke depan sudah dengan lagu baru. Selama putaran kartu
 * tidak bisa disentuh/diseret. Logika murni (tanpa Android), diuji
 * di qa292; pemakai: Nv145PlView (drawKartu + sentuh + tahan sampul).
 *
 * Sudut: paruh pertama 0 -> +90 derajat (sampul lama menyempit
 * sampai edge-on), paruh kedua -90 -> 0 (sampul baru membuka dari
 * sisi seberang). Arah putar terasa menerus seperti video, muka
 * depan tidak pernah terlihat saat tukar (di f=0,5 kartu tepat
 * edge-on, cos=0), dan punggung kartu (logo+badge) tidak pernah
 * menghadap depan selama transisi. Easing smoothstep per paruh:
 * pelan di awal, melambat menjelang edge-on (jeda tipis seperti
 * video), pelan meninggalkan edge, menetap halus di depan.
 *
 * Gerbang (diperketat Nova 2026-12-17 10:44, berlaku tiga
 * transisi Kartu/Clasic/Piringan): HANYA Animasi antarmuka Penuh
 * (mot=0) yang berputar. Dikurangi (mot=1), Mati (mot=2) dan
 * Efficient = tanpa putaran, tukar langsung, tanpa kunci sentuh.
 * Durasi mengikuti transisi AutoMix/Crossfade yang ada (246:
 * overlap lock dijepit 1800..6000 ms, crossfade polos 2500 ms);
 * helper ini hanya memetakan pecahan waktu -> sudut.
 */
public final class Nv292KartuPure {
    private Nv292KartuPure() {}

    public static final int MOT_PENUH = 0, MOT_DIKURANGI = 1, MOT_MATI = 2;

    /** Putaran hanya Animasi Penuh dan bukan Efficient (Nova 10:44). */
    public static boolean rotates(int mot, boolean efisien) {
        return !efisien && mot == MOT_PENUH;
    }

    /** Pecahan transisi 0..1 dari waktu berjalan (durasi 246). */
    public static float frac(long elapsedMs, long durMs) {
        if (durMs <= 0 || elapsedMs <= 0) return elapsedMs > 0 && durMs <= 0 ? 1f : 0f;
        float f = elapsedMs / (float) durMs;
        return f >= 1f ? 1f : f;
    }

    static float smooth(float x) {
        if (x <= 0f) return 0f;
        if (x >= 1f) return 1f;
        return x * x * (3f - 2f * x);
    }

    /**
     * Sudut rotY kartu (derajat) pada pecahan f: 0 di f=0,
     * +90 tepat sebelum tukar, -90 tepat sesudah tukar, 0 di f=1.
     * Mati/Efisien atau di luar transisi = 0 (tukar langsung).
     */
    public static float rotY(float f, int mot, boolean efisien) {
        if (!rotates(mot, efisien) || f <= 0f || f >= 1f) return 0f;
        if (f < 0.5f) return 90f * smooth(f * 2f);
        return -90f + 90f * smooth((f - 0.5f) * 2f);
    }

    /** Sampul+tema baru hanya tampil mulai paruh kedua (sesudah edge-on). */
    public static boolean showNew(float f) {
        return f >= 0.5f;
    }

    /**
     * Sentuh/drag kartu dikunci selama putaran berjalan. Tanpa
     * putaran (Mati/Efisien) tidak ada kunci: tidak ada gerakan
     * yang perlu dilindungi dan tukar langsung.
     */
    public static boolean locked(boolean transOn, float f, int mot, boolean efisien) {
        return transOn && f < 1f && rotates(mot, efisien);
    }

    /** Sisa ms sampai titik tukar (edge-on), untuk melepas sampul tertahan. */
    public static long msToSwap(long elapsedMs, long durMs) {
        if (durMs <= 0) return 0L;
        long left = durMs / 2L - elapsedMs;
        return left > 0L ? left : 0L;
    }
}
