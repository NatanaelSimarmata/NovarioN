package com.novarion.app.nv;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * NovarioN 1.23 (worker aq) — C13/C14 pure logic of the per-song source chain (no android.* -> unit-tested in qa152/aq).
 *
 *  High          : JioSaavn AAC "320" (STRICT match) -> YouTube best
 *  Ultra/Lossless: own lossless file (Musik lokal / WebDAV / SMB) -> Internet Archive FLAC (netlabels; etree = live only)
 *                  -> JioSaavn 320 -> YouTube best
 * Strict match = artist + title + duration (±3 s); karaoke/cover/remix/live/… versions are rejected unless the YouTube title
 * has the same word. "Lossless" is only ever claimed for sources 1/2 with a lossless container (FLAC/WAV/AIFF/ALAC/APE/WV/TTA/DSD).
 */
final class Nv152AqPure {
    private Nv152AqPure() {}

    // ================================================================== sources (also the persisted ids — never renumber)
    static final int SRC_YT = 0, SRC_JS = 1, SRC_IA = 2, SRC_LOCAL = 3;
    static final int SRC_GD = 4;   // 1.23 r33 (189-a): third-party FLAC via GD Studio API (Netease / JOOX catalogues)
    static volatile int DUR_TOL_S = 3; // 248: Sumber tolerance
    /** 1.23 r2 (153-aq): wider window, only for JioSaavn songs with a real (non-"instrumental") language + exact artist/title. */
    static volatile int DUR_TOL_WIDE_S = 6;

    static boolean lossless(int src) { return src == SRC_IA || src == SRC_LOCAL || src == SRC_GD; }

    // ================================================================== mini JSON (objects -> LinkedHashMap, arrays -> ArrayList)
    static Object json(String s) {
        if (s == null) return null;
        try { int[] p = {0}; Object o = val(s, p); return o; } catch (RuntimeException e) { return null; }
    }

    private static void ws(String s, int[] p) { while (p[0] < s.length() && s.charAt(p[0]) <= ' ') p[0]++; }

    private static Object val(String s, int[] p) {
        ws(s, p);
        if (p[0] >= s.length()) throw new RuntimeException("eof");
        char c = s.charAt(p[0]);
        if (c == '{') {
            p[0]++;
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            ws(s, p);
            if (s.charAt(p[0]) == '}') { p[0]++; return m; }
            while (true) {
                ws(s, p);
                String k = str(s, p);
                ws(s, p);
                if (s.charAt(p[0]) != ':') throw new RuntimeException(":");
                p[0]++;
                m.put(k, val(s, p));
                ws(s, p);
                char d = s.charAt(p[0]++);
                if (d == '}') return m;
                if (d != ',') throw new RuntimeException(",");
            }
        }
        if (c == '[') {
            p[0]++;
            List<Object> l = new ArrayList<Object>();
            ws(s, p);
            if (s.charAt(p[0]) == ']') { p[0]++; return l; }
            while (true) {
                l.add(val(s, p));
                ws(s, p);
                char d = s.charAt(p[0]++);
                if (d == ']') return l;
                if (d != ',') throw new RuntimeException(",");
            }
        }
        if (c == '"') return str(s, p);
        if (s.startsWith("true", p[0])) { p[0] += 4; return Boolean.TRUE; }
        if (s.startsWith("false", p[0])) { p[0] += 5; return Boolean.FALSE; }
        if (s.startsWith("null", p[0])) { p[0] += 4; return null; }
        int st = p[0];
        while (p[0] < s.length() && "+-0123456789.eE".indexOf(s.charAt(p[0])) >= 0) p[0]++;
        if (st == p[0]) throw new RuntimeException("bad");
        return Double.valueOf(s.substring(st, p[0]));
    }

    private static String str(String s, int[] p) {
        if (s.charAt(p[0]) != '"') throw new RuntimeException("\"");
        p[0]++;
        StringBuilder b = new StringBuilder();
        while (true) {
            char c = s.charAt(p[0]++);
            if (c == '"') return b.toString();
            if (c != '\\') { b.append(c); continue; }
            char e = s.charAt(p[0]++);
            switch (e) {
                case 'n': b.append('\n'); break;
                case 't': b.append('\t'); break;
                case 'r': b.append('\r'); break;
                case 'b': b.append('\b'); break;
                case 'f': b.append('\f'); break;
                case 'u': b.append((char) Integer.parseInt(s.substring(p[0], p[0] + 4), 16)); p[0] += 4; break;
                default: b.append(e);
            }
        }
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> obj(Object o) { return o instanceof Map ? (Map<String, Object>) o : null; }
    @SuppressWarnings("unchecked")
    static List<Object> arr(Object o) { return o instanceof List ? (List<Object>) o : null; }
    static String s(Map<String, Object> m, String k) {
        if (m == null) return null;
        Object o = m.get(k);
        if (o == null) return null;
        if (o instanceof Double) { double d = (Double) o; return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d); }
        return String.valueOf(o);
    }

    // ================================================================== text normalisation
    static String unescape(String t) {
        if (t == null) return "";
        return t.replace("&quot;", "\"").replace("&#039;", "'").replace("&#39;", "'").replace("&apos;", "'")
                .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
    }

