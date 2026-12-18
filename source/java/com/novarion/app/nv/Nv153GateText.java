package com.novarion.app.nv;

/** NovarioN 1.23 r2 (task 13): pure helpers for the block screen message translation (unit-tested in qa153/gate). */
public final class Nv153GateText {
    private Nv153GateText() {}

    /** App language (NvCtx.lang: id/in, en, fr, hu, ja, zh…) -> Google translate target. */
    public static String target(String l) {
        if (l == null || l.length() == 0) return "en";
        l = l.toLowerCase(java.util.Locale.ROOT);
        if (l.startsWith("id") || l.startsWith("in")) return "id";
        if (l.startsWith("zh")) return "zh-TW";   // the app's Chinese texts are Traditional
        int i = l.indexOf('-'); if (i < 0) i = l.indexOf('_');
        return i > 0 ? l.substring(0, i) : l;
    }

    /** Joins the translated segments of a translate_a/single?client=gtx&dt=t answer: [[["Hallo","Halo",...],[...]],...]. */
    public static String parseGtx(String json) {
        if (json == null) return null;
        String s = json.trim();
        if (!s.startsWith("[[[")) return null;
        StringBuilder out = new StringBuilder();
        // walk segments: each "[" + string + "," ... "]" at depth 2
        int depth = 0;
        boolean expectFirst = false;
        int n = s.length();
        for (int k = 0; k < n; k++) {
            char c = s.charAt(k);
            if (c == '"') {
                int e = k + 1;
                StringBuilder str = new StringBuilder();
                while (e < n) {
                    char d = s.charAt(e);
                    if (d == '\\' && e + 1 < n) {
                        char x = s.charAt(e + 1);
                        if (x == 'n') str.append('\n');
                        else if (x == 't') str.append('\t');
                        else if (x == 'r') str.append('\r');
                        else if (x == 'u' && e + 5 < n) {
                            try { str.append((char) Integer.parseInt(s.substring(e + 2, e + 6), 16)); } catch (Throwable t) { return null; }
                            e += 4;
                        } else str.append(x);
                        e += 2; continue;
                    }
                    if (d == '"') break;
                    str.append(d); e++;
                }
                if (expectFirst && depth == 3) out.append(str);
                expectFirst = false;
                k = e;
                continue;
            }
            if (c == '[') { depth++; expectFirst = depth == 3; continue; }
            if (c == ']') { depth--; if (depth == 1) break; expectFirst = false; continue; }
            if (c == ',') { expectFirst = false; continue; }
            if (depth == 3 && !Character.isWhitespace(c)) expectFirst = false;   // null / number as first element
        }
        String r = out.toString().trim();
        return r.length() == 0 ? null : r;
    }
}
