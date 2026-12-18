package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;

/**
 * NovarioN Truth Final r7 item 16 (worker tmpl): "CD Berputar &amp; Refleksi Air" (16:9), Nova's reference
 * tasks/truthfinal-16-cd-template.mp4. A mashup template: every project part is one song slot (default 5,
 * add/remove in Edit, up to 10) with its own disc picture (song cover, replaceable per slot in Overlay).
 *
 * Look: pitch-black background, soft ambient glow on the right tinted by the active cover's dominant colour,
 * transparent square CD jewel case floating right with the cover disc spinning constantly; opening = quick
 * cycle through all covers zoomed in, then settle; song change = fast spin + disc swap inside the case.
 * Left: two small white dots, left-aligned sans-serif lyrics lighting dim gray → bright white word by word
 * (word timing when the source has it, else line timing spread by word length), subtle glitch on some line
 * changes, static watermark under the lyrics (default "NovarioN", editable, can be turned off).
 * The bottom reflection is the app's own Pantulan air effect (Nv122Water, same code path as Standar /
 * Gaya Spotify / Kode), mirroring the composed scene — case, lyrics and watermark reflect in real time.
 * Audio is the parts back-to-back (the existing multi-part mix), preview + export via Nv152VtRun.
 */
public final class Nv158Cd implements Nv152Tpl.R {
    static {
        Nv105T.p("tmpl158_n", "Spinning CD & Water Reflection", "CD Berputar & Refleksi Air", "CD rotatif & reflet d'eau",
                "Forgó CD és víztükör", "回転CD＆水面反射", "旋轉 CD 與水面倒影");
        Nv105T.p("tmpl158_d", "16:9 · mashup of song parts (5 by default, add / remove in Edit, ~16 s each): spinning CD in a glass case, word-by-word lyrics and a water reflection",
                "16:9 · mashup bagian lagu (bawaan 5, tambah / hapus di Edit, ±16 dtk per lagu): CD berputar di kotak kaca, lirik menyala per kata dan refleksi air",
                "16:9 · mashup de parties de titres (5 par défaut, ajouter / retirer dans Modifier, ~16 s chacune) : CD rotatif dans un boîtier en verre, paroles mot à mot et reflet dans l'eau",
                "16:9 · dalrészletek mashupja (alapból 5, hozzáadás / törlés a Szerkesztésben, kb. 16 mp részenként): forgó CD üvegtokban, szavanként világító dalszöveg és víztükör",
                "16:9・曲パートのマッシュアップ（初期値5つ、編集で追加／削除、各約16秒）：ガラスケースで回るCD、単語ごとに光る歌詞と水面反射",
                "16:9・歌曲片段混搭（預設 5 段，在「編輯」中新增／移除，每段約 16 秒）：玻璃盒中旋轉的 CD、逐字亮起的歌詞與水面倒影");
        Nv105T.p("tmpl158_intro", "Intro insert photos", "Foto sisip pembuka", "Photos d'insertion d'ouverture",
                "Nyitó behelyező fotók", "オープニング挿入写真", "開頭插入相片");
        Nv105T.p("tmpl158_intro_s", "Your own album photos inserted into the case one by one at the start — separate from the per-song disc pictures below. Empty = the song covers are used. Tap × to remove, then add another to replace.",
                "Foto album milikmu yang disisipkan ke kotak CD satu per satu di awal — terpisah dari gambar cakram per lagu di bawah. Kosong = memakai sampul lagu. Ketuk × untuk menghapus, lalu tambah lagi untuk mengganti.",
                "Tes propres photos d'album insérées une à une dans le boîtier au début — séparées des images de disque par titre ci-dessous. Vide = les pochettes sont utilisées. Touche × pour retirer, puis ajoute-en une autre pour remplacer.",
                "A saját albumfotóid kerülnek be egyenként a tokba az elején — külön a lenti dalonkénti lemezképektől. Üresen a dalborítók használatosak. × = törlés, majd új hozzáadásával cserélhető.",
                "冒頭でケースに1枚ずつ挿入される自分のアルバム写真です。下の曲ごとのディスク画像とは別です。空の場合は曲のジャケットを使います。×で削除して、追加で差し替えできます。",
                "開頭時逐一插入光碟盒的你自己的專輯相片，與下方每首歌的光碟圖片分開。留空則使用歌曲封面。點 × 移除，再新增即可更換。");
        Nv105T.p("tmpl158_disc", "Disc picture per song", "Gambar cakram per lagu", "Image du disque par titre",
                "Lemezkép dalonként", "曲ごとのディスク画像", "每首歌的光碟圖片");
        Nv105T.p("tmpl158_disc_s", "Each song slot has its own disc picture: the song cover by default, replaceable from your gallery. Parts are added / removed in Edit (5 by default, up to 10).",
                "Tiap slot lagu punya gambar cakram sendiri: bawaan sampul lagu, bisa diganti dari galeri. Bagian ditambah / dihapus di Edit (bawaan 5, maksimal 10).",
                "Chaque emplacement a sa propre image de disque : la pochette par défaut, remplaçable depuis ta galerie. Les parties s'ajoutent / se retirent dans Modifier (5 par défaut, 10 max).",
                "Minden dalhelynek saját lemezképe van: alapból a dalborító, galériából cserélhető. Részek hozzáadása / törlése a Szerkesztésben (alapból 5, legfeljebb 10).",
                "各曲スロットに専用のディスク画像があります。初期値は曲のジャケットで、ギャラリーから変更できます。パートの追加／削除は「編集」で（初期値5つ、最大10）。",
                "每個歌曲欄位都有自己的光碟圖片：預設為歌曲封面，可從相簿更換。片段在「編輯」中新增／移除（預設 5 段，最多 10 段）。");
        Nv105T.p("tmpl158_wm", "Watermark", "Watermark", "Filigrane", "Vízjel", "ウォーターマーク", "浮水印");
        Nv105T.p("tmpl158_wm_s", "Static text under the lyrics (on by default)", "Teks statis di bawah lirik (bawaan menyala)",
                "Texte fixe sous les paroles (activé par défaut)", "Állandó szöveg a dalszöveg alatt (alapból bekapcsolva)",
                "歌詞の下の固定テキスト（初期値オン）", "歌詞下方的固定文字（預設開啟）");
        Nv105T.p("tmpl158_wm_h", "Watermark text (empty = NovarioN)", "Teks watermark (kosong = NovarioN)",
                "Texte du filigrane (vide = NovarioN)", "Vízjel szövege (üres = NovarioN)",
                "ウォーターマークのテキスト（空＝NovarioN）", "浮水印文字（空白 = NovarioN）");
        Nv105T.p("tmpl158_fx18", "Water reflection", "Pantulan air", "Reflet dans l'eau", "Víztükör", "水面反射", "水面倒影");
        Nv105T.p("tmpl158_fx18_s", "The case, lyrics and watermark reflected in rippling water at the bottom",
                "Kotak CD, lirik dan watermark terpantul di air beriak di bagian bawah",
                "Le boîtier, les paroles et le filigrane reflétés dans l'eau ondulante en bas",
                "A tok, a dalszöveg és a vízjel tükröződik a fodrozódó vízben alul",
                "ケース・歌詞・ウォーターマークが下部の波打つ水面に反射します",
                "光碟盒、歌詞與浮水印倒映在下方波動的水面");
        Nv105T.p("tmpl158_fx19", "Cover glow", "Cahaya sampul", "Halo de la pochette", "Borítófény", "ジャケットの光", "封面光暈");
        Nv105T.p("tmpl158_fx19_s", "Soft ambient light tinted by the playing cover's colour",
                "Cahaya lembut berwarna mengikuti sampul lagu yang diputar",
                "Lumière douce teintée par la couleur de la pochette en cours",
                "Lágy fény a játszott borító színével", "再生中のジャケットの色に染まる柔らかい光",
                "以播放中封面顏色染色的柔和環境光");
        Nv105T.p("tmpl158_fx20", "Lyric glitch", "Glitch lirik", "Glitch des paroles", "Dalszöveg-glitch", "歌詞グリッチ", "歌詞故障效果");
        Nv105T.p("tmpl158_fx20_s", "A subtle distortion on some line changes", "Distorsi halus di sebagian pergantian baris",
                "Une légère distorsion sur certains changements de ligne", "Finom torzítás néhány sorváltásnál",
                "一部の行切り替えで かすかな歪み", "部分歌詞換行時的細微扭曲");
        Nv105T.p("tmpl158_fx21", "Opening cover cycle", "Pembuka siklus sampul", "Cycle d'ouverture des pochettes",
                "Nyitó borítóciklus", "オープニングのジャケット巡回", "開頭封面輪播");
        Nv105T.p("tmpl158_fx21_s", "Quickly cycles through every cover, then settles on the first song",
                "Berganti cepat melewati semua sampul, lalu berhenti di lagu pertama",
                "Parcourt vite toutes les pochettes, puis se pose sur le premier titre",
                "Gyorsan végigmegy minden borítón, majd megállapodik az első dalnál",
                "すべてのジャケットを素早く巡回して最初の曲に落ち着きます",
                "快速輪播所有封面，然後停在第一首歌");
        Nv105T.p("tmpl158_fx22", "CD swap transition", "Transisi ganti CD", "Transition de changement de CD",
                "CD-csere átmenet", "CD交換トランジション", "換片轉場");
        Nv105T.p("tmpl158_fx22_s", "Fast spin and disc swap when the song changes",
                "Putaran cepat dan ganti cakram saat lagu berganti",
                "Rotation rapide et échange de disque au changement de titre",
                "Gyors pörgés és lemezcsere dalváltáskor", "曲が変わると高速回転してディスクを交換",
                "換歌時快速旋轉並更換光碟");
    }
    static void init() {}

