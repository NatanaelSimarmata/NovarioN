package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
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

/**
 * r6-ps item 1: Klasik card with its own body colour ("Warna kartu").
 * Root cause of r5 (no visible change): the painter only used the colour as tint (12 % glow; shadow tint only for SAMPUL tone) and as a
 * backdrop that r5 mixed 70 % toward near-black, under the painter's ~78-90 % opaque dark glass gradient (see Nv157PsPure).
 * Here: two painter renders per song/size (black + white backdrop, low glass opacity, no tint) -> exact per-pixel matte -> any colour is
 * composed without re-running the painter (custom-colour slider stays fast). Called only from Nv132Old.card (synchronized).
 * Default look (Bawaan, body 0) never comes here: Nv132Old keeps the r5 path unchanged.
 */
final class Nv157PsK {
    private Nv157PsK() {}
    static final String TAG = "NvCardsK";

    static final class Matte { int[] a, b, cover; int w, h; long bytes() { return 8L * w * h; } }

    static final Map<String, Matte> mattes = new LinkedHashMap<String, Matte>(4, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, Matte> e) { return size() > 1 && (size() > 4 || mbytes() > 40L * 1024 * 1024); }
    };
    static final Map<String, Bitmap> comp = new LinkedHashMap<String, Bitmap>(8, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, Bitmap> e) {
            if (size() > 1 && (size() > 6 || cbytes() > 36L * 1024 * 1024)) { e.getValue().recycle(); return true; }
            return false;
        }
    };

    static long mbytes() { long n = 0; for (Matte m : mattes.values()) n += m.bytes(); return n; }
    static long cbytes() { long n = 0; for (Bitmap b : comp.values()) if (b != null && !b.isRecycled()) n += b.getByteCount(); return n; }

    static Bitmap card(Nv131PosterR.PSong s, int pw, int ph, int wantW, int body) {
        int bucket = Nv156PsPure.klasikBucket(wantW);
        String mk = s.s.id + "|" + bucket + "|" + (s.cover == null ? 0 : s.cover.hashCode()) + "|" + pw + "x" + ph;
        String ck = mk + "|" + Integer.toHexString(body);
        Bitmap c = comp.get(ck);
        if (c != null && !c.isRecycled()) return c;
        try {
            Matte m = mattes.get(mk);
            if (m == null) {
                Bitmap A = paint(s, 0xFF000000, Nv157PsPure.MATTE_OPACITY, pw, ph, bucket);
                Bitmap B = paint(s, 0xFFFFFFFF, Nv157PsPure.MATTE_OPACITY_B, pw, ph, bucket);
                m = new Matte(); m.w = A.getWidth(); m.h = A.getHeight();
                m.a = new int[m.w * m.h]; m.b = new int[m.w * m.h];
                A.getPixels(m.a, 0, m.w, 0, 0, m.w, m.h); A.recycle();
                B.getPixels(m.b, 0, m.w, 0, 0, m.w, m.h); B.recycle();
                m.cover = Nv157PsPure.coverRect(m.a, m.b, m.w, m.h, Nv157PsPure.face(bucket));
                mattes.put(mk, m);
            }
            int[] out = new int[m.w * m.h];
            Nv157PsPure.compose(m.a, m.b, out, m.w, m.h, body, Nv157PsPure.inkFor(body), m.cover, Nv157PsPure.face(bucket));
            c = Bitmap.createBitmap(out, m.w, m.h, Bitmap.Config.ARGB_8888);
            comp.put(ck, c);
            return c;
        } catch (Throwable e) {
            Log.w(TAG, "klasik colour", e);
            return null;   // Nv132Old.draw falls back to the plain glass card (which also honours the colours)
        }
    }

    /** Same painter call as Nv132Old.card (old default card settings) with a solid backdrop, given glass opacity and no tint. */
    static Bitmap paint(Nv131PosterR.PSong s, int backdrop, float opacity, int pw, int ph, int bucket) throws Exception {
        Context ctx = NvCtx.ctx();
        if (Nv132Old.rr == null) {
            PosterAssets as = (PosterAssets) PosterAssets.class.getDeclaredConstructor().newInstance();   // ctor added by patch132
            Nv132Old.rr = new PosterRenderer(ctx.getApplicationContext(), as);
        }
        float CW = Nv132Old.CW, CH = Nv132Old.CH, PAD = Nv132Old.PAD;
        float F = bucket / CW;
        int[] bs = Nv156PsPure.klasikBitmap(bucket);
        Bitmap b = Bitmap.createBitmap(bs[0], bs[1], Bitmap.Config.ARGB_8888);
        PosterSong ps = new PosterSong(Math.max(0, s.s.dur), s.s.id, s.s.title == null ? "" : s.s.title, s.s.artist == null ? "" : s.s.artist, s.s.cover);
        CardStyle st = new CardStyle(PosterGeometry.cameraFor(0.5f), 18f + 60f * 0.5f, 30f * 0.4f, opacity, 0.6f, 0.5f, 0.25f,
                0.4f, 0.5f, 0.5f, 115f, ShadowTone.values()[0], 0.5f, 0, pw, ph);
        CardPose pose = new CardPose(PAD + CW / 2, PAD + CH / 2, 1f, 0f, 0f, 0f, 0f);
        Bitmap bd = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888); bd.eraseColor(backdrop);
        CardArgs args = new CardArgs(ps, s.cover, null, pose, new androidx.compose.ui.graphics.AndroidImageBitmap(bd), st);
        Nv132Old.rr.paintCard(b, 0, 0, F, args);
        if (!Nv132Old.painted(b)) { b.recycle(); throw new IllegalStateException("matte painted nothing"); }
        return b;
    }

    static synchronized void release() {
        for (Bitmap b : comp.values()) b.recycle();
        comp.clear();
        mattes.clear();
    }
}