    /** lower case, no accents, '&' -> and, punctuation -> space, single spaces. */
    static String norm(String t) {
        if (t == null) return "";
        String x = Normalizer.normalize(unescape(t), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        x = x.toLowerCase(Locale.ROOT).replace('’', '\'').replace("'", "").replace("&", " and ");
        StringBuilder b = new StringBuilder(x.length());
        for (int i = 0; i < x.length(); i++) {
            char c = x.charAt(i);
            b.append(Character.isLetterOrDigit(c) ? c : ' ');
        }
        return b.toString().replaceAll("\\s+", " ").trim();
    }

    /** Words that only describe the upload (never a different recording) -> bracket removed from the title. */
    static final String[] BENIGN = {"official", "music", "video", "audio", "lyric", "lyrics", "visualizer", "visualiser", "mv", "m v", "hd", "hq",
            "4k", "explicit", "clean", "remaster", "remastered", "from", "feat", "ft", "featuring", "with", "prod", "music video",
            "color coded", "eng sub", "sub indo", "audio only", "official music video", "official audio", "official video",
            // 320: edisi bukan identitas rekaman (deluxe/expanded/anniversary/hi-res/bonus track) — artis persis + durasi tetap dijaga
            "deluxe", "expanded", "anniversary", "edition", "special", "collector", "collectors", "bonus", "track", "hi", "res", "hires"};

    /**
     * Version words: if the candidate title has one and the YouTube title doesn't, it's a different recording -> rejected.
     * Whole words / phrases on the normalised text.
     */
    static final String[] BAD = {"karaoke", "piano", "cover", "covered", "instrumental", "sped up", "speed up", "spedup", "slowed",
            "nightcore", "remix", "rmx", "live", "8d", "reverb", "lofi", "lo fi", "mashup", "medley", "tribute", "originally performed",
            "in the style of", "made famous", "hardstyle", "techno", "mix", "edit", "acoustic", "guitar", "violin", "cello", "orchestral",
            "orchestra", "music box", "8 bit", "8bit", "lullaby", "acapella", "a cappella", "demo", "extended", "bass boosted",
            "remake", "rendition", "chipmunk", "unplugged", "flip", "version", "ver", "dnb", "phonk", "jersey"};

    static boolean hasWord(String normText, String phrase) {
        if (normText.length() == 0) return false;
        String t = " " + normText + " ";
        return t.contains(" " + phrase + " ");
    }

    /** First version word of cand that the reference title (YouTube) does not contain, or null. */
    static String badWord(String candTitle, String refTitle) {
        String c = norm(candTitle), r = norm(refTitle);
        for (String w : BAD) {
            if (!hasWord(c, w) || hasWord(r, w)) continue;
            // "version"/"ver" alone are fine when the only other words are benign (e.g. "Album Version", "Radio Version" -> duration decides)
            if (("version".equals(w) || "ver".equals(w)) && benignVersion(c)) continue;
            if ("extended".equals(w) && hasWord(c, "extended edition")) continue;   // 320 edisi, bukan extended mix
            return w;
        }
        return null;
    }

    static boolean benignVersion(String c) {
        return hasWord(c, "album version") || hasWord(c, "original version") || hasWord(c, "radio version") || hasWord(c, "single version")
                || hasWord(c, "explicit version") || hasWord(c, "clean version") || hasWord(c, "deluxe version")
                || hasWord(c, "expanded version") || hasWord(c, "anniversary version") || hasWord(c, "hi res version");
    }

    /** Title core: bracket parts with only benign words removed, "feat. X" tail removed, "Artist - " prefix removed. */
    static String core(String title, List<String> artists) {
        String t = unescape(title == null ? "" : title);
        // remove bracketed segments whose words are benign (keep others: "(Remix)" stays -> different core)
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < t.length()) {
            char c = t.charAt(i);
            int close = c == '(' ? t.indexOf(')', i) : c == '[' ? t.indexOf(']', i) : c == '{' ? t.indexOf('}', i) : -1;
            if (close > i) {
                String inner = norm(t.substring(i + 1, close));
                if (benignSeg(inner)) { i = close + 1; continue; }
            }
            out.append(c);
            i++;
        }
        String o = out.toString();
        // 1.23 r2: "Faded | Official Music Video" / "Title | Artist" uploads: drop a pipe tail made only of benign words or artist names
        int bar = o.indexOf(" | ");
        if (bar > 0) {
            String tail = norm(o.substring(bar + 3));
            boolean drop = benignSeg(tail);
            if (!drop && artists != null) for (String a : artists) { String an = norm(cleanArtist(a)); if (an.length() > 0 && tail.equals(an)) { drop = true; break; } }
            if (drop) o = o.substring(0, bar);
        }
        // 1.23 r2: "AlanWalkerVEVO" channel uploads titled "Alan Walker - Faded": left part is one of the artists -> drop it
        int dash = o.indexOf(" - ");
        if (dash > 0 && artists != null && o.length() > dash + 3) {
            List<String> left = new ArrayList<String>(); left.add(o.substring(0, dash));
            if (artistMatch(left, artists)) o = o.substring(dash + 3);
        }
        // 320: sufiks edisi sesudah dash bukan identitas: "Song - Deluxe Edition" / "- 2024 Remaster" = lagu yang sama
        o = o.replaceAll("(?i)(\\s+-\\s+(deluxe|expanded|anniversary|special|collector'?s?|hi-?res|bonus track|extended edition|remaster(ed)?(\\s+\\d{4})?|\\d{4}\\s+remaster(ed)?)(\\s+(edition|version))?)+\\s*$", "");
        String n = norm(o);
        // " feat X" / " ft X" / " featuring X" tail without brackets
        for (String f : new String[]{" feat ", " ft ", " featuring "}) {
            int k = (" " + n + " ").indexOf(f);
            if (k > 0) n = n.substring(0, k - 1 + 1 > n.length() ? n.length() : k).trim();
        }
        // "Artist - Title" uploads
        if (artists != null) for (String a : artists) {
            String an = norm(cleanArtist(a));
            if (an.length() > 0 && n.startsWith(an + " ") && n.length() > an.length() + 1) {
                String rest = n.substring(an.length() + 1).trim();
                if (rest.length() > 0) { n = rest; break; }
            }
        }
        return n;
    }

    static boolean benignSeg(String inner) {
        if (inner.length() == 0) return true;
        if (inner.startsWith("from ") || inner.startsWith("feat ") || inner.startsWith("ft ") || inner.startsWith("featuring ")
                || inner.startsWith("with ") || inner.startsWith("prod ")) return true;
        if (inner.matches("(\\d{4} )?remaster(ed)?( \\d{4})?( version)?")) return true;
        for (String w : inner.split(" ")) {
            boolean ok = false;
            for (String b : BENIGN) if (b.equals(w)) { ok = true; break; }
            if (!ok && !w.matches("\\d{4}")) return false;
        }
        return true;
    }

    static boolean titleMatch(String ref, List<String> refArtists, String cand) {
        String a = core(ref, refArtists), b = core(cand, refArtists);
        if (a.length() == 0 || b.length() == 0) return false;
        return a.equals(b);
    }

    /** Splits "A & B", "A, B", "A x B", "A feat. B" into names (the full string is kept too). */
    static List<String> splitArtists(List<String> in) {
        List<String> out = new ArrayList<String>();
        if (in == null) return out;
        for (String a0 : in) {
            String a = cleanArtist(a0);
            if (a == null) continue;
            String full = norm(a);
            if (full.length() == 0) continue;
            if (!out.contains(full)) out.add(full);
            String raw = unescape(a).replaceAll("(?i)\\s+(x|vs\\.?|feat\\.?|ft\\.?|featuring|with|and)\\s+", ",");
            for (String p : raw.split("[,&/;+]")) {
                String n = norm(p);
                if (n.length() >= 2 && !out.contains(n)) out.add(n);
            }
        }
        return out;
    }

