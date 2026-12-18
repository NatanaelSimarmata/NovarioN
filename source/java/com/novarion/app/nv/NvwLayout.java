package com.novarion.app.nv;

/**
 * T1 Cosmos + Kristal Diamond widget layout. Pure Java (no android.*) so the exact same code
 * renders on the phone (Canvas) and in desktop previews (AWT). Units: "design px" of the mockup
 * crop (frame = 690 x 760), scaled by k to real pixels.
 */
public final class NvwLayout {
    public interface P {
        /** draw asset region (sx,sy,sw,sh) into (dx,dy,dw,dh); sw<=0 = whole image */
        void img(String name, float sx, float sy, float sw, float sh, float dx, float dy, float dw, float dh);
        void cover(float x, float y, float w, float h, float dim);
        float measure(String s, float size, int weight);
        /** align 0 left, 1 centre, 2 right; c2 != c1 = horizontal gradient */
        void text(String s, float x, float baseline, float size, int weight, int c1, int c2, int align);
        void hit(int which, float x, float y, float w, float h);
    }

    public static final int HIT_OPEN = 0, HIT_PREV = 1, HIT_PLAY = 2, HIT_NEXT = 3;
    public static final int TINY = 0, STRIP = 1, WIDE = 2, TALL = 3, FULL = 4;
    static final int W_SEMI = 600, W_BOLD = 700, W_MED = 500;
    static final int C_HDR1 = 0xFF9275E2, C_HDR2 = 0xFF8599E1, C_WHITE = 0xFFFAFAFB,
            C_ARTIST = 0xFF9C95D6, C_TIME = 0xFFB3A9CB;

    public static int mode(float wdp, float hdp) {
        float a = wdp / Math.max(1f, hdp);
        if (a >= 2.4f) return STRIP;
        if (Math.min(wdp, hdp) < 120f) return TINY;
        if (a >= 1.3f) return WIDE;
        if (a <= 0.78f) return TALL;
        return FULL;
    }

    /** px per design unit */
    public static float scale(int mode, float w, float h) {
        switch (mode) {
            case TINY: return Math.min(w, h) / 380f;
            case STRIP: return h / 300f;
            case WIDE: return h / 560f;
            case TALL: return w / 600f;
            default: return Math.min(w / 690f, h / 760f);
        }
    }

