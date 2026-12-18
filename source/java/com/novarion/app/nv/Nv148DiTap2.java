package com.novarion.app.nv;

import android.util.Log;
import com.metrolist.music.ui.component.BottomSheetState;

/** 1.11 vc48 task 5: after the island opened NovarioN, expand the player sheet (now-playing screen). The app has no
 *  "open player" intent, so the live player BottomSheetState captured by Nv145Pl.sheets() is expanded once it exists
 *  (retries for ~3 s while the activity comes to the front / is created). */
final class Nv148DiTap2 {
    private Nv148DiTap2() {}
    static volatile int gen;

    static void expandPlayerSoon() {
        final int g = ++gen;
        for (final long d : new long[]{350, 700, 1200, 2000, 3000}) {
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                if (g != gen) return;
                try {
                    BottomSheetState s = Nv145Pl.PLAYER.get();
                    if (s == null) return;
                    s.expandSoft();
                    gen++;   // done: stop the remaining retries
                } catch (Throwable t) { Log.w("Nv148DiTap2", "expand", t); }
            } }, d);
        }
    }
}
