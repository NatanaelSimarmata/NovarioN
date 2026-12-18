package com.novarion.app.nv;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * vc8 (TUGAS 5): Indonesian text classifier for ORIGINAL (untranslated) song / album / video titles and artist names.
 * Word data (assets/nv105/id_dist.txt, id_all.txt) built from the OpenSubtitles 2018 frequency lists:
 *   dist = Indonesian top-30k words that are NOT in the top-25k of en/fr/es/pt/de/it/nl, plus Javanese/regional/dangdut words;
 *   all  = Indonesian top-30k words (+ dist).
 * Pure Java so it can be unit-tested on the JVM.
 */
public final class Nv105IdText {
    private Nv105IdText() {}

    static volatile Set<String> DIST, ALL, CORE;
    static final int CORE_N = 6000;

    /** Indonesian personal-name tokens / name suffixes (artist names). */
    static final String[] NAME_TOKENS = {"putri", "putra", "dewi", "sri", "ayu", "nugraha", "pratama", "saputra", "saputri", "wijaya", "kusuma",
            "siti", "nur", "rizky", "rizki", "dimas", "bayu", "agus", "budi", "eko", "wahyu", "rahmat", "indah", "sinta", "shinta", "ratna",
            "anisa", "annisa", "nabila", "fitri", "febri", "febria", "adista", "kumalasari", "salindry", "sugiarto", "rosmala", "hermansyah",
            "raharja", "tasya", "niken", "pawestri", "rhoma", "irama", "daratista", "citata", "badriah", "caknan", "kharisma", "vallen",
            "asmara", "arsinta", "harsa", "safitri", "wulandari", "kurniawan", "setiawan", "gunawan", "hidayat", "nurhaliza", "lestari",
            "anggraini", "permata", "cahyani", "maharani", "puspita", "kartika", "pertiwi", "sembiring", "simanjuntak", "sitompul",
            "siregar", "nainggolan", "simatupang", "sinaga", "hutapea", "panjaitan", "pardede", "manurung", "tambunan", "situmorang",
            "sihombing", "simbolon", "silalahi", "ginting", "tarigan", "lubis", "nasution", "harahap", "batubara", "rangkuti", "pohan",
            "laode", "andi", "daeng", "teuku", "cut", "gede", "ketut", "made", "wayan", "nyoman", "komang", "kadek", "ngurah",
            "suryani", "yulianti", "kusumawati", "rahayu", "pamungkas", "sasmita", "gumelar", "prasetyo", "susanto", "hartono",
            "subagyo", "sudirman", "suharto", "wibowo", "santoso", "nugroho", "purnomo", "sulistyo", "haryanto", "widodo", "hadi",
            "adella", "difarina", "cantika", "krisdiyanto", "marpaung", "sianipar", "munthe", "purba", "sipahutar", "hutasoit", "manullang",
            "sirait", "sitanggang", "naimarata", "kencana", "amizah", "basalamah", "gisul", "lesmana", "fendik", "panggalih", "hutagalung",
            "hutabarat", "pakpahan", "napitupulu", "siahaan", "simorangkir", "sinurat", "gultom", "saragih", "damanik", "sinambela",
            "aritonang", "pasaribu", "sibarani", "tampubolon", "matondang", "silitonga", "sitorus", "butarbutar", "lumbantobing",
            "panggabean", "hasibuan", "rambe", "sagala", "marbun", "sihotang", "simanungkalit", "sitepu", "sembiring", "perangin",
            "destya", "ipank", "waton", "caknan", "ndarboy", "kangen", "hipdut", "dangdut",
            "koplo", "sholawat", "nasida"};
    /** names that are common internationally: only count together with another Indonesian signal */
    static final Set<String> WEAK_NAMES = new HashSet<String>(java.util.Arrays.asList("andi", "cut", "made", "hadi", "nur", "eko", "sri", "ayu",
            "indah", "putri", "dewi", "budi", "bayu", "agus", "dimas", "gede", "ketut", "wayan", "rahmat", "permata", "indira", "irwan", "fira", "ria"));
    static final String[] NAME_SUFFIX = {"arto", "wati", "yanti", "ningsih", "ningrum", "wardani", "wardana", "hadi", "santi", "astuti",
            "nengsih", "ningtyas", "kusumo", "negoro", "diningrat"};

