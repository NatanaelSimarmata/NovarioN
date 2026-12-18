package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.media3.exoplayer.offline.Download;
import androidx.media3.exoplayer.offline.DownloadService;
import com.metrolist.music.db.MusicDatabase;
import com.metrolist.music.db.entities.Song;
import com.metrolist.music.db.entities.SongEntity;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.models.MediaMetadataKt;
import com.metrolist.music.playback.DownloadUtil;
import java.util.List;
import java.util.Random;
import kotlin.jvm.functions.Function0;

/**
 * NovarioN 1.20 task 5: song ⋮ menu for songs that are not playing (Nova's mockup fb120-5-songmenu-mockup.jpg).
 * Glass card over a scenic scene drawn in code (no image assets): light themes = "Aurora" (sun over a lake),
 * dark themes = "Night Sky" (moon). Palettes: Emas Cahaya Bintang -> Cream, Ungu Hantu -> Black, Kayu Mawar -> White,
 * Mint Siber -> Darkteal, Kabut Batu -> Bluefrost; Dinamis / Bawaan -> same glass tinted with their own theme colours.
 * Layout: header (cover, title, artist • duration, like, chevron) / Play · Add to playlist · Share /
 * (Add to queue, Play next, Start radio) (Download, Pin to speed dial, Save to device) (View artist, View album, View in library)
 * (Details, Advanced: Edit title, Refetch, Add/Remove library, contextual removes, Copy link) / Cancel. Nothing twice.
 */
public final class Nv120Song {
    private Nv120Song() {}

