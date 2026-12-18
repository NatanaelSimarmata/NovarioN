package com.novarion.app.nv;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public final class Nv259ChordRefPure {
    private Nv259ChordRefPure() {}


    public static final class Ref {
        public String key;
        public String mode;
        public String altKey;
        public final List<String> prog = new ArrayList<String>();
        public final Map<String, List<String>> sections =
                new LinkedHashMap<String, List<String>>();
        public int tempo;
        public String source;
        public String wikiTitle;
        public String abKey;
        public double abStrength;


        public boolean trusted;
        public boolean hasKey() { return key != null && key.length() > 0; }
    }


    public static String cleanTitle(String title) {
        if (title == null) return "";
        String s = title.replaceAll("\\[[^\\]]*\\]", " ");
        s = s.replaceAll("(?i)\\((feat\\.|ft\\.|featuring|with|remaster[^)]*|official[^)]*|audio|video|lyrics?|explicit|clean|single version|album version)[^)]*\\)", " ");
        s = s.replaceAll("(?i)\\s+-\\s+(remaster.*|official.*|audio|video|lyrics?.*|single version|album version|radio edit)$", "");
        s = s.replaceAll("\\s+", " ").trim();
        return s.length() == 0 ? title.trim() : s;
    }


    public static String cleanArtist(String artist) {
        if (artist == null) return "";
        String s = artist.split("(?i)\\s+(feat\\.|ft\\.|featuring|with)\\s+")[0];
        s = s.split(",")[0].split(" & ")[0].trim();
        return s;
    }


    public static String norm(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.US);
        return n.replaceAll("[^a-z0-9]+", " ").trim().replaceAll("\\s+", " ");
    }

    static boolean containsWords(String hayNorm, String needleNorm) {
        return needleNorm.length() > 0 && (" " + hayNorm + " ").contains(" " + needleNorm + " ");
    }


    public static boolean wikiAccept(String articleTitle, String extract,
                                     String title, String artist) {
        if (articleTitle == null || extract == null || extract.length() < 80) return false;
        String at = norm(articleTitle.replaceAll("\\([^)]*\\)", " "));
        String tt = norm(cleanTitle(title));
        if (tt.length() == 0 || !(at.equals(tt) || containsWords(at, tt))) return false;
        String low = extract.toLowerCase(Locale.US);
        if (low.contains("may refer to") || low.contains("disambiguation")) return false;
        String head = norm(extract.substring(0, Math.min(900, extract.length())));
        String ar = norm(cleanArtist(artist));
        if (ar.length() > 0 && containsWords(head, ar)) return true;

        if (ar.contains(" ")) {
            String last = ar.substring(ar.lastIndexOf(' ') + 1);
            if (last.length() >= 4 && containsWords(head, last)) return true;
        }
        return head.contains(" song ") || head.contains(" single ");
    }


    static final String NOTE =
            "([A-G])(?:\\s*(♯|#|sharp|♭|b|flat))?";
    static final Pattern KEY_EN = Pattern.compile(
            "(?i)(?:written|composed|set|recorded|performed)?\\s*in\\s+the\\s+key\\s+of\\s+"
            + NOTE + "\\s*(major|minor|dorian|mixolydian|lydian|phrygian|locrian)?");
    static final Pattern KEY_EN2 = Pattern.compile(
            "(?i)(?:original\\s+key|key)\\s+(?:is|was)\\s+(?:in\\s+)?" + NOTE
            + "\\s+(major|minor|dorian|mixolydian|lydian|phrygian|locrian)");
    static final Pattern KEY_ID = Pattern.compile(
            "(?i)(?:kunci(?:\\s+nada)?|nada\\s+dasar)\\s+(?:lagu\\s+ini\\s+)?(?:adalah\\s+|di\\s+)?"
            + NOTE + "\\s*(mayor|minor|major)?");
    static final Pattern MODULATE = Pattern.compile(
            "(?i)modulat\\w*\\s+(?:up\\s+)?to\\s+(?:the\\s+key\\s+of\\s+)?" + NOTE
            + "\\s*(major|minor)?");
    static final Pattern TEMPO = Pattern.compile(
            "(?i)tempo\\s+of\\s+(\\d{2,3})\\s+(?:beats\\s+per\\s+minute|bpm)");

    static String keyName(String letter, String accidental, String modeWord) {
        if (letter == null) return null;
        String root = letter.toUpperCase(Locale.US);
        if (accidental != null) {
            String a = accidental.toLowerCase(Locale.US);
            if (a.equals("#") || a.equals("♯") || a.equals("sharp")) root += "#";
            else if (a.equals("b") || a.equals("♭") || a.equals("flat")) root += "b";
        }
        if (Nv160ChordPure.pc(root) < 0) return null;
        boolean minor = modeWord != null && modeWord.equalsIgnoreCase("minor");
        return root + (minor ? "m" : "");
    }

    static String modeOf(String modeWord) {
        if (modeWord == null) return "major";
        String m = modeWord.toLowerCase(Locale.US);
        if (m.equals("mayor")) return "major";
        return m;
    }


    static List<String> sentences(String text) {
        List<String> out = new ArrayList<String>();
        for (String s : text.replace("\n", " ").split("(?<=[.!?])\\s+")) {
            String t = s.trim();
            if (t.length() > 0) out.add(t);
        }
        return out;
    }


    public static Ref parseWiki(String articleTitle, String extract) {
        Ref r = new Ref();
        r.source = "wikipedia";
        r.wikiTitle = articleTitle;
        if (extract == null) return r;
        Matcher tm = TEMPO.matcher(extract);
        if (tm.find()) { try { r.tempo = Integer.parseInt(tm.group(1)); } catch (Exception ignored) {} }
        int bestScore = -1;
        for (String sent : sentences(extract)) {
            String low = sent.toLowerCase(Locale.US);

            boolean otherVersion = low.contains("cover version") || low.contains("live version")
                    || low.contains("acoustic version") || low.contains("remix");
            for (Pattern p : new Pattern[]{KEY_EN, KEY_EN2, KEY_ID}) {
                Matcher m = p.matcher(sent);
                while (m.find()) {
                    String k = keyName(m.group(1), m.group(2), m.group(3));
                    if (k == null) continue;
                    int score = 0;
                    if (low.contains("song") || low.contains("written") || low.contains("composed")) score += 2;
                    if (low.contains("original")) score += 2;
                    if (otherVersion) score -= 5;
                    if (score > bestScore) {
                        bestScore = score; r.key = k; r.mode = modeOf(m.group(3));
                    }
                }
            }
            Matcher mm = MODULATE.matcher(sent);
            if (mm.find() && r.altKey == null) r.altKey = keyName(mm.group(1), mm.group(2), mm.group(3));
            parseProgressionSentence(r, sent);
        }
        r.trusted = r.hasKey();
        return r;
    }

    static final String[] SECTION_WORDS =
            {"pre-chorus", "prechorus", "chorus", "verse", "bridge", "intro", "outro", "refrain", "hook"};


    static void parseProgressionSentence(Ref r, String sent) {
        String low = sent.toLowerCase(Locale.US);
        if (!low.contains("progression")) return;
        List<String> seq = chordSequence(sent);
        if (seq.size() < 2 && r.hasKey()) seq = romanSequence(sent, r.key);
        if (seq.size() < 2) return;
        String section = null;
        for (String w : SECTION_WORDS) if (low.contains(w)) { section = w.replace("-", ""); break; }
        if (section != null && !r.sections.containsKey(section)) r.sections.put(section, seq);
        else if (r.prog.isEmpty()) r.prog.addAll(seq);
    }


    static List<String> chordSequence(String sent) {
        List<String> best = new ArrayList<String>();

        Pattern run = Pattern.compile(
                "\\b[A-G](?:#|b|♯|♭)?(?:maj7|m7b5|m7|m|dim7|dim|aug|sus4|sus2|add9|7|6|9)?(?:/[A-G](?:#|b)?)?"
                + "(?:\\s*(?:–|—|-|,|/)\\s*[A-G](?:#|b|♯|♭)?(?:maj7|m7b5|m7|m|dim7|dim|aug|sus4|sus2|add9|7|6|9)?(?:/[A-G](?:#|b)?)?)+");
        Matcher m = run.matcher(sent.replace("♯", "#").replace("♭", "b"));
        while (m.find()) {
            List<String> seq = new ArrayList<String>();
            for (String tok : m.group().split("\\s*(?:–|—|-|,|/)\\s*")) {
                Nv160ChordPure.Chord ch = Nv160ChordPure.parse(tok.trim());
                if (ch != null) seq.add(ch.name());
            }
            if (seq.size() >= 2 && seq.size() <= 8 && seq.size() > best.size()) best = seq;
        }
        return best;
    }


    static List<String> romanSequence(String sent, String key) {
        Nv160ChordPure.Chord k = Nv160ChordPure.parse(key);
        if (k == null) return new ArrayList<String>();
        boolean minorKey = Nv160ChordPure.isMinorQuality(k.quality);
        Pattern run = Pattern.compile(
                "\\b[b♭#♯]?(?:VII|VI|IV|V|III|II|I|vii|vi|iv|v|iii|ii|i)°?"
                + "(?:\\s*(?:–|—|-|,)\\s*[b♭#♯]?(?:VII|VI|IV|V|III|II|I|vii|vi|iv|v|iii|ii|i)°?)+");
        Matcher m = run.matcher(sent);
        List<String> best = new ArrayList<String>();
        while (m.find()) {
            List<String> seq = new ArrayList<String>();
            for (String tok : m.group().split("\\s*(?:–|—|-|,)\\s*")) {
                String c = romanChord(tok.trim(), k.root, minorKey, k.flat);
                if (c != null) seq.add(c);
            }
            if (seq.size() >= 2 && seq.size() > best.size()) best = seq;
        }
        return best;
    }

    static String romanChord(String tok, int tonicPc, boolean minorKey, boolean flat) {
        if (tok.length() == 0) return null;
        int alter = 0; String t = tok;
        if (t.charAt(0) == 'b' || t.charAt(0) == '♭') { alter = -1; t = t.substring(1); }
        else if (t.charAt(0) == '#' || t.charAt(0) == '♯') { alter = 1; t = t.substring(1); }
        boolean dim = t.endsWith("°");
        if (dim) t = t.substring(0, t.length() - 1);
        boolean upper = t.equals(t.toUpperCase(Locale.US));
        int degree;
        String u = t.toUpperCase(Locale.US);
        if (u.equals("I")) degree = 1; else if (u.equals("II")) degree = 2;
        else if (u.equals("III")) degree = 3; else if (u.equals("IV")) degree = 4;
        else if (u.equals("V")) degree = 5; else if (u.equals("VI")) degree = 6;
        else if (u.equals("VII")) degree = 7; else return null;
        int[] majorSteps = {0, 2, 4, 5, 7, 9, 11};
        int[] minorSteps = {0, 2, 3, 5, 7, 8, 10};
        int pc = tonicPc + (minorKey ? minorSteps : majorSteps)[degree - 1] + alter;
        String q = dim ? "dim" : (upper ? "" : "m");
        return Nv160ChordPure.noteName(pc, flat) + q;
    }


    public static String abKeyName(String keyKey, String keyScale) {
        if (keyKey == null || keyScale == null) return null;
        String root = keyKey.trim().replace("♯", "#").replace("♭", "b");
        if (root.length() == 0 || Nv160ChordPure.pc(root) < 0) return null;
        root = Character.toUpperCase(root.charAt(0)) + root.substring(1);
        return root + (keyScale.trim().equalsIgnoreCase("minor") ? "m" : "");
    }


    public static final class Cand {
        public String mbid, title, artist;
        public long lengthMs; public int score;
        public Cand(String mbid, String title, String artist, long lengthMs, int score) {
            this.mbid = mbid; this.title = title; this.artist = artist;
            this.lengthMs = lengthMs; this.score = score;
        }
    }


    public static Cand chooseRecording(List<Cand> cands, String title, String artist, int durationSec) {
        if (cands == null) return null;
        String tt = norm(cleanTitle(title)), ar = norm(cleanArtist(artist));
        Cand best = null; int bestScore = -1;
        for (Cand c : cands) {
            if (c == null || c.mbid == null) continue;
            String ct = norm(c.title), ca = norm(c.artist);
            String rawLow = c.title == null ? "" : c.title.toLowerCase(Locale.US);
            boolean variant = rawLow.contains("live") || rawLow.contains("remix")
                    || rawLow.contains("karaoke") || rawLow.contains("instrumental")
                    || rawLow.contains("acoustic") || rawLow.contains("cover");
            if (variant && !norm(title).contains("live") && !norm(title).contains("remix")) continue;
            int s = c.score;
            if (ct.equals(tt)) s += 40; else if (containsWords(ct, tt)) s += 15; else continue;
            if (ar.length() > 0) {
                if (containsWords(ca, ar) || containsWords(ar, ca)) s += 30;
                else if (ar.contains(" ") && containsWords(ca, ar.substring(ar.lastIndexOf(' ') + 1))) s += 10;
                else continue;
            }
            if (durationSec > 0 && c.lengthMs > 0) {
                long diff = Math.abs(c.lengthMs / 1000 - durationSec);
                if (diff <= 3) s += 25; else if (diff <= 8) s += 8; else if (diff > 20) s -= 40;
            }
            if (s > bestScore) { bestScore = s; best = c; }
        }
        return bestScore >= 100 ? best : null;
    }


    public static Ref merge(Ref wiki, String abKey, double abStrength, int abTempo) {
        Ref r = wiki != null ? wiki : new Ref();
        if (abKey != null) {
            r.abKey = abKey; r.abStrength = abStrength;
            if (!r.hasKey()) {
                r.key = abKey;
                r.mode = abKey.endsWith("m") ? "minor" : "major";
                r.source = "acousticbrainz";
                r.trusted = false;
            } else {
                r.source = "wikipedia+acousticbrainz";


            }
        }
        if (r.tempo <= 0 && abTempo > 0) r.tempo = abTempo;
        if (r.source == null) r.source = "none";
        return r;
    }


    public static String noteCode(Ref r) {
        if (r == null || !r.hasKey()) return "none";
        return (r.source != null && r.source.startsWith("wikipedia") ? "wiki:" : "ab:") + r.key;
    }


    public static String grounding(Ref r) {
        if (r == null || !r.hasKey()) return null;
        StringBuilder b = new StringBuilder();
        boolean wiki = r.source != null && r.source.startsWith("wikipedia");
        b.append("WEB REFERENCE (looked up before asking you; ");
        b.append(wiki ? "key stated by Wikipedia for this song" :
                "key estimated by AcousticBrainz audio analysis of this recording");
        b.append("):\n");
        if (wiki) {
            b.append("- ORIGINAL KEY: ").append(r.key);
            if (r.mode != null && !r.mode.equals("major") && !r.mode.equals("minor"))
                b.append(" (").append(r.mode).append(" mode)");
            b.append(". This is the recording's real key. Your KEY line and every chord MUST be in ")
             .append(r.key).append(" — same tonic, same mode, same flat/sharp spelling. ")
             .append("If the progression you remember is in a different key, it is a transposed ")
             .append("capo/easy version: transpose it into ").append(r.key)
             .append(" (keep its section differences) instead of answering in the remembered key. ")
             .append("The relative major/minor of ").append(r.key)
             .append(" is NOT an acceptable substitute for the stated tonic/mode.\n");
        } else {
            b.append("- ESTIMATED KEY: ").append(r.key)
             .append(" (audio analysis; may confuse relative major/minor or a modal centre). ")
             .append("Use it as your starting point and verify the tonic/mode against where the ")
             .append("bass and melody resolve; do not answer in a transposed capo/easy key.\n");
        }
        if (r.altKey != null)
            b.append("- The song modulates to ").append(r.altKey).append(" (state where it happens).\n");
        if (!r.prog.isEmpty())
            b.append("- Sourced main progression: ").append(join(r.prog))
             .append(" (in playing order; sections may still differ — verse/pre-chorus often ")
             .append("drop or change the last chord, do not flatten every section into this loop).\n");
        for (Map.Entry<String, List<String>> e : r.sections.entrySet())
            b.append("- Sourced ").append(e.getKey()).append(" progression: ")
             .append(join(e.getValue())).append(".\n");
        if (r.tempo > 0) b.append("- Tempo about ").append(r.tempo).append(" bpm.\n");
        return b.toString();
    }

    static String join(List<String> l) {
        StringBuilder b = new StringBuilder();
        for (String x : l) { if (b.length() > 0) b.append(","); b.append(x); }
        return b.toString();
    }
}
