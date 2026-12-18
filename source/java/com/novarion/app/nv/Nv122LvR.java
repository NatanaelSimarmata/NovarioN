package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Region;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.22: lyric-video renderer (shared by preview and export, so both look the same).
 * Coordinates are output pixels (W x H). Draw order:
 *   under:   background (dark / black / colour / photo) + stars + clouds   (skipped when the background is a video)
 *   [GL:     background video, video layers]
 *   overlay: (stars + clouds when the background is a video) photo layers, layer frames, title + lyrics, sticker, sunlight.
 */
final class Nv122LvR {
    static final int BG_DARK = 0, BG_BLACK = 1, BG_COLOR = 2, BG_PHOTO = 3, BG_VIDEO = 4;
    static final int A_FADE = 0, A_TYPE = 1, A_POP = 2, A_SLIDE = 3, A_KARAOKE = 4, A_BIG = 5, A_SCROLL = 6, A_BOX = 7, N_ANIM = 8;
    static final int AL_LEFT = 0, AL_CENTER = 1, AL_RIGHT = 2;

    static final class Layer {
        boolean video; Uri u; Bitmap bmp; int iw = 1, ih = 1;
        boolean mute = true; int vol = 100;   // 1.22c task 4+5: video layer's own sound
        float cx = 0.5f, cy = 0.5f, s = 0.6f, rot = 0f;   // centre (0..1), width as a fraction of min(W, H), degrees
        boolean glow, outline;
        Nv131Anim.Set an = new Nv131Anim.Set();   // 1.22 vc31 task 5: layer animation (default off)
        int seed = (int) (Math.random() * 100000);
        // 1.22 vc31 Poster rev.: 0 = photo, 1 = NovarioN sticker (drawn in code), 2 = person cut-out (bmp has alpha). Video lirik only uses 0.
        int kind = 0, stk = 0, stkStyle = 0; Bitmap orig, mask; int origW = 1, origH = 1;
        float w(int W, int H) { return s * Math.min(W, H); }
        float h(int W, int H) { return w(W, H) * ih / (float) Math.max(1, iw); }
        Layer copy() { Layer l = new Layer(); l.video = video; l.u = u; l.bmp = bmp; l.iw = iw; l.ih = ih; l.cx = cx; l.cy = cy; l.s = s; l.rot = rot; l.glow = glow; l.outline = outline; l.mute = mute; l.vol = vol; l.an = an.copy(); l.seed = seed; l.kind = kind; l.stk = stk; l.stkStyle = stkStyle; l.orig = orig; l.mask = mask; l.origW = origW; l.origH = origH; return l; }
        /** Pixel corners TL, TR, BL, BR. */
        float[] corners(int W, int H) {
            float w = w(W, H) / 2, h = h(W, H) / 2, x = cx * W, y = cy * H;
            double r = Math.toRadians(rot); float co = (float) Math.cos(r), si = (float) Math.sin(r);
            float[] d = {-w, -h, w, -h, -w, h, w, h}, o = new float[8];
            for (int k = 0; k < 4; k++) { o[2 * k] = x + d[2 * k] * co - d[2 * k + 1] * si; o[2 * k + 1] = y + d[2 * k] * si + d[2 * k + 1] * co; }
            return o;
        }
    }

