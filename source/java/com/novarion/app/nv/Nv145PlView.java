package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.Log;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewOutlineProvider;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import androidx.media3.exoplayer.ExoPlayerImpl;
import com.metrolist.music.MainActivity;
import com.metrolist.music.db.entities.LyricsEntity;
import com.metrolist.music.db.entities.Song;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.MusicService;
import com.metrolist.music.ui.component.BottomSheetState;
import java.io.File;
import java.util.ArrayList;
import java.util.List;


final class Nv145PlView extends FrameLayout {
    static final String TAG = "Nv145Pl";


    static final class Now {
        boolean has, playing, shuffle, liked;
        int repeat;
        long pos, dur;
        String id, title, artist, cover;
        MediaMetadata md;


        static String artCacheId, artCacheVal;
        static int artCacheN = -1;

        static Now read(Activity a) {
            Now n = new Now();
            try {
                MusicService s = Nv119Menu.service();
                MediaMetadata md = s == null ? null : (MediaMetadata) s.currentMediaMetadata.getValue();
                ExoPlayerImpl p = Nv119Menu.player();
                if (md == null || p == null) return n;
                n.md = md;
                n.has = true;
                n.id = md.id;
                n.title = md.title == null ? "" : md.title;
                int artN = md.artists == null ? 0 : md.artists.size();
                if (md.id != null && md.id.equals(artCacheId) && artN == artCacheN) n.artist = artCacheVal;
                else { n.artist = Nv119Menu.artists(md); artCacheId = md.id; artCacheN = artN; artCacheVal = n.artist; }
                n.cover = Nv149Pfx.thumb(md);
                int st = p.getPlaybackState();
                n.playing = p.getPlayWhenReady() && st != 1 && st != 4;
                n.shuffle = p.getShuffleModeEnabled();
                n.repeat = p.getRepeatMode();
                n.pos = Math.max(0, p.getCurrentPosition());
                long d = p.getDuration();
                n.dur = d > 0 ? d : Math.max(0, md.duration * 1000L);
                try {
                    Object so = s.currentSong.getValue();
                    if (so instanceof Song && ((Song) so).song != null) n.liked = ((Song) so).song.liked;
                } catch (Throwable ignored) {}
            } catch (Throwable t) { Log.w(TAG, "now", t); n.has = false; }
            return n;
        }
    }

    final Face face;
    final FrameLayout vidBox;
    final Nv145PlVid vid;
    int layout = Nv145PlPure.LAYOUT_VINYL;
    int effStyle = Nv145PlPure.STYLE_VINYL;
    boolean efisien;
    Now now = new Now();
    long nowAt;
    boolean active;


    String coverUrl;
    Bitmap cover, blur, centerBmp;


    Bitmap pendCover, pendBlur, pendGamBlur;
    int[] pendPal;
    int pendAccent;
    String pendUrl;
    boolean pendOn;
    int accent = 0xFF6FA8B8;

    Bitmap gamBlur;
    int gamA = 0xFF2E7D8C, gamB = 0xFF7FE0E8, gamC = 0xFF3FA8BC, gamTint = 0xFFCDEFF2;
    int centerMode = Nv145PlPure.CENTER_COVER;
    long centerStamp = -1, centerStatAt;


    int kartuMode = Nv305KartuPure.MODE_COVER;
    Bitmap kartuBmp;
    float kartuZoom = 1f, kartuCx = 0.5f, kartuCy = 0.5f;
    long kartuStamp = -1;
    final Nv305Kartu.Box kartuBox;
    final Nv145PlVid kartuVid;


    String lyrId;
    long lyrAsked;
    boolean lyrFallbackDone;
    final Lyr lyr = new Lyr();


    String lyrKey;
    Nv121Lrc.Lyrics lyrL;
    final Nv151LyFx fx = new Nv151LyFx();
    long fxAt;

    Nv121Lrc.Lyrics fxLrcFor;
    String fxLrcText;
    LyricsEntity lyrEnt;

    final AudioManager am;
    final float d;
    int insetT, insetB, insetL, insetR;

