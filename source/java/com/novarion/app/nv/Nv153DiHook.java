package com.novarion.app.nv;

import android.view.View;
import android.widget.FrameLayout;

/**
 * NovarioN 1.23 r2 (worker di) — public static hooks of the Dynamic Island for worker "dic" (tasks 21 / 22,
 * files Nv153DiCard* / Nv153DiFx*). dic registers its implementations from its own static initializer; this class
 * loads those classes by name the first time the island needs a hook, so no other file has to call dic.
 *
 *  - Lyr.map    : called by Nv137Di.tick before the expanded card gets the timed lyrics of the playing song
 *                 (return a different Nv121Lrc.Lyrics, e.g. translated / "Keduanya", or the same object).
 *  - Lyr.style  : called once for every card lyric view (Nv149DiLy, the 2-line animated line) when it is created
 *                 (live overlay AND the settings preview) and again on restyle(); dic applies animation / colour.
 *  - Wav.tap    : the card's waveform (Nv137DiView.cardWave, top-right of the expanded card, also in the
 *                 "Menempel di atas" panel) was tapped; return true when handled (e.g. opened the Detail / EQ /
 *                 Gaya suara panel inside the overlay). While Wav is null the waveform is not clickable (old behaviour:
 *                 a tap there collapses the card).
 *  - root()     : the live overlay root (a FrameLayout; null when the island is not on screen) to add a panel into.
 *  - keepOpen() : restart the "Ciutkan kartu 5 detik" timer (call while the user works in a dic panel).
 *  - restyle()  : re-run Lyr.style on the live card and refresh the island now.
 */
public final class Nv153DiHook {
    private Nv153DiHook() {}

    public interface Lyr {
        Nv121Lrc.Lyrics map(String songId, Nv121Lrc.Lyrics timed);
        void style(View lyricView, boolean preview);
    }

    public interface Wav { boolean tap(View waveform); }

    public static volatile Lyr lyr;
    public static volatile Wav wav;

    static volatile boolean loaded;

    /** Loads dic's classes once (their static blocks set lyr / wav). Missing classes = no hooks (old behaviour). */
    static void load() {
        if (loaded) return;
        loaded = true;
        for (String n : new String[]{"com.novarion.app.nv.Nv153DiCard", "com.novarion.app.nv.Nv153DiFx"}) {
            try { Class.forName(n); } catch (Throwable ignored) {}
        }
    }

    static Nv121Lrc.Lyrics map(String id, Nv121Lrc.Lyrics L) {
        load();
        Lyr h = lyr;
        if (h == null) return L;
        try { return h.map(id, L); } catch (Throwable t) { return L; }
    }

    static void style(View lyricView, boolean preview) {
        load();
        Lyr h = lyr;
        if (h == null || lyricView == null) return;
        try { h.style(lyricView, preview); } catch (Throwable ignored) {}
    }

    static boolean hasWave() { load(); return wav != null; }

    /** 257: close the waveform menu panel if open (card collapsed / island reshaped). */
    static void closePanel() {
        if (wav == null) return;
        try { Nv153DiFx.close(); } catch (Throwable ignored) {}
    }

    static boolean waveTap(View w) {
        Wav h = wav;
        if (h == null) return false;
        try { return h.tap(w); } catch (Throwable t) { return false; }
    }

    public static FrameLayout root() { return Nv137Di.win; }

    public static void keepOpen() { try { Nv137Di.touchedNow(); } catch (Throwable ignored) {} }

    public static void restyle() {
        try {
            Nv137DiView v = Nv137Di.win;
            if (v != null) style(v.lyr1, false);
            Nv137Di.kick(0);
        } catch (Throwable ignored) {}
    }
}
