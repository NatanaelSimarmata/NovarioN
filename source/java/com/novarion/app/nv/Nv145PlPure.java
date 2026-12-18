package com.novarion.app.nv;


public final class Nv145PlPure {
    private Nv145PlPure() {}


    public static final int STYLE_DEFAULT = 0, STYLE_VINYL = 1;
    public static final int CENTER_COVER = 0, CENTER_PHOTO = 1, CENTER_VIDEO = 2;

    public static int style(int raw) { return raw == STYLE_VINYL ? STYLE_VINYL : STYLE_DEFAULT; }


    public static int center(int raw, boolean fileOk) {
        if ((raw == CENTER_PHOTO || raw == CENTER_VIDEO) && fileOk) return raw;
        return CENTER_COVER;
    }


    public static float overlayAlpha(int style, boolean landscape, boolean landscapeOn, boolean alive, float sheetProgress,
                                     float queueProgress, boolean hasSong) {
        if (!alive || !hasSong) return 0f;
        boolean want = layout(style, landscape, landscapeOn) != LAYOUT_NONE;
        if (!want) return 0f;
        if (queueProgress > 0.02f) return 0f;
        float a = (sheetProgress - 0.90f) / 0.10f;
        return a < 0f ? 0f : (a > 1f ? 1f : a);
    }


    public static final int LAYOUT_NONE = 0, LAYOUT_VINYL = 1, LAYOUT_LAND = 2, LAYOUT_GAMBAR = 3, LAYOUT_KARTU = 4;

    public static int layout(int style, boolean landscape, boolean landscapeOn) {
        if (landscape && landscapeOn) return LAYOUT_LAND;
        if (style == STYLE_VINYL && !landscape) return LAYOUT_VINYL;
        return LAYOUT_NONE;
    }


    public static float[] vinyl(float w, float h) { return vinyl(w, h, Float.MAX_VALUE); }


    public static float[] vinyl(float w, float h, float maxR) {
        float[] out = new float[4];
        vinylInto(out, w, h, maxR);
        return out;
    }


    public static void vinylInto(float[] out, float w, float h, float maxR) {
        vinylInto(out, w, h, maxR, 0.9f);
    }

    public static void vinylInto(float[] out, float w, float h, float maxR, float floorFrac) {
        float r = Math.min(0.62f * h, 1.45f * w);
        r = Math.max(r, 1.05f * w);
        r = Math.min(r, maxR);
        r = Math.max(r, floorFrac * w);
        out[0] = 0f; out[1] = 0f; out[2] = r; out[3] = 0.74f * r;
    }


    public static float maxR(float yLimit, float gap) { return (yLimit - gap) / 1.075f; }


    public static float[] arc(float w, float h, float m) { return arc(w, h, m, Float.MAX_VALUE); }

    public static float[] arc(float w, float h, float m, float maxR) {
        float[] out = new float[5];
        arcInto(out, w, h, m, maxR);
        return out;
    }


    public static void arcInto(float[] out, float w, float h, float m, float maxR) {
        arcInto(out, w, h, m, maxR, 0.9f);
    }
    public static void arcInto(float[] out, float w, float h, float m, float maxR, float floorFrac) {
        float r = Math.min(0.62f * h, 1.45f * w);
        r = Math.max(r, 1.05f * w);
        r = Math.min(r, maxR);
        r = Math.max(r, floorFrac * w);
        float ra = r * 1.075f;
        float a0 = (float) Math.toDegrees(Math.acos(Math.min(1f, m / ra)));
        float xEnd = Math.max(m * 2, w - m);
        float a1 = (float) Math.toDegrees(Math.acos(Math.min(1f, xEnd / ra)));
        if (a1 > a0 - 10f) a1 = a0 - 10f;
        out[0] = 0f; out[1] = 0f; out[2] = ra; out[3] = a0; out[4] = a1;
    }


    public static float angleOf(float[] arc, float f) {
        f = clamp01(f);
        return arc[3] + (arc[4] - arc[3]) * f;
    }


    public static float[] pointOf(float[] arc, float f) {
        float[] out = new float[2];
        pointInto(out, arc, f);
        return out;
    }


    public static void pointInto(float[] out, float[] arc, float f) {
        double a = Math.toRadians(angleOf(arc, f));
        out[0] = (float) (arc[0] + arc[2] * Math.cos(a));
        out[1] = (float) (arc[1] + arc[2] * Math.sin(a));
    }


