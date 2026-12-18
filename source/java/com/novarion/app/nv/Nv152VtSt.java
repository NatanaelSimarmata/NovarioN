package com.novarion.app.nv;

import android.net.Uri;
import java.util.ArrayList;
import java.util.List;


final class Nv152VtSt {

    String id = "";

    long[] fxs = {-1, -1, -1, -1, -1, -1, -1, -1};

    int prevRatio = -1;

    String text = "";
    String ttl = "", art = "";
    String file = "";
    boolean wmOn;
    String wm = "";

    boolean cdWm = true;
    String cdWmT = "";


    int vizCol = Nv158VizPure.DEF_COL;
    String vizT = "";


    int lyrOn = -1;
    int lyrFont = -1;
    int lyrCol = 0;
    int lyrSize = 100;
    int lyrY = 0;
    int vizBg = 75;
    int vizSil = 100;

    int accent = 0xFFE53935;
    int styleA = 1, styleB = 3;
    int lang = 1;
    long seed;

    List<Nv152VtMed> a = new ArrayList<Nv152VtMed>();
    List<Nv152VtMed> b = new ArrayList<Nv152VtMed>();

    List<Nv152VtMed> fgl = new ArrayList<Nv152VtMed>();


    List<Nv152VtMed> fgo = new ArrayList<Nv152VtMed>();
    int cutMode;
    int cutTol = Nv153TpCutPure.TOL_DEF;

    int bgc = Nv152TpRain.DEF_BG;

    Nv122Fx efx = new Nv122Fx();

    Nv152VtMed fg() { return fgl.isEmpty() ? null : fgl.get(0); }

    boolean on() { return Nv152VtPure.isNew(id); }

    long fx() {
        int i = Nv152VtPure.idx(id);
        if (i < 0) return 0;
        if (fxs == null || fxs.length != Nv152VtPure.IDS.length) {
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
        c.cdWm = cdWm; c.cdWmT = cdWmT;
        c.vizCol = vizCol; c.vizT = vizT;
        c.lyrOn = lyrOn; c.lyrFont = lyrFont; c.lyrCol = lyrCol; c.lyrSize = lyrSize; c.lyrY = lyrY;
        c.vizBg = vizBg; c.vizSil = vizSil;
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

