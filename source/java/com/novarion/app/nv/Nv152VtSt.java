package com.novarion.app.nv;

import android.net.Uri;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.23 (C23–C27) worker vt: built-in template state of the merged Video project, saved in the project JSON
 * as "tp" (Nv132Json, nested NovarioN object). Media are references only (Uri); bitmaps live in Nv152VtMedia.
 * Per-part data (Profil account name / avatar / caption) is kept on Nv122.Clip so it follows parts on remove / undo.
 */
final class Nv152VtSt {
    /** "" = Standar / Gaya Spotify (decided by Nv132Sin as before), else Nv152Tpl.YY / PROF / KAR / RAIN / CODE. */
    String id = "";
    /** Effect mask per new template (Nv152VtPure.IDS order); -1 = not chosen yet (renderer defaults). */
    long[] fxs = {-1, -1, -1, -1, -1, -1, -1, -1};   // r30 + koran   // r7-tmpl + CD, r7-viz + Visualizer (old projects resized in fx())
    /** Video size before a template forced its own (restored when going back to Standar / Gaya Spotify). */
    int prevRatio = -1;
    // texts
    String text = "";          // YY closing text / KAR credit override
    String ttl = "", art = ""; // RAIN header overrides (empty = song)
    String file = "";          // CODE file name (empty = auto from title)
    boolean wmOn;              // watermark (KAR / RAIN), default off
    String wm = "";
    // r7-tmpl item 16 (CD): own watermark, ON by default, empty text = "NovarioN" (Nova 10:05); separate from KAR/RAIN
    boolean cdWm = true;
    String cdWmT = "";
    // r7-viz item 20 (Visualizer): theme colour (deep purple default) + centre text (empty = "NovarioN");
    // background picture = a[0], silhouette picture = fgl[0] (same slots KAR/RAIN use, per-template meaning)
    int vizCol = Nv158VizPure.DEF_COL;
    String vizT = "";
    // r8-tmpl (Nova 12:27 + item 8): shared lyric settings for EVERY template (neutral defaults =
    // the template's own look) + Visualizer background brightness / silhouette size sliders.
    int lyrOn = -1;        // -1 unset (template default; YY off, others on), 0 off, 1 on
    int lyrFont = -1;      // -1 template font, 0..6 bundled lyric font
    int lyrCol = 0;        // 0 template colour, else ARGB
    int lyrSize = 100;     // percent 50..200
    int lyrY = 0;          // vertical offset, percent of H -30..30
    int vizBg = 75;        // background photo brightness percent (item 8: clearly visible)
    int vizSil = 100;      // silhouette size percent
    // options
    int accent = 0xFFE53935;   // KAR karaoke fill
    int styleA = 1, styleB = 3; // YY per-side colour style (B&W left, cool right as in C23)
    int lang = 1;              // CODE 0 TS, 1 JS (270: JS default, tab .js like Nova's reference; saved projects keep theirs)
    long seed;
    // media
    List<Nv152VtMed> a = new ArrayList<Nv152VtMed>();   // YY left series / KAR + RAIN background (first)
    List<Nv152VtMed> b = new ArrayList<Nv152VtMed>();   // YY right series
    /** KAR character / RAIN foreground: 0 or 1 entry (a list so undo / JSON can also clear it). */
    List<Nv152VtMed> fgl = new ArrayList<Nv152VtMed>();

    // 1.23 r2 fix build (worker tpl)
    /** Task 7 KAR "Bersihkan latar belakang": the ORIGINAL character picture while fgl holds the cleaned PNG (0/1 entry; empty = not cleaned). */
    List<Nv152VtMed> fgo = new ArrayList<Nv152VtMed>();
    int cutMode;                              // Nv153TpCut mode used for the cleaned picture (1 plain, 2 AI; 0 = none)
    int cutTol = Nv153TpCutPure.TOL_DEF;      // plain-background tolerance 0..100
    /** Task 8 RAIN: background colour (Latar = colour only). The scene picture is a[0] (old projects: their photo background). */
    int bgc = Nv152TpRain.DEF_BG;
    /** Task 9 CODE: the editor's own effects (Nv122Fx: stars, glow, shatter, clouds, sunlight, water), all off by default. */
    Nv122Fx efx = new Nv122Fx();

    Nv152VtMed fg() { return fgl.isEmpty() ? null : fgl.get(0); }

    boolean on() { return Nv152VtPure.isNew(id); }

    long fx() {
        int i = Nv152VtPure.idx(id);
        if (i < 0) return 0;
        if (fxs == null || fxs.length != Nv152VtPure.IDS.length) {   // r7-tmpl: resize keeping old choices, new templates unchosen (-1)
            long[] nf = new long[Nv152VtPure.IDS.length];
            java.util.Arrays.fill(nf, -1);
            if (fxs != null) System.arraycopy(fxs, 0, nf, 0, Math.min(fxs.length, nf.length));
            fxs = nf;
        }
        if (fxs[i] < 0) {
            long d = Nv152VtPure.fxDefault(id);
            try { Nv152Tpl.R r = Nv152Tpl.create(id); if (r != null) { d = r.defaults(); r.release(); } } catch (Throwable ignored) {}
            fxs[i] = Nv152VtPure.fxClean(id, d);
        }
        return fxs[i];
    }

    void setFx(int bit, boolean v) {
        long m = fx();
        int i = Nv152VtPure.idx(id);
        if (i < 0) return;
        fxs[i] = v ? (m | (1L << bit)) : (m & ~(1L << bit));
    }

    Nv152VtSt copy() {
        Nv152VtSt c = new Nv152VtSt();
        c.id = id; c.fxs = fxs == null ? null : fxs.clone(); c.prevRatio = prevRatio;
        c.text = text; c.ttl = ttl; c.art = art; c.file = file; c.wmOn = wmOn; c.wm = wm;
        c.cdWm = cdWm; c.cdWmT = cdWmT;   // r7-tmpl
        c.vizCol = vizCol; c.vizT = vizT;   // r7-viz
        c.lyrOn = lyrOn; c.lyrFont = lyrFont; c.lyrCol = lyrCol; c.lyrSize = lyrSize; c.lyrY = lyrY;   // r8-tmpl
        c.vizBg = vizBg; c.vizSil = vizSil;   // r8-tmpl
        c.accent = accent; c.styleA = styleA; c.styleB = styleB; c.lang = lang; c.seed = seed;
        for (Nv152VtMed m : a) c.a.add(m.copy());
        for (Nv152VtMed m : b) c.b.add(m.copy());
        for (Nv152VtMed m : fgl) c.fgl.add(m.copy());
        for (Nv152VtMed m : fgo) c.fgo.add(m.copy());
        c.cutMode = cutMode; c.cutTol = cutTol; c.bgc = bgc;
        c.efx = efx == null ? new Nv122Fx() : efx.copy();
        return c;
    }
}