    public Nv158Cd() {
        pText.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        pWm.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
    }

    public String id() { return Nv152Tpl.CD; }
    public int[] aspect() { return new int[]{16, 9}; }
    public long defaults() {
        return (1L << Nv152Tpl.FX_CD_WATER) | (1L << Nv152Tpl.FX_CD_GLOW) | (1L << Nv152Tpl.FX_CD_GLITCH)
                | (1L << Nv152Tpl.FX_CD_OPEN) | (1L << Nv152Tpl.FX_CD_SWAP) | (1L << Nv152Tpl.FX_FADE);
    }

    private final Paint pBmp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pWm = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final RectF rd = new RectF();
    private final Path clip = new Path();

    private Bitmap scene;
    private Canvas sceneC;
    private final Nv122Water water = new Nv122Water();   // the app's Pantulan air effect (reused, not imitated)

    // dominant-colour cache per cover bitmap (identity)
    private final Bitmap[] tintSrc = new Bitmap[12];
    private final int[] tintVal = new int[12];
    private Bitmap tintBmp;
    private Canvas tintCv;
    private final int[] tintPx = new int[24 * 24];

    private final float[] lit = new float[64];

    // r7-perf: per-frame allocations removed (intro list, float[3] states, gradients, BlurMaskFilter,
    // Rect, lyric split+measure layout). Gradient/filter caches key on rounded geometry: steady state
    // reuses, zoom/swap rebuilds exactly as before. Lyric layout cached per line+size (was: splitWords
    // + measureText of every word, up to 8 shrink tries, every frame).
    private Bitmap[] introBuf;
    private final float[] openStBuf = new float[3], swapBuf = new float[3];
    private final Rect srcR = new Rect();
    private RadialGradient glowGrad; private int glowKey;
    private BlurMaskFilter caseBlur; private float caseBlurR = -1f;
    private RadialGradient discGrad; private int discKey;
    private SweepGradient sheenGrad; private int sheenKey;
    private LinearGradient caseGrad; private int caseKey;
    private Object layLines, layWords; private int layPick = -1, layW = -1, layH = -1;
    private String[] layWordArr; private int[] layLen, layRow; private float[] layWw, layWx; private int layRows; private float layFs;
    private float layLyrSize = -1f; private int layLyrFont = -2, lyrColNow;   // r8-tmpl
    private String wrapFor; private String[] wrapWords; private float[] wrapWw; private float wrapFs = -1f, wrapMax = -1f;

