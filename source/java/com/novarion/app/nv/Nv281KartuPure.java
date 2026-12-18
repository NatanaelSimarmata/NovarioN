package com.novarion.app.nv;

/**
 * 281 (Nova 2026-12-17 07:13): air Kartu lebih sensitif, bass kuat
 * getaran ombak lebih tinggi. Logika murni (tanpa Android) pemetaan
 * bass/kick -> kekuatan + amplitudo + kecepatan air Kartu, diuji di
 * qa281. Menggantikan pemetaan linear 244 di Nv145PlView.drawKartu;
 * gerbang lama dipertahankan persis: gelombang mengikuti bass hanya
 * Animasi Penuh, Dikurangi tenang (x0,06 sejak 296), Mati/Efisien/jeda
 * (animate=false dari pemanggil) target 0 = air tenang berhenti.
 * Badge punggung kartu tidak disentuh.
 *
 * Kenapa dulu terasa kurang: bassAmp NvVis.Engine sudah ternormalisasi
 * puncak 0..1, tetapi 244 menghaluskannya lagi (attack 0,45/frame)
 * lalu memetakan linear ke k air 0,46..1,0, padahal "rough/chop"
 * Nv122Water baru mulai di k>0,6 (bass>0,26) dan amplitudo puncaknya
 * mentok di tall=2,6 saat bass=1 persis.
 *
 * 281: (1) sensitivitas: deadzone kecil 0,06 (bass lemah/derau tetap
 * tenang, tidak berlebihan) lalu kurva gamma 0,75 mengangkat bass
 * menengah; kick transient dihitung 0,95 (dulu 0,8). (2) respons
 * cepat: attack tau 24 ms (dulu setara ~27 ms pada 60 fps dan makin
 * cepat tak terkendali di 120 fps karena per-frame; sekarang
 * berbasis dt), release tau 280 ms seperti dulu agar tidak berkedip.
 * (3) amplitudo: pengali khusus Kartu 1,0..1,75 yang baru naik di
 * atas bass terhalus 0,35 (bass lemah persis seperti dulu), mulus
 * smoothstep, mentok 1,75 — perpindahan piksel air tetap dicerminkan
 * (mirror-wrap) di Nv122Water, jadi tidak clipping/keluar batas.
 * Template video pemakai Nv122Water lain tidak berubah (pengali
 * bawaan 1,0).
 *
 * 291: deadzone 0,04, gamma 0,65, k 0,50+0,50*bass^0,70, ampMul
 * puncak 2,6, speed 0,60+3,2*bass, Dikurangi x0,08.
 * 296 (Nova: ombak masih kurang kuat): gamma 0,58, k pangkat 0,60,
 * ampMul mulai bass 0,18 puncak 3,4, speed 0,65+4,6*bass, attack
 * tau 18 ms / release 340 ms, plus foam() untuk buih/whitecap +
 * chop ekstra di Nv122Water (0 saat ampMul=1, jadi template video
 * dan bass lemah persis seperti dulu). Dikurangi diturunkan x0,06
 * agar k maksnya tetap <0,6 (di bawah ambang rough) walau kurva
 * Penuh makin curam; Mati/Efisien/jeda tetap target+speed 0.
 *
 * 299 TSUNAMI (tes 1.21 Nova: masih kurang, "sekuat-kuatnya sampai
 * ke TSUNAMI"): target gamma + waterK + gerbang TIDAK diubah sama
 * sekali (bass lemah + Dikurangi persis 296), kekuatan hanya dari
 * ampMul puncak 3,4 -> 5,8, speed Penuh kuadrat puncak 5,25 ->
 * 7,65 (bass lemah justru lebih lambat dari 296), attack tau
 * 18 -> 12 ms / release 340 -> 380 ms, dan koefisien foam/chop/
 * spec/lereng Nv122Water jauh lebih besar. foam() diskala ulang
 * 0 di ampMul 1, 1 di puncak 5,8. mirrorWrap() cermin segitiga
 * sejati agar px/py tetap di dalam bitmap pada perpindahan
 * tsunami (cermin sekali + jepit tepi lama akan membuat coretan
 * tepi); untuk rentang lama/template hasilnya identik.
 */
public final class Nv281KartuPure {
    private Nv281KartuPure() {}

    public static final int MOT_PENUH = 0, MOT_DIKURANGI = 1, MOT_MATI = 2;

    static float clamp01(float v) {
        if (Float.isNaN(v) || v <= 0f) return 0f;
        return v >= 1f ? 1f : v;
    }

