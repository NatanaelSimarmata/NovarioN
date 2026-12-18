package com.novarion.app.nv;

import android.content.Context;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 1.03 vc40 worker "player": PLAYBACK stream resolution (own path, separate from the download worker).
 *
 * Unauthenticated InnerTube /player with app clients that hand out DIRECT googlevideo URLs (no signature cipher,
 * no poToken, no JS player): ANDROID_VR first, VISIONOS second (both verified on the VM 2026-12-10 for a normal
 * video: 27 direct formats, 144p..2160p, audio itag 139/140). Live: ANDROID_VR / ANDROID (+visitorData) return
 * streamingData.hlsManifestUrl (verified on the VM for a live video). The request never asks for ads and
 * ad keys (adPlacements/playerAds/adSlots) are ignored; none came back in the VM probes anyway.
 * All blocking (call off the main thread), never throws.
 */
final class Nv140PlRes {
    private Nv140PlRes() {}
    static final String TAG = "Nv140Pl";

    /** One playable stream (direct URL). */
    static final class Fmt {
        int itag; String url; String mime; String codecs; int width, height, fps, bitrate; long len = -1; boolean audio; boolean progressive;
        String qualityLabel;
        /** "p" value as YouTube labels it (min side), e.g. 1080 for a 1920x1080 or a 1080x1920 short. */
        int p() { int a = Math.min(width, height); if (a <= 0) a = height; return a; }
        String decoderMime() {
            String c = codecs == null ? "" : codecs.toLowerCase(Locale.US);
            if (audio) return c.startsWith("opus") ? "audio/opus" : "audio/mp4a-latm";
            if (c.startsWith("avc1")) return "video/avc";
            if (c.startsWith("av01")) return "video/av01";
            if (c.startsWith("vp9") || c.startsWith("vp09")) return "video/x-vnd.on2.vp9";
            return "video/avc";
        }
        boolean webm() { return mime != null && mime.contains("webm"); }
    }

    /** One quality choice in the picker (a video stream, paired with the best audio when video-only). */
    static final class Quality {
        int p; int fps; String label; Fmt video; Fmt audio; // audio == null -> progressive (muxed)
    }

    static final class Streams {
        String videoId, client, ua, title; long durationMs; boolean live; String hls; String err;
        int dvrFlag = -1;                 // 1.23 r2: videoDetails.isLiveDvrEnabled (-1 unknown, 0 false, 1 true)
        List<Quality> qualities = new ArrayList<Quality>();   // best first
        Fmt bestAudio;
        List<Nv140WtCc.Track> captions = new ArrayList<Nv140WtCc.Track>();   // vc41 watch: CC tracks (may be empty)
        long resolvedAt = System.currentTimeMillis(); long expiresInSec = 21540;
        boolean ok() { return err == null && (hls != null || !qualities.isEmpty()); }
        boolean stale() { return System.currentTimeMillis() - resolvedAt > Math.max(60, expiresInSec - 600) * 1000L; }
    }

