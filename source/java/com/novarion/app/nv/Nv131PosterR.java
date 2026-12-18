package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.22 vc31 task 9: the new Poster (our own design, Buat Proyek). Shared by preview, still export and
 * "Poster hidup" (MP4 / GIF), so all three look the same. Coordinates are fractions of the picture (W x H).
 * Draw order: background (template / colour / photo / blurred cover) → stars → photo layers → clouds → song cards →
 * lyric quote → texts → NovarioN mark → QR → (water reflection of all of that) → sunlight.
 */
final class Nv131PosterR {
    static final int T_COSMOS = 0, T_KRISTAL = 1, T_VOID = 2, T_QUOTE = 3, T_STATS = 4, N_TPL = 5;
    static final String[] TPL_KEY = {"po131_t_cosmos", "po131_t_kristal", "po131_t_void", "po131_t_quote", "po131_t_stats"};
    static final int BG_TPL = 0, BG_COLOR = 1, BG_PHOTO = 2, BG_COVER = 3;
    // 1.22 vc32 (task 2): GLASS = Aurora, SMALL = Kaset, 3D = Kaca 3D, + Vinyl, Tiket, Polaroid, Klasik (old card); order in Nv132Cards.ORDER
    static final int CARD_GLASS = 0, CARD_SMALL = 1, CARD_NONE = 2, CARD_3D = 3, CARD_VINYL = 4, CARD_TIKET = 5, CARD_POLA = 6, CARD_KLASIK = 7;
    static final int QR_NONE = 0, QR_LISTEN = 1, QR_LIST = 2;
    static final int[] RATIOS = {0, 3, 1, 2, 4, 5, 6, 7};   // 9:16, 4:5, 1:1, 16:9, 3:4, 4:3, 2:3, 3:2 (Nv122LvR.St indices)

    static final class PSong {
        final Nv122.Song s; volatile Bitmap cover; volatile Nv121Lrc.Lyrics L; volatile long playMs = -1;
        PSong(Nv122.Song s) { this.s = s; }
    }

    static final class Txt { String s = ""; float x = 0.5f, y = 0.2f, size = 1f; int color = 0xFFFFFFFF, font = -1; boolean bold;
        Txt copy() { Txt t = new Txt(); t.s = s; t.x = x; t.y = y; t.size = size; t.color = color; t.font = font; t.bold = bold; return t; } }

    static final class Ps {
        int tpl = T_COSMOS, ratio = 0, acc = 0xFF9B6BFF;
        int bg = BG_TPL, bgColor = 0xFF1A1030; Bitmap bgPhoto; android.net.Uri bgUri;   // bgUri: 1.22 vc32 saved projects
        final List<PSong> songs = new ArrayList<PSong>();
        final List<Nv122LvR.Layer> layers = new ArrayList<Nv122LvR.Layer>();
        int card = CARD_GLASS; float cx = 0.5f, cy = 0.66f, cs = 1f, tilt = 0.5f;
        int lay = -1; float lx, ly;   // 1.22 vc32 (task 4): shuffled layout 0..4 of this size (-1 = normal column), drag offset           // song cards block: centre x, top y, scale
        boolean quote = true; String quoteText = ""; int quoteSong = 0;         // lyric quote
        int font = 1, qColor = 0xFFFFFFFF, qAlign = Nv122LvR.AL_LEFT;
        float qx = 0.70f, qy = 0.20f, qw = 0.50f, qs = 1f;
        final List<Txt> texts = new ArrayList<Txt>();
        boolean brand = true;
        int qr = QR_NONE; int qrPos = 0; String qrUrl;                           // 0 = bottom right, 1 = bottom left, 2 = top right, 3 = top left
        Nv122Fx fx = new Nv122Fx();
        boolean live = true; int liveFmt = 0; int liveSec = 6;                   // 0 = MP4, 1 = GIF (r6-ps: live always true = motion on; liveFmt only read for old saves)
        int ofmt = Nv157PsPure.F_LIVE;                                           // r6-ps: 0 Live Photo (default) / 1 MP4 / 2 GIF / 3 Gambar diam; old saves -> Nv157Ps.restored
        int stillFmt = 0;                                                        // 0 = PNG, 1 = JPG
        // r5-ps: song cards — 0 = Atur bersama, 1 = Atur sendiri-sendiri; group card / border colour (0 = default look); per-card settings
        int cmode; int cBody, cRim;
        final List<Nv156PsCard> pcards = new ArrayList<Nv156PsCard>();
        // r5-ps end
        int W() { return Nv122LvR.St.RW[ratio]; }
        int H() { return Nv122LvR.St.RH[ratio]; }
        Ps copy() {
            Ps p = new Ps();
            p.tpl = tpl; p.ratio = ratio; p.acc = acc; p.bg = bg; p.bgColor = bgColor; p.bgPhoto = bgPhoto; p.bgUri = bgUri;
            p.songs.addAll(songs);
            for (Nv122LvR.Layer l : layers) p.layers.add(l.copy());
            p.card = card; p.cx = cx; p.cy = cy; p.cs = cs; p.tilt = tilt; p.lay = lay; p.lx = lx; p.ly = ly;
            p.quote = quote; p.quoteText = quoteText; p.quoteSong = quoteSong; p.font = font; p.qColor = qColor; p.qAlign = qAlign;
            p.qx = qx; p.qy = qy; p.qw = qw; p.qs = qs;
            for (Txt t : texts) p.texts.add(t.copy());
            p.brand = brand; p.qr = qr; p.qrPos = qrPos; p.qrUrl = qrUrl; p.fx = fx.copy();
            p.live = live; p.liveFmt = liveFmt; p.liveSec = liveSec; p.stillFmt = stillFmt;
            p.ofmt = ofmt;   // r6-ps
            p.cmode = cmode; p.cBody = cBody; p.cRim = cRim; for (Nv156PsCard k : pcards) p.pcards.add(k.copy());   // r5-ps
            return p;
        }
    }

