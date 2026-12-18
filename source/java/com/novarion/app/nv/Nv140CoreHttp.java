package com.novarion.app.nv;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import org.json.JSONObject;

/** 1.03 vc40 core: InnerTube WEB transport (pure Java, also used by the desktop harness qa140/core).
 *  Signed-in calls send the user's youtube.com cookie + SAPISIDHASH Authorization (+1P/3P), X-Origin, X-Goog-AuthUser.
 *  Only youtubei/v1 data endpoints are called; no ad endpoint is ever requested. Never throws. */
public final class Nv140CoreHttp {
    private Nv140CoreHttp() {}

    public static final String ORIGIN = "https://www.youtube.com";
    public static final String BASE = "https://www.youtube.com/youtubei/v1/";
    /** WEB client version seen on www.youtube.com 2026-12-10; refreshed from the home page when stale (refreshVersion). */
    public static volatile String CV = "2.20261206.00.00";
    public static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36,gzip(gfe)";
    public static volatile String HL = "id", GL = "ID";   // r6-yt: set before every request by Nv157Yt.apply (Negara konten)
    public static volatile int UTC_MIN = 420; public static volatile String TZ = "Asia/Jakarta";   // r6-yt device timezone (Nv157Yt.apply)

    /** Per-call auth/session state. cookie null = anonymous. */
    public static final class Session {
        public String cookie;
        public String visitorData;
        public int authUser;
        public Session(String cookie, String visitorData) { this.cookie = cookie; this.visitorData = visitorData; }
    }

    public static JSONObject context(Session s) {
        try {
            JSONObject client = new JSONObject()
                    .put("clientName", "WEB").put("clientVersion", CV)
                    .put("hl", HL).put("gl", GL)
                    .put("platform", "DESKTOP").put("userInterfaceTheme", "USER_INTERFACE_THEME_DARK")
                    .put("utcOffsetMinutes", UTC_MIN).put("timeZone", TZ);   // r6-yt
            if (s != null && s.visitorData != null) client.put("visitorData", s.visitorData);
            return new JSONObject().put("client", client)
                    .put("user", new JSONObject().put("lockedSafetyMode", false))
                    .put("request", new JSONObject().put("useSsl", true));
        } catch (Throwable t) { return new JSONObject(); }
    }

    /** POST youtubei/v1/{ep}. Result JSON; on HTTP error the object has "_code" (int) and maybe "error". null = network failure. */
    public static JSONObject post(String ep, JSONObject body, Session s) {
        HttpURLConnection c = null;
        try {
            if (body == null) body = new JSONObject();
            body.put("context", context(s));
            byte[] data = body.toString().getBytes("UTF-8");
            c = (HttpURLConnection) new URL(BASE + ep + "?prettyPrint=false").openConnection();
            c.setConnectTimeout(15000); c.setReadTimeout(25000);
            c.setRequestMethod("POST"); c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            c.setRequestProperty("Accept-Encoding", "gzip");
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept-Language", HL + "," + HL + "-" + GL + ";q=0.9");
            c.setRequestProperty("X-YouTube-Client-Name", "1");
            c.setRequestProperty("X-YouTube-Client-Version", CV);
            c.setRequestProperty("Origin", ORIGIN);
            c.setRequestProperty("X-Origin", ORIGIN);
            c.setRequestProperty("Referer", ORIGIN + "/");
            if (s != null && s.visitorData != null) c.setRequestProperty("X-Goog-Visitor-Id", s.visitorData);
            if (s != null && s.cookie != null && s.cookie.length() > 0) {
                c.setRequestProperty("Cookie", s.cookie);
                String auth = authHeader(s.cookie, ORIGIN);
                if (auth != null) c.setRequestProperty("Authorization", auth);
                c.setRequestProperty("X-Goog-AuthUser", String.valueOf(s.authUser));
            }
            OutputStream os = c.getOutputStream(); os.write(data); os.close();
            int code = c.getResponseCode();
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            String txt = in == null ? "" : read(in, "gzip".equalsIgnoreCase(c.getContentEncoding()));
            JSONObject j;
            try { j = new JSONObject(txt); } catch (Throwable pe) { j = new JSONObject(); j.put("_raw", txt.length() > 300 ? txt.substring(0, 300) : txt); }
            j.put("_code", code);
            if (s != null) {
                String vd = Nv140CoreJson.str(j, "responseContext", "visitorData");
                if (vd != null && vd.length() > 0) s.visitorData = vd;
            }
            return j;
        } catch (Throwable t) {
            return null;
        } finally { if (c != null) try { c.disconnect(); } catch (Throwable ignored) {} }
    }

