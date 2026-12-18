package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;

/**
 * NovarioN Truth Final r7 item 20 (worker viz): "Audio Visualizer &amp; Siluet Gelap" (9:16, ~60 s
 * segment), Nova's reference tasks/truthfinal-20-visualizer.mp4.
 *
 * Look: dark scene in the theme colour (deep purple by default, changeable), a dark hooded silhouette
 * from behind at the bottom centre (drawn in code; the user can replace the background and/or the
 * silhouette picture from the gallery), glowing particles + thin fog flying toward the camera, zoom
 * pulse + light camera shake on bass hits. Centre above the silhouette: a solid black circle ringed by
 * a symmetrical multi-layer neon spectrum (white–theme) reacting aggressively to the REAL audio
 * analysis of the segment (Nv158VizPure.Spec, precomputed from the mixed PCM in Nv152VtBeat, so
 * preview == export; synthetic beat-driven fallback only until the analysis lands). Inside the circle
 * bold futuristic italic text (default "NovarioN", editable) with a periodic light sweep synced to the
 * beat. Optional synced lyrics below the circle (word timing like the CD template).
 *
 * Smoothness (item 18 standard): spectrum/beat precomputed per frame index, layouts/bitmaps/gradients
 * cached, zero per-frame allocations in steady state (all paints/paths/arrays are fields).
 */
