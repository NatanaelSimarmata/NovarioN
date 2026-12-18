package com.novarion.app.nv;

import android.util.Log;
import androidx.media3.common.MediaItem;
import com.metrolist.music.db.MusicDatabase;
import com.metrolist.music.db.entities.Song;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.MusicService;


public final class Nv308Like {
    private Nv308Like() {}
    static final String TAG = "Nv308Like";


    public interface Cb { void done(boolean ok); }

    private static volatile String ensuredId;


    public static void toggle(final MediaMetadata md, final MusicService s, final Cb cb) {
        try {
            if (s == null) { if (cb != null) cb.done(false); return; }
            if (md == null || md.id == null || md.id.length() == 0) {
                s.toggleLike();
                if (cb != null) cb.done(true);
                return;
            }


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
