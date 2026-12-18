package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.material3.ColorScheme;
import androidx.compose.runtime.Composer;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;

/** TUGAS 8: 7 theme modes, 7 palettes, bundled default photo + Slate Mist. */
public final class Nv105Theme {
    private Nv105Theme() {}

    public static final int M_WHITE = 0, M_BLACK = 1, M_CREAM = 2, M_FROST = 3, M_TEAL = 4, M_GALLERY = 5, M_HEX = 6;
    public static final int P_DYN = 0, P_DEF = 1, P_GOLD = 2, P_GHOST = 3, P_ROSE = 4, P_MINT = 5, P_SLATE = 6;
    static final String[] MODE_KEYS = {"tm_white", "tm_black", "tm_cream", "tm_frost", "tm_teal", "tm_gallery", "tm_hex"};
    // build 2 (Nova 08:53): Krem = TUGAS 4 welcome cream (#F6EADE, dominant mockup bg), Blue Frost = #B6D3EB, dark teal = #014D4E
    static final int[] MODE_BG = {0xFFFFFFFF, 0xFF000000, 0xFFF6EADE, 0xFFB6D3EB, 0xFF014D4E, 0xFF101018, 0xFF202020};
    static final String[] PAL_KEYS = {"pal_dyn", "pal_def", "pal_gold", "pal_ghost", "pal_rose", "pal_mint", "pal_slate"};
    /** Seeds; index 1 = first old swatch of ThemeScreenKt.PaletteColors (0xFFEC5464). */
    static final int[] PAL_SEED = {0xFFC2623F, 0xFFEC5464, 0xFFF5C451, 0xFFA98BFF, 0xFFC2566B, 0xFF3DF5C4, 0xFF8FA3B8};
    static final int[] PAL_SEED2 = {0, 0, 0xFFFF9F43, 0xFF6FD3FF, 0xFFE8A0A8, 0xFF2FA6FF, 0xFFC7D3E0};
    public static final int DEFAULT_THEME_COLOR = 0xFFC2623F; // app's "dynamic / from cover" seed

    static SharedPreferences p() { return NvCtx.prefs(); }
    public static boolean configured() { try { return p().contains("tm_mode"); } catch (Throwable t) { return false; } }
    public static int mode() { return Math.max(0, Math.min(6, p().getInt("tm_mode", M_BLACK))); }   // 217 default Hitam
    public static int pal() { return Math.max(0, Math.min(6, p().getInt("tm_pal", P_SLATE))); }
    public static int hex() { return p().getInt("tm_hex", 0xFF1E2A3A); }
    /** vc8 Tugas 2: cards / tiles / bottom bar in a clearly different colour from the background. */
    public static boolean tabs() { try { return p().getBoolean("tm_tabs", true); } catch (Throwable t) { return true; } }

    static boolean isDarkMode(int m) {
        if (m == M_HEX) return lum(hex()) < 0.5f;
        return m == M_BLACK || m == M_TEAL || m == M_GALLERY;
    }

    // ------------------------------------------------------------- colour helpers
    static long c(int argb) { return NvTheme.c(argb); }
    static int argb(long v) { return NvTheme.argb(v); }
    static int mix(int a, int b, float f) { return NvBg.mix(a, b, f); }
    static int alpha(int c, int a) { return (c & 0xFFFFFF) | (a << 24); }
    static float lum(int c) { return NvBg.luminance(c); }

    static int second(int accent) {
        float[] hsv = new float[3];
        Color.colorToHSV(accent, hsv);
        hsv[0] = (hsv[0] + 35f) % 360f;
        return Color.HSVToColor(hsv);
    }

    // ------------------------------------------------------------- scheme hook
    static volatile String cacheKey;
    static volatile ColorScheme cacheOut;

    /** Called first from NvTheme.adjust; null = keep old behaviour. */
    /** 1.11: remember the final scheme for Nv111 (Perpustakaan dashboard colours). */
    public static ColorScheme adjust(ColorScheme cs) {
        // r9-set: Efisien keeps the last-used theme (gallery photo as-is; video/live -> Blue Frost)
        // via Nv160Set.effMode() in adjust0 — no plain-original restart. Saved tm_* prefs untouched.
        ColorScheme r = adjustB(cs);
        // 222: readable dulu (box() memaksa opak), glassify TERAKHIR agar
        // kaca Tinggi tidak diopakkan lagi; Normal/Rendah hasil sama
        try { if (r != null) r = Nv119Ui.readable(r); } catch (Throwable t) { Log.w(NvCtx.TAG, "119 readable", t); }
        if (r != null && Nv174Ui.glassAmtMode() == 2) r = flatten220(r);   // 220 Rendah solid
        else if (r != null && Nv174Ui.glassAmtMode() == 0) r = glassify221(r);   // 222 Tinggi bening sebanyak contoh Nova
        Nv111.note(r != null ? r : cs);
        return r;
    }