public final class Nv158Viz implements Nv152Tpl.R {
    static {
        Nv105T.p("viz158_n", "Audio Visualizer & Dark Silhouette", "Audio Visualizer & Siluet Gelap",
                "Visualiseur audio & silhouette sombre", "Hangvizualizáló és sötét sziluett",
                "オーディオビジュアライザー＆ダークシルエット", "音訊視覺化與暗色剪影");
        Nv105T.p("viz158_d", "9:16 · ~60 s segment: dark silhouette, neon spectrum ring reacting to the real audio, glowing particles and fog flying at the camera",
                "9:16 · segmen ±60 dtk: siluet gelap, cincin spektrum neon bereaksi ke audio asli, partikel bercahaya dan kabut terbang ke kamera",
                "9:16 · segment d'environ 60 s : silhouette sombre, anneau de spectre néon réagissant au vrai audio, particules lumineuses et brouillard vers la caméra",
                "9:16 · kb. 60 mp-es részlet: sötét sziluett, a valódi hangra reagáló neon spektrumgyűrű, világító részecskék és köd a kamera felé",
                "9:16・約60秒のセグメント：暗いシルエット、実際の音に反応するネオンスペクトラムリング、カメラへ飛ぶ光る粒子と霧",
                "9:16・約 60 秒片段：暗色剪影、對真實音訊反應的霓虹頻譜環、飛向鏡頭的發光粒子與薄霧");
        Nv105T.p("viz158_col", "Theme colour", "Warna tema", "Couleur du thème", "Témaszín", "テーマカラー", "主題顏色");
        Nv105T.p("viz158_col_s", "The scene, spectrum ring, particles and fog glow in this colour (deep purple by default)",
                "Adegan, cincin spektrum, partikel dan kabut bercahaya dengan warna ini (bawaan ungu pekat)",
                "La scène, l'anneau de spectre, les particules et le brouillard brillent dans cette couleur (violet profond par défaut)",
                "A jelenet, a spektrumgyűrű, a részecskék és a köd ebben a színben világít (alapból mélylila)",
                "シーン、スペクトラムリング、粒子、霧がこの色に光ります（初期値は濃い紫）",
                "場景、頻譜環、粒子與薄霧以此顏色發光（預設深紫色）");
        Nv105T.p("viz158_bg", "Background picture", "Gambar latar", "Image de fond", "Háttérkép", "背景画像", "背景圖片");
        Nv105T.p("viz158_bg_s", "Optional: your photo behind the silhouette, clearly visible (brightness below). Empty = the built-in dark scene",
                "Pilihan: fotomu di belakang siluet, tampil jelas (kecerahan diatur di bawah). Kosong = adegan gelap bawaan",
                "Optionnel : ta photo derrière la silhouette, assombrie dans la couleur du thème. Vide = la scène sombre intégrée",
                "Választható: a fotód a sziluett mögött, a témaszínbe sötétítve. Üresen a beépített sötét jelenet",
                "任意：シルエットの後ろに置く写真で、テーマカラーに暗く溶け込みます。空＝内蔵の暗いシーン",
                "可選：剪影後方的相片，會暗化融入主題顏色。留空＝內建暗色場景");
        Nv105T.p("viz158_sil", "Silhouette picture", "Gambar siluet", "Image de silhouette", "Sziluettkép", "シルエット画像", "剪影圖片");
        Nv105T.p("viz158_sil_s", "Optional: replace the built-in silhouette (a transparent PNG looks best). Empty = the built-in hooded figure",
                "Pilihan: ganti siluet bawaan (PNG transparan paling bagus). Kosong = sosok berkerudung bawaan",
                "Optionnel : remplace la silhouette intégrée (un PNG transparent rend le mieux). Vide = la silhouette à capuche intégrée",
                "Választható: cseréld le a beépített sziluettet (átlátszó PNG a legjobb). Üresen a beépített csuklyás alak",
                "任意：内蔵シルエットを置き換えます（透明PNGが最適）。空＝内蔵のフード姿",
                "可選：更換內建剪影（透明 PNG 效果最佳）。留空＝內建連帽身影");
        Nv105T.p("viz158_txt", "Centre text", "Teks tengah", "Texte central", "Középső szöveg", "中央テキスト", "中央文字");
        Nv105T.p("viz158_txt_h", "Text in the circle (empty = NovarioN)", "Teks di lingkaran (kosong = NovarioN)",
                "Texte dans le cercle (vide = NovarioN)", "Szöveg a körben (üres = NovarioN)",
                "円の中のテキスト（空＝NovarioN）", "圓圈內的文字（空白 = NovarioN）");
        Nv105T.p("viz158_fx23", "Glowing particles", "Partikel bercahaya", "Particules lumineuses", "Világító részecskék", "光る粒子", "發光粒子");
        Nv105T.p("viz158_fx23_s", "Glowing petals and sparks flying toward the camera",
                "Kelopak dan percikan bercahaya terbang ke arah kamera",
                "Pétales et étincelles lumineux volant vers la caméra",
                "Világító szirmok és szikrák repülnek a kamera felé",
                "光る花びらと火花がカメラへ飛びます", "發光花瓣與火花飛向鏡頭");
        Nv105T.p("viz158_fx24", "Thin fog", "Kabut tipis", "Brouillard léger", "Vékony köd", "薄い霧", "薄霧");
        Nv105T.p("viz158_fx24_s", "Slow fog banks drifting through the scene",
                "Gumpalan kabut pelan melayang di adegan",
                "Bancs de brouillard lents dérivant dans la scène",
                "Lassan sodródó ködfoltok a jelenetben",
                "シーンを漂うゆっくりした霧", "緩慢飄過場景的霧團");
        Nv105T.p("viz158_fx25", "Bass pulse & shake", "Denyut bass & getaran", "Pulsation basse & secousse",
                "Basszuslüktetés és rázkódás", "ベースの鼓動と揺れ", "低音脈動與震動");
        Nv105T.p("viz158_fx25_s", "Zoom pulse and a light camera shake on bass hits",
                "Zoom berdenyut dan kamera bergetar ringan saat bass menghantam",
                "Zoom pulsant et légère secousse de caméra sur les basses",
                "Zoomlüktetés és enyhe kamerarázkódás a basszusütésekre",
                "ベースの打撃でズームが鼓動し、カメラが軽く揺れます",
                "低音重擊時畫面脈動縮放、鏡頭輕微震動");
        Nv105T.p("viz158_fx26", "Text light sweep", "Sapuan cahaya teks", "Balayage lumineux du texte",
                "Szövegfénysöprés", "テキストの光スイープ", "文字光掃");
        Nv105T.p("viz158_fx26_s", "A light sweep crosses the centre text in rhythm",
                "Sapuan cahaya melintasi teks tengah mengikuti irama",
                "Un balayage de lumière traverse le texte central en rythme",
                "Fénysöprés halad át a középső szövegen a ritmusra",
                "リズムに合わせて光が中央テキストを横切ります",
                "一道光隨節奏掃過中央文字");
        Nv105T.p("viz158_fx28", "Lyrics", "Lirik", "Paroles", "Dalszöveg", "歌詞", "歌詞");
        Nv105T.p("viz158_fx28_s", "Synced lyrics below the circle, lighting word by word",
                "Lirik sinkron di bawah lingkaran, menyala per kata",
                "Paroles synchronisées sous le cercle, mot à mot",
                "Szinkron dalszöveg a kör alatt, szavanként világítva",
                "円の下に同期歌詞が単語ごとに光ります",
                "圓圈下方的同步歌詞，逐字亮起");
    }
    static void init() {}

