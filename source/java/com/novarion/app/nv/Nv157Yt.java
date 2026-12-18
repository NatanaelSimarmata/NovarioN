package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;
import com.novarion.app.nv.Nv140Yt.*;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;


public final class Nv157Yt {
    private Nv157Yt() {}

    static final String TAG = "NvYt157";

    static {
        Nv105T.p("yt157_trend", "Trending", "Sedang tren", "Tendances", "Felkapott", "急上昇", "發燒影片");
        Nv105T.p("yt157_pop", "Popular music", "Musik populer", "Musique populaire", "Népszerű zene", "人気の音楽", "熱門音樂");
        Nv105T.p("yt157_news", "News", "Berita", "Actualités", "Hírek", "ニュース", "新聞");
        Nv105T.p("yt157_sports", "Sports", "Olahraga", "Sport", "Sport", "スポーツ", "體育");
        Nv105T.p("yt157_for", "Content for %s · change it in Settings › Content country", "Konten untuk %s · ubah di Pengaturan › Negara konten",
                "Contenu pour : %s · modifiable dans Paramètres › Pays du contenu", "Tartalom: %s · módosítás: Beállítások › Tartalom országa",
                "%s 向けのコンテンツ · 設定 › コンテンツの国 で変更", "%s 的內容 · 可在「設定 › 內容國家/地區」變更");
        Nv105T.p("yt157_pull", "Release to refresh", "Lepaskan untuk memuat ulang", "Relâchez pour actualiser", "Engedd el a frissítéshez",
                "指を離して更新", "放開即可重新整理");
    }

    static String t(String k) { return Nv105T.t(k); }


    static volatile String cGl, cHl; static volatile long cAt;


    public static String gl() {
        long now = System.currentTimeMillis();
        String g = cGl;
        if (g != null && now - cAt < 3000) return g;
        String pref = null, dev = null, app = null, fb = null;
        try { pref = Nv105Home.prefCountry(); } catch (Throwable ignored) {}
        if (!Nv157YtPure.cc(pref)) {
            dev = deviceCountry();
            if (!Nv157YtPure.cc(dev)) {
                try { app = Nv105Home.innertubeGl(); } catch (Throwable ignored) {}
                try { fb = NvCtx.gl(); } catch (Throwable ignored) {}
            }
        }
        g = Nv157YtPure.country(pref, dev, app, fb);
        if (!g.equals(cGl)) Log.i(TAG, "youtube content country = " + g + (Nv157YtPure.cc(pref) ? " (setting)" : " (system default)"));
        cGl = g; cAt = now;
        return g;
    }


    public static String hl() {
        String h = cHl;
        if (h != null && System.currentTimeMillis() - cAt < 3000) return h;
        String a = null;
        try { a = NvCtx.hl(); } catch (Throwable ignored) {}
        cHl = h = Nv157YtPure.hl(a);
        return h;
    }


    static String deviceCountry() {
        try {
            android.content.res.Configuration cf = android.content.res.Resources.getSystem().getConfiguration();
            if (android.os.Build.VERSION.SDK_INT >= 24) { if (!cf.getLocales().isEmpty()) return cf.getLocales().get(0).getCountry(); }
            else return cf.locale.getCountry();
        } catch (Throwable ignored) {}
        try { return Locale.getDefault().getCountry(); } catch (Throwable t) { return null; }
    }


    public static void apply() {
        try {
            String g = gl(), h = hl();
            Nv140CoreHttp.GL = g; Nv140CoreHttp.HL = h;
            Nv140DlNet.gl = g; Nv140DlNet.hl = h;
            TimeZone tz = TimeZone.getDefault();
            Nv140CoreHttp.UTC_MIN = Nv157YtPure.utcMin(tz.getOffset(System.currentTimeMillis()));
            Nv140CoreHttp.TZ = tz.getID();
        } catch (Throwable t) { Log.w(TAG, "apply", t); }
    }


    static volatile String lastHomeKey;

    static String key() { return gl() + "|" + hl(); }


    static void loaded() { try { lastHomeKey = key(); } catch (Throwable ignored) {} }


    public static boolean changed() {
        String k = lastHomeKey;
        if (k == null) return false;
        try { cAt = 0; return !k.equals(key()); } catch (Throwable t) { return false; }
    }