    public static void load(InputStream dist, InputStream all) throws Exception {
        List<String> d = readList(dist);
        Set<String> core = new HashSet<String>(CORE_N * 2);
        for (int i = 0; i < d.size() && i < CORE_N; i++) core.add(d.get(i));
        CORE = core;
        DIST = new HashSet<String>(d);
        ALL = new HashSet<String>(readList(all));
        ALL.addAll(DIST);
    }

    static List<String> readList(InputStream in) throws Exception {
        List<String> s = new ArrayList<String>(40000);
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        try {
            String l;
            while ((l = r.readLine()) != null) { l = l.trim(); if (!l.isEmpty()) s.add(l); }
        } finally { r.close(); }
        return s;
    }

    public static boolean ready() { return DIST != null && ALL != null; }

    static String norm(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFKD).replaceAll("\\p{M}+", "");
        return n.toLowerCase(Locale.ROOT);
    }

    /** words of a title, ignoring bracketed credits like "(feat. X)", "[Official Video]", "- Remix" tags */
    static List<String> tokens(String title) {
        String t = norm(title);
        t = t.replaceAll("\\((feat|ft|prod|with|official|lyric|lirik|audio|video|live|remix|version|versi|cover|acoustic|akustik)[^)]*\\)", " ");
        t = t.replaceAll("\\[[^]]*\\]", " ");
        t = t.replaceAll("\\b(feat|ft)\\.?\\s.*$", " ");
        List<String> out = new ArrayList<String>();
        for (String w : t.split("[^a-z']+")) {
            w = w.replace("'", "");
            if (w.length() < 2) continue;
            if (w.equals("official") || w.equals("video") || w.equals("audio") || w.equals("lyrics") || w.equals("mv") || w.equals("remix")
                    || w.equals("live") || w.equals("version") || w.equals("cover") || w.equals("music")) continue;
            out.add(w);
        }
        return out;
    }

    /** original song / album / video / playlist title is Indonesian (or Javanese / regional Indonesian) */
    public static boolean title(String title) {
        if (!ready() || title == null) return false;
        List<String> ws = tokens(title);
        int n = ws.size();
        if (n == 0) return false;
        int d = 0, a = 0, unknownLong = 0;
        for (String w : ws) {
            boolean isD = DIST.contains(w);
            if (isD) d++;
            if (isD || ALL.contains(w)) a++;
            else if (w.length() >= 4) unknownLong++;
        }
        if (d >= 2 && a * 10 >= n * 6) return true;                  // "Genggam Erat Tanganku", "Terbelah Jadi Dua"
        int core = 0;
        for (String w : ws) if (CORE.contains(w)) core++;
        if (d >= 1 && a == n && n <= 5) {                              // "Dua Kursi", "Teh Hijau"
            if (n == 1) return (core == 1 && ws.get(0).length() >= 4) || affixed(ws.get(0));   // "Rindu", "Kehadiranmu"
            return core >= 1;
        }
        if (core >= 1 && n == 2 && unknownLong == 1) return true;     // "Negoro Angin", "Pundhutna Rembulan"
        if (d >= 3) return true;
        return false;
    }

    /** long Indonesian word with typical Indonesian affixes ("Kehadiranmu", "Secukupnya", "Penyangkalan") */
    static boolean affixed(String w) {
        if (w.length() < 7) return false;
        return w.endsWith("mu") || w.endsWith("ku") || w.endsWith("nya") || (w.startsWith("ke") && w.endsWith("an"))
                || (w.startsWith("pe") && w.endsWith("an")) || w.startsWith("meng") || w.startsWith("mem") || w.startsWith("ber")
                || w.startsWith("se") || w.startsWith("ter") || w.startsWith("di") || w.startsWith("musi") || w.startsWith("gemi");
    }

    /** artist / channel name looks Indonesian */
    public static boolean artist(String name) {
        if (name == null) return false;
        String n = norm(name);
        String[] parts = n.split("[^a-z]+");
        int strong = 0, weak = 0;
        for (String p : parts) {
            if (p.length() < 3) continue;
            boolean hit = false;
            for (String t : NAME_TOKENS) if (t.equals(p)) { hit = true; break; }
            if (!hit) for (String s : NAME_SUFFIX) if (p.length() >= s.length() + 3 && p.endsWith(s)) { hit = true; break; }
            if (hit) { if (WEAK_NAMES.contains(p)) weak++; else strong++; }
        }
        return strong >= 1 || weak >= 2;
    }
}
