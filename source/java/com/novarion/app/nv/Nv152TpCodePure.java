package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * NovarioN 1.23 (C27 "Kode", worker r2): deterministic lyric → TypeScript/JavaScript-like code converter,
 * syntax tokenizer, file / function names, typing progress and terminal log lines. Pure Java (no android.*),
 * unit-tested in qa152/r2. Same input always gives the same output (no randomness except the explicit seed).
 *
 * Rules (applied in order on the normalised words of one lyric line):
 *  1. CJK / no-Latin lines → {@code sing("<line>");} (literal kept verbatim).
 *  2. Leading connector: and → "&& ", or → "|| ", but → "else ", so → "return ", because/cause/cuz → "await ".
 *  3. "what if …" → {@code whatIf(…)}; if / when / whenever → {@code if (…) {}}; while / until → {@code while (…) {}}.
 *  4. "X is|are|was|were|am Y…" (X one word) → {@code const x = y…;}.
 *  5. Subject-first (i, you, we, they, he, she, it, me, my, your, love, baby, …) → {@code subj.verb(args)}; an auxiliary
 *     (can, will, dont, gonna, wanna, never, …) joins the verb: "i can't stop" → {@code i.cantStop()}.
 *  6. Otherwise verb-first → {@code verb(args)}; a single interjection → {@code yeah();}.
 *  Args: groups split by and/or → {@code a && b}; quoted parts become string literals; numbers stay numbers;
 *  more than 3 words → the rest is chained as {@code .then(…)} in chunks of 3. Ends with ";" ("!" → non-null "!" in TS;
 *  a question gets "await " when it has no other prefix). Contractions: i'm → i am, i've → i have, i'll → i will,
 *  i'd → i would; other apostrophes are dropped ("it's" → its, "don't" → dont).
 */
public final class Nv152TpCodePure {
    private Nv152TpCodePure() {}

    // token types (low 4 bits); HUE bit selects the alternate palette for identifiers
    public static final byte T_PLAIN = 0, T_KEY = 1, T_STR = 2, T_NUM = 3, T_PUNCT = 4, T_BRACK = 5, T_OP = 6,
            T_COMMENT = 7, T_OBJ = 8, T_METHOD = 9, T_ARG = 10, T_TYPE = 11;
    public static final byte HUE = 0x10;

    /** One converted line. wordEnd[j] = number of code chars "typed" once source word j is sung (monotonic, last = length). */
    public static final class Line {
        public final String code;
        public final int[] wordEnd;
        public final byte[] type;
        public Line(String code, int[] wordEnd) {
            this.code = code == null ? "" : code;
            this.wordEnd = wordEnd == null ? new int[0] : wordEnd;
            this.type = types(this.code);
        }
    }

    static final Set<String> KEYWORDS = set("export", "async", "function", "await", "const", "let", "var", "if", "else", "while",
            "return", "new", "true", "false", "null", "undefined", "this", "typeof", "void", "as", "for", "of", "in", "yield",
            "import", "from", "default", "class", "extends", "interface", "type", "break", "continue", "do", "try", "catch");
    static final Set<String> SUBJ = set("i", "you", "we", "they", "he", "she", "it", "me", "my", "your", "our", "their",
            "this", "that", "love", "baby", "everybody", "nobody", "someone", "somebody", "everyone", "heart", "his", "her",
            "aku", "kamu", "kau", "dia", "kita", "kami", "mereka", "cinta", "hatiku", "engkau");
    static final Set<String> AUX = set("can", "cant", "cannot", "will", "wont", "would", "wouldnt", "should", "shouldnt", "could",
            "couldnt", "must", "do", "dont", "did", "didnt", "does", "doesnt", "gonna", "wanna", "gotta", "just", "never",
            "always", "still", "really", "have", "had", "might", "may", "ingin", "mau", "akan", "tak", "tidak", "takkan", "masih",
            "selalu", "pernah", "bisa", "sudah", "telah");
    static final Set<String> INTERJ = set("oh", "ohh", "ooh", "oooh", "yeah", "yeh", "hey", "whoa", "woah", "ah", "ahh", "la", "na",
            "uh", "mm", "mmm", "hmm", "baby", "yo", "ayy", "eh", "wo", "woo", "hoo");
    static final Set<String> BE = set("is", "are", "was", "were", "am", "adalah", "ialah");

