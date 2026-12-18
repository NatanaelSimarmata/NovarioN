package com.novarion.app.nv;


public final class Nv307Pure {
    private Nv307Pure() {}


    public static final float ZOOM_MIN = 0.8f, ZOOM_MAX = 2.5f;


    public static float clampZoom(float z) {
        if (Float.isNaN(z) || Float.isInfinite(z)) return 1f;
        return z < ZOOM_MIN ? ZOOM_MIN : (z > ZOOM_MAX ? ZOOM_MAX : z);
    }


    public static float span(float x0, float y0, float x1, float y1) {
        float dx = x1 - x0, dy = y1 - y0;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }


    public static float pinchZoom(float startZoom, float startSpan, float curSpan) {
        if (!(startSpan > 0f) || !(curSpan > 0f)
                || Float.isNaN(startSpan) || Float.isNaN(curSpan))
            return clampZoom(startZoom);
        return clampZoom(startZoom * curSpan / startSpan);
    }


    public static float easeZoom(float cur, float target, long dtMs, boolean animate) {
        float tgt = clampZoom(target);
        if (!animate) return tgt;
        if (dtMs <= 0) return clampZoom(cur);
        if (dtMs > 250) dtMs = 250;
        float k = (float) (1 - Math.exp(-dtMs / 140.0));
        float n = cur + (tgt - cur) * k;
        return Math.abs(n - tgt) < 0.001f ? tgt : clampZoom(n);
    }


    public static boolean isDoubleTap(long dtMs, float distPx, float maxDistPx) {
        return dtMs > 0 && dtMs <= 350 && distPx >= 0f && distPx <= maxDistPx;
    }


    public static boolean pinchAllowed(boolean kartuLayout, boolean lyricsOpen,
                                       boolean transitionLocked) {
        return kartuLayout && !lyricsOpen && !transitionLocked;
    }


    public static float angleDeg(float cx, float cy, float x, float y) {
        return (float) Math.toDegrees(Math.atan2(y - cy, x - cx));
    }


    public static float deltaAngle(float prev, float cur) {
        float d = (cur - prev) % 360f;
        if (d > 180f) d -= 360f;
        else if (d <= -180f) d += 360f;
        return Float.isNaN(d) ? 0f : d;
    }


    public static float norm360(float a) {
        float n = a % 360f;
        if (n < 0f) n += 360f;
        return Float.isNaN(n) ? 0f : n;
    }


    public static boolean onDisc(float distPx, float radiusPx, float minDistPx) {
        return radiusPx > 0f && distPx >= minDistPx && distPx <= radiusPx;
    }


    public static boolean discEngages(float movePx, float slopPx, float accumDeg) {
        return movePx > slopPx && Math.abs(accumDeg) >= 2f;
    }


    public static boolean collapseIntent(float dx, float dy, float slopPx,
                                         float accumDeg) {
        return dy > slopPx * 2f && dy > Math.abs(dx) * 1.6f
                && Math.abs(accumDeg) < 6f;
    }


    public static float instVel(float deltaDeg, long dtMs) {
        if (dtMs <= 0) return 0f;
        float v = deltaDeg * 1000f / dtMs;
        if (Float.isNaN(v)) return 0f;
        return v < -1440f ? -1440f : (v > 1440f ? 1440f : v);
    }


    public static float smoothVel(float vel, float inst) {
        return vel * 0.65f + inst * 0.35f;
    }


    public static float releaseVel(float velDegPerSec, boolean playing,
                                   boolean fullAnim, boolean efisien) {
        if (!fullAnim || efisien)
            return playing && !efisien ? Nv145PlPure.SPIN_DEG_PER_S : 0f;
        if (Float.isNaN(velDegPerSec)) return playing ? Nv145PlPure.SPIN_DEG_PER_S : 0f;
        return velDegPerSec < -720f ? -720f
                : (velDegPerSec > 720f ? 720f : velDegPerSec);
    }
}
