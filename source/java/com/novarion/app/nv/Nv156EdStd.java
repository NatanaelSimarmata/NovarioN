package com.novarion.app.nv;

import android.view.View;
import android.widget.LinearLayout;

/**
 * NovarioN 1.23 r5 (worker ed) item 5: Buat Proyek > Video > Template "Standar" starts EMPTY.
 *
 * Before r5 the Standar look always painted the playlist layout (song rows with cover / green title / check + dots, two glowing
 * lines, synced lyric under the playing row — Nv122PvR.content) as soon as a song was added. Nova: adding a song must not build
 * that layout; the canvas starts with the background only and the user builds what he wants (Teks / Overlay layers from worker
 * vid, plus the two old parts as opt-in switches here).
 *
 * - New project (Nv156EdPure.freshProject): st.sin.std = 1, both parts off.
 * - Saved projects from before r5 have no "std" in their JSON -> 0 -> they open exactly as they were saved.
 * - Switches (Standar only; hidden for Gaya Spotify and the built-in templates):
 *     Template panel: "Daftar lagu" (rows + glowing lines)       Lirik panel (top): "Lirik di video"
 *   Saved in the project (Nv132Sin fields, Nv132Json), part of undo/redo snapshots; preview and export use the same renderer.
 */
public final class Nv156EdStd {
    private Nv156EdStd() {}

    static {
        Nv105T.p("ed156_std_h", "Standard content", "Isi Standar", "Contenu Standard", "Normál tartalom", "スタンダードの内容", "標準內容");
        Nv105T.p("ed156_std_s", "Standard starts empty. Add only what you want: text and photo / video layers (Text, Overlay), the lyrics (Lyrics) or the song list below.",
                "Standar mulai kosong. Tambahkan sendiri yang kamu mau: teks dan lapisan foto / video (Teks, Overlay), lirik (Lirik) atau daftar lagu di bawah.",
                "Standard commence vide. Ajoutez seulement ce que vous voulez : texte et calques photo / vidéo (Texte, Superposition), les paroles (Paroles) ou la liste des titres ci-dessous.",
                "A Normál üresen indul. Csak azt add hozzá, amit szeretnél: szöveg és fotó- / videórétegek (Szöveg, Rátét), dalszöveg (Dalszöveg) vagy az alábbi dallista.",
                "スタンダードは空の状態から始まります。テキストや写真/動画レイヤー（テキスト、オーバーレイ）、歌詞（歌詞）、下の曲リストなど、必要なものだけを追加できます。",
                "標準從空白開始。只加入你想要的：文字和相片／影片圖層（文字、疊加）、歌詞（歌詞）或下方的歌曲清單。");
        Nv105T.p("ed156_rows", "Song list", "Daftar lagu", "Liste des titres", "Dallista", "曲リスト", "歌曲清單");
        Nv105T.p("ed156_rows_s", "Glowing playlist rows, the playing song highlighted", "Baris daftar putar bercahaya, lagu yang diputar disorot",
                "Lignes de playlist lumineuses, titre en cours mis en avant", "Ragyogó listasorok, a szóló dal kiemelve", "光るプレイリスト行、再生中の曲をハイライト", "發光的播放清單列，播放中的歌曲會突顯");
        Nv105T.p("ed156_lyr", "Lyrics in the video", "Lirik di video", "Paroles dans la vidéo", "Dalszöveg a videóban", "動画に歌詞を表示", "在影片中顯示歌詞");
        Nv105T.p("ed156_lyr_s", "Synced lyrics of the playing song (style below)", "Lirik sinkron dari lagu yang diputar (gaya di bawah)",
                "Paroles synchronisées du titre en cours (style ci-dessous)", "A szóló dal szinkron dalszövege (stílus lent)", "再生中の曲の同期歌詞（スタイルは下）", "播放中歌曲的同步歌詞（樣式在下方）");
    }
    static void init() {}

    /** Standar look = no built-in template and no Gaya Spotify. */
    static boolean isStd(Nv122LvR.St st) { return st != null && !st.tp.on() && !st.sin.any(); }

