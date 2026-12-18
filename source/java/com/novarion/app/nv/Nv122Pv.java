package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.LinearLayout;
import java.util.List;

/**
 * NovarioN 1.22: "Template" project (was "Video gaya daftar putar" until vc34) (ref2). Up to 5 songs.
 * 1.01 vc38 task 3: no longer an editor of its own — it is the "Daftar putar" look of the merged "Video" project (Nv122Lv).
 * Everything that belonged only to the playlist video stays here: theme presets, highlight colour, renderer (Nv122PvR)
 * and its export frames. Old saved "pv" projects open in Nv122Lv with this look (Nv132ProjHooks.openPv).
 */
final class Nv122Pv {
    static {
        Nv105T.p("pj122_theme", "Theme", "Tema", "Thème", "Téma", "テーマ", "主題");
        Nv105T.p("pj122_th_green", "Green", "Hijau", "Vert", "Zöld", "グリーン", "綠色");
        Nv105T.p("pj122_th_app", "App theme", "Tema aplikasi", "Thème de l'app", "Alkalmazás témája", "アプリのテーマ", "App 主題");
        Nv105T.p("pj122_th_purple", "Purple", "Ungu", "Violet", "Lila", "パープル", "紫色");
        Nv105T.p("pj122_th_blue", "Blue", "Biru", "Bleu", "Kék", "ブルー", "藍色");
        Nv105T.p("pj122_th_pink", "Pink", "Merah muda", "Rose", "Rózsaszín", "ピンク", "粉紅");
        Nv105T.p("pj122_th_gold", "Gold", "Emas", "Or", "Arany", "ゴールド", "金色");
        Nv105T.p("pj122_th_white", "White", "Putih", "Blanc", "Fehér", "ホワイト", "白色");
        Nv105T.p("pj122_acc", "Highlight colour", "Warna sorotan", "Couleur d'accent", "Kiemelés színe", "ハイライト色", "強調色");
        Nv105T.p("pj122_pv_lyr", "Lyric under the playing song", "Lirik di bawah lagu yang diputar", "Paroles sous le titre en cours",
                "Dalszöveg a szóló dal alatt", "再生中の曲の下に歌詞", "播放中歌曲下方的歌詞");
    }

    static String t(String k) { return Nv105T.t(k); }

    final Nv122Lv e;
    final Nv122PvR pr = new Nv122PvR();
    LinearLayout themeRow, accRow;
    long vbgAt;

    Nv122Pv(Nv122Lv e) { this.e = e; }

    LinearLayout themeBox;
    Nv156EdStd.Boxes edBox;   // r5-ed

    /**
     * Template panel: 1.23 vt template chooser (cards Standar / Gaya Spotify / 5 built-in templates, replaces the old
     * Standar / Gaya Spotify chips of Nv138Style.buildTemplateSection), then Tema, Warna sorotan + custom colour
     * (Standar / Gaya Spotify only).
     */
    void controls(LinearLayout col) {
        // 1.00 vc37 task 2: "Template dari link" removed (Nova 2026-12-09 20:10)
        e.vt.buildTpl(col);
        Nv156EdStd.onOpen(e); edBox = Nv156EdStd.build(e, col);   // r5-ed item 5: new Standar starts empty + its part switches
        themeBox = new LinearLayout(e.a); themeBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(themeBox, new LinearLayout.LayoutParams(-1, -2));
        themeBox.addView(e.ui.head(t("pj122_theme")));
        themeRow = e.ui.row(themeBox);
        themeBox.addView(e.ui.note(t("pj122_acc")));
        accRow = e.ui.row(themeBox);
        LinearLayout cc = new LinearLayout(e.a); cc.setOrientation(LinearLayout.VERTICAL);
        themeBox.addView(cc, new LinearLayout.LayoutParams(-1, -2));
        e.ui.customColor(cc, e.st.acc, new Nv120List.Cb<Integer>() { public void on(Integer c) { e.st.acc = c | 0xFF000000; e.redraw(); } });
    }

    void showTheme(boolean on) { if (themeBox != null) themeBox.setVisibility(on ? View.VISIBLE : View.GONE); }

    int[][] presets() {
        Nv120.Th th = e.th;
        return new int[][]{
                {0xFF1ED760, Nv122LvR.BG_DARK, 0},
                {th.acc | 0xFF000000, Nv122LvR.BG_COLOR, Nv120.mix(th.bg, 0xFF000000, th.dark ? 0.2f : 0.82f)},
                {0xFFB06CFF, Nv122LvR.BG_COLOR, 0xFF0E0718},
                {0xFF3EA6FF, Nv122LvR.BG_COLOR, 0xFF050B18},
                {0xFFFF5FA2, Nv122LvR.BG_COLOR, 0xFF16050D},
                {0xFFFFC24A, Nv122LvR.BG_COLOR, 0xFF140E03},
                {0xFFFFFFFF, Nv122LvR.BG_DARK, 0},
        };
    }

