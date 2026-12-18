package com.novarion.app.nv;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 1.05 build 2 (TUGAS 10): pure-Java lyric matching (no Android deps, unit-tested on the JVM).
 * Tolerates speech-to-text mistakes: fuzzy word match (edit distance), contractions, partial fragments,
 * and merges LRCLIB lyric hits with YouTube Music search hits for the same transcript.
 */
public final class Nv105LyricsCore {
    private Nv105LyricsCore() {}

    public static String norm(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFKD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
        n = n.replace('\u2019', '\'').replace('\u2018', '\'');
        n = n.replaceAll("[^\\p{L}\\p{N}\\s']", " ").replace("'", "");
        return n.replaceAll("\\s+", " ").trim();
    }

    static boolean cjk(String n) {
        for (int i = 0; i < n.length(); ) {
            int cp = n.codePointAt(i);
            Character.UnicodeScript sc = Character.UnicodeScript.of(cp);
            if (sc == Character.UnicodeScript.HAN || sc == Character.UnicodeScript.HIRAGANA || sc == Character.UnicodeScript.KATAKANA
                    || sc == Character.UnicodeScript.HANGUL) return true;
            i += Character.charCount(cp);
        }
        return false;
    }

    public static List<String> tokens(String s) {
        List<String> t = new ArrayList<String>();
        String n = norm(s);
        if (n.isEmpty()) return t;
        if (cjk(n)) {
            String c = n.replace(" ", "");
            for (int i = 0; i + 1 < c.length(); i++) t.add(c.substring(i, i + 2));
            return t;
        }
        for (String w : n.split(" ")) if (!w.isEmpty()) t.add(w);
        return t;
    }

    public static boolean lyricLike(String q) {
        List<String> t = tokens(q);
        if (t.size() >= 4) return true;
        return t.size() >= 3 && norm(q).length() >= 14;
    }

