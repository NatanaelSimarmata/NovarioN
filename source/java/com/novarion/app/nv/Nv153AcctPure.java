package com.novarion.app.nv;


public final class Nv153AcctPure {
    private Nv153AcctPure() {}

    public static final int NAME_MIN = 2, NAME_MAX = 28, BIO_MAX = 150, BIO_LINES = 4;
    public static final int OK = 0, EMPTY = 1, SHORT = 2, LONG = 3, LINES = 4, LINK = 5, BAD = 6;


    static boolean edgeBlank(int c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c) || c == 0xFEFF || c == 0x200B || c == 0x180E
                || c == 0x3164 || c == 0x115F || c == 0x1160 || c == 0xFFA0 || c == 0x2800;
    }


    public static String trim(String s) {
        if (s == null) return "";
        int a = 0, b = s.length();
        while (a < b) { int c = s.codePointAt(a); if (!edgeBlank(c)) break; a += Character.charCount(c); }
        while (b > a) { int c = s.codePointBefore(b); if (!edgeBlank(c)) break; b -= Character.charCount(c); }
        return s.substring(a, b);
    }

    public static int codePoints(String s) { return s == null ? 0 : s.codePointCount(0, s.length()); }


    static boolean extend(int c) {
        int t = Character.getType(c);
        if (t == Character.NON_SPACING_MARK || t == Character.ENCLOSING_MARK || t == Character.COMBINING_SPACING_MARK) return true;
        return (c >= 0xFE00 && c <= 0xFE0F) || (c >= 0xE0100 && c <= 0xE01EF)
                || (c >= 0x1F3FB && c <= 0x1F3FF)
                || (c >= 0xE0020 && c <= 0xE007F)
                || c == 0x200C;
    }
    static boolean regional(int c) { return c >= 0x1F1E6 && c <= 0x1F1FF; }
    static boolean hangulL(int c) { return (c >= 0x1100 && c <= 0x115F) || (c >= 0xA960 && c <= 0xA97C); }
    static boolean hangulVT(int c) { return (c >= 0x1160 && c <= 0x11FF) || (c >= 0xD7B0 && c <= 0xD7FB); }


    public static int graphemes(String s) {
        if (s == null || s.isEmpty()) return 0;
        int n = 0, i = 0, len = s.length();
        int prev = -1; boolean joinNext = false; int riRun = 0;
        while (i < len) {
            int c = s.codePointAt(i); i += Character.charCount(c);
            boolean newCluster;
            if (prev < 0) newCluster = true;
            else if (joinNext) newCluster = false;
            else if (c == 0x200D) newCluster = false;
            else if (extend(c)) newCluster = false;
            else if (prev == '\r' && c == '\n') newCluster = false;
            else if (regional(c) && regional(prev) && riRun % 2 == 1) newCluster = false;
            else if (hangulVT(c) && (hangulL(prev) || hangulVT(prev) || (prev >= 0xAC00 && prev <= 0xD7A3))) newCluster = false;
            else newCluster = true;
            if (newCluster) n++;
            joinNext = c == 0x200D;
            riRun = regional(c) ? (newCluster ? 1 : riRun + 1) : 0;
            prev = c;
        }
        return n;
    }


    public static String cut(String s, int max) {
        if (s == null) return "";
        if (graphemes(s) <= max) return s;
        int n = 0, i = 0, len = s.length(), end = 0;
        int prev = -1; boolean joinNext = false; int riRun = 0;
        while (i < len) {
            int start = i;
            int c = s.codePointAt(i); i += Character.charCount(c);
            boolean newCluster;
            if (prev < 0) newCluster = true;
            else if (joinNext || c == 0x200D || extend(c)) newCluster = false;
            else if (prev == '\r' && c == '\n') newCluster = false;
            else if (regional(c) && regional(prev) && riRun % 2 == 1) newCluster = false;
            else if (hangulVT(c) && (hangulL(prev) || hangulVT(prev) || (prev >= 0xAC00 && prev <= 0xD7A3))) newCluster = false;
            else newCluster = true;
            if (newCluster) { n++; if (n > max) { end = start; break; } }
            joinNext = c == 0x200D;
            riRun = regional(c) ? (newCluster ? 1 : riRun + 1) : 0;
            prev = c;
            end = i;
        }
        return trim(s.substring(0, end)) + "\u2026";
    }


    public static int name(String raw) {
        String s = trim(raw);
        if (s.isEmpty()) return EMPTY;
        int g = graphemes(s);
        if (g < NAME_MIN) return SHORT;
        if (g > NAME_MAX || codePoints(s) > NAME_MAX) return LONG;
        return OK;
    }


    public static String counter(String raw, int max) { return graphemes(trim(raw)) + "/" + max; }


    public static int lines(String s) {
        if (s == null || s.isEmpty()) return 0;
        int n = 1;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == '\n') n++;
        return n;
    }


    public static String cleanBio(String raw) {
        if (raw == null) return "";
        String s = raw.replace("\r\n", "\n").replace('\r', '\n');
        String[] ls = s.split("\n", -1);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < ls.length; i++) { if (i > 0) b.append('\n'); b.append(trimEnd(ls[i])); }
        return trim(b.toString());
    }
    static String trimEnd(String s) {
        int b = s.length();
        while (b > 0) { int c = s.codePointBefore(b); if (!edgeBlank(c)) break; b -= Character.charCount(c); }
        return s.substring(0, b);
    }


    public static int bio(String raw) {
        String s = cleanBio(raw);
        if (s.isEmpty()) return OK;
        if (graphemes(s) > BIO_MAX || codePoints(s) > BIO_MAX) return LONG;
        if (lines(s) > BIO_LINES) return LINES;
        if (Nv152GcPure.link(s)) return LINK;
        if (Nv152GcPure.bad(s)) return BAD;
        return OK;
    }


    public static boolean artId(String id) {
        if (id == null || id.length() < 2 || id.length() > 128) return false;
        if (id.startsWith("__") && id.endsWith("__")) return false;
        for (int i = 0; i < id.length(); i++) {
            char c = id.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_' || c == '-')) return false;
        }
        return true;
    }


    public static String artThumb(String u) {
        if (u == null) return "";
        if (!(u.startsWith("https://") || u.startsWith("http://"))) return "";
        return u.length() > 1000 ? "" : u;
    }

    public static String artName(String n) {
        String s = trim(n == null ? "" : n);
        return s.length() > 200 ? s.substring(0, 200) : s;
    }


    public static String artSig(String name, String thumb, long at) { return Integer.toHexString((name + "\u0001" + thumb + "\u0001" + at).hashCode()); }
}