    static Set<String> set(String... a) { Set<String> s = new HashSet<String>(); for (String x : a) s.add(x); return s; }

    // ---------------------------------------------------------------- names
    /** Normalised lowercase word pieces of a title (letters/digits of any script). */
    static ArrayList<String> titleWords(String title) {
        ArrayList<String> out = new ArrayList<String>();
        if (title == null) return out;
        StringBuilder cur = new StringBuilder();
        String s = title.toLowerCase(Locale.ROOT);
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == '\'' || cp == 0x2019) continue; // don't → dont
            if (Character.isLetterOrDigit(cp)) cur.appendCodePoint(cp);
            else if (cur.length() > 0) { out.add(cur.toString()); cur.setLength(0); }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    /** File name for the tab: override as-is (extension added when missing), else snake_case of the title + .ts/.js. */
    public static String fileName(String title, int lang, String override) {
        String ext = lang == 1 ? ".js" : ".ts";
        if (override != null && override.trim().length() > 0) {
            String o = override.trim();
            return o.indexOf('.') > 0 ? o : o + ext;
        }
        ArrayList<String> w = titleWords(title);
        StringBuilder sb = new StringBuilder();
        for (String x : w) {
            if (sb.length() + x.length() + 1 > 40) break;
            if (sb.length() > 0) sb.append('_');
            sb.append(x);
        }
        if (sb.length() == 0) sb.append("song");
        return sb.append(ext).toString();
    }

    /** camelCase function name from the title ("play" when empty). */
    public static String fnName(String title) {
        ArrayList<String> w = titleWords(title);
        String s = camel(w, 0, w.size());
        if (s.length() == 0) return "play";
        if (s.length() > 28) s = s.substring(0, 28);
        return s;
    }

    /** First code line(s) shown before the lyrics. */
    public static String header(String fn, int lang) {
        return "export async function " + (fn == null || fn.length() == 0 ? "play" : fn) + (lang == 1 ? "() {" : "(): Promise<void> {");
    }

    /** camelCase of words[a..b). Identifier never starts with a digit (prefixed with "_"). */
    static String camel(java.util.List<String> words, int a, int b) {
        StringBuilder sb = new StringBuilder();
        for (int k = a; k < b && k < words.size(); k++) {
            String x = words.get(k);
            if (x == null || x.length() == 0) continue;
            if (sb.length() == 0) sb.append(x);
            else {
                int cp = x.codePointAt(0);
                sb.appendCodePoint(Character.toUpperCase(cp)).append(x.substring(Character.charCount(cp)));
            }
        }
        if (sb.length() > 0 && Character.isDigit(sb.charAt(0)) && !allDigits(sb)) sb.insert(0, '_');
        return sb.toString();
    }

    static boolean allDigits(CharSequence s) {
        if (s.length() == 0) return false;
        for (int i = 0; i < s.length(); i++) if (!Character.isDigit(s.charAt(i))) return false;
        return true;
    }

