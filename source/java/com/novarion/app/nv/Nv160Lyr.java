package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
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
 * NovarioN 1.23 r9 (worker lyr, S6) — moving loading animation while a lyrics translation is
 * being made, so the user can see it is working (before: Vinyl showed nothing, the full-lyrics
 * view only the static "Translating lyrics…" card).
 *
 * Surfaces (no duplicates — each view gets exactly one indicator, next to its existing label):
 *  - Full lyrics (Audio/Video, both variants): patch160_lyr.py inserts spinner(Composer) inside
 *    the original Translating branch, i.e. a small dots row above the existing status card. The
 *    composition removes it the moment status leaves Translating (Success/Error card takes over),
 *    so it cannot spin forever on failure.
 *  - Vinyl quick lyrics + lyrics panel + landscape: Nv145PlView draws drawPill(...) in the
 *    sub-line slot / panel top, driven by Nv151LyFx's Nv160LyrPure state (LOADING dots + the
 *    app's own ai_translating_lyrics string; FAILED shows ai_error_translation_failed briefly).
 * Animation is three canvas dots, redrawn at most every 90 ms (180 ms in Efisien) and only while
 * visible — no animator, no bitmap, RAM2/Efisien friendly.
 */
public final class Nv160Lyr {
    private Nv160Lyr() {}
    static final String TAG = "Nv160Lyr";
    static final int MINT = 0xFF3DF5C4;   // same accent as the existing lyrics pills
    static final int FAIL = 0xFFFFB4A2;

    // ------------------------------------------------------------------ status (honest source)
    /** Nv160LyrPure.ST_* from LyricsTranslationHelper.status; ST_IDLE on any read failure. */
    public static int statusKind() {
        try {
            Object o = LyricsTranslationHelper.status.getValue();
            if (o instanceof LyricsTranslationHelper.TranslationStatus.Translating) return Nv160LyrPure.ST_TRANSLATING;
            if (o instanceof LyricsTranslationHelper.TranslationStatus.Error) return Nv160LyrPure.ST_ERROR;
            if (o instanceof LyricsTranslationHelper.TranslationStatus.Success) return Nv160LyrPure.ST_SUCCESS;
        } catch (Throwable t) { Log.w(TAG, "status", t); }
        return Nv160LyrPure.ST_IDLE;
    }

    // ------------------------------------------------------------------ app strings (already translated)
    static int idTranslating = -1, idFailed = -1;

    // r19-perf: appString is called per Vinyl frame while translating;
    // cache the resolved string for 2 s (language change lands within that).
    static String strCacheT, strCacheF;
    static long strCacheAt;

    /** The app's own string resource (no new strings); fallback is the app's English default. */
    public static String appString(Context c, boolean failed) {
        long nowMs = SystemClock.uptimeMillis();
        String hit = failed ? strCacheF : strCacheT;
        if (hit != null && nowMs - strCacheAt < 2000) return hit;
        String resolved = appString0(c, failed);
        if (failed) strCacheF = resolved; else strCacheT = resolved;
        strCacheAt = nowMs;
        return resolved;
    }

