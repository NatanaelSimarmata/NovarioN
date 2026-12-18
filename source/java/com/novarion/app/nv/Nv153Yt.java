package com.novarion.app.nv;

import android.app.Activity;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleRegistry;
import androidx.navigation.NavBackStackEntry;

/**
 * 1.23 r2 (vc23, fix build) worker "yt": strings + small helpers for
 *  - task 1  (phone item 6 Nt): live DVR messages (Nv140PlEngine / Nv140PlView),
 *  - task 18a/c: ⚙ settings hub over the YouTube mode without the music page flashing, mini video keeps playing (Nv152Yt),
 *  - task 18b: phone Back on the watch page = ˅ (mini tab) (Nv140YtWatch.WPage.goBack).
 */
public final class Nv153Yt {
    private Nv153Yt() {}

    static final String TAG = "Nv153Yt";

    /** Hide the mode window at the latest this long after the hub entry appeared, even if RESUMED was not seen. */
    static final long HIDE_FALLBACK_MS = 1500;

    static {
        try {
            Nv105T.p("yt153_dvr_failed", "This live can't be rewound on this phone — back to LIVE",
                    "Live ini tidak bisa dimundurkan di HP ini — kembali ke LIVE",
                    "Impossible de revenir en arrière dans ce direct sur ce téléphone — retour au DIRECT",
                    "Ezen a telefonon ez az élő adás nem tekerhető vissza — vissza az élőhöz",
                    "このスマホではこのライブを巻き戻せません — ライブに戻ります",
                    "呢部手機唔可以倒帶呢個直播 — 返回直播");
            Nv105T.p("yt153_dvr_none", "This live can't be rewound",
                    "Live ini tidak bisa diputar mundur",
                    "Ce direct ne peut pas être rembobiné",
                    "Ez az élő adás nem tekerhető vissza",
                    "このライブは巻き戻しできません",
                    "呢個直播唔可以倒帶");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { try { return Nv105T.t(k); } catch (Throwable e) { return k; } }

    // ------------------------------------------------------------------ task 18b
    /** Phone Back on the watch page minimizes (like ˅) whenever a mini host exists. */
    static boolean backMinimizes(Nv140YtWatch.WPage p) {
        try {
            if (p == null || p.minimized || p.pv == null || p.pv.fullscreen) return false;
            return Nv140YtWatch.miniHost(p.a, null) != null;
        } catch (Throwable t) { Log.w(TAG, "backMin", t); return false; }
    }

    // ------------------------------------------------------------------ task 18c
    /**
     * The YouTube mode window is about to be hidden behind the NovarioN settings hub: a floating mini video living in it
     * moves to the Activity's own content layer (the 1.07 "outside" place, above the hub) WITHOUT pausing.
     * Nv152Yt.resume -> Nv140YtWatch.adoptMini() moves it back into the mode window.
     */
    static void miniOut(Activity a) {
        try {
            Nv140YtWatch.WPage p = Nv140YtWatch.CUR.get();
            if (a == null || p == null || !p.minimized || p.mini == null) return;
            View c = a.findViewById(android.R.id.content);
            if (c instanceof FrameLayout && c.isAttachedToWindow()) p.mini.moveTo((FrameLayout) c, true);
        } catch (Throwable t) { Log.w(TAG, "miniOut", t); }
    }

    // ------------------------------------------------------------------ task 18a
    /** Compose NavHost moves an entry to RESUMED only after its enter transition finished. */
    static boolean resumed(NavBackStackEntry e) {
        try {
            Lifecycle l = e.getLifecycle();
            if (!(l instanceof LifecycleRegistry)) return false;
            Object st = ((LifecycleRegistry) l).state;               // Lifecycle$State (enum; its name is kept, smali: const-string "RESUMED")
            return st instanceof Enum && "RESUMED".equals(((Enum) st).name());
        } catch (Throwable t) { return false; }
    }
}
