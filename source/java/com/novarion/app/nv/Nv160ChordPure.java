package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


public final class Nv160ChordPure {
    private Nv160ChordPure() {}


    public static final int MODE_MUDAH = 0, MODE_KUNCI_C = 1, MODE_ASLI = 2;
    public static final int INST_PIANO = 0, INST_GUITAR = 1;


    public static int normalizeInstrument(int inst) {
        return inst == INST_GUITAR ? INST_GUITAR : INST_PIANO;
    }


    public static int otherInstrument(int inst) {
        return normalizeInstrument(inst) == INST_GUITAR ? INST_PIANO : INST_GUITAR;
    }


    public static final class State {
        public int mode = MODE_ASLI;
        public int transpos = 0;
        public int capo = 0;
        public boolean simplify = false;
        public int instrument = INST_PIANO;
    }


    static final String[] SHARP = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};
    static final String[] FLAT  = {"C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B"};

    public static int pc(String note) {
        if (note == null || note.length() == 0) return -1;
        int base;
        switch (Character.toUpperCase(note.charAt(0))) {
            case 'C': base = 0; break;
            case 'D': base = 2; break;
            case 'E': base = 4; break;
            case 'F': base = 5; break;
            case 'G': base = 7; break;
            case 'A': base = 9; break;
            case 'B': base = 11; break;
            default: return -1;
        }
        if (note.length() > 1) {
            char a = note.charAt(1);
            if (a == '#' || a == '♯') base++;
            else if (a == 'b' || a == '♭') base--;
            else return -1;
        }
        return ((base % 12) + 12) % 12;
    }


    public static String noteName(int pc, boolean flat) {
        int p = ((pc % 12) + 12) % 12;
        return flat ? FLAT[p] : SHARP[p];
    }

    static boolean prefersFlat(String root) {
        if (root == null) return false;
        if (root.indexOf('b') >= 0 || root.indexOf('♭') >= 0) return true;
        return root.equals("F") || root.equals("Bb") || root.equals("Eb") || root.equals("Ab")
                || root.equals("Db") || root.equals("Gb");
    }


    public static final class Chord {
        public int root; public String quality = ""; public int bass = -1; public boolean flat;
        public String name() {
            String s = noteName(root, flat) + quality;
            if (bass >= 0) s += "/" + noteName(bass, flat);
            return s;
        }
    }


    static final String[] QUALITIES = {
            "mMaj7", "mmaj7", "m7b5", "ø7", "dim7", "aug7", "maj7", "Maj7", "M7", "add11", "add9",
            "sus2", "sus4", "sus", "7sus4", "7sus2", "m9", "m11", "m13", "maj9", "9", "11", "13",
            "m7", "7", "6", "m6", "dim", "aug", "°", "+", "m", "min", "5", ""
    };


    public static Chord parse(String s) {
        if (s == null) return null;
        s = s.trim().replace("♯", "#").replace("♭", "b").replace(" ", "");
        if (s.length() == 0 || s.length() > 12) return null;
        char c0 = Character.toUpperCase(s.charAt(0));
        if (c0 < 'A' || c0 > 'G') return null;
        int i = 1;
        if (i < s.length() && (s.charAt(i) == '#' || s.charAt(i) == 'b')) i++;
        String root = c0 + s.substring(1, i);
        int rpc = pc(root);
        if (rpc < 0) return null;
        String rest = s.substring(i);
        String bassPart = null;
        int slash = rest.indexOf('/');
        if (slash >= 0) { bassPart = rest.substring(slash + 1); rest = rest.substring(0, slash); }
        String q = null;
        for (String cand : QUALITIES) if (rest.equals(cand)) { q = cand; break; }
        if (q == null) return null;
        Chord ch = new Chord();
        ch.root = rpc;
        ch.quality = normQuality(q);
        ch.flat = prefersFlat(root);
        if (bassPart != null) {
            if (bassPart.length() == 0 || bassPart.length() > 2) return null;
            char b0 = Character.toUpperCase(bassPart.charAt(0));
            if (b0 < 'A' || b0 > 'G') return null;
            ch.bass = pc(b0 + bassPart.substring(1));
            if (ch.bass < 0) return null;
        }
        return ch;
    }

    static String normQuality(String q) {
        if (q.equals("min")) return "m";
        if (q.equals("Maj7") || q.equals("M7")) return "maj7";
        if (q.equals("mmaj7")) return "mMaj7";
        if (q.equals("ø7")) return "m7b5";
        if (q.equals("°")) return "dim";
        if (q.equals("+")) return "aug";
        if (q.equals("sus")) return "sus4";
        return q;
    }

    public static boolean isChord(String s) { return parse(s) != null; }


    public static String transpose(String name, int semis) {
        Chord ch = parse(name);
        if (ch == null || semis == 0) return name;
        ch.root = ((ch.root + semis) % 12 + 12) % 12;
        if (ch.bass >= 0) ch.bass = ((ch.bass + semis) % 12 + 12) % 12;

        if (!ch.flat && (ch.root == 10 || ch.root == 3 || ch.root == 8)) ch.flat = true;
        return ch.name();
    }


    public static String simplify(String name) {
        Chord ch = parse(name);
        if (ch == null) return name;
        ch.quality = simplifyQuality(ch.quality);
        return ch.name();
    }

    static String simplifyQuality(String q) {
        if (q.startsWith("m") && !q.equals("maj7") && !q.equals("maj9")) {
            if (q.equals("m7b5") || q.equals("mMaj7")) return "m";
            return "m";
        }
        if (q.equals("dim7")) return "dim";
        if (q.equals("aug7")) return "aug";
        if (q.equals("dim") || q.equals("aug") || q.equals("5")) return q;
        return "";
    }

    public static boolean isMinorQuality(String q) {
        return q != null && q.startsWith("m") && !q.equals("maj7") && !q.equals("maj9");
    }


    public static String display(String original, State st) {
        String s = st.simplify ? simplify(original) : original;
        int shift = st.transpos - (st.instrument == INST_GUITAR ? st.capo : 0);
        return transpose(s, shift);
    }


    public static String soundingKey(String key, State st) {
        return transpose(key, st.transpos);
    }


    public static String pill(State st, String key) {
        StringBuilder b = new StringBuilder();
        if (st.mode == MODE_MUDAH) b.append("Versi mudah");
        else if (st.mode == MODE_KUNCI_C) b.append("Kunci C");
        else b.append("Versi asli");
        if (st.instrument == INST_GUITAR && st.capo > 0) b.append(" · Capo ").append(st.capo);
        if (st.transpos != 0 && st.mode == MODE_ASLI)
            b.append(" · Transpos ").append(st.transpos > 0 ? "+" : "").append(st.transpos);
        b.append(" · Kunci dasar: ").append(soundingKey(key, st));
        return b.toString();
    }


    public static int shiftToC(String key) {
        Chord k = parse(key);
        if (k == null) return 0;
        int target = isMinorQuality(k.quality) ? 9 : 0;
        int d = ((target - k.root) % 12 + 12) % 12;
        return d > 6 ? d - 12 : d;
    }


    static final String[] EASY = {"C", "D", "E", "G", "A", "Am", "Dm", "Em", "A7", "D7", "E7", "G7", "B7", "Cadd9", "Gadd9", "Dsus2", "Dsus4", "Asus2", "Asus4", "Em7", "Am7", "Dm7"};

    static boolean isEasy(String chord) {
        for (String e : EASY) if (e.equals(chord)) return true;
        return false;
    }


    public static int mudahCapo(List<String> chords) {
        int bestCapo = 0, bestScore = Integer.MAX_VALUE;
        for (int capo = 0; capo <= 7; capo++) {
            int hard = 0;
            for (String c : chords) {
                String shape = transpose(simplify(c), -capo);
                if (!isEasy(shape)) hard++;
            }
            int score = hard * 10 + capo;
            if (score < bestScore) { bestScore = score; bestCapo = capo; }
        }
        return bestCapo;
    }


    public static void applyMode(State st, int mode, String key, List<String> chords) {
        st.mode = mode;
        if (mode == MODE_ASLI) { st.transpos = 0; st.capo = 0; st.simplify = false; }
        else if (mode == MODE_KUNCI_C) { st.transpos = shiftToC(key); st.capo = 0; st.simplify = false; }
        else { st.transpos = 0; st.capo = mudahCapo(chords); st.simplify = true; }
    }


    public static final class Diagram {
        public int[] frets; public int baseFret = 1;
        Diagram(int[] f, int b) { frets = f; baseFret = b; }
    }

    static final Map<String, int[]> OPEN = new LinkedHashMap<String, int[]>();
    static {

        OPEN.put("C",      new int[]{-1, 3, 2, 0, 1, 0});
        OPEN.put("D",      new int[]{-1, -1, 0, 2, 3, 2});
        OPEN.put("E",      new int[]{0, 2, 2, 1, 0, 0});
        OPEN.put("F",      new int[]{1, 3, 3, 2, 1, 1});
        OPEN.put("G",      new int[]{3, 2, 0, 0, 0, 3});
        OPEN.put("A",      new int[]{-1, 0, 2, 2, 2, 0});
        OPEN.put("Am",     new int[]{-1, 0, 2, 2, 1, 0});
        OPEN.put("Dm",     new int[]{-1, -1, 0, 2, 3, 1});
        OPEN.put("Em",     new int[]{0, 2, 2, 0, 0, 0});
        OPEN.put("A7",     new int[]{-1, 0, 2, 0, 2, 0});
        OPEN.put("B7",     new int[]{-1, 2, 1, 2, 0, 2});
        OPEN.put("C7",     new int[]{-1, 3, 2, 3, 1, 0});
        OPEN.put("D7",     new int[]{-1, -1, 0, 2, 1, 2});
        OPEN.put("E7",     new int[]{0, 2, 0, 1, 0, 0});
        OPEN.put("G7",     new int[]{3, 2, 0, 0, 0, 1});
        OPEN.put("Am7",    new int[]{-1, 0, 2, 0, 1, 0});
        OPEN.put("Bm7",    new int[]{-1, 2, 0, 2, 0, 2});
        OPEN.put("Dm7",    new int[]{-1, -1, 0, 2, 1, 1});
        OPEN.put("Em7",    new int[]{0, 2, 0, 0, 0, 0});
        OPEN.put("Cmaj7",  new int[]{-1, 3, 2, 0, 0, 0});
        OPEN.put("Dmaj7",  new int[]{-1, -1, 0, 2, 2, 2});
        OPEN.put("Fmaj7",  new int[]{-1, -1, 3, 2, 1, 0});
        OPEN.put("Gmaj7",  new int[]{3, 2, 0, 0, 0, 2});
        OPEN.put("Amaj7",  new int[]{-1, 0, 2, 1, 2, 0});
        OPEN.put("Dsus2",  new int[]{-1, -1, 0, 2, 3, 0});
        OPEN.put("Dsus4",  new int[]{-1, -1, 0, 2, 3, 3});
        OPEN.put("Asus2",  new int[]{-1, 0, 2, 2, 0, 0});
        OPEN.put("Asus4",  new int[]{-1, 0, 2, 2, 3, 0});
        OPEN.put("Esus4",  new int[]{0, 2, 2, 2, 0, 0});
        OPEN.put("Gsus4",  new int[]{3, 3, 0, 0, 1, 3});
        OPEN.put("Csus2",  new int[]{-1, 3, 0, 0, 1, 3});
        OPEN.put("Csus4",  new int[]{-1, 3, 3, 0, 1, 1});
        OPEN.put("Cadd9",  new int[]{-1, 3, 2, 0, 3, 3});
        OPEN.put("Gadd9",  new int[]{3, 2, 0, 0, 0, 5});
        OPEN.put("Dadd9",  new int[]{-1, -1, 0, 2, 3, 0});
        OPEN.put("Aadd9",  new int[]{-1, 0, 2, 4, 2, 0});
        OPEN.put("E5",     new int[]{0, 2, 2, -1, -1, -1});
        OPEN.put("A5",     new int[]{-1, 0, 2, 2, -1, -1});
        OPEN.put("D5",     new int[]{-1, -1, 0, 2, 3, -1});
        OPEN.put("G5",     new int[]{3, 5, 5, -1, -1, -1});
        OPEN.put("C5",     new int[]{-1, 3, 5, 5, -1, -1});
        OPEN.put("Edim",   new int[]{-1, -1, 2, 3, 2, -1});
        OPEN.put("Adim",   new int[]{-1, 0, 1, 2, 1, -1});
        OPEN.put("Ddim",   new int[]{-1, -1, 0, 1, 3, 1});
        OPEN.put("Eaug",   new int[]{0, 3, 2, 1, 1, 0});
        OPEN.put("Caug",   new int[]{-1, 3, 2, 1, 1, 0});
        OPEN.put("Gaug",   new int[]{3, 2, 1, 0, 0, 3});
        OPEN.put("Fm",     new int[]{1, 3, 3, 1, 1, 1});
        OPEN.put("Gm",     new int[]{3, 5, 5, 3, 3, 3});
        OPEN.put("Bm",     new int[]{-1, 2, 4, 4, 3, 2});
        OPEN.put("Cm",     new int[]{-1, 3, 5, 5, 4, 3});
        OPEN.put("F#m",    new int[]{2, 4, 4, 2, 2, 2});
        OPEN.put("C#m",    new int[]{-1, 4, 6, 6, 5, 4});
        OPEN.put("G#m",    new int[]{4, 6, 6, 4, 4, 4});
    }


    public static Diagram guitarDiagram(String name) {
        Chord ch = parse(name);
        if (ch == null) return null;
        int[] open = OPEN.get(ch.name());
        if (open != null) return new Diagram(open.clone(), 1);
        String q = ch.quality;
        if (q.equals("") || q.equals("m") || q.equals("7") || q.equals("m7")) {

            int eFret = ((ch.root - 4) % 12 + 12) % 12;
            int aFret = ((ch.root - 9) % 12 + 12) % 12;
            if (eFret == 0) eFret = 12;
            if (aFret == 0) aFret = 12;
            if (eFret <= aFret) {
                int[] shape = q.equals("") ? new int[]{0, 2, 2, 1, 0, 0}
                        : q.equals("m") ? new int[]{0, 2, 2, 0, 0, 0}
                        : q.equals("7") ? new int[]{0, 2, 0, 1, 0, 0}
                        : new int[]{0, 2, 0, 0, 0, 0};
                return barre(shape, eFret);
            } else {
                int[] shape = q.equals("") ? new int[]{-1, 0, 2, 2, 2, 0}
                        : q.equals("m") ? new int[]{-1, 0, 2, 2, 1, 0}
                        : q.equals("7") ? new int[]{-1, 0, 2, 0, 2, 0}
                        : new int[]{-1, 0, 2, 0, 1, 0};
                return barre(shape, aFret);
            }
        }
        String simp = simplify(name);
        if (!simp.equals(name)) return guitarDiagram(simp);
        return null;
    }

    static Diagram barre(int[] shape, int fret) {
        int[] f = new int[6];
        for (int i = 0; i < 6; i++) f[i] = shape[i] < 0 ? -1 : shape[i] + 1;
        return new Diagram(f, fret);
    }


    public static int[] pianoIntervals(String quality) {
        if (quality == null) quality = "";
        if (quality.equals("m")) return new int[]{0, 3, 7};
        if (quality.equals("dim")) return new int[]{0, 3, 6};
        if (quality.equals("aug")) return new int[]{0, 4, 8};
        if (quality.equals("5")) return new int[]{0, 7};
        if (quality.equals("sus2")) return new int[]{0, 2, 7};
        if (quality.equals("sus4") || quality.equals("sus")) return new int[]{0, 5, 7};
        if (quality.equals("7")) return new int[]{0, 4, 7, 10};
        if (quality.equals("maj7")) return new int[]{0, 4, 7, 11};
        if (quality.equals("m7")) return new int[]{0, 3, 7, 10};
        if (quality.equals("mMaj7")) return new int[]{0, 3, 7, 11};
        if (quality.equals("m7b5")) return new int[]{0, 3, 6, 10};
        if (quality.equals("dim7")) return new int[]{0, 3, 6, 9};
        if (quality.equals("6")) return new int[]{0, 4, 7, 9};
        if (quality.equals("m6")) return new int[]{0, 3, 7, 9};
        if (quality.equals("add9")) return new int[]{0, 4, 7, 14};
        if (quality.equals("add11")) return new int[]{0, 4, 7, 17};
        if (quality.equals("9")) return new int[]{0, 4, 7, 10, 14};
        if (quality.equals("m9")) return new int[]{0, 3, 7, 10, 14};
        if (quality.equals("maj9")) return new int[]{0, 4, 7, 11, 14};
        if (quality.equals("11")) return new int[]{0, 4, 7, 10, 14, 17};
        if (quality.equals("m11")) return new int[]{0, 3, 7, 10, 14, 17};
        if (quality.equals("13")) return new int[]{0, 4, 7, 10, 14, 21};
        if (quality.equals("m13")) return new int[]{0, 3, 7, 10, 14, 21};
        if (quality.equals("7sus4")) return new int[]{0, 5, 7, 10};
        if (quality.equals("7sus2")) return new int[]{0, 2, 7, 10};
        if (quality.equals("aug7")) return new int[]{0, 4, 8, 10};
        return new int[]{0, 4, 7};
    }


    public static int[] pianoPcs(String name) {
        Chord ch = parse(name);
        if (ch == null) return new int[0];
        int[] iv = pianoIntervals(ch.quality);
        List<Integer> out = new ArrayList<Integer>();
        if (ch.bass >= 0) out.add(ch.bass);
        for (int i : iv) {
            int p = (ch.root + i) % 12;
            if (!out.contains(p)) out.add(p);
        }
        int[] r = new int[out.size()];
        for (int i = 0; i < r.length; i++) r[i] = out.get(i);
        return r;
    }


    public static String pianoNotes(String name) {
        Chord ch = parse(name);
        if (ch == null) return "";
        StringBuilder b = new StringBuilder();
        for (int p : pianoPcs(name)) {
            if (b.length() > 0) b.append(' ');
            b.append(noteName(p, ch.flat));
        }
        return b.toString();
    }


    public static final class Place {
        public String chord; public int word;


        public boolean filled;
        public Place(String c, int w) { chord = c; word = w; }
    }


    public static final class Sheet {
        public String key = "C";
        public final List<String> intro = new ArrayList<String>();

        public final List<String> prog = new ArrayList<String>();
        public final Map<Integer, List<Place>> lines = new LinkedHashMap<Integer, List<Place>>();


        public final Map<String, List<String>> sections = new LinkedHashMap<String, List<String>>();


        public String refNote;
        public boolean empty() { return intro.isEmpty() && prog.isEmpty() && lines.isEmpty(); }

        public List<String> usedChords() {
            List<String> out = new ArrayList<String>();
            for (String c : intro) if (!out.contains(c)) out.add(c);
            for (String c : prog) if (!out.contains(c)) out.add(c);
            for (List<String> sec : sections.values())
                for (String c : sec) if (!out.contains(c)) out.add(c);
            List<Integer> idx = new ArrayList<Integer>(lines.keySet());
            java.util.Collections.sort(idx);
            for (int i : idx) for (Place p : lines.get(i)) if (!out.contains(p.chord)) out.add(p.chord);
            return out;
        }
    }


    public static String aiPrompt(String title, String artist, List<String> lyricLines) {
        StringBuilder b = new StringBuilder();
        b.append("You are a chord-sheet expert. Give the guitar/piano chords for this song in its ORIGINAL key, ");
        b.append("placed on the lyric lines below. If you do not know this exact song, give your best musical estimate ");
        b.append("from the title/artist/lyrics and still answer in the format.\n");
        b.append("Song: ").append(title == null ? "-" : title);
        if (artist != null && artist.length() > 0) b.append(" — ").append(artist);
        b.append("\n\nLyric lines (numbered):\n");
        int n = Math.min(lyricLines.size(), 120);
        for (int i = 0; i < n; i++) b.append(i).append(": ").append(lyricLines.get(i)).append('\n');
        b.append("\nAnswer ONLY in this exact format, no explanations, no markdown:\n");
        b.append("KEY: <original key, e.g. D or Am>\n");
        b.append("INTRO: <comma-separated intro chords, or - if none>\n");
        b.append("Then one line per lyric line that has a chord change: <lineNumber>|<Chord>@<wordIndex>[,<Chord>@<wordIndex>...]\n");
        b.append("wordIndex is 0-based within that lyric line. Use standard chord names (D, Dsus4, Bm7, F#m, Bb, Cadd9). ");
        b.append("Only mark chord CHANGES; do not repeat the same chord on every line. Cover the whole song.\n");
        return b.toString();
    }


    public static Sheet parseAiSheet(String text, int lyricLineCount) {
        if (text == null) return null;
        Sheet sh = new Sheet();
        boolean haveKey = false;
        for (String raw : text.replace("\r", "").split("\n")) {
            String line = raw.trim().replace("`", "");
            if (line.length() == 0) continue;
            String up = line.toUpperCase(Locale.US);
            if (up.startsWith("KEY:")) {
                String k = line.substring(4).trim().split("\\s+")[0];
                Chord kc = parse(k);
                if (kc != null) { sh.key = kc.name(); haveKey = true; }
                continue;
            }
            if (up.startsWith("INTRO:")) {
                String rest = line.substring(6).trim();
                if (!rest.equals("-")) for (String c : rest.split("[,\\s]+")) {
                    Chord cc = parse(c);
                    if (cc != null) sh.intro.add(cc.name());
                }
                continue;
            }
            int bar = line.indexOf('|');
            if (bar <= 0) continue;
            int lineIdx;
            try { lineIdx = Integer.parseInt(line.substring(0, bar).trim()); }
            catch (NumberFormatException e) { continue; }
            if (lineIdx < 0 || (lyricLineCount > 0 && lineIdx >= lyricLineCount)) continue;
            List<Place> places = new ArrayList<Place>();
            for (String tok : line.substring(bar + 1).split(",")) {
                tok = tok.trim();
                if (tok.length() == 0) continue;
                String chordPart = tok; int word = 0;
                int at = tok.lastIndexOf('@');
                if (at > 0) {
                    chordPart = tok.substring(0, at);
                    try { word = Math.max(0, Integer.parseInt(tok.substring(at + 1).trim())); }
                    catch (NumberFormatException e) { word = 0; }
                }
                Chord cc = parse(chordPart);
                if (cc != null) places.add(new Place(cc.name(), word));
            }
            if (!places.isEmpty()) sh.lines.put(lineIdx, places);
        }
        if (sh.empty() || !haveKey) return null;
        return sh;
    }


    public static String serialize(Sheet sh) {
        StringBuilder b = new StringBuilder();
        b.append("v1\nKEY: ").append(sh.key).append('\n');
        b.append("INTRO: ").append(sh.intro.isEmpty() ? "-" : join(sh.intro, ",")).append('\n');
        List<Integer> idx = new ArrayList<Integer>(sh.lines.keySet());
        java.util.Collections.sort(idx);
        for (int i : idx) {
            b.append(i).append('|');
            List<Place> ps = sh.lines.get(i);
            for (int j = 0; j < ps.size(); j++) {
                if (j > 0) b.append(',');
                b.append(ps.get(j).chord).append('@').append(ps.get(j).word);
            }
            b.append('\n');
        }
        return b.toString();
    }

    public static Sheet deserialize(String s, int lyricLineCount) {
        if (s == null || !s.startsWith("v1\n")) return null;
        return parseAiSheet(s.substring(3), lyricLineCount);
    }

    static String join(List<String> l, String sep) {
        StringBuilder b = new StringBuilder();
        for (String x : l) { if (b.length() > 0) b.append(sep); b.append(x); }
        return b.toString();
    }
}
