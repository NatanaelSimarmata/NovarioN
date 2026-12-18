package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.GapComposer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.graphics.painter.Painter;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import androidx.navigation.NavHostController;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import org.json.JSONObject;

/**
 * NovarioN 1.12 vc49 (worker lm) — tasks 10 + 12 "Musik lokal": one themed screen (Perpustakaan entry, route "local_songs"
 * patched to here) with tabs Lagu / Album / Artis / Folder / [Genre] / Server, and ONE Pengaturan › Penyimpanan row
 * (folders to scan, Pindai ulang, network servers). Guests may use everything (nothing here needs an account).
 */
public final class Nv149Lm {
    static final String TAG = "Nv149Lm";

    static void P(String k, String en, String id, String fr, String hu, String ja, String zh) { Nv105T.p(k, en, id, fr, hu, ja, zh); }

    static {
        P("lm149_title", "Local music", "Musik lokal", "Musique locale", "Helyi zene", "ローカル音楽", "本機音樂");
        P("lm149_songs", "Songs", "Lagu", "Titres", "Dalok", "曲", "歌曲");
        P("lm149_albums", "Albums", "Album", "Albums", "Albumok", "アルバム", "專輯");
        P("lm149_artists", "Artists", "Artis", "Artistes", "Előadók", "アーティスト", "藝人");
        P("lm149_folders", "Folders", "Folder", "Dossiers", "Mappák", "フォルダ", "資料夾");
        P("lm149_genres", "Genres", "Genre", "Genres", "Műfajok", "ジャンル", "曲風");
        P("lm149_servers", "Servers", "Server", "Serveurs", "Szerverek", "サーバー", "伺服器");
        P("lm149_play_all", "Play all", "Putar semua", "Tout lire", "Összes lejátszása", "すべて再生", "全部播放");
        P("lm149_shuffle", "Shuffle", "Acak", "Aléatoire", "Keverés", "シャッフル", "隨機播放");
        P("lm149_dups", "Duplicates (%d)", "Duplikat (%d)", "Doublons (%d)", "Duplikátumok (%d)", "重複 (%d)", "重複 (%d)");
        P("lm149_dup_t", "Duplicate songs", "Lagu duplikat", "Titres en double", "Duplikált dalok", "重複している曲", "重複的歌曲");
        P("lm149_dup_d", "Same title, artist and length. Nothing is deleted — play or edit them here.", "Judul, artis, dan durasi sama. Tidak ada yang dihapus — putar atau edit di sini.",
                "Même titre, artiste et durée. Rien n'est supprimé.", "Azonos cím, előadó és hossz. Semmi sem törlődik.", "タイトル・アーティスト・長さが同じ曲です。削除はされません。", "標題、藝人與長度相同。不會刪除任何檔案。");
        P("lm149_search", "Search local music", "Cari di Musik lokal", "Rechercher", "Keresés", "ローカル音楽を検索", "搜尋本機音樂");
        P("lm149_empty", "No songs found. Check the folders in Settings › Storage › Local music, or tap Rescan.",
                "Belum ada lagu. Cek folder di Pengaturan › Penyimpanan › Musik lokal, atau ketuk Pindai ulang.",
                "Aucun titre. Vérifiez les dossiers dans Paramètres › Stockage › Musique locale.", "Nincs dal. Ellenőrizd a mappákat: Beállítások › Tárhely › Helyi zene.",
                "曲が見つかりません。設定 › ストレージ › ローカル音楽 でフォルダを確認してください。", "找不到歌曲。請到 設定 › 儲存空間 › 本機音樂 檢查資料夾。");
        P("lm149_loading", "Scanning…", "Memindai…", "Analyse…", "Keresés…", "スキャン中…", "掃描中…");
        P("lm149_perm_t", "Allow access to your music", "Izinkan akses ke musikmu", "Autoriser l'accès à votre musique", "Engedélyezd a zenéid elérését", "音楽へのアクセスを許可", "允許存取你的音樂");
        P("lm149_perm_d", "NovarioN needs the Music and audio permission to show the songs on this phone. Nothing is uploaded.",
                "NovarioN perlu izin Musik dan audio untuk menampilkan lagu di HP ini. Tidak ada yang diunggah.",
                "NovarioN a besoin de l'autorisation Musique et audio. Rien n'est envoyé.", "A NovarioN-nak a Zene és hang engedély kell. Semmi nem töltődik fel.",
                "この端末の曲を表示するには「音楽とオーディオ」の許可が必要です。アップロードはされません。", "需要「音樂和音訊」權限才能顯示本機歌曲，不會上傳任何內容。");
        P("lm149_perm_b", "Allow", "Izinkan", "Autoriser", "Engedélyezés", "許可", "允許");
        P("lm149_perm_set", "Open app settings", "Buka pengaturan aplikasi", "Ouvrir les paramètres", "Alkalmazásbeállítások", "アプリ設定を開く", "開啟應用程式設定");
        P("lm149_next", "Play next", "Putar berikutnya", "Lire ensuite", "Következő", "次に再生", "下一首播放");
        P("lm149_queue", "Add to queue", "Tambah ke antrean", "Ajouter à la file", "Sorba", "キューに追加", "加入佇列");
        P("lm149_edit", "Edit info", "Edit info", "Modifier les infos", "Adatok szerkesztése", "情報を編集", "編輯資訊");
        P("lm149_edit_d", "Saved only in NovarioN; the file itself is not changed.", "Disimpan di NovarioN saja; file aslinya tidak diubah.",
                "Enregistré dans NovarioN uniquement ; le fichier n'est pas modifié.", "Csak a NovarioN-ban mentődik; a fájl nem változik.", "NovarioN 内にのみ保存され、ファイルは変更されません。", "只儲存在 NovarioN，不會修改檔案本身。");
        P("lm149_f_title", "Title", "Judul", "Titre", "Cím", "タイトル", "標題");
        P("lm149_f_artist", "Artist", "Artis", "Artiste", "Előadó", "アーティスト", "藝人");
        P("lm149_f_album", "Album", "Album", "Album", "Album", "アルバム", "專輯");
        P("lm149_reset", "Restore original", "Kembalikan asli", "Rétablir", "Eredeti visszaállítása", "元に戻す", "還原");
        P("lm149_save", "Save", "Simpan", "Enregistrer", "Mentés", "保存", "儲存");
        P("lm149_unknown", "Unknown", "Tidak diketahui", "Inconnu", "Ismeretlen", "不明", "未知");
        P("lm149_n", "%d songs", "%d lagu", "%d titres", "%d dal", "%d 曲", "%d 首歌");
        P("lm149_add_srv", "Add server", "Tambah server", "Ajouter un serveur", "Szerver hozzáadása", "サーバーを追加", "新增伺服器");
        P("lm149_edit_srv", "Edit server", "Edit server", "Modifier le serveur", "Szerver szerkesztése", "サーバーを編集", "編輯伺服器");
        P("lm149_rm_srv", "Remove server", "Hapus server", "Supprimer le serveur", "Szerver eltávolítása", "サーバーを削除", "移除伺服器");
        P("lm149_rm_q", "Remove %s? Its saved password is deleted too.", "Hapus %s? Kata sandi yang tersimpan juga dihapus.", "Supprimer %s ? Le mot de passe est aussi effacé.",
                "Eltávolítod: %s? A jelszó is törlődik.", "%s を削除しますか？保存されたパスワードも削除されます。", "要移除 %s 嗎？已儲存的密碼也會刪除。");
        P("lm149_name", "Name (optional)", "Nama (opsional)", "Nom (facultatif)", "Név (opcionális)", "名前（任意）", "名稱（選填）");
        P("lm149_dav_addr", "Address, e.g. https://nas.local:5006/music", "Alamat, mis. https://nas.local:5006/music", "Adresse, ex. https://nas.local:5006/music",
                "Cím, pl. https://nas.local:5006/music", "アドレス 例: https://nas.local:5006/music", "位址，例如 https://nas.local:5006/music");
        P("lm149_smb_addr", "Address, e.g. nas.local/Music", "Alamat, mis. nas.local/Music", "Adresse, ex. nas.local/Music", "Cím, pl. nas.local/Music", "アドレス 例: nas.local/Music", "位址，例如 nas.local/Music");
        P("lm149_user", "Username (empty = guest)", "Nama pengguna (kosong = tamu)", "Utilisateur (vide = invité)", "Felhasználó (üres = vendég)", "ユーザー名（空欄 = ゲスト）", "使用者名稱（空白 = 訪客）");
        P("lm149_pass", "Password", "Kata sandi", "Mot de passe", "Jelszó", "パスワード", "密碼");
        P("lm149_pass_keep", "Password (leave empty to keep)", "Kata sandi (kosongkan jika tetap)", "Mot de passe (vide = inchangé)", "Jelszó (üres = marad)", "パスワード（空欄で変更なし）", "密碼（留空則不變）");
        P("lm149_trust", "Accept self-signed certificate (home NAS)", "Terima sertifikat self-signed (NAS rumah)", "Accepter un certificat auto-signé", "Önaláírt tanúsítvány elfogadása",
                "自己署名証明書を許可（自宅NAS）", "接受自簽憑證（家用 NAS）");
        P("lm149_pw_note", "The password is stored only on this phone, encrypted, and never synced or backed up.",
                "Kata sandi hanya disimpan di HP ini, terenkripsi, dan tidak pernah disinkronkan atau dicadangkan.",
                "Le mot de passe reste chiffré sur ce téléphone, jamais synchronisé.", "A jelszó titkosítva csak ezen a telefonon marad.", "パスワードはこの端末にのみ暗号化して保存され、同期やバックアップはされません。", "密碼只會加密儲存在這支手機，不會同步或備份。");
        P("lm149_test", "Test & save", "Tes & simpan", "Tester et enregistrer", "Teszt és mentés", "テストして保存", "測試並儲存");
        P("lm149_save_anyway", "Save anyway", "Simpan saja", "Enregistrer quand même", "Mentés így is", "このまま保存", "仍要儲存");
        P("lm149_testing", "Connecting…", "Menghubungkan…", "Connexion…", "Kapcsolódás…", "接続中…", "連線中…");
        P("lm149_err", "Could not connect: %s", "Gagal tersambung: %s", "Connexion impossible : %s", "Nem sikerült kapcsolódni: %s", "接続できません: %s", "無法連線：%s");
        P("lm149_bad_addr", "Check the address", "Periksa alamatnya", "Vérifiez l'adresse", "Ellenőrizd a címet", "アドレスを確認してください", "請檢查位址");
        P("lm149_play_folder", "Play this folder", "Putar folder ini", "Lire ce dossier", "Mappa lejátszása", "このフォルダを再生", "播放此資料夾");
        P("lm149_no_srv", "No servers yet. Add a WebDAV or SMB share (NAS / PC) to stream your music over Wi-Fi.",
                "Belum ada server. Tambahkan WebDAV atau SMB (NAS / PC) untuk memutar musik lewat Wi-Fi.",
                "Aucun serveur. Ajoutez un partage WebDAV ou SMB (NAS / PC).", "Még nincs szerver. Adj hozzá WebDAV vagy SMB megosztást.", "サーバーがありません。WebDAV または SMB（NAS / PC）を追加してください。", "尚無伺服器。新增 WebDAV 或 SMB（NAS / PC）即可透過 Wi-Fi 播放。");
        P("lm149_empty_dir", "No music in this folder", "Tidak ada musik di folder ini", "Aucune musique ici", "Nincs zene ebben a mappában", "このフォルダに音楽はありません", "此資料夾沒有音樂");
        P("lm149_rescan", "Rescan", "Pindai ulang", "Réanalyser", "Újrakeresés", "再スキャン", "重新掃描");
        P("lm149_rescan_d", "Look again for new, changed or deleted songs", "Cari lagi lagu baru, berubah, atau terhapus", "Rechercher les titres ajoutés ou supprimés",
                "Új, módosult vagy törölt dalok keresése", "追加・変更・削除された曲を再検索", "重新尋找新增、變更或刪除的歌曲");
        P("lm149_scan_folders", "Folders to scan", "Folder yang dipindai", "Dossiers analysés", "Keresett mappák", "スキャンするフォルダ", "要掃描的資料夾");
        P("lm149_all_folders", "All folders", "Semua folder", "Tous les dossiers", "Minden mappa", "すべてのフォルダ", "所有資料夾");
        P("lm149_n_folders", "%d selected", "%d dipilih", "%d sélectionnés", "%d kiválasztva", "%d 件選択", "已選 %d 個");
        P("lm149_folders_d", "Tick the folders to include. Nothing ticked = all folders.", "Centang folder yang dipakai. Tidak ada yang dicentang = semua folder.",
                "Cochez les dossiers à inclure. Aucun = tous.", "Jelöld be a mappákat. Semmi = mind.", "含めるフォルダにチェック。未選択 = すべて。", "勾選要包含的資料夾。未勾選 = 全部。");
        P("lm149_add_tree", "Add another folder", "Tambah folder lain", "Ajouter un dossier", "Másik mappa hozzáadása", "フォルダを追加", "新增其他資料夾");
        P("lm149_add_tree_d", "With the file picker — for files that don't appear (e.g. DSD .dsf/.dff)", "Lewat pemilih file — untuk file yang tidak muncul (mis. DSD .dsf/.dff)",
                "Via le sélecteur — pour les fichiers absents (ex. DSD .dsf/.dff)", "Fájlválasztóval — a nem látszó fájlokhoz (pl. DSD)", "ファイル選択で — 表示されないファイル用（例: DSD .dsf/.dff）", "使用檔案選擇器 — 用於未顯示的檔案（如 DSD .dsf/.dff）");
        P("lm149_rm_tree", "Remove folder", "Hapus folder", "Retirer le dossier", "Mappa eltávolítása", "フォルダを削除", "移除資料夾");
        P("lm149_net", "Network servers", "Server jaringan", "Serveurs réseau", "Hálózati szerverek", "ネットワークサーバー", "網路伺服器");
        P("lm149_net_d", "WebDAV and SMB (NAS / PC)", "WebDAV dan SMB (NAS / PC)", "WebDAV et SMB (NAS / PC)", "WebDAV és SMB (NAS / PC)", "WebDAV と SMB（NAS / PC）", "WebDAV 與 SMB（NAS / PC）");
        P("lm149_row_sub", "%1$d songs · %2$d servers", "%1$d lagu · %2$d server", "%1$d titres · %2$d serveurs", "%1$d dal · %2$d szerver", "%1$d 曲 · %2$d サーバー", "%1$d 首歌 · %2$d 個伺服器");
        P("lm149_row_d", "Folders, rescan and network servers", "Folder, pindai ulang, dan server jaringan", "Dossiers, analyse et serveurs", "Mappák, újrakeresés, szerverek", "フォルダ・再スキャン・サーバー", "資料夾、重新掃描與伺服器");
        P("lm149_edited", "edited", "diedit", "modifié", "szerkesztve", "編集済み", "已編輯");
        Nv153Loc.init();   // 1.23 r2 task 10b: "Video" tab label (loc153_videos) registered before the first buildTabs
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }
    static int dp(Context c, float v) { return Nv120.dp(c, v); }

