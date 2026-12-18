package com.novarion.app.nv;


public final class Nv175DiPure {
    private Nv175DiPure() {}


    public static boolean hidden(boolean statusBarHidden, boolean landscape, boolean demo) { return false; }


    public static final int C_LYR = 0, C_TR = 1, C_BOTH = 2, N_CONTENT = 3;
    public static int normContent(int v) { return v >= 0 && v < N_CONTENT ? v : C_LYR; }
    public static boolean needsTranslation(int content) { return normContent(content) != C_LYR; }
    public static boolean both(int content) { return normContent(content) == C_BOTH; }


    public static String[] linesFor(int content, String orig, String tr) {
        String o = orig == null ? null : orig.trim();
        if (o == null || o.length() == 0) return new String[]{null, null};
        String t = tr == null ? null : tr.trim();
        if (t != null && t.length() == 0) t = null;
        switch (normContent(content)) {
            case C_TR: return new String[]{t != null ? t : o, null};
            case C_BOTH: return new String[]{o, t};
            default: return new String[]{o, null};
        }
    }


    public static int mergedH(float d, int content) { return Math.round((both(content) ? 42f : Nv185Pure.mergedHdp()) * d); }


    public static int mergedW(int screenW, float d, int content, int textPx) {
        boolean b = both(content);
        int min = Math.round((b ? 300f : 210f) * d);

        int cap = Math.min(Math.round(screenW * (b ? 0.96f : 0.92f)), Math.round((b ? 340f : 320f) * d));
        int chrome = Math.round(46f * d);
        int want = Math.max(min, textPx > 0 ? textPx + chrome : min);
        if (b) want = Math.max(want, Math.round(min * 1.0f));
        return Math.max(Math.min(min, cap), Math.min(cap, want));
    }


    public static float mergedRadius(float d, int content) { return mergedH(d, content) / 2f; }


    public static int wordAt(long[] wt, long[] we, long pos) {
        if (wt == null || wt.length == 0) return -1;
        int idx = -1;
        for (int i = 0; i < wt.length; i++) if (pos >= wt[i]) idx = i; else break;
        if (idx >= 0 && we != null && idx < we.length && we[idx] > 0 && pos > we[idx] + 400) return idx;
        return idx;
    }


    public static float lineFrac(long start, long end, long pos) {
        if (end <= start) return pos >= start ? 1f : 0f;
        float f = (pos - start) / (float) (end - start);
        return f < 0f ? 0f : f > 1f ? 1f : f;
    }


    public static int karaokeChars(String text, float frac) {
        if (text == null) return 0;
        int n = Math.round(text.length() * Math.max(0f, Math.min(1f, frac)));
        return Math.max(0, Math.min(text.length(), n));
    }


    public static float[] animFx(int anim, float t01, float d, int textLen) {
        float t = Math.max(0f, Math.min(1f, t01));
        float ease = 1f - (1f - t) * (1f - t);
        switch (Nv149DiPure.normAnim(anim)) {
            case Nv149DiPure.A_TYPE:
                return new float[]{1f, 0f, 1f, textLen <= 0 ? -1 : Math.max(1, Math.round(textLen * Math.min(1f, t / 0.6f)))};
            case Nv149DiPure.A_POP:
                return new float[]{ease, 0f, 0.82f + 0.18f * ease, -1};
            case Nv149DiPure.A_SLIDE:
                return new float[]{ease, (1f - ease) * 10f * d, 1f, -1};
            case Nv149DiPure.A_BIG:
                return new float[]{ease, 0f, 1f + 0.10f * ease, -1};
            case Nv149DiPure.A_SCROLL:
                return new float[]{ease, (1f - ease) * 6f * d, 1f, -1};
            case Nv149DiPure.A_BOX:
                return new float[]{Math.min(1f, t * 2f), 0f, 1f, -1};
            case Nv149DiPure.A_KARAOKE:
                return new float[]{1f, 0f, 1f, -1};
            default:
                return new float[]{ease, 0f, 1f, -1};
        }
    }


    public static final String K_MFX = "di175_mfx", K_MFY = "di175_mfy";
    public static boolean mergedDragged(float fx, float fy) {
        return fx >= 0f && fy >= 0f && !Float.isNaN(fx) && !Float.isNaN(fy);
    }
    public static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(Math.max(lo, hi), v)); }


    public static int dragCx(int startCx, float dx, int screenW, int pillW) {
        return clamp(Math.round(startCx + dx), pillW / 2, screenW - pillW / 2);
    }

    public static int dragY(int startY, float dy, int pillH, int bottomMax) {
        return clamp(Math.round(startY + dy), 0, bottomMax - pillH);
    }

    public static int snapCx(int cx, int screenW, int pillW, int snap) {
        cx = clamp(cx, pillW / 2, screenW - pillW / 2);
        if (Math.abs(cx - screenW / 2) <= snap) return screenW / 2;
        return cx;
    }

    public static int snapY(int y, int snap, int bottomMax, int pillH) {
        y = clamp(y, 0, bottomMax - pillH);
        return y <= snap ? 0 : y;
    }

    public static boolean isHome(int cx, int y, int screenW) { return y == 0 && cx == screenW / 2; }
    public static float frac(int v, int size) { return size <= 0 ? -1f : Math.max(0f, Math.min(1f, v / (float) size)); }


    public static final String K_FOLLOW = "di175_follow";

    public static boolean portraitLocked(boolean landscape, boolean follow) { return landscape && !follow; }


    public static int[] portraitLock(int rotation, int pillW, int pillH) {
        boolean right = rotation == 3;
        return new int[]{right ? 1 : 0, pillH, pillW, right ? 90 : -90};
    }


    public static int portraitLockY(int screenH, int pillW) { return clamp((screenH - pillW) / 2, 0, Math.max(0, screenH - pillW)); }

    public static int cardCapDp(boolean landscape) { return landscape ? 300 : 372; }

    public static boolean followApplies(int pos) { return pos >= 0 && pos <= 3; }
}
