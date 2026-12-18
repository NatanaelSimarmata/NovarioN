package com.novarion.app.nv;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.net.Uri;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NovarioN 1.22: "Video lirik" project (Buat Proyek); 1.01 vc38 task 3: merged "Video" project (look 0 "Lirik" + look 1
 * "Daftar putar"). 1.23 C7 (worker vt): the Lyrics style is DELETED (Nova): the Video project is the playlist video
 * (Nv122Pv helper: Standar / Gaya Spotify, theme, highlight) plus the 1.23 built-in templates (Nv152VtUi, C23–C27).
 * Old saved "lv" projects and look-0 "vid" projects open here as playlist video (their photo / video layers and the
 * free lyric layout are not used any more); saving such a project makes a new copy, the original stays untouched.
 */
final class Nv122Lv extends Nv122Ed {
    static final int MAX_LAYERS = 6, MAX_VIDEO_LAYERS = 2;

    static {
        Nv105T.p("pj122_layers", "Photo / video layers", "Lapisan foto / video", "Calques photo / vidéo", "Fotó- / videórétegek", "写真/動画レイヤー", "相片/影片圖層");
        Nv105T.p("pj122_layers_s", "Add photos or videos (e.g. 2 flowers), then move them on the preview", "Tambah foto atau video (misalnya 2 bunga), lalu atur posisinya di pratinjau",
                "Ajoutez des photos ou vidéos, puis placez-les sur l'aperçu", "Adj hozzá fotókat vagy videókat, majd helyezd el őket az előnézeten",
                "写真や動画を追加して、プレビュー上で配置します", "新增相片或影片，再在預覽上調整位置");
        Nv105T.p("pj122_add_photo", "+ Photo", "+ Foto", "+ Photo", "+ Fotó", "＋ 写真", "＋ 相片");
        Nv105T.p("pj122_add_video", "+ Video", "+ Video", "+ Vidéo", "+ Videó", "＋ 動画", "＋ 影片");
        Nv105T.p("pj122_photo_n", "Photo %1$d", "Foto %1$d", "Photo %1$d", "Fotó %1$d", "写真 %1$d", "相片 %1$d");
        Nv105T.p("pj122_video_n", "Video %1$d", "Video %1$d", "Vidéo %1$d", "Videó %1$d", "動画 %1$d", "影片 %1$d");
        Nv105T.p("pj122_max_layers", "Up to %1$d layers", "Maksimal %1$d lapisan", "%1$d calques maximum", "Legfeljebb %1$d réteg", "最大 %1$d レイヤー", "最多 %1$d 個圖層");
        Nv105T.p("pj122_max_vlayers", "Up to %1$d video layers", "Maksimal %1$d lapisan video", "%1$d calques vidéo maximum", "Legfeljebb %1$d videóréteg", "動画レイヤーは最大 %1$d", "最多 %1$d 個影片圖層");
        Nv105T.p("pj122_l_glow", "Glow edge", "Pendar tepi", "Bord lumineux", "Ragyogó szél", "縁を光らせる", "邊緣發光");
        Nv105T.p("pj122_l_outline", "Outline", "Garis tepi", "Contour", "Körvonal", "枠線", "外框");
        Nv105T.p("pj122_text", "Lyrics text", "Teks lirik", "Texte des paroles", "Dalszöveg", "歌詞テキスト", "歌詞文字");
        Nv105T.p("pj122_header", "Title & artist above the lyrics", "Judul & artis di atas lirik", "Titre & artiste au-dessus", "Cím és előadó a szöveg felett",
                "歌詞の上にタイトルとアーティスト", "歌詞上方顯示歌名與歌手");
        Nv105T.p("pj122_tag_hint", "Small text after the artist (optional)", "Teks kecil setelah nama artis (opsional)", "Petit texte après l'artiste (facultatif)",
                "Kis szöveg az előadó után (nem kötelező)", "アーティスト名の後の小さな文字（任意）", "歌手後的小字（選填）");
        Nv105T.p("pj122_align", "Alignment", "Rata", "Alignement", "Igazítás", "配置", "對齊");
        Nv105T.p("pj122_al_l", "Left", "Kiri", "Gauche", "Bal", "左", "靠左");
        Nv105T.p("pj122_al_c", "Centre", "Tengah", "Centre", "Közép", "中央", "置中");
        Nv105T.p("pj122_al_r", "Right", "Kanan", "Droite", "Jobb", "右", "靠右");
        Nv105T.p("pj122_tw", "Text box width", "Lebar kotak teks", "Largeur du bloc", "Szövegdoboz szélessége", "テキスト幅", "文字框寬度");
        Nv105T.p("pj122_ts", "Text size", "Ukuran teks", "Taille du texte", "Szövegméret", "文字サイズ", "文字大小");
        Nv105T.p("pj122_layout", "Quick layout", "Tata letak cepat", "Mise en page rapide", "Gyors elrendezés", "クイックレイアウト", "快速版面");
        Nv105T.p("pj122_lay_c", "Centre", "Tengah", "Centre", "Közép", "中央", "置中");
        Nv105T.p("pj122_lay_lr", "Picture left · text right", "Gambar kiri · teks kanan", "Image à gauche · texte à droite", "Kép balra · szöveg jobbra",
                "画像は左・文字は右", "圖片左 · 文字右");
        Nv105T.p("pj122_l_lyrics", "Lyrics", "Lirik", "Paroles", "Dalszöveg", "歌詞", "歌詞");
        Nv105T.p("pj122_hint_target", "Pick a layer here, then drag / pinch anywhere on the preview — it moves the chosen layer. Nothing picked = the lyrics move. Tap the chosen one again to unpick.",
                "Pilih lapisan di sini, lalu geser / cubit di mana saja di pratinjau — yang berubah lapisan yang dipilih. Tidak ada yang dipilih = lirik yang bergerak. Ketuk lagi yang dipilih untuk membatalkan.",
                "Choisissez un calque ici, puis glissez / pincez n'importe où sur l'aperçu — c'est ce calque qui bouge. Rien de choisi = les paroles bougent. Touchez-le à nouveau pour annuler.",
                "Válassz itt egy réteget, majd húzd / csippentsd bárhol az előnézeten — a kiválasztott réteg mozog. Ha nincs kiválasztva, a dalszöveg mozog. Koppints újra a kijelölés megszüntetéséhez.",
                "ここでレイヤーを選び、プレビューのどこでもドラッグ／ピンチすると選んだレイヤーが動きます。未選択なら歌詞が動きます。もう一度タップで選択解除。",
                "在這裡選擇圖層，然後在預覽任意位置拖曳／雙指縮放，移動的是所選圖層。未選擇時移動歌詞。再點一次可取消選擇。");
        Nv105T.p("pj122_lay_tb", "Picture top · text bottom", "Gambar atas · teks bawah", "Image en haut · texte en bas", "Kép fent · szöveg lent",
                "画像は上・文字は下", "圖片上 · 文字下");
        // 1.01 vc38 task 3: merged Video
        Nv105T.p("vd138_title", "Video", "Video", "Vidéo", "Videó", "動画", "影片");
        // vd138_look_lv: kept only for the Galeri Template card label of old shared templates (Nv138Gal, coordinator)
        Nv105T.p("vd138_look_lv", "Lyrics", "Lirik", "Paroles", "Dalszöveg", "歌詞", "歌詞");
        Nv105T.p("vd138_look_pv", "Playlist", "Daftar putar", "Playlist", "Lejátszási lista", "プレイリスト", "播放清單");
        Nv105T.p("vd138_add", "+ Add song / moment", "+ Tambah lagu / momen", "+ Ajouter titre / moment", "+ Dal / pillanat", "＋ 曲／瞬間を追加", "＋ 新增歌曲／片段");
        Nv105T.p("vd138_parts", "Parts (each can be any song)", "Bagian (tiap bagian boleh lagu apa saja)", "Parties (chacune peut être n'importe quel titre)",
                "Részek (bármelyik dal lehet)", "パート（どの曲でも可）", "片段（每段可用任何歌曲）");
    }


