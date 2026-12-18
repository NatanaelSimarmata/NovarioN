package com.novarion.app.nv;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.graphics.SurfaceTexture;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Surface;
import android.view.TextureView;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.common.VideoSize;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.ExoPlayerImpl;
import androidx.media3.exoplayer.source.BaseMediaSource;
import androidx.media3.exoplayer.source.MergingMediaSource;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.extractor.DefaultExtractorsFactory;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.03 vc40 worker "player": playback engine of the YouTube mode.
 *
 *  VOD    : ONE media3 ExoPlayer (ExoPlayer$Builder(ctx).build() = DefaultRenderersFactory: video + audio renderers)
 *           with MergingMediaSource( ProgressiveMediaSource(video-only DASH stream), ProgressiveMediaSource(audio m4a) )
 *           over our own range-chunk DataSource (Nv140PlHttp). One clock -> audio/video always in sync. Progressive
 *           (muxed itag 18) is used alone when no adaptive pair exists.
 *  LIVE   : android.media.MediaPlayer on the HLS manifest (the app has no media3-hls), Surface from the TextureView.
 *  FILE   : same ExoPlayer path with a file:// URI (openFile, downloaded mp4).
 *
 * Separate from the app's music player: when a video starts, NovarioN's music (MusicService ExoPlayer) is paused
 * once; nothing else of the music player is touched. No audio-focus request (so the music service is never told
 * to duck/stop by us). The video pauses when the host Activity goes to the background — except PiP entry
 * (189-a: Nv158Pip.lifecyclePause holds that pause; the PiP window keeps playing).
 * All methods on the main thread.
 */
final class Nv140PlEngine {
    static final String TAG = "Nv140Pl";

    interface Cb {
        /** state: 1 buffering, 2 ready, 3 ended. */
        void onState(int state, boolean playing);
        void onError(String msg);
        void onSize(int w, int h, float par);
        void onQuality(String label);
    }

    final Activity act;
    final TextureView tv;
    Cb cb;
    ExoPlayerImpl exo;
    MediaPlayer mp; Surface mpSurface; boolean mpPrepared, mpWantPlay = true; int mpState;
    Nv140PlRes.Streams st;
    Nv140PlRes.Quality cur;
    List<Nv140PlRes.Variant> liveVariants;
    String liveUrl; String liveLabel = "Otomatis";
    boolean auto = true, loop, released, live, isFile, hlsMode;
    int retries; long hlsResumeMs;
    String videoId;
    Application.ActivityLifecycleCallbacks lc;
    // 1.23 vc23 (yt) C4 speed + C5 live DVR
    float speed = 1f;                 // pitch is always kept (PlaybackParameters pitch 1 / PlaybackParams pitch 1)
    boolean useSession;               // watch page: follows the session speed (Shorts / minimal players do not)
    Nv152YtDvr.Info dvr; Nv152YtDvr.Session dvrSess; boolean dvrMode; long dvrStartSq, dvrPlayed, dvrTickAt; int dvrGen, dvrRetries;
    String liveVarUrl;                // live quality chosen by the user (null = Otomatis / master)
    // 1.23 r2 (phone test 6): DVR state for the view. 0 = checking, 1 = DVR available, 2 = this live has no usable DVR
    int dvrState; int dvrForceVar = -1; String dvrVid = "";    // dvrForceVar: single variant once the adaptive (master) DVR path failed on this phone
    // 1.23 r3 (live, item 1 no audio behind live): audio watchdog of the DVR path + "speed params touched" flag
    long dvrAudioMs, dvrAudioNext; int dvrAudioMiss, dvrNoAudio; boolean dvrAudioDone, mpParamsSet;
    static final java.util.Set<String> DVR_FAILED = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    Nv140PlEngine(Activity a, TextureView tv, Cb cb) {
        this.act = a; this.tv = tv; this.cb = cb;
        hookTexture();
        try {
            lc = new Application.ActivityLifecycleCallbacks() {
                public void onActivityCreated(Activity x, Bundle b) {}
                public void onActivityStarted(Activity x) {}
                public void onActivityResumed(Activity x) {}
                public void onActivityPaused(Activity x) { if (x == act && Nv158Pip.lifecyclePause(act)) pause(); }   // 189-a: PiP entry fires onPause; never pause for that
                public void onActivityStopped(Activity x) {}
                public void onActivitySaveInstanceState(Activity x, Bundle b) {}
                public void onActivityDestroyed(Activity x) { if (x == act) release(); }
            };
            a.getApplication().registerActivityLifecycleCallbacks(lc);
        } catch (Throwable t) { Log.w(TAG, "lc", t); }
    }

