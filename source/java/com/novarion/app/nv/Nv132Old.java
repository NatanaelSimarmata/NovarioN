package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.util.Log;
import com.metrolist.music.poster.CardArgs;
import com.metrolist.music.poster.CardPose;
import com.metrolist.music.poster.CardStyle;
import com.metrolist.music.poster.PosterAssets;
import com.metrolist.music.poster.PosterGeometry;
import com.metrolist.music.poster.PosterRenderer;
import com.metrolist.music.poster.PosterSong;
import com.metrolist.music.poster.ShadowTone;
import java.util.LinkedHashMap;
import java.util.Map;


final class Nv132Old {
    static final String TAG = "NvCards";
    static final float CW = Nv156PsPure.K_W, CH = Nv156PsPure.K_H, PAD = Nv156PsPure.K_PAD;
    static PosterRenderer rr; static boolean broken;
    static final Map<String, Bitmap> cache = new LinkedHashMap<String, Bitmap>(8, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, Bitmap> e) { if (size() > 6 || bytes() > 48L * 1024 * 1024) { e.getValue().recycle(); return true; } return false; }
    };

    static synchronized Bitmap card(Nv131PosterR.PSong s, int acc, int pw, int ph, int wantW) { return card(s, acc, pw, ph, wantW, 0); }


    static synchronized Bitmap card(Nv131PosterR.PSong s, int acc, int pw, int ph, int wantW, int body) {
        if (broken) return null;
        if (body != 0) return Nv157PsK.card(s, pw, ph, wantW, body | 0xFF000000);
        int bucket = Nv156PsPure.klasikBucket(wantW);
        String key = s.s.id + "|" + bucket + "|" + acc + "|" + (s.cover == null ? 0 : s.cover.hashCode()) + "|" + pw + "x" + ph;
        Bitmap b = cache.get(key);
        if (b != null && !b.isRecycled()) return b;
        try {
            Context ctx = NvCtx.ctx();
            if (rr == null) {
                PosterAssets as = (PosterAssets) PosterAssets.class.getDeclaredConstructor().newInstance();
                rr = new PosterRenderer(ctx.getApplicationContext(), as);
            }
            float F = bucket / CW;
            int[] bs = Nv156PsPure.klasikBitmap(bucket); int bw = bs[0], bh = bs[1];
            b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            PosterSong ps = new PosterSong(Math.max(0, s.s.dur), s.s.id, s.s.title == null ? "" : s.s.title, s.s.artist == null ? "" : s.s.artist, s.s.cover);
            CardStyle st = new CardStyle(PosterGeometry.cameraFor(0.5f), 18f + 60f * 0.5f, 30f * 0.4f, 0.85f, 0.6f, 0.5f, 0.25f,
                    0.4f, 0.5f, 0.5f, 115f, ShadowTone.values()[0], 0.5f, 0, pw, ph);
            CardPose pose = new CardPose(PAD + CW / 2, PAD + CH / 2, 1f, 0f, 0f, 0f, 0f);
            Bitmap bd = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888); bd.eraseColor(Nv120.mix(acc, 0xFF0A0814, 0.7f));
            CardArgs args = new CardArgs(ps, s.cover, tint(acc), pose,
                    new androidx.compose.ui.graphics.AndroidImageBitmap(bd), st);
            rr.paintCard(b, 0, 0, F, args);
            if (!painted(b)) { b.recycle(); throw new IllegalStateException("old card painted nothing"); }
            cache.put(key, b);
            return b;
        } catch (Throwable e) {
            Log.w(TAG, "klasik card", e);
            broken = true;
            return null;
        }
    }


    static androidx.compose.ui.graphics.Color tint(int acc) {
        try {
            java.lang.reflect.Constructor<androidx.compose.ui.graphics.Color> k = androidx.compose.ui.graphics.Color.class.getDeclaredConstructor(long.class);
            k.setAccessible(true);
            return k.newInstance(((long) (acc | 0xFF000000)) << 32);
        } catch (Throwable e) { return null; }
    }

    static boolean painted(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight(), n = 0;
        for (int y = h / 4; y < h * 3 / 4; y += Math.max(1, h / 16)) for (int x = w / 4; x < w * 3 / 4; x += Math.max(1, w / 16)) if ((b.getPixel(x, y) >>> 24) > 40) n++;
        return n > 20;
    }

    static void draw(Nv131PosterR R, Canvas c, int W, int H, RectF r, Nv131PosterR.PSong s, Nv131PosterR.Ps p) {
        Bitmap b = card(s, p.acc, W, H, Math.round(r.width()), R.cBody);
        if (b == null) { R.card(c, r, s, p, Math.min(W, H), 1200, 0); return; }
        float[] q = Nv156PsPure.klasikDst(r.left, r.top, r.right, r.bottom);
        c.drawBitmap(b, null, new RectF(q[0], q[1], q[2], q[3]), R.bp);
        if (R.cRim != 0) {
            float k = r.width() / CW;
            android.graphics.Paint pt = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            pt.setStyle(android.graphics.Paint.Style.STROKE); pt.setStrokeWidth(Math.max(3f, Nv157PsPure.RIM_W * k)); pt.setColor(R.cRim | 0xFF000000);
            RectF f = new RectF(r); f.inset(pt.getStrokeWidth() / 2, pt.getStrokeWidth() / 2);
            c.drawRoundRect(f, 48f * k, 48f * k, pt);
        }
    }

    static long bytes() { long n = 0; for (Bitmap b : cache.values()) if (b != null && !b.isRecycled()) n += b.getByteCount(); return n; }

    static synchronized void release() {
        for (Bitmap b : cache.values()) b.recycle();
        cache.clear();
        Nv157PsK.release();
        try { if (rr != null) rr.release(); } catch (Throwable ignored) {}
        rr = null;
    }
}
