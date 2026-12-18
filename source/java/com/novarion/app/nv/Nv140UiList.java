package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.novarion.app.nv.Nv140Yt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.03 vc40 worker "ui": infinite video list (ListView + view recycling; RecyclerView is not in the app).
 * Big cards (Beranda / Subscriber / search / channel) or compact rows (History, Tonton nanti, Disukai).
 * Consecutive Shorts of a page are grouped into one horizontal "Shorts" shelf. Loading / error / empty states in
 * Indonesian with "Coba lagi"; never crashes on API errors (stubs return Res.err until the core worker lands).
 */
final class Nv140UiList extends FrameLayout {

    interface Loader { Res<Page<Video>> load(String cont); }
    /** Optional per-list remove action (WL / Liked): returns the menu label, or null when not removable. */
    interface Remover { String label(); Res<Boolean> remove(Video v); }

    static final int T_VIDEO = 0, T_SHELF = 1;

    final Activity a;
    final Nv140UiKit.Pal p;
    final boolean compact;
    Loader loader;
    Remover remover;
    final ListView lv;
    final Ad ad = new Ad();
    final List<Object> rows = new ArrayList<Object>();   // Video or List<Video> (shelf)
    final LinearLayout state;        // loading / error / empty (shown instead of the list)
    final TextView stTitle, stBtn;
    final ProgressBar stSpin;
    final FrameLayout footer;
    String cont;
    boolean loading, started, end;
    int gen;
    String emptyText;
    Runnable onLoaded;

