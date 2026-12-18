package com.novarion.app.nv;

import android.media.MediaPlayer;
import android.os.PersistableBundle;
import android.util.Log;

/**
 * 1.23 r3 (vc23, fix build 3) worker "live" — item 1 (live DVR audio): strings + the MediaPlayer metrics probe used by the
 * audio watchdog in Nv140PlEngine. Logic in Nv154LivePure.
 */
public final class Nv154Live {
    private Nv154Live() {}

    static final String TAG = "Nv154Live";

    static {
        try {
            Nv105T.p("live154_noaudio", "No sound behind live on this phone — back to LIVE",
                    "Suara tidak keluar saat live dimundurkan di HP ini — kembali ke LIVE",
                    "Pas de son en arrière dans ce direct sur ce téléphone — retour au DIRECT",
                    "Ezen a telefonon visszatekerve nincs hang — vissza az élőhöz",
                    "このスマホでは巻き戻し中に音が出ません — ライブに戻ります",
                    "呢部手機倒帶直播時冇聲 — 返回直播");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }

    /** 1 audio decoder running, 0 video decoder but no audio decoder, -1 unknown (API < 26 / no metrics / error). */
    static int audioState(MediaPlayer mp) {
        try {
            if (mp == null || android.os.Build.VERSION.SDK_INT < 26) return -1;
            PersistableBundle b = mp.getMetrics();
            if (b == null) return -1;
            int s = Nv154LivePure.audioState(b.getString(MediaPlayer.MetricsConstants.MIME_TYPE_AUDIO),
                    b.getString(MediaPlayer.MetricsConstants.CODEC_AUDIO),
                    b.getString(MediaPlayer.MetricsConstants.MIME_TYPE_VIDEO),
                    b.getString(MediaPlayer.MetricsConstants.CODEC_VIDEO));
            Log.i(TAG, "metrics audio=" + b.getString(MediaPlayer.MetricsConstants.MIME_TYPE_AUDIO) + "/" + b.getString(MediaPlayer.MetricsConstants.CODEC_AUDIO)
                    + " video=" + b.getString(MediaPlayer.MetricsConstants.MIME_TYPE_VIDEO) + " -> " + s);
            return s;
        } catch (Throwable t) { Log.w(TAG, "metrics", t); return -1; }
    }
}
