package com.novarion.app.nv;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;


public final class Nv152GcPure {
    private Nv152GcPure() {}

    public static final int OK = 0, EMPTY = 1, LONG = 2, LINK = 3, BAD = 4, CAPS = 5, SLOW = 6, REPEAT = 7;
    public static final int MAX = 300, COOLDOWN_MS = 3000;


    public static int check(String text) {
        if (text == null || text.trim().isEmpty() || invisible(text)) return EMPTY;
        if (text.length() > MAX) return LONG;
        if (link(text)) return LINK;
        if (bad(text)) return BAD;
        if (caps(text)) return CAPS;
        return OK;
    }


    static boolean invisible(String s) {
        for (int i = 0; i < s.length(); ) {
            int c = s.codePointAt(i); i += Character.charCount(c);
            if (Character.isWhitespace(c) || Character.isSpaceChar(c)) continue;
            int t = Character.getType(c);
            if (t == Character.FORMAT || t == Character.CONTROL || t == Character.NON_SPACING_MARK || t == Character.ENCLOSING_MARK) continue;
            if (c == 0x3164 || c == 0x115F || c == 0x1160 || c == 0xFFA0 || c == 0x2800 || c == 0x00AD || c == 0x034F
                    || (c >= 0xFE00 && c <= 0xFE0F)) continue;
            return false;
        }
        return true;
    }


    public static boolean caps(String s) {
        int letters = 0, up = 0;
        for (int i = 0; i < s.length(); ) {
            int c = s.codePointAt(i); i += Character.charCount(c);
            if (!Character.isLetter(c)) continue;
            letters++;
            if (Character.isUpperCase(c)) up++;
        }
        return letters >= 10 && up * 100 > letters * 70;
    }


