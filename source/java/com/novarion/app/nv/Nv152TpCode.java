package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;   // 270b: depth-of-field focus
import android.graphics.Camera;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import static com.novarion.app.nv.Nv152TpKarPure.*;

/**
 * NovarioN 1.23 C27 "Kode" (9:16, worker r2). Contract: {@link Nv152Tpl.R}. Lyric → code: {@link Nv152TpCodePure}.
 *
 * World = an editor page in px (font F = 44·scale, line height 1.55 F): tab bar + breadcrumb, line 0 comment
 * "// title — artist", line 1 header "export async function fn(): Promise<void> {", one code line per synced lyric line
 * (indented), last line "}". The camera looks at the (smoothed) cursor with zoom 2.2, the cursor sits at ≤ 55 % W
 * (line starts stay at ≥ 10 % W), and FX_TILT adds a slow 3D tilt (android.graphics.Camera rotateX 16° ±2, rotateY −12° ±3,
 * rotateZ −3°). Ending (last ~3 s): "}" is typed, the camera zooms out to the whole file and the tilt goes flat; a
 * terminal panel ALWAYS slides up (270, Nova 23:17, no toggle) printing "$ node src/<song>.js", lyric-code output
 * lines and green "done in x.xx s", scheduled to finish before dur in preview and export alike.
 * FX_POPUP / FX_WARN / FX_STATUS: seeded
 * autocomplete popup, yellow squiggle, inline badge.
 */
public final class Nv152TpCode implements Nv152Tpl.R {
    static {
        Nv105T.p("r2152_problems", "PROBLEMS", "MASALAH", "PROBLÈMES", "PROBLÉMÁK", "問題", "問題");
        Nv105T.p("r2152_output", "OUTPUT", "KELUARAN", "SORTIE", "KIMENET", "出力", "輸出");
        Nv105T.p("r2152_terminal", "TERMINAL", "TERMINAL", "TERMINAL", "TERMINÁL", "ターミナル", "終端機");
        Nv105T.p("r2152_done", "done in", "selesai dalam", "terminé en", "kész:", "完了", "完成，用時");
        Nv105T.p("r2152_ok", "ok", "oke", "ok", "rendben", "OK", "正常");
        Nv105T.p("r2152_refs", "%d refs", "%d referensi", "%d réf.", "%d hivatkozás", "参照 %d 件", "%d 個參照");
        Nv105T.p("r2152_warn", "1 warning", "1 peringatan", "1 avertissement", "1 figyelmeztetés", "警告 1 件", "1 個警告");
        Nv105T.p("r2152_saved", "saved", "tersimpan", "enregistré", "mentve", "保存済み", "已儲存");
    }

