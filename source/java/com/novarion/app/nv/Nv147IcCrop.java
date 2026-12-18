package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/** NovarioN 1.10 vc47 task 12 (worker ic): themed crop screen for "Ikon aplikasi" (square, pan + pinch, live previews). */
final class Nv147IcCrop {
    private Nv147IcCrop() {}

    static String t(String k) { return Nv105T.t(k); }

    static void show(final Activity a, final Bitmap bmp) {
        final Nv120.Th th = Nv120.th(a);
        final Dialog d = new Dialog(a, android.R.style.Theme_DeviceDefault_NoActionBar);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = Nv120Pl.col(a);
        root.setBackgroundColor(th.bg);
        int top = 0;
        try { top = Nv120.statusBar(a); } catch (Throwable ignored) {}
        root.setPadding(0, top + Nv120.dp(a, 12), 0, Nv120.dp(a, 20));
        final int p12 = Nv120.dp(a, 12), p20 = Nv120.dp(a, 20);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets in) {
                // edge-to-edge (Android 15) or not: keep title + buttons clear of the system bars
                v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop() + p12, in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom() + p20);
                return in;
            }
        });

        TextView title = Nv120.tv(a, t("ic147_crop"), 21f, Nv120.on(th.bg), true);
        title.setPadding(Nv120.dp(a, 22), 0, Nv120.dp(a, 22), 0);
        root.addView(title);
        TextView hint = Nv120.tv(a, t("ic147_crop_h"), 13.5f, Nv120.on2(th.bg), false);
        hint.setPadding(Nv120.dp(a, 22), Nv120.dp(a, 2), Nv120.dp(a, 22), Nv120.dp(a, 10));
        root.addView(hint);

        final CropView cv = new CropView(a, bmp, th.acc);
        root.addView(cv, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout prev = new LinearLayout(a);
        prev.setGravity(Gravity.CENTER);
        prev.setPadding(0, Nv120.dp(a, 14), 0, Nv120.dp(a, 6));
        final Preview pr = new Preview(a, false), ps = new Preview(a, true);
        prev.addView(labelled(a, th, pr, t("ic147_round")));
        View gap = new View(a);
        prev.addView(gap, new LinearLayout.LayoutParams(Nv120.dp(a, 36), 1));
        prev.addView(labelled(a, th, ps, t("ic147_squircle")));
        root.addView(prev);
        cv.listener = new Runnable() { public void run() {
            int[] r = cv.src();
            Rect rr = new Rect(r[0], r[1], r[0] + r[2], r[1] + r[2]);
            pr.set(bmp, rr); ps.set(bmp, rr);
        }};

        LinearLayout btns = new LinearLayout(a);
        btns.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        btns.setPadding(Nv120.dp(a, 20), Nv120.dp(a, 12), Nv120.dp(a, 20), 0);
        TextView cancel = Nv147Ic.button(a, th, t("ic147_cancel"), false);
        TextView use = Nv147Ic.button(a, th, t("ic147_use"), true);
        // buttons sit on the page colour, not on a card
        cancel.setTextColor(Nv120.on(th.bg));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, Nv120.dp(a, 48), 1f);
        btns.addView(cancel, bl);
        View g2 = new View(a);
        btns.addView(g2, new LinearLayout.LayoutParams(Nv120.dp(a, 12), 1));
        btns.addView(use, new LinearLayout.LayoutParams(0, Nv120.dp(a, 48), 1f));
        root.addView(btns);

        cancel.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d); } });
        use.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            int[] r = cv.src();
            Nv120Pl.dismiss(d);
            Nv147Ic.apply(a, bmp, r);
        }});

        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(th.bg));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            try { w.setStatusBarColor(th.bg); w.setNavigationBarColor(th.bg); } catch (Throwable ignored) {}
            w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            // draw behind the bars; the insets listener above pads the content (same result with or without enforced edge-to-edge)
            try { w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | (th.dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)); } catch (Throwable ignored) {}
        }
        d.show();
    }

    static View labelled(Context c, Nv120.Th th, View v, String label) {
        LinearLayout l = Nv120Pl.col(c);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.addView(v, new LinearLayout.LayoutParams(Nv120.dp(c, 64), Nv120.dp(c, 64)));
        TextView tv = Nv120.one(c, label, 12.5f, Nv120.on2(th.bg), false);
        tv.setPadding(0, Nv120.dp(c, 6), 0, 0);
        l.addView(tv);
        return l;
    }

    /** Image under a fixed square frame; drag pans, pinch zooms; the frame is always fully covered. */
    static final class CropView extends View {
        final Bitmap bmp; final int acc;
        float scale = -1, tx, ty, frame, fx, fy;
        Runnable listener;
        final Paint img = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        final Paint dim = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), guide = new Paint(Paint.ANTI_ALIAS_FLAG);
        final ScaleGestureDetector sg;
        float lx, ly; int pid = -1;

        CropView(Context c, Bitmap b, int acc) {
            super(c);
            bmp = b; this.acc = acc;
            dim.setColor(0x99000000);
            line.setStyle(Paint.Style.STROKE); line.setColor(Color.WHITE); line.setStrokeWidth(Nv120.dp(c, 2));
            guide.setStyle(Paint.Style.STROKE); guide.setColor(0x80FFFFFF); guide.setStrokeWidth(Nv120.dp(c, 1));
            guide.setPathEffect(new android.graphics.DashPathEffect(new float[]{Nv120.dp(c, 6), Nv120.dp(c, 5)}, 0));
            sg = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override public boolean onScale(ScaleGestureDetector g) {
                    float f = g.getScaleFactor();
                    float ns = scale * f;
                    // zoom around the pinch focus
                    tx = g.getFocusX() - (g.getFocusX() - tx) * (ns / scale);
                    ty = g.getFocusY() - (g.getFocusY() - ty) * (ns / scale);
                    scale = ns;
                    fix();
                    return true;
                }
            });
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            float pad = Nv120.dp(getContext(), 24);
            frame = Math.max(1, Math.min(w, h) - 2 * pad);
            fx = (w - frame) / 2f; fy = (h - frame) / 2f;
            if (scale < 0) {   // start: centred, covering the frame
                scale = Nv147IcPure.minScale(bmp.getWidth(), bmp.getHeight(), frame);
                tx = fx + (frame - bmp.getWidth() * scale) / 2f;
                ty = fy + (frame - bmp.getHeight() * scale) / 2f;
            }
            fix();
        }

        void fix() {
            float mx = Nv147IcPure.minScale(bmp.getWidth(), bmp.getHeight(), frame) * 8f;
            float[] r = Nv147IcPure.clamp(bmp.getWidth(), bmp.getHeight(), scale, tx, ty, fx, fy, frame, mx);
            scale = r[0]; tx = r[1]; ty = r[2];
            invalidate();
            if (listener != null) listener.run();
        }

        int[] src() { return Nv147IcPure.srcRect(bmp.getWidth(), bmp.getHeight(), scale, tx, ty, fx, fy, frame); }

        @Override public boolean onTouchEvent(MotionEvent e) {
            sg.onTouchEvent(e);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    pid = e.getPointerId(0); lx = e.getX(); ly = e.getY();
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                case MotionEvent.ACTION_POINTER_UP: {
                    int up = e.getActionIndex();
                    if (e.getPointerId(up) == pid) {
                        int ni = up == 0 ? 1 : 0;
                        pid = e.getPointerId(ni); lx = e.getX(ni); ly = e.getY(ni);
                    }
                    return true;
                }
                case MotionEvent.ACTION_MOVE: {
                    int i = e.findPointerIndex(pid);
                    if (i < 0) { pid = e.getPointerId(0); i = 0; lx = e.getX(0); ly = e.getY(0); }
                    float x = e.getX(i), y = e.getY(i);
                    if (!sg.isInProgress()) { tx += x - lx; ty += y - ly; fix(); }
                    lx = x; ly = y;
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    pid = -1;
                    return true;
            }
            return true;
        }

        @Override protected void onDraw(Canvas c) {
            if (scale <= 0) return;
            RectF dst = new RectF(tx, ty, tx + bmp.getWidth() * scale, ty + bmp.getHeight() * scale);
            c.drawBitmap(bmp, null, dst, img);
            Path hole = new Path();
            hole.setFillType(Path.FillType.EVEN_ODD);
            hole.addRect(0, 0, getWidth(), getHeight(), Path.Direction.CW);
            hole.addRect(fx, fy, fx + frame, fy + frame, Path.Direction.CW);
            c.drawPath(hole, dim);
            c.drawRect(fx, fy, fx + frame, fy + frame, line);
            // round-mask guide (what a round launcher shows)
            c.drawCircle(fx + frame / 2f, fy + frame / 2f, frame / 2f, guide);
            // thirds
            for (int k = 1; k < 3; k++) {
                c.drawLine(fx + frame * k / 3f, fy, fx + frame * k / 3f, fy + frame, guide);
                c.drawLine(fx, fy + frame * k / 3f, fx + frame, fy + frame * k / 3f, guide);
            }
        }
    }

    /** Live icon preview: round or rounded square (≈ launcher masks). */
    static final class Preview extends View {
        final boolean squircle;
        Bitmap bmp; Rect src;
        final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        Preview(Context c, boolean squircle) {
            super(c);
            this.squircle = squircle;
            ring.setStyle(Paint.Style.STROKE); ring.setStrokeWidth(Nv120.dp(c, 1)); ring.setColor(0x33FFFFFF);
            setLayerType(View.LAYER_TYPE_HARDWARE, null);
        }
        void set(Bitmap b, Rect r) { bmp = b; src = r; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            if (bmp == null || src == null) return;
            float w = getWidth(), h = getHeight(), s = Math.min(w, h);
            RectF dst = new RectF((w - s) / 2f, (h - s) / 2f, (w + s) / 2f, (h + s) / 2f);
            Path clip = new Path();
            if (squircle) clip.addRoundRect(dst, s * 0.28f, s * 0.28f, Path.Direction.CW);
            else clip.addOval(dst, Path.Direction.CW);
            c.save();
            c.clipPath(clip);
            c.drawBitmap(bmp, src, dst, p);
            c.restore();
            c.drawPath(clip, ring);
        }
    }
}
