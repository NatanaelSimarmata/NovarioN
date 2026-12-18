package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.util.Log;
import android.util.LruCache;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;

import com.metrolist.music.ui.screens.search.SearchDiscoveryKt;
import com.novarion.app.ytl.NvGenre;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import kotlin.Unit;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.09 vc46 worker "ex" (task 9): Jelajahi "Mood & aktivitas" tiles and the genre chips ("Semua Musik")
 * become Spotify-style picture cards (Nv146ExGrid / Nv146ExCard).
 *  - moods(): hook at the start of NvDiscoverView.fillMoods (patch146_ex.py). Replaces the 3-row horizontal chip strip
 *    with a 3-column grid placed in the same section (r22 task 12: back to 3, was 2) (the old HorizontalScrollView is hidden, not duplicated).
 *    Tap = NvDiscoverView.openMood(item) — the same mood sheet as before.
 *  - genres(): replaces the SearchDiscoveryContent "Browse all" Section (genre chips) with one AndroidView.
 *    Tap = the same callback as the old chip: onSearch(NvGenre.query(label, query)).
 *  - moodTitle(): hook at the start of NvDiscoverView.moodTitle -> Nova's Indonesian mood names everywhere
 *    (cards + mood sheet title + "Putar" queue title). null = unknown mood -> old logic.
 * Covers = first playlist the category returns from YouTube Music (mood browse page, else playlist search; genres:
 * playlist search of the genre query). Lazy (visible cards only), max 2 lookups + 2 image downloads in parallel,
 * cached: cover url in SharedPreferences "nv146ex" (3 days; failures retried after 2 min), image file in
 * cache/nv146ex, bitmaps (RGB_565) in a 10 MB LruCache. Read-only GETs/POSTs to YouTube only (same as the old screen).
 */
public final class Nv146Ex {
    private Nv146Ex() {}

    static {
        Nv105T.p("ex146_cd", "%s, open category", "%s, buka kategori", "%s, ouvrir la catégorie", "%s, kategória megnyitása",
                "%s、カテゴリを開く", "%s，開啟分類");
    }

    static void log(String m, Throwable t) { try { Log.w(NvCtx.TAG, "ex146 " + m, t); } catch (Throwable ignored) {} }

    // ------------------------------------------------------------------ card model
    static final class Spec {
        String key;
        int color;
        int icon;
        NvYtm.Item mood;          // mood card
        String gLabel, gQuery;    // genre card
        Runnable click;

        String name() {
            try {
                if (mood != null) return NvDiscoverView.moodTitle(mood);
                return NvGenre.label(gLabel);
            } catch (Throwable t) {
                return mood != null ? mood.title : gLabel;
            }
        }
    }

