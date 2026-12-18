package com.novarion.app.nv;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import java.util.HashMap;

/**
 * NovarioN 1.22 (vc22) tasks 6 + 7 — renderer for "Lirik cepat" (vinyl main view) and the inline lyric line of the
 * Audio / Video player views, animated with the shared "Animasi lirik cepat" (Nv151Ly.quickAnim()).
 *
 * The per-animation drawing is a copy of Nv149DiLy.line (itself a copy of Nv122LvR.line: same timings, same word timing
 * Nv122K), parametrised by: alignment (left / right / centre), max lines (3 for the vinyl area, 1 for the inline line),
 * base/min font size, colour, shadow, and a width that may depend on the block height (the vinyl area follows the arc:
 * the higher the text block reaches, the narrower it gets). Not a View: the caller passes a Canvas + box.
 * Nothing to show (no timed lyrics, before the first line, "♪" gaps, after a line's end) = draws nothing (the caller's
 * slot keeps its size, so no layout jump).
 */
final class Nv151LyR {
    static final String TAG = "Nv151LyR";

    /** Width (px) available for a text block of the given height (px). */
    interface Width { int at(float blockH); }

    final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final float spPx, dpPx;
    final Layout.Alignment align;
    final int maxLines;
    final float baseSp, minSp;
    final boolean bottom;       // vertical: true = block sits on the box bottom, false = centred in the box
    Typeface face = Typeface.DEFAULT;
    int color = 0xF2FFFFFF;
    boolean shadow = true;
    int anim = Nv149DiPure.A_FADE;
    /** 250: Nv151LyPure.motionFactor — 1 Penuh, 0.35 Dikurangi, 0 Mati/Efficient (still). */
    float motion = 1f;

    static final class Fit { float px; int w; Nv121Lrc.Line ln; }
    final HashMap<Integer, Fit> fits = new HashMap<Integer, Fit>();
    Object fitL; int fitKey = 0;
    // 250-F: romanized copy of the line being sung (toggle on + non-Latin text)
    Nv121Lrc.Line romSrc, romLine;
    boolean romOn;

    Nv151LyR(float density, float scaledDensity, Layout.Alignment align, int maxLines, float baseSp, float minSp, boolean bottom) {
        this.dpPx = density; this.spPx = scaledDensity;
        this.align = align; this.maxLines = maxLines; this.baseSp = baseSp; this.minSp = minSp; this.bottom = bottom;
        fp.setStyle(Paint.Style.FILL);
    }

    float dp(float v) { return v * dpPx; }
    float sp(float v) { return v * spPx; }

    StaticLayout lay(CharSequence s, TextPaint p, int w) {
        return new StaticLayout(s, p, Math.max(10, w), align, Nv149DiPure.SPACING, 0f, false);
    }

    // 258 (Nova 1.34 ⋮/Back macet): the sung line's StaticLayout was rebuilt
    // 2-3x per frame (height probe in draw(), full layout in line(), dim
    // layout for Karaoke) on the main thread, every vsync, in Kartu/Piringan/
    // Clasic. Cache per (text, width, text size, anim): the layout draws
    // with the same paint object, so per-frame colour/alpha/shadow updates
    // still apply exactly as before. Spannable variants (Ketik/Besar) keep
    // the uncached path — their spans change per frame.
    String cacheRaw; int cacheW = -1; float cachePx = -1f; int cacheAnim = -1;
    StaticLayout cacheFull;
    final TextPaint dimPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    String dimRaw; int dimW = -1; float dimPx = -1f;
    StaticLayout cacheDim;

    StaticLayout layFull(String raw, int bw) {
        float px = tp.getTextSize();
        if (cacheFull != null && bw == cacheW && px == cachePx && anim == cacheAnim
                && raw.equals(cacheRaw)) return cacheFull;
        cacheRaw = raw; cacheW = bw; cachePx = px; cacheAnim = anim;
        cacheFull = lay(raw, tp, bw);
        return cacheFull;
    }

    StaticLayout layDim(String raw, int bw) {
        float px = tp.getTextSize();
        if (cacheDim == null || bw != dimW || px != dimPx || !raw.equals(dimRaw)) {
            dimRaw = raw; dimW = bw; dimPx = px;
            dimPaint.setTypeface(tp.getTypeface());
            dimPaint.setTextSize(px);
            cacheDim = lay(raw, dimPaint, bw);
        }
        return cacheDim;
    }

    Typeface boldFace, boldFor;   // 258: was Typeface.create per frame (Besar)

    void setFont(float px) {
        if (anim == Nv149DiPure.A_BIG) {
            if (boldFace == null || boldFor != face) { boldFor = face; boldFace = Typeface.create(face, Typeface.BOLD); }
            tp.setTypeface(boldFace);
        } else tp.setTypeface(face);
        tp.setTextSize(px);
    }

