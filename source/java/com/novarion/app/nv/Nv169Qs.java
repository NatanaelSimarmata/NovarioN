package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * 1.23 r18 worker D (QS listening effect, non-pausing): the same listening effect as r17
 * (Nv168Qs: dim navy, violet-blue glow, 7 white bars, "Sebentar lagi...", X top-left) moved
 * OFF the trampoline activity onto a WindowManager overlay window.
 *
 * Why: phone evidence r17 — hosted on RecognitionLaunchActivity, which stayed the top
 * resumed activity for the whole listen, the effect paused/killed the TikTok video
 * underneath and it could not restart. Before the effect, TikTok kept playing, so the
 * recognition logic is correct and untouched (Nv159QsSvc/Nv146Rc/timing/result routing);
 * only this surface changes. No activity flag fixes that (a top activity pauses the one
 * below whatever its touch/focus flags); an overlay window is not an activity, so the app
 * underneath stays resumed and its video keeps playing, and FLAG_NOT_FOCUSABLE leaves focus
 * (and Back) with it. SYSTEM_ALERT_WINDOW is already declared (original Metrolist manifest,
 * Dynamic Island uses it), so permissions stay 19 — but the runtime grant may be absent.
 * r18 then deliberately showed NO effect at all (pre-r17 invisible trampoline +
 * notification, proven non-pausing); 301 supersedes that: Nova's 1.21 QS test worked (T)
 * with no animation on screen, so a false return from show() now routes the listen into
 * the in-app Kenali lagu panel (Nv159Qs.trampoline, same bars) instead of listening
 * invisibly. The overlay path when granted is unchanged.
 *
 * Lifecycle mirrors r17: shown from Nv159Qs.trampoline before the unchanged 150 ms service
 * start delay, built on the application context so it survives the trampoline finishing as
 * soon as the microphone FGS confirms (Nv159Qs.serviceForeground, back to pre-r17), and
 * dismissed by polling the flow's own flags (Nv168QsPure.shouldDismiss) exactly when
 * listening ends — result opens Jelajahi as before, stop via tile/notification/X, blocked
 * fallback, watchdog. X = stop through the existing stopListening path; tap elsewhere hides
 * just the effect and listening continues. Back is not intercepted (not-focusable window):
 * it goes to the app underneath.
 */
public final class Nv169Qs {
    private Nv169Qs() {}

    static final String TAG = "Nv169Qs";

    static {
        // Same key as Nv168Qs (already in TEXT_CLASSES); re-registering is the safety net.
        Nv105T.p("qs168_soon", "Just a moment...", "Sebentar lagi...", "Un instant...",
                "Egy pillanat...", "少々お待ちください...", "請稍候...");
        // 298: Google Song Search prompt (same key as the in-app panel)
        Nv105T.p("rc298_prompt", "Play, sing, or hum a song...", "Putar, nyanyikan, atau senandungkan lagu...",
                "Jouez, chantez ou fredonnez un titre...", "Játssz le, énekelj vagy dúdolj egy dalt...",
                "曲を再生・歌唱・ハミング...", "播放、唱出或哼唱一首歌...");
    }

    private static volatile View overlay;
    private static volatile WindowManager wm;
    private static volatile boolean seenRunning;
    /** 298: newest REAL microphone level 0..1 (Ambient RMS / speech RMS). */
    private static volatile float micLevel;

    /** 298: feed the bars with the real microphone amplitude. Public: cross-class. */
    public static void setLevel(float level) {
        micLevel = (float) Nv168QsPure.clampLevel(level);
    }
    private static volatile int generation;

    /** True while the overlay effect is up. */
    static boolean isShowing() { return overlay != null; }

    /** 301: draw-over-apps grant present? Public: cross-class (Nv159Qs direct fallback). */
    public static boolean canOverlay(Context c) {
        try {
            Context app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
            return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(app);
        } catch (Throwable e) { return false; }
    }

