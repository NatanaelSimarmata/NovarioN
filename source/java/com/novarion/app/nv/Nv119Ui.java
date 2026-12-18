package com.novarion.app.nv;

import androidx.compose.material3.ColorScheme;

/**
 * NovarioN 1.19 (task 5): every theme, last pass. Dialogs, sheets and menus (surfaceContainer*) are made opaque and
 * the text colours on them are re-picked so that they reach WCAG 4.5:1 (buttons/accents 3:1) against them.
 */
public final class Nv119Ui {
    private Nv119Ui() {}

    static long c(int argb) { return NvTheme.c(argb); }
    static int argb(long v) { return NvTheme.argb(v); }
    static int mix(int a, int b, float f) { return NvBg.mix(a, b, f); }

    static double lin(int ch) { double v = ch / 255.0; return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4); }
    public static double rl(int c) {
        return 0.2126 * lin((c >> 16) & 0xFF) + 0.7152 * lin((c >> 8) & 0xFF) + 0.0722 * lin(c & 0xFF);
    }
    public static double ratio(int a, int b) {
        double x = rl(a | 0xFF000000), y = rl(b | 0xFF000000);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    /** Text colour for a background: keeps the wanted hue when it is readable, else moves it to white/black. */
    public static int text(int bg, int want, double min) {
        bg |= 0xFF000000; want |= 0xFF000000;
        if (ratio(bg, want) >= min) return want;
        int target = ratio(bg, 0xFFFFFFFF) >= ratio(bg, 0xFF111317) ? 0xFFFFFFFF : 0xFF111317;
        int t = want;
        for (int i = 1; i <= 10; i++) {
            t = mix(want, target, i / 10f);
            if (ratio(bg, t) >= min) return t;
        }
        return target;
    }

    /** Container that the given text can be read on (moves the container away from the text). */
    static int box(int bg, int fg, double min) {
        bg |= 0xFF000000;
        if (ratio(bg, fg) >= min) return bg;
        int away = rl(fg | 0xFF000000) > 0.4 ? 0xFF000000 : 0xFFFFFFFF;
        int b = bg;
        for (int i = 1; i <= 12; i++) {
            b = mix(bg, away, i / 12f);
            if (ratio(b, fg) >= min) return b;
        }
        return away;
    }

    static volatile ColorScheme lastIn, lastOut;

    public static ColorScheme readable(ColorScheme o) {
        if (o == null) return null;
        if (o == lastIn && lastOut != null) return lastOut;
        int fg = argb(o.onSurface) | 0xFF000000;
        int sc = box(argb(o.surfaceContainer), fg, 4.5);
        int sch = box(argb(o.surfaceContainerHigh), fg, 4.5);
        int schh = box(argb(o.surfaceContainerHighest), fg, 4.5);
        int scl = box(argb(o.surfaceContainerLow), fg, 4.5);
        int sv = box(argb(o.surfaceVariant), fg, 4.5);
        // onSurfaceVariant has to work on every container
        int onSv = argb(o.onSurfaceVariant) | 0xFF000000;
        for (int b : new int[]{sv, sc, sch, schh, scl}) onSv = text(b, onSv, 4.5);
        int onSurf = fg;
        for (int b : new int[]{sv, sc, sch, schh, scl}) onSurf = text(b, onSurf, 4.5);
        int prim = argb(o.primary) | 0xFF000000;
        for (int b : new int[]{sch, sc}) prim = text(b, prim, 3.0);
        int onPrim = text(prim, argb(o.onPrimary), 4.5);
        int pc = argb(o.primaryContainer) | 0xFF000000;
        int onPc = text(pc, argb(o.onPrimaryContainer), 4.5);
        int secC = argb(o.secondaryContainer) | 0xFF000000;
        int onSecC = text(secC, argb(o.onSecondaryContainer), 4.5);
        int inv = argb(o.inverseSurface) | 0xFF000000;
        int onInv = text(inv, argb(o.inverseOnSurface), 4.5);
        ColorScheme r = new ColorScheme(
                c(prim), c(onPrim), o.primaryContainer, c(onPc), o.inversePrimary,
                o.secondary, o.onSecondary, o.secondaryContainer, c(onSecC),
                o.tertiary, o.onTertiary, o.tertiaryContainer, o.onTertiaryContainer,
                o.background, o.onBackground, o.surface, c(onSurf),
                c(sv), c(onSv), o.surfaceTint,
                c(inv), c(onInv),
                o.error, o.onError, o.errorContainer, o.onErrorContainer,
                o.outline, o.outlineVariant, o.scrim,
                o.surfaceBright, o.surfaceDim,
                c(sc), c(sch), c(schh),
                c(scl), o.surfaceContainerLowest,
                o.primaryFixed, o.primaryFixedDim, o.onPrimaryFixed, o.onPrimaryFixedVariant,
                o.secondaryFixed, o.secondaryFixedDim, o.onSecondaryFixed, o.onSecondaryFixedVariant,
                o.tertiaryFixed, o.tertiaryFixedDim, o.onTertiaryFixed, o.onTertiaryFixedVariant);
        lastIn = o; lastOut = r;
        return r;
    }

    // ------------------------------------------------------------------ task 7: Antrean always Kabut Batu, opaque
    public static long qBg() { return c(0xFF1B222B); }
    public static long qOn() { return c(0xFFF1F4F8); }
    public static long qText2() { return c(0xFFB7C3D0); }
    public static long qBtn() { return c(0xFFC7D3E0); }
    public static long qIcon() { return c(0xFFE6EBF1); }
    /** currently playing row: a step brighter than the other rows */
    public static long qActive() { return c(0xFF34414F); }

    // ------------------------------------------------------------------ task 6: Statistik "Playlist" card
    public static final String PL_ID = "NV119_PLAYLISTS";
    static volatile com.metrolist.music.db.entities.Playlist PL_CARD;

    /** Replaces ArraysKt.filterNotNull(weekly, monthly) in StatsScreen: adds the Playlist card as the 3rd card. */
    public static java.util.List statsPlaylists(Object[] arr) {
        java.util.ArrayList out = new java.util.ArrayList();
        if (arr != null) for (Object o : arr) if (o != null) out.add(o);
        try {
            com.metrolist.music.db.entities.Playlist p = PL_CARD;
            if (p == null) {
                java.time.LocalDateTime now = java.time.LocalDateTime.now();
                com.metrolist.music.db.entities.PlaylistEntity e = new com.metrolist.music.db.entities.PlaylistEntity(PL_ID, Nv105T.t("lb110_pl"),
                        null, now, now, false, null, null, null, null, null, null, false, false);
                p = new com.metrolist.music.db.entities.Playlist(e, 0, new java.util.ArrayList());
                PL_CARD = p;
            }
            out.add(p);
        } catch (Throwable t) { android.util.Log.w(NvCtx.TAG, "119 stats pl", t); }
        return out;
    }

    /** NavControllerImpl.navigate(route): the Playlist card opens Perpustakaan -> Playlist (own + saved playlists). */
    public static boolean nav(Object ctl, String route) {
        Nv119Menu.noteNav(ctl);
        if (route != null && route.endsWith(PL_ID)) { Nv120Pl.openLibrary(NvCtx.activity()); return true; } // 1.20 task 2
        if (Nv120Pl.route(route)) return true;
        if (route == null || !route.endsWith(PL_ID)) return false;
        try {
            ((androidx.navigation.internal.NavControllerImpl) ctl).navigate$navigation_runtime_release("library", null);
            final int[] n = {0};
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                if (Nv110Lib.TABS != null) { Nv110Lib.select(com.metrolist.music.constants.LibraryFilter.PLAYLISTS); return; }
                if (++n[0] < 12) NvUtil.MAIN.postDelayed(this, 150);
            }}, 250);
        } catch (Throwable t) { android.util.Log.w(NvCtx.TAG, "119 nav pl", t); }
        return true;
    }

    // ------------------------------------------------------------------ task 8: no "Pin/Unpin speed dial" in any menu
    // ListItemKt$$ExternalSyntheticLambda11 classIds whose headline is pin_to_speed_dial / unpin_from_speed_dial
    static final java.util.Set<Integer> PIN = new java.util.HashSet<Integer>(java.util.Arrays.asList(2, 9, 11, 15, 18, 24, 26));

    static boolean isPin(Object f) {
        try {
            Object b = f;
            if (b instanceof androidx.compose.runtime.internal.ComposableLambdaImpl) b = ((androidx.compose.runtime.internal.ComposableLambdaImpl) b)._block;
            if (b instanceof androidx.compose.material3.ListItemKt$$ExternalSyntheticLambda11)
                return PIN.contains((int) ((androidx.compose.material3.ListItemKt$$ExternalSyntheticLambda11) b).$r8$classId);
        } catch (Throwable ignored) {}
        return false;
    }

    /** First in MenuKt.Material3MenuGroup(list, ...): drops the speed-dial pin rows. */
    public static java.util.List menuFilter(java.util.List in) {
        if (in == null) return null;
        try {
            java.util.ArrayList out = null;
            for (int i = 0; i < in.size(); i++) {
                Object o = in.get(i);
                boolean drop = o instanceof com.metrolist.music.ui.component.Material3MenuItemData
                        && isPin(((com.metrolist.music.ui.component.Material3MenuItemData) o).title);
                if (drop && out == null) { out = new java.util.ArrayList(); for (int j = 0; j < i; j++) out.add(in.get(j)); }
                else if (!drop && out != null) out.add(o);
            }
            return Nv120List.inject(out != null ? out : in);
        } catch (Throwable t) { return in; }
    }
}