    static int lev(String a, String b, int cap) {
        int n = a.length(), m = b.length();
        if (Math.abs(n - m) > cap) return cap + 1;
        int[] prev = new int[m + 1], cur = new int[m + 1];
        for (int j = 0; j <= m; j++) prev[j] = j;
        for (int i = 1; i <= n; i++) {
            cur[0] = i;
            int best = cur[0];
            for (int j = 1; j <= m; j++) {
                int c = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + c);
                if (cur[j] < best) best = cur[j];
            }
            if (best > cap) return cap + 1;
            int[] x = prev; prev = cur; cur = x;
        }
        return prev[m];
    }

    /** 1 = same word, 0.75 = near (speech typo), 0 = different. */
    static float wsim(String q, String w) {
        if (q.equals(w)) return 1f;
        int L = Math.min(q.length(), w.length());
        if (L >= 4 && (q.startsWith(w) || w.startsWith(q))) return 0.75f;
        int cap = L >= 7 ? 2 : L >= 4 ? 1 : 0;
        if (cap > 0 && lev(q, w, cap) <= cap) return 0.75f;
        return 0f;
    }

    static String stripTime(String l) { return l == null ? "" : l.replaceAll("^\\s*(\\[[0-9:.]+\\]\\s*)+", "").trim(); }

    static float lineHit(List<String> q, List<String> lt) {
        float hit = 0;
        for (String w : q) {
            float b = 0;
            for (String x : lt) { float s = wsim(w, x); if (s > b) { b = s; if (b == 1f) break; } }
            hit += b;
        }
        return hit;
    }

    /** Best matching lyric window (line + next line) for the query tokens. Returns {line, score 0..1} or null. */
    public static Object[] bestLine(String lyrics, List<String> q) {
        if (lyrics == null || q.isEmpty()) return null;
        String[] lines = lyrics.split("\n");
        List<String> clean = new ArrayList<String>();
        for (String l : lines) { String s = stripTime(l); if (!s.isEmpty()) clean.add(s); }
        float best = 0, bestOwn = -1; String bl = null;
        String qn = norm(join(q));
        for (int i = 0; i < clean.size(); i++) {
            String cur = clean.get(i);
            String nxt = i + 1 < clean.size() ? clean.get(i + 1) : "";
            String win = cur + " " + nxt;
            List<String> lt = tokens(win);
            if (lt.isEmpty()) continue;
            float sc = lineHit(q, lt) / q.size();
            String wn = norm(win);
            if (qn.length() >= 8 && wn.contains(qn)) sc += 0.3f;
            else if (q.size() >= 3) {
                int run = 0, bestRun = 0;
                for (int a = 0; a + 1 < q.size(); a++) {
                    if (wn.contains(q.get(a) + " " + q.get(a + 1))) { run++; if (run > bestRun) bestRun = run; } else run = 0;
                }
                sc += Math.min(0.2f, bestRun * 0.07f);
            }
            float own = lineHit(q, tokens(cur));
            if (sc > best + 1e-4f || (Math.abs(sc - best) <= 1e-4f && own > bestOwn)) {
                best = sc; bestOwn = own;
                float on = nxt.isEmpty() ? -1 : lineHit(q, tokens(nxt));
                bl = on > own ? nxt : cur;
            }
        }
        return bl == null ? null : new Object[]{bl, Float.valueOf(Math.min(1f, best))};
    }

    static String join(List<String> t) {
        StringBuilder b = new StringBuilder();
        for (String s : t) { if (b.length() > 0) b.append(' '); b.append(s); }
        return b.toString();
    }

    /** Candidate song from any source. */
    public static final class Cand {
        public String title, artist, line, src;
        public float score;
        public Object ref; // NvYtm.Item when already resolved
        public String key() {
            String t = title.replaceAll("\\s*[(\\[].*?[)\\]]", "").replaceAll("(?i)\\s*(feat|ft)\\.?\\s.*$", "");
            String a = norm(artist);
            return norm(t) + "|" + (a.isEmpty() ? "" : a.split(" ")[0]);
        }
    }

    /** lrclib rows: {trackName, artistName, plainLyrics-or-synced, instrumental("1"/"0")}. Position = LRCLIB rank. */
    public static List<Cand> fromLrclib(List<String[]> rows, String query) {
        List<String> qt = tokens(query);
        List<Cand> out = new ArrayList<Cand>();
        if (qt.isEmpty()) return out;
        for (int i = 0; i < rows.size() && i < 25; i++) {
            String[] r = rows.get(i);
            if (r == null || r.length < 3 || "1".equals(r.length > 3 ? r[3] : "0")) continue;
            Object[] bl = bestLine(r[2], qt);
            float title = titleSim(qt, r[0]);
            float sc = bl == null ? 0 : (Float) bl[1];
            sc = Math.max(sc, title);
            sc += Math.max(0, 0.08f - i * 0.01f); // LRCLIB's own ranking is a useful tie breaker
            if (sc < 0.45f) continue;
            Cand c = new Cand();
            c.title = r[0]; c.artist = r[1]; c.line = bl == null ? null : (String) bl[0]; c.score = Math.min(1.1f, sc); c.src = "lrclib";
            out.add(c);
        }
        return out;
    }

    /** How much of the query is covered by the song title (sung chorus = title is common). */
    static float titleSim(List<String> qt, String title) {
        List<String> tt = tokens(title);
        if (tt.isEmpty() || qt.isEmpty()) return 0;
        float hit = 0;
        for (String w : tt) { float b = 0; for (String x : qt) b = Math.max(b, wsim(w, x)); hit += b; }
        float cover = hit / tt.size();
        return tt.size() >= 2 && cover >= 0.75f ? 0.55f + 0.4f * cover * Math.min(1f, tt.size() / (float) qt.size() + 0.4f) : 0f;
    }

    /** YouTube Music search hits for the transcript: rank-based score, boosted when the title overlaps the words. */
    public static Cand fromYtm(String title, String artist, int rank, String query) {
        Cand c = new Cand();
        c.title = title; c.artist = artist == null ? "" : artist; c.src = "ytm";
        float sc = 0.62f - rank * 0.06f;
        sc = Math.max(sc, titleSim(tokens(query), title));
        c.score = sc;
        return c;
    }

    /** Merge by song: best score per source, +bonus when LRCLIB and YouTube Music agree; best first. */
    public static List<Cand> merge(List<Cand> all, int max) {
        Map<String, Cand> m = new LinkedHashMap<String, Cand>();
        Map<String, Set<String>> srcs = new LinkedHashMap<String, Set<String>>();
        Map<String, Float> other = new LinkedHashMap<String, Float>();
        for (Cand c : all) {
            if (c == null || c.title == null) continue;
            String k = c.key();
            Cand o = m.get(k);
            Set<String> ss = srcs.get(k);
            if (ss == null) { ss = new HashSet<String>(); srcs.put(k, ss); }
            if (o == null) { m.put(k, c); ss.add(c.src); continue; }
            if (!o.src.equals(c.src)) {
                Float prev = other.get(k);
                float lo = Math.min(o.score, c.score);
                if (prev == null || lo > prev) other.put(k, lo);
            }
            ss.add(c.src);
            Cand hi = c.score > o.score ? c : o, low = hi == c ? o : c;
            if (hi.line == null) hi.line = low.line;
            if (hi.ref == null) hi.ref = low.ref;
            m.put(k, hi);
        }
        List<Cand> r = new ArrayList<Cand>();
        for (Map.Entry<String, Cand> e : m.entrySet()) {
            Cand c = e.getValue();
            Float lo = other.get(e.getKey());
            if (lo != null && srcs.get(e.getKey()).size() > 1) c.score = Math.min(1.5f, c.score + 0.25f * lo);
            r.add(c);
        }
        Collections.sort(r, new Comparator<Cand>() { public int compare(Cand a, Cand b) { return Float.compare(b.score, a.score); } });
        return r.size() > max ? new ArrayList<Cand>(r.subList(0, max)) : r;
    }

    /**
     * LRCLIB full-text search needs every word to match, so one misheard word returns nothing.
     * Variants: the whole phrase, then 4-word windows (start / middle / end) and a 3-word start.
     */
    public static List<String> variants(String alt, boolean deep) {
        List<String> out = new ArrayList<String>();
        Set<String> seen = new HashSet<String>();
        List<String> t = tokens(alt);
        if (t.isEmpty()) return out;
        addV(out, seen, alt.trim());
        if (cjk(norm(alt))) return out;
        int n = t.size();
        if (n > 4) {
            addV(out, seen, join(t.subList(0, 4)));
            if (deep) {
                addV(out, seen, join(t.subList(n - 4, n)));
                if (n > 6) { int m = (n - 4) / 2; addV(out, seen, join(t.subList(m, m + 4))); }
                addV(out, seen, join(t.subList(1, 5)));
            }
        }
        if (deep && n >= 4) addV(out, seen, join(t.subList(0, 3)));
        return out;
    }

    static void addV(List<String> out, Set<String> seen, String s) { if (seen.add(norm(s))) out.add(s); }

    /** Distinct, non-empty speech alternatives (max 3), longest-first fallback kept in order. */
    public static List<String> alts(List<String> in) {
        List<String> out = new ArrayList<String>();
        Set<String> seen = new HashSet<String>();
        if (in == null) return out;
        for (String s : in) {
            String n = norm(s);
            if (n.length() < 3 || !seen.add(n)) continue;
            out.add(s.trim());
            if (out.size() >= 3) break;
        }
        return out;
    }
}
