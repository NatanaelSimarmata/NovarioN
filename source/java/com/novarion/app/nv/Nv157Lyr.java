package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/**
 * NovarioN 1.23 r6 #2 (worker lyr): "Pilih dari lirik" ⋮ › "Lyrics source" opens the Lyrics source sheet of the player
 * (title "Lyrics source", song · artist, "Automatic — Now: X", then every provider of the app's lyrics engine in the
 * fixed best-first order with its live state Synced per word / Synced per line / Not synced / Not found).
 *
 * Same data as the player: the providers are the app's own LyricsProviderRegistry instances (Nv147LySrc.list, the
 * order the engine uses via Nv149Ly), asked through the same LyricsProvider.getAllLyrics entry; all texts are the
 * original sheet's string resources (novarion_lyrics_source_*). The original Compose sheet itself
 * (LyricsSourceSheetKt + Hilt LyricsSourceViewModel) only works for the PLAYING song and writes the player's lyrics
 * DB, so it can't be shown for a project song inside this View dialog; this sheet mirrors it for the project copy.
 *
 * Choosing a source replaces ONLY this project part's lyrics (c.L, with the song's player offset like the first load),
 * re-maps the chosen moment by line text, and is saved with the project ("lsrc"). Nothing is written to the player DB.
 * Manual search lives only at the bottom of this sheet.
 */
public final class Nv157Lyr {
    private Nv157Lyr() {}
    static final String TAG = "Nv157Lyr";

    static {
        Nv105T.p("lyr157_manual", "Search manually\u2026", "Cari manual\u2026", "Rechercher manuellement\u2026", "Keresés kézzel\u2026", "手動で検索\u2026", "手動搜尋\u2026");
        Nv105T.p("lyr157_manual_d", "Type another title or artist", "Ketik judul atau artis lain", "Saisir un autre titre ou artiste",
                "Írj be másik címet vagy előadót", "別のタイトルやアーティストを入力", "輸入其他標題或歌手");
        Nv105T.p("lyr157_none", "No synced lyrics from this source", "Tidak ada lirik tersinkron dari sumber ini", "Aucune parole synchronisée depuis cette source",
                "Ebből a forrásból nincs szinkron dalszöveg", "このソースに同期歌詞はありません", "此來源沒有同步歌詞");
        Nv105T.p("lyr157_used", "Lyrics from %1$s", "Lirik dari %1$s", "Paroles de %1$s", "Dalszöveg innen: %1$s", "%1$s の歌詞", "歌詞來自 %1$s");
    }

    // ------------------------------------------------------------------ state per project part
    /** Chosen source per part: provider key, or absent = Automatic. Saved with the project as "lsrc". */
    static final Map<Nv122.Clip, String> SRC = new WeakHashMap<Nv122.Clip, String>();

    static String chosenKey(Nv122.Clip c) { String k = c == null ? null : SRC.get(c); return Nv157LyrPure.normKey(k); }

    /** A part that takes over another part's lyrics object also takes its source (Nv122Ed add / shareLoad). */
    public static void copy(Nv122.Clip from, Nv122.Clip to) {
        if (from == null || to == null) return;
        String k = SRC.get(from);
        if (k == null) SRC.remove(to); else SRC.put(to, k);
    }

    /** Project JSON (Nv122Ed.projState): optional field, absent = Automatic (old projects unchanged). */
    public static void put(Nv122.Clip c, org.json.JSONObject o) {
        try { String k = chosenKey(c); if (!Nv157LyrPure.AUTO.equals(k)) o.put("lsrc", k); } catch (Throwable t) { Log.w(TAG, "put", t); }
    }

    /** Project JSON (Nv122Ed.restore). */
    public static void get(Nv122.Clip c, org.json.JSONObject o) {
        try { String k = o.optString("lsrc", ""); if (k.length() > 0 && !Nv157LyrPure.AUTO.equals(k)) SRC.put(c, k); else SRC.remove(c); } catch (Throwable t) { Log.w(TAG, "get", t); }
    }

