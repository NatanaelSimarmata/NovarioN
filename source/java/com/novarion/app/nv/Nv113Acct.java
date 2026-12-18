package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

/** NovarioN 1.13 item 9 (+12): Pengaturan > Account > "Akun NovarioN". */
public final class Nv113Acct extends Activity {
    static {
        Nv105T.p("na189_title", "Edit Settings", "Ubah Pengaturan", "Modifier les réglages", "Beállítások módosítása", "設定を変更", "修改設定");   // r33 C8 ref b7
        Nv105T.p("na113_priv", "Private mode", "Mode Privat", "Mode privé", "Privát mód", "プライベートモード", "私人模式");
        Nv105T.p("na113_priv_d", "New followers need your approval. People who don't follow you only see your name and photo.", "Pengikut baru perlu persetujuanmu. Yang tidak mengikutimu hanya melihat nama dan foto.", "Les nouveaux abonnés doivent être approuvés. Les autres ne voient que votre nom et votre photo.", "Az új követőket jóvá kell hagynod. Akik nem követnek, csak a nevedet és a fotódat látják.", "新しいフォロワーには承認が必要です。フォロワー以外には名前と写真だけが表示されます。", "新追蹤者需要你批准。未追蹤你的人只看到名稱和相片。");
        Nv105T.p("na113_status", "Activity status", "Status aktivitas", "Statut d'activité", "Aktivitásállapot", "アクティビティステータス", "活動狀態");
        Nv105T.p("na113_status_d", "Show when you're online and what you're playing", "Tampilkan saat kamu online dan lagu yang sedang diputar", "Afficher quand vous êtes en ligne et ce que vous écoutez", "Mutasd, ha online vagy, és mit hallgatsz", "オンライン状態と再生中の曲を表示", "顯示你在線及正在播放嘅歌");
        Nv105T.p("na113_inv", "Listen Together invites", "Undangan Dengar Bersama", "Invitations Écouter ensemble", "Közös hallgatás meghívók", "一緒に聴こうの招待", "一齊聽邀請");
        Nv105T.p("na113_msg", "Messages", "Pesan", "Messages", "Üzenetek", "メッセージ", "訊息");
        Nv105T.p("na113_mutual", "Everyone you follow each other with", "Semua yang saling mengikuti", "Tous les abonnés mutuels", "Mindenki, akivel kölcsönösen követitek egymást", "相互フォローの全員", "所有互相追蹤嘅人");
        Nv105T.p("na113_nobody", "Nobody", "Tidak ada", "Personne", "Senki", "なし", "冇人");
        Nv105T.p("na113_block", "Blocked", "Blokir", "Bloqués", "Letiltottak", "ブロック", "封鎖");
        Nv105T.p("na113_block_d", "Blocked people can't follow you, invite you, message you or see your profile.", "Orang yang diblokir tidak bisa mengikuti, mengundang, mengirim pesan, atau melihat profilmu.", "Les personnes bloquées ne peuvent ni vous suivre, ni vous inviter, ni vous écrire, ni voir votre profil.", "A letiltottak nem követhetnek, nem hívhatnak meg, nem írhatnak és nem látják a profilodat.", "ブロックした人はフォロー・招待・メッセージ・プロフィール閲覧ができません。", "被封鎖嘅人唔可以追蹤、邀請、傳訊息或者睇你個人檔案。");
        Nv105T.p("na113_unblock", "Unblock", "Buka blokir", "Débloquer", "Tiltás feloldása", "ブロック解除", "解除封鎖");
        Nv105T.p("na113_add_block", "Block by NovarioN ID", "Blokir lewat ID NovarioN", "Bloquer par ID NovarioN", "Letiltás NovarioN ID alapján", "NovarioN ID でブロック", "以 NovarioN ID 封鎖");
        Nv105T.p("na113_none", "Nobody blocked", "Tidak ada yang diblokir", "Personne n'est bloqué", "Senki sincs letiltva", "ブロック中のユーザーはいません", "冇封鎖任何人");
        Nv105T.p("na113_frame", "Profile frame", "Bingkai profil", "Cadre de profil", "Profilkeret", "プロフィールフレーム", "個人相框");
        Nv105T.p("na113_google", "Google account", "Akun Google", "Compte Google", "Google-fiók", "Google アカウント", "Google 帳戶");
    }