    static String appString0(Context c, boolean failed) {
        String fallback = failed ? "Translation failed" : "Translating lyrics\u2026";
        try {
            if (c == null) return fallback;
            int id = failed ? idFailed : idTranslating;
            if (id < 0) {
                id = c.getResources().getIdentifier(
                        failed ? "ai_error_translation_failed" : "ai_translating_lyrics",
                        "string", c.getPackageName());
                if (failed) idFailed = id; else idTranslating = id;
            }
            if (id > 0) {
                String s = c.getString(id);
                if (s != null && !s.trim().isEmpty()) return s;
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    // ------------------------------------------------------------------ dots drawing (shared)
    static final Paint DP = new Paint(Paint.ANTI_ALIAS_FLAG);

    /** Three bouncing dots centred on (cx, cy); width is about 34 dp. */
    public static void drawDots(Canvas c, float cx, float cy, float d, int color, long nowMs, boolean efisien) {
        DP.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 3; i++) {
            float ph = Nv160LyrPure.dotPhase(nowMs, i, efisien);
            DP.setColor(color);
            DP.setAlpha(Nv160LyrPure.dotAlpha(nowMs, i, efisien));
            c.drawCircle(cx + (i - 1) * 13f * d, cy - ph * 5f * d, (3.2f + 1.1f * ph) * d, DP);
        }
        DP.setAlpha(255);
    }

    /**
     * Glass pill for the Vinyl canvas: dots + label while LOADING, label only (soft red) when
     * FAILED. Right edge at rightX, vertical centre cy. Returns pill width in px (0 = not drawn).
     * maxW caps the width (label is ellipsised by shrinking, dots stay).
     */
    /** Width drawPill will use for this label/state (for centring). */
    // r19-perf: shared text paint (was new Paint + Typeface.create per call,
    // and drawPill called pillWidth too = 2x per frame while translating)
    static final Paint TP = new Paint(Paint.ANTI_ALIAS_FLAG);
    static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);
    static final RectF pillR = new RectF();
    static { TP.setTypeface(BOLD); }

    public static float pillWidth(float maxW, float d, int state, String label) {
        if (state == Nv160LyrPure.HIDE || label == null) return 0f;
        boolean loading = state == Nv160LyrPure.LOADING;
        TP.setTextSize(12.5f * d);
        float w = 24f * d + (loading ? 48f * d : 0f) + TP.measureText(label);
        return Math.min(maxW, w);
    }

    public static float drawPill(Canvas c, float rightX, float cy, float maxW, float d,
                                 int state, String label, long nowMs, boolean efisien) {
        if (state == Nv160LyrPure.HIDE || label == null) return 0f;
        boolean loading = state == Nv160LyrPure.LOADING;
        Paint tp = TP;   // r19-perf: shared, see pillWidth
        tp.setTextSize(12.5f * d);
        float dotsW = loading ? 40f * d : 0f;
        float pad = 12f * d, gap = loading ? 8f * d : 0f;
        float w = pillWidth(maxW, d, state, label);
        if (w < 56f * d) return 0f;
        float h = 30f * d;
        RectF r = pillR; r.set(rightX - w, cy - h / 2f, rightX, cy + h / 2f);
        DP.setStyle(Paint.Style.FILL);
        DP.setColor(0x8C0B0C12);   // same glass as the Vinyl lyrics panel
        c.drawRoundRect(r, h / 2f, h / 2f, DP);
        DP.setStyle(Paint.Style.STROKE);
        DP.setStrokeWidth(Math.max(1f, 0.8f * d));
        DP.setColor(0x33FFFFFF);
        c.drawRoundRect(r, h / 2f, h / 2f, DP);
        DP.setStyle(Paint.Style.FILL);
        float x = r.left + pad;
        if (loading) {
            drawDots(c, x + dotsW / 2f, cy + 2f * d, d, MINT, nowMs, efisien);
            x += dotsW + gap;
        }
        tp.setColor(loading ? 0xF2FFFFFF : FAIL);
        tp.setShadowLayer(2.5f * d, 0, 0.5f * d, 0x99000000);
        float avail = r.right - pad - x;
        String s = label;
        while (s.length() > 4 && tp.measureText(s) > avail) s = s.substring(0, s.length() - 2);
        if (!s.equals(label)) s = s + "\u2026";
        Paint.FontMetrics fm = tp.getFontMetrics();
        c.drawText(s, x, cy - (fm.ascent + fm.descent) / 2f, tp);
        tp.clearShadowLayer();   // r19-perf: shared paint
        return w;
    }

    // ------------------------------------------------------------------ full-lyrics dots row (Compose)
    static final class DotsView extends View {
        boolean attached;
        DotsView(Context c) { super(c); setClickable(false); setFocusable(false); }

        @Override protected void onMeasure(int wSpec, int hSpec) {
            float d = getResources().getDisplayMetrics().density;
            setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.round(34f * d));
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            attached = true;
            invalidate();
        }

        @Override protected void onDetachedFromWindow() {
            attached = false;   // composition removed us (status left Translating): stop ticking
            super.onDetachedFromWindow();
        }

        @Override protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            drawDots(c, getWidth() / 2f, getHeight() / 2f + 2f * d, d, MINT,
                    SystemClock.uptimeMillis(), Nv157Mode.efisien());
            if (attached) postInvalidateDelayed(Nv160LyrPure.frameMs(Nv157Mode.efisien()));
        }
    }

    static final Function1 FACTORY = new Function1() {
        public Object invoke(Object o) { return new DotsView((Context) o); }
    };
    static final Function1 UPDATE = new Function1() {
        public Object invoke(Object o) { return Unit.INSTANCE; }
    };

    /**
     * Called from patched smali inside the original Translating branch of both full-lyrics
     * variants (patch160_lyr.py). Public: cross-package smali call.
     */
    public static void spinner(Composer composer) {
        try {
            AndroidView_androidKt.AndroidView(FACTORY,
                    SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f),
                    UPDATE, composer, 0, 0);
        } catch (Throwable t) { Log.w(TAG, "spinner", t); }
    }
}