    // ------------------------------------------------------------------ moods (NvDiscoverView.fillMoods hook)
    /** true = handled (old chip strip must not be built). */
    public static boolean moods(final NvDiscoverView v, LinearLayout row, JSONObject json) {
        try {
            if (v == null || row == null || json == null) return false;
            List<NvYtm.Item> items = NvDiscoverView.moodItems(json);
            if (items == null || items.isEmpty()) return false;              // old code shows its "empty" note
            ViewParent hsv = row.getParent();
            ViewParent body = hsv == null ? null : hsv.getParent();
            if (!(hsv instanceof HorizontalScrollView) || !(body instanceof LinearLayout)) return false;
            LinearLayout b = (LinearLayout) body;
            View h = (View) hsv;
            Context c = v.getContext();
            int col = col();
            List<Spec> specs = new ArrayList<Spec>();
            for (final NvYtm.Item it : items) {
                if (it == null || it.title == null) continue;
                Spec s = new Spec();
                s.mood = it;
                String stable = it.params != null ? it.params : (it.id + "/" + it.title);
                s.key = "m:" + col + ":" + stable;
                String en = null;
                try { en = NvDiscover.englishName(it); } catch (Throwable ignored) {}
                String nameKey = en != null ? en : it.title;
                s.color = Nv146ExPure.moodColor(it.subtitle, nameKey);
                s.icon = Nv146ExPure.icon(nameKey);
                s.click = new Runnable() { @Override public void run() { v.openMood(it); } };
                specs.add(s);
            }
            if (specs.isEmpty()) return false;
            // r23 task 10: 11 moods -> add Belajar/Study = 12 (search-backed mood sheet like others);
            // more than 12 from YT -> keep first 12 so the grid stays even.
            if (Nv179Pure.moodSynthetic(specs.size())) {
                NvYtm.Item it = new NvYtm.Item();
                it.kind = "mood"; it.id = "study"; it.title = "Study"; it.params = null;
                Spec s = new Spec(); s.mood = it; s.key = "m:" + col + ":study";
                s.color = Nv146ExPure.moodColor(null, "study"); s.icon = Nv146ExPure.icon("focus");
                final NvYtm.Item fit = it;
                s.click = new Runnable() { @Override public void run() { v.openMood(fit); } };
                specs.add(s);
            }
            while (specs.size() > Nv179Pure.moodCount(specs.size())) specs.remove(specs.size() - 1);
            row.removeAllViews();
            // remove a grid from an earlier fill of this same section (render() normally clears body anyway)
            int idx = b.indexOfChild(h);
            if (idx + 1 < b.getChildCount() && b.getChildAt(idx + 1) instanceof Nv146ExGrid) b.removeViewAt(idx + 1);
            final Nv146ExGrid g = new Nv146ExGrid(c);
            g.setSpecs(specs);
            h.setVisibility(View.GONE);
            b.addView(g, idx + 1, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            // English mood names load in the background (NvDiscover.loadMoodsEn) -> names may switch to Nova's set
            final int[] n = {0};
            final Runnable[] r = new Runnable[1];
            r[0] = new Runnable() {
                @Override public void run() {
                    if (g.getParent() == null) return;
                    g.refreshNames();
                    if (++n[0] < 4) NvUtil.MAIN.postDelayed(r[0], 1500L);
                }
            };
            NvUtil.MAIN.postDelayed(r[0], 1500L);
            return true;
        } catch (Throwable t) {
            log("moods", t);
            return false;
        }
    }

    /** NvDiscoverView.moodTitle hook: Nova's names (Santai, Bepergian, Semangat!, …). null = keep old logic. */
    public static String moodTitle(NvYtm.Item item) {
        try {
            if (item == null || item.title == null) return null;
            String en = null;
            try { en = NvDiscover.englishName(item); } catch (Throwable ignored) {}
            return Nv146ExPure.moodName(en, item.title, col());
        } catch (Throwable t) {
            return null;
        }
    }

    static int col() {
        try { return Nv105T.col(); } catch (Throwable t) { return 0; }
    }

    // ------------------------------------------------------------------ genres (replaces the "Browse all" chip Section)
    static volatile Function1 GENRE_CB;
    static final Function1 G_FACTORY = new Function1() { public Object invoke(Object o) { return genreView((Context) o); } };
    static final Function1 G_UPDATE = new Function1() {
        public Object invoke(Object o) {
            try {
                View v = (View) o;
                View t = v.findViewWithTag("ex146_head");
                if (t instanceof TextView) ((TextView) t).setTextColor(NvUtil.fg(v.getContext()));
            } catch (Throwable ignored) {}
            return Unit.INSTANCE;
        }
    };

    /** Called from SearchDiscoveryContent in place of Section(title, 3, genreLambda, composer, flags). cb = onSearch. */
    public static void genres(Object cb, Composer composer) {
        if (cb instanceof Function1) GENRE_CB = (Function1) cb;
        AndroidView_androidKt.AndroidView(G_FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f),
                G_UPDATE, composer, 0, 0);
    }

