package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.net.Uri;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NovarioN 1.23 (C23–C27) worker vt: built-in templates inside the merged Video editor (Nv122Lv).
 * Template panel: one row of cards (Standar, Gaya Spotify, Yin-Yang Split, Profil, Lirik Karakter, Hujan Sinematik, Kode)
 * with a small live preview each; options of the chosen template. Overlay panel: the template's media slots. Teks panel:
 * the template's texts. Efek panel: the template's effect toggles. Preview + export draw the template via Nv152VtRun.
 */
final class Nv152VtUi {
    static final String TAG = "Nv152VtUi";

    static {
        Nv105T.p("vt152_na", "This template isn't available in this build", "Template ini belum tersedia di build ini", "Ce template n'est pas disponible dans cette version",
                "Ez a sablon nem érhető el ebben a verzióban", "このテンプレートはこのビルドでは使えません", "此範本在這個版本中無法使用");
        Nv105T.p("vt152_n_yy", "Yin-Yang Split", "Yin-Yang Split", "Yin-Yang Split", "Yin-Yang Split", "Yin-Yang Split", "Yin-Yang Split");
        Nv105T.p("vt152_n_prof", "Profile", "Profil", "Profil", "Profil", "プロフィール", "個人檔案");
        Nv105T.p("vt152_n_kar", "Character Lyrics", "Lirik Karakter", "Paroles personnage", "Karakteres dalszöveg", "キャラクター歌詞", "角色歌詞");
        Nv105T.p("vt152_n_rain", "Cinematic Rain", "Hujan Sinematik", "Pluie cinématique", "Filmes eső", "シネマティック・レイン", "電影感雨景");
        Nv105T.p("vt152_n_code", "Code", "Kode", "Code", "Kód", "コード", "程式碼");
        // r5-ed item 5: Standar starts empty (Nv156EdStd)
        Nv105T.p("vt152_d_std", "Empty canvas: build it yourself with text, photos / videos, lyrics or a song list · any size",
                "Kanvas kosong: bangun sendiri dengan teks, foto / video, lirik atau daftar lagu · ukuran bebas",
                "Toile vide : composez-la vous-même avec texte, photos / vidéos, paroles ou liste de titres · tout format",
                "Üres vászon: építsd fel magad szöveggel, fotókkal / videókkal, dalszöveggel vagy dallistával · bármilyen méret",
                "空のキャンバス：テキスト、写真/動画、歌詞、曲リストで自由に作成・サイズ自由", "空白畫布：用文字、相片／影片、歌詞或歌曲清單自行製作 · 任意尺寸");
        Nv105T.p("vt152_d_spot", "Spotify-like look with cinema bands and water reflection · any size", "Tampilan ala Spotify dengan bingkai bioskop dan pantulan air · ukuran bebas",
                "Look façon Spotify avec bandes cinéma et reflet d'eau · tout format", "Spotify-szerű megjelenés mozicsíkokkal és vízi tükröződéssel · bármilyen méret",
                "シネマ帯と水面反射の Spotify 風・サイズ自由", "Spotify 風格，附電影黑邊與水面倒影 · 任意尺寸");
        Nv105T.p("vt152_d_yy", "1:1 · two photo/clip series side by side cut on the beat, spinning Yin-Yang, white | black ending",
                "1:1 · dua deret foto/klip kiri-kanan berganti mengikuti ketukan, Yin-Yang berputar, penutup putih | hitam",
                "1:1 · deux séries de photos/clips côte à côte coupées sur le beat, Yin-Yang qui tourne, fin blanc | noir",
                "1:1 · két fotó/klip sorozat egymás mellett ütemre vágva, forgó Yin-Yang, fehér | fekete zárás",
                "1:1 · 左右2列の写真/クリップがビートで切り替わり、回る陰陽、白｜黒のエンディング",
                "1:1 · 左右兩組相片/短片隨節拍切換，旋轉太極，白｜黑結尾");
        Nv105T.p("vt152_d_prof", "16:9 · profile list on a starry background: one song per slot, round photo, name + check, synced lyric line",
                "16:9 · daftar profil di latar berbintang: satu lagu per slot, foto bulat, nama + centang, satu baris lirik sinkron",
                "16:9 · liste de profils sur fond étoilé : un titre par case, photo ronde, nom + badge, ligne de paroles",
                "16:9 · profillista csillagos háttéren: helyenként egy dal, kerek fotó, név + pipa, szinkron dalsor",
                "16:9 · 星空背景のプロフィール一覧：1枠1曲、丸い写真、名前＋チェック、同期歌詞1行",
                "16:9 · 星空背景的個人檔案清單：每格一首歌、圓形相片、名稱 + 勾勾、同步歌詞一行");
        Nv105T.p("vt152_d_kar", "16:9 · background photo, your character PNG on the right, bold lyrics with word-by-word karaoke fill",
                "16:9 · foto latar, PNG karaktermu di kanan, lirik tebal dengan isi karaoke per kata",
                "16:9 · photo de fond, ton personnage PNG à droite, paroles en gras remplies mot à mot",
                "16:9 · háttérkép, a karaktered PNG jobbra, félkövér dalszöveg szavanként karaoke-kitöltéssel",
                "16:9 · 背景写真、右にキャラクター PNG、単語ごとにカラオケ塗りの太字歌詞",
                "16:9 · 背景相片、右側角色 PNG、逐字卡拉 OK 填色的粗體歌詞");
        Nv105T.p("vt152_d_rain", "16:9 · cinematic scene with rain on glass, beat bloom and fading lyrics",
                "16:9 · adegan sinematik dengan hujan di kaca, kilau ketukan dan lirik memudar",
                "16:9 · scène cinématique avec pluie sur la vitre, halo sur le beat et paroles en fondu",
                "16:9 · filmes jelenet esővel az üvegen, ütemre ragyogással és halványuló dalszöveggel",
                "16:9 · ガラスの雨、ビートで光るブルーム、フェードする歌詞の映画風シーン",
                "16:9 · 玻璃上的雨、隨節拍發光與淡入淡出歌詞的電影感場景");
        Nv105T.p("vt152_d_code", "9:16 · lyrics typed as code in a dark editor with a tilted 3D camera, no photos needed",
                "9:16 · lirik diketik sebagai kode di editor gelap dengan kamera 3D miring, tanpa foto",
                "9:16 · paroles tapées comme du code dans un éditeur sombre, caméra 3D inclinée, sans photo",
                "9:16 · a dalszöveg kódként gépelve sötét szerkesztőben, döntött 3D kamerával, fotó nélkül",
                "9:16 · 歌詞を暗いエディタでコードとして入力、傾いた3Dカメラ、写真不要",
                "9:16 · 歌詞在深色編輯器中以程式碼輸入，傾斜 3D 鏡頭，不需相片");
        Nv105T.p("vt152_ratio_lock", "Video size %1$s is set by the template", "Ukuran video %1$s diatur oleh template", "Format %1$s imposé par le template",
                "A(z) %1$s méretet a sablon határozza meg", "動画サイズ %1$s はテンプレートで決まります", "影片尺寸 %1$s 由範本決定");
        Nv105T.p("vt152_lyr_note", "This template styles the lyrics itself", "Template ini mengatur gaya liriknya sendiri", "Ce template met en forme les paroles lui-même",
                "Ez a sablon maga formázza a dalszöveget", "このテンプレートは歌詞のスタイルを自動で決めます", "此範本會自行設定歌詞樣式");
        Nv105T.p("vt152_tx_std", "Lyrics and song titles come from the songs. Built-in templates (Template) add their own texts here.",
                "Lirik dan judul lagu diambil dari lagunya. Template bawaan (Template) menambahkan teksnya sendiri di sini.",
                "Les paroles et titres viennent des morceaux. Les templates intégrés (Template) ajoutent leurs textes ici.",
                "A dalszöveg és a címek a dalokból jönnek. A beépített sablonok (Sablon) itt adják hozzá a saját szövegeiket.",
                "歌詞と曲名は曲から取得します。内蔵テンプレート（テンプレート）の文字はここで設定します。",
                "歌詞與歌名取自歌曲。內建範本（範本）的文字在這裡設定。");
        Nv105T.p("vt152_left", "Left side", "Sisi kiri", "Côté gauche", "Bal oldal", "左側", "左側");
        Nv105T.p("vt152_right", "Right side", "Sisi kanan", "Côté droit", "Jobb oldal", "右側", "右側");
        Nv105T.p("vt152_series_s", "Photos / clips change together on the beat (up to %1$d per side). Tap × to remove.",
                "Foto / klip berganti bersamaan mengikuti ketukan (maks. %1$d per sisi). Ketuk × untuk menghapus.",
                "Photos / clips changent ensemble sur le beat (%1$d max. par côté). Touchez × pour retirer.",
                "A fotók / klipek együtt váltanak ütemre (oldalanként legfeljebb %1$d). A × eltávolítja.",
                "写真/クリップはビートで同時に切り替わります（片側最大 %1$d）。× で削除。",
                "相片/短片隨節拍同時切換（每側最多 %1$d 個）。點 × 移除。");
        Nv105T.p("vt152_max", "Up to %1$d here", "Maksimal %1$d di sini", "%1$d maximum ici", "Itt legfeljebb %1$d", "ここは最大 %1$d", "這裡最多 %1$d 個");
        Nv105T.p("vt152_style", "Colour style", "Gaya warna", "Style de couleur", "Színstílus", "カラースタイル", "色彩風格");
        Nv105T.p("vt152_st0", "Original", "Asli", "Original", "Eredeti", "オリジナル", "原色");
        Nv105T.p("vt152_st1", "B&W contrast", "Hitam-putih kontras", "N&B contrasté", "Kontrasztos fekete-fehér", "白黒ハイコントラスト", "高對比黑白");
        Nv105T.p("vt152_st2", "Warm", "Hangat", "Chaud", "Meleg", "暖色", "暖色");
        Nv105T.p("vt152_st3", "Cool", "Sejuk", "Froid", "Hideg", "寒色", "冷色");
        Nv105T.p("vt152_st4", "Red", "Merah", "Rouge", "Vörös", "レッド", "紅色");
        Nv105T.p("vt152_bg", "Background", "Latar", "Arrière-plan", "Háttér", "背景", "背景");
        Nv105T.p("vt152_bg_photo_s", "Your own photo (empty = soft gradient)", "Foto milikmu (kosong = gradasi lembut)", "Ta photo (vide = dégradé doux)",
                "Saját fotó (üres = lágy színátmenet)", "自分の写真（空＝やわらかいグラデーション）", "你自己的相片（空白 = 柔和漸層）");
        Nv105T.p("vt152_char", "Character (PNG)", "Karakter (PNG)", "Personnage (PNG)", "Karakter (PNG)", "キャラクター（PNG）", "角色（PNG）");
        // 1.23 r2 (tpl, task 7): the old "no automatic cut-out" text now points to the manual cleanup button
        Nv105T.p("vt152_char_s", "A transparent PNG works best — or tap Clean up background below", "PNG transparan paling bagus — atau ketuk Bersihkan latar belakang di bawah",
                "Un PNG transparent rend le mieux — ou touche Nettoyer l'arrière-plan ci-dessous", "Átlátszó PNG a legjobb — vagy koppints lent a Háttér eltávolítása gombra",
                "透過 PNG がおすすめ。または下の「背景を消す」をタップ", "建議使用透明 PNG，或點下方的「清除背景」");
        Nv105T.p("vt152_no_media", "This template needs no photos or videos", "Template ini tidak perlu foto atau video", "Ce template n'a besoin d'aucune photo ni vidéo",
                "Ehhez a sablonhoz nem kell fotó vagy videó", "このテンプレートに写真や動画は不要です", "此範本不需要相片或影片");
        Nv105T.p("vt152_avatar", "Profile pictures", "Foto profil", "Photos de profil", "Profilképek", "プロフィール写真", "個人檔案相片");
        Nv105T.p("vt152_avatar_s", "Song cover by default — replace it with your own photo or clip. Parts are added / removed in Edit.",
                "Sampul lagu secara bawaan — ganti dengan foto atau klip milikmu. Bagian ditambah / dihapus di Edit.",
                "Pochette par défaut — remplace-la par ta photo ou ton clip. Les parties s'ajoutent / se retirent dans Modifier.",
                "Alapból a dal borítója — cseréld saját fotóra vagy klipre. Részek hozzáadása / törlése a Szerkesztésben.",
                "標準は曲のジャケット。自分の写真やクリップに変更できます。パートの追加/削除は「編集」で。",
                "預設為歌曲封面，可換成你自己的相片或短片。片段在「編輯」中新增／移除。");
        Nv105T.p("vt152_cover", "Song cover", "Sampul lagu", "Pochette", "Dalborító", "曲のジャケット", "歌曲封面");
        Nv105T.p("vt152_part", "Part %1$d", "Bagian %1$d", "Partie %1$d", "%1$d. rész", "パート %1$d", "第 %1$d 段");
        Nv105T.p("vt152_close", "Closing text", "Teks penutup", "Texte de fin", "Záró szöveg", "エンディングの文字", "結尾文字");
        Nv105T.p("vt152_close_h", "Shown on the black half at the end (optional)", "Tampil di sisi hitam saat penutup (opsional)", "Affiché sur la moitié noire à la fin (facultatif)",
                "A végén a fekete felén jelenik meg (nem kötelező)", "最後に黒い側に表示（任意）", "結尾時顯示在黑色半邊（選填）");
        Nv105T.p("vt152_credit", "Credit", "Kredit", "Crédit", "Közreműködők", "クレジット", "署名");
        Nv105T.p("vt152_credit_h", "Automatic: _ title🎧 - artist _", "Otomatis: _ judul🎧 - artis _", "Automatique : _ titre🎧 - artiste _",
                "Automatikus: _ cím🎧 - előadó _", "自動：_ 曲名🎧 - アーティスト _", "自動：_ 歌名🎧 - 歌手 _");
        Nv105T.p("vt152_hdr", "Header", "Judul atas", "En-tête", "Fejléc", "ヘッダー", "標題列");
        Nv105T.p("vt152_hdr_t", "Title (empty = song title)", "Judul (kosong = judul lagu)", "Titre (vide = titre du morceau)", "Cím (üres = a dal címe)",
                "タイトル（空＝曲名）", "標題（空白 = 歌名）");
        Nv105T.p("vt152_hdr_a", "Artist (empty = song artist)", "Artis (kosong = artis lagu)", "Artiste (vide = artiste du morceau)", "Előadó (üres = a dal előadója)",
                "アーティスト（空＝曲のアーティスト）", "歌手（空白 = 歌曲歌手）");
        Nv105T.p("vt152_file", "File name", "Nama file", "Nom du fichier", "Fájlnév", "ファイル名", "檔名");
        Nv105T.p("vt152_file_h", "Empty = automatic from the song title", "Kosong = otomatis dari judul lagu", "Vide = automatique depuis le titre",
                "Üres = automatikusan a dal címéből", "空＝曲名から自動", "空白 = 依歌名自動產生");
        Nv105T.p("vt152_wm", "Watermark", "Watermark", "Filigrane", "Vízjel", "ウォーターマーク", "浮水印");
        Nv105T.p("vt152_wm_s", "Small text in the bottom-right corner (off by default)", "Teks kecil di pojok kanan bawah (bawaan mati)",
                "Petit texte en bas à droite (désactivé par défaut)", "Kis szöveg a jobb alsó sarokban (alapból ki)", "右下の小さな文字（標準はオフ）", "右下角的小字（預設關閉）");
        Nv105T.p("vt152_wm_h", "Watermark text (empty = NovarioN)", "Teks watermark (kosong = NovarioN)", "Texte du filigrane (vide = NovarioN)",
                "Vízjel szövege (üres = NovarioN)", "ウォーターマークの文字（空＝NovarioN）", "浮水印文字（空白 = NovarioN）");
        Nv105T.p("vt152_names", "Account names", "Nama akun", "Noms de compte", "Fióknevek", "アカウント名", "帳號名稱");
        Nv105T.p("vt152_name_h", "Name (empty = %1$s)", "Nama (kosong = %1$s)", "Nom (vide = %1$s)", "Név (üres = %1$s)", "名前（空＝%1$s）", "名稱（空白 = %1$s）");
        Nv105T.p("vt152_cap_h", "Caption if the song has no synced lyrics", "Keterangan jika lagu tidak punya lirik sinkron", "Légende si le titre n'a pas de paroles synchronisées",
                "Felirat, ha a dalnak nincs szinkron szövege", "同期歌詞がない曲のキャプション", "歌曲沒有同步歌詞時的說明文字");
        Nv105T.p("vt152_code_ed", "Edit code line by line", "Edit kode per baris", "Modifier le code ligne par ligne", "Kód szerkesztése soronként", "コードを1行ずつ編集", "逐行編輯程式碼");
        Nv105T.p("vt152_code_part", "Code · part %1$d", "Kode · bagian %1$d", "Code · partie %1$d", "Kód · %1$d. rész", "コード・パート %1$d", "程式碼 · 第 %1$d 段");
        Nv105T.p("vt152_code_none", "This part has no synced lyrics yet", "Bagian ini belum punya lirik sinkron", "Cette partie n'a pas encore de paroles synchronisées",
                "Ennek a résznek még nincs szinkron szövege", "このパートにはまだ同期歌詞がありません", "此段還沒有同步歌詞");
        Nv105T.p("vt152_code_h", "Empty = automatic", "Kosong = otomatis", "Vide = automatique", "Üres = automatikus", "空＝自動", "空白 = 自動");
        Nv105T.p("vt152_done", "Done", "Selesai", "Terminé", "Kész", "完了", "完成");
        Nv105T.p("vt152_lang", "Code language", "Bahasa kode", "Langage du code", "Kód nyelve", "コードの言語", "程式語言");
        Nv105T.p("vt152_ts", "TypeScript", "TypeScript", "TypeScript", "TypeScript", "TypeScript", "TypeScript");
        Nv105T.p("vt152_js", "JavaScript", "JavaScript", "JavaScript", "JavaScript", "JavaScript", "JavaScript");
        Nv105T.p("vt152_acc", "Karaoke colour", "Warna karaoke", "Couleur karaoké", "Karaoke szín", "カラオケの色", "卡拉 OK 顏色");
        Nv105T.p("vt152_fx_head", "Template effects", "Efek template", "Effets du template", "Sablon effektusai", "テンプレート効果", "範本效果");
        Nv105T.p("vt152_fx_note", "Each effect can be turned on or off", "Tiap efek bisa dinyalakan atau dimatikan", "Chaque effet peut être activé ou désactivé",
                "Minden effektus be- és kikapcsolható", "各効果はオン/オフできます", "每個效果都可以開啟或關閉");
        String[][] fx = {
                {"Zoom pulse", "Denyut zoom", "Pulsation zoom", "Zoom-lüktetés", "ズームパルス", "縮放脈動",
                        "Light zoom on the beat", "Zoom ringan mengikuti ketukan", "Léger zoom sur le beat", "Enyhe zoom ütemre", "ビートで軽くズーム", "隨節拍輕微縮放"},
                {"Shake", "Guncang", "Secousse", "Rázkódás", "シェイク", "震動",
                        "Small shake on the beat", "Guncangan kecil saat ketukan", "Petite secousse sur le beat", "Kis rázkódás ütemre", "ビートで小さく揺れる", "隨節拍輕微震動"},
                {"White flash", "Kilat putih", "Flash blanc", "Fehér villanás", "白フラッシュ", "白色閃光",
                        "Short flash on some cuts", "Kilatan singkat di beberapa pergantian", "Court flash sur certaines coupes", "Rövid villanás néhány vágásnál", "一部の切り替えで短く光る", "部分切換時短暫閃光"},
                {"Motion blur", "Blur gerak", "Flou de mouvement", "Mozgási elmosás", "モーションブラー", "動態模糊",
                        "Blur while scrolling between songs", "Blur saat bergulir antarlagu", "Flou pendant le défilement entre les titres", "Elmosás a dalok közti görgetéskor", "曲の切り替えスクロール中にぼかす", "歌曲之間捲動時模糊"},
                {"Light leak", "Bocoran cahaya", "Fuite de lumière", "Fényszivárgás", "光漏れ", "漏光",
                        "Warm light between songs", "Cahaya hangat di antara lagu", "Lumière chaude entre les titres", "Meleg fény a dalok között", "曲の間に暖かい光", "歌曲之間的暖光"},
                {"Blue check", "Centang biru", "Badge bleu", "Kék pipa", "青いチェック", "藍色勾勾",
                        "Check badge next to the name", "Lencana centang di samping nama", "Badge à côté du nom", "Pipa jelvény a név mellett", "名前の横にチェックバッジ", "名稱旁的勾勾徽章"},
                {"Rim light", "Cahaya tepi", "Contre-jour", "Peremfény", "リムライト", "輪廓光",
                        "Character edge lit in the background colour", "Tepi karakter bercahaya warna latar", "Contour du personnage éclairé de la couleur du fond",
                        "A karakter széle a háttér színében világít", "キャラクターの縁を背景色で照らす", "角色邊緣以背景色發光"},
                {"Two-dot icon", "Ikon dua titik", "Icône deux points", "Kétpontos ikon", "2つの点アイコン", "雙點圖示",
                        "Appears when the vocals start", "Muncul saat vokal dimulai", "Apparaît au début du chant", "Az ének kezdetekor jelenik meg", "歌が始まると表示", "開始演唱時出現"},
                {"Rain on glass", "Hujan di kaca", "Pluie sur la vitre", "Eső az üvegen", "ガラスの雨", "玻璃上的雨",
                        "Drops and streaks over the picture", "Tetesan dan aliran air di atas gambar", "Gouttes et coulures sur l'image", "Cseppek és csíkok a képen", "画面に雨粒と筋", "畫面上的雨滴與水痕"},
                {"Beat bloom", "Kilau ketukan", "Halo sur le beat", "Ütemragyogás", "ビートブルーム", "節拍光暈",
                        "Glow on the beat, stronger at the drop", "Cahaya saat ketukan, lebih kuat saat drop", "Halo sur le beat, plus fort au drop", "Ragyogás ütemre, a dropnál erősebb", "ビートで光り、ドロップで強く", "隨節拍發光，副歌爆發時更強"},
                {"Sway", "Ayun", "Balancement", "Ringatás", "スウェイ", "搖擺",
                        "Slow movement with the tempo", "Gerak pelan mengikuti tempo", "Mouvement lent au tempo", "Lassú mozgás a tempóra", "テンポに合わせてゆっくり動く", "隨節奏緩慢移動"},
                {"Depth blur", "Blur kedalaman", "Flou de profondeur", "Mélységi elmosás", "被写界深度ぼかし", "景深模糊",
                        "Scene gets blurrier from the centre to the left", "Adegan makin buram dari tengah ke kiri", "La scène devient plus floue du centre vers la gauche",
                        "A jelenet középtől balra egyre elmosódottabb", "シーンが中央から左へ向かってぼける", "場景從中間往左逐漸模糊"},
                {"Autocomplete popup", "Popup lengkapi otomatis", "Popup d'autocomplétion", "Automatikus kiegészítés", "補完ポップアップ", "自動完成彈窗",
                        "Suggestion box while typing", "Kotak saran saat mengetik", "Suggestions pendant la frappe", "Javaslatok gépelés közben", "入力中に候補を表示", "輸入時顯示建議"},
                {"Warnings", "Peringatan", "Avertissements", "Figyelmeztetések", "警告", "警告",
                        "Wavy warning lines and badges", "Garis peringatan bergelombang dan lencana", "Soulignements ondulés et badges", "Hullámos aláhúzás és jelvények", "波線の警告とバッジ", "波浪警告線與徽章"},
                {"Status bar", "Bilah status", "Barre d'état", "Állapotsor", "ステータスバー", "狀態列",
                        "Editor status line at the bottom", "Baris status editor di bawah", "Ligne d'état de l'éditeur en bas", "Szerkesztő állapotsora alul", "下部にエディタのステータス", "底部的編輯器狀態列"},
                {"3D camera", "Kamera 3D", "Caméra 3D", "3D kamera", "3Dカメラ", "3D 鏡頭",
                        "Tilted camera that follows the cursor", "Kamera miring yang mengikuti kursor", "Caméra inclinée qui suit le curseur", "Döntött kamera, amely követi a kurzort", "カーソルを追う傾いたカメラ", "跟隨游標的傾斜鏡頭"},
                {"Terminal ending", "Penutup terminal", "Fin terminal", "Terminál zárás", "ターミナルのエンディング", "終端機結尾",
                        "Closing }, zoom-out and terminal log", "Penutup }, zoom-out dan log terminal", "} final, zoom arrière et journal du terminal", "Záró }, kizoomolás és terminálnapló", "閉じ }・ズームアウト・ターミナルログ", "結尾 }、拉遠與終端機紀錄"},
                {"Fade in / out", "Muncul / hilang perlahan", "Fondu entrée / sortie", "Be- / kiúsztatás", "フェードイン/アウト", "淡入／淡出",
                        "From black at the start, to black at the end", "Dari hitam di awal, ke hitam di akhir", "Depuis le noir au début, vers le noir à la fin",
                        "Feketéből indul, feketébe vált a végén", "最初は黒から、最後は黒へ", "開頭由黑轉入，結尾淡出至黑"},
        };
        for (int i = 0; i < fx.length; i++) {
            String[] q = fx[i];
            Nv105T.p("vt152_fx" + i, q[0], q[1], q[2], q[3], q[4], q[5]);
            Nv105T.p("vt152_fx" + i + "_s", q[6], q[7], q[8], q[9], q[10], q[11]);
        }
        Nv105T.p("vt152_tmax", "This template holds up to %1$d parts — remove some in Edit first", "Template ini maksimal %1$d bagian — hapus beberapa di Edit dulu",
                "Ce template accepte %1$d parties — retirez-en dans Modifier d'abord", "Ez a sablon legfeljebb %1$d részt tud — előbb törölj a Szerkesztésben",
                "このテンプレートは最大 %1$d パートです。先に「編集」で減らしてください", "此範本最多 %1$d 段，請先在「編輯」中移除部分片段");
        Nv105T.p("vt152_mig", "The Lyrics style was removed — this project opens as a Playlist video. Saving makes a new copy; the original stays.",
                "Gaya Lirik sudah dihapus — proyek ini dibuka sebagai video Daftar putar. Menyimpan membuat salinan baru; aslinya tetap ada.",
                "Le style Paroles a été supprimé — ce projet s'ouvre en vidéo Playlist. L'enregistrement crée une copie ; l'original reste.",
                "A Dalszöveg stílus megszűnt — a projekt lejátszási lista videóként nyílik meg. Mentéskor új másolat készül, az eredeti megmarad.",
                "歌詞スタイルは削除されました。このプロジェクトはプレイリスト動画として開きます。保存すると新しいコピーになり、元は残ります。",
                "歌詞風格已移除，此專案會以播放清單影片開啟。儲存時會建立新副本，原本的專案保留。");
        Nv105T.p("vt152_mig_cut", "Only the first %1$d parts fit — saving makes a new copy; the original stays.",
                "Hanya %1$d bagian pertama yang muat — menyimpan membuat salinan baru; aslinya tetap ada.",
                "Seules les %1$d premières parties tiennent — l'enregistrement crée une copie ; l'original reste.",
                "Csak az első %1$d rész fér el — mentéskor új másolat készül, az eredeti megmarad.",
                "最初の %1$d パートだけ入ります。保存すると新しいコピーになり、元は残ります。",
                "只能放入前 %1$d 段，儲存時會建立新副本，原本的專案保留。");
        // ---- 1.23 r2 fix build (worker tpl): tasks 7 / 8 / 9
        Nv105T.p("tpl153_clean", "Clean up background", "Bersihkan latar belakang", "Nettoyer l'arrière-plan", "Háttér eltávolítása", "背景を消す", "清除背景");
        Nv105T.p("tpl153_clean_s", "Removes the background behind the character, on your phone (only when you tap it). Plain backgrounds like a white box are removed from the picture's edges; photos of people use the AI cut-out.",
                "Membuang latar di belakang karakter, langsung di HP (hanya saat kamu ketuk). Latar polos seperti kotak putih dibuang dari tepi gambar; foto orang memakai potong AI.",
                "Retire l'arrière-plan derrière le personnage, sur ton téléphone (seulement quand tu touches). Les fonds unis comme un cadre blanc sont retirés depuis les bords ; les photos de personnes utilisent le détourage IA.",
                "Eltávolítja a karakter mögötti hátteret a telefonon (csak ha megérinted). Az egyszínű hátteret (pl. fehér keret) a kép széleitől tünteti el; emberek fotóinál MI-s kivágás fut.",
                "キャラクターの後ろの背景をスマホ上で消します（タップしたときだけ）。白い枠のような単色の背景は画像の端から消し、人物の写真は AI 切り抜きを使います。",
                "在手機上清除角色後方的背景（只在你點選時執行）。白框這類純色背景會從圖片邊緣清除；人物相片則使用 AI 去背。");
        Nv105T.p("tpl153_cleaning", "Cleaning up… %1$d%%", "Membersihkan… %1$d%%", "Nettoyage… %1$d %%", "Eltávolítás… %1$d%%", "背景を消しています… %1$d%%", "正在清除… %1$d%%");
        Nv105T.p("tpl153_restore", "Restore original", "Kembalikan asli", "Restaurer l'original", "Eredeti visszaállítása", "元に戻す", "還原原圖");
        Nv105T.p("tpl153_m_plain", "Plain background", "Latar polos", "Fond uni", "Egyszínű háttér", "単色の背景", "純色背景");
        Nv105T.p("tpl153_m_ai", "AI (person)", "AI (orang)", "IA (personne)", "MI (személy)", "AI（人物）", "AI（人物）");
        Nv105T.p("tpl153_tol", "Colour tolerance", "Toleransi warna", "Tolérance de couleur", "Színtűrés", "色の許容範囲", "顏色容許度");
        Nv105T.p("tpl153_done", "Background removed", "Latar belakang dibuang", "Arrière-plan retiré", "Háttér eltávolítva", "背景を消しました", "已清除背景");
        Nv105T.p("tpl153_none", "Couldn't find a background to remove — try the other mode", "Tidak menemukan latar yang bisa dibuang — coba mode lainnya",
                "Aucun arrière-plan à retirer — essaie l'autre mode", "Nem található eltávolítható háttér — próbáld a másik módot",
                "消せる背景が見つかりません。もう一方のモードを試してください", "找不到可清除的背景，請試試另一種模式");
        Nv105T.p("tpl153_fail", "Couldn't clean up the picture", "Gagal membersihkan gambar", "Impossible de nettoyer l'image", "Nem sikerült megtisztítani a képet", "画像の背景を消せませんでした", "無法清除圖片背景");
        Nv105T.p("tpl153_bgc_s", "Background colour (the scene melts into it from the centre to the left)", "Warna latar (adegan menyatu ke warna ini dari tengah ke kiri)",
                "Couleur de fond (la scène s'y fond du centre vers la gauche)", "Háttérszín (a jelenet középtől balra ebbe olvad bele)",
                "背景色（シーンが中央から左へこの色に溶け込みます）", "背景顏色（場景從中間往左融入這個顏色）");
        Nv105T.p("tpl153_scene", "Character / scene", "Karakter / adegan", "Personnage / scène", "Karakter / jelenet", "キャラクター／シーン", "角色／場景");
        Nv105T.p("tpl153_scene_s", "Your photo, placed on the right; it gets blurrier and fades into the colour towards the left",
                "Fotomu, ditaruh di kanan; makin buram dan menyatu ke warna latar ke arah kiri",
                "Ta photo, placée à droite ; elle devient floue et se fond dans la couleur vers la gauche",
                "A fotód jobbra kerül; balra haladva elmosódik és beleolvad a színbe",
                "写真は右側に配置され、左へ向かってぼけながら背景色に溶け込みます", "你的相片放在右側，往左逐漸模糊並融入背景顏色");
        Nv105T.p("tpl153_efx", "Editor effects", "Efek editor", "Effets de l'éditeur", "Szerkesztő effektjei", "エディタのエフェクト", "編輯器效果");
        Nv105T.p("tpl153_efx_s", "The same effects as in the other videos — all off until you turn them on", "Efek yang sama seperti di video lain — semua mati sampai kamu nyalakan",
                "Les mêmes effets que dans les autres vidéos — tous désactivés jusqu'à ce que tu les actives", "Ugyanazok az effektek, mint a többi videóban — mind ki van kapcsolva, amíg be nem kapcsolod",
                "ほかの動画と同じエフェクト。オンにするまですべてオフです", "與其他影片相同的效果，在你開啟前全部關閉");
        // r30: Lirik Multi-UI & Koran Editorial 3D
        Nv105T.p("koran186_n", "Multi-UI Lyrics & 3D Editorial Newspaper", "Lirik Multi-UI & Koran Editorial 3D", "Paroles multi-UI & journal éditorial 3D", "Multi-UI dalszöveg és 3D újság", "マルチUI歌詞＆3D新聞", "多介面歌詞與 3D 報紙");
        Nv105T.p("koran186_d", "1:1 \u00B7 scenes scale with song length (9 for short songs, up to 40 for long ones): player, search, files, code, maps, quick settings, social, calendar, notes, weather, chat, gallery, magazine, ticket, sticky notes, browser, newspaper headline chorus, zoom-out outro",
                "1:1 \u00B7 adegan menyesuaikan panjang lagu (9 untuk lagu pendek, sampai 40 untuk lagu panjang): pemutar, pencarian, file, kode, peta, pengaturan cepat, sosial, kalender, catatan, cuaca, chat, galeri, majalah, tiket, sticky notes, browser, headline koran chorus, outro zoom-out",
                "1:1 \u00B7 sc\u00E8nes selon la dur\u00E9e (9 \u00E0 40) : lecteur, recherche, fichiers, code, carte, r\u00E9glages rapides, social, calendrier, notes, m\u00E9t\u00E9o, chat, galerie, magazine, billet, pense-b\u00EAtes, navigateur, journal, outro",
                "1:1 \u00B7 jelenetek a dal hossz\u00E1hoz (9\u201340): lej\u00E1tsz\u00F3, keres\u00E9s, f\u00E1jlok, k\u00F3d, t\u00E9rk\u00E9p, gyorsbe\u00E1ll\u00EDt\u00E1s, k\u00F6z\u00F6ss\u00E9gi, napt\u00E1r, jegyzetek, id\u0151j\u00E1r\u00E1s, chat, gal\u00E9ria, magazin, jegy, cetlik, b\u00F6ng\u00E9sz\u0151, \u00FAjs\u00E1g, outro",
                "1:1\u30FB\u66F2\u306E\u9577\u3055\u3067\u30B7\u30FC\u30F3\u6570\u304C\u5909\u308F\u308B\uFF089\u301C40\uFF09\uFF1A\u30D7\u30EC\u30FC\u30E4\u30FC\u3001\u691C\u7D22\u3001\u30D5\u30A1\u30A4\u30EB\u3001\u30B3\u30FC\u30C9\u3001\u5730\u56F3\u3001\u30AF\u30A4\u30C3\u30AF\u8A2D\u5B9A\u3001SNS\u3001\u30AB\u30EC\u30F3\u30C0\u30FC\u3001\u30E1\u30E2\u3001\u5929\u6C17\u3001\u30C1\u30E3\u30C3\u30C8\u3001\u30AE\u30E3\u30E9\u30EA\u30FC\u3001\u96D1\u8A8C\u3001\u30C1\u30B1\u30C3\u30C8\u3001\u4ED8\u7B8B\u3001\u30D6\u30E9\u30A6\u30B6\u3001\u65B0\u805E\u3001\u30A2\u30A6\u30C8\u30ED",
                "1:1\u30FB\u5834\u666F\u9688\u6B4C\u66F2\u9577\u5EA6\u8ABF\u6574\uFF089\u301C40\uFF09\uFF1A\u64AD\u653E\u5668\u3001\u641C\u5C0B\u3001\u6A94\u6848\u3001\u7A0B\u5F0F\u78BC\u3001\u5730\u5716\u3001\u5FEB\u901F\u8A2D\u5B9A\u3001\u793E\u7FA4\u3001\u884C\u4E8B\u66C6\u3001\u7B46\u8A18\u3001\u5929\u6C23\u3001\u804A\u5929\u3001\u76F8\u7C3F\u3001\u96DC\u8A8C\u3001\u7968\u3001\u4FBF\u5229\u8CBC\u3001\u700F\u89BD\u5668\u3001\u5831\u7D19\u3001\u7D50\u5C3E");
        Nv105T.p("koran186_fx29", "Whip-pan transitions", "Transisi whip-pan", "Transitions whip-pan", "Whip-pan átmenetek", "ウィップパン遷移", "甩鏡轉場");
        Nv105T.p("koran186_fx29_s", "Fast pan with motion streaks between scenes", "Geser cepat dengan garis gerak antar adegan", "Panoramique rapide entre les scènes", "Gyors pásztázás a jelenetek között", "シーン間の高速パン", "場景間快速甩鏡");
        Nv105T.p("koran186_fx30", "Match-cut zoom", "Zoom match-cut", "Zoom match-cut", "Match-cut zoom", "マッチカットズーム", "匹配剪輯縮放");
        Nv105T.p("koran186_fx30_s", "Slow push-in inside each scene", "Zoom masuk perlahan di tiap adegan", "Zoom lent dans chaque scène", "Lassú ráközelítés minden jelenetben", "各シーンでゆっくりズームイン", "每個場景緩慢推近");
        Nv105T.p("koran186_fx31", "Newspaper outro", "Outro koran", "Outro journal", "Újság outro", "新聞アウトロ", "報紙結尾");
        Nv105T.p("koran186_fx31_s", "Zoom out of the newspaper on a wood table, fading to black", "Zoom-out koran di meja kayu, memudar ke hitam", "Zoom arrière du journal sur table en bois, fondu au noir", "Újság távolodása faasztalon, feketébe úszva", "木の机の新聞をズームアウトして黒へ", "木桌上的報紙拉遠並淡出至黑");
        Nv105T.p("koran186_media", "Scene photos / videos", "Foto / video adegan", "Photos / vidéos des scènes", "Jelenetfotók / videók", "シーン写真／動画", "場景相片／影片");
        Nv105T.p("koran186_main", "Main photo", "Foto utama", "Photo principale", "Fő fotó", "メイン写真", "主相片");
        Nv105T.p("koran186_main_s", "Used when a scene has no photo of its own (empty = song cover)", "Dipakai saat adegan tidak punya foto sendiri (kosong = sampul lagu)", "Utilisée quand une scène n'a pas sa photo (vide = pochette)", "Akkor használatos, ha egy jelenetnek nincs saját fotója (üres = borító)", "シーンに写真がない場合に使用（空＝ジャケット）", "場景沒有自己的相片時使用（空白 = 封面）");
        Nv105T.p("koran186_head", "Newspaper headline", "Headline koran", "Gros titre du journal", "Újságcím", "新聞見出し", "報紙標題");
        Nv105T.p("koran186_head_h", "Empty = chorus line", "Kosong = baris chorus", "Vide = refrain", "Üres = refrénsor", "空＝サビの行", "空白 = 副歌行");
        Nv105T.p("koran186_acc", "Accent colour", "Warna aksen", "Couleur d'accent", "Kiemelő szín", "アクセントカラー", "強調色");
        Nv105T.p("vt152_demo", "Your lyrics appear here", "Liriknya tampil di sini", "Tes paroles apparaissent ici", "Itt jelenik meg a dalszöveg", "ここに歌詞が表示されます", "歌詞會顯示在這裡");
    }

