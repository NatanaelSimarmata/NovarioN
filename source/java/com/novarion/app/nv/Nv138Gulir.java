package com.novarion.app.nv;

import java.util.List;


final class Nv138Gulir {
    static final long A1 = 1300, HOLD = 2000, END = 2900, LF0 = 2600, LF1 = 3100;

    static {
        Nv105T.p("gl138_t", "Spotify scroll", "Gulir Spotify", "Défilement Spotify", "Spotify-görgetés", "Spotify スクロール", "Spotify 捲動");
        Nv105T.p("gl138_s", "At the start the list scrolls slowly from the last songs, pauses, then scrolls up and stops on the first song",
                "Di awal daftar bergulir pelan dari lagu terakhir, berhenti sebentar, lalu bergulir ke atas dan berhenti di lagu pertama",
                "Au début la liste défile lentement depuis les derniers titres, s'arrête, puis remonte jusqu'au premier titre",
                "Az elején a lista lassan görget az utolsó dalokról, megáll, majd felfelé görget és az első dalnál áll meg",
                "最初にリストが最後の曲からゆっくりスクロールし、少し止まってから上へ戻り最初の曲で止まります",
                "開頭清單從最後幾首慢慢捲動，稍停後往上捲並停在第一首");
    }

    boolean on;

    Nv138Gulir copy() { Nv138Gulir g = new Nv138Gulir(); g.on = on; return g; }

    static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    static float ss(float x) { x = clamp(x); return x * x * (3 - 2 * x); }
    static float sine(float x) { x = clamp(x); return (float) (0.5 - 0.5 * Math.cos(Math.PI * x)); }
    static float outCubic(float x) { x = clamp(x); float y = 1 - x; return 1 - y * y * y; }

    static long end(List<Nv122.Clip> clips) {
        if (clips.size() < 2) return 0;
        return Math.min(END, Math.max(0, Nv122.offset(clips, 1) - 200));
    }

    static boolean intro(Nv138Gulir g, List<Nv122.Clip> clips, long T) { return g != null && g.on && clips.size() >= 2 && T < end(clips); }


    static float pos(Nv138Gulir g, List<Nv122.Clip> clips, long T, long scroll) {
        int k = Math.max(0, Nv122.clipAt(clips, T));
        long dt = T - Nv122.offset(clips, k);
        float p = k;
        if (k > 0 && dt < scroll) p = k - 1 + ss(dt / (float) scroll);
        if (!intro(g, clips, T)) return p;
        int n = clips.size();
        float sc = end(clips) / (float) END;
        float a1 = A1 * sc, hold = HOLD * sc, e = END * sc;
        float p0 = n - 1, p1 = p0 - Math.min(1f, 0.4f * (n - 1));
        if (T < a1) return p0 + (p1 - p0) * sine(T / a1);
        if (T < hold) return p1;
        float x = (T - hold) / (e - hold);
        float q = outCubic(0.3f * ss(x) + 0.7f * x);
        return p1 * (1 - q);
    }


    static float lyricAlpha(Nv138Gulir g, List<Nv122.Clip> clips, long T) {
        if (g == null || !g.on || clips.size() < 2) return 1f;
        float sc = end(clips) / (float) END;
        float f0 = LF0 * sc, f1 = LF1 * sc;
        if (T >= f1) return 1f;
        if (T <= f0) return 0f;
        return ss((T - f0) / (f1 - f0));
    }
}