    static String latin(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\u0430': c = 'a'; break; case '\u0435': c = 'e'; break; case '\u043E': c = 'o'; break;
                case '\u0440': c = 'p'; break; case '\u0441': c = 'c'; break; case '\u0445': c = 'x'; break;
                case '\u0443': c = 'y'; break; case '\u0456': c = 'i'; break; case '\u043A': c = 'k'; break;
                case '\u0442': c = 't'; break; case '\u043D': c = 'h'; break; case '\u043C': c = 'm'; break;
                case '\u0432': c = 'b'; break; case '\u0458': c = 'j'; break; case '\u0455': c = 's'; break;
                case '\u03B1': c = 'a'; break; case '\u03BF': c = 'o'; break; case '\u03B5': c = 'e'; break;
                case '\u03B9': c = 'i'; break; case '\u03BA': c = 'k'; break; case '\u03BD': c = 'v'; break;
                case '\u03C4': c = 't'; break; case '\u03C5': c = 'u'; break; case '\u0131': c = 'i'; break;
                case '\u200B': case '\u200C': case '\u200D': case '\u2060': case '\uFEFF': case '\u00AD': continue;
                default: break;
            }
            b.append(c);
        }
        return b.toString();
    }

    static String lowerNfkd(String s) {
        String d = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        StringBuilder b = new StringBuilder(d.length());
        for (int i = 0; i < d.length(); i++) {
            char c = d.charAt(i);
            if (Character.getType(c) == Character.NON_SPACING_MARK) continue;
            b.append(c);
        }
        return latin(b.toString());
    }


    static final String STRONG = "com|net|org|xyz|io|gg|ly|biz|info|site|online|shop|store|link|links|dev|app|tv|cc|ru|top|club|vip|live|fun|icu|pw|tk|ml|ga|cf|gq|ws|blog|cloud|tech|space|website|page|art|lol|cyou|sbs|click|buzz|best|pro|asia|news";
    static final String WEAK = "id|me|co|my|us|uk";

    static final String LABEL = "[a-z0-9-]*[a-z][a-z0-9-]*";
    static final Pattern P_SCHEME = Pattern.compile("(h\\s*t\\s*t\\s*p\\s*s?\\s*:\\s*/\\s*/|w\\s*w\\s*w\\s*\\.|hxxps?://)");
    static final Pattern P_SHORT = Pattern.compile("(^|[^a-z0-9])(bit\\s*\\.\\s*ly|t\\s*\\.\\s*me\\s*/|wa\\s*\\.\\s*me|s\\s*\\.\\s*id\\s*/|tinyurl|linktr\\s*\\.\\s*ee|discord\\s*\\.\\s*gg|chat\\s*\\.\\s*whatsapp)");

    static final Pattern P_OBF = Pattern.compile("\\s*[\\(\\[\\{<]\\s*(dot|titik|\\.)\\s*[\\)\\]\\}>]\\s*");
    static final Pattern P_DOM = Pattern.compile("(^|[^a-z0-9-])" + LABEL + "\\.(" + STRONG + "|" + WEAK + ")(?![a-z0-9])");

    static final Pattern P_SP1 = Pattern.compile("(^|[^a-z0-9-])" + LABEL + "\\s+\\.\\s*(" + STRONG + "|" + WEAK + ")(?![a-z0-9])");

    static final Pattern P_SP2 = Pattern.compile("(^|[^a-z0-9-])" + LABEL + "\\.\\s+(" + STRONG + ")(?![a-z0-9])");

    static final Pattern P_WORD = Pattern.compile("(^|[^a-z0-9-])" + LABEL + "\\s+(dot|titik)\\s+(" + STRONG + "|id)(?![a-z0-9])");

    public static boolean link(String text) {
        if (text == null) return false;
        String s = latin(Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT));
        s = s.replace('\u3002', '.').replace('\uFF0E', '.').replace('\u2024', '.').replace('\u00B7', '.');
        if (P_SCHEME.matcher(s).find()) return true;
        if (P_SHORT.matcher(s).find()) return true;
        if (P_WORD.matcher(s).find()) return true;
        String o = P_OBF.matcher(s).replaceAll(".");
        if (P_DOM.matcher(o).find()) return true;
        if (P_SP1.matcher(o).find()) return true;
        if (P_SP2.matcher(o).find()) return true;
        return false;
    }


    static final String[] WORDS = {

            "anjing", "anjg", "anjj", "ajg", "anj", "njing", "babi", "bangsat", "bngst", "bgst", "bgsd", "bajingan", "keparat", "kampret",
            "brengsek", "sialan", "monyet", "goblok", "goblog", "gblk", "tolol", "asu", "asw", "tai", "taik", "tahi", "jancok", "jancuk",
            "dancok", "jancik", "cok", "cuk", "kontol", "kntl", "kntol", "memek", "mmk", "ngentot", "ngentod", "ngntd", "ngtd", "entot", "dientot", "dientod", "entod",
            "ngewe", "ewe", "jembut", "pepek", "peler", "itil", "toket", "lonte", "pelacur", "jablay", "perek", "bencong", "bokep",
            "sange", "coli", "kimak", "pukimak", "puki", "cibai", "pantek", "pukimai",

            "fuck", "fck", "fuk", "fvck", "fucker", "fucking", "wtf", "stfu", "shit", "bullshit", "bitch", "bastard", "asshole",
            "dickhead", "cunt", "whore", "slut", "pussy", "nigger", "nigga", "faggot", "fag", "retard", "tranny", "porn", "porno",
            "wanker", "twat", "motherfucker"
    };

    static final String[] CONTAINS = {
            "kontol", "ngentot", "ngentod", "memek", "fuck", "fvck", "bitch", "asshole", "bullshit", "nigger", "faggot", "bajingan",
            "bangsat", "jancok", "jancuk", "pelacur", "bokep", "jembut", "pukimak"
    };
    static final String[] SUFFIX = {"nya", "lah", "lu", "lo", "loe", "mu", "kau", "an", "in", "kan", "ku", "deh", "sih", "tuh", "dah",
            "ya", "la", "s", "es", "er", "ers", "ing", "ed", "y", "ty"};

    static final Set<String> W = new HashSet<String>(), WC = new HashSet<String>();
    static final List<String> C = new ArrayList<String>(), CC = new ArrayList<String>();
    static {
        for (String w : WORDS) { W.add(w); WC.add(fold(w)); }
        for (String w : CONTAINS) { C.add(w); CC.add(fold(w)); }
    }


    static String fold(String s) {
        StringBuilder b = new StringBuilder(s.length());
        char prev = 0;
        for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c != prev) b.append(c); prev = c; }
        return b.toString();
    }

    static boolean hasLetter(String s) {
        for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c >= 'a' && c <= 'z') return true; }
        return false;
    }


    public static String norm(String token, boolean oneAsL) {
        String d = lowerNfkd(token);
        boolean leet = hasLetter(d);
        StringBuilder b = new StringBuilder(d.length());
        for (int i = 0; i < d.length(); i++) {
            char c = d.charAt(i);
            if (leet) switch (c) {
                case '0': c = 'o'; break;
                case '1': case '!': case '|': c = oneAsL ? 'l' : 'i'; break;
                case '3': c = 'e'; break;
                case '4': case '@': c = 'a'; break;
                case '5': case '$': c = 's'; break;
                case '7': case '+': c = 't'; break;
                case '8': c = 'b'; break;
                case '9': case '6': c = 'g'; break;
                default: break;
            }
            if (c >= 'a' && c <= 'z') b.append(c);
        }
        return b.toString();
    }

    static boolean inWords(String x, Set<String> set) {
        if (x.length() == 0) return false;
        if (set.contains(x)) return true;
        for (String s : SUFFIX) {
            if (x.length() > s.length() + 3 && x.endsWith(s)) {
                String root = x.substring(0, x.length() - s.length());
                if (root.length() >= 4 && set.contains(root)) return true;
            }
        }
        return false;
    }

    static boolean contains(String x, List<String> roots) {
        for (String r : roots) if (x.indexOf(r) >= 0) return true;
        return false;
    }


    static boolean hit(String x, boolean strict) {
        if (x.length() < 2) return false;
        String f = fold(x);
        boolean rep = !f.equals(x);
        if (strict) return x.length() >= 5 && (W.contains(x) || (rep && WC.contains(f)));
        if (inWords(x, W) || contains(x, C)) return true;
        return rep && (inWords(f, WC) || contains(f, CC));
    }

    static boolean hitBoth(String raw, boolean strict) {
        return hit(norm(raw, false), strict) || hit(norm(raw, true), strict);
    }

    static final String EDGE = "!|.,;:?\"'`()[]{}<>*~-_=/\\\u2026\u00AB\u00BB\u201C\u201D\u2018\u2019";
    static final Pattern SPLIT = Pattern.compile("[^\\p{L}\\p{N}@$!|+*]+");


    static String trimEdge(String t) {
        int a = 0, b = t.length();
        while (a < b && EDGE.indexOf(t.charAt(a)) >= 0) a++;
        while (b > a && EDGE.indexOf(t.charAt(b - 1)) >= 0) b--;
        return t.substring(a, b);
    }

    public static boolean bad(String text) {
        if (text == null) return false;
        String low = lowerNfkd(text);
        String[] raw = low.trim().split("\\s+");
        List<String> toks = new ArrayList<String>();
        for (String r : raw) { String t = trimEdge(r); if (t.length() > 0) toks.add(t); }

        for (String t : toks) {
            if (hitBoth(t, false)) return true;
            String[] parts = SPLIT.split(t);
            if (parts.length > 1) for (String p : parts) { String q = trimEdge(p); if (q.length() > 0 && hitBoth(q, false)) return true; }
        }

        int n = toks.size();
        String[] nm = new String[n], nl = new String[n];
        for (int i = 0; i < n; i++) { nm[i] = norm(toks.get(i), false); nl[i] = norm(toks.get(i), true); }
        for (int i = 0; i < n; i++) {
            if (nm[i].length() == 0 || nm[i].length() > 2) continue;
            StringBuilder a = new StringBuilder(), b = new StringBuilder();
            int k = i; boolean allOne = true;
            while (k < n && nm[k].length() >= 1 && nm[k].length() <= 2) {
                a.append(nm[k]); b.append(nl[k]);
                if (nm[k].length() > 1) allOne = false;

                if (k > i && (allOne || a.length() >= 4) && (hit(a.toString(), false) || hit(b.toString(), false))) return true;
                k++;
            }
        }

        for (int i = 0; i + 1 < n; i++) {
            if (hit(nm[i] + nm[i + 1], true) || hit(nl[i] + nl[i + 1], true)) return true;
        }
        return false;
    }


    public static final class Gate {
        long lastOk;
        final String[] last = new String[2];

        static String key(String s) { return s == null ? "" : s.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT); }


        public synchronized int check(String text, long now) {
            if (lastOk > 0 && now - lastOk < COOLDOWN_MS && now >= lastOk) return SLOW;
            String k = key(text);
            if (k.equals(last[0]) && k.equals(last[1])) return REPEAT;
            return OK;
        }


        public synchronized int waitSec(long now) {
            long left = COOLDOWN_MS - (now - lastOk);
            return left <= 0 ? 0 : (int) ((left + 999) / 1000);
        }


        public synchronized void sent(String text, long now) {
            lastOk = now;
            last[1] = last[0];
            last[0] = key(text);
        }
    }


    public static String newId(long now, long rnd) {
        String r = Long.toHexString(rnd | 0x100000000000L);
        return Long.toString(now, 36) + r.substring(r.length() - 6);
    }
}