    public Nv158Viz() {
        pText.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC));
        pLyr.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
    }

    public String id() { return Nv152Tpl.VIZ; }
    public int[] aspect() { return new int[]{9, 16}; }
    public long defaults() {
        return (1L << Nv152Tpl.FX_VIZ_PART) | (1L << Nv152Tpl.FX_VIZ_FOG) | (1L << Nv152Tpl.FX_VIZ_PULSE)
                | (1L << Nv152Tpl.FX_VIZ_SWEEP) | (1L << Nv152Tpl.FX_VIZ_LYR) | (1L << Nv152Tpl.FX_FADE);
    }
    public void release() { bgGrad = null; glowGrad = null; silGrad = null; sweepGrad = null; vigGrad = null; }

    // ---- reused drawing objects (no per-frame allocations, item 18)
    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pBmp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final TextPaint pText = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pLyr = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Path blob = new Path();
    private final Path silPath = new Path();
    private final Rect srcR = new Rect();
    private final RectF dstR = new RectF();
    private final Matrix mtx = new Matrix();
    private final float[] bands = new float[Nv158VizPure.BANDS];
    private final float[] meta = new float[3];
    private final float[] pbuf = new float[6];
    private final float[] fbuf = new float[5];
    private final float[] shbuf = new float[2];
    private final float[] lit = new float[64];
    private static final int PTS = 96;
    private static final float[] COS = new float[PTS], SIN = new float[PTS];
    static {
        for (int i = 0; i < PTS; i++) {
            double a = -Math.PI / 2 + i * 2 * Math.PI / PTS;   // p=0 at the top, clockwise
            COS[i] = (float) Math.cos(a);
            SIN[i] = (float) Math.sin(a);
        }
    }

    // ---- gradient caches (keyed by size + colour; rebuilt only when they change)
    private LinearGradient bgGrad; private int bgKey;
    private RadialGradient glowGrad; private int glowKey;
    private LinearGradient silGrad; private int silKey;
    private LinearGradient sweepGrad; private int sweepKey;
    private RadialGradient vigGrad; private int vigKey;

    // ---- centre-text layout cache
    private String ctFor; private int ctW = -1, ctCol;
    private String[] ctLines; private float ctSize, ctLineH;
    // ---- lyric layout cache
    private Object lyLines; private int lyPick = -1, lyW = -1, lyFont = -2; private float lySize = -1f;   // r8-tmpl
    private String[] lyWords; private int[] lyLen, lyRow; private float[] lyWw, lyWx;
    private int lyRows; private float lyFs;

    public void draw(Canvas c, Nv152Tpl.In in) {
        try { draw0(c, in); } catch (Throwable e) {
            try { c.drawColor(Color.BLACK); } catch (Throwable ignored) {}
        }
    }

    private void draw0(Canvas c, Nv152Tpl.In in) {
        final int W = in.W > 0 ? in.W : c.getWidth(), H = in.H > 0 ? in.H : c.getHeight();
        if (W <= 0 || H <= 0) return;
        final long t = in.t;
        final int col = (in.bg & 0x00FFFFFF) != 0 ? in.bg | 0xFF000000 : Nv158VizPure.DEF_COL;
        final int light = Nv158VizPure.mix(col, 0xFFFFFFFF, 0.62f);

        // spectrum: real precomputed analysis when present, else beat-driven synthetic
        float bass, hit, level;
        if (in.spec != null && in.spec.length >= Nv158VizPure.BANDS) {
            System.arraycopy(in.spec, 0, bands, 0, Nv158VizPure.BANDS);
            bass = in.bass; hit = in.hit; level = in.level;
        } else {
            float phase = beatPhase(in, t);
            Nv158VizPure.synth(t, in.seed, Math.max(0.45f, in.energy), phase, bands, meta);
            bass = meta[0]; hit = meta[1]; level = meta[2];
        }
        boolean pulse = in.fx(Nv152Tpl.FX_VIZ_PULSE);
        // r8-tmpl item 8: much stronger bass shake/zoom (r7 shake was 0.45% of W — invisible)
        float zoom = pulse ? Nv159TmplPure.zoom(hit, level) : 1f;
        if (pulse) Nv159TmplPure.shake(in.seed, t, hit, shbuf); else { shbuf[0] = 0f; shbuf[1] = 0f; }
        float rot = pulse ? Nv159TmplPure.shakeDeg(in.seed, t, hit) : 0f;

        float cx = W * 0.5f, cy = H * 0.42f, R = W * 0.29f;   // r8-tmpl: ring centre like the reference
        int sv = c.save();
        // overscan so zoom/shake never reveal the frame edge
        float os = 1.075f * zoom;
        c.translate(cx + shbuf[0] * W, cy + shbuf[1] * W);
        c.rotate(rot);
        c.scale(os, os);
        c.translate(-cx, -cy);
        try {
            background(c, in, W, H, col, light, level);
            if (in.fx(Nv152Tpl.FX_VIZ_FOG)) fog(c, in, W, H, col, light, t, false);
            if (in.fx(Nv152Tpl.FX_VIZ_PART)) particles(c, in, W, H, light, t, false);
            glow(c, W, H, cx, cy, R, col, light, bass, hit);
            silhouette(c, in, W, H, col, light);
            ring(c, cx, cy, R, col, light, bass, hit, in.glow);   // r8-tmpl: bass spike up; Kilau boosts neon
            centreText(c, in, cx, cy, R, col, light, t);
            if (in.lyrOn && in.fx(Nv152Tpl.FX_VIZ_LYR)) lyrics(c, in, W, H, light, t);   // r8-tmpl shared lyric on/off
            if (in.fx(Nv152Tpl.FX_VIZ_PART)) particles(c, in, W, H, light, t, true);
            if (in.fx(Nv152Tpl.FX_VIZ_FOG)) fog(c, in, W, H, col, light, t, true);
        } finally { c.restoreToCount(sv); }
        vignette(c, W, H);
        if (in.fx(Nv152Tpl.FX_FADE)) {
            float a = Nv158VizPure.fade(t, in.dur);
            if (a < 1f) {
                pFill.setShader(null); pFill.setStyle(Paint.Style.FILL);
                pFill.setColor(Color.BLACK);
                pFill.setAlpha(Math.round((1f - a) * 255));
                c.drawRect(0, 0, W, H, pFill);
                pFill.setAlpha(255);
            }
        }
    }

    /** Beat phase 0..1 (0 = on the beat) from the analysed beat grid / bpm, 120 BPM fallback. */
    private float beatPhase(Nv152Tpl.In in, long t) {
        if (in.beats != null && in.beats.length > 0) {
            int i = Nv152Tpl.beatIndex(in.beats, t, in.partStart);
            long b0 = Nv152Tpl.beatTime(in.beats, i, in.partStart);
            long b1 = Nv152Tpl.beatTime(in.beats, i + 1, in.partStart);
            long per = b1 > b0 ? b1 - b0 : 500;
            return Nv158VizPure.clamp01((t - b0) / (float) per);
        }
        long per = in.bpm > 40 && in.bpm < 220 ? Math.round(60000f / in.bpm) : 500;
        long rel = Math.max(0, t - in.partStart);
        return (rel % per) / (float) per;
    }

    private void background(Canvas c, Nv152Tpl.In in, int W, int H, int col, int light, float level) {
        // r8-tmpl item 8: background brightness slider also lifts/dims the built-in scene
        float bf = 0.35f + 0.87f * Math.max(0.1f, Math.min(1f, in.vizBg));
        int key = W * 31 + H ^ col ^ Math.round(bf * 32f);
        if (bgGrad == null || bgKey != key) {
            bgKey = key;
            bgGrad = new LinearGradient(0, 0, 0, H,
                    new int[]{Nv158VizPure.scale(col, 0.34f * bf), Nv158VizPure.scale(col, 0.16f * bf), 0xFF030208},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        }
        pFill.setStyle(Paint.Style.FILL);
        pFill.setShader(bgGrad);
        pFill.setAlpha(255);
        c.drawRect(0, 0, W, H, pFill);
        pFill.setShader(null);
        Bitmap bg = in.a != null && in.a.length > 0 ? in.a[0] : null;
        if (bg != null && !bg.isRecycled()) {
            cover(c, bg, W, H);
            // r8-tmpl item 8: the photo stays CLEARLY visible (r7 stacked alpha 150+105 and
            // washed it out / covered the silhouette). One shade layer from the brightness
            // slider (default 75% -> alpha ~64) + a whisper of theme tint.
            pFill.setColor(Color.BLACK);
            pFill.setAlpha(Nv159TmplPure.vizBgShade(Math.round(in.vizBg * 100f)));
            c.drawRect(0, 0, W, H, pFill);
            pFill.setColor(Nv158VizPure.scale(col, 0.30f));
            pFill.setAlpha(36);
            c.drawRect(0, 0, W, H, pFill);
            pFill.setAlpha(255);
        }
        // faint god-ray wedges from behind the circle, breathing with the level
        pFill.setColor(light);
        for (int i = 0; i < 5; i++) {
            float ang = (float) (-Math.PI / 2 + (i - 2) * 0.42);
            float len = H * 0.62f;
            float spread = 0.055f + 0.02f * level;
            blob.reset();
            blob.moveTo(W * 0.5f, H * 0.42f);   // r8-tmpl
            blob.lineTo(W * 0.5f + (float) Math.cos(ang - spread) * len, H * 0.42f + (float) Math.sin(ang - spread) * len);
            blob.lineTo(W * 0.5f + (float) Math.cos(ang + spread) * len, H * 0.42f + (float) Math.sin(ang + spread) * len);
            blob.close();
            pFill.setAlpha(7 + Math.round(9 * level));
            c.drawPath(blob, pFill);
        }
        pFill.setAlpha(255);
    }

    /** Centre-crop bitmap over the whole frame. */
    private void cover(Canvas c, Bitmap b, int W, int H) {
        float s = Math.max(W / (float) b.getWidth(), H / (float) b.getHeight());
        float dw = b.getWidth() * s, dh = b.getHeight() * s;
        dstR.set((W - dw) / 2f, (H - dh) / 2f, (W + dw) / 2f, (H + dh) / 2f);
        c.drawBitmap(b, null, dstR, pBmp);
    }

    private void glow(Canvas c, int W, int H, float cx, float cy, float R, int col, int light, float bass, float hit) {
        float gr = R * (2.5f + 0.55f * bass + 0.35f * hit);
        int key = Math.round(gr / 24f) * 1000003 ^ col;
        if (glowGrad == null || glowKey != key) {
            glowKey = key;
            glowGrad = new RadialGradient(0, 0, Math.max(1f, Math.round(gr / 24f) * 24f),
                    new int[]{Nv158VizPure.withAlpha(light, 120), Nv158VizPure.withAlpha(col, 62),
                            Nv158VizPure.withAlpha(col, 0)},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        }
        pFill.setStyle(Paint.Style.FILL);
        pFill.setShader(glowGrad);
        int sv = c.save();
        c.translate(cx, cy);
        c.drawCircle(0, 0, gr, pFill);
        c.restoreToCount(sv);
        pFill.setShader(null);
    }

    private void silhouette(Canvas c, Nv152Tpl.In in, int W, int H, int col, int light) {
        Bitmap user = in.fg != null && !in.fg.isRecycled() ? in.fg : null;
        float silK = Math.max(0.6f, Math.min(1.4f, in.vizSil));   // r8-tmpl item 8 size slider
        if (user != null) {
            float bw = W * 0.88f * silK, bh = H * 0.60f * silK;
            float s = Math.min(bw / user.getWidth(), bh / user.getHeight());
            float dw = user.getWidth() * s, dh = user.getHeight() * s;
            dstR.set((W - dw) / 2f, H - dh, (W + dw) / 2f, H);
            c.drawBitmap(user, null, dstR, pBmp);
            return;
        }
        // built-in hooded figure from behind: unit box 1000x1000 mapped to bottom centre
        // r8-tmpl item 8: bigger figure, shoulders just under the ring like the reference
        float bw = W * 0.90f * silK, bh = H * 0.62f * silK;
        float x0 = (W - bw) / 2f, y0 = H - bh;
        int key = W * 31 + H ^ col ^ Math.round(silK * 50f);
        if (silGrad == null || silKey != key) {
            silKey = key;
            silGrad = new LinearGradient(0, y0, 0, H,
                    new int[]{0xFF0A0614, 0xFF020104}, null, Shader.TileMode.CLAMP);
            buildSilPath(x0, y0, bw / 1000f, bh / 1000f);
        }
        pFill.setStyle(Paint.Style.FILL);
        pFill.setShader(silGrad);
        pFill.setAlpha(255);
        c.drawPath(silPath, pFill);
        pFill.setShader(null);
        // rim light on the hood / shoulders
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setStrokeWidth(Math.max(1.2f, W * 0.0022f));
        pStroke.setColor(light);
        pStroke.setAlpha(150);   // r8-tmpl: rim reads against the background photo
        c.drawPath(silPath, pStroke);
        pStroke.setAlpha(255);
    }

    private void buildSilPath(float x0, float y0, float sx, float sy) {
        silPath.reset();
        // cape + shoulders + hooded head with two points, from behind (unit coords, y down)
        float[][] pts = {
                {150, 1000}, {205, 700}, {262, 520}, {330, 435}, {418, 372}, {402, 235},
                {378, 62}, {452, 148}, {500, 128}, {548, 148}, {622, 62}, {598, 235},
                {582, 372}, {670, 435}, {738, 520}, {795, 700}, {850, 1000}};
        silPath.moveTo(x0 + pts[0][0] * sx, y0 + pts[0][1] * sy);
        for (int i = 1; i < pts.length; i++) {
            float[] p = pts[i], q = pts[Math.min(pts.length - 1, i + 1)];
            float mx = (p[0] + q[0]) / 2f, my = (p[1] + q[1]) / 2f;
            if (i == 6 || i == 10) silPath.lineTo(x0 + p[0] * sx, y0 + p[1] * sy);   // hood points stay sharp
            else silPath.quadTo(x0 + p[0] * sx, y0 + p[1] * sy, x0 + mx * sx, y0 + my * sy);
        }
        silPath.close();
    }

    /** Black blob + multi-layer neon spectrum ring + long radial bars (r8-tmpl item 8). */
    private void ring(Canvas c, float cx, float cy, float R, int col, int light, float bass, float hit, float glow) {
        // long aggressive radial spectrum bars behind the blob edge (Nova: longer bars, proper ring)
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < Nv159TmplPure.BARS; i++) {
            float p = i / (float) Nv159TmplPure.BARS;
            float v = Nv158VizPure.sample(bands, p);
            double ang = -Math.PI / 2 + p * 2 * Math.PI;
            float cos = (float) Math.cos(ang), sin = (float) Math.sin(ang);
            float r0 = Nv159TmplPure.ringR(R, v, bass, hit, p) * 0.96f;
            float r1 = r0 + R * Nv159TmplPure.barLen(v) * (0.75f + 0.45f * hit);
            pStroke.setColor(col);
            pStroke.setAlpha(Math.round(70 + 130 * v));
            pStroke.setStrokeWidth(Math.max(2f, R * 0.045f));
            c.drawLine(cx + cos * r0, cy + sin * r0, cx + cos * r1, cy + sin * r1, pStroke);
            pStroke.setColor(light);
            pStroke.setAlpha(Math.round(90 + 165 * v));
            pStroke.setStrokeWidth(Math.max(1.2f, R * 0.022f));
            c.drawLine(cx + cos * r0, cy + sin * r0, cx + cos * r1, cy + sin * r1, pStroke);
            if (v > 0.55f) {
                pStroke.setColor(Color.WHITE);
                pStroke.setAlpha(Math.round(200 * v));
                pStroke.setStrokeWidth(Math.max(1f, R * 0.010f));
                c.drawLine(cx + cos * r0, cy + sin * r0, cx + cos * r1, cy + sin * r1, pStroke);
            }
        }
        pStroke.setStrokeCap(Paint.Cap.BUTT);
        buildBlob(cx, cy, R, bass, hit, 1f);
        // outer glow layers (wide, translucent) under the black fill's edge
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setStrokeJoin(Paint.Join.ROUND);
        pStroke.setColor(col);
        pStroke.setAlpha(Math.min(255, 52 + Math.round(50 * hit + 110 * glow)));
        pStroke.setStrokeWidth(R * (0.16f + 0.14f * glow));
        c.drawPath(blob, pStroke);
        pStroke.setColor(light);
        pStroke.setAlpha(105);
        pStroke.setStrokeWidth(R * 0.075f);
        c.drawPath(blob, pStroke);
        // solid black circle/blob
        pFill.setStyle(Paint.Style.FILL);
        pFill.setShader(null);
        pFill.setColor(Color.BLACK);
        pFill.setAlpha(255);
        c.drawPath(blob, pFill);
        // neon core + white hot line
        pStroke.setColor(light);
        pStroke.setAlpha(235);
        pStroke.setStrokeWidth(Math.max(1.6f, R * 0.020f));
        c.drawPath(blob, pStroke);
        pStroke.setColor(Color.WHITE);
        pStroke.setAlpha(200 + Math.round(55 * hit));
        pStroke.setStrokeWidth(Math.max(1f, R * 0.009f));
        c.drawPath(blob, pStroke);
        // inner echo ring (second layer, smaller + fainter)
        buildBlob(cx, cy, R, bass, hit, 0.90f);   // r8-tmpl
        pStroke.setColor(light);
        pStroke.setAlpha(70);
        pStroke.setStrokeWidth(Math.max(1f, R * 0.012f));
        c.drawPath(blob, pStroke);
        pStroke.setAlpha(255);
    }

    private final float[] blobX = new float[PTS], blobY = new float[PTS];   // r8-tmpl scratch
    private void buildBlob(float cx, float cy, float R, float bass, float hit, float mul) {
        // r8-tmpl item 8: round blob, bass spike at the TOP only (reference), smooth quad curves
        // through midpoints instead of r7's jagged tall oval.
        for (int i = 0; i < PTS; i++) {
            float p = i / (float) PTS;
            float v = Nv158VizPure.sample(bands, p);
            float r = Nv159TmplPure.ringR(R, v, bass, hit, p) * mul;
            blobX[i] = cx + COS[i] * r;
            blobY[i] = cy + SIN[i] * r;
        }
        blob.reset();
        blob.moveTo((blobX[PTS - 1] + blobX[0]) / 2f, (blobY[PTS - 1] + blobY[0]) / 2f);
        for (int i = 0; i < PTS; i++) {
            int j = (i + 1) % PTS;
            blob.quadTo(blobX[i], blobY[i], (blobX[i] + blobX[j]) / 2f, (blobY[i] + blobY[j]) / 2f);
        }
        blob.close();
    }

    private void centreText(Canvas c, Nv152Tpl.In in, float cx, float cy, float R, int col, int light, long t) {
        String txt = Nv158VizPure.centreText(in.text);
        int W = in.W;
        if (!txt.equals(ctFor) || ctW != W || ctCol != col) {
            ctFor = txt; ctW = W; ctCol = col;
            ctLines = Nv158VizPure.centreLines(txt);
            float size = R * 0.42f;   // r8-tmpl: bigger centre text like the reference
            pText.setTextSize(size);
            float maxW = R * 1.56f, widest = 0;   // r8-tmpl
            for (String s : ctLines) widest = Math.max(widest, pText.measureText(s));
            if (widest > maxW) size *= maxW / widest;
            ctSize = size;
            ctLineH = size * 1.12f;
            sweepGrad = null;   // rebuilt below at the new width
        }
        pText.setTextSize(ctSize);
        pText.setTextAlign(Paint.Align.CENTER);
        pText.setTextSkewX(-0.14f);   // futuristic italic lean on top of BOLD_ITALIC
        float totalH = ctLineH * ctLines.length;
        float y = cy - totalH / 2f + ctSize * 0.78f;
        // dim base
        pText.setShader(null);
        pText.setColor(Nv158VizPure.mix(col, 0xFFFFFFFF, 0.38f));
        pText.setAlpha(150);   // r8-tmpl
        for (String s : ctLines) { c.drawText(s, cx, y, pText); y += ctLineH; }
        // light sweep, synced to the rhythm (2 beats per sweep)
        if (in.fx(Nv152Tpl.FX_VIZ_SWEEP)) {
            long per = in.bpm > 40 && in.bpm < 220 ? Math.round(120000f / in.bpm) : 1000;
            float sx = Nv158VizPure.sweepX(t, per);
            if (sx < 1.28f) {
                float half = R * 0.78f;
                int key = Math.round(half) ^ col;
                if (sweepGrad == null || sweepKey != key) {
                    sweepKey = key;
                    sweepGrad = new LinearGradient(-half, 0, half, 0,
                            new int[]{0x00FFFFFF, Nv158VizPure.withAlpha(light, 60),
                                    0xFFFFFFFF, Nv158VizPure.withAlpha(light, 60), 0x00FFFFFF},
                            new float[]{0f, 0.36f, 0.5f, 0.64f, 1f}, Shader.TileMode.CLAMP);
                }
                mtx.setTranslate(cx + (sx - 0.5f) * 2f * half, 0);
                sweepGrad.setLocalMatrix(mtx);
                pText.setShader(sweepGrad);
                pText.setAlpha(255);
                y = cy - totalH / 2f + ctSize * 0.78f;
                for (String s : ctLines) { c.drawText(s, cx, y, pText); y += ctLineH; }
                pText.setShader(null);
            }
        }
        pText.setAlpha(255);
        pText.setTextSkewX(0f);
    }

    /** Synced lyrics below the circle, word-by-word lighting (same timing rules as the CD template). */
    private void lyrics(Canvas c, Nv152Tpl.In in, int W, int H, int light, long t) {
        if (in.lines == null || in.lines.length == 0 || in.ls == null) return;
        int pick = Nv158CdPure.linePick(in.ls, in.le, t);
        if (pick < 0 || pick >= in.lines.length) return;
        boolean active = Nv158CdPure.lineActive(in.ls, in.le, pick, t);
        if (!active && in.ls[pick] - t > 1600) return;   // don't preview far-ahead lines
        pLyr.setTypeface(Nv159Tmpl.lyrTypeface(in, Nv159Tmpl.TF_SANS_BOLD));   // r8-tmpl
        layoutLyrics(in, pick, W);
        if (lyWords == null || lyWords.length == 0) return;
        long ls = in.ls[pick], le = in.le != null && pick < in.le.length ? in.le[pick] : ls + 4000;
        long[] ws = in.ws != null && pick < in.ws.length ? in.ws[pick] : null;
        long[] we = in.we != null && pick < in.we.length ? in.we[pick] : null;
        Nv158CdPure.lit(lyWords.length, lyLen, ws, we, ls, le, t, lit);
        float alpha = Nv158CdPure.lineAlpha(ls, le, t, active);
        pLyr.setTextSize(lyFs);
        pLyr.setTextAlign(Paint.Align.LEFT);
        pLyr.setShadowLayer(lyFs * 0.16f, 0, 0, Nv158VizPure.withAlpha(light, Math.round(150 * alpha)));
        float y0 = (0.645f + in.lyrY) * H;   // r8-tmpl: below the ring + position slider
        for (int k = 0; k < lyWords.length; k++) {
            float b = active ? Nv158CdPure.bright(lit[k]) : 0.4f;
            // r8-tmpl: picked lyric colour (dimmed until lit), else theme-light -> white
            int colr = in.lyrCol != 0
                    ? Nv158VizPure.mix(Nv158VizPure.scale(in.lyrCol, 0.45f), in.lyrCol, b)
                    : Nv158VizPure.mix(Nv158VizPure.scale(light, 0.55f), 0xFFFFFFFF, b);
            pLyr.setColor(colr);
            pLyr.setAlpha(Math.round(255 * alpha * (0.45f + 0.55f * b)));
            c.drawText(lyWords[k], lyWx[k], y0 + lyRow[k] * lyFs * 1.28f, pLyr);
        }
        pLyr.setShadowLayer(0, 0, 0, 0);
        pLyr.setAlpha(255);
    }

    private void layoutLyrics(Nv152Tpl.In in, int pick, int W) {
        if (lyLines == in.lines && lyPick == pick && lyW == W && lyFont == in.lyrFont && lySize == in.lyrSize && lyWords != null) return;   // r8-tmpl
        lyLines = in.lines; lyPick = pick; lyW = W; lyFont = in.lyrFont; lySize = in.lyrSize;
        String[] words = in.words != null && pick < in.words.length ? in.words[pick] : null;
        if (words == null || words.length == 0) {
            String s = in.lines[pick] == null ? "" : in.lines[pick].trim();
            words = s.length() == 0 ? new String[0] : s.split("\\s+");
        }
        int n = Math.min(words.length, 40);
        lyWords = new String[n]; lyLen = new int[n]; lyRow = new int[n];
        lyWw = new float[n]; lyWx = new float[n];
        float fs = W * 0.044f * in.lyrSize, maxW = W * 0.86f, space = fs * 0.30f;   // r8-tmpl size
        for (int shrink = 0; shrink < 6; shrink++) {
            pLyr.setTextSize(fs);
            space = pLyr.measureText(" ");
            float x = 0; int row = 0; boolean fits = true;
            for (int k = 0; k < n; k++) {
                lyWords[k] = words[k] == null ? "" : words[k];
                lyLen[k] = lyWords[k].length();
                lyWw[k] = pLyr.measureText(lyWords[k]);
                if (x > 0 && x + lyWw[k] > maxW) { row++; x = 0; }
                lyRow[k] = row;
                lyWx[k] = x;
                x += lyWw[k] + space;
            }
            lyRows = row + 1;
            if (lyRows <= 2) { fits = true; break; }
            fits = false;
            fs *= 0.88f;
            if (shrink == 5) break;
        }
        lyFs = fs;
        // centre each row
        for (int r = 0; r < lyRows; r++) {
            float rowW = 0;
            for (int k = 0; k < n; k++) if (lyRow[k] == r) rowW = Math.max(rowW, lyWx[k] + lyWw[k]);
            float off = (W - rowW) / 2f;
            for (int k = 0; k < n; k++) if (lyRow[k] == r) lyWx[k] += off;
        }
    }

    private void particles(Canvas c, Nv152Tpl.In in, int W, int H, int light, long t, boolean front) {
        pFill.setStyle(Paint.Style.FILL);
        pFill.setShader(null);
        for (int i = 0; i < Nv158VizPure.PARTICLES; i++) {
            Nv158VizPure.particle(i, in.seed, t, pbuf);
            boolean fg = pbuf[5] > 0.5f;
            if (fg != front || pbuf[3] <= 0.01f) continue;
            float x = pbuf[0] * W, y = pbuf[1] * H, size = pbuf[2] * W * (fg ? 0.55f : 1f);   // r8-tmpl smaller petals
            int a = Math.round(255 * (fg ? Nv159TmplPure.petalAlpha(pbuf[3]) : pbuf[3]));   // r8-tmpl
            int sv = c.save();
            c.translate(x, y);
            c.rotate(pbuf[4]);
            if (fg) {
                // big soft petal: layered ellipses, no blur filter needed
                for (int layer = 3; layer >= 1; layer--) {
                    float s = size * (0.55f + 0.30f * layer);
                    pFill.setColor(light);
                    pFill.setAlpha(Math.round(a * (0.16f + 0.20f * (4 - layer))));
                    dstR.set(-s, -s * 0.42f, s, s * 0.42f);
                    c.drawOval(dstR, pFill);
                }
                pFill.setColor(Color.WHITE);
                pFill.setAlpha(Math.round(a * 0.55f));
                dstR.set(-size * 0.5f, -size * 0.20f, size * 0.5f, size * 0.20f);
                c.drawOval(dstR, pFill);
            } else {
                pFill.setColor(light);
                pFill.setAlpha(Math.round(a * 0.35f));
                c.drawCircle(0, 0, size * 2.1f, pFill);
                pFill.setColor(Color.WHITE);
                pFill.setAlpha(a);
                dstR.set(-size, -size * 0.55f, size, size * 0.55f);
                c.drawOval(dstR, pFill);
            }
            c.restoreToCount(sv);
        }
        pFill.setAlpha(255);
    }

    private void fog(Canvas c, Nv152Tpl.In in, int W, int H, int col, int light, long t, boolean front) {
        pFill.setStyle(Paint.Style.FILL);
        pFill.setShader(null);
        for (int i = 0; i < Nv158VizPure.FOG; i++) {
            if ((i % 2 == 0) == front) continue;   // half behind the silhouette, half in front
            Nv158VizPure.fog(i, in.seed, t, fbuf);
            float x = fbuf[0] * W, y = fbuf[1] * H, rx = fbuf[2] * W * 0.62f, ry = fbuf[3] * H * 0.8f;   // r8-tmpl smaller banks
            int a = Math.round(255 * Nv159TmplPure.fogAlpha(fbuf[4], front));   // r8-tmpl: thin haze, not opaque ellipses
            for (int layer = 3; layer >= 1; layer--) {
                float s = 0.55f + 0.28f * layer;
                pFill.setColor(Nv158VizPure.mix(col, light, 0.5f));
                pFill.setAlpha(Math.round(a * (0.30f + 0.24f * (4 - layer))));
                dstR.set(x - rx * s, y - ry * s, x + rx * s, y + ry * s);
                c.drawOval(dstR, pFill);
            }
        }
        pFill.setAlpha(255);
    }

    private void vignette(Canvas c, int W, int H) {
        int key = W * 31 + H;
        if (vigGrad == null || vigKey != key) {
            vigKey = key;
            float r = Math.max(W, H) * 0.78f;
            vigGrad = new RadialGradient(W / 2f, H * 0.46f, r,
                    new int[]{0x00000000, 0x00000000, 0x8C000000},
                    new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP);
        }
        pFill.setStyle(Paint.Style.FILL);
        pFill.setShader(vigGrad);
        pFill.setAlpha(255);
        c.drawRect(0, 0, W, H, pFill);
        pFill.setShader(null);
    }
}
