package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;

/**
 * 305 (Nova 2026-12-17 13:02): menu Cover & record + "Sampul Kartu"
 * foto/video sendiri maks 7,3 detik + crop, untuk SEMUA lagu
 * (pola Record centre). Bukan double: Record centre = tengah
 * Piringan (file centre), tema galeri = latar aplikasi;
 * yang ini hanya muka depan mode Kartu, file +
 * pref sendiri (kartu.jpg/mp4/poster). Picker + trim 7,3 dtk
 * memakai ulang Nv145Trim yang sama persis. Reset kembali ke
 * sampul album asli. Piringan/Clasic tidak berubah.
 */
public final class Nv305Kartu {
    private Nv305Kartu() {}

    static final String TAG = "Nv305Kartu";
    static final String K_MODE = "pl305_mode", K_ZOOM = "pl305_zoom",
            K_CX = "pl305_cx", K_CY = "pl305_cy", K_AT = "pl305_at";

    static {
        Nv105T.p("pl305_kartu", "Card cover", "Sampul Kartu", "Pochette Carte",
                "Kártya borító", "カードカバー", "卡片封面");
        Nv105T.p("pl305_crop", "Adjust crop", "Atur crop", "Ajuster le recadrage",
                "Vágás igazítása", "切り抜きを調整", "調整裁切");
        Nv105T.p("pl305_crop_sub", "Drag to move, pinch or use −/+ to zoom. Fits the card shape.",
                "Geser untuk memindah, cubit atau pakai −/+ untuk zoom. Pas bentuk kartu.",
                "Glissez pour déplacer, pincez ou −/+ pour zoomer. Au format de la carte.",
                "Húzd a mozgatáshoz, csippents vagy −/+ a zoomhoz. A kártya formájához igazítva.",
                "ドラッグで移動、ピンチまたは−/+でズーム。カードの形に合わせます。",
                "拖曳移動，雙指縮放或用 −/+。配合卡片形狀。");
        Nv105T.p("pl305_saved", "Card cover updated", "Sampul Kartu diperbarui",
                "Pochette Carte mise à jour", "Kártya borító frissítve",
                "カードカバーを更新しました", "已更新卡片封面");
        Nv105T.p("pl305_use", "Use", "Gunakan", "Utiliser", "Használat", "使用", "使用");
        Nv105T.p("pl305_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
    }

    static String t(String k) { return Nv105T.t(k); }
    static SharedPreferences sp() { return NvCtx.prefs(); }

    // ================================================================== prefs + files
    static File dir(Context c) { return Nv145Pl.dir(c); }
    static File file(Context c, boolean video) {
        return new File(dir(c), video ? "kartu.mp4" : "kartu.jpg");
    }
    static File posterFile(Context c) { return new File(dir(c), "kartu_poster.jpg"); }

    /** Efektif: file hilang/kosong -> sampul album (tidak pernah kosong). */
    static int mode(Context c) {
        try {
            int raw = sp().getInt(K_MODE, Nv305KartuPure.MODE_COVER);
            boolean ok = false;
            if (raw == Nv305KartuPure.MODE_PHOTO || raw == Nv305KartuPure.MODE_VIDEO) {
                File f = file(c, raw == Nv305KartuPure.MODE_VIDEO);
                ok = f.exists() && f.length() > 0;
            }
            return Nv305KartuPure.mode(raw, ok);
        } catch (Throwable t) { return Nv305KartuPure.MODE_COVER; }
    }

    static float zoom() {
        try { return Nv305KartuPure.clampZoom(sp().getFloat(K_ZOOM, 1f)); }
        catch (Throwable t) { return 1f; }
    }
    static float cx() {
        try { return Nv305KartuPure.clamp01(sp().getFloat(K_CX, 0.5f)); }
        catch (Throwable t) { return 0.5f; }
    }
    static float cy() {
        try { return Nv305KartuPure.clamp01(sp().getFloat(K_CY, 0.5f)); }
        catch (Throwable t) { return 0.5f; }
    }
    static long stamp(Context c) {
        try {
            long at = sp().getLong(K_AT, 0L);
            File f = file(c, true);
            long m = f.exists() ? f.lastModified() : 0L;
            f = file(c, false);
            if (f.exists()) m = Math.max(m, f.lastModified());
            return at * 31L + m;
        } catch (Throwable t) { return 0L; }
    }

    /** Baris menu: "Sampul album/Foto sendiri/Video sendiri · untuk semua lagu"
     *  (string Record centre dipakai ulang, tidak double). */
    static String desc() {
        Context c = NvCtx.ctx();
        int m = c == null ? Nv305KartuPure.MODE_COVER : mode(c);
        String s = m == Nv305KartuPure.MODE_PHOTO ? t("pl145_center_photo")
                : m == Nv305KartuPure.MODE_VIDEO ? t("pl145_center_video")
                : t("pl145_center_cover");
        return s + " · " + t("pl145_center_all");
    }

    static void notifyChanged() {
        try {
            Nv145PlView v = Nv145Pl.view();
            if (v != null) v.kartuChanged();
        } catch (Throwable ignored) {}
        Nv145Pl.changed();
    }

    // ================================================================== menu dialog
    static void choose(final Activity a) {
        if (a == null || Nv159Set.guard()) return;   // Efisien terkunci seperti baris lain
        final boolean custom = mode(a) != Nv305KartuPure.MODE_COVER;
        String[] items = custom
                ? new String[]{t("pl145_pick"), t("pl305_crop"), t("pl145_reset")}
                : new String[]{t("pl145_pick")};
        Nv158Set.choice(a, t("pl305_kartu"), items, null, -1,
                new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (w == 0) pick(a);
                        else if (w == 1) cropDialog(a);
                        else reset(a);
                    }
                });
    }

    static void pick(final Activity a) {
        try {
            NvUtil.toast(t("pl145_pick_hint"));   // "Video maks 7,3 detik…"
            Nv145Trim.pick(a, dir(a), "pick305", Nv145Trim.MAX_MS, new Nv145Trim.Cb() {
                public void done(final File f, final boolean isVideo) {
                    Nv145Pl.MAIN.post(new Runnable() {
                        public void run() { adopt(a, f, isVideo); }
                    });
                }
                public void cancel() {}
            });
        } catch (Throwable t) { Log.w(TAG, "pick", t); }
    }

    /** File pilihan -> kartu.jpg/mp4 (yang lain dihapus), crop direset
     *  ke tengah, poster video dibuat, lalu editor crop dibuka. */
    static void adopt(final Activity a, File f, final boolean isVideo) {
        try {
            if (f == null || !f.exists() || f.length() == 0) return;
            File dst = file(a, isVideo), other = file(a, !isVideo);
            if (!f.getPath().equals(dst.getPath())) {
                if (dst.exists()) dst.delete();
                if (!f.renameTo(dst)) { Nv145Pl.copy(f, dst); f.delete(); }
            }
            if (other.exists()) other.delete();
            if (!isVideo) posterFile(a).delete();
            sp().edit().putInt(K_MODE, isVideo ? Nv305KartuPure.MODE_VIDEO
                            : Nv305KartuPure.MODE_PHOTO)
                    .putFloat(K_ZOOM, 1f).putFloat(K_CX, 0.5f).putFloat(K_CY, 0.5f)
                    .putLong(K_AT, System.currentTimeMillis()).apply();
            NvUtil.toast(t("pl305_saved"));
            notifyChanged();
            if (isVideo) {
                // poster = frame pertama: muka kartu saat flip/transisi/
                // jeda/Efisien + pantulan air (video tidak perlu decode)
                final File v = dst, p = posterFile(a);
                NvUtil.NET.execute(new Runnable() { public void run() {
                    try { Nv145Trim.frame(v, p); } catch (Throwable ignored) {}
                    Nv145Pl.MAIN.post(new Runnable() { public void run() {
                        notifyChanged();
                        Activity cur = NvCtx.activity();
                        cropDialog(cur != null ? cur : a);
                    }});
                }});
            } else {
                cropDialog(a);
            }
        } catch (Throwable t) { Log.w(TAG, "adopt", t); }
    }

    static void reset(Context a) {
        try {
            sp().edit().putInt(K_MODE, Nv305KartuPure.MODE_COVER)
                    .putFloat(K_ZOOM, 1f).putFloat(K_CX, 0.5f).putFloat(K_CY, 0.5f)
                    .putLong(K_AT, System.currentTimeMillis()).apply();
            file(a, true).delete();
            file(a, false).delete();
            posterFile(a).delete();
            notifyChanged();
        } catch (Throwable t) { Log.w(TAG, "reset", t); }
    }

    // ================================================================== crop editor
    /** Aspek bingkai editor = aspek kartu nyata bila overlay ada. */
    static float aspect() {
        try {
            Nv145PlView v = Nv145Pl.view();
            if (v != null) {
                float ar = v.kartuAspect();
                if (ar > 0.4f && ar < 2.5f) return ar;
            }
        } catch (Throwable ignored) {}
        return 1.15f;
    }

    static void cropDialog(final Activity a) {
        if (a == null || a.isFinishing()) return;
        final int m = mode(a);
        if (m == Nv305KartuPure.MODE_COVER) return;
        final File src = m == Nv305KartuPure.MODE_VIDEO ? posterFile(a) : file(a, false);
        final float asp = aspect();
        final int acc = Nv145Trim.accent();
        // decode seukuran kartu saja (hemat memori), di latar
        NvUtil.IMG.execute(new Runnable() { public void run() {
            Bitmap b = null;
            try {
                if (src.exists()) {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inJustDecodeBounds = true;
                    BitmapFactory.decodeFile(src.getPath(), o);
                    int ss = Nv305KartuPure.sampleSize(
                            o.outWidth, o.outHeight, Nv305KartuPure.MAX_PX);
                    o = new BitmapFactory.Options();
                    o.inSampleSize = ss;
                    b = BitmapFactory.decodeFile(src.getPath(), o);
                }
            } catch (Throwable t) { Log.w(TAG, "crop bmp", t); }
            final Bitmap fb = b;
            Nv145Pl.MAIN.post(new Runnable() { public void run() {
                if (fb == null) { NvUtil.toast(t("th145_trim_fail")); return; }
                showCrop(a, fb, asp, acc);
            }});
        }});
    }

    static void showCrop(final Activity a, final Bitmap bmp, float asp, int acc) {
        if (a.isFinishing()) return;
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        int pd = NvUtil.dp(a, 18);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pd, pd, pd, NvUtil.dp(a, 14));
        GradientDrawable bg = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xF51A1830, 0xF50C0C16});
        float rr = NvUtil.dp(a, 26);
        bg.setCornerRadii(new float[]{rr, rr, rr, rr, 0, 0, 0, 0});
        bg.setStroke(NvUtil.dp(a, 1), (acc & 0xFFFFFF) | 0x55000000);
        root.setBackground(bg);

        TextView title = new TextView(a);
        title.setText(t("pl305_crop"));
        title.setTextColor(0xFFF4F2FF); title.setTextSize(19);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        root.addView(title);
        TextView sub = new TextView(a);
        sub.setText(t("pl305_crop_sub"));
        sub.setTextColor(0xB8E8E6F5); sub.setTextSize(13);
        sub.setPadding(0, NvUtil.dp(a, 4), 0, NvUtil.dp(a, 12));
        root.addView(sub);

        final CropView cv = new CropView(a, bmp, asp, acc, zoom(), cx(), cy());
        int fw = a.getResources().getDisplayMetrics().widthPixels - pd * 2;
        int fh = Math.round(fw / asp);
        root.addView(cv, new LinearLayout.LayoutParams(-1, fh));

        LinearLayout zr = new LinearLayout(a);
        zr.setOrientation(LinearLayout.HORIZONTAL);
        zr.setGravity(Gravity.CENTER);
        zr.setPadding(0, NvUtil.dp(a, 12), 0, 0);
        TextView minus = Nv145Trim.button(a, "−", false, acc);
        TextView plus = Nv145Trim.button(a, "+", false, acc);
        LinearLayout.LayoutParams zb = new LinearLayout.LayoutParams(
                NvUtil.dp(a, 64), NvUtil.dp(a, 44));
        zb.rightMargin = NvUtil.dp(a, 6);
        LinearLayout.LayoutParams zb2 = new LinearLayout.LayoutParams(
                NvUtil.dp(a, 64), NvUtil.dp(a, 44));
        zb2.leftMargin = NvUtil.dp(a, 6);
        zr.addView(minus, zb); zr.addView(plus, zb2);
        root.addView(zr);
        minus.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { cv.zoomBy(0.85f); }
        });
        plus.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { cv.zoomBy(1.18f); }
        });

        LinearLayout br = new LinearLayout(a);
        br.setOrientation(LinearLayout.HORIZONTAL);
        br.setPadding(0, NvUtil.dp(a, 14), 0, 0);
        TextView cancel = Nv145Trim.button(a, t("pl305_cancel"), false, acc);
        TextView use = Nv145Trim.button(a, t("pl305_use"), true, acc);
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, NvUtil.dp(a, 48), 1f);
        b1.rightMargin = NvUtil.dp(a, 6);
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0, NvUtil.dp(a, 48), 1f);
        b2.leftMargin = NvUtil.dp(a, 6);
        br.addView(cancel, b1); br.addView(use, b2);
        root.addView(br);
        cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); }
        });
        use.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                float[] c = Nv305KartuPure.clampCenter(bmp.getWidth(), bmp.getHeight(),
                        cv.asp, cv.zoom, cv.cx, cv.cy);
                sp().edit().putFloat(K_ZOOM, Nv305KartuPure.clampZoom(cv.zoom))
                        .putFloat(K_CX, c[0]).putFloat(K_CY, c[1])
                        .putLong(K_AT, System.currentTimeMillis()).apply();
                d.dismiss();
                NvUtil.toast(t("pl305_saved"));
                notifyChanged();
            }
        });

        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.55f);
        }
        d.show();
    }

    /** Bingkai crop bentuk kartu: gambar digeser (drag) + zoom
     *  (cubit / tombol), selalu menutupi bingkai penuh. */
    public static final class CropView extends View {
        final Bitmap bmp; final float asp; final int acc;
        float zoom, cx, cy;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Path clip = new Path();
        final RectF dst = new RectF();
        final ScaleGestureDetector sgd;
        float downX, downY, downCx, downCy;
        boolean scaling;

        public CropView(Context c, Bitmap bmp, float asp, int acc,
                        float zoom, float cx, float cy) {
            super(c);
            this.bmp = bmp; this.asp = asp; this.acc = acc;
            this.zoom = Nv305KartuPure.clampZoom(zoom);
            float[] cc = Nv305KartuPure.clampCenter(
                    bmp.getWidth(), bmp.getHeight(), asp, this.zoom, cx, cy);
            this.cx = cc[0]; this.cy = cc[1];
            sgd = new ScaleGestureDetector(c,
                    new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                        public boolean onScale(ScaleGestureDetector s) {
                            zoomBy(s.getScaleFactor());
                            return true;
                        }
                        public boolean onScaleBegin(ScaleGestureDetector s) {
                            scaling = true; return true;
                        }
                        public void onScaleEnd(ScaleGestureDetector s) {
                            scaling = false;
                        }
                    });
        }

        void zoomBy(float f) {
            if (!(f > 0f)) return;
            zoom = Nv305KartuPure.clampZoom(zoom * f);
            float[] cc = Nv305KartuPure.clampCenter(
                    bmp.getWidth(), bmp.getHeight(), asp, zoom, cx, cy);
            cx = cc[0]; cy = cc[1];
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            float rad = NvUtil.dp(getContext(), 18);
            clip.reset();
            clip.addRoundRect(new RectF(0, 0, w, h), rad, rad, Path.Direction.CW);
            int sc = c.save();
            c.clipPath(clip);
            p.setColor(0xFF000000);
            c.drawRect(0, 0, w, h, p);
            float[] r = Nv305KartuPure.srcRect(
                    bmp.getWidth(), bmp.getHeight(), asp, zoom, cx, cy);
            dst.set(0, 0, w, h);
            c.drawBitmap(bmp, new android.graphics.Rect(
                    Math.round(r[0]), Math.round(r[1]),
                    Math.round(r[2]), Math.round(r[3])), dst, p);
            c.restoreToCount(sc);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(NvUtil.dp(getContext(), 2));
            p.setColor((acc & 0xFFFFFF) | 0xAA000000);
            c.drawRoundRect(new RectF(1, 1, w - 1, h - 1), rad, rad, p);
            p.setStyle(Paint.Style.FILL);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            getParent().requestDisallowInterceptTouchEvent(true);
            sgd.onTouchEvent(e);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getX(); downY = e.getY();
                    downCx = cx; downCy = cy;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (!scaling && e.getPointerCount() == 1 && getWidth() > 0) {
                        float[] r = Nv305KartuPure.srcRect(bmp.getWidth(),
                                bmp.getHeight(), asp, zoom, downCx, downCy);
                        float fx = (r[2] - r[0]) / bmp.getWidth();
                        float fy = (r[3] - r[1]) / bmp.getHeight();
                        cx = downCx - (e.getX() - downX) / getWidth() * fx;
                        cy = downCy - (e.getY() - downY) / getHeight() * fy;
                        float[] cc = Nv305KartuPure.clampCenter(bmp.getWidth(),
                                bmp.getHeight(), asp, zoom, cx, cy);
                        cx = cc[0]; cy = cc[1];
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    return true;
            }
            return super.onTouchEvent(e);
        }
    }

    /**
     * Kotak video Kartu di atas Face: isi TextureView di-clip ke
     * quad kartu (koordinat lokal kotak), jadi video tidak pernah
     * keluar bentuk kartu. Tidak bisa disentuh (sentuh jatuh ke
     * Face: drag putar kartu tetap jalan).
     */
    public static final class Box extends FrameLayout {
        final Path quad = new Path();
        boolean hasQuad;

        public Box(Context c) {
            super(c);
            setClickable(false);
            setFocusable(false);
            setWillNotDraw(false);
        }

        public void setQuad(float[] q, float ox, float oy) {
            quad.reset();
            quad.moveTo(q[0] - ox, q[1] - oy);
            quad.lineTo(q[2] - ox, q[3] - oy);
            quad.lineTo(q[4] - ox, q[5] - oy);
            quad.lineTo(q[6] - ox, q[7] - oy);
            quad.close();
            hasQuad = true;
            invalidate();
        }

        @Override protected void dispatchDraw(Canvas c) {
            if (!hasQuad) { super.dispatchDraw(c); return; }
            int sc = c.save();
            c.clipPath(quad);
            super.dispatchDraw(c);
            c.restoreToCount(sc);
        }

        @Override public boolean onTouchEvent(MotionEvent e) { return false; }
        @Override public boolean onInterceptTouchEvent(MotionEvent e) { return false; }
    }
}
