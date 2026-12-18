package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.metrolist.music.db.MusicDatabase;
import com.metrolist.music.db.entities.ArtistEntity;
import com.metrolist.music.db.entities.Song;
import com.metrolist.music.db.entities.SongEntity;
import com.metrolist.music.models.MediaMetadata;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import kotlin.jvm.functions.Function0;

/**
 * NovarioN 1.09 vc46 worker "fx", task 2: ONE NovarioN sheet for every "save these songs" route
 * (Nova 2026-12-10 22:23 "Pilih playlist tidak ada" on Pengaturan › Cadangan, Impor & Tautan › Import music playlists from file).
 *
 *   Simpan N lagu  ·  Lagu yang sudah ada akan dilewati
 *   [+]  Buat playlist baru      Nama: …
 *   [≡]  Pilih playlist          N playlist milikmu   -> Nv145FxPl (all own playlists, search when > 7)
 *   [♥]  Favorit                 Tambahkan ke lagu yang kamu sukai
 *                                                      [Batal]
 * Used by: Import from file (replaces Metrolist's old AddToPlaylistDialogOnline via patch146_fx.py -> fileImport),
 * Nv120Pl.pickTarget (shared-list "Simpan sebagai playlist", list ⋮ "Simpan ke playlist", old Impor fallback).
 * Songs are deduplicated before anything; existing playlist songs / already liked songs are skipped.
 */
public final class Nv146FxSave {
    private Nv146FxSave() {}

    static final String TAG = "Nv146FxSave";
    static String t(String k) { return Nv146Fx.t(k); }
    static String f(String k, Object... a) { return Nv146Fx.f(k, a); }
    static int dp(android.content.Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    // ================================================================== unified sheet
    /** Main thread. true = the NovarioN sheet takes over (it opens a moment later). */
    public static boolean show(final Activity a, final String suggested, List<MediaMetadata> in, final String source) {
        if (a == null || in == null) return false;
        final List<MediaMetadata> mds = dedupe(in);
        if (mds.isEmpty()) return false;
        Nv145FxPl.strings();
        Nv120.IO.execute(new Runnable() { public void run() {
            int n;
            try { n = Nv120.playlists(true).size(); } catch (Throwable e) { n = 0; }
            final int np = n;
            Nv120Pl.ui(new Runnable() { public void run() {
                try { if (!a.isFinishing()) sheet(a, suggested, mds, source, np); }
                catch (Throwable e) {
                    Log.w(TAG, "sheet", e);
                    try { Nv120Pl.pickTargetOld(a, Nv146FxPure.name(suggested), mds); } catch (Throwable ignored) {}
                }
            }});
        }});
        return true;
    }

    static List<MediaMetadata> dedupe(List<MediaMetadata> in) {
        List<MediaMetadata> out = new ArrayList<MediaMetadata>();
        Set<String> seen = new HashSet<String>();
        for (MediaMetadata m : in) if (m != null && m.id != null && m.id.length() > 0 && seen.add(m.id)) out.add(m);
        return out;
    }

    static void sheet(final Activity a, String suggested, final List<MediaMetadata> mds, String source, int nPlaylists) {
        final Nv120.Th th = Nv120.th(a);
        final String name = Nv146FxPure.name(suggested);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(0, dp(a, 10), 0, dp(a, 16));

        View handle = new View(a);
        handle.setBackground(Nv120.box(Nv111.mix(th.card, th.fg, 0.25f), dp(a, 3), 0, 0));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(a, 40), dp(a, 5));
        hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = dp(a, 14);
        c.addView(handle, hl);

        // header: cover of the first song + title / source
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(a, 20), 0, dp(a, 20), 0);
        head.addView(Nv120Pl.cover(a, th, mds.get(0).thumbnailUrl, false, dp(a, 52), 12), new LinearLayout.LayoutParams(dp(a, 52), dp(a, 52)));
        LinearLayout ht = Nv120Pl.col(a);
        ht.addView(Nv120.one(a, mds.size() == 1 ? t("fx146_title1") : f("fx146_title", mds.size()), 19f, th.fg, true));
        String sub = source != null && source.length() > 0 ? source : t("fx146_sub");
        ht.addView(Nv120.one(a, sub, 13f, th.fg2, false));
        LinearLayout.LayoutParams htl = new LinearLayout.LayoutParams(0, -2, 1f); htl.leftMargin = dp(a, 14);
        head.addView(ht, htl);
        c.addView(head);
        if (source != null && source.length() > 0) {
            TextView s2 = Nv120.one(a, "\u2713  " + t("fx146_sub"), 12.5f, th.fg2, false);
            s2.setPadding(dp(a, 20), dp(a, 10), dp(a, 20), 0);
            c.addView(s2);
        }

