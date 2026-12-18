package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;

/**
 * NovarioN 1.21: one Canvas renderer for the lyric video — the preview draws it at screen size and the exporter at
 * 1080x1920 (or 1080x1080), so the saved video looks exactly like the preview. All sizes are relative to the width.
 */
final class Nv121Render {
    static final String[] FONTS = {"sans-serif-medium", "sans-serif-condensed", "sans-serif-black", "serif", "monospace", "casual", "cursive"};
    static final int[] FONT_STYLE = {Typeface.BOLD, Typeface.BOLD, Typeface.NORMAL, Typeface.BOLD, Typeface.BOLD, Typeface.NORMAL, Typeface.BOLD};
    static final int[] COLORS = {0xFFFFFFFF, 0xFFFFF1D6, 0xFFFFC94A, 0xFF7DF3D0, 0xFFFF8FB8, 0xFF9CC8FF, 0xFF121318};
    static final int A_FADE = 0, A_TYPE = 1, A_POP = 2, A_SLIDE = 3, A_GLOW = 4, A_KARAOKE = 5;

    static final class Style {
        int font = 0, color = 0xFFFFFFFF, anim = A_GLOW;
        boolean sticker = true, square = false;
        float sx = 0.5f, sy = 0.16f, ss = 1f;   // sticker centre (0..1) and scale
        String custom = "";
    }

    final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
    Bitmap blurCover;
    // r7-perf: layout/typeface/gradient caches (rebuilt every frame before)
    private final String[] layTxt = new String[8];
    private final StaticLayout[] layVal = new StaticLayout[8];
    private final long[] layKey = new long[8];
    private int layNext;
    private Typeface tfCache; private int tfFont = -1;
    private LinearGradient scrimGrad; private int scrimW = -1, scrimH = -1; private boolean scrimDark;
    private final RectF coverR = new RectF(), coverShadowR = new RectF();
    private final android.graphics.Path coverClip = new android.graphics.Path();
    private BlurMaskFilter coverBlur; private float coverBlurR = -1f;

    static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    static float ease(float x) { x = clamp(x); return 1 - (1 - x) * (1 - x) * (1 - x); }

    static void crop(Canvas c, Bitmap b, int W, int H, Paint p) {
        if (b == null) return;
        float s = Math.max(W / (float) b.getWidth(), H / (float) b.getHeight());
        float w = b.getWidth() * s, h = b.getHeight() * s;
        c.drawBitmap(b, null, new RectF((W - w) / 2, (H - h) / 2, (W + w) / 2, (H + h) / 2), p);
    }

