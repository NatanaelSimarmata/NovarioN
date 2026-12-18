package com.novarion.app.nv;

import android.util.Log;
import androidx.media3.common.MediaItem;

/**
 * NovarioN 1.23 r9 (worker pl) — badge identity hook (r8 item 5 Nt).
 *
 * patch160_pl.py prepends noteItem() to MusicService.onMediaItemTransition, which fires for EVERY
 * queue/source (home, library, playlist, search results, radio…), so Nv152Aq.curId tracks the song
 * that is actually playing even when the resolver hooks never register Nv152Aq's listener (Medium
 * tier, downloaded songs, below-Ultra outer()). The badge itself no longer depends on curId (see
 * Nv160PlPure / Nv158Pl.read), but Kualitas audio (Nv152Aq.badge/detail) and bit-exact state do, so
 * they stop showing the previous song / nothing for search-result playback too.
 *
 * Public because patched smali (another package) calls it. Never throws into the service.
 */
public final class Nv160Pl {
    private Nv160Pl() {}

    /** MusicService.onMediaItemTransition hook: item = the item that just became current (may be null). */
    public static void noteItem(MediaItem item) {
        try {
            if (item == null || item.mediaId == null || item.mediaId.length() == 0) return;
            boolean changed = !item.mediaId.equals(Nv152Aq.curId);
            Nv152Aq.curId = item.mediaId;
            Nv152Aq.ensureListener();          // register/re-register on the current player instance
            if (changed) Nv152Aq.refreshCurrent();   // bit-exact + Kualitas audio listeners follow the song
            Nv308Like.ensureOnPlay(item);   // 308: baris DB lagu lokal/server (nvl:) agar bisa disukai
        } catch (Throwable t) { Log.w("Nv160Pl", "noteItem", t); }
    }
}
