package com.novarion.app.nv;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Build;
import android.util.DisplayMetrics;
import java.lang.reflect.Method;
import java.util.HashMap;

/**
 * 271 (Nova 2026-12-16): label tab navigasi bawah kaca ("Perpustakaan"
 * terpotong jadi "erpustak..."). Akar masalah: patch269 memasang fontSize
 * 10sp + SemiBold di smali, tetapi bit default fontSize/fontWeight/
 * letterSpacing/textAlign/softWrap di mask Text tidak dibersihkan, jadi
 * semuanya diabaikan dan label tetap labelSmall 11sp + letterSpacing 0,5sp
 * (Perpustakaan Plus Jakarta Sans = 79,0dp, slot tab di layar 360dp hanya
 * +-65,6dp) lalu terpotong di tengah. Bahkan 10sp SemiBold saja masih
 * 66,8dp, tetap lebih lebar dari slot.
 *
 * Perbaikan di patch271_navlabel.py: mask dibersihkan, letterSpacing 0,
 * textAlign Start, softWrap true, overflow Ellipsis (potong di akhir,
 * bukan tengah), dan fontSize dari sini: ukur lebar teks asli pada 10sp
 * (Plus Jakarta Sans 600, font label aplikasi; diambil max dengan
 * sans-serif bold) lalu kecilkan secukupnya agar pas di slot tab
 * (lebar layar - padding luar kapsul 12+12 - padding dalam 4+4, dibagi
 * 5 tab, margin aman 2dp). Label pendek tetap 10sp; hanya label panjang
 * (Perpustakaan, Bibliotheque, dst) yang mengecil sedikit. Batas bawah
 * 6sp (276): bila masih tidak muat (layar sangat sempit/split-screen), ellipsis
 * di akhir yang bekerja, bukan potong tengah.
 *
 * Dipanggil dari smali paket lain: method harus PUBLIC.
 *
 * 276 (Nova tes 1.18, 2026-12-17): label MASIH terpotong dua sisi.
 * Patch271 terbukti terpasang di work/ hasil build 1.18 (mask 0x18aaa,
 * sp() terpanggil), jadi sebabnya bukan mask lagi, melainkan dua hal
 * yang tidak dihitung 271:
 *  1. Slot ditaksir dari lebar layar SISTEM, padahal aplikasi memasang
 *     LocalDensity sendiri = density sistem x faktor Ukuran tampilan
 *     (Nv157Set.density(): 100% = 1,0625, 125% = 1,275, 150% = 1,4875,
 *     x Kepadatan Rapat/Nyaman/Lega). Lebar layar dalam dp Compose =
 *     lebar sistem / faktor, jadi slot asli lebih sempit dari taksiran
 *     271 (layar sistem 360dp, 100%: slot asli 61,4dp, bukan 65,6dp;
 *     teks hasil shrink 271 = 61,5dp, sudah meluber sebelum margin).
 *     Cache 271 juga tidak memuat faktor, jadi ganti Ukuran tampilan
 *     mengembalikan sp basi. Sekarang faktor ikut dihitung + kunci cache.
 *  2. Tiap tab di-clip RoundedCornerShape(50%) (LiquidBottomTabKt):
 *     radius = 50% dimensi terkecil tab (~32dp), label di bawah ikon
 *     berada di zona lengkung bawah, lebar bebas di garis bawah glyph
 *     hanya slot - ~11dp. Teks yang pas slot pun ujungnya dipotong
 *     lengkung clip dua sisi (P dan n), tanpa ellipsis karena layout
 *     teksnya sendiri muat. Itu sebab potongnya simetris tengah.
 *     Patch276 menurunkan clip tab ke 25% (inset <0,3dp/sisi); kapsul
 *     kaca + indikator lens tidak berubah.
 * Batas bawah turun 7 -> 6sp agar Ukuran tampilan 150% di layar biasa
 * tetap muat (px absolutnya setara ~9sp pada faktor 1,0).
 */
public final class Nv271NavLabel {
    private Nv271NavLabel() {}

    static final float MAX_SP = 10f;
    static final float MIN_SP = 6f;
    /** Faktor Ukuran tampilan 100% (Nv157SetPure.density(100)); cadangan bila baca faktor gagal. */
    static final float DEFAULT_FACTOR = 1.0625f;
    /** Faktor aman: font pilihan pengguna bisa sedikit lebih lebar. */
    static final float SAFETY = 1.03f;

    private static final HashMap<String, Float> CACHE = new HashMap<>();
    private static Object jakarta;      // Typeface, Object agar host-test murni tidak memuat android.*
    private static boolean jakartaTried;