    /**
     * @param bg       photo / video frame drawn as background, or null
     * @param drawBg   false when the background is drawn underneath by someone else (video preview / GL export)
     * @param tMs      position in the song (absolute ms)
     */
    void draw(Canvas c, int W, int H, Nv121Lrc.Lyrics L, long tMs, long segStart, Bitmap bg, boolean drawBg, Bitmap cover,
              String title, String artist, Style st) {
        // ---------------- background
        if (drawBg) {
            if (bg != null) crop(c, bg, W, H, bp);
            else if (cover != null) {
                if (blurCover == null) {
                    Bitmap sm = Bitmap.createScaledBitmap(cover, 18, 18, true);
                    blurCover = Bitmap.createScaledBitmap(sm, 180, 180, true);
                }
                crop(c, blurCover, W, H, bp);
                c.drawColor(0x66000000);
                float side = W * (st.square ? 0.52f : 0.72f);
                float top = st.square ? H * 0.10f : H * 0.20f;
                RectF r = coverR;
                r.set((W - side) / 2, top, (W + side) / 2, top + side);
                float cbr = W * 0.03f;
                if (coverBlur == null || cbr != coverBlurR) { coverBlur = new BlurMaskFilter(cbr, BlurMaskFilter.Blur.NORMAL); coverBlurR = cbr; }
                fp.setColor(0x55000000); fp.setMaskFilter(coverBlur);
                coverShadowR.set(r.left, r.top + W * 0.015f, r.right, r.bottom + W * 0.025f);
                c.drawRoundRect(coverShadowR, W * 0.04f, W * 0.04f, fp);
                fp.setMaskFilter(null);
                int sv = c.save();
                coverClip.reset();
                coverClip.addRoundRect(r, W * 0.04f, W * 0.04f, android.graphics.Path.Direction.CW);
                c.clipPath(coverClip);
                c.drawBitmap(cover, null, r, bp);
                c.restoreToCount(sv);
            } else c.drawColor(0xFF101018);
        }
        // readability scrim behind the lyrics (keeps light text >= 4.5:1 on bright photos)
        boolean darkText = Nv120.rl(st.color) < 0.2;
        int scrim = darkText ? 0x00FFFFFF : 0x00000000;
        if (scrimGrad == null || scrimW != W || scrimH != H || scrimDark != darkText) {   // r7-perf
            scrimW = W; scrimH = H; scrimDark = darkText;
            scrimGrad = new LinearGradient(0, H * 0.35f, 0, H, scrim, darkText ? 0x8CFFFFFF : 0x99000000, Shader.TileMode.CLAMP);
        }
        fp.setShader(scrimGrad);
        c.drawRect(0, H * 0.35f, W, H, fp);
        fp.setShader(null);

        if (st.anim == A_GLOW) sparkles(c, W, H, tMs);

        // ---------------- lyrics
        float size = W * (st.square ? 0.064f : 0.07f);
        int fi = Math.max(0, Math.min(FONTS.length - 1, st.font));   // r7-perf: typeface cached
        if (tfCache == null || tfFont != fi) { tfFont = fi; tfCache = Typeface.create(FONTS[fi], FONT_STYLE[fi]); }
        tp.setTypeface(tfCache);
        tp.setTextSize(size);
        float cy = st.square ? H * 0.70f : H * 0.62f;
        int boxW = Math.round(W * 0.84f);
        if (L != null && !L.empty()) {
            int i = L.at(tMs);
            if (i >= 0) {
                Nv121Lrc.Line ln = L.lines.get(i);
                if (tMs < ln.end) drawLine(c, W, boxW, cy, ln, tMs, st, false);
                else if (st.anim == A_GLOW && tMs < ln.end + 500) drawLine(c, W, boxW, cy, ln, tMs, st, true);
            }
            // previous line still shattering while the next one fades in
            if (st.anim == A_GLOW && i > 0) {
                Nv121Lrc.Line pv = L.lines.get(i - 1);
                if (tMs >= pv.end && tMs < pv.end + 500 && L.lines.get(i).t - pv.end < 500) shatter(c, W, boxW, cy, pv, tMs - pv.end, st);
            }
        } else {
            String s = st.custom != null && st.custom.trim().length() > 0 ? st.custom.trim() : title;
            if (s != null && s.length() > 0) {
                Nv121Lrc.Line ln = new Nv121Lrc.Line();
                ln.text = s; ln.t = segStart; ln.end = Long.MAX_VALUE / 4;
                drawLine(c, W, boxW, cy, ln, tMs, st, false);
            }
        }

        // ---------------- song sticker
        if (st.sticker) sticker(c, W, H, cover, title, artist, st);
    }

    void glowPaint(Style st, float W, float a) {
        boolean dark = Nv120.rl(st.color) < 0.2;
        int shadow = dark ? 0xCCFFFFFF : 0xCC000000;
        if (st.anim == A_GLOW && !dark) tp.setShadowLayer(W * 0.022f, 0, 0, Nv120.alpha(st.color, Math.round(220 * a)));
        else tp.setShadowLayer(W * 0.012f, 0, W * 0.003f, Nv120.alpha(shadow, Math.round(((shadow >>> 24) & 255) * a)));
    }

    StaticLayout layout(CharSequence s, int w) {
        // r7-perf: plain strings cached (karaoke spannable bypasses, as in Nv122LvR.lay)
        if (!(s instanceof String)) return new StaticLayout(s, tp, w, Layout.Alignment.ALIGN_CENTER, 1.08f, 0f, false);
        String txt = (String) s;
        long key = ((long) w << 20) ^ Float.floatToIntBits(tp.getTextSize()) ^ System.identityHashCode(tp.getTypeface());
        for (int i = 0; i < layVal.length; i++)
            if (layVal[i] != null && layKey[i] == key && txt.equals(layTxt[i])) return layVal[i];
        StaticLayout v = new StaticLayout(s, tp, w, Layout.Alignment.ALIGN_CENTER, 1.08f, 0f, false);
        int slot = layNext;
        layNext = (layNext + 1) % layVal.length;
        layTxt[slot] = txt; layVal[slot] = v; layKey[slot] = key;
        return v;
    }