    /**
     * 1.23 r2: YouTube channel names used as "artist" on video uploads: "Ed Sheeran - Topic", "AlanWalkerVEVO", "Tulus Official",
     * "Coldplay (Official)". Suffixes removed; the rest must still equal a candidate artist.
     */
    static String cleanArtist(String a) {
        if (a == null) return null;
        String x = unescape(a).trim();
        x = x.replaceAll("(?i)\\s*-\\s*topic$", "");
        x = x.replaceAll("(?i)\\s*[(\\[]\\s*official\\s*[)\\]]$", "");
        x = x.replaceAll("(?i)\\s+official(\\s+(channel|music|youtube))?$", "");
        if (x.length() > 6 && x.endsWith("VEVO")) x = x.substring(0, x.length() - 4);
        else x = x.replaceAll("(?i)\\s+vevo$", "");
        return x.trim();
    }

    /** True when one artist of the reference (YouTube) equals one artist of the candidate (normalised, split on & , x feat). */
    static boolean artistMatch(List<String> ref, List<String> cand) {
        List<String> a = splitArtists(ref), b = splitArtists(cand);
        for (String x : a) {
            if (x.length() < 2 || isGeneric(x)) continue;
            for (String y : b) {
                if (x.equals(y)) return true;
                // "AlanWalker" (channel) vs "Alan Walker": same letters without spaces, long enough to be unambiguous
                String xs = x.replace(" ", ""), ys = y.replace(" ", "");
                if (xs.length() >= 5 && xs.equals(ys)) return true;
            }
        }
        return false;
    }

    static boolean isGeneric(String n) {
        return "various artists".equals(n) || "unknown".equals(n) || "unknown artist".equals(n) || "<unknown>".equals(n) || "va".equals(n);
    }

    static boolean durMatch(int refSec, double candSec) { return durMatch(refSec, candSec, DUR_TOL_S); }
    static boolean durMatch(int refSec, double candSec, int tol) { return refSec > 0 && candSec > 0 && Math.abs(candSec - refSec) <= tol; }

    /** Full strict check; returns null when it matches, else the reason (for logs / tests). */
    static String reject(String refTitle, List<String> refArtists, int refSec, String candTitle, List<String> candArtists, double candSec) {
        return reject(refTitle, refArtists, refSec, candTitle, candArtists, candSec, DUR_TOL_S);
    }

    static String reject(String refTitle, List<String> refArtists, int refSec, String candTitle, List<String> candArtists, double candSec, int tol) {
        if (refSec <= 0) return "no ref duration";
        if (!durMatch(refSec, candSec, tol)) return "duration " + candSec + " vs " + refSec;
        String bw = badWord(candTitle, refTitle);
        if (bw != null) return "version word '" + bw + "'";
        for (String a : candArtists == null ? new ArrayList<String>() : candArtists) {
            String n = norm(a);
            if (hasWord(n, "karaoke") || hasWord(n, "nightcore") || hasWord(n, "cover") || hasWord(n, "covers") || hasWord(n, "tribute"))
                if (!hasWord(norm(refTitle), "karaoke") && !hasWord(norm(refTitle), "cover")) return "cover artist '" + a + "'";
        }
        if (!artistMatch(refArtists, candArtists)) return "artist";
        if (!titleMatch(refTitle, refArtists, candTitle)) return "title";
        return null;
    }

    // ================================================================== JioSaavn
    static final String JS_KEY = "38346591";

    static final class JsCand {
        String id, title, enc, lang, album;
        List<String> artists = new ArrayList<String>();
        double dur;
        boolean has320;
    }

    static String jsSearchUrl(String query, int n) {
        return "https://www.jiosaavn.com/api.php?__call=search.getResults&_format=json&_marker=0&api_version=4&ctx=web6dot0&n=" + n
                + "&p=1&q=" + urlEnc(query);
    }

    static String jsDetailsUrl(String pid) {
        return "https://www.jiosaavn.com/api.php?__call=song.getDetails&_format=json&_marker=0&api_version=4&ctx=web6dot0&pids=" + urlEnc(pid);
    }

    /** Search query: core title + first artist. */
    static String jsQuery(String title, List<String> artists) {
        String t = core(title, artists);
        String a = artists != null && !artists.isEmpty() && artists.get(0) != null ? norm(artists.get(0)) : "";
        return (t + " " + a).trim();
    }

    /** Parses search.getResults (results[]) or song.getDetails (songs[]). Artists = primary + featured + singers (not composer/lyricist roles). */
    static List<JsCand> jsParse(String body) {
        List<JsCand> out = new ArrayList<JsCand>();
        Map<String, Object> root = obj(json(body));
        if (root == null) return out;
        List<Object> res = arr(root.get("results"));
        if (res == null) res = arr(root.get("songs"));
        if (res == null) return out;
        for (Object o : res) {
            Map<String, Object> r = obj(o);
            if (r == null) continue;
            if (r.get("type") != null && !"song".equals(s(r, "type"))) continue;
            Map<String, Object> mi = obj(r.get("more_info"));
            if (mi == null) continue;
            JsCand c = new JsCand();
            c.id = s(r, "id");
            c.title = unescape(s(r, "title"));
            c.lang = s(r, "language");
            c.album = unescape(s(mi, "album"));
            c.enc = s(mi, "encrypted_media_url");
            c.has320 = "true".equals(s(mi, "320kbps"));
            try { c.dur = Double.parseDouble(s(mi, "duration")); } catch (Throwable t) { c.dur = 0; }
            Map<String, Object> am = obj(mi.get("artistMap"));
            if (am != null) {
                for (String key : new String[]{"primary_artists", "featured_artists", "artists"}) {
                    List<Object> l = arr(am.get(key));
                    if (l == null) continue;
                    for (Object x : l) {
                        Map<String, Object> a = obj(x);
                        String role = s(a, "role"), name = unescape(s(a, "name"));
                        if (name == null || name.length() == 0) continue;
                        if ("artists".equals(key) && !"singer".equals(role) && !"primary_artists".equals(role) && !"featured_artists".equals(role)) continue;
                        if (!c.artists.contains(name)) c.artists.add(name);
                    }
                }
            }
            if (c.id != null && c.title != null) out.add(c);
        }
        return out;
    }

