package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.media3.exoplayer.offline.DownloadService;
import com.metrolist.music.db.MusicDatabase;
import com.metrolist.music.db.entities.Song;
import com.metrolist.music.db.entities.SongEntity;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.10 vc47 task 11: "Hapus semua" (Delete all) in the glass ⋯ sheet of the user's OWN collections
 * (Disukai, Unduhan, own local playlists — Nv120LM.showOwn). Red row + trash icon in its own group directly above
 * "Batal". Themed confirm "Yakin?" -> deletes on a background thread with the app's existing DB paths, then the page
 * is reopened fresh and a short toast shows the count.
 *  - Disukai: songs unliked in one Room transaction; when the app's YouTube Music login is active (same check as
 *    Nv105.loggedIn) each song's YouTube like is removed through Metrolist's own SongEntity.toggleLike(true)
 *    (-> YouTube.likeVideo(id, false), the same path as the per-song heart), paced 400 ms apart on a daemon thread.
 *  - Unduhan: DownloadService.sendRemoveDownload per song (same as the per-song "Hapus unduhan"; Metrolist's
 *    onDownloadRemoved clears song.isDownloaded/dateDownload and the Media3 index + cache files), plus the two
 *    columns cleared directly so stale rows also leave the page.
 *  - Playlist: DELETE FROM playlist_song_map for that playlist (playlist itself, name and cover kept) + lastUpdateTime.
 * Google server sync (Nv139Sync) uploads the new local state on the next normal sync — no Firestore writes here.
 */
public final class Nv147Hs {
    private Nv147Hs() {}

    static final String TAG = "Nv147Hs";

    static {
        Nv105T.p("hs147_row", "Delete all", "Hapus semua", "Tout supprimer", "Összes törlése", "すべて削除", "全部刪除");
        Nv105T.p("hs147_row_pl", "Removes the songs, the playlist stays", "Hapus semua lagunya, playlist tetap ada",
                "Retire les titres, la playlist reste", "A dalok törlődnek, a lista megmarad", "曲を削除し、プレイリストは残ります", "移除歌曲，播放清單保留");
        Nv105T.p("hs147_q", "Are you sure?", "Yakin?", "Vous êtes sûr ?", "Biztos vagy benne?", "よろしいですか？", "確定嗎？");
        Nv105T.p("hs147_body", "All %1$d songs in %2$s will be deleted.", "Semua %1$d lagu di %2$s akan dihapus.",
                "Les %1$d titres de %2$s seront supprimés.", "%2$s: mind a(z) %1$d dal törlődik.", "%2$s の %1$d 曲がすべて削除されます。", "%2$s 中的全部 %1$d 首歌曲將被刪除。");
        Nv105T.p("hs147_body1", "The 1 song in %2$s will be deleted.", "Semua %1$d lagu di %2$s akan dihapus.",
                "Le titre de %2$s sera supprimé.", "%2$s: az egyetlen dal törlődik.", "%2$s の 1 曲が削除されます。", "%2$s 中的 1 首歌曲將被刪除。");
        Nv105T.p("hs147_yt", "The songs will also be removed from Liked on your linked YouTube account.",
                "Lagu juga akan dihapus dari Disukai di akun YouTube yang tertaut.",
                "Les titres seront aussi retirés des J'aime de votre compte YouTube associé.",
                "A dalok a csatolt YouTube-fiók Kedvelt listájából is törlődnek.",
                "リンクされた YouTube アカウントの高く評価した曲からも削除されます。", "歌曲也會從已連結 YouTube 帳戶的「喜歡」中移除。");
        Nv105T.p("hs147_dl_n", "The downloaded files are removed from this phone. The songs can still be played online.",
                "File unduhan dihapus dari HP ini. Lagunya tetap bisa diputar online.",
                "Les fichiers téléchargés sont supprimés du téléphone. Les titres restent lisibles en ligne.",
                "A letöltött fájlok törlődnek a telefonról. A dalok online továbbra is lejátszhatók.",
                "ダウンロードしたファイルはこのスマホから削除されます。曲はオンラインで再生できます。", "已下載的檔案會從這支手機刪除，歌曲仍可線上播放。");
        Nv105T.p("hs147_pl_n", "The playlist itself stays (name and cover).", "Playlist-nya tetap ada (nama dan sampul).",
                "La playlist reste (nom et couverture).", "Maga a lista megmarad (név és borító).", "プレイリスト自体（名前とカバー）は残ります。", "播放清單本身（名稱與封面）會保留。");
        Nv105T.p("hs147_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("hs147_yes", "Yes, delete", "Ya, hapus", "Oui, supprimer", "Igen, törlés", "はい、削除", "是，刪除");
        Nv105T.p("hs147_done", "%1$d songs deleted", "%1$d lagu dihapus", "%1$d titres supprimés", "%1$d dal törölve", "%1$d 曲を削除しました", "已刪除 %1$d 首歌曲");
        Nv105T.p("hs147_done1", "1 song deleted", "1 lagu dihapus", "1 titre supprimé", "1 dal törölve", "1 曲を削除しました", "已刪除 1 首歌曲");
        Nv105T.p("hs147_empty", "No songs to delete", "Tidak ada lagu untuk dihapus", "Aucun titre à supprimer", "Nincs törölhető dal", "削除する曲はありません", "沒有可刪除的歌曲");
        Nv105T.p("hs147_fail", "Couldn't delete. Try again.", "Gagal menghapus. Coba lagi.", "Échec de la suppression. Réessayez.", "A törlés nem sikerült. Próbáld újra.", "削除できませんでした。もう一度お試しください。", "刪除失敗，請再試一次。");
    }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Nv120.dp(c, v); }

