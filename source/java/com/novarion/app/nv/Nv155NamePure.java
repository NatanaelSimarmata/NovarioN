package com.novarion.app.nv;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * NovarioN 1.23 r4 item 4 (worker nm) — STRICT profanity filter for account NAMES only (chat + Bio keep Nv152GcPure).
 * Pure Java (no android.*); the same source is copied into NovarioN Studio 1.11 (package renamed by its build script).
 *
 *  bad(name):
 *   1. NFKC (fullwidth / math letters) + lowercase + NFKD diacritics dropped + Cyrillic/Greek look-alikes -> Latin,
 *      zero-width / format / combining marks removed.
 *   2. Tokens = runs between separators (spaces . - _ symbols ...); leetspeak inside tokens that contain a real letter
 *      (4 @ a, 1 ! | i or l, 0 o, 3 e, 5 $ s, 7 + t, 8 b, 9 6 g, € e). Pure-number tokens are dropped.
 *   3. Skeleton = all tokens glued (every separator removed).
 *   4. Each list word becomes a regex where a letter may repeat (a+n+j+i+n+g+) and a double letter needs >= 2
 *      (n+i+g{2,}e+r+ -> "Niger" stays OK): repeated letters are folded only where they really repeat.
 *   5. Long words (>= 4 letters, not in TOKEN_ONLY): match anywhere inside ONE token (xxanjingxx, BabiGanteng) or across
 *      tokens only when the match starts at a token start and ends at a token end (a.n.j.i.n.g, an-jing, bang sat) — so
 *      "Peni Sukma" never becomes a word across the gap.
 *   6. Short words (<= 3 letters) + TOKEN_ONLY: the whole token (split on separators AND camelCase), optional ID/EN suffix.
 *   7. Words of >= 5 letters are also checked reversed (gnijna).
 *   8. ALLOW: innocent words containing a list word; a hit lying completely inside an allowed word is ignored.
 */
public final class Nv155NamePure {
    private Nv155NamePure() {}

    // ================================================================== lists
    /** Base = Nv152GcPure.WORDS + CONTAINS (chat list, copied so Studio can share this file; qa155/nm checks they stay covered). */
    static final String[] BASE = {
            "anjing", "anjg", "anjj", "ajg", "anj", "njing", "babi", "bangsat", "bngst", "bgst", "bgsd", "bajingan", "keparat", "kampret",
            "brengsek", "sialan", "monyet", "goblok", "goblog", "gblk", "tolol", "asu", "asw", "tai", "taik", "tahi", "jancok", "jancuk",
            "dancok", "jancik", "cok", "cuk", "kontol", "kntl", "kntol", "memek", "mmk", "ngentot", "ngentod", "ngntd", "ngtd", "entot", "dientot", "dientod", "entod",
            "ngewe", "ewe", "jembut", "pepek", "peler", "itil", "toket", "lonte", "pelacur", "jablay", "perek", "bencong", "bokep",
            "sange", "coli", "kimak", "pukimak", "puki", "cibai", "pantek", "pukimai",
            "fuck", "fck", "fuk", "fvck", "fucker", "fucking", "wtf", "stfu", "shit", "bullshit", "bitch", "bastard", "asshole",
            "dickhead", "cunt", "whore", "slut", "pussy", "nigger", "nigga", "faggot", "fag", "retard", "tranny", "porn", "porno",
            "wanker", "twat", "motherfucker"
    };
    /** Names only (stricter): more Indonesian, regional (Jawa, Sunda, Batak, Betawi, Minang, Melayu) and English words. */
    static final String[] EXTRA = {
            // Indonesian
            "anjir", "anjrit", "anjay", "bangke", "bangkai", "jahanam", "cabul", "mesum", "bispak", "colmek", "perkosa", "pemerkosa",
            "banci", "titit", "peju", "pejuh", "ngocok", "sepong", "jilmek", "kontl", "memk", "ngentu", "kentot",
            // Jawa
            "dancuk", "diancuk", "jancuk", "kentu", "telek", "silit", "ndasmu", "celeng", "gatheli",
            // Sunda
            "belegug", "kehed", "koplok", "goblog", "sia",
            // Batak / Medan
            "bodat", "pukimak", "lahanat", "kimbek",
            // Betawi
            "kunyuk", "sompret", "semprul",
            // Minang / Melayu
            "kalera", "pantiak", "sundal", "lancau", "pundek", "pukimakkau",
            // English
            "cock", "dick", "penis", "vagina", "boobs", "boob", "tits", "dildo", "horny", "sex", "sexy", "milf", "hentai", "rape",
            "rapist", "nazi", "hitler", "jerkoff", "blowjob", "handjob", "cum", "anus", "anal", "nude", "nudes", "xxx", "fucc",
            "shithead", "dumbass", "jackass", "bastad", "biatch", "beeyotch", "kys"
    };
    /** Whole token only (even when >= 4 letters): short or very common inside innocent words. */
    static final String[] TOKEN_ONLY = {
            "anjg", "anjj", "bngst", "bgst", "bgsd", "gblk", "kntl", "ngntd", "ngtd", "stfu", "coli", "itil", "tahi", "puki", "peju",
            "titit", "kentu", "telek", "silit", "sia", "anal", "anus", "nude", "nudes", "boob", "tits", "dick", "cock", "rape", "nazi",
            "sexy", "milf", "kys", "memk", "kontl", "taik", "celeng", "anjay"
    };
    /** Innocent words that contain a list word (hit inside one of these = OK). Lowercase, letters only. */
    static final String[] ALLOW = {
            "pantekosta", "pereka", "perekon", "sentot", "sangee", "sangeh", "scunth", "ashita", "ishita", "oshita", "yoshit", "toshit",
            "hoshit", "nishit", "kishit", "mashit", "pornchai", "babinsa", "kerep", "telekom", "kentuck", "tahir", "tahini",
            "pejuang", "cocktail", "hancock", "peacock", "hitchcock", "dickens", "dickson", "sexton", "essex", "sussex", "middlesex",
            "cumber", "cumbia", "cumulus", "document", "circum", "scrape", "grape", "drape", "therapist", "anusha",
            "analis", "kanal", "titik", "bodata", "sialang", "ushita", "thorny", "anjiro", "kamikaz", "sundaland",
            "babita", "pelerai", "memekar", "pukis", "shitara", "penistone", "cocky", "shiitake"
    };
    static final String[] SUFFIX = {"nya", "lah", "lu", "lo", "loe", "mu", "kau", "an", "in", "kan", "ku", "deh", "sih", "tuh", "dah",
            "ya", "la", "s", "es", "er", "ers", "ing", "ed", "y", "z", "x"};

