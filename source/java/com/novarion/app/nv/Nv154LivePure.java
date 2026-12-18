package com.novarion.app.nv;

/**
 * 1.23 r3 (vc23, fix build 3) worker "live" — item 1: live DVR "video plays but NO AUDIO after seeking back".
 * Pure logic (no android.*), unit-tested in qa154/live/.
 *
 * Root cause addressed (see NOTES-154-live.md): r1/r2 served the rewind as an HLS EVENT playlist. On the platform player
 * (AOSP NuPlayer/LiveSession) EVENT = "seekable, known duration" mode — a different code path (time-based start, time-based
 * bandwidth switching between the HE-AAC 144p/240p and the AAC-LC 360p+ variants, sliding window = segment times shift) than
 * the plain live mode that YouTube's own playlist uses at the live edge, where audio is proven to work on Nova's phone.
 * The real segments behind live DO carry audio with continuous PTS (verified with ffprobe on the VM), so r3 serves the rewind as a
 * TIME-SHIFTED LIVE playlist: exactly the live-edge format (no PLAYLIST-TYPE, sliding window, same sq numbers as MEDIA-SEQUENCE,
 * source TARGETDURATION, DISCONTINUITY-SEQUENCE carried) whose newest listed segment is startSq+3 and grows in real time —
 * the platform player starts 3 segments before the end = exactly at startSq, through the same path as the live edge.
 */
public final class Nv154LivePure {
    private Nv154LivePure() {}

    /** Segments listed ahead of the play point at start (AOSP live start = last - 3 -> starts exactly at startSq). */
    public static final int AHEAD = 3;

    /**
     * Newest segment the time-shifted live playlist exposes.
     * grownMs = playlist time grown since the session's first playlist request (wall clock x max(1, speed)).
     * Never past the real newest segment; always >= playSq + AHEAD so catching up (>1x behind live) never starves.
     */
    public static long visibleHead(long startSq, long grownMs, long segMs, long playSq, long realHead) {
        long grow = segMs > 0 ? Math.max(0, grownMs) / segMs : 0;
        long v = Math.max(startSq + AHEAD + grow, playSq + AHEAD);
        return Math.max(startSq, Math.min(realHead, v));
    }

    /** First listed segment: back segments behind the play point, never after visibleHead - AHEAD, never before startSq. */
    public static long firstListed(long startSq, long playSq, long visibleHead, int back) {
        long from = Math.max(startSq, playSq - back);
        from = Math.min(from, visibleHead - AHEAD);
        return Math.max(Math.min(startSq, visibleHead), from);
    }

    /**
     * The proxy's live-type media playlist [from .. visibleHead]. Real segment URL/duration when the source lists the sq,
     * template URL otherwise. targetSrc = the source's EXT-X-TARGETDURATION (kept like the live edge), raised if a listed
     * segment is longer (rounded like the spec: nearest integer >= any duration rounded).
     */
    public static String livePlaylist(Nv152YtPure.Media live, String[] tpl, long startSq, long playSq, long visibleHead, int back) {
        long segMs = live.segMs();
        long from = firstListed(startSq, playSq, visibleHead, back);
        long to = Math.max(from, visibleHead);
        long discBefore = live.discSeq;
        for (Nv152YtPure.Seg s : live.segs) { if (s.sq > from) break; if (s.disc) discBefore++; }
        StringBuilder body = new StringBuilder(4096);
        double maxDur = 0;
        for (long sq = from; sq <= to; sq++) {
            Nv152YtPure.Seg real = find(live, sq);
            if (real == null && tpl == null) continue;
            double d = real != null ? real.dur : segMs / 1000.0;
            if (d > maxDur) maxDur = d;
            if (real != null && real.disc && sq > from) body.append("#EXT-X-DISCONTINUITY\n");
            body.append("#EXTINF:").append(Nv152YtPure.fmt(d)).append(",\n").append(real != null ? real.url : Nv152YtPure.segUrl(tpl, sq)).append('\n');
        }
        long target = live.target > 0 ? Math.round(Math.ceil(live.target)) : 0;
        long need = Math.round(maxDur);           // spec: EXTINF rounded to the nearest integer must be <= TARGETDURATION
        if (target < need) target = need;
        if (target <= 0) target = Math.max(1, (segMs + 999) / 1000);
        StringBuilder b = new StringBuilder(body.length() + 200);
        b.append("#EXTM3U\n#EXT-X-VERSION:3\n");
        b.append("#EXT-X-TARGETDURATION:").append(target).append('\n');
        b.append("#EXT-X-MEDIA-SEQUENCE:").append(from).append('\n');
        if (discBefore > 0) b.append("#EXT-X-DISCONTINUITY-SEQUENCE:").append(discBefore).append('\n');
        b.append(body);
        return b.toString();
    }

    static Nv152YtPure.Seg find(Nv152YtPure.Media live, long sq) {
        if (live.segs.isEmpty()) return null;
        int i = (int) (sq - live.segs.get(0).sq);
        if (i >= 0 && i < live.segs.size() && live.segs.get(i).sq == sq) return live.segs.get(i);
        for (Nv152YtPure.Seg s : live.segs) if (s.sq == sq) return s;
        return null;
    }

    // ================================================================== audio watchdog
    /** Audio state read from MediaPlayer.getMetrics(): 1 audio decoder present, 0 video decoder but no audio, -1 unknown. */
    public static int audioState(String audioMime, String audioCodec, String videoMime, String videoCodec) {
        boolean a = nz(audioMime) || nz(audioCodec);
        boolean v = nz(videoMime) || nz(videoCodec);
        if (a) return 1;
        if (v) return 0;
        return -1;
    }

    static boolean nz(String s) { return s != null && s.trim().length() > 0; }

    public static final int W_WAIT = 0, W_OK = 1, W_RETRY = 2, W_GIVEUP = 3;

    /** Seconds of DVR playback before the audio check (decoders are up well before; leaves room for a slow start). */
    public static final long CHECK_AFTER_MS = 6000;

    /**
     * Watchdog decision after playingMs of DVR playback. state from audioState(). attempt = how many no-audio restarts already
     * happened for this live (0 first). Unknown state (metrics not supported) never acts. Two consecutive "no audio" readings
     * (checked at CHECK_AFTER_MS and 2 s later) are required before acting.
     */
    public static int watch(long playingMs, int state, int misses, int attempt) {
        if (playingMs < CHECK_AFTER_MS) return W_WAIT;
        if (state == 1) return W_OK;
        if (state < 0) return playingMs > CHECK_AFTER_MS + 10000 ? W_OK : W_WAIT;   // unknown: stop checking after a while
        if (misses + 1 < 2) return W_WAIT;
        return attempt == 0 ? W_RETRY : W_GIVEUP;
    }
}
