package com.novarion.app.nv;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.media3.exoplayer.ExoPlayerImpl;

/**
 * NovarioN 1.09 vc46 (worker di) — ✦ AI on the expanded Dynamic Island card.
 * Opens the AI panel immediately OVER the app the user is in: a transparent, recents-less activity in its own empty task
 * (Nv146DiAct) that shows only the AI sheet (voice starts at once). NovarioN's own UI is never brought to the front.
 * Android only lets a foreground app use the mic, which is why a (transparent) activity is needed instead of the overlay.
 * Music pauses here (as the 1.05 island flow did) and resumes when the panel closes, unless a command changed playback.
 * Guests: same transparent panel, showing the themed "Tautkan dengan Google" card (Nv137Guest) instead of the AI.
 */
public final class Nv146Di {
    private Nv146Di() {}

    static final String TAG = "Nv146Di";
    static volatile long lastLaunch;

    /** true = panel launched (caller removes the island window). false = could not launch (caller keeps old behaviour). */
    public static boolean ai(Context c) {
        if (c == null) return false;
        long now = android.os.SystemClock.uptimeMillis();
        if (now - lastLaunch < 800) return true;   // double tap on ✦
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
            // 1.10 vc47: the AI panel as an overlay window right over the current app (no Activity -> NovarioN never shows)
            try { if (Nv147Di.openAi(c)) { lastLaunch = now; return true; } } catch (Throwable t) { Log.w(TAG, "147 overlay", t); }
        } else {
            Nv142AiVoice.musicWasPlaying = false;   // guests: music keeps playing, nothing to resume
            try { if (Nv147Di.openGuest(c)) { lastLaunch = now; return true; } } catch (Throwable t) { Log.w(TAG, "147 guest", t); }
        }
        // last resort (overlay window could not be added): the 1.09 vc46 transparent activity, then the 1.05 flow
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
            try { return Nv142AiVoice.fromIsland(c); } catch (Throwable t2) { return false; }   // 1.05 fallback: AI inside NovarioN
        }
    }
}
