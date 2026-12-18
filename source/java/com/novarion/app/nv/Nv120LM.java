package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.metrolist.music.models.MediaMetadata;
import java.util.ArrayList;
import java.util.List;
import kotlin.jvm.functions.Function0;

/**
 * NovarioN 1.20 vc24 fix 7: album / playlist ⋯ menus (Beranda, album pages, YouTube Music playlist pages) use the same
 * glass sheet as the Perpustakaan song ⋮ menu (Nv120Song: scene + palette per theme). Every feature exactly once:
 * header (cover, title, subtitle, close) / Play · Shuffle · Share link/QR /
 * (Add to queue, Play next, Start radio) (Download, Save to playlist, Pin to top of Beranda) (Make poster, Merge, Filter)
 * (View artist) / Cancel. Replaces Metrolist's AlbumMenu / YouTubeAlbumMenu / YouTubePlaylistMenu (where 1.20 rows were
 * injected next to Metrolist's own "Play next" / "Add to queue" / "Share" — the duplicates).
 */
public final class Nv120LM {
    private Nv120LM() {}

    static final String TAG = "Nv120LM";
    static String t(String k) { return Nv105T.t(k); }
    static int dp(android.content.Context c, float v) { return Nv120.dp(c, v); }

    static {
        Nv105T.p("lm124_save", "Save to playlist", "Simpan ke playlist", "Enregistrer dans une playlist", "Mentés lejátszási listába", "プレイリストに保存", "儲存到播放清單");
        Nv105T.p("lm124_album", "Album", "Album", "Album", "Album", "アルバム", "專輯");
        Nv105T.p("lm124_pl", "Playlist", "Playlist", "Playlist", "Lejátszási lista", "プレイリスト", "播放清單");
    }

    static volatile String lastKey;
    static volatile long lastAt;
    static volatile Dialog dlg;

    static boolean dupe(String k) {
        long now = System.currentTimeMillis();
        boolean d = k != null && k.equals(lastKey) && now - lastAt < 1500;
        lastKey = k; lastAt = now;
        return d;
    }

    static final class X { Nv120List.L l; String sub, artistId, info; Object radio; }

    // =================================================================== hooks (first in Metrolist's menus; true = Metrolist's menu skipped)
    /** AlbumMenu(Album, onDismiss, …) */
    public static boolean openAlbum(Object al, Function0 dm) {
        try {
            com.metrolist.music.db.entities.Album x = (com.metrolist.music.db.entities.Album) al;
            X v = new X();
            v.l = new Nv120List.L("album", x.album.id, x.album.title, x.album.thumbnailUrl);
            String[] ar = artists(x.artists);
            v.sub = join(t("lm124_album"), ar[0]); v.artistId = ar[1];
            // 275 P0-6 Album Info: only facts the metadata really has
            v.info = Nv275Year.albumInfo(x.album.id,
                    x.album.year == null ? 0 : x.album.year.intValue(),
                    x.album.songCount, x.album.duration, x.album.title, ar[0]);
            return open(v, dm);
        } catch (Throwable t) { Log.w(TAG, "album", t); return false; }
    }

    /** YouTubeAlbumMenu(AlbumItem, onDismiss, …) */
    public static boolean openYtAlbum(Object al, Function0 dm) {
        try {
            com.metrolist.innertube.models.AlbumItem x = (com.metrolist.innertube.models.AlbumItem) al;
            X v = new X();
            v.l = new Nv120List.L("album", x.browseId, x.title, x.thumbnail);
            String[] ar = artists(x.artists);
            String sub = join(t("lm124_album"), ar[0]);
            v.sub = sub; v.artistId = ar[1];
            // 275 P0-6 Album Info (year lives here now, not duplicated in the subtitle)
            v.info = Nv275Year.albumInfo(x.browseId,
                    x.year == null ? 0 : x.year.intValue(), 0, 0, x.title, ar[0]);
            return open(v, dm);
        } catch (Throwable t) { Log.w(TAG, "yt album", t); return false; }
    }

