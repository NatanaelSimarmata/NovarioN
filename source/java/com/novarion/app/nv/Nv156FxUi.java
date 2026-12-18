package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.23 r5 (fx, item 9): compact Efek panel (Nova 19:33/19:34): ONE horizontal row of effect chips (tap = on/off,
 * the selected one shows its strength) + a "^" button that opens a grid of small previews of every effect on the current
 * frame (tap "^" again to close). Standar / Gaya Spotify: the 6 existing effects (Nv122Fx) + the 14 new ones in one row
 * (the old tall rows are replaced, nothing is listed twice). Built-in templates: the 14 new ones (template effects and
 * Kode's editor effects keep their own section). All default OFF.
 */
public final class Nv156FxUi {
    static {
        Nv105T.p("fx156_head", "Visual effects", "Efek visual", "Effets visuels", "Vizuális effektek", "ビジュアルエフェクト", "視覺效果");
        Nv105T.p("fx156_sub", "All off by default — tap a name to turn it on, ^ shows previews",
                "Semua mati dulu — ketuk nama untuk menyalakan, ^ untuk lihat pratinjau",
                "Tous désactivés par défaut — touchez un nom pour l'activer, ^ affiche les aperçus",
                "Alapból mind ki van kapcsolva — koppints egy névre a bekapcsoláshoz, a ^ előnézeteket mutat",
                "初期状態はすべてオフ — 名前をタップでオン、^ でプレビュー", "預設全部關閉 — 點名稱即可開啟，^ 顯示預覽");
        Nv105T.p("fx156_shatter", "Shattered glass", "Kaca pecah", "Verre brisé", "Tört üveg", "割れたガラス", "碎玻璃");
        Nv105T.p("fx156_retro", "Retro print", "Cetakan retro", "Impression rétro", "Retró nyomat", "レトロ印刷", "復古印刷");
        Nv105T.p("fx156_edge", "Edge glow", "Sinar tepi", "Contours lumineux", "Izzó körvonal", "エッジグロー", "邊緣光");
        Nv105T.p("fx156_hdr", "HDR", "HDR", "HDR", "HDR", "HDR", "HDR");
        Nv105T.p("fx156_ripple", "Ripple", "Riak", "Ondulation", "Hullámzás", "波紋", "漣漪");
        Nv105T.p("fx156_luma", "Luminance", "Luminans", "Luminance", "Fényesség", "ルミナンス", "明度光");
        Nv105T.p("fx156_chroma", "Chromatic", "Kromatik", "Chromatique", "Kromatikus", "クロマティック", "色散");
        Nv105T.p("fx156_embers", "Embers", "Perapian", "Braises", "Parázs", "火の粉", "餘燼");
        Nv105T.p("fx156_snow", "Snowflakes", "Bintik salju", "Flocons de neige", "Hópelyhek", "雪の粒", "雪花");
        Nv105T.p("fx156_prism", "Prism frame", "Bingkai prisma", "Cadre prisme", "Prizmakeret", "プリズムフレーム", "稜鏡邊框");
        Nv105T.p("fx156_soft", "Soft glow", "Sinar lembut", "Lueur douce", "Lágy ragyogás", "ソフトグロー", "柔光");
        Nv105T.p("fx156_vhs", "VHS", "VHS", "VHS", "VHS", "VHS", "VHS");
        Nv105T.p("fx156_grain", "Film grain", "Butiran film", "Grain de film", "Filmszemcse", "フィルムグレイン", "底片顆粒");
        Nv105T.p("fx156_bokeh", "Bokeh", "Bokeh", "Bokeh", "Bokeh", "ボケ", "散景");
        Nv105T.p("fx156_prev", "Show previews", "Lihat pratinjau", "Voir les aperçus", "Előnézetek", "プレビューを表示", "顯示預覽");
        Nv105T.p("fx156_hide", "Hide previews", "Tutup pratinjau", "Masquer les aperçus", "Előnézetek elrejtése", "プレビューを閉じる", "隱藏預覽");
        Nv105T.p("fx156_wait", "Making previews…", "Membuat pratinjau…", "Création des aperçus…", "Előnézetek készítése…", "プレビューを作成中…", "正在產生預覽…");
        Nv105T.p("fx156_nopv", "Previews are not available on this phone", "Pratinjau tidak tersedia di HP ini",
                "Aperçus indisponibles sur ce téléphone", "Az előnézet ezen a telefonon nem érhető el", "この端末ではプレビューを表示できません", "此手機無法顯示預覽");
    }

    static String t(String k) { return Nv105T.t(k); }

    /** One chip: an existing effect (old = true, id = Nv122Fx index) or a new one (Nv156FxPure id). */
    static final class Item { final boolean old; final int id; Item(boolean o, int i) { old = o; id = i; } }

    /** Old effects in the editor's own order (same as the former rows). */
    static final int[] OLD_ORDER = {Nv122Fx.STARS, Nv122Fx.GLOW, Nv122Fx.SHATTER, Nv122Fx.CLOUDS, Nv122Fx.SUN, Nv122Fx.WATER};

    /** Hook for templates (Nv152VtUi.buildFx): new effects only, bound to the project's fx (e.st.fx). */
    public static void templates(Nv122Ui ui, LinearLayout col, Nv122Fx fx, Runnable changed) {
        try { build(ui, col, fx, false, changed); } catch (Throwable e) { android.util.Log.w("Nv156FxUi", "tpl", e); }
    }

    /** Builds the compact panel into col. withOld = also the 6 existing effects (Standar / Gaya Spotify). */
    static void build(final Nv122Ui ui, final LinearLayout col, final Nv122Fx fx, final boolean withOld, final Runnable changed) {
        if (fx.x == null) fx.x = new Nv156FxSet();
        final List<Item> items = new ArrayList<Item>();
        if (withOld) for (int k : OLD_ORDER) items.add(new Item(true, k));
        for (int i = 0; i < Nv156FxPure.N; i++) items.add(new Item(false, i));

        col.addView(ui.head(withOld ? t("fx122_title") : t("fx156_head")));
        col.addView(ui.note(t("fx156_sub")));

        // ---- row: chips (scroll) + "^"
        LinearLayout bar = new LinearLayout(ui.a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        col.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        HorizontalScrollView hs = new HorizontalScrollView(ui.a);
        hs.setHorizontalScrollBarEnabled(false);
        final LinearLayout chips = new LinearLayout(ui.a);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        chips.setPadding(0, ui.dp(4), 0, ui.dp(4));
        hs.addView(chips);
        bar.addView(hs, new LinearLayout.LayoutParams(0, -2, 1f));
        final TextView caret = Nv120.one(ui.a, "^", 18, Nv120.on(ui.th.card2), true);
        caret.setGravity(Gravity.CENTER);
        caret.setContentDescription(t("fx156_prev"));
        caret.setBackground(Nv120.box(ui.th.card2, ui.dp(18), ui.th.line, 1));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(ui.dp(40), ui.dp(36)); cl.leftMargin = ui.dp(6);
        bar.addView(caret, cl);

        // ---- strength of the selected chip
        final LinearLayout amtBox = new LinearLayout(ui.a);
        amtBox.setOrientation(LinearLayout.VERTICAL);
        amtBox.setPadding(ui.dp(14), ui.dp(8), ui.dp(10), ui.dp(6));
        amtBox.setBackground(Nv120.box(ui.th.card, ui.dp(14), ui.th.line, 1));
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2); al.topMargin = ui.dp(6);
        col.addView(amtBox, al);
        final LinearLayout amtHead = new LinearLayout(ui.a);
        amtHead.setGravity(Gravity.CENTER_VERTICAL);
        amtBox.addView(amtHead);
        final int[] sel = {-1};   // index in items
        final SeekBar sb = ui.seek(50, new Nv120List.Cb<Integer>() { public void on(Integer v) {
            if (sel[0] < 0) return;
            Item it = items.get(sel[0]);
            if (it.old) fx.amt[it.id] = Math.max(0.05f, v / 100f); else fx.x.amt[it.id] = Nv156FxPure.fromSlider(v);
            fire(changed);
        }});
        amtBox.addView(sb, new LinearLayout.LayoutParams(-1, ui.dp(36)));

        // ---- grid of previews (hidden until "^")
        final LinearLayout grid = new LinearLayout(ui.a);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setVisibility(View.GONE);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2); gl.topMargin = ui.dp(6);
        col.addView(grid, gl);

        final Runnable[] draw = new Runnable[1];
        final Bitmap[][] th = new Bitmap[2][];   // [0] new, [1] old
        final String[] thKey = {null};
        final boolean[] open = {false}, loading = {false};

        draw[0] = new Runnable() { public void run() {
            chips.removeAllViews();
            for (int i = 0; i < items.size(); i++) {
                final int ix = i;
                Item it = items.get(i);
                boolean on = on(fx, it), s = sel[0] == i;
                TextView c = Nv120.one(ui.a, chipName(it), 14, on ? ui.th.onAcc : Nv120.on(ui.th.card2), on);
                c.setGravity(Gravity.CENTER);
                c.setPadding(ui.dp(14), ui.dp(8), ui.dp(14), ui.dp(8));
                c.setBackground(Nv120.box(on ? ui.th.acc : ui.th.card2, ui.dp(18), s ? ui.th.fg : (on ? 0 : ui.th.line), s ? ui.dp(2) : 1));
                c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tap(fx, items, sel, ix, changed); draw[0].run(); } });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.rightMargin = ui.dp(8);
                chips.addView(c, lp);
            }
            // strength box
            amtHead.removeAllViews();
            if (sel[0] >= 0 && on(fx, items.get(sel[0]))) {
                Item it = items.get(sel[0]);
                amtHead.addView(Nv120.one(ui.a, chipName(it) + " · " + t("fx122_amt"), 14, Nv120.on(ui.th.card), false), new LinearLayout.LayoutParams(0, -2, 1f));
                TextView off = ui.pill(t("fx122_off"), false);
                off.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    Item it2 = items.get(sel[0]); set(fx, it2, false); sel[0] = -1; fire(changed); draw[0].run(); } });
                amtHead.addView(off);
                sb.setProgress(it.old ? Math.round(fx.amt[it.id] * 100) : Nv156FxPure.toSlider(fx.x.amt[it.id]));
                amtBox.setVisibility(View.VISIBLE);
            } else amtBox.setVisibility(View.GONE);
            caret.setText(open[0] ? "\u2228" : "^");
            caret.setContentDescription(t(open[0] ? "fx156_hide" : "fx156_prev"));
            if (open[0]) fillGrid(ui, grid, items, fx, sel, th, loading[0], changed, draw);
        }};

        caret.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            open[0] = !open[0];
            grid.setVisibility(open[0] ? View.VISIBLE : View.GONE);
            if (open[0]) {
                final Nv156FxPv pv = Nv156FxPv.current();
                if (pv == null) { th[0] = null; th[1] = null; draw[0].run(); return; }
                String key = Nv156FxPure.thumbKey(pv.e.nowT(), pv.version, pv.e.frame.getWidth(), pv.e.frame.getHeight());
                if (!key.equals(thKey[0]) || th[0] == null) {
                    loading[0] = true;
                    thKey[0] = key;
                    pv.thumbs(withOld, new Nv156FxPv.Thumbs() { public void on(Bitmap[] fresh, Bitmap[] old) {
                        th[0] = fresh; th[1] = old; loading[0] = false; draw[0].run(); } });
                }
            }
            draw[0].run();
        }});

        fx.redraws.add(draw[0]);   // Gaya Spotify switches Pantulan air on from outside (refreshRows)
        draw[0].run();
    }

    static void fire(Runnable changed) {
        try { changed.run(); } catch (Throwable ignored) {}
        Nv156FxPv pv = Nv156FxPv.current();
        if (pv != null) pv.changed();
    }

    static boolean on(Nv122Fx fx, Item it) { return it.old ? fx.on[it.id] : fx.x.on[it.id]; }
    static void set(Nv122Fx fx, Item it, boolean v) { if (it.old) fx.on[it.id] = v; else fx.x.on[it.id] = v; }
    static String name(Item it) { return t(it.old ? Nv122Fx.KEYS[it.id] : Nv156FxPure.KEYS[it.id]); }

    /** Old Pecah has a long label ("Pecah (lirik pecah jadi percikan)"): the chip shows only the part before " (". */
    static String chipName(Item it) { String n = name(it); int k = n.indexOf(" ("); return k > 0 ? n.substring(0, k) : n; }

    static void tap(Nv122Fx fx, List<Item> items, int[] sel, int ix, Runnable changed) {
        Item it = items.get(ix);
        int[] r = Nv156FxPure.tap(on(fx, it), ix, sel[0]);
        set(fx, it, r[0] == 1);
        sel[0] = r[1];
        fire(changed);
    }

    static void fillGrid(final Nv122Ui ui, LinearLayout grid, final List<Item> items, final Nv122Fx fx, final int[] sel,
                         Bitmap[][] th, boolean loading, final Runnable changed, final Runnable[] draw) {
        grid.removeAllViews();
        if (loading) { grid.addView(ui.note(t("fx156_wait"))); }
        else if (th[0] == null) { grid.addView(ui.note(t("fx156_nopv"))); }
        int widthDp = Math.round(ui.a.getResources().getDisplayMetrics().widthPixels / ui.a.getResources().getDisplayMetrics().density);
        int cols = Nv156FxPure.cols(widthDp);
        LinearLayout row = null;
        for (int i = 0; i < items.size(); i++) {
            if (i % cols == 0) {
                row = new LinearLayout(ui.a);
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = ui.dp(6);
                grid.addView(row, rl);
            }
            final int ix = i;
            Item it = items.get(i);
            boolean on = on(fx, it), s = sel[0] == i;
            LinearLayout cell = new LinearLayout(ui.a);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            ImageView iv = new ImageView(ui.a);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setClipToOutline(true);
            iv.setBackground(Nv120.box(ui.th.card2, ui.dp(10), on ? ui.th.acc : ui.th.line, on ? ui.dp(3) : 1));
            iv.setPadding(on ? ui.dp(3) : 1, on ? ui.dp(3) : 1, on ? ui.dp(3) : 1, on ? ui.dp(3) : 1);
            Bitmap b = th[0] == null ? null : it.old ? (th[1] == null ? null : th[1][it.id]) : th[0][it.id];
            if (b != null) iv.setImageBitmap(b);
            cell.addView(iv, new LinearLayout.LayoutParams(-1, ui.dp(widthDp >= 520 ? 120 : 104)));
            TextView nm = Nv120.one(ui.a, chipName(it), 11, s ? ui.th.fg : ui.th.fg2, on);
            nm.setGravity(Gravity.CENTER);
            if (on) nm.setTypeface(Typeface.DEFAULT_BOLD);
            cell.addView(nm, new LinearLayout.LayoutParams(-1, -2));
            cell.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tap(fx, items, sel, ix, changed); draw[0].run(); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.leftMargin = ui.dp(3); lp.rightMargin = ui.dp(3);
            row.addView(cell, lp);
        }
        if (row != null) for (int k = items.size() % cols; k > 0 && k < cols; k++) row.addView(new View(ui.a), new LinearLayout.LayoutParams(0, 1, 1f));
    }
}
