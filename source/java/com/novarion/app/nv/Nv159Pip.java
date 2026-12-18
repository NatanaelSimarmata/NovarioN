package com.novarion.app.nv;

import android.app.Activity;
import android.graphics.Rect;
import android.util.DisplayMetrics;
import android.view.View;

/**
 * 1.23 r8 #1 (worker pip): PiP window too big -> small like the in-app Back/^ mini player.
 * The size itself is decided by the system from MainActivity's manifest <layout> min size
 * (patch159_pip.py shrinks it to 108x108dp; proof + formula in Nv159PipPure). This class only
 * supplies the second lever: a mini-sized source-rect hint instead of r7's full-width watch
 * player rect, for OEM PiP implementations that size/place from the hint and for a shrink
 * animation that lands at mini size. Everything else about r7 PiP is unchanged.
 */
public final class Nv159Pip {
    private Nv159Pip() {}

    /**
     * Mini-sized source-rect hint for entering PiP from srcView (watch player or mini card),
     * or null when it cannot be computed (caller omits the hint, exactly as r7 did then).
     */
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