    /** Renderer (Nv122PvR.content, Standar path only): draw the rows / the lyric? */
    static boolean rows(Nv122LvR.St st) { return st == null || Nv156EdPure.stdRows(st.sin.std, st.sin.sRows); }
    static boolean lyric(Nv122LvR.St st) { return st == null || Nv156EdPure.stdLyric(st.sin.std, st.sin.sLyr); }

    /** Called from Nv122Pv.controls (inside show(): after restore / gallery apply, before the first song is picked). */
    static void onOpen(Nv122Lv e) {
        try {
            if (Nv156EdPure.freshProject(e.projId, e.restLayers != null, e.tplParts != null, e.clips.size())) {
                e.st.sin.std = 1; e.st.sin.sRows = false; e.st.sin.sLyr = false;
            }
        } catch (Throwable ignored) {}
    }

    static final class Boxes { LinearLayout tpl, lyr; }

    /** Builds the two (initially empty) boxes: Template panel (after the chooser) and the top of the Lirik panel. */
    static Boxes build(Nv122Lv e, LinearLayout tplCol) {
        Boxes b = new Boxes();
        b.tpl = new LinearLayout(e.a); b.tpl.setOrientation(LinearLayout.VERTICAL);
        tplCol.addView(b.tpl, new LinearLayout.LayoutParams(-1, -2));
        b.lyr = new LinearLayout(e.a); b.lyr.setOrientation(LinearLayout.VERTICAL);
        try { e.tLyric.panel.addView(b.lyr, 0, new LinearLayout.LayoutParams(-1, -2)); } catch (Throwable ignored) {}
        return b;
    }

    /** Refills both boxes for the current look (called from Nv122Pv.rebuild -> every rebuildControls). */
    static void refresh(final Nv122Lv e, final Boxes b) {
        if (b == null || b.tpl == null) return;
        b.tpl.removeAllViews(); b.lyr.removeAllViews();
        boolean std = isStd(e.st);
        b.tpl.setVisibility(std ? View.VISIBLE : View.GONE);
        b.lyr.setVisibility(std ? View.VISIBLE : View.GONE);
        if (!std) return;
        final Nv132Sin s = e.st.sin;
        b.tpl.addView(e.ui.head(Nv105T.t("ed156_std_h")));
        b.tpl.addView(e.ui.note(Nv105T.t("ed156_std_s")));
        Nv138Style.toggle(e.ui, b.tpl, "ed156_rows", "ed156_rows_s", Nv156EdPure.stdRows(s.std, s.sRows), new Runnable() { public void run() { flip(e, true); } });
        Nv138Style.toggle(e.ui, b.lyr, "ed156_lyr", "ed156_lyr_s", Nv156EdPure.stdLyric(s.std, s.sLyr), new Runnable() { public void run() { flip(e, false); } });
    }

    /** Template card picture of Standar: an empty canvas (dashed frame + "+"), drawn on the card's dark background. */
    static void mockEmpty(android.graphics.Canvas c, int W, int H, int acc) {
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        float u = Math.min(W, H);
        p.setStyle(android.graphics.Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, u * 0.012f));
        p.setColor(0x66FFFFFF);
        p.setPathEffect(new android.graphics.DashPathEffect(new float[]{u * 0.05f, u * 0.035f}, 0));
        float m = u * 0.12f;
        c.drawRoundRect(new android.graphics.RectF(m, m, W - m, H - m), u * 0.05f, u * 0.05f, p);
        p.setPathEffect(null);
        p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(2f, u * 0.025f));
        p.setColor(acc | 0xFF000000);
        float cx = W / 2f, cy = H / 2f, r = u * 0.11f;
        c.drawLine(cx - r, cy, cx + r, cy, p);
        c.drawLine(cx, cy - r, cx, cy + r, p);
    }

    static void flip(Nv122Lv e, boolean rowsPart) {
        Nv132Sin s = e.st.sin;
        boolean[] r = Nv156EdPure.flip(s.std, s.sRows, s.sLyr, rowsPart);
        s.std = 1; s.sRows = r[0]; s.sLyr = r[1];
        e.rebuildControls();
        e.redraw();   // redraw() -> dirty() -> undo checkpoint
    }
}
