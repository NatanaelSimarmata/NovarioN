package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.ContentUris;
import android.content.Context;
import android.content.IntentSender;
import android.database.Cursor;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.metrolist.music.db.MusicDatabase;
import com.metrolist.music.db.entities.Song;
import com.metrolist.music.models.MediaMetadata;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 252 (Nova 2026-12-16 14:54): mode pilih banyak (multi-select) di Disukai, playlist dan Musik lokal.
 * Satu modul bersama: bilah aksi bawah, centang, pemilih tujuan (Tambah ke playlist / Pindah ke playlist,
 * termasuk Disukai/Favorit), buat playlist baru dari pilihan, konfirmasi hapus per konteks, hapus file
 * Musik lokal yang jujur (MediaStore + izin Android 11+, SAF, server tidak pernah dihapus) dan
 * "sembunyikan dari daftar saja" (file tetap ada, bisa ditampilkan lagi dari pengaturan Musik lokal).
 * Semua jalur data memakai yang sudah ada: Nv120.addAll/create (anti-duplikat), Nv147Hs.unlikeAll
 * (batal suka + YouTube), DELETE playlist_song_map per mapId, likeAll ala Nv146FxSave.
 * Masuk mode: tahan lama lagu, tombol centang di bilah atas (Disukai/playlist), atau pil
 * "Pilih banyak" di baris aksi Musik lokal. Back/Chord/Api Petir tidak disentuh.
 */
public final class Nv252Sel {
    private Nv252Sel() {}

    static final String TAG = "Nv252Sel";

