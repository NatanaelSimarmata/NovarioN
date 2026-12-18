package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * NovarioN 1.23 r12 (worker chord) — synced-lyrics chord placement + coverage core.
 *
 * Nova r11 feedback: (1) "Kenapa chord terpisah dengan lirik? Justru buat lirik baru?"
 * — the Chord view must render the song's EXISTING synced lyric lines (same
 * currentLyrics source + timing as the lyrics screen; unsynced lines when that is all
 * there is) and the AI supplies chord placements keyed to those line indices ONLY.
 * Any lyric text the AI returns is discarded here, never rendered. (2) Photo
 * r12-chord-coverage.jpg (Blinding Lights): intro chords only, every lyric line bare.
 * Root causes fixed: the r9 prompt said "only mark chord CHANGES", an intro-only
 * answer was accepted as a finished sheet and cached forever (cache v1), and plain
 * (unsynced) lyrics parsed to zero lines. (3) Famous songs sometimes got no chord at
 * all: the r9 parser required an exact KEY line and one exact line format, with no
 * retry.
 *
 * This class is the pure (no Android, VM-tested in qa163/chord) half:
 *  - prompts that demand a chord on EVERY numbered existing line (ranges allowed),
 *    forbid returning lyric text, and a simpler second-attempt prompt;
 *  - a tolerant parser (markdown, KEY variants incl. "F minor", missing KEY inferred
 *    from the first chord, "0|Fm Ab", "0: Fm", ranges "0-3|Fm@0", PROG progression,
 *    [Chord]-over-lyrics fallback mapped by order with the lyric text discarded);
 *  - coverage measurement + merge of two attempts;
 *  - fill(): every eligible lyric line ends up with a chord above it — exact-repeat
 *    lines copy their earlier placements (chorus), an intro/progression-only sheet
 *    cycles its progression line by line, otherwise the chord in effect is carried
 *    forward (standard chord-sheet semantics: a chord lasts until it changes).
 *    Filled placements are flagged Place.filled so the UI can draw them paler; the
 *    "Chord dibuat AI, bisa tidak akurat" label always shows regardless;
 *  - cache v2 with a lyric-lines fingerprint: v1 caches (incl. intro-only ones like
 *    the photo) and caches made against different lyric lines are ignored and
 *    regenerate on the next explicit "Buat chord dengan AI" tap (no silent AI spend);
 *  - plainLines(): unsynced lyric text -> lines (stamps/metadata stripped).
 *
 * Piano and guitar share this sheet; instrument transforms/diagrams stay in
 * Nv160ChordPure / Nv160Chord and are untouched.
 */
public final class Nv163ChordPure {
    private Nv163ChordPure() {}

    public static final int MAX_PROMPT_LINES = 200;

    /** 258: prompt/validation version. Bumped whenever the prompt or the quality
     *  gate changes materially; caches written by an older version are ignored
     *  (deserialize) so a bad sheet — e.g. the uniform Fm-Ab-Eb-Bbm stamp Nova
     *  photographed on Teardrop — regenerates instead of being shown forever.
     *  259: v4 = web-reference grounding (Wikipedia/AcousticBrainz key looked up
     *  before the AI, Nv259ChordRef) + key validation/correction; v3 sheets —
     *  incl. Nova's Am Treat You Better capo sheet — regenerate too. */
    public static final int PROMPT_VERSION = 4;

    // ================================================================== prompts
    /**
     * Attempt 1. The numbered lines are the song's existing (synced or plain) lyrics;
     * the AI must not rewrite or return them — placements by line index only, and
     * every line covered (repeat the current chord; ranges compress repeats).
     */
    public static String aiPrompt(String title, String artist, List<String> lyricLines) {
        return aiPrompt(title, artist, lyricLines, null);
    }

    /** 259: grounding = Nv259ChordRefPure.grounding(ref) or null (no web reference). */
    public static String aiPrompt(String title, String artist, List<String> lyricLines,
                                  String grounding) {
        StringBuilder b = new StringBuilder();
        b.append("You are a chord-sheet expert. The song below already has lyrics in the app; ");
        b.append("your ONLY job is to say which chord starts where on each numbered lyric line, in the song's ORIGINAL key. ");
        b.append("Do NOT rewrite, translate or return any lyric text. If you know this song, use its real chords from the recording; ");
        b.append("if not, give your best musical estimate from the title/artist/lyrics and still answer in the format. Never refuse.\n");
        // 258 Nova (Teardrop): the old prompt's own format example was a concrete
        // 4-chord progression, and the model stamped that exact sequence on every
        // line. Examples below are therefore abstract placeholders only, and the
        // anti-stamp rules are explicit. No chord-site scraping is involved: this
        // is the model's own recall/estimate, labelled AI in the UI.
        b.append("ACCURACY RULES:\n");
        b.append("(1) KEY FIRST: determine the ORIGINAL key/tonal centre of the real recording before anything else. ");
        b.append("Distinguish relative major from relative minor and modal centres by where the bass and melody resolve, ");
        b.append("not merely by which chords appear; a shared chord collection does not make the relative minor the key.\n");
        b.append("(2) SECTIONS NEXT: recall the real progression of each section separately (intro, verse, pre-chorus, chorus, bridge, outro). ");
        b.append("Sections often differ — a chorus lift, a pre-chorus climb, a bridge change, an end-of-phrase turnaround. ");
        b.append("Identical repeated lyric lines keep identical chords at identical word positions; different sections must not be flattened into one loop.\n");
        b.append("(3) A PROGRESSION IS PLAYED ACROSS BARS AND LINES, NEVER STAMPED WHOLE ONTO EVERY LINE. ");
        b.append("Each lyric line normally carries only the chord(s) that START during that line — usually one, sometimes two. ");
        b.append("If the chord from the previous line simply continues, repeat that ONE chord on this line. ");
        b.append("Putting the full progression on line after line is always wrong.\n");
        b.append("(4) OSTINATO/RIFF SONGS: if the recording is built on a repeating guitar/piano figure, pedal tone or arpeggio, ");
        b.append("name the actual figure chords with their real colour (sus/add9/maj7 voicings as played) instead of forcing a generic ");
        b.append("four-chord pop loop. Do not default to the most common pop progression when the recording does something else.\n");
        b.append("(5) ORIGINAL ONLY: never simplify, never transpose, never capo, never substitute easy chords; ");
        b.append("keep 7th/sus/add9/slash/borrowed chords when the recording has them, and keep every chord consistent with the key in (1) plus its real borrowed chords.\n");
        b.append("(6) PLACEMENT: wordIndex is the exact 0-based word where the chord change lands, above that word — not always 0, ");
        b.append("and never beyond the line's word count (given in brackets). A change mid-line gets its own placement at that word.\n");
        b.append("(7) CAPO TRAP: the version of a song most people learn first is often played with a capo ");
        b.append("in an easier key, and that transposed key is NOT the recording's key. If the progression ");
        b.append("you remember sits in a comfortable open-chord key while the recording's bass/melody ");
        b.append("resolve elsewhere, you are remembering the capo version — transpose it back to the ");
        b.append("recording's real key and answer there. Never present a capo/easy key as the original.\n");
        if (grounding != null && grounding.length() > 0) {
            b.append("(8) WEB REFERENCE BELOW IS AUTHORITATIVE for the key (and any sourced progression): ");
            b.append("it was looked up from an official source for this exact song before asking you. ");
            b.append("Your job is the per-line placement in that key, not re-deciding the key.\n");
            b.append(grounding);
        }
        b.append("(9) SELF-CHECK before answering, silently: tonic matches the key; no line contains the whole progression; ");
        b.append("sections differ where the recording differs; every wordIndex is inside its line");
        if (grounding != null && grounding.length() > 0)
            b.append("; KEY line equals the web-reference key exactly");
        b.append(".\n");
        b.append("Song: ").append(title == null ? "-" : title);
        if (artist != null && artist.length() > 0) b.append(" \u2014 ").append(artist);
        b.append("\n\nExisting lyric lines (numbered, for placement only; [words=N] = word count):\n");
        int n = Math.min(lyricLines.size(), MAX_PROMPT_LINES);
        for (int i = 0; i < n; i++)
            b.append(i).append(": ").append(lyricLines.get(i))
             .append(" [words=").append(wordCount(lyricLines.get(i))).append("]\n");
        b.append("\nAnswer ONLY in this exact format, no explanations, no markdown, no lyric text. ");
        b.append("Angle-bracket parts are placeholders \u2014 fill in this song's real chords, never copy placeholder text:\n");
        b.append("KEY: <original key>\n");
        b.append("INTRO: <comma-separated intro chords in playing order, or - if none>\n");
        b.append("SEC: intro=<chords>; verse=<chords>; prechorus=<chords>; chorus=<chords>; bridge=<chords>; outro=<chords>  (omit sections the song does not have; chords comma-separated in playing order)\n");
        b.append("PROG: <the main section's progression in playing order, comma-separated>\n");
        b.append("Then placements, one row per lyric line: <lineNumber>|<Chord>@<wordIndex>[,<Chord>@<wordIndex>...]\n");
        b.append("EVERY numbered line from 0 to ").append(Math.max(0, n - 1))
                .append(" must have a row with the chord(s) starting on that line (rule 3: usually one). ");
        b.append("A range <from>-<to>|<Chord>@0 is allowed ONLY when that same single chord truly starts each of those lines. ");
        b.append("Write chord qualities in full when played (sus4, add9, maj7, m7, slash bass). Do not stop after the intro; cover the whole song.\n");
        return b.toString();
    }

