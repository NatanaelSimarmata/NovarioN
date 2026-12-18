package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.util.Log;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;


final class Nv152VtRun {
    static final String TAG = "Nv152VtRun";

    interface Frames { Bitmap get(Nv152VtMedia.Item it, long localMs); }

    final Nv152VtMedia media;
    Nv152Tpl.R r; String rid;
    final Nv152Tpl.In in = new Nv152Tpl.In();
    volatile Nv152VtBeat beat;
    final Paint ph = new Paint(Paint.ANTI_ALIAS_FLAG);
    final TextPaint pt = new TextPaint(Paint.ANTI_ALIAS_FLAG);

    Nv152VtRun(Nv152VtMedia media) { this.media = media; }


    Nv152Tpl.R renderer(String id) {
        if (id == null || !id.equals(rid)) {
            release();
            rid = id;
            try { r = Nv152Tpl.create(id); } catch (Throwable e) { r = null; }
        }
        return r;
    }

    void release() {
        try { if (r != null) r.release(); } catch (Throwable ignored) {}
        r = null; rid = null;
        if (scene != null) { try { scene.recycle(); } catch (Throwable ignored) {} scene = null; sceneC = null; }
    }


    static final class Lyr { Object key; String[] lines; long[] ls, le, song; String[][] words; long[][] ws, we; String[] code;
        Object kL; long kStart, kLen, kOff, kPs, kPe; float kSp; String kCap; int kCodeV; }
    final Map<Nv122.Clip, Lyr> lyr = new IdentityHashMap<Nv122.Clip, Lyr>();

    Lyr lyrics(Nv122.Clip c, long off, long ps, long pe) {
        Nv121Lrc.Lyrics L = c.L;
        float sp = c.snd.speed();
        Lyr y = lyr.get(c);

        if (y != null && y.kL == L && y.kStart == c.start && y.kLen == c.len && y.kSp == sp && y.kOff == off
                && y.kPs == ps && y.kPe == pe && y.kCodeV == c.tpCodeV
                && (y.kCap == c.tpCap || (y.kCap != null && y.kCap.equals(c.tpCap)))) return y;
        y = new Lyr();
        y.kL = L; y.kStart = c.start; y.kLen = c.len; y.kSp = sp; y.kOff = off; y.kPs = ps; y.kPe = pe; y.kCap = c.tpCap; y.kCodeV = c.tpCodeV;
        if (L != null && !L.empty() && !L.estimated) {
            int n = L.lines.size();
            long[] t = new long[n], e = new long[n];
            for (int i = 0; i < n; i++) { Nv121Lrc.Line ln = L.lines.get(i); t[i] = ln.t; e[i] = ln.end; }
            int[] idx = Nv152VtPure.linesIn(t, e, c.start, c.len);
            List<Integer> keep = new ArrayList<Integer>();
            for (int i : idx) { String s = L.lines.get(i).text; if (s != null && s.trim().length() > 0) keep.add(i); }
            int m = keep.size();
            y.lines = new String[m]; y.ls = new long[m]; y.le = new long[m]; y.song = new long[m];
            boolean anyW = false;
            for (int q = 0; q < m; q++) if (L.lines.get(keep.get(q)).wt != null) anyW = true;
            if (anyW) { y.words = new String[m][]; y.ws = new long[m][]; y.we = new long[m][]; }
            for (int q = 0; q < m; q++) {
                int i = keep.get(q);
                Nv121Lrc.Line ln = L.lines.get(i);
                y.lines[q] = ln.text.trim(); y.song[q] = ln.t;
                String cd = c.tpCode.get(ln.t);
                if (cd != null && cd.trim().length() > 0) { if (y.code == null) y.code = new String[m]; y.code[q] = cd; }
                y.ls[q] = Math.max(ps, Nv152VtPure.toVideo(ln.t, c.start, sp, off));
                y.le[q] = Math.min(pe, Nv152VtPure.toVideo(Nv152VtPure.lineEnd(t, e, i), c.start, sp, off));
                if (y.le[q] <= y.ls[q]) y.le[q] = y.ls[q] + 1;
                if (anyW && ln.words != null && ln.wt != null && ln.words.length == ln.wt.length) {
                    int w = ln.words.length;
                    String[] ws = new String[w]; long[] a = new long[w], b = new long[w];
                    for (int j = 0; j < w; j++) {
                        ws[j] = ln.words[j] == null ? "" : ln.words[j].trim();
                        a[j] = Nv152VtPure.toVideo(ln.wt[j], c.start, sp, off);
                        long we = ln.we != null && j < ln.we.length && ln.we[j] > ln.wt[j] ? ln.we[j] : (j + 1 < w ? ln.wt[j + 1] : Nv152VtPure.lineEnd(t, e, i));
                        b[j] = Nv152VtPure.toVideo(we, c.start, sp, off);
                    }
                    y.words[q] = ws; y.ws[q] = a; y.we[q] = b;
                }
            }
        }
        if ((y.lines == null || y.lines.length == 0) && c.tpCap != null && c.tpCap.trim().length() > 0) {

            y.lines = new String[]{c.tpCap.trim()}; y.ls = new long[]{ps + 300}; y.le = new long[]{Math.max(ps + 301, pe - 300)};
            y.words = null; y.ws = null; y.we = null; y.song = null; y.code = null;
        }
        if (y.lines != null && y.lines.length == 0) y.lines = null;
        lyr.put(c, y);
        return y;
    }


