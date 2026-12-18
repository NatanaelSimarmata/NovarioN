package com.novarion.app.nv;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.widget.Toast;
import androidx.compose.material3.ColorScheme;
import androidx.compose.runtime.MutableState;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.video.VideoMode;
import com.metrolist.music.video.VideoModeController;
import com.metrolist.music.video.VideoUiState;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.12 vc49 (worker pfx).
 *
 * Task 1 — "Video" in the pill Audio | ◉ Piringan | Video did not play (1.11, vinyl always on):
 *   the native pill (vinyl overlay) used the last captured VideoModeController even when the original Thumbnail —
 *   owner of the controller and of the video surface — was not composed (e.g. the original player was left on its
 *   inline lyrics: PlayerKt shows InlineLyricsView instead of Thumbnail). The tap then went to a dead controller whose
 *   stale state said VIDEO -> the overlay stepped aside and nothing played. Now: only a live controller is used
 *   (Nv147Pt.live), the inline-lyrics state is captured (smali hook lyr) and switched off for a Video tap, the tap is
 *   retried until the new controller exists, and a watchdog reverts to Piringan with a short message if no video comes.
 *
 * Task 2 — imported songs: player background never transparent (bg), covers fetched + stored in song.thumbnailUrl
 *   (filler), the mini player / player background use the fetched cover at once (md / thumb), mini player text
 *   without marquee ghosts (mq).
 */
public final class Nv149Pfx {
    private Nv149Pfx() {}

    static final String TAG = "Nv149Pfx";
    static final Handler MAIN = new Handler(Looper.getMainLooper());

    static {
        Nv105T.p("pfx149_novideo", "This song's video can't be played right now", "Video lagu ini tidak bisa diputar sekarang",
                "La vidéo de ce titre ne peut pas être lue pour le moment", "A dal videója most nem játszható le",
                "この曲の動画は今は再生できません", "目前無法播放這首歌的影片");
    }

    // ================================================================== task 1: inline-lyrics state of the original player
    static volatile WeakReference<MutableState> LYR = new WeakReference<MutableState>(null);

    /** smali hook, PlayerKt.BottomSheetPlayer right after the rememberSaveable inline-lyrics state (v41). */
    public static void lyr(Object s) {
        try { if (s instanceof MutableState && LYR.get() != s) LYR = new WeakReference<MutableState>((MutableState) s); } catch (Throwable ignored) {}
    }

    static boolean lyricsOn() {
        try { MutableState s = LYR.get(); return s != null && Boolean.TRUE.equals(s.getValue()); } catch (Throwable t) { return false; }
    }

    /** Main thread, outside composition (tap handler / Handler). */
    static void lyricsOff() {
        try { MutableState s = LYR.get(); if (s != null && Boolean.TRUE.equals(s.getValue())) { s.setValue(Boolean.FALSE); Log.i(TAG, "inline lyrics off for video"); } }
        catch (Throwable t) { Log.w(TAG, "lyricsOff", t); }
    }

    // ================================================================== task 1: Video tap + watchdog
    static volatile long pendAt;   // uptime of the pending Video tap; 0 = none

    /** A Video tap is being processed (overlay stays aside, pill shows Video). */
    public static boolean pending() {
        long p = pendAt;
        return p != 0 && SystemClock.uptimeMillis() - p < Nv149PfxPure.V_MAX;
    }

    static void cancel() { pendAt = 0; }

    /** Video tap (main thread). composeOnSelect = the original pill's own onSelect (Compose tap) or null (native pill). */
    static void askVideo(Function1 composeOnSelect) {
        final long my = SystemClock.uptimeMillis();
        pendAt = my;
        boolean lyr = lyricsOn();
        if (lyr) lyricsOff();
        VideoModeController c = Nv147Pt.live();
        Log.i(TAG, "video tap: live=" + (c != null) + " lyrics=" + lyr + " compose=" + (composeOnSelect != null));
        if (c != null && !lyr) {
            Function1 f = composeOnSelect != null ? composeOnSelect : Nv147Pt.onSelectFor(c);
            if (f != null) { f.invoke(Integer.valueOf(Nv147PtPure.ORIG_VIDEO)); watch(my); return; }
        }
        retry(my, 0);
    }

