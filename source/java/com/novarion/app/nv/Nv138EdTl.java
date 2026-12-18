package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import java.util.List;

/**
 * NovarioN 1.01 (vc38) task 3: timeline of the merged "Video" editor (own NovarioN drawing, rounded blocks, theme colours).
 * Playhead fixed in the middle; drag sideways = scrub the preview, pinch = zoom, tap = open the matching tool.
 *   ruler (mm:ss)
 *   moments track  : one block per song moment (cover + title, width = its length in the video) + [+]
 *   audio track    : sung segment (waveform) + instrumental bed when on  ·  "+ Tambahkan lagu"
 *   text track     : Lirik / Judul & artis / teks  ·  "+ Tambahkan teks"
 *   overlay track  : background + photo / video layers  ·  "+ Tambahkan overlay"
 */
final class Nv138EdTl extends View {
    static {
        Nv105T.p("tl138_add_song", "Add song", "Tambahkan lagu", "Ajouter un titre", "Dal hozzáadása", "曲を追加", "新增歌曲");
        Nv105T.p("tl138_add_text", "Add text", "Tambahkan teks", "Ajouter du texte", "Szöveg hozzáadása", "テキストを追加", "新增文字");
        Nv105T.p("tl138_add_ov", "Add overlay", "Tambahkan overlay", "Ajouter une superposition", "Rátét hozzáadása", "オーバーレイを追加", "新增疊加");
        Nv105T.p("tl138_bed", "Instrumental", "Instrumen", "Instrumental", "Instrumentális", "インスト", "伴奏");
        Nv105T.p("tl138_hint", "Drag the timeline to look through the video · pinch to zoom · tap a track to edit it",
                "Geser timeline untuk melihat isi video · cubit untuk zoom · ketuk trek untuk mengeditnya",
                "Faites glisser la timeline · pincez pour zoomer · touchez une piste pour la modifier",
                "Húzd az idősávot · csippentéssel nagyítás · koppints egy sávra a szerkesztéshez",
                "タイムラインをドラッグして確認・ピンチでズーム・トラックをタップで編集",
                "拖曳時間軸瀏覽影片 · 兩指縮放 · 點選軌道進行編輯");
    }

    interface Host {
        List<Nv122.Clip> clips();
        long span();
        long now();
        boolean playing();
        void scrub(long t);
        void tapClip(int i);
        void tapAdd();
        void tapAudio(int i);
        void tapText();
        void tapOverlay();
        String[] texts();      // labels of the text items (may be empty)
        String[] overlays();   // labels of background + layers
        int selected();        // selected clip index or -1
    }

    final Host h; final Nv120.Th th; final float D;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF r = new RectF();
    float pps;          // pixels per second
    long scrollT;       // time under the playhead while not playing
    final GestureDetector gd; final ScaleGestureDetector sg;
    // hit rectangles (rebuilt every draw)
    final java.util.ArrayList<RectF> clipR = new java.util.ArrayList<RectF>();
    final RectF addR = new RectF(), audioAddR = new RectF(), textAddR = new RectF(), ovAddR = new RectF();
    float yClip, yAudio, yText, yOv, rowH, clipH;
    // r5-vid: own timed-layer lanes (text + overlay layers) and vertical scroll of the track area
    Nv156VidTl vl; float vy, contentH, topH;

