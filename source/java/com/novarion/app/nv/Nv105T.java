package com.novarion.app.nv;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


public final class Nv105T {


    static final Map<String, String[]> M = new ConcurrentHashMap<String, String[]>();

    static void p(String k, String en, String id, String fr, String hu, String ja, String zh) {
        if (k != null) M.put(k, new String[]{en, id, fr, hu, ja, zh});
    }


    static final Map<String, String[]> O = new ConcurrentHashMap<String, String[]>();
    static void o(String k, String en, String id, String fr, String hu, String ja, String zh) {
        if (k != null) O.put(k, new String[]{en, id, fr, hu, ja, zh});
    }
    static final Object LOCK = new Object();
    static volatile boolean ovLoaded;
    static void loadOv() {
        if (ovLoaded) return;
        synchronized (LOCK) {
            if (ovLoaded) return;
            try { Class.forName("com.novarion.app.nv.Nv152Tx", true, Nv105T.class.getClassLoader()); } catch (Throwable ignored) {}
            ovLoaded = true;
        }
    }

    static int col() {
        String l;
        try { l = NvCtx.lang(); } catch (Throwable t) { l = "en"; }
        if (l == null) return 0;
        if (l.startsWith("id") || l.startsWith("in")) return 1;
        if (l.startsWith("fr")) return 2;
        if (l.startsWith("hu")) return 3;
        if (l.startsWith("ja")) return 4;
        if (l.startsWith("zh")) return 5;
        return 0;
    }


    static volatile boolean preloaded;
    static final String[] TEXT_CLASSES = {"Nv105Dl", "Nv106Sp", "Nv108Browse", "Nv109", "Nv109W", "Nv110About", "Nv110Lib", "Nv110W", "Nv112", "Nv112Akun", "Nv113", "Nv113Acct", "Nv113Glink", "Nv113Share", "Nv114", "Nv114Artists", "Nv115", "Nv116", "Nv119", "Nv119Menu", "Nv120", "Nv120Chips", "Nv120LM", "Nv120List", "Nv120Pl", "Nv120Ui", "Nv121", "Nv122", "Nv122Ed", "Nv122Font", "Nv122Fx", "Nv122Id", "Nv122Lv", "Nv122Pv", "Nv122Snd", "Nv122Ui", "Nv131Anim", "Nv131Poster", "Nv131Sticker", "Nv132Cards", "Nv132Chat", "Nv132Moment", "Nv132Pack", "Nv132Proj", "Nv132Sin", "Nv134", "Nv134Lyr", "Nv135Set", "Nv137Di", "Nv137Guest", "Nv137Hub", "Nv137Recap", "Nv137RecapStory", "Nv138Ai", "Nv138Ed", "Nv138EdTl", "Nv138EdTpl", "Nv138Gal", "Nv138Gulir", "Nv138Xfade", "Nv139Guest", "Nv139Home", "Nv139Sync", "Nv140ChPage", "Nv140PlKit", "Nv140UiKit", "Nv140YtApi", "Nv140YtAuth", "Nv140YtDl", "Nv142Ai", "Nv142AiUi", "Nv142AiVoice", "Nv143Ac", "Nv143AiUse", "Nv144AiNet", "Nv144Fx", "Nv144Lc", "Nv144Of", "Nv145Di", "Nv145FxCard", "Nv145FxPl", "Nv145Pl", "Nv145Trim", "Nv146Aq", "Nv146Ex", "Nv146Fx", "Nv146Rc", "Nv147Aq", "Nv147Hs", "Nv147Ic", "Nv147Ly", "Nv147Pt", "Nv147Rc", "Nv147St", "Nv148Bp", "Nv148Lb", "Nv149Ab", "Nv149Acct", "Nv149Cast", "Nv149Lm", "Nv149LyNet", "Nv149Mix", "Nv149Pfx", "Nv151Ly", "Nv151Usb", "Nv152A3d", "Nv152Aq", "Nv152Gc", "Nv152Set", "Nv152Sync", "Nv152TpCode", "Nv152Tx", "Nv152VtUi", "Nv152Yt", "Nv153Acct", "Nv153AcctProf", "Nv153Di", "Nv153DiCard", "Nv153Gate", "Nv153Loc", "Nv153Yt", "Nv154Acct", "Nv154DiFx", "Nv154Live", "Nv155Name", "Nv156EdStd", "Nv156Ex", "Nv156FxUi", "Nv156Ps", "Nv156Vid", "Nv156YtHold", "Nv157Am", "Nv157Lyr", "Nv157Ps", "Nv157Set", "Nv157Yt", "Nv158Ai", "Nv158Aud", "Nv158Cd", "Nv158Pip", "Nv158Pl", "Nv158Qs", "Nv158Set", "Nv158Viz", "Nv159Ai", "Nv159Qs", "Nv159Set", "Nv159Tmpl", "Nv160Ai", "Nv160Chord", "Nv160Set", "Nv163Search", "Nv165Lock", "Nv167Data", "Nv168Qs", "Nv169Qs", "Nv172BitPerfectPipeline", "Nv174Ui", "Nv175Di", "Nv176Player", "Nv178Chat", "Nv179Pick", "Nv179Sleep", "Nv180Gal", "Nv181Dl", "Nv181Imp", "Nv184Focus", "Nv189Set", "Nv189Ytm", "Nv242Audio", "Nv248Car", "Nv248Src", "Nv252Sel", "Nv255Detail", "Nv256Share", "Nv258LoginWeb", "Nv259Beat", "Nv260Btc", "Nv262AiTools", "Nv264Amura", "Nv274", "Nv275Year", "Nv305Kartu", "Nv313Cache", "Nv325", "Nv325Ultra", "NvSplash"};


