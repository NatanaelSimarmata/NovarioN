package com.novarion.app.nv;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 1.04 vc41 worker "watch": captions (CC) for the watch page. Pure Java + org.json (also runs in qa141/watch harness).
 * Tracks come from the same unauthenticated /player response the player already uses
 * (captions.playerCaptionsTracklistRenderer.captionTracks; VM 2026-12-10: ANDROID_VR + VISIONOS both return them and the
 * baseUrl is fetchable without cookie/poToken). Cues are fetched as fmt=json3 (srv3/xml parsed as fallback) and drawn by
 * our own TextView (no media3-ui / text renderer in the app). Never throws.
 */
final class Nv140WtCc {
    private Nv140WtCc() {}

    static final class Track {
        String name, lang, url; boolean asr;
        String tlang;                       // 1.23 vc23: auto-translated copy (timedtext &tlang=)
        List<String[]> tls;                 // 1.23 vc23: translationLanguages of the video {code, name} (shared by its tracks)
        boolean translatable = true;
    }
    static final class Cue { long s, e; String t; }

    /** Remembered language of this app session (re-applied to the next video if it has a track in that language). */
    static volatile String sessionLang; static volatile boolean sessionAsr;

    static List<Track> tracks(JSONObject player) {
        List<Track> out = new ArrayList<Track>();
        try {
            JSONObject r = player.optJSONObject("captions");
            r = r == null ? null : r.optJSONObject("playerCaptionsTracklistRenderer");
            JSONArray a = r == null ? null : r.optJSONArray("captionTracks");
            if (a == null) return out;
            List<String[]> tls = new ArrayList<String[]>();          // 1.23 vc23: languages YouTube can auto-translate into
            JSONArray tl = r.optJSONArray("translationLanguages");
            if (tl != null) for (int i = 0; i < tl.length(); i++) {
                JSONObject o = tl.optJSONObject(i); if (o == null) continue;
                String code = o.optString("languageCode", "");
                if (code.length() == 0) continue;
                String nm = text(o.opt("languageName"));
                tls.add(new String[]{code, nm == null ? code : nm});
            }
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i); if (o == null) continue;
                String u = o.optString("baseUrl", null);
                if (u == null || u.length() == 0) continue;
                if (u.startsWith("/")) u = "https://www.youtube.com" + u;
                Track t = new Track();
                t.url = u; t.lang = o.optString("languageCode", "");
                t.asr = "asr".equals(o.optString("kind", ""));
                t.name = text(o.opt("name"));
                t.tls = tls;
                t.translatable = o.optBoolean("isTranslatable", true);
                if (t.name == null || t.name.length() == 0) t.name = t.lang + (t.asr ? " (otomatis)" : "");
                out.add(t);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    static String text(Object o) {
        if (!(o instanceof JSONObject)) return null;
        JSONObject j = (JSONObject) o;
        String s = j.optString("simpleText", null);
        if (s != null) return s;
        JSONArray r = j.optJSONArray("runs");
        if (r == null) return null;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < r.length(); i++) { JSONObject x = r.optJSONObject(i); if (x != null) b.append(x.optString("text", "")); }
        return b.toString();
    }

    /** Best track for the remembered session language (manual before auto-generated), else null. */
    static Track pick(List<Track> ts, String lang, boolean asr) {
        if (ts == null || lang == null) return null;
        Track any = null;
        for (Track t : ts) if (lang.equals(t.lang)) { if (t.asr == asr) return t; if (any == null) any = t; }
        return any;
    }

    static String json3Url(String base) {
        String u = base.replaceAll("([?&])fmt=[^&]*&?", "$1");
        if (u.endsWith("&") || u.endsWith("?")) u = u.substring(0, u.length() - 1);
        return u + (u.contains("?") ? "&" : "?") + "fmt=json3";
    }

    /** Blocking: download + parse the cues of a track (null on failure). */
    static List<Cue> load(Track t, String ua) {
        if (t == null || t.url == null) return null;
        String body = get(json3Url(t.url), ua);
        if (body == null) body = get(t.url, ua);
        if (body == null) return null;
        List<Cue> c = parse(body);
        return c;
    }

    static List<Cue> parse(String body) {
        String b = body.trim();
        List<Cue> c = b.startsWith("{") ? parseJson3(b) : parseXml(b);
        Collections.sort(c, new Comparator<Cue>() { public int compare(Cue x, Cue y) { return x.s < y.s ? -1 : x.s > y.s ? 1 : 0; } });
        return c;
    }

