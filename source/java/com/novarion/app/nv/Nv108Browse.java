package com.novarion.app.nv;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.compose.runtime.Composer;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * NovarioN 1.08 (Nova 16:17): the "Spotify" search tab (catalog = Deezer's free public API) shows a global
 * browse page while the search box is empty: Top songs (Deezer "Top Worldwide"), new releases / editor's picks,
 * top albums + top artists (derived from the worldwide chart), charts around the world, top playlists and genres.
 * Songs still play only through the strict YouTube Music matcher (Nv106Sp.ListCtl / playOne); no Deezer audio.
 */
public final class Nv108Browse {
    private Nv108Browse() {}

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    // ------------------------------------------------------------------ texts (en/en-GB, id, fr, hu, ja, zh-HK)
    static {
        Nv105T.p("br_search", "Search %s…", "Cari di %s…", "Rechercher sur %s…", "Keresés: %s…", "%sで検索…", "搜尋 %s…");
        Nv105T.p("br_top_songs", "Top songs worldwide", "Lagu teratas dunia", "Top titres monde", "Világ toplista – dalok", "世界のトップソング", "全球熱門歌曲");
        Nv105T.p("br_new", "New releases", "Rilisan baru", "Nouveautés", "Új megjelenések", "新着リリース", "最新發行");
        Nv105T.p("br_picks", "Editor's picks", "Pilihan editor", "Sélection de la rédaction", "Szerkesztői válogatás", "エディターのおすすめ", "編輯精選");
        Nv105T.p("br_top_albums", "Top albums", "Album teratas", "Top albums", "Top albumok", "トップアルバム", "熱門專輯");
        Nv105T.p("br_top_artists", "Top artists", "Artis teratas", "Top artistes", "Top előadók", "トップアーティスト", "熱門藝人");
        Nv105T.p("br_charts", "Charts around the world", "Tangga lagu dunia", "Classements du monde entier", "Toplisták a világ minden tájáról", "世界のチャート", "世界各地排行榜");
        Nv105T.p("br_top_playlists", "Top playlists", "Playlist teratas", "Top playlists", "Top lejátszási listák", "トッププレイリスト", "熱門播放清單");
        Nv105T.p("br_genres", "Browse by genre", "Jelajahi genre", "Parcourir par genre", "Böngészés műfaj szerint", "ジャンルから探す", "按曲風瀏覽");
        Nv105T.p("br_see_all", "See all", "Lihat semua", "Tout voir", "Összes", "すべて表示", "查看全部");
        Nv105T.p("br_refresh", "Refresh", "Muat ulang", "Actualiser", "Frissítés", "更新", "重新整理");
        Nv105T.p("br_songs", "Top songs", "Lagu teratas", "Top titres", "Top dalok", "トップソング", "熱門歌曲");
        Nv105T.p("br_chart_sub", "Deezer Charts", "Deezer Charts", "Deezer Charts", "Deezer Charts", "Deezer Charts", "Deezer Charts");
    }

    // ------------------------------------------------------------------ search box placeholder (patched into the search bar)
    static boolean DEV;

    /** Patched right before the search bar loads R.string.search_device (second tab selected). */
    public static void markDevice() { DEV = true; }

    /** Patched right after the search bar's placeholder stringResource(...): "Search on device…" -> "Search Spotify…". */
    public static String hint(String s, Composer c) {
        boolean dev = DEV;
        DEV = false;
        if (!dev) return s;
        try {
            if (Nv106Sp.isLib(c)) return s; // Library search keeps "Search on device…"
            return f("br_search", Nv106Sp.brand(NvCtx.ctx()));
        } catch (Throwable e) {
            return s;
        }
    }

    // ------------------------------------------------------------------ data
    static final String TOP_WW = "3155776842"; // Deezer Charts: "Top Worldwide"
    static final String RADAR = "1282495565";  // Deezer Pop editor: "Radar Weekly" (biggest new releases, updated every Friday)
    static final String[][] CHARTS = {
            {"3155776842", "Top Worldwide"}, {"1313621735", "Top USA"}, {"1111142221", "Top UK"},
            {"1362510315", "Top South Korea"}, {"1362508955", "Top Japan"}, {"1109890291", "Top France"},
            {"1111143121", "Top Germany"}, {"1111141961", "Top Brazil"}, {"1111142361", "Top Mexico"},
            {"1116190041", "Top Spain"}, {"1652248171", "Top Canada"}, {"1313616925", "Top Australia"}};
    static final long TTL = 2L * 60 * 60 * 1000; // 2 h

    static final class Data {
        final List<Nv106Sp.It> top = new ArrayList<Nv106Sp.It>(), albums = new ArrayList<Nv106Sp.It>(), artists = new ArrayList<Nv106Sp.It>(),
                picks = new ArrayList<Nv106Sp.It>(), playlists = new ArrayList<Nv106Sp.It>(), charts = new ArrayList<Nv106Sp.It>(),
                genres = new ArrayList<Nv106Sp.It>();
        boolean picksNew;
        long at;
        boolean empty() { return top.isEmpty() && picks.isEmpty() && playlists.isEmpty() && genres.isEmpty(); }
    }

    static volatile Data CACHE;

    static Nv106Sp.It radarSrc() {
        Nv106Sp.It it = new Nv106Sp.It();
        it.kind = "playlist"; it.id = RADAR; it.name = "Radar Weekly"; it.sub = "Deezer"; it.total = -1;
        it.img = "https://api.deezer.com/playlist/" + RADAR + "/image?size=big"; it.imgL = it.img;
        return it;
    }

    static Nv106Sp.It topSrc() {
        Nv106Sp.It it = new Nv106Sp.It();
        it.kind = "playlist"; it.id = TOP_WW; it.name = "Top Worldwide"; it.sub = t("br_chart_sub"); it.total = 100;
        it.img = "https://api.deezer.com/playlist/" + TOP_WW + "/image?size=big"; it.imgL = it.img;
        return it;
    }

    /** Albums + artists in chart order from a Deezer track list ({"data":[track...]}), de-duplicated. Pure Java. */
    public static void derive(JSONObject j, List<Nv106Sp.It> albums, List<Nv106Sp.It> artists, int max) {
        JSONArray a = j == null ? null : j.optJSONArray("data");
        if (a == null) return;
        Set<String> seenAl = new HashSet<String>(), seenAr = new HashSet<String>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            JSONObject ar = o.optJSONObject("artist");
            JSONObject al = o.optJSONObject("album");
            String an = ar != null ? Nv106Sp.s(ar, "name") : "";
            if (al != null && albums.size() < max) {
                String id = Nv106Sp.id(al);
                if (id.length() > 0 && seenAl.add(id)) {
                    Nv106Sp.It t = new Nv106Sp.It();
                    t.kind = "album"; t.id = id; t.name = Nv106Sp.s(al, "title");
                    if (an.length() > 0) t.artists.add(an);
                    t.img = Nv106Sp.s(al, "cover_medium"); t.imgL = Nv106Sp.s(al, "cover_xl");
                    t.sub = an;
                    if (t.name.length() > 0) albums.add(t);
                }
            }
            if (ar != null && artists.size() < max) {
                String id = Nv106Sp.id(ar);
                if (id.length() > 0 && seenAr.add(id) && an.length() > 0) {
                    Nv106Sp.It t = new Nv106Sp.It();
                    t.kind = "artist"; t.id = id; t.name = an;
                    t.img = Nv106Sp.s(ar, "picture_medium"); t.imgL = Nv106Sp.s(ar, "picture_xl"); t.sub = "";
                    artists.add(t);
                }
            }
        }
    }

    public static List<Nv106Sp.It> genres(JSONObject j) {
        List<Nv106Sp.It> r = new ArrayList<Nv106Sp.It>();
        JSONArray a = j == null ? null : j.optJSONArray("data");
        if (a == null) return r;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            String id = Nv106Sp.id(o);
            if (id.length() == 0 || "0".equals(id)) continue; // 0 = "All"
            Nv106Sp.It t = new Nv106Sp.It();
            t.kind = "genre"; t.id = id; t.name = Nv106Sp.s(o, "name");
            t.img = Nv106Sp.s(o, "picture_medium"); t.imgL = Nv106Sp.s(o, "picture_xl"); t.sub = "";
            if (t.name.length() > 0) r.add(t);
        }
        return r;
    }

    static List<Nv106Sp.It> charts() {
        List<Nv106Sp.It> r = new ArrayList<Nv106Sp.It>();
        for (String[] c : CHARTS) {
            Nv106Sp.It t = new Nv106Sp.It();
            t.kind = "playlist"; t.id = c[0]; t.name = c[1]; t.sub = t("br_chart_sub"); t.total = 100;
            t.img = "https://api.deezer.com/playlist/" + c[0] + "/image?size=big"; t.imgL = t.img;
            r.add(t);
        }
        return r;
    }

    /** 5-6 Deezer requests, run on Nv106Sp.API. Each shelf is optional; throws only when nothing loaded. */
    static Data load() throws Nv106Sp.SpErr {
        Data d = new Data();
        Nv106Sp.SpErr first = null;
        try {
            JSONObject j = Nv106Sp.dz("playlist/" + TOP_WW + "/tracks?limit=100");
            d.top.addAll(Nv106Sp.dzTracks(j, null, null, null));
            derive(j, d.albums, d.artists, 20);
        } catch (Nv106Sp.SpErr e) { first = e; }
        try {
            // New releases: Deezer's editorial releases list when it has data, else the albums/singles of "Radar Weekly"
            List<Nv106Sp.It> rel = new ArrayList<Nv106Sp.It>();
            try { rel = Nv106Sp.dzAlbums(Nv106Sp.dz("editorial/0/releases?limit=25"), null); } catch (Nv106Sp.SpErr e) { if (e.kind == 3) throw e; }
            if (!rel.isEmpty()) d.picks.addAll(rel);
            else derive(Nv106Sp.dz("playlist/" + RADAR + "/tracks?limit=50"), d.picks, new ArrayList<Nv106Sp.It>(), 20);
            d.picksNew = true;
        } catch (Nv106Sp.SpErr e) { if (first == null) first = e; }
        try { d.playlists.addAll(Nv106Sp.dzPlaylists(Nv106Sp.dz("chart/0/playlists?limit=25"))); } catch (Nv106Sp.SpErr e) { if (first == null) first = e; }
        try { d.genres.addAll(genres(Nv106Sp.dz("genre"))); } catch (Nv106Sp.SpErr e) { if (first == null) first = e; }
        d.charts.addAll(charts());
        if (d.empty()) throw first != null ? first : new Nv106Sp.SpErr(5, 0, "browse empty");
        d.at = System.currentTimeMillis();
        return d;
    }

    static final class GenreData {
        List<Nv106Sp.It> tracks = new ArrayList<Nv106Sp.It>(), albums = new ArrayList<Nv106Sp.It>(), artists = new ArrayList<Nv106Sp.It>(), playlists = new ArrayList<Nv106Sp.It>();
    }

    static final java.util.Map<String, GenreData> GEN = new java.util.HashMap<String, GenreData>();
    static final java.util.Map<String, Long> GEN_AT = new java.util.HashMap<String, Long>();

    static GenreData loadGenre(String id) throws Nv106Sp.SpErr {
        synchronized (GEN) {
            GenreData c = GEN.get(id); Long at = GEN_AT.get(id);
            if (c != null && at != null && System.currentTimeMillis() - at < TTL) return c;
        }
        GenreData g = new GenreData();
        Nv106Sp.SpErr first = null;
        try { g.tracks = Nv106Sp.dzTracks(Nv106Sp.dz("chart/" + id + "/tracks?limit=50"), null, null, null); } catch (Nv106Sp.SpErr e) { first = e; }
        try { g.albums = Nv106Sp.dzAlbums(Nv106Sp.dz("chart/" + id + "/albums?limit=25"), null); } catch (Nv106Sp.SpErr e) { if (first == null) first = e; }
        try { g.artists = Nv106Sp.dzArtists(Nv106Sp.dz("genre/" + id + "/artists")); } catch (Nv106Sp.SpErr e) { if (first == null) first = e; }
        if (g.artists.isEmpty()) try { g.artists = Nv106Sp.dzArtists(Nv106Sp.dz("chart/" + id + "/artists?limit=25")); } catch (Nv106Sp.SpErr ignored) {}
        if (g.artists.size() > 25) g.artists = new ArrayList<Nv106Sp.It>(g.artists.subList(0, 25));
        try { g.playlists = Nv106Sp.dzPlaylists(Nv106Sp.dz("chart/" + id + "/playlists?limit=25")); } catch (Nv106Sp.SpErr e) { if (first == null) first = e; }
        if (g.tracks.isEmpty() && g.albums.isEmpty() && g.artists.isEmpty() && g.playlists.isEmpty())
            throw first != null ? first : new Nv106Sp.SpErr(4, 0, "genre empty");
        synchronized (GEN) { GEN.put(id, g); GEN_AT.put(id, System.currentTimeMillis()); }
        return g;
    }

    // ------------------------------------------------------------------ UI
    static int dp(Context c, float v) { return Nv106Sp.dp(c, v); }

    /** Replaces the old empty-tab hint (Nv106Sp.SpView.showHint). Tag stays "#hint". */
    static void show(final Nv106Sp.SpView v) {
        v.clear("#hint");
        final Context c = v.getContext();
        final LinearLayout list = v.list;
        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 2));
        TextView logo = new TextView(c);
        logo.setText(Nv106Sp.brand(c)); logo.setTextSize(24); logo.setTextColor(Nv106Sp.GREEN); logo.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(logo);
        TextView h = new TextView(c);
        h.setText(t("sp_tab_hint")); h.setTextSize(13); h.setTextColor(Nv106Sp.fg2(c));
        h.setPadding(0, dp(c, 2), 0, 0);
        head.addView(h);
        list.addView(head);
        final LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        list.addView(body, new LinearLayout.LayoutParams(-1, -2));

        Data d = CACHE;
        boolean fresh = d != null && System.currentTimeMillis() - d.at < TTL;
        if (d != null) fill(c, list, body, d);
        if (fresh) return;
        if (d == null) {
            ProgressBar pb = new ProgressBar(c);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.gravity = Gravity.CENTER_HORIZONTAL; lp.topMargin = dp(c, 40);
            body.addView(pb, lp);
        }
        final boolean hadStale = d != null;
        Nv106Sp.API.execute(new Runnable() { public void run() {
            Data nd = null; Nv106Sp.SpErr err = null;
            try { nd = load(); } catch (Nv106Sp.SpErr e) { err = e; }
            final Data D = nd; final Nv106Sp.SpErr E = err;
            if (D != null) CACHE = D;
            Nv106Sp.MAIN.post(new Runnable() { public void run() {
                if (body.getParent() != list || !"#hint".equals(v.shown)) return; // user typed / view replaced
                if (D != null) { body.removeAllViews(); fill(c, list, body, D); return; }
                if (hadStale) return; // keep the stale page
                body.removeAllViews();
                body.addView(Nv106Sp.msg(c, E == null ? t("sp_fail") : Nv106Sp.errText(E)));
                TextView r = Nv106Sp.pill(c, t("sp_retry"), true);
                r.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { show(v); } });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.gravity = Gravity.CENTER_HORIZONTAL;
                body.addView(r, lp);
            }});
        }});
    }

    static void fill(final Context c, final LinearLayout list, final LinearLayout body, final Data d) {
        // Top songs worldwide: numbered top 10 + Play all + See all (opens the full 100 list)
        if (!d.top.isEmpty()) {
            final Nv106Sp.It src = topSrc();
            header(c, body, t("br_top_songs"), new Runnable() { public void run() { Nv106Sp.openList(c, src); } });
            final TextView status = new TextView(c);
            status.setTextColor(Nv106Sp.fg2(c)); status.setTextSize(13); status.setPadding(dp(c, 16), 0, dp(c, 16), dp(c, 4));
            status.setVisibility(View.GONE);
            LinearLayout box = new LinearLayout(c);
            box.setOrientation(LinearLayout.VERTICAL);
            final Nv106Sp.ListCtl ctl = new Nv106Sp.ListCtl(c, src, d.top, box, status);
            TextView play = Nv106Sp.pill(c, t("sp_play_all"), true);
            play.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { ctl.play(-1); } });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
            plp.leftMargin = dp(c, 16); plp.bottomMargin = dp(c, 6);
            body.addView(play, plp);
            body.addView(status);
            int n = Math.min(10, d.top.size());
            for (int i = 0; i < n; i++) {
                LinearLayout line = new LinearLayout(c);
                line.setOrientation(LinearLayout.HORIZONTAL);
                line.setGravity(Gravity.CENTER_VERTICAL);
                TextView num = new TextView(c);
                num.setText(String.valueOf(i + 1)); num.setTextSize(15); num.setTypeface(Typeface.DEFAULT_BOLD);
                num.setTextColor(i < 3 ? Nv106Sp.GREEN : Nv106Sp.fg2(c)); num.setGravity(Gravity.CENTER);
                line.addView(num, new LinearLayout.LayoutParams(dp(c, 34), -2));
                View row = Nv106Sp.row(c, d.top, i, ctl);
                row.setPadding(dp(c, 4), row.getPaddingTop(), dp(c, 16), row.getPaddingBottom());
                line.addView(row, new LinearLayout.LayoutParams(0, -2, 1f));
                line.setPadding(dp(c, 8), 0, 0, 0);
                box.addView(line);
            }
            body.addView(box);
        }
        if (!d.picks.isEmpty()) {
            final Nv106Sp.It rs = radarSrc();
            shelf(c, body, t(d.picksNew ? "br_new" : "br_picks"), d.picks, 150, false, new Runnable() { public void run() { Nv106Sp.openList(c, rs); } });
        }
        if (!d.albums.isEmpty()) shelf(c, body, t("br_top_albums"), d.albums, 150, false);
        if (!d.artists.isEmpty()) shelf(c, body, t("br_top_artists"), d.artists, 120, true);
        if (!d.charts.isEmpty()) shelf(c, body, t("br_charts"), d.charts, 150, false);
        if (!d.playlists.isEmpty()) shelf(c, body, t("br_top_playlists"), d.playlists, 150, false);
        if (!d.genres.isEmpty()) genreGrid(c, body, d.genres);
        TextView ref = Nv106Sp.pill(c, t("br_refresh"), false);
        ref.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
            CACHE = null;
            View p = list; while (p != null && !(p instanceof Nv106Sp.SpView)) p = p.getParent() instanceof View ? (View) p.getParent() : null;
            if (p != null) show((Nv106Sp.SpView) p);
        }});
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-2, -2);
        rlp.gravity = Gravity.CENTER_HORIZONTAL; rlp.topMargin = dp(c, 22);
        body.addView(ref, rlp);
        body.addView(Nv106Sp.attr(c));
    }

    static void header(Context c, LinearLayout body, String title, final Runnable seeAll) {
        LinearLayout hr = new LinearLayout(c);
        hr.setOrientation(LinearLayout.HORIZONTAL);
        hr.setGravity(Gravity.CENTER_VERTICAL);
        hr.setPadding(dp(c, 16), dp(c, 20), dp(c, 12), dp(c, 8));
        TextView h = new TextView(c);
        h.setText(title); h.setTextColor(Nv106Sp.fg(c)); h.setTextSize(19); h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setSingleLine(true); h.setEllipsize(TextUtils.TruncateAt.END);
        hr.addView(h, new LinearLayout.LayoutParams(0, -2, 1f));
        if (seeAll != null) {
            TextView s = new TextView(c);
            s.setText(t("br_see_all")); s.setTextColor(Nv106Sp.GREEN); s.setTextSize(13.5f); s.setTypeface(Typeface.DEFAULT_BOLD);
            s.setPadding(dp(c, 10), dp(c, 6), dp(c, 4), dp(c, 6));
            s.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { seeAll.run(); } });
            hr.addView(s);
        }
        body.addView(hr);
    }

    static void shelf(final Context c, LinearLayout body, String title, List<Nv106Sp.It> items, int wDp, boolean round) {
        shelf(c, body, title, items, wDp, round, null);
    }

    static void shelf(final Context c, LinearLayout body, String title, List<Nv106Sp.It> items, int wDp, boolean round, Runnable seeAll) {
        header(c, body, title, seeAll);
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(c, 16), 0, dp(c, 4), 0);
        for (Nv106Sp.It it : items) row.addView(card(c, it, dp(c, wDp), round));
        hs.addView(row);
        body.addView(hs, new LinearLayout.LayoutParams(-1, -2));
    }

    static View card(final Context c, final Nv106Sp.It it, int w, boolean round) {
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        if (round) col.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(w, -2);
        clp.rightMargin = dp(c, 12);
        col.setLayoutParams(clp);
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable bg = new Nv225Gd();
        if (round) bg.setShape(GradientDrawable.OVAL); else bg.setCornerRadius(dp(c, 12));
        bg.setColor(Nv106Sp.cardC(c));
        iv.setBackground(bg);
        iv.setClipToOutline(true);
        col.addView(iv, new LinearLayout.LayoutParams(w, w));
        try { NvUtil.image(iv, it.img, w); } catch (Throwable ignored) {}
        TextView tt = new TextView(c);
        tt.setText(it.name); tt.setTextColor(Nv106Sp.fg(c)); tt.setTextSize(14); tt.setTypeface(Typeface.DEFAULT_BOLD);
        tt.setMaxLines(2); tt.setEllipsize(TextUtils.TruncateAt.END);
        tt.setPadding(0, dp(c, 7), 0, 0);
        if (round) tt.setGravity(Gravity.CENTER);
        col.addView(tt);
        String sub = it.sub == null ? "" : it.sub;
        if ("artist".equals(it.kind)) sub = t("sp_k_artist");
        if (sub.length() > 0) {
            TextView st = new TextView(c);
            st.setText(sub); st.setTextColor(Nv106Sp.fg2(c)); st.setTextSize(12.5f);
            st.setSingleLine(true); st.setEllipsize(TextUtils.TruncateAt.END);
            if (round) st.setGravity(Gravity.CENTER);
            col.addView(st);
        }
        col.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { open(c, it); } });
        ripple(c, col);
        return col;
    }

    static void open(Context c, Nv106Sp.It it) {
        if ("genre".equals(it.kind)) openGenre(c, it);
        else if ("track".equals(it.kind)) Nv106Sp.playOne(c, it, null);
        else Nv106Sp.openList(c, it);
    }

    static void ripple(Context c, View v) {
        android.util.TypedValue tv = new android.util.TypedValue();
        try { if (c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true)) v.setForeground(c.getDrawable(tv.resourceId)); } catch (Throwable ignored) {}
    }

    static final int[] GENRE_COL = {0xCC7B3FE4, 0xCCE13300, 0xCC1E3264, 0xCC148A08, 0xCCDC148C, 0xCC0D73EC,
            0xCC8D67AB, 0xCCE8115B, 0xCC509BF5, 0xCCBA5D07, 0xCC27856A, 0xCCAF2896};

    /** Jelajahi genre grid: r22 task 12 back to 3 columns (Nova spec, was 2); tile art/text shrunk to fit. */
    static void genreGrid(final Context c, LinearLayout body, List<Nv106Sp.It> genres) {
        header(c, body, t("br_genres"), null);
        LinearLayout grid = new LinearLayout(c);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(dp(c, 12), 0, dp(c, 12), 0);
        LinearLayout line = null;
        for (int i = 0; i < genres.size(); i++) {
            if (Nv177ThemePure.rowStart(i)) {
                line = new LinearLayout(c);
                line.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, -2);
                llp.bottomMargin = dp(c, 8);
                grid.addView(line, llp);
            }
            final Nv106Sp.It g = genres.get(i);
            FrameLayout tile = new FrameLayout(c);
            GradientDrawable bg = new Nv225Gd();
            bg.setCornerRadius(dp(c, 12));
            bg.setColor(GENRE_COL[i % GENRE_COL.length]);
            tile.setBackground(bg);
            tile.setClipToOutline(true);
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setRotation(18f);
            GradientDrawable ib = new Nv225Gd(); ib.setCornerRadius(dp(c, 8));
            iv.setBackground(ib); iv.setClipToOutline(true);
            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(c, 42), dp(c, 42));
            ilp.gravity = Gravity.END | Gravity.BOTTOM; ilp.rightMargin = -dp(c, 6); ilp.bottomMargin = -dp(c, 5);
            tile.addView(iv, ilp);
            try { NvUtil.image(iv, g.img, dp(c, 42)); } catch (Throwable ignored) {}
            TextView name = new TextView(c);
            name.setText(g.name); name.setTextColor(0xFFFFFFFF); name.setTextSize(13.5f); name.setTypeface(Typeface.DEFAULT_BOLD);
            name.setMaxLines(2); name.setEllipsize(TextUtils.TruncateAt.END);
            name.setShadowLayer(4f, 0f, 1f, 0x66000000);
            FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(-1, -2);
            nlp.leftMargin = dp(c, 10); nlp.topMargin = dp(c, 9); nlp.rightMargin = dp(c, 34);
            tile.addView(name, nlp);
            tile.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openGenre(c, g); } });
            ripple(c, tile);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, dp(c, 84), 1f);
            if (Nv177ThemePure.colOf(i) > 0) tlp.leftMargin = dp(c, 8);
            line.addView(tile, tlp);
        }
        if (line != null) for (int f = 0; f < Nv177ThemePure.fillers(genres.size()); f++) {
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, dp(c, 84), 1f);
            flp.leftMargin = dp(c, 8);
            line.addView(new View(c), flp);
        }
        body.addView(grid);
    }

    /** Genre page: that genre's chart (songs, albums, artists, playlists). */
    static void openGenre(final Context c0, final Nv106Sp.It g) {
        final Context c = NvCtx.activity() != null ? NvCtx.activity() : c0;
        final Dialog d = new Dialog(c, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout root = new FrameLayout(c);
        root.setBackgroundColor(Nv106Sp.dark(c) ? 0xFF0F1115 : 0xFFF7F7F9);
        ScrollView sv = new ScrollView(c);
        final LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(c, 8), 0, dp(c, 120));
        sv.addView(box);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout bar = new LinearLayout(c);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(c, 8), dp(c, 8), dp(c, 16), dp(c, 8));
        TextView back = new TextView(c);
        back.setText("\u2190"); back.setTextSize(24); back.setTextColor(Nv106Sp.fg(c)); back.setGravity(Gravity.CENTER);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        bar.addView(back, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));
        TextView brand = new TextView(c);
        brand.setText(Nv106Sp.brand(c)); brand.setTextColor(Nv106Sp.GREEN); brand.setTextSize(15); brand.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(brand);
        box.addView(bar);
        TextView ti = new TextView(c);
        ti.setText(g.name); ti.setTextColor(Nv106Sp.fg(c)); ti.setTextSize(28); ti.setTypeface(Typeface.DEFAULT_BOLD);
        ti.setPadding(dp(c, 16), dp(c, 4), dp(c, 16), dp(c, 4));
        box.addView(ti);
        final LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        box.addView(body);
        ProgressBar pb = new ProgressBar(c);
        LinearLayout.LayoutParams pblp = new LinearLayout.LayoutParams(-2, -2); pblp.gravity = Gravity.CENTER_HORIZONTAL; pblp.topMargin = dp(c, 24);
        body.addView(pb, pblp);
        d.setContentView(root);
        d.show();
        Nv106Sp.API.execute(new Runnable() { public void run() {
            GenreData gd = null; Nv106Sp.SpErr err = null;
            try { gd = loadGenre(g.id); } catch (Nv106Sp.SpErr e) { err = e; }
            final GenreData G = gd; final Nv106Sp.SpErr E = err;
            Nv106Sp.MAIN.post(new Runnable() { public void run() {
                body.removeAllViews();
                if (G == null) { body.addView(Nv106Sp.msg(c, E == null ? t("sp_fail") : Nv106Sp.errText(E))); return; }
                if (!G.tracks.isEmpty()) {
                    Nv106Sp.It src = new Nv106Sp.It();
                    src.kind = "genre"; src.id = g.id; src.name = g.name;
                    header(c, body, t("br_songs"), null);
                    final TextView status = new TextView(c);
                    status.setTextColor(Nv106Sp.fg2(c)); status.setTextSize(13); status.setPadding(dp(c, 16), 0, dp(c, 16), dp(c, 4));
                    status.setVisibility(View.GONE);
                    LinearLayout tb = new LinearLayout(c);
                    tb.setOrientation(LinearLayout.VERTICAL);
                    final Nv106Sp.ListCtl ctl = new Nv106Sp.ListCtl(c, src, G.tracks, tb, status);
                    TextView play = Nv106Sp.pill(c, t("sp_play_all"), true);
                    play.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { ctl.play(-1); } });
                    LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
                    plp.leftMargin = dp(c, 16); plp.bottomMargin = dp(c, 6);
                    body.addView(play, plp);
                    body.addView(status);
                    for (int i = 0; i < G.tracks.size(); i++) tb.addView(Nv106Sp.row(c, G.tracks, i, ctl));
                    body.addView(tb);
                }
                if (!G.albums.isEmpty()) shelf(c, body, t("br_top_albums"), G.albums, 140, false);
                if (!G.artists.isEmpty()) shelf(c, body, t("br_top_artists"), G.artists, 112, true);
                if (!G.playlists.isEmpty()) shelf(c, body, t("br_top_playlists"), G.playlists, 140, false);
                body.addView(Nv106Sp.attr(c));
            }});
        }});
    }
}
