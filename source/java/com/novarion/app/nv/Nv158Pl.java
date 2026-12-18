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


public final class Nv158Pl {
    private Nv158Pl() {}
    static final String TAG = "Nv158Pl";

    static {
        Nv105T.p("pl158_cd", "Audio quality", "Kualitas audio", "Qualité audio", "Hangminőség", "音質", "音訊品質");
    }


    static volatile int quality = Nv158PlPure.Q_NONE;
    static volatile int net = Nv158PlPure.NET_NONE;
    static long pollAt;
    static String dlId; static boolean dlDone; static long dlAt;


    static void poll(Context c) {
        long now = SystemClock.uptimeMillis();
        if (now - pollAt < 700) return;
        pollAt = now;
        try { read(c); } catch (Throwable t) { Log.w(TAG, "poll", t); }
    }

    static void read(Context c) {


        ExoPlayerImpl p = Nv119Menu.player();
        String playerId = p != null && p.getCurrentMediaItem() != null ? p.getCurrentMediaItem().mediaId : null;
        String id = Nv160PlPure.pickId(playerId, Nv152Aq.curId);
        if (id == null) { quality = Nv158PlPure.Q_NONE; net = Nv158PlPure.NET_NONE; return; }
        try { Nv152Aq.ensureListener(); } catch (Throwable ignored) {}
        Nv152AqPure.Dec d = Nv152Aq.DEC.get(id);
        int kind = Nv160PlPure.kindFor(id, d != null, d == null ? Nv160PlPure.DEC_YT : d.src, d != null && d.failed);
        int decTier = d == null || d.failed ? -1 : d.tier;
        boolean local = id.startsWith("LOCAL_") || id.startsWith("nvl:");
        boolean ownFile = d != null && !d.failed && d.src == Nv152AqPure.SRC_LOCAL;
        boolean downloaded = !local && !ownFile && kind != Nv152Aq.B_LOSSLESS && isDownloaded(id);
        int src = local ? Nv158PlPure.SRC_LOCAL
                : ownFile ? Nv158PlPure.SRC_OWNFILE
                : downloaded ? Nv158PlPure.SRC_DOWNLOAD : Nv158PlPure.SRC_STREAM;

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

                for (Nv149LmLib.Song s : Nv149LmLib.SONGS) {
                    if (id.equals(s.id)) {
                        codecLossless = Nv158PlPure.losslessExt(s.name);
                        if (kbps <= 0) kbps = Nv158PlPure.kbps(s.size, s.durMs);
                        break;
                    }
                }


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


    static boolean isDownloaded(String id) {
        long now = SystemClock.uptimeMillis();
        if (id.equals(dlId) && now - dlAt < 5000) return dlDone;
        boolean done = false;
        try {
            DownloadUtil u = Nv105Dl.util();
            if (u != null) {
                Download dl = Nv119.get(u, id);
                done = dl != null && dl.state == 3;
            }
        } catch (Throwable t) { Log.w(TAG, "dl", t); }
        dlId = id; dlDone = done; dlAt = now;
        return done;
    }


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
                if (tg.type != 1) continue;
                boolean[] sel = (boolean[]) g.getClass().getField("trackSelected").get(g);
                int len = g.getClass().getField("length").getInt(g);
                for (int i = 0; i < len && i < sel.length && i < tg.formats.length; i++)
                    if (sel[i]) return tg.formats[i];
            }
        } catch (Throwable ignored) {}
        return null;
    }


    static boolean kartu306() {
        try { return Nv147Pt.view() == Nv147PtPure.VIEW_KARTU; } catch (Throwable t) { return false; }
    }

    static String label(boolean kartu) {
        int q = quality;
        if (!Nv158PlPure.showBadge(q, kartu)) return null;
        if (q == Nv158PlPure.Q_LOSSLESS) return "Lossless";
        if (q == Nv158PlPure.Q_HIGH) return Nv105T.t("aq146_high");
        if (q == Nv158PlPure.Q_MEDIUM) return Nv105T.t("aq146_med");
        return null;
    }

    static int labelColor() {
        return quality == Nv158PlPure.Q_LOSSLESS ? 0xFFF5C451 : 0xF2FFFFFF;
    }


    static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);
    static final Paint TP = new Paint(Paint.ANTI_ALIAS_FLAG);
    static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);
    static final RectF badgeR = new RectF();
    static String badgeCacheLabel; static float badgeCacheD = -1f, badgeCacheW; static int badgeCacheNet = -1;


    static float badgeH(float density) { return 26f * density; }


    static float badgeW(float density, boolean kartu) {
        String s = label(kartu);
        if (s == null) return 0f;

        if (s.equals(badgeCacheLabel) && density == badgeCacheD && net == badgeCacheNet) return badgeCacheW;
        TP.setTypeface(BOLD);
        TP.setTextSize(12.5f * density);
        badgeCacheLabel = s; badgeCacheD = density; badgeCacheNet = net;
        badgeCacheW = 20f * density + (net == Nv158PlPure.NET_NONE ? 0f : 17f * density) + TP.measureText(s);
        return badgeCacheW;
    }


    static float drawBadge(Canvas c, float rightX, float cy, float density, boolean kartu) {
        String s = label(kartu);
        if (s == null) return 0f;
        float d = density;
        float ts = 12.5f * d, pad = 10f * d, iconW = net == Nv158PlPure.NET_NONE ? 0f : 17f * d;
        TP.setTypeface(BOLD);
        TP.setTextSize(ts);
        float tw = TP.measureText(s);
        float w = pad * 2 + iconW + tw, h = badgeH(d);
        RectF r = badgeR; r.set(rightX - w, cy - h / 2f, rightX, cy + h / 2f);
        P.setStyle(Paint.Style.FILL);
        P.setColor(0x61000000);
        c.drawRoundRect(r, h / 2f, h / 2f, P);
        P.setStyle(Paint.Style.STROKE);
        P.setStrokeWidth(Math.max(1f, 0.8f * d));
        P.setColor(0x38FFFFFF);
        c.drawRoundRect(r, h / 2f, h / 2f, P);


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


    static volatile boolean composeVisible;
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

        void refresh() {
            try {
                poll(getContext());
                int w = Math.round(badgeW(density(), kartu306()));
                if (w != lastW) { lastW = w; requestLayout(); }
                invalidate();
            } catch (Throwable t) { Log.w(TAG, "refresh", t); }
        }
        @Override protected void onMeasure(int wSpec, int hSpec) {
            try { poll(getContext()); } catch (Throwable ignored) {}
            float d = density();


            int w = Math.round(badgeW(d, kartu306()));
            lastW = w;
            setMeasuredDimension(resolveSize(w, wSpec), resolveSize(Math.round(badgeH(d)), hSpec));
        }
        @Override protected void onDraw(Canvas c) {
            if (!composeVisible) return;
            float d = density();
            boolean kartu = kartu306();
            float bw = badgeW(d, kartu);
            if (bw > 0f) drawBadge(c, (getWidth() + bw) / 2f, getHeight() / 2f, d, kartu);
            postInvalidateDelayed(Nv166PerfPure.badgePollMs(Nv166Perf.screenOn(getContext())));
        }
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            BV = new WeakReference<BadgeView>(this);
        }
    }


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
