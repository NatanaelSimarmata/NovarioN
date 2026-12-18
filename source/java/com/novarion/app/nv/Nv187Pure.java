package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;


public final class Nv187Pure {
    private Nv187Pure() {}


    public static int expandedCardW(int screenW, int screenH, float d) {
        if (screenW <= 0 || d <= 0f) return Math.max(1, screenW);
        int shortEdge = screenH > 0 ? Math.min(screenW, screenH) : screenW;
        boolean landscape = screenH > 0 && screenW > screenH;
        int cap = Math.round((landscape ? 300f : 372f) * d);
        return Math.max(1, Math.min(shortEdge - Math.round(20f * d), cap));
    }


    public static int topExpandedPanelW(int screenW, int screenH, float d) {
        int w = expandedCardW(screenW, screenH, d) + Math.round(8f * d);
        return Math.max(1, Math.min(w, Math.max(1, screenW)));
    }


    public static int topCollapsedPanelW(int screenW, float d, int storedWdp, int storedHdp) {
        int want = Math.round(Nv148DiGeo.width(storedWdp) * d);
        int pillH = Math.round(Nv148DiGeo.height(storedHdp, 0) * d);
        return Nv155DiPure.floatW(want, pillH, Math.round(10f * d), d, screenW);
    }


    public static int topCollapsedH(float d, int storedHdp) {
        return Math.round(Nv148DiGeo.height(storedHdp, 0) * d);
    }


    public static final int SC_CAL = 9, SC_NOTES = 10, SC_WEATHER = 11, SC_CHAT = 12,
            SC_GALLERY = 13, SC_MAG = 14, SC_TICKET = 15, SC_STICKY = 16, SC_BROWSER = 17,
            SC_EXTRA_N = 9, SC_ALL_N = 18;
    static final int[] CORE = {Nv186Pure.SC_PLAYER, Nv186Pure.SC_SEARCH, Nv186Pure.SC_FILES,
            Nv186Pure.SC_CODE, Nv186Pure.SC_MAPS, Nv186Pure.SC_QUICK, Nv186Pure.SC_SOCIAL};
    static final int[] EXTRA = {SC_CAL, SC_NOTES, SC_WEATHER, SC_CHAT, SC_GALLERY,
            SC_MAG, SC_TICKET, SC_STICKY, SC_BROWSER};

    public static final long KORAN_SHORT_MS = 45000;

    static final long KORAN_SCENE_MS = 4500;
    public static final int KORAN_MAX_SCENES = 40;


    public static int koranSceneCount(long dur, boolean outroOn) {
        long d = Math.max(1000, dur);
        if (d <= KORAN_SHORT_MS) return Nv186Pure.SC_N;
        int n = (int) Math.round(d / (double) KORAN_SCENE_MS);
        return Math.max(Nv186Pure.SC_N + 1, Math.min(KORAN_MAX_SCENES, n));
    }


    public static int[] koranSequence(long dur, boolean outroOn) {
        int n = koranSceneCount(dur, outroOn);
        int[] seq = new int[n];
        if (n == Nv186Pure.SC_N) {
            for (int i = 0; i < n; i++) seq[i] = i;
            return seq;
        }
        int tail = outroOn ? 2 : 1;
        int body = n - tail;

        List<Integer> pool = new ArrayList<Integer>();
        for (int i = 0; i < Math.max(CORE.length, EXTRA.length); i++) {
            if (i < CORE.length) pool.add(CORE[i]);
            if (i < EXTRA.length) pool.add(EXTRA[i]);
        }
        for (int i = 0; i < body; i++) seq[i] = pool.get(i % pool.size());
        seq[body] = Nv186Pure.SC_NEWS;
        if (outroOn) seq[body + 1] = Nv186Pure.SC_OUTRO;
        return seq;
    }