    /** Lebar slot satu tab (dp) untuk lebar layar tertentu, 5 tab. */
    static float slotDp(float screenDp) {
        float slot = (screenDp - 24f - 8f) / 5f - 2f;
        return slot < 24f ? 24f : slot;
    }

    /**
     * 276: lebar layar dalam dp Compose. LocalDensity aplikasi =
     * density sistem x faktor Ukuran tampilan/Kepadatan, jadi layar
     * menyempit dalam dp Compose sebesar faktor itu, sedangkan lebar
     * teks dalam dp (sp x fontScale) tidak berubah.
     */
    static float composeScreenDp(float systemScreenDp, float factor) {
        float f = factor > 0.5f && factor < 2f ? factor : DEFAULT_FACTOR;
        return systemScreenDp / f;
    }

    /** Faktor density aplikasi saat ini (Ukuran tampilan x Kepadatan). */
    static float appFactor() {
        try {
            float f = Nv157Set.density();
            if (f > 0.5f && f < 2f) return f;
        } catch (Throwable ignored) {}
        return DEFAULT_FACTOR;
    }

    /**
     * Ukuran sp agar teks selebar widthDpAt10 (diukur pada 10sp, sudah
     * termasuk fontScale) pas di slotDp. Dibulatkan ke bawah per 0,05sp
     * supaya pembulatan tidak membuat teks meluber lagi.
     */
    static float fit(float widthDpAt10, float slotDp) {
        if (!(widthDpAt10 > 0f) || widthDpAt10 <= slotDp) return MAX_SP;
        float sp = MAX_SP * slotDp / widthDpAt10;
        sp = (float) (Math.floor(sp * 20f) / 20f);
        if (sp < MIN_SP) return MIN_SP;
        return sp > MAX_SP ? MAX_SP : sp;
    }

    /** Cadangan berbasis panjang bila pengukuran font gagal. */
    static float lengthSp(String text) {
        int n = text == null ? 0 : text.length();
        if (n <= 7) return 10f;
        if (n <= 9) return 9.5f;
        if (n <= 11) return 9f;
        return 8.5f;
    }

    /** 276: cadangan panjang diskalakan faktor density (slot menyempit). */
    static float fallbackSp(String text, float factor) {
        float f = factor > 0.5f && factor < 2f ? factor : DEFAULT_FACTOR;
        float sp = lengthSp(text) * DEFAULT_FACTOR / f;
        if (sp < MIN_SP) return MIN_SP;
        return sp > MAX_SP ? MAX_SP : sp;
    }

    private static Typeface jakarta600() {
        if (jakartaTried) return (Typeface) jakarta;
        jakartaTried = true;
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Method m = at.getMethod("currentApplication");
            Context ctx = (Context) m.invoke(null);
            if (ctx != null) {
                int id = ctx.getResources().getIdentifier(
                        "plus_jakarta_sans", "font", ctx.getPackageName());
                if (id != 0) {
                    Typeface f = ctx.getResources().getFont(id);
                    if (f != null) {
                        jakarta = Build.VERSION.SDK_INT >= 28
                                ? Typeface.create(f, 600, false)
                                : Typeface.create(f, Typeface.BOLD);
                    }
                }
            }
        } catch (Throwable ignored) {}
        return (Typeface) jakarta;
    }

    /** FontSize label tab (sp) untuk teks ini di layar ini. */
    public static float sp(String text) {
        float factor = appFactor();
        try {
            if (text == null || text.length() == 0) return MAX_SP;
            DisplayMetrics dm = Resources.getSystem().getDisplayMetrics();
            float density = dm.density > 0f ? dm.density : 1f;
            float scaled = dm.scaledDensity > 0f ? dm.scaledDensity : density;
            // 276: slot dalam dp Compose, bukan dp sistem (lihat composeScreenDp).
            float screenDp = composeScreenDp(dm.widthPixels / density, factor);
            String key = text + '|' + Math.round(screenDp) + '|' + Math.round(scaled * 100f)
                    + '|' + Math.round(factor * 1000f);
            synchronized (CACHE) {
                Float hit = CACHE.get(key);
                if (hit != null) return hit.floatValue();
            }
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setTextSize(MAX_SP * scaled);
            float w = 0f;
            Typeface j = jakarta600();
            if (j != null) {
                p.setTypeface(j);
                w = Math.max(w, p.measureText(text));
            }
            p.setTypeface(Typeface.DEFAULT_BOLD);
            w = Math.max(w, p.measureText(text));
            float widthDpAt10 = w / density * SAFETY;
            float sp = fit(widthDpAt10, slotDp(screenDp));
            synchronized (CACHE) { CACHE.put(key, Float.valueOf(sp)); }
            return sp;
        } catch (Throwable t) {
            return fallbackSp(text, factor);
        }
    }
}
