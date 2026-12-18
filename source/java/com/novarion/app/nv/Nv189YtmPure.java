package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


public final class Nv189YtmPure {
    private Nv189YtmPure() {}


    public static final int MAX_LIKED = 5000;
    public static final int MAX_LIBRARY_SONGS = 5000;
    public static final int MAX_PLAYLISTS = 200;
    public static final int MAX_PLAYLIST_SONGS = 1000;
    public static final int MAX_ARTISTS = 2000;
    public static final int MAX_ALBUMS = 2000;
    public static final int MAX_PAGES = 20;
    public static final int MAX_PLAYLIST_PAGES = 10;


    public static final long AUTO_GAP_MS = 24L * 3600L * 1000L;
    public static final long FAIL_GAP_MS = 6L * 3600L * 1000L;


    public static String normId(String id) {
        if (id == null) return null;
        String s = id.trim();
        if (s.length() == 0 || s.length() > 128) return null;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c <= ' ' || c == '"' || c == '\'' || c == ';') return null;
        }
        return s;
    }


    public static boolean validSongId(String id) {
        String s = normId(id);
        if (s == null || s.length() < 6 || s.length() > 20) return false;
        if (s.startsWith("LP") || s.startsWith("LOCAL") || s.startsWith("nvl:")) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean ok = (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '_';
            if (!ok) return false;
        }
        return true;
    }


    public static String stripVl(String id) {
        String s = normId(id);
        if (s == null) return null;
        return s.startsWith("VL") && s.length() > 2 ? s.substring(2) : s;
    }


    public static boolean autoPlaylist(String id) {
        String s = stripVl(id);
        return s == null || s.equals("LM") || s.equals("LL") || s.equals("WL") || s.equals("SE")
                || s.startsWith("RD");
    }


    public static String playlistLocalId(String ytId) {
        String s = stripVl(ytId);
        if (s == null || autoPlaylist(s)) return null;
        return s.startsWith("YT") ? s : "YT" + s;
    }


    public static final int K_NONE = 0, K_SONG = 1, K_PLAYLIST = 2, K_ARTIST = 3, K_ALBUM = 4;


    public static int classify(String kind, String id) {
        String s = normId(id);
        if (s == null) return K_NONE;
        if ("song".equals(kind) || "video".equals(kind)) return validSongId(s) ? K_SONG : K_NONE;
        if ("artist".equals(kind)) return s.startsWith("UC") ? K_ARTIST : K_NONE;
        if ("album".equals(kind)) return (s.startsWith("MPRE") || s.startsWith("OLAK")) ? K_ALBUM : K_NONE;
        if ("playlist".equals(kind)) return autoPlaylist(s) ? K_NONE : K_PLAYLIST;

        if (s.startsWith("UC")) return K_ARTIST;
        if (s.startsWith("MPRE")) return K_ALBUM;
        String p = stripVl(s);
        if (p != null && (p.startsWith("PL") || p.startsWith("OLAK5uy_") || p.startsWith("UU") || p.startsWith("FL")))
            return autoPlaylist(p) ? K_NONE : K_PLAYLIST;
        return K_NONE;
    }


    public static List<String> dedupe(List<String> incoming, int cap) {
        List<String> out = new ArrayList<String>();
        if (incoming == null) return out;
        Set<String> seen = new HashSet<String>();
        for (String id : incoming) {
            String s = normId(id);
            if (s == null || !seen.add(s)) continue;
            out.add(s);
            if (cap > 0 && out.size() >= cap) break;
        }
        return out;
    }


    public static List<String> newIds(Set<String> existing, List<String> incoming, int cap) {
        List<String> out = new ArrayList<String>();
        Set<String> seen = new HashSet<String>();
        if (existing != null) seen.addAll(existing);
        if (incoming == null) return out;
        for (String id : incoming) {
            String s = normId(id);
            if (s == null || !seen.add(s)) continue;
            out.add(s);
            if (cap > 0 && out.size() >= cap) break;
        }
        return out;
    }


    public static String playlistTarget(String ytId, Set<String> existingIds, Set<String> existingBrowseIds) {
        String local = playlistLocalId(ytId);
        if (local == null) return null;
        String raw = stripVl(ytId);
        if (existingIds != null && existingIds.contains(local)) return local;
        if (existingIds != null && raw != null && existingIds.contains(raw)) return raw;
        if (existingBrowseIds != null && raw != null
                && (existingBrowseIds.contains(raw) || existingBrowseIds.contains("VL" + raw))) return raw;
        return local;
    }


    public static boolean playlistIsNew(String ytId, String target, Set<String> existingIds) {
        if (target == null) return false;
        return existingIds == null || !existingIds.contains(target);
    }


    public static boolean due(long lastOk, long lastTry, long now, boolean force) {
        if (force) return true;
        if (now <= 0) return false;
        if (lastOk > now || lastTry > now) return false;
        if (lastTry > 0 && now - lastTry < FAIL_GAP_MS) return false;
        return lastOk <= 0 || now - lastOk >= AUTO_GAP_MS;
    }


    public static boolean morePages(int page, int maxPages, int itemsThisPage, String token, Set<String> seenTokens) {
        if (page >= maxPages || itemsThisPage <= 0) return false;
        if (token == null || token.length() == 0) return false;
        return seenTokens == null || !seenTokens.contains(token);
    }


    public static final int S_NONE = 0;
    public static final int S_USE = 1;
    public static final int S_VERIFY = 2;
    public static final int S_MISMATCH = 3;
    public static final int S_SIGNED_OUT = 4;

    public static boolean sameEmail(String a, String b) {
        return a != null && b != null && a.trim().length() > 0 && a.trim().equalsIgnoreCase(b.trim());
    }


    public static int sessionDecision(boolean hasCookie, String cookieEmail, String linkedEmail, boolean signedOut) {
        if (!hasCookie) return S_NONE;
        if (signedOut) return S_SIGNED_OUT;
        if (linkedEmail == null || linkedEmail.trim().length() == 0) return S_USE;
        if (cookieEmail == null || cookieEmail.trim().length() == 0) return S_VERIFY;
        return sameEmail(cookieEmail, linkedEmail) ? S_USE : S_MISMATCH;
    }


    public static int added(int before, int after) {
        if (before < 0 || after < 0) return 0;
        return Math.max(0, after - before);
    }


    public static boolean anyFetched(int[] fetchedPerCategory) {
        if (fetchedPerCategory == null) return false;
        for (int n : fetchedPerCategory) if (n > 0) return true;
        return false;
    }
}