    public static float fracOf(float[] arc, float x, float y) {
        float a = (float) Math.toDegrees(Math.atan2(y - arc[1], x - arc[0]));
        float f = (a - arc[3]) / (arc[4] - arc[3]);
        return clamp01(f);
    }


    public static boolean onArc(float[] arc, float x, float y, float tol) {
        float d = (float) Math.hypot(x - arc[0], y - arc[1]);
        if (Math.abs(d - arc[2]) > tol) return false;
        float a = (float) Math.toDegrees(Math.atan2(y - arc[1], x - arc[0]));
        float lo = Math.min(arc[3], arc[4]) - 4f, hi = Math.max(arc[3], arc[4]) + 4f;
        return a >= lo && a <= hi;
    }


    public static float vFrac(float y, float top, float bottom) {
        if (bottom <= top) return 0f;
        return clamp01((bottom - y) / (bottom - top));
    }

    public static int volStep(float frac, int max) { return Math.round(clamp01(frac) * Math.max(0, max)); }


    public static float[] motion(long tMs, float size, boolean breath) {
        if (!breath) return new float[]{size, 0f, 0f};
        double t = tMs / 1000.0;
        float z = 1f + 0.022f * (float) Math.sin(2 * Math.PI * t / 9.0);
        float tx = 5f * (float) Math.sin(2 * Math.PI * t / 13.0);
        float ty = 4f * (float) Math.cos(2 * Math.PI * t / 17.0);
        return new float[]{size * z, tx, ty};
    }

    public static final float SIZE_PLAY = 1f, SIZE_PAUSE = 0.84f;


    public static float easeScale(float cur, boolean playing, long dtMs) {
        float target = playing ? SIZE_PLAY : SIZE_PAUSE;
        if (dtMs <= 0) return cur;
        float k = (float) (1 - Math.exp(-dtMs / 220.0));
        float n = cur + (target - cur) * k;
        if (Math.abs(n - target) < 0.0005f) n = target;
        return n;
    }


    public static final float SPIN_DEG_PER_S = 48f;


    public static float[] spin(float angle, float speed, boolean playing, long dtMs) {
        float[] out = new float[2];
        spinInto(out, angle, speed, playing, dtMs);
        return out;
    }


    public static void spinInto(float[] out, float angle, float speed, boolean playing, long dtMs) {
        if (dtMs <= 0) { out[0] = angle; out[1] = speed; return; }
        if (dtMs > 250) dtMs = 250;
        float target = playing ? SPIN_DEG_PER_S : 0f;
        float k = (float) (1 - Math.exp(-dtMs / 230.0));
        float s = speed + (target - speed) * k;
        if (Math.abs(s - target) < 0.05f) s = target;
        float a = (angle + s * dtMs / 1000f) % 360f;
        out[0] = a; out[1] = s;
    }

    public static boolean spinning(float speed, boolean playing) { return playing || speed > 0.05f; }


    public static int lineAt(long[] times, long ms) {
        if (times == null || times.length == 0 || ms < times[0]) return -1;
        int lo = 0, hi = times.length - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (times[mid] <= ms) lo = mid; else hi = mid - 1;
        }
        return lo;
    }


    public static int lineAlpha(int d) {
        d = Math.abs(d);
        if (d == 0) return 255;
        if (d == 1) return 120;
        if (d == 2) return 85;
        return 60;
    }


    public static String time(long ms) {
        if (ms < 0) ms = 0;
        long s = ms / 1000;
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        String ss = (sec < 10 ? "0" : "") + sec;
        if (h > 0) return h + ":" + (m < 10 ? "0" : "") + m + ":" + ss;
        return m + ":" + ss;
    }


    public static int swipe(float dx, float dy, float vx, float minDist, float minVel) {
        if (Math.abs(dx) < Math.abs(dy) * 1.3f) return 0;
        if (Math.abs(dx) < minDist && Math.abs(vx) < minVel) return 0;
        if (Math.abs(dx) < minDist * 0.35f) return 0;
        return dx < 0 ? 1 : -1;
    }


    public static boolean collapse(float dy, float vy, float h) { return dy > h * 0.18f || (dy > h * 0.05f && vy > 1800f); }

    public static float clamp01(float f) { return f < 0f ? 0f : (f > 1f ? 1f : f); }
}
