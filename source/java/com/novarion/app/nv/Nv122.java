package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN 1.22 (vc27): "Buat Proyek ( + )" at the bottom of Perpustakaan.
 *  - Video lirik (Nv122Lv): photo/video layers, positionable lyrics + title, several song moments stitched (297: project <= 10 min, per song <= 5 min).
 *  - 1.01 vc38: both merged into one "Video" type (Nv122Lv, look 0/1); Nv122Pv = the playlist look's helper.
 *  - Video gaya daftar putar (Nv122Pv): Spotify-style list, active song glowing, synced lyrics, <= 5 songs (Profil 10), 5 s - 5 min each, <= 10 min (297).
 *  Effects are all optional and off by default (Nv122Fx). Everything is rendered and encoded on the phone.
 *  Songs are picked inside the project (Favorit / Lagu / Unduhan / Riwayat / Playlist / Perangkat + search).
 */
public final class Nv122 {
    static final String TAG = "Nv122";
    private Nv122() {}

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    static {
        Nv105T.p("pj122_card", "Create project", "Buat Proyek", "Créer un projet", "Projekt létrehozása", "プロジェクトを作成", "建立專案");
        Nv105T.p("pj122_card_s", "Poster · Video · Template Gallery", "Poster · Video · Galeri Template", "Affiche · Vidéo · Galerie de templates",
                "Poszter · Videó · Sablongaléria", "ポスター・動画・テンプレートギャラリー", "海報 · 影片 · 範本庫");   // 1.01 vc38 task 3 (was vc35 task 4)
        Nv105T.p("vd138_title", "Video", "Video", "Vidéo", "Videó", "動画", "影片");
        // 1.23 C7 (vt): the Lyrics style is deleted — Video = playlist video + built-in templates
        Nv105T.p("vd138_s", "Playlist video with synced lyrics and built-in templates (Yin-Yang Split, Profile, Character Lyrics, Cinematic Rain, Code) · up to 10 minutes, max 5 minutes per song",
                "Video daftar putar dengan lirik sinkron dan template bawaan (Yin-Yang Split, Profil, Lirik Karakter, Hujan Sinematik, Kode) · maks 10 menit, per lagu maks 5 menit",
                "Vidéo playlist avec paroles synchronisées et templates intégrés (Yin-Yang Split, Profil, Paroles personnage, Pluie cinématique, Code) · 10 min max, 5 min max par titre",
                "Lejátszási lista videó szinkron dalszöveggel és beépített sablonokkal (Yin-Yang Split, Profil, Karakteres dalszöveg, Filmes eső, Kód) · max. 10 perc, dalonként max. 5 perc",
                "同期歌詞付きプレイリスト動画と内蔵テンプレート（Yin-Yang Split、プロフィール、キャラクター歌詞、シネマティック・レイン、コード）・最大10分、1曲最大5分",
                "附同步歌詞的播放清單影片與內建範本（Yin-Yang Split、個人檔案、角色歌詞、電影感雨景、程式碼）· 最長 10 分鐘，每首歌最長 5 分鐘");   // 297 (Nova): batas 10/5 menit
        Nv105T.p("pj122_choose", "What do you want to make?", "Mau buat apa?", "Que voulez-vous créer ?", "Mit szeretnél készíteni?", "何を作りますか？", "想製作什麼？");
        Nv105T.p("pj122_lv", "Lyric video", "Video lirik", "Vidéo paroles", "Dalszöveges videó", "歌詞動画", "歌詞影片");
        Nv105T.p("pj122_lv_s", "Photos/videos + synced lyrics, several song moments, up to 10 minutes (max 5 minutes per song)",
                "Foto/video + lirik sinkron, beberapa momen lagu, maks 10 menit (per lagu maks 5 menit)", "Photos/vidéos + paroles synchronisées, plusieurs moments, 10 min max (5 min max par titre)",
                "Fotók/videók + szinkron dalszöveg, több dalrészlet, max. 10 perc (dalonként max. 5 perc)", "写真/動画＋同期歌詞、複数の場面、最大 10 分（1曲最大5分）", "相片/影片＋同步歌詞，多個片段，最長 10 分鐘（每首歌最長 5 分鐘）");   // 297
        Nv105T.p("pj122_seg_hint", "Drag the two handles to choose the start and end (%1$d–%2$d s). Drag the middle to move it.",
                "Geser dua pegangan untuk memilih awal dan akhir (%1$d–%2$d dtk). Geser bagian tengah untuk memindahkan.",
                "Faites glisser les deux poignées pour choisir le début et la fin (%1$d–%2$d s). Glissez le milieu pour déplacer.",
                "Húzd a két fogantyút a kezdet és a vég kiválasztásához (%1$d–%2$d mp). A közepét húzva mozgathatod.",
                "2 つのハンドルで開始と終了を選択（%1$d〜%2$d 秒）。中央をドラッグで移動。",
                "拖曳兩個把手選擇開始和結束（%1$d–%2$d 秒）。拖曳中間可移動。");
        Nv105T.p("an122_big", "Big", "Besar", "Grand", "Nagy", "ビッグ", "大字");
        Nv105T.p("an122_scroll", "3 lines", "3 baris", "3 lignes", "3 sor", "3 行", "3 行");
        Nv105T.p("an122_box", "Box", "Kotak", "Encadré", "Keret", "ボックス", "方框");
        Nv105T.p("pj122_pv", "Template", "Template", "Template", "Template", "Template", "Template");   // vc35 task 4 (Nova: rename to Template)
        Nv105T.p("pj122_pv_s", "Glowing playlist with synced lyrics, up to 5 songs, 10 minutes (max 5 minutes per song)",
                "Daftar putar menyala dengan lirik sinkron, maks 5 lagu, 10 menit (per lagu maks 5 menit)", "Playlist lumineuse avec paroles, 5 titres, 10 min max (5 min max par titre)",
                "Világító lista szinkron dalszöveggel, max. 5 dal, 10 perc (dalonként max. 5 perc)", "光るプレイリスト＋同期歌詞、最大 5 曲・10 分（1曲最大5分）", "發光播放清單＋同步歌詞，最多 5 首、10 分鐘（每首歌最長 5 分鐘）");   // 297
        // picker
        Nv105T.p("pj122_pick", "Choose a song", "Pilih lagu", "Choisir un titre", "Dal kiválasztása", "曲を選択", "選擇歌曲");
        Nv105T.p("pj122_search", "Search songs…", "Cari lagu…", "Rechercher…", "Dal keresése…", "曲を検索…", "搜尋歌曲…");
        Nv105T.p("pj122_src_fav", "Favourites", "Favorit", "Favoris", "Kedvencek", "お気に入り", "最愛");
        Nv105T.p("pj122_src_lib", "Songs", "Lagu", "Titres", "Dalok", "曲", "歌曲");
        Nv105T.p("pj122_src_dl", "Downloads", "Unduhan", "Téléchargements", "Letöltések", "ダウンロード", "下載");
        Nv105T.p("pj122_src_hist", "History", "Riwayat", "Historique", "Előzmények", "履歴", "記錄");
        Nv105T.p("pj122_src_pl", "Playlists", "Playlist", "Playlists", "Listák", "プレイリスト", "播放清單");
        Nv105T.p("pj122_src_here", "In this project", "Di proyek ini", "Dans ce projet", "Ebben a projektben", "このプロジェクト内", "此專案中");
        Nv105T.p("pj122_empty", "No songs here", "Tidak ada lagu di sini", "Aucun titre ici", "Itt nincs dal", "曲がありません", "這裡沒有歌曲");
        Nv105T.p("pj122_loading", "Loading…", "Memuat…", "Chargement…", "Betöltés…", "読み込み中…", "載入中…");
        // shared editor
        Nv105T.p("pj122_moments", "Song moments", "Momen lagu", "Moments du titre", "Dalrészletek", "曲の場面", "歌曲片段");
        Nv105T.p("pj122_songs", "Songs", "Lagu", "Titres", "Dalok", "曲", "歌曲");
        Nv105T.p("pj122_add_moment", "+ Add moment", "+ Tambah momen", "+ Ajouter un moment", "+ Részlet hozzáadása", "＋ 場面を追加", "＋ 新增片段");
        Nv105T.p("pj122_add_song", "+ Add song", "+ Tambah lagu", "+ Ajouter un titre", "+ Dal hozzáadása", "＋ 曲を追加", "＋ 新增歌曲");
        Nv105T.p("pj122_need_song", "Add a song first", "Tambah lagu dulu", "Ajoutez d'abord un titre", "Előbb adj hozzá egy dalt", "先に曲を追加してください", "請先新增歌曲");
        Nv105T.p("pj122_total", "Total %1$s of %2$s · %3$s left", "Total %1$s dari %2$s · sisa %3$s", "Total %1$s sur %2$s · reste %3$s",
                "Összesen %1$s / %2$s · maradt %3$s", "合計 %1$s / %2$s ・残り %3$s", "總計 %1$s / %2$s · 剩餘 %3$s");
        Nv105T.p("pj122_full", "The total length is full (max %1$s)", "Durasi total sudah penuh (maks %1$s)", "Durée totale atteinte (max %1$s)",
                "A teljes hossz betelt (max. %1$s)", "合計の長さが上限です（最大 %1$s）", "總長度已滿（最長 %1$s）");
        Nv105T.p("pj122_reduced", "Shortened automatically so the total stays within %1$s", "Dikurangi otomatis agar total tidak lewat %1$s",
                "Raccourci automatiquement pour rester sous %1$s", "Automatikusan rövidítve, hogy beleférjen: %1$s", "合計 %1$s 以内になるよう自動で短縮しました",
                "已自動縮短以免超過 %1$s");
        Nv105T.p("pj297_song_max", "Song part shortened to 5 minutes (max per song)", "Bagian lagu dipotong jadi 5 menit (maks per lagu)",
                "Partie raccourcie à 5 minutes (max par titre)", "A dalrészlet 5 percre rövidítve (dalonkénti max.)",
                "曲の部分を5分に短縮しました（1曲の最大）", "歌曲片段已縮短為 5 分鐘（每首歌上限）");   // 297 (Nova)
        Nv105T.p("pj300_oom", "Not enough memory on this phone to prepare this project's audio. Your project is untouched — close other apps and try again.",
                "Memori HP tidak cukup untuk menyiapkan audio proyek ini. Proyekmu tetap utuh — tutup aplikasi lain lalu coba lagi.",
                "Mémoire insuffisante sur ce téléphone pour préparer l'audio de ce projet. Votre projet est intact — fermez d'autres applis et réessayez.",
                "Nincs elég memória ezen a telefonon a projekt hangjának előkészítéséhez. A projekted érintetlen — zárj be más alkalmazásokat, és próbáld újra.",
                "このスマホのメモリ不足でプロジェクトの音声を準備できません。プロジェクトはそのままです。他のアプリを閉じて再試行してください。",
                "此手機記憶體不足，無法準備此專案的音訊。你的專案完好無損 — 請關閉其他應用程式後重試。");   // 300: OOM jujur, bukan crash
        Nv105T.p("pj122_max_songs", "Up to %1$d songs", "Maksimal %1$d lagu", "%1$d titres maximum", "Legfeljebb %1$d dal", "最大 %1$d 曲", "最多 %1$d 首");
        Nv105T.p("pj122_listen", "▶ Listen", "▶ Dengar", "▶ Écouter", "▶ Meghallgatás", "▶ 試聴", "▶ 試聽");
        Nv105T.p("pj122_remove", "Remove", "Hapus", "Retirer", "Eltávolítás", "削除", "移除");
        Nv105T.p("pj122_prep", "Preparing the preview…", "Menyiapkan pratinjau…", "Préparation de l'aperçu…", "Előnézet előkészítése…", "プレビューを準備中…", "正在準備預覽…");
        Nv105T.p("pj122_wait_songs", "Please wait until all songs are ready", "Tunggu sampai semua lagu siap", "Patientez jusqu'à ce que tous les titres soient prêts",
                "Várj, amíg minden dal elkészül", "すべての曲の準備ができるまでお待ちください", "請等所有歌曲準備好");
        Nv105T.p("pj122_ready", "Ready", "Siap", "Prêt", "Kész", "準備完了", "就緒");
        Nv105T.p("pj122_song_fail", "Couldn't get this song's audio — remove it or try again", "Audio lagu ini tidak bisa diambil — hapus atau coba lagi",
                "Audio indisponible — retirez-le ou réessayez", "A dal hangja nem érhető el — távolítsd el vagy próbáld újra", "この曲の音声を取得できません — 削除するか再試行",
                "無法取得此歌曲音訊 — 請移除或重試");
        Nv105T.p("pj122_retry", "Try again", "Coba lagi", "Réessayer", "Újra", "再試行", "重試");
        Nv105T.p("pj122_len_s", "Length of this part", "Panjang bagian ini", "Durée de ce moment", "A részlet hossza", "この部分の長さ", "此段長度");
        // shared bg / ratio
        Nv105T.p("pj122_bg_dark", "Dark", "Gelap", "Sombre", "Sötét", "ダーク", "深色");
        Nv105T.p("pj122_bg_black", "Black", "Hitam", "Noir", "Fekete", "黒", "黑色");
        Nv105T.p("pj122_bg_color", "Colour", "Warna", "Couleur", "Szín", "色", "顏色");
        Nv153Loc.init();   // 1.23 r2 task 10: "Perangkat" chip strings (loc153_*)
    }