    final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final RectF quoteBox = new RectF(), cardsBox = new RectF(), qrBox = new RectF();
    int cBody, cRim; final List<float[]> cardQuads = new ArrayList<float[]>();   // r5-ps: colours of the card being painted; {cx,cy,w,h,rot} per drawn card
    final List<RectF> textBoxes = new ArrayList<RectF>();
    final Nv122Water water = new Nv122Water();
    final Nv122LvR lv = new Nv122LvR();   // photo layer frames (glow / outline) are drawn the same way as in Video lirik
    Nv132Void voidV; boolean still;   // 1.22 vc32 (8)
    Bitmap scene; Canvas sc; Bitmap qrBmp; String qrFor; Bitmap blurCover; Bitmap blurFrom;

    static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    // =================================================================== whole picture
    void draw(Canvas c, int W, int H, Ps p, long T) {
        body(c, W, H, p, T);
        if (p.fx.is(Nv122Fx.WATER)) {
            if (scene == null || scene.getWidth() != W || scene.getHeight() != H) {
                if (scene != null) scene.recycle();
                scene = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                sc = new Canvas(scene);
            }
            scene.eraseColor(0xFF000000);
            RectF q = new RectF(quoteBox), cb = new RectF(cardsBox), qb = new RectF(qrBox);
            List<RectF> tb = new ArrayList<RectF>(textBoxes);
            body(sc, W, H, p, T);
            quoteBox.set(q); cardsBox.set(cb); qrBox.set(qb); textBoxes.clear(); textBoxes.addAll(tb);
            water.draw(c, scene, W, H, p.fx.amt[Nv122Fx.WATER], T);
        }
        p.fx.sun(c, W, H, T);
    }

    void body(Canvas c, int W, int H, Ps p, long T) {
        float U = Math.min(W, H);
        background(c, W, H, p, T);
        p.fx.stars(c, W, H, T);
        for (Nv122LvR.Layer l : p.layers) photo(c, W, H, l, U, p, T);
        p.fx.clouds(c, W, H, T);
        if (p.tpl == T_STATS) stats(c, W, H, p, T); else cards(c, W, H, p, T);
        if (p.quote) quote(c, W, H, p);
        else quoteBox.setEmpty();
        texts(c, W, H, p);
        if (p.brand) brand(c, W, H, p);
        qr(c, W, H, p);
    }