    /**
     * Target bass terhalus 0..1 dari bacaan mesin visual.
     * animate=false (jeda/Efisien) atau Animasi Mati -> 0.
     * Dikurangi -> hasil kurva x0,06 (tenang, sejak 296).
     */
    public static float target(float bassAmp, float kickV, int mot, boolean animate) {
        if (!animate || mot == MOT_MATI) return 0f;
        float raw = Math.max(clamp01(bassAmp), clamp01(kickV) * 0.95f);
        float x = clamp01((raw - 0.04f) / 0.96f);   // deadzone bass lemah
        float shaped = (float) Math.pow(x, 0.58);   // 296 angkat bass menengah lebih kuat
        return mot == MOT_DIKURANGI ? shaped * 0.06f : shaped; // 296 Dikurangi tetap tenang (k<0,6)
    }

    /**
     * Penghalusan berbasis dt: attack tau 12 ms (299 tsunami,
     * hentakan bass langsung menghantam), release tau 380 ms
     * (ombak bertahan antar ketukan, tidak berkedip). dt dibatasi
     * 0..64 ms agar jeda gambar panjang tidak membuat lompatan.
     */
    public static float smooth(float cur, float tgt, long dtMs) {
        float c = clamp01(cur), t = clamp01(tgt);
        if (dtMs <= 0) return c;
        long dt = dtMs > 64 ? 64 : dtMs;
        double tau = t > c ? 12.0 : 380.0; // 299 (296: 18/340)
        float k = (float) (1.0 - Math.exp(-dt / tau));
        return clamp01(c + (t - c) * k);
    }

    /**
     * Kekuatan air k untuk Nv122Water: 0,46 tenang .. 1,0 bass penuh
     * (lantai/puncak sama seperti 244), kurva pangkat 0,85 di tengah
     * agar rough/chop (mulai k>0,6) terasa sejak bass ~0,2, bukan 0,26+.
     */
    public static float waterK(float bass) {
        return 0.50f + 0.50f * (float) Math.pow(clamp01(bass), 0.60); // 296 rough lebih awal/kuat
    }

    /**
     * Pengali amplitudo ombak khusus Kartu: 1,0 sampai bass 0,18
     * (bass lemah tidak berubah dari 296), naik smoothstep ke 5,8
     * di bass 1 (299 TSUNAMI; 296 puncak 3,4, 291 puncak 2,6).
     */
    public static float ampMul(float bass) {
        float s = clamp01((clamp01(bass) - 0.18f) / 0.82f);
        float sm = s * s * (3f - 2f * s);
        return 1f + 4.8f * sm; // 299: puncak 5,8
    }

    /**
     * 299: kekuatan buih/whitecap + chop ekstra 0..1 diturunkan dari
     * ampMul Kartu: 0 saat ampMul<=1 (template video + bass lemah
     * persis seperti dulu), 1 di puncak ampMul 5,8. Dipakai
     * Nv122Water hanya untuk ambang/gain spec, kontras lereng, dan
     * bobot lapisan chop yang sudah ada — tanpa blur/sampling baru.
     */
    public static float foam(float ampMul) {
        return clamp01((ampMul - 1f) / 4.8f);
    }

    /**
     * 299: cermin segitiga sejati ke 0..n-1 untuk koordinat piksel
     * hasil perpindahan ombak tsunami (bisa berkali-kali lebar
     * bitmap). Dipanggil Nv122Water hanya saat px/py keluar batas,
     * jadi loop piksel normal tidak bertambah. Untuk rentang cermin
     * sekali lama (-(n-1)..2n-2, termasuk semua template ampMul=1)
     * hasilnya identik dengan kode lama.
     */
    public static int mirrorWrap(int v, int n) {
        if (n <= 1) return 0;
        int period = 2 * n - 2;
        int m = v % period;
        if (m < 0) m += period;
        return m < n ? m : period - m;
    }

    /**
     * Kecepatan fase air (pengali dt ms): Penuh kuadrat
     * 0,65 + 2,2*bass + 4,8*bass^2 (299; puncak 7,65, bass 0,5 sama
     * dengan 296, bass lemah lebih lambat/tenang dari 296),
     * Dikurangi tetap 0,22, Mati/tidak animate 0.
     */
    public static float speed(float bass, int mot, boolean animate) {
        if (!animate || mot == MOT_MATI) return 0f;
        if (mot == MOT_DIKURANGI) return 0.22f;
        float b = clamp01(bass);
        return 0.65f + 2.2f * b + 4.8f * b * b; // 299 puncak 7,65
    }
}
