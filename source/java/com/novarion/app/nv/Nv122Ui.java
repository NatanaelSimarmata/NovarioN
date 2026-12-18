package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;

/** NovarioN 1.22: small themed UI kit shared by the two project editors. */
final class Nv122Ui {
    static final String TAG = "Nv122Ui";
    final Activity a; final Nv120.Th th;
    Nv122Ui(Activity a, Nv120.Th th) { this.a = a; this.th = th; }

    int dp(float v) { return Nv120.dp(a, v); }
    static String t(String k) { return Nv105T.t(k); }

    static {
        Nv105T.p("pj122_front", "Front", "Depan", "Avant", "Előre", "前へ", "上移");
        Nv105T.p("pj122_back", "Back", "Belakang", "Arrière", "Hátra", "後ろへ", "下移");
        Nv105T.p("pj122_hint_drag", "Tap an item on the preview to select it · drag to move · two fingers to resize and rotate",
                "Ketuk item di pratinjau untuk memilih · geser untuk memindah · dua jari untuk ubah ukuran & putar",
                "Touchez un élément pour le choisir · glissez pour déplacer · deux doigts pour redimensionner et pivoter",
                "Koppints egy elemre a kijelöléshez · húzd a mozgatáshoz · két ujjal méretezés és forgatás",
                "プレビューの項目をタップして選択・ドラッグで移動・2 本指で拡大縮小と回転",
                "點選預覽中的項目以選取 · 拖曳移動 · 兩指縮放與旋轉");
    }

    /** Full-screen window that respects the status / navigation bars. */
    void fullWindow(Dialog d) {
        Window w = d.getWindow();
        if (w == null) return;
        w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        w.setBackgroundDrawable(new ColorDrawable(th.bg));
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        try { w.setStatusBarColor(th.bg); w.setNavigationBarColor(th.bg); } catch (Throwable ignored) {}
        try {
            View dv = w.getDecorView();
            int f = dv.getSystemUiVisibility();
            if (!th.dark) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR; else f &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            dv.setSystemUiVisibility(f);
        } catch (Throwable ignored) {}
        immersive(d);
    }

