package com.novarion.app.nv;


public final class Nv154LivePure {
    private Nv154LivePure() {}


    public static final int AHEAD = 3;


    public static long visibleHead(long startSq, long grownMs, long segMs, long playSq, long realHead) {
        long grow = segMs > 0 ? Math.max(0, grownMs) / segMs : 0;
        long v = Math.max(startSq + AHEAD + grow, playSq + AHEAD);
        return Math.max(startSq, Math.min(realHead, v));
    }


    public static long firstListed(long startSq, long playSq, long visibleHead, int back) {
        long from = Math.max(startSq, playSq - back);
        from = Math.min(from, visibleHead - AHEAD);
        return Math.max(Math.min(startSq, visibleHead), from);
    }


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
        long need = Math.round(maxDur);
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


    public static int audioState(String audioMime, String audioCodec, String videoMime, String videoCodec) {
        boolean a = nz(audioMime) || nz(audioCodec);
        boolean v = nz(videoMime) || nz(videoCodec);
        if (a) return 1;
        if (v) return 0;
        return -1;
    }

    static boolean nz(String s) { return s != null && s.trim().length() > 0; }

    public static final int W_WAIT = 0, W_OK = 1, W_RETRY = 2, W_GIVEUP = 3;


    public static final long CHECK_AFTER_MS = 6000;


    public static int watch(long playingMs, int state, int misses, int attempt) {
        if (playingMs < CHECK_AFTER_MS) return W_WAIT;
        if (state == 1) return W_OK;
        if (state < 0) return playingMs > CHECK_AFTER_MS + 10000 ? W_OK : W_WAIT;
        if (misses + 1 < 2) return W_WAIT;
        return attempt == 0 ? W_RETRY : W_GIVEUP;
    }
}