    /**
     * Put the effect up as an overlay window. Called from Nv159Qs.trampoline before the
     * existing 150 ms service-start delay (unchanged; the pending flag is set right after
     * on the same main-thread call stack, before the dismiss poll can run), and
     * 301 also from Nv159QsSvc for listens that never passed the trampoline (direct tile /
     * old notification start). Returns false when the draw-over-apps grant is absent or
     * anything fails; 301: the trampoline caller then opens the in-app panel instead of
     * listening invisibly (the return value must never be ignored again).
     */
    static boolean show(final Context a) {
        try {
            final Context app = a.getApplicationContext() != null ? a.getApplicationContext() : a;
            boolean granted = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(app);
            if (Nv169QsPure.mode(granted) != Nv169QsPure.MODE_OVERLAY) {
                Log.i(TAG, "overlay shown=false granted=" + granted + " (301: panel fallback)");
                return false;
            }
            hide(); // never two effects; a stale one from a previous listen goes first
            micLevel = 0f;
            seenRunning = Nv159Qs.svcRunning;
            final int gen = ++generation;
            final long startedAt = System.currentTimeMillis();
            final Handler main = new Handler(Looper.getMainLooper());

            FrameLayout root = new FrameLayout(app);
            root.setContentDescription(Nv105T.t("rc298_prompt"));
            final BarsView bars = new BarsView(app, startedAt);
            root.addView(bars, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

            TextView soon = new TextView(app);
            soon.setText(Nv105T.t("rc298_prompt"));
            soon.setTextColor(Color.WHITE);
            soon.setTextSize(20f);
            soon.setGravity(Gravity.CENTER);
            soon.setPadding(dp(app, 32), 0, dp(app, 32), 0);
            soon.setShadowLayer(18f, 0f, 0f, 0xAA2E7CF6);
            FrameLayout.LayoutParams soonLp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER);
            soonLp.topMargin = dp(app, 118);
            root.addView(soon, soonLp);

            TextView close = new TextView(app);
            close.setText("✕");
            close.setTextColor(Color.WHITE);
            close.setTextSize(26f);
            close.setPadding(dp(app, 18), dp(app, 14), dp(app, 18), dp(app, 14));
            close.setContentDescription(Nv159Qs.t("qs159_stop"));
            FrameLayout.LayoutParams closeLp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.START);
            closeLp.topMargin = dp(app, 28);
            root.addView(close, closeLp);

            // X = stop, through the exact same path as the notification Berhenti action.
            close.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try { Nv159Qs.stopListening(app); } catch (Throwable ignored) {}
                    hide();
                }
            });
            // Tap elsewhere = hide the effect only; listening continues in the background.
            root.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { hide(); }
            });

            int type = Build.VERSION.SDK_INT >= 26
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT, type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.START;
            lp.setTitle("NovarioN Penelusuran Lagu");
            if (Build.VERSION.SDK_INT >= 28) {
                lp.layoutInDisplayCutoutMode = Build.VERSION.SDK_INT >= 30 ? 3 : 1;
            }
            if (Build.VERSION.SDK_INT >= 30) {
                try { lp.setFitInsetsTypes(0); } catch (Throwable ignored) {}
            }

            WindowManager w = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
            if (w == null) return false;
            w.addView(root, lp);
            wm = w;
            overlay = root;
            Log.i(TAG, "overlay shown=true granted=true");

            // Dismiss exactly when the existing flow stops listening (see Nv168QsPure).
            final Runnable[] poll = new Runnable[1];
            poll[0] = new Runnable() { public void run() {
                if (gen != generation || overlay == null) return;
                if (Nv159Qs.svcRunning) seenRunning = true;
                long elapsed = System.currentTimeMillis() - startedAt;
                if (Nv168QsPure.shouldDismiss(seenRunning, Nv159Qs.svcRunning,
                        Nv159Qs.trampPending, elapsed)) {
                    Log.i(TAG, "effect dismiss seen=" + seenRunning + " elapsed=" + elapsed);
                    hide();
                    return;
                }
                main.postDelayed(poll[0], Nv168QsPure.POLL_MS);
            } };
            main.postDelayed(poll[0], Nv168QsPure.POLL_MS);
            return true;
        } catch (Throwable e) {
            Log.w(TAG, "show", e);
            hide();
            return false;
        }
    }

    /**
     * Service confirmed foreground (Nv159Qs.serviceForeground). Running: the listen really
     * started, keep the effect until the flow ends. Not running: the OS blocked it and the
     * fallback notification owns the flow — hide now so its tap is not covered by the effect.
     */
    static void onServiceForeground(boolean running) {
        if (running) seenRunning = true;
        else hide();
    }

    /**
     * 1.23 (Nova 10:06): result card OUTSIDE the app. Listening ends, the found song
     * shows as an overlay card over the user's app; only tapping the card opens
     * NovarioN search. No overlay grant -> false, caller posts the result
     * notification instead (tap opens the same search). Auto-hides after 15 s.
     */
    static boolean showResult(Context c, String title, String sub, final android.content.Intent tap) {
        return showCard(c, title, sub, tap);
    }

    /** Honest permission prompt card outside the app; tap opens the panel to grant. */
    static boolean showPrompt(Context c, String title, String sub, final android.content.Intent tap) {
        return showCard(c, title, sub, tap);
    }

    private static boolean showCard(Context c, String title, String sub, final android.content.Intent tap) {
        try {
            final Context app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
            boolean granted = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(app);
            if (!granted) return false;
            hide();
            final int gen = ++generation;
            FrameLayout root = new FrameLayout(app);
            android.widget.LinearLayout card = new android.widget.LinearLayout(app);
            card.setOrientation(android.widget.LinearLayout.VERTICAL);
            card.setPadding(dp(app, 20), dp(app, 16), dp(app, 20), dp(app, 16));
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setColor(0xF20A1024);
            bg.setCornerRadius(dp(app, 22));
            bg.setStroke(dp(app, 1), 0xFF7B61FF);
            card.setBackground(bg);
            TextView t = new TextView(app);
            t.setText(title);
            t.setTextColor(Color.WHITE);
            t.setTextSize(19f);
            t.setMaxLines(2);
            card.addView(t);
            TextView s = new TextView(app);
            s.setText(sub);
            s.setTextColor(0xFFB9C4E8);
            s.setTextSize(14f);
            s.setPadding(0, dp(app, 4), 0, 0);
            card.addView(s);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM);
            lp.leftMargin = dp(app, 16); lp.rightMargin = dp(app, 16); lp.bottomMargin = dp(app, 36);
            root.addView(card, lp);
            TextView close = new TextView(app);
            close.setText("✕");
            close.setTextColor(Color.WHITE);
            close.setTextSize(20f);
            close.setPadding(dp(app, 16), dp(app, 10), dp(app, 16), dp(app, 10));
            FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM | Gravity.END);
            clp.bottomMargin = dp(app, 96); clp.rightMargin = dp(app, 8);
            root.addView(close, clp);
            close.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { hide(); }
            });
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    hide();
                    try { app.startActivity(tap); } catch (Throwable e) { Log.w(TAG, "card tap", e); }
                }
            });
            int type = Build.VERSION.SDK_INT >= 26
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
            WindowManager.LayoutParams wlp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT, type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            wlp.gravity = Gravity.BOTTOM | Gravity.START;
            wlp.setTitle("NovarioN Penelusuran Lagu");
            WindowManager w = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
            if (w == null) return false;
            w.addView(root, wlp);
            wm = w;
            overlay = root;
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                public void run() { if (gen == generation) hide(); }
            }, 15000L);
            Log.i(TAG, "result card shown=true");
            return true;
        } catch (Throwable e) {
            Log.w(TAG, "showCard", e);
            hide();
            return false;
        }
    }

    /** Remove the overlay now (visual only; listening state is never touched here). */
    static void hide() {
        generation++;
        View v = overlay;
        WindowManager w = wm;
        overlay = null;
        wm = null;
        if (v != null && w != null) {
            try { w.removeViewImmediate(v); } catch (Throwable ignored) {}
        }
    }

    private static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Dim + glow + animated white bars, identical drawing to r17. ~30 fps, only while attached. */
    private static final class BarsView extends View {
        private final long startedAt;
        private final Paint dim = new Paint();
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean attached;
        private double shownLevel; // 298 smoothed real mic level

        BarsView(Context c, long startedAt) {
            super(c);
            this.startedAt = startedAt;
            dim.setColor(0x8C060A18); // deep navy dim over the app behind (reference look)
            bar.setColor(Color.WHITE);
            bar.setStyle(Paint.Style.STROKE);
            bar.setStrokeCap(Paint.Cap.ROUND);
            bar.setShadowLayer(26f, 0f, 0f, 0xCC4D9FFF); // 298 blue glow
            setLayerType(LAYER_TYPE_SOFTWARE, null); // shadowLayer needs software rendering
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            attached = true;
            postInvalidateDelayed(33L);
        }

        @Override protected void onDetachedFromWindow() {
            attached = false;
            super.onDetachedFromWindow();
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            c.drawRect(0, 0, w, h, dim);
            float cx = w / 2f, cy = h / 2f - dpF(28);
            float glowR = Math.min(w, h) * 0.42f;
            shownLevel = Nv168QsPure.smoothLevel(shownLevel, micLevel);
            float glowBoost = 0.75f + 0.45f * (float) shownLevel; // glow grows with the sound
            glow.setShader(new RadialGradient(cx, cy, glowR * glowBoost,
                    new int[]{0x662E7CF6, 0x334D9FFF, 0x00000000},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, glowR * glowBoost, glow);

            float density = getResources().getDisplayMetrics().density;
            float barW = 9f * density, gap = 17f * density, maxH = 118f * density;
            bar.setStrokeWidth(barW);
            float total = gap * (Nv168QsPure.BARS - 1);
            long t = System.currentTimeMillis() - startedAt;
            for (int i = 0; i < Nv168QsPure.BARS; i++) {
                float x = cx - total / 2f + gap * i;
                // 298: bar length follows the real microphone amplitude
                float half = (float) (maxH * Nv168QsPure.levelBarHeight(i, t, shownLevel)) / 2f;
                if (half < barW / 2f) half = barW / 2f;
                c.drawLine(x, cy - half, x, cy + half, bar);
            }
            if (attached) postInvalidateDelayed(33L);
        }

        private float dpF(int v) {
            return v * getResources().getDisplayMetrics().density;
        }
    }
}