    // =================================================================== Perpustakaan card (called from Nv110Lib.build, very bottom)
    static View libCard(final Context c, int card, int fg, int fg2, int line, int acc) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        int p = Nv120.dp(c, 14);
        r.setPadding(p, p, p, p);
        r.setBackground(Nv120.box(card, Nv120.dp(c, 20), line, 1));
        TextView plus = Nv120.one(c, "\u266B", 22, Nv120.on(acc | 0xFF000000), true);
        plus.setGravity(Gravity.CENTER);
        GradientDrawable g = new Nv225Gd();
        g.setShape(GradientDrawable.OVAL); g.setColor(acc | 0xFF000000);
        plus.setBackground(g);
        r.addView(plus, new LinearLayout.LayoutParams(Nv120.dp(c, 46), Nv120.dp(c, 46)));
        LinearLayout tx = new LinearLayout(c);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Nv120.one(c, t("pj122_card") + "  ( + )", 17, fg, true));
        tx.addView(Nv120.one(c, t("pj122_card_s"), 13, fg2, false));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.leftMargin = Nv120.dp(c, 14);
        r.addView(tx, tl);
        r.addView(Nv120.one(c, "\u203A", 24, fg2, false));
        r.setContentDescription(t("pj122_card"));
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { chooser(); } });
        return r;
    }

    static void chooser() {
        final Activity a = Nv120.act();
        if (a == null) return;
        if (Nv139Guest.blockProject(a)) return;   // 1.02 vc39 guest: Buat Proyek needs Google
        final Nv120.Th th = Nv120.th(a);
        LinearLayout col = Nv120Pl.col(a);
        col.setPadding(0, Nv120.dp(a, 18), 0, Nv120.dp(a, 18));
        TextView h = Nv120.tv(a, t("pj122_choose"), 18, th.fg, true);
        h.setPadding(Nv120.dp(a, 20), 0, Nv120.dp(a, 20), Nv120.dp(a, 8));
        col.addView(h);
        final Dialog[] d = new Dialog[1];
        // 1.22 vc31 task 8+9: Poster is the first choice (1 Poster, 2 Video lirik, 3 Video gaya daftar putar)
        Nv131Poster.init();   // registers the po131 strings
        col.addView(Nv120Pl.row(a, th, "image", t("po131_title"), t("po131_s"), new View.OnClickListener() { public void onClick(View v) {
            d[0].dismiss();
            try { new Nv131Poster(a).show(); Nv132Pack.offerOnce(a); } catch (Throwable e) { Log.w(TAG, "poster", e); NvUtil.toast(t("lv121_fail")); }
        }}, true));
        // 1.01 vc38 task 3: one "Video" type; 1.23 C7: opens the editor directly (no style sheet)
        col.addView(Nv120Pl.row(a, th, "play", t("vd138_title"), t("vd138_s"), new View.OnClickListener() { public void onClick(View v) {
            d[0].dismiss();
            videoStart(a, th);
        }}, true));
        // 1.01 vc38 task 3: Galeri Template (server)
        col.addView(Nv120Pl.row(a, th, "queue", t("gal138_title"), t("gal138_s"), new View.OnClickListener() { public void onClick(View v) {
            d[0].dismiss();
            Nv138Gal.browse(a);
        }}, true));
        // 1.22 vc32 (task 9): saved projects
        Nv132Proj.init();
        Nv132Proj.addSaved(a, th, col, d);
        Nv132Proj.checkOld(a);
        d[0] = Nv120Pl.sheet(a, th, col);
        d[0].show();
    }

    /** 1.23 C7 (vt): "Video" opens the playlist-video editor directly (the "Start with which style?" sheet and the
     *  Lyrics style were deleted by Nova). */
    static void videoStart(final Activity a, Nv120.Th th) {
        Nv122Lv.init();   // registers the vd138 strings
        try { new Nv122Lv(a).show(); Nv132Pack.offerOnce(a); } catch (Throwable e) { Log.w(TAG, "video", e); NvUtil.toast(t("lv121_fail")); }
    }

    // =================================================================== model
    static final class Song {
        final String id, title, artist, cover; final int dur;
        Song(String id, String title, String artist, String cover, int dur) { this.id = id; this.title = title; this.artist = artist; this.cover = cover; this.dur = dur; }
    }

    /** One song moment on the timeline. */
    static final class Clip {
        final Song s;
        long start, len;
        volatile File audio; volatile float[] wave; volatile Nv121Lrc.Lyrics L; volatile Bitmap cover;
        volatile boolean ready, failed, lyrDone;
        volatile int dlPct = -1;
        boolean userStart;
        final Nv122Snd.Snd snd = new Nv122Snd.Snd();   // 1.22c task 7
        final Nv122Snd.Bed bed = new Nv122Snd.Bed();   // 1.22c task 8+9
        // 1.23 C24 (vt): Profil per-part account name / caption / avatar (photo or clip; null = song cover)
        String tpName = "", tpCap = ""; Nv152VtMed tpAv;
        /** 1.23 C27 (vt): Kode per-line code edits, key = lyric line start (song ms); tpCodeV changes on every edit. */
        final java.util.Map<Long, String> tpCode = new java.util.HashMap<Long, String>(); int tpCodeV;
        Clip(Song s, long len) { this.s = s; this.len = len; }
        /** Length of this part in the video (tempo changes it). */
        long out() { return Math.max(1, Math.round(len / snd.speed())); }
        /** Song position heard at dt ms after this part starts in the video (lyrics follow the tempo). */
        long songT(long dt) { return start + Math.min(len, Math.round(dt * snd.speed())); }
        int durMs() { float[] w = wave; int d = s.dur > 0 ? s.dur * 1000 : 0; if (d <= 0 && w != null) d = w.length * 100; return d; }
        void clamp() {
            int d = durMs();
            if (d > 0) { if (len > d) len = d; start = Math.max(0, Math.min(start, d - len)); } else start = Math.max(0, start);
        }
        /** Start on the densest lyric window (or at 30 %). */
        void defaultStart() {
            if (userStart) return;
            Nv121Lrc.Lyrics l = L;
            int d = durMs();
            if (l != null && !l.empty() && !l.estimated) {
                long best = l.lines.get(0).t; int bestN = -1;
                for (Nv121Lrc.Line ln : l.lines) {
                    int n = 0;
                    for (Nv121Lrc.Line m : l.lines) if (m.t >= ln.t && m.t < ln.t + len) n++;
                    if (n > bestN) { bestN = n; best = ln.t; }
                }
                start = Math.max(0, best - 800);
            } else start = d > 0 ? d * 3L / 10 : 0;
            clamp();
        }
    }

    static final long XF = 800;   // crossfade between moments (ms)

    static long total(List<Clip> l) {
        long t = 0;
        for (int i = 0; i < l.size(); i++) t += l.get(i).out() - (i > 0 ? XF : 0);
        return Math.max(0, t);
    }
    static long offset(List<Clip> l, int k) {
        long t = 0;
        for (int i = 0; i < k; i++) t += l.get(i).out() - XF;
        return Math.max(0, t);
    }
    /** Clip shown at timeline time T (switches half way through a crossfade). */
    static int clipAt(List<Clip> l, long T) {
        int k = 0;
        for (int i = 1; i < l.size(); i++) if (T >= offset(l, i) + XF / 2) k = i;
        return l.isEmpty() ? -1 : k;
    }
    /** 1.22c: video length incl. an instrumental outro running past the last sung part. */
    static long span(List<Clip> l) {
        long t = total(l);
        for (int i = 0; i < l.size(); i++) if (l.get(i).bed.on) t = Math.max(t, Nv122Snd.bedEnd(l, i));
        return t;
    }
    static boolean allReady(List<Clip> l) { if (l.isEmpty()) return false; for (Clip c : l) if (!c.ready) return false; return true; }

    // =================================================================== loading (one worker, songs in order)
    static final ExecutorService LOADER = Executors.newSingleThreadExecutor();

    interface Changed { void on(); }

    static void load(final Context ac, final Clip c, final AtomicBoolean cancel, final Changed ch) {
        c.failed = false;
        new Thread(new Runnable() { public void run() {
            final Bitmap cb = Nv122Ui.loadCover(c.s.cover);
            c.cover = cb; post(cancel, ch);
            Nv121Lrc.Lyrics ly = null;
            try { ly = Nv157Lyr.chosen(c); /* r6-lyr: saved Lyrics source */ if (ly == null) ly = Nv121Lrc.load(c.s.id, c.s.title, c.s.artist, c.s.dur); } catch (Throwable e) { Log.w(TAG, "lrc", e); }
            if (ly != null) shiftByOffset(ly, c.s.id);
            c.L = ly == null ? new Nv121Lrc.Lyrics() : ly; c.lyrDone = true;
            if (c.wave != null) c.defaultStart();
            post(cancel, ch);
        }}, "nv122-meta").start();
        LOADER.execute(new Runnable() { public void run() {
            if (cancel.get()) return;
            try {
                Nv121Audio.Prog pg = new Nv121Audio.Prog() { public void on(int p) { c.dlPct = p; post(cancel, ch); } };
                // 1.23 r2 task 10 (loc): phone songs (Perangkat / converted videos) are read from the device, never downloaded
                File f = Nv153Loc.isDevice(c.s.id) ? Nv153Loc.projectFile(ac, c.s.id, pg, cancel) : Nv121Audio.fetch(ac, c.s.id, pg, cancel);
                float[] w = Nv121Audio.wave(f, c.s.dur, cancel);
                c.audio = f; c.wave = w; c.ready = true;
                if (c.lyrDone) c.defaultStart(); else c.clamp();
            } catch (Throwable e) {
                if (cancel.get()) return;
                Log.w(TAG, "audio " + c.s.id, e);
                c.failed = true;
            }
            post(cancel, ch);
        }});
    }

    static void post(final AtomicBoolean cancel, final Changed ch) {
        NvUtil.MAIN.post(new Runnable() { public void run() { if (!cancel.get()) try { ch.on(); } catch (Throwable e) { Log.w(TAG, "changed", e); } } });
    }

    // =================================================================== audio mix (44.1 kHz stereo, crossfades)
    static final int RATE = 44100;

    static short[] seg(File f, long fromMs, long toMs, AtomicBoolean cancel) throws Exception {
        return seg(f, fromMs, toMs, cancel, 0);
    }

    /**
     * 300: decode [fromMs, toMs) streaming ke SATU buffer stereo 44.1 kHz
     * (padFrames hening di depan untuk bed). Cara lama mengumpulkan semua
     * blok + salinan src + salinan out (3x ~53 MB untuk lagu 5 menit) di
     * atas akumulator mix — sumber OOM/crash sesudah batas 10/5 menit.
     * Hasil sama: panjang tepat pad+want, ekor tak terdecode tetap 0,
     * resample linear yang sama (Nv300MixPure.StreamPcm).
     */
    static short[] seg(File f, long fromMs, long toMs, AtomicBoolean cancel, int padFrames) throws Exception {
        int want = Nv300MixPure.framesForMs(toMs - fromMs, RATE);
        int pad = Math.max(0, padFrames);
        if (f.getName().endsWith(Nv131Ai.EXT)) {   // 1.22 vc31 task 1: AI instrumental (raw 44.1 kHz stereo s16)
            short[] raw = Nv131Ai.readRaw(f, Math.max(0, fromMs), Math.max(0, toMs));
            if (pad == 0 && raw.length == want * 2) return raw;
            short[] o = new short[(pad + want) * 2];
            System.arraycopy(raw, 0, o, pad * 2, Math.min(raw.length, want * 2));
            return o;
        }
        final Nv300MixPure.StreamPcm sp = new Nv300MixPure.StreamPcm(RATE, pad, want, true);
        Nv121Audio.decode(f, Math.max(0, fromMs) * 1000L, Math.max(0, toMs) * 1000L, cancel, new Nv121Audio.Sink() { public void pcm(short[] s, int n, int rate, int ch, long pts) {
            sp.feed(s, 0, n / Math.max(1, ch), ch, rate);
        }});
        return sp.finishPadded();
    }

    static Nv121Audio.Pcm mix(List<Clip> clips, AtomicBoolean cancel) throws Exception { return mix(clips, Long.MAX_VALUE, cancel); }

    static Nv121Audio.Pcm mix(List<Clip> clips, long capMs, AtomicBoolean cancel) throws Exception {
        long totalMs = Math.min(capMs, span(clips));
        int frames = Nv300MixPure.framesForMs(totalMs, RATE);
        // 300: akumulator langsung di hasil short (saturasi), tanpa float
        // penuh 10 menit (~212 MB) yang dulu hidup bersama hasil ~106 MB.
        Nv121Audio.Pcm p = new Nv121Audio.Pcm();
        p.rate = RATE; p.ch = 2;
        p.data = new short[frames * 2];
        short[] acc = p.data;
        int xf = (int) (XF * RATE / 1000L), edge = (int) (0.3 * RATE);
        for (int i = 0; i < clips.size(); i++) {
            if (cancel.get()) throw new InterruptedException("cancel");
            Clip c = clips.get(i);
            short[] s = seg(c.audio, c.start, c.start + c.len, cancel);
            s = Nv122Snd.process(s, c.snd, true, c.out() * RATE / 1000L);   // 1.22c task 7: Gaya suara
            int n = s.length / 2;
            int off = (int) (offset(clips, i) * RATE / 1000L);
            int fin = i == 0 ? edge : xf, fout = i == clips.size() - 1 && !c.bed.on ? edge : xf;
            for (int k = 0; k < n; k++) {
                int dst = off + k;
                if (dst >= frames) break;
                if (dst < 0) continue;
                float g = 1f;
                if (k < fin) g = k / (float) fin;
                if (n - k < fout) g = Math.min(g, (n - k) / (float) fout);
                Nv300MixPure.addSat(acc, 2 * dst, s[2 * k], g);
                Nv300MixPure.addSat(acc, 2 * dst + 1, s[2 * k + 1], g);
            }
        }
        Nv122Snd.addBeds(acc, frames, clips, cancel);   // 1.22c task 8+9
        return p;
    }

    // =================================================================== preview playback of the mix
    /**
     * 1.22b task 1: the song's own lyric offset (set in the app's lyric screen, ms; lyrics are shown at position + offset)
     * applies to the project too, so lines and words move by -offset.
     */
    static void shiftByOffset(Nv121Lrc.Lyrics L, String id) {
        if (L == null || L.lines == null || id == null) return;
        long off = 0;
        try {
            List<String[]> r = Nv120.q("SELECT lyricsOffset FROM song WHERE id = ?", id);
            if (!r.isEmpty() && r.get(0)[0] != null) off = Long.parseLong(r.get(0)[0].trim());
        } catch (Throwable ignored) {}
        if (off == 0 || Math.abs(off) > 15000) return;
        for (Nv121Lrc.Line ln : L.lines) {
            ln.t = Math.max(0, ln.t - off);
            if (ln.end < Long.MAX_VALUE / 8) ln.end = Math.max(ln.t + 1, ln.end - off);
            if (ln.wt != null) for (int i = 0; i < ln.wt.length; i++) ln.wt[i] = Math.max(0, ln.wt[i] - off);
            if (ln.we != null) for (int i = 0; i < ln.we.length; i++) ln.we[i] = Math.max(0, ln.we[i] - off);
            ln.ks = null; ln.ke = null; ln.kc0 = null; ln.kc1 = null;
        }
    }

    static final class Player {
        final android.media.AudioTimestamp ts = new android.media.AudioTimestamp();
        volatile AudioTrack at; volatile boolean run; Thread th; volatile long baseMs;
        void play(final Nv121Audio.Pcm p, long fromMs) {
            stop();
            final int bufMin = AudioTrack.getMinBufferSize(p.rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT);
            final AudioTrack t = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(p.rate).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                    .setBufferSizeInBytes(Math.max(bufMin * 2, 32768)).setTransferMode(AudioTrack.MODE_STREAM).build();
            at = t; run = true; baseMs = fromMs;
            final int from = (int) Math.min(p.data.length, (fromMs * p.rate / 1000L) * 2);
            t.play();
            th = new Thread(new Runnable() { public void run() {
                int pos = from;
                try {
                    while (run && pos < p.data.length) {
                        int n = Math.min(8192, p.data.length - pos);
                        int w = t.write(p.data, pos, n);
                        if (w <= 0) break;
                        pos += w;
                    }
                } catch (Throwable ignored) {}
            }}, "nv122-play");
            th.start();
        }
        long pos() {
            AudioTrack t = at;
            if (t == null) return -1;
            try {
                // 1.22b: the frame being heard right now (output latency compensated) when the device reports it
                int rate = t.getSampleRate();
                synchronized (ts) {
                    if (t.getTimestamp(ts) && ts.framePosition > 0) {
                        long fr = ts.framePosition + (System.nanoTime() - ts.nanoTime) * rate / 1000000000L;
                        long head = t.getPlaybackHeadPosition();
                        if (fr >= 0 && Math.abs(fr - head) < rate) return baseMs + fr * 1000L / rate;
                    }
                }
                return baseMs + t.getPlaybackHeadPosition() * 1000L / rate;
            } catch (Throwable e) { return -1; }
        }
        boolean playing() { return at != null && run; }
        void stop() {
            run = false;
            AudioTrack t = at; at = null;
            if (t != null) { try { t.pause(); t.flush(); t.stop(); } catch (Throwable ignored) {} try { t.release(); } catch (Throwable ignored) {} }
        }
    }

    // =================================================================== song picker (inside the project)
    static void pickSong(final Activity a, final List<Song> here, final Nv120List.Cb<Song> cb) {
        final Nv120.Th th = Nv120.th(a);
        final Dialog d = new Dialog(a, th.dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        final Nv122Ui ui = new Nv122Ui(a, th);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(th.bg);
        root.addView(ui.header(t("pj122_pick"), new Runnable() { public void run() { d.dismiss(); } }));
        final EditText q = new EditText(a);
        q.setHint(t("pj122_search"));
        q.setSingleLine(true);
        q.setTextColor(Nv120.on(th.card)); q.setHintTextColor(Nv120.on2(th.card));
        q.setBackground(Nv120.box(th.card, ui.dp(22), th.line, 1));
        q.setPadding(ui.dp(16), ui.dp(10), ui.dp(16), ui.dp(10));
        LinearLayout.LayoutParams ql = new LinearLayout.LayoutParams(-1, -2);
        ql.leftMargin = ui.dp(16); ql.rightMargin = ui.dp(16);
        root.addView(q, ql);
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        final LinearLayout chips = new LinearLayout(a);
        chips.setPadding(ui.dp(16), ui.dp(10), ui.dp(16), ui.dp(6));
        hs.addView(chips);
        root.addView(hs);
        ScrollView sv = new ScrollView(a);
        final LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, 0, 0, ui.dp(24));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        final int[] src = {here != null && !here.isEmpty() ? -1 : 0};
        // 1.23 r2 task 10 (loc): chip 5 "Perangkat" = files on the phone (Lagu | Video, Nv153Loc)
        final String[] names = {t("pj122_src_fav"), t("pj122_src_lib"), t("pj122_src_dl"), t("pj122_src_hist"), t("pj122_src_pl"), t("loc153_device")};
        final Runnable[] reload = new Runnable[1];
        final int[] gen = {0};
        final Nv120List.Cb<Song> pickCb = new Nv120List.Cb<Song>() { public void on(Song s) { d.dismiss(); cb.on(s); } };
        reload[0] = new Runnable() { public void run() {
            chips.removeAllViews();
            if (here != null && !here.isEmpty())
                ui.chip(chips, t("pj122_src_here"), src[0] == -1, new View.OnClickListener() { public void onClick(View v) { src[0] = -1; q.setText(""); reload[0].run(); } });
            for (int i = 0; i < names.length; i++) {
                final int k = i;
                ui.chip(chips, names[i], src[0] == i, new View.OnClickListener() { public void onClick(View v) { src[0] = k; q.setText(""); reload[0].run(); } });
            }
            if (src[0] == 5) {   // 1.23 r2 task 10 (loc): Perangkat — the search box filters the phone's files
                Nv153Loc.pickerFill(a, th, ui, list, q.getText().toString().trim(), pickCb, d, reload[0], gen);
                return;
            }
            list.removeAllViews();
            TextView w = Nv120.tv(a, t("pj122_loading"), 14, th.fg2, false);
            w.setPadding(ui.dp(20), ui.dp(16), ui.dp(20), ui.dp(16));
            list.addView(w);
            final int my = ++gen[0];
            final String query = q.getText().toString().trim();
            final int s0 = src[0];
            new Thread(new Runnable() { public void run() {
                final List<Song> songs = new ArrayList<Song>();
                final List<Nv120.Pl> pls = new ArrayList<Nv120.Pl>();
                try {
                    if (query.length() > 0) songs.addAll(rows(Nv120.q("SELECT " + Nv120.ROW_COLS + " FROM song s WHERE IFNULL(s.isLocal, 0) = 0 AND IFNULL(s.isEpisode, 0) = 0 AND (s.title LIKE ? OR EXISTS "
                            + "(SELECT 1 FROM song_artist_map sam JOIN artist ar ON ar.id = sam.artistId WHERE sam.songId = s.id AND ar.name LIKE ?)) ORDER BY s.totalPlayTime DESC LIMIT 200",
                            "%" + query + "%", "%" + query + "%")));
                    else if (s0 == -1) songs.addAll(here);
                    else if (s0 == 0) songs.addAll(rowsL(Nv120.likedRows()));
                    else if (s0 == 1) songs.addAll(rows(Nv120.q("SELECT " + Nv120.ROW_COLS + " FROM song s WHERE s.inLibrary IS NOT NULL AND IFNULL(s.isLocal, 0) = 0 ORDER BY s.inLibrary DESC LIMIT 500")));
                    else if (s0 == 2) songs.addAll(rowsL(Nv120.downloadedRows()));
                    else if (s0 == 3) songs.addAll(rows(Nv120.q("SELECT " + Nv120.ROW_COLS + " FROM song s JOIN (SELECT songId, MAX(timestamp) ts FROM event GROUP BY songId) e ON e.songId = s.id "
                            + "WHERE IFNULL(s.isLocal, 0) = 0 ORDER BY e.ts DESC LIMIT 300")));
                    else pls.addAll(Nv120.playlists(false));
                } catch (Throwable e) { Log.w(TAG, "pick", e); }
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (my != gen[0] || !d.isShowing()) return;
                    list.removeAllViews();
                    if (!pls.isEmpty()) {
                        for (final Nv120.Pl p : pls) list.addView(Nv120Pl.libRow(a, th, p.thumb, p.name, Nv105T.f("pl120_n", p.count), false, p.cover != null, new View.OnClickListener() { public void onClick(View v) {   // r7-pl #6
                            playlistSongs(a, th, ui, list, p, pickCb, gen, d);
                        }}));
                        return;
                    }
                    fill(a, th, ui, list, songs, pickCb);
                }});
            }}, "nv122-pick").start();
        }};
        q.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
            public void onTextChanged(CharSequence s, int x, int y, int z) {}
            public void afterTextChanged(Editable e) {
                NvUtil.MAIN.removeCallbacks(reload[0]);
                NvUtil.MAIN.postDelayed(reload[0], 350);
            }
        });
        d.setContentView(root);
        ui.fullWindow(d);
        // 1.23 r2 task 10 (loc): Perangkat refreshes when Musik lokal / the video list finish loading or a permission is granted
        final Runnable devChanged = new Runnable() { public void run() { if (src[0] == 5 && d.isShowing()) reload[0].run(); } };
        synchronized (Nv149LmLib.LISTENERS) { Nv149LmLib.LISTENERS.add(devChanged); }
        Nv153Loc.vListen(devChanged, true);
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface x) {
            NvUtil.MAIN.removeCallbacks(reload[0]);
            synchronized (Nv149LmLib.LISTENERS) { Nv149LmLib.LISTENERS.remove(devChanged); }
            Nv153Loc.vListen(devChanged, false);
        } });
        reload[0].run();
        d.show();
    }

    static void playlistSongs(final Activity a, final Nv120.Th th, final Nv122Ui ui, final LinearLayout list, final Nv120.Pl p,
                              final Nv120List.Cb<Song> cb, final int[] gen, final Dialog d) {
        list.removeAllViews();
        TextView w = Nv120.tv(a, t("pj122_loading"), 14, th.fg2, false);
        w.setPadding(ui.dp(20), ui.dp(16), ui.dp(20), ui.dp(16));
        list.addView(w);
        final int my = ++gen[0];
        new Thread(new Runnable() { public void run() {
            final List<Song> songs = new ArrayList<Song>();
            try {
                if ("liked".equals(p.id)) songs.addAll(rowsL(Nv120.likedRows())); else songs.addAll(rowsL(Nv120.playlistRows(p.id)));
            } catch (Throwable e) { Log.w(TAG, "pl", e); }
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (my != gen[0] || !d.isShowing()) return;
                list.removeAllViews();
                TextView h = Nv120.one(a, p.name, 16, th.fg, true);
                h.setPadding(ui.dp(20), ui.dp(8), ui.dp(20), ui.dp(4));
                list.addView(h);
                fill(a, th, ui, list, songs, cb);
            }});
        }}, "nv122-pl").start();
    }

    static void fill(Activity a, Nv120.Th th, Nv122Ui ui, LinearLayout list, List<Song> songs, final Nv120List.Cb<Song> cb) {
        if (songs.isEmpty()) {
            TextView e = Nv120.tv(a, t("pj122_empty"), 14, th.fg2, false);
            e.setPadding(ui.dp(20), ui.dp(16), ui.dp(20), ui.dp(16));
            list.addView(e);
            return;
        }
        for (final Song s : songs) {
            String sub = (s.artist == null ? "" : s.artist) + (s.dur > 0 ? " • " + Nv120.dur(s.dur) : "");
            list.addView(Nv120Pl.libRow(a, th, s.cover, s.title == null ? s.id : s.title, sub, false, new View.OnClickListener() { public void onClick(View v) { cb.on(s); } }));
        }
    }

    static List<Song> rows(List<String[]> rs) {
        List<Song> o = new ArrayList<Song>();
        for (String[] r : rs) { Nv120.Row x = Nv120.row(r, 0); if (!x.ep) o.add(new Song(x.id, x.title, x.artist, x.thumb, x.dur)); }
        return o;
    }
    static List<Song> rowsL(List<Nv120.Row> rs) {
        List<Song> o = new ArrayList<Song>();
        for (Nv120.Row x : rs) if (!x.ep) o.add(new Song(x.id, x.title, x.artist, x.thumb, x.dur));
        return o;
    }
}