    static final ThreadLocal<Boolean> IN_PRELOAD = new ThreadLocal<Boolean>();
    static void preload() {
        if (preloaded || Boolean.TRUE.equals(IN_PRELOAD.get())) return;
        synchronized (LOCK) {
            if (preloaded) return;
            IN_PRELOAD.set(Boolean.TRUE);
            try {
                for (String c : TEXT_CLASSES) {
                    try { Class.forName("com.novarion.app.nv." + c, true, Nv105T.class.getClassLoader()); } catch (Throwable ignored) {}
                }
            } finally { IN_PRELOAD.remove(); }
            preloaded = true;
        }
    }


    static String pick(String[] v, int c) {
        if (v == null) return null;
        if (c >= 0 && c < v.length && v[c] != null && v[c].length() > 0) return v[c];
        for (int i = 0; i < v.length; i++) if (v[i] != null && v[i].length() > 0) return v[i];
        return null;
    }


    static String human(String k) {
        if (k == null) return "";
        String[] seg = k.split("_");
        int from = 0, to = seg.length;
        if (to > 1 && (seg[0].length() <= 4 || seg[0].matches(".*\\d.*"))) from = 1;
        if (to - from > 1 && seg[to - 1].length() == 1) to--;
        StringBuilder b = new StringBuilder();
        for (int i = from; i < to; i++) {
            if (seg[i].length() == 0) continue;
            if (b.length() > 0) b.append(' ');
            b.append(seg[i]);
        }
        String s = b.length() > 0 ? b.toString() : k.replace('_', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static String t(String k) {
        if (k == null || k.length() == 0) return "";
        if (!ovLoaded) loadOv();
        String s = lookup(k);
        if (s != null) return s;
        if (!preloaded || !ovLoaded) { loadOv(); preload(); s = lookup(k); if (s != null) return s; }
        return human(k);
    }

    static String lookup(String k) {
        int c = col();
        String[] o = O.get(k), m = M.get(k);


        String s = at(o, c);
        if (s == null) s = at(m, c);
        if (s == null) s = at(o, 0);
        if (s == null) s = at(m, 0);
        if (s == null) s = at(o, 1);
        if (s == null) s = at(m, 1);
        if (s != null) return s;
        s = pick(o, c);
        return s != null ? s : pick(m, c);
    }

    static String at(String[] v, int c) {
        return v != null && c >= 0 && c < v.length && v[c] != null && v[c].length() > 0 ? v[c] : null;
    }

    public static String f(String k, Object... a) {
        String base = t(k);
        try { return String.format(base, a); }
        catch (Throwable e) { return base.replaceAll("%(\\d+\\$)?[-#+ 0,(]*\\d*(\\.\\d+)?[a-zA-Z%]", " ").trim(); }
    }

    static {

        p("sd_title", "Smart Downloads", "Unduhan Pintar", "Téléchargements intelligents", "Intelligens letöltések", "スマートダウンロード", "智能下載");
        p("sd_sub", "Intelligent. Efficient. Always with you.", "Cerdas. Efisien. Selalu bersamamu.", "Intelligent. Efficace. Toujours avec vous.", "Intelligens. Hatékony. Mindig veled.", "賢く、効率的に、いつもそばに。", "智能、高效、時刻相伴。");
        p("sd_wifi", "Download only on Wi-Fi", "Unduh hanya lewat Wi-Fi", "Télécharger uniquement en Wi-Fi", "Letöltés csak Wi-Fi-n", "Wi-Fi 接続時のみダウンロード", "只在 Wi-Fi 下載");
        p("sd_auto", "Auto-download songs for offline", "Unduh otomatis lagu untuk offline", "Télécharger auto. les titres hors ligne", "Dalok automatikus letöltése offline", "オフライン用に曲を自動ダウンロード", "自動下載歌曲以供離線收聽");
        p("sd_mode", "Auto-download mode", "Mode unduh otomatis", "Mode de téléchargement auto", "Automatikus letöltési mód", "自動ダウンロードモード", "自動下載模式");
        p("sd_mode_help", "Liked Songs: the songs you liked.\nYour Playlists: songs from the playlists you made.\nYour Taste: songs picked for you from your mixes.",
                "Lagu Disukai: lagu yang kamu sukai.\nPlaylist Kamu: lagu dari playlist buatanmu.\nSelera Kamu: lagu pilihan dari mix kamu.",
                "Titres aimés : les titres que vous aimez.\nVos playlists : les titres de vos playlists.\nVos goûts : des titres choisis dans vos mix.",
                "Kedvelt dalok: az általad kedvelt dalok.\nSaját listák: a saját lejátszási listáid dalai.\nÍzlésed: a mixeidből neked válogatott dalok.",
                "高く評価した曲：あなたが高く評価した曲。\nあなたのプレイリスト：自分で作ったプレイリストの曲。\nあなたの好み：ミックスから選んだ曲。",
                "喜愛的歌曲：你按讚的歌曲。\n你的播放清單：你建立的播放清單中的歌曲。\n你的品味：從你的混音中為你挑選的歌曲。");
        p("sd_liked", "Liked Songs", "Lagu Disukai", "Titres aimés", "Kedvelt dalok", "高く評価した曲", "喜愛的歌曲");
        p("sd_pl", "Your Playlists", "Playlist Kamu", "Vos playlists", "Saját listák", "あなたのプレイリスト", "你的播放清單");
        p("sd_taste", "Your Taste", "Selera Kamu", "Vos goûts", "Ízlésed", "あなたの好み", "你的品味");
        p("sd_addr", "Address Downloaded", "Alamat Unduhan", "Emplacement des téléchargements", "Letöltések helye", "ダウンロード先", "下載位置");
        p("sd_addr_int", "Internal storage", "Penyimpanan Internal", "Stockage interne", "Belső tárhely", "内部ストレージ", "內部儲存空間");
        p("sd_addr_int_p", "Music → NovarioN", "Music → NovarioN", "Music → NovarioN", "Music → NovarioN", "Music → NovarioN", "Music → NovarioN");
        p("sd_addr_app", "App Storage", "Penyimpanan Aplikasi", "Stockage de l'app", "Alkalmazás tárhelye", "アプリ内ストレージ", "應用程式儲存空間");
        p("sd_addr_app_p", "Library → Downloaded", "Perpustakaan → Diunduh", "Bibliothèque → Téléchargés", "Könyvtár → Letöltve", "ライブラリ → ダウンロード済み", "媒體庫 → 已下載");
        p("sd_quality", "Download quality", "Kualitas download", "Qualité de téléchargement", "Letöltési minőség", "ダウンロード品質", "下載品質");
        p("sd_quality_d", "Used for the next downloads", "Dipakai untuk unduhan berikutnya", "Utilisée pour les prochains téléchargements", "A következő letöltésekhez", "次のダウンロードに使用", "用於下一次下載");
        p("sd_quality_note", "Medium AAC ~128 kbps · High Opus ~160 kbps · Ultra/Extreme Hi-Res/Impossible Master download the best YouTube file available (can be the same as High); real hi-res/master is a playback source when found. If that format is missing, the closest one is downloaded.",
                "Medium AAC ~128 kbps · High Opus ~160 kbps · Ultra/Extreme Hi-Res/Impossible Master mengunduh file YouTube terbaik yang tersedia (bisa sama dengan High); hi-res/master asli adalah sumber pemutaran bila ditemukan. Bila format itu tidak ada, yang terdekat yang diunduh.",
                "Medium AAC ~128 kbps · High Opus ~160 kbps · Ultra/Extreme Hi-Res/Impossible Master téléchargent le meilleur fichier YouTube disponible (peut être identique à High) ; le vrai hi-res/master est une source de lecture si trouvé. Si ce format manque, le plus proche est téléchargé.",
                "Medium AAC ~128 kbps · High Opus ~160 kbps · Ultra/Extreme Hi-Res/Impossible Master a legjobb elérhető YouTube-fájlt tölti le (lehet ugyanaz, mint a High); a valódi hi-res/master lejátszási forrás, ha van. Ha az a formátum hiányzik, a legközelebbi töltődik le.",
                "Medium AAC 約128 kbps · High Opus 約160 kbps · Ultra/Extreme Hi-Res/Impossible Master は利用可能な最高の YouTube ファイルをダウンロードします（High と同じ場合があります）。本物の hi-res／マスターは見つかった場合の再生ソースです。その形式がない場合は最も近い形式をダウンロードします。",
                "Medium AAC 約 128 kbps · High Opus 約 160 kbps · Ultra/Extreme Hi-Res/Impossible Master 下載最佳可用 YouTube 檔案（可能與 High 相同）；真正的 hi-res／母帶是找到時的播放來源。若沒有該格式，會下載最接近的格式。");
        p("sd_how", "How Much", "Berapa Banyak", "Combien", "Mennyit", "曲数", "數量");
        p("sd_songs", "%d songs", "%d lagu", "%d titres", "%d dal", "%d 曲", "%d 首歌曲");
        p("sd_how_sub", "Songs to keep offline (1–300)", "Lagu yang disimpan offline (1–300)", "Titres à garder hors ligne (1–300)", "Offline tárolt dalok (1–300)", "オフラインに保存する曲（1〜300）", "離線保存的歌曲（1–300）");
        p("sd_ready", "%1$d of %2$d ready offline", "%1$d dari %2$d siap offline", "%1$d sur %2$d prêts hors ligne", "%2$d dalból %1$d elérhető offline", "%2$d 曲中 %1$d 曲がオフライン再生可能", "%2$d 首中已有 %1$d 首可離線播放");
        p("sd_note", "Smart Downloads will run in the background while you enjoy your music.", "Unduhan Pintar berjalan di latar belakang selagi kamu menikmati musik.", "Les téléchargements intelligents s'exécutent en arrière-plan pendant que vous écoutez votre musique.", "Az intelligens letöltések a háttérben futnak, amíg a zenédet élvezed.", "スマートダウンロードは、音楽を楽しんでいる間にバックグラウンドで動作します。", "智能下載會在你享受音樂時於背景運行。");
        p("sd_cancel", "CANCEL", "BATAL", "ANNULER", "MÉGSE", "キャンセル", "取消");
        p("sd_save", "SAVE", "SIMPAN", "ENREGISTRER", "MENTÉS", "保存", "儲存");
        p("sd_started", "Smart Downloads started", "Unduhan Pintar dimulai", "Téléchargements intelligents lancés", "Az intelligens letöltések elindultak", "スマートダウンロードを開始しました", "智能下載已開始");
        p("sd_saved", "Smart Downloads saved", "Unduhan Pintar disimpan", "Téléchargements intelligents enregistrés", "Intelligens letöltések mentve", "スマートダウンロードを保存しました", "已儲存智能下載設定");
        p("sd_waitwifi", "Saved. Downloads will start when you're on Wi-Fi", "Tersimpan. Unduhan mulai saat tersambung Wi-Fi", "Enregistré. Les téléchargements démarreront en Wi-Fi", "Mentve. A letöltés Wi-Fi-n indul el", "保存しました。Wi-Fi 接続時にダウンロードを開始します", "已儲存。連上 Wi-Fi 後開始下載");
        p("sd_stopped", "Smart Downloads stopped", "Unduhan Pintar dihentikan", "Téléchargements intelligents arrêtés", "Intelligens letöltések leállítva", "スマートダウンロードを停止しました", "智能下載已停止");
        p("sd_noutil", "Open the app once so downloads can start", "Buka aplikasi sekali agar unduhan bisa dimulai", "Ouvrez l'app une fois pour lancer les téléchargements", "Nyisd meg egyszer az alkalmazást a letöltéshez", "ダウンロードを開始するにはアプリを一度開いてください", "請先開啟應用程式一次以開始下載");
        p("sd_perm", "Allow storage access to save songs to Music → NovarioN", "Izinkan akses penyimpanan untuk menyimpan lagu ke Music → NovarioN", "Autorisez l'accès au stockage pour enregistrer dans Music → NovarioN", "Engedélyezd a tárhely-hozzáférést a Music → NovarioN mentéshez", "Music → NovarioN に保存するにはストレージへのアクセスを許可してください", "請允許存取儲存空間以儲存到 Music → NovarioN");
        p("sd_entry_sub", "Auto-download songs for offline listening", "Unduh lagu otomatis untuk didengar offline", "Téléchargez auto. vos titres pour l'écoute hors ligne", "Dalok automatikus letöltése offline hallgatáshoz", "オフラインで聴けるように曲を自動ダウンロード", "自動下載歌曲以便離線收聽");
        p("sd_on", "On", "Aktif", "Activé", "Be", "オン", "開啟");
        p("sd_off", "Off", "Nonaktif", "Désactivé", "Ki", "オフ", "關閉");
        p("sd_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");


        p("tm_tabs", "Contrast tabs", "Warna tab berbeda", "Onglets contrastés", "Kontrasztos fülek", "タブを目立たせる", "對比色分頁");
        p("tm_tabs_sub", "Cards, tiles and the bottom bar get their own colour so they stand out from the background",
                "Kartu, menu, dan bilah bawah memakai warna sendiri supaya tidak menyatu dengan latar",
                "Les cartes, tuiles et la barre du bas ont leur propre couleur pour ressortir du fond",
                "A kártyák, csempék és az alsó sáv saját színt kapnak, hogy elváljanak a háttértől",
                "カード・タイル・下部バーに専用の色を付けて背景から際立たせます",
                "卡片、方塊和底部列使用獨立顏色，與背景清楚區分");

        p("hm_trend", "Trending in %s", "Lagi tren di %s", "Tendances en %s", "Felkapott: %s", "%sで急上昇", "%s熱潮");
        p("hm_artists", "Top artists in %s", "Artis teratas di %s", "Artistes populaires en %s", "Top előadók: %s", "%sの人気アーティスト", "%s熱門歌手");
        p("hm_new", "New in %s", "Baru di %s", "Nouveautés en %s", "Új: %s", "%sの新着", "%s新歌");
        p("hm_songs", "Songs popular in %s", "Lagu populer di %s", "Titres populaires en %s", "Népszerű dalok: %s", "%sで人気の曲", "%s熱門歌曲");
        p("hm_morning", "Morning in %s", "Pagi ala %s", "Matin à la %s", "Reggel: %s", "%sの朝", "%s早晨");
        p("hm_evening", "Evening in %s", "Sore ala %s", "Soirée à la %s", "Este: %s", "%sの夕方", "%s傍晚");
        p("hm_night", "Late night in %s", "Malam ala %s", "Nuit à la %s", "Késő este: %s", "%sの夜", "%s深夜");
        p("hm_chill", "Chill in %s", "Santai ala %s", "Détente à la %s", "Chill: %s", "%sでチル", "%s放鬆");
        p("hm_party", "Party in %s", "Pesta ala %s", "Fête à la %s", "Buli: %s", "%sでパーティー", "%s派對");
        p("hm_classic", "Classics from %s", "Klasik dari %s", "Classiques de %s", "Klasszikusok: %s", "%sの名曲", "%s經典");
        p("tm_head", "Theme Mode", "Mode Tema", "Mode du thème", "Téma mód", "テーマモード", "主題模式");
        p("tm_white", "White", "Putih", "Blanc", "Fehér", "ホワイト", "白色");
        p("tm_black", "Black", "Hitam", "Noir", "Fekete", "ブラック", "黑色");
        p("tm_cream", "Cream", "Krem", "Crème", "Krém", "クリーム", "奶油色");
        p("tm_frost", "Blue Frost", "Blue Frost", "Bleu givré", "Jégkék", "ブルーフロスト", "冰霜藍");
        p("tm_teal", "Dark teal", "Biru tua kehijauan", "Bleu canard foncé", "Sötét pávakék", "ダークティール", "深藍綠");
        p("tm_gallery", "From gallery", "Pilih dari galeri", "Depuis la galerie", "Galériából", "ギャラリーから", "從相簿選擇");
        p("tm_hex", "Color code", "Atur kode warna", "Code couleur", "Színkód", "カラーコード", "色碼");
        p("tm_hex_title", "Enter a color code", "Masukkan kode warna", "Saisissez un code couleur", "Add meg a színkódot", "カラーコードを入力", "輸入色碼");
        p("tm_hex_bad", "Invalid color code. Use #RRGGBB", "Kode warna tidak valid. Pakai #RRGGBB", "Code couleur invalide. Utilisez #RRGGBB", "Érvénytelen színkód. Használd: #RRGGBB", "無効なカラーコードです。#RRGGBB 形式で入力してください", "色碼無效，請使用 #RRGGBB");
        p("tm_ok", "OK", "OK", "OK", "OK", "OK", "確定");
        p("tm_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        p("tm_pick_new", "Choose a photo", "Pilih foto", "Choisir une photo", "Fotó kiválasztása", "写真を選ぶ", "選擇相片");
        p("tm_pick_def", "Use the NovarioN photo", "Pakai foto NovarioN", "Utiliser la photo NovarioN", "A NovarioN fotó használata", "NovarioN の写真を使う", "使用 NovarioN 相片");
        p("tm_working", "Applying theme…", "Menerapkan tema…", "Application du thème…", "Téma alkalmazása…", "テーマを適用中…", "正在套用主題…");

        p("th145_live_head", "Live Themes", "Tema Hidup", "Thèmes animés", "Élő témák", "ライブテーマ", "動態主題");
        p("th145_live_sub", "Animated backgrounds that loop seamlessly", "Latar bergerak yang berulang tanpa jeda", "Fonds animés en boucle continue", "Folyamatosan ismétlődő animált hátterek", "途切れずにループするアニメーション背景", "無縫循環的動態背景");
        p("th145_alam", "Nature", "Alam", "Nature", "Természet", "自然", "大自然");
        p("th145_space", "Stars & Asteroids", "Bintang-bintang & Asteroid", "Étoiles et astéroïdes", "Csillagok és aszteroidák", "星と小惑星", "星星與小行星");
        p("th145_aurora", "Aurora", "Aurora", "Aurore", "Sarki fény", "オーロラ", "極光");
        p("th145_pick_media", "Choose a photo or video", "Pilih foto atau video", "Choisir une photo ou une vidéo", "Fotó vagy videó kiválasztása", "写真または動画を選ぶ", "選擇相片或影片");
        p("pal_head", "Color Palette", "Palet Warna", "Palette de couleurs", "Színpaletta", "カラーパレット", "調色盤");
        p("pal_dyn", "Dynamic", "Dinamis", "Dynamique", "Dinamikus", "ダイナミック", "動態");
        p("pal_def", "Default", "Bawaan", "Par défaut", "Alapértelmezett", "デフォルト", "預設");
        p("pal_gold", "Starlight Gold", "Emas Cahaya Bintang", "Or stellaire", "Csillagfény arany", "スターライトゴールド", "星光金");
        p("pal_ghost", "Ghost Purple", "Ungu Hantu", "Violet spectral", "Szellemlila", "ゴーストパープル", "幽靈紫");
        p("pal_rose", "Rosewood", "Kayu Mawar", "Bois de rose", "Rózsafa", "ローズウッド", "玫瑰木");
        p("pal_mint", "Cyber Mint", "Mint Siber", "Menthe cyber", "Kibermenta", "サイバーミント", "賽博薄荷");
        p("pal_slate", "Slate Mist", "Kabut Batu", "Brume ardoise", "Palaköd", "スレートミスト", "石板霧");


        p("wl_head", "Make room for your sound.", "Beri ruang untuk suaramu.", "Faites de la place à votre son.", "Adj teret a hangzásodnak.", "あなたのサウンドに、居場所を。", "為你的聲音騰出空間。");
        p("wl_hl", "sound.", "suaramu.", "son.", "hangzásodnak.", "サウンド", "聲音");
        p("wl_sub", "Songs, stories and moments worth replaying.", "Lagu, cerita, dan momen yang layak diputar ulang.", "Des chansons, des histoires et des moments à réécouter.", "Dalok, történetek és pillanatok, amelyeket érdemes újrajátszani.", "何度でも聴きたい、曲と物語と瞬間を。", "值得一再重溫的歌曲、故事與時刻。");
        p("wl_f1", "Lyrics in sync", "Lirik tersinkron", "Paroles synchronisées", "Szinkronizált dalszöveg", "同期する歌詞", "同步歌詞");
        p("wl_f2", "Listen together", "Dengar bersama", "Écouter ensemble", "Közös hallgatás", "一緒に聴く", "一起聽");
        p("wl_f3", "Take music offline", "Bawa musik offline", "Musique hors ligne", "Zene offline is", "音楽をオフラインで", "離線帶著音樂走");
        p("wl_start", "Start listening", "Mulai mendengarkan", "Commencer l'écoute", "Hallgatás indítása", "聴きはじめる", "開始收聽");
        p("wl_connect", "Connect YouTube Music", "Hubungkan YouTube Music", "Connecter YouTube Music", "YouTube Music csatlakoztatása", "YouTube Music に接続", "連結 YouTube Music");
        p("wl_later", "You can connect later", "Kamu bisa menghubungkannya nanti", "Vous pourrez vous connecter plus tard", "Később is csatlakoztathatod", "あとで接続することもできます", "你可以稍後再連結");


        p("w_idle", "Nothing playing", "Tidak ada yang diputar", "Aucune lecture", "Nincs lejátszás", "再生していません", "未有播放");
        p("w_tap", "Tap to open NovarioN", "Ketuk untuk membuka NovarioN", "Touchez pour ouvrir NovarioN", "Koppints a NovarioN megnyitásához", "タップしてNovarioNを開く", "輕觸以開啟 NovarioN");
        p("hm_top", "Popular in %s", "Populer di %s", "Populaire en %s", "Népszerű: %s", "%sで人気", "%s熱門");
        p("ly_section", "Songs matching lyrics", "Lagu yang cocok dengan lirik", "Titres correspondant aux paroles", "Dalszövegnek megfelelő dalok", "歌詞に一致する曲", "歌詞相符的歌曲");
        p("ly_searching", "Searching lyrics…", "Mencari lirik…", "Recherche dans les paroles…", "Keresés a dalszövegekben…", "歌詞を検索中…", "正在搜尋歌詞…");
        p("ly_none", "No songs found with these lyrics", "Tidak ada lagu dengan lirik ini", "Aucun titre trouvé avec ces paroles", "Nincs dal ezzel a szöveggel", "この歌詞の曲は見つかりませんでした", "找不到含有這些歌詞的歌曲");
        p("ly_nomatch", "No match by sound", "Tidak ditemukan lewat suara", "Aucune correspondance sonore", "Hang alapján nincs találat", "音声では見つかりませんでした", "無法透過聲音辨識");
        p("ly_hint", "Singing or humming? Sing a few words of the song and NovarioN will search the lyrics.", "Bernyanyi atau bersenandung? Nyanyikan beberapa kata dari lagunya, NovarioN akan mencari liriknya.", "Vous chantez ou fredonnez ? Chantez quelques mots et NovarioN cherchera les paroles.", "Énekelsz vagy dúdolsz? Énekelj el néhány szót, és a NovarioN megkeresi a dalszöveget.", "歌ったりハミングしたりしていますか？歌詞を少し歌うと、NovarioN が歌詞から探します。", "在唱歌或哼歌嗎？唱出幾句歌詞，NovarioN 會為你搜尋歌詞。");
        p("ly_btn", "Sing the lyrics", "Nyanyikan liriknya", "Chanter les paroles", "Énekeld el a szöveget", "歌詞を歌う", "唱出歌詞");
        p("ly_listening", "Listening… sing the words clearly", "Mendengarkan… nyanyikan kata-katanya dengan jelas", "J'écoute… chantez les mots clairement", "Figyelek… énekeld tisztán a szavakat", "聞いています… 歌詞をはっきり歌ってください", "聆聽中… 請清楚唱出歌詞");
        p("ly_heard", "Heard: “%s”", "Terdengar: “%s”", "Entendu : « %s »", "Hallott: „%s”", "聞き取り：「%s」", "聽到：「%s」");
        p("ly_noheard", "Couldn't catch any words. Try again a bit louder", "Tidak ada kata yang tertangkap. Coba lagi sedikit lebih keras", "Aucun mot compris. Réessayez un peu plus fort", "Nem sikerült szavakat felismerni. Próbáld újra hangosabban", "言葉を聞き取れませんでした。もう少し大きな声で試してください", "聽不清楚歌詞，請再大聲一點試試");
        p("ly_stt_na", "Speech recognition isn't available on this device", "Pengenalan suara tidak tersedia di perangkat ini", "La reconnaissance vocale n'est pas disponible sur cet appareil", "A beszédfelismerés nem érhető el ezen az eszközön", "この端末では音声認識を利用できません", "此裝置無法使用語音辨識");
        p("ly_retry", "Try again", "Coba lagi", "Réessayer", "Próbáld újra", "もう一度", "再試一次");
        p("ly_mic", "Microphone permission is needed", "Izin mikrofon diperlukan", "L'autorisation du micro est nécessaire", "Mikrofon-engedély szükséges", "マイクの許可が必要です", "需要麥克風權限");
    }
}
