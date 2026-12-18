package com.novarion.app.nv;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;


final class Nv144AiPick {
    private Nv144AiPick() {}


    static String norm(String s) {
        if (s == null) return "";
        String x = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        x = x.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        return x;
    }


    static int score(String artistLine, String want) {
        String a = norm(artistLine), w = norm(want);
        if (a.length() == 0 || w.length() == 0) return 0;
        String pa = " " + a + " ";
        int at = pa.indexOf(" " + w);
        if (at < 0) return 0;
        boolean start = at == 0;
        boolean whole = pa.startsWith(" " + w + " ", at);

        if (!whole) {
            int j = pa.indexOf(" " + w + " ");
            if (j >= 0) { whole = true; start = j == 0; }
        }
        return (start ? 4 : 2) + (whole ? 1 : 0);
    }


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


    static String label(String title, String artist) {
        String t = title == null ? "" : title.trim();
        String ar = artist == null ? "" : artist.trim();
        return ar.length() > 0 ? t + " – " + ar : t;
    }
}