    public static long[][] koranPlan(long dur, boolean outroOn, long[] lineStarts) {
        long d = Math.max(1000, dur);
        int[] seq = koranSequence(d, outroOn);
        int n = seq.length;
        long[] ids = new long[n], s = new long[n], e = new long[n];
        if (n == Nv186Pure.SC_N) {
            long[][] b = Nv186Pure.bounds(d, outroOn);
            for (int i = 0; i < n; i++) { ids[i] = i; s[i] = b[0][i]; e[i] = b[1][i]; }
            return new long[][]{ids, s, e};
        }
        float[] w = new float[n];
        float sum = 0;
        for (int i = 0; i < n; i++) {
            w[i] = seq[i] == Nv186Pure.SC_OUTRO ? 0.7f : seq[i] == Nv186Pure.SC_NEWS ? 1.15f : 1f;
            sum += w[i];
        }
        float acc = 0;
        for (int i = 0; i < n; i++) {
            ids[i] = seq[i];
            s[i] = Math.round(d * acc / sum);
            acc += w[i];
            e[i] = Math.round(d * acc / sum);
        }
        e[n - 1] = d;

        if (lineStarts != null && lineStarts.length > 0) {
            long sceneLen = Math.max(1000, d / n);
            for (int i = 1; i < n; i++) {
                long want = s[i], best = -1, bestD = Long.MAX_VALUE;
                for (long ls : lineStarts) {
                    long dd = Math.abs(ls - want);
                    if (dd < bestD) { bestD = dd; best = ls; }
                }
                if (best > 0 && bestD <= sceneLen * 0.35f
                        && best >= s[i - 1] + 1200 && best <= e[i] - 1200) {
                    e[i - 1] = best;
                    s[i] = best;
                }
            }
        }
        return new long[][]{ids, s, e};
    }


    public static int koranAt(long[][] plan, long t) {
        int k = 0;
        for (int i = 0; i < plan[0].length; i++) if (t >= plan[1][i] && plan[2][i] > plan[1][i]) k = i;
        return k;
    }


    public static int koranOcc(long[][] plan, int idx) {
        int occ = 0;
        for (int i = 0; i < idx && i < plan[0].length; i++) if (plan[0][i] == plan[0][idx]) occ++;
        return occ;
    }


    public static float[] koranWhip(long[][] plan, long t) {
        long best = Long.MAX_VALUE;
        for (int i = 1; i < plan[0].length; i++) {
            if (plan[2][i] <= plan[1][i]) continue;
            long dt = t - plan[1][i];
            if (Math.abs(dt) < Math.abs(best)) best = dt;
        }
        if (best == Long.MAX_VALUE || Math.abs(best) > 160) return new float[]{0f, 0f};
        float x = best / 160f;
        float dx = 0.06f * (x < 0 ? -Nv186Pure.ease(-x) : Nv186Pure.ease(x));
        float a = 1f - Math.abs(x);
        return new float[]{dx, a * a};
    }


    public static float koranFade(long[][] plan, long t, long dur, boolean outroOn) {
        if (dur <= 0) return 0f;
        if (outroOn && plan[0].length > 0) {
            int last = plan[0].length - 1;
            long s = plan[1][last], len = Math.max(1, dur - s);
            float p = (t - s) / (float) len;
            return p <= 0.55f ? 0f : Math.min(1f, (p - 0.55f) / 0.45f);
        }
        long left = dur - t;
        return left >= 700 ? 0f : Math.min(1f, (700 - left) / 700f);
    }


    public static final int L_FULL = 0, L_LETTER = 1, L_SPLIT_H = 2, L_SPLIT_V = 3,
            L_COLLAGE3 = 4, L_COLLAGE4 = 5, L_PIP = 6, L_CENTER = 7, L_N = 8;
    public static final int MO_NONE = 0, MO_ZOOM_IN = 1, MO_ZOOM_OUT = 2, MO_PAN_L = 3,
            MO_PAN_R = 4, MO_FLASH = 5, MO_SHAKE = 6, MO_GLITCH = 7, MO_N = 8;
    public static final int GR_NONE = 0, GR_DARK_SEPIA = 1, GR_BW = 2, GR_VIVID = 3,
            GR_WARM = 4, GR_COOL = 5, GR_N = 6;
    public static final int TR_NONE = 0, TR_FADE = 1, TR_ZOOM = 2, TR_SLIDE = 3,
            TR_FLASH = 4, TR_GLITCH = 5, TR_N = 6;

    static String key(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }


    public static int layoutOf(String s) {
        String k = key(s);
        if (k.contains("collage4") || k.contains("grid4") || k.contains("quad")) return L_COLLAGE4;
        if (k.contains("collage") || k.contains("grid") || k.contains("mosaic")) return L_COLLAGE3;
        if (k.contains("splith") || k.contains("topbottom") || k.contains("stack")) return L_SPLIT_H;
        if (k.contains("splitv") || k.contains("sidebyside") || k.contains("leftright")) return L_SPLIT_V;
        if (k.contains("split")) return L_SPLIT_H;
        if (k.contains("pip") || k.contains("pictureinpicture") || k.contains("inset")) return L_PIP;
        if (k.contains("letterbox") || k.contains("bars") || k.contains("cinematic")) return L_LETTER;
        if (k.contains("center") || k.contains("tile") || k.contains("card") || k.contains("framed")) return L_CENTER;
        return L_FULL;
    }

    public static int motionOf(String s) {
        String k = key(s);
        if (k.contains("zoomin") || k.contains("pushin") || k.contains("grow") || k.contains("scaleup")) return MO_ZOOM_IN;
        if (k.contains("zoomout") || k.contains("pullout") || k.contains("shrink") || k.contains("scaledown")) return MO_ZOOM_OUT;
        if (k.contains("panleft") || k.contains("slideleft") || k.contains("kenburnsleft")) return MO_PAN_L;
        if (k.contains("panright") || k.contains("slideright") || k.contains("kenburns")) return MO_PAN_R;
        if (k.contains("flash") || k.contains("strobe") || k.contains("flicker")) return MO_FLASH;
        if (k.contains("shake") || k.contains("vibrat")) return MO_SHAKE;
        if (k.contains("glitch") || k.contains("rgb")) return MO_GLITCH;
        if (k.contains("zoom") || k.contains("scale")) return MO_ZOOM_IN;
        if (k.contains("pan")) return MO_PAN_R;
        return MO_NONE;
    }

    public static int gradeOf(String s) {
        String k = key(s);
        if (k.contains("sepia") || k.contains("dark") || k.contains("moody") || k.contains("vintage")
                || k.contains("brown") || k.contains("film")) return GR_DARK_SEPIA;
        if (k.contains("bw") || k.contains("blackwhite") || k.contains("mono") || k.contains("grayscale")) return GR_BW;
        if (k.contains("vivid") || k.contains("saturat") || k.contains("colorful") || k.contains("neon")) return GR_VIVID;
        if (k.contains("warm") || k.contains("golden") || k.contains("orange")) return GR_WARM;
        if (k.contains("cool") || k.contains("blue") || k.contains("cold")) return GR_COOL;
        return GR_NONE;
    }

    public static int transOf(String s) {
        String k = key(s);
        if (k.contains("flash") || k.contains("strobe") || k.contains("white")) return TR_FLASH;
        if (k.contains("glitch")) return TR_GLITCH;
        if (k.contains("zoom") || k.contains("scale") || k.contains("punch")) return TR_ZOOM;
        if (k.contains("slide") || k.contains("whip") || k.contains("pan") || k.contains("swipe")) return TR_SLIDE;
        if (k.contains("fade") || k.contains("dissolve") || k.contains("cross")) return TR_FADE;
        if (k.contains("cut") || k.contains("hard") || k.contains("none")) return TR_NONE;
        return TR_NONE;
    }

    public static int normLayout(int v) { return v >= 0 && v < L_N ? v : L_FULL; }
    public static int normMotion(int v) { return v >= 0 && v < MO_N ? v : MO_NONE; }
    public static int normGrade(int v) { return v >= 0 && v < GR_N ? v : GR_NONE; }
    public static int normTrans(int v) { return v >= 0 && v < TR_N ? v : TR_NONE; }