    /** Draw in design units (caller pre-scales the canvas by k). */
    public static void draw(P p, int mode, float W, float H, String title, String artist, String header,
                            long pos, long dur, boolean playing) {
        frame(p, W, H);
        if (title == null || title.length() == 0) title = "NovarioN";
        if (artist == null) artist = "";
        String T = title.toUpperCase();
        float prog = dur > 0 ? Math.max(0f, Math.min(1f, pos / (float) dur)) : 0f;
        String t1 = fmt(pos), t2 = "-" + fmt(Math.max(0, dur - pos));
        String play = playing ? "nvw_pause" : "nvw_play";
        switch (mode) {
            case TINY: {
                float cs = Math.min(1f, Math.min(W, H) / 440f), m = 40f * cs;
                p.cover(m, m, W - 2 * m, H - 2 * m, 0.25f);
                nine(p, "nvw_frame", W, H);
                float s = Math.min(W, H) * 0.45f;
                float x = (W - s) / 2f, y = (H - s) / 2f;
                p.img(play, 0, 0, 0, 0, x - s * 0.05f, y - s * 0.05f, s * 1.1f, s * 1.1f);
                p.hit(HIT_OPEN, 0, 0, W, H);
                p.hit(HIT_PLAY, x, y, s, s);
                return;
            }
            case STRIP: {
                float cy = 40f, S = H - 80f;
                coverFrame(p, 40f, cy, S);
                float bs = 0.72f;
                float pw = 144 * bs, ph = 162 * bs, gap = 14f;
                float bx = W - 46f - (pw * 2 + ph + gap * 2);
                buttons(p, bx, H / 2f, bs, gap, play);
                float x0 = 40f + S + 24f, x1 = bx - 20f;
                textLine(p, T, x0, 118f, 38f, W_BOLD, C_WHITE, C_WHITE, x1 - x0, 0);
                textLine(p, artist, x0, 160f, 30f, W_MED, C_ARTIST, C_ARTIST, x1 - x0, 0);
                bar(p, x0, 184f, x1 - x0, 0.8f, prog);
                p.text(t1, x0 + 6f, 252f, 24f, W_MED, C_TIME, C_TIME, 0);
                p.text(t2, x1 - 6f, 252f, 24f, W_MED, C_TIME, C_TIME, 2);
                p.hit(HIT_OPEN, 40f, cy, x1 - 40f, S);
                return;
            }
            case WIDE: {
                headerRow(p, header);
                float S = Math.min(H - 186f, (W - 62f - 52f - 28f) * 0.45f);
                coverFrame(p, 52f, 134f, S);
                float x0 = 52f + S + 28f, x1 = W - 62f, cw = x1 - x0;
                textLine(p, T, x0, 214f, 42f, W_BOLD, C_WHITE, C_WHITE, cw, 0);
                textLine(p, artist, x0, 262f, 34f, W_MED, C_ARTIST, C_ARTIST, cw, 0);
                bar(p, x0, 288f, cw, 1f, prog);
                p.text(t1, x0 + 9f, 360f, 28f, W_MED, C_TIME, C_TIME, 0);
                p.text(t2, x1 - 9f, 360f, 28f, W_MED, C_TIME, C_TIME, 2);
                float avail = (H - 52f) - 378f;
                float bs = Math.min(avail / 162f, cw / (144f + 162f + 144f + 44f));
                bs = Math.min(bs, 1f);
                float gap = 22f * bs, tot = 144 * bs * 2 + 162 * bs + gap * 2;
                buttons(p, x0 + (cw - tot) / 2f, 378f + avail / 2f, bs, gap, play);
                p.hit(HIT_OPEN, 52f, 134f, x1 - 52f, 154f);
                return;
            }
            case TALL: {
                headerRow(p, header);
                float playY = H - 58f - 162f;
                float gap = 22f, tot = 144 * 2 + 162 + gap * 2;
                buttons(p, (W - tot) / 2f, playY + 81f, 1f, gap, play);
                float tb = playY - 42f, barTop = playY - 114f;
                bar(p, 63f, barTop, W - 126f, 1f, prog);
                p.text(t1, 72f, tb, 28f, W_MED, C_TIME, C_TIME, 0);
                p.text(t2, W - 72f, tb, 28f, W_MED, C_TIME, C_TIME, 2);
                float ab = barTop - 44f, tib = ab - 50f;
                textLine(p, artist, W / 2f, ab, 34f, W_MED, C_ARTIST, C_ARTIST, W - 120f, 1);
                textLine(p, T, W / 2f, tib, 42f, W_BOLD, C_WHITE, C_WHITE, W - 120f, 1);
                float top = 134f, bot = tib - 42f - 26f;
                float S = Math.max(120f, Math.min(W - 120f, bot - top));
                float cy = top + Math.max(0f, (bot - top - S) / 2f);
                coverFrame(p, (W - S) / 2f, cy, S);
                p.hit(HIT_OPEN, 52f, top, W - 104f, tib + 12f - top);
                return;
            }
            default: {
                float ox = (W - 690f) / 2f, oy = (H - 760f) / 2f;
                headerRowAt(p, header, ox, oy);
                coverFrame(p, ox + 52f, oy + 134f, 254f);
                textLine(p, T, ox + 319f, oy + 252f, 42f, W_BOLD, C_WHITE, C_WHITE, 309f, 0);
                textLine(p, artist, ox + 319f, oy + 302f, 34f, W_MED, C_ARTIST, C_ARTIST, 309f, 0);
                bar(p, ox + 63f, oy + 424f, 565f, 1f, prog);
                p.text(t1, ox + 72f, oy + 496f, 28f, W_MED, C_TIME, C_TIME, 0);
                p.text(t2, ox + 619f, oy + 496f, 28f, W_MED, C_TIME, C_TIME, 2);
                p.img("nvw_prev", 0, 0, 0, 0, ox + 60f, oy + 538f, 160f, 162f);
                p.img(play, 0, 0, 0, 0, ox + 256f, oy + 530f, 178f, 178f);
                p.img("nvw_next", 0, 0, 0, 0, ox + 470f, oy + 538f, 160f, 162f);
                p.hit(HIT_PREV, ox + 68f, oy + 546f, 144f, 146f);
                p.hit(HIT_PLAY, ox + 264f, oy + 538f, 162f, 162f);
                p.hit(HIT_NEXT, ox + 478f, oy + 546f, 144f, 146f);
                p.hit(HIT_OPEN, ox + 52f, oy + 134f, 586f, 254f);
            }
        }
    }

    // ---- pieces -------------------------------------------------------------------------
    static final float BW = 690f, BH = 760f, IN = 200f;

    /** 9-slice of the cosmos + kristal base (corners keep their shape). */
    static void frame(P p, float W, float H) { nine(p, "nvw_base", W, H); }

