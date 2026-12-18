package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NovarioN 1.22: renderer of "Video gaya daftar putar" (ref2): Spotify-like list, active row glows, other rows blurred,
 * list scrolls on song change, synced lyric under the active row, optional water reflection + effects.
 * Shared by preview and export (one instance per surface; not thread-safe).
 */
final class Nv122PvR {
    final Nv122LvR lv = new Nv122LvR();
    final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final Map<String, Bitmap> cache = new HashMap<String, Bitmap>();
    Bitmap scene; Canvas sc;

    static final float BAND = 0.40f;   // active row centre (fraction of H)
    static final long SCROLL = 650;     // list scroll duration on song change (ms)

    static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    static float ease(float x) { x = clamp(x); return x * x * (3 - 2 * x); }

    void under(Canvas c, int W, int H, Nv122LvR.St st, long T) { lv.under(c, W, H, st, T); }

    /** 1.22c: frame of a video background (upright, any size) so the water can reflect it; set by preview / export. */
    volatile Bitmap vbg;

    /** Everything above the background. */
    void over(Canvas c, int W, int H, Nv122LvR.St st, List<Nv122.Clip> clips, long T, boolean bgUnder) {
        if (st.sin.any()) { sin.over(c, W, H, st, clips, T, bgUnder); return; }   // 1.22 vc32 task 5 / vc38 sin: Gaya Spotify
        if (!bgUnder) lv.bgFx(c, W, H, st, T);
        st.fx.clouds(c, W, H, T);
        content(c, W, H, st, clips, T);
        if (st.fx.is(Nv122Fx.WATER)) {
            // 1.22c task 1: the water mirrors EVERYTHING above it (background photo / colour / video, clouds, list, lyric),
            // so its colours follow what is above — no theme or highlight tint.
            if (scene == null || scene.getWidth() != W || scene.getHeight() != H) {
                if (scene != null) scene.recycle();
                scene = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                sc = new Canvas(scene);
            }
            scene.eraseColor(0xFF000000);
            if (bgUnder) lv.under(sc, W, H, st, T);
            else {
                Bitmap v = vbg;
                if (v != null && !v.isRecycled()) {
                    float s2 = Math.max(W / (float) v.getWidth(), H / (float) v.getHeight());
                    float dw = v.getWidth() * s2, dh = v.getHeight() * s2;
                    sc.drawBitmap(v, null, new RectF((W - dw) / 2, (H - dh) / 2, (W + dw) / 2, (H + dh) / 2), bp);
                }
                lv.bgFx(sc, W, H, st, T);
            }
            st.fx.clouds(sc, W, H, T);
            content(sc, W, H, st, clips, T);
            reflect(c, W, H, st, T);
        }
        st.fx.sun(c, W, H, T);
    }

    // 1.22 vc32 task 5 / vc38 sin: "Gaya Spotify" style (only used when it is chosen)
    final Nv132SinR sin = new Nv132SinR(this);

    /** Background + clouds of the mirrored scene (content is drawn into sc by the caller). Same as the water path above. */
    Bitmap composeScene(int W, int H, Nv122LvR.St st, long T, boolean bgUnder) {
        if (scene == null || scene.getWidth() != W || scene.getHeight() != H) {
            if (scene != null) scene.recycle();
            scene = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            sc = new Canvas(scene);
        }
        scene.eraseColor(0xFF000000);
        if (bgUnder) lv.under(sc, W, H, st, T);
        else {
            Bitmap v = vbg;
            if (v != null && !v.isRecycled()) {
                float s2 = Math.max(W / (float) v.getWidth(), H / (float) v.getHeight());
                float dw = v.getWidth() * s2, dh = v.getHeight() * s2;
                sc.drawBitmap(v, null, new RectF((W - dw) / 2, (H - dh) / 2, (W + dw) / 2, (H + dh) / 2), bp);
            }
            lv.bgFx(sc, W, H, st, T);
        }
        st.fx.clouds(sc, W, H, T);
        return scene;
    }

    // ------------------------------------------------------------------ list + lyric
    final Nv131Anim an = new Nv131Anim();

    /** 1.22 vc31 task 5: the list and the lyric are two animatable layers (default off). */
    void content(Canvas c, final int W, final int H, final Nv122LvR.St st, final List<Nv122.Clip> clips, final long T) {
        if (clips.isEmpty()) return;
        final boolean edR = Nv156EdStd.rows(st), edL = Nv156EdStd.lyric(st);   // r5-ed item 5: Standar draws only the parts switched on
        if (!edR && !edL) return;   // r5-ed
        long tot = Nv122LvR.total(clips);
        float U = Math.min(W, H);
        if (!st.aList.any() && !st.aText.any()) { list(c, W, H, st, clips, T, edR, edL); return; }   // r5-ed (was true, true)
        if (edR) an.draw(c, st.aList, T, tot, 41, W / 2f, H * BAND, U, new Nv131Anim.Draw() { public void draw(Canvas k) { list(k, W, H, st, clips, T, true, false); } });   // r5-ed if
        if (edL) an.draw(c, st.aText, T, tot, 17, W / 2f, H * BAND + U * 0.25f, U, new Nv131Anim.Draw() { public void draw(Canvas k) { list(k, W, H, st, clips, T, false, true); } });   // r5-ed if
    }