    // ------------------------------------------------------------------ clients (values as in the app's own innertubex YouTubeClient table)
    static final class Client {
        final String name, idHeader, version, ua; final String[] extra;
        Client(String name, String idHeader, String version, String ua, String... extra) { this.name = name; this.idHeader = idHeader; this.version = version; this.ua = ua; this.extra = extra; }
    }
    /* VM probe 2026-12-10 (qa140/player/probe.py): ANDROID_VR 1.61.48 URLs served 206 for the start, the middle and an
       open-ended range of the 720p/1080p video and the m4a audio; ANDROID_VR 1.65.10 URLs served the first 64 KB but
       403 for the middle -> 1.65 is NOT used for VOD streams (only for live HLS, where it returned hlsManifestUrl). */
    static final Client VR = new Client("ANDROID_VR", "28", "1.61.48",
            "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 12; en_US; Quest 3; Build/SQ3A.220605.009.A1; Cronet/132.0.6808.3)",
            "deviceMake", "Oculus", "deviceModel", "Quest 3", "androidSdkVersion", "32", "osName", "Android", "osVersion", "12");
    static final Client VR165 = new Client("ANDROID_VR", "28", "1.65.10",
            "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            "deviceMake", "Oculus", "deviceModel", "Quest 3", "androidSdkVersion", "32", "osName", "Android", "osVersion", "12L");
    static final Client VISION = new Client("VISIONOS", "101", "1.02",
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15",
            "deviceMake", "Apple", "deviceModel", "RealityDevice17,1", "osName", "visionOS", "osVersion", "26.5.23O471");
    static final Client ANDROID = new Client("ANDROID", "3", "20.10.38",
            "com.google.android.youtube/20.10.38 (Linux; U; Android 11) gzip",
            "androidSdkVersion", "30", "osName", "Android", "osVersion", "11");
    static final Client IOS = new Client("IOS", "5", "21.26.4",
            "com.google.ios.youtube/21.26.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            "deviceMake", "Apple", "deviceModel", "iPhone16,2", "osName", "iPhone", "osVersion", "18.3.2.22D82");

    static final String WEB_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    static volatile String visitorData; static volatile long visitorAt;

    /** visitorData from https://www.youtube.com/sw.js_data (needed for live HLS on VR/VISIONOS; harmless for VOD). */
    static String visitor() {
        String v = visitorData;
        if (v != null && System.currentTimeMillis() - visitorAt < 6 * 3600_000L) return v;
        try {
            String s = get("https://www.youtube.com/sw.js_data", "Mozilla/5.0", null);
            Matcher m = Pattern.compile("\"(Cg[\\w%-]{10,})\"").matcher(s == null ? "" : s);
            if (m.find()) { visitorData = m.group(1); visitorAt = System.currentTimeMillis(); return visitorData; }
        } catch (Throwable t) { Log.w(TAG, "visitor", t); }
        return null;
    }

    static final Map<String, Streams> CACHE = Collections.synchronizedMap(new HashMap<String, Streams>());

    /** Resolve playable streams for videoId (cached until close to expiry). */
    static Streams resolve(Context c, String videoId, boolean fresh) {
        if (videoId == null) { Streams s = new Streams(); s.err = Nv105T.t("tx152_yt_invalid"); return s; }
        if (!fresh) { Streams s = CACHE.get(videoId); if (s != null && s.ok() && !s.stale()) return s; }
        String vd = visitor();
        Streams last = null, hlsVod = null;
        // VOD direct streams: VR(1.61) / VISIONOS. Live HLS: VR165 / ANDROID / VISIONOS (+visitorData). VOD HLS fallback: IOS / any.
        Client[] order = {VR, VISION, VR165, ANDROID, IOS};   // VISIONOS direct URLs also verified by worker dl (10 MB ranges, all 206)
        boolean[] vodDirect = {true, true, false, false, false};
        for (int i = 0; i < order.length; i++) {
            Streams s = tryClient(c, order[i], videoId, vd);
            if (s.err == null) {
                if (s.live) { if (s.hls != null) { CACHE.put(videoId, s); return s; } last = s; continue; }
                if (vodDirect[i] && !s.qualities.isEmpty()) { CACHE.put(videoId, s); return s; }
                if (s.hls != null && hlsVod == null) { s.qualities.clear(); hlsVod = s; }
                if (last == null) last = s;
                if (hlsVod != null && i >= 1) break;    // VR + VISIONOS both failed for direct; HLS is good enough
                continue;
            }
            if (last == null || last.err != null) last = s;
        }
        if (hlsVod != null) { CACHE.put(videoId, hlsVod); return hlsVod; }
        // last resort: core worker's raw /player JSON (WEB with the user's cookie) if it carries direct URLs / HLS
        try {
            Nv140Yt.Res<JSONObject> r = Nv140YtApi.playerJson(c, videoId);
            if (r != null && r.ok && r.v != null) {
                Streams s = parse(videoId, r.v, "WEB(core)", WEB_UA);
                if (s.ok()) { CACHE.put(videoId, s); return s; }
            }
        } catch (Throwable t) { Log.w(TAG, "core fallback", t); }
        if (last == null) { last = new Streams(); last.err = Nv105T.t("tx152_yt_load"); }
        if (last.err == null) last.err = Nv105T.t("tx152_yt_notapp");
        return last;
    }

    static Streams tryClient(Context c, Client cl, String videoId, String vd) {
        Streams s;
        try {
            JSONObject client = new JSONObject();
            client.put("clientName", cl.name).put("clientVersion", cl.version).put("hl", Nv157Yt.hl()).put("gl", Nv157Yt.gl());   // r6-yt
            for (int i = 0; i + 1 < cl.extra.length; i += 2) {
                String k = cl.extra[i], v = cl.extra[i + 1];
                if ("androidSdkVersion".equals(k)) client.put(k, Integer.parseInt(v)); else client.put(k, v);
            }
            if (vd != null) client.put("visitorData", vd);
            JSONObject body = new JSONObject();
            body.put("context", new JSONObject().put("client", client));
            body.put("videoId", videoId).put("contentCheckOk", true).put("racyCheckOk", true);
            Map<String, String> h = new HashMap<String, String>();
            h.put("Content-Type", "application/json");
            h.put("X-YouTube-Client-Name", cl.idHeader);
            h.put("X-YouTube-Client-Version", cl.version);
            h.put("Origin", "https://www.youtube.com");
            if (vd != null) h.put("X-Goog-Visitor-Id", vd);
            String resp = post("https://www.youtube.com/youtubei/v1/player?prettyPrint=false", body.toString(), cl.ua, h);
            if (resp == null) { s = new Streams(); s.err = Nv105T.t("tx152_yt_connfail"); return s; }
            s = parse(videoId, new JSONObject(resp), cl.name, cl.ua);
        } catch (Throwable t) {
            Log.w(TAG, "client " + cl.name, t);
            s = new Streams(); s.err = Nv105T.t("tx152_yt_load");
        }
        return s;
    }

    static int num(String s) { try { return Integer.parseInt(s); } catch (Throwable t) { return 0; } }

    /** Parse a /player JSON. Only formats with a plain "url" are used (signatureCipher ignored); ad keys ignored. */
    static Streams parse(String videoId, JSONObject j, String client, String ua) {
        Streams s = new Streams();
        s.videoId = videoId; s.client = client; s.ua = ua;
        JSONObject ps = j.optJSONObject("playabilityStatus");
        String st = ps == null ? "" : ps.optString("status");
        JSONObject vdt = j.optJSONObject("videoDetails");
        if (vdt != null) {
            s.title = vdt.optString("title", null);
            s.live = vdt.optBoolean("isLive", false);
            if (vdt.has("isLiveDvrEnabled")) s.dvrFlag = vdt.optBoolean("isLiveDvrEnabled", false) ? 1 : 0;
            s.durationMs = num(vdt.optString("lengthSeconds", "0")) * 1000L;
        }
        if (!"OK".equals(st)) {
            String reason = ps == null ? null : ps.optString("reason", null);
            if ("LOGIN_REQUIRED".equals(st) && reason != null && reason.toLowerCase(Locale.ROOT).contains("bot")) reason = Nv105T.t("tx152_yt_verify");
            if ("LIVE_STREAM_OFFLINE".equals(st)) reason = Nv105T.t("tx152_yt_livesoon");
            s.err = reason != null && reason.length() > 0 ? reason : Nv105T.t("tx152_yt_this_no");
            return s;
        }
        JSONObject sd = j.optJSONObject("streamingData");
        if (sd == null) { s.err = Nv105T.t("tx152_yt_this_no"); return s; }
        s.expiresInSec = Math.max(300, num(sd.optString("expiresInSeconds", "21540")));
        String hls = sd.optString("hlsManifestUrl", null);
        if (hls != null && hls.length() > 0) s.hls = hls;
        try { s.captions = Nv140WtCc.tracks(j); } catch (Throwable ignored) {}   // vc41 watch
        if (s.live) return s;            // live: HLS only (adaptive formats of live are SABR/segment based)

        List<Fmt> vids = new ArrayList<Fmt>(), auds = new ArrayList<Fmt>(), prog = new ArrayList<Fmt>();
        collect(sd.optJSONArray("formats"), prog, null, true);
        collect(sd.optJSONArray("adaptiveFormats"), vids, auds, false);
        // audio: prefer m4a (AAC, itag 140) -> any mp4a -> opus webm (251)
        Fmt best = null;
        for (Fmt a : auds) if (a.itag == 140) best = a;
        if (best == null) for (Fmt a : auds) if (!a.webm() && (best == null || a.bitrate > best.bitrate)) best = a;
        if (best == null) for (Fmt a : auds) if (best == null || a.bitrate > best.bitrate) best = a;
        s.bestAudio = best;

        // per p-level pick the best decodable video stream: avc1 > vp9 > av01 (hardware friendliness), mp4 before webm
        Map<String, Quality> byLevel = new HashMap<String, Quality>();
        if (best != null) {
            for (Fmt v : vids) {
                int p = v.p(); if (p <= 0 || p > 1440) continue;
                if (!decodable(v)) continue;
                String key = p + "/" + (v.fps > 30 ? 60 : 30);
                Quality q = byLevel.get(key);
                if (q == null || rank(v) > rank(q.video) || rank(v) == rank(q.video) && v.bitrate > q.video.bitrate) {
                    q = new Quality(); q.p = p; q.fps = v.fps; q.video = v; q.audio = best; byLevel.put(key, q);
                }
            }
        }
        List<Quality> qs = new ArrayList<Quality>(byLevel.values());
        if (qs.isEmpty()) for (Fmt f : prog) { Quality q = new Quality(); q.p = f.p(); q.fps = f.fps; q.video = f; q.audio = null; qs.add(q); }
        Collections.sort(qs, new Comparator<Quality>() { public int compare(Quality a, Quality b) {
            if (a.p != b.p) return b.p - a.p; return b.fps - a.fps; } });
        for (Quality q : qs) q.label = label(q.p, q.fps);
        s.qualities = qs;
        if (qs.isEmpty() && s.hls == null) s.err = Nv105T.t("tx152_yt_fmt");
        return s;
    }

    static String label(int p, int fps) {
        String l = p >= 1440 ? "2K (1440p" : p + "p";
        if (fps > 30) l += fps;
        if (p >= 1440) l += ")";
        return l;
    }

    static int rank(Fmt v) {
        String m = v.decoderMime(); int r;
        if ("video/avc".equals(m)) r = 30; else if (m.endsWith("vp9")) r = 20; else r = 10;
        if (!v.webm()) r += 1;
        return r;
    }

    static void collect(JSONArray a, List<Fmt> vids, List<Fmt> auds, boolean progressive) {
        if (a == null) return;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i); if (o == null) continue;
            String url = o.optString("url", null);
            if (url == null || url.length() == 0) continue;           // signatureCipher -> not usable here
            if (o.has("type") && "FORMAT_STREAM_TYPE_OTF".equals(o.optString("type"))) continue; // OTF needs segment requests
            Fmt f = new Fmt();
            f.itag = o.optInt("itag"); f.url = url; f.progressive = progressive;
            String mt = o.optString("mimeType", "");
            int sc = mt.indexOf(';');
            f.mime = sc > 0 ? mt.substring(0, sc).trim() : mt;
            Matcher m = Pattern.compile("codecs=\"([^\"]+)\"").matcher(mt);
            f.codecs = m.find() ? m.group(1) : "";
            f.width = o.optInt("width"); f.height = o.optInt("height"); f.fps = o.optInt("fps"); f.bitrate = o.optInt("bitrate");
            f.qualityLabel = o.optString("qualityLabel", null);
            try { f.len = Long.parseLong(o.optString("contentLength", "-1")); } catch (Throwable t) { f.len = -1; }
            f.audio = f.mime.startsWith("audio/");
            if (progressive) { vids.add(f); continue; }
            if (f.audio) { if (auds != null) auds.add(f); } else if (f.mime.startsWith("video/")) vids.add(f);
        }
    }

