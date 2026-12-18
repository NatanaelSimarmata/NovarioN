package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.compose.runtime.MutableState;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.models.MediaMetadataKt;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.20 vc24 fix 3: filter chips above the song list (Favorit, Lagu, Unduhan only).
 * Keys: "m:<mood>" (mood estimated from the Deezer genre), "g:<genre>", "y:<decade>". Single select, tap again = all.
 * Data = 1.20's Deezer cache (Nv120List.INFO); unknown songs are looked up slowly in the background (free Deezer API, no key).
 * Filtering keeps the original order.
 */
public final class Nv120Chips {
    private Nv120Chips() {}

    static final String TAG = "Nv120Chips";
    static String t(String k) { return Nv105T.t(k); }

    static {
        Nv105T.p("ch120_decade", "%1$ds", "%1$d-an", "Années %1$d", "%1$d-as évek", "%1$d年代", "%1$d 年代");
        Nv105T.p("ch120_all", "All", "Semua", "Tout", "Összes", "すべて", "全部");
    }

    // =================================================================== matching
    static Nv120List.Info cached(String id) {
        Nv120List.loadInfoCache();
        synchronized (Nv120List.INFO) { return Nv120List.INFO.get(id); }
    }

    static boolean match(String key, Nv120List.Info i) {
        if (key == null) return true;
        if (i == null) return false;
        try {
            if (key.startsWith("m:")) return i.genre != null && key.substring(2).equals(Nv120List.mood(i.genre));
            if (key.startsWith("g:")) return key.substring(2).equals(i.genre);
            if (key.startsWith("y:")) { int d = Integer.parseInt(key.substring(2)); return i.year > 0 && (i.year / 10) * 10 == d; }
        } catch (Throwable ignored) {}
        return true;
    }

    static String label(String key) {
        if (key.startsWith("m:")) return t("md120_" + key.substring(2));
        if (key.startsWith("y:")) { try { return Nv105T.f("ch120_decade", Integer.parseInt(key.substring(2))); } catch (Throwable ignored) {} }
        return key.substring(2);
    }

    /** Chip keys for these song ids: moods (fixed order), up to 8 genres (most songs first), decades (newest first). */
    static List<String> keys(List<String> ids) {
        List<String> out = new ArrayList<String>();
        Set<String> moods = new HashSet<String>();
        final Map<String, Integer> genres = new HashMap<String, Integer>();
        TreeSet<Integer> decades = new TreeSet<Integer>(Collections.reverseOrder());
        for (String id : ids) {
            Nv120List.Info i = cached(id);
            if (i == null) continue;
            if (i.genre != null) {
                moods.add(Nv120List.mood(i.genre));
                Integer n = genres.get(i.genre);
                genres.put(i.genre, n == null ? 1 : n + 1);
            }
            if (i.year > 1900) decades.add((i.year / 10) * 10);
        }
        for (String m : Nv120List.MOODS) if (moods.contains(m)) out.add("m:" + m);
        List<String> gl = new ArrayList<String>(genres.keySet());
        Collections.sort(gl, new Comparator<String>() { public int compare(String a, String b) { return genres.get(b) - genres.get(a); } });
        for (int i = 0; i < gl.size() && i < 8; i++) {
            String g = gl.get(i);
            // a genre with the same name as a mood label would read twice
            out.add("g:" + g);
        }
        for (Integer d : decades) out.add("y:" + d);
        return out;
    }

    // =================================================================== background lookups (throttled)
    static final ExecutorService NET = Executors.newSingleThreadExecutor();
    static final Set<String> QUEUED = new HashSet<String>();

    static void fetch(final List<MediaMetadata> mds, final Runnable done) {
        if (mds == null || mds.isEmpty()) return;
        final List<MediaMetadata> todo = new ArrayList<MediaMetadata>();
        synchronized (QUEUED) {
            for (MediaMetadata m : mds) {
                if (m == null || m.id == null || m.isEpisode) continue;
                if (cached(m.id) != null) continue;
                if (QUEUED.add(m.id)) todo.add(m);
            }
        }
        if (todo.isEmpty()) return;
        NET.execute(new Runnable() { public void run() {
            int since = 0;
            for (int k = 0; k < todo.size() && k < 300; k++) {
                try { Nv120List.info(todo.get(k)); } catch (Throwable t) { Log.w(TAG, "info", t); }
                if (++since >= 8) { since = 0; Nv120List.saveInfoCache(); post(done); }
                try { Thread.sleep(400); } catch (InterruptedException e) { break; }
            }
            Nv120List.saveInfoCache();
            post(done);
        }});
    }

    static void post(Runnable r) { if (r != null) NvUtil.MAIN.post(r); }

    // =================================================================== native chip row (our Favorit / Unduhan pages)
    public interface OnPick { void on(String key); }

