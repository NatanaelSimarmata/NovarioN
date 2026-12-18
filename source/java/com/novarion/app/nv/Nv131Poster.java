package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN 1.22 vc31 task 9: Poster in Buat Proyek (replaces the "Buat poster" menu rows).
 * Templat (Cosmos / Kristal / Void Yin-Yang / Kutipan lirik / Statistik), 8 sizes, tabs Lapisan / Lirik / Lagu / Efek / Teks / QR.
 * Effects all off by default. "Poster hidup" off = still PNG / JPG; on = looping MP4 (default) or GIF.
 */
final class Nv131Poster {
    static final String TAG = NvCtx.TAG;
    static final int MAX_SONGS = 5, MAX_LAYERS = 6, MAX_TEXTS = 5, MAX_QUOTE_LINES = 4;

    static {
        Nv105T.p("po131_title", "Poster", "Poster", "Affiche", "Poszter", "ポスター", "海報");
        Nv105T.p("po131_s", "Photo + up to 5 songs, lyric quote, QR; still or looping", "Foto + maksimal 5 lagu, kutipan lirik, QR; diam atau hidup",
                "Photo + jusqu'à 5 titres, citation, QR ; fixe ou animée", "Fotó + legfeljebb 5 dal, idézet, QR; álló vagy mozgó",
                "写真＋最大5曲、歌詞の引用、QR；静止またはループ", "相片＋最多 5 首歌、歌詞引言、QR；靜態或動態");
        Nv105T.p("po131_t_cosmos", "Cosmos", "Cosmos", "Cosmos", "Kozmosz", "コスモス", "宇宙");
        Nv105T.p("po131_t_kristal", "Crystal", "Kristal", "Cristal", "Kristály", "クリスタル", "水晶");
        Nv105T.p("po131_t_void", "Void Yin-Yang", "Void Yin-Yang", "Void Yin-Yang", "Void Yin-Yang", "ヴォイド陰陽", "虛空陰陽");
        Nv105T.p("po131_t_quote", "Lyric quote", "Kutipan lirik", "Citation", "Dalszöveg-idézet", "歌詞の引用", "歌詞引言");
        Nv105T.p("po131_t_stats", "Stats", "Statistik", "Statistiques", "Statisztika", "統計", "統計");
        Nv105T.p("po131_tpl", "Template", "Templat", "Modèle", "Sablon", "テンプレート", "範本");
        Nv105T.p("po131_size", "Size", "Ukuran", "Taille", "Méret", "サイズ", "尺寸");
        Nv105T.p("po131_tab_layers", "Layers", "Lapisan", "Calques", "Rétegek", "レイヤー", "圖層");
        Nv105T.p("po131_tab_lyric", "Lyrics", "Lirik", "Paroles", "Dalszöveg", "歌詞", "歌詞");
        Nv105T.p("po131_tab_songs", "Songs", "Lagu", "Titres", "Dalok", "曲", "歌曲");
        Nv105T.p("po131_tab_fx", "Effects", "Efek", "Effets", "Effektek", "エフェクト", "效果");
        Nv105T.p("po131_tab_text", "Text", "Teks", "Texte", "Szöveg", "テキスト", "文字");
        Nv105T.p("po131_tab_qr", "QR", "QR", "QR", "QR", "QR", "QR");
        Nv105T.p("po131_save", "Save", "Simpan", "Enregistrer", "Mentés", "保存", "儲存");
        Nv105T.p("po131_reset", "Reset layout", "Atur ulang tata letak", "Réinitialiser la mise en page", "Elrendezés visszaállítása", "配置をリセット", "重設版面");
        Nv105T.p("po131_bg", "Background", "Latar", "Arrière-plan", "Háttér", "背景", "背景");
        Nv105T.p("po131_bg_tpl", "Template", "Templat", "Modèle", "Sablon", "テンプレート", "範本");
        Nv105T.p("po131_bg_color", "Colour", "Warna", "Couleur", "Szín", "色", "顏色");
        Nv105T.p("po131_bg_photo", "Photo", "Foto", "Photo", "Fotó", "写真", "相片");
        Nv105T.p("po131_bg_cover", "Blurred cover", "Sampul buram", "Pochette floutée", "Elmosott borító", "ぼかしジャケット", "模糊封面");
        Nv105T.p("po131_layers_s", "Photos on the poster: pick one here, then drag / pinch / rotate anywhere on the picture.",
                "Foto di poster: pilih di sini, lalu geser / cubit / putar di mana saja di gambar.",
                "Photos sur l'affiche : choisissez-en une ici, puis glissez / pincez / tournez n'importe où.",
                "Fotók a poszteren: válassz itt egyet, majd húzd / csippentsd / forgasd bárhol a képen.",
                "ポスターの写真：ここで選び、画像のどこでもドラッグ／ピンチ／回転。", "海報上的相片：在這裡選擇，再於圖上任意位置拖曳／縮放／旋轉。");
        Nv105T.p("po131_add_stk", "+ Sticker", "+ Stiker", "+ Sticker", "+ Matrica", "＋ ステッカー", "＋ 貼紙");
        Nv105T.p("po131_stk_s", "Tap a sticker to put it on the poster", "Ketuk stiker untuk menaruhnya di poster", "Touchez un sticker pour l'ajouter",
                "Koppints egy matricára a poszterre helyezéshez", "ステッカーをタップして追加", "點選貼紙加到海報上");
        Nv105T.p("po131_stk_n", "Sticker %1$d", "Stiker %1$d", "Sticker %1$d", "Matrica %1$d", "ステッカー %1$d", "貼紙 %1$d");
        Nv105T.p("po131_cut_n", "Person %1$d", "Orang %1$d", "Personne %1$d", "Személy %1$d", "人物 %1$d", "人物 %1$d");
        Nv105T.p("po131_stk_style", "Sticker style", "Gaya stiker", "Style du sticker", "Matrica stílusa", "ステッカーのスタイル", "貼紙樣式");
        Nv105T.p("po131_st_neon", "Neon", "Neon", "Néon", "Neon", "ネオン", "霓虹");
        Nv105T.p("po131_st_gold", "Gold", "Emas", "Or", "Arany", "ゴールド", "金色");
        Nv105T.p("po131_stk_pick", "Change sticker", "Ganti stiker", "Changer de sticker", "Matrica cseréje", "ステッカーを変更", "更換貼紙");
        Nv105T.p("po131_cut", "Cut out person", "Potong orang", "Détourer la personne", "Személy kivágása", "人物を切り抜く", "人物去背");
        Nv105T.p("po131_cutting", "Cutting out… %1$d%%", "Memotong… %1$d%%", "Détourage… %1$d %%", "Kivágás… %1$d%%", "切り抜き中… %1$d%%", "去背中… %1$d%%");
        Nv105T.p("po131_cut_none", "No person found in this photo", "Tidak ada orang yang terdeteksi di foto ini", "Aucune personne trouvée sur cette photo",
                "Nem található személy a fotón", "この写真に人物が見つかりません", "此相片中找不到人物");
        Nv105T.p("po131_cut_fail", "Couldn't cut out the photo", "Gagal memotong foto", "Impossible de détourer la photo", "Nem sikerült kivágni", "切り抜きできませんでした", "無法去背");
        Nv105T.p("po131_cut_done", "Person cut out", "Orang berhasil dipotong", "Personne détourée", "Személy kivágva", "人物を切り抜きました", "已完成人物去背");
        Nv105T.p("po131_uncut", "Back to full photo", "Kembalikan foto asli", "Revenir à la photo entière", "Vissza a teljes fotóhoz", "元の写真に戻す", "還原完整相片");
        Nv105T.p("po131_c_3d", "3D glass", "Kaca 3D", "Verre 3D", "3D üveg", "3Dガラス", "3D 玻璃");
        Nv105T.p("po131_tilt", "3D tilt", "Kemiringan 3D", "Inclinaison 3D", "3D dőlés", "3Dの傾き", "3D 傾斜");
        Nv105T.p("po131_quote_on", "Show lyric quote", "Tampilkan kutipan lirik", "Afficher la citation", "Idézet megjelenítése", "歌詞の引用を表示", "顯示歌詞引言");
        Nv105T.p("po131_quote_song", "Quote from", "Kutipan dari", "Citation de", "Idézet innen", "引用元", "引言來源");
        Nv105T.p("po131_lines", "Tap lines to use them (up to 4)", "Ketuk baris untuk dipakai (maksimal 4)", "Touchez des lignes (4 max.)", "Koppints a sorokra (legfeljebb 4)", "行をタップ（最大4行）", "點選歌詞行（最多 4 行）");
        Nv105T.p("po131_lines_wait", "Loading lyrics…", "Memuat lirik…", "Chargement des paroles…", "Dalszöveg betöltése…", "歌詞を読み込み中…", "正在載入歌詞…");
        Nv105T.p("po131_lines_none", "No lyrics found — type your own quote below", "Lirik tidak ditemukan — ketik kutipanmu di bawah",
                "Pas de paroles — tapez votre citation", "Nincs dalszöveg — írd be az idézetet", "歌詞が見つかりません — 下に入力", "找不到歌詞 — 請在下方輸入");
        Nv105T.p("po131_quote_hint", "Own quote (optional)", "Kutipan sendiri (opsional)", "Citation personnelle (facultatif)", "Saját idézet (nem kötelező)", "自分の引用（任意）", "自訂引言（選填）");
        Nv105T.p("po131_quote_ph", "Between the stars, we sing", "Di antara bintang, kita bernyanyi", "Entre les étoiles, nous chantons", "A csillagok között énekelünk", "星のあいだで歌う", "在星辰之間歌唱");
        Nv105T.p("po131_qsize", "Quote size", "Ukuran kutipan", "Taille de la citation", "Idézet mérete", "引用のサイズ", "引言大小");
        Nv105T.p("po131_qwidth", "Quote width", "Lebar kutipan", "Largeur de la citation", "Idézet szélessége", "引用の幅", "引言寬度");
        Nv105T.p("po131_add_song", "+ Add song", "+ Tambah lagu", "+ Ajouter un titre", "+ Dal hozzáadása", "＋ 曲を追加", "＋ 新增歌曲");
        Nv105T.p("po131_max_songs", "Up to %1$d songs", "Maksimal %1$d lagu", "%1$d titres max.", "Legfeljebb %1$d dal", "最大 %1$d 曲", "最多 %1$d 首歌");
        Nv105T.p("po131_cards", "Song cards", "Kartu lagu", "Cartes des titres", "Dalkártyák", "曲カード", "歌曲卡片");
        Nv105T.p("po131_c_glass", "Glass", "Kaca", "Verre", "Üveg", "ガラス", "玻璃");
        Nv105T.p("po131_c_small", "Compact", "Ringkas", "Compact", "Kompakt", "コンパクト", "精簡");
        Nv105T.p("po131_c_none", "Hide", "Sembunyikan", "Masquer", "Elrejtés", "非表示", "隱藏");
        Nv105T.p("po131_csize", "Card size", "Ukuran kartu", "Taille des cartes", "Kártyaméret", "カードのサイズ", "卡片大小");
        Nv105T.p("po131_remove", "Remove", "Hapus", "Retirer", "Eltávolítás", "削除", "移除");
        Nv105T.p("po131_live", "Living poster (looping video)", "Poster hidup (video berulang)", "Affiche vivante (vidéo en boucle)", "Élő poszter (ismétlődő videó)", "動くポスター（ループ動画）", "動態海報（循環影片）");
        Nv105T.p("po131_live_s", "Off = still picture. On = the effects move and it loops.", "Mati = gambar diam. Hidup = efek bergerak dan berulang.",
                "Désactivé = image fixe. Activé = les effets bougent en boucle.", "Ki = állókép. Be = az effektek mozognak, ismétlődik.",
                "オフ＝静止画。オン＝エフェクトが動いてループ。", "關閉＝靜態圖片；開啟＝效果會動並循環。");
        Nv105T.p("po131_fmt", "Format", "Format", "Format", "Formátum", "形式", "格式");
        Nv105T.p("po131_mp4", "MP4 (default)", "MP4 (bawaan)", "MP4 (par défaut)", "MP4 (alapértelmezett)", "MP4（標準）", "MP4（預設）");
        Nv105T.p("po131_len", "Loop length", "Panjang putaran", "Durée de la boucle", "Ismétlés hossza", "ループの長さ", "循環長度");
        Nv105T.p("po131_add_text", "+ Text", "+ Teks", "+ Texte", "+ Szöveg", "＋ テキスト", "＋ 文字");
        Nv105T.p("po131_max_texts", "Up to %1$d texts", "Maksimal %1$d teks", "%1$d textes max.", "Legfeljebb %1$d szöveg", "最大 %1$d 個", "最多 %1$d 個文字");
        Nv105T.p("po131_text_ph", "Your text", "Teksmu", "Votre texte", "A szöveged", "テキスト", "你的文字");
        Nv105T.p("po131_bold", "Bold", "Tebal", "Gras", "Félkövér", "太字", "粗體");
        Nv105T.p("po131_brand", "NovarioN mark", "Tanda NovarioN", "Marque NovarioN", "NovarioN jelzés", "NovarioN マーク", "NovarioN 標誌");
        Nv105T.p("po131_qr_none", "No QR", "Tanpa QR", "Sans QR", "Nincs QR", "QRなし", "不加 QR");
        Nv105T.p("po131_qr_listen", "Listen Together", "Dengar Bersama", "Écouter ensemble", "Közös hallgatás", "一緒に聴く", "一起聽");
        Nv105T.p("po131_qr_list", "Playlist link", "Link playlist", "Lien de la playlist", "Lejátszási lista link", "プレイリストのリンク", "播放清單連結");
        Nv105T.p("po131_qr_s", "Listen Together needs an open room. The playlist link opens the poster's songs in NovarioN.",
                "Dengar Bersama butuh room yang sedang dibuka. Link playlist membuka lagu-lagu poster ini di NovarioN.",
                "Écouter ensemble nécessite un salon ouvert. Le lien ouvre les titres de l'affiche dans NovarioN.",
                "A közös hallgatáshoz nyitott szoba kell. A link megnyitja a poszter dalait a NovarioN-ban.",
                "一緒に聴くにはルームが必要です。リンクはポスターの曲を NovarioN で開きます。", "一起聽需要已開啟的房間。連結會在 NovarioN 中開啟海報的歌曲。");
        Nv105T.p("po131_qr_pos", "Position", "Posisi", "Position", "Pozíció", "位置", "位置");
        Nv105T.p("po131_p_br", "Bottom right", "Kanan bawah", "En bas à droite", "Jobbra lent", "右下", "右下");
        Nv105T.p("po131_p_bl", "Bottom left", "Kiri bawah", "En bas à gauche", "Balra lent", "左下", "左下");
        Nv105T.p("po131_p_tr", "Top right", "Kanan atas", "En haut à droite", "Jobbra fent", "右上", "右上");
        Nv105T.p("po131_p_tl", "Top left", "Kiri atas", "En haut à gauche", "Balra fent", "左上", "左上");
        Nv105T.p("po131_stats_head", "My NovarioN stats", "Statistik NovarioN-ku", "Mes stats NovarioN", "NovarioN-statisztikám", "私の NovarioN 統計", "我的 NovarioN 統計");
        Nv105T.p("po131_min", "%1$d min", "%1$d mnt", "%1$d min", "%1$d perc", "%1$d分", "%1$d 分鐘");
        Nv105T.p("po131_need_song", "Add at least one song first", "Tambahkan minimal satu lagu dulu", "Ajoutez d'abord un titre", "Előbb adj hozzá egy dalt", "先に曲を追加してください", "請先新增至少一首歌");
        Nv105T.p("po131_saving", "Saving… %1$d%%", "Menyimpan… %1$d%%", "Enregistrement… %1$d %%", "Mentés… %1$d%%", "保存中… %1$d%%", "儲存中… %1$d%%");
    }

