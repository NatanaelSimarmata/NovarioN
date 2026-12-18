package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.metrolist.music.MainActivity;
import com.metrolist.music.ui.component.BottomSheetState;
import java.lang.ref.WeakReference;
import java.util.List;

/**
 * NovarioN 1.12 vc49 task 11 (worker cast) — Cast button in the now-playing top bar + themed device sheet.
 * The button is a small native view inside the Activity content, above the player (same technique as the vinyl overlay
 * Nv145PlView, no Compose group touched). It is shown only while the player sheet is fully open and the queue is closed,
 * portrait only. Position: left of the vinyl overlay's ⋮ (Piringan view) or the right end of the original top bar
 * ("Now Playing" row) in the Audio / Video views.
 * States: idle (outline icon) · searching / connecting (animated waves) · casting (filled icon + device name pill, teal).
 */
final class Nv149CastUi {
    private Nv149CastUi() {}
    static final String TAG = "Nv149Cast";

    static WeakReference<Btn> BTN = new WeakReference<Btn>(null);
    static volatile boolean looping;

    static void kick() {
        if (looping) return;
        looping = true;
        Nv149Cast.MAIN.removeCallbacks(LOOP);
        Nv149Cast.MAIN.post(LOOP);
    }

    static void refresh() { Btn b = BTN.get(); if (b != null) { b.requestLayout(); b.invalidate(); } }

    static final Runnable LOOP = new Runnable() {
        public void run() {
            long d;
            try { d = step(); } catch (Throwable t) { Log.w(TAG, "ui", t); d = 1000; }
            if (d < 0) { looping = false; return; }
            Nv149Cast.MAIN.postDelayed(this, d);
        }
    };

    static void hide() { Btn b = BTN.get(); if (b != null && b.getVisibility() != View.GONE) b.setVisibility(View.GONE); }