    /**
     * 258 corrective retry: attempt 1 came back suspicious (uniform stamp and/or
     * key-inconsistent, see suspicious()). Same full prompt, led by what was wrong
     * — deliberately WITHOUT naming the bad chords, so they are not re-anchored.
     */
    public static String aiPromptCorrective(String title, String artist, List<String> lyricLines) {
        return aiPromptCorrective(title, artist, lyricLines, null);
    }

    /** 259: corrective retry also fires when the answer's key contradicts the
     *  web reference (Nova's Am capo sheet vs sourced Bbm) — the reference key
     *  is named, the bad chords still are not. */
    public static String aiPromptCorrective(String title, String artist, List<String> lyricLines,
                                            String grounding) {
        return "Your previous answer for this song was rejected by an automatic check: it repeated "
                + "the same chord sequence on almost every lyric line, and/or its chords did not fit "
                + "its stated key, and/or its key contradicted the sourced reference key below "
                + "(a transposed capo/easy version is the usual cause). That is not how this recording "
                + "goes. Start again from the recording itself: the real key and tonal centre, the real "
                + "progression of each section (they are not all the same loop), and place only the "
                + "chord(s) that start on each line.\n\n"
                + aiPrompt(title, artist, lyricLines, grounding);
    }

    /**
     * Attempt 2 (simpler format, same accuracy rules). 258: the old version showed
     * a concrete worked example in one specific key and only the first 12 lines —
     * both invited copying that example / guessing the rest as one loop. Now:
     * abstract placeholders, ALL lines, anti-stamp rule kept.
     */
    public static String aiPromptSimple(String title, String artist, List<String> lyricLines) {
        return aiPromptSimple(title, artist, lyricLines, null);
    }

    public static String aiPromptSimple(String title, String artist, List<String> lyricLines,
                                        String grounding) {
        StringBuilder b = new StringBuilder();
        b.append("Give the chords of this song in its ORIGINAL key, from the real recording if you know it. ");
        b.append("Original only: never simplify, transpose or capo. Do not return any lyric text, only the format below. ");
        b.append("If unsure, estimate from the title/artist and still answer. Never refuse.\n");
        b.append("First decide the real key/tonal centre (relative major is not the relative minor), ");
        b.append("then each section's real progression \u2014 verse, chorus and bridge often differ. ");
        b.append("A progression is played ACROSS lines: each line gets only the chord(s) starting on it, usually one; ");
        b.append("never stamp the whole progression on every line, and do not force a generic four-chord pop loop ");
        b.append("onto an ostinato/riff song \u2014 name the figure's real chords with their sus/add9 colour. ");
        b.append("Beware the capo trap: a remembered easy/open-chord key is a transposed version, ");
        b.append("not the recording's key \u2014 transpose it back to the real key.\n");
        if (grounding != null && grounding.length() > 0) b.append(grounding);
        b.append("Song: ").append(title == null ? "-" : title);
        if (artist != null && artist.length() > 0) b.append(" \u2014 ").append(artist);
        int n = Math.min(lyricLines.size(), MAX_PROMPT_LINES);
        b.append("\n\nExisting lyric lines (numbered, for placement only; [words=N] = word count):\n");
        for (int i = 0; i < n; i++)
            b.append(i).append(": ").append(lyricLines.get(i))
             .append(" [words=").append(wordCount(lyricLines.get(i))).append("]\n");
        b.append("\nAnswer ONLY in this format (angle brackets are placeholders for this song's real chords):\n");
        b.append("KEY: <original key>\nINTRO: <intro chords or ->\n");
        b.append("SEC: verse=<chords>; chorus=<chords>  (add intro/prechorus/bridge/outro when present)\n");
        b.append("PROG: <main progression in playing order>\n");
        b.append("0|<Chord>@<wordIndex>\n1|<Chord>@<wordIndex>\n");
        b.append("Continue one row per line up to ").append(Math.max(0, n - 1))
                .append("|<Chord>@<wordIndex>, every line covered, wordIndex = exact word where the chord starts ");
        b.append("(inside that line's word count). Ranges are allowed only for one chord truly starting consecutive lines.\n");
        return b.toString();
    }