    /** YouTubePlaylistMenu(PlaylistItem, songs, …, onDismiss, …) */
    public static boolean openYtPl(Object pl, List songs, Function0 dm) {
        try {
            com.metrolist.innertube.models.PlaylistItem x = (com.metrolist.innertube.models.PlaylistItem) pl;
            X v = new X();
            v.l = new Nv120List.L("online", x.id, x.title, x.thumbnail);
            if (songs != null && !songs.isEmpty()) v.l.raw = new ArrayList<Object>(songs);
            String by = x.author == null ? null : x.author.name;
            v.sub = join(by == null || by.length() == 0 ? t("lm124_pl") : by, x.songCountText);
            v.artistId = x.author == null ? null : x.author.id;
            if (v.artistId != null && !v.artistId.startsWith("UC")) v.artistId = null;
            v.radio = x.radioEndpoint;
            return open(v, dm);
        } catch (Throwable t) { Log.w(TAG, "yt pl", t); return false; }
    }

    static String[] artists(List l) {
        String names = "", id = null;
        try {
            if (l != null) for (Object o : l) {
                String n = null, i = null;
                if (o instanceof com.metrolist.innertube.models.Artist) { n = ((com.metrolist.innertube.models.Artist) o).name; i = ((com.metrolist.innertube.models.Artist) o).id; }
                else if (o instanceof com.metrolist.music.db.entities.ArtistEntity) { n = ((com.metrolist.music.db.entities.ArtistEntity) o).name; i = ((com.metrolist.music.db.entities.ArtistEntity) o).id; }
                if (n == null) continue;
                names = names.length() == 0 ? n : names + ", " + n;
                if (id == null && i != null) id = i;
            }
        } catch (Throwable ignored) {}
        return new String[]{names, id};
    }

    static String join(String a, String b) {
        if (a == null || a.length() == 0) return b == null ? "" : b;
        if (b == null || b.length() == 0) return a;
        return a + " • " + b;
    }

    static boolean open(final X v, Function0 dm) {
        final Activity a = NvCtx.activity();
        if (a == null || v.l == null || v.l.id == null) return false;
        Nv120List.DISMISS = null;
        Nv120List.PENDING = false;   // no 1.20 rows injected into a Metrolist menu that is not shown
        Nv120Song.dismissLater(dm);
        if (dupe(v.l.key())) return true;
        NvUtil.MAIN.post(new Runnable() { public void run() { try { show(a, v); } catch (Throwable t) { Log.w(TAG, "show", t); } } });
        return true;
    }

    // =================================================================== the sheet (Nv120Song look)
    static void show(final Activity a, final X v) {
        final Nv120List.L l = v.l;
        Nv120Pl.dismiss(dlg);
        final Nv120Song.Sk s = Nv120Song.sk(a);
        final Dialog d = new Dialog(a, android.R.style.Theme_Translucent_NoTitleBar);
        dlg = d;
        FrameLayout root = new FrameLayout(a);
        final Nv120Song.Scene scene = new Nv120Song.Scene(a, s);
        scene.setAlpha(0f);
        root.addView(scene, new FrameLayout.LayoutParams(-1, -1));
        ScrollView sc = new ScrollView(a);
        sc.setFillViewport(true);
        sc.setClipToPadding(false);
        root.addView(sc, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout outer = new LinearLayout(a);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setGravity(Gravity.BOTTOM);
        sc.addView(outer, new ViewGroup.LayoutParams(-1, -1));
        outer.setPadding(dp(a, 14), Nv120.statusBar(a) + dp(a, 18), dp(a, 14), dp(a, 20));
        outer.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { d.dismiss(); } });

        final LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        card.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
        card.setBackground(Nv120Song.glass(a, s, Nv120.alpha(s.glass, 0xD8), 30));
        outer.addView(card, new LinearLayout.LayoutParams(-1, -2));