    public void draw(Canvas c, Nv152Tpl.In in) {
        try {
            draw0(c, in);
        } catch (Throwable e) {
            try { c.drawColor(Color.BLACK); } catch (Throwable ignored) {}
        }
    }

    private void draw0(Canvas c, Nv152Tpl.In in) {
        final int W = in.W > 0 ? in.W : c.getWidth(), H = in.H > 0 ? in.H : c.getHeight();
        if (W <= 0 || H <= 0) return;
        if (scene == null || scene.getWidth() != W || scene.getHeight() != H) {
            if (scene != null) scene.recycle();
            scene = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            sceneC = new Canvas(scene);
        }
        scene.eraseColor(0xFF000000);
        int sv = sceneC.save();
        try { compose(sceneC, in, W, H); } finally { sceneC.restoreToCount(sv); }
        c.drawBitmap(scene, 0, 0, null);
        if (in.fx(Nv152Tpl.FX_CD_WATER)) water.draw(c, scene, W, H, Nv158CdPure.WATER_K, in.t, Nv158CdPure.WATER_TOP);
        if (in.fx(Nv152Tpl.FX_FADE)) {
            float a = Nv158CdPure.fade(in.t, in.dur);
            if (a < 1f) {
                pFill.setShader(null);
                pFill.setColor(Color.BLACK);
                pFill.setAlpha(Math.round((1f - a) * 255));
                c.drawRect(0, 0, W, H, pFill);
                pFill.setAlpha(255);
            }
        }
    }

    private Bitmap coverOf(Nv152Tpl.In in, int k) {
        Bitmap b = null;
        if (in.avatars != null && k >= 0 && k < in.avatars.length) b = in.avatars[k];
        if (b == null && k == in.part) b = in.cover;
        return b != null && !b.isRecycled() ? b : null;
    }