    static View genreView(Context c) {
        try { NvCtx.init(c); } catch (Throwable ignored) {}
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        try {
            TextView head = new TextView(c);
            String ht = "";
            try { ht = Nv146ExPure.plainHeader(NvGenre.header()); } catch (Throwable ignored) {}
            head.setText(ht);
            head.setTag("ex146_head");
            head.setTextSize(20f);
            head.setTypeface(Typeface.DEFAULT_BOLD);
            head.setTextColor(NvUtil.fg(c));
            head.setSingleLine(true);
            int d = NvUtil.dp(c, 20f);
            head.setPadding(d, NvUtil.dp(c, 18f), d, NvUtil.dp(c, 8f));
            if (!ht.isEmpty()) box.addView(head);
            List<Spec> specs = new ArrayList<Spec>();
            int col = col();
            for (Object o : SearchDiscoveryKt.genreTiles) {
                final String label = field(o, "label"), query = field(o, "query");
                if (label == null) continue;
                Spec s = new Spec();
                s.gLabel = label;
                s.gQuery = query;
                s.key = "g:" + col + ":" + label;
                s.color = Nv146ExPure.genreColor(label);
                s.icon = Nv146ExPure.icon(label);
                s.click = new Runnable() {
                    @Override public void run() {
                        Function1 f = GENRE_CB;
                        if (f != null) f.invoke(NvGenre.query(label, query));
                    }
                };
                specs.add(s);
            }
            Nv146ExGrid g = new Nv146ExGrid(c);
            g.setSpecs(specs);
            box.addView(g, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } catch (Throwable t) {
            log("genres", t);
        }
        return box;
    }

    /** GenreTile is package-private in Metrolist; its two public final fields are read reflectively. */
    static String field(Object o, String name) {
        try { Object v = o.getClass().getField(name).get(o); return v == null ? null : v.toString(); } catch (Throwable t) { return null; }
    }

    // ------------------------------------------------------------------ cover cache + loading
    static final int PX = 360;
    static final ExecutorService META = Executors.newFixedThreadPool(2);
    static final ExecutorService IMG = Executors.newFixedThreadPool(2);
    static final Map<String, String> URLS = new ConcurrentHashMap<String, String>();   // key -> url ("" = failed)
    static final Set<String> INFLIGHT = java.util.Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());
    static final LruCache<String, Bitmap> BMP = new LruCache<String, Bitmap>(10 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };
    static SharedPreferences prefs;

    static SharedPreferences prefs() {
        if (prefs == null) {
            Context c = NvCtx.ctx();
            if (c != null) prefs = c.getSharedPreferences("nv146ex", Context.MODE_PRIVATE);
        }
        return prefs;
    }

    /** Known fresh url for key (memory, then disk entry); "" = recent failure; null = unknown. */
    static String knownUrl(String key) {
        long now = System.currentTimeMillis();
        String e = URLS.get(key + "#e");
        if (e == null) {
            SharedPreferences p = prefs();
            if (p != null) e = p.getString(key, null);
            if (e != null) URLS.put(key + "#e", e);
        }
        return Nv146ExPure.fresh(e, now);
    }

    static void remember(String key, String url) {
        String e = Nv146ExPure.encode(url, System.currentTimeMillis());
        URLS.put(key + "#e", e);
        SharedPreferences p = prefs();
        if (p != null) p.edit().putString(key, e).apply();
    }

    static Bitmap memCover(String key) {
        try {
            String u = knownUrl(key);
            return u == null || u.isEmpty() ? null : BMP.get(u);
        } catch (Throwable t) { return null; }
    }

