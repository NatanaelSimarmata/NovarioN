package com.novarion.app.nv;

import android.view.View;
import android.widget.FrameLayout;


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