    static final class St {
        int bg = BG_DARK, bgColor = 0xFF1A1030; Bitmap bgPhoto; Uri bgVideo;
        Uri bgUri;   // 1.22 vc32 task 9: picked background photo (saved projects re-open it)
        boolean bgMute = true; int bgVol = 100;   // 1.22c task 4+5
        int font = 0, color = 0xFFFFFFFF, anim = A_FADE, align = AL_CENTER;
        float tx = 0.5f, ty = 0.56f, tw = 0.84f, ts = 1f;   // text block: centre x, top y, width fraction, size scale
        boolean header = false; String tag = "";
        boolean sticker = false; float sx = 0.5f, sy = 0.14f, ss = 1f;
        String custom = "";
        int ratio = 0;   // 0 = 9:16, 1 = 1:1, 2 = 16:9
        int acc = 0xFF1ED760;   // playlist-style video: theme colour
        final List<Layer> layers = new ArrayList<Layer>();
        Nv122Fx fx = new Nv122Fx();
        // 1.22 vc31 task 5: animations of the lyrics block, the song sticker and the playlist list (default off)
        Nv131Anim.Set aText = new Nv131Anim.Set(), aStk = new Nv131Anim.Set(), aList = new Nv131Anim.Set();
        Nv132Sin sin = new Nv132Sin();   // 1.22 vc32 task 5 / vc38 sin: Template style (Standar / Gaya Spotify)
        Nv138Gulir gul = new Nv138Gulir();   // vc38 sin: Gulir Spotify (Efek, default off)
        Nv138Xfade xf = new Nv138Xfade();    // vc38 sin: Crossfade (Audio, default off)
        Nv158Aud.Smart aud = new Nv158Aud.Smart();   // r7-aud: Smart Auto Mix (Audio, default off)
        Nv152VtSt tp = new Nv152VtSt();      // 1.23 C23–C27 (vt): built-in template ("" = Standar / Gaya Spotify)
        St copy() {
            St c = new St();
            c.bg = bg; c.bgColor = bgColor; c.bgPhoto = bgPhoto; c.bgVideo = bgVideo; c.bgMute = bgMute; c.bgVol = bgVol;
            c.font = font; c.color = color; c.anim = anim; c.align = align;
            c.tx = tx; c.ty = ty; c.tw = tw; c.ts = ts; c.header = header; c.tag = tag;
            c.sticker = sticker; c.sx = sx; c.sy = sy; c.ss = ss; c.custom = custom; c.ratio = ratio; c.acc = acc;
            for (Layer l : layers) c.layers.add(l.copy());
            c.fx = fx.copy();
            c.aText = aText.copy(); c.aStk = aStk.copy(); c.aList = aList.copy();
            c.sin = sin.copy(); c.bgUri = bgUri;
            c.gul = gul.copy(); c.xf = xf.copy();   // vc38 sin
            c.aud = aud == null ? new Nv158Aud.Smart() : aud.copy();   // r7-aud
            c.tp = tp.copy();   // 1.23 vt
            return c;
        }
        // 1.22 vc31 task 7: the 8 sizes of Poster. Index 0-2 kept (0 = 9:16, 1 = 1:1, 2 = 16:9); all sides multiples of 8.
        static final String[] RN = {"9:16", "1:1", "16:9", "4:5", "3:4", "4:3", "2:3", "3:2"};
        static final int[] RW = {1080, 1080, 1920, 1024, 1080, 1440, 1056, 1584};
        static final int[] RH = {1920, 1080, 1080, 1280, 1440, 1080, 1584, 1056};
        static final int[] ORDER = {0, 2, 3, 1, 4, 5, 6, 7};   // shown like Poster: 9:16, 16:9, 4:5, 1:1, 3:4, 4:3, 2:3, 3:2
        int W() { return RW[ratio >= 0 && ratio < RW.length ? ratio : 0]; }
        int H() { return RH[ratio >= 0 && ratio < RH.length ? ratio : 0]; }
        boolean tall() { return H() > W() * 1.25f; }
        boolean wide() { return W() > H(); }
    }

    final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final TextPaint hp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF textBox = new RectF();   // last drawn text block (for touch)
    // r7-perf: StaticLayout cache (title/artist/lyric/scroll3 rebuilt layouts every frame; layout
    // depends only on text+width+size+typeface+spacing+align, paint colour/alpha/shadow apply at draw).
    final TextPaint dp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private static final int LAY_CAP = 12;
    private final String[] layTxt = new String[LAY_CAP];
    private final StaticLayout[] layVal = new StaticLayout[LAY_CAP];
    private final long[] layKey = new long[LAY_CAP];
    private int layNext;
    private LinearGradient underGrad; private int underW = -1, underH = -1;
    private final int[] scIdx = new int[4];
    private final float[] scAl = new float[4];
    private final StaticLayout[] scLs = new StaticLayout[4];
    private final float[] scHs = new float[4];

    static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    static float ease(float x) { x = clamp(x); return 1 - (1 - x) * (1 - x) * (1 - x); }