    static String upper(String s) {
        String u = s.toUpperCase(java.util.Locale.ROOT);
        return u.length() == s.length() ? u : s;
    }

    float inset() { return anim == Nv149DiPure.A_BOX ? sp(baseSp) * 0.32f : 0f; }

    /** Width for a layout of text at px: iterates the height-dependent width until it stops shrinking (max 4 rounds). */
    int widthFor(String text, float px, Width wf, int fixedW) {
        if (wf == null) return fixedW;
        setFont(px);
        int w = wf.at(0);
        for (int k = 0; k < 4; k++) {
            int bw = Math.max(10, Math.round(w - 2 * inset() - dp(2)));
            StaticLayout sl = lay(text, tp, bw);
            int w2 = wf.at(sl.getHeight() + 2 * inset());
            if (w2 >= w) break;
            w = w2;
        }
        return w;
    }

    Fit fitFor(Nv121Lrc.Lyrics L, int i, Nv121Lrc.Line ln, Width wf, int fixedW, final int room) {
        // 250-F: text hash in the key so toggling romanization refits the line
        int key = (anim * 31 + fixedW) * 31 + room + (wf == null ? 0 : wf.at(0) * 7) + face.hashCode() + color * 3
                + (ln.text == null ? 0 : ln.text.hashCode());
        if (fitL != L || fitKey != key) { fits.clear(); fitL = L; fitKey = key; }
        Fit f = fits.get(i);
        if (f != null) return f;
        f = new Fit();
        final boolean big = anim == Nv149DiPure.A_BIG;
        final float k = big ? Nv149DiPure.BIG_SCALE : 1f;
        String tx = ln.text == null ? "" : ln.text;
        final String shown = big ? upper(tx) : tx;
        float chosen = minSp; int chosenW = fixedW; boolean ok = false;
        for (float s = baseSp; s >= minSp - 0.001f; s -= Nv149DiPure.LY_STEP_SP) {
            int w = widthFor(shown, sp(s) * k, wf, fixedW);
            setFont(sp(s) * k);
            int bw = Math.max(10, Math.round(w - 2 * inset() - dp(2)));
            StaticLayout sl = lay(shown, tp, bw);
            chosen = s; chosenW = w;
            if (sl.getLineCount() <= maxLines && sl.getHeight() <= room + 1) { ok = true; break; }
        }
        f.px = sp(chosen) * k;
        f.w = chosenW;
        f.ln = ln;
        if (!ok) f.ln = cut(ln, f.px, Math.max(10, Math.round(chosenW - 2 * inset() - dp(2))), room);
        fits.put(i, f);
        return f;
    }

    /** Copy of the line cut to what fits maxLines at px, with "…"; word timing kept (char ranges clamped). */
    Nv121Lrc.Line cut(Nv121Lrc.Line ln, float px, int w, int room) {
        try {
            String tx = ln.text;
            boolean big = anim == Nv149DiPure.A_BIG;
            setFont(px);
            StaticLayout sl = lay(big ? upper(tx) : tx, tp, w);
            int end = sl.getLineEnd(Math.min(sl.getLineCount(), maxLines) - 1);
            Nv122K.prep(ln);
            for (int guard = 0; guard < 40 && end > 1; guard++) {
                int c = Nv149DiPure.cutAt(tx, end - 1);
                String t2 = tx.substring(0, c).replaceAll("\\s+$", "") + "\u2026";
                StaticLayout s2 = lay(big ? upper(t2) : t2, tp, w);
                if (s2.getLineCount() <= maxLines && s2.getHeight() <= room + 1) {
                    Nv121Lrc.Line r = new Nv121Lrc.Line();
                    r.t = ln.t; r.end = ln.end; r.text = t2;
                    int n = t2.length() - 1;
                    r.ks = ln.ks; r.ke = ln.ke;
                    r.kc0 = Nv149DiPure.clampIdx(ln.kc0, n); r.kc1 = Nv149DiPure.clampIdx(ln.kc1, n);
                    return r;
                }
                end = c - 1;
            }
        } catch (Throwable t) { Log.w(TAG, "cut", t); }
        return ln;
    }

    /**
     * 250-F: the quick/mini main line follows the romanization toggle. Before,
     * this renderer always drew the plain parsed line, so a Darija+French line
     * stayed in Arabic script in Kartu/Piringan/Clasic even with romanization
     * on (only the panel rows knew about it). Returns a cached romanized copy
     * (word timing re-estimated on the romanized words), or the line itself.
     */
    Nv121Lrc.Line displayLine(Nv121Lrc.Line ln) {
        try {
            boolean on = Nv250Rom.on();
            if (!on || ln == null || !Nv250RomPure.hasNonLatin(ln.text)) {
                romSrc = null; romLine = null; romOn = on;
                return ln;
            }
            if (romSrc == ln && romOn && romLine != null) return romLine;
            Nv121Lrc.Line r = new Nv121Lrc.Line();
            r.t = ln.t; r.end = ln.end;
            r.text = Nv250Rom.romanize(ln.text);
            romSrc = ln; romLine = r; romOn = true;
            return r;
        } catch (Throwable t) { return ln; }
    }