    static String t(String k) { return Nv105T.t(k); }

    int page, card, fg, fg2, cfg, cfg2, acc, line;
    LinearLayout col, blockBox;

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { NvCtx.init(this); } catch (Throwable ignored) {}
        page = Nv110Lib.pageC(this); card = Nv110Lib.cardC(this);
        fg = Nv111.on(page); fg2 = Nv111.onV(page); cfg = Nv111.on(card); cfg2 = Nv111.onV(card);
        acc = Nv110Lib.acc() | 0xFF000000; line = Nv110Lib.lineC(this);
        try {
            getWindow().setStatusBarColor(page); getWindow().setNavigationBarColor(page);
            if (Nv111.lum(page) > 0.5f) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        } catch (Throwable ignored) {}
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(page);
        sv.setFitsSystemWindows(true);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(8), dp(16), dp(40));
        sv.addView(col);
        setContentView(sv);
        build();
        loadBlocked();
    }

    @Override protected void onResume() { super.onResume(); if (col != null) build(); }

    void build() {
        col.removeAllViews();
        // r33 task 8 (ref b7): "Ubah Pengaturan", bright glass grouped cards, all existing actions kept
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(0, dp(6), 0, dp(4));
        TextView back = new TextView(this); back.setText("\u2190"); back.setTextSize(24f); back.setTextColor(fg); back.setPadding(dp(2), dp(4), dp(16), dp(4));
        back.setContentDescription(t("ak112_cancel"));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        bar.addView(back);
        TextView ti = new TextView(this); ti.setText(t("na189_title")); ti.setTextSize(24f); ti.setTypeface(Typeface.DEFAULT_BOLD); ti.setTextColor(fg);
        bar.addView(ti);
        col.addView(bar);

        // Mode Privat | Status aktivitas (+ Bingkai profil for supporters)
        LinearLayout c1 = card();
        swRow(c1, "cx_lock", null, t("na113_priv"), t("na113_priv_d"), Nv113Social.priv(), "nv113_private");
        divider(c1);
        swRow(c1, null, "\u223f", t("na113_status"), t("na113_status_d"), Nv113Social.showStatus(), "nv113_status");
        if (Nv113.supporter()) {
            divider(c1);
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.addView(icon(null, "\u25a3"));
            TextView nm = title(t("na113_frame"));
            LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, -2, 1f); nl.leftMargin = dp(10);
            r.addView(nm, nl);
            Switch s = styledSwitch(Nv113.frameOn());
            s.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(android.widget.CompoundButton b, boolean on) { Nv113.setFrame(on); }
            });
            r.addView(s);
            c1.addView(r);
        }

        // Undangan Dengar Bersama | Pesan
        LinearLayout c2 = card();
        choice(c2, "cx_group", null, t("na113_inv"), "nv113_invite", Nv113Social.invitePolicy());
        divider(c2);
        choice(c2, null, "\u2709", t("na113_msg"), "nv113_msg", Nv113Social.msgPolicy());

        // Akun Google
        LinearLayout g = card();
        LinearLayout gh = new LinearLayout(this);
        gh.setGravity(Gravity.CENTER_VERTICAL);
        TextView glogo = new TextView(this); glogo.setText("G"); glogo.setTextSize(20f); glogo.setTypeface(Typeface.DEFAULT_BOLD); glogo.setTextColor(0xFF4285F4);
        glogo.setGravity(Gravity.CENTER);
        gh.addView(glogo, new LinearLayout.LayoutParams(dp(26), dp(26)));
        TextView gt = title(t("na113_google"));
        LinearLayout.LayoutParams gtl = new LinearLayout.LayoutParams(-2, -2); gtl.leftMargin = dp(8);
        gh.addView(gt, gtl);
        g.addView(gh);
        Nv114.touch();
        String mail = NvCtx.prefs().getString("nv113_gmail", null);
        if (mail != null) {
            TextView ok = title(t("gl114_linked"));
            ok.setPadding(0, dp(6), 0, 0);
            g.addView(ok);
            g.addView(desc(mail));
            try { Nv152Sync.addTo(this, g, cfg2, acc); } catch (Throwable ignored) {}   // Perbarui data + Terakhir diperbarui
            try {
                TextView yb = btn(Nv189Ytm.labelText(), false);
                yb.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv189Ytm.refreshNow(Nv113Acct.this); } });
                LinearLayout.LayoutParams yl = new LinearLayout.LayoutParams(-1, -2); yl.topMargin = dp(10);
                g.addView(yb, yl);
                String ys = Nv189Ytm.statusText(this); if (ys != null) g.addView(desc(ys));
            } catch (Throwable ignored) {}
            if (Nv154Acct.needReauth()) {
                g.addView(desc(Nv105T.t("acct154_reauth_d")));
                TextView ra = btn(Nv105T.t("acct154_reauth_btn"), true);
                ra.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv113Glink.begin(Nv113Acct.this, "link"); } });
                LinearLayout.LayoutParams rl2 = new LinearLayout.LayoutParams(-1, -2); rl2.topMargin = dp(10);
                g.addView(ra, rl2);
            }
        } else {
            g.addView(desc(t("gl113_d")));
            TextView l = btn(t("gl114_link"), true);
            l.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv113Glink.begin(Nv113Acct.this, "link"); } });
            LinearLayout.LayoutParams ll2 = new LinearLayout.LayoutParams(-1, -2); ll2.topMargin = dp(10);
            g.addView(l, ll2);
        }
        try { String dl = Nv154Acct.diagLine(); if (dl != null) g.addView(desc(dl)); } catch (Throwable ignored) {}

        // Cadangan, Impor & Tautan
        LinearLayout ci = card();
        LinearLayout ch = new LinearLayout(this);
        ch.setGravity(Gravity.CENTER_VERTICAL);
        ch.addView(icon(null, "\u2601"));
        TextView ct = title(t("ci116_title"));
        LinearLayout.LayoutParams ctl = new LinearLayout.LayoutParams(-2, -2); ctl.leftMargin = dp(8);
        ch.addView(ct, ctl);
        ci.addView(ch);
        ci.addView(desc(t("ci116_d")));
        TextView bOpen = btn(t("ci116_backup"), false);
        bOpen.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv116.openBackup(Nv113Acct.this); } });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2); blp.topMargin = dp(12);
        ci.addView(bOpen, blp);
        LinearLayout lr = new LinearLayout(this);
        lr.setGravity(Gravity.CENTER_VERTICAL);
        TextView lOpen = btn(t("ci116_links"), false);
        lOpen.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv116.openLinks(Nv113Acct.this); } });
        lr.addView(lOpen, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView info = btn("\u24d8", false);
        info.setContentDescription(t("ci116_info"));
        info.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv116.linksInfo(Nv113Acct.this); } });
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(52), dp(46)); ilp.leftMargin = dp(8);
        lr.addView(info, ilp);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, -2); llp.topMargin = dp(8);
        ci.addView(lr, llp);

        // Blokir
        LinearLayout bk = card();
        LinearLayout bh = new LinearLayout(this);
        bh.setGravity(Gravity.CENTER_VERTICAL);
        bh.addView(title(t("na113_block")), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView add = btn("+", false);
        add.setPadding(dp(18), dp(2), dp(18), dp(6));
        add.setContentDescription(t("na113_add_block"));
        add.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { addBlock(); } });
        bh.addView(add);
        bk.addView(bh);
        bk.addView(desc(t("na113_block_d")));
        blockBox = new LinearLayout(this);
        blockBox.setOrientation(LinearLayout.VERTICAL);
        blockBox.setPadding(0, dp(8), 0, 0);
        bk.addView(blockBox);
        Nv113Social.Graph gr = Nv113Social.LAST;
        if (gr != null) showBlocked(gr.blocked);
    }

    /** Bright glass card (ref b7): theme card lifted toward white, big radius. */
    LinearLayout card() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(dp(18), dp(16), dp(18), dp(16));
        boolean dark = Nv111.lum(card) < 0.5f;
        int top = Nv120.mix(card, 0xFFFFFFFF, dark ? 0.10f : 0.45f);
        int bot = Nv120.mix(card, 0xFFFFFFFF, dark ? 0.03f : 0.22f);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bot});
        float rr = dp(24);
        try { rr = Nv174UiPure.scaledRadius(rr, Nv174Ui.radiusMode()); } catch (Throwable ignored) {}
        g.setCornerRadius(rr);
        g.setStroke(Math.max(1, dp(1)), line);
        r.setBackground(g);
        r.setClipToOutline(true);
        r.setElevation(dp(2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(14);
        col.addView(r, lp);
        return r;
    }

    void divider(LinearLayout parent) {
        View v = new View(this);
        v.setBackgroundColor(line);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        lp.topMargin = dp(14); lp.bottomMargin = dp(14);
        parent.addView(v, lp);
    }

    View icon(String drawable, String glyph) {
        if (drawable != null) {
            try {
                int id = getResources().getIdentifier(drawable, "drawable", getPackageName());
                if (id != 0) {
                    android.widget.ImageView iv = new android.widget.ImageView(this);
                    iv.setImageResource(id);
                    iv.setColorFilter(cfg2);
                    iv.setLayoutParams(new LinearLayout.LayoutParams(dp(24), dp(24)));
                    return iv;
                }
            } catch (Throwable ignored) {}
        }
        TextView tv = new TextView(this);
        tv.setText(glyph == null ? "" : glyph);
        tv.setTextSize(19f); tv.setTextColor(cfg2); tv.setGravity(Gravity.CENTER);
        tv.setLayoutParams(new LinearLayout.LayoutParams(dp(24), dp(24)));
        return tv;
    }

    TextView title(String s) { TextView v = new TextView(this); v.setText(s); v.setTextSize(17f); v.setTypeface(Typeface.DEFAULT_BOLD); v.setTextColor(cfg); return v; }
    TextView desc(String s) { TextView v = new TextView(this); v.setText(s); v.setTextSize(13.5f); v.setTextColor(cfg2); v.setPadding(0, dp(4), 0, 0); v.setLineSpacing(0, 1.15f); return v; }

    TextView btn(String s, boolean filled) {
        TextView b = new TextView(this); b.setText(s); b.setTextSize(14.5f); b.setTypeface(Typeface.DEFAULT_BOLD); b.setGravity(Gravity.CENTER);
        boolean dark = Nv111.lum(card) < 0.5f;
        int fill = filled ? acc : Nv120.mix(card, 0xFFFFFFFF, dark ? 0.14f : 0.55f);
        b.setTextColor(filled ? Nv111.on(acc) : cfg);
        b.setPadding(dp(14), dp(11), dp(14), dp(11));
        b.setMinHeight(dp(46));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(fill); g.setCornerRadius(dp(16));
        if (!filled) g.setStroke(Math.max(1, dp(1)), line);
        b.setBackground(g);
        return b;
    }

    Switch styledSwitch(boolean on) {
        Switch s = new Switch(this);
        s.setChecked(on);
        try {
            int[][] states = {{android.R.attr.state_checked}, {}};
            s.setThumbTintList(new android.content.res.ColorStateList(states, new int[]{0xFFFFFFFF, 0xFFFFFFFF}));
            s.setTrackTintList(new android.content.res.ColorStateList(states, new int[]{0xFF2EC4B6, 0xFFB9C4CC}));
        } catch (Throwable ignored) {}
        return s;
    }

    void swRow(LinearLayout parent, String drawable, String glyph, String name, String d, boolean on, final String key) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(icon(drawable, glyph));
        TextView nm = title(name);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, -2, 1f); nl.leftMargin = dp(10);
        r.addView(nm, nl);
        Switch s = styledSwitch(on);
        s.setContentDescription(name);
        s.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton b, boolean v) { NvCtx.prefs().edit().putBoolean(key, v).apply(); publish(); }
        });
        r.addView(s);
        parent.addView(r);
        parent.addView(desc(d));
    }

    void choice(LinearLayout parent, String drawable, String glyph, final String name, final String key, String cur) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(48));
        r.addView(icon(drawable, glyph));
        TextView nm = title(name);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, -2, 1f); nl.leftMargin = dp(10);
        r.addView(nm, nl);
        final TextView v = new TextView(this);
        v.setText("none".equals(cur) ? t("na113_nobody") : t("na113_mutual"));
        v.setTextSize(13.5f); v.setTextColor(cfg2); v.setSingleLine(true);
        r.addView(v);
        TextView chev = new TextView(this); chev.setText(" \u203a"); chev.setTextSize(20f); chev.setTextColor(cfg2);
        r.addView(chev);
        r.setContentDescription(name);
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
            final String[] vals = {"mutual", "none"};
            String now = NvCtx.prefs().getString(key, "mutual");
            new AlertDialog.Builder(Nv113Acct.this).setTitle(name)
                    .setSingleChoiceItems(new String[]{t("na113_mutual"), t("na113_nobody")}, "none".equals(now) ? 1 : 0, new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int w) {
                            NvCtx.prefs().edit().putString(key, vals[w]).apply();
                            v.setText(w == 1 ? t("na113_nobody") : t("na113_mutual"));
                            d.dismiss();
                            publish();
                        }
                    }).show();
        }});
        parent.addView(r);
    }

    void publish() {
        Nv114.SOC.execute(new Runnable() { public void run() {
            try { Nv112Friends.publish(getApplicationContext()); Nv113Social.heartbeat(true); } catch (Throwable t) { Log.w(NvCtx.TAG, "113 publish", t); }
        }});
    }

    void loadBlocked() {
        Nv114.SOC.execute(new Runnable() { public void run() {
            List<Nv113Social.Edge> bl = null;
            try { bl = Nv113Social.graph().blocked; } catch (Throwable t) { Log.w(NvCtx.TAG, "113 blocked", t); }
            final List<Nv113Social.Edge> fb = bl;
            runOnUiThread(new Runnable() { public void run() { if (fb != null && blockBox != null) showBlocked(fb); } });
        }});
    }

    void showBlocked(List<Nv113Social.Edge> bl) {
        blockBox.removeAllViews();
        if (bl == null || bl.isEmpty()) { blockBox.addView(desc(t("na113_none"))); return; }
        for (final Nv113Social.Edge e : bl) {
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(0, dp(6), 0, dp(6));
            Nv112.Round f = new Nv112.Round(this, false);
            f.forName = e.name == null ? "?" : e.name;
            r.addView(f, new LinearLayout.LayoutParams(dp(36), dp(36)));
            TextView n = new TextView(this); n.setText(f.forName); n.setTextColor(cfg); n.setTextSize(15f); n.setSingleLine(true);
            LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, -2, 1f); nl.leftMargin = dp(10);
            r.addView(n, nl);
            TextView u = btn(t("na113_unblock"), false);
            u.setPadding(dp(12), dp(6), dp(12), dp(6));
            u.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                Nv114.SOC.execute(new Runnable() { public void run() {
                    try { Nv113Social.unblock(e.id); } catch (Throwable t) { Log.w(NvCtx.TAG, "113 unblock", t); }
                    loadBlocked();
                }});
            }});
            r.addView(u);
            blockBox.addView(r);
        }
    }

    void addBlock() {
        final EditText e = new EditText(this);
        e.setHint(t("ak112_user"));
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        FrameLayout w = new FrameLayout(this);
        w.setPadding(dp(20), dp(8), dp(20), 0);
        w.addView(e);
        new AlertDialog.Builder(this).setTitle(t("na113_add_block")).setView(w)
                .setNegativeButton(t("ak112_cancel"), null)
                .setPositiveButton(t("na113_block"), new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        final String q = e.getText().toString().trim();
                        if (q.length() == 0) return;
                        Nv114.SOC.execute(new Runnable() { public void run() {
                            String k;
                            try {
                                String id = Nv113Social.findId(q);
                                if (id == null) k = "ak112_notfound";
                                else if (id.equals(Nv112Friends.me())) k = "ak112_self";
                                else k = Nv113Social.block(id, q) ? null : "ak112_fail";
                            } catch (Throwable t) { k = "ak112_fail"; }
                            final String fk = k;
                            runOnUiThread(new Runnable() { public void run() {
                                if (fk != null) Toast.makeText(Nv113Acct.this, t(fk) + Nv113.code(), Toast.LENGTH_SHORT).show();
                                loadBlocked();
                            }});
                        }});
                    }
                }).show();
    }
}