    private void compose(Canvas c, Nv152Tpl.In in, int W, int H) {
        final long t = in.t;
        final float s = H / 1080f;
        final int parts = Math.max(1, in.parts);
        final int part = Math.max(0, Math.min(parts - 1, in.part));
        long firstLine = in.ls != null && in.ls.length > 0 ? in.ls[0] : -1;
        boolean openOn = in.fx(Nv152Tpl.FX_CD_OPEN);
        // r7-tmpl (Nova 10:06): intro insert photos are their OWN set (in.a, user-chosen album photos);
        // until the user sets any, the per-song slot covers are inserted instead.
        int introN = 0;
        if (in.a != null) {
            if (introBuf == null || introBuf.length < in.a.length) introBuf = new Bitmap[in.a.length];
            for (Bitmap b : in.a) if (b != null && !b.isRecycled()) introBuf[introN++] = b;
        }
        int cycCount = introN == 0 ? parts : introN;
        long openDur = openOn ? Nv158CdPure.openDur(Math.max(parts, cycCount), firstLine, in.partEnd) : 0;
        float[] openSt = openStBuf;
        if (openOn) { float[] os = Nv158CdPure.openState(t, openDur, cycCount); openSt[0] = os[0]; openSt[1] = os[1]; openSt[2] = os[2]; }
        else { openSt[0] = -1; openSt[1] = 0; openSt[2] = 0; }
        int openCover = openSt[0] < 0 ? -1 : (int) openSt[0];
        boolean openSettle = openSt[1] > 0;
        float[] swap = swapBuf;
        if (in.fx(Nv152Tpl.FX_CD_SWAP) && openCover < 0) { float[] sw = Nv158CdPure.swap(t, in.partStarts, part); swap[0] = sw[0]; swap[1] = sw[1]; swap[2] = sw[2]; }
        else { swap[0] = -1; swap[1] = part; swap[2] = 0f; }
        float angle = Nv158CdPure.spinDeg(t, in.partStarts, openDur, in.fx(Nv152Tpl.FX_CD_SWAP), openOn);

        // geometry
        float caseSize = 0.64f * H;
        float cx = 0.715f * W, cy = 0.405f * H;
        float zoom = openCover >= 0 || (openOn && t < openDur) ? Nv158CdPure.openZoom(t, openDur) : 1f;
        if (zoom != 1f) { cx += (zoom - 1f) * 0.20f * W; cy -= (zoom - 1f) * 0.05f * H; }
        float size = caseSize * zoom;
        float discR = size * 0.465f;

        int shown = openCover >= 0 && !openSettle && introN == 0 ? openCover : part;
        Bitmap shownBmp = openCover >= 0 && !openSettle && introN != 0 ? introBuf[openCover] : coverOf(in, shown);
        int tint = tintOf(shownBmp);
        if (swap[0] >= 0) tint = Nv158CdPure.blend(tintOf(coverOf(in, (int) swap[0])), tintOf(coverOf(in, (int) swap[1])), Nv158CdPure.smooth(swap[2]));

        // 1. pitch black + ambient glow tinted by the active cover
        c.drawColor(0xFF000000);
        if (in.fx(Nv152Tpl.FX_CD_GLOW)) {
            float gr = 0.66f * H * Math.min(1.5f, zoom);
            int gk = (Math.round(cx) * 73856093) ^ (Math.round(cy) * 19349663) ^ (Math.round(gr) * 83492791) ^ tint;
            if (glowGrad == null || gk != glowKey) {
                glowKey = gk;
                glowGrad = new RadialGradient(cx, cy, gr,
                        new int[]{Nv158CdPure.withAlpha(tint, 0.42f), Nv158CdPure.withAlpha(tint, 0.16f), Nv158CdPure.withAlpha(tint, 0f)},
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
            }
            pFill.setShader(glowGrad);
            pFill.setAlpha(255);
            c.drawRect(0, 0, W, H, pFill);
            pFill.setShader(null);
        }

        // 2. case shadow, disc(s), glass case
        pFill.setColor(0xFF000000);
        pFill.setAlpha(150);
        float cbr = Math.max(1f, 26f * s * zoom);
        if (caseBlur == null || cbr != caseBlurR) { caseBlur = new BlurMaskFilter(cbr, BlurMaskFilter.Blur.NORMAL); caseBlurR = cbr; }
        pFill.setMaskFilter(caseBlur);
        rd.set(cx - size / 2f, cy - size / 2f + 18f * s, cx + size / 2f, cy + size / 2f + 18f * s);
        c.drawRoundRect(rd, 14f * s, 14f * s, pFill);
        pFill.setMaskFilter(null);
        pFill.setAlpha(255);

        if (swap[0] >= 0) {
            float p = Nv158CdPure.easeInOut(swap[2]);
            float off = size * 0.52f;
            drawDisc(c, cx + off * p, cy + size * 0.03f * p, discR, coverOf(in, (int) swap[0]), angle, 1f - p * 0.85f, titleOf(in, (int) swap[0]), s);
            drawDisc(c, cx + off * (1f - p), cy - size * 0.02f * (1f - p), discR, coverOf(in, (int) swap[1]), angle, 0.25f + 0.75f * p, titleOf(in, (int) swap[1]), s);
        } else if (openCover >= 0) {
            // insert animation: previous photo slides out left, the next disc slides into the case from the right
            float ins = Nv158CdPure.insertX(openSt[2]);
            if (openCover > 0 || openSettle) {
                int prev = openSettle ? cycCount - 1 : openCover - 1;
                Bitmap pb = introN == 0 ? coverOf(in, prev) : introBuf[prev];
                float out = Nv158CdPure.easeOut(Nv158CdPure.clamp01(openSt[2] / 0.35f));
                if (out < 1f) drawDisc(c, cx - size * 0.42f * out, cy, discR, pb, angle, 0.9f * (1f - out), "", s);
            }
            drawDisc(c, cx + size * 0.48f * ins, cy - size * 0.02f * ins, discR, shownBmp, angle,
                    0.35f + 0.65f * (1f - ins), titleOf(in, shown), s);
        } else {
            drawDisc(c, cx, cy, discR, shownBmp, angle, 1f, titleOf(in, shown), s);
        }
        drawCase(c, cx, cy, size, s, tint);

        // 3. left: dots, lyrics, watermark
        float lx = 0.055f * W;
        float dotR = Math.max(1.5f, 0.0062f * H);
        float pulse = in.vocal ? 0.75f + 0.25f * (float) Math.sin(t / 280.0) : 0.45f;
        pFill.setColor(0xFFFFFFFF);
        pFill.setAlpha(Math.round(255 * pulse));
        pFill.setShadowLayer(8f * s, 0, 0, 0xAAFFFFFF);
        c.drawCircle(lx + dotR, 0.295f * H, dotR, pFill);
        c.drawCircle(lx + dotR * 4.2f, 0.295f * H, dotR, pFill);
        pFill.clearShadowLayer();
        pFill.setAlpha(255);

        float la = openOn ? Nv158CdPure.openLyricAlpha(t, openDur) : 1f;
        if (la > 0.01f) drawLyrics(c, in, W, H, s, lx, la);
        if (in.watermark != null && in.watermark.trim().length() > 0) {
            pWm.setTextSize(0.028f * H);
            pWm.setColor(0xFFFFFFFF);
            pWm.setAlpha(205);
            pWm.setShadowLayer(6f * s, 0, 1f * s, 0x88000000);
            c.drawText(in.watermark.trim(), lx, 0.645f * H, pWm);
            pWm.clearShadowLayer();
        }
    }

    private String titleOf(Nv152Tpl.In in, int k) {
        if (in.titles != null && k >= 0 && k < in.titles.length && in.titles[k] != null) return in.titles[k];
        return k == in.part && in.title != null ? in.title : "";
    }

    /** Dominant colour of a cover (bright/saturation weighted via Nv152TpKarPure), cached per bitmap. */
    private int tintOf(Bitmap b) {
        if (b == null) return 0xFFB8C4D8;
        for (int i = 0; i < tintSrc.length; i++) if (tintSrc[i] == b) return tintVal[i];
        int v = 0xFFB8C4D8;
        try {
            if (tintBmp == null) { tintBmp = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888); tintCv = new Canvas(tintBmp); }
            tintBmp.eraseColor(0);
            rd.set(0, 0, 24, 24);
            pBmp.setAlpha(255);
            tintCv.drawBitmap(b, null, rd, pBmp);
            tintBmp.getPixels(tintPx, 0, 24, 0, 0, 24, 24);
            v = Nv152TpKarPure.tintFrom(tintPx, tintPx.length, v);
            int lum = (int) (0.299f * ((v >> 16) & 255) + 0.587f * ((v >> 8) & 255) + 0.114f * (v & 255));
            if (lum < 46) v = Nv158CdPure.blend(v, 0xFFFFFFFF, 0.38f);   // near-black cover: lift so the glow still shows
        } catch (Throwable ignored) {}
        System.arraycopy(tintSrc, 0, tintSrc, 1, tintSrc.length - 1);
        System.arraycopy(tintVal, 0, tintVal, 1, tintVal.length - 1);
        tintSrc[0] = b; tintVal[0] = v;
        return v;
    }

