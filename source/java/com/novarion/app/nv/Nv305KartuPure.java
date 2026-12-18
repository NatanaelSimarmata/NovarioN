package com.novarion.app.nv;


public final class Nv305KartuPure {
    private Nv305KartuPure() {}

    public static final int MODE_COVER = 0, MODE_PHOTO = 1, MODE_VIDEO = 2;
    public static final float ZOOM_MIN = 1f, ZOOM_MAX = 3f;


    public static final float VIDEO_MAX_ROT = 14f;

    public static final int MAX_PX = 1200;


    public static int mode(int raw, boolean fileOk) {
        if ((raw == MODE_PHOTO || raw == MODE_VIDEO) && fileOk) return raw;
        return MODE_COVER;
    }

    public static float clampZoom(float z) {
        if (!(z >= ZOOM_MIN)) return ZOOM_MIN;
        return z > ZOOM_MAX ? ZOOM_MAX : z;
    }

    static float clamp01(float f) { return !(f >= 0f) ? 0f : (f > 1f ? 1f : f); }


    public static float[] srcRect(float bw, float bh, float aspect,
                                  float zoom, float cx, float cy) {
        if (!(bw > 0f) || !(bh > 0f)) return new float[]{0f, 0f, 0f, 0f};
        if (!(aspect > 0f)) aspect = 1f;
        float sw = Math.min(bw, bh * aspect) / clampZoom(zoom);
        float sh = sw / aspect;
        if (sh > bh) { sh = bh; sw = sh * aspect; }
        float l = clamp01(cx) * bw - sw / 2f;
        float t = clamp01(cy) * bh - sh / 2f;
        l = Math.max(0f, Math.min(bw - sw, l));
        t = Math.max(0f, Math.min(bh - sh, t));
        return new float[]{l, t, l + sw, t + sh};
    }


    public static float[] clampCenter(float bw, float bh, float aspect,
                                      float zoom, float cx, float cy) {
        float[] r = srcRect(bw, bh, aspect, zoom, cx, cy);
        if (!(bw > 0f) || !(bh > 0f)) return new float[]{0.5f, 0.5f};
        return new float[]{(r[0] + r[2]) / 2f / bw, (r[1] + r[3]) / 2f / bh};
    }


    public static float[] texTransform(float w, float h, float vw, float vh,
                                       float zoom, float cx, float cy) {
        if (!(w > 0f) || !(h > 0f) || !(vw > 0f) || !(vh > 0f))
            return new float[]{1f, 1f, 0f, 0f};
        float s = Math.max(w / vw, h / vh) * clampZoom(zoom);
        float dw = vw * s, dh = vh * s;
        float tx = w / 2f - clamp01(cx) * dw;
        float ty = h / 2f - clamp01(cy) * dh;
        tx = Math.max(w - dw, Math.min(0f, tx));
        ty = Math.max(h - dh, Math.min(0f, ty));
        return new float[]{dw / w, dh / h, tx, ty};
    }


    public static int sampleSize(int w, int h, int maxPx) {
        int s = 1, m = Math.max(w, h);
        if (maxPx <= 0) maxPx = MAX_PX;
        while (m / (s * 2) >= maxPx) s *= 2;
        return s;
    }


    public static boolean videoShow(boolean modeVideo, boolean active,
                                    boolean layoutKartu, boolean efisien,
                                    boolean lyricsOpen, boolean kartuBack,
                                    boolean transition, float rotX, float rotY) {
        return modeVideo && active && layoutKartu && !efisien
                && !lyricsOpen && !kartuBack && !transition
                && Math.abs(rotX) <= VIDEO_MAX_ROT
                && Math.abs(rotY) <= VIDEO_MAX_ROT;
    }


    public static boolean playing(boolean show, boolean songPlaying) {
        return show && songPlaying;
    }
}
