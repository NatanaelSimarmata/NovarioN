package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;
import java.util.Locale;

/**
 * NovarioN 1.23 r22 worker A (tasks 2/3) — the "Menyatu di tepi" merged pill (refs di-merged-ref.mp4):
 * a slim pill fused flush to the top screen edge (square top, concave flares into the edge,
 * rounded bottom), uppercase lyric with karaoke highlight, small equalizer on the right.
 * r29: lyrics only (no translation), NO red dot, body/karaoke/equalizer follow the chosen
 * DI preset (Dinamis / Runtutan / Ombak / ... via Nv145Di.theme + Nv145DiArt).
 * Drawn by the island's central frame loop (Nv137DiView); no own loop. Public: new nv class rule.
 */
public final class Nv175DiView extends View {
    final Context c;
    final boolean preview;
    String songId, title = "";
    boolean playing;
    Nv121Lrc.Lyrics lyr;
    long basePos, baseAt, dur;
    int screenW;
    int curLine = -2;
    long lineShownAt;
    int wantW;                 // desired width px (auto-widens for Keduanya / long lines)
    Runnable onWidth;          // parent re-lays the window when wantW changes

    final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Nv145DiCanvas art = new Nv145DiCanvas();   // r29 preset body
    final Paint tx = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint txSub = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint eq = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path = new Path();

    public Nv175DiView(Context ctx, boolean preview) {
        super(ctx);
        c = ctx;
        this.preview = preview;
        bg.setColor(0xFF000000);
        eq.setColor(0xFFFFFFFF);
        eq.setStrokeCap(Paint.Cap.ROUND);
        tx.setColor(0xFFFFFFFF);
        tx.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        txSub.setColor(0xFFCFCFCF);
        txSub.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        setWillNotDraw(false);
    }

    float d() { return c.getResources().getDisplayMetrics().density; }
    int dp(float v) { return Math.round(v * d()); }

    public void setScreenW(int w) { screenW = w; measureWant(); }

    public void update(String id, String t, boolean playing, long pos, long dur) {
        if (id != null && !id.equals(songId)) { songId = id; lyr = null; curLine = -2; }
        title = t == null ? "" : t;
        this.playing = playing;
        basePos = pos; baseAt = SystemClock.uptimeMillis(); this.dur = dur;
        measureWant();
        invalidate();
    }

    public void setTimed(String id, Nv121Lrc.Lyrics L, long pos, boolean playing, long dur) {
        if (id != null && !id.equals(songId)) { songId = id; curLine = -2; }
        lyr = L;
        this.playing = playing;
        basePos = pos; baseAt = SystemClock.uptimeMillis(); this.dur = dur;
        measureWant();
        invalidate();
    }

    long posNow() {
        long p = playing ? basePos + Math.max(0, SystemClock.uptimeMillis() - baseAt) : basePos;
        return dur > 0 ? Math.min(p, dur) : p;
    }

    /** Current line index or -1 (no lyrics / before first / instrumental gap > 6 s past line end). */
    int lineAt(long pos) {
        if (lyr == null || lyr.lines.isEmpty()) return -1;
        int idx = -1;
        for (int i = 0; i < lyr.lines.size(); i++) {
            if (pos >= lyr.lines.get(i).t) idx = i; else break;
        }
        if (idx < 0) return -1;
        Nv121Lrc.Line ln = lyr.lines.get(idx);
        if (ln.end > ln.t && pos > ln.end + 6000) return -1;
        return idx;
    }

    String[] curTexts(long pos) {
        int idx = lineAt(pos);
        if (idx < 0) return new String[]{null, null};
        String orig = lyr.lines.get(idx).text;
        String tr = null;
        int content = Nv175Di.content();
        if (Nv175DiPure.needsTranslation(content) && !preview) {
            try {
                String[] all = Nv153DiCard.lines(songId, lyr, Nv153DiCard.lang());
                if (all != null && idx < all.length) tr = all[idx];
            } catch (Throwable ignored) {}
        }
        if (preview && Nv175DiPure.both(content)) tr = orig;   // preview shows the widened two-line shape
        return Nv175DiPure.linesFor(content, orig, tr);
    }