    void list(Canvas c, int W, int H, Nv122LvR.St st, List<Nv122.Clip> clips, long T, boolean rows, boolean lyric) {
        int n = clips.size();
        if (n == 0) return;
        float U = Math.min(W, H);
        float rh = U * 0.17f;
        float p = Nv138Gulir.pos(st.gul, clips, T, SCROLL);   // vc38 sin: song-change scroll (same smoothstep) + Gulir Spotify intro
        float y0 = H * BAND;
        float gap = U * 0.24f;   // room for the lyric under the active row
        int rw = Math.round(W * 0.9f), rhI = Math.round(rh);
        float x0 = (W - rw) / 2f;
        if (rows) for (int i = 0; i < n; i++) {
            float d = i - p;
            float y = y0 + d * rh + clamp(d) * gap;
            if (y < -rh || y > H + rh) continue;
            float act = 1 - clamp(Math.abs(d));
            Nv122.Clip cl = clips.get(i);
            if (act < 0.999f) {
                Bitmap b = row(cl, i, rw, rhI, st, false, true);
                bp.setAlpha(Math.round(200 * (1 - act)));
                c.drawBitmap(b, null, new RectF(x0, y - rh / 2, x0 + rw, y + rh / 2), bp);
            }
            if (act > 0.001f) {
                Bitmap b = row(cl, i, rw, rhI, st, true, false);
                bp.setAlpha(Math.round(255 * act));
                c.drawBitmap(b, null, new RectF(x0, y - rh / 2, x0 + rw, y + rh / 2), bp);
                if (act > 0.5f) eq(c, x0 + rh * 0.92f, y, rh, st.acc, T, act);
            }
            bp.setAlpha(255);
        }
        // glowing white lines framing the active band
        float glowR = st.fx.is(Nv122Fx.GLOW) ? st.fx.glowR(U) : U * 0.012f;
        if (rows) for (int s = -1; s <= 1; s += 2) {
            float ly = y0 + s * rh * 0.56f;
            fp.setColor(0xFFFFFFFF);
            fp.setStrokeWidth(Math.max(2f, U * 0.0028f));
            fp.setMaskFilter(new BlurMaskFilter(glowR, BlurMaskFilter.Blur.SOLID));
            c.drawLine(W * 0.04f, ly, W * 0.96f, ly, fp);
            fp.setMaskFilter(null);
        }
        if (!lyric) return;
        // lyric under the active row (vc38 sin: cross-dissolve with Crossfade, faded in after the Gulir intro)
        final int bw = Math.round(W * 0.86f);
        final float left = (W - bw) / 2f, top = y0 + rh * 0.56f + U * 0.05f + Nv159TmplPure.yFrac(st.tp.lyrY) * H, fU = U;   // r8-tmpl position
        final Nv122LvR.St fst = st;
        Nv138Xfade.lyrics(c, st, clips, T, new Nv138Xfade.LyricDraw() { public void draw(Canvas q, Nv122.Clip cl, long songT) {
            int oldAl = fst.align; fst.align = Nv122LvR.AL_CENTER;
            try { lv.lyric(q, left, top, bw, fst, cl.L, songT, fU, fU * 0.056f * fst.ts * Nv159TmplPure.sizeScale(fst.tp.lyrSize)); }   // r8-tmpl size
            finally { fst.align = oldAl; }
        }});
    }

    /** Animated equaliser bars over the active row's cover. */
    void eq(Canvas c, float cx, float cy, float rh, int acc, long T, float a) {
        float bw = rh * 0.045f, gap = rh * 0.03f, h = rh * 0.22f;
        float x = cx - (3 * bw + 2 * gap) / 2;
        fp.setColor(Nv120.alpha(acc, Math.round(255 * a)));
        for (int i = 0; i < 3; i++) {
            float v = 0.35f + 0.65f * (float) Math.abs(Math.sin(T / (180.0 + i * 47) + i * 1.3));
            c.drawRect(x, cy + h / 2 - h * v, x + bw, cy + h / 2, fp);
            x += bw + gap;
        }
    }

