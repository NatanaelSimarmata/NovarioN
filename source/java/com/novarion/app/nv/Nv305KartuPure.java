package com.novarion.app.nv;

/**
 * 305 (Nova 2026-12-17 13:02): sampul Kartu foto/video sendiri
 * (menu Cover & record, untuk semua lagu seperti Record centre).
 * Logika murni tanpa Android, diuji qa305; pemakai Nv305Kartu
 * (prefs/file/dialog/crop) + Nv145PlView (gambar kartu) +
 * Nv145PlVid (matriks crop TextureView).
 */
public final class Nv305KartuPure {
    private Nv305KartuPure() {}

    public static final int MODE_COVER = 0, MODE_PHOTO = 1, MODE_VIDEO = 2;
    public static final float ZOOM_MIN = 1f, ZOOM_MAX = 3f;
    /** Di atas sudut ini video diganti poster di quad Canvas
     *  (perspektif/flip tetap utuh, TextureView tidak diputar). */
    public static final float VIDEO_MAX_ROT = 14f;
    /** Batas decode foto/poster: seukuran kartu, bukan asli galeri. */
    public static final int MAX_PX = 1200;

    /** Pilihan tersimpan -> efektif: file hilang/kosong = sampul album. */
    public static int mode(int raw, boolean fileOk) {
        if ((raw == MODE_PHOTO || raw == MODE_VIDEO) && fileOk) return raw;
        return MODE_COVER;
    }

    public static float clampZoom(float z) {
        if (!(z >= ZOOM_MIN)) return ZOOM_MIN;   // NaN/negatif ikut aman
        return z > ZOOM_MAX ? ZOOM_MAX : z;
    }

    static float clamp01(float f) { return !(f >= 0f) ? 0f : (f > 1f ? 1f : f); }

    /**
     * Rect sumber {l,t,r,b} (px bitmap) untuk bentuk kartu aspect=w/h:
     * potongan terbesar ber-aspect kartu dibagi zoom, berpusat di
     * (cx,cy) pecahan bitmap, dijepit tetap di dalam bitmap.
     * Bitmap/aspect tidak valid -> seluruh bitmap.
     */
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

    /** Pusat crop dijepit agar rect sumber tidak keluar bitmap
     *  (editor crop: geser berhenti tepat di tepi). {cx,cy} pecahan. */
    public static float[] clampCenter(float bw, float bh, float aspect,
                                      float zoom, float cx, float cy) {
        float[] r = srcRect(bw, bh, aspect, zoom, cx, cy);
        if (!(bw > 0f) || !(bh > 0f)) return new float[]{0.5f, 0.5f};
        return new float[]{(r[0] + r[2]) / 2f / bw, (r[1] + r[3]) / 2f / bh};
    }

    /**
     * Matriks TextureView {sx,sy,tx,ty}: video mengisi view (aspect
     * fill) x zoom, titik crop (cx,cy) di tengah view, translasi
     * dijepit supaya tidak ada celah kosong. zoom=1,cx=cy=0,5 persis
     * crop tengah lama Nv145PlVid.
     */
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

    /** inSampleSize pangkat-2 agar sisi terpanjang <= maxPx. */
    public static int sampleSize(int w, int h, int maxPx) {
        int s = 1, m = Math.max(w, h);
        if (maxPx <= 0) maxPx = MAX_PX;
        while (m / (s * 2) >= maxPx) s *= 2;
        return s;
    }

    /**
     * Kotak video Kartu boleh tampil: mode video, overlay aktif,
     * layout Kartu, bukan Efisien, panel lirik tertutup, muka depan,
     * tidak sedang transisi putar, sudut drag kecil. Di luar itu
     * poster digambar di quad Canvas (kartu tetap padat/berputar,
     * belakang+badge utuh). Jeda TIDAK menyembunyikan (frame beku),
     * hanya memutarnya berhenti (playing()).
     */
    public static boolean videoShow(boolean modeVideo, boolean active,
                                    boolean layoutKartu, boolean efisien,
                                    boolean lyricsOpen, boolean kartuBack,
                                    boolean transition, float rotX, float rotY) {
        return modeVideo && active && layoutKartu && !efisien
                && !lyricsOpen && !kartuBack && !transition
                && Math.abs(rotX) <= VIDEO_MAX_ROT
                && Math.abs(rotY) <= VIDEO_MAX_ROT;
    }

    /** Decoder hanya jalan saat tampil DAN lagu diputar. */
    public static boolean playing(boolean show, boolean songPlaying) {
        return show && songPlaying;
    }
}