    /** Desired pill width from the current lines (both = wider minimum/cap, Nv175DiPure.mergedW). */
    void measureWant() {
        int sw = screenW > 0 ? screenW : c.getResources().getDisplayMetrics().widthPixels;
        String[] s = curTexts(posNow());
        String main = s[0] != null ? s[0] : title;
        tx.setTextSize(11f * d());
        int tw = (int) Math.ceil(tx.measureText(main.toUpperCase(Locale.ROOT)));
        if (s[1] != null) {
            txSub.setTextSize(10f * d());
            tw = Math.max(tw, (int) Math.ceil(txSub.measureText(s[1])));
        }
        int w = Nv175DiPure.mergedW(sw, d(), Nv175Di.content(), tw);
        if (w != wantW) {
            wantW = w;
            requestLayout();
            if (onWidth != null) try { onWidth.run(); } catch (Throwable ignored) {}
        }
    }

    @Override protected void onMeasure(int ws, int hs) {
        int sw = screenW > 0 ? screenW : c.getResources().getDisplayMetrics().widthPixels;
        int w = wantW > 0 ? wantW : Nv175DiPure.mergedW(sw, d(), Nv175Di.content(), 0);
        setMeasuredDimension(w, Nv175DiPure.mergedH(d(), Nv175Di.content()));
    }