    public static float[][] cells(int layout, float cx, float cy, float s) {
        float g = 0.012f;
        switch (normLayout(layout)) {
            case L_SPLIT_H:
                return new float[][]{{0, 0, 1, 0.5f - g / 2}, {0, 0.5f + g / 2, 1, 0.5f - g / 2}};
            case L_SPLIT_V:
                return new float[][]{{0, 0, 0.5f - g / 2, 1}, {0.5f + g / 2, 0, 0.5f - g / 2, 1}};
            case L_COLLAGE3:
                return new float[][]{{0, 0, 0.62f - g / 2, 1},
                        {0.62f + g / 2, 0, 0.38f - g / 2, 0.5f - g / 2},
                        {0.62f + g / 2, 0.5f + g / 2, 0.38f - g / 2, 0.5f - g / 2}};
            case L_COLLAGE4:
                return new float[][]{{0, 0, 0.5f - g / 2, 0.5f - g / 2},
                        {0.5f + g / 2, 0, 0.5f - g / 2, 0.5f - g / 2},
                        {0, 0.5f + g / 2, 0.5f - g / 2, 0.5f - g / 2},
                        {0.5f + g / 2, 0.5f + g / 2, 0.5f - g / 2, 0.5f - g / 2}};
            case L_PIP:
                return new float[][]{{0, 0, 1, 1}, {0.58f, 0.62f, 0.38f, 0.30f}};
            case L_LETTER:
                return new float[][]{{0, 0.16f, 1, 0.68f}};
            case L_CENTER: {
                float w = Math.max(0.2f, Math.min(1f, s <= 0 ? 0.82f : s));
                float h = Math.max(0.2f, Math.min(1f, w * 1.15f));
                float x = Math.max(0f, Math.min(1f - w, cx - w / 2f));
                float y = Math.max(0f, Math.min(1f - h, cy - h / 2f));
                return new float[][]{{x, y, w, h}};
            }
            default:
                return new float[][]{{0, 0, 1, 1}};
        }
    }


    public static int ainOf(int trans) {
        switch (normTrans(trans)) {
            case TR_FADE: case TR_FLASH: case TR_GLITCH: return 1;
            case TR_ZOOM: return 3;
            case TR_SLIDE: return 4;
            default: return 0;
        }
    }


    public static int motionForTrans(int trans) {
        switch (normTrans(trans)) {
            case TR_FLASH: return MO_FLASH;
            case TR_GLITCH: return MO_GLITCH;
            case TR_ZOOM: return MO_ZOOM_IN;
            default: return MO_NONE;
        }
    }


    public static int gradeFromMean(float r, float g, float b) {
        float mx = Math.max(r, Math.max(g, b)), mn = Math.min(r, Math.min(g, b));
        if (mx <= 0) return GR_NONE;
        if (mx - mn < 12f && mx < 200f) return GR_BW;
        if (r > b * 1.28f && mx < 175f) return GR_DARK_SEPIA;
        if (b > r * 1.25f) return GR_COOL;
        if (r > b * 1.35f) return GR_WARM;
        return GR_NONE;
    }


    public static float frameDiff(int[] a, int[] b) {
        if (a == null || b == null || a.length == 0 || a.length != b.length) return 0f;
        long sum = 0;
        for (int i = 0; i < a.length; i++) sum += Math.abs(a[i] - b[i]);
        return sum / (255f * a.length);
    }


    public static List<Long> detectCuts(List<int[]> frames, long stepMs, long durMs) {
        List<Long> out = new ArrayList<Long>();
        if (frames == null || frames.size() < 3 || stepMs <= 0 || durMs <= 0) return out;
        int n = frames.size();
        float[] diffs = new float[n - 1];
        for (int i = 0; i < n - 1; i++) diffs[i] = frameDiff(frames.get(i), frames.get(i + 1));
        float[] sorted = diffs.clone();
        java.util.Arrays.sort(sorted);
        float med = sorted[sorted.length / 2];
        float[] dev = new float[sorted.length];
        for (int i = 0; i < sorted.length; i++) dev[i] = Math.abs(sorted[i] - med);
        java.util.Arrays.sort(dev);
        float mad = dev[dev.length / 2];
        float thr = Math.max(0.08f, med + Math.max(0.05f, 4f * mad));
        List<Long> cand = new ArrayList<Long>();
        for (int i = 0; i < diffs.length; i++) {
            if (diffs[i] < thr) continue;
            float prev = i > 0 ? diffs[i - 1] : 0f;
            float next = i + 1 < diffs.length ? diffs[i + 1] : 0f;
            if (diffs[i] >= prev && diffs[i] >= next) cand.add((i + 1) * stepMs);
        }
        int ref = 0, last = 0;
        for (int i = 1; i < n - 1; i++) {
            if (i - last >= 3 && frameDiff(frames.get(ref), frames.get(i)) > 0.10f
                    && frameDiff(frames.get(ref), frames.get(i + 1)) > 0.085f) {
                cand.add(i * stepMs);
                ref = i;
                last = i;
                i += 2;
            }
        }
        Collections.sort(cand);
        for (long t : cand) {
            if (t < 300 || t > durMs - 300) continue;
            if (!out.isEmpty() && t - out.get(out.size() - 1) < 300) continue;
            out.add(t);
        }
        return out;
    }
}
