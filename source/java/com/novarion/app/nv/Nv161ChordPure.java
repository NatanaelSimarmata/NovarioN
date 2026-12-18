package com.novarion.app.nv;

/**
 * NovarioN 1.23 r10 worker chord (item 12 F): pure geometry for the 🎹/🎸 Chord logo
 * drawn by the Vinyl canvas (Nv145PlView.Face.drawVinyl), in dp units.
 *
 * Placement (Nova 14:22: no clash with quality badge / progress line / quick lyrics):
 * right of the centred title, on the title's visual centre line. The title/artist text
 * width is narrowed to w-170dp (was w-150) so centred text ends at w-85, 10dp clear of
 * the logo's left edge (w-75). Logo right edge w-41 stays 12dp clear of the vertical
 * volume track (x = w-26, track w-29..w-23). Logo top = yTitle-25 = yArtist+5, i.e.
 * below the quick-lyrics bottom (yArtist-32, or yMode-28 = yArtist-68 with mode pill)
 * and below the badge bottom (badge centre clamped to maxBottom-badgeH/2 where
 * maxBottom is yArtist-32 / yMode-28, so badge bottom <= yArtist-32). Logo bottom =
 * yTitle+9, 10dp above the heart/output pill top (yPill-25 = yTitle+19). The progress
 * arc lives around the record, far above yArtist. Left icon column ends at x=52.
 */
public final class Nv161ChordPure {
    private Nv161ChordPure() {}

    public static final float LOGO_R = 17f;        // drawn circle radius (dp)
    public static final float LOGO_HIT = 21f;      // touch half-size (dp)
    public static final float TITLE_RESERVE = 170f; // title/artist max width = w - this

    /** Logo centre x for a canvas width w (dp). */
    public static float logoCx(float w) { return w - 58f; }

    /** Logo centre y given the title baseline yTitle (dp): title visual centre. */
    public static float logoCy(float yTitle) { return yTitle - 8f; }

    /** Right edge of centred title/artist text (dp). */
    public static float titleRight(float w) { return w / 2f + (w - TITLE_RESERVE) / 2f; }

    /** True when the logo circle clears volume track, title text, quick lyrics/badge
     *  zone above, and the heart pill below. All inputs in dp; yArtist = yTitle-30,
     *  quickBottom = bottom of quick lyrics / badge zone, pillTop = heart pill top. */
    public static boolean clears(float w, float yTitle, float quickBottom, float pillTop) {
        float cx = logoCx(w), cy = logoCy(yTitle);
        if (cx - LOGO_R < titleRight(w) + 6f) return false;      // title text
        if (cx + LOGO_R > w - 35f) return false;                 // volume track (w-29)
        if (cy - LOGO_R < quickBottom + 6f) return false;        // badge / quick lyrics
        if (cy + LOGO_R > pillTop - 6f) return false;            // heart/output pill
        if (cx - LOGO_HIT < 56f) return false;                   // left icon column (ends 52)
        return true;
    }
}