    /** Wait (max ~2.5 s) for the original Thumbnail to compose a live controller, then select VIDEO on it. */
    static void retry(final long my, final int n) {
        MAIN.postDelayed(new Runnable() {
            public void run() {
                if (pendAt != my) return;
                try {
                    if (lyricsOn()) lyricsOff();
                    VideoModeController c = Nv147Pt.live();
                    Function1 f = c == null ? null : Nv147Pt.onSelectFor(c);
                    if (f != null) {
                        f.invoke(Integer.valueOf(Nv147PtPure.ORIG_VIDEO));
                        Log.i(TAG, "video selected after " + (n + 1) + " tries");
                        Nv147Pt.refresh(); Nv145Pl.kick();
                        watch(my);
                        return;
                    }
                } catch (Throwable t) { Log.w(TAG, "retry", t); }
                if (n < 24) retry(my, n + 1); else fail(my, "no live controller");
            }
        }, 100);
    }

    static void watch(final long my) {
        MAIN.postDelayed(new Runnable() {
            public void run() {
                if (pendAt != my) return;
                int r;
                VideoUiState u = Nv147Pt.ui();
                long dt = SystemClock.uptimeMillis() - my;
                try {
                    r = u == null ? (dt < 2500 ? Nv149PfxPure.V_WAIT : Nv149PfxPure.V_FAIL)
                            : Nv149PfxPure.watch(dt, u.mode == VideoMode.VIDEO, u.showing, u.loading, u.pillVisible);
                } catch (Throwable t) { r = Nv149PfxPure.V_FAIL; }
                if (r == Nv149PfxPure.V_WAIT) { watch(my); return; }
                if (r == Nv149PfxPure.V_OK) { pendAt = 0; Log.i(TAG, "video showing after " + dt + " ms"); Nv147Pt.refresh(); Nv145Pl.kick(); return; }
                fail(my, u == null ? "no state" : ("mode=" + u.mode + " loading=" + u.loading + " eligible=" + u.pillVisible));
            }
        }, 300);
    }

