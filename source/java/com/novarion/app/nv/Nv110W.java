package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * NovarioN 1.10 item 1 (Nova 07:53): "Gaya NovarioN Waves" picker = dark cards like the mockup
 * (tasks/tugas109-7-waves-mockup.jpg): every style has a small animated preview (simulated music, ~30 fps,
 * only while the dialog is open), its name and a one-line description. Tap = choose, close, row subtitle updates.
 */
public final class Nv110W {
    private Nv110W() {}

    static {
        Nv105T.p("w110_sub", "Pick how the screen-edge waves move", "Pilih gerak gelombang di tepi layar", "Choisissez l'animation des vagues sur les bords", "Válaszd ki a képernyőszéli hullámok mozgását", "画面端の波の動きを選択", "選擇螢幕邊緣波浪的動態");
        Nv105T.p("w110_sel", "Selected", "Dipilih", "Sélectionné", "Kiválasztva", "選択中", "已選擇");
    }

    static int accent() {
        try {
            int pl = Nv160Set.effPal();   // r9-set: effective palette
            if (pl >= 2 && pl < Nv105Theme.PAL_SEED.length) return Nv105Theme.PAL_SEED[pl] | 0xFF000000;
        } catch (Throwable ignored) {}
        return 0xFF8A5CFF;
    }

    /** Animated preview of one style: left + right edge strips side by side. */
    static final class Pv extends View {
        final int sty;
        final Nv109W.St l = new Nv109W.St(), r = new Nv109W.St();
        final long t0 = System.nanoTime();
        boolean live = true;
        Pv(Context c, int sty) { super(c); this.sty = sty; Nv109W.DENS = getResources().getDisplayMetrics().density; }
        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float sec = (System.nanoTime() - t0) / 1e9f + sty * 0.7f;
            int half = w / 2;
            int save = c.save();
            c.clipRect(0, 0, half, h);
            Nv109W.preview(c, l, sty, true, half, h, sec);
            c.restoreToCount(save);
            save = c.save();
            c.translate(w - half, 0);
            c.clipRect(0, 0, half, h);
            Nv109W.preview(c, r, sty, false, half, h, sec);
            c.restoreToCount(save);
            if (live && isAttachedToWindow()) postInvalidateDelayed(Nv157Mode.frameDelay(33));   // r14-perf: Efisien half rate
        }
        @Override protected void onDetachedFromWindow() { live = false; super.onDetachedFromWindow(); }
    }

    static GradientDrawable round(int fill, int stroke, int sw, float rad) {
        GradientDrawable g = new Nv225Gd();
        g.setColor(fill);
        g.setCornerRadius(rad);
        if (sw > 0) g.setStroke(sw, stroke);
        return g;
    }

    static void show(Activity a) {
        try {
            final Dialog d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            final float dp = a.getResources().getDisplayMetrics().density;
            final int acc = accent();
            final int cur = Nv109W.style();

            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            int pad = Math.round(18 * dp);
            col.setPadding(pad, pad, pad, Math.round(10 * dp));

            TextView title = new TextView(a);
            title.setText(Nv109W.t("w109_title"));
            title.setTextColor(0xFFFFFFFF);
            title.setTextSize(20f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            col.addView(title);
            TextView sub = new TextView(a);
            sub.setText(Nv105T.t("w110_sub"));
            sub.setTextColor(0xFFA9A6B8);
            sub.setTextSize(13f);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
            slp.bottomMargin = Math.round(12 * dp);
            col.addView(sub, slp);

            for (int i = 0; i < Nv109W.N; i++) {
                final int idx = i;
                boolean sel = i == cur;
                LinearLayout card = new LinearLayout(a);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                int cp = Math.round(10 * dp);
                card.setPadding(cp, cp, cp, cp);
                card.setBackground(round(sel ? 0xFF221E33 : 0xFF17151F, sel ? acc : 0xFF2C2938, Math.round((sel ? 2 : 1) * dp), 16 * dp));

                FrameLayout pvBox = new FrameLayout(a);
                pvBox.setBackground(round(0xFF0B0A10, 0, 0, 12 * dp));
                pvBox.setClipToOutline(true);
                Pv pv = new Pv(a, i);
                pvBox.addView(pv, new FrameLayout.LayoutParams(-1, -1));
                card.addView(pvBox, new LinearLayout.LayoutParams(Math.round(76 * dp), Math.round(84 * dp)));

                LinearLayout txt = new LinearLayout(a);
                txt.setOrientation(LinearLayout.VERTICAL);
                TextView name = new TextView(a);
                name.setText(Nv109W.t(Nv109W.KEYS[i]));
                name.setTextColor(0xFFFFFFFF);
                name.setTextSize(16f);
                name.setTypeface(Typeface.DEFAULT_BOLD);
                txt.addView(name);
                TextView desc = new TextView(a);
                desc.setText(Nv109W.t(Nv109W.KEYS[i] + "_d"));
                desc.setTextColor(0xFFB9B5C8);
                desc.setTextSize(13f);
                txt.addView(desc);
                if (sel) {
                    TextView badge = new TextView(a);
                    badge.setText(Nv105T.t("w110_sel"));
                    badge.setTextColor(acc);
                    badge.setTextSize(12f);
                    badge.setTypeface(Typeface.DEFAULT_BOLD);
                    LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
                    blp.topMargin = Math.round(4 * dp);
                    txt.addView(badge, blp);
                }
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
                tlp.leftMargin = Math.round(14 * dp);
                card.addView(txt, tlp);

                View dot = new View(a);
                dot.setBackground(round(sel ? acc : 0x00000000, sel ? acc : 0xFF5A566A, Math.round(2 * dp), 10 * dp));
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Math.round(20 * dp), Math.round(20 * dp));
                dlp.leftMargin = Math.round(8 * dp);
                card.addView(dot, dlp);

                card.setClickable(true);
                card.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        Nv109W.setStyle(idx);
                        try { d.dismiss(); } catch (Throwable ignored) {}
                    }
                });
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
                clp.bottomMargin = Math.round(10 * dp);
                col.addView(card, clp);
            }

            ScrollView sv = new ScrollView(a);
            sv.setVerticalScrollBarEnabled(false);
            sv.addView(col);
            FrameLayout root = new FrameLayout(a);
            root.setBackground(round(0xF20F0E15, 0xFF2C2938, Math.round(dp), 24 * dp));
            root.addView(sv, new FrameLayout.LayoutParams(-1, -2));
            d.setContentView(root);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                int sw = a.getResources().getDisplayMetrics().widthPixels, sh = a.getResources().getDisplayMetrics().heightPixels;
                w.setLayout(Math.min(sw - Math.round(32 * dp), Math.round(460 * dp)), ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            d.show();
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "110 waves dialog", t);
        }
    }
}