    /** Words in a lyric line (placement wordIndex must stay inside this). */
    public static int wordCount(String text) {
        if (text == null) return 0;
        String t = text.trim();
        return t.length() == 0 ? 0 : t.split("\\s+").length;
    }

    // ================================================================== tolerant parse
    /**
     * Parse an AI answer into placements keyed to EXISTING lyric line indices.
     * Lyric text in the answer is discarded. Returns null only when there is no
     * usable chord anywhere (caller retries / shows the honest empty state).
     * A missing KEY is inferred from the first chord instead of failing the song.
     */
    public static Nv160ChordPure.Sheet parse(String text, int lyricLineCount) {
        if (text == null) return null;
        Nv160ChordPure.Sheet sh = new Nv160ChordPure.Sheet();
        boolean haveKey = false;
        List<List<Nv160ChordPure.Place>> bracketSeq = new ArrayList<List<Nv160ChordPure.Place>>();
        for (String raw : text.replace("\r", "").split("\n")) {
            String line = raw.trim().replace("`", "").replace("**", "").trim();
            if (line.length() == 0) continue;
            String up = line.toUpperCase(Locale.US);
            if (up.startsWith("KEY:") || up.startsWith("KEY =") || up.startsWith("KUNCI:") || up.startsWith("KUNCI DASAR:")) {
                String rest = line.substring(line.indexOf(':') >= 0 ? line.indexOf(':') + 1 : line.indexOf('=') + 1).trim();
                String k = parseKey(rest);
                if (k != null) { sh.key = k; haveKey = true; }
                continue;
            }
            if (up.startsWith("SEC:") || up.startsWith("SECTIONS:")) {
                parseSections(sh, line.substring(line.indexOf(':') + 1));
                continue;
            }
            if (up.startsWith("INTRO:") || up.startsWith("INTRO =")) {
                addChords(sh.intro, line.substring(line.indexOf(':') >= 0 ? 6 : 7));
                continue;
            }
            if (isSectionLine(up)) {   // tolerant: "VERSE: ..." / "CHORUS: ..." rows
                int colon = line.indexOf(':');
                List<String> sec = new ArrayList<String>();
                addChords(sec, line.substring(colon + 1));
                if (!sec.isEmpty())
                    sh.sections.put(line.substring(0, colon).trim().toLowerCase(Locale.US), sec);
                continue;
            }
            if (up.startsWith("PROG:") || up.startsWith("PROGRESSION:") || up.startsWith("PROGRESI:")) {
                addChords(sh.prog, line.substring(line.indexOf(':') + 1));
                continue;
            }
            // indexed placement: 3|Bm7@0,D@4   3: Bm7   3. Bm7   0-3|Fm@0   [3] Fm
            java.util.regex.Matcher m = INDEXED.matcher(line);
            if (m.matches()) {
                int from = Integer.parseInt(m.group(1));
                int to = m.group(2) != null ? Integer.parseInt(m.group(2)) : from;
                List<Nv160ChordPure.Place> places = parsePlaces(m.group(3));
                if (!places.isEmpty()) {
                    for (int i = from; i <= to; i++) {
                        if (i < 0 || (lyricLineCount > 0 && i >= lyricLineCount)) continue;
                        sh.lines.put(i, copyPlaces(places));
                    }
                }
                continue;
            }
            // [Chord] tokens over (discarded) lyric text — sequential fallback only
            if (line.indexOf('[') >= 0) {
                List<Nv160ChordPure.Place> places = new ArrayList<Nv160ChordPure.Place>();
                java.util.regex.Matcher bm = BRACKET.matcher(line);
                while (bm.find()) {
                    String name = chordToken(bm.group(1).trim());
                    if (name != null) places.add(new Nv160ChordPure.Place(name, places.size() * 2));
                }
                if (!places.isEmpty()) bracketSeq.add(places);
                continue;
            }
            // chord-only line over a lyric line (classic chord sheet) — sequential fallback
            List<Nv160ChordPure.Place> only = chordOnlyLine(line);
            if (only != null) bracketSeq.add(only);
            // anything else (explanations, rewritten lyrics) is discarded on purpose
        }
        if (sh.lines.isEmpty() && !bracketSeq.isEmpty()) {
            for (int i = 0; i < bracketSeq.size(); i++) {
                if (lyricLineCount > 0 && i >= lyricLineCount) break;
                sh.lines.put(i, bracketSeq.get(i));
            }
        }
        if (sh.intro.isEmpty() && sh.prog.isEmpty() && sh.lines.isEmpty() && sh.sections.isEmpty()) return null;
        if (!haveKey) {
            String first = firstChord(sh);
            if (first == null) return null;
            sh.key = Nv160ChordPure.simplify(first);
        }
        if (sh.prog.isEmpty() && !sh.intro.isEmpty()) sh.prog.addAll(sh.intro);
        if (sh.prog.isEmpty() && !sh.sections.isEmpty())
            sh.prog.addAll(sh.sections.values().iterator().next());
        return sh;
    }

    static final java.util.regex.Pattern INDEXED =
            java.util.regex.Pattern.compile("^\\[?(\\d{1,3})\\]?(?:\\s*-\\s*(\\d{1,3}))?\\s*[|:.)\\]]\\s*(.+)$");
    static final java.util.regex.Pattern BRACKET =
            java.util.regex.Pattern.compile("\\[([^\\]]{1,12})\\]");

    /** "F minor" -> Fm, "D major" -> D, "Am" -> Am, junk -> null. */
    static String parseKey(String rest) {
        if (rest == null) return null;
        String[] tok = rest.trim().split("\\s+");
        if (tok.length == 0) return null;
        String name = chordToken(tok[0]);
        if (name == null) return null;
        if (tok.length > 1) {
            String w = tok[1].toLowerCase(Locale.US);
            Nv160ChordPure.Chord ch = Nv160ChordPure.parse(name);
            if (ch != null && ch.quality.length() == 0 && (w.startsWith("min") || w.equals("m")))
                return name + "m";
        }
        return name;
    }

    static void addChords(List<String> out, String rest) {
        if (rest == null) return;
        String r = rest.trim();
        if (r.equals("-") || r.length() == 0) return;
        for (String tok : r.split("[,/|\\s]+")) {
            String name = chordToken(tok);
            if (name != null && !out.contains(name)) out.add(name);
            else if (name != null && out.size() < 16) out.add(name); // progression repeats are meaningful
        }
    }

    static final String[] SECTION_NAMES =
            {"intro", "verse", "prechorus", "pre-chorus", "chorus", "bridge", "outro", "refrain", "hook"};

    static boolean isSectionLine(String up) {
        for (String n : SECTION_NAMES) if (up.startsWith(n.toUpperCase(Locale.US) + ":")) return true;
        return false;
    }

