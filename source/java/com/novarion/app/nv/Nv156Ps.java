package com.novarion.app.nv;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import java.util.List;

/**
 * NovarioN 1.23 r5 (ps) — Poster song cards.
 * Item 6: "Atur bersama" (cards move / scale together, as before) / "Atur sendiri-sendiri" (tap a card on the preview, drag /
 *   pinch / rotate it; Card size slider = selected card). Group layout + Shuffle stay; per-card pose is an offset on the slot.
 * Item 12b: Template / Size switch keeps every choice the user made (Nv156PsPure.keep against the old template's defaults).
 * Item 12c: card colour + border (pinggiran) colour — all cards in Atur bersama, selected card in Atur sendiri-sendiri.
 * Item 12a (Klasik clipped) is fixed in Nv132Old / Nv132Cards.aspect.
 */
final class Nv156Ps {
    static final String TAG = "NvPs156";
    private Nv156Ps() {}

    static boolean inited;
    static void init() {
        if (inited) return; inited = true;
        Nv105T.p("ps156_together", "Arrange together", "Atur bersama", "Disposer ensemble", "Együtt rendezés", "まとめて配置", "一起排列");
        Nv105T.p("ps156_each", "Arrange individually", "Atur sendiri-sendiri", "Disposer une par une", "Egyenként rendezés", "1枚ずつ配置", "個別排列");
        Nv105T.p("ps156_each_hint", "Tap a card on the preview to select it, then drag, pinch or rotate it.",
                "Ketuk kartu di pratinjau untuk memilihnya, lalu geser, cubit, atau putar.",
                "Touchez une carte dans l'aperçu pour la choisir, puis déplacez-la, pincez-la ou faites-la pivoter.",
                "Koppints egy kártyára az előnézetben, majd húzd, csippentsd vagy forgasd el.",
                "プレビューでカードをタップして選び、ドラッグ・ピンチ・回転できます。",
                "在預覽中點一下卡片即可選取，再拖曳、縮放或旋轉。");
        Nv105T.p("ps156_sel", "Selected: card %1$d", "Terpilih: kartu %1$d", "Sélection : carte %1$d", "Kijelölve: %1$d. kártya", "選択中：カード %1$d", "已選取：卡片 %1$d");
        Nv105T.p("ps156_all", "All cards", "Semua kartu", "Toutes les cartes", "Minden kártya", "すべてのカード", "所有卡片");
        Nv105T.p("ps156_body", "Card colour", "Warna kartu", "Couleur de la carte", "Kártya színe", "カードの色", "卡片顏色");
        Nv105T.p("ps156_rim", "Border colour", "Warna pinggiran", "Couleur de la bordure", "Szegély színe", "縁の色", "邊框顏色");
        Nv105T.p("ps156_def", "Default", "Bawaan", "Par défaut", "Alapértelmezett", "デフォルト", "預設");
        Nv105T.p("ps156_reset_card", "Reset this card", "Atur ulang kartu ini", "Réinitialiser cette carte", "Kártya visszaállítása", "このカードをリセット", "重設這張卡片");
    }

    static String t(String k) { return Nv105T.t(k); }

    // =================================================================== model
    static Nv156PsCard find(Nv131PosterR.Ps p, String id) {
        if (id == null) return null;
        for (Nv156PsCard k : p.pcards) if (id.equals(k.id)) return k;
        return null;
    }
    static Nv156PsCard card(Nv131PosterR.Ps p, String id) {
        Nv156PsCard k = find(p, id);
        if (k == null) { k = new Nv156PsCard(id); p.pcards.add(k); }
        return k;
    }

    /** Slot of card i after its own pose (Atur sendiri-sendiri only). Called while drawing (preview + export). */
    static Nv132Cards.Slot adjust(Nv131PosterR.Ps p, Nv131PosterR.PSong song, Nv132Cards.Slot s, int W, int H) {
        if (p.cmode != 1 || song == null || song.s == null) return s;
        Nv156PsCard k = find(p, song.s.id);
        if (k == null || !k.moved()) return s;
        float[] q = Nv156PsPure.place(s.r.left, s.r.top, s.r.right, s.r.bottom, s.rot, k.dx, k.dy, k.ks, k.rot, W, H);
        return new Nv132Cards.Slot(new RectF(q[0], q[1], q[2], q[3]), q[4]);
    }

