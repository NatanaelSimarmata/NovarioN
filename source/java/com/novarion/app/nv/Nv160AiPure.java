package com.novarion.app.nv;

/**
 * NovarioN 1.23 r9 worker "ai" — pure logic, no android.* (VM-tested qa160/ai).
 * A) keyboard pad maths, B/C) layer-aware quick chips. Builds on Nv159AiPure (r8).
 *
 * A) Why r8's pad had NO visible effect (proven from the r8 code + platform semantics, NOTES-160-ai):
 * r8 padded by max(ime, nav, obscured, shortfall) where BOTH new terms were derived from
 * getWindowVisibleDisplayFrame().bottom, while the sheet window was SOFT_INPUT_ADJUST_NOTHING.
 * With ADJUST_NOTHING the IME is omitted from the window's visible insets, so the visible display
 * frame does not move when the keyboard opens: obscured = screenH - vis.bottom = 0 and
 * shortfall = 0 (input bottom is still inside the unmoved frame). The r8 formula therefore
 * collapsed to exactly r7's max(ime, nav) — "sama ae" was guaranteed, on every surface.
 * (The Dynamic Island overlay sheet did not even get r8's kbFix: it kept Nv147Di.styleWindow's
 * max(ime, nav) only.) And max(ime, nav) is itself short on Nova's phone: the IME *content* inset
 * excludes Gboard's visible toolbar/candidate strip above the keys (InputMethodService.Insets
 * contentTopInsets vs visibleTopInsets), so the input row stayed behind that strip.
 * r9 therefore (Nv160Ai.kbFix) uses SOFT_INPUT_ADJUST_PAN: visible insets then include the IME's
 * visible frame (toolbar included), the visible display frame really shrinks to the toolbar top,
 * and the pad below is measured against that frame in screen coordinates. Pan is also a second,
 * independent lift: the system pans the focused input into the visible frame; once our padding
 * puts the input inside that frame the pan releases, so the steady state is not double-lifted.
 */
public final class Nv160AiPure {
    private Nv160AiPure() {}

    // ================================================================== A) keyboard maths
    /**
     * Bottom padding so the sheet content bottom sits at/above the visible frame bottom.
     * All Y values are screen coordinates. ime/nav are the inset floors (keyboard closed -> nav).
     * rootBottom/visBottom/inputBottom <= 0 = not measured yet (fall back to the inset floor).
     * rootBottom - visBottom is coordinate-consistent (unlike r8's screenH - vis.bottom, which
     * mixed heightPixels with display coordinates and could under-count by the nav bar).
     */
    public static int kbPad(int ime, int nav, int rootBottom, int visBottom, int inputBottom, int currentPad) {
        int p = Math.max(Math.max(0, ime), Math.max(0, nav));
        if (visBottom > 0 && rootBottom > 0) p = Math.max(p, rootBottom - visBottom);
        if (visBottom > 0 && inputBottom > visBottom) p = Math.max(p, Math.max(0, currentPad) + (inputBottom - visBottom));
        return Math.max(0, p);
    }

    /**
     * Hold the largest pad seen while this keyboard stays up (toolbar/suggestion strip settling,
     * pan releasing): prevents pad/pan oscillation. A genuinely smaller keyboard (ime drops by
     * more than slack) releases the hold so no big gap is left. Keyboard closed -> computed (nav).
     */
    public static int kbHold(int computed, int prevPad, int ime, int prevIme, int slackPx) {
        if (ime <= 0 || prevIme <= 0 || prevPad <= computed) return computed;
        if (ime + Math.max(0, slackPx) >= prevIme) return prevPad;
        return computed;
    }

    /** Never pad away the whole sheet (broken frame maths must not blank the UI). */
    public static int kbCap(int pad, int screenH, int baseH) {
        if (screenH <= 0) return Math.max(0, pad);
        return Math.min(Math.max(0, pad), Math.max(0, screenH - baseH / 3));
    }

    /** Sheet height while typing (r7/r8 rule): grow by the cover, capped below the status bar. */
    public static int kbHeight(int baseH, int pad, int nav, int screenH, int topInset) {
        return Nv158AiPure.kbHeight(baseH, pad, nav, screenH, topInset);
    }

    // ================================================================== B/C) quick chips
    // Chip ids: 0..2 keep r8's (My Mix / Favorit / Top 70), 3 = sound style (now style ONLY).
    public static final int CHIP_MIX = 0, CHIP_FAV = 1, CHIP_TOP = 2, CHIP_STYLE = 3, CHIP_AMBIENT = 4,
            CHIP_YT_FAV = 5, CHIP_YT_WL = 6, CHIP_YT_HIST = 7, CHIP_YT_SUBS = 8;

    /** B) Music layer: Putar My Mix · Favorit · Top 70 · ≈ Gaya Suara · Mode Ambient. */
    public static final int[] MUSIC_CHIPS = {CHIP_MIX, CHIP_FAV, CHIP_TOP, CHIP_STYLE, CHIP_AMBIENT};
    /** C) YouTube layer: Favorit YouTube · Tonton nanti · Riwayat tontonan · Langganan · ≈ Gaya Suara. */
    public static final int[] YT_CHIPS = {CHIP_YT_FAV, CHIP_YT_WL, CHIP_YT_HIST, CHIP_YT_SUBS, CHIP_STYLE};

    public static int[] chips(boolean ytLayer) { return ytLayer ? YT_CHIPS : MUSIC_CHIPS; }

    /**
     * Chip -> collection decision, wired to the existing r8 actions (Nv159Ai.playDec).
     * Style/Ambient are not collections: null (handled by Nv160Ai, each on its own — r9 B).
     * YouTube chips always mean the YouTube collections; music chips keep r8 layer semantics
     * for Favorit (only shown in the music layer now, but the decision stays correct either way).
     */
    public static Nv159AiPure.Dec chipDec(int chip, boolean ytLayer) {
        switch (chip) {
            case CHIP_MIX: return new Nv159AiPure.Dec(Nv159AiPure.T_MIX, 0, false, null);
            case CHIP_FAV: return ytLayer ? new Nv159AiPure.Dec(Nv159AiPure.T_YT, Nv159AiPure.YK_LIKED, false, null)
                                          : new Nv159AiPure.Dec(Nv159AiPure.T_MUSIC, Nv158AiPure.K_FAV, false, null);
            case CHIP_TOP: return new Nv159AiPure.Dec(Nv159AiPure.T_MUSIC, Nv158AiPure.K_TOP, false, null);
            case CHIP_YT_FAV: return new Nv159AiPure.Dec(Nv159AiPure.T_YT, Nv159AiPure.YK_LIKED, false, null);
            case CHIP_YT_WL: return new Nv159AiPure.Dec(Nv159AiPure.T_YT, Nv159AiPure.YK_WL, false, null);
            case CHIP_YT_HIST: return new Nv159AiPure.Dec(Nv159AiPure.T_YT, Nv159AiPure.YK_HIST, false, null);
            case CHIP_YT_SUBS: return new Nv159AiPure.Dec(Nv159AiPure.T_YT, Nv159AiPure.YK_SUBS, false, null);
            default: return null;   // CHIP_STYLE / CHIP_AMBIENT
        }
    }
}