    /** "verse=Am,F; chorus=C,G" -> sh.sections (order preserved, junk dropped). */
    static void parseSections(Nv160ChordPure.Sheet sh, String rest) {
        if (rest == null) return;
        for (String part : rest.split(";")) {
            int eq = part.indexOf('=');
            if (eq <= 0) continue;
            String name = part.substring(0, eq).trim().toLowerCase(Locale.US);
            if (name.length() == 0 || name.length() > 16) continue;
            List<String> sec = new ArrayList<String>();
            addChords(sec, part.substring(eq + 1));
            if (!sec.isEmpty()) sh.sections.put(name, sec);
        }
    }

    /**
     * One token -> normalised chord name or null. Requires an uppercase root letter
     * so discarded lyric words ("am", "a", "be") never become chords. A trailing
     * "~" (cache filled-marker) is handled by parsePlaces, not here.
     */
    static String chordToken(String tok) {
        if (tok == null) return null;
        String s = tok.trim();
        while (s.length() > 0 && "([{\"'".indexOf(s.charAt(0)) >= 0) s = s.substring(1);
        while (s.length() > 0 && ")]}\"'.,;:".indexOf(s.charAt(s.length() - 1)) >= 0) s = s.substring(0, s.length() - 1);
        if (s.length() == 0 || s.charAt(0) < 'A' || s.charAt(0) > 'G') return null;
        Nv160ChordPure.Chord ch = Nv160ChordPure.parse(s);
        return ch == null ? null : ch.name();
    }

    /** "Bm7@0,D@4" / "Fm Ab" / "[Fm] words [Ab] words" -> places; non-chord tokens dropped. */
    static List<Nv160ChordPure.Place> parsePlaces(String rest) {
        List<Nv160ChordPure.Place> out = new ArrayList<Nv160ChordPure.Place>();
        if (rest == null) return out;
        if (rest.indexOf('[') >= 0) {
            java.util.regex.Matcher bm = BRACKET.matcher(rest);
            while (bm.find()) {
                String name = chordToken(bm.group(1).trim());
                if (name != null) out.add(new Nv160ChordPure.Place(name, out.size() * 2));
            }
            if (!out.isEmpty()) return dedupe(out);
        }
        for (String tok : rest.split("[,;\\s]+")) {
            if (tok.length() == 0) continue;
            boolean filled = tok.endsWith("~");
            String t = filled ? tok.substring(0, tok.length() - 1) : tok;
            String chordPart = t; int word = -1;
            int at = t.lastIndexOf('@');
            if (at > 0) {
                chordPart = t.substring(0, at);
                try { word = Math.max(0, Integer.parseInt(t.substring(at + 1).trim())); }
                catch (NumberFormatException e) { word = -1; }
            }
            String name = chordToken(chordPart);
            if (name == null) continue;
            Nv160ChordPure.Place p = new Nv160ChordPure.Place(name, word >= 0 ? word : out.size() * 2);
            p.filled = filled;
            out.add(p);
        }
        return dedupe(out);
    }

    static List<Nv160ChordPure.Place> dedupe(List<Nv160ChordPure.Place> in) {
        List<Nv160ChordPure.Place> out = new ArrayList<Nv160ChordPure.Place>();
        for (Nv160ChordPure.Place p : in) {
            boolean dup = false;
            for (Nv160ChordPure.Place q : out) if (q.word == p.word && q.chord.equals(p.chord)) dup = true;
            if (!dup) out.add(p);
        }
        java.util.Collections.sort(out, new java.util.Comparator<Nv160ChordPure.Place>() {
            public int compare(Nv160ChordPure.Place a, Nv160ChordPure.Place b) { return a.word - b.word; }
        });
        return out;
    }

    static List<Nv160ChordPure.Place> copyPlaces(List<Nv160ChordPure.Place> in) {
        List<Nv160ChordPure.Place> out = new ArrayList<Nv160ChordPure.Place>();
        for (Nv160ChordPure.Place p : in) {
            Nv160ChordPure.Place q = new Nv160ChordPure.Place(p.chord, p.word);
            q.filled = p.filled;
            out.add(q);
        }
        return out;
    }

    /** Line made only of chord tokens (chord-over-lyrics sheet) -> places, else null. */
    static List<Nv160ChordPure.Place> chordOnlyLine(String line) {
        String[] tok = line.split("\\s+");
        if (tok.length == 0 || tok.length > 8) return null;
        List<Nv160ChordPure.Place> out = new ArrayList<Nv160ChordPure.Place>();
        for (String t : tok) {
            String name = chordToken(t);
            if (name == null) return null;
            out.add(new Nv160ChordPure.Place(name, out.size() * 2));
        }
        return out;
    }

    static String firstChord(Nv160ChordPure.Sheet sh) {
        if (!sh.intro.isEmpty()) return sh.intro.get(0);
        if (!sh.prog.isEmpty()) return sh.prog.get(0);
        int best = Integer.MAX_VALUE; String c = null;
        for (Map.Entry<Integer, List<Nv160ChordPure.Place>> e : sh.lines.entrySet())
            if (e.getKey() < best && !e.getValue().isEmpty()) { best = e.getKey(); c = e.getValue().get(0).chord; }
        return c;
    }

    // ================================================================== 258 quality gate
    /**
     * Make placements renderable and honest against the EXISTING lines: wordIndex
     * clamped inside the line's real word count (chord sits above a real word),
     * consecutive duplicate chords on one line collapsed, placements on section
     * headers / ineligible lines dropped, at most one chord per word. Idempotent.
     */
    public static void sanitize(Nv160ChordPure.Sheet sh, List<String> texts) {
        if (sh == null || texts == null) return;
        List<Integer> drop = new ArrayList<Integer>();
        for (Map.Entry<Integer, List<Nv160ChordPure.Place>> e : sh.lines.entrySet()) {
            int i = e.getKey();
            if (i < 0 || i >= texts.size() || !eligible(texts.get(i))) { drop.add(i); continue; }
            int words = Math.max(1, wordCount(texts.get(i)));
            List<Nv160ChordPure.Place> out = new ArrayList<Nv160ChordPure.Place>();
            for (Nv160ChordPure.Place pl : e.getValue()) {
                pl.word = Math.max(0, Math.min(pl.word, words - 1));
                boolean dup = false;
                for (Nv160ChordPure.Place q : out)
                    if (q.word == pl.word || (q.chord.equals(pl.chord) && out.indexOf(q) == out.size() - 1
                            && pl.word > q.word)) dup = true;
                if (!dup && out.size() < words) out.add(pl);
            }
            java.util.Collections.sort(out, new java.util.Comparator<Nv160ChordPure.Place>() {
                public int compare(Nv160ChordPure.Place a, Nv160ChordPure.Place b) { return a.word - b.word; }
            });
            // collapse same chord repeated later on the same line (no real change)
            List<Nv160ChordPure.Place> clean = new ArrayList<Nv160ChordPure.Place>();
            for (Nv160ChordPure.Place pl : out)
                if (clean.isEmpty() || !clean.get(clean.size() - 1).chord.equals(pl.chord)) clean.add(pl);
            e.setValue(clean);
            if (clean.isEmpty()) drop.add(i);
        }
        for (int i : drop) sh.lines.remove(i);
    }

