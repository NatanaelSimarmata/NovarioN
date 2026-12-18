package com.novarion.app.nv;

import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 1.10 vc47 rc (task 4 "Nyanyikan -> NovarioN search"): pure logic, no Android classes (unit-tested in qa147/rc).
 *  - parse(text, subject): what to do with text shared to NovarioN (ACTION_SEND text/plain into MainActivity).
 *  - clipQuery(): text copied by the user before coming back after the Google / YouTube hum search.
 *  - returnAction(): once-per-hand-off guard for the "came back from Google/YouTube" auto search.
 */
public final class Nv147RcPure {
    private Nv147RcPure() {}

    /** NONE = ignore (let the old code run unchanged), PASS = old Metrolist/Nv116 link handling with {@link Res#url},
     *  SEARCH = open NovarioN search with {@link Res#query}, EXPAND = short Google link only: resolve redirect then q=. */
    public static final int NONE = 0, PASS = 1, SEARCH = 2, EXPAND = 3;

    public static final class Res {
        public final int kind;
        public final String query, label, url, title;
        Res(int k, String q, String l, String u, String t) { kind = k; query = q; label = l; url = u; title = t; }
        public String toString() { return kind + "|" + query + "|" + label + "|" + url; }
    }

    static final Pattern URL = Pattern.compile("(?i)\\b((?:https?://|www\\.|(?:g\\.co|youtu\\.be|goo\\.gl|spotify\\.link|deezer\\.page\\.link)/)[^\\s<>\"\u201C\u201D]+)");
    static final int MAX_WORDS = 14, MAX_CHARS = 120;

    public static List<String> urls(String s) {
        List<String> out = new ArrayList<String>();
        if (s == null) return out;
        Matcher m = URL.matcher(s);
        while (m.find()) {
            String u = m.group(1).replaceAll("[)\\].,;:!?'\u2019]+$", "");
            if (!u.toLowerCase(Locale.ROOT).startsWith("http")) u = "https://" + u;
            out.add(u);
        }
        return out;
    }

    /** Lower-case host of an http(s) URL ("" if none), without "www." / "m.". */
    public static String host(String u) {
        if (u == null) return "";
        String s = u.replaceFirst("(?i)^[a-z][a-z0-9+.-]*://", "");
        int e = s.length();
        for (char c : new char[]{'/', '?', '#', ':'}) { int i = s.indexOf(c); if (i >= 0 && i < e) e = i; }
        s = s.substring(0, e).toLowerCase(Locale.ROOT);
        int at = s.lastIndexOf('@'); if (at >= 0) s = s.substring(at + 1);
        if (s.startsWith("www.")) s = s.substring(4);
        if (s.startsWith("m.")) s = s.substring(2);
        return s;
    }

    /** Query parameter (decoded, '+' = space) or null. */
    public static String param(String u, String name) {
        if (u == null) return null;
        int q = u.indexOf('?');
        if (q < 0) return null;
        String qs = u.substring(q + 1);
        int h = qs.indexOf('#'); if (h >= 0) qs = qs.substring(0, h);
        for (String kv : qs.split("&")) {
            int e = kv.indexOf('=');
            String k = e < 0 ? kv : kv.substring(0, e);
            if (!k.equals(name)) continue;
            String v = e < 0 ? "" : kv.substring(e + 1);
            try { v = URLDecoder.decode(v, "UTF-8"); } catch (Throwable t) { v = v.replace('+', ' '); }
            return v;
        }
        return null;
    }

