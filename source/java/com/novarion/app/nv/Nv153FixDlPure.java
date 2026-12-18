package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 1.23 r2 task 17 — pure rules for "what is a real download".
 *
 * Metrolist semantics (proved from the DAO SQL in work/ smali):
 *  - real in-app download  = song.isDownloaded = 1. Written ONLY by DownloadUtil's Media3 listener
 *    (onDownloadChanged state COMPLETED -> updateDownloadedInfo(id, true, now); STOPPED/FAILED/REMOVING and
 *    onDownloadRemoved -> (false, null)). Metrolist's own "Downloaded" queries all use "isDownloaded = 1".
 *  - fully cached by playback = isDownloaded = 0 AND dateDownload IS NOT NULL. Written by
 *    MusicService.markCachedIfFullyDownloaded (onMediaItemTransition / onPlaybackStateChanged: the song that
 *    just finished is fully in the PLAYER cache -> copy(dateDownload = now)). Metrolist's own cache query is
 *    "SELECT * FROM song WHERE dateDownload IS NOT NULL AND isDownloaded = 0".
 *  NovarioN's own Unduhan list (Nv120.downloadedRows) and Perpustakaan counter (Nv110Lib) used
 *  "isDownloaded = 1 OR dateDownload IS NOT NULL" -> every fully played song showed up as a download (bug 17).
 */
public final class Nv153FixDlPure {
    private Nv153FixDlPure() {}

    /** WHERE clause for the Unduhan list / counter (alias s). */
    public static final String DL_WHERE_S = "s.isDownloaded = 1";
    /** Same without alias. */
    public static final String DL_WHERE = "isDownloaded = 1";
    /** Fully cached by playback only (Metrolist's own cache definition), alias s. */
    public static final String CACHED_WHERE_S = "s.isDownloaded = 0 AND s.dateDownload IS NOT NULL AND (s.isLocal = 0 OR s.isLocal IS NULL)";

    /** Classification of one song row. */
    public static final int K_NONE = 0, K_DOWNLOAD = 1, K_CACHED = 2;

    public static int kind(boolean isDownloaded, boolean hasDateDownload) {
        if (isDownloaded) return K_DOWNLOAD;
        if (hasDateDownload) return K_CACHED;
        return K_NONE;
    }

    /**
     * Heal list: ids that Media3 reports COMPLETED (a real download whose audio is in the download cache)
     * but whose row says isDownloaded = 0 (e.g. song.db restored from a backup/merge while the Media3 index kept
     * the download). Those rows are set back to isDownloaded = 1 so a real download never disappears from Unduhan.
     * completed == null (index unknown) -> nothing healed.
     */
    public static List<String> heal(Collection<String> completed, Collection<String> rowsNotDownloaded) {
        List<String> out = new ArrayList<String>();
        if (completed == null || rowsNotDownloaded == null) return out;
        Set<String> done = new HashSet<String>(completed);
        Set<String> seen = new HashSet<String>();
        for (String id : rowsNotDownloaded) if (id != null && done.contains(id) && seen.add(id)) out.add(id);
        return out;
    }

    /** A cached song is listed as offline only when its whole length is known and in the player cache. */
    public static boolean cachedUsable(long contentLength, boolean wholeCached) {
        return contentLength > 0 && wholeCached;
    }

    /** Merge for the 'Tersedia offline' shelf: downloads first, then cached songs that are not downloads. */
    public static List<String> mergeOffline(List<String> downloads, List<String> cached) {
        List<String> out = new ArrayList<String>();
        Set<String> seen = new HashSet<String>();
        if (downloads != null) for (String id : downloads) if (id != null && seen.add(id)) out.add(id);
        if (cached != null) for (String id : cached) if (id != null && seen.add(id)) out.add(id);
        return out;
    }
}