    /**
     * Draws the line being sung at tMs (lyrics time, offset already applied) inside [l, t, r, b].
     * wf = null -> fixed width (r - l). Returns true when a line is on screen.
     */
    boolean draw(Canvas c, float l, float t, float r, float b, Nv121Lrc.Lyrics L, long tMs, Width wf) {
        if (L == null || L.empty() || r - l < 10) return false;
        try {
            int i = L.at(tMs);
            if (i < 0) return false;
            Nv121Lrc.Line ln = displayLine(L.lines.get(i));   // 250-F romanization toggle
            if (tMs >= ln.end || Nv149DiPure.blank(ln.text)) return false;
            int room = Math.max(1, Math.round(b - t));
            int fixedW = Math.round(r - l);
            Fit f = fitFor(L, i, ln, wf, fixedW, room);
            setFont(f.px);
            int bw = Math.max(10, Math.round(f.w - 2 * inset() - dp(2)));
            String raw = anim == Nv149DiPure.A_BIG ? upper(f.ln.text) : f.ln.text;
            float h = layFull(raw, bw).getHeight();   // 258 cached
            float x;
            if (align == Layout.Alignment.ALIGN_OPPOSITE) x = r - inset() - dp(1) - bw;
            else if (align == Layout.Alignment.ALIGN_CENTER) x = (l + r) / 2f - bw / 2f;
            else x = l + inset() + dp(1);
            float y = bottom ? b - inset() - h : t + (b - t - h) / 2f;
            int sv = c.save();
            line(c, x, y, bw, f.ln, tMs, f.px);
            c.restoreToCount(sv);
            return true;
        } catch (Throwable e) { Log.w(TAG, "draw", e); return false; }
    }

    /** ms until the next line starts (for frame pacing), -1 = none. */
    static long toNext(Nv121Lrc.Lyrics L, long tMs) {
        try {
            if (L == null || L.empty()) return -1;
            int i = L.at(tMs);
            if (i + 1 < L.lines.size()) return L.lines.get(i + 1).t - tMs;
        } catch (Throwable ignored) {}
        return -1;
    }

    void shade(TextPaint p, float a) {
        if (!shadow) { p.clearShadowLayer(); return; }
        p.setShadowLayer(dp(2.5f), 0, dp(0.5f), Nv120.alpha(0xFF000000, Math.round(0x99 * a)));
    }

    int dimOf(int col) { return Nv120.alpha(Nv120.mix(col, 0xFF808080, 0.35f), 120); }

    float pivotX(int bw) {
        if (align == Layout.Alignment.ALIGN_OPPOSITE) return bw;
        if (align == Layout.Alignment.ALIGN_CENTER) return bw / 2f;
        return 0f;
    }

