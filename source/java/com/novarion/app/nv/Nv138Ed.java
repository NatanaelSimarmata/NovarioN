package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.01 (vc38) task 3: "CapCut-mini" editor shell used by Poster and by the merged "Video" project.
 * NovarioN's own look (theme colours, rounded cards), not a copy:
 *   top bar  : X (Simpan / Batalkan proyek / Lanjut edit)  ...  Ekspor
 *   preview  : the editor's own preview frame (fills the free space)
 *   controls : fullscreen preview . play/pause + time . undo . redo
 *   bottom   : tracks (timeline / layer list)  OR  the open tool's panel (same place, preview stays visible)
 *   toolbar  : tool buttons (Edit, Audio, Teks, Efek, Overlay, Lirik, Template / Poster set)
 * Every tool panel is a plain LinearLayout that the editor fills ONCE with its existing controls; the shell only
 * switches which one is shown, so no control is rebuilt or lost. Also holds the undo/redo stack (Undo) and the icons.
 */
final class Nv138Ed {
    static {
        Nv105T.p("ed138_export", "Export", "Ekspor", "Exporter", "Exportálás", "書き出し", "匯出");
        Nv105T.p("ed138_done", "Done", "Selesai", "Terminé", "Kész", "完了", "完成");
        Nv105T.p("ed138_undo", "Undo", "Urungkan", "Annuler", "Visszavonás", "元に戻す", "復原");
        Nv105T.p("ed138_redo", "Redo", "Ulangi", "Rétablir", "Újra", "やり直す", "重做");
        Nv105T.p("ed138_full", "Full-screen preview", "Pratinjau layar penuh", "Aperçu plein écran", "Teljes képernyős előnézet", "全画面プレビュー", "全螢幕預覽");
        Nv105T.p("ed138_nothing_undo", "Nothing to undo", "Tidak ada yang bisa diurungkan", "Rien à annuler", "Nincs mit visszavonni", "元に戻す操作はありません", "沒有可復原的操作");
        Nv105T.p("ed138_nothing_redo", "Nothing to redo", "Tidak ada yang bisa diulangi", "Rien à rétablir", "Nincs mit újra végrehajtani", "やり直す操作はありません", "沒有可重做的操作");
        Nv105T.p("ed138_t_edit", "Edit", "Edit", "Édition", "Szerkesztés", "編集", "編輯");
        Nv105T.p("ed138_t_audio", "Audio", "Audio", "Audio", "Hang", "オーディオ", "音訊");
        Nv105T.p("ed138_t_text", "Text", "Teks", "Texte", "Szöveg", "テキスト", "文字");
        Nv105T.p("ed138_t_fx", "Effects", "Efek", "Effets", "Effektek", "エフェクト", "特效");
        Nv105T.p("ed138_t_overlay", "Overlay", "Overlay", "Superposition", "Rátét", "オーバーレイ", "疊加");
        Nv105T.p("ed138_t_lyric", "Lyrics", "Lirik", "Paroles", "Dalszöveg", "歌詞", "歌詞");
        Nv105T.p("ed138_t_tpl", "Template", "Template", "Template", "Template", "Template", "Template");
        Nv105T.p("ed138_t_bg", "Background", "Latar", "Arrière-plan", "Háttér", "背景", "背景");
        Nv105T.p("ed138_t_layers", "Layers", "Lapisan", "Calques", "Rétegek", "レイヤー", "圖層");
        Nv105T.p("ed138_t_cards", "Song cards", "Kartu lagu", "Cartes titres", "Dalkártyák", "曲カード", "歌曲卡片");
        Nv105T.p("ed138_t_qr", "QR", "QR", "QR", "QR", "QR", "QR");
    }

    static String t(String k) { return Nv105T.t(k); }

    // ------------------------------------------------------------------ icons (drawn in code, theme colour)
    static final int I_CLOSE = 0, I_PLAY = 1, I_PAUSE = 2, I_FULL = 3, I_UNFULL = 4, I_UNDO = 5, I_REDO = 6, I_EDIT = 7, I_AUDIO = 8,
            I_TEXT = 9, I_FX = 10, I_OVERLAY = 11, I_LYRIC = 12, I_TPL = 13, I_BG = 14, I_LAYERS = 15, I_CARDS = 16, I_QR = 17,
            I_PLUS = 18, I_SHARE = 19, I_RESET = 20;