    static boolean isYt(String h) {
        return h.equals("youtube.com") || h.endsWith(".youtube.com") || h.equals("youtu.be") || h.endsWith("youtube-nocookie.com");
    }
    static boolean isMusicSvc(String h) {
        return h.endsWith("spotify.com") || h.equals("spotify.link") || h.endsWith("deezer.com") || h.equals("deezer.page.link")
                || h.equals("music.apple.com") || h.equals("itunes.apple.com");
    }
    static boolean isOwn(String u, String h) {
        return h.equals("natanaelsimarmata.github.io") || h.endsWith("novarion-app.github.io") || u.toLowerCase(Locale.ROOT).startsWith("novarion:");
    }
    static boolean isGoogle(String h) {
        return h.equals("g.co") || h.equals("goo.gl") || h.matches("(?:[a-z]+\\.)?google\\.[a-z.]+") || h.equals("share.google");
    }
    static boolean isGoogleShort(String u, String h) {
        return h.equals("g.co") || h.equals("goo.gl") || h.equals("share.google") || (isGoogle(h) && u.contains("/share"));
    }

    /** Decide what to do with shared text. Never throws. */
    public static Res parse(String text, String subject) {
        try {
            String t = text == null ? "" : text.trim();
            String sub = subject == null ? "" : subject.trim();
            if (t.isEmpty() && sub.isEmpty()) return new Res(NONE, null, null, null, null);
            if (t.isEmpty()) t = sub;
            if (t.length() > 4000) t = t.substring(0, 4000);
            List<String> us = urls(t);
            String rest = textPart(t);
            if (rest.isEmpty() && !sub.isEmpty() && !sub.equals(t)) rest = textPart(sub);
            // 1. links the old code already handles: YouTube / YouTube Music (plays), NovarioN invite/list links
            for (String u : us) {
                String h = host(u);
                if (isYt(h) || isOwn(u, h)) return new Res(PASS, null, null, u, null);
            }
            if (us.isEmpty() && t.toLowerCase(Locale.ROOT).startsWith("novarion:")) return new Res(PASS, null, null, t.split("\\s+")[0], null);
            // 2. Google search links: q= is what Google itself searched ("house of memories panic at the disco")
            String gq = null, gShort = null, gUrl = null;
            for (String u : us) {
                String h = host(u);
                if (!isGoogle(h)) continue;
                String q = param(u, "q");
                if (q != null && !clean(q).isEmpty()) { gq = q; gUrl = u; break; }
                if (gShort == null && isGoogleShort(u, h)) gShort = u;
            }
            // 3. Spotify / Deezer / Apple Music: share text with words -> search them; bare link -> Nv116 (import/play)
            String svc = null;
            for (String u : us) if (isMusicSvc(host(u))) { svc = u; break; }

            String[] ta = titleArtist(rest);
            String fromText = ta == null ? null : query(ta[0], ta[1]);
            if (ta != null && fromText != null && ta[1].isEmpty() && gq != null) {
                // title-only text + Google's own q= ("house of memories panic at the disco"): q= is richer
                String q = cap(clean(stripJunk(gq)));
                String nq = Nv146RcPure.norm(q), nt = Nv146RcPure.norm(ta[0]);
                if (!nq.isEmpty() && nq.contains(nt) && nq.length() > nt.length()) return new Res(SEARCH, q, q, gUrl, ta[0]);
            }
            if (ta != null && fromText != null) {
                String lbl = Nv146RcPure.label(ta[0], ta[1]);
                return new Res(SEARCH, fromText, lbl, gUrl != null ? gUrl : svc, ta[0]);
            }
            if (gq != null) {
                String q = cap(clean(stripJunk(gq)));
                if (!q.isEmpty()) return new Res(SEARCH, q, q, null, null);
            }
            if (svc != null) return new Res(PASS, null, null, svc, null);
            if (gShort != null) return new Res(EXPAND, null, null, gShort, null);
            return new Res(NONE, null, null, us.isEmpty() ? null : us.get(0), null);
        } catch (Throwable e) {
            return new Res(NONE, null, null, null, null);
        }
    }

    /** Everything that is not a URL / boilerplate / emoji, lines kept apart with '\n'. */
    public static String textPart(String s) {
        if (s == null) return "";
        String r = URL.matcher(s).replaceAll(" ");
        StringBuilder out = new StringBuilder();
        for (String line : r.split("[\\r\\n]+")) {
            String l = stripJunk(line);
            l = clean(l);
            if (l.isEmpty()) continue;
            if (out.length() > 0) out.append('\n');
            out.append(l);
        }
        return out.toString();
    }

