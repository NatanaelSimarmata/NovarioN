package com.novarion.app.nv;

import android.util.Log;
import androidx.media3.common.MediaItem;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.MusicService;
import com.metrolist.music.playback.PlayerConnection;
import com.metrolist.music.playback.queues.ListQueue;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.12 vc49 worker "rc" (task 9b): background music of the Recap story.
 *  - plays the user's Top 1 song of the year, then Top 2, Top 3 … (same local stats as the Recap: SUM(event.playTime) this year)
 *    through the app's OWN player (PlayerConnection.playQueueSafely(ListQueue), like Nv120.playAll / AI play) — no second player.
 *  - 258 (Nova 19:38): every Recap song starts at its Top Part (Nv121Lrc.topPartMs, the same
 *    detection as the player ★ Top Part button), not from 0:00. Top 1 via the queue start
 *    position; later songs via a media-item-transition listener + a 2 s catch-up tick (the
 *    crossfade player swap can move playback to another player instance). Stored synced
 *    lyrics are read in load() (background); songs without them are fetched one by one in
 *    rank order on a background thread while earlier songs play (timed-lyrics walk only,
 *    no AI step, same 7-day recentlyTried gate as the lyrics upgrade). No Top Part found
 *    -> honest fallback: that song simply starts from the beginning, as before.
 *  - on close: stops the Recap music and restores what was playing before (queue items, song index, position, play/pause,
 *    repeat, shuffle, Metrolist's queue object + title) — only while the Recap music is still what plays.
 *  - skipped while a Dengar Bersama room is active (would be broadcast to the room).
 * All public entry points: main thread (load: background thread).
 */
public final class Nv149RcMusic {
    private Nv149RcMusic() {}

    static final String TAG = NvCtx.TAG;

    static final class Snap {
        final List<MediaItem> items = new ArrayList<MediaItem>();
        int idx; long pos; boolean pwr; int repeat; boolean shuffle;
        Object queue; String title; boolean haveQueue;
    }

    static Snap snap;
    static Object ourQueue;
    static final List<String> ourIds = new ArrayList<String>();
    static boolean active;
    static int gen;

    // ---- 258 Top Part state (main thread, except the fetch thread reads its own slot)
    /** Per Recap song: >=0 Top Part ms, -1 none (start from beginning), -2 not known yet. */
    static long[] topMs;
    /** Per Recap song: Top Part already applied/decided for this play-through. */
    static boolean[] topApplied;
    static List<MediaMetadata> ourTop;
    static int lastIdx = -1;
    static androidx.media3.exoplayer.ExoPlayer listenerOn;
    /** load() -> start() hand-off (same songs, rank order), consumed by start(). */
    static List<Long> loadedTop;
    static List<String> loadedTopIds;
    /** Late Top Part (fetch finished after the song started) only jumps while still in the intro. */
    static final long LATE_APPLY_MAX_MS = 20000L;

    static int durSec(MediaMetadata m) {
        int d = m == null ? 0 : m.duration;
        if (d <= 0 && m != null) {
            try {
                String[] meta = Nv121Lrc.songMeta(m.id);
                if (meta != null) d = Integer.parseInt(meta[2]);
            } catch (Throwable ignored) {}
        }
        return d;
    }

    /** Off the main thread: MediaMetadata of the Top songs (ids in rank order), via the app database. */
    static List<MediaMetadata> load(List<String> ids) {
        List<MediaMetadata> out = new ArrayList<MediaMetadata>();
        if (ids == null) return out;
        for (String id : ids) {
            if (id == null) continue;
            try { MediaMetadata m = Nv120.md(id); if (m != null) out.add(m); } catch (Throwable ignored) {}
        }
        // 258: Top Part of every song from the stored synced lyrics (DB reads stay off
        // the main thread); -2 slots are fetched later, in start()'s background thread.
        try {
            List<Long> tops = new ArrayList<Long>();
            List<String> topIds = new ArrayList<String>();
            for (MediaMetadata m : out) {
                topIds.add(m.id);
                tops.add(Long.valueOf(Nv121Lrc.topPartStored(m.id, durSec(m))));
            }
            loadedTop = tops; loadedTopIds = topIds;
        } catch (Throwable t) { Log.w(TAG, "258 rc top load", t); loadedTop = null; loadedTopIds = null; }
        return out;
    }

    static boolean inRoom() { try { return Nv113.roomCode() != null; } catch (Throwable t) { return false; } }

    /** Main thread. Starts Top 1 → Top N, each at its Top Part when one is known. */
    static void start(List<MediaMetadata> top, String title) {
        if (active || top == null || top.isEmpty()) return;
        if (inRoom()) { Log.i(TAG, "149 rc: Dengar Bersama active, no Recap music"); return; }
        try {
            PlayerConnection pc = Nv120.pc();
            if (pc == null) return;
            MusicService svc = pc.service;
            Snap s = new Snap();
            androidx.media3.exoplayer.ExoPlayer pl = pc.getPlayerOrNull();
            if (pl != null) {
                int n = pl.getMediaItemCount();
                for (int i = 0; i < n; i++) { try { s.items.add(pl.getMediaItemAt(i)); } catch (Throwable ignored) {} }
                s.idx = Math.max(0, pl.getCurrentMediaItemIndex());
                s.pos = Math.max(0L, pl.getCurrentPosition());
                s.pwr = pl.getPlayWhenReady();
                s.repeat = pl.getRepeatMode();
                s.shuffle = pl.getShuffleModeEnabled();
                try { pl.setShuffleModeEnabled(false); } catch (Throwable ignored) {}
                try { pl.setRepeatMode(0); } catch (Throwable ignored) {}   // Player.REPEAT_MODE_OFF: Top 1 ends -> Top 2
            }
            if (svc != null) { s.queue = svc.currentQueue; s.title = svc.queueTitle; s.haveQueue = true; }
            List<MediaItem> items = Nv120.items(top);
            if (items.isEmpty()) return;
            // 258: Top Part per song (from load()'s stored-lyrics pass when it matches)
            topMs = new long[top.size()];
            topApplied = new boolean[top.size()];
            boolean stashOk = loadedTop != null && loadedTopIds != null
                    && loadedTop.size() == top.size() && loadedTopIds.size() == top.size();
            if (stashOk) for (int i = 0; i < top.size(); i++)
                if (!top.get(i).id.equals(loadedTopIds.get(i))) { stashOk = false; break; }
            for (int i = 0; i < top.size(); i++)
                topMs[i] = stashOk ? loadedTop.get(i).longValue() : -2L;
            loadedTop = null; loadedTopIds = null;
            long startPos = topMs[0] > 0 ? topMs[0] : 0L;   // Top 1 starts at its Top Part
            topApplied[0] = false;   // tick/listener verify Top 1 really sits at its Top Part
                                     // (queue position honoured -> no seek; ignored or still
                                     // fetching -> seek while still in the intro)
            ListQueue q = new ListQueue(title, items, 0, startPos, Boolean.FALSE);
            ourIds.clear();
            for (MediaMetadata m : top) ourIds.add(m.id);
            ourTop = new ArrayList<MediaMetadata>(top);
            lastIdx = 0;
            snap = s; ourQueue = q; active = true;
            final int g = ++gen;
            pc.playQueueSafely(q);
            ensureListener();
            scheduleTick(g);
            fetchMissing(g);
            // the queue is applied asynchronously by MusicService: assert in-order / no repeat once it is in
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                if (!active || g != gen) return;
                try {
                    PlayerConnection p2 = Nv120.pc();
                    androidx.media3.exoplayer.ExoPlayer x = p2 == null ? null : p2.getPlayerOrNull();
                    if (x != null && isOurs(p2, x)) { x.setShuffleModeEnabled(false); x.setRepeatMode(0); }
                } catch (Throwable ignored) {}
            }}, 1200);
        } catch (Throwable t) { Log.w(TAG, "149 rc music start", t); active = false; }
    }

    // ------------------------------------------------------------------ 258 Top Part apply
    static final androidx.media3.common.Player$Listener LISTENER =
            new androidx.media3.common.Player$Listener() {
        @Override public void onMediaItemTransition(int reason, MediaItem item) {
            // reason: 0 repeat, 1 auto, 2 seek, 3 playlist changed (initial queue /
            // restore — Top 1 already starts at its Top Part via the queue position)
            if (!active) return;
            if (reason == 3) { applyTop(false); return; }   // initial queue just landed
            try {
                PlayerConnection pc = Nv120.pc();
                androidx.media3.exoplayer.ExoPlayer pl = pc == null ? null : pc.getPlayerOrNull();
                if (pl == null || !queueOurs(pc)) return;
                int idx = pl.getCurrentMediaItemIndex();
                if (idx < 0 || idx >= ourIds.size()) return;
                if (item == null || !ourIds.get(idx).equals(item.mediaId)) return;
                lastIdx = idx;
                topApplied[idx] = false;   // fresh play-through of this song
                applyTop(true);
            } catch (Throwable ignored) {}
        }
    };

    static boolean queueOurs(PlayerConnection pc) {
        try { return pc != null && pc.service != null && pc.service.currentQueue == ourQueue; }
        catch (Throwable t) { return false; }
    }

    /** Main thread: keep LISTENER on the player instance that is actually playing
     *  (a crossfade swap can hand playback to the secondary player). */
    static void ensureListener() {
        try {
            PlayerConnection pc = Nv120.pc();
            androidx.media3.exoplayer.ExoPlayer pl = pc == null ? null : pc.getPlayerOrNull();
            if (pl == null || pl == listenerOn) return;
            if (listenerOn != null) try { listenerOn.removeListener(LISTENER); } catch (Throwable ignored) {}
            pl.addListener(LISTENER);
            listenerOn = pl;
        } catch (Throwable ignored) {}
    }

    static void removeListener() {
        if (listenerOn != null) try { listenerOn.removeListener(LISTENER); } catch (Throwable ignored) {}
        listenerOn = null;
    }

    /** Main thread. Seek the current Recap song to its Top Part, once per play-through.
     *  fresh = the song just became current (auto-advance / next / repeat / tick saw the
     *  index change): jump whenever still before the Top Part. Not fresh = the Top Part
     *  only became known after the song started (fetch): jump only while still in the
     *  intro, never yank the user back or skip a verse they are already hearing.
     *  A manual seek inside the song never re-triggers this (topApplied stays true). */
    static void applyTop(boolean fresh) {
        if (!active || topMs == null) return;
        try {
            PlayerConnection pc = Nv120.pc();
            androidx.media3.exoplayer.ExoPlayer pl = pc == null ? null : pc.getPlayerOrNull();
            if (pl == null || !queueOurs(pc)) return;   // user changed playback: never seek their queue
            int idx = pl.getCurrentMediaItemIndex();
            if (idx < 0 || idx >= ourIds.size() || idx >= topMs.length) return;
            MediaItem cur = pl.getCurrentMediaItem();
            if (cur == null || !ourIds.get(idx).equals(cur.mediaId)) return;
            if (topApplied[idx]) return;
            long tp = topMs[idx];
            if (tp == -2L) return;                      // still fetching; tick retries
            topApplied[idx] = true;
            if (tp <= 0) return;                        // no Top Part: honest start from the beginning
            long pos = pl.getCurrentPosition();
            if (pos < tp - 1000 && (fresh || pos <= LATE_APPLY_MAX_MS)) {
                pl.seekTo(tp);
                Log.i(TAG, "258 rc top part idx=" + idx + " " + pos + " -> " + tp);
            }
        } catch (Throwable ignored) {}
    }

    /** 2 s catch-up while the Recap plays: listener re-register after a player swap,
     *  index changes the listener missed, and Top Parts that arrived by fetch. */
    static void scheduleTick(final int g) {
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
            if (!active || g != gen) return;
            try {
                ensureListener();
                PlayerConnection pc = Nv120.pc();
                androidx.media3.exoplayer.ExoPlayer pl = pc == null ? null : pc.getPlayerOrNull();
                if (pl != null && queueOurs(pc)) {
                    int idx = pl.getCurrentMediaItemIndex();
                    if (idx != lastIdx && idx >= 0 && idx < ourIds.size()) {
                        lastIdx = idx;
                        if (idx < topApplied.length) topApplied[idx] = false;
                        applyTop(true);
                    } else applyTop(false);
                }
            } catch (Throwable ignored) {}
            scheduleTick(g);
        }}, 2000);
    }

    /** Background: Top Part for the -2 songs, one by one in rank order (earlier songs
     *  first, while the previous song plays). Stored lyrics are re-checked first (they
     *  may have arrived meanwhile); otherwise the timed-lyrics walk of Nv121Lrc.load —
     *  timedOnly, so the AI step never runs and no quota is burned — under the same
     *  7-day recentlyTried gate as the background lyrics upgrade. Long-form/podcast
     *  entries are not fetched (120 s subtitle walk; a chorus Top Part is meaningless
     *  there) and honestly start from the beginning. Results are applied on the main
     *  thread; a walk still running at close may store found lyrics (harmless) but its
     *  result is discarded. */
    static void fetchMissing(final int g) {
        boolean any = false;
        if (topMs != null) for (long v : topMs) if (v == -2L) { any = true; break; }
        if (!any) return;
        final List<MediaMetadata> top = ourTop;
        final long[] tops = topMs;
        new Thread(new Runnable() { public void run() {
            for (int i = 0; i < top.size(); i++) {
                if (!active || g != gen) return;
                if (i >= tops.length || tops[i] != -2L) continue;
                final int idx = i;
                MediaMetadata m = top.get(i);
                long tp = -1;
                try {
                    int dur = durSec(m);
                    tp = Nv121Lrc.topPartStored(m.id, dur);
                    if (tp == -2L) {
                        String artist = Nv119Menu.artists(m);
                        if (dur <= 0 || Nv149LyPure.longForm(dur, m.title, artist)
                                || Nv121Lrc.recentlyTried(m.id)) tp = -1;
                        else {
                            Nv121Lrc.markTried(m.id);
                            Nv121Lrc.Lyrics L = Nv121Lrc.load(m.id, m.title, artist, dur);
                            tp = Nv121Lrc.topPartMs(L, dur * 1000L);
                        }
                    }
                } catch (Throwable t) { Log.w(TAG, "258 rc top fetch", t); tp = -1; }
                final long ftp = tp;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (!active || g != gen || topMs == null || idx >= topMs.length) return;
                    topMs[idx] = ftp;
                    applyTop(false);
                }});
            }
        }}, "nv258-recap-top").start();
    }

    static boolean isOurs(PlayerConnection pc, androidx.media3.exoplayer.ExoPlayer pl) {
        boolean q = false;
        try { q = pc.service != null && pc.service.currentQueue == ourQueue; } catch (Throwable ignored) {}
        String cur = null;
        try { MediaItem mi = pl == null ? null : pl.getCurrentMediaItem(); cur = mi == null ? null : mi.mediaId; } catch (Throwable ignored) {}
        return Nv149RcPure.shouldRestore(q, cur, ourIds);
    }

    // ------------------------------------------------------------------ 302 story controls
    static boolean muted;
    static float volBefore = 1f;

    /** 302: jump the Recap queue to a song (genre tap, countdown, artist card, location).
     *  Only songs already in the Recap queue; returns false when the song is not queued
     *  or the user changed playback meanwhile (their queue is never touched). */
    static boolean jump(String id) {
        if (!active || id == null) return false;
        int idx = ourIds.indexOf(id);
        if (idx < 0) return false;
        try {
            PlayerConnection pc = Nv120.pc();
            androidx.media3.exoplayer.ExoPlayer pl = pc == null ? null : pc.getPlayerOrNull();
            if (pl == null || !queueOurs(pc)) return false;
            if (pl.getCurrentMediaItemIndex() == idx && pl.getPlayWhenReady()) return true;
            if (idx < topApplied.length) topApplied[idx] = false;
            lastIdx = idx;
            pl.seekTo(idx, 0L);
            pl.setPlayWhenReady(true);
            applyTop(true);   // land on the Top Part when known, like the normal flow
            return true;
        } catch (Throwable t) { Log.w(TAG, "302 rc jump", t); return false; }
    }

    /** 302: jump to a song that may not be queued yet (genre pick / first song): append it
     *  to OUR queue (never the user's) and jump. Main thread; md loaded by the caller. */
    static boolean addAndJump(final MediaMetadata md) {
        if (md == null || md.id == null) return false;
        if (jump(md.id)) return true;
        if (!active) return false;
        try {
            PlayerConnection pc = Nv120.pc();
            androidx.media3.exoplayer.ExoPlayer pl = pc == null ? null : pc.getPlayerOrNull();
            if (pl == null || !queueOurs(pc)) return false;
            List<MediaItem> one = Nv120.items(java.util.Collections.singletonList(md));
            if (one.isEmpty()) return false;
            pl.addMediaItems(one);
            ourIds.add(md.id);
            if (ourTop == null) ourTop = new ArrayList<MediaMetadata>();
            ourTop.add(md);
            if (topMs != null) { long[] t2 = new long[topMs.length + 1]; System.arraycopy(topMs, 0, t2, 0, topMs.length); t2[topMs.length] = -1; topMs = t2; }
            if (topApplied != null) { boolean[] a2 = new boolean[topApplied.length + 1]; System.arraycopy(topApplied, 0, a2, 0, topApplied.length); topApplied = a2; }
            return jump(md.id);
        } catch (Throwable t) { Log.w(TAG, "302 rc addJump", t); return false; }
    }

    /** 302: "judul · artis" of the Recap song playing now, for the story's top label. */
    static String nowLabel() {
        if (!active || ourTop == null) return null;
        try {
            PlayerConnection pc = Nv120.pc();
            androidx.media3.exoplayer.ExoPlayer pl = pc == null ? null : pc.getPlayerOrNull();
            if (pl == null || !queueOurs(pc)) return null;
            int idx = pl.getCurrentMediaItemIndex();
            if (idx < 0 || idx >= ourTop.size()) return null;
            MediaMetadata m = ourTop.get(idx);
            String ar = Nv119Menu.artists(m);
            return ar == null || ar.length() == 0 ? m.title : m.title + " · " + ar;
        } catch (Throwable t) { return null; }
    }

    /** 302: speaker button of the story. Restores the old volume on stop(). */
    static boolean toggleMute() {
        try {
            PlayerConnection pc = Nv120.pc();
            androidx.media3.exoplayer.ExoPlayer pl = pc == null ? null : pc.getPlayerOrNull();
            if (pl == null) return muted;
            if (muted) { pl.setVolume(volBefore > 0 ? volBefore : 1f); muted = false; }
            else { volBefore = pl.getVolume(); pl.setVolume(0f); muted = true; }
        } catch (Throwable ignored) {}
        return muted;
    }

    static boolean isMuted() { return muted; }

    /** Main thread. Stop the Recap music and bring back the previous playback. Safe to call twice. */
    static void stop() {
        if (muted) { muted = false;   // 302: never leave the restored playback muted
            try {
                PlayerConnection pc0 = Nv120.pc();
                androidx.media3.exoplayer.ExoPlayer pl0 = pc0 == null ? null : pc0.getPlayerOrNull();
                if (pl0 != null) pl0.setVolume(volBefore > 0 ? volBefore : 1f);
            } catch (Throwable ignored) {}
        }
        if (!active) return;
        active = false; gen++;
        removeListener();   // 258: no Top Part seek can land on the restored playback
        Snap s = snap; snap = null;
        try {
            PlayerConnection pc = Nv120.pc();
            if (pc == null || s == null) return;
            androidx.media3.exoplayer.ExoPlayer pl = pc.getPlayerOrNull();
            if (pl == null) return;
            if (!isOurs(pc, pl)) { Log.i(TAG, "149 rc: user changed playback during Recap, not restoring"); return; }
            MusicService svc = pc.service;
            // put Metrolist's queue object back first: a still-running Recap playQueue coroutine then bails out
            // (it checks currentQueue == its queue), and queueTitle feeds PlayerConnection.queueTitle on the timeline change.
            if (svc != null && s.haveQueue) {
                if (s.queue != null) svc.currentQueue = (com.metrolist.music.playback.queues.Queue) s.queue;
                svc.queueTitle = s.title;
            }
            if (s.items.isEmpty()) {
                pl.pause();
                pl.clearMediaItems();
            } else {
                int idx = Math.min(s.idx, s.items.size() - 1);
                pl.setPlayWhenReady(false);
                pl.setMediaItems(idx, s.pos, s.items);   // R8 argument order: (startIndex, startPositionMs, items)
                try { pl.setRepeatMode(s.repeat); } catch (Throwable ignored) {}
                try { pl.setShuffleModeEnabled(s.shuffle); } catch (Throwable ignored) {}
                pl.prepare();
                pl.setPlayWhenReady(s.pwr);
            }
        } catch (Throwable t) { Log.w(TAG, "149 rc music restore", t); }
        finally { ourQueue = null; ourIds.clear(); ourTop = null; topMs = null; topApplied = null; lastIdx = -1; }
    }
}