    static ColorScheme adjustB(ColorScheme cs) {
        if (cs == null) return null;
        ColorScheme out = adjust0(cs);
        try {
            if (out != null && tabs()) {
                int pl = Nv160Set.effPal();   // r9-set: effective palette (same source as YouTube)
                int accent = (pl == P_DYN || pl == P_DEF) ? argb(cs.primary) : PAL_SEED[pl];
                String k = "tabs/" + System.identityHashCode(out) + "/" + accent;
                if (k.equals(tabsKey) && tabsOut != null) return tabsOut;
                ColorScheme t = contrast(out, accent);
                tabsKey = k; tabsOut = t;
                return t;
            }
        } catch (Throwable t) { Log.w(NvCtx.TAG, "theme105 tabs", t); }
        return out;
    }

    /** 220 Rendah: semua permukaan opak solid warna palet, tanpa kaca/
     *  transparansi/gradasi (kartu, sheet, dialog, bilah bawah, menu). */
    /** 238 (crash 1.15m ColorSpace id 62): Compose Color sRGB = ARGB<<32,
     *  id ruang warna di 6 bit terbawah. Manipulasi alpha WAJIB lewat
     *  argb()/c(); OR alpha ke 32 bit bawah menghasilkan id tak valid
     *  (0xB3FFFFFF -> id 63 -> toColorLong 62 -> Paint.setColor crash). */
    static long alphaOf(long v, int a) {
        if ((v & 0x3FL) != 0) return v;   // non-sRGB: jangan rusak
        return c((argb(v) & 0xFFFFFF) | (a << 24));
    }

    static ColorScheme flatten220(ColorScheme o) {
        java.util.function.LongFunction<Long> op =
                v -> alphaOf(v, 0xFF);
        return new ColorScheme(
                o.primary, o.onPrimary, op.apply(o.primaryContainer), o.onPrimaryContainer, o.inversePrimary,
                o.secondary, o.onSecondary, op.apply(o.secondaryContainer), o.onSecondaryContainer,
                o.tertiary, o.onTertiary, op.apply(o.tertiaryContainer), o.onTertiaryContainer,
                op.apply(o.background), o.onBackground, op.apply(o.surface), o.onSurface,
                op.apply(o.surfaceVariant), o.onSurfaceVariant, o.surfaceTint,
                op.apply(o.inverseSurface), o.inverseOnSurface,
                o.error, o.onError, op.apply(o.errorContainer), o.onErrorContainer,
                o.outline, op.apply(o.outlineVariant), o.scrim,
                op.apply(o.surfaceBright), op.apply(o.surfaceDim),
                op.apply(o.surfaceContainer), op.apply(o.surfaceContainerHigh),
                op.apply(o.surfaceContainerHighest), op.apply(o.surfaceContainerLow),
                op.apply(o.surfaceContainerLowest),
                o.primaryFixed, o.primaryFixedDim, o.onPrimaryFixed, o.onPrimaryFixedVariant,
                o.secondaryFixed, o.secondaryFixedDim, o.onSecondaryFixed, o.onSecondaryFixedVariant,
                o.tertiaryFixed, o.tertiaryFixedDim, o.onTertiaryFixed, o.onTertiaryFixedVariant);
    }