    void draw(Canvas cv, int W, int H, long T, Nv152VtSt tp, Nv122LvR.St st, List<Nv122.Clip> clips, long total, Frames frames) {
        try {
            Nv152Tpl.R rr = renderer(tp.id);
            if (rr == null) { placeholder(cv, W, H); return; }
            fill(T, W, H, tp, clips, total, frames);

            Nv122Fx ef = tp.efx != null ? fxDraw(tp.efx) : null;
            if (ef != null && ef.is(Nv122Fx.WATER)) {

                if (scene == null || scene.getWidth() != W || scene.getHeight() != H) {
                    if (scene != null) scene.recycle();
                    scene = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                    sceneC = new Canvas(scene);
                }
                scene.eraseColor(0xFF000000);
                int s2 = sceneC.save();
                try { rr.draw(sceneC, in); } finally { sceneC.restoreToCount(s2); }
                editorFx(sceneC, W, H, T, ef, false, tp.id);
                cv.drawBitmap(scene, 0, 0, null);
                water.draw(cv, scene, W, H, ef.amt[Nv122Fx.WATER], T);
                ef.sun(cv, W, H, T);
                return;
            }
            int sc = cv.save();
            try { rr.draw(cv, in); } finally { cv.restoreToCount(sc); }
            if (ef != null) editorFx(cv, W, H, T, ef, true, tp.id);
        } catch (Throwable e) { Log.w(TAG, "draw", e); try { placeholder(cv, W, H); } catch (Throwable ignored) {} }
    }


    Bitmap scene; Canvas sceneC;

    final Nv122Fx fxd = new Nv122Fx();
    Nv122Fx fxDraw(Nv122Fx src) {
        System.arraycopy(src.on, 0, fxd.on, 0, Nv122Fx.N);
        System.arraycopy(src.amt, 0, fxd.amt, 0, Nv122Fx.N);
        boolean any = false;
        for (int k = 0; k < Nv122Fx.N; k++) any |= fxd.on[k];
        return any ? fxd : null;
    }
    final Nv122Water water = new Nv122Water();


    void editorFx(Canvas c, int W, int H, long T, Nv122Fx ef, boolean withSun, String id) {
        boolean ownFx = Nv152Tpl.CODE.equals(id) || Nv152Tpl.VIZ.equals(id);
        Nv159Tmpl.editorFx(c, W, H, T, ef, in, ownFx, withSun);
    }


