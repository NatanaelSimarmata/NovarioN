package com.novarion.app.nv;

import android.graphics.Canvas;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN vc38 sin task 6b: "Crossfade" (Audio, default OFF, 0.5–3.0 s, 1.5 s when switched on).
 * Timeline is NOT changed: moments keep the vc37 offsets (Nv122.XF = 800 ms overlap, picture switches at its middle).
 * With Crossfade on, the audio fade between moment i-1 and i becomes an equal-power (sin/cos) crossfade of length D centred
 * on that switch point (offset(i) + XF/2). For D > XF the songs are decoded (D - XF)/2 further outside the moment
 * (outgoing plays a bit past its end, incoming starts a bit before its start; clamped to the song's own length / 0 s,
 * with 20 ms safety ramps). Off = Nv122.mix unchanged (vc37 linear 800 ms fades). Instrumental beds (Nv122Snd.addBeds)
 * and per-moment sound styles (Nv122Snd.process) are applied exactly as before.
 * Picture: the lyric of the two moments cross-dissolves over the same D window (Template list + Video lirik).
 * JSON: {"on":bool,"ms":int}.
 */
final class Nv138Xfade {
    static final int MIN = 500, MAX = 3000, DEF = 1500;

    static {
        Nv105T.p("xf138_t", "Crossfade", "Crossfade", "Fondu enchaîné", "Áttűnés", "クロスフェード", "交叉淡化");
        Nv105T.p("xf138_s", "Songs blend smoothly into each other at every change", "Lagu menyatu halus ke lagu berikutnya setiap pergantian",
                "Les titres se fondent en douceur à chaque changement", "A dalok minden váltásnál finoman egymásba úsznak",
                "曲の切り替わりでなめらかに重なります", "每次換歌時平順地融合到下一首");
        Nv105T.p("xf138_dec", ".", ",", ",", ",", ".", ".");   // decimal separator of the duration label
        Nv105T.p("xf138_len", "Duration: %s s", "Durasi: %s dtk", "Durée : %s s", "Időtartam: %s mp", "長さ: %s 秒", "長度：%s 秒");
    }

    boolean on;
    int ms = DEF;

    int ms() { return ms < MIN ? MIN : ms > MAX ? MAX : ms; }
    Nv138Xfade copy() { Nv138Xfade x = new Nv138Xfade(); x.on = on; x.ms = ms; return x; }
    static String key(Nv138Xfade x) { return x == null || !x.on ? "xf0" : "xf" + x.ms(); }
    static boolean active(Nv138Xfade x, List<Nv122.Clip> clips) { return x != null && x.on && clips != null && clips.size() >= 2; }