    /** Beranda-style chips: rounded pills, no border, selected = accent. */
    static final class Row {
        final Context c; final Nv120.Th th; final OnPick cb;
        final HorizontalScrollView view; final LinearLayout row;
        String sel; List<String> keys = new ArrayList<String>();
        Row(Context c, Nv120.Th th, OnPick cb) {
            this.c = c; this.th = th; this.cb = cb;
            view = new HorizontalScrollView(c);
            view.setHorizontalScrollBarEnabled(false);
            view.setClipToPadding(false);
            row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            view.addView(row);
            view.setVisibility(View.GONE);
        }
        void set(List<String> k) {
            if (sel != null && !k.contains(sel)) k.add(0, sel);
            if (k.equals(keys) && row.getChildCount() > 0) return;
            keys = k;
            row.removeAllViews();
            view.setVisibility(k.isEmpty() ? View.GONE : View.VISIBLE);
            if (k.isEmpty()) return;
            add(null, t("ch120_all"));
            for (String key : k) add(key, label(key));
        }
        void add(final String key, String text) {
            boolean on = key == null ? sel == null : key.equals(sel);
            int fill = on ? th.acc : Nv120.mix(th.bg, th.fg, th.dark ? 0.13f : 0.09f) | 0xFF000000;
            int fg = on ? th.onAcc : Nv120.on(fill);
            TextView v = Nv120.tv(c, text, 15f, fg, false);
            v.setGravity(Gravity.CENTER);
            v.setSingleLine(true);
            v.setPadding(Nv120.dp(c, 16), 0, Nv120.dp(c, 16), 0);
            v.setBackground(Nv120.box(fill, Nv120.dp(c, 20), 0, 0));
            v.setContentDescription(text);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, Nv120.dp(c, 40));
            lp.rightMargin = Nv120.dp(c, 8);
            row.addView(v, lp);
            v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                sel = key == null || key.equals(sel) ? null : key;
                List<String> k = keys; keys = new ArrayList<String>();
                set(new ArrayList<String>(k));
                cb.on(sel);
            }});
        }
    }

    static List<Nv120.Row> filterRows(List<Nv120.Row> rows, String key) {
        if (key == null) return rows;
        List<Nv120.Row> out = new ArrayList<Nv120.Row>();
        for (Nv120.Row r : rows) if (match(key, cached(r.id))) out.add(r);
        return out;
    }

    static List<String> ids(List<Nv120.Row> rows) {
        List<String> out = new ArrayList<String>();
        for (Nv120.Row r : rows) if (!r.ep) out.add(r.id);
        return out;
    }

    // =================================================================== Lagu (Metrolist LibrarySongsScreen, Compose) hooks
    static MutableState SEL, VER;
    static volatile List<String> LIB_IDS = new ArrayList<String>();
    static volatile int verN;

    static MutableState sel() { if (SEL == null) SEL = androidx.compose.runtime.Stack.mutableStateOf$default(null); return SEL; }
    static MutableState ver() { if (VER == null) VER = androidx.compose.runtime.Stack.mutableStateOf$default(Integer.valueOf(0)); return VER; }

    static void bump() { try { ver().setValue(Integer.valueOf(++verN)); } catch (Throwable ignored) {} }

    static final Runnable BUMP = new Runnable() { public void run() { bump(); } };

    /** LibrarySongsScreen: the song list after Metrolist's own filters. Composition thread. */
    public static List filterSongs(List in) {
        try {
            if (in == null) return in;
            Object key = sel().getValue();
            ver().getValue();
            List<String> ids = new ArrayList<String>(in.size());
            List<MediaMetadata> unknown = null;
            for (Object o : in) {
                if (!(o instanceof com.metrolist.music.db.entities.Song)) continue;
                com.metrolist.music.db.entities.Song s = (com.metrolist.music.db.entities.Song) o;
                if (s.song == null || s.song.isEpisode) continue;
                ids.add(s.song.id);
                if (cached(s.song.id) == null) {
                    boolean q; synchronized (QUEUED) { q = QUEUED.contains(s.song.id); }
                    if (!q) { if (unknown == null) unknown = new ArrayList<MediaMetadata>(); try { unknown.add(MediaMetadataKt.toMediaMetadata(s)); } catch (Throwable ignored) {} }
                }
            }
            if (!ids.equals(LIB_IDS)) LIB_IDS = ids;
            if (unknown != null) fetch(unknown, BUMP);
            if (!(key instanceof String)) return in;
            ArrayList out = new ArrayList();
            for (Object o : in) {
                if (!(o instanceof com.metrolist.music.db.entities.Song)) continue;
                com.metrolist.music.db.entities.Song s = (com.metrolist.music.db.entities.Song) o;
                if (s.song != null && match((String) key, cached(s.song.id))) out.add(o);
            }
            return out;
        } catch (Throwable t) { Log.w(TAG, "filterSongs", t); return in; }
    }

    /** ChipsRow(list, current, onClick): Metrolist's SongFilter chips + ours. */
    public static List libList(List in, Object cur, Function1 click) {
        try {
            ver().getValue();
            Object s = sel().getValue();
            List<String> k = keys(LIB_IDS);
            if (s instanceof String && !k.contains(s)) k.add(0, (String) s);
            if (k.isEmpty()) return in;
            ArrayList out = in == null ? new ArrayList() : new ArrayList(in);
            for (String key : k) out.add(new kotlin.Pair("nv:" + key, label(key)));
            return out;
        } catch (Throwable t) { Log.w(TAG, "libList", t); return in; }
    }

    public static Object libSel(Object cur) {
        try { Object s = sel().getValue(); if (s instanceof String) return "nv:" + s; } catch (Throwable ignored) {}
        return cur;
    }

    public static Function1 libClick(Function1 base) { return new Click(base); }

    static final class Click implements Function1 {
        final Function1 base;
        Click(Function1 b) { base = b; }
        public Object invoke(Object k) {
            try {
                if (k instanceof String && ((String) k).startsWith("nv:")) {
                    String key = ((String) k).substring(3);
                    sel().setValue(key.equals(sel().getValue()) ? null : key);
                    return Unit.INSTANCE;
                }
                sel().setValue(null);
            } catch (Throwable t) { Log.w(TAG, "click", t); }
            if (base != null) base.invoke(k);
            return Unit.INSTANCE;
        }
    }
}
