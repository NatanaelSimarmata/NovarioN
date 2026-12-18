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


public final class Nv189BVid {
    private Nv189BVid() {}

    static final String TAG = "Nv189BVid";
    private static WeakReference<TextureView> CUR = new WeakReference<TextureView>(null);
    private static float oSx = 1f, oSy = 1f, oTx, oTy, oPx, oPy;
    private static boolean applied;

    private static final List<WeakReference<ViewGroup>> CLIP_V = new ArrayList<WeakReference<ViewGroup>>();
    private static final List<boolean[]> CLIP_O = new ArrayList<boolean[]>();
    private static boolean oClipOutline;

    private static float lastS = -1f, lastTx, lastTy;


    public static void apply(Activity a, View overlay, float winTop, float winBottom) {
        try {
            if (a == null || a.getWindow() == null) return;
            View decor = a.getWindow().getDecorView();
            TextureView tv = CUR.get();
            if (tv == null || !tv.isAttachedToWindow() || tv.getWidth() <= 0) {
                tv = find(decor, overlay, null);
                if (tv == null) return;
                if (tv != CUR.get()) {
                    restore();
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


            float cx = loc[0] - tv.getTranslationX() + oTx + tv.getWidth() / 2f;
            float cy = loc[1] - tv.getTranslationY() + oTy + tv.getHeight() / 2f;
            float[] f = Nv189BPure.videoContain(tv.getWidth(), tv.getHeight(), cx, cy,
                    decor.getWidth(), winTop, winBottom);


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