    static {
        Nv105T.p("po138_add_text", "+ Add text", "+ Tambahkan teks", "+ Ajouter du texte", "+ Szöveg", "＋ テキスト", "＋ 新增文字");
        Nv105T.p("po138_add_layer", "+ Photo / sticker", "+ Foto / stiker", "+ Photo / sticker", "+ Fotó / matrica", "＋ 写真／ステッカー", "＋ 相片／貼圖");
    }

    static void init() { Nv131Sticker.init(); Nv132Cards.init(); Nv156Ps.init(); Nv157Ps.init(); }   // r5-ps: + Nv156Ps; r6-ps: + Nv157Ps
    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... x) { return Nv105T.f(k, x); }

    final Activity a; final Nv120.Th th; final Nv122Ui ui;
    final Nv131PosterR pr = new Nv131PosterR();
    final Nv131PosterR.Ps st = new Nv131PosterR.Ps();
    Dialog d; View pv; FrameLayout frame; LinearLayout tplRow, sizeRow, tabRow, panel;
    int tab = 0; Object sel; boolean closed, exporting, showStk, stkSwap; volatile int cutPct = -1; Nv122LvR.Layer cutting;
    final long t0 = android.os.SystemClock.uptimeMillis();
    final List<Integer> quoteLines = new ArrayList<Integer>();

    Nv131Poster(Activity a) {
        this.a = a; th = Nv120.th(a); ui = new Nv122Ui(a, th);
        st.acc = th.acc | 0xFF000000;
        applyTpl(Nv131PosterR.T_COSMOS);
    }

    int dp(float v) { return ui.dp(v); }

    // =================================================================== 1.22 vc32 (task 9): saved projects
    String projId;
    static final java.util.Set<String> SKIP = new java.util.HashSet<String>(java.util.Arrays.asList("songs", "bgPhoto", "bmp", "orig", "mask", "cover", "L", "cloud"));

    boolean empty() { return projId == null && st.songs.isEmpty() && st.layers.isEmpty() && st.texts.isEmpty(); }

    /** r5-ed: state differs from the state at open (unknown = changed). */
    boolean edChanged() { try { return Nv156EdBack.changed(this, snap()); } catch (Throwable e) { return true; } }   // r5-ed

    void askExit() {
        if (empty() || !edChanged()) { d.dismiss(); return; }   // r5-ed: nothing changed since open -> just leave
        Nv132Proj.exitAsk(a, new Runnable() { public void run() { saveProj(); } }, new Runnable() { public void run() { d.dismiss(); } });
    }

    void saveProj() {
        final Nv131PosterR.Ps s = st.copy();
        new Thread(new Runnable() { public void run() {
            boolean ok = false;
            try {
                org.json.JSONObject j = Nv132Json.to(s, SKIP);
                org.json.JSONArray sg = new org.json.JSONArray();
                for (Nv131PosterR.PSong p : s.songs) {
                    org.json.JSONObject o = new org.json.JSONObject();
                    o.put("id", p.s.id); o.put("title", p.s.title); o.put("artist", p.s.artist); o.put("cover", p.s.cover); o.put("dur", p.s.dur);
                    sg.put(o);
                }
                j.put("songs", sg);
                // person cut-outs are results of the app's own processing (not user media): kept as small PNGs
                org.json.JSONArray cuts = new org.json.JSONArray();
                for (Nv122LvR.Layer l : s.layers) {
                    String b64 = "";
                    if (l.kind == 2 && l.bmp != null) {
                        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                        Bitmap sm = l.bmp.getWidth() > 1200 ? Bitmap.createScaledBitmap(l.bmp, 1200, Math.max(1, l.bmp.getHeight() * 1200 / l.bmp.getWidth()), true) : l.bmp;
                        sm.compress(Bitmap.CompressFormat.PNG, 100, bo);
                        b64 = android.util.Base64.encodeToString(bo.toByteArray(), android.util.Base64.NO_WRAP);
                    }
                    cuts.put(b64);
                }
                j.put("cuts", cuts);
                String name = s.songs.isEmpty() ? t("po131_title") : s.songs.get(0).s.title + (s.songs.size() > 1 ? " +" + (s.songs.size() - 1) : "");
                projId = Nv132Proj.save(a.getApplicationContext(), projId, Nv132Proj.T_POSTER, name, j);
                ok = true;
            } catch (Throwable e) { Log.w(TAG, "save project", e); }
            final boolean fok = ok;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                NvUtil.toast(t(fok ? "pj132_saved_t" : "pj132_save_fail"));
                if (fok) d.dismiss();
            }});
        }}, "nv132-save").start();
    }

    static void openSaved(Activity a, String id, org.json.JSONObject j) throws Exception {
        if (Nv139Guest.blockProject(a)) return;   // 1.02 vc39 guest
        Nv131Poster.init();
        Nv131Poster p = new Nv131Poster(a);
        p.projId = id;
        p.restore(j);
        p.show();
    }

    void restore(final org.json.JSONObject j) throws Exception {
        Nv132Json.from(j, st, SKIP);
        Nv157Ps.restored(st, j);   // r6-ps: old saves -> format chip, motion always on
        org.json.JSONArray sg = j.optJSONArray("songs");
        if (sg != null) for (int i = 0; i < sg.length() && st.songs.size() < MAX_SONGS; i++) {
            org.json.JSONObject o = sg.getJSONObject(i);
            Nv131PosterR.PSong ps = new Nv131PosterR.PSong(new Nv122.Song(o.optString("id"), o.optString("title"), o.optString("artist"), o.optString("cover", null), o.optInt("dur")));
            st.songs.add(ps);
            loadSong(ps);
        }
        final org.json.JSONArray cuts = j.optJSONArray("cuts");
        new Thread(new Runnable() { public void run() {
            boolean missing = false;
            for (int i = 0; i < st.layers.size(); i++) {
                Nv122LvR.Layer l = st.layers.get(i);
                if (l.kind == 1) continue;
                Bitmap b = l.u == null ? null : Nv122Ui.loadPhoto(a, l.u, 1600);
                if (l.kind == 2) {
                    Bitmap c = null;
                    try { String s64 = cuts == null ? "" : cuts.optString(i, ""); if (s64.length() > 0) { byte[] x = android.util.Base64.decode(s64, 0); c = android.graphics.BitmapFactory.decodeByteArray(x, 0, x.length); } } catch (Throwable ignored) {}
                    if (c != null) { l.orig = b != null ? b : c; l.origW = l.orig.getWidth(); l.origH = l.orig.getHeight(); l.bmp = c; }
                    else { l.kind = 0; l.bmp = b; }
                } else l.bmp = b;
                if (l.bmp == null) { missing = true; l.bmp = placeholder(); }
                l.iw = l.bmp.getWidth(); l.ih = l.bmp.getHeight();
            }
            if (st.bg == Nv131PosterR.BG_PHOTO) {
                st.bgPhoto = st.bgUri == null ? null : Nv122Ui.loadPhoto(a, st.bgUri, 2048);
                if (st.bgPhoto == null) { missing = true; st.bgPhoto = placeholder(); }
            }
            final boolean fm = missing;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (closed) return;
                if (fm) NvUtil.toast(t("pj132_missing"));
                if (st.tpl == Nv131PosterR.T_STATS) loadStats();
                refreshQr(); rebuildPanel(); redraw();
            }});
        }}, "nv132-restore").start();
    }

    /** Grey tile with a broken-image mark for media that are no longer on the phone. */
    static Bitmap placeholder() {
        Bitmap b = Bitmap.createBitmap(480, 480, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFF3A3842);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF8D8A96); p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(14);
        c.drawRoundRect(new RectF(120, 140, 360, 340), 24, 24, p);
        c.drawLine(150, 310, 230, 230, p); c.drawLine(230, 230, 280, 280, p); c.drawLine(280, 280, 330, 230, p);
        c.drawLine(110, 110, 370, 370, p);
        return b;
    }

    // =================================================================== screen
    // 1.01 vc38 task 3: CapCut-mini layout (Nv138Ed shell). Old tabs + template / size rows became tool panels;
    // the tracks area is a layer list (tap = open its panel). Every old control is still built by the old tab code.
    static final int TAB_TPL = 6, TAB_BG = 7;
    Nv138Ed sh;
    Nv138Ed.Tool[] tools;
    /** tool index -> old tab number (0 Lapisan, 1 Lirik, 2 Lagu/Kartu lagu, 3 Efek, 4 Teks, 5 QR, 6 Template, 7 Latar) */
    static final int[] TOOL_TAB = {TAB_TPL, 2, 1, 4, 0, 3, TAB_BG, 5};
    FrameLayout wrap;
    LinearLayout trackList;

    void show() {
        d = new Dialog(a, th.dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        sh = new Nv138Ed(a, th, ui, new Nv138Ed.Host() {
            public void onClose() { askExit(); }
            public void onExport() { export(false); }
            public void onPlay() {}
            public void onUndo() { doUndo(); }
            public void onRedo() { doRedo(); }
            public void onTouchEnd() { dirty(); }
            public void onToolOpened(int i) {
                if (i < 0) { panel = null; rebuildTracks(); return; }
                tab = TOOL_TAB[i]; panel = tools[i].panel; rebuildPanel();
            }
        });
        String[] keys = {"ed138_t_tpl", "ed138_t_cards", "ed138_t_lyric", "ed138_t_text", "ed138_t_layers", "ed138_t_fx", "ed138_t_bg", "ed138_t_qr"};
        int[] icons = {Nv138Ed.I_TPL, Nv138Ed.I_CARDS, Nv138Ed.I_LYRIC, Nv138Ed.I_TEXT, Nv138Ed.I_LAYERS, Nv138Ed.I_FX, Nv138Ed.I_BG, Nv138Ed.I_QR};
        tools = new Nv138Ed.Tool[keys.length];
        for (int i = 0; i < keys.length; i++) tools[i] = sh.tool(keys[i], icons[i]);

        wrap = new FrameLayout(a);
        frame = new FrameLayout(a);
        frame.setClipChildren(true);
        pv = new View(a) {
            @Override protected void onDraw(Canvas c) {
                int W = getWidth(), H = getHeight();
                if (W <= 0 || H <= 0) return;
                try { pr.draw(c, W, H, st, nowT()); drawSel(c, W, H); } catch (Throwable e) { Log.w(TAG, "poster draw", e); }
                if (moving()) postInvalidateOnAnimation();
            }
            @Override public boolean onTouchEvent(MotionEvent e) { return touch(this, e); }
        };
        frame.addView(pv, new FrameLayout.LayoutParams(-1, -1));
        wrap.addView(frame, new FrameLayout.LayoutParams(10, 10, Gravity.CENTER));
        wrap.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                if (r - l != or - ol || b - t != ob - ot) v.post(new Runnable() { public void run() { layoutFrame(); } });
            }
        });

        ScrollView tsv = new ScrollView(a);
        trackList = new LinearLayout(a);
        trackList.setOrientation(LinearLayout.VERTICAL);
        trackList.setPadding(dp(12), dp(6), dp(12), dp(12));
        tsv.addView(trackList);

        View root = sh.build(t("po131_title"), wrap, tsv, false);
        sh.addTopIcon(Nv138Ed.I_RESET, t("po131_reset"), new Runnable() { public void run() { Nv156Ps.reset(st); applyTpl(st.tpl); rebuildPanel(); redraw(); NvUtil.toast(t("po131_reset")); } });
        sh.addTopIcon(Nv138Ed.I_SHARE, t("lv121_share"), new Runnable() { public void run() { export(true); } });
        d.setContentView(root);
        ui.fullWindow(d);
        // 1.22 vc32 (task 9): back asks Simpan / Batalkan proyek / Lanjut edit (1.01: fullscreen / panel close first)
        // r5-ed: key listener (Android <= 12) + OnBackInvokedCallback (Android 13+, gesture Back) -> same order + question as X
        Nv156EdBack.install(d, new Runnable() { public void run() { if (!sh.back()) askExit(); } });   // r5-ed
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface x) { closed = true; NvUtil.MAIN.postDelayed(new Runnable() { public void run() { pr.release(); } }, 300); } });
        rebuildTop();
        rebuildPanel();
        rebuildTracks();
        layoutFrame();
        d.show();
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() { baseline(); } }, 600);
        if (st.songs.isEmpty()) addSong();
    }

    /** Opens the tool that shows old tab k. */
    void openTab(int k) { for (int i = 0; i < TOOL_TAB.length; i++) if (TOOL_TAB[i] == k) { sh.open(tools[i]); return; } }

    // ------------------------------------------------------------------ 1.01 vc38: layer list (instead of a time ruler)
    void rebuildTracks() {
        if (trackList == null) return;
        trackList.removeAllViews();
        trackRow(Nv138Ed.I_TPL, t("ed138_t_tpl") + " \u00B7 " + t(Nv131PosterR.TPL_KEY[st.tpl]) + " \u00B7 " + Nv122LvR.St.RN[st.ratio], false, TAB_TPL, null);
        for (int i = st.texts.size() - 1; i >= 0; i--) {
            Nv131PosterR.Txt x = st.texts.get(i);
            trackRow(Nv138Ed.I_TEXT, x.s == null || x.s.length() == 0 ? t("ed138_t_text") : x.s, sel == x, 4, x);
        }
        if (st.quote) trackRow(Nv138Ed.I_LYRIC, t("ed138_t_lyric") + (st.quoteText == null || st.quoteText.length() == 0 ? "" : " \u00B7 " + st.quoteText.replace('\n', ' ')), false, 1, null);
        if (!st.songs.isEmpty()) trackRow(Nv138Ed.I_CARDS, t("ed138_t_cards") + " \u00B7 " + st.songs.size(), false, 2, null);
        int np = 0, ns = 0, nc = 0;
        List<String> names = new ArrayList<String>();
        for (Nv122LvR.Layer l : st.layers) names.add(l.kind == 1 ? f("po131_stk_n", ++ns) : l.kind == 2 ? f("po131_cut_n", ++nc) : f("pj122_photo_n", ++np));
        for (int i = st.layers.size() - 1; i >= 0; i--) trackRow(Nv138Ed.I_LAYERS, names.get(i), sel == st.layers.get(i), 0, st.layers.get(i));
        if (st.qr != Nv131PosterR.QR_NONE) trackRow(Nv138Ed.I_QR, t("ed138_t_qr"), false, 5, null);
        trackRow(Nv138Ed.I_BG, t("ed138_t_bg"), false, TAB_BG, null);
        LinearLayout add = new LinearLayout(a);
        add.setPadding(0, dp(8), 0, 0);
        trackList.addView(add);
        add.addView(sh.addPill(t("po138_add_text"), new View.OnClickListener() { public void onClick(View v) { openTab(4); } }));
        add.addView(sh.addPill(t("po138_add_layer"), new View.OnClickListener() { public void onClick(View v) { openTab(0); } }));
    }

    void trackRow(int icon, String label, boolean on, final int tabK, final Object pick) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(12), dp(8), dp(12), dp(8));
        int bgc = on ? Nv120.mix(th.card, th.acc | 0xFF000000, 0.25f) : th.card;
        r.setBackground(Nv120.box(bgc, dp(14), on ? th.acc | 0xFF000000 : th.line, 1));
        r.addView(new Nv138Ed.Icon(a, icon, th.acc | 0xFF000000), new LinearLayout.LayoutParams(dp(22), dp(22)));
        TextView tv = Nv120.one(a, label, 14, Nv120.on(bgc), on);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(10);
        r.addView(tv, tl);
        r.addView(Nv120.one(a, "\u203A", 18, Nv120.on2(bgc), false));
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (pick != null) sel = pick; redraw(); openTab(tabK); } });
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = dp(6);
        trackList.addView(r, rl);
    }

    // ------------------------------------------------------------------ 1.01 vc38: undo / redo (Ps JSON snapshot, cap 50)
    final Nv138Ed.Undo undo = new Nv138Ed.Undo(50);
    boolean applying, pendingCk;
    final java.util.Map<Integer, Nv122LvR.Layer> layerPool = new java.util.HashMap<Integer, Nv122LvR.Layer>();
    final java.util.Map<String, Nv131PosterR.PSong> songPool = new java.util.HashMap<String, Nv131PosterR.PSong>();
    final java.util.Map<String, Bitmap> bgPool = new java.util.HashMap<String, Bitmap>();
    final Runnable ck = new Runnable() { public void run() { checkpoint(); } };
    final Runnable trk = new Runnable() { public void run() { rebuildTracks(); } };

    void dirty() {
        if (applying || closed || sh == null) return;
        NvUtil.MAIN.removeCallbacks(ck);
        NvUtil.MAIN.postDelayed(ck, 350);
        pendingCk = true;
    }

    String snap() throws Exception {
        org.json.JSONObject j = Nv132Json.to(st, SKIP);
        org.json.JSONArray sg = new org.json.JSONArray();
        for (Nv131PosterR.PSong p : st.songs) { sg.put(p.s.id); songPool.put(p.s.id, p); }
        j.put("songs", sg);
        for (Nv122LvR.Layer l : st.layers) layerPool.put(l.seed, l);
        if (st.bgPhoto != null && st.bgUri != null) bgPool.put(st.bgUri.toString(), st.bgPhoto);
        return j.toString();
    }

    void baseline() { try { String s = snap(); undo.baseline(s); Nv156EdBack.baseline(this, s, undo.canU()); /* r5-ed */ } catch (Throwable e) { Log.w(TAG, "undo base", e); } refreshUndo(); }
    void checkpoint() {
        pendingCk = false;
        if (applying || closed) return;
        try { undo.commit(snap()); } catch (Throwable e) { Log.w(TAG, "undo snap", e); }
        refreshUndo();
    }
    void refreshUndo() { if (sh != null) sh.setUndo(undo.canU(), undo.canR()); }
    void doUndo() { NvUtil.MAIN.removeCallbacks(ck); checkpoint(); String s = undo.undo(); if (s == null) { NvUtil.toast(t("ed138_nothing_undo")); return; } applySnap(s); }
    void doRedo() { NvUtil.MAIN.removeCallbacks(ck); checkpoint(); String s = undo.redo(); if (s == null) { NvUtil.toast(t("ed138_nothing_redo")); return; } applySnap(s); }

    /** Puts a snapshot back: layer bitmaps (photos, cut-outs, stickers) and loaded songs are reused by seed / id. */
    void applySnap(String s) {
        applying = true;
        try {
            org.json.JSONObject j = new org.json.JSONObject(s);
            int oldRatio = st.ratio;
            Nv132Json.from(j, st, SKIP);
            for (Nv122LvR.Layer l : st.layers) {
                Nv122LvR.Layer o = layerPool.get(l.seed);
                if (o != null) { l.bmp = o.bmp; l.orig = o.orig; l.mask = o.mask; l.origW = o.origW; l.origH = o.origH; l.iw = o.iw; l.ih = o.ih; }
                if (l.bmp == null && l.kind != 1) { l.bmp = placeholder(); l.iw = l.bmp.getWidth(); l.ih = l.bmp.getHeight(); }
            }
            for (Nv122LvR.Layer l : st.layers) layerPool.put(l.seed, l);
            st.songs.clear();
            org.json.JSONArray sg = j.optJSONArray("songs");
            if (sg != null) for (int i = 0; i < sg.length(); i++) { Nv131PosterR.PSong p = songPool.get(sg.optString(i)); if (p != null) st.songs.add(p); }
            if (st.bg == Nv131PosterR.BG_PHOTO) { Bitmap b = st.bgUri == null ? null : bgPool.get(st.bgUri.toString()); st.bgPhoto = b != null ? b : placeholder(); }
            if (sel != null && !st.layers.contains(sel) && !st.texts.contains(sel)) sel = null;
            quoteLines.clear();
            refreshQr();
            rebuildTop(); rebuildPanel(); rebuildTracks();
            if (oldRatio != st.ratio) layoutFrame();
            if (pv != null) pv.invalidate();
        } catch (Throwable e) { Log.w(TAG, "undo apply", e); }
        finally { applying = false; }
        refreshUndo();
    }

    View header() {
        LinearLayout hd = new LinearLayout(a);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.setPadding(dp(6), dp(8), dp(12), dp(6));
        TextView back = Nv120.tv(a, "\u2039", 30, th.fg, false);
        back.setPadding(dp(12), 0, dp(10), dp(4));
        back.setContentDescription(t("lv121_close"));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { askExit(); } });
        hd.addView(back);
        hd.addView(Nv120.one(a, t("po131_title"), 21, th.fg, true), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView rs = Nv120.tv(a, "\u21BB", 22, th.fg, false);
        rs.setPadding(dp(12), dp(4), dp(12), dp(4));
        rs.setContentDescription(t("po131_reset"));
        rs.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv156Ps.reset(st); applyTpl(st.tpl); rebuildPanel(); redraw(); NvUtil.toast(t("po131_reset")); } });
        hd.addView(rs);
        TextView sh = Nv120.tv(a, "\u21EA", 22, th.fg, false);
        sh.setPadding(dp(12), dp(4), dp(12), dp(4));
        sh.setContentDescription(t("lv121_share"));
        sh.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { export(true); } });
        hd.addView(sh);
        TextView sv = ui.button(t("po131_save"), true);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, dp(42)); sl.leftMargin = dp(6);
        sv.setPadding(dp(20), 0, dp(20), 0);
        sv.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { export(false); } });
        hd.addView(sv, sl);
        return hd;
    }

    boolean moving() {
        Nv122Fx fx = st.fx;
        return !closed && (fx.is(Nv122Fx.STARS) || fx.is(Nv122Fx.CLOUDS) || fx.is(Nv122Fx.SUN) || fx.is(Nv122Fx.WATER) || st.live || st.tpl == Nv131PosterR.T_VOID);
    }

    long nowT() { return moving() ? android.os.SystemClock.uptimeMillis() - t0 : 1200; }

    void redraw() {
        if (pv != null) pv.invalidate();
        dirty();   // 1.01 vc38: every change ends in redraw() -> undo checkpoint (debounced)
        NvUtil.MAIN.removeCallbacks(trk); NvUtil.MAIN.postDelayed(trk, 200);
    }

    void layoutFrame() {
        // 1.01 vc38: the preview fills the free space of the editor shell
        int h = (wrap != null && wrap.getHeight() > 0 ? wrap.getHeight() : Math.round(ui.previewH() * 1.15f)) - dp(12);
        int maxW = (wrap != null && wrap.getWidth() > 0 ? wrap.getWidth() : a.getResources().getDisplayMetrics().widthPixels) - dp(24);
        float ar = st.W() / (float) st.H();
        int w = Math.round(h * ar);
        if (w > maxW) { w = maxW; h = Math.round(w / ar); }
        frame.setLayoutParams(new FrameLayout.LayoutParams(w, h, Gravity.CENTER));
        redraw();
    }

    // =================================================================== templates
    void applyTpl(int k) {
        st.tpl = k;
        st.lay = -1; st.lx = 0; st.ly = 0;   // 1.22 vc32: template / size / reset -> normal column
        boolean wide = st.W() > st.H();
        st.cs = 1f; st.qs = 1f;
        switch (k) {
            case Nv131PosterR.T_KRISTAL:
                st.qx = 0.5f; st.qy = 0.08f; st.qw = 0.80f; st.qAlign = Nv122LvR.AL_CENTER; st.cx = 0.5f; st.cy = wide ? 0.55f : 0.62f; st.card = Nv131PosterR.CARD_GLASS;
                place(0.5f, wide ? 0.35f : 0.38f, 0.40f, 0f); break;
            case Nv131PosterR.T_VOID:
                st.qx = 0.5f; st.qy = 0.06f; st.qw = 0.84f; st.qAlign = Nv122LvR.AL_CENTER; st.cx = 0.5f; st.cy = wide ? 0.62f : 0.70f; st.card = Nv131PosterR.CARD_GLASS;
                place(0.5f, 0.40f, 0.34f, 0f); break;
            case Nv131PosterR.T_QUOTE:
                st.qx = 0.5f; st.qy = wide ? 0.16f : 0.24f; st.qw = 0.84f; st.qAlign = Nv122LvR.AL_CENTER; st.cx = 0.5f; st.cy = wide ? 0.70f : 0.76f; st.card = Nv131PosterR.CARD_GLASS;
                st.qs = 1.1f; st.quote = true;
                place(0.82f, 0.12f, 0.22f, 8f); break;
            case Nv131PosterR.T_STATS:
                st.qx = 0.5f; st.qy = wide ? 0.80f : 0.84f; st.qw = 0.84f; st.qAlign = Nv122LvR.AL_CENTER; st.cx = 0.5f; st.cy = wide ? 0.18f : 0.16f; st.card = Nv131PosterR.CARD_GLASS;
                st.cs = wide ? 0.8f : 1f;
                place(0.5f, 0.72f, 0.26f, 0f); break;
            default:
                st.qx = wide ? 0.68f : 0.72f; st.qy = 0.10f; st.qw = 0.50f; st.qAlign = Nv122LvR.AL_LEFT; st.cx = 0.5f; st.cy = wide ? 0.60f : 0.58f; st.card = Nv131PosterR.CARD_GLASS;
                place(wide ? 0.25f : 0.30f, wide ? 0.32f : 0.24f, 0.42f, -6f);
        }
        if (k == Nv131PosterR.T_STATS) loadStats();
    }

    void place(float x, float y, float s, float rot) {
        List<Nv122LvR.Layer> ph = new ArrayList<Nv122LvR.Layer>();
        for (Nv122LvR.Layer l : st.layers) if (l.kind == 0) ph.add(l);   // stickers / cut-outs keep where the user put them
        int n = ph.size();
        for (int i = 0; i < n; i++) {
            Nv122LvR.Layer l = ph.get(i);
            float off = n == 1 ? 0 : (i - (n - 1) / 2f) * 0.10f;
            l.cx = x + off; l.cy = y + off * 0.5f; l.s = n == 1 ? s : s * 0.8f; l.rot = rot + (n == 1 ? 0 : (i % 2 == 0 ? -5 : 5));
        }
    }

    void rebuildTop() {
        if (tplRow == null) return;   // 1.01 vc38: rows live in the Template panel
        tplRow.removeAllViews();
        for (int i = 0; i < Nv131PosterR.N_TPL; i++) {
            final int k = i;
            ui.chip(tplRow, t(Nv131PosterR.TPL_KEY[i]), st.tpl == i, new View.OnClickListener() { public void onClick(View v) { Nv156Ps.switchTpl(Nv131Poster.this, k, st.ratio); rebuildTop(); rebuildPanel(); redraw(); } });   // r5-ps: keep choices
        }
        sizeRow.removeAllViews();
        for (final int r : Nv131PosterR.RATIOS) {
            ui.chip(sizeRow, Nv122LvR.St.RN[r], st.ratio == r, new View.OnClickListener() { public void onClick(View v) { Nv156Ps.switchTpl(Nv131Poster.this, st.tpl, r); rebuildTop(); layoutFrame(); } });   // r5-ps: keep choices
        }
        // 1.01 vc38: the old tab chips are the shell's bottom toolbar now
    }

    void rebuildPanel() {
        if (panel == null) return;
        panel.removeAllViews();
        switch (tab) {
            case TAB_TPL:   // 1.01 vc38: Template + Ukuran (were the rows above the tabs)
                panel.addView(ui.note(t("po131_tpl")));
                tplRow = ui.row(panel);
                panel.addView(ui.note(t("po131_size")));
                sizeRow = ui.row(panel);
                rebuildTop();
                break;
            case TAB_BG: layersTab(); break;
            case 0: layersTab(); break;
            case 1: lyricTab(); break;
            case 2: songsTab(); break;
            case 3: fxTab(); break;
            case 4: textTab(); break;
            default: qrTab();
        }
    }

    // =================================================================== Lapisan
    void layersTab() {
        if (tab == TAB_BG) {   // 1.01 vc38: Latar = the background part of the old Lapisan tab
        panel.addView(ui.note(t("po131_bg")));
        LinearLayout br = ui.row(panel);
        String[] bn = {t("po131_bg_tpl"), t("po131_bg_color"), t("po131_bg_photo"), t("po131_bg_cover")};
        for (int i = 0; i < 4; i++) {
            final int k = i;
            ui.chip(br, bn[i], st.bg == i, new View.OnClickListener() { public void onClick(View v) {
                if (k == Nv131PosterR.BG_PHOTO) {
                    Nv121Pick.pick(a, "image/*", new Nv120List.Cb<Uri>() { public void on(final Uri u) {
                        new Thread(new Runnable() { public void run() {
                            final Bitmap b = Nv122Ui.loadPhoto(a, u, 2048);
                            NvUtil.MAIN.post(new Runnable() { public void run() {
                                if (closed) return;
                                if (b == null) { NvUtil.toast(t("lv121_pick_fail")); return; }
                                st.bgPhoto = b; st.bgUri = u; st.bg = Nv131PosterR.BG_PHOTO; rebuildPanel(); redraw();
                            }});
                        }}, "nv131-bg").start();
                    }});
                    return;
                }
                st.bg = k; rebuildPanel(); redraw();
            }});
        }
        if (st.bg == Nv131PosterR.BG_COLOR) {
            LinearLayout sw = ui.row(panel);
            int[] cols = {th.acc | 0xFF000000, 0xFF1A1030, 0xFF0D2A2A, 0xFF2A0D1C, 0xFF102040, 0xFF3A2A10, 0xFF0A0A0A, 0xFFF5EFE6};
            ui.swatches(sw, cols, st.bgColor, new Nv120List.Cb<Integer>() { public void on(Integer c) { st.bgColor = c; redraw(); } });
            ui.customColor(panel, st.bgColor, new Nv120List.Cb<Integer>() { public void on(Integer c) { st.bgColor = c | 0xFF000000; redraw(); } });
        }
        return;
        }
        panel.addView(ui.head(t("pj122_layers")));
        panel.addView(ui.note(t("po131_layers_s")));
        LinearLayout ar = ui.row(panel);
        ui.chip(ar, t("pj122_add_photo"), false, new View.OnClickListener() { public void onClick(View v) { addLayer(); } });
        ui.chip(ar, t("po131_add_stk"), showStk && !stkSwap, new View.OnClickListener() { public void onClick(View v) { showStk = !(showStk && !stkSwap); stkSwap = false; rebuildPanel(); } });
        if (showStk && !stkSwap) stickerGrid(null);
        LinearLayout lr = ui.row(panel);
        int np = 0, ns = 0, nc = 0;
        for (int i = 0; i < st.layers.size(); i++) {
            final Nv122LvR.Layer l = st.layers.get(i);
            String nm = l.kind == 1 ? f("po131_stk_n", ++ns) : l.kind == 2 ? f("po131_cut_n", ++nc) : f("pj122_photo_n", ++np);
            ui.chip(lr, nm, sel == l, new View.OnClickListener() { public void onClick(View v) { sel = sel == l ? null : l; stkSwap = false; rebuildPanel(); redraw(); } });
        }
        if (sel instanceof Nv122LvR.Layer && st.layers.contains(sel)) {
            final Nv122LvR.Layer l = (Nv122LvR.Layer) sel;
            LinearLayout xr = ui.row(panel);
            ui.chip(xr, t("pj122_front"), false, new View.OnClickListener() { public void onClick(View v) { move(l, 1); } });
            ui.chip(xr, t("pj122_back"), false, new View.OnClickListener() { public void onClick(View v) { move(l, -1); } });
            ui.chip(xr, (l.glow ? "\u2713 " : "") + t("pj122_l_glow"), l.glow, new View.OnClickListener() { public void onClick(View v) { l.glow = !l.glow; rebuildPanel(); redraw(); } });
            ui.chip(xr, (l.outline ? "\u2713 " : "") + t("pj122_l_outline"), l.outline, new View.OnClickListener() { public void onClick(View v) { l.outline = !l.outline; rebuildPanel(); redraw(); } });
            ui.chip(xr, t("po131_remove"), false, new View.OnClickListener() { public void onClick(View v) { st.layers.remove(l); sel = null; rebuildPanel(); redraw(); } });
            if (l.kind == 0 && l.bmp != null) {
                LinearLayout cr = ui.row(panel);
                String lb = cutting == l && cutPct >= 0 ? f("po131_cutting", cutPct) : "\u2702 " + t("po131_cut");
                ui.chip(cr, lb, cutting == l, new View.OnClickListener() { public void onClick(View v) { cutOut(l); } });
            } else if (l.kind == 2) {
                LinearLayout cr = ui.row(panel);
                ui.chip(cr, t("po131_uncut"), false, new View.OnClickListener() { public void onClick(View v) { unCut(l); } });
            } else if (l.kind == 1) {
                panel.addView(ui.note(t("po131_stk_style")));
                LinearLayout sr = ui.row(panel);
                String[] sn = {t("po131_st_neon"), t("po131_t_kristal"), t("po131_st_gold")};
                for (int i = 0; i < Nv131Sticker.N_ST; i++) {
                    final int k = i;
                    ui.chip(sr, sn[i], l.stkStyle == i, new View.OnClickListener() { public void onClick(View v) { l.stkStyle = k; rebuildPanel(); redraw(); } });
                }
                LinearLayout pr2 = ui.row(panel);
                ui.chip(pr2, t("po131_stk_pick"), stkSwap, new View.OnClickListener() { public void onClick(View v) { stkSwap = !stkSwap; showStk = false; rebuildPanel(); } });
                if (stkSwap) stickerGrid(l);
            }
        }
    }

    /** Grid of the NovarioN stickers; swap == null adds a new sticker layer, else changes that sticker. */
    void stickerGrid(final Nv122LvR.Layer swap) {
        panel.addView(ui.note(t("po131_stk_s")));
        int style = swap != null ? swap.stkStyle : Nv131Sticker.ST_NEON;
        LinearLayout row = null;
        int per = 5;
        for (int i = 0; i < Nv131Sticker.N; i++) {
            if (i % per == 0) {
                row = new LinearLayout(a);
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, dp(58)); rl.topMargin = dp(6);
                panel.addView(row, rl);
            }
            final int k = i;
            View tv = Nv131Sticker.thumb(a, k, style, st.acc);
            boolean on = swap != null && swap.stk == k;
            tv.setBackground(Nv120.box(on ? Nv120.mix(th.card2, th.acc, 0.25f) : th.card2, dp(14), on ? th.acc : th.line, 1));
            tv.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (swap != null) { swap.stk = k; stkSwap = false; rebuildPanel(); redraw(); return; }
                addSticker(k);
            }});
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -1, 1f); tl.rightMargin = dp(6);
            row.addView(tv, tl);
        }
        if (row != null) for (int j = Nv131Sticker.N % per; j > 0 && j < per; j++) row.addView(new View(a), new LinearLayout.LayoutParams(0, -1, 1f));
    }

    void addSticker(int k) {
        if (st.layers.size() >= MAX_LAYERS) { NvUtil.toast(f("pj122_max_layers", MAX_LAYERS)); return; }
        Nv122LvR.Layer l = new Nv122LvR.Layer();
        l.kind = 1; l.stk = k; l.stkStyle = Nv131Sticker.ST_NEON; l.iw = 1; l.ih = 1;
        int n = 0; for (Nv122LvR.Layer o : st.layers) if (o.kind == 1) n++;
        l.s = 0.20f; l.rot = (n % 2 == 0 ? -8f : 10f);
        l.cx = Nv131PosterR.clamp(0.22f + 0.18f * (n % 4)); l.cy = Nv131PosterR.clamp(0.14f + 0.10f * ((n / 4) % 3));
        st.layers.add(l);
        sel = l; showStk = false; rebuildPanel(); redraw();
    }

    /** "Potong orang": on-device cut-out (existing app engine), the photo layer becomes the person only. */
    void cutOut(final Nv122LvR.Layer l) {
        if (cutting != null) return;
        cutting = l; cutPct = 0; rebuildPanel();
        final Bitmap src = l.bmp;
        final int W = Math.max(1, pv.getWidth()), H = Math.max(1, pv.getHeight());
        new Thread(new Runnable() { public void run() {
            final Nv131Cut.Res r = Nv131Cut.run(a, src, new Nv131Cut.Prog() { public void on(final int pct) {
                if (pct == cutPct) return;
                cutPct = pct;
                NvUtil.MAIN.post(new Runnable() { public void run() { if (!closed && tab == 0 && sel == l) rebuildPanel(); } });
            }});
            NvUtil.MAIN.post(new Runnable() { public void run() {
                cutting = null; cutPct = -1;
                if (closed) return;
                if (r.code == Nv131Cut.NO_SUBJECT) NvUtil.toast(t("po131_cut_none"));
                else if (r.code != Nv131Cut.OK || r.bmp == null || !st.layers.contains(l)) NvUtil.toast(t("po131_cut_fail"));
                else {
                    // keep the person where it was on the poster: shrink to the crop and move the centre to the crop's centre
                    float w0 = l.w(W, H), h0 = l.h(W, H);
                    float ox = (r.cropL + r.cropW / 2f - 0.5f) * w0, oy = (r.cropT + r.cropH / 2f - 0.5f) * h0;
                    double rr = Math.toRadians(l.rot);
                    float dx = (float) (ox * Math.cos(rr) - oy * Math.sin(rr)), dy = (float) (ox * Math.sin(rr) + oy * Math.cos(rr));
                    l.orig = l.bmp; l.origW = l.iw; l.origH = l.ih;
                    l.bmp = r.bmp; l.iw = r.bmp.getWidth(); l.ih = r.bmp.getHeight(); l.mask = null;
                    l.s = l.s * r.cropW; l.cx += dx / W; l.cy += dy / H;
                    l.kind = 2;
                    NvUtil.toast(t("po131_cut_done"));
                }
                rebuildPanel(); redraw();
            }});
        }}, "nv131-cut").start();
    }

    void unCut(Nv122LvR.Layer l) {
        if (l.orig == null) return;
        l.bmp = l.orig; l.iw = l.origW; l.ih = l.origH; l.orig = null; l.mask = null; l.kind = 0;
        rebuildPanel(); redraw();
    }

    void move(Nv122LvR.Layer l, int dir) {
        int i = st.layers.indexOf(l), j = i + dir;
        if (i < 0 || j < 0 || j >= st.layers.size()) return;
        st.layers.remove(i); st.layers.add(j, l);
        rebuildPanel(); redraw();
    }

    void addLayer() {
        if (st.layers.size() >= MAX_LAYERS) { NvUtil.toast(f("pj122_max_layers", MAX_LAYERS)); return; }
        Nv121Pick.pick(a, "image/*", new Nv120List.Cb<Uri>() { public void on(final Uri u) {
            new Thread(new Runnable() { public void run() {
                final Bitmap b = Nv122Ui.loadPhoto(a, u, 1600);
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (closed) return;
                    if (b == null) { NvUtil.toast(t("lv121_pick_fail")); return; }
                    Nv122LvR.Layer l = new Nv122LvR.Layer();
                    l.u = u; l.bmp = b; l.iw = b.getWidth(); l.ih = b.getHeight();
                    st.layers.add(l);
                    applyLayerDefault(l, st.layers.size() - 1);
                    sel = l; rebuildPanel(); redraw();
                }});
            }}, "nv131-layer").start();
        }});
    }

    void applyLayerDefault(Nv122LvR.Layer l, int i) {
        boolean wide = st.W() > st.H();
        float[][] pos = {{wide ? 0.25f : 0.30f, wide ? 0.32f : 0.24f, 0.42f, -6f}, {0.5f, 0.38f, 0.40f, 0f}, {0.5f, 0.40f, 0.34f, 0f}, {0.82f, 0.12f, 0.22f, 8f}, {0.5f, 0.72f, 0.26f, 0f}};
        float[] q = pos[st.tpl];
        l.cx = Nv131PosterR.clamp(q[0] + (i % 3) * 0.08f); l.cy = Nv131PosterR.clamp(q[1] + (i % 3) * 0.05f); l.s = q[2]; l.rot = q[3];
    }

    // =================================================================== Lirik
    void lyricTab() {
        LinearLayout tr = ui.row(panel);
        ui.chip(tr, (st.quote ? "\u2713 " : "") + t("po131_quote_on"), st.quote, new View.OnClickListener() { public void onClick(View v) { st.quote = !st.quote; rebuildPanel(); redraw(); } });
        if (!st.quote) return;
        if (st.songs.size() > 1) {
            panel.addView(ui.note(t("po131_quote_song")));
            LinearLayout sr = ui.row(panel);
            for (int i = 0; i < st.songs.size(); i++) {
                final int k = i;
                ui.chip(sr, ellip(st.songs.get(i).s.title), st.quoteSong == i, new View.OnClickListener() { public void onClick(View v) { st.quoteSong = k; quoteLines.clear(); st.quoteText = ""; rebuildPanel(); redraw(); } });
            }
        }
        if (!st.songs.isEmpty()) {
            Nv131PosterR.PSong s = st.songs.get(Math.max(0, Math.min(st.quoteSong, st.songs.size() - 1)));
            Nv121Lrc.Lyrics L = s.L;
            if (L == null) panel.addView(ui.note(t("po131_lines_wait")));
            else if (L.empty()) panel.addView(ui.note(t("po131_lines_none")));
            else {
                panel.addView(ui.note(t("po131_lines")));
                LinearLayout list = new LinearLayout(a);
                list.setOrientation(LinearLayout.VERTICAL);
                int shown = 0;
                String prev = null;
                for (int i = 0; i < L.lines.size() && shown < 60; i++) {
                    final String tx = L.lines.get(i).text == null ? "" : L.lines.get(i).text.trim();
                    if (tx.length() == 0 || tx.equals(prev)) continue;
                    prev = tx; shown++;
                    final int k = i;
                    boolean on = quoteLines.contains(k);
                    TextView r = Nv120.tv(a, tx, 14, on ? th.onAcc : Nv120.on(th.card2), on);
                    r.setPadding(dp(12), dp(8), dp(12), dp(8));
                    r.setBackground(Nv120.box(on ? th.acc : th.card2, dp(12), on ? 0 : th.line, 1));
                    r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { toggleLine(k); } });
                    LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = dp(4);
                    list.addView(r, rl);
                }
                ScrollView ls = new ScrollView(a);
                ls.addView(list);
                ls.setOnTouchListener(new View.OnTouchListener() { public boolean onTouch(View v, MotionEvent e) { v.getParent().requestDisallowInterceptTouchEvent(true); return false; } });
                panel.addView(ls, new LinearLayout.LayoutParams(-1, dp(220)));
            }
        }
        final EditText q = new EditText(a);
        q.setHint(t("po131_quote_hint"));
        q.setText(quoteLines.isEmpty() ? st.quoteText : "");
        q.setTextColor(Nv120.on(th.card2)); q.setHintTextColor(Nv120.on2(th.card2));
        q.setBackground(Nv120.box(th.card2, dp(14), th.line, 1));
        q.setPadding(dp(14), dp(10), dp(14), dp(10));
        q.setMaxLines(4);
        q.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a1, int b, int c) {}
            public void onTextChanged(CharSequence s, int a1, int b, int c) {}
            public void afterTextChanged(Editable e) { if (q.hasFocus()) { quoteLines.clear(); st.quoteText = e.toString(); redraw(); } }
        });
        LinearLayout.LayoutParams ql = new LinearLayout.LayoutParams(-1, -2); ql.topMargin = dp(10);
        panel.addView(q, ql);
        // font (7 bundled OFL fonts), colour, alignment, size, width
        panel.addView(ui.note(t("pj122_font")));
        LinearLayout fr = ui.row(panel);
        for (int i = 0; i < Nv122Font.N; i++) {
            final int k = i;
            TextView c = ui.chip(fr, Nv122Font.NAMES[i], st.font == i, new View.OnClickListener() { public void onClick(View v) { st.font = k; rebuildPanel(); redraw(); } });
            c.setTypeface(Nv122Font.ui(i));
        }
        panel.addView(ui.note(t("pj122_lcolor")));
        LinearLayout cr = ui.row(panel);
        int[] base = Nv121Render.COLORS;
        int[] cols = new int[base.length + 1]; cols[0] = th.acc | 0xFF000000; System.arraycopy(base, 0, cols, 1, base.length);
        ui.swatches(cr, cols, st.qColor, new Nv120List.Cb<Integer>() { public void on(Integer c) { st.qColor = c; redraw(); } });
        panel.addView(ui.note(t("pj122_align")));
        LinearLayout alr = ui.row(panel);
        String[] an = {t("pj122_al_l"), t("pj122_al_c"), t("pj122_al_r")};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            ui.chip(alr, an[i], st.qAlign == i, new View.OnClickListener() { public void onClick(View v) { st.qAlign = k; rebuildPanel(); redraw(); } });
        }
        panel.addView(ui.note(t("po131_qsize")));
        panel.addView(ui.seek(Math.round((st.qs - 0.5f) / 1.5f * 100), new Nv120List.Cb<Integer>() { public void on(Integer v) { st.qs = 0.5f + 1.5f * v / 100f; redraw(); } }), new LinearLayout.LayoutParams(-1, dp(36)));
        panel.addView(ui.note(t("po131_qwidth")));
        panel.addView(ui.seek(Math.round((st.qw - 0.3f) / 0.65f * 100), new Nv120List.Cb<Integer>() { public void on(Integer v) { st.qw = 0.3f + 0.65f * v / 100f; redraw(); } }), new LinearLayout.LayoutParams(-1, dp(36)));
    }

    void toggleLine(int k) {
        if (quoteLines.contains(k)) quoteLines.remove(Integer.valueOf(k));
        else { if (quoteLines.size() >= MAX_QUOTE_LINES) quoteLines.remove(0); quoteLines.add(k); }
        java.util.Collections.sort(quoteLines);
        Nv131PosterR.PSong s = st.songs.get(Math.max(0, Math.min(st.quoteSong, st.songs.size() - 1)));
        StringBuilder b = new StringBuilder();
        Nv121Lrc.Lyrics L = s.L;
        if (L != null) for (int i : quoteLines) if (i < L.lines.size()) { if (b.length() > 0) b.append('\n'); b.append(L.lines.get(i).text.trim()); }
        st.quoteText = b.toString();
        rebuildPanel(); redraw();
    }

    static String ellip(String s) { if (s == null) return ""; return s.length() > 22 ? s.substring(0, 21) + "\u2026" : s; }

    // =================================================================== Lagu
    void songsTab() {
        panel.addView(ui.note(f("po131_max_songs", MAX_SONGS)));
        for (int i = 0; i < st.songs.size(); i++) {
            final Nv131PosterR.PSong s = st.songs.get(i);
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(12), dp(8), dp(8), dp(8));
            r.setBackground(Nv120.box(th.card2, dp(14), th.line, 1));
            LinearLayout tx = new LinearLayout(a); tx.setOrientation(LinearLayout.VERTICAL);
            tx.addView(Nv120.one(a, (i + 1) + ".  " + s.s.title, 15, Nv120.on(th.card2), true));
            tx.addView(Nv120.one(a, s.s.artist == null ? "" : s.s.artist, 12, Nv120.on2(th.card2), false));
            r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            LinearLayout cr = new LinearLayout(a);
            ui.chip(cr, t("po131_remove"), false, new View.OnClickListener() { public void onClick(View v) {
                st.songs.remove(s); if (st.quoteSong >= st.songs.size()) st.quoteSong = 0; quoteLines.clear(); refreshQr(); rebuildPanel(); redraw(); } });
            r.addView(cr);
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = dp(6);
            panel.addView(r, rl);
        }
        TextView add = ui.button(t("po131_add_song"), false);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, dp(46)); al.topMargin = dp(10);
        panel.addView(add, al);
        add.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { addSong(); } });
        panel.addView(ui.head(t("po131_cards")));
        LinearLayout cr = ui.row(panel);
        int[] ck = Nv132Cards.ORDER;   // 1.22 vc32: 6 NovarioN styles + Klasik (old card) + Sembunyikan
        String[] cn = new String[ck.length];
        for (int i = 0; i < ck.length; i++) cn[i] = t(Nv132Cards.KEYS[i]);
        for (int i = 0; i < cn.length; i++) {
            final int k = ck[i];
            ui.chip(cr, cn[i], st.card == k, new View.OnClickListener() { public void onClick(View v) { st.card = k; rebuildPanel(); redraw(); } });
        }
        if (st.card == Nv131PosterR.CARD_3D) {
            panel.addView(ui.note(t("po131_tilt")));
            panel.addView(ui.seek(Math.round(st.tilt * 100), new Nv120List.Cb<Integer>() { public void on(Integer v) { st.tilt = v / 100f; redraw(); } }), new LinearLayout.LayoutParams(-1, dp(36)));
        }
        Nv156Ps.modeUi(this, panel);   // r5-ps: Atur bersama / Atur sendiri-sendiri
        if (st.card != Nv131PosterR.CARD_NONE && st.tpl != Nv131PosterR.T_STATS) {   // 1.22 vc32 (task 4): Acak posisi kartu lagu
            LinearLayout sr = ui.row(panel);
            ui.chip(sr, "\u21C4  " + t("po132_shuffle") + (st.lay >= 0 ? "  (" + (st.lay + 1) + "/5)" : ""), st.lay >= 0, new View.OnClickListener() { public void onClick(View v) {
                st.lay = (st.lay + 1) % 5; st.lx = 0; st.ly = 0; Nv156Ps.onShuffle(st); rebuildPanel(); redraw(); NvUtil.toast(f("po132_lay", st.lay + 1)); } });   // r5-ps: onShuffle
            if (st.lay >= 0) ui.chip(sr, t("po132_lay_off"), false, new View.OnClickListener() { public void onClick(View v) { st.lay = -1; st.lx = 0; st.ly = 0; Nv156Ps.onShuffle(st); rebuildPanel(); redraw(); } });   // r5-ps: onShuffle
        }
        Nv156Ps.sizeUi(this, panel);     // r5-ps: Card size (selected card in Atur sendiri-sendiri, else all as before)
        Nv156Ps.colourUi(this, panel);   // r5-ps: Warna kartu / Warna pinggiran
    }

    void addSong() {
        if (st.songs.size() >= MAX_SONGS) { NvUtil.toast(f("po131_max_songs", MAX_SONGS)); return; }
        Nv122.pickSong(a, null, new Nv120List.Cb<Nv122.Song>() { public void on(final Nv122.Song s) {
            if (closed) return;
            for (Nv131PosterR.PSong o : st.songs) if (o.s.id.equals(s.id)) { NvUtil.toast(t("pj122_dup")); return; }
            final Nv131PosterR.PSong ps = new Nv131PosterR.PSong(s);
            st.songs.add(ps);
            refreshQr(); rebuildPanel(); redraw();
            loadSong(ps);
        }});
    }

    void loadSong(final Nv131PosterR.PSong ps) {
        final Nv122.Song s = ps.s;
        {
            new Thread(new Runnable() { public void run() {
                try { ps.cover = Nv122Ui.loadCover(s.cover); } catch (Throwable e) { Log.w(TAG, "cover", e); }
                post();
                try { ps.playMs = playMs(s.id); } catch (Throwable ignored) {}
                Nv121Lrc.Lyrics ly = null;
                try { ly = Nv121Lrc.load(s.id, s.title, s.artist, s.dur); } catch (Throwable e) { Log.w(TAG, "lrc", e); }
                ps.L = ly == null ? new Nv121Lrc.Lyrics() : ly;
                post();
            }}, "nv131-song").start();
        }
    }

    void post() { NvUtil.MAIN.post(new Runnable() { public void run() { if (closed) return; if (tab == 1) rebuildPanel(); redraw(); } }); }

    static long playMs(String id) {
        List<String[]> r = Nv120.q("SELECT IFNULL(totalPlayTime, 0) FROM song WHERE id = ?", id);
        if (r == null || r.isEmpty() || r.get(0).length == 0 || r.get(0)[0] == null) return 0;
        try { return Long.parseLong(r.get(0)[0]); } catch (Throwable e) { return 0; }
    }

    void loadStats() {
        final List<Nv131PosterR.PSong> l = new ArrayList<Nv131PosterR.PSong>(st.songs);
        new Thread(new Runnable() { public void run() {
            for (Nv131PosterR.PSong s : l) try { s.playMs = playMs(s.s.id); } catch (Throwable ignored) {}
            post();
        }}, "nv131-stats").start();
    }

    // =================================================================== Efek
    void fxTab() {
        panel.addView(ui.note(t("fx122_sub")));
        Nv122Fx.rows(ui, panel, st.fx, new int[]{Nv122Fx.WATER, Nv122Fx.STARS, Nv122Fx.CLOUDS, Nv122Fx.SUN, Nv122Fx.GLOW}, new Runnable() { public void run() { redraw(); } });
        Nv157Ps.fmtUi(this, panel);   // r6-ps: "Poster hidup" toggle removed (motion always on); Live Photo / MP4 / GIF / Gambar diam
    }

    // =================================================================== Teks
    void textTab() {
        LinearLayout ar = ui.row(panel);
        ui.chip(ar, t("po131_add_text"), false, new View.OnClickListener() { public void onClick(View v) {
            if (st.texts.size() >= MAX_TEXTS) { NvUtil.toast(f("po131_max_texts", MAX_TEXTS)); return; }
            Nv131PosterR.Txt x = new Nv131PosterR.Txt(); x.s = t("po131_text_ph"); x.y = 0.12f + 0.08f * st.texts.size();
            st.texts.add(x); sel = x; rebuildPanel(); redraw();
        }});
        ui.chip(ar, (st.brand ? "\u2713 " : "") + t("po131_brand"), st.brand, new View.OnClickListener() { public void onClick(View v) { st.brand = !st.brand; rebuildPanel(); redraw(); } });
        for (final Nv131PosterR.Txt x : st.texts) {
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(10), dp(8), dp(10), dp(8));
            box.setBackground(Nv120.box(sel == x ? Nv120.mix(th.card2, th.acc, 0.12f) : th.card2, dp(14), sel == x ? th.acc : th.line, 1));
            final EditText e = new EditText(a);
            e.setText(x.s);
            e.setTextColor(Nv120.on(th.card2));
            e.setBackground(null);
            e.setMaxLines(3);
            e.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a1, int b, int c) {}
                public void onTextChanged(CharSequence s, int a1, int b, int c) {}
                public void afterTextChanged(Editable ed) { x.s = ed.toString(); redraw(); }
            });
            e.setOnFocusChangeListener(new View.OnFocusChangeListener() { public void onFocusChange(View v, boolean f) { if (f && sel != x) { sel = x; redraw(); } } });
            box.addView(e);
            LinearLayout r = ui.row(box);
            ui.chip(r, "A\u2212", false, new View.OnClickListener() { public void onClick(View v) { x.size = Math.max(0.5f, x.size - 0.15f); redraw(); } });
            ui.chip(r, "A+", false, new View.OnClickListener() { public void onClick(View v) { x.size = Math.min(3f, x.size + 0.15f); redraw(); } });
            ui.chip(r, (x.bold ? "\u2713 " : "") + t("po131_bold"), x.bold, new View.OnClickListener() { public void onClick(View v) { x.bold = !x.bold; rebuildPanel(); redraw(); } });
            ui.chip(r, t("po131_remove"), false, new View.OnClickListener() { public void onClick(View v) { st.texts.remove(x); if (sel == x) sel = null; rebuildPanel(); redraw(); } });
            LinearLayout cr = ui.row(box);
            int[] base = Nv121Render.COLORS;
            int[] cols = new int[base.length + 1]; cols[0] = th.acc | 0xFF000000; System.arraycopy(base, 0, cols, 1, base.length);
            ui.swatches(cr, cols, x.color, new Nv120List.Cb<Integer>() { public void on(Integer c) { x.color = c; redraw(); } });
            LinearLayout fr = ui.row(box);
            ui.chip(fr, "Sans", x.font < 0, new View.OnClickListener() { public void onClick(View v) { x.font = -1; rebuildPanel(); redraw(); } });
            for (int i = 0; i < Nv122Font.N; i++) {
                final int k = i;
                TextView c = ui.chip(fr, Nv122Font.NAMES[i], x.font == i, new View.OnClickListener() { public void onClick(View v) { x.font = k; rebuildPanel(); redraw(); } });
                c.setTypeface(Nv122Font.ui(i));
            }
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(8);
            panel.addView(box, bl);
        }
    }

    // =================================================================== QR
    void qrTab() {
        LinearLayout r = ui.row(panel);
        String[] qn = {t("po131_qr_none"), t("po131_qr_listen"), t("po131_qr_list")};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            ui.chip(r, qn[i], st.qr == i, new View.OnClickListener() { public void onClick(View v) {
                int old = st.qr; st.qr = k;
                if (!refreshQr()) st.qr = old;
                rebuildPanel(); redraw();
            }});
        }
        panel.addView(ui.note(t("po131_qr_s")));
        if (st.qr != Nv131PosterR.QR_NONE) {
            panel.addView(ui.note(t("po131_qr_pos")));
            LinearLayout pr2 = ui.row(panel);
            String[] pn = {t("po131_p_br"), t("po131_p_bl"), t("po131_p_tr"), t("po131_p_tl")};
            for (int i = 0; i < 4; i++) {
                final int k = i;
                ui.chip(pr2, pn[i], st.qrPos == i, new View.OnClickListener() { public void onClick(View v) { st.qrPos = k; rebuildPanel(); redraw(); } });
            }
        }
    }

    static final String INVITE_PREFIX = "https://natanaelsimarmata.github.io/NovarioN/listen?code=";   // same as Nv103.INVITE_PREFIX

    /** false = this QR can't be made right now (toast shown). */
    boolean refreshQr() {
        if (st.qr == Nv131PosterR.QR_LISTEN) {
            String room = Nv113.roomCode();
            if (room == null) { NvUtil.toast(t("lt113_noroom")); st.qrUrl = null; return false; }
            st.qrUrl = INVITE_PREFIX + Uri.encode(room);
        } else if (st.qr == Nv131PosterR.QR_LIST) {
            if (st.songs.isEmpty()) { NvUtil.toast(t("po131_need_song")); st.qrUrl = null; return false; }
            StringBuilder ids = new StringBuilder();
            for (int i = 0; i < st.songs.size(); i++) { if (i > 0) ids.append('.'); ids.append(st.songs.get(i).s.id); }
            st.qrUrl = Nv120List.SHARE_BASE + "?t=" + Uri.encode(t("po131_title")) + "&s=" + ids;
        } else st.qrUrl = null;
        return true;
    }

    // =================================================================== touch: tap to pick, drag, pinch (+ rotate photos)
    Object tgt; float lx, ly, d0, a0, s0, r0; boolean two;

    Object hit(float x, float y) {
        for (int i = pr.textBoxes.size() - 1; i >= 0 && i < st.texts.size(); i--) {
            RectF r = new RectF(pr.textBoxes.get(i)); r.inset(-dp(10), -dp(10));
            if (r.width() > dp(20) && r.contains(x, y)) return st.texts.get(i);
        }
        RectF q = new RectF(pr.quoteBox); q.inset(-dp(10), -dp(10));
        if (st.quote && q.width() > dp(20) && q.contains(x, y)) return pr.quoteBox;
        RectF c = new RectF(pr.cardsBox); c.inset(-dp(8), -dp(8));
        if (st.cmode == 1) { Object pc = Nv156Ps.hit(this, x, y); if (pc != null) return pc; }   // r5-ps: one card
        else if (c.width() > dp(20) && c.contains(x, y)) return pr.cardsBox;
        int W = pv.getWidth(), H = pv.getHeight();
        for (int i = st.layers.size() - 1; i >= 0; i--) {
            Nv122LvR.Layer l = st.layers.get(i);
            double r = Math.toRadians(-l.rot);
            float dx = x - l.cx * W, dy = y - l.cy * H;
            float qx = (float) (dx * Math.cos(r) - dy * Math.sin(r)), qy = (float) (dx * Math.sin(r) + dy * Math.cos(r));
            if (Math.abs(qx) <= l.w(W, H) / 2 + dp(6) && Math.abs(qy) <= l.h(W, H) / 2 + dp(6)) return l;
        }
        return null;
    }

    boolean touch(View v, MotionEvent e) {
        int W = v.getWidth(), H = v.getHeight();
        if (W <= 0 || H <= 0) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                Object h = hit(e.getX(), e.getY());
                // a photo picked in Lapisan stays the target wherever the finger lands (like Video lirik)
                if (sel instanceof Nv122LvR.Layer && st.layers.contains(sel) && !(h instanceof Nv131PosterR.Txt) && h != pr.quoteBox && h != pr.cardsBox && !(h instanceof Nv156PsCard)) h = sel;   // r5-ps
                tgt = h;
                if (h != sel) { boolean pcs = h instanceof Nv156PsCard || sel instanceof Nv156PsCard; sel = h; if (tab == 0 || tab == 4 || (tab == 2 && pcs)) rebuildPanel(); }   // r5-ps: card picked -> Kartu lagu panel follows
                lx = e.getX(); ly = e.getY(); two = false;
                v.getParent().requestDisallowInterceptTouchEvent(true);
                redraw();
                return true;
            }
            case MotionEvent.ACTION_POINTER_DOWN:
                if (e.getPointerCount() >= 2 && tgt != null) {
                    two = true; d0 = Nv122Lv.dist(e); a0 = Nv122Lv.angle(e);
                    if (tgt instanceof Nv122LvR.Layer) { s0 = ((Nv122LvR.Layer) tgt).s; r0 = ((Nv122LvR.Layer) tgt).rot; }
                    else if (tgt instanceof Nv131PosterR.Txt) s0 = ((Nv131PosterR.Txt) tgt).size;
                    else if (tgt instanceof Nv156PsCard) { s0 = ((Nv156PsCard) tgt).ks; r0 = ((Nv156PsCard) tgt).rot; }   // r5-ps
                    else if (tgt == pr.quoteBox) s0 = st.qs; else s0 = st.cs;
                }
                return true;
            case MotionEvent.ACTION_MOVE: {
                if (tgt == null) return true;
                if (two && e.getPointerCount() >= 2 && d0 > 0) {
                    float k = Nv122Lv.dist(e) / d0;
                    if (tgt instanceof Nv122LvR.Layer) { Nv122LvR.Layer l = (Nv122LvR.Layer) tgt; l.s = Math.max(0.08f, Math.min(2.2f, s0 * k)); l.rot = r0 + (Nv122Lv.angle(e) - a0); }
                    else if (tgt instanceof Nv131PosterR.Txt) ((Nv131PosterR.Txt) tgt).size = Math.max(0.5f, Math.min(3f, s0 * k));
                    else if (tgt instanceof Nv156PsCard) Nv156Ps.pinch((Nv156PsCard) tgt, s0 * k, r0 + (Nv122Lv.angle(e) - a0));   // r5-ps
                    else if (tgt == pr.quoteBox) st.qs = Math.max(0.5f, Math.min(2.2f, s0 * k));
                    else st.cs = Math.max(0.5f, Math.min(1.6f, s0 * k));
                } else if (!two) {
                    float dx = (e.getX() - lx) / W, dy = (e.getY() - ly) / H;
                    if (tgt instanceof Nv122LvR.Layer) { Nv122LvR.Layer l = (Nv122LvR.Layer) tgt; l.cx = Math.max(-0.2f, Math.min(1.2f, l.cx + dx)); l.cy = Math.max(-0.2f, Math.min(1.2f, l.cy + dy)); }
                    else if (tgt instanceof Nv131PosterR.Txt) { Nv131PosterR.Txt x = (Nv131PosterR.Txt) tgt; x.x = Math.max(0.05f, Math.min(0.95f, x.x + dx)); x.y = Math.max(0.02f, Math.min(0.98f, x.y + dy)); }
                    else if (tgt instanceof Nv156PsCard) Nv156Ps.drag((Nv156PsCard) tgt, dx, dy);   // r5-ps
                    else if (tgt == pr.quoteBox) { st.qx = Math.max(0.05f, Math.min(0.95f, st.qx + dx)); st.qy = Math.max(0f, Math.min(0.95f, st.qy + dy)); }
                    else if (st.lay >= 0) { st.lx = Math.max(-0.5f, Math.min(0.5f, st.lx + dx)); st.ly = Math.max(-0.5f, Math.min(0.5f, st.ly + dy)); }   // shuffled layout: move it as a whole
                    else { st.cx = Math.max(0.1f, Math.min(0.9f, st.cx + dx)); st.cy = Math.max(0f, Math.min(0.95f, st.cy + dy)); }
                    lx = e.getX(); ly = e.getY();
                }
                redraw();
                return true;
            }
            case MotionEvent.ACTION_POINTER_UP: d0 = 0; return true;
            case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: two = false; d0 = 0; return true;
        }
        return false;
    }

    void drawSel(Canvas c, int W, int H) {
        if (sel == null) return;
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        float U = Math.min(W, H);
        p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(U * 0.005f); p.setColor(0xE6FFFFFF);
        p.setPathEffect(new android.graphics.DashPathEffect(new float[]{U * 0.02f, U * 0.012f}, 0));
        if (Nv156Ps.drawSel(this, c, p, sel)) return;   // r5-ps
        if (sel instanceof Nv122LvR.Layer && st.layers.contains(sel)) {
            float[] q = ((Nv122LvR.Layer) sel).corners(W, H);
            android.graphics.Path pa = new android.graphics.Path(); pa.moveTo(q[0], q[1]); pa.lineTo(q[2], q[3]); pa.lineTo(q[6], q[7]); pa.lineTo(q[4], q[5]); pa.close();
            c.drawPath(pa, p);
        } else if (sel instanceof Nv131PosterR.Txt) {
            int i = st.texts.indexOf(sel);
            if (i >= 0 && i < pr.textBoxes.size()) c.drawRect(pr.textBoxes.get(i), p);
        } else if (sel == pr.quoteBox) c.drawRect(pr.quoteBox, p);
        else if (sel == pr.cardsBox) c.drawRect(pr.cardsBox, p);
    }

    // =================================================================== export: still PNG / JPG, MP4 loop, GIF loop
    void export(final boolean share) {
        if (exporting) return;
        if (st.songs.isEmpty()) { NvUtil.toast(t("po131_need_song")); return; }
        final int ofmt = Nv157PsPure.norm(st.ofmt);   // r6-ps
        final Nv156Ex.Pick exP = ofmt == Nv157PsPure.F_MP4 ? Nv156Ex.gate(a, st.liveSec * 1000L, st.W(), st.H(), true, new Runnable() { public void run() { export(share); } }) : Nv156Ex.NONE; if (exP == null) return;   // r5-ex: MP4 export settings (r6-ps: MP4 only, now with audio)
        final Nv131PosterR.Ps s = st.copy();
        final Context ac = a.getApplicationContext();
        final String name = "NovarioN Poster - " + (s.songs.get(0).s.title == null ? "" : s.songs.get(0).s.title);
        ui.doneMime = ofmt == Nv157PsPure.F_STILL ? (s.stillFmt == 1 ? "image/jpeg" : "image/png") : ofmt == Nv157PsPure.F_GIF ? "image/gif" : ofmt == Nv157PsPure.F_LIVE ? "image/jpeg" : "video/mp4";   // r6-ps
        ui.shareNow = share;
        exporting = true;
        ui.export(new Nv122Ui.Job() { public Uri run(AtomicBoolean cx, Nv121Export.Prog prog) throws Exception {
            final Nv131PosterR r = new Nv131PosterR();
            final int W = s.W(), H = s.H();
            try {
                if (ofmt == Nv157PsPure.F_STILL) {   // r6-ps
                    s.live = false;   // r6-ps: Gambar diam keeps the r5 still look (resting pose)
                    Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                    r.still = true;   // 1.22 vc32 (8): Void Yin-Yang uses its representative frame
                    r.draw(new Canvas(b), W, H, s, 1200);
                    prog.on(60);
                    File out = new File(Nv121Audio.dir(ac), "nv131-" + System.currentTimeMillis() + (s.stillFmt == 1 ? ".jpg" : ".png"));
                    OutputStream o = new FileOutputStream(out);
                    try { b.compress(s.stillFmt == 1 ? Bitmap.CompressFormat.JPEG : Bitmap.CompressFormat.PNG, 95, o); } finally { o.close(); b.recycle(); }
                    prog.on(90);
                    try { return saveImage(ac, out, name, s.stillFmt == 1 ? "image/jpeg" : "image/png", s.stillFmt == 1 ? ".jpg" : ".png"); }
                    finally { out.delete(); }
                }
                if (ofmt == Nv157PsPure.F_MP4 || ofmt == Nv157PsPure.F_LIVE) {   // r6-ps: + Live Photo, + song audio
                    File out = new File(Nv121Audio.dir(ac), "nv131-" + System.currentTimeMillis() + ".mp4");
                    try {
                        final boolean lp = ofmt == Nv157PsPure.F_LIVE;   // r6-ps
                        Nv121Audio.Pcm pcm = Nv157Ps.audio(ac, s, s.liveSec * 1000L, cx, prog);   // r6-ps: null = silent
                        if (cx.get()) return null;
                        if (pcm == null) NvUtil.MAIN.post(new Runnable() { public void run() { NvUtil.toast(Nv157Ps.t("ps157_noaudio")); } });   // r6-ps
                        final int[] lw = Nv157PsPure.liveSize(W, H);   // r6-ps: Live Photo long side <= 1080
                        final int eW = lp ? lw[0] : exP.w, eH = lp ? lw[1] : exP.h; if (!lp) Nv156Ex.use(exP);   // r5-ex: chosen resolution / fps / bitrate
                        Nv121Export.run(ac, out, eW, eH, s.liveSec * 1000L, pcm, null, null, null,
                                new Nv121Export.Frame() { public void draw(Canvas c, Bitmap b, long rel, boolean bg) { r.draw(c, eW, eH, s, rel); } }, cx, prog);
                        if (cx.get()) return null;
                        if (lp) {   // r6-ps: Motion Photo = still (middle of the loop, same size as the video) + this MP4
                            long sm = Nv157PsPure.stillMs(s.liveSec);
                            Bitmap still = Bitmap.createBitmap(eW, eH, Bitmap.Config.ARGB_8888);
                            Uri mu;
                            try { still.eraseColor(0xFF000000); r.draw(new Canvas(still), eW, eH, s, sm); mu = Nv157Mp.save(a, out, still, sm * 1000L, name); }
                            finally { still.recycle(); }
                            if (mu != null) { ui.doneMime = "image/jpeg"; return mu; }
                            NvUtil.MAIN.post(new Runnable() { public void run() { NvUtil.toast(Nv157Ps.t("ps157_fail")); } });
                            ui.doneMime = "video/mp4";
                        }
                        return Nv121Export.save(ac, out, name);
                    } finally { out.delete(); }
                }
                // GIF: max 540 px on the long side... kept small so it shares easily
                float k = Math.min(1f, 540f / Math.max(W, H));
                int gw = Math.max(16, Math.round(W * k)) & ~1, gh = Math.max(16, Math.round(H * k)) & ~1;
                int fps = 12, n = s.liveSec * fps;
                File out = new File(Nv121Audio.dir(ac), "nv131-" + System.currentTimeMillis() + ".gif");
                try {
                    Nv131Gif g = new Nv131Gif(out, gw, gh, fps);
                    Bitmap b = Bitmap.createBitmap(gw, gh, Bitmap.Config.ARGB_8888);
                    Canvas c = new Canvas(b);
                    try {
                        for (int i = 0; i < n; i++) {
                            if (cx.get()) return null;
                            b.eraseColor(0xFF000000);
                            r.draw(c, gw, gh, s, i * 1000L / fps);
                            g.frame(b);
                            prog.on(Math.min(95, i * 95 / n));
                        }
                    } finally { g.close(); b.recycle(); }
                    return saveImage(ac, out, name, "image/gif", ".gif");
                } finally { out.delete(); }
            } finally { r.release(); }
        }}, new Runnable() { public void run() { exporting = false; } });
    }

    static Uri saveImage(Context c, File f, String name, String mime, String ext) throws Exception {
        String disp = Nv105Dl.clean(name);
        if (disp.length() > 90) disp = disp.substring(0, 90).trim();
        disp = disp + " " + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.ROOT).format(new java.util.Date()) + ext;
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, disp);
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/NovarioN");
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri u = cr.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
            if (u == null) throw new Exception("INSERT");
            try {
                OutputStream o = cr.openOutputStream(u);
                InputStream i = new FileInputStream(f);
                try { byte[] b = new byte[65536]; int n; while ((n = i.read(b)) > 0) o.write(b, 0, n); } finally { i.close(); o.close(); }
                ContentValues dn = new ContentValues(); dn.put(MediaStore.MediaColumns.IS_PENDING, 0);
                cr.update(u, dn, null, null);
                return u;
            } catch (Exception e) { try { cr.delete(u, null, null); } catch (Throwable ignored) {} throw e; }
        }
        // Android 8-9: public Pictures/NovarioN when storage access was granted, else the app's own Pictures folder
        File dir;
        if (c.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") == android.content.pm.PackageManager.PERMISSION_GRANTED)
            dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "NovarioN");
        else dir = new File(c.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "NovarioN");
        dir.mkdirs();
        File dst = new File(dir, disp);
        InputStream i = new FileInputStream(f);
        OutputStream o = new FileOutputStream(dst);
        try { byte[] b = new byte[65536]; int n; while ((n = i.read(b)) > 0) o.write(b, 0, n); } finally { i.close(); o.close(); }
        return Uri.fromFile(dst);
    }
}