    static void init() { Nv152VtUi.init(); }

    final Nv122Pv pv = new Nv122Pv(this);
    final Nv152VtUi vt = new Nv152VtUi(this);
    final Nv156Vid vid = new Nv156Vid(this);   // r5-vid: own photo / video overlays + text layers
    /** Galeri Template layer slots of old shared templates (layers are gone since C7; kept so Nv138EdTpl still compiles / loads). */
    List<org.json.JSONObject> tplSlots;
    volatile String expTpl = "";
    LinearLayout styleBox, lyrHead, lyrNote;

    Nv122Lv(Activity a) {
        super(a);
        st.bg = Nv122LvR.BG_DARK; st.acc = 0xFF1ED760; st.ts = 1f;   // old Template defaults
    }

    /** 1.23 C7: the look argument of old callers is ignored — there is only the playlist video now. */
    Nv122Lv(Activity a, int look) { this(a); }

    String title() { return t("vd138_title"); }
    @Override String projType() { return Nv132Proj.T_VID; }
    long maxTotal() { return Nv297ProjPure.MAX_TOTAL_MS; }   // 297 (Nova): proyek maks 10 menit (dulu 3)
    long minLen() { return 5000; }
    int maxClips() { return Nv152VtPure.maxParts(st.tp.id); }   // 5, Profil 10 (C24)
    long defLen() { return Nv152Tpl.CD.equals(st.tp.id) ? 16000 : Nv152Tpl.VIZ.equals(st.tp.id) ? 60000 : 20000; }   // r7-tmpl CD ~16 s/slot; r7-viz ~60 s segment
    String addKey() { return "vd138_add"; }
    String clipsKey() { return "vd138_parts"; }
    @Override String exportName() { return "NovarioN " + (expTpl.length() > 0 ? Nv152VtUi.name(expTpl) : t("pj122_pv")); }
    @Override void export() { expTpl = st.tp.on() ? st.tp.id : ""; vid.snapExport(); /* r5-vid */ super.export(); }