    /** Best strict match (320 first, then closest duration) or -1. reasons (optional) gets one line per candidate. */
    static int jsPick(List<JsCand> l, String refTitle, List<String> refArtists, int refSec, List<String> reasons) {
        int i = jsPick(l, refTitle, refArtists, refSec, reasons, DUR_TOL_S);
        if (i >= 0) return i;
        // 1.23 r2: second pass ±6 s — masters on JioSaavn / YouTube Music often differ by a few seconds of silence. Still exact
        // artist + title, no version words, and never for "instrumental"-language entries (the cover/karaoke farms)
        List<JsCand> real = new ArrayList<JsCand>();
        for (JsCand c : l) if (c.lang == null || !"instrumental".equals(c.lang)) real.add(c);
        if (real.isEmpty()) return -1;
        int j = jsPick(real, refTitle, refArtists, refSec, reasons, DUR_TOL_WIDE_S);
        return j < 0 ? -1 : l.indexOf(real.get(j));
    }

    static int jsPick(List<JsCand> l, String refTitle, List<String> refArtists, int refSec, List<String> reasons, int tol) {
        int best = -1;
        double bd = 99;
        for (int i = 0; i < l.size(); i++) {
            JsCand c = l.get(i);
            String why = reject(refTitle, refArtists, refSec, c.title, c.artists, c.dur, tol);
            if (why == null && "instrumental".equals(c.lang) && !hasWord(norm(refTitle), "instrumental")) why = "language instrumental";
            if (why == null && (c.enc == null || c.enc.length() < 16)) why = "no media url";
            if (reasons != null) reasons.add(c.title + " | " + c.artists + " | " + (int) c.dur + "s -> " + (why == null ? "OK" : why));
            if (why != null) continue;
            double d = Math.abs(c.dur - refSec) - (c.has320 ? 10 : 0);
            if (best < 0 || d < bd) { best = i; bd = d; }
        }
        return best;
    }

    // ------------------------------------------------------------------ 1.23 r2: honest reasons (keys of Nv152Aq strings)
    static final String W_COVERS = "aq153_js_covers", W_ABSENT = "aq153_js_absent", W_ERR = "aq153_js_err", W_LOW = "aq153_js_low",
            W_STREAM = "aq153_js_stream", W_NOMETA = "aq153_nometa", W_NEXT = "aq153_why_next", W_MED_WIFI = "aq153_why_med_wifi",
            W_MED_CELL = "aq153_why_med_cell", W_NO_LL = "aq153_no_ll", ULTRA_PREFIX = "u:";

    /** Why JioSaavn gave nothing usable: empty result -> absent; same title only by other artists / version words -> covers. */
    static String jsMiss(List<JsCand> l, String refTitle, List<String> refArtists) {
        if (l == null || l.isEmpty()) return W_ABSENT;
        String ref = core(refTitle, refArtists);
        if (ref.length() == 0) return W_ABSENT;
        for (JsCand c : l) {
            String cc = core(c.title, refArtists);
            if (cc.equals(ref) || cc.startsWith(ref + " ") || hasWord(norm(c.title), ref)) return W_COVERS;
        }
        return W_ABSENT;
    }

    /**
     * Reason key shown after "YouTube · " for the current song. curTier = tier that applies right now (network list),
     * dec = stored decision key (aq152_* / aq153_* / "u:"+key), decTier = tier the decision was taken with.
     * Returns one or two keys (Ultra: "no lossless" + JioSaavn reason).
     */
    static String[] ytWhy(int curTier, boolean cell, int decTier, String dec) {
        if (curTier == Nv146AqPure.MEDIUM) return new String[]{cell ? W_MED_CELL : W_MED_WIFI};
        if (decTier != curTier || "aq152_yt_why_med".equals(dec)) return new String[]{W_NEXT};
        if (dec == null || dec.length() == 0) return new String[0];
        if (dec.startsWith(ULTRA_PREFIX)) {
            String k = dec.substring(ULTRA_PREFIX.length());
            return k.length() == 0 ? new String[]{W_NO_LL} : new String[]{W_NO_LL, k};
        }
        if (curTier >= Nv146AqPure.ULTRA && (W_COVERS.equals(dec) || W_ABSENT.equals(dec) || W_LOW.equals(dec) || W_STREAM.equals(dec)))
            return new String[]{W_NO_LL, dec};
        return new String[]{dec};
    }

    /** Decrypts encrypted_media_url and asks for the 320 kbps file; null unless an https saavncdn.com URL comes out. */
    static String jsStreamUrl(String enc, boolean has320) {
        try {
            byte[] raw = java.util.Base64.getDecoder().decode(enc.trim());
            byte[] p = Nv152AqDes.decrypt(raw, JS_KEY.getBytes("US-ASCII"));
            if (p == null) return null;
            String u = new String(p, "UTF-8").trim();
            if (!u.startsWith("https://") && u.startsWith("http://")) u = "https://" + u.substring(7);
            String host = u.startsWith("https://") ? u.substring(8, Math.max(8, u.indexOf('/', 8))) : "";
            if (!host.endsWith(".saavncdn.com")) return null;
            if (has320) u = u.replaceAll("_(12|48|96|160)(_p)?\\.mp4$", "_320.mp4");
            return u;
        } catch (Throwable t) { return null; }
    }

    // ================================================================== Internet Archive (netlabels = CC studio releases; etree = live only)
    static String iaSearchUrl(String artist, String title) {
        // 317: Extreme/Impossible ikut mencari WAVE/AIFF/DSF/DFF legal (netlabels/etree saja), bukan FLAC saja.
        String q = "creator:(\"" + iaQ(artist) + "\") AND (title:(\"" + iaQ(title) + "\") OR description:(\"" + iaQ(title) + "\"))"
                + " AND collection:(netlabels OR etree) AND format:(Flac OR WAVE OR AIFF OR DSF OR DFF)";
        return "https://archive.org/advancedsearch.php?q=" + urlEnc(q)
                + "&fl%5B%5D=identifier&fl%5B%5D=collection&fl%5B%5D=creator&rows=12&sort%5B%5D=downloads+desc&output=json";
    }

    static String iaQ(String s) { return s == null ? "" : s.replace("\"", " ").replace("\\", " ").trim(); }

    static final class IaDoc { String id; boolean etree, netlabels; }

    static List<IaDoc> iaParseSearch(String body) {
        List<IaDoc> out = new ArrayList<IaDoc>();
        Map<String, Object> r = obj(json(body));
        Map<String, Object> resp = r == null ? null : obj(r.get("response"));
        List<Object> docs = resp == null ? null : arr(resp.get("docs"));
        if (docs == null) return out;
        for (Object o : docs) {
            Map<String, Object> d = obj(o);
            String id = s(d, "identifier");
            if (id == null || id.length() == 0) continue;
            IaDoc x = new IaDoc();
            x.id = id;
            Object col = d.get("collection");
            List<Object> cl = arr(col);
            if (cl == null && col != null) { cl = new ArrayList<Object>(); cl.add(col); }
            if (cl != null) for (Object c : cl) { String cs = String.valueOf(c); if ("etree".equals(cs)) x.etree = true; if ("netlabels".equals(cs)) x.netlabels = true; }
            out.add(x);
        }
        return out;
    }

