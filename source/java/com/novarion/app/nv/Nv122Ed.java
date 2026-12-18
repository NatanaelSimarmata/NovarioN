package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.media.MediaPlayer;
import android.net.Uri;
import android.util.Log;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN 1.22: shared base of the two project editors (Video lirik / Video gaya daftar putar).
 * Owns the song moments (clips), the background, preview playback of the mixed audio and the MP4 export.
 */
abstract class Nv122Ed {
    static final String TAG = "Nv122Ed";

    static {
        Nv105T.p("pj122_len_n", "%1$d s", "%1$d dtk", "%1$d s", "%1$d mp", "%1$d 秒", "%1$d 秒");
        Nv105T.p("pj122_seg", "%1$s · from %2$s", "%1$s · mulai %2$s", "%1$s · dès %2$s", "%1$s · innen: %2$s", "%1$s ・ %2$s から", "%1$s · 從 %2$s");
        Nv105T.p("pj122_bg_title", "Background", "Latar", "Arrière-plan", "Háttér", "背景", "背景");
        Nv105T.p("pj122_ratio", "Video size", "Ukuran video", "Format vidéo", "Videóméret", "動画サイズ", "影片尺寸");
        Nv105T.p("pj122_font", "Font", "Font", "Police", "Betűtípus", "フォント", "字型");
        Nv105T.p("pj122_anim", "Lyric animation", "Animasi lirik", "Animation des paroles", "Dalszöveg-animáció", "歌詞アニメーション", "歌詞動畫");
        Nv105T.p("pj122_lcolor", "Lyric colour", "Warna lirik", "Couleur des paroles", "Dalszöveg színe", "歌詞の色", "歌詞顏色");
        Nv105T.p("pj122_custom_c", "Custom colour", "Warna sendiri", "Couleur personnalisée", "Egyéni szín", "カスタム色", "自訂顏色");
        Nv105T.p("pj122_dup", "This song is already in the list", "Lagu ini sudah ada di daftar", "Ce titre est déjà dans la liste", "Ez a dal már a listán van", "この曲はすでにリストにあります", "此歌曲已在清單中");
        Nv105T.p("pj122_video_bg_fail", "That video can't be used", "Video itu tidak bisa dipakai", "Cette vidéo est inutilisable", "Ez a videó nem használható", "その動画は使えません", "無法使用該影片");
    }

    final Activity a;
    final Nv120.Th th;
    final Nv122Ui ui;
    final Nv122LvR.St st = new Nv122LvR.St();
    final List<Nv122.Clip> clips = new ArrayList<Nv122.Clip>();
    final AtomicBoolean cancel = new AtomicBoolean();
    final Nv122.Player player = new Nv122.Player();
    Dialog d;
    volatile boolean exporting, closed;
    boolean playing, preparing;
    Nv121Audio.Pcm mixCache; String mixKey;

    // preview views
    FrameLayout frame; View under, over; TextureView bgTv; MediaPlayer bgMp;
    TextView status, totalLbl;   // 1.01 vc38: play / export buttons live in the Nv138Ed shell
    LinearLayout clipBox, bgRow, bgExtra, ratioRow;
    final Map<Nv122.Clip, TextView> clipLbl = new HashMap<Nv122.Clip, TextView>();
    final Map<Nv122.Clip, View> clipWave = new HashMap<Nv122.Clip, View>();
    final Map<Nv122.Clip, String> clipState = new HashMap<Nv122.Clip, String>();
    final Map<Nv122.Clip, Runnable> bedRefresh = new HashMap<Nv122.Clip, Runnable>();
    final Map<Nv122.Clip, Runnable> lyrRefresh = new HashMap<Nv122.Clip, Runnable>();   // 1.22 vc32 task 3

    Nv122Ed(Activity a) {
        this.a = a; this.th = Nv120.th(a); this.ui = new Nv122Ui(a, th);
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... x) { return Nv105T.f(k, x); }
    int dp(float v) { return ui.dp(v); }

    // ------------------------------------------------------------------ per type
    abstract String title();
    abstract long maxTotal();
    abstract long minLen();
    /** Free segment on the waveform, 5 s – 5 min in the video (297, Nova; dulu 5 s – 1 min). */
    long maxSeg() { return Nv297ProjPure.MAX_SONG_MS; }   // 297 (Nova): per lagu maks 5 menit di video (dulu 1)
    final Nv122Ui.Lim segLim = new Nv122Ui.Lim() {
        // 1.22c task 7: the limits are for the length in the video (source length = video length x tempo)
        public long min(Nv122.Clip c) { return Math.round(minLen() * c.snd.speed()); }
        public long max(Nv122.Clip c) {
            long others = Nv122.total(clips) - c.out();   // total without this clip's length
            float sp = c.snd.speed();
            return Math.max(min(c), Math.round(Math.min(maxSeg(), maxTotal() - others) * sp));
        }
    };
    abstract int maxClips();
    abstract long defLen();
    abstract String addKey();         // "+ Tambah momen" / "+ Tambah lagu"
    abstract String clipsKey();
    abstract void drawUnder(Canvas c, int W, int H, long T);
    abstract void drawOver(Canvas c, int W, int H, long T);
    abstract boolean touchOver(View v, android.view.MotionEvent e);
    abstract Nv121Export.Frame exportUnder(Nv122LvR.St s, List<Nv122.Clip> cl, int W, int H);
    abstract Nv121Export.Frame exportOver(Nv122LvR.St s, List<Nv122.Clip> cl, int W, int H);
    List<Nv121Export.VL> exportLayers(Nv122LvR.St s, int W, int H) { return null; }
    /** 1.23 vt: export frame of a built-in template (export thread). */
    Nv121Export.Frame exportTpl(Nv122LvR.St s, List<Nv122.Clip> cl, int W, int H, long len, Nv121Audio.Pcm pcm, AtomicBoolean cx) { return null; }
    // 1.22 vc31 task 5: per-layer animation section (targets come from each project type)
    Nv131Anim.Ui anUi;
    volatile List<Nv122.Clip> exportClips = new ArrayList<Nv122.Clip>();
    List<Nv131Anim.Target> animTargets() { return new ArrayList<Nv131Anim.Target>(); }
    void refreshAnim() { if (anUi != null) anUi.setTargets(animTargets()); }
    void addPreviewChildren(FrameLayout f) {}
    void onFrameLayout() {}
    void onPlayStateChanged() {}
    void releaseExtra() {}
    String exportName() { return title(); }
    int[] ratios() { return Nv122LvR.St.ORDER; }
    boolean allowSameSong() { return true; }

    // ------------------------------------------------------------------ UI
    // 1.01 vc38 task 3: CapCut-mini layout (Nv138Ed shell). The old single scroll column is split into tool panels;
    // every old control is built exactly once into its panel (see NOTES-138-editor.md, control-mapping table).
    Nv138Ed sh;
    Nv138Ed.Tool tEdit, tAudio, tText, tFx, tOverlay, tLyric, tTpl;
    Nv138EdTl tl;
    FrameLayout wrap;
    LinearLayout fxTpl, fxOld, ovTpl, bgBox;   // 1.23 vt
    LinearLayout audioBox;
    int selClip = -1;
    /** Time under the timeline playhead while not playing (-1 = default still frame). */
    long scrubT = -1;