    @Override void extraState(org.json.JSONObject j) throws Exception { j.put("look", 1); vid.put(j); /* r5-vid */ }
    @Override void extraRestore(org.json.JSONObject j) throws Exception { vt.enforce(); vt.force = true; vid.undoRestore(j); /* r5-vid */ }
    @Override boolean projEmpty() { return super.projEmpty() && vid.ls.isEmpty(); }   // r5-vid
    @Override void afterShowRestore() { super.afterShowRestore(); vid.afterShow(); }   // r5-vid
    @Override View tracksView() { return vid.tracksView(tl); }   // r5-vid: timeline + layer action strip
    @Override Nv121Audio.Pcm withOverlays(android.content.Context ac, Nv121Audio.Pcm p, java.util.concurrent.atomic.AtomicBoolean cx) throws Exception { return vid.withOverlays(ac, p, cx); }   // r5-vid
    @Override void exportDone() { vid.exportDone(); }   // r5-vid

    /**
     * 1.23 C7 migration: an old Lyrics-style project (look 0, or any photo / video layers) opens as playlist video.
     * Its layers / free lyric layout are dropped from the editor and projId is cleared so "Simpan" writes a NEW project —
     * the original saved project is never overwritten. Parts beyond the limit (5, Profil 10) are left out the same way.
     */
    @Override void restore(org.json.JSONObject j) throws Exception {
        int look = j.optInt("look", 1);
        org.json.JSONArray cs = j.optJSONArray("clips");
        int nIn = cs == null ? 0 : cs.length();
        super.restore(j);
        vid.restore(j);   // r5-vid: own layers (separate "vl156" key, untouched by the C7 migration below)
        vt.enforce();
        boolean hadLayers = restLayers != null && !restLayers.isEmpty();
        restLayers = new ArrayList<Nv122LvR.Layer>();
        st.layers.clear();
        boolean cut = nIn > clips.size() && nIn > maxClips();
        if (look == 0 || hadLayers) { projId = null; NvUtil.toast(t("vt152_mig")); }
        else if (cut) { projId = null; NvUtil.toast(f("vt152_mig_cut", maxClips())); }
    }