    static String iaMetaUrl(String id) { return "https://archive.org/metadata/" + urlEnc(id); }

    static final class IaFile { String name, format, title, creator; double len; boolean priv; int bits, rate; }   // 317 rate dari metadata/header

    /** "350.18" or "5:50" or "1:02:03" -> seconds. */
    static double iaLen(String s) {
        if (s == null) return 0;
        try {
            if (s.indexOf(':') < 0) return Double.parseDouble(s.trim());
            String[] p = s.trim().split(":");
            double v = 0;
            for (String x : p) v = v * 60 + Double.parseDouble(x);
            return v;
        } catch (Throwable t) { return 0; }
    }

    /**
     * metadata -> lossless audio files: "Flac"/"24bit Flac" and original "WAVE"/"AIFF". Title/creator fall back to the file it was
     * derived from ("original") or to a sibling with the same base name (IA often keeps the title only on the MP3 / WAV).
     * A FLAC derived from a lossy original (mp3/ogg/m4a) is NOT lossless -> dropped. Restricted / stream-only items -> empty.
     */
    static List<IaFile> iaParseMeta(String body, String[] itemCreatorOut) {
        List<IaFile> out = new ArrayList<IaFile>();
        Map<String, Object> r = obj(json(body));
        if (r == null) return out;
        Map<String, Object> md = obj(r.get("metadata"));
        String creator = null;
        if (md != null) { Object c = md.get("creator"); List<Object> cl = arr(c); creator = cl != null && !cl.isEmpty() ? String.valueOf(cl.get(0)) : (c == null ? null : String.valueOf(c)); }
        if (itemCreatorOut != null && itemCreatorOut.length > 0) itemCreatorOut[0] = creator;
        if (md == null || "true".equals(s(md, "access-restricted-item"))) return out;
        Object col = md.get("collection");
        if (col != null && String.valueOf(col).contains("stream_only")) return out;
        List<Object> fl = arr(r.get("files"));
        if (fl == null) return out;
        Map<String, Map<String, Object>> byName = new HashMap<String, Map<String, Object>>();
        Map<String, Map<String, Object>> byBase = new HashMap<String, Map<String, Object>>();
        for (Object o : fl) {
            Map<String, Object> f = obj(o);
            String n = s(f, "name");
            if (n == null) continue;
            byName.put(n, f);
            String base = base(n);
            if (s(f, "title") != null && !byBase.containsKey(base)) byBase.put(base, f);
        }
        for (Object o : fl) {
            Map<String, Object> f = obj(o);
            String fmt = s(f, "format"), name = s(f, "name");
            if (fmt == null || name == null) continue;
            String lf = fmt.toLowerCase(Locale.ROOT), e = ext(name);
            boolean flac = lf.contains("flac") && !lf.contains("fingerprint") && "flac".equals(e);
            boolean pcm = ("wave".equals(lf) && ("wav".equals(e) || "wave".equals(e))) || (lf.startsWith("aiff") && e.startsWith("aif"));
            boolean dsdF = ("dsf".equals(e) || "dff".equals(e)) && (lf.contains("dsd") || lf.contains("dsf") || lf.contains("dff") || lf.contains("sacd"));
            if (!flac && !pcm && !dsdF) continue;
            String orig = s(f, "original");
            if (orig != null && !losslessExt(ext(orig))) continue;          // FLAC made from an MP3/OGG -> not lossless
            IaFile x = new IaFile();
            x.name = name;
            x.format = fmt;
            Map<String, Object> o2 = orig != null ? byName.get(orig) : null;
            Map<String, Object> sib = byBase.get(base(name));
            x.title = firstNonNull(s(f, "title"), s(o2, "title"), s(sib, "title"));
            x.creator = firstNonNull(s(f, "creator"), s(f, "artist"), s(o2, "creator"), s(o2, "artist"), s(sib, "creator"), s(sib, "artist"), creator);
            x.title = trackTitle(unescape(x.title), x.creator, creator);
            x.len = iaLen(s(f, "length"));
            if (x.len <= 0) x.len = iaLen(firstNonNull(s(o2, "length"), s(sib, "length")));
            x.priv = "true".equals(s(f, "private"));
            x.bits = dsdF ? 1 : lf.contains("32bit") || lf.contains("32-bit") ? 32 : lf.contains("24bit") || lf.contains("24-bit") ? 24 : 16;
            x.rate = iaRate(firstNonNull(s(f, "samplerate"), s(f, "sample_rate"), s(f, "samplingrate")));
            if (x.rate <= 0) x.rate = iaRate(fmt + " " + name);   // mis. "24bit Flac 96kHz" / file ...192khz.flac
            if (dsdF && x.rate <= 0) x.rate = 2822400;           // DSD64 lantai; header dibuktikan lagi di Nv152Aq.validate
            out.add(x);
        }
        return out;
    }

    static String base(String n) { int d = n.lastIndexOf('.'); return d > 0 ? n.substring(0, d) : n; }

    static String firstNonNull(String... v) { for (String x : v) if (x != null && x.trim().length() > 0) return x; return null; }

    /** "01 Artist - title" -> "title" ; "03. title" -> "title". */
    static String trackTitle(String t, String a1, String a2) {
        if (t == null) return null;
        String x = t.trim().replaceFirst("^\\d{1,3}\\s*[.)_-]?\\s+", "");
        for (String a : new String[]{a1, a2}) {
            if (a == null) continue;
            String pre = a.trim() + " - ";
            if (x.length() > pre.length() && x.substring(0, pre.length()).equalsIgnoreCase(pre)) { x = x.substring(pre.length()); break; }
        }
        return x.trim();
    }

    /** etree items are concert recordings: only accepted when the YouTube title itself says "live". */
    static boolean iaAllowed(IaDoc d, String refTitle) {
        if (d.netlabels) return true;
        return d.etree && hasWord(norm(refTitle), "live");
    }

