package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.Canvas;

/**
 * NovarioN 1.23 (C23–C27): shared CONTRACT between the Video editor integration (worker vt) and the
 * built-in template renderers (workers vt / r2). Coordinator-owned: do not change fields' meaning; you may ADD fields
 * (tell the coordinator in your notes).
 *
 * Every renderer is a plain class with a no-arg constructor implementing {@link R}; one instance per surface
 * (preview / export), not thread-safe, may cache bitmaps internally (must recycle them in {@link R#release()}).
 * draw() paints the WHOLE frame (background included) for video time {@code in.t}; it must never throw
 * (catch internally) and must be deterministic for a given In (export renders frames out of order is NOT required,
 * frames come in increasing t, but preview may seek back).
 */
public final class Nv152Tpl {
    private Nv152Tpl() {}

    // template ids (saved in the project). "std" and "spot" are the existing Standar / Gaya Spotify.
    public static final String STD = "std", SPOT = "spot";
    public static final String YY = "yy";       // C23 Yin-Yang Split, 1:1
    public static final String PROF = "prof";   // C24 Profil (Instagram profile list), 16:9
    public static final String KAR = "kar";     // C25 Lirik Karakter, 16:9
    public static final String RAIN = "rain";   // C26 Hujan Sinematik, 16:9
    public static final String CODE = "code";   // C27 Kode (code editor), 9:16
    public static final String CD = "cd";       // r7-tmpl item 16: CD Berputar & Refleksi Air (mashup), 16:9
    public static final String VIZ = "viz";     // r7-viz item 20: Audio Visualizer & Siluet Gelap, 9:16
    public static final String KORAN = "koran"; // r30: Lirik Multi-UI & Koran Editorial 3D, 1:1

    /** Per-frame input, filled by the editor (vt) for preview and export. Fields may be null/empty: renderers must cope. */
    public static final class In {
        public int W, H;                 // frame size px
        public long t, dur;              // video time and total duration, ms
        public float scale = 1f;         // W / reference width (1080 for 1:1 & 9:16 short side, 1920 for 16:9) — size UI with it

        // current song (part) and its window in video time
        public int part, parts;
        public long partStart, partEnd;
        public long[] partStarts, partEnds;   // r7-tmpl: switch windows of ALL parts (CD opening/swap/spin)
        public String title = "", artist = "";

        // all parts (for Profil: slot list) — same index as part
        public String[] names;           // per part: account name (default artist, user-editable)
        public String[] titles;          // per part: song title
        public Bitmap[] avatars;         // per part: circular-slot image (default song cover; user photo/clip frame)

        // synced lyrics of the CURRENT part, times in VIDEO ms (already offset by the part start). null = no lyrics
        public String[] lines;
        public long[] ls, le;            // line start / end
        public String[][] words;         // optional word split per line (null = renderer splits on spaces)
        public long[][] ws, we;          // optional word start/end per line (null = spread evenly across the line)
        public boolean vocal = true;     // false when no lyric line is active / instrumental (e.g. drop)

        // rhythm (from Smart AutoMix analysis when available; null -> renderer uses fallback 120 BPM from partStart)
        public long[] beats;             // beat times, video ms, ascending
        public float energy;             // 0..1 loudness now (0 if unknown)
        public float bpm;                // 0 if unknown
        // r7-viz item 20: real precomputed spectrum at t (Nv158VizPure.BANDS values 0..1) + bass/hit/level;
        // spec null = analysis not ready yet (renderer falls back to a beat-driven synthetic spectrum)
        public float[] spec;
        public float bass, hit, level;

        // media chosen by the user (current frames; video clips already decoded to a Bitmap for time t by vt)
        public Bitmap[] a;               // series A: left side (YY) / background (KAR, RAIN) / CD intro insert photos (r7-tmpl)
        public Bitmap[] b;               // series B: right side (YY)
        public Bitmap fg;                // foreground PNG (RAIN optional blur layer) / character PNG (KAR)
        public Bitmap cover;             // cover of the current song