    // ------------------------------------------------------------------ controls (1.01 vc38: split into the shell's tool panels)
    void controls() {
        // ---- Template: chooser cards (Standar / Gaya Spotify / built-in templates) + Tema / Warna sorotan
        pv.controls(tTpl.panel);
        // ---- Overlay: background (Nv122Ed) / template media slots (ovTpl, Nv152VtUi)
        // ---- Teks: template texts (Standar / Gaya Spotify: a short note)
        vt.buildText(tText.panel);
        vid.buildText(tText.panel);   // r5-vid: own text layers after the template texts
        vid.buildOverlay(tOverlay.panel);   // r5-vid: photo / video overlays after Background
        vid.attach(tl);   // r5-vid: timeline lanes
        // ---- Lirik: font / colour / animation (Standar / Gaya Spotify) and, since r8-tmpl
        // (Nova 12:27), the same kind of lyric controls for every built-in template too
        LinearLayout ly = tLyric.panel;
        lyrHead = sub(ly);
        lyrHead.addView(ui.head(t("pj122_pv_lyr")));
        lyrNote = sub(ly);
        lyrNote.setVisibility(View.GONE);   // r8-tmpl: the old "template styles lyrics itself" note is gone
        styleBox = sub(ly);
        vt.buildLyricBox(ly);   // r8-tmpl
    }

    LinearLayout sub(LinearLayout col) {
        LinearLayout b = new LinearLayout(a); b.setOrientation(LinearLayout.VERTICAL);
        col.addView(b, new LinearLayout.LayoutParams(-1, -2));
        return b;
    }

    void showLyricStyle(boolean on) {
        if (styleBox == null) return;
        styleBox.setVisibility(on ? View.VISIBLE : View.GONE);
        if (vt.lyrBox != null) vt.lyrBox.setVisibility(on ? View.GONE : View.VISIBLE);   // r8-tmpl
    }

