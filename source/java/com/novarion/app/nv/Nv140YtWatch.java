package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.PixelFormat;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.novarion.app.nv.Nv140Yt.*;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * Watch page / shorts / offline file. vc40 worker "player", redesigned in 1.04 vc41 by worker "watch".
 *
 * Watch page = one full-screen Dialog stacked over the current Activity (and over the YouTube-mode Dialog).
 * vc41 layout (ref screenshot image/60/60d22067…, ads parts left out): 16:9 player with overlay ˅ (minimize) · CC · ⚙
 * (no ⋮, no Cast, no ✦), fullscreen bottom-right; below: bold one-line title + "@handle · N suka · N x ditonton · waktu"
 * (tap = Deskripsi sheet), ONE horizontal action row (avatar · Subscribe/🔔▼ · Gabung (only with memberships) · Suka ·
 * Tidak suka · Bagikan · Download · Simpan), Komentar card, horizontal Shorts shelf, related videos. Live: LIVE badge +
 * live chat instead of comments/shorts/related. The page sits below the status bar (window insets, fixes the vc40 bug
 * where "Otomatis (480p)" + gear were drawn over the clock).
 * Mini player: ˅ or a swipe down on the player moves the same player view into Nv140WtMini inside the YouTube-mode window
 * (bottom-right above the nav); tap = back to this page, ✕ = stop + release; closing the mode releases it too.
 * Tapping a related video loads it in the same page; Back goes to the previous video, then closes (unchanged).
 */
public final class Nv140YtWatch {
    private Nv140YtWatch() {}
    static final String TAG = "Nv140Pl";
    static WeakReference<WPage> CUR = new WeakReference<WPage>(null);

    public static void open(Activity a, String videoId, Video hint) {
        try {
            if (a == null || videoId == null) return;
            if (Nv137Guest.block(a, "YouTube")) return;
            WPage p = CUR.get();
            // r9-pip: the tap that expands the mini/PiP must not also open the feed video under it
            if (p != null && p.a == a && p.file == null && Nv160Pip.blocked(videoId)) {
                if (p.minimized) p.expand();
                return;
            }
            if (p != null && p.minimized && (p.a != a || p.file != null)) { p.closeMini(); p = null; }
            if (p != null && p.a == a && p.file == null && (p.isShowing() || p.minimized)) {
                if (p.minimized) p.expand();
                p.load(videoId, hint, true);
                return;
            }
            p = new WPage(a, null);
            CUR = new WeakReference<WPage>(p);
            p.show();
            p.load(videoId, hint, false);
        } catch (Throwable t) { Log.w(TAG, "open", t); Nv140PlKit.toast(Nv140PlKit.t("pl140_err")); }
    }

    public static void openShorts(Activity a, Video start) {
        try {
            if (a == null) return;
            if (Nv137Guest.block(a, "YouTube")) return;
            WPage p = CUR.get();
            if (p != null && (p.isShowing() || p.minimized)) { p.pv.eng.pause(); if (p.mini != null) p.mini.refresh(); }
            Nv140PlShorts.openDialog(a, start);
        } catch (Throwable t) { Log.w(TAG, "shorts", t); Nv140PlKit.toast(Nv140PlKit.t("pl140_err")); }
    }

    public static void openFile(Activity a, java.io.File f, String title) {
        try {
            if (a == null || f == null) return;
            if (!f.isFile()) { Nv140PlKit.toast(Nv105T.t("tx152_yt_filenf")); return; }
            WPage old = CUR.get();
            if (old != null && old.minimized) old.closeMini();
            else if (old != null && old.isShowing()) old.pv.eng.pause();
            WPage p = new WPage(a, f);
            CUR = new WeakReference<WPage>(p);
            p.show();
            p.loadFile(f, title);
        } catch (Throwable t) { Log.w(TAG, "file", t); Nv140PlKit.toast(Nv140PlKit.t("pl140_err")); }
    }

    /** Shorts tab content for the mode shell's Shorts tab (vertical pager; pauses on detach, resumes on attach). */
    public static android.view.View shortsTab(Activity a) {
        try { return new Nv140PlShorts(a, null, null); }
        catch (Throwable t) { Log.w(TAG, "shortsTab", t); TextView v = new TextView(a); v.setText(Nv140PlKit.t("pl140_err")); v.setGravity(Gravity.CENTER); return v; }
    }

    // ---- vc41 contract (owner: worker "watch")
    /** Is the floating mini player currently shown? */
    public static boolean miniShowing() {
        WPage p = CUR.get();
        return p != null && p.minimized && p.mini != null && p.mini.isAttachedToWindow();
    }
    /**
     * 1.07 vc44 (ai): where the mini player can live. Inside the YouTube mode = the mode window (as in vc41);
     * otherwise the host Activity's own content FrameLayout (watch page opened from elsewhere in the app).
     * outside[0] = true for the Activity case. null = no host (then ˅ closes the page as before).
     */
    static FrameLayout miniHost(Activity a, boolean[] outside) {
        FrameLayout h = null;
        try { h = Nv140YtMode.layerHost(); } catch (Throwable ignored) {}
        if (h != null && h.isAttachedToWindow()) { if (outside != null) outside[0] = false; return h; }
        try {
            if (a == null || a.isFinishing() || (android.os.Build.VERSION.SDK_INT >= 17 && a.isDestroyed())) return null;
            View c = a.findViewById(android.R.id.content);
            if (c instanceof FrameLayout && c.isAttachedToWindow()) { if (outside != null) outside[0] = true; return (FrameLayout) c; }
        } catch (Throwable ignored) {}
        return null;
    }

    /** 1.07 vc44 (ai): the YouTube mode just opened -> a mini player living in the Activity moves into the mode window. */
    static void adoptMini() {
        try {
            WPage p = CUR.get();
            if (p == null || !p.minimized || p.mini == null) return;
            FrameLayout h = Nv140YtMode.layerHost();
            if (h != null) p.mini.moveTo(h, false);
        } catch (Throwable t) { Log.w(TAG, "adoptMini", t); }
    }

    /** Pause the mini player (a Short / another player starts). */
    static void pauseMini() {
        try { WPage p = CUR.get(); if (p != null && p.minimized) { p.pv.eng.pause(); if (p.mini != null) p.mini.refresh(); } } catch (Throwable ignored) {}
    }

    // ==================================================================== page
    static final class WPage extends Dialog implements Nv140PlView.Owner, Nv140PlView.Ext {
        final Activity a;
        final Nv140PlKit.Pal p;
        final java.io.File file;
        final LinearLayout root;
        final View statusStrip;
        final FrameLayout playerBox;
        final Nv140PlView pv;
        final FrameLayout bodyBox;
        final int origOrientation;
        String videoId; Video hint; Details det;
        final ArrayList<String> back = new ArrayList<String>();   // previous video ids
        Nv140PlChat chat;
        int gen;                     // load generation (ignore late callbacks of an older video)
        boolean watchedMarked;
        TextView titleTv;
        // vc41
        boolean minimized; Nv140WtMini mini;
        boolean pipHold;             // PiP: really dismissed while in PiP (hide() skipped the PiP resize); onDismiss must not clean up
        int insetTop, insetBottom;
        DlMeta fileMeta; String fileTitle;

