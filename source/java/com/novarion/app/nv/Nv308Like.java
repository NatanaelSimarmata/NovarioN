package com.novarion.app.nv;

import android.util.Log;
import androidx.media3.common.MediaItem;
import com.metrolist.music.db.MusicDatabase;
import com.metrolist.music.db.entities.Song;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.MusicService;

/**
 * 308 (Nova 2026-12-17 13:12): lagu Lossless tidak bisa disukai.
 * Lihat Nv308Pure untuk akar terbukti. Perbaikan: pastikan baris lagu ada
 * di DB (pola ensure-insert yang sama dengan Nv120Song.like /
 * Nv252Sel.likeAllSync), lalu delegasikan ke MusicService.toggleLike()
 * yang lama — jadi notifikasi, widget, SyncUtils (sinkron YouTube),
 * AutoDownloadOnLike, Favorit/Lagu yang Disukai (liked=1) dan sinkron
 * Firestore (likedParts membaca baris liked) persis seperti lagu biasa.
 * Tidak ada jalur like kedua dan tidak ada penulisan liked langsung di sini.
 * Kelas + metode public: dipanggil dari paket nv lain / hook smali lama
 * (Nv160Pl.noteItem). Tidak pernah melempar.
 */
public final class Nv308Like {
    private Nv308Like() {}
    static final String TAG = "Nv308Like";

    /** Hasil toggle untuk membalik hati optimistis bila gagal. */
    public interface Cb { void done(boolean ok); }

    private static volatile String ensuredId;

    /**
     * Hati pemutar (overlay Kartu/Piringan/Clasic/landscape). Baris ada ->
     * toggleLike lama langsung (perilaku lagu biasa tidak berubah sama
     * sekali, tanpa lompat thread). Baris belum ada (kasus 308) -> insert di
     * thread IO, tunggu flow currentSong memuat baris itu, baru delegasi;
     * lagu sudah berganti / insert gagal -> cb(false), tidak menyukai lagu
     * yang salah dan tidak diam-diam mengklaim berhasil.
     */
    public static void toggle(final MediaMetadata md, final MusicService s, final Cb cb) {
        try {
            if (s == null) { if (cb != null) cb.done(false); return; }
            if (md == null || md.id == null || md.id.length() == 0) {
                s.toggleLike();
                if (cb != null) cb.done(true);
                return;
            }
            // Cek cepat di thread pemanggil hanya membaca flow yang sudah ada:
            // currentSong memuat lagu ini -> baris pasti ada -> jalur lama.
            if (md.id.equals(flowSongId(s))) {
                s.toggleLike();
                if (cb != null) cb.done(true);
                return;
            }
            Nv120.IO.execute(new Runnable() { public void run() {
                boolean ok = false;
                try {
                    MusicDatabase db = Nv120.db();
                    Song row = db == null ? null : db.getSongByIdBlocking(md.id);
                    if (Nv308Pure.needInsert(row != null)) {
                        if (db != null) {
                            try { db.insert(md, Nv119Menu.SAME); }
                            catch (Throwable t) { Log.w(TAG, "insert " + md.id, t); }
                            row = db.getSongByIdBlocking(md.id);
                        }
                    }
                    if (row != null && row.song != null) {
                        // Room flow currentSong re-emit async sesudah insert;
                        // tunggu sampai memuat baris lagu ini (maks ~2 dtk).
                        long end = System.currentTimeMillis() + 2000;
                        while (!md.id.equals(flowSongId(s))
                                && System.currentTimeMillis() < end) Thread.sleep(25);
                        if (Nv308Pure.canDelegate(md.id, currentId(s), flowSongId(s))) {
                            NvUtil.MAIN.post(new Runnable() { public void run() {
                                try { s.toggleLike(); } catch (Throwable t) { Log.w(TAG, "toggle", t); }
                            } });
                            ok = true;
                        } else {
                            Log.w(TAG, "delegate ditahan id=" + md.id
                                    + " current=" + currentId(s) + " flow=" + flowSongId(s));
                        }
                    }
                } catch (Throwable t) { Log.w(TAG, "toggle " + md.id, t); }
                final boolean done = ok;
                if (cb != null) NvUtil.MAIN.post(new Runnable() { public void run() { cb.done(done); } });
            } });
        } catch (Throwable t) {
            Log.w(TAG, "toggle", t);
            if (cb != null) cb.done(false);
        }
    }

    /**
     * Lagu lokal/server (nvl:, termasuk lossless ALAC/APE/WV/DSF dan
     * WebDAV/SMB/SAF) mulai diputar -> buat baris DB-nya sekali, supaya
     * semua permukaan suka (hati pemutar, notifikasi, widget) dan keadaan
     * liked sejak awal benar, bukan hanya hati overlay. Lagu streaming
     * tidak disentuh di sini (Nv308Pure.ensureOnPlay). Dipanggil dari hook
     * transisi yang sudah ada (Nv160Pl.noteItem); thread IO, tidak melempar.
     */
    public static void ensureOnPlay(final MediaItem item) {
        try {
            if (item == null || !Nv308Pure.ensureOnPlay(item.mediaId)) return;
            if (item.mediaId.equals(ensuredId)) return;
            ensuredId = item.mediaId;
            final MediaMetadata md =
                    com.metrolist.music.extensions.MediaItemExtKt.getMetadata(item);
            if (md == null || md.id == null) return;
            Nv120.IO.execute(new Runnable() { public void run() {
                try {
                    MusicDatabase db = Nv120.db();
                    if (db != null && db.getSongByIdBlocking(md.id) == null) {
                        db.insert(md, Nv119Menu.SAME);
                        Log.i(TAG, "baris lagu lokal dibuat: " + md.id);
                    }
                } catch (Throwable t) { Log.w(TAG, "ensure " + md.id, t); }
            } });
        } catch (Throwable t) { Log.w(TAG, "ensureOnPlay", t); }
    }

    static String flowSongId(MusicService s) {
        try {
            Object v = s.currentSong.getValue();
            if (v instanceof Song && ((Song) v).song != null) return ((Song) v).song.id;
        } catch (Throwable ignored) {}
        return null;
    }

    static String currentId(MusicService s) {
        try {
            Object v = s.currentMediaMetadata.getValue();
            if (v instanceof MediaMetadata) return ((MediaMetadata) v).id;
        } catch (Throwable ignored) {}
        return null;
    }
}
