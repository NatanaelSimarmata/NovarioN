package com.novarion.app.nv;

/**
 * NovarioN 1.23 r8 (worker set) — pure logic (no android.*):
 *  #4 Efisien locks the theme as-is (r9: last-used theme stays; only video/live -> Blue Frost, see
 *     Nv160SetPure) and the player views (Audio only; Vinyl + Video locked out), on top of the r7
 *     locks (100 % since r13, same look as old 125 %; Waves off, Dynamic Island off). Goal: usable on 2 GB RAM phones.
 *  #14 BUG: Vinyl still appeared in Efisien and swipe-down tore over Settings. Root cause: nothing in
 *     the pill/overlay path ever asked the Mode — Nv147Pt.view()/vinylOn()/vis() and the Nv145Pl
 *     overlay loop only read pt147_view + the always-on vinyl style, so Efisien changed nothing there.
 *     The tearing is the overlay itself: a full-screen native View above the Compose sheet whose
 *     alpha is polled every 120 ms and only fades in the last 10 % of sheet progress, while the
 *     sheet underneath collapses at display rate — two layers moving at different rates/offset.
 *     Forcing Audio in Efisien removes the overlay (and the pill) entirely, so swipe-down is the
 *     original Compose sheet alone, which collapses cleanly.
 *
 * Design: like the r7 size lock, the saved choices are NOT overwritten. Every effective-value query
 * gates on the Mode, so Netral/Turbo restore the pre-Efisien state exactly. A snapshot of
 * {theme prefs, pill view, was-in-video, breath, landscape} is still taken on entering Efisien and
 * written back on leaving, so anything that changed those prefs while locked (e.g. the default
 * theme re-applied after login) cannot leak into the restored state.
 */
public final class Nv159SetPure {
    private Nv159SetPure() {}

    public static boolean locked(int mode) { return Nv158SetPure.locked(mode); }

    // ------------------------------------------------------------------ transitions (snapshot scope of r8)
    /** Same actions as r7 (Nv158SetPure), but keyed on the r8 snapshot: a r7 Efisien user has the r7
     *  snapshot yet no r8 one, so at r8 start they snapshot theme/view first, then the locks apply. */
    public static int transition(int oldMode, int newMode, boolean has159) {
        return Nv158SetPure.transition(oldMode, newMode, has159);
    }

    public static int startAction(int mode, boolean has159) {
        return Nv158SetPure.startAction(mode, has159);
    }

    // ------------------------------------------------------------------ player view (Audio only)
    /** Effective pill view: Efisien is always Audio, whatever pt147_view says (the pref is kept). */
    public static int effView(int mode, int rawView) {
        if (locked(mode)) return Nv147PtPure.VIEW_GAMBAR;   // 212: Clasic only in Efisien
        return Nv147PtPure.view(rawView);
    }

    /** Pill shown at all? Efisien: never — no Audio|Vinyl|Video tab to tap, swipe or gesture to. */
    public static boolean pillVisible(int mode, boolean origVisible, boolean vinylOn) {
        if (locked(mode)) return false;
        return Nv147PtPure.pillVisible(origVisible, vinylOn);
    }

    /** Vinyl enabled at all (pill kind / native pill / overlay style)? Efisien: no. */
    public static boolean vinylOn(int mode, boolean settingVinyl) {
        return !locked(mode) && settingVinyl;
    }

    /** Cover style actually shown: Efisien = Default (Audio), even in landscape / video. */
    public static int effStyle(int mode, int settingStyle, int view, boolean videoMode) {
        if (locked(mode)) return Nv145PlPure.STYLE_DEFAULT;
        return Nv147PtPure.effStyle(settingStyle, view, videoMode);
    }

    /** Overlay layout: Efisien = none, including the landscape overlay (which otherwise ignores style). */
    public static int layout(int mode, int effStyle, boolean landscape, boolean landscapeOn, boolean videoMode) {
        if (locked(mode)) return Nv145PlPure.LAYOUT_NONE;
        return Nv147PtPure.layout(effStyle, landscape, landscapeOn, videoMode);
    }

    /** Controller must be switched back to Audio now (entered Efisien in Video, or auto-video on a new song). */
    public static boolean forceAudio(int mode, boolean videoModeReal) {
        return locked(mode) && videoModeReal;
    }

    /** Leaving Efisien: re-enter Video only if the user was in Video when Efisien started. */
    public static boolean restoreVideo(boolean has159, boolean wasVideo, boolean nowVideo) {
        return has159 && wasVideo && !nowVideo;
    }

    /** Breathing cover (Audio view animation): off in Efisien, saved choice kept. */
    public static boolean breath(int mode, boolean saved) { return !locked(mode) && saved; }

    /** Landscape overlay allowed: no in Efisien, saved choice kept. */
    public static boolean landscapeOn(int mode, boolean saved) { return !locked(mode) && saved; }

    // ------------------------------------------------------------------ theme (r9: last-used stays)
    /** r9: Efisien NEVER forces the original/plain theme — the last-used theme stays effective
     *  (Nv160SetPure.effMode; only a video/live theme becomes Blue Frost). Kept for callers/tests. */
    public static boolean themeOriginal(int mode) { return false; }

    /** Looping-video theme layers (live theme / gallery video decoder): off in Efisien (2 GB RAM
     *  point). Gallery PHOTO and colour-theme art are NOT heavy here — they stay locked as-is. */
    public static boolean heavyThemeAllowed(int mode) { return !locked(mode); }

    /** r9: restart only when the effective theme actually changes across the mode switch
     *  (Nv160SetPure.restartNeeded on effective tuples); this coarse form is kept for compat. */
    public static boolean restartForTheme(boolean enteringOrLeavingEfisien, boolean themeConfigured) {
        return enteringOrLeavingEfisien && themeConfigured;
    }

    // ------------------------------------------------------------------ snapshot field validation
    public static int themeMode(int raw) { return raw < 0 ? 0 : (raw > 6 ? 6 : raw); }
    public static int themePal(int raw) { return raw < 0 ? 0 : (raw > 6 ? 6 : raw); }
    public static int liveTheme(int raw) { return raw >= 1 && raw <= 3 ? raw : 0; }

    // ------------------------------------------------------------------ 2 GB RAM: polling
    /** Player overlay loop delay: in Efisien there is no overlay to animate, so poll slower
     *  (badge + force-Audio enforcement still react within 250 ms). */
    public static long loopDelay(int mode, long base) {
        if (!locked(mode)) return base;
        return base < 250L ? 250L : base;
    }
}