    static final class Plan {
        int gen; String gl, hl; List<Nv157YtPure.Sec> secs; final Set<String> seen = new HashSet<String>();
    }
    static volatile Plan PLAN;
    static int GEN;

    public static boolean mine(String cont) { return Nv157YtPure.mine(cont); }


    static Page<Video> fill(Context c, Page<Video> home) {
        try {
            String gl = gl(), hl = hl();
            Plan pl = new Plan();
            synchronized (Nv157Yt.class) { pl.gen = ++GEN; }
            pl.gl = gl; pl.hl = hl;
            String[] ch = new String[4];
            try {
                JSONObject body = new JSONObject().put("browseId", "FEmusic_charts")
                        .put("formData", new JSONObject().put("selectedValues", new JSONArray().put(gl)));
                ch = Nv157YtPure.charts(NvYtm.call("browse", body, gl, hl));
            } catch (Throwable t) { Log.w(TAG, "charts", t); }
            JSONObject guide = null;
            try { Nv140YtApi.Call g = Nv140YtApi.call(c, "guide", new JSONObject(), false); guide = g.j; } catch (Throwable t) { Log.w(TAG, "guide", t); }
            pl.secs = Nv157YtPure.plan(ch, Nv157YtPure.dests(guide, t("yt157_news"), t("yt157_sports")), t("yt157_trend"), t("yt157_pop"));
            PLAN = pl;
            Log.i(TAG, "filler gl=" + gl + " sections=" + pl.secs);

            Page<Video> out = new Page<Video>();
            out.chips = home.chips; out.chipConts = home.chipConts;
            if (home.note != null) {
                String[] n = Nv157YtPure.splitNote(home.note);
                Video h = Nv157YtPure.head("note", n[0], n[1]);
                h.views = Nv105T.f("yt157_for", countryName(gl));
                out.items.add(h);
            }
            int idx = 0, videos = 0;
            while (idx < pl.secs.size() && videos < Nv157YtPure.FIRST_MIN) videos += section(c, pl, idx++, out.items);
            out.cont = idx < pl.secs.size() ? Nv157YtPure.token(pl.gen, idx) : null;
            if (videos == 0 && home.note == null) return home;
            return out;
        } catch (Throwable t) { Log.w(TAG, "fill", t); return home; }
    }


    static Res<Page<Video>> more(Context c, String cont) {
        Page<Video> out = new Page<Video>();
        try {
            int[] gi = Nv157YtPure.parse(cont);
            Plan pl = PLAN;
            if (gi == null || pl == null || pl.gen != gi[0]) return Res.ok(out);
            int idx = gi[1], videos = 0;
            while (idx < pl.secs.size() && videos == 0) videos += section(c, pl, idx++, out.items);
            out.cont = idx < pl.secs.size() ? Nv157YtPure.token(pl.gen, idx) : null;
        } catch (Throwable t) { Log.w(TAG, "more", t); }
        return Res.ok(out);
    }


    static int section(Context c, Plan pl, int idx, List<Video> out) {
        Nv157YtPure.Sec s = pl.secs.get(idx);
        try {
            Nv140YtApi.Call k = Nv140YtApi.call(c, "browse", Nv140YtApi.browseBody(s.browseId, null, null), false);
            if (k.j == null) { Log.w(TAG, "section " + s.browseId + " " + k.code); return 0; }
            boolean chart = s.kind != Nv157YtPure.K_DEST;
            List<Video> v = Nv157YtPure.pick(k.j, chart ? Nv157YtPure.MAX_LONG_CHART : Nv157YtPure.MAX_LONG_DEST, Nv157YtPure.MAX_SHORTS, pl.seen);
            if (v.isEmpty()) return 0;
            out.add(Nv157YtPure.head(chart ? "chart" : "dest", Nv157YtPure.secTitle(s, k.j), s.sub));
            out.addAll(v);
            return v.size();
        } catch (Throwable t) { Log.w(TAG, "section " + s.browseId, t); return 0; }
    }


    static String countryName(String gl) {
        try {
            String l = NvCtx.lang();
            Locale ui = l == null ? Locale.getDefault() : (l.startsWith("zh") ? Locale.TRADITIONAL_CHINESE : new Locale(l));
            String n = new Locale("", gl).getDisplayCountry(ui);
            return n == null || n.length() == 0 ? gl : n;
        } catch (Throwable t) { return gl; }
    }
}
