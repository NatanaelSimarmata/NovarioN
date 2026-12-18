package com.novarion.app.nv;

/**
 * r6-ps: pure logic (no android.*) for
 *  - item 1: Klasik card colours. The original card painter (CardPainter.draw) paints the face as: backdrop image (our 64x64 bitmap,
 *    stretched to the poster) under a near-black vertical gradient 0xFF171A20 -> 0xFF0A0B0F with alpha 0.92*opacity (=0.78) and +0.12
 *    (=0.90), plus a tint glow of only 12% -> 4% alpha; the tint is otherwise used only for the SAMPUL shadow tone (Klasik uses NETRAL).
 *    r5 passed the body colour only as tint + a backdrop mixed 70% toward near-black -> at most ~5% of the colour reached the pixels.
 *    r6: the painter renders the card twice with a BLACK and a WHITE backdrop (low opacity). Everything the painter draws over the
 *    backdrop is linear in the backdrop colour: px = K + M * backdrop, so  K = A  and  M = B - A  (premultiplied, per channel).
 *    Any body colour C is then composed exactly as the painter would paint it with backdrop C:  out = A + (B - A) * C.
 *    For light colours the painter's white text/icons are switched to dark ink (outside the cover picture) so they stay readable.
 *  - item 5: output format (Live Photo / MP4 / GIF / Gambar diam), legacy mapping of old saved posters, Live Photo size, audio start.
 */
public final class Nv157PsPure {
    private Nv157PsPure() {}

    // ------------------------------------------------------------------ item 5: formats
    public static final int F_LIVE = 0, F_MP4 = 1, F_GIF = 2, F_STILL = 3;

    /** Old saved poster (no ofmt field): live=false -> Gambar diam, live=true -> its old liveFmt (0 MP4, 1 GIF). */
    static int legacy(boolean live, int liveFmt) { return !live ? F_STILL : liveFmt == 1 ? F_GIF : F_MP4; }

    static int norm(int f) { return f < F_LIVE || f > F_STILL ? F_LIVE : f; }

    static boolean moving(int f) { return norm(f) != F_STILL; }
    static boolean hasAudio(int f) { f = norm(f); return f == F_LIVE || f == F_MP4; }

    /** Live Photo video size: poster aspect, long side <= 1080 (WhatsApp / gallery friendly), even numbers. */
    static int[] liveSize(int W, int H) {
        float k = Math.min(1f, 1080f / Math.max(W, H));
        return new int[]{Math.max(16, Math.round(W * k)) & ~1, Math.max(16, Math.round(H * k)) & ~1};
    }

    /** Still frame of the Live Photo = middle of the loop (ms). */
    static long stillMs(int liveSec) { return Math.max(1, liveSec) * 500L; }

    /**
     * Start of the song segment for the poster audio (ms).
     * 1) the poster's lyric quote: first quote line found in synced (not estimated) lyrics -> 0.8 s before it;
     * 2) synced lyrics: the window with the most lines (same rule as the video editor's default start);
     * 3) else 30 % into the song (video editor fallback). Always clamped so start+len fits the song when the duration is known.
     */
    static long audioStart(long[] t, String[] text, boolean synced, String quote, long durMs, long lenMs) {
        long s = -1;
        if (synced && t != null && t.length > 0) {
            String q = firstLine(quote);
            if (q.length() > 0 && text != null) for (int i = 0; i < t.length && i < text.length; i++) {
                if (text[i] != null && canon(text[i]).equals(q)) { s = Math.max(0, t[i] - 800); break; }
            }
            if (s < 0) {
                long best = t[0]; int bestN = -1;
                for (long a : t) { int n = 0; for (long b : t) if (b >= a && b < a + lenMs) n++; if (n > bestN) { bestN = n; best = a; } }
                s = Math.max(0, best - 800);
            }
        }
        if (s < 0) s = durMs > 0 ? durMs * 3 / 10 : 0;
        if (durMs > 0 && s + lenMs > durMs) s = Math.max(0, durMs - lenMs);
        return s;
    }

