package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * NovarioN 1.23 r33 task 15+16 (Nova): YouTube Music library import + one Google
 * session for NovarioN / YouTube Music / YouTube layer — pure logic (no android.*,
 * no org.json), unit-tested in qa189e/.
 *
 * SAFE MERGE rules encoded here:
 *  - union by stable id, first occurrence wins, order of the incoming list kept;
 *  - an id already present locally is never re-added (no duplicates) and nothing
 *    local is ever removed by an import (there is no delete path at all);
 *  - empty / failed YTM answers change nothing (caller skips the category);
 *  - caps mirror the existing server-sync caps where they exist
 *    (artists/albums 2000 in Nv139Sync.artPart/albPart) and stay finite elsewhere
 *    so a huge YTM library cannot hammer the phone or the sync chunks.
 */
public final class Nv189YtmPure {
    private Nv189YtmPure() {}

    // ------------------------------------------------------------------ caps
    public static final int MAX_LIKED = 5000;
    public static final int MAX_LIBRARY_SONGS = 5000;
    public static final int MAX_PLAYLISTS = 200;
    public static final int MAX_PLAYLIST_SONGS = 1000;
    public static final int MAX_ARTISTS = 2000;   // = Nv139Sync artPart LIMIT
    public static final int MAX_ALBUMS = 2000;    // = Nv139Sync albPart LIMIT
    public static final int MAX_PAGES = 20;       // continuation pages per category
    public static final int MAX_PLAYLIST_PAGES = 10;

    /** Auto refresh: at most once a day on app start; a failed attempt retries after 6 h. */
    public static final long AUTO_GAP_MS = 24L * 3600L * 1000L;
    public static final long FAIL_GAP_MS = 6L * 3600L * 1000L;

    // ------------------------------------------------------------------ ids
    /** Trimmed id or null. Ids with whitespace / control chars are never trusted. */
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

    /** YouTube video/song id (11 chars normally; uploaded/private ids vary a little). */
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

    /** Strip the browse prefix VL from a playlist browseId (VLPL… -> PL…, VLLM -> LM). */
    public static String stripVl(String id) {
        String s = normId(id);
        if (s == null) return null;
        return s.startsWith("VL") && s.length() > 2 ? s.substring(2) : s;
    }

    /** YTM's own auto playlists are never imported as user playlists. */
    public static boolean autoPlaylist(String id) {
        String s = stripVl(id);
        return s == null || s.equals("LM") || s.equals("LL") || s.equals("WL") || s.equals("SE")
                || s.startsWith("RD");
    }

    /**
     * Deterministic local id of an imported YTM playlist: "YT" + the YTM playlist id.
     * Stable across phones/reinstalls, so the NovarioN server merge (Nv139Sync pl
     * parts, union by playlist id) dedupes instead of creating a copy per phone.
     * Not LP_ (auto), browseId stays NULL + isEditable=1, so it syncs like an own
     * playlist. The YT prefix also marks the imported source in the model.
     */
    public static String playlistLocalId(String ytId) {
        String s = stripVl(ytId);
        if (s == null || autoPlaylist(s)) return null;
        return s.startsWith("YT") ? s : "YT" + s;
    }

    // ------------------------------------------------------------------ kinds
    public static final int K_NONE = 0, K_SONG = 1, K_PLAYLIST = 2, K_ARTIST = 3, K_ALBUM = 4;

    /** Classify an item by its parser kind, falling back to the id shape. */
    public static int classify(String kind, String id) {
        String s = normId(id);
        if (s == null) return K_NONE;
        if ("song".equals(kind) || "video".equals(kind)) return validSongId(s) ? K_SONG : K_NONE;
        if ("artist".equals(kind)) return s.startsWith("UC") ? K_ARTIST : K_NONE;
        if ("album".equals(kind)) return (s.startsWith("MPRE") || s.startsWith("OLAK")) ? K_ALBUM : K_NONE;
        if ("playlist".equals(kind)) return autoPlaylist(s) ? K_NONE : K_PLAYLIST;
        // unknown kind: id shape only, never guess a song
        if (s.startsWith("UC")) return K_ARTIST;
        if (s.startsWith("MPRE")) return K_ALBUM;
        String p = stripVl(s);
        if (p != null && (p.startsWith("PL") || p.startsWith("OLAK5uy_") || p.startsWith("UU") || p.startsWith("FL")))
            return autoPlaylist(p) ? K_NONE : K_PLAYLIST;
        return K_NONE;
    }