    /** Spinning disc: cover art clipped to a circle, grooves, iridescent sheen, hub + centre hole. */
    private void drawDisc(Canvas c, float cx, float cy, float r, Bitmap cover, float angle, float alpha, String title, float s) {
        if (r <= 2 || alpha <= 0.01f) return;
        int a = Math.round(255 * Nv158CdPure.clamp01(alpha));
        int sv = c.save();
        clip.reset();
        clip.addCircle(cx, cy, r, Path.Direction.CW);
        c.clipPath(clip);
        if (cover != null) {
            c.save();
            c.rotate(angle % 360f, cx, cy);
            float side = r * 2.02f;
            rd.set(cx - side / 2f, cy - side / 2f, cx + side / 2f, cy + side / 2f);
            pBmp.setAlpha(a);
            // centre-crop the cover to a square so it fills the disc without stretching
            int bw = cover.getWidth(), bh = cover.getHeight(), m = Math.min(bw, bh);
            srcR.set((bw - m) / 2, (bh - m) / 2, (bw + m) / 2, (bh + m) / 2);   // r7-perf
            c.drawBitmap(cover, srcR, rd, pBmp);
            c.restore();
        } else {
            int dk = (Math.round(cx) * 73856093) ^ (Math.round(cy) * 19349663) ^ (Math.round(r) * 83492791);
            if (discGrad == null || dk != discKey) {
                discKey = dk;
                discGrad = new RadialGradient(cx - r * 0.3f, cy - r * 0.3f, r * 1.5f,
                        new int[]{0xFF3A4356, 0xFF141922}, null, Shader.TileMode.CLAMP);
            }
            pFill.setShader(discGrad);
            pFill.setAlpha(a);
            c.drawCircle(cx, cy, r, pFill);
            pFill.setShader(null);
            if (title != null && title.trim().length() > 0) {
                pText.setTextSize(r * 0.62f);
                pText.setColor(0xFFFFFFFF);
                pText.setAlpha(Math.round(a * 0.8f));
                pText.setTextAlign(Paint.Align.CENTER);
                String ini = new String(Character.toChars(title.trim().codePointAt(0))).toUpperCase(java.util.Locale.ROOT);
                c.drawText(ini, cx, cy + r * 0.22f, pText);
                pText.setTextAlign(Paint.Align.LEFT);
            }
        }
        // grooves
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(0xFFFFFFFF);
        for (int i = 0; i < 5; i++) {
            pStroke.setAlpha(Math.round(a * 0.10f));
            pStroke.setStrokeWidth(Math.max(1f, 1.6f * s));
            c.drawCircle(cx, cy, r * (0.42f + i * 0.13f), pStroke);
        }
        // sheen sweeping against the spin
        c.save();
        c.rotate(-angle * 0.35f % 360f, cx, cy);
        int shk = (Math.round(cx) * 73856093) ^ (Math.round(cy) * 19349663);
        if (sheenGrad == null || shk != sheenKey) {
            sheenKey = shk;
            sheenGrad = new SweepGradient(cx, cy,
                    new int[]{0x00FFFFFF, Nv158CdPure.withAlpha(0xFFFFFFFF, 0.20f), 0x00FFFFFF, Nv158CdPure.withAlpha(0xFFBFE3FF, 0.14f), 0x00FFFFFF},
                    new float[]{0f, 0.16f, 0.38f, 0.62f, 1f});
        }
        pFill.setShader(sheenGrad);
        pFill.setAlpha(a);
        c.drawCircle(cx, cy, r, pFill);
        pFill.setShader(null);
        c.restore();
        // hub + hole
        pFill.setColor(0xFFE8ECF2);
        pFill.setAlpha(a);
        c.drawCircle(cx, cy, r * 0.185f, pFill);
        pStroke.setColor(0xFF9AA4B4);
        pStroke.setAlpha(Math.round(a * 0.8f));
        pStroke.setStrokeWidth(Math.max(1f, 2f * s));
        c.drawCircle(cx, cy, r * 0.185f, pStroke);
        c.drawCircle(cx, cy, r * 0.115f, pStroke);
        pFill.setColor(0xFF050607);
        pFill.setAlpha(a);
        c.drawCircle(cx, cy, r * 0.062f, pFill);
        // rim light
        pStroke.setColor(0xFFFFFFFF);
        pStroke.setAlpha(Math.round(a * 0.55f));
        pStroke.setStrokeWidth(Math.max(1f, 2.4f * s));
        c.drawCircle(cx, cy, r - pStroke.getStrokeWidth() / 2f, pStroke);
        pStroke.setAlpha(255);
        c.restoreToCount(sv);
    }

