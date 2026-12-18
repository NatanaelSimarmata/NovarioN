package com.novarion.app.nv;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.lang.ref.WeakReference;

/**
 * 1.23 r17 worker D (QS tile visuals ONLY): the on-screen listening effect for the
 * Penelusuran Lagu tile, matching Nova's reference (tasks/r17-penelusuran-effect.jpg):
 * centred white soundwave bars of varying heights with a soft violet-blue glow over the
 * dimmed app behind, "Sebentar lagi..." below, X top-left. No history button: the reference
 * is Google's UI and NovarioN has no such history surface — a dead button would be worse.
 *
 * Hosting: the existing transparent RecognitionLaunchActivity trampoline (own task,
 * taskAffinity="" since r9) is the only listening surface that needs no new permission
 * (an overlay window would need SYSTEM_ALERT_WINDOW, a full-screen notification
 * USE_FULL_SCREEN_INTENT). Before r17 it finished as soon as the microphone FGS confirmed
 * foreground; now, for the tile route only, it stays up showing this effect while
 * Nv159QsSvc listens and finishes exactly when that flow ends (result opens Jelajahi, stop
 * via tile/notification/X/Back, OS-blocked fallback, watchdog). Recognition, service and
 * timing logic are untouched: show() failure falls back to the old invisible trampoline.
 *
 * Affordances (existing stop path only, no new logic): X or Back = stop listening, exactly
 * like the notification's Berhenti / tapping the tile again. Tapping anywhere else hides
 * just the effect and keeps listening in the background (notification remains), which also
 * hands the underlying app back its foreground if it paused its video under the effect.
 */
public final class Nv168Qs {
    private Nv168Qs() {}

    static final String TAG = "Nv168Qs";

    static {
        Nv105T.p("qs168_soon", "Just a moment...", "Sebentar lagi...", "Un instant...",
                "Egy pillanat...", "少々お待ちください...", "請稍候...");
    }

    private static volatile WeakReference<Activity> showing = new WeakReference<Activity>(null);
    private static volatile boolean seenRunning;

    /** True while the effect is up on {@code a} (Nv159Qs.serviceForeground keeps it then). */
    static boolean isShowing(Activity a) {
        return a != null && showing.get() == a && !a.isFinishing();
    }

    /**
     * Put the effect on the trampoline activity. Called from Nv159Qs.trampoline right after
     * the pending flag is set, before the existing 150 ms service-start delay (unchanged).
     * Returns false on any failure; the caller then keeps the old invisible behaviour.
     */
    static boolean show(final Activity a) {
        try {
            seenRunning = Nv159Qs.svcRunning;
            final long startedAt = System.currentTimeMillis();
            final Handler main = new Handler(Looper.getMainLooper());

            FrameLayout root = new FrameLayout(a);
            root.setContentDescription(Nv105T.t("qs168_soon"));
            final BarsView bars = new BarsView(a, startedAt);
            root.addView(bars, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

            TextView soon = new TextView(a);
            soon.setText(Nv105T.t("qs168_soon"));
            soon.setTextColor(Color.WHITE);
            soon.setTextSize(26f);
            soon.setShadowLayer(18f, 0f, 0f, 0xAA7B61FF);
            FrameLayout.LayoutParams soonLp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER);
            soonLp.topMargin = dp(a, 118);
            root.addView(soon, soonLp);

            TextView close = new TextView(a);
            close.setText("✕");
            close.setTextColor(Color.WHITE);
            close.setTextSize(26f);
            close.setPadding(dp(a, 18), dp(a, 14), dp(a, 18), dp(a, 14));
            close.setContentDescription(Nv159Qs.t("qs159_stop"));
            FrameLayout.LayoutParams closeLp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.START);
            closeLp.topMargin = dp(a, 28);
            root.addView(close, closeLp);

            final Runnable dismiss = new Runnable() { public void run() {
                if (showing.get() == a) showing = new WeakReference<Activity>(null);
                Nv159Qs.finishTramp(a);
            } };
            // X = stop, through the exact same path as the notification Berhenti action.
            close.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try { Nv159Qs.stopListening(a); } catch (Throwable ignored) {}
                    dismiss.run();
                }
            });
            // Tap elsewhere = hide the effect only; listening continues in the background.
            root.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { dismiss.run(); }
            });
            // Back = stop (same as X). View key handling only; no activity/smali change.
            root.setFocusable(true);
            root.setFocusableInTouchMode(true);
            root.setOnKeyListener(new View.OnKeyListener() {
                public boolean onKey(View v, int code, KeyEvent e) {
                    if (code == KeyEvent.KEYCODE_BACK && e.getAction() == KeyEvent.ACTION_UP) {
                        try { Nv159Qs.stopListening(a); } catch (Throwable ignored) {}
                        dismiss.run();
                        return true;
                    }
                    return false;
                }
            });

            a.setContentView(root);
            root.requestFocus();
            showing = new WeakReference<Activity>(a);

            // Dismiss exactly when the existing flow stops listening (see Nv168QsPure).
            final Runnable[] poll = new Runnable[1];
            poll[0] = new Runnable() { public void run() {
                if (showing.get() != a || a.isFinishing()) return;
                if (Nv159Qs.svcRunning) seenRunning = true;
                long elapsed = System.currentTimeMillis() - startedAt;
                if (Nv168QsPure.shouldDismiss(seenRunning, Nv159Qs.svcRunning,
                        Nv159Qs.trampPending, elapsed)) {
                    Log.i(TAG, "effect dismiss seen=" + seenRunning + " elapsed=" + elapsed);
                    dismiss.run();
                    return;
                }
                main.postDelayed(poll[0], Nv168QsPure.POLL_MS);
            } };
            main.postDelayed(poll[0], Nv168QsPure.POLL_MS);
            return true;
        } catch (Throwable e) {
            Log.w(TAG, "show", e);
            showing = new WeakReference<Activity>(null);
            return false;
        }
    }

    /** Service confirmed foreground: the effect has seen the listen really start. */
    static void onServiceForeground() { seenRunning = true; }

    private static int dp(Activity a, int v) {
        return Math.round(v * a.getResources().getDisplayMetrics().density);
    }

    /** Dim + glow + animated white bars. Cheap: 7 round bars, ~30 fps, only while attached. */
    private static final class BarsView extends View {
        private final long startedAt;
        private final Paint dim = new Paint();
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean attached;

        BarsView(Activity a, long startedAt) {
            super(a);
            this.startedAt = startedAt;
            dim.setColor(0x8C060A18); // deep navy dim over the app behind (reference look)
            bar.setColor(Color.WHITE);
            bar.setStyle(Paint.Style.STROKE);
            bar.setStrokeCap(Paint.Cap.ROUND);
            bar.setShadowLayer(26f, 0f, 0f, 0xCC8F7BFF);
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
            glow.setShader(new RadialGradient(cx, cy, glowR,
                    new int[]{0x667B61FF, 0x334D7CFF, 0x00000000},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, glowR, glow);

            float density = getResources().getDisplayMetrics().density;
            float barW = 9f * density, gap = 17f * density, maxH = 118f * density;
            bar.setStrokeWidth(barW);
            float total = gap * (Nv168QsPure.BARS - 1);
            long t = System.currentTimeMillis() - startedAt;
            for (int i = 0; i < Nv168QsPure.BARS; i++) {
                float x = cx - total / 2f + gap * i;
                float half = (float) (maxH * Nv168QsPure.barHeight(i, t)) / 2f;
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
