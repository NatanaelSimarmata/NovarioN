package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;


final class Nv275Pure {
    private Nv275Pure() {}


    static final String DEFAULT_API = "https://api.listenbrainz.org/1/";


    static String endpointBase(String raw) {
        if (raw == null) return DEFAULT_API;
        String s = raw.trim();
        if (s.length() == 0) return DEFAULT_API;
        if (s.indexOf(' ') >= 0 || s.indexOf('\t') >= 0 || s.indexOf('\n') >= 0) return null;
        String low = s.toLowerCase(Locale.ROOT);
        if (!low.startsWith("https://")) return null;
        s = s.substring(8);
        if (s.length() == 0) return null;
        int slash = s.indexOf('/');
        String host = slash < 0 ? s : s.substring(0, slash);
        String path = slash < 0 ? "" : s.substring(slash);
        if (host.length() == 0 || host.indexOf('@') >= 0) return null;
        if (path.indexOf('?') >= 0 || path.indexOf('#') >= 0) return null;

        String name = host;
        int colon = host.lastIndexOf(':');
        if (colon >= 0) {
            name = host.substring(0, colon);
            String port = host.substring(colon + 1);
            if (!port.matches("[0-9]{1,5}")) return null;
            int p = Integer.parseInt(port);
            if (p < 1 || p > 65535) return null;
        }
        if (!name.matches("[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?(\\.[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?)+")) return null;

        String pl = path.toLowerCase(Locale.ROOT);
        for (String suf : new String[]{"/1/submit-listens", "/1/validate-token", "/submit-listens", "/validate-token", "/1/", "/1"}) {
            if (pl.endsWith(suf)) { path = path.substring(0, path.length() - suf.length()); break; }
        }
        while (path.endsWith("/")) path = path.substring(0, path.length() - 1);
        if (path.indexOf("//") >= 0 || path.indexOf("..") >= 0) return null;
        return "https://" + host.toLowerCase(Locale.ROOT) + path + "/1/";
    }


    static boolean isCustom(String base) { return base != null && !DEFAULT_API.equals(base); }


    static String endpointHost(String base) {
        if (base == null) return "";
        String s = base.startsWith("https://") ? base.substring(8) : base;
        int slash = s.indexOf('/');
        return slash < 0 ? s : s.substring(0, slash);
    }


    static final class Tracker {
        static final int NOW = 1, LISTEN = 2;
        static final class Act {
            final int type; final String id; final long startedAtSec;
            Act(int type, String id, long startedAtSec) { this.type = type; this.id = id; this.startedAtSec = startedAtSec; }
            public String toString() { return (type == NOW ? "now:" : "listen:") + id; }
        }

        String curId, outId;
        long curPlayed, outPlayed, curDur, outDur, curStarted, outStarted;
        boolean curNow, curListen, outListen;
        long seenLockAt;

        void reset() { curId = null; outId = null; curPlayed = outPlayed = 0; curNow = curListen = outListen = false; seenLockAt = 0; }

        private void start(String id, long dur, long wallSec) {
            curId = id; curDur = dur; curPlayed = 0; curNow = false; curListen = false; curStarted = wallSec;
        }