    static final class Icon extends View {
        int kind, color; final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); final Path pa = new Path(); final RectF r = new RectF();
        Icon(Context c, int kind, int color) { super(c); this.kind = kind; this.color = color; }
        void set(int k, int c) { kind = k; color = c; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h), ox = (w - s) / 2, oy = (h - s) / 2;
            c.save(); c.translate(ox, oy); c.scale(s / 24f, s / 24f);
            p.setColor(color); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.8f); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
            pa.reset();
            switch (kind) {
                case I_CLOSE: c.drawLine(6, 6, 18, 18, p); c.drawLine(18, 6, 6, 18, p); break;
                case I_PLAY: p.setStyle(Paint.Style.FILL); pa.moveTo(8, 5); pa.lineTo(19, 12); pa.lineTo(8, 19); pa.close(); c.drawPath(pa, p); break;
                case I_PAUSE: p.setStyle(Paint.Style.FILL); r.set(7, 5, 10.5f, 19); c.drawRoundRect(r, 1, 1, p); r.set(13.5f, 5, 17, 19); c.drawRoundRect(r, 1, 1, p); break;
                case I_FULL:
                    c.drawLine(4, 9, 4, 4, p); c.drawLine(4, 4, 9, 4, p); c.drawLine(15, 4, 20, 4, p); c.drawLine(20, 4, 20, 9, p);
                    c.drawLine(20, 15, 20, 20, p); c.drawLine(20, 20, 15, 20, p); c.drawLine(9, 20, 4, 20, p); c.drawLine(4, 20, 4, 15, p); break;
                case I_UNFULL:
                    c.drawLine(9, 4, 9, 9, p); c.drawLine(9, 9, 4, 9, p); c.drawLine(15, 4, 15, 9, p); c.drawLine(15, 9, 20, 9, p);
                    c.drawLine(20, 15, 15, 15, p); c.drawLine(15, 15, 15, 20, p); c.drawLine(9, 20, 9, 15, p); c.drawLine(9, 15, 4, 15, p); break;
                case I_UNDO: case I_REDO: {
                    if (kind == I_REDO) { c.scale(-1, 1, 12, 12); }
                    r.set(6, 7, 19, 19); pa.addArc(r, 270, 200); c.drawPath(pa, p);
                    c.drawLine(12.5f, 7, 8, 7, p); c.drawLine(8, 7, 10.5f, 4.2f, p); c.drawLine(8, 7, 10.5f, 9.8f, p); break;
                }
                case I_EDIT:   // scissors
                    c.drawCircle(7, 17, 2.8f, p); c.drawCircle(17, 17, 2.8f, p); c.drawLine(9, 15, 17, 4, p); c.drawLine(15, 15, 7, 4, p); break;
                case I_AUDIO:  // note
                    c.drawCircle(8.5f, 17, 3, p); c.drawLine(11.5f, 17, 11.5f, 4, p); c.drawLine(11.5f, 4, 18, 6.5f, p); break;
                case I_TEXT: c.drawLine(5, 5, 19, 5, p); c.drawLine(12, 5, 12, 19, p); c.drawLine(9, 19, 15, 19, p); break;
                case I_FX:     // sparkle star
                    pa.moveTo(12, 3); pa.quadTo(13, 11, 21, 12); pa.quadTo(13, 13, 12, 21); pa.quadTo(11, 13, 3, 12); pa.quadTo(11, 11, 12, 3); pa.close(); c.drawPath(pa, p); break;
                case I_OVERLAY: r.set(3.5f, 5, 20.5f, 19); c.drawRoundRect(r, 2.5f, 2.5f, p); r.set(11, 11, 18, 16.5f); c.drawRoundRect(r, 1.5f, 1.5f, p); break;
                case I_LYRIC: r.set(3.5f, 5, 20.5f, 19); c.drawRoundRect(r, 2.5f, 2.5f, p); c.drawLine(7, 10, 17, 10, p); c.drawLine(7, 14, 14, 14, p); break;
                case I_TPL: r.set(4, 4, 11, 11); c.drawRoundRect(r, 1.5f, 1.5f, p); r.set(13, 4, 20, 11); c.drawRoundRect(r, 1.5f, 1.5f, p);
                    r.set(4, 13, 11, 20); c.drawRoundRect(r, 1.5f, 1.5f, p); r.set(13, 13, 20, 20); c.drawRoundRect(r, 1.5f, 1.5f, p); break;
                case I_BG: r.set(3.5f, 5, 20.5f, 19); c.drawRoundRect(r, 2.5f, 2.5f, p); pa.moveTo(5, 17); pa.lineTo(10, 11.5f); pa.lineTo(13.5f, 15); pa.lineTo(16, 12.5f); pa.lineTo(19.5f, 16.5f); c.drawPath(pa, p); c.drawCircle(15.5f, 8.5f, 1.4f, p); break;
                case I_LAYERS: pa.moveTo(12, 4); pa.lineTo(21, 8.5f); pa.lineTo(12, 13); pa.lineTo(3, 8.5f); pa.close(); c.drawPath(pa, p);
                    c.drawLine(3, 12.5f, 12, 17, p); c.drawLine(12, 17, 21, 12.5f, p); c.drawLine(3, 16, 12, 20.5f, p); c.drawLine(12, 20.5f, 21, 16, p); break;
                case I_CARDS: r.set(6, 3.5f, 20, 16.5f); c.drawRoundRect(r, 2, 2, p); r.set(3.5f, 7.5f, 17.5f, 20.5f); c.drawRoundRect(r, 2, 2, p); break;
                case I_QR: r.set(4, 4, 10, 10); c.drawRect(r, p); r.set(14, 4, 20, 10); c.drawRect(r, p); r.set(4, 14, 10, 20); c.drawRect(r, p);
                    c.drawLine(14, 14, 16, 14, p); c.drawLine(19, 14, 20, 14, p); c.drawLine(14, 17, 14, 20, p); c.drawLine(17, 17, 20, 20, p); break;
                case I_PLUS: c.drawLine(12, 5, 12, 19, p); c.drawLine(5, 12, 19, 12, p); break;
                case I_SHARE: c.drawLine(12, 4, 12, 15, p); c.drawLine(12, 4, 8, 8, p); c.drawLine(12, 4, 16, 8, p); pa.moveTo(5, 12); pa.lineTo(5, 20); pa.lineTo(19, 20); pa.lineTo(19, 12); c.drawPath(pa, p); break;
                case I_RESET: r.set(5, 5, 19, 19); pa.addArc(r, -60, 300); c.drawPath(pa, p); c.drawLine(17.5f, 4, 17.5f, 8.5f, p); c.drawLine(17.5f, 8.5f, 13, 8.5f, p); break;
                default: c.drawCircle(12, 12, 7, p);
            }
            c.restore();
        }
    }

    // ------------------------------------------------------------------ undo / redo (project state JSON snapshots, cap 50)
    static final class Undo {
        final ArrayDeque<String> u = new ArrayDeque<String>(), r = new ArrayDeque<String>();
        String cur; final int cap;
        Undo(int cap) { this.cap = cap; }
        void baseline(String s) { cur = s; }
        /** s = state now. Pushes the previous state when something changed. true = a new step. */
        boolean commit(String s) {
            if (s == null) return false;
            if (cur == null) { cur = s; return false; }
            if (s.equals(cur)) return false;
            u.push(cur);
            while (u.size() > cap) u.removeLast();
            cur = s; r.clear();
            return true;
        }
        String undo() { if (u.isEmpty()) return null; r.push(cur); cur = u.pop(); return cur; }
        String redo() { if (r.isEmpty()) return null; u.push(cur); cur = r.pop(); return cur; }
        boolean canU() { return !u.isEmpty(); }
        boolean canR() { return !r.isEmpty(); }
    }

    // ------------------------------------------------------------------ shell
    interface Host {
        void onClose();
        void onExport();
        void onPlay();
        void onUndo();
        void onRedo();
        void onTouchEnd();          // a finger left the screen anywhere in the editor (undo checkpoint)
        void onToolOpened(int i);   // -1 = panel closed
    }

    static final class Tool {
        final String label; final int icon; final LinearLayout panel;
        Tool(String label, int icon, LinearLayout panel) { this.label = label; this.icon = icon; this.panel = panel; }
    }

    final Activity a; final Nv120.Th th; final Nv122Ui ui; final Host host;
    final List<Tool> tools = new ArrayList<Tool>();
    LinearLayout root, top, ctrl, toolbar, topExtra;
    FrameLayout preview, bottom;
    View tracks;
    LinearLayout panelWrap; ScrollView panelScroll; FrameLayout panelHolder; TextView panelTitle; Icon panelIcon;
    Icon playIc, fullIc, undoIc, redoIc;
    TextView timeLbl, titleLbl;
    final List<View> toolBtns = new ArrayList<View>();
    int cur = -1; boolean full;

    Nv138Ed(Activity a, Nv120.Th th, Nv122Ui ui, Host host) { this.a = a; this.th = th; this.ui = ui; this.host = host; }

    int dp(float v) { return ui.dp(v); }

    LinearLayout panel() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(2), dp(16), dp(18));
        return l;
    }

    Tool tool(String labelKey, int icon) { Tool tl = new Tool(t(labelKey), icon, panel()); tools.add(tl); return tl; }

    int fg() { return th.fg; }

    View iconBtn(final Icon ic, String desc, final Runnable click) {
        FrameLayout f = new FrameLayout(a);
        f.setPadding(dp(10), dp(10), dp(10), dp(10));
        f.addView(ic, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        f.setContentDescription(desc);
        f.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { click.run(); } });
        return f;
    }

    /** Builds the whole screen. previewContent = the editor's FrameLayout (frame inside a wrap); tracksView = timeline / layer list. */
    View build(String title, View previewContent, View tracksView, boolean hasPlay) {
        root = new LinearLayout(a) {
            @Override public boolean dispatchTouchEvent(MotionEvent e) {
                boolean r = super.dispatchTouchEvent(e);
                int k = e.getActionMasked();
                if (k == MotionEvent.ACTION_UP || k == MotionEvent.ACTION_CANCEL) { try { host.onTouchEnd(); } catch (Throwable ignored) {} }
                return r;
            }
        };
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(th.bg);

        // top bar
        top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(4), dp(6), dp(12), dp(6));
        top.addView(iconBtn(new Icon(a, I_CLOSE, th.fg), t("lv121_close"), new Runnable() { public void run() { host.onClose(); } }));
        titleLbl = Nv120.one(a, title, 16, th.fg, true);
        titleLbl.setPadding(dp(4), 0, dp(8), 0);
        top.addView(titleLbl, new LinearLayout.LayoutParams(0, -2, 1f));
        topExtra = new LinearLayout(a);
        topExtra.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(topExtra);
        TextView ex = Nv120.tv(a, t("ed138_export"), 15, th.onAcc, true);
        ex.setGravity(Gravity.CENTER);
        ex.setPadding(dp(18), 0, dp(18), 0);
        ex.setBackground(Nv120.box(th.acc | 0xFF000000, dp(14), 0, 0));
        ex.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { host.onExport(); } });
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-2, dp(40)); el.leftMargin = dp(6);
        top.addView(ex, el);
        root.addView(top);

        // preview
        preview = new FrameLayout(a);
        preview.setBackgroundColor(Nv120.mix(th.bg, 0xFF000000, th.dark ? 0.35f : 0.06f));
        preview.addView(previewContent, new FrameLayout.LayoutParams(-1, -1));
        root.addView(preview, new LinearLayout.LayoutParams(-1, 0, 1f));

        // control row: fullscreen . play + time . undo . redo
        ctrl = new LinearLayout(a);
        ctrl.setGravity(Gravity.CENTER_VERTICAL);
        ctrl.setPadding(dp(4), 0, dp(4), 0);
        fullIc = new Icon(a, I_FULL, th.fg);
        ctrl.addView(iconBtn(fullIc, t("ed138_full"), new Runnable() { public void run() { setFull(!full); } }));
        ctrl.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        playIc = new Icon(a, I_PLAY, th.fg);
        View pb = iconBtn(playIc, t("lv121_play"), new Runnable() { public void run() { host.onPlay(); } });
        if (!hasPlay) pb.setVisibility(View.GONE);
        ctrl.addView(pb);
        timeLbl = Nv120.tv(a, "", 13, th.fg2, false);
        timeLbl.setPadding(dp(2), 0, dp(2), 0);
        ctrl.addView(timeLbl);
        ctrl.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        undoIc = new Icon(a, I_UNDO, th.fg);
        redoIc = new Icon(a, I_REDO, th.fg);
        ctrl.addView(iconBtn(undoIc, t("ed138_undo"), new Runnable() { public void run() { host.onUndo(); } }));
        ctrl.addView(iconBtn(redoIc, t("ed138_redo"), new Runnable() { public void run() { host.onRedo(); } }));
        root.addView(ctrl, new LinearLayout.LayoutParams(-1, dp(48)));
        setUndo(false, false);

        // bottom area: tracks or the open panel (same height, preview size stays stable)
        bottom = new FrameLayout(a);
        bottom.setBackground(Nv120.box(Nv120.mix(th.bg, th.card, 0.55f), dp(22), th.line, 1));
        tracks = tracksView;
        bottom.addView(tracks, new FrameLayout.LayoutParams(-1, -1));
        panelWrap = new LinearLayout(a);
        panelWrap.setOrientation(LinearLayout.VERTICAL);
        panelWrap.setVisibility(View.GONE);
        LinearLayout ph = new LinearLayout(a);
        ph.setGravity(Gravity.CENTER_VERTICAL);
        ph.setPadding(dp(16), dp(8), dp(8), dp(2));
        panelIcon = new Icon(a, I_EDIT, th.acc | 0xFF000000);
        ph.addView(panelIcon, new LinearLayout.LayoutParams(dp(20), dp(20)));
        panelTitle = Nv120.one(a, "", 16, th.fg, true);
        panelTitle.setPadding(dp(10), 0, 0, 0);
        ph.addView(panelTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView done = Nv120.tv(a, t("ed138_done"), 14, th.acc | 0xFF000000, true);
        done.setPadding(dp(14), dp(8), dp(14), dp(8));
        done.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { open(-1); } });
        ph.addView(done);
        panelWrap.addView(ph);
        panelScroll = new ScrollView(a);
        panelHolder = new FrameLayout(a);
        panelScroll.addView(panelHolder);
        panelWrap.addView(panelScroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        bottom.addView(panelWrap, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.40f));
        bl.leftMargin = dp(6); bl.rightMargin = dp(6);
        root.addView(bottom, bl);

        // toolbar
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setFillViewport(true);
        toolbar = new LinearLayout(a);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        hs.addView(toolbar, new FrameLayout.LayoutParams(-2, -1));
        int n = tools.size();
        int sw = a.getResources().getDisplayMetrics().widthPixels;
        int bw = Math.max(dp(64), n <= 6 ? sw / Math.max(1, n) : Math.round(sw / 6.5f));
        for (int i = 0; i < n; i++) {
            final int k = i;
            Tool tl = tools.get(i);
            LinearLayout b = new LinearLayout(a);
            b.setOrientation(LinearLayout.VERTICAL);
            b.setGravity(Gravity.CENTER);
            b.setPadding(0, dp(6), 0, dp(4));
            Icon ic = new Icon(a, tl.icon, th.fg);
            b.addView(ic, new LinearLayout.LayoutParams(dp(24), dp(24)));
            TextView lb = Nv120.one(a, tl.label, 12, th.fg, false);
            lb.setGravity(Gravity.CENTER);
            lb.setPadding(dp(2), dp(4), dp(2), 0);
            b.addView(lb);
            b.setTag(new Object[]{ic, lb});
            b.setContentDescription(tl.label);
            b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { open(cur == k ? -1 : k); } });
            toolbar.addView(b, new LinearLayout.LayoutParams(bw, -1));
            toolBtns.add(b);
        }
        final LinearLayout tbWrap = new LinearLayout(a);
        tbWrap.setOrientation(LinearLayout.VERTICAL);
        tbWrap.addView(hs, new LinearLayout.LayoutParams(-1, dp(64)));
        // buttons never covered: when the navigation bar is swiped in, the toolbar moves above it
        final int padB = dp(4);
        tbWrap.setPadding(0, dp(2), 0, padB);
        tbWrap.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets in) {
                int b = 0;
                try {
                    if (android.os.Build.VERSION.SDK_INT >= 30) b = in.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom;
                    else b = in.getSystemWindowInsetBottom();
                } catch (Throwable ignored) {}
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), padB + b);
                return in;
            }
        });
        root.addView(tbWrap);
        toolbarWrap = tbWrap;
        refreshToolbar();
        return root;
    }

    View toolbarWrap;

    void refreshToolbar() {
        for (int i = 0; i < toolBtns.size(); i++) {
            Object[] o = (Object[]) toolBtns.get(i).getTag();
            boolean on = i == cur;
            int c = on ? (th.acc | 0xFF000000) : th.fg;
            ((Icon) o[0]).set(((Icon) o[0]).kind, c);
            ((TextView) o[1]).setTextColor(c);
            toolBtns.get(i).setBackground(on ? Nv120.box(Nv120.mix(th.bg, th.acc | 0xFF000000, 0.14f), dp(16), 0, 0) : null);
        }
    }

    /** i = tool index, -1 closes the panel (tracks are shown again). */
    void open(int i) {
        if (i >= tools.size()) i = -1;
        cur = i;
        panelHolder.removeAllViews();
        if (i < 0) {
            panelWrap.setVisibility(View.GONE);
            tracks.setVisibility(View.VISIBLE);
        } else {
            Tool tl = tools.get(i);
            if (tl.panel.getParent() != null) ((android.view.ViewGroup) tl.panel.getParent()).removeView(tl.panel);
            panelHolder.addView(tl.panel, new FrameLayout.LayoutParams(-1, -2));
            panelTitle.setText(tl.label);
            panelIcon.set(tl.icon, th.acc | 0xFF000000);
            panelWrap.setVisibility(View.VISIBLE);
            tracks.setVisibility(View.GONE);
            panelScroll.scrollTo(0, 0);
        }
        refreshToolbar();
        try { host.onToolOpened(i); } catch (Throwable ignored) {}
    }

    int indexOf(Tool tl) { return tools.indexOf(tl); }
    void open(Tool tl) { open(indexOf(tl)); }

    /** Opens tool tl and scrolls its panel so that child v is visible. */
    void openAt(Tool tl, final View v) {
        open(tl);
        if (v == null) return;
        panelScroll.post(new Runnable() { public void run() {
            int y = 0;
            for (View x = v; x != null && x != panelHolder; x = x.getParent() instanceof View ? (View) x.getParent() : null) y += x.getTop();
            panelScroll.smoothScrollTo(0, Math.max(0, y - dp(8)));
        }});
    }

    void setFull(boolean f) {
        full = f;
        int vis = f ? View.GONE : View.VISIBLE;
        top.setVisibility(vis); bottom.setVisibility(vis); toolbarWrap.setVisibility(vis);
        fullIc.set(f ? I_UNFULL : I_FULL, th.fg);
    }

    void setPlaying(boolean p) { if (playIc != null) playIc.set(p ? I_PAUSE : I_PLAY, th.fg); }
    void setTime(String s) { if (timeLbl != null) timeLbl.setText(s); }
    void setUndo(boolean u, boolean r) {
        if (undoIc == null) return;
        undoIc.set(I_UNDO, u ? th.fg : Nv120.mix(th.fg, th.bg, 0.65f));
        redoIc.set(I_REDO, r ? th.fg : Nv120.mix(th.fg, th.bg, 0.65f));
    }

    /** Small icon button for the top bar (e.g. Poster reset / share). */
    void addTopIcon(int icon, String desc, Runnable click) {
        topExtra.addView(iconBtn(new Icon(a, icon, th.fg), desc, click));
    }

    /** Back key / X: fullscreen first, then the open panel, then the exit question. */
    boolean back() {
        if (full) { setFull(false); return true; }
        if (cur >= 0) { open(-1); return true; }
        return false;
    }

    // ------------------------------------------------------------------ small shared views
    /** Rounded "+ Tambahkan ..." pill used in tracks / lists. */
    TextView addPill(String s, View.OnClickListener l) {
        TextView v = Nv120.tv(a, "+  " + s, 13, th.fg2, true);
        v.setPadding(dp(14), dp(9), dp(14), dp(9));
        v.setBackground(Nv120.box(Nv120.mix(th.bg, th.card, 0.85f), dp(12), th.line, 1));
        v.setOnClickListener(l);
        return v;
    }
}