    /** Effective colours of this card into the renderer (0 = default look). */
    static void colours(Nv131PosterR R, Nv131PosterR.Ps p, Nv131PosterR.PSong song) {
        Nv156PsCard k = p.cmode == 1 && song != null && song.s != null ? find(p, song.s.id) : null;
        R.cBody = Nv156PsPure.eff(k == null ? 0 : k.body, p.cBody);
        R.cRim = Nv156PsPure.eff(k == null ? 0 : k.rim, p.cRim);
    }

    // =================================================================== 12b: Template / Size switch keeps the user's choices
    static void switchTpl(Nv131Poster ed, int tpl, int ratio) {
        Nv131PosterR.Ps st = ed.st;
        try {
            int oldTpl = st.tpl, oldRatio = st.ratio;
            Nv131PosterR.Ps cur = st.copy();
            st.ratio = oldRatio; ed.applyTpl(oldTpl);          // defaults of the template / size the user started from
            Nv131PosterR.Ps d0 = st.copy();
            st.ratio = ratio; ed.applyTpl(tpl);                // defaults of the new one (st now holds them)
            Nv131PosterR.Ps d1 = st.copy();
            merge(st, cur, d0, d1);
        } catch (Throwable e) {
            Log.w(TAG, "switchTpl", e);
            st.ratio = ratio; ed.applyTpl(tpl);                // never leave a half state
        }
    }

    /** st holds d1 (new defaults); every value the user changed (cur != d0) is put back. Positions are fractions of W/H, so they re-fit to the new size. */
    static void merge(Nv131PosterR.Ps st, Nv131PosterR.Ps cur, Nv131PosterR.Ps d0, Nv131PosterR.Ps d1) {
        st.card = Nv156PsPure.keep(cur.card, d0.card, d1.card);
        st.cx = Nv156PsPure.keep(cur.cx, d0.cx, d1.cx); st.cy = Nv156PsPure.keep(cur.cy, d0.cy, d1.cy);
        st.cs = Nv156PsPure.keep(cur.cs, d0.cs, d1.cs);
        st.lay = Nv156PsPure.keep(cur.lay, d0.lay, d1.lay);
        st.lx = Nv156PsPure.keep(cur.lx, d0.lx, d1.lx); st.ly = Nv156PsPure.keep(cur.ly, d0.ly, d1.ly);
        st.qx = Nv156PsPure.keep(cur.qx, d0.qx, d1.qx); st.qy = Nv156PsPure.keep(cur.qy, d0.qy, d1.qy);
        st.qw = Nv156PsPure.keep(cur.qw, d0.qw, d1.qw); st.qs = Nv156PsPure.keep(cur.qs, d0.qs, d1.qs);
        st.qAlign = Nv156PsPure.keep(cur.qAlign, d0.qAlign, d1.qAlign);
        st.quote = Nv156PsPure.keep(cur.quote, d0.quote, d1.quote);
        int n = Math.min(st.layers.size(), Math.min(cur.layers.size(), Math.min(d0.layers.size(), d1.layers.size())));
        for (int i = 0; i < n; i++) {
            Nv122LvR.Layer l = st.layers.get(i), c = cur.layers.get(i), a = d0.layers.get(i), b = d1.layers.get(i);
            l.cx = Nv156PsPure.keep(c.cx, a.cx, b.cx); l.cy = Nv156PsPure.keep(c.cy, a.cy, b.cy);
            l.s = Nv156PsPure.keep(c.s, a.s, b.s); l.rot = Nv156PsPure.keep(c.rot, a.rot, b.rot);
        }
        // card mode, colours and per-card settings are never touched by templates: copy them back as they were
        st.cmode = cur.cmode; st.cBody = cur.cBody; st.cRim = cur.cRim;
        st.pcards.clear(); for (Nv156PsCard k : cur.pcards) st.pcards.add(k.copy());
    }

