package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.framework.FrameworkSQLiteDatabase;
import com.metrolist.music.MainActivity;
import com.metrolist.music.db.MusicDatabase;
import com.metrolist.music.db.entities.Song;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.models.MediaMetadataKt;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * NovarioN 1.20 (vc23) core: strings, theme colours (opaque, contrast >= 4.5:1), DB helpers,
 * user playlists (Metrolist's own playlist / playlist_song_map tables), local covers (also stored as a
 * blob inside song.db so the Cadangkan backup carries them), speed dial pins.
 */
public final class Nv120 {
    private Nv120() {}

    static final String TAG = "Nv120";
    static final ExecutorService IO = Executors.newSingleThreadExecutor();

    static {
        // ---- task 1 / 2: playlists
        Nv105T.p("pl120_pick", "Save to playlist", "Simpan ke playlist", "Enregistrer dans une playlist", "Mentés lejátszási listába", "プレイリストに保存", "儲存到播放清單");
        Nv105T.p("pl120_new", "Create new playlist", "Buat playlist baru", "Créer une playlist", "Új lejátszási lista", "新しいプレイリストを作成", "建立新播放清單");
        Nv105T.p("pl120_name", "Playlist name", "Nama playlist", "Nom de la playlist", "Lista neve", "プレイリスト名", "播放清單名稱");
        Nv105T.p("pl120_exist", "Your playlists", "Playlist kamu", "Vos playlists", "Lejátszási listáid", "あなたのプレイリスト", "你的播放清單");
        Nv105T.p("pl120_none", "No playlists yet. Tap + to make one.", "Belum ada playlist. Ketuk + untuk membuat.", "Aucune playlist. Touchez + pour en créer une.",
                "Még nincs lejátszási lista. Koppints a + gombra.", "プレイリストはまだありません。+ で作成", "還沒有播放清單，點 + 建立");
        Nv105T.p("pl120_title", "Your Playlists", "Playlist Kamu", "Vos playlists", "Lejátszási listáid", "あなたのプレイリスト", "你的播放清單");
        Nv105T.p("pl120_title_short", "Playlists", "Playlist", "Playlists", "Listák", "プレイリスト", "播放清單");   // 205
        Nv105T.p("pl120_n", "%1$d items", "%1$d item", "%1$d éléments", "%1$d elem", "%1$d 件", "%1$d 項");
        Nv105T.p("pl120_by", "by %1$s", "oleh %1$s", "par %1$s", "készítette: %1$s", "%1$s 作成", "由 %1$s 建立");
        Nv105T.p("pl120_me", "You", "Kamu", "Vous", "Te", "あなた", "你");
        Nv105T.p("pl120_play", "Play", "Putar", "Lecture", "Lejátszás", "再生", "播放");
        Nv105T.p("pl120_shuffle", "Shuffle", "Acak", "Aléatoire", "Keverés", "シャッフル", "隨機播放");
        Nv105T.p("pl120_edit", "Edit playlist", "Edit playlist", "Modifier la playlist", "Lista szerkesztése", "プレイリストを編集", "編輯播放清單");
        Nv105T.p("pl120_rename", "Rename", "Ganti nama", "Renommer", "Átnevezés", "名前を変更", "重新命名");
        Nv105T.p("pl120_cover", "Change cover from gallery", "Ganti sampul dari galeri", "Changer la couverture (galerie)", "Borító cseréje a galériából", "ギャラリーからカバーを変更", "從相簿更換封面");
        Nv105T.p("pl120_cover_rm", "Remove cover", "Hapus sampul", "Retirer la couverture", "Borító eltávolítása", "カバーを削除", "移除封面");
        Nv105T.p("pl120_del", "Delete playlist", "Hapus playlist", "Supprimer la playlist", "Lista törlése", "プレイリストを削除", "刪除播放清單");
        Nv105T.p("pl120_del_q", "Delete \"%1$s\"? The songs stay in your library.", "Hapus \"%1$s\"? Lagu tetap ada di perpustakaan.", "Supprimer « %1$s » ? Les titres restent dans la bibliothèque.",
                "Törlöd: „%1$s”? A dalok a könyvtárban maradnak.", "「%1$s」を削除しますか？曲はライブラリに残ります。", "刪除「%1$s」？歌曲仍保留在音樂庫。");
        Nv105T.p("pl120_order", "Reorder & remove", "Urutkan & hapus", "Réordonner et retirer", "Sorrend és eltávolítás", "並べ替えと削除", "重新排序與移除");
        Nv105T.p("pl120_done", "Done", "Selesai", "Terminé", "Kész", "完了", "完成");
        Nv105T.p("pl120_rm", "Remove from this playlist", "Hapus dari playlist ini", "Retirer de cette playlist", "Eltávolítás a listából", "このプレイリストから削除", "從此播放清單移除");
        Nv105T.p("pl120_saved", "Saved", "Disimpan", "Enregistré", "Mentve", "保存しました", "已儲存");
        Nv105T.p("pl120_empty", "This playlist is empty. Add songs or podcast episodes from their ⋮ menu.", "Playlist ini kosong. Tambahkan lagu atau episode podcast dari menu ⋮.",
                "Cette playlist est vide. Ajoutez des titres ou épisodes depuis leur menu ⋮.", "Ez a lista üres. Adj hozzá dalokat vagy epizódokat a ⋮ menüből.",
                "このプレイリストは空です。⋮ メニューから曲やエピソードを追加", "此播放清單是空的，可從 ⋮ 選單加入歌曲或節目");
        Nv105T.p("pl120_liked", "Liked", "Disukai", "Titres aimés", "Kedvelt", "高評価", "已按讚");
        Nv105T.p("pl120_ep", "Episode", "Episode", "Épisode", "Epizód", "エピソード", "單集");
        // ---- task 4: list menu
        Nv105T.p("lm120_next", "Play next", "Putar berikutnya", "Lire ensuite", "Következő lejátszása", "次に再生", "接著播放");
        Nv105T.p("lm120_next_s", "Right after the current song", "Tepat setelah lagu yang diputar", "Juste après le titre en cours", "Közvetlenül a mostani dal után", "再生中の曲のすぐ後", "在目前歌曲之後");
        Nv105T.p("lm120_queue", "Add to queue", "Tambahkan ke antrean", "Ajouter à la file", "Hozzáadás a sorhoz", "キューに追加", "加入佇列");
        Nv105T.p("lm120_filter", "Filter", "Filter", "Filtrer", "Szűrés", "フィルター", "篩選");
        Nv105T.p("lm120_filter_s", "Genre, mood or release year", "Genre, suasana atau tahun rilis", "Genre, ambiance ou année", "Műfaj, hangulat vagy év", "ジャンル・ムード・年", "類型、氣氛或年份");
        Nv105T.p("lm120_merge", "Merge playlists", "Gabungkan playlist", "Fusionner des playlists", "Listák egyesítése", "プレイリストを結合", "合併播放清單");
        Nv105T.p("lm120_merge_s", "Into an existing playlist or two into a new one", "Ke playlist yang ada atau dua jadi satu baru", "Dans une playlist existante ou deux en une nouvelle",
                "Meglévő listába, vagy kettőt egy újba", "既存のプレイリストへ、または2つを新規に", "併入現有清單，或兩個合成新清單");
        Nv105T.p("lm120_share", "Share link / QR code", "Bagikan tautan / kode QR", "Partager lien / code QR", "Link / QR-kód megosztása", "リンク / QR コードを共有", "分享連結 / QR 碼");
        Nv105T.p("lm120_share_s", "Friends open it directly in NovarioN", "Teman langsung membukanya di NovarioN", "Vos amis l'ouvrent directement dans NovarioN",
                "A barátaid közvetlenül a NovarioN-ban nyitják meg", "友だちは NovarioN で直接開けます", "朋友可直接在 NovarioN 開啟");
        Nv105T.p("lm120_pin", "Pin to top of Beranda", "Sematkan di atas Beranda", "Épingler en haut de l'accueil", "Rögzítés a Kezdőlap tetejére", "ホームの上部に固定", "釘選到首頁頂端");
        Nv105T.p("lm120_pin_s", "Also adds a shortcut to your phone's home screen", "Juga menambah pintasan di layar utama HP", "Ajoute aussi un raccourci sur l'écran d'accueil",
                "Parancsikont is tesz a telefon kezdőképernyőjére", "スマホのホーム画面にもショートカットを追加", "同時在手機主畫面加入捷徑");
        Nv105T.p("lm120_unpin", "Unpin from Beranda", "Lepas sematan dari Beranda", "Désépingler de l'accueil", "Rögzítés feloldása", "ホームから固定解除", "從首頁取消釘選");
        Nv105T.p("lm120_pinned", "Pinned to Beranda", "Disematkan di Beranda", "Épinglé à l'accueil", "Rögzítve a Kezdőlapon", "ホームに固定しました", "已釘選到首頁");
        Nv105T.p("lm120_poster", "Make poster", "Buat poster", "Créer une affiche", "Poszter készítése", "ポスターを作成", "製作海報");
        Nv105T.p("lm120_poster_s", "Your photo with up to 5 songs", "Fotomu dengan maksimal 5 lagu", "Votre photo avec jusqu'à 5 titres", "A fotód legfeljebb 5 dallal", "写真と最大5曲", "你的照片加上最多 5 首歌");
        Nv105T.p("lm120_dl", "Download", "Unduh", "Télécharger", "Letöltés", "ダウンロード", "下載");
        Nv105T.p("lm120_dl_s", "Download all songs for offline playback", "Unduh semua lagu untuk diputar offline", "Tout télécharger pour l'écoute hors ligne",
                "Minden dal letöltése offline lejátszáshoz", "すべての曲をオフライン用にダウンロード", "下載所有歌曲以離線播放");
        Nv105T.p("lm120_wait", "Loading the list…", "Memuat daftar…", "Chargement de la liste…", "Lista betöltése…", "リストを読み込み中…", "正在載入清單…");
        Nv105T.p("lm120_empty", "No songs in this list", "Tidak ada lagu di daftar ini", "Aucun titre dans cette liste", "Nincs dal ebben a listában", "このリストに曲がありません", "此清單沒有歌曲");
        Nv105T.p("lm120_added_q", "%1$d songs added to the queue", "%1$d lagu ditambahkan ke antrean", "%1$d titres ajoutés à la file", "%1$d dal a sorhoz adva", "%1$d 曲をキューに追加", "已將 %1$d 首歌加入佇列");
        Nv105T.p("lm120_added_n", "%1$d songs play next", "%1$d lagu diputar berikutnya", "%1$d titres lus ensuite", "%1$d dal következik", "%1$d 曲を次に再生", "接著播放 %1$d 首歌");
        Nv105T.p("lm120_genre", "Genre", "Genre", "Genre", "Műfaj", "ジャンル", "類型");
        Nv105T.p("lm120_mood", "Mood", "Suasana", "Ambiance", "Hangulat", "ムード", "氣氛");
        Nv105T.p("lm120_year", "Release year", "Tahun rilis", "Année de sortie", "Megjelenés éve", "リリース年", "發行年份");
        Nv105T.p("lm120_from", "From", "Dari", "De", "Ettől", "から", "從");
        Nv105T.p("lm120_to", "To", "Sampai", "À", "Eddig", "まで", "到");
        Nv105T.p("lm120_all", "All", "Semua", "Tous", "Mind", "すべて", "全部");
        Nv105T.p("lm120_apply", "Show", "Tampilkan", "Afficher", "Mutasd", "表示", "顯示");
        Nv105T.p("lm120_reading", "Reading genres from Deezer… %1$d/%2$d", "Membaca genre dari Deezer… %1$d/%2$d", "Lecture des genres sur Deezer… %1$d/%2$d",
                "Műfajok olvasása a Deezerről… %1$d/%2$d", "Deezer からジャンルを取得中… %1$d/%2$d", "正在從 Deezer 讀取類型… %1$d/%2$d");
        Nv105T.p("lm120_filtered", "%1$d of %2$d songs", "%1$d dari %2$d lagu", "%1$d titres sur %2$d", "%1$d / %2$d dal", "%2$d 曲中 %1$d 曲", "%2$d 首中的 %1$d 首");
        Nv105T.p("lm120_mood_note", "Mood is estimated from the genre (Deezer).", "Suasana diperkirakan dari genre (Deezer).", "L'ambiance est estimée d'après le genre (Deezer).",
                "A hangulat a műfajból becsült (Deezer).", "ムードはジャンル（Deezer）から推定", "氣氛依類型（Deezer）推估");
        Nv105T.p("lm120_unknown", "Unknown", "Tidak diketahui", "Inconnu", "Ismeretlen", "不明", "未知");
        Nv105T.p("lm120_m_into", "Add this list into…", "Tambahkan daftar ini ke…", "Ajouter cette liste à…", "Lista hozzáadása ehhez…", "このリストを追加…", "將此清單加入…");
        Nv105T.p("lm120_m_two", "Merge two playlists into a new one", "Gabungkan dua playlist jadi satu baru", "Fusionner deux playlists en une nouvelle",
                "Két lista egyesítése egy újba", "2つのプレイリストを新規に結合", "將兩個播放清單合併成新清單");
        Nv105T.p("lm120_m_pick2", "Pick two playlists", "Pilih dua playlist", "Choisissez deux playlists", "Válassz két listát", "プレイリストを2つ選択", "選擇兩個播放清單");
        Nv105T.p("lm120_m_done", "%1$d songs added to \"%2$s\" (duplicates skipped)", "%1$d lagu ditambahkan ke \"%2$s\" (duplikat dilewati)",
                "%1$d titres ajoutés à « %2$s » (doublons ignorés)", "%1$d dal hozzáadva: „%2$s” (ismétlések kihagyva)", "「%2$s」に %1$d 曲を追加（重複は除外）", "已加入 %1$d 首到「%2$s」（略過重複）");
        Nv105T.p("lm120_link", "Link copied. Anyone with NovarioN opens this list directly.", "Tautan disalin. Siapa pun dengan NovarioN langsung membuka daftar ini.",
                "Lien copié. Avec NovarioN, la liste s'ouvre directement.", "Link kimásolva. NovarioN-nal közvetlenül megnyílik.", "リンクをコピーしました。NovarioN で直接開けます。", "已複製連結，有 NovarioN 即可直接開啟");
        Nv105T.p("lm120_copy", "Copy link", "Salin tautan", "Copier le lien", "Link másolása", "リンクをコピー", "複製連結");
        Nv105T.p("lm120_send", "Share…", "Bagikan…", "Partager…", "Megosztás…", "共有…", "分享…");
        Nv105T.p("lm120_scan", "Scan with the phone camera", "Pindai dengan kamera HP", "Scannez avec l'appareil photo", "Olvasd be a telefon kamerájával", "スマホのカメラで読み取る", "用手機相機掃描");
        Nv105T.p("lm120_open", "Shared list", "Daftar yang dibagikan", "Liste partagée", "Megosztott lista", "共有リスト", "分享的清單");
        Nv105T.p("lm120_open_s", "%1$d songs from a friend", "%1$d lagu dari teman", "%1$d titres d'un ami", "%1$d dal egy baráttól", "友だちからの %1$d 曲", "來自朋友的 %1$d 首歌");
        Nv105T.p("lm120_save", "Save as playlist", "Simpan sebagai playlist", "Enregistrer comme playlist", "Mentés listaként", "プレイリストとして保存", "儲存為播放清單");
        Nv105T.p("lm120_bad", "This link can't be opened", "Tautan ini tidak bisa dibuka", "Ce lien ne peut pas être ouvert", "Ez a link nem nyitható meg", "このリンクは開けません", "無法開啟此連結");
        Nv105T.p("lm120_pinned_t", "Pinned", "Disematkan", "Épinglés", "Rögzítve", "固定済み", "已釘選");
        // ---- task 5: song menu
        Nv105T.p("sm120_play", "Play", "Putar", "Lecture", "Lejátszás", "再生", "播放");
        Nv105T.p("sm120_share", "Share", "Bagikan", "Partager", "Megosztás", "共有", "分享");
        Nv105T.p("sm120_radio", "Start radio", "Mulai radio", "Lancer la radio", "Rádió indítása", "ラジオを開始", "開始電台");
        Nv105T.p("sm120_pin", "Pin to speed dial", "Sematkan ke speed dial", "Épingler au speed dial", "Rögzítés a gyorstárcsázóra", "スピードダイヤルに固定", "釘選到快速撥號");
        Nv105T.p("sm120_unpin", "Unpin from speed dial", "Lepas dari speed dial", "Retirer du speed dial", "Eltávolítás a gyorstárcsázóról", "スピードダイヤルから固定解除", "從快速撥號取消釘選");
        Nv105T.p("sm120_artist", "View artist", "Lihat artis", "Voir l'artiste", "Előadó megtekintése", "アーティストを表示", "查看藝人");
        Nv105T.p("sm120_inlib", "View in library", "Lihat di perpustakaan", "Voir dans la bibliothèque", "Megtekintés a könyvtárban", "ライブラリで表示", "在音樂庫中查看");
        Nv105T.p("sm120_details", "Details", "Detail", "Détails", "Részletek", "詳細", "詳細資料");
        Nv105T.p("sm120_adv", "Advanced", "Lanjutan", "Avancé", "Speciális", "詳細設定", "進階");
        Nv105T.p("sm120_edit", "Edit title", "Edit judul", "Modifier le titre", "Cím szerkesztése", "タイトルを編集", "編輯標題");
        Nv105T.p("sm120_refetch", "Refetch info", "Ambil ulang info", "Récupérer les infos", "Adatok újratöltése", "情報を再取得", "重新取得資訊");
        Nv105T.p("sm120_refetched", "Info updated", "Info diperbarui", "Infos mises à jour", "Adatok frissítve", "情報を更新しました", "已更新資訊");
        Nv105T.p("sm120_like", "Like", "Suka", "J'aime", "Tetszik", "高く評価", "喜歡");
        Nv105T.p("sm120_unlike", "Remove like", "Batal suka", "Retirer le j'aime", "Tetszés visszavonása", "高評価を取り消す", "取消喜歡");
        Nv105T.p("sm120_hist_rm", "Remove from history", "Hapus dari riwayat", "Retirer de l'historique", "Eltávolítás az előzményekből", "履歴から削除", "從記錄中移除");
        Nv105T.p("sm120_save", "Save to device", "Simpan ke perangkat", "Enregistrer sur l'appareil", "Mentés az eszközre", "端末に保存", "儲存到裝置");
        Nv105T.p("sm120_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("sm120_d_title", "Title", "Judul", "Titre", "Cím", "タイトル", "標題");
        Nv105T.p("sm120_d_artist", "Artist", "Artis", "Artiste", "Előadó", "アーティスト", "藝人");
        Nv105T.p("sm120_d_album", "Album", "Album", "Album", "Album", "アルバム", "專輯");
        Nv105T.p("sm120_d_len", "Duration", "Durasi", "Durée", "Hossz", "長さ", "長度");
        Nv105T.p("sm120_d_id", "Video ID", "ID video", "ID vidéo", "Videóazonosító", "動画 ID", "影片 ID");
        Nv105T.p("sm120_d_plays", "Listening time", "Waktu didengar", "Temps d'écoute", "Hallgatási idő", "再生時間", "收聽時間");
        Nv105T.p("sm120_d_year", "Year", "Tahun", "Année", "Év", "年", "年份");
        Nv105T.p("sm120_no_artist", "No artist page for this song", "Tidak ada halaman artis untuk lagu ini", "Pas de page artiste pour ce titre", "Ehhez a dalhoz nincs előadói oldal", "この曲のアーティストページはありません", "此歌曲沒有藝人頁面");
        // ---- task 3
        Nv105T.p("qr120_scan", "Scan to support NovarioN", "Pindai untuk mendukung NovarioN", "Scannez pour soutenir NovarioN", "Olvasd be a NovarioN támogatásához", "スキャンして NovarioN を応援", "掃描以支持 NovarioN");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }
    static int dp(Context c, float v) {
        // r21: own-code views follow Kepadatan tampilan like Compose does (default Nyaman = unchanged)
        float f = 1f;
        try { f = Nv174UiPure.densityFactor(Nv174Ui.densityMode()); } catch (Throwable ignored) {}
        return Math.round(v * f * c.getResources().getDisplayMetrics().density);
    }

    // =================================================================== colour / contrast
    static double rl(int c) {
        double[] v = {((c >> 16) & 255) / 255.0, ((c >> 8) & 255) / 255.0, (c & 255) / 255.0};
        for (int i = 0; i < 3; i++) v[i] = v[i] <= 0.03928 ? v[i] / 12.92 : Math.pow((v[i] + 0.055) / 1.055, 2.4);
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }
    static double contrast(int a, int b) {
        double x = rl(a | 0xFF000000), y = rl(b | 0xFF000000);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }
    static int mix(int a, int b, float f) {
        int r = Math.round(((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = Math.round(((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = Math.round((a & 255) * (1 - f) + (b & 255) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
    static int alpha(int c, int a) { return (c & 0xFFFFFF) | ((a & 255) << 24); }
    /** Text colour for a surface: white or near-black, whichever contrasts more (always >= 4.5:1). */
    static int on(int s) { return contrast(0xFFFFFFFF, s) >= contrast(0xFF121318, s) ? 0xFFFFFFFF : 0xFF121318; }
    /** Secondary text: softened toward the surface but kept >= 4.5:1. */
    static int on2(int s) {
        int fg = on(s);
        for (float f = 0.38f; f > 0.01f; f -= 0.04f) { int c = mix(fg, s, f); if (contrast(c, s) >= 4.6) return c; }
        return fg;
    }
    /** An accent usable as text/icon on s (>= 3:1 for icons, falls back toward fg). */
    static int accOn(int acc, int s) {
        int fg = on(s), c = acc | 0xFF000000;
        for (float f = 0f; f <= 1f; f += 0.1f) { int m = mix(c, fg, f); if (contrast(m, s) >= 4.5) return m; }
        return fg;
    }

    /** Current theme as opaque colours. */
    static final class Th {
        int bg, card, card2, fg, fg2, acc, accFg, onAcc, line; boolean dark;
    }

    static Th th(Context c) {
        Th t = new Th();
        int mode = 2;
        try { mode = Nv160Set.effMode(); if (mode < 0) mode = Nv105Theme.mode(); } catch (Throwable ignored) {}   // r9-set: effective theme
        int base;
        try { base = mode == Nv105Theme.M_HEX ? Nv105Theme.hex() : Nv105Theme.MODE_BG[mode]; } catch (Throwable e) { base = 0xFFF6EADE; }
        if (mode == Nv105Theme.M_GALLERY) base = 0xFF101018;
        int page = base;
        try { int p = Nv111.pageArgb(base); if ((p >>> 24) >= 0xF0) page = p | 0xFF000000; } catch (Throwable ignored) {}
        t.bg = page | 0xFF000000;
        t.dark = rl(t.bg) < 0.18;
        int shade = t.dark ? 0xFFFFFFFF : 0xFF000000;
        t.card = mix(t.bg, shade, t.dark ? 0.08f : 0.06f);
        t.card2 = mix(t.bg, shade, t.dark ? 0.14f : 0.11f);
        t.fg = on(t.card);
        t.fg2 = on2(t.card);
        int acc;
        try { acc = Nv110W.accent(); } catch (Throwable e) { acc = 0xFF8A5CFF; }
        try { if (Nv160Set.effPal() == Nv105Theme.P_DYN) acc = Nv105Theme.DEFAULT_THEME_COLOR; } catch (Throwable ignored) {}   // r9-set
        t.acc = acc | 0xFF000000;
        t.accFg = accOn(t.acc, t.card);
        // filled accent buttons: make sure their label contrasts
        t.onAcc = on(t.acc);
        t.line = t.dark ? 0x26FFFFFF : 0x1F000000;
        // r21: Teks lebih jelas (opt-in): secondary text nearer full contrast, dividers stronger
        try {
            if (Nv174Ui.contrastOn()) {
                t.fg2 = mix(t.fg, t.card, 0.14f);
                if (contrast(t.fg2, t.card) < 4.6) t.fg2 = t.fg;
                t.line = t.dark ? 0x4DFFFFFF : 0x40000000;
            }
        } catch (Throwable ignored) {}
        return t;
    }

    static GradientDrawable box(int fill, float rPx, int stroke, int strokePx) {
        GradientDrawable g = new GradientDrawable();
        // r21: Sudut kartu (Tajam/Lembut/Bulat) scales own card/sheet radii; default Lembut = unchanged
        try { rPx = Nv174UiPure.scaledRadius(rPx, Nv174Ui.radiusMode()); } catch (Throwable ignored) {}
        // 224 Jumlah kaca Tinggi = gelembung kaca jelas di banyak tempat:
        // permukaan cembung gradien terang-atas ke bening ke gelap-bawah,
        // tepi terang tebal. Normal persis, Rendah polos, tidak diubah.
        boolean bubble = false;
        try { bubble = Nv174Ui.glassAmtMode() == 0; } catch (Throwable ignored) {}
        if (bubble) {
            int rgb = fill & 0x00FFFFFF;
            int a = (fill >>> 24);
            if (a == 0) a = 0x66;
            g.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
            // 225: gelembung lebih jelas seperti foto contoh Nova
            g.setColors(new int[]{
                    0x99FFFFFF,
                    (Math.min(a, 0x66) << 24) | rgb,
                    (Math.min(a, 0x4D) << 24) | rgb,
                    0x33000000 | rgb});
            g.setCornerRadius(rPx);
            g.setStroke(Math.max(4, strokePx + 3), 0xCCFFFFFF);
            return g;
        }
        g.setColor(fill); g.setCornerRadius(rPx);
        if (stroke != 0) g.setStroke(Math.max(1, strokePx), stroke);
        return g;
    }

    static TextView tv(Context c, String s, float sp, int col, boolean bold) {
        TextView v = new TextView(c);
        v.setText(s); v.setTextSize(sp); v.setTextColor(col);
        if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        return v;
    }
    static TextView one(Context c, String s, float sp, int col, boolean bold) {
        TextView v = tv(c, s, sp, col, bold);
        v.setSingleLine(true); v.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return v;
    }

    static int statusBar(Context c) {
        try {
            int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
            return id > 0 ? c.getResources().getDimensionPixelSize(id) : dp(c, 24);
        } catch (Throwable t) { return dp(c, 24); }
    }

    static String dur(long sec) {
        if (sec <= 0) return "";
        long h = sec / 3600, m = (sec % 3600) / 60, s = sec % 60;
        return h > 0 ? String.format(java.util.Locale.ROOT, "%d:%02d:%02d", h, m, s) : String.format(java.util.Locale.ROOT, "%d:%02d", m, s);
    }

    // =================================================================== DB
    static Activity act() { try { return NvCtx.activity(); } catch (Throwable t) { return null; } }
    static Context ctx() { try { return NvCtx.ctx(); } catch (Throwable t) { return act(); } }

    static MusicDatabase db() {
        Activity a = act();
        try { if (a instanceof MainActivity) return ((MainActivity) a).database; } catch (Throwable ignored) {}
        return null;
    }

    static SQLiteDatabase ro(Context c) {
        File f = c.getDatabasePath("song.db");
        return SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
    }

    /** Rows as String[] (null-safe). Off the main thread. */
    static List<String[]> q(String sql, String... args) {
        List<String[]> out = new ArrayList<String[]>();
        Context c = ctx();
        if (c == null) return out;
        SQLiteDatabase d = null; Cursor k = null;
        try {
            d = ro(c);
            k = d.rawQuery(sql, args);
            int n = k.getColumnCount();
            while (k.moveToNext()) {
                String[] r = new String[n];
                for (int i = 0; i < n; i++) r[i] = k.isNull(i) ? null : k.getString(i);
                out.add(r);
            }
        } catch (Throwable t) { Log.w(TAG, "q " + sql, t); }
        finally { try { if (k != null) k.close(); } catch (Throwable ignored) {} try { if (d != null) d.close(); } catch (Throwable ignored) {} }
        return out;
    }

    static byte[] blob(String sql, String... args) {
        Context c = ctx();
        if (c == null) return null;
        SQLiteDatabase d = null; Cursor k = null;
        try {
            d = ro(c);
            k = d.rawQuery(sql, args);
            return k.moveToFirst() && !k.isNull(0) ? k.getBlob(0) : null;
        } catch (Throwable t) { return null; }
        finally { try { if (k != null) k.close(); } catch (Throwable ignored) {} try { if (d != null) d.close(); } catch (Throwable ignored) {} }
    }

    /**
     * Write through Room's own connection so Metrolist's screens refresh (invalidation tracker);
     * falls back to a separate connection (screens then refresh on the next query). Off the main thread.
     */
    static boolean w(String[] sqls, Object[][] args) {
        MusicDatabase db = db();
        if (db != null) {
            try {
                RoomDatabase rd = db.delegate;
                rd.beginTransaction();
                try {
                    FrameworkSQLiteDatabase fw = rd.getOpenHelper().getWritableDatabase();
                    for (int i = 0; i < sqls.length; i++) fw.delegate.execSQL(sqls[i], args == null || args[i] == null ? new Object[0] : args[i]);
                    fw.delegate.setTransactionSuccessful();
                } finally { rd.internalEndTransaction(); }
                return true;
            } catch (Throwable t) { Log.w(TAG, "room write, fallback", t); }
        }
        Context c = ctx();
        if (c == null) return false;
        SQLiteDatabase d = null;
        try {
            d = SQLiteDatabase.openDatabase(c.getDatabasePath("song.db").getPath(), null, SQLiteDatabase.OPEN_READWRITE);
            d.beginTransaction();
            try {
                for (int i = 0; i < sqls.length; i++) d.execSQL(sqls[i], args == null || args[i] == null ? new Object[0] : args[i]);
                d.setTransactionSuccessful();
            } finally { d.endTransaction(); }
            return true;
        } catch (Throwable t) { Log.w(TAG, "write", t); return false; }
        finally { try { if (d != null) d.close(); } catch (Throwable ignored) {} }
    }
    static boolean w1(String sql, Object... a) { return w(new String[]{sql}, new Object[][]{a}); }

    // =================================================================== playlists
    static final class Pl { String id, name, thumb, cover; int count; boolean editable; long upd; }

    static final String PL_SQL = "SELECT p.id, p.name, p.thumbnailUrl, "
            + "(SELECT COUNT(*) FROM playlist_song_map m WHERE m.playlistId = p.id), "
            + "(SELECT s.thumbnailUrl FROM playlist_song_map m JOIN song s ON s.id = m.songId WHERE m.playlistId = p.id ORDER BY m.position LIMIT 1), "
            + "p.isEditable, MAX(IFNULL(p.lastUpdateTime, 0), IFNULL(p.createdAt, 0)) "
            + "FROM playlist p WHERE p.id NOT LIKE 'LP\\_%' ESCAPE '\\' ";

    /** User playlists (editable, not the auto "Terpopuler" ones), newest first. */
    static List<Pl> playlists(boolean editableOnly) {
        List<Pl> out = new ArrayList<Pl>();
        for (String[] r : q(PL_SQL + (editableOnly ? "AND p.isEditable = 1 " : "") + "ORDER BY 7 DESC")) {
            Pl p = new Pl();
            p.id = r[0]; p.name = r[1] == null ? "" : r[1];
            p.cover = coverFile(p.id);
            p.thumb = p.cover != null ? p.cover : (r[2] != null ? r[2] : r[4]);
            try { p.count = Integer.parseInt(r[3]); } catch (Throwable ignored) {}
            p.editable = "1".equals(r[5]);
            try { p.upd = Long.parseLong(r[6]); } catch (Throwable ignored) {}
            out.add(p);
        }
        return out;
    }

    static Pl playlist(String id) {
        List<String[]> r = q(PL_SQL + "AND p.id = ?", id);
        if (r.isEmpty()) return null;
        String[] x = r.get(0);
        Pl p = new Pl();
        p.id = x[0]; p.name = x[1] == null ? "" : x[1];
        p.cover = coverFile(p.id);
        p.thumb = p.cover != null ? p.cover : (x[2] != null ? x[2] : x[4]);
        try { p.count = Integer.parseInt(x[3]); } catch (Throwable ignored) {}
        p.editable = "1".equals(x[5]);
        return p;
    }

    static boolean isUserPlaylist(String id) {
        if (id == null || id.startsWith("LP_")) return false;
        List<String[]> r = q("SELECT isEditable FROM playlist WHERE id = ?", id);
        return !r.isEmpty() && "1".equals(r.get(0)[0]);
    }

    /** Row of a list: song or podcast episode. */
    static final class Row { String id, title, artist, thumb, albumId, artistId; int dur; boolean ep; long mapId; int pos; }

    static final String ROW_COLS = "s.id, s.title, (SELECT GROUP_CONCAT(a.name, ', ') FROM song_artist_map sam JOIN artist a ON a.id = sam.artistId WHERE sam.songId = s.id), "
            + "s.thumbnailUrl, s.duration, s.isEpisode, s.albumId, (SELECT sam.artistId FROM song_artist_map sam WHERE sam.songId = s.id ORDER BY sam.position LIMIT 1)";

    static Row row(String[] r, int off) {
        Row x = new Row();
        x.id = r[off]; x.title = r[off + 1] == null ? r[off] : r[off + 1]; x.artist = r[off + 2] == null ? "" : r[off + 2];
        x.thumb = r[off + 3];
        try { x.dur = Integer.parseInt(r[off + 4]); } catch (Throwable ignored) {}
        x.ep = "1".equals(r[off + 5]);
        x.albumId = r[off + 6]; x.artistId = r[off + 7];
        return x;
    }

    static List<Row> playlistRows(String plId) {
        List<Row> out = new ArrayList<Row>();
        for (String[] r : q("SELECT m.id, m.position, " + ROW_COLS + " FROM playlist_song_map m JOIN song s ON s.id = m.songId WHERE m.playlistId = ? ORDER BY m.position", plId)) {
            Row x = row(r, 2);
            try { x.mapId = Long.parseLong(r[0]); x.pos = Integer.parseInt(r[1]); } catch (Throwable ignored) {}
            out.add(x);
        }
        return out;
    }

    /** 1.20 vc24: Unduhan page — same rule as the Perpustakaan tile count (Nv110Lib). Newest download first. */
    static List<Row> downloadedRows() {
        List<Row> out = new ArrayList<Row>();
        try { Nv153FixDl.healOnce(); } catch (Throwable ignored) {}   // 1.23 r2 task 17 (fix): once per process
        for (String[] r : q("SELECT " + ROW_COLS + " FROM song s WHERE " + Nv153FixDlPure.DL_WHERE_S + " ORDER BY s.dateDownload DESC"   /* 1.23 r2 task 17 (fix): real downloads only */)) out.add(row(r, 0));
        return out;
    }

    static List<Row> likedRows() {
        List<Row> out = new ArrayList<Row>();
        for (String[] r : q("SELECT " + ROW_COLS + " FROM song s WHERE s.liked = 1 ORDER BY s.likedDate DESC")) out.add(row(r, 0));
        return out;
    }

    static List<Row> albumRows(String albumId) {
        List<Row> out = new ArrayList<Row>();
        for (String[] r : q("SELECT " + ROW_COLS + " FROM song s WHERE s.albumId = ? ORDER BY s.rowid", albumId)) out.add(row(r, 0));
        return out;
    }

    /** New playlist through Metrolist's own entity (id generated by the entity). Off the main thread. Returns id. */
    static String create(String name) {
        MusicDatabase db = db();
        if (db == null) return null;
        try {
            com.metrolist.music.db.entities.PlaylistEntity pl = new com.metrolist.music.db.entities.PlaylistEntity(null, name, null, null, null, false, null, null, null, null, null, null, 0xFFD);
            db.insert(pl);
            return pl.id;
        } catch (Throwable t) { Log.w(TAG, "create", t); return null; }
    }

    /** Appends songs (skips the ones already in the playlist). Off the main thread. Returns how many were added. */
    static int addAll(String plId, List<MediaMetadata> mds) {
        MusicDatabase db = db();
        if (db == null || plId == null) return 0;
        java.util.HashSet<String> have = new java.util.HashSet<String>();
        int pos = 0;
        for (String[] r : q("SELECT songId, position FROM playlist_song_map WHERE playlistId = ?", plId)) {
            have.add(r[0]);
            try { pos = Math.max(pos, Integer.parseInt(r[1]) + 1); } catch (Throwable ignored) {}
        }
        int n = 0;
        for (MediaMetadata md : mds) {
            if (md == null || !have.add(md.id)) continue;
            try { if (db.getSongByIdBlocking(md.id) == null) db.insert(md, Nv119Menu.SAME); } catch (Throwable t) { Log.w(TAG, "song insert", t); }
            try { db.insert(new com.metrolist.music.db.entities.PlaylistSongMap(0, plId, md.id, pos++, null)); n++; } catch (Throwable t) { Log.w(TAG, "map insert", t); }
        }
        touch(plId);
        return n;
    }

    static void touch(String plId) { w1("UPDATE playlist SET lastUpdateTime = ? WHERE id = ?", nowIso(), plId); }

    static String nowIso() {
        try { return java.time.LocalDateTime.now().toString(); } catch (Throwable t) { return null; }
    }

    static boolean rename(String plId, String name) { boolean ok = w1("UPDATE playlist SET name = ? WHERE id = ?", name, plId); touch(plId); return ok; }

    static boolean deletePl(String plId) {
        File f = coverPath(plId);
        try { if (f != null) f.delete(); } catch (Throwable ignored) {}
        ensureCoverTable();
        return w(new String[]{"DELETE FROM playlist_song_map WHERE playlistId = ?", "DELETE FROM playlist WHERE id = ?", "DELETE FROM nv_cover WHERE id = ?"},
                new Object[][]{{plId}, {plId}, {plId}});
    }

    static boolean removeMap(long mapId, String plId) {
        boolean ok = w1("DELETE FROM playlist_song_map WHERE id = ?", mapId);
        renumber(plId);
        return ok;
    }

    /** Positions 0..n-1 in the given order of map ids. */
    static boolean reorder(String plId, List<Long> mapIds) {
        String[] s = new String[mapIds.size()];
        Object[][] a = new Object[mapIds.size()][];
        for (int i = 0; i < mapIds.size(); i++) { s[i] = "UPDATE playlist_song_map SET position = ? WHERE id = ?"; a[i] = new Object[]{i, mapIds.get(i)}; }
        boolean ok = s.length == 0 || w(s, a);
        touch(plId);
        return ok;
    }

    static void renumber(String plId) {
        List<Long> ids = new ArrayList<Long>();
        for (String[] r : q("SELECT id FROM playlist_song_map WHERE playlistId = ? ORDER BY position", plId)) try { ids.add(Long.parseLong(r[0])); } catch (Throwable ignored) {}
        reorder(plId, ids);
    }

    // =================================================================== covers (gallery photo, compressed, inside song.db + a file for coil)
    static volatile boolean coverTable;
    static void ensureCoverTable() {
        if (coverTable) return;
        coverTable = w1("CREATE TABLE IF NOT EXISTS nv_cover (id TEXT NOT NULL PRIMARY KEY, data BLOB)");
    }

    static File coverPath(String plId) {
        Context c = ctx();
        if (c == null || plId == null) return null;
        File d = new File(c.getFilesDir(), "nv120_covers");
        return new File(d, plId.replaceAll("[^A-Za-z0-9_-]", "_") + ".jpg");
    }

    /** file:// URL of the cover; re-creates the file from song.db after a restore. Off the main thread. */
    static String coverFile(String plId) {
        File f = coverPath(plId);
        if (f == null) return null;
        if (f.exists() && f.length() > 0) return "file://" + f.getPath() + "?v=" + f.lastModified();
        byte[] b = blob("SELECT data FROM nv_cover WHERE id = ?", plId);
        if (b == null || b.length == 0) return null;
        try {
            f.getParentFile().mkdirs();
            FileOutputStream o = new FileOutputStream(f);
            try { o.write(b); } finally { o.close(); }
            return "file://" + f.getPath() + "?v=" + f.lastModified();
        } catch (Throwable t) { return null; }
    }

    /** Square crop, 512 px, JPEG 82 (~40 KB). Stored in song.db (so Cadangkan carries it) + file; thumbnailUrl -> file. */
    static boolean setCover(Context c, String plId, android.net.Uri uri) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            java.io.InputStream in = c.getContentResolver().openInputStream(uri);
            try { BitmapFactory.decodeStream(in, null, o); } finally { in.close(); }
            int s = 1;
            while (Math.min(o.outWidth, o.outHeight) / (s * 2) >= 512) s *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = s;
            in = c.getContentResolver().openInputStream(uri);
            Bitmap b;
            try { b = BitmapFactory.decodeStream(in, null, o2); } finally { in.close(); }
            if (b == null) return false;
            int side = Math.min(b.getWidth(), b.getHeight());
            Bitmap sq = Bitmap.createBitmap(b, (b.getWidth() - side) / 2, (b.getHeight() - side) / 2, side, side);
            Bitmap out = Bitmap.createScaledBitmap(sq, 512, 512, true);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            out.compress(Bitmap.CompressFormat.JPEG, 82, bo);
            byte[] data = bo.toByteArray();
            File f = coverPath(plId);
            f.getParentFile().mkdirs();
            FileOutputStream fo = new FileOutputStream(f);
            try { fo.write(data); } finally { fo.close(); }
            ensureCoverTable();
            return w(new String[]{"INSERT OR REPLACE INTO nv_cover (id, data) VALUES (?, ?)", "UPDATE playlist SET thumbnailUrl = ? WHERE id = ?"},
                    new Object[][]{{plId, data}, {"file://" + f.getPath(), plId}});
        } catch (Throwable t) { Log.w(TAG, "cover", t); return false; }
    }

    static boolean removeCover(String plId) {
        File f = coverPath(plId);
        try { if (f != null) f.delete(); } catch (Throwable ignored) {}
        ensureCoverTable();
        return w(new String[]{"DELETE FROM nv_cover WHERE id = ?", "UPDATE playlist SET thumbnailUrl = NULL WHERE id = ?"}, new Object[][]{{plId}, {plId}});
    }

    // =================================================================== MediaMetadata
    /** Off the main thread. */
    static MediaMetadata md(String id) {
        MusicDatabase db = db();
        try {
            if (db != null) { Song s = db.getSongByIdBlocking(id); if (s != null) return MediaMetadataKt.toMediaMetadata(s); }
        } catch (Throwable t) { Log.w(TAG, "md " + id, t); }
        return null;
    }

    static MediaMetadata md(Row r) {
        MediaMetadata m = md(r.id);
        if (m != null) return m;
        List<MediaMetadata.Artist> ar = new ArrayList<MediaMetadata.Artist>();
        if (r.artist != null && r.artist.length() > 0) ar.add(new MediaMetadata.Artist(r.artistId, r.artist));
        return new MediaMetadata(r.id, r.title, ar, r.dur > 0 ? r.dur : -1, r.thumb, null, (String) null, (String) null, false, (String) null, (String) null, (String) null, r.ep, (String) null);
    }

    static MediaMetadata md(NvYtm.Item it) {
        List<MediaMetadata.Artist> ar = new ArrayList<MediaMetadata.Artist>();
        if (it.artistName != null) ar.add(new MediaMetadata.Artist(it.artistId, it.artistName));
        MediaMetadata.Album al = it.albumId == null ? null : new MediaMetadata.Album(it.albumId, it.albumName == null ? "" : it.albumName);
        return new MediaMetadata(it.id, it.title == null ? it.id : it.title, ar, it.duration > 0 ? it.duration : -1, it.thumb, al,
                (String) null, (String) null, false, (String) null, (String) null, (String) null, false, (String) null);
    }

    static List<MediaMetadata> mds(List<Row> rows) {
        List<MediaMetadata> out = new ArrayList<MediaMetadata>();
        for (Row r : rows) { MediaMetadata m = md(r); if (m != null) out.add(m); }
        return out;
    }

    // =================================================================== playback
    static com.metrolist.music.playback.PlayerConnection pc() {
        Activity a = act();
        try { if (a instanceof MainActivity) return ((MainActivity) a).playerConnection; } catch (Throwable ignored) {}
        return null;
    }

    static List<androidx.media3.common.MediaItem> items(List<MediaMetadata> l) {
        List<androidx.media3.common.MediaItem> out = new ArrayList<androidx.media3.common.MediaItem>();
        for (MediaMetadata m : l) try { out.add(com.metrolist.music.extensions.MediaItemExtKt.toMediaItem(m)); } catch (Throwable ignored) {}
        return out;
    }

    /** Main thread. */
    static void playAll(String title, List<MediaMetadata> l, int start, boolean shuffle) {
        com.metrolist.music.playback.PlayerConnection p = pc();
        if (p == null || l.isEmpty()) return;
        try {
            List<MediaMetadata> list = l;
            if (shuffle) { list = new ArrayList<MediaMetadata>(l); java.util.Collections.shuffle(list); start = 0; }
            p.playQueueSafely(new com.metrolist.music.playback.queues.ListQueue(title, items(list), Math.max(0, start), 0L, Boolean.FALSE));
        } catch (Throwable t) { Log.w(TAG, "play", t); }
    }

    /**
     * vc25 bug 5: Berurut ↓↓ / ↑↑ keep the song that is playing now and continue in the chosen order from its position
     * (the rest of the list after it, then the songs before it), instead of restarting the list from the top.
     * Nothing playing, or the playing song is not in this list -> play the list in that order from the top (as before).
     */
    static void playOrderedFromCurrent(String title, List<MediaMetadata> l) {
        com.metrolist.music.playback.PlayerConnection p = pc();
        if (p == null || l.isEmpty()) return;
        try {
            androidx.media3.exoplayer.ExoPlayer pl = p.getPlayerOrNull();
            androidx.media3.common.MediaItem cur = pl == null ? null : pl.getCurrentMediaItem();
            String id = cur == null ? null : cur.mediaId;
            int k = -1;
            if (id != null) for (int i = 0; i < l.size(); i++) if (id.equals(l.get(i).id)) { k = i; break; }
            if (k < 0) { playAll(title, l, 0, false); return; }
            List<MediaMetadata> rest = new ArrayList<MediaMetadata>(l.subList(k + 1, l.size()));
            rest.addAll(l.subList(0, k));
            try { pl.setShuffleModeEnabled(false); } catch (Throwable ignored) {}
            int ci = pl.getCurrentMediaItemIndex(), n = pl.getMediaItemCount();
            if (ci + 1 < n) pl.removeMediaItems(ci + 1, n);
            if (ci > 0) pl.removeMediaItems(0, ci);
            if (!rest.isEmpty()) pl.addMediaItems(items(rest));
        } catch (Throwable t) { Log.w(TAG, "order", t); playAll(title, l, 0, false); }
    }

    static void playNext(List<MediaMetadata> l) {
        com.metrolist.music.playback.PlayerConnection p = pc();
        if (p == null || l.isEmpty()) return;
        try { p.playNext(items(l)); NvUtil.toast(f("lm120_added_n", l.size())); } catch (Throwable t) { Log.w(TAG, "next", t); }
    }

    static void addQueue(List<MediaMetadata> l) {
        com.metrolist.music.playback.PlayerConnection p = pc();
        if (p == null || l.isEmpty()) return;
        try { p.addToQueue(items(l)); NvUtil.toast(f("lm120_added_q", l.size())); } catch (Throwable t) { Log.w(TAG, "queue", t); }
    }

    static void radio(MediaMetadata m) {
        com.metrolist.music.playback.PlayerConnection p = pc();
        if (p == null || m == null) return;
        try { p.playQueueSafely(com.metrolist.music.playback.queues.YouTubeQueue.Companion.radio(m)); } catch (Throwable t) { Log.w(TAG, "radio", t); }
    }

    /** Make poster (Metrolist's PosterScreen) for up to the list's songs. Main thread. */
    static void poster(String title, List<MediaMetadata> l) {
        try {
            ArrayList<com.metrolist.music.poster.PosterSong> ps = new ArrayList<com.metrolist.music.poster.PosterSong>();
            java.util.HashSet<String> seen = new java.util.HashSet<String>();
            for (MediaMetadata m : l) {
                if (!seen.add(m.id)) continue;
                ps.add(new com.metrolist.music.poster.PosterSong(Math.max(0, m.duration), m.id, m.title, Nv119Menu.artists(m), m.thumbnailUrl));
            }
            com.metrolist.music.poster.PosterLaunch.pending = new com.metrolist.music.poster.PosterRequest(title == null ? "" : title, ps);
            Nv119Menu.nav("poster");
        } catch (Throwable t) { Log.w(TAG, "poster", t); }
    }

    static void downloadAll(List<MediaMetadata> l) {
        try {
            com.metrolist.music.playback.DownloadUtil u = Nv105Dl.util();
            if (u == null) return;
            for (MediaMetadata m : l) try { u.download(m); } catch (Throwable ignored) {}
            NvUtil.toast(t("pm119_dl_go"));
        } catch (Throwable t) { Log.w(TAG, "dl all", t); }
    }

    // =================================================================== speed dial (Home shows it only when something is pinned)
    static volatile int pinned = -1;
    static volatile long pinnedAt;

    /** Called from HomeScreen composition: cached, refreshed in the background. */
    public static boolean hasPinned() {
        long now = System.currentTimeMillis();
        if (now - pinnedAt > 4000) {
            pinnedAt = now;
            IO.execute(new Runnable() { public void run() { refreshPinned(); } });
        }
        return pinned > 0;
    }

    static volatile boolean likedFixed;

    static void refreshPinned() {
        // 1.22b task 8: a "Disukai" pin made before 1.22b has no picture -> give it the Favorit page cover
        // 1.22 vc31 task 4 (regression, Nova 23:19): the picture is a file in the app's files/ folder. After clearing the app /
        // reinstall + "Pulihkan cadangan" the pin comes back from the backup database but the file does not, so the tile
        // was empty again. Now checked on every refresh: missing / empty / unreadable file -> drawn again under a new name
        // (new name = new image key, so the Beranda tile reloads at once).
        try { fixLikedPin(); } catch (Throwable t) { Log.w(TAG, "liked pin", t); }
        List<String[]> r = q("SELECT COUNT(*) FROM speed_dial_item");
        try { pinned = r.isEmpty() ? 0 : Integer.parseInt(r.get(0)[0]); } catch (Throwable t) { pinned = 0; }
    }

    static void fixLikedPin() {
        List<String[]> r = q("SELECT thumbnailUrl FROM speed_dial_item WHERE id = ?", Nv120Pl.LIKED);
        if (r.isEmpty()) return;
        String cur = r.get(0).length > 0 ? r.get(0)[0] : null;
        if (cur != null && cur.length() > 0 && !cur.startsWith("file:")) return;   // some other picture: keep it
        if (cur != null && cur.startsWith("file:")) {
            try {
                java.io.File f = new java.io.File(android.net.Uri.parse(cur).getPath());
                if (f.exists() && f.length() > 0 && f.canRead()) return;          // fine
            } catch (Throwable ignored) {}
        }
        if (likedFixed && cur != null && cur.length() > 0) return;              // already tried this process run
        likedFixed = true;
        Context c = ctx();
        if (c == null) { likedFixed = false; return; }
        String name = "nv122_liked_cover_" + System.currentTimeMillis() + ".png";
        String u = Nv120Pl.likedCoverUrl(c, name);
        if (u == null) { likedFixed = false; return; }
        w1("UPDATE speed_dial_item SET thumbnailUrl = ? WHERE id = ?", u, Nv120Pl.LIKED);
        // remove older copies (never the one in use, never the Favorit page cover itself)
        try {
            java.io.File[] fs = c.getFilesDir().listFiles();
            if (fs != null) for (java.io.File f : fs) {
                String n = f.getName();
                if (n.startsWith("nv122_liked_cover_") && n.endsWith(".png") && !n.equals(name)) f.delete();
            }
        } catch (Throwable ignored) {}
    }

    static boolean isPinned(String id) { return !q("SELECT 1 FROM speed_dial_item WHERE id = ?", id).isEmpty(); }

    /** type: SONG / PLAYLIST / ALBUM / ARTIST. Off the main thread. */
    static boolean pin(String id, String title, String sub, String thumb, String type, String albumId, String albumName) {
        boolean ok = w1("INSERT OR REPLACE INTO speed_dial_item (id, secondaryId, title, subtitle, subtitleIds, thumbnailUrl, type, explicit, createDate, albumId, albumName) "
                + "VALUES (?, NULL, ?, ?, NULL, ?, ?, 0, ?, ?, ?)", id, title == null ? id : title, sub, thumb, type, System.currentTimeMillis(), albumId, albumName);
        refreshPinned();
        return ok;
    }

    static boolean unpin(String id) { boolean ok = w1("DELETE FROM speed_dial_item WHERE id = ?", id); refreshPinned(); return ok; }

    // =================================================================== small icon view (stroke icons, currentColor style)
    static class Ico extends View {
        String kind; int col;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        Ico(Context c, String kind, int col) { super(c); this.kind = kind; this.col = col; }
        void set(String k, int c) { kind = k; col = c; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight());
            if (s <= 0) return;
            float u = s / 24f;
            c.save();
            c.translate((getWidth() - s) / 2f, (getHeight() - s) / 2f);
            p.setColor(col); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.9f * u);
            p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
            path.reset();
            RectF r = new RectF();
            switch (kind) {
                case "play": p.setStyle(Paint.Style.FILL); path.moveTo(7 * u, 4.5f * u); path.lineTo(19.5f * u, 12 * u); path.lineTo(7 * u, 19.5f * u); path.close(); c.drawPath(path, p); break;
                case "addpl": for (int i = 0; i < 3; i++) c.drawLine(3 * u, (6 + i * 5) * u, (i == 2 ? 10 : 14) * u, (6 + i * 5) * u, p); c.drawLine(17 * u, 12 * u, 17 * u, 20 * u, p); c.drawLine(13 * u, 16 * u, 21 * u, 16 * u, p); break;
                case "share": c.drawCircle(17.5f * u, 5.5f * u, 2.6f * u, p); c.drawCircle(6 * u, 12 * u, 2.6f * u, p); c.drawCircle(17.5f * u, 18.5f * u, 2.6f * u, p);
                    c.drawLine(8.3f * u, 10.8f * u, 15.2f * u, 6.8f * u, p); c.drawLine(8.3f * u, 13.2f * u, 15.2f * u, 17.2f * u, p); break;
                case "queue": for (int i = 0; i < 3; i++) c.drawLine(3 * u, (6 + i * 5) * u, 13 * u, (6 + i * 5) * u, p); c.drawLine(18 * u, 5 * u, 18 * u, 16 * u, p); c.drawCircle(16 * u, 17 * u, 2.2f * u, p); break;
                case "next": for (int i = 0; i < 3; i++) c.drawLine(3 * u, (6 + i * 5) * u, 12 * u, (6 + i * 5) * u, p);
                    p.setStyle(Paint.Style.FILL); path.moveTo(15 * u, 11 * u); path.lineTo(21 * u, 15 * u); path.lineTo(15 * u, 19 * u); path.close(); c.drawPath(path, p); break;
                case "radio": c.drawCircle(12 * u, 12 * u, 2 * u, p); r.set(6.5f * u, 6.5f * u, 17.5f * u, 17.5f * u); c.drawArc(r, 135, 90, false, p); c.drawArc(r, -45, 90, false, p);
                    r.set(2.5f * u, 2.5f * u, 21.5f * u, 21.5f * u); c.drawArc(r, 140, 80, false, p); c.drawArc(r, -40, 80, false, p); break;
                case "download": c.drawLine(12 * u, 4 * u, 12 * u, 15 * u, p); path.moveTo(7.5f * u, 10.5f * u); path.lineTo(12 * u, 15 * u); path.lineTo(16.5f * u, 10.5f * u); c.drawPath(path, p); c.drawLine(5 * u, 19.5f * u, 19 * u, 19.5f * u, p); break;
                case "pin": path.moveTo(14 * u, 3 * u); path.lineTo(21 * u, 10 * u); path.lineTo(17 * u, 11 * u); path.lineTo(13 * u, 15 * u); path.lineTo(13 * u, 19 * u); path.lineTo(5 * u, 11 * u); path.lineTo(9 * u, 11 * u); path.lineTo(13 * u, 7 * u); path.close(); c.drawPath(path, p); c.drawLine(9 * u, 15 * u, 3.5f * u, 20.5f * u, p); break;
                case "artist": c.drawCircle(12 * u, 12 * u, 9 * u, p); c.drawCircle(12 * u, 10 * u, 3 * u, p); r.set(6.5f * u, 13.5f * u, 17.5f * u, 24 * u); c.drawArc(r, 205, 130, false, p); break;
                case "person": c.drawCircle(12 * u, 8 * u, 4 * u, p); r.set(4.5f * u, 13.5f * u, 19.5f * u, 27 * u); c.drawArc(r, 180, 180, false, p); break;
                case "info": c.drawCircle(12 * u, 12 * u, 9 * u, p); c.drawLine(12 * u, 11 * u, 12 * u, 17 * u, p); p.setStyle(Paint.Style.FILL); c.drawCircle(12 * u, 7.6f * u, 1.3f * u, p); break;
                case "gear": c.drawCircle(12 * u, 12 * u, 3.2f * u, p); for (int i = 0; i < 8; i++) { double a = Math.PI * i / 4; c.drawLine((float) (12 + 6 * Math.cos(a)) * u, (float) (12 + 6 * Math.sin(a)) * u, (float) (12 + 9 * Math.cos(a)) * u, (float) (12 + 9 * Math.sin(a)) * u, p); } c.drawCircle(12 * u, 12 * u, 6.2f * u, p); break;
                case "x": c.drawLine(6 * u, 6 * u, 18 * u, 18 * u, p); c.drawLine(18 * u, 6 * u, 6 * u, 18 * u, p); break;
                case "down": path.moveTo(6 * u, 9.5f * u); path.lineTo(12 * u, 15.5f * u); path.lineTo(18 * u, 9.5f * u); c.drawPath(path, p); break;
                case "back": path.moveTo(15 * u, 5 * u); path.lineTo(8 * u, 12 * u); path.lineTo(15 * u, 19 * u); c.drawPath(path, p); break;
                case "plus": c.drawLine(5 * u, 12 * u, 19 * u, 12 * u, p); c.drawLine(12 * u, 5 * u, 12 * u, 19 * u, p); break;
                case "more": p.setStyle(Paint.Style.FILL); for (int i = 0; i < 3; i++) c.drawCircle((6 + i * 6) * u, 12 * u, 1.8f * u, p); break;
                case "shuffle": path.moveTo(3 * u, 7 * u); path.lineTo(7 * u, 7 * u); path.cubicTo(12 * u, 7 * u, 12 * u, 17 * u, 17 * u, 17 * u); path.lineTo(21 * u, 17 * u);
                    path.moveTo(3 * u, 17 * u); path.lineTo(7 * u, 17 * u); path.cubicTo(12 * u, 17 * u, 12 * u, 7 * u, 17 * u, 7 * u); path.lineTo(21 * u, 7 * u);
                    path.moveTo(18 * u, 4 * u); path.lineTo(21 * u, 7 * u); path.lineTo(18 * u, 10 * u); path.moveTo(18 * u, 14 * u); path.lineTo(21 * u, 17 * u); path.lineTo(18 * u, 20 * u); c.drawPath(path, p); break;
                case "heart": case "heartf":
                    if ("heartf".equals(kind)) p.setStyle(Paint.Style.FILL);
                    path.moveTo(12 * u, 20 * u); path.cubicTo(2 * u, 13.5f * u, 3 * u, 4.5f * u, 8 * u, 4.5f * u); path.cubicTo(10 * u, 4.5f * u, 11.3f * u, 5.8f * u, 12 * u, 7.2f * u);
                    path.cubicTo(12.7f * u, 5.8f * u, 14 * u, 4.5f * u, 16 * u, 4.5f * u); path.cubicTo(21 * u, 4.5f * u, 22 * u, 13.5f * u, 12 * u, 20 * u); path.close(); c.drawPath(path, p); break;
                case "edit": path.moveTo(4 * u, 20 * u); path.lineTo(4.5f * u, 16 * u); path.lineTo(15.5f * u, 5 * u); path.lineTo(19 * u, 8.5f * u); path.lineTo(8 * u, 19.5f * u); path.close(); c.drawPath(path, p); break;
                case "refresh": r.set(5 * u, 5 * u, 19 * u, 19 * u); c.drawArc(r, -60, 300, false, p); path.moveTo(19 * u, 3.5f * u); path.lineTo(19 * u, 8 * u); path.lineTo(14.5f * u, 8 * u); c.drawPath(path, p); break;
                case "library": c.drawLine(5 * u, 4 * u, 5 * u, 20 * u, p); c.drawLine(10 * u, 4 * u, 10 * u, 20 * u, p); c.drawLine(14 * u, 5 * u, 19 * u, 19.5f * u, p); break;
                case "trash": c.drawLine(4 * u, 6.5f * u, 20 * u, 6.5f * u, p); r.set(6 * u, 6.5f * u, 18 * u, 20.5f * u); c.drawRoundRect(r, 1.5f * u, 1.5f * u, p); c.drawLine(9.5f * u, 3.5f * u, 14.5f * u, 3.5f * u, p); break;
                case "filter": path.moveTo(3.5f * u, 5 * u); path.lineTo(20.5f * u, 5 * u); path.lineTo(14 * u, 12.5f * u); path.lineTo(14 * u, 19 * u); path.lineTo(10 * u, 17 * u); path.lineTo(10 * u, 12.5f * u); path.close(); c.drawPath(path, p); break;
                case "merge": c.drawLine(6 * u, 4 * u, 6 * u, 9 * u, p); c.drawLine(18 * u, 4 * u, 18 * u, 9 * u, p); path.moveTo(6 * u, 9 * u); path.cubicTo(6 * u, 13 * u, 12 * u, 12 * u, 12 * u, 16 * u); path.moveTo(18 * u, 9 * u); path.cubicTo(18 * u, 13 * u, 12 * u, 12 * u, 12 * u, 16 * u); c.drawPath(path, p); c.drawLine(12 * u, 16 * u, 12 * u, 21 * u, p); break;
                case "qr": r.set(3.5f * u, 3.5f * u, 10.5f * u, 10.5f * u); c.drawRect(r, p); r.set(13.5f * u, 3.5f * u, 20.5f * u, 10.5f * u); c.drawRect(r, p); r.set(3.5f * u, 13.5f * u, 10.5f * u, 20.5f * u); c.drawRect(r, p);
                    p.setStyle(Paint.Style.FILL); c.drawRect(14 * u, 14 * u, 17 * u, 17 * u, p); c.drawRect(17.5f * u, 17.5f * u, 20.5f * u, 20.5f * u, p); break;
                case "image": r.set(3.5f * u, 4.5f * u, 20.5f * u, 19.5f * u); c.drawRoundRect(r, 2 * u, 2 * u, p); path.moveTo(4 * u, 17 * u); path.lineTo(9.5f * u, 11.5f * u); path.lineTo(14 * u, 16 * u); path.lineTo(16.5f * u, 13.5f * u); path.lineTo(20 * u, 17 * u); c.drawPath(path, p); c.drawCircle(15.5f * u, 8.5f * u, 1.5f * u, p); break;
                case "note": c.drawLine(15 * u, 4 * u, 15 * u, 16 * u, p); c.drawLine(15 * u, 4 * u, 20 * u, 6 * u, p); c.drawCircle(12 * u, 16.5f * u, 3 * u, p); break;
                case "up": path.moveTo(6 * u, 14.5f * u); path.lineTo(12 * u, 8.5f * u); path.lineTo(18 * u, 14.5f * u); c.drawPath(path, p); break;
                case "save": r.set(4 * u, 4 * u, 20 * u, 20 * u); c.drawRoundRect(r, 2 * u, 2 * u, p); c.drawLine(8 * u, 4 * u, 8 * u, 9 * u, p); c.drawLine(8 * u, 9 * u, 15 * u, 9 * u, p); c.drawLine(15 * u, 9 * u, 15 * u, 4 * u, p); break;
                default: c.drawCircle(12 * u, 12 * u, 3 * u, p);
            }
            c.restore();
        }
    }
}