    static final String TAG = "Nv120Song";
    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Nv120.dp(c, v); }

    /** Context of the row the menu was opened from. */
    static final class Ctx {
        String plId; long mapId = -1; Runnable after;      // our playlist page
        Object event;                                       // Metrolist history Event
        Object plSong;                                      // Metrolist PlaylistSong (local playlist screens)
    }

    // =================================================================== palettes
    static final class Sk {
        boolean night; int sky0, sky1, sky2, glow, mount0, mount1, trees, water, glass, glassLine, fg, fg2, tile;
    }

    static Sk sk(Context c) {
        int pal = Nv105Theme.P_SLATE;
        try { pal = Nv105Theme.pal(); } catch (Throwable ignored) {}
        Sk s = new Sk();
        switch (pal) {
            case Nv105Theme.P_GOLD: // Cream
                s.night = false; s.sky0 = 0xFFF2D6A8; s.sky1 = 0xFFF7C27A; s.sky2 = 0xFFFBE7C8; s.glow = 0xFFFFD27A;
                s.mount0 = 0xFFB98F6A; s.mount1 = 0xFF7A5B45; s.trees = 0xFF3E2E22; s.water = 0xFFE9C49A; s.glass = 0xFFFFF3E2; break;
            case Nv105Theme.P_GHOST: // Black
                s.night = true; s.sky0 = 0xFF020309; s.sky1 = 0xFF0B1024; s.sky2 = 0xFF1A2244; s.glow = 0xFFDCE6FF;
                s.mount0 = 0xFF1A2140; s.mount1 = 0xFF0E1328; s.trees = 0xFF05070F; s.water = 0xFF0B1228; s.glass = 0xFF0E1222; break;
            case Nv105Theme.P_ROSE: // White
                s.night = false; s.sky0 = 0xFFCFE0F2; s.sky1 = 0xFFEAF2FB; s.sky2 = 0xFFFFFFFF; s.glow = 0xFFFFF6D8;
                s.mount0 = 0xFF9DB2C8; s.mount1 = 0xFF6F86A0; s.trees = 0xFF2D3D4F; s.water = 0xFFDCE8F4; s.glass = 0xFFF8FAFD; break;
            case Nv105Theme.P_MINT: // Darkteal
                s.night = true; s.sky0 = 0xFF00191C; s.sky1 = 0xFF013236; s.sky2 = 0xFF014D4E; s.glow = 0xFF7FF5E0;
                s.mount0 = 0xFF0B3B3E; s.mount1 = 0xFF042A2D; s.trees = 0xFF011416; s.water = 0xFF02393B; s.glass = 0xFF05302F; break;
            case Nv105Theme.P_SLATE: // Bluefrost
                s.night = false; s.sky0 = 0xFF8FB8DF; s.sky1 = 0xFFB6D3EB; s.sky2 = 0xFFE6F1FA; s.glow = 0xFFFFFFFF;
                s.mount0 = 0xFF8AA8C6; s.mount1 = 0xFF5D7C9C; s.trees = 0xFF22384F; s.water = 0xFFC9DDF0; s.glass = 0xFFE9F2FA; break;
            default: { // Dinamis / Bawaan: their own theme colours
                Nv120.Th th = Nv120.th(c);
                s.night = th.dark;
                int acc = th.acc;
                if (s.night) {
                    s.sky0 = Nv120.mix(th.bg, 0xFF000000, 0.5f); s.sky1 = th.bg; s.sky2 = Nv120.mix(th.bg, acc, 0.35f); s.glow = Nv120.mix(acc, 0xFFFFFFFF, 0.6f);
                    s.mount0 = Nv120.mix(th.bg, acc, 0.22f); s.mount1 = Nv120.mix(th.bg, 0xFF000000, 0.3f); s.trees = Nv120.mix(th.bg, 0xFF000000, 0.7f);
                    s.water = Nv120.mix(th.bg, acc, 0.18f); s.glass = Nv120.mix(th.bg, 0xFF000000, 0.25f);
                } else {
                    s.sky0 = Nv120.mix(acc, 0xFFFFFFFF, 0.45f); s.sky1 = Nv120.mix(acc, 0xFFFFFFFF, 0.7f); s.sky2 = th.bg; s.glow = Nv120.mix(acc, 0xFFFFFFFF, 0.5f);
                    s.mount0 = Nv120.mix(acc, 0xFF808080, 0.45f); s.mount1 = Nv120.mix(acc, 0xFF000000, 0.45f); s.trees = Nv120.mix(acc, 0xFF000000, 0.75f);
                    s.water = Nv120.mix(acc, 0xFFFFFFFF, 0.6f); s.glass = Nv120.mix(th.bg, 0xFFFFFFFF, 0.5f);
                }
            }
        }
        s.glass |= 0xFF000000;
        // glass surfaces are 92% opaque over our own scene: text colour is checked against the darkest and lightest result
        int gA = Nv120.mix(s.glass, s.trees, 0.08f), gB = Nv120.mix(s.glass, s.sky2, 0.08f);
        int fg = Nv120.on(s.glass);
        s.fg = Nv120.contrast(fg, gA) >= 4.5 && Nv120.contrast(fg, gB) >= 4.5 ? fg : Nv120.on(gA);
        s.fg2 = s.fg;
        for (float f = 0.30f; f > 0.01f; f -= 0.04f) {
            int x = Nv120.mix(s.fg, s.glass, f);
            if (Nv120.contrast(x, gA) >= 4.6 && Nv120.contrast(x, gB) >= 4.6) { s.fg2 = x; break; }
        }
        s.glassLine = s.night ? 0x40FFFFFF : 0x30FFFFFF;
        s.tile = Nv120.mix(s.glass, s.fg, 0.06f);
        return s;
    }

    // =================================================================== scenic background (procedural)
    static final class Scene extends View {
        final Sk s;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        Scene(Context c, Sk s) { super(c); this.s = s; }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w == 0 || h == 0) return;
            p.setShader(new LinearGradient(0, 0, 0, h * 0.62f, new int[]{s.sky0, s.sky1, s.sky2}, null, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            float hz = h * 0.60f;
            Random r = new Random(7);
            if (s.night) {
                p.setColor(0xFFFFFFFF);
                for (int i = 0; i < 90; i++) {
                    p.setAlpha(60 + r.nextInt(170));
                    c.drawCircle(r.nextFloat() * w, r.nextFloat() * hz * 0.8f, 0.6f + r.nextFloat() * 1.8f, p);
                }
                p.setAlpha(255);
                float mx = w * 0.78f, my = h * 0.12f, mr = Math.min(w, h) * 0.075f;
                p.setShader(new RadialGradient(mx, my, mr * 3.2f, new int[]{Nv120.alpha(s.glow, 0x66), Nv120.alpha(s.glow, 0)}, null, Shader.TileMode.CLAMP));
                c.drawCircle(mx, my, mr * 3.2f, p);
                p.setShader(new RadialGradient(mx - mr * 0.3f, my - mr * 0.3f, mr * 1.2f, new int[]{0xFFFFFFFF, Nv120.mix(s.glow, 0xFF9AA4B8, 0.4f)}, null, Shader.TileMode.CLAMP));
                c.drawCircle(mx, my, mr, p);
                p.setShader(null);
            } else {
                float sx = w * 0.62f, sy = hz - h * 0.03f, sr = Math.min(w, h) * 0.06f;
                p.setShader(new RadialGradient(sx, sy, sr * 6f, new int[]{Nv120.alpha(s.glow, 0xCC), Nv120.alpha(s.glow, 0)}, null, Shader.TileMode.CLAMP));
                c.drawCircle(sx, sy, sr * 6f, p);
                p.setShader(null);
                p.setColor(Nv120.mix(s.glow, 0xFFFFFFFF, 0.4f));
                c.drawCircle(sx, sy, sr, p);
                p.setColor(0xFFFFFFFF);
                for (int i = 0; i < 5; i++) {
                    p.setAlpha(70 + r.nextInt(70));
                    float cx = r.nextFloat() * w, cy = h * (0.08f + r.nextFloat() * 0.28f), cw = w * (0.18f + r.nextFloat() * 0.2f);
                    c.drawOval(cx - cw, cy - cw * 0.16f, cx + cw, cy + cw * 0.16f, p);
                }
                p.setAlpha(255);
            }
            ridge(c, w, hz, h * 0.20f, s.mount0, 3);
            ridge(c, w, hz, h * 0.11f, s.mount1, 11);
            // lake
            p.setShader(new LinearGradient(0, hz, 0, h, new int[]{s.water, Nv120.mix(s.water, s.trees, 0.55f)}, null, Shader.TileMode.CLAMP));
            c.drawRect(0, hz, w, h, p);
            p.setShader(null);
            p.setColor(Nv120.alpha(s.glow, s.night ? 0x55 : 0x88));
            p.setStrokeWidth(Math.max(1f, h * 0.002f));
            for (int i = 0; i < 14; i++) {
                float y = hz + (h - hz) * (0.06f + i * 0.065f), half = w * (0.18f - i * 0.009f);
                float cx = s.night ? w * 0.78f : w * 0.62f;
                c.drawLine(cx - half, y, cx + half, y, p);
            }
            // pines on both sides
            p.setColor(s.trees);
            for (int i = 0; i < 9; i++) {
                tree(c, w * (0.01f + i * 0.035f), hz + h * 0.012f, h * (0.10f + (i % 3) * 0.035f) * (1.25f - i * 0.05f));
                tree(c, w * (0.99f - i * 0.04f), hz + h * 0.012f, h * (0.12f + ((i + 1) % 3) * 0.03f) * (1.2f - i * 0.05f));
            }
        }

        void ridge(Canvas c, int w, float base, float amp, int col, int seed) {
            Random r = new Random(seed);
            path.reset();
            path.moveTo(0, base);
            int n = 7;
            for (int i = 0; i <= n; i++) {
                float x = w * i / (float) n;
                float y = base - amp * (0.35f + r.nextFloat() * 0.65f);
                path.lineTo(x - w / (2f * n), base - amp * 0.2f * r.nextFloat());
                path.lineTo(x, y);
            }
            path.lineTo(w, base); path.close();
            p.setColor(col);
            c.drawPath(path, p);
        }

        void tree(Canvas c, float x, float base, float ht) {
            float wd = ht * 0.34f;
            path.reset();
            for (int k = 0; k < 3; k++) {
                float top = base - ht + k * ht * 0.22f, bot = base - ht * 0.35f + k * ht * 0.18f, ww = wd * (0.55f + k * 0.25f);
                path.moveTo(x, top); path.lineTo(x + ww, bot); path.lineTo(x - ww, bot); path.close();
            }
            c.drawPath(path, p);
            c.drawRect(x - wd * 0.06f, base - ht * 0.2f, x + wd * 0.06f, base, p);
        }
    }

    // =================================================================== hooks
    static volatile String lastId;
    static volatile long lastAt;
    static volatile Dialog dlg;

    /** First in SongMenu(Song, Event, PlaylistSong, …, onDismiss, …). true = shown here, Metrolist's menu is skipped. */
    public static boolean open(Object song, Object event, Object plSong, final Function0 onDismiss) {
        try {
            final Activity a = NvCtx.activity();
            if (a == null || !(song instanceof Song)) return false;
            final Song s = (Song) song;
            dismissLater(onDismiss);
            if (dupe(s.song.id)) return true;
            final Ctx x = new Ctx();
            x.event = event; x.plSong = plSong;
            final MediaMetadata md = MediaMetadataKt.toMediaMetadata(s);
            NvUtil.MAIN.post(new Runnable() { public void run() { show(a, md, x); } });
            return true;
        } catch (Throwable t) { Log.w(TAG, "open", t); return false; }
    }

    /** First in YouTubeSongMenu(SongItem, onDismiss, …). */
    public static boolean openYt(Object item, final Function0 onDismiss) {
        try {
            final Activity a = NvCtx.activity();
            if (a == null || !(item instanceof com.metrolist.innertube.models.SongItem)) return false;
            final MediaMetadata md = MediaMetadataKt.toMediaMetadata((com.metrolist.innertube.models.SongItem) item);
            dismissLater(onDismiss);
            if (dupe(md.id)) return true;
            NvUtil.MAIN.post(new Runnable() { public void run() { show(a, md, new Ctx()); } });
            return true;
        } catch (Throwable t) { Log.w(TAG, "openYt", t); return false; }
    }

    static boolean dupe(String id) {
        long now = System.currentTimeMillis();
        boolean d = id != null && id.equals(lastId) && now - lastAt < 1500;
        lastId = id; lastAt = now;
        return d;
    }

    static void dismissLater(final Function0 f) {
        if (f == null) return;
        NvUtil.MAIN.post(new Runnable() { public void run() { try { f.invoke(); } catch (Throwable ignored) {} } });
    }

    // =================================================================== the sheet
    static final class St { boolean liked, inLib, downloaded, pinned, cached; Song song; }

    static void show(final Activity a, final MediaMetadata md, final Ctx x) {
        if (md == null) return;
        Nv120Pl.dismiss(dlg);
        final Sk s = sk(a);
        final Dialog d = new Dialog(a, android.R.style.Theme_Translucent_NoTitleBar);
        dlg = d;
        FrameLayout root = new FrameLayout(a);
        final Scene scene = new Scene(a, s);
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
        outer.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });

        final LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        card.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
        card.setBackground(glass(a, s, Nv120.alpha(s.glass, 0xD8), 30));
        outer.addView(card, new LinearLayout.LayoutParams(-1, -2));

        // ---- header
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(a, 4), dp(a, 2), dp(a, 2), dp(a, 10));
        ImageView cov = new ImageView(a);
        cov.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cov.setBackground(Nv120.box(s.tile, dp(a, 16), 0, 0));
        cov.setClipToOutline(true);
        try { NvUtil.image(cov, md.thumbnailUrl, 240); } catch (Throwable ignored) {}
        head.addView(cov, new LinearLayout.LayoutParams(dp(a, 68), dp(a, 68)));
        LinearLayout tt = Nv120Pl.col(a);
        tt.addView(Nv120.one(a, md.title, 18f, s.fg, true));
        String sub = Nv119Menu.artists(md);
        if (md.duration > 0) sub = (sub.length() > 0 ? sub + " • " : "") + Nv120.dur(md.duration);
        tt.addView(Nv120.one(a, sub, 14f, s.fg2, false));
        LinearLayout.LayoutParams ttl = new LinearLayout.LayoutParams(0, -2, 1f); ttl.leftMargin = dp(a, 14); ttl.rightMargin = dp(a, 6);
        head.addView(tt, ttl);
        final Nv120.Ico heart = new Nv120.Ico(a, "heart", s.fg);
        heart.setPadding(dp(a, 9), dp(a, 9), dp(a, 9), dp(a, 9));
        heart.setContentDescription(t("sm120_like"));
        heart.setBackground(Nv120.box(Nv120.alpha(s.tile, 0xFF), dp(a, 21), s.glassLine, dp(a, 1)));
        head.addView(heart, new LinearLayout.LayoutParams(dp(a, 42), dp(a, 42)));
        Nv120.Ico chev = new Nv120.Ico(a, "down", s.fg);
        chev.setPadding(dp(a, 9), dp(a, 9), dp(a, 9), dp(a, 9));
        chev.setContentDescription(Nv105T.t("tx152_close"));
        chev.setBackground(Nv120.box(Nv120.alpha(s.tile, 0xFF), dp(a, 21), s.glassLine, dp(a, 1)));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(dp(a, 42), dp(a, 42)); cl.leftMargin = dp(a, 8);
        head.addView(chev, cl);
        chev.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        card.addView(head);

        // ---- tiles
        LinearLayout tiles = new LinearLayout(a);
        String[][] tl = {{"play", "sm120_play"}, {"addpl", "pm119_addpl"}, {"share", "sm120_share"}};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            LinearLayout tile = Nv120Pl.col(a);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(a, 6), dp(a, 12), dp(a, 6), dp(a, 12));
            tile.setBackground(glass(a, s, s.tile, 18));
            tile.addView(new Nv120.Ico(a, tl[i][0], s.fg), new LinearLayout.LayoutParams(dp(a, 26), dp(a, 26)));
            TextView lb = Nv120.one(a, t(tl[i][1]), 13.5f, s.fg, false);
            lb.setGravity(Gravity.CENTER);
            lb.setPadding(0, dp(a, 6), 0, 0);
            tile.addView(lb, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i > 0) lp.leftMargin = dp(a, 8);
            tiles.addView(tile, lp);
            tile.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                d.dismiss();
                if (k == 0) { java.util.ArrayList<MediaMetadata> l = new java.util.ArrayList<MediaMetadata>(); l.add(md); Nv120.playAll(md.title, l, 0, false); }
                else if (k == 1) Nv119Menu.addToPlaylist(a, md);
                else share(a, md);
            }});
        }
        card.addView(tiles);

        // ---- groups (state-dependent labels filled in once the DB answered)
        final St st = new St();
        final LinearLayout groups = Nv120Pl.col(a);
        card.addView(groups);
        TextView cancel = Nv120.tv(a, "", 16f, s.fg, true);
        LinearLayout cp = new LinearLayout(a);
        cp.setGravity(Gravity.CENTER);
        cp.setPadding(0, dp(a, 13), 0, dp(a, 13));
        cp.setBackground(glass(a, s, s.tile, 26));
        cp.addView(new Nv120.Ico(a, "x", s.fg), new LinearLayout.LayoutParams(dp(a, 20), dp(a, 20)));
        cancel.setText(t("sm120_cancel"));
        cancel.setPadding(dp(a, 8), 0, 0, 0);
        cp.addView(cancel);
        LinearLayout.LayoutParams cpl = new LinearLayout.LayoutParams(-1, -2); cpl.topMargin = dp(a, 10);
        card.addView(cp, cpl);
        cp.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });

        buildGroups(a, d, s, groups, md, x, st);
        heart.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            final boolean now = !st.liked;
            st.liked = now;
            heart.set(now ? "heartf" : "heart", s.fg);
            heart.setContentDescription(t(now ? "sm120_unlike" : "sm120_like"));
            Nv120.IO.execute(new Runnable() { public void run() { like(md); } });
        }});
        Nv120.IO.execute(new Runnable() { public void run() {
            load(md, st);
            NvUtil.MAIN.post(new Runnable() { public void run() {
                heart.set(st.liked ? "heartf" : "heart", s.fg);
                heart.setContentDescription(t(st.liked ? "sm120_unlike" : "sm120_like"));
                buildGroups(a, d, s, groups, md, x, st);
            }});
        }});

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

    static GradientDrawable glass(Context c, Sk s, int fill, float r) {
        GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.TL_BR,
                new int[]{Nv120.alpha(Nv120.mix(fill, 0xFFFFFFFF, s.night ? 0.06f : 0.18f), (fill >>> 24) | 0), fill});
        // keep both stops at least 85% opaque
        int aA = Math.max(0xD8, fill >>> 24);
        g.setColors(new int[]{Nv120.alpha(Nv120.mix(fill, 0xFFFFFFFF, s.night ? 0.06f : 0.18f), aA), Nv120.alpha(fill, aA)});
        g.setCornerRadius(dp(c, r));
        g.setStroke(Math.max(1, dp(c, 1)), s.glassLine);
        return g;
    }

    static void buildGroups(final Activity a, final Dialog d, final Sk s, LinearLayout groups, final MediaMetadata md, final Ctx x, final St st) {
        groups.removeAllViews();
        final String artistId = artistId(md);
        final String albumId = md.album == null ? null : md.album.id;
        LinearLayout g1 = group(a, s, groups);
        item(a, s, g1, "queue", t("lm120_queue"), new Runnable() { public void run() { d.dismiss(); java.util.ArrayList<MediaMetadata> l = new java.util.ArrayList<MediaMetadata>(); l.add(md); Nv120.addQueue(l); } }, false);
        item(a, s, g1, "next", t("lm120_next"), new Runnable() { public void run() { d.dismiss(); java.util.ArrayList<MediaMetadata> l = new java.util.ArrayList<MediaMetadata>(); l.add(md); Nv120.playNext(l); } }, true);
        item(a, s, g1, "radio", t("sm120_radio"), new Runnable() { public void run() { d.dismiss(); Nv120.radio(md); } }, true);

        LinearLayout g2 = group(a, s, groups);
        item(a, s, g2, "download", t(st.downloaded ? "pm119_dl_rm" : "pm119_dl"), new Runnable() { public void run() {
            d.dismiss();
            try {
                if (st.downloaded) DownloadService.sendRemoveDownload(a, md.id);
                else { DownloadUtil u = Nv105Dl.util(); if (u != null) { u.download(md); NvUtil.toast(t("pm119_dl_go")); } }
            } catch (Throwable t) { Log.w(TAG, "dl", t); }
        }}, false);
        item(a, s, g2, "pin", t(st.pinned ? "sm120_unpin" : "sm120_pin"), new Runnable() { public void run() {
            d.dismiss();
            Nv120.IO.execute(new Runnable() { public void run() {
                if (st.pinned) Nv120.unpin(md.id);
                else Nv120.pin(md.id, md.title, Nv119Menu.artists(md), md.thumbnailUrl, "SONG", albumId, md.album == null ? null : md.album.title);
                NvUtil.toast(t(st.pinned ? "lm120_unpin" : "lm120_pinned"));
            }});
        }}, true);
        if (st.downloaded || st.cached) item(a, s, g2, "save", t("sm120_save"), new Runnable() { public void run() {
            d.dismiss();
            try { Nv119.saveAsync(a, Nv105Dl.util(), md.id); } catch (Throwable t) { Log.w(TAG, "save", t); }
        }}, true);

        LinearLayout g3 = group(a, s, groups);
        item(a, s, g3, "artist", t("sm120_artist"), new Runnable() { public void run() {
            d.dismiss();
            if (artistId == null) { NvUtil.toast(t("sm120_no_artist")); return; }
            Nv119Menu.nav("artist/" + artistId);
        }}, false);
        if (albumId != null) item(a, s, g3, "library", t("pm119_album"), new Runnable() { public void run() {
            d.dismiss();
            if (!Nv119Menu.nav("album/" + albumId)) {
                try { a.startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://music.youtube.com/browse/" + albumId))); } catch (Throwable ignored) {}
            }
        }}, true);
        item(a, s, g3, "person", t("sm120_inlib"), new Runnable() { public void run() {
            d.dismiss();
            Nv119Menu.nav("library");
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() { Nv110Lib.select(com.metrolist.music.constants.LibraryFilter.SONGS); } }, 350);
        }}, true);

        LinearLayout g4 = group(a, s, groups);
        item(a, s, g4, "info", t("sm120_details"), new Runnable() { public void run() { details(a, s, md, st); } }, false);
        item(a, s, g4, "gear", t("sm120_adv"), new Runnable() { public void run() { advanced(a, d, s, md, x, st); } }, true);
    }

    static LinearLayout group(Context c, Sk s, LinearLayout parent) {
        LinearLayout g = Nv120Pl.col(c);
        g.setBackground(glass(c, s, s.tile, 20));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(c, 10);
        parent.addView(g, lp);
        return g;
    }

    static void item(Context c, Sk s, LinearLayout g, String icon, String label, final Runnable r, boolean divider) {
        if (divider) {
            View line = new View(c);
            line.setBackgroundColor(Nv120.alpha(s.fg, 0x22));
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1) / 2 + 1)); ll.leftMargin = dp(c, 58);
            g.addView(line, ll);
        }
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(c, 18), dp(c, 12), dp(c, 16), dp(c, 12));
        row.setMinimumHeight(dp(c, 50));
        row.addView(new Nv120.Ico(c, icon, s.fg), new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24)));
        TextView tv = Nv120.one(c, label, 16f, s.fg, false);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(c, 16);
        row.addView(tv, tl);
        row.setBackground(Nv120Pl.ripple(c));
        row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); } });
        g.addView(row);
    }

    static String artistId(MediaMetadata md) {
        try { for (Object o : md.artists) { MediaMetadata.Artist ar = (MediaMetadata.Artist) o; if (ar.id != null) return ar.id; } } catch (Throwable ignored) {}
        return null;
    }

    static void load(MediaMetadata md, St st) {
        try {
            MusicDatabase db = Nv120.db();
            Song s = db == null ? null : db.getSongByIdBlocking(md.id);
            st.song = s;
            if (s != null) { st.liked = s.song.liked; st.inLib = s.song.inLibrary != null; st.downloaded = s.song.isDownloaded; }
        } catch (Throwable ignored) {}
        try {
            DownloadUtil u = Nv105Dl.util();
            if (u != null) { Download x = Nv119.get(u, md.id); if (x != null && x.state == 3) st.downloaded = true; }
        } catch (Throwable ignored) {}
        st.pinned = Nv120.isPinned(md.id);
    }

    static void like(MediaMetadata md) {
        try {
            MusicDatabase db = Nv120.db();
            if (db == null) return;
            Song s = db.getSongByIdBlocking(md.id);
            if (s == null) { db.insert(md, Nv119Menu.SAME); s = db.getSongByIdBlocking(md.id); }
            if (s != null) db.update(s.song.toggleLike(true));
        } catch (Throwable t) { Log.w(TAG, "like", t); }
    }

    static void share(Activity a, MediaMetadata md) {
        try {
            String art = Nv119Menu.artists(md);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, md.title + (art.length() > 0 ? " — " + art : "") + "\nhttps://music.youtube.com/watch?v=" + md.id);
            a.startActivity(Intent.createChooser(i, md.title));
        } catch (Throwable t) { Log.w(TAG, "share", t); }
    }

    // =================================================================== Details / Advanced
    static Dialog glassSheet(Activity a, Sk s, View content) {
        Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sc = new ScrollView(a);
        sc.addView(content);
        float r = dp(a, 26);
        GradientDrawable bg = new Nv225Gd();
        bg.setColor(s.glass);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sc.setBackground(bg);
        d.setContentView(sc);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.35f);
        }
        return d;
    }

    static void details(Activity a, Sk s, MediaMetadata md, St st) {
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(dp(a, 22), dp(a, 20), dp(a, 22), dp(a, 22));
        c.addView(Nv120.tv(a, t("sm120_details"), 19f, s.fg, true));
        String[][] f = {
                {t("sm120_d_title"), md.title},
                {t("sm120_d_artist"), Nv119Menu.artists(md)},
                {t("sm120_d_album"), md.album == null ? null : md.album.title},
                {t("sm120_d_len"), md.duration > 0 ? Nv120.dur(md.duration) : null},
                {t("sm120_d_year"), st.song != null && st.song.song.year != null ? String.valueOf(st.song.song.year) : null},
                {t("sm120_d_plays"), st.song != null && st.song.song.totalPlayTime > 0 ? Nv120.dur(st.song.song.totalPlayTime / 1000) : null},
                {t("sm120_d_id"), md.id}};
        for (String[] r : f) {
            if (r[1] == null || r[1].length() == 0) continue;
            TextView k = Nv120.tv(a, r[0], 13f, s.fg2, false);
            k.setPadding(0, dp(a, 12), 0, 0);
            c.addView(k);
            TextView v = Nv120.tv(a, r[1], 16f, s.fg, false);
            v.setTextIsSelectable(true);
            c.addView(v);
        }
        // 255: statistik asli YouTube (subscriber/like/dislike/share/views/tanggal/komentar)
        LinearLayout stats = new LinearLayout(a);
        stats.setOrientation(LinearLayout.VERTICAL);
        c.addView(stats);
        Nv255Detail.attach(a, stats, md, 0, s.fg2, s.fg, 13f, 16f, false, 0, 12, 0);
        glassSheet(a, s, c).show();
    }

    static void advanced(final Activity a, final Dialog main, final Sk s, final MediaMetadata md, final Ctx x, final St st) {
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(dp(a, 10), dp(a, 14), dp(a, 10), dp(a, 16));
        TextView h = Nv120.tv(a, t("sm120_adv"), 19f, s.fg, true);
        h.setPadding(dp(a, 12), 0, 0, dp(a, 6));
        c.addView(h);
        final Dialog[] d = new Dialog[1];
        LinearLayout g = group(a, s, c);
        item(a, s, g, "edit", t("sm120_edit"), new Runnable() { public void run() {
            Nv120Pl.dismiss(d[0]); main.dismiss();
            Nv120Pl.ask(a, t("sm120_edit"), t("sm120_d_title"), md.title, t("pl120_done"), new Nv120List.Cb<String>() { public void on(final String v) {
                Nv120.IO.execute(new Runnable() { public void run() {
                    ensureSong(md);
                    if (Nv120.w1("UPDATE song SET title = ? WHERE id = ?", v, md.id)) NvUtil.toast(t("pl120_saved"));
                }});
            }});
        }}, false);
        item(a, s, g, "refresh", t("sm120_refetch"), new Runnable() { public void run() {
            Nv120Pl.dismiss(d[0]); main.dismiss();
            Nv120.IO.execute(new Runnable() { public void run() { refetch(md); } });
        }}, true);
        item(a, s, g, "library", t(st.inLib ? "pm119_lib_rm" : "pm119_lib_add"), new Runnable() { public void run() {
            Nv120Pl.dismiss(d[0]); main.dismiss();
            Nv120.IO.execute(new Runnable() { public void run() {
                try {
                    MusicDatabase db = Nv120.db();
                    if (db == null) return;
                    Song so = db.getSongByIdBlocking(md.id);
                    if (so == null) { db.insert(md, Nv119Menu.SAME); so = db.getSongByIdBlocking(md.id); }
                    if (so != null) db.update(SongEntity.toggleLibrary$default(so.song));
                } catch (Throwable t) { Log.w(TAG, "lib", t); }
            }});
        }}, true);
        item(a, s, g, "share", t("pm119_copy"), new Runnable() { public void run() {
            Nv120Pl.dismiss(d[0]);
            try {
                ((android.content.ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE))
                        .setPrimaryClip(android.content.ClipData.newPlainText("NovarioN", "https://music.youtube.com/watch?v=" + md.id));
                NvUtil.toast(t("pm119_copied"));
            } catch (Throwable ignored) {}
        }}, true);
        if (x.plId != null && x.mapId >= 0) item(a, s, g, "trash", t("pl120_rm"), new Runnable() { public void run() {
            Nv120Pl.dismiss(d[0]); main.dismiss();
            Nv120.IO.execute(new Runnable() { public void run() {
                Nv120.removeMap(x.mapId, x.plId);
                if (x.after != null) NvUtil.MAIN.post(x.after);
            }});
        }}, true);
        else if (x.plSong instanceof com.metrolist.music.db.entities.PlaylistSong) item(a, s, g, "trash", t("pl120_rm"), new Runnable() { public void run() {
            Nv120Pl.dismiss(d[0]); main.dismiss();
            final com.metrolist.music.db.entities.PlaylistSong ps = (com.metrolist.music.db.entities.PlaylistSong) x.plSong;
            Nv120.IO.execute(new Runnable() { public void run() {
                try { MusicDatabase db = Nv120.db(); if (db != null) db.delete(ps.map); } catch (Throwable t) { Log.w(TAG, "rm map", t); }
            }});
        }}, true);
        if (x.event instanceof com.metrolist.music.db.entities.Event) item(a, s, g, "trash", t("sm120_hist_rm"), new Runnable() { public void run() {
            Nv120Pl.dismiss(d[0]); main.dismiss();
            final com.metrolist.music.db.entities.Event ev = (com.metrolist.music.db.entities.Event) x.event;
            Nv120.IO.execute(new Runnable() { public void run() {
                try { MusicDatabase db = Nv120.db(); if (db != null) db.delete(ev); } catch (Throwable t) { Log.w(TAG, "rm hist", t); }
            }});
        }}, true);
        d[0] = glassSheet(a, s, c);
        d[0].show();
    }

    static void ensureSong(MediaMetadata md) {
        try { MusicDatabase db = Nv120.db(); if (db != null && db.getSongByIdBlocking(md.id) == null) db.insert(md, Nv119Menu.SAME); } catch (Throwable ignored) {}
    }

    /** Refetch: title / thumbnail / duration / album from YouTube Music (search by video id). */
    static void refetch(MediaMetadata md) {
        try {
            ensureSong(md);
            NvYtm.Item hit = null;
            for (NvYtm.Item i : NvYtm.searchSongs(md.id)) if (md.id.equals(i.id)) { hit = i; break; }
            if (hit == null) { NvUtil.toast(NvText.t("imp_fail")); return; }
            Nv120.w1("UPDATE song SET title = ?, thumbnailUrl = COALESCE(?, thumbnailUrl), duration = CASE WHEN ? > 0 THEN ? ELSE duration END, "
                            + "albumId = COALESCE(?, albumId), albumName = COALESCE(?, albumName) WHERE id = ?",
                    hit.title == null ? md.title : hit.title, hit.thumb, hit.duration, hit.duration, hit.albumId, hit.albumName, md.id);
            NvUtil.toast(t("sm120_refetched"));
        } catch (Throwable t) { Log.w(TAG, "refetch", t); NvUtil.toast(NvText.t("imp_fail")); }
    }
}
