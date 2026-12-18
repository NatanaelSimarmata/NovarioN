package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.util.Log;
import androidx.compose.foundation.IndicationNodeFactory;
import androidx.compose.foundation.interaction.MutableInteractionSourceImpl;
import androidx.compose.ui.Modifier;
import androidx.compose.ui.semantics.Role;
import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayerImpl;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;

/**
 * NovarioN 1.14 item 6: long-press on the player screen's own shuffle button -> the same 3 choices as the list
 * buttons (1.09): ⤨ Acak, ↓↓ Urutan menurun, ↑↑ Urutan naik. The playing song never restarts: the queue around it
 * is reordered in place (ExoPlayer keeps the current item playing while others are removed / inserted).
 *
 * Hook: material3 IconButtonImpl's clickable-O2vRcR0$default -> iconClick(). Only the player shuffle toggle
 * (QueueKt$$ExternalSyntheticLambda8, $r8$classId 3 = "playerConnection.player.shuffleModeEnabled = !shuffle",
 * built in PlayerKt$$ExternalSyntheticLambda47 next to the "shuffle" icon) gets combinedClickable; every other
 * icon button keeps the original clickable call with the same arguments.
 */
public final class Nv114Player {
    private Nv114Player() {}

    static final String TAG = NvCtx.TAG;
    static final String SHUF_CLASS = "com.metrolist.music.ui.player.QueueKt$$ExternalSyntheticLambda8";
    static final int SHUF_ID = 3;

    private static Method clickM, comboM;
    private static Field idF;
    private static Class<?> rippleC;
    private static boolean broken;

    private static Method clickM() throws Exception {
        if (clickM == null) {
            Class<?> c = Class.forName("androidx.compose.foundation.ImageKt");
            clickM = c.getMethod("clickable-O2vRcR0$default", Modifier.class, MutableInteractionSourceImpl.class, IndicationNodeFactory.class,
                    boolean.class, String.class, Role.class, Function0.class, int.class);
        }
        return clickM;
    }

    private static Method comboM() throws Exception {
        if (comboM == null) {
            Class<?> c = Class.forName("androidx.compose.foundation.ImageKt");
            rippleC = Class.forName("androidx.compose.material3.RippleNodeFactory");
            comboM = c.getMethod("combinedClickable-auXiCPI$default", Modifier.class, MutableInteractionSourceImpl.class, rippleC,
                    boolean.class, Role.class, Function0.class, Function0.class, int.class);
        }
        return comboM;
    }

    static boolean isPlayerShuffle(Object f) {
        if (f == null || broken) return false;
        try {
            if (!SHUF_CLASS.equals(f.getClass().getName())) return false;
            if (idF == null) { Field x = f.getClass().getDeclaredField("$r8$classId"); x.setAccessible(true); idF = x; }
            return idF.getByte(f) == SHUF_ID;
        } catch (Throwable t) { broken = true; Log.w(TAG, "114 shuffle id", t); return false; }
    }

    /** Drop-in for ImageKt.clickable-O2vRcR0$default inside material3 IconButtonImpl. */
    public static Modifier iconClick(Modifier m, MutableInteractionSourceImpl src, IndicationNodeFactory ind, boolean enabled,
                                     String label, Role role, Function0 onClick, int mask) {
        if (isPlayerShuffle(onClick)) {
            try {
                Method cm = comboM();
                if (ind == null || rippleC.isInstance(ind)) {
                    // all arguments given explicitly -> mask 0
                    return (Modifier) cm.invoke(null, m, src, ind, Boolean.valueOf(enabled), role, longPress(onClick), onClick, Integer.valueOf(0));
                }
            } catch (Throwable t) { Log.w(TAG, "114 combo", t); }
        }
        try {
            return (Modifier) clickM().invoke(null, m, src, ind, Boolean.valueOf(enabled), label, role, onClick, Integer.valueOf(mask));
        } catch (Throwable t) { throw new RuntimeException(t); }
    }

