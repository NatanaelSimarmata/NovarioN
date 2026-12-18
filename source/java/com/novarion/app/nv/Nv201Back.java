package com.novarion.app.nv;

import android.app.Activity;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyEvent;
import com.metrolist.music.ui.component.BottomSheetState;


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


    private static boolean followLive() {
        float pr = progress(player());
        long now = SystemClock.uptimeMillis();
        if (Nv279BackPure.followSwallows(Nv145Pl.following,
                Nv145Pl.followingSinceMs, now, pr, Nv145Pl.dragging)) return true;
        if (Nv279BackPure.followStale(Nv145Pl.following,
                Nv145Pl.followingSinceMs, now, pr, Nv145Pl.dragging))
            Nv145Pl.setFollowing(false);
        return false;
    }


    static boolean ours() {
        if (followLive()) return true;
        if (progress(queue()) > 0.5f) return true;
        return progress(player()) > 0.35f;
    }

    private static void act() {
        BottomSheetState q = queue();
        BottomSheetState p = player();
        if (followLive()) return;
        if (progress(p) > 0.35f) {
            boolean menu = false;
            try { menu = Nv151Ly.menuVisible(); } catch (Throwable ignored) {}
            if (menu) {
                Nv151Ly.forceHideMenu();


                try { Nv145Pl.kick(); } catch (Throwable ignored) {}
                return;
            }
        }
        if (q != null && q != p && progress(q) > 0.5f) {
            Nv169Back.collapseVerified(q);
            return;
        }

        if (p != null && progress(p) > 0.35f && Nv145Pl.closeWideLyrics()) return;
        if (p != null && progress(p) > 0.35f) Nv169Back.collapseVerified(p);
    }


    public static boolean dispatch(Activity a, KeyEvent e) {
        try {
            if (e == null || e.getKeyCode() != KeyEvent.KEYCODE_BACK) return false;
            if (e.getAction() == KeyEvent.ACTION_DOWN) {


                consumedDown = ours();
                if (consumedDown && e.getRepeatCount() == 0) act();
                return consumedDown;
            }
            if (e.getAction() == KeyEvent.ACTION_UP) {
                boolean ours = consumedDown;
                consumedDown = false;
                return ours;
            }
            return false;
        } catch (Throwable t) {
            Log.w(TAG, "dispatch", t);


            consumedDown = false;
            return false;
        }
    }
}
