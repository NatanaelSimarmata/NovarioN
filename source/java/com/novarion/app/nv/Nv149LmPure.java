package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * NovarioN 1.12 vc49 (worker lm) — Musik lokal: pure logic (no Android), unit-tested in qa149/lm.
 * Media ids of our songs (all start with "nvl:" — Nv149LmSrc.isLocal):
 *   nvl:m:<mediaStoreId>          phone file read through the MediaStore content uri (formats Android can't play itself)
 *   nvl:d:<enc document uri>      file inside a folder the user granted with the system folder picker (SAF)
 *   nvl:s:<serverId>:<enc path>   WebDAV / SMB file; path is server-relative ("/Music/a.flac" or "share/Music/a.flac")
 * Normal phone songs keep Metrolist's own "LOCAL_<id>" ids (content:// playback path, already YouTube-free).
 */
public final class Nv149LmPure {
    private Nv149LmPure() {}

    public static final String P = "nvl:";

    // =================================================================== ids
    public static boolean isLocal(String id) { return id != null && id.startsWith(P); }

    public static String idMs(long msId) { return "nvl:m:" + msId; }
    public static String idDoc(String docUri) { return "nvl:d:" + enc(docUri); }
    public static String idSrv(String srv, String path) { return "nvl:s:" + srv + ":" + enc(path); }

    /** {kind, a, b} or null. kind m: a=id; d: a=uri; s: a=server, b=path. */
    public static String[] parse(String id) {
        if (!isLocal(id) || id.length() < 6 || id.charAt(5) != ':') return null;
        char k = id.charAt(4);
        String rest = id.substring(6);
        switch (k) {
            case 'm': return rest.length() > 0 && rest.matches("\\d{1,19}") ? new String[]{"m", rest, null} : null;
            case 'd': return rest.length() > 0 ? new String[]{"d", dec(rest), null} : null;
            case 's': {
                int c = rest.indexOf(':');
                if (c <= 0) return null;
                return new String[]{"s", rest.substring(0, c), dec(rest.substring(c + 1))};
            }
            default: return null;
        }
    }

    /** Percent-encode everything except unreserved chars and '/', so ids stay readable and contain no ':' after the prefix. */
    public static String enc(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        byte[] u = s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        for (byte x : u) {
            int c = x & 0xff;
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '-' || c == '_' || c == '.' || c == '~' || c == '/')
                b.append((char) c);
            else b.append('%').append(Character.toUpperCase(Character.forDigit(c >> 4, 16))).append(Character.toUpperCase(Character.forDigit(c & 15, 16)));
        }
        return b.toString();
    }

    public static String dec(String s) {
        if (s == null) return null;
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '%' && i + 2 < s.length()) {
                int h = Character.digit(s.charAt(i + 1), 16), l = Character.digit(s.charAt(i + 2), 16);
                if (h >= 0 && l >= 0) { o.write((h << 4) | l); i += 2; continue; }
            }
            byte[] bb = String.valueOf(c).getBytes(java.nio.charset.StandardCharsets.UTF_8);
            o.write(bb, 0, bb.length);
        }
        return new String(o.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
    }

    // =================================================================== files
    public static String ext(String name) {
        if (name == null) return "";
        int s = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        String n = name.substring(s + 1);
        int d = n.lastIndexOf('.');
        return d < 0 ? "" : n.substring(d + 1).toLowerCase(Locale.ROOT);
    }

    public static String fileName(String path) {
        if (path == null) return "";
        String p = path;
        while (p.endsWith("/") && p.length() > 1) p = p.substring(0, p.length() - 1);
        int s = Math.max(p.lastIndexOf('/'), p.lastIndexOf('\\'));
        return p.substring(s + 1);
    }

    /** Title from a file name: "03 - Artist - Song.flac" -> "Artist - Song" (track number dropped). */
    public static String titleFromFile(String name) {
        String n = fileName(name);
        int d = n.lastIndexOf('.');
        if (d > 0) n = n.substring(0, d);
        n = n.replaceFirst("^\\s*\\d{1,3}\\s*([.\\-_)]\\s*|\\s+)", "");
        n = n.replace('_', ' ').trim();
        return n.length() == 0 ? fileName(name) : n;
    }

    /** Formats the player can decode by itself (ExoPlayer extractors + Android codecs). */
    public static final String[] AUDIO = {"mp3", "flac", "ogg", "oga", "opus", "m4a", "mp4", "aac", "wav", "wave", "mka", "webm", "amr", "3gp", "aif", "aiff"};

    public static boolean playableExt(String e) { for (String a : AUDIO) if (a.equals(e)) return true; return false; }

    /** Parent folder label of a MediaStore relative_path ("Music/Rock/") -> "Music/Rock". */
    public static String folderOf(String relPath) {
        if (relPath == null || relPath.length() == 0) return "/";
        String p = relPath.replace('\\', '/');
        while (p.endsWith("/")) p = p.substring(0, p.length() - 1);
        return p.length() == 0 ? "/" : p;
    }

    /** Is folder f (as from folderOf) inside one of the excluded roots? */
    public static boolean excluded(String f, java.util.Collection<String> ex) {
        if (ex == null || f == null) return false;
        for (String e : ex) if (f.equals(e) || f.startsWith(e + "/")) return true;
        return false;
    }

    // =================================================================== duplicates
    public static String norm(String s) {
        if (s == null) return "";
        String x = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFKD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        x = x.replaceAll("[\\(\\[][^\\)\\]]*(remaster|explicit|clean)[^\\)\\]]*[\\)\\]]", "");
        x = x.replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        return x;
    }

    /** Same title + artist + duration (±2 s) = duplicate. Returns groups (index lists) with ≥ 2 songs, biggest first. */
    public static List<List<Integer>> duplicates(List<String> titles, List<String> artists, List<Long> durMs) {
        Map<String, List<Integer>> m = new LinkedHashMap<String, List<Integer>>();
        int n = titles.size();
        for (int i = 0; i < n; i++) {
            String t = norm(titles.get(i));
            if (t.length() == 0) continue;
            String k = t + "\u0001" + norm(artists.get(i));
            List<Integer> l = m.get(k);
            if (l == null) { l = new ArrayList<Integer>(); m.put(k, l); }
            l.add(i);
        }
        List<List<Integer>> out = new ArrayList<List<Integer>>();
        for (List<Integer> l : m.values()) {
            if (l.size() < 2) continue;
            // split by duration: neighbours within 2 s belong together
            final List<Long> d = durMs;
            List<Integer> s = new ArrayList<Integer>(l);
            Collections.sort(s, new Comparator<Integer>() { public int compare(Integer a, Integer b) { return Long.compare(d.get(a), d.get(b)); } });
            List<Integer> cur = new ArrayList<Integer>();
            long last = Long.MIN_VALUE;
            for (Integer i : s) {
                long v = d.get(i);
                if (!cur.isEmpty() && v - last > 2000) { if (cur.size() > 1) out.add(cur); cur = new ArrayList<Integer>(); }
                cur.add(i); last = v;
            }
            if (cur.size() > 1) out.add(cur);
        }
        Collections.sort(out, new Comparator<List<Integer>>() { public int compare(List<Integer> a, List<Integer> b) { return b.size() - a.size(); } });
        return out;
    }

    // =================================================================== natural sort
    public static final Comparator<String> NATURAL = new Comparator<String>() {
        public int compare(String a, String b) {
            if (a == null) a = ""; if (b == null) b = "";
            int i = 0, j = 0;
            while (i < a.length() && j < b.length()) {
                char x = a.charAt(i), y = b.charAt(j);
                if (Character.isDigit(x) && Character.isDigit(y)) {
                    int si = i, sj = j;
                    while (i < a.length() && Character.isDigit(a.charAt(i))) i++;
                    while (j < b.length() && Character.isDigit(b.charAt(j))) j++;
                    String na = a.substring(si, i).replaceFirst("^0+(?=.)", ""), nb = b.substring(sj, j).replaceFirst("^0+(?=.)", "");
                    if (na.length() != nb.length()) return na.length() - nb.length();
                    int c = na.compareTo(nb);
                    if (c != 0) return c;
                } else {
                    int c = Character.toLowerCase(x) - Character.toLowerCase(y);
                    if (c != 0) return c;
                    i++; j++;
                }
            }
            return (a.length() - i) - (b.length() - j);
        }
    };

    // =================================================================== cleartext policy (1.23 r20, patch173)
    /**
     * True for an address that is not on the public internet: loopback, RFC1918 private,
     * link-local, CGNAT 100.64/10 (Tailscale-style overlays) and IPv6 loopback / ULA /
     * link-local (incl. IPv4-mapped). Pure: the caller passes InetAddress.getAddress().
     */
    public static boolean privateIp(byte[] a) {
        if (a == null) return false;
        if (a.length == 4) {
            int b0 = a[0] & 0xFF, b1 = a[1] & 0xFF;
            return b0 == 10 || b0 == 127
                    || (b0 == 172 && b1 >= 16 && b1 <= 31)
                    || (b0 == 192 && b1 == 168)
                    || (b0 == 169 && b1 == 254)
                    || (b0 == 100 && b1 >= 64 && b1 <= 127);
        }
        if (a.length == 16) {
            boolean mapped = true;
            for (int i = 0; i < 10; i++) if (a[i] != 0) mapped = false;
            if (mapped && (a[10] & 0xFF) == 0xFF && (a[11] & 0xFF) == 0xFF)
                return privateIp(new byte[]{a[12], a[13], a[14], a[15]});
            boolean loop = a[15] == 1;
            for (int i = 0; i < 15; i++) if (a[i] != 0) loop = false;
            int b0 = a[0] & 0xFF, b1 = a[1] & 0xFF;
            return loop || (b0 & 0xFE) == 0xFC || (b0 == 0xFE && (b1 & 0xC0) == 0x80);
        }
        return false;
    }

    /**
     * Name-only cleartext check (no DNS): localhost, *.local (mDNS), a single-label LAN
     * hostname ("nas"), or a private IP literal. A public hostname is NOT accepted here;
     * Nv149LmHttp additionally resolves the name and requires every address privateIp(),
     * so a public name that resolves onto the LAN (split-horizon DNS) still works while
     * a name resolving to the internet is refused for plain HTTP.
     */
    public static boolean localHostName(String host) {
        if (host == null) return false;
        String h = host.trim().toLowerCase(Locale.ROOT);
        if (h.endsWith(".")) h = h.substring(0, h.length() - 1);
        if (h.length() == 0) return false;
        if (h.equals("localhost") || h.endsWith(".local")) return true;
        if (h.indexOf(':') >= 0) return h.equals("::1") || h.startsWith("fe8") || h.startsWith("fe9")
                || h.startsWith("fea") || h.startsWith("feb") || h.startsWith("fc") || h.startsWith("fd");
        String[] p = h.split("\\.", -1);
        if (p.length == 4) {
            byte[] a = new byte[4];
            for (int i = 0; i < 4; i++) {
                if (p[i].length() == 0 || p[i].length() > 3) return false;
                int v = 0;
                for (int j = 0; j < p[i].length(); j++) {
                    char c = p[i].charAt(j);
                    if (c < '0' || c > '9') return false;
                    v = v * 10 + (c - '0');
                }
                if (v > 255) return false;
                a[i] = (byte) v;
            }
            return privateIp(a);
        }
        return p.length == 1;
    }

    // =================================================================== servers
    /** Server types. */
    public static final int WEBDAV = 1, SMB = 2;

    /** Normalised WebDAV base url ("https://host:port/dav/") or null if not http(s). */
    public static String davBase(String url) {
        if (url == null) return null;
        String u = url.trim();
        if (u.startsWith("webdav://")) u = "http://" + u.substring(9);
        else if (u.startsWith("webdavs://") || u.startsWith("davs://")) u = "https://" + u.substring(u.indexOf("://") + 3);
        else if (u.startsWith("dav://")) u = "http://" + u.substring(6);
        else if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://" + u;
        int s = u.indexOf("://") + 3;
        if (s >= u.length()) return null;
        int sl = u.indexOf('/', s);
        String host = sl < 0 ? u.substring(s) : u.substring(s, sl);
        if (host.length() == 0 || host.contains(" ")) return null;
        if (sl < 0) u = u + "/";
        if (!u.endsWith("/")) u = u + "/";
        return u;
    }

    /** "host/share/sub" or "\\host\share" or "smb://host/share/sub" -> {host, share, sub} (sub "" or "a/b"). null if no host/share. */
    public static String[] smbSplit(String s) {
        if (s == null) return null;
        String x = s.trim().replace('\\', '/');
        if (x.startsWith("smb://")) x = x.substring(6);
        while (x.startsWith("/")) x = x.substring(1);
        while (x.endsWith("/")) x = x.substring(0, x.length() - 1);
        String[] p = x.split("/", 3);
        if (p.length < 2 || p[0].length() == 0 || p[1].length() == 0) return null;
        return new String[]{p[0], p[1], p.length > 2 ? p[2] : ""};
    }

    /** Join a folder path and a child name with exactly one '/'. */
    public static String join(String dir, String child) {
        if (dir == null || dir.length() == 0) return child;
        if (child == null || child.length() == 0) return dir;
        boolean a = dir.endsWith("/"), b = child.startsWith("/");
        if (a && b) return dir + child.substring(1);
        if (a || b) return dir + child;
        return dir + "/" + child;
    }

    public static String parentPath(String p) {
        if (p == null) return "";
        String x = p;
        while (x.endsWith("/") && x.length() > 1) x = x.substring(0, x.length() - 1);
        int s = x.lastIndexOf('/');
        if (s < 0) return "";
        if (s == 0) return "/";
        return x.substring(0, s + 1);
    }

    // =================================================================== WebDAV PROPFIND
    public static final class DavEntry {
        public String href, name, type; public boolean dir; public long size = -1, mtime;
        public String toString() { return (dir ? "D " : "F ") + href + " " + size; }
    }

    static final Pattern RESP = Pattern.compile("<(?:[A-Za-z0-9_]+:)?response\\b[^>]*>(.*?)</(?:[A-Za-z0-9_]+:)?response>", Pattern.DOTALL);

    static String tag(String block, String name) {
        Matcher m = Pattern.compile("<(?:[A-Za-z0-9_]+:)?" + name + "\\b[^>]*?(?:/>|>(.*?)</(?:[A-Za-z0-9_]+:)?" + name + ">)", Pattern.DOTALL).matcher(block);
        if (!m.find()) return null;
        return m.group(1) == null ? "" : m.group(1);
    }

    static String xmlText(String s) {
        if (s == null) return null;
        return s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&").trim();
    }

    /** Path part of an href (absolute url or path), percent-decoded. */
    public static String hrefPath(String href) {
        String h = href.trim();
        int s = h.indexOf("://");
        if (s >= 0) { int sl = h.indexOf('/', s + 3); h = sl < 0 ? "/" : h.substring(sl); }
        return dec(h);
    }

    /**
     * Multistatus -> entries; the folder itself (same path as selfPath) is skipped. Only 2xx propstat props are used.
     * selfPath: decoded server path of the listed folder, e.g. "/dav/Music/".
     */
    public static List<DavEntry> parsePropfind(String xml, String selfPath) {
        List<DavEntry> out = new ArrayList<DavEntry>();
        if (xml == null) return out;
        String self = trimSlash(selfPath);
        Matcher m = RESP.matcher(xml);
        while (m.find()) {
            String b = m.group(1);
            String href = xmlText(tag(b, "href"));
            if (href == null || href.length() == 0) continue;
            String path = hrefPath(href);
            if (trimSlash(path).equals(self)) continue;
            // props from the 200 propstat (servers list 404 props in a second propstat)
            String props = b;
            Matcher ps = Pattern.compile("<(?:[A-Za-z0-9_]+:)?propstat\\b[^>]*>(.*?)</(?:[A-Za-z0-9_]+:)?propstat>", Pattern.DOTALL).matcher(b);
            while (ps.find()) {
                String st = tag(ps.group(1), "status");
                if (st == null || st.contains(" 2")) { props = ps.group(1); break; }
            }
            DavEntry e = new DavEntry();
            e.href = path;
            String rt = tag(props, "resourcetype");
            e.dir = (rt != null && rt.matches("(?s).*<(?:[A-Za-z0-9_]+:)?collection\\b.*")) || path.endsWith("/");
            String dn = xmlText(tag(props, "displayname"));
            e.name = dn != null && dn.length() > 0 ? dn : fileName(path);
            String len = xmlText(tag(props, "getcontentlength"));
            if (len != null) try { e.size = Long.parseLong(len); } catch (NumberFormatException ignored) {}
            e.type = xmlText(tag(props, "getcontenttype"));
            out.add(e);
        }
        return out;
    }

    static String trimSlash(String p) {
        if (p == null) return "";
        String x = p;
        while (x.endsWith("/") && x.length() > 0) x = x.substring(0, x.length() - 1);
        return x;
    }

    public static final String PROPFIND_BODY = "<?xml version=\"1.0\" encoding=\"utf-8\"?><d:propfind xmlns:d=\"DAV:\"><d:prop>"
            + "<d:resourcetype/><d:getcontentlength/><d:getcontenttype/><d:displayname/></d:prop></d:propfind>";

    // =================================================================== HTTP auth
    /** Parse "Digest realm=\"x\", nonce=\"y\", qop=\"auth,auth-int\", algorithm=MD5" -> map (lower-case keys). */
    public static Map<String, String> authParams(String h) {
        Map<String, String> m = new HashMap<String, String>();
        if (h == null) return m;
        int sp = h.indexOf(' ');
        String s = sp < 0 ? "" : h.substring(sp + 1);
        Matcher x = Pattern.compile("([A-Za-z0-9_-]+)\\s*=\\s*(?:\"((?:[^\"\\\\]|\\\\.)*)\"|([^,\\s]*))").matcher(s);
        while (x.find()) m.put(x.group(1).toLowerCase(Locale.ROOT), x.group(2) != null ? x.group(2).replace("\\\"", "\"") : x.group(3));
        return m;
    }

    public static String scheme(String h) {
        if (h == null) return "";
        int sp = h.indexOf(' ');
        return (sp < 0 ? h : h.substring(0, sp)).trim().toLowerCase(Locale.ROOT);
    }

    /** Pick the strongest challenge we support from several WWW-Authenticate headers: Digest (MD5 / SHA-256) > Basic. */
    public static String pickChallenge(List<String> hs) {
        String basic = null;
        for (String h : hs) {
            String sc = scheme(h);
            if ("digest".equals(sc)) {
                String al = authParams(h).get("algorithm");
                if (al == null || al.equalsIgnoreCase("MD5") || al.equalsIgnoreCase("SHA-256") || al.equalsIgnoreCase("MD5-sess")) return h;
            }
            if ("basic".equals(sc)) basic = h;
        }
        return basic;
    }

    public static String basic(String user, String pass) {
        String s = (user == null ? "" : user) + ":" + (pass == null ? "" : pass);
        return "Basic " + b64(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    static String b64(byte[] b) {
        final String T = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
        StringBuilder o = new StringBuilder();
        for (int i = 0; i < b.length; i += 3) {
            int n = (b[i] & 0xff) << 16 | (i + 1 < b.length ? (b[i + 1] & 0xff) << 8 : 0) | (i + 2 < b.length ? b[i + 2] & 0xff : 0);
            o.append(T.charAt(n >> 18 & 63)).append(T.charAt(n >> 12 & 63));
            o.append(i + 1 < b.length ? T.charAt(n >> 6 & 63) : '=').append(i + 2 < b.length ? T.charAt(n & 63) : '=');
        }
        return o.toString();
    }

    static String hex(String alg, String s) {
        try {
            java.security.MessageDigest d = java.security.MessageDigest.getInstance(alg);
            byte[] h = d.digest(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder();
            for (byte x : h) b.append(String.format(Locale.ROOT, "%02x", x & 0xff));
            return b.toString();
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    /** RFC 7616 / 2617 Digest Authorization header (qop=auth or none). */
    public static String digest(String challenge, String user, String pass, String method, String uri, String cnonce, int nc) {
        Map<String, String> p = authParams(challenge);
        String realm = p.get("realm"), nonce = p.get("nonce"), qop = p.get("qop"), opaque = p.get("opaque"), al = p.get("algorithm");
        String alg = al != null && al.toUpperCase(Locale.ROOT).startsWith("SHA-256") ? "SHA-256" : "MD5";
        boolean sess = al != null && al.toLowerCase(Locale.ROOT).endsWith("-sess");
        String ha1 = hex(alg, user + ":" + (realm == null ? "" : realm) + ":" + pass);
        if (sess) ha1 = hex(alg, ha1 + ":" + nonce + ":" + cnonce);
        String ha2 = hex(alg, method + ":" + uri);
        boolean auth = false;
        if (qop != null) for (String q : qop.split(",")) if (q.trim().equalsIgnoreCase("auth")) auth = true;
        String ncs = String.format(Locale.ROOT, "%08x", nc);
        String resp = auth ? hex(alg, ha1 + ":" + nonce + ":" + ncs + ":" + cnonce + ":auth:" + ha2) : hex(alg, ha1 + ":" + nonce + ":" + ha2);
        StringBuilder b = new StringBuilder("Digest ");
        b.append("username=\"").append(user.replace("\"", "\\\"")).append("\", realm=\"").append(realm == null ? "" : realm)
                .append("\", nonce=\"").append(nonce).append("\", uri=\"").append(uri).append("\", response=\"").append(resp).append('"');
        if (al != null) b.append(", algorithm=").append(al);
        if (opaque != null) b.append(", opaque=\"").append(opaque).append('"');
        if (auth) b.append(", qop=auth, nc=").append(ncs).append(", cnonce=\"").append(cnonce).append('"');
        return b.toString();
    }

    // =================================================================== misc
    public static String size(long b) {
        if (b < 0) return "";
        if (b < 1024) return b + " B";
        if (b < 1048576) return String.format(Locale.ROOT, "%.0f KB", b / 1024.0);
        if (b < 1073741824L) return String.format(Locale.ROOT, "%.1f MB", b / 1048576.0);
        return String.format(Locale.ROOT, "%.2f GB", b / 1073741824.0);
    }

    /** Sort key letter for list section headers (A–Z, # for others). */
    public static String letter(String s) {
        String n = norm(s);
        if (n.length() == 0) return "#";
        char c = Character.toUpperCase(n.charAt(0));
        return c >= 'A' && c <= 'Z' ? String.valueOf(c) : "#";
    }

    /** Case-insensitive contains on normalised strings (search box). */
    public static boolean match(String q, String... fields) {
        String nq = norm(q);
        if (nq.length() == 0) return true;
        for (String w : nq.split(" ")) {
            boolean hit = false;
            for (String f : fields) if (norm(f).contains(w)) { hit = true; break; }
            if (!hit) return false;
        }
        return true;
    }
}