    long[] fOuts, fStarts, fEnds;
    Bitmap[] fOne, fSeriesA, fSeriesB, fIntro;
    String[] fDemoLines; long[] fDemoLs, fDemoLe; String fDemoFor; long fDemoPs, fDemoPe;
    final float[] fSpec = new float[Nv158VizPure.BANDS]; final float[] fMeta = new float[3];


    String demoLines;


    void placeholderDemo(Canvas c, int W, int H, String id) {
        Nv152Tpl.R rr = renderer(id);
        if (rr == null) { placeholder(c, W, H); return; }
        Nv152Tpl.In i = in;
        long dur = 20000;
        i.W = W; i.H = H; i.dur = dur;
        i.t = Nv152Tpl.YY.equals(id) ? 2400 : Nv152Tpl.CODE.equals(id) ? 10000 : Nv152Tpl.CD.equals(id) ? 5200 : Nv152Tpl.KORAN.equals(id) ? 16000 : 3000;
        i.scale = W > H ? W / 1920f : W / 1080f;
        i.part = 0; i.parts = 1; i.partStart = 0; i.partEnd = dur; i.partStarts = new long[]{0}; i.partEnds = new long[]{dur};
        i.title = "NovarioN"; i.artist = "NovarioN";
        i.names = new String[]{"NovarioN"}; i.titles = new String[]{"NovarioN"}; i.avatars = new Bitmap[1];
        i.lines = new String[]{demoLines == null ? "" : demoLines}; i.ls = new long[]{0}; i.le = new long[]{dur};
        i.words = null; i.ws = null; i.we = null; i.code = null; i.vocal = true;
        i.beats = null; i.energy = 0.5f; i.bpm = 0; i.spec = null; i.bass = i.hit = i.level = 0f;
        i.a = null; i.b = null; i.fg = null; i.cover = null;
        i.text = ""; i.watermark = Nv152Tpl.CD.equals(id) ? "NovarioN" : ""; i.file = "";
        i.bg = Nv152Tpl.VIZ.equals(id) ? Nv158VizPure.DEF_COL : Nv152TpRain.DEF_BG; i.glow = 0f; i.shatter = 0f;
        i.lyrOn = !Nv152Tpl.YY.equals(id); i.lyrFont = -1; i.lyrCol = 0; i.lyrSize = 1f; i.lyrY = 0f;
        i.vizBg = 0.75f; i.vizSil = 1f;
        try { i.fx = rr.defaults(); } catch (Throwable e) { i.fx = Nv152VtPure.fxDefault(id); }
        int sc = c.save();
        try { rr.draw(c, i); } catch (Throwable e) { placeholder(c, W, H); } finally { c.restoreToCount(sc); }
    }

    void placeholder(Canvas c, int W, int H) {
        c.drawColor(0xFF0B0B12);
        pt.setColor(0xCCFFFFFF); pt.setTextAlign(Paint.Align.CENTER); pt.setTypeface(Typeface.DEFAULT_BOLD);
        pt.setTextSize(Math.min(W, H) * 0.045f);
        String s = Nv105T.t("vt152_na");
        android.text.StaticLayout l = new android.text.StaticLayout(s, pt, Math.max(10, (int) (W * 0.8f)), android.text.Layout.Alignment.ALIGN_NORMAL, 1f, 0f, false);
        c.save(); c.translate(W / 2f, H / 2f - l.getHeight() / 2f); l.draw(c); c.restore();
    }