    static void nine(P p, String img, float W, float H) {
        float cs = Math.min(1f, Math.min(W, H) / 440f);
        float c = IN * cs;
        float mw = W - 2 * c, mh = H - 2 * c;
        float sm = BW - 2 * IN, smh = BH - 2 * IN;
        p.img(img, IN, IN, sm, smh, c, c, mw, mh);            // centre
        p.img(img, IN, 0, sm, IN, c, 0, mw, c);               // top
        p.img(img, IN, BH - IN, sm, IN, c, H - c, mw, c);     // bottom
        p.img(img, 0, IN, IN, smh, 0, c, c, mh);              // left
        p.img(img, BW - IN, IN, IN, smh, W - c, c, c, mh);    // right
        p.img(img, 0, 0, IN, IN, 0, 0, c, c);
        p.img(img, BW - IN, 0, IN, IN, W - c, 0, c, c);
        p.img(img, 0, BH - IN, IN, IN, 0, H - c, c, c);
        p.img(img, BW - IN, BH - IN, IN, IN, W - c, H - c, c, c);
    }

    static void headerRow(P p, String header) { headerRowAt(p, header, 0f, 0f); }

    static void headerRowAt(P p, String header, float ox, float oy) {
        p.img("nvw_icon", 0, 0, 0, 0, ox + 64f, oy + 62f, 46f, 46f);
        p.text(header == null ? "NovarioN Player" : header, ox + 120f, oy + 99f, 40f, W_SEMI, C_HDR1, C_HDR2, 0);
    }

    static void coverFrame(P p, float x, float y, float S) {
        float f = S / 254f;
        p.cover(x + 24f * f, y + 23f * f, 205f * f, 208f * f, 0f);
        p.img("nvw_cover", 0, 0, 0, 0, x, y, S, S);
    }

    /** 3-slice crystal track with the diamond thumb at prog */
    static void bar(P p, float x, float y, float w, float s, float prog) {
        float h = 46f * s, cap = 44f * s;
        p.img("nvw_bar", 0, 0, 44, 46, x, y, cap, h);
        p.img("nvw_bar", 44, 0, 477, 46, x + cap, y, Math.max(1f, w - 2 * cap), h);
        p.img("nvw_bar", 521, 0, 44, 46, x + w - cap, y, cap, h);
        float tw = 44f * s;
        float tx = x + prog * (w - tw);
        p.img("nvw_thumb", 0, 0, 0, 0, tx, y, tw, h);
    }

    static void buttons(P p, float x, float cy, float bs, float gap, String play) {
        float pw = 144f * bs, ph = 146f * bs, qs = 162f * bs;
        float xp = x, xq = x + pw + gap, xn = xq + qs + gap;
        float e = 8f * bs;
        p.img("nvw_prev", 0, 0, 0, 0, xp - e, cy - ph / 2f - e, pw + 2 * e, ph + 2 * e);
        p.img(play, 0, 0, 0, 0, xq - e, cy - qs / 2f - e, qs + 2 * e, qs + 2 * e);
        p.img("nvw_next", 0, 0, 0, 0, xn - e, cy - ph / 2f - e, pw + 2 * e, ph + 2 * e);
        p.hit(HIT_PREV, xp, cy - ph / 2f, pw, ph);
        p.hit(HIT_PLAY, xq, cy - qs / 2f, qs, qs);
        p.hit(HIT_NEXT, xn, cy - ph / 2f, pw, ph);
    }

    /** single line: shrink to 80% then ellipsize */
    static void textLine(P p, String s, float x, float base, float size, int wt, int c1, int c2, float maxW, int align) {
        if (s == null || s.length() == 0) return;
        float sz = size;
        float w = p.measure(s, sz, wt);
        if (w > maxW) { sz = Math.max(size * 0.8f, size * maxW / w); w = p.measure(s, sz, wt); }
        if (w > maxW) {
            String e = "\u2026";
            int lo = 0, hi = s.length();
            while (lo < hi) {
                int mid = (lo + hi + 1) / 2;
                if (p.measure(s.substring(0, mid).trim() + e, sz, wt) <= maxW) lo = mid; else hi = mid - 1;
            }
            s = s.substring(0, lo).trim() + e;
        }
        p.text(s, x, base, sz, wt, c1, c2, align);
    }

    public static String fmt(long ms) {
        long s = Math.max(0L, ms / 1000L);
        long h = s / 3600L, m = (s % 3600L) / 60L, r = s % 60L;
        if (h > 0) return h + ":" + (m < 10 ? "0" : "") + m + ":" + (r < 10 ? "0" : "") + r;
        return m + ":" + (r < 10 ? "0" : "") + r;
    }
}