    // =================================================================== under
    void under(Canvas c, int W, int H, St st, long T) {
        switch (st.bg) {
            case BG_COLOR: c.drawColor(st.bgColor | 0xFF000000); break;
            case BG_PHOTO:
                c.drawColor(0xFF000000);
                if (st.bgPhoto != null) Nv121Render.crop(c, st.bgPhoto, W, H, bp);
                break;
            case BG_VIDEO: c.drawColor(0xFF000000); break;
            default:
                if (underGrad == null || underW != W || underH != H) { underW = W; underH = H; underGrad = new LinearGradient(0, 0, W * 0.3f, H, 0xFF0B0A14, 0xFF030306, Shader.TileMode.CLAMP); }   // r7-perf
                fp.setShader(underGrad);
                c.drawRect(0, 0, W, H, fp);
                fp.setShader(null);
        }
        bgFx(c, W, H, st, T);
    }

    /** Background effects. 1.22b: clouds are drawn in the overlay (above the photo layers) so they stay visible. */
    void bgFx(Canvas c, int W, int H, St st, long T) {
        st.fx.stars(c, W, H, T);
    }

    // =================================================================== overlay
    /** 1.22 vc30 task 6: frame of the video background / video layers (upright, any size) so the water can reflect them. */
    volatile Bitmap vbg;
    Bitmap scene; Canvas sc;
    final Nv122Water water = new Nv122Water();

    void over(Canvas c, int W, int H, St st, List<Nv122.Clip> clips, long T, boolean bgUnder, Object selected) {
        float U = Math.min(W, H);
        body(c, W, H, st, clips, T, bgUnder);
        if (st.fx.is(Nv122Fx.WATER)) {
            // 1.22 vc30 task 6: "Pantulan air" in Video lirik too: mirror of everything above the water line
            if (scene == null || scene.getWidth() != W || scene.getHeight() != H) {
                if (scene != null) scene.recycle();
                scene = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                sc = new Canvas(scene);
            }
            scene.eraseColor(0xFF000000);
            Bitmap v = vbg;
            if (v != null && !v.isRecycled()) sc.drawBitmap(v, null, new RectF(0, 0, W, H), bpw);
            else if (bgUnder) under(sc, W, H, st, T);
            RectF tb = new RectF(textBox);
            body(sc, W, H, st, clips, T, bgUnder);
            textBox.set(tb);
            water.draw(c, scene, W, H, st.fx.amt[Nv122Fx.WATER], T);
        }
        st.fx.sun(c, W, H, T);
        if (selected != null) {
            fp.setStyle(Paint.Style.STROKE); fp.setStrokeWidth(U * 0.005f);
            fp.setPathEffect(new android.graphics.DashPathEffect(new float[]{U * 0.02f, U * 0.012f}, 0));
            fp.setColor(0xE6FFFFFF);
            if (selected instanceof Layer) {
                float[] q = ((Layer) selected).corners(W, H);
                Path p = new Path(); p.moveTo(q[0], q[1]); p.lineTo(q[2], q[3]); p.lineTo(q[6], q[7]); p.lineTo(q[4], q[5]); p.close();
                c.drawPath(p, fp);
            } else if (selected == TEXT) c.drawRect(textBox, fp);
            else if (selected == STICKER) c.drawRect(stickerRect(W, H, st), fp);
            fp.setPathEffect(null); fp.setStyle(Paint.Style.FILL);
        }
    }