    static List<Cue> parseJson3(String body) {
        List<Cue> out = new ArrayList<Cue>();
        try {
            JSONArray ev = new JSONObject(body).optJSONArray("events");
            if (ev == null) return out;
            for (int i = 0; i < ev.length(); i++) {
                JSONObject e = ev.optJSONObject(i); if (e == null) continue;
                JSONArray segs = e.optJSONArray("segs"); if (segs == null) continue;
                StringBuilder sb = new StringBuilder();
                for (int k = 0; k < segs.length(); k++) { JSONObject s = segs.optJSONObject(k); if (s != null) sb.append(s.optString("utf8", "")); }
                String t = sb.toString().trim();
                if (t.length() == 0) continue;
                Cue c = new Cue();
                c.s = e.optLong("tStartMs", 0); c.e = c.s + Math.max(500, e.optLong("dDurationMs", 2000)); c.t = t;
                out.add(c);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    static final Pattern P3 = Pattern.compile("<p\\s+([^>]*)>(.*?)</p>", Pattern.DOTALL);
    static final Pattern P1 = Pattern.compile("<text\\s+([^>]*)>(.*?)</text>", Pattern.DOTALL);
    static final Pattern ATT = Pattern.compile("(\\w+)=\"([^\"]*)\"");

    static List<Cue> parseXml(String body) {
        List<Cue> out = new ArrayList<Cue>();
        try {
            boolean f3 = body.contains("<p ");
            Matcher m = (f3 ? P3 : P1).matcher(body);
            while (m.find()) {
                Matcher a = ATT.matcher(m.group(1));
                double t = -1, d = 2;
                while (a.find()) {
                    String k = a.group(1), v = a.group(2);
                    try {
                        if (f3 && "t".equals(k)) t = Double.parseDouble(v);
                        else if (f3 && "d".equals(k)) d = Double.parseDouble(v);
                        else if (!f3 && "start".equals(k)) t = Double.parseDouble(v) * 1000;
                        else if (!f3 && "dur".equals(k)) d = Double.parseDouble(v) * 1000;
                    } catch (Throwable ignored) {}
                }
                if (t < 0) continue;
                String txt = unescape(m.group(2).replaceAll("<[^>]+>", "")).trim();
                if (txt.length() == 0) continue;
                Cue c = new Cue(); c.s = (long) t; c.e = (long) (t + Math.max(500, d)); c.t = txt;
                out.add(c);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    static String unescape(String s) {
        String r = s.replace("&amp;#39;", "'").replace("&#39;", "'").replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ");
        Matcher m = Pattern.compile("&#(\\d+);").matcher(r);
        StringBuffer sb = new StringBuffer();
        while (m.find()) { try { m.appendReplacement(sb, Matcher.quoteReplacement(new String(Character.toChars(Integer.parseInt(m.group(1)))))); } catch (Throwable t) { m.appendReplacement(sb, ""); } }
        m.appendTail(sb);
        return sb.toString().replace("&amp;", "&");
    }

    /** Text shown at position ms (active cues, last two lines), "" when none. */
    static String at(List<Cue> cues, long ms) {
        if (cues == null || cues.isEmpty()) return "";
        StringBuilder b = new StringBuilder();
        int lo = 0, hi = cues.size() - 1, start = cues.size();
        while (lo <= hi) { int mid = (lo + hi) >>> 1; if (cues.get(mid).s <= ms) lo = mid + 1; else hi = mid - 1; }
        start = lo;   // first cue starting after ms
        List<String> act = new ArrayList<String>();
        for (int i = Math.max(0, start - 8); i < start; i++) { Cue c = cues.get(i); if (c.s <= ms && ms < c.e) act.add(c.t); }
        for (int i = Math.max(0, act.size() - 2); i < act.size(); i++) { if (b.length() > 0) b.append('\n'); b.append(act.get(i)); }
        return b.toString();
    }

    static String get(String url, String ua) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(12000); c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent", ua == null ? "Mozilla/5.0" : ua);
            c.setRequestProperty("Accept-Encoding", "gzip");
            if (c.getResponseCode() / 100 != 2) return null;
            InputStream in = c.getInputStream();
            if ("gzip".equalsIgnoreCase(c.getContentEncoding())) in = new GZIPInputStream(in);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384]; int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            String s = bo.toString("UTF-8");
            return s.length() == 0 ? null : s;
        } catch (Throwable t) { return null; }
        finally { if (c != null) try { c.disconnect(); } catch (Throwable ignored) {} }
    }
}