    Nv138EdTl(Context c, Nv120.Th th, Host host) {
        super(c);
        this.h = host; this.th = th;
        D = c.getResources().getDisplayMetrics().density;
        pps = 46 * D;
        tp.setTextSize(12 * D);
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                if (Math.abs(dx) < Math.abs(dy) * 0.6f) { // r5-vid: vertical drag scrolls the lanes
                    float mx = Math.max(0, contentH - getHeight());
                    float ny = Math.max(0, Math.min(mx, vy + dy));
                    if (ny != vy) { vy = ny; invalidate(); getParent().requestDisallowInterceptTouchEvent(true); return true; }
                    return false;
                }
                long t = Math.max(0, Math.min(h.span(), scrollT + Math.round(dx / pps * 1000)));
                if (t != scrollT) { scrollT = t; h.scrub(t); invalidate(); }
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            }
            @Override public boolean onSingleTapUp(MotionEvent e) { tap(e.getX(), e.getY() + (e.getY() > topH ? vy : 0)); return true; } // r5-vid: + vy
        });
        sg = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                pps = Math.max(12 * D, Math.min(160 * D, pps * d.getScaleFactor()));
                invalidate();
                return true;
            }
        });
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (vl != null && e.getPointerCount() == 1 && vl.touch(e)) return true; // r5-vid: trim / move the selected layer
        sg.onTouchEvent(e);
        if (!sg.isInProgress()) gd.onTouchEvent(e);
        return true;
    }

    long headT() { return h.playing() ? h.now() : scrollT; }
    float x(long t, float W) { return W / 2f + (t - headT()) / 1000f * pps; }

    void tap(float x, float y) {
        if (vl != null && vl.tap(x, y)) return; // r5-vid
        for (int i = 0; i < clipR.size(); i++) if (clipR.get(i).contains(x, y)) { h.tapClip(i); return; }
        if (addR.contains(x, y)) { h.tapAdd(); return; }
        if (audioAddR.contains(x, y)) { h.tapAdd(); return; }
        if (textAddR.contains(x, y)) { h.tapText(); return; }
        if (ovAddR.contains(x, y)) { h.tapOverlay(); return; }
        if (y >= yAudio && y < yAudio + rowH) {
            List<Nv122.Clip> cl = h.clips();
            long T = headT() + Math.round((x - getWidth() / 2f) / pps * 1000);
            int k = Nv122.clipAt(cl, Math.max(0, T));
            h.tapAudio(k); return;
        }
        if (y >= yText && y < yText + rowH) { h.tapText(); return; }
        if (y >= yOv && y < yOv + rowH) { h.tapOverlay(); }
    }

    static String mmss(long ms) { long s = Math.max(0, ms) / 1000; return String.format(java.util.Locale.ROOT, "%02d:%02d", s / 60, s % 60); }

    @Override protected void onDraw(Canvas c) {
        float W = getWidth(), H = getHeight();
        if (W <= 0 || H <= 0) return;
        List<Nv122.Clip> cl = h.clips();
        long span = Math.max(1, h.span());
        int fg = th.fg, fg2 = th.fg2, acc = th.acc | 0xFF000000;
        int card = Nv120.mix(th.bg, th.card, 0.9f);
        float top = 8 * D;
        // ruler
        tp.setColor(fg2); tp.setTextSize(11 * D); tp.setFakeBoldText(false);
        float step = pps >= 70 * D ? 1 : pps >= 30 * D ? 2 : pps >= 16 * D ? 5 : 10;   // seconds between labels
        long head = headT();
        long first = Math.max(0, (long) ((head / 1000f - W / 2f / pps) / step) - 1);
        for (long k = first; ; k++) {
            float tS = k * step;
            float xx = x(Math.round(tS * 1000), W);
            if (xx > W + 40 * D) break;
            if (tS * 1000 > span + step * 1000) break;
            if (xx < -40 * D) continue;
            String lb = mmss(Math.round(tS * 1000));
            c.drawText(lb, xx - tp.measureText(lb) / 2, top + 11 * D, tp);
            p.setColor(fg2); p.setStyle(Paint.Style.FILL);
            c.drawCircle(xx + step * pps / 2f, top + 7 * D, 1.4f * D, p);
        }
        rowH = 34 * D; clipH = 54 * D;
        yClip = top + 22 * D; yAudio = yClip + clipH + 8 * D; yText = yAudio + rowH + 6 * D; yOv = yText + rowH + 6 * D;
        // r5-vid: the tracks scroll vertically under the fixed ruler; own text lanes push the overlay row down
        topH = top + 16 * D;
        float txLanes = vl == null ? 0 : vl.lanesH(true), ovLanes = vl == null ? 0 : vl.lanesH(false);
        yOv += txLanes;
        contentH = yOv + rowH + ovLanes + 28 * D;
        vy = Math.max(0, Math.min(vy, contentH - H));
        int vsave = c.save();
        c.clipRect(0, topH - 4 * D, W, H);
        c.translate(0, -vy);
        // moments track
        clipR.clear();
        float endX = x(0, W);
        int sel = h.selected();
        for (int i = 0; i < cl.size(); i++) {
            Nv122.Clip k = cl.get(i);
            long o = Nv122.offset(cl, i);
            float x0 = x(o, W) + (i > 0 ? Nv122.XF / 1000f * pps / 2f : 0), x1 = x(o + k.out(), W) - (i < cl.size() - 1 ? Nv122.XF / 1000f * pps / 2f : 0);
            x1 = Math.max(x0 + 8 * D, x1 - 2 * D);
            RectF b = new RectF(x0, yClip, x1, yClip + clipH);
            clipR.add(b);
            endX = Math.max(endX, x1);
            if (x1 < 0 || x0 > W) continue;
            p.setStyle(Paint.Style.FILL); p.setColor(card);
            c.drawRoundRect(b, 10 * D, 10 * D, p);
            c.save(); c.clipRect(b);
            Bitmap cv = k.cover;
            float tx = x0 + 8 * D;
            if (cv != null && !cv.isRecycled()) {
                float s = clipH - 10 * D;
                RectF cr = new RectF(x0 + 5 * D, yClip + 5 * D, x0 + 5 * D + s, yClip + 5 * D + s);
                c.drawBitmap(cv, null, cr, null);
                tx = cr.right + 6 * D;
            }
            tp.setColor(Nv120.on(card)); tp.setTextSize(12 * D); tp.setFakeBoldText(true);
            c.drawText(ell(k.s.title == null ? k.s.id : k.s.title, x1 - tx - 4 * D), tx, yClip + 22 * D, tp);
            tp.setFakeBoldText(false); tp.setColor(Nv120.on2(card)); tp.setTextSize(11 * D);
            c.drawText(mmss(k.out()) + (k.failed ? "  !" : k.ready ? "" : "  …"), tx, yClip + 39 * D, tp);
            c.restore();
            if (i == sel) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * D); p.setColor(acc); c.drawRoundRect(b, 10 * D, 10 * D, p); }
        }
        // [+] after the last moment
        float ax = Math.max(endX + 8 * D, cl.isEmpty() ? W / 2f - 22 * D : endX + 8 * D);
        addR.set(ax, yClip + 6 * D, ax + 42 * D, yClip + clipH - 6 * D);
        p.setStyle(Paint.Style.FILL); p.setColor(Nv120.mix(th.bg, acc, 0.18f));
        c.drawRoundRect(addR, 10 * D, 10 * D, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * D); p.setColor(acc);
        float cx = addR.centerX(), cy = addR.centerY();
        c.drawLine(cx - 8 * D, cy, cx + 8 * D, cy, p); c.drawLine(cx, cy - 8 * D, cx, cy + 8 * D, p);

        // audio track: sung segments + instrumental bed
        float aEnd = x(0, W);
        for (int i = 0; i < cl.size(); i++) {
            Nv122.Clip k = cl.get(i);
            long o = Nv122.offset(cl, i);
            float x0 = x(o, W), x1 = x(o + k.out(), W);
            if (k.bed.on) {
                long be = 0;
                try { be = Nv122Snd.bedEnd(cl, i); } catch (Throwable ignored) {}
                float bx1 = x(Math.max(o + k.out(), be), W);
                r.set(x0, yAudio + rowH * 0.55f, bx1, yAudio + rowH - 2 * D);
                p.setStyle(Paint.Style.FILL); p.setColor(Nv120.mix(th.bg, 0xFF3EA6FF, 0.45f));
                c.drawRoundRect(r, 6 * D, 6 * D, p);
                tp.setColor(0xFFFFFFFF); tp.setTextSize(9.5f * D);
                c.drawText(ell(Nv105T.t("tl138_bed"), r.width() - 6 * D), r.left + 4 * D, r.bottom - 3.5f * D, tp);
                aEnd = Math.max(aEnd, bx1);
            }
            float yb = k.bed.on ? yAudio + rowH * 0.5f : yAudio + rowH;
            r.set(x0 + 1 * D, yAudio + 2 * D, x1 - 1 * D, yb - 2 * D);
            if (r.right < 0 || r.left > W) { aEnd = Math.max(aEnd, x1); continue; }
            p.setStyle(Paint.Style.FILL); p.setColor(Nv120.mix(th.bg, acc, 0.40f));
            c.drawRoundRect(r, 6 * D, 6 * D, p);
            float[] wv = k.wave;
            if (wv != null && wv.length > 0) {
                p.setColor(Nv120.mix(acc, 0xFFFFFFFF, 0.35f)); p.setStrokeWidth(1.2f * D);
                float mid = r.centerY(), amp = r.height() / 2f - 2 * D;
                float sp = k.snd.speed();
                for (float xx = Math.max(r.left, 0); xx < Math.min(r.right, W); xx += 3 * D) {
                    long songT = k.start + Math.round((xx - x0) / pps * 1000 * sp);
                    int wi = (int) (songT / 100);
                    if (wi < 0 || wi >= wv.length) continue;
                    float v = Math.min(1f, Math.abs(wv[wi]));
                    c.drawLine(xx, mid - v * amp, xx, mid + v * amp, p);
                }
            }
            aEnd = Math.max(aEnd, x1);
        }
        audioAddR.set(0, 0, 0, 0);
        drawAddPill(c, cl.isEmpty() ? W / 2f + 4 * D : aEnd + 8 * D, yAudio, Nv105T.t("tl138_add_song"), audioAddR, W);

        // text track
        String[] tx = h.texts();
        float txEnd = x(0, W);
        long tot = Math.max(1, Nv122.span(cl));
        float lane = tx.length == 0 ? 0 : (rowH - 4 * D) / Math.min(2, tx.length);
        for (int i = 0; i < tx.length && i < 2; i++) {
            r.set(x(0, W), yText + 2 * D + i * lane, x(tot, W), yText + 2 * D + (i + 1) * lane - 1.5f * D);
            p.setStyle(Paint.Style.FILL); p.setColor(Nv120.mix(th.bg, 0xFFFFB84D, 0.38f));
            c.drawRoundRect(r, 5 * D, 5 * D, p);
            tp.setColor(fg); tp.setTextSize(Math.min(11 * D, lane * 0.6f));
            float lx = Math.max(r.left + 4 * D, 4 * D);
            c.drawText(ell(tx[i] + (i == 1 && tx.length > 2 ? "  +" + (tx.length - 2) : ""), r.right - lx - 4 * D), lx, r.top + lane * 0.68f, tp);
            txEnd = Math.max(txEnd, r.right);
        }
        drawAddPill(c, txEnd + 8 * D, yText, Nv105T.t("tl138_add_text"), textAddR, W);
        if (vl != null) vl.draw(c, true, yText + rowH + 4 * D, W); // r5-vid: own text lanes

        // overlay track
        String[] ov = h.overlays();
        float ovEnd = x(0, W);
        float olane = ov.length == 0 ? 0 : (rowH - 4 * D) / Math.min(2, ov.length);
        for (int i = 0; i < ov.length && i < 2; i++) {
            r.set(x(0, W), yOv + 2 * D + i * olane, x(tot, W), yOv + 2 * D + (i + 1) * olane - 1.5f * D);
            p.setStyle(Paint.Style.FILL); p.setColor(Nv120.mix(th.bg, 0xFFB06CFF, 0.38f));
            c.drawRoundRect(r, 5 * D, 5 * D, p);
            tp.setColor(fg); tp.setTextSize(Math.min(11 * D, olane * 0.6f));
            float lx = Math.max(r.left + 4 * D, 4 * D);
            c.drawText(ell(ov[i] + (i == 1 && ov.length > 2 ? "  +" + (ov.length - 2) : ""), r.right - lx - 4 * D), lx, r.top + olane * 0.68f, tp);
            ovEnd = Math.max(ovEnd, r.right);
        }
        drawAddPill(c, ovEnd + 8 * D, yOv, Nv105T.t("tl138_add_ov"), ovAddR, W);
        if (vl != null) vl.draw(c, false, yOv + rowH + 4 * D, W); // r5-vid: own overlay lanes
        float yEnd = yOv + rowH + ovLanes; // r5-vid

        // hint under the tracks
        float hy = yEnd + 18 * D; // r5-vid
        if (hy < H + vy - 4 * D) {
            tp.setColor(fg2); tp.setTextSize(11 * D);
            String hs = ell(Nv105T.t("tl138_hint"), W - 24 * D);
            c.drawText(hs, (W - tp.measureText(hs)) / 2f, hy, tp);
        }
        // playhead
        p.setStyle(Paint.Style.FILL); p.setColor(fg);
        r.set(W / 2f - 1.2f * D, top + 16 * D, W / 2f + 1.2f * D, yEnd + 4 * D); // r5-vid: to the last lane
        c.drawRoundRect(r, D, D, p);
        c.restoreToCount(vsave); // r5-vid
        c.drawCircle(W / 2f, top + 16 * D, 3.5f * D, p);
        if (h.playing()) postInvalidateOnAnimation();
    }

    void drawAddPill(Canvas c, float x0, float y, String s, RectF out, float W) {
        tp.setTextSize(12 * D); tp.setFakeBoldText(true);
        String lb = "+  " + s;
        float w = tp.measureText(lb) + 24 * D;
        out.set(x0, y + 2 * D, x0 + w, y + rowH - 2 * D);
        if (out.right < 0 || out.left > W) { tp.setFakeBoldText(false); return; }
        p.setStyle(Paint.Style.FILL); p.setColor(Nv120.mix(th.bg, th.card, 0.9f));
        c.drawRoundRect(out, 9 * D, 9 * D, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1 * D); p.setColor(th.line);
        c.drawRoundRect(out, 9 * D, 9 * D, p);
        tp.setColor(th.fg2);
        c.drawText(lb, out.left + 12 * D, out.centerY() + 4.2f * D, tp);
        tp.setFakeBoldText(false);
    }

    String ell(String s, float w) {
        if (s == null) return "";
        if (w <= 8 * D) return "";
        if (tp.measureText(s) <= w) return s;
        int n = tp.breakText(s, true, Math.max(0, w - tp.measureText("…")), null);
        return n <= 0 ? "" : s.substring(0, n) + "…";
    }
}