    @Override protected void onDraw(Canvas cv) {
        float d = d();
        int W = getWidth(), H = getHeight();
        if (W <= 0 || H <= 0) return;
        long pos = posNow();
        int idx = lineAt(pos);
        if (idx != curLine) { curLine = idx; lineShownAt = SystemClock.uptimeMillis(); measureWant(); }
        // fused body: full-width at the very top edge, concave flares down to the slim pill body
        float flare = 12f * d, r = Nv175DiPure.mergedRadius(d, Nv175Di.content());
        path.reset();
        path.moveTo(0, 0);
        path.lineTo(W, 0);
        path.quadTo(W - flare * 0.2f, H * 0.45f, W - flare, H - r);
        path.arcTo(new RectF(W - flare - 2 * r, H - 2 * r, W - flare, H), 0, 90);
        path.lineTo(flare + r, H);
        path.arcTo(new RectF(flare, H - 2 * r, flare + 2 * r, H), 90, 90);
        path.quadTo(flare * 0.2f, H * 0.45f, 0, 0);
        path.close();
        float nowS = SystemClock.uptimeMillis() / 1000f;
        // r29: preset appearance (Dinamis / Runtutan / Ombak / Neon / Yin-Yang),
        // clipped to the fused shape; body drawn taller + shifted up so the top
        // stays fused to the edge (its rounded top corners sit off-screen).
        int th = Nv145Di.theme();
        Nv145DiArt.Pal pal = Nv145DiArt.pal(th);
        int scSave = cv.save();
        cv.clipPath(path);
        cv.translate(0, -r);
        try { Nv145DiArt.body(art.on(cv), W, H + r, r, th, nowS, false, playing ? 1f : 0.35f, d); }
        catch (Throwable ignored) { cv.drawPath(path, bg); }
        cv.restoreToCount(scSave);
        boolean both = Nv175DiPure.both(Nv175Di.content());

        // equalizer (right): 4 white bars, lively while playing, flat when paused
        float eqW = 22f * d, eqX = W - flare - 10f * d - eqW;
        eq.setColor(pal.a1);   // r29 preset accent
        eq.setStrokeWidth(2.2f * d);
        for (int i = 0; i < 4; i++) {
            float hgt = playing ? (0.35f + 0.65f * Math.abs((float) Math.sin(nowS * (5f + i * 1.7f) + i * 1.3f))) : 0.18f;
            float bh = hgt * 11f * d, bx = eqX + i * (eqW / 4f) + eqW / 8f;
            cv.drawLine(bx, H / 2f - bh / 2f, bx, H / 2f + bh / 2f, eq);
        }

        // lyric text
        String[] s = curTexts(pos);
        String main = s[0] != null ? s[0].toUpperCase(Locale.ROOT) : title.toUpperCase(Locale.ROOT);
        if (main.length() == 0) main = "NOVARION";
        float textL = flare + 13f * d, textR = eqX - 8f * d, room = Math.max(10f * d, textR - textL);   // r29 no red dot
        int anim = Nv175Di.anim();
        float enter = Math.min(1f, (SystemClock.uptimeMillis() - lineShownAt) / 350f);
        Nv121Lrc.Line ln = idx >= 0 ? lyr.lines.get(idx) : null;
        float frac = ln != null ? Nv175DiPure.lineFrac(ln.t, ln.end > ln.t ? ln.end : ln.t + 3000, pos) : 0f;
        float t01 = (anim == Nv149DiPure.A_TYPE || anim == Nv149DiPure.A_KARAOKE) ? frac : enter;
        float[] fx = Nv175DiPure.animFx(anim, t01, d, main.length());
        String shown = main;
        if (fx[3] >= 0 && fx[3] < main.length()) shown = main.substring(0, (int) fx[3]);
        // fit: shrink 11.5 -> 9 sp, then ellipsize
        float sp = 11f;
        tx.setTextSize(sp * d);
        while (sp > 9f && tx.measureText(shown) > room) { sp -= 0.5f; tx.setTextSize(sp * d); }
        if (tx.measureText(shown) > room) shown = ellipsize(shown, tx, room);
        float baseY = both && s[1] != null ? H * 0.42f : H / 2f;
        Paint.FontMetrics fm = tx.getFontMetrics();
        float y = baseY - (fm.ascent + fm.descent) / 2f + fx[1];
        int alpha = Math.round(255 * Math.max(0f, Math.min(1f, fx[0])));
        cv.save();
        if (fx[2] != 1f) cv.scale(fx[2], fx[2], (textL + textR) / 2f, H / 2f);
        // karaoke highlight: sung prefix in pink-red, rest white (word timing when available)
        int hiChars = 0;
        if (s[0] != null && ln != null) {
            if (ln.wt != null && ln.words != null) {
                int wi = Nv175DiPure.wordAt(ln.wt, ln.we, pos);
                if (wi >= 0) {
                    int n = 0;
                    for (int i = 0; i <= wi && i < ln.words.length; i++) n += ln.words[i].length();
                    hiChars = Math.min(shown.length(), n);
                }
            } else hiChars = Math.min(shown.length(), Nv175DiPure.karaokeChars(main, frac));
        }
        float x = textL + Math.max(0, (room - tx.measureText(shown)) / 2f);
        if (hiChars > 0) {
            String hi = shown.substring(0, hiChars), rest = shown.substring(hiChars);
            tx.setColor(pal.a1); tx.setAlpha(alpha);   // r29 karaoke = preset accent
            cv.drawText(hi, x, y, tx);
            tx.setColor(0xFFFFFFFF);
            cv.drawText(rest, x + tx.measureText(hi), y, tx);
        } else {
            tx.setColor(0xFFFFFFFF); tx.setAlpha(alpha);
            cv.drawText(shown, x, y, tx);
        }
        if (anim == Nv149DiPure.A_BOX) {   // Kotak: thin box around the line
            Paint box = new Paint(Paint.ANTI_ALIAS_FLAG);
            box.setStyle(Paint.Style.STROKE);
            box.setStrokeWidth(1.2f * d);
            box.setColor(0x66FFFFFF);
            float bw = tx.measureText(shown) + 12f * d;
            cv.drawRoundRect(new RectF(x - 6f * d, y + fm.ascent - 3f * d, x - 6f * d + bw, y + fm.descent + 3f * d), 6f * d, 6f * d, box);
        }
        cv.restore();
        // translation line (Keduanya)
        if (both && s[1] != null) {
            txSub.setTextSize(10f * d);
            String sub = s[1];
            if (txSub.measureText(sub) > room) sub = ellipsize(sub, txSub, room);
            Paint.FontMetrics fm2 = txSub.getFontMetrics();
            float y2 = H * 0.74f - (fm2.ascent + fm2.descent) / 2f;
            txSub.setAlpha(alpha);
            cv.drawText(sub, textL + Math.max(0, (room - txSub.measureText(sub)) / 2f), y2, txSub);
        }
    }

    static String ellipsize(String s, Paint p, float room) {
        if (s.length() <= 1) return s;
        int lo = 1, hi = s.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (p.measureText(s.substring(0, mid) + "\u2026") <= room) lo = mid; else hi = mid - 1;
        }
        return s.substring(0, lo).trim() + "\u2026";
    }
}
