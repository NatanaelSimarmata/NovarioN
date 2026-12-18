package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;

/**
 * NovarioN 1.23 r30: built-in Video template "Lirik Multi-UI & Koran Editorial 3D"
 * (1:1, ~38 s at reference length; scenes scale with the song length).
 * Own drawing only (Nova's reference video studied for scene order/layout, nothing
 * reused): music player + editing timeline, search typing the lyric, file explorer
 * with .mp3 lyric names, code editor, maps with a circular photo pin + circular
 * lyric, quick-settings tiles, social/fullscreen lyrics, newspaper headline chorus,
 * outro zoom-out of the newspaper on a wood table fading to black.
 * Whip-pan / match-cut zoom transitions (toggleable), lyrics synced per phrase from
 * the existing lyric system (In.lines/ls/le), user photo/video slots (In.a series,
 * In.fg main photo, per-song avatar, song cover fallback), accent colour, shared
 * lyric settings (on/off, font, colour, size, Y) and editor effects stack on top
 * via Nv152VtRun like every other template. Deterministic, never throws.
 */
public final class Nv186TpKoran implements Nv152Tpl.R {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final RectF rf = new RectF();
    final Path path = new Path();

    public Nv186TpKoran() {}

    public String id() { return Nv152Tpl.KORAN; }
    public int[] aspect() { return new int[]{1, 1}; }
    public long defaults() {
        return (1L << Nv152Tpl.FX_KORAN_WHIP) | (1L << Nv152Tpl.FX_KORAN_ZOOM) | (1L << Nv152Tpl.FX_KORAN_OUTRO);
    }
    public void release() {}

    // ---------------------------------------------------------------- helpers
    float U; int W, H;
    Nv152Tpl.In in;
    int acc() { return in.accent | 0xFF000000; }
    int lyrCol(int def) { return in.lyrCol != 0 ? in.lyrCol | 0xFF000000 : def; }
    Typeface lyrFace(boolean bold) {
        if (in.lyrFont >= 0) return Nv122Font.get(in.lyrFont);
        return bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT;
    }
    String title() { return in.title == null || in.title.trim().length() == 0 ? "NovarioN" : in.title.trim(); }
    String artist() { return in.artist == null || in.artist.trim().length() == 0 ? "NovarioN" : in.artist.trim(); }
    int lineIdx() { return Nv186Pure.lineAt(in.ls, in.le, in.t); }
    String line(int i) {
        if (!in.lyrOn || in.lines == null || i < 0 || i >= in.lines.length || in.lines[i] == null) return "";
        return in.lines[i].trim();
    }
    String curLine() { return line(lineIdx()); }
    float lineProg() { return Nv186Pure.lineProg(in.ls, in.le, lineIdx(), in.t); }

    int occ;   // r31: occurrence of current scene (variant repeats rotate media)
    Bitmap media(int scene) {
        int n = in.a == null ? 0 : in.a.length;
        int k = n <= 0 ? -1 : (scene + occ * 3) % n;   // short plan: occ=0, same order as r30
        if (k >= 0 && in.a[k] != null) return in.a[k];
        if (in.fg != null) return in.fg;
        if (in.avatars != null && in.part >= 0 && in.part < in.avatars.length && in.avatars[in.part] != null)
            return in.avatars[in.part];
        return in.cover;
    }

    void rr(Canvas c, float x, float y, float w, float h, float r, int col) {
        p.setShader(null); p.setColor(col); p.setStyle(Paint.Style.FILL);
        rf.set(x, y, x + w, y + h); c.drawRoundRect(rf, r, r, p);
    }
    void grad(Canvas c, float x, float y, float w, float h, int top, int bot) {
        p.setShader(new LinearGradient(x, y, x, y + h, top, bot, Shader.TileMode.CLAMP));
        p.setStyle(Paint.Style.FILL); c.drawRect(x, y, x + w, y + h, p); p.setShader(null);
    }
    /** Cover-crop bitmap into a rounded rect (or circle when r >= w/2). Placeholder = accent gradient + note. */
    void img(Canvas c, Bitmap b, float x, float y, float w, float h, float r) {
        int save = c.save();
        path.reset(); rf.set(x, y, x + w, y + h); path.addRoundRect(rf, r, r, Path.Direction.CW);
        c.clipPath(path);
        if (b != null && b.getWidth() > 0 && b.getHeight() > 0) {
            float sc = Math.max(w / b.getWidth(), h / b.getHeight());
            float dw = b.getWidth() * sc, dh = b.getHeight() * sc;
            rf.set(x + (w - dw) / 2f, y + (h - dh) / 2f, x + (w + dw) / 2f, y + (h + dh) / 2f);
            p.setShader(null); p.setAlpha(255);
            c.drawBitmap(b, null, rf, p);
        } else {
            grad(c, x, y, w, h, acc(), 0xFF141824);
            txt(c, "\u266A", x + w / 2f, y + h * 0.62f, Math.min(w, h) * 0.42f, 0xCCFFFFFF, true, Paint.Align.CENTER);
        }
        c.restoreToCount(save);
    }
    float txt(Canvas c, String s, float x, float y, float size, int col, boolean bold, Paint.Align al) {
        if (s == null || s.length() == 0) return 0;
        tp.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        tp.setTextSize(size); tp.setColor(col); tp.setTextAlign(al); tp.setAlpha(255);
        c.drawText(s, x, y, tp);
        return tp.measureText(s);
    }
    float txtLyr(Canvas c, String s, float x, float y, float size, int col, Paint.Align al) {
        if (s == null || s.length() == 0) return 0;
        tp.setTypeface(lyrFace(true));
        tp.setTextSize(size * Math.max(0.5f, Math.min(2f, in.lyrSize)));
        tp.setColor(col); tp.setTextAlign(al); tp.setAlpha(255);
        c.drawText(s, x, y, tp);
        return tp.measureText(s);
    }
    /** Ellipsize to maxW at the current tp settings (set size/face first via fit()). */
    String ell(String s, float maxW) {
        if (s == null) return "";
        if (tp.measureText(s) <= maxW) return s;
        String e = s;
        while (e.length() > 1 && tp.measureText(e + "\u2026") > maxW) e = e.substring(0, e.length() - 1);
        return e + "\u2026";
    }
    /** Shrink font until s fits maxW (returns size used); tp left configured. */
    float fit(String s, float size, float maxW, boolean bold, boolean serif) {
        tp.setTypeface(serif ? Typeface.create(Typeface.SERIF, bold ? Typeface.BOLD : Typeface.NORMAL)
                : bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        float sz = size;
        tp.setTextSize(sz);
        while (sz > size * 0.42f && tp.measureText(s) > maxW) { sz *= 0.92f; tp.setTextSize(sz); }
        return sz;
    }
    /** Word-wrap into at most maxLines lines fitting maxW at size (tp configured by caller). */
    java.util.List<String> wrap(String s, float maxW, int maxLines) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        if (s == null || s.trim().length() == 0) return out;
        String[] words = s.trim().split("\\s+");
        String cur = "";
        for (String w : words) {
            String t = cur.length() == 0 ? w : cur + " " + w;
            if (tp.measureText(t) <= maxW || cur.length() == 0) cur = t;
            else { out.add(cur); cur = w; if (out.size() >= maxLines) break; }
        }
        if (out.size() < maxLines && cur.length() > 0) out.add(cur);
        if (out.size() > maxLines) out = out.subList(0, maxLines);
        return out;
    }
    void window(Canvas c, float x, float y, float w, float h, String bar, int bg, int barCol, int txtCol) {
        rr(c, x + U * 0.008f, y + U * 0.012f, w, h, U * 0.022f, 0x55000000);
        rr(c, x, y, w, h, U * 0.022f, bg);
        rr(c, x, y, w, U * 0.052f, U * 0.022f, barCol);
        c.save(); c.clipRect(x, y + U * 0.026f, x + w, y + U * 0.052f);
        rr(c, x, y, w, U * 0.052f, U * 0.022f, barCol); c.restore();
        int[] dots = {0xFFFF5F57, 0xFFFEBC2E, 0xFF28C840};
        for (int i = 0; i < 3; i++) { p.setShader(null); p.setColor(dots[i]); c.drawCircle(x + U * (0.032f + i * 0.034f), y + U * 0.026f, U * 0.010f, p); }
        tp.setTypeface(Typeface.DEFAULT); tp.setTextSize(U * 0.024f);
        txt(c, ell(bar, w * 0.62f), x + w / 2f, y + U * 0.035f, U * 0.024f, txtCol, false, Paint.Align.CENTER);
    }
    void taskbar(Canvas c) {
        rr(c, W * 0.30f, H - U * 0.062f, W * 0.40f, U * 0.048f, U * 0.024f, 0xCC1B1F2A);
        String[] ic = {"\u25A6", "\u25CE", "\u266A", "\u2709", "\u2699"};
        for (int i = 0; i < ic.length; i++)
            txt(c, ic[i], W * (0.355f + i * 0.072f), H - U * 0.028f, U * 0.028f, i == 2 ? acc() : 0xFFC9D2E0, true, Paint.Align.CENTER);
    }
    void karaoke(Canvas c, String s, float cx, float y, float size, int base, float maxW) {
        if (s.length() == 0) return;
        tp.setTypeface(lyrFace(true));
        float sz = size * Math.max(0.5f, Math.min(2f, in.lyrSize));
        tp.setTextSize(sz);
        while (sz > size * 0.45f && tp.measureText(s) > maxW) { sz *= 0.92f; tp.setTextSize(sz); }
        String shown = ell(s, maxW);
        float w = tp.measureText(shown), x = cx - w / 2f;
        tp.setTextAlign(Paint.Align.LEFT); tp.setColor(base); tp.setAlpha(255);
        c.drawText(shown, x, y, tp);
        int save = c.save();
        c.clipRect(x, y - sz * 1.3f, x + w * lineProg(), y + sz * 0.45f);
        tp.setColor(acc()); c.drawText(shown, x, y, tp);
        c.restoreToCount(save);
    }