    // ------------------------------------------------------------------ decoder support (hardware or software decoder present)
    static final Map<String, Boolean> DEC = new HashMap<String, Boolean>();
    static synchronized boolean decodable(Fmt v) {
        String mime = v.decoderMime();
        if ("video/avc".equals(mime) && v.p() <= 1080) return true;
        String key = mime + "@" + v.width + "x" + v.height + "@" + v.fps;
        Boolean b = DEC.get(key);
        if (b != null) return b;
        boolean ok = false;
        try {
            MediaCodecInfo[] infos = new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos();
            for (MediaCodecInfo ci : infos) {
                if (ci.isEncoder()) continue;
                for (String t : ci.getSupportedTypes()) {
                    if (!t.equalsIgnoreCase(mime)) continue;
                    try {
                        MediaCodecInfo.VideoCapabilities vc = ci.getCapabilitiesForType(t).getVideoCapabilities();
                        if (vc == null) continue;
                        boolean sz = vc.isSizeSupported(v.width, v.height) || vc.isSizeSupported(v.height, v.width);
                        if (sz && (v.fps <= 0 || vc.areSizeAndRateSupported(v.width, v.height, v.fps) || vc.areSizeAndRateSupported(v.height, v.width, v.fps))) { ok = true; break; }
                    } catch (Throwable ignored) {}
                }
                if (ok) break;
            }
        } catch (Throwable t) { ok = "video/avc".equals(mime); }
        DEC.put(key, ok);
        return ok;
    }

