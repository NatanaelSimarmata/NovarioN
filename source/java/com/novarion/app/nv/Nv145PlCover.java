package com.novarion.app.nv;

import android.util.Log;
import androidx.compose.runtime.ParcelableSnapshotMutableFloatState;
import androidx.compose.ui.Modifier;
import androidx.compose.ui.graphics.ColorKt;
import androidx.compose.ui.graphics.GraphicsLayerScope;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.08 vc45 task 7 (worker pl) — "Default" cover: iOS-style motion of the STATIC cover.
 *
 * The moving cover itself (Apple Music motion artwork -> Spotify Canvas when Spotify is connected) is the original
 * Metrolist pipeline (com.metrolist.music.canvas.AnimatedArtworkRepository + AnimatedArtworkKt.LoopingVideo, setting
 * "Sampul animasi" = DataStore "animatedArtwork"). It draws a muted looping video OVER the cover when one exists.
 * This class only animates the cover image underneath (ThumbnailKt.ThumbnailImage modifier), so when no motion video
 * exists the user still sees a living cover: slow breathing zoom + drift, shrinks on pause, grows back on play.
 *
 * Hook (patch145_pl.py): first lines of ThumbnailKt.ThumbnailImage(String, Modifier, Composer, I):
 *   p1 = Nv145PlCover.img(p0, p1)
 * The wrapper is graphicsLayer(modifier, BLOCK): BLOCK reads one snapshot float (TICK) so only the layer is redrawn per
 * frame (no recomposition). Same wrapper object for the same original modifier (stable identity); a wrapped modifier
 * passed again (restart lambda) is returned unchanged -> never wrapped twice.
 */
public final class Nv145PlCover {
    private Nv145PlCover() {}

    static final String TAG = "Nv145Pl";
    static final ParcelableSnapshotMutableFloatState TICK = new ParcelableSnapshotMutableFloatState(0f);

    static volatile float scale = 1f, tx = 0f, ty = 0f;
    static volatile boolean active;           // Default style + motion on (read by BLOCK)
    static float size = Nv145PlPure.SIZE_PLAY;
    static long last, t0;
    static volatile boolean broken;

    static final Map<Modifier, Modifier> WRAP = Collections.synchronizedMap(new WeakHashMap<Modifier, Modifier>());
    static final Map<Modifier, Boolean> MINE = Collections.synchronizedMap(new WeakHashMap<Modifier, Boolean>());

    static final Function1 BLOCK = new Function1() {
        public Object invoke(Object o) {
            try {
                TICK.getFloatValue();   // snapshot read -> this layer is re-run when TICK changes
                GraphicsLayerScope g = (GraphicsLayerScope) o;
                if (!active) return Unit.INSTANCE;   // defaults of the reusable scope = identity
                float d = android.content.res.Resources.getSystem().getDisplayMetrics().density;
                g.setScaleX(scale);
                g.setScaleY(scale);
                g.setTranslationX(tx * d);
                g.setTranslationY(ty * d);
            } catch (Throwable t) { if (!broken) { broken = true; Log.w(TAG, "cover layer", t); } }
            return Unit.INSTANCE;
        }
    };

    /** Drop-in at the start of ThumbnailImage: the (possibly) wrapped modifier. Never throws. */
    public static Modifier img(String url, Modifier m) {
        if (m == null || broken) return m;
        try {
            if (MINE.containsKey(m)) return m;
            Modifier w = WRAP.get(m);
            if (w == null) {
                w = ColorKt.graphicsLayer(m, BLOCK);
                WRAP.put(m, w);
                MINE.put(w, Boolean.TRUE);
            }
            return w;
        } catch (Throwable t) {
            broken = true;
            Log.w(TAG, "cover wrap", t);
            return m;
        }
    }

    /** Main thread, from the Nv145Pl controller (~30 fps only while the expanded original player is on screen). */
    static void frame(long now, boolean playing, boolean on, boolean breath) {
        try {
            if (!on) {
                if (active) { active = false; scale = 1f; tx = 0f; ty = 0f; bump(); }
                last = 0;
                return;
            }
            if (t0 == 0) t0 = now;
            long dt = last == 0 ? 16 : Math.min(200, now - last);
            last = now;
            size = Nv145PlPure.easeScale(size, playing, dt);
            float[] m = Nv145PlPure.motion(now - t0, size, breath);
            scale = m[0]; tx = m[1]; ty = m[2];
            active = true;
            bump();
        } catch (Throwable t) { Log.w(TAG, "cover frame", t); }
    }

    /** Is a frame needed (still easing or breathing)? */
    static boolean animating(boolean playing, boolean breath) {
        float target = playing ? Nv145PlPure.SIZE_PLAY : Nv145PlPure.SIZE_PAUSE;
        return breath || Math.abs(size - target) > 0.0005f;
    }

    static void bump() {
        try { TICK.setFloatValue((TICK.getFloatValue() + 1f) % 100000f); } catch (Throwable t) { if (!broken) { broken = true; Log.w(TAG, "cover tick", t); } }
    }
}
