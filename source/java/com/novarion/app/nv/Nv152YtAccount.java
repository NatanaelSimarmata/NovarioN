package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import com.novarion.app.nv.Nv140Yt.*;
import java.util.List;

/**
 * 1.23 vc23 worker "yt" (C3): the YouTube mode Account tab, laid out like the official YouTube app's "Anda" page
 * (tasks/next-1.23-yt-account-official.jpg) instead of the plain list:
 *   big round photo + large bold name + @handle, dark filled "Lihat channel" pill (own channel page inside the mode),
 *   "Histori ›" header (opens the full history list, remove still available) + horizontal shelf (16:9 thumb, duration badge,
 *   2-line title, channel, ⋯ = the usual video menu + "Hapus dari histori tontonan"),
 *   "Koleksi" rows with a stacked-card thumbnail of the newest item: Video yang disukai, Tonton nanti, Video Anda, Download.
 * Not shown (Nova / decision 21:39): "Dapatkan Premium", YouTube's own Recap banner. "Sign out of YouTube" is deleted (C4, Nova).
 * Data: the same Nv140YtApi calls the old list used (history / liked / watchLater), "Video Anda" = the user's uploads playlist
 * (UU + channel id, signed-in browse so private/unlisted uploads of the owner are included when YouTube returns them),
 * Downloads = Nv140DlStore. Everything loads in the background; refreshed when the tab is shown again after 60 s.
 */
final class Nv152YtAccount {
    private Nv152YtAccount() {}

    static final String TAG = "Nv152YtAcc";
    static final long STALE_MS = 60000;

    static int dp(Context c, float v) { return Nv140UiKit.dp(c, v); }
    static String t(String k) { return Nv105T.t(k); }

    /** Root view of the tab body (replaces Nv140UiPages.account's list). */
    static View build(final Nv140UiPages.Host h) {
        final Activity a = h.act();
        final Nv140UiKit.Pal p = h.pal();
        final Page pg = new Page(h);
        return pg;
    }

    static final class Page extends FrameLayout {
        final Nv140UiPages.Host h; final Activity a; final Nv140UiKit.Pal p; final Context c;
        final ImageView photo; final TextView name, handle;
        final LinearLayout shelf; final HorizontalScrollView shelfScroll; final TextView shelfMsg;
        final Coll liked, wl, yours, dl;
        long loadedAt;
        int gen;

