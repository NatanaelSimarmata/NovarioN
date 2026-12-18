package com.novarion.app.nv;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * NovarioN 1.07 vc44 (worker "ai") — pure Java (VM-tested, qa144/ai): pick the search result whose ARTIST matches the
 * artist the user typed in a local "putar X by Y" command (Y may be partial: "Alan" -> "Alan Walker").
 *
 * Match = case/accent-insensitive WORD PREFIX: Y must start at the beginning of a word of the artist line
 * ("alan" matches "Alan Walker", "K-391 & Alan Walker", "Alanis"; not "Catalano"). Score: artist line starts with Y
 * beats Y at a later word; Y ending on a whole word beats a partial word. Ties -> the search order (first wins).
 * No match -> -1 (caller falls back to the top result, as in vc43).
 */
final class Nv144AiPick {
    private Nv144AiPick() {}

    /** lower case, accents removed, every non letter/digit -> one space, trimmed. */
    static String norm(String s) {
        if (s == null) return "";
        String x = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        x = x.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        return x;
    }

    /** 0 = no match; higher = better. */
    static int score(String artistLine, String want) {
        String a = norm(artistLine), w = norm(want);
        if (a.length() == 0 || w.length() == 0) return 0;
        String pa = " " + a + " ";
        int at = pa.indexOf(" " + w);
        if (at < 0) return 0;
        boolean start = at == 0;
        boolean whole = pa.startsWith(" " + w + " ", at);
        // search a later whole-word occurrence if the first one is partial ("alanis & alan walker")
        if (!whole) {
            int j = pa.indexOf(" " + w + " ");
            if (j >= 0) { whole = true; start = j == 0; }
        }
        return (start ? 4 : 2) + (whole ? 1 : 0);
    }

    /**
     * cands: one String[]{title, artistLine} per search result (in search order; null entries skipped).
     * Returns the index of the best artist match, or -1.
     */
    static int pick(List<String[]> cands, String want) {
        if (cands == null || want == null || norm(want).length() == 0) return -1;
        int best = -1, bs = 0;
        for (int i = 0; i < cands.size(); i++) {
            String[] c = cands.get(i);
            if (c == null) continue;
            int sc = score(c.length > 1 ? c[1] : null, want);
            if (sc > bs) { bs = sc; best = i; }
        }
        return best;
    }

    /** Confirmation text body: "Faded – Alan Walker" (full title + full artist from the result). */
    static String label(String title, String artist) {
        String t = title == null ? "" : title.trim();
        String ar = artist == null ? "" : artist.trim();
        return ar.length() > 0 ? t + " – " + ar : t;
    }
}
