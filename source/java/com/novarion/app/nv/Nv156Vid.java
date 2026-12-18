package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.SurfaceTexture;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN 1.23 r5 (worker vid), items 7+10 and 8: timed layers of the merged "Video" editor (Nv122Lv).
 *  - Overlay: "Tambah foto / video" = free photo / video overlays (no cap), each on its own timeline lane: trim handles,
 *    drag in time, duration label; preview drag / pinch-scale / rotate; Bagi ][ (part 2 continues the source time),
 *    Volume (video sound mixed into preview + export), Duplikat, Hapus, opacity, order.
 *  - Teks (Nova chose A): own text layers ("+ Tambah teks", presets Judul lagu / Artis / Sedang diputar / Tanggal /
 *    caption kosong) with style controls that exist ONLY for the selected text layer and change only it (never the lyrics),
 *    animations in / out (Pudar, Ketik, Pop, Geser), own lane with start - end.
 * One shared list = one z-order (overlays below texts by default). Saved as "vl156" in the project JSON (optional key);
 * undo snapshots carry it too. Preview + export use the same renderer (Nv156VidR), time-based and resolution-independent.
 */
final class Nv156Vid {
    static final String TAG = "Nv156Vid";

    static {
        Nv105T.p("vid156_ov_head", "Photo & video overlays", "Overlay foto & video", "Superpositions photo et vidéo", "Fotó- és videórátétek", "写真・動画オーバーレイ", "相片與影片疊加");
        Nv105T.p("vid156_ov_note", "Add photos or videos on top of the video. Set when they show on the timeline; drag / pinch / rotate them on the preview.",
                "Tambahkan foto atau video di atas video. Atur kapan tampil di timeline; geser / cubit / putar di pratinjau.",
                "Ajoutez des photos ou vidéos par-dessus la vidéo. Réglez leur moment dans la timeline ; déplacez / pincez / pivotez-les sur l'aperçu.",
                "Adj fotókat vagy videókat a videó fölé. Az idősávon állítsd be, mikor látszanak; az előnézeten húzd / csippentsd / forgasd őket.",
                "動画の上に写真や動画を重ねます。表示するタイミングはタイムラインで設定し、プレビューでドラッグ／ピンチ／回転できます。",
                "在影片上疊加相片或影片。在時間軸設定顯示時間，在預覽上拖曳／雙指縮放／旋轉。");
        Nv105T.p("vid156_add_photo", "Photo", "Foto", "Photo", "Fotó", "写真", "相片");
        Nv105T.p("vid156_add_video", "Video", "Video", "Vidéo", "Videó", "動画", "影片");
        Nv105T.p("vid156_tx_head", "My texts", "Teks saya", "Mes textes", "Saját szövegek", "マイテキスト", "我的文字");
        Nv105T.p("vid156_tx_note", "Style settings appear for the selected text and change only that text — the lyrics stay as they are.",
                "Pengaturan gaya muncul untuk teks yang dipilih dan hanya mengubah teks itu — lirik tidak berubah.",
                "Les réglages de style s'affichent pour le texte choisi et ne modifient que lui — les paroles ne changent pas.",
                "A stílusbeállítások a kiválasztott szövegnél jelennek meg, és csak azt módosítják — a dalszöveg nem változik.",
                "スタイル設定は選んだテキストにだけ表示され、そのテキストだけが変わります（歌詞は変わりません）。",
                "樣式設定只會在所選文字出現，也只會改變該文字，歌詞不受影響。");
        Nv105T.p("vid156_tx_add", "Add text", "Tambah teks", "Ajouter du texte", "Szöveg hozzáadása", "テキストを追加", "新增文字");
        Nv105T.p("vid156_pre", "Quick add", "Tambah cepat", "Ajout rapide", "Gyors hozzáadás", "クイック追加", "快速新增");
        Nv105T.p("vid156_pre_title", "Song title", "Judul lagu", "Titre", "Dal címe", "曲名", "歌名");
        Nv105T.p("vid156_pre_artist", "Artist", "Artis", "Artiste", "Előadó", "アーティスト", "歌手");
        Nv105T.p("vid156_pre_now", "Now playing", "Sedang diputar", "En cours de lecture", "Most szól", "再生中", "正在播放");
        Nv105T.p("vid156_pre_date", "Date", "Tanggal", "Date", "Dátum", "日付", "日期");
        Nv105T.p("vid156_pre_cap", "Empty caption", "Caption kosong", "Légende vide", "Üres felirat", "空のキャプション", "空白說明");
        Nv105T.p("vid156_now_fmt", "Now playing: %1$s", "Sedang diputar: %1$s", "En cours : %1$s", "Most szól: %1$s", "再生中：%1$s", "正在播放：%1$s");
        Nv105T.p("vid156_now_fmt2", "Now playing: %1$s — %2$s", "Sedang diputar: %1$s — %2$s", "En cours : %1$s — %2$s", "Most szól: %1$s — %2$s", "再生中：%1$s — %2$s", "正在播放：%1$s — %2$s");
        Nv105T.p("vid156_tx_hint", "Type your text…", "Ketik teks…", "Saisissez le texte…", "Írd be a szöveget…", "テキストを入力…", "輸入文字…");
        Nv105T.p("vid156_tx_auto", "Filled in automatically from the song playing at that moment", "Diisi otomatis dari lagu yang sedang diputar saat itu",
                "Rempli automatiquement avec le titre en cours à ce moment", "Automatikusan kitöltve az éppen szóló dal alapján", "その時に流れている曲から自動で入力されます", "依當下播放的歌曲自動填入");
        Nv105T.p("vid156_tx_free", "Change to my own text", "Ubah jadi teks sendiri", "Remplacer par mon texte", "Saját szövegre cserélés", "自分のテキストに変更", "改為自訂文字");
        Nv105T.p("vid156_l_photo", "Photo %1$d", "Foto %1$d", "Photo %1$d", "%1$d. fotó", "写真 %1$d", "相片 %1$d");
        Nv105T.p("vid156_l_video", "Video %1$d", "Video %1$d", "Vidéo %1$d", "%1$d. videó", "動画 %1$d", "影片 %1$d");
        Nv105T.p("vid156_l_text", "Text %1$d", "Teks %1$d", "Texte %1$d", "%1$d. szöveg", "テキスト %1$d", "文字 %1$d");
        Nv105T.p("vid156_range", "Shows %1$s – %2$s (%3$s)", "Tampil %1$s – %2$s (%3$s)", "Affiché %1$s – %2$s (%3$s)", "Látható: %1$s – %2$s (%3$s)", "表示 %1$s – %2$s（%3$s）", "顯示 %1$s – %2$s（%3$s）");
        Nv105T.p("vid156_opacity", "Opacity %1$d%%", "Opasitas %1$d%%", "Opacité %1$d%%", "Átlátszatlanság %1$d%%", "不透明度 %1$d%%", "不透明度 %1$d%%");
        Nv105T.p("vid156_opacity_s", "Opacity", "Opasitas", "Opacité", "Átlátszatlanság", "不透明度", "不透明度");
        Nv105T.p("vid156_size", "Size", "Ukuran", "Taille", "Méret", "サイズ", "大小");
        Nv105T.p("vid156_font", "Font", "Font", "Police", "Betűtípus", "フォント", "字型");
        Nv105T.p("vid156_font_def", "Default", "Default", "Par défaut", "Alapértelmezett", "標準", "預設");
        Nv105T.p("vid156_color", "Colour", "Warna", "Couleur", "Szín", "色", "顏色");
        Nv105T.p("vid156_align", "Alignment", "Rata", "Alignement", "Igazítás", "配置", "對齊");
        Nv105T.p("vid156_a_left", "Left", "Kiri", "Gauche", "Balra", "左", "靠左");
        Nv105T.p("vid156_a_center", "Centre", "Tengah", "Centre", "Középre", "中央", "置中");
        Nv105T.p("vid156_a_right", "Right", "Kanan", "Droite", "Jobbra", "右", "靠右");
        Nv105T.p("vid156_look", "Look", "Tampilan", "Apparence", "Megjelenés", "見た目", "外觀");
        Nv105T.p("vid156_outline", "Outline", "Garis tepi", "Contour", "Körvonal", "縁取り", "外框");
        Nv105T.p("vid156_ol_w", "Outline thickness %1$d", "Ketebalan garis %1$d", "Épaisseur du contour %1$d", "Körvonal vastagsága %1$d", "縁取りの太さ %1$d", "外框粗細 %1$d");
        Nv105T.p("vid156_shadow", "Shadow", "Bayangan", "Ombre", "Árnyék", "影", "陰影");
        Nv105T.p("vid156_glow", "Glow", "Pendar", "Halo", "Ragyogás", "グロー", "光暈");
        Nv105T.p("vid156_box", "Background box", "Kotak latar", "Fond encadré", "Háttérdoboz", "背景ボックス", "背景框");
        Nv105T.p("vid156_box_op", "Box opacity %1$d%%", "Opasitas kotak %1$d%%", "Opacité du fond %1$d%%", "Doboz átlátszatlansága %1$d%%", "ボックスの不透明度 %1$d%%", "背景框不透明度 %1$d%%");
        Nv105T.p("vid156_ol_c", "Outline colour", "Warna garis tepi", "Couleur du contour", "Körvonal színe", "縁取りの色", "外框顏色");
        Nv105T.p("vid156_gl_c", "Glow colour", "Warna pendar", "Couleur du halo", "Ragyogás színe", "グローの色", "光暈顏色");
        Nv105T.p("vid156_box_c", "Box colour", "Warna kotak", "Couleur du fond", "Doboz színe", "ボックスの色", "背景框顏色");
        Nv105T.p("vid156_anim_in", "Animation in", "Animasi masuk", "Animation d'entrée", "Belépő animáció", "登場アニメーション", "進場動畫");
        Nv105T.p("vid156_anim_out", "Animation out", "Animasi keluar", "Animation de sortie", "Kilépő animáció", "退場アニメーション", "退場動畫");
        Nv105T.p("vid156_an_none", "None", "Tidak ada", "Aucune", "Nincs", "なし", "無");
        Nv105T.p("vid156_an_fade", "Fade", "Pudar", "Fondu", "Áttűnés", "フェード", "淡入淡出");
        Nv105T.p("vid156_an_type", "Typewriter", "Ketik", "Machine à écrire", "Írógép", "タイプ", "打字");
        Nv105T.p("vid156_an_pop", "Pop", "Pop", "Pop", "Pop", "ポップ", "彈出");
        Nv105T.p("vid156_an_slide", "Slide", "Geser", "Glissement", "Csúszás", "スライド", "滑動");
        Nv105T.p("vid156_pos", "Position", "Posisi", "Position", "Elhelyezés", "位置", "位置");
        Nv105T.p("vid156_front", "In front of the lyrics", "Di depan lirik", "Devant les paroles", "A dalszöveg előtt", "歌詞の前", "在歌詞前方");
        Nv105T.p("vid156_back", "Behind the lyrics", "Di belakang lirik", "Derrière les paroles", "A dalszöveg mögött", "歌詞の後ろ", "在歌詞後方");
        Nv105T.p("vid156_split", "Split", "Bagi", "Scinder", "Kettévágás", "分割", "分割");
        Nv105T.p("vid156_dup", "Duplicate", "Duplikat", "Dupliquer", "Másolat", "複製", "複製");
        Nv105T.p("vid156_up", "Forward", "Maju", "Avancer", "Előre", "前面へ", "上移一層");
        Nv105T.p("vid156_down", "Backward", "Mundur", "Reculer", "Hátra", "背面へ", "下移一層");
        Nv105T.p("vid156_del", "Delete", "Hapus", "Supprimer", "Törlés", "削除", "刪除");
        Nv105T.p("vid186_replace_photo", "Replace photo", "Ganti foto", "Remplacer la photo", "Fotó cseréje", "写真を差し替え", "更換相片");
        Nv105T.p("vid186_replace_video", "Replace video", "Ganti video", "Remplacer la vidéo", "Videó cseréje", "動画を差し替え", "更換影片");
        Nv105T.p("vid187_crop", "Crop", "Crop", "Recadrer", "Vágás", "クロップ", "裁切");
        Nv105T.p("vid187_crop_zoom", "Crop zoom %1$d%%", "Zoom crop %1$d%%", "Zoom recadrage %1$d%%", "Vágás zoom %1$d%%", "クロップズーム %1$d%%", "裁切縮放 %1$d%%");
        Nv105T.p("vid187_crop_x", "Shift left/right", "Geser kiri/kanan", "Décaler gauche/droite", "Eltolás balra/jobbra", "左右に移動", "左右移動");
        Nv105T.p("vid187_crop_y", "Shift up/down", "Geser atas/bawah", "Décaler haut/bas", "Eltolás fel/le", "上下に移動", "上下移動");
        Nv105T.p("vid186_replaced", "Slot replaced", "Slot diganti", "Emplacement remplacé", "Hely cserélve", "スロットを差し替えました", "插槽已更換");
        Nv105T.p("vid156_vol", "Volume", "Volume", "Volume", "Hangerő", "音量", "音量");
        Nv105T.p("vid156_edit", "Edit", "Edit", "Modifier", "Szerkesztés", "編集", "編輯");
        Nv105T.p("vid156_add_ov", "Add overlay", "Tambahkan overlay", "Ajouter une superposition", "Rátét hozzáadása", "オーバーレイを追加", "新增疊加");
        Nv105T.p("vid156_done", "Done", "Selesai", "OK", "Kész", "完了", "完成");
        Nv105T.p("vid156_split_no", "Move the playhead inside the layer (not at its edge) to split it", "Pindahkan playhead ke dalam lapisan (bukan di ujungnya) untuk membagi",
                "Placez la tête de lecture à l'intérieur du calque (pas au bord) pour le scinder", "Vidd a lejátszófejet a réteg belsejébe (ne a szélére) a kettévágáshoz",
                "分割するには再生ヘッドをレイヤーの内側（端以外）に移動してください", "請將播放頭移到圖層內部（非邊緣）再分割");
        Nv105T.p("vid156_many", "Many video overlays can make the preview and export slower", "Banyak video overlay bisa membuat pratinjau dan ekspor lebih lambat",
                "Beaucoup de vidéos superposées peuvent ralentir l'aperçu et l'export", "Sok videórátét lassíthatja az előnézetet és az exportálást",
                "動画オーバーレイが多いとプレビューや書き出しが遅くなることがあります", "疊加影片太多可能會讓預覽與匯出變慢");
        Nv105T.p("vid156_load_fail", "This file can't be opened", "File ini tidak bisa dibuka", "Impossible d'ouvrir ce fichier", "Ez a fájl nem nyitható meg", "このファイルは開けません", "無法開啟此檔案");
        Nv105T.p("vid156_muted", "muted", "dibisukan", "muet", "némítva", "ミュート", "已靜音");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    final Nv122Lv e;
    final List<Nv156VidLay> ls = new ArrayList<Nv156VidLay>();
    /** Every layer object seen so far by id: undo / redo gives back the same object (bitmap / player stay loaded). */
    final Map<Integer, Nv156VidLay> pool = new HashMap<Integer, Nv156VidLay>();
    int selId = -1, nextId = 1;
    int cropId = -1;   // r31: slot whose Crop sliders are open (templateviral-style)
    final Nv156VidR pr = new Nv156VidR();
    LinearLayout ovSec, txSec, tracks, strip; HorizontalScrollView stripSc;
    final Map<Integer, View> cards = new HashMap<Integer, View>();
    Nv156VidTl tlv;
    volatile List<Nv156VidLay> exp;
    volatile Nv156VidDec.Pool expPool;

    Nv156Vid(Nv122Lv e) { this.e = e; }

    int dp(float v) { return e.dp(v); }
    Nv156VidLay sel() { for (Nv156VidLay l : ls) if (l.id == selId) return l; return null; }
    int index(Nv156VidLay l) { return ls.indexOf(l); }
    long span() { return Math.max(0, e.playLen()); }
    long T() { return e.nowT(); }

    // ------------------------------------------------------------------ song info at T (auto texts)
    static Nv122.Clip clipAtT(List<Nv122.Clip> cl, long T) {
        if (cl == null || cl.isEmpty()) return null;
        int k = Nv122.clipAt(cl, Math.max(0, T));
        return k >= 0 && k < cl.size() ? cl.get(k) : null;
    }

    final Nv156VidR.Ctx pctx = new Nv156VidR.Ctx() {
        public String title(long T) { Nv122.Clip c = clipAtT(e.clips, T); return c == null ? null : c.s.title; }
        public String artist(long T) { Nv122.Clip c = clipAtT(e.clips, T); return c == null ? null : c.s.artist; }
        public Bitmap frame(Nv156VidLay l, long src) { Pv p = pvs.get(l.id); return p == null ? null : p.frame(); }
    };

    String label(Nv156VidLay l, int k) {
        if (l.text()) {
            String s = Nv156VidR.resolve(l, pctx, l.t0).replace('\n', ' ').trim();
            return s.length() > 0 ? s : f("vid156_l_text", k);
        }
        int n = 0;
        for (Nv156VidLay x : ls) { if (x.kind == l.kind) n++; if (x == l) break; }
        String s = f(l.video() ? "vid156_l_video" : "vid156_l_photo", n);
        if (l.video() && l.mute) s += " \u00b7 " + t("vid156_muted");
        return s;
    }

    // ================================================================== panels
    /** Overlay panel: own section after the Background section (Nv122Ed bgBox). */
    void buildOverlay(LinearLayout col) {
        ovSec = new LinearLayout(e.a); ovSec.setOrientation(LinearLayout.VERTICAL);
        col.addView(ovSec, new LinearLayout.LayoutParams(-1, -2));
    }

    /** Teks panel: own section after the template texts (Nv152VtUi txBox). */
    void buildText(LinearLayout col) {
        txSec = new LinearLayout(e.a); txSec.setOrientation(LinearLayout.VERTICAL);
        col.addView(txSec, new LinearLayout.LayoutParams(-1, -2));
    }

    /** Timeline lanes (Nv138EdTl) — called once the timeline exists. */
    void attach(Nv138EdTl tl) {
        if (tl == null) return;
        tlv = new Nv156VidTl(this, tl);
        tl.vl = tlv;
    }

    /** Called from Nv122Lv.rebuildControls (undo, template switch …). */
    void refresh() { rebuildPanels(); refreshStrip(); }

    void rebuildPanels() {
        if (ovSec == null || txSec == null) return;
        cards.clear();
        Nv122Ui ui = e.ui;
        // ---- overlays
        ovSec.removeAllViews();
        ovSec.addView(ui.head(t("vid156_ov_head")));
        ovSec.addView(ui.note(t("vid156_ov_note")));
        LinearLayout r = ui.row(ovSec);
        ui.chip(r, "+  " + t("vid156_add_photo"), false, new View.OnClickListener() { public void onClick(View v) { addMedia(false); } });
        ui.chip(r, "+  " + t("vid156_add_video"), false, new View.OnClickListener() { public void onClick(View v) { addMedia(true); } });
        int k = 0;
        for (Nv156VidLay l : ls) if (!l.text()) { k++; card(ovSec, l, k); }
        // ---- texts
        txSec.removeAllViews();
        txSec.addView(ui.head(t("vid156_tx_head")));
        txSec.addView(ui.note(t("vid156_tx_note")));
        TextView add = ui.button("+  " + t("vid156_tx_add"), false);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, dp(44)); al.topMargin = dp(4);
        txSec.addView(add, al);
        add.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { addText(0); } });
        txSec.addView(ui.note(t("vid156_pre")));
        LinearLayout pr0 = ui.row(txSec);
        final String[] pk = {"vid156_pre_title", "vid156_pre_artist", "vid156_pre_now", "vid156_pre_date", "vid156_pre_cap"};
        for (int i = 0; i < pk.length; i++) {
            final int fi = i + 1;
            ui.chip(pr0, t(pk[i]), false, new View.OnClickListener() { public void onClick(View v) { addText(fi); } });
        }
        k = 0;
        for (Nv156VidLay l : ls) if (l.text()) { k++; card(txSec, l, k); }
    }

    void card(LinearLayout col, final Nv156VidLay l, int k) {
        final boolean on = l.id == selId;
        final Nv120.Th th = e.th;
        LinearLayout box = new LinearLayout(e.a); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(10), dp(8), dp(10), dp(8));
        box.setBackground(Nv120.box(on ? Nv120.mix(th.card, th.acc | 0xFF000000, 0.12f) : th.card, dp(14), on ? (th.acc | 0xFF000000) : th.line, on ? dp(2) : 1));
        LinearLayout head = new LinearLayout(e.a); head.setGravity(Gravity.CENTER_VERTICAL);
        if (!l.text() && l.bmp != null && !l.bmp.isRecycled()) {
            ImageView iv = new ImageView(e.a);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(l.bmp);
            head.addView(iv, new LinearLayout.LayoutParams(dp(40), dp(40)));
        } else {
            TextView tg = Nv120.one(e.a, l.text() ? "T" : l.video() ? "\u25B6" : "\u25A3", 16, th.fg, true);
            tg.setGravity(Gravity.CENTER);
            tg.setBackground(Nv120.box(th.card2, dp(8), 0, 0));
            head.addView(tg, new LinearLayout.LayoutParams(dp(40), dp(40)));
        }
        LinearLayout tc = new LinearLayout(e.a); tc.setOrientation(LinearLayout.VERTICAL);
        tc.addView(Nv120.one(e.a, label(l, k), 14, Nv120.on(th.card), true));
        tc.addView(Nv120.one(e.a, f("vid156_range", Nv138EdTl.mmss(l.t0), Nv138EdTl.mmss(l.t1), Nv156VidPure.dur(l.len())), 12, Nv120.on2(th.card), false));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(10);
        head.addView(tc, tl);
        box.addView(head);
        head.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { select(on ? null : l, true); } });
        if (on) {
            LinearLayout ed = new LinearLayout(e.a); ed.setOrientation(LinearLayout.VERTICAL);
            box.addView(ed, new LinearLayout.LayoutParams(-1, -2));
            if (l.text()) textEditor(ed, l); else mediaEditor(ed, l);
            actions(ed, l);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(8);
        col.addView(box, lp);
        cards.put(l.id, box);
    }

    /** Re-draws after a style change of the selected layer (no panel rebuild: seek bars keep their touch). */
    void styled() { e.redraw(); }
    /** A chip changed something visible in the editor itself: rebuild the panels (keeps the scroll position). */
    void restyle() { rebuildPanels(); e.redraw(); }

    void mediaEditor(LinearLayout ed, final Nv156VidLay l) {
        Nv122Ui ui = e.ui;
        opacityRow(ed, l);
        if (l.video()) {
            ed.addView(ui.head(t("vid156_vol")));
            e.videoSoundRow(ed, l.mute, l.vol, new Nv120List.Cb<Boolean>() { public void on(Boolean m) { l.mute = m; restyle(); } },
                    new Nv120List.Cb<Integer>() { public void on(Integer v) { l.vol = v; styled(); } });
        }
        ed.addView(ui.head(t("vid156_look")));
        LinearLayout r = ui.row(ed);
        ui.chip(r, t("vid156_glow"), l.glow, new View.OnClickListener() { public void onClick(View v) { l.glow = !l.glow; restyle(); } });
        ui.chip(r, t("vid156_outline"), l.outline, new View.OnClickListener() { public void onClick(View v) { l.outline = !l.outline; restyle(); } });
        animRows(ed, l);
        posRow(ed, l);
    }

    void opacityRow(LinearLayout ed, final Nv156VidLay l) {
        final TextView ol = e.ui.note(f("vid156_opacity", Math.round(l.op * 100)));
        ed.addView(ol);
        ed.addView(e.ui.seek(Math.round(l.op * 100), new Nv120List.Cb<Integer>() { public void on(Integer v) {
            l.op = Math.max(5, v) / 100f; ol.setText(f("vid156_opacity", Math.round(l.op * 100))); styled();
        }}), new LinearLayout.LayoutParams(-1, dp(36)));
    }

    void posRow(LinearLayout ed, final Nv156VidLay l) {
        if (e.st.tp.on()) return;   // built-in templates paint the whole frame: layers are always in front
        ed.addView(e.ui.head(t("vid156_pos")));
        LinearLayout r = e.ui.row(ed);
        e.ui.chip(r, t("vid156_front"), !l.bk, new View.OnClickListener() { public void onClick(View v) { l.bk = false; restyle(); } });
        e.ui.chip(r, t("vid156_back"), l.bk, new View.OnClickListener() { public void onClick(View v) { l.bk = true; restyle(); } });
    }

    void animRows(LinearLayout ed, final Nv156VidLay l) {
        final String[] k = {"vid156_an_none", "vid156_an_fade", "vid156_an_type", "vid156_an_pop", "vid156_an_slide"};
        for (int pass = 0; pass < 2; pass++) {
            final boolean in = pass == 0;
            ed.addView(e.ui.head(t(in ? "vid156_anim_in" : "vid156_anim_out")));
            LinearLayout r = e.ui.row(ed);
            for (int i = 0; i < k.length; i++) {
                if (i == Nv156VidPure.A_TYPE && (!l.text() || !in)) continue;   // Ketik = text, entrance only
                final int fi = i;
                e.ui.chip(r, t(k[i]), (in ? l.ain : l.aout) == i, new View.OnClickListener() { public void onClick(View v) {
                    if (in) l.ain = fi; else l.aout = fi; restyle();
                }});
            }
        }
    }

    static int sizeToSeek(float s, boolean text) {
        double lo = text ? 0.3 : 0.05, k = text ? 20 : 60;
        return (int) Math.round(Math.max(0, Math.min(100, Math.log(Math.max(lo, s) / lo) / Math.log(k) * 100)));
    }
    static float seekToSize(int v, boolean text) {
        double lo = text ? 0.3 : 0.05, k = text ? 20 : 60;
        return (float) (lo * Math.pow(k, v / 100.0));
    }

    void textEditor(LinearLayout ed, final Nv156VidLay l) {
        final Nv122Ui ui = e.ui; final Nv120.Th th = e.th;
        if (l.auto == Nv156VidLay.AUTO_NONE) {
            final EditText et = new EditText(e.a);
            et.setHint(t("vid156_tx_hint"));
            et.setText(l.tx);
            et.setTextColor(Nv120.on(th.card)); et.setHintTextColor(Nv120.on2(th.card));
            et.setBackground(Nv120.box(th.card2, dp(12), th.line, 1));
            et.setPadding(dp(12), dp(10), dp(12), dp(10));
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            et.setSingleLine(false); et.setMaxLines(4);
            et.addTextChangedListener(Nv122Lv.watch(new Nv120List.Cb<String>() { public void on(String s) {
                l.tx = s; e.redrawOnly(); if (e.tl != null) e.tl.invalidate(); e.dirty();
            }}));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(8);
            ed.addView(et, lp);
        } else {
            ed.addView(ui.note(t("vid156_tx_auto")));
            LinearLayout r = ui.row(ed);
            ui.chip(r, t("vid156_tx_free"), false, new View.OnClickListener() { public void onClick(View v) {
                l.tx = Nv156VidR.resolve(l, pctx, Math.max(l.t0, Math.min(l.t1 - 1, T()))); l.auto = Nv156VidLay.AUTO_NONE; restyle();
            }});
        }
        // font
        ed.addView(ui.head(t("vid156_font")));
        LinearLayout fr = ui.row(ed);
        for (int i = -1; i < Nv122Font.N; i++) {
            final int fi = i;
            TextView c = ui.chip(fr, i < 0 ? t("vid156_font_def") : Nv122Font.NAMES[i], l.font == i, new View.OnClickListener() { public void onClick(View v) { l.font = fi; restyle(); } });
            try { c.setTypeface(i < 0 ? android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD) : Nv122Font.ui(i)); } catch (Throwable ignored) {}
        }
        // size
        ed.addView(ui.head(t("vid156_size")));
        ed.addView(ui.seek(sizeToSeek(l.s, true), new Nv120List.Cb<Integer>() { public void on(Integer v) { l.s = seekToSize(v, true); styled(); } }),
                new LinearLayout.LayoutParams(-1, dp(36)));
        // colour
        ed.addView(ui.head(t("vid156_color")));
        LinearLayout cr = ui.row(ed);
        ui.swatches(cr, swatchCols(), l.color, new Nv120List.Cb<Integer>() { public void on(Integer c) { l.color = c; restyle(); } });
        ui.customColor(ed, l.color, new Nv120List.Cb<Integer>() { public void on(Integer c) { l.color = c; styled(); } });
        // alignment
        ed.addView(ui.head(t("vid156_align")));
        LinearLayout ar = ui.row(ed);
        final String[] ak = {"vid156_a_left", "vid156_a_center", "vid156_a_right"};
        for (int i = 0; i < 3; i++) { final int fi = i; ui.chip(ar, t(ak[i]), l.align == i, new View.OnClickListener() { public void onClick(View v) { l.align = fi; restyle(); } }); }
        // outline / shadow / glow / box
        ed.addView(ui.head(t("vid156_look")));
        LinearLayout lr = ui.row(ed);
        ui.chip(lr, t("vid156_outline"), l.ol, new View.OnClickListener() { public void onClick(View v) { l.ol = !l.ol; restyle(); } });
        ui.chip(lr, t("vid156_shadow"), l.sh, new View.OnClickListener() { public void onClick(View v) { l.sh = !l.sh; restyle(); } });
        ui.chip(lr, t("vid156_glow"), l.gl, new View.OnClickListener() { public void onClick(View v) { l.gl = !l.gl; restyle(); } });
        ui.chip(lr, t("vid156_box"), l.box, new View.OnClickListener() { public void onClick(View v) { l.box = !l.box; restyle(); } });
        if (l.ol) {
            final TextView wl = ui.note(f("vid156_ol_w", l.olw));
            ed.addView(wl);
            ed.addView(ui.seek(l.olw, new Nv120List.Cb<Integer>() { public void on(Integer v) { l.olw = v; wl.setText(f("vid156_ol_w", v)); styled(); } }), new LinearLayout.LayoutParams(-1, dp(36)));
            ed.addView(ui.note(t("vid156_ol_c")));
            ui.swatches(ui.row(ed), swatchCols(), l.olc, new Nv120List.Cb<Integer>() { public void on(Integer c) { l.olc = c; restyle(); } });
        }
        if (l.gl) {
            ed.addView(ui.note(t("vid156_gl_c")));
            ui.swatches(ui.row(ed), swatchCols(), l.glc, new Nv120List.Cb<Integer>() { public void on(Integer c) { l.glc = c; restyle(); } });
        }
        if (l.box) {
            ed.addView(ui.note(t("vid156_box_c")));
            ui.swatches(ui.row(ed), swatchCols(), l.boxc, new Nv120List.Cb<Integer>() { public void on(Integer c) { l.boxc = c; restyle(); } });
            final TextView bl = ui.note(f("vid156_box_op", l.boxa));
            ed.addView(bl);
            ed.addView(ui.seek(l.boxa, new Nv120List.Cb<Integer>() { public void on(Integer v) { l.boxa = v; bl.setText(f("vid156_box_op", v)); styled(); } }), new LinearLayout.LayoutParams(-1, dp(36)));
        }
        opacityRow(ed, l);
        animRows(ed, l);
        posRow(ed, l);
    }

    int[] swatchCols() {
        int[] base = e.lyricColors();
        int[] o = new int[base.length + 2];
        o[0] = 0xFFFFFFFF; o[1] = 0xFF000000;
        System.arraycopy(base, 0, o, 2, base.length);
        return o;
    }

    /** Bagi / Duplikat / Maju / Mundur / Hapus under the selected layer's settings. */
    void actions(LinearLayout ed, final Nv156VidLay l) {
        if (!l.text()) {   // r30/r31: Replace + Crop on the selected slot (templateviral-style flow)
            LinearLayout rr2 = e.ui.row(ed);
            e.ui.chip(rr2, t("vid186_replace_photo"), false, new View.OnClickListener() { public void onClick(View v) { replaceMedia(l, false); } });
            e.ui.chip(rr2, t("vid186_replace_video"), false, new View.OnClickListener() { public void onClick(View v) { replaceMedia(l, true); } });
            e.ui.chip(rr2, t("vid187_crop"), cropId == l.id, new View.OnClickListener() {
                public void onClick(View v) { cropId = cropId == l.id ? -1 : l.id; restyle(); } });
            if (cropId == l.id) {
                final TextView zl = e.ui.note(f("vid187_crop_zoom", Math.round(l.crz * 100)));
                ed.addView(zl);
                ed.addView(e.ui.seek(Math.round((l.crz - 1f) / 2f * 100), new Nv120List.Cb<Integer>() {
                    public void on(Integer v) { l.crz = 1f + v / 50f; zl.setText(f("vid187_crop_zoom", Math.round(l.crz * 100))); styled(); }
                }), new LinearLayout.LayoutParams(-1, dp(36)));
                ed.addView(e.ui.note(t("vid187_crop_x")));
                ed.addView(e.ui.seek(Math.round((l.crx + 1f) * 50), new Nv120List.Cb<Integer>() {
                    public void on(Integer v) { l.crx = v / 50f - 1f; styled(); }
                }), new LinearLayout.LayoutParams(-1, dp(36)));
                ed.addView(e.ui.note(t("vid187_crop_y")));
                ed.addView(e.ui.seek(Math.round((l.cry + 1f) * 50), new Nv120List.Cb<Integer>() {
                    public void on(Integer v) { l.cry = v / 50f - 1f; styled(); }
                }), new LinearLayout.LayoutParams(-1, dp(36)));
            }
        }
        LinearLayout r = e.ui.row(ed);
        e.ui.chip(r, t("vid156_split"), false, new View.OnClickListener() { public void onClick(View v) { split(l); } });
        e.ui.chip(r, t("vid156_dup"), false, new View.OnClickListener() { public void onClick(View v) { dup(l); } });
        e.ui.chip(r, t("vid156_up"), false, new View.OnClickListener() { public void onClick(View v) { order(l, 1); } });
        e.ui.chip(r, t("vid156_down"), false, new View.OnClickListener() { public void onClick(View v) { order(l, -1); } });
        e.ui.chip(r, t("vid156_del"), false, new View.OnClickListener() { public void onClick(View v) { delete(l); } });
    }

    // ================================================================== layer operations
    void structure() {
        rebuildPanels();
        refreshStrip();
        if (e.tl != null) e.tl.invalidate();
        e.redraw();
    }

    void insert(Nv156VidLay l, int at) {
        if (l.id <= 0) l.id = nextId++;
        pool.put(l.id, l);
        ls.add(Math.max(0, Math.min(ls.size(), at)), l);
    }

    int overlayIndex() {
        boolean[] it = new boolean[ls.size()];
        for (int i = 0; i < it.length; i++) it[i] = ls.get(i).text();
        return Nv156VidPure.overlayInsert(it);
    }

    long head() { return Math.max(0, Math.min(T(), Math.max(0, span() - 1))); }

    void addMedia(final boolean video) {
        if (e.playing || e.preparing) e.stopPreview();
        Nv121Pick.pick(e.a, video ? "video/*" : "image/*", new Nv120List.Cb<Uri>() { public void on(final Uri u) {
            if (u == null) return;
            final Context ac = e.a.getApplicationContext();
            new Thread(new Runnable() { public void run() {
                Bitmap b = null; int[] sz = null; long dur = -1;
                try {
                    if (video) {
                        sz = Nv122Ui.videoSize(ac, u);
                        MediaMetadataRetriever r = new MediaMetadataRetriever();
                        try {
                            r.setDataSource(ac, u);
                            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                            dur = d == null ? -1 : Long.parseLong(d);
                            b = Nv152VtMedia.frameAt(r, Math.min(500, Math.max(0, dur / 2)), 480, false);
                        } finally { try { r.release(); } catch (Throwable ignored) {} }
                    } else b = Nv122Ui.loadPhoto(ac, u, 1600);
                } catch (Throwable x) { Log.w(TAG, "load", x); }
                final Bitmap fb = b; final int[] fsz = sz; final long fd = dur;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (e.closed) return;
                    if (video ? (fsz == null || fsz[0] <= 0 || fsz[1] <= 0 || fd <= 0) : fb == null) { NvUtil.toast(t("vid156_load_fail")); return; }
                    final Nv156VidLay l = new Nv156VidLay();
                    l.kind = video ? Nv156VidLay.K_VIDEO : Nv156VidLay.K_PHOTO;
                    l.u = u; l.bmp = fb;
                    l.iw = video ? fsz[0] : fb.getWidth(); l.ih = video ? fsz[1] : fb.getHeight();
                    if (video) { l.sd = fd; l.src = 0; }
                    l.s = l.iw >= l.ih ? 0.6f : 0.45f;
                    long[] p = Nv156VidPure.place(head(), span(), video ? Long.MAX_VALUE : Nv156VidPure.DEF_LEN, video ? fd : -1);
                    l.t0 = p[0]; l.t1 = p[1];
                    insert(l, overlayIndex());
                    selId = l.id;
                    int nv = 0; for (Nv156VidLay x : ls) if (x.video()) nv++;
                    structure();
                    if (video) {
                        if (nv > 4) NvUtil.toast(t("vid156_many"));
                        Nv122Snd.askMute(e.a, e.th, new Nv120List.Cb<Boolean>() { public void on(Boolean m) { l.mute = m; structure(); } });
                    }
                }});
            }}, "nv156-add").start();
        }});
    }

    /** r30 task 3: replace this layer's media (imported slot), keeping time/position/size. Honest toast on failure. */
    void replaceMedia(final Nv156VidLay l, final boolean video) {
        if (e.playing || e.preparing) e.stopPreview();
        Nv121Pick.pick(e.a, video ? "video/*" : "image/*", new Nv120List.Cb<Uri>() { public void on(final Uri u) {
            if (u == null) return;
            final Context ac = e.a.getApplicationContext();
            new Thread(new Runnable() { public void run() {
                Bitmap b = null; int[] sz = null; long dur = -1;
                try {
                    if (video) {
                        sz = Nv122Ui.videoSize(ac, u);
                        MediaMetadataRetriever r = new MediaMetadataRetriever();
                        try {
                            r.setDataSource(ac, u);
                            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                            dur = d == null ? -1 : Long.parseLong(d);
                            b = Nv152VtMedia.frameAt(r, Math.min(500, Math.max(0, dur / 2)), 480, false);
                        } finally { try { r.release(); } catch (Throwable ignored) {} }
                    } else b = Nv122Ui.loadPhoto(ac, u, 1600);
                } catch (Throwable x) { Log.w(TAG, "186 replace", x); }
                final Bitmap fb = b; final int[] fsz = sz; final long fd = dur;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (e.closed) return;
                    if (video ? (fsz == null || fsz[0] <= 0 || fsz[1] <= 0 || fd <= 0) : fb == null) {
                        NvUtil.toast(t("vid156_load_fail")); return;   // slot unchanged, never silent
                    }
                    l.kind = video ? Nv156VidLay.K_VIDEO : Nv156VidLay.K_PHOTO;
                    l.u = u; l.bmp = fb; l.missing = false;
                    l.iw = video ? fsz[0] : fb.getWidth(); l.ih = video ? fsz[1] : fb.getHeight();
                    if (video) { l.sd = fd; l.src = 0; }
                    selId = l.id;
                    structure();
                    NvUtil.toast(t("vid186_replaced"));
                }});
            }}, "nv186-replace").start();
        }});
    }

    /** k: 0 = + Tambah teks, 1 Judul lagu, 2 Artis, 3 Sedang diputar, 4 Tanggal, 5 caption kosong. */
    void addText(int k) {
        Nv156VidLay l = new Nv156VidLay();
        l.kind = Nv156VidLay.K_TEXT;
        l.s = 1f; l.cy = 0.5f;
        boolean whole = false;
        switch (k) {
            case 1: l.auto = Nv156VidLay.AUTO_TITLE; l.cy = 0.12f; l.s = 1.3f; whole = true; break;
            case 2: l.auto = Nv156VidLay.AUTO_ARTIST; l.cy = 0.2f; l.s = 0.95f; whole = true; break;
            case 3: l.auto = Nv156VidLay.AUTO_NOW; l.cy = 0.88f; l.s = 0.8f; l.box = true; whole = true; break;
            case 4: l.tx = today(); l.cy = 0.06f; l.s = 0.75f; break;
            default: l.tx = ""; break;
        }
        // a new text over another one starting at the same place moves down a bit so both stay visible
        long[] p = Nv156VidPure.place(head(), span(), whole ? Long.MAX_VALUE : Nv156VidPure.DEF_LEN, -1);
        l.t0 = p[0]; l.t1 = p[1];
        for (int g = 0; g < 6; g++) {
            boolean clash = false;
            for (Nv156VidLay x : ls) if (x.text() && Math.abs(x.cy - l.cy) < 0.04f && Math.abs(x.cx - l.cx) < 0.1f && x.t0 < l.t1 && l.t0 < x.t1) { clash = true; break; }
            if (!clash) break;
            l.cy = Math.min(0.95f, l.cy + 0.08f);
        }
        insert(l, ls.size());
        selId = l.id;
        structure();
        View c = cards.get(l.id);
        if (c != null && e.sh != null) e.sh.openAt(e.tText, c);
    }

    static String today() {
        java.util.Locale loc;
        try { String lg = NvCtx.lang(); loc = lg == null || lg.length() == 0 ? java.util.Locale.getDefault() : java.util.Locale.forLanguageTag(lg.replace('_', '-')); }
        catch (Throwable x) { loc = java.util.Locale.getDefault(); }
        return java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG, loc).format(new java.util.Date());
    }

    void split(Nv156VidLay l) {
        Nv156VidPure.Tm[] sp = Nv156VidPure.split(l.tm(), T());
        if (sp == null) { NvUtil.toast(t("vid156_split_no")); return; }
        Nv156VidLay b = l.copy();
        b.id = 0;
        l.tm(sp[0]);
        b.tm(sp[1]);
        if (b.video()) b.src = sp[1].src;
        insert(b, index(l) + 1);
        selId = b.id;
        structure();
    }

    void dup(Nv156VidLay l) {
        Nv156VidLay c = l.copy();
        c.id = 0;
        Nv156VidPure.Tm m = Nv156VidPure.dup(l.tm(), span());
        c.tm(m);
        if (m.t0 == l.t0) { c.cx = Math.min(0.95f, l.cx + 0.04f); c.cy = Math.min(0.95f, l.cy + 0.04f); }
        insert(c, index(l) + 1);
        selId = c.id;
        structure();
    }

    void order(Nv156VidLay l, int dir) {
        int i = index(l), j = Nv156VidPure.step(i, dir, ls.size());
        if (i < 0 || i == j) return;
        ls.remove(i); ls.add(j, l);
        structure();
    }

    void delete(Nv156VidLay l) {
        ls.remove(l);
        if (selId == l.id) selId = -1;
        Pv p = pvs.remove(l.id);
        if (p != null) p.release();
        structure();
    }

    void select(Nv156VidLay l, boolean scrub) {
        selId = l == null ? -1 : l.id;
        if (l != null && scrub && !e.playing && !Nv156VidPure.active(l.t0, l.t1, T())) scrubTo(Math.min(l.t1 - 1, l.t0 + Math.min(600, l.len() / 2)));
        rebuildPanels();
        refreshStrip();
        e.redrawOnly();
        if (e.tl != null) e.tl.invalidate();
    }

    void scrubTo(long t) {
        e.scrubT = Math.max(0, t);
        if (e.tl != null) e.tl.scrollT = e.scrubT;
        if (e.sh != null) e.sh.setTime(e.timeText(e.scrubT));
        e.redrawOnly();
    }

    void openPanelFor(Nv156VidLay l) {
        if (l.id != selId) select(l, true);
        if (e.sh == null) return;
        e.sh.openAt(l.text() ? e.tText : e.tOverlay, cards.get(l.id));
    }

    /** Timeline drag changed l's time (end = finger up). */
    void layerTimeChanged(Nv156VidLay l, boolean end) {
        e.redrawOnly();
        if (end) { rebuildPanels(); e.redraw(); }
    }

    long[] snapTargets(Nv156VidLay me, long head) {
        List<Long> o = new ArrayList<Long>();
        o.add(0L); o.add(span()); o.add(head);
        List<Nv122.Clip> cl = e.clips;
        for (int i = 1; i < cl.size(); i++) o.add(Nv122.offset(cl, i));
        for (Nv156VidLay l : ls) if (l != me) { o.add(l.t0); o.add(l.t1); }
        long[] a = new long[o.size()];
        for (int i = 0; i < a.length; i++) a[i] = o.get(i);
        return a;
    }

    // ================================================================== action strip under the timeline
    View tracksView(View tl) {
        tracks = new LinearLayout(e.a);
        tracks.setOrientation(LinearLayout.VERTICAL);
        tracks.addView(tl, new LinearLayout.LayoutParams(-1, 0, 1f));
        stripSc = new HorizontalScrollView(e.a);
        stripSc.setHorizontalScrollBarEnabled(false);
        strip = new LinearLayout(e.a);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setPadding(dp(4), dp(4), dp(4), dp(4));
        stripSc.addView(strip);
        stripSc.setBackground(Nv120.box(Nv120.mix(e.th.bg, e.th.card, 0.9f), 0, e.th.line, 1));
        stripSc.setVisibility(View.GONE);
        tracks.addView(stripSc, new LinearLayout.LayoutParams(-1, -2));
        return tracks;
    }

    void refreshStrip() {
        if (strip == null) return;
        final Nv156VidLay l = sel();
        strip.removeAllViews();
        if (l == null) { stripSc.setVisibility(View.GONE); return; }
        stripSc.setVisibility(View.VISIBLE);
        sbtn(Ic.BACK, t("vid156_done"), new Runnable() { public void run() { select(null, false); } });
        if (l.text()) sbtn(Ic.ADD, t("vid156_tx_add"), new Runnable() { public void run() { addText(0); } });
        else sbtn(Ic.ADD, t("vid156_add_ov"), new Runnable() { public void run() { if (e.sh != null) e.sh.openAt(e.tOverlay, ovSec); } });
        sbtn(Ic.EDIT, t("vid156_edit"), new Runnable() { public void run() { openPanelFor(l); } });
        sbtn(Ic.SPLIT, t("vid156_split"), new Runnable() { public void run() { split(l); } });
        if (l.video()) sbtn(Ic.VOL, t("vid156_vol"), new Runnable() { public void run() { openPanelFor(l); } });
        if (!l.text()) sbtn(Ic.OPAC, t("vid156_opacity_s"), new Runnable() { public void run() { openPanelFor(l); } });
        sbtn(Ic.DUP, t("vid156_dup"), new Runnable() { public void run() { dup(l); } });
        sbtn(Ic.UP, t("vid156_up"), new Runnable() { public void run() { order(l, 1); } });
        sbtn(Ic.DOWN, t("vid156_down"), new Runnable() { public void run() { order(l, -1); } });
        sbtn(Ic.DEL, t("vid156_del"), new Runnable() { public void run() { delete(l); } });
    }

    void sbtn(int icon, String label, final Runnable r) {
        LinearLayout b = new LinearLayout(e.a);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(8), dp(4), dp(8), dp(4));
        b.setMinimumWidth(dp(60));
        b.addView(new Ic(e.a, icon, e.th.fg), new LinearLayout.LayoutParams(dp(22), dp(22)));
        TextView tv = Nv120.one(e.a, label, 11, e.th.fg2, false);
        tv.setGravity(Gravity.CENTER);
        b.addView(tv, new LinearLayout.LayoutParams(-2, -2));
        b.setContentDescription(label);
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { r.run(); } catch (Throwable x) { Log.w(TAG, "strip", x); } } });
        strip.addView(b, new LinearLayout.LayoutParams(-2, -2));
    }

    /** Own line icons of the strip (Nv138Ed.Icon has no split / volume / duplicate / delete). */
    static final class Ic extends View {
        static final int BACK = 0, ADD = 1, EDIT = 2, SPLIT = 3, VOL = 4, OPAC = 5, DUP = 6, UP = 7, DOWN = 8, DEL = 9;
        final int k, col; final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); final android.graphics.Path pa = new android.graphics.Path();
        Ic(Context c, int k, int col) { super(c); this.k = k; this.col = col; }
        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight());
            c.save(); c.translate((getWidth() - s) / 2, (getHeight() - s) / 2); c.scale(s / 24f, s / 24f);
            p.setColor(col); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.8f); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
            pa.reset();
            switch (k) {
                case BACK: c.drawLine(15, 5, 8, 12, p); c.drawLine(8, 12, 15, 19, p); break;
                case ADD: c.drawRoundRect(new android.graphics.RectF(4, 4, 20, 20), 4, 4, p); c.drawLine(12, 8, 12, 16, p); c.drawLine(8, 12, 16, 12, p); break;
                case EDIT: c.drawLine(5, 19, 6, 15, p); c.drawLine(6, 15, 15, 6, p); c.drawLine(15, 6, 18, 9, p); c.drawLine(18, 9, 9, 18, p); c.drawLine(9, 18, 5, 19, p); break;
                case SPLIT: c.drawLine(9, 4, 9, 20, p); c.drawLine(15, 4, 15, 20, p); c.drawLine(9, 4, 6, 4, p); c.drawLine(9, 20, 6, 20, p); c.drawLine(15, 4, 18, 4, p); c.drawLine(15, 20, 18, 20, p); break;
                case VOL: pa.moveTo(4, 10); pa.lineTo(8, 10); pa.lineTo(12, 6); pa.lineTo(12, 18); pa.lineTo(8, 14); pa.lineTo(4, 14); pa.close(); c.drawPath(pa, p);
                    c.drawArc(new android.graphics.RectF(11, 8, 17, 16), -50, 100, false, p); c.drawArc(new android.graphics.RectF(11, 5, 20, 19), -50, 100, false, p); break;
                case OPAC: c.drawCircle(12, 12, 8, p); p.setStyle(Paint.Style.FILL); c.drawArc(new android.graphics.RectF(4, 4, 20, 20), 90, 180, true, p); break;
                case DUP: c.drawRoundRect(new android.graphics.RectF(8, 8, 20, 20), 2.5f, 2.5f, p); c.drawLine(4, 15, 4, 6, p); c.drawLine(4, 6, 6, 4, p); c.drawLine(6, 4, 15, 4, p); break;
                case UP: c.drawLine(12, 19, 12, 6, p); c.drawLine(7, 11, 12, 6, p); c.drawLine(17, 11, 12, 6, p); break;
                case DOWN: c.drawLine(12, 5, 12, 18, p); c.drawLine(7, 13, 12, 18, p); c.drawLine(17, 13, 12, 18, p); break;
                case DEL: c.drawLine(4, 7, 20, 7, p); c.drawLine(9, 7, 9, 4.5f, p); c.drawLine(9, 4.5f, 15, 4.5f, p); c.drawLine(15, 4.5f, 15, 7, p);
                    pa.moveTo(6, 7); pa.lineTo(7, 20); pa.lineTo(17, 20); pa.lineTo(18, 7); c.drawPath(pa, p); break;
                default: break;
            }
            c.restore();
        }
    }

    // ================================================================== preview drawing + touch
    /** Before drawing a preview frame: keep the video players in step with T. */
    void prepare(int W, int H, long T) {
        try { syncPlayers(W, H, T); } catch (Throwable x) { Log.w(TAG, "sync", x); }
    }

    void drawPreview(Canvas c, int W, int H, long T, int pass) {
        if (ls.isEmpty()) return;
        pr.draw(c, W, H, T, ls, pass, pctx, selId, true);
        if (pass != Nv156VidR.P_BACK && !e.playing) {
            Nv156VidLay s = sel();
            if (s != null && Nv156VidPure.active(s.t0, s.t1, T)) pr.drawSel(c, W, H, s, T, pctx);
        }
    }

    // touch: tap = pick the topmost layer under the finger (or nothing); the selected layer stays the drag target wherever
    // the finger lands (same as the Poster / Project photo layers); 1 finger moves, 2 fingers scale + rotate.
    float dx0, dy0, lx, ly, pd, pa0, ps0, pr0, rawRot; boolean moved, pinch; Nv156VidLay tgt, downHit;

    Nv156VidLay hitAt(int W, int H, long T, float x, float y) {
        float slack = dp(10);
        for (int i = ls.size() - 1; i >= 0; i--) {
            Nv156VidLay l = ls.get(i);
            if (!Nv156VidPure.active(l.t0, l.t1, T)) continue;
            if (pr.hit(l, W, H, pctx, T, x, y, slack)) return l;
        }
        return null;
    }

    boolean touch(View v, MotionEvent ev) {
        if (e.playing || ls.isEmpty()) return false;
        int W = v.getWidth(), H = v.getHeight();
        if (W <= 0 || H <= 0) return false;
        long T = T();
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                downHit = hitAt(W, H, T, ev.getX(), ev.getY());
                Nv156VidLay s = sel();
                tgt = s != null && Nv156VidPure.active(s.t0, s.t1, T) ? s : downHit;
                if (tgt == null) { if (s == null) return false; }   // nothing to move; a tap on empty space unselects
                dx0 = lx = ev.getX(); dy0 = ly = ev.getY(); moved = false; pinch = false;
                if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            }
            case MotionEvent.ACTION_POINTER_DOWN: {
                if (tgt == null) return true;
                if (ev.getPointerCount() >= 2) {
                    pinch = true; moved = true;
                    pd = Math.max(1f, Nv122Lv.dist(ev)); pa0 = Nv122Lv.angle(ev); ps0 = tgt.s; pr0 = tgt.rot;
                }
                return true;
            }
            case MotionEvent.ACTION_POINTER_UP: {
                pinch = false;
                int up = ev.getActionIndex(), keep = up == 0 ? 1 : 0;
                if (keep < ev.getPointerCount()) { lx = ev.getX(keep); ly = ev.getY(keep); }
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (tgt == null) return true;
                if (pinch && ev.getPointerCount() >= 2) {
                    float d = Nv122Lv.dist(ev);
                    float lo = tgt.text() ? 0.3f : 0.05f, hi = tgt.text() ? 6f : 3f;
                    tgt.s = Math.max(lo, Math.min(hi, ps0 * d / pd));
                    float rr = pr0 + (Nv122Lv.angle(ev) - pa0);
                    tgt.rot = Nv156VidPure.snapRot(rr, 4f);
                    if (tgt.id != selId) { selId = tgt.id; rebuildPanels(); refreshStrip(); if (e.tl != null) e.tl.invalidate(); }
                    e.redrawOnly();
                    return true;
                }
                if (pinch) return true;
                float x = ev.getX(), y = ev.getY();
                if (!moved && Math.hypot(x - dx0, y - dy0) < dp(6)) return true;
                if (!moved) { moved = true; if (tgt.id != selId) { selId = tgt.id; rebuildPanels(); refreshStrip(); if (e.tl != null) e.tl.invalidate(); } }
                tgt.cx = Math.max(-0.25f, Math.min(1.25f, tgt.cx + (x - lx) / W));
                tgt.cy = Math.max(-0.25f, Math.min(1.25f, tgt.cy + (y - ly) / H));
                // gentle centre snap
                if (Math.abs(tgt.cx - 0.5f) < 0.012f) tgt.cx = 0.5f;
                lx = x; ly = y;
                e.redrawOnly();
                return true;
            }
            case MotionEvent.ACTION_UP: {
                if (!moved) {
                    // tap: select the layer under the finger, or unselect on empty space
                    Nv156VidLay h = downHit;
                    if (h == null) select(null, false);
                    else if (h.id != selId) select(h, false);
                    else openPanelFor(h);
                } else { rebuildPanels(); e.redraw(); }
                tgt = null; downHit = null; pinch = false;
                return true;
            }
            case MotionEvent.ACTION_CANCEL: tgt = null; downHit = null; pinch = false; e.redraw(); return true;
            default: return true;
        }
    }

    // ================================================================== preview video players
    /** One video overlay in the preview: MediaPlayer -> small TextureView behind the preview, frames read as bitmaps. */
    final class Pv implements TextureView.SurfaceTextureListener {
        final int id; final Uri u; TextureView tv; MediaPlayer mp; Surface sf;
        boolean prepared, fresh, playingNow, failed; Bitmap bmp; long lastSeekAt, seekTarget = -1; int bw, bh;
        Pv(Nv156VidLay l, int w, int h) {
            id = l.id; u = l.u;
            bw = Math.max(2, w); bh = Math.max(2, h);
            tv = new TextureView(e.a);
            tv.setSurfaceTextureListener(this);
            // behind everything (the opaque background / template frame covers it): only its frames are used
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(bw, bh, Gravity.TOP | Gravity.START);
            if (e.frame != null) e.frame.addView(tv, 0, lp);
        }
        public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int h) {
            try {
                sf = new Surface(s);
                mp = new MediaPlayer();
                mp.setDataSource(e.a, u);
                mp.setSurface(sf);
                mp.setVolume(0f, 0f);
                mp.setLooping(false);
                mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() { public void onPrepared(MediaPlayer m) { prepared = true; seekTarget = -1; e.redrawOnly(); } });
                mp.setOnErrorListener(new MediaPlayer.OnErrorListener() { public boolean onError(MediaPlayer m, int a, int b) { failed = true; return true; } });
                mp.setOnSeekCompleteListener(new MediaPlayer.OnSeekCompleteListener() { public void onSeekComplete(MediaPlayer m) { if (!e.playing) e.redrawOnly(); } });
                mp.prepareAsync();
            } catch (Throwable x) { Log.w(TAG, "player", x); failed = true; }
        }
        public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) {}
        public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { releasePlayer(); return true; }
        public void onSurfaceTextureUpdated(SurfaceTexture s) { fresh = true; if (!e.playing) e.redrawOnly(); }

        Bitmap frame() {
            if (fresh && tv != null && tv.isAvailable()) {
                fresh = false;
                try {
                    if (bmp == null || bmp.getWidth() != bw || bmp.getHeight() != bh) bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                    tv.getBitmap(bmp);
                } catch (Throwable x) { Log.w(TAG, "grab", x); }
            }
            return bmp;
        }

        void sync(Nv156VidLay l, long T, boolean play) {
            if (!prepared || mp == null || failed) return;
            boolean act = Nv156VidPure.active(l.t0, l.t1, T);
            long target = Nv156VidPure.srcAt(l.tm(), Math.max(l.t0, Math.min(l.t1 - 1, T)));
            long now = System.currentTimeMillis();
            try {
                if (play && act) {
                    if (!mp.isPlaying()) { seek(target); mp.start(); playingNow = true; lastSeekAt = now; }
                    else if (Math.abs(mp.getCurrentPosition() - target) > 300 && now - lastSeekAt > 1000) { seek(target); lastSeekAt = now; }
                    float v = l.mute ? 0f : l.vol / 100f;
                    mp.setVolume(v, v);
                } else {
                    if (mp.isPlaying()) { mp.pause(); playingNow = false; }
                    mp.setVolume(0f, 0f);
                    if (Math.abs(seekTarget - target) > 40 && now - lastSeekAt > 90) { seek(target); lastSeekAt = now; }
                }
            } catch (Throwable x) { Log.w(TAG, "sync", x); }
        }

        void seek(long ms) {
            seekTarget = ms;
            if (Build.VERSION.SDK_INT >= 26) mp.seekTo(ms, MediaPlayer.SEEK_CLOSEST); else mp.seekTo((int) ms);
        }

        void releasePlayer() {
            try { if (mp != null) mp.release(); } catch (Throwable ignored) {}
            try { if (sf != null) sf.release(); } catch (Throwable ignored) {}
            mp = null; sf = null; prepared = false;
        }

        void release() {
            releasePlayer();
            final TextureView v = tv;
            tv = null;
            if (v != null) NvUtil.MAIN.post(new Runnable() { public void run() { try { if (e.frame != null) e.frame.removeView(v); } catch (Throwable ignored) {} } });
        }
    }

    final Map<Integer, Pv> pvs = new HashMap<Integer, Pv>();

    void syncPlayers(final int W, final int H, final long T) {
        // players of layers that are gone / far away from T are released; the ones near T are created
        java.util.Iterator<Map.Entry<Integer, Pv>> it = pvs.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Pv> en = it.next();
            Pv p = en.getValue();
            if (p == null) continue;   // reserved: being created
            Nv156VidLay l = null;
            for (Nv156VidLay x : ls) if (x.id == en.getKey()) { l = x; break; }
            boolean keep = l != null && l.video() && !l.missing && l.u != null && l.u.equals(p.u) && T >= l.t0 - 2500 && T <= l.t1 + 1500;
            if (!keep) { p.release(); it.remove(); }
        }
        for (final Nv156VidLay l : ls) {
            if (!l.video() || l.missing || l.u == null) continue;
            if (T < l.t0 - 1500 || T > l.t1 + 500) continue;
            if (!pvs.containsKey(l.id)) {
                int[] ds = Nv156VidPure.decodeSize(l.iw, l.ih, Math.min(720f, l.w(W, H)), Math.min(720f * l.ih / Math.max(1f, l.iw), l.h(W, H)));
                final int pw = ds[0], ph = ds[1];
                pvs.put(l.id, null);   // reserve; the view is added after this draw pass (no view changes inside onDraw)
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (!pvs.containsKey(l.id) || pvs.get(l.id) != null) return;
                    if (e.closed || !ls.contains(l)) { pvs.remove(l.id); return; }
                    pvs.put(l.id, new Pv(l, pw, ph));
                    e.redrawOnly();
                }});
                continue;
            }
            Pv p = pvs.get(l.id);
            if (p != null) p.sync(l, T, e.playing);
        }
    }

    void releasePlayers() {
        for (Pv p : pvs.values()) if (p != null) p.release();
        pvs.clear();
    }

    // ================================================================== save / undo
    void put(org.json.JSONObject j) throws Exception {
        if (ls.isEmpty()) return;   // no key at all = old projects stay byte-identical
        org.json.JSONArray a = new org.json.JSONArray();
        for (Nv156VidLay l : ls) { pool.put(l.id, l); a.put(l.json()); }
        j.put("vl156", a);
    }

    /** undo = true: objects of the same id are reused (media stay loaded). Returns layers whose media still need loading. */
    List<Nv156VidLay> get(org.json.JSONObject j, boolean undo) {
        List<Nv156VidLay> nl = new ArrayList<Nv156VidLay>(), load = new ArrayList<Nv156VidLay>();
        org.json.JSONArray a = j == null ? null : j.optJSONArray("vl156");
        if (a != null) for (int i = 0; i < a.length(); i++) {
            org.json.JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            int id = o.optInt("id", 0);
            Nv156VidLay l = undo && id > 0 ? pool.get(id) : null;
            if (l == null) l = new Nv156VidLay();
            Uri before = l.u;
            l.from(o);
            if (l.id <= 0) l.id = nextId;
            nextId = Math.max(nextId, l.id + 1);
            boolean dupId = false;
            for (Nv156VidLay x : nl) if (x.id == l.id) dupId = true;
            if (dupId) { l = l.copy(); l.id = nextId++; }
            pool.put(l.id, l);
            if (!l.text() && l.u != null && (l.bmp == null || before == null || !before.equals(l.u))) load.add(l);
            nl.add(l);
        }
        ls.clear(); ls.addAll(nl);
        if (sel() == null) selId = -1;
        return load;
    }

    List<Nv156VidLay> pendingLoad;

    /** Project open: before show(). */
    void restore(org.json.JSONObject j) { pendingLoad = get(j, false); }

    /** Undo / redo snapshot applied. */
    void undoRestore(org.json.JSONObject j) {
        List<Nv156VidLay> ld = get(j, true);
        if (!ld.isEmpty()) loadMedia(ld, false);
        refresh();
    }

    /** After show(): open the saved photos / videos again (grey tile + toast when one is gone). */
    void afterShow() {
        List<Nv156VidLay> ld = pendingLoad; pendingLoad = null;
        if (ld != null && !ld.isEmpty()) loadMedia(ld, true);
        refresh();
    }

    void loadMedia(final List<Nv156VidLay> ld, final boolean toast) {
        final Context ac = e.a.getApplicationContext();
        new Thread(new Runnable() { public void run() {
            final List<Bitmap> bs = new ArrayList<Bitmap>(); final List<Boolean> ok = new ArrayList<Boolean>();
            for (Nv156VidLay l : ld) {
                Bitmap b = null; boolean good = false;
                try {
                    if (l.video()) {
                        MediaMetadataRetriever r = new MediaMetadataRetriever();
                        try { r.setDataSource(ac, l.u); b = Nv152VtMedia.frameAt(r, Math.max(0, l.src), 480, false); good = b != null; }
                        finally { try { r.release(); } catch (Throwable ignored) {} }
                    } else { b = Nv122Ui.loadPhoto(ac, l.u, 1600); good = b != null; }
                } catch (Throwable x) { Log.w(TAG, "reload", x); }
                bs.add(b); ok.add(good);
            }
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (e.closed) return;
                boolean miss = false;
                for (int i = 0; i < ld.size(); i++) {
                    Nv156VidLay l = ld.get(i);
                    if (ok.get(i)) { l.bmp = bs.get(i); l.missing = false; }
                    else { l.bmp = Nv131Poster.placeholder(); l.missing = true; miss = true; }   // position / size / time kept
                }
                if (miss && toast) NvUtil.toast(t("pj132_missing"));
                rebuildPanels();
                e.redrawOnly();
                if (e.tl != null) e.tl.invalidate();
            }});
        }}, "nv156-load").start();
    }

    // ================================================================== export
    /** Main thread, before the export job: deep copy (the editor can change while the export runs). */
    void snapExport() {
        List<Nv156VidLay> c = new ArrayList<Nv156VidLay>();
        for (Nv156VidLay l : ls) c.add(l.copy());
        exp = c;
    }

    /** Frame wrapper: layers behind the lyrics -> inner frame (lyrics / template) -> layers in front. inner unchanged when there are none. */
    Nv121Export.Frame wrap(final Nv121Export.Frame inner, final boolean tpl, final List<Nv122.Clip> cl, final int W, final int H) {
        final List<Nv156VidLay> L = exp;
        if (L == null || L.isEmpty()) return inner;
        final Nv156VidR r = new Nv156VidR();
        final Nv156VidDec.Pool pool = new Nv156VidDec.Pool(e.a.getApplicationContext());
        expPool = pool;
        final Nv156VidR.Ctx ctx = new Nv156VidR.Ctx() {
            public String title(long T) { Nv122.Clip c = clipAtT(cl, T); return c == null ? null : c.s.title; }
            public String artist(long T) { Nv122.Clip c = clipAtT(cl, T); return c == null ? null : c.s.artist; }
            public Bitmap frame(Nv156VidLay l, long src) { return pool.frame(l, src, W, H); }
        };
        final Nv121Export.Frame base = new Nv121Export.Frame() {
            public void draw(Canvas c, Bitmap b, long rel, boolean bg) {
                pool.begin(rel, W, H);
                if (!tpl) r.draw(c, W, H, rel, L, Nv156VidR.P_BACK, ctx, -1, false);
                if (inner != null) inner.draw(c, b, rel, bg);
                r.draw(c, W, H, rel, L, tpl ? Nv156VidR.P_ALL : Nv156VidR.P_FRONT, ctx, -1, false);
                pool.end(L, rel);
            }
        };
        if (inner instanceof Nv121Export.GrabFrame) {
            final Nv121Export.GrabFrame g = (Nv121Export.GrabFrame) inner;
            return new Nv121Export.GrabFrame() {
                public void draw(Canvas c, Bitmap b, long rel, boolean bg) { base.draw(c, b, rel, bg); }
                public boolean want(int frameNo) { return g.want(frameNo); }
                public void got(Bitmap small) { g.got(small); }
            };
        }
        return base;
    }

    /** Export job thread: the unmuted video overlays' own sound at their time range (gain = volume).
     *  300: tanpa akumulator float penuh — salin hasil sekali (cache pratinjau
     *  tidak ikut berubah), tambah saturasi, soft-clip sekali di akhir.
     *  OOM diteruskan jujur, bukan overlay diam-diam tanpa suara. */
    Nv121Audio.Pcm withOverlays(Context ac, Nv121Audio.Pcm p, AtomicBoolean cx) throws Exception {
        List<Nv156VidLay> L = exp;
        if (L == null || p == null || p.data == null) return p;
        List<Nv156VidLay> snd = new ArrayList<Nv156VidLay>();
        for (Nv156VidLay l : L) if (l.video() && !l.mute && l.vol > 0 && !l.missing && l.u != null) snd.add(l);
        if (snd.isEmpty()) return p;
        int ch = Math.max(1, p.ch), rate = p.rate > 0 ? p.rate : Nv122Snd.RATE;
        int frames = p.data.length / ch;
        short[] acc = null;
        for (Nv156VidLay l : snd) {
            if (cx.get()) throw new InterruptedException("cancel");
            long len = Math.min(l.len(), Math.max(0, l.sd > 0 ? l.sd - l.src : l.len()));
            if (len <= 0) continue;
            short[] lr;
            try { lr = decode(ac, l.u, l.src, l.src + len, rate, cx); }
            catch (Throwable x) {
                if (cx.get() || x instanceof OutOfMemoryError) throw x;
                Log.w(TAG, "overlay sound", x); continue;
            }
            if (lr == null) continue;
            if (acc == null) { acc = new short[p.data.length]; System.arraycopy(p.data, 0, acc, 0, p.data.length); }
            float g = l.vol / 100f;
            int off = (int) (l.t0 * (long) rate / 1000L);
            int n = Math.min(lr.length / 2, (int) (len * (long) rate / 1000L));
            for (int k = 0; k < n; k++) {
                int f = off + k;
                if (f < 0) continue;
                if (f >= frames) break;
                if (ch >= 2) {
                    Nv300MixPure.addSat(acc, f * ch, lr[2 * k], g);
                    Nv300MixPure.addSat(acc, f * ch + 1, lr[2 * k + 1], g);
                } else Nv300MixPure.addSat(acc, f, (short) ((lr[2 * k] + lr[2 * k + 1]) / 2), g);
            }
        }
        if (acc == null) return p;
        Nv122Snd.softPass(acc, cx);
        Nv121Audio.Pcm o = new Nv121Audio.Pcm();
        o.rate = p.rate; o.ch = p.ch; o.data = acc;
        return o;
    }

    /** Source [fromMs, toMs) of u as stereo short frames at rate (null = no sound track).
     *  300: streaming satu buffer (cara lama blok + float L/R penuh). */
    static short[] decode(Context c, Uri u, long fromMs, long toMs, int rate, AtomicBoolean cx) throws Exception {
        int cap = Nv300MixPure.framesForMs(toMs - fromMs, rate);
        final Nv300MixPure.StreamPcm sp = new Nv300MixPure.StreamPcm(rate, 0, cap, false);
        try {
            Nv121Audio.decodeUri(c, u, Math.max(0, fromMs) * 1000L, Math.max(0, toMs) * 1000L, cx, new Nv121Audio.Sink() { public void pcm(short[] s, int n, int r, int ch, long pts) {
                sp.feed(s, 0, n / Math.max(1, ch), ch, r);
            }});
        } catch (Exception x) { if ("NO_AUDIO".equals(x.getMessage())) return null; throw x; }
        if (sp.written() <= 0) return null;
        return sp.finish();
    }

    void exportDone() {
        Nv156VidDec.Pool p = expPool;
        expPool = null;
        if (p != null) try { p.releaseAll(); } catch (Throwable x) { Log.w(TAG, "release", x); }
    }

    void release() {
        releasePlayers();
        pr.release();
    }
}