        Page(Nv140UiPages.Host host) {
            super(host.act());
            h = host; a = host.act(); p = host.pal(); c = a.getApplicationContext();
            Nv177YtTheme.apply(this, p.bg, p.dark);   // r22 task 10: full theme imagery
            ScrollView sv = new ScrollView(a);
            sv.setFillViewport(true);
            sv.setVerticalScrollBarEnabled(false);
            addView(sv, new LayoutParams(-1, -1));
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            sv.addView(col, new ScrollView.LayoutParams(-1, -2));

            // ---- header with the soft top gradient of the official page
            LinearLayout head = new LinearLayout(a);
            head.setOrientation(LinearLayout.VERTICAL);
            head.setBackground(new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM,
                    p.dark ? new int[]{0xCC1C2A31, p.bg & 0x00FFFFFF} : new int[]{0xCCE3F3FA, p.bg & 0x00FFFFFF}));   // r22: fade into imagery
            head.setPadding(dp(a, 16), dp(a, 18), dp(a, 16), dp(a, 8));
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            photo = Nv140UiKit.circle(a, p.ph);
            row.addView(photo, new LinearLayout.LayoutParams(dp(a, 72), dp(a, 72)));
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams txl = new LinearLayout.LayoutParams(0, -2, 1f); txl.leftMargin = dp(a, 16);
            name = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 24f, p.text, false), 2);
            name.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
            tx.addView(name);
            handle = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 13.5f, p.text2, false), 1);
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-2, -2); hl.topMargin = dp(a, 4);
            tx.addView(handle, hl);
            row.addView(tx, txl);
            head.addView(row);
            TextView vc = Nv140UiKit.tv(a, t("yt152_view_ch"), 15f, p.dark ? 0xFF0F0F0F : 0xFFFFFFFF, true);
            vc.setGravity(Gravity.CENTER);
            Nv140UiKit.press(vc, p, p.dark ? 0xFFF1F1F1 : 0xFF0F2B2D, dp(a, 22));
            vc.setOnClickListener(new OnClickListener() { public void onClick(View v) { openOwnChannel(); } });
            LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(-1, dp(a, 44)); vl.topMargin = dp(a, 16);
            head.addView(vc, vl);
            col.addView(head);

            // ---- Histori ›
            LinearLayout hh = header(t("yt140_history"), true);
            hh.setOnClickListener(new OnClickListener() { public void onClick(View v) { openList(0); } });
            col.addView(hh);
            FrameLayout shelfBox = new FrameLayout(a);
            shelfScroll = new HorizontalScrollView(a);
            shelfScroll.setHorizontalScrollBarEnabled(false);
            shelfScroll.setClipToPadding(false);
            shelfScroll.setPadding(dp(a, 12), 0, dp(a, 12), 0);
            shelf = new LinearLayout(a);
            shelfScroll.addView(shelf);
            shelfBox.addView(shelfScroll, new LayoutParams(-1, -2));
            shelfMsg = Nv140UiKit.tv(a, "", 14f, p.text2, false);
            shelfMsg.setPadding(dp(a, 16), dp(a, 18), dp(a, 16), dp(a, 18));
            shelfMsg.setVisibility(GONE);
            shelfMsg.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (shelfErr) loadHistory(gen); } });
            shelfBox.addView(shelfMsg, new LayoutParams(-1, -2));
            col.addView(shelfBox, new LinearLayout.LayoutParams(-1, -2));

            // ---- Koleksi
            LinearLayout kh = header(t("yt152_coll"), false);
            LinearLayout.LayoutParams kl = new LinearLayout.LayoutParams(-1, -2); kl.topMargin = dp(a, 14);
            col.addView(kh, kl);
            liked = new Coll(this, 1, "like", t("yt140_liked"));
            wl = new Coll(this, 2, "clock", t("yt140_wl"));
            yours = new Coll(this, 3, "play", t("yt152_yours"));
            dl = new Coll(this, 4, "download", t("yt140_dl"));
            col.addView(liked.root); col.addView(wl.root); col.addView(yours.root); col.addView(dl.root);
            View sp = new View(a);
            col.addView(sp, new LinearLayout.LayoutParams(-1, dp(a, 24)));
            placeholders();
        }

        boolean shelfErr;

        LinearLayout header(String title, boolean chevron) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(a, 16), dp(a, 14), dp(a, 12), dp(a, 10));
            TextView tv = Nv140UiKit.tv(a, title, 20f, p.text, false);
            tv.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
            r.addView(tv);
            if (chevron) {
                Nv152Yt.Ic ch = Nv152Yt.icon(a, "chev", p.text);
                r.addView(ch, new LinearLayout.LayoutParams(dp(a, 24), dp(a, 24)));
                Nv140UiKit.press(r, p, 0, 0);
            }
            return r;
        }

        @Override protected void onVisibilityChanged(View changed, int vis) {
            super.onVisibilityChanged(changed, vis);
            if (vis == VISIBLE && isShown()) refreshIfStale();
        }
        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); refreshIfStale(); }

        void refreshIfStale() {
            if (loadedAt != 0 && SystemClock.uptimeMillis() - loadedAt < STALE_MS) return;
            loadedAt = SystemClock.uptimeMillis();
            load();
        }

        void load() {
            final int g = ++gen;
            fillAccount();
            loadHistory(g);
            liked.load(g); wl.load(g); yours.load(g); dl.load(g);
        }

        // ---------------------------------------------------------------- account header
        void fillAccount() {
            Account ac = Nv140UiPages.ACCOUNT;
            if (ac != null) { showAccount(ac); return; }
            handle.setText("…");
            Nv140UiKit.bg(new Nv140UiKit.Job<Res<Account>>() { public Res<Account> run() { return Nv140YtApi.account(c); } },
                new Nv140UiKit.Done<Res<Account>>() { public void on(Res<Account> r) {
                    if (r != null && r.ok && r.v != null) { Nv140UiPages.ACCOUNT = r.v; showAccount(r.v); yours.load(gen); }
                    else handle.setText(Nv140UiKit.errText(r));
                }});
        }

        void showAccount(Account ac) {
            name.setText(ac.name == null ? "" : ac.name);
            String hd = ac.handle != null && ac.handle.length() > 0 ? ac.handle : ac.email;   // channelHandle already carries the "@"
            handle.setText(hd == null ? "" : hd);
            handle.setVisibility(hd == null || hd.length() == 0 ? GONE : VISIBLE);
            Nv140UiKit.img(photo, ac.thumb, dp(a, 72));
        }

        void openOwnChannel() {
            Account ac = Nv140UiPages.ACCOUNT;
            if (ac == null || ac.channelId == null || ac.channelId.length() == 0) { Nv140UiKit.toast(t("yt152_no_ch")); return; }
            try { h.push(Nv140UiPages.channel(h, ac.channelId)); } catch (Throwable e) { Log.w(TAG, "channel", e); Nv140UiKit.toast(t("yt140_notyet")); }
        }

        // ---------------------------------------------------------------- Histori shelf
        void placeholders() {
            shelf.removeAllViews();
            for (int i = 0; i < 3; i++) {
                View ph = new View(a);
                ph.setBackground(Nv140UiKit.round(p.ph, dp(a, 10)));
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(dp(a, 168), dp(a, 94)); l.leftMargin = dp(a, 4); l.rightMargin = dp(a, 4); l.bottomMargin = dp(a, 56);
                shelf.addView(ph, l);
            }
        }

        void loadHistory(final int g) {
            shelfErr = false;
            if (shelf.getChildCount() == 0) placeholders();
            Nv140UiKit.bg(new Nv140UiKit.Job<Res<Nv140Yt.Page<Video>>>() { public Res<Nv140Yt.Page<Video>> run() { return Nv140YtApi.history(c, null); } },
                new Nv140UiKit.Done<Res<Nv140Yt.Page<Video>>>() { public void on(Res<Nv140Yt.Page<Video>> r) {
                    if (g != gen) return;
                    shelf.removeAllViews();
                    if (r == null || !r.ok || r.v == null) {
                        shelfErr = true;
                        shelfMsg.setText(Nv140UiKit.errText(r) + " · " + t("yt140_retry"));
                        shelfMsg.setVisibility(VISIBLE); return;
                    }
                    int n = 0;
                    for (Video v : r.v.items) { if (v == null || v.id == null || v.shorts) continue; shelf.addView(card(v)); if (++n >= 20) break; }
                    if (n == 0) { shelfMsg.setText(t("yt152_hist_empty")); shelfMsg.setVisibility(VISIBLE); }
                    else { shelfMsg.setVisibility(GONE); shelfScroll.scrollTo(0, 0); }
                }});
        }

        View card(final Video v) {
            final LinearLayout cd = new LinearLayout(a);
            cd.setOrientation(LinearLayout.VERTICAL);
            int w = dp(a, 168);
            FrameLayout th = new FrameLayout(a);
            ImageView iv = new ImageView(a);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackgroundColor(p.ph);
            th.addView(iv, new LayoutParams(-1, -1));
            TextView b = Nv140UiKit.badge(a);
            b.setTextSize(11f);
            Nv140UiKit.setBadge(b, v);
            LayoutParams bl = new LayoutParams(-2, -2, Gravity.END | Gravity.BOTTOM); bl.rightMargin = dp(a, 6); bl.bottomMargin = dp(a, 6);
            th.addView(b, bl);
            roundClip(th, dp(a, 10));
            cd.addView(th, new LinearLayout.LayoutParams(w, dp(a, 94)));
            Nv140UiKit.img(iv, v.thumb, w);
            LinearLayout tr = new LinearLayout(a);
            TextView title = Nv140UiKit.lines(Nv140UiKit.tv(a, v.title == null ? "" : v.title, 14f, p.text, false), 2);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.topMargin = dp(a, 8);
            tr.addView(title, tl);
            Nv152Yt.Ic more = Nv152Yt.icon(a, "more_h", p.text);
            more.setPadding(dp(a, 6), dp(a, 6), dp(a, 6), dp(a, 6));
            more.setContentDescription(t("yt140_more"));
            Nv140UiKit.press(more, p, 0, dp(a, 16));
            more.setOnClickListener(new OnClickListener() { public void onClick(View x) { histMenu(v, cd); } });
            LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(dp(a, 32), dp(a, 32)); ml.topMargin = dp(a, 2);
            tr.addView(more, ml);
            cd.addView(tr, new LinearLayout.LayoutParams(w, -2));
            TextView ch = Nv140UiKit.lines(Nv140UiKit.tv(a, v.channel == null ? "" : v.channel, 12.5f, p.text2, false), 1);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(w, -2); cl.topMargin = dp(a, 3);
            cd.addView(ch, cl);
            cd.setOnClickListener(new OnClickListener() { public void onClick(View x) { Nv140UiActions.openVideo(a, v); } });
            cd.setOnLongClickListener(new OnLongClickListener() { public boolean onLongClick(View x) { histMenu(v, cd); return true; } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, -2); lp.leftMargin = dp(a, 4); lp.rightMargin = dp(a, 4); lp.bottomMargin = dp(a, 4);
            cd.setLayoutParams(lp);
            return cd;
        }

        void histMenu(Video v, final View cardView) {
            Nv140UiActions.menu(a, p, v, new Nv140UiList.Remover() {
                public String label() { return t("yt140_m_rm_hist"); }
                public Res<Boolean> remove(Video x) { return Nv140YtApi.removeHistory(c, x); }
            }, new Runnable() { public void run() {
                try { shelf.removeView(cardView); if (shelf.getChildCount() == 0) { shelfMsg.setText(t("yt152_hist_empty")); shelfMsg.setVisibility(VISIBLE); } } catch (Throwable ignored) {}
            }});
        }

        // ---------------------------------------------------------------- lists (same pages + removers as before)
        void openList(int which) {
            try {
                if (which == 0) h.push(Nv140UiPages.page(h, t("yt140_history"), Nv140UiPages.listOf(h,
                        new Nv140UiList.Loader() { public Res<Nv140Yt.Page<Video>> load(String cont) { return Nv140YtApi.history(c, cont); } },
                        new Nv140UiList.Remover() {
                            public String label() { return t("yt140_m_rm_hist"); }
                            public Res<Boolean> remove(Video x) { return Nv140YtApi.removeHistory(c, x); }
                        })));
                else if (which == 1) h.push(Nv140UiPages.page(h, t("yt140_liked"), Nv140UiPages.listOf(h,
                        new Nv140UiList.Loader() { public Res<Nv140Yt.Page<Video>> load(String cont) { return Nv140YtApi.liked(c, cont); } },
                        new Nv140UiList.Remover() {
                            public String label() { return t("yt140_m_rm_like"); }
                            public Res<Boolean> remove(Video x) { return Nv140YtApi.rate(c, x.id, 0); }
                        })));
                else if (which == 2) h.push(Nv140UiPages.page(h, t("yt140_wl"), Nv140UiPages.listOf(h,
                        new Nv140UiList.Loader() { public Res<Nv140Yt.Page<Video>> load(String cont) { return Nv140YtApi.watchLater(c, cont); } },
                        new Nv140UiList.Remover() {
                            public String label() { return t("yt140_m_rm_wl"); }
                            public Res<Boolean> remove(Video x) { return Nv140YtApi.saveTo(c, "WL", x.id, false); }
                        })));
                else if (which == 3) {
                    final String up = uploadsId();
                    if (up == null) { Nv140UiKit.toast(t("yt152_no_ch")); return; }
                    h.push(Nv140UiPages.page(h, t("yt152_yours"), Nv140UiPages.listOf(h,
                            new Nv140UiList.Loader() { public Res<Nv140Yt.Page<Video>> load(String cont) { return uploads(c, up, cont); } }, null)));
                } else {
                    View dlv;
                    try { dlv = Nv140YtDl.listView(a); } catch (Throwable e) { Log.w(TAG, "dl list", e); dlv = null; }
                    if (dlv == null) { TextView e = Nv140UiKit.tv(a, t("yt140_notyet"), 15f, p.text2, false); e.setGravity(Gravity.CENTER); dlv = e; }
                    if (dlv.getParent() instanceof ViewGroup) ((ViewGroup) dlv.getParent()).removeView(dlv);
                    h.push(Nv140UiPages.page(h, t("yt140_dl"), dlv));
                }
            } catch (Throwable e) { Log.w(TAG, "open " + which, e); }
        }

        String uploadsId() {
            Account ac = Nv140UiPages.ACCOUNT;
            if (ac == null || ac.channelId == null || !ac.channelId.startsWith("UC") || ac.channelId.length() < 3) return null;
            return "UU" + ac.channelId.substring(2);
        }
    }

    static Res<Nv140Yt.Page<Video>> uploads(Context c, String uu, String cont) {
        try { return Nv140YtApi.browseVideos(c, "VL" + uu, null, cont, true); }
        catch (Throwable t) { Log.w(TAG, "uploads", t); return Res.err("parse", t("yt140_err")); }
    }

    static void roundClip(View v, final float r) {
        v.setOutlineProvider(new ViewOutlineProvider() { public void getOutline(View x, Outline o) { o.setRoundRect(0, 0, x.getWidth(), x.getHeight(), r); } });
        v.setClipToOutline(true);
    }

    // ==================================================================== a "Koleksi" row
    static final class Coll {
        final Page pg; final int which; final LinearLayout root; final ImageView thumb; final TextView title, sub; final View back1;
        Video first;
        Coll(final Page pg, final int which, String icon, String label) {
            this.pg = pg; this.which = which;
            final Activity a = pg.a; final Nv140UiKit.Pal p = pg.p;
            root = new LinearLayout(a);
            root.setGravity(Gravity.CENTER_VERTICAL);
            root.setPadding(dp(a, 16), dp(a, 8), dp(a, 4), dp(a, 8));
            Nv140UiKit.press(root, p, 0, 0);
            // stacked-card thumbnail: a lighter card peeking above the 16:9 image (official look)
            FrameLayout box = new FrameLayout(a);
            back1 = new View(a);
            back1.setBackground(Nv140UiKit.round(p.dark ? 0xFF3A3A3A : 0xFFD9D2C8, dp(a, 8)));
            LayoutParamsF b1 = new LayoutParamsF(dp(a, 136), dp(a, 10), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            box.addView(back1, b1);
            FrameLayout img = new FrameLayout(a);
            thumb = new ImageView(a);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumb.setBackgroundColor(p.ph);
            img.addView(thumb, new FrameLayout.LayoutParams(-1, -1));
            Nv152Yt.Ic ic = Nv152Yt.icon(a, icon, 0xFFFFFFFF);
            ic.setPadding(dp(a, 5), dp(a, 5), dp(a, 5), dp(a, 5));
            ic.setBackground(Nv140UiKit.round(0x99000000, dp(a, 14)));
            FrameLayout.LayoutParams il = new FrameLayout.LayoutParams(dp(a, 28), dp(a, 28), Gravity.END | Gravity.BOTTOM); il.rightMargin = dp(a, 6); il.bottomMargin = dp(a, 6);
            img.addView(ic, il);
            roundClip(img, dp(a, 10));
            FrameLayout.LayoutParams imgl = new FrameLayout.LayoutParams(dp(a, 152), dp(a, 86), Gravity.BOTTOM); imgl.topMargin = dp(a, 5);
            box.addView(img, imgl);
            root.addView(box, new LinearLayout.LayoutParams(dp(a, 152), dp(a, 91)));
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams txl = new LinearLayout.LayoutParams(0, -2, 1f); txl.leftMargin = dp(a, 16);
            title = Nv140UiKit.lines(Nv140UiKit.tv(a, label, 16f, p.text, false), 2);
            tx.addView(title);
            sub = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 13f, p.text2, false), 1);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2); sl.topMargin = dp(a, 4);
            tx.addView(sub, sl);
            root.addView(tx, txl);
            Nv152Yt.Ic more = Nv152Yt.icon(a, "more_h", p.text);
            more.setPadding(dp(a, 10), dp(a, 10), dp(a, 10), dp(a, 10));
            more.setContentDescription(t("yt140_more"));
            Nv140UiKit.press(more, p, 0, dp(a, 20));
            more.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { menu(); } });
            root.addView(more, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
            root.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pg.openList(which); } });
            root.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
            if (which == 1 || which == 2) sub.setText(t("yt152_private"));
            if (which == 4) sub.setText(t("yt152_dl_sub"));
        }

        /** ⋯ of a Koleksi row: Buka (the list) / Putar (newest video of the list). */
        void menu() {
            final Activity a = pg.a; final Nv140UiKit.Pal p = pg.p;
            try {
                LinearLayout col = new LinearLayout(a);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setPadding(0, dp(a, 8), 0, dp(a, 8));
                final android.app.Dialog[] d = new android.app.Dialog[1];
                col.addView(Nv140UiActions.sheetRow(a, p, "channel", t("yt152_open"), new View.OnClickListener() { public void onClick(View x) { d[0].dismiss(); pg.openList(which); } }));
                if (first != null && which != 4) col.addView(Nv140UiActions.sheetRow(a, p, "arrow_ul", t("yt152_play"), new View.OnClickListener() { public void onClick(View x) {
                    d[0].dismiss(); Nv140UiActions.openVideo(a, first);
                }}));
                d[0] = Nv140UiActions.sheet(a, p, col);
                d[0].show();
            } catch (Throwable e) { Log.w(TAG, "coll menu", e); }
        }

        void load(final int g) {
            final Context c = pg.c;
            if (which == 4) {
                Nv140UiKit.bg(new Nv140UiKit.Job<Object[]>() { public Object[] run() {
                    List<Nv140DlStore.Item> it = Nv140DlStore.load(c);
                    Bitmap bm = null; String url = null;
                    Nv140DlStore.Item newest = null;
                    for (Nv140DlStore.Item x : it) if (newest == null || x.ts > newest.ts) newest = x;
                    if (newest != null) {
                        if (newest.thumbFile != null) try { bm = BitmapFactory.decodeFile(newest.thumbFile); } catch (Throwable ignored) {}
                        if (bm == null) url = newest.thumbUrl;
                    }
                    return new Object[]{it.size(), bm, url};
                }}, new Nv140UiKit.Done<Object[]>() { public void on(Object[] r) {
                    if (g != pg.gen || r == null) return;
                    int n = (Integer) r[0];
                    sub.setText(n == 0 ? t("yt152_dl_sub") : n == 1 ? t("yt152_one_video") : Nv105T.f("yt152_n_videos", n));
                    if (r[1] != null) { thumb.setTag(null); thumb.setImageBitmap((Bitmap) r[1]); }
                    else if (r[2] != null) Nv140UiKit.img(thumb, (String) r[2], dp(pg.a, 152));
                }});
                return;
            }
            final String up = which == 3 ? pg.uploadsId() : null;
            if (which == 3 && up == null) { sub.setText(""); return; }
            Nv140UiKit.bg(new Nv140UiKit.Job<Res<Nv140Yt.Page<Video>>>() { public Res<Nv140Yt.Page<Video>> run() {
                if (which == 1) return Nv140YtApi.liked(c, null);
                if (which == 2) return Nv140YtApi.watchLater(c, null);
                return uploads(c, up, null);
            }}, new Nv140UiKit.Done<Res<Nv140Yt.Page<Video>>>() { public void on(Res<Nv140Yt.Page<Video>> r) {
                if (g != pg.gen) return;
                first = null;
                if (r != null && r.ok && r.v != null) for (Video v : r.v.items) if (v != null && v.id != null) { first = v; break; }
                if (first != null) Nv140UiKit.img(thumb, first.thumb, dp(pg.a, 152));
                else { thumb.setImageDrawable(null); thumb.setTag(null); }
                if (which == 3) sub.setText(first == null ? "" : (Nv140UiPages.ACCOUNT != null && Nv140UiPages.ACCOUNT.handle != null ? Nv140UiPages.ACCOUNT.handle : ""));
            }});
        }
    }

    static final class LayoutParamsF extends FrameLayout.LayoutParams {
        LayoutParamsF(int w, int h, int g) { super(w, h, g); }
    }
}