    static String seqKey(List<Nv160ChordPure.Place> ps) {
        StringBuilder b = new StringBuilder();
        for (Nv160ChordPure.Place p : ps) { if (b.length() > 0) b.append(','); b.append(p.chord); }
        return b.toString();
    }

    /**
     * 258 (Nova, Teardrop photo): true when a sheet looks stamped rather than
     * recalled — the same multi-chord sequence on (almost) every line, or chords
     * that overwhelmingly do not fit the stated key, or a stated tonic that never
     * sounds. A real ostinato (one/two chords alternating across lines, sequences
     * varying by line) is NOT suspicious. Suspicious != refused: it triggers one
     * corrective retry; if that also comes back suspicious the better sheet is
     * still shown under the AI label rather than nothing.
     */
    public static boolean suspicious(Nv160ChordPure.Sheet sh, List<String> texts) {
        if (sh == null || texts == null) return false;
        int elig = eligibleLines(texts);
        if (elig < 8) return false;
        Map<String, Integer> seqs = new LinkedHashMap<String, Integer>();
        int placed = 0, chords = 0, offKey = 0;
        boolean tonicHeard = false;
        Nv160ChordPure.Chord key = Nv160ChordPure.parse(sh.key == null ? "" : sh.key);
        for (int i = 0; i < texts.size(); i++) {
            if (!eligible(texts.get(i))) continue;
            List<Nv160ChordPure.Place> ps = sh.lines.get(i);
            if (ps == null || ps.isEmpty()) continue;
            placed++;
            String k = seqKey(ps);
            Integer c = seqs.get(k);
            seqs.put(k, c == null ? 1 : c + 1);
            for (Nv160ChordPure.Place pl : ps) {
                chords++;
                Nv160ChordPure.Chord ch = Nv160ChordPure.parse(pl.chord);
                if (ch == null || key == null) continue;
                if (ch.root == key.root) tonicHeard = true;
                if (!inKey(key, ch.root)) offKey++;
            }
        }
        if (placed < 8) return false;
        int modal = 0; String modalSeq = null;
        for (Map.Entry<String, Integer> e : seqs.entrySet())
            if (e.getValue() > modal) { modal = e.getValue(); modalSeq = e.getKey(); }
        int modalLen = modalSeq == null ? 0 : modalSeq.split(",").length;
        // whole progression stamped on (almost) every line — the Teardrop pattern
        if (modalLen >= 3 && modal >= placed * 0.8) return true;
        if (modalLen >= 2 && modal == placed && placed >= 12) return true;
        // stated key cannot be right: most roots outside it (borrowed chords allowed
        // in inKey), or its tonic never sounds at all
        if (key != null && chords >= 12 && offKey > chords * 0.6) return true;
        if (key != null && chords >= 12 && !tonicHeard) return true;
        return false;
    }

    /** Root pitch class fits key (diatonic + the usual borrowed roots). */
    static boolean inKey(Nv160ChordPure.Chord key, int rootPc) {
        int rel = ((rootPc - key.root) % 12 + 12) % 12;
        boolean minor = key.quality.startsWith("m") && !key.quality.startsWith("maj");
        int[] ok = minor ? new int[]{0, 2, 3, 5, 7, 8, 10, 11}        // natural minor + harmonic V
                         : new int[]{0, 2, 4, 5, 7, 8, 9, 10, 11};    // major + bVI/bVII borrow
        for (int v : ok) if (v == rel) return true;
        return false;
    }

    /**
     * Pick between attempt 1 and the retry. A non-suspicious sheet with decent
     * coverage beats a suspicious one outright (merging would re-import the stamp
     * into the gaps); otherwise the old coverage merge applies. Either may be null.
     */
    public static Nv160ChordPure.Sheet chooseBetter(Nv160ChordPure.Sheet first,
                                                    Nv160ChordPure.Sheet second,
                                                    List<String> texts) {
        if (first == null) return second;
        if (second == null) return first;
        boolean s1 = suspicious(first, texts), s2 = suspicious(second, texts);
        if (s1 && !s2 && coverage(second, texts) >= 0.6) return second;
        if (s2 && !s1) return first;
        if (coverage(second, texts) > coverage(first, texts)) return merge(second, first);
        return merge(first, second);
    }

    // ================================================================== 259 key vs web reference
    /**
     * Relation of a sheet key to the sourced reference key:
     * 0 same tonic+mode (enharmonic spelling aside), 1 relative major/minor,
     * 2 parallel (same tonic, other mode), 3 transposed (same mode, other
     * tonic — the capo-version signature), 4 anything else / unparseable.
     */
    public static int keyRelation(String sheetKey, String refKey) {
        Nv160ChordPure.Chord a = Nv160ChordPure.parse(sheetKey == null ? "" : sheetKey);
        Nv160ChordPure.Chord b = Nv160ChordPure.parse(refKey == null ? "" : refKey);
        if (a == null || b == null) return 4;
        boolean am = Nv160ChordPure.isMinorQuality(a.quality);
        boolean bm = Nv160ChordPure.isMinorQuality(b.quality);
        if (a.root == b.root) return am == bm ? 0 : 2;
        int rel = ((a.root - b.root) % 12 + 12) % 12;
        if (am != bm && ((bm && rel == 3) || (!bm && rel == 9))) return 1;   // relative
        if (am == bm) return 3;                                              // transposed
        return 4;
    }

    /** True when the sheet's stated key contradicts the sourced reference key. */
    public static boolean keyMismatch(Nv160ChordPure.Sheet sh, String refKey) {
        if (sh == null || refKey == null) return false;
        return keyRelation(sh.key, refKey) != 0;
    }

    /** Retry also when the key contradicts the reference (still one AI ticket). */
    public static boolean needsRetryRef(Nv160ChordPure.Sheet sh, List<String> texts, String refKey) {
        return needsRetry(sh, texts) || keyMismatch(sh, refKey);
    }

    /** chooseBetter, but a sheet in the sourced key beats one that is not. */
    public static Nv160ChordPure.Sheet chooseBetterRef(Nv160ChordPure.Sheet first,
                                                       Nv160ChordPure.Sheet second,
                                                       List<String> texts, String refKey) {
        if (first == null || second == null || refKey == null)
            return chooseBetter(first, second, texts);
        boolean m1 = keyMismatch(first, refKey), m2 = keyMismatch(second, refKey);
        if (m1 && !m2 && !suspicious(second, texts)) return second;
        if (m2 && !m1 && !suspicious(first, texts)) return first;
        return chooseBetter(first, second, texts);
    }