    Nv145PlView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        setWillNotDraw(false);
        setClickable(true);
        vidBox = new FrameLayout(c);
        vid = new Nv145PlVid(c);
        vidBox.addView(vid, new FrameLayout.LayoutParams(-1, -1));
        vidBox.setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View v, Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); }
        });
        vidBox.setClipToOutline(true);
        vidBox.setVisibility(View.GONE);
        addView(vidBox, new FrameLayout.LayoutParams(10, 10));
        face = new Face(c);
        addView(face, new FrameLayout.LayoutParams(-1, -1));


        kartuBox = new Nv305Kartu.Box(c);
        kartuVid = new Nv145PlVid(c);
        kartuBox.addView(kartuVid, new FrameLayout.LayoutParams(-1, -1));
        kartuBox.setVisibility(View.GONE);
        addView(kartuBox, new FrameLayout.LayoutParams(10, 10));
        centerChanged();
        kartuChanged();
    }

    float dp(float v) { return v * d; }

    @Override public WindowInsets onApplyWindowInsets(WindowInsets in) {
        try {
            insetT = in.getSystemWindowInsetTop();
            insetB = in.getSystemWindowInsetBottom();
            insetL = in.getSystemWindowInsetLeft();
            insetR = in.getSystemWindowInsetRight();
            if (android.os.Build.VERSION.SDK_INT >= 28 && in.getDisplayCutout() != null) {
                insetL = Math.max(insetL, in.getDisplayCutout().getSafeInsetLeft());
                insetR = Math.max(insetR, in.getDisplayCutout().getSafeInsetRight());
                insetT = Math.max(insetT, in.getDisplayCutout().getSafeInsetTop());
            }
        } catch (Throwable ignored) {}
        vidGrad = null; vidBandTop = -1;
        invalidate();
        face.invalidate();
        return in;
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); requestApplyInsets(); }


    @Override protected void onDetachedFromWindow() {
        followRunning = false;
        Nv145Pl.setFollowing(false);
        super.onDetachedFromWindow();
    }

    void setLayout(int l) {
        if (l == layout) return;
        layout = l;
        if (l != Nv145PlPure.LAYOUT_KARTU) {
            kartuVid.setPlaying(false);
            kartuBox.setVisibility(View.GONE);
            face.zoom307 = 1f; face.zoomTgt307 = 1f;
        }
        face.geomDirty = true;
        face.lyricsOpen = false;
        face.wideFrac = 0f; face.wideTgt = 0f; face.wideUserDown = false;


        vidGrad = null; vidGradH = -1; vidBandTop = -1;
        scGrad = null; scGradH = -1;
        invalidate();
        face.invalidate();
    }

    void setActive(boolean on) {
        if (active == on) return;
        active = on;
        vid.setPlaying(on && centerMode == Nv145PlPure.CENTER_VIDEO);


        kartuVid.setPlaying(on && kartuMode == Nv305KartuPure.MODE_VIDEO
                && layout == Nv145PlPure.LAYOUT_KARTU && now.playing && !efisien);
        if (!on) kartuBox.setVisibility(View.GONE);
        if (on) face.postInvalidateOnAnimation();
    }

    void shownAgain() {
        face.lastFrame = 0; requestApplyInsets();
        if (!Nv145Pl.dragging && !Nv145Pl.following) { animate().cancel(); setTranslationY(0f); }
    }


    boolean followRunning;
    long followStartMs;
    final Runnable followFrame = new Runnable() {
        public void run() {
            if (!followRunning) return;
            float pr = Nv145Pl.playerProgress();
            float off = Nv145Pl.sheetOffsetPx(getHeight());


            if (Math.abs(off - getTranslationY()) > 0.01f) setTranslationY(off);


            if (Nv168BackPure.followDone(Nv145Pl.dragging, pr) || getVisibility() != View.VISIBLE
                    || Nv170BackPure.followExpired(followStartMs,
                            android.os.SystemClock.uptimeMillis(), Nv145Pl.dragging)) {
                followRunning = false;
                Nv145Pl.setFollowing(false);
                if (pr >= 0.999f) setTranslationY(0f);


                if (pr < 0.5f && getLayerType() != View.LAYER_TYPE_NONE)
                    setLayerType(View.LAYER_TYPE_NONE, null);
                face.invalidate();
                return;
            }
            postOnAnimation(this);
        }
    };

    void startFollow() {
        animate().cancel();
        Nv145Pl.setFollowing(true);


        if (getLayerType() != View.LAYER_TYPE_HARDWARE) setLayerType(View.LAYER_TYPE_HARDWARE, null);
        float off = Nv145Pl.sheetOffsetPx(getHeight());
        if (Math.abs(off - getTranslationY()) > 0.01f) setTranslationY(off);
        if (!followRunning) {
            followRunning = true;
            followStartMs = android.os.SystemClock.uptimeMillis();
            postOnAnimation(followFrame);
        }
    }

    int bindLayout = -1, bindH = -1, bindInsetT = -1;


    void bind(Now n, BottomSheetState ps, BottomSheetState qs) {


        if (layout != bindLayout || getHeight() != bindH || insetT != bindInsetT) {
            bindLayout = layout; bindH = getHeight(); bindInsetT = insetT;
            vidGrad = null; vidBandTop = -1;
            invalidate();
        }
        try { efisien = Nv159Set.locked(); } catch (Throwable ignored) {}
        boolean newSong = n.id != null && !n.id.equals(now.id);
        if (newSong) face.snapshotMixOld();
        now = n;
        nowAt = SystemClock.uptimeMillis();
        if (newSong) { lyr.clear(); lyrId = null; lyrAsked = 0; lyrFallbackDone = false; face.manualAt = 0; face.wideSnap = face.lyricsOpen; lyrKey = null; lyrL = null; lyrEnt = null; fx.clear(); invalidate(); }
        if (n.cover != null && !n.cover.equals(coverUrl)) loadCover(n.cover);
        loadLyrics();
        pollFx();
        try { Nv158Pl.poll(getContext()); } catch (Throwable ignored) {}


        long nowMs = SystemClock.uptimeMillis();
        if (nowMs - centerStatAt >= 1000L) {
            centerStatAt = nowMs;
            File cf = centerFile();
            long st = cf == null ? 0 : cf.lastModified();
            if (st != centerStamp) centerChanged();
            long ks = Nv305Kartu.stamp(getContext());
            if (ks != kartuStamp) kartuChanged();
        }
        face.invalidate();
    }

    long pos() {
        long p = now.pos;
        if (now.playing) p += SystemClock.uptimeMillis() - nowAt;
        if (now.dur > 0 && p > now.dur) p = now.dur;
        return p;
    }


    void loadCover(final String url) {
        coverUrl = url;
        pendOn = false; pendUrl = null;

        final boolean turbo = Nv157Mode.turbo();
        final boolean eff = Nv157Mode.efisien();
        final boolean hd = turbo || Nv174Ui.fxVinylMode() == 0;
        final String fetch = eff ? Nv157Mode.imgUrl(url, 360)
                : hd ? Nv157Mode.imgUrl(url, Nv189BPure.coverPx(true)) : url;
        NvUtil.IMG.execute(new Runnable() {
            public void run() {
                Bitmap b = null, bl = null, gbl = null;
                int[] gpal = null;
                int ac = 0xFF6FA8B8;
                try {
                    b = Nv122Ui.loadCover(fetch);
                    if (b != null) {
                        Bitmap tiny = Bitmap.createScaledBitmap(b, 18, 18, true);
                        Bitmap tiny2 = Bitmap.createScaledBitmap(tiny, 1, 1, true);
                        ac = tiny2.getPixel(0, 0);
                        int bp = eff ? 48 : Nv189BPure.blurPx(turbo);
                        bl = Bitmap.createScaledBitmap(tiny, bp, bp, true);


                        if (eff) {
                            gbl = Bitmap.createScaledBitmap(tiny, 24, 24, true);
                        } else {
                        Bitmap g8 = Bitmap.createScaledBitmap(b, 8, 8, true);
                        Bitmap g24 = Bitmap.createScaledBitmap(g8, 24, 24, true);
                        gbl = Bitmap.createScaledBitmap(g24, 64, 64, true);
                        int[] px = new int[64 * 64];
                        gbl.getPixels(px, 0, 64, 0, 0, 64, 64);
                        float[] hsv = new float[3];
                        for (int i = 0; i < px.length; i++) {
                            Color.colorToHSV(px[i] | 0xFF000000, hsv);
                            hsv[1] = Math.min(1f, hsv[1] * 1.28f);
                            hsv[2] *= 0.90f;
                            px[i] = Color.HSVToColor(hsv);
                        }
                        gbl = Bitmap.createBitmap(px, 64, 64, Bitmap.Config.ARGB_8888);
                        }
                        gpal = gamPalette(b);
                    }
                } catch (Throwable t) { Log.w(TAG, "cover", t); }
                final Bitmap fb = b, fbl = bl, fgbl = gbl;
                final int[] fgpal = gpal;
                final int fac = liven(ac);
                post(new Runnable() { public void run() {
                    if (!url.equals(coverUrl)) return;


                    if (face.kartuHoldCover()) {
                        pendCover = fb; pendBlur = fbl; pendGamBlur = fgbl;
                        pendPal = fgpal; pendAccent = fac; pendUrl = url; pendOn = true;
                        final String u = url;
                        postDelayed(new Runnable() { public void run() {
                            if (pendOn && u.equals(pendUrl) && !face.kartuHoldCover())
                                applyPendingCover();
                        } }, face.kartuHoldRemainMs() + 60L);
                        return;
                    }
                    applyCover(fb, fbl, fgbl, fgpal, fac);
                }});
            }
        });
    }


    void applyCover(Bitmap fb, Bitmap fbl, Bitmap fgbl, int[] fgpal, int fac) {
        cover = fb; blur = fbl; accent = fac;
        gamBlur = fgbl;
        if (fgpal != null) { gamA = fgpal[0]; gamB = fgpal[1]; gamC = fgpal[2]; gamTint = fgpal[3]; }
        face.barGrad = null; gamShade = null;
        face.coverShader = null;
        invalidate(); face.invalidate();
    }

    void applyPendingCover() {
        if (!pendOn) return;
        pendOn = false;
        Bitmap fb = pendCover, fbl = pendBlur, fgbl = pendGamBlur;
        int[] fgpal = pendPal; int fac = pendAccent; String u = pendUrl;
        pendCover = null; pendBlur = null; pendGamBlur = null; pendPal = null; pendUrl = null;
        if (u != null && u.equals(coverUrl)) applyCover(fb, fbl, fgbl, fgpal, fac);
    }


    static int liven(int c) {
        float[] hsv = new float[3];
        Color.colorToHSV(c | 0xFF000000, hsv);
        hsv[1] = Math.max(0.28f, Math.min(0.75f, hsv[1] * 1.2f));
        hsv[2] = Math.max(0.62f, Math.min(0.85f, hsv[2] * 1.4f));
        return Color.HSVToColor(hsv);
    }


    static int[] gamPalette(Bitmap b) {
        Bitmap s = Bitmap.createScaledBitmap(b, 28, 28, true);
        double[] wsum = new double[12], hsum = new double[12], ssum = new double[12];
        float[] hsv = new float[3];
        for (int y = 0; y < 28; y++) for (int x = 0; x < 28; x++) {
            Color.colorToHSV(s.getPixel(x, y) | 0xFF000000, hsv);
            if (hsv[1] < 0.25f || hsv[2] < 0.12f) continue;
            int bk = (int) ((hsv[0] + 15f) / 30f) % 12;
            double w = hsv[1] * hsv[1] * (0.25 + 0.75 * hsv[2]);
            double hh = hsv[0];
            if (bk == 0 && hh > 180f) hh -= 360f;
            wsum[bk] += w; hsum[bk] += w * hh; ssum[bk] += w * hsv[1];
        }
        int top = -1, second = -1;
        for (int i = 0; i < 12; i++) if (top < 0 || wsum[i] > wsum[top]) top = i;
        if (top < 0 || wsum[top] <= 0) return new int[]{0xFF2E7D8C, 0xFF7FE0E8, 0xFF3FA8BC, 0xFFCDEFF2};
        for (int i = 0; i < 12; i++) {
            if (i == top) continue;
            int dist = Math.min(Math.abs(i - top), 12 - Math.abs(i - top));
            if (dist < 2) continue;
            if (wsum[i] < wsum[top] * 0.12) continue;
            if (second < 0 || wsum[i] > wsum[second]) second = i;
        }
        float hTop = (float) (hsum[top] / wsum[top]);
        float sTop = (float) (ssum[top] / wsum[top]);
        float hA, hC;
        if (second >= 0) {
            float hSec = (float) (hsum[second] / wsum[second]);

            float d = ((hSec - hTop) % 360f + 360f) % 360f;
            if (d <= 180f) { hA = hTop; hC = hTop + d; } else { hA = hSec; hC = hSec + (360f - d); }
        } else { hA = hTop - 18f; hC = hTop + 18f; }
        float hMid = (hA + hC) / 2f;
        int barA = Color.HSVToColor(new float[]{(hA + 360f) % 360f, Math.max(0.72f, Math.min(0.95f, sTop)), 0.85f});
        int barB = Color.HSVToColor(new float[]{(hMid + 360f) % 360f, Math.max(0.55f, Math.min(0.85f, sTop)), 0.98f});
        int barC = Color.HSVToColor(new float[]{(hC + 360f) % 360f, Math.max(0.72f, Math.min(0.95f, sTop)), 0.90f});
        int tint = Color.HSVToColor(new float[]{(hMid + 360f) % 360f, 0.38f, 0.97f});
        return new int[]{barA, barB, barC, tint};
    }

    File centerFile() {
        try {
            int raw = NvCtx.prefs().getInt("pl145_center", 0);
            if (raw == Nv145PlPure.CENTER_COVER) return null;
            return Nv145Pl.centerFile(getContext(), raw == Nv145PlPure.CENTER_VIDEO);
        } catch (Throwable t) { return null; }
    }


    void centerChanged() {
        try {
            Context c = getContext();
            centerMode = Nv145Pl.center(c);
            File f = centerMode == Nv145PlPure.CENTER_COVER ? null : Nv145Pl.centerFile(c, centerMode == Nv145PlPure.CENTER_VIDEO);
            centerStamp = f == null ? 0 : f.lastModified();
            if (centerMode == Nv145PlPure.CENTER_PHOTO) {
                final File ff = f;
                NvUtil.IMG.execute(new Runnable() { public void run() {
                    Bitmap b = null;
                    try {
                        BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
                        BitmapFactory.decodeFile(ff.getPath(), o);
                        int s = 1; while (Math.max(o.outWidth, o.outHeight) / s > 1400) s *= 2;
                        o = new BitmapFactory.Options(); o.inSampleSize = s;
                        b = BitmapFactory.decodeFile(ff.getPath(), o);
                    } catch (Throwable t) { Log.w(TAG, "center photo", t); }
                    final Bitmap fb = b;
                    post(new Runnable() { public void run() { centerBmp = fb; face.centerShader = null; face.invalidate(); } });
                }});
                vid.setFile(null);
            } else if (centerMode == Nv145PlPure.CENTER_VIDEO) {
                centerBmp = null;
                vid.setFile(f);
                vid.setPlaying(active);
            } else {
                centerBmp = null;
                vid.setFile(null);
            }
            face.centerShader = null;
            face.invalidate();
        } catch (Throwable t) { Log.w(TAG, "center", t); }
    }


    void kartuChanged() {
        try {
            Context c = getContext();
            kartuMode = Nv305Kartu.mode(c);
            kartuZoom = Nv305Kartu.zoom();
            kartuCx = Nv305Kartu.cx();
            kartuCy = Nv305Kartu.cy();
            kartuStamp = Nv305Kartu.stamp(c);
            if (kartuMode == Nv305KartuPure.MODE_COVER) {
                kartuBmp = null;
                kartuVid.setFile(null);
                kartuVid.setPlaying(false);
                kartuBox.setVisibility(View.GONE);
            } else {
                final File bf = kartuMode == Nv305KartuPure.MODE_VIDEO
                        ? Nv305Kartu.posterFile(c) : Nv305Kartu.file(c, false);
                NvUtil.IMG.execute(new Runnable() { public void run() {
                    Bitmap b = null;
                    try {
                        if (bf.exists() && bf.length() > 0) {
                            BitmapFactory.Options o = new BitmapFactory.Options();
                            o.inJustDecodeBounds = true;
                            BitmapFactory.decodeFile(bf.getPath(), o);
                            int ss = Nv305KartuPure.sampleSize(o.outWidth,
                                    o.outHeight, Nv305KartuPure.MAX_PX);
                            o = new BitmapFactory.Options();
                            o.inSampleSize = ss;
                            b = BitmapFactory.decodeFile(bf.getPath(), o);
                        }
                    } catch (Throwable t) { Log.w(TAG, "kartu bmp", t); }
                    final Bitmap fb = b;
                    post(new Runnable() { public void run() {
                        kartuBmp = fb; face.invalidate();
                    }});
                }});
                if (kartuMode == Nv305KartuPure.MODE_VIDEO) {
                    kartuVid.setCrop305(kartuZoom, kartuCx, kartuCy);
                    kartuVid.setFile(Nv305Kartu.file(c, true));
                    kartuVid.setPlaying(active
                            && layout == Nv145PlPure.LAYOUT_KARTU
                            && now.playing && !efisien);
                } else {
                    kartuVid.setFile(null);
                    kartuVid.setPlaying(false);
                    kartuBox.setVisibility(View.GONE);
                }
            }
            face.invalidate();
        } catch (Throwable t) { Log.w(TAG, "kartu", t); }
    }


    float kartuAspect() {
        try {
            float w = face.kartuRect.width(), h = face.kartuRect.height();
            return w > 0f && h > 0f ? w / h : 0f;
        } catch (Throwable t) { return 0f; }
    }


    void placeKartuVideo305(float[] q, float cardX, float cy0,
                            float cardW, float cardH, boolean kartuBack,
                            boolean transition) {
        boolean show = Nv305KartuPure.videoShow(
                kartuMode == Nv305KartuPure.MODE_VIDEO, active,
                layout == Nv145PlPure.LAYOUT_KARTU, efisien,
                face.lyricsOpen, kartuBack, transition,
                face.kartuRotX, face.kartuRotY);
        if (!show) {
            if (kartuBox.getVisibility() != View.GONE)
                kartuBox.setVisibility(View.GONE);
            kartuVid.setPlaying(false);
            return;
        }
        int bw = Math.round(cardW), bh = Math.round(cardH);
        FrameLayout.LayoutParams lpp =
                (FrameLayout.LayoutParams) kartuBox.getLayoutParams();
        if (lpp.width != bw || lpp.height != bh) {
            lpp.width = bw; lpp.height = bh;
            kartuBox.setLayoutParams(lpp);
        }
        kartuBox.setTranslationX(cardX);
        kartuBox.setTranslationY(cy0);
        kartuBox.setQuad(q, cardX, cy0);
        if (kartuBox.getVisibility() != View.VISIBLE)
            kartuBox.setVisibility(View.VISIBLE);
        kartuVid.setPlaying(Nv305KartuPure.playing(true, now.playing));
    }


    void loadLyrics() {
        final String id = now.id;
        if (id == null) return;
        long nowT = SystemClock.uptimeMillis();
        String raw = null;
        LyricsEntity ent = null;
        try {
            Activity a = (Activity) getContext();
            if (a instanceof MainActivity && ((MainActivity) a).playerConnection != null) {
                Object le = ((MainActivity) a).playerConnection.currentLyrics.getValue();
                if (le instanceof LyricsEntity && id.equals(((LyricsEntity) le).id)) { ent = (LyricsEntity) le; raw = ent.lyrics; }
            }
        } catch (Throwable t) { Log.w(TAG, "lyrics entity", t); }
        if (raw != null) {

            lyrEnt = ent;
            final String k = Nv151LyPure.key(id, raw, ent.provider);


            if (Nv121Lrc.notFound(raw) && Nv149LyPure.longForm((int) (now.dur / 1000), now.title, now.artist)) startLyrFallback(id);
            if (k.equals(lyrKey)) return;
            lyrKey = k;
            lyrId = id;
            final String fr = raw;
            final long dur = now.dur;
            NvUtil.IMG.execute(new Runnable() { public void run() {
                Nv121Lrc.Lyrics L = null;
                try { if (!Nv121Lrc.notFound(fr)) L = Nv121Lrc.parse(fr, dur); } catch (Throwable t) { Log.w(TAG, "lrc parse", t); }
                final Nv121Lrc.Lyrics fl = L;

                post(new Runnable() { public void run() { if (id.equals(now.id) && k.equals(lyrKey)
                        && (fl != null && !fl.empty() || lyrL == null || lyrL.empty())) { lyrL = fl; lyr.set(fl); fx.clear(); fxAt = 0; face.invalidate(); } } });
            }});
            return;
        }
        if (id.equals(lyrId)) return;
        if (lyrAsked == 0) lyrAsked = nowT;

        if (!lyrFallbackDone && nowT - lyrAsked > Nv189BPure.lyricsFallbackMs(Nv157Mode.turbo())) startLyrFallback(id);
    }


    void startLyrFallback(final String id) {
        if (lyrFallbackDone) return;
        lyrFallbackDone = true;
        final String title = now.title, artist = now.artist;
        final int durS = (int) (now.dur / 1000);
        final long dur = now.dur;
        final boolean lng = Nv149LyPure.longForm(durS, title, artist);
        NvUtil.NET.execute(new Runnable() { public void run() {
            Nv121Lrc.Lyrics L = null;
            try { L = Nv121Lrc.load(id, title, artist, durS); } catch (Throwable t) { Log.w(TAG, "lrc load", t); }
            if ((L == null || L.empty()) && lng) L = Nv121Lrc.even(Nv149LyPure.podcastNotice(), dur);
            final Nv121Lrc.Lyrics fl = L;
            post(new Runnable() { public void run() {
                if (!id.equals(now.id)) return;

                if (lyrId == null || (fl != null && !fl.empty() && (lyrL == null || lyrL.empty()))) {
                    lyrId = id; lyrL = fl; lyr.set(fl); face.invalidate();
                }
            }});
        }});
    }


    void pollFx() {
        long t = SystemClock.uptimeMillis();
        if (t - fxAt < 300) return;
        fxAt = t;
        try {
            LyricsEntity e = lyrEnt;
            boolean had = fx.rows != null;
            int loadWas = fx.loadState();
            String raw = e == null || !now.id.equals(e.id) ? null : e.lyrics;
            String key = lyrKey;
            if (raw == null && lyrL != null && lyrL.synced && !lyrL.empty()) {


                if (fxLrcFor != lyrL) {
                    fxLrcFor = lyrL;
                    StringBuilder sb = new StringBuilder();
                    for (Nv121Lrc.Line ln : lyrL.lines) {
                        if (ln.text == null) continue;
                        long ms = Math.max(0, ln.t);
                        sb.append('[').append(String.format("%02d:%02d.%02d",
                                ms / 60000, (ms / 1000) % 60, (ms % 1000) / 10))
                          .append(']').append(ln.text).append('\n');
                    }
                    fxLrcText = sb.length() > 0 ? sb.toString() : null;
                }
                if (fxLrcText != null) { raw = fxLrcText; key = now.id + "|fb"; }
            }
            if (key == null) key = now.id;
            boolean ch = fx.poll(getContext(), key, raw,
                    e == null || !now.id.equals(e.id) ? null : e, now.id);
            if (fx.loadState() != loadWas) face.invalidate();
            if (ch) {
                if (fx.rows != null) lyr.setRows(fx.rows);
                else if (had) lyr.set(lyrL);
                face.invalidate();
            }
        } catch (Throwable x) { Log.w(TAG, "fx", x); }
    }


    long lyrPos() { return Nv151LyPure.lyricTime(pos(), Nv151Ly.offsetMs()); }


    static ExoPlayerImpl player() { return Nv119Menu.player(); }

    void act(String k) {
        try {
            ExoPlayerImpl p = player();
            if ("play".equals(k)) { if (p != null) { if (p.getPlayWhenReady()) p.pause(); else p.play(); now.playing = !now.playing; nowAt = SystemClock.uptimeMillis(); } }
            else if ("prev".equals(k)) { if (p != null) p.seekToPrevious(); }
            else if ("next".equals(k)) { if (p != null) p.seekToNext(); }
            else if ("shuffle".equals(k)) { if (p != null) { p.setShuffleModeEnabled(!p.getShuffleModeEnabled()); now.shuffle = !now.shuffle; } }
            else if ("repeat".equals(k)) {
                if (p != null) {
                    int r = p.getRepeatMode();
                    int n = r == 0 ? 2 : (r == 2 ? 1 : 0);
                    p.setRepeatMode(n); now.repeat = n;
                }
            }
            else if ("heart".equals(k)) {
                MusicService s = Nv119Menu.service();
                if (s != null) {
                    final String hid = now.id;
                    now.liked = !now.liked; face.heartAnimAt = SystemClock.uptimeMillis(); face.heartAnimLiked = now.liked;
                    Nv308Like.toggle(now.md, s, new Nv308Like.Cb() { public void done(boolean ok) {
                        if (!ok && hid != null && hid.equals(now.id)) { now.liked = !now.liked; face.invalidate(); }
                    } });
                }
            }
            else if ("lyrics".equals(k)) {
                face.lyricsOpen = !face.lyricsOpen;
                face.manualAt = 0; face.wideFrac = 0f;


                face.wideTgt = face.lyricsOpen
                        && layout == Nv145PlPure.LAYOUT_GAMBAR ? 1f : 0f;
                face.wideSnap = face.lyricsOpen;
                face.wideUserDown = false;
                face.wideOpenAt = SystemClock.uptimeMillis();
            }
            else if ("lyrsync".equals(k)) { face.manualAt = 0; }
            else if ("lyrtrans".equals(k)) {
                Nv159Pl.toggleTranslation(!face.transOn(), now.id);
                face.transOnAt = 0;
                fxAt = 0;
            }
            else if ("toppart".equals(k)) {
                long tp = face.topPartMs();
                if (tp >= 0) seekMs(tp);
                else android.widget.Toast.makeText(getContext(),
                        java.util.Locale.getDefault().getLanguage().startsWith("id")
                                ? "Top Part belum ketemu dari lirik lagu ini"
                                : "Top Part not found from this song's lyrics",
                        android.widget.Toast.LENGTH_SHORT).show();
            }
            else if ("queue".equals(k)) Nv145Pl.openQueue();
            else if ("ambient".equals(k)) {
                Activity a = getContext() instanceof Activity ? (Activity) getContext() : NvCtx.activity();
                if (a != null) Nv179Sleep.show(a);
            }
            else if ("output".equals(k)) output(false);
            else if ("bt".equals(k)) output(true);
            else if ("lyrmore".equals(k)) Nv151Ly.openSheet();
            else if ("chord161".equals(k)) Nv160Chord.open(getContext());
            else if ("more".equals(k)) { if (now.md != null) Nv119Menu.open(now.md, Nv145Pl.PLAYER.get(), null, null); }
            else if ("collapse".equals(k)) Nv145Pl.collapse();
            else if (k.startsWith("pt147_")) Nv147Pt.nativeTap(k.charAt(6) - '0');
        } catch (Throwable t) { Log.w(TAG, "act " + k, t); }
        face.invalidate();
        Nv145Pl.kick();
    }


    void output(boolean btOnly) {
        Context c = getContext();
        if (!btOnly) {
            try {
                Intent i = new Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG");
                i.setPackage("com.android.systemui");
                i.putExtra("package_name", c.getPackageName());
                if (android.os.Build.VERSION.SDK_INT >= 30) { c.sendBroadcast(i); return; }
            } catch (Throwable t) { Log.w(TAG, "media output", t); }
        }
        try {
            Intent i = new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Throwable t) { Log.w(TAG, "bt settings", t); }
    }

    void seekFrac(float f) {
        try { ExoPlayerImpl p = player(); if (p != null && now.dur > 0) { long ms = (long) (f * now.dur); p.seekTo(ms); now.pos = ms; nowAt = SystemClock.uptimeMillis(); } } catch (Throwable t) { Log.w(TAG, "seek", t); }
    }

    void seekMs(long ms) {
        try { ExoPlayerImpl p = player(); if (p != null) { p.seekTo(ms); now.pos = ms; nowAt = SystemClock.uptimeMillis(); } } catch (Throwable t) { Log.w(TAG, "seek", t); }
    }

    float volFrac() {
        try { int mx = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC); return mx <= 0 ? 0 : am.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) mx; } catch (Throwable t) { return 0.5f; }
    }

    void setVol(float f) {
        try { int mx = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC); am.setStreamVolume(AudioManager.STREAM_MUSIC, Nv145PlPure.volStep(f, mx), 0); } catch (Throwable t) { Log.w(TAG, "vol", t); }
    }


    final Paint bgP = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    final Matrix bgM = new Matrix();
    final Paint scP = new Paint();
    LinearGradient scGrad; int scGradH = -1;

    LinearGradient vidGrad; int vidGradH = -1, vidBandTop = -1;
    LinearGradient gamFade, gamTop, gamBot; int gamH = -1; float gamCh = -1;
    LinearGradient gamShade; int gamShadeA;
    LinearGradient kartuBg; int kartuBgH = -1, kartuBgA;
    LinearGradient effBot; float effBotCh = -1;
    final RectF gamDst = new RectF();
    final Paint gamP = new Paint(Paint.ANTI_ALIAS_FLAG);

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();


        if (layout == Nv145PlPure.LAYOUT_GAMBAR && now.has && !face.lyricsOpen
                && (face.mixLastId == null || !face.mixLastId.equals(now.id)))
            face.stepMixTransition(SystemClock.uptimeMillis());
        float cf293 = face.clasicF(SystemClock.uptimeMillis());
        boolean oldBg292 = face.kartuHoldCover();
        Bitmap keepBlur292 = blur, keepGamBlur292 = gamBlur;
        int keepGamA292 = gamA;
        if (oldBg292) { blur = face.mixOldBlur; gamBlur = face.mixOldGamBlur; gamA = face.mixOldGamA; }
        c.drawColor(0xFF0A0B10);
        Bitmap b = blur;
        if (efisien && layout == Nv145PlPure.LAYOUT_GAMBAR) {


            if (kartuBg == null || kartuBgH != h || kartuBgA != gamA) {
                kartuBgH = h; kartuBgA = gamA;
                int dk = Color.rgb(Color.red(gamA) / 3, Color.green(gamA) / 3, Color.blue(gamA) / 3);
                kartuBg = new LinearGradient(0, 0, 0, h,
                        new int[]{(dk & 0x00FFFFFF) | 0xFF000000, 0xFF05070C},
                        new float[]{0f, 1f}, Shader.TileMode.CLAMP);
            }
            scP.setShader(kartuBg); c.drawRect(0, 0, w, h, scP); scP.setShader(null);
            Bitmap cv = cover;
            if (cv != null) {
                float cs = w / (float) cv.getWidth();
                float ch = Math.min(cv.getHeight() * cs, h * 0.52f);
                bgM.reset(); bgM.setScale(cs, cs);
                bgM.postTranslate((w - cv.getWidth() * cs) / 2f, 0f);
                bgP.setShader(null); bgP.setAlpha(255);
                c.save(); c.clipRect(0, 0, w, ch); c.drawBitmap(cv, bgM, bgP); c.restore();
                if (effBot == null || effBotCh != ch) {
                    effBotCh = ch;
                    effBot = new LinearGradient(0, ch * 0.55f, 0, ch, 0x00000000, 0xE605070C, Shader.TileMode.CLAMP);
                }
                scP.setShader(effBot); c.drawRect(0, ch * 0.55f, w, ch, scP); scP.setShader(null);
            }
        } else if (layout != Nv145PlPure.LAYOUT_GAMBAR && layout != Nv145PlPure.LAYOUT_KARTU
                && layout != Nv145PlPure.LAYOUT_LAND && Nv174Ui.fxVinylMode() == 0 && cover != null) {

            Bitmap cv = cover;
            float gs = Math.max(w / (float) cv.getWidth(), h / (float) cv.getHeight()) * 1.05f;
            bgM.reset(); bgM.setScale(gs, gs);
            bgM.postTranslate((w - cv.getWidth() * gs) / 2f, (h - cv.getHeight() * gs) / 2f);
            bgP.setShader(null); bgP.setAlpha(255);
            c.drawBitmap(cv, bgM, bgP);
            if (scGrad == null || scGradH != h) {
                scGradH = h;
                scGrad = new LinearGradient(0, 0, 0, h,
                        new int[]{0x59000000, 0x33000000, 0xB3000000},
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
            }
            scP.setShader(scGrad); c.drawRect(0, 0, w, h, scP); scP.setShader(null);
        } else if ((layout == Nv145PlPure.LAYOUT_GAMBAR || layout == Nv145PlPure.LAYOUT_KARTU)
                && (gamBlur != null || (cf293 >= 0f && face.mixOldGamBlur != null))) {


            if (cf293 >= 0f && face.mixOldGamBlur != null && face.mixOldGamBlur != gamBlur) {
                drawGamBlur(c, face.mixOldGamBlur, w, h, 255);
                if (gamBlur != null)
                    drawGamBlur(c, gamBlur, w, h,
                            Math.round(255 * Nv293ClasicPure.coverAlpha(cf293)));
            } else if (gamBlur != null) drawGamBlur(c, gamBlur, w, h, 255);
            else drawGamBlur(c, face.mixOldGamBlur, w, h, 255);
        } else if (b != null) {
            float s = Math.max(w / (float) b.getWidth(), h / (float) b.getHeight()) * 1.15f;
            bgM.reset();
            bgM.setScale(s, s);
            bgM.postTranslate((w - b.getWidth() * s) / 2f, (h - b.getHeight() * s) / 2f);
            bgP.setShader(null);
            bgP.setAlpha(layout == Nv145PlPure.LAYOUT_LAND ? 120
                    : layout == Nv145PlPure.LAYOUT_GAMBAR ? 255 : 235);
            c.drawBitmap(b, bgM, bgP);
            bgP.setAlpha(255);
        }
        if (layout == Nv145PlPure.LAYOUT_KARTU) {


            if (kartuBg == null || kartuBgH != h || kartuBgA != gamA) {
                kartuBgH = h; kartuBgA = gamA;
                int dk = Color.rgb(Color.red(gamA) / 4, Color.green(gamA) / 4,
                        Color.blue(gamA) / 4);
                kartuBg = new LinearGradient(0, 0, 0, h,
                        new int[]{0xB3000000, (dk & 0x00FFFFFF) | 0x59000000,
                                0x8C000000, 0xE6000000},
                        new float[]{0f, 0.38f, 0.68f, 1f}, Shader.TileMode.CLAMP);
            }
            scP.setShader(kartuBg);
            c.drawRect(0, 0, w, h, scP);
            scP.setShader(null);
        } else if (layout == Nv145PlPure.LAYOUT_GAMBAR && !efisien) {


            if (cf293 >= 0f) {


                if (face.mixOldCover != null)
                    drawGamCover(c, face.mixOldCover, w, h, 255, 0f, false);
                if (cover != null && cover != face.mixOldCover)
                    drawGamCover(c, cover, w, h,
                            Math.round(255 * Nv293ClasicPure.coverAlpha(cf293)),
                            w * Nv293ClasicPure.slideFrac(cf293, face.mixMot(),
                                    efisien || Nv157Mode.efisien()), false);
            } else if (cover != null) drawGamCover(c, cover, w, h, 255, 0f, true);
            if (gamH != h) {
                gamH = h;
                gamTop = new LinearGradient(0, 0, 0, h * 0.20f,
                        0x4D000000, 0x00000000, Shader.TileMode.CLAMP);
                gamBot = new LinearGradient(0, h * 0.52f, 0, h,
                        0x00000000, 0x40000000, Shader.TileMode.CLAMP);
                gamShade = null;
            }
            int shadeA293 = cf293 >= 0f
                    ? Nv293ClasicPure.blend(face.mixOldGamA, gamA, cf293) : gamA;
            if (gamShade == null || gamShadeA != shadeA293) {
                gamShadeA = shadeA293;
                int dk = Color.rgb(Color.red(shadeA293) * 45 / 100, Color.green(shadeA293) * 45 / 100,
                        Color.blue(shadeA293) * 45 / 100);
                gamShade = new LinearGradient(0, h * 0.34f, 0, h,
                        0x00000000, (dk & 0x00FFFFFF) | 0x99000000, Shader.TileMode.CLAMP);
            }
            scP.setShader(gamShade);
            c.drawRect(0, h * 0.34f, w, h, scP);
            scP.setShader(gamTop);
            c.drawRect(0, 0, w, h * 0.20f, scP);
            scP.setShader(gamBot);
            c.drawRect(0, h * 0.52f, w, h, scP);
            scP.setShader(null);
        } else if (layout == Nv145PlPure.LAYOUT_LAND) {
            scP.setShader(null);
            scP.setColor(0x99000000);
            c.drawRect(0, 0, w, h, scP);
        } else {
            if (scGrad == null || scGradH != h) {
                scGradH = h;
                scGrad = new LinearGradient(0, h * 0.45f, 0, h, 0x10000000, 0xB0000000, Shader.TileMode.CLAMP);
            }
            scP.setShader(scGrad);
            c.drawRect(0, 0, w, h, scP);
            scP.setShader(null);
        }
        if (oldBg292) { blur = keepBlur292; gamBlur = keepGamBlur292; gamA = keepGamA292; }
    }


    void drawGamBlur(Canvas c, Bitmap bmp, int w, int h, int alpha) {
        float gs = Math.max(w / (float) bmp.getWidth(),
                h / (float) bmp.getHeight()) * 1.12f;
        bgM.reset();
        bgM.setScale(gs, gs);
        bgM.postTranslate((w - bmp.getWidth() * gs) / 2f,
                (h - bmp.getHeight() * gs) / 2f);
        bgP.setShader(null);
        bgP.setAlpha(alpha);
        c.drawBitmap(bmp, bgM, bgP);
        bgP.setAlpha(255);
    }


    void drawGamCover(Canvas c, Bitmap cv, int w, int h, int alpha,
                      float shiftX, boolean cacheFade) {
        float cs = w / (float) cv.getWidth();
        float ch = cv.getHeight() * cs;
        if (ch > h * 0.62f) { cs = (h * 0.62f) / cv.getHeight(); ch = h * 0.62f; }
        bgM.reset();
        bgM.setScale(cs, cs);
        bgM.postTranslate((w - cv.getWidth() * cs) / 2f + shiftX, 0f);
        bgP.setShader(null);
        bgP.setAlpha(alpha);
        LinearGradient fade;
        if (cacheFade) {
            if (gamFade == null || gamCh != ch) {
                gamCh = ch;
                gamFade = new LinearGradient(0, ch * 0.52f, 0, ch,
                        0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);
            }
            fade = gamFade;
        } else fade = new LinearGradient(0, ch * 0.52f, 0, ch,
                0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);
        int sc = c.saveLayer(0, 0, w, ch, null);
        c.drawBitmap(cv, bgM, bgP);
        gamP.setShader(fade);
        gamP.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        c.drawRect(0, 0, w, ch, gamP);
        gamP.setXfermode(null);
        gamP.setShader(null);
        c.restoreToCount(sc);
        bgP.setAlpha(255);
    }


    final class Lyr {
        final List<String> text = new ArrayList<String>();
        final List<String> subs = new ArrayList<String>();
        long[] times = new long[0];
        boolean synced, loaded;
        StaticLayout[] lay;
        float layW = -1, laySize;
        int layAlign = -1;

        void clear() { text.clear(); subs.clear(); times = new long[0]; synced = false; loaded = false; lay = null; layAlign = -1; }


        void setRows(List<Nv151LyFx.Row> rows) {
            text.clear(); subs.clear();
            times = new long[rows.size()];
            for (int i = 0; i < rows.size(); i++) {
                Nv151LyFx.Row r = rows.get(i);
                text.add(r.main == null ? "" : r.main);
                subs.add(r.sub);
                times[i] = r.t;
            }
            Nv121Lrc.Lyrics pl = lyrL;
            synced = pl == null || (pl.synced && !pl.estimated);
            loaded = true;
            lay = null; layAlign = -1;
        }

        void set(Nv121Lrc.Lyrics L) {
            clear();
            loaded = true;
            if (L == null || L.lines.isEmpty()) return;
            synced = L.synced && !L.estimated;
            times = new long[L.lines.size()];
            for (int i = 0; i < L.lines.size(); i++) {
                Nv121Lrc.Line ln = L.lines.get(i);
                text.add(ln.text == null ? "" : Nv250Rom.maybe(ln.text));
                subs.add(null);
                times[i] = ln.t;
            }
            lay = null; layAlign = -1;
        }

        void layouts(float width, float size, TextPaint tp) { layouts(width, size, tp, false); }

        void layouts(float width, float size, TextPaint tp, boolean left) {
            int al = left ? 1 : 0;
            if (lay != null && layW == width && laySize == size && layAlign == al) return;
            layW = width; laySize = size; layAlign = al;
            tp.setTextSize(size);
            lay = new StaticLayout[text.size()];
            for (int i = 0; i < text.size(); i++) {
                String s = text.get(i).trim();
                if (s.isEmpty()) s = "♪";
                String sub = i < subs.size() ? subs.get(i) : null;
                CharSequence cs = s;
                if (sub != null && !sub.trim().isEmpty()) {
                    android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(s);
                    int a0 = sb.length();
                    sb.append('\n').append(sub.trim());
                    sb.setSpan(new android.text.style.RelativeSizeSpan(left ? 0.60f : 0.72f), a0, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sb.setSpan(new android.text.style.StyleSpan(Typeface.NORMAL), a0, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    cs = sb;
                }


                lay[i] = new StaticLayout(cs, tp, (int) Math.max(10, width),
                        left ? Layout.Alignment.ALIGN_NORMAL : Layout.Alignment.ALIGN_CENTER,
                        left ? 1.08f : 1.05f, 0f, false);
            }
        }
    }


    final class Face extends View {
        boolean geomDirty = true, lyricsOpen;


        String mixLastId, mixOldTitle, mixOldArtist;
        String mixOldLyric, mixOldAlbum;
        long mixOldPos, mixOldDur, mixOldPosAt;
        Bitmap mixOldCover, mixOldBlur, mixOldGamBlur;
        int mixOldGamA = 0xFF2E7D8C, mixOldGamB = 0xFF7FE0E8,
                mixOldGamC = 0xFF3FA8BC, mixOldGamTint = 0xFFCDEFF2, mixOldAccent = 0xFF6FA8B8;
        long mixTransAt, mixTransDur, mixLockSeenAt;
        boolean mixTransOn;


        void snapshotMixOld() {
            mixOldCover = cover; mixOldBlur = blur; mixOldGamBlur = gamBlur;
            mixOldGamA = gamA; mixOldGamB = gamB; mixOldGamC = gamC;
            mixOldGamTint = gamTint; mixOldAccent = accent;
            mixOldTitle = now.title; mixOldArtist = now.artist;


            mixOldAlbum = null;
            try { if (now.md != null && now.md.album != null && now.md.album.title != null
                    && now.md.album.title.length() > 0) mixOldAlbum = now.md.album.title; } catch (Throwable ignored) {}
            mixOldPos = pos(); mixOldDur = now.dur; mixOldPosAt = SystemClock.uptimeMillis();
            mixOldLyric = null;
            try {
                Nv121Lrc.Lyrics L = lyrL;
                if (L != null && L.synced && !L.empty()) {
                    int cur = L.at(lyrPos());
                    if (cur >= 0 && L.lines.get(cur).text != null
                            && L.lines.get(cur).text.trim().length() > 0)
                        mixOldLyric = Nv250Rom.maybe(L.lines.get(cur).text.trim());
                }
            } catch (Throwable ignored) {}
        }


        float clasicF(long t) {
            if (layout != Nv145PlPure.LAYOUT_GAMBAR) return -1f;
            float f = mixFrac(t);
            return Nv293ClasicPure.active(mixTransOn, f, mixMot(),
                    efisien || Nv157Mode.efisien()) ? f : -1f;
        }

        int mixMot() {
            try { return Nv174Ui.motionMode(); } catch (Throwable ignored) { return 0; }
        }

        float mixFrac(long t) {
            return mixTransOn ? Nv292KartuPure.frac(t - mixTransAt, mixTransDur) : 1f;
        }


        boolean kartuTransRot(long t) {
            return layout == Nv145PlPure.LAYOUT_KARTU
                    && Nv292KartuPure.locked(mixTransOn, mixFrac(t), mixMot(),
                            efisien || Nv157Mode.efisien());
        }


        boolean kartuHoldCover() {
            long t = SystemClock.uptimeMillis();
            return kartuTransRot(t) && !Nv292KartuPure.showNew(mixFrac(t));
        }

        long kartuHoldRemainMs() {
            return Nv292KartuPure.msToSwap(SystemClock.uptimeMillis() - mixTransAt, mixTransDur);
        }


        boolean kartuLocked() {
            return kartuTransRot(SystemClock.uptimeMillis());
        }
        final float[] vin = new float[4], arc = new float[5];
        float spinA, spinV;
        long lastFrame;

        static final int T_NONE = 0, T_SEEK = 1, T_VOL = 2, T_BTN = 3, T_GEST = 4, T_LYR = 5, T_KARTU = 6, T_LOCK = 7, T_PINCH = 8, T_DISC = 9;
        int tmode;
        String pressed;
        float downX, downY, seekF = -1;


        float zoom307 = 1f, zoomTgt307 = 1f;
        float pinchSpan307, pinchZoom307;
        boolean downOnKartu307;
        long downAt307, lastTapAt307;
        float lastTapX307, lastTapY307;
        boolean discEngaged307;
        float discLastAng307, discAccum307, discVel307;
        long discLastT307;


        float downRawX, downRawY, lastRawY;
        Runnable chordLong; boolean chordFired;
        boolean dragDown, horiz;
        float dragApplied;
        float dragDispatched;
        boolean dragFlushPosted;
        final Runnable dragFlush = new Runnable() {
            public void run() { dragFlushPosted = false; flushDrag(); }
        };
        boolean dragAnimCancelled;
        VelocityTracker vt;
        final int slop;

        float lyrScroll, manual;
        long manualAt;


        float wideFrac, wideTgt, wideSyncTarget;
        boolean wideSnap, wideManualOn;
        long wideOpenAt;


        boolean wideUserDown;
        float wideFontDp = 30f;


        boolean wideOpening() {
            return wideOpenAt > 0
                    && SystemClock.uptimeMillis() - wideOpenAt < 900;
        }
        float lyrAnchorMinY;
        final Path lyrClip = new Path();
        RectF lyrRect = new RectF();


        final List<RectF> hitR = new ArrayList<RectF>();
        final List<String> hitK = new ArrayList<String>();
        int hitCount;
        final RectF landL = new RectF(), landFar = new RectF(), landCtl = new RectF(),
                landMid = new RectF(), landLm = new RectF();

        final String[] fitSrc = new String[8], fitOut = new String[8];
        final float[] fitSize = new float[8], fitW = new float[8];
        final boolean[] fitBold = new boolean[8];
        int fitNext;

        RadialGradient labGrad; int labGradAccent; float labCx, labCy, labR = -1f;
        LinearGradient barGrad; int barGradAccent; float barGradW = -1f;
        final TextPaint subPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        StaticLayout subLayout; String subText; int subWidth = -1;
        final String[] VINYL_KS = {"lyrics", "queue", "shuffle", "repeat"};
        final String[] VINYL_KS1 = {"lyrics", "queue", "shuffle", "repeat1"};
        final String[] VINYL_IDS = {"lyrics", "queue", "shuffle", "repeat"};
        final String[] LAND_KS = {"shuffle", "prev", "play", "next", "repeat"};
        final String[] LAND_KS_P = {"shuffle", "prev", "pause", "next", "repeat"};
        final String[] LAND_KS1 = {"shuffle", "prev", "play", "next", "repeat1"};
        final String[] LAND_KS1_P = {"shuffle", "prev", "pause", "next", "repeat1"};
        final String[] LAND_IDS = {"shuffle", "prev", "play", "next", "repeat"};
        final String[] LAND_IK = {"device", "headphones", "queue"};
        final String[] LAND_IID = {"output", "bt", "queue"};
        final String[] PT_IDS = {"pt147_0", "pt147_1", "pt147_2", "pt147_3"};
        RectF volTrack = new RectF(), barRect = new RectF();
        BitmapShader coverShader, centerShader;
        Bitmap shaderFor, centerFor;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        final TextPaint lp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        final Matrix m = new Matrix();


        final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);
        final int[] DISC_COLS = {0xFF15151A, 0xFF08080A, 0xFF111114};
        final float[] DISC_POS = {0f, 0.92f, 1f};
        final int[] SHEEN_COLS = {0x00FFFFFF, 0x24FFFFFF, 0x00FFFFFF, 0x00FFFFFF, 0x18FFFFFF, 0x00FFFFFF, 0x00FFFFFF};
        final float[] SHEEN_POS = {0f, 0.08f, 0.18f, 0.5f, 0.58f, 0.68f, 1f};
        final Path ringPath = new Path();
        RadialGradient discGrad; SweepGradient sheenGrad;
        float discCx, discCy, discR = -1f;
        final float[] spinOut = new float[2];
        final float[] ptA = new float[2], ptB = new float[2], ptC = new float[2];
        final RectF tmpR = new RectF(), tmpR2 = new RectF(), tmpR3 = new RectF();
        String[] labCache; int labKind = -1; long labAt;
        String logoCache; long logoAt;
        long timeSec = -1, durSec = -1; String timeStr, durStr;

        Face(Context c) {
            super(c);
            slop = ViewConfiguration.get(c).getScaledTouchSlop();
            lp.setTypeface(BOLD);
            lp.setColor(Color.WHITE);
            lp.setShadowLayer(dp(3), 0, 0, 0xCC000000);
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { geomDirty = true; }

        void hit(String k, float cx, float cy, float half) {
            hitRect(k, cx - half, cy - half, cx + half, cy + half);
        }


        void hitRect(String k, float l, float t, float r, float b) {
            RectF rf;
            if (hitCount < hitR.size()) { rf = hitR.get(hitCount); hitK.set(hitCount, k); }
            else { rf = new RectF(); hitR.add(rf); hitK.add(k); }
            rf.set(l, t, r, b);
            hitCount++;
        }


        long heartAnimAt; boolean heartAnimLiked;
        void heartIcon(Canvas c, float cx, float cy, float size, int col) {
            long dt = SystemClock.uptimeMillis() - heartAnimAt;
            boolean anim = heartAnimAt > 0 && dt < 520;
            try { if (Nv174Ui.motionMode() == 2) anim = false; } catch (Throwable ignored) {}
            if (!anim) { icon(c, now.liked ? "heart_on" : "heart", cx, cy, size, col); return; }
            float t = dt / 520f;
            float pop = heartAnimLiked
                    ? 1f + 0.55f * (float) Math.sin(Math.min(1f, t * 1.15f) * Math.PI)
                    : 1f - 0.30f * (float) Math.sin(t * Math.PI);
            Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
            rp.setStyle(Paint.Style.STROKE);
            rp.setStrokeWidth(dp(2.2f) * (1f - t * 0.6f));
            rp.setColor(((int) ((1f - t) * 200) << 24) | 0xFF4D6D);
            c.drawCircle(cx, cy, size * (0.75f + t * 0.85f), rp);
            int sc = c.save();
            c.scale(pop, pop, cx, cy);
            icon(c, now.liked ? "heart_on" : "heart", cx, cy, size,
                    heartAnimLiked ? 0xFFFF4D6D : col);
            c.restoreToCount(sc);
            face.postInvalidateDelayed(16);
        }
        void icon(Canvas c, String k, float cx, float cy, float size, int col) {
            p.setShader(null);
            p.setColor(col);
            c.save();
            c.translate(cx - size / 2f, cy - size / 2f);
            Nv145PlIc.draw(c, k, size, p);
            c.restore();
            p.setStyle(Paint.Style.FILL);
        }

        void glass(Canvas c, RectF r, float rad, int fill) {


            int amt = Nv174Ui.glassAmtMode();
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            if (amt == 0) p.setColor((fill & 0x00FFFFFF) | ((fill >>> 24) > 0x80 ? (fill & 0xFF000000) : 0x2E000000));
            else if (amt == 2) p.setColor((fill & 0x00FFFFFF) | 0xFF000000);
            else p.setColor(fill);
            c.drawRoundRect(r, rad, rad, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(amt == 0 ? 1.8f : 1));
            p.setColor(amt == 0 ? 0x80FFFFFF : 0x26FFFFFF);
            c.drawRoundRect(r, rad, rad, p);
            if (amt == 0) {


                c.save();
                Path clip = new Path(); clip.addRoundRect(r, rad, rad, Path.Direction.CW);
                c.clipPath(clip);
                p.setStyle(Paint.Style.FILL);


                float hx = r.centerX(), hy = r.top + r.height() * 0.18f;
                float hr = Math.max(r.width() * 0.62f, dp(30));
                Matrix hm = new Matrix();
                hm.setScale(1f, Math.max(0.12f, r.height() / (hr * 2.4f)), hx, hy);
                RadialGradient hg = new RadialGradient(hx, hy, hr,
                        new int[]{0x40FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
                hg.setLocalMatrix(hm);
                p.setShader(hg);
                c.drawRect(r, p);
                p.setShader(null);
                p.setColor(0x14FFFFFF);
                Path shine = new Path();
                shine.moveTo(r.left + r.width() * 0.08f, r.bottom);
                shine.lineTo(r.left + r.width() * 0.42f, r.top);
                shine.lineTo(r.left + r.width() * 0.62f, r.top);
                shine.lineTo(r.left + r.width() * 0.28f, r.bottom);
                shine.close(); c.drawPath(shine, p);

                float by2 = r.bottom - r.height() * 0.10f;
                Matrix bm = new Matrix();
                bm.setScale(1f, Math.max(0.10f, r.height() / (hr * 3f)), hx, by2);
                RadialGradient bg2 = new RadialGradient(hx, by2, hr,
                        new int[]{0x1FFFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
                bg2.setLocalMatrix(bm);
                p.setShader(bg2);
                c.drawRect(r, p);
                p.setShader(null);
                c.restore();
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(2.6f)); p.setColor(0xB3FFFFFF);
                c.drawRoundRect(r, rad, rad, p);
                p.setStrokeWidth(dp(1.2f)); p.setColor(0x66FFFFFF);
                tmpR.set(r.left + dp(2), r.top + dp(2), r.right - dp(2), r.bottom - dp(2));
                c.drawRoundRect(tmpR, rad, rad, p);
            }
            p.setStyle(Paint.Style.FILL);
        }

        String fit(String s, float size, float maxW, boolean bold) {
            String src = s == null ? "" : s;


            for (int i = 0; i < fitSrc.length; i++) {
                if (src.equals(fitSrc[i]) && fitSize[i] == size && fitW[i] == maxW
                        && fitBold[i] == bold) return fitOut[i];
            }
            tp.setTextSize(size);
            tp.setTypeface(bold ? BOLD : Typeface.DEFAULT);
            String out = TextUtils.ellipsize(src, tp, maxW, TextUtils.TruncateAt.END).toString();
            int slot = fitNext; fitNext = (fitNext + 1) % fitSrc.length;
            fitSrc[slot] = src; fitSize[slot] = size; fitW[slot] = maxW;
            fitBold[slot] = bold; fitOut[slot] = out;
            return out;
        }

        void text(Canvas c, String s, float x, float y, float size, int col, boolean bold, Paint.Align al) {
            textA(c, s, x, y, size, col, bold, al, 1f);
        }


        void textA(Canvas c, String s, float x, float y, float size, int col, boolean bold, Paint.Align al, float mul) {
            tp.setTextSize(size);
            tp.setTypeface(bold ? BOLD : Typeface.DEFAULT);
            tp.setTextAlign(al);


            tp.setStyle(Paint.Style.STROKE);
            tp.setStrokeWidth(Math.max(1.6f, size * 0.14f));
            tp.setStrokeJoin(Paint.Join.ROUND);
            tp.setColor((Math.round(0xB3 * mul) << 24));
            c.drawText(s, x, y, tp);
            tp.setStyle(Paint.Style.FILL);
            tp.setColor((Math.round((col >>> 24) * mul) << 24) | (col & 0x00FFFFFF));
            c.drawText(s, x, y, tp);
            tp.setTextAlign(Paint.Align.LEFT);
        }


        @Override protected void onDraw(Canvas c) {
            long t = SystemClock.uptimeMillis();
            long dt = lastFrame == 0 ? 16 : t - lastFrame;
            lastFrame = t;


            if (now.has && !(lyricsOpen && layout == Nv145PlPure.LAYOUT_GAMBAR))
                stepMixTransition(t);
            if (pendOn && !kartuHoldCover()) applyPendingCover();


            long spinDt = Nv174Ui.fxVinylMode() == 1 ? dt / 2 : dt;


            if (tmode != T_DISC) {
                Nv145PlPure.spinInto(spinOut, spinA, spinV, now.playing && active && !efisien, spinDt);
                spinA = spinOut[0]; spinV = spinOut[1];
            }
            hitCount = 0;
            if (!now.has || layout != Nv145PlPure.LAYOUT_KARTU) {
                if (kartuBox.getVisibility() != View.GONE) {
                    kartuBox.setVisibility(View.GONE);
                    kartuVid.setPlaying(false);
                }
            }
            if (!now.has) {
                text(c, t("pl145_nothing"), getWidth() / 2f, getHeight() / 2f, dp(16), 0xCCFFFFFF, false, Paint.Align.CENTER);
            } else if (lyricsOpen && layout == Nv145PlPure.LAYOUT_GAMBAR) drawWideLyrics(c, dt);
            else if (layout == Nv145PlPure.LAYOUT_LAND) drawLand(c, dt);
            else if (layout == Nv145PlPure.LAYOUT_GAMBAR) {
                float cf293 = clasicF(t);
                if (cf293 >= 0f) {


                    int kA = gamA, kB = gamB, kC = gamC, kT = gamTint, kAc = accent;
                    gamA = Nv293ClasicPure.blend(mixOldGamA, gamA, cf293);
                    gamB = Nv293ClasicPure.blend(mixOldGamB, gamB, cf293);
                    gamC = Nv293ClasicPure.blend(mixOldGamC, gamC, cf293);
                    gamTint = Nv293ClasicPure.blend(mixOldGamTint, gamTint, cf293);
                    accent = Nv293ClasicPure.blend(mixOldAccent, accent, cf293);
                    try { drawGambar(c, dt); } finally {
                        gamA = kA; gamB = kB; gamC = kC; gamTint = kT; accent = kAc;
                    }
                    Nv145PlView.this.invalidate();
                } else drawGambar(c, dt);
            }
            else if (layout == Nv145PlPure.LAYOUT_KARTU) drawKartu(c, dt);
            else drawVinyl(c, dt);

            if (now.has && !(lyricsOpen && layout == Nv145PlPure.LAYOUT_GAMBAR)) drawMixTransition(c, t);


            boolean anim = active && !Nv189BPure.freezeFace(Nv145Pl.following, Nv145Pl.dragging)
                    && ((!efisien && Nv145PlPure.spinning(spinV, now.playing)) || lyricsVisible() || tmode == T_SEEK || (quickOn && now.playing)


                    || (now.playing && (layout == Nv145PlPure.LAYOUT_KARTU || layout == Nv145PlPure.LAYOUT_GAMBAR))
                    || kartuTouch || kartuRotX != 0f || kartuRotY != 0f
                    || zoom307 != zoomTgt307 || tmode == T_PINCH
                    || (tmode == T_DISC && discEngaged307)
                    || mixTransOn || Nv149Mix.lock != null
                    );
            long frameMs = Nv176PlayerPure.efisienFrameMs(efisien, tmode == T_SEEK);


            if (anim && frameMs == 0 && lyricsOpen && tmode != T_SEEK && !kartuTouch)
                frameMs = 33L;
            if (anim && frameMs > 0) postInvalidateDelayed(frameMs);
            else if (anim) postInvalidateOnAnimation();


            else if (active && fx.loadState() == Nv160LyrPure.LOADING)
                postInvalidateDelayed(Nv160LyrPure.frameMs(Nv157Mode.efisien()));
        }


        void stepMixTransition(long t) {
            try {
                Nv149MixPure.Plan lock = Nv149Mix.lock;
                if (lock != null) mixLockSeenAt = t;
                boolean xf = false;
                try { com.metrolist.music.playback.MusicService s = Nv149Mix.svc(); xf = s != null && s.crossfadeEnabled; } catch (Throwable ignored) {}
                if (now.id != null && mixLastId != null && !now.id.equals(mixLastId)
                        && (lock != null || t - mixLockSeenAt < 4000 || xf)) {
                    mixTransOn = true;
                    mixTransAt = t;
                    mixTransDur = lock != null ? Math.max(1800, Math.min(6000, lock.overlapMs)) : 2500;


                    if (kartuTransRot(t)) {
                        kartuTouch = false; kartuTgtX = 0f; kartuTgtY = 0f;


                        if (tmode == T_KARTU || tmode == T_PINCH) tmode = T_LOCK;
                        zoomTgt307 = 1f;
                    }
                }
                if (now.id != null && !now.id.equals(mixLastId)) {

                    if (!mixTransOn) { mixOldCover = cover; mixOldTitle = now.title; mixOldArtist = now.artist; }
                    mixLastId = now.id;
                }
                if (cover != null && !mixTransOn) mixOldCover = cover;
                if (now.title != null && !mixTransOn) { mixOldTitle = now.title; mixOldArtist = now.artist; }
            } catch (Throwable ignored) {}
        }


        void drawMixTransition(Canvas c, long t) {
            try {
                Nv149MixPure.Plan lock = Nv149Mix.lock;
                int mot = 0;
                try { mot = Nv174Ui.motionMode(); } catch (Throwable ignored) {}
                boolean calm = efisien || mot != 0;
                float w = getWidth(), h = getHeight();
                if (lock != null || mixTransOn) {
                    if (layout == Nv145PlPure.LAYOUT_GAMBAR) {


                        float ly = h - insetB - dp(252);
                        text(c, "Mixing", w / 2f, ly, dp(12.5f), 0xCCFFFFFF, false, Paint.Align.CENTER);
                    } else {
                        float ly = h * 0.72f;
                        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                        p.setColor(0xCC000000);
                        RectF pill = new RectF(w / 2f - dp(44), ly - dp(14), w / 2f + dp(44), ly + dp(14));
                        c.drawRoundRect(pill, dp(14), dp(14), p);
                        text(c, "Mixing", w / 2f, ly + dp(5), dp(13), 0xFFFFFFFF, false, Paint.Align.CENTER);
                    }
                }
                if (!mixTransOn) return;
                float f = mixTransDur <= 0 ? 1f : (t - mixTransAt) / (float) mixTransDur;
                if (f >= 1f) {
                    mixTransOn = false;
                    if (layout == Nv145PlPure.LAYOUT_GAMBAR)
                        Nv145PlView.this.invalidate();
                    return;
                }
                if (layout == Nv145PlPure.LAYOUT_GAMBAR) return;
                if (calm) return;
                float e = f * f * (3f - 2f * f);
                if (mixOldCover != null && mixOldCover != cover
                        && layout != Nv145PlPure.LAYOUT_KARTU) {
                    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                    p.setAlpha((int) (255 * (1f - e)));
                    c.save();
                    android.graphics.Path clip = new android.graphics.Path();
                    RectF dst;
                    if (layout == Nv145PlPure.LAYOUT_LAND) {

                        float size = Math.min(w, h) * 0.62f;
                        float scale = mot == 1 ? 1f : 1f + 0.05f * e;
                        float cx = w / 2f, cy = h * 0.34f;
                        dst = new RectF(cx - size * scale / 2f, cy - size * scale / 2f,
                                cx + size * scale / 2f, cy + size * scale / 2f);
                        clip.addRoundRect(dst, dp(18), dp(18), android.graphics.Path.Direction.CW);
                    } else {


                        float cx = vin[0], cy = vin[1], r = vin[2], lr = vin[3];
                        Bitmap keep = cover;
                        cover = mixOldCover;
                        drawDisc(c, cx, cy, r, lr, true);
                        cover = keep;
                        c.save();
                        android.graphics.Path over = new android.graphics.Path();
                        over.addCircle(cx, cy, Math.max(1f, r * e), android.graphics.Path.Direction.CW);
                        c.clipPath(over);
                        drawDisc(c, cx, cy, r, lr, true);
                        c.restore();
                        c.restore();
                        dst = null;
                    }
                    if (dst != null) {
                        c.clipPath(clip);
                        c.drawBitmap(mixOldCover, null, dst, p);
                        c.restore();
                    }
                }
                if (mixOldTitle != null && !mixOldTitle.equals(now.title)) {
                    float slide = mot == 1 ? 0f : -dp(46) * e;
                    int alpha = (int) (255 * (1f - e));
                    text(c, mixOldTitle, dp(24) + slide, h * 0.60f, dp(20),
                            (alpha << 24) | 0xFFFFFF, true, Paint.Align.LEFT);
                    if (mixOldArtist != null)
                        text(c, mixOldArtist, dp(24) + slide, h * 0.60f + dp(24), dp(15),
                                (alpha << 24) | 0xCCCCCC, false, Paint.Align.LEFT);
                }

                try {
                    if (lyr.loaded && lyr.synced && !lyr.text.isEmpty()) {
                        long pp = pos();
                        int cur = Nv145PlPure.lineAt(lyr.times, pp);
                        int nxt = cur + 1;
                        if (nxt >= 0 && nxt < lyr.text.size()) {
                            int alpha = (int) (220 * e);
                            text(c, "♪ " + lyr.text.get(nxt), dp(24), h * 0.66f, dp(15),
                                    (alpha << 24) | 0xFFFFFF, false, Paint.Align.LEFT);
                        }
                    }
                } catch (Throwable ignored) {}
            } catch (Throwable ignored) {}
        }

        boolean lyricsVisible() { return layout == Nv145PlPure.LAYOUT_LAND || lyricsOpen; }


        void drawDisc(Canvas c, float cx, float cy, float r, float lr, boolean showLabel) {

            Path ring = ringPath;
            ring.rewind();
            ring.setFillType(Path.FillType.EVEN_ODD);
            ring.addCircle(cx, cy, r, Path.Direction.CW);
            ring.addCircle(cx, cy, lr, Path.Direction.CW);
            if (discGrad == null || discCx != cx || discCy != cy || discR != r) {
                discCx = cx; discCy = cy; discR = r;
                discGrad = new RadialGradient(cx, cy, r, DISC_COLS, DISC_POS, Shader.TileMode.CLAMP);
                sheenGrad = new SweepGradient(cx, cy, SHEEN_COLS, SHEEN_POS);
            }


            p.setStyle(Paint.Style.FILL); p.setShader(null);


            if (showLabel) {
                p.setColor(0xA6000000);
                c.drawCircle(cx + dp(10), cy + dp(18), r, p);
                p.setColor(0xFF050506);
                c.drawCircle(cx, cy, r, p);
            } else {
                c.save(); c.translate(dp(10), dp(18));
                p.setColor(0xA6000000); c.drawPath(ring, p);
                c.restore();
                p.setColor(0xFF050506); c.drawPath(ring, p);
            }
            p.setColor(0xFF0A0A0D);
            c.drawPath(ring, p);
            p.setShader(discGrad);
            c.drawPath(ring, p);
            p.setShader(null);

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, dp(0.8f)));
            float step = dp(2.6f);
            int i = 0;
            for (float rr = lr + dp(5); rr < r - dp(3); rr += step, i++) {
                p.setColor((i % 3 == 0) ? 0x40FFFFFF : 0x22FFFFFF);
                c.drawCircle(cx, cy, rr, p);
            }

            c.save();
            c.clipPath(ring);
            p.setStyle(Paint.Style.FILL);
            p.setShader(sheenGrad);
            p.setAlpha(Nv174Ui.fxVinylMode() == 1 ? 110 : 255);
            c.drawCircle(cx, cy, r, p);
            p.setAlpha(255);
            p.setShader(null);
            c.restore();

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(6));
            p.setColor(0xFF030304);
            c.drawCircle(cx, cy, r - dp(3), p);
            p.setStrokeWidth(dp(3.5f));
            p.setColor(0xFF141419);
            c.drawCircle(cx, cy, r - dp(7), p);
            p.setStrokeWidth(dp(3.2f));
            p.setColor(0xB3FFFFFF);
            c.drawCircle(cx, cy, r - dp(1.6f), p);
            p.setStrokeWidth(dp(2.2f));
            p.setColor(0x59FFFFFF);
            c.drawCircle(cx, cy, r - dp(17), p);
            p.setStrokeWidth(dp(1.6f));
            p.setColor(0x33FFFFFF);
            c.drawCircle(cx, cy, r - dp(24), p);

            p.setColor(0xFF000000);
            p.setStrokeWidth(dp(9));
            c.drawCircle(cx, cy, lr + dp(4.5f), p);
            p.setColor(0x99FFFFFF);
            p.setStrokeWidth(dp(2.4f));
            c.drawCircle(cx, cy, lr + dp(9.5f), p);
            p.setStyle(Paint.Style.FILL);
            if (showLabel) drawLabel(c, cx, cy, lr);

            p.setColor(0xFF050505);
            c.drawCircle(cx, cy, Math.max(dp(4), lr * 0.04f), p);
            p.setColor(0x55FFFFFF);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1));
            c.drawCircle(cx, cy, Math.max(dp(4), lr * 0.04f), p);
            p.setStyle(Paint.Style.FILL);
        }

        void drawLabel(Canvas c, float cx, float cy, float lr) {
            Bitmap b = centerMode == Nv145PlPure.CENTER_PHOTO && centerBmp != null ? centerBmp : cover;
            if (b == null) {

                if (labGrad == null || labGradAccent != accent || labCx != cx || labCy != cy || labR != lr) {
                    labGradAccent = accent; labCx = cx; labCy = cy; labR = lr;
                    labGrad = new RadialGradient(cx, cy, lr, new int[]{accent, darker(accent)}, null, Shader.TileMode.CLAMP);
                }
                p.setShader(labGrad);
                c.drawCircle(cx, cy, lr, p);
                p.setShader(null);
                return;
            }
            BitmapShader sh;
            if (b == centerBmp) { if (centerShader == null || centerFor != b) { centerShader = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); centerFor = b; } sh = centerShader; }
            else { if (coverShader == null || shaderFor != b) { coverShader = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); shaderFor = b; } sh = coverShader; }
            float sc = 2 * lr / Math.min(b.getWidth(), b.getHeight());
            m.reset();
            m.setTranslate(-b.getWidth() / 2f, -b.getHeight() / 2f);
            m.postScale(sc, sc);
            m.postRotate(spinA);
            m.postTranslate(cx, cy);
            sh.setLocalMatrix(m);


            p.setShader(null); p.setAlpha(255); p.setColor(0xFF000000);
            c.drawCircle(cx, cy, lr + dp(2), p);
            p.setShader(sh); p.setAlpha(255);
            c.drawCircle(cx, cy, lr, p);
            p.setShader(null);
        }

        int darker(int col) { return Color.rgb(Color.red(col) * 6 / 10, Color.green(col) * 6 / 10, Color.blue(col) * 6 / 10); }


        void placeVideo(float cx, float cy, float lr, boolean show) {
            boolean v = show && centerMode == Nv145PlPure.CENTER_VIDEO;
            if (!v) { if (vidBox.getVisibility() != View.GONE) vidBox.setVisibility(View.GONE); return; }
            int size = Math.round(2 * lr);
            FrameLayout.LayoutParams lpp = (FrameLayout.LayoutParams) vidBox.getLayoutParams();
            if (lpp.width != size || lpp.height != size) { lpp.width = size; lpp.height = size; vidBox.setLayoutParams(lpp); }
            vidBox.setTranslationX(cx - lr);
            vidBox.setTranslationY(cy - lr);
            vidBox.setRotation(spinA);
            if (vidBox.getVisibility() != View.VISIBLE) vidBox.setVisibility(View.VISIBLE);
        }


        float yTransport, yPill, yTitle, yArtist;


        String tpKey; long tpMs = -2;
        long topPartMs() {
            try {
                Nv121Lrc.Lyrics L = lyrL;
                String key = now.id + "|" + (L == null ? 0 : L.lines.size())
                        + "|" + now.dur;
                if (key.equals(tpKey)) return tpMs;
                tpKey = key;
                tpMs = Nv121Lrc.topPartMs(L, now.dur);
                return tpMs;
            } catch (Throwable t) { return -1; }
        }

        void drawTopPart(Canvas c, float rightX, float cy) {
            String lab = "\u2605 Top Part";
            float tw = dp(92), th = dp(34);
            tmpR3.set(rightX - tw, cy - th / 2f, rightX, cy + th / 2f);
            glass(c, tmpR3, th / 2f, (gamA & 0x00FFFFFF) | 0x59000000);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.4f));
            p.setColor((gamB & 0x00FFFFFF) | 0xCC000000);
            c.drawRoundRect(tmpR3, th / 2f, th / 2f, p);
            p.setStyle(Paint.Style.FILL);
            text(c, lab, rightX - tw / 2f, cy + dp(4.5f), dp(12.5f),
                    0xFFFFFFFF, true, Paint.Align.CENTER);
            hitRect("toppart", tmpR3.left, tmpR3.top, tmpR3.right, tmpR3.bottom);
        }

        void drawTopMark(Canvas c, RectF bar) {
            long tp = topPartMs();
            if (tp < 0 || now.dur <= 0) return;
            float x = bar.left + bar.width() * (tp / (float) now.dur);
            p.setStyle(Paint.Style.FILL);
            p.setColor((gamB & 0x00FFFFFF) | 0xFF000000);
            c.drawCircle(x, bar.centerY(), dp(4.5f), p);
            p.setColor(0xFFFFFFFF);
            text(c, "\u2605", x, bar.top - dp(5), dp(10), 0xFFFFFFFF,
                    true, Paint.Align.CENTER);
        }

        void drawVinyl(Canvas c, long dt) {
            float w = getWidth(), h = getHeight();

            yTransport = h - insetB - dp(20) - dp(38);
            yPill = yTransport - dp(78);
            yTitle = yPill - dp(44);
            yArtist = yTitle - dp(30);

            int pk = Nv147Pt.nativeKind();
            float yMode = yArtist - dp(40);
            float limit = pk >= 0 ? yMode - dp(18) - dp(4) : yArtist - dp(14);
            float maxR = Nv145PlPure.maxR(limit, dp(34));
            boolean lyr = lyricsOpen;


            float lyrPanelBottom = pk >= 0 ? yMode - dp(26) : yArtist - dp(42);
            float lyrPanelTop = Nv183Pure.lyricsPanelTop(lyrPanelBottom, h, dp(160), dp(320), 1.075f * 0.5f * w + dp(14));
            if (lyr) maxR = Math.min(maxR, Nv183Pure.discCapBelowArc(lyrPanelTop, dp(14)));
            float floorFrac = lyr ? 0.5f : 0.9f;
            Nv145PlPure.vinylInto(vin, w, h, maxR, floorFrac);
            Nv145PlPure.arcInto(arc, w, h, dp(26), maxR, floorFrac);
            float cx = vin[0], cy = vin[1], r = vin[2], lr = vin[3];
            drawDisc(c, cx, cy, r, lr, centerMode != Nv145PlPure.CENTER_VIDEO || !vid.frameReady);
            placeVideo(cx, cy, lr, !lyr);

            float top = insetT + dp(10);
            p.setColor(0x99FFFFFF);
            tmpR.set(w / 2f - dp(20), top, w / 2f + dp(20), top + dp(4.5f));
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            hitRect("collapse", w / 2f - dp(60), top - dp(10), w / 2f + dp(60), top + dp(30));
            float mx = w - dp(30), my = top + dp(18);
            glassCircle(c, mx, my, dp(18));
            icon(c, "more", mx, my, dp(20), 0xF2FFFFFF);
            hit("more", mx, my, dp(24));

            float f = seekF >= 0 ? seekF : (now.dur > 0 ? pos() / (float) now.dur : 0f);
            drawArc(c, f);

            drawTopPart(c, w - dp(16), top + dp(64));
            try {
                long tp239 = topPartMs();
                if (tp239 >= 0 && now.dur > 0) {
                    Nv145PlPure.pointInto(ptB, arc, tp239 / (float) now.dur);
                    p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
                    c.drawCircle(ptB[0], ptB[1], dp(4.5f), p);
                    text(c, "\u2605", ptB[0], ptB[1] - dp(8), dp(10),
                            0xFFFFFFFF, true, Paint.Align.CENTER);
                }
            } catch (Throwable ignored) {}


            badgeBot = -1f;
            if (!lyr) {
                Nv145PlPure.pointInto(ptA, arc, 1f); float[] arcEnd = ptA;
                try {
                    float bw = Nv158Pl.badgeW(d, false);
                    if (bw > 0f) {
                        float badgeCy = Nv159PlPure.vinylBadgeCy(arc[0], arc[1], arc[2], arcEnd[1], w - dp(16), bw,
                                Nv158Pl.badgeH(d), dp(6), dp(38), pk >= 0 ? yMode - dp(28) : yArtist - dp(32));
                        Nv158Pl.drawBadge(c, w - dp(16), badgeCy, d, false);
                        badgeBot = badgeCy + Nv158Pl.badgeH(d) / 2f;
                    }
                } catch (Throwable ignored) {}
            }


            if (lyr) {
                lyrRect.set(dp(14), lyrPanelTop, w - dp(14), lyrPanelBottom);
                lyrAnchorMinY = lyrRect.top + dp(44);
                glass(c, lyrRect, dp(22), 0xE60B0C12);
                drawLyrics(c, lyrRect, dp(21), dt);
                lyrAnchorMinY = 0f;
                float xx = lyrRect.right - dp(22), yy = lyrRect.top + dp(22);
                icon(c, "close", xx, yy, dp(18), 0xCCFFFFFF);
                hit("lyrics", xx, yy, dp(22));
                float mx2 = xx - dp(40);
                icon(c, "more", mx2, yy, dp(18), 0xCCFFFFFF);
                hit("lyrmore", mx2, yy, dp(24));
                quickOn = false;
            } else quickOn = drawQuick(c, w, pk >= 0 ? yMode - dp(18) - dp(10) : yArtist - dp(32));


            if (!lyr && !quickOn && fx.loadState() != Nv160LyrPure.HIDE) {
                try {
                    int ls = fx.loadState();
                    String lab = Nv160Lyr.appString(getContext(), ls == Nv160LyrPure.FAILED);
                    float botY = pk >= 0 ? yMode - dp(28) : yArtist - dp(42);
                    Nv160Lyr.drawPill(c, w - dp(16), botY - dp(15), w * 0.62f, d,
                            ls, lab, SystemClock.uptimeMillis(), Nv157Mode.efisien());
                } catch (Throwable ignored) {}
            }
            if (pk >= 0) drawModePill(c, pk, w / 2f, yMode, w - dp(96), dt);


            float tw = w - dp(Nv161ChordPure.TITLE_RESERVE);
            text(c, fit(now.artist, dp(13), tw, true), w / 2f, yArtist, dp(13), 0xCCFFFFFF, true, Paint.Align.CENTER);
            text(c, fit(now.title, dp(24), tw, true), w / 2f, yTitle, dp(24), 0xFFFFFFFF, true, Paint.Align.CENTER);
            drawChordLogo(c, dp(Nv161ChordPure.logoCx(w / d)), dp(Nv161ChordPure.logoCy(yTitle / d)));

            float pillHalf = dp(Nv176PlayerPure.ambientPillHalfDp());
            float[] pillOff = Nv176PlayerPure.ambientPillOffsetsDp();
            tmpR.set(w / 2f - pillHalf, yPill - dp(25), w / 2f + pillHalf, yPill + dp(25));
            glass(c, tmpR, dp(18), 0x40000000);
            heartIcon(c, w / 2f + dp(pillOff[0]), yPill, dp(24), now.liked ? 0xFFFF4D6D : 0xF2FFFFFF);
            hit("heart", w / 2f + dp(pillOff[0]), yPill, dp(Nv176PlayerPure.ambientHitDp()));
            icon(c, "headphones", w / 2f + dp(pillOff[1]), yPill, dp(24), 0xFFD7F26B);
            hit("output", w / 2f + dp(pillOff[1]), yPill, dp(Nv176PlayerPure.ambientHitDp()));
            icon(c, "moon", w / 2f + dp(pillOff[2]), yPill, dp(24), 0xFFC4B5FD);
            hit("ambient", w / 2f + dp(pillOff[2]), yPill, dp(Nv176PlayerPure.ambientHitDp()));

            tmpR.set(w / 2f - dp(122), yTransport - dp(38), w / 2f + dp(122), yTransport + dp(38));
            glass(c, tmpR, dp(24), 0x40000000);
            tmpR.set(w / 2f - dp(36), yTransport - dp(32), w / 2f + dp(36), yTransport + dp(32));
            p.setColor((accent & 0x00FFFFFF) | 0xD0000000);
            c.drawRoundRect(tmpR, dp(20), dp(20), p);
            icon(c, now.playing ? "pause" : "play", w / 2f, yTransport, dp(32), 0xFF101418);
            hit("play", w / 2f, yTransport, dp(36));
            icon(c, "prev", w / 2f - dp(80), yTransport, dp(32), 0xFFFFFFFF);
            hit("prev", w / 2f - dp(80), yTransport, dp(30));
            icon(c, "next", w / 2f + dp(80), yTransport, dp(32), 0xFFFFFFFF);
            hit("next", w / 2f + dp(80), yTransport, dp(30));

            float lx = dp(30), y0 = yArtist - dp(6), y1 = yTransport + dp(10);
            String[] ks = now.repeat == 1 ? VINYL_KS1 : VINYL_KS;
            for (int i = 0; i < 4; i++) {
                float yy = y0 + (y1 - y0) * i / 3f;
                boolean on = i == 0 ? lyricsOpen : i == 2 ? now.shuffle : i == 3 && now.repeat != 0;
                icon(c, ks[i], lx, yy, dp(23), on ? accentOn() : 0xE6FFFFFF);
                if (on && i > 0) { p.setColor(accentOn()); c.drawCircle(lx, yy + dp(15), dp(2), p); }
                hit(VINYL_IDS[i], lx, yy, dp(22));
            }

            float vx = w - dp(26);
            volTrack.set(vx - dp(3), yArtist - dp(30), vx + dp(3), yTransport + dp(26));
            drawVolume(c, volTrack, true);
        }

        int accentOn() { return 0xFFFFFFFF == accent ? 0xFF9BE7FF : lighter(accent); }
        int lighter(int col) { return Color.rgb(Math.min(255, Color.red(col) + 60), Math.min(255, Color.green(col) + 60), Math.min(255, Color.blue(col) + 60)); }


        LinearGradient pillGrad; int pillGradKey; float pillGradL = -1f, pillGradR = -1f;
        float puck = -1f;
        int puckKind = -2;

        void drawModePill(Canvas c, int kind, float cx, float cy, float maxW, long dt) {


            long nowMs = SystemClock.uptimeMillis();
            if (labCache == null || labKind != kind || nowMs - labAt > 2000) {
                labKind = kind; labAt = nowMs;
                labCache = Nv147Pt.nativeLabels(getContext(), kind);
            }
            String[] lab = labCache;
            int n = lab.length;
            float pw = Math.min(maxW, dp(Nv147PtPure.width(kind, 168f) + 8f)), ph = dp(36), pad = dp(3);
            RectF r = tmpR2; r.set(cx - pw / 2f, cy - ph / 2f, cx + pw / 2f, cy + ph / 2f);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x61000000);
            c.drawRoundRect(r, ph / 2f, ph / 2f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(0.8f)); p.setColor(0x38FFFFFF);
            c.drawRoundRect(r, ph / 2f, ph / 2f, p);
            p.setStyle(Paint.Style.FILL);
            int sel = Nv147Pt.nativeSel(kind);
            if (puck < 0 || puckKind != kind) { puck = sel; puckKind = kind; }
            puck = Nv147PtPure.ease(puck, sel, dt);
            float segW = (pw - 2 * pad) / n;
            RectF pr = tmpR3; pr.set(r.left + pad + puck * segW, r.top + pad, r.left + pad + (puck + 1) * segW, r.bottom - pad);
            float rr = pr.height() / 2f;

            if (pillGrad == null || pillGradKey != (gamA ^ gamB) || pillGradL != r.left || pillGradR != r.right) {
                pillGradKey = gamA ^ gamB; pillGradL = r.left; pillGradR = r.right;
                pillGrad = new LinearGradient(r.left, 0, r.right, 0, gamA, gamB, Shader.TileMode.CLAMP);
            }
            p.setShader(pillGrad);
            c.drawRoundRect(pr, rr, rr, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(0.8f)); p.setColor(0x4DFFFFFF);
            c.drawRoundRect(pr, rr, rr, p);
            p.setStyle(Paint.Style.FILL);
            int vi = Nv147PtPure.vinylIdx(kind);
            boolean effLock = Nv157Mode.efisien();
            for (int i = 0; i < n; i++) {
                float sx = r.left + pad + segW * (i + 0.5f);
                boolean on = i == sel;
                boolean segOff = (effLock && i != 2)
                        || (i == 0 && Nv174Ui.fx3dMode() == 2)
                        || (i == 1 && Nv174Ui.fxVinylMode() == 2);
                int col = on ? 0xFFFFFFFF : segOff ? 0x4DFFFFFF : 0xB3FFFFFF;
                float ts = dp(13f);
                String s = fit(lab[i], ts, segW - dp(i == vi ? 23 : 10), on);
                if (i == vi) {
                    tp.setTextSize(ts);
                    float tw = tp.measureText(s), iw = dp(12), gap = dp(4);
                    float x0 = sx - (tw + iw + gap) / 2f;
                    icon(c, "vinyl", x0 + iw / 2f, cy, iw, col);
                    text(c, s, x0 + iw + gap, cy + ts * 0.35f, ts, col, on, Paint.Align.LEFT);
                } else text(c, s, sx, cy + ts * 0.35f, ts, col, on, Paint.Align.CENTER);
                hitRect(i < PT_IDS.length ? PT_IDS[i] : "pt147_" + i,
                        r.left + pad + segW * i, r.top - dp(6), r.left + pad + segW * (i + 1), r.bottom + dp(6));
            }
            if (Math.abs(puck - sel) > 0.001f) postInvalidateOnAnimation();
        }


        void drawChordLogo(Canvas c, float cx, float cy) {
            try {
                p.setShader(null);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x2E3DF5C4);
                c.drawCircle(cx, cy, dp(Nv161ChordPure.LOGO_R), p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(1));
                p.setColor(0x553DF5C4);
                c.drawCircle(cx, cy, dp(Nv161ChordPure.LOGO_R), p);
                p.setStyle(Paint.Style.FILL);
                long nowMs = SystemClock.uptimeMillis();
                if (logoCache == null || nowMs - logoAt > 500) { logoAt = nowMs; logoCache = Nv160Chord.logoText(); }
                text(c, logoCache, cx, cy + dp(7), dp(19), 0xFFFFFFFF, false, Paint.Align.CENTER);
                hit("chord161", cx, cy, dp(Nv161ChordPure.LOGO_HIT));
            } catch (Throwable ignored) {}
        }

        void glassCircle(Canvas c, float x, float y, float r) {


            int amt = Nv174Ui.glassAmtMode();
            p.setShader(null);
            if (amt == 2) {
                p.setColor(0xE61A1C22);
                c.drawCircle(x, y, r, p);
                return;
            }
            p.setColor(amt == 0 ? 0x1F000000 : 0x33000000);
            c.drawCircle(x, y, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(amt == 0 ? 1.8f : 1));
            p.setColor(amt == 0 ? 0x66FFFFFF : 0x26FFFFFF);
            c.drawCircle(x, y, r, p);
            if (amt == 0) {
                p.setStrokeWidth(dp(2.2f)); p.setColor(0x59FFFFFF);
                tmpR.set(x - r * 0.72f, y - r * 0.72f, x + r * 0.72f, y + r * 0.72f);
                c.drawArc(tmpR, 200f, 90f, false, p);
            }
            p.setStyle(Paint.Style.FILL);
        }

        void drawArc(Canvas c, float f) {
            RectF oval = tmpR; oval.set(arc[0] - arc[2], arc[1] - arc[2], arc[0] + arc[2], arc[1] + arc[2]);
            float a0 = arc[3], a1 = arc[4];
            float af = Nv145PlPure.angleOf(arc, f);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(dp(2.2f));
            p.setColor(0x47FFFFFF);
            c.drawArc(oval, af, a1 - af, false, p);
            p.setStrokeWidth(dp(3.2f));
            p.setColor(0xF2FFFFFF);
            c.drawArc(oval, a0, af - a0, false, p);
            try { Nv149Ab.drawArcRegion(c, oval, arc, now.id, now.dur, p, getResources().getDisplayMetrics().density); } catch (Throwable ignored) {}
            p.setStrokeCap(Paint.Cap.BUTT);
            p.setStyle(Paint.Style.FILL);
            Nv145PlPure.pointInto(ptA, arc, f);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(ptA[0], ptA[1], tmode == T_SEEK ? dp(10) : dp(7.5f), p);
            Nv145PlPure.pointInto(ptB, arc, 0f);
            Nv145PlPure.pointInto(ptC, arc, 1f);
            long dur = now.dur, cur = (long) (f * dur);
            if (cur / 1000 != timeSec) { timeSec = cur / 1000; timeStr = Nv145PlPure.time(cur); }
            if (dur / 1000 != durSec) { durSec = dur / 1000; durStr = Nv145PlPure.time(dur); }
            text(c, timeStr, Math.max(dp(12), ptB[0] - dp(4)), ptB[1] + dp(20), dp(11), 0xB3FFFFFF, false, Paint.Align.LEFT);
            text(c, durStr, Math.min(getWidth() - dp(12), ptC[0] + dp(4)), ptC[1] - dp(12), dp(11), 0xB3FFFFFF, false, Paint.Align.RIGHT);
        }

        void drawVolume(Canvas c, RectF tr, boolean labels) {
            float f = volFrac();
            p.setShader(null);
            p.setColor(0x40FFFFFF);
            c.drawRoundRect(tr, tr.width() / 2f, tr.width() / 2f, p);
            float y = tr.bottom - (tr.bottom - tr.top) * f;
            p.setColor(0xF2FFFFFF);
            tmpR2.set(tr.left, y, tr.right, tr.bottom);
            c.drawRoundRect(tmpR2, tr.width() / 2f, tr.width() / 2f, p);
            if (labels) {
                icon(c, "plus", tr.centerX(), tr.top - dp(14), dp(13), 0xCCFFFFFF);
                icon(c, "minus", tr.centerX(), tr.bottom + dp(14), dp(13), 0xCCFFFFFF);
            }
        }


        void drawLyrics(Canvas c, RectF r, float size, long dt) { drawLyrics(c, r, size, dt, false); }


        void drawLyrics(Canvas c, RectF r, float size, long dt, boolean wide) {
            float padX = wide ? dp(22) : dp(18);
            float width = r.width() - 2 * padX;
            if (!lyr.loaded || lyr.text.isEmpty()) {
                wideManualOn = false; wideSyncTarget = 0f;
                text(c, lyr.loaded ? t("pl145_no_lyrics") : "…", r.centerX(), r.centerY(), dp(15), 0x99FFFFFF, false, Paint.Align.CENTER);
                return;
            }
            lyr.layouts(width, size, lp, wide);
            int n = lyr.lay.length;
            float gap = wide ? dp(18) : dp(14);
            if (lyrYs == null || lyrYs.length != n) lyrYs = new float[n];
            float[] ys = lyrYs;
            float acc = 0;
            for (int i = 0; i < n; i++) { ys[i] = acc; acc += lyr.lay[i].getHeight() + gap; }
            float total = Math.max(0f, acc - gap);
            long pp = lyrPos();
            int cur = lyr.synced ? Nv145PlPure.lineAt(lyr.times, pp) : -1;
            float anchor = wide
                    ? (lyr.synced ? r.top + r.height() * 0.38f : r.top + dp(16))
                    : Math.max(r.top + r.height() * 0.36f, lyrAnchorMinY);
            float syncTarget = cur >= 0 ? ys[cur] + lyr.lay[cur].getHeight() / 2f : 0f;
            if (!lyr.synced) syncTarget = 0f;
            wideSyncTarget = syncTarget;


            boolean manualOn = manualAt != 0
                    && SystemClock.uptimeMillis() - manualAt < (wide ? 6000 : 3500);
            if (!lyr.synced) manualOn = true;
            wideManualOn = wide && manualOn && lyr.synced;
            float lo = lyr.synced ? -dp(30) : 0f;
            float hi = Math.max(lo, total - dp(30));
            manual = Math.max(lo, Math.min(hi, manual));
            float target = manualOn ? manual : syncTarget;
            if (!manualOn) manual = lyrScroll;
            int mot = 0;
            try { mot = Nv174Ui.motionMode(); } catch (Throwable ignored) {}
            boolean still = efisien || Nv157Mode.efisien() || mot == 2;
            if (wide && wideSnap) { lyrScroll = target; wideSnap = false; }
            else if (wide && still) lyrScroll = target;
            else {
                double tau = wide && mot == 1 ? 280.0 : 160.0;
                float k = (float) (1 - Math.exp(-Math.max(1, dt) / tau));
                lyrScroll += (target - lyrScroll) * k;
                if (Math.abs(target - lyrScroll) < 0.5f) lyrScroll = target;
            }
            c.save();
            c.clipRect(r.left, r.top + dp(6), r.right, r.bottom - dp(6));
            for (int i = 0; i < n; i++) {
                float y = anchor - lyrScroll + ys[i];
                float hh = lyr.lay[i].getHeight();
                if (y + hh < r.top || y > r.bottom) continue;
                int a = lyr.synced ? Nv145PlPure.lineAlpha(i - cur) : 200;
                if (wide && lyr.synced && i != cur) a = Math.min(a, 110);

                float edge = Math.min(y + hh - r.top, r.bottom - y);
                float fz = dp(36);
                if (edge < fz) a = (int) (a * Math.max(0f, edge / fz));


                if (wide && i == cur && drawWideActive(c, r.left + padX, y, width, hh, i, a)) continue;
                lp.setColor(Color.argb(a, 255, 255, 255));
                c.save();
                c.translate(r.left + padX, y);
                lyr.lay[i].draw(c);
                c.restore();
            }
            c.restore();


            try {
                int ls = fx.loadState();
                if (ls != Nv160LyrPure.HIDE) {
                    String lab = Nv160Lyr.appString(getContext(), ls == Nv160LyrPure.FAILED);
                    float maxW = r.width() - dp(120);
                    if (maxW >= dp(150))
                        Nv160Lyr.drawPill(c, r.centerX() + Nv160Lyr.pillWidth(maxW, d, ls, lab) / 2f, r.top + dp(24), maxW, d,
                                ls, lab, SystemClock.uptimeMillis(), Nv157Mode.efisien());
                    else if (ls == Nv160LyrPure.LOADING)
                        Nv160Lyr.drawDots(c, r.centerX(), r.top + dp(24), d, Nv160Lyr.MINT,
                                SystemClock.uptimeMillis(), Nv157Mode.efisien());
                }
            } catch (Throwable ignored) {}
            lyrYs = ys; lyrAnchor = anchor;
        }


        Nv151LyR quickWide;
        StaticLayout wideSubLayout; String wideSubText; int wideSubWidth = -1;
        float wideSubDp = -1f, quickWideDp = -1f;
        final TextPaint wideSubPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        boolean drawWideActive(Canvas c, float x, float y, float width, float hh, int idx, int alpha) {
            try {
                Nv121Lrc.Lyrics L = lyrL;
                if (L == null || L.empty() || !L.synced || L.estimated) return false;
                String sub = idx < lyr.subs.size() ? lyr.subs.get(idx) : null;
                if (sub != null && sub.trim().isEmpty()) sub = null;
                float subH = 0f;
                StaticLayout sl = null;
                if (sub != null) {
                    int sw = Math.max(10, Math.round(width));
                    if (wideSubLayout == null || !sub.equals(wideSubText) || wideSubWidth != sw
                            || wideSubDp != wideFontDp) {
                        wideSubText = sub; wideSubWidth = sw; wideSubDp = wideFontDp;
                        wideSubPaint.setTypeface(Typeface.DEFAULT);
                        wideSubPaint.setTextSize(dp(wideFontDp * 0.60f));
                        wideSubPaint.setShadowLayer(dp(2.5f), 0, dp(0.5f), 0x99000000);
                        wideSubLayout = new StaticLayout(sub.trim(), wideSubPaint, sw,
                                Layout.Alignment.ALIGN_NORMAL, 1.05f, 0f, false);
                    }
                    sl = wideSubLayout;
                    subH = sl.getHeight();
                }
                if (quickWide == null || Math.abs(quickWideDp - wideFontDp) > 0.5f) {


                    quickWideDp = wideFontDp;
                    android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
                    quickWide = new Nv151LyR(dm.density, dm.scaledDensity,
                            Layout.Alignment.ALIGN_NORMAL, 4, wideFontDp,
                            wideFontDp * 0.80f, false);
                    quickWide.face = BOLD;
                }
                quickWide.anim = Nv151Ly.quickAnim();
                quickWide.motion = quickMotion();
                quickWide.color = Color.argb(Math.max(0, Math.min(255, alpha)), 255, 255, 255);
                boolean drawn = quickWide.draw(c, x, y, x + width, y + Math.max(dp(20), hh - subH), L, lyrPos(), null);
                if (!drawn) return false;
                if (sl != null) {
                    wideSubPaint.setColor(Color.argb(Math.min(alpha, 210), 255, 255, 255));
                    c.save();
                    c.translate(x, y + hh - subH);
                    sl.draw(c);
                    c.restore();
                }
                return true;
            } catch (Throwable t) { return false; }
        }


        boolean transOnCache; long transOnAt; String transOnId;
        boolean transOn() {
            long t = SystemClock.uptimeMillis();
            if (t - transOnAt < 500 && now.id != null && now.id.equals(transOnId))
                return transOnCache;
            transOnAt = t; transOnId = now.id;
            try {
                if (Nv159Pl.clearedFor(now.id)) { transOnCache = false; return false; }
                transOnCache = Nv159Pl.latchedFor(now.id) || transLine() != null
                        || fx.loadState() == Nv160LyrPure.LOADING;
                return transOnCache;
            } catch (Throwable x) { transOnCache = false; return false; }
        }

        float[] lyrYs;
        float lyrAnchor;


        boolean quickOn;
        float badgeBot = -1f;
        Nv151LyR quick;


        boolean drawQuick(Canvas c, float w, float bottom) {
            Nv121Lrc.Lyrics L = lyrL;
            if (L == null || L.empty() || !L.synced || L.estimated || arc == null) return false;
            if (quick == null) {
                android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
                quick = new Nv151LyR(dm.density, dm.scaledDensity, Layout.Alignment.ALIGN_OPPOSITE, 3, 17f, 11f, true);
                quick.face = Typeface.create("sans-serif", Typeface.BOLD);
                quick.color = 0xF2FFFFFF;
            }
            quick.anim = Nv151Ly.quickAnim();
            quick.motion = quickMotion();
            Nv145PlPure.pointInto(ptC, arc, 1f); float[] end = ptC;
            final float right = w - dp(16), bot = bottom;


            float top = badgeBot > 0f ? badgeBot + dp(7) : end[1] + dp(22);

            top = Nv183Pure.quickLyricsTop(top, w * 0.30f, arc[2], dp(12), bot, dp(54));
            if (bot - top < dp(24)) return false;
            final float cx = arc[0], cy = arc[1], ra = arc[2], mg = dp(14), minL = w * 0.30f, minW = dp(90);
            Nv151LyR.Width wf = new Nv151LyR.Width() { public int at(float h) { return Nv151LyPure.areaWidth(cx, cy, ra, bot, right, h, mg, minL, minW); } };

            String sub = quickSub(lyrPos());


            int loadSt = fx.loadState();
            float loadH = loadSt == Nv160LyrPure.HIDE ? 0f : dp(34);
            float subH = (sub == null ? 0f : dp(30)) + loadH;
            boolean drawn = quick.draw(c, right - wf.at(0), top, right, bot - subH, L, lyrPos(), wf);
            if (drawn && loadSt != Nv160LyrPure.HIDE) {
                try {
                    String lab = Nv160Lyr.appString(getContext(), loadSt == Nv160LyrPure.FAILED);
                    float loadCy = bot - (sub == null ? 0f : dp(30)) - loadH / 2f;
                    Nv160Lyr.drawPill(c, right, loadCy, Math.max(dp(120), wf.at(dp(70))), d,
                            loadSt, lab, SystemClock.uptimeMillis(), Nv157Mode.efisien());
                } catch (Throwable ignored) {}
            }
            if (drawn && sub != null) {

                int sw = Math.max(10, wf.at(dp(70)));
                if (subLayout == null || !sub.equals(subText) || subWidth != sw) {
                    subText = sub; subWidth = sw;
                    subPaint.setTypeface(BOLD);
                    subPaint.setTextSize(dp(12.5f));
                    subPaint.setColor(0xD9FFFFFF);
                    subPaint.setShadowLayer(dp(2.5f), 0, dp(0.5f), 0x99000000);
                    subLayout = new StaticLayout(sub, subPaint, sw, Layout.Alignment.ALIGN_OPPOSITE, 1.05f, 0f, false);
                }
                StaticLayout sl = subLayout;
                c.save();
                c.clipRect(right - sw, bot - dp(30), right, bot);
                c.translate(right - sw, bot - Math.min(dp(30), sl.getHeight()));
                sl.draw(c);
                c.restore();
            }
            return drawn;
        }


        String quickSub(long tMs) {
            try {
                java.util.List<Nv151LyFx.Row> rows = fx.rows;
                if (rows == null || rows.isEmpty()) return null;
                Nv151LyFx.Row cur = null;
                for (int i = 0; i < rows.size(); i++) {
                    Nv151LyFx.Row r = rows.get(i);
                    if (r.t <= tMs) cur = r; else break;
                }
                if (cur == null || cur.ind || cur.sub == null || cur.sub.trim().isEmpty()) return null;
                return cur.sub.trim();
            } catch (Throwable ignored) { return null; }
        }


        Nv151LyR quickKartu, quickClasic;

        float quickMotion() {
            try { return Nv151LyPure.motionFactor(Nv174Ui.motionMode(), efisien || Nv157Mode.efisien()); }
            catch (Throwable t) { return 1f; }
        }

        boolean drawQuickLine(Canvas c, float pad, float yLyric, float w, int col, boolean kartu) {
            try {
                Nv121Lrc.Lyrics L = lyrL;
                if (L == null || L.empty() || !L.synced) return false;
                Nv151LyR r = kartu ? quickKartu : quickClasic;
                if (r == null) {
                    android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
                    r = new Nv151LyR(dm.density, dm.scaledDensity, Layout.Alignment.ALIGN_NORMAL, 1,
                            kartu ? 14.5f : 15.5f, 11f, false);
                    if (kartu) quickKartu = r; else quickClasic = r;
                }
                r.anim = Nv151Ly.quickAnim();
                r.motion = quickMotion();
                r.color = col;

                return r.draw(c, pad, yLyric - dp(21), w - pad, yLyric + dp(9), L, lyrPos(), null);
            } catch (Throwable t) { return false; }
        }

        int lyricAt(float y) {
            if (lyrYs == null || lyr.lay == null || lyr.lay.length != lyrYs.length) return -1;
            for (int i = 0; i < lyrYs.length; i++) {
                float top = lyrAnchor - lyrScroll + lyrYs[i];
                if (y >= top - dp(6) && y <= top + lyr.lay[i].getHeight() + dp(6)) return i;
            }
            return -1;
        }


        void drawGambar(Canvas c, long dt) {
            float w = getWidth(), h = getHeight();


            float cf293 = clasicF(SystemClock.uptimeMillis());
            boolean hold293 = cf293 >= 0f && Nv293ClasicPure.holdOld(cf293);
            float titleF293 = cf293 >= 0f ? Nv293ClasicPure.titleFrac(cf293) : 1f;
            placeVideo(0, 0, 0, false);
            float pad = dp(26);


            float top = insetT + dp(10);
            p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(0x99FFFFFF);
            tmpR.set(w / 2f - dp(20), top, w / 2f + dp(20), top + dp(4.5f));
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            hitRect("collapse", w / 2f - dp(60), top - dp(10), w / 2f + dp(60), top + dp(30));
            String from = null;
            try { if (now.md != null && now.md.album != null && now.md.album.title != null
                    && now.md.album.title.length() > 0) from = now.md.album.title; } catch (Throwable ignored) {}
            if (hold293) from = mixOldAlbum;
            if (from != null)
                text(c, fit(String.format(Nv147Pt.t("pt147_from"), from), dp(13), w - dp(80), false),
                        w / 2f, top + dp(30), dp(13), 0xE6FFFFFF, false, Paint.Align.CENTER);
            int pk = Nv147Pt.nativeKind();
            if (pk >= 0) drawModePill(c, pk, w / 2f, top + dp(60), w - dp(120), dt);
            drawTopPart(c, w - dp(16), top + dp(104));


            float B = h - insetB;
            float labelY = B - dp(40);
            float iconCy = B - dp(82);
            float volY = B - dp(120);
            float yTransport = B - dp(194);
            float yTimes = B - dp(252);
            float yProg = B - dp(268);
            float yLyric = B - dp(292);
            float yArtist = B - dp(340);
            float yTitle = B - dp(366);


            float tw = w - pad - dp(150);
            if (cf293 >= 0f && mixOldTitle != null && (!mixOldTitle.equals(now.title)
                    || (mixOldArtist != null && !mixOldArtist.equals(now.artist)))) {


                if (titleF293 < 1f) {
                    textA(c, fit(mixOldTitle, dp(22), tw, true), pad, yTitle, dp(22),
                            0xFFFFFFFF, true, Paint.Align.LEFT, 1f - titleF293);
                    if (mixOldArtist != null)
                        textA(c, fit(mixOldArtist, dp(17), tw, false), pad, yArtist, dp(17),
                                (gamTint & 0x00FFFFFF) | 0xE6000000, false, Paint.Align.LEFT, 1f - titleF293);
                }
                if (titleF293 > 0f) {
                    textA(c, fit(now.title, dp(22), tw, true), pad, yTitle, dp(22),
                            0xFFFFFFFF, true, Paint.Align.LEFT, titleF293);
                    textA(c, fit(now.artist, dp(17), tw, false), pad, yArtist, dp(17),
                            (gamTint & 0x00FFFFFF) | 0xE6000000, false, Paint.Align.LEFT, titleF293);
                }
            } else {
                text(c, fit(now.title, dp(22), tw, true), pad, yTitle, dp(22), 0xFFFFFFFF, true, Paint.Align.LEFT);
                text(c, fit(now.artist, dp(17), tw, false), pad, yArtist, dp(17),
                        (gamTint & 0x00FFFFFF) | 0xE6000000, false, Paint.Align.LEFT);
            }
            float mx = w - dp(43), my = yTitle - dp(7);
            glassCircle(c, mx, my, dp(17));
            icon(c, "moreh", mx, my, dp(18), 0xF2FFFFFF);
            hit("more", mx, my, dp(24));
            heartIcon(c, mx - dp(44), my, dp(20),
                    now.liked ? 0xFFFF4D6D : 0xE6FFFFFF);
            hit("heart", mx - dp(44), my, dp(22));
            icon(c, "moon", mx - dp(78), my, dp(19), 0xFFC4B5FD);
            hit("ambient", mx - dp(78), my, dp(22));
            drawChordLogo(c, mx, my + dp(44));

            String line = null;
            try {
                Nv121Lrc.Lyrics L = lyrL;
                if (L != null && L.synced && !L.empty()) {
                    int cur = L.at(lyrPos());
                    if (cur >= 0 && L.lines.get(cur).text != null && L.lines.get(cur).text.trim().length() > 0)
                        line = Nv250Rom.maybe(L.lines.get(cur).text.trim());
                }
            } catch (Throwable ignored) {}
            if (line == null) line = Nv147Pt.t("pt147_lyrload");
            if (cf293 >= 0f && mixOldLyric != null && !mixOldLyric.equals(line)) {


                if (titleF293 < 1f)
                    textA(c, fit(mixOldLyric, dp(15.5f), w - pad * 2, false), pad, yLyric,
                            dp(15.5f), 0xCCFFFFFF, false, Paint.Align.LEFT, 1f - titleF293);
                if (titleF293 > 0f)
                    textA(c, fit(line, dp(15.5f), w - pad * 2, false), pad, yLyric,
                            dp(15.5f), 0xCCFFFFFF, false, Paint.Align.LEFT, titleF293);
            } else if (cf293 >= 0f) {
                text(c, fit(line, dp(15.5f), w - pad * 2, false), pad, yLyric, dp(15.5f), 0xCCFFFFFF, false, Paint.Align.LEFT);
            } else if (!drawQuickLine(c, pad, yLyric, w, 0xCCFFFFFF, false))

                text(c, fit(line, dp(15.5f), w - pad * 2, false), pad, yLyric, dp(15.5f), 0xCCFFFFFF, false, Paint.Align.LEFT);
            hitRect("lyrics", pad - dp(8), yLyric - dp(26), w - pad, yLyric + dp(10));
            if (cf293 < 0f) drawTransState(c, w, pad, yLyric);

            if (barGrad == null || barGradAccent != (gamA ^ gamB ^ gamC) || barGradW != w) {
                barGradAccent = gamA ^ gamB ^ gamC; barGradW = w;

                barGrad = new LinearGradient(pad, 0, w - pad, 0,
                        new int[]{gamA, gamB, gamC},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            }

            float f = seekF >= 0 ? seekF : (now.dur > 0 ? pos() / (float) now.dur : 0f);
            long dur293 = now.dur;
            if (hold293 && seekF < 0 && mixOldDur > 0) {


                long oldPos = mixOldPos + (now.playing
                        ? SystemClock.uptimeMillis() - mixOldPosAt : 0L);
                if (oldPos > mixOldDur) oldPos = mixOldDur;
                f = oldPos / (float) mixOldDur;
                dur293 = mixOldDur;
            }
            f = Nv145PlPure.clamp01(f);
            barRect.set(pad, yProg - dp(3f), w - pad, yProg + dp(3f));
            glowBar(c, barRect, f, yProg);
            drawTopMark(c, barRect);
            try { Nv149Ab.drawBarRegion(c, barRect, now.id, now.dur, p, d); } catch (Throwable ignored) {}
            long curMs = (long) (f * dur293);
            text(c, Nv145PlPure.time(curMs), pad, yTimes, dp(12.5f), gamTint, false, Paint.Align.LEFT);
            text(c, "-" + Nv145PlPure.time(Math.max(0, dur293 - curMs)), w - pad, yTimes, dp(12.5f),
                    gamTint, false, Paint.Align.RIGHT);

            glow(c, w * 0.21f, yTransport, dp(46), gamB, ga(110));
            glow(c, w / 2f, yTransport, dp(58), gamB, ga(160));
            glow(c, w * 0.79f, yTransport, dp(46), gamB, ga(110));
            icon(c, "prev", w * 0.21f, yTransport, dp(48), 0xFFFFFFFF);
            hit("prev", w * 0.21f, yTransport, dp(36));
            icon(c, now.playing ? "pause" : "play", w / 2f, yTransport, dp(56), 0xFFFFFFFF);
            hit("play", w / 2f, yTransport, dp(40));
            icon(c, "next", w * 0.79f, yTransport, dp(48), 0xFFFFFFFF);
            hit("next", w * 0.79f, yTransport, dp(36));


            icon(c, "shuffle", pad + dp(2), volY, dp(21), now.shuffle ? gamB : gamTint);
            hit("shuffle", pad + dp(2), volY, dp(23));
            if (now.shuffle) { p.setColor(gamB); c.drawCircle(pad + dp(2), volY + dp(16), dp(2), p); }
            icon(c, now.repeat == 1 ? "repeat1" : "repeat", w - pad - dp(2), volY, dp(21),
                    now.repeat != 0 ? gamB : gamTint);
            hit("repeat", w - pad - dp(2), volY, dp(23));
            if (now.repeat != 0) { p.setColor(gamB); c.drawCircle(w - pad - dp(2), volY + dp(16), dp(2), p); }

            icon(c, "spk_lo", pad + dp(34), volY, dp(17), (gamTint & 0x00FFFFFF) | 0xB3000000);
            icon(c, "spk_hi", w - pad - dp(34), volY, dp(19), gamB);
            volTrack.set(pad + dp(58), volY - dp(3f), w - pad - dp(58), volY + dp(3f));
            glowBar(c, volTrack, volFrac(), volY);


            try {
                float bw229 = Nv158Pl.badgeW(d, false);
                if (bw229 > 0f) Nv158Pl.drawBadge(c, w / 2f + bw229 / 2f, volY - dp(24), d, false);
            } catch (Throwable ignored) {}


            glow(c, w * 0.20f, iconCy, dp(30), gamB, ga(80));
            glow(c, w * 0.80f, iconCy, dp(30), gamB, ga(80));
            glow(c, w / 2f, iconCy, dp(30), gamB, ga(80));
            icon(c, "lyricq", w * 0.20f, iconCy, dp(27), lyricsOpen ? 0xFFFFFFFF : gamTint);
            hit("lyrics", w * 0.20f, iconCy, dp(28));
            icon(c, "list", w * 0.80f, iconCy, dp(27), gamTint);
            hit("queue", w * 0.80f, iconCy, dp(28));
            String dev = Nv149Cast.ready() && Nv149Cast.devName().length() > 0
                    ? Nv149Cast.devName() : Nv147Pt.t("pt147_phone");
            text(c, fit(dev, dp(13), w - dp(80), false), w / 2f, labelY, dp(13),
                    (gamTint & 0x00FFFFFF) | 0xCC000000, false, Paint.Align.CENTER);


        }


        RadialGradient glowGrad; int glowCol;
        final Matrix glowM = new Matrix();
        void glow(Canvas c, float cx, float cy, float r, int col, int alpha) {
            if (glowGrad == null || glowCol != col) {
                glowCol = col;
                glowGrad = new RadialGradient(0, 0, 1f,
                        new int[]{(col & 0x00FFFFFF) | 0xFF000000,
                                (col & 0x00FFFFFF) | 0x00000000},
                        new float[]{0f, 1f}, Shader.TileMode.CLAMP);
            }
            glowM.reset();
            glowM.setScale(r, r);
            glowM.postTranslate(cx, cy);
            glowGrad.setLocalMatrix(glowM);
            p.setShader(glowGrad);
            p.setAlpha(alpha);
            c.drawCircle(cx, cy, r, p);
            p.setAlpha(255);
            p.setShader(null);
        }

        float glowScale() { if (Nv174Ui.glassAmtMode() == 2) return 0f;
            int g = Nv174Ui.glowMode(); return g == 2 ? 0f : g == 1 ? 0.42f : 1f; }
        int ga(int a) { return (int) (a * glowScale()); }


        void glowBar(Canvas c, RectF track, float frac, float cy) {
            float fx = track.left + track.width() * Nv145PlPure.clamp01(frac);
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            p.setColor((gamTint & 0x00FFFFFF) | 0x38000000);
            c.drawRoundRect(track, dp(3), dp(3), p);
            if (fx > track.left + dp(2)) {
                tmpR.set(track.left, cy - dp(7), fx, cy + dp(7));
                p.setShader(barGrad); p.setAlpha(ga(90));
                c.drawRoundRect(tmpR, dp(7), dp(7), p);
                tmpR.set(track.left, cy - dp(4.5f), fx, cy + dp(4.5f));
                p.setAlpha(ga(150));
                c.drawRoundRect(tmpR, dp(5), dp(5), p);
                tmpR.set(track.left, track.top, fx, track.bottom);
                p.setAlpha(255);
                c.drawRoundRect(tmpR, dp(3), dp(3), p);
                p.setShader(null);
            }
            glow(c, fx, cy, dp(17), gamB, ga(170));
            p.setColor(0xFFFFFFFF);
            c.drawCircle(fx, cy, dp(4.2f), p);
            p.setColor(gamB);
            c.drawCircle(fx, cy, dp(2.6f), p);
        }


        String transLine() {
            try {
                if (fx.rows == null) return null;
                long pos = lyrPos();
                String tr = null;
                for (Nv151LyFx.Row r : fx.rows) {
                    if (r.t > pos) break;
                    if (r.tr != null && r.tr.trim().length() > 0) tr = r.tr;
                }
                return tr;
            } catch (Throwable t) { return null; }
        }


        void drawTransState(Canvas c, float w, float pad, float yLyric) {
            int ls = fx.loadState();
            if (ls != Nv160LyrPure.HIDE) {
                String lab = Nv160Lyr.appString(getContext(), ls == Nv160LyrPure.FAILED);
                Nv160Lyr.drawPill(c, w - pad, yLyric - dp(4), w * 0.72f, d, ls, lab,
                        SystemClock.uptimeMillis(), Nv157Mode.efisien());
                return;
            }
            String tr = transLine();
            if (tr != null)
                text(c, fit(tr, dp(13), w - pad * 2, false), pad, yLyric + dp(19),
                        dp(13), (gamTint & 0x00FFFFFF) | 0xE6000000, false, Paint.Align.LEFT);
        }


        float kartuPhase;

        final RectF kartuRect = new RectF();
        float kartuRotX, kartuRotY, kartuTgtX, kartuTgtY;
        boolean kartuTouch;
        final Path kartuQuad = new Path(), kartuRipple = new Path();
        final Matrix kartuM = new Matrix(), kartuMistM = new Matrix();
        RadialGradient kartuMist; int kartuMistTint;
        LinearGradient kartuRefl; float kartuReflY = -1f, kartuReflH = -1f; int kartuReflA;
        final Nv122Water kartuWater = new Nv122Water();
        float kartuBass;
        float kartuWaterT;
        Bitmap kartuScene;
        final Rect kartuSrc = new Rect(); final RectF kartuDst = new RectF();
        Bitmap kartuLogo; boolean kartuLogoTried;
        LinearGradient kartuBackGrad; int kartuBackKey;
        Bitmap kartuLogoBmp() {
            if (!kartuLogoTried) {
                kartuLogoTried = true;
                try {
                    java.io.InputStream in = Nv145PlView.class.getClassLoader()
                            .getResourceAsStream("novarion_logo.png");
                    if (in != null) { kartuLogo = BitmapFactory.decodeStream(in); in.close(); }
                } catch (Throwable ignored) {}
            }
            return kartuLogo;
        }

        void drawKartuBack(Canvas c, float[] quad, float cardW) {
            float bcx = (quad[0] + quad[2] + quad[4] + quad[6]) / 4f;
            float bcy = (quad[1] + quad[3] + quad[5] + quad[7]) / 4f;
            float bw = Math.abs(quad[2] - quad[0]);
            float bh = Math.abs(quad[7] - quad[1]);
            int key = gamA ^ gamB ^ gamC ^ (int) bh;
            if (kartuBackGrad == null || kartuBackKey != key) {
                kartuBackKey = key;
                int dk = Color.rgb(Color.red(gamA) / 4, Color.green(gamA) / 4,
                        Color.blue(gamA) / 4);
                kartuBackGrad = new LinearGradient(0, bcy - bh / 2f, 0, bcy + bh / 2f,
                        new int[]{(gamB & 0x00FFFFFF) | 0xFF000000,
                                (gamA & 0x00FFFFFF) | 0xFF000000,
                                (dk & 0x00FFFFFF) | 0xFF000000},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            }
            int scb = c.save(); c.clipPath(kartuQuad);
            p.setShader(kartuBackGrad); p.setStyle(Paint.Style.FILL);
            c.drawRect(bcx - cardW, bcy - bh, bcx + cardW, bcy + bh, p);
            p.setShader(null);

            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.1f));
            for (int i = 0; i < 7; i++) {
                float wy = bcy + bh * (0.08f + i * 0.055f);
                p.setColor((gamC & 0x00FFFFFF) | ((70 - i * 8) << 24));
                kartuRipple.rewind();
                for (float x = bcx - cardW / 2f; x <= bcx + cardW / 2f; x += dp(14)) {
                    float yy = wy + (float) Math.sin(x / dp(38) + i * 0.9f) * dp(5);
                    if (x == bcx - cardW / 2f) kartuRipple.moveTo(x, yy);
                    else kartuRipple.lineTo(x, yy);
                }
                c.drawPath(kartuRipple, p);
            }
            p.setStyle(Paint.Style.FILL);
            c.restoreToCount(scb);
            if (bw > dp(40)) {
                float la = Math.min(1f, bw / (cardW * 0.55f));
                glow(c, bcx, bcy - dp(28), bw * 0.36f, gamB, (int) (140 * la));
                Bitmap lg = kartuLogoBmp();
                if (lg != null) {
                    float ls = bw * 0.48f;
                    kartuDst.set(bcx - ls / 2f, bcy - dp(30) - ls / 2f,
                            bcx + ls / 2f, bcy - dp(30) + ls / 2f);
                    bgP.setShader(null); bgP.setAlpha((int) (255 * la));
                    bgP.setColorFilter(new PorterDuffColorFilter(
                            (gamB & 0x00FFFFFF) | 0x59000000, PorterDuff.Mode.SRC_ATOP));
                    c.drawBitmap(lg, null, kartuDst, bgP);
                    bgP.setColorFilter(null); bgP.setAlpha(255);
                } else {
                    text(c, "\u25C9", bcx, bcy - dp(34), dp(30),
                            ((int) (255 * la) << 24) | (gamB & 0x00FFFFFF),
                            true, Paint.Align.CENTER);
                }
                float txtY244 = bcy + Math.min(bw * 0.24f, bh * 0.20f);
                text(c, "NovarioN", bcx, txtY244, dp(24),
                        ((int) (255 * la) << 24) | 0x00FFFFFF, true, Paint.Align.CENTER);


                try {
                    float bd244 = d * 1.25f;
                    float bw244 = Nv158Pl.badgeW(bd244, true);
                    if (bw244 > 0f) {
                        float badgeCy244 = Math.min(txtY244 + dp(30),
                                bcy + bh / 2f - dp(20));
                        double ang244 = Math.toDegrees(Math.atan2(
                                quad[3] - quad[1], quad[2] - quad[0]));
                        while (ang244 > 90) ang244 -= 180;
                        while (ang244 < -90) ang244 += 180;
                        float sq244 = Math.max(0.15f, Math.min(1f, bw / cardW));
                        int sc244 = c.save();
                        c.clipPath(kartuQuad);
                        c.translate(bcx, badgeCy244);
                        c.rotate((float) ang244);
                        c.scale(sq244, 1f);
                        Nv158Pl.drawBadge(c, bw244 / 2f, 0f, bd244, true);
                        c.restoreToCount(sc244);
                    }
                } catch (Throwable ignored) {}
            }
        }


        float[] kartuQuadPts(float cardX, float cy0, float cardW, float cardH) {
            return kartuQuadPtsZ(cardX, cy0, cardW, cardH, 0f);
        }


        float[] kartuQuadPtsZ(float cardX, float cy0, float cardW, float cardH, float z0) {
            float cx = cardX + cardW / 2f, cy = cy0 + cardH / 2f;
            float[][] base = {{-cardW / 2f + dp(20), -cardH / 2f + dp(16)},
                    {cardW / 2f - dp(4), -cardH / 2f},
                    {cardW / 2f - dp(22), cardH / 2f},
                    {-cardW / 2f, cardH / 2f - dp(12)}};
            double ax = Math.toRadians(kartuRotX), ay = Math.toRadians(kartuRotY);
            double sx = Math.sin(ax), cxr = Math.cos(ax), sy = Math.sin(ay), cyr = Math.cos(ay);
            float focal = dp(900);
            float[] q = new float[8];
            for (int i = 0; i < 4; i++) {
                double x = base[i][0], y = base[i][1];
                double z = -x * sy + z0 * cyr;
                double x2 = x * cyr + z0 * sy;
                double y2 = y * cxr - z * sx;
                double z2 = y * sx + z * cxr;
                double s = focal / (focal + z2);
                q[i * 2] = cx + (float) (x2 * s);
                q[i * 2 + 1] = cy + (float) (y2 * s);
            }
            return q;
        }


        float[] kartuSrc305(Bitmap b, boolean custom, float cardW, float cardH) {
            if (!custom) return new float[]{0, 0, b.getWidth(), 0,
                    b.getWidth(), b.getHeight() * 0.88f, 0, b.getHeight() * 0.88f};
            float[] r = Nv305KartuPure.srcRect(b.getWidth(), b.getHeight(),
                    cardH > 0f ? cardW / cardH : 1.15f,
                    kartuZoom, kartuCx, kartuCy);
            return new float[]{r[0], r[1], r[2], r[1], r[2], r[3], r[0], r[3]};
        }


        void drawKartu(Canvas c, long dt) {
            long t292 = SystemClock.uptimeMillis();
            float f292 = mixFrac(t292);
            boolean rot292 = kartuTransRot(t292);
            boolean old292 = rot292 && !Nv292KartuPure.showNew(f292);
            Bitmap keepCover292 = cover;
            int keepA292 = gamA, keepB292 = gamB, keepC292 = gamC,
                    keepTint292 = gamTint, keepAccent292 = accent;
            if (old292) {
                cover = mixOldCover;
                gamA = mixOldGamA; gamB = mixOldGamB; gamC = mixOldGamC;
                gamTint = mixOldGamTint; accent = mixOldAccent;
            }
            try {
                drawKartuBody(c, dt, rot292, f292);
            } finally {
                if (old292) {
                    cover = keepCover292;
                    gamA = keepA292; gamB = keepB292; gamC = keepC292;
                    gamTint = keepTint292; accent = keepAccent292;
                }
            }
        }

        void drawKartuBody(Canvas c, long dt, boolean rot292, float f292) {
            float w = getWidth(), h = getHeight();
            placeVideo(0, 0, 0, false);
            float pad = dp(24);
            int mot244 = 0;
            try { mot244 = Nv174Ui.motionMode(); } catch (Throwable ignored) {}
            boolean animate = now.playing && !Nv157Mode.efisien() && mot244 != 2;
            if (animate) kartuPhase += Math.min(dt, 50) * 0.0016f
                    * (mot244 == 1 ? 0.4f : 1f);


            float bassAmp281 = 0f, kick281 = 0f;
            if (animate) {
                try {
                    bassAmp281 = NvVis.Engine.bassAmp;
                    kick281 = NvVis.Engine.kickV;
                } catch (Throwable ignored) {}
            }
            kartuBass = Nv281KartuPure.smooth(kartuBass,
                    Nv281KartuPure.target(bassAmp281, kick281, mot244, animate), dt);
            if (animate) kartuWaterT += Math.min(dt, 50)
                    * Nv281KartuPure.speed(kartuBass, mot244, animate);
            float ph = kartuPhase;

            float top = insetT + dp(10);
            p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(0x99FFFFFF);
            tmpR.set(w / 2f - dp(20), top, w / 2f + dp(20), top + dp(4.5f));
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            hitRect("collapse", w / 2f - dp(60), top - dp(10), w / 2f + dp(60), top + dp(30));
            String from = null;
            try { if (now.md != null && now.md.album != null && now.md.album.title != null
                    && now.md.album.title.length() > 0) from = now.md.album.title; } catch (Throwable ignored) {}
            if (from != null)
                text(c, fit(String.format(Nv147Pt.t("pt147_from"), from), dp(13), w - dp(80), false),
                        w / 2f, top + dp(30), dp(13), 0xE6FFFFFF, false, Paint.Align.CENTER);
            int pk = Nv147Pt.nativeKind();
            if (pk >= 0) drawModePill(c, pk, w / 2f, top + dp(62), w - dp(48), dt);
            if (!lyricsOpen) drawTopPart(c, w - dp(16), top + dp(108));


            float B = h - insetB;
            float labelY = B - dp(40);
            float iconCy = B - dp(82);
            float volY = B - dp(132);
            float yTransport = B - dp(198);
            float yProg = B - dp(262);
            float yLyric = B - dp(290);
            float yArtist = B - dp(320);
            float yTitle = B - dp(348);

            float cardTop = top + dp(96);
            float cardBot = yTitle - dp(98);
            float cardH = Math.max(dp(120), cardBot - cardTop);
            float cardW = Math.min(w - dp(64), cardH * 1.22f);
            float cardX = (w - cardW) / 2f;

            float bob = (rot292 && mot244 == 1) ? 0f
                    : animate || kartuPhase > 0 ? (float) Math.sin(ph * 0.9f) * dp(3) : 0f;
            float cy0 = cardTop + bob, cy1 = cy0 + cardH;


            if (rot292) zoomTgt307 = 1f;
            zoom307 = Nv307Pure.easeZoom(zoom307, zoomTgt307, dt,
                    mot244 == 0 && !efisien && !Nv157Mode.efisien());
            float zCardW = cardW * zoom307, zCardH = cardH * zoom307;
            float zCardX = w / 2f - zCardW / 2f;
            float zCy0 = (cy0 + cy1) / 2f - zCardH / 2f;
            float zCy1 = zCy0 + zCardH;
            kartuRect.set(zCardX, zCy0, zCardX + zCardW, zCy1);


            if (rot292) {
                kartuTouch = false; kartuTgtX = 0f; kartuTgtY = 0f; kartuRotX = 0f;
                kartuRotY = Nv292KartuPure.rotY(f292, mot244,
                        efisien || Nv157Mode.efisien());
            } else {

                float spring = kartuTouch ? 0.55f : 0.12f;
                kartuRotX += ((kartuTouch ? kartuTgtX : 0f) - kartuRotX) * spring;
                kartuRotY += ((kartuTouch ? kartuTgtY : 0f) - kartuRotY) * spring;
                if (!kartuTouch && Math.abs(kartuRotX) < 0.05f) kartuRotX = 0f;
                if (!kartuTouch && Math.abs(kartuRotY) < 0.05f) kartuRotY = 0f;
            }

            float compRotY292 = (rot292 && mot244 == 1) ? 0f : kartuRotY;
            float compRotX292 = (rot292 && mot244 == 1) ? 0f : kartuRotX;


            float[] q = kartuQuadPts(zCardX, zCy0, zCardW, zCardH);


            final Bitmap eff305 = kartuMode != Nv305KartuPure.MODE_COVER
                    && kartuBmp != null ? kartuBmp : cover;
            final boolean custom305 = eff305 != null && eff305 == kartuBmp
                    && kartuMode != Nv305KartuPure.MODE_COVER;


            float shX = (float) Math.sin(Math.toRadians(compRotY292)) * dp(46)
                    + compRotY292 * dp(0.2f);
            float shY = -(float) Math.sin(Math.toRadians(compRotX292)) * dp(46)
                    - compRotX292 * dp(0.2f);
            glow(c, w / 2f + shX * 0.4f, (cy0 + cy1) / 2f + shY * 0.4f, cardW * 0.95f, gamA, 130);
            glow(c, w / 2f + shX * 0.6f, cy1 + shY * 0.5f, cardW * 0.72f, gamB, 90);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 46; i++) {
                float px = ((i * 137.5f) % 100f) / 100f * w;
                float py = cardTop - dp(30) + ((i * 89.3f) % 100f) / 100f * (cardH + dp(120));
                float tw2 = 0.25f + 0.75f * (0.5f + 0.5f
                        * (float) Math.sin(ph * 1.4f + i * 2.39f));
                p.setColor((gamB & 0x00FFFFFF) | ((int) (tw2 * 150) << 24));
                c.drawCircle(px, py, dp(0.9f + (i % 3) * 0.7f), p);
            }


            float tilt = Math.min(1f, (Math.abs(compRotY292) + Math.abs(compRotX292)) / 70f);
            glow(c, w / 2f + shX, cy1 + dp(10) + shY, cardW * (0.52f + tilt * 0.16f),
                    0xFF000000, 150 + (int) (tilt * 95));


            float reflH = Math.min(dp(98), yTitle - dp(10) - cy1);
            if (reflH > dp(16)) {
                if (kartuRefl == null || kartuReflY != cy1 || kartuReflH != reflH
                        || kartuReflA != gamA) {
                    kartuReflY = cy1; kartuReflH = reflH; kartuReflA = gamA;
                    int dk = Color.rgb(Color.red(gamA) / 3, Color.green(gamA) / 3,
                            Color.blue(gamA) / 3);
                    kartuRefl = new LinearGradient(0, cy1, 0, cy1 + reflH,
                            new int[]{(dk & 0x00FFFFFF) | 0x66000000, 0x73000000,
                                    0x00000000},
                            new float[]{0f, 0.75f, 1f}, Shader.TileMode.CLAMP);
                }
                scP.setShader(kartuRefl);
                c.drawRect(0, cy1, w, cy1 + reflH, scP);
                scP.setShader(null);


                if (eff305 != null && !lyricsOpen) {


                    try {
                        int sw = Math.max(64, (int) (w / 2f));
                        int sh = Math.max(64, (int) ((cy1 + reflH) / 2f));
                        if (kartuScene == null || kartuScene.getWidth() != sw
                                || kartuScene.getHeight() != sh) {
                            if (kartuScene != null) kartuScene.recycle();
                            kartuScene = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
                        }
                        Canvas sc2 = new Canvas(kartuScene);
                        int dk2 = Color.rgb(Color.red(gamA) / 2, Color.green(gamA) / 2,
                                Color.blue(gamA) / 2);
                        sc2.drawColor(dk2 | 0xFF000000);
                        float[] sq = new float[8];
                        for (int k = 0; k < 8; k++) sq[k] = q[k] / 2f;
                        kartuM.reset();
                        float[] srcR = kartuSrc305(eff305, custom305, cardW, cardH);
                        kartuM.setPolyToPoly(srcR, 0, sq, 0, 4);
                        bgP.setShader(null); bgP.setAlpha(255);
                        sc2.drawBitmap(eff305, kartuM, bgP);
                        int sv2 = c.save();
                        c.scale(2f, 2f);


                        kartuWater.draw(c, kartuScene, sw, sh,
                                Nv281KartuPure.waterK(kartuBass),
                                (long) kartuWaterT, cy1 / (cy1 + reflH),
                                Nv281KartuPure.ampMul(kartuBass));
                        c.restoreToCount(sv2);
                    } catch (Throwable ignored) {}
                }


            }


            if (kartuMist == null || kartuMistTint != gamTint) {
                kartuMistTint = gamTint;
                kartuMist = new RadialGradient(0, 0, 1f,
                        new int[]{(gamTint & 0x00FFFFFF) | 0x8C000000,
                                (gamTint & 0x00FFFFFF) | 0x00000000},
                        new float[]{0f, 1f}, Shader.TileMode.CLAMP);
            }
            p.setShader(kartuMist);

            for (int i = 0; i < (lyricsOpen ? 0 : 7); i++) {
                float mx = w * (0.08f + 0.14f * i)
                        + (float) Math.sin(ph * 0.5f + i * 1.7f) * dp(22) + shX * 0.5f;
                float my = cy1 + dp(2 + (i % 3) * 12)
                        + (float) Math.cos(ph * 0.4f + i * 2.3f) * dp(6) + shY * 0.5f;
                float mr = dp(78 + (i % 3) * 30);
                kartuMistM.reset();
                kartuMistM.setScale(mr, mr * 0.34f);
                kartuMistM.postTranslate(mx, my);
                kartuMist.setLocalMatrix(kartuMistM);
                p.setAlpha(125);
                c.drawCircle(mx, my, mr, p);
            }
            p.setAlpha(255);
            p.setShader(null);


            float[] qb = kartuQuadPtsZ(zCardX, zCy0, zCardW, zCardH, -dp(22));


            {
                float ox = 0f, oy = 0f;
                for (int k2 = 0; k2 < 4; k2++) { ox += qb[k2 * 2] - q[k2 * 2]; oy += qb[k2 * 2 + 1] - q[k2 * 2 + 1]; }
                ox /= 4f; oy /= 4f;
                float rest = Math.max(0f, 1f - Math.abs((float) Math.sin(Math.toRadians(kartuRotY))));
                ox += -dp(9) * rest; oy += dp(7) * rest;
                for (int k2 = 0; k2 < 4; k2++) { qb[k2 * 2] = q[k2 * 2] + ox; qb[k2 * 2 + 1] = q[k2 * 2 + 1] + oy; }
            }
            boolean kartuBack = Math.cos(Math.toRadians(kartuRotY)) < 0;
            int dk215 = Color.rgb(Color.red(gamA) / 3, Color.green(gamA) / 3,
                    Color.blue(gamA) / 3);

            kartuQuad.rewind();
            float[] far = kartuBack ? q : qb;
            kartuQuad.moveTo(far[0], far[1]); kartuQuad.lineTo(far[2], far[3]);
            kartuQuad.lineTo(far[4], far[5]); kartuQuad.lineTo(far[6], far[7]);
            kartuQuad.close();
            p.setShader(null); p.setStyle(Paint.Style.FILL);
            if (kartuBack && eff305 != null) {
                int scf = c.save(); c.clipPath(kartuQuad);
                kartuM.reset();
                float[] srcf = kartuSrc305(eff305, custom305, cardW, cardH);
                kartuM.setPolyToPoly(srcf, 0, far, 0, 4);
                bgP.setShader(null); bgP.setAlpha(255);
                c.drawBitmap(eff305, kartuM, bgP);
                c.restoreToCount(scf);
            } else {
                drawKartuBack(c, far, zCardW);
            }

            for (int i = 0; i < 4; i++) {
                int j = (i + 1) % 4;
                kartuQuad.rewind();
                kartuQuad.moveTo(q[i * 2], q[i * 2 + 1]);
                kartuQuad.lineTo(q[j * 2], q[j * 2 + 1]);
                kartuQuad.lineTo(qb[j * 2], qb[j * 2 + 1]);
                kartuQuad.lineTo(qb[i * 2], qb[i * 2 + 1]);
                kartuQuad.close();
                int shade = (i % 2 == 0) ? dk215
                        : Color.rgb(Color.red(gamA) / 2, Color.green(gamA) / 2,
                                Color.blue(gamA) / 2);
                p.setColor((shade & 0x00FFFFFF) | 0xFF000000);
                c.drawPath(kartuQuad, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.2f));
                p.setColor((gamB & 0x00FFFFFF) | 0xB3000000);
                c.drawPath(kartuQuad, p);
                p.setStyle(Paint.Style.FILL);
            }

            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 1; i <= 3; i++) {
                float t = i / 4f;
                float x1 = q[6] + (qb[6] - q[6]) * t, y1 = q[7] + (qb[7] - q[7]) * t;
                float x2 = q[0] + (qb[0] - q[0]) * t, y2 = q[1] + (qb[1] - q[1]) * t;
                p.setStrokeWidth(dp(1.3f));
                p.setColor((gamB & 0x00FFFFFF) | ((i == 2 ? 230 : 130) << 24));
                c.drawLine(x1, y1, x2, y2, p);
            }
            p.setStrokeCap(Paint.Cap.BUTT); p.setStyle(Paint.Style.FILL);

            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 1; i <= 3; i++) {
                float t = i / 4f;
                float x1 = q[6] + (qb[6] - q[6]) * t, y1 = q[7] + (qb[7] - q[7]) * t;
                float x2 = q[0] + (qb[0] - q[0]) * t, y2 = q[1] + (qb[1] - q[1]) * t;
                p.setStrokeWidth(dp(1.3f));
                p.setColor((gamB & 0x00FFFFFF) | ((i == 2 ? 230 : 130) << 24));
                c.drawLine(x1, y1, x2, y2, p);
            }
            p.setStrokeCap(Paint.Cap.BUTT); p.setStyle(Paint.Style.FILL);


            float[] near = kartuBack ? qb : q;
            kartuQuad.rewind();
            kartuQuad.moveTo(near[0], near[1]); kartuQuad.lineTo(near[2], near[3]);
            kartuQuad.lineTo(near[4], near[5]); kartuQuad.lineTo(near[6], near[7]);
            kartuQuad.close();
            if (kartuBack) {
                drawKartuBack(c, near, zCardW);
            } else if (eff305 != null) {
                int sc = c.save();
                c.clipPath(kartuQuad);
                kartuM.reset();
                float[] src = kartuSrc305(eff305, custom305, cardW, cardH);
                kartuM.setPolyToPoly(src, 0, near, 0, 4);
                bgP.setShader(null); bgP.setAlpha(255);
                c.drawBitmap(eff305, kartuM, bgP);
                c.restoreToCount(sc);
            } else {
                p.setColor((gamA & 0x00FFFFFF) | 0xFF000000);
                c.drawPath(kartuQuad, p);
            }

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(20));
            p.setColor((gamB & 0x00FFFFFF) | 0x1F000000);
            c.drawPath(kartuQuad, p);
            p.setStrokeWidth(dp(11));
            p.setColor((gamB & 0x00FFFFFF) | 0x38000000);
            c.drawPath(kartuQuad, p);
            p.setStrokeWidth(dp(5));
            p.setColor((gamB & 0x00FFFFFF) | 0x73000000);
            c.drawPath(kartuQuad, p);
            p.setStrokeWidth(dp(2f));
            int rimA = 200 + (int) Math.min(55, Math.abs(kartuRotY) * 2f);
            p.setColor((gamB & 0x00FFFFFF) | (rimA << 24));
            c.drawPath(kartuQuad, p);
            p.setStyle(Paint.Style.FILL);
            if (eff305 != null && !kartuBack) {
                int sc2 = c.save();
                c.clipPath(kartuQuad);
                float gx = compRotY292 / 60f * zCardW * 0.6f;
                LinearGradient gloss = new LinearGradient(zCardX + gx, zCy0,
                        zCardX + zCardW + gx, zCy1, 0x3DFFFFFF, 0x00FFFFFF,
                        Shader.TileMode.CLAMP);
                p.setShader(gloss);
                c.drawRect(zCardX, zCy0, zCardX + zCardW, zCy1, p);
                p.setShader(null);
                c.restoreToCount(sc2);
            }


            placeKartuVideo305(q, zCardX, zCy0, zCardW, zCardH, kartuBack,
                    rot292 || tmode == T_PINCH || zoom307 != zoomTgt307);


            float tw = w - pad - dp(150);
            text(c, fit(now.title, dp(27), w - pad * 2, true), pad, yTitle, dp(27), 0xFFFFFFFF, true, Paint.Align.LEFT);
            String art = now.artist;
            try { if (from != null) art = art + " \u2022 " + from; } catch (Throwable ignored) {}
            text(c, fit(art, dp(15.5f), tw, false), pad, yArtist, dp(15.5f),
                    (gamTint & 0x00FFFFFF) | 0xE6000000, false, Paint.Align.LEFT);
            float ry = yArtist - dp(5);
            float mx = w - dp(40);
            glassCircle(c, mx, ry, dp(16));
            icon(c, "moreh", mx, ry, dp(17), 0xF2FFFFFF);
            hit("more", mx, ry, dp(23));
            drawChordLogo(c, mx - dp(42), ry);
            icon(c, "moon", mx - dp(80), ry, dp(19), 0xFFC4B5FD);
            hit("ambient", mx - dp(80), ry, dp(22));
            heartIcon(c, mx - dp(114), ry, dp(20),
                    now.liked ? 0xFFFF4D6D : gamTint);
            hit("heart", mx - dp(114), ry, dp(22));

            String line = null;
            try {
                Nv121Lrc.Lyrics L = lyrL;
                if (L != null && L.synced && !L.empty()) {
                    int cur = L.at(lyrPos());
                    if (cur >= 0 && L.lines.get(cur).text != null && L.lines.get(cur).text.trim().length() > 0)
                        line = Nv250Rom.maybe(L.lines.get(cur).text.trim());
                }
            } catch (Throwable ignored) {}
            if (line == null) line = Nv147Pt.t("pt147_lyrload");


            if (!lyricsOpen && !drawQuickLine(c, pad, yLyric, w, (gamTint & 0x00FFFFFF) | 0xD9000000, true))
                text(c, fit(line, dp(14.5f), w - pad * 2, false), pad, yLyric, dp(14.5f),
                        (gamTint & 0x00FFFFFF) | 0xD9000000, false, Paint.Align.LEFT);
            hitRect("lyrics", pad - dp(8), yLyric - dp(26), w - pad, yLyric + dp(10));
            if (!lyricsOpen) drawTransState(c, w, pad, yLyric);

            if (barGrad == null || barGradAccent != (gamA ^ gamB ^ gamC) || barGradW != w) {
                barGradAccent = gamA ^ gamB ^ gamC; barGradW = w;
                barGrad = new LinearGradient(pad, 0, w - pad, 0,
                        new int[]{gamA, gamB, gamC}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            }
            float f = seekF >= 0 ? seekF : (now.dur > 0 ? pos() / (float) now.dur : 0f);
            f = Nv145PlPure.clamp01(f);
            barRect.set(pad + dp(46), yProg - dp(3f), w - pad - dp(46), yProg + dp(3f));
            glowBar(c, barRect, f, yProg);
            drawTopMark(c, barRect);
            try { Nv149Ab.drawBarRegion(c, barRect, now.id, now.dur, p, d); } catch (Throwable ignored) {}
            long curMs = (long) (f * now.dur);
            text(c, Nv145PlPure.time(curMs), pad, yProg + dp(5), dp(12.5f), gamTint, false, Paint.Align.LEFT);
            text(c, Nv145PlPure.time(now.dur), w - pad, yProg + dp(5), dp(12.5f), gamTint, false, Paint.Align.RIGHT);

            glow(c, w * 0.27f, yTransport, dp(48), gamB, ga(100));
            glow(c, w * 0.73f, yTransport, dp(48), gamB, ga(100));
            glow(c, w / 2f, yTransport, dp(66), gamB, ga(190));
            glassCircle(c, w * 0.27f, yTransport, dp(31));
            icon(c, "prev", w * 0.27f, yTransport, dp(34), 0xFFFFFFFF);
            hit("prev", w * 0.27f, yTransport, dp(36));
            p.setShader(barGrad);
            c.drawCircle(w / 2f, yTransport, dp(35), p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(2));
            p.setColor((gamB & 0x00FFFFFF) | 0xCC000000);
            c.drawCircle(w / 2f, yTransport, dp(36), p);
            p.setStyle(Paint.Style.FILL);
            icon(c, now.playing ? "pause" : "play", w / 2f, yTransport, dp(36), 0xFF201409);
            hit("play", w / 2f, yTransport, dp(40));
            glassCircle(c, w * 0.73f, yTransport, dp(31));
            icon(c, "next", w * 0.73f, yTransport, dp(34), 0xFFFFFFFF);
            hit("next", w * 0.73f, yTransport, dp(36));


            icon(c, "shuffle", pad + dp(2), volY, dp(21), now.shuffle ? gamB : gamTint);
            hit("shuffle", pad + dp(2), volY, dp(23));
            if (now.shuffle) { p.setColor(gamB); c.drawCircle(pad + dp(2), volY + dp(16), dp(2), p); }
            icon(c, now.repeat == 1 ? "repeat1" : "repeat", w - pad - dp(2), volY, dp(21),
                    now.repeat != 0 ? gamB : gamTint);
            hit("repeat", w - pad - dp(2), volY, dp(23));
            if (now.repeat != 0) { p.setColor(gamB); c.drawCircle(w - pad - dp(2), volY + dp(16), dp(2), p); }
            icon(c, "spk_lo", pad + dp(34), volY, dp(17), (gamTint & 0x00FFFFFF) | 0xB3000000);
            icon(c, "spk_hi", w - pad - dp(34), volY, dp(19), gamB);
            volTrack.set(pad + dp(58), volY - dp(3f), w - pad - dp(58), volY + dp(3f));
            glowBar(c, volTrack, volFrac(), volY);

            tmpR.set(dp(14), B - dp(112), w - dp(14), B - dp(14));
            glass(c, tmpR, dp(20), 0x59000000);
            icon(c, "lyricq", w * 0.20f, iconCy, dp(26), lyricsOpen ? 0xFFFFFFFF : gamTint);
            hit("lyrics", w * 0.20f, iconCy, dp(28));
            text(c, t("pl145_lyrics"), w * 0.20f, labelY, dp(12.5f), gamTint, false, Paint.Align.CENTER);
            icon(c, "list", w * 0.80f, iconCy, dp(26), gamTint);
            hit("queue", w * 0.80f, iconCy, dp(28));
            text(c, t("pl145_queue"), w * 0.80f, labelY, dp(12.5f), gamTint, false, Paint.Align.CENTER);
            String dev = Nv149Cast.ready() && Nv149Cast.devName().length() > 0
                    ? Nv149Cast.devName() : Nv147Pt.t("pt147_phone");
            text(c, fit(dev, dp(12.5f), w - dp(80), false), w / 2f, labelY, dp(12.5f),
                    gamTint, false, Paint.Align.CENTER);


            if (lyricsOpen) {
                lyrRect.set(dp(14), insetT + dp(104), w - dp(14), yLyric - dp(36));
                glass(c, lyrRect, dp(22), 0xE60B0C12);
                drawLyrics(c, lyrRect, dp(21), dt);
                float xx = lyrRect.right - dp(22), yy = lyrRect.top + dp(22);
                icon(c, "close", xx, yy, dp(18), 0xCCFFFFFF);
                hit("lyrics", xx, yy, dp(22));
                float mx2 = xx - dp(40);
                icon(c, "more", mx2, yy, dp(18), 0xCCFFFFFF);
                hit("lyrmore", mx2, yy, dp(24));
            }
        }


        void drawWideLyrics(Canvas c, long dt) {
            float w = getWidth(), h = getHeight();


            if (!wideUserDown && tmode != T_LYR && wideTgt < 1f) wideTgt = 1f;
            placeVideo(0, 0, 0, false);
            float pad = dp(24);
            int mot = 0;
            try { mot = Nv174Ui.motionMode(); } catch (Throwable ignored) {}
            boolean still = efisien || Nv157Mode.efisien() || mot == 2;

            if (still) wideFrac = wideTgt;
            else {
                float k = (float) (1 - Math.exp(-Math.max(1, dt) / (mot == 1 ? 240.0 : 140.0)));
                wideFrac += (wideTgt - wideFrac) * k;
                if (Math.abs(wideTgt - wideFrac) < 0.002f) wideFrac = wideTgt;
            }
            float fr = Math.max(0f, Math.min(1f, wideFrac));

            float of = 1f;
            if (!still && wideOpenAt > 0) {
                float t01 = (SystemClock.uptimeMillis() - wideOpenAt) / 260f;
                of = t01 >= 1f ? 1f : t01 * t01 * (3f - 2f * t01);
            }

            p.setShader(null); p.setStyle(Paint.Style.FILL);
            int scrimA = (int) ((still ? 242 : 217) * (0.35f + 0.65f * of));
            p.setColor((scrimA << 24) | 0x0A0B12);
            c.drawRect(0, 0, w, h, p);

            float B = h - insetB;
            float labelY = B - dp(40);
            float iconCy = B - dp(82);
            float volY = B - dp(132);
            float yTransport = B - dp(198);
            float yProg = B - dp(262);

            float headTop = insetT + dp(16);
            float cov = dp(52);
            float headCy = headTop + cov / 2f;
            tmpR.set(pad, headTop, pad + cov, headTop + cov);
            if (cover != null) {
                int sc = c.save();
                Path clip = new Path();
                clip.addRoundRect(tmpR, dp(10), dp(10), Path.Direction.CW);
                c.clipPath(clip);
                bgP.setShader(null); bgP.setAlpha(255);
                c.drawBitmap(cover, null, tmpR, bgP);
                c.restoreToCount(sc);
            } else {
                p.setColor((gamA & 0x00FFFFFF) | 0xFF000000);
                c.drawRoundRect(tmpR, dp(10), dp(10), p);
                icon(c, "lyrics", pad + cov / 2f, headCy, dp(24), 0xE6FFFFFF);
            }
            float tx = pad + cov + dp(14);

            float reserve = layout == Nv145PlPure.LAYOUT_VINYL ? dp(104) : dp(56);
            float tw = Math.max(dp(60), w - tx - reserve);
            text(c, fit(now.title, dp(17), tw, true), tx, headTop + dp(22), dp(17),
                    0xFFFFFFFF, true, Paint.Align.LEFT);
            text(c, fit(now.artist, dp(13.5f), tw, false), tx, headTop + dp(44), dp(13.5f),
                    (gamTint & 0x00FFFFFF) | 0xD9000000, false, Paint.Align.LEFT);
            float mx = w - dp(30);
            glassCircle(c, mx, headCy, dp(17));
            icon(c, "more", mx, headCy, dp(19), 0xF2FFFFFF);
            hit("more", mx, headCy, dp(24));

            hitRect("lyrics", dp(8), headTop - dp(8), mx - dp(30), headTop + cov + dp(8));

            boolean ctlHits = fr < 0.35f;
            int scCtl = c.save();
            c.translate(0f, fr * dp(176));
            if (barGrad == null || barGradAccent != (gamA ^ gamB ^ gamC) || barGradW != w) {
                barGradAccent = gamA ^ gamB ^ gamC; barGradW = w;
                barGrad = new LinearGradient(pad, 0, w - pad, 0,
                        new int[]{gamA, gamB, gamC}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            }
            float f = seekF >= 0 ? seekF : (now.dur > 0 ? pos() / (float) now.dur : 0f);
            f = Nv145PlPure.clamp01(f);
            barRect.set(pad + dp(46), yProg - dp(3f), w - pad - dp(46), yProg + dp(3f));
            glowBar(c, barRect, f, yProg);
            drawTopMark(c, barRect);
            long curMs = (long) (f * now.dur);
            text(c, Nv145PlPure.time(curMs), pad, yProg + dp(5), dp(12.5f), gamTint, false, Paint.Align.LEFT);
            text(c, Nv145PlPure.time(now.dur), w - pad, yProg + dp(5), dp(12.5f), gamTint, false, Paint.Align.RIGHT);
            glow(c, w * 0.27f, yTransport, dp(48), gamB, ga(100));
            glow(c, w * 0.73f, yTransport, dp(48), gamB, ga(100));
            glow(c, w / 2f, yTransport, dp(66), gamB, ga(190));
            glassCircle(c, w * 0.27f, yTransport, dp(31));
            icon(c, "prev", w * 0.27f, yTransport, dp(34), 0xFFFFFFFF);
            if (ctlHits) hit("prev", w * 0.27f, yTransport, dp(36));
            p.setShader(barGrad);
            c.drawCircle(w / 2f, yTransport, dp(35), p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(2));
            p.setColor((gamB & 0x00FFFFFF) | 0xCC000000);
            c.drawCircle(w / 2f, yTransport, dp(36), p);
            p.setStyle(Paint.Style.FILL);
            icon(c, now.playing ? "pause" : "play", w / 2f, yTransport, dp(36), 0xFF201409);
            if (ctlHits) hit("play", w / 2f, yTransport, dp(40));
            glassCircle(c, w * 0.73f, yTransport, dp(31));
            icon(c, "next", w * 0.73f, yTransport, dp(34), 0xFFFFFFFF);
            if (ctlHits) hit("next", w * 0.73f, yTransport, dp(36));
            icon(c, "shuffle", pad + dp(2), volY, dp(21), now.shuffle ? gamB : gamTint);
            if (ctlHits) hit("shuffle", pad + dp(2), volY, dp(23));
            if (now.shuffle) { p.setColor(gamB); c.drawCircle(pad + dp(2), volY + dp(16), dp(2), p); }
            icon(c, now.repeat == 1 ? "repeat1" : "repeat", w - pad - dp(2), volY, dp(21),
                    now.repeat != 0 ? gamB : gamTint);
            if (ctlHits) hit("repeat", w - pad - dp(2), volY, dp(23));
            if (now.repeat != 0) { p.setColor(gamB); c.drawCircle(w - pad - dp(2), volY + dp(16), dp(2), p); }
            icon(c, "spk_lo", pad + dp(34), volY, dp(17), (gamTint & 0x00FFFFFF) | 0xB3000000);
            icon(c, "spk_hi", w - pad - dp(34), volY, dp(19), gamB);
            volTrack.set(pad + dp(58), volY - dp(3f), w - pad - dp(58), volY + dp(3f));
            glowBar(c, volTrack, volFrac(), volY);
            c.restoreToCount(scCtl);

            float lyrTop = headTop + cov + dp(14);
            float lyrBot = (yProg - dp(52)) + fr * ((B - dp(150)) - (yProg - dp(52)));
            lyrRect.set(dp(2), lyrTop + (1f - of) * dp(24), w - dp(2), lyrBot);

            p.setShader(null); p.setStyle(Paint.Style.FILL);
            p.setColor(((int) (235 * of) << 24) | 0x0A0B12);
            c.drawRect(0, lyrRect.top - dp(4), w, lyrRect.bottom + dp(30), p);
            float lyrSize = Math.min(dp(30), w * 0.082f);
            wideFontDp = lyrSize / d;
            drawLyrics(c, lyrRect, lyrSize, dt, true);

            float metaCy = lyrBot + dp(22);
            boolean trOn = transOn();
            icon(c, "globe", pad + dp(2), metaCy, dp(22), trOn ? 0xFFFFFFFF : 0x99FFFFFF);
            if (trOn) { p.setColor(gamB); c.drawCircle(pad + dp(2), metaCy + dp(15), dp(2), p); }
            hit("lyrtrans", pad + dp(2), metaCy, dp(24));
            String credit = null;
            try {
                if (lyrEnt != null && now.id != null && now.id.equals(lyrEnt.id)
                        && lyrEnt.provider != null && lyrEnt.provider.trim().length() > 0
                        && !Nv121Lrc.notFound(lyrEnt.provider))
                    credit = String.format(t("pl261_source"), lyrEnt.provider.trim());
            } catch (Throwable ignored) {}
            if (credit == null) credit = t("pl261_source_label");
            if (lyr.loaded && !lyr.text.isEmpty() && !lyr.synced)
                credit = credit + " · " + t("pl145_unsynced");
            float creditX = pad + dp(30);
            float creditMax = w - creditX - pad - (wideManualOn ? dp(128) : 0f);
            text(c, fit(credit, dp(12.5f), Math.max(dp(40), creditMax), false),
                    creditX, metaCy + dp(4.5f), dp(12.5f), 0xB3FFFFFF, false, Paint.Align.LEFT);
            hitRect("lyrmore", creditX - dp(6), metaCy - dp(20),
                    creditX + Math.max(dp(40), creditMax), metaCy + dp(20));
            if (wideManualOn) {
                String lab = t("pl261_sync");
                tp.setTextSize(dp(12.5f)); tp.setTypeface(BOLD);
                float pw = tp.measureText(lab) + dp(28), ph = dp(32);
                tmpR.set(w - pad - pw, metaCy - ph / 2f, w - pad, metaCy + ph / 2f);
                glass(c, tmpR, ph / 2f, (gamA & 0x00FFFFFF) | 0x59000000);
                text(c, lab, tmpR.centerX(), metaCy + dp(4.5f), dp(12.5f),
                        0xFFFFFFFF, true, Paint.Align.CENTER);
                hitRect("lyrsync", tmpR.left, tmpR.top - dp(6), tmpR.right, tmpR.bottom + dp(6));
            }

            tmpR.set(dp(14), B - dp(112), w - dp(14), B - dp(14));
            glass(c, tmpR, dp(20), 0x59000000);
            icon(c, "lyricq", w * 0.20f, iconCy, dp(26), 0xFFFFFFFF);
            hit("lyrics", w * 0.20f, iconCy, dp(28));
            text(c, t("pl145_lyrics"), w * 0.20f, labelY, dp(12.5f), gamTint, false, Paint.Align.CENTER);
            if (layout == Nv145PlPure.LAYOUT_VINYL) {

                icon(c, "headphones", w / 2f, iconCy, dp(25), gamTint);
                hit("output", w / 2f, iconCy, dp(28));
            }

            icon(c, "list", w * 0.80f, iconCy, dp(26), gamTint);
            hit("queue", w * 0.80f, iconCy, dp(28));
            text(c, t("pl145_queue"), w * 0.80f, labelY, dp(12.5f), gamTint, false, Paint.Align.CENTER);
            String dev = Nv149Cast.ready() && Nv149Cast.devName().length() > 0
                    ? Nv149Cast.devName() : Nv147Pt.t("pt147_phone");
            text(c, fit(dev, dp(12.5f), w - dp(80), false), w / 2f, labelY, dp(12.5f),
                    gamTint, false, Paint.Align.CENTER);
        }


        void drawLand(Canvas c, long dt) {
            float w = getWidth(), h = getHeight();
            float pad = dp(12);
            float l = insetL + pad, rgt = w - insetR - pad, top = insetT + pad + dp(8), bot = h - insetB - pad;
            float rowH = bot - top;
            float colW = dp(64), farW = dp(52);
            float leftW = Math.min((rgt - l) * 0.30f, rowH * 0.80f);
            RectF left = landL; left.set(l, top, l + leftW, bot);
            RectF far = landFar; far.set(rgt - farW, top, rgt, bot);
            RectF ctl = landCtl; ctl.set(far.left - pad * 0.7f - colW, top, far.left - pad * 0.7f, bot);
            RectF mid = landMid; mid.set(left.right + pad * 0.7f, top, ctl.left - pad * 0.7f, bot);
            int gl = 0x8C15161C;
            glass(c, left, dp(20), gl);
            glass(c, mid, dp(20), gl);
            glass(c, ctl, dp(20), gl);
            glass(c, far, dp(20), gl);

            p.setColor(0x99FFFFFF);
            tmpR.set(w / 2f - dp(18), insetT + dp(6), w / 2f + dp(18), insetT + dp(10));
            c.drawRoundRect(tmpR, dp(2), dp(2), p);
            hitRect("collapse", w / 2f - dp(60), insetT, w / 2f + dp(60), insetT + dp(22));

            float inner = dp(12);
            float size = Math.min(left.width() - 2 * inner, rowH - dp(100));
            float cx = left.centerX(), cy = left.top + inner + size / 2f;
            if (effStyle == Nv145PlPure.STYLE_VINYL) {
                float r = size / 2f, lr = r * 0.74f;
                drawDisc(c, cx, cy, r, lr, centerMode != Nv145PlPure.CENTER_VIDEO || !vid.frameReady);
                placeVideo(cx, cy, lr, true);
            } else {
                placeVideo(0, 0, 0, false);
                RectF cr = tmpR; cr.set(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f);
                if (cover != null) {
                    if (coverShader == null || shaderFor != cover) { coverShader = new BitmapShader(cover, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); shaderFor = cover; }
                    float sc = size / Math.min(cover.getWidth(), cover.getHeight());
                    m.reset();
                    m.setTranslate(-cover.getWidth() / 2f, -cover.getHeight() / 2f);
                    m.postScale(sc, sc);
                    m.postTranslate(cx, cy);
                    coverShader.setLocalMatrix(m);
                    p.setShader(coverShader);
                    c.drawRoundRect(cr, dp(14), dp(14), p);
                    p.setShader(null);
                } else {
                    p.setColor(darker(accent));
                    c.drawRoundRect(cr, dp(14), dp(14), p);
                }
            }
            float tx = left.left + inner, tw = left.width() - 2 * inner - dp(74);
            float ty = cy + size / 2f + dp(24);
            text(c, fit(now.title, dp(15), tw, true), tx, ty, dp(15), 0xFFFFFFFF, true, Paint.Align.LEFT);
            text(c, fit(now.artist, dp(12), tw, false), tx, ty + dp(18), dp(12), 0xB3FFFFFF, false, Paint.Align.LEFT);
            float hx = left.right - inner - dp(14), hy = ty - dp(5);
            glassCircle(c, hx, hy, dp(15));
            heartIcon(c, hx, hy, dp(18), now.liked ? 0xFFFF4D6D : 0xE6FFFFFF);
            hit("heart", hx, hy, dp(22));


            drawChordLogo(c, hx - dp(40), hy);

            float by = Math.min(left.bottom - dp(26), ty + dp(36));
            barRect.set(tx, by - dp(2), left.right - inner, by + dp(2));
            float f = seekF >= 0 ? seekF : (now.dur > 0 ? pos() / (float) now.dur : 0f);
            p.setColor(0x40FFFFFF);
            c.drawRoundRect(barRect, dp(2), dp(2), p);
            p.setColor(0xF2FFFFFF);
            tmpR.set(barRect.left, barRect.top, barRect.left + barRect.width() * f, barRect.bottom);
            c.drawRoundRect(tmpR, dp(2), dp(2), p);
            try { Nv149Ab.drawBarRegion(c, barRect, now.id, now.dur, p, getResources().getDisplayMetrics().density); } catch (Throwable ignored) {}
            if (tmode == T_SEEK) c.drawCircle(barRect.left + barRect.width() * f, barRect.centerY(), dp(6), p);
            long dur = now.dur;
            String tElapsed = Nv145PlPure.time((long) (f * dur));
            String tRemain = "-" + Nv145PlPure.time(Math.max(0, dur - (long) (f * dur)));
            text(c, tElapsed, barRect.left, by + dp(16), dp(10), 0x99FFFFFF, false, Paint.Align.LEFT);
            text(c, tRemain, barRect.right, by + dp(16), dp(10), 0x99FFFFFF, false, Paint.Align.RIGHT);


            try {
                boolean kartu306 = Nv147Pt.view() == Nv147PtPure.VIEW_KARTU;
                float bw = Nv158Pl.badgeW(d, kartu306);
                tp.setTextSize(dp(10)); tp.setTypeface(Typeface.DEFAULT);
                if (Nv165BadgePure.fits(barRect.width(), bw, tp.measureText(tElapsed),
                        tp.measureText(tRemain), dp(4)))
                    Nv158Pl.drawBadge(c, Nv165BadgePure.centredRightX(barRect.centerX(), bw),
                            by + dp(Nv165BadgePure.landBadgeCyOffset()), d, kartu306);
            } catch (Throwable ignored) {}

            int pk = Nv147Pt.nativeKind();
            RectF lm = landLm; lm.set(mid);
            if (pk >= 0) {
                drawModePill(c, pk, mid.centerX(), mid.top + dp(28), mid.width() - dp(24), dt);
                lm.top = mid.top + dp(52);
            }
            lyrRect.set(lm);
            drawLyrics(c, lm, dp(18), dt);

            String[] ks = now.repeat == 1 ? (now.playing ? LAND_KS1_P : LAND_KS1)
                    : (now.playing ? LAND_KS_P : LAND_KS);
            for (int i = 0; i < 5; i++) {
                float yy = ctl.top + ctl.height() * (i + 0.5f) / 5f;
                boolean on = (i == 0 && now.shuffle) || (i == 4 && now.repeat != 0);
                if (i == 2) {
                    tmpR.set(ctl.centerX() - dp(22), yy - dp(22), ctl.centerX() + dp(22), yy + dp(22));
                    p.setColor(0x33FFFFFF);
                    c.drawRoundRect(tmpR, dp(12), dp(12), p);
                    icon(c, ks[i], ctl.centerX(), yy, dp(26), 0xFFFFFFFF);
                } else icon(c, ks[i], ctl.centerX(), yy, i == 1 || i == 3 ? dp(24) : dp(20), on ? accentOn() : 0xE6FFFFFF);
                hit(LAND_IDS[i], ctl.centerX(), yy, dp(24));
            }

            volTrack.set(far.centerX() - dp(3), far.top + dp(26), far.centerX() + dp(3), far.top + far.height() * 0.52f);
            drawVolume(c, volTrack, true);
            String[] ik = LAND_IK, iid = LAND_IID;
            float ys0 = volTrack.bottom + dp(40), ys1 = far.bottom - dp(24);
            for (int i = 0; i < 3; i++) {
                float yy = ys0 + (ys1 - ys0) * i / 2f;
                icon(c, ik[i], far.centerX(), yy, dp(20), i == 0 ? 0xFF7FE0C8 : 0xD9FFFFFF);
                hit(iid[i], far.centerX(), yy, dp(20));
            }
        }


        void cancelChordLong() {
            if (chordLong != null) { removeCallbacks(chordLong); chordLong = null; }
        }

        String hitKey(float x, float y) {


            String best = null; float bestD = Float.MAX_VALUE;
            for (int i = 0; i < hitCount; i++) {
                RectF r = hitR.get(i);
                if (!r.contains(x, y)) continue;
                float dx = x - r.centerX(), dy = y - r.centerY();
                float dd = dx * dx + dy * dy;
                if (dd < bestD) { bestD = dd; best = hitK.get(i); }
            }
            return best;
        }


        void vtAdd(MotionEvent e) {
            if (vt == null) return;
            MotionEvent c = MotionEvent.obtain(e);
            c.setLocation(e.getRawX(), e.getRawY());
            vt.addMovement(c);
            c.recycle();
        }


        void flushDrag() {
            float delta = Nv171BackPure.owedDelta(dragApplied, dragDispatched);
            dragDispatched = dragApplied;
            if (delta != 0f) Nv145Pl.dragSheet(delta);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    downX = x; downY = y; dragDown = false; horiz = false; pressed = null; seekF = -1;
                    downAt307 = e.getEventTime();
                    downOnKartu307 = layout == Nv145PlPure.LAYOUT_KARTU
                            && !lyricsOpen && kartuRect.contains(x, y);
                    downRawX = e.getRawX(); downRawY = e.getRawY(); lastRawY = downRawY;
                    dragApplied = 0f; dragDispatched = 0f; dragAnimCancelled = false;
                    if (dragFlushPosted) { removeCallbacks(dragFlush); dragFlushPosted = false; }
                    if (vt != null) vt.recycle();
                    vt = VelocityTracker.obtain();
                    vtAdd(e);
                    String k = hitKey(x, y);
                    RectF vt2 = new RectF(volTrack); vt2.inset(-dp(18), -dp(12));
                    if (k != null) { tmode = T_BTN; pressed = k; }
                    else if (layout == Nv145PlPure.LAYOUT_VINYL && arc[2] > 0f && !lyricsOpen && Nv145PlPure.onArc(arc, x, y, dp(26))) { tmode = T_SEEK; seekF = Nv145PlPure.fracOf(arc, x, y); }
                    else if ((layout == Nv145PlPure.LAYOUT_LAND || layout == Nv145PlPure.LAYOUT_GAMBAR || layout == Nv145PlPure.LAYOUT_KARTU)
                            && (!(lyricsOpen && layout == Nv145PlPure.LAYOUT_GAMBAR) || wideFrac < 0.35f)
                            && expand(barRect, dp(16)).contains(x, y)) { tmode = T_SEEK; seekF = barFrac(x); }
                    else if (vt2.contains(x, y) && (!(lyricsOpen && layout == Nv145PlPure.LAYOUT_GAMBAR) || wideFrac < 0.35f)) { tmode = T_VOL; setVol(layout == Nv145PlPure.LAYOUT_GAMBAR || layout == Nv145PlPure.LAYOUT_KARTU
                            ? Nv145PlPure.clamp01((x - volTrack.left) / Math.max(1f, volTrack.width()))
                            : Nv145PlPure.vFrac(y, volTrack.top, volTrack.bottom)); }
                    else if (lyricsVisible() && lyrRect.contains(x, y)) { tmode = T_LYR; }
                    else if (layout == Nv145PlPure.LAYOUT_KARTU && !lyricsOpen
                            && kartuRect.contains(x, y) && kartuLocked()) {
                        tmode = T_LOCK;
                    }
                    else if (layout == Nv145PlPure.LAYOUT_KARTU && !lyricsOpen
                            && Nv174Ui.fx3dMode() == 0
                            && kartuRect.contains(x, y)) {
                        tmode = T_KARTU; kartuTouch = true; kartuTgtX = 0f; kartuTgtY = 0f;
                    }
                    else if (layout == Nv145PlPure.LAYOUT_VINYL && vin[2] > 0f
                            && Nv307Pure.onDisc((float) Math.hypot(x - vin[0], y - vin[1]),
                                    vin[2] - dp(4), dp(40))) {


                        tmode = T_DISC; discEngaged307 = false;
                        discAccum307 = 0f; discVel307 = 0f;
                        discLastAng307 = Nv307Pure.angleDeg(vin[0], vin[1], x, y);
                        discLastT307 = e.getEventTime();
                    }
                    else tmode = T_GEST;
                    if (tmode == T_SEEK) Nv149Ab.armLong(this, seekF, now.dur);
                    chordFired = false;
                    if (tmode == T_BTN && "chord161".equals(pressed)) {
                        chordLong = new Runnable() { public void run() {
                            chordFired = true;
                            Nv160Chord.pickFromCanvas(getContext(), new Runnable() {
                                public void run() { invalidate(); } });
                        } };
                        postDelayed(chordLong, Nv160Chord.LONG_PRESS_MS);
                    }
                    getParent().requestDisallowInterceptTouchEvent(true);
                    invalidate();
                    return true;
                }
                case MotionEvent.ACTION_MOVE: {
                    if (tmode == T_KARTU && kartuLocked()) {
                        tmode = T_LOCK; kartuTouch = false;
                    }
                    vtAdd(e);


                    float dx = Nv171BackPure.rawDx(e.getRawX(), downRawX);
                    float dy = Nv171BackPure.rawDy(e.getRawY(), downRawY);
                    if (tmode == T_SEEK) { if (Math.hypot(dx, dy) > slop) Nv149Ab.cancelLong(); seekF = layout == Nv145PlPure.LAYOUT_VINYL ? Nv145PlPure.fracOf(arc, x, y) : barFrac(x); invalidate(); }
                    else if (tmode == T_VOL) { setVol(layout == Nv145PlPure.LAYOUT_GAMBAR || layout == Nv145PlPure.LAYOUT_KARTU
                            ? Nv145PlPure.clamp01((x - volTrack.left) / Math.max(1f, volTrack.width()))
                            : Nv145PlPure.vFrac(y, volTrack.top, volTrack.bottom)); invalidate(); }
                    else if (tmode == T_BTN) { if (Math.hypot(dx, dy) > slop * 1.5f) { tmode = T_GEST; pressed = null; cancelChordLong(); } }
                    else if (tmode == T_LYR) {
                        if (Math.abs(dy) > slop) {
                            manualAt = SystemClock.uptimeMillis();
                            float step = e.getRawY() - lastRawY;


                            if (lyricsOpen && layout == Nv145PlPure.LAYOUT_GAMBAR) {
                                if (step < 0 && wideFrac < 1f) {
                                    float use = Math.min(-step, (1f - wideFrac) * dp(170));
                                    wideFrac += use / dp(170); wideTgt = wideFrac; step += use;
                                } else if (step > 0 && wideFrac > 0f && !wideOpening()
                                        && manual <= wideSyncTarget + dp(2)) {
                                    float use = Math.min(step, wideFrac * dp(170));
                                    wideFrac -= use / dp(170); wideTgt = wideFrac; step -= use;
                                }
                            }
                            manual = manual - step;
                            invalidate();
                        }
                    }
                    else if (tmode == T_KARTU) {
                        kartuTgtY = Math.max(-180f, Math.min(180f, dx / dp(3.2f)));
                        kartuTgtX = Math.max(-70f, Math.min(70f, -dy / dp(5)));
                        invalidate();
                    }
                    else if (tmode == T_PINCH) {
                        if (kartuLocked()) { tmode = T_LOCK; }
                        else if (e.getPointerCount() >= 2) {


                            zoom307 = zoomTgt307 = Nv307Pure.pinchZoom(
                                    pinchZoom307, pinchSpan307,
                                    Nv307Pure.span(e.getX(0), e.getY(0),
                                            e.getX(1), e.getY(1)));
                            invalidate();
                        }
                    }
                    else if (tmode == T_DISC) {
                        float ang307 = Nv307Pure.angleDeg(vin[0], vin[1], x, y);
                        float dAng307 = Nv307Pure.deltaAngle(discLastAng307, ang307);
                        discLastAng307 = ang307;
                        long dt307 = e.getEventTime() - discLastT307;
                        discLastT307 = e.getEventTime();
                        if (!discEngaged307) {
                            discAccum307 += dAng307;
                            if (Nv307Pure.collapseIntent(dx, dy, slop, discAccum307)) {


                                tmode = T_GEST;
                            } else if (Nv307Pure.discEngages(
                                    (float) Math.hypot(dx, dy), slop, discAccum307)) {
                                discEngaged307 = true;


                                spinA = Nv307Pure.norm360(spinA + discAccum307);
                                discVel307 = Nv307Pure.instVel(discAccum307,
                                        Math.max(1, e.getEventTime() - downAt307));
                                invalidate();
                            }
                        } else {
                            spinA = Nv307Pure.norm360(spinA + dAng307);
                            discVel307 = Nv307Pure.smoothVel(discVel307,
                                    Nv307Pure.instVel(dAng307, dt307));
                            invalidate();
                        }
                    }
                    if (tmode == T_GEST) {
                        if (!dragDown && !horiz && Math.hypot(dx, dy) > slop) {
                            if (dy > 0 && Math.abs(dy) > Math.abs(dx)) dragDown = true; else horiz = true;
                        }
                        if (dragDown) {


                            float applied = Nv167BackPure.appliedDy(dy, Nv145PlView.this.getHeight());
                            dragApplied = applied;
                            if (applied != dragDispatched && !dragFlushPosted) {
                                dragFlushPosted = true;
                                postOnAnimation(dragFlush);
                            }
                            Nv145Pl.setDragging(true);
                            if (!dragAnimCancelled) { dragAnimCancelled = true; Nv145PlView.this.animate().cancel(); }


                            Nv145PlView.this.startFollow();
                        }
                    }
                    lastRawY = e.getRawY();
                    return true;
                }
                case MotionEvent.ACTION_POINTER_DOWN: {


                    if ((tmode == T_KARTU || (tmode == T_GEST && !dragDown))
                            && e.getPointerCount() >= 2
                            && Nv307Pure.pinchAllowed(
                                    layout == Nv145PlPure.LAYOUT_KARTU,
                                    lyricsOpen, kartuLocked())
                            && (downOnKartu307 || expand(kartuRect, dp(24)).contains(
                                    (e.getX(0) + e.getX(1)) / 2f,
                                    (e.getY(0) + e.getY(1)) / 2f))) {
                        tmode = T_PINCH;
                        pinchSpan307 = Nv307Pure.span(e.getX(0), e.getY(0),
                                e.getX(1), e.getY(1));
                        pinchZoom307 = zoomTgt307;
                        kartuTouch = false; kartuTgtX = 0f; kartuTgtY = 0f;
                        pressed = null; lastTapAt307 = 0;
                        cancelChordLong();
                        invalidate();
                    }
                    return true;
                }
                case MotionEvent.ACTION_POINTER_UP: {
                    if (tmode == T_PINCH && e.getPointerCount() <= 2) {


                        tmode = T_LOCK; kartuTouch = false;
                        invalidate();
                    } else if (e.getActionIndex() == 0
                            && (tmode == T_DISC || tmode == T_KARTU)) {


                        if (tmode == T_DISC && discEngaged307)
                            spinV = Nv307Pure.releaseVel(
                                    e.getEventTime() - discLastT307 > 120 ? 0f : discVel307,
                                    now.playing,
                                    mixMot() == 0, efisien || Nv157Mode.efisien());
                        discEngaged307 = false; kartuTouch = false;
                        tmode = T_LOCK;
                        invalidate();
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    boolean up = e.getActionMasked() == MotionEvent.ACTION_UP;
                    float vx = 0, vy = 0;
                    if (vt != null) { vtAdd(e); vt.computeCurrentVelocity(1000); vx = vt.getXVelocity(); vy = vt.getYVelocity(); vt.recycle(); vt = null; }
                    float dx = Nv171BackPure.rawDx(e.getRawX(), downRawX);
                    float dy = Nv171BackPure.rawDy(e.getRawY(), downRawY);


                    if (dragFlushPosted) { removeCallbacks(dragFlush); dragFlushPosted = false; }
                    if (dragDown) flushDrag();
                    cancelChordLong();


                    if (up && downOnKartu307 && (tmode == T_KARTU || tmode == T_GEST)
                            && Math.hypot(dx, dy) < slop
                            && e.getEventTime() - downAt307 <= 300) {
                        if (Nv307Pure.isDoubleTap(e.getEventTime() - lastTapAt307,
                                (float) Math.hypot(x - lastTapX307, y - lastTapY307),
                                Math.max(dp(48), slop * 3f))) {
                            zoomTgt307 = 1f; lastTapAt307 = 0;
                        } else {
                            lastTapAt307 = e.getEventTime();
                            lastTapX307 = x; lastTapY307 = y;
                        }
                    }
                    if (tmode == T_SEEK && Nv149Ab.consumeLong()) { }
                    else if (tmode == T_SEEK && up && seekF >= 0) seekFrac(seekF);
                    else if (tmode == T_BTN && up && pressed != null && !chordFired) act(pressed);
                    else if (tmode == T_LYR && up && Math.hypot(dx, dy) < slop && lyr.synced) {
                        int i = lyricAt(y);
                        if (i >= 0 && i < lyr.times.length) { seekMs(Math.max(0, lyr.times[i] - Nv151Ly.offsetMs())); manualAt = 0; }
                    } else if (tmode == T_LYR && up) {


                        if (lyricsOpen && layout == Nv145PlPure.LAYOUT_GAMBAR) {


                            wideTgt = wideOpening() || wideFrac > 0.45f ? 1f : 0f;
                            wideUserDown = wideTgt == 0f;
                        }
                        if (Math.abs(vy) > 600f) {
                            manual -= vy * 0.16f;
                            manualAt = SystemClock.uptimeMillis();
                        }
                    } else if (tmode == T_GEST) {
                        if (dragDown) {
                            Nv145Pl.setDragging(false);


                            if (up && Nv145PlPure.collapse(dy, vy, getHeight())) {
                                Nv145Pl.collapse();
                            } else {
                                Nv145Pl.expandPlayer();
                            }
                            Nv145PlView.this.startFollow();
                            dragApplied = 0f; dragDispatched = 0f;
                        } else if (up && horiz && layout == Nv145PlPure.LAYOUT_VINYL) {
                            int sw = Nv145PlPure.swipe(dx, dy, vx, dp(70), dp(600));
                            if (sw > 0) act("next"); else if (sw < 0) act("prev");
                        }
                    } else if (tmode == T_DISC) {
                        if (discEngaged307) {


                            spinV = Nv307Pure.releaseVel(
                                    e.getEventTime() - discLastT307 > 120 ? 0f : discVel307,
                                    now.playing, up && mixMot() == 0,
                                    efisien || Nv157Mode.efisien());
                        } else if (up && layout == Nv145PlPure.LAYOUT_VINYL) {


                            int sw = Nv145PlPure.swipe(dx, dy, vx, dp(70), dp(600));
                            if (sw > 0) act("next"); else if (sw < 0) act("prev");
                        }
                        discEngaged307 = false;
                    }
                    kartuTouch = false;
                    tmode = T_NONE; pressed = null; seekF = -1; dragDown = false; chordFired = false;
                    lastRawY = 0;
                    invalidate();
                    return true;
                }
            }
            return true;
        }

        float barFrac(float x) { return Nv145PlPure.clamp01((x - barRect.left) / Math.max(1f, barRect.width())); }

        RectF expand(RectF r, float by) { RectF o = new RectF(r); o.inset(-by, -by); return o; }
    }

    static String t(String k) { return Nv145Pl.t(k); }
}
