package com.novarion.app.nv;

import android.graphics.Canvas;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Layout;
import android.util.Log;
import androidx.compose.runtime.ParcelableSnapshotMutableFloatState;
import androidx.compose.ui.Modifier;
import androidx.compose.ui.graphics.AndroidCanvas_androidKt;
import androidx.compose.ui.node.LayoutNodeDrawScope;
import com.metrolist.music.db.entities.LyricsEntity;
import com.metrolist.music.playback.MusicService;
import java.util.HashMap;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.22 (vc22) task 7 (Nova 19:59) — the inline lyric line under title / artist in the Audio and Video player
 * views (PlayerMiniLyricKt.PlayerMiniLyric) uses the shared "Animasi lirik cepat" (Nv151Ly.quickAnim()).
 *
 * patch151_ly prepends `p4 = Nv151LyMini.mod(color p2:p3, modifier p4)` to PlayerMiniLyric: the original composable
 * keeps its layout, slot size, tap action and visibility rules (so no layout jump and nothing moves); only its drawing
 * is replaced by a drawWithContent element that draws the current line with Nv151LyR (1 line, left-aligned, font shrinks
 * to fit, cut with "…" if needed) in the colour the app passed. If anything fails the original content is drawn.
 * Redraws: a snapshot float "tick" read inside the draw block, bumped ~30×/s by a Handler only while draws keep coming
 * (stops 1.5 s after the last draw, e.g. when the player is collapsed).
 */
public final class Nv151LyMini {
    static final String TAG = "Nv151LyMini";
    private Nv151LyMini() {}

    static final Handler H = new Handler(Looper.getMainLooper());
    static ParcelableSnapshotMutableFloatState TICK;
    static long lastDraw;
    static boolean ticking;
    static final HashMap<Integer, Function1> FNS = new HashMap<Integer, Function1>();
    static final HashMap<Integer, Nv151LyR> RS = new HashMap<Integer, Nv151LyR>();

    // shared timed lyrics of the playing song (parsed off the main thread, keyed by the LyricsEntity content)
    static volatile Nv121Lrc.Lyrics L;
    static volatile String lKey;
    static String asked;
    static Object lastLe;      // r14-perf: identity of the LyricsEntity already handled
    static String lastMdId;

    /** Hook (head of PlayerMiniLyric): color = Compose Color (packed long), m = the modifier the app passes. */
    public static Modifier mod(long color, Modifier m) {
        try {
            if (m == null) return null;
            final int argb = argb(color);
            Function1 f;
            synchronized (FNS) {
                f = FNS.get(argb);
                if (f == null) {
                    f = new Function1() { public Object invoke(Object scope) { draw(scope, argb); return Unit.INSTANCE; } };
                    if (FNS.size() > 8) FNS.clear();
                    FNS.put(argb, f);
                }
            }
            return androidx.compose.ui.draw.ClipKt.drawWithContent(m, f);   // = Modifier.drawWithContent (R8 merged into ClipKt)
        } catch (Throwable t) { Log.w(TAG, "mod", t); return m; }
    }

    /** Compose Color (sRGB colour space id 0 in the low 6 bits) -> ARGB int; other colour spaces -> white-ish. */
    static int argb(long c) {
        if ((c & 0x3FL) == 0L) return (int) (c >>> 32);
        return 0xF2FFFFFF;
    }

    static void draw(Object scope, int argb) {
        LayoutNodeDrawScope s = (LayoutNodeDrawScope) scope;
        try {
            if (TICK == null) TICK = new ParcelableSnapshotMutableFloatState(0f);
            TICK.getFloatValue();   // state read -> this draw block re-runs when the tick changes
            lastDraw = SystemClock.uptimeMillis();
            if (!ticking) { ticking = true; H.post(LOOP); }
            Canvas c = AndroidCanvas_androidKt.getNativeCanvas(s.canvasDrawScope.drawParams.canvas);
            long size = s.canvasDrawScope.drawParams.size;
            float w = Float.intBitsToFloat((int) (size >>> 32)), h = Float.intBitsToFloat((int) (size & 0xFFFFFFFFL));
            refresh();
            Nv121Lrc.Lyrics lyr = L;
            if (lyr == null) return;   // nothing / not timed -> empty slot (same size)
            if (!lyr.synced || lyr.estimated) return;
            long t = Nv151LyPure.lyricTime(pos(), Nv151Ly.offsetMs());
            Nv151LyR r = renderer(argb);
            r.anim = Nv151Ly.quickAnim();
            r.motion = Nv151LyPure.motionFactor(Nv174Ui.motionMode(), Nv157Mode.efisien());   // 250
            r.color = argb;
            r.draw(c, 0, 0, w, h, lyr, t, null);
        } catch (Throwable t) {
            Log.w(TAG, "draw", t);
            try { s.drawContent(); } catch (Throwable ignored) {}
        }
    }

    static Nv151LyR renderer(int argb) {
        Nv151LyR r = RS.get(argb);
        if (r == null) {
            android.util.DisplayMetrics dm = NvCtx.ctx().getResources().getDisplayMetrics();
            r = new Nv151LyR(dm.density, dm.scaledDensity, Layout.Alignment.ALIGN_NORMAL, 1, 16f, 11f, false);
            r.face = Typeface.create("sans-serif-medium", Typeface.NORMAL);
            r.shadow = false;
            if (RS.size() > 8) RS.clear();
            RS.put(argb, r);
        }
        return r;
    }

    static long pos() {
        try { androidx.media3.exoplayer.ExoPlayerImpl p = Nv119Menu.player(); return p == null ? 0 : Math.max(0, p.getCurrentPosition()); }
        catch (Throwable t) { return 0; }
    }

    /** Re-parse when the app's LyricsEntity for the playing song changed (edit / refetch / source switch / new song). */
    static void refresh() {
        try {
            Object le = Nv151Ly.lyricsEntity();
            MusicService s = Nv119Menu.service();
            com.metrolist.music.models.MediaMetadata md = s == null ? null : (com.metrolist.music.models.MediaMetadata) s.currentMediaMetadata.getValue();
            if (!(le instanceof LyricsEntity) || md == null || !md.id.equals(((LyricsEntity) le).id)) { L = null; lKey = null; asked = null; lastLe = null; lastMdId = null; return; }
            if (le == lastLe && md.id.equals(lastMdId)) return;   // r14-perf: same entity+song as last draw (30/s): skip key() concat
            lastLe = le; lastMdId = md.id;
            final LyricsEntity e = (LyricsEntity) le;
            final String k = Nv151LyPure.key(e.id, e.lyrics, e.provider);
            if (k.equals(lKey) || k.equals(asked)) return;
            asked = k;
            final long dur = Math.max(0, md.duration * 1000L);
            NvUtil.IMG.execute(new Runnable() { public void run() {
                Nv121Lrc.Lyrics p = null;
                try { if (!Nv121Lrc.notFound(e.lyrics)) p = Nv121Lrc.parse(e.lyrics, dur); } catch (Throwable t) { Log.w(TAG, "parse", t); }
                if (k.equals(asked)) { L = p; lKey = k; }
            }});
        } catch (Throwable t) { Log.w(TAG, "refresh", t); }
    }

    static final Runnable LOOP = new Runnable() { public void run() {
        if (SystemClock.uptimeMillis() - lastDraw > 1500) { ticking = false; return; }
        try { if (TICK != null) TICK.setFloatValue(TICK.getFloatValue() + 1f); } catch (Throwable ignored) {}
        H.postDelayed(this, Nv157Mode.frameDelay(33));   // r14-perf: Efisien = half rate, like the other lyric views
    }};
}
