package com.novarion.app.nv;

/**
 * NovarioN 1.09 vc46 worker "fx": strings of Nv146FxSr (offline search results) and Nv146FxSave (Simpan N lagu /
 * Import from file). Indonesian primary, 6 languages. Calling t()/f() here initialises this class (registers the keys).
 */
public final class Nv146Fx {
    private Nv146Fx() {}

    static {
        // ---- task 1: offline search results
        Nv105T.p("fx146_sr_sub", "Results for \u201C%s\u201D need the internet. The search runs again by itself as soon as you're back online.",
                "Hasil untuk \u201C%s\u201D butuh internet. Pencarian diulang otomatis begitu kamu kembali online.",
                "Les résultats pour \u00AB %s \u00BB ont besoin d'internet. La recherche se relance toute seule dès que tu es de nouveau en ligne.",
                "A(z) \u201E%s\u201D találatához internet kell. A keresés magától újraindul, amint újra online vagy.",
                "\u300C%s\u300Dの結果にはインターネットが必要です。オンラインに戻ると自動で再検索します。",
                "\u300C%s\u300D的結果需要網路。恢復連線後會自動重新搜尋。");
        Nv105T.p("fx146_sr_sub0", "Search results need the internet. The search runs again by itself as soon as you're back online.",
                "Hasil pencarian butuh internet. Pencarian diulang otomatis begitu kamu kembali online.",
                "Les résultats ont besoin d'internet. La recherche se relance toute seule dès que tu es de nouveau en ligne.",
                "A találatokhoz internet kell. A keresés magától újraindul, amint újra online vagy.",
                "検索結果にはインターネットが必要です。オンラインに戻ると自動で再検索します。",
                "搜尋結果需要網路。恢復連線後會自動重新搜尋。");
        Nv105T.p("fx146_sr_wait", "Waiting for a connection\u2026", "Menunggu koneksi\u2026", "En attente de connexion\u2026", "Kapcsolatra várunk\u2026", "接続を待っています\u2026", "正在等待連線\u2026");
        Nv105T.p("fx146_sr_back", "Back online \u2014 searching again\u2026", "Kembali online \u2014 mencari lagi\u2026", "De nouveau en ligne \u2014 nouvelle recherche\u2026",
                "Újra online \u2014 keresés újra\u2026", "オンラインに戻りました \u2014 再検索中\u2026", "已恢復連線 \u2014 重新搜尋中\u2026");

        // ---- task 2: Simpan N lagu (unified save sheet) + Import from file
        Nv105T.p("fx146_title", "Save %d songs", "Simpan %d lagu", "Enregistrer %d titres", "%d dal mentése", "%d 曲を保存", "儲存 %d 首歌曲");
        Nv105T.p("fx146_title1", "Save 1 song", "Simpan 1 lagu", "Enregistrer 1 titre", "1 dal mentése", "1 曲を保存", "儲存 1 首歌曲");
        Nv105T.p("fx146_sub", "Songs already there are skipped", "Lagu yang sudah ada akan dilewati", "Les titres déjà présents sont ignorés",
                "A már meglévő dalok kimaradnak", "既にある曲はスキップされます", "已存在的歌曲會略過");
        Nv105T.p("fx146_new", "New playlist", "Buat playlist baru", "Nouvelle playlist", "Új lejátszási lista", "新しいプレイリスト", "建立新播放清單");
        Nv105T.p("fx146_new_sub", "Name: %s", "Nama: %s", "Nom : %s", "Név: %s", "名前: %s", "名稱：%s");
        Nv105T.p("fx146_name", "Playlist name", "Nama playlist", "Nom de la playlist", "Lista neve", "プレイリスト名", "播放清單名稱");
        Nv105T.p("fx146_create", "Create", "Buat", "Créer", "Létrehozás", "作成", "建立");
        Nv105T.p("fx146_pick_sub", "%d of your playlists", "%d playlist milikmu", "%d de tes playlists", "%d saját lista", "あなたのプレイリスト %d 件", "你的 %d 個播放清單");
        Nv105T.p("fx146_pick_none", "You don't have a playlist yet", "Kamu belum punya playlist", "Tu n'as pas encore de playlist", "Még nincs lejátszási listád",
                "まだプレイリストがありません", "你還沒有播放清單");
        Nv105T.p("fx146_fav", "Favorites", "Favorit", "Favoris", "Kedvencek", "お気に入り", "我的最愛");
        Nv105T.p("fx146_fav_sub", "Add to the songs you like", "Tambahkan ke lagu yang kamu sukai", "Ajouter aux titres que tu aimes",
                "Hozzáadás a kedvelt dalokhoz", "高評価した曲に追加", "加入你喜歡的歌曲");
        Nv105T.p("fx146_fav_ok", "%1$d songs added to Favorites", "%1$d lagu ditambahkan ke Favorit", "%1$d titres ajoutés aux favoris",
                "%1$d dal hozzáadva a Kedvencekhez", "%1$d 曲をお気に入りに追加しました", "已將 %1$d 首歌加入我的最愛");
        Nv105T.p("fx146_fav_skip", "%1$d songs added to Favorites \u00B7 %2$d already there", "%1$d lagu ditambahkan ke Favorit \u00B7 %2$d sudah ada",
                "%1$d titres ajoutés aux favoris \u00B7 %2$d déjà présents", "%1$d dal hozzáadva a Kedvencekhez \u00B7 %2$d már benne volt",
                "%1$d 曲をお気に入りに追加 \u00B7 %2$d 曲は追加済み", "已將 %1$d 首歌加入我的最愛 \u00B7 %2$d 首已存在");
        Nv105T.p("fx146_fav_all", "All songs are already in Favorites", "Semua lagu sudah ada di Favorit", "Tous les titres sont déjà dans les favoris",
                "Minden dal már a Kedvencek között van", "すべての曲が既にお気に入りにあります", "所有歌曲都已在我的最愛中");
        Nv105T.p("fx146_saved", "Playlist \u201C%1$s\u201D created \u00B7 %2$d songs", "Playlist \u201C%1$s\u201D dibuat \u00B7 %2$d lagu", "Playlist \u00AB %1$s \u00BB créée \u00B7 %2$d titres",
                "\u201E%1$s\u201D lista létrehozva \u00B7 %2$d dal", "プレイリスト\u300C%1$s\u300Dを作成 \u00B7 %2$d 曲", "已建立播放清單\u300C%1$s\u300D\u00B7 %2$d 首歌曲");
        Nv105T.p("fx146_fail", "Couldn't save the songs", "Gagal menyimpan lagu", "Impossible d'enregistrer les titres", "Nem sikerült menteni a dalokat",
                "曲を保存できませんでした", "無法儲存歌曲");
        Nv105T.p("fx146_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("fx146_file", "From file: %s", "Dari file: %s", "Depuis le fichier : %s", "Fájlból: %s", "ファイルから: %s", "來自檔案：%s");
        Nv105T.p("fx146_match", "Matching songs from the file\u2026", "Mencocokkan lagu dari file\u2026", "Correspondance des titres du fichier\u2026",
                "Dalok egyeztetése a fájlból\u2026", "ファイルの曲を照合しています\u2026", "正在比對檔案中的歌曲\u2026");
        Nv105T.p("fx146_match_n", "%1$d of %2$d", "%1$d dari %2$d", "%1$d sur %2$d", "%1$d / %2$d", "%2$d 曲中 %1$d 曲", "%1$d / %2$d");
        Nv105T.p("fx146_missing", "%d songs from the file were not found", "%d lagu dari file tidak ditemukan", "%d titres du fichier introuvables",
                "%d dal nem található a fájlból", "ファイルの %d 曲が見つかりませんでした", "檔案中有 %d 首歌曲找不到");
        Nv105T.p("fx146_none", "No songs found in this file", "Tidak ada lagu yang ditemukan di file ini", "Aucun titre trouvé dans ce fichier",
                "Ebben a fájlban nincs dal", "このファイルに曲が見つかりません", "此檔案中找不到歌曲");
        Nv105T.p("fx146_net", "Matching songs from a file needs the internet", "Mencocokkan lagu dari file butuh internet",
                "La correspondance des titres d'un fichier a besoin d'internet", "A fájl dalainak egyeztetéséhez internet kell",
                "ファイルの曲の照合にはインターネットが必要です", "比對檔案中的歌曲需要網路");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }
}