    /** Plain GET (suggestions, home page for version refresh). null on failure. */
    public static String get(String url, String cookie) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000); c.setReadTimeout(20000);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept-Encoding", "gzip");
            c.setRequestProperty("Accept-Language", HL + "," + HL + "-" + GL + ";q=0.9");
            if (cookie != null) c.setRequestProperty("Cookie", cookie);
            int code = c.getResponseCode();
            if (code >= 400) return null;
            return read(c.getInputStream(), "gzip".equalsIgnoreCase(c.getContentEncoding()));
        } catch (Throwable t) { return null; }
        finally { if (c != null) try { c.disconnect(); } catch (Throwable ignored) {} }
    }

    static String read(InputStream in, boolean gz) throws java.io.IOException {
        if (gz) in = new GZIPInputStream(in);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[16384]; int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        in.close();
        return new String(bo.toByteArray(), "UTF-8");
    }

    /** Value of one cookie in a Cookie header. */
    public static String cookieVal(String cookie, String name) {
        if (cookie == null) return null;
        for (String p : cookie.split(";")) {
            String q = p.trim();
            int i = q.indexOf('=');
            if (i > 0 && q.substring(0, i).equals(name)) return q.substring(i + 1);
        }
        return null;
    }

    /** "SAPISIDHASH ts_sha1 SAPISID1PHASH ts_sha1 SAPISID3PHASH ts_sha1" (as youtube.com web sends). null when no SAPISID. */
    public static String authHeader(String cookie, String origin) {
        String sap = cookieVal(cookie, "SAPISID");
        String p1 = cookieVal(cookie, "__Secure-1PAPISID");
        String p3 = cookieVal(cookie, "__Secure-3PAPISID");
        if (sap == null) sap = p3;
        if (sap == null) return null;
        long ts = System.currentTimeMillis() / 1000L;
        StringBuilder b = new StringBuilder();
        b.append("SAPISIDHASH ").append(ts).append('_').append(sha1(ts + " " + sap + " " + origin));
        if (p1 != null) b.append(" SAPISID1PHASH ").append(ts).append('_').append(sha1(ts + " " + p1 + " " + origin));
        if (p3 != null) b.append(" SAPISID3PHASH ").append(ts).append('_').append(sha1(ts + " " + p3 + " " + origin));
        return b.toString();
    }

    static String sha1(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-1").digest(s.getBytes("UTF-8"));
            StringBuilder b = new StringBuilder();
            for (byte x : d) b.append(String.format("%02x", x & 0xff));
            return b.toString();
        } catch (Throwable t) { return ""; }
    }

    static final Pattern P_CV = Pattern.compile("\"INNERTUBE_CLIENT_VERSION\":\"([0-9.]+)\"");
    static final Pattern P_VD = Pattern.compile("\"VISITOR_DATA\":\"([^\"]+)\"");

    /** Reads the current WEB client version (+ visitorData when missing) from the youtube.com page. true = got a version. */
    public static boolean refreshVersion(Session s) {
        String html = get(ORIGIN + "/?hl=" + HL + "&gl=" + GL, s == null ? null : s.cookie);
        if (html == null) return false;
        Matcher m = P_CV.matcher(html);
        boolean ok = false;
        if (m.find()) { CV = m.group(1); ok = true; }
        if (s != null && s.visitorData == null) {
            Matcher v = P_VD.matcher(html);
            if (v.find()) s.visitorData = v.group(1);
        }
        return ok;
    }
}