    static {
        Nv105T.p("sel252_title", "Select multiple", "Pilih banyak", "Sélection multiple", "Több kijelölése", "複数選択", "多選");
        Nv105T.p("sel252_count", "%1$d selected", "%1$d terpilih", "%1$d sélectionné(s)", "%1$d kijelölve", "%1$d 件選択中", "已選 %1$d 首");
        Nv105T.p("sel252_all", "Select all", "Pilih semua", "Tout sélectionner", "Összes kijelölése", "すべて選択", "全選");
        Nv105T.p("sel252_none", "Deselect all", "Batal pilih semua", "Tout désélectionner", "Kijelölés törlése", "選択を解除", "取消全選");
        Nv105T.p("sel252_del", "Delete", "Hapus", "Supprimer", "Törlés", "削除", "刪除");
        Nv105T.p("sel252_pl", "Playlist", "Playlist", "Playlist", "Lejátszási lista", "プレイリスト", "播放清單");
        Nv105T.p("sel252_new", "New playlist", "Buat playlist", "Nouvelle playlist", "Új lista", "新規プレイリスト", "新增播放清單");
        Nv105T.p("sel252_add", "Add to playlist", "Tambah ke playlist", "Ajouter à une playlist", "Hozzáadás listához", "プレイリストに追加", "加入播放清單");
        Nv105T.p("sel252_add_sub", "The songs also stay here", "Lagu tetap ada di sini juga", "Les titres restent aussi ici", "A dalok itt is megmaradnak", "曲はここにも残ります", "歌曲也會留在這裡");
        Nv105T.p("sel252_move", "Move to playlist", "Pindah ke playlist", "Déplacer vers une playlist", "Áthelyezés listába", "プレイリストへ移動", "移至播放清單");
        Nv105T.p("sel252_move_sub", "The songs leave this playlist after being added", "Lagu keluar dari playlist ini setelah ditambah", "Les titres quittent cette playlist après l'ajout", "A dalok hozzáadás után kikerülnek ebből a listából", "追加後、曲はこのプレイリストから外れます", "加入後，歌曲會離開此播放清單");
        Nv105T.p("sel252_no_target", "No other playlist yet. Create a new one instead.", "Belum ada playlist lain. Buat playlist baru saja.", "Aucune autre playlist. Créez-en une nouvelle.", "Még nincs másik lista. Hozz létre újat.", "他のプレイリストがありません。新規作成してください。", "尚無其他播放清單，請新增一個。");
        Nv105T.p("sel252_del_liked_t", "Remove from Liked?", "Hapus dari Disukai?", "Retirer des titres aimés ?", "Eltávolítod a Kedveltekből?", "高評価から削除しますか？", "要從「喜歡」移除嗎？");
        Nv105T.p("sel252_del_liked_b", "%1$d songs will be unliked and leave Liked. The songs stay in your library.", "%1$d lagu akan batal disukai dan hilang dari Disukai. Lagunya tetap ada di perpustakaan.", "%1$d titres ne seront plus aimés et quitteront les Aimés. Ils restent dans votre bibliothèque.", "%1$d dal kikerül a Kedveltekből. A dalok megmaradnak a könyvtárban.", "%1$d 曲の高評価が取り消され、一覧から消えます。曲自体はライブラリに残ります。", "%1$d 首歌將取消喜歡並離開「喜歡」，歌曲仍留在音樂庫中。");
        Nv105T.p("sel252_del_pl_t", "Remove from playlist?", "Keluarkan dari playlist?", "Retirer de la playlist ?", "Kiveszed a listából?", "プレイリストから外しますか？", "要移出播放清單嗎？");
        Nv105T.p("sel252_del_pl_b", "%1$d songs will leave playlist \"%2$s\". The songs stay in Liked and your library.", "%1$d lagu akan dikeluarkan dari playlist \"%2$s\". Lagunya tetap ada di Disukai dan perpustakaan.", "%1$d titres quitteront la playlist « %2$s ». Ils restent dans les Aimés et la bibliothèque.", "%1$d dal kikerül a(z) \"%2$s\" listából. A dalok megmaradnak a Kedveltekben és a könyvtárban.", "%1$d 曲がプレイリスト「%2$s」から外れます。曲は高評価とライブラリに残ります。", "%1$d 首歌將離開播放清單「%2$s」，歌曲仍留在「喜歡」與音樂庫中。");
        Nv105T.p("sel252_del_local_t", "Delete %1$d local songs?", "Hapus %1$d lagu lokal?", "Supprimer %1$d titres locaux ?", "%1$d helyi dal törlése?", "ローカル曲 %1$d 件を削除しますか？", "要刪除 %1$d 首本機歌曲嗎？");
        Nv105T.p("sel252_del_local_b", "The files of %1$d songs on this phone will really be deleted and cannot be recovered. The songs also leave your playlists and Liked.", "File %1$d lagu di HP ini akan benar-benar terhapus dan tidak bisa dikembalikan. Lagu juga dikeluarkan dari playlist dan Disukai.", "Les fichiers de %1$d titres sur ce téléphone seront vraiment supprimés, sans retour possible. Les titres quittent aussi vos playlists et les Aimés.", "%1$d dal fájlja végleg törlődik erről a telefonról, nem állítható vissza. A dalok a listákból és a Kedveltekből is kikerülnek.", "このスマホの %1$d 曲のファイルが本当に削除され、復元できません。プレイリストと高評価からも外れます。", "這支手機上 %1$d 首歌的檔案將真正刪除且無法復原，歌曲也會離開播放清單與「喜歡」。");
        Nv105T.p("sel252_del_local_srv", "%1$d songs are on a server: their files are not deleted (they live on the server). Hiding from the list works for them too.", "%1$d lagu ada di server: filenya tidak ikut terhapus (file ada di server). Sembunyikan dari daftar tetap bisa untuk lagu itu.", "%1$d titres sont sur un serveur : leurs fichiers ne sont pas supprimés. Les masquer de la liste reste possible.", "%1$d dal szerveren van: a fájlja nem törlődik. A listáról elrejthető.", "%1$d 曲はサーバー上にあるためファイルは削除されません。一覧から隠すことはできます。", "%1$d 首歌在伺服器上，檔案不會被刪除；仍可從清單隱藏。");
        Nv105T.p("sel252_consent", "Android may ask for permission to delete these files.", "Android mungkin meminta izin untuk menghapus file ini.", "Android peut demander l'autorisation de supprimer ces fichiers.", "Az Android engedélyt kérhet a fájlok törléséhez.", "Android がファイル削除の許可を求める場合があります。", "Android 可能會要求刪除檔案的許可。");
        Nv105T.p("sel252_del_file", "Delete files", "Hapus file", "Supprimer les fichiers", "Fájlok törlése", "ファイルを削除", "刪除檔案");
        Nv105T.p("sel252_hide", "Hide from list only", "Sembunyikan dari daftar saja", "Masquer de la liste seulement", "Csak elrejtés a listáról", "一覧から隠すだけ", "僅從清單隱藏");
        Nv105T.p("sel252_hide_sub", "Files stay on the phone; songs only leave Local music", "File tetap ada di HP; lagu hanya hilang dari Musik lokal", "Les fichiers restent sur le téléphone ; les titres quittent seulement la musique locale", "A fájlok megmaradnak; a dalok csak a Helyi zenéből tűnnek el", "ファイルはスマホに残り、曲はローカル音楽からだけ消えます", "檔案留在手機上，歌曲只離開「本機音樂」");
        Nv105T.p("sel252_hidden_done", "%1$d songs hidden from Local music", "%1$d lagu disembunyikan dari Musik lokal", "%1$d titres masqués de la musique locale", "%1$d dal elrejtve a Helyi zenéből", "%1$d 曲をローカル音楽から隠しました", "已從「本機音樂」隱藏 %1$d 首歌");
        Nv105T.p("sel252_file_done", "%1$d files deleted from this phone", "%1$d file terhapus dari HP ini", "%1$d fichiers supprimés de ce téléphone", "%1$d fájl törölve erről a telefonról", "%1$d ファイルをこのスマホから削除しました", "已從這支手機刪除 %1$d 個檔案");
        Nv105T.p("sel252_file_part", "%1$d files deleted, %2$d not deleted", "%1$d file terhapus, %2$d tidak terhapus", "%1$d fichiers supprimés, %2$d non supprimés", "%1$d fájl törölve, %2$d nem törlődött", "%1$d ファイル削除、%2$d 件は削除されませんでした", "已刪除 %1$d 個檔案，%2$d 個未刪除");
        Nv105T.p("sel252_unliked", "%1$d songs removed from Liked", "%1$d lagu dihapus dari Disukai", "%1$d titres retirés des Aimés", "%1$d dal eltávolítva a Kedveltekből", "%1$d 曲を高評価から削除しました", "已從「喜歡」移除 %1$d 首歌");
        Nv105T.p("sel252_removed_pl", "%1$d songs removed from the playlist", "%1$d lagu dikeluarkan dari playlist", "%1$d titres retirés de la playlist", "%1$d dal kivéve a listából", "%1$d 曲をプレイリストから外しました", "已從播放清單移除 %1$d 首歌");
        Nv105T.p("sel252_moved", "%1$d songs moved to \"%2$s\"", "%1$d lagu dipindah ke \"%2$s\"", "%1$d titres déplacés vers « %2$s »", "%1$d dal áthelyezve ide: \"%2$s\"", "%1$d 曲を「%2$s」へ移動しました", "已將 %1$d 首歌移至「%2$s」");
        Nv105T.p("sel252_created", "Playlist \"%1$s\" created with %2$d songs", "Playlist \"%1$s\" dibuat dengan %2$d lagu", "Playlist « %1$s » créée avec %2$d titres", "\"%1$s\" lista létrehozva, %2$d dallal", "プレイリスト「%1$s」を %2$d 曲で作成しました", "已建立播放清單「%1$s」，共 %2$d 首歌");
        Nv105T.p("sel252_fail", "That didn't work. Try again.", "Gagal. Coba lagi.", "Échec. Réessayez.", "Nem sikerült. Próbáld újra.", "失敗しました。もう一度お試しください。", "失敗，請再試一次。");
        Nv105T.p("sel252_unhide", "Hidden songs", "Lagu disembunyikan", "Titres masqués", "Elrejtett dalok", "隠した曲", "已隱藏的歌曲");
        Nv105T.p("sel252_unhide_sub", "%1$d songs · tap to show them again", "%1$d lagu · ketuk untuk menampilkan lagi", "%1$d titres · touchez pour les réafficher", "%1$d dal · koppints az újramegjelenítéshez", "%1$d 曲 · タップで再表示", "%1$d 首歌 · 點按重新顯示");
        Nv105T.p("sel252_show", "Show again", "Tampilkan lagi", "Réafficher", "Újramegjelenítés", "再表示", "重新顯示");
        Nv105T.p("sel252_unhide_q", "Show the %1$d hidden songs in Local music again?", "Tampilkan lagi %1$d lagu yang disembunyikan di Musik lokal?", "Réafficher les %1$d titres masqués dans la musique locale ?", "Újra megjeleníted a Helyi zenében elrejtett %1$d dalt?", "ローカル音楽で隠した %1$d 曲を再表示しますか？", "要在「本機音樂」重新顯示隱藏的 %1$d 首歌嗎？");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }
    static int dp(Context c, float v) { return Nv120.dp(c, v); }
    static int red(Nv120.Th th) { try { return Nv147HsPure.red(th.card | 0xFF000000, th.card | 0xFF000000); } catch (Throwable e) { return 0xFFE5484D; } }

