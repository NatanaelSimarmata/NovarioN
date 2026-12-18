package com.novarion.app.nv;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.Layout;
import android.text.StaticLayout;

/**
 * NovarioN 1.22b task 1: word-by-word timing for the lyric animations (Karaoke, Besar, Ketik).
 * Real word timing when the lyric source has it (the app's "<word:start:end|…>" rows or enhanced LRC "<mm:ss.xx>"),
 * otherwise an estimate inside the line's time, weighted by word length (singing pace ~95 ms per letter, never past the line).
 * Times are song times in ms; the caller already maps the video time to song time (moment start + offset).
 */
final class Nv122K {
    private Nv122K() {}

    /** Hidden (not yet sung / typed) text: no colour and no shadow, so the layout stays stable. */
    static final class Hide extends android.text.style.CharacterStyle {
        @Override public void updateDrawState(android.text.TextPaint p) { p.setColor(0); p.clearShadowLayer(); }
    }

    /** Fills ln.ks / ln.ke (word start / end ms) and ln.kc0 / ln.kc1 (word char range in ln.text). Cached on the line. */
    static void prep(Nv121Lrc.Line ln) {
        if (ln.kc0 != null) return;
        String tx = ln.text == null ? "" : ln.text;
        int n;
        long[] s, e; int[] c0, c1;
        if (ln.words != null && ln.wt != null && ln.words.length == ln.wt.length && ln.words.length > 0) {
            n = ln.words.length;
            s = new long[n]; e = new long[n]; c0 = new int[n]; c1 = new int[n];
            int cur = 0;
            for (int i = 0; i < n; i++) {
                String w = ln.words[i] == null ? "" : ln.words[i].trim();
                int at = w.length() == 0 ? -1 : tx.indexOf(w, cur);
                if (at < 0) at = Math.min(cur, tx.length());
                c0[i] = at; c1[i] = Math.min(tx.length(), at + w.length());
                cur = c1[i];
                s[i] = ln.wt[i];
                e[i] = ln.we != null && i < ln.we.length ? Math.max(ln.wt[i], ln.we[i]) : (i + 1 < n ? ln.wt[i + 1] : Math.min(ln.end, ln.wt[i] + 1200));
                if (e[i] <= s[i]) e[i] = s[i] + 1;
            }
            if (n > 0) c1[n - 1] = Math.max(c1[n - 1], tx.replaceAll("\\s+$", "").length());
        } else {
            // estimate: split on spaces, weight = letters + 1
            java.util.List<int[]> ws = new java.util.ArrayList<int[]>();
            int i = 0, L = tx.length();
            while (i < L) {
                while (i < L && Character.isWhitespace(tx.charAt(i))) i++;
                int b = i;
                while (i < L && !Character.isWhitespace(tx.charAt(i))) i++;
                if (i > b) ws.add(new int[]{b, i});
            }
            n = ws.size();
            s = new long[n]; e = new long[n]; c0 = new int[n]; c1 = new int[n];
            long tot = 0; int letters = 0;
            for (int[] w : ws) { tot += (w[1] - w[0]) + 1; letters += w[1] - w[0]; }
            long dur = ln.end > Long.MAX_VALUE / 8 ? letters * 95L + 400 : Math.max(300, ln.end - ln.t);
            long sing = Math.min((long) (dur * 0.92f), letters * 95L + 350);
            sing = Math.max(Math.min(dur, 500), sing);
            long acc = 0;
            for (int k = 0; k < n; k++) {
                int[] w = ws.get(k);
                long wgt = (w[1] - w[0]) + 1;
                c0[k] = w[0]; c1[k] = w[1];
                s[k] = ln.t + sing * acc / Math.max(1, tot);
                acc += wgt;
                e[k] = ln.t + sing * acc / Math.max(1, tot);
            }
        }
        ln.ks = s; ln.ke = e; ln.kc1 = c1; ln.kc0 = c0;
    }

    /** Sung position in characters (fractional) at song time t. */
    static float pos(Nv121Lrc.Line ln, long t) {
        prep(ln);
        int n = ln.ks.length;
        if (n == 0) return t >= ln.t ? (ln.text == null ? 0 : ln.text.length()) : 0;
        if (t < ln.ks[0]) return ln.kc0[0];
        for (int i = 0; i < n; i++) {
            if (t < ln.ks[i]) return ln.kc1[i - 1];        // gap between words
            if (t < ln.ke[i]) {
                float f = (t - ln.ks[i]) / (float) Math.max(1, ln.ke[i] - ln.ks[i]);
                return ln.kc0[i] + (ln.kc1[i] - ln.kc0[i]) * f;
            }
        }
        return ln.text == null ? 0 : ln.text.length();
    }

    /** Index of the last word that has started at t (-1 before the first word). */
    static int word(Nv121Lrc.Line ln, long t) {
        prep(ln);
        int k = -1;
        for (int i = 0; i < ln.ks.length; i++) if (ln.ks[i] <= t) k = i; else break;
        return k;
    }

    /**
     * Karaoke: draws `dim` fully, then `lit` clipped to the sung part, sweeping smoothly through each word
     * (wrapped lines handled; left-to-right text).
     */
    static void sweep(Canvas c, StaticLayout dim, StaticLayout lit, float p) {
        dim.draw(c);
        if (p <= 0) return;
        RectF r = new RectF();
        for (int l = 0; l < lit.getLineCount(); l++) {
            int a = lit.getLineStart(l), b = lit.getLineEnd(l);
            float top = lit.getLineTop(l), bot = lit.getLineBottom(l);
            float left = lit.getLineLeft(l), right = lit.getLineRight(l);
            float x;
            if (p >= b) x = right + 4;
            else if (p <= a) break;
            else {
                int k = (int) Math.floor(p);
                float f = p - k;
                float x0 = lit.getPrimaryHorizontal(Math.min(k, b));
                float x1 = k + 1 <= b ? lit.getPrimaryHorizontal(Math.min(k + 1, b)) : right;
                if (k + 1 >= b) x1 = right;
                x = x0 + (x1 - x0) * f;
            }
            int sv = c.save();
            r.set(left - 40, top - 20, x, bot + 20);
            c.clipRect(r);
            lit.draw(c);
            c.restoreToCount(sv);
            if (p < b) break;
        }
    }

    /** Rounded box behind each visual line of a layout (the "Kotak" animation). */
    static void boxes(Canvas c, Layout l, Paint p, float padX, float padY, float rad) {
        RectF r = new RectF();
        for (int i = 0; i < l.getLineCount(); i++) {
            float left = l.getLineLeft(i), right = l.getLineRight(i);
            if (right - left < 1) continue;
            r.set(left - padX, l.getLineTop(i) - padY * 0.4f, right + padX, l.getLineBottom(i) + padY * 0.4f);
            c.drawRoundRect(r, rad, rad, p);
        }
    }
}