        // ---- header
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(a, 4), dp(a, 2), dp(a, 2), dp(a, 10));
        ImageView cov = new ImageView(a);
        cov.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cov.setBackground(Nv120.box(s.tile, dp(a, 16), 0, 0));
        cov.setClipToOutline(true);
        try { if (l.thumb != null) NvUtil.image(cov, l.thumb, 240); } catch (Throwable ignored) {}
        head.addView(cov, new LinearLayout.LayoutParams(dp(a, 68), dp(a, 68)));
        LinearLayout tt = Nv120Pl.col(a);
        tt.addView(Nv120.one(a, l.title == null ? "" : l.title, 18f, s.fg, true));
        if (v.sub != null && v.sub.length() > 0) tt.addView(Nv120.one(a, v.sub, 14f, s.fg2, false));
        if (v.info != null && v.info.length() > 0) {
            TextView info = Nv120.tv(a, Nv105T.t("yr275_info") + " · " + v.info, 13f, s.fg2, false);
            info.setPadding(0, dp(a, 3), 0, 0);
            tt.addView(info);
        }
        LinearLayout.LayoutParams ttl = new LinearLayout.LayoutParams(0, -2, 1f); ttl.leftMargin = dp(a, 14); ttl.rightMargin = dp(a, 6);
        head.addView(tt, ttl);
        Nv120.Ico chev = new Nv120.Ico(a, "down", s.fg);
        chev.setPadding(dp(a, 9), dp(a, 9), dp(a, 9), dp(a, 9));
        chev.setContentDescription(Nv105T.t("tx152_close"));
        chev.setBackground(Nv120.box(Nv120.alpha(s.tile, 0xFF), dp(a, 21), s.glassLine, dp(a, 1)));
        head.addView(chev, new LinearLayout.LayoutParams(dp(a, 42), dp(a, 42)));
        chev.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { d.dismiss(); } });
        card.addView(head);

        // ---- tiles: Play · Shuffle · Share (link / QR — the only share entry)
        LinearLayout tiles = new LinearLayout(a);
        String[][] tl = {{"play", "sm120_play"}, {"shuffle", "pl120_shuffle"}, {"share", "sm120_share"}};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            LinearLayout tile = Nv120Pl.col(a);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(a, 6), dp(a, 12), dp(a, 6), dp(a, 12));
            tile.setBackground(Nv120Song.glass(a, s, s.tile, 18));
            tile.addView(new Nv120.Ico(a, tl[i][0], s.fg), new LinearLayout.LayoutParams(dp(a, 26), dp(a, 26)));
            TextView lb = Nv120.one(a, t(tl[i][1]), 13.5f, s.fg, false);
            lb.setGravity(Gravity.CENTER);
            lb.setPadding(0, dp(a, 6), 0, 0);
            tile.addView(lb, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i > 0) lp.leftMargin = dp(a, 8);
            tiles.addView(tile, lp);
            tile.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                d.dismiss();
                if (k == 2) { withSongs(a, l, new Nv120List.Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> m) { Nv120List.share(a, l, m); } }); return; }
                withSongs(a, l, new Nv120List.Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> m) { Nv120.playAll(l.title, m, 0, k == 1); } });
            }});
        }
        card.addView(tiles);

        // ---- groups
        LinearLayout g1 = Nv120Song.group(a, s, card);
        Nv120Song.item(a, s, g1, "queue", t("lm120_queue"), songs(a, d, l, new Nv120List.Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> m) { Nv120.addQueue(m); } }), false);
        Nv120Song.item(a, s, g1, "next", t("lm120_next"), songs(a, d, l, new Nv120List.Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> m) { Nv120.playNext(m); } }), true);
        Nv120Song.item(a, s, g1, "radio", t("sm120_radio"), new Runnable() { public void run() {
            d.dismiss();
            if (v.radio instanceof com.metrolist.innertube.models.WatchEndpoint) {
                try {
                    com.metrolist.music.playback.PlayerConnection p = Nv120.pc();
                    if (p != null) { p.playQueueSafely(new com.metrolist.music.playback.queues.YouTubeQueue((com.metrolist.innertube.models.WatchEndpoint) v.radio, null)); return; }
                } catch (Throwable t) { Log.w(TAG, "radio", t); }
            }
            withSongs(a, l, new Nv120List.Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> m) { Nv120.radio(m.get(0)); } });
        }}, true);

        LinearLayout g2 = Nv120Song.group(a, s, card);
        Nv120Song.item(a, s, g2, "download", t("lm120_dl"), songs(a, d, l, new Nv120List.Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> m) { Nv120.downloadAll(m); } }), false);
        Nv120Song.item(a, s, g2, "addpl", t("lm124_save"), songs(a, d, l, new Nv120List.Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> m) { Nv120Pl.pickTarget(a, l.title, m); } }), true);
        Nv120Song.item(a, s, g2, "pin", t("lm120_pin"), new Runnable() { public void run() { d.dismiss(); Nv120List.pin(a, l); } }, true);

        LinearLayout g3 = Nv120Song.group(a, s, card);
        // 1.22 vc31 task 8: "Buat poster" removed here (Poster now lives in Buat Proyek)
        Nv120Song.item(a, s, g3, "merge", t("lm120_merge"), new Runnable() { public void run() { d.dismiss(); Nv120List.merge(a, l); } }, false);
        Nv120Song.item(a, s, g3, "filter", t("lm120_filter"), songs(a, d, l, new Nv120List.Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> m) { Nv120List.filter(a, l, m); } }), true);

        if (v.artistId != null) {
            LinearLayout g4 = Nv120Song.group(a, s, card);
            Nv120Song.item(a, s, g4, "artist", t("sm120_artist"), new Runnable() { public void run() { d.dismiss(); Nv119Menu.nav("artist/" + v.artistId); } }, false);
        }

        LinearLayout cp = new LinearLayout(a);
        cp.setGravity(Gravity.CENTER);
        cp.setPadding(0, dp(a, 13), 0, dp(a, 13));
        cp.setBackground(Nv120Song.glass(a, s, s.tile, 26));
        cp.addView(new Nv120.Ico(a, "x", s.fg), new LinearLayout.LayoutParams(dp(a, 20), dp(a, 20)));
        TextView cancel = Nv120.tv(a, t("sm120_cancel"), 16f, s.fg, true);
        cancel.setPadding(dp(a, 8), 0, 0, 0);
        cp.addView(cancel);
        LinearLayout.LayoutParams cpl = new LinearLayout.LayoutParams(-1, -2); cpl.topMargin = dp(a, 10);
        card.addView(cp, cpl);
        cp.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { d.dismiss(); } });

        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.setBackgroundDrawable(new ColorDrawable(0));
            try { w.setStatusBarColor(0); w.setNavigationBarColor(s.trees); } catch (Throwable ignored) {}
            try {
                int f = w.getDecorView().getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
                if (!s.night) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR; else f &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                w.getDecorView().setSystemUiVisibility(f);
            } catch (Throwable ignored) {}
        }
        d.show();
        scene.animate().alpha(1f).setDuration(220).start();
        card.setTranslationY(dp(a, 60)); card.setAlpha(0f);
        card.animate().translationY(0).alpha(1f).setDuration(240).start();
    }

    // =================================================================== vc25 bug 4: ⋯ menu of our own pages (Disukai / Unduhan / Playlist)
    /**
     * Same glass look as the album / playlist ⋯ menu, with exactly the items the old plain list had (each once):
     * (Add to queue, Play next) (Download, Pin to top of Beranda*) (Make poster, Merge, Filter*) (Share link / QR) + Cancel.
     * *Pin hidden on Unduhan, Filter hidden where the page has filter chips — as before. No Play / Shuffle tiles here:
     * those are already buttons on the page (nothing twice).
     */
    public static boolean showOwn(final Activity a, final Nv120List.L l) {
        try {
            if (a == null || l == null) return false;
            Nv120Pl.dismiss(dlg);
            final Nv120Song.Sk s = Nv120Song.sk(a);
            final Dialog d = new Dialog(a, android.R.style.Theme_Translucent_NoTitleBar);
            dlg = d;
            FrameLayout root = new FrameLayout(a);
            final Nv120Song.Scene scene = new Nv120Song.Scene(a, s);
            scene.setAlpha(0f);
            root.addView(scene, new FrameLayout.LayoutParams(-1, -1));
            ScrollView sc = new ScrollView(a);
            sc.setFillViewport(true);
            sc.setClipToPadding(false);
            root.addView(sc, new FrameLayout.LayoutParams(-1, -1));
            LinearLayout outer = new LinearLayout(a);
            outer.setOrientation(LinearLayout.VERTICAL);
            outer.setGravity(Gravity.BOTTOM);
            sc.addView(outer, new ViewGroup.LayoutParams(-1, -1));
            outer.setPadding(dp(a, 14), Nv120.statusBar(a) + dp(a, 18), dp(a, 14), dp(a, 20));
            outer.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { d.dismiss(); } });

            final LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setClickable(true);
            card.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
            card.setBackground(Nv120Song.glass(a, s, Nv120.alpha(s.glass, 0xD8), 30));
            outer.addView(card, new LinearLayout.LayoutParams(-1, -2));

            // header: cover (or heart tile for Disukai), title, song count, close
            LinearLayout head = new LinearLayout(a);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.setPadding(dp(a, 4), dp(a, 2), dp(a, 2), dp(a, 10));
            String thumb = l.thumb;
            if (thumb == null && l.rows != null && !l.rows.isEmpty()) thumb = l.rows.get(0).thumb;
            View cov = Nv120Pl.cover(a, Nv120.th(a), thumb, "liked".equals(l.kind), dp(a, 68), 16);
            head.addView(cov, new LinearLayout.LayoutParams(dp(a, 68), dp(a, 68)));
            LinearLayout tt = Nv120Pl.col(a);
            tt.addView(Nv120.one(a, l.title == null ? "" : l.title, 18f, s.fg, true));
            if (l.rows != null) tt.addView(Nv120.one(a, Nv105T.f("pl120_n", l.rows.size()), 14f, s.fg2, false));
            LinearLayout.LayoutParams ttl = new LinearLayout.LayoutParams(0, -2, 1f); ttl.leftMargin = dp(a, 14); ttl.rightMargin = dp(a, 6);
            head.addView(tt, ttl);
            Nv120.Ico chev = new Nv120.Ico(a, "down", s.fg);
            chev.setPadding(dp(a, 9), dp(a, 9), dp(a, 9), dp(a, 9));
            chev.setContentDescription(Nv105T.t("tx152_close"));
            chev.setBackground(Nv120.box(Nv120.alpha(s.tile, 0xFF), dp(a, 21), s.glassLine, dp(a, 1)));
            head.addView(chev, new LinearLayout.LayoutParams(dp(a, 42), dp(a, 42)));
            chev.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { d.dismiss(); } });
            card.addView(head);

            LinearLayout g1 = Nv120Song.group(a, s, card);
            Nv120Song.item(a, s, g1, "queue", t("lm120_queue"), songs(a, d, l, new Nv120List.Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> m) { Nv120.addQueue(m); } }), false);
            Nv120Song.item(a, s, g1, "next", t("lm120_next"), new Runnable() { public void run() { d.dismiss(); Nv120List.act(a, l, 0); } }, true);

            LinearLayout g2 = Nv120Song.group(a, s, card);
            Nv120Song.item(a, s, g2, "download", t("lm120_dl"), songs(a, d, l, new Nv120List.Cb<List<MediaMetadata>>() { public void on(List<MediaMetadata> m) { Nv120.downloadAll(m); } }), false);
            if (!"downloaded".equals(l.kind))
                Nv120Song.item(a, s, g2, "pin", t("lm120_pin"), new Runnable() { public void run() { d.dismiss(); Nv120List.act(a, l, 4); } }, true);

            LinearLayout g3 = Nv120Song.group(a, s, card);
            // 1.22 vc31 task 8: "Buat poster" removed here (Poster now lives in Buat Proyek)
            Nv120Song.item(a, s, g3, "merge", t("lm120_merge"), new Runnable() { public void run() { d.dismiss(); Nv120List.act(a, l, 2); } }, false);
            if (!Nv120List.chipsHere(l))
                Nv120Song.item(a, s, g3, "filter", t("lm120_filter"), new Runnable() { public void run() { d.dismiss(); Nv120List.act(a, l, 1); } }, true);

            LinearLayout g4 = Nv120Song.group(a, s, card);
            Nv120Song.item(a, s, g4, "qr", t("lm120_share"), new Runnable() { public void run() { d.dismiss(); Nv120List.act(a, l, 3); } }, false);

            // 1.10 vc47 task 11: "Hapus semua" — own group, red, directly above Batal; only own collections (Nv147Hs decides)
            List<String> keys = new ArrayList<String>();
            keys.add("lm120_queue"); keys.add("lm120_next"); keys.add("lm120_dl"); keys.add("lm120_merge"); keys.add("lm120_share");
            if (!"downloaded".equals(l.kind)) keys.add("lm120_pin");
            if (!Nv120List.chipsHere(l)) keys.add("lm120_filter");
            Nv147Hs.addRow(a, s, card, d, l, keys);

            LinearLayout cp = new LinearLayout(a);
            cp.setGravity(Gravity.CENTER);
            cp.setPadding(0, dp(a, 13), 0, dp(a, 13));
            cp.setBackground(Nv120Song.glass(a, s, s.tile, 26));
            cp.addView(new Nv120.Ico(a, "x", s.fg), new LinearLayout.LayoutParams(dp(a, 20), dp(a, 20)));
            TextView cancel = Nv120.tv(a, t("sm120_cancel"), 16f, s.fg, true);
            cancel.setPadding(dp(a, 8), 0, 0, 0);
            cp.addView(cancel);
            LinearLayout.LayoutParams cpl = new LinearLayout.LayoutParams(-1, -2); cpl.topMargin = dp(a, 10);
            card.addView(cp, cpl);
            cp.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { d.dismiss(); } });

            d.setContentView(root);
            Window w = d.getWindow();
            if (w != null) {
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                w.setBackgroundDrawable(new ColorDrawable(0));
                try { w.setStatusBarColor(0); w.setNavigationBarColor(s.trees); } catch (Throwable ignored) {}
                try {
                    int f = w.getDecorView().getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
                    if (!s.night) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR; else f &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                    w.getDecorView().setSystemUiVisibility(f);
                } catch (Throwable ignored) {}
            }
            d.show();
            scene.animate().alpha(1f).setDuration(220).start();
            card.setTranslationY(dp(a, 60)); card.setAlpha(0f);
            card.animate().translationY(0).alpha(1f).setDuration(240).start();
            return true;
        } catch (Throwable t) { Log.w(TAG, "own", t); return false; }
    }

    static Runnable songs(final Activity a, final Dialog d, final Nv120List.L l, final Nv120List.Cb<List<MediaMetadata>> cb) {
        return new Runnable() { public void run() { d.dismiss(); withSongs(a, l, cb); } };
    }

    static void withSongs(Activity a, Nv120List.L l, Nv120List.Cb<List<MediaMetadata>> cb) {
        Nv120List.withSongs(a, l, cb);
    }
}