    // =================================================================== backgrounds (colours follow the theme accent)
    void background(Canvas c, int W, int H, Ps p, long T) {
        int acc = p.acc | 0xFF000000;
        if (p.bg == BG_COLOR) { c.drawColor(p.bgColor | 0xFF000000); return; }
        if (p.bg == BG_PHOTO && p.bgPhoto != null) { c.drawColor(0xFF000000); Nv121Render.crop(c, p.bgPhoto, W, H, bp); scrim(c, W, H); return; }
        if (p.bg == BG_COVER && !p.songs.isEmpty() && p.songs.get(0).cover != null) {
            Bitmap cv = p.songs.get(0).cover;
            if (blurFrom != cv || blurCover == null) { blurFrom = cv; blurCover = blur(cv); }
            c.drawColor(0xFF000000); Nv121Render.crop(c, blurCover, W, H, bp); scrim(c, W, H); return;
        }
        switch (p.tpl) {
            case T_KRISTAL: {
                fp.setShader(new LinearGradient(0, 0, W, H, new int[]{Nv120.mix(0xFF0E2A3A, acc, 0.25f), Nv120.mix(0xFF1D5E7A, acc, 0.20f), 0xFF07121C}, null, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, W, H, fp); fp.setShader(null);
                // crystal facets
                float U = Math.min(W, H);
                long seed = 7;
                for (int i = 0; i < 14; i++) {
                    float x = rnd(seed, i * 3) * W, y = rnd(seed, i * 3 + 1) * H, s = U * (0.10f + 0.22f * rnd(seed, i * 3 + 2));
                    Path pa = new Path();
                    pa.moveTo(x, y - s); pa.lineTo(x + s * 0.6f, y); pa.lineTo(x, y + s); pa.lineTo(x - s * 0.6f, y); pa.close();
                    fp.setColor(Nv120.alpha(Nv120.mix(0xFFBFF4FF, acc, 0.3f), 14 + (i % 4) * 6));
                    c.drawPath(pa, fp);
                    fp.setStyle(Paint.Style.STROKE); fp.setStrokeWidth(U * 0.0025f);
                    fp.setColor(Nv120.alpha(0xFFDFFBFF, 40));
                    c.drawPath(pa, fp);
                    fp.setStyle(Paint.Style.FILL);
                }
                // crystal frame
                fp.setStyle(Paint.Style.STROKE); fp.setStrokeWidth(U * 0.012f);
                fp.setShader(new LinearGradient(0, 0, W, H, new int[]{0xFFE8FDFF, Nv120.mix(0xFF7FE3FF, acc, 0.35f), 0xFFE8FDFF}, null, Shader.TileMode.CLAMP));
                float m = U * 0.03f;
                c.drawRoundRect(new RectF(m, m, W - m, H - m), U * 0.04f, U * 0.04f, fp);
                fp.setShader(null); fp.setStyle(Paint.Style.FILL);
                break;
            }
            case T_VOID: {   // 1.22 vc32 (8): Nova's yin-yang video (looped, silent), representative frame in still exports
                if (voidV == null) voidV = new Nv132Void();
                voidV.draw(c, W, H, T, still);
                break;
            }
            case T_QUOTE: {
                fp.setShader(new LinearGradient(0, 0, 0, H, Nv120.mix(0xFF101018, acc, 0.18f), 0xFF08080C, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, W, H, fp); fp.setShader(null);
                break;
            }
            case T_STATS: {
                fp.setShader(new LinearGradient(0, 0, W * 0.4f, H, Nv120.mix(0xFF0D0B1A, acc, 0.28f), 0xFF06060B, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, W, H, fp); fp.setShader(null);
                break;
            }
            default: {   // Cosmos
                fp.setShader(new LinearGradient(0, 0, 0, H, new int[]{Nv120.mix(0xFF3B1E8F, acc, 0.35f), Nv120.mix(0xFF22105A, acc, 0.15f), 0xFF0C0718}, new float[]{0, 0.55f, 1}, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, W, H, fp); fp.setShader(null);
                fp.setShader(new RadialGradient(W * 0.75f, H * 0.25f, Math.max(W, H) * 0.45f, Nv120.alpha(Nv120.mix(0xFFB06CFF, acc, 0.4f), 90), 0, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, W, H, fp); fp.setShader(null);
                float U = Math.min(W, H);
                fp.setColor(0xCCFFFFFF);
                for (int i = 0; i < 90; i++) c.drawCircle(rnd(3, i * 2) * W, rnd(3, i * 2 + 1) * H, U * (0.0015f + 0.0025f * rnd(5, i)), fp);
            }
        }
    }

    void scrim(Canvas c, int W, int H) {
        fp.setShader(new LinearGradient(0, H * 0.3f, 0, H, 0x00000000, 0x99000000, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, fp); fp.setShader(null);
    }

    static float rnd(long seed, int i) {
        long h = (seed * 0x9E3779B97F4A7C15L) ^ (i * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29;
        return ((h >>> 40) & 0xFFFF) / 65535f;
    }

    /** Centre-crop b into r. */
    static void cropInto(Canvas c, Bitmap b, RectF r, Paint p) {
        float s = Math.max(r.width() / b.getWidth(), r.height() / b.getHeight());
        float sw = r.width() / s, sh = r.height() / s;
        android.graphics.Rect src = new android.graphics.Rect(Math.round((b.getWidth() - sw) / 2), Math.round((b.getHeight() - sh) / 2),
                Math.round((b.getWidth() + sw) / 2), Math.round((b.getHeight() + sh) / 2));
        c.drawBitmap(b, src, r, p);
    }

    static Bitmap blur(Bitmap src) {
        int w = 48, h = Math.max(8, Math.round(48f * src.getHeight() / Math.max(1, src.getWidth())));
        Bitmap s = Bitmap.createScaledBitmap(src, w, h, true);
        Bitmap o = Bitmap.createScaledBitmap(s, w * 6, h * 6, true);
        if (s != o) s.recycle();
        return o;
    }

    // =================================================================== photo layers (rounded card + optional glow / outline)
    void photo(Canvas c, int W, int H, Nv122LvR.Layer l, float U, Ps p, long T) {
        if (l.kind == 1) {   // NovarioN sticker (vector, sharp at any size, moves in Poster hidup)
            int sv = c.save();
            c.translate(l.cx * W, l.cy * H); c.rotate(l.rot);
            Nv131Sticker.draw(c, l.stk, l.w(W, H), l.stkStyle, p.acc, T, p.live, l.glow, l.outline);
            c.restoreToCount(sv);
            return;
        }
        if (l.bmp == null) return;
        if (l.kind == 2) { cutout(c, W, H, l, U, p); return; }
        float w = l.w(W, H), h = l.h(W, H);
        int sv = c.save();
        c.translate(l.cx * W, l.cy * H);
        c.rotate(l.rot);
        RectF r = new RectF(-w / 2, -h / 2, w / 2, h / 2);
        float rad = U * 0.03f;
        if (l.glow) {
            fp.setColor(Nv120.alpha(Nv120.mix(0xFFFFFFFF, p.acc, 0.4f), 200));
            fp.setMaskFilter(new BlurMaskFilter(U * 0.05f, BlurMaskFilter.Blur.OUTER));
            c.drawRoundRect(r, rad, rad, fp);
            fp.setMaskFilter(null);
        }
        Path clip = new Path(); clip.addRoundRect(r, rad, rad, Path.Direction.CW);
        int s2 = c.save(); c.clipPath(clip);
        c.drawBitmap(l.bmp, null, r, bp);
        c.restoreToCount(s2);
        if (l.outline) {
            fp.setStyle(Paint.Style.STROKE); fp.setStrokeWidth(U * 0.006f); fp.setColor(Nv120.mix(0xFFFFFFFF, p.acc, 0.35f));
            c.drawRoundRect(r, rad, rad, fp);
            fp.setStyle(Paint.Style.FILL);
        }
        c.restoreToCount(sv);
    }

    /** Person cut-out: drawn by its own shape (no frame); Pendar tepi = halo around the person, Garis tepi = rim. */
    void cutout(Canvas c, int W, int H, Nv122LvR.Layer l, float U, Ps p) {
        float w = l.w(W, H), h = l.h(W, H);
        int sv = c.save();
        c.translate(l.cx * W, l.cy * H);
        c.rotate(l.rot);
        RectF r = new RectF(-w / 2, -h / 2, w / 2, h / 2);
        if ((l.glow || l.outline) && l.mask == null) { try { l.mask = l.bmp.extractAlpha(); } catch (Throwable ignored) {} }
        if (l.glow && l.mask != null) {
            Paint g = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            g.setColor(Nv120.alpha(Nv120.mix(0xFFFFFFFF, p.acc, 0.45f), 235));
            g.setMaskFilter(new BlurMaskFilter(Math.max(1f, U * 0.035f), BlurMaskFilter.Blur.OUTER));
            c.drawBitmap(l.mask, null, r, g);
        }
        if (l.outline && l.mask != null) {
            Paint o = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            o.setColor(Nv120.mix(0xFFFFFFFF, p.acc, 0.25f));
            float d = Math.max(1f, U * 0.006f);
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6;
                float dx = (float) Math.cos(a) * d, dy = (float) Math.sin(a) * d;
                c.drawBitmap(l.mask, null, new RectF(r.left + dx, r.top + dy, r.right + dx, r.bottom + dy), o);
            }
        }
        c.drawBitmap(l.bmp, null, r, bp);
        c.restoreToCount(sv);
    }

    // =================================================================== song cards
    void cards(Canvas c, int W, int H, Ps p, long T) { Nv132Cards.draw(this, c, W, H, p, T); }   // 1.22 vc32 tasks 2 + 4

    // ---- Kaca 3D: frosted glass card tilted in perspective (NovarioN design), blur of what is behind it, theme tint
    final android.graphics.Camera cam = new android.graphics.Camera();
    final android.graphics.Matrix m3 = new android.graphics.Matrix();
    Bitmap bd; Canvas bdc;

    /** Small copy of the background + stars + photo layers; drawn scaled up it becomes the frosted blur behind the glass. */
    void backdrop(int W, int H, Ps p, long T) {
        int bw = Math.max(12, W / 22), bh = Math.max(12, H / 22);
        if (bd == null || bd.getWidth() != bw || bd.getHeight() != bh) {
            if (bd != null) bd.recycle();
            bd = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888); bdc = new Canvas(bd);
        }
        bd.eraseColor(0xFF000000);
        int sv = bdc.save();
        bdc.scale(bw / (float) W, bh / (float) H);
        try {
            float U = Math.min(W, H);
            background(bdc, W, H, p, T);
            p.fx.stars(bdc, W, H, T);
            for (Nv122LvR.Layer l : p.layers) photo(bdc, W, H, l, U, p, T);
        } catch (Throwable ignored) {}
        bdc.restoreToCount(sv);
    }

    RectF card3d(Canvas c, int W, int H, RectF r, PSong s, Ps p, float U, long T, int i, int n) {
        int acc = cBody != 0 ? cBody | 0xFF000000 : p.acc | 0xFF000000;   // r5-ps: own card colour
        float sway = p.live ? (float) Math.sin(T / 1700.0 + i * 1.3) * 5f : 0f;
        float ry = p.tilt * 24f * (n == 1 || i % 2 == 0 ? -1f : 1f) + sway, rx = p.tilt * 16f;
        cam.save();
        cam.setLocation(0, 0, -Math.max(8f, r.width() * 2.4f / 72f));
        cam.rotateX(rx); cam.rotateY(ry);
        cam.getMatrix(m3);
        cam.restore();
        m3.preTranslate(-r.centerX(), -r.centerY()); m3.postTranslate(r.centerX(), r.centerY());
        float rad = r.height() * 0.24f;
        Path shape = new Path(); shape.addRoundRect(r, rad, rad, Path.Direction.CW);
        Path scr = new Path(); shape.transform(m3, scr);
        RectF bounds = new RectF(); scr.computeBounds(bounds, true);
        // soft shadow below the floating card
        fp.setColor(0x73000000);
        fp.setMaskFilter(new BlurMaskFilter(Math.max(1f, U * 0.03f), BlurMaskFilter.Blur.NORMAL));
        int sv = c.save(); c.translate(U * 0.01f, U * 0.025f); c.drawPath(scr, fp); c.restoreToCount(sv);
        fp.setMaskFilter(null);
        // 1.22 vc32: soft accent halo around the floating glass
        fp.setColor(Nv120.alpha(acc, 90)); fp.setMaskFilter(new BlurMaskFilter(Math.max(1f, U * 0.04f), BlurMaskFilter.Blur.OUTER)); c.drawPath(scr, fp); fp.setMaskFilter(null);
        // frosted: blurred copy of what is behind the card
        if (bd != null) { sv = c.save(); c.clipPath(scr); c.drawBitmap(bd, null, new RectF(0, 0, W, H), bp); c.restoreToCount(sv); }
        sv = c.save();
        c.concat(m3);
        fp.setColor(cBody != 0 ? Nv120.alpha(cBody, 150) : Nv120.alpha(Nv120.mix(0xFFFFFFFF, acc, 0.35f), 64));   // r5-ps
        c.drawPath(shape, fp);
        int s2 = c.save(); c.clipPath(shape);
        // glass highlight + a light streak that slides across in Poster hidup
        fp.setShader(new LinearGradient(r.left, r.top, r.left + r.width() * 0.55f, r.bottom, 0x70FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRect(r, fp); fp.setShader(null);
        float k = p.live ? ((T / 3200f + i * 0.27f) % 1.6f) - 0.3f : 0.18f;
        float gx = r.left + r.width() * k;
        Path streak = new Path();
        streak.moveTo(gx, r.top); streak.lineTo(gx + r.height() * 0.5f, r.top); streak.lineTo(gx + r.height() * 0.1f, r.bottom); streak.lineTo(gx - r.height() * 0.4f, r.bottom); streak.close();
        fp.setColor(0x2EFFFFFF); c.drawPath(streak, fp);
        c.restoreToCount(s2);
        // rim: white -> accent -> white
        fp.setStyle(Paint.Style.STROKE); fp.setStrokeWidth(Math.max(1.5f, U * 0.005f));
        if (cRim != 0) { fp.setColor(cRim | 0xFF000000); fp.setStrokeWidth(Math.max(2f, U * 0.007f)); }   // r5-ps: own border colour
        else fp.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, new int[]{0xF2FFFFFF, Nv120.mix(0xFFFFFFFF, acc, 0.7f), 0xB3FFFFFF}, null, Shader.TileMode.CLAMP));
        c.drawPath(shape, fp);
        fp.setShader(null); fp.setStyle(Paint.Style.FILL);
        content(c, r, s, p, U, T, i, true);
        c.restoreToCount(sv);
        return bounds;
    }

    void card(Canvas c, RectF r, PSong s, Ps p, float U, long T, int i) {
        float rad = r.height() * 0.32f;
        boolean kristal = p.tpl == T_KRISTAL;
        fp.setColor(cBody != 0 ? Nv120.alpha(cBody, 200) : kristal ? 0x33DFFBFF : 0x2EFFFFFF);   // r5-ps
        c.drawRoundRect(r, rad, rad, fp);
        fp.setStyle(Paint.Style.STROKE); fp.setStrokeWidth(U * (cRim != 0 ? 0.006f : 0.004f));
        fp.setColor(cRim != 0 ? cRim | 0xFF000000 : kristal ? 0xCCE8FDFF : Nv120.alpha(Nv120.mix(0xFFFFFFFF, p.acc, 0.45f), 220));
        c.drawRoundRect(r, rad, rad, fp);
        fp.setStyle(Paint.Style.FILL);
        content(c, r, s, p, U, T, i, p.card == CARD_GLASS);
    }

    /** Cover, title, artist (+ play button and moving progress bar when controls). */
    void content(Canvas c, RectF r, PSong s, Ps p, float U, long T, int i, boolean controls) {
        float pad = r.height() * 0.14f, cs = r.height() - pad * 2;
        RectF cr = new RectF(r.left + pad * 1.6f, r.top + pad, r.left + pad * 1.6f + cs, r.top + pad + cs);
        if (s.cover != null) {
            Path cl = new Path(); cl.addRoundRect(cr, cs * 0.18f, cs * 0.18f, Path.Direction.CW);
            int sv = c.save(); c.clipPath(cl); cropInto(c, s.cover, cr, bp); c.restoreToCount(sv);
        } else { fp.setColor(p.acc | 0xFF000000); c.drawRoundRect(cr, cs * 0.18f, cs * 0.18f, fp); }
        float tx = cr.right + pad * 1.4f, tw = r.right - tx - r.height() * 1.3f;
        tp.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        boolean dk = cBody != 0 && Nv156PsPure.light(cBody);   // r5-ps: readable text on a light card colour
        tp.setTextSize(r.height() * 0.26f); tp.setColor(dk ? 0xFF1E1B25 : 0xFFFFFFFF);
        c.drawText(ell(s.s.title, tw), tx, r.top + r.height() * 0.45f, tp);
        tp.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        tp.setTextSize(r.height() * 0.19f); tp.setColor(dk ? 0xFF4A4552 : 0xCCFFFFFF);
        c.drawText(ell(s.s.artist == null ? "" : s.s.artist, tw), tx, r.top + r.height() * 0.72f, tp);
        if (controls) {
            // play button + progress bar (the bar moves in Poster hidup)
            float bx = r.right - r.height() * 0.95f, by = r.centerY() - r.height() * 0.08f, bs = r.height() * 0.16f;
            Path tri = new Path(); tri.moveTo(bx, by - bs); tri.lineTo(bx + bs * 1.6f, by); tri.lineTo(bx, by + bs); tri.close();
            fp.setColor(dk ? 0xFF1E1B25 : 0xFFFFFFFF); c.drawPath(tri, fp);
            float pl = r.right - r.height() * 1.25f, pr = r.right - r.height() * 0.30f, py = r.top + r.height() * 0.78f;
            fp.setStrokeWidth(Math.max(2f, U * 0.004f)); fp.setStrokeCap(Paint.Cap.ROUND);
            fp.setColor(dk ? 0x551E1B25 : 0x55FFFFFF); c.drawLine(pl, py, pr, py, fp);
            float prog = 0.25f + 0.5f * ((T / 6000f + i * 0.17f) % 1f);
            fp.setColor(dk ? 0xFF1E1B25 : 0xFFFFFFFF); c.drawLine(pl, py, pl + (pr - pl) * prog, py, fp);
            fp.setStrokeCap(Paint.Cap.BUTT);
        }
    }

    String ell(String s, float w) { return s == null ? "" : android.text.TextUtils.ellipsize(s, tp, Math.max(10, w), android.text.TextUtils.TruncateAt.END).toString(); }

    // =================================================================== Statistik template: ranking with listening time
    void stats(Canvas c, int W, int H, Ps p, long T) {
        cardsBox.setEmpty();
        if (p.card == CARD_NONE || p.songs.isEmpty()) return;
        float U = Math.min(W, H);
        float cw = Math.min(W * 0.86f, U * 0.86f) * p.cs, rh = U * 0.11f * p.cs, gap = U * 0.018f * p.cs;
        float left = p.cx * W - cw / 2, top = p.cy * H;
        tp.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        tp.setTextSize(U * 0.05f * p.cs); tp.setColor(0xFFFFFFFF);
        c.drawText(Nv105T.t("po131_stats_head"), left, top - U * 0.03f, tp);
        long max = 1;
        for (PSong s : p.songs) max = Math.max(max, s.playMs);
        for (int i = 0; i < p.songs.size(); i++) {
            PSong s = p.songs.get(i);
            RectF r = new RectF(left, top + i * (rh + gap), left + cw, top + i * (rh + gap) + rh);
            fp.setColor(0x24FFFFFF); c.drawRoundRect(r, rh * 0.3f, rh * 0.3f, fp);
            float frac = s.playMs > 0 ? s.playMs / (float) max : 0f;
            fp.setColor(Nv120.alpha(p.acc, 110));
            c.drawRoundRect(new RectF(r.left, r.top, r.left + Math.max(rh * 0.6f, r.width() * frac), r.bottom), rh * 0.3f, rh * 0.3f, fp);
            tp.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            tp.setTextSize(rh * 0.42f); tp.setColor(0xFFFFFFFF);
            c.drawText(String.valueOf(i + 1), r.left + rh * 0.3f, r.centerY() + rh * 0.15f, tp);
            RectF cr = new RectF(r.left + rh * 0.85f, r.top + rh * 0.14f, r.left + rh * 0.85f + rh * 0.72f, r.bottom - rh * 0.14f);
            if (s.cover != null) cropInto(c, s.cover, cr, bp);
            float tx = cr.right + rh * 0.25f, tw = r.right - tx - rh * 1.6f;
            tp.setTextSize(rh * 0.27f);
            c.drawText(ell(s.s.title, tw), tx, r.top + rh * 0.45f, tp);
            tp.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            tp.setTextSize(rh * 0.21f); tp.setColor(0xCCFFFFFF);
            c.drawText(ell(s.s.artist == null ? "" : s.s.artist, tw), tx, r.top + rh * 0.76f, tp);
            String m = s.playMs >= 0 ? Nv105T.f("po131_min", Math.round(s.playMs / 60000f)) : "";
            tp.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); tp.setTextSize(rh * 0.24f); tp.setColor(0xFFFFFFFF);
            c.drawText(m, r.right - rh * 0.25f - tp.measureText(m), r.centerY() + rh * 0.09f, tp);
            if (i == 0) cardsBox.set(r); else cardsBox.union(r);
        }
    }

    // =================================================================== lyric quote
    String quoteText(Ps p) {
        if (p.quoteText != null && p.quoteText.trim().length() > 0) return p.quoteText.trim();
        if (p.songs.isEmpty()) return Nv105T.t("po131_quote_ph");
        PSong s = p.songs.get(Math.max(0, Math.min(p.quoteSong, p.songs.size() - 1)));
        Nv121Lrc.Lyrics L = s.L;
        if (L != null && !L.empty()) {
            // a lyric line from the middle of the song as a default quote
            Nv121Lrc.Line ln = L.lines.get(Math.min(L.lines.size() - 1, L.lines.size() / 3));
            if (ln.text != null && ln.text.trim().length() > 0) return ln.text.trim();
        }
        return s.s.title;
    }

    void quote(Canvas c, int W, int H, Ps p) {
        float U = Math.min(W, H);
        if (Nv122Font.none(p.font)) { quoteBox.setEmpty(); return; }
        String q = quoteText(p);
        int bw = Math.round(W * p.qw);
        float left = p.qx * W - bw / 2f, top = p.qy * H;
        tp.setTypeface(Nv122Font.ui(p.font));
        tp.setTextSize(U * (p.tpl == T_QUOTE ? 0.085f : 0.062f) * p.qs);
        tp.setColor(p.qColor);
        boolean dark = Nv120.rl(p.qColor) < 0.2;
        if (p.fx.is(Nv122Fx.GLOW) && !dark) tp.setShadowLayer(p.fx.glowR(U), 0, 0, Nv120.alpha(p.qColor, 235));
        else tp.setShadowLayer(U * 0.01f, 0, U * 0.003f, dark ? 0xAAFFFFFF : 0xAA000000);
        Layout.Alignment al = p.qAlign == Nv122LvR.AL_LEFT ? Layout.Alignment.ALIGN_NORMAL : p.qAlign == Nv122LvR.AL_RIGHT ? Layout.Alignment.ALIGN_OPPOSITE : Layout.Alignment.ALIGN_CENTER;
        // big quote mark
        TextPaint mk = new TextPaint(tp);
        mk.setTextSize(tp.getTextSize() * 1.6f); mk.setColor(Nv120.alpha(Nv120.mix(p.qColor, p.acc, 0.5f), 200));
        float markH = mk.getTextSize() * 0.55f;
        c.drawText("\u201C", left, top + markH, mk);
        StaticLayout sl = new StaticLayout(q, tp, Math.max(10, bw), al, 1.05f, 0f, false);
        int sv = c.save(); c.translate(left, top + markH * 0.9f); sl.draw(c); c.restoreToCount(sv);
        float y = top + markH * 0.9f + sl.getHeight();
        tp.clearShadowLayer();
        if (!p.songs.isEmpty()) {
            PSong s = p.songs.get(Math.max(0, Math.min(p.quoteSong, p.songs.size() - 1)));
            TextPaint sp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            sp.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            sp.setTextSize(U * 0.028f * p.qs); sp.setColor(Nv120.alpha(p.qColor, 200));
            String cr = s.s.title + (s.s.artist == null || s.s.artist.length() == 0 ? "" : "  \u00B7  " + s.s.artist);
            StaticLayout l2 = new StaticLayout(cr, sp, Math.max(10, bw), al, 1f, 0f, false);
            sv = c.save(); c.translate(left, y + U * 0.015f); l2.draw(c); c.restoreToCount(sv);
            y += U * 0.015f + l2.getHeight();
        }
        quoteBox.set(left, top, left + bw, y);
    }

    // =================================================================== texts, brand, QR
    void texts(Canvas c, int W, int H, Ps p) {
        textBoxes.clear();
        float U = Math.min(W, H);
        for (Txt t : p.texts) {
            if (t.s == null || t.s.trim().length() == 0) { textBoxes.add(new RectF()); continue; }
            TextPaint q = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            q.setTypeface(t.font >= 0 ? Nv122Font.ui(t.font) : Typeface.create("sans-serif", t.bold ? Typeface.BOLD : Typeface.NORMAL));
            if (t.bold && t.font >= 0) q.setFakeBoldText(true);
            q.setTextSize(U * 0.045f * t.size); q.setColor(t.color);
            q.setShadowLayer(U * 0.008f, 0, U * 0.002f, Nv120.rl(t.color) < 0.2 ? 0x88FFFFFF : 0x88000000);
            int bw = Math.round(W * 0.9f);
            StaticLayout sl = new StaticLayout(t.s, q, bw, Layout.Alignment.ALIGN_CENTER, 1.05f, 0f, false);
            float w = 0; for (int i = 0; i < sl.getLineCount(); i++) w = Math.max(w, sl.getLineWidth(i));
            float left = t.x * W - bw / 2f, top = t.y * H - sl.getHeight() / 2f;
            int sv = c.save(); c.translate(left, top); sl.draw(c); c.restoreToCount(sv);
            textBoxes.add(new RectF(t.x * W - w / 2, top, t.x * W + w / 2, top + sl.getHeight()));
        }
    }

    void brand(Canvas c, int W, int H, Ps p) {
        float U = Math.min(W, H);
        tp.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tp.setTextSize(U * 0.042f); tp.setColor(0xEEFFFFFF);
        tp.setShadowLayer(U * 0.01f, 0, 0, Nv120.alpha(p.acc, 200));
        float m = U * 0.055f;
        boolean left = !(p.qr != QR_NONE && p.qrPos == 1);
        String s = "NovarioN";
        float x = left ? m : W - m - tp.measureText(s);
        c.drawText(s, x, H - m, tp);
        tp.clearShadowLayer();
    }

    void qr(Canvas c, int W, int H, Ps p) {
        qrBox.setEmpty();
        if (p.qr == QR_NONE || p.qrUrl == null) return;
        if (qrBmp == null || !p.qrUrl.equals(qrFor)) {
            boolean[][] m = Nv112Qr.encode(p.qrUrl);
            if (m == null) return;
            if (qrBmp != null) qrBmp.recycle();
            qrBmp = Nv120List.qr(m, 8); qrFor = p.qrUrl;
        }
        float U = Math.min(W, H), s = U * 0.17f, m = U * 0.05f;
        float x = p.qrPos == 0 || p.qrPos == 2 ? W - m - s : m, y = p.qrPos <= 1 ? H - m - s : m;
        RectF r = new RectF(x, y, x + s, y + s);
        fp.setColor(0xFFFFFFFF); c.drawRoundRect(new RectF(r.left - U * 0.008f, r.top - U * 0.008f, r.right + U * 0.008f, r.bottom + U * 0.008f), U * 0.012f, U * 0.012f, fp);
        Paint np = new Paint(); np.setFilterBitmap(false);
        c.drawBitmap(qrBmp, null, r, np);
        TextPaint q = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        q.setTextSize(U * 0.022f); q.setColor(0xDDFFFFFF);
        String lbl = Nv105T.t(p.qr == QR_LISTEN ? "po131_qr_listen" : "po131_qr_list");
        float lw = q.measureText(lbl);
        float lx = p.qrPos == 0 || p.qrPos == 2 ? r.left - U * 0.02f - lw : r.right + U * 0.02f;
        c.drawText(lbl, lx, r.bottom - U * 0.005f, q);
        qrBox.set(r);
    }

    void release() {
        if (scene != null) { scene.recycle(); scene = null; sc = null; }
        water.release();
        if (voidV != null) { voidV.release(); voidV = null; }
        if (qrBmp != null) { qrBmp.recycle(); qrBmp = null; }
        blurCover = null; blurFrom = null;
        if (bd != null) { bd.recycle(); bd = null; bdc = null; }
    }
}