    static boolean hasCjk(String s) {
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            Character.UnicodeScript sc;
            try { sc = Character.UnicodeScript.of(cp); } catch (Throwable t) { continue; }
            if (sc == Character.UnicodeScript.HAN || sc == Character.UnicodeScript.HIRAGANA || sc == Character.UnicodeScript.KATAKANA
                    || sc == Character.UnicodeScript.HANGUL || sc == Character.UnicodeScript.THAI) return true;
        }
        return false;
    }

    static boolean hasLetter(String s) {
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            if (Character.isLetterOrDigit(cp)) return true;
        }
        return false;
    }

    static String esc(String s) { return s.replace("\\", "\\\\").replace("\"", "\\\""); }

    // ---------------------------------------------------------------- converter
    /** normalised token: text, source word index, literal? */
    static final class Tok {
        final String s; final int src; final boolean lit;
        boolean brk; // clause ends after this token (source word ended with , ; :)
        Tok(String s, int src, boolean lit) { this.s = s; this.src = src; this.lit = lit; }
    }

    /** Builder that remembers, per source word, how far the code had been written when that word was emitted. */
    static final class B {
        final StringBuilder sb = new StringBuilder();
        final int[] end;
        B(int n) { end = new int[n]; }
        B put(String s, int src) {
            sb.append(s);
            if (src >= 0 && src < end.length && sb.length() > end[src]) end[src] = sb.length();
            return this;
        }
        Line done() {
            int prev = 0;
            for (int j = 0; j < end.length; j++) { if (end[j] < prev) end[j] = prev; prev = end[j]; }
            if (end.length > 0) end[end.length - 1] = sb.length();
            for (int j = 0; j < end.length; j++) if (end[j] > sb.length()) end[j] = sb.length();
            return new Line(sb.toString(), end);
        }
    }

    static boolean isQuote(int cp) { return cp == '"' || cp == 0x201C || cp == 0x201D || cp == 0x00AB || cp == 0x00BB; }

    /** Normalises source words into tokens (contractions expanded, quotes merged into literals, punctuation dropped). */
    static ArrayList<Tok> tokens(String[] src) {
        ArrayList<Tok> out = new ArrayList<Tok>();
        StringBuilder lit = null;
        int litSrc = -1;
        for (int j = 0; j < src.length; j++) {
            String w = src[j];
            if (lit == null && w.length() > 0 && isQuote(w.codePointAt(0))) {
                lit = new StringBuilder();
                litSrc = j;
                w = w.substring(Character.charCount(w.codePointAt(0)));
                if (w.length() > 0 && isQuote(w.codePointBefore(w.length()))) { // "word"
                    lit.append(w, 0, w.length() - Character.charCount(w.codePointBefore(w.length())));
                    out.add(new Tok("\"" + esc(lit.toString()) + "\"", j, true));
                    lit = null;
                    continue;
                }
                lit.append(w);
                continue;
            }
            if (lit != null) {
                boolean close = w.length() > 0 && isQuote(w.codePointBefore(w.length()));
                String body = close ? w.substring(0, w.length() - Character.charCount(w.codePointBefore(w.length()))) : w;
                if (lit.length() > 0) lit.append(' ');
                lit.append(body);
                if (close) {
                    out.add(new Tok("\"" + esc(lit.toString()) + "\"", j, true));
                    lit = null;
                }
                continue;
            }
            String lw = w.toLowerCase(Locale.ROOT).replace('\u2019', '\'');
            String core = stripPunct(lw);
            if (core.equals("i'm")) { out.add(new Tok("i", j, false)); out.add(new Tok("am", j, false)); markBrk(out, j, w); continue; }
            if (core.equals("i've")) { out.add(new Tok("i", j, false)); out.add(new Tok("have", j, false)); markBrk(out, j, w); continue; }
            if (core.equals("i'll")) { out.add(new Tok("i", j, false)); out.add(new Tok("will", j, false)); markBrk(out, j, w); continue; }
            if (core.equals("i'd")) { out.add(new Tok("i", j, false)); out.add(new Tok("would", j, false)); markBrk(out, j, w); continue; }
            StringBuilder c = new StringBuilder();
            for (int i = 0; i < core.length(); ) {
                int cp = core.codePointAt(i);
                i += Character.charCount(cp);
                if (Character.isLetterOrDigit(cp)) c.appendCodePoint(cp);
            }
            if (c.length() > 0) out.add(new Tok(c.toString(), j, false));
            markBrk(out, j, w);
        }
        if (lit != null) out.add(new Tok("\"" + esc(lit.toString()) + "\"", src.length - 1, true)); // unclosed quote
        return out;
    }

    static void markBrk(ArrayList<Tok> out, int j, String w) {
        if (out.isEmpty() || w.length() == 0) return;
        Tok l = out.get(out.size() - 1);
        if (l.src != j) return;
        char e = w.charAt(w.length() - 1);
        if (e == ',' || e == ';' || e == ':' || e == '\u2014' || e == '\u3001' || e == '\uFF0C') l.brk = true;
    }

    static String stripPunct(String w) {
        int a = 0, b = w.length();
        while (a < b && !Character.isLetterOrDigit(w.charAt(a))) a++;
        while (b > a && !Character.isLetterOrDigit(w.charAt(b - 1))) b--;
        return w.substring(a, b);
    }

    /** Converts one lyric line. lang 0 = TypeScript, 1 = JavaScript. Never null. */
    public static Line convert(String lyric, int lang) {
        try { return convert0(lyric, lang); } catch (Throwable t) { return new Line("", new int[0]); }
    }

    static Line convert0(String lyric, int lang) {
        String raw = lyric == null ? "" : lyric.trim();
        String[] src = Nv152TpKarPure.splitWords(raw);
        int n = src.length;
        if (n == 0) return new Line("", new int[0]);
        B b = new B(n);
        if (hasCjk(raw) || !hasLetter(raw)) {
            b.put("sing(\"", 0);
            for (int j = 0; j < n; j++) b.put(esc(src[j]) + (j + 1 < n ? " " : ""), j);
            b.put("\");", n - 1);
            return b.done();
        }
        ArrayList<Tok> tk = tokens(src);
        if (tk.isEmpty()) {
            b.put("// " + raw, n - 1);
            return b.done();
        }
        boolean question = raw.endsWith("?"), bang = raw.endsWith("!");
        int m = tk.size();
        // clauses split at "," ";" ":" (we live, we love, we lie → we.live(); we.love(); we.lie();)
        int a = 0, clause = 0;
        for (int k = 0; k < m; k++) {
            if (tk.get(k).brk || k == m - 1) {
                if (clause > 0) b.put(" ", tk.get(a).src);
                stmt(b, tk, a, k + 1, lang, k == m - 1 && bang, clause == 0 && question);
                clause++;
                a = k + 1;
                if (clause >= 4 && a < m) { // keep lines readable: the rest goes into one last clause
                    b.put(" ", tk.get(a).src);
                    stmt(b, tk, a, m, lang, bang, false);
                    break;
                }
            }
        }
        return b.done();
    }

    static String connector(String w) {
        if (w.equals("and") || w.equals("dan")) return "&& ";
        if (w.equals("or") || w.equals("atau")) return "|| ";
        if (w.equals("but") || w.equals("tapi") || w.equals("namun")) return "else ";
        if (w.equals("so")) return "return ";
        if (w.equals("because") || w.equals("cause") || w.equals("cuz") || w.equals("coz") || w.equals("karena")) return "await ";
        return null;
    }

    /** One statement for tk[i0..m). */
    static void stmt(B b, ArrayList<Tok> tk, int i0, int m, int lang, boolean bang, boolean question) {
        int i = i0;
        Tok f = tk.get(i);
        String prefix = f.lit ? null : connector(f.s);
        if (prefix != null && m - i > 1) { b.put(prefix, f.src); i++; } else prefix = null;
        if (prefix == null && question) b.put("await ", tk.get(i).src);
        Tok h = tk.get(i);
        String hw = h.lit ? "" : h.s;
        // what if …
        if (hw.equals("what") && i + 1 < m && !tk.get(i + 1).lit && tk.get(i + 1).s.equals("if")) {
            b.put("what", h.src).put("If(", tk.get(i + 1).src);
            if (i + 2 < m && !tk.get(i + 2).lit && SUBJ.contains(tk.get(i + 2).s) && m - (i + 2) >= 2) expr(b, tk, i + 2, m);
            else { args(b, tk, i + 2, m, true); }
            b.put(")", tk.get(m - 1).src);
            if (!(i + 2 < m && !tk.get(i + 2).lit && SUBJ.contains(tk.get(i + 2).s) && m - (i + 2) >= 2)) chainRest(b, tk, i + 2, m);
            end(b, tk.get(m - 1).src, lang, bang);
            return;
        }
        if ((hw.equals("if") || hw.equals("when") || hw.equals("whenever") || hw.equals("while") || hw.equals("until")
                || hw.equals("jika") || hw.equals("kalau") || hw.equals("saat") || hw.equals("ketika")) && i + 1 < m) {
            boolean loop = hw.equals("while") || hw.equals("until");
            b.put(loop ? "while (" : "if (", h.src);
            expr(b, tk, i + 1, m);
            b.put(") {}", tk.get(m - 1).src);
            return;
        }
        // all interjections: oh oh oh → oh().oh().oh();
        boolean allInt = true;
        for (int k = i; k < m; k++) if (tk.get(k).lit || !INTERJ.contains(tk.get(k).s)) { allInt = false; break; }
        if (allInt && m - i > 1) {
            int cnt = 0;
            for (int k = i; k < m && cnt < 5; k++, cnt++) b.put((cnt > 0 ? "." : "") + ident(tk.get(k).s) + "()", tk.get(k).src);
            end(b, tk.get(m - 1).src, lang, bang);
            return;
        }
        // X is Y
        if (i + 2 < m && !h.lit && !hw.equals("i") && !tk.get(i + 1).lit && BE.contains(tk.get(i + 1).s)) {
            b.put("const ", h.src).put(ident(hw), h.src).put(" = ", tk.get(i + 1).src);
            args(b, tk, i + 2, m, true);
            chainRest(b, tk, i + 2, m);
            end(b, tk.get(m - 1).src, lang, bang);
            return;
        }
        expr(b, tk, i, m);
        end(b, tk.get(m - 1).src, lang, bang);
    }

    static void end(B b, int last, int lang, boolean bang) {
        if (bang && lang == 0) b.put("!", last);
        b.put(";", last);
    }

    /** Expression for tk[a..m): subject-first / verb-first call with args + chained rest. */
    static void expr(B b, ArrayList<Tok> tk, int a, int m) {
        if (a >= m) { b.put("go()", tk.get(m - 1).src); return; }
        Tok h = tk.get(a);
        if (h.lit) { b.put("say(", h.src).put(h.s, h.src); args(b, tk, a + 1, m, false); b.put(")", tk.get(m - 1).src); return; }
        if (m - a == 1) {
            if (allDigits(h.s)) b.put("count(", h.src).put(h.s, h.src).put(")", h.src);
            else b.put(ident(h.s), h.src).put("()", h.src);
            return;
        }
        if (SUBJ.contains(h.s)) {
            b.put(ident(h.s), h.src).put(".", h.src);
            int v = a + 1;
            // verb (+ auxiliary)
            ArrayList<String> vw = new ArrayList<String>();
            int vEnd = v;
            if (!tk.get(v).lit) {
                vw.add(tk.get(v).s);
                vEnd = v + 1;
                if (AUX.contains(tk.get(v).s) && v + 1 < m && !tk.get(v + 1).lit && !SUBJ.contains(tk.get(v + 1).s)) { vw.add(tk.get(v + 1).s); vEnd = v + 2; }
            }
            if (vw.isEmpty()) { b.put("say(", tk.get(v).src); args(b, tk, v, m, true); b.put(")", tk.get(m - 1).src); return; }
            b.put(ident(camel(vw, 0, vw.size())) + "(", tk.get(vEnd - 1).src);
            args(b, tk, vEnd, m, true);
            b.put(")", tk.get(Math.min(m, vEnd + 3) - 1).src);
            chainRest(b, tk, vEnd, m);
            return;
        }
        // verb first
        b.put(ident(h.s) + "(", h.src);
        args(b, tk, a + 1, m, true);
        b.put(")", tk.get(Math.min(m, a + 1 + 3) - 1).src);
        chainRest(b, tk, a + 1, m);
    }

    /**
     * Arguments from tk[a..m) — only the FIRST chunk (up to 3 tokens) when chunk==true (the rest is chained by
     * {@link #chainRest}); and/or split into && / ||.
     */
    static void args(B b, ArrayList<Tok> tk, int a, int m, boolean chunk) {
        int stop = chunk ? Math.min(m, a + 3) : m;
        // don't break a group right before an "and"/"or": extend the chunk to the operator
        group(b, tk, a, stop);
    }

    static void group(B b, ArrayList<Tok> tk, int a, int stop) {
        ArrayList<String> words = new ArrayList<String>();
        int firstSrc = -1;
        boolean any = false;
        for (int k = a; k < stop; k++) {
            Tok t = tk.get(k);
            if (!t.lit && (t.s.equals("and") || t.s.equals("or") || t.s.equals("dan") || t.s.equals("atau"))) {
                if (!words.isEmpty()) { flushWords(b, words, firstSrc, tk.get(k - 1).src); any = true; }
                words.clear();
                if (any && k + 1 < stop) b.put(t.s.equals("or") || t.s.equals("atau") ? " || " : " && ", t.src);
                firstSrc = -1;
                continue;
            }
            if (t.lit) {
                if (!words.isEmpty()) { flushWords(b, words, firstSrc, tk.get(k - 1).src); words.clear(); b.put(", ", t.src); }
                b.put(t.s, t.src);
                any = true;
                firstSrc = -1;
                if (k + 1 < stop) b.put(", ", t.src);
                continue;
            }
            if (words.isEmpty()) firstSrc = t.src;
            words.add(t.s);
        }
        if (!words.isEmpty()) flushWords(b, words, firstSrc, tk.get(stop - 1).src);
    }

    static void flushWords(B b, ArrayList<String> words, int firstSrc, int lastSrc) {
        if (words.size() == 1 && allDigits(words.get(0))) { b.put(words.get(0), lastSrc); return; }
        String id = ident(camel(words, 0, words.size()));
        // emit progressively so typing follows the words
        if (firstSrc >= 0 && firstSrc != lastSrc && words.size() > 1) {
            String firstPart = ident(words.get(0));
            if (id.startsWith(firstPart)) { b.put(firstPart, firstSrc); b.put(id.substring(firstPart.length()), lastSrc); return; }
        }
        b.put(id, lastSrc);
    }

    /** Chains the tokens after the first 3-token chunk: .then(chunk) for each further chunk of 3. */
    static void chainRest(B b, ArrayList<Tok> tk, int a, int m) {
        for (int k = a + 3; k < m; k += 3) {
            int e = Math.min(m, k + 3);
            b.put(".then(", tk.get(k).src);
            group(b, tk, k, e);
            b.put(")", tk.get(e - 1).src);
        }
    }

    /** Identifier sanitising: keywords stay readable (they just get keyword colour), digits-first get "_". */
    static String ident(String s) {
        if (s == null || s.length() == 0) return "_";
        if (Character.isDigit(s.charAt(0)) && !allDigits(s)) return "_" + s;
        return s;
    }

    /** A user-edited code line: typed evenly across the n source words. */
    public static Line manual(String code, int nWords) {
        String c = code == null ? "" : code;
        int n = Math.max(1, nWords);
        int[] e = new int[n];
        for (int j = 0; j < n; j++) e[j] = Math.round(c.length() * (j + 1) / (float) n);
        return new Line(c, e);
    }

    // ---------------------------------------------------------------- tokenizer
    static boolean idStart(char c) { return Character.isLetter(c) || c == '_' || c == '$'; }
    static boolean idPart(char c) { return Character.isLetterOrDigit(c) || c == '_' || c == '$'; }

    /** Per-char token type (+ HUE bit for identifiers whose hash is odd). */
    public static byte[] types(String code) {
        int n = code == null ? 0 : code.length();
        byte[] t = new byte[n];
        if (n == 0) return t;
        int i = 0;
        boolean afterColon = false;
        while (i < n) {
            char c = code.charAt(i);
            if (c == '/' && i + 1 < n && code.charAt(i + 1) == '/') { for (int k = i; k < n; k++) t[k] = T_COMMENT; break; }
            if (c == '"' || c == '\'' || c == '`') {
                int k = i + 1;
                while (k < n && code.charAt(k) != c) { if (code.charAt(k) == '\\') k++; k++; }
                k = Math.min(n, k + 1);
                for (int q = i; q < k; q++) t[q] = T_STR;
                i = k;
                continue;
            }
            if (Character.isDigit(c)) {
                int k = i;
                while (k < n && (Character.isDigit(code.charAt(k)) || code.charAt(k) == '.')) k++;
                for (int q = i; q < k; q++) t[q] = T_NUM;
                i = k;
                continue;
            }
            if (idStart(c) || Character.isSurrogate(c)) {
                int k = i;
                while (k < n && (idPart(code.charAt(k)) || Character.isSurrogate(code.charAt(k)))) k++;
                String w = code.substring(i, k);
                int nx = k;
                while (nx < n && code.charAt(nx) == ' ') nx++;
                char nc = nx < n ? code.charAt(nx) : 0;
                byte ty;
                if (KEYWORDS.contains(w)) ty = T_KEY;
                else if (afterColon || w.equals("Promise") || (Character.isUpperCase(w.charAt(0)) && nc == '<')) ty = T_TYPE;
                else if (nc == '.' || (nc == '?' && nx + 1 < n && code.charAt(nx + 1) == '.')) ty = T_OBJ;
                else if (nc == '(') ty = T_METHOD;
                else ty = T_ARG;
                if (ty >= T_OBJ && ty <= T_ARG && (w.hashCode() & 1) == 1) ty |= HUE;
                for (int q = i; q < k; q++) t[q] = ty;
                afterColon = false;
                i = k;
                continue;
            }
            byte ty;
            if (c == '(' || c == ')' || c == '{' || c == '}' || c == '[' || c == ']') ty = T_BRACK;
            else if (c == '.' || c == ',' || c == ';') ty = T_PUNCT;
            else if (c == ' ') ty = T_PLAIN;
            else ty = T_OP;
            if (c == ':') afterColon = true;
            else if (c != ' ' && c != '<') afterColon = afterColon && c == '<';
            t[i] = ty;
            i++;
        }
        return t;
    }

    // ---------------------------------------------------------------- typing
    /**
     * Number of chars of L typed at t (fractional for smooth camera). With word timing (ws/we for exactly the
     * line's source-word count, given by the caller's word array length nGiven) follows the words; otherwise types
     * linearly across 85 % of the line ([ls, le]; le<=ls → 2 s).
     */
    public static float typed(Line L, long ls, long le, long[] ws, long[] we, int nGiven, long t) {
        if (L == null) return 0f;
        int len = L.code.length();
        if (len == 0 || t <= ls) return 0f;
        int n = L.wordEnd.length;
        if (n > 0 && nGiven == n && Nv152TpKarPure.wordTimed(ws, we, n)) {
            int j = -1;
            for (int k = 0; k < n; k++) if (ws[k] <= t) j = k; else break;
            if (j < 0) return 0f;
            int a = j == 0 ? 0 : L.wordEnd[j - 1], e = L.wordEnd[j];
            long d = Math.max(60L, we[j] - ws[j]);
            float f = Nv152TpKarPure.clamp01((t - ws[j]) / (float) d);
            float c = a + f * (e - a);
            return Math.min(len, c);
        }
        long span = le > ls ? Math.max(300L, (long) ((le - ls) * 0.85f)) : 2000L;
        return len * Nv152TpKarPure.clamp01((t - ls) / (float) span);
    }

    /** Time (ms) at which L is fully typed (same model as {@link #typed}). */
    public static long typedDone(Line L, long ls, long le, long[] ws, long[] we, int nGiven) {
        if (L == null || L.code.length() == 0) return ls;
        int n = L.wordEnd.length;
        if (n > 0 && nGiven == n && Nv152TpKarPure.wordTimed(ws, we, n)) return ws[n - 1] + Math.max(60L, we[n - 1] - ws[n - 1]);
        long span = le > ls ? Math.max(300L, (long) ((le - ls) * 0.85f)) : 2000L;
        return ls + span;
    }

    /** Identifiers of a code line in order, starting at char index from (for the autocomplete popup). */
    public static String[] idents(Line L, int from, int max) {
        ArrayList<String> out = new ArrayList<String>();
        if (L == null) return new String[0];
        String c = L.code;
        int i = Math.max(0, from);
        // start from the beginning of the identifier under the cursor
        while (i > 0 && i <= c.length() && i - 1 < c.length() && idPart(c.charAt(i - 1))) i--;
        while (i < c.length() && out.size() < max) {
            if (idStart(c.charAt(i)) && (i == 0 || !idPart(c.charAt(i - 1)))) {
                int k = i;
                while (k < c.length() && idPart(c.charAt(k))) k++;
                String w = c.substring(i, k);
                if (!KEYWORDS.contains(w) && !out.contains(w)) out.add(w);
                i = k;
            } else i++;
        }
        return out.toArray(new String[0]);
    }

    /** Index (char start) and end of the longest identifier in L, for the warning squiggle; {-1,-1} if none. */
    public static int[] longestIdent(Line L) {
        int bs = -1, be = -1;
        if (L == null) return new int[]{-1, -1};
        String c = L.code;
        int i = 0;
        while (i < c.length()) {
            if (idStart(c.charAt(i))) {
                int k = i;
                while (k < c.length() && idPart(c.charAt(k))) k++;
                String w = c.substring(i, k);
                if (!KEYWORDS.contains(w) && k - i > be - bs) { bs = i; be = k; }
                i = k;
            } else i++;
        }
        return new int[]{bs, be};
    }

    /** 270 (Nova 23:17): the terminal always runs the .js file, whatever editor language was picked for the tab. */
    public static String jsFile(String file) {
        String f = file == null || file.trim().length() == 0 ? "song.js" : file.trim();
        int dot = f.lastIndexOf('.');
        if (dot > 0) f = f.substring(0, dot) + ".js"; else f = f + ".js";
        return f;
    }

    /**
     * Terminal panel lines for the ending (270, Nova's reference video): exactly
     * {@code $ node src/<song>.js}, up to 4 lyric-code output lines taken evenly from the code, then
     * {@code \u2713 done in x.xx s} (drawn green). lang/doneWord kept for call-site compatibility; the
     * command and done line are fixed English like a real terminal, per Nova.
     */
    public static String[] terminal(Line[] lines, String file, int lang, long seed, String doneWord) {
        ArrayList<String> out = new ArrayList<String>();
        out.add("$ node src/" + jsFile(file));
        ArrayList<String> codes = new ArrayList<String>();
        if (lines != null) for (Line l : lines) if (l != null && l.code.length() > 0 && !l.code.startsWith("//")) codes.add(l.code);
        int pick = Math.min(4, codes.size());
        for (int k = 0; k < pick; k++) {
            int idx = pick == 1 ? 0 : (int) Math.round(k * (codes.size() - 1) / (double) (pick - 1));
            String c = codes.get(idx);
            if (c.endsWith(";")) c = c.substring(0, c.length() - 1);
            if (c.length() > 50) c = c.substring(0, 49) + "\u2026";   // 270: panel fits ~52 mono chars, was cut at 34
            out.add("\u203A " + c);
        }
        if (pick == 0) out.add("\u203A play()");   // 270: output line always present, even with no lyric lines
        float secs = 0.8f + 2.4f * Nv152TpKarPure.rnd(seed, 77);
        out.add("\u2713 done in " + String.format(Locale.ROOT, "%.2f s", secs));
        return out.toArray(new String[0]);
    }

    /**
     * 270: terminal timing that ALWAYS finishes inside the animation (preview and export share the renderer).
     * Returns {panelStart, firstLineStart, lineStepMs, typeMsPerLine, slideMs}. Normal case keeps the old
     * pacing (panel at endAt+700, lines every 300 ms typed in \u2264270 ms); when the lyrics end late and little
     * of dur is left, everything compresses so the last line (done) is fully typed by dur-200 and held.
     * dur \u2264 0 (unknown) = old pacing.
     */
    public static long[] termSchedule(long endAt, long dur, int nLines) {
        int n = Math.max(1, nLines);
        long panel = endAt + 700, first = panel + 350, step = 300, type = 270, slide = 450;
        if (dur > 0) {
            long deadline = dur - 200;                       // done line fully typed, then held to the end
            long need = first + (n - 1) * step + type;
            if (need > deadline) {
                long avail = Math.max(300L, deadline - endAt);   // time from ending start to deadline
                panel = endAt + Math.min(700L, avail / 4);
                slide = Math.min(450L, Math.max(120L, avail / 5));
                first = panel + Math.min(350L, Math.max(60L, avail / 8));
                long span = Math.max(120L, deadline - first);    // first line start .. done typed
                step = Math.max(40L, span / (n + 1));
                type = Math.max(40L, Math.min(270L, span - (n - 1) * step));
                if (first + (n - 1) * step + type > deadline) {  // ultra-short tail: squeeze to fit exactly
                    step = Math.max(20L, span / (n + 1));
                    type = Math.max(20L, deadline - first - (n - 1) * step);
                }
            }
        }
        return new long[]{panel, first, step, type, slide};
    }
}
