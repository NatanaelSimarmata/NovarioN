package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import com.metrolist.music.lyrics.LyricsTranslationHelper;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.23 r10 (worker lyr) — translation loading pill INSIDE the lyrics settings sheet.
 *
 * Root cause of the r9 Nt: the r9 pill/dots (Nv160Lyr) live on the lyrics surface, which the
 * settings sheet (LyricsMenu — the same sheet over the Vinyl panel and over full lyrics)
 * covers; and in Vinyl the request itself only started after the sheet closed, because
 * Nv145Pl.step() hides the overlay while a menu is visible and only binds (Nv151LyFx.poll:
 * latch -> translateLyrics + loading state) while it is shown. So in the sheet the user saw
 * no movement at all, then the pill appeared on exit.
 *
 * Fix: patch161_lyr.py inserts panel(Composer) in LyricsMenuKt lambda 25 just above the
 * settings group (directly above the "Terjemahan lirik AI" toggle row) — one row, in the one
 * shared sheet, so Vinyl and full-lyrics both get it and nothing is duplicated. The view ticks
 * while attached, feeds Nv161LyrPure.Episode with the sheet-visible facts (tap latch from
 * Nv159Pl, hasActiveTranslations, helper status) and draws the same glass pill as the lyrics
 * surface (Nv160Lyr.drawPill); height collapses to 0 while hidden, so the sheet is unchanged
 * until the toggle is tapped. Nv145Pl now also keeps binding while the menu is visible, so
 * the Vinyl request (and the surface pill episode) starts on the tap, not on sheet exit;
 * closing the sheet mid-translation hands over to the existing surface pill/dots.
 */
public final class Nv161Lyr {
    private Nv161Lyr() {}
    static final String TAG = "Nv161Lyr";

    static final class PanelView extends View {
        final Nv161LyrPure.Episode episode = new Nv161LyrPure.Episode();
        boolean attached;
        int shown = Nv160LyrPure.HIDE;
        String songId;

        PanelView(Context c) { super(c); setClickable(false); setFocusable(false); }

        final Runnable tick = new Runnable() {
            public void run() {
                if (!attached) return;
                try { step(); } catch (Throwable t) { Log.w(TAG, "tick", t); }
                postDelayed(this, Nv161LyrPure.tickMs(shown, Nv157Mode.efisien()));
            }
        };

        void step() {
            String id = Nv159Pl.curSongId();
            if (songId == null) songId = id;
            else if (!songId.equals(id) && !"*".equals(id)) { songId = id; episode.reset(); }
            int status = Nv160Lyr.statusKind();
            boolean hasActive = false;
            try {
                hasActive = Boolean.TRUE.equals(LyricsTranslationHelper.hasActiveTranslations.getValue());
            } catch (Throwable ignored) {}
            boolean want = Nv161LyrPure.wantPanel(
                    Nv159Pl.latchedFor(id), hasActive, status, Nv159Pl.clearedFor(id));
            int s = episode.step(want, hasActive, status, SystemClock.uptimeMillis());
            if (s != shown) { shown = s; requestLayout(); }
            if (s != Nv160LyrPure.HIDE) invalidate();
        }

        @Override protected void onMeasure(int wSpec, int hSpec) {
            float d = getResources().getDisplayMetrics().density;
            setMeasuredDimension(MeasureSpec.getSize(wSpec),
                    Math.round(Nv161LyrPure.heightDp(shown) * d));
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            attached = true;
            // Collect the sheet-toggle triggers even in a full-lyrics-first flow (Nv151LyFx.poll
            // only starts this in Vinyl), so the tap latch is seen the moment it is tapped.
            try { Nv159Pl.ensureStarted(); } catch (Throwable ignored) {}
            removeCallbacks(tick);
            post(tick);
        }

        @Override protected void onDetachedFromWindow() {
            attached = false;
            removeCallbacks(tick);
            super.onDetachedFromWindow();
        }

        @Override protected void onDraw(Canvas c) {
            if (shown == Nv160LyrPure.HIDE || getWidth() <= 0) return;
            float d = getResources().getDisplayMetrics().density;
            String label = Nv160Lyr.appString(getContext(), shown == Nv160LyrPure.FAILED);
            float maxW = Math.max(0f, getWidth() - 32f * d);
            float w = Nv160Lyr.pillWidth(maxW, d, shown, label);
            if (w <= 0f) return;
            Nv160Lyr.drawPill(c, getWidth() / 2f + w / 2f, getHeight() / 2f, maxW, d,
                    shown, label, SystemClock.uptimeMillis(), Nv157Mode.efisien());
        }
    }

    static final Function1 FACTORY = new Function1() {
        public Object invoke(Object o) { return new PanelView((Context) o); }
    };
    static final Function1 UPDATE = new Function1() {
        public Object invoke(Object o) { return Unit.INSTANCE; }
    };

    /**
     * Called from patched smali in LyricsMenuKt lambda 25, above the settings group
     * (patch161_lyr.py). Public: cross-package smali call.
     */
    public static void panel(Composer composer) {
        try {
            AndroidView_androidKt.AndroidView(FACTORY,
                    SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f),
                    UPDATE, composer, 0, 0);
        } catch (Throwable t) { Log.w(TAG, "panel", t); }
    }
}