    static String firstLine(String q) {
        if (q == null) return "";
        for (String l : q.split("\n")) { String c = canon(l); if (c.length() > 0) return c; }
        return "";
    }
    static String canon(String s) { return s == null ? "" : s.trim().replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT); }

    // ------------------------------------------------------------------ item 1: Klasik colours (matting)
    /** Painter opacity used for the two matte renders (base gradient alpha 0.09 .. 0.21 -> the colour shows ~80-90 %). */
    static final float MATTE_OPACITY = 0.10f, MATTE_OPACITY_B = 0.1003f;   // B differs so the painter's CardKey cache renders again

    /** Klasik rim (pinggiran) band width in design px (face 440 x 660, corner 48). r5 used a 9 px line. */
    static final float RIM_W = 16f;

    /**
     * Cover picture rect inside the face (opaque block: backdrop invisible), in pixels {l,t,r,b} or null.
     * A/B: unpremultiplied ARGB of the black / white backdrop renders. face = {l,t,r,b} of the face in the bitmap.
     */
    static int[] coverRect(int[] A, int[] B, int w, int h, int[] face) {
        int fl = Math.max(0, face[0]), ft = Math.max(0, face[1]), fr = Math.min(w, face[2]), fb = Math.min(h, face[3]);
        int fw = fr - fl, fh = fb - ft;
        if (fw < 8 || fh < 8) return null;
        boolean[] row = new boolean[fh];
        for (int y = ft; y < fb; y++) {
            int n = 0;
            for (int x = fl; x < fr; x++) if (opaque(A[y * w + x], B[y * w + x])) n++;
            row[y - ft] = n > fw * 0.55f;
        }
        int bs = -1, bl = 0;
        for (int y = 0; y < fh; ) {
            if (!row[y]) { y++; continue; }
            int s = y; while (y < fh && row[y]) y++;
            if (y - s > bl) { bl = y - s; bs = s; }
        }
        if (bs < 0 || bl < fh * 0.12f) return null;
        int t = ft + bs, b = t + bl, l = -1, r = -1;
        for (int x = fl; x < fr; x++) {
            int n = 0;
            for (int y = t; y < b; y++) if (opaque(A[y * w + x], B[y * w + x])) n++;
            if (n > bl * 0.55f) { if (l < 0) l = x; r = x + 1; }
        }
        if (l < 0) return null;
        return new int[]{l, t, r, b};
    }

    /** Backdrop not visible at this pixel (black and white renders equal). */
    static boolean opaque(int a, int b) {
        int d = Math.abs(((b >> 16) & 255) - ((a >> 16) & 255)) + Math.abs(((b >> 8) & 255) - ((a >> 8) & 255)) + Math.abs((b & 255) - (a & 255));
        return d < 3 * 15 && ((a >>> 24) > 200);
    }

    /**
     * Composes the Klasik card with body colour C into out (unpremultiplied ARGB, like Bitmap.getPixels/setPixels).
     * ink != 0: white-ish solid foreground (text, icons, progress bar) inside the face but outside the cover becomes ink.
     */
    static void compose(int[] A, int[] B, int[] out, int w, int h, int C, int ink, int[] cover, int[] face) {
        int cr = (C >> 16) & 255, cg = (C >> 8) & 255, cb = C & 255;
        int ir = (ink >> 16) & 255, ig = (ink >> 8) & 255, ib = ink & 255;
        for (int y = 0; y < h; y++) {
            boolean inCovY = cover != null && y >= cover[1] - 1 && y < cover[3] + 1;
            boolean inkY = ink != 0 && face != null && y >= face[1] && y < face[3];
            for (int x = 0; x < w; x++) {
                int i = y * w + x, a = A[i], b = B[i];
                boolean inkP = inkY && x >= face[0] && x < face[2] && !(inCovY && x >= cover[0] - 1 && x < cover[2] + 1);
                if (a == b && !inkP) { out[i] = a; continue; }
                int aa = a >>> 24, ba = b >>> 24, oa = Math.max(aa, ba);
                if (oa == 0) { out[i] = 0; continue; }
                // premultiplied
                float ar = ((a >> 16) & 255) * aa / 255f, ag = ((a >> 8) & 255) * aa / 255f, ab = (a & 255) * aa / 255f;
                float br = ((b >> 16) & 255) * ba / 255f, bg = ((b >> 8) & 255) * ba / 255f, bb = (b & 255) * ba / 255f;
                float mr = cl((br - ar) / 255f), mg = cl((bg - ag) / 255f), mb = cl((bb - ab) / 255f);
                float r = ar + mr * cr, g = ag + mg * cg, bl = ab + mb * cb;
                if (inkP) {
                    float m = (mr + mg + mb) / 3f, f = 1f - m;            // foreground coverage
                    if (f > 0.45f) {
                        float mn = Math.min(ar, Math.min(ag, ab)) / f;     // foreground colour (unpremultiplied over black)
                        float k = smooth(0.45f, 0.85f, f) * smooth(185f, 235f, mn);
                        if (k > 0) {
                            r += k * (ir * f + mr * cr - r); g += k * (ig * f + mg * cg - g); bl += k * (ib * f + mb * cb - bl);
                        }
                    }
                }
                float ka = 255f / oa;
                out[i] = (oa << 24) | (c8(r * ka) << 16) | (c8(g * ka) << 8) | c8(bl * ka);
            }
        }
    }

    static float cl(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    static int c8(float v) { int k = Math.round(v); return k < 0 ? 0 : k > 255 ? 255 : k; }
    static float smooth(float e0, float e1, float x) { float t = cl((x - e0) / (e1 - e0)); return t * t * (3 - 2 * t); }

    /** Ink for the painter's white text on body colour C: 0 = keep white (dark / mid colours). */
    static int inkFor(int C) { return Nv156PsPure.light(C) ? 0xFF1E1B25 : 0; }

    /** Face rect of the Klasik bitmap (pixels) for bucket width. */
    static int[] face(int bucket) {
        float F = bucket / Nv156PsPure.K_W, p = Nv156PsPure.K_PAD * F;
        return new int[]{Math.round(p), Math.round(p), Math.round(p + Nv156PsPure.K_W * F), Math.round(p + Nv156PsPure.K_H * F)};
    }
}