    /** Fraction of placed chord roots that fit a key (borrowed roots allowed). */
    static double keyFit(Nv160ChordPure.Sheet sh, int tonicPc, boolean minor) {
        Nv160ChordPure.Chord probe = new Nv160ChordPure.Chord();
        probe.root = tonicPc; probe.quality = minor ? "m" : "";
        int total = 0, fit = 0;
        List<String> all = new ArrayList<String>();
        all.addAll(sh.intro); all.addAll(sh.prog);
        for (List<String> sec : sh.sections.values()) all.addAll(sec);
        for (List<Nv160ChordPure.Place> ps : sh.lines.values())
            for (Nv160ChordPure.Place pl : ps) all.add(pl.chord);
        for (String name : all) {
            Nv160ChordPure.Chord ch = Nv160ChordPure.parse(name);
            if (ch == null) continue;
            total++;
            if (inKey(probe, ch.root)) fit++;
        }
        return total == 0 ? 0 : (double) fit / total;
    }

    /** Diatonic-only fit (no borrowed roots): separates a capo-version sheet
     *  hiding under a correct KEY line, where the lenient fit is too forgiving
     *  (Am-G-F-C roots mostly pass as borrowed chords of Bbm). */
    static double keyFitStrict(Nv160ChordPure.Sheet sh, int tonicPc, boolean minor) {
        int[] steps = minor ? new int[]{0, 2, 3, 5, 7, 8, 10} : new int[]{0, 2, 4, 5, 7, 9, 11};
        boolean[] ok = new boolean[12];
        for (int st : steps) ok[((tonicPc + st) % 12 + 12) % 12] = true;
        int total = 0, fit = 0;
        List<String> all = new ArrayList<String>();
        all.addAll(sh.intro); all.addAll(sh.prog);
        for (List<String> sec : sh.sections.values()) all.addAll(sec);
        for (List<Nv160ChordPure.Place> ps : sh.lines.values())
            for (Nv160ChordPure.Place pl : ps) all.add(pl.chord);
        for (String name : all) {
            Nv160ChordPure.Chord ch = Nv160ChordPure.parse(name);
            if (ch == null) continue;
            total++;
            if (ok[ch.root]) fit++;
        }
        return total == 0 ? 0 : (double) fit / total;
    }

    /** Tonic chord with the mode's quality actually sounds (Am for A minor,
     *  not merely an A root) — disambiguates same-collection candidate keys. */
    static boolean tonicQualityHeard(Nv160ChordPure.Sheet sh, int tonicPc, boolean minor) {
        List<String> all = new ArrayList<String>(sh.prog);
        for (List<Nv160ChordPure.Place> ps : sh.lines.values())
            for (Nv160ChordPure.Place pl : ps) all.add(pl.chord);
        for (String name : all) {
            Nv160ChordPure.Chord ch = Nv160ChordPure.parse(name);
            if (ch != null && ch.root == tonicPc
                    && Nv160ChordPure.isMinorQuality(ch.quality) == minor
                    && !ch.quality.startsWith("dim")) return true;
        }
        return false;
    }

    static boolean tonicHeard(Nv160ChordPure.Sheet sh, int tonicPc) {
        for (List<Nv160ChordPure.Place> ps : sh.lines.values())
            for (Nv160ChordPure.Place pl : ps) {
                Nv160ChordPure.Chord ch = Nv160ChordPure.parse(pl.chord);
                if (ch != null && ch.root == tonicPc) return true;
            }
        for (String name : sh.prog) {
            Nv160ChordPure.Chord ch = Nv160ChordPure.parse(name);
            if (ch != null && ch.root == tonicPc) return true;
        }
        return false;
    }

    /** Transpose one chord with the reference key's flat/sharp spelling. */
    static String transposeSpelled(String name, int semis, boolean flat) {
        Nv160ChordPure.Chord ch = Nv160ChordPure.parse(name);
        if (ch == null) return name;
        String out = Nv160ChordPure.noteName(ch.root + semis, flat) + ch.quality;
        if (ch.bass >= 0) out += "/" + Nv160ChordPure.noteName(ch.bass + semis, flat);
        return out;
    }

    static void transposeSheet(Nv160ChordPure.Sheet sh, int semis, boolean flat) {
        for (int i = 0; i < sh.intro.size(); i++) sh.intro.set(i, transposeSpelled(sh.intro.get(i), semis, flat));
        for (int i = 0; i < sh.prog.size(); i++) sh.prog.set(i, transposeSpelled(sh.prog.get(i), semis, flat));
        for (List<String> sec : sh.sections.values())
            for (int i = 0; i < sec.size(); i++) sec.set(i, transposeSpelled(sec.get(i), semis, flat));
        for (List<Nv160ChordPure.Place> ps : sh.lines.values())
            for (Nv160ChordPure.Place pl : ps) pl.chord = transposeSpelled(pl.chord, semis, flat);
    }

    /**
     * 259 final key enforcement against a TRUSTED (Wikipedia) reference, after
     * the grounded retry. Cases, in order:
     *  - same key: adopt the sourced spelling (Bbm, never A#m);
     *  - relative major/minor with chords fitting the sourced collection:
     *    relabel to the sourced tonic/mode (chords unchanged);
     *  - transposed same-mode sheet that is internally consistent (the capo
     *    version, e.g. Am-G-F-C against sourced Bbm): transpose every chord
     *    back into the sourced key, preserving section differences
     *    (verse Am-G-F -> Bbm-Ab-Gb, chorus Am-G-F-C -> Bbm-Ab-Gb-Db);
     *  - KEY line already claims the sourced key but the chords themselves
     *    fit another same-mode key far better: same transposition rescue.
     * An untrusted (AcousticBrainz-estimate) reference never rewrites chords:
     * only the same-key spelling is adopted. Returns true when the sheet ends
     * in the reference key. This is transposing BACK to the original, the
     * opposite of the banned capo/simplify versions; AI label stays.
     */
    public static boolean applyReference(Nv160ChordPure.Sheet sh, String refKey, boolean trusted) {
        if (sh == null || refKey == null) return false;
        Nv160ChordPure.Chord ref = Nv160ChordPure.parse(refKey);
        Nv160ChordPure.Chord mine = Nv160ChordPure.parse(sh.key == null ? "" : sh.key);
        if (ref == null || mine == null) return false;
        boolean refMinor = Nv160ChordPure.isMinorQuality(ref.quality);
        int rel = keyRelation(sh.key, refKey);
        if (rel == 0) {
            // chords could still be the transposed version under a correct KEY line
            if (trusted && keyFitStrict(sh, ref.root, refMinor) <= 0.65) {
                int bestPc = -1; double bestFit = 0;
                for (int pc = 0; pc < 12; pc++) {
                    if (pc == ref.root || !tonicQualityHeard(sh, pc, refMinor)) continue;
                    double f = keyFitStrict(sh, pc, refMinor);
                    if (f > bestFit) { bestFit = f; bestPc = pc; }
                }
                if (bestPc >= 0 && bestFit >= 0.9)
                    transposeSheet(sh, ((ref.root - bestPc) % 12 + 12) % 12, ref.flat);
            }
            sh.key = refKey;
            return true;
        }
        if (!trusted) return false;
        if (rel == 1 && keyFit(sh, ref.root, refMinor) >= 0.8) { sh.key = refKey; return true; }
        if (rel == 3) {
            boolean myMinor = Nv160ChordPure.isMinorQuality(mine.quality);
            if (keyFit(sh, mine.root, myMinor) >= 0.8 && tonicHeard(sh, mine.root)) {
                transposeSheet(sh, ((ref.root - mine.root) % 12 + 12) % 12, ref.flat);
                sh.key = refKey;
                return true;
            }
        }
        return false;
    }

