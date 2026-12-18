package com.novarion.app.nv;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.view.MotionEvent;
import android.graphics.Outline;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.MusicService;

/** NovarioN 1.19 (task 8): Ambient mode — calm full-screen now-playing view; tap anywhere to exit. */
public final class Nv119Ambient {
    private Nv119Ambient() {}

    static volatile Dialog cur;

    static MediaMetadata now() {
        try {
            MusicService s = Nv119Menu.service();
            if (s != null) return (MediaMetadata) s.currentMediaMetadata.getValue();
        } catch (Throwable ignored) {}
        return null;
    }

    public static void show(final Activity a) {
        try {
            if (cur != null && cur.isShowing()) return;
            final Dialog d = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
            cur = d;
            FrameLayout root = new FrameLayout(a);
            root.setBackgroundColor(0xFF07050F);
            final ImageView back = new ImageView(a);
            back.setScaleType(ImageView.ScaleType.CENTER_CROP);
            back.setAlpha(0.75f);
            if (Build.VERSION.SDK_INT >= 31 && Nv157Mode.blur()) {   // r6-set: Efisien = no blur (pre-31 look)
                try { back.setRenderEffect(RenderEffect.createBlurEffect(90f, 90f, Shader.TileMode.CLAMP)); } catch (Throwable ignored) {}
            } else {
                back.setScaleX(1.3f); back.setScaleY(1.3f); back.setAlpha(0.35f);
            }
            root.addView(back, new FrameLayout.LayoutParams(-1, -1));
            View shade = new View(a);
            shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x66000000, 0x99000000, 0xDD000000}));
            root.addView(shade, new FrameLayout.LayoutParams(-1, -1));

            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            int sz = Math.round(Math.min(a.getResources().getDisplayMetrics().widthPixels * 0.72f, Nv119Menu.dp(a, 320)));
            FrameLayout art = new FrameLayout(a);
            final View glow = new View(a);
            GradientDrawable gd = new Nv225Gd();
            gd.setGradientType(GradientDrawable.RADIAL_GRADIENT);
            gd.setGradientRadius(sz * 0.75f);
            gd.setColors(new int[]{0x662E8C9B, 0x332E8C9B, 0x00000000});   // 237 bukan ungu kosong
            glow.setBackground(gd);
            int gs = Math.round(sz * 1.5f);
            art.addView(glow, new FrameLayout.LayoutParams(gs, gs, Gravity.CENTER));
            final ImageView cover = new ImageView(a);
            cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
            final float rr = Nv119Menu.dp(a, 24);
            cover.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), rr); }
            });
            cover.setClipToOutline(true);
            cover.setElevation(Nv119Menu.dp(a, 12));
            art.addView(cover, new FrameLayout.LayoutParams(sz, sz, Gravity.CENTER));
            // 233 Nova 19:41: ambient mengikuti layer aktif
            final int ambMode = Nv147Pt.view();
            final AmbientView amb = new AmbientView(a, ambMode, cover, d);
            if (ambMode != Nv147PtPure.VIEW_GAMBAR) {
                cover.setVisibility(View.INVISIBLE);   // tetap memuat sampul
                art.addView(amb, new FrameLayout.LayoutParams(gs, gs, Gravity.CENTER));
            }
            col.addView(art, new LinearLayout.LayoutParams(gs, gs));
            final TextView title = new TextView(a);
            title.setTextColor(0xFFF7F5FF); title.setTextSize(24); title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            title.setGravity(Gravity.CENTER); title.setMaxLines(2);
            title.setPadding(Nv119Menu.dp(a, 28), Nv119Menu.dp(a, 4), Nv119Menu.dp(a, 28), Nv119Menu.dp(a, 4));
            col.addView(title, new LinearLayout.LayoutParams(-1, -2));
            final TextView artist = new TextView(a);
            artist.setTextColor(0xFFD3CBF2); artist.setTextSize(16); artist.setGravity(Gravity.CENTER); artist.setSingleLine(true);
            col.addView(artist, new LinearLayout.LayoutParams(-1, -2));
            root.addView(col, new FrameLayout.LayoutParams(-1, -1));
            TextView hint = new TextView(a);
            hint.setText(Nv105T.t("pm119_tap_exit")); hint.setTextColor(0x99FFFFFF); hint.setTextSize(12.5f); hint.setGravity(Gravity.CENTER);
            FrameLayout.LayoutParams hl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
            hl.bottomMargin = Nv119Menu.dp(a, 36);
            root.addView(hint, hl);
            root.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });

            final ValueAnimator breath = ValueAnimator.ofFloat(0f, 1f);
            breath.setDuration(4200);
            breath.setRepeatMode(ValueAnimator.REVERSE);
            breath.setRepeatCount(ValueAnimator.INFINITE);
            breath.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(ValueAnimator va) {
                    float f = (Float) va.getAnimatedValue();
                    glow.setAlpha(0.45f + 0.55f * f);
                    glow.setScaleX(0.9f + 0.14f * f); glow.setScaleY(0.9f + 0.14f * f);
                    cover.setScaleX(1f + 0.015f * f); cover.setScaleY(1f + 0.015f * f);
                }
            });
            final String[] last = {null};
            final Runnable poll = new Runnable() { public void run() {
                try {
                    MediaMetadata m = now();
                    if (m != null && !m.id.equals(last[0])) {
                        last[0] = m.id;
                        title.setText(m.title);
                        artist.setText(Nv119Menu.artists(m));
                        try { NvUtil.image(cover, m.thumbnailUrl, 1080); } catch (Throwable ignored) {}
                        try { NvUtil.image(back, m.thumbnailUrl, 360); } catch (Throwable ignored) {}
                        try { amb.centerTried = false; amb.centerBmp = null; amb.invalidate(); } catch (Throwable ignored) {}
                    }
                } catch (Throwable ignored) {}
                if (d.isShowing()) NvUtil.MAIN.postDelayed(this, 1000);
            }};
            d.setContentView(root);
            Window w = d.getWindow();
            if (w != null) {
                w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_FULLSCREEN);
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                try { w.setWindowAnimations(android.R.style.Animation_Dialog); } catch (Throwable ignored) {}
            }
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                public void onDismiss(android.content.DialogInterface di) { breath.cancel(); cur = null; }
            });
            d.show();
            breath.start();
            NvUtil.MAIN.post(poll);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "119 ambient", t); }
    }

    /** 233: ambient per layer — Kartu 3D interaktif, Piringan berputar
     *  dengan foto/video tengah pengguna, Clasic biasa (sampul tengah). */
    static final class AmbientView extends View {
        final int mode; final ImageView coverIv; final Dialog dialog;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float rotX = -8f, rotY = -14f, lastX, lastY, downX, downY, spin;
        float spinVel, lastAng; long lastT, lastDraw;   // 239 inersia piringan ambient
        boolean dragging;
        Bitmap centerBmp; boolean centerTried;
        AmbientView(Activity a, int mode, ImageView coverIv, Dialog d) {
            super(a); this.mode = mode; this.coverIv = coverIv; this.dialog = d;
        }
        Bitmap coverBmp() {
            try {
                if (coverIv.getDrawable() instanceof BitmapDrawable)
                    return ((BitmapDrawable) coverIv.getDrawable()).getBitmap();
            } catch (Throwable ignored) {}
            return null;
        }
        Bitmap center() {
            if (centerTried) return centerBmp;
            centerTried = true;
            try {
                int cm = Nv145Pl.center(getContext());
                if (cm == Nv145PlPure.CENTER_PHOTO)
                    centerBmp = BitmapFactory.decodeFile(
                            Nv145Pl.centerFile(getContext(), false).getAbsolutePath());
                else if (cm == Nv145PlPure.CENTER_VIDEO) {
                    android.media.MediaMetadataRetriever r =
                            new android.media.MediaMetadataRetriever();
                    r.setDataSource(Nv145Pl.centerFile(getContext(), true).getAbsolutePath());
                    centerBmp = r.getFrameAtTime(0);
                    r.release();
                }
            } catch (Throwable ignored) {}
            return centerBmp;
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (mode == Nv147PtPure.VIEW_VINYL) {
                // 239 Nova 21:11: ambient piringan bisa diinteraksi,
                // seret memutar, lepas melambat perlahan (inersia)
                // sampai kecepatan normal. Bukan 3D.
                float cx = getWidth() / 2f, cy = getHeight() / 2f;
                double ang = Math.toDegrees(Math.atan2(e.getY() - cy, e.getX() - cx));
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getX(); downY = e.getY(); dragging = false;
                        lastAng = (float) ang; lastT = e.getEventTime();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (Math.hypot(e.getX() - downX, e.getY() - downY) > 24) dragging = true;
                        if (dragging) {
                            double dAng = ang - lastAng;
                            if (dAng > 180) dAng -= 360; else if (dAng < -180) dAng += 360;
                            spin = (float) ((spin + dAng) % 360);
                            long dt = Math.max(1, e.getEventTime() - lastT);
                            spinVel = (float) (dAng * 16.7 / dt);   // derajat per frame
                            invalidate();
                        }
                        lastAng = (float) ang; lastT = e.getEventTime();
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!dragging) dialog.dismiss();   // ketuk keluar tetap
                        else postInvalidateDelayed(16);
                        return true;
                }
                return true;
            }
            if (mode != Nv147PtPure.VIEW_KARTU) {
                if (e.getAction() == MotionEvent.ACTION_UP) dialog.dismiss();
                return true;
            }
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downX = lastX = e.getX(); downY = lastY = e.getY(); dragging = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getX() - lastX, dy = e.getY() - lastY;
                    lastX = e.getX(); lastY = e.getY();
                    if (Math.hypot(e.getX() - downX, e.getY() - downY) > 24) dragging = true;
                    if (dragging) {
                        rotY = Math.max(-170f, Math.min(170f, rotY + dx * 0.45f));
                        rotX = Math.max(-60f, Math.min(60f, rotX - dy * 0.35f));
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!dragging) dialog.dismiss();   // ketuk keluar tetap
                    else { rotX = -8f; rotY = -14f; invalidate(); }   // pegas balik
                    return true;
            }
            return true;
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f;
            float d = getResources().getDisplayMetrics().density;
            Bitmap bmp = coverBmp();
            if (mode == Nv147PtPure.VIEW_VINYL) {
                boolean playing = false;
                try { playing = Nv119Menu.player() != null && Nv119Menu.player().isPlaying(); }
                catch (Throwable ignored) {}
                // 239 inersia: kecepatan seret melambat perlahan ke
                // kecepatan normal (0.55/frame saat main, 0 saat jeda)
                float base = playing ? 0.55f : 0f;
                long nowMs = System.currentTimeMillis();
                float frames = lastDraw == 0 ? 1f
                        : Math.min(4f, (nowMs - lastDraw) / 16.7f);
                lastDraw = nowMs;
                if (!dragging) {
                    spinVel += (base - spinVel) * Math.min(1f, 0.045f * frames);
                    if (Math.abs(spinVel - base) < 0.01f) spinVel = base;
                }
                spin = (spin + spinVel * frames) % 360f;
                float r = Math.min(w, h) * 0.42f;
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF0A0A0C);
                c.drawCircle(cx, cy, r, p);
                p.setStyle(Paint.Style.STROKE);
                for (int i = 1; i <= 7; i++) {
                    p.setStrokeWidth(1.2f * d);
                    p.setColor(i % 2 == 0 ? 0x33FFFFFF : 0x1AFFFFFF);
                    c.drawCircle(cx, cy, r * (0.55f + i * 0.06f), p);
                }
                // kilau berputar mengikuti spin agar putaran kelihatan
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * 0.10f);
                p.setColor(0x2EFFFFFF);
                c.drawArc(new RectF(cx - r * 0.82f, cy - r * 0.82f, cx + r * 0.82f, cy + r * 0.82f),
                        spin, 70f, false, p);
                c.drawArc(new RectF(cx - r * 0.82f, cy - r * 0.82f, cx + r * 0.82f, cy + r * 0.82f),
                        spin + 180f, 70f, false, p);
                Bitmap cb = center() != null ? center() : bmp;
                float lr = r * 0.52f;   // 237 label wajar, foto tengah jelas
                if (cb != null) {
                    int sc = c.save();
                    Path clip = new Path(); clip.addCircle(cx, cy, lr, Path.Direction.CW);
                    c.clipPath(clip);
                    c.rotate(spin, cx, cy);
                    // crop tengah persegi agar foto tidak gepeng/hitam
                    int bw = cb.getWidth(), bh = cb.getHeight(), side = Math.min(bw, bh);
                    android.graphics.Rect src = new android.graphics.Rect(
                            (bw - side) / 2, (bh - side) / 2, (bw + side) / 2, (bh + side) / 2);
                    RectF dst = new RectF(cx - lr, cy - lr, cx + lr, cy + lr);
                    Paint bp2 = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                    bp2.setColorFilter(new android.graphics.ColorMatrixColorFilter(
                            new android.graphics.ColorMatrix(new float[]{
                                    1.25f,0,0,0,18, 0,1.25f,0,0,18, 0,0,1.25f,0,18, 0,0,0,1,0})));
                    c.drawBitmap(cb, src, dst, bp2);
                    c.restoreToCount(sc);
                }
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.4f * d);
                p.setColor(0x99FFFFFF); c.drawCircle(cx, cy, lr, p);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF111111);
                c.drawCircle(cx, cy, 7 * d, p);
                if (playing || Math.abs(spinVel) > 0.02f) postInvalidateDelayed(33);
                return;
            }
            // 237 Kartu ambient: kartu utuh di tengah, 2.5D manual
            // (Camera lama mendistorsi sampai terpotong kanan + oval abu)
            float cw = Math.min(w * 0.80f, h * 0.62f), ch = cw;
            float bob = (float) Math.sin(System.currentTimeMillis() / 900.0) * 4 * d;
            float top = cy - ch / 2f + bob;
            double ry = Math.toRadians(rotY), rx = Math.toRadians(rotX);
            float sx = (float) Math.cos(ry);
            float shear = (float) Math.sin(ry) * 0.16f;
            float squashY = 1f - (float) Math.abs(Math.sin(rx)) * 0.18f;
            boolean backFace = Math.abs(rotY) > 90f;
            // kabut lembut gradien radial, bukan oval abu solid
            for (int i = 0; i < 3; i++) {
                float fx = cx + (i - 1) * cw * 0.30f, fy = top + ch + 16 * d;
                Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
                fp.setShader(new android.graphics.RadialGradient(fx, fy, cw * 0.42f,
                        new int[]{0x40FFFFFF, 0x14FFFFFF, 0x00FFFFFF},
                        new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
                c.drawOval(new RectF(fx - cw * 0.42f, fy - 26 * d, fx + cw * 0.42f, fy + 26 * d), fp);
            }
            // pantulan air cerminan memudar mengikuti lebar kartu
            if (bmp != null && !backFace) {
                int sc = c.save();
                c.translate(cx, top + ch + 8 * d);
                c.scale(Math.max(0.12f, Math.abs(sx)), -0.34f);
                p.setAlpha(120);   // 239 pantulan ambient jelas
                c.drawBitmap(bmp, null, new RectF(-cw / 2f, 0, cw / 2f, ch), p);
                p.setAlpha(255);
                c.restoreToCount(sc);
            }
            // bayangan sinkron arah putar
            Paint shp = new Paint(Paint.ANTI_ALIAS_FLAG);
            shp.setShader(new android.graphics.RadialGradient(
                    cx - (float) Math.sin(ry) * cw * 0.22f, top + ch + 20 * d, cw * 0.55f,
                    new int[]{0x8C000000, 0x00000000}, null, Shader.TileMode.CLAMP));
            c.drawOval(new RectF(cx - cw * 0.55f, top + ch + 2 * d,
                    cx + cw * 0.55f, top + ch + 40 * d), shp);
            // kartu: skala X cos + geser vertikal tepi, ketebalan sisi
            int sc = c.save();
            c.translate(cx, top + ch / 2f);
            c.scale(Math.max(0.10f, Math.abs(sx)), squashY);
            c.skew(0f, shear * (sx < 0 ? -1f : 1f));
            RectF card = new RectF(-cw / 2f, -ch / 2f, cw / 2f, ch / 2f);
            float thick = 10 * d / Math.max(0.25f, Math.abs(sx));
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF0D2B33);
            c.drawRoundRect(new RectF(card.left + thick, card.top + thick * 0.5f,
                    card.right + thick, card.bottom + thick * 0.5f), 18 * d, 18 * d, p);
            p.setColor(0xFF101418);
            c.drawRoundRect(card, 18 * d, 18 * d, p);
            int sc2 = c.save();
            Path clip = new Path();
            clip.addRoundRect(card, 18 * d, 18 * d, Path.Direction.CW);
            c.clipPath(clip);
            if (backFace) {
                Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG);
                gp.setShader(new android.graphics.LinearGradient(card.left, card.top, card.right, card.bottom,
                        new int[]{0xFF0B3D4A, 0xFF07222B}, null, Shader.TileMode.CLAMP));
                c.drawRect(card, gp);
                p.setColor(0xFF3DFFC8); p.setTextSize(30 * d);
                p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                p.setTextAlign(Paint.Align.CENTER);
                c.drawText("NovarioN", 0, -6 * d, p);
                p.setTextAlign(Paint.Align.LEFT);
                // 244 badge kualitas stiker belakang kartu ambient,
                // di bawah teks, ikut transformasi kartu (skala/skew).
                // 306 permukaan Kartu: Medium/High/Lossless tetap tampil.
                try {
                    float bw244 = Nv158Pl.badgeW(d * 1.25f, true);   // 306 Kartu
                    if (bw244 > 0f) Nv158Pl.drawBadge(c, bw244 / 2f, 30 * d, d * 1.25f, true);   // 306
                } catch (Throwable ignored) {}
            } else if (bmp != null) {
                int bw = bmp.getWidth(), bh = bmp.getHeight(), side = Math.min(bw, bh);
                android.graphics.Rect src = new android.graphics.Rect(
                        (bw - side) / 2, (bh - side) / 2, (bw + side) / 2, (bh + side) / 2);
                Paint bp3 = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                c.drawBitmap(bmp, src, card, bp3);
            }
            c.restoreToCount(sc2);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f * d);
            p.setColor(0xCCFFFFFF); c.drawRoundRect(card, 18 * d, 18 * d, p);
            c.restoreToCount(sc);
            // 244 badge bawah kartu ambient dihapus; kini di belakang kartu
            postInvalidateDelayed(50);
        }
    }
}
