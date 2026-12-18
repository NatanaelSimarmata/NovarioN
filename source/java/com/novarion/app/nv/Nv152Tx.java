package com.novarion.app.nv;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/**
 * NovarioN 1.23 vc23 worker "tx" (item C8): full translation audit.
 *
 * (1) Overrides: Nv105T.o(key, en, id, fr, hu, ja, zh) wins over the owning class's own p(); a null column falls
 *     through to the p() value (so other workers' later en/id edits still show where only fr/hu/ja/zh are fixed here).
 * (2) New tx152_* keys for hard-coded literals (unowned files use them directly; owners swap the literal for t(key)).
 * (3) res(name) / str(id): app-language string resources. NvCtx.ctx() is the Application context, which keeps the
 *     SYSTEM locale (only MainActivity is wrapped by NovarionLocale.wrap), so res strings read from nv code showed the
 *     wrong language whenever the app language differs from the phone language (Runtutan & Pencapaian screen, 1.23 C8).
 * (4) ui(literal): original-app Compose literals wrapped by patch152_tx.py.
 * Never translated: Ultimate Supporter, White Holes, NovarioN, Dol by Amura.
 */
public final class Nv152Tx {
    private Nv152Tx() {}

    static void o(String k, String en, String id, String fr, String hu, String ja, String zh) { Nv105T.o(k, en, id, fr, hu, ja, zh); }

    static {
        try { ov(); } catch (Throwable ignored) {}
        try { keys(); } catch (Throwable ignored) {}
    }