    private static final Map<Function0, Function0> LP = Collections.synchronizedMap(new java.util.WeakHashMap<Function0, Function0>());

    static Function0 longPress(final Function0 toggle) {
        Function0 f = LP.get(toggle);
        if (f != null) return f;
        f = new Function0() { public Object invoke() { showMenu(toggle); return Unit.INSTANCE; } };
        LP.put(toggle, f);
        return f;
    }

    /** true once ↑↑ reversed the queue (↓↓ then puts it back). */
    static volatile boolean reversed;
    static volatile int revSig;

    /** Signature of the queue order (media ids); a different queue means it is not our reversed one. */
    static int sig(ExoPlayerImpl p) {
        int h = 1, n = p.getMediaItemCount();
        for (int i = 0; i < n; i++) { MediaItem m = p.getMediaItemAt(i); h = 31 * h + (m == null || m.mediaId == null ? 0 : m.mediaId.hashCode()); }
        return h;
    }

    static void showMenu(final Function0 toggle) {
        try {
            Nv109.player();   // loads Nv109 -> its n109_* texts
            Activity a = NvCtx.activity();
            if (a == null) return;
            String[] items = {Nv105T.t("n109_shuffle"), Nv105T.t("n109_down"), Nv105T.t("n109_up")};
            new AlertDialog.Builder(a)
                    .setTitle(Nv105T.t("n109_order_title"))
                    .setItems(items, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            d.dismiss();
                            try { choose(which, toggle); } catch (Throwable t) { Log.w(TAG, "114 choose", t); }
                        }
                    })
                    .show();
        } catch (Throwable t) { Log.w(TAG, "114 menu", t); }
    }

    static void choose(int which, Function0 toggle) {
        ExoPlayerImpl p = Nv109.player();
        if (p == null) return;
        if (which == 0) {
            if (!p.getShuffleModeEnabled()) toggle.invoke();   // same as a normal tap (shuffle on)
            return;
        }
        if (p.getShuffleModeEnabled()) p.setShuffleModeEnabled(false);
        boolean wantRev = which == 2;
        if (reversed && sig(p) != revSig) reversed = false;   // another queue was started since
        if (wantRev != reversed) { reverseAround(p); reversed = wantRev; }
        revSig = sig(p);
    }

    /** Reverse the queue order while the current song keeps playing (it is never removed). */
    static void reverseAround(ExoPlayerImpl p) {
        int n = p.getMediaItemCount();
        int ci = p.getCurrentMediaItemIndex();
        if (n < 2 || ci < 0 || ci >= n) return;
        List<MediaItem> before = new ArrayList<MediaItem>(), after = new ArrayList<MediaItem>();
        for (int i = 0; i < ci; i++) before.add(p.getMediaItemAt(i));
        for (int i = ci + 1; i < n; i++) after.add(p.getMediaItemAt(i));
        List<MediaItem> nb = reversedCopy(after), na = reversedCopy(before);
        if (ci + 1 < n) p.removeMediaItems(ci + 1, n);
        if (ci > 0) p.removeMediaItems(0, ci);
        if (!nb.isEmpty()) p.addMediaItems(0, nb);
        if (!na.isEmpty()) p.addMediaItems(na);
        Log.i(TAG, "114 queue reversed in place: " + nb.size() + " before, " + na.size() + " after");
    }

    static <T> List<T> reversedCopy(List<T> l) { List<T> r = new ArrayList<T>(l); Collections.reverse(r); return r; }

    /** Pure order helper (offline-tested): the order reverseAround() produces for ids, current index ci. */
    static <T> List<T> reverseOrder(List<T> all, int ci) {
        List<T> r = new ArrayList<T>();
        r.addAll(reversedCopy(all.subList(ci + 1, all.size())));
        r.add(all.get(ci));
        r.addAll(reversedCopy(all.subList(0, ci)));
        return r;
    }
}