    /** 221 Tinggi: permukaan kaca bening berjenjang (tab/menu/obrolan/
     *  pesan/tombol/kartu/bilah bawah/mini player memakai skema ini);
     *  sebagian tetap lebih pekat agar bergradasi halus dan teks terbaca. */
    static ColorScheme glassify221(ColorScheme o) {
        // 222: sebanyak contoh Nova 18:03 — bening nyata di semua
        // permukaan; sebagian (inverse/highest) tetap lebih pekat
        java.util.function.LongUnaryOperator a26 = v -> alphaOf(v, 0x26);
        java.util.function.LongUnaryOperator a33 = v -> alphaOf(v, 0x33);
        java.util.function.LongUnaryOperator a40 = v -> alphaOf(v, 0x40);
        java.util.function.LongUnaryOperator a4D = v -> alphaOf(v, 0x4D);
        java.util.function.LongUnaryOperator a66 = v -> alphaOf(v, 0x66);
        java.util.function.LongUnaryOperator a8C = v -> alphaOf(v, 0x8C);
        java.util.function.LongUnaryOperator aD9 = v -> alphaOf(v, 0xD9);
        return new ColorScheme(
                // 225: Compose (Beranda/Pencarian/Perpustakaan/Jelajahi/
                // bilah bawah/mini player) lebih bening + tepi outline
                // terang agar benar-benar kaca seperti foto contoh
                aD9.applyAsLong(o.primary), o.onPrimary, a66.applyAsLong(o.primaryContainer), o.onPrimaryContainer, o.inversePrimary,   // 240 batas tab jelas
                aD9.applyAsLong(o.secondary), o.onSecondary, a40.applyAsLong(o.secondaryContainer), o.onSecondaryContainer,
                aD9.applyAsLong(o.tertiary), o.onTertiary, a40.applyAsLong(o.tertiaryContainer), o.onTertiaryContainer,
                o.background, o.onBackground, a4D.applyAsLong(o.surface), o.onSurface,   // 240
                a40.applyAsLong(o.surfaceVariant), o.onSurfaceVariant, o.surfaceTint,
                a66.applyAsLong(o.inverseSurface), o.inverseOnSurface,
                o.error, o.onError, a40.applyAsLong(o.errorContainer), o.onErrorContainer,
                c(0xFFFFFFFF), c(0xE6FFFFFF), o.scrim,   // 240 tepi gelembung tegas sRGB valid
                a4D.applyAsLong(o.surfaceBright), a40.applyAsLong(o.surfaceDim),   // 240
                a40.applyAsLong(o.surfaceContainer), a4D.applyAsLong(o.surfaceContainerHigh),
                a66.applyAsLong(o.surfaceContainerHighest), a40.applyAsLong(o.surfaceContainerLow),
                a40.applyAsLong(o.surfaceContainerLowest),
                o.primaryFixed, o.primaryFixedDim, o.onPrimaryFixed, o.onPrimaryFixedVariant,
                o.secondaryFixed, o.secondaryFixedDim, o.onSecondaryFixed, o.onSecondaryFixedVariant,
                o.tertiaryFixed, o.tertiaryFixedDim, o.onTertiaryFixed, o.onTertiaryFixedVariant);
    }

    static volatile String tabsKey;
    static volatile ColorScheme tabsOut;

    static int keepAlpha(long orig, int rgb) { return (argb(orig) & 0xFF000000) | (rgb & 0xFFFFFF); }

    /** Contrast surfaces: surfaceContainer* / surfaceVariant (cards, settings groups, account tiles, nav bar, sheets) get an
     *  accent-tinted colour that differs clearly from the background; text on them is re-picked for readability. */
    static ColorScheme contrast(ColorScheme o, int accent) {
        // 1.19 (task 5): with the welcome art / photo the background is transparent (alpha 0) -> "| 0xFF000000" made it
        // black, so Krem got dark slate cards and dialogs while the text stayed dark. Use the real mode colour instead.
        int bg = (argb(o.background) >>> 24) >= 0x80 ? (argb(o.background) | 0xFF000000) : (argb(o.inverseOnSurface) | 0xFF000000);
        boolean dark = lum(bg) < 0.5f;
        int acc = accent | 0xFF000000;
        int tint = mix(bg, acc, dark ? 0.34f : 0.28f);
        int ext = dark ? 0xFFFFFFFF : 0xFF000000;
        for (int i = 0; i < 8 && Math.abs(lum(tint) - lum(bg)) < 0.11f; i++) tint = mix(tint, ext, 0.12f);
        int lo = mix(tint, bg, 0.18f), hi = mix(tint, ext, 0.07f), hst = mix(tint, ext, 0.13f);
        int onT = lum(tint) > 0.5f ? 0xFF14161A : 0xFFF2F4F7;
        int onTv = mix(onT, tint, 0.22f);
        int outl = mix(onT, tint, 0.65f);
        return new ColorScheme(
                o.primary, o.onPrimary, o.primaryContainer, o.onPrimaryContainer, o.inversePrimary,
                o.secondary, o.onSecondary, o.secondaryContainer, o.onSecondaryContainer,
                o.tertiary, o.onTertiary, o.tertiaryContainer, o.onTertiaryContainer,
                o.background, o.onBackground, o.surface, o.onSurface,
                c(keepAlpha(o.surfaceVariant, tint)), c(onTv), o.surfaceTint,
                o.inverseSurface, o.inverseOnSurface,
                o.error, o.onError, o.errorContainer, o.onErrorContainer,
                o.outline, c(keepAlpha(o.outlineVariant, outl)), o.scrim,
                o.surfaceBright, o.surfaceDim,
                c(keepAlpha(o.surfaceContainer, tint)), c(keepAlpha(o.surfaceContainerHigh, hi)), c(keepAlpha(o.surfaceContainerHighest, hst)),
                c(keepAlpha(o.surfaceContainerLow, lo)), o.surfaceContainerLowest,
                o.primaryFixed, o.primaryFixedDim, o.onPrimaryFixed, o.onPrimaryFixedVariant,
                o.secondaryFixed, o.secondaryFixedDim, o.onSecondaryFixed, o.onSecondaryFixedVariant,
                o.tertiaryFixed, o.tertiaryFixedDim, o.onTertiaryFixed, o.onTertiaryFixedVariant);
    }