    public Nv152TpCode() {
        Typeface mono = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
        pCode.setTypeface(mono);
        pRefl.setTypeface(mono);
        pNum.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));
        pNum.setTextAlign(Paint.Align.RIGHT);
        pUi.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        pUiB.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        pTerm.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));
        pStroke.setStyle(Paint.Style.STROKE);
        pSquig.setStyle(Paint.Style.STROKE);
        pSquig.setStrokeCap(Paint.Cap.ROUND);
        pSquig.setStrokeJoin(Paint.Join.ROUND);
        java.util.Arrays.fill(stripLine, -1);   // r7-perf
    }

    public String id() { return Nv152Tpl.CODE; }
    public int[] aspect() { return new int[]{9, 16}; }
    public long defaults() {
        return (1L << Nv152Tpl.FX_POPUP) | (1L << Nv152Tpl.FX_WARN) | (1L << Nv152Tpl.FX_STATUS) | (1L << Nv152Tpl.FX_TILT);   // 270: terminal ending is always on, not a toggle
    }

    static final float FONT = 44f, LH = 1.55f, ZOOM = 2.2f, AX = 0.55f, AY = 0.60f, LEFT_MIN = 0.10f;
    static final long END_LEN = 3000;

    // palette
    static final int C_PLAIN = 0xFFABB2BF, C_KEY = 0xFFC678DD, C_STR = 0xFFA5E075, C_NUM = 0xFFF78C6C, C_PUNCT = 0xFF7C83FD,
            C_BRACK = 0xFFE5C07B, C_OP = 0xFFC792EA, C_COMMENT = 0xFF5C6773, C_OBJ = 0xFF3DDC84, C_OBJ2 = 0xFFFF9E3D,
            C_METHOD = 0xFF4FC3F7, C_METHOD2 = 0xFFFF4D6D, C_ARG = 0xFFE6C07B, C_ARG2 = 0xFF8BD5E6, C_TYPE = 0xFF56D4C8;

    static int color(byte ty) {
        boolean h = (ty & Nv152TpCodePure.HUE) != 0;
        switch (ty & 0x0F) {
            case Nv152TpCodePure.T_KEY: return C_KEY;
            case Nv152TpCodePure.T_STR: return C_STR;
            case Nv152TpCodePure.T_NUM: return C_NUM;
            case Nv152TpCodePure.T_PUNCT: return C_PUNCT;
            case Nv152TpCodePure.T_BRACK: return C_BRACK;
            case Nv152TpCodePure.T_OP: return C_OP;
            case Nv152TpCodePure.T_COMMENT: return C_COMMENT;
            case Nv152TpCodePure.T_OBJ: return h ? C_OBJ2 : C_OBJ;
            case Nv152TpCodePure.T_METHOD: return h ? C_METHOD2 : C_METHOD;
            case Nv152TpCodePure.T_ARG: return h ? C_ARG2 : C_ARG;
            case Nv152TpCodePure.T_TYPE: return C_TYPE;
            default: return C_PLAIN;
        }
    }

    private final Paint pCode = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pRefl = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pNum = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pUi = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pUiB = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pTerm = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pSquig = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Camera cam = new Camera();
    private final Matrix m = new Matrix(), m3 = new Matrix();
    private final RectF rr = new RectF();
    private final Path path = new Path();

    // screen shaders
    private int sW = -1, sH = -1;
    private Shader shBg, shVig, shCurGlow;
    private float curGlowW = -1f;

    // document cache
    private String[] cLines;
    private long[] cLs, cLe;
    private long[][] cWs;
    private String[][] cWords;
    private String cTitle, cArtist, cFile;
    private int cLang = -1;
    private float cF = -1f;
    private long cSeed, cDur = Long.MIN_VALUE, cFx = -1;
    private int cLyrFont = -2, lyrColNow;   // r8-tmpl
    private Nv152TpCodePure.Line[] code;     // all code lines (0 comment, 1 header, 2.. lyrics, last "}")
    private float[][] adv;                    // prefix advances per code line (len+1)
    private int nLyr;                         // lyric lines count
    private long[] lS, lE, lDone;             // lyric line start / end / fully typed, per lyric index
    private long[][] lWs, lWe;
    private int[] lGiven;
    private boolean[] lPop, lWarn;
    private long[] lPopAt;
    private String[][] lPopItems;
    private int[][] lWarnRange;
    private String[] lBadge;
    private int[] lBadgeCol;
    private long endAt;                       // ending start (E0)
    private String tabName, crumb;
    private String[] term;
    private float fileW, maxCodeW, indW;
    private String[] cOv;
    private String sProb, sOut, sTerm;

    // 1.23 r2 task 9 (worker tpl): editor effects handed in by the editor — Kilau (stronger neon glow) and Pecah (sparks when a line is done)
    private float glowK, shatterK;
    private long seedNow;
    static final long SPARK_MS = 750;

    // r7-perf: completed-line strip cache (glow baked once per line at 2x, then 1 bitmap blit/frame
    // instead of ~9 shadow-layer drawText per line), precomputed measures/paths/sparks, visible window.
    private final Paint pStrip = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final int STRIP_CAP = 20;
    private final Bitmap[] strips = new Bitmap[STRIP_CAP];
    private final int[] stripLine = new int[STRIP_CAP];
    private final int[] stripGlow = new int[STRIP_CAP];
    private float stripF = -1f;
    private long stripBytes;
    private String[] lineNum;
    private float tabW;
    private float[] badgeW, popW;
    private Path[] squig;
    private float[][] spark;
    private int[][] sparkCol;
    private String[] cOvRef;
    private float[] termTabW;
    private float[][] termAdv;
    private float termS = -1f;
    private float visX0 = -1e9f, visX1 = 1e9f;
    private final BlurMaskFilter[] blurF = new BlurMaskFilter[4];   // 270b: cached focus-blur buckets
    private float blurFF = -1f;
    private Shader shRefl; private float reflY = Float.NaN, reflF = -1f;   // 270b cached reflection fade

    // per-frame cursor state
    private int csLine;
    private float csTyped, csX, csY;

    public void draw(Canvas c, Nv152Tpl.In in) {
        try {
            draw0(c, in);
        } catch (Throwable e) {
            try { c.drawColor(0xFF07090D); } catch (Throwable ignored) {}
        }
    }

    // ------------------------------------------------------------------ cache
    private void prepare(Nv152Tpl.In in, float F) {
        String title = in.title == null ? "" : in.title.trim(), artist = in.artist == null ? "" : in.artist.trim();
        String file = in.file == null ? "" : in.file;
        String[] ov = overrides(in);
        if (code != null && in.lines == cLines && in.ls == cLs && in.le == cLe && in.ws == cWs && in.words == cWords && (ov == cOvRef || java.util.Arrays.equals(ov, cOv)) && title.equals(cTitle) && artist.equals(cArtist) && file.equals(cFile)   // r7-perf: ref hit skips equals
                && in.lang == cLang && F == cF && in.seed == cSeed && in.dur == cDur && in.fx == cFx && in.lyrFont == cLyrFont) return;   // r8-tmpl
        cLines = in.lines; cLs = in.ls; cLe = in.le; cWs = in.ws; cWords = in.words; cOv = ov == null ? null : ov.clone(); cOvRef = ov; cTitle = title; cArtist = artist; cFile = file; cLang = in.lang; cF = F; cSeed = in.seed; cDur = in.dur; cFx = in.fx; cLyrFont = in.lyrFont;   // r7-perf, r8-tmpl
        int lang = in.lang == 1 ? 1 : 0;
        String fn = Nv152TpCodePure.fnName(title);
        tabName = Nv152TpCodePure.fileName(title, lang, file);
        crumb = "src  \u203A  " + tabName + "  \u203A  \u0192 " + fn;
        boolean hasLyr = in.lines != null && in.lines.length > 0 && in.ls != null && in.ls.length >= in.lines.length;
        nLyr = hasLyr ? in.lines.length : 1;
        code = new Nv152TpCodePure.Line[nLyr + 3];
        String cm = title.length() == 0 && artist.length() == 0 ? "NovarioN" : (artist.length() == 0 ? title : (title.length() == 0 ? artist : title + " \u2014 " + artist));
        code[0] = new Nv152TpCodePure.Line("// " + cm, new int[0]);
        code[1] = new Nv152TpCodePure.Line(Nv152TpCodePure.header(fn, lang), new int[0]);
        lS = new long[nLyr]; lE = new long[nLyr]; lDone = new long[nLyr]; lWs = new long[nLyr][]; lWe = new long[nLyr][]; lGiven = new int[nLyr];
        lPop = new boolean[nLyr]; lWarn = new boolean[nLyr]; lPopAt = new long[nLyr]; lPopItems = new String[nLyr][]; lWarnRange = new int[nLyr][];
        lBadge = new String[nLyr]; lBadgeCol = new int[nLyr];
        if (hasLyr) {
            for (int k = 0; k < nLyr; k++) {
                String o = ov != null && k < ov.length ? ov[k] : null;
                lS[k] = in.ls[k];
                lE[k] = lineEnd(in.ls, in.le, k);
                lWs[k] = in.ws != null && k < in.ws.length ? in.ws[k] : null;
                lWe[k] = in.we != null && k < in.we.length ? in.we[k] : null;
                String[] w = in.words != null && k < in.words.length && in.words[k] != null ? Nv152TpKar.trimWords(in.words[k]) : splitWords(in.lines[k]);
                lGiven[k] = w.length;
                code[2 + k] = o != null && o.trim().length() > 0 ? Nv152TpCodePure.manual(o.trim(), w.length) : Nv152TpCodePure.convert(in.lines[k], lang);
            }
        } else {
            String co = "play(\"" + Nv152TpCodePure.esc(title.length() == 0 ? "NovarioN" : title) + "\")" + (artist.length() > 0 ? ".by(\"" + Nv152TpCodePure.esc(artist) + "\")" : "") + ";";
            code[2] = new Nv152TpCodePure.Line(co, new int[]{co.length()});
            lS[0] = 500; lE[0] = 3500; lGiven[0] = -1;
        }
        code[nLyr + 2] = new Nv152TpCodePure.Line("}", new int[]{1});
        long lastDone = 0;
        for (int k = 0; k < nLyr; k++) {
            lDone[k] = Nv152TpCodePure.typedDone(code[2 + k], lS[k], lE[k], lWs[k], lWe[k], lGiven[k]);
            lastDone = Math.max(lastDone, lDone[k]);
        }
        if (in.dur > 0) {
            endAt = in.dur - END_LEN;
            if (lastDone > endAt) endAt = Math.min(lastDone + 200, in.dur - 1800);   // 270: reserve room so the terminal always finishes
            endAt = Math.max(endAt, 0);
        } else endAt = lastDone + 800;
        // measure
        pCode.setTextSize(F);
        indW = pCode.measureText("  ");
        adv = new float[code.length][];
        maxCodeW = 0;
        for (int j = 0; j < code.length; j++) {
            String s = code[j].code;
            float[] wd = new float[s.length()];
            if (s.length() > 0) pCode.getTextWidths(s, wd);
            float[] a = new float[s.length() + 1];
            for (int i = 0; i < s.length(); i++) a[i + 1] = a[i] + wd[i];
            adv[j] = a;
            maxCodeW = Math.max(maxCodeW, ind(j, F) + a[s.length()]);
        }
        fileW = x0(F) + maxCodeW + 2f * F;
        // seeded extras
        String ok = Nv105T.t("r2152_ok"), saved = Nv105T.t("r2152_saved"), warn = Nv105T.t("r2152_warn");
        for (int k = 0; k < nLyr; k++) {
            Nv152TpCodePure.Line L = code[2 + k];
            int len = L.code.length();
            lPop[k] = in.fx(Nv152Tpl.FX_POPUP) && len >= 8 && rnd(in.seed, k * 3L + 1) < 0.35f;
            if (lPop[k]) {
                lPopAt[k] = lS[k] + (long) (0.4f * (lDone[k] - lS[k]));
                int at = (int) Nv152TpCodePure.typed(L, lS[k], lE[k], lWs[k], lWe[k], lGiven[k], lPopAt[k]);
                String[] ids = Nv152TpCodePure.idents(L, at, 3);
                String[] items = new String[3];
                String[] pad = {"await", "return", "const"};
                for (int q = 0, p = 0; q < 3; q++) items[q] = q < ids.length ? ids[q] : pad[p++];
                lPopItems[k] = items;
            }
            lWarn[k] = in.fx(Nv152Tpl.FX_WARN) && rnd(in.seed, k * 3L + 2) < 0.45f;   // 270: warning squiggle + pill on many lines, like the reference
            if (lWarn[k]) {
                int[] r = Nv152TpCodePure.longestIdent(L);
                if (r[0] < 0) lWarn[k] = false; else lWarnRange[k] = r;
            }
            if (lWarn[k] && in.fx(Nv152Tpl.FX_STATUS)) { lBadge[k] = "\u26A0 " + warn; lBadgeCol[k] = 0xFFE3B341; }
            else if (in.fx(Nv152Tpl.FX_STATUS) && len > 0 && rnd(in.seed, k * 3L + 3) < 0.4f) {
                int kind = (int) (rnd(in.seed, k * 3L + 4) * 4);
                switch (kind) {
                    case 0: lBadge[k] = "\u2713 " + ok; lBadgeCol[k] = 0xFF3FB950; break;
                    case 1: lBadge[k] = "\u26A1 " + (3 + (int) (rnd(in.seed, k * 7L + 5) * 40)) + "ms"; lBadgeCol[k] = 0xFF58A6FF; break;
                    case 2: lBadge[k] = "\u2197 " + Nv105T.f("r2152_refs", 2 + (int) (rnd(in.seed, k * 7L + 6) * 5)); lBadgeCol[k] = 0xFFBC8CFF; break;
                    default: lBadge[k] = "\u25CF " + saved; lBadgeCol[k] = 0xFF8B949E; break;
                }
            }
        }
        term = Nv152TpCodePure.terminal(java.util.Arrays.copyOfRange(code, 2, 2 + nLyr), tabName, lang, in.seed, Nv105T.t("r2152_done"));
        sProb = Nv105T.t("r2152_problems"); sOut = Nv105T.t("r2152_output"); sTerm = Nv105T.t("r2152_terminal");
        // r7-perf: everything below was measured / built / stringified every frame; do it once per document.
        lineNum = new String[code.length];
        for (int j = 0; j < code.length; j++) lineNum[j] = Integer.toString(j + 1);
        pUi.setTextSize(0.62f * F);
        tabW = pUi.measureText(tabName);
        badgeW = new float[nLyr]; popW = new float[nLyr]; squig = new Path[nLyr];
        for (int k = 0; k < nLyr; k++) {
            if (lBadge[k] != null) { pUiB.setTextSize(0.5f * F); badgeW[k] = pUiB.measureText(lBadge[k]); }
            if (lPopItems[k] != null) {
                pUi.setTextSize(0.58f * F);
                float mw = 0;
                for (String it : lPopItems[k]) mw = Math.max(mw, pUi.measureText(it));
                popW[k] = mw;
            }
            if (lWarn[k] && lWarnRange[k] != null) {
                int j = 2 + k;
                float xa = x0(F) + ind(j, F) + adv[j][lWarnRange[k][0]], xb = x0(F) + ind(j, F) + adv[j][lWarnRange[k][1]];
                float y = base(j, F) + 0.28f * F, step = 0.16f * F, amp = 0.07f * F;
                Path pa = new Path();
                pa.moveTo(xa, y);
                int seg = 0;
                for (float xx = xa + step; xx <= xb + 0.001f; xx += step) pa.lineTo(xx, y + ((seg++ & 1) == 0 ? amp : -amp));
                squig[k] = pa;
            }
        }
        spark = null; sparkCol = null; termS = -1f;
        clearStrips(); stripF = F;
    }

    /** Per-line code edited by the user (C27 "editable per line"): {@link Nv152Tpl.In#code} (null / empty entry = automatic). */
    static String[] overrides(Nv152Tpl.In in) { return in == null ? null : in.code; }

    /** Automatic code for one lyric line (for the editor to pre-fill the per-line edit box). */
    public static String autoCode(String lyric, int lang) { return Nv152TpCodePure.convert(lyric, lang == 1 ? 1 : 0).code; }

    static float x0(float F) { return 3.4f * F; }
    private float ind(int j, float F) { return j >= 2 && j < code.length - 1 ? indW : 0f; }
    private float base(int j, float F) { return j * LH * F; }

    /** Cursor at time t → csLine, csTyped (fractional chars), csX / csY (world). */
    private void cursorAt(long t, float F) {
        int line;
        float typed;
        int closing = code.length - 1;
        if (t >= endAt) {
            line = closing;
            typed = t >= endAt + 250 ? 1f : 0f;
        } else {
            int li = lineAt(lS, t);
            if (li < 0) { line = 1; typed = code[1].code.length(); }
            else {
                line = 2 + li;
                typed = Nv152TpCodePure.typed(code[line], lS[li], lE[li], lWs[li], lWe[li], lGiven[li], t);
            }
        }
        csLine = line;
        csTyped = typed;
        float[] a = adv[line];
        int i0 = Math.min(a.length - 1, (int) Math.floor(typed));
        int i1 = Math.min(a.length - 1, i0 + 1);
        float fr = typed - (float) Math.floor(typed);
        csX = x0(F) + ind(line, F) + a[i0] + (a[i1] - a[i0]) * fr;
        csY = base(line, F);
    }

    // ------------------------------------------------------------------ frame
    private void draw0(Canvas c, Nv152Tpl.In in) {
        final int W = in.W > 0 ? in.W : c.getWidth(), H = in.H > 0 ? in.H : c.getHeight();
        final float s = in.scale > 0 ? in.scale : W / 1080f;
        final long t = Math.max(0, in.t);
        final float F = FONT * s * in.lyrSize;   // r8-tmpl: lyric size scales the code font
        // r8-tmpl: picked lyric font replaces the mono code font; colour overrides syntax colours
        android.graphics.Typeface ctf = Nv159Tmpl.lyrTypeface(in, Nv159Tmpl.TF_MONO_BOLD);
        pCode.setTypeface(ctf); pRefl.setTypeface(ctf);
        if (lyrColNow != in.lyrCol) { lyrColNow = in.lyrCol; clearStrips(); }   // r8-tmpl: baked strips carry colours
        glowK = in.glow > 0f ? Math.min(1f, in.glow) : 0f;
        shatterK = in.shatter > 0f ? Math.min(1f, in.shatter) : 0f;
        seedNow = in.seed;
        prepare(in, F);
        ensureScreen(W, H, F);

        // background
        pFill.setShader(shBg);
        pFill.setAlpha(255);
        c.drawRect(0, 0, W, H, pFill);
        pFill.setShader(null);

        // 270b camera (Nova's 2nd reference): never one fixed angle — it pans with the typing cursor,
        // pushes in as the active line is typed, eases back at the next line, and the perspective tilt
        // leans with how far the cursor leads the smoothed camera. Weighted samples over ~420 ms keep
        // every move smooth (also across line changes); sFrac = smoothed typing progress of the line.
        float sx = 0, sy = 0, sw = 0, sFrac = 0;
        for (int k = 0; k < 8; k++) {
            cursorAt(t - k * 60L, F);
            float w = 8 - k;
            sx += csX * w; sy += csY * w; sw += w;
            int ll = code[csLine].code.length();
            sFrac += w * (ll > 0 ? clamp01(csTyped / ll) : 0f);
        }
        sFrac /= sw;
        cursorAt(t, F); // real state for drawing
        float camX = sx / sw, camY = sy / sw - 0.35f * F;
        float ax = (0.50f + 0.12f * sFrac) * W, ay = (AY + in.lyrY) * H;   // anchor drifts right as the line types
        float Z = ZOOM * (0.92f + 0.30f * easeInOut(sFrac)) * (1f + 0.04f * (float) Math.sin(t / 2600.0));
        float minCam = x0(F) + ind(csLine, F) + (ax - LEFT_MIN * W) / Z;
        if (camX < minCam) camX = minCam;
        boolean tilt = in.fx(Nv152Tpl.FX_TILT);
        float rx = 0, ry = 0, rz = 0;
        if (tilt) {
            float vx = Math.max(-3f, Math.min(3f, (csX - camX) / F));   // cursor lead = pan velocity feel
            float vy = Math.max(-2f, Math.min(2f, (csY - camY) / F));
            rx = 15f + 3f * (float) Math.sin(t / 3700.0) + 1.6f * vy;
            ry = -13f + 2.4f * vx + 2.5f * (float) Math.sin(t / 5300.0 + 1.0);
            rz = -3f + 0.8f * vx + 0.8f * (float) Math.sin(t / 4100.0 + 2.0);
        }
        // ending zoom-out
        float zp = easeInOut((t - endAt - 250) / (in.dur > 0 ? Math.min(1600f, Math.max(600f, in.dur - endAt - 400f)) : 1600f));   // 270: zoom-out completes before the end
        if (zp > 0f) {
            float top = -3.2f * LH * F, bottom = base(code.length - 1, F) + LH * F;
            float fh = bottom - top;
            float zEnd = Math.min(Z, Math.min(0.9f * W / Math.max(1f, fileW), 0.56f * H / Math.max(1f, fh)));
            Z = lerp(Z, zEnd, zp);
            camX = lerp(camX, fileW / 2f, zp);
            camY = lerp(camY, (top + bottom) / 2f, zp);
            ax = lerp(ax, 0.5f * W, zp);
            ay = lerp(ay, 0.36f * H, zp);
            rx *= 1f - zp; ry *= 1f - zp; rz *= 1f - zp;
        }
        cam.save();
        cam.setLocation(0, 0, -14f * Math.max(0.5f, s) * 1.6f);
        cam.rotateX(rx);
        cam.rotateY(ry);
        cam.rotateZ(rz);
        cam.getMatrix(m3);
        cam.restore();
        m.reset();
        m.postTranslate(-camX, -camY);
        m.postScale(Z, Z);
        m.postConcat(m3);
        m.postTranslate(ax, ay);

        int save = c.save();
        c.concat(m);
        drawWorld(c, in, W, H, F, s, t, Z, zp, camX, ax, ay);   // r7-perf
        c.restoreToCount(save);

        // vignette
        pFill.setShader(shVig);
        c.drawRect(0, 0, W, H, pFill);
        pFill.setShader(null);

        drawTerminal(c, W, H, s, t);   // 270: terminal output at EVERY animation end (preview + export), no toggle
    }

    private void ensureScreen(int W, int H, float F) {
        if (W != sW || H != sH || shBg == null) {
            sW = W; sH = H;
            shBg = new RadialGradient(W * 0.5f, H * 0.48f, Math.max(W, H) * 0.7f, new int[]{0xFF0D1117, 0xFF080B10, 0xFF04060A},   // 270: darker VS Code-like editor
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            shVig = new RadialGradient(W * 0.5f, H * 0.5f, Math.max(W, H) * 0.62f, new int[]{0x00000000, 0x00000000, 0xC8000000},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        }
        if (F != curGlowW || shCurGlow == null) {
            curGlowW = F;
            shCurGlow = new LinearGradient(-2.2f * F, 0, 0, 0, new int[]{0x00FFFFFF, 0x26FFFFFF}, null, Shader.TileMode.CLAMP);
        }
    }

    private void drawWorld(Canvas c, Nv152Tpl.In in, int W, int H, float F, float s, long t, float Z, float zp, float camX, float ax, float ay) {   // r7-perf
        int cur = csLine;
        float lh = LH * F, X0 = x0(F);
        // r7-perf: visible range from the camera anchor (+3 lines tilt margin). Before: H/(Z*lh)+3 lines
        // above the cursor (17 lines at 1080x1920, ~5 of them off-screen with full shadow text each).
        int j0 = Math.max(0, cur - Nv158PerfPure.linesAbove(ay, Z, lh, 3));
        int j1 = Math.min(code.length - 1, cur + Nv158PerfPure.linesBelow(ay, H, Z, lh, 3));
        if (zp > 0f) { j0 = 0; j1 = code.length - 1; }
        // visible world-x window (+35% of frame width each side for tilt/perspective): runs outside are skipped
        float mx = 0.35f * W / Z;
        visX0 = camX - ax / Z - mx;
        visX1 = camX + (W - ax) / Z + mx;
        float bigL = visX0 - 2f * F, bigR = visX1 + 2f * F;   // band/tab rects only as wide as can be seen

        // tab bar + breadcrumb (world, above line 0)
        float tabTop = -3.2f * lh, tabH = 1.25f * F;
        if (j0 <= 3) {
            pFill.setColor(0xFF161B22);
            c.drawRect(bigL, tabTop, bigR, tabTop + tabH, pFill);   // r7-perf
            pUi.setTextSize(0.62f * F);
            float tw = tabW;   // r7-perf: measured once in prepare
            pFill.setColor(0xFF0D1117);
            c.drawRect(X0 - 1.6f * F, tabTop, X0 + tw + 1.4f * F, tabTop + tabH, pFill);
            pFill.setColor(0xFFF78166);
            c.drawRect(X0 - 1.6f * F, tabTop, X0 + tw + 1.4f * F, tabTop + 0.07f * F, pFill);
            // file icon: small "TS"/"JS" square
            pFill.setColor(in.lang == 1 ? 0xFFE8D44D : 0xFF3178C6);
            rr.set(X0 - 1.25f * F, tabTop + 0.38f * F, X0 - 0.75f * F, tabTop + 0.88f * F);
            c.drawRoundRect(rr, 0.08f * F, 0.08f * F, pFill);
            pUiB.setTextSize(0.34f * F);   // 270: JS / TS letters inside the tab file icon, like the reference
            pUiB.setColor(in.lang == 1 ? 0xFF1A1A1A : 0xFFFFFFFF);
            pUiB.setTextAlign(Paint.Align.CENTER);
            c.drawText(in.lang == 1 ? "JS" : "TS", X0 - 1.0f * F, tabTop + 0.76f * F, pUiB);
            pUiB.setTextAlign(Paint.Align.LEFT);
            pUi.setColor(0xFFE6EDF3);
            c.drawText(tabName, X0 - 0.45f * F, tabTop + 0.82f * F, pUi);
            pUi.setColor(0xFF8B949E);
            c.drawText("\u00D7", X0 + tw + 0.45f * F, tabTop + 0.82f * F, pUi);
            pUi.setTextSize(0.55f * F);
            pUi.setColor(0xFF6E7681);
            c.drawText(crumb, X0 - 1.25f * F, tabTop + tabH + 0.95f * F, pUi);
        }

        // current line band
        float bc = base(cur, F);
        pFill.setColor(0x10FFFFFF);
        c.drawRect(bigL, bc - 1.0f * F, bigR, bc + 0.48f * F, pFill);   // r7-perf
        pStroke.setColor(0x1CFFFFFF);
        pStroke.setStrokeWidth(Math.max(1f, 0.04f * F));
        c.drawLine(bigL, bc - 1.0f * F, bigR, bc - 1.0f * F, pStroke);   // r7-perf
        c.drawLine(bigL, bc + 0.48f * F, bigR, bc + 0.48f * F, pStroke);   // r7-perf

        pNum.setTextSize(0.6f * F);
        pCode.setTextSize(F);
        pRefl.setTextSize(F);
        for (int j = j0; j <= j1; j++) {
            int n = visibleChars(j, cur, t);
            if (!in.lyrOn && j >= 2 && j < 2 + nLyr) n = 0;   // r8-tmpl: lyrics off = empty editor lines
            float b = base(j, F);
            int d = Math.abs(j - cur);
            float a = Math.max(0.26f, 1f - 0.2f * d);
            a = lerp(a, 0.95f, zp);
            if (j > cur && !(zp > 0f)) continue;
            // line number
            pNum.setColor(j == cur ? 0xFF8B949E : 0xFF3D4450);
            pNum.setAlpha(Math.round(255 * Math.min(1f, a + 0.2f)));
            if (j <= cur || zp > 0f) c.drawText(lineNum[j], X0 - 1.0f * F, b, pNum);   // r7-perf
            if (n <= 0) continue;
            // 270b focus: active line sharp, other lines blur with distance (depth of field, like the
            // reference); blur fades out during the ending zoom-out so the whole file is readable.
            float blur = j == cur ? 0f : Math.min(0.16f, 0.055f * d) * F * (1f - zp);
            // r7-perf: a fully typed line never changes (only its alpha does) -> cached strip blit (sharp only).
            if (!(blur < 0.01f * F && n >= code[j].code.length() && (j < cur || zp > 0f) && drawStrip(c, j, X0, b, a, F)))
                drawCodeLine(c, j, n, X0 + ind(j, F), b, a, F, blur < 0.01f * F, blur);
            if (j == cur) {
                // 270b reflection under the active line: mirrored, slightly blurred, fading downwards
                int sv = c.save();
                float mirror = b + 0.34f * F;
                c.clipRect(bigL, mirror, bigR, mirror + 1.15f * F);
                c.translate(0, 2f * mirror);
                c.scale(1f, -1f);
                drawCodeLine(c, j, n, X0 + ind(j, F), b, 0.24f, F, false, 0.05f * F);
                c.restoreToCount(sv);
                if (shRefl == null || reflY != mirror || reflF != F) {
                    reflY = mirror; reflF = F;
                    shRefl = new LinearGradient(0, mirror, 0, mirror + 1.15f * F,
                            new int[]{0x00080B10, 0xE6080B10}, null, Shader.TileMode.CLAMP);
                }
                pFill.setShader(shRefl);
                c.drawRect(bigL, mirror, bigR, mirror + 1.15f * F, pFill);
                pFill.setShader(null);
            }
            if (j >= 2 && j < 2 + nLyr) drawExtras(c, j - 2, j, n, X0 + ind(j, F), b, F, t, a);
        }

        if (shatterK > 0f) drawSparks(c, F, t);

        // cursor
        boolean typing = false;
        int li = cur - 2;
        if (li >= 0 && li < nLyr) typing = t >= lS[li] && t <= lDone[li] + 80;
        float blink = typing ? 1f : (((t / 530) & 1) == 0 ? 1f : 0.25f);
        int curN = visibleChars(cur, cur, t);   // r7-perf: was computed 3x per frame
        float cx = x0(F) + ind(cur, F) + adv[cur][Math.min(adv[cur].length - 1, curN)];
        int ccol = cursorColour(cur, curN);
        int sv = c.save();
        c.translate(cx, 0);
        pFill.setShader(shCurGlow);
        pFill.setAlpha(Math.round(255 * blink));
        c.drawRect(-2.2f * F, bc - 0.95f * F, 0, bc + 0.42f * F, pFill);
        pFill.setShader(null);
        c.restoreToCount(sv);
        for (int g = 3; g >= 0; g--) {
            float gw = 0.06f * F + g * 0.09f * F;
            pFill.setColor(ccol);
            pFill.setAlpha(Math.round((g == 0 ? 255 : 40 - g * 8) * blink));
            rr.set(cx + 0.02f * F - gw / 2f, bc - 0.9f * F - g * 0.04f * F, cx + 0.02f * F + gw / 2f + 0.06f * F, bc + 0.25f * F + g * 0.04f * F);
            c.drawRoundRect(rr, gw / 2f, gw / 2f, pFill);
        }
    }

    /**
     * Editor effect "Pecah" (shatter) for Kode: when a lyric line is fully typed, sparks in the line's syntax colours burst from
     * its characters and fall away over SPARK_MS (the code itself stays — it is an editor). Deterministic from seed + line.
     */
    private void drawSparks(Canvas c, float F, long t) {
        if (lDone == null) return;
        int n = 10 + Math.round(34 * shatterK);
        if (spark == null) {   // r7-perf: rnd params per line/spark once (was 4 rnd + colour per spark per frame)
            spark = new float[nLyr][44 * 4];
            sparkCol = new int[nLyr][44];
            for (int li = 0; li < nLyr; li++) {
                int j = 2 + li;
                if (j >= code.length - 1) continue;
                int len = code[j].code.length();
                if (len == 0) continue;
                for (int k = 0; k < 44; k++) {
                    long key = li * 977L + k * 31L + 17;
                    int ci = Math.min(len - 1, (int) (rnd(seedNow, key) * len));
                    spark[li][k * 4] = ci;
                    spark[li][k * 4 + 1] = (float) (rnd(seedNow, key + 1) * Math.PI * 2);
                    spark[li][k * 4 + 2] = 0.8f + 2.4f * rnd(seedNow, key + 2);
                    spark[li][k * 4 + 3] = 0.05f + 0.09f * rnd(seedNow, key + 3);
                    byte ty = ci < code[j].type.length ? code[j].type[ci] : 0;
                    sparkCol[li][k] = color(ty);
                }
            }
        }
        pFill.setShader(null);
        for (int li = 0; li < nLyr && li < lDone.length; li++) {
            long age = t - lDone[li];
            if (age < 0 || age > SPARK_MS) continue;
            int j = 2 + li;
            if (j >= code.length - 1) continue;
            String str = code[j].code;
            int len = str.length();
            if (len == 0) continue;
            float u = age / (float) SPARK_MS;
            float x0 = x0(F) + ind(j, F), b = base(j, F);
            float[] spk = spark[li];
            for (int k = 0; k < n; k++) {
                int ci = (int) spk[k * 4];
                float sx = x0 + adv[j][Math.min(adv[j].length - 1, ci)], sy = b - 0.35f * F;
                float ang = spk[k * 4 + 1];
                float sp = spk[k * 4 + 2] * F;      // px per SPARK_MS
                float px = sx + (float) Math.cos(ang) * sp * u;
                float py = sy + (float) Math.sin(ang) * sp * u + 1.6f * F * u * u;   // gravity
                float r = spk[k * 4 + 3] * F * (1f - 0.6f * u);
                pFill.setColor(sparkCol[li][k]);
                pFill.setAlpha(Math.round(255 * (1f - u) * (0.55f + 0.45f * shatterK)));
                c.drawCircle(px, py, r, pFill);
            }
        }
        pFill.setAlpha(255);
    }

    /** Chars of code line j visible at t (cur = cursor line). */
    private int visibleChars(int j, int cur, long t) {
        String s = code[j].code;
        int len = s.length();
        if (j < 2) return len;
        if (j == code.length - 1) return t >= endAt + 250 ? 1 : 0;
        if (j < cur) return len;
        if (j > cur) return 0;
        int n = (int) Math.floor(csTyped);
        if (n > len) n = len;
        if (n > 0 && n < len && Character.isHighSurrogate(s.charAt(n - 1))) n--;
        return Math.max(0, n);
    }

    private int cursorColour(int j, int n) {
        byte[] ty = code[j].type;
        if (n > 0 && n - 1 < ty.length) {
            byte b = ty[n - 1];
            int k = b & 0x0F;
            if (k != Nv152TpCodePure.T_PLAIN && k != Nv152TpCodePure.T_PUNCT) return color(b);
        }
        return 0xFFFF5C8A;
    }

    private void drawCodeLine(Canvas c, int j, int n, float x, float b, float a, float F, boolean glow, float blur) {   // 270b
        String s = code[j].code;
        byte[] ty = code[j].type;
        float[] ad = adv[j];
        Paint p = glow ? pCode : pRefl;
        p.setMaskFilter(blur > 0.01f * F ? blurFilter(blur, F) : null);   // 270b focus blur
        int i = 0;
        while (i < n) {
            int k = i + 1;
            while (k < n && ty[k] == ty[i]) k++;
            if (k < n && Character.isLowSurrogate(s.charAt(k))) k++;
            if (k > n) k = n;
            int col = lyrColNow != 0 ? lyrColNow : color(ty[i]);   // r8-tmpl
            // r7-perf: skip runs outside the visible world-x window (long lines pan: most runs are off-screen)
            if ((s.charAt(i) != ' ' || k - i > 1) && Nv158PerfPure.runVisible(x + ad[i], x + ad[k], visX0, visX1)) {
                p.setColor(col);
                p.setAlpha(Math.round(255 * a));
                if (glow) p.setShadowLayer(0.32f * F * (1f + 2.2f * glowK), 0, 0, withAlpha(col, Math.min(1f, (0.55f + 0.40f * glowK) * a)));
                c.drawText(s, i, k, x + ad[i], b, p);
            }
            i = k;
        }
        if (glow) p.clearShadowLayer();
        p.setMaskFilter(null);
    }

    /** 270b: cached BlurMaskFilter buckets (radius relative to F), rebuilt when the font size changes. */
    private BlurMaskFilter blurFilter(float blur, float F) {
        if (F != blurFF) {
            blurFF = F;
            float[] rel = {0.05f, 0.09f, 0.13f, 0.17f};
            for (int i = 0; i < rel.length; i++)
                blurF[i] = new BlurMaskFilter(Math.max(1f, rel[i] * F), BlurMaskFilter.Blur.NORMAL);
        }
        float r = blur / F;
        return blurF[r <= 0.07f ? 0 : r <= 0.11f ? 1 : r <= 0.15f ? 2 : 3];
    }

    // r7-perf: strip cache. Bake = the exact drawCodeLine output at alpha 1 (text alpha a and shadow
    // alpha (0.55+0.40*glow)*a in the old path both scale linearly with the blit alpha, so one bake
    // serves every distance alpha). Baked at 2x world resolution because the camera zooms 2.2x;
    // completed lines may look a hair softer than direct text (listed in NOTES-158-perf).
    private void clearStrips() {
        for (int i = 0; i < STRIP_CAP; i++) {
            if (strips[i] != null) { try { strips[i].recycle(); } catch (Throwable ignored) {} strips[i] = null; }
            stripLine[i] = -1;
        }
        stripBytes = 0;
    }

    private boolean drawStrip(Canvas c, int j, float X0, float b, float a, float F) {
        try {
            if (F != stripF) { clearStrips(); stripF = F; }
            int slot = Nv158PerfPure.cacheSlot(j, STRIP_CAP);
            int gk = Nv158PerfPure.glowKey(glowK);
            float pad = (float) Math.ceil(0.40f * F * (1f + 2.2f * glowK)) + 2f;
            float wWorld = ind(j, F) + adv[j][adv[j].length - 1] + 2f * pad;
            float hWorld = 1.42f * F + 2f * pad;
            if (wWorld > 2600f || wWorld <= 0f) return false;
            if (strips[slot] == null || stripLine[slot] != j || stripGlow[slot] != gk) {
                int bw = Math.max(1, (int) Math.ceil(wWorld * 2f)), bh = Math.max(1, (int) Math.ceil(hWorld * 2f));
                long bytes = (long) bw * bh * 4L;
                if (strips[slot] == null && stripBytes + bytes > 24L * 1024 * 1024) return false;   // memory cap: direct draw
                Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                Canvas bc = new Canvas(bmp);
                bc.scale(2f, 2f);
                float sv0 = visX0, sv1 = visX1;
                visX0 = -1e9f; visX1 = 1e9f;
                pCode.setTextSize(F);
                drawCodeLine(bc, j, code[j].code.length(), pad + ind(j, F), pad + 0.98f * F, 1f, F, true, 0f);
                visX0 = sv0; visX1 = sv1;
                if (strips[slot] != null) {
                    stripBytes -= (long) strips[slot].getWidth() * strips[slot].getHeight() * 4L;
                    try { strips[slot].recycle(); } catch (Throwable ignored) {}
                }
                strips[slot] = bmp; stripLine[slot] = j; stripGlow[slot] = gk; stripBytes += bytes;
                pCode.setTextSize(F);
            }
            Bitmap bmp = strips[slot];
            pStrip.setAlpha(Math.round(255 * a));
            rr.set(X0 - pad, b - pad - 0.98f * F, X0 - pad + bmp.getWidth() / 2f, b - pad - 0.98f * F + bmp.getHeight() / 2f);
            c.drawBitmap(bmp, null, rr, pStrip);
            return true;
        } catch (Throwable e) {
            return false;   // fall back to direct text
        }
    }

    /** Popup, warning squiggle and status badge for lyric line li (code line j, n chars visible). */
    private void drawExtras(Canvas c, int li, int j, int n, float x, float b, float F, long t, float a) {
        Nv152TpCodePure.Line L = code[j];
        int len = L.code.length();
        float[] ad = adv[j];
        // autocomplete popup
        if (lPop[li] && lPopItems[li] != null) {
            long p0 = lPopAt[li], p1 = p0 + 750;
            if (t >= p0 && t <= p1 + 150) {
                float pa = clamp01((t - p0) / 120f) * (1f - clamp01((t - p1) / 150f));
                if (pa > 0.01f) {
                    float px = x + ad[Math.min(n, len)] - 0.3f * F, py = b + 0.55f * F;
                    pUi.setTextSize(0.58f * F);
                    float bw = popW[li] + 2.4f * F, rh = 0.95f * F, bh = rh * 3 + 0.2f * F;   // r7-perf: popW measured in prepare
                    pFill.setColor(0xFF161B26);
                    pFill.setAlpha(Math.round(245 * pa));
                    rr.set(px, py, px + bw, py + bh);
                    c.drawRoundRect(rr, 0.15f * F, 0.15f * F, pFill);
                    pStroke.setColor(0xFF30363D);
                    pStroke.setAlpha(Math.round(255 * pa));
                    c.drawRoundRect(rr, 0.15f * F, 0.15f * F, pStroke);
                    for (int q = 0; q < 3; q++) {
                        float ry = py + 0.1f * F + q * rh;
                        if (q == 0) {
                            pFill.setColor(0xFF1F4E79);
                            pFill.setAlpha(Math.round(255 * pa));
                            c.drawRect(px + 0.06f * F, ry, px + bw - 0.06f * F, ry + rh, pFill);
                        }
                        pFill.setColor(q == 0 ? 0xFFB180F0 : (q == 1 ? 0xFF4FC3F7 : 0xFFE5C07B));
                        pFill.setAlpha(Math.round(255 * pa));
                        rr.set(px + 0.35f * F, ry + 0.27f * F, px + 0.77f * F, ry + 0.69f * F);
                        c.drawRoundRect(rr, 0.07f * F, 0.07f * F, pFill);
                        pUi.setColor(q == 0 ? 0xFFFFFFFF : 0xFFC9D1D9);
                        pUi.setAlpha(Math.round(255 * pa));
                        c.drawText(lPopItems[li][q], px + 1.1f * F, ry + 0.68f * F, pUi);
                    }
                }
            }
        }
        boolean full = n >= len && len > 0;
        // warning squiggle under the longest identifier, once it is typed
        if (lWarn[li] && lWarnRange[li] != null) {
            int s0 = lWarnRange[li][0], s1 = lWarnRange[li][1];
            if (n >= s1) {
                long since = t - lS[li];
                float wa = clamp01(since / 400f) * a;
                pSquig.setColor(0xFFE3B341);
                pSquig.setAlpha(Math.round(230 * wa));
                pSquig.setStrokeWidth(Math.max(1f, 0.05f * F));
                if (squig[li] != null) c.drawPath(squig[li], pSquig);   // r7-perf: path built in prepare
            }
        }
        // status badge at the end of the typed line
        if (lBadge[li] != null && full) {
            float ba = clamp01((t - lDone[li] - 250) / 200f) * a;
            if (ba > 0.01f) {
                pUiB.setTextSize(0.5f * F);
                float tw = badgeW[li];   // r7-perf
                float bx = x + ad[len] + 0.8f * F, by = b - 0.62f * F;
                rr.set(bx, by, bx + tw + 0.6f * F, by + 0.82f * F);
                pFill.setColor(lBadgeCol[li]);
                pFill.setAlpha(Math.round(0x30 * ba));
                c.drawRoundRect(rr, 0.41f * F, 0.41f * F, pFill);
                pStroke.setColor(lBadgeCol[li]);
                pStroke.setAlpha(Math.round(0x90 * ba));
                c.drawRoundRect(rr, 0.41f * F, 0.41f * F, pStroke);
                pUiB.setColor(lBadgeCol[li]);
                pUiB.setAlpha(Math.round(255 * ba));
                c.drawText(lBadge[li], bx + 0.3f * F, by + 0.6f * F, pUiB);
            }
        }
    }

    private void drawTerminal(Canvas c, int W, int H, float s, long t) {
        if (term == null) return;
        long[] sch = Nv152TpCodePure.termSchedule(endAt, cDur, term.length);   // 270: fits before dur, always
        long t0 = sch[0];
        if (t < t0) return;
        float slide = easeOut((t - t0) / (float) sch[4]);
        float ph = 0.30f * H, top = H - ph * slide;
        pFill.setColor(0xF20D1117);
        c.drawRect(0, top, W, H, pFill);
        pFill.setColor(0xFF30363D);
        c.drawRect(0, top, W, top + Math.max(1f, 2f * s), pFill);
        float tx = 0.05f * W, ty = top + 0.034f * H;
        pUiB.setTextSize(24f * s);
        if (termS != s || termTabW == null) {   // r7-perf: tab + per-char terminal widths once per scale
            termS = s;
            termTabW = new float[3];
            String[] tb = {sProb, sOut, sTerm};
            for (int i = 0; i < 3; i++) termTabW[i] = pUiB.measureText(tb[i]);
            pTerm.setTextSize(28f * s);
            termAdv = new float[term.length][];
            for (int i = 0; i < term.length; i++) {
                String ln = term[i];
                float[] wd = new float[ln.length()];
                if (ln.length() > 0) pTerm.getTextWidths(ln, wd);
                float[] a2 = new float[ln.length() + 1];
                for (int q = 0; q < ln.length(); q++) a2[q + 1] = a2[q] + wd[q];
                termAdv[i] = a2;
            }
        }
        String[] tabs = {sProb, sOut, sTerm};
        for (int i = 0; i < 3; i++) {
            pUiB.setColor(i == 2 ? 0xFFE6EDF3 : 0xFF6E7681);
            c.drawText(tabs[i], tx, ty, pUiB);
            float tw = termTabW[i];
            if (i == 2) {
                pFill.setColor(0xFF58A6FF);
                c.drawRect(tx, ty + 10f * s, tx + tw, ty + 13f * s, pFill);
            }
            tx += tw + 44f * s;
        }
        pTerm.setTextSize(28f * s);
        long lt = sch[1];   // 270
        float ly = top + 0.085f * H, lstep = 0.034f * H;
        float lastX = 0.05f * W, lastY = ly;
        for (int i = 0; i < term.length; i++) {
            String line = term[i];
            long st = lt + i * sch[2];
            if (t < st) break;
            int len = line.length();
            float rate = Math.max(len / (float) sch[3], 1f / 18f); // chars per ms (270: type time from the schedule)
            int n = Math.min(len, (int) ((t - st) * rate) + 1);
            if (n > 0 && n < len && Character.isHighSurrogate(line.charAt(n - 1))) n--;
            int col = i == 0 ? 0xFF7EE787 : (i == term.length - 1 ? 0xFF56D364 : 0xFFC9D1D9);   // 270: command + done in green
            pTerm.setColor(col);
            float y = ly + i * lstep;
            c.drawText(line, 0, n, 0.05f * W, y, pTerm);
            lastX = 0.05f * W + termAdv[i][n] + 6f * s;   // r7-perf
            lastY = y;
        }
        if (((t / 500) & 1) == 0) {
            pFill.setColor(0xFFC9D1D9);
            c.drawRect(lastX, lastY - 24f * s, lastX + 14f * s, lastY + 5f * s, pFill);
        }
    }

    public void release() {
        clearStrips();   // r7-perf
        spark = null; sparkCol = null; squig = null; termAdv = null; termTabW = null; termS = -1f;
        code = null; adv = null; cLines = null; term = null;
        shBg = shVig = shCurGlow = shRefl = null; sW = sH = -1; reflY = Float.NaN;
    }
}
