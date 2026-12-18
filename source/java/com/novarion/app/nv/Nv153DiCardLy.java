package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import java.util.HashMap;

/**
 * NovarioN 1.23 r2 task 21 (worker dic) — the lyric line of the Dynamic Island expanded card, now with its own
 * settings (Nv153DiCard): card animation (8, default = follows ly147_anim as before), Lirik / Terjemahan / Keduanya,
 * translation language and lyric colour.
 *
 * A copy of Nv149DiLy (1.12 vc49: fixed slot, font fits 2 lines, never scrolls, same 8 animations as Nv122LvR,
 * smooth song clock) with the same API (setFace / setOn / setTimed / setStatic), plus:
 *  - Terjemahan: the translated line is drawn instead of the original (same start/end times, word timing estimated
 *    by Nv122K); while the translation is loading / unavailable the original line stays (never an empty card).
 *  - Keduanya: smaller text (12 -> 9.5 sp), original on top (max 2 lines, chosen animation) + translation below it
 *    (max 2 lines, 0.86x, softer, fades with the line). The fixed slot is taller in this mode, so the card grows
 *    once when the mode is chosen and never jumps per line. "3 baris" in Keduanya moves like "Geser" (only one pair fits).
 *  - Lyric colour from 'Warna lirik' (dimmed copies for karaoke / next-line follow it).
 *
 * Wiring without editing worker di's files: Nv153DiHook.Lyr.style (called by Nv137DiView for its card line Nv149DiLy,
 * live overlay and settings preview) puts this view right after the Nv149DiLy in the same parent and hides the
 * original (GONE). The original still receives setTimed / setStatic / setFace / setOn from the island; this view
 * mirrors those fields every frame (pull()), so the island code is unchanged. If the hook never runs, the old line
 * stays exactly as in 1.23.
 */
final class Nv153DiCardLy extends View {
    static final String TAG = "Nv153DiCardLy";

    final boolean preview;
    final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
    Typeface face = Typeface.DEFAULT;
    int color = 0xF2FFFFFF;
    boolean on = true;               // animation gate from the card (false while the island is hidden)

    Nv121Lrc.Lyrics L;               // timed lyrics of the current song or null
    String id;
    long base, baseAt, dur;
    boolean playing;
    int anim = Nv149DiPure.A_FADE;   // effective animation (Keduanya: 3 baris -> Geser)
    long animReadAt;
    int mode = Nv153DiCardPure.M_LYR;
    String lang = "id";
    String[] trArr;                  // per-line translations (index = L.lines) or null
    Nv121Lrc.Lyrics T, tFor;         // L with translated texts (Terjemahan), built from trArr
    String[] tArrFor;
    float mainRoom, subRoom;         // Keduanya: room (px) of the original / translation part

    // fit cache: line index -> (size, maybe cut copy of the line); cleared on lyrics / width / anim / font change
    final HashMap<Integer, Fit> fits = new HashMap<Integer, Fit>();
    int fitW = -1, fitAnim = -1;
    Typeface fitFace;

    static final class Fit { float px; Nv121Lrc.Line ln; }

    final Nv149DiLy src;             // mirrored original (null = driven directly through the API below)
    long srcBase = -1, srcBaseAt = -1; Typeface srcFace; Nv121Lrc.Lyrics srcL; String srcId;

    Nv153DiCardLy(Context c, boolean preview) { this(c, preview, null); }

    Nv153DiCardLy(Context c, boolean preview, Nv149DiLy src) {
        super(c);
        this.preview = preview;
        this.src = src;
        fp.setStyle(Paint.Style.FILL);
        readAnim(true);
    }