    static long step() {
        // 193: own Main ref (NvCtx.activity() null after Share killed this loop
        // permanently); never return -1 for a merely-unknown activity.
        Activity a = Nv145Pl.mainActivity();
        BottomSheetState ps = Nv145Pl.PLAYER.get();
        if (a == null || a.isFinishing() || ps == null) { hide(); return 1000; }
        View decor = a.getWindow() != null ? a.getWindow().getDecorView() : null;
        if (decor == null || decor.getWindowVisibility() != View.VISIBLE) { hide(); return 1000; }
        boolean alive = Nv143LbSheets.alive(ps.coroutineScope);
        float pr = alive ? ps.getProgress() : 0f;
        float qp = 0f;
        try { BottomSheetState qs = Nv145Pl.QUEUE.get(); if (qs != null && Nv143LbSheets.alive(qs.coroutineScope)) qp = qs.getProgress(); } catch (Throwable ignored) {}
        boolean land = a.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        boolean show = alive && pr > 0.92f && qp < 0.3f && !land;
        Btn b = BTN.get();
        if (!show) { hide(); return pr > 0.05f ? 80 : 500; }
        ViewGroup content = (ViewGroup) a.findViewById(android.R.id.content);
        if (content == null) return 500;
        if (b == null || b.getContext() != a || b.getParent() != content) {
            if (b != null && b.getParent() instanceof ViewGroup) ((ViewGroup) b.getParent()).removeView(b);
            b = new Btn(a);
            content.addView(b, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END));
            BTN = new WeakReference<Btn>(b);
        }
        if (content.getChildAt(content.getChildCount() - 1) != b) b.bringToFront();   // stay above the vinyl overlay
        // vinyl overlay visible -> sit left of its ⋮ (⋮ centre = w - 30dp, radius 18dp)
        Nv145PlView v = Nv145Pl.view();
        boolean overlay = v != null && v.getParent() != null && v.getVisibility() == View.VISIBLE && v.getAlpha() > 0.05f;
        boolean vinyl = overlay && v.layout == Nv145PlPure.LAYOUT_VINYL;
        boolean gambar = overlay && (v.layout == Nv145PlPure.LAYOUT_GAMBAR
                || v.layout == Nv145PlPure.LAYOUT_KARTU);   // 197/203: bottom-centre door
        int insetT = 0, insetB = 0;
        try { WindowInsets wi = content.getRootWindowInsets(); if (wi != null) { insetT = wi.getSystemWindowInsetTop(); insetB = wi.getSystemWindowInsetBottom(); } } catch (Throwable ignored) {}
        float dd = a.getResources().getDisplayMetrics().density;
        int right = gambar ? Math.max(0, decor.getWidth() / 2 - Math.round(18 * dd))
                : Math.round((vinyl ? 58 : 16) * dd);
        // vinyl: same row as the ⋮ glass circle (centre insetT + 28dp);
        // 196: Piringan row beside ⋮; original player: "Now Playing" row
        int top = gambar ? decor.getHeight() - insetB - Math.round(100 * dd)   // 200: centre on the bottom row (iconCy = B-82)
                : insetT + Math.round((vinyl ? 10 : 8) * dd);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) b.getLayoutParams();
        if (lp.topMargin != top || lp.rightMargin != right || lp.getMarginEnd() != right) {
            lp.topMargin = top; lp.rightMargin = right; lp.setMarginEnd(right);
            b.setLayoutParams(lp);
        }
        b.vinyl = vinyl || gambar;
        if (b.gambar != gambar) { b.gambar = gambar; b.requestLayout(); }   // 200: plain icon, no inner label
        b.setAlpha(Math.min(1f, (pr - 0.92f) / 0.06f) * ((vinyl || gambar) ? Math.min(1f, v.getAlpha()) : 1f));
        if (b.getVisibility() != View.VISIBLE) b.setVisibility(View.VISIBLE);
        b.invalidate();
        boolean anim = Nv149Cast.state == Nv149Cast.S_CONNECTING || Nv149Cast.state == Nv149Cast.S_LAUNCHING || (Nv149Cast.searching() && Nv149Cast.state == Nv149Cast.S_NONE && sheet != null);
        return anim ? 33 : 150;
    }

    // ================================================================== button
    static final class Btn extends View {
        final float d;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean vinyl;
        boolean gambar;   // 200
        static final int TEAL = 0xFF7FE0C8;

        Btn(Context c) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            tp.setTextSize(13 * d);
            tp.setColor(0xFFFFFFFF);
            tp.setFakeBoldText(true);
            setClickable(true);
            setContentDescription(Nv149Cast.t("cast149_title"));
            setOnClickListener(new View.OnClickListener() { public void onClick(View v) { open((Activity) getContext()); } });
        }

        String label() {
            if (gambar) return null;   // 200: device label is drawn below the icon by the overlay
            if (Nv149Cast.state == Nv149Cast.S_READY) return Nv149Cast.devName();
            return null;
        }

        @Override protected void onMeasure(int w, int h) {
            int hh = Math.round(36 * d), ww = hh;
            String l = label();
            if (l != null && l.length() > 0) ww = Math.round(Math.min(36 * d + tp.measureText(l) + 14 * d, 170 * d));
            setMeasuredDimension(ww, hh);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), r = h / 2f;
            int st = Nv149Cast.state;
            boolean on = st == Nv149Cast.S_READY;
            boolean busy = st == Nv149Cast.S_CONNECTING || st == Nv149Cast.S_LAUNCHING;
            // glass (same look as the vinyl overlay's round buttons);
            // 200 Gambar: plain icon on the blur, like the reference row
            if (!gambar) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(on ? 0x5A0E3B34 : 0x4D000000);
                c.drawRoundRect(new RectF(0, 0, w, h), r, r, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1f * d);
                p.setColor(on ? 0x997FE0C8 : 0x38FFFFFF);
                c.drawRoundRect(new RectF(0.5f * d, 0.5f * d, w - 0.5f * d, h - 0.5f * d), r, r, p);
            }
            int col = on ? TEAL : 0xF2FFFFFF;
            if (gambar && !on) {   // 202: cover tint like the rest of the row
                try { Nv145PlView pv = Nv145Pl.view(); if (pv != null) col = pv.gamTint; } catch (Throwable ignored) {}
            }
            float phase = busy || (Nv149Cast.searching() && sheet != null && st == Nv149Cast.S_NONE) ? (SystemClock.uptimeMillis() % 1200) / 1200f : -1f;
            icon(c, r, r, (gambar ? 27 : 20) * d, col, on, phase);   // 200: match row icons
            String l = label();
            if (l != null && l.length() > 0) {
                float avail = w - 36 * d - 12 * d;
                String s = TextUtils.ellipsize(l, new android.text.TextPaint(tp), avail, TextUtils.TruncateAt.END).toString();
                tp.setColor(col);
                c.drawText(s, 34 * d, h / 2f - (tp.descent() + tp.ascent()) / 2f, tp);
            }
            if (phase >= 0) postInvalidateOnAnimation();
        }

        /** Cast glyph (24-unit viewport, like res/drawable/cast.xml): screen corner + 2 waves + dot; waves pulse while busy. */
        void icon(Canvas c, float cx, float cy, float size, int col, boolean filled, float phase) {
            float u = size / 24f, ox = cx - size / 2f, oy = cy - size / 2f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(1.9f * u);
            p.setColor(col);
            Path s = new Path();
            s.moveTo(ox + 2 * u, oy + 8 * u);
            s.lineTo(ox + 2 * u, oy + 6 * u);
            s.quadTo(ox + 2 * u, oy + 4 * u, ox + 4 * u, oy + 4 * u);
            s.lineTo(ox + 20 * u, oy + 4 * u);
            s.quadTo(ox + 22 * u, oy + 4 * u, ox + 22 * u, oy + 6 * u);
            s.lineTo(ox + 22 * u, oy + 18 * u);
            s.quadTo(ox + 22 * u, oy + 20 * u, ox + 20 * u, oy + 20 * u);
            s.lineTo(ox + 14 * u, oy + 20 * u);
            c.drawPath(s, p);
            if (filled) {
                p.setStyle(Paint.Style.FILL);
                p.setColor((col & 0x00FFFFFF) | 0x66000000);
                c.drawRoundRect(new RectF(ox + 6 * u, oy + 7.5f * u, ox + 18.5f * u, oy + 16.5f * u), 1.2f * u, 1.2f * u, p);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(col);
            }
            for (int i = 0; i < 2; i++) {
                float rad = i == 0 ? 4 * u : 8 * u;
                int a = 255;
                if (phase >= 0) { float ph = (phase * 3f - (i + 1)) ; a = (int) (90 + 165 * Math.max(0f, 1f - Math.abs(ph))); }
                p.setAlpha(Math.min(255, a * (col >>> 24) / 255));
                c.drawArc(new RectF(ox + 2 * u - rad, oy + 20 * u - rad, ox + 2 * u + rad, oy + 20 * u + rad), -90, 90, false, p);
            }
            p.setAlpha(col >>> 24);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(ox + 2.6f * u, oy + 19.4f * u, 1.25f * u, p);
        }
    }

    // ================================================================== device sheet
    static Dialog sheet;

    static void open(final Activity a) {
        try {
            if (sheet != null && sheet.isShowing()) return;
            final Nv120.Th th = Nv120.th(a);
            final LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(0, Nv120.dp(a, 10), 0, Nv120.dp(a, 22));
            View grip = new View(a);
            grip.setBackground(Nv120.box(th.dark ? 0x55FFFFFF : 0x33000000, Nv120.dp(a, 3), 0, 0));
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(Nv120.dp(a, 36), Nv120.dp(a, 4));
            gl.gravity = Gravity.CENTER_HORIZONTAL; gl.bottomMargin = Nv120.dp(a, 12);
            col.addView(grip, gl);
            TextView title = Nv120.tv(a, Nv149Cast.t("cast149_title"), 20f, th.fg, true);
            title.setPadding(Nv120.dp(a, 22), 0, Nv120.dp(a, 22), Nv120.dp(a, 4));
            col.addView(title);
            final LinearLayout status = new LinearLayout(a);
            status.setGravity(Gravity.CENTER_VERTICAL);
            status.setPadding(Nv120.dp(a, 22), Nv120.dp(a, 2), Nv120.dp(a, 22), Nv120.dp(a, 8));
            final ProgressBar pb = new ProgressBar(a);
            pb.setIndeterminate(true);
            status.addView(pb, new LinearLayout.LayoutParams(Nv120.dp(a, 16), Nv120.dp(a, 16)));
            final TextView stx = Nv120.tv(a, "", 13.5f, th.fg2, false);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(0, -2, 1f); sl.leftMargin = Nv120.dp(a, 10);
            status.addView(stx, sl);
            col.addView(status);
            final LinearLayout list = new LinearLayout(a);
            list.setOrientation(LinearLayout.VERTICAL);
            col.addView(list);
            final Runnable render = new Runnable() { public void run() { render(a, th, list, pb, stx); } };
            Nv149Cast.WATCH.add(render);
            final Dialog dl = Nv120Pl.sheet(a, th, col);
            sheet = dl;
            dl.setOnDismissListener(new DialogInterface.OnDismissListener() { public void onDismiss(DialogInterface di) {
                Nv149Cast.WATCH.remove(render);
                if (sheet == dl) sheet = null;
                Nv149Cast.stopSearch();
                refresh();
            } });
            if (Nv149Cast.state == Nv149Cast.S_NONE) Nv149Cast.startSearch(a);
            render.run();
            dl.show();
            kick();
        } catch (Throwable t) { Log.w(TAG, "sheet", t); }
    }

    static void render(final Activity a, final Nv120.Th th, LinearLayout list, ProgressBar pb, TextView stx) {
        list.removeAllViews();
        int st = Nv149Cast.state;
        if (st == Nv149Cast.S_READY) {
            pb.setVisibility(View.GONE);
            stx.setText(Nv149Cast.t("cast149_vol"));
            list.addView(row(a, th, Nv149Cast.dev != null ? Nv149Cast.dev.kind : 0, Nv149Cast.devName(),
                    Nv149Cast.t("cast149_casting").replace("%s", Nv149Cast.devName()), true, null));
            TextView stop = Nv120.tv(a, Nv149Cast.t("cast149_stop"), 15f, th.onAcc, true);
            stop.setGravity(Gravity.CENTER);
            stop.setPadding(0, Nv120.dp(a, 12), 0, Nv120.dp(a, 12));
            stop.setBackground(Nv120.box(th.acc, Nv120.dp(a, 22), 0, 0));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.leftMargin = lp.rightMargin = Nv120.dp(a, 22); lp.topMargin = Nv120.dp(a, 14);
            stop.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                Nv149Cast.stop();
                Dialog s = sheet; if (s != null) s.dismiss();
            } });
            list.addView(stop, lp);
            return;
        }
        if (st == Nv149Cast.S_CONNECTING || st == Nv149Cast.S_LAUNCHING) {
            pb.setVisibility(View.VISIBLE);
            stx.setText(Nv149Cast.t("cast149_connecting").replace("%s", Nv149Cast.devName()));
        } else {
            boolean wifi = Nv149Cast.onWifi(a);
            List<Nv149Cast.Dev> ds = Nv149Cast.devices();
            boolean srch = Nv149Cast.searching();
            pb.setVisibility(srch ? View.VISIBLE : View.GONE);
            if (!wifi) stx.setText(Nv149Cast.t("cast149_wifi"));
            else if (ds.isEmpty() && (!srch || SystemClock.uptimeMillis() - Nv149Cast.searchStart > 8000)) stx.setText(Nv149Cast.t("cast149_none"));
            else stx.setText(Nv149Cast.t("cast149_searching"));
            if (srch && ds.isEmpty()) {
                // re-check the "nothing found" hint after 8 s
                Nv149Cast.MAIN.postDelayed(new Runnable() { public void run() { Nv149Cast.changed(); } }, 8200);
            }
        }
        // "This phone" first (selected while not casting)
        list.addView(row(a, th, -1, Nv149Cast.t("cast149_this"), null, st == Nv149Cast.S_NONE, st == Nv149Cast.S_NONE ? null : new View.OnClickListener() {
            public void onClick(View v) { Nv149Cast.stop(); }
        }));
        for (final Nv149Cast.Dev d : Nv149Cast.devices()) {
            String sub = d.kind == Nv149CastPure.KIND_SPEAKER ? Nv149Cast.t("cast149_speaker") : d.kind == Nv149CastPure.KIND_GROUP ? Nv149Cast.t("cast149_group") : Nv149Cast.t("cast149_tv");
            if (d.model != null && d.model.length() > 0 && d.kind != Nv149CastPure.KIND_GROUP) sub = d.model;
            boolean sel = Nv149Cast.dev != null && d.key.equals(Nv149Cast.dev.key);
            list.addView(row(a, th, d.kind, d.name, sub, sel, new View.OnClickListener() { public void onClick(View v) { Nv149Cast.connect(d); } }));
        }
    }

    /** Row: drawn device icon (kind -1 = phone), name, subtitle, selected tick. */
    static View row(Context c, final Nv120.Th th, final int kind, String name, String sub, final boolean sel, View.OnClickListener l) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Nv120.dp(c, 22), Nv120.dp(c, 11), Nv120.dp(c, 22), Nv120.dp(c, 11));
        r.setMinimumHeight(Nv120.dp(c, 58));
        final float d = c.getResources().getDisplayMetrics().density;
        View ic = new View(c) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas cv) {
                float w = getWidth(), h = getHeight();
                p.setColor(sel ? (th.acc & 0x00FFFFFF) | 0x2E000000 : th.card2);
                cv.drawCircle(w / 2f, h / 2f, Math.min(w, h) / 2f, p);
                p.setColor(sel ? th.accFg : th.fg);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.8f * d); p.setStrokeCap(Paint.Cap.ROUND);
                float cx = w / 2f, cy = h / 2f;
                if (kind == -1) {          // phone
                    cv.drawRoundRect(new RectF(cx - 5 * d, cy - 8.5f * d, cx + 5 * d, cy + 8.5f * d), 2.2f * d, 2.2f * d, p);
                    cv.drawLine(cx - 1.5f * d, cy + 6 * d, cx + 1.5f * d, cy + 6 * d, p);
                } else if (kind == Nv149CastPure.KIND_TV) {
                    cv.drawRoundRect(new RectF(cx - 9 * d, cy - 6.5f * d, cx + 9 * d, cy + 5 * d), 2 * d, 2 * d, p);
                    cv.drawLine(cx - 4 * d, cy + 8.5f * d, cx + 4 * d, cy + 8.5f * d, p);
                } else {                    // speaker / group
                    cv.drawRoundRect(new RectF(cx - 6.5f * d, cy - 8.5f * d, cx + 6.5f * d, cy + 8.5f * d), 4 * d, 4 * d, p);
                    cv.drawCircle(cx, cy + 2.5f * d, 3.2f * d, p);
                    p.setStyle(Paint.Style.FILL);
                    cv.drawCircle(cx, cy - 4.5f * d, 1.1f * d, p);
                    if (kind == Nv149CastPure.KIND_GROUP) { p.setStyle(Paint.Style.STROKE); cv.drawLine(cx + 9 * d, cy - 6 * d, cx + 9 * d, cy + 6 * d, p); }
                }
                p.setStyle(Paint.Style.FILL);
            }
        };
        r.addView(ic, new LinearLayout.LayoutParams(Nv120.dp(c, 40), Nv120.dp(c, 40)));
        LinearLayout tx = new LinearLayout(c);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView n = Nv120.tv(c, name, 16f, sel ? th.accFg : th.fg, sel);
        n.setSingleLine(true); n.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(n);
        if (sub != null) { TextView s = Nv120.tv(c, sub, 13f, th.fg2, false); s.setSingleLine(true); s.setEllipsize(TextUtils.TruncateAt.END); tx.addView(s); }
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = Nv120.dp(c, 14);
        r.addView(tx, tl);
        if (sel) {
            View tick = new View(c) {
                final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                @Override protected void onDraw(Canvas cv) {
                    p.setColor(th.accFg); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f * d); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
                    Path q = new Path(); float w = getWidth(), h = getHeight();
                    q.moveTo(w * 0.2f, h * 0.52f); q.lineTo(w * 0.42f, h * 0.72f); q.lineTo(w * 0.8f, h * 0.3f);
                    cv.drawPath(q, p);
                }
            };
            r.addView(tick, new LinearLayout.LayoutParams(Nv120.dp(c, 22), Nv120.dp(c, 22)));
        }
        if (l != null) {
            r.setOnClickListener(l);
            android.util.TypedValue tv = new android.util.TypedValue();
            if (c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true)) r.setBackgroundResource(tv.resourceId);
        }
        return r;
    }
}
