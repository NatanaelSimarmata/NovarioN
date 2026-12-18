package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 302: pure logic of the full annual Recap story (no android.*), unit-tested on the VM (qa302).
 * Every number here is derived from the user's real NovarioN history only; a page whose
 * data is missing is left out of {@link #pages} instead of being filled with invented values.
 * Public: patched smali may call into the nv package, so new entry points stay public.
 */
public final class Nv302RcPure {
    private Nv302RcPure() {}

    // ------------------------------------------------------------------ pages
    // Old page ids keep their Nv149RcPure values; 302 adds 13..22.
    public static final int P_INTRO = 2, P_MIN = 3, P_SONGS = 4, P_ARTISTS = 5, P_MONTH = 7,
            P_STREAK = 8, P_KAR = 9, P_SUMMARY = 10, P_FIRST = 11, P_HOURS = 12,
            P_TASTE = 13, P_GENRE = 14, P_STATUS = 15, P_COUNT = 16, P_PLAYLIST = 17,
            P_LOC = 18, P_CARDS = 19, P_TWIN = 20, P_TIME = 21, P_CLOSE = 22;

    /**
     * Full story order (302): pembuka nama, lagu pertama, total menit, usia selera,
     * genre, status musik, hitung mundur, 5 lagu, playlist, lokasi kiasan, kartu artis,
     * 5 artis, jaringan musik (311, teman mutual asli), mesin waktu, jam dengar, bulan, runtutan, karakter,
     * penutup, kartu ringkasan. Pages without real data are skipped, never faked.
     * The "orang yang sudah membuka Recap" globe page and the artist-greeting page are
     * deliberately absent: NovarioN has no real opener counter and no greeting asset.
     */
    public static List<Integer> pages(boolean first, boolean taste, boolean genre, boolean songs,
                                      boolean playlist, boolean artists, boolean time,
                                      boolean hours, boolean month) {
        List<Integer> l = new ArrayList<Integer>();
        l.add(P_INTRO);
        if (first) l.add(P_FIRST);
        l.add(P_MIN);
        if (taste) l.add(P_TASTE);
        if (genre) l.add(P_GENRE);
        l.add(P_STATUS);
        if (songs) { l.add(P_COUNT); l.add(P_SONGS); }
        if (playlist) l.add(P_PLAYLIST);
        l.add(P_LOC);
        if (artists) { l.add(P_CARDS); l.add(P_ARTISTS); }
        l.add(P_TWIN);
        if (time) l.add(P_TIME);
        if (hours) l.add(P_HOURS);
        if (month) l.add(P_MONTH);
        l.add(P_STREAK); l.add(P_KAR); l.add(P_CLOSE); l.add(P_SUMMARY);
        return l;
    }

    /** Interactive pages never auto-advance (the user taps/swipes through them). */
    public static boolean interactive(int page) {
        return page == P_GENRE || page == P_COUNT || page == P_PLAYLIST || page == P_LOC
                || page == P_CARDS || page == P_TIME || page == P_SUMMARY;
    }

    // ------------------------------------------------------------------ motion
    /** 0 Penuh (full animation), 1 Dikurangi (calm), 2 Mati/Efisien (static, manual). */
    public static int motionLevel(int motionMode, boolean efisien) {
        if (efisien || motionMode >= 2) return 2;
        return motionMode == 1 ? 1 : 0;
    }

    // ------------------------------------------------------------------ first song
    /** {days, hours} from 1 Jan 00:00 to the first play (both wall-clock-as-UTC ms). */
    public static long[] firstDelta(long yearStartMs, long firstAtMs) {
        long d = Math.max(0L, firstAtMs - yearStartMs);
        return new long[]{d / 86400000L, (d % 86400000L) / 3600000L};
    }

    // ------------------------------------------------------------------ taste age
    /** Weighted average release year; NaN when nothing is known. */
    public static double avgYear(int[] years, long[] weights) {
        double sw = 0, sy = 0;
        if (years == null || weights == null) return Double.NaN;
        for (int i = 0; i < years.length && i < weights.length; i++) {
            if (years[i] < 1900 || years[i] > 2100 || weights[i] <= 0) continue;
            sw += weights[i]; sy += (double) years[i] * weights[i];
        }
        return sw <= 0 ? Double.NaN : sy / sw;
    }

    /** Share (0..1) of the weighed minutes whose release year is known. */
    public static double yearCoverage(int[] years, long[] weights) {
        double known = 0, all = 0;
        if (years == null || weights == null) return 0;
        for (int i = 0; i < years.length && i < weights.length; i++) {
            if (weights[i] <= 0) continue;
            all += weights[i];
            if (years[i] >= 1900 && years[i] <= 2100) known += weights[i];
        }
        return all <= 0 ? 0 : known / all;
    }

    /**
     * Usia selera: 16 + (this year - weighted average release year), clamped 13..90.
     * Listening mostly to this year's music reads young; older eras read older.
     * Returns -1 when the average year is unknown.
     */
    public static int tasteAge(double avgYear, int nowYear) {
        if (Double.isNaN(avgYear)) return -1;
        int age = (int) Math.round(16 + (nowYear - avgYear));
        return Math.max(13, Math.min(90, age));
    }

    /** Decade start of an average year, e.g. 2012.4 -> 2010; -1 when unknown. */
    public static int eraDecade(double avgYear) {
        if (Double.isNaN(avgYear)) return -1;
        return ((int) Math.floor(avgYear) / 10) * 10;
    }

    /** Taste page only with enough real coverage: >= 5 dated songs and >= 30% of minutes. */
    public static boolean tasteKnown(int datedSongs, double coverage) {
        return datedSongs >= 5 && coverage >= 0.30;
    }

    // ------------------------------------------------------------------ genres
    public static final class GenreRank {
        public final String name; public final long weight; public final int songs;
        public GenreRank(String name, long weight, int songs) { this.name = name; this.weight = weight; this.songs = songs; }
    }

    /** Merge equal genres (case-insensitive), rank by minutes desc, keep the top {@code max}. */
    public static List<GenreRank> genreRank(String[] names, long[] weights, int max) {
        Map<String, long[]> acc = new LinkedHashMap<String, long[]>();   // key -> {weight, songs}
        Map<String, String> shown = new LinkedHashMap<String, String>();
        if (names != null && weights != null) {
            for (int i = 0; i < names.length && i < weights.length; i++) {
                String n = names[i] == null ? "" : names[i].trim();
                if (n.length() == 0 || weights[i] <= 0) continue;
                String k = n.toLowerCase(Locale.ROOT);
                long[] a = acc.get(k);
                if (a == null) { a = new long[2]; acc.put(k, a); shown.put(k, n); }
                a[0] += weights[i]; a[1]++;
            }
        }
        List<GenreRank> out = new ArrayList<GenreRank>();
        for (Map.Entry<String, long[]> e : acc.entrySet())
            out.add(new GenreRank(shown.get(e.getKey()), e.getValue()[0], (int) e.getValue()[1]));
        Collections.sort(out, new Comparator<GenreRank>() {
            public int compare(GenreRank a, GenreRank b) {
                if (a.weight != b.weight) return a.weight > b.weight ? -1 : 1;
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        if (max > 0 && out.size() > max) return new ArrayList<GenreRank>(out.subList(0, max));
        return out;
    }

    /** Distinct genres explored (before any top-N cut). */
    public static int genreCount(String[] names, long[] weights) {
        return genreRank(names, weights, 0).size();
    }

    // ------------------------------------------------------------------ status & location
    // Mood buckets follow Nv120List.mood(): 0 relax, 1 energy, 2 fire, 3 mellow, 4 calm, 5 happy.
    public static final int MOOD_RELAX = 0, MOOD_ENERGY = 1, MOOD_FIRE = 2, MOOD_MELLOW = 3, MOOD_CALM = 4, MOOD_HAPPY = 5;

    public static int moodIndex(String mood) {
        if ("relax".equals(mood)) return MOOD_RELAX;
        if ("energy".equals(mood)) return MOOD_ENERGY;
        if ("fire".equals(mood)) return MOOD_FIRE;
        if ("mellow".equals(mood)) return MOOD_MELLOW;
        if ("calm".equals(mood)) return MOOD_CALM;
        if ("happy".equals(mood)) return MOOD_HAPPY;
        return -1;
    }

    /**
     * Status musik from real diversity: 0 Rumit (many genres, no clear favourite),
     * 1 Setia (one genre dominates), else by dominant mood:
     * 2 Berenergi, 3 Santai, 4 Syahdu, 5 Tenang, 6 Ceria, 7 Membara.
     * Without genre data the mood shares are all zero and the status falls back to
     * Ceria only when there is truly nothing else — callers pass hour-based shares then.
     */
    public static int status(int distinctGenres, double topGenreShare, long[] moodMs) {
        if (distinctGenres >= 6 && topGenreShare < 0.30) return 0;
        if (distinctGenres >= 1 && topGenreShare >= 0.55) return 1;
        int m = argMax(moodMs);
        switch (m) {
            case MOOD_ENERGY: return 2;
            case MOOD_RELAX: return 3;
            case MOOD_MELLOW: return 4;
            case MOOD_CALM: return 5;
            case MOOD_FIRE: return 7;
            default: return 6;
        }
    }

    /**
     * Lokasi mendengarkan (kiasan, bukan GPS): 0 perahu antar pulau (relax),
     * 1 kereta malam kota (mostly night), 2 panggung festival (energy/fire),
     * 3 kafe saat hujan (mellow/calm), 4 jalan pagi yang cerah (happy/dawn),
     * 5 perpustakaan bintang (no clear signal).
     */
    public static int location(long[] moodMs, double nightShare, double dawnShare) {
        if (nightShare >= 0.45) return 1;
        int m = argMax(moodMs);
        switch (m) {
            case MOOD_RELAX: return 0;
            case MOOD_ENERGY: case MOOD_FIRE: return 2;
            case MOOD_MELLOW: case MOOD_CALM: return 3;
            case MOOD_HAPPY: return 4;
            default: return dawnShare >= 0.35 ? 4 : 5;
        }
    }

    public static int argMax(long[] v) {
        int b = -1; long bv = 0;
        if (v == null) return -1;
        for (int i = 0; i < v.length; i++) if (v[i] > bv) { bv = v[i]; b = i; }
        return b;
    }

    // ------------------------------------------------------------------ artists / countdown
    /** Kekuatan mendengarkan /1000: the artist's real share of the year's minutes. */
    public static int strength1000(long artistMs, long totalMs) {
        if (artistMs <= 0 || totalMs <= 0) return 0;
        return (int) Math.min(1000, Math.round(1000.0 * artistMs / totalMs));
    }

    /** Whole percent share, 0..100. */
    public static int sharePct(long part, long total) {
        if (part <= 0 || total <= 0) return 0;
        return (int) Math.min(100, Math.round(100.0 * part / total));
    }

    /**
     * Countdown sub-steps as ranks to reveal, e.g. 5 songs -> {3,2,1} shown after the
     * collage step; fewer songs reveal what exists ({2,1} or {1}).
     */
    public static int[] countdownRanks(int topSongs) {
        if (topSongs >= 3) return new int[]{3, 2, 1};
        if (topSongs == 2) return new int[]{2, 1};
        if (topSongs == 1) return new int[]{1};
        return new int[0];
    }

    /** Artist-card order: #5 .. #1 for five artists, whatever exists otherwise. */
    public static int[] cardRanks(int topArtists) {
        int n = Math.min(5, Math.max(0, topArtists));
        int[] r = new int[n];
        for (int i = 0; i < n; i++) r[i] = n - i;
        return r;
    }

    // ------------------------------------------------------------------ time machine / playlist
    /** Years with real listening, ascending, duplicates removed. */
    public static int[] yearTabs(int[] years, long[] plays) {
        List<Integer> out = new ArrayList<Integer>();
        if (years != null && plays != null) {
            for (int i = 0; i < years.length && i < plays.length; i++) {
                if (plays[i] <= 0 || years[i] < 1900 || years[i] > 2100) continue;
                if (!out.contains(years[i])) out.add(years[i]);
            }
        }
        Collections.sort(out);
        int[] r = new int[out.size()];
        for (int i = 0; i < r.length; i++) r[i] = out.get(i);
        return r;
    }

    /** Time-machine page needs at least one earlier year besides the current one. */
    public static boolean timeKnown(int[] tabs, int nowYear) {
        if (tabs == null) return false;
        for (int y : tabs) if (y < nowYear) return true;
        return false;
    }

    /** The Recap playlist is added once: an existing same-name playlist counts as added. */
    public static boolean playlistExists(List<String> names, String target) {
        if (names == null || target == null) return false;
        String t = target.trim();
        for (String n : names) if (n != null && n.trim().equalsIgnoreCase(t)) return true;
        return false;
    }
}