        WPage(Activity act, java.io.File f) {
            super(act, Nv140PlKit.Pal.of(act).dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
            a = act; file = f;
            setOwnerActivity(act);
            p = Nv140PlKit.Pal.of(act);
            origOrientation = act.getRequestedOrientation();
            root = new LinearLayout(act);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(p.bg);
            statusStrip = new View(act);
            statusStrip.setBackgroundColor(0xFF000000);
            root.addView(statusStrip, new LinearLayout.LayoutParams(-1, 0));
            pv = new Nv140PlView(act, false);
            playerBox = new FrameLayout(act) {
                @Override protected void onMeasure(int ws, int hs) {
                    if (pv.fullscreen) { super.onMeasure(ws, hs); return; }
                    int w = MeasureSpec.getSize(ws);
                    super.onMeasure(ws, MeasureSpec.makeMeasureSpec(w * 9 / 16, MeasureSpec.EXACTLY));
                }
            };
            playerBox.setBackgroundColor(0xFF000000);
            pv.owner = this;
            pv.enableExt();
            playerBox.addView(pv, new FrameLayout.LayoutParams(-1, -1));
            root.addView(playerBox, new LinearLayout.LayoutParams(-1, -2));
            bodyBox = new FrameLayout(act);
            root.addView(bodyBox, new LinearLayout.LayoutParams(-1, 0, 1));
            setContentView(root);
            // vc41: the page always lays out behind the system bars and pads itself with the real insets
            // (black strip under the status bar, nav-bar padding at the bottom; none in fullscreen).
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                insetTop = in.getSystemWindowInsetTop(); insetBottom = in.getSystemWindowInsetBottom();
                applyInsets();
                return in.consumeSystemWindowInsets();
            }});
            Window w = getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(0));          // root paints the page; transparent for the swipe-down drag
                w.setFormat(PixelFormat.TRANSLUCENT);
                w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
                try {
                    w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                    w.setStatusBarColor(0xFF000000);
                    w.setNavigationBarColor(p.bg);
                } catch (Throwable ignored) {}
                sysUi(false);
                w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
                w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
            setOnKeyListener(new DialogInterface.OnKeyListener() { public boolean onKey(DialogInterface d, int k, KeyEvent e) {
                if (k != KeyEvent.KEYCODE_BACK) return false;
                if (e.getAction() == KeyEvent.ACTION_UP && !e.isCanceled()) goBack();
                return true;
            }});
            setOnDismissListener(new DialogInterface.OnDismissListener() { public void onDismiss(DialogInterface d) {
                if (pipHold) return;                       // PiP hold: Nv158Pip re-shows this same page on restore
                if (minimized || isShowing()) return;      // minimized into the mini player: keep everything alive
                cleanup();
            }});
        }

        void sysUi(boolean full) {
            Window w = getWindow();
            if (w == null) return;
            try {
                int f = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
                if (full) f |= View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
                else if (!p.dark) f |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                w.getDecorView().setSystemUiVisibility(f);
                if (full) w.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN); else w.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            } catch (Throwable ignored) {}
        }

        void applyInsets() {
            boolean full = pv.fullscreen;
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) statusStrip.getLayoutParams();
            int top = full ? 0 : insetTop;
            if (lp.height != top) { lp.height = top; statusStrip.setLayoutParams(lp); }
            root.setPadding(0, 0, 0, full ? 0 : insetBottom);
            root.setBackgroundColor(full ? 0xFF000000 : p.bg);
        }

        // r5-yt item 2: Android 13+ with android:enableOnBackInvokedCallback="true" (app manifest) never delivers KEYCODE_BACK to
        // the key listener above; the Dialog's default OnBackInvokedCallback calls onBackPressed() -> cancel() = page closed.
        // Route it to goBack() too (one press is handled once: Nv156YtHold.back).
        final long[] backAt = {0};
        @Override public void onBackPressed() { goBack(); }   // r5-yt
        Object backCb;   // r5-yt: API 33+ explicit Back callback (outranks the dialog's system default = close)
        @Override protected void onStart() { super.onStart(); if (android.os.Build.VERSION.SDK_INT >= 33 && backCb == null) backCb = Nv156YtBack.register(this, new Runnable() { public void run() { goBack(); } }); }   // r5-yt
        @Override protected void onStop() { if (backCb != null) { Nv156YtBack.unregister(this, backCb); backCb = null; } super.onStop(); }   // r5-yt

        void goBack() {
            if (!Nv156YtHold.back(backAt)) return;   // r5-yt: same press already handled
            if (pv.fullscreen) { pv.setFullscreen(false); onFullscreen(false); return; }
            // 1.23 r2 task 18b (yt): phone Back = the on-screen ˅ -> floating mini tab (keeps playing). Only when no mini host
            // exists (then ˅ would close the page too) the old order applies: previous video, then close.
            if (Nv153Yt.backMinimizes(this)) { minimize(); return; }
            if (!back.isEmpty()) { String prev = back.remove(back.size() - 1); load(prev, null, false); return; }
            dismiss();
        }

        void cleanup() {
            gen++;
            if (chat != null) { chat.stop(); chat = null; }
            if (mini != null) { try { mini.release(); } catch (Throwable ignored) {} mini = null; }
            minimized = false;
            try { pv.release(); } catch (Throwable ignored) {}
            try { a.setRequestedOrientation(origOrientation); } catch (Throwable ignored) {}
            if (CUR.get() == this) CUR = new WeakReference<WPage>(null);
        }

        // ---------------------------------------------------------------- vc41 mini player
        @Override public void onMinimize() { minimize(); }

        /** ˅ / swipe down: into the mini player (YouTube mode window, or since 1.07 the Activity content); no host -> close. */
        void minimize() {
            if (minimized || pv.fullscreen) return;
            final boolean[] outside = {false};
            FrameLayout host = miniHost(a, outside);   // 1.07 vc44: also outside the YouTube mode (Activity content)
            if (host == null || !host.isAttachedToWindow()) { dismiss(); return; }
            try {
                minimized = true;
                if (chat != null) chat.stop();          // live chat pauses in the mini player; restarted on expand
                playerBox.removeView(pv);
                mini = new Nv140WtMini(a, pv, new Nv140WtMini.Cb() {
                    public void onExpand() { expand(); }
                    public void onClose() { closeMini(); }
                    public void onDetachedWhileMini() { mini = null; minimized = false; cleanup(); }  // mode closed
                });
                mini.attachTo(host, outside[0]);
                dismiss();
                Nv158Pip.sync(a);   // r9-pip: auto-enter params for the mini surface
                root.setTranslationY(0); root.setAlpha(1f);
            } catch (Throwable t) {
                Log.w(TAG, "minimize", t);
                minimized = false;
                if (mini != null) { try { mini.release(); } catch (Throwable ignored) {} mini = null; }
                if (pv.getParent() == null) playerBox.addView(pv, 0, new FrameLayout.LayoutParams(-1, -1));
                pv.setMini(false);
                root.setTranslationY(0); root.setAlpha(1f);
            }
        }

        /** Mini player tapped (or another video opened): the page comes back with the same player at the same position. */
        void expand() {
            if (!minimized) return;
            Nv160Pip.arm(videoId);   // r9-pip: expand returns to this same video, nothing else
            try {
                if (mini != null) { mini.release(); mini = null; }
                if (pv.getParent() != null) ((android.view.ViewGroup) pv.getParent()).removeView(pv);
                playerBox.addView(pv, 0, new FrameLayout.LayoutParams(-1, -1));
                pv.setMini(false);
                minimized = false;
                root.setTranslationY(0); root.setAlpha(1f);
                show();
                root.requestApplyInsets();
                if (chat != null) { chat.stopped = false; chat.start(); }
                Nv158Pip.sync(a);   // r9-pip
            } catch (Throwable t) { Log.w(TAG, "expand", t); closeMini(); }
        }

        /** ✕ on the mini player: stop + release everything. */
        void closeMini() {
            if (mini != null) { try { mini.release(); } catch (Throwable ignored) {} mini = null; }
            minimized = false;
            try { if (isShowing()) dismiss(); } catch (Throwable ignored) {}
            cleanup();
        }

        @Override public void onDrag(float dy) {
            root.setTranslationY(dy);
            float h = Math.max(1, root.getHeight());
            root.setAlpha(Math.max(0.35f, 1f - dy / h * 0.9f));
        }

        @Override public void onDragEnd(float dy, float vy) {
            float h = Math.max(1, root.getHeight());
            boolean canMini = false;
            try { canMini = miniHost(a, null) != null; } catch (Throwable ignored) {}   // 1.07 vc44: outside the mode too
            if (canMini && (dy > h * 0.18f || vy > Nv140PlKit.dp(a, 900) && dy > Nv140PlKit.dp(a, 24))) {
                root.animate().translationY(h * 0.6f).alpha(0.2f).setDuration(140).withEndAction(new Runnable() { public void run() { minimize(); } }).start();
            } else {
                root.animate().translationY(0).alpha(1f).setDuration(160).start();
            }
        }

        // ---------------------------------------------------------------- fullscreen
        @Override public void onFullscreen(boolean on) {
            try {
                bodyBox.setVisibility(on ? View.GONE : View.VISIBLE);
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) playerBox.getLayoutParams();
                lp.height = on ? 0 : -2; lp.weight = on ? 1 : 0;
                playerBox.setLayoutParams(lp);
                boolean portraitVideo = pv.vh > pv.vw;
                a.setRequestedOrientation(on ? (portraitVideo ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT : ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) : origOrientation);
                sysUi(on);
                applyInsets();
                root.requestApplyInsets();
                playerBox.requestLayout();
            } catch (Throwable t) { Log.w(TAG, "fs", t); }
        }
        @Override public void onEnded() {
            // 247 putar otomatis selanjutnya (toggle di gear YouTube, default aktif)
            try { if (file == null && Nv152YtSheet.autoplay()) onNext(); } catch (Throwable ignored) {}
        }
        @Override public void onPrev() {
            try {
                if (!back.isEmpty()) { String prev = back.remove(back.size() - 1); load(prev, null, false); }
                else { pv.eng.seekTo(0); pv.eng.play(); }
            } catch (Throwable ignored) {}
        }
        @Override public void onNext() {
            try {
                if (det != null && det.related != null)
                    for (Video v : det.related) if (v != null && v.id != null && !v.id.equals(videoId)) { load(v.id, v, true); return; }
            } catch (Throwable ignored) {}
        }
        @Override public void onRetry() {
            if (file != null) { loadFile(file, null); return; }
            if (videoId != null) startPlayback(videoId, true);
        }

        // ---------------------------------------------------------------- offline file (vc41: Selengkapnya + channel row)
        void loadFile(final java.io.File f, String title) {
            pv.setLive(false);
            pv.setCaptions(null);
            pv.eng.playFile(f);
            if (title == null && bodyBox.getChildCount() > 0) return;
            fileTitle = title;
            renderFile(f);
            final int g = gen;
            Nv140PlKit.bg(new Nv140PlKit.Job<DlMeta>() { public DlMeta run() { return Nv140YtUi.dlMetaForFile(a, f); } },
                new Nv140PlKit.Done<DlMeta>() { public void on(DlMeta m) {
                    if (g != gen) return;
                    fileMeta = m;
                    if (m != null) renderFile(f);
                }});
        }

        void renderFile(java.io.File f) {
            final DlMeta m = fileMeta;
            final String title = fileTitle != null ? fileTitle : m != null && m.title != null ? m.title : f.getName();
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            int d = Nv140PlKit.dp(a, 12);
            col.setPadding(d, d, d, d);
            LinearLayout trow = new LinearLayout(a);
            trow.setGravity(Gravity.CENTER_VERTICAL);
            TextView tt = Nv140PlKit.lines(Nv140PlKit.tv(a, title, 17, p.text, true), 2);
            trow.addView(tt, new LinearLayout.LayoutParams(0, -2, 1));
            TextView more = Nv140PlKit.tv(a, Nv140PlKit.t("wt141_more"), 13, p.text, true);
            more.setPadding(Nv140PlKit.dp(a, 12), Nv140PlKit.dp(a, 7), Nv140PlKit.dp(a, 12), Nv140PlKit.dp(a, 7));
            Nv140PlKit.press(more, p.press, p.chip, Nv140PlKit.dp(a, 999));
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-2, -2);
            mlp.leftMargin = Nv140PlKit.dp(a, 10);
            trow.addView(more, mlp);
            View.OnClickListener openDesc = new View.OnClickListener() { public void onClick(View v) { Nv140WtDesc.show(a, Nv140WtDesc.of(fileMeta, title)); } };
            more.setOnClickListener(openDesc);
            tt.setOnClickListener(openDesc);
            col.addView(trow);
            String sub = Nv140PlKit.t("pl140_offline");
            if (m != null) sub = join(sub, join(m.views, m.published != null ? m.published : m.dateText));
            TextView st = Nv140PlKit.lines(Nv140PlKit.tv(a, sub, 13, p.text2, false), 1);
            st.setPadding(0, d / 2, 0, 0);
            col.addView(st);
            if (m != null && m.channel != null) {
                LinearLayout cr = new LinearLayout(a);
                cr.setGravity(Gravity.CENTER_VERTICAL);
                cr.setPadding(0, d, 0, 0);
                ImageView av = Nv140PlKit.circle(a, p.ph);
                int s = Nv140PlKit.dp(a, 40);
                cr.addView(av, new LinearLayout.LayoutParams(s, s));
                Nv140PlKit.img(av, m.channelThumb, s);     // cached image when offline; placeholder circle otherwise
                LinearLayout tx = new LinearLayout(a);
                tx.setOrientation(LinearLayout.VERTICAL);
                tx.setPadding(d, 0, 0, 0);
                tx.addView(Nv140PlKit.lines(Nv140PlKit.tv(a, m.channel, 15, p.text, true), 1));
                if (m.channelSubs != null) { TextView cs = Nv140PlKit.lines(Nv140PlKit.tv(a, m.channelSubs, 12, p.text2, false), 1); cs.setPadding(0, Nv140PlKit.dp(a, 3), 0, 0); tx.addView(cs); }
                cr.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
                col.addView(cr);
            }
            ScrollView sv = new ScrollView(a);
            sv.addView(col);
            bodyBox.removeAllViews();
            bodyBox.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        }

        // ---------------------------------------------------------------- video
        void load(String id, Video h, boolean pushCurrent) {
            if (pushCurrent && videoId != null && !videoId.equals(id)) { back.add(videoId); while (back.size() > 30) back.remove(0); }
            final int g = ++gen;
            videoId = id; hint = h; det = null; watchedMarked = false;
            if (chat != null) { chat.stop(); chat = null; }
            if (pv.fullscreen) { pv.setFullscreen(false); onFullscreen(false); }
            pv.setLive(h != null && h.live);
            pv.setCaptions(null);
            pv.onQuality("");
            startPlayback(id, false);
            renderSkeleton();
            final String vid = id;
            Nv140PlKit.bg(new Nv140PlKit.Job<Res<Details>>() { public Res<Details> run() { return Nv140YtApi.details(a, vid); } },
                new Nv140PlKit.Done<Res<Details>>() { public void on(Res<Details> r) {
                    if (g != gen || !(isShowing() || minimized)) return;
                    if (r != null && r.ok && r.v != null) { det = r.v; render(); refreshDlMeta(r.v); }
                    else renderError(r);
                }});
        }

        /** vc41: old 1.03 downloads get their description/likes/views/date/channel stored once the video is opened online. */
        void refreshDlMeta(final Details d) {
            try { Nv140PlKit.EX.execute(new Runnable() { public void run() { try { Nv140YtUi.dlRefreshMeta(a, d); } catch (Throwable t) { Log.w(TAG, "dlRefreshMeta", t); } } }); }
            catch (Throwable ignored) {}
        }

        void startPlayback(final String id, final boolean fresh) {
            final int g = gen;
            pv.loading();
            // 249: resolvePlayable mem-probe URL & ganti client bila ditolak (403/PO token),
            // bukan mengulang client pertama yang sama seperti retry lama.
            Nv140PlKit.bg(new Nv140PlKit.Job<Nv140PlRes.Streams>() { public Nv140PlRes.Streams run() { return Nv140YtStream.resolvePlayable(a, id, fresh); } },
                new Nv140PlKit.Done<Nv140PlRes.Streams>() { public void on(Nv140PlRes.Streams s) {
                    if (g != gen || !(isShowing() || minimized)) return;
                    if (s == null || !s.ok()) { pv.onError(s != null && s.err != null ? s.err : Nv140PlKit.t("pl140_err")); return; }
                    pv.setLive(s.live);
                    pv.eng.retries = 0;
                    pv.eng.playStreams(s, 0);
                    if (!fresh || pv.ccTracks == null) pv.setCaptions(s.live ? null : s.captions);
                    if (det == null && s.title != null && titleTv != null && titleTv.getText().length() == 0) titleTv.setText(s.title);
                    if (!watchedMarked) {
                        watchedMarked = true;
                        try { Nv140PlKit.EX.execute(new Runnable() { public void run() { Nv140PlRes.markWatched(a, id); } }); } catch (Throwable ignored) {}
                    }
                }});
        }

        // ---------------------------------------------------------------- body
        int pad() { return Nv140PlKit.dp(a, 12); }

        TextView titleView(String t) {
            TextView tv = Nv140PlKit.lines(Nv140PlKit.tv(a, t == null ? "" : t, 18, p.text, true), 1);
            tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            tv.setPadding(pad(), pad(), pad(), 0);
            return tv;
        }

        void renderSkeleton() {
            bodyBox.removeAllViews();
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            int d = pad();
            titleTv = titleView(hint != null ? hint.title : "");
            col.addView(titleTv);
            if (hint != null) {
                TextView m = Nv140PlKit.lines(Nv140PlKit.tv(a, join(hint.channel, join(hint.views, hint.published)), 13, p.text2, false), 1);
                m.setPadding(d, d / 3, d, 0);
                col.addView(m);
            }
            View.OnClickListener od = new View.OnClickListener() { public void onClick(View v) { openDescription(); } };
            titleTv.setOnClickListener(od);
            android.widget.ProgressBar pb = new android.widget.ProgressBar(a);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 32), Nv140PlKit.dp(a, 32));
            lp.gravity = Gravity.CENTER_HORIZONTAL; lp.topMargin = d * 2;
            col.addView(pb, lp);
            bodyBox.addView(col, new FrameLayout.LayoutParams(-1, -2));
        }

        void renderError(Res<?> r) {
            bodyBox.removeAllViews();
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            int d = pad();
            String t = hint != null && hint.title != null ? hint.title : pv.eng.st != null ? pv.eng.st.title : null;
            titleTv = titleView(t);
            col.addView(titleTv);
            col.addView(actionRow(null));          // share / download / save still usable without details
            TextView e = Nv140PlKit.tv(a, Nv140PlKit.errText(r), 14, p.text2, false);
            e.setPadding(d, d, d, d / 2);
            col.addView(e);
            TextView retry = Nv140PlKit.tv(a, Nv140PlKit.t("pl140_retry"), 14, Nv140PlKit.RED_BTN, true);
            retry.setPadding(d, d / 2, d, d / 2);
            retry.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { reloadDetails(); } });
            col.addView(retry);
            ScrollView sv = new ScrollView(a);
            sv.addView(col);
            bodyBox.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        }

        /** Retry only the details (the player keeps playing). */
        void reloadDetails() {
            final int g = gen; final String vid = videoId;
            renderSkeleton();
            Nv140PlKit.bg(new Nv140PlKit.Job<Res<Details>>() { public Res<Details> run() { return Nv140YtApi.details(a, vid); } },
                new Nv140PlKit.Done<Res<Details>>() { public void on(Res<Details> r) {
                    if (g != gen || !(isShowing() || minimized)) return;
                    if (r != null && r.ok && r.v != null) { det = r.v; render(); refreshDlMeta(r.v); } else renderError(r);
                }});
        }

        Video vid() {
            if (det != null && det.video != null) {
                if (det.video.id == null) det.video.id = videoId;
                if (det.video.thumb == null) det.video.thumb = Nv140PlKit.thumb(videoId);
                return det.video;
            }
            Video v = new Video();
            v.id = videoId;
            if (hint != null) { v.title = hint.title; v.channel = hint.channel; v.channelId = hint.channelId; v.thumb = hint.thumb; v.duration = hint.duration; v.live = hint.live; v.views = hint.views; v.published = hint.published; v.channelThumb = hint.channelThumb; }
            if (v.title == null && pv.eng.st != null) v.title = pv.eng.st.title;
            if (v.thumb == null) v.thumb = Nv140PlKit.thumb(videoId);
            return v;
        }

        /** Deskripsi sheet (same sheet as the offline page). */
        void openDescription() {
            Nv140WtDesc.Data x;
            if (det != null) {
                x = Nv140WtDesc.of(det, vid().title);
                final Channel ch = channelOf(det);
                if (ch.id != null) x.onChannel = new Runnable() { public void run() { openChannel(ch.id); } };
            } else {
                Video v = vid();
                x = new Nv140WtDesc.Data();
                x.title = v.title; x.views = v.views; x.dateText = v.published; x.channel = v.channel; x.channelThumb = v.channelThumb;
            }
            Nv140WtDesc.show(a, x);
        }

        /** Channel page: in the YouTube mode the watch page becomes the mini player and the channel opens inside the mode. */
        void openChannel(final String id) {
            if (id == null) return;
            boolean mode = false;
            try { mode = Nv140YtMode.layerHost() != null; } catch (Throwable ignored) {}
            if (mode && !pv.fullscreen) {
                minimize();
                NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                    try { Nv140YtUi.openChannel(a, id); } catch (Throwable t) { Nv140PlKit.toast(Nv140PlKit.t("pl140_notyet")); }
                }}, 220);
                return;
            }
            pv.eng.pause();
            try { Nv140YtUi.openChannel(a, id); } catch (Throwable t) { Nv140PlKit.toast(Nv140PlKit.t("pl140_notyet")); }
        }

        Channel channelOf(Details d) {
            Channel ch = d.channel != null ? d.channel : new Channel();
            d.channel = ch;
            if (ch.id == null && d.video != null) ch.id = d.video.channelId;
            if (ch.name == null && d.video != null) ch.name = d.video.channel;
            if (ch.thumb == null && d.video != null) ch.thumb = d.video.channelThumb;
            return ch;
        }

        /** "@handle · 19 jt suka · 1,7 M x ditonton · 16 tahun yang lalu" (live: "@handle · N sedang menonton · N suka"). */
        String metaLine(Details d, boolean live) {
            Video v = vid();
            Channel ch = channelOf(d);
            String who = d.handle != null ? d.handle : ch.handle != null ? ch.handle : ch.name;
            String likes = d.likes != null && d.likes.matches(".*\\d.*") ? d.likes + " " + Nv140PlKit.t("wt141_likes_n") : null;
            String views = v.views != null ? v.views : d.viewsFull;
            if (live) return join(who, join(d.viewsFull != null ? d.viewsFull : views, likes));
            return join(who, join(likes, join(views, v.published != null ? v.published : d.dateText)));
        }

        void render() {
            final Details d = det;
            bodyBox.removeAllViews();
            if (chat != null) { chat.stop(); chat = null; }
            boolean live = d.live || pv.eng.live;
            pv.setLive(live);
            int pad = pad();
            LinearLayout info = new LinearLayout(a);
            info.setOrientation(LinearLayout.VERTICAL);

            // bold one-line title + meta line (both open the Deskripsi sheet)
            Video v = vid();
            titleTv = titleView(v.title);
            info.addView(titleTv);
            TextView mt = Nv140PlKit.lines(Nv140PlKit.tv(a, metaLine(d, live), 13, p.text2, false), 1);
            mt.setPadding(pad, Nv140PlKit.dp(a, 5), pad, 0);
            info.addView(mt);
            View.OnClickListener od = new View.OnClickListener() { public void onClick(View x) { openDescription(); } };
            titleTv.setOnClickListener(od); mt.setOnClickListener(od);

            info.addView(actionRow(d));

            if (live) {
                // compact info (scrollable, limited height) + live chat panel filling the rest; no comments/shorts/related
                ScrollView sv = new ScrollView(a);
                sv.addView(info);
                LinearLayout col = new LinearLayout(a);
                col.setOrientation(LinearLayout.VERTICAL);
                int maxInfo = Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.22f);
                col.addView(sv, new LinearLayout.LayoutParams(-1, -2));
                col.addView(divider());
                chat = new Nv140PlChat(a, p, d.liveChatCont);
                col.addView(chat.view, new LinearLayout.LayoutParams(-1, 0, 1));
                bodyBox.addView(col, new FrameLayout.LayoutParams(-1, -1));
                if (maxInfo > 0) capHeight(sv, maxInfo);
                if (!minimized) chat.start();
                return;
            }

            info.addView(commentsCard(d));
            if (d.shortsShelf != null && !d.shortsShelf.isEmpty()) info.addView(shortsShelf(d.shortsShelf));
            final LinearLayout rel = new LinearLayout(a);
            rel.setOrientation(LinearLayout.VERTICAL);
            rel.setPadding(0, pad / 2, 0, pad);
            info.addView(rel);
            addRelated(rel, d.related);
            final ScrollView sv = new ScrollView(a);
            sv.addView(info);
            bodyBox.addView(sv, new FrameLayout.LayoutParams(-1, -1));
            // related continuation near the end
            final String[] cont = {d.relatedCont};
            final boolean[] busy = {false};
            final int g = gen;
            sv.setOnScrollChangeListener(new View.OnScrollChangeListener() { public void onScrollChange(View x, int sx, int sy, int ox, int oy) {
                if (busy[0] || cont[0] == null) return;
                View c = sv.getChildAt(0);
                if (c == null || sy + sv.getHeight() < c.getHeight() - Nv140PlKit.dp(a, 600)) return;
                busy[0] = true;
                final String ct = cont[0];
                Nv140PlKit.bg(new Nv140PlKit.Job<Res<VPage>>() { public Res<VPage> run() { return wrap(Nv140YtApi.related(a, ct)); } },
                    new Nv140PlKit.Done<Res<VPage>>() { public void on(Res<VPage> r) {
                        busy[0] = false;
                        if (g != gen) return;
                        if (r == null || !r.ok || r.v == null) { cont[0] = null; return; }
                        cont[0] = r.v.page.cont;
                        addRelated(rel, r.v.page.items);
                    }});
            }});
        }

        /** Limit a wrap-content view to maxPx (live: info block above the chat). */
        void capHeight(final View v, final int maxPx) {
            v.post(new Runnable() { public void run() {
                if (v.getHeight() > maxPx) { android.view.ViewGroup.LayoutParams lp = v.getLayoutParams(); lp.height = maxPx; v.setLayoutParams(lp); }
            }});
        }

        View divider() { View v = new View(a); v.setBackgroundColor(p.line); v.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, Nv140PlKit.dp(a, 0.7f)))); return v; }

        // ---------------------------------------------------------------- action row (vc41: ONE horizontal scrollable row, no ⋯)
        View actionRow(final Details d) {
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            hs.setOverScrollMode(View.OVER_SCROLL_NEVER);
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int pad = pad();
            row.setPadding(pad, pad, pad, pad);
            hs.addView(row);
            if (d != null) {
                final Channel ch = channelOf(d);
                // channel avatar -> channel page
                ImageView av = Nv140PlKit.circle(a, p.ph);
                int s = Nv140PlKit.dp(a, 34);
                LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(s, s);
                alp.rightMargin = Nv140PlKit.dp(a, 10);
                row.addView(av, alp);
                Nv140PlKit.img(av, ch.thumb, s);
                av.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { openChannel(ch.id); } });
                // Subscribe (red) / subscribed grey pill with bell + ▼ (unsubscribe asks first)
                final Pill sub = new Pill(row, null, null);
                paintSubPill(sub, ch.subscribed);
                sub.v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { subPillClick(ch, sub); } });
                // Gabung only when the channel offers memberships -> official join page (payment never inside NovarioN)
                if (ch.hasMembership) {
                    Pill join = new Pill(row, null, Nv140PlKit.t("wt141_join"));
                    join.v.setBackground(Nv140PlKit.round(p.dark ? 0xFFF1F1F1 : 0xFF0F0F0F, 999));
                    join.tv.setTextColor(p.dark ? 0xFF0F0F0F : 0xFFFFFFFF);
                    join.v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                        try { Nv140YtUi.openJoin(a, ch.id, ch.joinUrl); } catch (Throwable t) { Log.w(TAG, "join", t); Nv140PlKit.toast(Nv140PlKit.t("pl140_notyet")); }
                    }});
                }
                View gap = new View(a); row.addView(gap, new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 6), 1));
            }
            // 1.05 vc42 AI (A): ✦ Tanya AI — summary / questions / moments, MM:SS in the answer seek this video
            final Pill ask = new Pill(row, null, Nv142AiUi.askLabel());
            ask.v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                try {
                    Video v0 = vid();
                    String chName = null;
                    try { if (d != null) { Channel c0 = channelOf(d); chName = c0 == null ? null : c0.name; } } catch (Throwable ignored) {}
                    if (chName == null && v0 != null) chName = v0.channel;
                    String desc = d != null ? d.description : null;
                    String ua = pv.eng.st != null ? pv.eng.st.ua : null;
                    Nv142AiUi.openVideo(a, videoId, v0 == null ? null : v0.title, chName, desc, pv.ccTracks, ua, p.dark, new Nv142AiUi.Seek() {
                        public void to(long ms) { try { pv.eng.seekTo(ms); pv.eng.play(); } catch (Throwable t) { Log.w(TAG, "ai seek", t); } }
                    });
                } catch (Throwable t) { Log.w(TAG, "ai", t); }
            }});
            final int ls = d == null ? 0 : d.likeStatus;
            final Pill like = new Pill(row, ls == 1 ? "liked" : "like", d != null && d.likes != null && d.likes.length() > 0 ? d.likes : Nv140PlKit.t("pl140_like"));
            final Pill dis = new Pill(row, ls == -1 ? "disliked" : "dislike", Nv140PlKit.t("pl140_dislike"));
            Pill share = new Pill(row, "share", Nv140PlKit.t("pl140_share"));
            Pill dl = new Pill(row, "download", Nv140PlKit.t("pl140_dl"));
            Pill save = new Pill(row, "save", Nv140PlKit.t("pl140_save"));
            if (d == null) { like.v.setAlpha(0.4f); dis.v.setAlpha(0.4f); like.v.setEnabled(false); dis.v.setEnabled(false); }
            else {
                like.v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { rate(d, d.likeStatus == 1 ? 0 : 1, like, dis); } });
                dis.v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { rate(d, d.likeStatus == -1 ? 0 : -1, like, dis); } });
            }
            share.v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { share(a, videoId, vid().title, false); } });
            dl.v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                if (pv.eng.live) { Nv140PlKit.toast(Nv105T.t("yt152_live_nodl")); return; }
                try { Nv140YtUi.download(a, vid()); } catch (Throwable t) { Log.w(TAG, "dl", t); Nv140PlKit.toast(Nv140PlKit.t("pl140_notyet")); }
            }});
            save.v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { Nv140PlSave.show(a, videoId, d != null && d.savedWL); } });
            return hs;
        }

        void rate(final Details d, final int status, final Pill like, final Pill dis) {
            final int old = d.likeStatus;
            d.likeStatus = status;
            paintRate(d, like, dis);
            final String id = videoId; final int g = gen;
            Nv140PlKit.bg(new Nv140PlKit.Job<Res<Boolean>>() { public Res<Boolean> run() { return Nv140YtApi.rate(a, id, status); } },
                new Nv140PlKit.Done<Res<Boolean>>() { public void on(Res<Boolean> r) {
                    if (r != null && r.ok) return;
                    d.likeStatus = old;
                    if (g == gen) paintRate(d, like, dis);
                    Nv140PlKit.toast(Nv140PlKit.errText(r));
                }});
        }
        void paintRate(Details d, Pill like, Pill dis) {
            like.ic.set(d.likeStatus == 1 ? "liked" : "like", p.text);
            dis.ic.set(d.likeStatus == -1 ? "disliked" : "dislike", p.text);
        }

        /** Rounded grey pill: [icon] label (icon or label may be null). */
        final class Pill {
            final LinearLayout v; Nv140PlKit.Ic ic; Nv140PlKit.Ic ic2; final TextView tv;
            Pill(LinearLayout row, String icon, String label) {
                v = new LinearLayout(a);
                v.setGravity(Gravity.CENTER_VERTICAL);
                int h = Nv140PlKit.dp(a, 14);
                v.setPadding(h, 0, h, 0);
                Nv140PlKit.press(v, p.press, p.chip, Nv140PlKit.dp(a, 999));
                if (icon != null) {
                    ic = Nv140PlKit.icon(a, icon, p.text);
                    v.addView(ic, new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 20), Nv140PlKit.dp(a, 20)));
                }
                tv = Nv140PlKit.lines(Nv140PlKit.tv(a, label == null ? "" : label, 13, p.text, true), 1);
                if (icon != null) tv.setPadding(Nv140PlKit.dp(a, 6), 0, 0, 0);
                tv.setVisibility(label == null ? View.GONE : View.VISIBLE);
                v.addView(tv);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, Nv140PlKit.dp(a, 36));
                lp.rightMargin = Nv140PlKit.dp(a, 8);
                row.addView(v, lp);
            }
        }

        void paintSubPill(Pill s, boolean on) {
            s.v.removeAllViews();
            if (on) {
                Nv140PlKit.press(s.v, p.press, p.chip, Nv140PlKit.dp(a, 999));
                s.ic = Nv140PlKit.icon(a, "bell", p.text);
                s.v.addView(s.ic, new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 20), Nv140PlKit.dp(a, 20)));
                s.ic2 = Nv140PlKit.icon(a, "down", p.text);
                LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 16), Nv140PlKit.dp(a, 16));
                dl.leftMargin = Nv140PlKit.dp(a, 4);
                s.v.addView(s.ic2, dl);
                s.v.setContentDescription(Nv140PlKit.t("pl140_subbed"));
            } else {
                Nv140PlKit.press(s.v, 0x33FFFFFF, Nv140PlKit.RED_BTN, Nv140PlKit.dp(a, 999));
                s.tv.setText(Nv140PlKit.t("wt141_sub"));
                s.tv.setTextColor(0xFFFFFFFF);
                s.tv.setPadding(0, 0, 0, 0);
                s.tv.setVisibility(View.VISIBLE);
                s.v.addView(s.tv);
                s.v.setContentDescription(Nv140PlKit.t("wt141_sub"));
            }
        }

        void subPillClick(final Channel ch, final Pill s) {
            if (ch == null || ch.id == null) { Nv140PlKit.toast(Nv140PlKit.t("pl140_err")); return; }
            if (ch.subscribed) {
                new AlertDialog.Builder(a).setMessage("Berhenti subscribe dari " + (ch.name == null ? Nv105T.t("tx152_yt_this_ch") : ch.name) + "?")
                    .setNegativeButton(Nv140PlKit.t("pl140_cancel"), null)
                    .setPositiveButton("Berhenti subscribe", new DialogInterface.OnClickListener() { public void onClick(DialogInterface di, int w) { doSubPill(ch, false, s); } })
                    .show();
            } else doSubPill(ch, true, s);
        }

        void doSubPill(final Channel ch, final boolean on, final Pill s) {
            ch.subscribed = on; paintSubPill(s, on);
            Nv140PlKit.bg(new Nv140PlKit.Job<Res<Boolean>>() { public Res<Boolean> run() { return Nv140YtApi.subscribe(a, ch.id, on); } },
                new Nv140PlKit.Done<Res<Boolean>>() { public void on(Res<Boolean> r) {
                    if (r != null && r.ok) return;
                    ch.subscribed = !on; paintSubPill(s, !on);
                    Nv140PlKit.toast(Nv140PlKit.errText(r));
                }});
        }

        // ---------------------------------------------------------------- Komentar card (avatar + "Komentar..." input, top comment preview)
        View commentsCard(final Details d) {
            int pad = pad();
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(pad + 2, pad, pad + 2, pad);
            Nv140PlKit.press(card, p.press, p.chip, Nv140PlKit.dp(a, 12));
            LinearLayout h = new LinearLayout(a);
            h.setGravity(Gravity.CENTER_VERTICAL);
            h.addView(Nv140PlKit.tv(a, Nv140PlKit.t("pl140_comments"), 15, p.text, true));
            final TextView cnt = Nv140PlKit.tv(a, d.commentsCount != null ? "  " + d.commentsCount : "", 13, p.text2, false);
            h.addView(cnt);
            card.addView(h);
            final LinearLayout top = new LinearLayout(a);      // top comment preview (filled async)
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.setVisibility(View.GONE);
            card.addView(top);
            if (d.commentsCont == null) {
                TextView off = Nv140PlKit.tv(a, Nv140PlKit.t("pl140_no_comments"), 13, p.text2, false);
                off.setPadding(0, pad / 2 + 2, 0, 0);
                card.addView(off);
            } else {
                LinearLayout in = new LinearLayout(a);
                in.setGravity(Gravity.CENTER_VERTICAL);
                in.setPadding(0, pad / 2 + 2, 0, 0);
                ImageView me = Nv140PlKit.circle(a, p.ph);
                int s = Nv140PlKit.dp(a, 28);
                in.addView(me, new LinearLayout.LayoutParams(s, s));
                Account acc = Nv140YtApi.cachedAccount;
                if (acc != null) Nv140PlKit.img(me, acc.thumb, s);
                TextView hintTv = Nv140PlKit.tv(a, Nv140PlKit.t("wt141_comment_hint"), 13, p.text2, false);
                hintTv.setBackground(Nv140PlKit.round(p.greyBtn, 999));
                hintTv.setPadding(pad, Nv140PlKit.dp(a, 8), pad, Nv140PlKit.dp(a, 8));
                LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(0, -2, 1);
                hl.leftMargin = Nv140PlKit.dp(a, 10);
                in.addView(hintTv, hl);
                card.addView(in);
                // first page of comments -> top comment preview (+ count if /next had none)
                final int g = gen; final String ct = d.commentsCont;
                Nv140PlKit.bg(new Nv140PlKit.Job<Res<Nv140Yt.Page<Comment>>>() { public Res<Nv140Yt.Page<Comment>> run() { return Nv140YtApi.comments(a, ct); } },
                    new Nv140PlKit.Done<Res<Nv140Yt.Page<Comment>>>() { public void on(Res<Nv140Yt.Page<Comment>> r) {
                        if (g != gen || r == null || !r.ok || r.v == null) return;
                        if (d.commentsCount == null && r.v.countText != null) { d.commentsCount = r.v.countText; cnt.setText("  " + r.v.countText); }
                        Comment c0 = r.v.items.isEmpty() ? null : r.v.items.get(0);
                        if (c0 == null || c0.text == null) return;
                        int pd = pad();
                        top.setPadding(0, pd / 2 + 2, 0, 0);
                        ImageView av = Nv140PlKit.circle(a, p.ph);
                        int s2 = Nv140PlKit.dp(a, 24);
                        top.addView(av, new LinearLayout.LayoutParams(s2, s2));
                        Nv140PlKit.img(av, c0.authorThumb, s2);
                        TextView tx = Nv140PlKit.lines(Nv140PlKit.tv(a, c0.text, 13, p.text, false), 2);
                        tx.setPadding(Nv140PlKit.dp(a, 10), 0, 0, 0);
                        top.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
                        top.setVisibility(View.VISIBLE);
                    }});
            }
            card.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                if (d.commentsCont == null) { Nv140PlKit.toast(Nv140PlKit.t("pl140_no_comments")); return; }
                Nv140PlComments.show(a, videoId, d.commentsCont, d.commentsCount);
            }});
            FrameLayout wrapF = new FrameLayout(a);
            wrapF.setPadding(pad, Nv140PlKit.dp(a, 2), pad, pad);
            wrapF.addView(card, new FrameLayout.LayoutParams(-1, -2));
            return wrapF;
        }

        // ---------------------------------------------------------------- Shorts shelf (horizontal)
        View shortsShelf(List<Video> items) {
            int pad = pad();
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(0, pad / 2, 0, pad / 2);
            LinearLayout h = new LinearLayout(a);
            h.setGravity(Gravity.CENTER_VERTICAL);
            h.setPadding(pad, 0, pad, pad);
            h.addView(Nv140PlKit.icon(a, "shorts_logo", Nv140PlKit.RED), new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 28), Nv140PlKit.dp(a, 28)));
            TextView t = Nv140PlKit.tv(a, "Shorts", 18, p.text, true);
            t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            t.setPadding(Nv140PlKit.dp(a, 10), 0, 0, 0);
            h.addView(t);
            col.addView(h);
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout row = new LinearLayout(a);
            row.setPadding(pad, 0, pad - Nv140PlKit.dp(a, 8), 0);
            hs.addView(row);
            int w = Nv140PlKit.dp(a, 150), hh = w * 16 / 9;
            for (final Video v : items) {
                if (v == null || v.id == null) continue;
                FrameLayout c = new FrameLayout(a);
                c.setBackground(Nv140PlKit.round(p.ph, Nv140PlKit.dp(a, 10)));
                c.setOutlineProvider(new android.view.ViewOutlineProvider() { @Override public void getOutline(View vv, android.graphics.Outline o) { o.setRoundRect(0, 0, vv.getWidth(), vv.getHeight(), Nv140PlKit.dp(a, 10)); } });
                c.setClipToOutline(true);
                ImageView iv = new ImageView(a);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                c.addView(iv, new FrameLayout.LayoutParams(-1, -1));
                Nv140PlKit.img(iv, v.thumb != null ? v.thumb : Nv140PlKit.thumb(v.id), w);
                View sh = new View(a);
                sh.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, new int[]{0xCC000000, 0x00000000}));
                c.addView(sh, new FrameLayout.LayoutParams(-1, hh / 2, Gravity.BOTTOM));
                LinearLayout tx = new LinearLayout(a);
                tx.setOrientation(LinearLayout.VERTICAL);
                tx.setPadding(Nv140PlKit.dp(a, 8), 0, Nv140PlKit.dp(a, 8), Nv140PlKit.dp(a, 8));
                tx.addView(Nv140PlKit.lines(Nv140PlKit.tv(a, v.title, 13, 0xFFFFFFFF, true), 2));
                if (v.views != null) { TextView vw = Nv140PlKit.lines(Nv140PlKit.tv(a, v.views, 11, 0xDDFFFFFF, false), 1); vw.setPadding(0, Nv140PlKit.dp(a, 3), 0, 0); tx.addView(vw); }
                c.addView(tx, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
                c.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33FFFFFF), null, null));
                c.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { v.shorts = true; openShorts(a, v); } });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, hh);
                lp.rightMargin = Nv140PlKit.dp(a, 8);
                row.addView(c, lp);
            }
            col.addView(hs);
            return col;
        }

        // ---------------------------------------------------------------- related
        void addRelated(LinearLayout list, List<Video> items) {
            if (items == null) return;
            for (Video v : items) if (v != null && v.id != null && !v.id.equals(videoId)) list.addView(relatedRow(v));
        }

        View relatedRow(final Video v) {
            int pad = pad();
            LinearLayout row = new LinearLayout(a);
            row.setPadding(pad, pad / 2, pad, pad / 2);
            FrameLayout th = new FrameLayout(a);
            int w = Nv140PlKit.dp(a, 168), h = w * 9 / 16;
            ImageView iv = new ImageView(a);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackgroundColor(p.ph);
            th.addView(iv, new FrameLayout.LayoutParams(-1, -1));
            Nv140PlKit.img(iv, v.thumb != null ? v.thumb : Nv140PlKit.thumb(v.id), w);
            String badge = v.live ? Nv140PlKit.t("pl140_live") : v.duration;
            if (badge != null) {
                TextView b = Nv140PlKit.tv(a, badge, 11, 0xFFFFFFFF, true);
                b.setBackground(Nv140PlKit.round(v.live ? Nv140PlKit.RED_BTN : 0xCC000000, Nv140PlKit.dp(a, 2)));
                b.setPadding(Nv140PlKit.dp(a, 4), 1, Nv140PlKit.dp(a, 4), 1);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
                lp.setMargins(0, 0, Nv140PlKit.dp(a, 4), Nv140PlKit.dp(a, 4));
                th.addView(b, lp);
            }
            row.addView(th, new LinearLayout.LayoutParams(w, h));
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(pad, 0, 0, 0);
            tx.addView(Nv140PlKit.lines(Nv140PlKit.tv(a, v.title, 14, p.text, false), 2));
            TextView c = Nv140PlKit.lines(Nv140PlKit.tv(a, v.channel, 12, p.text2, false), 1); c.setPadding(0, Nv140PlKit.dp(a, 4), 0, 0); tx.addView(c);
            TextView m = Nv140PlKit.lines(Nv140PlKit.tv(a, join(v.views, v.published), 12, p.text2, false), 1); m.setPadding(0, Nv140PlKit.dp(a, 2), 0, 0); tx.addView(m);
            row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
            Nv140PlKit.press(row, p.press, 0, 0);
            row.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                if (Nv160Pip.blocked(v.id)) return;   // r9-pip: expand tap-through guard
                if (v.shorts) { openShorts(a, v); return; }
                load(v.id, v, true);
            }});
            return row;
        }
    }

    // ==================================================================== shared helpers (also used by Shorts)
    static void paintSub(Activity a, Nv140PlKit.Pal p, TextView sub, boolean on) {
        sub.setText(Nv140PlKit.t(on ? "pl140_subbed" : "pl140_sub"));
        sub.setTextColor(on ? p.greyBtnText : 0xFFFFFFFF);
        sub.setBackground(Nv140PlKit.round(on ? p.greyBtn : Nv140PlKit.RED_BTN, Nv140PlKit.dp(a, 2)));
        sub.setPadding(Nv140PlKit.dp(a, 12), Nv140PlKit.dp(a, 8), Nv140PlKit.dp(a, 12), Nv140PlKit.dp(a, 8));
    }

    /** SUBSCRIBE / SUBSCRIBED toggle: unsubscribe asks first (old YouTube), optimistic, reverts on error. */
    static void subscribeClick(final Activity a, final Nv140PlKit.Pal p, final Channel ch, final TextView sub) {
        if (ch == null || ch.id == null) { Nv140PlKit.toast(Nv140PlKit.t("pl140_err")); return; }
        if (ch.subscribed) {
            new AlertDialog.Builder(a).setMessage("Berhenti subscribe dari " + (ch.name == null ? Nv105T.t("tx152_yt_this_ch") : ch.name) + "?")
                .setNegativeButton(Nv140PlKit.t("pl140_cancel"), null)
                .setPositiveButton("Berhenti subscribe", new DialogInterface.OnClickListener() { public void onClick(DialogInterface di, int w) { doSubscribe(a, p, ch, false, sub); } })
                .show();
        } else doSubscribe(a, p, ch, true, sub);
    }

    static void doSubscribe(final Activity a, final Nv140PlKit.Pal p, final Channel ch, final boolean on, final TextView sub) {
        ch.subscribed = on; paintSub(a, p, sub, on);
        Nv140PlKit.bg(new Nv140PlKit.Job<Res<Boolean>>() { public Res<Boolean> run() { return Nv140YtApi.subscribe(a, ch.id, on); } },
            new Nv140PlKit.Done<Res<Boolean>>() { public void on(Res<Boolean> r) {
                if (r != null && r.ok) return;
                ch.subscribed = !on; paintSub(a, p, sub, !on);
                Nv140PlKit.toast(Nv140PlKit.errText(r));
            }});
    }

    /** Holder so a Page<Video> result passes through the generic bg() helper. */
    static final class VPage { Nv140Yt.Page<Video> page; }
    static Res<VPage> wrap(Res<Nv140Yt.Page<Video>> r) {
        if (r == null) return Res.err("net", Nv140PlKit.t("pl140_err"));
        if (!r.ok || r.v == null) return Res.err(r.code, r.err);
        VPage p = new VPage(); p.page = r.v; return Res.ok(p);
    }

    static String join(String a, String b) {
        if (a == null || a.length() == 0) return b == null ? "" : b;
        if (b == null || b.length() == 0) return a;
        return a + " · " + b;
    }

    /** System share sheet with the youtu.be link (Shorts: youtube.com/shorts/ID); clipboard fallback. */
    static void share(Activity a, String id, String title, boolean shorts) {
        String url = shorts ? "https://youtube.com/shorts/" + id : "https://youtu.be/" + id;
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, url);
            if (title != null) i.putExtra(Intent.EXTRA_SUBJECT, title);
            a.startActivity(Intent.createChooser(i, Nv140PlKit.t("pl140_share")));
        } catch (Throwable t) {
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) a.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("YouTube", url));
                Nv140PlKit.toast(Nv140PlKit.t("pl140_copied"));
            } catch (Throwable ignored) {}
        }
    }
}
