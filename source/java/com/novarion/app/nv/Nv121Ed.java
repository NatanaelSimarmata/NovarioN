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
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** NovarioN 1.21 task 1: lyric photo / video editor (opened from Buat poster › Ekspor › Video lirik). */
final class Nv121Ed {
    static final String TAG = "Nv121Ed";

    static final class Song {
        final String id, title, artist, cover; final int dur;
        Song(String id, String title, String artist, String cover, int dur) { this.id = id; this.title = title; this.artist = artist; this.cover = cover; this.dur = dur; }
    }

    final Activity a;
    final List<Song> songs;
    final Nv120.Th th;
    final Nv121Render.Style st = new Nv121Render.Style();
    final Nv121Render rend = new Nv121Render();
    Dialog d;
    int cur = 0;
    volatile Nv121Lrc.Lyrics L;
    volatile Bitmap cover, photo;
    volatile File audio;
    volatile float[] wave;
    Uri video;
    int bgMode = 0;              // 0 cover, 1 photo, 2 video
    long segStart = 0, segLen = 30000;
    AtomicBoolean loadCancel = new AtomicBoolean();
    volatile boolean ready;
    MediaPlayer mp, vmp;
    boolean playing;

    // views
    FrameLayout frame; TextureView tv; Prev pv; Wave wv; TextView status, lyrStatus, segLabel, playBtn, expBtn; EditText custom;
    LinearLayout songRow, bgRow, lenRow, fontRow, colRow, animRow, stickRow, ratioRow;

    Nv121Ed(Activity a, List<Song> songs) {
        this.a = a; this.songs = songs; this.th = Nv120.th(a);
    }

    int dp(float v) { return Nv120.dp(a, v); }
    static String t(String k) { return Nv105T.t(k); }

