package com.novarion.app.nv;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONObject;

/**
 * Bagi ke teman. r23 task 5: exact IG share-sheet layout (share-sheet-ref.jpg) — "Cari" search on
 * top, 3-column friend avatar grid with names, bottom row Salin tautan / NovarioN AI (replaces
 * Meta AI) / WhatsApp / Status WhatsApp, NO story row. Background follows the theme
 * colour (not white). Friend tap sends the song card to chat.
 */
public final class Nv113Share extends Activity {
    static String t(String k) { return Nv105T.t(k); }
    String vid, subject, song;
    List<Nv113Social.Edge> friends;
    LinearLayout grid;
    Nv120.Th th;

    static {
        Nv105T.p("sh180_load", "Loading friends…", "Memuat teman…", "Chargement des amis…", "Barátok betöltése…", "友達を読み込み中…", "載入朋友中…");
        Nv105T.p("sh179_search", "Search", "Cari", "Rechercher", "Keresés", "検索", "搜尋");
        Nv105T.p("sh179_copy", "Copy link", "Salin tautan", "Copier le lien", "Link másolása", "リンクをコピー", "複製連結");
        Nv105T.p("sh179_ai", "NovarioN AI", "NovarioN AI", "NovarioN AI", "NovarioN AI", "NovarioN AI", "NovarioN AI");
        Nv105T.p("sh179_wa", "WhatsApp", "WhatsApp", "WhatsApp", "WhatsApp", "WhatsApp", "WhatsApp");
        Nv105T.p("sh179_wa_status", "WhatsApp Status", "Status WhatsApp", "Statut WhatsApp", "WhatsApp-státusz", "WhatsAppステータス", "WhatsApp 狀態");
        Nv105T.p("sh179_copied", "Link copied", "Tautan disalin", "Lien copié", "Link másolva", "リンクをコピーしました", "連結已複製");
        Nv105T.p("sh179_ai_prompt", "Tell me about this song: %s", "Ceritakan tentang lagu ini: %s", "Parle-moi de cette chanson : %s", "Mesélj erről a dalról: %s", "この曲について教えて：%s", "介紹這首歌：%s");
    }

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { if (NvCtx.ctx() == null) NvCtx.init(getApplicationContext()); } catch (Throwable ignored) {}   // 193: never init(this), see Nv146DiAct
        String text = null;
        try { text = getIntent().getStringExtra(Intent.EXTRA_TEXT); } catch (Throwable ignored) {}
        // 256: share MASUK dari TikTok/IG/YouTube (tanpa flag internal Nv176Player)
        // = simpan audio ke HP + putar + A-B loop. Bagi ke teman internal tetap di bawah.
        boolean internal = false;
        try { internal = getIntent().getBooleanExtra(Nv256Share.EXTRA_INTERNAL, false); } catch (Throwable ignored) {}
        if (!internal) {
            String subj = null;
            try { subj = getIntent().getStringExtra(Intent.EXTRA_SUBJECT); } catch (Throwable ignored) {}
            Nv256Share.handle(this, text, subj, true);
            return;
        }
        vid = videoId(text);
        if (vid == null) { Toast.makeText(this, t("ch113_fail"), Toast.LENGTH_SHORT).show(); finish(); return; }
        subject = getIntent().getStringExtra(Intent.EXTRA_SUBJECT);
        th = Nv120.th(this);
        buildUi();
        // r24 task 4 ROOT CAUSE: friends waited for songFor() oEmbed network (up to ~18 s)
        // before fillGrid -> empty grid. Now: cached graph instantly, fresh graph next,
        // song JSON lazy on send. Fallback: chat peers / following when mutual is empty.
        try {
            Nv113Social.Graph g0 = Nv113Social.LAST;
            if (g0 != null && !g0.mutual().isEmpty()) { friends = g0.mutual(); fillGrid(""); }
        } catch (Throwable ignored) {}
        Nv114.SOC.execute(new Runnable() { public void run() {
            List<Nv113Social.Edge> mu = null;
            for (int attempt = 0; attempt < 2 && mu == null; attempt++) {
                try {
                    Nv113Social.Graph g = Nv113Social.graph();
                    mu = g.mutual();
                    if (mu.isEmpty()) mu = fallbackFriends(g);
                } catch (Throwable t) { Log.w(NvCtx.TAG, "113 share graph", t); }
            }
            if (mu == null) mu = fallbackFriends(null);
            final List<Nv113Social.Edge> fm = mu;
            runOnUiThread(new Runnable() { public void run() { friends = fm; fillGrid(""); } });
        }});
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        try { Nv145Pl.resume(); } catch (Throwable ignored) {}   // 193: explicit return arm (15s guard + forceHideMenu + kick)
    }

    /** Mutual empty/failed: people already chatted with, else following (dedup, no self). */
    static List<Nv113Social.Edge> fallbackFriends(Nv113Social.Graph g) {
        java.util.LinkedHashMap<String, Nv113Social.Edge> out = new java.util.LinkedHashMap<String, Nv113Social.Edge>();
        try {
            for (Nv113Chat.Peer p : Nv113Chat.peers()) {
                if (p.id == null || out.containsKey(p.id)) continue;
                Nv113Social.Edge e = new Nv113Social.Edge(); e.id = p.id; e.name = p.name; out.put(p.id, e);
            }
        } catch (Throwable ignored) {}
        if (out.isEmpty() && g != null) {
            for (Nv113Social.Edge e : g.following) if (e.id != null && !g.bl.contains(e.id)) out.put(e.id, e);
            for (Nv113Social.Edge e : g.followers) if (e.id != null && !g.bl.contains(e.id) && !out.containsKey(e.id)) out.put(e.id, e);
        }
        return new java.util.ArrayList<Nv113Social.Edge>(out.values());
    }

    void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(th.bg);   // theme colour, not white
        root.setPadding(dp(16), dp(14), dp(16), dp(12));
        // r24 task 4: bottom actions were cut off under the nav bar -> real insets
        root.setOnApplyWindowInsetsListener(new android.view.View.OnApplyWindowInsetsListener() {
            public android.view.WindowInsets onApplyWindowInsets(android.view.View v, android.view.WindowInsets in) {
                int top = in.getSystemWindowInsetTop(), bot = in.getSystemWindowInsetBottom();
                v.setPadding(dp(16), top + dp(14), dp(16), Nv180Pure.shareBottomPad(bot, dp(16)));
                return in;
            }
        });
        // drag handle + title
        View handle = new View(this);
        GradientDrawable hg = new Nv225Gd(); hg.setColor(th.line); hg.setCornerRadius(dp(3));
        handle.setBackground(hg);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(44), dp(5));
        hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = dp(12);
        root.addView(handle, hl);
        TextView title = Nv120.tv(this, t("ch113_share"), 17f, th.fg, true);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        if (subject != null && subject.length() > 0) {
            TextView sub = Nv120.one(this, subject, 13f, th.fg2, false);
            sub.setGravity(Gravity.CENTER); sub.setPadding(0, dp(3), 0, 0);
            root.addView(sub);
        }
        // Cari search on top
        final EditText search = new EditText(this);
        search.setHint(t("sh179_search"));
        search.setTextColor(th.fg); search.setHintTextColor(th.fg2); search.setTextSize(15f);
        search.setSingleLine(true);
        search.setBackground(Nv120.box(th.card, dp(14), 0, 0));
        search.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = dp(14);
        root.addView(search, sl);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { fillGrid(s.toString()); }
        });
        // friend grid (scrolls)
        ScrollView sv = new ScrollView(this);
        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0, dp(12), 0, dp(8));
        sv.addView(grid);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        // bottom action row
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(10), 0, dp(4));
        row.addView(action("🔗", t("sh179_copy"), new View.OnClickListener() { public void onClick(View v) { copyLink(); } }),
                new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(action("✦", t("sh179_ai"), new View.OnClickListener() { public void onClick(View v) { openAi(); } }),
                new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(action("💬", t("sh179_wa"), new View.OnClickListener() { public void onClick(View v) { shareWa(false); } }),
                new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(action("◉", t("sh179_wa_status"), new View.OnClickListener() { public void onClick(View v) { shareWa(true); } }),
                new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(row);
        setContentView(root);
    }

    View action(String icon, String label, View.OnClickListener click) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView ic = new TextView(this);
        ic.setText(icon); ic.setTextSize(20f); ic.setTextColor(th.fg); ic.setGravity(Gravity.CENTER);
        ic.setBackground(Nv120.box(th.card, dp(28), 0, 0));
        c.addView(ic, new LinearLayout.LayoutParams(dp(56), dp(56)));
        TextView lb = Nv120.tv(this, label, 11.5f, th.fg2, false);
        lb.setGravity(Gravity.CENTER); lb.setMaxLines(2); lb.setPadding(dp(2), dp(5), dp(2), 0);
        c.addView(lb);
        c.setOnClickListener(click);
        c.setContentDescription(label);
        return c;
    }

    void fillGrid(String q) {
        if (grid == null || isFinishing()) return;
        grid.removeAllViews();
        if (friends == null) {
            TextView tv = Nv120.tv(this, t("sh180_load"), 15f, th.fg2, false); tv.setGravity(Gravity.CENTER);
            grid.addView(tv); return;
        }
        if (friends.isEmpty()) {
            TextView tv = Nv120.tv(this, t("ch113_nofriends"), 14f, th.fg2, false); tv.setGravity(Gravity.CENTER);
            grid.addView(tv); return;
        }
        LinearLayout row = null; int col = 0;
        for (final Nv113Social.Edge e : friends) {
            String name = e.name == null ? "?" : e.name;
            if (!Nv179Pure.nameMatches(name, q)) continue;
            if (col == 0) { row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); grid.addView(row); }
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setPadding(dp(6), dp(8), dp(6), dp(8));
            final Nv112.Round av = new Nv112.Round(this, false);
            av.forName = name;
            face(av, e.id);
            cell.addView(av, new LinearLayout.LayoutParams(dp(64), dp(64)));
            TextView n = Nv120.one(this, name, 12.5f, th.fg, false);
            n.setGravity(Gravity.CENTER); n.setPadding(0, dp(5), 0, 0);
            cell.addView(n);
            cell.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { sendTo(e); } });
            row.addView(cell, new LinearLayout.LayoutParams(0, -2, 1f));
            col = (col + 1) % Nv179Pure.shareCols();
        }
        if (row != null && col != 0) for (int i = col; i < 3; i++) row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
    }

    void face(final Nv112.Round r, final String id) {
        try {
            Nv113Social.Prof cp = Nv113Social.cached(id);
            if (cp != null) { r.bmp = cp.bmp(); r.gold = "gold".equals(cp.frame); r.online = cp.online(); return; }
        } catch (Throwable ignored) {}
        Nv114.SOC.execute(new Runnable() { public void run() {
            try {
                final Nv113Social.Prof p = Nv113Social.prof(id);
                if (p == null) return;
                final android.graphics.Bitmap b = p.bmp();
                runOnUiThread(new Runnable() { public void run() { r.bmp = b; r.gold = "gold".equals(p.frame); r.online = p.online(); r.invalidate(); } });
            } catch (Throwable ignored) {}
        }});
    }

    void sendTo(final Nv113Social.Edge e) {
        Nv114.SOC.execute(new Runnable() { public void run() {
            final String s = song != null ? song : songFor(vid, subject);
            final String err = Nv113Chat.send(e.id, e.name, null, s);
            runOnUiThread(new Runnable() { public void run() {
                Toast.makeText(getApplicationContext(), err == null ? t("ch113_sent") : t(err), Toast.LENGTH_SHORT).show();
                finish();
            }});
        }});
    }

    String link() { return "https://music.youtube.com/watch?v=" + vid; }
    String shareText() { return (subject != null && subject.length() > 0 ? subject + "\n" : "") + link(); }

    void copyLink() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText(subject == null ? "NovarioN" : subject, link()));
            Toast.makeText(this, t("sh179_copied"), Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {}
    }

    void openAi() {
        try {
            NvCtx.prefs().edit().putString("nv179_ai_prompt",
                    Nv105T.f("sh179_ai_prompt", subject == null ? link() : subject + " (" + link() + ")")).apply();
        } catch (Throwable ignored) {}
        finish();
        try { Nv146Di.ai(getApplicationContext()); } catch (Throwable ignored) {}
    }

    void shareWa(boolean status) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, shareText());
        if (subject != null) i.putExtra(Intent.EXTRA_SUBJECT, subject);
        try {
            i.setPackage("com.whatsapp");
            if (status) i.putExtra("jid", "status@broadcast");
            startActivity(i);
            finish();
        } catch (Throwable t) {
            try {
                i.setPackage(null); i.removeExtra("jid");
                startActivity(Intent.createChooser(i, t("sh179_wa")));
                finish();
            } catch (Throwable ignored) {}
        }
    }

    static final Pattern P1 = Pattern.compile("[?&]v=([A-Za-z0-9_-]{11})");
    static final Pattern P2 = Pattern.compile("youtu\\.be/([A-Za-z0-9_-]{11})");

    static String videoId(String s) {
        if (s == null) return null;
        Matcher m = P1.matcher(s);
        if (m.find()) return m.group(1);
        m = P2.matcher(s);
        return m.find() ? m.group(1) : null;
    }

    /** Title/artist: the playing song if it matches, else YouTube oEmbed (no key). */
    static String songFor(String vid, String subject) {
        try {
            String[] cur = NvFb.currentSong();
            if (cur != null && vid.equals(cur[0])) return Nv113Chat.songJson(vid, cur[1], cur[2], "https://i.ytimg.com/vi/" + vid + "/hqdefault.jpg");
        } catch (Throwable ignored) {}
        String title = subject, artist = "";
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL("https://www.youtube.com/oembed?format=json&url=" + URLEncoder.encode("https://www.youtube.com/watch?v=" + vid, "UTF-8")).openConnection();
            h.setConnectTimeout(8000); h.setReadTimeout(10000);
            if (h.getResponseCode() == 200) {
                InputStream in = h.getInputStream();
                java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
                byte[] b = new byte[4096]; int n;
                while ((n = in.read(b)) > 0) o.write(b, 0, n);
                in.close();
                JSONObject j = new JSONObject(o.toString("UTF-8"));
                title = j.optString("title", title);
                artist = j.optString("author_name", "").replace(" - Topic", "");
            }
        } catch (Throwable t) { Log.w(NvCtx.TAG, "113 oembed", t); }
        finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
        return Nv113Chat.songJson(vid, title == null ? vid : title, artist, "https://i.ytimg.com/vi/" + vid + "/hqdefault.jpg");
    }
}
