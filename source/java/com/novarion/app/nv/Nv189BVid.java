package com.novarion.app.nv;

import android.app.Activity;
import android.graphics.SurfaceTexture;
import android.util.Log;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.23 r33 worker B task 4 (Video 4C): make the ORIGINAL player's
 * video TextureView fill the whole screen behind the NovarioN overlay.
 *
 * The video surface is owned by the original Compose player (ExoVideoPlayer
 * setVideoTextureView via AndroidView). We never reparent it (Compose owns
 * its lifecycle); while the Video layout is shown we set a centre-crop view
 * transform (scale + translation, pivot = view centre) and restore the exact
 * original transform when leaving it.
 *
 * 195 (Nova foto 12:56/12:36: video kecil, terpotong setengah, huruf
 * ter-crop, tidak bergerak): root cause gabungan patch193 — (1) transform
 * centre-crop fullscreen (skala ke tinggi decor) membuat frame 16:9
 * ter-crop besar, (2) Compose clipToBounds/clip di box thumbnail (~38%
 * tinggi layar) memotongnya jadi irisan setengah, (3) band opak overlay
 * dari ~52% menutup sisanya, (4) setDefaultBufferSize(decor portrait)
 * diulang tiap step 120 ms menyentuh SurfaceTexture terus-menerus.
 * Perbaikan: contain-fit utuh selebar layar di jendela Video (di bawah
 * pill atas, di atas baris lirik), clip Compose digate portrait
 * (patch195), band opak dihapus (latar blur sampul), buffer size TIDAK
 * disentuh lagi (produser MediaCodec menimpa default buffer size, jadi
 * tidak ada ketajaman yang hilang), transform hanya ditulis saat berubah.
 * clipChildren/clipToPadding leluhur tetap dimatikan (dipulihkan di
 * restore()). LayoutParams TIDAK diperbesar: Compose pemilik layout.
 *
 * The vinyl-centre clip (Nv145PlVid, inside the overlay) is excluded by
 * skipping the overlay subtree. PUBLIC: called from Nv145Pl (same package,
 * public keeps it cross-package safe).
 */
public final class Nv189BVid {
    private Nv189BVid() {}

    static final String TAG = "Nv189BVid";
    private static WeakReference<TextureView> CUR = new WeakReference<TextureView>(null);
    private static float oSx = 1f, oSy = 1f, oTx, oTy, oPx, oPy;
    private static boolean applied;
    // 193: saved ancestor clip state (parallel lists, weak refs)
    private static final List<WeakReference<ViewGroup>> CLIP_V = new ArrayList<WeakReference<ViewGroup>>();
    private static final List<boolean[]> CLIP_O = new ArrayList<boolean[]>();
    private static boolean oClipOutline;

    private static float lastS = -1f, lastTx, lastTy;

    /** Apply the contain transform (195) to the largest non-overlay TextureView. */
    public static void apply(Activity a, View overlay, float winTop, float winBottom) {
        try {
            if (a == null || a.getWindow() == null) return;
            View decor = a.getWindow().getDecorView();
            TextureView tv = CUR.get();
            if (tv == null || !tv.isAttachedToWindow() || tv.getWidth() <= 0) {
                tv = find(decor, overlay, null);
                if (tv == null) return;
                if (tv != CUR.get()) {
                    restore();   // a different surface: put the old one back first
                    CUR = new WeakReference<TextureView>(tv);
                    oSx = tv.getScaleX(); oSy = tv.getScaleY();
                    oTx = tv.getTranslationX(); oTy = tv.getTranslationY();
                    oPx = tv.getPivotX(); oPy = tv.getPivotY();
                    try { oClipOutline = tv.getClipToOutline(); } catch (Throwable ignored) { oClipOutline = false; }
                    applied = false;
                }
            }
            int[] loc = new int[2];
            tv.getLocationOnScreen(loc);
            // unscaled centre: location already includes our translation, so
            // derive the centre from the original translation instead.
            float cx = loc[0] - tv.getTranslationX() + oTx + tv.getWidth() / 2f;
            float cy = loc[1] - tv.getTranslationY() + oTy + tv.getHeight() / 2f;
            float[] f = Nv189BPure.videoContain(tv.getWidth(), tv.getHeight(), cx, cy,
                    decor.getWidth(), winTop, winBottom);
            // 195: write the transform only when it actually changes, so the
            // 120 ms controller step never churns invalidate/SurfaceTexture.
            if (!applied || Math.abs(f[0] - lastS) > 0.001f
                    || Math.abs(f[1] - lastTx) > 0.5f || Math.abs(f[2] - lastTy) > 0.5f) {
                tv.setPivotX(tv.getWidth() / 2f);
                tv.setPivotY(tv.getHeight() / 2f);
                tv.setScaleX(oSx * f[0]);
                tv.setScaleY(oSy * f[0]);
                tv.setTranslationX(oTx + f[1]);
                tv.setTranslationY(oTy + f[2]);
                lastS = f[0]; lastTx = f[1]; lastTy = f[2];
            }
            applied = true;
            unclip(tv);
        } catch (Throwable t) {
            Log.w(TAG, "apply", t);
        }
    }

    /** 193: disable clipping on every ancestor ViewGroup (saved once per view). */
    private static void unclip(TextureView tv) {
        try { tv.setClipToOutline(false); } catch (Throwable ignored) {}
        ViewParent p = tv.getParent();
        while (p instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) p;
            boolean known = false;
            for (WeakReference<ViewGroup> r : CLIP_V) if (r.get() == g) { known = true; break; }
            if (!known) {
                CLIP_V.add(new WeakReference<ViewGroup>(g));
                CLIP_O.add(new boolean[]{g.getClipChildren(), g.getClipToPadding()});
            }
            if (g.getClipChildren()) g.setClipChildren(false);
            if (g.getClipToPadding()) g.setClipToPadding(false);
            p = g.getParent();
        }
    }

    /** Restore the original transform/clip/buffer exactly (leaving Video / overlay hidden). */
    public static void restore() {
        try {
            TextureView tv = CUR.get();
            if (tv != null && applied) {
                tv.setScaleX(oSx); tv.setScaleY(oSy);
                tv.setTranslationX(oTx); tv.setTranslationY(oTy);
                tv.setPivotX(oPx); tv.setPivotY(oPy);
                try { tv.setClipToOutline(oClipOutline); } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
        // 193: restore ancestor clip flags exactly as found
        for (int i = 0; i < CLIP_V.size(); i++) {
            try {
                ViewGroup g = CLIP_V.get(i).get();
                boolean[] o = CLIP_O.get(i);
                if (g != null && o != null) { g.setClipChildren(o[0]); g.setClipToPadding(o[1]); }
            } catch (Throwable ignored) {}
        }
        CLIP_V.clear(); CLIP_O.clear();
        applied = false;
        lastS = -1f;
        CUR = new WeakReference<TextureView>(null);
    }

    /** Largest TextureView outside the overlay subtree (the song video, not the vinyl-centre clip). */
    private static TextureView find(View v, View skip, TextureView best) {
        if (v == null || v == skip) return best;
        if (v instanceof TextureView && v.getVisibility() == View.VISIBLE
                && v.getWidth() > 0 && v.getHeight() > 0) {
            if (best == null || (long) v.getWidth() * v.getHeight()
                    > (long) best.getWidth() * best.getHeight()) best = (TextureView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) best = find(g.getChildAt(i), skip, best);
        }
        return best;
    }
}