    /**
     * 1.22b task 10: hide the navigation bar while a Buat Proyek screen is open (immersive sticky: a swipe from the edge shows
     * it for a moment), so Pratinjau / Ekspor video are never covered. The bars come back when the screen closes.
     */
    static void immersive(final Dialog d) {
        final Window w = d.getWindow();
        if (w == null) return;
        try {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.view.WindowInsetsController ic = w.getInsetsController();
                if (ic != null) {
                    ic.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    ic.hide(android.view.WindowInsets.Type.navigationBars());
                }
            } else {
                View dv = w.getDecorView();
                dv.setSystemUiVisibility(dv.getSystemUiVisibility() | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }
        } catch (Throwable ignored) {}
        // restore when this screen goes away (the activity window keeps its own bars; this is a safety net)
        try {
            w.getDecorView().addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                public void onViewAttachedToWindow(View v) {}
                public void onViewDetachedFromWindow(View v) {
                    try {
                        Activity act = d.getOwnerActivity();
                        if (act == null) act = NvCtx.activity();
                        if (act != null && act.getWindow() != null) {
                            if (android.os.Build.VERSION.SDK_INT >= 30) {
                                android.view.WindowInsetsController c = act.getWindow().getInsetsController();
                                if (c != null) c.show(android.view.WindowInsets.Type.navigationBars());
                            }
                        }
                    } catch (Throwable ignored) {}
                }
            });
        } catch (Throwable ignored) {}
    }

    View header(String title, final Runnable close) {
        LinearLayout hd = new LinearLayout(a);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.setPadding(dp(16), dp(10), dp(8), dp(6));
        hd.addView(Nv120.one(a, title, 20, th.fg, true), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView x = Nv120.tv(a, "\u2715", 20, th.fg, false);
        x.setPadding(dp(14), dp(6), dp(14), dp(6));
        x.setContentDescription(t("lv121_close"));
        x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { close.run(); } });
        hd.addView(x);
        return hd;
    }

    TextView head(String s) { TextView v = Nv120.tv(a, s, 15, th.fg, true); v.setPadding(0, dp(16), 0, dp(4)); return v; }
    TextView note(String s) { TextView v = Nv120.tv(a, s, 12, th.fg2, false); v.setPadding(0, dp(2), 0, dp(4)); return v; }

    LinearLayout row(LinearLayout col) {
        HorizontalScrollView h = new HorizontalScrollView(a);
        h.setHorizontalScrollBarEnabled(false);
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(4), 0, dp(4));
        h.addView(r);
        col.addView(h, new LinearLayout.LayoutParams(-1, -2));
        return r;
    }

    TextView chip(LinearLayout r, String s, boolean sel, View.OnClickListener l) {
        TextView c = Nv120.one(a, s, 14, sel ? th.onAcc : Nv120.on(th.card2), sel);
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(14), dp(8), dp(14), dp(8));
        c.setBackground(Nv120.box(sel ? th.acc : th.card2, dp(18), sel ? 0 : th.line, 1));
        c.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.rightMargin = dp(8);
        r.addView(c, lp);
        return c;
    }

    TextView pill(String s, boolean sel) {
        TextView c = Nv120.one(a, s, 13, sel ? th.onAcc : Nv120.on(th.card2), true);
        c.setGravity(Gravity.CENTER);
        c.setMinWidth(dp(64));
        c.setPadding(dp(12), dp(6), dp(12), dp(6));
        c.setBackground(Nv120.box(sel ? th.acc : th.card2, dp(16), sel ? 0 : th.line, 1));
        return c;
    }

    TextView button(String s, boolean filled) {
        TextView b = Nv120.tv(a, s, 15, filled ? th.onAcc : Nv120.on(th.card2), true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(14), 0, dp(14), 0);
        b.setBackground(Nv120.box(filled ? th.acc : th.card2, dp(24), filled ? 0 : th.line, 1));
        return b;
    }

    SeekBar seek(int v, final Nv120List.Cb<Integer> cb) {
        SeekBar s = new SeekBar(a);
        s.setMax(100);
        s.setProgress(v);
        try {
            s.setProgressTintList(android.content.res.ColorStateList.valueOf(th.accFg));
            s.setThumbTintList(android.content.res.ColorStateList.valueOf(th.accFg));
        } catch (Throwable ignored) {}
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int p, boolean user) { if (user) cb.on(p); }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        });
        return s;
    }

    View swatch(int col, boolean sel, View.OnClickListener l) {
        View sw = new View(a);
        GradientDrawable g = new Nv225Gd();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(col);
        g.setStroke(sel ? dp(3) : dp(1), sel ? th.accFg : th.line);
        sw.setBackground(g);
        sw.setOnClickListener(l);
        return sw;
    }

    void swatches(LinearLayout r, int[] cols, int cur, final Nv120List.Cb<Integer> cb) {
        for (final int col : cols) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34)); lp.rightMargin = dp(10);
            r.addView(swatch(col, col == cur, new View.OnClickListener() { public void onClick(View v) { cb.on(col); } }), lp);
        }
    }

    /** Simple custom colour: hue + brightness sliders. */
    void customColor(LinearLayout col, int cur, final Nv120List.Cb<Integer> cb) {
        final float[] hsv = new float[3];
        android.graphics.Color.colorToHSV(cur, hsv);
        final View prev = new View(a);
        prev.setBackground(Nv120.box(cur, dp(10), th.line, 1));
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(prev, new LinearLayout.LayoutParams(dp(34), dp(34)));
        LinearLayout sl = new LinearLayout(a);
        sl.setOrientation(LinearLayout.VERTICAL);
        final Runnable upd = new Runnable() { public void run() {
            int c = android.graphics.Color.HSVToColor(hsv);
            prev.setBackground(Nv120.box(c, dp(10), th.line, 1));
            cb.on(c);
        }};
        sl.addView(seek(Math.round(hsv[0] / 3.6f), new Nv120List.Cb<Integer>() { public void on(Integer v) { hsv[0] = v * 3.6f; hsv[1] = Math.max(hsv[1], 0.55f); upd.run(); } }),
                new LinearLayout.LayoutParams(-1, dp(32)));
        sl.addView(seek(Math.round(hsv[2] * 100), new Nv120List.Cb<Integer>() { public void on(Integer v) { hsv[2] = Math.max(0.25f, v / 100f); upd.run(); } }),
                new LinearLayout.LayoutParams(-1, dp(32)));
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(0, -2, 1f); ll.leftMargin = dp(8);
        r.addView(sl, ll);
        col.addView(r);
    }

    int previewH() { return Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.40f); }

    // =================================================================== bitmaps
    static Bitmap loadCover(String url) {
        if (url == null || url.length() == 0) return null;
        try {
            String u = url.replaceAll("=w\\d+-h\\d+", "=w720-h720").replaceAll("/(default|mqdefault|hqdefault)\\.jpg", "/hqdefault.jpg");
            Bitmap b;
            if (u.startsWith("file://")) b = BitmapFactory.decodeFile(Uri.parse(u).getPath());
            else if (u.startsWith("/")) b = BitmapFactory.decodeFile(u);
            else {
                InputStream in = new URL(u).openStream();
                try { b = BitmapFactory.decodeStream(in); } finally { in.close(); }
                if (b == null && !u.equals(url)) { in = new URL(url).openStream(); try { b = BitmapFactory.decodeStream(in); } finally { in.close(); } }
            }
            return b;
        } catch (Throwable t) { Log.w(TAG, "cover", t); return null; }
    }

    static Bitmap loadPhoto(Context c, Uri u, int max) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
            InputStream in = c.getContentResolver().openInputStream(u);
            try { BitmapFactory.decodeStream(in, null, o); } finally { in.close(); }
            int s = 1;
            while (o.outWidth / (s * 2) >= max && o.outHeight / (s * 2) >= max) s *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options(); o2.inSampleSize = s;
            in = c.getContentResolver().openInputStream(u);
            Bitmap b;
            try { b = BitmapFactory.decodeStream(in, null, o2); } finally { in.close(); }
            if (b == null) return null;
            try {
                InputStream e = c.getContentResolver().openInputStream(u);
                try {
                    android.media.ExifInterface ex = new android.media.ExifInterface(e);
                    int or = ex.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1);
                    int deg = or == 6 ? 90 : or == 3 ? 180 : or == 8 ? 270 : 0;
                    if (deg != 0) { Matrix m = new Matrix(); m.postRotate(deg); b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true); }
                } finally { e.close(); }
            } catch (Throwable ignored) {}
            return b;
        } catch (Throwable t) { Log.w(TAG, "photo", t); return null; }
    }

    /** Video size (rotation applied) and a first frame for the layer thumbnail. */
    static int[] videoSize(Context c, Uri u) {
        android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
        try {
            r.setDataSource(c, u);
            int w = Integer.parseInt(r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH));
            int h = Integer.parseInt(r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));
            String ro = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
            int rot = ro == null ? 0 : Integer.parseInt(ro);
            return rot == 90 || rot == 270 ? new int[]{h, w} : new int[]{w, h};
        } catch (Throwable t) { Log.w(TAG, "vsize", t); return null; }
        finally { try { r.release(); } catch (Throwable ignored) {} }
    }

    // =================================================================== waveform segment picker for one clip
    /** 1.22b: per-clip limit of the segment length (ms) — min 5 s, max 30 s and what the project total still allows. */
    interface Lim { long min(Nv122.Clip c); long max(Nv122.Clip c); }

    /**
     * Waveform with a free segment (1.22b task 6): drag the left / right handle to set start and end (min 5 s, max 30 s),
     * drag inside to move the whole segment, tap outside to centre it there.
     */
    final class Wave extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Nv122.Clip c; final Runnable changed; final Lim lim; float lastX;
        long playPos = -1;
        int mode;   // 0 none, 1 move, 2 left handle, 3 right handle
        Wave(Nv122.Clip c, Lim lim, Runnable changed) { super(a); this.c = c; this.lim = lim; this.changed = changed; }

        @Override protected void onDraw(Canvas cv) {
            int W = getWidth(), H = getHeight();
            p.setColor(th.card2);
            cv.drawRoundRect(new RectF(0, 0, W, H), dp(12), dp(12), p);
            float[] w = c.wave;
            int dur = c.durMs();
            if (w == null || dur <= 0) {
                p.setColor(Nv120.on2(th.card2)); p.setTextSize(dp(12)); p.setTextAlign(Paint.Align.CENTER);
                String s = c.failed ? t("pj122_song_fail") : c.dlPct >= 0 ? Nv105T.f("lv121_audio_dl", c.dlPct) : t("lv121_audio_wait");
                cv.drawText(s, W / 2f, H / 2f + dp(4), p);
                p.setTextAlign(Paint.Align.LEFT);
                return;
            }
            float x0 = W * c.start / (float) dur, x1 = W * (c.start + c.len) / (float) dur;
            p.setColor(Nv120.alpha(th.acc, 70));
            cv.drawRect(new RectF(x0, 0, x1, H), p);
            int bars = Math.max(20, W / dp(4));
            float bw = W / (float) bars;
            for (int i = 0; i < bars; i++) {
                int k0 = (int) ((long) i * w.length / bars), k1 = Math.max(k0 + 1, (int) ((long) (i + 1) * w.length / bars));
                float v = 0; for (int k = k0; k < k1 && k < w.length; k++) v = Math.max(v, w[k]);
                float x = i * bw + bw / 2, bh = Math.max(dp(2), v * (H - dp(18)));
                boolean in = x >= x0 && x <= x1;
                p.setColor(in ? th.accFg : Nv120.alpha(Nv120.on2(th.card2), 150));
                cv.drawRoundRect(new RectF(x - bw * 0.3f, (H - bh) / 2, x + bw * 0.3f, (H + bh) / 2), dp(1), dp(1), p);
            }
            // frame + two handles
            p.setColor(th.accFg); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(2));
            cv.drawRect(new RectF(x0, dp(1), x1, H - dp(1)), p);
            p.setStyle(Paint.Style.FILL);
            float hw = dp(10);
            int gr = Nv120.on(th.accFg);
            for (int s = 0; s < 2; s++) {
                float hx = s == 0 ? x0 : x1;
                RectF r = s == 0 ? new RectF(hx - hw, 0, hx, H) : new RectF(hx, 0, hx + hw, H);
                if (r.left < 0) r.offset(-r.left, 0);
                if (r.right > W) r.offset(W - r.right, 0);
                p.setColor(th.accFg);
                cv.drawRoundRect(r, dp(4), dp(4), p);
                p.setColor(gr);
                float cx = r.centerX();
                cv.drawRoundRect(new RectF(cx - dp(1), H / 2f - dp(8), cx + dp(1), H / 2f + dp(8)), dp(1), dp(1), p);
            }
            if (playPos >= 0) { float px = W * playPos / (float) dur; p.setColor(Nv120.on(th.card2)); cv.drawRect(px - dp(1), 0, px + dp(1), H, p); }
        }

        long minL() { int d = c.durMs(); long m = lim.min(c); return d > 0 ? Math.min(m, d) : m; }
        long maxL() { int d = c.durMs(); long m = Math.max(minL(), lim.max(c)); return d > 0 ? Math.min(m, d) : m; }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int dur = c.durMs();
            if (c.wave == null || dur <= 0) return false;
            int W = getWidth();
            float x = e.getX();
            long ms = (long) (Math.max(0, Math.min(W, x)) / W * dur);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    getParent().requestDisallowInterceptTouchEvent(true);
                    lastX = x;
                    float x0 = W * c.start / (float) dur, x1 = W * (c.start + c.len) / (float) dur;
                    float tol = dp(22);
                    float d0 = Math.abs(x - x0), d1 = Math.abs(x - x1);
                    if (d0 <= tol && d0 <= d1) mode = 2;
                    else if (d1 <= tol) mode = 3;
                    else if (x >= x0 && x <= x1) mode = 1;
                    else { mode = 1; c.start = ms - c.len / 2; c.userStart = true; c.clamp(); invalidate(); changed.run(); }
                    return true;
                }
                case MotionEvent.ACTION_MOVE: {
                    if (mode == 1) {
                        c.start += (long) ((x - lastX) / W * dur);
                        c.clamp();
                    } else if (mode == 2) {          // left handle: end stays
                        long end = c.start + c.len;
                        long ns = Math.max(0, Math.min(ms, end - minL()));
                        if (end - ns > maxL()) ns = end - maxL();
                        c.start = ns; c.len = end - ns;
                    } else if (mode == 3) {          // right handle: start stays
                        long ne = Math.min(dur, Math.max(ms, c.start + minL()));
                        if (ne - c.start > maxL()) ne = c.start + maxL();
                        c.len = ne - c.start;
                    }
                    lastX = x; c.userStart = true;
                    invalidate(); changed.run();
                    return true;
                }
                case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
                    mode = 0;
                    return true;
            }
            return false;
        }
    }

    // =================================================================== export dialog (progress + Batal) and result (Bagikan)
    interface Job { Uri run(AtomicBoolean cancel, Nv121Export.Prog prog) throws Exception; }

    void export(final Job job, final Runnable after) {
        final AtomicBoolean cancel = new AtomicBoolean();
        final Dialog pd = new Dialog(a);
        pd.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(20), dp(22), dp(14));
        box.setBackground(Nv120.box(th.card, dp(20), 0, 0));
        final TextView msg = Nv120.tv(a, Nv105T.f("lv121_exporting", 0), 16, Nv120.on(th.card), true);
        box.addView(msg);
        final android.widget.ProgressBar bar = new android.widget.ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        try { bar.setProgressTintList(android.content.res.ColorStateList.valueOf(th.accFg)); } catch (Throwable ignored) {}
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, dp(18)); bl.topMargin = dp(14);
        box.addView(bar, bl);
        TextView cn = button(t("lv121_cancel"), false);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, dp(44)); cl.topMargin = dp(16);
        box.addView(cn, cl);
        cn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { cancel.set(true); try { pd.dismiss(); } catch (Throwable ignored) {} } });
        pd.setContentView(box);
        pd.setCancelable(false);
        if (pd.getWindow() != null) pd.getWindow().setBackgroundDrawable(new ColorDrawable(0));
        pd.show();
        try { a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); } catch (Throwable ignored) {}
        new Thread(new Runnable() { public void run() {
            Uri u = null; Throwable err = null;
            try {
                u = job.run(cancel, new Nv121Export.Prog() { public void on(final int p) {
                    NvUtil.MAIN.post(new Runnable() { public void run() { bar.setProgress(p); msg.setText(Nv105T.f("lv121_exporting", p)); } });
                }});
            } catch (Throwable e) { err = e; Log.w(TAG, "export", e); }
            final Uri fu = u; final Throwable fe = err;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                try { a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); } catch (Throwable ignored) {}
                try { pd.dismiss(); } catch (Throwable ignored) {}
                if (after != null) after.run();
                if (cancel.get()) return;
                if (fe != null || fu == null) { NvUtil.toast(t(fe instanceof OutOfMemoryError ? "pj300_oom" : "lv121_fail")); return; }   // 300: OOM jujur
                done(fu);
            }});
        }}, "nv122-export").start();
    }

    // 1.22 vc31 task 9: Poster saves pictures / GIFs too; shareNow = open the share sheet right away (header share button)
    String doneMime = "video/mp4";
    boolean shareNow;

    void done(final Uri u) {
        if (a.isFinishing()) return;
        if (shareNow && "content".equals(u.getScheme())) {
            shareNow = false;
            try {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType(doneMime);
                i.putExtra(Intent.EXTRA_STREAM, u);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                a.startActivity(Intent.createChooser(i, t("lv121_share")));
            } catch (Throwable t) { Log.w(TAG, "share", t); }
            return;
        }
        shareNow = false;
        final Dialog rd = new Dialog(a);
        rd.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(20), dp(22), dp(14));
        box.setBackground(Nv120.box(th.card, dp(20), 0, 0));
        box.addView(Nv120.tv(a, t("lv121_saved"), 16, Nv120.on(th.card), true));
        LinearLayout r = new LinearLayout(a);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = dp(16);
        box.addView(r, rl);
        TextView cl = button(t("lv121_close"), false);
        r.addView(cl, new LinearLayout.LayoutParams(0, dp(44), 1f));
        cl.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { rd.dismiss(); } });
        if ("content".equals(u.getScheme())) {
            TextView sh = button(t("lv121_share"), true);
            LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, dp(44), 1f); l2.leftMargin = dp(10);
            r.addView(sh, l2);
            sh.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                try {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType(doneMime);
                    i.putExtra(Intent.EXTRA_STREAM, u);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    a.startActivity(Intent.createChooser(i, t("lv121_share")));
                } catch (Throwable t) { Log.w(TAG, "share", t); }
                rd.dismiss();
            }});
        }
        rd.setContentView(box);
        if (rd.getWindow() != null) rd.getWindow().setBackgroundDrawable(new ColorDrawable(0));
        rd.show();
    }

    static String mmss(long ms) { return Nv121Lrc.mmss(ms); }
}
