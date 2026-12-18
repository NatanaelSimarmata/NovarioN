package com.novarion.app.nv;

/**
 * NovarioN 1.10 (vc47) task 3: pure maths for the video live themes (no Android imports -> unit-tested on the VM).
 * Scale-to-cover (never stretched, never letterboxed) with a vertical FOCUS: the video row fy (0 = top .. 1 = bottom of
 * the clip) is placed at screen row sy (0..1), clamped so the frame always covers the view. Horizontal: centred, oversized
 * by the Nv111 parallax travel P and shifted by px (same maths as Nv111.Gallery / Nv145ThVid.VidView.fit).
 *  - Aurora (1.10 kind 3): lake water line (clip row 0.714) at 90 % of the screen height -> landscape keeps the snowy peaks
 *    (rows 0.48-0.71, tips slightly cut on 20:9+), the shoreline and some reflection; portrait = whole clip (clamp).
 *  - Bintang-bintang & Asteroid (kind 2): bottom anchored (mountain silhouette stays on the bottom edge).
 *  - Alam (kind 1): centred.
 */
public final class Nv147ThMath {
    private Nv147ThMath() {}

    /** index = live kind (1 Alam, 2 Bintang-bintang & Asteroid, 3 Aurora). */
    static final String[] ASSET  = {null, "nv147/alam147.mp4", "nv147/bintang147.mp4", "nv147/aurora147.mp4"};
    static final String[] POSTER = {null, "nv147/alam147_poster.jpg", "nv147/bintang147_poster.jpg", "nv147/aurora147_poster.jpg"};
    /** round theme-screen tile image (Bintang: a shooting-star frame; others = poster) */
    static final String[] TILE   = {null, "nv147/alam147_poster.jpg", "nv147/bintang147_tile.jpg", "nv147/aurora147_poster.jpg"};
    static final float[] FY = {0.5f, 0.5f, 1f, 0.714f};
    static final float[] SY = {0.5f, 0.5f, 1f, 0.90f};
    /** base colour behind the poster (average edge colour of each clip) */
    static final int[] BASE = {0xFF000000, 0xFF3A2A14, 0xFF050B1E, 0xFF06101C};
    /** scrim stops top, upper-mid, lower-mid, bottom (Hitam text = light): Alam is a bright cream/orange scene -> darker. */
    static final int[][] SCRIM = {
        null,
        {0xB4000000, 0x74000000, 0x74000000, 0xBC000000},   // Alam
        {0x78000000, 0x26000000, 0x26000000, 0x84000000},   // Bintang (already dark)
        {0x9C000000, 0x5A000000, 0x5A000000, 0xA4000000},   // Aurora
    };

    static int kind(int k) { return k >= 1 && k <= 3 ? k : 1; }

    /**
     * out = {scale, x, y, drawnW, drawnH}: a vw x vh frame scaled by `scale` and drawn with its top-left at (x, y) inside a
     * w x h view covers it completely; aspect preserved.
     */
    static float[] cover(float w, float h, float vw, float vh, float P, float px, float fy, float sy) {
        float[] out = new float[5];
        coverInto(out, w, h, vw, vh, P, px, fy, sy);
        return out;
    }

    /** r14-perf: same maths as cover(), into a caller-owned array (Poster.draw runs per parallax frame). */
    static void coverInto(float[] out, float w, float h, float vw, float vh, float P, float px, float fy, float sy) {
        float tw = w * (1f + P);
        float s = Math.max(tw / vw, h / vh);
        float bw = vw * s, bh = vh * s;
        float x = -(bw - w - P * w) / 2f - px * P * w;
        float y = sy * h - fy * bh;
        if (y > 0f) y = 0f;
        if (y < h - bh) y = h - bh;
        out[0] = s; out[1] = x; out[2] = y; out[3] = bw; out[4] = bh;
    }
}
