package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import androidx.compose.runtime.Composer;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import androidx.media3.common.Format;
import androidx.media3.common.Tracks;
import androidx.media3.exoplayer.ExoPlayerImpl;
import androidx.media3.exoplayer.offline.Download;
import com.metrolist.music.playback.DownloadUtil;
import java.lang.ref.WeakReference;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN Truth Final r7 (worker pl) #11 — player quality + network badge on ALL player views.
 *
 * Shows the ACTUAL playing quality plus a Wi-Fi or mobile-data icon while
 * streaming. 306 (Nova 2026-12-17 13:04): badge per mode — Kartu keeps Medium/High/Lossless
 * (card-back sticker, as before); Piringan/Clasic show Lossless only, Medium/High hidden
 * (Nv158PlPure.showBadge; display gate only, quality/download logic unchanged). Every
 * badgeW/drawBadge caller states its surface explicitly (kartu=true/false); the shared
 * landscape + Compose surfaces follow the effective chosen view (kartu306()).
 * No network icon for downloads / local files / own lossless file.
 * r14 (Nova 2026-12-13 17:44, tasks/r14-badge-position.jpg): Audio/Video badge sits centred between
 * the elapsed and remaining time labels under the progress bar (was a right-side overlay at ~52%
 * height, overlapping the title-row ⋮). Vinyl portrait badge unchanged.
 *
 * Quality source (honest, reuses the r2 logic): Nv152Aq.badgeKind() + the per-song decision tier
 * (Nv152Aq.DEC), the current-network tier before a decision exists (Nv146Aq.currentTier), and for
 * local/downloaded files the decoder format of the playing track (ExoPlayer tracks) with a
 * size/duration estimate for Musik lokal. Pure mapping in Nv158PlPure.
 *
 * Rendering: drawn inside the vinyl/landscape overlay (Nv145PlView calls drawBadge; landscape now
 * centred in its times row too), and for the Audio/Video views as an AndroidView emitted by badge()
 * between the two time Texts of PlayerKt.PlayerProgressSection (patch165_badge.py) — the Row is
 * SpaceBetween/CenterVertically, so the pill is centred between the labels at any display size.
 * step() (from Nv145Pl.step) only gates visibility to the Audio/Video layout and refreshes the view.
 * State is re-polled at most every 700 ms (network + download lookup are cached), so track/network
 * changes update the badge within about a second.
 */
public final class Nv158Pl {
    private Nv158Pl() {}
    static final String TAG = "Nv158Pl";

    static {
        Nv105T.p("pl158_cd", "Audio quality", "Kualitas audio", "Qualité audio", "Hangminőség", "音質", "音訊品質");
    }

    // ================================================================== state (polled, cached)
    static volatile int quality = Nv158PlPure.Q_NONE;
    static volatile int net = Nv158PlPure.NET_NONE;
    static long pollAt;
    static String dlId; static boolean dlDone; static long dlAt;

    /** Re-read the badge state if stale (>700 ms). Cheap; safe on the main thread every controller step/frame. */
    static void poll(Context c) {
        long now = SystemClock.uptimeMillis();
        if (now - pollAt < 700) return;
        pollAt = now;
        try { read(c); } catch (Throwable t) { Log.w(TAG, "poll", t); }
    }