    /** Transparent jewel case over the disc: glass fill, bright edges, spine strip, corner clips, diagonal sheen. */
    private void drawCase(Canvas c, float cx, float cy, float size, float s, int tint) {
        float l = cx - size / 2f, tp = cy - size / 2f, r = cx + size / 2f, b = cy + size / 2f;
        float rad = Math.max(2f, 12f * s);
        rd.set(l, tp, r, b);
        int ck = (Math.round(l) * 73856093) ^ (Math.round(tp) * 19349663) ^ (Math.round(r) * 83492791) ^ Math.round(b);
        if (caseGrad == null || ck != caseKey) {
            caseKey = ck;
            caseGrad = new LinearGradient(l, tp, r, b,
                    new int[]{0x14FFFFFF, 0x05FFFFFF, 0x00FFFFFF, 0x0DFFFFFF},
                    new float[]{0f, 0.35f, 0.7f, 1f}, Shader.TileMode.CLAMP);
        }
        pFill.setShader(caseGrad);
        pFill.setAlpha(255);
        c.drawRoundRect(rd, rad, rad, pFill);
        pFill.setShader(null);
        // spine (left hinge strip)
        pFill.setColor(0xFFFFFFFF);
        pFill.setAlpha(26);
        c.drawRect(l, tp + rad, l + size * 0.045f, b - rad, pFill);
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(0xFFFFFFFF);
        pStroke.setAlpha(70);
        pStroke.setStrokeWidth(Math.max(1f, 1.6f * s));
        c.drawLine(l + size * 0.045f, tp + rad, l + size * 0.045f, b - rad, pStroke);
        // outer + inner edges
        pStroke.setAlpha(165);
        pStroke.setStrokeWidth(Math.max(1f, 3f * s));
        c.drawRoundRect(rd, rad, rad, pStroke);
        float in2 = size * 0.018f;
        rd.set(l + in2, tp + in2, r - in2, b - in2);
        pStroke.setAlpha(80);
        pStroke.setStrokeWidth(Math.max(1f, 1.6f * s));
        c.drawRoundRect(rd, rad * 0.8f, rad * 0.8f, pStroke);
        // corner / edge clips of a jewel case
        pFill.setColor(0xFFFFFFFF);
        pFill.setAlpha(120);
        float cw = size * 0.055f, ch = size * 0.02f;
        c.drawRect(l + size * 0.10f, tp, l + size * 0.10f + cw, tp + ch, pFill);
        c.drawRect(r - size * 0.10f - cw, tp, r - size * 0.10f, tp + ch, pFill);
        c.drawRect(l + size * 0.10f, b - ch, l + size * 0.10f + cw, b, pFill);
        c.drawRect(r - size * 0.10f - cw, b - ch, r - size * 0.10f, b, pFill);
        c.drawRect(r - ch, cy - cw / 2f, r, cy + cw / 2f, pFill);
        // top light catching the glass, tinted by the cover
        pStroke.setColor(Nv158CdPure.blend(0xFFFFFFFF, tint, 0.35f));
        pStroke.setAlpha(190);
        pStroke.setStrokeWidth(Math.max(1f, 2.6f * s));
        c.drawLine(l + rad, tp + 1.5f * s, r - rad, tp + 1.5f * s, pStroke);
        pStroke.setAlpha(255);
        pFill.setAlpha(255);
    }

