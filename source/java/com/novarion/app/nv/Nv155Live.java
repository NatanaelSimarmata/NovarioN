package com.novarion.app.nv;

import android.media.MediaPlayer;
import android.util.Log;


public final class Nv155Live {
    private Nv155Live() {}

    static final String TAG = "Nv155Live";

    public static volatile String last = "";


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
