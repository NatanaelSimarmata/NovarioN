package com.novarion.app.nv;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Build;
import android.util.Log;
import android.widget.RemoteViews;
import com.metrolist.music.widget.NovarionWidgetRenderer;
import com.metrolist.music.widget.NovarionWidgetState;
import java.io.InputStream;
import java.util.HashMap;

/** TUGAS 1: every NovarioN widget (1x1, 2x2, 4x1, 2x4, 4x2) = Cosmos + Kristal Diamond, inside the crystal frame only. */
public final class Nv105Widget {
    private Nv105Widget() {}

    static final HashMap<String, Bitmap> ASSETS = new HashMap<String, Bitmap>();
    static final HashMap<Integer, Typeface> FONTS = new HashMap<Integer, Typeface>();
    static final String A_PP = "com.metrolist.music.widget.PLAY_PAUSE",
            A_NEXT = "com.metrolist.music.widget.NEXT", A_PREV = "com.metrolist.music.widget.PREVIOUS";
    static final long MAX_PX = 520_000L;
    static final float MAX_SIDE = 900f;

    /** Hook from NovarionWidgetRenderer.build(...). Returns null to fall back to the old renderer. */
    public static RemoteViews build(Context ctx, Object cfg, NovarionWidgetState st, int wdp, int hdp, boolean flag) {
        try {
            return render(ctx, st, Math.max(40, wdp), Math.max(40, hdp));
        } catch (Throwable t) {
            Log.w("NovarioN", "widget105", t);
            return null;
        }
    }

    static RemoteViews render(Context ctx, NovarionWidgetState st, int wdp, int hdp) {
        Resources res = ctx.getResources();
        float dens = res.getDisplayMetrics().density;
        // build 2: same budget as the 1.04 widget that launchers accepted (longest side <= 900 px, <= MAX_PX pixels),
        // so the RemoteViews never exceeds the launcher / binder bitmap limits.
        float longest = Math.max(wdp, hdp) * dens;
        if (longest > MAX_SIDE) dens = dens * (MAX_SIDE / longest);
        long px = (long) (wdp * dens) * (long) (hdp * dens);
        if (px > MAX_PX) dens = (float) (dens * Math.sqrt(MAX_PX / (double) px));
        final int w = Math.max(1, Math.round(wdp * dens)), h = Math.max(1, Math.round(hdp * dens));
        int mode = NvwLayout.mode(wdp, hdp);
        final float k = NvwLayout.scale(mode, w, h);

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.scale(k, k);
        CanvasP p = new CanvasP(ctx, c, st == null ? null : st.cover);
        String title = st == null ? null : st.title;
        String artist = st == null ? null : st.artist;
        boolean idle = title == null || title.trim().length() == 0;
        if (idle) { title = Nv105T.t("w_idle"); artist = Nv105T.t("w_tap"); }
        long pos = st == null ? 0 : st.position, dur = st == null ? 0 : st.duration;
        NvwLayout.draw(p, mode, w / k, h / k, title, artist, "NovarioN Player", pos, dur, st != null && st.isPlaying);

        String pkg = ctx.getPackageName();
        boolean abs = Build.VERSION.SDK_INT >= 31;
        int layout = res.getIdentifier(abs ? "nv105_widget" : "nv105_widget_row", "layout", pkg);
        RemoteViews rv = new RemoteViews(pkg, layout);
        int img = id(res, pkg, "nvw_img");
        Bitmap send = bmp;
        if (Build.VERSION.SDK_INT >= 31) {
            // ashmem-backed immutable copy: sent to the launcher as a shared fd instead of being copied into the binder buffer
            try { Bitmap sh = bmp.asShared(); if (sh != null) send = sh; } catch (Throwable ignored) {}
        }
        rv.setImageViewBitmap(img, send);
        String cd = idle ? "NovarioN" : (title + (artist == null || artist.length() == 0 ? "" : " - " + artist));
        rv.setContentDescription(img, cd);

        PendingIntent open = openApp(ctx);
        rv.setOnClickPendingIntent(id(res, pkg, "nvw_root"), open);
        int[] hits = {id(res, pkg, "nvw_hit_open"), id(res, pkg, "nvw_hit_prev"), id(res, pkg, "nvw_hit_play"), id(res, pkg, "nvw_hit_next")};
        PendingIntent[] acts = {open, NovarionWidgetRenderer.actionIntent(ctx, A_PREV),
                NovarionWidgetRenderer.actionIntent(ctx, A_PP), NovarionWidgetRenderer.actionIntent(ctx, A_NEXT)};
        for (int i = 0; i < 4; i++) {
            if (hits[i] == 0) continue;
            rv.setOnClickPendingIntent(hits[i], acts[i]);
            RectF r = p.hits[i];
            if (abs) {
                if (r == null) { rv.setViewVisibility(hits[i], 8); continue; }
                float f = k / dens; // design unit -> dp
                rv.setViewVisibility(hits[i], 0);
                rv.setViewLayoutWidth(hits[i], r.width() * f, 1);
                rv.setViewLayoutHeight(hits[i], r.height() * f, 1);
                rv.setViewLayoutMargin(hits[i], 4 /* START */, r.left * f, 1);
                rv.setViewLayoutMargin(hits[i], 1 /* TOP */, r.top * f, 1);
            } else if (i > 0) {
                // pre-Android 12: three equal columns (prev | play | next); TINY = play only
                rv.setViewVisibility(hits[i], r == null ? 8 : 0);
            }
        }
        return rv;
    }