    void fill(long T, int W, int H, Nv152VtSt tp, List<Nv122.Clip> clips, long total, Frames frames) {
        Nv152Tpl.In i = in;
        int n = clips.size();
        i.W = W; i.H = H; i.t = T; i.dur = total;
        i.scale = W >= H && W > H ? W / 1920f : W / 1080f;
        if (fOuts == null || fOuts.length != n) { fOuts = new long[n]; fStarts = new long[n]; fEnds = new long[n]; }
        long[] outs = fOuts;
        for (int k = 0; k < n; k++) outs[k] = clips.get(k).out();
        Nv158PerfPure.windowsInto(outs, Nv122.XF, total, fStarts, fEnds);
        int p = Math.max(0, Nv152VtPure.partAt(fStarts, T));
        i.part = p; i.parts = n;
        Nv122.Clip c = n > 0 ? clips.get(Math.min(p, n - 1)) : null;
        i.partStart = n > 0 ? fStarts[p] : 0; i.partEnd = n > 0 ? fEnds[p] : total;
        i.partStarts = fStarts; i.partEnds = fEnds;
        i.title = c == null || c.s.title == null ? "" : c.s.title;
        i.artist = c == null || c.s.artist == null ? "" : c.s.artist;
        if (Nv152Tpl.RAIN.equals(tp.id)) {
            if (tp.ttl != null && tp.ttl.trim().length() > 0) i.title = tp.ttl.trim();
            if (tp.art != null && tp.art.trim().length() > 0) i.artist = tp.art.trim();
        }

        if (i.names == null || i.names.length != n) { i.names = new String[n]; i.titles = new String[n]; i.avatars = new Bitmap[n]; }
        boolean prof = Nv152Tpl.PROF.equals(tp.id) || Nv152Tpl.CD.equals(tp.id) || Nv152Tpl.KORAN.equals(tp.id);
        for (int k = 0; k < n; k++) {
            Nv122.Clip x = clips.get(k);
            String nm = x.tpName != null && x.tpName.trim().length() > 0 ? x.tpName.trim() : (x.s.artist == null ? "" : x.s.artist);
            i.names[k] = nm;
            i.titles[k] = x.s.title == null ? "" : x.s.title;
            Bitmap av = x.cover;
            if (prof && x.tpAv != null) {
                Nv152VtMedia.Item it = media.get(x.tpAv, Nv152Tpl.CD.equals(tp.id) ? 1024 : 512);
                Bitmap b = null;
                if (it != null) b = k == p && it.video ? frames.get(it, T - fStarts[k]) : it.still;
                if (b != null) av = b;
            }
            i.avatars[k] = av;
        }

        if (c != null) {
            Lyr y = lyrics(c, Nv152VtPure.offset(outs, Nv122.XF, p), i.partStart, i.partEnd);
            i.lines = y.lines; i.ls = y.ls; i.le = y.le; i.words = y.words; i.ws = y.ws; i.we = y.we; i.code = y.code;
        } else { i.lines = null; i.ls = null; i.le = null; i.words = null; i.ws = null; i.we = null; i.code = null; }
        if (i.lines == null && demoLines != null) {
            if (fDemoLines == null || !demoLines.equals(fDemoFor) || fDemoPs != i.partStart || fDemoPe != i.partEnd) {
                fDemoFor = demoLines; fDemoPs = i.partStart; fDemoPe = i.partEnd;
                fDemoLines = new String[]{demoLines}; fDemoLs = new long[]{i.partStart}; fDemoLe = new long[]{Math.max(i.partStart + 1, i.partEnd)};
            }
            i.lines = fDemoLines; i.ls = fDemoLs; i.le = fDemoLe;
            i.words = null; i.ws = null; i.we = null; i.code = null;
        }
        i.vocal = i.lines != null && Nv152VtPure.active(i.ls, i.le, T) >= 0;

        Nv152VtBeat bt = beat;
        if (bt != null && bt.ps != null && bt.ps.length == n) { i.beats = bt.beats; i.energy = bt.energyAt(T); i.bpm = bt.bpmAt(T); }
        else { i.beats = null; i.energy = 0; i.bpm = 0; }

        if (Nv152Tpl.VIZ.equals(tp.id) && bt != null && bt.specAt(T, fSpec, fMeta)) {
            i.spec = fSpec; i.bass = fMeta[0]; i.hit = fMeta[1]; i.level = fMeta[2];
        } else { i.spec = null; i.bass = i.hit = i.level = 0f; }

        i.cover = c == null ? null : c.cover;
        i.fg = null; i.a = null; i.b = null;
        String id = tp.id;
        if (Nv152Tpl.YY.equals(id)) {
            long[] cuts = Nv152TpYy.cutsFor(i.beats, total);
            int k = Nv152VtPure.cutIndex(cuts, T);
            long local = T - Nv152VtPure.cutStart(cuts, k, 0);
            i.a = series(tp.a, k, 0, local, frames, tp.seed);
            i.b = series(tp.b, k, 1, local, frames, tp.seed);
        } else if (Nv152Tpl.CD.equals(id)) {

            if (!tp.a.isEmpty()) {
                if (fIntro == null || fIntro.length != tp.a.size()) fIntro = new Bitmap[tp.a.size()];
                for (int k = 0; k < tp.a.size(); k++) { Nv152VtMedia.Item it = media.get(tp.a.get(k), 1080); fIntro[k] = it == null ? null : it.still; }
                i.a = fIntro;
            }
        } else if (Nv152Tpl.KAR.equals(id) || Nv152Tpl.RAIN.equals(id)) {


            if (!tp.a.isEmpty()) {
                Nv152VtMedia.Item it = media.get(tp.a.get(0), 1920);
                Bitmap b = it == null ? null : it.video ? frames.get(it, T) : it.still;
                if (b != null) { if (fOne == null) fOne = new Bitmap[1]; fOne[0] = b; i.a = fOne; }
            }

            if (Nv152Tpl.KAR.equals(id) && tp.fg() != null) { Nv152VtMedia.Item it = media.get(tp.fg(), 1600); if (it != null) i.fg = it.still; }
        } else if (Nv152Tpl.KORAN.equals(id)) {

            if (!tp.a.isEmpty()) {
                if (fIntro == null || fIntro.length != tp.a.size()) fIntro = new Bitmap[tp.a.size()];
                for (int k = 0; k < tp.a.size(); k++) {
                    Nv152VtMedia.Item it = media.get(tp.a.get(k), 1080);
                    fIntro[k] = it == null ? null : it.video ? frames.get(it, T) : it.still;
                }
                i.a = fIntro;
            }
            if (tp.fg() != null) { Nv152VtMedia.Item it = media.get(tp.fg(), 1600); if (it != null) i.fg = it.video ? frames.get(it, T) : it.still; }
        } else if (Nv152Tpl.VIZ.equals(id)) {

            if (!tp.a.isEmpty()) {
                Nv152VtMedia.Item it = media.get(tp.a.get(0), 1920);
                if (it != null && it.still != null) { if (fOne == null) fOne = new Bitmap[1]; fOne[0] = it.still; i.a = fOne; }
            }
            if (tp.fg() != null) { Nv152VtMedia.Item it = media.get(tp.fg(), 1600); if (it != null) i.fg = it.still; }
        }
        i.bg = Nv152Tpl.VIZ.equals(id) ? (tp.vizCol | 0xFF000000) : (tp.bgc | 0xFF000000);
        boolean code = Nv152Tpl.CODE.equals(id) && tp.efx != null;
        boolean viz = Nv152Tpl.VIZ.equals(id) && tp.efx != null;
        i.glow = code || viz ? tp.efx.a(Nv122Fx.GLOW) : 0f;
        i.shatter = code ? tp.efx.a(Nv122Fx.SHATTER) : 0f;

        boolean vizFx = !viz && !Nv152Tpl.VIZ.equals(id) ? true : (tp.fx() & (1L << Nv152Tpl.FX_VIZ_LYR)) != 0;
        i.lyrOn = Nv159TmplPure.lyricOn(id, tp.lyrOn, vizFx);
        i.lyrFont = Nv159TmplPure.normFont(tp.lyrFont);
        i.lyrCol = Nv159TmplPure.normCol(tp.lyrCol);
        i.lyrSize = Nv159TmplPure.sizeScale(tp.lyrSize);
        i.lyrY = Nv159TmplPure.yFrac(tp.lyrY);
        i.vizBg = Nv159TmplPure.normVizBg(tp.vizBg) / 100f;
        i.vizSil = Nv159TmplPure.normVizSil(tp.vizSil) / 100f;
        i.text = Nv152Tpl.VIZ.equals(id) ? (tp.vizT == null ? "" : tp.vizT) : (tp.text == null ? "" : tp.text);

        i.watermark = Nv152Tpl.CD.equals(id) ? (tp.cdWm ? Nv158CdPure.watermark(tp.cdWmT) : "")
                : tp.wmOn ? (tp.wm != null && tp.wm.trim().length() > 0 ? tp.wm.trim() : "NovarioN") : "";
        i.file = tp.file == null ? "" : tp.file.trim();
        i.accent = tp.accent | 0xFF000000;
        i.styleA = tp.styleA; i.styleB = tp.styleB;
        i.lang = tp.lang;
        i.seed = tp.seed;
        i.fx = tp.fx();
    }


