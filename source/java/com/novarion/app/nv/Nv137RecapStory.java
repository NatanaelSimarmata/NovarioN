package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.DateFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * NovarioN 1.00 vc37 task 4: the Recap story (full-screen dialog, Canvas pages, tap left/right, hold = pause,
 * auto-advance) + summary card saved to Pictures/NovarioN (MediaStore, no new permission) / shared via FileProvider.
 * Own NovarioN concept: "Kisah Kosmos" — every listener gets a cosmic "karakter" (8 own titles) from their habits.
 */
public final class Nv137RecapStory {
    private Nv137RecapStory() {}

    static final String TAG = NvCtx.TAG;
    static String t(String k) { return Nv105T.t(k); }

    static {
        Nv105T.p("rc137_loading", "Gathering your stars…", "Mengumpulkan bintang-bintangmu…", "Nous rassemblons vos étoiles…", "Csillagaid összegyűjtése…", "あなたの星を集めています…", "正在收集你的星星…");
        Nv105T.p("rc137_empty", "No listening history this year yet.\nPlay some music and come back later.", "Belum ada riwayat dengar tahun ini.\nPutar musik dulu, lalu kembali lagi nanti.", "Pas encore d’historique cette année.\nÉcoutez de la musique et revenez plus tard.", "Idén még nincs hallgatási előzmény.\nHallgass zenét, és nézz vissza később.", "今年の再生履歴はまだありません。\n音楽を聴いてからまた来てください。", "今年還沒有收聽紀錄。\n先聽些音樂，稍後再回來。");
        Nv105T.p("rc137_intro_sub", "Your cosmic music story · %1$s", "Kisah kosmos musikmu · %1$s", "Votre histoire musicale cosmique · %1$s", "Kozmikus zenei történeted · %1$s", "あなたの宇宙の音楽ストーリー · %1$s", "你的宇宙音樂故事 · %1$s");
        Nv105T.p("rc137_tap", "Tap to continue · hold to pause", "Ketuk untuk lanjut · tahan untuk jeda", "Touchez pour continuer · maintenez pour pause", "Koppints a folytatáshoz · tartsd a szünethez", "タップで次へ · 長押しで一時停止", "輕觸繼續 · 按住暫停");
        Nv105T.p("rc137_min_head", "This year you listened for", "Tahun ini kamu mendengarkan", "Cette année, vous avez écouté", "Idén ennyit hallgattál", "今年あなたが聴いた時間", "今年你收聽了");
        Nv105T.p("rc137_minutes", "minutes", "menit", "minutes", "perc", "分", "分鐘");
        Nv105T.p("rc137_min_sub", "≈ %1$s hours · %2$d active days · %3$d songs", "≈ %1$s jam · %2$d hari aktif · %3$d lagu", "≈ %1$s heures · %2$d jours actifs · %3$d titres", "≈ %1$s óra · %2$d aktív nap · %3$d dal", "約 %1$s 時間 · %2$d 日 · %3$d 曲", "≈ %1$s 小時 · %2$d 個活躍日 · %3$d 首歌");
        Nv105T.p("rc137_songs", "Your top 5 songs", "5 Lagu Teratasmu", "Vos 5 titres préférés", "A top 5 dalod", "あなたのトップ5曲", "你的前 5 首歌");
        Nv105T.p("rc137_artists", "Your top 5 artists", "5 Artis Teratasmu", "Vos 5 artistes préférés", "A top 5 előadód", "あなたのトップ5アーティスト", "你的前 5 位藝人");
        Nv105T.p("rc137_min_n", "%1$s min", "%1$s mnt", "%1$s min", "%1$s perc", "%1$s 分", "%1$s 分鐘");
        Nv105T.p("rc137_genre", "Your top genre", "Genre teratasmu", "Votre genre préféré", "Kedvenc műfajod", "トップジャンル", "你的首選曲風");
        Nv105T.p("rc137_month", "Your brightest month", "Bulan paling bersinar", "Votre mois le plus lumineux", "A legfényesebb hónapod", "いちばん輝いた月", "你最閃耀的月份");
        Nv105T.p("rc137_streak", "Runtutan", "Runtutan", "Série", "Sorozat", "連続記録", "連續紀錄");
        Nv105T.p("rc137_longest", "Longest run this year", "Runtutan terpanjang tahun ini", "Plus longue série cette année", "Idei leghosszabb sorozat", "今年の最長連続記録", "今年最長連續紀錄");
        Nv105T.p("rc137_days", "%1$d days", "%1$d hari", "%1$d jours", "%1$d nap", "%1$d 日", "%1$d 天");
        Nv105T.p("rc137_cur", "Current flame: %1$s · %2$d days", "Api saat ini: %1$s · %2$d hari", "Flamme actuelle : %1$s · %2$d jours", "Jelenlegi láng: %1$s · %2$d nap", "現在の炎: %1$s · %2$d 日", "目前火焰：%1$s · %2$d 天");
        Nv105T.p("rc137_nocur", "No flame burning right now — light it again today!", "Belum ada api menyala saat ini — nyalakan lagi hari ini!", "Aucune flamme en ce moment — rallumez-la aujourd’hui !", "Most nem ég láng — gyújtsd meg ma újra!", "いまは炎がありません。今日また灯そう！", "目前沒有火焰——今天再點燃它吧！");
        Nv105T.p("rc137_kar_head", "Your cosmic character", "Karakter kosmosmu", "Votre personnage cosmique", "Kozmikus karaktered", "あなたの宇宙キャラクター", "你的宇宙角色");
        Nv105T.p("rc137_sum", "My NovarioN %1$d", "NovarioN-ku %1$d", "Mon NovarioN %1$d", "Az én NovarioN-om %1$d", "私の NovarioN %1$d", "我的 NovarioN %1$d");
        Nv105T.p("rc137_s_min", "Minutes", "Menit", "Minutes", "Perc", "分", "分鐘");
        Nv105T.p("rc137_s_song", "Top song", "Lagu teratas", "Titre n° 1", "Top dal", "トップ曲", "首選歌曲");
        Nv105T.p("rc137_s_artist", "Top artist", "Artis teratas", "Artiste n° 1", "Top előadó", "トップアーティスト", "首選藝人");
        Nv105T.p("rc137_s_month", "Brightest month", "Bulan tersinar", "Mois le plus lumineux", "Legfényesebb hónap", "輝いた月", "最閃耀月份");
        Nv105T.p("rc137_s_run", "Longest run", "Runtutan terpanjang", "Plus longue série", "Leghosszabb sorozat", "最長連続", "最長連續");
        Nv105T.p("rc137_s_kar", "Character", "Karakter", "Personnage", "Karakter", "キャラクター", "角色");
        Nv105T.p("rc137_save", "Save", "Simpan", "Enregistrer", "Mentés", "保存", "儲存");
        Nv105T.p("rc137_share", "Share", "Bagikan", "Partager", "Megosztás", "共有", "分享");
        Nv105T.p("rc137_saved", "Saved to Pictures/NovarioN", "Tersimpan di Pictures/NovarioN", "Enregistré dans Pictures/NovarioN", "Mentve: Pictures/NovarioN", "Pictures/NovarioN に保存しました", "已儲存到 Pictures/NovarioN");
        Nv105T.p("rc137_fail", "Couldn't create the image", "Gambar gagal dibuat", "Impossible de créer l’image", "Nem sikerült létrehozni a képet", "画像を作成できませんでした", "無法建立圖片");
        Nv105T.p("rc137_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
        Nv105T.p("rc137_pv_badge", "PREVIEW", "PRATINJAU", "APERÇU", "ELŐNÉZET", "プレビュー", "預覽");
        // ---- 1.12 vc49 rc: new pages "Lagu pertama & paling diulang" + "Jam dengarmu"
        Nv105T.p("rc149_first_head", "Your first song of %1$d", "Lagu pertamamu di %1$d", "Votre premier titre de %1$d", "Az első dalod – %1$d", "%1$d年最初の曲", "你 %1$d 年的第一首歌");
        Nv105T.p("rc149_replay_head", "Most replayed in one day", "Paling diulang dalam sehari", "Le plus réécouté en une journée", "Egy nap alatt a legtöbbször", "1日でいちばんリピートした曲", "單日重播最多");
        Nv105T.p("rc149_times", "%1$d×", "%1$d×", "%1$d×", "%1$d×", "%1$d回", "%1$d 次");
        Nv105T.p("rc149_in_day", "plays in one day", "kali dalam sehari", "écoutes en un jour", "lejátszás egy nap alatt", "1日の再生回数", "一天內播放");
        Nv105T.p("rc149_on", "on %1$s", "pada %1$s", "le %1$s", "%1$s", "%1$s", "於 %1$s");
        Nv105T.p("rc149_hours", "Your listening hours", "Jam dengarmu", "Vos heures d’écoute", "Hallgatási óráid", "あなたのリスニング時間", "你的聆聽時段");
        Nv105T.p("rc149_busiest", "busiest hour", "jam tersibuk", "heure la plus active", "legaktívabb óra", "いちばん聴いた時間", "最常聆聽時段");
        Nv105T.p("rc149_p0", "Morning", "Pagi", "Matin", "Reggel", "朝", "早上");
        Nv105T.p("rc149_p1", "Midday", "Siang", "Midi", "Dél", "昼", "中午");
        Nv105T.p("rc149_p2", "Afternoon", "Sore", "Après-midi", "Délután", "夕方", "下午");
        Nv105T.p("rc149_p3", "Night", "Malam", "Soir", "Este", "夜", "晚上");
        Nv105T.p("rc149_most_part", "Most often: %1$s", "Paling sering: %1$s", "Le plus souvent : %1$s", "Leggyakrabban: %1$s", "いちばん多いのは: %1$s", "最常在：%1$s");
        Nv105T.p("rc149_s_hour", "Busiest hour", "Jam tersibuk", "Heure la plus active", "Legaktívabb óra", "よく聴く時間", "最常聆聽時段");
        // ---- karakter (own NovarioN titles)
        Nv105T.p("rk137_n0", "Stardust", "Debu Bintang", "Poussière d’étoiles", "Csillagpor", "星くず", "星塵");
        Nv105T.p("rk137_d0", "Your journey has just begun. Every song you play adds a little more light.", "Perjalananmu baru dimulai. Setiap lagu yang kamu putar menambah sedikit cahaya.", "Votre voyage ne fait que commencer. Chaque titre ajoute un peu de lumière.", "Az utazásod most kezdődött. Minden dal egy kis fényt ad.", "旅は始まったばかり。曲を聴くたびに光が増えていきます。", "你的旅程才剛開始，每首歌都添一點光。");
        Nv105T.p("rk137_n1", "Supernova", "Supernova", "Supernova", "Szupernóva", "スーパーノヴァ", "超新星");
        Nv105T.p("rk137_d1", "You burst with music energy — about %1$d minutes on every active day.", "Kamu meledak dengan energi musik — sekitar %1$d menit di setiap hari aktif.", "Vous débordez d’énergie musicale — environ %1$d minutes par jour actif.", "Csak úgy árad belőled a zene — kb. %1$d perc minden aktív napon.", "音楽のエネルギーが爆発中 — 1日平均約 %1$d 分。", "你充滿音樂能量——每個活躍日約 %1$d 分鐘。");
        Nv105T.p("rk137_n2", "Orbit Keeper", "Penjaga Orbit", "Gardien d’orbite", "Pályaőrző", "オービットキーパー", "軌道守護者");
        Nv105T.p("rk137_d2", "Loyal like a planet: you kept circling one star — %1$s.", "Setia seperti planet: kamu terus mengorbit satu bintang — %1$s.", "Fidèle comme une planète : vous gravitez autour d’une étoile — %1$s.", "Hűséges, mint egy bolygó: egy csillag körül keringtél — %1$s.", "惑星のように一途。ひとつの星を回り続けた — %1$s。", "像行星般忠誠：你一直繞著一顆星——%1$s。");
        Nv105T.p("rk137_n3", "Nebula Explorer", "Penjelajah Nebula", "Explorateur de nébuleuses", "Ködfelfedező", "ネビュラ探検家", "星雲探索者");
        Nv105T.p("rk137_d3", "You roamed far: %1$d different artists this year.", "Kamu menjelajah jauh: %1$d artis berbeda tahun ini.", "Vous avez exploré loin : %1$d artistes différents cette année.", "Messzire jutottál: idén %1$d különböző előadó.", "遠くまで旅した — 今年 %1$d 組のアーティスト。", "你走得很遠：今年 %1$d 位不同藝人。");
        Nv105T.p("rk137_n4", "Midnight Moon", "Bulan Tengah Malam", "Lune de minuit", "Éjféli Hold", "真夜中の月", "午夜之月");
        Nv105T.p("rk137_d4", "Your music glows brightest at night — %1$d%% of it after 22:00.", "Musikmu paling bersinar di malam hari — %1$d%% diputar setelah pukul 22.00.", "Votre musique brille surtout la nuit — %1$d %% après 22 h.", "A zenéd éjjel ragyog a legjobban — %1$d%% 22 óra után.", "夜にいちばん輝く — %1$d%% が22時以降。", "你的音樂在夜裡最閃亮——%1$d%% 在 22:00 後播放。");
        Nv105T.p("rk137_n5", "Dawn Star", "Bintang Fajar", "Étoile de l’aube", "Hajnalcsillag", "暁の星", "黎明之星");
        Nv105T.p("rk137_d5", "You start the day with music — %1$d%% of it before 10:00.", "Kamu memulai hari dengan musik — %1$d%% diputar sebelum pukul 10.00.", "Vous commencez la journée en musique — %1$d %% avant 10 h.", "Zenével kezded a napot — %1$d%% 10 óra előtt.", "音楽で一日を始める — %1$d%% が10時前。", "你用音樂開啟一天——%1$d%% 在 10:00 前播放。");
        Nv105T.p("rk137_n6", "Loyal Constellation", "Rasi Setia", "Constellation fidèle", "Hűséges csillagkép", "誠実な星座", "忠誠星座");
        Nv105T.p("rk137_d6", "Day after day you connected the stars: a %1$d-day run.", "Hari demi hari kamu menyambung bintang: runtutan %1$d hari.", "Jour après jour, vous avez relié les étoiles : %1$d jours d’affilée.", "Napról napra kötötted össze a csillagokat: %1$d napos sorozat.", "毎日星をつないだ — %1$d 日連続。", "日復一日連起星星：連續 %1$d 天。");
        Nv105T.p("rk137_n7", "Echo Comet", "Komet Pengulang", "Comète écho", "Visszhang-üstökös", "エコー彗星", "回聲彗星");
        Nv105T.p("rk137_d7", "One song kept coming back like a comet: %1$s.", "Satu lagu terus kembali seperti komet: %1$s.", "Un titre revenait sans cesse comme une comète : %1$s.", "Egy dal üstökösként tért vissza újra és újra: %1$s.", "彗星のように何度も戻ってきた曲: %1$s。", "有首歌像彗星般一再回來：%1$s。");
        // ---- 302 full annual story
        Nv105T.p("rc302_ready", "Get ready, %1$s", "Siap-siap, %1$s", "Prépare-toi, %1$s", "Készülj, %1$s", "準備はいい？ %1$s", "準備好，%1$s");
        Nv105T.p("rc302_swipe_up", "Tap or swipe to continue", "Ketuk atau geser untuk lanjut", "Touche ou glisse pour continuer", "Koppints vagy húzz a folytatáshoz", "タップかスワイプで次へ", "輕觸或滑動繼續");
        Nv105T.p("rc302_share_story", "Share this story", "Bagikan story ini", "Partager cette story", "Story megosztása", "このストーリーを共有", "分享這個故事");
        Nv105T.p("rc302_first_when", "On %1$s at %2$s, your first song of %3$d", "Pada %1$s jam %2$s, lagu pertamamu di %3$d", "Le %1$s à %2$s, ton premier titre de %3$d", "%1$s, %2$s-kor: az első dalod %3$d-ben", "%1$s %2$s、%3$d年最初の曲", "%1$s %2$s，你 %3$d 年的第一首歌");
        Nv105T.p("rc302_first_delta", "%1$d days %2$d hours into the year", "%1$d hari %2$d jam setelah tahun berganti", "%1$d jours et %2$d h après le Nouvel An", "%1$d nappal és %2$d órával az év kezdete után", "年が明けて %1$d 日 %2$d 時間後", "新年後 %1$d 天 %2$d 小時");
        Nv105T.p("rc302_min_intro", "Music filled a lot of your time this year", "Musik mengisi banyak waktumu tahun ini", "La musique a rempli ton année", "A zene sok idődet kitöltötte idén", "今年、音楽がたくさんの時間を満たした", "今年音樂填滿了你許多時間");
        Nv105T.p("rc302_taste_head", "Your music taste age", "Usia selera musikmu", "L’âge de ton goût musical", "A zenei ízlésed kora", "あなたの音楽の好みの年齢", "你的音樂品味年齡");
        Nv105T.p("rc302_taste_sub", "You mostly listened to music from the %1$ds", "Kamu paling banyak mendengarkan musik era %1$d-an", "Tu écoutes surtout la musique des années %1$d", "Főleg a(z) %1$d-es évek zenéjét hallgattad", "主に %1$d 年代の音楽を聴いていた", "你最常聽 %1$d 年代的音樂");
        Nv105T.p("rc302_taste_note", "From the real release years of the songs you played", "Dari tahun rilis nyata lagu yang kamu putar", "D’après les vraies années de sortie de tes titres", "A hallgatott dalok valódi megjelenési éveiből", "聴いた曲の実際のリリース年から", "依你播放歌曲的真實發行年份");
        Nv105T.p("rc302_genre_head", "Your top genres", "Genre teratasmu", "Tes genres préférés", "Kedvenc műfajaid", "あなたのトップジャンル", "你的首選曲風");
        Nv105T.p("rc302_genre_count", "You explored %1$d genres this year", "Kamu menjelajahi %1$d genre tahun ini", "Tu as exploré %1$d genres cette année", "Idén %1$d műfajt fedeztél fel", "今年 %1$d つのジャンルを探検した", "今年你探索了 %1$d 種曲風");
        Nv105T.p("rc302_genre_tap", "Tap a genre to change the song", "Ketuk genre untuk ganti lagu", "Touche un genre pour changer de titre", "Koppints egy műfajra a dal váltásához", "ジャンルをタップで曲が変わる", "點選曲風切換歌曲");
        Nv105T.p("rc302_genre_src", "Genre data from Deezer", "Data genre dari Deezer", "Genres : données Deezer", "Műfajadat: Deezer", "ジャンルデータ: Deezer", "曲風資料來自 Deezer");
        Nv105T.p("rc302_status_head", "Your music status", "Status musikmu", "Ton statut musical", "Zenei státuszod", "あなたの音楽ステータス", "你的音樂狀態");
        Nv105T.p("rc302_st0", "It's complicated", "Rumit", "C’est compliqué", "Bonyolult", "複雑", "複雜");
        Nv105T.p("rc302_st0_d", "%1$d genres and no single favourite — your taste refuses one label.", "%1$d genre tanpa satu favorit mutlak — seleramu menolak satu label.", "%1$d genres sans favori unique — ton goût refuse une seule étiquette.", "%1$d műfaj, egyetlen abszolút kedvenc nélkül — az ízlésed nem fér egy címkébe.", "%1$d ジャンルで絶対的な一番なし — 好みはひとつのラベルに収まらない。", "%1$d 種曲風、沒有唯一最愛——你的品味拒絕單一標籤。");
        Nv105T.p("rc302_st1", "Loyal", "Setia", "Fidèle", "Hűséges", "一途", "忠誠");
        Nv105T.p("rc302_st1_d", "%1$s takes %2$d%% of your year. One sound, all in.", "%1$s mengambil %2$d%% tahunmu. Satu suara, total.", "%1$s prend %2$d %% de ton année. Un seul son, à fond.", "A(z) %1$s az éved %2$d%%-a. Egy hangzás, teljesen.", "%1$s が今年の %2$d%%。ひとつの音に全振り。", "%1$s 佔了你今年的 %2$d%%。一種聲音，全心投入。");
        Nv105T.p("rc302_st2", "Full of energy", "Penuh energi", "Plein d’énergie", "Tele energiával", "エネルギー全開", "充滿能量");
        Nv105T.p("rc302_st3", "Easy-going", "Santai", "Détendu", "Laza", "のんびり", "輕鬆自在");
        Nv105T.p("rc302_st4", "Soulful", "Syahdu", "Plein d’âme", "Lélekkel teli", "しっとり", "深情");
        Nv105T.p("rc302_st5", "Calm", "Tenang", "Calme", "Nyugodt", "穏やか", "平靜");
        Nv105T.p("rc302_st6", "Cheerful", "Ceria", "Joyeux", "Vidám", "明るい", "開朗");
        Nv105T.p("rc302_st7", "On fire", "Membara", "En feu", "Lángoló", "燃えている", "燃燒中");
        Nv105T.p("rc302_st_mood_d", "Most of your listening felt %1$s this year.", "Sebagian besar dengaranmu terasa %1$s tahun ini.", "La plupart de tes écoutes sonnaient %1$s cette année.", "A hallgatásaid többsége %1$s hangulatú volt idén.", "今年のリスニングはほとんど %1$s な気分だった。", "你今年的聆聽大多帶著%1$s的感覺。");
        Nv105T.p("rc302_st_est_d", "Estimated from your real listening hours and artists.", "Diperkirakan dari jam dengar dan artis nyatamu.", "Estimé d’après tes vraies heures d’écoute et artistes.", "A valódi hallgatási óráidból és előadóidból becsülve.", "実際のリスニング時間とアーティストから推定。", "依你的真實聆聽時段與藝人推估。");
        Nv105T.p("rc302_count_head", "%1$d songs kept you company", "%1$d lagu telah menemanimu", "%1$d titres t’ont accompagné", "%1$d dal kísért végig", "%1$d 曲があなたに寄り添った", "%1$d 首歌陪伴了你");
        Nv105T.p("rc302_count_sub", "But one song stands above the rest. Let the countdown begin.", "Tapi ada satu lagu yang juaranya. Mulai hitung mundur.", "Mais un titre domine. Que le compte à rebours commence.", "De egy dal mind felett áll. Indul a visszaszámlálás.", "でも一曲が頂点に。カウントダウン開始。", "但有一首歌站在頂點。倒數開始。");
        Nv105T.p("rc302_count_tap", "Tap to reveal", "Ketuk untuk membuka", "Touche pour révéler", "Koppints a felfedéshez", "タップで公開", "點選揭曉");
        Nv105T.p("rc302_top1_head", "Your number one song", "Lagu nomor satumu", "Ton titre numéro un", "Az első számú dalod", "あなたのナンバーワン曲", "你的第一名歌曲");
        Nv105T.p("rc302_song_plays", "Played %1$d times this year", "Diputar %1$d kali tahun ini", "Écouté %1$d fois cette année", "Idén %1$d alkalommal szólt", "今年 %1$d 回再生", "今年播放了 %1$d 次");
        Nv105T.p("rc302_song_month", "Brightest in %1$s · first played in %2$s", "Paling sering di %1$s · pertama diputar %2$s", "Surtout en %1$s · première écoute en %2$s", "Legtöbbször: %1$s · először: %2$s", "%1$s に最多 · 初再生は %2$s", "最常在 %1$s · 首次播放於 %2$s");
        Nv105T.p("rc302_pl_head", "All your favourites, one playlist", "Semua favoritmu, satu playlist", "Tous tes favoris, une playlist", "Minden kedvenced, egy lista", "お気に入り全部、ひとつのプレイリストに", "你的所有最愛，一張播放清單");
        Nv105T.p("rc302_pl_name", "Your top songs %1$d", "Lagu teratas kamu %1$d", "Tes titres préférés %1$d", "Top dalaid %1$d", "あなたのトップ曲 %1$d", "你的熱門歌曲 %1$d");
        Nv105T.p("rc302_pl_sub", "%1$d songs, in your real rank order", "%1$d lagu, sesuai urutan peringkat nyatamu", "%1$d titres, dans ton vrai classement", "%1$d dal, a valódi sorrendedben", "%1$d 曲、実際の順位どおり", "%1$d 首歌，依你的真實排名");
        Nv105T.p("rc302_add_coll", "Add to Collection", "Tambah ke Koleksi", "Ajouter à la collection", "Hozzáadás a gyűjteményhez", "コレクションに追加", "加入收藏");
        Nv105T.p("rc302_added", "In your Collection", "Sudah di Koleksimu", "Dans ta collection", "A gyűjteményedben van", "コレクションに入っています", "已在你的收藏中");
        Nv105T.p("rc302_add_fail", "Could not add the playlist", "Playlist gagal ditambahkan", "Impossible d’ajouter la playlist", "Nem sikerült hozzáadni a listát", "プレイリストを追加できませんでした", "無法加入播放清單");
        Nv105T.p("rc302_loc_head", "Your listening location", "Lokasi mendengarkanmu", "Ton lieu d’écoute", "Hallgatási helyed", "あなたのリスニング場所", "你的聆聽地點");
        Nv105T.p("rc302_loc_ticket", "We prepared a ticket to your listening spot", "Kami sudah siapkan tiket ke lokasi dengarmu", "Nous avons préparé un billet pour ton lieu d’écoute", "Jegyet készítettünk a hallgatási helyedre", "リスニング場所へのチケットを用意した", "我們準備了前往你聆聽地點的票");
        Nv105T.p("rc302_loc0", "A boat sailing between islands", "Perahu yang berlayar di antara pulau-pulau", "Un bateau naviguant entre les îles", "Hajó a szigetek között", "島々を渡る船", "在島嶼間航行的船");
        Nv105T.p("rc302_loc0_d", "Because your year leaned relaxed and breezy. Bon voyage.", "Karena tahunmu condong santai dan sepoi-sepoi. Selamat berlayar.", "Parce que ton année penchait détente et brise marine. Bon voyage.", "Mert az éved laza és szellős volt. Jó utat.", "今年はのんびり海風みたいだったから。よい航海を。", "因為你今年偏向輕鬆海風。祝航行愉快。");
        Nv105T.p("rc302_loc1", "A night train through the city", "Kereta malam melintasi kota", "Un train de nuit à travers la ville", "Éjszakai vonat a városon át", "街を走る夜行列車", "穿越城市的夜行列車");
        Nv105T.p("rc302_loc1_d", "Because %1$d%% of your music played after 22:00.", "Karena %1$d%% musikmu diputar setelah pukul 22.00.", "Parce que %1$d %% de ta musique passait après 22 h.", "Mert a zenéd %1$d%%-a 22 óra után szólt.", "音楽の %1$d%% が22時以降に流れていたから。", "因為你 %1$d%% 的音樂在 22:00 後播放。");
        Nv105T.p("rc302_loc2", "Front row at a festival stage", "Baris depan panggung festival", "Au premier rang d’une scène de festival", "Fesztiválszínpad első sora", "フェスステージの最前列", "音樂節舞台前排");
        Nv105T.p("rc302_loc2_d", "Because your year ran loud and full of energy.", "Karena tahunmu berjalan kencang dan penuh energi.", "Parce que ton année a tourné fort et plein d’énergie.", "Mert az éved hangos és energikus volt.", "今年は大音量でエネルギー全開だったから。", "因為你今年又響亮又充滿能量。");
        Nv105T.p("rc302_loc3", "A café while it rains", "Kafe saat hujan turun", "Un café sous la pluie", "Kávézó esőben", "雨の日のカフェ", "下雨時的咖啡館");
        Nv105T.p("rc302_loc3_d", "Because your year leaned soulful and calm.", "Karena tahunmu condong syahdu dan tenang.", "Parce que ton année penchait âme et calme.", "Mert az éved lélekkel teli és nyugodt volt.", "今年はしっとり穏やかだったから。", "因為你今年偏向深情與平靜。");
        Nv105T.p("rc302_loc4", "A bright morning road", "Jalan pagi yang cerah", "Une route matinale lumineuse", "Fényes reggeli út", "明るい朝の道", "明亮的清晨道路");
        Nv105T.p("rc302_loc4_d", "Because your year sounded cheerful and awake.", "Karena tahunmu terdengar ceria dan terjaga.", "Parce que ton année sonnait joyeuse et éveillée.", "Mert az éved vidám és éber volt.", "今年は明るく目覚めた音だったから。", "因為你今年聽起來開朗又清醒。");
        Nv105T.p("rc302_loc5", "A library among the stars", "Perpustakaan di antara bintang", "Une bibliothèque parmi les étoiles", "Könyvtár a csillagok között", "星々の間の図書館", "星辰之間的圖書館");
        Nv105T.p("rc302_loc5_d", "Because no single mood owned your year — it wandered.", "Karena tak ada satu suasana yang menguasai tahunmu — ia berkelana.", "Parce qu’aucune ambiance n’a dominé ton année — elle a erré.", "Mert egyetlen hangulat sem uralta az éved — vándorolt.", "ひとつの気分に支配されず、さまよった年だから。", "因為沒有單一氛圍主宰你今年——它四處漫遊。");
        Nv105T.p("rc302_loc_swipe", "Swipe the card to change the song", "Geser kartu untuk ganti lagu", "Glisse la carte pour changer de titre", "Húzd a kártyát a dal váltásához", "カードをスワイプして曲を変更", "滑動卡片切換歌曲");
        Nv105T.p("rc302_artists_total", "You listened to %1$d artists this year", "Kamu mendengarkan %1$d artis tahun ini", "Tu as écouté %1$d artistes cette année", "Idén %1$d előadót hallgattál", "今年 %1$d 組のアーティストを聴いた", "今年你聽了 %1$d 位藝人");
        Nv105T.p("rc302_pack", "Your Top Artists", "Artis Teratasmu", "Tes artistes préférés", "Top előadóid", "あなたのトップアーティスト", "你的熱門藝人");
        Nv105T.p("rc302_pack_sub", "Collectible card pack · #%1$d–#1", "Paket kartu koleksi · #%1$d–#1", "Paquet de cartes · #%1$d–#1", "Gyűjtőkártya-csomag · #%1$d–#1", "コレクションカードパック · #%1$d–#1", "收藏卡包 · #%1$d–#1");
        Nv105T.p("rc302_card_hint", "Tap the card to flip · swipe for the next", "Ketuk kartu untuk membalik · geser untuk berikutnya", "Touche la carte pour la retourner · glisse pour la suivante", "Koppints a kártyára a fordításhoz · húzz a következőhöz", "カードをタップで裏返し · スワイプで次へ", "點選卡片翻面 · 滑動看下一張");
        Nv105T.p("rc302_card_share", "%1$d%% of your listening", "%1$d%% dari dengaranmu", "%1$d %% de tes écoutes", "A hallgatásaid %1$d%%-a", "リスニングの %1$d%%", "佔你聆聽的 %1$d%%");
        Nv105T.p("rc302_card_first", "First stream", "Stream pertama", "Première écoute", "Első hallgatás", "初再生", "首次播放");
        Nv105T.p("rc302_card_songs", "Songs played", "Lagu diputar", "Titres écoutés", "Hallgatott dalok", "再生した曲", "播放歌曲");
        Nv105T.p("rc302_card_days", "Listening days", "Hari mendengarkan", "Jours d’écoute", "Hallgatási napok", "リスニング日数", "聆聽天數");
        Nv105T.p("rc302_card_strength", "Listening strength", "Kekuatan mendengarkan", "Force d’écoute", "Hallgatási erő", "リスニング強度", "聆聽強度");
        Nv105T.p("rc302_card_top", "Their top song for you", "Lagu teratasnya untukmu", "Son titre n°1 pour toi", "A top dala nálad", "あなたにとっての代表曲", "他對你而言的熱門歌");
        Nv105T.p("rc302_card_min", "%1$s minutes together", "%1$s menit bersama", "%1$s minutes ensemble", "%1$s perc együtt", "一緒に %1$s 分", "一起度過 %1$s 分鐘");
        // ---- 311: panggung lokasi 3D (geser untuk arah pandang) + Jaringan Musikmu
        Nv105T.p("rc311_loc_look", "Drag to look around", "Geser untuk mengubah arah pandang", "Glisse pour regarder autour", "Húzd a körülnézéshez", "ドラッグして見回そう", "拖動環顧四周");
        Nv105T.p("rc311_net_head", "Your Music Network", "Jaringan Musikmu", "Ton réseau musical", "Zenei hálózatod", "あなたの音楽ネットワーク", "你的音樂網絡");
        Nv105T.p("rc311_net_zero", "Friends: %1$d", "Jumlah Teman: %1$d", "Amis : %1$d", "Barátok: %1$d", "友達の数: %1$d", "朋友數量：%1$d");
        Nv105T.p("rc311_net_zero_d", "No sharing activity yet. Send a song clip or a music poster to your friends to see how far your taste spreads.", "Belum ada aktivitas berbagi. Kirim potongan lagu atau poster musik ke temanmu untuk melihat sejauh mana seleramu menyebar.", "Pas encore d’activité de partage. Envoie un extrait de titre ou une affiche musicale à tes amis pour voir jusqu’où ton goût se répand.", "Még nincs megosztási aktivitás. Küldj dalkivágást vagy zenei posztert a barátaidnak, hogy lásd, milyen messzire terjed az ízlésed.", "共有アクティビティはまだありません。曲のクリップや音楽ポスターを友達に送って、あなたの好みがどこまで広がるか見てみましょう。", "還沒有分享活動。把歌曲片段或音樂海報寄給朋友，看看你的品味能傳多遠。");
        Nv105T.p("rc311_net_many", "%1$d Connected Friends", "%1$d Teman Terhubung", "%1$d amis connectés", "%1$d összekapcsolt barát", "つながった友達 %1$d 人", "%1$d 位已連結的朋友");
        Nv105T.p("rc311_net_many_d", "Your music frequency reaches many listeners! Your taste has inspired a wide circle of friends.", "Frekuensi musikmu menjangkau banyak pendengar! Selera pilihanmu telah menginspirasi lingkaran pertemanan yang luas.", "Ta fréquence musicale atteint beaucoup d’auditeurs ! Ton goût a inspiré un large cercle d’amis.", "A zenei frekvenciád sok hallgatóhoz elér! Az ízlésed széles baráti kört inspirált.", "あなたの音楽の周波数は多くのリスナーに届いています！あなたの好みは幅広い友達の輪を刺激しました。", "你的音樂頻率觸及許多聽眾！你的品味激勵了廣大的朋友圈。");
        Nv105T.p("rc311_net_unknown", "Your friend count could not be loaded yet. Check your connection and open the Recap again.", "Jumlah temanmu belum bisa dimuat. Periksa koneksi lalu buka lagi Recap.", "Ton nombre d’amis n’a pas pu être chargé. Vérifie ta connexion et rouvre le récap.", "A barátaid számát még nem sikerült betölteni. Ellenőrizd a kapcsolatot, és nyisd meg újra az összegzést.", "友達の数をまだ読み込めませんでした。接続を確認して Recap を開き直してください。", "還無法載入你的朋友數量。請檢查連線後重新開啟回顧。");
        Nv105T.p("rc302_time_head", "Time machine", "Mesin waktu", "Machine à remonter le temps", "Időgép", "タイムマシン", "時光機");
        Nv105T.p("rc302_time_first", "Your first year", "Tahun pertamamu", "Ta première année", "Az első éved", "あなたの最初の年", "你的第一年");
        Nv105T.p("rc302_time_sub", "%1$s minutes · %2$d plays", "%1$s menit · %2$d kali putar", "%1$s minutes · %2$d écoutes", "%1$s perc · %2$d lejátszás", "%1$s 分 · %2$d 回再生", "%1$s 分鐘 · %2$d 次播放");
        Nv105T.p("rc302_close_head", "Wow, what a year", "Wih, luar biasa tahun ini", "Waouh, quelle année", "Hű, micsoda év", "わあ、すごい一年だった", "哇，真是精彩的一年");
        Nv105T.p("rc302_close_msg", "No artist video here — just NovarioN saying thanks for listening with us, %1$s.", "Tidak ada video artis di sini — hanya NovarioN yang berterima kasih sudah mendengarkan bersama kami, %1$s.", "Pas de vidéo d’artiste ici — juste NovarioN qui te remercie d’écouter avec nous, %1$s.", "Nincs előadói videó — csak a NovarioN köszöni, hogy velünk hallgattál, %1$s.", "アーティスト動画はありません — NovarioN から感謝を込めて、%1$s。", "這裡沒有藝人影片——只有 NovarioN 感謝你與我們一起聆聽，%1$s。");
        Nv105T.p("rc302_sum1", "Your Music This Year", "Musikmu Tahun Ini", "Ta musique cette année", "A zenéd idén", "今年のあなたの音楽", "你今年的音樂");
        Nv105T.p("rc302_sum2", "Your Musical Side", "Sisi Musikal Kamu", "Ton côté musical", "A zenei oldalad", "あなたの音楽的な一面", "你的音樂面");
        Nv105T.p("rc302_sum_swipe", "Swipe for the other card", "Geser untuk kartu lainnya", "Glisse pour l’autre carte", "Húzz a másik kártyáért", "スワイプでもう一枚へ", "滑動查看另一張卡");
        Nv105T.p("rc302_s_genre", "Top genre", "Genre teratas", "Genre n°1", "Top műfaj", "トップジャンル", "首選曲風");
        Nv105T.p("rc302_s_taste", "Taste age", "Usia selera", "Âge du goût", "Ízléskor", "好みの年齢", "品味年齡");
        Nv105T.p("rc302_s_status", "Music status", "Status musik", "Statut musical", "Zenei státusz", "音楽ステータス", "音樂狀態");
        Nv105T.p("rc302_s_loc", "Listening location", "Lokasi mendengarkan", "Lieu d’écoute", "Hallgatási hely", "リスニング場所", "聆聽地點");
        Nv105T.p("rc302_back", "Back", "Kembali", "Retour", "Vissza", "戻る", "返回");
        Nv105T.p("rc302_sound", "Sound", "Suara", "Son", "Hang", "サウンド", "聲音");
    }

    // =================================================================== karakter
    /** palettes: top, bottom, accent */
    static final int[][] KPAL = {   // 302: navy/hitam + Cyber Mint/cyan/icy white, tanpa ungu dominan
            {0xFF050B18, 0xFF0A1F33, 0xFFEAF6FF},   // 0 Debu Bintang
            {0xFF160A06, 0xFF3A1A08, 0xFFFFC35C},   // 1 Supernova
            {0xFF04121F, 0xFF0A2E4A, 0xFF7FE0FF},   // 2 Penjaga Orbit
            {0xFF03140F, 0xFF06302B, 0xFF3DFFC8},   // 3 Penjelajah Nebula
            {0xFF02060F, 0xFF0B1B33, 0xFFDDE6FF},   // 4 Bulan Tengah Malam
            {0xFF120B06, 0xFF33200E, 0xFFFFD27A},   // 5 Bintang Fajar
            {0xFF03140F, 0xFF0A2E2A, 0xFF9FFFE0},   // 6 Rasi Setia
            {0xFF040D1A, 0xFF0E2A4A, 0xFFA6E8FF},   // 7 Komet Pengulang
    };

    static double share(long part, long total) { return total <= 0 ? 0 : part / (double) total; }

    static int pickKarakter(Nv137Recap.Data d) {
        if (d.empty()) return 0;
        long tot = Math.max(1, d.totalMs);
        double avgMin = d.totalMs / 60000.0 / Math.max(1, d.activeDays);
        double night = 0, dawn = 0;
        for (int h = 0; h < 24; h++) {
            if (h >= 22 || h < 4) night += d.hourMs[h];
            if (h >= 4 && h < 10) dawn += d.hourMs[h];
        }
        double[] s = new double[8];
        s[1] = avgMin / 120.0;
        s[2] = d.topArtists.isEmpty() ? 0 : share(d.topArtists.get(0).ms, tot) / 0.35;
        s[3] = d.artists / 60.0;
        s[4] = night / tot / 0.40;
        s[5] = dawn / tot / 0.35;
        s[6] = d.longestRun / 28.0;
        s[7] = d.topSongs.isEmpty() ? 0 : share(d.topSongs.get(0).ms, tot) / 0.15;
        if (d.activeDays < 3) return 0;   // too little data for a habit
        int best = 0; double bv = 1.0;
        for (int i = 1; i < 8; i++) if (s[i] >= bv) { bv = s[i]; best = i; }
        return best;
    }

    static String karDesc(Nv137Recap.Data d) {
        int k = d.karakter;
        long tot = Math.max(1, d.totalMs);
        switch (k) {
            case 1: return Nv105T.f("rk137_d1", (int) Math.round(d.totalMs / 60000.0 / Math.max(1, d.activeDays)));
            case 2: return Nv105T.f("rk137_d2", d.topArtists.isEmpty() ? "" : d.topArtists.get(0).title);
            case 3: return Nv105T.f("rk137_d3", d.artists);
            case 4: { long n = 0; for (int h = 0; h < 24; h++) if (h >= 22 || h < 4) n += d.hourMs[h]; return Nv105T.f("rk137_d4", (int) Math.round(100.0 * n / tot)); }
            case 5: { long n = 0; for (int h = 4; h < 10; h++) n += d.hourMs[h]; return Nv105T.f("rk137_d5", (int) Math.round(100.0 * n / tot)); }
            case 6: return Nv105T.f("rk137_d6", d.longestRun);
            case 7: return Nv105T.f("rk137_d7", d.topSongs.isEmpty() ? "" : d.topSongs.get(0).title);
            default: return t("rk137_d0");
        }
    }

    // =================================================================== show
    static volatile boolean showing;

    static void show(final Activity a, final boolean preview) {
        if (showing || a == null || a.isFinishing()) return;
        showing = true;
        final Dialog dlg = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(0xFF05060C);
        final Story st = new Story(a, preview);
        root.addView(st, new FrameLayout.LayoutParams(-1, -1));
        // 302: no X overlay — the story draws its own top bar (back / now-playing / sound);
        // back on the first page closes the dialog.
        st.onClose = new Runnable() { public void run() { try { dlg.dismiss(); } catch (Throwable ignored) {} } };
        st.onSharePage = new Runnable() { public void run() { export(a, st, true, st.page()); } };
        // summary buttons
        final LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER);
        TextView sv = button(a, t("rc137_save"), false), sh = button(a, t("rc137_share"), true);
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, dp(a, 48), 1f);
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0, dp(a, 48), 1f); b2.leftMargin = dp(a, 12);
        bar.addView(sv, b1); bar.addView(sh, b2);
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        bl.leftMargin = dp(a, 24); bl.rightMargin = dp(a, 24); bl.bottomMargin = dp(a, 28);
        root.addView(bar, bl);
        bar.setVisibility(View.GONE);
        st.onPage = new Runnable() { public void run() { bar.setVisibility(st.isSummary() ? View.VISIBLE : View.GONE); } };
        sv.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { export(a, st, false, Story.P_SUMMARY); } });
        sh.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { export(a, st, true, Story.P_SUMMARY); } });
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface di) { showing = false; st.closed = true; try { Nv149RcMusic.stop(); } catch (Throwable ignored) {} }
        });
        dlg.setContentView(root);
        try {
            Window w = dlg.getWindow();
            if (w != null) { w.setBackgroundDrawable(new ColorDrawable(0xFF05060C)); w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); }
            dlg.show();
        } catch (Throwable e) { showing = false; Log.w(TAG, "137 show", e); return; }
        new Thread(new Runnable() { public void run() {
            Nv137Recap.Data d = null;
            try { d = Nv137Recap.load(); } catch (Throwable e) { Log.w(TAG, "137 load", e); }
            final Nv137Recap.Data fd = d != null ? d : new Nv137Recap.Data();
            if (d == null) fd.year = Nv137Recap.year();
            NvUtil.MAIN.post(new Runnable() { public void run() { st.setData(fd); } });
            // 1.12 vc49 rc: Recap music = Top 1 song of the year, then Top 2, Top 3 … (app's own player; restored on close)
            if (!fd.empty() && !fd.musicIds.isEmpty() && !st.closed) {
                final List<com.metrolist.music.models.MediaMetadata> top = Nv149RcMusic.load(fd.musicIds);
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (st.closed || !showing) return;
                    try { Nv149RcMusic.start(top, Nv105T.f("rc137_title", fd.year)); } catch (Throwable e) { Log.w(TAG, "149 rc music", e); }
                }});
            }
            // covers / artist photos (best effort)
            List<Nv137Recap.Item> all = new ArrayList<Nv137Recap.Item>();
            if (fd.firstSong != null) all.add(fd.firstSong);
            if (fd.replaySong != null) all.add(fd.replaySong);
            all.addAll(fd.topSongs); all.addAll(fd.topArtists); all.addAll(fd.fav);
            for (Nv137Recap.YearStat ys : fd.years) { if (ys.song != null) all.add(ys.song); if (ys.artist != null) all.add(ys.artist); }
            for (Nv137Recap.Item it : all) {
                if (st.closed) return;
                if (it.img == null) try { it.img = img(it.thumb, 360); } catch (Throwable ignored) {}
                st.postInvalidate();
            }
            // 302 phase 2: real genre/release-year (Deezer cache+lookup, capped) — the
            // taste/genre pages join the story when the data is in; nothing is faked meanwhile.
            if (!fd.empty() && !st.closed) {
                try { Nv137Recap.enrich302(fd); } catch (Throwable e) { Log.w(TAG, "302 enrich", e); }
                for (Nv137Recap.Item it : fd.genreSongs)
                    if (it != null && it.img == null && !st.closed)
                        try { it.img = img(it.thumb, 360); } catch (Throwable ignored) {}
                NvUtil.MAIN.post(new Runnable() { public void run() { if (!st.closed) st.refresh302(); } });
            }
        }}, "nv137-recap").start();
    }

    static TextView button(Context c, String s, boolean filled) {
        TextView b = new TextView(c);
        b.setText(s); b.setGravity(Gravity.CENTER); b.setTextSize(15.5f); b.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable g = new Nv225Gd();
        g.setCornerRadius(dp(c, 24));
        if (filled) { g.setColor(0xFFFFFFFF); b.setTextColor(0xFF0B0E24); }
        else { g.setColor(0x33FFFFFF); g.setStroke(Math.max(1, dp(c, 1)), 0x88FFFFFF); b.setTextColor(0xFFFFFFFF); }
        b.setBackground(g);
        return b;
    }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static Bitmap img(String url, int want) {
        if (url == null || url.length() == 0) return null;
        String u = url.replaceAll("=w\\d+-h\\d+", "=w" + want + "-h" + want).replaceAll("=s\\d+", "=s" + want);
        try {
            if (u.startsWith("file://")) return BitmapFactory.decodeFile(Uri.parse(u).getPath());
            if (u.startsWith("/")) return BitmapFactory.decodeFile(u);
            HttpURLConnection k = (HttpURLConnection) new URL(u).openConnection();
            k.setConnectTimeout(8000); k.setReadTimeout(10000);
            InputStream in = k.getInputStream();
            try { return BitmapFactory.decodeStream(in); } finally { try { in.close(); } catch (Throwable ignored) {} k.disconnect(); }
        } catch (Throwable e) { return null; }
    }

    // =================================================================== export (save / share)
    static void export(final Activity a, final Story st, final boolean share, final int pg) {
        if (st.d == null || st.exporting) return;
        st.exporting = true;
        // render on the main thread (shares the Story paints), encode + save off it
        final Bitmap b;
        try {
            int W = 1080, H = 1920;
            b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            st.drawPage(new Canvas(b), W, H, pg, 2500L, true);   // 302: the page the user sees
        } catch (Throwable e) { st.exporting = false; Log.w(TAG, "137 render", e); toast(a, t("rc137_fail")); return; }
        new Thread(new Runnable() { public void run() {
            Uri out = null; File f = null;
            try {
                File dir = new File(a.getCacheDir(), "nv137");
                dir.mkdirs();
                f = new File(dir, "NovarioN-Recap-" + st.d.year + "-" + pg + ".png");
                FileOutputStream o = new FileOutputStream(f);
                try { b.compress(Bitmap.CompressFormat.PNG, 100, o); } finally { o.close(); }
                b.recycle();
                if (share) out = androidx.core.content.FileProvider.getUriForFile(a, f, a.getPackageName() + ".FileProvider");
                else out = Nv131Poster.saveImage(a, f, "NovarioN Recap " + st.d.year, "image/png", ".png");
            } catch (Throwable e) { Log.w(TAG, "137 export", e); out = null; }
            final Uri fu = out;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                st.exporting = false;
                if (fu == null) { toast(a, t("rc137_fail")); return; }
                if (!share) { toast(a, t("rc137_saved")); return; }
                try {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("image/png");
                    i.putExtra(Intent.EXTRA_STREAM, fu);
                    i.putExtra(Intent.EXTRA_TEXT, st.caption(pg));   // 302: real numbers as text too
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    a.startActivity(Intent.createChooser(i, t("rc137_share")));
                } catch (Throwable e) { Log.w(TAG, "137 share", e); toast(a, t("rc137_fail")); }
            }});
        }}, "nv137-export").start();
    }

    static void toast(Context c, String s) { try { android.widget.Toast.makeText(c, s, android.widget.Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {} }

    // =================================================================== story view
    static final class Story extends View {
        static final int P_LOADING = 0, P_EMPTY = 1, P_INTRO = 2, P_MIN = 3, P_SONGS = 4, P_ARTISTS = 5, P_GENRE = 6, P_MONTH = 7, P_STREAK = 8, P_KAR = 9, P_SUMMARY = 10,
                P_FIRST = Nv302RcPure.P_FIRST, P_HOURS = Nv302RcPure.P_HOURS,
                P_TASTE = Nv302RcPure.P_TASTE, P_GENRES = Nv302RcPure.P_GENRE, P_STATUS = Nv302RcPure.P_STATUS,
                P_COUNT = Nv302RcPure.P_COUNT, P_PLAYLIST = Nv302RcPure.P_PLAYLIST, P_LOC = Nv302RcPure.P_LOC,
                P_CARDS = Nv302RcPure.P_CARDS, P_TWIN = Nv302RcPure.P_TWIN, P_TIME = Nv302RcPure.P_TIME,
                P_CLOSE = Nv302RcPure.P_CLOSE;   // 302
        static final long PAGE_MS = 7000;
        final boolean preview;
        Nv137Recap.Data d;
        final List<Integer> pages = new ArrayList<Integer>();
        int idx; long elapsed, last; boolean paused, closed, exporting;
        long downAt; float downX, downY;
        Runnable onPage, onClose, onSharePage;
        // 302 state: motion level + interactive sub-steps + tap targets rebuilt per draw
        final int motion;   // 0 Penuh, 1 Dikurangi, 2 Mati/Efisien (Nv302RcPure.motionLevel)
        int countStep, cardIdx, genreSel, locIdx, yearSel = -1, sumCard, playlistState;   // playlistState 0 add, 1 working, 2 added
        boolean cardBack; long flipAt;
        // 311 lokasi: viewpoint of the 3D stage (-1..1) + the scene rect as last drawn
        // (touch starts inside it -> horizontal drag looks around instead of swiping)
        float locLook, lookStart;
        boolean downInScene, lookMode;
        final RectF locScene = new RectF();
        boolean drawingExport;
        String nowLabelCache; long nowLabelAt;
        final List<RectF> hitR = new ArrayList<RectF>();
        final List<Integer> hitA = new ArrayList<Integer>();
        static final int ACT_SHARE = 1, ACT_BACK = 2, ACT_SOUND = 3, ACT_COUNT = 20, ACT_PL_ADD = 21,
                ACT_CARD_FLIP = 22, ACT_CARD_NEXT = 23, ACT_LOC = 24, ACT_FIRST = 50;
        // genre rows: 10+i · year tabs: 30+i · summary dots: 40+i
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        final float[] sx = new float[110], sy = new float[110], sr = new float[110], sph = new float[110];
        final Locale loc;

        Story(Context c, boolean preview) {
            super(c);
            this.preview = preview;
            pages.add(P_LOADING);
            Random r = new Random(137);
            for (int i = 0; i < sx.length; i++) { sx[i] = r.nextFloat(); sy[i] = r.nextFloat(); sr[i] = 0.4f + r.nextFloat() * 1.4f; sph[i] = r.nextFloat() * 6.28f; }
            Locale l;
            try { String lg = NvCtx.lang(); l = lg == null ? Locale.getDefault() : new Locale(lg.startsWith("in") ? "id" : lg.length() > 2 ? lg.substring(0, 2) : lg); } catch (Throwable e) { l = Locale.getDefault(); }
            loc = l;
            last = SystemClock.uptimeMillis();
            int m = 0;
            try { m = Nv302RcPure.motionLevel(Nv174Ui.motionMode(), Nv157Mode.efisien()); } catch (Throwable ignored) {}
            motion = m;
            setContentDescription(t("rc137_title"));
        }

        void buildPages() {
            pages.clear();
            if (d == null || d.empty()) { pages.add(P_EMPTY); return; }
            int[] tabs = yearTabs();
            pages.addAll(Nv302RcPure.pages(d.firstSong != null, d.tasteAge > 0, d.genres.size() >= 2,
                    !d.topSongs.isEmpty(), d.fav.size() >= 3, !d.topArtists.isEmpty(),
                    Nv302RcPure.timeKnown(tabs, d.year), Nv149RcPure.argMax(d.hourMs) >= 0, d.topMonth >= 0));
        }

        int[] yearTabs() {
            if (d == null) return new int[0];
            int n = d.years.size();
            int[] y = new int[n]; long[] pl = new long[n];
            for (int i = 0; i < n; i++) { y[i] = d.years.get(i).year; pl[i] = d.years.get(i).plays; }
            return Nv302RcPure.yearTabs(y, pl);
        }

        void setData(Nv137Recap.Data data) {
            d = data;
            buildPages();
            idx = 0; elapsed = 0;
            if (onPage != null) onPage.run();
            invalidate();
        }

        /** 302 phase 2 landed (genre/taste): rebuild the page list, stay on the same page. */
        void refresh302() {
            if (d == null) return;
            int cur = page();
            buildPages();
            int at = pages.indexOf(cur);
            idx = at >= 0 ? at : Math.min(idx, pages.size() - 1);
            if (onPage != null) onPage.run();
            invalidate();
        }

        int page() { return pages.get(Math.max(0, Math.min(idx, pages.size() - 1))); }
        boolean isSummary() { return page() == P_SUMMARY; }

        void go(int di) {
            int n = idx + di;
            if (n < 0) n = 0;
            if (n >= pages.size()) n = pages.size() - 1;
            if (n != idx) { idx = n; elapsed = 0; if (onPage != null) onPage.run(); }
            else elapsed = 0;
            invalidate();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downAt = SystemClock.uptimeMillis(); downX = e.getX(); downY = e.getY(); paused = true;
                    // 311: only a drag that STARTS on the location stage may look around;
                    // the song card, taps and page swipes elsewhere keep their meaning.
                    // Motion Mati/Efisien: no look-around, the old swipe stays.
                    downInScene = page() == P_LOC && Nv311RcPure.lookDragEnabled(motion)
                            && locScene.contains(e.getX(), e.getY());
                    lookMode = false; lookStart = locLook;
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    if (downInScene) {
                        float dx = e.getX() - downX, dy = e.getY() - downY;
                        if (!lookMode && Nv311RcPure.isLookDrag(dx, dy, Math.max(24f, getWidth() * 0.04f)))
                            lookMode = true;
                        if (lookMode) {
                            locLook = Nv311RcPure.lookFromDrag(lookStart, dx, getWidth());
                            invalidate();
                        }
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP: {
                    paused = false;
                    if (lookMode) {   // 311: the drag only moved the viewpoint, nothing else fires
                        lookMode = false; downInScene = false; elapsed = 0; invalidate();
                        return true;
                    }
                    downInScene = false;
                    float dx = e.getX() - downX, dy = e.getY() - downY;
                    long held = SystemClock.uptimeMillis() - downAt;
                    float swipe = Math.max(48f, getWidth() * 0.14f);
                    if (Math.abs(dx) > swipe && Math.abs(dx) > Math.abs(dy) * 1.4f) swipe(dx < 0 ? 1 : -1);
                    else if (held < 350 && Math.abs(dx) < swipe && Math.abs(dy) < swipe) tap(e.getX(), e.getY());
                    return true;
                }
                case MotionEvent.ACTION_CANCEL:
                    paused = false;
                    if (lookMode) locLook = lookStart;   // interrupted drag: viewpoint back
                    lookMode = false; downInScene = false;
                    return true;
                default: return true;
            }
        }

        /** 302: swipe means "next" inside interactive pages first, else next/prev page. */
        void swipe(int dir) {
            int pg = page();
            if (dir > 0 && pg == P_CARDS && cardIdx < cardCount() - 1) { cardIdx++; cardBack = false; elapsed = 0; invalidate(); return; }
            if (dir < 0 && pg == P_CARDS && cardIdx > 0) { cardIdx--; cardBack = false; elapsed = 0; invalidate(); return; }
            if (pg == P_LOC) { locIdx = Math.max(0, Math.min(locCount() - 1, locIdx + dir)); playLoc(); elapsed = 0; invalidate(); return; }
            if (pg == P_SUMMARY) { sumCard = dir > 0 ? 1 : 0; elapsed = 0; invalidate(); return; }
            go(dir);
        }

        void tap(float x, float y) {
            for (int i = hitR.size() - 1; i >= 0; i--) {
                if (!hitR.get(i).contains(x, y)) continue;
                int a = hitA.get(i);
                if (a == ACT_SHARE) { if (onSharePage != null) onSharePage.run(); return; }
                if (a == ACT_BACK) { if (idx <= 0) { if (onClose != null) onClose.run(); } else go(-1); return; }
                if (a == ACT_SOUND) { try { Nv149RcMusic.toggleMute(); } catch (Throwable ignored) {} invalidate(); return; }
                if (a >= 10 && a < 20) { genreSel = a - 10; playGenre(); elapsed = 0; invalidate(); return; }
                if (a == ACT_COUNT) { countNext(); return; }
                if (a == ACT_PL_ADD) { addPlaylist(); return; }
                if (a == ACT_CARD_FLIP) { cardBack = !cardBack; flipAt = SystemClock.uptimeMillis(); invalidate(); return; }
                if (a == ACT_CARD_NEXT) { swipe(1); return; }
                if (a == ACT_LOC) { locIdx = (locIdx + 1) % Math.max(1, locCount()); playLoc(); elapsed = 0; invalidate(); return; }
                if (a >= 30 && a < 40) { yearSel = a - 30; elapsed = 0; invalidate(); return; }
                if (a >= 40 && a < 42) { sumCard = a - 40; elapsed = 0; invalidate(); return; }
                if (a == ACT_FIRST) { if (d != null && d.firstSong != null) playSong(d.firstSong.id); return; }
            }
            go(x < getWidth() * 0.3f ? -1 : 1);
        }

        int cardCount() { return d == null ? 0 : Nv302RcPure.cardRanks(d.topArtists.size()).length; }
        int locCount() { return d == null ? 0 : Math.min(5, d.fav.size()); }

        void countNext() {
            int steps = d == null ? 0 : Nv302RcPure.countdownRanks(d.topSongs.size()).length;
            if (countStep < steps) {
                countStep++;
                int rank = Nv302RcPure.countdownRanks(d.topSongs.size())[countStep - 1];
                if (rank >= 1 && rank <= d.topSongs.size()) playSong(d.topSongs.get(rank - 1).id);
                elapsed = 0; invalidate();
            } else go(1);
        }

        /** Play a Recap song through the app player (queued jump, else append to our queue). */
        void playSong(final String id) {
            if (id == null) return;
            try { if (Nv149RcMusic.jump(id)) return; } catch (Throwable ignored) {}
            new Thread(new Runnable() { public void run() {
                final com.metrolist.music.models.MediaMetadata md = Nv120.md(id);
                if (md == null || closed) return;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (!closed) try { Nv149RcMusic.addAndJump(md); } catch (Throwable ignored) {}
                }});
            }}, "nv302-jump").start();
        }

        void playGenre() {
            if (d == null || genreSel < 0 || genreSel >= d.genreSongs.size()) return;
            Nv137Recap.Item it = d.genreSongs.get(genreSel);
            if (it != null) playSong(it.id);
        }

        void playLoc() {
            if (d == null || locIdx < 0 || locIdx >= locCount()) return;
            playSong(d.fav.get(locIdx).id);
        }

        /** Tambah ke Koleksi: create "Lagu teratas kamu <tahun>" once, with the real favourites. */
        void addPlaylist() {
            if (d == null || playlistState != 0) return;
            playlistState = 1; invalidate();
            final Nv137Recap.Data fd = d;
            final String name = Nv105T.f("rc302_pl_name", fd.year);
            new Thread(new Runnable() { public void run() {
                boolean ok = false;
                try {
                    List<String> names = new ArrayList<String>();
                    for (Nv120.Pl pl : Nv120.playlists(true)) names.add(pl.name);
                    if (Nv302RcPure.playlistExists(names, name)) ok = true;
                    else {
                        String id = Nv120.create(name);
                        if (id != null) {
                            List<com.metrolist.music.models.MediaMetadata> mds = new ArrayList<com.metrolist.music.models.MediaMetadata>();
                            for (Nv137Recap.Item it : fd.fav) { com.metrolist.music.models.MediaMetadata md = Nv120.md(it.id); if (md != null) mds.add(md); }
                            ok = Nv120.addAll(id, mds) > 0;
                        }
                    }
                } catch (Throwable t) { Log.w(TAG, "302 playlist", t); }
                final boolean fok = ok;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    playlistState = fok ? 2 : 0;
                    toast(getContext(), fok ? t("rc302_added") : t("rc302_add_fail"));
                    invalidate();
                }});
            }}, "nv302-playlist").start();
        }

        /** 302 share caption: the page's real headline numbers as text. */
        String caption(int pg) {
            String head = Nv105T.f("rc137_title", d == null ? Nv137Recap.year() : d.year);
            if (d == null || d.empty()) return head;
            String body = "";
            try {
                switch (pg) {
                    case P_MIN: body = fmt(Math.round(d.totalMs / 60000.0)) + " " + t("rc137_minutes"); break;
                    case P_TASTE: body = t("rc302_taste_head") + ": " + d.tasteAge; break;
                    case P_GENRES: body = d.genres.isEmpty() ? "" : t("rc302_genre_head") + ": " + d.genres.get(0).name; break;
                    case P_STATUS: body = t("rc302_status_head") + ": " + t("rc302_st" + d.status); break;
                    case P_SONGS: case P_COUNT:
                        body = d.topSongs.isEmpty() ? "" : t("rc137_s_song") + ": " + d.topSongs.get(0).title; break;
                    case P_CARDS: case P_ARTISTS:
                        body = d.topArtists.isEmpty() ? "" : t("rc137_s_artist") + ": " + d.topArtists.get(0).title; break;
                    case P_LOC: body = t("rc302_loc_head") + ": " + t("rc302_loc" + d.location); break;
                    case P_TWIN:   // 311 Jaringan Musikmu: real friend count, unknown stays numberless
                        body = t("rc311_net_head") + (Nv311RcPure.netKind(d.friends) < 0 ? ""
                                : ": " + Nv105T.f(d.friends == 0 ? "rc311_net_zero" : "rc311_net_many", d.friends));
                        break;
                    default: body = mins(d.totalMs) + " " + t("rc137_minutes"); break;
                }
            } catch (Throwable ignored) {}
            return body.length() == 0 ? head : head + "\n" + body;
        }

        @Override protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            long dt = Math.min(100, now - last); last = now;
            int pg = page();
            // 302: interactive pages wait for the user; Mati/Efisien never auto-advances.
            boolean auto = motion < 2 && !Nv302RcPure.interactive(pg) && pg != P_EMPTY && pg != P_LOADING;
            if (!paused && auto) { elapsed += dt; if (elapsed >= PAGE_MS) go(1); }
            pg = page();
            try { drawPage(c, getWidth(), getHeight(), pg, now, false); } catch (Throwable ex) { Log.w(TAG, "137 draw", ex); }
            if (!closed && isShown()) postInvalidateDelayed(Nv157Mode.frameDelay(33));   // r19-perf: Efisien half (page timing uses real dt)
        }

        // ------------------------------------------------------------- drawing
        float U; int acc;

        void drawPage(Canvas c, int W, int H, int pg, long T, boolean export) {
            U = Math.min(W, H * 0.5625f);
            drawingExport = export;
            if (!export) { hitR.clear(); hitA.clear(); }
            long TT = motion == 2 ? 2500L : T;   // 302: Mati/Efisien = still frame, readable
            int kar = d == null ? 0 : d.karakter;
            int[] pal = palFor(pg, kar);
            acc = pal[2];
            if (pg == P_GENRES && d != null && !d.genres.isEmpty())
                acc = GENRE_ACC[Math.min(genreSel, GENRE_ACC.length - 1)];   // theme follows the tapped genre
            bg(c, W, H, pal, TT);
            if (!export && pages.size() > 1) bars(c, W);
            if (preview && !export) badge(c, W);
            switch (pg) {
                case P_LOADING: center(c, t("rc137_loading"), W / 2f, H * 0.5f, U * 0.05f, 0xFFFFFFFF, false, W * 0.8f); break;
                case P_EMPTY: { glyph(c, 0, W / 2f, H * 0.36f, U * 0.22f, TT); multi(c, t("rc137_empty"), W, H * 0.56f, U * 0.048f, 0xFFFFFFFF, Layout.Alignment.ALIGN_CENTER); break; }
                case P_INTRO: intro(c, W, H, TT); break;
                case P_MIN: minutes(c, W, H, TT); break;
                case P_SONGS: list(c, W, H, t("rc137_songs"), d.topSongs, false, TT); break;
                case P_ARTISTS: list(c, W, H, t("rc137_artists"), d.topArtists, true, TT); break;
                case P_MONTH: month(c, W, H, TT); break;
                case P_STREAK: streak(c, W, H, TT); break;
                case P_KAR: karakter(c, W, H, TT); break;
                case P_SUMMARY: summary(c, W, H, TT, export); break;
                case P_FIRST: firstReplay(c, W, H, TT); break;
                case P_HOURS: hours(c, W, H, TT); break;
                case P_TASTE: taste(c, W, H, TT); break;
                case P_GENRES: genresPage(c, W, H, TT); break;
                case P_STATUS: statusPage(c, W, H, TT); break;
                case P_COUNT: countPage(c, W, H, TT); break;
                case P_PLAYLIST: playlistPage(c, W, H, TT); break;
                case P_LOC: locPage(c, W, H, TT); break;
                case P_CARDS: cardsPage(c, W, H, TT); break;
                case P_TWIN: twinPage(c, W, H, TT); break;
                case P_TIME: timePage(c, W, H, TT); break;
                case P_CLOSE: closePage(c, W, H, TT); break;
                default: intro(c, W, H, TT); break;
            }
            if (!export && pg != P_LOADING && pg != P_EMPTY) {
                topBar(c, W, H);
                if (pg != P_SUMMARY && pg != P_INTRO) sharePill(c, W, H);
            }
            drawingExport = false;
        }

        final int[] GENRE_ACC = {0xFF3DFFC8, 0xFF7FE0FF, 0xFFFFD27A, 0xFF9FFFE0, 0xFFFFB37A};

        int[] palFor(int pg, int kar) {
            switch (pg) {
                case P_KAR: case P_SUMMARY: case P_CLOSE: return KPAL[kar];
                case P_FIRST: return PAL_FIRST;
                case P_HOURS: return PAL_HOURS;
                case P_TASTE: return new int[]{0xFF04121F, 0xFF0A2E4A, 0xFF7FE0FF};
                case P_GENRES: return new int[]{0xFF03140F, 0xFF06302B, 0xFF3DFFC8};
                case P_STATUS: return new int[]{0xFF140806, 0xFF33160E, 0xFFFFB37A};
                case P_COUNT: return new int[]{0xFF050B18, 0xFF0A1F33, 0xFF3DFFC8};
                case P_PLAYLIST: return new int[]{0xFF03140F, 0xFF0A2E2A, 0xFF9FFFE0};
                case P_LOC: return new int[]{0xFF04121F, 0xFF06304A, 0xFF8FE3FF};
                case P_CARDS: return new int[]{0xFF050B18, 0xFF0E2A33, 0xFF3DFFC8};
                case P_TWIN: return new int[]{0xFF02060F, 0xFF0B1B33, 0xFFA6E8FF};
                case P_TIME: return new int[]{0xFF0A0D06, 0xFF24330E, 0xFFD8FF9F};
                default: return PAGE_PAL[Math.min(PAGE_PAL.length - 1, Math.max(0, pg))];
            }
        }

        void hit(RectF r, int action) {
            if (drawingExport) return;
            hitR.add(new RectF(r)); hitA.add(action);
        }

        /** 302 top bar: back (closes on page 1), now-playing label, sound toggle. */
        void topBar(Canvas c, int W, int H) {
            float y = U * 0.16f, r = U * 0.055f;
            RectF back = new RectF(U * 0.03f, y - r, U * 0.03f + r * 2, y + r);
            p.setColor(0x33FFFFFF); c.drawCircle(back.centerX(), back.centerY(), r, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(U * 0.008f); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xFFFFFFFF);
            Path ch = new Path();
            ch.moveTo(back.centerX() + r * 0.25f, back.centerY() - r * 0.45f);
            ch.lineTo(back.centerX() - r * 0.3f, back.centerY());
            ch.lineTo(back.centerX() + r * 0.25f, back.centerY() + r * 0.45f);
            c.drawPath(ch, p);
            p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
            hit(back, ACT_BACK);
            // sound
            RectF snd = new RectF(W - U * 0.03f - r * 2, y - r, W - U * 0.03f, y + r);
            p.setColor(0x33FFFFFF); c.drawCircle(snd.centerX(), snd.centerY(), r, p);
            boolean muted = false;
            try { muted = Nv149RcMusic.isMuted(); } catch (Throwable ignored) {}
            float sx0 = snd.centerX() - r * 0.42f, sy0 = snd.centerY();
            Path sp = new Path();
            sp.moveTo(sx0, sy0 - r * 0.22f); sp.lineTo(sx0 + r * 0.3f, sy0 - r * 0.22f);
            sp.lineTo(sx0 + r * 0.62f, sy0 - r * 0.5f); sp.lineTo(sx0 + r * 0.62f, sy0 + r * 0.5f);
            sp.lineTo(sx0 + r * 0.3f, sy0 + r * 0.22f); sp.lineTo(sx0, sy0 + r * 0.22f); sp.close();
            p.setColor(0xFFFFFFFF); c.drawPath(sp, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(U * 0.007f); p.setStrokeCap(Paint.Cap.ROUND);
            if (muted) {
                p.setColor(0xFFFF8A7A);
                c.drawLine(snd.centerX() + r * 0.15f, sy0 - r * 0.35f, snd.centerX() + r * 0.55f, sy0 + r * 0.35f, p);
                c.drawLine(snd.centerX() + r * 0.55f, sy0 - r * 0.35f, snd.centerX() + r * 0.15f, sy0 + r * 0.35f, p);
            } else {
                p.setColor(Nv120.alpha(acc, 230));
                c.drawArc(new RectF(snd.centerX() - r * 0.1f, sy0 - r * 0.42f, snd.centerX() + r * 0.75f, sy0 + r * 0.42f), -55f, 110f, false, p);
            }
            p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
            hit(snd, ACT_SOUND);
            // now-playing label between the buttons
            long nowMs = SystemClock.uptimeMillis();
            if (nowMs - nowLabelAt > 500) {
                nowLabelAt = nowMs;
                try { nowLabelCache = Nv149RcMusic.nowLabel(); } catch (Throwable ignored) { nowLabelCache = null; }
            }
            String now = nowLabelCache;
            if (now != null && now.length() > 0) {
                float pw = W - U * 0.34f, ph = U * 0.075f;
                RectF pill = new RectF((W - pw) / 2f, y - ph / 2f, (W + pw) / 2f, y + ph / 2f);
                p.setColor(0x40000000); c.drawRoundRect(pill, ph / 2f, ph / 2f, p);
                p.setColor(acc); c.drawCircle(pill.left + ph * 0.42f, y, ph * 0.13f, p);
                left(c, now, pill.left + ph * 0.75f, y + U * 0.014f, U * 0.034f, 0xF2FFFFFF, true, pw - ph * 1.05f);
            }
        }

        /** 302 "Bagikan story ini" on every data page (summary keeps its Save/Share bar). */
        void sharePill(Canvas c, int W, int H) {
            String s = t("rc302_share_story");
            tp.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); tp.setTextSize(U * 0.038f);
            float tw = tp.measureText(s), pw = tw + U * 0.16f, ph = U * 0.105f;
            RectF r = new RectF((W - pw) / 2f, H - U * 0.24f, (W + pw) / 2f, H - U * 0.24f + ph);
            p.setColor(0xF2FFFFFF); c.drawRoundRect(r, ph / 2f, ph / 2f, p);
            center(c, s, W / 2f, r.centerY() + U * 0.014f, U * 0.038f, 0xFF04121F, true, pw);
            hit(r, ACT_SHARE);
        }

        final int[][] PAGE_PAL = {   // 302 navy/hitam + mint/cyan
                {0xFF050B18, 0xFF0A1F33, 0xFFEAF6FF},   // loading
                {0xFF050B18, 0xFF0A1F33, 0xFFEAF6FF},   // empty
                {0xFF03140F, 0xFF06302B, 0xFF3DFFC8},   // intro
                {0xFF04121F, 0xFF0A2E4A, 0xFF8FE3FF},   // minutes
                {0xFF050B18, 0xFF0E2A33, 0xFF3DFFC8},   // songs
                {0xFF03140F, 0xFF0A2E2A, 0xFF9FFFE0},   // artists
                {0xFF120B06, 0xFF33200E, 0xFFFFC46B},   // genre (legacy id)
                {0xFF04121F, 0xFF0E2A4A, 0xFFA6E8FF},   // month
                {0xFF160A06, 0xFF3A1A08, 0xFFFFB347},   // streak
        };

        final int[] PAL_FIRST = {0xFF050B18, 0xFF0A2E33, 0xFF7FFFD4};   // 1.12 vc49: first song / replay
        final int[] PAL_HOURS = {0xFF02060F, 0xFF0B1B33, 0xFFFFD27A};   // 1.12 vc49: listening hours

        void bg(Canvas c, int W, int H, int[] pal, long T) {
            p.setShader(new LinearGradient(0, 0, W * 0.3f, H, pal[0], pal[1], Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, p);
            // two soft nebula clouds drifting
            float a = motion == 0 ? (T % 24000) / 24000f * 6.283f : 0.8f;   // 302 calm/static
            float nx = W * (0.25f + 0.08f * (float) Math.cos(a)), ny = H * (0.28f + 0.04f * (float) Math.sin(a));
            p.setShader(new RadialGradient(nx, ny, W * 0.7f, new int[]{Nv120.alpha(pal[2], 60), 0x00000000}, null, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, p);
            float mx = W * (0.8f - 0.06f * (float) Math.sin(a)), my = H * (0.78f + 0.03f * (float) Math.cos(a));
            p.setShader(new RadialGradient(mx, my, W * 0.6f, new int[]{Nv120.alpha(pal[1] | 0x00404040, 70), 0x00000000}, null, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, p);
            p.setShader(null);
            float s = U / 360f;
            for (int i = 0; i < sx.length; i++) {
                float tw = motion == 0 ? 0.55f + 0.45f * (float) Math.sin(T / 700.0 + sph[i]) : 0.75f;
                p.setColor(Nv120.alpha(0xFFFFFFFF, (int) (70 + 150 * tw)));
                c.drawCircle(sx[i] * W, sy[i] * H, sr[i] * s * 1.6f, p);
            }
        }

        void bars(Canvas c, int W) {
            int n = pages.size();
            float pad = U * 0.04f, gap = U * 0.012f, y = U * 0.055f, h = Math.max(3f, U * 0.008f);
            float w = (W - pad * 2 - gap * (n - 1)) / n;
            for (int i = 0; i < n; i++) {
                float x = pad + i * (w + gap);
                p.setColor(0x44FFFFFF);
                c.drawRoundRect(new RectF(x, y, x + w, y + h), h, h, p);
                float f = i < idx ? 1f : i > idx ? 0f : (motion >= 2 || Nv302RcPure.interactive(page())) ? 1f : Math.min(1f, elapsed / (float) PAGE_MS);
                if (f > 0) { p.setColor(0xF2FFFFFF); c.drawRoundRect(new RectF(x, y, x + w * f, y + h), h, h, p); }
            }
        }

        void badge(Canvas c, int W) {
            tp.setTypeface(Typeface.DEFAULT_BOLD); tp.setTextSize(U * 0.032f); tp.setColor(0xFF0B0E24); tp.setShadowLayer(0, 0, 0, 0);
            String s = t("rc137_pv_badge");
            float tw = tp.measureText(s), x = U * 0.05f, y = U * 0.24f;
            p.setColor(0xFFFFD58A);
            c.drawRoundRect(new RectF(x, y, x + tw + U * 0.04f, y + U * 0.055f), U * 0.03f, U * 0.03f, p);
            c.drawText(s, x + U * 0.02f, y + U * 0.04f, tp);
        }

        // ------------------------------------------------------------- text helpers
        void center(Canvas c, String s, float cx, float y, float size, int col, boolean bold, float maxW) {
            if (s == null) return;
            tp.setTypeface(bold ? Typeface.create("sans-serif", Typeface.BOLD) : Typeface.create("sans-serif", Typeface.NORMAL));
            tp.setTextSize(size); tp.setColor(col);
            tp.setShadowLayer(size * 0.12f, 0, size * 0.04f, 0x66000000);
            String e = TextUtils.ellipsize(s, tp, maxW, TextUtils.TruncateAt.END).toString();
            c.drawText(e, cx - tp.measureText(e) / 2f, y, tp);
        }

        void left(Canvas c, String s, float x, float y, float size, int col, boolean bold, float maxW) {
            if (s == null) return;
            tp.setTypeface(bold ? Typeface.create("sans-serif", Typeface.BOLD) : Typeface.create("sans-serif", Typeface.NORMAL));
            tp.setTextSize(size); tp.setColor(col);
            tp.setShadowLayer(size * 0.1f, 0, size * 0.03f, 0x55000000);
            c.drawText(TextUtils.ellipsize(s, tp, Math.max(10, maxW), TextUtils.TruncateAt.END).toString(), x, y, tp);
        }

        float multi(Canvas c, String s, int W, float y, float size, int col, Layout.Alignment al) {
            tp.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            tp.setTextSize(size); tp.setColor(col);
            tp.setShadowLayer(size * 0.1f, 0, size * 0.03f, 0x55000000);
            int bw = Math.round(W * 0.82f);
            StaticLayout sl = new StaticLayout(s, tp, bw, al, 1.18f, 0f, false);
            c.save(); c.translate((W - bw) / 2f, y); sl.draw(c); c.restore();
            return y + sl.getHeight();
        }

        String fmt(long v) { return String.format(loc, "%,d", v); }
        String mins(long ms) { return fmt(Math.round(ms / 60000.0)); }

        String rangeText() {
            try {   // 1.23 C8: "1 Jan" localised too (was a fixed English/Indonesian "1 Jan")
                java.util.Calendar j1 = java.util.Calendar.getInstance();
                j1.set(java.util.Calendar.MONTH, java.util.Calendar.JANUARY); j1.set(java.util.Calendar.DAY_OF_MONTH, 1);
                SimpleDateFormat df = new SimpleDateFormat("d MMM", loc);
                return df.format(j1.getTime()) + " – " + df.format(new Date());
            } catch (Throwable e) { return ""; }
        }

        String monthName(int m) {
            try { return new DateFormatSymbols(loc).getMonths()[m]; } catch (Throwable e) { return String.valueOf(m + 1); }
        }

        String flameName(int tier) {
            try { return getContext().getString(((com.metrolist.music.utils.StreakTier) com.metrolist.music.utils.StreakTiers.all.get(tier)).nameRes); } catch (Throwable e) { return ""; }
        }

        float ease(long T, float delay) {
            if (d == null || motion == 2) return 1f;          // 302 Mati/Efisien: final state at once
            float dur = motion == 1 ? 180f : 600f;            // Dikurangi: short, calm
            float f = (elapsed - (motion == 1 ? 0 : delay)) / dur;
            if (f <= 0) return 0f; if (f >= 1) return 1f;
            return 1f - (1f - f) * (1f - f);
        }

        // ------------------------------------------------------------- pages
        /** 302 pembuka: logo berdenyut gelombang + "Siap-siap, <nama>". */
        void intro(Canvas c, int W, int H, long T) {
            logoRings(c, W / 2f, H * 0.34f, U * 0.2f, T);
            String name = d != null && d.name != null && d.name.length() > 0 ? d.name : "NovarioN";
            multi(c, Nv105T.f("rc302_ready", name), W, H * 0.52f, U * 0.085f, 0xFFFFFFFF, Layout.Alignment.ALIGN_CENTER);
            center(c, Nv105T.f("rc137_title", d.year), W / 2f, H * 0.52f + U * 0.24f, U * 0.055f, acc, true, W * 0.9f);
            center(c, Nv105T.f("rc137_intro_sub", rangeText()), W / 2f, H * 0.52f + U * 0.32f, U * 0.04f, 0xD9FFFFFF, false, W * 0.9f);
            center(c, t("rc302_swipe_up"), W / 2f, H * 0.9f, U * 0.034f, 0x99FFFFFF, false, W * 0.9f);
        }

        /** NovarioN mark: headset-N in a mint disc with pulsing wave rings (own drawing). */
        void logoRings(Canvas c, float cx, float cy, float r, long T) {
            if (motion == 0) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < 3; i++) {
                    float f = ((T / 1600f) + i / 3f) % 1f;
                    p.setStrokeWidth(U * 0.008f);
                    p.setColor(Nv120.alpha(acc, Math.round(150 * (1f - f))));
                    c.drawCircle(cx, cy, r * (1.05f + f * 0.85f), p);
                }
                p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
            }
            p.setShader(new RadialGradient(cx, cy, r * 1.5f,
                    new int[]{Nv120.alpha(acc, 120), 0x00000000}, null, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, r * 1.5f, p); p.setShader(null);
            p.setColor(0xFF04121F); c.drawCircle(cx, cy, r, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * 0.07f); p.setColor(acc);
            c.drawCircle(cx, cy, r, p);
            // headset arc + ear cups
            c.drawArc(new RectF(cx - r * 0.62f, cy - r * 0.72f, cx + r * 0.62f, cy + r * 0.55f), 180f, 180f, false, p);
            p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(new RectF(cx - r * 0.78f, cy - r * 0.18f, cx - r * 0.5f, cy + r * 0.42f), r * 0.12f, r * 0.12f, p);
            c.drawRoundRect(new RectF(cx + r * 0.5f, cy - r * 0.18f, cx + r * 0.78f, cy + r * 0.42f), r * 0.12f, r * 0.12f, p);
            center(c, "N", cx, cy + r * 0.42f, r * 0.85f, 0xFFFFFFFF, true, r * 1.6f);
        }

        void minutes(Canvas c, int W, int H, long T) {
            multi(c, t("rc302_min_intro"), W, H * 0.2f, U * 0.055f, 0xE6FFFFFF, Layout.Alignment.ALIGN_CENTER);
            center(c, t("rc137_min_head"), W / 2f, H * 0.32f, U * 0.045f, 0xBFFFFFFF, false, W * 0.9f);
            long tgt = Math.round(d.totalMs / 60000.0);
            float e = motion == 0 ? ease(T, 150) : 1f;   // 302 count-up only at Animasi Penuh
            long shown = Math.round(tgt * e);
            center(c, fmt(shown), W / 2f, H * 0.46f, U * 0.2f, acc, true, W * 0.94f);
            center(c, t("rc137_minutes"), W / 2f, H * 0.46f + U * 0.1f, U * 0.06f, 0xFFFFFFFF, true, W * 0.9f);
            String hrs = String.format(loc, "%,.0f", d.totalMs / 3600000.0);
            center(c, Nv105T.f("rc137_min_sub", hrs, d.activeDays, d.songs), W / 2f, H * 0.66f, U * 0.04f, 0xCCFFFFFF, false, W * 0.92f);
            // rising sound wave
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(U * 0.008f); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Nv120.alpha(acc, 150));
            Path w = new Path();
            for (int i = 0; i <= 60; i++) {
                float x = W * 0.1f + W * 0.8f * i / 60f;
                float y = H * 0.78f + (float) Math.sin(i * 0.45 + T / 300.0) * U * 0.03f * (float) Math.sin(Math.PI * i / 60.0);
                if (i == 0) w.moveTo(x, y); else w.lineTo(x, y);
            }
            c.drawPath(w, p);
            p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
        }

        void list(Canvas c, int W, int H, String head, List<Nv137Recap.Item> L, boolean round, long T) {
            center(c, head, W / 2f, H * 0.16f, U * 0.07f, 0xFFFFFFFF, true, W * 0.9f);
            float rowH = Math.min(U * 0.2f, H * 0.66f / 5f), x0 = W * 0.07f, w = W * 0.86f, y = H * 0.21f;
            for (int i = 0; i < L.size(); i++) {
                Nv137Recap.Item it = L.get(i);
                float e = ease(T, 120 * i);
                float dx = (1f - e) * W * 0.15f;
                int al = Math.round(255 * e);
                RectF r = new RectF(x0 + dx, y, x0 + dx + w, y + rowH * 0.86f);
                p.setColor(Nv120.alpha(0xFFFFFFFF, Math.round((i == 0 ? 46 : 28) * e)));
                c.drawRoundRect(r, rowH * 0.22f, rowH * 0.22f, p);
                float s = r.height() * 0.78f;
                tp.setAlpha(al);
                left(c, String.valueOf(i + 1), r.left + rowH * 0.18f, r.centerY() + rowH * 0.12f, rowH * 0.34f, Nv120.alpha(acc, al), true, rowH);
                RectF ir = new RectF(r.left + rowH * 0.62f, r.centerY() - s / 2f, r.left + rowH * 0.62f + s, r.centerY() + s / 2f);
                pic(c, it.img, ir, round, al, it.title);
                float tx = ir.right + rowH * 0.18f, tw = r.right - tx - rowH * 1.25f;
                left(c, it.title, tx, r.centerY() - (it.sub != null ? rowH * 0.02f : -rowH * 0.08f), rowH * 0.2f, Nv120.alpha(0xFFFFFFFF, al), true, tw);
                if (it.sub != null) left(c, it.sub, tx, r.centerY() + rowH * 0.22f, rowH * 0.16f, Nv120.alpha(0xCCFFFFFF, al), false, tw);
                String m = round ? Nv105T.f("rc137_min_n", mins(it.ms)) : Nv105T.f("rc149_times", it.plays); // r7-dl #12: songs ranked by plays, show play count
                tp.setTextSize(rowH * 0.17f); tp.setTypeface(Typeface.DEFAULT_BOLD);
                left(c, m, r.right - rowH * 0.18f - tp.measureText(m), r.centerY() + rowH * 0.07f, rowH * 0.17f, Nv120.alpha(0xFFFFFFFF, al), true, rowH * 1.4f);
                y += rowH;
            }
        }

        void pic(Canvas c, Bitmap b, RectF r, boolean round, int al, String name) {
            float rad = round ? r.width() / 2f : r.width() * 0.16f;
            if (b != null && !b.isRecycled()) {
                BitmapShader sh = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                float sc = Math.max(r.width() / b.getWidth(), r.height() / b.getHeight());
                Matrix m = new Matrix();
                m.setScale(sc, sc);
                m.postTranslate(r.centerX() - b.getWidth() * sc / 2f, r.centerY() - b.getHeight() * sc / 2f);
                sh.setLocalMatrix(m);
                p.setShader(sh); p.setAlpha(al);
                c.drawRoundRect(r, rad, rad, p);
                p.setShader(null); p.setAlpha(255);
            } else {
                p.setColor(Nv120.alpha(acc, Math.round(al * 0.5f)));
                c.drawRoundRect(r, rad, rad, p);
                String l = name == null || name.length() == 0 ? "\u266A" : name.substring(0, 1).toUpperCase(loc);
                center(c, l, r.centerX(), r.centerY() + r.height() * 0.17f, r.height() * 0.46f, Nv120.alpha(0xFFFFFFFF, al), true, r.width());
            }
        }

        void month(Canvas c, int W, int H, long T) {
            center(c, t("rc137_month"), W / 2f, H * 0.2f, U * 0.06f, 0xE6FFFFFF, false, W * 0.9f);
            center(c, monthName(d.topMonth), W / 2f, H * 0.33f, U * 0.13f, acc, true, W * 0.92f);
            center(c, Nv105T.f("rc137_min_n", mins(d.monthMs[d.topMonth])), W / 2f, H * 0.33f + U * 0.09f, U * 0.05f, 0xFFFFFFFF, true, W * 0.9f);
            long mx = 1; for (long v : d.monthMs) mx = Math.max(mx, v);
            float x0 = W * 0.08f, w = W * 0.84f, base = H * 0.8f, hMax = H * 0.28f, bw = w / 12f;
            for (int i = 0; i < 12; i++) {
                float e = ease(T, 40 * i);
                float h = Math.max(U * 0.01f, hMax * d.monthMs[i] / (float) mx * e);
                RectF r = new RectF(x0 + i * bw + bw * 0.18f, base - h, x0 + (i + 1) * bw - bw * 0.18f, base);
                p.setColor(i == d.topMonth ? acc : 0x55FFFFFF);
                c.drawRoundRect(r, bw * 0.2f, bw * 0.2f, p);
                String ab = monthName(i);
                ab = ab.length() > 3 ? ab.substring(0, 3) : ab;
                center(c, ab, r.centerX(), base + U * 0.045f, U * 0.028f, i == d.topMonth ? 0xFFFFFFFF : 0xAAFFFFFF, i == d.topMonth, bw);
            }
        }

        void streak(Canvas c, int W, int H, long T) {
            center(c, t("rc137_streak"), W / 2f, H * 0.16f, U * 0.07f, 0xFFFFFFFF, true, W * 0.9f);
            int tier = d.curTier;
            boolean lit = tier > 0;
            int artTier = lit ? tier : Math.max(1, Nv134.tierOf(Math.max(1, d.longestRun)));
            float fh = U * 0.42f, fw = fh * 144f / 142f;
            RectF fr = new RectF(W / 2f - fw / 2f, H * 0.2f, W / 2f + fw / 2f, H * 0.2f + fh);
            boolean drawn = false;
            try { drawn = Nv134.drawPack(c, "flame_" + artTier + ".nvf", fr, !lit, lit ? 255 : 170); } catch (Throwable ignored) {}
            if (!drawn) glyph(c, 1, fr.centerX(), fr.centerY(), fh * 0.4f, T);
            float y = fr.bottom + U * 0.08f;
            center(c, t("rc137_longest"), W / 2f, y, U * 0.045f, 0xD9FFFFFF, false, W * 0.9f);
            center(c, Nv112.streakDaysText("rc137_days", d.longestRun), W / 2f, y + U * 0.13f, U * 0.13f, acc, true, W * 0.9f);   // 269 Nova \u221E
            String cur = Nv112.streakInf() ? Nv105T.t("rc137_cur").replaceAll("%(1\\$)?s", flameName(Math.max(tier, 7))).replaceAll("%(2\\$)?d", "\u221E")
                    : lit ? Nv105T.f("rc137_cur", flameName(tier), d.curDays) : t("rc137_nocur");   // 269
            multi(c, cur, W, y + U * 0.2f, U * 0.042f, 0xFFFFFFFF, Layout.Alignment.ALIGN_CENTER);
        }

        // ------------------------------------------------------------- 1.12 vc49 rc pages
        boolean dotHours() { return "id".equals(loc.getLanguage()) || "in".equals(loc.getLanguage()); }

        String utcFmt(String pat, long ms) {
            try {
                SimpleDateFormat f = new SimpleDateFormat(pat, loc);
                f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));   // event timestamps = local wall-clock stored as UTC ms
                return f.format(new Date(ms));
            } catch (Throwable e) { return ""; }
        }

        /** Page 3: first song played this year + the song replayed most within one day. */
        void firstReplay(Canvas c, int W, int H, long T) {
            Nv137Recap.Item f = d.firstSong, r = d.replaySong;
            boolean two = r != null;
            float e1 = ease(T, 100), e2 = ease(T, 700);
            float head = two ? H * 0.15f : H * 0.2f;
            // 302: "Pada <tanggal> jam <jam>, lagu pertamamu di <tahun>"
            String dateS = utcFmt("d MMMM", d.firstAt);
            String timeS = utcFmt("HH:mm", d.firstAt);
            if (dotHours()) timeS = timeS.replace(':', '.');
            multi(c, Nv105T.f("rc302_first_when", dateS, timeS, d.year), W, head - U * 0.05f, U * 0.052f, 0xFFFFFFFF, Layout.Alignment.ALIGN_CENTER);
            float cov = U * (two ? 0.36f : 0.5f) * (0.85f + 0.15f * e1);
            float top = head + U * 0.06f;
            int al = Math.round(255 * e1);
            RectF cr = new RectF(W / 2f - cov / 2f, top, W / 2f + cov / 2f, top + cov);
            // soft halo behind the cover
            p.setShader(new RadialGradient(cr.centerX(), cr.centerY(), cov, new int[]{Nv120.alpha(acc, Math.round(110 * e1)), 0x00000000}, null, Shader.TileMode.CLAMP));
            c.drawCircle(cr.centerX(), cr.centerY(), cov, p); p.setShader(null);
            pic(c, f.img, cr, false, al, f.title);
            hit(cr, ACT_FIRST);   // 302: tap the cover to hear it
            float y = cr.bottom + U * 0.09f;
            center(c, f.title, W / 2f, y, U * 0.06f, Nv120.alpha(0xFFFFFFFF, al), true, W * 0.86f);
            if (f.sub != null) center(c, f.sub, W / 2f, y + U * 0.055f, U * 0.04f, Nv120.alpha(0xCCFFFFFF, al), false, W * 0.86f);
            long[] delta = Nv302RcPure.firstDelta(d.fromMs, d.firstAt);
            pill(c, Nv105T.f("rc302_first_delta", (int) delta[0], (int) delta[1]), W / 2f, y + U * 0.125f, U * 0.034f, al);
            if (!two) return;
            float dy = H * 0.57f;
            p.setColor(Nv120.alpha(0xFFFFFFFF, Math.round(40 * e2)));
            c.drawRect(W * 0.2f, dy - U * 0.075f, W * 0.8f, dy - U * 0.075f + Math.max(1f, U * 0.003f), p);
            sparkle(c, W / 2f, dy - U * 0.074f, U * 0.018f, Nv120.alpha(acc, Math.round(255 * e2)), T / 1000.0);
            int a2 = Math.round(255 * e2);
            float dx = (1f - e2) * W * 0.12f;
            center(c, t("rc149_replay_head"), W / 2f, dy, U * 0.05f, Nv120.alpha(0xF2FFFFFF, a2), true, W * 0.9f);
            float rh = U * 0.28f;
            RectF row = new RectF(W * 0.07f + dx, dy + U * 0.04f, W * 0.93f + dx, dy + U * 0.04f + rh);
            p.setColor(Nv120.alpha(0xFFFFFFFF, Math.round(34 * e2)));
            c.drawRoundRect(row, rh * 0.18f, rh * 0.18f, p);
            float s = rh * 0.72f;
            RectF ir = new RectF(row.left + rh * 0.14f, row.centerY() - s / 2f, row.left + rh * 0.14f + s, row.centerY() + s / 2f);
            pic(c, r.img, ir, false, a2, r.title);
            String cnt = Nv105T.f("rc149_times", d.replayCount);
            tp.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); tp.setTextSize(rh * 0.36f);
            float cw = tp.measureText(cnt);
            float cx = row.right - rh * 0.14f - cw;
            left(c, cnt, cx, row.centerY() + rh * 0.08f, rh * 0.36f, Nv120.alpha(acc, a2), true, cw + 4);
            String inDay = t("rc149_in_day");
            tp.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL)); tp.setTextSize(rh * 0.11f);
            float iw = Math.min(tp.measureText(inDay), row.width() * 0.32f);
            left(c, inDay, row.right - rh * 0.14f - iw, row.centerY() + rh * 0.27f, rh * 0.11f, Nv120.alpha(0xCCFFFFFF, a2), false, iw + 2);
            float tx = ir.right + rh * 0.14f, tw = Math.max(10, Math.min(cx, row.right - rh * 0.14f - iw) - tx - rh * 0.1f);
            left(c, r.title, tx, row.centerY() - rh * 0.02f, rh * 0.15f, Nv120.alpha(0xFFFFFFFF, a2), true, tw);
            if (r.sub != null) left(c, r.sub, tx, row.centerY() + rh * 0.17f, rh * 0.115f, Nv120.alpha(0xCCFFFFFF, a2), false, tw);
            center(c, Nv105T.f("rc149_on", utcFmt("d MMMM", d.replayDay * 86400000L)), W / 2f, row.bottom + U * 0.07f, U * 0.04f, Nv120.alpha(0xD9FFFFFF, a2), false, W * 0.9f);
        }

        void pill(Canvas c, String s, float cx, float cy, float size, int al) {
            if (s == null || s.length() == 0) return;
            tp.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); tp.setTextSize(size);
            float tw = tp.measureText(s), padX = size * 0.8f, h = size * 1.9f;
            RectF r = new RectF(cx - tw / 2f - padX, cy - h / 2f, cx + tw / 2f + padX, cy + h / 2f);
            p.setColor(Nv120.alpha(acc, Math.round(al * 0.22f)));
            c.drawRoundRect(r, h / 2f, h / 2f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, size * 0.06f)); p.setColor(Nv120.alpha(acc, Math.round(al * 0.8f)));
            c.drawRoundRect(r, h / 2f, h / 2f, p);
            p.setStyle(Paint.Style.FILL);
            center(c, s, cx, cy + size * 0.36f, size, Nv120.alpha(0xFFFFFFFF, al), true, tw + 4);
        }

        /** Page 6: 24-hour ring + pagi / siang / sore / malam split + busiest hour. */
        void hours(Canvas c, int W, int H, long T) {
            center(c, t("rc149_hours"), W / 2f, H * 0.14f, U * 0.07f, 0xFFFFFFFF, true, W * 0.9f);
            int bh = Nv149RcPure.argMax(d.hourMs);
            long mx = 1; for (long v : d.hourMs) mx = Math.max(mx, v);
            float cx = W / 2f, cy = Math.max(H * 0.36f, H * 0.14f + U * 0.44f), rin = U * 0.17f, rlen = U * 0.13f;
            // faint inner disc
            p.setShader(new RadialGradient(cx, cy, rin * 1.1f, new int[]{Nv120.alpha(acc, 60), 0x00000000}, null, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, rin * 1.1f, p); p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(U * 0.026f);
            for (int h = 0; h < 24; h++) {
                float e = ease(T, 30 * h);
                double an = Math.toRadians(-90 + h * 15);
                float len = Math.max(U * 0.012f, rlen * d.hourMs[h] / (float) mx * e);
                float r0 = rin + U * 0.02f;
                p.setColor(h == bh ? acc : Nv120.alpha(0xFFFFFFFF, 90 + Math.round(80f * d.hourMs[h] / mx)));
                c.drawLine(cx + (float) Math.cos(an) * r0, cy + (float) Math.sin(an) * r0, cx + (float) Math.cos(an) * (r0 + len), cy + (float) Math.sin(an) * (r0 + len), p);
            }
            p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
            String[] tick = {"0", "6", "12", "18"};
            for (int i = 0; i < 4; i++) {
                double an = Math.toRadians(-90 + i * 90);
                float rr = rin + U * 0.02f + rlen + U * 0.045f;
                center(c, tick[i], cx + (float) Math.cos(an) * rr, cy + (float) Math.sin(an) * rr + U * 0.012f, U * 0.03f, 0x99FFFFFF, false, U * 0.1f);
            }
            boolean dot = dotHours();
            center(c, Nv149RcPure.hourText(bh, dot), cx, cy + U * 0.015f, U * 0.085f, acc, true, rin * 1.8f);
            center(c, t("rc149_busiest"), cx, cy + U * 0.065f, U * 0.032f, 0xD9FFFFFF, false, rin * 1.8f);
            // the four parts of the day
            long[] parts = Nv149RcPure.parts(d.hourMs);
            int[] pc = Nv149RcPure.percents(parts);
            int best = Nv149RcPure.argMax(parts);
            float y = cy + rin + rlen + U * 0.16f, rowH = U * 0.11f, x0 = W * 0.08f, x1 = W * 0.92f;
            float labW = U * 0.3f, pcW = U * 0.14f, barX = x0 + labW, barW = x1 - pcW - barX;
            for (int i = 0; i < 4; i++) {
                float e = ease(T, 400 + 120 * i);
                boolean b = i == best;
                left(c, t("rc149_p" + i), x0, y, U * 0.042f, b ? 0xFFFFFFFF : 0xD9FFFFFF, b, labW - U * 0.02f);
                left(c, Nv149RcPure.rangeText(i, dot), x0, y + U * 0.035f, U * 0.026f, 0x99FFFFFF, false, labW);
                float bhh = U * 0.026f, by = y - U * 0.022f;
                p.setColor(0x26FFFFFF);
                c.drawRoundRect(new RectF(barX, by, barX + barW, by + bhh), bhh / 2f, bhh / 2f, p);
                float fw = Math.max(bhh, barW * pc[i] / 100f * e);
                p.setColor(b ? acc : 0x99FFFFFF);
                c.drawRoundRect(new RectF(barX, by, barX + fw, by + bhh), bhh / 2f, bhh / 2f, p);
                String ps = Math.round(pc[i] * e) + "%";
                tp.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); tp.setTextSize(U * 0.04f);
                left(c, ps, x1 - tp.measureText(ps), y, U * 0.04f, b ? acc : 0xE6FFFFFF, true, pcW);
                y += rowH;
            }
            if (best >= 0) center(c, Nv105T.f("rc149_most_part", t("rc149_p" + best)), W / 2f, y + U * 0.03f, U * 0.042f, 0xF2FFFFFF, true, W * 0.9f);
        }

        void karakter(Canvas c, int W, int H, long T) {
            center(c, t("rc137_kar_head"), W / 2f, H * 0.17f, U * 0.055f, 0xE6FFFFFF, false, W * 0.9f);
            float e = ease(T, 100);
            glyph(c, d.karakter, W / 2f, H * 0.38f, U * 0.25f * (0.6f + 0.4f * e), T);
            center(c, t("rk137_n" + d.karakter), W / 2f, H * 0.62f, U * 0.1f, acc, true, W * 0.92f);
            multi(c, karDesc(d), W, H * 0.66f, U * 0.045f, 0xF2FFFFFF, Layout.Alignment.ALIGN_CENTER);
        }

        void summary(Canvas c, int W, int H, long T, boolean export) {
            float cw = W * 0.88f, ch = H * (export ? 0.86f : 0.76f);
            RectF card = new RectF((W - cw) / 2f, H * (export ? 0.07f : 0.09f), (W + cw) / 2f, H * (export ? 0.07f : 0.09f) + ch);
            p.setColor(0x26FFFFFF);
            c.drawRoundRect(card, U * 0.06f, U * 0.06f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, U * 0.004f)); p.setColor(Nv120.alpha(acc, 140));
            c.drawRoundRect(card, U * 0.06f, U * 0.06f, p);
            p.setStyle(Paint.Style.FILL);
            float y = card.top + U * 0.11f, lx = card.left + U * 0.07f, iw = cw - U * 0.14f;
            glyph(c, d.karakter, card.right - U * 0.13f, card.top + U * 0.12f, U * 0.075f, T);
            // 302: two swipeable summary cards
            left(c, t(sumCard == 0 ? "rc302_sum1" : "rc302_sum2"), lx, y, U * 0.068f, 0xFFFFFFFF, true, iw - U * 0.2f);
            y += U * 0.06f;
            left(c, Nv105T.f("rc137_sum", d.year) + " · " + rangeText(), lx, y, U * 0.034f, 0xBFFFFFFF, false, iw);
            // top song with cover
            y += U * 0.07f;
            float cov = U * 0.3f;
            Nv137Recap.Item s0 = d.topSongs.isEmpty() ? null : d.topSongs.get(0);
            Nv137Recap.Item a0 = d.topArtists.isEmpty() ? null : d.topArtists.get(0);
            RectF cr = new RectF(lx, y, lx + cov, y + cov);
            pic(c, s0 != null ? s0.img : null, cr, false, 255, s0 != null ? s0.title : null);
            float tx = cr.right + U * 0.05f, tw = card.right - U * 0.07f - tx;
            boolean tasteBig = sumCard == 1 && d.tasteAge > 0;
            left(c, t(tasteBig ? "rc302_s_taste" : "rc137_s_min"), tx, y + U * 0.05f, U * 0.035f, 0xBFFFFFFF, false, tw);
            left(c, tasteBig ? String.valueOf(d.tasteAge) : mins(d.totalMs), tx, y + U * 0.135f, U * 0.09f, acc, true, tw);
            left(c, t("rc137_s_kar"), tx, y + U * 0.2f, U * 0.035f, 0xBFFFFFFF, false, tw);
            left(c, t("rk137_n" + d.karakter), tx, y + U * 0.26f, U * 0.05f, 0xFFFFFFFF, true, tw);
            y = cr.bottom + U * 0.05f;
            int bh149 = Nv149RcPure.argMax(d.hourMs);
            String[][] rows;
            if (sumCard == 0) {   // Musikmu Tahun Ini
                List<String[]> rr = new ArrayList<String[]>();
                rr.add(new String[]{t("rc137_s_song"), s0 == null ? "–" : s0.title + (s0.sub != null ? " · " + s0.sub : "")});
                rr.add(new String[]{t("rc137_s_artist"), a0 == null ? "–" : a0.title});
                if (!d.genres.isEmpty()) rr.add(new String[]{t("rc302_s_genre"), d.genres.get(0).name});
                rr.add(new String[]{t("rc137_s_month"), d.topMonth < 0 ? "–" : monthName(d.topMonth)});
                if (bh149 >= 0) rr.add(new String[]{t("rc149_s_hour"), Nv149RcPure.hourText(bh149, dotHours())});
                rr.add(new String[]{t("rc137_s_run"), Nv112.streakDaysText("rc137_days", d.longestRun)});
                rows = rr.toArray(new String[0][]);
            } else {              // Sisi Musikal Kamu
                List<String[]> rr = new ArrayList<String[]>();
                if (d.tasteAge > 0 && d.era > 0) rr.add(new String[]{t("rc302_s_taste"), d.tasteAge + " · " + d.era + "s"});
                rr.add(new String[]{t("rc302_s_status"), t("rc302_st" + d.status)});
                rr.add(new String[]{t("rc302_s_loc"), t("rc302_loc" + d.location)});
                rr.add(new String[]{t("rc137_s_kar"), t("rk137_n" + d.karakter)});
                if (bh149 >= 0) rr.add(new String[]{t("rc149_s_hour"), Nv149RcPure.hourText(bh149, dotHours())});
                rr.add(new String[]{t("rc137_s_run"), Nv112.streakDaysText("rc137_days", d.longestRun)});
                rows = rr.toArray(new String[0][]);
            }
            float rh = Math.min(U * 0.12f, (card.bottom - U * 0.12f - y) / rows.length);
            for (String[] r : rows) {
                left(c, r[0], lx, y + rh * 0.35f, U * 0.033f, 0xBFFFFFFF, false, iw);
                left(c, r[1], lx, y + rh * 0.8f, U * 0.046f, 0xFFFFFFFF, true, iw);
                y += rh;
            }
            if (!export) {   // 302 card dots + swipe hint (tap a dot too)
                dots(c, W, card.bottom + U * 0.055f, 2, sumCard);
                hit(new RectF(W / 2f - U * 0.09f, card.bottom, W / 2f, card.bottom + U * 0.11f), 40);
                hit(new RectF(W / 2f, card.bottom, W / 2f + U * 0.09f, card.bottom + U * 0.11f), 41);
                center(c, t("rc302_sum_swipe"), W / 2f, card.bottom + U * 0.125f, U * 0.032f, 0x99FFFFFF, false, W * 0.9f);
            }
            float fy = card.bottom - U * 0.05f;
            tp.setTextSize(U * 0.034f);
            left(c, "NovarioN", lx, fy, U * 0.038f, Nv120.alpha(acc, 230), true, iw);
            String ym = String.valueOf(d.year);
            tp.setTypeface(Typeface.DEFAULT_BOLD); tp.setTextSize(U * 0.038f);
            left(c, ym, card.right - U * 0.07f - tp.measureText(ym), fy, U * 0.038f, 0xBFFFFFFF, true, iw);
        }

        // ------------------------------------------------------------- 302 pages
        void taste(Canvas c, int W, int H, long T) {
            center(c, t("rc302_taste_head"), W / 2f, H * 0.24f, U * 0.06f, 0xE6FFFFFF, false, W * 0.9f);
            float e = ease(T, 150);
            int shown = motion == 0 ? Math.round(d.tasteAge * e) : d.tasteAge;
            center(c, String.valueOf(shown), W / 2f, H * 0.48f, U * 0.34f, acc, true, W * 0.94f);
            if (d.era > 0) multi(c, Nv105T.f("rc302_taste_sub", d.era), W, H * 0.56f, U * 0.05f, 0xFFFFFFFF, Layout.Alignment.ALIGN_CENTER);
            center(c, t("rc302_taste_note"), W / 2f, H * 0.72f, U * 0.034f, 0x99FFFFFF, false, W * 0.9f);
        }

        void genresPage(Canvas c, int W, int H, long T) {
            center(c, t("rc302_genre_head"), W / 2f, H * 0.17f, U * 0.07f, 0xFFFFFFFF, true, W * 0.9f);
            center(c, Nv105T.f("rc302_genre_count", d.genreTotal), W / 2f, H * 0.17f + U * 0.075f, U * 0.042f, 0xCCFFFFFF, false, W * 0.9f);
            float x0 = W * 0.08f, w = W * 0.84f, y = H * 0.27f, rowH = Math.min(U * 0.17f, H * 0.5f / Math.max(1, d.genres.size()));
            for (int i = 0; i < d.genres.size(); i++) {
                Nv302RcPure.GenreRank g = d.genres.get(i);
                boolean sel = i == genreSel;
                float e = ease(T, 100 * i);
                RectF r = new RectF(x0 + (1f - e) * W * 0.1f, y, x0 + w, y + rowH * 0.84f);
                p.setColor(sel ? Nv120.alpha(GENRE_ACC[i % GENRE_ACC.length], 64) : 0x22FFFFFF);
                c.drawRoundRect(r, rowH * 0.2f, rowH * 0.2f, p);
                if (sel) {
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, U * 0.004f));
                    p.setColor(GENRE_ACC[i % GENRE_ACC.length]);
                    c.drawRoundRect(r, rowH * 0.2f, rowH * 0.2f, p);
                    p.setStyle(Paint.Style.FILL);
                }
                left(c, String.valueOf(i + 1), r.left + rowH * 0.2f, r.centerY() + rowH * 0.13f, rowH * 0.36f,
                        GENRE_ACC[i % GENRE_ACC.length], true, rowH);
                Nv137Recap.Item gs = i < d.genreSongs.size() ? d.genreSongs.get(i) : null;
                float tx = r.left + rowH * 0.75f;
                left(c, g.name, tx, r.centerY() - (sel && gs != null ? rowH * 0.02f : -rowH * 0.1f), rowH * 0.3f, 0xFFFFFFFF, true, r.right - tx - rowH * 0.7f);
                if (sel && gs != null)
                    left(c, gs.title + (gs.sub != null ? " · " + gs.sub : ""), tx, r.centerY() + rowH * 0.26f, rowH * 0.19f, 0xCCFFFFFF, false, r.right - tx - rowH * 0.7f);
                if (sel) {   // equaliser mark on the playing genre
                    p.setColor(GENRE_ACC[i % GENRE_ACC.length]);
                    for (int b = 0; b < 3; b++) {
                        float bh = rowH * (motion == 0 ? 0.2f + 0.16f * (float) Math.abs(Math.sin(T / 240.0 + b * 1.7)) : 0.3f);
                        float bx = r.right - rowH * (0.62f - b * 0.18f);
                        c.drawRoundRect(new RectF(bx, r.centerY() - bh / 2f, bx + rowH * 0.09f, r.centerY() + bh / 2f), rowH * 0.04f, rowH * 0.04f, p);
                    }
                } else {
                    center(c, "\u203A", r.right - rowH * 0.3f, r.centerY() + rowH * 0.14f, rowH * 0.4f, 0x99FFFFFF, true, rowH);
                }
                hit(r, 10 + i);
                y += rowH;
            }
            center(c, t("rc302_genre_tap"), W / 2f, y + U * 0.05f, U * 0.036f, 0xBFFFFFFF, false, W * 0.9f);
            center(c, t("rc302_genre_src"), W / 2f, y + U * 0.105f, U * 0.03f, 0x80FFFFFF, false, W * 0.9f);
        }

        void heart(Canvas c, float cx, float cy, float r, int col) {
            Path h = new Path();
            h.moveTo(cx, cy + r * 0.85f);
            h.cubicTo(cx - r * 1.5f, cy - r * 0.1f, cx - r * 0.85f, cy - r * 1.15f, cx, cy - r * 0.45f);
            h.cubicTo(cx + r * 0.85f, cy - r * 1.15f, cx + r * 1.5f, cy - r * 0.1f, cx, cy + r * 0.85f);
            h.close();
            p.setColor(col);
            c.drawPath(h, p);
        }

        void statusPage(Canvas c, int W, int H, long T) {
            center(c, t("rc302_status_head"), W / 2f, H * 0.18f, U * 0.06f, 0xE6FFFFFF, false, W * 0.9f);
            float e = ease(T, 200);
            float bw = U * 0.52f, bh = U * 0.52f;
            RectF box = new RectF(W / 2f - bw / 2f, H * 0.26f, W / 2f + bw / 2f, H * 0.26f + bh);
            p.setColor(0x26FFFFFF);
            c.drawRoundRect(box, U * 0.06f, U * 0.06f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, U * 0.004f)); p.setColor(Nv120.alpha(acc, 170));
            c.drawRoundRect(box, U * 0.06f, U * 0.06f, p);
            p.setStyle(Paint.Style.FILL);
            // lid opening (full motion only; calm/static shows it open)
            float open = motion == 0 ? e : 1f;
            c.save();
            c.translate(box.left, box.top);
            c.rotate(-38f * open, 0, 0);
            p.setColor(Nv120.alpha(acc, 200));
            c.drawRoundRect(new RectF(0, -U * 0.05f, bw, 0), U * 0.025f, U * 0.025f, p);
            c.restore();
            float hr = U * 0.13f * (0.4f + 0.6f * open);
            float hy = box.centerY() + U * 0.02f - open * U * 0.1f;
            p.setShader(new RadialGradient(W / 2f, hy, hr * 2.4f, new int[]{Nv120.alpha(acc, Math.round(130 * open)), 0x00000000}, null, Shader.TileMode.CLAMP));
            c.drawCircle(W / 2f, hy, hr * 2.4f, p); p.setShader(null);
            heart(c, W / 2f, hy, hr, acc);
            center(c, t("rc302_st" + d.status), W / 2f, box.bottom + U * 0.17f, U * 0.11f, 0xFFFFFFFF, true, W * 0.92f);
            String desc;
            if (d.status == 0) desc = Nv105T.f("rc302_st0_d", d.genreTotal);
            else if (d.status == 1 && !d.genres.isEmpty())
                desc = Nv105T.f("rc302_st1_d", d.genres.get(0).name,
                        Nv302RcPure.sharePct(d.genres.get(0).weight, Math.max(1, d.totalMs)));
            else if (d.moodReal) {
                String[] moodKeys = {"md120_relax", "md120_energy", "md120_fire", "md120_mellow", "md120_calm", "md120_happy"};
                int mi = Nv302RcPure.argMax(d.moodMs);
                desc = Nv105T.f("rc302_st_mood_d", mi >= 0 ? t(moodKeys[mi]).toLowerCase(loc) : "");
            } else desc = t("rc302_st_est_d");
            multi(c, desc, W, box.bottom + U * 0.24f, U * 0.045f, 0xE6FFFFFF, Layout.Alignment.ALIGN_CENTER);
        }

        void countPage(Canvas c, int W, int H, long T) {
            int[] ranks = Nv302RcPure.countdownRanks(d.topSongs.size());
            if (countStep <= 0 || ranks.length == 0) {
                multi(c, Nv105T.f("rc302_count_head", d.songs), W, H * 0.18f, U * 0.075f, 0xFFFFFFFF, Layout.Alignment.ALIGN_CENTER);
                // collage of real favourite covers
                int cols = 4, rows = 3;
                float cell = Math.min(U * 0.2f, W * 0.84f / cols), gap = U * 0.02f;
                float x0 = (W - cols * cell - (cols - 1) * gap) / 2f, y0 = H * 0.34f;
                for (int i = 0; i < cols * rows && i < d.fav.size(); i++) {
                    float e = ease(T, 60 * i);
                    int al = Math.round(255 * e);
                    RectF r = new RectF(x0 + (i % cols) * (cell + gap), y0 + (i / cols) * (cell + gap),
                            x0 + (i % cols) * (cell + gap) + cell, y0 + (i / cols) * (cell + gap) + cell);
                    pic(c, d.fav.get(i).img, r, false, al, d.fav.get(i).title);
                }
                multi(c, t("rc302_count_sub"), W, y0 + rows * (cell + gap) + U * 0.05f, U * 0.045f, 0xE6FFFFFF, Layout.Alignment.ALIGN_CENTER);
                center(c, t("rc302_count_tap"), W / 2f, H * 0.86f, U * 0.038f, acc, true, W * 0.9f);
            } else {
                int rank = ranks[Math.min(countStep, ranks.length) - 1];
                Nv137Recap.Item it = d.topSongs.get(rank - 1);
                float e = ease(T, 0);
                center(c, rank == 1 ? t("rc302_top1_head") : "#" + rank, W / 2f, H * 0.17f, U * 0.065f, acc, true, W * 0.9f);
                float cov = U * 0.58f * (motion == 0 ? 0.8f + 0.2f * e : 1f);
                RectF cr = new RectF(W / 2f - cov / 2f, H * 0.22f, W / 2f + cov / 2f, H * 0.22f + cov);
                p.setShader(new RadialGradient(cr.centerX(), cr.centerY(), cov, new int[]{Nv120.alpha(acc, 110), 0x00000000}, null, Shader.TileMode.CLAMP));
                c.drawCircle(cr.centerX(), cr.centerY(), cov, p); p.setShader(null);
                pic(c, it.img, cr, false, 255, it.title);
                center(c, "#" + rank, cr.right - U * 0.02f, cr.top + U * 0.06f, U * 0.09f, 0xFFFFFFFF, true, U * 0.3f);
                float y = cr.bottom + U * 0.1f;
                center(c, it.title, W / 2f, y, U * 0.062f, 0xFFFFFFFF, true, W * 0.88f);
                if (it.sub != null) center(c, it.sub, W / 2f, y + U * 0.06f, U * 0.042f, 0xCCFFFFFF, false, W * 0.88f);
                center(c, Nv105T.f("rc302_song_plays", it.plays), W / 2f, y + U * 0.14f, U * 0.045f, acc, true, W * 0.9f);
                if (it.topMonth >= 0 && it.firstAt > 0)
                    center(c, Nv105T.f("rc302_song_month", monthName(it.topMonth),
                            monthName(Integer.parseInt(utcFmt("M", it.firstAt)) - 1)),
                            W / 2f, y + U * 0.2f, U * 0.038f, 0xBFFFFFFF, false, W * 0.92f);
                center(c, t("rc302_count_tap"), W / 2f, H * 0.88f, U * 0.036f, 0x99FFFFFF, false, W * 0.9f);
            }
            hit(new RectF(0, H * 0.12f, W, H * 0.92f), ACT_COUNT);
        }

        void playlistPage(Canvas c, int W, int H, long T) {
            multi(c, t("rc302_pl_head"), W, H * 0.16f, U * 0.065f, 0xFFFFFFFF, Layout.Alignment.ALIGN_CENTER);
            float cw = W * 0.84f, ch = U * 0.54f;
            RectF card = new RectF((W - cw) / 2f, H * 0.28f, (W + cw) / 2f, H * 0.28f + ch);
            p.setColor(0x26FFFFFF); c.drawRoundRect(card, U * 0.05f, U * 0.05f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, U * 0.004f)); p.setColor(Nv120.alpha(acc, 160));
            c.drawRoundRect(card, U * 0.05f, U * 0.05f, p); p.setStyle(Paint.Style.FILL);
            float cov = ch * 0.72f;
            RectF cr = new RectF(card.left + U * 0.05f, card.centerY() - cov / 2f, card.left + U * 0.05f + cov, card.centerY() + cov / 2f);
            pic(c, d.fav.isEmpty() ? null : d.fav.get(0).img, cr, false, 255, d.fav.isEmpty() ? null : d.fav.get(0).title);
            float tx = cr.right + U * 0.05f, tw = card.right - U * 0.05f - tx;
            left(c, Nv105T.f("rc302_pl_name", d.year), tx, card.centerY() - U * 0.03f, U * 0.052f, 0xFFFFFFFF, true, tw);
            left(c, Nv105T.f("rc302_pl_sub", d.fav.size()), tx, card.centerY() + U * 0.045f, U * 0.038f, 0xCCFFFFFF, false, tw);
            // first rows of the real rank order
            float y = card.bottom + U * 0.08f, rowH = U * 0.1f;
            for (int i = 0; i < Math.min(4, d.fav.size()); i++) {
                Nv137Recap.Item it = d.fav.get(i);
                left(c, String.valueOf(i + 1), W * 0.1f, y, U * 0.042f, acc, true, U * 0.08f);
                left(c, it.title + (it.sub != null ? " · " + it.sub : ""), W * 0.18f, y, U * 0.042f, 0xF2FFFFFF, false, W * 0.72f);
                y += rowH;
            }
            String label = playlistState == 2 ? "\u2713 " + t("rc302_added") : t("rc302_add_coll");
            tp.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); tp.setTextSize(U * 0.042f);
            float pw = tp.measureText(label) + U * 0.18f, ph = U * 0.115f;
            RectF btn = new RectF((W - pw) / 2f, y + U * 0.04f, (W + pw) / 2f, y + U * 0.04f + ph);
            p.setColor(playlistState == 2 ? 0x33FFFFFF : acc);
            c.drawRoundRect(btn, ph / 2f, ph / 2f, p);
            center(c, label, W / 2f, btn.centerY() + U * 0.015f, U * 0.042f, playlistState == 2 ? 0xFFFFFFFF : 0xFF04121F, true, pw);
            if (playlistState == 0) hit(btn, ACT_PL_ADD);
        }

        void locPage(Canvas c, int W, int H, long T) {
            center(c, t("rc302_loc_head"), W / 2f, H * 0.145f, U * 0.052f, 0xE6FFFFFF, false, W * 0.9f);
            // ticket stub (311: slimmer, the 3D stage below it is the picture now)
            float tw2 = W * 0.8f, th = U * 0.17f;
            RectF ticket = new RectF((W - tw2) / 2f, H * 0.165f, (W + tw2) / 2f, H * 0.165f + th);
            p.setColor(0x26FFFFFF); c.drawRoundRect(ticket, U * 0.04f, U * 0.04f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, U * 0.004f)); p.setColor(Nv120.alpha(acc, 170));
            c.drawRoundRect(ticket, U * 0.04f, U * 0.04f, p);
            p.setStrokeWidth(Math.max(1f, U * 0.003f)); p.setColor(0x66FFFFFF);
            float px = ticket.left + tw2 * 0.78f;
            for (float yy = ticket.top + U * 0.025f; yy < ticket.bottom - U * 0.015f; yy += U * 0.04f)
                c.drawLine(px, yy, px, yy + U * 0.022f, p);
            p.setStyle(Paint.Style.FILL);
            multi(c, t("rc302_loc_ticket"), W, ticket.top + U * 0.045f, U * 0.038f, 0xF2FFFFFF, Layout.Alignment.ALIGN_CENTER);
            center(c, String.valueOf(d.year), px + tw2 * 0.11f, ticket.centerY() + U * 0.018f, U * 0.046f, acc, true, tw2 * 0.2f);
            // layout anchored from the bottom: song card above the share pill,
            // title + reason above the card, the stage fills what is between
            float cardH = U * 0.26f, cardTop = H - U * 0.61f;
            float titleY = cardTop - U * 0.34f, descY = cardTop - U * 0.185f;
            RectF scene = new RectF(W * 0.04f, ticket.bottom + U * 0.055f, W * 0.96f, titleY - U * 0.055f);
            if (scene.height() < U * 0.16f) scene.bottom = scene.top + U * 0.16f;
            if (!drawingExport) locScene.set(scene);   // 311: drag-start zone for look-around
            locScene3D(c, scene, T);
            if (!drawingExport && Nv311RcPure.lookDragEnabled(motion)) {
                String hint = t("rc311_loc_look");
                tp.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); tp.setTextSize(U * 0.032f);
                float hw = tp.measureText(hint) + U * 0.09f, hh = U * 0.075f;
                RectF pill = new RectF(scene.centerX() - hw / 2f, scene.bottom - hh - U * 0.03f,
                        scene.centerX() + hw / 2f, scene.bottom - U * 0.03f);
                p.setColor(0x9902060F); c.drawRoundRect(pill, hh / 2f, hh / 2f, p);
                center(c, hint, scene.centerX(), pill.centerY() + U * 0.012f, U * 0.032f, 0xF2FFFFFF, true, hw);
            }
            multi(c, t("rc302_loc" + d.location), W, titleY, U * 0.058f, 0xFFFFFFFF, Layout.Alignment.ALIGN_CENTER);
            String desc;
            if (d.location == 1) {
                long night = 0;
                for (int h = 0; h < 24; h++) if (h >= 22 || h < 4) night += d.hourMs[h];
                desc = Nv105T.f("rc302_loc1_d", Nv302RcPure.sharePct(night, Math.max(1, d.totalMs)));
            } else desc = t("rc302_loc" + d.location + "_d");
            multi(c, desc, W, descY, U * 0.04f, 0xE6FFFFFF, Layout.Alignment.ALIGN_CENTER);
            // swipeable song card (real favourites) — swipe/tap unchanged by 311
            int n = locCount();
            if (n > 0) {
                Nv137Recap.Item it = d.fav.get(Math.min(locIdx, n - 1));
                float cw = W * 0.78f;
                RectF card = new RectF((W - cw) / 2f, cardTop, (W + cw) / 2f, cardTop + cardH);
                p.setColor(0x26FFFFFF); c.drawRoundRect(card, U * 0.045f, U * 0.045f, p);
                float cov = cardH * 0.74f;
                RectF cr = new RectF(card.left + U * 0.04f, card.centerY() - cov / 2f, card.left + U * 0.04f + cov, card.centerY() + cov / 2f);
                pic(c, it.img, cr, false, 255, it.title);
                float tx = cr.right + U * 0.04f, tw3 = card.right - U * 0.04f - tx;
                left(c, it.title, tx, card.centerY() - U * 0.015f, U * 0.045f, 0xFFFFFFFF, true, tw3);
                if (it.sub != null) left(c, it.sub, tx, card.centerY() + U * 0.05f, U * 0.036f, 0xCCFFFFFF, false, tw3);
                hit(card, ACT_LOC);
                dots(c, W, card.bottom + U * 0.05f, n, Math.min(locIdx, n - 1));
                center(c, t("rc302_loc_swipe"), W / 2f, card.bottom + U * 0.105f, U * 0.032f, 0x99FFFFFF, false, W * 0.9f);
            }
        }

        // ------------------------------------------------------------- 311 lokasi 3D
        // Layered Canvas stage per location metaphor. Dragging horizontally on the
        // scene shifts the viewpoint (locLook): far layers move a little, near layers
        // a lot (Nv311RcPure.parallaxShift). Dikurangi = reduced amplitude + still
        // lights; Mati/Efisien = still frame, no look-around (old swipe stays).
        float pxShift(float depth, RectF r) {
            return Nv311RcPure.parallaxShift(locLook, depth, r.width() * 0.16f, motion);
        }

        float rnd311(int i, int salt) {
            double v = Math.sin(i * 127.1 + salt * 311.7) * 43758.5453;
            return (float) (v - Math.floor(v));
        }

        void sceneSky(Canvas c, RectF r, int top, int bottom) {
            p.setShader(new LinearGradient(0, r.top, 0, r.bottom, top, bottom, Shader.TileMode.CLAMP));
            c.drawRect(r, p);
            p.setShader(null);
        }

        void sceneStars(Canvas c, RectF r, float shift, int alpha) {
            for (int i = 0; i < 42; i++) {
                float x = r.left - r.width() * 0.18f + sx[i] * r.width() * 1.36f + shift;
                float y = r.top + sy[i] * r.height() * 0.55f;
                p.setColor(Nv120.alpha(0xFFFFFFFF, Math.round(alpha * (0.35f + 0.65f * rnd311(i, 3)))));
                c.drawCircle(x, y, Math.max(1f, U * 0.0035f * sr[i]), p);
            }
        }

        void sceneGlow(Canvas c, float x, float y, float rad, int col, int alpha) {
            p.setShader(new RadialGradient(x, y, rad,
                    new int[]{Nv120.alpha(col, alpha), 0x00000000}, null, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, rad, p);
            p.setShader(null);
        }

        /** Silhouette ridge/hills along a horizon line, wider than the scene for parallax travel. */
        void sceneRidge(Canvas c, RectF r, float horizon, float amp, float shift, int col, int salt) {
            Path path = new Path();
            float x0 = r.left - r.width() * 0.25f + shift, x1 = r.right + r.width() * 0.25f + shift;
            path.moveTo(x0, r.bottom);
            int steps = 14;
            for (int i = 0; i <= steps; i++) {
                float x = x0 + (x1 - x0) * i / steps;
                float y = horizon - amp * (0.35f + 0.65f * rnd311(i, salt));
                path.lineTo(x, y);
            }
            path.lineTo(x1, r.bottom);
            path.close();
            p.setColor(col);
            c.drawPath(path, p);
        }

        void locScene3D(Canvas c, RectF r, long T) {
            long TT = motion == 0 ? T : 2500L;   // Dikurangi/Mati: lights & crowd hold still
            int save = c.save();
            Path clip = new Path();
            clip.addRoundRect(r, U * 0.045f, U * 0.045f, Path.Direction.CW);
            c.clipPath(clip);
            switch (d.location) {
                case 0: sceneBoat(c, r, TT); break;
                case 1: sceneTrain(c, r, TT); break;
                case 3: sceneCafe(c, r, TT); break;
                case 4: sceneRoad(c, r, TT); break;
                case 5: sceneLibrary(c, r, TT); break;
                default: sceneFestival(c, r, TT); break;   // 2 = panggung festival
            }
            // soft floor shade so the hint pill stays readable over every scene
            p.setShader(new LinearGradient(0, r.bottom - r.height() * 0.3f, 0, r.bottom,
                    0x00000000, 0x66000000, Shader.TileMode.CLAMP));
            c.drawRect(r.left, r.bottom - r.height() * 0.3f, r.right, r.bottom, p);
            p.setShader(null);
            c.restoreToCount(save);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, U * 0.004f));
            p.setColor(Nv120.alpha(acc, 150));
            c.drawRoundRect(r, U * 0.045f, U * 0.045f, p);
            p.setStyle(Paint.Style.FILL);
        }

        /** 2 — front row at a festival: truss stage, LED screen, spotlights, crowd. */
        void sceneFestival(Canvas c, RectF r, long T) {
            float w = r.width(), h = r.height();
            sceneSky(c, r, 0xFF050B18, 0xFF0E2E4A);
            sceneStars(c, r, pxShift(0.08f, r), 170);
            float horizon = r.top + h * 0.66f;
            sceneRidge(c, r, horizon, h * 0.1f, pxShift(0.15f, r), 0xFF081A2E, 21);
            float cx = r.centerX() + pxShift(0.35f, r);
            float sw = w * 0.54f, stageTop = r.top + h * 0.14f, floor = r.top + h * 0.68f;
            sceneGlow(c, cx, r.top + h * 0.42f, w * 0.42f, acc, 70);
            // LED screen with a live equaliser (still bars when motion is reduced/off)
            RectF screen = new RectF(cx - sw * 0.31f, r.top + h * 0.23f, cx + sw * 0.31f, floor - h * 0.05f);
            p.setShader(new LinearGradient(screen.left, screen.top, screen.right, screen.bottom,
                    0xFF0A3A3A, 0xFF0E5A6E, Shader.TileMode.CLAMP));
            c.drawRoundRect(screen, U * 0.02f, U * 0.02f, p);
            p.setShader(null);
            int bars = 11;
            for (int i = 0; i < bars; i++) {
                float bw = screen.width() / bars;
                float bh = screen.height() * (0.25f + 0.6f * (0.5f + 0.5f * (float) Math.sin(T / 260.0 + i * 1.3)));
                p.setColor(Nv120.alpha(i % 3 == 0 ? 0xFFFFD27A : acc, 215));
                c.drawRoundRect(new RectF(screen.left + i * bw + bw * 0.18f, screen.bottom - bh,
                        screen.left + (i + 1) * bw - bw * 0.18f, screen.bottom - h * 0.02f), bw * 0.2f, bw * 0.2f, p);
            }
            // side screens on the towers
            for (int s = -1; s <= 1; s += 2) {
                RectF side = new RectF(cx + s * sw * 0.5f - w * 0.045f, r.top + h * 0.26f,
                        cx + s * sw * 0.5f + w * 0.045f, r.top + h * 0.52f);
                p.setColor(0xFF0A3448);
                c.drawRoundRect(side, U * 0.015f, U * 0.015f, p);
                p.setColor(Nv120.alpha(acc, 190));
                c.drawCircle(side.centerX(), side.top + side.height() * 0.34f, w * 0.016f, p);
                c.drawRoundRect(new RectF(side.centerX() - w * 0.02f, side.top + side.height() * 0.48f,
                        side.centerX() + w * 0.02f, side.bottom - side.height() * 0.12f), w * 0.01f, w * 0.01f, p);
            }
            // truss towers + roof + top beam
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(2f, U * 0.006f)); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xFFCFE8FF);
            for (int s = -1; s <= 1; s += 2) {
                float tx = cx + s * sw * 0.5f;
                c.drawLine(tx - w * 0.022f, stageTop, tx - w * 0.022f, floor, p);
                c.drawLine(tx + w * 0.022f, stageTop, tx + w * 0.022f, floor, p);
                for (int i = 0; i < 5; i++) {
                    float y0 = stageTop + (floor - stageTop) * i / 5f, y1 = stageTop + (floor - stageTop) * (i + 1) / 5f;
                    c.drawLine(tx - w * 0.022f, y0, tx + w * 0.022f, y1, p);
                    c.drawLine(tx + w * 0.022f, y0, tx - w * 0.022f, y1, p);
                }
            }
            c.drawLine(cx - sw * 0.56f, stageTop, cx + sw * 0.56f, stageTop, p);
            p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
            Path roof = new Path();
            roof.moveTo(cx - sw * 0.58f, stageTop + h * 0.015f);
            roof.lineTo(cx, stageTop - h * 0.075f);
            roof.lineTo(cx + sw * 0.58f, stageTop + h * 0.015f);
            roof.lineTo(cx + sw * 0.5f, stageTop + h * 0.05f);
            roof.lineTo(cx - sw * 0.5f, stageTop + h * 0.05f);
            roof.close();
            p.setColor(0xFF071627);
            c.drawPath(roof, p);
            // performer silhouette + mic stand on the stage floor
            float py = floor - h * 0.02f, ph = h * 0.2f;
            p.setColor(0xFF02070F);
            c.drawCircle(cx, py - ph, h * 0.045f, p);
            Path body = new Path();
            body.moveTo(cx - h * 0.05f, py);
            body.lineTo(cx - h * 0.035f, py - ph * 0.72f);
            body.lineTo(cx + h * 0.035f, py - ph * 0.72f);
            body.lineTo(cx + h * 0.05f, py);
            body.close();
            c.drawPath(body, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(2f, U * 0.005f)); p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(cx + h * 0.03f, py - ph * 0.62f, cx + h * 0.11f, py - ph * 0.88f, p);   // raised arm
            c.drawLine(cx - h * 0.1f, py, cx - h * 0.1f, py - ph * 0.95f, p);                  // mic stand
            p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
            c.drawCircle(cx - h * 0.1f, py - ph * 0.98f, h * 0.022f, p);
            // stage platform in perspective (nearer layer, shifts more)
            float pcx = r.centerX() + pxShift(0.5f, r);
            Path plat = new Path();
            plat.moveTo(pcx - sw * 0.5f, floor);
            plat.lineTo(pcx + sw * 0.5f, floor);
            plat.lineTo(pcx + sw * 0.66f, floor + h * 0.1f);
            plat.lineTo(pcx - sw * 0.66f, floor + h * 0.1f);
            plat.close();
            p.setColor(0xFF04101F);
            c.drawPath(plat, p);
            p.setColor(Nv120.alpha(acc, 200));
            c.drawRect(pcx - sw * 0.66f, floor + h * 0.1f, pcx + sw * 0.66f, floor + h * 0.115f, p);
            // speaker stacks flanking the stage
            float scx = r.centerX() + pxShift(0.55f, r);
            for (int s = -1; s <= 1; s += 2) {
                float bx = scx + s * w * 0.38f;
                for (int i = 0; i < 3; i++) {
                    RectF box = new RectF(bx - w * 0.045f, floor - h * 0.16f * (i + 1),
                            bx + w * 0.045f, floor - h * 0.16f * i - h * 0.012f);
                    p.setColor(0xFF050D18);
                    c.drawRoundRect(box, U * 0.012f, U * 0.012f, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, U * 0.004f));
                    p.setColor(Nv120.alpha(acc, 150));
                    c.drawCircle(box.centerX(), box.centerY(), w * 0.026f, p);
                    c.drawCircle(box.centerX(), box.centerY(), w * 0.011f, p);
                    p.setStyle(Paint.Style.FILL);
                }
            }
            // spotlights sweeping from the beam into the crowd
            int[] beamCol = {acc, 0xFF7FE0FF, 0xFFFFD27A, 0xFF9FFFE0};
            for (int i = 0; i < 4; i++) {
                float ox = cx + (i - 1.5f) * sw * 0.3f, oy = stageTop + h * 0.03f;
                float sway = motion == 0 ? (float) Math.sin(T / 1100.0 + i * 1.7) : (i - 1.5f) * 0.35f;
                float tx2 = r.centerX() + pxShift(0.8f, r) + (i - 1.5f) * w * 0.22f + sway * w * 0.13f;
                Path beam = new Path();
                beam.moveTo(ox, oy);
                beam.lineTo(tx2 - w * 0.055f, r.bottom);
                beam.lineTo(tx2 + w * 0.055f, r.bottom);
                beam.close();
                p.setColor(Nv120.alpha(beamCol[i], 42));
                c.drawPath(beam, p);
                sceneGlow(c, ox, oy, w * 0.045f, beamCol[i], 190);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(ox, oy, Math.max(2f, U * 0.007f), p);
            }
            // beam light dots
            for (int i = 0; i < 9; i++) {
                float x = cx - sw * 0.48f + sw * 0.96f * i / 8f;
                int a = motion == 0 ? 130 + (int) (110 * (0.5 + 0.5 * Math.sin(T / 320.0 + i * 2.1))) : 200;
                p.setColor(Nv120.alpha(i % 2 == 0 ? acc : 0xFFFFD27A, a));
                c.drawCircle(x, stageTop + h * 0.045f, Math.max(2f, U * 0.006f), p);
            }
            // crowd silhouettes: back row, then the near front row (most parallax)
            crowdRow(c, r, r.bottom - h * 0.1f, h * 0.05f, pxShift(0.75f, r), 0xFF06121F, T, 7);
            crowdRow(c, r, r.bottom + h * 0.04f, h * 0.075f, pxShift(1f, r), 0xFF02070F, T, 13);
        }

        void crowdRow(Canvas c, RectF r, float baseY, float headR, float shift, int col, long T, int salt) {
            float w = r.width();
            int n = 17;
            p.setColor(col);
            for (int i = 0; i < n; i++) {
                float x = r.left - w * 0.22f + shift + w * 1.44f * i / (n - 1) + (rnd311(i, salt) - 0.5f) * w * 0.02f;
                float bob = motion == 0 ? (float) Math.sin(T / 300.0 + i * 1.9 + salt) * headR * 0.22f : 0f;
                float hy = baseY - headR * 1.7f + bob + (rnd311(i, salt + 1) - 0.5f) * headR * 0.5f;
                c.drawCircle(x, hy, headR * (0.85f + 0.3f * rnd311(i, salt + 2)), p);
                c.drawRoundRect(new RectF(x - headR * 1.45f, hy + headR * 0.75f, x + headR * 1.45f, r.bottom + headR),
                        headR, headR, p);
                if (i % 4 == salt % 4) {   // raised arm + glowing phone
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(headR * 0.42f); p.setStrokeCap(Paint.Cap.ROUND);
                    p.setColor(col);
                    c.drawLine(x + headR * 0.9f, hy + headR * 1.1f, x + headR * 1.7f, hy - headR * 1.5f, p);
                    p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
                    p.setColor(Nv120.alpha(0xFFEAF6FF, 235));
                    c.drawRoundRect(new RectF(x + headR * 1.45f, hy - headR * 2.15f,
                            x + headR * 1.95f, hy - headR * 1.45f), headR * 0.12f, headR * 0.12f, p);
                    p.setColor(col);
                }
            }
        }

        /** 0 — boat between islands. */
        void sceneBoat(Canvas c, RectF r, long T) {
            float w = r.width(), h = r.height(), horizon = r.top + h * 0.52f;
            sceneSky(c, r, 0xFF06283D, 0xFF0B4A5E);
            sceneStars(c, r, pxShift(0.08f, r), 110);
            float sunX = r.centerX() + w * 0.24f + pxShift(0.1f, r);
            sceneGlow(c, sunX, horizon - h * 0.14f, w * 0.2f, 0xFFFFD27A, 150);
            p.setColor(0xFFFFE9B8);
            c.drawCircle(sunX, horizon - h * 0.14f, h * 0.075f, p);
            sceneRidge(c, r, horizon, h * 0.2f, pxShift(0.18f, r), 0xFF07303E, 31);
            // sea
            p.setShader(new LinearGradient(0, horizon, 0, r.bottom, 0xFF0A4258, 0xFF041E2E, Shader.TileMode.CLAMP));
            c.drawRect(r.left, horizon, r.right, r.bottom, p);
            p.setShader(null);
            p.setColor(Nv120.alpha(0xFFFFD27A, 90));
            c.drawRect(sunX - w * 0.035f, horizon, sunX + w * 0.035f, r.bottom, p);   // sun path on water
            // boat (mid layer)
            float bx = r.centerX() - w * 0.05f + pxShift(0.42f, r), by = horizon + h * 0.16f;
            float bob = motion == 0 ? (float) Math.sin(T / 900.0) * h * 0.012f : 0f;
            by += bob;
            p.setColor(0xFF02070F);
            Path hull = new Path();
            hull.moveTo(bx - w * 0.17f, by);
            hull.lineTo(bx + w * 0.19f, by);
            hull.lineTo(bx + w * 0.12f, by + h * 0.09f);
            hull.lineTo(bx - w * 0.1f, by + h * 0.09f);
            hull.close();
            c.drawPath(hull, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(2f, U * 0.006f)); p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(bx, by, bx, by - h * 0.34f, p);
            p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
            Path sail = new Path();
            sail.moveTo(bx + w * 0.012f, by - h * 0.33f);
            sail.lineTo(bx + w * 0.012f, by - h * 0.03f);
            sail.lineTo(bx + w * 0.15f, by - h * 0.03f);
            sail.close();
            p.setColor(0xFFF2F7FF);
            c.drawPath(sail, p);
            Path sail2 = new Path();
            sail2.moveTo(bx - w * 0.012f, by - h * 0.28f);
            sail2.lineTo(bx - w * 0.012f, by - h * 0.03f);
            sail2.lineTo(bx - w * 0.11f, by - h * 0.03f);
            sail2.close();
            p.setColor(Nv120.alpha(acc, 225));
            c.drawPath(sail2, p);
            sceneGlow(c, bx + w * 0.05f, by - h * 0.02f, w * 0.05f, 0xFFFFD27A, 200);   // boat lamp
            // waves, two depths
            for (int layer = 0; layer < 2; layer++) {
                float depth = layer == 0 ? 0.6f : 0.95f;
                float wy = horizon + h * (0.3f + layer * 0.17f);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(2f, U * (0.005f + layer * 0.003f)));
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(Nv120.alpha(0xFFBFEFFF, layer == 0 ? 110 : 170));
                float shift = pxShift(depth, r) + (motion == 0 ? (T / (layer == 0 ? 60f : 38f)) % (w * 0.09f) : 0f);
                for (int i = 0; i < 12; i++) {
                    float x = r.left - w * 0.2f + shift + i * w * 0.12f;
                    float ww = w * (0.045f + layer * 0.02f);
                    Path wave = new Path();
                    wave.moveTo(x, wy);
                    wave.quadTo(x + ww * 0.5f, wy - h * 0.025f, x + ww, wy);
                    c.drawPath(wave, p);
                }
                p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
            }
        }

        /** 1 — night train through the city. */
        void sceneTrain(Canvas c, RectF r, long T) {
            float w = r.width(), h = r.height(), horizon = r.top + h * 0.68f;
            sceneSky(c, r, 0xFF02060F, 0xFF0B1B33);
            sceneStars(c, r, pxShift(0.08f, r), 190);
            float moonX = r.centerX() + w * 0.3f + pxShift(0.1f, r), moonY = r.top + h * 0.2f;
            sceneGlow(c, moonX, moonY, w * 0.13f, 0xFFDDE6FF, 120);
            p.setColor(0xFFF2F4FF);
            c.drawCircle(moonX, moonY, h * 0.07f, p);
            p.setColor(0xFF0B1B33);
            c.drawCircle(moonX + h * 0.035f, moonY - h * 0.02f, h * 0.06f, p);
            // far skyline with lit windows
            float shift = pxShift(0.18f, r);
            for (int i = 0; i < 16; i++) {
                float bw = w * 0.11f, x = r.left - w * 0.25f + shift + i * bw;
                float bh = h * (0.22f + 0.4f * rnd311(i, 41));
                p.setColor(0xFF071627);
                c.drawRect(x, horizon - bh, x + bw * 0.86f, horizon, p);
                for (int wy = 0; wy < 5; wy++) for (int wx = 0; wx < 3; wx++) {
                    if (rnd311(i * 15 + wy * 3 + wx, 42) < 0.45f) continue;
                    p.setColor(Nv120.alpha(0xFFFFD27A, 200));
                    c.drawRect(x + bw * (0.14f + wx * 0.28f), horizon - bh + h * 0.04f + wy * bh * 0.17f,
                            x + bw * (0.28f + wx * 0.28f), horizon - bh + h * 0.075f + wy * bh * 0.17f, p);
                }
            }
            // train (mid layer)
            float tx = r.centerX() + pxShift(0.45f, r), ty = horizon - h * 0.3f, tw = w * 0.86f, th2 = h * 0.3f;
            sceneGlow(c, tx, ty + th2 * 0.5f, w * 0.4f, acc, 45);
            RectF train = new RectF(tx - tw / 2f, ty, tx + tw / 2f, ty + th2);
            p.setColor(0xFF0A2233);
            c.drawRoundRect(train, h * 0.06f, h * 0.06f, p);
            p.setColor(acc);
            c.drawRect(train.left, train.top + th2 * 0.72f, train.right, train.top + th2 * 0.8f, p);
            int wins = 7;
            for (int i = 0; i < wins; i++) {
                float wx = train.left + tw * (0.05f + i * 0.135f);
                p.setColor(0xFFFFE9B8);
                c.drawRoundRect(new RectF(wx, train.top + th2 * 0.2f, wx + tw * 0.095f, train.top + th2 * 0.58f),
                        h * 0.025f, h * 0.025f, p);
                if (i % 2 == 0) {   // passenger silhouettes
                    p.setColor(0xFF33200E);
                    c.drawCircle(wx + tw * 0.047f, train.top + th2 * 0.44f, th2 * 0.1f, p);
                }
            }
            p.setColor(0xFF02070F);
            for (int i = 0; i < 6; i++)
                c.drawCircle(train.left + tw * (0.1f + i * 0.16f), train.bottom + h * 0.015f, h * 0.035f, p);
            // headlight beam
            Path beam = new Path();
            beam.moveTo(train.right, train.top + th2 * 0.55f);
            beam.lineTo(train.right + w * 0.3f, train.bottom + h * 0.12f);
            beam.lineTo(train.right + w * 0.3f, train.top + th2 * 0.25f);
            beam.close();
            p.setColor(Nv120.alpha(0xFFFFE9B8, 55));
            c.drawPath(beam, p);
            // tracks in perspective + near lamp posts
            p.setColor(0xFF04101F);
            c.drawRect(r.left, horizon + h * 0.04f, r.right, r.bottom, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(2f, U * 0.005f)); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Nv120.alpha(0xFFCFE8FF, 160));
            float vx = r.centerX() + pxShift(0.65f, r);
            c.drawLine(vx - w * 0.06f, horizon + h * 0.05f, vx - w * 0.42f, r.bottom, p);
            c.drawLine(vx + w * 0.06f, horizon + h * 0.05f, vx + w * 0.42f, r.bottom, p);
            for (int i = 0; i < 5; i++) {
                float f = i / 4f, y = horizon + h * 0.07f + (r.bottom - horizon) * f * f;
                float half = w * (0.08f + 0.36f * f * f);
                c.drawLine(vx - half, y, vx + half, y, p);
            }
            p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
            float lampShift = pxShift(1f, r);
            for (int i = 0; i < 3; i++) {
                float x = r.left + w * (0.08f + i * 0.42f) + lampShift;
                float top = r.top + h * 0.34f;
                p.setColor(0xFF02070F);
                c.drawRect(x - U * 0.006f, top, x + U * 0.006f, r.bottom, p);
                sceneGlow(c, x, top, w * 0.07f, 0xFFFFD27A, 170);
                p.setColor(0xFFFFE9B8);
                c.drawCircle(x, top, Math.max(2.5f, U * 0.01f), p);
            }
        }

        /** 3 — café while it rains. */
        void sceneCafe(Canvas c, RectF r, long T) {
            float w = r.width(), h = r.height();
            sceneSky(c, r, 0xFF140E08, 0xFF33200E);
            // rainy window behind (far layer): panes + blurred city lights
            float shift = pxShift(0.15f, r);
            RectF win = new RectF(r.left + w * 0.08f + shift, r.top + h * 0.1f, r.right - w * 0.08f + shift, r.top + h * 0.72f);
            p.setShader(new LinearGradient(0, win.top, 0, win.bottom, 0xFF0E2E4A, 0xFF1A3A4A, Shader.TileMode.CLAMP));
            c.drawRoundRect(win, U * 0.03f, U * 0.03f, p);
            p.setShader(null);
            for (int i = 0; i < 22; i++) {
                float x = win.left + rnd311(i, 51) * win.width(), y = win.top + rnd311(i, 52) * win.height();
                sceneGlow(c, x, y, w * 0.035f, i % 3 == 0 ? 0xFF7FE0FF : 0xFFFFD27A, 110);
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(2f, U * 0.007f));
            p.setColor(0xFF1E1208);
            c.drawRoundRect(win, U * 0.03f, U * 0.03f, p);
            c.drawLine(win.centerX(), win.top, win.centerX(), win.bottom, p);
            c.drawLine(win.left, win.centerY(), win.right, win.centerY(), p);
            p.setStyle(Paint.Style.FILL);
            // awning (mid layer)
            float ax = r.centerX() + pxShift(0.4f, r);
            Path awn = new Path();
            awn.moveTo(ax - w * 0.46f, r.top + h * 0.16f);
            awn.lineTo(ax + w * 0.46f, r.top + h * 0.16f);
            awn.lineTo(ax + w * 0.42f, r.top + h * 0.3f);
            for (int i = 6; i >= 0; i--) {
                float x = ax - w * 0.42f + w * 0.84f * i / 6f;
                awn.quadTo(x + w * 0.07f, r.top + h * 0.36f, x, r.top + h * 0.3f);
            }
            awn.close();
            p.setColor(0xFF06302B);
            c.drawPath(awn, p);
            p.setColor(Nv120.alpha(acc, 160));
            c.drawRect(ax - w * 0.46f, r.top + h * 0.16f, ax + w * 0.46f, r.top + h * 0.185f, p);
            // hanging lamps
            float lampShift = pxShift(0.55f, r);
            for (int i = 0; i < 3; i++) {
                float x = r.centerX() + (i - 1) * w * 0.28f + lampShift;
                float sway = motion == 0 ? (float) Math.sin(T / 1400.0 + i * 2.0) * w * 0.008f : 0f;
                float ly = r.top + h * 0.44f;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, U * 0.004f));
                p.setColor(0xFF02070F);
                c.drawLine(x, r.top + h * 0.3f, x + sway, ly, p);
                p.setStyle(Paint.Style.FILL);
                sceneGlow(c, x + sway, ly + h * 0.03f, w * 0.09f, 0xFFFFD27A, 165);
                Path shade = new Path();
                shade.moveTo(x + sway - w * 0.04f, ly + h * 0.045f);
                shade.lineTo(x + sway, ly - h * 0.02f);
                shade.lineTo(x + sway + w * 0.04f, ly + h * 0.045f);
                shade.close();
                p.setColor(0xFF02070F);
                c.drawPath(shade, p);
                p.setColor(0xFFFFE9B8);
                c.drawCircle(x + sway, ly + h * 0.05f, Math.max(2.5f, U * 0.009f), p);
            }
            // table + cup silhouette (near-mid)
            float tx = r.centerX() + pxShift(0.7f, r), ty = r.bottom - h * 0.2f;
            p.setColor(0xFF02070F);
            c.drawOval(new RectF(tx - w * 0.24f, ty - h * 0.035f, tx + w * 0.24f, ty + h * 0.035f), p);
            c.drawRect(tx - U * 0.008f, ty, tx + U * 0.008f, r.bottom, p);
            c.drawRoundRect(new RectF(tx - w * 0.055f, ty - h * 0.13f, tx + w * 0.055f, ty - h * 0.03f),
                    U * 0.015f, U * 0.015f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(2f, U * 0.006f)); p.setStrokeCap(Paint.Cap.ROUND);
            c.drawArc(new RectF(tx + w * 0.04f, ty - h * 0.115f, tx + w * 0.1f, ty - h * 0.045f), -70f, 140f, false, p);
            p.setColor(Nv120.alpha(0xFFFFFFFF, 150));
            for (int i = 0; i < 2; i++) {
                float sx2 = tx + (i - 0.5f) * w * 0.045f;
                float rise = motion == 0 ? (T / 24f + i * 30f) % (h * 0.12f) : h * 0.05f;
                Path steam = new Path();
                steam.moveTo(sx2, ty - h * 0.14f - rise * 0.4f);
                steam.quadTo(sx2 + w * 0.02f, ty - h * 0.2f - rise * 0.4f, sx2, ty - h * 0.26f - rise * 0.4f);
                c.drawPath(steam, p);
            }
            p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
            // rain streaks (nearest layer)
            float rainShift = pxShift(1f, r);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, U * 0.0035f)); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Nv120.alpha(0xFFBFEFFF, 150));
            for (int i = 0; i < 36; i++) {
                float x = r.left - w * 0.15f + rainShift + rnd311(i, 53) * w * 1.3f;
                float fall = motion == 0 ? (T / 6f + rnd311(i, 54) * h) % (h * 1.15f) : rnd311(i, 54) * h;
                float y = r.top - h * 0.08f + fall;
                c.drawLine(x, y, x - w * 0.012f, y + h * 0.07f, p);
            }
            p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
        }

        /** 4 — bright morning road. */
        void sceneRoad(Canvas c, RectF r, long T) {
            float w = r.width(), h = r.height(), horizon = r.top + h * 0.56f;
            sceneSky(c, r, 0xFF0A2438, 0xFF8A5A24);
            float sunX = r.centerX() + pxShift(0.08f, r), sunY = horizon - h * 0.1f;
            sceneGlow(c, sunX, sunY, w * 0.34f, 0xFFFFC35C, 170);
            p.setColor(0xFFFFE9B8);
            c.drawCircle(sunX, sunY, h * 0.11f, p);
            // birds (far)
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, U * 0.004f)); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xCC02070F);
            for (int i = 0; i < 5; i++) {
                float x = r.left + w * (0.16f + i * 0.15f) + pxShift(0.12f, r)
                        + (motion == 0 ? (float) Math.sin(T / 1600.0 + i) * w * 0.01f : 0f);
                float y = r.top + h * (0.14f + 0.07f * rnd311(i, 61));
                float bw = w * 0.022f;
                Path bird = new Path();
                bird.moveTo(x - bw, y);
                bird.quadTo(x - bw * 0.4f, y - bw * 0.7f, x, y);
                bird.quadTo(x + bw * 0.4f, y - bw * 0.7f, x + bw, y);
                c.drawPath(bird, p);
            }
            p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
            sceneRidge(c, r, horizon, h * 0.24f, pxShift(0.2f, r), 0xFF12303A, 62);
            sceneRidge(c, r, horizon + h * 0.04f, h * 0.13f, pxShift(0.38f, r), 0xFF0A2E22, 63);
            // ground + road in perspective
            p.setColor(0xFF06231A);
            c.drawRect(r.left, horizon + h * 0.03f, r.right, r.bottom, p);
            float vx = r.centerX() + pxShift(0.55f, r);
            Path road = new Path();
            road.moveTo(vx - w * 0.035f, horizon + h * 0.03f);
            road.lineTo(vx + w * 0.035f, horizon + h * 0.03f);
            road.lineTo(vx + w * 0.34f, r.bottom);
            road.lineTo(vx - w * 0.34f, r.bottom);
            road.close();
            p.setColor(0xFF12202E);
            c.drawPath(road, p);
            p.setColor(0xFFFFE9B8);
            for (int i = 0; i < 5; i++) {
                float f = i / 4f, y = horizon + h * 0.07f + (r.bottom - horizon - h * 0.1f) * f * f;
                float dw = w * (0.006f + 0.02f * f), dh = h * (0.02f + 0.06f * f);
                c.drawRect(vx - dw, y, vx + dw, y + dh, p);
            }
            // trees lining the road (mid) + near signpost and grass (front)
            float treeShift = pxShift(0.65f, r);
            for (int i = 0; i < 8; i++) {
                int s = i % 2 == 0 ? -1 : 1;
                float f = (i / 2) / 3f;
                float x = r.centerX() + treeShift + s * w * (0.14f + 0.34f * f);
                float base = horizon + h * 0.06f + (r.bottom - horizon) * f * f * 0.92f;
                float th3 = h * (0.16f + 0.3f * f);
                p.setColor(0xFF02070F);
                c.drawRect(x - th3 * 0.035f, base - th3 * 0.45f, x + th3 * 0.035f, base, p);
                c.drawCircle(x, base - th3 * 0.72f, th3 * 0.34f, p);
                c.drawCircle(x - th3 * 0.24f, base - th3 * 0.52f, th3 * 0.24f, p);
                c.drawCircle(x + th3 * 0.24f, base - th3 * 0.52f, th3 * 0.24f, p);
            }
            float signX = r.left + w * 0.14f + pxShift(1f, r);
            p.setColor(0xFF02070F);
            c.drawRect(signX - U * 0.007f, r.bottom - h * 0.42f, signX + U * 0.007f, r.bottom, p);
            c.drawRoundRect(new RectF(signX, r.bottom - h * 0.42f, signX + w * 0.13f, r.bottom - h * 0.33f),
                    U * 0.012f, U * 0.012f, p);
            p.setColor(Nv120.alpha(acc, 230));
            c.drawCircle(signX + w * 0.065f, r.bottom - h * 0.375f, Math.max(2.5f, U * 0.009f), p);
        }

        /** 5 — library among the stars. */
        void sceneLibrary(Canvas c, RectF r, long T) {
            float w = r.width(), h = r.height();
            sceneSky(c, r, 0xFF03140F, 0xFF0A2E2A);
            // arched window with stars (far)
            float winX = r.centerX() + pxShift(0.1f, r);
            Path arch = new Path();
            arch.moveTo(winX - w * 0.17f, r.top + h * 0.78f);
            arch.lineTo(winX - w * 0.17f, r.top + h * 0.3f);
            arch.arcTo(new RectF(winX - w * 0.17f, r.top + h * 0.08f, winX + w * 0.17f, r.top + h * 0.52f), 180f, 180f);
            arch.lineTo(winX + w * 0.17f, r.top + h * 0.78f);
            arch.close();
            p.setColor(0xFF04121F);
            c.drawPath(arch, p);
            int save = c.save();
            c.clipPath(arch);
            sceneStars(c, r, pxShift(0.12f, r), 220);
            float moonX = winX + w * 0.07f, moonY = r.top + h * 0.24f;
            sceneGlow(c, moonX, moonY, w * 0.1f, 0xFFDDE6FF, 130);
            p.setColor(0xFFF2F4FF);
            c.drawCircle(moonX, moonY, h * 0.05f, p);
            c.restoreToCount(save);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(2f, U * 0.006f));
            p.setColor(Nv120.alpha(acc, 170));
            c.drawPath(arch, p);
            c.drawLine(winX, r.top + h * 0.1f, winX, r.top + h * 0.78f, p);
            p.setStyle(Paint.Style.FILL);
            // bookshelves both sides (mid), spines in muted mint/cyan/amber
            int[] spine = {0xFF14524A, 0xFF0E4A5E, 0xFF6E4A16, 0xFF1E6E5A, 0xFF274A6E};
            float shelfShift = pxShift(0.45f, r);
            for (int s = -1; s <= 1; s += 2) {
                float x0 = r.centerX() + shelfShift + s * w * 0.24f;
                float x1 = r.centerX() + shelfShift + s * w * 0.58f;
                float left = Math.min(x0, x1), shelfW = Math.abs(x1 - x0);
                p.setColor(0xFF04150F);
                c.drawRect(left, r.top + h * 0.12f, left + shelfW, r.bottom - h * 0.14f, p);
                for (int row = 0; row < 4; row++) {
                    float y0 = r.top + h * (0.16f + row * 0.17f), y1 = y0 + h * 0.13f;
                    float x = left + w * 0.015f;
                    int i = 0;
                    while (x < left + shelfW - w * 0.03f) {
                        float bw = w * (0.018f + 0.02f * rnd311(row * 31 + i, s > 0 ? 71 : 72));
                        p.setColor(spine[(row + i) % spine.length]);
                        c.drawRect(x, y0 + h * 0.02f * rnd311(i, 73), x + bw, y1, p);
                        x += bw + w * 0.004f;
                        i++;
                    }
                    p.setColor(0xFF02070F);
                    c.drawRect(left, y1, left + shelfW, y1 + h * 0.018f, p);
                }
            }
            // floating books (near-mid, gentle bob at full motion)
            float floatShift = pxShift(0.72f, r);
            for (int i = 0; i < 4; i++) {
                float x = r.centerX() + floatShift + (i - 1.5f) * w * 0.17f;
                float y = r.top + h * (0.34f + 0.13f * rnd311(i, 74))
                        + (motion == 0 ? (float) Math.sin(T / 1200.0 + i * 1.8) * h * 0.02f : 0f);
                c.save();
                c.rotate((i - 1.5f) * 9f, x, y);
                p.setColor(spine[i % spine.length]);
                c.drawRoundRect(new RectF(x - w * 0.04f, y - h * 0.055f, x + w * 0.04f, y + h * 0.055f),
                        U * 0.01f, U * 0.01f, p);
                p.setColor(0xFFF2F7FF);
                c.drawRect(x - w * 0.032f, y - h * 0.045f, x + w * 0.032f, y + h * 0.045f, p);
                p.setColor(Nv120.alpha(acc, 200));
                c.drawRect(x - U * 0.003f, y - h * 0.055f, x + U * 0.003f, y + h * 0.055f, p);
                c.restore();
            }
            // reading desk + lamp silhouette (front)
            float deskX = r.centerX() + pxShift(1f, r);
            p.setColor(0xFF02070F);
            c.drawRect(r.left - w * 0.2f + pxShift(1f, r), r.bottom - h * 0.13f, r.right + w * 0.2f + pxShift(1f, r), r.bottom, p);
            for (int i = 0; i < 3; i++) {
                float bw = w * (0.16f - i * 0.02f);
                p.setColor(spine[i]);
                c.drawRoundRect(new RectF(deskX - w * 0.3f, r.bottom - h * (0.17f + i * 0.045f),
                        deskX - w * 0.3f + bw, r.bottom - h * (0.13f + i * 0.045f)), U * 0.008f, U * 0.008f, p);
            }
            float lampX = deskX + w * 0.27f, lampY = r.bottom - h * 0.34f;
            sceneGlow(c, lampX, lampY, w * 0.14f, 0xFFFFD27A, 175);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(2.5f, U * 0.008f)); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xFF02070F);
            c.drawLine(lampX + w * 0.05f, r.bottom - h * 0.13f, lampX, lampY, p);
            p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
            Path shade = new Path();
            shade.moveTo(lampX - w * 0.055f, lampY + h * 0.03f);
            shade.lineTo(lampX, lampY - h * 0.055f);
            shade.lineTo(lampX + w * 0.055f, lampY + h * 0.03f);
            shade.close();
            c.drawPath(shade, p);
            p.setColor(0xFFFFE9B8);
            c.drawCircle(lampX, lampY + h * 0.035f, Math.max(2.5f, U * 0.01f), p);
        }

        void dots(Canvas c, int W, float y, int n, int sel) {
            float gap = U * 0.045f, x = W / 2f - gap * (n - 1) / 2f;
            for (int i = 0; i < n; i++) {
                p.setColor(i == sel ? acc : 0x55FFFFFF);
                c.drawCircle(x + i * gap, y, i == sel ? U * 0.012f : U * 0.009f, p);
            }
        }

        void cardsPage(Canvas c, int W, int H, long T) {
            int[] ranks = Nv302RcPure.cardRanks(d.topArtists.size());
            if (ranks.length == 0) return;
            int at = Math.min(cardIdx, ranks.length - 1);
            int rank = ranks[at];
            Nv137Recap.Item it = d.topArtists.get(rank - 1);
            center(c, Nv105T.f("rc302_artists_total", d.artists), W / 2f, H * 0.155f, U * 0.045f, 0xE6FFFFFF, false, W * 0.92f);
            center(c, t("rc302_pack"), W / 2f, H * 0.155f + U * 0.085f, U * 0.06f, 0xFFFFFFFF, true, W * 0.9f);
            center(c, Nv105T.f("rc302_pack_sub", ranks[0]), W / 2f, H * 0.155f + U * 0.145f, U * 0.034f, 0x99FFFFFF, false, W * 0.9f);
            float cw = W * 0.72f, ch = H * 0.46f;
            RectF card = new RectF((W - cw) / 2f, H * 0.27f, (W + cw) / 2f, H * 0.27f + ch);
            // flip squash (full motion only)
            float squash = 1f;
            if (motion == 0 && flipAt > 0) {
                float f = Math.min(1f, (SystemClock.uptimeMillis() - flipAt) / 320f);
                squash = Math.abs(1f - 2f * f) * 0.85f + 0.15f;
                if (f >= 1f) flipAt = 0;
            }
            c.save();
            c.scale(squash, 1f, card.centerX(), card.centerY());
            boolean glow = rank == 1;
            if (glow) {
                p.setShader(new RadialGradient(card.centerX(), card.centerY(), cw * 0.75f,
                        new int[]{Nv120.alpha(acc, motion == 0 ? 90 + (int) (50 * Math.sin(T / 500.0)) : 110), 0x00000000},
                        null, Shader.TileMode.CLAMP));
                c.drawCircle(card.centerX(), card.centerY(), cw * 0.75f, p); p.setShader(null);
            }
            p.setColor(0xE60A1F33);
            c.drawRoundRect(card, U * 0.06f, U * 0.06f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, U * (glow ? 0.006f : 0.004f)));
            p.setColor(Nv120.alpha(acc, glow ? 255 : 170));
            c.drawRoundRect(card, U * 0.06f, U * 0.06f, p);
            p.setStyle(Paint.Style.FILL);
            center(c, "#" + rank, card.centerX(), card.top + U * 0.09f, U * 0.07f, acc, true, cw);
            if (!cardBack) {
                float pr = U * 0.21f;
                RectF pr2 = new RectF(card.centerX() - pr, card.top + U * 0.14f, card.centerX() + pr, card.top + U * 0.14f + pr * 2);
                pic(c, it.img, pr2, true, 255, it.title);
                center(c, it.title, card.centerX(), pr2.bottom + U * 0.11f, U * 0.065f, 0xFFFFFFFF, true, cw * 0.9f);
                center(c, Nv105T.f("rc302_card_min", mins(it.ms)), card.centerX(), pr2.bottom + U * 0.19f, U * 0.042f, 0xE6FFFFFF, false, cw * 0.9f);
                center(c, Nv105T.f("rc302_card_share", Nv302RcPure.sharePct(it.ms, Math.max(1, d.totalMs))),
                        card.centerX(), pr2.bottom + U * 0.255f, U * 0.042f, acc, true, cw * 0.9f);
            } else {
                float lx = card.left + U * 0.07f, iw = cw - U * 0.14f, y = card.top + U * 0.17f;
                center(c, it.title, card.centerX(), y, U * 0.055f, 0xFFFFFFFF, true, cw * 0.9f);
                y += U * 0.06f;
                String[][] rows = {
                        {t("rc302_card_first"), it.firstAt > 0 ? utcFmt("d MMMM yyyy", it.firstAt) : "–"},
                        {t("rc302_card_songs"), String.valueOf(it.songsN)},
                        {t("rc302_card_days"), String.valueOf(it.daysN)},
                        {t("rc302_card_top"), it.topSongTitle != null ? it.topSongTitle : "–"},
                };
                for (String[] row : rows) {
                    left(c, row[0], lx, y + U * 0.045f, U * 0.034f, 0xBFFFFFFF, false, iw);
                    left(c, row[1], lx, y + U * 0.105f, U * 0.046f, 0xFFFFFFFF, true, iw);
                    y += U * 0.145f;
                }
                int strength = Nv302RcPure.strength1000(it.ms, d.totalMs);
                left(c, t("rc302_card_strength"), lx, y + U * 0.045f, U * 0.034f, 0xBFFFFFFF, false, iw);
                left(c, strength + "/1000", lx, y + U * 0.105f, U * 0.046f, acc, true, iw);
                float bw2 = iw, bh2 = U * 0.022f, by = y + U * 0.13f;
                p.setColor(0x33FFFFFF); c.drawRoundRect(new RectF(lx, by, lx + bw2, by + bh2), bh2 / 2f, bh2 / 2f, p);
                p.setColor(acc);
                c.drawRoundRect(new RectF(lx, by, lx + Math.max(bh2, bw2 * strength / 1000f), by + bh2), bh2 / 2f, bh2 / 2f, p);
            }
            c.restore();
            hit(card, ACT_CARD_FLIP);
            dots(c, W, card.bottom + U * 0.07f, ranks.length, at);
            center(c, t("rc302_card_hint"), W / 2f, card.bottom + U * 0.145f, U * 0.034f, 0x99FFFFFF, false, W * 0.92f);
            if (at < ranks.length - 1) {
                RectF next = new RectF(W - U * 0.16f, card.centerY() - U * 0.07f, W - U * 0.02f, card.centerY() + U * 0.07f);
                center(c, "\u203A", next.centerX(), next.centerY() + U * 0.035f, U * 0.09f, acc, true, U * 0.14f);
                hit(next, ACT_CARD_NEXT);
            }
        }

        /** 311 Jaringan Musikmu (page id/method name kept from 302): real mutual-friend count. */
        void twinPage(Canvas c, int W, int H, long T) {
            center(c, t("rc311_net_head"), W / 2f, H * 0.18f, U * 0.065f, 0xFFFFFFFF, true, W * 0.9f);
            int kind = Nv311RcPure.netKind(d.friends);
            // network visual: you in the centre, one node per real friend (capped),
            // an empty dashed ring when there is nobody yet / the count is unknown
            float cx = W / 2f, cy = H * 0.4f, r = U * 0.23f;
            sceneGlow(c, cx, cy, r * 1.35f, acc, kind > 0 ? 80 : 45);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, U * 0.004f));
            double rot = motion == 0 ? (T % 24000) / 24000.0 * Math.PI * 2 : 0.7;
            for (int ring = 0; ring < 2; ring++) {
                float rr = r * (ring == 0 ? 0.62f : 1f);
                p.setColor(Nv120.alpha(acc, ring == 0 ? 110 : 70));
                if (kind <= 0) {   // dashed = no connections yet
                    for (int i = 0; i < 24; i++) {
                        float a0 = (float) (rot + i * Math.PI / 12);
                        c.drawArc(new RectF(cx - rr, cy - rr, cx + rr, cy + rr),
                                (float) Math.toDegrees(a0), 8f, false, p);
                    }
                } else {
                    c.drawCircle(cx, cy, rr, p);
                }
            }
            int nodes = Nv311RcPure.netNodes(d.friends);
            for (int i = 0; i < nodes; i++) {
                double an = rot + i * 2.399963;   // golden angle: even spread, no clumps
                float rr = r * (i % 3 == 0 ? 0.62f : 1f) * (0.92f + 0.13f * rnd311(i, 81));
                float x = cx + (float) Math.cos(an) * rr, y = cy + (float) Math.sin(an) * rr;
                p.setColor(Nv120.alpha(acc, 85));
                c.drawLine(cx, cy, x, y, p);
                p.setStyle(Paint.Style.FILL);
                sceneGlow(c, x, y, U * 0.045f, acc, 130);
                p.setColor(0xFFEAF6FF);
                c.drawCircle(x, y, U * 0.016f, p);
                p.setColor(acc);
                c.drawCircle(x, y, U * 0.009f, p);
                p.setStyle(Paint.Style.STROKE);
            }
            p.setStyle(Paint.Style.FILL);
            // centre: the NovarioN headset-N disc (same mark as the opener)
            p.setColor(0xFF04121F);
            c.drawCircle(cx, cy, U * 0.085f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(U * 0.008f); p.setColor(acc);
            c.drawCircle(cx, cy, U * 0.085f, p);
            c.drawArc(new RectF(cx - U * 0.053f, cy - U * 0.061f, cx + U * 0.053f, cy + U * 0.047f), 180f, 180f, false, p);
            p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(new RectF(cx - U * 0.066f, cy - U * 0.015f, cx - U * 0.042f, cy + U * 0.036f), U * 0.01f, U * 0.01f, p);
            c.drawRoundRect(new RectF(cx + U * 0.042f, cy - U * 0.015f, cx + U * 0.066f, cy + U * 0.036f), U * 0.01f, U * 0.01f, p);
            center(c, "N", cx, cy + U * 0.036f, U * 0.072f, 0xFFFFFFFF, true, U * 0.14f);
            // main number + Nova's headline/description (unknown never shows a fake 0)
            center(c, kind < 0 ? "–" : fmt(d.friends), W / 2f, H * 0.63f, U * 0.16f, acc, true, W * 0.94f);
            if (kind < 0) {
                multi(c, t("rc311_net_unknown"), W, H * 0.63f + U * 0.09f, U * 0.046f, 0xE6FFFFFF, Layout.Alignment.ALIGN_CENTER);
            } else {
                center(c, Nv105T.f(kind == 0 ? "rc311_net_zero" : "rc311_net_many", d.friends),
                        W / 2f, H * 0.63f + U * 0.115f, U * 0.055f, 0xFFFFFFFF, true, W * 0.92f);
                multi(c, t(kind == 0 ? "rc311_net_zero_d" : "rc311_net_many_d"),
                        W, H * 0.63f + U * 0.17f, U * 0.045f, 0xE6FFFFFF, Layout.Alignment.ALIGN_CENTER);
            }
        }

        void timePage(Canvas c, int W, int H, long T) {
            center(c, t("rc302_time_head"), W / 2f, H * 0.16f, U * 0.065f, 0xFFFFFFFF, true, W * 0.9f);
            int[] tabs = yearTabs();
            if (tabs.length == 0) return;
            int sel = yearSel >= 0 && yearSel < tabs.length ? yearSel : tabs.length - 1;
            Nv137Recap.YearStat ys = null;
            for (Nv137Recap.YearStat v : d.years) if (v.year == tabs[sel]) ys = v;
            if (ys == null) return;
            if (sel == 0) center(c, t("rc302_time_first"), W / 2f, H * 0.16f + U * 0.075f, U * 0.04f, acc, true, W * 0.9f);
            center(c, String.valueOf(ys.year), W / 2f, H * 0.32f, U * 0.16f, acc, true, W * 0.9f);
            float cov = U * 0.42f;
            RectF cr = new RectF(W / 2f - cov / 2f, H * 0.36f, W / 2f + cov / 2f, H * 0.36f + cov);
            if (ys.song != null) pic(c, ys.song.img, cr, false, 255, ys.song.title);
            float y = cr.bottom + U * 0.09f;
            if (ys.song != null) {
                center(c, ys.song.title, W / 2f, y, U * 0.055f, 0xFFFFFFFF, true, W * 0.88f);
                if (ys.song.sub != null) center(c, ys.song.sub, W / 2f, y + U * 0.055f, U * 0.04f, 0xCCFFFFFF, false, W * 0.88f);
            }
            if (ys.artist != null)
                center(c, t("rc137_s_artist") + ": " + ys.artist.title, W / 2f, y + U * 0.13f, U * 0.042f, 0xE6FFFFFF, false, W * 0.9f);
            center(c, Nv105T.f("rc302_time_sub", mins(ys.ms), ys.plays), W / 2f, y + U * 0.2f, U * 0.042f, acc, true, W * 0.9f);
            // year tabs
            float tabW = Math.min(U * 0.17f, W * 0.86f / tabs.length), tabH = U * 0.095f;
            float x0 = (W - tabW * tabs.length) / 2f, ty = H * 0.815f;
            for (int i = 0; i < tabs.length; i++) {
                RectF r = new RectF(x0 + i * tabW + U * 0.008f, ty, x0 + (i + 1) * tabW - U * 0.008f, ty + tabH);
                p.setColor(i == sel ? acc : 0x33FFFFFF);
                c.drawRoundRect(r, tabH / 2f, tabH / 2f, p);
                center(c, String.valueOf(tabs[i]), r.centerX(), r.centerY() + U * 0.016f, U * 0.04f,
                        i == sel ? 0xFF04121F : 0xE6FFFFFF, true, tabW);
                hit(r, 30 + i);
            }
        }

        void closePage(Canvas c, int W, int H, long T) {
            logoRings(c, W / 2f, H * 0.3f, U * 0.19f, T);
            center(c, String.valueOf(d.year), W / 2f, H * 0.52f, U * 0.14f, acc, true, W * 0.9f);
            multi(c, t("rc302_close_head"), W, H * 0.58f, U * 0.07f, 0xFFFFFFFF, Layout.Alignment.ALIGN_CENTER);
            String name = d.name != null && d.name.length() > 0 ? d.name : "NovarioN";
            multi(c, Nv105T.f("rc302_close_msg", name), W, H * 0.7f, U * 0.044f, 0xE6FFFFFF, Layout.Alignment.ALIGN_CENTER);
        }

        // ------------------------------------------------------------- cosmic glyphs (own drawings)
        void glyph(Canvas c, int k, float cx, float cy, float r, long T) {
            double tt = T / 1000.0;
            p.setStyle(Paint.Style.FILL);
            int a = acc;
            switch (k) {
                case 1: { // Supernova: burst
                    for (int i = 0; i < 16; i++) {
                        double an = i * Math.PI / 8 + tt * 0.2;
                        float len = r * (0.75f + 0.25f * (float) Math.sin(tt * 3 + i));
                        p.setStrokeWidth(r * 0.05f); p.setStrokeCap(Paint.Cap.ROUND); p.setStyle(Paint.Style.STROKE);
                        p.setColor(Nv120.alpha(a, 170));
                        c.drawLine(cx + (float) Math.cos(an) * r * 0.35f, cy + (float) Math.sin(an) * r * 0.35f, cx + (float) Math.cos(an) * len, cy + (float) Math.sin(an) * len, p);
                    }
                    p.setStyle(Paint.Style.FILL);
                    core(c, cx, cy, r * 0.42f, 0xFFFFF7D6, a);
                    break;
                }
                case 2: { // Orbit keeper
                    core(c, cx, cy, r * 0.38f, 0xFFFFF4C2, 0xFFFFB65C);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * 0.025f);
                    for (int o = 0; o < 2; o++) {
                        c.save(); c.rotate(-20f + o * 50f, cx, cy);
                        p.setColor(Nv120.alpha(a, 150));
                        RectF ov = new RectF(cx - r * (0.95f - o * 0.15f), cy - r * (0.36f + o * 0.1f), cx + r * (0.95f - o * 0.15f), cy + r * (0.36f + o * 0.1f));
                        c.drawOval(ov, p);
                        double an = tt * (0.9 + o * 0.5) + o;
                        p.setStyle(Paint.Style.FILL); p.setColor(o == 0 ? 0xFF8FE3FF : 0xFF3DFFC8);
                        c.drawCircle(cx + (float) Math.cos(an) * ov.width() / 2f, cy + (float) Math.sin(an) * ov.height() / 2f, r * 0.08f, p);
                        p.setStyle(Paint.Style.STROKE);
                        c.restore();
                    }
                    p.setStyle(Paint.Style.FILL);
                    break;
                }
                case 3: { // Nebula
                    int[] cols = {a, 0xFF8FE3FF, 0xFFA6E8FF, 0xFFFFC35C};
                    for (int i = 0; i < 4; i++) {
                        double an = i * 1.6 + tt * 0.25;
                        float x = cx + (float) Math.cos(an) * r * 0.35f, y = cy + (float) Math.sin(an) * r * 0.28f;
                        p.setShader(new RadialGradient(x, y, r * 0.75f, new int[]{Nv120.alpha(cols[i], 150), 0x00000000}, null, Shader.TileMode.CLAMP));
                        c.drawCircle(x, y, r * 0.75f, p);
                    }
                    p.setShader(null);
                    sparkle(c, cx, cy, r * 0.18f, 0xFFFFFFFF, tt);
                    break;
                }
                case 4: { // Midnight moon
                    p.setShader(new RadialGradient(cx, cy, r * 1.2f, new int[]{Nv120.alpha(a, 90), 0x00000000}, null, Shader.TileMode.CLAMP));
                    c.drawCircle(cx, cy, r * 1.2f, p); p.setShader(null);
                    Path m = new Path(), cut = new Path();
                    m.addCircle(cx, cy, r * 0.7f, Path.Direction.CW);
                    cut.addCircle(cx + r * 0.32f, cy - r * 0.18f, r * 0.6f, Path.Direction.CW);
                    m.op(cut, Path.Op.DIFFERENCE);
                    p.setColor(0xFFF2F4FF); c.drawPath(m, p);
                    for (int i = 0; i < 3; i++) sparkle(c, cx + r * (0.5f + 0.25f * i), cy - r * (0.6f - 0.45f * i), r * (0.12f - 0.02f * i), 0xFFFFFFFF, tt + i);
                    break;
                }
                case 5: { // Dawn star
                    float rise = (float) Math.sin(tt * 0.8) * r * 0.06f;
                    p.setShader(new RadialGradient(cx, cy + r * 0.3f, r * 1.1f, new int[]{Nv120.alpha(a, 160), 0x00000000}, null, Shader.TileMode.CLAMP));
                    c.drawCircle(cx, cy + r * 0.3f, r * 1.1f, p); p.setShader(null);
                    core(c, cx, cy + r * 0.25f - rise, r * 0.42f, 0xFFFFF4D6, a);
                    p.setColor(0xFF1E0F2E);
                    c.drawRect(cx - r * 1.2f, cy + r * 0.5f, cx + r * 1.2f, cy + r * 1.3f, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * 0.03f); p.setColor(Nv120.alpha(a, 200));
                    c.drawLine(cx - r * 1.1f, cy + r * 0.5f, cx + r * 1.1f, cy + r * 0.5f, p);
                    p.setStyle(Paint.Style.FILL);
                    break;
                }
                case 6: { // Constellation
                    float[][] pt = {{-0.8f, 0.3f}, {-0.4f, -0.35f}, {0f, -0.1f}, {0.35f, -0.6f}, {0.75f, -0.2f}, {0.45f, 0.45f}};
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * 0.02f); p.setColor(Nv120.alpha(a, 150));
                    for (int i = 0; i + 1 < pt.length; i++) c.drawLine(cx + pt[i][0] * r, cy + pt[i][1] * r, cx + pt[i + 1][0] * r, cy + pt[i + 1][1] * r, p);
                    p.setStyle(Paint.Style.FILL);
                    for (int i = 0; i < pt.length; i++) sparkle(c, cx + pt[i][0] * r, cy + pt[i][1] * r, r * 0.12f, i == 3 ? a : 0xFFFFFFFF, tt + i * 0.7);
                    break;
                }
                case 7: { // Comet
                    double an = tt * 0.6;
                    float hx = cx + (float) Math.cos(an) * r * 0.15f, hy = cy + (float) Math.sin(an) * r * 0.1f;
                    Path tail = new Path();
                    tail.moveTo(hx, hy - r * 0.16f);
                    tail.lineTo(hx - r * 1.1f, hy - r * 0.75f);
                    tail.lineTo(hx - r * 0.9f, hy - r * 0.4f);
                    tail.lineTo(hx - r * 0.2f, hy + r * 0.16f);
                    tail.close();
                    p.setShader(new LinearGradient(hx, hy, hx - r * 1.1f, hy - r * 0.7f, Nv120.alpha(a, 220), 0x00000000, Shader.TileMode.CLAMP));
                    c.drawPath(tail, p); p.setShader(null);
                    core(c, hx, hy, r * 0.22f, 0xFFFFFFFF, a);
                    break;
                }
                default: { // Stardust
                    Random rr = new Random(7);
                    for (int i = 0; i < 14; i++) {
                        float x = cx + (rr.nextFloat() - 0.5f) * r * 1.8f, y = cy + (rr.nextFloat() - 0.5f) * r * 1.6f;
                        sparkle(c, x, y, r * (0.05f + rr.nextFloat() * 0.1f), i % 3 == 0 ? a : 0xFFFFFFFF, tt + i);
                    }
                    break;
                }
            }
        }

        void core(Canvas c, float cx, float cy, float r, int in, int out) {
            p.setShader(new RadialGradient(cx, cy, r * 1.6f, new int[]{in, Nv120.alpha(out, 200), 0x00000000}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, r * 1.6f, p);
            p.setShader(null);
        }

        void sparkle(Canvas c, float x, float y, float r, int col, double tt) {
            float s = r * (0.75f + 0.25f * (float) Math.sin(tt * 2.2));
            Path st = new Path();
            st.moveTo(x, y - s * 1.6f);
            st.quadTo(x, y, x + s * 1.6f, y);
            st.quadTo(x, y, x, y + s * 1.6f);
            st.quadTo(x, y, x - s * 1.6f, y);
            st.quadTo(x, y, x, y - s * 1.6f);
            st.close();
            p.setColor(col);
            c.drawPath(st, p);
        }
    }
}