    /** Suffixes allowed after a SHORT (<= 3 letters) word: Indonesian particles only, so ASUS / Asuka / Taiyo stay OK. */
    static final String[] SHORT_SFX = {"nya", "lah", "lu", "lo", "loe", "mu", "kau", "ku"};

    static final class Word { final String w; final Pattern fwd, rev; final boolean token; Word(String w, boolean token) {
        this.w = w; this.token = token; fwd = Pattern.compile(rx(w)); rev = w.length() >= 5 && !token ? Pattern.compile(rx(new StringBuilder(w).reverse().toString())) : null; } }

    static final List<Word> WORDS = new ArrayList<Word>();
    static final List<Pattern> ALLOWP = new ArrayList<Pattern>();
    static final java.util.Set<String> TOK = new java.util.HashSet<String>();
    static {
        for (String t : TOKEN_ONLY) TOK.add(t);
        java.util.Set<String> seen = new java.util.HashSet<String>();
        for (String[] l : new String[][]{BASE, EXTRA}) for (String w : l) {
            if (!seen.add(w)) continue;
            WORDS.add(new Word(w, w.length() <= 3 || TOK.contains(w)));
        }
        for (String a : ALLOW) ALLOWP.add(Pattern.compile(rx(a)));
    }

    /** "anjing" -> a+n+j+i+n+g+ ; "nigger" -> n+i+g{2,}e+r+ */
    static String rx(String w) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < w.length(); ) {
            char c = w.charAt(i); int j = i;
            while (j < w.length() && w.charAt(j) == c) j++;
            int k = j - i;
            b.append(c).append(k == 1 ? "+" : "{" + k + ",}");
            i = j;
        }
        return b.toString();
    }

    // ================================================================== normalising
    static char look(char c) {
        switch (c) {
            // Cyrillic
            case '\u0430': return 'a'; case '\u0435': case '\u0451': case '\u0454': return 'e'; case '\u043E': return 'o';
            case '\u0440': return 'p'; case '\u0441': return 'c'; case '\u0445': return 'x'; case '\u0443': case '\u045E': return 'y';
            case '\u0456': case '\u0457': return 'i'; case '\u043A': return 'k'; case '\u0442': return 't'; case '\u043D': return 'h';
            case '\u043C': return 'm'; case '\u0432': return 'b'; case '\u0458': return 'j'; case '\u0455': return 's';
            case '\u0501': return 'd'; case '\u04CF': return 'l'; case '\u043F': return 'n'; case '\u0433': return 'r';
            case '\u044C': return 'b'; case '\u0437': return '3'; case '\u0438': return 'u'; case '\u0261': return 'g';
            // Greek
            case '\u03B1': return 'a'; case '\u03BF': return 'o'; case '\u03B5': return 'e'; case '\u03B9': return 'i';
            case '\u03BA': return 'k'; case '\u03BD': return 'v'; case '\u03C4': return 't'; case '\u03C5': return 'u';
            case '\u03C1': return 'p'; case '\u03C7': return 'x'; case '\u03B7': return 'n'; case '\u03BC': return 'u';
            case '\u03B2': return 'b'; case '\u03B3': return 'y'; case '\u03C9': return 'w'; case '\u03C2': case '\u03C3': return 's';
            case '\u03B6': return 'z'; case '\u03B8': return 'o'; case '\u03BB': return 'l';
            // others
            case '\u0131': return 'i'; case '\u0142': return 'l'; case '\u00F8': return 'o'; case '\u0111': return 'd';
            case '\u00DF': return 's'; case '\u20AC': return 'e'; case '\u00A3': return 'l'; case '\u00A5': return 'y';
            default: return c;
        }
    }

    static boolean drop(int cp) {
        int t = Character.getType(cp);
        return t == Character.FORMAT || t == Character.NON_SPACING_MARK || t == Character.ENCLOSING_MARK || t == Character.COMBINING_SPACING_MARK
                || t == Character.CONTROL || cp == 0x3164 || cp == 0x115F || cp == 0x1160 || cp == 0xFFA0 || cp == 0x2800 || cp == 0x00AD
                || cp == 0x034F || (cp >= 0xFE00 && cp <= 0xFE0F) || (cp >= 0xE0100 && cp <= 0xE01EF);
    }

    /** NFKC, lowercase, diacritics + invisible marks removed, look-alikes mapped. Case is kept separately for camelCase. */
    static String clean(String s, boolean keepCase) {
        String a = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFKC);
        String d = Normalizer.normalize(a, Normalizer.Form.NFKD);
        StringBuilder b = new StringBuilder(d.length());
        for (int i = 0; i < d.length(); ) {
            int cp = d.codePointAt(i); i += Character.charCount(cp);
            if (drop(cp)) continue;
            if (cp > 0xFFFF) { b.appendCodePoint(cp); continue; }
            char c = (char) cp;
            char lc = Character.toLowerCase(c);
            char m = look(lc);
            if (keepCase && m != lc) b.append(m);          // look-alike: lower
            else if (keepCase) b.append(c);
            else b.append(m);
        }
        return keepCase ? b.toString() : b.toString().toLowerCase(Locale.ROOT);
    }

    static boolean leetChar(char c) { return "@$!|+\u20AC".indexOf(c) >= 0 || (c >= '0' && c <= '9'); }

    static char leet(char c, boolean oneAsL) {
        switch (c) {
            case '0': return 'o';
            case '1': case '!': case '|': return oneAsL ? 'l' : 'i';
            case '3': return 'e';
            case '4': case '@': return 'a';
            case '5': case '$': return 's';
            case '7': case '+': return 't';
            case '8': return 'b';
            case '9': case '6': return 'g';
            case '2': return 'z';
            default: return c;
        }
    }

    /** Raw tokens (case kept): split on everything that is not a letter / digit / leet symbol. */
    static List<String> rawTokens(String cleanedKeepCase) {
        List<String> out = new ArrayList<String>();
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < cleanedKeepCase.length(); i++) {
            char c = cleanedKeepCase.charAt(i);
            if (Character.isLetter(c) || leetChar(c)) cur.append(c);
            else if (cur.length() > 0) { out.add(cur.toString()); cur.setLength(0); }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    /** Letters a-z only after leet mapping; leet only when the token has a real letter (a pure number is dropped). */
    static String letters(String tok, boolean oneAsL) { return letters(tok, oneAsL ? 1 : 0); }

    /** mode 0: 1 = i, mode 1: 1 = l, mode 2: digits dropped (ASU123, Babi2000). */
    static String letters(String tok, int mode) {
        boolean oneAsL = mode == 1;
        String low = tok.toLowerCase(Locale.ROOT);
        boolean hasL = false;
        for (int i = 0; i < low.length(); i++) { char c = low.charAt(i); if (c >= 'a' && c <= 'z') { hasL = true; break; } }
        if (!hasL) return "";
        StringBuilder b = new StringBuilder(low.length());
        for (int i = 0; i < low.length(); i++) {
            char c0 = low.charAt(i);
            if (mode == 2 && c0 >= '0' && c0 <= '9') continue;
            char c = leet(c0, oneAsL);
            if (c >= 'a' && c <= 'z') b.append(c);
        }
        return b.toString();
    }

    /** camelCase parts of a raw token: "BabiGanteng" -> Babi, Ganteng; "ASUganteng" -> ASU, ganteng. */
    static List<String> camel(String tok) {
        List<String> out = new ArrayList<String>();
        int st = 0;
        for (int i = 1; i < tok.length(); i++) {
            char p = tok.charAt(i - 1), c = tok.charAt(i);
            boolean cut = Character.isLowerCase(p) && Character.isUpperCase(c);
            if (!cut && Character.isUpperCase(p) && Character.isLowerCase(c) && i - 1 > st) { out.add(tok.substring(st, i - 1)); st = i - 1; continue; }
            if (cut) { out.add(tok.substring(st, i)); st = i; }
        }
        out.add(tok.substring(st));
        return out;
    }

    // ================================================================== matching
    static boolean allowed(String sk, int s, int e) {
        for (Pattern p : ALLOWP) {
            Matcher m = p.matcher(sk);
            while (m.find()) if (m.start() <= s && m.end() >= e) return true;
        }
        return false;
    }

    static boolean tokenHit(String t) {
        if (t.length() == 0) return false;
        for (Pattern p : ALLOWP) if (p.matcher(t).matches()) return false;   // Pukis, Cocky
        for (Word w : WORDS) {
            if (!w.token && w.w.length() >= 4) continue;   // long words are handled by the skeleton scan
            if (w.fwd.matcher(t).matches()) return true;
            for (String sfx : w.w.length() <= 3 ? SHORT_SFX : SUFFIX) {
                if (t.length() > sfx.length() && t.endsWith(sfx) && w.fwd.matcher(t.substring(0, t.length() - sfx.length())).matches()) return true;
            }
        }
        return false;
    }

    /** One leet reading (mode, see letters) of the whole name. */
    static boolean scan(List<String> raw, int oneAsL) {
        List<String> toks = new ArrayList<String>();
        for (String r : raw) { String l = letters(r, oneAsL); if (l.length() > 0) toks.add(l); }
        // short / token-only words: separator tokens and camelCase parts
        for (String r : raw) {
            if (tokenHit(letters(r, oneAsL))) return true;
            List<String> parts = camel(r);
            if (parts.size() > 1) for (String p : parts) if (tokenHit(letters(p, oneAsL))) return true;
        }
        // skeleton with token boundaries
        StringBuilder sb = new StringBuilder();
        int n = toks.size();
        int[] starts = new int[n], ends = new int[n];
        for (int i = 0; i < n; i++) { starts[i] = sb.length(); sb.append(toks.get(i)); ends[i] = sb.length(); }
        String sk = sb.toString();
        if (tokenHit(sk)) return true;                       // whole name glued: "f*ck", "a s u"
        for (int i = 0; i < n; i++) {                        // runs of tiny pieces: "Hai a.s.u", "t a i kucing"
            if (toks.get(i).length() > 2) continue;
            StringBuilder r = new StringBuilder();
            for (int k = i; k < n && toks.get(k).length() <= 2; k++) { r.append(toks.get(k)); if (k > i && tokenHit(r.toString())) return true; }
        }
        if (sk.length() < 3) return false;
        for (Word w : WORDS) {
            if (w.token || w.w.length() < 4) continue;
            if (find(w.fwd, sk, starts, ends)) return true;
            if (w.rev != null && find(w.rev, sk, starts, ends)) return true;
        }
        return false;
    }

    static int tokAt(int[] starts, int[] ends, int pos) { for (int i = 0; i < starts.length; i++) if (pos >= starts[i] && pos < ends[i]) return i; return -1; }

    static boolean find(Pattern p, String sk, int[] starts, int[] ends) {
        Matcher m = p.matcher(sk);
        int from = 0;
        while (from < sk.length() && m.find(from)) {
            int s = m.start(), e = m.end();
            from = s + 1;
            int a = tokAt(starts, ends, s), b = tokAt(starts, ends, e - 1);
            boolean ok = a == b || (s == starts[a] && e == ends[b]);
            if (!ok) continue;
            if (allowed(sk, s, e)) continue;
            return true;
        }
        return false;
    }

    /** true = the name contains a forbidden word (strict, names only). */
    public static boolean bad(String name) {
        if (name == null) return false;
        String c = clean(name, true);
        List<String> raw = rawTokens(c);
        if (raw.isEmpty()) return false;
        return scan(raw, 0) || scan(raw, 1) || scan(raw, 2);
    }
}
