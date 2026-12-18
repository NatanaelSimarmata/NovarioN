package com.novarion.app.nv;

import android.os.SystemClock;
import android.util.Log;
import com.metrolist.music.playback.queues.ListQueue;
import com.metrolist.music.ui.screens.settings.SettingsTile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import kotlin.jvm.functions.Function0;

/**
 * 1.08 (Nova 16:53-17:38):
 *  - "Putar" (play in order) next to "Acak" on every song list whose floating button only had shuffle.
 *    The Play FAB runs the screen's own shuffle action with a one-shot flag; ListQueue.Companion.shuffled()
 *    then returns an in-order queue (start at the first song, list order as shown, shuffle OFF).
 *  - Settings hub: "Privasi dan riwayat" tile removed.
 *  - Removed settings rows: Content language, Auto-download on like (via Nv102 banned titles).
 */
public final class Nv108 {
    private Nv108() {}

    static final String TAG = "NovarioN";
    private static volatile long inOrderUntil = 0L;

    /** Wraps the screen's shuffle action: same action, but the next queue it builds is played in order. */
    public static Function0 wrap(final Function0 f) {
        if (f == null) return null;
        return new Function0() {
            public Object invoke() {
                inOrderUntil = SystemClock.uptimeMillis() + 8000L;
                try {
                    return f.invoke();
                } catch (RuntimeException e) {
                    inOrderUntil = 0L;
                    throw e;
                }
            }
        };
    }

    /** FAB icon of a list whose only floating action is shuffle. */
    public static boolean isShuffleIcon(int icon) {
        return icon == 0x7f070239;
    }

    /** Called first in ListQueue.Companion.shuffled(); non-null = use this queue instead. */
    public static ListQueue inOrder(String title, List items) {
        try {
            if (inOrderUntil == 0L) return null;
            boolean active = SystemClock.uptimeMillis() <= inOrderUntil;
            inOrderUntil = 0L;
            if (!active || items == null) { Nv109.order = Nv109.ORDER_NONE; return null; }
            if (Nv109.order != Nv109.ORDER_NONE) return Nv109.orderedQueue(title, items); // 1.09 long-press order
            return new ListQueue(title, items, 0, 0L, Boolean.FALSE);
        } catch (Throwable t) {
            Log.w(TAG, "108 inOrder", t);
            return null;
        }
    }

    // ------------------------------------------------------------------ Settings hub tiles
    private static List lastIn;
    private static List lastOut;

    public static List hubTiles(List tiles) {
        if (tiles == null) return null;
        try {
            if (tiles == lastIn && lastOut != null) return lastOut;
            ArrayList<Object> out = new ArrayList<Object>(tiles.size());
            boolean changed = false;
            for (Object o : tiles) {
                if (o instanceof SettingsTile) {
                    String r = ((SettingsTile) o).route;
                    if (r != null && r.contains("settings/privacy")) { changed = true; continue; }
                }
                out.add(o);
            }
            List res = changed ? Collections.unmodifiableList(out) : tiles;
            lastIn = tiles;
            lastOut = res;
            return res;
        } catch (Throwable t) {
            return tiles;
        }
    }

    // ------------------------------------------------------------------ removed settings rows
    static final String[][] BANNED108 = {
            // Pengaturan > Pemutar > "Unduh otomatis saat disukai" (Nova 17:38)
            {"com.metrolist.music.ui.screens.settings.ComposableSingletons$PlayerSettingsKt", "lambda$487013316"},
    };

    /** Appended to Nv102.banned() (identity set of title lambdas hidden from Nv102.group). */
    public static void moreBanned(Set set) {
        if (set == null) return;
        for (String[] b : BANNED108) {
            try {
                Object v = Class.forName(b[0]).getField(b[1]).get(null);
                if (v != null) set.add(v);
            } catch (Throwable t) {
                Log.w(TAG, "108 banned " + b[1], t);
            }
        }
    }

    /** Settings search: entries of rows removed in 1.08. */
    static final Set<String> HIDDEN108 = new HashSet<String>(Arrays.asList(
            "content_language", "auto_download_on_like", "auto_download_on_like_desc",
            "check_for_updates", "check_for_updates_button", "check_for_updates_title", "web_update_check"));

    static boolean hideRoute(String route) {
        return route != null && (route.contains("settings/privacy") || route.contains("settings/updater"));
    }
}