    float dp(float v) { return v * getResources().getDisplayMetrics().density; }
    float sp(float v) { return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics()); }
    float pad() { return dp(3); }

    // ------------------------------------------------------------------ API used by Nv137DiView
    void setFace(Typeface tf) {
        if (tf == null) tf = Typeface.DEFAULT;
        if (tf == face) return;
        face = tf;
        fits.clear();
        requestLayout();
        invalidate();
    }

    void setOn(boolean v) { if (on != v) { on = v; if (v) invalidate(); } }

    /** Timed lyrics of the playing song (null = none) + reported position; called from the island tick (~4×/s). */
    void setTimed(String songId, Nv121Lrc.Lyrics lyr, long pos, boolean play, long duration) {
        long now = SystemClock.uptimeMillis();
        boolean idCh = songId == null ? id != null : !songId.equals(id);
        if (lyr != L || idCh) { L = lyr; fits.clear(); }
        id = songId;
        dur = duration;
        long pred = Nv149DiPure.posAt(base, baseAt, now, playing, dur);
        if (Nv149DiPure.resync(pred, pos, play != playing, idCh)) { base = pos; baseAt = now; }
        else if (play) { base = pred; baseAt = now; }
        playing = play;
        readAnim(false);
        invalidate();
    }

    /** Untimed text (settings preview demo line, or a caller without timing): shown as a looping 5 s demo line. */
    void setStatic(String text) {
        if (text == null || Nv149DiPure.blank(text)) { L = null; id = null; fits.clear(); invalidate(); return; }
        Nv121Lrc.Lyrics d = new Nv121Lrc.Lyrics();
        Nv121Lrc.Line ln = new Nv121Lrc.Line();
        ln.text = text.replaceAll("\\s+", " ").trim(); ln.t = 300; ln.end = 4600;
        d.lines.add(ln); d.synced = true;
        L = d; id = "~static"; fits.clear();
        base = 0; baseAt = SystemClock.uptimeMillis(); dur = 0; playing = true;
        invalidate();
    }

    void readAnim(boolean force) {
        long now = SystemClock.uptimeMillis();
        if (!force && now - animReadAt < 400) return;
        animReadAt = now;
        int a = Nv149DiPure.A_FADE, m = Nv153DiCardPure.M_LYR, col = Nv153DiCardPure.DEFAULT_COLOR;
        String lg = lang;
        try { a = Nv153DiCard.anim(); m = Nv153DiCard.mode(); col = Nv153DiCard.color(); lg = Nv153DiCard.lang(); } catch (Throwable ignored) {}
        if (m == Nv153DiCardPure.M_BOTH && a == Nv149DiPure.A_SCROLL) a = Nv149DiPure.A_SLIDE;
        if (m != mode) { mode = m; fits.clear(); requestLayout(); }
        if (a != anim) { anim = a; fits.clear(); }
        if (col != color) color = col;
        if (lg != null && !lg.equals(lang)) { lang = lg; trArr = null; T = null; fits.clear(); }
    }

    /** Translations for the current lyrics (asks Nv153DiCard; cheap after the first call). */
    void readTr() {
        if (mode == Nv153DiCardPure.M_LYR || L == null) { trArr = null; return; }
        String[] arr = Nv153DiCard.lines(id, L, lang);
        if (arr != trArr) { trArr = arr; fits.clear(); }
        if (mode == Nv153DiCardPure.M_TR && trArr != null && (tFor != L || tArrFor != trArr)) {
            Nv121Lrc.Lyrics d = new Nv121Lrc.Lyrics();
            for (int i = 0; i < L.lines.size(); i++) {
                Nv121Lrc.Line o = L.lines.get(i), n = new Nv121Lrc.Line();
                n.t = o.t; n.end = o.end;
                String tx = i < trArr.length ? trArr[i] : null;
                if (tx == null) { n.text = o.text; n.wt = o.wt; n.words = o.words; n.we = o.we; }   // keep the original line
                else n.text = tx;
                d.lines.add(n);
            }
            d.synced = L.synced; d.word = false; d.estimated = L.estimated; d.source = L.source;
            T = d; tFor = L; tArrFor = trArr;
        }
    }

    /** Copies the island's state from the hidden original line (fields set by its setTimed / setStatic / setFace / setOn). */
    void pull() {
        Nv149DiLy o = src;
        if (o == null) return;
        if (o.face != srcFace) { srcFace = o.face; setFace(o.face); }
        on = o.on;
        boolean ch = o.L != srcL || (o.id == null ? srcId != null : !o.id.equals(srcId));
        if (ch) { srcL = o.L; srcId = o.id; L = o.L; id = o.id; fits.clear(); trArr = null; T = null; }
        if (ch || o.base != srcBase || o.baseAt != srcBaseAt) { srcBase = o.base; srcBaseAt = o.baseAt; base = o.base; baseAt = o.baseAt; }
        dur = o.dur; playing = o.playing;
        readAnim(false);
    }

    long pos() {
        long now = SystemClock.uptimeMillis();
        if ("~static".equals(id)) return (now - baseAt) % 5200L;
        return Nv149DiPure.posAt(base, baseAt, now, playing, dur);
    }

    // ------------------------------------------------------------------ measure: fixed 2-line slot
    @Override protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws);
        tp.setTypeface(face);
        tp.setTextSize(sp(Nv149DiPure.LY_BASE_SP));
        int h;
        if (mode == Nv153DiCardPure.M_BOTH) {
            tp.setTextSize(sp(Nv153DiCardPure.BOTH_BASE_SP));
            mainRoom = lay("Ag\nAg", tp, Math.max(10, w)).getHeight();
            tp.setTextSize(sp(Nv153DiCardPure.BOTH_BASE_SP * Nv153DiCardPure.BOTH_SUB_K));
            subRoom = lay("Ag\nAg", tp, Math.max(10, w)).getHeight();
            h = Nv153DiCardPure.bothSlotPx(mainRoom, subRoom, gap(), pad());
        } else {
            StaticLayout two = lay("Ag\nAg", tp, Math.max(10, w));
            h = Nv149DiPure.slotPx(two.getHeight(), pad());
        }
        setMeasuredDimension(resolveSize(w, ws), h);
    }

    StaticLayout lay(CharSequence s, TextPaint p, int w) {
        return new StaticLayout(s, p, Math.max(10, w), Layout.Alignment.ALIGN_NORMAL, Nv149DiPure.SPACING, 0f, false);
    }

    int room() { return Math.max(1, Math.round(getHeight() - 2 * pad())); }

    float gap() { return dp(2); }

    float inset() { return anim == Nv149DiPure.A_BOX ? sp(Nv149DiPure.LY_BASE_SP) * 0.32f : 0f; }

    int bw() { return Math.max(10, Math.round(getWidth() - 2 * inset() - dp(2))); }

    void setFont(float px) {
        tp.setTypeface(anim == Nv149DiPure.A_BIG ? Typeface.create(face, Typeface.BOLD) : face);
        tp.setTextSize(px);
    }

    static String upper(String s) {
        String u = s.toUpperCase(java.util.Locale.ROOT);
        return u.length() == s.length() ? u : s;
    }

    /** Size (and a cut copy if needed) at which line i fits 2 lines inside the slot. Cached per line. */
    Fit fitFor(int i, Nv121Lrc.Line ln) {
        if (mode == Nv153DiCardPure.M_BOTH)
            return fitFor(200000 + i, ln, Nv153DiCardPure.BOTH_BASE_SP, Nv153DiCardPure.BOTH_MIN_SP, Math.round(mainRoom), anim == Nv149DiPure.A_BIG);
        return fitFor((mode == Nv153DiCardPure.M_TR && trArr != null ? 100000 : 0) + i, ln, Nv149DiPure.LY_BASE_SP, Nv149DiPure.LY_MIN_SP, room(), anim == Nv149DiPure.A_BIG);
    }

    Fit fitFor(int key, Nv121Lrc.Line ln, float base, float min, final int room, final boolean big) {
        int w = bw();
        if (w != fitW || anim != fitAnim || face != fitFace) { fits.clear(); fitW = w; fitAnim = anim; fitFace = face; }
        Fit f = fits.get(key);
        if (f != null) return f;
        f = new Fit();
        final float k = big ? Nv149DiPure.BIG_SCALE : 1f;
        Nv149DiPure.Fits m = new Nv149DiPure.Fits() { public boolean ok(String text, float s, int ww) {
            if (big) setFont(sp(s) * k); else { tp.setTypeface(face); tp.setTextSize(sp(s) * k); }
            StaticLayout sl = lay(big ? upper(text) : text, tp, ww);
            return sl.getLineCount() <= Nv149DiPure.MAX_LINES && sl.getHeight() <= room + 1;
        } };
        String tx = ln.text == null ? "" : ln.text;
        float s = Nv149DiPure.fit(m, tx, w, base, min, Nv149DiPure.LY_STEP_SP);
        f.px = sp(s) * k;
        f.ln = ln;
        if (!m.ok(tx, s, w)) f.ln = cut(ln, s, k, w, room, big);
        fits.put(key, f);
        return f;
    }

    /** Copy of the line cut to what fits 2 lines at size s, with "…"; word timing kept (char ranges clamped). */
    Nv121Lrc.Line cut(Nv121Lrc.Line ln, float s, float k, int w, int room, boolean big) {
        try {
            String tx = ln.text;
            setFont(sp(s) * k);
            if (!big) tp.setTypeface(face);
            StaticLayout sl = lay(big ? upper(tx) : tx, tp, w);
            int end = sl.getLineEnd(Math.min(sl.getLineCount(), Nv149DiPure.MAX_LINES) - 1);
            Nv122K.prep(ln);
            for (int guard = 0; guard < 40 && end > 1; guard++) {
                int c = Nv149DiPure.cutAt(tx, end - 1);
                String t2 = tx.substring(0, c).replaceAll("\\s+$", "") + "\u2026";
                StaticLayout s2 = lay(big ? upper(t2) : t2, tp, w);
                if (s2.getLineCount() <= Nv149DiPure.MAX_LINES && s2.getHeight() <= room + 1) {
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

    // ------------------------------------------------------------------ draw
    @Override protected void onDraw(Canvas c) {
        pull();
        if (preview || "~static".equals(id)) readAnim(false);
        try { readTr(); } catch (Throwable e) { trArr = null; }
        Nv121Lrc.Lyrics lyr = mode == Nv153DiCardPure.M_TR && T != null && tFor == L ? T : L;
        long t = pos();
        long next = -1;
        boolean vis = false;
        if (lyr != null && !lyr.empty() && getWidth() > 0) {
            try {
                int i = lyr.at(t);
                if (i + 1 < lyr.lines.size()) next = lyr.lines.get(i + 1).t - t;
                c.save();
                c.clipRect(0, 0, getWidth(), getHeight());
                if (anim == Nv149DiPure.A_SCROLL) vis = scroll2(c, lyr, i, t);
                else if (i >= 0) {
                    Nv121Lrc.Line ln = lyr.lines.get(i);
                    if (t < ln.end && !Nv149DiPure.blank(ln.text)) {
                        Fit f = fitFor(i, ln);
                        setFont(f.px);
                        line(c, inset(), pad(), bw(), f.ln, t, f.px);
                        if (mode == Nv153DiCardPure.M_BOTH) sub(c, i, ln, f, t);
                        vis = true;
                    }
                }
                c.restore();
            } catch (Throwable e) { Log.w(TAG, "draw", e); }
        }
        long d = Nv149DiPure.frameDelay(playing || "~static".equals(id), vis, next);
        if (d <= 0 && src != null) d = 250;   // mirrored: nobody invalidates this view, keep a slow heartbeat
        if (d > 0 && on && isShown() && getWindowToken() != null) postInvalidateDelayed(d);
        else if (src != null && !on && isShown() && getWindowToken() != null) postInvalidateDelayed(1000);   // wake up when the island is on again
    }

    /** Keduanya: the translation under the original line (plain fade with the line, 0.86x, softer colour). */
    void sub(Canvas c, int i, Nv121Lrc.Line ln, Fit main, long tMs) {
        String[] arr = trArr;
        String tx = arr != null && i < arr.length ? arr[i] : null;
        if (tx == null || Nv149DiPure.blank(tx)) return;
        int bw = bw();
        setFont(main.px);
        StaticLayout ml = lay(anim == Nv149DiPure.A_BIG ? upper(main.ln.text) : main.ln.text, tp, bw);
        Nv121Lrc.Line sl = new Nv121Lrc.Line();
        sl.t = ln.t; sl.end = ln.end; sl.text = tx;
        Fit f = fitFor(300000 + i, sl, Nv153DiCardPure.BOTH_BASE_SP * Nv153DiCardPure.BOTH_SUB_K,
                Nv153DiCardPure.BOTH_MIN_SP * Nv153DiCardPure.BOTH_SUB_K, Math.round(subRoom), false);
        long dt = tMs - ln.t;
        float in = Nv122LvR.ease(dt / 380f);
        float out = ln.end > Long.MAX_VALUE / 8 ? 1f : Nv122LvR.clamp((ln.end - tMs) / 260f);
        float alpha = Math.min(in, out);
        if (alpha <= 0.01f) return;
        tp.setTypeface(face);
        tp.setTextSize(f.px);
        int col = Nv120.mix(color, 0xFFB0B0B0, 0.18f);
        tp.setColor(col);
        tp.setAlpha(Math.round(Color.alpha(color) * 0.88f * alpha));
        shadow(tp, alpha);
        StaticLayout l = lay(f.ln.text, tp, bw);
        int sv = c.save();
        float top = pad() + Math.min(ml.getHeight(), mainRoom) + gap();
        c.translate(inset(), top + (1 - in) * f.px * 0.3f);
        l.draw(c);
        c.restoreToCount(sv);
        tp.clearShadowLayer(); tp.setAlpha(255);
    }

    void shadow(TextPaint p, float a) {
        p.setShadowLayer(dp(2.5f), 0, dp(0.5f), Nv120.alpha(0xFF000000, Math.round(0x99 * a)));
    }

    int dimOf(int col) { return Nv120.alpha(Nv120.mix(col, 0xFF808080, 0.35f), 120); }

    /** Copy of Nv122LvR.line (1.22) for the card: same animation timings, left-aligned, card shadow. */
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
        StaticLayout full = lay(raw, tp, bw);
        if (alpha <= 0.01f) return;
        int sv = c.save();
        c.translate(left, top + dy);
        if (scale != 1f) c.scale(scale, scale, 0f, full.getHeight() / 2f);
        if (anim == Nv149DiPure.A_KARAOKE) {
            TextPaint dpt = new TextPaint(tp);
            int dim = dimOf(color);
            dpt.setColor(dim); dpt.setAlpha(Math.round(Color.alpha(dim) * alpha));
            dpt.setShadowLayer(dp(1.5f), 0, dp(0.5f), Nv120.alpha(0xFF000000, Math.round(120 * alpha)));
            StaticLayout dimL = lay(raw, dpt, bw);
            tp.setColor(color); tp.setAlpha(Math.round(255 * alpha));
            shadow(tp, alpha);
            Nv122K.sweep(c, dimL, full, sung);
        } else if (anim == Nv149DiPure.A_BOX) {
            Paint bx = new Paint(Paint.ANTI_ALIAS_FLAG);
            bx.setColor(Nv120.alpha(0xFFFFFFFF, Math.round(235 * alpha)));
            Nv122K.boxes(c, full, bx, tp.getTextSize() * 0.32f, tp.getTextSize() * 0.12f, tp.getTextSize() * 0.22f);
            tp.setColor(Nv120.on(0xFFFFFFFF)); tp.setAlpha(Math.round(255 * alpha));
            tp.clearShadowLayer();
            full.draw(c);
        } else {
            tp.setColor(color);
            tp.setAlpha(Math.round(Color.alpha(color) * alpha));
            shadow(tp, alpha);
            StaticLayout sl = text == (CharSequence) raw ? full : lay(text, tp, bw);
            sl.draw(c);
            if (cursor >= 0 && (cursor < n || (tMs / 450) % 2 == 0)) {
                int l = sl.getLineForOffset(Math.min(cursor, n));
                float x = sl.getPrimaryHorizontal(Math.min(cursor, n));
                fp.setColor(Nv120.alpha(0xFFFFFFFF, Math.round(255 * alpha)));
                c.drawRect(x + size * 0.06f, sl.getLineTop(l) + tp.getTextSize() * 0.12f, x + size * 0.15f, sl.getLineBottom(l) - tp.getTextSize() * 0.12f, fp);
            }
        }
        c.restoreToCount(sv);
        tp.clearShadowLayer(); tp.setAlpha(255);
    }

    /**
     * "3 baris" on the card (only 2 lines of room): the current line bright at the top, the next line dimmed below it
     * (only whole visual lines that fit), the previous line slides up and fades out when the line changes — the same
     * motion as Nv122LvR.scroll3 (420 ms ease, 0.38 dim alpha). Returns true if something is on screen.
     */
    boolean scroll2(Canvas c, Nv121Lrc.Lyrics lyr, int i, long t) {
        if (i < 0) return false;
        Nv121Lrc.Line cur = lyr.lines.get(i);
        if (Nv149DiPure.blank(cur.text)) return false;
        Fit f = fitFor(i, cur);
        setFont(f.px);
        int bw = bw();
        float top = pad(), bottom = getHeight() - pad();
        float gap = f.px * 0.25f;
        long since = t - cur.t;
        float e = Nv122LvR.ease(since / 420f);
        StaticLayout lc = lay(f.ln.text, tp, bw);
        StaticLayout lp = null, ln = null;
        if (i - 1 >= 0 && !Nv149DiPure.blank(lyr.lines.get(i - 1).text)) lp = lay(lyr.lines.get(i - 1).text, tp, bw);
        if (i + 1 < lyr.lines.size() && !Nv149DiPure.blank(lyr.lines.get(i + 1).text)) ln = lay(lyr.lines.get(i + 1).text, tp, bw);
        float shift = (1 - e) * (lp != null ? lp.getHeight() + gap : lc.getHeight() * 0.5f);
        float y = top + shift;
        if (lp != null && e < 1f) {
            float a = 1f - e;   // was the bright line, fades while sliding up
            drawL(c, lp, y - lp.getHeight() - gap, a, false);
        }
        drawL(c, lc, y, 0.38f + 0.62f * e, true);
        if (ln != null) {
            float ny = y + lc.getHeight() + gap;
            int vis = 0;
            for (int l = 0; l < ln.getLineCount(); l++) if (ny + ln.getLineBottom(l) <= bottom + 1) vis = l + 1; else break;
            if (vis > 0) {
                int sv = c.save();
                c.clipRect(0, ny - 1, getWidth(), ny + ln.getLineBottom(vis - 1));
                drawL(c, ln, ny, 0.38f * Math.max(e, 0.5f), false);
                c.restoreToCount(sv);
            }
        }
        return true;
    }

    void drawL(Canvas c, StaticLayout l, float y, float a, boolean cur) {
        a = Nv122LvR.clamp(a);
        if (a <= 0.01f) return;
        tp.setColor(cur ? color : dimOf(color) | 0xFF000000);
        tp.setAlpha(Math.round(255 * (cur ? a * Color.alpha(color) / 255f : Math.min(1f, a * 1.6f) * 0.75f)));
        if (cur) shadow(tp, a); else tp.clearShadowLayer();
        int sv = c.save();
        c.translate(0, y);
        l.draw(c);
        c.restoreToCount(sv);
        tp.clearShadowLayer(); tp.setAlpha(255);
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); invalidate(); }

    /** The card becomes visible again (expand / island shown): restart drawing (nobody else invalidates a mirrored view). */
    @Override public void onVisibilityAggregated(boolean visible) { super.onVisibilityAggregated(visible); if (visible) invalidate(); }

    @Override protected void onWindowVisibilityChanged(int v) { super.onWindowVisibilityChanged(v); if (v == VISIBLE) invalidate(); }
}