    // ================================================================== UI
    void show() {
        d = new Dialog(a, th.dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(th.bg);
        root.setPadding(0, 0, 0, 0);

        // header
        LinearLayout hd = new LinearLayout(a);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.setPadding(dp(16), dp(10), dp(8), dp(6));
        TextView ti = Nv120.one(a, t("lv121_title"), 20, th.fg, true);
        hd.addView(ti, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = Nv120.tv(a, "✕", 20, th.fg, false);
        close.setPadding(dp(14), dp(6), dp(14), dp(6));
        close.setContentDescription(t("lv121_close"));
        close.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        hd.addView(close);
        root.addView(hd);

        // preview
        FrameLayout pvWrap = new FrameLayout(a);
        frame = new FrameLayout(a);
        frame.setBackgroundColor(0xFF000000);
        tv = new TextureView(a);
        tv.setVisibility(View.GONE);
        frame.addView(tv, new FrameLayout.LayoutParams(-1, -1));
        pv = new Prev(a);
        frame.addView(pv, new FrameLayout.LayoutParams(-1, -1));
        pvWrap.addView(frame, new FrameLayout.LayoutParams(10, 10, Gravity.CENTER));
        root.addView(pvWrap, new LinearLayout.LayoutParams(-1, previewH()));
        status = Nv120.tv(a, "", 13, th.fg2, false);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(16), dp(6), dp(16), dp(2));
        root.addView(status);

        // controls
        ScrollView sv = new ScrollView(a);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(4), dp(16), dp(12));
        sv.addView(col);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        if (songs.size() > 1) { col.addView(head(t("lv121_song"))); songRow = row(col); }
        lyrStatus = Nv120.tv(a, "", 13, th.fg2, false);
        lyrStatus.setPadding(0, dp(6), 0, dp(2));
        col.addView(lyrStatus);
        custom = new EditText(a);
        custom.setHint(t("lv121_text_hint"));
        custom.setTextColor(Nv120.on(th.card)); custom.setHintTextColor(Nv120.on2(th.card));
        custom.setBackground(Nv120.box(th.card, dp(12), th.line, 1));
        custom.setPadding(dp(12), dp(10), dp(12), dp(10));
        custom.setSingleLine(false); custom.setMaxLines(3);
        custom.setVisibility(View.GONE);
        custom.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
            public void onTextChanged(CharSequence s, int x, int y, int z) {}
            public void afterTextChanged(Editable e) { st.custom = e.toString(); pv.invalidate(); }
        });
        col.addView(custom, new LinearLayout.LayoutParams(-1, -2));

        col.addView(head(t("lv121_bg"))); bgRow = row(col);
        col.addView(head(t("lv121_part")));
        TextView ps = Nv120.tv(a, t("lv121_part_s"), 12, th.fg2, false);
        col.addView(ps);
        wv = new Wave(a);
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(-1, dp(64)); wl.topMargin = dp(6);
        col.addView(wv, wl);
        segLabel = Nv120.tv(a, "", 13, th.fg, true);
        segLabel.setPadding(0, dp(4), 0, 0);
        col.addView(segLabel);
        lenRow = row(col);
        col.addView(head(t("lv121_style")));
        col.addView(sub(t("lv121_font"))); fontRow = row(col);
        col.addView(sub(t("lv121_color"))); colRow = row(col);
        col.addView(sub(t("lv121_anim"))); animRow = row(col);
        col.addView(head(t("lv121_sticker")));
        TextView sk = Nv120.tv(a, t("lv121_sticker_s"), 12, th.fg2, false);
        col.addView(sk);
        stickRow = row(col);
        col.addView(head(t("lv121_ratio"))); ratioRow = row(col);

        // bottom bar
        LinearLayout bar = new LinearLayout(a);
        bar.setPadding(dp(16), dp(8), dp(16), dp(14));
        bar.setBackgroundColor(th.bg);
        playBtn = button(t("lv121_play"), false);
        expBtn = button(t("lv121_export"), true);
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, dp(48), 1f); b1.rightMargin = dp(10);
        bar.addView(playBtn, b1);
        bar.addView(expBtn, new LinearLayout.LayoutParams(0, dp(48), 1.3f));
        root.addView(bar);
        playBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (playing) stopPreview(); else startPreview(); } });
        expBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { export(); } });

        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(th.bg));
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            try { w.setStatusBarColor(th.bg); w.setNavigationBarColor(th.bg); } catch (Throwable ignored) {}
        }
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface x) { cleanup(); } });
        tv.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int h) { startVideoPreview(); }
            public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) { fitVideo(); }
            public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { releaseVideo(); return true; }
            public void onSurfaceTextureUpdated(SurfaceTexture s) {}
        });
        buildRows();
        layoutFrame();
        d.show();
        selectSong(0);
    }

    int previewH() { return Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.42f); }

    void layoutFrame() {
        int h = previewH() - dp(8);
        int maxW = a.getResources().getDisplayMetrics().widthPixels - dp(32);
        int w = st.square ? h : Math.round(h * 9f / 16f);
        if (w > maxW) { w = maxW; h = st.square ? w : Math.round(w * 16f / 9f); }
        frame.setLayoutParams(new FrameLayout.LayoutParams(w, h, Gravity.CENTER));
        fitVideo();
        pv.invalidate();
    }

    TextView head(String s) {
        TextView v = Nv120.tv(a, s, 15, th.fg, true);
        v.setPadding(0, dp(16), 0, dp(4));
        return v;
    }
    TextView sub(String s) {
        TextView v = Nv120.tv(a, s, 12, th.fg2, false);
        v.setPadding(0, dp(8), 0, dp(2));
        return v;
    }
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
    TextView button(String s, boolean filled) {
        TextView b = Nv120.tv(a, s, 15, filled ? th.onAcc : Nv120.on(th.card2), true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Nv120.box(filled ? th.acc : th.card2, dp(24), filled ? 0 : th.line, 1));
        return b;
    }
    TextView chip(LinearLayout r, String s, boolean sel, View.OnClickListener l) {
        int bg = sel ? th.acc : th.card2;
        TextView c = Nv120.one(a, s, 14, sel ? th.onAcc : Nv120.on(th.card2), sel);
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(14), dp(8), dp(14), dp(8));
        c.setBackground(Nv120.box(bg, dp(18), sel ? 0 : th.line, 1));
        c.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.rightMargin = dp(8);
        r.addView(c, lp);
        return c;
    }

    int[] colors() {
        int[] base = Nv121Render.COLORS;
        int[] out = new int[base.length + 1];
        out[0] = th.acc | 0xFF000000;      // theme colour first
        System.arraycopy(base, 0, out, 1, base.length);
        return out;
    }

    void buildRows() {
        if (songRow != null) {
            songRow.removeAllViews();
            for (int i = 0; i < songs.size(); i++) {
                final int k = i;
                Song s = songs.get(i);
                chip(songRow, s.title == null ? s.id : s.title, i == cur, new View.OnClickListener() { public void onClick(View v) { if (k != cur) selectSong(k); } });
            }
        }
        bgRow.removeAllViews();
        String[] bl = {t("lv121_bg_cover"), t("lv121_bg_photo"), t("lv121_bg_video")};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            chip(bgRow, bl[i], bgMode == i, new View.OnClickListener() { public void onClick(View v) { pickBg(k); } });
        }
        lenRow.removeAllViews();
        int durMs = songDurMs();
        for (final int s : new int[]{15, 30, 45, 60}) {
            if (durMs > 0 && s * 1000 > durMs && s != 15) continue;
            chip(lenRow, s + " s", segLen == s * 1000L, new View.OnClickListener() { public void onClick(View v) { setLen(s * 1000L); } });
        }
        fontRow.removeAllViews();
        for (int i = 0; i < Nv121Render.FONTS.length; i++) {
            final int k = i;
            TextView c = chip(fontRow, "Aa", st.font == i, new View.OnClickListener() { public void onClick(View v) { st.font = k; buildRows(); pv.invalidate(); } });
            c.setTypeface(Typeface.create(Nv121Render.FONTS[i], Nv121Render.FONT_STYLE[i]));
            c.setTextSize(17);
        }
        colRow.removeAllViews();
        for (final int cc : colors()) {
            View sw = new View(a);
            boolean sel = st.color == cc;
            android.graphics.drawable.GradientDrawable g = Nv120.box(cc, dp(17), sel ? th.fg : th.line, sel ? dp(3) : dp(1));
            sw.setBackground(g);
            sw.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { st.color = cc; buildRows(); pv.invalidate(); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34)); lp.rightMargin = dp(10);
            colRow.addView(sw, lp);
        }
        animRow.removeAllViews();
        String[] an = {t("lv121_a_fade"), t("lv121_a_type"), t("lv121_a_pop"), t("lv121_a_slide"), t("lv121_a_glow"), t("lv121_a_karaoke")};
        for (int i = 0; i < an.length; i++) {
            final int k = i;
            chip(animRow, an[i], st.anim == i, new View.OnClickListener() { public void onClick(View v) { st.anim = k; buildRows(); pv.invalidate(); } });
        }
        stickRow.removeAllViews();
        chip(stickRow, (st.sticker ? "✓ " : "") + t("lv121_sticker"), st.sticker, new View.OnClickListener() { public void onClick(View v) { st.sticker = !st.sticker; buildRows(); pv.invalidate(); } });
        ratioRow.removeAllViews();
        chip(ratioRow, "9:16", !st.square, new View.OnClickListener() { public void onClick(View v) { st.square = false; rend.blurCover = null; buildRows(); layoutFrame(); } });
        chip(ratioRow, "1:1", st.square, new View.OnClickListener() { public void onClick(View v) { st.square = true; rend.blurCover = null; buildRows(); layoutFrame(); } });
        updateSegLabel();
    }

    Song song() { return songs.get(cur); }
    int songDurMs() {
        float[] w = wave;
        int d = song().dur > 0 ? song().dur * 1000 : 0;
        if (d <= 0 && w != null) d = w.length * 100;
        return d;
    }

    void updateSegLabel() {
        if (segLabel == null) return;
        segLabel.setText(Nv105T.f("lv121_len", Nv121Lrc.mmss(segLen), Nv121Lrc.mmss(segStart)));
    }

    void setLen(long ms) {
        segLen = ms;
        clampSeg();
        buildRows(); wv.invalidate(); pv.invalidate();
        if (playing) restartAudio();
    }

    void clampSeg() {
        int d = songDurMs();
        if (d > 0) { if (segLen > d) segLen = d; segStart = Math.max(0, Math.min(segStart, d - segLen)); }
        else segStart = Math.max(0, segStart);
    }

    // ================================================================== loading a song
    void selectSong(int k) {
        stopPreview();
        cur = k;
        loadCancel.set(true);
        final AtomicBoolean cancel = new AtomicBoolean();
        loadCancel = cancel;
        ready = false; L = null; cover = null; audio = null; wave = null; rend.blurCover = null;
        final Song s = song();
        segStart = 0; segLen = Math.min(30000L, s.dur > 0 ? s.dur * 1000L : 30000L);
        buildRows();
        status.setText(t("lv121_audio_wait"));
        lyrStatus.setText(t("lv121_lyr_wait"));
        custom.setVisibility(View.GONE);
        wv.invalidate(); pv.invalidate();
        new Thread(new Runnable() { public void run() {
            final Bitmap cb = loadCover(s.cover);
            post(cancel, new Runnable() { public void run() { cover = cb; rend.blurCover = null; pv.invalidate(); } });
            final Nv121Lrc.Lyrics ly = Nv121Lrc.load(s.id, s.title, s.artist, s.dur);
            post(cancel, new Runnable() { public void run() { L = ly; lyricsReady(); } });
            try {
                final File f = Nv121Audio.fetch(a.getApplicationContext(), s.id, new Nv121Audio.Prog() { public void on(final int p) {
                    post(cancel, new Runnable() { public void run() { status.setText(Nv105T.f("lv121_audio_dl", p)); } });
                }}, cancel);
                final float[] w = Nv121Audio.wave(f, s.dur, cancel);
                post(cancel, new Runnable() { public void run() {
                    audio = f; wave = w; ready = true;
                    status.setText(s.title == null ? "" : s.title + (s.artist != null && s.artist.length() > 0 ? " · " + s.artist : ""));
                    defaultSegment();
                    buildRows(); wv.invalidate(); pv.invalidate();
                }});
            } catch (final Throwable e) {
                if (cancel.get()) return;
                Log.w(TAG, "audio", e);
                post(cancel, new Runnable() { public void run() { status.setText(t("lv121_audio_fail")); } });
            }
        }}, "nv121-load").start();
    }

    void post(final AtomicBoolean cancel, final Runnable r) {
        NvUtil.MAIN.post(new Runnable() { public void run() { if (!cancel.get() && d != null && d.isShowing()) r.run(); } });
    }

    void lyricsReady() {
        Nv121Lrc.Lyrics l = L;
        if (l == null || l.empty()) { lyrStatus.setText(t("lv121_lyr_none")); custom.setVisibility(View.VISIBLE); }
        else {
            lyrStatus.setText(t(l.estimated ? "lv121_lyr_est" : l.word ? "lv121_lyr_word" : "lv121_lyr_sync"));
            custom.setVisibility(View.GONE);
        }
        if (ready) defaultSegment();
        pv.invalidate();
    }

    /** Start the segment just before the first lyric line (or at the chorus-ish 30 % mark). */
    boolean segChosen;
    void defaultSegment() {
        if (segChosen) return;
        Nv121Lrc.Lyrics l = L;
        int d = songDurMs();
        if (l != null && !l.empty() && !l.estimated) {
            // the densest window: the one with most lines
            long best = l.lines.get(0).t; int bestN = -1;
            for (Nv121Lrc.Line ln : l.lines) {
                int n = 0;
                for (Nv121Lrc.Line m : l.lines) if (m.t >= ln.t && m.t < ln.t + segLen) n++;
                if (n > bestN) { bestN = n; best = ln.t; }
            }
            segStart = Math.max(0, best - 800);
        } else segStart = d > 0 ? d * 3L / 10 : 0;
        clampSeg();
        updateSegLabel();
    }

    static Bitmap loadCover(String url) {
        if (url == null || url.length() == 0) return null;
        try {
            String u = url.replaceAll("=w\\d+-h\\d+", "=w720-h720").replaceAll("/(default|mqdefault|hqdefault)\\.jpg", "/hqdefault.jpg");
            Bitmap b;
            if (u.startsWith("file://")) b = BitmapFactory.decodeFile(Uri.parse(u).getPath());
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
            // EXIF rotation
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

    // ================================================================== background
    void pickBg(int k) {
        if (k == 0) { bgMode = 0; photo = null; video = null; releaseVideo(); tv.setVisibility(View.GONE); buildRows(); pv.invalidate(); return; }
        final boolean vid = k == 2;
        Nv121Pick.pick(a, vid ? "video/*" : "image/*", new Nv120List.Cb<Uri>() { public void on(final Uri u) {
            if (!vid) {
                new Thread(new Runnable() { public void run() {
                    final Bitmap b = loadPhoto(a, u, 1920);
                    NvUtil.MAIN.post(new Runnable() { public void run() {
                        if (b == null) { NvUtil.toast(t("lv121_pick_fail")); return; }
                        photo = b; video = null; bgMode = 1; releaseVideo(); tv.setVisibility(View.GONE); buildRows(); pv.invalidate();
                    }});
                }}, "nv121-photo").start();
            } else {
                video = u; photo = null; bgMode = 2;
                releaseVideo();
                if (tv.getVisibility() == View.VISIBLE && tv.isAvailable()) startVideoPreview(); else tv.setVisibility(View.VISIBLE);
                buildRows(); pv.invalidate();
            }
        }});
    }

    void startVideoPreview() {
        if (video == null || !tv.isAvailable()) return;
        releaseVideo();
        try {
            vmp = new MediaPlayer();
            vmp.setDataSource(a, video);
            vmp.setSurface(new Surface(tv.getSurfaceTexture()));
            vmp.setVolume(0f, 0f);
            vmp.setLooping(true);
            vmp.setOnVideoSizeChangedListener(new MediaPlayer.OnVideoSizeChangedListener() { public void onVideoSizeChanged(MediaPlayer m, int w, int h) { fitVideo(); } });
            vmp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() { public void onPrepared(MediaPlayer m) { fitVideo(); m.start(); } });
            vmp.setOnErrorListener(new MediaPlayer.OnErrorListener() { public boolean onError(MediaPlayer m, int x, int y) { NvUtil.toast(t("lv121_pick_fail")); return true; } });
            vmp.prepareAsync();
        } catch (Throwable t) { Log.w(TAG, "video preview", t); NvUtil.toast(t("lv121_pick_fail")); releaseVideo(); }
    }

    /** Centre-crop the preview video into the frame. */
    void fitVideo() {
        try {
            if (vmp == null || tv == null) return;
            float vw = vmp.getVideoWidth(), vh = vmp.getVideoHeight(), w = tv.getWidth(), h = tv.getHeight();
            if (vw <= 0 || vh <= 0 || w <= 0 || h <= 0) return;
            float s = Math.max(w / vw, h / vh);
            Matrix m = new Matrix();
            m.setScale(vw * s / w, vh * s / h, w / 2, h / 2);
            tv.setTransform(m);
        } catch (Throwable ignored) {}
    }

    void releaseVideo() {
        try { if (vmp != null) { vmp.stop(); } } catch (Throwable ignored) {}
        try { if (vmp != null) vmp.release(); } catch (Throwable ignored) {}
        vmp = null;
    }

    // ================================================================== preview
    void startPreview() {
        if (!ready || audio == null) { NvUtil.toast(t("lv121_busy")); return; }
        try {
            com.metrolist.music.playback.PlayerConnection p = Nv120.pc();
            if (p != null && p.getPlayerOrNull() != null) p.getPlayerOrNull().pause();
        } catch (Throwable ignored) {}
        try {
            if (mp == null) {
                mp = new MediaPlayer();
                mp.setDataSource(audio.getPath());
                mp.prepare();
            }
            restartAudio();
            playing = true;
            playBtn.setText(t("lv121_stop"));
            pv.postInvalidateOnAnimation();
        } catch (Throwable t) { Log.w(TAG, "preview", t); releaseAudio(); NvUtil.toast(t("lv121_audio_fail")); }
    }

    void restartAudio() {
        if (mp == null) return;
        try {
            mp.seekTo((int) segStart);
            mp.start();
            if (vmp != null) { vmp.seekTo(0); vmp.start(); }
        } catch (Throwable ignored) {}
    }

    void stopPreview() {
        playing = false;
        try { if (mp != null && mp.isPlaying()) mp.pause(); } catch (Throwable ignored) {}
        if (playBtn != null) playBtn.setText(t("lv121_play"));
        if (pv != null) pv.invalidate();
    }

    void releaseAudio() {
        try { if (mp != null) mp.release(); } catch (Throwable ignored) {}
        mp = null; playing = false;
    }

    /** Song time shown in the preview. */
    long nowMs() {
        if (playing && mp != null) {
            try {
                long p = mp.getCurrentPosition();
                if (p >= segStart + segLen || p < segStart - 500) { restartAudio(); p = segStart; }
                return p;
            } catch (Throwable ignored) {}
        }
        // still: show the first lyric line of the segment, fully faded in
        Nv121Lrc.Lyrics l = L;
        if (l != null && !l.empty()) for (Nv121Lrc.Line ln : l.lines) if (ln.t >= segStart && ln.t < segStart + segLen) return Math.min(ln.end - 300, ln.t + 900);
        return segStart + 900;
    }

    final class Prev extends View {
        float lx, ly, d0, s0; boolean drag;
        Prev(Context c) { super(c); }

        @Override protected void onDraw(Canvas c) {
            int W = getWidth(), H = getHeight();
            if (W <= 0 || H <= 0) return;
            Song s = song();
            try {
                rend.draw(c, W, H, L, nowMs(), segStart, bgMode == 1 ? photo : null, bgMode != 2, cover, s.title, s.artist, st);
            } catch (Throwable t) { Log.w(TAG, "draw", t); }
            if (playing) postInvalidateOnAnimation();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int W = getWidth(), H = getHeight();
            if (!st.sticker || W <= 0) return false;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    RectF r = Nv121Render.stickerRect(W, H, st);
                    r.inset(-dp(12), -dp(12));
                    drag = r.contains(e.getX(), e.getY());
                    lx = e.getX(); ly = e.getY();
                    if (drag) getParent().requestDisallowInterceptTouchEvent(true);
                    return drag;
                }
                case MotionEvent.ACTION_POINTER_DOWN:
                    if (e.getPointerCount() >= 2) { d0 = dist(e); s0 = st.ss; }
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (!drag) return false;
                    if (e.getPointerCount() >= 2 && d0 > 0) {
                        st.ss = Math.max(0.5f, Math.min(1.8f, s0 * dist(e) / d0));
                    } else {
                        st.sx = Math.max(0.08f, Math.min(0.92f, st.sx + (e.getX() - lx) / W));
                        st.sy = Math.max(0.05f, Math.min(0.95f, st.sy + (e.getY() - ly) / H));
                    }
                    lx = e.getX(); ly = e.getY();
                    invalidate();
                    return true;
                case MotionEvent.ACTION_POINTER_UP:
                    d0 = 0;
                    int up = e.getActionIndex() == 0 ? 1 : 0;
                    lx = e.getX(up); ly = e.getY(up);
                    return true;
                case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
                    drag = false; d0 = 0; return true;
            }
            return false;
        }
        float dist(MotionEvent e) { float x = e.getX(0) - e.getX(1), y = e.getY(0) - e.getY(1); return (float) Math.sqrt(x * x + y * y); }
    }

    final class Wave extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float lastX;
        Wave(Context c) { super(c); }

        @Override protected void onDraw(Canvas c) {
            int W = getWidth(), H = getHeight();
            c.drawRoundRect(new RectF(0, 0, W, H), dp(12), dp(12), fill(th.card));
            float[] w = wave;
            int dur = songDurMs();
            if (w == null || dur <= 0) {
                p.setColor(Nv120.on2(th.card)); p.setTextSize(dp(12)); p.setTextAlign(Paint.Align.CENTER);
                c.drawText(t("lv121_audio_wait"), W / 2f, H / 2f + dp(4), p);
                return;
            }
            float x0 = W * segStart / (float) dur, x1 = W * (segStart + segLen) / (float) dur;
            p.setColor(Nv120.alpha(th.acc, 70));
            c.drawRoundRect(new RectF(x0, 0, x1, H), dp(10), dp(10), p);
            int bars = Math.max(20, W / dp(4));
            float bw = W / (float) bars;
            for (int i = 0; i < bars; i++) {
                int k0 = (int) ((long) i * w.length / bars), k1 = Math.max(k0 + 1, (int) ((long) (i + 1) * w.length / bars));
                float v = 0; for (int k = k0; k < k1 && k < w.length; k++) v = Math.max(v, w[k]);
                float x = i * bw + bw / 2, bh = Math.max(dp(2), v * (H - dp(14)));
                boolean in = x >= x0 && x <= x1;
                p.setColor(in ? th.accFg : Nv120.alpha(Nv120.on2(th.card), 150));
                c.drawRoundRect(new RectF(x - bw * 0.3f, (H - bh) / 2, x + bw * 0.3f, (H + bh) / 2), dp(1), dp(1), p);
            }
            p.setColor(th.accFg); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(2));
            c.drawRoundRect(new RectF(x0 + dp(1), dp(1), x1 - dp(1), H - dp(1)), dp(10), dp(10), p);
            p.setStyle(Paint.Style.FILL);
            if (playing && mp != null) {
                try {
                    float px = W * mp.getCurrentPosition() / (float) dur;
                    p.setColor(Nv120.on(th.card)); c.drawRect(px - dp(1), 0, px + dp(1), H, p);
                } catch (Throwable ignored) {}
                postInvalidateOnAnimation();
            }
        }
        Paint fill(int col) { Paint q = new Paint(Paint.ANTI_ALIAS_FLAG); q.setColor(col); return q; }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int dur = songDurMs();
            if (wave == null || dur <= 0) return false;
            int W = getWidth();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    lastX = e.getX();
                    float x0 = W * segStart / (float) dur, x1 = W * (segStart + segLen) / (float) dur;
                    if (lastX < x0 || lastX > x1) { segStart = (long) (lastX / W * dur) - segLen / 2; segChosen = true; changed(); }
                    return true;
                case MotionEvent.ACTION_MOVE:
                    segStart += (long) ((e.getX() - lastX) / W * dur);
                    lastX = e.getX(); segChosen = true;
                    changed();
                    return true;
                case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
                    if (playing) restartAudio();
                    return true;
            }
            return false;
        }
        void changed() { clampSeg(); updateSegLabel(); invalidate(); pv.invalidate(); }
    }

    // ================================================================== export
    Dialog prog;
    void export() {
        if (!ready || audio == null) { NvUtil.toast(t("lv121_busy")); return; }
        final Nv156Ex.Pick exP = Nv156Ex.gate(a, segLen, 1080, st.square ? 1080 : 1920, true, new Runnable() { public void run() { export(); } }); if (exP == null) return;   // r5-ex: export settings sheet
        stopPreview();
        final AtomicBoolean cancel = new AtomicBoolean();
        final Dialog pd = new Dialog(a);
        pd.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(20), dp(22), dp(14));
        box.setBackground(Nv120.box(th.card, dp(20), 0, 0));
        final TextView msg = Nv120.tv(a, Nv105T.f("lv121_exporting", 0), 16, th.fg, true);
        box.addView(msg);
        final android.widget.ProgressBar bar = new android.widget.ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        try { bar.setProgressTintList(android.content.res.ColorStateList.valueOf(th.accFg)); } catch (Throwable ignored) {}
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, dp(18)); bl.topMargin = dp(14);
        box.addView(bar, bl);
        TextView cn = button(t("lv121_cancel"), false);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, dp(44)); cl.topMargin = dp(16);
        box.addView(cn, cl);
        cn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { cancel.set(true); pd.dismiss(); } });
        pd.setContentView(box);
        pd.setCancelable(false);
        if (pd.getWindow() != null) pd.getWindow().setBackgroundDrawable(new ColorDrawable(0));
        pd.show();
        prog = pd;

        final Song s = song();
        final Nv121Render.Style es = copy(st);
        final Nv121Lrc.Lyrics ly = L;
        final Bitmap cov = cover, ph = bgMode == 1 ? photo : null;
        final Uri vid = bgMode == 2 ? video : null;
        final long start = segStart, len = segLen;
        final File src = audio;
        final Context ac = a.getApplicationContext();
        new Thread(new Runnable() { public void run() {
            File out = new File(Nv121Audio.dir(ac), "out.mp4");
            try {
                Nv121Audio.Pcm pcm = Nv121Audio.segment(src, start, start + len, cancel);
                final int W = exP.w, H = exP.h; Nv156Ex.use(exP);   // r5-ex: chosen resolution / fps / bitrate
                final Nv121Render r = new Nv121Render();
                Nv121Export.run(ac, out, W, H, len, pcm, vid, new Nv121Export.Frame() {
                    public void draw(Canvas c, Bitmap b, long rel, boolean drawBg) {
                        r.draw(c, W, H, ly, start + rel, start, ph, drawBg, cov, s.title, s.artist, es);
                    }
                }, cancel, new Nv121Export.Prog() { public void on(final int p) {
                    NvUtil.MAIN.post(new Runnable() { public void run() { bar.setProgress(p); msg.setText(Nv105T.f("lv121_exporting", p)); } });
                }});
                if (cancel.get()) throw new InterruptedException("cancel");
                final Uri u = Nv121Export.save(ac, out, (s.artist != null && s.artist.length() > 0 ? s.artist + " - " : "") + (s.title == null ? "NovarioN" : s.title));
                out.delete();
                NvUtil.MAIN.post(new Runnable() { public void run() { try { pd.dismiss(); } catch (Throwable ignored) {} done(u); } });
            } catch (final Throwable e) {
                out.delete();
                Log.w(TAG, "export", e);
                if (cancel.get()) return;
                NvUtil.MAIN.post(new Runnable() { public void run() { try { pd.dismiss(); } catch (Throwable ignored) {} NvUtil.toast(t("lv121_fail")); } });
            }
        }}, "nv121-export").start();
    }

    static Nv121Render.Style copy(Nv121Render.Style s) {
        Nv121Render.Style c = new Nv121Render.Style();
        c.font = s.font; c.color = s.color; c.anim = s.anim; c.sticker = s.sticker; c.square = s.square;
        c.sx = s.sx; c.sy = s.sy; c.ss = s.ss; c.custom = s.custom;
        return c;
    }

    void done(final Uri u) {
        if (a.isFinishing()) return;
        final Dialog rd = new Dialog(a);
        rd.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(20), dp(22), dp(14));
        box.setBackground(Nv120.box(th.card, dp(20), 0, 0));
        box.addView(Nv120.tv(a, t("lv121_saved"), 16, th.fg, true));
        LinearLayout r = new LinearLayout(a);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = dp(16);
        box.addView(r, rl);
        TextView cl = button(t("lv121_close"), false);
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, dp(44), 1f);
        r.addView(cl, l1);
        cl.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { rd.dismiss(); } });
        if ("content".equals(u.getScheme())) {
            TextView sh = button(t("lv121_share"), true);
            LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, dp(44), 1f); l2.leftMargin = dp(10);
            r.addView(sh, l2);
            sh.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                try {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("video/mp4");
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

    void cleanup() {
        loadCancel.set(true);
        releaseAudio();
        releaseVideo();
        final Context ac = a.getApplicationContext();
        new Thread(new Runnable() { public void run() {
            // keep the temp audio while an export is still finishing
            try { Thread.sleep(1000); } catch (Throwable ignored) {}
            if (prog == null || !prog.isShowing()) Nv121Audio.clear(ac);
        }}, "nv121-clean").start();
    }
}