    LinearLayout.LayoutParams lpTop(int top) { LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2); l.topMargin = dp(top); return l; }

    EditText edit(String hint, String val, int lines) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setText(val);
        e.setTextColor(Nv120.on(th.card)); e.setHintTextColor(Nv120.on2(th.card));
        e.setBackground(Nv120.box(th.card, dp(12), th.line, 1));
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        if (lines <= 1) e.setSingleLine(true); else { e.setSingleLine(false); e.setMaxLines(lines); }
        return e;
    }

    static TextWatcher watch(final Nv120List.Cb<String> cb) {
        return new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
            public void onTextChanged(CharSequence s, int x, int y, int z) {}
            public void afterTextChanged(Editable e) { cb.on(e.toString()); }
        };
    }

    @Override void rebuildControls() {
        if (styleBox == null) return;
        pv.rebuild();
        styleBox.removeAllViews();
        Runnable ch = new Runnable() { public void run() { rebuildControls(); redraw(); } };
        fontRow(styleBox, ch);
        colorRow(styleBox, ch);
        animRow(styleBox, ch);
        Nv159Tmpl.buildSizeY(this, styleBox);   // r8-tmpl: lyric size / position also for Standar / Gaya Spotify
        vt.refresh();
        vid.refresh();   // r5-vid
        vt.prefetch();
        refreshAnim();
    }

    /** 1.23 vt: a built-in template sets the video size itself (note instead of the size chips). */
    @Override void rebuildRatio() {
        if (st.tp.on()) {
            ratioRow.removeAllViews();
            ratioRow.addView(ui.note(f("vt152_ratio_lock", Nv122LvR.St.RN[Math.max(0, Math.min(Nv122LvR.St.RN.length - 1, st.ratio))])));
            return;
        }
        super.rebuildRatio();
    }

    // the playlist look's theme chips follow the background (old Template behaviour)
    @Override void rebuildBg() { super.rebuildBg(); pv.rebuild(); }

    // ------------------------------------------------------------------ timeline labels
    @Override String[] textLabels() {
        if (st.tp.on()) return vt.textLabels();
        return new String[]{t("pj122_l_lyrics")};
    }

    @Override String[] overlayLabels() {
        if (st.tp.on()) return vt.overlayLabels();
        return super.overlayLabels();
    }

    @Override void releaseExtra() { pv.release(); vt.release(); vid.release(); /* r5-vid */ }

    // ------------------------------------------------------------------ drawing
    void drawUnder(Canvas c, int W, int H, long T) { if (st.tp.on()) return; pv.drawUnder(c, W, H, T); }

    void drawOver(Canvas c, int W, int H, long T) {
        vid.prepare(W, H, T);   // r5-vid
        if (st.tp.on()) { vt.drawOver(c, W, H, T); vid.drawPreview(c, W, H, T, Nv156VidR.P_ALL); return; }   // 1.23: built-in template paints the whole frame
        vid.drawPreview(c, W, H, T, Nv156VidR.P_BACK);   // r5-vid
        pv.drawOver(c, W, H, T);
        vid.drawPreview(c, W, H, T, Nv156VidR.P_FRONT);   // r5-vid
    }

    @Override List<Nv131Anim.Target> animTargets() {
        if (st.tp.on()) return new ArrayList<Nv131Anim.Target>();
        return pv.animTargets();
    }

    @Override void onMix(Nv121Audio.Pcm p, String key) { vt.onMix(p, key); }
    @Override boolean bgAllowed() { return !st.tp.on(); }

    // 1.22c task 6 touch handling belonged to the deleted Lyrics style; the playlist video has nothing to drag
    boolean touchOver(View v, MotionEvent e) { return vid.touch(v, e); }   // r5-vid: own layers (drag / pinch / rotate)

    /** Still used by the Poster editor (pinch maths). */
    static float dist(MotionEvent e) { float x = e.getX(0) - e.getX(1), y = e.getY(0) - e.getY(1); return (float) Math.sqrt(x * x + y * y); }
    static float angle(MotionEvent e) { return (float) Math.toDegrees(Math.atan2(e.getY(1) - e.getY(0), e.getX(1) - e.getX(0))); }

    // ------------------------------------------------------------------ export
    Nv121Export.Frame exportUnder(final Nv122LvR.St s, final List<Nv122.Clip> cl, final int W, final int H) { return Nv122Pv.exportUnder(s, cl, W, H); }
    Nv121Export.Frame exportOver(final Nv122LvR.St s, final List<Nv122.Clip> cl, final int W, final int H) { return vid.wrap(Nv122Pv.exportOver(s, cl, W, H), false, cl, W, H); }   // r5-vid
    @Override List<Nv121Export.VL> exportLayers(Nv122LvR.St s, int W, int H) { return new ArrayList<Nv121Export.VL>(); }
    @Override Nv121Export.Frame exportTpl(Nv122LvR.St s, List<Nv122.Clip> cl, int W, int H, long len, Nv121Audio.Pcm pcm, java.util.concurrent.atomic.AtomicBoolean cx) {
        return vid.wrap(vt.exportFrame(s, cl, W, H, len, pcm, cx), true, cl, W, H);   // r5-vid
    }
}