    static void requestCover(final Nv146ExCard card) {
        final Spec s = card.spec;
        String u = knownUrl(s.key);
        if (u != null) {
            if (u.isEmpty()) { failed(card); return; }
            loadBitmap(card, u);
            return;
        }
        if (!INFLIGHT.add(s.key)) { card.requested = false; card.retryAt = System.currentTimeMillis() + 1500; return; }
        META.execute(new Runnable() {
            @Override public void run() {
                String url = null;
                try { url = lookup(s); } catch (Throwable t) { url = null; }
                remember(s.key, url);
                INFLIGHT.remove(s.key);
                if (url == null) {
                    NvUtil.MAIN.post(new Runnable() { @Override public void run() { failed(card); } });
                } else {
                    final String fu = url;
                    NvUtil.MAIN.post(new Runnable() { @Override public void run() { loadBitmap(card, fu); } });
                }
            }
        });
    }

    static void failed(Nv146ExCard card) {
        card.requested = false;
        card.retryAt = System.currentTimeMillis() + Nv146ExPure.FAIL_TTL;
    }

    /** First playlist cover the category returns from YouTube Music. Background thread. */
    static String lookup(Spec s) throws Exception {
        if (s.mood != null) {
            try {
                for (NvYtm.Shelf sh : NvYtm.shelves(Nv106.browse(s.mood.id, s.mood.params, null))) {
                    for (NvYtm.Item it : sh.items) if ("playlist".equals(it.kind) && it.thumb != null) return Nv146ExPure.sized(it.thumb, PX);
                }
            } catch (Throwable ignored) {}
            String u = first(Nv106.searchPlaylists(NvDiscover.moodQuery(s.mood, Nv106.exploreGl()), true));
            return u;
        }
        String q = NvGenre.query(s.gLabel, s.gQuery);
        String u = first(Nv106.searchPlaylists(q, true));
        if (u == null) u = first(Nv106.searchPlaylists(q, false));
        return u;
    }

    static String first(List l) {
        if (l == null) return null;
        for (Object o : l) {
            if (o instanceof NvYtm.Item && ((NvYtm.Item) o).thumb != null) return Nv146ExPure.sized(((NvYtm.Item) o).thumb, PX);
        }
        return null;
    }

    static void loadBitmap(final Nv146ExCard card, final String url) {
        Bitmap b = BMP.get(url);
        if (b != null) { card.setBitmap(b, false); return; }
        IMG.execute(new Runnable() {
            @Override public void run() {
                final Bitmap bm = fetchBitmap(url);
                NvUtil.MAIN.post(new Runnable() {
                    @Override public void run() {
                        if (bm == null) { failed(card); return; }
                        card.setBitmap(bm, true);
                    }
                });
            }
        });
    }

    static Bitmap fetchBitmap(String url) {
        try {
            Bitmap hit = BMP.get(url);
            if (hit != null) return hit;
            File dir = new File(NvCtx.ctx().getCacheDir(), "nv146ex");
            File f = new File(dir, NvUtil.md5(url));
            byte[] data;
            if (f.exists() && f.length() > 0) {
                InputStream in = new FileInputStream(f);
                try { data = NvUtil.readAll(in); } finally { in.close(); }
            } else {
                HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
                con.setConnectTimeout(10000);
                con.setReadTimeout(15000);
                try {
                    InputStream in = con.getInputStream();
                    try { data = NvUtil.readAll(in); } finally { in.close(); }
                } finally { con.disconnect(); }
                dir.mkdirs();
                File tmp = new File(dir, f.getName() + ".tmp");
                FileOutputStream out = new FileOutputStream(tmp);
                try { out.write(data); } finally { out.close(); }
                if (!tmp.renameTo(f)) tmp.delete();
            }
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, o);
            int ss = 1;
            while (o.outWidth / (ss * 2) >= PX && o.outHeight / (ss * 2) >= PX) ss *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = ss;
            o2.inPreferredConfig = Bitmap.Config.RGB_565;
            Bitmap bm = BitmapFactory.decodeByteArray(data, 0, data.length, o2);
            if (bm != null) BMP.put(url, bm);
            return bm;
        } catch (Throwable t) {
            return null;
        }
    }
}
