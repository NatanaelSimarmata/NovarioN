package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * NovarioN 1.23 r16 DATA SAFETY (worker A): Android side of Nv167DataPure.
 *  - snapshot(): timestamped copy of song.db (filesDir/nv167-snapshots, newest 3 kept) taken
 *    BEFORE any account reset/switch and before a Cadangkan restore overwrites the db.
 *  - libraryCounts()/libraryEmpty(): local likes + own playlists, for the force-merge
 *    recovery path. Unknown (query failed) is never reported as empty.
 *  - toast(): short Indonesian-first status lines for account switch / merge results.
 * All entry points are public and never throw.
 */
public final class Nv167Data {
    private Nv167Data() {}

    static final String TAG = "Nv167Data";

    static {
        try {
            Nv105T.p("data167_restored", "Data restored: %d favourites, %d playlists, %d artists",
                    "Data dipulihkan: %d favorit, %d playlist, %d artis",
                    "Données restaurées : %d favoris, %d playlists, %d artistes",
                    "Adatok visszaállítva: %d kedvenc, %d lejátszási lista, %d előadó",
                    "データを復元しました:お気に入り %d 件、プレイリスト %d 件、アーティスト %d 件",
                    "已還原資料:%d 首最愛、%d 個播放清單、%d 位歌手");
            Nv105T.p("data167_empty", "No data found on the server yet. Data on this phone was not deleted; it will retry automatically.",
                    "Data di server belum terbaca/kosong. Data di HP ini tidak dihapus, akan dicoba lagi otomatis.",
                    "Aucune donnée trouvée sur le serveur pour le moment. Les données de ce téléphone n'ont pas été supprimées ; nouvel essai automatique.",
                    "A szerveren még nem található adat. A telefon adatai nem törlődtek; automatikusan újrapróbálja.",
                    "サーバーにデータが見つかりません。このスマホのデータは削除されていません。自動で再試行します。",
                    "伺服器暫時未有資料。呢部手機嘅資料冇被刪除,會自動再試。");
            Nv105T.p("data167_abort", "Couldn't read your data from the server. The account on this phone was not changed. Try again when online.",
                    "Gagal membaca data dari server. Akun di HP ini tidak diubah. Coba lagi saat online.",
                    "Impossible de lire vos données depuis le serveur. Le compte de ce téléphone n'a pas été modifié. Réessayez en ligne.",
                    "Nem sikerült beolvasni az adatokat a szerverről. A telefon fiókja nem változott. Próbáld újra online.",
                    "サーバーからデータを読み取れませんでした。このスマホのアカウントは変更されていません。オンラインで再試行してください。",
                    "讀唔到伺服器嘅資料。呢部手機嘅帳戶冇被更改。請連線後再試。");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }

    /** Snapshot song.db before a reset/switch/restore. Best effort; returns true when copied. */
    public static boolean snapshot(Context c, String why) {
        invalidateLibraryCache();   // r17-perf: a wipe/switch/restore follows; force-check must re-read the library
        try {
            Context ctx = c != null ? c : NvCtx.ctx();
            if (ctx == null) return false;
            // flush the WAL into the main file first so the copy is complete (best effort)
            try { Nv120.w1("PRAGMA wal_checkpoint(FULL)"); } catch (Throwable ignored) {}
            File db = ctx.getDatabasePath("song.db");
            File dir = new File(ctx.getFilesDir(), "nv167-snapshots");
            String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.ROOT).format(new Date());
            File f = Nv167DataPure.copySnapshot(db, dir, stamp, why, Nv167DataPure.SNAP_KEEP);
            Log.i(TAG, "snapshot " + why + " -> " + (f == null ? "none (no song.db)" : f.getName() + " " + f.length() + "B"));
            return f != null;
        } catch (Throwable t) {
            Log.w(TAG, "snapshot " + why, t);
            return false;
        }
    }

    // r17-perf: last time the library was SEEN non-empty in this process. The
    // r16 force-check ran a DB open + COUNT scans on every foreground for
    // every merged Google user; a known-non-empty library may skip that query
    // for Nv168PerfPure.NONEMPTY_CACHE_MS. An empty/unknown result is never
    // cached, and snapshot()/forgetSync() (every wipe/switch/restore path)
    // invalidate, so recovery checks are always fresh when they matter.
    static volatile long lastNonEmptyAt;

    public static void invalidateLibraryCache() { lastNonEmptyAt = 0; }

    static void noteCounts(int likes, int playlists) {
        lastNonEmptyAt = (likes > 0 || playlists > 0) ? System.currentTimeMillis() : 0;
    }

    /** [likes, ownPlaylists], or null when unknown (query failed). Off the main thread. */
    public static int[] libraryCounts() {
        try {
            List<String[]> r = Nv120.q("SELECT (SELECT COUNT(*) FROM song WHERE liked = 1), "
                    + "(SELECT COUNT(*) FROM playlist WHERE browseId IS NULL AND isEditable = 1 "
                    + "AND id NOT LIKE 'LP\\_%' ESCAPE '\\')");
            if (r.isEmpty() || r.get(0).length < 2) return null;
            int[] c = new int[]{Integer.parseInt(r.get(0)[0]), Integer.parseInt(r.get(0)[1])};
            noteCounts(c[0], c[1]);
            return c;
        } catch (Throwable t) {
            Log.w(TAG, "libraryCounts", t);
            return null;
        }
    }

    /** True only when the local library is known to have no likes and no own
     *  playlists. FRESH query (EXISTS probes stop at the first match instead
     *  of COUNT(*) scans); used by the upload guard and applyFetched, where
     *  the answer must never be cached. Unknown is never empty. */
    public static boolean libraryEmpty() {
        try {
            List<String[]> r = Nv120.q("SELECT EXISTS(SELECT 1 FROM song WHERE liked = 1), "
                    + "EXISTS(SELECT 1 FROM playlist WHERE browseId IS NULL AND isEditable = 1 "
                    + "AND id NOT LIKE 'LP\\_%' ESCAPE '\\')");
            Boolean empty = (r.isEmpty() || r.get(0).length < 2) ? null
                    : Nv168PerfPure.emptyFromExists(r.get(0)[0], r.get(0)[1]);
            if (empty == null) { lastNonEmptyAt = 0; return false; }
            lastNonEmptyAt = empty.booleanValue() ? 0 : System.currentTimeMillis();
            return empty.booleanValue();
        } catch (Throwable t) {
            Log.w(TAG, "libraryEmpty", t);
            lastNonEmptyAt = 0;
            return false;
        }
    }

    /** Force re-merge check (mergeIfNeeded, every foreground): same answer as
     *  libraryEmpty(), but a library seen non-empty within the cache window
     *  skips the DB query entirely. Empty is never cached. */
    public static boolean libraryEmptyForForce() {
        if (Nv168PerfPure.skipLibraryCheck(System.currentTimeMillis(), lastNonEmptyAt)) return false;
        return libraryEmpty();
    }

    public static void toast(final String msg) {
        try {
            NvUtil.MAIN.post(new Runnable() { public void run() {
                try {
                    Context c = NvCtx.ctx();
                    if (c != null) Toast.makeText(c.getApplicationContext(), msg, Toast.LENGTH_LONG).show();
                } catch (Throwable ignored) {}
            } });
        } catch (Throwable ignored) {}
    }

    public static void toastRestored(int favourites, int playlists, int artists) {
        try { toast(Nv105T.f("data167_restored", favourites, playlists, artists)); }
        catch (Throwable ignored) { toast("Data dipulihkan: " + favourites + " favorit, " + playlists + " playlist, " + artists + " artis"); }
    }
}