    void rebuild() {
        if (themeRow == null) return;
        Nv156EdStd.refresh(e, edBox);   // r5-ed
        final Nv122LvR.St st = e.st;
        themeRow.removeAllViews();
        String[] n = {t("pj122_th_green"), t("pj122_th_app"), t("pj122_th_purple"), t("pj122_th_blue"), t("pj122_th_pink"), t("pj122_th_gold"), t("pj122_th_white")};
        final int[][] p = presets();
        for (int i = 0; i < p.length; i++) {
            final int[] q = p[i];
            boolean sel = st.acc == q[0] && st.bg == q[1] && (q[1] != Nv122LvR.BG_COLOR || st.bgColor == q[2]);
            e.ui.chip(themeRow, n[i], sel, new View.OnClickListener() { public void onClick(View v) {
                st.acc = q[0]; st.bg = q[1]; if (q[1] == Nv122LvR.BG_COLOR) st.bgColor = q[2];
                st.bgPhoto = null; st.bgVideo = null; e.releaseBg(); e.bgTv.setVisibility(View.GONE);
                e.rebuildBg(); e.rebuildControls(); e.redraw();
            }});
        }
        accRow.removeAllViews();
        int[] ac = {0xFF1ED760, e.th.acc | 0xFF000000, 0xFFB06CFF, 0xFF3EA6FF, 0xFFFF5FA2, 0xFFFFC24A, 0xFFFFFFFF};
        e.ui.swatches(accRow, ac, st.acc, new Nv120List.Cb<Integer>() { public void on(Integer c) { st.acc = c; e.rebuildControls(); e.redraw(); } });
    }

    void drawUnder(Canvas c, int W, int H, long T) { pr.under(c, W, H, e.st, T); }

    void drawOver(Canvas c, int W, int H, long T) {
        Nv122LvR.St st = e.st;
        // 1.22c task 1: with a video background the water mirrors the video too (small frame grabbed ~8x per second)
        // 1.01 vc38: st.sin.is(Nv132Sin.WATER) removed (Gaya Spotify switches fx WATER on itself — worker sin)
        if (st.bg == Nv122LvR.BG_VIDEO && st.fx.is(Nv122Fx.WATER) && e.bgTv != null && e.bgTv.isAvailable()) {
            long now = android.os.SystemClock.uptimeMillis();
            if (pr.vbg == null || now - vbgAt > 120) {
                vbgAt = now;
                try {
                    Bitmap old = pr.vbg;
                    pr.vbg = e.bgTv.getBitmap(Math.max(16, W / 3), Math.max(16, H / 3));
                    if (old != null && old != pr.vbg) old.recycle();
                } catch (Throwable ignored) {}
            }
        }
        pr.over(c, W, H, st, e.clips, T, st.bg != Nv122LvR.BG_VIDEO);
    }

    // 1.22 vc31 task 5: animation targets of the playlist video
    List<Nv131Anim.Target> animTargets() {
        final Nv122LvR.St st = e.st;
        List<Nv131Anim.Target> o = new java.util.ArrayList<Nv131Anim.Target>();
        o.add(new Nv131Anim.Target() { public String name() { return t("an131_list"); } public Nv131Anim.Set set() { return st.aList; } });
        o.add(new Nv131Anim.Target() { public String name() { return t("pj122_l_lyrics"); } public Nv131Anim.Set set() { return st.aText; } });
        return o;
    }

    void release() { NvUtil.MAIN.postDelayed(new Runnable() { public void run() { pr.release(); } }, 300); }

    static Nv121Export.Frame exportUnder(final Nv122LvR.St s, final List<Nv122.Clip> cl, final int W, final int H) {
        final Nv122PvR r = new Nv122PvR();
        return new Nv121Export.Frame() { public void draw(Canvas c, Bitmap b, long rel, boolean bg) { r.under(c, W, H, s, rel); } };
    }

    static Nv121Export.Frame exportOver(final Nv122LvR.St s, final List<Nv122.Clip> cl, final int W, final int H) {
        final Nv122PvR r = new Nv122PvR();
        final boolean bgUnder = s.bg != Nv122LvR.BG_VIDEO;
        if (!bgUnder && s.fx.is(Nv122Fx.WATER)) {
            // 1.22c task 1: the exporter hands over the composed video background ~10x per second for the reflection
            return new Nv121Export.GrabFrame() {
                public void draw(Canvas c, Bitmap b, long rel, boolean bg) { r.over(c, W, H, s, cl, rel, bgUnder); }
                public boolean want(int frameNo) { return frameNo % Nv156ExPure.grabEvery(Nv121Export.fps()) == 0; }   // r5-ex: ~10/s at any fps
                public void got(Bitmap small) { Bitmap old = r.vbg; r.vbg = small; if (old != null && old != small) old.recycle(); }
            };
        }
        return new Nv121Export.Frame() { public void draw(Canvas c, Bitmap b, long rel, boolean bg) { r.over(c, W, H, s, cl, rel, bgUnder); } };
    }
}
