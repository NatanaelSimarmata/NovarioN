package com.novarion.app.nv;

import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.media3.exoplayer.ExoPlayerImpl;
import com.metrolist.music.models.MediaMetadata;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * NovarioN 1.10 vc47 (worker ly, task 7): lyrics panel that floats OVER whatever app is open.
 *
 * Opened by the lyrics button on the Dynamic Island card (Nv137Di -> Nv147Di.lyrics -> {@link #open(Context)}).
 * It is a Dialog whose window type is TYPE_APPLICATION_OVERLAY, created from the application context (the app already
 * holds the user-granted "display over other apps" permission for the island) — no Activity, NovarioN's own UI never
 * comes to the front. Back / ✕ / tap outside / Home / Recents / screen off close it and the app underneath stays.
 *
 * Contents: song (cover, title, artist), "Sumber lirik" (Otomatis = what the player shows + every provider of the app's
 * lyrics engine), "Animasi lirik" (the 8 animations of Buat Proyek › Video, drawn by the editor's own renderer
 * Nv122LvR.lyric on a stage), the synced lyrics list following playback (current line highlighted, auto-scroll,
 * tap a line = seek). Plain lyrics: scrollable text + notice. Both choices are remembered (prefs ly147_src / ly147_anim).
 * Battery: frames only while the panel is open (~30 fps playing, 4 fps paused); everything stops on close.
 * Guests: allowed (lyrics are not a Google-only feature).
 */
public final class Nv147Ly {
    static final String TAG = "Nv147Ly";
    static final String K_SRC = "ly147_src", K_ANIM = "ly147_anim";
    private Nv147Ly() {}

    static {
        p("ly147_title", "Lyrics", "Lirik", "Paroles", "Dalszöveg", "歌詞", "歌詞");
        p("ly147_src", "Lyrics source", "Sumber lirik", "Source des paroles", "Dalszöveg forrása", "歌詞のソース", "歌詞來源");
        p("ly147_anim", "Lyric animation", "Animasi lirik", "Animation des paroles", "Dalszöveg-animáció", "歌詞アニメーション", "歌詞動畫");
        p("ly147_auto", "Auto (player)", "Otomatis (pemutar)", "Auto (lecteur)", "Automatikus (lejátszó)", "自動（プレーヤー）", "自動（播放器）");
        p("ly147_loading", "Looking for lyrics…", "Mencari lirik…", "Recherche des paroles…", "Dalszöveg keresése…", "歌詞を検索中…", "正在搜尋歌詞…");
        p("ly147_none_src", "No lyrics from this source. Try another source.", "Tidak ada lirik dari sumber ini. Coba sumber lain.",
                "Aucune parole de cette source. Essayez-en une autre.", "Ebből a forrásból nincs dalszöveg. Próbálj másikat.",
                "このソースには歌詞がありません。別のソースをお試しください。", "此來源沒有歌詞，請試試其他來源。");
        p("ly147_none", "No lyrics found for this song yet. Try a source above.", "Belum ada lirik untuk lagu ini. Coba pilih sumber di atas.",
                "Aucune parole trouvée pour ce titre. Essayez une source ci-dessus.", "Ehhez a dalhoz még nincs dalszöveg. Próbálj egy forrást fent.",
                "この曲の歌詞はまだ見つかりません。上のソースをお試しください。", "這首歌暫時沒有歌詞，請試試上方的來源。");
        p("ly147_plain", "Not synced — plain lyrics", "Tidak tersinkron — lirik teks biasa", "Non synchronisées — paroles simples",
                "Nem szinkronizált — sima dalszöveg", "同期なし — テキスト歌詞", "未同步 — 純文字歌詞");
        p("ly147_nosong", "Nothing is playing right now", "Tidak ada lagu yang sedang diputar", "Rien n'est en lecture",
                "Most semmi sem szól", "再生中の曲はありません", "目前沒有播放歌曲");
        p("ly147_via", "from %s", "dari %s", "via %s", "forrás: %s", "%s から", "來自 %s");
        p("ly147_tap", "Tap a line to jump there", "Ketuk baris untuk lompat ke sana", "Touchez une ligne pour y aller",
                "Koppints egy sorra az ugráshoz", "行をタップするとそこへ移動", "點一下歌詞即可跳到該處");
        p("ly147_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
    }

    static void p(String k, String en, String id, String fr, String hu, String ja, String zh) { Nv105T.p(k, en, id, fr, hu, ja, zh); }
    static String t(String k) { return Nv105T.t(k); }
    static SharedPreferences sp() { return NvCtx.prefs(); }

    static volatile Panel cur;
    /** Last results per song + source (only for this process; nothing stored). */
    static final Map<String, Nv147LySrc.Res> CACHE = new LinkedHashMap<String, Nv147LySrc.Res>(16, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, Nv147LySrc.Res> e) { return size() > 24; }
    };

    // ================================================================== public API (for worker di)
    /** Shows the panel over the current app. true = shown (or already showing); false = caller keeps its old behaviour. */
    public static boolean open(Context c) {
        try {
            Context app = c == null ? null : c.getApplicationContext();
            if (app == null) app = c;
            if (app == null) app = NvCtx.ctx();
            if (app == null) return false;
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(app)) return false;
            Panel pn = cur;
            if (pn != null && pn.d.isShowing()) return true;
            pn = new Panel(app);
            pn.show();
            cur = pn;
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "open", t);
            cur = null;
            return false;
        }
    }

    /** Is the panel on screen? (di may hide the island meanwhile.) */
    public static boolean showing() {
        try { Panel pn = cur; return pn != null && pn.d.isShowing(); } catch (Throwable t) { return false; }
    }

    public static void close() {
        try { Panel pn = cur; if (pn != null) pn.d.dismiss(); } catch (Throwable ignored) {}
    }

    /** Lyrics icon = music note + 3 text lines (not a chat bubble), centred at (cx, cy) inside a size x size box. */
    public static void drawIcon(Canvas c, float cx, float cy, float size, int color) {
        if (c == null || size <= 0) return;
        Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        pt.setColor(color);
        pt.setStyle(Paint.Style.FILL);
        float u = size / 4f;
        float nx = cx - u * 0.75f, hr = u * 0.42f, hy = cy + u * 0.72f, top = cy - u * 1.15f;
        c.save();
        c.rotate(-18f, nx - hr * 0.2f, hy);
        c.drawOval(new RectF(nx - hr * 1.2f, hy - hr * 0.82f, nx + hr * 0.75f, hy + hr * 0.82f), pt);
        c.restore();
        c.drawRect(nx + hr * 0.42f, top, nx + hr * 0.75f, hy - hr * 0.2f, pt);
        Path q = new Path();
        q.moveTo(nx + hr * 0.75f, top);
        q.quadTo(nx + hr * 2.1f, top + u * 0.35f, nx + hr * 1.7f, top + u * 0.95f);
        q.quadTo(nx + hr * 1.6f, top + u * 0.55f, nx + hr * 0.75f, top + u * 0.5f);
        q.close();
        c.drawPath(q, pt);
        pt.setStyle(Paint.Style.STROKE);
        pt.setStrokeCap(Paint.Cap.ROUND);
        pt.setStrokeWidth(Math.max(1f, size * 0.085f));
        float lx = cx + u * 0.1f;
        c.drawLine(lx, cy - u * 0.75f, cx + u * 1.35f, cy - u * 0.75f, pt);
        c.drawLine(lx, cy, cx + u * 1.35f, cy, pt);
        c.drawLine(lx, cy + u * 0.75f, cx + u * 0.9f, cy + u * 0.75f, pt);
    }

    public static void drawIcon(Canvas c, RectF r, int color) {
        if (r == null) return;
        drawIcon(c, r.centerX(), r.centerY(), Math.min(r.width(), r.height()), color);
    }

    // ================================================================== prefs
    static String savedSrc() {
        try { return Nv147LyPure.normSrc(sp().getString(K_SRC, Nv147LyPure.AUTO), Nv147LySrc.keys()); } catch (Throwable t) { return Nv147LyPure.AUTO; }
    }
    static int savedAnim() { try { return Nv147LyPure.normAnim(sp().getInt(K_ANIM, Nv147LyPure.DEFAULT_ANIM)); } catch (Throwable t) { return Nv147LyPure.DEFAULT_ANIM; } }
    static void saveSrc(String s) { try { sp().edit().putString(K_SRC, s).apply(); } catch (Throwable ignored) {} }
    static void saveAnim(int a) { try { sp().edit().putInt(K_ANIM, a).apply(); } catch (Throwable ignored) {} }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    static int a(int c, float f) { int al = Math.round(((c >>> 24) & 255) * Math.max(0f, Math.min(1f, f))); return (al << 24) | (c & 0x00FFFFFF); }

    /** Colours: the current Dynamic Island preset (Nv145DiArt palette), default Yin-Yang. */
    static Nv145DiArt.Pal pal() {
        try { return Nv145DiArt.pal(Nv145Di.theme()); } catch (Throwable t) { return Nv145DiArt.pal(0); }
    }

    // ================================================================== panel
    static final class Panel {
        final Context app;
        final Dialog d;
        final Nv145DiArt.Pal pl;
        final int fg = 0xFFFFFFFF, fg2;
        TextView tTitle, tArtist, status;
        ImageView cover;
        LinearLayout srcRow, animRow, lines;
        ScrollView scroll;
        Stage stage;
        BroadcastReceiver rx;

        boolean alive;
        String songId, src;
        int anim;
        MediaMetadata meta;
        int token;
        Nv121Lrc.Lyrics L;       // synced lyrics or null
        long[] starts;
        int idx = -2;
        long pos;
        boolean playing;
        long lastUserTouch;
        String lastCover;
        boolean noSong;

        Panel(Context app) {
            this.app = app;
            pl = pal();
            fg2 = pl.txt2;
            src = savedSrc();
            anim = savedAnim();
            Context th = new android.view.ContextThemeWrapper(app, android.R.style.Theme_Material_Dialog_NoActionBar);
            d = new Dialog(th, android.R.style.Theme_Material_Dialog_NoActionBar);
            try { d.requestWindowFeature(Window.FEATURE_NO_TITLE); } catch (Throwable ignored) {}
            d.setContentView(build(th));
            Window w = d.getWindow();
            if (w != null) {
                w.setType(Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE);
                w.setBackgroundDrawable(new ColorDrawable(0));
                try { w.getDecorView().setPadding(0, 0, 0, 0); } catch (Throwable ignored) {}
                android.util.DisplayMetrics dm = app.getResources().getDisplayMetrics();
                boolean land = dm.widthPixels > dm.heightPixels;
                int h = Math.round(dm.heightPixels * (land ? 0.92f : 0.74f));
                w.setLayout(land ? Math.min(dm.widthPixels, dp(app, 560)) : ViewGroup.LayoutParams.MATCH_PARENT, h);
                w.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
                w.setDimAmount(0.42f);
                w.setWindowAnimations(android.R.style.Animation_InputMethod);   // slides up from the bottom
                WindowManager.LayoutParams lp = w.getAttributes();
                lp.setTitle("NovarioN Lyrics");
                w.setAttributes(lp);
            }
            d.setCancelable(true);
            d.setCanceledOnTouchOutside(true);
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                public void onDismiss(android.content.DialogInterface di) { closed(); }
            });
        }

        void show() {
            d.show();
            alive = true;
            watch();
            NvUtil.MAIN.post(frame);
        }

        void closed() {
            alive = false;
            NvUtil.MAIN.removeCallbacks(frame);
            token++;
            unwatch();
            if (cur == this) cur = null;
            try { Nv137Di.kick(300); } catch (Throwable ignored) {}   // island refresh (in case di hid it meanwhile)
        }

        // -------------------------------------------------------------- layout
        View build(Context c) {
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setBackground(new Cosmic(c, pl));
            int px = dp(c, 18);
            col.setPadding(px, dp(c, 10), px, dp(c, 12));

            View handle = new View(c);
            GradientDrawable hg = new Nv225Gd(); hg.setColor(0x55FFFFFF); hg.setCornerRadius(dp(c, 3));
            handle.setBackground(hg);
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(c, 40), dp(c, 4)); hl.gravity = Gravity.CENTER_HORIZONTAL;
            col.addView(handle, hl);

            // header: cover | title / artist | ✕
            LinearLayout head = new LinearLayout(c);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            FrameLayout cv = new FrameLayout(c);
            IconView ic = new IconView(c, pl);
            cv.addView(ic, new FrameLayout.LayoutParams(-1, -1));
            cover = new ImageView(c);
            cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cover.setClipToOutline(true);
            GradientDrawable cg = new Nv225Gd(); cg.setCornerRadius(dp(c, 12)); cg.setColor(0x00000000);
            cover.setBackground(cg);
            cv.addView(cover, new FrameLayout.LayoutParams(-1, -1));
            head.addView(cv, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));
            LinearLayout tx = new LinearLayout(c);
            tx.setOrientation(LinearLayout.VERTICAL);
            tTitle = tv(c, t("ly147_title"), 17f, fg, true);
            tArtist = tv(c, "", 13f, fg2, false);
            tx.addView(tTitle); tx.addView(tArtist);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(c, 12); tl.rightMargin = dp(c, 8);
            head.addView(tx, tl);
            CloseView x = new CloseView(c, pl);
            x.setContentDescription(t("ly147_close"));
            x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
            head.addView(x, new LinearLayout.LayoutParams(dp(c, 38), dp(c, 38)));
            LinearLayout.LayoutParams hdl = new LinearLayout.LayoutParams(-1, -2); hdl.topMargin = dp(c, 10);
            col.addView(head, hdl);

            col.addView(label(c, t("ly147_src")), lp(c, 14));
            srcRow = chipRow(c, col);
            col.addView(label(c, t("ly147_anim")), lp(c, 10));
            animRow = chipRow(c, col);

            stage = new Stage(c, this);
            GradientDrawable sg = new Nv225Gd();
            sg.setCornerRadius(dp(c, 18));
            sg.setColors(new int[]{0x1AFFFFFF, 0x08FFFFFF});
            sg.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
            sg.setStroke(Math.max(1, dp(c, 1)), a(pl.e0, 0.35f));
            stage.setBackground(sg);
            LinearLayout.LayoutParams stl = new LinearLayout.LayoutParams(-1, dp(c, 124)); stl.topMargin = dp(c, 12);
            col.addView(stage, stl);

            status = tv(c, "", 12f, fg2, false);
            status.setGravity(Gravity.CENTER);
            status.setMaxLines(2);
            col.addView(status, lp(c, 8));

            scroll = new ScrollView(c);
            scroll.setVerticalFadingEdgeEnabled(true);
            scroll.setFadingEdgeLength(dp(c, 28));
            scroll.setVerticalScrollBarEnabled(false);
            scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
            scroll.setOnTouchListener(new View.OnTouchListener() {
                public boolean onTouch(View v, MotionEvent e) { lastUserTouch = SystemClock.uptimeMillis(); return false; }
            });
            lines = new LinearLayout(c);
            lines.setOrientation(LinearLayout.VERTICAL);
            lines.setPadding(0, dp(c, 6), 0, dp(c, 60));
            scroll.addView(lines, new ScrollView.LayoutParams(-1, -2));
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, 0, 1f); sl.topMargin = dp(c, 4);
            col.addView(scroll, sl);

            buildChips();
            return col;
        }

        LinearLayout.LayoutParams lp(Context c, int top) { LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2); l.topMargin = dp(c, top); return l; }

        TextView tv(Context c, String s, float sp, int col, boolean bold) {
            TextView t = new TextView(c);
            t.setText(s); t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); t.setTextColor(col);
            t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
            if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
            return t;
        }

        TextView label(Context c, String s) {
            TextView t = tv(c, s.toUpperCase(java.util.Locale.getDefault()), 11f, a(pl.a2, 0.8f), true);
            t.setLetterSpacing(0.08f);
            return t;
        }

        LinearLayout chipRow(Context c, LinearLayout parent) {
            HorizontalScrollView h = new HorizontalScrollView(c);
            h.setHorizontalScrollBarEnabled(false);
            h.setOverScrollMode(View.OVER_SCROLL_NEVER);
            LinearLayout r = new LinearLayout(c);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setPadding(0, dp(c, 6), dp(c, 8), dp(c, 2));
            h.addView(r);
            parent.addView(h, new LinearLayout.LayoutParams(-1, -2));
            return r;
        }

        TextView chip(Context c, String s, boolean on) {
            TextView t = new TextView(c);
            t.setText(s);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            t.setSingleLine(true);
            t.setTextColor(on ? 0xFFFFFFFF : fg2);
            if (on) t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setPadding(dp(c, 14), dp(c, 7), dp(c, 14), dp(c, 7));
            GradientDrawable g = new Nv225Gd();
            g.setCornerRadius(dp(c, 18));
            if (on) {
                g.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
                g.setColors(new int[]{a(pl.a0, 0.42f), a(pl.a1, 0.30f)});
                g.setStroke(Math.max(1, dp(c, 1)), a(pl.e0, 0.9f));
            } else {
                g.setColor(0x14FFFFFF);
                g.setStroke(Math.max(1, dp(c, 1)), 0x26FFFFFF);
            }
            t.setBackground(g);
            return t;
        }

        void buildChips() {
            Context c = srcRow.getContext();
            srcRow.removeAllViews();
            List<String> keys = new ArrayList<String>(); List<String> names = new ArrayList<String>();
            keys.add(Nv147LyPure.AUTO); names.add(t("ly147_auto"));
            for (Nv147LySrc.Src s : Nv147LySrc.list()) { keys.add(s.key); names.add(s.name); }
            View sel = null;
            for (int i = 0; i < keys.size(); i++) {
                final String k = keys.get(i);
                boolean on = k.equals(src);
                TextView ch = chip(c, names.get(i), on);
                ch.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    if (k.equals(src)) return;
                    src = k; saveSrc(k); buildChips(); load(true);
                }});
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2); l.rightMargin = dp(c, 8);
                srcRow.addView(ch, l);
                if (on) sel = ch;
            }
            animRow.removeAllViews();
            for (int i = 0; i < Nv147LyPure.ANIM_COUNT; i++) {
                final int k = i;
                TextView ch = chip(c, t(Nv147LyPure.ANIM_KEYS[i]), i == anim);
                ch.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    if (k == anim) return;
                    anim = k; saveAnim(k); buildChips(); stage.invalidate();
                }});
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2); l.rightMargin = dp(c, 8);
                animRow.addView(ch, l);
            }
            final View fs = sel;
            if (fs != null) srcRow.post(new Runnable() { public void run() {
                try { ((HorizontalScrollView) srcRow.getParent()).smoothScrollTo(Math.max(0, fs.getLeft() - dp(srcRow.getContext(), 24)), 0); } catch (Throwable ignored) {}
            }});
        }

        // -------------------------------------------------------------- playback loop
        final Runnable frame = new Runnable() { public void run() {
            if (!alive) return;
            try { tick(); } catch (Throwable t) { Log.w(TAG, "tick", t); }
            long dl = Nv147LyPure.frameDelay(alive && d.isShowing(), playing);
            if (dl > 0) NvUtil.MAIN.postDelayed(this, dl);
        }};

        void tick() {
            MediaMetadata m = null;
            ExoPlayerImpl p = null;
            try { m = Nv119Ambient.now(); } catch (Throwable ignored) {}
            try { p = Nv119Menu.player(); } catch (Throwable ignored) {}
            if (m == null || m.id == null) {
                if (!noSong) { noSong = true; songId = null; meta = null; L = null; starts = null; lines.removeAllViews(); setStatus(t("ly147_nosong")); tTitle.setText(t("ly147_title")); tArtist.setText(""); stage.invalidate(); }
                playing = false;
                return;
            }
            noSong = false;
            if (!m.id.equals(songId)) { songId = m.id; meta = m; onSong(); }
            if (p != null) {
                try { pos = p.getCurrentPosition(); } catch (Throwable ignored) {}
                try { int st = p.getPlaybackState(); playing = p.getPlayWhenReady() && st != 1 && st != 4; } catch (Throwable ignored) {}
            }
            if (L != null && starts != null) {
                int i = Nv147LyPure.lineAt(starts, pos);
                if (i != idx) highlight(i);
                stage.invalidate();
            }
        }

        void onSong() {
            tTitle.setText(meta.title == null ? "" : meta.title);
            String ar = "";
            try { ar = Nv119Menu.artists(meta); } catch (Throwable ignored) {}
            tArtist.setText(ar == null ? "" : ar);
            String u = meta.thumbnailUrl;
            if (u != null && !u.equals(lastCover)) {
                lastCover = u;
                cover.setImageDrawable(null);
                try { NvUtil.image(cover, u, dp(app, 96)); } catch (Throwable ignored) {}
            }
            load(false);
        }

        void setStatus(String s) {
            status.setText(s == null ? "" : s);
            status.setVisibility(s == null || s.length() == 0 ? View.GONE : View.VISIBLE);
        }

        // -------------------------------------------------------------- lyrics loading
        void load(boolean userPicked) {
            final int tok = ++token;
            L = null; starts = null; idx = -2;
            lines.removeAllViews();
            stage.invalidate();
            final MediaMetadata m = meta;
            if (m == null) return;
            final String s = src;
            final String key = Nv147LyPure.key(m.id, s);
            Nv147LySrc.Res hit;
            synchronized (CACHE) { hit = CACHE.get(key); }
            if (hit != null && !(Nv147LyPure.AUTO.equals(s) && hit.raw == null)) { apply(hit, s); return; }
            setStatus(t("ly147_loading"));
            new Thread(new Runnable() { public void run() {
                final Nv147LySrc.Res r = Nv147LyPure.AUTO.equals(s) ? Nv147LySrc.auto(app, m) : Nv147LySrc.one(app, s, m);
                synchronized (CACHE) { CACHE.put(key, r); }
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (alive && tok == token) apply(r, s);
                }});
            }}, "nv147-ly").start();
        }

        void apply(Nv147LySrc.Res r, String s) {
            Context c = lines.getContext();
            lines.removeAllViews();
            L = null; starts = null; idx = -2;
            String via = r != null && r.from != null && r.from.length() > 0 ? t("ly147_via").replace("%s", r.from) : "";
            if (r == null || !Nv147LyPure.usable(r.raw)) {
                setStatus(Nv147LyPure.AUTO.equals(s) ? t("ly147_none") : t("ly147_none_src"));
                stage.invalidate();
                return;
            }
            long durMs = meta != null && meta.duration > 0 ? meta.duration * 1000L : 0;
            Nv121Lrc.Lyrics parsed = null;
            if (Nv147LyPure.timed(r.raw)) {
                try { parsed = Nv121Lrc.parse(r.raw, durMs); } catch (Throwable t) { Log.w(TAG, "parse", t); }
            }
            if (parsed != null && !parsed.empty()) {
                L = parsed;
                starts = new long[L.lines.size()];
                for (int i = 0; i < starts.length; i++) {
                    final Nv121Lrc.Line ln = L.lines.get(i);
                    starts[i] = ln.t;
                    TextView row = lineView(c, ln.text, true);
                    row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { seek(ln.t); } });
                    lines.addView(row);
                }
                setStatus(via.length() > 0 ? via + "  \u2022  " + t("ly147_tap") : t("ly147_tap"));
                tick();
                lines.post(new Runnable() { public void run() { if (alive && L != null) { idx = -2; tick(); } } });   // scroll once rows are laid out
            } else {
                for (String row : Nv147LyPure.plainRows(r.raw)) lines.addView(lineView(c, row, false));
                setStatus(t("ly147_plain") + (via.length() > 0 ? "  \u2022  " + via : ""));
                scroll.scrollTo(0, 0);
            }
            stage.invalidate();
        }

        TextView lineView(Context c, String s, boolean synced) {
            TextView t = new TextView(c);
            t.setText(s == null ? "" : s);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, synced ? 18f : 16.5f);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setTextColor(synced ? a(fg2, 0.55f) : a(fg2, 0.92f));
            t.setLineSpacing(0, 1.08f);
            int v = dp(c, synced ? 7 : 5);
            t.setPadding(dp(c, 4), v, dp(c, 4), v);
            if (synced) {
                GradientDrawable g = new Nv225Gd(); g.setCornerRadius(dp(c, 12)); g.setColor(0);
                t.setBackground(g);
            }
            return t;
        }

        void highlight(int i) {
            int old = idx;
            idx = i;
            if (old >= 0 && old < lines.getChildCount()) styleRow((TextView) lines.getChildAt(old), false, old < i);
            if (old < -1) for (int k = 0; k < lines.getChildCount(); k++) styleRow((TextView) lines.getChildAt(k), false, k < i);
            else if (old >= 0 && i > old + 1) for (int k = old + 1; k < i && k < lines.getChildCount(); k++) styleRow((TextView) lines.getChildAt(k), false, true);
            else if (i >= 0 && i < old) for (int k = i + 1; k <= old && k < lines.getChildCount(); k++) styleRow((TextView) lines.getChildAt(k), false, false);
            if (i >= 0 && i < lines.getChildCount()) {
                TextView row = (TextView) lines.getChildAt(i);
                styleRow(row, true, false);
                if (Nv147LyPure.autoScroll(lastUserTouch, SystemClock.uptimeMillis()))
                    scroll.smoothScrollTo(0, Nv147LyPure.scrollFor(row.getTop(), row.getHeight(), scroll.getHeight(), lines.getHeight()));
            } else if (i < 0 && Nv147LyPure.autoScroll(lastUserTouch, SystemClock.uptimeMillis())) scroll.smoothScrollTo(0, 0);
        }

        void styleRow(TextView row, boolean on, boolean past) {
            if (row == null) return;
            row.setTextColor(on ? 0xFFFFFFFF : a(fg2, past ? 0.38f : 0.55f));
            Drawable bg = row.getBackground();
            if (bg instanceof GradientDrawable) ((GradientDrawable) bg).setColor(on ? a(pl.a0, 0.16f) : 0);
            if (on) row.setShadowLayer(dp(row.getContext(), 8), 0, 0, a(pl.a0, 0.75f)); else row.setShadowLayer(0, 0, 0, 0);
        }

        void seek(long ms) {
            try {
                ExoPlayerImpl p = Nv119Menu.player();
                if (p != null) { p.seekTo(Nv147LyPure.seekFor(ms)); pos = ms; lastUserTouch = 0; tick(); }
            } catch (Throwable t) { Log.w(TAG, "seek", t); }
        }

        // -------------------------------------------------------------- Home / Recents / screen off -> close
        void watch() {
            if (rx != null) return;
            try {
                BroadcastReceiver r = new BroadcastReceiver() {
                    public void onReceive(Context c, Intent i) {
                        String act = i == null ? null : i.getAction();
                        if (Intent.ACTION_SCREEN_OFF.equals(act)) { d.dismiss(); return; }
                        String why = i == null ? null : i.getStringExtra("reason");
                        if ("homekey".equals(why) || "recentapps".equals(why) || "lock".equals(why) || "dream".equals(why)) d.dismiss();
                    }
                };
                IntentFilter f = new IntentFilter();
                f.addAction(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
                f.addAction(Intent.ACTION_SCREEN_OFF);
                if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(r, f, Context.RECEIVER_NOT_EXPORTED);
                else app.registerReceiver(r, f);
                rx = r;
            } catch (Throwable t) { Log.w(TAG, "watch", t); }
        }

        void unwatch() {
            BroadcastReceiver r = rx;
            rx = null;
            if (r != null) { try { app.unregisterReceiver(r); } catch (Throwable ignored) {} }
        }
    }

    // ================================================================== stage: current line with the editor's animation
    static final class Stage extends View {
        final Panel pn;
        final Nv122LvR R = new Nv122LvR();
        final Nv122LvR.St st = new Nv122LvR.St();
        final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);

        Stage(Context c, Panel pn) {
            super(c);
            this.pn = pn;
            st.color = 0xFFFFFFFF;
            st.align = Nv122LvR.AL_CENTER;
            st.font = 0;   // the editor's default font (St.font = 0)
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            Nv121Lrc.Lyrics L = pn.L;
            if (L == null || L.empty() || w <= 0 || h <= 0) return;
            try {
                st.anim = Nv147LyPure.normAnim(pn.anim);
                float pad = Nv147Ly.dp(getContext(), 14);
                int bw = Math.round(w - 2 * pad);
                float size = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 21f, getResources().getDisplayMetrics());
                long t = pn.pos;
                float room = h - Nv147Ly.dp(getContext(), 14);
                if (st.anim != Nv147LyPure.A_SCROLL) {
                    float mh = R.measure(st, L, t, bw, size);
                    if (mh > room && mh > 0) { size *= room / mh; mh = R.measure(st, L, t, bw, size); }
                    c.save();
                    c.clipRect(0, 0, w, h);
                    float drawn = R.lyric(c, pad, (h - mh) / 2f, bw, st, L, t, size / 0.066f, size);
                    c.restore();
                    if (drawn <= 0) idle(c, w, h, t);
                } else {
                    size *= 0.82f;
                    float lineH = size * 1.2f + (size / 0.066f) * 0.028f;
                    c.save();
                    c.clipRect(0, 0, w, h);
                    R.lyric(c, pad, h / 2f - lineH * 1.5f, bw, st, L, t, size / 0.066f, size);
                    c.restore();
                }
            } catch (Throwable e) { Log.w(TAG, "stage", e); }
        }

        /** Between lines / before the first one: three soft pulsing dots. */
        void idle(Canvas c, int w, int h, long t) {
            float r = Nv147Ly.dp(getContext(), 3.2f), gap = r * 3.6f;
            for (int k = 0; k < 3; k++) {
                float ph = (float) Math.sin((t / 260.0) - k * 0.9);
                dot.setColor(a(pn.pl.a2, 0.35f + 0.35f * (ph + 1f) / 2f));
                c.drawCircle(w / 2f + (k - 1) * gap, h / 2f, r * (0.85f + 0.2f * (ph + 1f) / 2f), dot);
            }
        }
    }

    // ================================================================== small views / background
    /** Dark cosmic sheet background in the island preset colours: gradient, soft glow, a few fixed stars, rim. Static (no animation). */
    static final class Cosmic extends Drawable {
        final Nv145DiArt.Pal p;
        final float r, dpx;
        final Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path clip = new Path();
        final RectF rf = new RectF();

        Cosmic(Context c, Nv145DiArt.Pal p) { this.p = p; dpx = c.getResources().getDisplayMetrics().density; r = 26 * dpx; }

        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            if (b.width() <= 0) return;
            rf.set(b);
            clip.reset();
            clip.addRoundRect(rf, new float[]{r, r, r, r, 0, 0, 0, 0}, Path.Direction.CW);
            c.save();
            c.clipPath(clip);
            f.setShader(new LinearGradient(b.left, b.top, b.left + b.width() * 0.35f, b.bottom, new int[]{p.b1, p.b0, p.b2}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(rf, f);
            f.setShader(new RadialGradient(b.left + b.width() * 0.82f, b.top + b.height() * 0.06f, b.width() * 0.75f, new int[]{a(p.a0, 0.30f), a(p.a0, 0f)}, null, Shader.TileMode.CLAMP));
            c.drawRect(rf, f);
            f.setShader(new RadialGradient(b.left + b.width() * 0.08f, b.top + b.height() * 0.55f, b.width() * 0.6f, new int[]{a(p.a1, 0.14f), a(p.a1, 0f)}, null, Shader.TileMode.CLAMP));
            c.drawRect(rf, f);
            f.setShader(null);
            java.util.Random rnd = new java.util.Random(147);
            for (int i = 0; i < 46; i++) {
                float x = b.left + rnd.nextFloat() * b.width(), y = b.top + rnd.nextFloat() * b.height();
                float s = (0.5f + rnd.nextFloat() * 1.1f) * dpx;
                f.setColor(a(i % 5 == 0 ? p.a2 : 0xFFFFFFFF, 0.18f + rnd.nextFloat() * 0.45f));
                c.drawCircle(x, y, s, f);
            }
            c.restore();
            f.setStyle(Paint.Style.STROKE);
            f.setStrokeWidth(1.2f * dpx);
            f.setShader(new LinearGradient(b.left, b.top, b.right, b.top, new int[]{a(p.e0, 0.15f), a(p.e0, 0.85f), a(p.e1, 0.15f)}, null, Shader.TileMode.CLAMP));
            rf.inset(0.6f * dpx, 0.6f * dpx);
            Path rim = new Path();
            rim.addRoundRect(rf, new float[]{r, r, r, r, 0, 0, 0, 0}, Path.Direction.CW);
            c.drawPath(rim, f);
            f.setShader(null);
            f.setStyle(Paint.Style.FILL);
        }

        @Override public void setAlpha(int al) {}
        @Override public void setColorFilter(ColorFilter cf) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Glass circle with the lyrics icon (shown until / instead of the cover). */
    static final class IconView extends View {
        final Nv145DiArt.Pal p;
        final Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
        IconView(Context c, Nv145DiArt.Pal p) { super(c); this.p = p; }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), rr = Math.min(w, h) * 0.25f;
            f.setShader(new LinearGradient(0, 0, w, h, new int[]{a(p.a0, 0.55f), a(p.a1, 0.35f)}, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(0, 0, w, h), rr, rr, f);
            f.setShader(null);
            drawIcon(c, w / 2f, h / 2f, Math.min(w, h) * 0.62f, 0xFFFFFFFF);
        }
    }

    /** ✕ in a glass circle. */
    static final class CloseView extends View {
        final Nv145DiArt.Pal p;
        final Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
        CloseView(Context c, Nv145DiArt.Pal p) { super(c); this.p = p; setClickable(true); setFocusable(true); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f, r = Math.min(w, h) / 2f - 1;
            f.setStyle(Paint.Style.FILL);
            f.setColor(isPressed() ? 0x38FFFFFF : 0x1FFFFFFF);
            c.drawCircle(cx, cy, r, f);
            f.setStyle(Paint.Style.STROKE);
            f.setStrokeWidth(Math.max(1f, r * 0.06f));
            f.setColor(a(p.e1, 0.5f));
            c.drawCircle(cx, cy, r, f);
            f.setColor(0xFFFFFFFF);
            f.setStrokeCap(Paint.Cap.ROUND);
            f.setStrokeWidth(Math.max(1.5f, r * 0.12f));
            float k = r * 0.36f;
            c.drawLine(cx - k, cy - k, cx + k, cy + k, f);
            c.drawLine(cx + k, cy - k, cx - k, cy + k, f);
        }
        @Override protected void drawableStateChanged() { super.drawableStateChanged(); invalidate(); }
    }
}
