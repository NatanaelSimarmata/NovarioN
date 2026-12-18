package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.Canvas;


public final class Nv152Tpl {
    private Nv152Tpl() {}


    public static final String STD = "std", SPOT = "spot";
    public static final String YY = "yy";
    public static final String PROF = "prof";
    public static final String KAR = "kar";
    public static final String RAIN = "rain";
    public static final String CODE = "code";
    public static final String CD = "cd";
    public static final String VIZ = "viz";
    public static final String KORAN = "koran";


    public static final class In {
        public int W, H;
        public long t, dur;
        public float scale = 1f;


        public int part, parts;
        public long partStart, partEnd;
        public long[] partStarts, partEnds;
        public String title = "", artist = "";


        public String[] names;
        public String[] titles;
        public Bitmap[] avatars;


        public String[] lines;
        public long[] ls, le;
        public String[][] words;
        public long[][] ws, we;
        public boolean vocal = true;


        public long[] beats;
        public float energy;
        public float bpm;


        public float[] spec;
        public float bass, hit, level;


        public Bitmap[] a;
        public Bitmap[] b;
        public Bitmap fg;
        public Bitmap cover;


        public String text = "";
        public String watermark = "";
        public String file = "";
        public String[] code;
        public int accent = 0xFFE53935;
        public int styleA, styleB;
        public int lang;
        public long seed;

        public int bg = 0xFF33424E;


        public boolean lyrOn = true;
        public int lyrFont = -1, lyrCol = 0;
        public float lyrSize = 1f, lyrY = 0f;
        public float vizBg = 0.75f, vizSil = 1f;
        public float glow, shatter;


        public boolean fx(int bit) { return (fx & (1L << bit)) != 0; }
        public long fx;
    }


    public static final int FX_ZOOM = 0, FX_SHAKE = 1, FX_FLASH = 2;
    public static final int FX_BLUR = 3, FX_LEAK = 4, FX_BADGE = 5;
    public static final int FX_RIM = 6, FX_ICON = 7;
    public static final int FX_RAIN = 8, FX_BLOOM = 9, FX_SWAY = 10, FX_DOF = 11;
    public static final int FX_POPUP = 12, FX_WARN = 13, FX_STATUS = 14, FX_TILT = 15, FX_TERM = 16;
    public static final int FX_FADE = 17;
    public static final int FX_CD_WATER = 18, FX_CD_GLOW = 19, FX_CD_GLITCH = 20, FX_CD_OPEN = 21, FX_CD_SWAP = 22;
    public static final int FX_VIZ_PART = 23, FX_VIZ_FOG = 24, FX_VIZ_PULSE = 25, FX_VIZ_SWEEP = 26, FX_VIZ_LYR = 28;
    public static final int FX_KORAN_WHIP = 29, FX_KORAN_ZOOM = 30, FX_KORAN_OUTRO = 31;

    public interface R {
        String id();

        int[] aspect();

        long defaults();
        void draw(Canvas c, In in);
        void release();
    }


    public static R create(String id) {
        String cls = YY.equals(id) ? "Nv152TpYy" : PROF.equals(id) ? "Nv152TpProf" : KAR.equals(id) ? "Nv152TpKar"
                : RAIN.equals(id) ? "Nv152TpRain" : CODE.equals(id) ? "Nv152TpCode" : CD.equals(id) ? "Nv158Cd"
                : VIZ.equals(id) ? "Nv158Viz" : KORAN.equals(id) ? "Nv186TpKoran" : null;
        if (cls == null) return null;
        try { return (R) Class.forName("com.novarion.app.nv." + cls).newInstance(); } catch (Throwable t) { return null; }
    }


    public static int beatIndex(long[] beats, long t, long origin) {
        if (beats == null || beats.length == 0) return (int) Math.max(0, (t - origin) / 500);
        int lo = 0, hi = beats.length - 1, r = -1;
        while (lo <= hi) { int m = (lo + hi) >>> 1; if (beats[m] <= t) { r = m; lo = m + 1; } else hi = m - 1; }
        return Math.max(r, 0);
    }


    public static long beatTime(long[] beats, int i, long origin) {
        if (beats == null || beats.length == 0) return origin + 500L * i;
        return beats[Math.max(0, Math.min(i, beats.length - 1))];
    }
}
