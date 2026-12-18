package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import java.util.List;

/**
 * NovarioN renderer of "Gaya Spotify" (vc32 "Sinematik", ref2) of the Template / playlist video.
 * vc38 sin: only Bingkai bioskop + Lirik di baris berikutnya remain; lines / punch / cinematic water / top bar / icons deleted.
 * Used by Nv122PvR only when st.sin.any() (= Gaya Spotify chosen); otherwise the Standar path draws, unchanged.
 * Geometry measured on ref2 (720 x 1278): cinema strip 0.40 H in the middle, row pitch 0.194 x content width,
 * active row at 0.32 of the strip. One instance per surface (preview / export); not thread-safe.
 */
final class Nv132SinR {
    static final float PITCH = 0.194f, ACT = 0.32f, BAND_TALL = 0.40f, BAND_OTHER = 0.62f;
    static final long SCROLL = 560;

    final Nv122PvR pr;
    final android.graphics.Paint fp = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    final android.graphics.Paint bp = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG | android.graphics.Paint.FILTER_BITMAP_FLAG);

    Nv132SinR(Nv122PvR pr) { this.pr = pr; }

    static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    /** Layout of one frame. */
    static final class G {
        float bt, bh, cw, cx0, P, y0; boolean band;
    }

    static G geo(int W, int H, Nv132Sin s) {
        G g = new G();
        g.band = s.is(Nv132Sin.BAND);
        boolean tall = H > W * 1.25f;
        if (g.band) { g.bh = H * (tall ? BAND_TALL : BAND_OTHER); g.bt = (H - g.bh) / 2f; }
        else { g.bt = 0; g.bh = H; }
        float ref = g.band ? g.bh * (720f / 514f) : (tall ? W : H * 0.75f);
        g.cw = Math.min(W, ref);
        g.cx0 = (W - g.cw) / 2f;
        g.P = g.cw * PITCH;
        g.y0 = g.band ? g.bt + g.bh * ACT : H * Nv122PvR.BAND;
        return g;
    }

    /** Everything above the background (Gaya Spotify path). */
    void over(Canvas c, int W, int H, Nv122LvR.St st, List<Nv122.Clip> clips, long T, boolean bgUnder) {
        Nv132Sin s = st.sin;
        G g = geo(W, H, s);
        if (!bgUnder) pr.lv.bgFx(c, W, H, st, T);
        st.fx.clouds(c, W, H, T);
        content(c, W, H, st, clips, T, g);
        // one water only — our own Pantulan air (switched on when Gaya Spotify is chosen)
        if (st.fx.is(Nv122Fx.WATER)) {
            Bitmap scene = pr.composeScene(W, H, st, T, bgUnder);
            content(pr.sc, W, H, st, clips, T, g);
            if (!g.band) pr.reflect(c, W, H, st, T);
            else bandWater(c, scene, W, g, st, T);
        }
        st.fx.sun(c, W, H, T);
        if (g.band) {   // cinema bars: drawn last so nothing leaks outside the strip
            fp.setColor(0xFF000000);
            c.drawRect(0, 0, W, g.bt, fp);
            c.drawRect(0, g.bt + g.bh, W, H, fp);
        }
    }

    Bitmap band; Canvas bandC;

    /** Pantulan air inside the cinema strip: the strip is treated as the whole frame. */
    void bandWater(Canvas c, Bitmap scene, int W, G g, Nv122LvR.St st, long T) {
        int bt = Math.round(g.bt), bh = Math.max(2, Math.round(g.bh));
        if (band == null || band.getWidth() != W || band.getHeight() != bh) {
            if (band != null) band.recycle();
            band = Bitmap.createBitmap(W, bh, Bitmap.Config.ARGB_8888);
            bandC = new Canvas(band);
        }
        band.eraseColor(0xFF000000);
        bandC.drawBitmap(scene, new android.graphics.Rect(0, bt, W, bt + bh), new android.graphics.Rect(0, 0, W, bh), bp);
        int sv = c.save();
        c.clipRect(0, bt, W, bt + bh);
        c.translate(0, bt);
        pr.water.draw(c, band, W, bh, st.fx.amt[Nv122Fx.WATER], T);
        c.restoreToCount(sv);
    }

    void content(Canvas c, final int W, final int H, final Nv122LvR.St st, final List<Nv122.Clip> clips, final long T, final G g) {
        if (clips.isEmpty()) return;
        int sv = c.save();
        if (g.band) c.clipRect(0, g.bt, W, g.bt + g.bh);
        long tot = Nv122LvR.total(clips);
        float U = Math.min(W, H);
        if (!st.aList.any() && !st.aText.any()) { list(c, W, H, st, clips, T, g, true, true); }
        else {
            pr.an.draw(c, st.aList, T, tot, 41, W / 2f, g.y0, U, new Nv131Anim.Draw() { public void draw(Canvas q) { list(q, W, H, st, clips, T, g, true, false); } });
            pr.an.draw(c, st.aText, T, tot, 17, W / 2f, g.y0 + g.P, U, new Nv131Anim.Draw() { public void draw(Canvas q) { list(q, W, H, st, clips, T, g, false, true); } });
        }
        c.restoreToCount(sv);
    }

    void list(Canvas c, final int W, int H, final Nv122LvR.St st, List<Nv122.Clip> clips, long T, final G g, boolean rows, boolean lyric) {
        Nv132Sin s = st.sin;
        int n = clips.size();
        final float U = Math.min(W, H);
        int k = Math.max(0, Nv122.clipAt(clips, T));
        float p = Nv138Gulir.pos(st.gul, clips, T, SCROLL);   // vc38 sin: song scroll (+ Gulir Spotify intro)
        final boolean nextLyr = s.is(Nv132Sin.LYRIC);
        float gap = nextLyr ? 0 : g.P * 1.05f;   // without the next-row lyric the lyric keeps its own gap under the active row
        int rw = Math.round(g.cw), rhI = Math.round(g.P);
        float x0 = g.cx0;
        if (rows) {
            for (int i = 0; i < n; i++) {
                float d = i - p;
                float y = g.y0 + d * g.P + clamp(d) * gap;
                if (y < -g.P || y > H + g.P) continue;
                float act = 1 - clamp(Math.abs(d));
                Nv122.Clip cl = clips.get(i);
                RectF dst = new RectF(x0, y - g.P / 2, x0 + rw, y + g.P / 2);
                if (act < 0.999f) {
                    Bitmap b = pr.row(cl, i, rw, rhI, st, false, true);
                    bp.setAlpha(Math.round(235 * (1 - act)));
                    c.drawBitmap(b, null, dst, bp);
                }
                if (act > 0.001f) {
                    Bitmap b = pr.row(cl, i, rw, rhI, st, true, false);
                    bp.setAlpha(Math.round(255 * act));
                    c.drawBitmap(b, null, dst, bp);
                    if (act > 0.5f) pr.eq(c, x0 + g.P * 0.92f, y, g.P, st.acc, T, act);
                }
                bp.setAlpha(255);
            }
        }
        if (!lyric) return;
        final int fW = W;
        if (Nv122Font.none(st.font)) return;
        Nv138Xfade.lyrics(c, st, clips, T, new Nv138Xfade.LyricDraw() { public void draw(Canvas q, Nv122.Clip cl, long songT) {
            Nv121Lrc.Lyrics L = cl.L;
            if (L == null || L.empty()) return;
            int oldAl = st.align; st.align = Nv122LvR.AL_CENTER;
            try {
                if (nextLyr) {
                    // in the NEXT row's slot (over the blurred next song), white serif with a soft white glow, wraps to 2 lines
                    float size = g.P * 0.25f * st.ts * Nv159TmplPure.sizeScale(st.tp.lyrSize);   // r8-tmpl
                    int bw = Math.round(g.cw * 0.50f);
                    float left = g.cx0 + g.cw * 0.24f;
                    float slot = g.y0 + g.P;
                    float h = pr.lv.measure(st, L, songT, bw, size);
                    if (h <= 0) h = size * 1.2f;
                    float top = slot - h / 2f + Nv159TmplPure.yFrac(st.tp.lyrY) * H;   // r8-tmpl
                    pr.lv.glowOverride = 0xFFFFFFFF;
                    try { pr.lv.lyric(q, left, top, bw, st, L, songT, U, size); }
                    finally { pr.lv.glowOverride = 0; }
                } else {
                    int bw = Math.round(g.cw * 0.86f);
                    float left = (fW - bw) / 2f, top = g.y0 + g.P * 0.5f + U * 0.04f + Nv159TmplPure.yFrac(st.tp.lyrY) * H;   // r8-tmpl
                    pr.lv.lyric(q, left, top, bw, st, L, songT, U, U * 0.056f * st.ts * Nv159TmplPure.sizeScale(st.tp.lyrSize));   // r8-tmpl
                }
            } finally { st.align = oldAl; }
        }});
    }

    void release() {
        if (band != null) { band.recycle(); band = null; bandC = null; }
    }
}