    // ================================================================== coverage / retry / merge
    /** A line that should carry a chord: has letters/digits, not a [Section] header. */
    public static boolean eligible(String text) {
        if (text == null) return false;
        String s = text.trim();
        if (s.length() == 0) return false;
        if (s.startsWith("[") && s.endsWith("]")) return false;
        for (int i = 0; i < s.length(); i++) if (Character.isLetterOrDigit(s.charAt(i))) return true;
        return false;
    }

    public static int eligibleLines(List<String> texts) {
        int n = 0;
        for (String t : texts) if (eligible(t)) n++;
        return n;
    }

    /** Fraction of eligible lines that already have a placement (before fill). */
    public static double coverage(Nv160ChordPure.Sheet sh, List<String> texts) {
        if (sh == null) return 0;
        int elig = eligibleLines(texts);
        if (elig == 0) return 0;
        int have = 0;
        for (int i = 0; i < texts.size(); i++)
            if (eligible(texts.get(i)) && sh.lines.containsKey(i) && !sh.lines.get(i).isEmpty()) have++;
        return (double) have / elig;
    }

    /** Retry with the simpler prompt when attempt 1 failed or left most lines bare. */
    public static boolean needsRetry(Nv160ChordPure.Sheet sh, List<String> texts) {
        if (sh == null) return true;
        if (eligibleLines(texts) <= 4) return sh.lines.isEmpty();
        // 258: full coverage is not enough — a uniform stamp covers every line too
        return coverage(sh, texts) < 0.6 || suspicious(sh, texts);
    }

    /** Union of two attempts; base wins per line/key, extra fills gaps. Either may be null. */
    public static Nv160ChordPure.Sheet merge(Nv160ChordPure.Sheet base, Nv160ChordPure.Sheet extra) {
        if (base == null) return extra;
        if (extra == null) return base;
        for (Map.Entry<Integer, List<Nv160ChordPure.Place>> e : extra.lines.entrySet())
            if (!base.lines.containsKey(e.getKey())) base.lines.put(e.getKey(), copyPlaces(e.getValue()));
        if (base.intro.isEmpty()) base.intro.addAll(extra.intro);
        if (base.prog.isEmpty()) base.prog.addAll(extra.prog);
        return base;
    }

    // ================================================================== fill (no bare lines)
    /**
     * Guarantee a chord above every eligible existing lyric line. Order:
     * 1. exact-repeat lyric line -> copy its earlier placements (chorus repeat);
     * 2. no placements at all but an intro/progression exists (the Blinding Lights
     *    photo) -> cycle that progression one chord per line;
     * 3. otherwise carry the chord in effect forward until the next change
     *    (leading lines take the progression's first chord / first placed chord).
     * Filled places are flagged; AI-placed ones are never altered. Idempotent.
     */
    public static void fill(Nv160ChordPure.Sheet sh, List<String> texts) {
        if (sh == null || texts == null || texts.isEmpty()) return;
        List<String> progression = !sh.prog.isEmpty() ? sh.prog : sh.intro;
        Map<String, List<Nv160ChordPure.Place>> byText = new LinkedHashMap<String, List<Nv160ChordPure.Place>>();
        for (int i = 0; i < texts.size(); i++) {
            List<Nv160ChordPure.Place> ps = sh.lines.get(i);
            if (ps != null && !ps.isEmpty() && eligible(texts.get(i))) {
                String k = normText(texts.get(i));
                if (!byText.containsKey(k)) byText.put(k, ps);
            }
        }
        boolean anyPlaced = !byText.isEmpty();
        String carry = !progression.isEmpty() ? progression.get(0) : firstChord(sh);
        int cycle = 0;
        for (int i = 0; i < texts.size(); i++) {
            if (!eligible(texts.get(i))) continue;
            List<Nv160ChordPure.Place> ps = sh.lines.get(i);
            if (ps != null && !ps.isEmpty()) {
                carry = ps.get(ps.size() - 1).chord;
                if (!progression.isEmpty()) {
                    int idx = progression.indexOf(carry);
                    if (idx >= 0) cycle = idx + 1;
                }
                continue;
            }
            List<Nv160ChordPure.Place> repeat = byText.get(normText(texts.get(i)));
            List<Nv160ChordPure.Place> made = new ArrayList<Nv160ChordPure.Place>();
            if (repeat != null) {
                for (Nv160ChordPure.Place p : repeat) {
                    Nv160ChordPure.Place q = new Nv160ChordPure.Place(p.chord, p.word);
                    q.filled = true;
                    made.add(q);
                }
            } else if (!anyPlaced && !progression.isEmpty()) {
                Nv160ChordPure.Place q = new Nv160ChordPure.Place(
                        progression.get(cycle % progression.size()), 0);
                q.filled = true;
                made.add(q);
                cycle++;
            } else if (carry != null) {
                Nv160ChordPure.Place q = new Nv160ChordPure.Place(carry, 0);
                q.filled = true;
                made.add(q);
            }
            if (!made.isEmpty()) {
                sh.lines.put(i, made);
                carry = made.get(made.size() - 1).chord;
            }
        }
    }

