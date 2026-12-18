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


public final class Nv108 {
    private Nv108() {}

    static final String TAG = "NovarioN";
    private static volatile long inOrderUntil = 0L;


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


    public static boolean isShuffleIcon(int icon) {
        return icon == 0x7f070239;
    }


    public static ListQueue inOrder(String title, List items) {
        try {
            if (inOrderUntil == 0L) return null;
            boolean active = SystemClock.uptimeMillis() <= inOrderUntil;
            inOrderUntil = 0L;
            if (!active || items == null) { Nv109.order = Nv109.ORDER_NONE; return null; }
            if (Nv109.order != Nv109.ORDER_NONE) return Nv109.orderedQueue(title, items);
            return new ListQueue(title, items, 0, 0L, Boolean.FALSE);
        } catch (Throwable t) {
            Log.w(TAG, "108 inOrder", t);
            return null;
        }
    }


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


    static final String[][] BANNED108 = {

            {"com.metrolist.music.ui.screens.settings.ComposableSingletons$PlayerSettingsKt", "lambda$487013316"},
    };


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


    static final Set<String> HIDDEN108 = new HashSet<String>(Arrays.asList(
            "content_language", "auto_download_on_like", "auto_download_on_like_desc",
            "check_for_updates", "check_for_updates_button", "check_for_updates_title", "web_update_check"));

    static boolean hideRoute(String route) {
        return route != null && (route.contains("settings/privacy") || route.contains("settings/updater"));
    }
}