    // ================================================================== (1) overrides of existing keys
    static void ov() {
        // ---- Nv137Di: 3-argument p(k,en,id) wrapper left fr/hu/ja/zh empty (showed English)
        o("di137_desc", null, null,
                "Une petite île près de la caméra affiche le titre en cours de lecture pendant que NovarioN tourne en arrière-plan.",
                "Egy kis sziget a kamera mellett, amely mutatja az éppen szóló dalt, miközben a NovarioN a háttérben fut.",
                "NovarioN がバックグラウンドで動作している間、カメラの横の小さなアイランドに再生中の曲を表示します。",
                "NovarioN 在背景運行時，鏡頭旁的小島會顯示正在播放的歌曲。");
        o("di137_how", null, null,
                "Toucher : ouvrir les commandes  •  Maintenir ou balayer vers le haut : masquer jusqu’au titre suivant  •  Masquée automatiquement quand une autre appli est en plein écran.",
                "Koppintás: vezérlők megnyitása  •  Nyomva tartás vagy felfelé húzás: elrejtés a következő dalig  •  Automatikusan elrejtve, ha egy másik alkalmazás teljes képernyős.",
                "タップ：コントロールを開く  •  長押しまたは上にスワイプ：次の曲まで非表示  •  他のアプリが全画面のときは自動的に非表示になります。",
                "輕按：開啟控制  •  長按或向上掃：隱藏至下一首歌  •  其他應用程式全螢幕時會自動隱藏。");
        o("di137_on", null, null, "Activé", "Be", "オン", "開啟");
        o("di137_off", null, null, "Désactivé", "Ki", "オフ", "關閉");
        o("di137_need", null, null, "Autorisation requise", "Engedély szükséges", "許可が必要です", "需要權限");
        o("di137_vpos", null, null, "Position verticale", "Függőleges helyzet", "縦の位置", "垂直位置");
        o("di137_hpos", null, null, "Position horizontale", "Vízszintes helyzet", "横の位置", "水平位置");
        o("di137_live", null, null,
                "Déplacez un curseur pour voir la position en direct sur votre écran.",
                "Mozgass egy csúszkát, és élőben látod a helyzetét a képernyőn.",
                "スライダーを動かすと、画面上で位置をリアルタイムに確認できます。",
                "移動滑桿即可在螢幕上即時查看位置。");
        o("di137_done", null, null, "Terminé", "Kész", "完了", "完成");
        o("di137_perm_t", null, null,
                "Autoriser « Superposition sur d’autres applis »",
                "„Megjelenítés más alkalmazások felett” engedélyezése",
                "「他のアプリの上に重ねて表示」を許可",
                "允許「在其他應用程式上層顯示」");
        o("di137_perm_b", null, null,
                "Pour que Dynamic Island puisse s’afficher par-dessus les autres applis, NovarioN a besoin de l’autorisation « Superposition sur d’autres applis ». Elle sert uniquement à afficher la petite île avec le titre en cours de lecture — NovarioN ne lit ni votre écran ni les autres applis.\n\nSur la page suivante, trouvez NovarioN, activez l’autorisation, puis revenez ici.",
                "Ahhoz, hogy a Dynamic Island más alkalmazások felett is megjelenhessen, a NovarioN-nak szüksége van a „Megjelenítés más alkalmazások felett” engedélyre. Csak az éppen szóló dalt mutató kis sziget megjelenítésére használja — a NovarioN nem olvassa a képernyődet és más alkalmazásokat.\n\nA következő oldalon keresd meg a NovarioN-t, kapcsold be az engedélyt, majd gyere vissza ide.",
                "Dynamic Island を他のアプリの上に表示するには、NovarioN に「他のアプリの上に重ねて表示」の許可が必要です。この許可は再生中の曲を表示する小さなアイランドを描くためだけに使われ、NovarioN が画面や他のアプリの内容を読み取ることはありません。\n\n次のページで NovarioN を探して許可をオンにし、この画面に戻ってください。",
                "為了讓 Dynamic Island 可以顯示在其他應用程式上層，NovarioN 需要「在其他應用程式上層顯示」權限。此權限只用於顯示正在播放歌曲的小島 —— NovarioN 不會讀取你的螢幕或其他應用程式。\n\n在下一頁找到 NovarioN 並開啟權限，然後返回這裡。");
        o("di137_perm_go", null, null, "Ouvrir les paramètres", "Beállítások megnyitása", "設定を開く", "開啟設定");
        o("di137_cancel", null, null, "Annuler", "Mégse", "キャンセル", "取消");
        o("di137_ok_on", null, null, "Dynamic Island est activé", "A Dynamic Island bekapcsolva", "Dynamic Island をオンにしました", "Dynamic Island 已開啟");
        o("di137_no_perm", null, null,
                "Autorisation pas encore accordée — Dynamic Island reste désactivé",
                "Az engedély még nincs megadva — a Dynamic Island kikapcsolva marad",
                "まだ許可されていません — Dynamic Island はオフのままです",
                "尚未授予權限 —— Dynamic Island 保持關閉");
        o("di137_hidden", null, null, "Masquée jusqu’au titre suivant", "Elrejtve a következő dalig", "次の曲まで非表示", "已隱藏至下一首歌");
        o("di137_fail", null, null,
                "Impossible d’ouvrir la page d’autorisation sur ce téléphone",
                "Az engedélyoldal nem nyitható meg ezen a telefonon",
                "このスマホでは許可ページを開けません",
                "無法在此手機開啟權限頁面");
        // en said "Pengaturan" (Indonesian) inside the English text
        o("di138_noact", "Dynamic Island can't open: the app screen was not found. Close and reopen Settings.", null,
                "Impossible d’ouvrir Dynamic Island : l’écran de l’appli est introuvable. Fermez puis rouvrez les Paramètres.",
                "A Dynamic Island nem nyitható meg: az alkalmazás képernyője nem található. Zárd be, majd nyisd meg újra a Beállításokat.",
                "Dynamic Island を開けません：アプリの画面が見つかりません。設定を閉じてからもう一度開いてください。",
                "無法開啟 Dynamic Island：找不到應用程式畫面。請關閉後重新開啟設定。");
        o("di138_err", null, null, "Impossible d’ouvrir Dynamic Island : ", "A Dynamic Island nem nyitható meg: ",
                "Dynamic Island を開けません：", "無法開啟 Dynamic Island：");

        // ---- feature names that were Indonesian in every language (guest lock messages, Beranda title)
        o("gs137_chat", "Chats", "Obrolan", "Discussions", "Csevegések", "チャット", "傾偈");                       // = ch113_title
        o("gs137_lt", "Listen Together", "Dengar Bersama", "Écouter ensemble", "Közös hallgatás", "一緒に聴く", "一起聽"); // = pm119_lt
        o("gs139_proj", "Create project", "Buat Proyek", "Créer un projet", "Projekt létrehozása", "プロジェクトを作成", "建立專案"); // = pj122_card
        o("gs139_recap", "Yearly Recap", "Recap Tahunan", "Récap annuel", "Éves összegzés", "年間 Recap", "年度回顧");  // = rc137_stats_t
        o("gs139_streak", "Streak & Achievements", "Runtutan & Pencapaian", "Série et succès", "Sorozat és eredmények", "連続記録と実績", "連續紀錄與成就");
        o("hm139_title", "Streak & Achievements", "Runtutan & Pencapaian", "Série et succès", "Sorozat és eredmények", "連続記録と実績", "連續紀錄與成就");
        o("pf134_award", "Use award photo (White Holes)", "Pasang Penghargaan (White Holes)", "Utiliser la photo de récompense (White Holes)",
                "Díjfotó használata (White Holes)", "受賞写真を使う（White Holes）", "使用獎勵頭像（White Holes）");   // pairs with pf134_award_off

        // ---- Indonesian "runtutan" wording / English column in Indonesian
        o("ak112_streak", null, "Runtutan", null, null, null, null);
        o("rc137_streak", "Streak", null, null, null, null, null);

        // ---- untranslated columns
        o("lb110_pod", null, null, null, null, null, "播客");
        o("relax", null, null, "Détente", null, null, null);
        o("ed138_t_tpl", null, null, null, "Sablon", "テンプレート", "範本");   // = sn132_style (fr keeps "Template" like sn132_style / vt152_*)
        o("pj122_pv", null, null, null, "Sablon", "テンプレート", "範本");
        o("br_chart_sub", null, null, "Classements Deezer", "Deezer-listák", "Deezer チャート", "Deezer 排行榜");
        o("usb151_driver", null, null, "Pilote NovarioN", "NovarioN-illesztőprogram", "NovarioN ドライバー", "NovarioN 驅動程式");
        o("di137_title", null, null, "Dynamic Island", "Dynamic Island", "Dynamic Island", "Dynamic Island");   // 250: proper name, same in all languages
    }