        List<Act> tick(String id, long durMs, boolean playing, long dtMs,
                       boolean overlap, String fromId, String nextId, long lockAt, long wallSec) {
            List<Act> acts = new ArrayList<Act>();
            if (id == null || id.length() == 0) return acts;
            if (curId == null) {
                start(id, durMs, wallSec);
            } else if (!id.equals(curId)) {
                boolean viaOverlap = overlap
                        && (fromId == null || fromId.equals(curId))
                        && (nextId == null || nextId.equals(id));
                if (viaOverlap) {

                    outId = curId; outPlayed = curPlayed; outDur = curDur;
                    outStarted = curStarted; outListen = curListen;
                } else {
                    outId = null;
                }
                start(id, durMs, wallSec);
                if (lockAt > 0) seenLockAt = lockAt;
            } else if (overlap && lockAt > 0 && lockAt != seenLockAt
                    && id.equals(fromId) && id.equals(nextId)) {

                seenLockAt = lockAt;
                outId = curId; outPlayed = curPlayed; outDur = curDur;
                outStarted = curStarted; outListen = curListen;
                start(id, durMs, wallSec);
            }
            if (durMs > 0) curDur = durMs;
            if (playing && dtMs > 0 && dtMs < 10000) {
                curPlayed += dtMs;
                if (outId != null && overlap) outPlayed += dtMs;
            }
            if (outId != null && !outListen && Nv148LbPure.counts(outPlayed, outDur)) {
                outListen = true;
                acts.add(new Act(LISTEN, outId, outStarted));
            }
            if (outId != null && !overlap) outId = null;
            if (playing && !curNow && curPlayed > 0 && !overlap) {
                curNow = true;
                acts.add(new Act(NOW, curId, curStarted));
            }
            if (!curListen && Nv148LbPure.counts(curPlayed, curDur)) {
                curListen = true;
                acts.add(new Act(LISTEN, curId, curStarted));
            }
            return acts;
        }
    }


    static int year(Object v) {
        int y = 0;
        try {
            if (v instanceof Number) y = ((Number) v).intValue();
            else if (v != null) {
                String s = String.valueOf(v).trim();
                if (s.length() >= 4) y = Integer.parseInt(s.substring(0, 4));
            }
        } catch (Throwable ignored) { return 0; }
        return y >= 1900 && y <= 2100 ? y : 0;
    }


    static String withYear(String base, int year) {
        if (year <= 0) return base == null ? "" : base;
        String y = String.valueOf(year);
        if (base == null || base.length() == 0) return y;
        if (base.endsWith(y) || base.contains("• " + y) || base.contains("· " + y)) return base;
        return base + " • " + y;
    }


    static boolean isTopSongsTitle(String title) {
        if (title == null) return false;
        String s = title.toLowerCase(Locale.ROOT);
        return s.contains("top song") || s.contains("popular") || s.contains("teratas")
                || s.contains("lagu populer") || s.contains("meilleurs titres")
                || s.contains("népszerű") || s.contains("人気") || s.contains("熱門歌曲")
                || s.contains("热门歌曲");
    }


    static String duration(long sec) {
        if (sec <= 0) return "";
        long h = sec / 3600, m = (sec % 3600) / 60, s = sec % 60;
        if (h > 0) return h + ":" + pad(m) + ":" + pad(s);
        return m + ":" + pad(s);
    }
    private static String pad(long v) { return v < 10 ? "0" + v : String.valueOf(v); }


    static String albumInfo(int year, int songCount, long totalSec, String genre, String label, String songsWord) {
        StringBuilder b = new StringBuilder();
        if (year > 0) part(b, String.valueOf(year));
        if (songCount > 0) part(b, songCount + " " + (songsWord == null || songsWord.length() == 0 ? "songs" : songsWord));
        String d = duration(totalSec);
        if (d.length() > 0) part(b, d);
        if (genre != null && genre.trim().length() > 0) part(b, genre.trim());
        if (label != null && label.trim().length() > 0 && (genre == null || !label.trim().equalsIgnoreCase(genre.trim())))
            part(b, label.trim());
        return b.toString();
    }
    private static void part(StringBuilder b, String s) {
        if (b.length() > 0) b.append(" • ");
        b.append(s);
    }


    static String[] deezerAlbum(String releaseDate, String genre, String label) {
        return new String[]{String.valueOf(year(releaseDate)),
                genre == null ? "" : genre.trim(),
                label == null ? "" : label.trim()};
    }


    static int bpVerdict(boolean bpOn, boolean bypass) {
        if (bypass) return 2;
        return bpOn ? 1 : 0;
    }


    static boolean volLockApplies(boolean lockOn, boolean bypass) { return lockOn && bypass; }
}