    static volatile boolean busy;

    // =================================================================== the row (called by Nv120LM.showOwn, right before "Batal")
    /**
     * Adds the own group with the red "Hapus semua" row to the sheet card. Liked / Unduhan: shown at once. Playlist:
     * added hidden, shown after the DB confirms it is the user's own local playlist (off the main thread).
     * existingKeys = string keys of the rows already in this sheet (no-duplicate rule).
     */
    public static void addRow(final Activity a, final Nv120Song.Sk s, LinearLayout card, final Dialog sheet, final Nv120List.L l, List<String> existingKeys) {
        try {
            if (a == null || card == null || l == null) return;
            final String kind = l.kind;
            if (!Nv147HsPure.showRow(kind, l.id, true, existingKeys)) return;   // pre-check (DB part below)
            final LinearLayout g = Nv120Song.group(a, s, card);
            int bg1 = Nv120.mix(s.tile | 0xFF000000, s.trees, 0.08f), bg2 = Nv120.mix(s.tile | 0xFF000000, s.sky2, 0.08f);
            final int red = Nv147HsPure.red(bg1, bg2);
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(a, 18), dp(a, 12), dp(a, 16), dp(a, 12));
            row.setMinimumHeight(dp(a, 50));
            row.addView(new Nv120.Ico(a, "trash", red), new LinearLayout.LayoutParams(dp(a, 24), dp(a, 24)));
            LinearLayout tx = Nv120Pl.col(a);
            tx.addView(Nv120.one(a, t("hs147_row"), 16f, red, false));
            // "Hapus semua" empties the contents; "Hapus playlist" (edit ✎ menu) deletes the playlist — say so here
            if (Nv147HsPure.K_PL.equals(kind)) tx.addView(Nv120.one(a, t("hs147_row_pl"), 13f, s.fg2, false));
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 16);
            row.addView(tx, tl);
            row.setBackground(Nv120Pl.ripple(a));
            row.setContentDescription(t("hs147_row"));
            row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                Nv120Pl.dismiss(sheet);
                prepare(a, l);
            }});
            g.addView(row);
            if (Nv147HsPure.K_PL.equals(kind)) {
                g.setVisibility(View.GONE);
                Nv120.IO.execute(new Runnable() { public void run() {
                    final boolean own = !Nv120.q(Nv147HsPure.OWN_PL_SQL, l.id).isEmpty();
                    if (own) NvUtil.MAIN.post(new Runnable() { public void run() { g.setVisibility(View.VISIBLE); } });
                }});
            }
        } catch (Throwable t) { Log.w(TAG, "row", t); }
    }

    // =================================================================== snapshot -> confirm -> delete
    static final class Snap { String kind, id, name; List<String> ids = new ArrayList<String>(); boolean yt; }

    static void prepare(final Activity a, final Nv120List.L l) {
        if (busy) return;
        Nv120.IO.execute(new Runnable() { public void run() {
            final Snap sn = new Snap();
            sn.kind = l.kind; sn.id = l.id;
            sn.name = Nv147HsPure.name(l.title, t("hs147_row"));
            try {
                List<Nv120.Row> rows = null;
                if (Nv147HsPure.K_LIKED.equals(l.kind)) rows = Nv120.likedRows();
                else if (Nv147HsPure.K_DL.equals(l.kind)) rows = Nv120.downloadedRows();
                else if (Nv147HsPure.K_PL.equals(l.kind) && l.id != null && !Nv120.q(Nv147HsPure.OWN_PL_SQL, l.id).isEmpty()) rows = Nv120.playlistRows(l.id);
                // liked / downloaded: distinct song ids; playlist: every entry (a song added twice counts twice)
                boolean pl = Nv147HsPure.K_PL.equals(l.kind);
                java.util.HashSet<String> seen = new java.util.HashSet<String>();
                if (rows != null) for (Nv120.Row r : rows) if (r.id != null && (pl || seen.add(r.id))) sn.ids.add(r.id);
                sn.yt = Nv147HsPure.K_LIKED.equals(l.kind) && Nv105.loggedIn(a.getApplicationContext());
            } catch (Throwable t) { Log.w(TAG, "snap", t); }
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (sn.ids.isEmpty()) { NvUtil.toast(t("hs147_empty")); return; }
                confirm(a, sn);
            }});
        }});
    }

    /** Themed like the NovarioN confirm sheets (Nv120Pl.confirm): title, body, notes, Batal + red "Ya, hapus". */
    static void confirm(final Activity a, final Snap sn) {
        Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(dp(a, 22), dp(a, 20), dp(a, 22), dp(a, 16));
        View handle = new View(a);
        handle.setBackground(Nv120.box(Nv120.alpha(th.fg, 0x55), dp(a, 3), 0, 0));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(a, 40), dp(a, 5)); hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = dp(a, 14);
        c.addView(handle, hl);
        final int red = Nv147HsPure.red(th.card | 0xFF000000, th.card | 0xFF000000);
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        Nv120.Ico ic = new Nv120.Ico(a, "trash", red);
        ic.setPadding(dp(a, 8), dp(a, 8), dp(a, 8), dp(a, 8));
        ic.setBackground(Nv120.box(Nv120.alpha(red, 0x22), dp(a, 20), 0, 0));
        head.addView(ic, new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
        TextView title = Nv120.tv(a, t("hs147_q"), 20f, th.fg, true);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 12);
        head.addView(title, tl);
        c.addView(head);
        TextView body = Nv120.tv(a, Nv147HsPure.body(t("hs147_body"), t("hs147_body1"), sn.ids.size(), sn.name), 16f, th.fg, false);
        body.setPadding(0, dp(a, 14), 0, 0);
        c.addView(body);
        for (String k : Nv147HsPure.noteKeys(sn.kind, sn.yt)) {
            TextView n = Nv120.tv(a, t(k), 13.5f, th.fg2, false);
            n.setPadding(0, dp(a, 8), 0, 0);
            c.addView(n);
        }
        LinearLayout btns = new LinearLayout(a);
        btns.setGravity(Gravity.END);
        final Dialog[] d = new Dialog[1];
        TextView no = Nv120Pl.pill(a, th, t("hs147_cancel"), false);
        TextView go = Nv120.tv(a, t("hs147_yes"), 15f, Nv120.on(red), true);
        go.setGravity(Gravity.CENTER);
        go.setPadding(dp(a, 20), dp(a, 11), dp(a, 20), dp(a, 11));
        go.setBackground(Nv120.box(red, dp(a, 24), 0, 0));
        btns.addView(no);
        LinearLayout.LayoutParams yl = new LinearLayout.LayoutParams(-2, -2); yl.leftMargin = dp(a, 10);
        btns.addView(go, yl);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(a, 20);
        c.addView(btns, bl);
        d[0] = Nv120Pl.sheet(a, th, c);
        no.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); } });
        go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); run(a, sn); } });
        d[0].show();
    }

    static void run(final Activity a, final Snap sn) {
        if (busy) return;
        busy = true;
        final Context app = a.getApplicationContext();
        Nv120.IO.execute(new Runnable() { public void run() {
            int n = 0;
            try {
                if (Nv147HsPure.K_LIKED.equals(sn.kind)) n = unlikeAll(app, sn.ids, sn.yt);
                else if (Nv147HsPure.K_DL.equals(sn.kind)) n = removeDownloads(app, sn.ids);
                else if (Nv147HsPure.K_PL.equals(sn.kind)) n = emptyPlaylist(sn.id);
            } catch (Throwable t) { Log.w(TAG, "run", t); n = -1; }
            busy = false;
            final int done = n;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (done < 0) { NvUtil.toast(t("hs147_fail")); return; }
                NvUtil.toast(Nv105T.f(Nv147HsPure.doneKey(done), done));
                refresh(a, sn);
            }});
        }});
    }

    /** Off main. Unlike in one transaction; YouTube likes removed afterwards (paced) when the YT Music login is active. */
    static int unlikeAll(Context app, List<String> ids, boolean yt) {
        final List<SongEntity> before = new ArrayList<SongEntity>();
        MusicDatabase db = Nv120.db();
        if (yt && db != null) {
            for (String id : ids) {
                try { Song s = db.getSongByIdBlocking(id); if (s != null && s.song.liked && !s.song.isLocal) before.add(s.song); } catch (Throwable ignored) {}
            }
        }
        String[] sql = new String[ids.size()];
        Object[][] args = new Object[ids.size()][];
        for (int i = 0; i < ids.size(); i++) { sql[i] = "UPDATE song SET liked = 0, likedDate = NULL WHERE id = ? AND liked = 1"; args[i] = new Object[]{ids.get(i)}; }
        if (sql.length > 0 && !Nv120.w(sql, args)) throw new RuntimeException("unlike write failed");
        if (!before.isEmpty()) {
            Thread th = new Thread(new Runnable() { public void run() {
                for (SongEntity e : before) {
                    // e is the pre-unlike entity (liked = true): toggleLike(true) launches YouTube.likeVideo(id, false); the
                    // returned copy is discarded (the DB is already updated above).
                    try { e.toggleLike(true); } catch (Throwable t) { Log.w(TAG, "yt unlike " + e.id, t); }
                    try { Thread.sleep(400); } catch (InterruptedException ie) { return; }
                }
            }}, "nv147-yt-unlike");
            th.setDaemon(true);
            th.start();
        }
        return ids.size();
    }

    /** Off main. Same path as the per-song "Hapus unduhan" + columns cleared for stale rows. */
    static int removeDownloads(Context app, List<String> ids) {
        for (String id : ids) {
            try { DownloadService.sendRemoveDownload(app, id); } catch (Throwable t) { Log.w(TAG, "rm dl " + id, t); }
        }
        String[] sql = new String[ids.size()];
        Object[][] args = new Object[ids.size()][];
        for (int i = 0; i < ids.size(); i++) { sql[i] = "UPDATE song SET isDownloaded = 0, dateDownload = NULL WHERE id = ?"; args[i] = new Object[]{ids.get(i)}; }
        if (sql.length > 0 && !Nv120.w(sql, args)) throw new RuntimeException("dl write failed");
        return ids.size();
    }

    /** Off main. Removes every song of the playlist; the playlist row, name and cover stay. */
    static int emptyPlaylist(String plId) {
        if (plId == null || Nv120.q(Nv147HsPure.OWN_PL_SQL, plId).isEmpty()) throw new RuntimeException("not own playlist");
        int n = Nv120.q("SELECT id FROM playlist_song_map WHERE playlistId = ?", plId).size();
        if (!Nv120.w1("DELETE FROM playlist_song_map WHERE playlistId = ?", plId)) throw new RuntimeException("pl write failed");
        Nv120.touch(plId);
        return n;
    }

    /** Main thread: reopen the page fresh (same pattern as the edit menu) + Playlist Kamu counts. */
    static void refresh(Activity a, Snap sn) {
        try {
            Nv120Pl.dismiss(Nv120Pl.pageDlg);
            if (Nv147HsPure.K_LIKED.equals(sn.kind)) Nv120Pl.openLiked(a);
            else if (Nv147HsPure.K_DL.equals(sn.kind)) Nv120Pl.openDownloaded(a);
            else if (Nv147HsPure.K_PL.equals(sn.kind)) Nv120Pl.openPlaylist(a, sn.id);
            Nv120Pl.refreshLib(a);
        } catch (Throwable t) { Log.w(TAG, "refresh", t); }
    }
}