    Nv140UiList(Activity a, Nv140UiKit.Pal p, boolean compact, Loader l) {
        super(a);
        this.a = a; this.p = p; this.compact = compact; this.loader = l;
        Nv177YtTheme.apply(this, p.bg, p.dark);   // r22 task 10: full theme imagery behind the feed
        lv = new ListView(a);
        lv.setDivider(null);
        lv.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        lv.setCacheColorHint(Color.TRANSPARENT);
        lv.setVerticalScrollBarEnabled(false);
        lv.setClipToPadding(false);
        footer = new FrameLayout(a);
        ProgressBar fp = new ProgressBar(a);
        try { fp.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Nv140UiKit.RED)); } catch (Throwable ignored) {}
        footer.addView(fp, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        footer.setLayoutParams(new AbsListView.LayoutParams(-1, dp(64)));
        footer.setVisibility(View.GONE);
        lv.addFooterView(footer, null, false);
        lv.setAdapter(ad);
        lv.setOnScrollListener(new AbsListView.OnScrollListener() {
            public void onScrollStateChanged(AbsListView v, int s) {}
            public void onScroll(AbsListView v, int first, int vis, int total) {
                if (!loading && !end && cont != null && total > 0 && first + vis >= total - 4) more();
            }
        });
        addView(lv, new LayoutParams(-1, -1));

        state = new LinearLayout(a);
        state.setOrientation(LinearLayout.VERTICAL);
        state.setGravity(Gravity.CENTER);
        state.setPadding(dp(32), dp(32), dp(32), dp(32));
        stSpin = new ProgressBar(a);
        try { stSpin.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Nv140UiKit.RED)); } catch (Throwable ignored) {}
        state.addView(stSpin, new LinearLayout.LayoutParams(dp(36), dp(36)));
        stTitle = Nv140UiKit.tv(a, "", 15f, p.text2, false);
        stTitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2); tl.topMargin = dp(12);
        state.addView(stTitle, tl);
        stBtn = Nv140UiKit.tv(a, Nv140UiKit.t("yt140_retry").toUpperCase(), 14f, 0xFF065FD4, true);
        if (p.dark) stBtn.setTextColor(0xFF3EA6FF);
        stBtn.setPadding(dp(16), dp(10), dp(16), dp(10));
        Nv140UiKit.press(stBtn, p, 0, dp(4));
        stBtn.setOnClickListener(new OnClickListener() { public void onClick(View v) { reload(); } });
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2); bl.topMargin = dp(8);
        state.addView(stBtn, bl);
        addView(state, new LayoutParams(-1, -1));
        state.setVisibility(View.GONE);
    }

    int dp(float v) { return Nv140UiKit.dp(a, v); }

    /** Header view (chips / channel avatars / channel header) scrolled with the list. */
    void header(View h) { lv.addHeaderView(h, null, false); }

    /** Load the first page once (lazy, on first show). */
    void start() { if (!started) reload(); }

    Runnable onStart;

    void reload() {
        started = true;
        if (onStart != null) { try { onStart.run(); } catch (Throwable ignored) {} }
        gen++;
        rows.clear(); cont = null; end = false; loading = false;
        ad.notifyDataSetChanged();
        showState(true, null, false);
        load(null);
    }

    void more() { if (cont != null) load(cont); }

    void load(final String c) {
        if (loading || loader == null) return;
        loading = true;
        final int g = gen;
        if (c != null) footer.setVisibility(View.VISIBLE);
        final Loader l = loader;
        Nv140UiKit.bg(new Nv140UiKit.Job<Res<Page<Video>>>() { public Res<Page<Video>> run() { return l.load(c); } },
                new Nv140UiKit.Done<Res<Page<Video>>>() { public void on(Res<Page<Video>> r) {
                    if (g != gen) return;
                    loading = false;
                    footer.setVisibility(View.GONE);
                    if (r == null || !r.ok || r.v == null) {
                        if (c == null) showState(false, Nv140UiKit.t("yt140_err") + "\n" + Nv140UiKit.errText(r), true);
                        else { end = true; Nv140UiKit.toast(Nv140UiKit.errText(r)); }
                        return;
                    }
                    append(r.v.items);
                    cont = r.v.cont;
                    if (cont == null || (c != null && (r.v.items == null || r.v.items.isEmpty()))) end = true;
                    if (rows.isEmpty()) showState(false, emptyText != null ? emptyText : Nv140UiKit.t("yt140_empty"), c == null);
                    else state.setVisibility(View.GONE);
                    if (onLoaded != null) { try { onLoaded.run(); } catch (Throwable ignored) {} }
                    if (c == null && r.v.chips != null && chipsCb != null) { if (chipNames == null) { chipNames = r.v.chips; chipConts = r.v.chipConts; } chipsCb.on(r.v.chips); }
                    // short first page: keep filling
                    if (!end && rows.size() < 6) more();
                }});
    }

    Nv140UiKit.Done<List<String>> chipsCb;
    // coordinator vc40: chip name -> continuation (from the first home page)
    List<String> chipNames, chipConts;
    String chipContFor(String name) {
        if (chipNames == null || chipConts == null || name == null) return null;
        for (int i = 0; i < chipNames.size() && i < chipConts.size(); i++) {
            String n = chipNames.get(i); if (n != null && n.trim().equals(name.trim())) return chipConts.get(i);
        }
        return null;
    }

    void append(List<Video> items) {
        if (items == null) return;
        List<Video> shelf = null;
        for (Video v : items) {
            if (v != null && v.nvHead != null) { rows.add(Nv157YtUi.head(a, p, v)); shelf = null; continue; }   // r6-yt filler header
            if (v == null || v.id == null) continue;
            if (v.shorts && !compact) {
                if (shelf == null) { shelf = new ArrayList<Video>(); rows.add(shelf); }
                shelf.add(v);
            } else rows.add(v);
        }
        ad.notifyDataSetChanged();
    }

    void showState(boolean spin, String msg, boolean retry) {
        state.setVisibility(View.VISIBLE);
        stSpin.setVisibility(spin ? View.VISIBLE : View.GONE);
        stTitle.setVisibility(msg == null ? View.GONE : View.VISIBLE);
        stTitle.setText(msg == null ? "" : msg);
        stBtn.setVisibility(retry ? View.VISIBLE : View.GONE);
        // keep headers (chips / channel header) visible: a state over the whole list would hide them
        if (lv.getHeaderViewsCount() > 0) {
            state.setVisibility(View.GONE);
            if (spin) footer.setVisibility(View.VISIBLE);
            else { footer.setVisibility(View.GONE); inlineState(msg, retry); }
        }
    }

    /** With headers the message is shown as a list row instead of covering the header. */
    TextView inline;
    void inlineState(String msg, boolean retry) {
        if (msg == null) return;
        if (inline == null) {
            inline = Nv140UiKit.tv(a, "", 14f, p.text2, false);
            inline.setGravity(Gravity.CENTER);
            inline.setPadding(dp(24), dp(32), dp(24), dp(32));
        }
        inline.setText(msg + (retry ? "\n\n" + Nv140UiKit.t("yt140_retry").toUpperCase() : ""));
        inline.setOnClickListener(retry ? new OnClickListener() { public void onClick(View v) { reload(); } } : null);
        rows.clear();
        rows.add(inline);
        ad.notifyDataSetChanged();
    }

    void removeRow(Video v) {
        if (rows.remove(v)) ad.notifyDataSetChanged();
        if (rows.isEmpty()) showState(false, emptyText != null ? emptyText : Nv140UiKit.t("yt140_empty"), false);
    }

    void scrollTop() { try { lv.smoothScrollToPositionFromTop(0, 0, 200); } catch (Throwable ignored) {} }

    // ================================================================== adapter
    final class Ad extends BaseAdapter {
        public int getCount() { return rows.size(); }
        public Object getItem(int i) { return rows.get(i); }
        public long getItemId(int i) { return i; }
        public int getViewTypeCount() { return 3; }
        public int getItemViewType(int i) {
            Object o = rows.get(i);
            return o instanceof Video ? T_VIDEO : o instanceof List ? T_SHELF : 2;
        }
        public boolean isEnabled(int i) { return false; }
        @SuppressWarnings("unchecked")
        public View getView(int i, View cv, ViewGroup parent) {
            Object o = rows.get(i);
            try {
                if (o instanceof Video) {
                    Holder h = cv != null && cv.getTag() instanceof Holder ? (Holder) cv.getTag() : null;
                    if (h == null) h = compact ? Holder.row(a, p, Nv140UiList.this) : Holder.card(a, p, Nv140UiList.this);
                    h.bind((Video) o);
                    return h.root;
                }
                if (o instanceof List) return shelf((List<Video>) o);
                if (o instanceof View) { View v = (View) o; if (v.getParent() instanceof ViewGroup && v.getParent() != parent) ((ViewGroup) v.getParent()).removeView(v); return v; }
            } catch (Throwable t) { Log.w(Nv140UiKit.TAG, "row", t); }
            return new View(a);
        }
    }

    // ================================================================== shorts shelf
    final java.util.Map<List<Video>, View> shelves = new java.util.IdentityHashMap<List<Video>, View>();

    View shelf(final List<Video> list) {
        View cached = shelves.get(list);
        if (cached != null) { if (cached.getParent() instanceof ViewGroup) ((ViewGroup) cached.getParent()).removeView(cached); return cached; }
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(0);   // r22 task 10: imagery shows through
        col.setPadding(0, dp(12), 0, dp(16));
        LinearLayout hd = new LinearLayout(a);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.setPadding(dp(12), 0, dp(12), dp(10));
        Nv140UiKit.Ic ic = Nv140UiKit.icon(a, "shorts_f", Nv140UiKit.RED);
        hd.addView(ic, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView tt = Nv140UiKit.tv(a, Nv140UiKit.t("yt140_shorts"), 18f, p.text, true);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2); tl.leftMargin = dp(8);
        hd.addView(tt, tl);
        col.addView(hd);
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(a);
        row.setPadding(dp(8), 0, dp(8), 0);
        int w = dp(128), h = dp(228);
        for (final Video v : list) {
            FrameLayout tile = new FrameLayout(a);
            ImageView th = new ImageView(a);
            th.setScaleType(ImageView.ScaleType.CENTER_CROP);
            th.setBackgroundColor(p.ph);
            tile.addView(th, new FrameLayout.LayoutParams(-1, -1));
            View shade = new View(a);
            shade.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x00000000, 0xB0000000}));
            tile.addView(shade, new FrameLayout.LayoutParams(-1, h / 2, Gravity.BOTTOM));
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(dp(8), 0, dp(8), dp(8));
            tx.addView(Nv140UiKit.lines(Nv140UiKit.tv(a, v.title, 14f, 0xFFFFFFFF, true), 2));
            if (v.views != null) {
                TextView vw = Nv140UiKit.tv(a, v.views, 12f, 0xFFE0E0E0, false);
                LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(-2, -2); vl.topMargin = dp(4);
                tx.addView(vw, vl);
            }
            tile.addView(tx, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
            tile.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33FFFFFF), null, new android.graphics.drawable.ColorDrawable(0xFFFFFFFF)));
            tile.setClipToOutline(true);
            tile.setOutlineProvider(new android.view.ViewOutlineProvider() {
                public void getOutline(View vv, android.graphics.Outline ol) { ol.setRoundRect(0, 0, vv.getWidth(), vv.getHeight(), dp(8)); }
            });
            tile.setOnClickListener(new OnClickListener() { public void onClick(View x) { Nv140UiActions.openShorts(a, v); } });
            tile.setOnLongClickListener(new OnLongClickListener() { public boolean onLongClick(View x) { Nv140UiActions.menu(a, p, v, Nv140UiList.this); return true; } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h);
            lp.leftMargin = dp(4); lp.rightMargin = dp(4);
            row.addView(tile, lp);
            Nv140UiKit.img(th, v.thumb, w);
        }
        hs.addView(row);
        col.addView(hs);
        View line = new View(a); line.setBackgroundColor(p.line);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, dp(4)); ll.topMargin = dp(16);
        col.addView(line, ll);
        col.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
        shelves.put(list, col);
        return col;
    }

    // ================================================================== rows
    static final class Holder {
        View root; ImageView thumb, avatar; TextView badge, title, meta, channel; Nv140UiKit.Ic more;
        Video v;
        Nv140UiList owner;

        /** Big card: full-width 16:9 thumbnail, avatar + title + "channel · views · time", ⋮. */
        static Holder card(final Activity a, final Nv140UiKit.Pal p, Nv140UiList owner) {
            final Holder h = new Holder();
            h.owner = owner;
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            Nv140UiKit.press(col, p, 0, 0);   // r22 task 10: transparent row over theme imagery
            FrameLayout tf = new Ratio(a, 9f / 16f);
            h.thumb = new ImageView(a);
            h.thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            h.thumb.setBackgroundColor(p.ph);
            tf.addView(h.thumb, new FrameLayout.LayoutParams(-1, -1));
            h.badge = Nv140UiKit.badge(a);
            FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.BOTTOM);
            bl.rightMargin = Nv140UiKit.dp(a, 8); bl.bottomMargin = Nv140UiKit.dp(a, 8);
            tf.addView(h.badge, bl);
            col.addView(tf, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout info = new LinearLayout(a);
            info.setPadding(Nv140UiKit.dp(a, 12), Nv140UiKit.dp(a, 12), 0, Nv140UiKit.dp(a, 20));
            h.avatar = Nv140UiKit.circle(a, p.ph);
            info.addView(h.avatar, new LinearLayout.LayoutParams(Nv140UiKit.dp(a, 36), Nv140UiKit.dp(a, 36)));
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams txl = new LinearLayout.LayoutParams(0, -2, 1f); txl.leftMargin = Nv140UiKit.dp(a, 12);
            h.title = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 15f, p.text, false), 2);
            h.title.setLineSpacing(Nv140UiKit.dp(a, 2), 1f);
            tx.addView(h.title);
            h.meta = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 12f, p.text2, false), 2);
            LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-2, -2); ml.topMargin = Nv140UiKit.dp(a, 4);
            tx.addView(h.meta, ml);
            info.addView(tx, txl);
            h.more = Nv140UiKit.icon(a, "more", p.text);
            h.more.pad = 0.3f;
            Nv140UiKit.press(h.more, p, 0, Nv140UiKit.dp(a, 20));
            info.addView(h.more, new LinearLayout.LayoutParams(Nv140UiKit.dp(a, 40), Nv140UiKit.dp(a, 40)));
            col.addView(info);
            col.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            h.root = col;
            col.setTag(h);
            h.wire(a, p);
            h.avatar.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                if (h.v != null && h.v.channelId != null) Nv140YtUi.openChannel(a, h.v.channelId);
            }});
            return h;
        }

        /** Compact row: 160x90 thumbnail left, title / channel / views·time, ⋮. */
        static Holder row(final Activity a, final Nv140UiKit.Pal p, Nv140UiList owner) {
            final Holder h = new Holder();
            h.owner = owner;
            LinearLayout r = new LinearLayout(a);
            r.setPadding(Nv140UiKit.dp(a, 12), Nv140UiKit.dp(a, 6), 0, Nv140UiKit.dp(a, 6));
            Nv140UiKit.press(r, p, 0, 0);   // r22 task 10: transparent row over theme imagery
            FrameLayout tf = new FrameLayout(a);
            h.thumb = new ImageView(a);
            h.thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            h.thumb.setBackgroundColor(p.ph);
            tf.addView(h.thumb, new FrameLayout.LayoutParams(-1, -1));
            h.badge = Nv140UiKit.badge(a);
            h.badge.setTextSize(11f);
            FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.BOTTOM);
            bl.rightMargin = Nv140UiKit.dp(a, 4); bl.bottomMargin = Nv140UiKit.dp(a, 4);
            tf.addView(h.badge, bl);
            r.addView(tf, new LinearLayout.LayoutParams(Nv140UiKit.dp(a, 160), Nv140UiKit.dp(a, 90)));
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams txl = new LinearLayout.LayoutParams(0, -2, 1f); txl.leftMargin = Nv140UiKit.dp(a, 12);
            h.title = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 14f, p.text, false), 2);
            tx.addView(h.title);
            h.channel = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 12f, p.text2, false), 1);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2); cl.topMargin = Nv140UiKit.dp(a, 4);
            tx.addView(h.channel, cl);
            h.meta = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 12f, p.text2, false), 1);
            LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-2, -2); ml.topMargin = Nv140UiKit.dp(a, 2);
            tx.addView(h.meta, ml);
            r.addView(tx, txl);
            h.more = Nv140UiKit.icon(a, "more", p.text);
            h.more.pad = 0.3f;
            Nv140UiKit.press(h.more, p, 0, Nv140UiKit.dp(a, 20));
            r.addView(h.more, new LinearLayout.LayoutParams(Nv140UiKit.dp(a, 40), Nv140UiKit.dp(a, 40)));
            r.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            h.root = r;
            r.setTag(h);
            h.wire(a, p);
            return h;
        }

        void wire(final Activity a, final Nv140UiKit.Pal p) {
            root.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { if (v != null) Nv140UiActions.openVideo(a, v); } });
            root.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View x) { if (v != null) Nv140UiActions.menu(a, p, v, owner); return true; } });
            more.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { if (v != null) Nv140UiActions.menu(a, p, v, owner); } });
        }

        void bind(Video nv) {
            v = nv;
            title.setText(nv.title == null ? "" : nv.title);
            if (channel != null) {
                channel.setText(nv.channel == null ? "" : nv.channel);
                meta.setText(Nv140UiKit.meta(nv, false));
            } else meta.setText(Nv140UiKit.meta(nv, true));
            Nv140UiKit.setBadge(badge, nv);
            int w = thumb.getContext().getResources().getDisplayMetrics().widthPixels;
            Nv140UiKit.img(thumb, nv.thumb, channel != null ? w / 2 : w);
            if (avatar != null) {
                if (nv.channelThumb != null) { avatar.setVisibility(View.VISIBLE); Nv140UiKit.img(avatar, nv.channelThumb, Nv140UiKit.dp(avatar.getContext(), 36)); }
                else { avatar.setImageDrawable(null); avatar.setTag(null); }
            }
        }
    }

    /** FrameLayout with fixed height/width ratio. */
    static final class Ratio extends FrameLayout {
        final float r;
        Ratio(Context c, float r) { super(c); this.r = r; }
        @Override protected void onMeasure(int ws, int hs) {
            int w = MeasureSpec.getSize(ws);
            super.onMeasure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(Math.round(w * r), MeasureSpec.EXACTLY));
        }
    }
}