    /** Copy of Nv149DiLy.line (= Nv122LvR.line timings) with alignment-aware scale pivot and caller colour/shadow. */
    void line(Canvas c, float left, float top, int bw, Nv121Lrc.Line ln, long tMs, float size) {
        long dt = tMs - ln.t;
        float in = Nv122LvR.ease(dt / 380f);
        float out = ln.end > Long.MAX_VALUE / 8 ? 1f : Nv122LvR.clamp((ln.end - tMs) / 260f);
        float alpha = 1f, scale = 1f, dy = 0f;
        String raw = anim == Nv149DiPure.A_BIG ? upper(ln.text) : ln.text;
        CharSequence text = raw;
        int n = raw.length();
        float sung = -1; int cursor = -1;
        switch (anim) {
            case Nv149DiPure.A_TYPE: {
                float p = Nv122K.pos(ln, tMs);
                int k = (int) Math.min(n, Math.ceil(p));
                SpannableString sp = new SpannableString(raw);
                if (k < n) sp.setSpan(new Nv122K.Hide(), k, n, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                text = sp; cursor = k; alpha = out; break;
            }
            case Nv149DiPure.A_POP: {
                float x = Nv122LvR.clamp(dt / 320f);
                scale = x < 0.7f ? 0.6f + 0.5f * (x / 0.7f) : 1.1f - 0.1f * ((x - 0.7f) / 0.3f);
                alpha = Math.min(Nv122LvR.clamp(dt / 160f), out); break;
            }
            case Nv149DiPure.A_SLIDE: alpha = Math.min(in, out); dy = (1 - in) * size * 0.6f - (1 - out) * size * 0.4f; break;
            case Nv149DiPure.A_KARAOKE: alpha = Math.min(in, out); sung = Nv122K.pos(ln, tMs); break;
            case Nv149DiPure.A_BIG: {
                int w = Nv122K.word(ln, tMs);
                SpannableString sp = new SpannableString(raw);
                int visN = w < 0 ? 0 : Math.min(n, ln.kc1[w]);
                if (w >= 0) {
                    float fa = Nv122LvR.clamp((tMs - ln.ks[w]) / 140f);
                    int a0 = Math.min(n, ln.kc0[w]);
                    if (fa < 1f && a0 < visN) sp.setSpan(new ForegroundColorSpan(Nv120.alpha(color, Math.round(255 * fa))), a0, visN, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                if (visN < n) sp.setSpan(new Nv122K.Hide(), visN, n, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                text = sp;
                float x = Nv122LvR.clamp(dt / 260f);
                scale = 0.92f + 0.08f * Nv122LvR.ease(x);
                alpha = out; break;
            }
            case Nv149DiPure.A_BOX: {
                float x = Nv122LvR.clamp(dt / 260f);
                scale = 0.88f + 0.12f * Nv122LvR.ease(x);
                alpha = Math.min(Nv122LvR.clamp(dt / 200f), out); break;
            }
            default: alpha = Math.min(in, out);
        }
        // 250: Animasi Dikurangi calms movement/scale (word-timing reveal of
        // Karaoke/Ketik/Besar and the gentle Pudar fade stay); Mati/Efficient
        // shows the whole line still at once, keeping only its style.
        if (motion <= 0f) {
            alpha = 1f; scale = 1f; dy = 0f; cursor = -1;
            if (anim == Nv149DiPure.A_TYPE || anim == Nv149DiPure.A_BIG) text = raw;
            if (anim == Nv149DiPure.A_KARAOKE) sung = n;
        } else if (motion < 1f) {
            scale = 1f + (scale - 1f) * motion;
            dy *= motion;
        }
        StaticLayout full = layFull(raw, bw);   // 258 cached
        if (alpha <= 0.01f) return;
        int sv = c.save();
        c.translate(left, top + dy);
        if (scale != 1f) c.scale(scale, scale, pivotX(bw), full.getHeight() / 2f);
        if (anim == Nv149DiPure.A_KARAOKE) {
            // 258: cached dim paint+layout (was new TextPaint + StaticLayout
            // every frame); colour/alpha/shadow refreshed per frame as before
            int dim = dimOf(color);
            dimPaint.setColor(dim); dimPaint.setAlpha(Math.round(Color.alpha(dim) * alpha));
            if (shadow) dimPaint.setShadowLayer(dp(1.5f), 0, dp(0.5f), Nv120.alpha(0xFF000000, Math.round(120 * alpha)));
            else dimPaint.clearShadowLayer();
            StaticLayout dimL = layDim(raw, bw);
            tp.setColor(color); tp.setAlpha(Math.round(Color.alpha(color) * alpha));
            shade(tp, alpha);
            Nv122K.sweep(c, dimL, full, sung);
        } else if (anim == Nv149DiPure.A_BOX) {
            Paint bx = new Paint(Paint.ANTI_ALIAS_FLAG);
            int boxCol = color | 0xFF000000;
            bx.setColor(Nv120.alpha(boxCol, Math.round(235 * alpha)));
            Nv122K.boxes(c, full, bx, tp.getTextSize() * 0.32f, tp.getTextSize() * 0.12f, tp.getTextSize() * 0.22f);
            tp.setColor(Nv120.on(boxCol)); tp.setAlpha(Math.round(255 * alpha));
            tp.clearShadowLayer();
            full.draw(c);
        } else {
            tp.setColor(color);
            tp.setAlpha(Math.round(Color.alpha(color) * alpha));
            shade(tp, alpha);
            StaticLayout sl = text == (CharSequence) raw ? full : lay(text, tp, bw);
            sl.draw(c);
            if (cursor >= 0 && (cursor < n || (tMs / 450) % 2 == 0)) {
                int li = sl.getLineForOffset(Math.min(cursor, n));
                float x = sl.getPrimaryHorizontal(Math.min(cursor, n));
                fp.setColor(Nv120.alpha(color | 0xFF000000, Math.round(255 * alpha)));
                c.drawRect(x + size * 0.06f, sl.getLineTop(li) + tp.getTextSize() * 0.12f, x + size * 0.15f, sl.getLineBottom(li) - tp.getTextSize() * 0.12f, fp);
            }
        }
        c.restoreToCount(sv);
        tp.clearShadowLayer(); tp.setAlpha(255);
    }
}