    void drawLine(Canvas c, int W, int boxW, float cy, Nv121Lrc.Line ln, long tMs, Style st, boolean exiting) {
        long dt = tMs - ln.t, dur = Math.max(300, ln.end - ln.t);
        float in = ease(dt / 380f);
        float out = ln.end > Long.MAX_VALUE / 8 ? 1f : clamp((ln.end - tMs) / 260f);
        if (exiting) { shatter(c, W, boxW, cy, ln, tMs - ln.end, st); return; }
        float alpha = 1f, scale = 1f, dy = 0f;
        CharSequence text = ln.text;
        switch (st.anim) {
            case A_FADE: alpha = Math.min(in, out); break;
            case A_TYPE: {
                int n = ln.text.length();
                long full = Math.min(dur * 7 / 10, Math.max(400, n * 55L));
                int k = (int) Math.min(n, Math.max(0, dt * n / Math.max(1, full)));
                text = ln.text.substring(0, k);
                alpha = out;
                break;
            }
            case A_POP: {
                float x = clamp(dt / 320f);
                scale = x < 0.7f ? 0.6f + 0.5f * (x / 0.7f) : 1.1f - 0.1f * ((x - 0.7f) / 0.3f);
                alpha = Math.min(clamp(dt / 160f), out);
                break;
            }
            case A_SLIDE: alpha = Math.min(in, out); dy = (1 - in) * W * 0.06f - (1 - out) * W * 0.04f; break;
            case A_GLOW: alpha = in; scale = 0.96f + 0.04f * in; break;
            case A_KARAOKE: alpha = Math.min(in, out); text = karaoke(ln, tMs, st.color); break;
        }
        if (alpha <= 0.01f) return;
        tp.setColor(st.anim == A_KARAOKE ? 0xFFFFFFFF : st.color);
        tp.setAlpha(Math.round(255 * alpha));
        glowPaint(st, W, alpha);
        StaticLayout sl = layout(text, boxW);
        // keep the block position stable while typing: measure the full line
        StaticLayout full = st.anim == A_TYPE ? layout(ln.text, boxW) : sl;
        int sv = c.save();
        float top = cy - full.getHeight() / 2f + dy;
        c.translate((W - boxW) / 2f, top);
        if (scale != 1f) c.scale(scale, scale, boxW / 2f, full.getHeight() / 2f);
        sl.draw(c);
        c.restoreToCount(sv);
        tp.clearShadowLayer();
        tp.setAlpha(255);
    }