    static void read(Context c) {
        // r9-pl: identity from the player's actual current item (all queues incl. search results),
        // not from Nv152Aq.curId/badgeKind() — that listener state is never registered on the Medium
        // tier / for downloaded first songs / after a player-instance change, which hid the badge
        // for streamed songs (r8 item 5). curId is only a fallback; a playing item is never B_NONE.
        ExoPlayerImpl p = Nv119Menu.player();
        String playerId = p != null && p.getCurrentMediaItem() != null ? p.getCurrentMediaItem().mediaId : null;
        String id = Nv160PlPure.pickId(playerId, Nv152Aq.curId);
        if (id == null) { quality = Nv158PlPure.Q_NONE; net = Nv158PlPure.NET_NONE; return; }
        try { Nv152Aq.ensureListener(); } catch (Throwable ignored) {}   // r9-pl: keep curId/meta honest too
        Nv152AqPure.Dec d = Nv152Aq.DEC.get(id);
        int kind = Nv160PlPure.kindFor(id, d != null, d == null ? Nv160PlPure.DEC_YT : d.src, d != null && d.failed);
        int decTier = d == null || d.failed ? -1 : d.tier;
        boolean local = id.startsWith("LOCAL_") || id.startsWith("nvl:");
        boolean ownFile = d != null && !d.failed && d.src == Nv152AqPure.SRC_LOCAL;
        boolean downloaded = !local && !ownFile && kind != Nv152Aq.B_LOSSLESS && isDownloaded(id);
        int src = local ? Nv158PlPure.SRC_LOCAL
                : ownFile ? Nv158PlPure.SRC_OWNFILE
                : downloaded ? Nv158PlPure.SRC_DOWNLOAD : Nv158PlPure.SRC_STREAM;
        // actual decoder format (local / download honesty; streaming labels come from the decision)
        boolean codecLossless = false;
        int kbps = 0;
        if (src != Nv158PlPure.SRC_STREAM || kind == Nv152Aq.B_LOCALFILE) {
            Format f = audioFormat(p);
            if (f != null) {
                codecLossless = Nv158PlPure.losslessCodec(f.sampleMimeType) || Nv158PlPure.losslessCodec(f.codecs)
                        || Nv158PlPure.losslessCodec(f.containerMimeType);
                int br = f.bitrate > 0 ? f.bitrate : f.averageBitrate;
                if (br > 0) kbps = br / 1000;
            }
            if (local && !codecLossless) {
                // Musik lokal snapshot: extension + size/duration estimate
                for (Nv149LmLib.Song s : Nv149LmLib.SONGS) {
                    if (id.equals(s.id)) {
                        codecLossless = Nv158PlPure.losslessExt(s.name);
                        if (kbps <= 0) kbps = Nv158PlPure.kbps(s.size, s.durMs);
                        break;
                    }
                }
                // 319: unduhan sampler Nova tampil High — file di luar snapshot Musik lokal
                // (folder Download belum terscan / id beda) tidak ketemu di atas. Ekstensi
                // URI/judul item yang sedang diputar + bitrate decoder adalah buktinya:
                // >=512 kbps tidak mungkin MP3/AAC/Opus (maks 320/320/510).
                if (!codecLossless) {
                    try {
                        androidx.media3.common.MediaItem ci = p == null ? null : p.getCurrentMediaItem();
                        String uri = ci != null && ci.localConfiguration != null && ci.localConfiguration.uri != null
                                ? ci.localConfiguration.uri.toString() : null;
                        String ttl = ci != null && ci.mediaMetadata != null ? String.valueOf(ci.mediaMetadata.title) : null;
                        codecLossless = Nv158PlPure.losslessExt(uri) || Nv158PlPure.losslessExt(ttl) || kbps >= 512;
                    } catch (Throwable ignored) {}
                }
            }
        }
        quality = Nv158PlPure.quality(kind, decTier, Nv146Aq.currentTier(), src, codecLossless, kbps);
        // network transport (only meaningful while streaming; pure rule decides). r9-pl: when the
        // active network hides its transport (VPN/unknown) the icon fell back to nothing while
        // streaming — Nv160PlPure.netIcon now uses the metered/unmetered classification the quality
        // tiers already use (Nv146AqPure.cellular), so the Wi-Fi/mobile icon stays while streaming.
        boolean wifi = false, eth = false, cell = false, hasNet = false, metered = false;
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            Network n = cm == null ? null : cm.getActiveNetwork();
            NetworkCapabilities nc = n == null ? null : cm.getNetworkCapabilities(n);
            if (nc != null) {
                hasNet = true;
                wifi = nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
                eth = nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET);
                cell = nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
                metered = cm.isActiveNetworkMetered();
            }
        } catch (Throwable ignored) {}
        net = Nv160PlPure.netIcon(src, wifi, eth, cell, hasNet, metered);
    }

    /** Completed download? Cached per song (index lookup at most every 5 s for the same song). */
    static boolean isDownloaded(String id) {
        long now = SystemClock.uptimeMillis();
        if (id.equals(dlId) && now - dlAt < 5000) return dlDone;
        boolean done = false;
        try {
            DownloadUtil u = Nv105Dl.util();
            if (u != null) {
                Download dl = Nv119.get(u, id);
                done = dl != null && dl.state == 3;   // STATE_COMPLETED (same check as Nv105Dl/Nv119)
            }
        } catch (Throwable t) { Log.w(TAG, "dl", t); }
        dlId = id; dlDone = done; dlAt = now;
        return done;
    }

    /** Format of the selected audio track, or null. Tracks.Group is read by reflection: its InnerClasses
     *  attribute was stripped, so javac cannot resolve Tracks.Group even though the class exists at runtime
     *  (verified in cp.jar / work smali). */
    static Format audioFormat(ExoPlayerImpl p) {
        try {
            if (p == null) return null;
            Tracks tr = p.getCurrentTracks();
            if (tr == null || tr.groups == null) return null;
            java.util.Iterator it = ((Iterable) tr.groups).iterator();
            while (it.hasNext()) {
                Object g = it.next();
                Object mtg = g.getClass().getField("mediaTrackGroup").get(g);
                if (mtg == null) continue;
                androidx.media3.common.TrackGroup tg = (androidx.media3.common.TrackGroup) mtg;
                if (tg.type != 1) continue;   // C.TRACK_TYPE_AUDIO
                boolean[] sel = (boolean[]) g.getClass().getField("trackSelected").get(g);
                int len = g.getClass().getField("length").getInt(g);
                for (int i = 0; i < len && i < sel.length && i < tg.formats.length; i++)
                    if (sel[i]) return tg.formats[i];
            }
        } catch (Throwable ignored) {}
        return null;
    }

    /** 306: permukaan bersama (Compose, tanpa overlay mode) mengikuti mode efektif terpilih. */
    static boolean kartu306() {
        try { return Nv147Pt.view() == Nv147PtPure.VIEW_KARTU; } catch (Throwable t) { return false; }
    }

    static String label(boolean kartu) {
        int q = quality;
        if (!Nv158PlPure.showBadge(q, kartu)) return null;   // 306: Piringan/Clasic Medium/High disembunyikan
        if (q == Nv158PlPure.Q_LOSSLESS) return "Lossless";      // never translated (like the Kualitas audio badge)
        if (q == Nv158PlPure.Q_HIGH) return Nv105T.t("aq146_high");
        if (q == Nv158PlPure.Q_MEDIUM) return Nv105T.t("aq146_med");
        return null;
    }

    static int labelColor() {
        return quality == Nv158PlPure.Q_LOSSLESS ? 0xFFF5C451 : 0xF2FFFFFF;   // gold only for real Lossless
    }

    // ================================================================== drawing (shared by all views)
    static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);
    static final Paint TP = new Paint(Paint.ANTI_ALIAS_FLAG);
    static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);   // r19-perf
    static final RectF badgeR = new RectF();   // r19-perf: was a new RectF per draw
    static String badgeCacheLabel; static float badgeCacheD = -1f, badgeCacheW; static int badgeCacheNet = -1;

    /** Badge height in px for a density (callers reserve this much room). */
    static float badgeH(float density) { return 26f * density; }

    // r8-pl #5: pill width for the current label/icon (0 = nothing to show), so the Vinyl caller can
    // lower the pill until it clears the progress arc at its left edge (Nv159PlPure.vinylBadgeCy).
    static float badgeW(float density, boolean kartu) {
        String s = label(kartu);   // 306
        if (s == null) return 0f;
        // r19-perf: called per Vinyl frame; measure only when label/net/density change
        if (s.equals(badgeCacheLabel) && density == badgeCacheD && net == badgeCacheNet) return badgeCacheW;
        TP.setTypeface(BOLD);
        TP.setTextSize(12.5f * density);
        badgeCacheLabel = s; badgeCacheD = density; badgeCacheNet = net;
        badgeCacheW = 20f * density + (net == Nv158PlPure.NET_NONE ? 0f : 17f * density) + TP.measureText(s);
        return badgeCacheW;
    }

    /**
     * Draws the badge pill right-aligned at rightX, vertically centred at cy. Returns its width (0 = nothing
     * to show). Glass pill like the rest of the player; Wi-Fi arcs / mobile bars drawn as vector glyphs.
     */
    static float drawBadge(Canvas c, float rightX, float cy, float density, boolean kartu) {
        String s = label(kartu);   // 306
        if (s == null) return 0f;
        float d = density;
        float ts = 12.5f * d, pad = 10f * d, iconW = net == Nv158PlPure.NET_NONE ? 0f : 17f * d;
        TP.setTypeface(BOLD);   // r19-perf
        TP.setTextSize(ts);
        float tw = TP.measureText(s);
        float w = pad * 2 + iconW + tw, h = badgeH(d);
        RectF r = badgeR; r.set(rightX - w, cy - h / 2f, rightX, cy + h / 2f);   // r19-perf
        P.setStyle(Paint.Style.FILL);
        P.setColor(0x61000000);
        c.drawRoundRect(r, h / 2f, h / 2f, P);
        P.setStyle(Paint.Style.STROKE);
        P.setStrokeWidth(Math.max(1f, 0.8f * d));
        P.setColor(0x38FFFFFF);
        c.drawRoundRect(r, h / 2f, h / 2f, P);
        // 230 Nova 19:27: khusus Lossless bersinar emas + sapuan cahaya
        // kiri ke kanan seperti animasi logo; bergerak hanya bila
        // Animasi antarmuka = Penuh, Dikurangi/Mati diam bersinar statis.
        // Medium/High tidak ikut. Hemat: hanya gradien kecil per frame
        // pemutar yang memang menggambar; berhenti saat tidak terlihat.
        if (quality == Nv158PlPure.Q_LOSSLESS) {
            P.setStrokeWidth(Math.max(1.4f, 1.2f * d));
            P.setColor(0xCCF5C451);
            c.drawRoundRect(r, h / 2f, h / 2f, P);
            boolean full = false;
            try { full = Nv174Ui.motionMode() == 0; } catch (Throwable ignored) {}
            float phase = full ? (SystemClock.uptimeMillis() % 2400L) / 2400f : 0.35f;
            float bandX = r.left - w * 0.35f + phase * w * 1.7f;
            int sc230 = c.save();
            android.graphics.Path clip230 = new android.graphics.Path();
            clip230.addRoundRect(r, h / 2f, h / 2f, android.graphics.Path.Direction.CW);
            c.clipPath(clip230);
            P.setStyle(Paint.Style.FILL);
            P.setShader(new android.graphics.LinearGradient(bandX - w * 0.28f, 0, bandX + w * 0.28f, 0,
                    new int[]{0x00F5C451, 0x66FFE9A8, 0x00F5C451}, null,
                    android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(r, P);
            P.setShader(null);
            c.restoreToCount(sc230);
        }
        P.setStyle(Paint.Style.FILL);
        float x = r.left + pad;
        if (net == Nv158PlPure.NET_WIFI) { drawWifi(c, x + 6.5f * d, cy, d); x += iconW; }
        else if (net == Nv158PlPure.NET_CELL) { drawCell(c, x + 6.5f * d, cy, d); x += iconW; }
        TP.setColor(labelColor());
        TP.setTextAlign(Paint.Align.LEFT);
        c.drawText(s, x, cy + ts * 0.36f, TP);
        return w;
    }

    /** Wi-Fi glyph: dot + three arcs, centred at (cx, cy). */
    static void drawWifi(Canvas c, float cx, float cy, float d) {
        P.setColor(0xF2FFFFFF);
        c.drawCircle(cx, cy + 4.6f * d, 1.7f * d, P);
        P.setStyle(Paint.Style.STROKE);
        P.setStrokeCap(Paint.Cap.ROUND);
        P.setStrokeWidth(1.8f * d);
        for (int i = 0; i < 3; i++) {
            float rr = (4.2f + i * 3.4f) * d;
            RectF o = new RectF(cx - rr, cy + 4.6f * d - rr, cx + rr, cy + 4.6f * d + rr);
            c.drawArc(o, -140f, 100f, false, P);
        }
        P.setStrokeCap(Paint.Cap.BUTT);
        P.setStyle(Paint.Style.FILL);
    }

    /** Mobile-data glyph: four ascending bars, centred at (cx, cy). */
    static void drawCell(Canvas c, float cx, float cy, float d) {
        P.setStyle(Paint.Style.FILL);
        P.setColor(0xF2FFFFFF);
        float bw = 2.4f * d, gap = 1.3f * d, base = cy + 5.5f * d;
        float x = cx - (4 * bw + 3 * gap) / 2f;
        for (int i = 0; i < 4; i++) {
            float bh = (3.5f + i * 2.6f) * d;
            c.drawRoundRect(new RectF(x, base - bh, x + bw, base), 0.8f * d, 0.8f * d, P);
            x += bw + gap;
        }
    }

    // ================================================================== Audio / Video views (original Compose player)
    // r14: badge() is hooked by patch165_badge.py between the elapsed-time Text and the
    // remaining-time Text of PlayerKt.PlayerProgressSection — inside its execute branch, after
    // shouldExecute and every slot-consuming call (rememberedValue/rememberComposableLambda),
    // unconditional on every execute (qa162 rule, NOTES-162-chord.md). The times Row is
    // fillMaxWidth + SpaceBetween + CenterVertically, so with three children the pill is centred
    // between the two labels (equal gaps; centre offset = (elapsedW-remainingW)/2, a few dp).
    // No catch in badge(): swallowing a failure mid-emission would leave the composer group
    // un-ended / node count mismatched. Plain Modifier only (never a *_<hash> mangled name);
    // BadgeView.onMeasure fixes the pill size.
    static volatile boolean composeVisible;   // step() gate: Audio/Video layout, sheet expanded
    static WeakReference<BadgeView> BV = new WeakReference<BadgeView>(null);

    static final Function1 FACTORY = new Function1() {
        public Object invoke(Object o) {
            BadgeView v = new BadgeView((Context) o);
            BV = new WeakReference<BadgeView>(v);
            return v;
        }
    };
    static final Function1 UPDATE = new Function1() {
        public Object invoke(Object o) {
            if (o instanceof BadgeView) ((BadgeView) o).refresh();
            return Unit.INSTANCE;
        }
    };

    /** Called from patched smali (PlayerKt.PlayerProgressSection). Public: cross-package. */
    public static void badge(Composer composer) {
        AndroidView_androidKt.AndroidView(FACTORY,
                androidx.compose.ui.Modifier$Companion.$$INSTANCE,
                UPDATE, composer, 0, 0);
    }

    static final class BadgeView extends View {
        int lastW = -1;
        BadgeView(Context c) {
            super(c);
            setClickable(false);
            setFocusable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            setContentDescription(Nv105T.t("pl158_cd"));
        }
        float density() { return getResources().getDisplayMetrics().density; }
        /** Re-poll (throttled) and relayout only if the pill width actually changed. */
        void refresh() {
            try {
                poll(getContext());
                int w = Math.round(badgeW(density(), kartu306()));   // 306
                if (w != lastW) { lastW = w; requestLayout(); }
                invalidate();
            } catch (Throwable t) { Log.w(TAG, "refresh", t); }
        }
        @Override protected void onMeasure(int wSpec, int hSpec) {
            try { poll(getContext()); } catch (Throwable ignored) {}
            float d = density();
            // width 0 when nothing to show (times stay at the Row edges); height always the pill
            // height so the Row height is stable and onDraw keeps running for the refresh loop.
            int w = Math.round(badgeW(d, kartu306()));   // 306
            lastW = w;
            setMeasuredDimension(resolveSize(w, wSpec), resolveSize(Math.round(badgeH(d)), hSpec));
        }
        @Override protected void onDraw(Canvas c) {
            if (!composeVisible) return;   // Vinyl/landscape overlay, collapsed sheet, menu: blank
            float d = density();
            boolean kartu = kartu306();   // 306
            float bw = badgeW(d, kartu);
            if (bw > 0f) drawBadge(c, (getWidth() + bw) / 2f, getHeight() / 2f, d, kartu);
            postInvalidateDelayed(Nv166PerfPure.badgePollMs(Nv166Perf.screenOn(getContext())));    // track/network change while paused (no recompose); r15-perf: 3 s heartbeat screen-off
        }
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            BV = new WeakReference<BadgeView>(this);
        }
    }

    /**
     * Controller step (from Nv145Pl.step): gates the Compose badge to the views the vinyl/landscape
     * overlay does NOT cover (Audio, Video, landscape with the landscape layout off), sheet expanded,
     * no menu sheet. show=false blanks the pill in place (its Row slot stays, so nothing shifts when
     * switching back). Also refreshes the view so quality/network changes land within a step even
     * while paused. The old right-side overlay View (52% portrait / upper-right landscape) is gone —
     * exactly one badge site per view.
     */
    static void step(Activity a, boolean show) {
        try {
            composeVisible = show && a != null;
            BadgeView v = BV.get();
            if (v == null) return;
            if (composeVisible) { poll(a); v.refresh(); }
            else v.invalidate();
        } catch (Throwable t) { Log.w(TAG, "step", t); }
    }
}
