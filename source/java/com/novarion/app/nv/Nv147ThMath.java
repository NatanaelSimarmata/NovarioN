package com.novarion.app.nv;


public final class Nv147ThMath {
    private Nv147ThMath() {}


    static final String[] ASSET  = {null, "nv147/alam147.mp4", "nv147/bintang147.mp4", "nv147/aurora147.mp4"};
    static final String[] POSTER = {null, "nv147/alam147_poster.jpg", "nv147/bintang147_poster.jpg", "nv147/aurora147_poster.jpg"};

    static final String[] TILE   = {null, "nv147/alam147_poster.jpg", "nv147/bintang147_tile.jpg", "nv147/aurora147_poster.jpg"};
    static final float[] FY = {0.5f, 0.5f, 1f, 0.714f};
    static final float[] SY = {0.5f, 0.5f, 1f, 0.90f};

    static final int[] BASE = {0xFF000000, 0xFF3A2A14, 0xFF050B1E, 0xFF06101C};

    static final int[][] SCRIM = {
        null,
        {0xB4000000, 0x74000000, 0x74000000, 0xBC000000},
        {0x78000000, 0x26000000, 0x26000000, 0x84000000},
        {0x9C000000, 0x5A000000, 0x5A000000, 0xA4000000},
    };

    static int kind(int k) { return k >= 1 && k <= 3 ? k : 1; }


    static float[] cover(float w, float h, float vw, float vh, float P, float px, float fy, float sy) {
        float[] out = new float[5];
        coverInto(out, w, h, vw, vh, P, px, fy, sy);
        return out;
    }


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
