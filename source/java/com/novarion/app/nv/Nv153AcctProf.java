package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * NovarioN 1.23 r2 (worker acct), task 14: Instagram-style profile page of another user (replaces the small dialog).
 * Full-screen themed Dialog (no new Activity / manifest change); profiles opened from inside stack, Back closes the top one.
 *  Header: photo (Ultimate Supporter frame / White Holes animated photo via Nv139Peer.Face), name, ID, bio (never translated).
 *  Visible when public, own profile or MUTUAL follow: Bergabung, Pengikut / Mengikuti counts (tappable lists -> further profiles),
 *  Runtutan flame + days, online / playing, 'Artis yang diikuti' (all, paged by 50, tap -> artist page).
 *  Private + not mutual: photo, name, ID, bio + "Akun ini privat". Guests (no NovarioN ID): photo + name + "no public profile".
 *  Buttons: Ikuti / Ikuti balik / Mengikuti (tap = unfollow), Kirim pesan + Undang Dengar Bersama (mutual only), ⋯ menu.
 */
public final class Nv153AcctProf {
    static final String TAG = "Nv153Prof";

    static {
        try {
            Nv105T.p("acct153_arts", "Followed artists", "Artis yang diikuti", "Artistes suivis", "Követett előadók", "フォロー中のアーティスト", "追蹤緊嘅歌手");
            Nv105T.p("acct153_arts_none", "No followed artists yet", "Belum ada artis yang diikuti", "Aucun artiste suivi", "Még nincs követett előadó", "フォロー中のアーティストはいません", "仲未追蹤任何歌手");
            Nv105T.p("acct153_more", "Show more", "Tampilkan lebih banyak", "Afficher plus", "Továbbiak", "もっと見る", "顯示更多");
            Nv105T.p("acct153_invite", "Invite to Listen Together", "Undang Dengar Bersama", "Inviter à écouter ensemble", "Meghívás közös hallgatásra", "一緒に聴くに招待", "邀請一齊聽");
            Nv105T.p("acct153_guest", "Guest — no public profile", "Tamu — tidak punya profil publik", "Invité — pas de profil public", "Vendég — nincs nyilvános profil", "ゲスト — 公開プロフィールはありません", "訪客 — 冇公開個人檔案");
            Nv105T.p("acct153_lists_na", "This list isn't available yet", "Daftar ini belum tersedia", "Cette liste n'est pas encore disponible", "Ez a lista még nem érhető el", "このリストはまだ利用できません", "呢個清單暫時未有");
            Nv105T.p("acct153_unfollow_q", "Unfollow %s?", "Berhenti mengikuti %s?", "Ne plus suivre %s ?", "Követés megszüntetése: %s?", "%s のフォローをやめますか？", "唔再追蹤 %s？");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }

    final Activity a;
    final String id;
    final Dialog d;
    final int page, card, fg, fg2, acc, line;
    LinearLayout col, body;
    TextView titleV;
    String nameHint;
    // loaded state
    Nv113Social.Prof prof;
    Nv113Social.Graph graph;          // viewer's graph
    List<Nv113Social.Edge> followers, following;   // target's (null = not readable)
    List<Nv153Acct.Art> arts;         // null = not readable
    boolean loaded, requested, closed;
    int artShown;

    static final List<Nv153AcctProf> STACK = new ArrayList<Nv153AcctProf>();

    /** Main thread. c: any context inside an Activity. */
    public static void open(Context c, String id, String nameHint) {
        try {
            Activity a = Nv112.act(c);
            if (a == null) a = NvCtx.activity();
            if (a == null || id == null || id.length() == 0) return;
            new Nv153AcctProf(a, id, nameHint).show();
        } catch (Throwable t) { Log.w(TAG, "open", t); }
    }

    int dp(float v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }

    Nv153AcctProf(Activity a, String id, String nameHint) {
        this.a = a; this.id = id; this.nameHint = nameHint;
        page = Nv110Lib.pageC(a); card = Nv110Lib.cardC(a); fg = Nv111.on(page); fg2 = Nv111.onV(page);
        acc = Nv110Lib.acc() | 0xFF000000; line = Nv110Lib.lineC(a);
        d = new Dialog(a, android.R.style.Theme_Material_NoActionBar);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setContentView(build());
        try {
            Window w = d.getWindow();
            w.setLayout(-1, -1);
            w.setStatusBarColor(page); w.setNavigationBarColor(page);
            if (Nv111.lum(page) > 0.5f) w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        } catch (Throwable ignored) {}
        d.setOnDismissListener(new DialogInterface.OnDismissListener() { public void onDismiss(DialogInterface x) { closed = true; STACK.remove(Nv153AcctProf.this); } });
    }

    void show() { STACK.add(this); d.show(); load(); }

    static void closeAll() {
        for (Nv153AcctProf p : new ArrayList<Nv153AcctProf>(STACK)) { try { p.d.dismiss(); } catch (Throwable ignored) {} }
        STACK.clear();
    }

    static String me() { return Nv153Acct.meLocal(); }
    boolean self() { String m = me(); return m != null && m.equals(id); }

    // ------------------------------------------------------------------ layout
    TextView tv(String s, float sp, int color, boolean bold) {
        TextView v = new TextView(a);
        v.setText(s); v.setTextSize(sp); v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    GradientDrawable box(int fill, float r, int stroke) { return Nv110Lib.box(a, fill, r, stroke); }

    View build() {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(page);
        root.setFitsSystemWindows(true);
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6), dp(8), dp(6), dp(8));
        TextView back = tv("\u2039", 32f, fg, false);
        back.setPadding(dp(10), 0, dp(10), dp(4));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        bar.addView(back);
        titleV = tv(nameHint == null ? "" : Nv153AcctPure.cut(nameHint, Nv153AcctPure.NAME_MAX), 18f, fg, true);
        titleV.setSingleLine(true); titleV.setEllipsize(TextUtils.TruncateAt.END);
        bar.addView(titleV, new LinearLayout.LayoutParams(0, -2, 1f));
        if (!self()) {
            TextView more = tv("\u22EF", 24f, fg, true);
            more.setPadding(dp(14), 0, dp(14), dp(2));
            more.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { menu(); } });
            bar.addView(more);
        }
        root.addView(bar);
        ScrollView sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(4), dp(18), dp(28));
        sv.addView(col);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        // header now (photo + name hint), details after loading
        body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        col.addView(body);
        render();
        return root;
    }

    // ------------------------------------------------------------------ loading
    void load() {
        Nv114.SOC.execute(new Runnable() { public void run() {
            Nv113Social.Prof p = null;
            Nv113Social.Graph g = Nv113Social.LAST;
            List<Nv113Social.Edge> fo = null, fi = null;
            List<Nv153Acct.Art> ar = null;
            try { p = Nv113Social.prof(id); } catch (Throwable t) { Log.w(TAG, "prof " + t); }
            try { if (g == null || !self()) g = Nv113Social.graph(); } catch (Throwable t) { Log.w(TAG, "graph " + t); }
            if (p != null) {
                boolean mutual = g != null && g.isMutual(id);
                boolean see = self() || mutual || !p.priv;
                if (see && p.nid != null && p.nid.length() > 0) {
                    if (self() && g != null) { fo = g.followers; fi = g.following; }
                    else {
                        try { fo = Nv113Social.list(id, "followers"); } catch (Throwable t) { fo = null; }
                        try { fi = Nv113Social.list(id, "following"); } catch (Throwable t) { fi = null; }
                    }
                    ar = Nv153Acct.listArts(id);
                }
            }
            final Nv113Social.Prof fp = p; final Nv113Social.Graph fg0 = g;
            final List<Nv113Social.Edge> ffo = fo, ffi = fi; final List<Nv153Acct.Art> far = ar;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (closed) return;
                if (fp == null) { Toast.makeText(a, t("ak112_notfound"), Toast.LENGTH_SHORT).show(); d.dismiss(); return; }
                prof = fp; graph = fg0; followers = ffo; following = ffi; arts = far; loaded = true;
                render();
            }});
        }});
    }

    // ------------------------------------------------------------------ render
    void render() {
        body.removeAllViews();
        final Nv113Social.Prof p = prof;
        final String name = p != null && p.name != null && p.name.length() > 0 ? p.name : (nameHint != null ? nameHint : "?");
        titleV.setText(Nv153AcctPure.cut(name, Nv153AcctPure.NAME_MAX));
        boolean gold = p != null && "gold".equals(p.frame);
        // photo
        Nv139Peer.Face f = new Nv139Peer.Face(a);
        f.id = id; f.label = name; f.circleDp = 110f;
        if (self()) f.self = true;
        LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(gold ? dp(200) : dp(116), gold ? dp(146) : dp(116));
        fl.gravity = Gravity.CENTER_HORIZONTAL; fl.topMargin = dp(6);
        body.addView(f, fl);
        // name (exactly as typed) + ID
        TextView n = tv(name, 22f, fg, true);
        n.setGravity(Gravity.CENTER); n.setPadding(0, dp(10), 0, 0);
        body.addView(n);
        if (!loaded) {
            TextView l = tv(t("ak114_loading"), 14f, fg2, false);
            l.setGravity(Gravity.CENTER); l.setPadding(0, dp(18), 0, 0);
            body.addView(l);
            return;
        }
        boolean guest = p.nid == null || p.nid.length() == 0;
        if (!guest) {
            TextView idv = tv(Nv105T.f("id122_id", p.nid), 14f, fg2, false);
            idv.setGravity(Gravity.CENTER);
            body.addView(idv);
        }
        if (p.bio != null && p.bio.trim().length() > 0 && !guest) {
            TextView b = tv(p.bio, 15f, fg, false);   // never translated
            b.setGravity(Gravity.CENTER); b.setPadding(dp(8), dp(10), dp(8), 0); b.setMaxLines(4);
            body.addView(b);
        }
        if (guest) {
            TextView g = tv(t("acct153_guest"), 14f, fg2, false);
            g.setGravity(Gravity.CENTER); g.setPadding(0, dp(16), 0, 0);
            body.addView(g);
            return;
        }
        final Nv113Social.Graph g = graph;
        boolean mutual = g != null && g.isMutual(id);
        boolean see = self() || mutual || !p.priv;
        if (see) {
            // stats: Pengikut | Mengikuti | Runtutan
            LinearLayout st = new LinearLayout(a);
            st.setPadding(0, dp(16), 0, 0);
            st.addView(stat(followers == null ? "\u2013" : String.valueOf(followers.size()), t("ak113_followers"), new Runnable() { public void run() { list(t("ak113_followers"), followers); } }),
                    new LinearLayout.LayoutParams(0, -2, 1f));
            st.addView(stat(following == null ? "\u2013" : String.valueOf(following.size()), t("ak113_following"), new Runnable() { public void run() { list(t("ak113_following"), following); } }),
                    new LinearLayout.LayoutParams(0, -2, 1f));
            LinearLayout sk = new LinearLayout(a);
            sk.setOrientation(LinearLayout.VERTICAL); sk.setGravity(Gravity.CENTER_HORIZONTAL);
            int days = self() ? Nv112.streakDays() : p.streak;
            boolean inf269 = self() ? Nv112.streakInf() : Nv112.streakInfProfile(id, p.nid);   // 269 Nova \u221E permanen
            LinearLayout fr = new LinearLayout(a); fr.setGravity(Gravity.CENTER);
            if (days > 0 || inf269) fr.addView(new Nv112Akun.FlameV(a, Nv112.tier(inf269 ? Math.max(days, 300) : days)), new LinearLayout.LayoutParams(dp(22), dp(26)));
            fr.addView(tv(inf269 ? "\u221E" : String.valueOf(days), 18f, fg, true));
            sk.addView(fr);
            TextView sl = tv(t("ak112_streak"), 12.5f, fg2, false); sl.setGravity(Gravity.CENTER);
            sk.addView(sl);
            st.addView(sk, new LinearLayout.LayoutParams(0, -2, 1f));
            body.addView(st);
            long jn = self() ? Nv149Acct.shownJoined(Nv112.joined(a)) : p.joined;
            StringBuilder sb = new StringBuilder();
            if (jn > 0) sb.append(t("ak112_joined")).append(": ").append(DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(jn)));
            if (!self() && p.online()) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(p.playing != null && p.playing.length() > 0 ? Nv105T.f("ch113_playing", p.playing) : t("ch113_online"));
            }
            if (sb.length() > 0) { TextView jv = tv(sb.toString(), 13.5f, fg2, false); jv.setGravity(Gravity.CENTER); jv.setPadding(0, dp(10), 0, 0); body.addView(jv); }
        }
        // buttons
        if (!self()) {
            LinearLayout bt = new LinearLayout(a);
            bt.setPadding(0, dp(16), 0, 0);
            boolean iFollow = g != null && g.fi.contains(id), followsMe = g != null && g.fo.contains(id);
            String fl0 = iFollow ? t("ak113_following") : requested ? t("ak113_requested") : followsMe ? t("ak113_back") : t("ak113_follow");
            final boolean fIFollow = iFollow;
            bt.addView(button(fl0, !iFollow && !requested, new Runnable() { public void run() { if (fIFollow) askUnfollow(); else if (!requested) follow(); } }), new LinearLayout.LayoutParams(0, dp(42), 1f));
            if (mutual) {
                LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(0, dp(42), 1f); ml.leftMargin = dp(8);
                bt.addView(button(t("ak113_msg"), false, new Runnable() { public void run() { Nv113ChatAct.open(a, id, prof.name); } }), ml);
            }
            body.addView(bt);
            if (mutual) {
                LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(-1, dp(42)); il.topMargin = dp(8);
                body.addView(button(t("acct153_invite"), false, new Runnable() { public void run() { invite(); } }), il);
            }
        }
        if (!see) {
            TextView pv = tv("\uD83D\uDD12  " + t("ak113_private"), 15f, fg2, true);
            pv.setGravity(Gravity.CENTER); pv.setPadding(0, dp(28), 0, 0);
            body.addView(pv);
            return;
        }
        // followed artists
        if (arts != null) {
            TextView h = tv(t("acct153_arts") + (arts.isEmpty() ? "" : "  \u00B7  " + arts.size()), 17f, fg, true);
            h.setPadding(0, dp(24), 0, dp(8));
            body.addView(h);
            if (arts.isEmpty()) { body.addView(tv(t("acct153_arts_none"), 14f, fg2, false)); }
            else {
                final LinearLayout box = new LinearLayout(a);
                box.setOrientation(LinearLayout.VERTICAL);
                body.addView(box);
                artShown = 0;
                moreArts(box);
            }
        }
    }

    void moreArts(final LinearLayout box) {
        int c = box.getChildCount();
        if (c > 0 && "more".equals(box.getChildAt(c - 1).getTag())) box.removeViewAt(c - 1);
        int end = Math.min(arts.size(), artShown + 50);
        for (int i = artShown; i < end; i++) box.addView(artRow(arts.get(i)));
        artShown = end;
        if (artShown < arts.size()) {
            TextView m = tv(t("acct153_more"), 14.5f, acc, true);
            m.setTag("more"); m.setGravity(Gravity.CENTER); m.setPadding(0, dp(12), 0, dp(12));
            m.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { moreArts(box); } });
            box.addView(m);
        }
    }

    View artRow(final Nv153Acct.Art x) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(4), dp(6), dp(4), dp(6));
        ImageView iv = new ImageView(a);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable ov = new Nv225Gd(); ov.setShape(GradientDrawable.OVAL); ov.setColor(card);
        iv.setBackground(ov);
        try { iv.setClipToOutline(true); iv.setOutlineProvider(new android.view.ViewOutlineProvider() {
            public void getOutline(View v, android.graphics.Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); } }); } catch (Throwable ignored) {}
        if (x.thumb != null && x.thumb.length() > 0) { try { NvUtil.image(iv, x.thumb, dp(48)); } catch (Throwable ignored) {} }
        r.addView(iv, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView n = tv(x.name == null || x.name.length() == 0 ? "?" : x.name, 15.5f, fg, false);
        n.setSingleLine(true); n.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, -2, 1f); nl.leftMargin = dp(12);
        r.addView(n, nl);
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openArtist(x.id); } });
        return r;
    }

    /** Artist page lives in the main NavHost: close all profiles (and a separate Akun/Chat activity) first. */
    void openArtist(final String artistId) {
        closeAll();
        try { if (!(a instanceof com.metrolist.music.MainActivity)) a.finish(); } catch (Throwable ignored) {}
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() { Nv110Lib.go("artist/" + artistId); } }, 250);
    }

    LinearLayout stat(String num, String label, final Runnable r) {
        LinearLayout s = new LinearLayout(a);
        s.setOrientation(LinearLayout.VERTICAL); s.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView nv = tv(num, 18f, fg, true); nv.setGravity(Gravity.CENTER); nv.setMinHeight(dp(26));
        s.addView(nv);
        TextView lv = tv(label, 12.5f, fg2, false); lv.setGravity(Gravity.CENTER);
        s.addView(lv);
        s.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); } });
        return s;
    }

    TextView button(String s, boolean filled, final Runnable r) {
        TextView b = tv(s, 14.5f, filled ? Nv111.on(acc) : fg, true);
        b.setGravity(Gravity.CENTER); b.setSingleLine(true); b.setEllipsize(TextUtils.TruncateAt.END);
        b.setPadding(dp(8), 0, dp(8), 0);
        b.setBackground(box(filled ? acc : card, 12, filled ? 0 : line));
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); } });
        return b;
    }

    // ------------------------------------------------------------------ lists
    void list(String title, List<Nv113Social.Edge> es) {
        if (es == null) { Toast.makeText(a, t("acct153_lists_na"), Toast.LENGTH_SHORT).show(); return; }
        final Dialog ld = new Dialog(a, android.R.style.Theme_Material_NoActionBar);
        ld.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(page); root.setFitsSystemWindows(true);
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL); bar.setPadding(dp(6), dp(8), dp(6), dp(8));
        TextView back = tv("\u2039", 32f, fg, false); back.setPadding(dp(10), 0, dp(10), dp(4));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { ld.dismiss(); } });
        bar.addView(back);
        bar.addView(tv(title + "  \u00B7  " + es.size(), 18f, fg, true));
        root.addView(bar);
        ScrollView sv = new ScrollView(a);
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(14), dp(4), dp(14), dp(20));
        sv.addView(c);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        if (es.isEmpty()) { TextView e = tv(t("ak113_none"), 14f, fg2, false); e.setPadding(dp(6), dp(12), 0, 0); c.addView(e); }
        for (final Nv113Social.Edge e : es) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL); r.setPadding(dp(4), dp(8), dp(4), dp(8));
            Nv139Peer.Face f = Nv139Peer.chatFace(a, e.id, e.name);
            f.circleDp = 44f;
            r.addView(f, new LinearLayout.LayoutParams(dp(60), dp(48)));
            TextView n = tv(Nv153AcctPure.cut(e.name == null ? "?" : e.name, Nv153AcctPure.NAME_MAX), 15.5f, fg, true);
            n.setSingleLine(true); n.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, -2, 1f); nl.leftMargin = dp(10);
            r.addView(n, nl);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { open(a, e.id, e.name); } });
            c.addView(r);
        }
        ld.setContentView(root);
        try {
            Window w = ld.getWindow(); w.setLayout(-1, -1); w.setStatusBarColor(page); w.setNavigationBarColor(page);
            if (Nv111.lum(page) > 0.5f) w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        } catch (Throwable ignored) {}
        ld.show();
    }

    // ------------------------------------------------------------------ actions
    interface Job { boolean run() throws Exception; }

    void act(final Job j) {
        Nv114.SOC.execute(new Runnable() { public void run() {
            boolean ok;
            try { ok = j.run(); } catch (Throwable t) { ok = false; Log.w(TAG, "act " + t); }
            final boolean fok = ok;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (!fok) { try { Toast.makeText(a, t("ak112_fail") + Nv113.code(), Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {} }
                akun();
                if (!closed) load();
            }});
        }});
    }

    void follow() {
        if (Nv137Guest.block(a, Nv137Guest.friends())) return;
        Nv114.SOC.execute(new Runnable() { public void run() {
            int r;
            try { r = Nv113Social.follow(id); } catch (Throwable t) { r = -1; }
            final int fr = r;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                String k = fr == 0 ? "ak113_followed" : fr == 1 ? "ak113_reqsent" : fr == 2 ? "ak112_self" : fr == 3 ? "ak113_cant" : null;
                try { Toast.makeText(a, k != null ? t(k) : t("ak112_fail") + Nv113.code(), Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
                if (fr == 1) requested = true;
                akun();
                if (!closed) load();
            }});
        }});
    }

    /** The Akun page behind the profile shows the new follow state. */
    void akun() { try { if (a instanceof Nv112Akun && !a.isFinishing()) ((Nv112Akun) a).refresh(); } catch (Throwable ignored) {} }

    void askUnfollow() {
        String nm = prof != null && prof.name != null ? prof.name : "";
        new AlertDialog.Builder(a).setMessage(Nv105T.f("acct153_unfollow_q", nm))
                .setNegativeButton(t("acct153_cancel"), null)
                .setPositiveButton(t("ak113_unfollow"), new DialogInterface.OnClickListener() { public void onClick(DialogInterface x, int w) {
                    act(new Job() { public boolean run() throws Exception { return Nv113Social.unfollow(id); } });
                }}).show();
    }

    void invite() {
        final String room = Nv113.roomCode();
        if (room == null) { Toast.makeText(a, t("lt113_noroom"), Toast.LENGTH_SHORT).show(); return; }
        final String nm = prof != null && prof.name != null ? prof.name : "";
        Nv114.SOC.execute(new Runnable() { public void run() {
            boolean ok = false;
            try { ok = Nv113Social.invite(id, room); } catch (Throwable t) { Log.w(TAG, "invite " + t); }
            if (ok && nm.length() > 0) synchronized (Nv113.INVITED) { Nv113.INVITED.put(nm.trim().toLowerCase(java.util.Locale.ROOT), System.currentTimeMillis()); }
            final boolean fok = ok;
            NvUtil.MAIN.post(new Runnable() { public void run() { try { Toast.makeText(a, t(fok ? "lt113_invited" : "ch113_fail"), Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {} } });
        }});
    }

    /** ⋯ : unfollow / remove follower / block (same actions as the Akun page menu; nothing that is already a button). */
    void menu() {
        final Nv113Social.Graph g = graph;
        final String nm = prof != null && prof.name != null ? prof.name : (nameHint == null ? "" : nameHint);
        final List<String> labels = new ArrayList<String>();
        final List<Runnable> acts = new ArrayList<Runnable>();
        if (g != null && g.fo.contains(id)) { labels.add(t("ak113_rmfollower")); acts.add(new Runnable() { public void run() { act(new Job() { public boolean run() throws Exception { return Nv113Social.removeFollower(id); } }); } }); }
        labels.add(t("ak113_block")); acts.add(new Runnable() { public void run() { act(new Job() { public boolean run() throws Exception { return Nv113Social.block(id, nm); } }); } });
        new AlertDialog.Builder(a).setTitle(nm).setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface x, int w) { acts.get(w).run(); }
        }).show();
    }
}
