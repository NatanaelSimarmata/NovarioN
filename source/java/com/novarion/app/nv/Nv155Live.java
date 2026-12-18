package com.novarion.app.nv;

import android.media.MediaPlayer;
import android.util.Log;

/**
 * 1.23 r4 (vc23, fix build 4) worker "live" — item 1 (live DVR audio): diagnostics for the live/DVR player path.
 * logcat tag "Nv155Live": client, separate-audio master or muxed, served variant / audio group, what the platform player fetched
 * from the loopback proxy (master/video/audio playlists), MediaPlayer metrics state and the number of audio tracks it reports.
 * Logic in Nv155LivePure. No UI text (the r3 message live154_noaudio is reused).
 */
public final class Nv155Live {
    private Nv155Live() {}

    static final String TAG = "Nv155Live";
    /** Last diagnostic line (kept for a future "copy info" entry; logcat is the channel today). */
    public static volatile String last = "";

    /** Audio tracks the platform player reports (getTrackInfo), -1 unknown. Diagnostic only: muxed HLS reports 0 even with sound. */
    static int audioTracks(MediaPlayer mp) {
        try {
            if (mp == null) return -1;
            MediaPlayer.TrackInfo[] ti = mp.getTrackInfo();
            if (ti == null) return -1;
            int n = 0;
            for (MediaPlayer.TrackInfo t : ti) if (t != null && t.getTrackType() == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO) n++;
            return n;
        } catch (Throwable t) { return -1; }
    }

    static void log(String line) {
        last = line == null ? "" : line;
        try { Log.i(TAG, last); } catch (Throwable ignored) {}
    }
}
