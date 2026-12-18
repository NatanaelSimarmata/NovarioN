package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.net.Uri;

/**
 * NovarioN 1.23 r5 (worker vid): one timed layer of the merged "Video" editor — a free photo / video overlay
 * (items 7+10) or an own text layer (item 8). One shared list = one z-order (index 0 = back-most).
 * Saved in the project JSON under "vl156" (optional key: old projects have none, older code paths ignore it).
 */
final class Nv156VidLay {
    static final int K_PHOTO = 0, K_VIDEO = 1, K_TEXT = 2;
    static final int AUTO_NONE = 0, AUTO_TITLE = 1, AUTO_ARTIST = 2, AUTO_NOW = 3;

    int id;
    int kind = K_PHOTO;
    // media (photo / video)
    Uri u; Bitmap bmp; int iw = 1, ih = 1;   // bmp: photo or video thumbnail (not saved)
    boolean missing;                          // media could not be opened (grey placeholder)
    // timing (video ms) — see Nv156VidPure
    long t0, t1 = 5000, src, sd = -1;
    // transform: centre (0..1 of W / H), s = photo/video width as a fraction of min(W, H) | text scale, degrees, opacity 0..1
    float cx = 0.5f, cy = 0.5f, s = 0.6f, rot = 0f, op = 1f;
    boolean bk;                               // drawn behind the song list / lyrics (Standar / Gaya Spotify only)
    int ain = Nv156VidPure.A_NONE, aout = Nv156VidPure.A_NONE;
    // video sound (mixed into preview + export when not muted)
    boolean mute = true; int vol = 100;
    // photo / video look
    boolean glow, outline;
    // r31 import fidelity: continuous motion / colour grade (Nv187Pure MO_*/GR_*)
    // and cover-cell rect (frame fractions; fw<=0 = free tile as before)
    int mo, gr;
    float fx, fy, fw, fh;
    // r31 Crop (templateviral-style slot crop): zoom 1..3, focal shift -1..1
    float crz = 1f, crx, cry;
    // text
    String tx = ""; int auto = AUTO_NONE;
    int font = -1, color = 0xFFFFFFFF, align = 1;          // font -1 = sans-serif bold, 0..6 = Nv122Font; align 0 left 1 centre 2 right
    float tw = 0.86f;                                       // wrap width (fraction of W)
    boolean ol; int olc = 0xFF000000; int olw = 35;         // outline on / colour / thickness 0..100
    boolean sh = true;                                      // soft shadow
    boolean gl; int glc = 0xFFFFFFFF;                       // glow
    boolean box; int boxc = 0xFF000000; int boxa = 55;      // background box colour / opacity %

    boolean text() { return kind == K_TEXT; }
    boolean video() { return kind == K_VIDEO; }
    long len() { return t1 - t0; }

    Nv156VidPure.Tm tm() { return new Nv156VidPure.Tm(t0, t1, src, video() ? Math.max(0, sd) : -1); }
    void tm(Nv156VidPure.Tm m) { t0 = m.t0; t1 = m.t1; if (video()) src = m.src; }

    /** Photo / video size on a W x H frame (s = width as a fraction of the short side). */
    float w(int W, int H) { return s * Math.min(W, H); }
    float h(int W, int H) { return w(W, H) * ih / (float) Math.max(1, iw); }

    Nv156VidLay copy() {
        Nv156VidLay o = new Nv156VidLay();
        o.id = id; o.kind = kind; o.u = u; o.bmp = bmp; o.iw = iw; o.ih = ih; o.missing = missing;
        o.t0 = t0; o.t1 = t1; o.src = src; o.sd = sd;
        o.cx = cx; o.cy = cy; o.s = s; o.rot = rot; o.op = op; o.bk = bk; o.ain = ain; o.aout = aout;
        o.mute = mute; o.vol = vol; o.glow = glow; o.outline = outline; o.mo = mo; o.gr = gr; o.fx = fx; o.fy = fy; o.fw = fw; o.fh = fh; o.crz = crz; o.crx = crx; o.cry = cry;
        o.tx = tx; o.auto = auto; o.font = font; o.color = color; o.align = align; o.tw = tw;
        o.ol = ol; o.olc = olc; o.olw = olw; o.sh = sh; o.gl = gl; o.glc = glc; o.box = box; o.boxc = boxc; o.boxa = boxa;
        return o;
    }