        final Dialog[] d = new Dialog[1];
        final boolean[] once = {false};
        LinearLayout group = Nv120Pl.col(a);
        group.setBackground(Nv120.box(th.card2, dp(a, 20), th.line, dp(a, 1)));
        group.setClipToOutline(true);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2);
        gl.leftMargin = dp(a, 16); gl.rightMargin = dp(a, 16); gl.topMargin = dp(a, 14);
        c.addView(group, gl);

        group.addView(Nv120Pl.row(a, th, "plus", t("fx146_new"), f("fx146_new_sub", name), new View.OnClickListener() { public void onClick(View v) {
            if (once[0]) return; once[0] = true;
            Nv120Pl.dismiss(d[0]);
            Nv120Pl.ask(a, t("fx146_new"), t("fx146_name"), name, t("fx146_create"), new Nv120List.Cb<String>() { public void on(final String nm) {
                Nv120.IO.execute(new Runnable() { public void run() {
                    String id = Nv120.create(nm);
                    int n = id == null ? -1 : Nv120.addAll(id, mds);
                    NvUtil.toast(n < 0 ? t("fx146_fail") : f("fx146_saved", nm, n));
                }});
            }});
        }}));
        group.addView(divider(a, th));
        final boolean has = nPlaylists > 0;
        View pick = Nv120Pl.row(a, th, "addpl", Nv105T.t("fx145_pick"), has ? f("fx146_pick_sub", nPlaylists) : t("fx146_pick_none"), new View.OnClickListener() { public void onClick(View v) {
            if (!has || once[0]) return; once[0] = true;
            Nv120Pl.dismiss(d[0]);
            Nv145FxPl.pick(a, mds, null);
        }});
        if (!has) pick.setAlpha(0.5f);
        group.addView(pick);
        group.addView(divider(a, th));
        group.addView(Nv120Pl.row(a, th, "heartf", t("fx146_fav"), t("fx146_fav_sub"), new View.OnClickListener() { public void onClick(View v) {
            if (once[0]) return; once[0] = true;
            Nv120Pl.dismiss(d[0]);
            likeAll(mds);
        }}));

        TextView cancel = Nv120Pl.pill(a, th, t("fx146_cancel"), false);
        LinearLayout bw = new LinearLayout(a);
        bw.setGravity(Gravity.END);
        bw.setPadding(dp(a, 20), dp(a, 14), dp(a, 20), 0);
        bw.addView(cancel);
        c.addView(bw, new LinearLayout.LayoutParams(-1, -2));
        cancel.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); } });
        d[0] = Nv120Pl.sheet(a, th, c);
        d[0].show();
    }

    static View divider(Activity a, Nv120.Th th) {
        View v = new View(a);
        v.setBackgroundColor(th.line);
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 1)));
        l.leftMargin = dp(a, 62);
        v.setLayoutParams(l);
        return v;
    }

    /** Off the main thread: like every song (inserting unknown songs first), counting the ones that were already liked. */
    static void likeAll(final List<MediaMetadata> mds) {
        Nv120.IO.execute(new Runnable() { public void run() {
            int added = 0, already = 0;
            MusicDatabase db = Nv120.db();
            if (db == null) { NvUtil.toast(t("fx146_fail")); return; }
            for (MediaMetadata md : mds) {
                try {
                    Song s = db.getSongByIdBlocking(md.id);
                    if (s == null) {
                        try { db.insert(md, Nv119Menu.SAME); } catch (Throwable e) { Log.w(TAG, "fav insert", e); }
                        s = db.getSongByIdBlocking(md.id);
                    }
                    if (s == null || s.song == null) continue;
                    if (s.song.liked) { already++; continue; }
                    db.update(s.song.toggleLike(true));
                    added++;
                } catch (Throwable e) { Log.w(TAG, "fav", e); }
            }
            String k = Nv146FxPure.favKey(added, already);
            NvUtil.toast("fx146_fav_skip".equals(k) ? f(k, added, already) : "fx146_fav_ok".equals(k) ? f(k, added) : t(k));
        }});
    }

    // ================================================================== Import from file (Metrolist AddToPlaylistDialogOnline)
    static final Nv146FxPure.Gate GATE = new Nv146FxPure.Gate();
    static boolean lastVisible; static int lastSize; static int emptyToken;

    /**
     * patch146_fx.py: first instruction of AddToPlaylistDialogOnline(isVisible, allowSyncing, initialName, songs, onDismiss, …).
     * true = the composable draws as not visible (its own not-visible branch, in place) and the NovarioN flow runs instead.
     * Never throws; false = the old dialog draws as before (fallback).
     */
    public static boolean fileImport(boolean visible, boolean allowSync, String initialName, List songs, final Function0 onDismiss) {
        try {
            int size = songs == null ? 0 : songs.size();   // read during composition: a later change of the list recomposes
            lastVisible = visible; lastSize = size;
            int r = GATE.on(visible, size);
            if (r == Nv146FxPure.PASS) return false;
            if (r == Nv146FxPure.HIDE) {
                if (!GATE.started()) waitEmpty(onDismiss);
                return true;
            }
            final Activity a = NvCtx.activity();
            if (a == null) { GATE.failed(); return false; }
            final List<Song> copy = new ArrayList<Song>();
            for (Object o : songs) if (o instanceof Song) copy.add((Song) o);
            final String nm = initialName;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                try { if (onDismiss != null) onDismiss.invoke(); } catch (Throwable e) { Log.w(TAG, "dismiss", e); }   // host hides its dialog state
                startImport(a, nm, copy);
            }});
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "fileImport", t);
            try { GATE.failed(); } catch (Throwable ignored) {}
            return false;
        }
    }

    /** Visible but still no songs after 2.5 s: tell the user and close the host dialog state (the old dialog showed an empty list). */
    static void waitEmpty(final Function0 onDismiss) {
        final int tok = ++emptyToken;
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
            if (tok != emptyToken || GATE.started() || !lastVisible || lastSize > 0) return;
            NvUtil.toast(t("fx146_none"));
            try { if (onDismiss != null) onDismiss.invoke(); } catch (Throwable ignored) {}
        }}, 2500);
    }

    /** Main thread: themed progress sheet while the file's songs are matched, then the Simpan sheet. */
    static void startImport(final Activity a, String initialName, final List<Song> songs) {
        if (songs.isEmpty()) { NvUtil.toast(t("fx146_none")); return; }
        final String name = Nv146FxPure.name(initialName);
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(dp(a, 22), dp(a, 22), dp(a, 22), dp(a, 16));
        c.addView(Nv120.one(a, t("fx146_match"), 18f, th.fg, true));
        TextView src = Nv120.one(a, f("fx146_file", name), 13f, th.fg2, false);
        src.setPadding(0, dp(a, 4), 0, dp(a, 14));
        c.addView(src);
        final ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(songs.size());
        try { pb.setProgressTintList(ColorStateList.valueOf(th.acc)); pb.setProgressBackgroundTintList(ColorStateList.valueOf(th.line | 0xFF000000)); } catch (Throwable ignored) {}
        c.addView(pb, new LinearLayout.LayoutParams(-1, dp(a, 8)));
        final TextView cnt = Nv120.one(a, f("fx146_match_n", 0, songs.size()), 13f, th.fg2, false);
        cnt.setPadding(0, dp(a, 8), 0, 0);
        c.addView(cnt);
        TextView cancel = Nv120Pl.pill(a, th, t("fx146_cancel"), false);
        LinearLayout bw = new LinearLayout(a);
        bw.setGravity(Gravity.END);
        bw.setPadding(0, dp(a, 14), 0, 0);
        bw.addView(cancel);
        c.addView(bw, new LinearLayout.LayoutParams(-1, -2));
        final Dialog d = Nv120Pl.sheet(a, th, c);
        final boolean[] stop = {false};
        cancel.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { stop[0] = true; Nv120Pl.dismiss(d); } });
        d.setOnCancelListener(new android.content.DialogInterface.OnCancelListener() { public void onCancel(android.content.DialogInterface x) { stop[0] = true; } });
        d.show();
        Thread th2 = new Thread(new Runnable() { public void run() {
            final List<MediaMetadata> out = new ArrayList<MediaMetadata>();
            Set<String> seen = new HashSet<String>();
            boolean net = false;
            for (int i = 0; i < songs.size() && !stop[0]; i++) {
                MediaMetadata md = null;
                try { md = resolve(songs.get(i)); } catch (NoNet e) { net = true; } catch (Throwable e) { Log.w(TAG, "resolve", e); }
                if (md != null && md.id != null && seen.add(md.id)) out.add(md);
                final int done = i + 1;
                NvUtil.MAIN.post(new Runnable() { public void run() { pb.setProgress(done); cnt.setText(f("fx146_match_n", done, songs.size())); } });
            }
            if (stop[0]) return;
            final boolean noNet = net;
            final int missing = Nv146FxPure.missing(songs.size(), out.size());
            NvUtil.MAIN.post(new Runnable() { public void run() {
                Nv120Pl.dismiss(d);
                if (out.isEmpty()) { NvUtil.toast(t(noNet ? "fx146_net" : "fx146_none")); return; }
                if (missing > 0) NvUtil.toast(noNet ? t("fx146_net") : f("fx146_missing", missing));
                if (!a.isFinishing()) show(a, name, out, f("fx146_file", name));
            }});
        }}, "nv146-import");
        th2.start();
    }

    static final class NoNet extends Exception {}

    /** One file song -> playable song (background thread). Own YouTube/local id: the DB entry or the file's data; else search. */
    static MediaMetadata resolve(Song s) throws Exception {
        if (s == null || s.song == null) return null;
        SongEntity e = s.song;
        String artists = artists(s);
        int plan = Nv146FxPure.plan(e.id, e.isLocal, e.title);
        if (plan == Nv146FxPure.SKIP) return null;
        if (plan == Nv146FxPure.KEEP) {
            MediaMetadata m = Nv120.md(e.id);
            if (m != null) return m;
            List<MediaMetadata.Artist> ar = new ArrayList<MediaMetadata.Artist>();
            if (artists.length() > 0) ar.add(new MediaMetadata.Artist(null, artists));
            String title = e.title == null || e.title.length() == 0 ? e.id : e.title;
            return new MediaMetadata(e.id, title, ar, e.duration > 0 ? e.duration : -1, e.thumbnailUrl, null,
                    (String) null, (String) null, false, (String) null, (String) null, (String) null, false, (String) null);
        }
        if (Nv144Of.isOffline()) throw new NoNet();
        NvYtm.Item it = Nv116.match(e.title, artists);
        return it == null || it.id == null ? null : Nv120.md(it);
    }

    static String artists(Song s) {
        StringBuilder b = new StringBuilder();
        try {
            if (s.artists != null) for (Object o : s.artists) {
                if (!(o instanceof ArtistEntity)) continue;
                String n = ((ArtistEntity) o).name;
                if (n == null || n.trim().length() == 0) continue;
                if (b.length() > 0) b.append(' ');
                b.append(n.trim());
            }
        } catch (Throwable ignored) {}
        return b.toString();
    }
}