    void show() {
        d = new Dialog(a, th.dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        sh = new Nv138Ed(a, th, ui, new Nv138Ed.Host() {
            public void onClose() { askExit(); }
            public void onExport() { export(); }
            public void onPlay() { if (playing || preparing) stopPreview(); else startPreview(); }
            public void onUndo() { doUndo(); }
            public void onRedo() { doRedo(); }
            public void onTouchEnd() { dirty(); }
            public void onToolOpened(int i) { if (tl != null) tl.invalidate(); }
        });
        tEdit = sh.tool("ed138_t_edit", Nv138Ed.I_EDIT);
        tAudio = sh.tool("ed138_t_audio", Nv138Ed.I_AUDIO);
        tText = sh.tool("ed138_t_text", Nv138Ed.I_TEXT);
        tFx = sh.tool("ed138_t_fx", Nv138Ed.I_FX);
        tOverlay = sh.tool("ed138_t_overlay", Nv138Ed.I_OVERLAY);
        tLyric = sh.tool("ed138_t_lyric", Nv138Ed.I_LYRIC);
        tTpl = sh.tool("ed138_t_tpl", Nv138Ed.I_TPL);

        // preview (unchanged drawing: under / background video / extra children / over)
        wrap = new FrameLayout(a);
        frame = new FrameLayout(a);
        frame.setBackgroundColor(0xFF000000);
        frame.setClipChildren(true);
        under = new View(a) {
            @Override protected void onDraw(Canvas c) {
                int W = getWidth(), H = getHeight();
                if (W <= 0 || H <= 0) return;
                try { if (st.bg != Nv122LvR.BG_VIDEO) drawUnder(c, W, H, nowT()); } catch (Throwable e) { Log.w(TAG, "under", e); }
                // r7-perf: with a built-in template on, under paints nothing (template paints the whole
                // frame in over) — don't invalidate an empty full-screen view every frame. Switching the
                // template off goes through redraw(), which invalidates under once and re-arms this.
                if (playing && !st.tp.on()) postInvalidateOnAnimation();
            }
        };
        frame.addView(under, new FrameLayout.LayoutParams(-1, -1));
        bgTv = new TextureView(a);
        bgTv.setVisibility(View.GONE);
        frame.addView(bgTv, new FrameLayout.LayoutParams(-1, -1));
        addPreviewChildren(frame);
        over = new View(a) {
            @Override protected void onDraw(Canvas c) {
                int W = getWidth(), H = getHeight();
                if (W <= 0 || H <= 0) return;
                try { drawOver(c, W, H, nowT()); } catch (Throwable e) { Log.w(TAG, "over", e); }
                if (playing) postInvalidateOnAnimation();
            }
            @Override public boolean onTouchEvent(android.view.MotionEvent e) { return touchOver(this, e); }
        };
        frame.addView(over, new FrameLayout.LayoutParams(-1, -1));
        Nv156FxPv.attach(this);   // r5-fx: preview of the new whole-frame effects (overlay, GONE while all are off)
        wrap.addView(frame, new FrameLayout.LayoutParams(10, 10, Gravity.CENTER));
        status = Nv120.tv(a, "", 12, 0xFFFFFFFF, false);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(12), dp(4), dp(12), dp(4));
        status.setBackground(Nv120.box(0x99000000, dp(12), 0, 0));
        FrameLayout.LayoutParams stl = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL); stl.bottomMargin = dp(6);
        wrap.addView(status, stl);
        wrap.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                if (r - l != or - ol || b - t != ob - ot) v.post(new Runnable() { public void run() { layoutFrame(); } });
            }
        });

        // timeline
        tl = new Nv138EdTl(a, th, new Nv138EdTl.Host() {
            public List<Nv122.Clip> clips() { return clips; }
            public long span() { return playLen(); }
            public long now() { return nowT(); }
            public boolean playing() { return playing; }
            public void scrub(long t) { scrubT = t; redrawOnly(); sh.setTime(timeText(t)); }
            public void tapClip(int i) { selClip = i; tl.invalidate(); View v = i >= 0 && i < clipBox.getChildCount() ? clipBox.getChildAt(i) : null; sh.openAt(tEdit, v); }
            public void tapAdd() { addClip(); }
            public void tapAudio(int i) { View v = i >= 0 && audioBox != null && i < audioBox.getChildCount() ? audioBox.getChildAt(i) : null; sh.openAt(tAudio, v); }
            public void tapText() { sh.open(tText); }
            public void tapOverlay() { sh.open(tOverlay); }
            public String[] texts() { return textLabels(); }
            public String[] overlays() { return overlayLabels(); }
            public int selected() { return selClip; }
        });

        // ---- Edit: song moments / songs + video size
        LinearLayout ed = tEdit.panel;
        ed.addView(ui.head(t(clipsKey())));
        totalLbl = Nv120.tv(a, "", 13, th.fg, true);
        ed.addView(totalLbl);
        clipBox = new LinearLayout(a);
        clipBox.setOrientation(LinearLayout.VERTICAL);
        ed.addView(clipBox, new LinearLayout.LayoutParams(-1, -2));
        TextView add = ui.button(t(addKey()), false);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, dp(46)); al.topMargin = dp(10);
        ed.addView(add, al);
        add.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { addClip(); } });
        ed.addView(ui.head(t("pj122_ratio")));
        ratioRow = ui.row(ed);

        // ---- Audio: Gaya suara + instrumental (Trimmer 2 / AI) per part, crossfade
        audioBox = new LinearLayout(a);
        audioBox.setOrientation(LinearLayout.VERTICAL);
        tAudio.panel.addView(audioBox, new LinearLayout.LayoutParams(-1, -2));
        tAudio.panel.addView(Nv138Style.buildCrossfadeControl(ui, st, new Runnable() { public void run() { timelineChanged(); dirty(); } }));   // worker sin
        tAudio.panel.addView(Nv158Aud.buildSmart(ui, st, new Runnable() { public void run() { timelineChanged(); dirty(); } }));   // r7-aud: Smart Auto Mix under Crossfade

        // ---- Overlay: background first (bottom-most layer), the project type adds its layers
        LinearLayout ovp = tOverlay.panel;
        // 1.23 vt: template media slots (ovTpl) first; the background section (bgBox) is hidden while a built-in template is on
        ovTpl = new LinearLayout(a); ovTpl.setOrientation(LinearLayout.VERTICAL);
        ovp.addView(ovTpl, new LinearLayout.LayoutParams(-1, -2));
        bgBox = new LinearLayout(a); bgBox.setOrientation(LinearLayout.VERTICAL);
        ovp.addView(bgBox, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout ov = bgBox;
        ov.addView(ui.head(t("pj122_bg_title")));
        bgRow = ui.row(ov);
        bgExtra = new LinearLayout(a);
        bgExtra.setOrientation(LinearLayout.VERTICAL);
        ov.addView(bgExtra, new LinearLayout.LayoutParams(-1, -2));

        controls();

        // ---- Efek: effects, Gulir Spotify, animations
        // 1.23 vt: built-in template effects (fxTpl) first; the Standar / Gaya Spotify effects live in fxOld (hidden for templates)
        fxTpl = new LinearLayout(a); fxTpl.setOrientation(LinearLayout.VERTICAL);
        tFx.panel.addView(fxTpl, new LinearLayout.LayoutParams(-1, -2));
        fxOld = new LinearLayout(a); fxOld.setOrientation(LinearLayout.VERTICAL);
        tFx.panel.addView(fxOld, new LinearLayout.LayoutParams(-1, -2));
        Nv122Fx.section(ui, fxOld, st.fx, true, new Runnable()   /* 1.22 vc30 task 6: water in both project types */ { public void run() { redraw(); } });
        fxOld.addView(Nv138Style.buildGulirControl(ui, st, new Runnable() { public void run() { redraw(); } }));   // worker sin: Gulir Spotify
        anUi = new Nv131Anim.Ui(ui, new Runnable() { public void run() { redraw(); } });
        anUi.attach(fxOld);

        // ---- Template: Galeri Template (server) at the end of the Template panel
        Nv138Gal.entry(this, tTpl.panel);

        View root = sh.build(title(), wrap, tracksView(), true);   // r5-vid: tracksView() = tl unless the type adds a strip
        d.setContentView(root);
        ui.fullWindow(d);
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface x) { cleanup(); } });
        // 1.22 vc32 task 9: system back asks Simpan / Batalkan proyek / Lanjut edit (1.01: closes fullscreen / panel first)
        // r5-ed: key listener (Android <= 12) + OnBackInvokedCallback (Android 13+, gesture Back) -> same order + question as X
        Nv156EdBack.install(d, new Runnable() { public void run() { if (!sh.back()) askExit(); } });   // r5-ed
        bgTv.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int h) { startBgVideo(); }
            public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) { fitBg(); }
            public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { releaseBg(); return true; }
            public void onSurfaceTextureUpdated(SurfaceTexture s) {}
        });
        rebuildAll();
        layoutFrame();
        d.show();
        sh.setTime(timeText(nowT()));
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() { baseline(); } }, 300);
        if (clips.isEmpty()) addClip();
    }

    /** Project-type controls into the panels tText / tLyric / tTpl / tOverlay (replaces the old controls(col)). */
    abstract void controls();

    /** Template-from-gallery: parts still waiting for a song (Nv138EdTpl). */
    boolean tplPending() { return tplParts != null && !tplParts.isEmpty(); }
    List<org.json.JSONObject> tplParts;

    String timeText(long t) { return Nv138EdTl.mmss(t) + " / " + Nv138EdTl.mmss(playLen()); }

    /** Labels of the text track (overridden by the project type). */
    String[] textLabels() { return new String[0]; }
    /** Labels of the overlay track: background + layers. */
    String[] overlayLabels() {
        List<String> o = new ArrayList<String>();
        if (st.bg == Nv122LvR.BG_PHOTO) o.add(t("pj122_bg_title") + " · " + t("lv121_bg_photo"));
        else if (st.bg == Nv122LvR.BG_VIDEO) o.add(t("pj122_bg_title") + " · " + t("lv121_bg_video"));
        else if (st.bg == Nv122LvR.BG_COLOR) o.add(t("pj122_bg_title") + " · " + t("pj122_bg_color"));
        else o.add(t("pj122_bg_title") + " · " + t("pj122_bg_dark"));
        return o.toArray(new String[0]);
    }

    // ------------------------------------------------------------------ 1.01 vc38: undo / redo (snapshot of the project state JSON, cap 50)
    final Nv138Ed.Undo undo = new Nv138Ed.Undo(50);
    boolean applying;
    final java.util.IdentityHashMap<Nv122.Clip, Integer> clipIds = new java.util.IdentityHashMap<Nv122.Clip, Integer>();
    final Map<Integer, Nv122.Clip> clipPool = new HashMap<Integer, Nv122.Clip>();
    final Map<Integer, Nv122LvR.Layer> layerPool = new HashMap<Integer, Nv122LvR.Layer>();
    final Map<String, Bitmap> bgPool = new HashMap<String, Bitmap>();
    int nextClipId = 1;
    final Runnable ck = new Runnable() { public void run() { checkpoint(); } };

    /** Something may have changed: take a snapshot a moment later (a drag = one step). */
    void dirty() {
        if (applying || closed) return;
        NvUtil.MAIN.removeCallbacks(ck);
        NvUtil.MAIN.postDelayed(ck, 350);
        pendingCk = true;
    }
    boolean pendingCk;

    String snap() throws Exception {
        org.json.JSONObject j = projState();
        org.json.JSONArray cs = j.optJSONArray("clips");
        for (int i = 0; i < clips.size(); i++) {
            Nv122.Clip c = clips.get(i);
            Integer id = clipIds.get(c);
            if (id == null) { id = nextClipId++; clipIds.put(c, id); }
            clipPool.put(id, c);
            if (cs != null && i < cs.length()) cs.getJSONObject(i).put("_uid", id.intValue());
        }
        for (Nv122LvR.Layer l : st.layers) layerPool.put(l.seed, l);
        if (st.bgPhoto != null && st.bgUri != null) bgPool.put(st.bgUri.toString(), st.bgPhoto);
        return j.toString();
    }

    void baseline() { try { String s = snap(); undo.baseline(s); Nv156EdBack.baseline(this, s, undo.canU()); /* r5-ed */ } catch (Throwable e) { Log.w(TAG, "undo base", e); } refreshUndo(); }

    void checkpoint() {
        pendingCk = false;
        if (applying || closed || d == null) return;
        try { undo.commit(snap()); } catch (Throwable e) { Log.w(TAG, "undo snap", e); }
        refreshUndo();
    }

    void refreshUndo() { if (sh != null) sh.setUndo(undo.canU(), undo.canR()); }

    void doUndo() {
        NvUtil.MAIN.removeCallbacks(ck);
        checkpoint();   // a change made just now becomes its own step first
        String s = undo.undo();
        if (s == null) { NvUtil.toast(t("ed138_nothing_undo")); return; }
        applySnap(s);
    }

    void doRedo() {
        NvUtil.MAIN.removeCallbacks(ck);
        checkpoint();
        String s = undo.redo();
        if (s == null) { NvUtil.toast(t("ed138_nothing_redo")); return; }
        applySnap(s);
    }

    static final java.util.Set<String> SKIP_U = new java.util.HashSet<String>(java.util.Arrays.asList("bgPhoto", "bmp", "orig", "mask", "cloud", "vbg", "open", "layers"));

    /** Puts a snapshot back in place: the same clip / layer objects are reused (audio, lyrics, bitmaps stay loaded). */
    void applySnap(String s) {
        applying = true;
        try {
            if (playing || preparing) stopPreview();
            org.json.JSONObject j = new org.json.JSONObject(s);
            Uri oldVid = st.bg == Nv122LvR.BG_VIDEO ? st.bgVideo : null;
            int oldRatio = st.ratio;
            Nv132Json.from(j, st, SKIP_U);
            // layers
            List<Nv122LvR.Layer> nl = new ArrayList<Nv122LvR.Layer>();
            org.json.JSONArray la = j.optJSONArray("layers");
            if (la != null) for (int i = 0; i < la.length(); i++) {
                org.json.JSONObject o = la.getJSONObject(i);
                Nv122LvR.Layer l = layerPool.get(o.optInt("seed", -1));
                if (l == null) { l = new Nv122LvR.Layer(); }
                Nv132Json.from(o, l, SKIP);
                if (l.bmp == null && !l.video) { l.bmp = Nv131Poster.placeholder(); l.iw = l.bmp.getWidth(); l.ih = l.bmp.getHeight(); }
                nl.add(l);
            }
            List<Nv122LvR.Layer> gone = new ArrayList<Nv122LvR.Layer>(st.layers);
            gone.removeAll(nl);
            st.layers.clear(); st.layers.addAll(nl);
            undoLayers(gone);
            // background
            if (st.bg == Nv122LvR.BG_PHOTO) {
                Bitmap b = st.bgUri == null ? null : bgPool.get(st.bgUri.toString());
                st.bgPhoto = b != null ? b : Nv131Poster.placeholder();
            } else st.bgPhoto = null;
            Uri newVid = st.bg == Nv122LvR.BG_VIDEO ? st.bgVideo : null;
            if (newVid == null) { releaseBg(); bgTv.setVisibility(View.GONE); }
            else if (!newVid.equals(oldVid)) { releaseBg(); if (bgTv.getVisibility() == View.VISIBLE && bgTv.isAvailable()) startBgVideo(); else bgTv.setVisibility(View.VISIBLE); }
            // clips
            List<Nv122.Clip> nc = new ArrayList<Nv122.Clip>();
            org.json.JSONArray cs = j.optJSONArray("clips");
            if (cs != null) for (int i = 0; i < cs.length(); i++) {
                org.json.JSONObject o = cs.getJSONObject(i);
                Nv122.Clip c = clipPool.get(o.optInt("_uid", -1));
                if (c == null) continue;
                c.start = o.optLong("start", c.start); c.len = o.optLong("len", c.len); c.userStart = true;
                Nv132Json.from(o.optJSONObject("snd"), c.snd, SKIP);
                clampSong297(c);   // 297: maks 5 menit per lagu juga sesudah undo/redo
                org.json.JSONObject b = o.optJSONObject("bed");
                if (b != null) { c.bed.on = b.optBoolean("on"); c.bed.len = b.optLong("len"); c.bed.mode = b.optInt("mode"); c.bed.vol = b.optInt("vol", 80); c.bed.fade = b.optBoolean("fade", true); }
                if (c.bed.on && c.bed.audio == null && !c.bed.busy) try { Nv122Snd.loadBed(this, c); } catch (Throwable ignored) {}
                Nv158Aud.ensure(this, c);   // r7-aud
                tpGet(c, o);   // 1.23 vt
                nc.add(c);
            }
            clips.clear(); clips.addAll(nc);
            if (selClip >= clips.size()) selClip = -1;
            extraRestore(j);
            mixCache = null;
            applyVideoVolumes();
            rebuildAll();
            if (oldRatio != st.ratio) layoutFrame();
            if (tl != null) tl.invalidate();
        } catch (Throwable e) { Log.w(TAG, "undo apply", e); }
        finally { applying = false; }
        refreshUndo();
    }

    // r5-vid: hooks for the merged Video editor's own timed layers (Nv122Lv -> Nv156Vid); defaults = unchanged behaviour
    View tracksView() { return tl; }
    Nv121Audio.Pcm withOverlays(Context ac, Nv121Audio.Pcm p, AtomicBoolean cx) throws Exception { return p; }
    void exportDone() {}

    /** Video lirik: preview views of layers that came back / went away. */
    void undoLayers(List<Nv122LvR.Layer> gone) {}
    /** Extra per-type state saved with the project / undo snapshot (merged Video: look). */
    void extraState(org.json.JSONObject j) throws Exception {}
    void extraRestore(org.json.JSONObject j) throws Exception {}

    /** 1.23 C24 (vt): Profil per-part fields of a clip in the project JSON ("tpn" name, "tpc" caption, "tpa" avatar Uri, "tpv" clip). */
    static void tpPut(Nv122.Clip c, org.json.JSONObject o) throws Exception {
        if (c.tpName != null && c.tpName.length() > 0) o.put("tpn", c.tpName);
        if (c.tpCap != null && c.tpCap.length() > 0) o.put("tpc", c.tpCap);
        if (c.tpAv != null && c.tpAv.u != null) { o.put("tpa", c.tpAv.u.toString()); o.put("tpv", c.tpAv.video); }
        if (!c.tpCode.isEmpty()) { org.json.JSONObject k = new org.json.JSONObject(); for (Map.Entry<Long, String> e : c.tpCode.entrySet()) k.put(String.valueOf(e.getKey()), e.getValue()); o.put("tpk", k); }
    }
    static void tpGet(Nv122.Clip c, org.json.JSONObject o) {
        c.tpName = o.optString("tpn", "");
        c.tpCap = o.optString("tpc", "");
        String u = o.optString("tpa", "");
        c.tpAv = u.length() > 0 ? new Nv152VtMed(Uri.parse(u), o.optBoolean("tpv")) : null;
        java.util.Map<Long, String> m = new java.util.HashMap<Long, String>();
        org.json.JSONObject k = o.optJSONObject("tpk");
        if (k != null) { org.json.JSONArray n = k.names(); if (n != null) for (int i = 0; i < n.length(); i++) try { m.put(Long.parseLong(n.getString(i)), k.optString(n.getString(i))); } catch (Throwable ignored) {} }
        if (!m.equals(c.tpCode)) { c.tpCode.clear(); c.tpCode.putAll(m); c.tpCodeV++; }
    }

    void redrawOnly() { if (under != null) under.invalidate(); if (over != null) over.invalidate(); }

    void rebuildAll() {
        rebuildClips();
        rebuildBg();
        rebuildRatio();
        rebuildControls();
        refreshAnim();
        redraw();
    }

    void rebuildControls() {}

    void redraw() {
        if (under != null) under.invalidate();
        if (over != null) over.invalidate();
        if (tl != null) tl.invalidate();
        dirty();   // 1.01 vc38: every change ends in redraw() -> undo checkpoint (debounced)
    }

    // ------------------------------------------------------------------ frame size
    void layoutFrame() {
        // 1.01 vc38: the preview fills the free space of the editor shell (also in fullscreen preview)
        int h = (wrap != null && wrap.getHeight() > 0 ? wrap.getHeight() : ui.previewH()) - dp(12);
        int maxW = (wrap != null && wrap.getWidth() > 0 ? wrap.getWidth() : a.getResources().getDisplayMetrics().widthPixels) - dp(24);
        float ar = st.W() / (float) st.H();
        int w = Math.round(h * ar);
        if (w > maxW) { w = maxW; h = Math.round(w / ar); }
        frame.setLayoutParams(new FrameLayout.LayoutParams(w, h, Gravity.CENTER));
        frame.post(new Runnable() { public void run() { fitBg(); onFrameLayout(); redraw(); } });
    }

    void rebuildRatio() {
        ratioRow.removeAllViews();
        String[] n = Nv122LvR.St.RN;
        for (final int r : ratios()) {
            ui.chip(ratioRow, n[r], st.ratio == r, new View.OnClickListener() { public void onClick(View v) {
                st.ratio = r; rebuildRatio(); layoutFrame();
            }});
        }
    }

    // ------------------------------------------------------------------ background
    int[] bgColors() { return new int[]{th.acc | 0xFF000000, 0xFF1A1030, 0xFF0D2A2A, 0xFF2A0D1C, 0xFF102040, 0xFF3A2A10, 0xFFF5EFE6}; }

    void rebuildBg() {
        bgRow.removeAllViews();
        if (st.bg == Nv122LvR.BG_BLACK) st.bg = Nv122LvR.BG_DARK;   // 1.22b: "Hitam" removed (same as Gelap)
        String[] n = {t("pj122_bg_dark"), t("pj122_bg_color"), t("lv121_bg_photo"), t("lv121_bg_video")};
        int[] ids = {Nv122LvR.BG_DARK, Nv122LvR.BG_COLOR, Nv122LvR.BG_PHOTO, Nv122LvR.BG_VIDEO};
        for (int j = 0; j < n.length; j++) {
            final int k = ids[j];
            ui.chip(bgRow, n[j], st.bg == k, new View.OnClickListener() { public void onClick(View v) { pickBg(k); } });
        }
        bgExtra.removeAllViews();
        if (st.bg == Nv122LvR.BG_COLOR) {
            LinearLayout r = ui.row(bgExtra);
            ui.swatches(r, bgColors(), st.bgColor, new Nv120List.Cb<Integer>() { public void on(Integer c) { st.bgColor = c; rebuildBg(); redraw(); } });
            bgExtra.addView(ui.note(t("pj122_custom_c")));
            ui.customColor(bgExtra, st.bgColor, new Nv120List.Cb<Integer>() { public void on(Integer c) { st.bgColor = c; redraw(); } });
        }
        if (st.bg == Nv122LvR.BG_VIDEO && st.bgVideo != null) videoSoundRow(bgExtra, st.bgMute, st.bgVol, new Nv120List.Cb<Boolean>() { public void on(Boolean m) {
            st.bgMute = m; applyBgVolume(); rebuildBg();
        }}, new Nv120List.Cb<Integer>() { public void on(Integer v) { st.bgVol = v; applyBgVolume(); } });
    }

    void pickBg(int k) {
        if (k <= Nv122LvR.BG_COLOR) {
            st.bg = k; st.bgPhoto = null; st.bgVideo = null; releaseBg(); bgTv.setVisibility(View.GONE);
            rebuildBg(); redraw(); return;
        }
        final boolean vid = k == Nv122LvR.BG_VIDEO;
        Nv121Pick.pick(a, vid ? "video/*" : "image/*", new Nv120List.Cb<Uri>() { public void on(final Uri u) {
            if (!vid) {
                new Thread(new Runnable() { public void run() {
                    final Bitmap b = Nv122Ui.loadPhoto(a, u, 1920);
                    NvUtil.MAIN.post(new Runnable() { public void run() {
                        if (closed) return;
                        if (b == null) { NvUtil.toast(t("lv121_pick_fail")); return; }
                        st.bgPhoto = b; st.bgUri = u; st.bgVideo = null; st.bg = Nv122LvR.BG_PHOTO; releaseBg(); bgTv.setVisibility(View.GONE);
                        rebuildBg(); redraw();
                    }});
                }}, "nv122-bgp").start();
            } else {
                {   // 1.22 vc30: no "Bisukan suara video?" prompt; starts muted, chip "Bisukan suara video" toggles
                    if (closed) return;
                    st.bgMute = true; st.bgVol = 100;
                    st.bgVideo = u; st.bgPhoto = null; st.bg = Nv122LvR.BG_VIDEO;
                    releaseBg();
                    if (bgTv.getVisibility() == View.VISIBLE && bgTv.isAvailable()) startBgVideo(); else bgTv.setVisibility(View.VISIBLE);
                    rebuildBg(); redraw();
                }
            }
        }});
    }

    /** 1.23 vt: false while a built-in template draws the whole picture (no background video / its sound). */
    boolean bgAllowed() { return true; }

    void startBgVideo() {
        if (st.bgVideo == null || !bgTv.isAvailable() || !bgAllowed()) return;
        releaseBg();
        try {
            bgMp = new MediaPlayer();
            bgMp.setDataSource(a, st.bgVideo);
            bgMp.setSurface(new Surface(bgTv.getSurfaceTexture()));
            applyBgVolume();
            bgMp.setLooping(true);
            bgMp.setOnVideoSizeChangedListener(new MediaPlayer.OnVideoSizeChangedListener() { public void onVideoSizeChanged(MediaPlayer m, int w, int h) { fitBg(); } });
            bgMp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() { public void onPrepared(MediaPlayer m) { fitBg(); m.start(); } });
            bgMp.setOnErrorListener(new MediaPlayer.OnErrorListener() { public boolean onError(MediaPlayer m, int x, int y) { NvUtil.toast(t("pj122_video_bg_fail")); return true; } });
            bgMp.prepareAsync();
        } catch (Throwable e) { Log.w(TAG, "bg video", e); NvUtil.toast(t("pj122_video_bg_fail")); releaseBg(); }
    }

    /** 1.22c task 4+5: the background video's own sound plays only during the preview, when not muted. */
    void applyBgVolume() {
        try { if (bgMp != null) { float v = playing && !st.bgMute ? st.bgVol / 100f : 0f; bgMp.setVolume(v, v); } } catch (Throwable ignored) {}
    }

    void applyVideoVolumes() { applyBgVolume(); }

    List<Nv122Snd.VA> videoAudio(Nv122LvR.St s) {
        List<Nv122Snd.VA> o = new ArrayList<Nv122Snd.VA>();
        if (s.bg == Nv122LvR.BG_VIDEO && s.bgVideo != null && !s.bgMute && s.bgVol > 0 && !s.tp.on()) o.add(new Nv122Snd.VA(s.bgVideo, s.bgVol));
        return o;
    }

    void fitBg() {
        try {
            if (bgMp == null || bgTv == null) return;
            float vw = bgMp.getVideoWidth(), vh = bgMp.getVideoHeight(), w = bgTv.getWidth(), h = bgTv.getHeight();
            if (vw <= 0 || vh <= 0 || w <= 0 || h <= 0) return;
            float s = Math.max(w / vw, h / vh);
            android.graphics.Matrix m = new android.graphics.Matrix();
            m.setScale(vw * s / w, vh * s / h, w / 2, h / 2);
            bgTv.setTransform(m);
        } catch (Throwable ignored) {}
    }

    void releaseBg() {
        try { if (bgMp != null) bgMp.stop(); } catch (Throwable ignored) {}
        try { if (bgMp != null) bgMp.release(); } catch (Throwable ignored) {}
        bgMp = null;
    }

    /** 1.22c task 4+5: "Bisukan suara video" + "Volume suara asli video" (only when not muted). */
    void videoSoundRow(LinearLayout col, boolean mute, int vol, final Nv120List.Cb<Boolean> onMute, final Nv120List.Cb<Integer> onVol) {
        final boolean m = mute;
        LinearLayout r = ui.row(col);
        ui.chip(r, (m ? "\u2713 " : "") + t("vd122_muted"), m, new View.OnClickListener() { public void onClick(View v) { onMute.on(!m); } });
        if (m) return;
        final TextView l = ui.note(f("vd122_vol", vol));
        col.addView(l);
        col.addView(ui.seek(vol, new Nv120List.Cb<Integer>() { public void on(Integer v) { l.setText(f("vd122_vol", v)); onVol.on(v); } }),
                new LinearLayout.LayoutParams(-1, dp(36)));
    }

    // ------------------------------------------------------------------ song moments
    long contribution(int i) { return clips.get(i).len - (i > 0 ? Nv122.XF : 0); }

    /** 297 (Nova): jepit satu bagian ke maks 5 menit di video (tempo ikut dihitung). true = dipotong. */
    boolean clampSong297(Nv122.Clip c) {
        boolean cut = Nv297ProjPure.segCapped(c.len, c.snd.speed());
        if (cut) c.len = Nv297ProjPure.clampSegLen(c.len, c.snd.speed());
        return cut;
    }

    void addClip() {
        if (clips.size() >= maxClips()) { NvUtil.toast(f("pj122_max_songs", maxClips())); return; }
        long left = maxTotal() - Nv122.total(clips) + (clips.isEmpty() ? 0 : Nv122.XF);
        if (!clips.isEmpty() && left - Nv122.XF < minLen()) { NvUtil.toast(f("pj122_full", Nv122Ui.mmss(maxTotal()))); return; }
        List<Nv122.Song> here = new ArrayList<Nv122.Song>();
        if (allowSameSong()) for (Nv122.Clip c : clips) { boolean dup = false; for (Nv122.Song s : here) if (s.id.equals(c.s.id)) dup = true; if (!dup) here.add(c.s); }
        final boolean tplPick = tplPending();
        Nv122.pickSong(a, here, new Nv120List.Cb<Nv122.Song>() { public void on(Nv122.Song s) {
          try {
            if (closed) return;
            if (!allowSameSong()) for (Nv122.Clip o : clips) if (o.s.id.equals(s.id)) { NvUtil.toast(t("pj122_dup")); return; }
            Nv122.Clip c = new Nv122.Clip(s, defLen());
            Nv138EdTpl.fillPart(Nv122Ed.this, c);   // 1.01 vc38: Galeri Template part (length / Gaya suara / Trimmer 2)
            // reuse audio / lyrics of the same song already in the project
            for (Nv122.Clip o : clips) if (o.s.id.equals(s.id)) {
                c.audio = o.audio; c.wave = o.wave; c.L = o.L; c.cover = o.cover; c.ready = o.ready; c.lyrDone = o.lyrDone;
                Nv157Lyr.copy(o, c);   // r6-lyr: same lyrics -> same Lyrics source
                if (o.ready) { c.start = Math.min(o.start + o.len, Math.max(0, c.durMs() - c.len)); c.userStart = true; }
                break;
            }
            boolean songCut297 = clampSong297(c);   // 297: bagian template/lagu maks 5 menit di video
            clips.add(c);
            long over = Nv122.total(clips) - maxTotal();
            if (over > 0) {
                long nl = c.len - Math.round(over * c.snd.speed());
                if (nl < segLim.min(c)) { clips.remove(c); NvUtil.toast(f("pj122_full", Nv122Ui.mmss(maxTotal()))); return; }
                c.len = nl; NvUtil.toast(f("pj122_reduced", Nv122Ui.mmss(maxTotal())));
            }
            c.clamp();
            if (songCut297) NvUtil.toast(t("pj297_song_max"));   // 297: jujur, tidak diam-diam memotong
            if (!c.ready) Nv122.load(a.getApplicationContext(), c, cancel, new Nv122.Changed() { public void on() { clipChanged(); } });
            mixCache = null;
            rebuildClips(); rebuildControls(); redraw();
            // r30 task 3: picking a song for a template always says what happened next
            if (tplPick) {
                if (tplPending()) NvUtil.toast(Nv138EdTpl.pendingText(Nv122Ed.this));
                else NvUtil.toast(t("imp186_ready"));
            }
          } catch (Throwable x) {
            android.util.Log.w("Nv122Ed", "186 pick song", x);
            NvUtil.toast(t("imp186_pick_fail"));   // never silent nothing
          }
        }});
    }

    void setLen(Nv122.Clip c, long ms) {
        long old = c.len;
        c.len = ms;
        if (clampSong297(c)) NvUtil.toast(t("pj297_song_max"));   // 297: maks 5 menit per lagu
        c.clamp();
        long over = Nv122.total(clips) - maxTotal();
        if (over > 0) {
            long nl = c.len - over;
            if (nl < minLen()) { c.len = old; NvUtil.toast(f("pj122_full", Nv122Ui.mmss(maxTotal()))); rebuildClips(); return; }
            c.len = nl; c.clamp();
            NvUtil.toast(f("pj122_reduced", Nv122Ui.mmss(maxTotal())));
        }
        timelineChanged();
        rebuildClips();
    }

    /** 1.22c task 7: Gaya suara changed — keep the part within 5 s – 5 min in the video (297) and the total within the limit. */
    void soundChanged(Nv122.Clip c) {
        int d = c.durMs();
        long mn = segLim.min(c), mx = segLim.max(c);
        if (d > 0) { mn = Math.min(mn, d); mx = Math.min(mx, d); }
        if (c.len > mx) c.len = Math.max(mn, mx);
        if (c.len < mn) c.len = mn;
        c.clamp();
        fitBed(c);
        View w = clipWave.get(c); if (w != null) w.invalidate();
        timelineChanged();
    }

    /** 1.22c task 8+9: Trimmer 2 covers the sung part, stays inside the song and inside the total limit. */
    void fitBed(Nv122.Clip c) {
        Nv122Snd.Bed b = c.bed;
        int i = clips.indexOf(c);
        int d = c.durMs();
        long mx = d > 0 ? d - c.start : Long.MAX_VALUE / 4;
        if (i >= 0) mx = Math.min(mx, Math.round((maxTotal() - Nv122.offset(clips, i)) * c.snd.speed()));
        long mn = Math.min(c.len + 2000, Math.max(c.len, mx));
        if (b.len > mx) b.len = mx;
        if (b.len < mn) b.len = mn;
        Runnable r = bedRefresh.get(c); if (r != null) r.run();
    }

    /** 1.22 vc32 task 3: the moment was set from the lyric lines (same follow-up as dragging the trimmer). */
    void momentChanged(Nv122.Clip c) {
        c.clamp();
        fitBed(c);
        View w = clipWave.get(c); if (w != null) w.invalidate();
        timelineChanged();
    }

    long playLen() { return Math.min(maxTotal(), Nv122.span(clips)); }

    void timelineChanged() {
        mixCache = null;
        if (playing || preparing) stopPreview();
        updateLabels();
        redraw();
    }

    /** Called (on the main thread) while songs load. Rebuilds only when a clip's state changed. */
    void clipChanged() {
        boolean rebuild = false;
        for (Nv122.Clip c : clips) {
            String s = (c.ready ? "r" : "") + (c.failed ? "f" : "") + (c.lyrDone ? "l" : "");
            if (!s.equals(clipState.get(c))) { clipState.put(c, s); rebuild = true; }
            View w = clipWave.get(c);
            if (w != null) w.invalidate();
        }
        if (rebuild) { rebuildClips(); rebuildControls(); }
        updateLabels();
        redrawOnly();
        if (tl != null) tl.invalidate();
        // 1.01 vc38: song loading (auto start on the densest lyrics) is not a user edit -> new undo base, unless an edit is pending
        if (!pendingCk && !applying && d != null && sh != null) { NvUtil.MAIN.removeCallbacks(rebase); NvUtil.MAIN.postDelayed(rebase, 600); }
    }
    final Runnable rebase = new Runnable() { public void run() { if (!pendingCk && !applying && !closed) baseline(); } };

    String lyrState(Nv122.Clip c) {
        if (!c.lyrDone) return t("lv121_lyr_wait");
        Nv121Lrc.Lyrics L = c.L;
        if (L == null || L.empty()) return t("lv121_lyr_none");
        if (L.estimated) return t("lv121_lyr_est");
        if (L.word) return t("lv121_lyr_word");
        return t("lv121_lyr_sync");
    }

    void rebuildClips() {
        clipBox.removeAllViews();
        if (audioBox != null) audioBox.removeAllViews();
        clipLbl.clear(); clipWave.clear(); bedRefresh.clear(); lyrRefresh.clear();
        if (audioBox != null && clips.isEmpty()) audioBox.addView(ui.note(t("pj122_need_song")));
        for (int i = 0; i < clips.size(); i++) {
            final Nv122.Clip c = clips.get(i);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(12), dp(10), dp(12), dp(10));
            box.setBackground(Nv120.box(th.card, dp(16), th.line, 1));
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(8);
            clipBox.addView(box, bl);
            LinearLayout top = new LinearLayout(a);
            top.setGravity(Gravity.CENTER_VERTICAL);
            TextView n = Nv120.one(a, (i + 1) + ".  " + (c.s.title == null ? c.s.id : c.s.title), 15, Nv120.on(th.card), true);
            top.addView(n, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView rm = Nv120.tv(a, t("pj122_remove"), 13, Nv120.on2(th.card), true);
            rm.setPadding(dp(10), dp(6), dp(4), dp(6));
            rm.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                clips.remove(c); clipState.remove(c); timelineChanged(); rebuildClips(); rebuildControls();
            }});
            top.addView(rm);
            box.addView(top);
            TextView ar = Nv120.one(a, (c.s.artist == null ? "" : c.s.artist) + "  ·  " + lyrState(c), 12, Nv120.on2(th.card), false);
            box.addView(ar);
            if (c.failed) {
                TextView rt = ui.pill(t("pj122_retry"), false);
                rt.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    c.failed = false; c.dlPct = -1;
                    Nv122.load(a.getApplicationContext(), c, cancel, new Nv122.Changed() { public void on() { clipChanged(); } });
                    clipChanged();
                }});
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-2, -2); rl.topMargin = dp(6);
                box.addView(rt, rl);
            }
            Nv122Ui.Wave w = ui.new Wave(c, segLim, new Runnable() { public void run() { fitBed(c); mixCache = null; if (playing || preparing) stopPreview(); updateLabels(); redraw(); } });
            LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(-1, dp(64)); wl.topMargin = dp(8);
            box.addView(w, wl);
            clipWave.put(c, w);
            TextView lbl = Nv120.tv(a, "", 12, Nv120.on(th.card), true);
            lbl.setPadding(0, dp(4), 0, 0);
            box.addView(lbl);
            clipLbl.put(c, lbl);
            box.addView(ui.note(f("pj122_seg_hint", minLen() / 1000, maxSeg() / 1000)));
            try { Runnable lr = Nv132Moment.attach(this, box, c); if (lr != null) lyrRefresh.put(c, lr); }   // 1.22 vc32 task 3: Pilih dari lirik
            catch (Throwable e) { Log.w(TAG, "lyric pick", e); }
            // 1.01 vc38: Gaya suara + Trimmer 2 / instrumental (AI entry) moved to the Audio tool, one card per part
            LinearLayout abox = new LinearLayout(a);
            abox.setOrientation(LinearLayout.VERTICAL);
            abox.setPadding(dp(12), dp(10), dp(12), dp(10));
            abox.setBackground(Nv120.box(th.card, dp(16), th.line, 1));
            LinearLayout.LayoutParams abl = new LinearLayout.LayoutParams(-1, -2); abl.topMargin = dp(8);
            if (audioBox != null) audioBox.addView(abox, abl);
            abox.addView(Nv120.one(a, (i + 1) + ".  " + (c.s.title == null ? c.s.id : c.s.title), 15, Nv120.on(th.card), true));
            Nv122Snd.card(this, abox, c);   // 1.22c: Gaya suara + Trimmer 2
            final int ci = i;
            box.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { selClip = ci; if (tl != null) tl.invalidate(); } });
        }
        if (tl != null) tl.invalidate();
        updateLabels();
    }

    void updateLabels() {
        long tot = playLen();
        if (totalLbl != null) totalLbl.setText(f("pj122_total", Nv122Ui.mmss(tot), Nv122Ui.mmss(maxTotal()), Nv122Ui.mmss(Math.max(0, maxTotal() - tot))));
        for (Map.Entry<Nv122.Clip, TextView> e : clipLbl.entrySet()) {
            Nv122.Clip c = e.getKey();
            e.getValue().setText(t("pj122_len_s") + ": " + f("pj122_seg", Nv122Ui.mmss(c.out()), Nv122Ui.mmss(c.start)));
        }
        for (Runnable r : lyrRefresh.values()) try { r.run(); } catch (Throwable ignored) {}
        if (status != null && !playing && !preparing) {
            if (clips.isEmpty()) status.setText(t("pj122_need_song"));
            else if (!Nv122.allReady(clips)) {
                boolean fail = false; for (Nv122.Clip c : clips) if (c.failed) fail = true;
                status.setText(fail ? t("pj122_song_fail") : t("lv121_audio_wait"));
            } else status.setText(t("pj122_ready"));
            if (tplPending()) status.setText(Nv138EdTpl.pendingText(this));   // 1.01 vc38: template from the gallery
        }
        // 1.01 vc38: status is a small pill on the preview, hidden when there is nothing to say
        if (status != null) {
            CharSequence st0 = status.getText();
            boolean show = st0 != null && st0.length() > 0 && !(st0.toString().equals(t("pj122_ready")) && !tplPending());
            status.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (sh != null && !playing) sh.setTime(timeText(nowT()));
    }

    // ------------------------------------------------------------------ time
    long playStartT;

    long nowT() {
        if (playing) {
            long p = player.pos();
            long tot = playLen();
            if (p >= 0 && tot > 0) {
                if (p >= tot) { restartPlay(); return 0; }
                return p;
            }
        }
        return stillT();
    }

    /** Still frame: the first lyric line of the first moment, fully faded in. */
    long stillT() {
        if (scrubT >= 0) return Math.min(scrubT, Math.max(0, playLen()));   // 1.01 vc38: frame under the timeline playhead
        if (clips.isEmpty()) return 0;
        Nv122.Clip c = clips.get(0);
        Nv121Lrc.Lyrics L = c.L;
        if (L != null && !L.empty()) for (Nv121Lrc.Line ln : L.lines)
            if (ln.t >= c.start && ln.t < c.start + c.len) return Math.round(Math.max(0, Math.min(ln.end - 300, ln.t + 900) - c.start) / c.snd.speed());
        return 900;
    }

    // ------------------------------------------------------------------ preview playback
    String key() {
        StringBuilder b = new StringBuilder();
        for (Nv122.Clip c : clips) b.append(c.s.id).append(':').append(c.start).append(':').append(c.len).append(':').append(c.snd.key()).append(':').append(c.bed.key()).append(';');
        b.append(Nv138Xfade.key(st.xf));   // 1.01 vc38: crossfade changes re-mix the preview
        b.append(Nv158Aud.key(st, clips));   // r7-aud: Smart/vocals-first changes re-mix the preview
        return b.toString();
    }

    void startPreview() {
        if (clips.isEmpty()) { NvUtil.toast(t("pj122_need_song")); return; }
        if (!Nv122.allReady(clips)) { NvUtil.toast(t("pj122_wait_songs")); return; }
        if (!Nv122Snd.bedsReady(clips) || !Nv158Aud.ready(clips)) { NvUtil.toast(t("bd122_wait")); return; }   // r7-aud
        try {
            com.metrolist.music.playback.PlayerConnection p = Nv120.pc();
            if (p != null && p.getPlayerOrNull() != null) p.getPlayerOrNull().pause();
        } catch (Throwable ignored) {}
        final String k = key();
        if (mixCache != null && k.equals(mixKey)) { beginPlay(); return; }
        preparing = true;
        sh.setPlaying(true);
        status.setText(t("pj122_prep")); status.setVisibility(View.VISIBLE);
        final List<Nv122.Clip> snap = new ArrayList<Nv122.Clip>(clips);
        new Thread(new Runnable() { public void run() {
            Nv121Audio.Pcm p = null;
            boolean oom = false;
            try { p = Nv158Aud.mix(snap, maxTotal(), cancel, st); }   // r7-aud: Smart/vocals-first (delegates when off)
            catch (Throwable e) { Log.w(TAG, "mix", e); oom = e instanceof OutOfMemoryError; }   // 300: OOM jujur, bukan crash/pesan koneksi
            final Nv121Audio.Pcm fp = p;
            final boolean foom = oom;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (closed || !preparing) return;
                preparing = false;
                if (fp == null) { NvUtil.toast(t(foom ? "pj300_oom" : "lv121_audio_fail")); stopPreview(); return; }
                if (!k.equals(key())) { stopPreview(); return; }
                mixCache = fp; mixKey = k;
                onMix(fp, k);   // 1.23 vt: beats / energy for the built-in templates
                beginPlay();
            }});
        }}, "nv122-mix").start();
    }

    /** 1.23 vt: a new preview mix is ready (main thread). */
    void onMix(Nv121Audio.Pcm p, String key) {}

    void beginPlay() {
        try {
            player.play(mixCache, 0);
            playing = true;
            sh.setPlaying(true);
            tick();
            status.setText("");
            status.setVisibility(View.GONE);
            restartVideos();
            applyVideoVolumes();
            onPlayStateChanged();
            redraw();
        } catch (Throwable e) { Log.w(TAG, "play", e); NvUtil.toast(t("lv121_audio_fail")); stopPreview(); }
    }

    /** 1.01 vc38: time label next to play/pause while playing. */
    final Runnable ticker = new Runnable() { public void run() {
        if (!playing || closed) return;
        if (sh != null) sh.setTime(timeText(nowT()));
        NvUtil.MAIN.postDelayed(this, 250);
    }};
    void tick() { NvUtil.MAIN.removeCallbacks(ticker); NvUtil.MAIN.post(ticker); }

    void restartPlay() {
        if (mixCache == null) { stopPreview(); return; }
        NvUtil.MAIN.post(new Runnable() { public void run() { if (playing) { player.play(mixCache, 0); restartVideos(); } } });
    }

    void restartVideos() {
        try { if (bgMp != null) { bgMp.seekTo(0); bgMp.start(); } } catch (Throwable ignored) {}
    }

    void stopPreview() {
        playing = false; preparing = false;
        player.stop();
        if (sh != null) { sh.setPlaying(false); sh.setTime(timeText(nowT())); }
        if (tl != null) { if (scrubT >= 0) tl.scrollT = scrubT; tl.invalidate(); }
        applyVideoVolumes();
        onPlayStateChanged();
        updateLabels();
        redraw();
    }

    // ------------------------------------------------------------------ export
    void export() {
        if (exporting) return;
        if (clips.isEmpty()) { NvUtil.toast(t("pj122_need_song")); return; }
        if (!Nv122.allReady(clips)) { NvUtil.toast(t("pj122_wait_songs")); return; }
        if (!Nv122Snd.bedsReady(clips) || !Nv158Aud.ready(clips)) { NvUtil.toast(t("bd122_wait")); return; }   // r7-aud
        final Nv156Ex.Pick exP = Nv156Ex.gate(a, Math.min(maxTotal(), Nv122.span(clips)), st.W(), st.H(), true, new Runnable() { public void run() { export(); } }, st.tp.on(), true); if (exP == null) return;   // r5-ex sheet; r8-tmpl item 7: built-in lyric template -> initial 120 FPS; 303: toggle OBX
        stopPreview();
        final Nv122LvR.St s = st.copy();
        final List<Nv122.Clip> cl = new ArrayList<Nv122.Clip>(clips);
        exportClips = cl;
        final String k = key();
        final Nv121Audio.Pcm cached = k.equals(mixKey) ? mixCache : null;
        final Context ac = a.getApplicationContext();
        final long cap = maxTotal();
        final List<Nv122Snd.VA> va = videoAudio(s);
        exporting = true;
        ui.export(new Nv122Ui.Job() { public Uri run(AtomicBoolean cx, Nv121Export.Prog prog) throws Exception {
            Nv121Audio.Pcm pcm = cached != null ? cached : Nv158Aud.mix(cl, cap, cx, s);   // r7-aud: same mix as preview
            pcm = Nv122Snd.withVideos(ac, pcm, va, cx);   // 1.22c task 4+5: unmuted videos' own sound
            pcm = withOverlays(ac, pcm, cx);   // r5-vid: video overlays' sound at their time range
            int W = exP.w, H = exP.h; Nv156Ex.use(exP);   // r5-ex: chosen resolution / fps / bitrate
            long len = Math.min(cap, Nv122.span(cl));
            // 304 WA: ekspor dipotong ke 90 detik pertama (proyek tidak diubah);
            // audio dipotong mengikuti di salinan, mix cache tidak disentuh
            if (exP.maxDurMs > 0 && len > exP.maxDurMs) {
                len = exP.maxDurMs;
                if (pcm != null && pcm.data != null) {
                    int n = Nv304PresetPure.trimSamples(pcm.data.length, pcm.rate, pcm.ch, len);
                    if (n < pcm.data.length) {
                        Nv121Audio.Pcm cut = new Nv121Audio.Pcm();
                        cut.rate = pcm.rate; cut.ch = pcm.ch;
                        cut.data = java.util.Arrays.copyOf(pcm.data, n);
                        pcm = cut;
                    }
                }
            }
            File out = new File(Nv121Audio.dir(ac), "nv122-" + System.currentTimeMillis() + ".mp4");
            try {
                Nv156FxGl.arm(s.fx);   // r5-fx: hands this export's new effects to Nv121Export (same thread)
                if (s.tp.on()) {
                    // 1.23 C23–C27 (vt): built-in template = one full-frame canvas per frame (no background video / layers)
                    Nv121Export.run(ac, out, W, H, len, pcm, null, null, null, exportTpl(s, cl, W, H, len, pcm, cx), cx, prog);
                } else
                Nv121Export.run(ac, out, W, H, len, pcm, s.bg == Nv122LvR.BG_VIDEO ? s.bgVideo : null, exportLayers(s, W, H),
                        exportUnder(s, cl, W, H), exportOver(s, cl, W, H), cx, prog);
                if (cx.get()) return null;
                // 303 OBX: patch container hasil ekspor; gagal -> file asli utuh + toast jujur, ekspor tetap disimpan
                if (exP.obx && !Nv303Obx.patch(out)) {
                    NvUtil.MAIN.post(new Runnable() { public void run() {
                        try { NvUtil.toast(t("ex303_obx_fail")); } catch (Throwable ignored) {}
                    }});
                }
                String nm = exportName() + (cl.isEmpty() || cl.get(0).s.title == null ? "" : " - " + cl.get(0).s.title);
                return Nv121Export.save(ac, out, nm);
            } finally { try { out.delete(); } catch (Throwable ignored) {} exportDone(); /* r5-vid */ }
        }}, new Runnable() { public void run() {
            exporting = false;
            if (closed) Nv121Audio.clear(ac);
        }});
    }

    // ------------------------------------------------------------------ shared style rows
    int[] lyricColors() {
        int[] base = Nv121Render.COLORS;
        int[] out = new int[base.length + 1];
        out[0] = th.acc | 0xFF000000;
        System.arraycopy(base, 0, out, 1, base.length);
        return out;
    }

    /** 1.22b task 5: 7 bundled OFL fonts (name in its own font + short description) + "Tanpa lirik". */
    void fontRow(LinearLayout col, final Runnable changed) {
        col.addView(ui.note(t("pj122_font")));
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list, new LinearLayout.LayoutParams(-1, -2));
        for (int i = 0; i <= Nv122Font.N; i++) {
            final int k = i;
            boolean sel = st.font == i;
            LinearLayout r = new LinearLayout(a);
            r.setOrientation(LinearLayout.VERTICAL);
            r.setPadding(dp(14), dp(9), dp(14), dp(9));
            int bgc = sel ? th.accFg : th.card;
            r.setBackground(Nv120.box(bgc, dp(14), sel ? th.accFg : th.line, 1));
            boolean none = Nv122Font.none(i);
            TextView nm = Nv120.one(a, none ? t("fn122_none") : Nv122Font.NAMES[i], none ? 16 : 19, Nv120.on(bgc), false);
            nm.setTypeface(Nv122Font.ui(i));
            nm.setIncludeFontPadding(true);
            r.addView(nm);
            TextView ds = Nv120.tv(a, none ? t("fn122_none_s") : t(Nv122Font.KEYS[i]), 12, Nv120.on2(bgc), false);
            r.addView(ds);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { st.font = k; changed.run(); } });
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = dp(6);
            list.addView(r, rl);
        }
    }

    /** 1.22b task 7: 8 lyric animations (Glow stays an effect only: Kilau). */
    void animRow(LinearLayout col, final Runnable changed) {
        col.addView(ui.note(t("pj122_anim")));
        LinearLayout r = ui.row(col);
        String[] an = {t("lv121_a_fade"), t("lv121_a_type"), t("lv121_a_pop"), t("lv121_a_slide"), t("lv121_a_karaoke"),
                t("an122_big"), t("an122_scroll"), t("an122_box")};
        for (int i = 0; i < an.length; i++) {
            final int k = i;
            ui.chip(r, an[i], st.anim == i, new View.OnClickListener() { public void onClick(View v) { st.anim = k; changed.run(); } });
        }
    }

    void colorRow(LinearLayout col, final Runnable changed) {
        col.addView(ui.note(t("pj122_lcolor")));
        LinearLayout r = ui.row(col);
        ui.swatches(r, lyricColors(), st.color, new Nv120List.Cb<Integer>() { public void on(Integer c) { st.color = c; changed.run(); } });
    }

    // ------------------------------------------------------------------ 1.22 vc32 task 9: saved projects
    String projId;
    /** Not saved: bitmaps (re-loaded from their Uri), runtime caches, UI-only flags. */
    static final java.util.Set<String> SKIP = new java.util.HashSet<String>(java.util.Arrays.asList("bgPhoto", "bmp", "orig", "mask", "cloud", "vbg", "open"));
    String projType() { return Nv132Proj.T_LV; }
    boolean projEmpty() { return projId == null && clips.isEmpty() && st.layers.isEmpty(); }
    /** Layers read from a saved project, added to st.layers once their media are loaded. */
    List<Nv122LvR.Layer> restLayers;

    /** r5-ed: state differs from the state at open (unknown = changed). */
    boolean edChanged() { try { return Nv156EdBack.changed(this, snap()); } catch (Throwable e) { return true; } }   // r5-ed

    void askExit() {
        if (d == null) return;
        if (projEmpty() || !edChanged()) { d.dismiss(); return; }   // r5-ed: nothing changed since open -> just leave
        Nv132Proj.exitAsk(a, new Runnable() { public void run() { saveProj(); } }, new Runnable() { public void run() { d.dismiss(); } });
    }

    String projName() {
        String k = title();
        if (clips.isEmpty()) return k;
        Nv122.Clip c = clips.get(0);
        return (c.s.title == null ? k : c.s.title) + (clips.size() > 1 ? " +" + (clips.size() - 1) : "");
    }

    /** Whole editor state as JSON (main thread). Media by reference only (Uri / song id). */
    org.json.JSONObject projState() throws Exception {
        org.json.JSONObject j = Nv132Json.to(st, SKIP);
        org.json.JSONArray cs = new org.json.JSONArray();
        for (Nv122.Clip c : clips) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("id", c.s.id); o.put("title", c.s.title); o.put("artist", c.s.artist); o.put("cover", c.s.cover); o.put("dur", c.s.dur);
            o.put("start", c.start); o.put("len", c.len);
            o.put("snd", Nv132Json.to(c.snd, SKIP));
            org.json.JSONObject b = new org.json.JSONObject();
            b.put("on", c.bed.on); b.put("len", c.bed.len); b.put("mode", c.bed.mode); b.put("vol", c.bed.vol); b.put("fade", c.bed.fade);
            o.put("bed", b);
            Integer p = Nv132Moment.PEND.get(c);
            if (p != null) o.put("pend", p.intValue());
            tpPut(c, o);   // 1.23 C24 (vt): Profil per-part name / caption / avatar
            Nv157Lyr.put(c, o);   // r6-lyr: chosen Lyrics source ("lsrc", optional)
            cs.put(o);
        }
        j.put("clips", cs);
        j.put("v", 1);
        extraState(j);   // 1.01 vc38: merged Video (look)
        return j;
    }

    void saveProj() {
        final org.json.JSONObject j;
        try { j = projState(); } catch (Throwable e) { Log.w(TAG, "project state", e); NvUtil.toast(t("pj132_save_fail")); return; }
        final String name = projName(), type = projType();
        final Context ac = a.getApplicationContext();
        new Thread(new Runnable() { public void run() {
            boolean ok = false;
            try { projId = Nv132Proj.save(ac, projId, type, name, j); ok = true; } catch (Throwable e) { Log.w(TAG, "save project", e); }
            final boolean fok = ok;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                NvUtil.toast(t(fok ? "pj132_saved_t" : "pj132_save_fail"));
                if (fok && d != null) d.dismiss();
            }});
        }}, "nv132-save").start();
    }

    /** Opens a saved project in editor e (called by Nv132ProjHooks). */
    static void openSaved(Nv122Ed e, String id, org.json.JSONObject j) throws Exception {
        e.projId = id;
        e.restore(j);
        e.show();
        e.afterShowRestore();
    }

    /** Before show(): settings + songs (so every control is built with the saved values). */
    void restore(org.json.JSONObject j) throws Exception {
        Nv132Json.from(j, st, SKIP);
        restLayers = new ArrayList<Nv122LvR.Layer>(st.layers);
        st.layers.clear();
        st.bgPhoto = null;
        org.json.JSONArray cs = j.optJSONArray("clips");
        boolean songCut297 = false;
        if (cs != null) for (int i = 0; i < cs.length() && clips.size() < maxClips(); i++) {
            org.json.JSONObject o = cs.getJSONObject(i);
            Nv122.Song s = new Nv122.Song(o.optString("id"), o.isNull("title") ? null : o.optString("title"), o.isNull("artist") ? null : o.optString("artist"),
                    o.isNull("cover") ? null : o.optString("cover", null), o.optInt("dur"));
            if (s.id == null || s.id.length() == 0) continue;
            Nv122.Clip c = new Nv122.Clip(s, o.optLong("len", defLen()));
            c.start = o.optLong("start", 0); c.userStart = true;
            Nv132Json.from(o.optJSONObject("snd"), c.snd, SKIP);
            if (clampSong297(c)) songCut297 = true;   // 297: proyek lama/rusak tidak lewat 5 menit per lagu
            org.json.JSONObject b = o.optJSONObject("bed");
            if (b != null) { c.bed.on = b.optBoolean("on"); c.bed.len = b.optLong("len"); c.bed.mode = b.optInt("mode"); c.bed.vol = b.optInt("vol", 80); c.bed.fade = b.optBoolean("fade", true); }
            if (o.has("pend")) Nv132Moment.PEND.put(c, o.optInt("pend"));
            tpGet(c, o);   // 1.23 vt
            Nv157Lyr.get(c, o);   // r6-lyr: before Nv122.load below
            // the same song twice: share audio / lyrics like addClip does
            Nv122.Clip same = null;
            for (Nv122.Clip x : clips) if (x.s.id.equals(s.id)) { same = x; break; }
            clips.add(c);
            if (same == null) Nv122.load(a.getApplicationContext(), c, cancel, new Nv122.Changed() { public void on() { clipChanged(); } });
            else shareLoad(same, c);
        }
        if (songCut297) NvUtil.toast(t("pj297_song_max"));   // 297
    }

    /** Second moment of a song already loading: copy its audio / lyrics when they are there. */
    void shareLoad(final Nv122.Clip from, final Nv122.Clip to) {
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
            if (closed) return;
            if (from.cover != null) to.cover = from.cover;
            if (from.lyrDone) { to.L = from.L; to.lyrDone = true; Nv157Lyr.copy(from, to); /* r6-lyr */ }
            if (from.ready) { to.audio = from.audio; to.wave = from.wave; to.ready = true; to.clamp(); }
            if (from.failed) { to.failed = true; }
            if (!(from.ready && from.lyrDone) && !from.failed) NvUtil.MAIN.postDelayed(this, 400);
            clipChanged();
        }}, 400);
    }

    /** After show(): background photo / video and layers re-opened from their Uris (placeholder + toast when gone), beds re-loaded. */
    void afterShowRestore() {
        final List<Nv122LvR.Layer> ls = restLayers == null ? new ArrayList<Nv122LvR.Layer>() : restLayers;
        restLayers = null;
        for (Nv122.Clip c : clips) { if (c.bed.on) Nv122Snd.loadBed(this, c); Nv158Aud.ensure(this, c); }   // r7-aud
        new Thread(new Runnable() { public void run() {
            boolean missing = false;
            Bitmap bgB = null; boolean bgVidOk = true;
            if (st.bg == Nv122LvR.BG_PHOTO) {
                bgB = st.bgUri == null ? null : Nv122Ui.loadPhoto(a, st.bgUri, 1920);
                if (bgB == null) { missing = true; bgB = Nv131Poster.placeholder(); }
            } else if (st.bg == Nv122LvR.BG_VIDEO) {
                int[] sz = st.bgVideo == null ? null : Nv122Ui.videoSize(a, st.bgVideo);
                bgVidOk = sz != null && sz[0] > 0 && sz[1] > 0;
                if (!bgVidOk) { missing = true; bgB = Nv131Poster.placeholder(); }
            }
            for (Nv122LvR.Layer l : ls) {
                if (l.video) {
                    int[] sz = l.u == null ? null : Nv122Ui.videoSize(a, l.u);
                    if (sz != null && sz[0] > 0 && sz[1] > 0) { l.iw = sz[0]; l.ih = sz[1]; continue; }
                    l.video = false;   // video gone: grey placeholder tile in its place (position / size kept)
                    l.bmp = null;
                } else l.bmp = l.u == null ? null : Nv122Ui.loadPhoto(a, l.u, 1600);
                if (l.bmp == null) { missing = true; l.bmp = Nv131Poster.placeholder(); }
                l.iw = l.bmp.getWidth(); l.ih = l.bmp.getHeight();
            }
            final boolean fm = missing, vok = bgVidOk; final Bitmap fb = bgB;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (closed) return;
                if (st.bg == Nv122LvR.BG_PHOTO) st.bgPhoto = fb;
                else if (st.bg == Nv122LvR.BG_VIDEO) {
                    if (vok) {
                        if (bgTv.getVisibility() == View.VISIBLE && bgTv.isAvailable()) startBgVideo(); else bgTv.setVisibility(View.VISIBLE);
                    } else { st.bg = Nv122LvR.BG_PHOTO; st.bgVideo = null; st.bgPhoto = fb; }
                }
                st.layers.addAll(ls);
                restoredLayers();
                if (fm) NvUtil.toast(t("pj132_missing"));
                rebuildAll();
            }});
        }}, "nv132-restore").start();
    }

    /** Video lirik: start the preview views of the restored video layers. */
    void restoredLayers() {}

    // ------------------------------------------------------------------ cleanup
    void cleanup() {
        closed = true;
        cancel.set(true);
        player.stop();
        releaseBg();
        releaseExtra();
        if (!exporting) {
            final Context ac = a.getApplicationContext();
            new Thread(new Runnable() { public void run() {
                try { Thread.sleep(800); } catch (Throwable ignored) {}
                if (!exporting) Nv121Audio.clear(ac);
            }}, "nv122-clean").start();
        }
    }
}