    // ------------------------------------------------------------------ JSON (every field optional with a default)
    org.json.JSONObject json() throws Exception {
        org.json.JSONObject j = new org.json.JSONObject();
        j.put("id", id); j.put("k", kind);
        if (u != null) j.put("u", u.toString());
        j.put("iw", iw); j.put("ih", ih);
        j.put("t0", t0); j.put("t1", t1); j.put("src", src); j.put("sd", sd);
        j.put("cx", (double) cx); j.put("cy", (double) cy); j.put("s", (double) s); j.put("rot", (double) rot); j.put("op", (double) op);
        j.put("bk", bk); j.put("ain", ain); j.put("aout", aout);
        if (kind == K_VIDEO) { j.put("mute", mute); j.put("vol", vol); }
        if (kind != K_TEXT) { j.put("glow", glow); j.put("outline", outline);
            if (mo != 0) j.put("mo", mo); if (gr != 0) j.put("gr", gr);
            if (fw > 0) { j.put("fx", (double) fx); j.put("fy", (double) fy); j.put("fw", (double) fw); j.put("fh", (double) fh); }
            if (crz != 1f || crx != 0f || cry != 0f) { j.put("crz", (double) crz); j.put("crx", (double) crx); j.put("cry", (double) cry); } }
        else {
            j.put("tx", tx == null ? "" : tx); j.put("auto", auto); j.put("font", font); j.put("color", color); j.put("align", align); j.put("tw", (double) tw);
            j.put("ol", ol); j.put("olc", olc); j.put("olw", olw); j.put("sh", sh); j.put("gl", gl); j.put("glc", glc);
            j.put("box", box); j.put("boxc", boxc); j.put("boxa", boxa);
        }
        return j;
    }

    /** Reads o into this layer (media bitmaps untouched). Unknown / missing fields keep their defaults. */
    Nv156VidLay from(org.json.JSONObject o) {
        id = o.optInt("id", id);
        kind = Math.max(K_PHOTO, Math.min(K_TEXT, o.optInt("k", kind)));
        String us = o.optString("u", "");
        Uri nu = us.length() > 0 ? Uri.parse(us) : null;
        if (nu == null ? u != null : !nu.equals(u)) { u = nu; bmp = null; missing = false; }
        iw = Math.max(1, o.optInt("iw", iw)); ih = Math.max(1, o.optInt("ih", ih));
        t0 = Math.max(0, o.optLong("t0", t0)); t1 = o.optLong("t1", t1); src = Math.max(0, o.optLong("src", src)); sd = o.optLong("sd", sd);
        if (t1 < t0 + Nv156VidPure.MIN_LEN) t1 = t0 + Nv156VidPure.MIN_LEN;
        cx = f(o, "cx", cx); cy = f(o, "cy", cy); s = Math.max(0.02f, f(o, "s", s)); rot = f(o, "rot", rot); op = Math.max(0f, Math.min(1f, f(o, "op", op)));
        bk = o.optBoolean("bk", bk);
        ain = Math.max(0, Math.min(Nv156VidPure.N_ANIM - 1, o.optInt("ain", ain)));
        aout = Math.max(0, Math.min(Nv156VidPure.N_ANIM - 1, o.optInt("aout", aout)));
        mute = o.optBoolean("mute", mute); vol = Math.max(0, Math.min(100, o.optInt("vol", vol)));
        glow = o.optBoolean("glow", glow); outline = o.optBoolean("outline", outline);
        mo = Math.max(0, Math.min(Nv187Pure.MO_N - 1, o.optInt("mo", mo)));
        gr = Math.max(0, Math.min(Nv187Pure.GR_N - 1, o.optInt("gr", gr)));
        fx = f(o, "fx", fx); fy = f(o, "fy", fy); fw = f(o, "fw", fw); fh = f(o, "fh", fh);
        crz = Math.max(1f, Math.min(3f, f(o, "crz", crz)));
        crx = Math.max(-1f, Math.min(1f, f(o, "crx", crx)));
        cry = Math.max(-1f, Math.min(1f, f(o, "cry", cry)));
        tx = o.optString("tx", tx == null ? "" : tx); auto = o.optInt("auto", auto);
        font = o.optInt("font", font); if (font < -1 || font >= Nv122Font.N) font = -1;
        color = o.optInt("color", color); align = Math.max(0, Math.min(2, o.optInt("align", align))); tw = Math.max(0.2f, Math.min(1f, f(o, "tw", tw)));
        ol = o.optBoolean("ol", ol); olc = o.optInt("olc", olc); olw = Math.max(0, Math.min(100, o.optInt("olw", olw)));
        sh = o.optBoolean("sh", sh); gl = o.optBoolean("gl", gl); glc = o.optInt("glc", glc);
        box = o.optBoolean("box", box); boxc = o.optInt("boxc", boxc); boxa = Math.max(0, Math.min(100, o.optInt("boxa", boxa)));
        return this;
    }

    static float f(org.json.JSONObject o, String k, float d) {
        double v = o.optDouble(k, d);
        return Double.isNaN(v) || Double.isInfinite(v) ? d : (float) v;
    }
}