    /** Scene-boundary snap points: lyric phrase starts + beat times (beat-matched cuts). */
    long[] snapPoints() {
        if (in.beats == null || in.beats.length == 0) return in.ls;
        if (in.ls == null || in.ls.length == 0) return in.beats;
        long[] all = new long[in.ls.length + in.beats.length];
        System.arraycopy(in.ls, 0, all, 0, in.ls.length);
        System.arraycopy(in.beats, 0, all, in.ls.length, in.beats.length);
        java.util.Arrays.sort(all);
        return all;
    }

    // ---------------------------------------------------------------- draw
    public void draw(Canvas c, Nv152Tpl.In inp) {
        try { drawImpl(c, inp); } catch (Throwable e) { try { c.drawColor(0xFF0B0D12); } catch (Throwable ignored) {} }
    }

    void drawImpl(Canvas c, Nv152Tpl.In inp) {
        in = inp; W = Math.max(1, in.W); H = Math.max(1, in.H); U = Math.min(W, H);
        long dur = Math.max(1000, in.dur);
        boolean outro = in.fx(Nv152Tpl.FX_KORAN_OUTRO);
        // r31: scene plan scales with song length (short = r30 9 scenes; longer =
        // varied extra scenes), boundaries snapped to lyric phrases. Same draw()
        // for preview and export, so both match.
        long[][] plan = Nv187Pure.koranPlan(dur, outro, snapPoints());   // lyric phrases + beats
        int idx = Nv187Pure.koranAt(plan, in.t);
        int scene = (int) plan[0][idx];
        occ = Nv187Pure.koranOcc(plan, idx);
        long s0 = plan[1][idx], s1 = Math.max(s0 + 1, plan[2][idx]);
        float prog = Math.max(0f, Math.min(1f, (in.t - s0) / (float) (s1 - s0)));
        c.drawColor(0xFF0B0D12);
        int save = c.save();
        // r32 camera (reference frame-compare): UI fills/crops the frame, constant
        // zoom + pan + tilt + skew per scene (Nv188Pure.cam), whip at boundaries.
        // r31 was a static centred card with margins and red/white lyric below it.
        float[] whip = in.fx(Nv152Tpl.FX_KORAN_WHIP) ? Nv188Pure.whip(plan, in.t) : new float[]{0f, 0f};
        float[] cam = Nv188Pure.cam(scene, occ, prog, in.fx(Nv152Tpl.FX_KORAN_ZOOM));
        c.translate(W / 2f + (whip[0] + cam[1]) * W, H / 2f + cam[2] * H);
        c.rotate(cam[3]);
        c.skew(cam[4], cam[4] * 0.35f);
        c.scale(cam[0], cam[0]);
        c.translate(-W / 2f, -H / 2f);
        int save2 = c.save();
        switch (scene) {
            case Nv186Pure.SC_SEARCH: scSearch(c, prog); break;
            case Nv186Pure.SC_FILES: scFiles(c, prog); break;
            case Nv186Pure.SC_CODE: scCode(c, prog); break;
            case Nv186Pure.SC_MAPS: scMaps(c, prog); break;
            case Nv186Pure.SC_QUICK: scQuick(c, prog); break;
            case Nv186Pure.SC_SOCIAL: scSocial(c, prog); break;
            case Nv186Pure.SC_NEWS: scNews(c, prog, 1f, 0f); break;
            case Nv186Pure.SC_OUTRO: scOutro(c, prog); break;
            case Nv187Pure.SC_CAL: scCal(c, prog); break;
            case Nv187Pure.SC_NOTES: scNotes(c, prog); break;
            case Nv187Pure.SC_WEATHER: scWeather(c, prog); break;
            case Nv187Pure.SC_CHAT: scChat(c, prog); break;
            case Nv187Pure.SC_GALLERY: scGallery(c, prog); break;
            case Nv187Pure.SC_MAG: scMag(c, prog); break;
            case Nv187Pure.SC_TICKET: scTicket(c, prog); break;
            case Nv187Pure.SC_STICKY: scSticky(c, prog); break;
            case Nv187Pure.SC_BROWSER: scBrowser(c, prog); break;
            default: scPlayer(c, prog); break;
        }
        c.restoreToCount(save2);
        c.restoreToCount(save);
        // whip-pan motion streaks
        if (whip[1] > 0.02f) {
            p.setShader(null); p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 14; i++) {
                float y = H * (0.06f + 0.88f * Nv152VtPure.rnd(in.seed, i * 7L + scene));
                float len = W * (0.25f + 0.55f * Nv152VtPure.rnd(in.seed, i * 13L));
                p.setColor(0xFFFFFF);
                p.setAlpha((int) (90 * whip[1] * (0.4f + 0.6f * Nv152VtPure.rnd(in.seed, i * 3L))));
                float x0 = whip[0] >= 0 ? W - len : 0;
                c.drawRect(x0, y, x0 + len, y + Math.max(1.5f, U * 0.004f), p);
            }
            p.setAlpha(255);
        }
        if (in.watermark != null && in.watermark.trim().length() > 0 && scene != Nv186Pure.SC_OUTRO)
            txt(c, in.watermark.trim(), W - U * 0.03f, H - U * 0.03f, U * 0.026f, 0xAAFFFFFF, true, Paint.Align.RIGHT);
        float fb = Nv187Pure.koranFade(plan, in.t, dur, outro);
        if (fb > 0f) { p.setShader(null); p.setColor(0xFF000000); p.setAlpha((int) (255 * fb)); c.drawRect(0, 0, W, H, p); p.setAlpha(255); }
    }

    // ---------------------------------------------------------------- scenes
    void scPlayer(Canvas c, float prog) {
        grad(c, 0, 0, W, H, 0xFF1B2436, 0xFF0B0D12);
        img(c, media(0), W * 0.62f, H * 0.05f, W * 0.34f, H * 0.30f, U * 0.02f);
        p.setColor(0x66000000); p.setShader(null); c.drawRect(W * 0.62f, H * 0.05f, W * 0.96f, H * 0.35f, p);
        float x = W * 0.07f, y = H * 0.09f, w = W * 0.86f, h = H * 0.60f;
        window(c, x, y, w, h, title() + " \u2014 NovarioN", 0xFF151A26, 0xFF1F2739, 0xFF9FB0C9);
        float cov = U * 0.30f;
        img(c, media(0), x + U * 0.05f, y + U * 0.10f, cov, cov, U * 0.025f);
        float tx = x + U * 0.05f + cov + U * 0.045f, tw = x + w - tx - U * 0.05f;
        tp.setTypeface(Typeface.DEFAULT_BOLD); tp.setTextSize(U * 0.046f);
        txt(c, ell(title(), tw), tx, y + U * 0.17f, U * 0.046f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        tp.setTypeface(Typeface.DEFAULT); tp.setTextSize(U * 0.032f);
        txt(c, ell(artist(), tw), tx, y + U * 0.225f, U * 0.032f, 0xFF9FB0C9, false, Paint.Align.LEFT);
        // r32: lyric INSIDE the player (subtitle line), not red/white text below the card
        tp.setTypeface(lyrFace(true)); tp.setTextSize(U * 0.030f);
        txtLyr(c, ell(curLine().length() > 0 ? curLine() : title(), tw), tx, y + U * 0.272f, U * 0.030f, lyrCol(0xFFE8EEF7), Paint.Align.LEFT);
        // progress + controls
        float py = y + U * 0.31f;
        rr(c, tx, py, tw, U * 0.012f, U * 0.006f, 0xFF2A3348);
        float fr = in.dur > 0 ? Math.max(0f, Math.min(1f, in.t / (float) in.dur)) : prog;
        rr(c, tx, py, tw * fr, U * 0.012f, U * 0.006f, acc());
        p.setShader(null); p.setColor(0xFFFFFFFF); c.drawCircle(tx + tw * fr, py + U * 0.006f, U * 0.016f, p);
        float cy = py + U * 0.085f, cxm = tx + tw / 2f;
        txt(c, "\u23EE", cxm - U * 0.11f, cy + U * 0.02f, U * 0.05f, 0xFFDCE6F5, true, Paint.Align.CENTER);
        p.setColor(acc()); c.drawCircle(cxm, cy, U * 0.045f, p);
        txt(c, "\u23F8", cxm, cy + U * 0.021f, U * 0.052f, 0xFFFFFFFF, true, Paint.Align.CENTER);
        txt(c, "\u23ED", cxm + U * 0.11f, cy + U * 0.02f, U * 0.05f, 0xFFDCE6F5, true, Paint.Align.CENTER);
        // editing timeline tracks
        float ty = y + h - U * 0.185f;
        txt(c, "EDIT", x + U * 0.05f, ty - U * 0.018f, U * 0.022f, 0xFF7E8CA6, true, Paint.Align.LEFT);
        int[] cols = {acc(), 0xFF3EA6FF, 0xFFFFC24A};
        for (int r = 0; r < 3; r++) {
            float ry = ty + r * U * 0.052f;
            rr(c, x + U * 0.05f, ry, w - U * 0.10f, U * 0.040f, U * 0.008f, 0xFF10141F);
            float accx = x + U * 0.055f;
            for (int k = 0; k < 5; k++) {
                float cw = (w - U * 0.11f) * (0.10f + 0.13f * Nv152VtPure.rnd(in.seed + r, k));
                if (accx + cw > x + w - U * 0.055f) break;
                rr(c, accx, ry + U * 0.005f, cw, U * 0.030f, U * 0.006f, (cols[r] & 0x00FFFFFF) | 0xAA000000);
                accx += cw + U * 0.008f;
            }
        }
        float playx = x + U * 0.05f + (w - U * 0.10f) * fr;
        p.setColor(0xFFFFFFFF); c.drawRect(playx, ty - U * 0.008f, playx + Math.max(2f, U * 0.004f), ty + U * 0.155f, p);
        taskbar(c);
    }

    void scSearch(Canvas c, float prog) {
        grad(c, 0, 0, W, H, 0xFF20242E, 0xFF101218);
        float x = W * 0.06f, y = H * 0.08f, w = W * 0.88f, h = H * 0.76f;
        window(c, x, y, w, h, "search", 0xFF1C2029, 0xFF262B38, 0xFF9AA6BC);
        txt(c, "NovarioN Search", x + w / 2f, y + U * 0.16f, U * 0.052f, 0xFFF2F5FA, true, Paint.Align.CENTER);
        String q = curLine().length() > 0 ? curLine() : title();
        int n = Nv186Pure.typed(q, Math.min(1f, prog * 2.2f));
        String shown = q.substring(0, n);
        float bx = x + U * 0.07f, bw = w - U * 0.14f, by = y + U * 0.21f;
        rr(c, bx, by, bw, U * 0.085f, U * 0.042f, 0xFF2B3140);
        txt(c, "\u2315", bx + U * 0.045f, by + U * 0.058f, U * 0.042f, 0xFF9AA6BC, true, Paint.Align.CENTER);
        tp.setTypeface(lyrFace(false)); tp.setTextSize(U * 0.036f);
        String vis = ell(shown, bw - U * 0.16f);
        float vw = tp.measureText(vis);
        txtLyr(c, vis, bx + U * 0.09f, by + U * 0.057f, U * 0.036f, lyrCol(0xFFFFFFFF), Paint.Align.LEFT);
        if ((in.t / 450) % 2 == 0) { p.setShader(null); p.setColor(acc()); c.drawRect(bx + U * 0.095f + vw, by + U * 0.020f, bx + U * 0.098f + vw, by + U * 0.066f, p); }
        // results appear as typing completes
        float ra = Math.max(0f, Math.min(1f, (prog - 0.22f) / 0.25f));
        if (ra > 0f) {
            int save = c.save(); c.translate(0, (1f - ra) * U * 0.03f);
            for (int i = 0; i < 4; i++) {
                float ry = by + U * (0.14f + i * 0.125f);
                rr(c, bx, ry, bw, U * 0.105f, U * 0.02f, i == 0 ? 0xFF252C3D : 0xFF202633);
                if (i == 0) img(c, media(1), bx + U * 0.02f, ry + U * 0.015f, U * 0.075f, U * 0.075f, U * 0.014f);
                else { rr(c, bx + U * 0.02f, ry + U * 0.015f, U * 0.075f, U * 0.075f, U * 0.014f, 0xFF2B3140);
                       txt(c, "\u266A", bx + U * 0.057f, ry + U * 0.068f, U * 0.04f, 0xFF8FA0BC, true, Paint.Align.CENTER); }
                String t1 = i == 0 ? title() : line(lineIdx() + i).length() > 0 ? line(lineIdx() + i) : title() + " (" + (i + 1) + ")";
                tp.setTypeface(Typeface.DEFAULT_BOLD); tp.setTextSize(U * 0.032f);
                txt(c, ell(t1, bw - U * 0.15f), bx + U * 0.12f, ry + U * 0.048f, U * 0.032f, i == 0 ? acc() : 0xFFE8EEF7, true, Paint.Align.LEFT);
                tp.setTypeface(Typeface.DEFAULT); tp.setTextSize(U * 0.026f);
                txt(c, ell(artist() + " \u00B7 " + (i == 0 ? q : "lirik"), bw - U * 0.15f), bx + U * 0.12f, ry + U * 0.085f, U * 0.026f, 0xFF8FA0BC, false, Paint.Align.LEFT);
            }
            c.restoreToCount(save);
        }
        taskbar(c);
    }

    void scFiles(Canvas c, float prog) {
        grad(c, 0, 0, W, H, 0xFF232833, 0xFF12151D);
        float x = W * 0.06f, y = H * 0.08f, w = W * 0.88f, h = H * 0.76f;
        window(c, x, y, w, h, "Musik / " + artist(), 0xFF1D222E, 0xFF272E3D, 0xFF9AA6BC);
        float sideW = w * 0.26f;
        rr(c, x + U * 0.02f, y + U * 0.075f, sideW, h - U * 0.10f, U * 0.016f, 0xFF171C27);
        String[] side = {"Beranda", "Musik", "Unduhan", "Favorit", "Playlist"};
        for (int i = 0; i < side.length; i++) {
            float ry = y + U * (0.13f + i * 0.075f);
            if (i == 1) rr(c, x + U * 0.035f, ry - U * 0.038f, sideW - U * 0.03f, U * 0.058f, U * 0.012f, (acc() & 0x00FFFFFF) | 0x33000000);
            txt(c, side[i], x + U * 0.055f, ry, U * 0.028f, i == 1 ? acc() : 0xFFB9C4D8, i == 1, Paint.Align.LEFT);
        }
        img(c, media(2), x + U * 0.04f, y + h - U * 0.24f, sideW - U * 0.04f, U * 0.16f, U * 0.016f);
        float fx = x + sideW + U * 0.05f, fw = x + w - fx - U * 0.04f;
        int sel = Math.min(5, (int) (prog * 6));
        for (int i = 0; i < 6; i++) {
            float ry = y + U * (0.10f + i * 0.098f);
            if (i == sel) rr(c, fx - U * 0.015f, ry - U * 0.008f, fw + U * 0.03f, U * 0.088f, U * 0.014f, (acc() & 0x00FFFFFF) | 0x2E000000);
            rr(c, fx, ry, U * 0.062f, U * 0.062f, U * 0.012f, i == sel ? acc() : 0xFF2B3140);
            txt(c, "\u266A", fx + U * 0.031f, ry + U * 0.045f, U * 0.036f, 0xFFFFFFFF, true, Paint.Align.CENTER);
            String src = line(lineIdx() + i - sel);
            if (src.length() == 0) src = i == sel ? curLine() : title();
            tp.setTypeface(Typeface.DEFAULT); tp.setTextSize(U * 0.030f);
            txt(c, ell(Nv186Pure.fileName(src, i), fw - U * 0.10f), fx + U * 0.085f, ry + U * 0.030f, U * 0.030f, 0xFFE8EEF7, i == sel, Paint.Align.LEFT);
            txt(c, (2 + i) + "," + (i * 7 % 10) + " MB \u00B7 MP3", fx + U * 0.085f, ry + U * 0.062f, U * 0.023f, 0xFF7E8CA6, false, Paint.Align.LEFT);
        }
        taskbar(c);   // r32: lyric is the selected file name inside the explorer
    }

    void scCode(Canvas c, float prog) {
        c.drawColor(0xFF0D1117);
        float x = W * 0.05f, y = H * 0.07f, w = W * 0.90f, h = H * 0.80f;
        window(c, x, y, w, h, Nv186Pure.fileName(title(), 0).replace(".mp3", ".ts"), 0xFF0D1117, 0xFF161B22, 0xFF8B949E);
        float actW = U * 0.055f;
        rr(c, x + U * 0.015f, y + U * 0.07f, actW, h - U * 0.09f, U * 0.012f, 0xFF11161F);
        String[] ai = {"\u25A6", "\u2315", "\u2442", "\u25B7", "\u2699"};
        for (int i = 0; i < ai.length; i++)
            txt(c, ai[i], x + U * 0.042f, y + U * (0.14f + i * 0.085f), U * 0.034f, i == 0 ? 0xFFFFFFFF : 0xFF6E7B8D, true, Paint.Align.CENTER);
        float cx0 = x + actW + U * 0.075f;
        String cur = curLine().length() > 0 ? curLine() : title();
        String prev = line(lineIdx() - 1), next = line(lineIdx() + 1);
        int typed = Nv186Pure.typed(cur, Math.min(1f, prog * 1.8f));
        String[][] rows = {
            {"// " + artist() + " \u2014 " + title(), "0xFF6E7B8D"},
            {"const lagu = \"" + title() + "\";", "0xFFA5D6FF"},
            {"const artis = \"" + artist() + "\";", "0xFFA5D6FF"},
            {prev.length() > 0 ? "lirik[\"" + prev + "\"];" : "intro();", "0xFFC9D1D9"},
            {"nyanyi(\"" + cur.substring(0, typed) + "\");", "0xFFFFFFFF"},
            {next.length() > 0 ? "lirik[\"" + next + "\"];" : "chorus();", "0xFFC9D1D9"},
            {"export default koran;", "0xFFFF7B72"},
        };
        for (int i = 0; i < rows.length; i++) {
            float ry = y + U * (0.16f + i * 0.082f);
            if (i == 4) rr(c, cx0 - U * 0.055f, ry - U * 0.042f, w - actW - U * 0.11f, U * 0.064f, U * 0.008f, 0xFF1A2233);
            txt(c, String.valueOf(i + 1), cx0 - U * 0.028f, ry, U * 0.026f, 0xFF484F58, false, Paint.Align.RIGHT);
            tp.setTypeface(Typeface.MONOSPACE); tp.setTextSize(U * 0.031f);
            int col = (int) Long.parseLong(rows[i][1].substring(2), 16);
            if (i == 4) col = lyrCol(col);
            String s = ell(rows[i][0], w - actW - U * 0.16f);
            tp.setColor(col); tp.setTextAlign(Paint.Align.LEFT); tp.setAlpha(255);
            c.drawText(s, cx0, ry, tp);
            if (i == 4 && (in.t / 450) % 2 == 0) {
                float tw2 = tp.measureText(s);
                p.setShader(null); p.setColor(acc());
                c.drawRect(cx0 + tw2 + U * 0.006f, ry - U * 0.034f, cx0 + tw2 + U * 0.010f, ry + U * 0.008f, p);
            }
        }
        // minimap
        float mx = x + w - U * 0.085f;
        for (int i = 0; i < 26; i++) {
            float mw = U * (0.02f + 0.045f * Nv152VtPure.rnd(in.seed, i * 5L));
            rr(c, mx, y + U * 0.10f + i * U * 0.024f, mw, U * 0.010f, U * 0.004f, i % 6 == 4 ? acc() : 0xFF2A3348);
        }
        rr(c, x + U * 0.02f, y + h - U * 0.045f, w - U * 0.04f, U * 0.034f, U * 0.008f, 0xFF1F6FEB);
        txt(c, "\u2387 main   \u2713 0 error   " + artist(), x + U * 0.04f, y + h - U * 0.021f, U * 0.023f, 0xFFFFFFFF, false, Paint.Align.LEFT);
    }

    void scMaps(Canvas c, float prog) {
        grad(c, 0, 0, W, H, 0xFFDFF3E4, 0xFFBFE6D2);
        // park / water blobs + roads
        p.setShader(null); p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFA8D8B9); c.drawCircle(W * 0.16f, H * 0.20f, U * 0.20f, p);
        c.drawCircle(W * 0.88f, H * 0.78f, U * 0.24f, p);
        p.setColor(0xFF9CC8E8);
        path.reset(); path.moveTo(0, H * 0.86f);
        path.cubicTo(W * 0.3f, H * 0.72f, W * 0.55f, H * 0.98f, W, H * 0.82f);
        path.lineTo(W, H); path.lineTo(0, H); path.close(); c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        float[][] roads = {{0f, 0.30f, 1f, 0.22f}, {0.22f, 0f, 0.34f, 1f}, {0f, 0.62f, 1f, 0.70f}, {0.72f, 0f, 0.62f, 1f}, {0f, 0.08f, 0.8f, 1f}};
        for (float[] r : roads) {
            p.setColor(0xFFFFFFFF); p.setStrokeWidth(U * 0.030f);
            c.drawLine(W * r[0], H * r[1], W * r[2], H * r[3], p);
            p.setColor(0xFFF2C94C); p.setStrokeWidth(U * 0.006f);
            c.drawLine(W * r[0], H * r[1], W * r[2], H * r[3], p);
        }
        // route to pin
        p.setColor(acc()); p.setStrokeWidth(U * 0.012f);
        path.reset(); path.moveTo(W * 0.12f, H * 0.90f);
        path.cubicTo(W * 0.30f, H * 0.66f, W * 0.38f, H * 0.62f, W * 0.5f, H * 0.52f);
        float dash = (in.t / 60f) % 40f;
        p.setPathEffect(new android.graphics.DashPathEffect(new float[]{U * 0.03f, U * 0.022f}, -dash));
        c.drawPath(path, p); p.setPathEffect(null); p.setStyle(Paint.Style.FILL);
        // logo markers
        float[][] mk = {{0.18f, 0.34f}, {0.82f, 0.26f}, {0.76f, 0.62f}, {0.24f, 0.72f}};
        for (float[] m : mk) {
            p.setColor(0xFF141824); c.drawCircle(W * m[0], H * m[1], U * 0.040f, p);
            txt(c, "N", W * m[0], H * m[1] + U * 0.016f, U * 0.042f, 0xFFFFFFFF, true, Paint.Align.CENTER);
        }
        // circular pin photo + circular lyric
        float cxm = W * 0.5f, cym = H * 0.46f, r = U * 0.185f;
        float bob = (float) Math.sin(prog * Math.PI * 2) * U * 0.008f;
        path.reset(); path.moveTo(cxm - U * 0.045f, cym + r * 0.82f + bob);
        path.lineTo(cxm + U * 0.045f, cym + r * 0.82f + bob); path.lineTo(cxm, cym + r * 1.28f + bob); path.close();
        p.setColor(0xFFFFFFFF); c.drawPath(path, p);
        p.setColor(0x33000000); c.drawCircle(cxm, cym + bob + U * 0.012f, r + U * 0.016f, p);
        p.setColor(0xFFFFFFFF); c.drawCircle(cxm, cym + bob, r + U * 0.016f, p);
        img(c, media(4), cxm - r, cym - r + bob, r * 2, r * 2, r);
        String circ = (curLine().length() > 0 ? curLine() : title()).toUpperCase(java.util.Locale.ROOT);
        if (in.lyrOn && circ.length() > 0) {
            tp.setTypeface(lyrFace(true)); tp.setTextSize(U * 0.042f * Math.max(0.6f, Math.min(1.6f, in.lyrSize)));
            tp.setColor(lyrCol(0xFF14231A)); tp.setTextAlign(Paint.Align.CENTER);
            path.reset();
            float rr2 = r + U * 0.085f;
            rf.set(cxm - rr2, cym - rr2 + bob, cxm + rr2, cym + rr2 + bob);
            path.addArc(rf, 180f, 180f);
            String shown = ell(circ, (float) (Math.PI * rr2 * 0.96f));
            c.drawTextOnPath(shown, path, 0f, 0f, tp);
        }
        rr(c, W * 0.08f, H * 0.06f, W * 0.84f, U * 0.085f, U * 0.042f, 0xF2FFFFFF);
        txt(c, "\u2315", W * 0.145f, H * 0.06f + U * 0.058f, U * 0.04f, 0xFF5F6B7A, true, Paint.Align.CENTER);
        tp.setTypeface(Typeface.DEFAULT); tp.setTextSize(U * 0.032f);
        txt(c, ell(title() + " \u00B7 " + artist(), W * 0.68f), W * 0.20f, H * 0.06f + U * 0.056f, U * 0.032f, 0xFF33404F, false, Paint.Align.LEFT);
    }

    void scQuick(Canvas c, float prog) {
        img(c, media(5), 0, 0, W, H, 0);
        p.setShader(null); p.setColor(0xFF0B0D12); p.setAlpha(150); c.drawRect(0, 0, W, H, p); p.setAlpha(255);
        txt(c, "09:41", W * 0.08f, H * 0.10f, U * 0.055f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        txt(c, artist(), W * 0.92f, H * 0.10f, U * 0.028f, 0xCCFFFFFF, false, Paint.Align.RIGHT);
        String[][] tiles = {{"Wi-Fi", "\u25CE"}, {"Bluetooth", "\u2726"}, {"Mode pesawat", "\u2708"},
                {"Senter", "\u2600"}, {"Fokus", "\u263E"}, {"Rekam layar", "\u25CF"},
                {"Data seluler", "\u25B2"}, {"Lokasi", "\u25C9"}, {"Hemat baterai", "\u25A4"}};
        float gx = W * 0.07f, gy = H * 0.16f, gw = (W * 0.86f - U * 0.04f) / 3f, gh = U * 0.135f;
        int onCount = 1 + (int) (prog * tiles.length);
        for (int i = 0; i < tiles.length; i++) {
            float tx = gx + (i % 3) * (gw + U * 0.02f), ty = gy + (i / 3) * (gh + U * 0.025f);
            boolean on = i < onCount && i % 3 != 2;
            rr(c, tx, ty, gw, gh, U * 0.035f, on ? acc() : 0xCC2A3140);
            txt(c, tiles[i][1], tx + U * 0.045f, ty + U * 0.062f, U * 0.042f, 0xFFFFFFFF, true, Paint.Align.CENTER);
            tp.setTypeface(Typeface.DEFAULT_BOLD); tp.setTextSize(U * 0.026f);
            txt(c, ell(tiles[i][0], gw - U * 0.03f), tx + U * 0.02f, ty + gh - U * 0.028f, U * 0.026f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        }
        // brightness slider + lyric notification card
        float sy = gy + 3 * (gh + U * 0.025f) + U * 0.02f;
        rr(c, gx, sy, W * 0.86f, U * 0.055f, U * 0.027f, 0xCC2A3140);
        rr(c, gx, sy, W * 0.86f * (0.35f + 0.5f * prog), U * 0.055f, U * 0.027f, 0xFFF2F5FA);
        float ny = sy + U * 0.095f;
        rr(c, gx, ny, W * 0.86f, U * 0.150f, U * 0.035f, 0xE61B2130);
        img(c, media(5), gx + U * 0.03f, ny + U * 0.03f, U * 0.09f, U * 0.09f, U * 0.02f);
        tp.setTypeface(Typeface.DEFAULT_BOLD); tp.setTextSize(U * 0.032f);
        txt(c, ell(title(), W * 0.62f), gx + U * 0.15f, ny + U * 0.058f, U * 0.032f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        tp.setTypeface(lyrFace(false)); tp.setTextSize(U * 0.030f);
        txtLyr(c, ell(curLine().length() > 0 ? curLine() : artist(), W * 0.62f), gx + U * 0.15f, ny + U * 0.105f, U * 0.030f, lyrCol(0xFFB9C4D8), Paint.Align.LEFT);
    }

    void scSocial(Canvas c, float prog) {
        img(c, media(6), 0, 0, W, H, 0);
        grad(c, 0, H * 0.45f, W, H * 0.55f, 0x00000000, 0xCC000000);
        grad(c, 0, 0, W, H * 0.18f, 0x66000000, 0x00000000);
        txt(c, "Mengikuti", W * 0.38f, H * 0.075f, U * 0.032f, 0xAAFFFFFF, true, Paint.Align.CENTER);
        txt(c, "Untuk Kamu", W * 0.60f, H * 0.075f, U * 0.034f, 0xFFFFFFFF, true, Paint.Align.CENTER);
        rr(c, W * 0.545f, H * 0.088f, W * 0.11f, U * 0.008f, U * 0.004f, 0xFFFFFFFF);
        // side actions
        String[][] act = {{"\u2665", "128 rb"}, {"\u25A6", "4.096"}, {"\u21AA", "Bagikan"}};
        for (int i = 0; i < act.length; i++) {
            float ay = H * (0.52f + i * 0.13f);
            p.setShader(null); p.setColor(0x55000000); c.drawCircle(W * 0.905f, ay, U * 0.042f, p);
            txt(c, act[i][0], W * 0.905f, ay + U * 0.020f, U * 0.052f, i == 0 ? 0xFFFF2E4D : 0xFFFFFFFF, true, Paint.Align.CENTER);
            txt(c, act[i][1], W * 0.905f, ay + U * 0.082f, U * 0.024f, 0xFFFFFFFF, true, Paint.Align.CENTER);
        }
        img(c, media(6), W * 0.862f, H * 0.845f, U * 0.086f, U * 0.086f, U * 0.043f);
        txt(c, "@" + artist().replaceAll("\\s+", "").toLowerCase(java.util.Locale.ROOT), W * 0.06f, H * 0.655f, U * 0.036f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        // fullscreen lyric stack: prev / active karaoke / next
        int li = lineIdx();
        float baseY = H * (0.79f + in.lyrY);
        if (line(li - 1).length() > 0) txtLyr(c, ell2(line(li - 1), W * 0.72f, U * 0.034f), W * 0.06f, baseY - U * 0.085f, U * 0.034f, 0x99FFFFFF, Paint.Align.LEFT);
        String cur = curLine();
        if (cur.length() > 0) {
            tp.setTypeface(lyrFace(true));
            float sz = fit(cur, U * 0.056f * Math.max(0.6f, Math.min(1.7f, in.lyrSize)), W * 0.74f, true, false);
            tp.setTypeface(lyrFace(true)); tp.setTextSize(sz);
            java.util.List<String> ls = wrap(cur, W * 0.74f, 2);
            for (int i = 0; i < ls.size(); i++) {
                float ly = baseY + i * sz * 1.18f;
                tp.setTextAlign(Paint.Align.LEFT); tp.setColor(lyrCol(0xFFFFFFFF)); tp.setAlpha(255);
                c.drawText(ls.get(i), W * 0.06f, ly, tp);
                if (i == 0) {
                    int save = c.save();
                    float wLine = tp.measureText(ls.get(i));
                    c.clipRect(W * 0.06f, ly - sz * 1.3f, W * 0.06f + wLine * lineProg(), ly + sz * 0.45f);
                    tp.setColor(acc()); c.drawText(ls.get(i), W * 0.06f, ly, tp);
                    c.restoreToCount(save);
                }
            }
            if (line(li + 1).length() > 0)
                txtLyr(c, ell2(line(li + 1), W * 0.72f, U * 0.034f), W * 0.06f, baseY + ls.size() * sz * 1.18f + U * 0.01f, U * 0.034f, 0x99FFFFFF, Paint.Align.LEFT);
        }
        txt(c, "\u266A " + title() + " \u00B7 " + artist(), W * 0.06f, H * 0.955f, U * 0.028f, 0xFFFFFFFF, false, Paint.Align.LEFT);
        rr(c, 0, H - U * 0.010f, W * (in.dur > 0 ? in.t / (float) in.dur : prog), U * 0.010f, 0, acc());
    }
    String ell2(String s, float maxW, float size) {
        tp.setTypeface(lyrFace(true)); tp.setTextSize(size);
        return ell(s, maxW);
    }

    void scNews(Canvas c, float prog, float scale, float rot) {
        grad(c, 0, 0, W, H, 0xFF3A2E22, 0xFF241B12);
        int save = c.save();
        c.translate(W / 2f, H / 2f); c.scale(scale, scale); c.rotate(rot); c.translate(-W / 2f, -H / 2f);
        float x = W * 0.07f, y = H * 0.055f, w = W * 0.86f, h = H * 0.89f;
        rr(c, x + U * 0.012f, y + U * 0.018f, w, h, U * 0.006f, 0x66000000);
        rr(c, x, y, w, h, U * 0.006f, 0xFFF4EFE3);
        float ix = x + U * 0.045f, iw = w - U * 0.09f;
        txt(c, "THE DAILY", x + w / 2f, y + U * 0.055f, U * 0.024f, 0xFF5A5344, false, Paint.Align.CENTER);
        float ms = fit("The NovarioN Chronicle", U * 0.062f, iw, true, true);
        tp.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD)); tp.setTextSize(ms);
        tp.setColor(0xFF171410); tp.setTextAlign(Paint.Align.CENTER); tp.setAlpha(255);
        c.drawText("The NovarioN Chronicle", x + w / 2f, y + U * 0.125f, tp);
        p.setShader(null); p.setColor(0xFF171410);
        c.drawRect(ix, y + U * 0.150f, ix + iw, y + U * 0.154f, p);
        c.drawRect(ix, y + U * 0.162f, ix + iw, y + U * 0.170f, p);
        txt(c, artist().toUpperCase(java.util.Locale.ROOT) + "  \u00B7  " + title().toUpperCase(java.util.Locale.ROOT),
                x + w / 2f, y + U * 0.205f, U * 0.023f, 0xFF5A5344, true, Paint.Align.CENTER);
        // headline = chorus (typed in like the reference), user override via Teks
        String head = Nv186Pure.headline(in.text, in.lyrOn ? in.lines : null, title());
        int hn = Nv186Pure.typed(head, Math.min(1f, prog * 1.7f));
        String shown = head.substring(0, Math.max(1, hn));
        float hs = fit(head, U * 0.088f, iw, true, true);
        tp.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD)); tp.setTextSize(hs);
        java.util.List<String> hl = wrap(shown, iw, 3);
        float hy = y + U * 0.285f;
        tp.setColor(lyrCol(0xFF171410)); tp.setTextAlign(Paint.Align.CENTER);
        for (String s : hl) { c.drawText(s, x + w / 2f, hy, tp); hy += hs * 1.08f; }
        float py = Math.max(hy + U * 0.01f, y + U * 0.50f);
        float pw = iw * 0.58f, ph = Math.min(U * 0.30f, y + h - py - U * 0.05f);
        if (ph > U * 0.08f) {
            img(c, media(7), ix, py, pw, ph, U * 0.004f);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, U * 0.003f)); p.setColor(0xFF171410);
            rf.set(ix, py, ix + pw, py + ph); c.drawRect(rf, p); p.setStyle(Paint.Style.FILL);
            txt(c, title() + " \u2014 " + artist(), ix, py + ph + U * 0.032f, U * 0.022f, 0xFF5A5344, false, Paint.Align.LEFT);
        }
        // editorial columns: lyric lines + ruled filler
        float colx = ix + pw + U * 0.035f, colw = ix + iw - colx;
        float ly2 = py + U * 0.01f;
        tp.setTypeface(Typeface.create(Typeface.SERIF, Typeface.NORMAL)); tp.setTextSize(U * 0.027f);
        int li = lineIdx();
        for (int k = 0; k < 3 && ly2 < y + h - U * 0.06f; k++) {
            String s = line(li + k);
            if (s.length() == 0) break;
            tp.setTypeface(Typeface.create(Typeface.SERIF, Typeface.NORMAL)); tp.setTextSize(U * 0.027f);
            for (String wl : wrap(s, colw, 3)) {
                if (ly2 > y + h - U * 0.05f) break;
                tp.setColor(0xFF2A2519); tp.setTextAlign(Paint.Align.LEFT); tp.setAlpha(255);
                c.drawText(wl, colx, ly2, tp); ly2 += U * 0.038f;
            }
            ly2 += U * 0.014f;
        }
        p.setColor(0xFFB9AE94);
        for (float fy = ly2; fy < y + h - U * 0.045f; fy += U * 0.026f)
            c.drawRect(colx, fy, colx + colw * (0.72f + 0.28f * Nv152VtPure.rnd(in.seed, (long) fy)), fy + Math.max(1.5f, U * 0.005f), p);
        for (float fy = py + ph + U * 0.055f; fy < y + h - U * 0.045f; fy += U * 0.026f)
            c.drawRect(ix, fy, ix + pw * (0.72f + 0.28f * Nv152VtPure.rnd(in.seed, (long) fy + 9)), fy + Math.max(1.5f, U * 0.005f), p);
        c.restoreToCount(save);
    }

    // ---------------------------------------------------------------- r31 extra scenes (long songs)
    void scCal(Canvas c, float prog) {
        grad(c, 0, 0, W, H, 0xFF1E2432, 0xFF10141F);
        float x = W * 0.07f, y = H * 0.08f, w = W * 0.86f, h = H * 0.76f;
        window(c, x, y, w, h, "Kalender", 0xFF171D2A, 0xFF222A3D, 0xFF9FB0C9);
        txt(c, title(), x + U * 0.05f, y + U * 0.14f, U * 0.045f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        txt(c, artist(), x + U * 0.05f, y + U * 0.19f, U * 0.030f, 0xFF9FB0C9, false, Paint.Align.LEFT);
        String[] dow = {"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"};
        float gx = x + U * 0.05f, gy = y + U * 0.25f, cw = (w - U * 0.10f) / 7f, ch = U * 0.082f;
        int hi = 1 + (int) (prog * 27);
        for (int i = 0; i < 7; i++)
            txt(c, dow[i], gx + cw * (i + 0.5f), gy, U * 0.024f, 0xFF7E8CA6, true, Paint.Align.CENTER);
        for (int dnum = 1; dnum <= 28; dnum++) {
            int col = (dnum + 2) % 7, row = (dnum + 2) / 7;
            float cxm = gx + cw * (col + 0.5f), cym = gy + U * 0.045f + row * ch;
            if (dnum == hi) { p.setShader(null); p.setColor(acc()); c.drawCircle(cxm, cym, U * 0.034f, p); }
            txt(c, String.valueOf(dnum), cxm, cym + U * 0.011f, U * 0.030f,
                    dnum == hi ? 0xFFFFFFFF : 0xFFC9D2E0, dnum == hi, Paint.Align.CENTER);
        }
        float ey = gy + U * 0.045f + 5 * ch + U * 0.02f;
        rr(c, gx, ey, w - U * 0.10f, U * 0.105f, U * 0.02f, 0xFF202839);
        rr(c, gx, ey, U * 0.012f, U * 0.105f, U * 0.006f, acc());
        img(c, media(9), gx + U * 0.03f, ey + U * 0.018f, U * 0.07f, U * 0.07f, U * 0.014f);
        tp.setTypeface(lyrFace(true)); tp.setTextSize(U * 0.032f);
        txtLyr(c, ell(curLine().length() > 0 ? curLine() : title(), w - U * 0.26f),
                gx + U * 0.13f, ey + U * 0.048f, U * 0.032f, lyrCol(0xFFFFFFFF), Paint.Align.LEFT);
        txt(c, "09:41 \u00B7 " + artist(), gx + U * 0.13f, ey + U * 0.085f, U * 0.025f, 0xFF8FA0BC, false, Paint.Align.LEFT);
        taskbar(c);
    }

    void scNotes(Canvas c, float prog) {
        grad(c, 0, 0, W, H, 0xFF2A2418, 0xFF171208);
        float x = W * 0.08f, y = H * 0.07f, w = W * 0.84f, h = H * 0.82f;
        rr(c, x + U * 0.01f, y + U * 0.016f, w, h, U * 0.02f, 0x66000000);
        rr(c, x, y, w, h, U * 0.02f, 0xFFF7F0DC);
        rr(c, x, y, w, U * 0.09f, U * 0.02f, 0xFFF2C94C);
        txt(c, "Catatan", x + U * 0.05f, y + U * 0.062f, U * 0.042f, 0xFF3A2E12, true, Paint.Align.LEFT);
        txt(c, "\u266A", x + w - U * 0.06f, y + U * 0.062f, U * 0.042f, 0xFF3A2E12, true, Paint.Align.CENTER);
        float ly = y + U * 0.17f;
        tp.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD)); tp.setTextSize(U * 0.040f);
        txt(c, ell(title(), w - U * 0.1f), x + U * 0.05f, ly, U * 0.040f, 0xFF2A2519, true, Paint.Align.LEFT);
        ly += U * 0.075f;
        int li = lineIdx();
        for (int k = 0; k < 5; k++) {
            String s = line(li + k - 1);
            if (k == 1) s = curLine();
            float ry = ly + k * U * 0.105f;
            p.setShader(null); p.setColor(0xFFD8CDA8);
            c.drawRect(x + U * 0.05f, ry + U * 0.022f, x + w - U * 0.05f, ry + U * 0.022f + Math.max(1.5f, U * 0.003f), p);
            if (s.length() == 0) s = k % 2 == 0 ? title() : artist() + " \u00B7 NovarioN";   // no-lyric fallback
            String shown = k == 1 ? s.substring(0, Nv186Pure.typed(s, Math.min(1f, prog * 1.7f))) : s;
            tp.setTypeface(lyrFace(k == 1)); tp.setTextSize(U * (k == 1 ? 0.038f : 0.032f));
            txtLyr(c, ell(shown, w - U * 0.12f), x + U * 0.05f, ry, U * (k == 1 ? 0.038f : 0.032f),
                    k == 1 ? lyrCol(0xFF8A5A00) : 0xFF6B6046, Paint.Align.LEFT);
        }
        img(c, media(10), x + w - U * 0.27f, y + h - U * 0.25f, U * 0.20f, U * 0.20f, U * 0.02f);
        txt(c, artist(), x + U * 0.05f, y + h - U * 0.05f, U * 0.028f, 0xFF8A7A52, false, Paint.Align.LEFT);
    }

    void scWeather(Canvas c, float prog) {
        grad(c, 0, 0, W, H, 0xFF2E6FB8, 0xFF173A63);
        float sunX = W * (0.22f + 0.5f * prog), sunY = H * (0.30f - 0.14f * (float) Math.sin(prog * Math.PI));
        p.setShader(null); p.setColor(0x33FFD76A); c.drawCircle(sunX, sunY, U * 0.16f, p);
        p.setColor(0xFFFFD76A); c.drawCircle(sunX, sunY, U * 0.085f, p);
        for (int i = 0; i < 4; i++) {
            float cxm = W * ((0.15f + i * 0.27f + prog * 0.05f) % 1.05f), cym = H * (0.16f + (i % 2) * 0.13f);
            p.setColor(0xE6FFFFFF);
            c.drawCircle(cxm, cym, U * 0.055f, p); c.drawCircle(cxm + U * 0.06f, cym + U * 0.01f, U * 0.042f, p);
            c.drawCircle(cxm - U * 0.06f, cym + U * 0.012f, U * 0.040f, p);
        }
        txt(c, artist(), W / 2f, H * 0.40f, U * 0.042f, 0xFFFFFFFF, true, Paint.Align.CENTER);
        txt(c, (24 + (int) (prog * 5)) + "\u00B0", W / 2f, H * 0.53f, U * 0.16f, 0xFFFFFFFF, false, Paint.Align.CENTER);
        karaoke(c, curLine(), W / 2f, H * 0.60f, U * 0.042f, lyrCol(0xFFFFFFFF), W * 0.86f);
        float gy = H * 0.68f;
        rr(c, W * 0.07f, gy, W * 0.86f, U * 0.20f, U * 0.035f, 0x55FFFFFF);
        for (int i = 0; i < 6; i++) {
            float cxm = W * (0.15f + i * 0.14f);
            txt(c, (9 + i) + ":00", cxm, gy + U * 0.05f, U * 0.026f, 0xE6FFFFFF, false, Paint.Align.CENTER);
            txt(c, i % 3 == 2 ? "\u2601" : "\u2600", cxm, gy + U * 0.11f, U * 0.042f, 0xFFFFD76A, true, Paint.Align.CENTER);
            txt(c, (25 + (i * 7) % 5) + "\u00B0", cxm, gy + U * 0.165f, U * 0.030f, 0xFFFFFFFF, true, Paint.Align.CENTER);
        }
        img(c, media(11), W * 0.07f, H * 0.06f, U * 0.11f, U * 0.11f, U * 0.055f);
        txt(c, title(), W * 0.93f, H * 0.10f, U * 0.030f, 0xFFFFFFFF, true, Paint.Align.RIGHT);
    }

    void scChat(Canvas c, float prog) {
        grad(c, 0, 0, W, H, 0xFF0E1A16, 0xFF081210);
        float x = W * 0.06f, y = H * 0.06f, w = W * 0.88f, h = H * 0.84f;
        window(c, x, y, w, h, artist(), 0xFF12211C, 0xFF1B2E27, 0xFF9FC4B4);
        img(c, media(12), x + U * 0.04f, y + U * 0.075f, U * 0.075f, U * 0.075f, U * 0.037f);
        txt(c, artist(), x + U * 0.14f, y + U * 0.11f, U * 0.034f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        txt(c, "online \u00B7 " + title(), x + U * 0.14f, y + U * 0.148f, U * 0.026f, 0xFF7FB89E, false, Paint.Align.LEFT);
        int li = lineIdx();
        int shown = 2 + (int) (prog * 4);
        rr(c, x + w / 2f - U * 0.09f, y + U * 0.185f, U * 0.18f, U * 0.045f, U * 0.022f, 0xFF1B2E27);
        txt(c, "Hari ini", x + w / 2f, y + U * 0.217f, U * 0.024f, 0xFF9FC4B4, false, Paint.Align.CENTER);
        float by = y + U * 0.26f;
        for (int k = 0; k < 5 && k < shown; k++) {
            String s = line(li + k - 1);
            if (s.length() == 0) s = k == 1 ? curLine() : title();
            if (s.length() == 0) continue;
            boolean mine = k % 2 == 1;
            tp.setTypeface(lyrFace(mine)); tp.setTextSize(U * 0.033f);
            java.util.List<String> ls = wrap(s, w * 0.58f, 2);
            float bw = 0;
            for (String t : ls) bw = Math.max(bw, tp.measureText(t));
            bw += U * 0.055f;
            float bh = ls.size() * U * 0.046f + U * 0.045f;
            float bx = mine ? x + w - U * 0.04f - bw : x + U * 0.04f;
            rr(c, bx, by, bw, bh, U * 0.028f, mine ? 0xFF1F7A5C : 0xFF22312B);
            for (int j = 0; j < ls.size(); j++)
                txtLyr(c, ls.get(j), bx + U * 0.028f, by + U * 0.045f + j * U * 0.046f, U * 0.033f,
                        mine && k == 1 ? lyrCol(0xFFFFFFFF) : 0xFFE8F2EC, Paint.Align.LEFT);
            by += bh + U * 0.035f;
        }
        float iy = y + h - U * 0.105f;
        rr(c, x + U * 0.04f, iy, w - U * 0.16f, U * 0.075f, U * 0.037f, 0xFF22312B);
        txt(c, "Pesan\u2026", x + U * 0.08f, iy + U * 0.05f, U * 0.030f, 0xFF8FA89A, false, Paint.Align.LEFT);
        p.setShader(null); p.setColor(acc()); c.drawCircle(x + w - U * 0.065f, iy + U * 0.037f, U * 0.037f, p);
        txt(c, "\u25B6", x + w - U * 0.065f, iy + U * 0.052f, U * 0.034f, 0xFFFFFFFF, true, Paint.Align.CENTER);
    }

    void scGallery(Canvas c, float prog) {
        grad(c, 0, 0, W, H, 0xFF141824, 0xFF0B0D12);
        txt(c, "Galeri", W * 0.07f, H * 0.10f, U * 0.052f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        txt(c, title() + " \u00B7 " + artist(), W * 0.07f, H * 0.145f, U * 0.028f, 0xFF8FA0BC, false, Paint.Align.LEFT);
        int cols = 3, rows = 3;
        float gx = W * 0.07f, gy = H * 0.19f, gw = (W * 0.86f - U * 0.04f) / cols, gh = U * 0.20f;
        int hi = (int) (prog * cols * rows) % (cols * rows);
        for (int i = 0; i < cols * rows; i++) {
            float tx = gx + (i % cols) * (gw + U * 0.02f), ty = gy + (i / cols) * (gh + U * 0.02f);
            Bitmap b = in.a != null && in.a.length > 0 ? in.a[(i + occ) % in.a.length] : media(13);
            img(c, b, tx, ty, gw, gh, U * 0.016f);
            if (i == hi) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(U * 0.008f); p.setColor(acc()); p.setShader(null);
                rf.set(tx, ty, tx + gw, ty + gh); c.drawRoundRect(rf, U * 0.016f, U * 0.016f, p);
                p.setStyle(Paint.Style.FILL);
            }
        }
        // r32: lyric as the gallery caption bar inside the grid, not below it
        rr(c, W * 0.07f, H * 0.885f, W * 0.86f, U * 0.062f, U * 0.018f, 0xE61B2130);
        tp.setTypeface(lyrFace(true)); tp.setTextSize(U * 0.032f);
        txtLyr(c, ell(curLine().length() > 0 ? curLine() : title(), W * 0.76f), W * 0.11f, H * 0.885f + U * 0.042f, U * 0.032f, lyrCol(0xFFFFFFFF), Paint.Align.LEFT);
    }

    void scMag(Canvas c, float prog) {
        grad(c, 0, 0, W, H, 0xFF33261A, 0xFF1D140C);
        float x = W * 0.05f, y = H * 0.08f, w = W * 0.90f, h = H * 0.80f;
        rr(c, x + U * 0.01f, y + U * 0.018f, w, h, U * 0.008f, 0x77000000);
        rr(c, x, y, w / 2f, h, U * 0.008f, 0xFFF6F1E4);
        rr(c, x + w / 2f, y, w / 2f, h, U * 0.008f, 0xFFEEE5D2);
        p.setShader(null); p.setColor(0xFFCBBFA0); c.drawRect(x + w / 2f - U * 0.004f, y, x + w / 2f + U * 0.004f, y + h, p);
        img(c, media(14), x + U * 0.03f, y + U * 0.03f, w / 2f - U * 0.06f, h * 0.52f, U * 0.006f);
        txt(c, artist().toUpperCase(java.util.Locale.ROOT), x + U * 0.03f, y + h * 0.60f, U * 0.026f, 0xFF8A6A3A, true, Paint.Align.LEFT);
        tp.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD)); tp.setTextSize(U * 0.042f);
        java.util.List<String> tl = wrap(title(), w / 2f - U * 0.06f, 2);
        float ty = y + h * 0.66f;
        for (String t : tl) { txt(c, t, x + U * 0.03f, ty, U * 0.042f, 0xFF1D1810, true, Paint.Align.LEFT); ty += U * 0.055f; }
        float rx = x + w / 2f + U * 0.035f, rw = w / 2f - U * 0.07f;
        String head = Nv186Pure.headline(in.text, in.lyrOn ? in.lines : null, title());
        int hn = Nv186Pure.typed(head, Math.min(1f, prog * 2.2f));
        tp.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD)); tp.setTextSize(U * 0.046f);
        java.util.List<String> hl = wrap(head.substring(0, Math.max(1, hn)), rw, 3);
        float hy = y + U * 0.11f;
        for (String t : hl) {
            tp.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD)); tp.setTextSize(U * 0.046f);
            tp.setColor(lyrCol(0xFF1D1810)); tp.setTextAlign(Paint.Align.LEFT); tp.setAlpha(255);
            c.drawText(t, rx, hy, tp); hy += U * 0.058f;
        }
        int li = lineIdx();
        float ly = hy + U * 0.03f;
        for (int k = 0; k < 3 && ly < y + h - U * 0.08f; k++) {
            String s = line(li + k);
            if (s.length() == 0) break;
            tp.setTypeface(Typeface.create(Typeface.SERIF, Typeface.NORMAL)); tp.setTextSize(U * 0.029f);
            for (String t : wrap(s, rw, 3)) {
                if (ly > y + h - U * 0.06f) break;
                txt(c, t, rx, ly, U * 0.029f, 0xFF3A3226, false, Paint.Align.LEFT); ly += U * 0.042f;
            }
            ly += U * 0.02f;
        }
        p.setColor(0xFFB9AE94);
        for (float fy = ly; fy < y + h - U * 0.05f; fy += U * 0.028f)
            c.drawRect(rx, fy, rx + rw * (0.7f + 0.3f * Nv152VtPure.rnd(in.seed, (long) fy)), fy + Math.max(1.5f, U * 0.005f), p);
        txt(c, "NovarioN Magazine", W / 2f, H * 0.94f, U * 0.028f, 0xFFD8C9A8, true, Paint.Align.CENTER);
    }

    void scTicket(Canvas c, float prog) {
        grad(c, 0, 0, W, H, 0xFF1B2436, 0xFF0D1220);
        float x = W * 0.09f, y = H * 0.14f, w = W * 0.82f, h = H * 0.66f;
        int save = c.save();
        c.translate(W / 2f, H / 2f); c.rotate(-2f + 4f * Nv186Pure.ease(prog)); c.translate(-W / 2f, -H / 2f);
        rr(c, x + U * 0.012f, y + U * 0.02f, w, h, U * 0.03f, 0x66000000);
        rr(c, x, y, w, h, U * 0.03f, 0xFFF8F4E8);
        img(c, media(15), x, y, w, h * 0.42f, U * 0.03f);
        p.setShader(null); p.setColor(0x55000000); c.drawRect(x, y + h * 0.30f, x + w, y + h * 0.42f, p);
        tp.setTypeface(Typeface.DEFAULT_BOLD); tp.setTextSize(U * 0.044f);
        txt(c, ell(title(), w - U * 0.1f), x + U * 0.05f, y + h * 0.385f, U * 0.044f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        txt(c, artist() + " \u00B7 LIVE", x + U * 0.05f, y + h * 0.50f, U * 0.032f, 0xFF5A5344, true, Paint.Align.LEFT);
        karaoke(c, curLine(), x + w / 2f, y + h * 0.60f, U * 0.038f, lyrCol(0xFF1D1810), w * 0.88f);
        // perforation + barcode
        float py = y + h * 0.70f;
        p.setColor(0xFF1B2436);
        c.drawCircle(x, py, U * 0.028f, p); c.drawCircle(x + w, py, U * 0.028f, p);
        p.setColor(0xFFB9AE94);
        for (float dx = x + U * 0.05f; dx < x + w - U * 0.05f; dx += U * 0.035f)
            c.drawRect(dx, py - U * 0.003f, dx + U * 0.018f, py + U * 0.003f, p);
        float bx = x + U * 0.08f;
        p.setColor(0xFF171410);
        for (int i = 0; i < 42; i++) {
            float bw = U * (0.004f + 0.010f * Nv152VtPure.rnd(in.seed, i * 3L));
            if (i % 3 != 2) c.drawRect(bx, y + h * 0.78f, bx + bw, y + h * 0.92f, p);
            bx += bw + U * 0.008f;
            if (bx > x + w - U * 0.08f) break;
        }
        txt(c, "NV-" + (1000 + (int) (Nv152VtPure.rnd(in.seed, 7) * 9000)), x + w - U * 0.05f, y + h * 0.90f,
                U * 0.028f, 0xFF5A5344, true, Paint.Align.RIGHT);
        c.restoreToCount(save);
        taskbar(c);
    }

    void scSticky(Canvas c, float prog) {
        img(c, media(16), 0, 0, W, H, 0);
        p.setShader(null); p.setColor(0xFF14100A); p.setAlpha(120); c.drawRect(0, 0, W, H, p); p.setAlpha(255);
        int[] cols = {0xFFFFE066, 0xFFFFB3C7, 0xFFA8E6CF, 0xFFA8D8FF, 0xFFFFD3A8, 0xFFE2C6FF};
        String cur = curLine().length() > 0 ? curLine() : title();
        String nxt = line(lineIdx() + 1);
        String[] words = (cur + (nxt.length() > 0 ? " " + nxt : " " + title())).split("\\s+");
        int n = Math.min(6, Math.max(1, words.length));
        int shown = Math.min(n, 2 + (int) (prog * n));
        for (int i = 0; i < n && i < shown; i++) {
            float nx = W * (0.07f + (i % 3) * 0.305f), ny = H * (0.12f + (i / 3) * 0.36f);
            float nw = W * 0.275f, nh = U * 0.30f;
            int save = c.save();
            c.translate(nx + nw / 2f, ny + nh / 2f);
            c.rotate((Nv152VtPure.rnd(in.seed, i * 11L) - 0.5f) * 10f);
            c.translate(-nw / 2f, -nh / 2f);
            rr(c, U * 0.008f, U * 0.012f, nw, nh, U * 0.01f, 0x55000000);
            rr(c, 0, 0, nw, nh, U * 0.01f, cols[i % cols.length]);
            p.setShader(null); p.setColor(0x33000000); c.drawRect(0, 0, nw, U * 0.035f, p);
            tp.setTypeface(lyrFace(true));
            float sz = fit(words[i], U * 0.052f, nw - U * 0.04f, true, false);
            txtLyr(c, words[i], nw / 2f, nh * 0.58f, sz, lyrCol(0xFF2A2519), Paint.Align.CENTER);
            c.restoreToCount(save);
        }
        txt(c, title() + " \u00B7 " + artist(), W / 2f, H * 0.92f, U * 0.034f, 0xFFFFFFFF, true, Paint.Align.CENTER);
    }

    void scBrowser(Canvas c, float prog) {
        grad(c, 0, 0, W, H, 0xFF20242E, 0xFF101218);
        float x = W * 0.05f, y = H * 0.07f, w = W * 0.90f, h = H * 0.80f;
        window(c, x, y, w, h, "novarion.app", 0xFF1C2029, 0xFF262B38, 0xFF9AA6BC);
        String[] tabs = {title(), artist(), "Lirik"};
        float tw = (w - U * 0.16f) / 3f;
        for (int i = 0; i < 3; i++) {
            float tx = x + U * 0.04f + i * (tw + U * 0.02f);
            rr(c, tx, y + U * 0.07f, tw, U * 0.055f, U * 0.014f, i == 0 ? 0xFF2E3648 : 0xFF222836);
            tp.setTypeface(Typeface.DEFAULT); tp.setTextSize(U * 0.026f);
            txt(c, ell(tabs[i], tw - U * 0.05f), tx + U * 0.025f, y + U * 0.107f, U * 0.026f,
                    i == 0 ? 0xFFFFFFFF : 0xFF8FA0BC, i == 0, Paint.Align.LEFT);
        }
        float ay = y + U * 0.145f;
        rr(c, x + U * 0.04f, ay, w - U * 0.08f, U * 0.065f, U * 0.032f, 0xFF12161F);
        txt(c, "\uD83D\uDD12 novarion.app/lirik", x + U * 0.08f, ay + U * 0.044f, U * 0.028f, 0xFFB9C4D8, false, Paint.Align.LEFT);
        float py = ay + U * 0.11f;
        img(c, media(17), x + U * 0.04f, py, w - U * 0.08f, U * 0.28f, U * 0.02f);
        p.setShader(null); p.setColor(0x66000000); c.drawRect(x + U * 0.04f, py + U * 0.19f, x + w - U * 0.04f, py + U * 0.28f, p);
        tp.setTypeface(Typeface.DEFAULT_BOLD); tp.setTextSize(U * 0.042f);
        txt(c, ell(title(), w - U * 0.16f), x + U * 0.08f, py + U * 0.245f, U * 0.042f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        float ly = py + U * 0.35f;
        int li = lineIdx();
        int shown = 2 + (int) (prog * 3);
        for (int k = 0; k < 4 && k < shown; k++) {
            String s = line(li + k);
            if (s.length() == 0) s = k == 0 ? curLine() : "";
            if (s.length() == 0) continue;
            tp.setTypeface(lyrFace(k == 0)); tp.setTextSize(U * 0.034f);
            txtLyr(c, ell(s, w - U * 0.14f), x + U * 0.06f, ly + k * U * 0.07f, U * 0.034f,
                    k == 0 ? lyrCol(0xFFFFFFFF) : 0xFF8FA0BC, Paint.Align.LEFT);
        }
        p.setShader(null); p.setColor(0xFF2A3348);
        for (int k = 0; k < 3; k++) {
            float sy = ly + U * (0.26f + k * 0.05f);
            if (sy < y + h - U * 0.16f)
                c.drawRect(x + U * 0.06f, sy, x + U * 0.06f + (w - U * 0.16f) * (0.65f + 0.3f * Nv152VtPure.rnd(in.seed, k * 17L)), sy + U * 0.016f, p);
        }
        rr(c, x + U * 0.06f, y + h - U * 0.11f, w - U * 0.12f, U * 0.012f, U * 0.006f, 0xFF2A3348);
        rr(c, x + U * 0.06f, y + h - U * 0.11f, (w - U * 0.12f) * prog, U * 0.012f, U * 0.006f, acc());
        taskbar(c);
    }

    void scOutro(Canvas c, float prog) {
        // wood table
        grad(c, 0, 0, W, H, 0xFF6B4A2E, 0xFF3E2A18);
        for (int i = 0; i < 6; i++) {
            float py = H * i / 6f;
            p.setShader(null); p.setColor(i % 2 == 0 ? 0x14000000 : 0x10FFFFFF);
            c.drawRect(0, py, W, py + H / 6f, p);
            p.setColor(0x55000000); c.drawRect(0, py, W, py + Math.max(2f, U * 0.004f), p);
            for (int g = 0; g < 5; g++) {
                float gy = py + H / 6f * (0.15f + 0.18f * g) + (Nv152VtPure.rnd(in.seed, i * 31L + g) - 0.5f) * U * 0.02f;
                p.setColor(0x22000000);
                c.drawRect(0, gy, W, gy + Math.max(1f, U * 0.0025f), p);
            }
        }
        float e = Nv186Pure.ease(prog);
        float scale = 1.06f - 0.44f * e;   // r32: reference pulls far back on the wood table
        float rot = -4.5f * e;
        // newspaper drawn at full size then scaled by scNews' own transform over the table:
        // scNews paints its own backdrop, so draw it scaled inside a clip of the paper area.
        int save = c.save();
        c.translate(W / 2f, H / 2f); c.scale(scale, scale); c.rotate(rot); c.translate(-W / 2f, -H / 2f);
        scNewsPaperOnly(c, 1f);
        c.restoreToCount(save);
    }

    /** Newspaper page only (no backdrop) for the outro; prog=1 = headline complete. */
    void scNewsPaperOnly(Canvas c, float prog) {
        float x = W * 0.07f, y = H * 0.055f, w = W * 0.86f, h = H * 0.89f;
        rr(c, x + U * 0.014f, y + U * 0.022f, w, h, U * 0.006f, 0x77000000);
        int save = c.save();
        c.clipRect(x, y, x + w, y + h);
        // reuse the news scene drawing but skip its backdrop by overpainting is wasteful;
        // draw the page via scNews with identity transform after clearing backdrop area:
        scNews(c, prog, 1f, 0f);
        c.restoreToCount(save);
    }
}
