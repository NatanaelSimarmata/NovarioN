package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.models.MediaMetadataKt;
import com.metrolist.music.ui.component.Material3MenuItemData;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.20 task 4: ⋯ menu on Liked / album / playlist lists.
 * Adds Play next, Filter (genre / mood / year — view only, order kept), Merge playlists, Share link / QR and
 * Pin to top of Beranda (+ phone shortcut). Add to queue, Make poster and Download stay as they were (never twice).
 * No Shuffle Play (the screen already has the shuffle button).
 */
public final class Nv120List {
    private Nv120List() {}

    static final String TAG = "Nv120List";
    public static final String SHARE_HOST = "natanaelsimarmata.github.io";
    public static final String SHARE_BASE = "https://natanaelsimarmata.github.io/p/";

    public interface Cb<T> { void on(T v); }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Nv120.dp(c, v); }

    /** A list: kind pl / liked / album / online / auto. */
    static final class L {
        final String kind, id, title, thumb;
        List<Nv120.Row> rows;               // our own pages
        List<Object> raw;                   // Metrolist menus: Song / SongItem / PlaylistSong / MediaMetadata
        L(String kind, String id, String title, String thumb) { this.kind = kind; this.id = id; this.title = title; this.thumb = thumb; }
        String key() { return kind + ":" + id; }
    }

    // =================================================================== resolve songs (off main thread)
    static List<MediaMetadata> songs(L l) {
        List<MediaMetadata> out = new ArrayList<MediaMetadata>();
        try {
            if (l.rows != null) return Nv120.mds(l.rows);
            if (l.raw != null && !l.raw.isEmpty()) {
                for (Object o : l.raw) { MediaMetadata m = toMd(o); if (m != null) out.add(m); }
                if (!out.isEmpty()) return out;
            }
            if ("album".equals(l.kind) && l.id != null) { List<MediaMetadata> m = Nv120.mds(Nv120.albumRows(l.id)); if (!m.isEmpty()) return m; }
            if (("album".equals(l.kind) || "online".equals(l.kind)) && l.id != null) {
                // vc24: YouTube Music album / playlist not in the local DB -> its track list
                String bid = "online".equals(l.kind) && !l.id.startsWith("VL") ? "VL" + l.id : l.id;
                List<Nv120.Row> rows = new ArrayList<Nv120.Row>();
                try {
                    List<NvYtm.Item> it = NvYtm.tracks(bid);
                    if (it != null) for (NvYtm.Item i : it) {
                        if (i.id == null) continue;
                        Nv120.Row x = new Nv120.Row();
                        x.id = i.id; x.title = i.title == null ? i.id : i.title; x.artist = i.artistName == null ? "" : i.artistName;
                        x.thumb = i.thumb; x.dur = i.duration; x.artistId = i.artistId; x.albumId = i.albumId;
                        rows.add(x);
                    }
                } catch (Throwable t) { Log.w(TAG, "tracks", t); }
                if (!rows.isEmpty()) return Nv120.mds(rows);
            }
            if ("liked".equals(l.kind)) return Nv120.mds(Nv120.likedRows());
            if ("downloaded".equals(l.kind)) return Nv120.mds(Nv120.downloadedRows());
            if ("pl".equals(l.kind) && l.id != null) return Nv120.mds(Nv120.playlistRows(l.id));
        } catch (Throwable t) { Log.w(TAG, "songs", t); }
        return out;
    }

    static MediaMetadata toMd(Object o) {
        try {
            if (o instanceof MediaMetadata) return (MediaMetadata) o;
            if (o instanceof com.metrolist.music.db.entities.PlaylistSong) o = ((com.metrolist.music.db.entities.PlaylistSong) o).song;
            if (o instanceof com.metrolist.music.db.entities.Song) return MediaMetadataKt.toMediaMetadata((com.metrolist.music.db.entities.Song) o);
            if (o instanceof com.metrolist.innertube.models.SongItem) return MediaMetadataKt.toMediaMetadata((com.metrolist.innertube.models.SongItem) o);
        } catch (Throwable ignored) {}
        return null;
    }

    static void withSongs(final Activity a, final L l, final Cb<List<MediaMetadata>> cb) {
        Nv120.IO.execute(new Runnable() { public void run() {
            final List<MediaMetadata> s = songs(l);
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (s.isEmpty()) { NvUtil.toast(t("lm120_empty")); return; }
                cb.on(s);
            }});
        }});
    }

    // =================================================================== our own ⋯ sheet (playlist / Liked pages)
    static void menu(final Activity a, final L l, boolean own) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(0, dp(a, 10), 0, dp(a, 14));
        View handle = new View(a);
        handle.setBackground(Nv120.box(Nv120.alpha(th.fg, 0x55), dp(a, 3), 0, 0));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(a, 40), dp(a, 5)); hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = dp(a, 8);
        c.addView(handle, hl);
        final Dialog[] d = new Dialog[1];
        c.addView(Nv120Pl.row(a, th, "queue", t("lm120_queue"), null, click(d, new Runnable() { public void run() {
            withSongs(a, l, new Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> s) { Nv120.addQueue(s); } }); } })));
        for (View v : extraRows(a, th, l, d)) c.addView(v);
        // 1.22 vc31 task 8: "Buat poster" row removed (Poster now lives in Buat Proyek)
        c.addView(Nv120Pl.row(a, th, "download", t("lm120_dl"), t("lm120_dl_s"), click(d, new Runnable() { public void run() {
            withSongs(a, l, new Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> s) { Nv120.downloadAll(s); } }); } })));
        d[0] = Nv120Pl.sheet(a, th, c);
        d[0].show();
    }

    static View.OnClickListener click(final Dialog[] d, final Runnable r) {
        return new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); r.run(); } };
    }

    /** The task-4 additions (same order in our sheet and in Metrolist's menus). */
    static List<View> extraRows(final Activity a, Nv120.Th th, final L l, final Dialog[] d) {
        List<View> v = new ArrayList<View>();
        v.add(Nv120Pl.row(a, th, "next", t("lm120_next"), t("lm120_next_s"), click(d, new Runnable() { public void run() { act(a, l, 0); } })));
        // vc24 fix 3: Favorit / Unduhan have filter chips above the list -> no Filter row here (nothing twice)
        if (!chipsHere(l)) v.add(Nv120Pl.row(a, th, "filter", t("lm120_filter"), t("lm120_filter_s"), click(d, new Runnable() { public void run() { act(a, l, 1); } })));
        v.add(Nv120Pl.row(a, th, "merge", t("lm120_merge"), t("lm120_merge_s"), click(d, new Runnable() { public void run() { act(a, l, 2); } })));
        v.add(Nv120Pl.row(a, th, "qr", t("lm120_share"), t("lm120_share_s"), click(d, new Runnable() { public void run() { act(a, l, 3); } })));
        if (!"downloaded".equals(l.kind)) v.add(Nv120Pl.row(a, th, "pin", t("lm120_pin"), t("lm120_pin_s"), click(d, new Runnable() { public void run() { act(a, l, 4); } })));
        return v;
    }

    static boolean chipsHere(L l) { return "liked".equals(l.kind) || "downloaded".equals(l.kind); }

    static void act(final Activity a, final L l, int what) {
        switch (what) {
            case 0: withSongs(a, l, new Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> s) { Nv120.playNext(s); } }); break;
            case 1: withSongs(a, l, new Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> s) { filter(a, l, s); } }); break;
            case 2: merge(a, l); break;
            case 3: withSongs(a, l, new Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> s) { share(a, l, s); } }); break;
            case 4: pin(a, l); break;
        }
    }

    // =================================================================== Filter (Deezer genre + year, mood estimated from genre)
    static final class Info { String genre; int year; }
    static final Map<String, Info> INFO = new HashMap<String, Info>();
    static volatile boolean infoLoaded;

    static void loadInfoCache() {
        if (infoLoaded) return;
        infoLoaded = true;
        try {
            String s = NvCtx.prefs().getString("lm120_info", null);
            if (s == null) return;
            JSONObject o = new JSONObject(s);
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) {
                String k = it.next();
                JSONArray v = o.getJSONArray(k);
                Info i = new Info(); i.genre = v.optString(0, null); i.year = v.optInt(1, 0);
                if (i.genre != null && i.genre.length() == 0) i.genre = null;
                synchronized (INFO) { INFO.put(k, i); }
            }
        } catch (Throwable t) { Log.w(TAG, "info cache", t); }
    }

    static void saveInfoCache() {
        try {
            JSONObject o = new JSONObject();
            synchronized (INFO) {
                int n = 0;
                for (Map.Entry<String, Info> e : INFO.entrySet()) {
                    if (++n > 3000) break;
                    o.put(e.getKey(), new JSONArray().put(e.getValue().genre == null ? "" : e.getValue().genre).put(e.getValue().year));
                }
            }
            NvCtx.prefs().edit().putString("lm120_info", o.toString()).apply();
        } catch (Throwable ignored) {}
    }

    static JSONObject getJson(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000); c.setReadTimeout(8000);
            c.setRequestProperty("User-Agent", "NovarioN/1.20");
            if (c.getResponseCode() != 200) return null;
            BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String ln;
            while ((ln = r.readLine()) != null) sb.append(ln);
            r.close();
            return new JSONObject(sb.toString());
        } catch (Throwable t) { return null; }
        finally { if (c != null) c.disconnect(); }
    }

    static final Map<Long, String> GENRE_NAMES = new HashMap<Long, String>();

    /** Deezer (free, no key): search track -> album -> genres + release date. Cached per song id. */
    static Info info(MediaMetadata m) {
        synchronized (INFO) { Info i = INFO.get(m.id); if (i != null) return i; }
        Info i = new Info();
        try {
            String q = (Nv119Menu.artists(m) + " " + m.title).trim();
            JSONObject s = getJson("https://api.deezer.com/search?limit=1&q=" + URLEncoder.encode(q, "UTF-8"));
            JSONArray d = s == null ? null : s.optJSONArray("data");
            if (d != null && d.length() > 0) {
                JSONObject al = d.getJSONObject(0).optJSONObject("album");
                long alId = al == null ? 0 : al.optLong("id");
                if (alId > 0) {
                    JSONObject a = getJson("https://api.deezer.com/album/" + alId);
                    if (a != null) {
                        String rd = a.optString("release_date", "");
                        if (rd.length() >= 4) try { i.year = Integer.parseInt(rd.substring(0, 4)); } catch (Throwable ignored) {}
                        JSONObject g = a.optJSONObject("genres");
                        JSONArray ga = g == null ? null : g.optJSONArray("data");
                        if (ga != null && ga.length() > 0) i.genre = ga.getJSONObject(0).optString("name", null);
                        if (i.genre == null) {
                            long gid = a.optLong("genre_id", 0);
                            if (gid > 0) i.genre = genreName(gid);
                        }
                    }
                }
            }
        } catch (Throwable t) { Log.w(TAG, "deezer", t); }
        if (i.year == 0) {
            try { List<String[]> r = Nv120.q("SELECT year FROM song WHERE id = ?", m.id); if (!r.isEmpty() && r.get(0)[0] != null) i.year = Integer.parseInt(r.get(0)[0]); } catch (Throwable ignored) {}
        }
        synchronized (INFO) { INFO.put(m.id, i); }
        return i;
    }

    static String genreName(long gid) {
        synchronized (GENRE_NAMES) { String n = GENRE_NAMES.get(gid); if (n != null) return n; }
        JSONObject g = getJson("https://api.deezer.com/genre/" + gid);
        String n = g == null ? null : g.optString("name", null);
        if (n != null) synchronized (GENRE_NAMES) { GENRE_NAMES.put(gid, n); }
        return n;
    }

    /** Mood estimated from the Deezer genre (Nova: "Yeah"). */
    static String mood(String genre) {
        if (genre == null) return null;
        String g = genre.toLowerCase(Locale.ROOT);
        if (g.contains("lo-fi") || g.contains("lofi") || g.contains("chill") || g.contains("jazz") || g.contains("ambient") || g.contains("bossa") || g.contains("acoustic") || g.contains("easy")) return "relax";
        if (g.contains("dance") || g.contains("electro") || g.contains("edm") || g.contains("house") || g.contains("techno") || g.contains("rap") || g.contains("hip") || g.contains("reggaeton") || g.contains("latin") || g.contains("dangdut")) return "energy";
        if (g.contains("rock") || g.contains("metal") || g.contains("punk") || g.contains("alternative")) return "fire";
        if (g.contains("r&b") || g.contains("soul") || g.contains("blues") || g.contains("country") || g.contains("folk") || g.contains("singer")) return "mellow";
        if (g.contains("classical") || g.contains("film") || g.contains("soundtrack") || g.contains("opera")) return "calm";
        if (g.contains("pop") || g.contains("k-pop") || g.contains("indie") || g.contains("asian") || g.contains("kids")) return "happy";
        if (g.contains("religi") || g.contains("christian") || g.contains("gospel")) return "calm";
        return "happy";
    }

    static {
        Nv105T.p("md120_relax", "Relaxed", "Santai", "Détente", "Laza", "リラックス", "放鬆");
        Nv105T.p("md120_energy", "Energetic", "Energik", "Énergique", "Energikus", "エネルギッシュ", "活力");
        Nv105T.p("md120_fire", "Intense", "Membara", "Intense", "Intenzív", "激しい", "激昂");
        Nv105T.p("md120_mellow", "Mellow", "Syahdu", "Doux", "Lágy", "しっとり", "柔和");
        Nv105T.p("md120_calm", "Calm", "Tenang", "Calme", "Nyugodt", "穏やか", "平靜");
        Nv105T.p("md120_happy", "Cheerful", "Ceria", "Joyeux", "Vidám", "明るい", "歡樂");
    }
    static final String[] MOODS = {"relax", "energy", "fire", "mellow", "calm", "happy"};

    static void filter(final Activity a, final L l, final List<MediaMetadata> s) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(dp(a, 20), dp(a, 18), dp(a, 20), dp(a, 18));
        c.addView(Nv120.tv(a, t("lm120_filter") + " • " + l.title, 18f, th.fg, true));
        final TextView status = Nv120.tv(a, Nv105T.f("lm120_reading", 0, s.size()), 14f, th.fg2, false);
        status.setPadding(0, dp(a, 10), 0, dp(a, 6));
        c.addView(status);
        final LinearLayout box = Nv120Pl.col(a);
        c.addView(box);
        final Dialog d = Nv120Pl.sheet(a, th, c);
        d.show();
        final boolean[] stop = {false};
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface x) { stop[0] = true; } });
        Nv120.IO.execute(new Runnable() { public void run() {
            loadInfoCache();
            final List<Info> infos = new ArrayList<Info>();
            for (int i = 0; i < s.size() && !stop[0]; i++) {
                infos.add(info(s.get(i)));
                final int n = i + 1;
                if (n % 3 == 0 || n == s.size()) NvUtil.MAIN.post(new Runnable() { public void run() { status.setText(Nv105T.f("lm120_reading", n, s.size())); } });
            }
            saveInfoCache();
            if (stop[0]) return;
            NvUtil.MAIN.post(new Runnable() { public void run() { filterForm(a, th, d, status, box, l, s, infos); } });
        }});
    }

    static void filterForm(final Activity a, final Nv120.Th th, final Dialog d, TextView status, LinearLayout box, final L l,
                           final List<MediaMetadata> s, final List<Info> infos) {
        status.setText(t("lm120_mood_note"));
        Set<String> genres = new LinkedHashSet<String>();
        Set<String> moods = new LinkedHashSet<String>();
        int minY = 9999, maxY = 0;
        for (Info i : infos) {
            if (i.genre != null) { genres.add(i.genre); moods.add(mood(i.genre)); }
            if (i.year > 0) { minY = Math.min(minY, i.year); maxY = Math.max(maxY, i.year); }
        }
        final List<String> gl = new ArrayList<String>(genres);
        final List<String> ml = new ArrayList<String>();
        for (String m : MOODS) if (moods.contains(m)) ml.add(m);
        final String[] selG = {null}, selM = {null};
        final int[] y = {minY == 9999 ? 0 : minY, maxY};
        box.addView(label(a, th, t("lm120_genre")));
        box.addView(chips(a, th, gl, null, selG));
        box.addView(label(a, th, t("lm120_mood")));
        List<String> mLabels = new ArrayList<String>();
        for (String m : ml) mLabels.add(t("md120_" + m));
        box.addView(chips(a, th, mLabels, ml, selM));
        if (y[0] > 0) {
            box.addView(label(a, th, t("lm120_year")));
            final int lo = y[0], hi = y[1];
            LinearLayout yr = new LinearLayout(a);
            yr.setGravity(Gravity.CENTER_VERTICAL);
            final TextView from = Nv120Pl.pill(a, th, t("lm120_from") + " " + lo, false);
            final TextView to = Nv120Pl.pill(a, th, t("lm120_to") + " " + hi, false);
            yr.addView(from);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2); tl.leftMargin = dp(a, 10);
            yr.addView(to, tl);
            box.addView(yr);
            from.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                pickYear(a, lo, y[1], new Cb<Integer>() { public void on(Integer v2) { y[0] = v2; from.setText(t("lm120_from") + " " + v2); } }); } });
            to.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                pickYear(a, y[0], hi, new Cb<Integer>() { public void on(Integer v2) { y[1] = v2; to.setText(t("lm120_to") + " " + v2); } }); } });
        }
        final boolean hasYear = y[0] > 0;
        final int lo0 = y[0], hi0 = y[1];
        TextView go = Nv120Pl.pill(a, th, t("lm120_apply"), true);
        LinearLayout.LayoutParams gl2 = new LinearLayout.LayoutParams(-1, -2); gl2.topMargin = dp(a, 18);
        box.addView(go, gl2);
        go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            List<Nv120.Row> out = new ArrayList<Nv120.Row>();
            for (int i = 0; i < s.size(); i++) {
                Info in = infos.get(i);
                if (selG[0] != null && !selG[0].equals(in.genre)) continue;
                if (selM[0] != null && (in.genre == null || !selM[0].equals(mood(in.genre)))) continue;
                boolean yearSet = hasYear && (y[0] != lo0 || y[1] != hi0);
                if (yearSet && (in.year == 0 || in.year < y[0] || in.year > y[1])) continue;
                out.add(rowOf(s.get(i)));
            }
            Nv120Pl.dismiss(d);
            String sub = Nv105T.f("lm120_filtered", out.size(), s.size());
            Nv120Pl.openRows(a, l.title, sub, out, null, null);
        }});
    }

    static Nv120.Row rowOf(MediaMetadata m) {
        Nv120.Row r = new Nv120.Row();
        r.id = m.id; r.title = m.title; r.artist = Nv119Menu.artists(m); r.thumb = m.thumbnailUrl; r.dur = Math.max(0, m.duration); r.ep = m.isEpisode;
        return r;
    }

    static TextView label(Context c, Nv120.Th th, String s) {
        TextView v = Nv120.tv(c, s, 14f, th.fg, true);
        v.setPadding(0, dp(c, 14), 0, dp(c, 6));
        return v;
    }

    /** Single-select chips (tap again to clear). values == null -> labels are the values. */
    static View chips(final Context c, final Nv120.Th th, final List<String> labels, final List<String> values, final String[] sel) {
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        final LinearLayout row = new LinearLayout(c);
        hs.addView(row);
        final List<TextView> all = new ArrayList<TextView>();
        if (labels.isEmpty()) { row.addView(Nv120.tv(c, t("lm120_unknown"), 14f, th.fg2, false)); return hs; }
        for (int i = 0; i < labels.size(); i++) {
            final String val = values == null ? labels.get(i) : values.get(i);
            final TextView ch = Nv120Pl.pill(c, th, labels.get(i), false);
            ch.setTextSize(14f);
            all.add(ch);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.rightMargin = dp(c, 8);
            row.addView(ch, lp);
            ch.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                sel[0] = val.equals(sel[0]) ? null : val;
                for (int j = 0; j < all.size(); j++) {
                    String vj = values == null ? labels.get(j) : values.get(j);
                    boolean on = vj.equals(sel[0]);
                    all.get(j).setBackground(on ? Nv120.box(th.acc, dp(c, 24), 0, 0) : Nv120.box(th.card2, dp(c, 24), th.line, dp(c, 1)));
                    all.get(j).setTextColor(on ? th.onAcc : th.fg);
                }
            }});
        }
        return hs;
    }

    static void pickYear(Activity a, int lo, int hi, final Cb<Integer> cb) {
        if (hi < lo) hi = lo;
        final String[] ys = new String[hi - lo + 1];
        for (int i = 0; i < ys.length; i++) ys[i] = String.valueOf(lo + i);
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(0, dp(a, 10), 0, dp(a, 10));
        final Dialog[] d = new Dialog[1];
        for (final String y : ys) {
            TextView v = Nv120.tv(a, y, 17f, th.fg, false);
            v.setPadding(dp(a, 24), dp(a, 12), dp(a, 24), dp(a, 12));
            v.setBackground(Nv120Pl.ripple(a));
            v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { Nv120Pl.dismiss(d[0]); cb.on(Integer.parseInt(y)); } });
            c.addView(v);
        }
        d[0] = Nv120Pl.sheet(a, th, c);
        d[0].show();
    }

    // =================================================================== Merge
    static void merge(final Activity a, final L l) {
        Nv120.IO.execute(new Runnable() { public void run() {
            final List<Nv120.Pl> pls = Nv120.playlists(true);
            final int likedN = Nv120.likedRows().size();   // 205
            NvUtil.MAIN.post(new Runnable() { public void run() { mergeSheet(a, l, pls, likedN); } });
        }});
    }

    static void mergeSheet(final Activity a, final L l, final List<Nv120.Pl> pls, final int likedN) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(0, dp(a, 12), 0, dp(a, 14));
        TextView h = Nv120.one(a, t("lm120_m_into"), 17f, th.fg, true);
        h.setPadding(dp(a, 20), dp(a, 4), dp(a, 20), dp(a, 6));
        c.addView(h);
        final Dialog[] d = new Dialog[1];
        // 205 (Nova 14:32): Favorit/Disukai is a merge target too, not only playlists.
        // likeAll skips songs already liked (no duplicates) and toasts how many were added.
        if (!"liked".equals(l.kind)) {
            c.addView(Nv120Pl.row(a, th, "heart", Nv105T.t("pl120_liked") + " (Favorit)", Nv105T.f("pl120_n", likedN),
                    click(d, new Runnable() { public void run() {
                        withSongs(a, l, new Cb<List<MediaMetadata>>() { public void on(final List<MediaMetadata> s) {
                            Nv146FxSave.likeAll(s);
                        }});
                    }})));
        }
        for (final Nv120.Pl p : pls) {
            if ("pl".equals(l.kind) && p.id.equals(l.id)) continue;
            c.addView(Nv120Pl.row(a, th, "addpl", p.name, Nv105T.f("pl120_n", p.count), click(d, new Runnable() { public void run() {
                withSongs(a, l, new Cb<List<MediaMetadata>>() { public void on(final List<MediaMetadata> s) {
                    Nv120.IO.execute(new Runnable() { public void run() { int n = Nv120.addAll(p.id, s); NvUtil.toast(Nv105T.f("lm120_m_done", n, p.name)); } });
                }});
            }})));
        }
        c.addView(Nv120Pl.row(a, th, "plus", t("pl120_new"), null, click(d, new Runnable() { public void run() {
            Nv120Pl.ask(a, t("pl120_new"), t("pl120_name"), l.title, t("pm119_create"), new Cb<String>() { public void on(final String name) {
                withSongs(a, l, new Cb<List<MediaMetadata>>() { public void on(final List<MediaMetadata> s) {
                    Nv120.IO.execute(new Runnable() { public void run() {
                        String id = Nv120.create(name); int n = id == null ? 0 : Nv120.addAll(id, s);
                        NvUtil.toast(Nv105T.f("lm120_m_done", n, name));
                    }});
                }});
            }});
        }})));
        if (pls.size() >= 2) c.addView(Nv120Pl.row(a, th, "merge", t("lm120_m_two"), null, click(d, new Runnable() { public void run() { mergeTwo(a, pls); } })));
        d[0] = Nv120Pl.sheet(a, th, c);
        d[0].show();
    }

    static void mergeTwo(final Activity a, final List<Nv120.Pl> pls) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(0, dp(a, 12), 0, dp(a, 14));
        TextView h = Nv120.one(a, t("lm120_m_pick2"), 17f, th.fg, true);
        h.setPadding(dp(a, 20), dp(a, 4), dp(a, 20), dp(a, 6));
        c.addView(h);
        final List<Nv120.Pl> sel = new ArrayList<Nv120.Pl>();
        final Dialog[] d = new Dialog[1];
        for (final Nv120.Pl p : pls) {
            final View r = Nv120Pl.row(a, th, "note", p.name, Nv105T.f("pl120_n", p.count), null);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (sel.contains(p)) { sel.remove(p); r.setBackground(Nv120Pl.ripple(a)); }
                else if (sel.size() < 2) { sel.add(p); r.setBackgroundColor(th.card2); }
                if (sel.size() == 2) {
                    Nv120Pl.dismiss(d[0]);
                    final Nv120.Pl x = sel.get(0), y = sel.get(1);
                    Nv120Pl.ask(a, t("pl120_new"), t("pl120_name"), x.name + " + " + y.name, t("pm119_create"), new Cb<String>() { public void on(final String name) {
                        Nv120.IO.execute(new Runnable() { public void run() {
                            List<MediaMetadata> s = Nv120.mds(Nv120.playlistRows(x.id));
                            s.addAll(Nv120.mds(Nv120.playlistRows(y.id)));
                            String id = Nv120.create(name); int n = id == null ? 0 : Nv120.addAll(id, s);
                            NvUtil.toast(Nv105T.f("lm120_m_done", n, name));
                        }});
                    }});
                }
            }});
            c.addView(r);
        }
        d[0] = Nv120Pl.sheet(a, th, c);
        d[0].show();
    }

    // =================================================================== Share link / QR
    /** Firestore shares/{auto id}; on failure the link carries the song ids inline. */
    static void share(final Activity a, final L l, final List<MediaMetadata> s) {
        NvUtil.toast(t("lm120_wait"));
        Nv120.IO.execute(new Runnable() { public void run() {
            String link = null;
            try {
                JSONArray vals = new JSONArray();
                for (int i = 0; i < s.size() && i < 500; i++) vals.put(Nv112Friends.sv(s.get(i).id));
                String uid = null;
                try { uid = NvFb.auth(); } catch (Throwable ignored) {}
                JSONObject f = new JSONObject()
                        .put("title", Nv112Friends.sv(l.title == null ? "NovarioN" : l.title.length() > 120 ? l.title.substring(0, 120) : l.title))
                        .put("ids", new JSONObject().put("arrayValue", new JSONObject().put("values", vals)))
                        .put("by", Nv112Friends.sv(uid))
                        .put("created", Nv112Friends.tv(System.currentTimeMillis()));
                JSONObject r = Nv112Friends.call("POST", NvFb.FS + "/shares", new JSONObject().put("fields", f));
                String name = r == null ? null : r.optString("name", null);
                if (name != null && Nv112Friends.code(r) == 200 && name.lastIndexOf('/') > 0) link = SHARE_BASE + "?id=" + name.substring(name.lastIndexOf('/') + 1);
            } catch (Throwable t) { Log.w(TAG, "share fs", t); }
            if (link == null) {
                StringBuilder ids = new StringBuilder();
                for (int i = 0; i < s.size() && i < 100; i++) { if (i > 0) ids.append('.'); ids.append(s.get(i).id); }
                try { link = SHARE_BASE + "?t=" + URLEncoder.encode(l.title == null ? "" : l.title, "UTF-8") + "&s=" + ids; } catch (Throwable t) { link = SHARE_BASE + "?s=" + ids; }
            }
            final String url = link;
            NvUtil.MAIN.post(new Runnable() { public void run() { shareSheet(a, l, url); } });
        }});
    }

    static void shareSheet(final Activity a, final L l, final String url) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(dp(a, 20), dp(a, 18), dp(a, 20), dp(a, 18));
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(Nv120.one(a, l.title, 18f, th.fg, true));
        final boolean[][] m = Nv112Qr.encode(url);
        if (m != null) {
            // QR stays black on a white tile (scannable); the frame around it follows the theme
            FrameLayout frame = new FrameLayout(a);
            frame.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
            frame.setBackground(Nv120.box(th.card2, dp(a, 22), th.line, dp(a, 1)));
            ImageView iv = new ImageView(a);
            iv.setImageBitmap(qr(m, 8));
            iv.setBackground(Nv120.box(0xFFFFFFFF, dp(a, 12), 0, 0));
            iv.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
            frame.addView(iv, new FrameLayout.LayoutParams(dp(a, 220), dp(a, 220)));
            LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(-2, -2); fl.topMargin = dp(a, 14);
            c.addView(frame, fl);
            TextView sc = Nv120.tv(a, t("lm120_scan"), 13.5f, th.fg2, false);
            sc.setPadding(0, dp(a, 8), 0, 0);
            c.addView(sc);
        }
        TextView u = Nv120.tv(a, url, 12.5f, th.fg2, false);
        u.setMaxLines(2); u.setEllipsize(android.text.TextUtils.TruncateAt.END);
        u.setPadding(0, dp(a, 10), 0, 0);
        c.addView(u);
        LinearLayout b = new LinearLayout(a);
        b.setGravity(Gravity.CENTER);
        final Dialog[] d = new Dialog[1];
        TextView copy = Nv120Pl.pill(a, th, t("lm120_copy"), false), send = Nv120Pl.pill(a, th, t("lm120_send"), true);
        b.addView(copy);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2); sl.leftMargin = dp(a, 10);
        b.addView(send, sl);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2); bl.topMargin = dp(a, 16);
        c.addView(b, bl);
        copy.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try { ((ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("NovarioN", url)); } catch (Throwable ignored) {}
            NvUtil.toast(t("lm120_link"));
        }});
        send.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, (l.title == null ? "" : l.title + "\n") + url);
                a.startActivity(Intent.createChooser(i, l.title));
            } catch (Throwable ignored) {}
        }});
        d[0] = Nv120Pl.sheet(a, th, c);
        d[0].show();
    }

    static Bitmap qr(boolean[][] m, int scale) {
        int n = m.length, q = 2, size = (n + q * 2) * scale;
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFFFFFFFF);
        Paint p = new Paint();
        p.setColor(0xFF000000);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) if (m[y][x])
            c.drawRect((x + q) * scale, (y + q) * scale, (x + q + 1) * scale, (y + q + 1) * scale, p);
        return b;
    }

    /** https://natanaelsimarmata.github.io/p/?id=… or ?s=… (verified app link). true = handled. */
    public static boolean openLink(final Activity a, Uri u) {
        try {
            if (u == null || u.getHost() == null || !SHARE_HOST.equalsIgnoreCase(u.getHost())) return false;
            String path = u.getPath() == null ? "" : u.getPath();
            if (!(path.equals("/p") || path.startsWith("/p/"))) return false;
            final String tpl = u.getQueryParameter("tpl");   // 1.22 vc35 task 5A: shared Template
            if (tpl != null) return true;   // 1.00 vc37: shared-template links removed -> app just opens
            final String id = u.getQueryParameter("id"), inline = u.getQueryParameter("s"), title0 = u.getQueryParameter("t");
            final String local = u.getQueryParameter("l");
            if (local != null) { openLocal(a, local); return true; }
            NvUtil.toast(t("lm120_wait"));
            Nv120.IO.execute(new Runnable() { public void run() {
                String title = title0;
                List<String> ids = new ArrayList<String>();
                if (inline != null) for (String s : inline.split("\\.")) if (s.matches("[A-Za-z0-9_-]{11}")) ids.add(s);
                if (ids.isEmpty() && id != null && id.matches("[A-Za-z0-9]{1,40}")) {
                    try {
                        JSONObject r = Nv112Friends.call("GET", NvFb.FS + "/shares/" + id, null);
                        JSONObject f = r == null ? null : r.optJSONObject("fields");
                        if (f != null) {
                            JSONObject tt = f.optJSONObject("title");
                            if (tt != null) title = tt.optString("stringValue", title);
                            JSONObject av = f.optJSONObject("ids");
                            JSONArray vs = av == null || av.optJSONObject("arrayValue") == null ? null : av.optJSONObject("arrayValue").optJSONArray("values");
                            if (vs != null) for (int i = 0; i < vs.length(); i++) {
                                String s = vs.getJSONObject(i).optString("stringValue", "");
                                if (s.matches("[A-Za-z0-9_-]{11}")) ids.add(s);
                            }
                        }
                    } catch (Throwable t) { Log.w(TAG, "open share", t); }
                }
                if (ids.isEmpty()) { NvUtil.toast(t("lm120_bad")); return; }
                final List<Nv120.Row> rows = new ArrayList<Nv120.Row>();
                for (String s : ids) rows.add(resolve(s));
                final String tl = title == null || title.length() == 0 ? t("lm120_open") : title;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    final List<Nv120.Row> r2 = rows;
                    Nv120Pl.openRows(a, tl, Nv105T.f("lm120_open_s", r2.size()), r2, new Runnable() { public void run() {
                        Nv120.IO.execute(new Runnable() { public void run() {
                            final List<MediaMetadata> mds = Nv120.mds(r2);
                            NvUtil.MAIN.post(new Runnable() { public void run() { Nv120Pl.pickTarget(a, tl, mds); } });
                        }});
                    }}, t("lm120_save"));
                }});
            }});
            return true;
        } catch (Throwable t) { Log.w(TAG, "link", t); return false; }
    }

    /** Song id -> row: from the local DB, else YouTube Music search by id. */
    static Nv120.Row resolve(String id) {
        List<String[]> r = Nv120.q("SELECT " + Nv120.ROW_COLS + " FROM song s WHERE s.id = ?", id);
        if (!r.isEmpty()) return Nv120.row(r.get(0), 0);
        Nv120.Row x = new Nv120.Row();
        x.id = id; x.title = id; x.artist = "";
        try {
            List<NvYtm.Item> it = NvYtm.searchSongs(id);
            for (NvYtm.Item i : it) if (id.equals(i.id)) { x.title = i.title; x.artist = i.artistName == null ? "" : i.artistName; x.thumb = i.thumb; x.dur = i.duration; x.artistId = i.artistId; x.albumId = i.albumId; break; }
        } catch (Throwable ignored) {}
        if (x.thumb == null) x.thumb = "https://i.ytimg.com/vi/" + id + "/hqdefault.jpg";
        return x;
    }

    // =================================================================== Pin to top of Beranda (speed dial) + home-screen shortcut
    static void pin(final Activity a, final L l) {
        Nv120.IO.execute(new Runnable() { public void run() {
            final String sid = pinId(l);
            final boolean was = Nv120.isPinned(sid);
            if (was) { Nv120.unpin(sid); NvUtil.toast(t("lm120_unpin")); return; }
            String type = "album".equals(l.kind) ? "ALBUM" : "PLAYLIST";
            String thumb = l.thumb;
            if (thumb == null && "pl".equals(l.kind)) { Nv120.Pl p = Nv120.playlist(l.id); if (p != null) thumb = p.thumb; }
            if (thumb == null && "liked".equals(l.kind)) thumb = Nv120Pl.likedCoverUrl(a.getApplicationContext());   // 1.22b task 8
            Nv120.pin(sid, l.title, null, thumb, type, "album".equals(l.kind) ? l.id : null, "album".equals(l.kind) ? l.title : null);
            NvUtil.toast(t("lm120_pinned"));
            final String th2 = thumb;
            NvUtil.MAIN.post(new Runnable() { public void run() { shortcut(a, l, th2); } });
        }});
    }

    static String pinId(L l) {
        if ("liked".equals(l.kind)) return Nv120Pl.LIKED;
        return l.id;
    }

    static void shortcut(final Activity a, final L l, final String thumb) {
        try {
            final ShortcutManager sm = a.getSystemService(ShortcutManager.class);
            if (sm == null || !sm.isRequestPinShortcutSupported()) return;
            final String local = l.kind + ":" + l.id;
            final Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(SHARE_BASE + "?l=" + Uri.encode(local)));
            i.setPackage(a.getPackageName());
            i.setClassName(a.getPackageName(), a.getClass().getName());
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            Nv120.IO.execute(new Runnable() { public void run() {
                Bitmap ic = null;
                try { ic = iconBitmap(a, thumb); } catch (Throwable ignored) {}
                final Bitmap icon = ic;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    try {
                        ShortcutInfo.Builder b = new ShortcutInfo.Builder(a, "nv120_" + Integer.toHexString(local.hashCode()))
                                .setShortLabel(l.title == null || l.title.length() == 0 ? "NovarioN" : (l.title.length() > 24 ? l.title.substring(0, 24) : l.title))
                                .setLongLabel(l.title == null ? "NovarioN" : l.title)
                                .setIntent(i);
                        if (icon != null) b.setIcon(Icon.createWithAdaptiveBitmap(icon));
                        else b.setIcon(Icon.createWithResource(a, a.getApplicationInfo().icon));
                        sm.requestPinShortcut(b.build(), null);
                    } catch (Throwable t) { Log.w(TAG, "shortcut", t); }
                }});
            }});
        } catch (Throwable t) { Log.w(TAG, "shortcut", t); }
    }

    static Bitmap iconBitmap(Context c, String url) throws Exception {
        if (url == null) return null;
        Bitmap src = null;
        if (url.startsWith("file://")) {
            String p = Uri.parse(url).getPath();
            src = android.graphics.BitmapFactory.decodeFile(p);
        } else {
            java.io.InputStream in = new URL(url).openStream();
            try { src = android.graphics.BitmapFactory.decodeStream(in); } finally { in.close(); }
        }
        if (src == null) return null;
        // adaptive icon: 108 dp canvas, content in the inner 72 dp
        int s = 432;
        Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        int side = Math.min(src.getWidth(), src.getHeight());
        android.graphics.Rect from = new android.graphics.Rect((src.getWidth() - side) / 2, (src.getHeight() - side) / 2, (src.getWidth() + side) / 2, (src.getHeight() + side) / 2);
        cv.drawBitmap(src, from, new android.graphics.Rect(0, 0, s, s), new Paint(Paint.FILTER_BITMAP_FLAG));
        return out;
    }

    /** Shortcut target: kind:id. */
    static void openLocal(Activity a, String local) {
        int c = local.indexOf(':');
        String kind = c > 0 ? local.substring(0, c) : local, id = c > 0 ? local.substring(c + 1) : null;
        if ("liked".equals(kind)) Nv120Pl.openLiked(a);
        else if ("pl".equals(kind) && id != null) Nv120Pl.openPlaylist(a, id);
        else if ("album".equals(kind) && id != null) Nv119Menu.nav("album/" + id);
        else if ("online".equals(kind) && id != null) Nv119Menu.nav("online_playlist/" + id);
    }

    // =================================================================== Metrolist menus: context hooks + extra rows
    static volatile L CUR;
    static volatile long CUR_AT;
    static volatile boolean PENDING;

    static void note(L l) {
        L old = CUR;
        if (old != null && old.key().equals(l.key())) { if (l.raw != null) old.raw = l.raw; }
        else CUR = l;
        CUR_AT = System.currentTimeMillis();
        PENDING = true;
    }

    /** AutoPlaylistMenu(…, List<Song> songs, String title, …) — Liked / Downloaded / … */
    public static void ctxAuto(List songs, String title, Function0 dm) {
        DISMISS = dm;
        try { L l = new L("auto", title, title, null); l.raw = songs == null ? null : new ArrayList<Object>(songs); note(l); } catch (Throwable ignored) {}
    }
    /** LocalPlaylistMenu(Playlist, List songs, …) */
    public static void ctxLocal(Object pl, List songs, Function0 dm) {
        DISMISS = dm;
        try {
            com.metrolist.music.db.entities.Playlist p = (com.metrolist.music.db.entities.Playlist) pl;
            L l = new L("pl", p.playlist.id, p.playlist.name, p.playlist.thumbnailUrl);
            l.raw = songs == null ? null : new ArrayList<Object>(songs);
            note(l);
        } catch (Throwable ignored) {}
    }
    /** AlbumMenu(Album, …) */
    public static void ctxAlbum(Object al, Function0 dm) {
        DISMISS = dm;
        try { com.metrolist.music.db.entities.Album x = (com.metrolist.music.db.entities.Album) al; note(new L("album", x.album.id, x.album.title, x.album.thumbnailUrl)); } catch (Throwable ignored) {}
    }
    /** YouTubeAlbumMenu(AlbumItem, …) */
    public static void ctxYtAlbum(Object al, Function0 dm) {
        DISMISS = dm;
        try { com.metrolist.innertube.models.AlbumItem x = (com.metrolist.innertube.models.AlbumItem) al; note(new L("album", x.browseId, x.title, x.thumbnail)); } catch (Throwable ignored) {}
    }
    /** YouTubePlaylistMenu(PlaylistItem, List songs, …) */
    public static void ctxYtPl(Object pl, List songs, Function0 dm) {
        DISMISS = dm;
        try {
            com.metrolist.innertube.models.PlaylistItem x = (com.metrolist.innertube.models.PlaylistItem) pl;
            L l = new L("online", x.id, x.title, x.thumbnail);
            l.raw = songs == null ? null : new ArrayList<Object>(songs);
            note(l);
        } catch (Throwable ignored) {}
    }

    static final Map<String, List<Object>> ROWS = new HashMap<String, List<Object>>();

    /** From MenuKt.Material3MenuGroup (after Nv119Ui.menuFilter): the first group of a list menu gets the task-4 rows. */
    static List inject(List in) {
        try {
            L l = CUR;
            if (!PENDING || l == null || System.currentTimeMillis() - CUR_AT > 3000 || in == null) return in;
            PENDING = false;
            for (Object o : in) if (o instanceof Material3MenuItemData && ((Material3MenuItemData) o).title instanceof Lbl) return in;
            List<Object> extra;
            synchronized (ROWS) {
                extra = ROWS.get(l.key());
                if (extra == null) { extra = items(l); ROWS.clear(); ROWS.put(l.key(), extra); }
            }
            ArrayList out = new ArrayList(in);
            int at = Math.min(1, out.size()); // after "Add to queue" / the first row
            out.addAll(at, extra);
            return out;
        } catch (Throwable t) { Log.w(TAG, "inject", t); return in; }
    }

    static List<Object> items(final L l) {
        List<Object> out = new ArrayList<Object>();
        String[][] r = {{"next", "lm120_next", "lm120_next_s"}, {"filter", "lm120_filter", "lm120_filter_s"}, {"merge", "lm120_merge", "lm120_merge_s"},
                {"qr", "lm120_share", "lm120_share_s"}, {"pin", "lm120_pin", "lm120_pin_s"}};
        for (int i = 0; i < r.length; i++) {
            final int what = i;
            Function0 click = new Function0() { public Object invoke() {
                final Activity a = NvCtx.activity();
                if (a != null) {
                    closeMenu();
                    NvUtil.MAIN.postDelayed(new Runnable() { public void run() { act(a, l, what); } }, 120);
                }
                return Unit.INSTANCE;
            }};
            out.add(new Material3MenuItemData(new IcoLbl(r[i][0]), new Lbl(t(r[i][1]), 16f, false), new Lbl(t(r[i][2]), 13.5f, true), click, null, null, 48));
        }
        return out;
    }

    /** Closes Metrolist's menu sheet (MenuState.dismiss) when known. */
    static volatile Function0 DISMISS;
    static void closeMenu() { try { Function0 f = DISMISS; if (f != null) f.invoke(); } catch (Throwable ignored) {} }

    static int menuFg(boolean sub) {
        try {
            androidx.compose.material3.ColorScheme cs = Nv111.cs();
            if (cs != null) return Nv111.argb(sub ? cs.onSurfaceVariant : cs.onSurface) | 0xFF000000;
        } catch (Throwable ignored) {}
        return sub ? 0xFF4A4D55 : 0xFF14161A;
    }

    /** Composable text slot implemented as an AndroidView (TextView) — no Compose compiler needed. */
    static final class Lbl implements Function2 {
        final String s; final float sp; final boolean sub;
        Lbl(String s, float sp, boolean sub) { this.s = s; this.sp = sp; this.sub = sub; }
        final Function1 factory = new Function1() { public Object invoke(Object c) {
            TextView v = new TextView((Context) c);
            v.setText(s); v.setTextSize(sp); v.setTextColor(menuFg(sub));
            v.setSingleLine(!sub ? true : false); v.setMaxLines(2);
            return v;
        }};
        final Function1 update = new Function1() { public Object invoke(Object v) { try { ((TextView) v).setTextColor(menuFg(sub)); } catch (Throwable ignored) {} return Unit.INSTANCE; } };
        public Object invoke(Object composer, Object changed) {
            AndroidView_androidKt.AndroidView(factory, androidx.compose.ui.Modifier$Companion.$$INSTANCE, update, (androidx.compose.runtime.Composer) composer, 0, 0);
            return Unit.INSTANCE;
        }
    }

    static final class IcoLbl implements Function2 {
        final String k;
        IcoLbl(String k) { this.k = k; }
        final Function1 factory = new Function1() { public Object invoke(Object c) {
            Context cx = (Context) c;
            Nv120.Ico v = new Nv120.Ico(cx, k, menuFg(false));
            v.setLayoutParams(new android.view.ViewGroup.LayoutParams(Nv120.dp(cx, 24), Nv120.dp(cx, 24)));
            v.setMinimumWidth(Nv120.dp(cx, 24)); v.setMinimumHeight(Nv120.dp(cx, 24));
            return v;
        }};
        final Function1 update = new Function1() { public Object invoke(Object v) { return Unit.INSTANCE; } };
        public Object invoke(Object composer, Object changed) {
            AndroidView_androidKt.AndroidView(factory, androidx.compose.ui.Modifier$Companion.$$INSTANCE, update, (androidx.compose.runtime.Composer) composer, 0, 0);
            return Unit.INSTANCE;
        }
    }
}