    /** "96000" / "96 kHz" / "192khz" / "2.8224 MHz" -> Hz, 0 bila tidak ada. */
    static int iaRate(String v) {
        if (v == null) return 0;
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(mhz|khz|hz)?", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(v);
            while (m.find()) {
                double n = Double.parseDouble(m.group(1));
                String u = m.group(2) == null ? "" : m.group(2).toLowerCase(Locale.ROOT);
                long hz = "mhz".equals(u) ? Math.round(n * 1000000) : "khz".equals(u) ? Math.round(n * 1000) : Math.round(n);
                if (hz >= 8000 && hz <= 22579200) return (int) hz;
            }
        } catch (Throwable ignored) {}
        return 0;
    }

    static int iaPick(List<IaFile> files, String refTitle, List<String> refArtists, int refSec, List<String> reasons) {
        return iaPick(files, refTitle, refArtists, refSec, reasons, Nv146AqPure.ULTRA);
    }

    /** 317: Extreme/Impossible memilih rank terbukti tertinggi dulu, baru durasi terdekat. */
    static int iaPick(List<IaFile> files, String refTitle, List<String> refArtists, int refSec, List<String> reasons, int tier) {
        return iaPick(files, refTitle, refArtists, refSec, reasons, tier, DUR_TOL_S, false);
    }

    /** 320: tol = toleransi durasi; hiResOnly = hanya file metadata 24-bit/48kHz+ (pass lebar ±8 dtk). */
    static int iaPick(List<IaFile> files, String refTitle, List<String> refArtists, int refSec, List<String> reasons, int tier, int tol, boolean hiResOnly) {
        int best = -1; double bd = 99; int brank = -1;
        for (int i = 0; i < files.size(); i++) {
            IaFile f = files.get(i);
            String why = f.priv ? "private (stream-only)" : f.title == null ? "no title" : null;
            List<String> ca = new ArrayList<String>();
            if (f.creator != null) ca.add(f.creator);
            if (why == null) why = reject(refTitle, refArtists, refSec, f.title, ca, f.len, tol);
            if (why == null && hiResOnly && !(f.bits >= 24 && f.rate >= 48000)) why = "wide pass bukan 24/48+";
            if (reasons != null) reasons.add(f.name + " | " + f.title + " | " + (int) f.len + "s -> " + (why == null ? "OK" : why));
            if (why != null) continue;
            double d = Math.abs(f.len - refSec) - (f.bits == 24 ? 0.5 : 0);
            int rank = Nv146AqPure.losslessRank(tier, dsd(ext(f.name)), f.bits, f.rate);
            if (best < 0 || rank > brank || (rank == brank && d < bd)) { best = i; bd = d; brank = rank; }
        }
        return best;
    }

    static String iaFileUrl(String id, String name) {
        StringBuilder b = new StringBuilder("https://archive.org/download/").append(urlEncPath(id)).append('/');
        String[] seg = name.split("/");
        for (int i = 0; i < seg.length; i++) { if (i > 0) b.append('/'); b.append(urlEncPath(seg[i])); }
        return b.toString();
    }

    // ================================================================== GD Studio third-party FLAC (1.23 r33, 189-a)
    /**
     * Free third-party lossless resolver chosen by Nova: music-api.gdstudio.xyz fronts the
     * Netease / JOOX catalogues (commercial songs Internet Archive never has). Verified live
     * 2026-12-15: search "Blinding Lights The Weeknd" -> netease FLAC 16-bit/44.1k, JOOX FLAC
     * 24-bit/44.1k, both fLaC magic + STREAMINFO duration 200.046 s; Tulus "Hati-Hati di Jalan"
     * -> netease FLAC too. The public hifi-api (Tidal) instances were unreachable from the
     * build machine (empty reply on every instance), so they are not shipped untested.
     * Search gives no duration, so strictness is: exact title + exact artist + no version
     * words here, then the FLAC header's own duration must match ±3 s (Nv189APure.flacMatches)
     * before the gold badge is ever shown. br=999 asks for FLAC; a lossy answer (br<=320 or
     * non-fLaC bytes) is rejected, never labelled Lossless.
     */
    static final String[] GD_SOURCES = {"netease", "joox"};
    static final String[] GD_LABELS = {"Netease", "JOOX"};

    static String gdSearchUrl(String source, String title, List<String> artists) {
        return "https://music-api.gdstudio.xyz/api.php?types=search&source=" + source
                + "&name=" + urlEnc(jsQuery(title, artists)) + "&count=20";   // 319
    }

    static String gdUrlUrl(String source, String urlId) {
        return "https://music-api.gdstudio.xyz/api.php?types=url&source=" + source
                + "&id=" + urlEnc(urlId) + "&br=999";
    }

    static final class GdCand {
        String id, urlId, title, source, album;   // 320 album untuk dedup/prioritas edisi
        List<String> artists = new ArrayList<String>();
    }

    /** Parses the search array [{id,name,artist[],album,url_id,source}]. */
    static List<GdCand> gdParseSearch(String body, String source) {
        List<GdCand> out = new ArrayList<GdCand>();
        List<Object> arr = arr(json(body));
        if (arr == null) return out;
        for (Object o : arr) {
            Map<String, Object> r = obj(o);
            if (r == null) continue;
            GdCand c = new GdCand();
            c.id = s(r, "id");
            c.urlId = s(r, "url_id");
            if (c.urlId == null) c.urlId = c.id;
            c.title = unescape(s(r, "name"));
            c.album = unescape(s(r, "album"));
            c.source = source;
            List<Object> ar = arr(r.get("artist"));
            if (ar != null) for (Object a : ar) if (a != null && String.valueOf(a).trim().length() > 0) c.artists.add(unescape(String.valueOf(a)));
            if (c.urlId != null && c.title != null && !c.artists.isEmpty()) out.add(c);
        }
        return out;
    }

    /**
     * Strict candidates in order (exact title core + exact artist + no version/cover words).
     * Duration is not in the search payload: the caller resolves each in order and accepts
     * only a real FLAC whose STREAMINFO duration matches. Album/single duplicates of the
     * same recording are kept (first that resolves to a matching FLAC wins).
     */
    static List<GdCand> gdPick(List<GdCand> l, String refTitle, List<String> refArtists, List<String> reasons) {
        List<GdCand> out = new ArrayList<GdCand>();
        for (GdCand c : l) {
            String why = null;
            String bw = badWord(c.title, refTitle);
            if (bw != null) why = "version word '" + bw + "'";
            if (why == null) for (String a : c.artists) {
                String n = norm(a);
                if (hasWord(n, "karaoke") || hasWord(n, "nightcore") || hasWord(n, "cover") || hasWord(n, "covers") || hasWord(n, "tribute"))
                    if (!hasWord(norm(refTitle), "karaoke") && !hasWord(norm(refTitle), "cover")) { why = "cover artist '" + a + "'"; break; }
            }
            if (why == null && !artistMatch(refArtists, c.artists)) why = "artist";
            if (why == null && !titleMatch(refTitle, refArtists, c.title)) why = "title";
            if (reasons != null) reasons.add(c.title + " | " + c.artists + " -> " + (why == null ? "OK" : why));
            if (why == null) out.add(c);
        }
        // 320: dedup per urlId, maks 2 entri per album (album sama = file sama), urut prioritas
        // edisi deluxe/remaster/hi-res dulu — entri album hi-res sering satu-satunya 24/48+.
        List<GdCand> ded = new ArrayList<GdCand>();
        java.util.Set<String> seenId = new java.util.HashSet<String>();
        java.util.Map<String, Integer> perAlbum = new HashMap<String, Integer>();
        for (GdCand c : out) {
            if (c.urlId != null && !seenId.add(c.urlId)) continue;
            String alb = norm(c.album == null ? "" : c.album);
            int nAlb = perAlbum.containsKey(alb) ? perAlbum.get(alb) : 0;
            if (alb.length() > 0 && nAlb >= 2) continue;
            perAlbum.put(alb, nAlb + 1);
            ded.add(c);
        }
        java.util.Collections.sort(ded, new java.util.Comparator<GdCand>() {
            public int compare(GdCand a, GdCand b) { return gdEditionScore(b) - gdEditionScore(a); }
        });
        return ded;
    }

    /** 320: skor prioritas edisi dari judul+album kandidat GD (hi-res/deluxe/remaster di depan). */
    static int gdEditionScore(GdCand c) {
        String x = norm((c.title == null ? "" : c.title) + " " + (c.album == null ? "" : c.album));
        int sc = 0;
        if (hasWord(x, "hi res") || hasWord(x, "hires")) sc += 40;
        if (hasWord(x, "deluxe")) sc += 30;
        if (hasWord(x, "expanded") || hasWord(x, "anniversary")) sc += 25;
        if (hasWord(x, "remaster") || hasWord(x, "remastered")) sc += 20;
        if (hasWord(x, "bonus")) sc += 10;
        if (x.matches(".*\\b(19|20)\\d\\d\\b.*")) sc += 5;
        return sc;
    }

    /** 320: query kedua judul-saja (query judul+artis miskin kandidat; gerbang artis persis tetap di gdPick). */
    static String gdSearchTitleUrl(String source, String title, List<String> artists) {
        return "https://music-api.gdstudio.xyz/api.php?types=search&source=" + source
                + "&name=" + urlEnc(core(title, artists)) + "&count=20";
    }

    static final class GdUrl { String url; long br, size; }

    /** Parses {url,br,size}. Only https + br>320 (FLAC territory) is usable; bytes decide in the end. */
    static GdUrl gdParseUrl(String body) {
        Map<String, Object> r = obj(json(body));
        if (r == null) return null;
        GdUrl u = new GdUrl();
        u.url = s(r, "url");
        try { u.br = Long.parseLong(s(r, "br")); } catch (Throwable t) { u.br = 0; }
        try { u.size = Long.parseLong(s(r, "size")); } catch (Throwable t) { u.size = 0; }
        if (u.url == null || !u.url.startsWith("https://") || u.br <= 320) return null;
        return u;
    }

    // ================================================================== own files (Musik lokal + WebDAV/SMB tag cache)
    static final String[] LOSSLESS_EXT = {"flac", "wav", "wave", "aif", "aiff", "aifc", "w64", "ape", "wv", "tta", "dsf", "dff"};
    static final String[] MAYBE_ALAC_EXT = {"m4a", "caf", "mp4"};

    static String ext(String name) {
        if (name == null) return "";
        int q = name.indexOf('?'); if (q >= 0) name = name.substring(0, q);
        int s = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        String n = name.substring(s + 1);
        int d = n.lastIndexOf('.');
        return d < 0 ? "" : n.substring(d + 1).toLowerCase(Locale.ROOT);
    }

    static boolean losslessExt(String e) { for (String x : LOSSLESS_EXT) if (x.equals(e)) return true; return false; }
    static boolean maybeAlacExt(String e) { for (String x : MAYBE_ALAC_EXT) if (x.equals(e)) return true; return false; }
    static boolean dsd(String e) { return "dsf".equals(e) || "dff".equals(e); }

    /** Searches "alac" sample-entry fourcc (stsd) in head/tail bytes of an MP4/CAF file; "mp4a" alone = AAC (lossy). */
    static boolean alacBytes(byte[] b, int len) {
        if (b == null) return false;
        for (int i = 0; i + 4 <= len; i++) if (b[i] == 'a' && b[i + 1] == 'l' && b[i + 2] == 'a' && b[i + 3] == 'c') return true;
        return false;
    }

    static final class LocalCand { String id, title, artist, name; long durMs; boolean alacChecked, alac; int bits, rate; }   // 315 bits/rate probed from header

    /** Index of the best local lossless match, or -1 (ALAC candidates must be sniffed before: alacChecked && alac). */
    static int localPick(List<LocalCand> l, String refTitle, List<String> refArtists, int refSec) {
        return localPick(l, refTitle, refArtists, refSec, Nv146AqPure.ULTRA);
    }

    /** 315: Extreme/Impossible rank proven hi-res/master copies first; Ultra keeps closest-duration. */
    static int localPick(List<LocalCand> l, String refTitle, List<String> refArtists, int refSec, int tier) {
        int best = -1; double bd = 99; int brank = -1;
        for (int i = 0; i < l.size(); i++) {
            LocalCand c = l.get(i);
            String e = ext(c.name);
            boolean ok = losslessExt(e) || (maybeAlacExt(e) && c.alacChecked && c.alac);
            if (!ok) continue;
            List<String> ca = new ArrayList<String>();
            if (c.artist != null) ca.add(c.artist);
            if (reject(refTitle, refArtists, refSec, c.title, ca, c.durMs / 1000.0) != null) continue;
            double d = Math.abs(c.durMs / 1000.0 - refSec);
            int rank = Nv146AqPure.losslessRank(tier, dsd(e), c.bits, c.rate);
            if (best < 0 || rank > brank || (rank == brank && d < bd)) { best = i; bd = d; brank = rank; }
        }
        return best;
    }

    /** Cheap pre-filter (before ALAC sniffing): same duration window + artist + title. */
    static boolean localPre(LocalCand c, String refTitle, List<String> refArtists, int refSec) {
        List<String> ca = new ArrayList<String>();
        if (c.artist != null) ca.add(c.artist);
        return reject(refTitle, refArtists, refSec, c.title, ca, c.durMs / 1000.0) == null;
    }

    // ================================================================== per-song decision lock (consistency inside one playback)
    /**
     * One decision per mediaId. A song must never switch source in the middle (other container -> broken stream), so a decision
     * is reused while: the open is a seek (position > 0), or it was touched in the last LOCK_MS, or the tier is unchanged and the
     * decision is a real alternative. A YouTube decision taken only because the lookup was not ready in time ("provisional")
     * is re-evaluated at the next fresh start (position 0), even inside LOCK_MS.
     */
    static final long LOCK_MS = 30L * 60 * 1000;
    static final long FRESH_MS = 5000;

    static final class Dec {
        int src = SRC_YT, tier;
        String uri, detail;
        boolean provisional, failed;
        long at, touched;
        long durDiffMs = -1;   // 320 selisih durasi header vs lagu (-1 = tidak diketahui, mis. FLAC total-samples=0)
    }

    /** true = reuse d as it is (and touch it); false = decide again. */
    static boolean reuse(Dec d, long now, long position, int tier) {
        if (d == null) return false;
        if (d.failed) return true;                         // a failing alternative stays on YouTube for the session
        if (position > 0) return true;                     // seek / resume inside the song
        // 1.23 r2: tier changed (Medium -> High, Wi-Fi <-> data) and this is a fresh start (no open for FRESH_MS) -> new chain.
        // Phone test 14: a song first decided under Medium kept "Medium uses YouTube only" for 30 min after picking High.
        if (d.tier != tier && now - d.touched > FRESH_MS) return false;
        if (d.provisional) return false;                   // lookup was late/offline last time -> retry at this fresh start,
                                                           // even inside LOCK_MS (was: provisional YT stuck for 30 min, GD never retried)
        if (now - d.touched < LOCK_MS) return true;        // same playback (re-open, crossfade preload, repeat)
        return d.tier == tier;                             // tier changed -> new chain
    }

    // ================================================================== misc
    static String urlEnc(String s) {
        try { return java.net.URLEncoder.encode(s == null ? "" : s, "UTF-8"); } catch (Throwable t) { return ""; }
    }

    static String urlEncPath(String s) { return urlEnc(s).replace("+", "%20"); }

    /** Average kbps from byte length and seconds (0 when unknown). */
    static int kbps(long bytes, double sec) { return bytes > 0 && sec > 1 ? (int) Math.round(bytes * 8.0 / sec / 1000.0) : 0; }

    /** Persisted lookup cache entry ttl: positives 7 days, negatives 2 days.
     *  GD stream URLs are signed and expire, so a GD hit is only trusted 6 h (then re-resolved). */
    static final long TTL_HIT = 7L * 24 * 3600 * 1000, TTL_MISS = 6L * 3600 * 1000, TTL_GD = 6L * 3600 * 1000;   // 319: miss 2 hari -> 6 jam (GD flaky)
    static boolean fresh(long at, boolean hit, long now) { return fresh(at, hit, now, SRC_YT); }
    static boolean fresh(long at, boolean hit, long now, int src) {
        long ttl = hit ? (src == SRC_GD ? TTL_GD : TTL_HIT) : TTL_MISS;
        return at > 0 && now - at < ttl && now >= at;
    }

    /** 320: hasil Extreme/Impossible yang TIDAK tierProven (fallback 16-bit/JioSaavn/YouTube)
     *  hanya dipercaya 45 menit — jangan dikunci 6 jam-7 hari, sumber hi-res bisa muncul/ GD pulih.
     *  Hasil terbukti: GD 6 jam (URL bertanda tangan), IA/addon 7 hari. */
    static final long TTL_SHORT = 45L * 60 * 1000;
    static boolean freshTier(long at, int src, String detail, int tier, long now) {
        if (at <= 0 || now < at) return false;
        long ttl;
        if (tier >= Nv146AqPure.EXTREME && !Nv146AqPure.tierProven(tier, detail)) ttl = TTL_SHORT;
        else if (src == SRC_YT) ttl = TTL_MISS;
        else ttl = src == SRC_GD ? TTL_GD : TTL_HIT;
        return now - at < ttl;
    }

    /** Small LRU used for the persisted cache. */
    static <K, V> LinkedHashMap<K, V> lru(final int max) {
        return new LinkedHashMap<K, V>(16, 0.75f, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<K, V> e) { return size() > max; }
        };
    }


    // ================================================================== 329 GD rate discipline + late upgrade (pure, testable)
    /** GD Studio limit measured 50 req/5min/IP. Bucket: capacity 10, refill 10/min
     *  (1 token / 6 s) keeps a song burst fast but a queue/prefetch storm under the limit. */
    static final int GD_BUCKET_CAP = 10;
    static final long GD_TOKEN_MS = 6000;
    /** Tokens available at now given stored tokens*1000 (milli) and last refill time. */
    static long gdMilliTokens(long milli, long lastMs, long now) {
        if (now <= lastMs) return Math.min(GD_BUCKET_CAP * 1000L, milli);
        long add = (now - lastMs) * 1000L / GD_TOKEN_MS;
        return Math.min(GD_BUCKET_CAP * 1000L, milli + add);
    }
    /** Wait ms until one whole token exists (0 = go now). */
    static long gdWaitMs(long milli, long lastMs, long now) {
        long m = gdMilliTokens(milli, lastMs, now);
        if (m >= 1000) return 0;
        return (1000 - m) * GD_TOKEN_MS / 1000 + 1;
    }
    /** Cooldown after GD refuses: 429/403 = rate limit (5 min), 5xx = fragile (60 s), else 0. */
    static long gdCooldownMs(int httpCode) {
        if (httpCode == 429 || httpCode == 403) return 5L * 60 * 1000;
        if (httpCode >= 500 && httpCode < 600) return 60L * 1000;
        return 0;
    }
    /** Late upgrade High/YouTube -> proven lossless mid-song: only early, once, with room left,
     *  and only when the playing fallback was provisional (timeout/error), never a proven choice. */
    static boolean lateUpgradeOk(boolean sameSong, boolean playing, boolean fallbackProvisional,
                                 boolean alreadyUpgraded, long posMs, long durMs) {
        if (!sameSong || !playing || !fallbackProvisional || alreadyUpgraded) return false;
        if (posMs < 2000 || posMs > 90000) return false;
        return durMs <= 0 || durMs - posMs > 30000;
    }

    static Map<String, String> map() { return new HashMap<String, String>(); }
}