    static String normText(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.US).replaceAll("\\s+", " ");
    }

    public static boolean anyFilled(Nv160ChordPure.Sheet sh) {
        if (sh == null) return false;
        for (List<Nv160ChordPure.Place> ps : sh.lines.values())
            for (Nv160ChordPure.Place p : ps) if (p.filled) return true;
        return false;
    }

    // ================================================================== plain (unsynced) lyrics
    /**
     * Unsynced lyric text -> display lines. The r9 code only ran the synced LRC
     * parser, so a song with plain lyrics showed "lirik belum ada" and could never
     * get chords. Stamps/metadata are stripped; section headers are kept as lines
     * (fill() gives them no chord).
     */
    public static List<String> plainLines(String raw) {
        List<String> out = new ArrayList<String>();
        if (raw == null) return out;
        String s = raw.trim();
        if (s.length() == 0 || s.startsWith("LYRICS_NOT_FOUND") || s.startsWith("STORED_NOT_FOUND"))
            return out;
        for (String row : raw.replace("\r", "").split("\n")) {
            String line = row.trim();
            line = line.replaceAll("^(\\[\\d{1,3}:\\d{2}([.:]\\d{1,3})?\\]\\s*)+", "");
            line = line.replaceAll("<\\d{1,3}:\\d{2}[.:]\\d{2,3}>", "");
            line = line.replaceAll("\\{[^}]*\\}", "").trim();
            if (line.length() == 0) continue;
            if (line.matches("^\\[[a-zA-Z]+:.*\\]$")) continue;   // [ar:...] metadata
            out.add(line);
        }
        return out;
    }

    // ================================================================== cache v2
    /** Fingerprint of the exact lyric lines placements are keyed to. */
    public static String fingerprint(List<String> texts) {
        long h = 0xcbf29ce484222325L;
        for (String t : texts) {
            String s = t == null ? "" : t;
            for (int i = 0; i < s.length(); i++) { h ^= s.charAt(i); h *= 0x100000001b3L; }
            h ^= '\n'; h *= 0x100000001b3L;
        }
        return texts.size() + "-" + Long.toHexString(h);
    }

    /**
     * Cache format v4 (same prefs key): version + prompt version + lyric
     * fingerprint + REF provenance code + KEY/INTRO/SEC/PROG + placements
     * ("~" = filled). v1/v2/v3 caches and caches from an older PROMPT_VERSION
     * deserialize to null, so sheets made by a worse prompt (258: the
     * uniform-stamp Teardrop sheet; 259: the Am capo-key Treat You Better
     * sheet) regenerate on the next explicit tap. No silent AI spend.
     */
    public static String serialize(Nv160ChordPure.Sheet sh, List<String> texts) {
        StringBuilder b = new StringBuilder();
        b.append("v4\nPV: ").append(PROMPT_VERSION).append("\nFP: ")
                .append(fingerprint(texts)).append('\n');
        if (sh.refNote != null && sh.refNote.length() > 0)
            b.append("REF: ").append(sh.refNote.replace("\n", " ")).append('\n');
        b.append("KEY: ").append(sh.key).append('\n');
        b.append("INTRO: ").append(sh.intro.isEmpty() ? "-" : join(sh.intro)).append('\n');
        if (!sh.sections.isEmpty()) {
            b.append("SEC: ");
            boolean firstSec = true;
            for (Map.Entry<String, List<String>> e : sh.sections.entrySet()) {
                if (!firstSec) b.append("; ");
                firstSec = false;
                b.append(e.getKey()).append('=').append(join(e.getValue()));
            }
            b.append('\n');
        }
        b.append("PROG: ").append(sh.prog.isEmpty() ? "-" : join(sh.prog)).append('\n');
        List<Integer> idx = new ArrayList<Integer>(sh.lines.keySet());
        java.util.Collections.sort(idx);
        for (int i : idx) {
            b.append(i).append('|');
            List<Nv160ChordPure.Place> ps = sh.lines.get(i);
            for (int j = 0; j < ps.size(); j++) {
                if (j > 0) b.append(',');
                b.append(ps.get(j).chord).append('@').append(ps.get(j).word);
                if (ps.get(j).filled) b.append('~');
            }
            b.append('\n');
        }
        return b.toString();
    }

    /** Null for old-version/foreign caches and when the lyric lines changed. */
    public static Nv160ChordPure.Sheet deserialize(String s, List<String> texts) {
        if (s == null || texts == null || !s.startsWith("v4\n")) return null;
        String body = s.substring(3);
        String fp = null; int pv = -1; String refNote = null;
        StringBuilder rest = new StringBuilder();
        for (String line : body.split("\n")) {
            if (line.startsWith("FP: ")) fp = line.substring(4).trim();
            else if (line.startsWith("REF: ")) refNote = line.substring(5).trim();
            else if (line.startsWith("PV: ")) {
                try { pv = Integer.parseInt(line.substring(4).trim()); }
                catch (NumberFormatException e) { pv = -1; }
            } else rest.append(line).append('\n');
        }
        if (pv != PROMPT_VERSION) return null;
        if (fp == null || !fp.equals(fingerprint(texts))) return null;
        Nv160ChordPure.Sheet sh = parse(rest.toString(), texts.size());
        if (sh != null) { sh.refNote = refNote; sanitize(sh, texts); fill(sh, texts); }
        return sh;
    }

    // ================================================================== r14 sync marker
    /**
     * Nova 17:39 (ref tasks/r14-chord-sync-marker.mp4): index into places of the chord
     * sounding at posMs on the current lyric line — the one drawn with the pill/badge —
     * or -1 when the line has not started yet or has no chords. A place starts at its
     * word's real timing when wordTimes is available, else interpolated across the line
     * span by word position. Once the line is current, its earliest chord is marked even
     * if placed on a later word (the marker rides the sung line, like the reference).
     * Filled (paler, carried/repeated) places mark exactly like AI-placed ones.
     * Pause = posMs frozen = same place; seek = recomputed from posMs. Pure: qa163/chord.
     */
    public static int activePlace(List<Nv160ChordPure.Place> places, long posMs,
                                  long lineStartMs, long lineEndMs,
                                  long[] wordTimes, int wordCount) {
        if (places == null || places.isEmpty() || posMs < lineStartMs) return -1;
        int best = -1, earliest = 0;
        long bestT = Long.MIN_VALUE, earliestT = Long.MAX_VALUE;
        for (int i = 0; i < places.size(); i++) {
            long t = placeStartMs(places.get(i).word, lineStartMs, lineEndMs, wordTimes, wordCount);
            if (t < earliestT) { earliestT = t; earliest = i; }
            if (t <= posMs && t >= bestT) { best = i; bestT = t; }
        }
        return best >= 0 ? best : earliest;
    }

    /** When the chord placed on word starts sounding (real word timing, else interpolated). */
    public static long placeStartMs(int word, long lineStartMs, long lineEndMs,
                                    long[] wordTimes, int wordCount) {
        int w = Math.max(0, word);
        if (wordTimes != null && w < wordTimes.length && wordTimes[w] > 0) return wordTimes[w];
        if (lineEndMs <= lineStartMs || wordCount <= 1) return lineStartMs;
        int wc = Math.min(w, wordCount - 1);
        return lineStartMs + (lineEndMs - lineStartMs) * wc / wordCount;
    }

    static String join(List<String> l) {
        StringBuilder b = new StringBuilder();
        for (String x : l) { if (b.length() > 0) b.append(','); b.append(x); }
        return b.toString();
    }
}