    static ColorScheme adjust0(ColorScheme cs) {
        try {
            if (NvCtx.ctx() == null || !configured()) return null;
            int m = Nv160Set.effMode(), pl = Nv160Set.effPal();   // r9-set: effective theme (Efisien substitution)
            int accent, accent2;
            if (pl == P_DYN || pl == P_DEF) {
                accent = argb(cs.primary);
                accent2 = argb(cs.tertiary);
            } else {
                accent = PAL_SEED[pl];
                accent2 = PAL_SEED2[pl];
            }
            if (m == M_GALLERY) {
                if (NvBg.active()) {
                    if (pl != P_DYN) {
                        int keep1 = NvBg.accent, keep2 = NvBg.accent2;
                        NvBg.accent = accent; NvBg.accent2 = accent2;
                        try { return NvBg.scheme(cs); } finally { NvBg.accent = keep1; NvBg.accent2 = keep2; }
                    }
                    return NvBg.scheme(cs);
                }
                m = M_BLACK; // photo missing -> dark fallback
            }
            int bg = m == M_HEX ? (hex() | 0xFF000000) : MODE_BG[m];
            boolean dark = m == M_HEX ? lum(bg) < 0.5f : isDarkMode(m);
            String key = m + "/" + pl + "/" + bg + "/" + accent + "/" + accent2 + "/" + argb(cs.error);
            if (key.equals(cacheKey) && cacheOut != null) return cacheOut;
            boolean art = m <= M_TEAL && Nv110Bg.on();
            key = key + "/art" + art;
            if (key.equals(cacheKey) && cacheOut != null) return cacheOut;
            ColorScheme out;
            ART = art;
            try { out = build(cs, bg, dark, accent, accent2); } finally { ART = false; }
            cacheKey = key; cacheOut = out;
            return out;
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "theme105", t);
            return null;
        }
    }

    /** 1.10: colour modes show the welcome art (Nv110Bg) -> background/surface transparent while building. */
    static volatile boolean ART;

    static ColorScheme build(ColorScheme cs, int bg, boolean dark, int accent, int accent2) {
        final int bgA = ART ? 0 : bg;
        int fg = dark ? 0xFFEDEEF2 : 0xFF17181C;
        int prim = accent;
        if (!dark && lum(prim) > 0.62f) prim = mix(prim, 0xFF000000, 0.42f);
        if (dark && lum(prim) < 0.30f) prim = mix(prim, 0xFFFFFFFF, 0.45f);
        int ter = accent2 == 0 ? second(prim) : accent2;
        if (!dark && lum(ter) > 0.62f) ter = mix(ter, 0xFF000000, 0.42f);
        int onPrim = lum(prim) > 0.55f ? 0xFF0B0F14 : 0xFFFFFFFF;
        int onTer = lum(ter) > 0.55f ? 0xFF0B0F14 : 0xFFFFFFFF;
        int primC = mix(prim, bg, dark ? 0.62f : 0.72f);
        int onPrimC = dark ? mix(prim, 0xFFFFFFFF, 0.70f) : mix(prim, 0xFF000000, 0.55f);
        int sec = mix(prim, dark ? 0xFFB8BCC6 : 0xFF5D616B, 0.45f);
        int secC = mix(prim, bg, dark ? 0.78f : 0.84f);
        int onSecC = dark ? 0xFFE6E8EE : 0xFF1C1E24;
        int terC = mix(ter, bg, dark ? 0.62f : 0.72f);
        int onTerC = dark ? mix(ter, 0xFFFFFFFF, 0.70f) : mix(ter, 0xFF000000, 0.55f);
        final int shade = dark ? mix(bg, 0xFFFFFFFF, 0.55f) : mix(bg, 0xFF000000, 0.40f);
        int sv = mix(bg, shade, 0.16f);
        int onSv = mix(fg, bg, 0.30f);
        int outline = mix(fg, bg, 0.55f);
        int outlineV = mix(fg, bg, 0.82f);
        return new ColorScheme(
                c(prim), c(onPrim), c(primC), c(onPrimC), c(dark ? mix(prim, 0xFF000000, 0.3f) : mix(prim, 0xFFFFFFFF, 0.35f)),
                c(sec), c(lum(sec) > 0.55f ? 0xFF0B0F14 : 0xFFFFFFFF), c(secC), c(onSecC),
                c(ter), c(onTer), c(terC), c(onTerC),
                c(bgA), c(fg), c(bgA), c(fg), c(sv), c(onSv), c(prim),
                c(fg), c(bg),
                cs.error, cs.onError, cs.errorContainer, cs.onErrorContainer,
                c(outline), c(outlineV), cs.scrim,
                // surfaceBright, surfaceDim, surfaceContainer, -High, -Highest, -Low, -Lowest.
                // build 2: every surface stays on the mode colour itself (no mixing toward white/black that washed
                // Krem/Blue Frost out to white and darkened teal); containers only step toward a hue-preserving shade.
                c(bg), c(mix(bg, shade, 0.10f)),
                c(mix(bg, shade, 0.05f)), c(mix(bg, shade, 0.09f)), c(mix(bg, shade, 0.13f)), c(bg), c(bg),
                cs.primaryFixed, cs.primaryFixedDim, cs.onPrimaryFixed, cs.onPrimaryFixedVariant,
                cs.secondaryFixed, cs.secondaryFixedDim, cs.onSecondaryFixed, cs.onSecondaryFixedVariant,
                cs.tertiaryFixed, cs.tertiaryFixedDim, cs.onTertiaryFixed, cs.onTertiaryFixedVariant);
    }

    // ------------------------------------------------------------- apply / persist
    static void invalidate() {
        cacheKey = null; cacheOut = null; tabsKey = null; tabsOut = null;
        NvBg.checked = 0L; NvBg.bmp = null; NvTheme.checked = 0L;
        try { NvPrefs.invalidate(); } catch (Throwable ignored) {}
    }

    static Map<String, Object> dsFor(int m, int pl) {
        Map<String, Object> ds = new LinkedHashMap<String, Object>();
        ds.put("darkMode", isDarkMode(m) ? "ON" : "OFF");
        ds.put("pureBlack", Boolean.FALSE);
        ds.put("nvVoid", Boolean.FALSE);
        if (pl == P_DYN) { ds.put("selectedThemeColor", Integer.valueOf(DEFAULT_THEME_COLOR)); ds.put("colorMode", "SAMPUL"); }
        else { ds.put("selectedThemeColor", Integer.valueOf(PAL_SEED[pl])); ds.put("colorMode", "KUSTOM"); }
        return ds;
    }

    /** Persist mode/palette (on a worker), then restart the activity so every screen re-themes. */
    static void commit(final int m, final int pl, final boolean bgOn, final boolean restart) { commitLive(m, pl, bgOn, restart, 0); }

    /** 1.08 vc45: live = 1..3 selects a live theme (Nv145Th, stored on top of Hitam); every other choice passes 0. */
    static void commitLive(final int m, final int pl, final boolean bgOn, final boolean restart, final int live) {
        if (Nv159Set.guard()) return;   // r8-set #4: theme locked in Efisien (all pickers funnel here)
        final Context ctx = NvCtx.ctx();
        if (ctx == null) return;
        p().edit().putInt("tm_mode", m).putInt("tm_pal", pl).putBoolean("bg_on", bgOn).putInt(Nv145Th.K_LIVE, live).commit();
        invalidate();
        NvUtil.NET.execute(new Runnable() { public void run() {
            try { NvDs.put(ctx, dsFor(m, pl)); } catch (Throwable t) { Log.w(NvCtx.TAG, "theme ds", t); }
            invalidate();
            if (restart) NvUtil.MAIN.post(new Runnable() { public void run() {
                Activity a = NvCtx.activity();
                if (a != null) Nv102.restart(a);
            }});
        }});
    }

    /** Copies the bundled, lightly blurred default photo to NvBg's file. */
    static boolean installDefaultPhoto(Context ctx) {
        try {
            File dst = NvBg.file(ctx);
            File tmp = new File(ctx.getFilesDir(), "nv_bg.jpg.tmp");
            InputStream in = ctx.getAssets().open("nv105/default_bg.jpg");
            FileOutputStream out = new FileOutputStream(tmp);
            try {
                byte[] b = new byte[65536]; int r;
                while ((r = in.read(b)) > 0) out.write(b, 0, r);
            } finally { in.close(); out.close(); }
            if (dst.exists()) dst.delete();
            return tmp.renameTo(dst);
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "default bg", t);
            return false;
        }
    }

    /** 1.23 r4 (Nova 18:01): default theme = Blue Frost (#B6D3EB) + its per-theme art (Nv110Bg "frost") + Slate Mist (was Krem). Blocking; call off the main thread. */
    public static void applyDefault(Context ctx, boolean restart) {
        // r9-set: in Efisien the theme is locked as-is; record the default in the snapshot instead,
        // so it takes effect on leaving Efisien and never recolours the locked theme mid-mode.
        try { if (Nv159Set.noteDefaultWhileLocked()) return; } catch (Throwable ignored) {}
        try {
            p().edit().putInt("tm_mode", M_BLACK).putInt("tm_pal", P_SLATE).putBoolean("tm_tabs", true)   // 217 Hitam + Kabut Batu
                    .putBoolean("bg_on", false).putInt(Nv145Th.K_LIVE, 0).commit();
            invalidate();
            NvDs.put(ctx, dsFor(M_BLACK, P_SLATE));   // 217
            try { Nv105.forceFixed(ctx); } catch (Throwable ignored) {}
            invalidate();
            Log.i(NvCtx.TAG, "default theme applied (blue frost + art)");
            if (restart) NvUtil.MAIN.post(new Runnable() { public void run() {
                Activity a = NvCtx.activity();
                if (a != null) Nv102.restart(a);
            }});
        } catch (Throwable t) { Log.w(NvCtx.TAG, "apply default", t); }
    }

    // ------------------------------------------------------------- Theme screen (replaces Theme Mode + Color Palette card)
    static final Function1 FACTORY = new Function1() { public Object invoke(Object o) { return panel((Context) o); } };
    static final Function1 UPDATE = new Function1() { public Object invoke(Object o) { return Unit.INSTANCE; } };

    public static void content(Composer composer) {
        AndroidView_androidKt.AndroidView(FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), UPDATE, composer, 0, 0);
    }

    static final class Swatch extends View {
        int kind; // 0 mode circle, 1 palette tile
        int c1, c2;
        String icon;
        boolean sel;
        int ring;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Swatch(Context c) { super(c); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h);
            float in = s * 0.07f;
            RectF r = new RectF((w - s) / 2f + in, (h - s) / 2f + in, (w + s) / 2f - in, (h + s) / 2f - in);
            float rad = kind == 0 ? r.width() / 2f : r.width() * 0.22f;
            p.setStyle(Paint.Style.FILL);
            if (kind == 1 && c2 != 0) {
                cv.save();
                android.graphics.Path clip = new android.graphics.Path();
                clip.addRoundRect(r, rad, rad, android.graphics.Path.Direction.CW);
                cv.clipPath(clip);
                p.setColor(c1); cv.drawRect(r.left, r.top, r.right, r.centerY(), p);
                p.setColor(c2); cv.drawRect(r.left, r.centerY(), r.right, r.bottom, p);
                cv.restore();
            } else {
                p.setColor(c1);
                cv.drawRoundRect(r, rad, rad, p);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, s * 0.02f));
            p.setColor(alpha(ring, 90));
            cv.drawRoundRect(r, rad, rad, p);
            int fgc = lum(kind == 1 && c2 != 0 ? c2 : c1) > 0.55f ? 0xFF111111 : 0xFFFFFFFF;
            if (icon != null) {
                cv.save();
                float is = r.width() * 0.5f;
                cv.translate(r.centerX() - is / 2f, r.centerY() - is / 2f);
                Paint ip = new Paint(Paint.ANTI_ALIAS_FLAG);
                ip.setColor(fgc);
                Nv105Draw.drawIcon(cv, icon, is, ip);
                cv.restore();
            }
            if (sel) {
                p.setColor(ring);
                p.setStrokeWidth(s * 0.055f);
                RectF o = new RectF(r.left - in * 0.55f, r.top - in * 0.55f, r.right + in * 0.55f, r.bottom + in * 0.55f);
                float orad = kind == 0 ? o.width() / 2f : rad + in * 0.55f;
                cv.drawRoundRect(o, orad, orad, p);
                if (icon == null) {
                    cv.save();
                    float is = r.width() * 0.42f;
                    cv.translate(r.centerX() - is / 2f, r.centerY() - is / 2f);
                    Paint ip = new Paint(Paint.ANTI_ALIAS_FLAG);
                    ip.setColor(fgc);
                    Nv105Draw.drawIcon(cv, "check", is, ip);
                    cv.restore();
                }
            }
        }
    }

    static View item(Context c, Swatch sw, String label, int fg, int sizeDp, View.OnClickListener l) {
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(sw, new LinearLayout.LayoutParams(NvUtil.dp(c, sizeDp), NvUtil.dp(c, sizeDp)));
        TextView t = new TextView(c);
        t.setText(label);
        t.setTextSize(11.5f);
        t.setTextColor(fg);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(2);
        t.setTypeface(sw.sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(NvUtil.dp(c, sizeDp + 18), -2);
        lp.topMargin = NvUtil.dp(c, 6);
        col.addView(t, lp);
        col.setPadding(NvUtil.dp(c, 3), 0, NvUtil.dp(c, 3), 0);
        col.setOnClickListener(l);
        col.setContentDescription(label);
        return col;
    }

    static TextView head(Context c, String s, int fg) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(17);
        t.setTextColor(fg);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(0, NvUtil.dp(c, 6), 0, NvUtil.dp(c, 12));
        return t;
    }

    static View panel(final Context c) {
        try { NvCtx.init(c); } catch (Throwable ignored) {}
        final boolean dark = Nv160Set.effDark(NvUtil.dark(c)) || (Nv160Set.effMode() == M_GALLERY && NvBg.active());   // r9-set
        final int fg = dark ? 0xFFEDEEF2 : 0xFF17181C;
        final int ring = dark ? 0xFFFFFFFF : 0xFF17181C;
        final int m = configured() ? Nv160Set.effMode() : -1;   // r9-set: panel shows the effective theme
        final int pl = configured() ? Nv160Set.effPal() : -1;
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = NvUtil.dp(c, 4);
        root.setPadding(pad, pad, pad, pad);

        if (Nv159Set.locked()) {   // r8-set #4: locked note on top, everything below dimmed (at return)
            TextView note = new TextView(c);
            note.setText(Nv158Set.lockedNote() + " · " + Nv159Set.themeNote());
            note.setTextColor(fg);
            note.setTextSize(14);
            note.setPadding(0, NvUtil.dp(c, 6), 0, NvUtil.dp(c, 6));
            root.addView(note);
        }
        root.addView(head(c, Nv105T.t("tm_head"), fg));
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 7; i++) {
            final int idx = i;
            Swatch sw = new Swatch(c);
            sw.kind = 0; sw.ring = ring; sw.sel = m == i && !(i == M_BLACK && Nv160SetPure.effLive(Nv159Set.locked(), Nv145Th.live()) > 0);   // 1.08 live tile; r9-set: none in Efisien (Blue Frost selected)
            sw.c1 = i == M_HEX ? (hex() | 0xFF000000) : (i == M_GALLERY ? 0xFF2A2350 : MODE_BG[i]);
            if (i == M_GALLERY) sw.icon = "image";
            if (i == M_HEX) sw.icon = "hash";
            row.addView(item(c, sw, Nv105T.t(MODE_KEYS[i]), fg, 54, new View.OnClickListener() { public void onClick(View v) { pickMode(v.getContext(), idx); } }));
        }
        hs.addView(row);
        root.addView(hs);
        // 1.08 vc45 task 6: live (animated) themes
        try { Nv145Th.addSection(c, root, fg, ring, m); } catch (Throwable t) { Log.w(NvCtx.TAG, "145 live section", t); }

        root.addView(head(c, Nv105T.t("pal_head"), fg), lpTop(c, 18));
        HorizontalScrollView hs2 = new HorizontalScrollView(c);
        hs2.setHorizontalScrollBarEnabled(false);
        LinearLayout row2 = new LinearLayout(c);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 7; i++) {
            final int idx = i;
            Swatch sw = new Swatch(c);
            sw.kind = 1; sw.ring = ring; sw.sel = pl == i;
            if (i == P_DYN) { sw.c1 = 0xFFC2623F; sw.icon = "palette"; }
            else { sw.c1 = PAL_SEED[i]; sw.c2 = i == P_DEF ? mix(PAL_SEED[i], 0xFF000000, 0.45f) : PAL_SEED2[i]; }
            row2.addView(item(c, sw, Nv105T.t(PAL_KEYS[i]), fg, 56, new View.OnClickListener() { public void onClick(View v) {
                if (Nv159Set.guard()) return;   // r8-set #4
                int mm = configured() ? mode() : M_BLACK;
                commitLive(mm, idx, mm == M_GALLERY && NvBg.file(v.getContext()).exists(), true, mm == M_BLACK ? Nv145Th.live() : 0);   // 1.08: palette keeps the live theme
            } }));
        }
        hs2.addView(row2);
        root.addView(hs2);

        // vc8 Tugas 2: contrast tabs toggle
        LinearLayout tr = new LinearLayout(c);
        tr.setOrientation(LinearLayout.HORIZONTAL);
        tr.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout tx = new LinearLayout(c);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView t1 = head(c, Nv105T.t("tm_tabs"), fg);
        TextView t2 = new TextView(c);
        t2.setText(Nv105T.t("tm_tabs_sub"));
        t2.setTextColor((fg & 0xFFFFFF) | 0xB0000000);
        t2.setTextSize(13);
        tx.addView(t1); tx.addView(t2);
        tr.addView(tx, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final android.widget.Switch sw = new android.widget.Switch(c);
        sw.setChecked(tabs());
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
                if (Nv159Set.locked()) { b.setChecked(tabs()); Nv159Set.guard(); return; }   // r8-set #4
                p().edit().putBoolean("tm_tabs", on).commit();
                invalidate();
                final Activity a = NvCtx.activity();
                if (a != null) NvUtil.MAIN.postDelayed(new Runnable() { public void run() { Nv102.restart(a); } }, 250);
            }
        });
        tr.addView(sw);
        tr.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (!Nv159Set.guard()) sw.toggle(); } });   // r8-set #4
        root.addView(tr, lpTop(c, 18));
        if (Nv159Set.locked()) for (int i = 1; i < root.getChildCount(); i++) root.getChildAt(i).setAlpha(0.45f);   // r8-set #4 dimmed (note stays full)
        return root;
    }

    static LinearLayout.LayoutParams lpTop(Context c, int dp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = NvUtil.dp(c, dp);
        return lp;
    }

    static void pickMode(final Context c, final int idx) {
        if (Nv159Set.guard()) return;   // r8-set #4: no live/gallery/custom theme change in Efisien
        final int pl = configured() ? pal() : P_SLATE;
        if (idx == M_GALLERY) {
            String[] items = {Nv105T.t("tm_pick_def"), Nv105T.t("th145_pick_media")};   // 1.08: photo OR video (<= 7.3 s, trim)
            // r7-set #10: themed sheet (was plain-white AlertDialog)
            Activity act0 = c instanceof Activity ? (Activity) c : NvCtx.activity();
            DialogInterface.OnClickListener pickCb = new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int which) {
                    final Context app = c.getApplicationContext();
                    if (which == 0) {
                        NvUtil.toast(Nv105T.t("tm_working"));
                        NvUtil.NET.execute(new Runnable() { public void run() {
                            installDefaultPhoto(app);
                            NvUtil.MAIN.post(new Runnable() { public void run() { commit(M_GALLERY, pl, true, true); } });
                        }});
                    } else {
                        // keep a photo in place so cancelling the picker still leaves a valid gallery theme
                        if (!NvBg.file(app).exists()) installDefaultPhoto(app);
                        p().edit().putInt("tm_mode", M_GALLERY).putInt("tm_pal", pl).putInt(Nv145Th.K_LIVE, 0).commit();
                        invalidate();
                        Activity act = c instanceof Activity ? (Activity) c : NvCtx.activity();
                        if (act != null) Nv145Th.pickGallery(act, pl); else NvBg.pick();
                    }
                }
            };
            if (act0 != null) Nv158Set.choice(act0, Nv105T.t("tm_gallery"), items, null, -1, pickCb);
            else Nv158Set.showThemed(Nv158Set.builder(c).setTitle(Nv105T.t("tm_gallery")).setItems(items, pickCb)
                    .setNegativeButton(Nv105T.t("tm_cancel"), null).create(), c);
            return;
        }
        if (idx == M_HEX) { hexDialog(c, pl); return; }
        commit(idx, pl, false, true);
    }

    static int parseHex(String s) {
        if (s == null) return 0;
        s = s.trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (s.length() == 3) s = "" + s.charAt(0) + s.charAt(0) + s.charAt(1) + s.charAt(1) + s.charAt(2) + s.charAt(2);
        if (s.length() != 6 || !s.matches("[0-9a-fA-F]{6}")) return 0;
        return 0xFF000000 | Integer.parseInt(s, 16);
    }

    static void hexDialog(final Context c, final int pl) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        int pd = NvUtil.dp(c, 22);
        l.setPadding(pd, NvUtil.dp(c, 8), pd, 0);
        final View prev = new View(c);
        prev.setBackgroundColor(hex() | 0xFF000000);
        l.addView(prev, new LinearLayout.LayoutParams(NvUtil.dp(c, 40), NvUtil.dp(c, 40)));
        final EditText e = new EditText(c);
        e.setSingleLine(true);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
        e.setHint("#1E2A3A");
        e.setText(String.format("#%06X", hex() & 0xFFFFFF));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.leftMargin = NvUtil.dp(c, 14);
        l.addView(e, lp);
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
            public void onTextChanged(CharSequence s, int a, int b, int d) {}
            public void afterTextChanged(Editable s) { int v = parseHex(s.toString()); if (v != 0) prev.setBackgroundColor(v); }
        });
        try { e.setTextColor(Nv120.th(c).fg); e.setHintTextColor(Nv120.th(c).fg2); } catch (Throwable ignored) {}   // r7-set #10
        final AlertDialog d = Nv158Set.builder(c).setTitle(Nv105T.t("tm_hex_title")).setView(l)
                .setPositiveButton(Nv105T.t("tm_ok"), null).setNegativeButton(Nv105T.t("tm_cancel"), null).create();
        d.setOnShowListener(new DialogInterface.OnShowListener() { public void onShow(DialogInterface di) {
            d.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                int val = parseHex(e.getText().toString());
                if (val == 0) { e.setError(Nv105T.t("tm_hex_bad")); return; }
                p().edit().putInt("tm_hex", val).commit();
                d.dismiss();
                commit(M_HEX, pl, false, true);
            }});
        }});
        Nv158Set.showThemed(d, c);   // r7-set #10
    }
}