    /** No video: back to Piringan (controller to AUDIO when it is still on VIDEO) + short message. */
    static void fail(long my, String why) {
        if (pendAt != my) return;
        pendAt = 0;
        Log.w(TAG, "video failed: " + why);
        try {
            if (Nv147Pt.videoModeReal()) {
                VideoModeController c = Nv147Pt.live();
                Function1 f = c == null ? null : Nv147Pt.onSelectFor(c);
                if (f != null) f.invoke(Integer.valueOf(Nv147PtPure.ORIG_AUDIO));
            }
        } catch (Throwable t) { Log.w(TAG, "fail revert", t); }
        try { Context c = NvCtx.ctx(); if (c != null) Toast.makeText(c, Nv105T.t("pfx149_novideo"), Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
        Nv147Pt.refresh();
        Nv145Pl.kick();
    }

    // ================================================================== task 2a: background never transparent
    /** smali hook: player sheet background colour (Compose Color long) — PlayerCoverBackground + plain background. */
    public static long bg(long color) {
        try {
            int a = Nv105Theme.argb(color);
            if ((a >>> 24) >= 0xF0) return color;
            ColorScheme cs = Nv111.cs();
            int b = cs == null ? 0 : Nv105Theme.argb(cs.background);
            int i = cs == null ? 0 : Nv105Theme.argb(cs.inverseOnSurface);
            return Nv105Theme.c(Nv149PfxPure.bg(a, b, i));
        } catch (Throwable t) { return color; }
    }

    // ================================================================== task 2b: covers for songs without thumbnail
    /** id -> cover found this session (also used before the DB row is re-read by the screens). */
    static final ConcurrentHashMap<String, String> THUMB = new ConcurrentHashMap<String, String>();
    static final Set<String> TRIED = java.util.Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());
    static volatile boolean running;
    static volatile long lastRun;

    /** Called from Nv145Pl.sheets (often): starts the filler at most every 90 s. */
    static void tick() {
        long now = SystemClock.uptimeMillis();
        if (running || (lastRun != 0 && now - lastRun < 90000)) return;
        lastRun = now;
        fill(null);
    }

    /** smali hook, MiniPlayerKt.NewMiniPlayerCover head: song without thumbnail -> copy with the fetched cover. */
    public static Object md(Object o) {
        try {
            if (!(o instanceof MediaMetadata)) return o;
            MediaMetadata m = (MediaMetadata) o;
            if (!Nv149PfxPure.noThumb(m.thumbnailUrl) || m.id == null) return o;
            String u = THUMB.get(m.id);
            if (u == null) { want(m.id); return o; }
            return new MediaMetadata(m.id, m.title, m.artists, m.duration, u, m.album, m.setVideoId, m.musicVideoType, m.explicit,
                    m.libraryAddToken, m.libraryRemoveToken, m.suggestedBy, m.isEpisode, m.uploadEntityId);
        } catch (Throwable t) { return o; }
    }

    /** smali hook, player background (PlayerKt Lambda7): thumbnailUrl of the playing song, fetched cover when missing. */
    public static String thumb(Object o) {
        try {
            if (!(o instanceof MediaMetadata)) return null;
            MediaMetadata m = (MediaMetadata) o;
            if (!Nv149PfxPure.noThumb(m.thumbnailUrl) || m.id == null) return m.thumbnailUrl;
            String u = THUMB.get(m.id);
            if (u == null) want(m.id);
            return u != null ? u : m.thumbnailUrl;
        } catch (Throwable t) { return null; }
    }

    static void want(String id) {
        if (id == null || id.length() == 0 || !TRIED.add(id)) return;
        fill(id);
    }

    /** Background: songs whose thumbnailUrl is empty get a cover (search match / YouTube frame), written to song.db. */
    static void fill(final String only) {
        if (only == null) running = true;
        new Thread(new Runnable() {
            public void run() {
                int done = 0, n = 0;
                try {
                    String sql = "SELECT s.id, s.title, (SELECT a.name FROM song_artist_map m JOIN artist a ON a.id = m.artistId "
                            + "WHERE m.songId = s.id ORDER BY m.position LIMIT 1) FROM song s WHERE (s.thumbnailUrl IS NULL OR s.thumbnailUrl = '') "
                            + "AND IFNULL(s.isLocal, 0) = 0 AND s.id <> ''";
                    List<String[]> rows = only != null ? Nv120.q(sql + " AND s.id = ?", only) : Nv120.q(sql + " LIMIT 400");
                    for (String[] r : rows) {
                        if (r == null || r[0] == null) continue;
                        if (only == null) { if (n >= 40) break; if (!TRIED.add(r[0])) continue; n++; }   // max 40 new songs per run
                        String u = cover(r[0], r[1], r[2]);
                        if (u == null) continue;
                        THUMB.put(r[0], u);
                        if (Nv120.w1("UPDATE song SET thumbnailUrl = ? WHERE id = ? AND (thumbnailUrl IS NULL OR thumbnailUrl = '')", u, r[0])) done++;
                        if (only == null) { try { Thread.sleep(350); } catch (InterruptedException e) { break; } }
                    }
                } catch (Throwable t) { Log.w(TAG, "fill", t); }
                finally { if (only == null) running = false; }
                if (done > 0) {
                    Log.i(TAG, "covers stored: " + done);
                    MAIN.post(new Runnable() { public void run() { try { Nv145Pl.kick(); } catch (Throwable ignored) {} } });
                }
            }
        }, "nv149-cover").start();
    }

    /** Background thread. */
    static String cover(String id, String title, String artist) {
        NvYtm.Item it = null;
        try { if (title != null && title.trim().length() > 0) it = Nv116.match(title, artist); } catch (Throwable t) { Log.w(TAG, "match " + id, t); }
        return it == null ? Nv149PfxPure.pick(id, title, artist, null, null, null, null)
                : Nv149PfxPure.pick(id, title, artist, it.id, it.title, it.artistName != null ? it.artistName : it.subtitle, it.thumb);
    }

    // ================================================================== task 2c: mini player text
    /** smali hook, MiniPlayerKt.NewMiniPlayerSongInfo: replaces Modifier.basicMarquee(...) — plain one-line text (clipped),
     *  no scrolling copies overlapping the title / artist. Same signature as the original call. */
    public static androidx.compose.ui.Modifier mq(androidx.compose.ui.Modifier m, int a, int b, float c, int mask) { return m; }
}