    // ================================================================== (2) new keys for hard-coded literals
    static void keys() {
        // Nv139Home fallbacks (res strings are used first)
        o("tx152_longest", "Longest", "Terpanjang", "Record", "Leghosszabb", "最長", "最長");
        o("tx152_total", "Total days", "Total hari", "Total de jours", "Összes nap", "合計日数", "總日數");
        o("tx152_recov", "Recoveries", "Pemulihan", "Récupérations", "Helyreállítások", "復活", "恢復次數");
        o("tx152_share", "Share streak", "Bagikan runtutan", "Partager la série", "Sorozat megosztása", "連続記録を共有", "分享連續紀錄");
        o("tx152_failed", "Failed", "Gagal", "Échec", "Sikertelen", "失敗しました", "失敗");
        // Nv144Lc (Licences & credits) Indonesian labels
        o("tx152_lc_local", "Local music", "Musik lokal", "Musique locale", "Helyi zene", "ローカル音楽", "本機音樂");
        o("tx152_lc_poster", "Song poster", "Poster lagu", "Affiche de titre", "Dalposzter", "曲のポスター", "歌曲海報");
        o("tx152_lc_font", "Lyrics fonts", "Font lirik", "Polices des paroles", "Dalszöveg-betűtípusok", "歌詞フォント", "歌詞字型");
        o("tx152_lc_water", "Water reflection", "Pantulan air", "Reflet dans l’eau", "Víztükröződés", "水面の反射", "水面倒影");
        o("tx152_lc_ai", "AI pack (optional)", "Paket AI (opsional)", "Pack IA (facultatif)", "AI-csomag (opcionális)", "AI パック（任意）", "AI 套件（選用）");
        // Nv120* content descriptions (TalkBack)
        o("tx152_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
        o("tx152_back", "Back", "Kembali", "Retour", "Vissza", "戻る", "返回");
        o("tx152_more", "More", "Lainnya", "Plus", "Továbbiak", "その他", "更多");
        o("tx152_menu", "Menu", "Menu", "Menu", "Menü", "メニュー", "選單");
        // Nv116 / Nv144FxDlg suggested playlist name "Impor <date>"
        o("tx152_imp", "Import", "Impor", "Importation", "Importálás", "インポート", "匯入");
        // original-app Compose literals (patch152_tx.py -> ui())
        o("tx152_ui_lt", "Listening Together", "Mendengarkan bersama", "Écoute en commun", "Közös hallgatás folyamatban", "一緒に聴いています", "正在一起聽");
        o("tx152_ui_lth", "Hosting Listen Together", "Memandu Dengar Bersama", "Vous animez Écouter ensemble", "Közös hallgatás vezetése", "一緒に聴くをホスト中", "正在主持一起聽");
        o("tx152_ui_norec", "No recognition history", "Belum ada riwayat pengenalan lagu", "Aucun historique de reconnaissance", "Nincs felismerési előzmény", "認識履歴はありません", "未有識別紀錄");
        o("tx152_ui_preview", "Preview", "Pratinjau", "Aperçu", "Előnézet", "プレビュー", "預覽");

        // ---- keys for OWNERS (listed in NOTES-152-tx.md; owner swaps the literal for t(key))
        // set: Nv119Menu ST_S sound-style subtexts (style NAMES stay English in every language)
        o("tx152_st_s0", "The song as it is", "Lagu apa adanya", "Le titre tel quel", "A dal eredeti formájában", "曲そのままの音", "歌曲原本的聲音");
        o("tx152_st_s1", "Much faster and higher, 1.4x", "Jauh lebih cepat dan tinggi, 1.4x", "Beaucoup plus rapide et aigu, 1.4x", "Sokkal gyorsabb és magasabb, 1.4x", "ずっと速く高く、1.4x", "快得多、高得多，1.4x");
        o("tx152_st_s2", "Much slower and deeper, 0.8x", "Jauh lebih lambat dan dalam, 0.8x", "Beaucoup plus lent et grave, 0.8x", "Sokkal lassabb és mélyebb, 0.8x", "ずっと遅く低く、0.8x", "慢得多、低沉得多，0.8x");
        o("tx152_st_s3", "Warm and mellow, a little slower, with a light echo", "Hangat dan lembut, sedikit lebih lambat, dengan gema ringan",
                "Chaud et doux, un peu plus lent, avec un léger écho", "Meleg és lágy, kicsit lassabb, enyhe visszhanggal",
                "温かくまろやか、少しゆっくりで軽いエコー付き", "溫暖柔和，稍慢，帶輕微回音");
        o("tx152_st_s4", "The sound circles around your head. Best with headphones", "Suara berputar mengelilingi kepalamu. Paling bagus dengan headphone",
                "Le son tourne autour de votre tête. Idéal avec un casque", "A hang körbejárja a fejed. Fejhallgatóval a legjobb",
                "音が頭の周りを回ります。ヘッドホン推奨", "聲音環繞你的頭部轉動。最適合配戴耳機");
        o("tx152_st_s5", "The echo of a big hall", "Gema aula yang besar", "L’écho d’une grande salle", "Egy nagy terem visszhangja", "大ホールの響き", "大禮堂的回音");
        o("tx152_st_s6", "Heavy, punchy low-end that shakes", "Bass berat dan bertenaga yang menggetarkan", "Des basses lourdes et percutantes qui font vibrer",
                "Nehéz, ütős mélyek, amelyek megremegtetnek", "重く迫力のある、揺さぶる低音", "厚重有力、震撼的低音");
        o("tx152_st_s7", "Muffled and distant, like playing from another room", "Teredam dan jauh, seperti diputar dari ruangan lain",
                "Étouffé et lointain, comme joué dans une autre pièce", "Tompa és távoli, mintha egy másik szobából szólna",
                "こもって遠く、別の部屋で鳴っているような音", "沉悶而遙遠，彷彿從另一個房間傳來");
        o("tx152_st_s8", "Warm retro tone with a soft classic crackle", "Nada retro hangat dengan derak klasik yang lembut",
                "Un son rétro chaleureux avec un léger crépitement classique", "Meleg retró hangzás finom, klasszikus sercegéssel",
                "柔らかなクラシックノイズ入りの温かいレトロな音", "溫暖復古音色，帶柔和的經典沙沙聲");
        o("tx152_st_s9", "Crisp and clear singing, softer background music", "Vokal jernih dan jelas, musik latar lebih lembut",
                "Voix nette et claire, musique de fond plus douce", "Tiszta, érthető ének, halkabb háttérzene",
                "歌声はくっきりクリアに、伴奏は控えめに", "歌聲清脆清晰，背景音樂較柔和");

        // yt (Nv140*): Indonesian errors / labels
        o("tx152_yt_corrupt", "Downloaded file is damaged, try again", "File unduhan rusak, coba lagi", "Le fichier téléchargé est endommagé, réessayez",
                "A letöltött fájl sérült, próbáld újra", "ダウンロードしたファイルが破損しています。もう一度お試しください", "下載的檔案已損壞，請再試一次");
        o("tx152_yt_mux2k", "This phone can't merge 2K (WebM). Choose 1080p.", "HP ini tidak bisa menggabungkan 2K (WebM). Pilih 1080p.",
                "Ce téléphone ne peut pas assembler la 2K (WebM). Choisissez 1080p.", "Ez a telefon nem tudja összefűzni a 2K-t (WebM). Válaszd az 1080p-t.",
                "このスマホでは 2K（WebM）を結合できません。1080p を選んでください。", "此手機無法合併 2K（WebM）。請選擇 1080p。");
        o("tx152_yt_muxno", "This phone can't merge this video", "HP ini tidak bisa menggabungkan video ini", "Ce téléphone ne peut pas assembler cette vidéo",
                "Ez a telefon nem tudja összefűzni ezt a videót", "このスマホではこの動画を結合できません", "此手機無法合併這段影片");
        o("tx152_yt_cancel", "Cancelled", "Dibatalkan", "Annulé", "Megszakítva", "キャンセルしました", "已取消");
        o("tx152_yt_muxfail", "Couldn't merge video + audio", "Gagal menggabungkan video + audio", "Impossible d’assembler la vidéo et l’audio",
                "Nem sikerült összefűzni a videót és a hangot", "動画と音声を結合できませんでした", "無法合併影片與音訊");
        o("tx152_yt_srv", "YouTube server is not responding (%1$s)", "Server YouTube tidak merespons (%1$s)", "Le serveur YouTube ne répond pas (%1$s)",
                "A YouTube szervere nem válaszol (%1$s)", "YouTube サーバーが応答しません（%1$s）", "YouTube 伺服器沒有回應（%1$s）");
        o("tx152_yt_livedl", "Live streams can't be downloaded", "Siaran langsung tidak bisa diunduh", "Les diffusions en direct ne peuvent pas être téléchargées",
                "Élő közvetítés nem tölthető le", "ライブ配信はダウンロードできません", "直播無法下載");
        o("tx152_yt_nonet", "No internet connection", "Tidak ada koneksi internet", "Aucune connexion Internet", "Nincs internetkapcsolat", "インターネットに接続されていません", "沒有網絡連線");
        o("tx152_yt_dlrule", "Video can't be downloaded: %1$s", "Video tidak bisa diunduh: %1$s", "Impossible de télécharger la vidéo : %1$s",
                "A videó nem tölthető le: %1$s", "動画をダウンロードできません：%1$s", "無法下載影片：%1$s");
        o("tx152_yt_dlrestr", "This video can't be downloaded (age-restricted, members-only, or restricted by YouTube)",
                "Video ini tidak bisa diunduh (dibatasi usia, khusus member, atau dibatasi YouTube)",
                "Impossible de télécharger cette vidéo (limite d’âge, réservée aux membres ou restreinte par YouTube)",
                "Ez a videó nem tölthető le (korhatáros, csak tagoknak szól, vagy a YouTube korlátozza)",
                "この動画はダウンロードできません（年齢制限、メンバー限定、または YouTube による制限）",
                "無法下載此影片（年齡限制、會員專屬或受 YouTube 限制）");
        o("tx152_yt_refused", "YouTube refused the download (%1$s). Try again later.", "YouTube menolak unduhan (%1$s). Coba lagi nanti.",
                "YouTube a refusé le téléchargement (%1$s). Réessayez plus tard.", "A YouTube elutasította a letöltést (%1$s). Próbáld újra később.",
                "YouTube がダウンロードを拒否しました（%1$s）。後でもう一度お試しください。", "YouTube 拒絕了下載（%1$s）。請稍後再試。");
        o("tx152_yt_qgone", "This quality is no longer available", "Kualitas ini tidak tersedia lagi", "Cette qualité n’est plus disponible",
                "Ez a minőség már nem érhető el", "この画質は利用できなくなりました", "此畫質已不再提供");
        o("tx152_yt_lost", "Connection lost while downloading", "Koneksi terputus saat mengunduh", "Connexion perdue pendant le téléchargement",
                "A kapcsolat megszakadt letöltés közben", "ダウンロード中に接続が切れました", "下載期間連線中斷");
        o("tx152_yt_incomplete", "File is incomplete, try again", "File tidak lengkap, coba lagi", "Fichier incomplet, réessayez",
                "A fájl hiányos, próbáld újra", "ファイルが不完全です。もう一度お試しください", "檔案不完整，請再試一次");
        o("tx152_yt_chatend", "Chat ended", "Chat berakhir", "Chat terminé", "A chat véget ért", "チャットは終了しました", "聊天室已結束");
        o("tx152_yt_justnow", "just now", "baru saja", "à l’instant", "épp most", "たった今", "剛剛");
        o("tx152_yt_live_no", "This live can't be played", "Live ini tidak bisa diputar", "Ce direct ne peut pas être lu",
                "Ez az élő adás nem játszható le", "このライブは再生できません", "無法播放此直播");
        o("tx152_yt_fmt", "Video format not available", "Format video tidak tersedia", "Format vidéo indisponible",
                "A videóformátum nem érhető el", "動画の形式が利用できません", "沒有可用的影片格式");
        o("tx152_yt_file_no", "Video file can't be played", "File video tidak bisa diputar", "Le fichier vidéo ne peut pas être lu",
                "A videófájl nem játszható le", "動画ファイルを再生できません", "無法播放影片檔案");
        o("tx152_yt_vid_no", "Video can't be played", "Video tidak bisa diputar", "La vidéo ne peut pas être lue",
                "A videó nem játszható le", "動画を再生できません", "無法播放影片");
        o("tx152_yt_load", "Couldn't load the video", "Gagal memuat video", "Impossible de charger la vidéo",
                "Nem sikerült betölteni a videót", "動画を読み込めませんでした", "無法載入影片");
        o("tx152_yt_retry", "Video failed to play. Try again.", "Video gagal diputar. Coba lagi.", "La lecture de la vidéo a échoué. Réessayez.",
                "Nem sikerült lejátszani a videót. Próbáld újra.", "動画を再生できませんでした。もう一度お試しください。", "影片播放失敗。請再試一次。");
        o("tx152_yt_live_fail", "Live failed to play", "Live gagal diputar", "La lecture du direct a échoué",
                "Nem sikerült lejátszani az élő adást", "ライブを再生できませんでした", "直播播放失敗");
        o("tx152_yt_live_retry", "Live failed to play. Try again.", "Live gagal diputar. Coba lagi.", "La lecture du direct a échoué. Réessayez.",
                "Nem sikerült lejátszani az élő adást. Próbáld újra.", "ライブを再生できませんでした。もう一度お試しください。", "直播播放失敗。請再試一次。");
        o("tx152_yt_invalid", "Invalid video", "Video tidak valid", "Vidéo non valide", "Érvénytelen videó", "無効な動画です", "影片無效");
        o("tx152_yt_notapp", "This video can't be played in NovarioN", "Video ini tidak bisa diputar di NovarioN", "Cette vidéo ne peut pas être lue dans NovarioN",
                "Ez a videó nem játszható le a NovarioN-ban", "この動画は NovarioN では再生できません", "此影片無法在 NovarioN 播放");
        o("tx152_yt_connfail", "Couldn't connect to YouTube. Check your internet.", "Gagal terhubung ke YouTube. Periksa internet.",
                "Impossible de se connecter à YouTube. Vérifiez votre connexion.", "Nem sikerült csatlakozni a YouTube-hoz. Ellenőrizd az internetet.",
                "YouTube に接続できませんでした。インターネット接続を確認してください。", "無法連線至 YouTube。請檢查網絡。");
        o("tx152_yt_verify", "YouTube is asking for verification. Try again in a moment.", "YouTube meminta verifikasi. Coba lagi sebentar lagi.",
                "YouTube demande une vérification. Réessayez dans un instant.", "A YouTube ellenőrzést kér. Próbáld újra egy kicsit később.",
                "YouTube が確認を求めています。しばらくしてからもう一度お試しください。", "YouTube 要求驗證。請稍後再試。");
        o("tx152_yt_livesoon", "Live hasn't started yet", "Live belum dimulai", "Le direct n’a pas encore commencé",
                "Az élő adás még nem kezdődött el", "ライブはまだ始まっていません", "直播尚未開始");
        o("tx152_yt_this_no", "This video can't be played", "Video ini tidak bisa diputar", "Cette vidéo ne peut pas être lue",
                "Ez a videó nem játszható le", "この動画は再生できません", "無法播放此影片");
        o("tx152_yt_fwd", "+%1$d seconds", "+%1$d detik", "+%1$d secondes", "+%1$d másodperc", "+%1$d 秒", "+%1$d 秒");
        o("tx152_yt_bwd", "-%1$d seconds", "-%1$d detik", "-%1$d secondes", "-%1$d másodperc", "-%1$d 秒", "-%1$d 秒");
        o("tx152_yt_qload", "Couldn't load video qualities", "Gagal memuat kualitas video", "Impossible de charger les qualités vidéo",
                "Nem sikerült betölteni a videóminőségeket", "画質を読み込めませんでした", "無法載入影片畫質");
        o("tx152_yt_connbad", "Connection problem, try again", "Koneksi bermasalah, coba lagi", "Problème de connexion, réessayez",
                "Kapcsolati hiba, próbáld újra", "接続に問題があります。もう一度お試しください", "連線有問題，請再試一次");
        o("tx152_yt_qnone", "No downloadable quality for this video", "Tidak ada kualitas yang bisa diunduh untuk video ini",
                "Aucune qualité téléchargeable pour cette vidéo", "Ehhez a videóhoz nincs letölthető minőség",
                "この動画にはダウンロードできる画質がありません", "此影片沒有可下載的畫質");
        o("tx152_yt_qinvalid", "Invalid quality", "Kualitas tidak valid", "Qualité non valide", "Érvénytelen minőség", "無効な画質です", "畫質無效");
        o("tx152_yt_filenf", "File not found", "File tidak ditemukan", "Fichier introuvable", "A fájl nem található", "ファイルが見つかりません", "找不到檔案");
        o("tx152_yt_unsub_q", "Unsubscribe from %1$s?", "Berhenti subscribe dari %1$s?", "Se désabonner de %1$s ?", "Leiratkozol erről: %1$s?",
                "%1$s のチャンネル登録を解除しますか？", "要取消訂閱 %1$s 嗎？");
        o("tx152_yt_this_ch", "this channel", "channel ini", "cette chaîne", "ez a csatorna", "このチャンネル", "此頻道");
        // 250 (1.33B): keys that live only in the smali NvText table; mirrored here so a
        // NvText.t miss can delegate to Nv105T.t (patch250.py) and still show real text
        // in all 7 languages instead of the raw key. Texts copied from NvText.smali.
        o("artist_fail_m", "YouTube Music did not return this artist's page (the saved artist ID may be invalid, or there is no connection).", "YouTube Music tidak mengirim halaman artis ini (ID artis yang tersimpan mungkin tidak valid, atau tidak ada koneksi).", "YouTube Music n'a pas renvoyé la page de cet artiste (l'ID enregistré est peut-être invalide, ou pas de connexion).", "A YouTube Music nem küldte el ennek az előadónak az oldalát (a mentett azonosító hibás lehet, vagy nincs kapcsolat).", "YouTube Music からこのアーティストのページが返されませんでした（保存された ID が無効か、接続がありません）。", "YouTube Music 未傳回此藝人的頁面（已儲存的藝人 ID 可能無效，或沒有網路連線）。");
        o("artist_fail_t", "Artist page could not be loaded", "Halaman artis tidak bisa dimuat", "Impossible de charger la page de l'artiste", "Az előadó oldala nem tölthető be", "アーティストページを読み込めません", "無法載入藝人頁面");
        o("dl_paused", "Paused", "Dijeda", "En pause", "Szüneteltetve", "一時停止中", "已暫停");
        o("dl_usermob", "Paused: mobile data (Wi-Fi only is on)", "Dijeda: data seluler (hanya Wi-Fi aktif)", "En pause : données mobiles (Wi-Fi uniquement)", "Szünetel: mobilnet (csak Wi-Fi)", "一時停止：モバイルデータ（Wi-Fi のみ）", "已暫停：流動數據（僅限 Wi-Fi）");
        o("eq_note", "Uses NovarioN's own equalizer engine. Bass Boost and Virtualizer at 0% leave the sound untouched; a soft limiter keeps loud parts clean.", "Memakai mesin equalizer NovarioN sendiri. Bass Boost dan Virtualizer di 0% tidak mengubah suara; pembatas halus menjaga bagian keras tetap jernih.", "Utilise le moteur d'égaliseur de NovarioN. Bass Boost et Virtualizer à 0 % ne modifient pas le son ; un limiteur doux garde les passages forts propres.", "A NovarioN saját hangszínszabályzóját használja. 0%-on a Bass Boost és a Virtualizer nem változtat a hangon; egy lágy limiter tisztán tartja a hangos részeket.", "NovarioN 独自のイコライザーエンジンを使用します。Bass Boost と Virtualizer が 0% のときは音を変えません。ソフトリミッターが大きな音を歪ませません。", "使用 NovarioN 自己的等化器引擎。Bass Boost 和 Virtualizer 為 0% 時不改變聲音；柔和限幅器讓大聲的部分保持清晰。");
        o("eq_wait", "Start playing a song once, then try again", "Putar lagu sekali dulu, lalu coba lagi", "Lancez d'abord un titre, puis réessayez", "Előbb indíts el egy dalt, majd próbáld újra", "一度曲を再生してからもう一度お試しください", "請先播放一首歌，再試一次");
        o("imp_fail", "Import failed. Please try again.", "Impor gagal. Coba lagi.", "Échec de l'importation. Réessayez.", "Az importálás sikertelen. Próbáld újra.", "インポートに失敗しました。もう一度お試しください。", "匯入失敗，請再試一次。");
        o("snd_boost", "Extra boost", "Dorongan tambahan", "Amplification supplémentaire", "Extra erősítés", "追加ブースト", "額外增強");
        o("snd_mute", "Mute", "Bisu", "Muet", "Némítás", "ミュート", "靜音");
        o("snd_note", "Only changes NovarioN's sound, not your phone volume. Above 100% a soft limiter keeps loud parts clean.", "Hanya mengubah suara NovarioN, bukan volume HP. Di atas 100% pembatas halus menjaga bagian keras tetap jernih.", "Ne modifie que le son de NovarioN, pas le volume du téléphone. Au-delà de 100 %, un limiteur doux garde les passages forts nets.", "Csak a NovarioN hangját módosítja, a telefon hangerejét nem. 100% felett egy lágy limiter tisztán tartja a hangos részeket.", "NovarioN の音だけを変更し、端末の音量は変えません。100% を超えるとソフトリミッターが大きな音をクリアに保ちます。", "只改變 NovarioN 的聲音，不影響手機音量。超過 100% 時，柔和限幅器會保持大聲部分清晰。");
        o("snd_tab_eq", "Equalizer", "Equalizer", "Égaliseur", "Hangszínszabályzó", "イコライザー", "等化器");
        o("snd_tab_vol", "Volume", "Volume", "Volume", "Hangerő", "音量", "音量");
        o("snd_title", "Sound Volume & Equalizer", "Volume Suara & Equalizer", "Volume sonore et égaliseur", "Hangerő és hangszínszabályzó", "音量とイコライザー", "音量與等化器");
        o("snd_volume", "NovarioN volume", "Volume NovarioN", "Volume de NovarioN", "NovarioN hangereje", "NovarioN の音量", "NovarioN 音量");
        o("eq_p_bass", "Bass", "Bass", "Basses", "Basszus", "低音", "重低音");
        o("eq_p_classic", "Classical", "Klasik", "Classique", "Klasszikus", "クラシック", "古典");
        o("eq_p_concert", "Concert", "Konser", "Concert", "Koncert", "コンサート", "演唱會");
        o("eq_p_custom", "Custom", "Kustom", "Personnalisé", "Egyéni", "カスタム", "自訂");
        o("eq_p_dangdut", "Dangdut", "Dangdut", "Dangdut", "Dangdut", "ダンドゥット", "Dangdut");
        o("eq_p_flat", "Flat", "Datar", "Plat", "Egyenes", "フラット", "平直");
        o("eq_p_jazz", "Jazz", "Jazz", "Jazz", "Jazz", "ジャズ", "爵士");
        o("eq_p_pop", "Pop", "Pop", "Pop", "Pop", "ポップ", "流行");
        o("eq_p_rock", "Rock", "Rock", "Rock", "Rock", "ロック", "搖滾");
        o("eq_p_room", "Room", "Ruangan", "Salle", "Szoba", "ルーム", "室內");
        o("eq_p_vocal", "Vocal", "Vokal", "Voix", "Ének", "ボーカル", "人聲");
    }

    // ================================================================== (3) app-language resources
    static volatile Context LCTX;
    static volatile String LCTX_LANG;

    /** Application context re-configured to the APP language (falls back to the plain context). */
    public static Context lctx() {
        Context base = null;
        try { base = NvCtx.ctx(); } catch (Throwable ignored) {}
        if (base == null) return null;
        String pref = null;
        try { pref = NvPrefs.string(base, "appLanguage"); } catch (Throwable ignored) {}
        String key = pref == null ? "" : pref;
        Context c = LCTX;
        if (c != null && key.equals(LCTX_LANG)) return c;
        try {
            Locale loc = com.metrolist.music.utils.NovarionLocale.appLocale(pref);
            Configuration cf = new Configuration(base.getResources().getConfiguration());
            cf.setLocale(loc);
            c = base.createConfigurationContext(cf);
        } catch (Throwable t) { c = base; }
        LCTX = c; LCTX_LANG = key;
        return c;
    }

    // r19-perf: resource ids never change at runtime; getIdentifier is a
    // reflective-style lookup and res() is reached from per-frame draw code
    // (Vinyl mode pill labels). Cache name -> id; the string value itself
    // is still fetched per call, so language switches stay exact.
    static final java.util.concurrent.ConcurrentHashMap<String, Integer> RES_IDS =
            new java.util.concurrent.ConcurrentHashMap<String, Integer>();

    /** String resource by name in the app language; null when missing. */
    public static String res(String name) {
        try {
            Context c = lctx();
            if (c == null) return null;
            Integer cached = RES_IDS.get(name);
            int id;
            if (cached != null) id = cached.intValue();
            else {
                id = c.getResources().getIdentifier(name, "string", c.getPackageName());
                RES_IDS.put(name, Integer.valueOf(id));
            }
            return id == 0 ? null : c.getString(id);
        } catch (Throwable t) { return null; }
    }

    /** String resource by id in the app language; null on error. */
    public static String str(int id) {
        try { Context c = lctx(); return c == null ? null : c.getString(id); } catch (Throwable t) { return null; }
    }

    /** res(name), else t(fallbackKey). */
    public static String res(String name, String fallbackKey) {
        String s = res(name);
        return s == null || s.length() == 0 ? Nv105T.t(fallbackKey) : s;
    }

    // ================================================================== (4) Compose literals (patch152_tx.py)
    public static String ui(String s) {
        if (s == null) return null;
        try {
            String k;
            switch (s) {
                case "Listening Together": k = "tx152_ui_lt"; break;
                case "Hosting Listen Together": k = "tx152_ui_lth"; break;
                case "No recognition history": k = "tx152_ui_norec"; break;
                case "Preview": k = "tx152_ui_preview"; break;
                case "Failed": k = "tx152_failed"; break;
                default: return s;
            }
            String r = Nv105T.t(k);
            return r == null || r.equals(k) ? s : r;
        } catch (Throwable t) { return s; }
    }

    /** Nv144Lc credit labels: the Indonesian words inside the fixed credit lines, in the app language. */
    public static String lc(String s) {
        if (s == null) return null;
        try {
            return s.replace("Musik lokal", Nv105T.t("tx152_lc_local"))
                    .replace("Poster lagu", Nv105T.t("tx152_lc_poster"))
                    .replace("Font lirik", Nv105T.t("tx152_lc_font"))
                    .replace("Pantulan air", Nv105T.t("tx152_lc_water"))
                    .replace("Paket AI (opsional)", Nv105T.t("tx152_lc_ai"));
        } catch (Throwable t) { return s; }
    }
}