    // ------------------------------------------------------------------ merge / dedupe
    /** Incoming ids deduped (first wins, order kept), invalid dropped, capped. */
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

    /** Ids from {@code incoming} that are not in {@code existing} yet (union delta). */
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

    /**
     * Playlist target choice: an already-imported YT… copy wins, then an existing
     * saved/online row for the same YTM playlist (merge into it, no duplicate
     * playlist in Perpustakaan), else a fresh deterministic YT… local copy.
     * Returns null for auto playlists / bad ids.
     */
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

    /** true when {@code target} still has to be created as a new local playlist row. */
    public static boolean playlistIsNew(String ytId, String target, Set<String> existingIds) {
        if (target == null) return false;
        return existingIds == null || !existingIds.contains(target);
    }

    // ------------------------------------------------------------------ refresh timing
    /**
     * Should an import run now? Manual (force) always runs (single-run guard is the
     * caller's). Auto: only when the last success is >= 24 h old (or never) AND the
     * last attempt is >= 6 h old, so opening the app never hammers YTM.
     * Clock moved backwards (timestamps in the future) -> not due.
     */
    public static boolean due(long lastOk, long lastTry, long now, boolean force) {
        if (force) return true;
        if (now <= 0) return false;
        if (lastOk > now || lastTry > now) return false;
        if (lastTry > 0 && now - lastTry < FAIL_GAP_MS) return false;
        return lastOk <= 0 || now - lastOk >= AUTO_GAP_MS;
    }

    /** Continuation paging guard: stop on page cap, empty page, or a repeated token. */
    public static boolean morePages(int page, int maxPages, int itemsThisPage, String token, Set<String> seenTokens) {
        if (page >= maxPages || itemsThisPage <= 0) return false;
        if (token == null || token.length() == 0) return false;
        return seenTokens == null || !seenTokens.contains(token);
    }

    // ------------------------------------------------------------------ one Google session (task 16)
    public static final int S_NONE = 0;      // no cookie at all -> one login serves both layers
    public static final int S_USE = 1;       // cookie belongs to the linked Google account (or none linked)
    public static final int S_VERIFY = 2;    // cookie present, account e-mail unknown -> verify once, then write through
    public static final int S_MISMATCH = 3;  // cookie belongs to a different Google account -> never use silently
    public static final int S_SIGNED_OUT = 4;// user signed out of the YouTube layer explicitly

    public static boolean sameEmail(String a, String b) {
        return a != null && b != null && a.trim().length() > 0 && a.trim().equalsIgnoreCase(b.trim());
    }

    /**
     * Decision for reusing an existing Google/YouTube cookie in every layer
     * (NovarioN import, YouTube Music innerTubeCookie, YouTube nv140_ck).
     * A mismatched account is never reused; an unknown e-mail is verified once
     * (account_menu) instead of asking the user to log in again.
     */
    public static int sessionDecision(boolean hasCookie, String cookieEmail, String linkedEmail, boolean signedOut) {
        if (!hasCookie) return S_NONE;
        if (signedOut) return S_SIGNED_OUT;
        if (linkedEmail == null || linkedEmail.trim().length() == 0) return S_USE;
        if (cookieEmail == null || cookieEmail.trim().length() == 0) return S_VERIFY;
        return sameEmail(cookieEmail, linkedEmail) ? S_USE : S_MISMATCH;
    }

    // ------------------------------------------------------------------ honest counts
    /** Added-count from before/after library counts; never negative, unknown stays 0. */
    public static int added(int before, int after) {
        if (before < 0 || after < 0) return 0;
        return Math.max(0, after - before);
    }

    /** true when at least one category actually fetched something (empty != success). */
    public static boolean anyFetched(int[] fetchedPerCategory) {
        if (fetchedPerCategory == null) return false;
        for (int n : fetchedPerCategory) if (n > 0) return true;
        return false;
    }
}