    // ------------------------------------------------------------------ HLS master playlist (manual live quality)
    static final class Variant { int p; String label; String url; int bw;
        String single;                    // 1.23 r4 (live): one-variant master (variant + its AUDIO rendition) when the variant itself is video only
    }

    /** Parse an HLS master playlist into variants (best first). Empty list when it is a media playlist or fails. */
    static List<Variant> variants(String masterUrl, String ua) {
        List<Variant> out = new ArrayList<Variant>();
        try {
            String m = get(masterUrl, ua, null);
            if (m == null || !m.contains("#EXT-X-STREAM-INF")) return out;
            String[] ls = m.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String l = ls[i].trim();
                if (!l.startsWith("#EXT-X-STREAM-INF")) continue;
                String next = null;
                for (int k = i + 1; k < ls.length; k++) { String n = ls[k].trim(); if (n.length() > 0 && !n.startsWith("#")) { next = n; break; } }
                if (next == null) continue;
                Variant v = new Variant();
                Matcher r = Pattern.compile("RESOLUTION=(\\d+)x(\\d+)").matcher(l);
                if (r.find()) v.p = Math.min(num(r.group(1)), num(r.group(2)));
                Matcher b = Pattern.compile("BANDWIDTH=(\\d+)").matcher(l);
                if (b.find()) v.bw = num(b.group(1));
                Matcher fr = Pattern.compile("FRAME-RATE=([\\d.]+)").matcher(l);
                int fps = 0; if (fr.find()) try { fps = (int) Math.round(Double.parseDouble(fr.group(1))); } catch (Throwable ignored) {}
                v.url = next.startsWith("http") ? next : new URL(new URL(masterUrl), next).toString();
                if (v.p <= 0 || v.p > 1440) continue;
                v.label = label(v.p, fps);
                boolean dup = false;
                for (Variant o : out) if (o.p == v.p && o.label.equals(v.label)) { dup = true; if (v.bw > o.bw) { o.url = v.url; o.bw = v.bw; } }
                if (!dup) out.add(v);
            }
            for (Variant v : out) v.single = Nv155LivePure.singleMaster(m, masterUrl, v.url);   // 1.23 r4: null for muxed variants
            Collections.sort(out, new Comparator<Variant>() { public int compare(Variant a, Variant b) { return b.p != a.p ? b.p - a.p : b.bw - a.bw; } });
        } catch (Throwable t) { Log.w(TAG, "variants", t); }
        return out;
    }

    // ------------------------------------------------------------------ tiny HTTP
    static String post(String url, String body, String ua, Map<String, String> h) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(12000); c.setReadTimeout(15000);
            c.setRequestMethod("POST"); c.setDoOutput(true);
            c.setRequestProperty("User-Agent", ua);
            c.setRequestProperty("Accept-Encoding", "gzip");
            if (h != null) for (Map.Entry<String, String> e : h.entrySet()) c.setRequestProperty(e.getKey(), e.getValue());
            OutputStream os = c.getOutputStream(); os.write(body.getBytes("UTF-8")); os.close();
            int code = c.getResponseCode();
            if (code / 100 != 2) { Log.w(TAG, "post " + code); return null; }
            return read(c.getInputStream(), "gzip".equalsIgnoreCase(c.getContentEncoding()));
        } catch (Throwable t) { Log.w(TAG, "post", t); return null; }
        finally { if (c != null) try { c.disconnect(); } catch (Throwable ignored) {} }
    }

    static String get(String url, String ua, String cookie) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(12000); c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent", ua);
            c.setRequestProperty("Accept-Encoding", "gzip");
            if (cookie != null) c.setRequestProperty("Cookie", cookie);
            int code = c.getResponseCode();
            if (code / 100 != 2) return null;
            return read(c.getInputStream(), "gzip".equalsIgnoreCase(c.getContentEncoding()));
        } catch (Throwable t) { Log.w(TAG, "get", t); return null; }
        finally { if (c != null) try { c.disconnect(); } catch (Throwable ignored) {} }
    }

    static String read(InputStream in, boolean gz) throws java.io.IOException {
        if (gz) in = new GZIPInputStream(in);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[16384]; int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        in.close();
        return bo.toString("UTF-8");
    }

    // ------------------------------------------------------------------ YouTube watch history (best effort)
    /**
     * Marks the video as watched on the user's YouTube account (so Histori carries over), the same way yt-dlp's
     * mark_watched does: GET playbackTracking.videostatsPlaybackUrl from an AUTHENTICATED /player response
     * (core's playerJson, WEB + cookie) with ver=2 & a random cpn, sending the cookie. Silent on any failure.
     * Not testable on the VM (needs the user's cookie).
     */
    static void markWatched(Context c, String videoId) {
        try {
            String ck = Nv140YtAuth.cookie(c);
            if (ck == null) return;
            Nv140Yt.Res<JSONObject> r = Nv140YtApi.playerJson(c, videoId);
            if (r == null || !r.ok || r.v == null) return;
            JSONObject pt = r.v.optJSONObject("playbackTracking");
            JSONObject vs = pt == null ? null : pt.optJSONObject("videostatsPlaybackUrl");
            String base = vs == null ? null : vs.optString("baseUrl", null);
            if (base == null || !base.startsWith("https://")) return;
            String abc = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
            StringBuilder cpn = new StringBuilder();
            java.util.Random rnd = new java.security.SecureRandom();
            for (int i = 0; i < 16; i++) cpn.append(abc.charAt(rnd.nextInt(64)));
            String u = base + (base.contains("?") ? "&" : "?") + "ver=2&cpn=" + cpn;
            get(u, WEB_UA, ck);
        } catch (Throwable t) { Log.w(TAG, "markWatched", t); }
    }
}