    /** Karaoke: sung part in the chosen colour, the rest dimmed. Word timing when the lyrics have it, else by line progress. */
    CharSequence karaoke(Nv121Lrc.Line ln, long tMs, int col) {
        SpannableString s = new SpannableString(ln.text);
        int sung;
        if (ln.words != null && ln.wt != null) {
            StringBuilder b = new StringBuilder();
            sung = 0;
            for (int i = 0; i < ln.words.length; i++) {
                if (ln.wt[i] <= tMs) sung = Math.min(ln.text.length(), b.length() + ln.words[i].length());
                b.append(ln.words[i]);
            }
            sung = Math.min(sung, s.length());
        } else {
            float p = clamp((tMs - ln.t) / (float) Math.max(300, (ln.end - ln.t) * 0.9f));
            sung = Math.round(s.length() * p);
        }
        int dim = Nv120.alpha(Nv120.mix(col, 0xFF808080, 0.35f), 120);
        if (sung > 0) s.setSpan(new ForegroundColorSpan(col), 0, sung, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (sung < s.length()) s.setSpan(new ForegroundColorSpan(dim), sung, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    /** Glow & shatter exit (ref1 style): the line breaks into drifting sparks. */
    void shatter(Canvas c, int W, int boxW, float cy, Nv121Lrc.Line ln, long dt, Style st) {
        float x = clamp(dt / 480f);
        if (x >= 1f) return;
        tp.setColor(st.color);
        tp.setAlpha(Math.round(255 * (1 - x) * (1 - x)));
        glowPaint(st, W, 1 - x);
        StaticLayout sl = layout(ln.text, boxW);
        int sv = c.save();
        c.translate((W - boxW) / 2f, cy - sl.getHeight() / 2f - x * W * 0.02f);
        sl.draw(c);
        c.restoreToCount(sv);
        tp.clearShadowLayer(); tp.setAlpha(255);
        // sparks
        long seed = ln.t * 31 + ln.text.hashCode();
        int n = 46;
        float h = sl.getHeight();
        for (int i = 0; i < n; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            float rx = ((seed >>> 33) & 0xFFFF) / 65535f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            float ry = ((seed >>> 33) & 0xFFFF) / 65535f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            float rv = ((seed >>> 33) & 0xFFFF) / 65535f;
            float px = (W - boxW) / 2f + boxW * (0.12f + 0.76f * rx) + (rx - 0.5f) * W * 0.12f * x;
            float py = cy - h / 2f + h * ry - (0.4f + rv) * W * 0.10f * x;
            fp.setColor(Nv120.alpha(st.color, Math.round(255 * (1 - x))));
            c.drawCircle(px, py, W * (0.003f + 0.004f * rv) * (1 - x * 0.5f), fp);
        }
    }

    /** Slow twinkling stars (ref1 background feel), deterministic so preview and export match. */
    void sparkles(Canvas c, int W, int H, long tMs) {
        long seed = 77;
        for (int i = 0; i < 28; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            float rx = ((seed >>> 33) & 0xFFFF) / 65535f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            float ry = ((seed >>> 33) & 0xFFFF) / 65535f;
            float ph = (float) Math.sin(tMs / 700.0 + i * 1.7);
            float y = (ry * H - (tMs * 0.008f * (0.5f + rx))) % H;
            if (y < 0) y += H;
            fp.setColor(Nv120.alpha(0xFFFFFFFF, Math.round(70 + 90 * Math.max(0, ph))));
            c.drawCircle(rx * W, y, W * 0.0026f * (1 + Math.max(0, ph)), fp);
        }
    }

    /** Sticker bounds at the current position / scale. */
    static RectF stickerRect(int W, int H, Style st) {
        float w = W * 0.66f * st.ss, h = W * 0.17f * st.ss;
        float cx = st.sx * W, cy = st.sy * H;
        return new RectF(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
    }

    void sticker(Canvas c, int W, int H, Bitmap cover, String title, String artist, Style st) {
        RectF r = stickerRect(W, H, st);
        float rad = r.height() * 0.22f;
        fp.setColor(0x33000000); fp.setMaskFilter(new BlurMaskFilter(W * 0.02f, BlurMaskFilter.Blur.NORMAL));
        c.drawRoundRect(new RectF(r.left, r.top + W * 0.008f, r.right, r.bottom + W * 0.012f), rad, rad, fp);
        fp.setMaskFilter(null);
        fp.setColor(0xF2FFFFFF);
        c.drawRoundRect(r, rad, rad, fp);
        float pad = r.height() * 0.14f;
        RectF cr = new RectF(r.left + pad, r.top + pad, r.left + r.height() - pad, r.bottom - pad);
        if (cover != null) {
            int sv = c.save();
            android.graphics.Path clip = new android.graphics.Path();
            clip.addRoundRect(cr, rad * 0.6f, rad * 0.6f, android.graphics.Path.Direction.CW);
            c.clipPath(clip);
            int side = Math.min(cover.getWidth(), cover.getHeight());
            c.drawBitmap(cover, new Rect((cover.getWidth() - side) / 2, (cover.getHeight() - side) / 2, (cover.getWidth() + side) / 2, (cover.getHeight() + side) / 2), cr, bp);
            c.restoreToCount(sv);
        } else { fp.setColor(0xFF2A2A35); c.drawRoundRect(cr, rad * 0.6f, rad * 0.6f, fp); }
        float tx = cr.right + pad, tw = r.right - pad - tx;
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF121318);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        p.setTextSize(r.height() * 0.24f);
        String t1 = android.text.TextUtils.ellipsize(title == null ? "" : title, p, tw, android.text.TextUtils.TruncateAt.END).toString();
        c.drawText(t1, tx, r.top + r.height() * 0.46f, p);
        p.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        p.setColor(0xFF4A4C57);   // 8.6:1 on the white card
        p.setTextSize(r.height() * 0.19f);
        String t2 = android.text.TextUtils.ellipsize(artist == null ? "" : artist, p, tw, android.text.TextUtils.TruncateAt.END).toString();
        c.drawText(t2, tx, r.top + r.height() * 0.74f, p);
    }
}