    /** ↻ Reset: back to the template look (normal group, default colours, no own poses). */
    static void reset(Nv131PosterR.Ps st) { st.cmode = 0; st.cBody = 0; st.cRim = 0; st.pcards.clear(); }

    /** Shuffle / back to the normal column: a new arrangement, so the cards' own poses start fresh (colours stay). */
    static void onShuffle(Nv131PosterR.Ps st) { for (Nv156PsCard k : st.pcards) k.resetPose(); }

    // =================================================================== touch (preview coordinates)
    static Object hit(Nv131Poster ed, float x, float y) {
        Nv131PosterR.Ps st = ed.st;
        if (st.cmode != 1 || st.card == Nv131PosterR.CARD_NONE || st.tpl == Nv131PosterR.T_STATS) return null;
        List<float[]> qs = ed.pr.cardQuads;
        float[][] a = qs.toArray(new float[0][]);
        int i = Nv156PsPure.hit(a, x, y, ed.ui.dp(8));
        if (i < 0 || i >= st.songs.size()) return null;
        return card(st, st.songs.get(i).s.id);
    }

    static int index(Nv131Poster ed, Nv156PsCard k) {
        for (int i = 0; i < ed.st.songs.size(); i++) if (k.id.equals(ed.st.songs.get(i).s.id)) return i;
        return -1;
    }

    static void drag(Nv156PsCard k, float dx, float dy) { k.dx = Nv156PsPure.clampOff(k.dx + dx); k.dy = Nv156PsPure.clampOff(k.dy + dy); }
    static void pinch(Nv156PsCard k, float ks, float rot) { k.ks = Nv156PsPure.clampKs(ks); k.rot = Nv156PsPure.normRot(rot); }

    static boolean drawSel(Nv131Poster ed, Canvas c, Paint p, Object sel) {
        if (!(sel instanceof Nv156PsCard)) return false;
        int i = index(ed, (Nv156PsCard) sel);
        if (i < 0 || i >= ed.pr.cardQuads.size()) return true;
        float[] q = ed.pr.cardQuads.get(i);
        float[] o = Nv156PsPure.corners(q[0], q[1], q[2], q[3], q[4]);
        Path pa = new Path(); pa.moveTo(o[0], o[1]); pa.lineTo(o[2], o[3]); pa.lineTo(o[4], o[5]); pa.lineTo(o[6], o[7]); pa.close();
        c.drawPath(pa, p);
        return true;
    }

    // =================================================================== panel (Kartu lagu tool)
    /** Mode chips (only with > 1 card). */
    static void modeUi(final Nv131Poster ed, LinearLayout panel) {
        init();
        final Nv131PosterR.Ps st = ed.st;
        if (st.card == Nv131PosterR.CARD_NONE || st.tpl == Nv131PosterR.T_STATS || st.songs.size() < 2) return;
        LinearLayout r = ed.ui.row(panel);
        ed.ui.chip(r, t("ps156_together"), st.cmode == 0, new View.OnClickListener() { public void onClick(View v) {
            st.cmode = 0; if (ed.sel instanceof Nv156PsCard) ed.sel = null; ed.rebuildPanel(); ed.redraw(); } });
        ed.ui.chip(r, t("ps156_each"), st.cmode == 1, new View.OnClickListener() { public void onClick(View v) {
            st.cmode = 1; if (ed.sel == ed.pr.cardsBox) ed.sel = null; ed.rebuildPanel(); ed.redraw(); } });
        if (st.cmode == 1) {
            Nv156PsCard k = ed.sel instanceof Nv156PsCard ? (Nv156PsCard) ed.sel : null;
            int i = k == null ? -1 : index(ed, k);
            panel.addView(ed.ui.note(i >= 0 ? Nv105T.f("ps156_sel", i + 1) : t("ps156_each_hint")));
            if (k != null && k.moved()) {
                final Nv156PsCard fk = k;
                LinearLayout rr = ed.ui.row(panel);
                ed.ui.chip(rr, t("ps156_reset_card"), false, new View.OnClickListener() { public void onClick(View v) { fk.resetPose(); ed.rebuildPanel(); ed.redraw(); } });
            }
        }
    }

