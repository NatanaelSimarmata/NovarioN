package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;


public final class Nv140YtMode {
    private Nv140YtMode() {}

    static final String TAG = "Nv140YtMode";
    public static final int TAB_HOME = 0, TAB_SHORTS = 1, TAB_PLUS = 2, TAB_SUBS = 3, TAB_ACCOUNT = 4;

    static volatile WeakReference<Mode> CUR = new WeakReference<Mode>(null);

    static { try { Class.forName("com.novarion.app.nv.Nv140UiKit"); } catch (Throwable ignored) {} }

    public static void open(Activity a) {
        try {
            if (a == null || a.isFinishing()) return;
            if (Nv137Guest.block(a, "YouTube")) return;
            if (Nv152Yt.reopenSuspended()) return;
            if (isOpen()) return;
            Mode m = new Mode(a);
            CUR = new WeakReference<Mode>(m);
            m.show();
            Nv152Yt.modeShown();
            try { Nv140YtWatch.adoptMini(); } catch (Throwable ignored) {}
        } catch (Throwable t) { Log.w(TAG, "open", t); Nv140UiKit.toast(Nv140UiKit.t("yt140_mode_err")); }
    }

    public static void close(Activity a) {
        if (Nv152Yt.ytSettingsOpen()) { Nv152Yt.end(CUR.get(), true); CUR = new WeakReference<Mode>(null); return; }
        try { Mode m = CUR.get(); if (m != null) m.dismiss(); } catch (Throwable t) { Log.w(TAG, "close", t); }
        CUR = new WeakReference<Mode>(null);
    }


    public static void openChannel(Activity a, String channelId) {
        try {
            if (a == null || channelId == null || channelId.length() == 0) return;
            Mode m = CUR.get();
            if (m != null && m.isShowing() && m.root.hasWindowFocus()) {
                m.push(Nv140UiPages.channel(m, channelId));
                return;
            }
            PageDialog d = new PageDialog(a);
            d.setPage(Nv140UiPages.channel(d, channelId));
            d.show();
        } catch (Throwable t) { Log.w(TAG, "openChannel", t); }
    }

    public static boolean isOpen() {
        Mode m = CUR.get();
        return m != null && m.isShowing();
    }


    public static boolean isActive() { return isOpen() || Nv152Yt.ytSettingsOpen(); }


    public static FrameLayout layerHost() {
        Mode m = CUR.get();
        return m != null && m.isShowing() ? m.root : null;
    }


    static void style(Dialog d, Nv140UiKit.Pal p) {
        Window w = d.getWindow();
        if (w == null) return;
        w.setBackgroundDrawable(Nv177YtTheme.background(d.getContext(), p.bg, p.dark));
        w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        try {
            w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            w.setStatusBarColor(p.bar);
            w.setNavigationBarColor(p.bar);
            int f = 0;
            if (!p.dark) f = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            w.getDecorView().setSystemUiVisibility(f);
        } catch (Throwable ignored) {}
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }

    static int theme(Nv140UiKit.Pal p) {
        return p.dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar;
    }


    static final class Mode extends Dialog implements Nv140UiPages.Host {
        final Activity a;
        final Nv140UiKit.Pal p;
        final FrameLayout root, stack;
        final LinearLayout nav;
        final List<View> pages = new ArrayList<View>();
        final View[] tabs = new View[5];
        final Nv140UiList[] lists = new Nv140UiList[5];
        final ImageView[] avatars = new ImageView[5];
        final NavItem[] items = new NavItem[5];
        View shortsView, gate;
        ImageView back;
        int tab = -1;
        boolean signInAsked;
        boolean pipHold;