    /** Emojis / pictographs / boilerplate words removed (keeps letters of every script, digits, ! ? & ' . , - –). */
    public static String stripJunk(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            int ty = Character.getType(cp);
            boolean emoji = cp >= 0x1F000 || (cp >= 0x2600 && cp <= 0x27BF) || (cp >= 0x2B00 && cp <= 0x2BFF) || cp == 0xFE0F || cp == 0x200D
                    || (cp >= 0x2190 && cp <= 0x21FF) || (cp >= 0x2300 && cp <= 0x23FF) || (cp >= 0x25A0 && cp <= 0x25FF) || ty == Character.OTHER_SYMBOL
                    || (cp >= 0xE000 && cp <= 0xF8FF);
            if (emoji) { b.append(' '); continue; }
            b.appendCodePoint(cp);
        }
        String r = b.toString();
        // boilerplate (English + Indonesian + the share texts of Spotify / Apple Music / YouTube / Google)
        r = r.replaceAll("(?i)\\s*[-|\u2013\u2014]?\\s*song and lyrics by\\s+", "\n");   // Spotify page title "X - song and lyrics by Y | Spotify"
        r = r.replaceAll("(?i)\\s*\\|\\s*spotify\\s*$", "");
        r = r.replaceAll("(?i)\\b(on|di) (spotify|apple music|youtube music|youtube|deezer|google)\\b", " ");
        r = r.replaceAll("(?i)^\\s*(check out|check this out|listen to|listening to|i'?m listening to|now playing|lagi dengerin|sedang mendengarkan|dengarkan|dengerin|cek|lihat|coba dengar|found with google|ditemukan dengan google)\\b[:\\s-]*", " ");
        r = r.replaceAll("(?i)\\b(via|lewat) (google|google app|aplikasi google|youtube)\\b", " ");
        r = r.replaceAll("(?i)\\b(google search|penelusuran google|google app|shared from|dibagikan dari)\\b", " ");
        r = r.replaceAll("(?i)^\\s*(spotify|apple music|youtube music|youtube|deezer|google)\\s*$", " ");
        r = r.replaceAll("(?i)^\\s*(this song|this track|lagu ini|this|ini)\\s*[:!.-]*\\s*$", " ");
        r = r.replaceAll("(?i)^\\s*(this song|this track|lagu ini)\\s*[:-]\\s*", " ");
        return r.replaceAll("[ \\t]+", " ").trim();
    }

    /** Song-panel line "Lagu Panic! at the Disco · 2016" / "Song by X" / "Song · X · 2016" -> artist, else null. */
    static String artistLine(String l) {
        String s = l.trim();
        Matcher m = Pattern.compile("(?i)^(?:lagu(?: oleh)?|song(?: by)?|single(?: by)?|lagu dari|by|oleh)\\s*[\u00B7\u2022:-]?\\s*(.+)$").matcher(s);
        if (!m.find()) return null;
        String a = m.group(1);
        a = a.replaceAll("\\s*[\u00B7\u2022]\\s*(?:\\d{4}|single|ep|album|lagu|song)?\\s*$", "");
        a = a.replaceAll("\\s*[\u00B7\u2022]\\s*\\d{4}.*$", "");
        a = a.replaceAll("\\s*[\u00B7\u2022]\\s*", " ");
        a = clean(a);
        return a.isEmpty() ? null : a;
    }

    /** {title, artist} from the text part (artist may be ""), or null when nothing usable. */
    public static String[] titleArtist(String rest) {
        if (rest == null) return null;
        String[] lines = rest.split("\n");
        List<String> keep = new ArrayList<String>();
        String artist = null;
        for (String l : lines) {
            String a = artistLine(l);
            if (a != null && !keep.isEmpty() && artist == null) { artist = a; continue; }
            if (l.matches("(?i)^\\s*(lirik|lyrics|\\d{4}|\\d+:\\d{2})\\s*$")) continue;
            keep.add(l);
            if (keep.size() >= 2) break;
        }
        if (keep.isEmpty()) return null;
        String title, art = artist == null ? "" : artist;
        if (keep.size() >= 2 && artist == null && keep.get(0).length() <= 80 && keep.get(1).length() <= 60) {
            // "House of Memories\nPanic! At The Disco" (title line + artist line)
            title = keep.get(0); art = keep.get(1);
        } else title = keep.get(0);
        // "Title – Artist", "Title - Artist", "Title by Artist", "Title oleh Artist", "Title · Artist"
        if (art.isEmpty()) {
            Matcher m = Pattern.compile("^(.{1,80}?)\\s+(?:[\u2013\u2014-]|by|oleh|\u00B7|\u2022)\\s+(.{1,60})$", Pattern.CASE_INSENSITIVE).matcher(title);
            if (m.find()) { title = m.group(1); art = m.group(2); }
        }
        title = trimPunct(title); art = trimPunct(art);
        art = art.replaceAll("\\s*[\u00B7\u2022]\\s*\\d{4}$", "").replaceAll("(?i)\\s*-\\s*topic$", "");
        // quoted title: 'Lagu "House of Memories" oleh …' / “…”
        Matcher q = Pattern.compile("[\"\u201C\u201E\u00AB]([^\"\u201D\u00BB]{1,80})[\"\u201D\u00BB]").matcher(title);
        if (q.find() && q.group(1).trim().length() > 0 && title.length() >= q.group(1).length() + 2) title = q.group(1).trim();
        if (clean(title).isEmpty() || Nv146RcPure.norm(title).isEmpty()) return null;
        return new String[]{clean(title), clean(art)};
    }

    static String trimPunct(String s) {
        if (s == null) return "";
        return s.replaceAll("^[\\s:;,.|\u00B7\u2022\u2013\u2014-]+", "").replaceAll("[\\s:;,|\u00B7\u2022\u2013\u2014-]+$", "").trim();
    }

    /** Search query "Title Artist" capped to 14 words / 120 chars, or null. */
    public static String query(String title, String artist) {
        String q = clean(clean(title) + " " + clean(artist));
        q = cap(q);
        return Nv146RcPure.norm(q).isEmpty() ? null : q;
    }

    static String cap(String q) {
        if (q == null) return "";
        String[] w = q.trim().split("\\s+");
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < w.length && i < MAX_WORDS; i++) {
            if (b.length() + w[i].length() + 1 > MAX_CHARS) break;
            if (b.length() > 0) b.append(' ');
            b.append(w[i]);
        }
        return b.toString();
    }

    static String clean(String s) { return s == null ? "" : s.replaceAll("\\s+", " ").trim(); }

    /** Extra chips for a shared result: title only (when an artist exists) + Google's own q= when different. */
    public static List<Nv146RcPure.Chip> shareChips(Res r) {
        List<Nv146RcPure.Chip> out = new ArrayList<Nv146RcPure.Chip>();
        if (r == null || r.query == null) return out;
        String main = Nv146RcPure.norm(r.query);
        List<String> seen = new ArrayList<String>(); seen.add(main);
        if (r.url != null && isGoogle(host(r.url))) {
            String gq = param(r.url, "q");
            if (gq != null) { String q = cap(clean(stripJunk(gq))); String n = Nv146RcPure.norm(q); if (!n.isEmpty() && !seen.contains(n)) { seen.add(n); out.add(new Nv146RcPure.Chip(q, q)); } }
        }
        if (r.title != null) {
            String n = Nv146RcPure.norm(r.title);
            if (!n.isEmpty() && !seen.contains(n)) { seen.add(n); out.add(new Nv146RcPure.Chip(r.title, r.title)); }
        }
        return out;
    }

    // ================================================================== return from Google / YouTube (clipboard)
    /** Copied text -> search query, or null. Clips older than the hand-off (timestamp, API 26+) or equal to the text
     *  that was already on the clipboard at hand-off time (older phones) are ignored; links are parsed like shares. */
    public static Res clipQuery(String clip, long clipTs, long handoffAt, String clipAtHandoff) {
        if (clip == null) return null;
        String c = clip.trim();
        if (c.isEmpty() || c.length() > 600) return null;
        if (clipTs > 0) { if (clipTs < handoffAt) return null; }
        else if (clipAtHandoff != null && clipAtHandoff.trim().equals(c)) return null;
        Res r = parse(c, null);
        if (r.kind == SEARCH || r.kind == PASS || r.kind == EXPAND) return r;
        return null;
    }

    /** Hand-off guard: auto-open only once, only after focus was really lost (Google/YouTube came up), at least 1.5 s
     *  after the hand-off, and at most 15 min later. */
    public static boolean returnDue(long handoffAt, boolean lostFocus, long now) {
        if (handoffAt <= 0 || !lostFocus) return false;
        long d = now - handoffAt;
        return d >= 1500 && d <= 15 * 60 * 1000L;
    }

    // ================================================================== 1.11 vc48: B+C on return (Nova 2026-12-11 12:17)
    public static final int BACK_RESULTS = 0, BACK_SAY = 1, BACK_EMPTY = 2;

    /** What happens when the user comes back after Nyanyikan. clipKind = parse kind of a FRESH clip (NONE if none).
     *  B: fresh copied title/link -> results. C: otherwise the in-app mic "Sebut judulnya" (when the Kenali lagu panel is
     *  still alive to host it), else the empty Cari page. */
    public static int backAction(int clipKind, boolean panelAlive) {
        if (clipKind == SEARCH || clipKind == PASS || clipKind == EXPAND) return BACK_RESULTS;
        return panelAlive ? BACK_SAY : BACK_EMPTY;
    }

    static final Pattern SAY_LEAD = Pattern.compile(
            "(?i)^(?:(?:tolong|please|ok(?:e|ay)?)\\s+)*(?:(?:putar(?:kan)?|mainkan|play|cari(?:kan)?|search(?:\\s+for)?)\\s+)?"
            + "(?:(?:lagu(?:nya)?|judul(?:nya)?(?:\\s+(?:lagu(?:nya)?|adalah))?|the\\s+song|title(?:\\s+is)?)\\s+)?");

    /** Spoken title -> search query: first non-blank alternative, lead words ("putar lagu", "judulnya", "play the song")
     *  removed, "X oleh/by Y" -> "X Y", capped to 14 words / 120 chars. null when nothing usable (-> empty search). */
    public static String sayQuery(List<String> alts) {
        if (alts == null) return null;
        for (String a : alts) {
            String s = clean(a);
            if (s.isEmpty()) continue;
            String st = clean(SAY_LEAD.matcher(s).replaceFirst(""));
            if (Nv146RcPure.norm(st).isEmpty()) st = s;           // e.g. the title itself is "Play"
            String[] ta = titleArtist(st);
            String q = ta != null ? query(ta[0], ta[1]) : null;
            if (q == null) { q = cap(st); if (Nv146RcPure.norm(q).isEmpty()) q = null; }
            if (q != null) return q;
        }
        return null;
    }

    /** Chips for a spoken title: the other speech alternatives (deduplicated, cleaned), max 4. */
    public static List<Nv146RcPure.Chip> sayChips(List<String> alts, String main) {
        List<Nv146RcPure.Chip> out = new ArrayList<Nv146RcPure.Chip>();
        if (alts == null) return out;
        List<String> seen = new ArrayList<String>();
        seen.add(Nv146RcPure.norm(main));
        for (int i = 1; i < alts.size() && out.size() < 4; i++) {
            List<String> one = new ArrayList<String>(); one.add(alts.get(i));
            String q = sayQuery(one);
            if (q == null) continue;
            String n = Nv146RcPure.norm(q);
            if (n.isEmpty() || seen.contains(n)) continue;
            seen.add(n);
            out.add(new Nv146RcPure.Chip(q, q));
        }
        return out;
    }
}
