package com.novarion.app.nv;

import androidx.compose.ui.Modifier;
import androidx.compose.ui.graphics.Brush;
import androidx.compose.ui.graphics.Color;
import androidx.compose.ui.graphics.Shape;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

/**
 * 269 (Nova 2026-12-16 22:52): navigasi bawah + mini player kaca gelembung
 * seperti foto referensi (kapsul melayang transparan blur, tepi terang
 * mengkilap, highlight atas, ikon+label jelas, tab aktif menonjol).
 *
 * Dipanggil dari patch269_navmini.py (smali):
 *  - veil(): alpha selubung LiquidNavBar ditipiskan agar isi di belakang
 *    kapsul benar-benar terlihat berwarna seperti referensi.
 *  - capsule(): lapisan highlight cembung + tepi terang di atas backdrop
 *    blur yang sudah ada (nav LiquidBottomTabs + mini player NewMiniPlayer).
 *
 * Hormati Jumlah kaca: Tinggi = bening penuh + rim tegas; Normal = gelembung
 * lebih lembut (tidak diubah berlebihan); Rendah / Efisien = tanpa lapisan
 * sama sekali, permukaan solid seperti sebelumnya.
 */
public final class Nv269Glass {
    private Nv269Glass() {}

    /** 0 Tinggi, 1 Normal, 2 Rendah/Efisien (solid, tanpa efek). */
    static int amt() {
        try {
            if (Nv157Mode.efisien()) return 2;
            int a = Nv174Ui.glassAmtMode();
            return a < 0 || a > 2 ? 1 : a;
        } catch (Throwable t) { return 1; }
    }

    static long c(int argb) { return NvTheme.c(argb); }
    static int argb(long v) { return NvTheme.argb(v); }

    /** Selubung kapsul nav: Tinggi jauh lebih bening, Normal sedikit, Rendah utuh. */
    public static long veil(long v) {
        try {
            int a = amt();
            if (a == 2 || v == 0) return v;
            int col = argb(v);
            int alpha = col >>> 24;
            if (alpha == 0) return v;
            float f = a == 0 ? 0.40f : 0.75f;
            int na = Math.max(0, Math.min(255, Math.round(alpha * f)));
            return c((na << 24) | (col & 0x00FFFFFF));
        } catch (Throwable t) { return v; }
    }

    static boolean dark() {
        try {
            androidx.compose.material3.ColorScheme cs = Nv111.cs();
            if (cs == null) return true;
            return NvBg.luminance(argb(cs.surface) | 0xFF000000) < 0.5f;
        } catch (Throwable t) { return true; }
    }

    private static Method VG, BG, BD;
    private static boolean tried;

    private static void resolve() {
        if (tried) return;
        tried = true;
        try {
            for (Method m : Class.forName("androidx.collection.internal.Lock").getMethods()) {
                if (m.getName().startsWith("verticalGradient") && m.getParameterTypes().length == 4
                        && m.getParameterTypes()[0] == List.class) { VG = m; break; }
            }
        } catch (Throwable ignored) {}
        try {
            for (Method m : Class.forName("androidx.compose.foundation.ImageKt").getMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (m.getName().equals("background$default") && p.length == 4) BG = m;
                if (m.getName().startsWith("border") && p.length == 4 && p[2] == Brush.class) BD = m;
            }
        } catch (Throwable ignored) {}
    }

    private static Brush vgrad(int... argbs) {
        resolve();
        if (VG == null) return null;
        try {
            Color[] cols = new Color[argbs.length];
            Method box = null;
            for (Method m : Color.class.getMethods()) {
                if (m.getName().startsWith("box") && m.getParameterTypes().length == 1) { box = m; break; }
            }
            if (box == null) return null;
            for (int i = 0; i < argbs.length; i++) cols[i] = (Color) box.invoke(null, c(argbs[i]));
            Object b = VG.invoke(null, Arrays.asList(cols), 0f, 0f, 6);
            return b instanceof Brush ? (Brush) b : null;
        } catch (Throwable t) { return null; }
    }

    /**
     * Lapisan gelembung di atas kapsul yang sudah blur: highlight putih
     * cembung di atas, bening di tengah (isi belakang tetap terlihat),
     * sedikit gelap di bawah, lalu tepi terang mengkilap keliling.
     * Rendah/Efisien: modifier dikembalikan apa adanya (solid).
     */
    public static Modifier capsule(Modifier m, Shape shape) {
        try {
            if (m == null || shape == null) return m;
            int a = amt();
            if (a == 2) return m;
            resolve();
            if (BG == null) return m;
            boolean dk = dark();
            Brush hi = a == 0
                    ? vgrad(0x59FFFFFF, 0x1FFFFFFF, 0x00FFFFFF, 0x1F000000)
                    : vgrad(0x33FFFFFF, 0x0FFFFFFF, 0x00FFFFFF, 0x14000000);
            Modifier out = m;
            if (hi != null) {
                Object r = BG.invoke(null, out, hi, shape, 0);
                if (r instanceof Modifier) out = (Modifier) r;
            }
            if (BD != null) {
                Brush rim = dk
                        ? (a == 0 ? vgrad(0xF2FFFFFF, 0x73FFFFFF, 0xB3FFFFFF)
                                  : vgrad(0xB3FFFFFF, 0x4DFFFFFF, 0x80FFFFFF))
                        : (a == 0 ? vgrad(0xCCFFFFFF, 0x59000000, 0x80000000)
                                  : vgrad(0x99FFFFFF, 0x40000000, 0x59000000));
                if (rim != null) {
                    Object r = BD.invoke(null, out, a == 0 ? 1.6f : 1.2f, rim, shape);
                    if (r instanceof Modifier) out = (Modifier) r;
                }
            }
            return out;
        } catch (Throwable t) { return m; }
    }
}
