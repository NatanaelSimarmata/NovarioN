package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import androidx.compose.runtime.Composer;
import java.util.ArrayList;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;

/**
 * NovarioN 1.21 (vc26)
 * 1. Lirik di foto/video: "Video lirik" pill in Buat poster > Ekspor opens Nv121Ed (lyric video editor, rendered on the phone).
 * 2. Lirik sinkron: Nv121Lrc upgrades plain / missing lyrics of the playing song to time-synced LRC (LrcLib, free) in the background.
 * 3. Bug 8: Nv121Touch — taps during a screen transition never land on the outgoing screen.
 */
public final class Nv121 {
    static final String TAG = "Nv121";
    private Nv121() {}

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    static {
        Nv105T.p("lv121_pill", "♪ Lyric video", "♪ Video lirik", "♪ Vidéo paroles", "♪ Dalszöveges videó", "♪ 歌詞動画", "♪ 歌詞影片");
        Nv105T.p("lv121_title", "Lyric video", "Video lirik", "Vidéo paroles", "Dalszöveges videó", "歌詞動画", "歌詞影片");
        Nv105T.p("lv121_song", "Song", "Lagu", "Titre", "Dal", "曲", "歌曲");
        Nv105T.p("lv121_bg", "Background", "Latar", "Arrière-plan", "Háttér", "背景", "背景");
        Nv105T.p("lv121_bg_cover", "Song cover", "Sampul lagu", "Pochette", "Borító", "ジャケット", "歌曲封面");
        Nv105T.p("lv121_bg_photo", "Photo", "Foto", "Photo", "Fotó", "写真", "相片");
        Nv105T.p("lv121_bg_video", "Video", "Video", "Vidéo", "Videó", "動画", "影片");
        Nv105T.p("lv121_part", "Song part", "Potongan lagu", "Extrait", "Dalrészlet", "曲の範囲", "歌曲片段");
        Nv105T.p("lv121_part_s", "Drag the waveform to choose the part", "Geser gelombang suara untuk memilih bagian", "Faites glisser l'onde pour choisir",
                "Húzd a hullámformát a részlet kiválasztásához", "波形をドラッグして範囲を選択", "拖曳波形選擇片段");
        Nv105T.p("lv121_len", "Length %1$s · from %2$s", "Durasi %1$s · mulai %2$s", "Durée %1$s · dès %2$s", "Hossz %1$s · innen: %2$s", "長さ %1$s ・ %2$s から", "長度 %1$s · 從 %2$s");
        Nv105T.p("lv121_style", "Text style", "Gaya teks", "Style du texte", "Szövegstílus", "文字スタイル", "文字樣式");
        Nv105T.p("lv121_font", "Font", "Font", "Police", "Betűtípus", "フォント", "字型");
        Nv105T.p("lv121_color", "Colour", "Warna", "Couleur", "Szín", "色", "顏色");
        Nv105T.p("lv121_anim", "Animation", "Animasi", "Animation", "Animáció", "アニメーション", "動畫");
        Nv105T.p("lv121_a_fade", "Fade", "Pudar", "Fondu", "Áttűnés", "フェード", "淡入");
        Nv105T.p("lv121_a_type", "Typewriter", "Mesin ketik", "Machine à écrire", "Írógép", "タイプライター", "打字機");   // 250: Nova 14:33 raw key shown; clearer id/ja names
        Nv105T.p("lv121_a_pop", "Pop", "Pop", "Pop", "Pop", "ポップ", "彈出");
        Nv105T.p("lv121_a_slide", "Slide", "Geser", "Glisser", "Csúsztatás", "スライド", "滑動");
        Nv105T.p("lv121_a_glow", "Glow & shatter", "Kilau & pecah", "Lueur & éclat", "Ragyogás & szétesés", "グロー&砕け", "發光與碎裂");
        Nv105T.p("lv121_a_karaoke", "Karaoke", "Karaoke", "Karaoké", "Karaoke", "カラオケ", "卡拉 OK");
        Nv105T.p("lv121_sticker", "Song sticker", "Stiker lagu", "Sticker du titre", "Dalmatrica", "曲ステッカー", "歌曲貼紙");
        Nv105T.p("lv121_sticker_s", "Drag to move, pinch to resize", "Geser untuk memindah, cubit untuk ubah ukuran", "Glissez pour déplacer, pincez pour redimensionner",
                "Húzd a mozgatáshoz, csípd a méretezéshez", "ドラッグで移動、ピンチで拡大縮小", "拖曳移動，雙指縮放");
        Nv105T.p("lv121_ratio", "Size", "Ukuran", "Format", "Méret", "サイズ", "尺寸");
        Nv105T.p("lv121_play", "Preview", "Pratinjau", "Aperçu", "Előnézet", "プレビュー", "預覽");
        Nv105T.p("lv121_stop", "Stop", "Berhenti", "Arrêter", "Leállítás", "停止", "停止");
        Nv105T.p("lv121_export", "Export video", "Ekspor video", "Exporter la vidéo", "Videó exportálása", "動画を書き出す", "匯出影片");
        Nv105T.p("lv121_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("lv121_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
        Nv105T.p("lv121_share", "Share", "Bagikan", "Partager", "Megosztás", "共有", "分享");
        Nv105T.p("lv121_saved", "Saved to Movies/NovarioN", "Disimpan ke Movies/NovarioN", "Enregistrée dans Movies/NovarioN", "Mentve: Movies/NovarioN", "Movies/NovarioN に保存しました", "已儲存到 Movies/NovarioN");
        Nv105T.p("lv121_fail", "Export failed", "Ekspor gagal", "Échec de l'export", "Az exportálás sikertelen", "書き出しに失敗しました", "匯出失敗");
        Nv105T.p("lv121_exporting", "Making the video… %1$d%%", "Membuat video… %1$d%%", "Création de la vidéo… %1$d%%", "Videó készítése… %1$d%%", "動画を作成中… %1$d%%", "正在製作影片… %1$d%%");
        Nv105T.p("lv121_audio_wait", "Getting the song audio…", "Mengambil audio lagu…", "Récupération de l'audio…", "A dal hangjának betöltése…", "曲の音声を取得中…", "正在取得歌曲音訊…");
        Nv105T.p("lv121_audio_dl", "Downloading the song for a moment… %1$d%%", "Mengunduh lagu sebentar… %1$d%%", "Téléchargement temporaire… %1$d%%",
                "A dal ideiglenes letöltése… %1$d%%", "一時的にダウンロード中… %1$d%%", "暫時下載歌曲… %1$d%%");
        Nv105T.p("lv121_audio_fail", "Couldn't get the song audio. Check the connection (or Wi-Fi only downloads) and try again.",
                "Audio lagu tidak bisa diambil. Cek koneksi (atau setelan unduh hanya Wi-Fi) lalu coba lagi.",
                "Impossible d'obtenir l'audio. Vérifiez la connexion (ou le Wi-Fi uniquement) et réessayez.",
                "Nem sikerült a dal hangját lekérni. Ellenőrizd a kapcsolatot (vagy a csak Wi-Fi beállítást).",
                "曲の音声を取得できません。接続（または Wi-Fi のみ設定）を確認してください。", "無法取得歌曲音訊，請檢查連線（或僅限 Wi-Fi 下載）後再試。");
        Nv105T.p("lv121_lyr_wait", "Looking for synced lyrics…", "Mencari lirik sinkron…", "Recherche des paroles synchronisées…", "Szinkron dalszöveg keresése…", "同期歌詞を検索中…", "正在尋找同步歌詞…");
        Nv105T.p("lv121_lyr_sync", "Lyrics synced to the song", "Lirik sinkron dengan lagu", "Paroles synchronisées", "Szinkronizált dalszöveg", "曲に同期した歌詞", "歌詞已與歌曲同步");
        Nv105T.p("lv121_lyr_word", "Lyrics synced word by word", "Lirik sinkron per kata", "Paroles synchronisées mot à mot", "Szavanként szinkronizált dalszöveg", "単語ごとに同期した歌詞", "逐字同步歌詞");
        Nv105T.p("lv121_lyr_est", "Lyrics without timing — lines are spread evenly (estimate)", "Lirik tanpa waktu — baris dibagi rata (perkiraan)",
                "Paroles sans minutage — lignes réparties (estimation)", "Időzítés nélküli dalszöveg — egyenletesen elosztva (becslés)",
                "タイミングなし — 行を均等に配置（推定）", "歌詞沒有時間軸 — 平均分配（估計）");
        Nv105T.p("lv121_lyr_none", "No lyrics found — type your own text", "Lirik tidak ditemukan — ketik teks sendiri", "Aucune parole — saisissez votre texte",
                "Nincs dalszöveg — írj saját szöveget", "歌詞が見つかりません — テキストを入力", "找不到歌詞 — 請輸入自己的文字");
        Nv105T.p("lv121_text_hint", "Text shown on the video (optional)", "Teks yang tampil di video (opsional)", "Texte affiché (facultatif)", "Megjelenő szöveg (nem kötelező)",
                "動画に表示する文字（任意）", "影片上顯示的文字（選填）");
        Nv105T.p("lv121_no_song", "Pick a song in the LAGU tab first", "Pilih lagu dulu di tab LAGU", "Choisissez d'abord un titre (onglet LAGU)", "Előbb válassz dalt (LAGU fül)",
                "先に LAGU タブで曲を選んでください", "請先在 LAGU 分頁選擇歌曲");
        Nv105T.p("lv121_busy", "Please wait until the song is ready", "Tunggu sampai lagu siap", "Patientez jusqu'à ce que le titre soit prêt", "Várj, amíg a dal elkészül",
                "曲の準備ができるまでお待ちください", "請等歌曲準備好");
        Nv105T.p("lv121_pick_fail", "Couldn't open that file", "File itu tidak bisa dibuka", "Impossible d'ouvrir ce fichier", "Nem sikerült megnyitni a fájlt", "そのファイルを開けません", "無法開啟該檔案");
    }

    // ------------------------------------------------------------------ entry from the poster screen (Compose)
    /** Called inside the Ekspor tab's column right before ExportSection (always, so the composition shape is stable). */
    public static void posterPill(final Object vm, Composer c) {
        try {
            Function0 click = new Function0() { public Object invoke() { open(vm); return Unit.INSTANCE; } };
            com.metrolist.music.poster.PosterScreenKt.Pill(t("lv121_pill"), click, null, false, false, null, c, 0, 0x3c);
        } catch (Throwable t) { Log.w(TAG, "pill", t); }
    }

    static void open(Object vm) {
        Activity a = Nv120.act();
        if (a == null) return;
        if (Nv139Guest.blockProject(a)) return;   // 1.02 vc39 guest
        List<Nv121Ed.Song> songs = new ArrayList<Nv121Ed.Song>();
        try {
            List l = ((com.metrolist.music.poster.PosterViewModel) vm).getPicked();
            if (l != null) for (Object o : l) {
                if (!(o instanceof com.metrolist.music.poster.PosterSong)) continue;
                com.metrolist.music.poster.PosterSong s = (com.metrolist.music.poster.PosterSong) o;
                if (s.id == null) continue;
                songs.add(new Nv121Ed.Song(s.id, s.title, s.artist, s.coverUrl, s.durationSec));
            }
        } catch (Throwable t) { Log.w(TAG, "picked", t); }
        if (songs.isEmpty()) { NvUtil.toast(t("lv121_no_song")); return; }
        try { new Nv121Ed(a, songs).show(); } catch (Throwable t) { Log.w(TAG, "editor", t); NvUtil.toast(t("lv121_fail")); }
    }

    // ------------------------------------------------------------------ app start (from Nv105.init)
    static void init(Context c) {
        try { Nv121Lrc.startWatch(c); } catch (Throwable t) { Log.w(TAG, "lrc watch", t); }
    }
}