    /** Card size slider: the selected card in Atur sendiri-sendiri, else all cards (as before). */
    static void sizeUi(final Nv131Poster ed, LinearLayout panel) {
        final Nv131PosterR.Ps st = ed.st;
        panel.addView(ed.ui.note(Nv131Poster.t("po131_csize")));
        final Nv156PsCard k = st.cmode == 1 && ed.sel instanceof Nv156PsCard ? (Nv156PsCard) ed.sel : null;
        if (k != null) {
            panel.addView(ed.ui.seek(Nv156PsPure.ksToSeek(k.ks), new Nv120List.Cb<Integer>() { public void on(Integer v) { k.ks = Nv156PsPure.seekToKs(v); ed.redraw(); } }),
                    new LinearLayout.LayoutParams(-1, ed.ui.dp(36)));
            return;
        }
        panel.addView(ed.ui.seek(Math.round((st.cs - 0.5f) / 1.0f * 100), new Nv120List.Cb<Integer>() { public void on(Integer v) { st.cs = 0.5f + 1.0f * v / 100f; ed.redraw(); } }),
                new LinearLayout.LayoutParams(-1, ed.ui.dp(36)));
    }

    static final int[] COLS = {0xFFFFFFFF, 0xFF0A0A0A, 0xFF1A1030, 0xFF9B6BFF, 0xFF35F0C8, 0xFFB6D3EB, 0xFFFF5FA2, 0xFFFFC94A, 0xFFE53935, 0xFF1E88E5};

    /** Card colour + border colour (presets, Bawaan, custom). */
    static void colourUi(final Nv131Poster ed, LinearLayout panel) {
        init();
        final Nv131PosterR.Ps st = ed.st;
        if (st.card == Nv131PosterR.CARD_NONE || st.tpl == Nv131PosterR.T_STATS || st.songs.isEmpty()) return;
        final Nv156PsCard k = st.cmode == 1 && ed.sel instanceof Nv156PsCard ? (Nv156PsCard) ed.sel : null;
        int i = k == null ? -1 : index(ed, k);
        String who = i >= 0 ? Nv105T.f("ps156_sel", i + 1) : t("ps156_all");
        for (int part = 0; part < 2; part++) {
            final boolean rim = part == 1;
            panel.addView(ed.ui.note(t(rim ? "ps156_rim" : "ps156_body") + " \u00B7 " + who));
            final int cur = k != null ? (rim ? k.rim : k.body) : (rim ? st.cRim : st.cBody);
            LinearLayout r = ed.ui.row(panel);
            ed.ui.chip(r, t("ps156_def"), cur == 0, new View.OnClickListener() { public void onClick(View v) { set(st, k, rim, 0); ed.rebuildPanel(); ed.redraw(); } });
            int[] cols = COLS.clone(); cols[3] = ed.th.acc | 0xFF000000;
            ed.ui.swatches(r, cols, cur, new Nv120List.Cb<Integer>() { public void on(Integer c) { set(st, k, rim, c); ed.rebuildPanel(); ed.redraw(); } });
            ed.ui.customColor(panel, cur == 0 ? (rim ? 0xFFFFFFFF : 0xFF1A1030) : cur, new Nv120List.Cb<Integer>() { public void on(Integer c) { set(st, k, rim, c | 0xFF000000); ed.redraw(); } });
        }
    }

    static void set(Nv131PosterR.Ps st, Nv156PsCard k, boolean rim, int c) {
        if (k != null) { if (rim) k.rim = c; else k.body = c; }
        else { if (rim) st.cRim = c; else st.cBody = c; }
    }
}