    /**
     * Nv122.load (network thread): lyrics of the saved chosen source, or null = use the normal Automatic load.
     * Same offset handling is done by the caller (shiftByOffset).
     */
    public static Nv121Lrc.Lyrics chosen(Nv122.Clip c) {
        String k = chosenKey(c);
        if (Nv157LyrPure.AUTO.equals(k)) return null;
        try {
            String raw = askOne(c, k, false);
            if (Nv157LyrPure.selectable(Nv157LyrPure.stateOf(raw))) {
                Nv121Lrc.Lyrics L = Nv121Lrc.parse(raw, c.durMs());
                if (!L.empty()) { L.source = Nv147LySrc.nameOf(k); return L; }
            }
        } catch (Throwable t) { Log.w(TAG, "chosen " + k, t); }
        return null;   // provider has nothing now: Automatic (the key stays, the sheet shows the real state)
    }

    // ------------------------------------------------------------------ provider answers (cache per song + source)
    static final Map<String, String> CACHE = new LinkedHashMap<String, String>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, String> e) { return size() > 120; }
    };
    static final String NONE = "\u0000none";

    static final ExecutorService POOL = Executors.newFixedThreadPool(4, new ThreadFactory() {
        public Thread newThread(Runnable r) { Thread t = new Thread(r, "nv157-lyr"); t.setDaemon(true); return t; }
    });

    static String ck(Nv122.Clip c, String key) { return Nv147LyPure.key(c.s.id, key); }

    static String cached(Nv122.Clip c, String key) { synchronized (CACHE) { return CACHE.get(ck(c, key)); } }

    /** Blocking (background): the provider's best answer for this part's song (raw LRC / plain) or null. */
    static String askOne(Nv122.Clip c, String key, boolean fresh) {
        if (!fresh) { String h = cached(c, key); if (h != null) return NONE.equals(h) ? null : h; }
        Context app = NvCtx.ctx();
        Nv147LySrc.Src s = Nv147LySrc.find(key);
        String raw = null;
        if (app != null && s != null && s.prov != null) {
            Nv147LySrc.Req r = Nv147LySrc.req(c.s.id, c.s.title, c.s.artist, c.s.dur, null);
            // 257: a manual NovarioN AI ask needs generation time, not the 12 s HTTP-lookup budget
            raw = Nv147LySrc.ask(app, s, r, Nv149LyPure.AI_KEY.equals(key) ? Nv149LyPure.AI_STEP_MS : 12000);
        }
        synchronized (CACHE) { CACHE.put(ck(c, key), raw == null ? NONE : raw); }
        return raw;
    }

    // ------------------------------------------------------------------ apply
    /** Main thread: new lyrics for this part; the moment follows the chosen lines; the editor refreshes. */
    static void apply(Nv122Ed ed, Nv122.Clip c, Nv121Lrc.Lyrics nl, String key, Runnable changed) {
        Nv121Lrc.Lyrics ol = c.L;
        if (Nv132Moment.usable(ol) && Nv132Moment.usable(nl)) {
            long[] oT = new long[ol.lines.size()]; String[] oX = new String[oT.length];
            for (int i = 0; i < oT.length; i++) { oT[i] = ol.lines.get(i).t; oX[i] = ol.lines.get(i).text; }
            long[] nT = new long[nl.lines.size()]; String[] nX = new String[nT.length];
            for (int i = 0; i < nT.length; i++) { nT[i] = nl.lines.get(i).t; nX[i] = nl.lines.get(i).text; }
            long[] r = Nv157LyrPure.remap(oT, oX, nT, nX, c.start, c.start + c.len);
            long len = r[1] - r[0];
            try {
                long mn = ed.segLim.min(c), mx = Math.max(mn, ed.segLim.max(c));
                len = Math.max(mn, Math.min(mx, len));
            } catch (Throwable ignored) {}
            c.start = Math.max(0, r[0]); c.len = Math.max(1, len); c.userStart = true;
        }
        c.L = nl;
        Nv134Lyr.OFFSET.remove(c);
        Nv132Moment.PEND.remove(c);
        if (key == null || Nv157LyrPure.AUTO.equals(key)) SRC.remove(c); else SRC.put(c, key);
        try { ed.momentChanged(c); } catch (Throwable t) { Log.w(TAG, "moment", t); }
        if (changed != null) changed.run();
    }

    /** Background: parse + the song's player offset, exactly like the project's first load (Nv122.load). */
    static Nv121Lrc.Lyrics lyricsOf(Nv122.Clip c, String raw, String from) {
        Nv121Lrc.Lyrics L = Nv121Lrc.parse(raw, c.durMs());
        if (L.empty()) return null;
        L.source = from;
        try { Nv122.shiftByOffset(L, c.s.id); } catch (Throwable ignored) {}
        return L;
    }

    static void useProvider(final Nv122Ed ed, final Nv122.Clip c, final String key, final Runnable changed) {
        NvUtil.toast(Nv105T.t("ly134_loading"));
        POOL.execute(new Runnable() { public void run() {
            String raw = askOne(c, key, false);
            final Nv121Lrc.Lyrics L = Nv157LyrPure.selectable(Nv157LyrPure.stateOf(raw)) ? lyricsOf(c, raw, Nv147LySrc.nameOf(key)) : null;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (L == null) { NvUtil.toast(Nv105T.t("lyr157_none")); return; }
                apply(ed, c, L, key, changed);
                NvUtil.toast(Nv105T.f("lyr157_used", L.source));
            } });
        } });
    }

    static void useAuto(final Nv122Ed ed, final Nv122.Clip c, final Runnable changed) {
        NvUtil.toast(Nv105T.t("ly134_loading"));
        POOL.execute(new Runnable() { public void run() {
            Nv121Lrc.Lyrics ly = null;
            try { ly = Nv121Lrc.load(c.s.id, c.s.title, c.s.artist, c.s.dur); if (ly != null) Nv122.shiftByOffset(ly, c.s.id); } catch (Throwable t) { Log.w(TAG, "auto", t); }
            final Nv121Lrc.Lyrics f = ly;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (f == null || f.empty()) { NvUtil.toast(Nv105T.t("mo132_none")); SRC.remove(c); if (changed != null) changed.run(); return; }
                apply(ed, c, f, Nv157LyrPure.AUTO, changed);
            } });
        } });
    }

    /** ⋮ › Refetch (Muat ulang): asks the chosen source again (fresh), or Automatic. */
    public static void refetch(final Nv122Ed ed, final Nv122.Clip c, final Runnable changed) {
        final String k = chosenKey(c);
        if (Nv157LyrPure.AUTO.equals(k)) { useAuto(ed, c, changed); return; }
        synchronized (CACHE) { CACHE.remove(ck(c, k)); }
        useProvider(ed, c, k, changed);
    }

    /** Manual search (only inside the sheet): all providers with the typed title / artist, first synced answer wins. */
    static void manual(final Nv122Ed ed, final Nv122.Clip c, final String title, final String artist, final Runnable changed) {
        NvUtil.toast(Nv105T.t("ly134_loading"));
        POOL.execute(new Runnable() { public void run() {
            String[] w = null;
            try {
                Context app = NvCtx.ctx();
                if (app != null) w = Nv149Ly.walk(app, Nv147LySrc.req(c.s.id, title, artist, c.s.dur, null), true);
            } catch (Throwable t) { Log.w(TAG, "manual", t); }
            final Nv121Lrc.Lyrics L = w != null ? lyricsOf(c, w[0], w[1]) : null;
            String k = null;
            if (w != null) for (Nv147LySrc.Src s : Nv147LySrc.list()) if (s.name != null && s.name.equals(w[1])) { k = s.key; break; }
            final String key = k;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (L == null) { NvUtil.toast(Nv105T.t("mo132_none")); return; }
                // a manual hit is pinned to its provider for this part (the sheet shows the check mark there)
                apply(ed, c, L, key, changed);
                NvUtil.toast(Nv105T.f("lyr157_used", L.source));
            } });
        } });
    }

    static void manualDialog(final Nv122Ed ed, final Nv122.Clip c, final Runnable changed) {
        Activity a = ed.a;
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Nv134Lyr.dp(a, 20), Nv134Lyr.dp(a, 8), Nv134Lyr.dp(a, 20), 0);
        final EditText ti = new EditText(a); ti.setHint(Nv105T.t("ly134_title")); ti.setText(c.s.title); ti.setSingleLine(true);
        final EditText ar = new EditText(a); ar.setHint(Nv105T.t("ly134_artist")); ar.setText(c.s.artist); ar.setSingleLine(true);
        col.addView(ti); col.addView(ar);
        new android.app.AlertDialog.Builder(a).setTitle(Nv105T.t("lyr157_manual")).setView(col)
                .setPositiveButton(Nv134Lyr.rs(a, "search", "Cari"), new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) { manual(ed, c, ti.getText().toString().trim(), ar.getText().toString().trim(), changed); } })
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    // ------------------------------------------------------------------ the sheet
    /** ⋮ › "Lyrics source" of the "Pilih dari lirik" screen. */
    public static void sheet(final Nv122Ed ed, final Nv122.Clip c, final Runnable changed) {
        final Activity a = ed.a;
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        final int sheetBg = 0xF2DCE3EA, fg = 0xFF15181C, fg2 = 0xCC15181C;
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Nv134Lyr.dp(a, 20), Nv134Lyr.dp(a, 10), Nv134Lyr.dp(a, 20), Nv134Lyr.dp(a, 18));
        GradientDrawable sg = new Nv225Gd(); sg.setColor(sheetBg);
        float rr = Nv134Lyr.dp(a, 28); sg.setCornerRadii(new float[]{rr, rr, rr, rr, 0, 0, 0, 0});
        col.setBackground(sg);
        View handle = new View(a);
        GradientDrawable hg = new Nv225Gd(); hg.setColor(0x9915181C); hg.setCornerRadius(Nv134Lyr.dp(a, 3)); handle.setBackground(hg);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(Nv134Lyr.dp(a, 36), Nv134Lyr.dp(a, 5)); hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = Nv134Lyr.dp(a, 18);
        col.addView(handle, hl);
        TextView title = new TextView(a); title.setText(Nv134Lyr.rs(a, "novarion_lyrics_sources_title", "Sumber lirik"));
        title.setTextSize(24f); title.setTypeface(Typeface.DEFAULT_BOLD); title.setTextColor(fg);
        col.addView(title);
        TextView sub = new TextView(a);
        String song = (c.s.title == null ? "" : c.s.title) + (c.s.artist == null || c.s.artist.length() == 0 ? "" : " \u00B7 " + c.s.artist);
        sub.setText(song); sub.setTextSize(15f); sub.setTextColor(fg2); sub.setSingleLine(true); sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2); sl.bottomMargin = Nv134Lyr.dp(a, 10);
        col.addView(sub, sl);

        ScrollView sv = new ScrollView(a);
        final LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);
        int maxH = (int) (a.getResources().getDisplayMetrics().heightPixels * 0.62f);
        col.addView(sv, new LinearLayout.LayoutParams(-1, -2));

        final String cur = chosenKey(c);
        final boolean[] open = {true};
        // Automatic
        String now = c.L != null && c.L.source != null && c.L.source.length() > 0 ? c.L.source : null;
        String autoSub = Nv157LyrPure.AUTO.equals(cur) && now != null
                ? fmt(a, "novarion_lyrics_source_auto_now", "Sekarang: %s", now)
                : Nv134Lyr.rs(a, "novarion_lyrics_source_auto_pick", "Memilih yang paling cocok");
        View auto = row(a, Nv134Lyr.rs(a, "novarion_lyrics_source_auto", "Otomatis"), autoSub, Nv157LyrPure.AUTO.equals(cur), true, fg, fg2, null);
        auto.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); useAuto(ed, c, changed); } });
        list.addView(auto);
        // every provider, in the engine's order
        List<Nv147LySrc.Src> provs = Nv147LySrc.list();
        final List<TextView[]> views = new ArrayList<TextView[]>();
        for (final Nv147LySrc.Src s : provs) {
            final TextView[] tv = new TextView[3];
            String h = cached(c, s.key);
            // 257: never probe NovarioN AI just for opening this sheet (that burned daily AI quota on every
            // open since 251); its row stays last in IDLE, like the player sheet. AI plain text also cannot
            // drive the line picker (selectable() = WORD/LINE only), so probing it here bought nothing.
            boolean aiRow = Nv149LyPure.AI_KEY.equals(s.key);
            int st0 = h == null ? (aiRow ? Nv157LyrPure.IDLE : Nv157LyrPure.LOADING)
                    : Nv157LyrPure.stateOf(NONE.equals(h) ? null : h);
            final View r = row(a, s.name, Nv134Lyr.rs(a, Nv157LyrPure.resName(st0), ""), s.key.equals(cur), false, fg, fg2, tv);
            final int[] state = {st0};
            style(r, tv, st0);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (!Nv157LyrPure.selectable(state[0])) return;   // Searching / Not found / Not synced: not selectable
                d.dismiss(); useProvider(ed, c, s.key, changed);
            } });
            list.addView(r);
            views.add(tv);
            if (h == null && !aiRow) POOL.execute(new Runnable() { public void run() {
                final String raw = open[0] ? askOne(c, s.key, false) : null;
                if (!open[0]) return;
                final int st = Nv157LyrPure.stateOf(raw);
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (!open[0]) return;
                    state[0] = st;
                    tv[1].setText(Nv134Lyr.rs(a, Nv157LyrPure.resName(st), ""));
                    style(r, tv, st);
                } });
            } });
        }
        // manual search: the ONLY manual entry (the ⋮ Search tile is gone)
        View man = row(a, Nv105T.t("lyr157_manual"), Nv105T.t("lyr157_manual_d"), false, false, fg, fg2, null);
        man.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); manualDialog(ed, c, changed); } });
        View div = new View(a); div.setBackgroundColor(0x1F15181C);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, Math.max(1, Nv134Lyr.dp(a, 1))); dl.topMargin = Nv134Lyr.dp(a, 6);
        col.addView(div, dl);
        col.addView(man);

        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface x) { open[0] = false; } });
        d.setContentView(col);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(-1, -2);
            w.setGravity(Gravity.BOTTOM);
            WindowManager.LayoutParams p = w.getAttributes(); p.dimAmount = 0.25f; w.setAttributes(p);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        // cap the list height so the manual row stays on screen
        final ScrollView fsv = sv; final int fmax = maxH;
        sv.post(new Runnable() { public void run() {
            try { if (fsv.getHeight() > fmax) { LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) fsv.getLayoutParams(); lp.height = fmax; fsv.setLayoutParams(lp); } } catch (Throwable ignored) {}
        } });
        d.show();
    }

    static String fmt(Context a, String res, String fb, String arg) {
        String f = Nv134Lyr.rs(a, res, fb);
        try { return String.format(f, arg); } catch (Throwable t) { return f + " " + arg; }
    }

    /** One row like the player's sheet: check mark (chosen) or dot, name, state line. tv = {mark, state, name}. */
    static View row(Context a, String name, String state, boolean chosen, boolean bold, int fg, int fg2, TextView[] tv) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, Nv134Lyr.dp(a, 10), 0, Nv134Lyr.dp(a, 10));
        TextView mark = new TextView(a);
        mark.setText(chosen ? "\u2713" : "\u2022");
        mark.setTextSize(chosen ? 22f : 18f); mark.setTextColor(chosen ? fg : 0x8015181C); mark.setGravity(Gravity.CENTER);
        r.addView(mark, new LinearLayout.LayoutParams(Nv134Lyr.dp(a, 44), -2));
        LinearLayout tx = new LinearLayout(a); tx.setOrientation(LinearLayout.VERTICAL);
        TextView t1 = new TextView(a); t1.setText(name); t1.setTextSize(19f); t1.setTextColor(fg);
        if (bold || chosen) t1.setTypeface(Typeface.DEFAULT_BOLD);
        TextView t2 = new TextView(a); t2.setText(state); t2.setTextSize(14f); t2.setTextColor(fg2);
        tx.addView(t1); tx.addView(t2);
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        if (tv != null) { tv[0] = mark; tv[1] = t2; tv[2] = t1; }
        return r;
    }

    static void style(View r, TextView[] tv, int st) {
        r.setAlpha(Nv157LyrPure.dimmed(st) ? 0.45f : st == Nv157LyrPure.LOADING ? 0.75f : 1f);
        r.setClickable(true);
    }
}