    final Paint bpw = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    void body(Canvas c, int W, int H, St st, List<Nv122.Clip> clips, long T, boolean bgUnder) {
        if (!bgUnder) bgFx(c, W, H, st, T);
        float U = Math.min(W, H);
        // video layers: only frames (the picture itself is drawn underneath by GL / TextureView)
        final long tot = total(clips);
        // 1.22 vc31 task 5: every layer can carry its own animation (same maths in preview and export)
        for (Layer l : st.layers) if (l.video) animFrame(c, W, H, l, U, false, T, tot);
        for (Layer l : st.layers) if (!l.video) animFrame(c, W, H, l, U, true, T, tot);
        st.fx.clouds(c, W, H, T);
        // readability scrim only on photo/video backgrounds
        if (st.bg == BG_PHOTO || st.bg == BG_VIDEO) {
            boolean darkText = Nv120.rl(st.color) < 0.2;
            fp.setShader(new LinearGradient(0, H * 0.25f, 0, H, darkText ? 0x00FFFFFF : 0x00000000, darkText ? 0x80FFFFFF : 0x8C000000, Shader.TileMode.CLAMP));
            c.drawRect(0, H * 0.25f, W, H, fp);
            fp.setShader(null);
        }
        int k = Nv122.clipAt(clips, T);
        Nv122.Clip cl = k >= 0 ? clips.get(k) : null;
        long songT = cl == null ? 0 : cl.songT(T - Nv122.offset(clips, k));   // 1.22c: follows the tempo
        final int fW = W, fH = H; final St fst = st; final Nv122.Clip fcl = cl; final long fsT = songT;
        if (st.aText.any()) {
            RectF last = new RectF(textBox);
            float px = st.tx * W, py = last.isEmpty() ? st.ty * H + U * 0.1f : last.centerY();
            an.draw(c, st.aText, T, tot, 17, px, py, U, new Nv131Anim.Draw() { public void draw(Canvas k) { text(k, fW, fH, fst, fcl, fsT); } });
            if (textBox.isEmpty()) textBox.set(last);
        } else if (cl != null && Nv138Xfade.window(st.xf, clips, T) > 0) {   // vc38 sin: lyric cross-dissolve inside a Crossfade window
            Nv138Xfade.lyrics(c, st, clips, T, new Nv138Xfade.LyricDraw() { public void draw(Canvas q, Nv122.Clip x, long sT) { text(q, fW, fH, fst, x, sT); } });
        } else text(c, W, H, st, cl, songT);
        if (st.sticker && cl != null) {
            final Nv121Render.Style ss = new Nv121Render.Style();
            ss.sx = st.sx; ss.sy = st.sy; ss.ss = st.ss * (U / W);
            if (st.aStk.any()) {
                RectF r = stickerRect(W, H, st);
                an.draw(c, st.aStk, T, tot, 29, r.centerX(), r.centerY(), U, new Nv131Anim.Draw() { public void draw(Canvas k) { r121.sticker(k, fW, fH, fcl.cover, fcl.s.title, fcl.s.artist, ss); } });
            } else r121.sticker(c, W, H, cl.cover, cl.s.title, cl.s.artist, ss);
        }
    }

    final Nv131Anim an = new Nv131Anim();
    static long total(List<Nv122.Clip> clips) { return clips == null || clips.isEmpty() ? 1 : Math.max(1, Nv297ProjPure.clampTotal(Nv122.span(clips))); }   // 297: maks 10 menit

    void animFrame(Canvas c, final int W, final int H, final Layer l, final float U, final boolean draw, long T, long tot) {
        if (!l.an.any()) { frame(c, W, H, l, U, draw); return; }
        if (!draw) {
            // video layer: the picture itself moves in GL / TextureView; here only its frame + light flash follow
            Nv131Anim.S s = new Nv131Anim.S();
            Nv131Anim.eval(l.an, T, tot, l.seed, s);
            if (Nv131Anim.hidden(s)) return;
            int sv = c.save();
            c.concat(Nv131Anim.matrix(s, l.cx * W, l.cy * H, U));
            frame(c, W, H, l, U, false);
            if (s.bright > 0.01f) {
                float w = l.w(W, H), h = l.h(W, H);
                c.translate(l.cx * W, l.cy * H); c.rotate(l.rot);
                fp.setColor(Nv120.alpha(0xFFFFFFFF, Math.round(150 * s.bright * s.alpha)));
                c.drawRect(-w / 2, -h / 2, w / 2, h / 2, fp);
            }
            c.restoreToCount(sv);
            return;
        }
        an.draw(c, l.an, T, tot, l.seed, l.cx * W, l.cy * H, U, new Nv131Anim.Draw() { public void draw(Canvas k) { frame(k, W, H, l, U, true); } });
    }

    void releaseWater() {
        if (scene != null) { scene.recycle(); scene = null; sc = null; }
        water.release();
        Bitmap v = vbg; vbg = null; if (v != null) v.recycle();
    }

    static final Object TEXT = new Object(), STICKER = new Object();
    final Nv121Render r121 = new Nv121Render();

    static RectF stickerRect(int W, int H, St st) {
        Nv121Render.Style ss = new Nv121Render.Style();
        ss.sx = st.sx; ss.sy = st.sy; ss.ss = st.ss * (Math.min(W, H) / (float) W);
        return Nv121Render.stickerRect(W, H, ss);
    }