    Bitmap[] series(List<Nv152VtMed> l, int cut, int side, long local, Frames frames, long seed) {
        int n = l.size();
        if (n == 0) return null;
        Bitmap[] o = side == 0 ? fSeriesA : fSeriesB;
        if (o == null || o.length != n) { o = new Bitmap[n]; if (side == 0) fSeriesA = o; else fSeriesB = o; }
        int vis = Nv152TpYy.pick(cut, n, side);
        for (int k = 0; k < n; k++) {
            Nv152VtMedia.Item it = media.get(l.get(k), 1080);
            if (it == null) { o[k] = null; continue; }
            o[k] = k == vis && it.video ? frames.get(it, local) : it.still;
        }
        return o;
    }


    static Nv121Export.Frame exportFrame(final Context ac, final Nv152VtMedia media, final Nv152VtSt tp, final Nv122LvR.St st,
                                         final List<Nv122.Clip> cl, final long total, final int W, final int H, final Nv152VtBeat beat) {
        final Nv152VtRun run = new Nv152VtRun(media);
        run.beat = beat;
        final Map<String, Nv152VtMedia.Seq> seqs = new HashMap<String, Nv152VtMedia.Seq>();
        final Frames fr = new Frames() { public Bitmap get(Nv152VtMedia.Item it, long localMs) {
            Nv152VtMedia.Seq s = seqs.get(it.key);
            if (s == null) { s = new Nv152VtMedia.Seq(ac, it, Math.max(W, H)); seqs.put(it.key, s); }
            return s.at(localMs);
        }};
        return new Nv121Export.Frame() {
            boolean done;
            public void draw(Canvas c, Bitmap b, long rel, boolean bg) {
                run.draw(c, W, H, rel, tp, st, cl, total, fr);
                if (!done && rel + 1000L / Nv121Export.fps() >= total) {
                    done = true;
                    for (Nv152VtMedia.Seq s : seqs.values()) s.release();
                    seqs.clear();
                    run.release();
                }
            }
        };
    }


    static void awaitStills(Nv152VtMedia media, Nv152VtSt tp, List<Nv122.Clip> cl) {
        List<Nv152VtMedia.Item> all = new ArrayList<Nv152VtMedia.Item>();
        for (Nv152VtMed m : tp.a) all.add(media.get(m, Nv152Tpl.YY.equals(tp.id) ? 1080 : 1920));
        for (Nv152VtMed m : tp.b) all.add(media.get(m, 1080));
        if (tp.fg() != null) all.add(media.get(tp.fg(), 1600));
        if (Nv152Tpl.PROF.equals(tp.id) || Nv152Tpl.CD.equals(tp.id) || Nv152Tpl.KORAN.equals(tp.id)) for (Nv122.Clip c : cl) if (c.tpAv != null) all.add(media.get(c.tpAv, Nv152Tpl.CD.equals(tp.id) ? 1024 : 512));
        long end = System.currentTimeMillis() + 8000;
        for (Nv152VtMedia.Item it : all) while (it != null && it.loading && System.currentTimeMillis() < end) try { Thread.sleep(50); } catch (InterruptedException e) { return; }
    }
}
