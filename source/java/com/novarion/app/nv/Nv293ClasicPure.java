package com.novarion.app.nv;

/**
 * 293 (Nova 2026-12-17 10:41, dua video Clasic): transisi Clasic
 * AutoMix/Crossfade disamakan ke video referensi (Zenith). Frame
 * kedua video diekstrak dan dilihat berdampingan:
 *
 * Referensi: layout DIAM sepanjang transisi. Sampul baru masuk
 * bergeser dari kanan sambil crossfade di atas sampul lama yang
 * tetap di tempatnya (area sampul tidak membesar, tidak ada
 * peregangan), judul/artis/lirik/progress lama ditahan utuh sampai
 * hampir akhir lalu crossfade di tempat ke yang baru (tanpa geser,
 * tanpa judul dobel bertumpuk), label "Mixing" kecil di tengah
 * baris waktu progress, kontrol tidak tertutup dan tidak berpindah.
 *
 * NovarioN sebelum 293: overlay menggambar sampul lama diregangkan
 * setinggi 0,72 layar di atas pill/judul/kontrol (sampul terasa
 * membesar memenuhi layar), judul lama digambar di y tetap 0,60
 * layar sambil geser kiri (dobel dengan judul baru di posisi
 * aslinya), pill "Mixing" menimpa tombol pause, tema/warna lompat
 * seketika saat sampul baru tiba.
 *
 * Helper ini hanya memetakan pecahan transisi f (durasi 246 yang
 * sama: overlap AutoMix dijepit 1800..6000 ms, Crossfade polos
 * 2500 ms) ke alpha/geser/tukar. Pemakai: Nv145PlView (latar
 * Clasic + drawGambar + label Mixing). Kartu (putaran 292) dan
 * Piringan tidak memakai helper ini dan tidak berubah.
 *
 * Gerbang (Nova 10:44, berlaku tiga transisi Kartu/Clasic/
 * Piringan): HANYA Animasi antarmuka Penuh (mot=0) yang memakai
 * transisi khusus. Dikurangi (mot=1), Mati (mot=2) dan Efficient
 * = tanpa transisi khusus, tukar langsung (label Mixing saja).
 */
public final class Nv293ClasicPure {
    private Nv293ClasicPure() {}

    public static final int MOT_PENUH = 0, MOT_DIKURANGI = 1, MOT_MATI = 2;

    /** Geser awal sampul baru, pecahan lebar layar (dari kanan). */
    public static final float SLIDE_W = 0.38f;
    /** Judul/artis mulai crossfade di tempat pada pecahan ini. */
    public static final float TITLE_FROM = 0.78f;
    /** Lirik/progress/album lama ditahan sampai pecahan ini. */
    public static final float HOLD_UNTIL = 0.85f;

    /** Transisi visual Clasic hanya Animasi Penuh, bukan Efficient. */
    public static boolean active(boolean transOn, float f, int mot, boolean efisien) {
        return transOn && f < 1f && !efisien && mot == MOT_PENUH;
    }

    static float smooth(float x) {
        if (x <= 0f) return 0f;
        if (x >= 1f) return 1f;
        return x * x * (3f - 2f * x);
    }

    /** Alpha sampul+blur+tema baru (0..1); lama tetap utuh di bawahnya. */
    public static float coverAlpha(float f) {
        return smooth(f);
    }

    /**
     * Geser sampul baru dari kanan, pecahan lebar layar: SLIDE_W di
     * awal -> 0 di akhir (Penuh saja; selain itu transisi tidak
     * aktif sama sekali, tukar langsung).
     */
    public static float slideFrac(float f, int mot, boolean efisien) {
        if (efisien || mot != MOT_PENUH) return 0f;
        return SLIDE_W * (1f - smooth(f));
    }

    /**
     * Pecahan crossfade judul/artis di tempat: 0 (judul lama utuh)
     * sampai TITLE_FROM, lalu naik ke 1 (judul baru utuh) di akhir.
     * Tidak ada geser judul seperti overlay lama.
     */
    public static float titleFrac(float f) {
        return smooth((f - TITLE_FROM) / (1f - TITLE_FROM));
    }

    /** Lirik/progress/album lama masih ditahan pada pecahan f. */
    public static boolean holdOld(float f) {
        return f < HOLD_UNTIL;
    }

    /** Campur warna ARGB lama->baru menurut alpha sampul (tema ikut meleleh). */
    public static int blend(int oldCol, int newCol, float f) {
        float e = coverAlpha(f);
        int a = ch(oldCol, 24) + Math.round((ch(newCol, 24) - ch(oldCol, 24)) * e);
        int r = ch(oldCol, 16) + Math.round((ch(newCol, 16) - ch(oldCol, 16)) * e);
        int g = ch(oldCol, 8) + Math.round((ch(newCol, 8) - ch(oldCol, 8)) * e);
        int b = ch(oldCol, 0) + Math.round((ch(newCol, 0) - ch(oldCol, 0)) * e);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    static int ch(int col, int shift) {
        return (col >>> shift) & 0xFF;
    }
}