    /** One list row as a bitmap (sharp active style, or blurred inactive style). Cached. */
    Bitmap row(Nv122.Clip cl, int idx, int w, int h, Nv122LvR.St st, boolean active, boolean blur) {
        String key = cl.s.id + "|" + idx + "|" + w + "|" + h + "|" + active + "|" + blur + "|" + st.acc + "|" + (cl.cover != null) + "|" + st.font;
        Bitmap b = cache.get(key);
        if (b != null) return b;
        b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        float pad = h * 0.14f, cs = h * 0.72f;
        float cx = pad * 0.5f, cy = (h - cs) / 2f;
        RectF cr = new RectF(cx, cy, cx + cs, cy + cs);
        if (cl.cover != null) {
            Path clip = new Path(); clip.addRoundRect(cr, h * 0.05f, h * 0.05f, Path.Direction.CW);
            int sv = c.save(); c.clipPath(clip);
            c.drawBitmap(cl.cover, null, cr, bp);
            c.restoreToCount(sv);
        } else {
            fp.setColor(0xFF2A2A2E); c.drawRoundRect(cr, h * 0.05f, h * 0.05f, fp);
            fp.setColor(0xFF8A8A92); tp.setTextSize(h * 0.32f); tp.setColor(0xFF8A8A92);
            tp.setTextAlign(Paint.Align.CENTER); c.drawText("\u266A", cr.centerX(), cr.centerY() + h * 0.11f, tp); tp.setTextAlign(Paint.Align.LEFT);
        }
        if (active) { // darken the cover a bit under the equaliser
            fp.setColor(0x66000000); c.drawRoundRect(cr, h * 0.05f, h * 0.05f, fp);
        }
        float tx = cx + cs + h * 0.22f;
        float right = w - h * 0.75f;
        tp.setTypeface(Nv122Font.ui(st.font));
        tp.setTextSize(h * 0.26f);
        int tc = active ? st.acc : 0xFFFFFFFF;
        tp.setColor(tc);
        if (active && Nv120.rl(st.acc) > 0.05) tp.setShadowLayer(h * 0.12f, 0, 0, Nv120.alpha(st.acc, 210));
        String title = TextUtils.ellipsize(cl.s.title == null ? "" : cl.s.title, tp, right - tx, TextUtils.TruncateAt.END).toString();
        c.drawText(title, tx, h * 0.47f, tp);
        tp.clearShadowLayer();
        tp.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        tp.setTextSize(h * 0.19f);
        tp.setColor(active ? 0xFFFFFFFF : 0xCCFFFFFF);
        String art = TextUtils.ellipsize(cl.s.artist == null ? "" : cl.s.artist, tp, right - tx, TextUtils.TruncateAt.END).toString();
        c.drawText(art, tx, h * 0.75f, tp);
        // check circle (active) and the dots menu
        float mx = w - h * 0.22f, my = h / 2f;
        fp.setColor(0xFFFFFFFF);
        for (int i = -1; i <= 1; i++) c.drawCircle(mx, my + i * h * 0.09f, h * 0.025f, fp);
        if (active) {
            float ccx = w - h * 0.52f, r = h * 0.1f;
            fp.setColor(st.acc); c.drawCircle(ccx, my, r, fp);
            Paint k = new Paint(Paint.ANTI_ALIAS_FLAG);
            k.setStyle(Paint.Style.STROKE); k.setStrokeWidth(r * 0.28f); k.setStrokeCap(Paint.Cap.ROUND);
            k.setColor(Nv120.rl(st.acc) > 0.35 ? 0xFF000000 : 0xFFFFFFFF);
            Path pk = new Path(); pk.moveTo(ccx - r * 0.45f, my); pk.lineTo(ccx - r * 0.1f, my + r * 0.38f); pk.lineTo(ccx + r * 0.5f, my - r * 0.35f);
            c.drawPath(pk, k);
        }
        if (blur) {
            int sw = Math.max(4, w / 14), sh = Math.max(2, h / 14);
            Bitmap s1 = Bitmap.createScaledBitmap(b, sw, sh, true);
            Bitmap s2 = Bitmap.createScaledBitmap(s1, Math.max(4, w / 5), Math.max(2, h / 5), true);
            Bitmap out = Bitmap.createScaledBitmap(s2, w, h, true);
            s1.recycle(); s2.recycle(); b.recycle();
            b = out;
        }
        if (cache.size() > 40) { for (Bitmap o : cache.values()) o.recycle(); cache.clear(); }
        cache.put(key, b);
        return b;
    }

    // ------------------------------------------------------------------ water reflection
    /** 1.22 vc30: real water surface (Nv122Water) instead of drawn strips / crest lines. */
    final Nv122Water water = new Nv122Water();
    void reflect(Canvas c, int W, int H, Nv122LvR.St st, long T) { water.draw(c, scene, W, H, st.fx.amt[Nv122Fx.WATER], T); }

    void release() {
        for (Bitmap b : cache.values()) try { b.recycle(); } catch (Throwable ignored) {}
        cache.clear();
        if (scene != null) { scene.recycle(); scene = null; sc = null; }
        water.release();
        sin.release();
    }
}