    /** Photo layer (draw=true) or the glow / outline of any layer. */
    void frame(Canvas c, int W, int H, Layer l, float U, boolean draw) {
        float w = l.w(W, H), h = l.h(W, H);
        int sv = c.save();
        c.translate(l.cx * W, l.cy * H);
        c.rotate(l.rot);
        RectF r = new RectF(-w / 2, -h / 2, w / 2, h / 2);
        if (l.glow) {
            int s2 = c.save();
            c.clipRect(r, Region.Op.DIFFERENCE);
            fp.setColor(0xCCFFFFFF);
            fp.setMaskFilter(new BlurMaskFilter(U * 0.05f, BlurMaskFilter.Blur.OUTER));
            c.drawRect(r, fp);
            fp.setColor(0x80FFE9C4);
            fp.setMaskFilter(new BlurMaskFilter(U * 0.11f, BlurMaskFilter.Blur.OUTER));
            c.drawRect(r, fp);
            fp.setMaskFilter(null);
            c.restoreToCount(s2);
        }
        if (draw && l.bmp != null) c.drawBitmap(l.bmp, null, r, bp);
        if (l.outline) {
            fp.setStyle(Paint.Style.STROKE); fp.setStrokeWidth(U * 0.008f); fp.setColor(0xFFFFFFFF);
            c.drawRect(r, fp);
            fp.setStyle(Paint.Style.FILL);
        }
        c.restoreToCount(sv);
    }

    Layout.Alignment al(St st) { return st.align == AL_LEFT ? Layout.Alignment.ALIGN_NORMAL : st.align == AL_RIGHT ? Layout.Alignment.ALIGN_OPPOSITE : Layout.Alignment.ALIGN_CENTER; }

    StaticLayout lay(CharSequence s, TextPaint p, int w, St st, float spacing) {
        // r7-perf: plain strings cached; spannables (typewriter/big-word spans change per frame) bypass.
        if (!(s instanceof String)) return new StaticLayout(s, p, Math.max(10, w), al(st), spacing, 0f, false);
        String txt = (String) s;
        long key = ((long) System.identityHashCode(p) << 40) ^ ((long) Math.max(10, w) << 20)
                ^ Float.floatToIntBits(p.getTextSize()) ^ (Float.floatToIntBits(spacing) * 31L)
                ^ (st.align * 131L) ^ System.identityHashCode(p.getTypeface());
        for (int i = 0; i < LAY_CAP; i++)
            if (layVal[i] != null && layKey[i] == key && txt.equals(layTxt[i])) return layVal[i];
        StaticLayout v = new StaticLayout(s, p, Math.max(10, w), al(st), spacing, 0f, false);
        int slot = layNext;
        layNext = (layNext + 1) % LAY_CAP;
        layTxt[slot] = txt; layVal[slot] = v; layKey[slot] = key;
        return v;
    }

    /** 1.22 vc32 task 5: when set (Gaya Spotify next-row lyric) the text gets a soft glow of this colour instead of the default shadow. */
    int glowOverride;

    /** 1.22 vc32 task 5: height of the lyric block that lyric() would draw now (0 if none). */
    float measure(St st, Nv121Lrc.Lyrics L, long songT, int bw, float size) {
        if (Nv122Font.none(st.font) || L == null || L.empty()) return 0;
        int i = L.at(songT);
        if (i < 0) return 0;
        setFont(st, size);
        String raw = st.anim == A_BIG ? upper(L.lines.get(i).text) : L.lines.get(i).text;
        return lay(raw == null ? "" : raw, tp, bw, st, 1.08f).getHeight();
    }

    void glow(TextPaint p, St st, float U, float a) {
        if (glowOverride != 0 && !st.fx.is(Nv122Fx.GLOW)) { p.setShadowLayer(U * 0.022f, 0, 0, Nv120.alpha(glowOverride, Math.round(200 * a))); return; }
        boolean dark = Nv120.rl(st.color) < 0.2;
        if (st.fx.is(Nv122Fx.GLOW) && !dark) p.setShadowLayer(st.fx.glowR(U), 0, 0, Nv120.alpha(st.color, Math.round(235 * a)));
        else p.setShadowLayer(U * 0.010f, 0, U * 0.003f, Nv120.alpha(dark ? 0xFFFFFFFF : 0xFF000000, Math.round(190 * a)));
    }