    // ------------------------------------------------------------------ music player
    static void pauseMusic() {
        try {
            ExoPlayerImpl p = Nv119Menu.player();
            if (p != null && p.getPlayWhenReady()) p.pause();
        } catch (Throwable t) { Log.w(TAG, "pauseMusic", t); }
    }

    // ------------------------------------------------------------------ quality choice
    /** Auto: up to 1080p on unmetered networks (screen permitting), 480p on mobile data. */
    Nv140PlRes.Quality autoPick(List<Nv140PlRes.Quality> qs) {
        if (qs == null || qs.isEmpty()) return null;
        int cap = 1080;
        try {
            ConnectivityManager cm = (ConnectivityManager) act.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null && cm.isActiveNetworkMetered()) cap = 480;
            android.util.DisplayMetrics dm = act.getResources().getDisplayMetrics();
            int scr = Math.max(dm.widthPixels, dm.heightPixels);
            if (scr < 1600) cap = Math.min(cap, 720);
        } catch (Throwable ignored) {}
        for (Nv140PlRes.Quality q : qs) if (q.p <= cap && q.fps <= 30) return q;
        for (Nv140PlRes.Quality q : qs) if (q.p <= cap) return q;
        return qs.get(qs.size() - 1);
    }

    List<String> qualityLabels() {
        List<String> out = new ArrayList<String>();
        if (hlsMode) { out.add("Otomatis"); if (liveVariants != null) for (Nv140PlRes.Variant v : liveVariants) out.add(v.label); return out; }
        if (st == null) return out;
        out.add("Otomatis");
        for (Nv140PlRes.Quality q : st.qualities) out.add(q.label);
        return out;
    }

    String currentLabel() {
        if (hlsMode) return liveLabel;
        if (cur == null) return "";
        return auto ? "Otomatis (" + cur.label + ")" : cur.label;
    }

    void chooseQuality(String label) {
        if (released) return;
        if (hlsMode) {
            if (!live) hlsResumeMs = position();
            String url = null;
            if ("Otomatis".equals(label)) { liveLabel = "Otomatis"; url = st.hls; liveVarUrl = null; }
            else if (liveVariants != null) for (Nv140PlRes.Variant v : liveVariants) if (v.label.equals(label)) { liveLabel = v.label; url = v.url; liveVarUrl = v.url; }
            if (url == null) return;
            if (live && dvrMode && dvrReady()) { startDvr(curSq()); return; }   // 1.23 vc23: stay at the same point behind live
            startHls(edgeUrl());   // 1.23 r4: a chosen variant of a separate-audio master plays with its audio rendition
            return;
        }
        if (st == null) return;
        long pos = position();
        boolean playing = exo != null && exo.getPlayWhenReady();
        if ("Otomatis".equals(label)) { auto = true; startVod(autoPick(st.qualities), pos, playing); return; }
        for (Nv140PlRes.Quality q : st.qualities) if (q.label.equals(label)) { auto = false; startVod(q, pos, playing); return; }
    }

    // ------------------------------------------------------------------ start
    void playStreams(Nv140PlRes.Streams s, long startMs) {
        if (released || s == null) return;
        st = s; videoId = s.videoId; live = s.live;
        hlsMode = live || s.qualities.isEmpty() && s.hls != null;
        dvrGen++; dvr = null; Nv152YtDvr.close(dvrSess); dvrSess = null; dvrMode = false; liveVarUrl = null; dvrRetries = 0;   // 1.23 vc23
        if (!s.videoId.equals(dvrVid)) { dvrForceVar = -1; dvrVid = s.videoId; dvrNoAudio = 0; }
        dvrState = 0;
        speed = live ? 1f : useSession ? Nv152YtSheet.sessionSpeed : 1f;
        if (hlsMode) {
            if (s.hls == null) { err(Nv105T.t("yt152_e_live")); return; }
            liveLabel = "Otomatis";
            startHls(s.hls);
            if (live) discoverDvr();
            final String master = s.hls; final String ua = s.ua;
            Nv140PlKit.bg(new Nv140PlKit.Job<List<Nv140PlRes.Variant>>() { public List<Nv140PlRes.Variant> run() { return Nv140PlRes.variants(master, ua); } },
                    new Nv140PlKit.Done<List<Nv140PlRes.Variant>>() { public void on(List<Nv140PlRes.Variant> v) { liveVariants = v; } });
            return;
        }
        Nv140PlRes.Quality q = null;
        if (!auto && cur != null) for (Nv140PlRes.Quality x : s.qualities) if (x.label.equals(cur.label)) q = x;
        if (q == null) q = autoPick(s.qualities);
        if (q == null) { err(s.err != null ? s.err : Nv105T.t("yt152_e_fmt")); return; }
        startVod(q, startMs, true);
    }

    void playFile(File f) {
        if (released) return;
        isFile = true; live = false;
        speed = useSession ? Nv152YtSheet.sessionSpeed : 1f;
        try {
            ensureExo();
            androidx.media3.common.MediaItem$Builder b = new androidx.media3.common.MediaItem$Builder(); b.uri = Uri.fromFile(f);
            BaseMediaSource src = new androidx.media3.exoplayer.source.ProgressiveMediaSource$Factory(new Nv140PlHttp.Factory("NovarioN"), new DefaultExtractorsFactory()).createMediaSource(b.build());
            exo.setMediaSourcesInternal(Collections.singletonList(src), 0, 0L, false);
            exo.prepare();
            exo.setPlayWhenReady(true);
            pauseMusic();
        } catch (Throwable t) { Log.w(TAG, "file", t); err(Nv105T.t("yt152_e_file")); }
    }

    void ensureExo() {
        releaseMp();
        if (exo != null) return;
        exo = new androidx.media3.exoplayer.ExoPlayer$Builder(act.getApplicationContext()).build();
        exo.setVideoTextureView(tv);
        exo.setRepeatMode(loop ? 1 : 0);
        applySpeed();
        exo.addListener(new androidx.media3.common.Player$Listener() {
            @Override public void onPlaybackStateChanged(int s) { report(); if (s == 3) retries = 0; }
            @Override public void onIsPlayingChanged(boolean p) { report(); }
            @Override public void onVideoSizeChanged(VideoSize v) { try { if (cb != null && v.width > 0) cb.onSize(v.width, v.height, v.pixelWidthHeightRatio); } catch (Throwable ignored) {} }
            @Override public void onPlayerError(PlaybackException e) { onExoError(e); }
        });
    }

    void report() {
        if (cb == null || exo == null) return;
        int s = exo.getPlaybackState();
        int m = s == 2 ? 1 : s == 3 ? 2 : s == 4 ? 3 : 1;
        if (s == 1) return;
        try { cb.onState(m, exo.isPlaying()); } catch (Throwable ignored) {}
    }

    BaseMediaSource src(Nv140PlRes.Fmt f, String ua) {
        androidx.media3.common.MediaItem$Builder b = new androidx.media3.common.MediaItem$Builder();
        b.uri = Uri.parse(f.url);
        b.customCacheKey = videoId + "/" + f.itag;
        return new androidx.media3.exoplayer.source.ProgressiveMediaSource$Factory(new Nv140PlHttp.Factory(ua), new DefaultExtractorsFactory()).createMediaSource(b.build());
    }

    void startVod(Nv140PlRes.Quality q, long startMs, boolean play) {
        if (released || q == null) return;
        try {
            ensureExo();
            cur = q;
            BaseMediaSource ms = q.audio == null ? src(q.video, st.ua)
                    : new MergingMediaSource(new BaseMediaSource[]{src(q.video, st.ua), src(q.audio, st.ua)});
            exo.setMediaSourcesInternal(Collections.singletonList(ms), 0, Math.max(0, startMs), false);
            exo.prepare();
            exo.setPlayWhenReady(play);
            if (play) pauseMusic();
            if (cb != null) cb.onQuality(currentLabel());
        } catch (Throwable t) { Log.w(TAG, "startVod", t); err(Nv105T.t("yt152_e_vid")); }
    }

    void onExoError(PlaybackException e) {
        Log.w(TAG, "exo error " + (e == null ? "" : e.getErrorCodeName()), e);
        if (released) return;
        if (isFile) { err(Nv105T.t("yt152_e_file")); return; }
        final long pos = position();
        // 1st: re-resolve (expired/rejected URL); 2nd: next lower quality; then give up
        if (retries < 2 && videoId != null) {
            retries++;
            final int attempt = retries;
            if (cb != null) try { cb.onState(1, false); } catch (Throwable ignored) {}
            final String id = videoId;
            Nv140PlKit.bg(new Nv140PlKit.Job<Nv140PlRes.Streams>() { public Nv140PlRes.Streams run() { return Nv140PlRes.resolve(act, id, true); } },
                new Nv140PlKit.Done<Nv140PlRes.Streams>() { public void on(Nv140PlRes.Streams s) {
                    if (released) return;
                    if (s == null || !s.ok()) { err(s != null && s.err != null ? s.err : Nv105T.t("yt152_e_load")); return; }
                    st = s;
                    Nv140PlRes.Quality q = null;
                    if (cur != null) {
                        for (int i = 0; i < s.qualities.size(); i++) if (s.qualities.get(i).label.equals(cur.label)) {
                            q = s.qualities.get(attempt >= 2 && i + 1 < s.qualities.size() ? i + 1 : i);
                        }
                    }
                    if (q == null) q = autoPick(s.qualities);
                    startVod(q, pos, true);
                }});
            return;
        }
        err(Nv105T.t("yt152_e_retry"));
    }

    // ------------------------------------------------------------------ live (HLS via MediaPlayer)
    void startHls(final String url) {
        if (released) return;
        releaseExo();
        releaseMp();
        liveUrl = url;
        mpPrepared = false; mpWantPlay = true; mpParamsSet = false;
        try {
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build());
            Map<String, String> h = new HashMap<String, String>();
            if (st != null && st.ua != null) h.put("User-Agent", st.ua);
            mp.setDataSource(act.getApplicationContext(), Uri.parse(url), h);
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() { public void onPrepared(MediaPlayer m) {
                if (released || m != mp) return;
                mpPrepared = true;
                if (!live && hlsResumeMs > 0) { try { m.seekTo((int) hlsResumeMs); } catch (Throwable ignored) {} hlsResumeMs = 0; }
                if (loop) try { m.setLooping(true); } catch (Throwable ignored) {}
                try { m.setVolume(1f, 1f); } catch (Throwable ignored) {}   // 1.23 r3: never inherit a muted/ducked volume
                if (mpWantPlay) { m.start(); pauseMusic(); applySpeed(); }
                if (dvrMode) dvrTickAt = android.os.SystemClock.uptimeMillis();
                if (dvrMode) dvrOkAt = android.os.SystemClock.uptimeMillis();   // 1.23 r2
                if (live) diag("prepared");                                      // 1.23 r4
                mpState(2);
            }});
            mp.setOnInfoListener(new MediaPlayer.OnInfoListener() { public boolean onInfo(MediaPlayer m, int what, int extra) {
                if (what == MediaPlayer.MEDIA_INFO_BUFFERING_START) mpState(1);
                else if (what == MediaPlayer.MEDIA_INFO_BUFFERING_END || what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) mpState(2);
                return false;
            }});
            mp.setOnVideoSizeChangedListener(new MediaPlayer.OnVideoSizeChangedListener() { public void onVideoSizeChanged(MediaPlayer m, int w, int hh) {
                if (cb != null && w > 0) try { cb.onSize(w, hh, 1f); } catch (Throwable ignored) {}
            }});
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { public void onCompletion(MediaPlayer m) { mpState(3); }});
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() { public boolean onError(MediaPlayer m, int what, int extra) {
                Log.w(TAG, "mp error " + what + "/" + extra);
                if (released) return true;
                if (dvrMode && onDvrError()) return true;   // 1.23 r2: DVR errors never re-resolve the live (its URL is fine)
                if (retries < 2 && videoId != null) {
                    retries++;
                    final String id = videoId;
                    Nv140PlKit.bg(new Nv140PlKit.Job<Nv140PlRes.Streams>() { public Nv140PlRes.Streams run() { return Nv140PlRes.resolve(act, id, true); } },
                        new Nv140PlKit.Done<Nv140PlRes.Streams>() { public void on(Nv140PlRes.Streams s) {
                            if (released) return;
                            if (s == null || !s.ok()) { err(s != null && s.err != null ? s.err : Nv105T.t("yt152_e_live2")); return; }
                            if (!live) hlsResumeMs = 0;
                            playStreams(s, 0);
                        }});
                } else err(Nv105T.t("yt152_e_live3"));
                return true;
            }});
            attachMpSurface();
            mp.prepareAsync();
            mpState(1);
            if (cb != null) cb.onQuality(liveLabel);
        } catch (Throwable t) { Log.w(TAG, "hls", t); err(Nv105T.t("yt152_e_live")); }
    }

    void attachMpSurface() {
        try {
            SurfaceTexture stx = tv.getSurfaceTexture();
            if (stx != null && mp != null) {
                if (mpSurface != null) mpSurface.release();
                mpSurface = new Surface(stx);
                mp.setSurface(mpSurface);
            }
        } catch (Throwable t) { Log.w(TAG, "surface", t); }
    }

    /** Called by the view when the TextureView's surface becomes available (MediaPlayer needs it explicitly). */
    void onSurfaceAvailable() { if (mp != null) attachMpSurface(); }

    /**
     * PiP restore: the player view moved back from the activity PiP host into a dialog window,
     * so the TextureView surface was recreated at a new size. Re-attach explicitly — ExoPlayer
     * re-registers its SurfaceTextureListener and pushes a fresh Surface + size; MediaPlayer
     * gets a fresh Surface (if the texture is not available yet, onSurfaceAvailable attaches).
     */
    void rebindSurface() {
        if (released) return;
        try { if (exo != null) exo.setVideoTextureView(tv); } catch (Throwable t) { Log.w(TAG, "rebind exo", t); }
        if (mp != null) attachMpSurface();
    }
    void onSurfaceDestroyed() {
        if (mp != null) try { mp.setSurface(null); } catch (Throwable ignored) {}
        if (mpSurface != null) try { mpSurface.release(); } catch (Throwable ignored) {}
        mpSurface = null;
    }

    void mpState(int s) { mpState = s; if (cb != null) try { cb.onState(s, isPlaying()); } catch (Throwable ignored) {} }

    // ------------------------------------------------------------------ transport
    boolean isPlaying() {
        try {
            if (exo != null) return exo.isPlaying();
            if (mp != null && mpPrepared) return mp.isPlaying();
        } catch (Throwable ignored) {}
        return false;
    }
    boolean wantsPlay() {
        if (exo != null) return exo.getPlayWhenReady();
        if (mp != null) return mpWantPlay;
        return false;
    }
    void play() {
        try {
            if (exo != null) {
                if (exo.getPlaybackState() == 4) exo.seekTo(0L);
                if (exo.getPlaybackState() == 1 && st != null) { retries = 0; playStreams(st, position()); return; }
                exo.setPlayWhenReady(true); pauseMusic();
            } else if (mp != null) { mpWantPlay = true; if (mpPrepared) { mp.start(); pauseMusic(); applySpeed(); mpState(2); } }
        } catch (Throwable t) { Log.w(TAG, "play", t); }
    }
    void pause() {
        try {
            if (exo != null) exo.setPlayWhenReady(false);
            else if (mp != null) { mpWantPlay = false; if (mpPrepared && mp.isPlaying()) mp.pause(); mpState(2); }
        } catch (Throwable t) { Log.w(TAG, "pause", t); }
    }
    void toggle() { if (wantsPlay() && (exo == null || exo.getPlaybackState() != 4)) pause(); else play(); }
    void seekTo(long ms) {
        try {
            if (live) return;
            if (mp != null && mpPrepared) { mp.seekTo((int) Math.max(0, ms)); return; }
            if (exo != null) { long d = duration(); if (d > 0) ms = Math.min(ms, d - 500); exo.seekTo(Math.max(0, ms)); }
        } catch (Throwable t) { Log.w(TAG, "seek", t); }
    }
    long position() { try { if (exo != null) return exo.getCurrentPosition(); if (mp != null && mpPrepared) return mp.getCurrentPosition(); } catch (Throwable ignored) {} return 0; }
    long duration() {
        try {
            if (exo != null) { long d = exo.getDuration(); if (d > 0 && d < Long.MAX_VALUE / 2) return d; }
            if (mp != null && mpPrepared && !live) { int d = mp.getDuration(); if (d > 0) return d; }
            if (st != null && st.durationMs > 0 && !live) return st.durationMs;
        } catch (Throwable ignored) {}
        return 0;
    }
    long buffered() { try { if (exo != null) return exo.getBufferedPosition(); } catch (Throwable ignored) {} return 0; }
    void setLoop(boolean l) { loop = l; try { if (exo != null) exo.setRepeatMode(l ? 1 : 0); if (mp != null) mp.setLooping(l); } catch (Throwable ignored) {} }

    void err(String m) { if (cb != null) try { cb.onError(m); } catch (Throwable ignored) {} }

    // ------------------------------------------------------------------ 1.23 vc23 (yt): speed (C4) + live DVR (C5)
    /** Applies the current speed, pitch unchanged. MediaPlayer only while playing (setting it on a paused player starts it). */
    boolean applySpeed() {
        try {
            if (exo != null) { exo.setPlaybackParameters(new PlaybackParameters(speed, 1f)); return true; }
            if (mp != null && mpPrepared) {
                if (!mp.isPlaying()) return true;                       // re-applied on start()
                // 1.23 r3: a fresh MediaPlayer already plays at 1x / pitch 1 -> PlaybackParams (NuPlayer time-stretch audio path)
                // is only touched once a different speed is really wanted
                if (!mpParamsSet && Math.abs(speed - 1f) < 0.001f) return true;
                mpParamsSet = true;
                android.media.PlaybackParams pp = mp.getPlaybackParams();
                pp.setSpeed(speed); pp.setPitch(1f);
                mp.setPlaybackParams(pp);
                return true;
            }
            return true;
        } catch (Throwable t) { Log.w(TAG, "speed " + speed, t); return false; }
    }

    /** 0 = applied, 1 = refused by the live rule (>1x at the live edge / no DVR), 2 = the player refused. */
    int requestSpeed(float s) {
        s = Nv152YtPure.snapSpeed(s);
        if (live) {
            boolean d = dvrReady();
            if (Nv152YtPure.liveSpeedCheck(s, true, d, dvrMode ? behindMs() : 0, d ? dvr.segMs : 5000) != 0) return 1;
            if (s < 0.999f && d && !dvrMode) { speed = s; startDvr(edgeSq()); return 0; }   // slower than live -> it falls behind: DVR path
        }
        float old = speed;
        speed = s;
        if (!applySpeed()) { speed = old; applySpeed(); return 2; }
        return 0;
    }

    boolean dvrReady() { return live && dvr != null && dvr.ok; }

    long dvrOkAt;

    /**
     * 1.23 r2 (phone test 6): MediaPlayer error while playing behind live. 1st: the same point again with ONE variant instead of the
     * adaptive master (the master path is the one that failed on Nova's phone); 2nd: the same point once more; then this live is
     * marked "no usable DVR" (bar hidden, clear message) and the normal live URL plays again. A DVR that played for > 20 s gets its
     * retries back. Returns true when handled.
     */
    boolean onDvrError() {
        if (!dvrReady()) { dvrMode = false; Nv152YtDvr.close(dvrSess); dvrSess = null; return false; }
        long now = android.os.SystemClock.uptimeMillis();
        if (dvrOkAt > 0 && now - dvrOkAt > 20000) dvrRetries = 0;
        dvrOkAt = 0;
        long sq = curSq();
        if (dvrRetries == 0 && liveVarUrl == null && dvrForceVar < 0 && dvr.masterText != null) {
            dvrRetries++;
            dvrForceVar = Nv152YtPure.pickVariant(dvr.masterText, autoLiveHeight());
            Log.w(TAG, "dvr: master failed -> single variant " + dvrForceVar);
            startDvr(sq);
            return true;
        }
        if (dvrRetries < 2) { dvrRetries++; startDvr(sq); return true; }
        dvrUnavailable(true);
        return true;
    }

    /** No usable DVR for this live: hide the bar, tell the user, play the normal live URL (speed back to 1x). */
    void dvrUnavailable(boolean wasPlayingBehind) {
        if (videoId != null) DVR_FAILED.add(videoId);
        if (dvr != null) dvr.ok = false;
        dvrState = 2;
        boolean was = dvrMode;
        Nv152YtDvr.close(dvrSess); dvrSess = null; dvrMode = false; dvrRetries = 0;
        if (wasPlayingBehind || was) {
            Nv140PlKit.toast(Nv153Yt.t("yt153_dvr_failed"));
            speed = 1f;
            if (st != null) startHls(edgeUrl());
        }
    }

    /** Height cap used for the single-variant DVR fallback (same rule as VOD Otomatis: 480p on metered data, else 720p/1080p). */
    int autoLiveHeight() {
        int cap = 1080;
        try {
            ConnectivityManager cm = (ConnectivityManager) act.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null && cm.isActiveNetworkMetered()) cap = 480;
            android.util.DisplayMetrics dm = act.getResources().getDisplayMetrics();
            if (Math.max(dm.widthPixels, dm.heightPixels) < 1600) cap = Math.min(cap, 720);
        } catch (Throwable ignored) {}
        return cap;
    }

    void discoverDvr() {
        if (st == null || st.hls == null) return;
        // 1.23 r2: YouTube says the live has no DVR, or the DVR path already failed for this video on this phone -> no bar
        if (st.dvrFlag == 0 || videoId != null && DVR_FAILED.contains(videoId)) { dvrState = 2; return; }
        dvrState = 0;
        final int g = ++dvrGen;
        final String m = st.hls, ua = st.ua;
        Nv140PlKit.bg(new Nv140PlKit.Job<Nv152YtDvr.Info>() { public Nv152YtDvr.Info run() { return Nv152YtDvr.discover(m, ua); } },
            new Nv140PlKit.Done<Nv152YtDvr.Info>() { public void on(Nv152YtDvr.Info in) {
                if (g == dvrGen && !released && live) { dvr = in; dvrState = in != null && in.ok ? 1 : 2; }
            } });
    }

    long edgeSq() { return Math.max(dvr.oldestNow(), dvr.headNow() - 3); }

    /** Absolute position on the sq timeline (ms). At the real live URL = the live edge. */
    long livePosMs() {
        if (!dvrReady()) return 0;
        if (!dvrMode) return dvr.headMs();
        long p = -1;
        try {
            if (mp != null && mpPrepared) {
                long x = mp.getCurrentPosition();
                if (x > 0 && x <= (dvr.headNow() - dvrStartSq + 25) * dvr.segMs) p = x;   // sane = relative to our first segment
            }
        } catch (Throwable ignored) {}
        if (p < 0) p = dvrPlayed;
        return dvrStartSq * dvr.segMs + p;
    }

    long behindMs() { return dvrReady() && dvrMode ? Math.max(0, dvr.headMs() - livePosMs()) : 0; }

    long curSq() { return dvrReady() ? Nv152YtPure.sqForPos(livePosMs(), dvr.segMs, dvr.oldestNow(), dvr.headNow()) : 0; }

    /** Restart the platform player at sq through the loopback DVR playlist. */
    void startDvr(long sq) {
        if (!dvrReady() || released) return;
        Nv152YtDvr.Session old = dvrSess;
        Nv152YtDvr.Session s = Nv152YtDvr.open(dvr, sq, liveVarUrl, dvrForceVar);
        if (s == null) { dvrUnavailable(dvrMode); return; }   // 1.23 r2: loopback server could not start
        dvrSess = s;
        Nv152YtDvr.close(old);
        dvrMode = true; dvrStartSq = sq; dvrPlayed = 0; dvrTickAt = android.os.SystemClock.uptimeMillis();
        dvrAudioMs = 0; dvrAudioNext = Nv154LivePure.CHECK_AFTER_MS; dvrAudioMiss = 0; dvrAudioDone = false;   // 1.23 r3
        startHls(Nv152YtDvr.url(s));
    }

    /** Seek on the DVR bar (absolute ms). Near the edge = back to live. */
    void dvrSeek(long posMs) {
        if (!dvrReady()) return;
        long head = dvr.headNow();
        long sq = Nv152YtPure.sqForPos(posMs, dvr.segMs, dvr.oldestNow(), head);
        if (sq >= head - 3) { if (dvrMode || Math.abs(speed - 1f) > 0.001f) goLive(); return; }
        startDvr(sq);
    }

    /** "Kembali ke LIVE": the proven live URL at 1x (slower speeds stay on the DVR path at the edge). */
    void goLive() {
        if (!live || st == null) return;
        if (speed < 0.999f && dvrReady()) { startDvr(edgeSq()); return; }
        if (speed > 1.0001f) speed = 1f;
        Nv152YtDvr.close(dvrSess); dvrSess = null; dvrMode = false; dvrRetries = 0;
        startHls(edgeUrl());
    }

    /**
     * 1.23 r4 (live): URL for normal (non-DVR) HLS playback. Otomatis = YouTube's master. A chosen quality = that variant; when the
     * master keeps the sound in a separate AUDIO rendition (VISIONOS live: video-only variants) the bare variant would be SILENT, so
     * a one-variant master (variant + its audio rendition, absolute source URLs) is served from the loopback server instead.
     */
    String edgeUrl() {
        if (st == null) return null;
        if (liveVarUrl == null) return st.hls;
        if (liveVariants != null) for (Nv140PlRes.Variant v : liveVariants) {
            if (!liveVarUrl.equals(v.url) || v.single == null) continue;
            String u = Nv152YtDvr.fixedUrl(v.single);
            Nv155Live.log("edge quality " + v.label + " sepAudio=true url=" + (u != null ? "loopback" : "master(fallback)"));
            return u != null ? u : st.hls;                  // never the silent bare variant
        }
        return liveVarUrl;
    }

    /** Called every 500 ms by the view. Returns 1 when the speed went back to Normal at the live edge. */
    int tickLive() {
        if (!live) return 0;
        long now = android.os.SystemClock.uptimeMillis();
        if (dvrMode && isPlaying() && dvrTickAt > 0) dvrPlayed += (long) ((now - dvrTickAt) * speed);
        dvrTickAt = now;
        if (!dvrReady() || !dvrMode) return 0;
        if (dvrSess != null) {
            dvrSess.playSq = dvrStartSq + Math.max(0, (livePosMs() - dvrStartSq * dvr.segMs) / Math.max(1, dvr.segMs));
            dvrSess.playing = isPlaying(); dvrSess.speed = speed;           // 1.23 r3: drives the time-shifted live playlist
        }
        if (audioWatch()) return 0;                                         // 1.23 r3: restarted / back to live
        if (speed > 1.0001f && Nv152YtPure.atEdge(behindMs(), dvr.segMs)) { speed = 1f; applySpeed(); return 1; }
        return 0;
    }


    /**
     * 1.23 r3 (item 1): while playing behind live, check that the platform player really runs an audio decoder (MediaPlayer
     * metrics). No audio twice in a row -> 1st time restart the same point on ONE variant (no adaptive switching); if that is
     * silent too -> clear message + normal live (bar hidden for this live). Unknown metrics never act. Returns true when it acted.
     */
    boolean audioWatch() {
        if (dvrAudioDone || mp == null || !mpPrepared || !isPlaying()) return false;
        dvrAudioMs += 500;                                                  // tickLive runs every 500 ms
        if (dvrAudioMs < dvrAudioNext) return false;
        dvrAudioNext = dvrAudioMs + 2000;
        int ms = Nv154Live.audioState(mp);
        Nv152YtDvr.Session ses = dvrSess;
        // 1.23 r4: separate-audio session whose audio playlist the player never fetched = no sound, even when metrics are missing
        int as = Nv155LivePure.combined(ms, ses != null && ses.expectsAudio(), ses != null ? ses.audioReqs : 0);
        diag("watch " + dvrAudioMs + "ms state=" + as);
        int r = Nv154LivePure.watch(dvrAudioMs, as, dvrAudioMiss, dvrNoAudio);
        if (as == 0) dvrAudioMiss++; else dvrAudioMiss = 0;
        if (r == Nv154LivePure.W_OK) { dvrAudioDone = true; return false; }
        if (r == Nv154LivePure.W_RETRY && dvr != null && dvr.masterText != null && liveVarUrl == null && dvrForceVar < 0) {
            dvrNoAudio++;
            dvrForceVar = Nv152YtPure.pickVariant(dvr.masterText, autoLiveHeight());
            Log.w(TAG, "dvr: no audio -> single variant " + dvrForceVar);
            startDvr(curSq());
            return true;
        }
        if (r == Nv154LivePure.W_RETRY || r == Nv154LivePure.W_GIVEUP) {
            dvrNoAudio++;
            Log.w(TAG, "dvr: no audio -> back to live");
            if (videoId != null) DVR_FAILED.add(videoId);
            if (dvr != null) dvr.ok = false;
            dvrState = 2;
            Nv152YtDvr.close(dvrSess); dvrSess = null; dvrMode = false; dvrRetries = 0;
            Nv140PlKit.toast(Nv154Live.t("live154_noaudio"));
            speed = 1f;
            if (st != null) startHls(edgeUrl());
            return true;
        }
        return false;
    }

    /** 1.23 r4: one logcat line (tag Nv155Live) with engine / variant / audio info of the live player. */
    void diag(String what) {
        try {
            Nv152YtDvr.Session s = dvrMode ? dvrSess : null;
            boolean sep = dvr != null && dvr.sepAudio;
            Nv155Live.log(what + " " + Nv155LivePure.diag(st != null ? st.client : "?", sep, s != null ? s.variant : -2,
                    s != null ? s.audioGroup() : (liveVarUrl == null ? "master" : "chosen"), s != null ? s.masterReqs : -1,
                    s != null ? s.videoReqs : -1, s != null ? s.audioReqs : -1, Nv154Live.audioState(mp), Nv155Live.audioTracks(mp))
                    + " dvr=" + dvrMode + " speed=" + speed);
        } catch (Throwable ignored) {}
    }

    void releaseExo() {
        if (exo != null) { try { exo.release(); } catch (Throwable t) { Log.w(TAG, "rel exo", t); } exo = null; hookTexture(); }
    }

    /** Our own SurfaceTexture listener (media3 swaps in its own while an ExoPlayer is attached; MediaPlayer needs ours). */
    void hookTexture() {
        try {
            tv.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
                public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int h) { onSurfaceAvailable(); }
                public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) {}
                public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { onSurfaceDestroyed(); return true; }
                public void onSurfaceTextureUpdated(SurfaceTexture s) {}
            });
        } catch (Throwable t) { Log.w(TAG, "hook", t); }
    }
    void releaseMp() {
        if (mp != null) { MediaPlayer m = mp; mp = null; try { m.reset(); } catch (Throwable ignored) {} try { m.release(); } catch (Throwable ignored) {} }
        mpPrepared = false;
    }

    /** Stops and frees everything (idempotent). */
    void release() {
        if (released) return;
        released = true;
        releaseExo(); releaseMp(); onSurfaceDestroyed();
        Nv152YtDvr.close(dvrSess); dvrSess = null; dvrGen++;
        try { if (lc != null) act.getApplication().unregisterActivityLifecycleCallbacks(lc); } catch (Throwable ignored) {}
        cb = null;
    }
}