        Mode(Activity a) {
            super(a, theme(Nv140UiKit.Pal.of(a)));
            this.a = a;
            this.p = Nv140UiKit.Pal.of(a);
            try { requestWindowFeature(Window.FEATURE_NO_TITLE); } catch (Throwable ignored) {}
            root = new FrameLayout(a);
            Nv177YtTheme.apply(root, p.bg, p.dark);
            root.setFitsSystemWindows(true);
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            stack = new FrameLayout(a);
            col.addView(stack, new LinearLayout.LayoutParams(-1, 0, 1f));
            View line = new View(a); line.setBackgroundColor(p.line);
            col.addView(line, new LinearLayout.LayoutParams(-1, 1));
            nav = new LinearLayout(a);
            nav.setBackgroundColor(p.bar);
            String[][] spec = {
                    {"home_o", "home_f", "yt140_home"}, {"shorts_o", "shorts_f", "yt140_shorts"}, {"plus", "plus", null},
                    {"subs_o", "subs_f", "yt140_subs"}, {"acct_o", "acct_f", "yt140_account"}};
            for (int i = 0; i < 5; i++) {
                final int idx = i;
                NavItem it = new NavItem(a, p, spec[i][0], spec[i][1], spec[i][2] == null ? null : Nv140UiKit.t(spec[i][2]), i == TAB_PLUS);
                it.setContentDescription(spec[i][2] == null ? Nv140UiKit.t("yt140_upload") : Nv140UiKit.t(spec[i][2]));
                it.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { navTap(idx); } });
                nav.addView(it, new LinearLayout.LayoutParams(0, -1, 1f));
                items[i] = it;
            }
            col.addView(nav, new LinearLayout.LayoutParams(-1, Nv140UiKit.dp(a, 52)));
            root.addView(col, new FrameLayout.LayoutParams(-1, -1));
            back = returnTile();
            setContentView(root);
            style(this, p);
            setOnDismissListener(new OnDismissListener() { public void onDismiss(android.content.DialogInterface d) {
                if (pipHold) return;
                if (CUR.get() == Mode.this) CUR = new WeakReference<Mode>(null);
                Nv152Yt.modeLeft(a);
                try { if (shortsView != null && shortsView.getParent() instanceof ViewGroup) ((ViewGroup) shortsView.getParent()).removeView(shortsView); } catch (Throwable ignored) {}
            }});
            showTab(TAB_HOME);
            checkSignIn();
        }


        public Activity act() { return a; }
        public Nv140UiKit.Pal pal() { return p; }

        public void push(View page) {
            try {
                if (page.getParent() instanceof ViewGroup) ((ViewGroup) page.getParent()).removeView(page);
                pages.add(page);
                stack.addView(page, new FrameLayout.LayoutParams(-1, -1));
                page.setTranslationX(stack.getWidth() * 0.15f);
                page.setAlpha(0f);
                page.animate().translationX(0).alpha(1f).setDuration(180).start();
                back.bringToFront();
            } catch (Throwable t) { Log.w(TAG, "push", t); }
        }

        public void pop() {
            if (pages.isEmpty()) return;
            final View v = pages.remove(pages.size() - 1);
            try { Nv140UiPages.hideKb(v); } catch (Throwable ignored) {}
            v.animate().translationX(stack.getWidth() * 0.15f).alpha(0f).setDuration(150).withEndAction(new Runnable() {
                public void run() { stack.removeView(v); }
            }).start();
        }

        void clearPages() {
            for (View v : pages) { try { Nv140UiPages.hideKb(v); stack.removeView(v); } catch (Throwable ignored) {} }
            pages.clear();
        }

        public void openSearch() { push(Nv140UiPages.search(this)); }

        void navTap(int i) {
            if (i == TAB_PLUS) { Nv140UiActions.upload(a); return; }
            if (i == tab && pages.isEmpty()) { if (lists[i] != null) lists[i].scrollTop(); return; }
            showTab(i);
        }

        public void showTab(int i) {
            try {
                clearPages();
                if (i == tab) return;

                if (tab == TAB_SHORTS && shortsView != null && shortsView.getParent() instanceof ViewGroup)
                    ((ViewGroup) shortsView.getParent()).removeView(shortsView);
                for (View v : tabs) if (v != null) v.setVisibility(View.GONE);
                tab = i;
                if (tabs[i] == null) tabs[i] = buildTab(i);
                if (tabs[i].getParent() == null) stack.addView(tabs[i], 0, new FrameLayout.LayoutParams(-1, -1));
                tabs[i].setVisibility(View.VISIBLE);
                if (i == TAB_SHORTS) attachShorts();
                if (lists[i] != null && signedIn()) lists[i].start();
                for (int k = 0; k < 5; k++) items[k].set(k == i, i == TAB_SHORTS);
                nav.setBackgroundColor(i == TAB_SHORTS ? 0xFF0F0F0F : p.bar);
                Window w = getWindow();
                if (w != null) try { w.setNavigationBarColor(i == TAB_SHORTS ? 0xFF0F0F0F : p.bar); } catch (Throwable ignored) {}
                if (gate != null) gate.bringToFront();
                back.bringToFront();
            } catch (Throwable t) { Log.w(TAG, "tab " + i, t); }
        }

        View buildTab(int i) {
            if (i == TAB_SHORTS) {
                FrameLayout f = new FrameLayout(a);
                f.setBackgroundColor(0xFF000000);
                return f;
            }
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setBackgroundColor(0);
            ImageView[] av = new ImageView[1];
            col.addView(Nv140UiPages.tabBar(this, av));
            avatars[i] = av[0];
            fillAvatar(av[0]);
            View body;
            if (i == TAB_HOME) body = lists[i] = Nv140UiPages.home(this);
            else if (i == TAB_SUBS) body = lists[i] = Nv140UiPages.subs(this);
            else body = Nv140UiPages.account(this, new Runnable() { public void run() { signedOut(); } });
            col.addView(body, new LinearLayout.LayoutParams(-1, 0, 1f));
            return col;
        }

        void attachShorts() {
            try {
                FrameLayout f = (FrameLayout) tabs[TAB_SHORTS];
                if (shortsView == null) shortsView = Nv140YtWatch.shortsTab(a);
                if (shortsView == null) return;
                if (shortsView.getParent() != f) {
                    if (shortsView.getParent() instanceof ViewGroup) ((ViewGroup) shortsView.getParent()).removeView(shortsView);
                    f.addView(shortsView, new FrameLayout.LayoutParams(-1, -1));
                }
            } catch (Throwable t) { Log.w(TAG, "shorts", t); }
        }

        void fillAvatar(final ImageView av) {
            if (av == null) return;
            Nv140Yt.Account ac = Nv140UiPages.ACCOUNT;
            if (ac != null) { Nv140UiKit.img(av, ac.thumb, Nv140UiKit.dp(a, 28)); return; }
            if (!signedIn()) return;
            final Context c = a.getApplicationContext();
            Nv140UiKit.bg(new Nv140UiKit.Job<Nv140Yt.Res<Nv140Yt.Account>>() { public Nv140Yt.Res<Nv140Yt.Account> run() { return Nv140YtApi.account(c); } },
                    new Nv140UiKit.Done<Nv140Yt.Res<Nv140Yt.Account>>() { public void on(Nv140Yt.Res<Nv140Yt.Account> r) {
                        if (r != null && r.ok && r.v != null) {
                            Nv140UiPages.ACCOUNT = r.v;
                            for (ImageView x : avatars) if (x != null) Nv140UiKit.img(x, r.v.thumb, Nv140UiKit.dp(a, 28));
                        }
                    }});
        }


        boolean signedIn() {
            try { return Nv140YtAuth.signedIn(a.getApplicationContext()); } catch (Throwable t) { return false; }
        }

        void checkSignIn() {
            if (signedIn()) { removeGate(); return; }
            if (gate == null) {
                gate = Nv140UiPages.gate(this, new Runnable() { public void run() { askSignIn(); } });
                stack.addView(gate, new FrameLayout.LayoutParams(-1, -1));
                back.bringToFront();
            }
            if (!signInAsked) { signInAsked = true; root.post(new Runnable() { public void run() { askSignIn(); } }); }
        }

        void askSignIn() {
            try {
                Nv140YtAuth.signIn(a, new Runnable() { public void run() {
                    if (!isShowing()) return;
                    if (signedIn()) { removeGate(); onSignedIn(); }
                }});
            } catch (Throwable t) { Log.w(TAG, "signIn", t); Nv140UiKit.toast(Nv140UiKit.t("yt140_notyet")); }
        }

        void removeGate() {
            if (gate != null) { stack.removeView(gate); gate = null; }
        }

        void onSignedIn() {
            Nv140UiPages.ACCOUNT = null;
            for (ImageView x : avatars) if (x != null) fillAvatar(x);
            for (Nv140UiList l : lists) if (l != null) l.started = false;

            if (tabs[TAB_ACCOUNT] != null) { stack.removeView(tabs[TAB_ACCOUNT]); tabs[TAB_ACCOUNT] = null; }
            int t = tab; tab = -1; showTab(t < 0 ? TAB_HOME : t);
        }

        void signedOut() {
            for (int i = 0; i < 5; i++) if (tabs[i] != null && i != TAB_SHORTS) { stack.removeView(tabs[i]); tabs[i] = null; lists[i] = null; avatars[i] = null; }
            Nv140UiPages.ACCOUNT = null;
            tab = -1;
            showTab(TAB_HOME);
            signInAsked = true;
            checkSignIn();
        }


        ImageView returnTile() {
            final ImageView iv = new ImageView(a);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Drawable ic = null;
            try { ic = a.getPackageManager().getApplicationIcon(a.getPackageName()); } catch (Throwable ignored) {}
            if (ic == null) try { ic = a.getApplicationInfo().loadIcon(a.getPackageManager()); } catch (Throwable ignored) {}
            iv.setImageDrawable(ic);
            final int s = Nv140UiKit.dp(a, Nv140UiTile.SIZE_DP);
            int pad = Nv140UiKit.dp(a, 4);
            iv.setPadding(pad, pad, pad, pad);
            iv.setElevation(Nv140UiKit.dp(a, 4));
            iv.setOutlineProvider(Nv140UiKit.OVAL);
            iv.setContentDescription(Nv140UiKit.t("yt140_back_nv"));
            iv.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { dismiss(); } });
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(s, s, Gravity.TOP | Gravity.START);
            root.addView(iv, lp);
            final int[] xy = new int[2];

            final Nv152YtDrag drag = new Nv152YtDrag(iv, Nv152Yt.K_RET_FX, Nv152Yt.K_RET_FY, new Nv152YtDrag.Bounds() { public int[] get(View v) {
                int w = root.getWidth() - root.getPaddingLeft() - root.getPaddingRight(), h = root.getHeight() - root.getPaddingTop() - root.getPaddingBottom();
                if (w <= 0 || h <= 0) return null;
                int m = Nv140UiKit.dp(a, 6);
                return new int[]{m, w - s - m, m, h - Nv140UiKit.dp(a, 52) - s - m};
            }});
            root.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                    try {
                        if (drag.busy() || drag.apply()) return;
                        root.getLocationOnScreen(xy);
                        int y = Nv140UiTile.tileScreenY(a) - xy[1];
                        int max = Math.max(0, root.getHeight() - Nv140UiKit.dp(a, 52) - s - Nv140UiKit.dp(a, 8));
                        iv.setTranslationX(Nv140UiKit.dp(a, Nv140UiTile.LEFT_DP));
                        iv.setTranslationY(Math.max(Nv140UiKit.dp(a, 56), Math.min(y, max)));
                    } catch (Throwable ignored) {}
                }
            });
            return iv;
        }

        @Override public void onBackPressed() {
            try {
                if (!pages.isEmpty()) { if (Nv144AiBack.consume(pages.get(pages.size() - 1))) return; pop(); return; }
                dismiss();
            } catch (Throwable t) { try { dismiss(); } catch (Throwable ignored) {} }
        }
    }


    static final class NavItem extends LinearLayout {
        final Nv140UiKit.Ic ic; final TextView label; final String out, fill; final Nv140UiKit.Pal p; final boolean plus;
        NavItem(Context c, Nv140UiKit.Pal p, String out, String fill, String text, boolean plus) {
            super(c);
            this.p = p; this.out = out; this.fill = fill; this.plus = plus;
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            Nv140UiKit.press(this, p, 0, Nv140UiKit.dp(c, 26));
            ic = Nv140UiKit.icon(c, out, p.text);
            int s = Nv140UiKit.dp(c, plus ? 36 : 24);
            addView(ic, new LayoutParams(s, s));
            label = Nv140UiKit.tv(c, text == null ? "" : text, 10f, p.text2, false);
            label.setVisibility(text == null ? GONE : VISIBLE);
            LayoutParams ll = new LayoutParams(-2, -2); ll.topMargin = Nv140UiKit.dp(c, 3);
            addView(label, ll);
        }
        void set(boolean on, boolean darkBar) {
            int fg = darkBar ? 0xFFFFFFFF : p.text;
            int fg2 = darkBar ? 0xFFAAAAAA : p.text2;
            if (plus) { ic.set(out, fg); return; }
            ic.set(on ? fill : out, on ? fg : fg2);
            label.setTextColor(on ? fg : fg2);
        }
    }


    static final class PageDialog extends Dialog implements Nv140UiPages.Host {
        final Activity a; final Nv140UiKit.Pal p; final FrameLayout root;
        final List<View> pages = new ArrayList<View>();
        PageDialog(Activity a) {
            super(a, theme(Nv140UiKit.Pal.of(a)));
            this.a = a; this.p = Nv140UiKit.Pal.of(a);
            try { requestWindowFeature(Window.FEATURE_NO_TITLE); } catch (Throwable ignored) {}
            root = new FrameLayout(a);
            Nv177YtTheme.apply(root, p.bg, p.dark);
            root.setFitsSystemWindows(true);
            setContentView(root);
            style(this, p);
        }
        void setPage(View page) { push(page); }
        public Activity act() { return a; }
        public Nv140UiKit.Pal pal() { return p; }
        public void push(View page) {
            if (page.getParent() instanceof ViewGroup) ((ViewGroup) page.getParent()).removeView(page);
            pages.add(page);
            root.addView(page, new FrameLayout.LayoutParams(-1, -1));
        }
        public void pop() {
            if (pages.size() <= 1) { dismiss(); return; }
            View v = pages.remove(pages.size() - 1);
            try { Nv140UiPages.hideKb(v); } catch (Throwable ignored) {}
            root.removeView(v);
        }
        public void openSearch() { push(Nv140UiPages.search(this)); }
        public void showTab(int i) {

            dismiss();
            Mode m = CUR.get();
            if (m != null && m.isShowing()) m.showTab(i);
        }
        @Override public void onBackPressed() { if (!pages.isEmpty() && Nv144AiBack.consume(pages.get(pages.size() - 1))) return; pop(); }
    }


    public static void openJoin(android.app.Activity a, String channelId, String joinUrl) {
        if (a == null) return;
        String u = null;
        if (channelId != null && channelId.startsWith("UC")) u = "https://www.youtube.com/channel/" + channelId + "/join";
        else if (joinUrl != null && joinUrl.startsWith("https://")) u = joinUrl;
        else if (channelId != null && channelId.length() > 0) u = "https://www.youtube.com/" + (channelId.startsWith("@") ? channelId : "channel/" + channelId) + "/join";
        if (u == null) return;
        android.net.Uri uri = android.net.Uri.parse(u);
        try {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_VIEW, uri);
            i.setPackage("com.google.android.youtube");
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
            return;
        } catch (Throwable e) { Log.i("NvYt140", "openJoin: no YouTube app, using browser"); }
        try {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_VIEW, uri);
            i.addCategory(android.content.Intent.CATEGORY_BROWSABLE);
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Throwable e) {
            try { Nv140UiKit.toast(Nv140UiKit.t("ch141_join_fail")); } catch (Throwable ignored) {}
        }
    }

}