    void text(Canvas c, int W, int H, St st, Nv122.Clip cl, long songT) {
        float U = Math.min(W, H);
        int bw = Math.round(W * st.tw);
        float left = st.tx * W - bw / 2f, top = st.ty * H;
        float y = top;
        boolean noLyr = Nv122Font.none(st.font);
        Typeface tf = Nv122Font.ui(st.font);
        float hTop = y;
        if (st.header && cl != null) {
            hp.setTypeface(tf);
            hp.setTextSize(U * 0.075f * st.ts);
            hp.setColor(st.color);
            glow(hp, st, U, 1f);
            StaticLayout t1 = lay(cl.s.title == null ? "" : cl.s.title, hp, bw, st, 1.0f);
            int sv = c.save(); c.translate(left, y); t1.draw(c); c.restoreToCount(sv);
            y += t1.getHeight() + U * 0.01f;
            String sub = (cl.s.artist == null ? "" : cl.s.artist) + (st.tag != null && st.tag.trim().length() > 0 ? "  \u2022  " + st.tag.trim() : "");
            if (sub.length() > 0) {
                hp.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
                hp.setTextSize(U * 0.036f * st.ts);
                hp.setColor(Nv120.mix(st.color, Nv120.rl(st.color) < 0.2 ? 0xFFFFFFFF : 0xFF000000, 0.18f));
                StaticLayout t2 = lay(sub, hp, bw, st, 1.0f);
                sv = c.save(); c.translate(left, y); t2.draw(c); c.restoreToCount(sv);
                y += t2.getHeight();
            }
            hp.clearShadowLayer();
            y += U * 0.04f;
        }
        float lineTop = y;
        float lineH = U * 0.066f * st.ts * 2.1f;
        if (!noLyr) {
            Nv121Lrc.Lyrics L = cl == null ? null : cl.L;
            if (L != null && !L.empty()) lineH = Math.max(lineH, lyric(c, left, lineTop, bw, st, L, songT, U, U * 0.066f * st.ts));
            else {
                String s = st.custom != null && st.custom.trim().length() > 0 ? st.custom.trim() : (st.header || cl == null ? "" : cl.s.title);
                if (s != null && s.length() > 0) {
                    Nv121Lrc.Line ln = new Nv121Lrc.Line();
                    ln.text = s; ln.t = cl == null ? 0 : cl.start; ln.end = Long.MAX_VALUE / 4;
                    setFont(st, U * 0.066f * st.ts);
                    lineH = Math.max(lineH, line(c, left, lineTop, bw, ln, songT, st, U));
                }
            }
        }
        textBox.set(left, hTop, left + bw, Math.max(lineTop + lineH, hTop + U * 0.08f));
    }

    void setFont(St st, float size) {
        Typeface tf = Nv122Font.ui(st.font);
        tp.setTypeface(tf);
        tp.setTextSize(st.anim == A_BIG ? size * 1.3f : size);
    }

    /** Lyric of the moment at song time songT (all animations, + optional shatter). Returns the block height. Also used by the playlist video. */
    float lyric(Canvas c, float left, float top, int bw, St st, Nv121Lrc.Lyrics L, long songT, float U, float size) {
        if (Nv122Font.none(st.font) || L == null || L.empty()) return 0;
        setFont(st, size);
        int i = L.at(songT);
        if (st.anim == A_SCROLL) return scroll3(c, left, top, bw, st, L, i, songT, U);
        float h = 0;
        if (i >= 0) {
            Nv121Lrc.Line ln = L.lines.get(i);
            if (songT < ln.end) h = line(c, left, top, bw, ln, songT, st, U);
        }
        if (st.fx.is(Nv122Fx.SHATTER)) {
            int j = i >= 0 && songT >= L.lines.get(i).end ? i : i - 1;
            if (j >= 0) {
                Nv121Lrc.Line pv = L.lines.get(j);
                if (songT >= pv.end && songT < pv.end + 520) shatter(c, left, top, bw, pv, songT - pv.end, st, U);
            }
        }
        return h;
    }

    int dimOf(int col) { return Nv120.alpha(Nv120.mix(col, 0xFF808080, 0.35f), 120); }

    static String upper(String s) {
        String u = s.toUpperCase(java.util.Locale.ROOT);
        return u.length() == s.length() ? u : s;
    }