    static int id(Resources res, String pkg, String n) { return res.getIdentifier(n, "id", pkg); }

    static PendingIntent openApp(Context ctx) {
        Intent i = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
        if (i == null) i = new Intent(Intent.ACTION_MAIN).setPackage(ctx.getPackageName());
        i.putExtra("nv152_norestore", true);   // 1.23 C6
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        return PendingIntent.getActivity(ctx, 0x4e5d105, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static synchronized Bitmap asset(Context ctx, String name) {
        Bitmap b = ASSETS.get(name);
        if (b != null) return b;
        String file = "nv105/" + name + ("nvw_base".equals(name) ? ".webp" : name.startsWith("nv105_cover_def") ? ".jpg" : ".png");
        try {
            InputStream in = ctx.getAssets().open(file);
            try { b = BitmapFactory.decodeStream(in); } finally { in.close(); }
        } catch (Throwable t) { Log.w("NovarioN", "asset " + file, t); }
        if (b != null) ASSETS.put(name, b);
        return b;
    }

    static synchronized Typeface font(Context ctx, int weight) {
        Typeface t = FONTS.get(weight);
        if (t != null) return t;
        String n = weight >= 700 ? "Bold" : weight >= 600 ? "SemiBold" : "Medium";
        try { t = Typeface.createFromAsset(ctx.getAssets(), "nv105/Figtree-" + n + ".ttf"); }
        catch (Throwable e) { t = Typeface.create(Typeface.SANS_SERIF, weight >= 600 ? Typeface.BOLD : Typeface.NORMAL); }
        FONTS.put(weight, t);
        return t;
    }

    static final class CanvasP implements NvwLayout.P {
        final Context ctx; final Canvas c; final Bitmap cover;
        final Paint img = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        final RectF[] hits = new RectF[4];

        CanvasP(Context ctx, Canvas c, Bitmap cover) { this.ctx = ctx; this.c = c; this.cover = cover; }

        public void img(String name, float sx, float sy, float sw, float sh, float dx, float dy, float dw, float dh) {
            Bitmap b = asset(ctx, name);
            if (b == null || dw <= 0 || dh <= 0) return;
            Rect src = sw <= 0 ? null : new Rect(Math.round(sx), Math.round(sy), Math.round(sx + sw), Math.round(sy + sh));
            c.drawBitmap(b, src, new RectF(dx, dy, dx + dw, dy + dh), img);
        }

        public void cover(float x, float y, float w, float h, float dim) {
            Bitmap b = cover;
            if (b == null || b.isRecycled()) b = asset(ctx, "nv105_cover_def");
            if (b == null) b = asset(ctx, "nvw_icon");
            if (b == null) return;
            float s = Math.max(w / b.getWidth(), h / b.getHeight());
            float cw = w / s, ch = h / s;
            float sx = (b.getWidth() - cw) / 2f, sy = (b.getHeight() - ch) / 2f;
            c.drawBitmap(b, new Rect(Math.round(sx), Math.round(sy), Math.round(sx + cw), Math.round(sy + ch)), new RectF(x, y, x + w, y + h), img);
            if (dim > 0) {
                Paint d = new Paint();
                d.setColor(((int) (dim * 255) << 24));
                c.drawRect(x, y, x + w, y + h, d);
            }
        }

        public float measure(String s, float size, int weight) {
            tp.setShader(null);
            tp.setTypeface(font(ctx, weight));
            tp.setTextSize(size);
            return tp.measureText(s);
        }

        public void text(String s, float x, float base, float size, int weight, int c1, int c2, int align) {
            float w = measure(s, size, weight);
            float sx = align == 1 ? x - w / 2f : align == 2 ? x - w : x;
            if (c1 != c2) {
                tp.setColor(0xFFFFFFFF);
                tp.setShader(new LinearGradient(sx, 0, sx + w, 0, c1, c2, Shader.TileMode.CLAMP));
            } else {
                tp.setShader(null);
                tp.setColor(c1);
            }
            c.drawText(s, sx, base, tp);
            tp.setShader(null);
        }

        public void hit(int which, float x, float y, float w, float h) {
            if (which >= 0 && which < 4) hits[which] = new RectF(x, y, x + w, y + h);
        }
    }
}
