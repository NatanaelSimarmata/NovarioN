package com.novarion.app.nv;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * 1.23 r2 task 23 — pure rules for artist ids.
 *
 * Metrolist's DatabaseDao.insert(MediaMetadata) stores a song's artist as
 *   id = artist.id ?: artistByName(name)?.id ?: generateLocalId("LA")
 * so every artist that came without a YouTube Music browseId (Deezer/"Spotify" tab content, imports, some search/video
 * results) got a fake local id "LA…" and no photo. Jelajahi › 'Artis favorit' (DAO mostPlayedArtists) lists those rows
 * and navigates to artist/LA…, which YouTube Music cannot open -> NvArtistFix 'Halaman artis tidak bisa dimuat'.
 * Only "UC…" channel ids are real YouTube Music artist pages.
 */
public final class Nv153FixArtPure {
    private Nv153FixArtPure() {}

    /** A YouTube Music artist page id. */
    public static boolean isChannel(String id) {
        return id != null && id.length() >= 20 && id.startsWith("UC");
    }

    /** Device (Musik lokal) artists are never sent to YouTube. */
    public static boolean isDeviceArtist(String id, boolean isLocalFlag) {
        return isLocalFlag || (id != null && id.startsWith("LOCAL"));
    }

    /** Needs a name -> channel repair (not a channel, not a device artist, has a usable name). */
    public static boolean needsRepair(String id, String name, boolean isLocalFlag, boolean podcast) {
        if (id == null || podcast || isChannel(id) || isDeviceArtist(id, isLocalFlag)) return false;
        return norm(name).length() > 0;
    }

    /** Case/space/diacritics-insensitive name key ("The  Weeknd" == "the weeknd", "Beyoncé" == "beyonce"). */
    public static String norm(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFKD).replaceAll("\\p{M}+", "");
        n = n.toLowerCase(Locale.ROOT).replace('\u2019', '\'').replace('&', ' ').replaceAll("[\\s\\u00A0]+", " ").trim();
        return n;
    }

    /**
     * Index of the search result whose name matches exactly (normalized) and whose id is a channel; -1 = no safe match.
     * Never guesses: a different spelling / a combined "A & B" credit stays unrepaired (the old flow still works).
     */
    public static int pick(String name, List<String> ids, List<String> titles) {
        String k = norm(name);
        if (k.length() == 0 || ids == null || titles == null) return -1;
        for (int i = 0; i < Math.min(ids.size(), titles.size()); i++) {
            if (isChannel(ids.get(i)) && k.equals(norm(titles.get(i)))) return i;
        }
        return -1;
    }

    /** Ask YouTube's image server for a bigger square avatar (…=w60-h60… -> …=w544-h544…). Other urls unchanged. */
    public static String bigThumb(String u) {
        if (u == null) return null;
        if (u.matches(".*=w\\d+-h\\d+.*")) return u.replaceFirst("=w\\d+-h\\d+", "=w544-h544");
        if (u.matches(".*=s\\d+.*") && u.contains("googleusercontent")) return u.replaceFirst("=s\\d+", "=s544");
        return u;
    }

    /** Negative-cache entry "ts" valid for 7 days (unresolvable names are not searched again every start). */
    public static boolean negFresh(long savedAt, long now) {
        return savedAt > 0 && now >= savedAt && now - savedAt < 7L * 24 * 3600 * 1000;
    }

    /** At most one repair run per 6 hours (a run does <= MAX_NET network requests). */
    public static boolean runDue(long lastRun, long now) {
        return lastRun <= 0 || now < lastRun || now - lastRun >= 6L * 3600 * 1000;
    }

    public static final int MAX_NET = 24;
}
