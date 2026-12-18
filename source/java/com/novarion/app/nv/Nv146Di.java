package com.novarion.app.nv;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.media3.exoplayer.ExoPlayerImpl;


public final class Nv146Di {
    private Nv146Di() {}

    static final String TAG = "Nv146Di";
    static volatile long lastLaunch;


    public static boolean ai(Context c) {
        if (c == null) return false;
        long now = android.os.SystemClock.uptimeMillis();
        if (now - lastLaunch < 800) return true;
        boolean guest = false;
        try { guest = Nv137Guest.isGuest(); } catch (Throwable ignored) {}
        if (!guest) {
            boolean was = false;
            try {
                ExoPlayerImpl p = Nv119Menu.player();
                was = p != null && p.getPlayWhenReady();
                if (was) p.pause();
            } catch (Throwable t) { Log.w(TAG, "pause", t); }
            Nv142AiVoice.musicWasPlaying = was;

            try { if (Nv147Di.openAi(c)) { lastLaunch = now; return true; } } catch (Throwable t) { Log.w(TAG, "147 overlay", t); }
        } else {
            Nv142AiVoice.musicWasPlaying = false;
            try { if (Nv147Di.openGuest(c)) { lastLaunch = now; return true; } } catch (Throwable t) { Log.w(TAG, "147 guest", t); }
        }

        try {
            Intent i = new Intent(c, Nv146DiAct.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
            c.startActivity(i);
            lastLaunch = now;
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "launch panel", t);
            if (guest) return false;
            try { Nv142AiVoice.resumeMusic(); } catch (Throwable ignored) {}
            try { return Nv142AiVoice.fromIsland(c); } catch (Throwable t2) { return false; }
        }
    }
}