    // =================================================================== route "local_songs" (patched in NavigationBuilderKt)
    static final Function1 UPDATE = new Function1() { public Object invoke(Object o) { return Unit.INSTANCE; } };
    static WeakReference<Screen> LAST = new WeakReference<Screen>(null);

    /** Replaces LocalSongsScreen(nav, vm, composer, changed) — same arguments, vm unused. */
    public static void route(final NavHostController nav, Object vm, Composer composer, int changed) {
        GapComposer g = (GapComposer) composer;
        g.startReplaceGroup(0x4e563149);
        try {
            Function1 factory = new Function1() { public Object invoke(Object o) {
                Context c = (Context) o;
                Activity a = Nv120.act();
                if (a == null && c instanceof Activity) a = (Activity) c;
                Screen s = LAST.get();
                if (s == null || s.a != a) { s = new Screen(a, nav); LAST = new WeakReference<Screen>(s); }
                else s.nav = nav;
                View v = s.root;
                try { if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v); } catch (Throwable ignored) {}
                s.resume();
                return v;
            }};
            AndroidView_androidKt.AndroidView(factory, SizeKt.fillMaxSize(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), UPDATE, composer, 0, 0);
        } catch (Throwable t) { Log.w(TAG, "route", t); }
        g.end(false);
    }

    // =================================================================== list model
    static final int K_SONG = 0, K_GROUP = 1, K_DIR = 2, K_FILE = 3, K_SERVER = 4, K_INFO = 5, K_VIDEO = 6;   // K_VIDEO: 1.23 r2 task 10b (loc)

    static final class Item {
        int kind; String title, sub, key; Nv149LmLib.Song song; List<Nv149LmLib.Song> songs;
        Nv149LmNet.Entry entry; Nv149LmNet.Server server;
        Nv153Loc.Vid vid;   // 1.23 r2 task 10b (loc)
    }

    static final java.util.concurrent.ExecutorService COV = java.util.concurrent.Executors.newSingleThreadExecutor();

    /** The screen (Views). One per activity, kept across visits so the tab / folder stays where it was. */
    static final class Screen {
        final Activity a; NavHostController nav; final Nv120.Th th;
        final FrameLayout root; final ListView list; final TextView head, msg; final LinearLayout tabs, actions; final EditText search;
        final Adapter ad = new Adapter();
        int tab = 0;                      // 0 songs 1 albums 2 artists 3 folders 4 genres 5 servers 6 videos (1.23 r2 task 10b)
        String groupKey;                  // open album/artist/folder/genre
        Nv149LmNet.Server srv; final ArrayList<String> path = new ArrayList<String>();   // open server + folder stack
        List<Nv149LmNet.Entry> dir; String dirErr; boolean dirLoading;
        boolean dupMode;
        // 252: pilih banyak (lagu perangkat + file server; grup/folder/video tidak bisa dipilih)
        boolean selMode;
        final java.util.LinkedHashMap<String, Nv149LmLib.Song> selSongs = new java.util.LinkedHashMap<String, Nv149LmLib.Song>();
        Nv252Sel.Bar selBar;
        final Runnable onLib = new Runnable() { public void run() { refresh(); } };
        final Runnable onVid = new Runnable() { public void run() { if (tab == 6) refresh(); } };   // 1.23 r2 task 10b

        Screen(Activity a, NavHostController nav) {
            this.a = a; this.nav = nav; th = Nv120.th(a);
            root = new FrameLayout(a);
            root.setBackgroundColor(th.bg);
            root.setPadding(0, Nv120.statusBar(a), 0, Nv120Pg.navBar(a) + dp(a, 76));
            LinearLayout col = Nv120Pl.col(a);
            root.addView(col, new FrameLayout.LayoutParams(-1, -1));
            // header: back · title · rescan
            LinearLayout hd = new LinearLayout(a);
            hd.setGravity(Gravity.CENTER_VERTICAL);
            hd.setPadding(dp(a, 8), dp(a, 6), dp(a, 8), dp(a, 2));
            hd.addView(iconBtn("back", new View.OnClickListener() { public void onClick(View v) { back(); } }));
            head = Nv120.one(a, t("lm149_title"), 21f, th.fg, true);
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(0, -2, 1f); hl.leftMargin = dp(a, 6);
            hd.addView(head, hl);
            hd.addView(iconBtn("refresh", new View.OnClickListener() { public void onClick(View v) {
                NvUtil.toast(t("lm149_loading")); Nv149LmLib.rescan(Screen.this.a);
                Nv153Loc.vDirty = true; if (tab == 6) Nv153Loc.vReload(Screen.this.a);   // 1.23 r2 task 10b
            }}));
            col.addView(hd);
            // search
            search = new EditText(a);
            search.setSingleLine(true);
            search.setHint(t("lm149_search"));
            search.setTextColor(th.fg); search.setHintTextColor(th.fg2); search.setTextSize(15f);
            search.setBackground(Nv120.box(th.card2, dp(a, 22), th.line, dp(a, 1)));
            search.setPadding(dp(a, 16), dp(a, 9), dp(a, 16), dp(a, 9));
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2); sl.setMargins(dp(a, 16), dp(a, 4), dp(a, 16), dp(a, 6));
            col.addView(search, sl);
            search.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int i, int j, int k) {}
                public void onTextChanged(CharSequence s, int i, int j, int k) {}
                public void afterTextChanged(Editable e) { refresh(); }
            });
            // tabs
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            tabs = new LinearLayout(a);
            tabs.setPadding(dp(a, 12), 0, dp(a, 12), 0);
            hs.addView(tabs);
            col.addView(hs);
            actions = new LinearLayout(a);
            actions.setGravity(Gravity.CENTER_VERTICAL);
            actions.setPadding(dp(a, 12), dp(a, 8), dp(a, 12), dp(a, 2));
            HorizontalScrollView hs2 = new HorizontalScrollView(a);
            hs2.setHorizontalScrollBarEnabled(false);
            hs2.addView(actions);
            col.addView(hs2);
            msg = Nv120.tv(a, "", 14f, th.fg2, false);
            msg.setPadding(dp(a, 24), dp(a, 16), dp(a, 24), dp(a, 8));
            msg.setVisibility(View.GONE);
            col.addView(msg);
            list = new ListView(a);
            list.setDivider(null);
            list.setSelector(new android.graphics.drawable.ColorDrawable(0));
            list.setAdapter(ad);
            list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
                public void onItemClick(android.widget.AdapterView<?> p, View v, int pos, long id) { click(ad.items.get(pos), pos); }
            });
            // 252: tahan lama lagu = masuk mode pilih banyak
            list.setOnItemLongClickListener(new android.widget.AdapterView.OnItemLongClickListener() {
                public boolean onItemLongClick(android.widget.AdapterView<?> p, View v, int pos, long id) {
                    Item it = ad.items.get(pos);
                    if (!selectable(it)) return false;
                    try { Nv174Ui.haptic(v); } catch (Throwable ignored) {}
                    if (selMode) selToggle(it.song); else selEnter(it.song);
                    return true;
                }
            });
            col.addView(list, new LinearLayout.LayoutParams(-1, 0, 1f));
            // 252: bilah aksi bawah mode pilih banyak
            selBar = Nv252Sel.makeBar(a, th,
                    new Runnable() { public void run() { selAllToggle(); } },
                    new Runnable() { public void run() { selDelete(); } },
                    new Runnable() { public void run() { selPlaylist(); } },
                    new Runnable() { public void run() { selCreate(); } },
                    new Runnable() { public void run() { selExit(); } });
            root.addView(selBar.view, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        }

        View iconBtn(String ico, View.OnClickListener l) {
            FrameLayout f = new FrameLayout(a);
            f.setPadding(dp(a, 10), dp(a, 10), dp(a, 10), dp(a, 10));
            f.addView(new Nv120.Ico(a, ico, th.fg), new FrameLayout.LayoutParams(dp(a, 24), dp(a, 24)));
            f.setBackground(Nv120Pl.ripple(a));
            f.setOnClickListener(l);
            return f;
        }

        void resume() {
            synchronized (Nv149LmLib.LISTENERS) { if (!Nv149LmLib.LISTENERS.contains(onLib)) Nv149LmLib.LISTENERS.add(onLib); }
            Nv153Loc.vListen(onVid, true);   // 1.23 r2 task 10b
            if (!Nv149LmLib.loaded || Nv149LmLib.dirty) Nv149LmLib.reload(a);
            refresh();
        }

        void back() {
            if (selMode) { selExit(); return; }   // 252
            if (dupMode) { dupMode = false; refresh(); return; }
            if (groupKey != null) { groupKey = null; refresh(); return; }
            if (srv != null) {
                if (!path.isEmpty()) { path.remove(path.size() - 1); }
                if (path.isEmpty()) srv = null; else { loadDir(); return; }
                refresh(); return;
            }
            try { if (nav != null) nav.popBackStack(); } catch (Throwable t) { Log.w(TAG, "pop", t); }
        }

        String q() { return search.getText().toString().trim(); }

        void buildTabs(boolean genre) {
            tabs.removeAllViews();
            String[] keys = {"lm149_songs", "lm149_albums", "lm149_artists", "lm149_folders", "lm149_genres", "lm149_servers", "loc153_videos"};   // + Video (1.23 r2 task 10b)
            for (int i = 0; i < keys.length; i++) {
                if (i == 4 && !genre) continue;
                final int ti = i;
                TextView p = Nv120Pl.pill(a, th, t(keys[i]), tab == i);
                p.setTextSize(14f);
                p.setPadding(dp(a, 16), dp(a, 8), dp(a, 16), dp(a, 8));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.setMargins(dp(a, 4), 0, dp(a, 4), 0);
                tabs.addView(p, lp);
                p.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    selMode = false; selSongs.clear();   // 252: ganti tab = pilihan dibatalkan
                    tab = ti; groupKey = null; dupMode = false; srv = null; path.clear(); refresh();
                }});
            }
        }

        void action(String label, boolean filled, View.OnClickListener l) {
            TextView p = Nv120Pl.pill(a, th, label, filled);
            p.setTextSize(14f);
            p.setPadding(dp(a, 16), dp(a, 8), dp(a, 16), dp(a, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.setMargins(dp(a, 4), 0, dp(a, 4), 0);
            actions.addView(p, lp);
            p.setOnClickListener(l);
        }

        void message(String s) { msg.setText(s == null ? "" : s); msg.setVisibility(s == null ? View.GONE : View.VISIBLE); }

        void refresh() {
            List<Nv149LmLib.Song> all = Nv149LmLib.SONGS;
            if (tab == 4 && !Nv149LmLib.hasGenre(all)) tab = 0;
            buildTabs(Nv149LmLib.hasGenre(all));
            actions.removeAllViews();
            message(null);
            ArrayList<Item> items = new ArrayList<Item>();
            String q = q();
            if (tab == 5) { refreshServers(items, q); ad.set(items); return; }
            if (tab == 6) { Nv153Loc.lmRefresh(this, items, q); ad.set(items); return; }   // 1.23 r2 task 10b: phone videos, only here
            if (!Nv149LmLib.hasPerm(a)) { head.setText(t("lm149_title")); permCard(); ad.set(items); return; }
            if (!Nv149LmLib.loaded) { message(t("lm149_loading")); ad.set(items); return; }
            final List<Nv149LmLib.Song> songs;
            if (dupMode) {
                head.setText(t("lm149_dup_t"));
                message(t("lm149_dup_d"));
                songs = new ArrayList<Nv149LmLib.Song>();
                for (List<Nv149LmLib.Song> gr : Nv149LmLib.duplicates(all)) songs.addAll(gr);
            } else if (tab == 0 || groupKey != null) {
                List<Nv149LmLib.Song> base = all;
                if (groupKey != null) {
                    head.setText(groupKey);
                    List<Nv149LmLib.Song> g = Nv149LmLib.group(all, tab).get(groupKey);
                    base = g == null ? new ArrayList<Nv149LmLib.Song>() : g;
                } else head.setText(t("lm149_title"));
                songs = new ArrayList<Nv149LmLib.Song>();
                for (Nv149LmLib.Song s : base) if (q.length() == 0 || Nv149LmPure.match(q, s.title, s.artist, s.album, s.name)) songs.add(s);
            } else {
                head.setText(t("lm149_title"));
                for (Map.Entry<String, List<Nv149LmLib.Song>> e : Nv149LmLib.group(all, tab).entrySet()) {
                    if (q.length() > 0 && !Nv149LmPure.match(q, e.getKey())) continue;
                    Item it = new Item();
                    it.kind = K_GROUP; it.title = e.getKey(); it.songs = e.getValue();
                    it.sub = f("lm149_n", e.getValue().size());
                    if (tab == 1 && !e.getValue().isEmpty()) it.sub = e.getValue().get(0).artistLabel() + " · " + it.sub;
                    it.song = e.getValue().get(0);
                    items.add(it);
                }
                if (items.isEmpty()) message(t("lm149_empty"));
                ad.set(items);
                return;
            }
            for (Nv149LmLib.Song s : songs) {
                Item it = new Item();
                it.kind = K_SONG; it.song = s; it.title = s.title;
                it.sub = s.artistLabel() + (tab == 1 && groupKey != null ? "" : " · " + s.albumLabel()) + (s.durMs > 0 ? " · " + Nv120.dur(s.durMs / 1000) : "")
                        + (s.edited ? " · " + t("lm149_edited") : "");
                items.add(it);
            }
            if (!songs.isEmpty()) {
                action(t("lm149_play_all"), true, new View.OnClickListener() { public void onClick(View v) { Nv149LmLib.play(head.getText().toString(), songs, 0, false, 0); } });
                action(t("lm149_shuffle"), false, new View.OnClickListener() { public void onClick(View v) { Nv149LmLib.play(head.getText().toString(), songs, 0, true, 0); } });
                if (!selMode) action(t("sel252_title"), false, new View.OnClickListener() { public void onClick(View v) { selEnter(null); } });   // 252
            }
            if (!dupMode && tab == 0 && groupKey == null && q.length() == 0) {
                final int nd = Nv149LmLib.duplicates(all).size();
                if (nd > 0) action(f("lm149_dups", nd), false, new View.OnClickListener() { public void onClick(View v) { dupMode = true; refresh(); } });
            }
            if (songs.isEmpty() && !dupMode) message(t("lm149_empty"));
            ad.set(items);
        }

        void permCard() {
            message(t("lm149_perm_d"));
            action(t("lm149_perm_b"), true, new View.OnClickListener() { public void onClick(View v) { Perm.ask(a); } });
            action(t("lm149_perm_set"), false, new View.OnClickListener() { public void onClick(View v) {
                try { a.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName()))); } catch (Throwable ignored) {}
            }});
        }

        // ------------------------------------------------------------- servers tab
        void refreshServers(ArrayList<Item> items, String q) {
            if (srv == null) {
                head.setText(t("lm149_title"));
                action(t("lm149_add_srv"), true, new View.OnClickListener() { public void onClick(View v) { editServer(a, null, new Runnable() { public void run() { refresh(); } }); } });
                List<Nv149LmNet.Server> ss = Nv149LmStore.servers(a);
                if (ss.isEmpty()) message(t("lm149_no_srv"));
                for (Nv149LmNet.Server s : ss) {
                    Item it = new Item();
                    it.kind = K_SERVER; it.server = s; it.title = s.label();
                    it.sub = (s.type == Nv149LmPure.SMB ? "SMB · " + s.host + "/" + s.share : "WebDAV · " + s.url);
                    items.add(it);
                }
                return;
            }
            head.setText(path.size() <= 1 ? srv.label() : Nv149LmPure.fileName(path.get(path.size() - 1)));
            if (dirLoading) { message(t("lm149_loading")); return; }
            if (dirErr != null) { message(f("lm149_err", dirErr)); return; }
            if (dir == null) return;
            final List<Nv149LmLib.Song> songs = new ArrayList<Nv149LmLib.Song>();
            JSONObject ovr = Nv149LmStore.overrides(a), cache = Nv149LmLib.tagCache(a);
            java.util.Set<String> hidden252 = Nv252Sel.hidden(a);   // 252: lagu disembunyikan tidak tampil
            for (Nv149LmNet.Entry e : dir) {
                if (q.length() > 0 && !Nv149LmPure.match(q, e.name)) continue;
                Item it = new Item();
                it.entry = e;
                if (e.dir) { it.kind = K_DIR; it.title = e.name; items.add(it); continue; }
                if (!Nv149LmLib.playable(e.name)) continue;
                Nv149LmLib.Song s = srvSong(srv, e, cache, ovr);
                if (hidden252.contains(s.id)) continue;   // 252
                songs.add(s);
                it.kind = K_FILE; it.song = s; it.title = s.title;
                it.sub = (s.artist != null ? s.artistLabel() + " · " : "") + Nv149LmPure.ext(e.name).toUpperCase(java.util.Locale.ROOT) + (e.size > 0 ? " · " + Nv149LmPure.size(e.size) : "");
                items.add(it);
            }
            if (!songs.isEmpty()) {
                action(t("lm149_play_folder"), true, new View.OnClickListener() { public void onClick(View v) { Nv149LmLib.play(head.getText().toString(), songs, 0, false, 0); } });
                action(t("lm149_shuffle"), false, new View.OnClickListener() { public void onClick(View v) { Nv149LmLib.play(head.getText().toString(), songs, 0, true, 0); } });
                if (!selMode) action(t("sel252_title"), false, new View.OnClickListener() { public void onClick(View v) { selEnter(null); } });   // 252
            }
            if (items.isEmpty()) message(t("lm149_empty_dir"));
        }

        void loadDir() {
            final Nv149LmNet.Server s = srv;
            final String p = path.get(path.size() - 1);
            dirLoading = true; dirErr = null; dir = null;
            refresh();
            Nv149LmLib.NET.execute(new Runnable() { public void run() {
                List<Nv149LmNet.Entry> l = null; String err = null;
                try { l = Nv149LmNet.client(s).list(p); }
                catch (Throwable t) { err = errText(t); Nv149LmNet.drop(s.id); }
                final List<Nv149LmNet.Entry> fl = l; final String fe = err;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (srv != s || path.isEmpty() || !p.equals(path.get(path.size() - 1))) return;
                    dirLoading = false; dir = fl; dirErr = fe; refresh();
                    if (fl != null) readTags(s, p, fl);
                }});
            }});
        }

        /** Tags of the audio files in the open folder, one by one on the NET thread; rows update as they arrive. */
        void readTags(final Nv149LmNet.Server s, final String p, final List<Nv149LmNet.Entry> l) {
            Nv149LmLib.NET.execute(new Runnable() { public void run() {
                int n = 0;
                for (Nv149LmNet.Entry e : l) {
                    if (e.dir || !Nv149LmLib.playable(e.name)) continue;
                    if (srv != s || path.isEmpty() || !p.equals(path.get(path.size() - 1))) break;   // user left the folder
                    String id = Nv149LmPure.idSrv(s.id, e.path);
                    if (Nv149LmLib.tagCache(a).has(id + "|" + e.size)) continue;
                    try { Nv149LmLib.netTags(a, id, e.size, Nv149LmNet.client(s), e.path); } catch (Throwable ignored) {}
                    if (++n % 4 == 0) NvUtil.MAIN.post(new Runnable() { public void run() { refresh(); } });
                }
                if (n > 0) {
                    Nv149LmLib.saveTagCache(a, Nv149LmLib.tagCache(a));
                    NvUtil.MAIN.post(new Runnable() { public void run() { refresh(); } });
                }
            }});
        }

        // ------------------------------------------------------------- clicks
        void click(Item it, int pos) {
            if (selMode) { if (selectable(it)) selToggle(it.song); return; }   // 252: ketuk = pilih/batal
            if (it.kind == K_GROUP) { groupKey = it.title; search.setText(""); refresh(); list.setSelection(0); return; }
            if (it.kind == K_SERVER) { srv = Nv149LmStore.server(a, it.server.id); if (srv == null) return; path.clear(); path.add(srv.root()); search.setText(""); loadDir(); return; }
            if (it.kind == K_DIR) { path.add(it.entry.path); search.setText(""); loadDir(); return; }
            if (it.kind == K_VIDEO) { Nv153Loc.lmMore(a, it.vid); return; }   // 1.23 r2 task 10b
            if (it.kind == K_SONG || it.kind == K_FILE) {
                List<Nv149LmLib.Song> l = new ArrayList<Nv149LmLib.Song>();
                int start = 0;
                for (Item x : ad.items) if (x.song != null && (x.kind == K_SONG || x.kind == K_FILE)) { if (x == it) start = l.size(); l.add(x.song); }
                Nv149LmLib.play(head.getText().toString(), l, start, false, 0);
            }
        }

        void more(final Item it) {
            if (selMode && selectable(it)) { selToggle(it.song); return; }   // 252
            if (it.kind == K_VIDEO) { Nv153Loc.lmMore(a, it.vid); return; }   // 1.23 r2 task 10b: Konversi ke MP3 / Buka dengan aplikasi lain
            LinearLayout c = Nv120Pl.col(a);
            c.setPadding(0, dp(a, 14), 0, dp(a, 14));
            final Dialog[] d = new Dialog[1];
            TextView h = Nv120.one(a, it.title, 17f, th.fg, true);
            h.setPadding(dp(a, 20), 0, dp(a, 20), dp(a, 8));
            c.addView(h);
            if (it.kind == K_SERVER) {
                c.addView(Nv120Pl.row(a, th, "edit", t("lm149_edit_srv"), null, new View.OnClickListener() { public void onClick(View v) {
                    Nv120Pl.dismiss(d[0]); editServer(a, it.server, new Runnable() { public void run() { refresh(); } });
                }}));
                c.addView(Nv120Pl.row(a, th, "trash", t("lm149_rm_srv"), null, new View.OnClickListener() { public void onClick(View v) {
                    Nv120Pl.dismiss(d[0]);
                    Nv120Pl.confirm(a, f("lm149_rm_q", it.server.label()), t("lm149_rm_srv"), new Runnable() { public void run() { Nv149LmStore.remove(a, it.server.id); Nv149LmDs.flush(); refresh(); } });
                }}));
            } else {
                final List<Nv149LmLib.Song> l = new ArrayList<Nv149LmLib.Song>();
                if (it.song != null && it.kind != K_GROUP) l.add(it.song); else if (it.songs != null) l.addAll(it.songs);
                c.addView(Nv120Pl.row(a, th, "next", t("lm149_next"), null, new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); Nv149LmLib.play("", l, 0, false, 1); } }));
                c.addView(Nv120Pl.row(a, th, "queue", t("lm149_queue"), null, new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); Nv149LmLib.play("", l, 0, false, 2); } }));
                if (it.kind == K_SONG || it.kind == K_FILE)
                    c.addView(Nv120Pl.row(a, th, "edit", t("lm149_edit"), t("lm149_edit_d"), new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); editTags(it.song); } }, true));
            }
            d[0] = Nv120Pl.sheet(a, th, c);
            d[0].show();
        }

        // ------------------------------------------------------------- 252: pilih banyak
        boolean selectable(Item it) {
            return it != null && it.song != null && (it.kind == K_SONG || it.kind == K_FILE);
        }
        void selEnter(Nv149LmLib.Song first) {
            selMode = true;
            if (first != null && first.id != null) selSongs.put(first.id, first);
            refresh();   // pil Pilih banyak hilang, centang tampil
        }
        void selExit() {
            selMode = false; selSongs.clear();
            refresh();
        }
        void selToggle(Nv149LmLib.Song s) {
            if (s == null || s.id == null) return;
            if (selSongs.containsKey(s.id)) selSongs.remove(s.id); else selSongs.put(s.id, s);
            ad.notifyDataSetChanged(); selSync();
        }
        java.util.List<Nv149LmLib.Song> selVisible() {
            java.util.List<Nv149LmLib.Song> out = new ArrayList<Nv149LmLib.Song>();
            for (Item it : ad.items) if (selectable(it)) out.add(it.song);
            return out;
        }
        void selAllToggle() {
            java.util.List<Nv149LmLib.Song> vis = selVisible();
            boolean all = !vis.isEmpty();
            for (Nv149LmLib.Song s : vis) if (!selSongs.containsKey(s.id)) { all = false; break; }
            if (all) { for (Nv149LmLib.Song s : vis) selSongs.remove(s.id); }
            else for (Nv149LmLib.Song s : vis) selSongs.put(s.id, s);
            ad.notifyDataSetChanged(); selSync();
        }
        void selSync() {
            if (selBar == null) return;
            java.util.List<Nv149LmLib.Song> vis = selVisible();
            boolean all = !vis.isEmpty();
            for (Nv149LmLib.Song s : vis) if (!selSongs.containsKey(s.id)) { all = false; break; }
            selBar.update(selSongs.size(), all);
            selBar.show(selMode);
            list.setPadding(0, 0, 0, selMode ? dp(a, 84) : 0);
            list.setClipToPadding(false);
        }
        void selMds(final Nv120List.Cb<java.util.List<com.metrolist.music.models.MediaMetadata>> cb) {
            final java.util.List<Nv149LmLib.Song> songs = new ArrayList<Nv149LmLib.Song>(selSongs.values());
            Nv149LmLib.IO.execute(new Runnable() { public void run() {
                final java.util.List<com.metrolist.music.models.MediaMetadata> mds =
                        new ArrayList<com.metrolist.music.models.MediaMetadata>();
                int i = 0;
                for (Nv149LmLib.Song s : songs) {
                    if (i++ < 300) try { Nv149LmLib.cover(a, s); } catch (Throwable ignored) {}
                    mds.add(Nv149LmLib.md(s));
                }
                NvUtil.MAIN.post(new Runnable() { public void run() { cb.on(mds); } });
            }});
        }
        void selPlaylist() {
            if (selSongs.isEmpty()) return;
            selMds(new Nv120List.Cb<java.util.List<com.metrolist.music.models.MediaMetadata>>() {
                public void on(java.util.List<com.metrolist.music.models.MediaMetadata> mds) {
                    // dari Musik lokal hanya Tambah (pindah = hapus file, tidak ditawarkan di sini)
                    Nv252Sel.pickAndAdd(a, mds, null, true, false, null,
                            new Nv120List.Cb<Boolean>() { public void on(Boolean move) { selExit(); } });
                }});
        }
        void selCreate() {
            if (selSongs.isEmpty()) return;
            selMds(new Nv120List.Cb<java.util.List<com.metrolist.music.models.MediaMetadata>>() {
                public void on(java.util.List<com.metrolist.music.models.MediaMetadata> mds) {
                    Nv252Sel.createAndAdd(a, mds, new Runnable() { public void run() { selExit(); } });
                }});
        }
        /** Hapus pilihan Musik lokal: konfirmasi jujur, dua jalan yang beda jelas. */
        void selDelete() {
            if (selSongs.isEmpty()) return;
            final java.util.List<Nv149LmLib.Song> songs = new ArrayList<Nv149LmLib.Song>(selSongs.values());
            int server = 0, device = 0;
            for (Nv149LmLib.Song s : songs) if (s.srv != null || s.id.startsWith("nvl:s:")) server++; else device++;
            LinearLayout c = Nv120Pl.col(a);
            c.setPadding(dp(a, 22), dp(a, 20), dp(a, 22), dp(a, 16));
            c.addView(Nv120.tv(a, f("sel252_del_local_t", songs.size()), 19f, th.fg, true));
            if (device > 0) {
                TextView bd = Nv120.tv(a, f("sel252_del_local_b", device), 15f, th.fg, false);
                bd.setPadding(0, dp(a, 10), 0, 0);
                c.addView(bd);
                TextView nt = Nv120.tv(a, t("sel252_consent"), 13.5f, th.fg2, false);
                nt.setPadding(0, dp(a, 8), 0, 0);
                c.addView(nt);
            }
            if (server > 0) {
                TextView nt = Nv120.tv(a, f("sel252_del_local_srv", server), 13.5f, th.fg2, false);
                nt.setPadding(0, dp(a, 8), 0, 0);
                c.addView(nt);
            }
            final Dialog[] d = new Dialog[1];
            LinearLayout hide = (LinearLayout) Nv120Pl.row(a, th, "filter", t("sel252_hide"), t("sel252_hide_sub"),
                    new View.OnClickListener() { public void onClick(View v) {
                        Nv120Pl.dismiss(d[0]);
                        int n = Nv252Sel.hideLocal(a, songs);
                        NvUtil.toast(f("sel252_hidden_done", n));
                        selExit();
                        Nv149LmLib.reload(a);
                    }}, true);
            hide.setPadding(dp(a, 2), dp(a, 12), dp(a, 2), dp(a, 12));
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-1, -2); hl.topMargin = dp(a, 10);
            c.addView(hide, hl);
            LinearLayout btns = new LinearLayout(a);
            btns.setGravity(Gravity.END);
            TextView no = Nv120Pl.pill(a, th, t("pm119_cancel"), false);
            btns.addView(no);
            no.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); } });
            if (device > 0) {
                TextView go = Nv252Sel.barBtn(a, th, t("sel252_del_file"), false, true, null);
                go.setTextSize(15f);
                go.setPadding(dp(a, 20), dp(a, 11), dp(a, 20), dp(a, 11));
                LinearLayout.LayoutParams yl = new LinearLayout.LayoutParams(-2, -2); yl.leftMargin = dp(a, 10);
                btns.addView(go, yl);
                go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    Nv120Pl.dismiss(d[0]);
                    Nv252Sel.deleteLocalFiles(a, songs, new Nv120List.Cb<Nv252Sel.DelResult>() {
                        public void on(Nv252Sel.DelResult r) {
                            int notDel = r.failed + r.server;
                            if (r.deleted > 0 && notDel == 0) NvUtil.toast(f("sel252_file_done", r.deleted));
                            else if (r.deleted > 0) NvUtil.toast(f("sel252_file_part", r.deleted, notDel));
                            else NvUtil.toast(t("sel252_fail"));
                            if (r.cancelled && r.deleted == 0) { selSync(); return; }   // pilihan tetap, bisa sembunyikan saja
                            selExit();
                            Nv149LmLib.reload(a);
                            Nv120Pl.refreshLib(a);   // hitungan playlist/Disukai ikut berubah
                        }});
                }});
            }
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(a, 14);
            c.addView(btns, bl);
            d[0] = Nv120Pl.sheet(a, th, c);
            d[0].show();
        }

        void editTags(final Nv149LmLib.Song s) {
            LinearLayout c = Nv120Pl.col(a);
            c.setPadding(dp(a, 22), dp(a, 20), dp(a, 22), dp(a, 14));
            c.addView(Nv120.tv(a, t("lm149_edit"), 19f, th.fg, true));
            c.addView(Nv120.tv(a, t("lm149_edit_d"), 13f, th.fg2, false));
            final EditText ti = field(c, t("lm149_f_title"), s.title, false);
            final EditText ar = field(c, t("lm149_f_artist"), s.artist == null || "<unknown>".equals(s.artist) ? "" : s.artist, false);
            final EditText al = field(c, t("lm149_f_album"), s.album == null || "<unknown>".equals(s.album) ? "" : s.album, false);
            final Dialog[] d = new Dialog[1];
            LinearLayout b = new LinearLayout(a);
            b.setGravity(Gravity.END);
            if (s.edited) {
                TextView r = Nv120Pl.pill(a, th, t("lm149_reset"), false);
                b.addView(r);
                r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    Nv120Pl.dismiss(d[0]); Nv149LmStore.setOverride(a, s.id, null, null, null); Nv149LmLib.reload(a); refresh();
                }});
            }
            TextView ok = Nv120Pl.pill(a, th, t("lm149_save"), true);
            LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-2, -2); ol.leftMargin = dp(a, 10);
            b.addView(ok, ol);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(a, 16);
            c.addView(b, bl);
            ok.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                String nt = ti.getText().toString().trim();
                if (nt.length() == 0) return;
                Nv120Pl.dismiss(d[0]);
                Nv149LmStore.setOverride(a, s.id, nt, ar.getText().toString().trim(), al.getText().toString().trim());
                s.title = nt; s.artist = ar.getText().toString().trim(); s.album = al.getText().toString().trim(); s.edited = true;
                final String sid = s.id, st = s.title;
                Nv149LmLib.IO.execute(new Runnable() { public void run() {   // keep the player's DB row in step (if the song was played)
                    try { Nv120.w1("UPDATE song SET title = ? WHERE id = ?", st, sid); } catch (Throwable ignored) {}
                }});
                Nv149LmLib.reload(a); refresh();
            }});
            d[0] = Nv120Pl.sheet(a, th, c);
            if (d[0].getWindow() != null) d[0].getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            d[0].show();
        }

        EditText field(LinearLayout c, String hint, String v, boolean pw) { return Nv149Lm.field(a, th, c, hint, v, pw); }

        // ------------------------------------------------------------- adapter
        final class Adapter extends BaseAdapter {
            List<Item> items = new ArrayList<Item>();
            void set(List<Item> l) { items = l; notifyDataSetChanged(); selSync(); }   // 252
            public int getCount() { return items.size(); }
            public Object getItem(int i) { return items.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View cv, ViewGroup parent) {
                final Item it = items.get(i);
                Holder h = cv != null && cv.getTag() instanceof Holder ? (Holder) cv.getTag() : new Holder();
                if (h.row == null) h.make();
                h.title.setText(it.title == null ? "" : it.title);
                h.sub.setText(it.sub == null ? "" : it.sub);
                h.sub.setVisibility(it.sub == null ? View.GONE : View.VISIBLE);
                // 252: centang + sorotan baris terpilih
                boolean picking = selMode && selectable(it);
                h.ck.setVisibility(picking ? View.VISIBLE : View.GONE);
                if (picking) {
                    boolean on = selSongs.containsKey(it.song.id);
                    h.ck.removeAllViews();
                    h.ck.addView(Nv252Sel.check(a, th, on), new FrameLayout.LayoutParams(-1, -1));
                    h.row.setBackground(on ? Nv120.box(Nv120.alpha(th.acc, 0x2E), dp(a, 14), 0, 0) : null);
                } else h.row.setBackground(null);
                h.more.setVisibility(it.kind == K_DIR ? View.GONE : View.VISIBLE);
                h.more.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { more(it); } });
                h.bind(it);
                return h.row;
            }
        }

        final class Holder {
            LinearLayout row; FrameLayout art; ImageView img; Nv120.Ico ico; TextView title, sub; View more; Object bound;
            FrameLayout ck;   // 252
            void make() {
                int s = dp(a, 52);
                row = new LinearLayout(a);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(a, 16), dp(a, 7), dp(a, 4), dp(a, 7));
                art = new FrameLayout(a);
                art.setBackground(Nv120.box(th.card2, dp(a, 10), 0, 0));
                art.setClipToOutline(true);
                ico = new Nv120.Ico(a, "note", th.accFg);
                art.addView(ico, new FrameLayout.LayoutParams(s * 2 / 5, s * 2 / 5, Gravity.CENTER));
                img = new ImageView(a);
                img.setScaleType(ImageView.ScaleType.CENTER_CROP);
                art.addView(img, new FrameLayout.LayoutParams(-1, -1));
                ck = new FrameLayout(a);   // 252: tempat centang, sembunyi di luar mode pilih
                ck.setVisibility(View.GONE);
                LinearLayout.LayoutParams ckl = new LinearLayout.LayoutParams(dp(a, 26), dp(a, 26));
                ckl.rightMargin = dp(a, 12);
                row.addView(ck, ckl);
                row.addView(art, new LinearLayout.LayoutParams(s, s));
                LinearLayout tx = Nv120Pl.col(a);
                title = Nv120.one(a, "", 16f, th.fg, false);
                sub = Nv120.one(a, "", 13f, th.fg2, false);
                tx.addView(title); tx.addView(sub);
                LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 14);
                row.addView(tx, tl);
                more = iconBtn("more", null);
                row.addView(more);
                row.setTag(this);
            }
            void bind(Item it) {
                img.setImageDrawable(null);
                String icon = it.kind == K_DIR ? "library" : it.kind == K_SERVER ? "download" : it.kind == K_GROUP && tab == 2 ? "artist" : it.kind == K_VIDEO ? "play" : "note";
                ico.set(icon, th.accFg);
                if (it.kind == K_VIDEO) {   // 1.23 r2 task 10b: video thumbnail
                    final Nv153Loc.Vid v = it.vid;
                    bound = v;
                    if (v.thumb != null) { if (v.thumb.length() > 0) try { NvUtil.image(img, v.thumb, dp(a, 52)); } catch (Throwable ignored) {} return; }
                    COV.execute(new Runnable() { public void run() {
                        final String u = Nv153Loc.thumb(a, v);
                        if (u != null) NvUtil.MAIN.post(new Runnable() { public void run() {
                            if (bound == v) try { NvUtil.image(img, u, dp(a, 52)); } catch (Throwable ignored) {}
                        }});
                    }});
                    return;
                }
                final Nv149LmLib.Song s = it.kind == K_DIR || it.kind == K_SERVER ? null : it.song;
                bound = s;
                if (s == null) return;
                if (s.cover != null) { if (s.cover.length() > 0) try { NvUtil.image(img, s.cover, dp(a, 52)); } catch (Throwable ignored) {} return; }
                if (s.srv != null || s.msId < 0) return;   // server / SAF covers come with the tags
                COV.execute(new Runnable() { public void run() {
                    final String u = Nv149LmLib.cover(a, s);
                    if (u != null) NvUtil.MAIN.post(new Runnable() { public void run() {
                        if (bound == s) try { NvUtil.image(img, u, dp(a, 52)); } catch (Throwable ignored) {}
                    }});
                }});
            }
        }
    }

    static Nv149LmLib.Song srvSong(Nv149LmNet.Server srv, Nv149LmNet.Entry e, JSONObject cache, JSONObject ovr) {
        Nv149LmLib.Song s = new Nv149LmLib.Song();
        s.id = Nv149LmPure.idSrv(srv.id, e.path);
        s.name = e.name; s.size = e.size; s.srv = srv.id;
        s.folder = srv.label() + Nv149LmPure.parentPath(e.path);
        JSONObject t = cache.optJSONObject(s.id + "|" + e.size);
        if (t != null) Nv149LmLib.fromTags(s, t); else s.title = Nv149LmPure.titleFromFile(e.name);
        if (s.cover == null) s.cover = "";   // no MediaStore art for server files
        Nv149LmLib.apply(ovr, s);
        return s;
    }

    static String errText(Throwable t) {
        if (t instanceof Nv149LmHttp.HttpException) return t.getMessage();
        if (t instanceof java.net.UnknownHostException) return "host?";
        if (t instanceof java.net.SocketTimeoutException) return "timeout";
        if (t instanceof java.net.ConnectException) return "refused";
        if (t instanceof javax.net.ssl.SSLException) return "TLS: " + (t.getMessage() == null ? "" : Nv149LmLib.ellip(t.getMessage(), 60));
        String m = t.getMessage();
        if (m != null && m.contains("STATUS_LOGON_FAILURE")) return "login failed";
        if (m != null && m.contains("STATUS_BAD_NETWORK_NAME")) return "share not found";
        if (m != null && m.contains("STATUS_ACCESS_DENIED")) return "access denied";
        return Nv149LmLib.ellip(m == null ? t.getClass().getSimpleName() : m, 80);
    }

    static EditText field(Activity a, Nv120.Th th, LinearLayout c, String hint, String v, boolean pw) {
        EditText et = new EditText(a);
        et.setSingleLine(true);
        et.setHint(hint);
        et.setText(v == null ? "" : v);
        et.setTextColor(th.fg); et.setHintTextColor(th.fg2); et.setTextSize(15f);
        if (pw) et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        else et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        et.setBackground(Nv120.box(th.card2, dp(a, 14), th.line, dp(a, 1)));
        et.setPadding(dp(a, 14), dp(a, 11), dp(a, 14), dp(a, 11));
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-1, -2); el.topMargin = dp(a, 10);
        c.addView(et, el);
        return et;
    }

    // =================================================================== add / edit server
    static void editServer(final Activity a, final Nv149LmNet.Server old, final Runnable done) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(dp(a, 22), dp(a, 20), dp(a, 22), dp(a, 14));
        c.addView(Nv120.tv(a, t(old == null ? "lm149_add_srv" : "lm149_edit_srv"), 19f, th.fg, true));
        final int[] type = {old == null ? Nv149LmPure.WEBDAV : old.type};
        LinearLayout seg = new LinearLayout(a);
        final TextView dav = Nv120Pl.pill(a, th, "WebDAV", type[0] == Nv149LmPure.WEBDAV), smb = Nv120Pl.pill(a, th, "SMB", type[0] == Nv149LmPure.SMB);
        seg.addView(dav);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2); sl.leftMargin = dp(a, 10);
        seg.addView(smb, sl);
        LinearLayout.LayoutParams segl = new LinearLayout.LayoutParams(-2, -2); segl.topMargin = dp(a, 12);
        c.addView(seg, segl);
        final EditText name = field(a, th, c, t("lm149_name"), old == null ? "" : old.name, false);
        String addr0 = old == null ? "" : old.type == Nv149LmPure.SMB ? old.host + (old.port > 0 ? ":" + old.port : "") + "/" + old.share + (old.sub == null || old.sub.length() == 0 ? "" : "/" + old.sub) : old.url;
        final EditText addr = field(a, th, c, t(type[0] == Nv149LmPure.SMB ? "lm149_smb_addr" : "lm149_dav_addr"), addr0, false);
        addr.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        String user0 = old == null ? "" : (old.domain != null && old.domain.length() > 0 ? old.domain + "\\" : "") + old.user;
        final EditText user = field(a, th, c, t("lm149_user"), user0, false);
        final boolean hadPw = old != null && Nv149LmStore.hasPass(a, old.id);
        final EditText pass = field(a, th, c, t(hadPw ? "lm149_pass_keep" : "lm149_pass"), "", true);
        final CheckBox trust = new CheckBox(a);
        trust.setText(t("lm149_trust")); trust.setTextColor(th.fg); trust.setChecked(old != null && old.trust);
        trust.setVisibility(type[0] == Nv149LmPure.WEBDAV ? View.VISIBLE : View.GONE);
        c.addView(trust);
        TextView note = Nv120.tv(a, t("lm149_pw_note"), 12f, th.fg2, false);
        note.setPadding(0, dp(a, 6), 0, 0);
        c.addView(note);
        final TextView status = Nv120.tv(a, "", 13f, th.acc, false);
        status.setPadding(0, dp(a, 8), 0, 0);
        status.setVisibility(View.GONE);
        c.addView(status);
        View.OnClickListener seg1 = new View.OnClickListener() { public void onClick(View v) {
            type[0] = v == smb ? Nv149LmPure.SMB : Nv149LmPure.WEBDAV;
            boolean s = type[0] == Nv149LmPure.SMB;
            dav.setBackground(!s ? Nv120.box(th.acc, dp(a, 24), 0, 0) : Nv120.box(th.card2, dp(a, 24), th.line, dp(a, 1)));
            dav.setTextColor(!s ? th.onAcc : th.fg);
            smb.setBackground(s ? Nv120.box(th.acc, dp(a, 24), 0, 0) : Nv120.box(th.card2, dp(a, 24), th.line, dp(a, 1)));
            smb.setTextColor(s ? th.onAcc : th.fg);
            addr.setHint(t(s ? "lm149_smb_addr" : "lm149_dav_addr"));
            trust.setVisibility(s ? View.GONE : View.VISIBLE);
        }};
        dav.setOnClickListener(seg1); smb.setOnClickListener(seg1);
        LinearLayout b = new LinearLayout(a);
        b.setGravity(Gravity.END);
        final Dialog[] d = new Dialog[1];
        final TextView anyway = Nv120Pl.pill(a, th, t("lm149_save_anyway"), false);
        anyway.setVisibility(View.GONE);
        final TextView ok = Nv120Pl.pill(a, th, t("lm149_test"), true);
        b.addView(anyway);
        LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-2, -2); ol.leftMargin = dp(a, 10);
        b.addView(ok, ol);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(a, 14);
        c.addView(b, bl);
        final Nv149LmNet.Server[] built = new Nv149LmNet.Server[1];
        final String[] pw = new String[1];
        final boolean[] repin = new boolean[1];   // 285: simpan paksa sesudah tes gagal = konfirmasi ulang sertifikat
        final Runnable commit = new Runnable() { public void run() {
            Nv120Pl.dismiss(d[0]);
            if (repin[0] && built[0] != null && built[0].trust) Nv285Pin.forgetWebDav(built[0].url);
            Nv149LmStore.save(a, built[0], pw[0]);
            Nv149LmDs.flush();
            if (done != null) done.run();
        }};
        anyway.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (built[0] != null) { repin[0] = true; commit.run(); } } });
        ok.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            final Nv149LmNet.Server s = new Nv149LmNet.Server();
            s.id = old != null ? old.id : Long.toString(System.currentTimeMillis(), 36);
            s.type = type[0];
            s.name = name.getText().toString().trim();
            String u = user.getText().toString().trim();
            int bs = u.indexOf('\\');
            if (bs > 0) { s.domain = u.substring(0, bs); u = u.substring(bs + 1); } else s.domain = "";
            s.user = u;
            String ad = addr.getText().toString().trim();
            if (s.type == Nv149LmPure.SMB) {
                String[] p = Nv149LmPure.smbSplit(ad);
                if (p == null) { status.setText(t("lm149_bad_addr")); status.setVisibility(View.VISIBLE); return; }
                String host = p[0];
                int colon = host.lastIndexOf(':');
                if (colon > 0 && host.indexOf(':') == colon) { try { s.port = Integer.parseInt(host.substring(colon + 1)); host = host.substring(0, colon); } catch (NumberFormatException ignored) {} }
                s.host = host; s.share = p[1]; s.sub = p[2];
            } else {
                s.url = Nv149LmPure.davBase(ad);
                if (s.url == null) { status.setText(t("lm149_bad_addr")); status.setVisibility(View.VISIBLE); return; }
                s.trust = trust.isChecked();
            }
            String p = pass.getText().toString();
            pw[0] = p.length() == 0 && hadPw ? null : p;          // null = keep the stored password
            s.pass = pw[0] != null ? pw[0] : Nv149LmStore.pass(a, s.id);
            built[0] = s;
            status.setText(t("lm149_testing")); status.setVisibility(View.VISIBLE);
            ok.setEnabled(false);
            Nv149LmLib.NET.execute(new Runnable() { public void run() {
                String err = null;
                Nv149LmNet.Client cl = null;
                try { cl = s.type == Nv149LmPure.SMB ? new Nv149LmNet.Smb(s) : new Nv149LmNet.Dav(s); cl.list(s.root()); }
                catch (Throwable t) { err = errText(t); }
                finally { if (cl != null) try { cl.close(); } catch (Throwable ignored) {} }
                final String fe = err;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    ok.setEnabled(true);
                    if (fe == null) { commit.run(); return; }
                    status.setText(f("lm149_err", fe));
                    anyway.setVisibility(View.VISIBLE);
                }});
            }});
        }});
        d[0] = Nv120Pl.sheet(a, th, c);
        if (d[0].getWindow() != null) d[0].getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        d[0].show();
    }

    // =================================================================== Pengaturan › Penyimpanan row (coordinator adds the call in Nv109)
    private static Material3SettingsItem row;
    private static androidx.compose.runtime.ParcelableSnapshotMutableState tick;

    static androidx.compose.runtime.ParcelableSnapshotMutableState tick() {
        if (tick == null) tick = new androidx.compose.runtime.ParcelableSnapshotMutableState(Integer.valueOf(0), androidx.compose.runtime.NeverEqualPolicy.INSTANCE);
        return tick;
    }

    static void bump() {
        try { Object v = tick().getValue(); tick().setValue(Integer.valueOf((v instanceof Integer ? (Integer) v : 0) + 1)); } catch (Throwable ignored) {}
    }

    /** Appends ONE "Musik lokal" row to the Penyimpanan group (the group holding "Hapus semua unduhan"). */
    public static void addStorage(List<Object> out) {
        Object clear = Nv109.field(Nv109.SS, Nv132Set.CLEAR_ALL);
        if (clear == null) return;
        Painter icon = null;
        boolean group = false;
        for (Object o : out) {
            if (!(o instanceof Material3SettingsItem)) continue;
            if (o == row && row != null) return;   // already there
            if (((Material3SettingsItem) o).title == clear) { group = true; icon = ((Material3SettingsItem) o).icon; }
        }
        if (!group) return;
        if (row == null) {
            row = new Material3SettingsItem(icon, Nv109.label("lm149_title"), new Function2() {
                public Object invoke(Object c, Object k) {
                    try { tick().getValue(); } catch (Throwable ignored) {}
                    Context x = NvCtx.ctx();
                    String sub = t("lm149_row_d");
                    try {
                        if (x != null && Nv149LmLib.loaded) sub = f("lm149_row_sub", Nv149LmLib.SONGS.size(), Nv149LmStore.servers(x).size());
                    } catch (Throwable ignored) {}
                    com.novarion.app.nvc.NvC.text(sub, (Composer) c);
                    return Unit.INSTANCE;
                }
            }, (ComposableLambdaImpl) null, false, false, true, new Function0() {
                public Object invoke() {
                    try { settings(NvCtx.activity()); } catch (Throwable t) { Log.w(TAG, "settings", t); }
                    return Unit.INSTANCE;
                }
            }, 0);
        }
        out.add(row);
        try { Context x = NvCtx.ctx(); if (x != null && !Nv149LmLib.loaded) Nv149LmLib.reload(x); } catch (Throwable ignored) {}
    }

    /** Settings sheet: folders to scan, Pindai ulang, network servers. */
    static void settings(final Activity a) {
        if (a == null) return;
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(0, dp(a, 16), 0, dp(a, 14));
        TextView h = Nv120.tv(a, t("lm149_title"), 19f, th.fg, true);
        h.setPadding(dp(a, 20), 0, dp(a, 20), dp(a, 8));
        c.addView(h);
        final Dialog[] d = new Dialog[1];
        List<String> sel = Nv149LmStore.list(a, "folders");
        c.addView(Nv120Pl.row(a, th, "library", t("lm149_scan_folders"), sel.isEmpty() ? t("lm149_all_folders") : f("lm149_n_folders", sel.size()), new View.OnClickListener() {
            public void onClick(View v) { Nv120Pl.dismiss(d[0]); folders(a); }
        }));
        c.addView(Nv120Pl.row(a, th, "refresh", t("lm149_rescan"), t("lm149_rescan_d"), new View.OnClickListener() {
            public void onClick(View v) { Nv120Pl.dismiss(d[0]); NvUtil.toast(t("lm149_loading")); Nv149LmLib.rescan(a); NvUtil.MAIN.postDelayed(new Runnable() { public void run() { bump(); } }, 4000); }
        }, true));
        c.addView(Nv120Pl.row(a, th, "download", t("lm149_net"), t("lm149_net_d"), new View.OnClickListener() {
            public void onClick(View v) { Nv120Pl.dismiss(d[0]); servers(a); }
        }));
        // 252: tampilkan lagi lagu yang disembunyikan dari daftar (jalan pulang, tidak terjebak)
        final int hiddenN = Nv252Sel.hiddenCount(a);
        if (hiddenN > 0)
            c.addView(Nv120Pl.row(a, th, "filter", t("sel252_unhide"), f("sel252_unhide_sub", hiddenN), new View.OnClickListener() {
                public void onClick(View v) {
                    Nv120Pl.dismiss(d[0]);
                    Nv252Sel.confirm(a, t("sel252_unhide"), f("sel252_unhide_q", hiddenN), null, t("sel252_show"), false,
                            new Runnable() { public void run() {
                                Nv252Sel.clearHidden(a);
                                Nv149LmLib.reload(a);
                                bump();
                            }});
                }
            }, true));
        if (!Nv149LmLib.hasPerm(a))
            c.addView(Nv120Pl.row(a, th, "info", t("lm149_perm_t"), t("lm149_perm_d"), new View.OnClickListener() {
                public void onClick(View v) { Nv120Pl.dismiss(d[0]); Perm.ask(a); }
            }, true));
        d[0] = Nv120Pl.sheet(a, th, c);
        d[0].show();
    }

    static void servers(final Activity a) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(0, dp(a, 16), 0, dp(a, 14));
        TextView h = Nv120.tv(a, t("lm149_net"), 19f, th.fg, true);
        h.setPadding(dp(a, 20), 0, dp(a, 20), dp(a, 8));
        c.addView(h);
        final Dialog[] d = new Dialog[1];
        final Runnable again = new Runnable() { public void run() { bump(); servers(a); } };
        List<Nv149LmNet.Server> ss = Nv149LmStore.servers(a);
        if (ss.isEmpty()) {
            TextView e = Nv120.tv(a, t("lm149_no_srv"), 14f, th.fg2, false);
            e.setPadding(dp(a, 20), dp(a, 4), dp(a, 20), dp(a, 8));
            c.addView(e);
        }
        for (final Nv149LmNet.Server s : ss) {
            c.addView(Nv120Pl.row(a, th, "edit", s.label(), s.type == Nv149LmPure.SMB ? "SMB" : "WebDAV", new View.OnClickListener() {
                public void onClick(View v) { Nv120Pl.dismiss(d[0]); editServer(a, s, again); }
            }));
            c.addView(Nv120Pl.row(a, th, "trash", t("lm149_rm_srv"), null, new View.OnClickListener() {
                public void onClick(View v) {
                    Nv120Pl.dismiss(d[0]);
                    Nv120Pl.confirm(a, f("lm149_rm_q", s.label()), t("lm149_rm_srv"), new Runnable() { public void run() { Nv149LmStore.remove(a, s.id); Nv149LmDs.flush(); again.run(); } });
                }
            }));
        }
        c.addView(Nv120Pl.row(a, th, "plus", t("lm149_add_srv"), null, new View.OnClickListener() {
            public void onClick(View v) { Nv120Pl.dismiss(d[0]); editServer(a, null, again); }
        }));
        d[0] = Nv120Pl.sheet(a, th, c);
        d[0].show();
    }

    static void folders(final Activity a) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(0, dp(a, 16), 0, dp(a, 14));
        TextView h = Nv120.tv(a, t("lm149_scan_folders"), 19f, th.fg, true);
        h.setPadding(dp(a, 20), 0, dp(a, 20), dp(a, 2));
        c.addView(h);
        TextView sd = Nv120.tv(a, t("lm149_folders_d"), 13f, th.fg2, false);
        sd.setPadding(dp(a, 20), 0, dp(a, 20), dp(a, 8));
        c.addView(sd);
        final Set<String> sel = new HashSet<String>(Nv149LmStore.list(a, "folders"));
        final Dialog[] d = new Dialog[1];
        List<String> all = new ArrayList<String>();
        for (String fo : Nv149LmLib.ALL_FOLDERS) if (!fo.startsWith("SAF:")) all.add(fo);
        for (String s : sel) if (!all.contains(s)) all.add(s);
        if (!Nv149LmLib.hasPerm(a)) {
            c.addView(Nv120Pl.row(a, th, "info", t("lm149_perm_t"), t("lm149_perm_d"), new View.OnClickListener() {
                public void onClick(View v) { Nv120Pl.dismiss(d[0]); Perm.ask(a); }
            }, true));
        }
        for (final String fo : all) {
            final CheckBox cb = new CheckBox(a);
            cb.setText(fo); cb.setTextColor(th.fg); cb.setTextSize(15f);
            cb.setChecked(sel.contains(fo));
            cb.setPadding(dp(a, 8), dp(a, 8), dp(a, 8), dp(a, 8));
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2); cl.setMargins(dp(a, 16), 0, dp(a, 16), 0);
            c.addView(cb, cl);
            cb.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
                    if (on) sel.add(fo); else sel.remove(fo);
                    Nv149LmStore.putList(a, "folders", new ArrayList<String>(sel));
                    Nv149LmLib.dirty = true;
                }
            });
        }
        for (final String tree : Nv149LmStore.list(a, "trees")) {
            String label = Uri.decode(tree);
            int k = label.lastIndexOf(':');
            if (k >= 0 && k + 1 < label.length()) label = label.substring(k + 1);
            c.addView(Nv120Pl.row(a, th, "trash", t("lm149_rm_tree"), label, new View.OnClickListener() {
                public void onClick(View v) {
                    Nv120Pl.dismiss(d[0]);
                    List<String> l = Nv149LmStore.list(a, "trees"); l.remove(tree); Nv149LmStore.putList(a, "trees", l);
                    try { a.getContentResolver().releasePersistableUriPermission(Uri.parse(tree), Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Throwable ignored) {}
                    Nv149LmLib.reload(a); bump();
                    folders(a);
                }
            }));
        }
        c.addView(Nv120Pl.row(a, th, "plus", t("lm149_add_tree"), t("lm149_add_tree_d"), new View.OnClickListener() {
            public void onClick(View v) { Nv120Pl.dismiss(d[0]); Tree.ask(a); }
        }, true));
        d[0] = Nv120Pl.sheet(a, th, c);
        d[0].setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface x) { if (Nv149LmLib.dirty) { Nv149LmLib.reload(a); NvUtil.MAIN.postDelayed(new Runnable() { public void run() { bump(); } }, 1500); } }
        });
        d[0].show();
    }

    // =================================================================== headless fragments (permission, folder picker)
    public static final class Perm extends android.app.Fragment {
        static final int RQ = 0x4E95;
        public Perm() {}
        static void ask(Activity a) {
            if (a == null) return;
            try { a.getFragmentManager().beginTransaction().add(new Perm(), "nv149perm").commitAllowingStateLoss(); } catch (Throwable t) { Log.w(TAG, "perm", t); }
        }
        @Override public void onCreate(android.os.Bundle b) {
            super.onCreate(b);
            if (b != null) return;
            try { requestPermissions(new String[]{Nv149LmLib.perm()}, RQ); } catch (Throwable t) { Log.w(TAG, "perm req", t); done(); }
        }
        @Override public void onRequestPermissionsResult(int rq, String[] p, int[] r) {
            Activity a = getActivity();
            boolean ok = r != null && r.length > 0 && r[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
            if (a != null) {
                if (ok) { Nv149LmLib.dirty = true; Nv149LmLib.reload(a); bump(); }
                else if (!shouldShowRequestPermissionRationale(Nv149LmLib.perm())) {
                    // "don't ask again": the system no longer shows the dialog — open the app's settings page
                    try { a.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName()))); } catch (Throwable ignored) {}
                }
            }
            done();
        }
        void done() { try { getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss(); } catch (Throwable ignored) {} }
    }

    public static final class Tree extends android.app.Fragment {
        static final int RQ = 0x4E96;
        public Tree() {}
        static void ask(Activity a) {
            try { a.getFragmentManager().beginTransaction().add(new Tree(), "nv149tree").commitAllowingStateLoss(); } catch (Throwable t) { Log.w(TAG, "tree", t); }
        }
        @Override public void onCreate(android.os.Bundle b) {
            super.onCreate(b);
            if (b != null) return;
            try {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                // 252: minta izin tulis juga supaya Hapus file di folder pilihan benar-benar bisa (izin lama hanya-baca tetap gagal jujur)
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                startActivityForResult(i, RQ);
            } catch (Throwable t) { Log.w(TAG, "tree open", t); done(); }
        }
        @Override public void onActivityResult(int rq, int res, Intent data) {
            super.onActivityResult(rq, res, data);
            Uri u = data == null ? null : data.getData();
            Activity a = getActivity();
            if (rq == RQ && res == Activity.RESULT_OK && u != null && a != null) {
                try {
                    int take = Intent.FLAG_GRANT_READ_URI_PERMISSION;
                    if (data != null && (data.getFlags() & Intent.FLAG_GRANT_WRITE_URI_PERMISSION) != 0)
                        take |= Intent.FLAG_GRANT_WRITE_URI_PERMISSION;   // 252
                    a.getContentResolver().takePersistableUriPermission(u, take);
                    List<String> l = Nv149LmStore.list(a, "trees");
                    if (!l.contains(u.toString())) { l.add(u.toString()); Nv149LmStore.putList(a, "trees", l); }
                    NvUtil.toast(t("lm149_loading"));
                    Nv149LmLib.reload(a);
                    NvUtil.MAIN.postDelayed(new Runnable() { public void run() { bump(); } }, 3000);
                } catch (Throwable t) { Log.w(TAG, "tree persist", t); }
            }
            done();
        }
        void done() { try { getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss(); } catch (Throwable ignored) {} }
    }
}
