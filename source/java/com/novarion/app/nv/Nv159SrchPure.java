package com.novarion.app.nv;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * r8 worker "srch" (#13 search accuracy). Pure ranking logic, no android.*.
 *
 * Root cause (evidence in NOTES-159-srch.md): upstream SearchRanking.arrange() never scores how well a
 * result matches the query. It keeps YouTube's order and only replaces the top song when it looks like a
 * medley / is suspiciously long. So "blinding lights" kept "Flashing Lights" (Kanye West) as Top result
 * and left slowed/acoustic covers above exact-title songs in Songs.
 *
 * Fix: score every result against the query and re-sort (stable). Exact title match wins; exact
 * title+artist (artist named in the query) wins over exact title alone; cover / slowed / sped up /
 * reverb / acoustic / remix / karaoke / instrumental / nightcore / tribute / mashup / medley / lofi / 8d
 * variants are demoted unless the user typed that word. Original order is the tie-break, so results that
 * match equally keep YouTube's ranking (popularity signal we cannot see).
 */
public final class Nv159SrchPure {
    private Nv159SrchPure() {}

    public static final int KIND_SONG = 0;
    public static final int KIND_ALBUM = 1;
    public static final int KIND_ARTIST = 2;
    public static final int KIND_OTHER = 3;

    /** Score at/above which a result counts as an exact match (eligible to become Top result). */
    public static final int EXACT = 9000;

    private static final Set<String> VARIANT_TOKENS = new HashSet<String>(Arrays.asList(
            "cover", "covers", "slowed", "sped", "reverb", "acoustic", "remix", "remixed",
            "karaoke", "instrumental", "nightcore", "tribute", "remake", "mashup", "medley",
            "lofi", "8d", "chipmunk", "bassboosted"));
    private static final String[] VARIANT_PHRASES = {
            "sped up", "speed up", "slowed down", "piano version", "guitar version",
            "lo fi", "bass boosted", "8d audio", "slowed reverb"};
    private static final Set<String> STRIP_TOKENS = new HashSet<String>(Arrays.asList(
            "official", "video", "audio", "lyric", "lyrics", "visualizer", "mv", "hd", "4k",
            "remaster", "remastered"));

    /** Lowercase, strip accents, "&" -> "and", apostrophes removed, punctuation -> single spaces. */
    public static String normalize(String s) {
        if (s == null) return "";
        String t = s.toLowerCase(Locale.ROOT).replace("&", " and ")
                .replace("'", "").replace("\u2019", "").replace("`", "");
        t = Normalizer.normalize(t, Normalizer.Form.NFD).replaceAll("\\p{Mn}+", "");
        StringBuilder b = new StringBuilder(t.length());
        boolean space = true;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (Character.isLetterOrDigit(c)) { b.append(c); space = false; }
            else if (!space) { b.append(' '); space = true; }
        }
        return b.toString().trim();
    }

    public static List<String> tokens(String s) {
        String n = normalize(s);
        if (n.isEmpty()) return new ArrayList<String>();
        return new ArrayList<String>(Arrays.asList(n.split(" ")));
    }

    /**
     * Title with the decorations removed: bracketed parts, " - suffix", feat./ft. tail and
     * official/video/audio/lyrics filler words. "Blinding Lights (Acoustic)" -> "blinding lights".
     */
    public static String coreTitle(String title) {
        if (title == null) return "";
        String t = title.replaceAll("\\([^)]*\\)", " ").replaceAll("\\[[^\\]]*\\]", " ")
                .replaceAll("\\{[^}]*\\}", " ");
        int dash = t.indexOf(" - ");
        if (dash > 0) t = t.substring(0, dash);
        String n = " " + normalize(t) + " ";
        String[] feat = {" feat ", " ft ", " featuring "};
        for (String f : feat) {
            int i = n.indexOf(f);
            if (i > 0) n = n.substring(0, i) + " ";
        }
        List<String> keep = new ArrayList<String>();
        for (String tok : tokens(n)) if (!STRIP_TOKENS.contains(tok)) keep.add(tok);
        StringBuilder b = new StringBuilder();
        for (String tok : keep) { if (b.length() > 0) b.append(' '); b.append(tok); }
        return b.toString();
    }

    /** Demotion for variant words in the title that the user did not ask for. */
    public static int variantPenalty(String query, String title) {
        Set<String> q = new HashSet<String>(tokens(query));
        String full = normalize(title);
        Set<String> tt = new HashSet<String>(tokens(title));
        int penalty = 0;
        for (String v : VARIANT_TOKENS) {
            if (tt.contains(v) && !q.contains(v)) penalty += 1600;
        }
        for (String p : VARIANT_PHRASES) {
            if ((" " + full + " ").contains(" " + p + " ")) {
                boolean asked = true;
                for (String w : p.split(" ")) if (!q.contains(w)) asked = false;
                // "sped up" is already counted via the "sped" token; phrases add the rest.
                if (!asked && !p.startsWith("sped") && !p.startsWith("slowed")) penalty += 1600;
            }
        }
        if (tt.contains("live") && !q.contains("live")) penalty += 700;
        return Math.min(penalty, 3400);
    }

    /**
     * Score one result. artists may be null/empty. knownArtists = normalized names of artists that the
     * search page itself surfaced (Artists section / top artist row); a song/album by one of them gets a
     * bonus, which helps the original beat a same-title cover by an unknown artist.
     */
    public static int score(String query, String title, String[] artists, int kind,
                            Set<String> knownArtists) {
        List<String> qToks = tokens(query);
        if (qToks.isEmpty() || title == null) return 0;
        Set<String> q = new HashSet<String>(qToks);
        String qNorm = normalize(query);
        String core = coreTitle(title);
        String full = normalize(title);
        Set<String> coreToks = new HashSet<String>(tokens(core));
        Set<String> fullToks = new HashSet<String>(tokens(title));

        // Artist named in the query? Then the rest of the query is the title the user wants.
        List<String> titleQuery = new ArrayList<String>(qToks);
        boolean artistInQuery = false;
        int bestArtistTokens = 0;
        Set<String> artistToks = new HashSet<String>();
        if (artists != null) {
            for (String a : artists) {
                List<String> at = tokens(a);
                artistToks.addAll(at);
                if (!at.isEmpty() && q.containsAll(at) && at.size() > bestArtistTokens) {
                    bestArtistTokens = at.size();
                    artistInQuery = true;
                    titleQuery = new ArrayList<String>(qToks);
                    titleQuery.removeAll(at);
                }
            }
        }
        String titleQueryNorm = join(titleQuery);

        int s = 0;
        if (!core.isEmpty() && core.equals(qNorm)) s += 10000;
        else if (!full.isEmpty() && full.equals(qNorm)) s += 9800;
        if (artistInQuery && !titleQueryNorm.isEmpty() && core.equals(titleQueryNorm)) s += 11000;
        else if (artistInQuery && !titleQueryNorm.isEmpty() && full.equals(titleQueryNorm)) s += 10500;
        if (s < EXACT && !artistToks.isEmpty()) {
            // Partial artist name in query ("blinding lights weeknd"): query minus artist words = title.
            List<String> rest = new ArrayList<String>(qToks);
            rest.removeAll(artistToks);
            if (!rest.isEmpty() && rest.size() < qToks.size() && core.equals(join(rest))) s += 10000;
        }

        if (s < EXACT) {
            if (!core.isEmpty() && (core + " ").startsWith(qNorm + " ")) s += 3500;
            else if (!core.isEmpty() && (qNorm + " ").startsWith(core + " ")) s += 2500;
            if (coreToks.containsAll(q)) s += 2200;
            else {
                Set<String> all = new HashSet<String>(fullToks);
                all.addAll(artistToks);
                if (all.containsAll(q)) s += 1600;
            }
            for (String t : q) {
                if (coreToks.contains(t)) s += 250;
                else if (artistToks.contains(t)) s += 120;
            }
            if (!qToks.isEmpty() && !coreToks.isEmpty()
                    && tokens(core).get(0).equals(qToks.get(0))) s += 100;
            int extra = coreToks.size() - q.size();
            if (extra > 0) s -= Math.min(extra * 25, 500);
        }

        if (artistInQuery) s += 600;
        if (knownArtists != null && artists != null && s >= 2000) {
            for (String a : artists) {
                if (knownArtists.contains(normalize(a))) { s += 700; break; }
            }
        }
        if (kind == KIND_SONG) s += 150;
        else if (kind == KIND_ALBUM) s += 80;
        else if (kind == KIND_OTHER) s -= 100;

        s -= variantPenalty(query, title);
        return s;
    }

    /** Indices sorted best-first; equal scores keep the original (YouTube) order. */
    public static int[] order(String query, String[] titles, String[][] artists, int[] kinds,
                              Set<String> knownArtists) {
        int n = titles == null ? 0 : titles.length;
        final int[] scores = new int[n];
        List<Integer> idx = new ArrayList<Integer>(n);
        for (int i = 0; i < n; i++) {
            scores[i] = score(query, titles[i],
                    artists == null ? null : artists[i],
                    kinds == null ? KIND_OTHER : kinds[i], knownArtists);
            idx.add(i);
        }
        Collections.sort(idx, new Comparator<Integer>() {
            public int compare(Integer a, Integer b) {
                if (scores[a] != scores[b]) return scores[b] - scores[a];
                return a - b;
            }
        });
        int[] out = new int[n];
        for (int i = 0; i < n; i++) out[i] = idx.get(i);
        return out;
    }

    public static int scoreAt(String query, String[] titles, String[][] artists, int[] kinds,
                              Set<String> knownArtists, int i) {
        return score(query, titles[i], artists == null ? null : artists[i],
                kinds == null ? KIND_OTHER : kinds[i], knownArtists);
    }

    private static String join(List<String> toks) {
        StringBuilder b = new StringBuilder();
        for (String t : toks) { if (b.length() > 0) b.append(' '); b.append(t); }
        return b.toString();
    }
}