    static void init() {}

    static String name(String id) {
        if (Nv152Tpl.YY.equals(id)) return Nv105T.t("vt152_n_yy");
        if (Nv152Tpl.PROF.equals(id)) return Nv105T.t("vt152_n_prof");
        if (Nv152Tpl.KAR.equals(id)) return Nv105T.t("vt152_n_kar");
        if (Nv152Tpl.RAIN.equals(id)) return Nv105T.t("vt152_n_rain");
        if (Nv152Tpl.CODE.equals(id)) return Nv105T.t("vt152_n_code");
        if (Nv152Tpl.CD.equals(id)) return Nv105T.t("tmpl158_n");   // r7-tmpl
        if (Nv152Tpl.VIZ.equals(id)) return Nv105T.t("viz158_n");   // r7-viz
        if (Nv152Tpl.KORAN.equals(id)) return Nv105T.t("koran186_n");   // r30
        return "";
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    static final int MAX_SIDE = 10;
    /** FX bit -> string index (vt152_fxN). */
    static int fxKey(int bit) {
        int[] order = {Nv152Tpl.FX_ZOOM, Nv152Tpl.FX_SHAKE, Nv152Tpl.FX_FLASH, Nv152Tpl.FX_BLUR, Nv152Tpl.FX_LEAK, Nv152Tpl.FX_BADGE, Nv152Tpl.FX_RIM, Nv152Tpl.FX_ICON,
                Nv152Tpl.FX_RAIN, Nv152Tpl.FX_BLOOM, Nv152Tpl.FX_SWAY, Nv152Tpl.FX_DOF, Nv152Tpl.FX_POPUP, Nv152Tpl.FX_WARN, Nv152Tpl.FX_STATUS, Nv152Tpl.FX_TILT,
                Nv152Tpl.FX_TERM, Nv152Tpl.FX_FADE};
        for (int i = 0; i < order.length; i++) if (order[i] == bit) return i;
        return 0;
    }

    final Nv122Lv e;
    final Nv152VtMedia media;
    final Nv152VtRun run;
    LinearLayout cardRow, desc, spotBox, optBox, txBox, lyrBox;   // r8-tmpl: shared lyric controls
    final Map<String, ImageView> cardImg = new HashMap<String, ImageView>();
    final Map<String, View> cardBox = new HashMap<String, View>();
    final Map<String, Bitmap> prevCache = new HashMap<String, Bitmap>();
    String builtKey;
    boolean force;
    volatile String beatKey;
    final java.util.concurrent.atomic.AtomicBoolean beatCancel = new java.util.concurrent.atomic.AtomicBoolean();
    String prefetchKey;

    Nv152VtUi(Nv122Lv e) {
        this.e = e;
        media = new Nv152VtMedia(e.a);
        run = new Nv152VtRun(media);
        media.onChange = new Runnable() { public void run() { onMediaChanged(); } };
    }

    Nv152VtSt tp() { return e.st.tp; }
    Nv122Ui ui() { return e.ui; }
    int dp(float v) { return e.ui.dp(v); }

    static final String STD = "std", SPOT = "spot";
    static final String[] CARDS = {STD, SPOT, Nv152Tpl.YY, Nv152Tpl.PROF, Nv152Tpl.KAR, Nv152Tpl.RAIN, Nv152Tpl.CODE, Nv152Tpl.CD, Nv152Tpl.VIZ, Nv152Tpl.KORAN};   // r30 koran   // r7-tmpl, r7-viz

    String current() { Nv152VtSt tp = tp(); return tp.on() ? tp.id : e.st.sin.any() ? SPOT : STD; }

    static String cardName(String id) {
        if (STD.equals(id)) return Nv105T.t("sn132_std");
        if (SPOT.equals(id)) return Nv105T.t("sn132_sin");
        return name(id);
    }

    static String cardDesc(String id) { return Nv105T.t(Nv152Tpl.CD.equals(id) ? "tmpl158_d" : Nv152Tpl.VIZ.equals(id) ? "viz158_d" : Nv152Tpl.KORAN.equals(id) ? "koran186_d" : "vt152_d_" + id); }   // r30   // r7-tmpl, r7-viz

    static String ratioName(String id) {
        int r = Nv152VtPure.ratioOf(id);
        return r < 0 ? "" : Nv122LvR.St.RN[r];
    }

    // =================================================================== Template panel
    /** Chooser + options (called once from Nv122Pv.controls, before Tema / Warna sorotan). */
    void buildTpl(LinearLayout col) {
        col.addView(ui().head(t("sn132_style")));
        HorizontalScrollView hs = new HorizontalScrollView(e.a);
        hs.setHorizontalScrollBarEnabled(false);
        cardRow = new LinearLayout(e.a);
        cardRow.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(cardRow);
        col.addView(hs, new LinearLayout.LayoutParams(-1, -2));
        for (final String id : CARDS) {
            LinearLayout c = new LinearLayout(e.a);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setPadding(dp(6), dp(6), dp(6), dp(8));
            ImageView iv = new ImageView(e.a);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            c.addView(iv, new LinearLayout.LayoutParams(dp(116), dp(80)));
            TextView n = Nv120.one(e.a, cardName(id), 13, Nv120.on(e.th.card), true);
            n.setPadding(0, dp(6), 0, 0);
            c.addView(n, new LinearLayout.LayoutParams(dp(116), -2));
            String rn = ratioName(id);
            TextView r = Nv120.one(e.a, rn.length() == 0 ? "\u2014" : rn, 11, Nv120.on2(e.th.card), false);
            c.addView(r, new LinearLayout.LayoutParams(dp(116), -2));
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { select(id); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.rightMargin = dp(8); lp.topMargin = dp(4);
            cardRow.addView(c, lp);
            cardImg.put(id, iv);
            cardBox.put(id, c);
        }
        desc = new LinearLayout(e.a); desc.setOrientation(LinearLayout.VERTICAL);
        col.addView(desc, new LinearLayout.LayoutParams(-1, -2));
        spotBox = new LinearLayout(e.a); spotBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(spotBox, new LinearLayout.LayoutParams(-1, -2));
        optBox = new LinearLayout(e.a); optBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(optBox, new LinearLayout.LayoutParams(-1, -2));
        renderPreviews();
    }

    /** r8-tmpl (Nova 12:27): Lirik panel box for built-in templates (called once from Nv122Lv.controls). */
    void buildLyricBox(LinearLayout col) {
        lyrBox = new LinearLayout(e.a); lyrBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(lyrBox, new LinearLayout.LayoutParams(-1, -2));
    }

    /** Teks panel box (called once from Nv122Lv.controls). */
    void buildText(LinearLayout col) {
        txBox = new LinearLayout(e.a); txBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(txBox, new LinearLayout.LayoutParams(-1, -2));
    }

    void select(String id) {
        String cur = current();
        if (id.equals(cur)) return;
        Nv152VtSt tp = tp();
        boolean toNew = Nv152VtPure.isNew(id);
        if (toNew && e.clips.size() > Nv152VtPure.maxParts(id)) { NvUtil.toast(f("vt152_tmax", Nv152VtPure.maxParts(id))); return; }
        if (e.playing || e.preparing) e.stopPreview();
        boolean wasNew = tp.on();
        if (toNew) {
            if (!wasNew) tp.prevRatio = e.st.ratio;
            tp.id = id;
            if (tp.seed == 0) tp.seed = 1 + (long) (Math.random() * 1e9);
            e.st.ratio = ratio(id);
            e.releaseBg(); e.bgTv.setVisibility(View.GONE);
        } else {
            tp.id = "";
            if (wasNew) {
                if (tp.prevRatio >= 0 && tp.prevRatio < Nv122LvR.St.RN.length) e.st.ratio = tp.prevRatio;
                tp.prevRatio = -1;
                if (e.st.bg == Nv122LvR.BG_VIDEO && e.st.bgVideo != null) {
                    if (e.bgTv.getVisibility() == View.VISIBLE && e.bgTv.isAvailable()) e.startBgVideo(); else e.bgTv.setVisibility(View.VISIBLE);
                }
            }
            // the old Template section behaviour (Nv138Style.fill): Standar / Gaya Spotify presets
            Nv132Sin s = e.st.sin;
            if (SPOT.equals(id)) { if (!s.any()) { s.preset(true); e.st.fx.on[Nv122Fx.WATER] = true; e.st.fx.refreshRows(); } }
            else if (s.any()) s.preset(false);
        }
        e.mixCache = null;
        force = true;
        e.rebuildRatio();
        e.layoutFrame();
        e.rebuildControls();
        e.refreshAnim();
        e.applyVideoVolumes();
        e.redraw();
        if (tp.on()) prefetch();
    }

    /** Video size index for a template (renderer's aspect when it exists). */
    static int ratio(String id) {
        int[] asp = null;
        try { Nv152Tpl.R r = Nv152Tpl.create(id); if (r != null) { asp = r.aspect(); r.release(); } } catch (Throwable ignored) {}
        return Nv152VtPure.ratioOf(asp, id);
    }

    /** After restore / gallery apply: a template project keeps its forced size and the parts limit. */
    void enforce() {
        Nv152VtSt tp = tp();
        if (tp.id == null) tp.id = "";
        if (!tp.on()) { if (!"".equals(tp.id)) tp.id = ""; return; }
        e.st.ratio = ratio(tp.id);
        if (tp.a.size() > MAX_SIDE) tp.a.subList(MAX_SIDE, tp.a.size()).clear();
        if (tp.b.size() > MAX_SIDE) tp.b.subList(MAX_SIDE, tp.b.size()).clear();
        while (tp.fgl.size() > 1) tp.fgl.remove(tp.fgl.size() - 1);
        // 1.23 r2 (tpl)
        if (tp.fgo == null) tp.fgo = new ArrayList<Nv152VtMed>();
        while (tp.fgo.size() > 1) tp.fgo.remove(tp.fgo.size() - 1);
        if (tp.fgl.isEmpty() && !tp.fgo.isEmpty()) { tp.fgl.add(tp.fgo.remove(0)); tp.cutMode = 0; }
        if (tp.fgo.isEmpty()) tp.cutMode = 0;
        tp.cutTol = Math.max(Nv153TpCutPure.TOL_MIN, Math.min(Nv153TpCutPure.TOL_MAX, tp.cutTol));
        if (tp.efx == null) tp.efx = new Nv122Fx();
    }

    // =================================================================== refresh (rebuildControls)
    void refresh() {
        if (cardRow == null) return;
        Nv152VtSt tp = tp();
        String cur = current();
        for (String id : CARDS) {
            View v = cardBox.get(id);
            boolean sel = id.equals(cur);
            if (v != null) v.setBackground(Nv120.box(e.th.card, dp(14), sel ? e.th.accFg : e.th.line, sel ? dp(2) : 1));
        }
        boolean on = tp.on();
        // panels of Standar / Gaya Spotify vs. template
        if (e.bgBox != null) e.bgBox.setVisibility(on ? View.GONE : View.VISIBLE);
        if (e.fxOld != null) e.fxOld.setVisibility(on ? View.GONE : View.VISIBLE);
        e.pv.showTheme(!on);
        e.showLyricStyle(!on);
        // structure key: rebuild text / media boxes only when it changed (keeps the keyboard while typing)
        StringBuilder k = new StringBuilder(cur).append('|');
        for (Nv122.Clip c : e.clips) k.append(System.identityHashCode(c)).append(c.lyrDone ? 'l' : '-').append(c.L != null && !c.L.empty() && !c.L.estimated ? 's' : '-').append(',');
        k.append(e.st.sin.band).append(e.st.sin.lyric);
        String key = k.toString();
        if (!force && key.equals(builtKey)) { refreshThumbs(); return; }
        force = false;
        builtKey = key;
        desc.removeAllViews();
        desc.addView(ui().note(cardDesc(cur)));
        spotBox.removeAllViews();
        if (SPOT.equals(cur)) Nv138Style.fillSub(ui(), spotBox, e.st.sin, e.st.fx, new Runnable() { public void run() { force = true; e.rebuildControls(); e.redraw(); } });
        buildOptions(cur);
        if (lyrBox != null) { lyrBox.removeAllViews(); if (on) Nv159Tmpl.buildLyric(this, lyrBox); }   // r8-tmpl
        buildMedia(cur);
        buildTexts(cur);
        buildFx(cur);
        renderPreviews();
    }

    void buildOptions(String id) {
        optBox.removeAllViews();
        final Nv152VtSt tp = tp();
        if (Nv152Tpl.KAR.equals(id) || Nv152Tpl.KORAN.equals(id)) {   // r30 koran accent
            optBox.addView(ui().note(t(Nv152Tpl.KORAN.equals(id) ? "koran186_acc" : "vt152_acc")));
            LinearLayout r = ui().row(optBox);
            ui().swatches(r, new int[]{0xFFE53935, 0xFFFF5FA2, 0xFFFFC24A, 0xFF1ED760, 0xFF3EA6FF, 0xFFB06CFF, 0xFFFFFFFF}, tp.accent | 0xFF000000,
                    new Nv120List.Cb<Integer>() { public void on(Integer c) { tp.accent = c | 0xFF000000; force = true; e.rebuildControls(); e.redraw(); } });
            LinearLayout cc = new LinearLayout(e.a); cc.setOrientation(LinearLayout.VERTICAL);
            optBox.addView(cc, new LinearLayout.LayoutParams(-1, -2));
            ui().customColor(cc, tp.accent | 0xFF000000, new Nv120List.Cb<Integer>() { public void on(Integer c) { tp.accent = c | 0xFF000000; e.redraw(); } });
        } else if (Nv152Tpl.VIZ.equals(id)) {
            // r7-viz item 20: theme colour (deep purple default)
            optBox.addView(ui().note(t("viz158_col")));
            optBox.addView(ui().note(t("viz158_col_s")));
            LinearLayout r = ui().row(optBox);
            ui().swatches(r, VIZ_COLS, tp.vizCol | 0xFF000000,
                    new Nv120List.Cb<Integer>() { public void on(Integer c) { tp.vizCol = c | 0xFF000000; force = true; e.rebuildControls(); e.redraw(); } });
            LinearLayout cc = new LinearLayout(e.a); cc.setOrientation(LinearLayout.VERTICAL);
            optBox.addView(cc, new LinearLayout.LayoutParams(-1, -2));
            ui().customColor(cc, tp.vizCol | 0xFF000000, new Nv120List.Cb<Integer>() { public void on(Integer c) { tp.vizCol = c | 0xFF000000; e.redraw(); } });
        } else if (Nv152Tpl.CODE.equals(id)) {
            optBox.addView(ui().note(t("vt152_lang")));
            LinearLayout r = ui().row(optBox);
            ui().chip(r, t("vt152_ts"), tp.lang == 0, new View.OnClickListener() { public void onClick(View v) { tp.lang = 0; force = true; e.rebuildControls(); e.redraw(); } });
            ui().chip(r, t("vt152_js"), tp.lang == 1, new View.OnClickListener() { public void onClick(View v) { tp.lang = 1; force = true; e.rebuildControls(); e.redraw(); } });
        }
        if (Nv152VtPure.isNew(id) && Nv152Tpl.create(id) == null) optBox.addView(ui().note(t("vt152_na")));
    }

    // =================================================================== Overlay panel: media slots
    final List<Runnable> thumbFix = new ArrayList<Runnable>();

    void buildMedia(String id) {
        LinearLayout ov = e.ovTpl;
        if (ov == null) return;
        ov.removeAllViews();
        thumbFix.clear();
        final Nv152VtSt tp = tp();
        if (Nv152Tpl.YY.equals(id)) {
            series(ov, "vt152_left", tp.a, true, 0);
            series(ov, "vt152_right", tp.b, true, 1);
        } else if (Nv152Tpl.PROF.equals(id)) {
            ov.addView(ui().head(t("vt152_avatar")));
            ov.addView(ui().note(t("vt152_avatar_s")));
            for (int i = 0; i < e.clips.size(); i++) avatarRow(ov, e.clips.get(i), i);
        } else if (Nv152Tpl.KAR.equals(id)) {
            single(ov, "vt152_bg", "vt152_bg_photo_s", tp.a, false, 1920);
            single(ov, "vt152_char", "vt152_char_s", tp.fgl, false, 1600);
            cleanBox(ov, tp);   // 1.23 r2 task 7: manual "Bersihkan latar belakang" next to Karakter (PNG)
        } else if (Nv152Tpl.RAIN.equals(id)) {
            // 1.23 r2 task 8: Latar = colour only (+Foto / +Video background and "Latar depan" deleted by Nova); scene on the right
            ov.addView(ui().head(t("vt152_bg")));
            ov.addView(ui().note(t("tpl153_bgc_s")));
            LinearLayout r = ui().row(ov);
            ui().swatches(r, RAIN_COLS, tp.bgc | 0xFF000000, new Nv120List.Cb<Integer>() { public void on(Integer c) { tp.bgc = c | 0xFF000000; force = true; e.rebuildControls(); e.redraw(); } });
            LinearLayout cc = new LinearLayout(e.a); cc.setOrientation(LinearLayout.VERTICAL);
            ov.addView(cc, new LinearLayout.LayoutParams(-1, -2));
            ui().customColor(cc, tp.bgc | 0xFF000000, new Nv120List.Cb<Integer>() { public void on(Integer c) { tp.bgc = c | 0xFF000000; e.redraw(); } });
            single(ov, "tpl153_scene", "tpl153_scene_s", tp.a, false, 1920);
        } else if (Nv152Tpl.CODE.equals(id)) {
            ov.addView(ui().head(t("vt152_bg")));
            ov.addView(ui().note(t("vt152_no_media")));
        } else if (Nv152Tpl.CD.equals(id)) {
            // r7-tmpl item 16: (a) intro insert photos = own set (tp.a), (b) per-song disc picture per slot
            ov.addView(ui().head(t("tmpl158_intro")));
            ov.addView(ui().note(t("tmpl158_intro_s")));
            if (!tp.a.isEmpty()) {
                HorizontalScrollView hs = new HorizontalScrollView(e.a);
                hs.setHorizontalScrollBarEnabled(false);
                LinearLayout row = new LinearLayout(e.a);
                hs.addView(row);
                for (final Nv152VtMed m : new ArrayList<Nv152VtMed>(tp.a))
                    thumb(row, m, 1080, new Runnable() { public void run() { tp.a.remove(m); changed(); } });
                ov.addView(hs, new LinearLayout.LayoutParams(-1, -2));
            }
            LinearLayout add = ui().row(ov);
            addChips(add, tp.a, MAX_SIDE, false, 1080);
            ov.addView(ui().head(t("tmpl158_disc")));
            ov.addView(ui().note(t("tmpl158_disc_s")));
            for (int i = 0; i < e.clips.size(); i++) avatarRow(ov, e.clips.get(i), i);
        } else if (Nv152Tpl.KORAN.equals(id)) {
            // r30 koran: scene photo/video series + main photo + per-song photo (cover fallback)
            seriesPlain(ov, "koran186_media", tp.a);
            single(ov, "koran186_main", "koran186_main_s", tp.fgl, true, 1600);
            ov.addView(ui().head(t("vt152_avatar")));
            ov.addView(ui().note(t("vt152_avatar_s")));
            for (int i = 0; i < e.clips.size(); i++) avatarRow(ov, e.clips.get(i), i);
        } else if (Nv152Tpl.VIZ.equals(id)) {
            // r7-viz item 20: optional background + silhouette pictures (built-in scene/figure when empty)
            single(ov, "viz158_bg", "viz158_bg_s", tp.a, false, 1920);
            single(ov, "viz158_sil", "viz158_sil_s", tp.fgl, false, 1600);
            Nv159Tmpl.buildVizSliders(this, ov);   // r8-tmpl item 8: background brightness + silhouette size
        }
    }

    /** 1.23 r2 task 8: Hujan Sinematik background colours (first = default slate blue-grey sampled from Nova's reference). */
    static final int[] RAIN_COLS = {Nv152TpRain.DEF_BG, 0xFF141C2B, 0xFF1B2B4D, 0xFF12343A, 0xFF2E2238, 0xFF3A3633, 0xFF0A0B0E};
    /** r7-viz item 20: Visualizer theme colours (first = deep purple default). */
    static final int[] VIZ_COLS = {Nv158VizPure.DEF_COL, 0xFF3B1D8F, 0xFFB06CFF, 0xFF2B6AD8, 0xFF12B5A5, 0xFFE53935, 0xFFFF5FA2};

    // =================================================================== 1.23 r2 task 7: Bersihkan latar belakang (KAR)
    boolean cutting; int cutPct = -1; Runnable tolJob;

    /** Manual cleanup of the character picture: button, then mode chips, tolerance (plain mode) and Restore original. */
    void cleanBox(LinearLayout ov, final Nv152VtSt tp) {
        if (tp.fgl.isEmpty()) return;
        LinearLayout box = new LinearLayout(e.a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(8), dp(12), dp(10));
        box.setBackground(Nv120.box(e.th.card, dp(14), e.th.line, 1));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(10);
        ov.addView(box, bl);
        final boolean done = !tp.fgo.isEmpty();
        // title only once the picture is cleaned (before that the button itself carries the name — nothing doubled)
        if (done || cutting) box.addView(Nv120.one(e.a, "\u2702  " + t("tpl153_clean"), 15, Nv120.on(e.th.card), true));
        box.addView(ui().note(t("tpl153_clean_s")));
        if (cutting) { box.addView(ui().note(f("tpl153_cleaning", Math.max(0, cutPct)))); return; }
        LinearLayout r = ui().row(box);
        if (!done) {
            ui().chip(r, "\u2702 " + t("tpl153_clean"), false, new View.OnClickListener() { public void onClick(View v) { clean(Nv153TpCut.MODE_AUTO); } });
            return;
        }
        ui().chip(r, t("tpl153_m_plain"), tp.cutMode == Nv153TpCut.MODE_PLAIN, new View.OnClickListener() { public void onClick(View v) { if (tp.cutMode != Nv153TpCut.MODE_PLAIN) clean(Nv153TpCut.MODE_PLAIN); } });
        ui().chip(r, t("tpl153_m_ai"), tp.cutMode == Nv153TpCut.MODE_AI, new View.OnClickListener() { public void onClick(View v) { if (tp.cutMode != Nv153TpCut.MODE_AI) clean(Nv153TpCut.MODE_AI); } });
        if (tp.cutMode == Nv153TpCut.MODE_PLAIN) {
            box.addView(ui().note(t("tpl153_tol")));
            final android.widget.SeekBar sb = ui().seek(tp.cutTol, new Nv120List.Cb<Integer>() { public void on(final Integer v) {
                if (tolJob != null) NvUtil.MAIN.removeCallbacks(tolJob);
                tolJob = new Runnable() { public void run() { tolJob = null; if (e.closed || cutting) return; tp.cutTol = v; clean(Nv153TpCut.MODE_PLAIN); } };
                NvUtil.MAIN.postDelayed(tolJob, 450);
            }});
            box.addView(sb, new LinearLayout.LayoutParams(-1, dp(36)));
        }
        LinearLayout r2 = ui().row(box);
        ui().chip(r2, "\u21BA " + t("tpl153_restore"), false, new View.OnClickListener() { public void onClick(View v) { restoreChar(tp); } });
    }

    /** Runs the cleanup on the ORIGINAL character picture (never on an already cleaned one). */
    void clean(final int mode) {
        final Nv152VtSt tp = tp();
        if (cutting || tp.fgl.isEmpty()) return;
        final Nv152VtMed orig = tp.fgo.isEmpty() ? tp.fgl.get(0) : tp.fgo.get(0);
        final Nv152VtMed cur = tp.fgl.get(0);
        if (orig == null || orig.u == null || orig.video) return;
        cutting = true; cutPct = 0;
        force = true; e.rebuildControls();
        Nv153TpCut.start(e.a, orig.u, mode, tp.cutTol, new Nv131Cut.Prog() { public void on(final int pct) {
            if (pct == cutPct) return;
            cutPct = pct;
            NvUtil.MAIN.post(new Runnable() { public void run() { if (!e.closed && cutting) { force = true; e.rebuildControls(); } } });
        }}, new Nv153TpCut.Done() { public void on(int code, Uri out, int used) {
            cutting = false; cutPct = -1;
            if (e.closed) return;
            Nv152VtSt now = tp();
            // the user changed / removed the character meanwhile: drop the result
            boolean same = now == tp && !now.fgl.isEmpty() && now.fgl.get(0).key().equals(cur.key());
            if (!same) { changed(); return; }
            if (code == Nv153TpCut.OK && out != null) {
                if (now.fgo.isEmpty()) now.fgo.add(orig.copy());
                now.fgl.clear();
                Nv152VtMed m = new Nv152VtMed(out, false);
                now.fgl.add(m);
                now.cutMode = used;
                media.get(m, 1600);
                if (mode == Nv153TpCut.MODE_AUTO) NvUtil.toast(t("tpl153_done"));
            } else NvUtil.toast(t(code == Nv153TpCut.FAILED ? "tpl153_fail" : "tpl153_none"));
            changed();
        }});
    }

    void restoreChar(Nv152VtSt tp) {
        if (tp.fgo.isEmpty() || cutting) return;
        Nv152VtMed o = tp.fgo.get(0);
        tp.fgo.clear();
        tp.fgl.clear();
        tp.fgl.add(o);
        tp.cutMode = 0;
        media.get(o, 1600);
        changed();
    }

    /** YY side: thumbnails (tap × to remove), + Photo / + Video, colour style. */
    void series(LinearLayout ov, String head, final List<Nv152VtMed> l, boolean video, final int side) {
        ov.addView(ui().head(t(head)));
        ov.addView(ui().note(f("vt152_series_s", MAX_SIDE)));
        HorizontalScrollView hs = new HorizontalScrollView(e.a);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(e.a);
        hs.addView(row);
        for (final Nv152VtMed m : new ArrayList<Nv152VtMed>(l)) thumb(row, m, 1080, new Runnable() { public void run() { l.remove(m); changed(); } });
        if (!l.isEmpty()) ov.addView(hs, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout add = ui().row(ov);
        addChips(add, l, MAX_SIDE, video, 1080);
        ov.addView(ui().note(t("vt152_style")));
        LinearLayout sr = ui().row(ov);
        final Nv152VtSt tp = tp();
        int cur = side == 0 ? tp.styleA : tp.styleB;
        for (int i = 0; i <= 4; i++) {
            final int k = i;
            ui().chip(sr, t("vt152_st" + i), cur == i, new View.OnClickListener() { public void onClick(View v) {
                if (side == 0) tp.styleA = k; else tp.styleB = k;
                force = true; e.rebuildControls(); e.redraw(); } });
        }
    }

    /** r30 koran: photo/video series without the YY colour-style chips. */
    void seriesPlain(LinearLayout ov, String head, final List<Nv152VtMed> l) {
        ov.addView(ui().head(t(head)));
        ov.addView(ui().note(f("vt152_series_s", MAX_SIDE)));
        if (!l.isEmpty()) {
            HorizontalScrollView hs = new HorizontalScrollView(e.a);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout row = new LinearLayout(e.a);
            hs.addView(row);
            for (final Nv152VtMed m : new ArrayList<Nv152VtMed>(l)) thumb(row, m, 1080, new Runnable() { public void run() { l.remove(m); changed(); } });
            ov.addView(hs, new LinearLayout.LayoutParams(-1, -2));
        }
        LinearLayout add = ui().row(ov);
        addChips(add, l, MAX_SIDE, true, 1080);
    }

    /** One slot (0 or 1 medium): thumbnail + Change / Remove. */
    void single(LinearLayout ov, String head, String sub, final List<Nv152VtMed> l, boolean video, int max) {
        ov.addView(ui().head(t(head)));
        ov.addView(ui().note(t(sub)));
        if (!l.isEmpty()) {
            LinearLayout row = new LinearLayout(e.a);
            ov.addView(row, new LinearLayout.LayoutParams(-1, -2));
            final Nv152VtMed m = l.get(0);
            thumb(row, m, max, new Runnable() { public void run() { l.remove(m); if (l == tp().fgl) { tp().fgo.clear(); tp().cutMode = 0; } changed(); } });
        }
        LinearLayout add = ui().row(ov);
        addChips(add, l, 1, video, max);
    }

    void addChips(LinearLayout row, final List<Nv152VtMed> l, final int max, boolean video, final int px) {
        ui().chip(row, t("pj122_add_photo"), false, new View.OnClickListener() { public void onClick(View v) { pick(l, max, false, px); } });
        if (video) ui().chip(row, t("pj122_add_video"), false, new View.OnClickListener() { public void onClick(View v) { pick(l, max, true, px); } });
    }

    void pick(final List<Nv152VtMed> l, final int max, final boolean video, final int px) {
        if (max > 1 && l.size() >= max) { NvUtil.toast(f("vt152_max", max)); return; }
        Nv121Pick.pick(e.a, video ? "video/*" : "image/*", new Nv120List.Cb<Uri>() { public void on(Uri u) {
            if (e.closed || u == null) return;
            Nv152VtMed m = new Nv152VtMed(u, video);
            if (max == 1) l.clear();
            if (l == tp().fgl) { tp().fgo.clear(); tp().cutMode = 0; }   // 1.23 r2: a new character starts uncleaned
            if (l.size() >= max) return;
            l.add(m);
            media.get(m, px);
            changed();
        }});
    }

    /** Profil: avatar of one part. */
    void avatarRow(LinearLayout ov, final Nv122.Clip c, int i) {
        LinearLayout box = new LinearLayout(e.a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(8), dp(12), dp(8));
        box.setBackground(Nv120.box(e.th.card, dp(14), e.th.line, 1));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(8);
        ov.addView(box, bl);
        box.addView(Nv120.one(e.a, f("vt152_part", i + 1) + "  \u00b7  " + (c.s.title == null ? "" : c.s.title), 14, Nv120.on(e.th.card), true));
        LinearLayout row = new LinearLayout(e.a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(row, new LinearLayout.LayoutParams(-1, -2));
        if (c.tpAv != null) thumb(row, c.tpAv, 512, new Runnable() { public void run() { c.tpAv = null; changed(); } });
        else {
            ImageView iv = new ImageView(e.a);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            if (c.cover != null) iv.setImageBitmap(c.cover); else iv.setBackgroundColor(0xFF1A2228);
            row.addView(iv, new LinearLayout.LayoutParams(dp(56), dp(56)));
        }
        LinearLayout ch = ui().row(box);
        ui().chip(ch, t("vt152_cover"), c.tpAv == null, new View.OnClickListener() { public void onClick(View v) { if (c.tpAv != null) { c.tpAv = null; changed(); } } });
        ui().chip(ch, t("pj122_add_photo"), false, new View.OnClickListener() { public void onClick(View v) { pickAvatar(c, false); } });
        ui().chip(ch, t("pj122_add_video"), false, new View.OnClickListener() { public void onClick(View v) { pickAvatar(c, true); } });
    }

    void pickAvatar(final Nv122.Clip c, final boolean video) {
        Nv121Pick.pick(e.a, video ? "video/*" : "image/*", new Nv120List.Cb<Uri>() { public void on(Uri u) {
            if (e.closed || u == null) return;
            c.tpAv = new Nv152VtMed(u, video);
            media.get(c.tpAv, Nv152Tpl.CD.equals(tp().id) ? 1024 : 512);   // r7-tmpl
            changed();
        }});
    }

    /** Thumbnail tile (still when loaded) with × to remove. */
    void thumb(LinearLayout row, final Nv152VtMed m, int px, final Runnable remove) {
        FrameLayout f = new FrameLayout(e.a);
        final ImageView iv = new ImageView(e.a);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackgroundColor(0xFF2A2A2A);
        f.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        if (m.video) {
            TextView pl = Nv120.tv(e.a, "\u25B6", 12, 0xFFFFFFFF, true);
            pl.setPadding(dp(4), 0, dp(4), 0);
            pl.setBackground(Nv120.box(0x99000000, dp(6), 0, 0));
            f.addView(pl, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.LEFT));
        }
        TextView x = Nv120.tv(e.a, "\u00D7", 15, 0xFFFFFFFF, true);
        x.setGravity(Gravity.CENTER);
        x.setBackground(Nv120.box(0xAA000000, dp(11), 0, 0));
        x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { remove.run(); } });
        f.addView(x, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.TOP | Gravity.RIGHT));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(64), dp(64)); lp.rightMargin = dp(8); lp.topMargin = dp(6);
        row.addView(f, lp);
        final Nv152VtMedia.Item it = media.get(m, px);
        Runnable fix = new Runnable() { public void run() { if (it != null && it.still != null) iv.setImageBitmap(it.still); } };
        fix.run();
        thumbFix.add(fix);
    }

    void refreshThumbs() { for (Runnable r : thumbFix) try { r.run(); } catch (Throwable ignored) {} }

    void changed() { force = true; e.rebuildControls(); e.redraw(); }

    boolean failToastShown;
    /** A medium finished loading: thumbnails + preview; unreadable ones are removed with a toast. */
    void onMediaChanged() {
        if (e.closed) return;
        Nv152VtSt tp = tp();
        boolean gone = false;
        gone |= dropFailed(tp.a); gone |= dropFailed(tp.b); gone |= dropFailed(tp.fgl);
        if (tp.fgl.isEmpty() && !tp.fgo.isEmpty()) { tp.fgl.add(tp.fgo.remove(0)); tp.cutMode = 0; while (tp.fgo.size() > 0) tp.fgo.remove(0); }   // cleaned PNG gone → original
        gone |= dropFailed(tp.fgo);
        for (Nv122.Clip c : e.clips) if (c.tpAv != null) { Nv152VtMedia.Item it = media.items.get(c.tpAv.key() + (c.tpAv.video ? "#v" : "#p")); if (it != null && it.failed) { c.tpAv = null; gone = true; } }
        if (gone) { NvUtil.toast(t("lv121_pick_fail")); changed(); return; }
        refreshThumbs();
        e.redrawOnly();
    }

    boolean dropFailed(List<Nv152VtMed> l) {
        boolean g = false;
        for (int i = l.size() - 1; i >= 0; i--) {
            Nv152VtMed m = l.get(i);
            Nv152VtMedia.Item it = media.items.get(m.key() + (m.video ? "#v" : "#p"));
            if (it != null && it.failed && !it.loading) { l.remove(i); g = true; }
        }
        return g;
    }

    // =================================================================== Teks panel
    void buildTexts(String id) {
        if (txBox == null) return;
        txBox.removeAllViews();
        final Nv152VtSt tp = tp();
        if (!Nv152VtPure.isNew(id)) return;   // r5-vid: Standar / Gaya Spotify: the own text layers (Nv156Vid, below) replace the info note
        if (Nv152Tpl.YY.equals(id)) {
            txBox.addView(ui().head(t("vt152_close")));
            txBox.addView(field(t("vt152_close_h"), tp.text, 1, new Nv120List.Cb<String>() { public void on(String s) { tp.text = s; e.redraw(); } }));
        } else if (Nv152Tpl.PROF.equals(id)) {
            txBox.addView(ui().head(t("vt152_names")));
            for (int i = 0; i < e.clips.size(); i++) {
                final Nv122.Clip c = e.clips.get(i);
                txBox.addView(ui().note(f("vt152_part", i + 1) + "  \u00b7  " + (c.s.title == null ? "" : c.s.title)));
                String art = c.s.artist == null ? "" : c.s.artist;
                txBox.addView(field(f("vt152_name_h", art), c.tpName, 1, new Nv120List.Cb<String>() { public void on(String s) { c.tpName = s; e.redraw(); } }));
                boolean synced = c.L != null && !c.L.empty() && !c.L.estimated;
                if (c.lyrDone && !synced)
                    txBox.addView(field(t("vt152_cap_h"), c.tpCap, 2, new Nv120List.Cb<String>() { public void on(String s) { c.tpCap = s; e.redraw(); } }));
            }
        } else if (Nv152Tpl.KAR.equals(id)) {
            txBox.addView(ui().head(t("vt152_credit")));
            txBox.addView(field(t("vt152_credit_h"), tp.text, 1, new Nv120List.Cb<String>() { public void on(String s) { tp.text = s; e.redraw(); } }));
            watermark(tp);
        } else if (Nv152Tpl.RAIN.equals(id)) {
            txBox.addView(ui().head(t("vt152_hdr")));
            txBox.addView(field(t("vt152_hdr_t"), tp.ttl, 1, new Nv120List.Cb<String>() { public void on(String s) { tp.ttl = s; e.redraw(); } }));
            txBox.addView(field(t("vt152_hdr_a"), tp.art, 1, new Nv120List.Cb<String>() { public void on(String s) { tp.art = s; e.redraw(); } }));
            watermark(tp);
        } else if (Nv152Tpl.CD.equals(id)) {
            // r7-tmpl: watermark default ON, text empty = "NovarioN", can be turned off (Nova 10:05)
            Nv138Style.toggle(ui(), txBox, "tmpl158_wm", "tmpl158_wm_s", tp.cdWm, new Runnable() { public void run() { tp.cdWm = !tp.cdWm; force = true; e.rebuildControls(); e.redraw(); } });
            if (tp.cdWm) txBox.addView(field(t("tmpl158_wm_h"), tp.cdWmT, 1, new Nv120List.Cb<String>() { public void on(String s) { tp.cdWmT = s; e.redraw(); } }));
        } else if (Nv152Tpl.KORAN.equals(id)) {
            // r30 koran: newspaper headline override (empty = chorus) + watermark
            txBox.addView(ui().head(t("koran186_head")));
            txBox.addView(field(t("koran186_head_h"), tp.text, 1, new Nv120List.Cb<String>() { public void on(String s) { tp.text = s; e.redraw(); } }));
            watermark(tp);
        } else if (Nv152Tpl.VIZ.equals(id)) {
            // r7-viz item 20: centre text (empty = NovarioN); lyrics on/off lives in Efek template (no duplicate)
            txBox.addView(ui().head(t("viz158_txt")));
            txBox.addView(field(t("viz158_txt_h"), tp.vizT, 1, new Nv120List.Cb<String>() { public void on(String s) { tp.vizT = s; e.redraw(); } }));
        } else if (Nv152Tpl.CODE.equals(id)) {
            txBox.addView(ui().head(t("vt152_file")));
            txBox.addView(field(t("vt152_file_h"), tp.file, 1, new Nv120List.Cb<String>() { public void on(String s) { tp.file = s; e.redraw(); } }));
            txBox.addView(ui().head(t("vt152_code_ed")));
            LinearLayout r = ui().row(txBox);
            for (int i = 0; i < e.clips.size(); i++) {
                final int k = i;
                ui().chip(r, f("vt152_part", i + 1), false, new View.OnClickListener() { public void onClick(View v) { codeDialog(k); } });
            }
        }
    }

    void watermark(final Nv152VtSt tp) {
        Nv138Style.toggle(ui(), txBox, "vt152_wm", "vt152_wm_s", tp.wmOn, new Runnable() { public void run() { tp.wmOn = !tp.wmOn; force = true; e.rebuildControls(); e.redraw(); } });
        if (tp.wmOn) txBox.addView(field(t("vt152_wm_h"), tp.wm, 1, new Nv120List.Cb<String>() { public void on(String s) { tp.wm = s; e.redraw(); } }));
    }

    EditText field(String hint, String val, int lines, Nv120List.Cb<String> cb) {
        EditText x = e.edit(hint, val == null ? "" : val, lines);
        x.addTextChangedListener(Nv122Lv.watch(cb));
        x.setLayoutParams(e.lpTop(8));
        return x;
    }

    /** Kode: one edit box per lyric line of part k (prefilled hint = automatic code; empty = automatic). */
    void codeDialog(int k) {
        if (k < 0 || k >= e.clips.size()) return;
        final Nv122.Clip c = e.clips.get(k);
        final Nv152VtSt tp = tp();
        ScrollView sv = new ScrollView(e.a);
        LinearLayout col = new LinearLayout(e.a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(8), dp(16), dp(8));
        sv.addView(col);
        Nv121Lrc.Lyrics L = c.L;
        int n = 0;
        if (L != null && !L.empty() && !L.estimated) {
            int m = L.lines.size();
            long[] ts = new long[m], te = new long[m];
            for (int i = 0; i < m; i++) { ts[i] = L.lines.get(i).t; te[i] = L.lines.get(i).end; }
            for (int i : Nv152VtPure.linesIn(ts, te, c.start, c.len)) {
                final Nv121Lrc.Line ln = L.lines.get(i);
                if (ln.text == null || ln.text.trim().length() == 0) continue;
                n++;
                TextView ly = Nv120.tv(e.a, ln.text.trim(), 13, e.th.fg2, false);
                ly.setPadding(0, dp(10), 0, dp(2));
                col.addView(ly);
                String auto = "";
                try { auto = Nv152TpCode.autoCode(ln.text.trim(), tp.lang); } catch (Throwable ignored) {}
                String cur = c.tpCode.get(ln.t);
                EditText x = e.edit(auto.length() > 0 ? auto : t("vt152_code_h"), cur == null ? "" : cur, 3);
                x.setTypeface(android.graphics.Typeface.MONOSPACE);
                x.addTextChangedListener(Nv122Lv.watch(new Nv120List.Cb<String>() { public void on(String s) {
                    String v = s == null ? "" : s;
                    if (v.trim().length() == 0) c.tpCode.remove(ln.t); else c.tpCode.put(ln.t, v);
                    c.tpCodeV++;
                    e.redraw();
                }}));
                col.addView(x, e.lpTop(4));
            }
        }
        if (n == 0) col.addView(ui().note(t("vt152_code_none")));
        try {
            new android.app.AlertDialog.Builder(e.a, e.th.dark ? android.R.style.Theme_Material_Dialog_Alert : android.R.style.Theme_Material_Light_Dialog_Alert)
                    .setTitle(f("vt152_code_part", k + 1)).setView(sv).setPositiveButton(t("vt152_done"), null).show();
        } catch (Throwable x) { Log.w(TAG, "code dialog", x); }
    }

    // =================================================================== Efek panel
    void buildFx(String id) {
        LinearLayout fx = e.fxTpl;
        if (fx == null) return;
        fx.removeAllViews();
        if (Nv152VtPure.isNew(id)) Nv156FxUi.templates(ui(), fx, e.st.fx, new Runnable() { public void run() { e.redraw(); } });   // r5-fx: new effects (compact row + ^) for templates
        if (!Nv152VtPure.isNew(id)) return;
        fx.addView(ui().head(t("vt152_fx_head")));
        fx.addView(ui().note(t("vt152_fx_note")));
        final Nv152VtSt tp = tp();
        long m = tp.fx();
        for (final int bit : Nv152VtPure.fxOf(id)) {
            if (bit == Nv152Tpl.FX_VIZ_LYR) continue;   // r8-tmpl: lyrics on/off lives in the Lirik panel (no duplicate)
            final boolean on = (m & (1L << bit)) != 0;
            int k = fxKey(bit);
            String fk = bit >= 29 ? "koran186_fx" + bit : bit >= 23 ? "viz158_fx" + bit : bit >= 18 ? "tmpl158_fx" + bit : "vt152_fx" + k;   // r30 koran fx names   // r7-tmpl CD, r7-viz effect names
            Nv138Style.toggle(ui(), fx, fk, fk + "_s", on, new Runnable() { public void run() {
                tp.setFx(bit, !on); force = true; e.rebuildControls(); e.redraw(); } });
        }
        // r8-tmpl (Nova 12:27): the editor's existing effects over EVERY template frame, each
        // optional, default off (was Kode + Visualizer only). Pecah bursts at lyric line ends.
        if (tp.efx == null) tp.efx = new Nv122Fx();
        tp.efx.redraws.clear();
        fx.addView(ui().head(t("tpl153_efx")));
        fx.addView(ui().note(t("tpl153_efx_s")));
        Nv122Fx.rows(ui(), fx, tp.efx, EFX_ORDER, new Runnable() { public void run() { e.redraw(); } });
    }

    /** Kode: all six editor effects in the editor's own order. */
    static final int[] EFX_ORDER = {Nv122Fx.STARS, Nv122Fx.GLOW, Nv122Fx.SHATTER, Nv122Fx.CLOUDS, Nv122Fx.SUN, Nv122Fx.WATER};

    /** Re-fills the Efek box when the Efek panel is built after the chooser (first show). */
    void lateBoxes() { force = true; }

    // =================================================================== labels for the timeline
    String[] overlayLabels() {
        Nv152VtSt tp = tp();
        List<String> o = new ArrayList<String>();
        String n = name(tp.id);
        if (Nv152Tpl.YY.equals(tp.id)) { if (!tp.a.isEmpty()) o.add(t("vt152_left") + " \u00b7 " + tp.a.size()); if (!tp.b.isEmpty()) o.add(t("vt152_right") + " \u00b7 " + tp.b.size()); }
        else if (Nv152Tpl.KAR.equals(tp.id)) { if (!tp.a.isEmpty()) o.add(t("vt152_bg")); if (!tp.fgl.isEmpty()) o.add(t("vt152_char")); }
        else if (Nv152Tpl.RAIN.equals(tp.id)) { if (!tp.a.isEmpty()) o.add(t("tpl153_scene")); }   // 1.23 r2: no foreground layer any more
        else if (Nv152Tpl.CD.equals(tp.id)) { if (!tp.a.isEmpty()) o.add(t("tmpl158_intro") + " \u00B7 " + tp.a.size()); }   // r7-tmpl
        else if (Nv152Tpl.VIZ.equals(tp.id)) { if (!tp.a.isEmpty()) o.add(t("viz158_bg")); if (!tp.fgl.isEmpty()) o.add(t("viz158_sil")); }   // r7-viz
        else if (Nv152Tpl.KORAN.equals(tp.id)) { if (!tp.a.isEmpty()) o.add(t("koran186_media") + " \u00B7 " + tp.a.size()); if (!tp.fgl.isEmpty()) o.add(t("koran186_main")); }   // r30
        if (o.isEmpty()) o.add(n);
        return o.toArray(new String[0]);
    }

    String[] textLabels() {
        Nv152VtSt tp = tp();
        List<String> o = new ArrayList<String>();
        o.add(t("pj122_l_lyrics"));
        if (Nv152Tpl.YY.equals(tp.id) && tp.text != null && tp.text.trim().length() > 0) o.add(tp.text.trim());
        if ((Nv152Tpl.KAR.equals(tp.id) || Nv152Tpl.RAIN.equals(tp.id)) && tp.wmOn) o.add(t("vt152_wm"));
        if (Nv152Tpl.CD.equals(tp.id) && tp.cdWm) o.add(t("tmpl158_wm"));   // r7-tmpl
        if (Nv152Tpl.VIZ.equals(tp.id)) o.add(Nv158VizPure.centreText(tp.vizT));   // r7-viz
        return o.toArray(new String[0]);
    }

    // =================================================================== preview drawing
    final Nv152VtRun.Frames prevFrames = new Nv152VtRun.Frames() { public Bitmap get(Nv152VtMedia.Item it, long localMs) { return media.preview(it, localMs, !e.playing); } };

    void drawOver(Canvas c, int W, int H, long T) {
        run.beat = beatFor();
        run.draw(c, W, H, T, tp(), e.st, e.clips, Math.max(1, e.playLen()), prevFrames);
    }

    Nv152VtBeat beat; String beatOf;
    // r7-perf: e.key() builds strings over all clips; re-checking it every preview frame is waste.
    // Check at most every 20th frame (a stale beat can drive energy/bpm for <= ~0.3 s after an edit,
    // then the re-mix path takes over exactly as before). New beat (onMix) resets the counter below.
    int beatChk;
    Nv152VtBeat beatCache;
    Nv152VtBeat beatFor() {
        if (beat == null) { beatCache = null; return null; }
        if (beatChk++ % 20 == 0) beatCache = e.key().equals(beatOf) ? beat : null;
        return beatCache;
    }

    /** New preview mix: beats / energy in the background. */
    void onMix(final Nv121Audio.Pcm p, final String key) {
        // r7-viz: a beat analysed for another template has no spectrum — re-analyse for the Visualizer
        boolean needSpec = Nv152Tpl.VIZ.equals(tp().id) && (beat == null || beat.spec == null);
        if (!tp().on() || p == null || key.equals(beatKey) || (key.equals(beatOf) && !needSpec)) return;
        beatKey = key;
        final long[] outs = outs(e.clips);
        final long total = e.playLen();
        new Thread(new Runnable() { public void run() {
            final Nv152VtBeat b;
            // 300: OOM/gagal analisis di thread latar tidak boleh jadi crash
            // sistem; beat kosong = template tetap jalan tanpa beat.
            try { b = Nv152VtBeat.analyse(p, outs, Nv122.XF, total, e.cancel, Nv152Tpl.VIZ.equals(tp().id)); }   // r7-viz spectrum
            catch (Throwable x) { Log.w(TAG, "beat analyse", x); beatKey = null; return; }
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (e.closed || !key.equals(beatKey)) return;
                beat = b; beatOf = key; beatKey = null; beatChk = 0; beatCache = b;   // r7-perf
                e.redrawOnly();
                if (Nv152Tpl.VIZ.equals(tp().id) && b.spec == null) onMix(p, key);   // r7-viz: switched mid-analysis
            }});
        }}, "nv152-vt-beat").start();
    }

    /** Template on + all songs ready: mix in the background once per key so beats are known before Play / export. */
    void prefetch() {
        if (!tp().on() || e.closed || e.clips.isEmpty() || e.playing || e.preparing) return;
        if (!Nv122.allReady(e.clips) || !Nv122Snd.bedsReady(e.clips) || !Nv158Aud.ready(e.clips)) return;   // r7-aud
        final String k = e.key();
        if (k.equals(prefetchKey) || k.equals(beatOf)) return;
        prefetchKey = k;
        if (e.mixCache != null && k.equals(e.mixKey)) { onMix(e.mixCache, k); return; }
        final List<Nv122.Clip> snap = new ArrayList<Nv122.Clip>(e.clips);
        new Thread(new Runnable() { public void run() {
            Nv121Audio.Pcm p = null;
            // 300: prefetch latar; OOM di sini cukup dicatat (pesan jujur
            // muncul saat pengguna menekan Play/ekspor), tidak crash.
            try { p = Nv158Aud.mix(snap, e.maxTotal(), e.cancel, e.st); } catch (Throwable x) { Log.w(TAG, "prefetch mix", x); }   // r7-aud
            final Nv121Audio.Pcm fp = p;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (e.closed || fp == null || !k.equals(e.key())) return;
                if (e.mixCache == null && !e.preparing) { e.mixCache = fp; e.mixKey = k; }
                onMix(fp, k);
            }});
        }}, "nv152-vt-mix").start();
    }

    static long[] outs(List<Nv122.Clip> cl) {
        long[] o = new long[cl.size()];
        for (int i = 0; i < o.length; i++) o[i] = cl.get(i).out();
        return o;
    }

    // =================================================================== export
    Nv121Export.Frame exportFrame(Nv122LvR.St s, List<Nv122.Clip> cl, int W, int H, long len, Nv121Audio.Pcm pcm, java.util.concurrent.atomic.AtomicBoolean cx) {
        Nv152VtBeat b = Nv152VtBeat.analyse(pcm, outs(cl), Nv122.XF, len, cx, Nv152Tpl.VIZ.equals(s.tp.id));   // r7-viz spectrum, same PCM as preview
        Nv152VtRun.awaitStills(media, s.tp, cl);
        return Nv152VtRun.exportFrame(e.a.getApplicationContext(), media, s.tp, s, cl, len, W, H, b);
    }

    // =================================================================== card previews
    volatile boolean rendering;
    String prevKey;

    void renderPreviews() {
        if (cardRow == null || rendering) return;
        Nv122.Clip c0 = e.clips.isEmpty() ? null : e.clips.get(0);
        final String key = (c0 == null ? "-" : System.identityHashCode(c0) + ":" + (c0.cover != null) + ":" + (c0.L != null)) + "|" + tp().styleA + tp().styleB + tp().accent + tp().lang
                + tp().a.size() + tp().b.size() + tp().fgl.size() + "|" + (tp().fg() == null ? "" : tp().fg().key()) + "|" + tp().bgc
                + "|" + tp().vizCol + "|" + tp().vizT   // r7-viz card follows theme colour + centre text
                + "|" + tp().lyrOn + tp().lyrFont + tp().lyrCol + tp().lyrSize + tp().lyrY + tp().vizBg + tp().vizSil;   // r8-tmpl
        if (key.equals(prevKey)) return;
        prevKey = key;
        rendering = true;
        final List<Nv122.Clip> snap = new ArrayList<Nv122.Clip>(e.clips);
        final Nv152VtSt base = tp().copy();
        final int acc = e.st.acc | 0xFF000000;
        final long still = e.stillT();
        new Thread(new Runnable() { public void run() {
            final Map<String, Bitmap> out = new HashMap<String, Bitmap>();
            try {
                for (String id : CARDS) out.put(id, preview(id, snap, base, acc, still));
            } catch (Throwable x) { Log.w(TAG, "previews", x); }
            NvUtil.MAIN.post(new Runnable() { public void run() {
                rendering = false;
                if (e.closed) return;
                for (Map.Entry<String, Bitmap> en : out.entrySet()) { ImageView iv = cardImg.get(en.getKey()); if (iv != null && en.getValue() != null) iv.setImageBitmap(en.getValue()); }
            }});
        }}, "nv152-vt-cards").start();
    }

    Bitmap preview(String id, List<Nv122.Clip> cl, Nv152VtSt base, int acc, long still) {
        int r = Nv152VtPure.ratioOf(id);
        int W = r == 1 ? 200 : r == 0 ? 158 : 348, H = r == 1 ? 200 : r == 0 ? 280 : 196;
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        if (!Nv152VtPure.isNew(id)) { mock(c, W, H, acc, SPOT.equals(id)); return b; }
        Nv152VtSt tp = base.copy();
        tp.id = id;
        if (tp.seed == 0) tp.seed = 7;
        Nv152VtRun rr = new Nv152VtRun(media);
        rr.demoLines = t("vt152_demo");
        try {
            if (cl.isEmpty()) { rr.placeholderDemo(c, W, H, id); return b; }
            long tot = 0;
            for (int i = 0; i < cl.size(); i++) tot += cl.get(i).out() - (i > 0 ? Nv122.XF : 0);
            long dur = Math.max(3000, Math.min(e.maxTotal(), tot));
            long t = Nv152Tpl.YY.equals(id) ? Math.min(2400, dur / 3) : Nv152Tpl.CODE.equals(id) ? dur / 2 : Nv152Tpl.CD.equals(id) ? Math.min(dur - 1, Math.max(still, 5200))
                    : Nv152Tpl.VIZ.equals(id) ? Math.min(dur - 1, Math.max(still, 2600)) : Nv152Tpl.KORAN.equals(id) ? Math.min(dur - 1, Math.max(still, dur * 3 / 4)) : Math.min(still, dur - 1);   // r30 koran card = newspaper   // r7-tmpl, r7-viz: card past the fade-in
            rr.draw(c, W, H, t, tp, e.st, cl, dur, new Nv152VtRun.Frames() { public Bitmap get(Nv152VtMedia.Item it, long l) { return it.still; } });
        } catch (Throwable x) { Log.w(TAG, "card " + id, x); }
        finally { rr.release(); }
        return b;
    }

    /** Standar / Gaya Spotify card picture: own simple mock-up of the playlist video. */
    static void mock(Canvas c, int W, int H, int acc, boolean spot) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        c.drawColor(0xFF0B0D12);
        if (!spot) { Nv156EdStd.mockEmpty(c, W, H, acc); return; }   // r5-ed item 5: Standar = empty canvas
        float u = Math.min(W, H);
        if (spot) {
            p.setShader(new LinearGradient(0, 0, 0, H, new int[]{0xFF14324A, 0xFF0B0D12}, null, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, p);
            p.setShader(null);
        }
        float x0 = W * 0.12f, w = W * 0.76f, rh = H * 0.14f;
        for (int i = 0; i < 4; i++) {
            float y = H * 0.16f + i * (rh + H * 0.04f);
            boolean sel = i == 1;
            p.setColor(sel ? (acc & 0x00FFFFFF) | 0x55000000 : 0x22FFFFFF);
            c.drawRoundRect(new RectF(x0, y, x0 + w, y + rh), u * 0.04f, u * 0.04f, p);
            p.setColor(sel ? acc : 0x66FFFFFF);
            c.drawRoundRect(new RectF(x0 + rh * 0.2f, y + rh * 0.2f, x0 + rh * 0.8f, y + rh * 0.8f), u * 0.02f, u * 0.02f, p);
            c.drawRect(x0 + rh, y + rh * 0.3f, x0 + rh + w * (sel ? 0.5f : 0.4f), y + rh * 0.45f, p);
        }
        p.setColor(0xCCFFFFFF);
        c.drawRect(W * 0.2f, H * 0.82f, W * 0.8f, H * 0.86f, p);
        if (spot) {
            p.setColor(0xFF000000);
            c.drawRect(0, 0, W, H * 0.08f, p);
            c.drawRect(0, H * 0.92f, W, H, p);
            p.setShader(new LinearGradient(0, H * 0.70f, 0, H * 0.92f, 0x00000000, 0x553EA6FF, Shader.TileMode.CLAMP));
            c.drawRect(0, H * 0.70f, W, H * 0.92f, p);
            p.setShader(null);
        }
    }

    void release() {
        beatCancel.set(true);
        media.close();
        run.release();
    }
}