        // texts + options
        public String text = "";         // closing text (YY), credit override, etc.
        public String watermark = "";    // empty = off
        public String file = "";         // CODE: file name override (empty = auto from title)
        public String[] code;            // CODE: per-line code override aligned with lines[] (null / null entry = automatic) — added by vt
        public int accent = 0xFFE53935;  // KAR karaoke fill / accents
        public int styleA, styleB;       // YY per-side colour style: 0 none, 1 B&W high-contrast, 2 warm tint, 3 cool tint, 4 red tint
        public int lang;                 // CODE: 0 TypeScript, 1 JavaScript
        public long seed;                // random seed (stable per project)
        // 1.23 r2 fix build (worker tpl, ADDED): RAIN background colour (Latar = colour only); CODE editor effects Kilau / Pecah strength
        public int bg = 0xFF33424E;      // RAIN: background colour (alpha 0 = default)
        // r8-tmpl (Nova 12:27 + item 8): shared lyric settings, neutral defaults = template look.
        // lyrFont -1 = template font, 0..6 = Nv122Font; lyrCol 0 = template colour;
        // lyrSize = scale (1 = default); lyrY = vertical offset as fraction of H (0 = default).
        public boolean lyrOn = true;
        public int lyrFont = -1, lyrCol = 0;
        public float lyrSize = 1f, lyrY = 0f;
        public float vizBg = 0.75f, vizSil = 1f;   // r8-tmpl item 8: bg brightness / silhouette size
        public float glow, shatter;      // CODE: editor effect strengths 0..1 (0 = off)

        /** Effect toggles (all user-switchable; template decides its defaults via {@link R#defaults()}). */
        public boolean fx(int bit) { return (fx & (1L << bit)) != 0; }
        public long fx;
    }

    // effect bits (shared names; each template uses the ones it needs)
    public static final int FX_ZOOM = 0, FX_SHAKE = 1, FX_FLASH = 2;            // YY
    public static final int FX_BLUR = 3, FX_LEAK = 4, FX_BADGE = 5;             // PROF (motion blur on whip, light leak, blue check)
    public static final int FX_RIM = 6, FX_ICON = 7;                            // KAR (rim light, two-dot icon)
    public static final int FX_RAIN = 8, FX_BLOOM = 9, FX_SWAY = 10, FX_DOF = 11; // RAIN
    public static final int FX_POPUP = 12, FX_WARN = 13, FX_STATUS = 14, FX_TILT = 15, FX_TERM = 16; // CODE
    public static final int FX_FADE = 17;                                       // fade in/out from black (KAR, RAIN)
    public static final int FX_CD_WATER = 18, FX_CD_GLOW = 19, FX_CD_GLITCH = 20, FX_CD_OPEN = 21, FX_CD_SWAP = 22;   // r7-tmpl CD
    public static final int FX_VIZ_PART = 23, FX_VIZ_FOG = 24, FX_VIZ_PULSE = 25, FX_VIZ_SWEEP = 26, FX_VIZ_LYR = 28;   // r7-viz (27 unused)
    public static final int FX_KORAN_WHIP = 29, FX_KORAN_ZOOM = 30, FX_KORAN_OUTRO = 31;   // r30 koran: whip-pan, match-cut zoom, newspaper outro

    public interface R {
        String id();
        /** Output aspect: {w, h} e.g. {1,1}, {16,9}, {9,16}. */
        int[] aspect();
        /** Default fx bitmask. */
        long defaults();
        void draw(Canvas c, In in);
        void release();
    }

    /** Factory used by the editor. Returns null for std/spot (existing renderers) or unknown ids. */
    public static R create(String id) {
        String cls = YY.equals(id) ? "Nv152TpYy" : PROF.equals(id) ? "Nv152TpProf" : KAR.equals(id) ? "Nv152TpKar"
                : RAIN.equals(id) ? "Nv152TpRain" : CODE.equals(id) ? "Nv152TpCode" : CD.equals(id) ? "Nv158Cd"
                : VIZ.equals(id) ? "Nv158Viz" : KORAN.equals(id) ? "Nv186TpKoran" : null;   // r7-tmpl, r7-viz, r30 koran
        if (cls == null) return null;
        try { return (R) Class.forName("com.novarion.app.nv." + cls).newInstance(); } catch (Throwable t) { return null; }
    }

    /** Beat helper: index of the last beat <= t (fallback grid 120 BPM from origin when beats null/empty). */
    public static int beatIndex(long[] beats, long t, long origin) {
        if (beats == null || beats.length == 0) return (int) Math.max(0, (t - origin) / 500);
        int lo = 0, hi = beats.length - 1, r = -1;
        while (lo <= hi) { int m = (lo + hi) >>> 1; if (beats[m] <= t) { r = m; lo = m + 1; } else hi = m - 1; }
        return Math.max(r, 0);
    }

    /** Beat helper: time of beat i (fallback grid). */
    public static long beatTime(long[] beats, int i, long origin) {
        if (beats == null || beats.length == 0) return origin + 500L * i;
        return beats[Math.max(0, Math.min(i, beats.length - 1))];
    }
}
