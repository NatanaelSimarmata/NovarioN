package com.novarion.app.nv;

import android.app.Activity;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyEvent;
import com.metrolist.music.ui.component.BottomSheetState;

/**
 * NovarioN 1.15 patch201: deterministic hardware Back for the player.
 * Nova video 2026-12-15 13:47: Back button pressed repeatedly at the bottom
 * right, the full player only shrank to mini after ~6 seconds. The dispatcher
 * callback path (Nv168Back) plus Compose handlers can bury/yield a press
 * depending on registration order and stale menu/queue state, and the
 * patch199 layer pre-warm could not fix a press that never started a collapse.
 * MainActivity.dispatchKeyEvent (patch201 smali) now asks here FIRST, before
 * the window/dispatcher: one Back press while the player is visibly expanded
 * (progress > 0.35, Piringan or Gambar) directly starts the verified collapse
 * to mini on that same press. A visibly open queue (> 0.5) collapses first; a
 * menu over the expanded player closes first; a second press mid-collapse is
 * consumed so it cannot navigate underneath. Everything else (mini player,
 * chat, YouTube mode, search, dialogs in their own window, predictive
 * gesture via the dispatcher callback) is untouched. PUBLIC: called
 * cross-package from patched MainActivity smali.
 */
public final class Nv201Back {
    private Nv201Back() {}

    static final String TAG = "Nv201Back";
    private static boolean consumedDown;

    private static BottomSheetState player() {
        return Nv168Back.latest(Nv145Pl.PLAYER.get());
    }

    private static BottomSheetState queue() {
        return Nv168Back.latest(Nv145Pl.QUEUE.get());
    }

    private static float progress(BottomSheetState s) {
        try { return s != null ? s.getProgress() : 0f; } catch (Throwable t) { return 0f; }
    }

    /**
     * 279: following hanya menelan Back selama collapse benar-benar
     * berjalan (segar <= 3000 ms, player di atas mini, atau jari masih
     * menyeret). following basi — loop follow overlay mati karena view
     * ter-detach/diganti/jendela tak terlihat — dulu menelan Back
     * selamanya di mana pun (termasuk Beranda/mini): ours() true tanpa
     * syarat, act() no-op. Sekarang dibersihkan dan tekanan dinilai
     * normal. Jalur T (ACTION_DOWN/menu/antrean/lirik/collapse) utuh.
     */
    private static boolean followLive() {
        float pr = progress(player());
        long now = SystemClock.uptimeMillis();
        if (Nv279BackPure.followSwallows(Nv145Pl.following,
                Nv145Pl.followingSinceMs, now, pr, Nv145Pl.dragging)) return true;
        if (Nv279BackPure.followStale(Nv145Pl.following,
                Nv145Pl.followingSinceMs, now, pr, Nv145Pl.dragging))
            Nv145Pl.setFollowing(false);                  // basi: jangan telan Back lagi
        return false;
    }

    /** True when this Back press belongs to the player layer, not navigation. */
    static boolean ours() {
        if (followLive()) return true;                    // mid-collapse: swallow, never navigate under it
        if (progress(queue()) > 0.5f) return true;        // visibly open queue first
        return progress(player()) > 0.35f;                // visibly expanded player (Piringan/Gambar)
    }

    private static void act() {
        BottomSheetState q = queue();
        BottomSheetState p = player();
        if (followLive()) return;                         // already collapsing (279: basi tidak memblokir)
        if (progress(p) > 0.35f) {
            boolean menu = false;
            try { menu = Nv151Ly.menuVisible(); } catch (Throwable ignored) {}
            if (menu) {   // menu over player closes first (unchanged T rule)
                Nv151Ly.forceHideMenu();
                // 258: bring the overlay back on the next controller step
                // immediately, not up to 120 ms later — the gap read as
                // "Back macet" after closing the lyrics menu in 1.34.
                try { Nv145Pl.kick(); } catch (Throwable ignored) {}
                return;
            }
        }
        if (q != null && q != p && progress(q) > 0.5f) {
            Nv169Back.collapseVerified(q);                // queue first, directly
            return;
        }
        // 261: wide lyrics close first, back to its layer; player stays open
        if (p != null && progress(p) > 0.35f && Nv145Pl.closeWideLyrics()) return;
        if (p != null && progress(p) > 0.35f) Nv169Back.collapseVerified(p);
    }

    /** MainActivity.dispatchKeyEvent hook. True = consumed here. Never throws. */
    public static boolean dispatch(Activity a, KeyEvent e) {
        try {
            if (e == null || e.getKeyCode() != KeyEvent.KEYCODE_BACK) return false;
            if (e.getAction() == KeyEvent.ACTION_DOWN) {
                // 204: act on DOWN, not UP — waiting for release added the
                // whole press duration to the response Nova feels.
                consumedDown = ours();
                if (consumedDown && e.getRepeatCount() == 0) act();
                return consumedDown;
            }
            if (e.getAction() == KeyEvent.ACTION_UP) {
                boolean ours = consumedDown;
                consumedDown = false;
                return ours;   // already acted on DOWN; just swallow the UP
            }
            return false;
        } catch (Throwable t) {
            Log.w(TAG, "dispatch", t);
            // 279: DOWN yang gagal di sini diteruskan ke super; UP-nya
            // juga harus sampai ke super/dispatcher atau Back tidak
            // pernah selesai (consumedDown tertinggal true menelan UP).
            consumedDown = false;
            return false;   // never break Back entirely: dispatcher fallback remains
        }
    }
}