    // =================================================================== audio
    /** Drop-in for Nv122.mix(clips, capMs, cancel): identical when x is off. */
    static Nv121Audio.Pcm mix(List<Nv122.Clip> clips, long capMs, AtomicBoolean cancel, Nv138Xfade x) throws Exception {
        if (!active(x, clips)) return Nv122.mix(clips, capMs, cancel);
        final int RATE = Nv122.RATE;
        long totalMs = Math.min(capMs, Nv122.span(clips));
        int frames = Nv300MixPure.framesForMs(totalMs, RATE);
        // 300: akumulator short saturasi langsung di hasil, tanpa float penuh
        Nv121Audio.Pcm p = new Nv121Audio.Pcm();
        p.rate = RATE; p.ch = 2;
        p.data = new short[frames * 2];
        short[] acc = p.data;
        long D = x.ms(), half = D / 2, XF = Nv122.XF;
        long ext = Math.max(0, half - XF / 2);
        int edge = (int) (0.3 * RATE), safe = (int) (0.02 * RATE), xfF = (int) (XF * RATE / 1000L);
        int n = clips.size();
        for (int i = 0; i < n; i++) {
            if (cancel.get()) throw new InterruptedException("cancel");
            Nv122.Clip c = clips.get(i);
            float sp = Math.max(0.05f, c.snd.speed());
            boolean first = i == 0, last = i == n - 1;
            long preSrc = first ? 0 : Math.min(c.start, Math.round(ext * sp));
            long postSrc = last ? 0 : Math.round(ext * sp);
            int dur = c.durMs();
            if (dur > 0) postSrc = Math.max(0, Math.min(postSrc, dur - (c.start + c.len)));
            long preOut = Math.round(preSrc / sp), postOut = Math.round(postSrc / sp);
            short[] s = Nv122.seg(c.audio, c.start - preSrc, c.start + c.len + postSrc, cancel);
            s = Nv122Snd.process(s, c.snd, true, (preOut + c.out() + postOut) * RATE / 1000L);
            int len = s.length / 2;
            long off0 = Nv122.offset(clips, i) - preOut;           // timeline ms of the first decoded frame
            int off = (int) (off0 * RATE / 1000L);
            // fade-in window (timeline ms) — centred on this moment's switch point
            long inMid = Nv122.offset(clips, i) + XF / 2, outMid = last ? 0 : Nv122.offset(clips, i + 1) + XF / 2;
            int inA = (int) ((inMid - half) * RATE / 1000L) - off, inB = (int) ((inMid + half) * RATE / 1000L) - off;
            int outA = (int) ((outMid - half) * RATE / 1000L) - off, outB = (int) ((outMid + half) * RATE / 1000L) - off;
            int lastFade = !c.bed.on ? edge : xfF;   // last moment: vc37 tail (0.3 s, or 0.8 s into its own instrumental bed)
            for (int k = 0; k < len; k++) {
                int dst = off + k;
                if (dst < 0) continue;
                if (dst >= frames) break;
                float g = 1f;
                if (first) { if (k < edge) g = k / (float) edge; }
                else {
                    if (k < inA) g = 0f;
                    else if (k < inB) g = (float) Math.sin(0.5 * Math.PI * (k - inA) / (double) Math.max(1, inB - inA));
                    if (k < safe) g = Math.min(g, k / (float) safe);
                }
                if (last) { if (len - k < lastFade) g = Math.min(g, (len - k) / (float) lastFade); }
                else {
                    if (k >= outB) g = 0f;
                    else if (k >= outA) g = Math.min(g, (float) Math.cos(0.5 * Math.PI * (k - outA) / (double) Math.max(1, outB - outA)));
                    if (len - k < safe) g = Math.min(g, (len - k) / (float) safe);
                }
                if (g <= 0f) continue;
                Nv300MixPure.addSat(acc, 2 * dst, s[2 * k], g);
                Nv300MixPure.addSat(acc, 2 * dst + 1, s[2 * k + 1], g);
            }
        }
        Nv122Snd.addBeds(acc, frames, clips, cancel);   // unchanged instrumental-bed logic
        return p;
    }

    // =================================================================== picture: lyric cross-dissolve
    interface LyricDraw { void draw(Canvas c, Nv122.Clip cl, long songT); }

    static long songT(List<Nv122.Clip> clips, int j, long T) {
        Nv122.Clip cl = clips.get(j);
        return cl.songT(Math.max(0, T - Nv122.offset(clips, j)));
    }

    /** Index i (>= 1) of the switch whose dissolve window contains T, or -1. */
    static int window(Nv138Xfade x, List<Nv122.Clip> clips, long T) {
        if (!active(x, clips)) return -1;
        long half = x.ms() / 2;
        for (int i = 1; i < clips.size(); i++) {
            long mid = Nv122.offset(clips, i) + Nv122.XF / 2;
            if (T > mid - half && T < mid + half) return i;
        }
        return -1;
    }

    /** Draws the current lyric (cross-dissolved between two moments inside a Crossfade window, faded by the Gulir intro). */
    static void lyrics(Canvas c, Nv122LvR.St st, List<Nv122.Clip> clips, long T, LyricDraw d) {
        if (clips == null || clips.isEmpty()) return;
        int i = window(st.xf, clips, T);
        if (i > 0) {
            long half = st.xf.ms() / 2, mid = Nv122.offset(clips, i) + Nv122.XF / 2;
            float u = Nv138Gulir.ss((T - (mid - half)) / (float) (2 * half));
            alpha(c, 1 - u, clips.get(i - 1), songT(clips, i - 1, T), d);
            alpha(c, u, clips.get(i), songT(clips, i, T), d);
            return;
        }
        int k = Math.max(0, Nv122.clipAt(clips, T));
        alpha(c, Nv138Gulir.lyricAlpha(st.gul, clips, T), clips.get(k), songT(clips, k, T), d);
    }

    static void alpha(Canvas c, float a, Nv122.Clip cl, long songT, LyricDraw d) {
        if (a <= 0.004f) return;
        if (a >= 0.996f) { d.draw(c, cl, songT); return; }
        int sv = c.saveLayerAlpha(null, Math.round(255 * a));
        try { d.draw(c, cl, songT); } finally { c.restoreToCount(sv); }
    }
}
