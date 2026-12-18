package com.novarion.app.nv;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.media3.exoplayer.offline.Download;
import androidx.media3.exoplayer.offline.DownloadService;
import com.metrolist.music.db.MusicDatabase;
import com.metrolist.music.db.entities.Song;
import com.metrolist.music.db.entities.SongEntity;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.DownloadUtil;
import com.metrolist.music.playback.MusicService;
import java.util.ArrayList;
import java.util.List;


public final class Nv153DiFx {
    private Nv153DiFx() {}
    static final String TAG = "Nv153DiFx";

    static { Nv153DiCard.touch(); }

    static final int BG_TOP = Nv119Menu.BG_TOP, BG_BOT = Nv119Menu.BG_BOT, CARD = Nv119Menu.CARD, LINE = Nv119Menu.CARD_LINE,
            TXT = Nv119Menu.TXT, SUB = Nv119Menu.SUB, ACC = Nv119Menu.ACC, ACC_HI = Nv119Menu.ACC_HI, PILL = Nv119Menu.PILL;

    static volatile View root;
    static volatile int tab;
    static volatile long openedAt;
    static Runnable tick;
    static final List<Runnable> SYNC = new ArrayList<Runnable>();

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }


    public static boolean showing() { return root != null; }


    public static void toggle(Context any) {
        if (root != null) { close(); return; }
        open(any);
    }


    static {
        try {
            Nv153DiHook.wav = new Nv153DiHook.Wav() { public boolean tap(View w) { toggle(w == null ? null : w.getContext()); return true; } };
        } catch (Throwable t) { Log.w(TAG, "hook", t); }
    }

    static volatile FrameLayout host;


    public static void open(Context any) {
        try {
            if (root != null) return;
            FrameLayout h = Nv153DiHook.root();
            if (h == null || h.getWindowToken() == null) { fail(); return; }
            Context c = h.getContext();
            View v = build(c);
            int sw = c.getResources().getDisplayMetrics().widthPixels, sh = c.getResources().getDisplayMetrics().heightPixels;


            int pw = width(h, sw, c), pt = top(h, c);
            int ph = Nv137Di.fitDiPanel(pt, Nv153DiFxPure.panelH(sh, dp(c, 1)), pw);
            if (ph <= 0) { fail(); return; }
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(pw, ph, Gravity.CENTER_HORIZONTAL | Gravity.TOP);
            lp.topMargin = pt;
            v.setClickable(true);
            v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                public void onViewAttachedToWindow(View x) {}
                public void onViewDetachedFromWindow(View x) { if (root == x) { root = null; host = null; stopSync(); clearStack(); } }
            });
            try { h.addView(v, lp); }
            catch (Throwable e) { Log.w(TAG, "add", e); Nv137Di.diPanelClosed(h); fail(); return; }
            root = v; host = h;
            openedAt = System.currentTimeMillis();
            startSync();
        } catch (Throwable t) { Log.w(TAG, "open", t); root = null; host = null; fail(); }
    }


    static int width(FrameLayout h, int sw, Context c) {
        int cw = 0; float sc = 1f; boolean topMode = false;
        try {
            Nv137DiView w = h instanceof Nv137DiView ? (Nv137DiView) h : null;
            if (w != null) { cw = w.card.getWidth(); sc = w.expScale; topMode = w.topMode; }
        } catch (Throwable ignored) {}
        if (cw <= 0) return Nv153DiFxPure.panelWOnCard(cw, sw, dp(c, 1));
        return Nv257DiMenuPure.panelWidth(cw, sc, topMode, sw, dp(c, 1));
    }


    static int top(FrameLayout h, Context c) {
        int b = 0; float sc = 1f; boolean topMode = false;
        try {
            Nv137DiView w = h instanceof Nv137DiView ? (Nv137DiView) h : null;
            if (w != null && w.card.getVisibility() == View.VISIBLE) { b = w.card.getBottom(); sc = w.expScale; topMode = w.topMode; }
        } catch (Throwable ignored) {}
        return Nv257DiMenuPure.panelTop(b, sc, topMode, dp(c, 8));
    }

    static void fail() { try { NvUtil.toast(t("dic153_fail")); } catch (Throwable ignored) {} }

    public static void close() {
        View v = root;
        FrameLayout h = host;
        root = null; host = null;
        stopSync();
        clearStack();
        if (v == null) return;
        try { if (h != null) h.removeView(v); else if (v.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) v.getParent()).removeView(v); }
        catch (Throwable t) { Log.w(TAG, "close", t); }
        Nv137Di.diPanelClosed(h);
    }

    static void startSync() {
        stopSync();
        tick = new Runnable() { public void run() {
            if (root == null || tick != this) return;
            for (Runnable r : new ArrayList<Runnable>(STACK.isEmpty() ? SYNC : Nv154DiFx.SUBSYNC)) try { r.run(); } catch (Throwable ignored) {}
            if (Nv119Ambient.now() == null) { close(); return; }
            try {
                FrameLayout h = host; View v = root;
                if (h instanceof Nv137DiView && !((Nv137DiView) h).expanded) { close(); return; }
                Nv153DiHook.keepOpen();
                if (h != null && v != null && v.getLayoutParams() instanceof FrameLayout.LayoutParams) {
                    FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) v.getLayoutParams();
                    int t = top(h, v.getContext());
                    if (Math.abs(lp.topMargin - t) > 1) {
                        int fh = Nv137Di.fitDiPanel(t, lp.height, lp.width);
                        lp.topMargin = t;
                        if (fh > 0) lp.height = fh;
                        v.setLayoutParams(lp);
                    }
                }
            } catch (Throwable ignored) {}
            NvUtil.MAIN.postDelayed(this, 500);
        }};
        NvUtil.MAIN.postDelayed(tick, 500);
    }

    static void stopSync() { Runnable r = tick; tick = null; if (r != null) NvUtil.MAIN.removeCallbacks(r); }


    static GradientDrawable box(Context c, int col, float r, int stroke) {
        GradientDrawable g = new Nv225Gd();
        g.setColor(col); g.setCornerRadius(dp(c, r));
        if (stroke != 0) g.setStroke(Math.max(1, dp(c, 1)), stroke);
        return g;
    }

    static View build(final Context c) {
        FrameLayout outer = new FrameLayout(c);
        STACK.clear();
        Nv153DiFx.outer = outer;
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{BG_TOP, BG_BOT});
        bg.setCornerRadius(dp(c, 28));
        bg.setStroke(Math.max(1, dp(c, 1)), LINE);
        col.setBackground(bg);
        col.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 12));
        col.setClipToOutline(true);
        outer.addView(col, new FrameLayout.LayoutParams(-1, -1));

        View grab = new View(c);
        grab.setBackground(box(c, 0x55FFFFFF, 3, 0));
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(dp(c, 40), dp(c, 5));
        gl.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(grab, gl);


        final MediaMetadata md = Nv119Ambient.now();
        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, dp(c, 10), 0, dp(c, 10));
        ImageView cov = new ImageView(c);
        cov.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cov.setBackground(box(c, CARD, 12, 0));
        cov.setClipToOutline(true);
        head.addView(cov, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));
        try { if (md != null && md.thumbnailUrl != null) NvUtil.image(cov, md.thumbnailUrl, dp(c, 96)); } catch (Throwable ignored) {}
        LinearLayout ht = new LinearLayout(c);
        ht.setOrientation(LinearLayout.VERTICAL);
        ht.setPadding(dp(c, 12), 0, dp(c, 8), 0);
        TextView tt = Nv119Menu.tv(c, md == null ? t("dic153_nosong") : md.title, 16.5f, TXT, true);
        tt.setSingleLine(true); tt.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ht.addView(tt);
        if (md != null) {
            TextView ta = Nv119Menu.tv(c, Nv119Menu.artists(md), 13.5f, SUB, false);
            ta.setSingleLine(true); ta.setEllipsize(android.text.TextUtils.TruncateAt.END);
            ht.addView(ta);
        }
        head.addView(ht, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView x = Nv119Menu.tv(c, "\u2715", 18, TXT, true);
        x.setGravity(Gravity.CENTER);
        x.setBackground(box(c, 0x2EFFFFFF, 20, LINE));
        x.setContentDescription(t("dic153_close"));
        x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { close(); } });
        head.addView(x, new LinearLayout.LayoutParams(dp(c, 40), dp(c, 40)));
        col.addView(head);


        final LinearLayout tabs = new LinearLayout(c);
        tabs.setBackground(box(c, PILL, 22, 0));
        tabs.setPadding(dp(c, 4), dp(c, 4), dp(c, 4), dp(c, 4));
        col.addView(tabs, new LinearLayout.LayoutParams(-1, dp(c, 46)));
        final ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        final LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, dp(c, 12), 0, dp(c, 6));
        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        final String[] names = {t("pm119_details"), t("pm119_eq"), t("pm119_style")};
        final TextView[] tv = new TextView[3];
        final Runnable[] show = {null};
        show[0] = new Runnable() { public void run() {
            for (int i = 0; i < 3; i++) {
                boolean on = i == tab;
                tv[i].setTextColor(on ? 0xFFFFFFFF : SUB);
                tv[i].setBackground(on ? box(c, ACC, 19, 0) : null);
            }
            SYNC.clear();
            body.removeAllViews();
            try {
                if (tab == 0) details(c, body, md);
                else if (tab == 1) eq(c, body);
                else style(c, body);
            } catch (Throwable e) { Log.w(TAG, "tab", e); }
            sv.scrollTo(0, 0);
        }};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            tv[i] = Nv119Menu.tv(c, names[i], 14.5f, SUB, true);
            tv[i].setGravity(Gravity.CENTER);
            tv[i].setSingleLine(true);
            tabs.addView(tv[i], new LinearLayout.LayoutParams(0, -1, 1f));
            tv[i].setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tab = k; show[0].run(); } });
        }
        show[0].run();
        return outer;
    }

    static LinearLayout card(Context c, LinearLayout body) { return Nv119Menu.card(c, body); }

    static void tint(SeekBar sb) {
        try {
            sb.setProgressTintList(android.content.res.ColorStateList.valueOf(ACC_HI));
            sb.setThumbTintList(android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
            sb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF6A60A0));
        } catch (Throwable ignored) {}
    }


    static void details(final Context c, LinearLayout body, final MediaMetadata md) { Nv154DiFx.details(c, body, md, SYNC); }

    static void eq(final Context c, LinearLayout body) { Nv154DiFx.eq(c, body); }


    static volatile FrameLayout outer;
    static final List<View> STACK = new ArrayList<View>();


    static void push(View page) {
        FrameLayout o = outer;
        if (o == null || page == null) return;
        Context c = o.getContext();
        View layer = page;
        if (page.getBackground() == null) {
            FrameLayout f = new FrameLayout(c);
            GradientDrawable bg = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{BG_TOP, BG_BOT});
            bg.setCornerRadius(dp(c, 28));
            bg.setStroke(Math.max(1, dp(c, 1)), LINE);
            f.setBackground(bg);
            f.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 12));
            f.setClipToOutline(true);
            f.addView(page, new FrameLayout.LayoutParams(-1, -1));
            layer = f;
        }
        layer.setClickable(true);
        View under = o.getChildAt(o.getChildCount() - 1);
        if (under != null) under.setVisibility(View.INVISIBLE);
        Nv154DiFx.SUBSYNC.clear();
        o.addView(layer, new FrameLayout.LayoutParams(-1, -1));
        STACK.add(layer);
    }


    static void pop() {
        FrameLayout o = outer;
        Nv154DiFx.SUBSYNC.clear();
        Nv154DiFx.releaseAb();
        if (o == null || STACK.isEmpty()) return;
        View top = STACK.remove(STACK.size() - 1);
        try { o.removeView(top); } catch (Throwable t) { Log.w(TAG, "pop", t); }
        View under = o.getChildAt(o.getChildCount() - 1);
        if (under != null) under.setVisibility(View.VISIBLE);
    }

    static void clearStack() {
        STACK.clear();
        outer = null;
        Nv154DiFx.SUBSYNC.clear();
        Nv154DiFx.releaseAb();
    }


    static void style(final Context a, final LinearLayout body) {
        LinearLayout g = card(a, body);
        final TextView[] val = new TextView[2];
        for (int i = 0; i < 2; i++) {
            final int k = i;
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(a, 14), dp(a, 8), dp(a, 10), dp(a, 8));
            Nv119Menu.Ico ic = new Nv119Menu.Ico(a, i == 0 ? "tempo" : "note", TXT);
            ic.setBackground(box(a, 0x24FFFFFF, 12, 0));
            r.addView(ic, new LinearLayout.LayoutParams(dp(a, 36), dp(a, 36)));
            TextView tt = Nv119Menu.tv(a, t(i == 0 ? "pm119_tempo" : "pm119_pitch"), 15.5f, TXT, true);
            tt.setPadding(dp(a, 14), 0, 0, 0);
            r.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView minus = Nv119Menu.stepBtn(a, "\u2212"), plus = Nv119Menu.stepBtn(a, "+");
            val[i] = Nv119Menu.tv(a, "", 15, TXT, true);
            val[i].setGravity(Gravity.CENTER);
            r.addView(minus, new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
            r.addView(val[i], new LinearLayout.LayoutParams(dp(a, 72), -2));
            r.addView(plus, new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
            View.OnClickListener step = new View.OnClickListener() { public void onClick(View v) {
                int dir = ((TextView) v).getText().toString().equals("+") ? 1 : -1;
                if (k == 0) Nv119Menu.sp().edit().putFloat("fx119_tempo", Nv153DiFxPure.tempoStep(Nv119Menu.tempo(), dir)).apply();
                else Nv119Menu.sp().edit().putInt("fx119_semi", Nv153DiFxPure.semiStep(Nv119Menu.semis(), dir)).apply();
                Nv119Menu.showVals(val);
                Nv119Menu.applyParams();
            }};
            minus.setOnClickListener(step); plus.setOnClickListener(step);
            if (i == 1) {
                LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 1)));
                ll.leftMargin = dp(a, 60);
                g.addView(Nv119Menu.line(a), ll);
            }
            g.addView(r);
        }
        TextView reset = Nv119Menu.tv(a, t("pm119_reset"), 14, ACC_HI, true);
        reset.setPadding(dp(a, 64), dp(a, 4), dp(a, 14), dp(a, 10));
        reset.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv119Menu.sp().edit().putFloat("fx119_tempo", 1f).putInt("fx119_semi", 0).apply();
            Nv119Menu.showVals(val); Nv119Menu.applyParams();
        }});
        g.addView(reset);
        Nv119Menu.showVals(val);

        final List<View> cards = new ArrayList<View>();
        LinearLayout rowL = null;
        for (int i = 0; i < Nv119Menu.ST_T.length; i++) {
            if (i % 2 == 0) {
                rowL = new LinearLayout(a);
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
                rl.bottomMargin = dp(a, 10);
                body.addView(rowL, rl);
            }
            final int k = i;
            LinearLayout cc = new LinearLayout(a);
            cc.setOrientation(LinearLayout.VERTICAL);
            cc.setPadding(dp(a, 14), dp(a, 12), dp(a, 12), dp(a, 14));
            cc.addView(Nv119Menu.tv(a, Nv119Menu.ST_T[i], 15.5f, TXT, true));
            TextView s = Nv119Menu.tv(a, Nv119Menu.ST_S[i], 12.5f, SUB, false);
            s.setPadding(0, dp(a, 3), 0, 0);
            cc.addView(s);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -1, 1f);
            if (i % 2 == 0) cl.rightMargin = dp(a, 5); else cl.leftMargin = dp(a, 5);
            rowL.addView(cc, cl);
            cards.add(cc);
            cc.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                Nv119Fx.style = k;
                Nv119Menu.sp().edit().putInt("fx119_style", k).apply();
                Nv119Menu.paint(a, cards);
                Nv119Menu.applyParams();
            }});
        }
        Nv119Menu.paint(a, cards);
        final int[] last = {Nv119Fx.style(), 0, 0};
        SYNC.add(new Runnable() { public void run() {
            Nv119Menu.showVals(val);
            int st = Nv119Fx.style();
            if (st != last[0]) { last[0] = st; Nv119Menu.paint(a, cards); }
        }});
    }
}