    // ------------------------------------------------------------------ lyrics
    private void drawLyrics(Canvas c, Nv152Tpl.In in, int W, int H, float s, float lx, float openA) {
        lyrColNow = in.lyrCol;   // r8-tmpl
        if (!in.lyrOn) return;   // r8-tmpl: shared lyric on/off (watermark/disc stay)
        // r8-tmpl: picked lyric font (default sans); colour applied in drawWords/title below
        pText.setTypeface(Nv159Tmpl.lyrTypeface(in, Nv159Tmpl.TF_SANS));
        long t = in.t;
        int pick = Nv158CdPure.linePick(in.ls, in.le, t);
        if (pick < 0 || in.lines == null || pick >= in.lines.length) {
            // no synced lyrics (or past the last line): song title + artist, static
            String ttl = in.title == null ? "" : in.title.trim();
            if (ttl.length() == 0) return;
            float fs = 0.052f * H * in.lyrSize;   // r8-tmpl
            pText.setTextSize(fs);
            pText.setColor(Nv159TmplPure.colOr(in.lyrCol, 0xFFFFFFFF));   // r8-tmpl
            pText.setAlpha(Math.round(235 * openA));
            pText.setShadowLayer(10f * s, 0, 2f * s, 0x99000000);
            drawWrapped(c, ttl, lx, (0.375f + in.lyrY) * H, 0.44f * W, fs);   // r8-tmpl
            String art = in.artist == null ? "" : in.artist.trim();
            if (art.length() > 0) {
                pText.setTextSize(fs * 0.62f);
                pText.setAlpha(Math.round(150 * openA));
                c.drawText(art, lx, (0.375f + in.lyrY) * H + fs * 1.55f, pText);   // r8-tmpl
            }
            pText.clearShadowLayer();
            return;
        }
        boolean active = Nv158CdPure.lineActive(in.ls, in.le, pick, t);
        long ls = in.ls[pick], le = in.le != null && pick < in.le.length ? in.le[pick] : ls + 4000;
        // r7-perf: split + measure + wrap layout cached per line/size; lit/alpha still per frame.
        if (layPick != pick || layLines != in.lines || layWords != in.words || layW != W || layH != H || layWordArr == null
                || layLyrSize != in.lyrSize || layLyrFont != in.lyrFont) {   // r8-tmpl
            layPick = pick; layLines = in.lines; layWords = in.words; layW = W; layH = H;
            layLyrSize = in.lyrSize; layLyrFont = in.lyrFont;
            layWordArr = in.words != null && pick < in.words.length && in.words[pick] != null && in.words[pick].length > 0
                    ? in.words[pick] : Nv152TpKarPure.splitWords(in.lines[pick]);
            int m = Math.min(layWordArr.length, lit.length);
            layLen = new int[m];
            for (int i = 0; i < m; i++) layLen[i] = layWordArr[i] == null ? 0 : layWordArr[i].length();
            float maxW = 0.44f * W;
            float fs0 = 0.052f * H * in.lyrSize;   // r8-tmpl
            layWw = new float[m]; layRow = new int[m]; layWx = new float[m];
            layRows = 1;
            for (int tries = 0; tries < 8; tries++) {
                pText.setTextSize(fs0);
                for (int i = 0; i < m; i++) layWw[i] = pText.measureText(layWordArr[i] == null ? "" : layWordArr[i]);
                layRows = Nv152TpKarPure.wrap(layWw, m, pText.measureText(" "), maxW, layRow, layWx, null);
                if (layRows <= 3 || fs0 <= 0.030f * H * in.lyrSize) break;   // r8-tmpl
                fs0 *= 0.90f;
            }
            layFs = fs0;
        }
        String[] words = layWordArr;
        int n = Math.min(words.length, lit.length);
        if (n == 0) return;
        int[] len = layLen;
        long[] ws = in.ws != null && pick < in.ws.length ? in.ws[pick] : null;
        long[] we = in.we != null && pick < in.we.length ? in.we[pick] : null;
        Nv158CdPure.lit(n, len, ws, we, ls, le, t, lit);
        float alpha = Nv158CdPure.lineAlpha(ls, le, t, active) * openA;
        float fs = layFs;
        int[] row = layRow;
        float[] wx = layWx;
        int rows = layRows;
        pText.setTextSize(fs);
        float lh = fs * 1.20f;
        float base = (0.375f + in.lyrY) * H + (active ? (1f - Nv158CdPure.easeOut((t - ls) / 300f)) * 10f * s : 0f);   // r8-tmpl

        float gl = in.fx(Nv152Tpl.FX_CD_GLITCH) && active ? Nv158CdPure.glitch(in.seed, ls, t - ls) : 0f;
        if (gl > 0.02f) {
            float blockTop = base - fs, blockH = rows * lh;
            // red / cyan ghosts
            drawWords(c, words, n, row, wx, lx + 4f * s * gl, base, lh, alpha * gl * 0.55f, 1, s);
            drawWords(c, words, n, row, wx, lx - 4f * s * gl, base, lh, alpha * gl * 0.55f, 2, s);
            // sliced bands
            for (int band = 0; band < 3; band++) {
                int sign = Nv158CdPure.glitchSign(in.seed, ls, band);
                int sv = c.save();
                c.clipRect(0, blockTop + blockH * band / 3f, W * 0.62f, blockTop + blockH * (band + 1) / 3f);
                drawWords(c, words, n, row, wx, lx + sign * 11f * s * gl, base, lh, alpha, 0, s);
                c.restoreToCount(sv);
            }
        } else {
            drawWords(c, words, n, row, wx, lx, base, lh, alpha, 0, s);
        }
    }