    float line(Canvas c, float left, float top, int bw, Nv121Lrc.Line ln, long tMs, St st, float U) {
        long dt = tMs - ln.t;
        float in = ease(dt / 380f);
        float out = ln.end > Long.MAX_VALUE / 8 ? 1f : clamp((ln.end - tMs) / 260f);
        if (st.fx.is(Nv122Fx.SHATTER)) out = 1f;   // the shatter takes over the exit
        float alpha = 1f, scale = 1f, dy = 0f;
        String raw = st.anim == A_BIG ? upper(ln.text) : ln.text;
        CharSequence text = raw;
        int n = raw.length();
        float sung = -1; int cursor = -1;
        switch (st.anim) {
            case A_TYPE: {   // typewriter with a blinking cursor, typing follows the singing (word timing)
                float p = Nv122K.pos(ln, tMs);
                int k = (int) Math.min(n, Math.ceil(p));
                SpannableString sp = new SpannableString(raw);
                if (k < n) sp.setSpan(new Nv122K.Hide(), k, n, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                text = sp; cursor = k; alpha = out; break;
            }
            case A_POP: {
                float x = clamp(dt / 320f);
                scale = x < 0.7f ? 0.6f + 0.5f * (x / 0.7f) : 1.1f - 0.1f * ((x - 0.7f) / 0.3f);
                alpha = Math.min(clamp(dt / 160f), out); break;
            }
            case A_SLIDE: alpha = Math.min(in, out); dy = (1 - in) * U * 0.06f - (1 - out) * U * 0.04f; break;
            case A_KARAOKE: alpha = Math.min(in, out); sung = Nv122K.pos(ln, tMs); break;
            case A_BIG: {    // big capitals, words appear one by one with the singing
                int w = Nv122K.word(ln, tMs);
                SpannableString sp = new SpannableString(raw);
                int vis = w < 0 ? 0 : Math.min(n, ln.kc1[w]);
                if (w >= 0) {
                    float fa = clamp((tMs - ln.ks[w]) / 140f);
                    int a0 = Math.min(n, ln.kc0[w]);
                    if (fa < 1f && a0 < vis) sp.setSpan(new ForegroundColorSpan(Nv120.alpha(st.color, Math.round(255 * fa))), a0, vis, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                if (vis < n) sp.setSpan(new Nv122K.Hide(), vis, n, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                text = sp;
                float x = clamp(dt / 260f);
                scale = 0.92f + 0.08f * ease(x);
                alpha = out; break;
            }
            case A_BOX: {
                float x = clamp(dt / 260f);
                scale = 0.88f + 0.12f * ease(x);
                alpha = Math.min(clamp(dt / 200f), out); break;
            }
            default: alpha = Math.min(in, out);
        }
        StaticLayout full = lay(raw, tp, bw, st, 1.08f);
        if (alpha <= 0.01f) return full.getHeight();
        int sv = c.save();
        c.translate(left, top + dy);
        if (scale != 1f) {
            float px = st.align == AL_LEFT ? 0 : st.align == AL_RIGHT ? bw : bw / 2f;
            c.scale(scale, scale, px, full.getHeight() / 2f);
        }
        if (st.anim == A_KARAOKE) {
            dp.setTypeface(tp.getTypeface()); dp.setTextSize(tp.getTextSize());   // r7-perf: reused paint (was new per frame)
            dp.setColor(dimOf(st.color)); dp.setAlpha(Math.round(Color.alpha(dimOf(st.color)) * alpha));
            dp.setShadowLayer(U * 0.008f, 0, U * 0.002f, Nv120.alpha(0xFF000000, Math.round(120 * alpha)));
            StaticLayout dim = lay(raw, dp, bw, st, 1.08f);
            tp.setColor(st.color); tp.setAlpha(Math.round(255 * alpha));
            glow(tp, st, U, alpha);
            Nv122K.sweep(c, dim, full, sung);
        } else if (st.anim == A_BOX) {
            Paint bx = new Paint(Paint.ANTI_ALIAS_FLAG);
            bx.setColor(Nv120.alpha(st.color, Math.round(235 * alpha)));
            Nv122K.boxes(c, full, bx, tp.getTextSize() * 0.32f, tp.getTextSize() * 0.22f, tp.getTextSize() * 0.22f);
            tp.setColor(Nv120.on(st.color)); tp.setAlpha(Math.round(255 * alpha));
            full.draw(c);
        } else {
            tp.setColor(st.color);
            tp.setAlpha(Math.round(255 * alpha));
            glow(tp, st, U, alpha);
            StaticLayout sl = text == (CharSequence) raw ? full : lay(text, tp, bw, st, 1.08f);
            sl.draw(c);
            if (cursor >= 0 && (cursor < n || (tMs / 450) % 2 == 0)) {
                int l = sl.getLineForOffset(Math.min(cursor, n));
                float x = sl.getPrimaryHorizontal(Math.min(cursor, n));
                fp.setColor(Nv120.alpha(st.color, Math.round(255 * alpha)));
                c.drawRect(x + U * 0.004f, sl.getLineTop(l) + tp.getTextSize() * 0.12f, x + U * 0.012f, sl.getLineBottom(l) - tp.getTextSize() * 0.12f, fp);
            }
        }
        c.restoreToCount(sv);
        tp.clearShadowLayer(); tp.setAlpha(255);
        return full.getHeight();
    }

    /** "3 baris": previous / next line dimmed, current line bright, the list scrolls up smoothly when the line changes. */
    float scroll3(Canvas c, float left, float top, int bw, St st, Nv121Lrc.Lyrics L, int i, long t, float U) {
        long since = i >= 0 ? t - L.lines.get(i).t : 10000;
        float e = ease(since / 420f);
        float gap = U * 0.028f;
        int[] idx = scIdx;   // r7-perf: reused arrays
        idx[0] = i - 2; idx[1] = i - 1; idx[2] = i; idx[3] = i + 1;
        float[] al = scAl;
        al[0] = 0.38f * (1 - e); al[1] = 1f + (0.38f - 1f) * e; al[2] = 0.38f + 0.62f * e; al[3] = 0.38f * e;
        StaticLayout[] ls = scLs;
        float[] hs = scHs;
        java.util.Arrays.fill(ls, null);
        java.util.Arrays.fill(hs, 0f);
        for (int k = 0; k < 4; k++) {
            int j = idx[k];
            if (j < 0 || j >= L.lines.size()) continue;
            ls[k] = lay(L.lines.get(j).text, tp, bw, st, 1.08f);
            hs[k] = ls[k].getHeight();
        }
        if (i < 0) { al[3] = 0.38f; }
        float y = top - (hs[0] > 0 ? hs[0] + gap : 0) * e;
        float total = 0;
        for (int k = 0; k < 4; k++) {
            if (ls[k] == null) continue;
            float a = clamp(al[k]);
            if (a > 0.01f) {
                boolean cur = k == 2;
                tp.setColor(cur ? st.color : dimOf(st.color) | 0xFF000000);
                tp.setAlpha(Math.round(255 * (cur ? a : Math.min(1f, a * 1.6f) * 0.75f)));
                if (cur) glow(tp, st, U, a); else tp.clearShadowLayer();
                int sv = c.save(); c.translate(left, y); ls[k].draw(c); c.restoreToCount(sv);
            }
            if (k >= 1) total += hs[k] + gap;
            y += hs[k] + gap;
        }
        tp.clearShadowLayer(); tp.setAlpha(255);
        return total;
    }

    void shatter(Canvas c, float left, float top, int bw, Nv121Lrc.Line ln, long dt, St st, float U) {
        float k = st.fx.amt[Nv122Fx.SHATTER];
        float x = clamp(dt / 500f);
        if (x >= 1f) return;
        tp.setColor(st.color);
        tp.setAlpha(Math.round(255 * (1 - x) * (1 - x)));
        glow(tp, st, U, 1 - x);
        StaticLayout sl = lay(ln.text, tp, bw, st, 1.08f);
        int sv = c.save();
        c.translate(left, top - x * U * 0.02f);
        sl.draw(c);
        c.restoreToCount(sv);
        tp.clearShadowLayer(); tp.setAlpha(255);
        long seed = ln.t * 31 + ln.text.hashCode();
        int n = 20 + Math.round(50 * k);
        float h = sl.getHeight();
        for (int i = 0; i < n; i++) {
            seed = Nv122Fx.rnd(seed); float rx = Nv122Fx.u(seed);
            seed = Nv122Fx.rnd(seed); float ry = Nv122Fx.u(seed);
            seed = Nv122Fx.rnd(seed); float rv = Nv122Fx.u(seed);
            float px = left + bw * (0.08f + 0.84f * rx) + (rx - 0.5f) * U * 0.14f * x * (0.5f + k);
            float py = top + h * ry - (0.4f + rv) * U * 0.11f * x * (0.5f + k);
            fp.setColor(Nv120.alpha(st.color, Math.round(255 * (1 - x))));
            c.drawCircle(px, py, U * (0.003f + 0.004f * rv) * (1 - x * 0.5f), fp);
        }
    }
}
