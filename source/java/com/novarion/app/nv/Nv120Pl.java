package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.metrolist.music.models.MediaMetadata;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.20 task 1 + 2: Spotify-style user playlists.
 *  - "Playlist Kamu" screen (replaces Perpustakaan › Playlist): (+) create, Liked on top, every user playlist with its cover.
 *  - playlist page: big cover, title, owner, count • duration, Play + shuffle, edit (rename / gallery cover / delete /
 *    reorder & remove), ⋯ list menu (task 4), clean rows; songs and podcast episodes.
 *  - picker used by Impor "Simpan sebagai playlist" (Buat playlist baru + existing playlists).
 * Everything is opaque with text >= 4.5:1 on its own surface in every theme (Nv120.th).
 */
public final class Nv120Pl {
    private Nv120Pl() {}

    static final String TAG = "Nv120Pl";
    public static final String LIKED = "NV120_LIKED";
    /** 1.20 vc24 fix 3: native Unduhan page (chips) instead of Metrolist's auto_playlist/downloaded screen. */
    public static final String DOWNLOADED = "NV120_DOWNLOADED";

    static {
        Nv105T.p("or120_shuf_s", "Play in random order", "Putar dalam urutan acak", "Lecture aléatoire", "Lejátszás véletlen sorrendben", "ランダムに再生", "隨機順序播放");
        Nv105T.p("or120_desc", "In order ↓↓", "Berurut ↓↓", "Dans l'ordre ↓↓", "Sorrendben ↓↓", "順番に ↓↓", "依序 ↓↓");
        Nv105T.p("or120_desc_s", "Newest added first", "Terbaru ditambahkan dulu", "Ajouts récents d'abord", "Legutóbb hozzáadott elöl", "追加が新しい順", "最新加入的優先");
        Nv105T.p("or120_asc", "In order ↑↑", "Berurut ↑↑", "Dans l'ordre ↑↑", "Sorrendben ↑↑", "順番に ↑↑", "依序 ↑↑");
        Nv105T.p("or120_asc_s", "Oldest added first", "Terlama ditambahkan dulu", "Ajouts anciens d'abord", "Legrégebben hozzáadott elöl", "追加が古い順", "最早加入的優先");
        // 205 (Nova 2026-12-15 14:29): delete a playlist from Playlist Kamu
        Nv105T.p("pl205_del_q", "Delete playlist \"%1$s\" (%2$d songs)? The songs stay in Liked and Downloads.", "Hapus playlist \"%1$s\" (%2$d lagu)? Lagunya tetap ada di Disukai dan Unduhan.", "Supprimer la playlist \"%1$s\" (%2$d titres) ? Les titres restent dans Aimés et Téléchargements.", "Törlöd a(z) \"%1$s\" lejátszási listát (%2$d dal)? A dalok megmaradnak a Kedveltekben és Letöltésekben.", "プレイリスト「%1$s」(%2$d曲)を削除しますか？曲は高評価とダウンロードに残ります。", "刪除播放清單「%1$s」(%2$d 首)？歌曲會保留在已按讚與下載中。");
    }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Nv120.dp(c, v); }

    // =================================================================== shared window helpers
    /** Full-screen opaque page in the app theme; content padded clear of the status / navigation bars. */
    static Dialog page(Activity a, Nv120.Th th, View content) {
        // 1.20 vc24 fix 2: a normal NavHost screen (Nv120Pg), not a window drawn above everything
        Nv120Pg d = new Nv120Pg(a, th);
        d.setContentView(content);
        return d;
    }

    /** Bottom sheet, opaque card colour, rounded top. */
    static Dialog sheet(Activity a, Nv120.Th th, View content) {
        Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sc = new ScrollView(a);
        sc.addView(content);
        float r = dp(a, 26);
        try { r = Nv174UiPure.scaledRadius(r, Nv174Ui.radiusMode()); } catch (Throwable ignored) {}   // r21 Sudut kartu
        GradientDrawable bg = new Nv225Gd();
        bg.setColor(th.card);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sc.setBackground(bg);
        d.setContentView(sc);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.45f);
            try { if (!Nv174UiPure.windowAnim(Nv174Ui.motionMode())) w.setWindowAnimations(0); } catch (Throwable ignored) {}   // r21 Animasi Mati
        }
        return d;
    }

    static LinearLayout col(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }

    /** Menu row: icon, title, optional subtitle. */
    static View row(Context c, Nv120.Th th, String icon, String title, String sub, View.OnClickListener l) {
        return row(c, th, icon, title, sub, l, false);
    }

    /** 1.22c task 3: wrap = subtitle may use several lines instead of being cut with "…". */
    static View row(Context c, Nv120.Th th, String icon, String title, String sub, View.OnClickListener l, boolean wrap) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(c, 20), dp(c, 12), dp(c, 20), dp(c, 12));
        r.setMinimumHeight(dp(c, Nv174Ui.minRowDp()));   // r21: >=56dp, 64dp if big touch targets
        Nv120.Ico ic = new Nv120.Ico(c, icon, th.fg);
        r.addView(ic, new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24)));
        LinearLayout tx = col(c);
        tx.addView(Nv120.one(c, title, 16f, th.fg, false));
        if (sub != null) tx.addView(wrap ? Nv120.tv(c, sub, 13f, th.fg2, false) : Nv120.one(c, sub, 13f, th.fg2, false));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.leftMargin = dp(c, 18);
        r.addView(tx, tl);
        r.setBackground(ripple(c));
        r.setContentDescription(title);
        final View.OnClickListener orig174 = l;
        r.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { Nv174Ui.haptic(v); if (orig174 != null) orig174.onClick(v); }   // r21
        });
        return r;
    }

    static android.graphics.drawable.Drawable ripple(Context c) {
        try {
            android.util.TypedValue v = new android.util.TypedValue();
            c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, v, true);
            return c.getDrawable(v.resourceId);
        } catch (Throwable t) { return null; }
    }

    static void dismiss(Dialog d) { try { if (d != null) d.dismiss(); } catch (Throwable ignored) {} }

    static void ui(Runnable r) { NvUtil.MAIN.post(r); }

    /**
     * vc25 bug 3: one "Disimpan" toast at a time. Toasts queued while the page did not close (old bug 1) kept showing one
     * after another for ~20 s across tabs; the previous one is now cancelled and replaced, short duration.
     */
    static volatile android.widget.Toast savedToast;
    static void saved(Context c) {
        try {
            android.widget.Toast old = savedToast;
            if (old != null) old.cancel();
            android.widget.Toast tt = android.widget.Toast.makeText(c.getApplicationContext(), t("pl120_saved"), android.widget.Toast.LENGTH_SHORT);
            savedToast = tt;
            tt.show();
        } catch (Throwable e) { NvUtil.toast(t("pl120_saved")); }
    }

    /** Text input dialog in the theme. */
    static void ask(final Activity a, String title, String hint, String value, String ok, final Nv120List.Cb<String> cb) {
        Nv120.Th th = Nv120.th(a);
        LinearLayout c = col(a);
        c.setPadding(dp(a, 22), dp(a, 20), dp(a, 22), dp(a, 14));
        c.addView(Nv120.tv(a, title, 19f, th.fg, true));
        final EditText et = new EditText(a);
        et.setSingleLine(true);
        et.setHint(hint);
        et.setText(value == null ? "" : value);
        et.setSelection(et.getText().length());
        et.setTextColor(th.fg); et.setHintTextColor(th.fg2);
        et.setBackground(Nv120.box(th.card2, dp(a, 14), th.line, dp(a, 1)));
        et.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-1, -2);
        el.topMargin = dp(a, 14);
        c.addView(et, el);
        LinearLayout btns = new LinearLayout(a);
        btns.setGravity(Gravity.END);
        final Dialog[] d = new Dialog[1];
        TextView cancel = pill(a, th, t("pm119_cancel"), false);
        TextView yes = pill(a, th, ok, true);
        btns.addView(cancel);
        LinearLayout.LayoutParams yl = new LinearLayout.LayoutParams(-2, -2); yl.leftMargin = dp(a, 10);
        btns.addView(yes, yl);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(a, 16);
        c.addView(btns, bl);
        d[0] = sheet(a, th, c);
        cancel.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { dismiss(d[0]); } });
        yes.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            String s = et.getText().toString().trim();
            if (s.length() == 0) return;
            dismiss(d[0]); cb.on(s);
        }});
        if (d[0].getWindow() != null) d[0].getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        d[0].show();
        et.requestFocus();
    }

    static TextView pill(Context c, Nv120.Th th, String s, boolean filled) {
        TextView v = Nv120.tv(c, s, 15f, filled ? th.onAcc : th.fg, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(c, 20), dp(c, 11), dp(c, 20), dp(c, 11));
        v.setBackground(filled ? Nv120.box(th.acc, dp(c, 24), 0, 0) : Nv120.box(th.card2, dp(c, 24), th.line, dp(c, 1)));
        return v;
    }

    static void confirm(final Activity a, String msg, String ok, final Runnable yes) {
        Nv120.Th th = Nv120.th(a);
        LinearLayout c = col(a);
        c.setPadding(dp(a, 22), dp(a, 22), dp(a, 22), dp(a, 16));
        c.addView(Nv120.tv(a, msg, 16f, th.fg, false));
        LinearLayout btns = new LinearLayout(a);
        btns.setGravity(Gravity.END);
        final Dialog[] d = new Dialog[1];
        TextView no = pill(a, th, t("pm119_cancel"), false), go = pill(a, th, ok, true);
        btns.addView(no);
        LinearLayout.LayoutParams yl = new LinearLayout.LayoutParams(-2, -2); yl.leftMargin = dp(a, 10);
        btns.addView(go, yl);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(a, 18);
        c.addView(btns, bl);
        d[0] = sheet(a, th, c);
        no.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { dismiss(d[0]); } });
        go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { dismiss(d[0]); yes.run(); } });
        d[0].show();
    }

    // =================================================================== cover views
    /** Square cover: image when available, otherwise a gradient tile with a note / heart. */
    static View cover(Context c, Nv120.Th th, String thumb, boolean liked, int sizePx, float radiusDp) {
        return cover(c, th, thumb, liked, sizePx, radiusDp, null, false);
    }

    /** r7-pl #6: a playlist named "Chord Piano & Guitar" gets 🎹 as its DEFAULT logo (instead of the
     *  first song's thumbnail); a cover the user picked from the gallery (custom=true) is kept as-is. */
    static View cover(Context c, Nv120.Th th, String thumb, boolean liked, int sizePx, float radiusDp, String name, boolean custom) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(Nv120.box(th.card2, dp(c, radiusDp), 0, 0));
        f.setClipToOutline(true);
        String logo = liked ? null : Nv158PlPure.defaultLogo(name, custom ? thumb : null);
        if (logo != null && Nv158PlPure.CHORD_LOGO.equals(logo)) {
            TextView tv = new TextView(c);
            tv.setText(logo);
            tv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, sizePx * 0.52f);
            tv.setGravity(Gravity.CENTER);
            f.addView(tv, new FrameLayout.LayoutParams(-1, -1));
        } else if (liked) {
            GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.TL_BR, new int[]{0xFF4A2FBD, 0xFF8E7CF0, 0xFFB9E6D6});
            g.setCornerRadius(dp(c, radiusDp));
            f.setBackground(g);
            f.addView(new Nv120.Ico(c, "heartf", 0xFFFFFFFF), new FrameLayout.LayoutParams(sizePx * 2 / 5, sizePx * 2 / 5, Gravity.CENTER));
        } else if (thumb != null) {
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            try { NvUtil.image(iv, thumb, Math.max(sizePx, 96)); } catch (Throwable ignored) {}
            f.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        } else {
            f.addView(new Nv120.Ico(c, "note", th.accFg), new FrameLayout.LayoutParams(sizePx * 2 / 5, sizePx * 2 / 5, Gravity.CENTER));
        }
        return f;
    }

    /**
     * 1.22b task 8: the Favorit page cover (gradient + heart) as an image file, so the pinned "Disukai" tile in
     * Beranda › Andalanmu shows the same picture. Off the main thread. Returns a file:// url or null.
     */
    static String likedCoverUrl(Context c) { return likedCoverUrl(c, "nv122_liked_cover.png"); }

    static String likedCoverUrl(Context c, String name) {
        if (c == null) return null;
        try {
            java.io.File f = new java.io.File(c.getFilesDir(), name);
            if (!f.exists() || f.length() == 0) {
                int s = 512;
                android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(s, s, android.graphics.Bitmap.Config.ARGB_8888);
                android.graphics.Canvas cv = new android.graphics.Canvas(b);
                GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.TL_BR, new int[]{0xFF4A2FBD, 0xFF8E7CF0, 0xFFB9E6D6});
                g.setBounds(0, 0, s, s);
                g.draw(cv);
                Nv120.Ico h = new Nv120.Ico(c, "heartf", 0xFFFFFFFF);
                int hs = s * 2 / 5;
                h.measure(View.MeasureSpec.makeMeasureSpec(hs, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(hs, View.MeasureSpec.EXACTLY));
                h.layout(0, 0, hs, hs);
                int sv = cv.save();
                cv.translate((s - hs) / 2f, (s - hs) / 2f);
                h.draw(cv);
                cv.restoreToCount(sv);
                java.io.File tmp = new java.io.File(f.getPath() + ".tmp");
                java.io.FileOutputStream o = new java.io.FileOutputStream(tmp);
                try { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o); } finally { o.close(); }
                b.recycle();
                if (!tmp.renameTo(f)) return null;
            }
            return android.net.Uri.fromFile(f).toString();
        } catch (Throwable t) { Log.w(TAG, "liked cover", t); return null; }
    }

    // =================================================================== "Playlist Kamu"
    static volatile Dialog libDlg;

    /** Replaces Perpustakaan › Playlist and the Statistik "Playlist" card target. */
    public static void openLibrary(final Activity a) {
        if (a == null) return;
        Nv120.IO.execute(new Runnable() { public void run() {
            final List<Nv120.Pl> pls = Nv120.playlists(true);
            final int liked = Nv120.likedRows().size();
            ui(new Runnable() { public void run() { showLibrary(a, pls, liked); } });
        }});
    }

    static void showLibrary(final Activity a, List<Nv120.Pl> pls, int liked) {
        final Dialog prev = libDlg;
        final Nv120.Th th = Nv120.th(a);
        LinearLayout root = col(a);
        // top bar: back, title, (+)
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(a, 8), dp(a, 8), dp(a, 8), dp(a, 8));
        Nv120.Ico back = new Nv120.Ico(a, "back", th.fg);
        back.setContentDescription(Nv105T.t("tx152_back"));
        back.setBackground(ripple(a));
        bar.addView(back, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
        TextView ttl = Nv120.one(a, t("pl120_title"), 24f, on(th.bg), true);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 6);
        bar.addView(ttl, tl);
        Nv120.Ico plus = new Nv120.Ico(a, "plus", on(th.bg));
        plus.setContentDescription(t("pl120_new"));
        plus.setBackground(Nv120.box(th.card2, dp(a, 22), 0, 0));
        bar.addView(plus, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
        root.addView(bar);
        ScrollView sc = new ScrollView(a);
        LinearLayout list = col(a);
        list.setPadding(dp(a, 12), dp(a, 4), dp(a, 12), dp(a, 24));
        sc.addView(list);
        root.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));
        // refresh in place when the page is already open (no second copy on the back stack)
        final boolean reuse = prev instanceof Nv120Pg && ((Nv120Pg) prev).replace(root);
        final Dialog d = reuse ? prev : page(a, th, root);
        libDlg = d;
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { dismiss(d); } });
        plus.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            ask(a, t("pl120_new"), t("pl120_name"), "", t("pm119_create"), new Nv120List.Cb<String>() { public void on(final String name) {
                Nv120.IO.execute(new Runnable() { public void run() {
                    final String id = Nv120.create(name);
                    ui(new Runnable() { public void run() { if (id != null) { openLibrary(a); openPlaylist(a, id); } } });
                }});
            }});
        }});
        list.addView(libRow(a, th, null, t("pl120_liked"), Nv105T.f("pl120_n", liked), true, false, new View.OnClickListener() {
            public void onClick(View v) { openLiked(a); } }));
        for (final Nv120.Pl p : pls) {
            View r = libRow(a, th, p.thumb, p.name, "Playlist • " + Nv105T.f("pl120_n", p.count), false, p.cover != null, new View.OnClickListener() {
                public void onClick(View v) { openPlaylist(a, p.id); } });
            // 205: delete THIS playlist (by id, so same-named ones are safe) via
            // long-press or the ... button; system lists are protected.
            if (!isSystemPl(p.name)) {
                View.OnLongClickListener del = new View.OnLongClickListener() { public boolean onLongClick(View v) {
                    confirm(a, Nv105T.f("pl205_del_q", p.name, p.count), t("pl120_del"), new Runnable() { public void run() {
                        Nv120.IO.execute(new Runnable() { public void run() {
                            Nv120.deletePl(p.id);
                            ui(new Runnable() { public void run() { openLibrary(a); } });
                        }});
                    }});
                    return true;
                }};
                r.setOnLongClickListener(del);
                View inner = ((android.view.ViewGroup) r).getChildAt(0);
                inner.setOnLongClickListener(del);
                Nv120.Ico dots = new Nv120.Ico(a, "more", th.fg2) {
                    @Override protected void onDraw(Canvas cv) { cv.save(); cv.rotate(90, getWidth() / 2f, getHeight() / 2f); super.onDraw(cv); cv.restore(); }
                };
                dots.setContentDescription(t("pl120_del"));
                dots.setBackground(ripple(a));
                dots.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    LinearLayout c = col(a);
                    c.setPadding(0, dp(a, 10), 0, dp(a, 12));
                    final Dialog[] dd = new Dialog[1];
                    c.addView(row(a, th, "trash", t("pl120_del"), p.name + " • " + Nv105T.f("pl120_n", p.count),
                            new View.OnClickListener() { public void onClick(View v2) { dismiss(dd[0]); del.onLongClick(v2); } }));
                    dd[0] = sheet(a, th, c); dd[0].show();
                }});
                ((LinearLayout) inner).addView(dots, new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
            }
            list.addView(r);
        }
        if (pls.isEmpty()) {
            TextView e = Nv120.tv(a, t("pl120_none"), 15f, on2(th.bg), false);
            e.setGravity(Gravity.CENTER);
            e.setPadding(dp(a, 24), dp(a, 36), dp(a, 24), dp(a, 12));
            list.addView(e);
        }
        if (!reuse) d.show();
    }

    /** 205: built-in lists that must never be deletable from Playlist Kamu. */
    static boolean isSystemPl(String name) {
        return name != null && name.endsWith("(Spotify)");
    }

    static int on(int bg) { return Nv120.on(bg); }
    static int on2(int bg) { return Nv120.on2(bg); }

    static View libRow(Context c, Nv120.Th th, String thumb, String name, String sub, boolean liked, View.OnClickListener l) {
        return libRow(c, th, thumb, name, sub, liked, thumb != null, l);   // r7-pl #6: unknown custom -> keep thumb
    }

    static View libRow(Context c, Nv120.Th th, String thumb, String name, String sub, boolean liked, boolean custom, View.OnClickListener l) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(c, 10), dp(c, 8), dp(c, 10), dp(c, 8));
        r.setBackground(Nv120.box(th.card, dp(c, 16), 0, 0));
        r.addView(cover(c, th, thumb, liked, dp(c, 64), 10, name, custom), new LinearLayout.LayoutParams(dp(c, 64), dp(c, 64)));   // r7-pl #6
        LinearLayout tx = col(c);
        tx.addView(Nv120.one(c, name, 16.5f, th.fg, true));
        tx.addView(Nv120.one(c, sub, 13.5f, th.fg2, false));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(c, 14);
        r.addView(tx, tl);
        r.addView(new Nv120.Ico(c, "back", th.fg2) {
            @Override protected void onDraw(Canvas cv) { cv.save(); cv.rotate(180, getWidth() / 2f, getHeight() / 2f); super.onDraw(cv); cv.restore(); }
        }, new LinearLayout.LayoutParams(dp(c, 20), dp(c, 20)));
        r.setOnClickListener(l);
        LinearLayout wrap = new LinearLayout(c);
        wrap.setPadding(0, dp(c, 4), 0, dp(c, 4));
        wrap.addView(r, new LinearLayout.LayoutParams(-1, -2));
        return wrap;
    }

    // =================================================================== playlist page
    public static void openPlaylist(final Activity a, final String id) {
        if (a == null || id == null) return;
        Nv120.IO.execute(new Runnable() { public void run() {
            final Nv120.Pl p = Nv120.playlist(id);
            final List<Nv120.Row> rows = Nv120.playlistRows(id);
            ui(new Runnable() { public void run() { if (p != null) showPage(a, p, rows, false); } });
        }});
    }

    public static void openLiked(final Activity a) {
        if (a == null) return;
        Nv120.IO.execute(new Runnable() { public void run() {
            final List<Nv120.Row> rows = Nv120.likedRows();
            final Nv120.Pl p = new Nv120.Pl();
            p.id = LIKED; p.name = t("pl120_liked"); p.count = rows.size();
            ui(new Runnable() { public void run() { showPage(a, p, rows, true); } });
        }});
    }

    public static void openDownloaded(final Activity a) {
        if (a == null) return;
        Nv120.IO.execute(new Runnable() { public void run() {
            final List<Nv120.Row> rows = Nv120.downloadedRows();
            final Nv120.Pl p = new Nv120.Pl();
            p.id = DOWNLOADED; p.name = Nv105T.t("lb110_dl"); p.count = rows.size();
            ui(new Runnable() { public void run() { showPage(a, p, rows, false); } });
        }});
    }

    /** Read-only page for any list of rows (filter results, shared links). */
    static void openRows(final Activity a, final String title, final String sub, final List<Nv120.Row> rows, final Runnable extra, final String extraLabel) {
        Nv120.Pl p = new Nv120.Pl();
        p.id = null; p.name = title; p.count = rows.size();
        p.thumb = rows.isEmpty() ? null : rows.get(0).thumb;
        showPage(a, p, rows, false, sub, extra, extraLabel);
    }

    static volatile Dialog pageDlg;

    static void showPage(final Activity a, final Nv120.Pl p, final List<Nv120.Row> rows, final boolean liked) {
        showPage(a, p, rows, liked, null, null, null);
    }

    static void showPage(final Activity a, final Nv120.Pl p, final List<Nv120.Row> rows, final boolean liked, String customSub,
                         final Runnable extra, String extraLabel) {
        final Nv120.Th th = Nv120.th(a);
        final boolean dl = DOWNLOADED.equals(p.id);
        final boolean user = p.id != null && !liked && !dl;
        final boolean readOnly = p.id == null;
        LinearLayout root = col(a);
        // bar: back … edit, ⋯   (title is drawn once, below the cover — no double title, nothing under the status bar)
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(a, 8), dp(a, 6), dp(a, 8), dp(a, 6));
        Nv120.Ico back = new Nv120.Ico(a, "back", on(th.bg));
        back.setContentDescription(Nv105T.t("tx152_back"));
        back.setBackground(ripple(a));
        bar.addView(back, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
        bar.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        // 252: pilih banyak (Disukai + playlist pengguna saja; Unduhan/halaman baca-saja tidak)
        final boolean selEnabled = (liked || user) && !rows.isEmpty();
        final Nv252Sel.PageSel[] selRef = new Nv252Sel.PageSel[1];
        if (selEnabled) {
            FrameLayout selBtn = new FrameLayout(a);
            selBtn.setPadding(dp(a, 9), dp(a, 9), dp(a, 9), dp(a, 9));
            selBtn.addView(Nv252Sel.check(a, th, true), new FrameLayout.LayoutParams(-1, -1));
            selBtn.setContentDescription(Nv105T.t("sel252_title"));
            selBtn.setBackground(ripple(a));
            selBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (selRef[0] != null) { if (selRef[0].active) selRef[0].exit(); else selRef[0].enter(null); }
            }});
            bar.addView(selBtn, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
        }
        Nv120.Ico edit = null;
        if (user) {
            edit = new Nv120.Ico(a, "edit", on(th.bg));
            edit.setContentDescription(t("pl120_edit"));
            edit.setBackground(ripple(a));
            bar.addView(edit, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
        }
        Nv120.Ico more = null;
        if (!readOnly) {
            more = new Nv120.Ico(a, "more", on(th.bg));
            more.setContentDescription(Nv105T.t("tx152_more"));
            more.setBackground(ripple(a));
            bar.addView(more, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
        }
        root.addView(bar);

        ScrollView sc = new ScrollView(a);
        LinearLayout body = col(a);
        body.setPadding(dp(a, 18), 0, dp(a, 18), dp(a, 28));
        sc.addView(body);
        root.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));

        // header: big cover with a soft accent glow behind it
        FrameLayout hc = new FrameLayout(a);
        int cs = Math.min(dp(a, 232), a.getResources().getDisplayMetrics().widthPixels * 62 / 100);
        String thumb = p.thumb;
        if (thumb == null && !rows.isEmpty()) thumb = rows.get(0).thumb;
        View cov = cover(a, th, thumb, liked, cs, 14, p.name, p.cover != null);   // r7-pl #6
        cov.setElevation(dp(a, 10));
        hc.addView(cov, new FrameLayout.LayoutParams(cs, cs, Gravity.CENTER_HORIZONTAL));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-1, -2); hl.topMargin = dp(a, 8);
        body.addView(hc, hl);
        TextView title = Nv120.tv(a, p.name, 26f, on(th.bg), true);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tl2 = new LinearLayout.LayoutParams(-1, -2); tl2.topMargin = dp(a, 20);
        body.addView(title, tl2);
        if (!readOnly) body.addView(Nv120.one(a, Nv105T.f("pl120_by", t("pl120_me")), 14.5f, on(th.bg), true));
        long total = 0;
        for (Nv120.Row r : rows) total += Math.max(0, r.dur);
        String sub = customSub != null ? customSub : Nv105T.f("pl120_n", rows.size()) + (total > 0 ? " • " + Nv120.dur(total) : "");
        body.addView(Nv120.one(a, sub, 13.5f, on2(th.bg), false));

        // actions: (Play)  shuffle icon
        LinearLayout act = new LinearLayout(a);
        act.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout play = new LinearLayout(a);
        play.setGravity(Gravity.CENTER);
        play.setBackground(Nv120.box(th.acc, dp(a, 28), 0, 0));
        play.setPadding(dp(a, 22), 0, dp(a, 26), 0);
        play.addView(new Nv120.Ico(a, "play", th.onAcc), new LinearLayout.LayoutParams(dp(a, 22), dp(a, 22)));
        TextView pl = Nv120.tv(a, t("pl120_play"), 16f, th.onAcc, true);
        pl.setPadding(dp(a, 8), 0, 0, 0);
        play.addView(pl);
        act.addView(play, new LinearLayout.LayoutParams(0, dp(a, 52), 1f));
        Nv120.Ico shuf = new Nv120.Ico(a, "shuffle", th.fg);
        shuf.setContentDescription(t("pl120_shuffle"));
        shuf.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
        shuf.setBackground(Nv120.box(th.card2, dp(a, 26), 0, 0));
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(dp(a, 52), dp(a, 52)); sl.leftMargin = dp(a, 12);
        act.addView(shuf, sl);
        if (extra != null) {
            TextView ex = pill(a, th, extraLabel, false);
            LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-2, dp(a, 52)); el.leftMargin = dp(a, 12);
            act.addView(ex, el);
            ex.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { extra.run(); } });
        }
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2); al.topMargin = dp(a, 18); al.bottomMargin = dp(a, 10);
        body.addView(act, al);

        // fix 3: filter chips (Favorit / Unduhan only), filtering in place, original order kept
        final List<Nv120.Row>[] cur = new List[]{rows};
        final LinearLayout list = col(a);
        final boolean chips = liked || dl;
        body.addView(list);
        final Dialog d = page(a, th, root);
        pageDlg = d;
        // 252: pengendali pilih banyak + bilah aksi bawah (di bawah daftar, di atas mini player)
        if (selEnabled) {
            selRef[0] = new Nv252Sel.PageSel(a, th, liked, p.id, p.name,
                    new Runnable() { public void run() {
                        list.removeAllViews();
                        fillRows(a, th, list, cur[0], p, d, user, selRef[0]);
                    }},
                    new Runnable() { public void run() {
                        dismiss(d);
                        if (liked) openLiked(a); else openPlaylist(a, p.id);
                        refreshLib(a);
                    }});
            root.addView(selRef[0].bar.view, new LinearLayout.LayoutParams(-1, -2));
        }
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { dismiss(d); } });
        final String listTitle = p.name;
        View.OnClickListener playAll = new View.OnClickListener() { public void onClick(final View v) {
            final List<Nv120.Row> r0 = cur[0];
            Nv120.IO.execute(new Runnable() { public void run() {
                final List<MediaMetadata> m = Nv120.mds(r0);
                ui(new Runnable() { public void run() { Nv120.playAll(listTitle, m, 0, false); } });
            }});
        }};
        play.setOnClickListener(playAll);
        // fix 1: shuffle icon -> Acak / Berurut ↓↓ / Berurut ↑↑
        shuf.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { orderSheet(a, th, listTitle, cur[0], liked || dl); } });
        if (edit != null) edit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { editMenu(a, d, p, rows); } });
        if (more != null) more.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv120List.L l = new Nv120List.L(liked ? "liked" : dl ? "downloaded" : "pl", p.id, p.name, p.thumb);
            l.rows = cur[0];
            if (!Nv120LM.showOwn(a, l)) Nv120List.menu(a, l, true);   // vc25 bug 4: glass menu (old list only as fallback)
        }});
        if (chips) {
            final Nv120Chips.Row cr = new Nv120Chips.Row(a, th, new Nv120Chips.OnPick() { public void on(String key) {
                cur[0] = Nv120Chips.filterRows(rows, key);
                list.removeAllViews();
                fillRows(a, th, list, cur[0], p, d, user, selRef[0]);
            }});
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2); cl.bottomMargin = dp(a, 8);
            body.addView(cr.view, body.indexOfChild(list), cl);
            final List<String> ids = Nv120Chips.ids(rows);
            final Runnable refresh = new Runnable() { public void run() {
                Nv120.IO.execute(new Runnable() { public void run() {
                    final List<String> k = Nv120Chips.keys(ids);
                    ui(new Runnable() { public void run() { cr.set(k); } });
                }});
            }};
            refresh.run();
            Nv120.IO.execute(new Runnable() { public void run() {
                List<Nv120.Row> need = new ArrayList<Nv120.Row>();
                for (Nv120.Row r : rows) if (!r.ep && Nv120Chips.cached(r.id) == null) need.add(r);
                if (!need.isEmpty()) Nv120Chips.fetch(Nv120.mds(need), refresh);
            }});
        }
        fillRows(a, th, list, rows, p, d, user, selRef[0]);
        if (rows.isEmpty()) {
            // r21: calm empty state card instead of a bare line of text
            TextView e = Nv120.tv(a, t("pl120_empty"), 14.5f, th.fg2, false);
            e.setGravity(android.view.Gravity.CENTER);
            e.setLineSpacing(0, 1.3f);
            e.setPadding(dp(a, 24), dp(a, 28), dp(a, 24), dp(a, 28));
            e.setBackground(Nv120.box(th.card, dp(a, 22), th.line, Math.max(1, dp(a, 1))));
            LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-1, -2);
            el.topMargin = dp(a, 18);
            list.addView(e, el);
        }
        d.show();
    }

    /** fix 1: Acak (shuffle) / Berurut ↓↓ (newest added first) / Berurut ↑↑ (oldest added first) — like the old "Date added" sort. */
    static void orderSheet(final Activity a, Nv120.Th th, final String title, final List<Nv120.Row> rows, final boolean liked) {
        LinearLayout c = col(a);
        c.setPadding(0, dp(a, 10), 0, dp(a, 14));
        View handle = new View(a);
        handle.setBackground(Nv120.box(Nv120.alpha(th.fg, 0x55), dp(a, 3), 0, 0));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(a, 40), dp(a, 5)); hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = dp(a, 8);
        c.addView(handle, hl);
        final Dialog[] d = new Dialog[1];
        String[][] o = {{"shuffle", "pl120_shuffle", "or120_shuf_s"}, {"down", "or120_desc", "or120_desc_s"}, {"up", "or120_asc", "or120_asc_s"}};
        for (int i = 0; i < o.length; i++) {
            final int mode = i;
            c.addView(row(a, th, o[i][0], t(o[i][1]), t(o[i][2]), new View.OnClickListener() { public void onClick(View v) {
                dismiss(d[0]);
                Nv120.IO.execute(new Runnable() { public void run() {
                    List<Nv120.Row> r = new ArrayList<Nv120.Row>(rows);
                    if (mode > 0 && !liked) {
                        // playlist: playlist_song_map.id grows with every add -> added order
                        java.util.Collections.sort(r, new java.util.Comparator<Nv120.Row>() { public int compare(Nv120.Row x, Nv120.Row y) { return Long.compare(y.mapId, x.mapId); } });
                    }
                    // Liked rows are already newest-liked first
                    if (mode == 2) java.util.Collections.reverse(r);
                    final List<MediaMetadata> m = Nv120.mds(r);
                    ui(new Runnable() { public void run() { if (mode == 0) Nv120.playAll(title, m, 0, true); else Nv120.playOrderedFromCurrent(title, m); } });
                }});
            }}));
        }
        d[0] = sheet(a, th, c);
        d[0].show();
    }

    static void fillRows(final Activity a, final Nv120.Th th, LinearLayout list, final List<Nv120.Row> rows, final Nv120.Pl p, final Dialog d, final boolean user, final Nv252Sel.PageSel sel) {
        if (sel != null) sel.setVisible(rows);   // 252: Pilih semua = baris yang sedang terlihat (filter chip ikut)
        for (int i = 0; i < rows.size(); i++) {
            final int idx = i;
            final Nv120.Row r = rows.get(i);
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(a, 7), 0, dp(a, 7));
            // 252: centang di kiri saat mode pilih banyak; baris terpilih disorot
            final boolean picking = sel != null && sel.active;
            if (picking) row.setPadding(dp(a, 8), dp(a, 7), dp(a, 4), dp(a, 7));
            if (picking) {
                View ck = Nv252Sel.check(a, th, sel.isSel(r));
                LinearLayout.LayoutParams ckl = new LinearLayout.LayoutParams(dp(a, 26), dp(a, 26));
                ckl.rightMargin = dp(a, 12);
                row.addView(ck, ckl);
                if (sel.isSel(r)) row.setBackground(Nv120.box(Nv120.alpha(th.acc, 0x2E), dp(a, 14), 0, 0));
            }
            View cv = cover(a, th, r.thumb, false, dp(a, 50), 8);
            row.addView(cv, new LinearLayout.LayoutParams(dp(a, 50), dp(a, 50)));
            LinearLayout tx = col(a);
            tx.addView(Nv120.one(a, r.title, 15.5f, on(th.bg), false));
            String s = (r.ep ? t("pl120_ep") + " • " : "") + r.artist;
            tx.addView(Nv120.one(a, s, 13f, on2(th.bg), false));
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 12);
            row.addView(tx, tl);
            Nv120.Ico m = new Nv120.Ico(a, "more", on2(th.bg)) {
                @Override protected void onDraw(Canvas c) { c.save(); c.rotate(90, getWidth() / 2f, getHeight() / 2f); super.onDraw(c); c.restore(); }
            };
            m.setContentDescription(Nv105T.t("tx152_menu"));
            m.setBackground(ripple(a));
            row.addView(m, new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
            if (!picking || !sel.isSel(r)) row.setBackground(ripple(a));
            // 252: tahan lama lagu = masuk mode pilih banyak (lagu itu langsung terpilih)
            if (sel != null) row.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) {
                try { Nv174Ui.haptic(v); } catch (Throwable ignored) {}
                if (sel.active) sel.toggle(r); else sel.enter(r);
                return true;
            }});
            row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (sel != null && sel.active) { sel.toggle(r); return; }   // 252: ketuk = pilih/batal, bukan putar
                Nv120.IO.execute(new Runnable() { public void run() {
                    final List<MediaMetadata> all = Nv120.mds(rows);
                    ui(new Runnable() { public void run() { Nv120.playAll(p.name, all, idx, false); } });
                }});
            }});
            m.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (sel != null && sel.active) { sel.toggle(r); return; }   // 252: ⋮ di mode pilih = pilih/batal juga
                Nv120.IO.execute(new Runnable() { public void run() {
                    final MediaMetadata md = Nv120.md(r);
                    ui(new Runnable() { public void run() {
                        Nv120Song.Ctx x = new Nv120Song.Ctx();
                        if (user) { x.plId = p.id; x.mapId = r.mapId; x.after = new Runnable() { public void run() { dismiss(d); openPlaylist(a, p.id); } }; }
                        Nv120Song.show(a, md, x);
                    }});
                }});
            }});
            list.addView(row);
        }
    }

    // =================================================================== edit
    static void editMenu(final Activity a, final Dialog page, final Nv120.Pl p, final List<Nv120.Row> rows) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = col(a);
        c.setPadding(0, dp(a, 10), 0, dp(a, 12));
        TextView h = Nv120.one(a, p.name, 17f, th.fg, true);
        h.setPadding(dp(a, 20), dp(a, 6), dp(a, 20), dp(a, 6));
        c.addView(h);
        final Dialog[] d = new Dialog[1];
        c.addView(row(a, th, "edit", t("pl120_rename"), null, new View.OnClickListener() { public void onClick(View v) {
            dismiss(d[0]);
            ask(a, t("pl120_rename"), t("pl120_name"), p.name, t("pl120_done"), new Nv120List.Cb<String>() { public void on(final String s) {
                Nv120.IO.execute(new Runnable() { public void run() {
                    Nv120.rename(p.id, s);
                    ui(new Runnable() { public void run() { dismiss(page); openPlaylist(a, p.id); refreshLib(a); } });
                }});
            }});
        }}));
        c.addView(row(a, th, "image", t("pl120_cover"), null, new View.OnClickListener() { public void onClick(View v) {
            dismiss(d[0]);
            Nv120Pick.pick(a, new Nv120List.Cb<Uri>() { public void on(final Uri u) {
                final Context app = a.getApplicationContext();
                Nv120.IO.execute(new Runnable() { public void run() {
                    final boolean ok = Nv120.setCover(app, p.id, u);
                    ui(new Runnable() { public void run() {
                        if (!ok) { NvUtil.toast(NvText.t("imp_fail")); return; }
                        saved(a); dismiss(page); openPlaylist(a, p.id); refreshLib(a);
                    }});
                }});
            }});
        }}));
        if (p.cover != null) c.addView(row(a, th, "trash", t("pl120_cover_rm"), null, new View.OnClickListener() { public void onClick(View v) {
            dismiss(d[0]);
            Nv120.IO.execute(new Runnable() { public void run() {
                Nv120.removeCover(p.id);
                ui(new Runnable() { public void run() { dismiss(page); openPlaylist(a, p.id); refreshLib(a); } });
            }});
        }}));
        if (!rows.isEmpty()) c.addView(row(a, th, "queue", t("pl120_order"), null, new View.OnClickListener() { public void onClick(View v) {
            dismiss(d[0]); reorder(a, page, p, rows);
        }}));
        c.addView(row(a, th, "trash", t("pl120_del"), null, new View.OnClickListener() { public void onClick(View v) {
            dismiss(d[0]);
            confirm(a, Nv105T.f("pl120_del_q", p.name), t("pl120_del"), new Runnable() { public void run() {
                Nv120.IO.execute(new Runnable() { public void run() {
                    Nv120.deletePl(p.id);
                    ui(new Runnable() { public void run() { dismiss(page); refreshLib(a); } });
                }});
            }});
        }}));
        d[0] = sheet(a, th, c);
        d[0].show();
    }

    static void refreshLib(Activity a) {
        Dialog l = libDlg;
        if (l != null && l.isShowing()) openLibrary(a);
    }

    /** Reorder (up / down) and remove, saved with "Selesai". */
    static void reorder(final Activity a, final Dialog page, final Nv120.Pl p, List<Nv120.Row> rows0) {
        final Nv120.Th th = Nv120.th(a);
        final List<Nv120.Row> rows = new ArrayList<Nv120.Row>(rows0);
        final List<Nv120.Row> removed = new ArrayList<Nv120.Row>();
        LinearLayout root = col(a);
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(a, 16), dp(a, 8), dp(a, 12), dp(a, 8));
        bar.addView(Nv120.one(a, t("pl120_order"), 20f, on(th.bg), true), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView done = pill(a, th, t("pl120_done"), true);
        bar.addView(done);
        root.addView(bar);
        ScrollView sc = new ScrollView(a);
        final LinearLayout list = col(a);
        list.setPadding(dp(a, 12), 0, dp(a, 12), dp(a, 24));
        sc.addView(list);
        root.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));
        final Dialog d = page(a, th, root);
        final Runnable[] draw = new Runnable[1];
        draw[0] = new Runnable() { public void run() {
            list.removeAllViews();
            for (int i = 0; i < rows.size(); i++) {
                final int k = i;
                Nv120.Row r = rows.get(i);
                LinearLayout row = new LinearLayout(a);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(a, 10), dp(a, 6), dp(a, 4), dp(a, 6));
                row.setBackground(Nv120.box(th.card, dp(a, 12), 0, 0));
                row.addView(cover(a, th, r.thumb, false, dp(a, 42), 6), new LinearLayout.LayoutParams(dp(a, 42), dp(a, 42)));
                LinearLayout tx = col(a);
                tx.addView(Nv120.one(a, r.title, 15f, th.fg, false));
                tx.addView(Nv120.one(a, r.artist, 12.5f, th.fg2, false));
                LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 10);
                row.addView(tx, tl);
                String[] ic = {"up", "down", "x"};
                for (int j = 0; j < 3; j++) {
                    final int op = j;
                    Nv120.Ico b = new Nv120.Ico(a, ic[j], th.fg);
                    b.setPadding(dp(a, 8), dp(a, 8), dp(a, 8), dp(a, 8));
                    b.setBackground(ripple(a));
                    b.setContentDescription(j == 2 ? t("pl120_rm") : ic[j]);
                    row.addView(b, new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
                    b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                        if (op == 0 && k > 0) rows.add(k - 1, rows.remove(k));
                        else if (op == 1 && k < rows.size() - 1) rows.add(k + 1, rows.remove(k));
                        else if (op == 2) removed.add(rows.remove(k));
                        draw[0].run();
                    }});
                }
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = dp(a, 6);
                list.addView(row, rl);
            }
        }};
        draw[0].run();
        done.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv120.IO.execute(new Runnable() { public void run() {
                for (Nv120.Row r : removed) Nv120.w1("DELETE FROM playlist_song_map WHERE id = ?", r.mapId);
                List<Long> ids = new ArrayList<Long>();
                for (Nv120.Row r : rows) ids.add(r.mapId);
                Nv120.reorder(p.id, ids);
                ui(new Runnable() { public void run() { dismiss(d); dismiss(page); openPlaylist(a, p.id); saved(a); } });
            }});
        }});
        d.show();
    }

    // =================================================================== task 1: Impor -> picker
    /** "Buat playlist baru" (name) + the existing user playlists. Main thread. */
    public static void pickTarget(final Activity a, final String suggested, final List<MediaMetadata> mds) {
        // 1.09 vc46 fx: one NovarioN sheet for every save route (Buat playlist baru / Pilih playlist / Favorit); old picker = fallback
        try { if (Nv146FxSave.show(a, suggested, mds, null)) return; } catch (Throwable ignored) {}
        pickTargetOld(a, suggested, mds);
    }

    static void pickTargetOld(final Activity a, final String suggested, final List<MediaMetadata> mds) {
        Nv120.IO.execute(new Runnable() { public void run() {
            final List<Nv120.Pl> pls = Nv120.playlists(true);
            ui(new Runnable() { public void run() { showPicker(a, suggested, mds, pls); } });
        }});
    }

    static void showPicker(final Activity a, final String suggested, final List<MediaMetadata> mds, List<Nv120.Pl> pls) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = col(a);
        c.setPadding(0, dp(a, 12), 0, dp(a, 14));
        TextView h = Nv120.one(a, t("pl120_pick"), 19f, th.fg, true);
        h.setPadding(dp(a, 20), dp(a, 4), dp(a, 20), dp(a, 8));
        c.addView(h);
        final Dialog[] d = new Dialog[1];
        c.addView(row(a, th, "plus", t("pl120_new"), null, new View.OnClickListener() { public void onClick(View v) {
            dismiss(d[0]);
            ask(a, t("pl120_new"), t("pl120_name"), suggested, t("pm119_create"), new Nv120List.Cb<String>() { public void on(final String name) {
                Nv120.IO.execute(new Runnable() { public void run() {
                    String id = Nv120.create(name);
                    int n = id == null ? -1 : Nv120.addAll(id, mds);
                    NvUtil.toast(n < 0 ? NvText.t("imp_fail") : Nv105T.f("imp116_saved", name, n));
                }});
            }});
        }}));
        if (!pls.isEmpty()) {
            TextView s = Nv120.one(a, t("pl120_exist"), 13.5f, th.fg2, true);
            s.setPadding(dp(a, 20), dp(a, 10), dp(a, 20), dp(a, 4));
            c.addView(s);
        }
        for (final Nv120.Pl p : pls) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(a, 20), dp(a, 8), dp(a, 20), dp(a, 8));
            r.addView(cover(a, th, p.thumb, false, dp(a, 44), 8, p.name, p.cover != null), new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));   // r7-pl #6
            LinearLayout tx = col(a);
            tx.addView(Nv120.one(a, p.name, 15.5f, th.fg, false));
            tx.addView(Nv120.one(a, Nv105T.f("pl120_n", p.count), 12.5f, th.fg2, false));
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 14);
            r.addView(tx, tl);
            r.setBackground(ripple(a));
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                dismiss(d[0]);
                Nv120.IO.execute(new Runnable() { public void run() {
                    int n = Nv120.addAll(p.id, mds);
                    NvUtil.toast(Nv105T.f("lm120_m_done", n, p.name));
                }});
            }});
            c.addView(r);
        }
        d[0] = sheet(a, th, c);
        d[0].show();
    }

    // =================================================================== routing (NavControllerImpl.navigate hook)
    /** true = handled here (route is a user playlist / Liked / the Playlist card). Main thread. */
    static boolean route(String route) {
        if (route == null) return false;
        try {
            Activity a = NvCtx.activity();
            if (a == null) return false;
            if (route.equals("auto_playlist/liked")) { openLiked(a); return true; }
            if (route.equals("auto_playlist/downloaded")) { openDownloaded(a); return true; }
            String id = null;
            if (route.startsWith("local_playlist/")) id = route.substring("local_playlist/".length());
            else if (route.startsWith("online_playlist/")) id = route.substring("online_playlist/".length());
            if (id == null) return false;
            int q = id.indexOf('?'); if (q >= 0) id = id.substring(0, q);
            id = Uri.decode(id);
            if (LIKED.equals(id)) { openLiked(a); return true; }
            if (!route.startsWith("local_playlist/") && !looksLocal(id)) return false;
            if (!Nv120.isUserPlaylist(id)) return false;
            openPlaylist(a, id);
            return true;
        } catch (Throwable t) { Log.w(TAG, "route " + route, t); return false; }
    }

    /** Metrolist local ids are "LP" + 8 letters (PlaylistEntityKt.generateLocalId); YouTube ids start with PL / VL / OLAK / RD … */
    static boolean looksLocal(String id) {
        return id.matches("LP[A-Za-z]{8}");
    }
}