    /** mode 0 = gray→white by lit progress, 1 = red ghost, 2 = cyan ghost. */
    private void drawWords(Canvas c, String[] words, int n, int[] row, float[] wx, float lx, float base, float lh,
                           float alpha, int mode, float s) {
        for (int i = 0; i < n; i++) {
            String w = words[i];
            if (w == null || w.length() == 0) continue;
            float br = Nv158CdPure.bright(lit[i]);
            if (mode == 1) pText.setColor(0xFFFF3B30);
            else if (mode == 2) pText.setColor(0xFF32D6FF);
            else if (lyrColNow != 0) {   // r8-tmpl: picked colour, dimmed until the word lights
                pText.setColor(Nv158VizPure.mix(Nv158VizPure.scale(lyrColNow, 0.35f), lyrColNow, br));
            } else {
                int v = Math.round(255 * br);
                pText.setColor(Color.rgb(v, v, v));
            }
            pText.setAlpha(Math.round(255 * Nv158CdPure.clamp01(alpha)));
            if (mode == 0 && lit[i] > 0.02f && lit[i] < 0.98f) pText.setShadowLayer(12f * s, 0, 0, 0xCCFFFFFF);
            else if (mode == 0) pText.setShadowLayer(8f * s, 0, 2f * s, 0x99000000);
            else pText.clearShadowLayer();
            c.drawText(w, lx + wx[i], base + row[i] * lh, pText);
        }
        pText.clearShadowLayer();
        pText.setAlpha(255);
    }

    private void drawWrapped(Canvas c, String text, float x, float base, float maxW, float fs) {
        if (wrapWords == null || !text.equals(wrapFor) || fs != wrapFs || maxW != wrapMax) {   // r7-perf
            wrapFor = text; wrapFs = fs; wrapMax = maxW;
            wrapWords = Nv152TpKarPure.splitWords(text);
            wrapWw = new float[wrapWords.length];
            for (int i = 0; i < wrapWords.length; i++) wrapWw[i] = pText.measureText(wrapWords[i]);
        }
        String[] words = wrapWords;
        float sp = pText.measureText(" ");
        float cxp = x, y = base;
        for (int wi = 0; wi < words.length; wi++) {
            String w = words[wi];
            float ww = wrapWw[wi];
            if (cxp > x && cxp + ww > x + maxW) { cxp = x; y += fs * 1.2f; }
            c.drawText(w, cxp, y, pText);
            cxp += ww + sp;
        }
    }

    public void release() {
        water.release();
        if (scene != null) { scene.recycle(); scene = null; sceneC = null; }
        if (tintBmp != null) { tintBmp.recycle(); tintBmp = null; tintCv = null; }
        java.util.Arrays.fill(tintSrc, null);
    }
}
