package com.novarion.app.nv;

import android.app.Activity;
import android.graphics.Rect;
import android.util.DisplayMetrics;
import android.view.View;


public final class Nv159Pip {
    private Nv159Pip() {}


    public static Rect hint(Activity a, View srcView, int videoW, int videoH, float pixelAspect) {
        try {
            if (a == null || srcView == null) return null;
            Rect src = new Rect();
            if (!srcView.getGlobalVisibleRect(src) || src.width() <= 0 || src.height() <= 0) return null;
            DisplayMetrics dm = a.getResources().getDisplayMetrics();
            int[] r = Nv159PipPure.hintRect(src.left, src.top, src.right, src.bottom,
                    dm.widthPixels, dm.heightPixels, dm.density,
                    Nv159PipPure.aspectOf(videoW, videoH, pixelAspect));
            return r == null ? null : new Rect(r[0], r[1], r[2], r[3]);
        } catch (Throwable t) { return null; }
    }
}