    // =================================================================== centang
    /** Lingkaran centang jelas: kosong = ring, terpilih = aksen penuh + centang putih. */
    public static View check(final Activity a, final Nv120.Th th, final boolean on) {
        View v = new View(a) {
            @Override protected void onDraw(Canvas cv) {
                float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f - dp(a, 1.5f);
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                if (on) {
                    p.setStyle(Paint.Style.FILL); p.setColor(th.acc);
                    cv.drawCircle(w / 2f, h / 2f, r, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(a, 2.4f));
                    p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(th.onAcc);
                    android.graphics.Path path = new android.graphics.Path();
                    path.moveTo(w * 0.30f, h * 0.52f); path.lineTo(w * 0.44f, h * 0.66f); path.lineTo(w * 0.72f, h * 0.34f);
                    cv.drawPath(path, p);
                } else {
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(a, 1.8f)); p.setColor(th.fg2);
                    cv.drawCircle(w / 2f, h / 2f, r, p);
                }
            }
        };
        v.setContentDescription(t("sel252_title"));
        return v;
    }

    // =================================================================== bilah aksi bawah
    public static final class Bar {
        public LinearLayout view;
        TextView count, bAll, bDel, bPl, bNew, bCancel;
        final Activity a; final Nv120.Th th;
        Bar(Activity a, Nv120.Th th) { this.a = a; this.th = th; }
        public void update(int n, boolean allVisible) {
            count.setText(f("sel252_count", n));
            bAll.setText(t(allVisible && n > 0 ? "sel252_none" : "sel252_all"));
            boolean en = n > 0;
            for (TextView b : new TextView[]{bDel, bPl, bNew}) { b.setEnabled(en); b.setAlpha(en ? 1f : 0.35f); }
        }
        public void show(boolean s) { view.setVisibility(s ? View.VISIBLE : View.GONE); }
    }

    static TextView barBtn(Activity a, Nv120.Th th, String label, boolean filled, boolean danger, Runnable r) {
        TextView v = Nv120.tv(a, label, 13.5f, filled ? th.onAcc : danger ? red(th) : th.fg, true);
        v.setGravity(Gravity.CENTER);
        v.setSingleLine(true);
        v.setPadding(dp(a, 14), dp(a, 9), dp(a, 14), dp(a, 9));
        v.setBackground(filled ? Nv120.box(th.acc, dp(a, 20), 0, 0) : Nv120.box(th.card2, dp(a, 20), th.line, dp(a, 1)));
        v.setContentDescription(label);
        final Runnable run = r;
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { try { Nv174Ui.haptic(x); } catch (Throwable ignored) {} if (run != null) run.run(); } });
        return v;
    }

    /** Bilah: jumlah terpilih + Pilih semua / Hapus / Playlist / Buat playlist / Batal (geser bila sempit). */
    public static Bar makeBar(final Activity a, final Nv120.Th th, Runnable all, Runnable del, Runnable pl, Runnable create, Runnable cancel) {
        Bar b = new Bar(a, th);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(th.card);
        root.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 12));
        View line = new View(a);
        line.setBackgroundColor(th.line);
        root.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 1))));
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = dp(a, 10);
        b.count = Nv120.one(a, f("sel252_count", 0), 15f, th.fg, true);
        row.addView(b.count);
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout btns = new LinearLayout(a);
        btns.setGravity(Gravity.CENTER_VERTICAL);
        b.bAll = barBtn(a, th, t("sel252_all"), false, false, all);
        b.bDel = barBtn(a, th, t("sel252_del"), false, true, del);
        b.bPl = barBtn(a, th, t("sel252_pl"), true, false, pl);
        b.bNew = barBtn(a, th, t("sel252_new"), false, false, create);
        b.bCancel = barBtn(a, th, t("pm119_cancel"), false, false, cancel);
        for (TextView v : new TextView[]{b.bAll, b.bDel, b.bPl, b.bNew, b.bCancel}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.leftMargin = dp(a, 8);
            btns.addView(v, lp);
        }
        hs.addView(btns);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(0, -2, 1f); hl.leftMargin = dp(a, 10);
        row.addView(hs, hl);
        root.addView(row, rl);
        root.setVisibility(View.GONE);
        b.view = root;
        return b;
    }

    // =================================================================== konfirmasi bertema
    public static void confirm(final Activity a, String title, String body, String note, String ok, boolean danger, final Runnable yes) {
        Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(dp(a, 22), dp(a, 20), dp(a, 22), dp(a, 16));
        c.addView(Nv120.tv(a, title, 19f, th.fg, true));
        TextView bd = Nv120.tv(a, body, 15f, th.fg, false);
        bd.setPadding(0, dp(a, 10), 0, 0);
        c.addView(bd);
        if (note != null) {
            TextView n = Nv120.tv(a, note, 13.5f, th.fg2, false);
            n.setPadding(0, dp(a, 8), 0, 0);
            c.addView(n);
        }
        LinearLayout btns = new LinearLayout(a);
        btns.setGravity(Gravity.END);
        final Dialog[] d = new Dialog[1];
        TextView no = Nv120Pl.pill(a, th, t("pm119_cancel"), false);
        TextView go = danger ? barBtn(a, th, ok, false, true, null) : Nv120Pl.pill(a, th, ok, true);
        if (danger) { go.setTextSize(15f); go.setPadding(dp(a, 20), dp(a, 11), dp(a, 20), dp(a, 11)); }
        btns.addView(no);
        LinearLayout.LayoutParams yl = new LinearLayout.LayoutParams(-2, -2); yl.leftMargin = dp(a, 10);
        btns.addView(go, yl);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(a, 18);
        c.addView(btns, bl);
        d[0] = Nv120Pl.sheet(a, th, c);
        no.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); } });
        go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); if (yes != null) yes.run(); } });
        d[0].show();
    }

    // =================================================================== tambah / pindah / buat playlist
    /**
     * Pemilih tujuan untuk pilihan yang sudah jadi MediaMetadata.
     * canMove (asal playlist): lembar pertama membedakan Tambah (tetap di sini) vs Pindah (keluar dari asal);
     * removeFromSource dijalankan di thread IO hanya setelah tambah berhasil. afterMain di thread utama
     * setelah berhasil, argumen true = pindah (halaman asal perlu dimuat ulang), false = tambah saja.
     * Gagal: pilihan tetap, toast jujur.
     */
    public static void pickAndAdd(final Activity a, final List<MediaMetadata> mds, final String excludePlId,
                                  final boolean allowLiked, final boolean canMove,
                                  final Runnable removeFromSource, final Nv120List.Cb<Boolean> afterMain) {
        if (a == null || mds == null || mds.isEmpty()) return;
        if (!canMove) { targetSheet(a, mds, excludePlId, allowLiked, false, removeFromSource, afterMain); return; }
        Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(0, dp(a, 12), 0, dp(a, 14));
        TextView h = Nv120.one(a, f("sel252_count", mds.size()), 17f, th.fg, true);
        h.setPadding(dp(a, 20), dp(a, 4), dp(a, 20), dp(a, 6));
        c.addView(h);
        final Dialog[] d = new Dialog[1];
        c.addView(Nv120Pl.row(a, th, "addpl", t("sel252_add"), t("sel252_add_sub"), new View.OnClickListener() {
            public void onClick(View v) { Nv120Pl.dismiss(d[0]); targetSheet(a, mds, excludePlId, allowLiked, false, removeFromSource, afterMain); }
        }, true));
        c.addView(Nv120Pl.row(a, th, "next", t("sel252_move"), t("sel252_move_sub"), new View.OnClickListener() {
            public void onClick(View v) { Nv120Pl.dismiss(d[0]); targetSheet(a, mds, excludePlId, allowLiked, true, removeFromSource, afterMain); }
        }, true));
        d[0] = Nv120Pl.sheet(a, th, c);
        d[0].show();
    }

    static void targetSheet(final Activity a, final List<MediaMetadata> mds, final String excludePlId,
                            final boolean allowLiked, final boolean move,
                            final Runnable removeFromSource, final Nv120List.Cb<Boolean> afterMain) {
        Nv120.IO.execute(new Runnable() { public void run() {
            final List<Nv120.Pl> pls = Nv120.playlists(true);
            final int likedN = allowLiked ? Nv120.likedRows().size() : 0;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                Nv120.Th th = Nv120.th(a);
                LinearLayout c = Nv120Pl.col(a);
                c.setPadding(0, dp(a, 12), 0, dp(a, 14));
                TextView h = Nv120.one(a, t(move ? "sel252_move" : "sel252_add"), 17f, th.fg, true);
                h.setPadding(dp(a, 20), dp(a, 4), dp(a, 20), dp(a, 6));
                c.addView(h);
                final Dialog[] d = new Dialog[1];
                int targets = 0;
                if (allowLiked) {
                    targets++;
                    c.addView(Nv120Pl.row(a, th, "heart", t("pl120_liked") + " (Favorit)", Nv105T.f("pl120_n", likedN),
                            new View.OnClickListener() { public void onClick(View v) {
                                Nv120Pl.dismiss(d[0]);
                                addTo(a, mds, null, t("pl120_liked"), move, removeFromSource, afterMain);
                            }}));
                }
                for (final Nv120.Pl p : pls) {
                    if (excludePlId != null && excludePlId.equals(p.id)) continue;
                    if (Nv120Pl.isSystemPl(p.name)) continue;
                    targets++;
                    LinearLayout r = new LinearLayout(a);
                    r.setGravity(Gravity.CENTER_VERTICAL);
                    r.setPadding(dp(a, 20), dp(a, 8), dp(a, 20), dp(a, 8));
                    r.addView(Nv120Pl.cover(a, th, p.thumb, false, dp(a, 44), 8, p.name, p.cover != null),
                            new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
                    LinearLayout tx = Nv120Pl.col(a);
                    tx.addView(Nv120.one(a, p.name, 15.5f, th.fg, false));
                    tx.addView(Nv120.one(a, Nv105T.f("pl120_n", p.count), 12.5f, th.fg2, false));
                    LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 14);
                    r.addView(tx, tl);
                    r.setBackground(Nv120Pl.ripple(a));
                    r.setContentDescription(p.name);
                    r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                        Nv120Pl.dismiss(d[0]);
                        addTo(a, mds, p.id, p.name, move, removeFromSource, afterMain);
                    }});
                    c.addView(r);
                }
                if (targets == 0) {
                    TextView e = Nv120.tv(a, t("sel252_no_target"), 14.5f, th.fg2, false);
                    e.setPadding(dp(a, 20), dp(a, 8), dp(a, 20), dp(a, 8));
                    c.addView(e);
                    c.addView(Nv120Pl.row(a, th, "plus", t("pl120_new"), null, new View.OnClickListener() {
                        public void onClick(View v) { Nv120Pl.dismiss(d[0]);
                            createAndAdd(a, mds, new Runnable() { public void run() {
                                if (afterMain != null) afterMain.on(Boolean.FALSE);
                            }});
                        }
                    }));
                }
                d[0] = Nv120Pl.sheet(a, th, c);
                d[0].show();
            }});
        }});
    }

    /** plId null = Disukai/Favorit. Thread IO; pindah hanya mengeluarkan dari asal setelah tambah terbukti jalan. */
    static void addTo(final Activity a, final List<MediaMetadata> mds, final String plId, final String name,
                      final boolean move, final Runnable removeFromSource, final Nv120List.Cb<Boolean> afterMain) {
        Nv120.IO.execute(new Runnable() { public void run() {
            int added = -1;
            try {
                if (Nv120.db() == null) throw new RuntimeException("no db");
                if (plId == null) {
                    int[] r = likeAllSync(mds);
                    added = r == null ? -1 : r[0];
                } else added = Nv120.addAll(plId, mds);
                if (added < 0) throw new RuntimeException("add failed");
                if (move && removeFromSource != null) removeFromSource.run();
            } catch (Throwable e) { Log.w(TAG, "addTo", e); added = -1; }
            final int n = added;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (n < 0) { NvUtil.toast(t("sel252_fail")); return; }
                NvUtil.toast(move ? f("sel252_moved", mds.size(), name) : Nv105T.f("lm120_m_done", n, name));
                Nv120Pl.refreshLib(a);
                if (afterMain != null) afterMain.on(Boolean.valueOf(move));
            }});
        }});
    }

    /** Buat playlist baru dari pilihan: nama dari pengguna, isi = pilihan, anti-duplikat lewat addAll. */
    public static void createAndAdd(final Activity a, final List<MediaMetadata> mds, final Runnable afterMain) {
        if (a == null || mds == null || mds.isEmpty()) return;
        Nv120Pl.ask(a, t("pl120_new"), t("pl120_name"), "", t("pm119_create"), new Nv120List.Cb<String>() {
            public void on(final String name) {
                Nv120.IO.execute(new Runnable() { public void run() {
                    int n = -1;
                    try {
                        String id = Nv120.create(name);
                        if (id != null) n = Nv120.addAll(id, mds);
                    } catch (Throwable e) { Log.w(TAG, "create", e); }
                    final int done = n;
                    NvUtil.MAIN.post(new Runnable() { public void run() {
                        if (done < 0) { NvUtil.toast(t("sel252_fail")); return; }
                        NvUtil.toast(f("sel252_created", name, done));
                        Nv120Pl.refreshLib(a);
                        if (afterMain != null) afterMain.run();
                    }});
                }});
            }
        });
    }

    /**
     * Suka semua (anti-duplikat), sinkron di thread IO — jalur sama dengan Nv146FxSave.likeAll,
     * kecuali lagu lokal (LOCAL_/nvl:) cukup ditandai liked di DB, tidak dikirim ke YouTube.
     * @return {ditambah, sudah disukai} atau null bila DB tidak ada.
     */
    static int[] likeAllSync(List<MediaMetadata> mds) {
        MusicDatabase db = Nv120.db();
        if (db == null) return null;
        int added = 0, already = 0;
        for (MediaMetadata md : mds) {
            if (md == null || md.id == null) continue;
            try {
                Song s = db.getSongByIdBlocking(md.id);
                if (s == null) {
                    try { db.insert(md, Nv119Menu.SAME); } catch (Throwable e) { Log.w(TAG, "fav insert", e); }
                    s = db.getSongByIdBlocking(md.id);
                }
                if (s == null || s.song == null) continue;
                if (s.song.liked) { already++; continue; }
                if (md.id.startsWith("LOCAL_") || Nv149LmPure.isLocal(md.id)) {
                    if (!Nv120.w1("UPDATE song SET liked = 1, likedDate = ? WHERE id = ? AND liked = 0",
                            System.currentTimeMillis(), md.id)) continue;
                } else db.update(s.song.toggleLike(true));
                added++;
            } catch (Throwable e) { Log.w(TAG, "fav", e); }
        }
        return new int[]{added, already};
    }

    // =================================================================== pengendali halaman Disukai / playlist
    /**
     * Keadaan pilih banyak untuk satu halaman Nv120Pl (Disukai atau playlist pengguna).
     * Kunci baris: playlist = mapId (entri ganda tetap beda), Disukai = id lagu.
     * redraw menggambar ulang baris yang sedang terlihat (termasuk filter chip);
     * reopen memuat ulang halaman + Playlist Kamu setelah hapus/pindah.
     */
    public static final class PageSel {
        public final Bar bar;
        public boolean active;
        final Activity a; final boolean liked; final String plId, plName;
        final Runnable redraw, reopen;
        final LinkedHashMap<String, Nv120.Row> sel = new LinkedHashMap<String, Nv120.Row>();
        List<Nv120.Row> visible = new ArrayList<Nv120.Row>();

        public PageSel(Activity a, Nv120.Th th, boolean liked, String plId, String plName, Runnable redraw, Runnable reopen) {
            this.a = a; this.liked = liked; this.plId = plId; this.plName = plName;
            this.redraw = redraw; this.reopen = reopen;
            bar = makeBar(a, th,
                    new Runnable() { public void run() { selectAllToggle(); } },
                    new Runnable() { public void run() { delete(); } },
                    new Runnable() { public void run() { playlist(); } },
                    new Runnable() { public void run() { create(); } },
                    new Runnable() { public void run() { exit(); } });
        }

        public String key(Nv120.Row r) { return liked ? "s:" + r.id : "m:" + r.mapId; }
        public boolean isSel(Nv120.Row r) { return sel.containsKey(key(r)); }
        public int count() { return sel.size(); }
        public void setVisible(List<Nv120.Row> rows) { visible = rows == null ? new ArrayList<Nv120.Row>() : rows; sync(); }

        public void enter(Nv120.Row first) {
            active = true;
            if (first != null) sel.put(key(first), first);
            bar.show(true); sync(); redraw.run();
        }
        public void exit() {
            active = false; sel.clear(); bar.show(false); redraw.run();
        }
        public void toggle(Nv120.Row r) {
            String k = key(r);
            if (sel.containsKey(k)) sel.remove(k); else sel.put(k, r);
            sync(); redraw.run();
        }
        void selectAllToggle() {
            boolean all = !visible.isEmpty();
            for (Nv120.Row r : visible) if (!isSel(r)) { all = false; break; }
            if (all) { for (Nv120.Row r : visible) sel.remove(key(r)); }
            else for (Nv120.Row r : visible) sel.put(key(r), r);
            sync(); redraw.run();
        }
        void sync() {
            boolean all = !visible.isEmpty();
            for (Nv120.Row r : visible) if (!isSel(r)) { all = false; break; }
            bar.update(sel.size(), all);
        }
        List<Nv120.Row> selected() { return new ArrayList<Nv120.Row>(sel.values()); }

        void withMds(final Nv120List.Cb<List<MediaMetadata>> cb) {
            final List<Nv120.Row> rows = selected();
            Nv120.IO.execute(new Runnable() { public void run() {
                final List<MediaMetadata> mds = Nv120.mds(rows);
                NvUtil.MAIN.post(new Runnable() { public void run() { cb.on(mds); } });
            }});
        }

        void playlist() {
            if (sel.isEmpty()) return;
            withMds(new Nv120List.Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> mds) {
                pickAndAdd(a, mds, liked ? null : plId, !liked, !liked,
                        liked ? null : new Runnable() { public void run() { removeEntries(); } },
                        new Nv120List.Cb<Boolean>() { public void on(Boolean move) {
                            if (Boolean.TRUE.equals(move)) reopen.run(); else exit();   // tambah saja: posisi scroll tetap
                        }});
            }});
        }
        void create() {
            if (sel.isEmpty()) return;
            withMds(new Nv120List.Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> mds) {
                createAndAdd(a, mds, new Runnable() { public void run() { exit(); } });
            }});
        }
        /** Thread IO: keluarkan entri terpilih dari playlist asal (per mapId, posisi dirapikan). */
        void removeEntries() {
            List<Nv120.Row> rows = selected();
            if (Nv120.q(Nv147HsPure.OWN_PL_SQL, plId).isEmpty()) throw new RuntimeException("not own playlist");
            StringBuilder ph = new StringBuilder();
            Object[] args = new Object[rows.size()];
            for (int i = 0; i < rows.size(); i++) { if (i > 0) ph.append(','); ph.append('?'); args[i] = rows.get(i).mapId; }
            if (!Nv120.w1("DELETE FROM playlist_song_map WHERE playlistId = ? AND id IN (" + ph + ")", prepend(plId, args)))
                throw new RuntimeException("remove failed");
            Nv120.renumber(plId);
        }
        static Object[] prepend(Object head, Object[] rest) {
            Object[] out = new Object[rest.length + 1];
            out[0] = head;
            System.arraycopy(rest, 0, out, 1, rest.length);
            return out;
        }

        void delete() {
            if (sel.isEmpty()) return;
            final int n = sel.size();
            if (liked) {
                final boolean yt = Nv105.loggedIn(a.getApplicationContext());
                confirm(a, t("sel252_del_liked_t"), f("sel252_del_liked_b", n),
                        yt ? t("hs147_yt") : null, t("sel252_del"), true, new Runnable() { public void run() {
                            final List<String> ids = new ArrayList<String>();
                            for (Nv120.Row r : selected()) if (r.id != null && !ids.contains(r.id)) ids.add(r.id);
                            Nv120.IO.execute(new Runnable() { public void run() {
                                int done = -1;
                                try { done = Nv147Hs.unlikeAll(a.getApplicationContext(), ids, yt); }
                                catch (Throwable e) { Log.w(TAG, "unlike sel", e); }
                                final int d = done;
                                NvUtil.MAIN.post(new Runnable() { public void run() {
                                    if (d < 0) { NvUtil.toast(t("sel252_fail")); return; }
                                    NvUtil.toast(f("sel252_unliked", d));
                                    reopen.run();
                                }});
                            }});
                        }});
            } else {
                confirm(a, t("sel252_del_pl_t"), f("sel252_del_pl_b", n, plName),
                        null, t("sel252_del"), true, new Runnable() { public void run() {
                            Nv120.IO.execute(new Runnable() { public void run() {
                                boolean ok = true;
                                try { removeEntries(); } catch (Throwable e) { Log.w(TAG, "remove sel", e); ok = false; }
                                final boolean done = ok;
                                NvUtil.MAIN.post(new Runnable() { public void run() {
                                    if (!done) { NvUtil.toast(t("sel252_fail")); return; }
                                    NvUtil.toast(f("sel252_removed_pl", n));
                                    reopen.run();
                                }});
                            }});
                        }});
            }
        }
    }

    // =================================================================== Musik lokal: sembunyikan dari daftar
    static final String HIDDEN_KEY = "hidden252";

    public static Set<String> hidden(Context c) {
        return new LinkedHashSet<String>(Nv149LmStore.list(c, HIDDEN_KEY));
    }
    public static int hiddenCount(Context c) { return hidden(c).size(); }
    public static void clearHidden(Context c) { Nv149LmStore.putList(c, HIDDEN_KEY, new ArrayList<String>()); }

    /** Sembunyikan dari Musik lokal saja; file dan playlist/Disukai tidak berubah. Mengembalikan jumlah baru disembunyikan. */
    public static int hideLocal(Context c, List<Nv149LmLib.Song> songs) {
        Set<String> h = hidden(c);
        int n = 0;
        for (Nv149LmLib.Song s : songs) if (s != null && s.id != null && h.add(s.id)) n++;
        Nv149LmStore.putList(c, HIDDEN_KEY, new ArrayList<String>(h));
        return n;
    }

    // =================================================================== Musik lokal: hapus file sungguhan
    public static final class DelResult {
        public int deleted, failed, server;
        public boolean cancelled;
    }

    static final class DelState {
        final Activity a; final Nv120List.Cb<DelResult> cb;
        final List<Nv149LmLib.Song> ms = new ArrayList<Nv149LmLib.Song>();
        final List<Nv149LmLib.Song> doc = new ArrayList<Nv149LmLib.Song>();
        final Set<String> deletedIds = new LinkedHashSet<String>();
        int server, failed, passes;
        boolean cancelled;
        DelState(Activity a, Nv120List.Cb<DelResult> cb) { this.a = a; this.cb = cb; }
    }

    /**
     * Hapus file pilihan Musik lokal. File HP lewat MediaStore (Android 11+ meminta izin sistem sekali
     * untuk semua file; Android 10 per file lewat RecoverableSecurityException, maks 20 putaran),
     * file folder SAF lewat DocumentsContract (gagal jujur bila izin folder hanya baca),
     * file server tidak pernah dihapus. Lagu yang filenya terhapus dikeluarkan dari playlist + Disukai.
     * Callback di thread utama dengan hitungan sebenarnya.
     */
    public static void deleteLocalFiles(Activity a, List<Nv149LmLib.Song> songs, Nv120List.Cb<DelResult> cb) {
        DelState st = new DelState(a, cb);
        for (Nv149LmLib.Song s : songs) {
            if (s == null || s.id == null) continue;
            if (s.srv != null || s.id.startsWith("nvl:s:")) st.server++;
            else if (s.msId >= 0) st.ms.add(s);
            else if (s.id.startsWith("nvl:d:")) st.doc.add(s);
            else st.failed++;
        }
        attemptDelete(st);
    }

    static Uri msUri(Nv149LmLib.Song s) {
        return ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, s.msId);
    }
    static boolean exists(Context c, Uri u) {
        Cursor k = null;
        try {
            k = c.getContentResolver().query(u, new String[]{MediaStore.MediaColumns._ID}, null, null, null);
            return k != null && k.moveToFirst();
        } catch (Throwable e) { return true; }
        finally { if (k != null) k.close(); }
    }

    static void attemptDelete(final DelState st) {
        Nv149LmLib.IO.execute(new Runnable() { public void run() {
            Context c = st.a.getApplicationContext();
            final List<Uri> consent = new ArrayList<Uri>();
            IntentSender sender29 = null;
            for (Nv149LmLib.Song s : st.ms) {
                if (st.deletedIds.contains(s.id)) continue;
                Uri u = msUri(s);
                if (!exists(c, u)) { st.deletedIds.add(s.id); continue; }
                try {
                    int n = c.getContentResolver().delete(u, null, null);
                    if (n > 0 || !exists(c, u)) st.deletedIds.add(s.id);
                    else consent.add(u);
                } catch (SecurityException e) {
                    if (Build.VERSION.SDK_INT >= 30) consent.add(u);
                    else if (Build.VERSION.SDK_INT == 29 && e instanceof android.app.RecoverableSecurityException) {
                        consent.add(u);
                        if (sender29 == null) {
                            try { sender29 = ((android.app.RecoverableSecurityException) e).getUserAction().getActionIntent().getIntentSender(); }
                            catch (Throwable ignored) {}
                        }
                    } else st.failed++;
                } catch (Throwable e) { Log.w(TAG, "ms delete " + s.id, e); st.failed++; }
            }
            if (st.passes == 0) {
                for (Nv149LmLib.Song s : st.doc) {
                    try {
                        String[] p = Nv149LmPure.parse(s.id);
                        Uri u = p == null ? null : Uri.parse(p[1]);
                        if (u != null && DocumentsContract.deleteDocument(c.getContentResolver(), u)) st.deletedIds.add(s.id);
                        else st.failed++;
                    } catch (Throwable e) { Log.w(TAG, "saf delete " + s.id, e); st.failed++; }
                }
            }
            final IntentSender send = sender29;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                // Android 11+: satu permintaan izin mencakup semua file; masih gagal sesudahnya = hitung gagal, jangan minta lagi
                if (consent.isEmpty() || st.passes >= 20 || (Build.VERSION.SDK_INT >= 30 && st.passes >= 1)) {
                    if (!consent.isEmpty()) st.failed += consent.size();
                    finishDelete(st);
                    return;
                }
                st.passes++;
                IntentSender sender = send;
                if (sender == null && Build.VERSION.SDK_INT >= 30) {
                    try { sender = MediaStore.createDeleteRequest(st.a.getContentResolver(), consent).getIntentSender(); }
                    catch (Throwable e) { Log.w(TAG, "delete request", e); }
                }
                if (sender == null) { st.failed += consent.size(); finishDelete(st); return; }
                Consent.ask(st.a, sender, new Nv120List.Cb<Boolean>() { public void on(Boolean ok) {
                    if (Boolean.TRUE.equals(ok)) attemptDelete(st);
                    else {
                        st.cancelled = true;
                        // file yang masih ada = tidak terhapus; yang sudah hilang tetap dihitung di putaran berikut
                        Nv149LmLib.IO.execute(new Runnable() { public void run() {
                            Context cc = st.a.getApplicationContext();
                            for (Nv149LmLib.Song s : st.ms)
                                if (!st.deletedIds.contains(s.id) && !exists(cc, msUri(s))) st.deletedIds.add(s.id);
                            NvUtil.MAIN.post(new Runnable() { public void run() { finishDelete(st); } });
                        }});
                    }
                }});
            }});
        }});
    }

    static void finishDelete(final DelState st) {
        Nv149LmLib.IO.execute(new Runnable() { public void run() {
            // rapikan DB untuk lagu yang filenya benar-benar hilang
            if (!st.deletedIds.isEmpty()) {
                List<String> ids = new ArrayList<String>(st.deletedIds);
                String[] sql = new String[ids.size() * 2];
                Object[][] args = new Object[ids.size() * 2][];
                for (int i = 0; i < ids.size(); i++) {
                    sql[i * 2] = "DELETE FROM playlist_song_map WHERE songId = ?";
                    args[i * 2] = new Object[]{ids.get(i)};
                    sql[i * 2 + 1] = "UPDATE song SET liked = 0, likedDate = NULL WHERE id = ?";
                    args[i * 2 + 1] = new Object[]{ids.get(i)};
                }
                try { Nv120.w(sql, args); } catch (Throwable e) { Log.w(TAG, "del cleanup", e); }
                Set<String> h = hidden(st.a);
                if (h.removeAll(ids)) Nv149LmStore.putList(st.a, HIDDEN_KEY, new ArrayList<String>(h));
                for (String id : ids) try { Nv149LmStore.setOverride(st.a, id, null, null, null); } catch (Throwable ignored) {}
                try { Nv149LmDs.flush(); } catch (Throwable ignored) {}
            }
            final DelResult r = new DelResult();
            r.deleted = st.deletedIds.size();
            r.server = st.server;
            r.cancelled = st.cancelled;
            int accounted = r.deleted + st.failed + st.server;
            r.failed = st.failed + Math.max(0, (st.ms.size() + st.doc.size() + st.server) - accounted);
            NvUtil.MAIN.post(new Runnable() { public void run() { if (st.cb != null) st.cb.on(r); } });
        }});
    }

    /** Fragmen izin hapus Android (pola sama dengan Nv149Lm.Perm/Tree). */
    public static final class Consent extends android.app.Fragment {
        static final int RQ = 0x4E97;
        static IntentSender sender;
        static Nv120List.Cb<Boolean> cb;
        public Consent() {}
        static void ask(Activity a, IntentSender s, Nv120List.Cb<Boolean> c) {
            sender = s; cb = c;
            try { a.getFragmentManager().beginTransaction().add(new Consent(), "nv252consent").commitAllowingStateLoss(); }
            catch (Throwable t) { Log.w(TAG, "consent frag", t); if (c != null) c.on(Boolean.FALSE); }
        }
        @Override public void onCreate(android.os.Bundle b) {
            super.onCreate(b);
            if (b != null) return;
            try { startIntentSenderForResult(sender, RQ, null, 0, 0, 0, null); }
            catch (Throwable t) { Log.w(TAG, "consent start", t); done(false); }
        }
        @Override public void onActivityResult(int rq, int res, android.content.Intent data) {
            if (rq == RQ) done(res == Activity.RESULT_OK);
        }
        void done(boolean ok) {
            Nv120List.Cb<Boolean> c = cb; cb = null; sender = null;
            try { getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss(); } catch (Throwable ignored) {}
            if (c != null) c.on(Boolean.valueOf(ok));
        }
    }
}
