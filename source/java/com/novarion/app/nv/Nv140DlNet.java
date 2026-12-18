package com.novarion.app.nv;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 1.03 vc40 (worker "dl") — PURE JAVA (no android.* imports, desktop-testable in qa140/dl/).
 * Direct-URL stream resolution for downloads + chunked range download.
 *
 * Verified on VM 2026-12-10 (qa140/dl/probe.py, seq.py, speed.py, Harness):
 *  - VISIONOS 1.02 /player (no cookie, no poToken, no JS n/sig solving) returns plain "url" adaptive formats
 *    144p..2160p (avc1/vp9/av01) + m4a/opus audio; whole files download with 10 MB Range requests (~4 MB/s on VM).
 *  - ANDROID_VR 1.65.10 also returns urls but they 403 after ~1 MB without a GVS PO token -> NOT used.
 *  - IOS/ANDROID = SABR only; TVHTML5/MWEB "Halaman perlu dimuat ulang"; WEB_EMBEDDED "tidak tersedia".
 * This mirrors yt-dlp 2026.12.06 default unauthenticated client (visionos). Client versions copied from the app's own
 * YouTubeClient table (VISIONOS / VISIONOS_0_1).
 */
final class Nv140DlNet {
    private Nv140DlNet() {}

    static final class Client {
        final String name, ver, id, ua, osName, osVer, make, model; final int sdk;
        Client(String name, String ver, String id, String ua, String osName, String osVer, String make, String model) {
            this(name, ver, id, ua, osName, osVer, make, model, 0);
        }
        Client(String name, String ver, String id, String ua, String osName, String osVer, String make, String model, int sdk) {
            this.name = name; this.ver = ver; this.id = id; this.ua = ua; this.osName = osName; this.osVer = osVer; this.make = make; this.model = model; this.sdk = sdk;
        }
        String key() { return name + "/" + ver; }
    }

    static final Client[] CLIENTS = {
        // 247: unduhan hanya VISIONOS -> googlevideo 403 (Blinding Lights, Nova 11:11).
        // ANDROID_VR 1.61.48 = client pemutaran yang terbukti jalan di HP Nova, URL langsung
        // range 206 terverifikasi VM 2026-12-10. VISIONOS tetap cadangan.
        new Client("ANDROID_VR", "1.61.48", "28",
            "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 12; en_US; Quest 3; Build/SQ3A.220605.009.A1; Cronet/132.0.6808.3)",
            "Android", "12", "Oculus", "Quest 3", 32),
        new Client("VISIONOS", "1.02", "101",
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15",
            "visionOS", "26.5.23O471", "Apple", "RealityDevice17,1"),
        // 249: client cadangan ketiga. Terverifikasi VM 2026-12-16 (tanpa akun): status OK,
        // adaptive+progressive URL langsung, Range awal & tengah (>2MB) video/audio/progressive 206.
        new Client("ANDROID", "20.10.38", "3",
            "com.google.android.youtube/20.10.38 (Linux; U; Android 11) gzip",
            "Android", "11", "", "", 30),
        new Client("VISIONOS", "0.1", "101",
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_6) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Safari/605.1.15",
            "VISION_OS", "1.3", "Apple", "RealityDevice14,1"),
    };

    static volatile boolean DBG = false;
    static void dbg(String s) { if (DBG) System.err.println("Nv140DlNet " + s); }

    static final long CHUNK = 10L << 20;
    static String hl = "id", gl = "ID";

    /** Error with an Indonesian message + machine code. */
    static final class DlEx extends IOException {
        final String code;
        DlEx(String code, String msg) { super(msg); this.code = code; }
    }

    // ------------------------------------------------------------------ http
    static HttpURLConnection open(String url, String ua, int timeoutMs) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(timeoutMs); c.setReadTimeout(timeoutMs);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", ua);
        c.setRequestProperty("Accept-Language", hl);
        return c;
    }

    static String readText(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[16384]; int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        in.close();
        return new String(bo.toByteArray(), "UTF-8");
    }

    static volatile String visitor; static volatile long visitorAt;

    static String visitorData() {
        String v = visitor;
        if (v != null && System.currentTimeMillis() - visitorAt < 6 * 3600_000L) return v;
        try {
            HttpURLConnection c = open("https://www.youtube.com/sw.js_data", CLIENTS[0].ua, 15000);
            String t = readText(c.getInputStream());
            if (t.startsWith(")]}'")) t = t.substring(4);
            v = new JSONArray(t).getJSONArray(0).getJSONArray(2).getJSONArray(0).getJSONArray(0).getString(13);
            if (v != null && v.length() > 5) { visitor = v; visitorAt = System.currentTimeMillis(); return v; }
        } catch (Throwable ignored) {}
        return null;
    }

    static JSONObject player(String vid, Client cl) throws Exception {
        JSONObject client = new JSONObject();
        client.put("clientName", cl.name).put("clientVersion", cl.ver).put("hl", hl).put("gl", gl)
              .put("osName", cl.osName).put("osVersion", cl.osVer).put("deviceMake", cl.make).put("deviceModel", cl.model);
        if (cl.sdk > 0) client.put("androidSdkVersion", cl.sdk);
        String vd = visitorData();
        if (vd != null) client.put("visitorData", vd);
        JSONObject body = new JSONObject();
        body.put("context", new JSONObject().put("client", client));
        body.put("videoId", vid).put("contentCheckOk", true).put("racyCheckOk", true);
        HttpURLConnection c = open("https://www.youtube.com/youtubei/v1/player?prettyPrint=false", cl.ua, 20000);
        c.setRequestMethod("POST"); c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("X-YouTube-Client-Name", cl.id);
        c.setRequestProperty("X-YouTube-Client-Version", cl.ver);
        c.setRequestProperty("Origin", "https://www.youtube.com");
        if (vd != null) c.setRequestProperty("X-Goog-Visitor-Id", vd);
        OutputStream os = c.getOutputStream(); os.write(body.toString().getBytes("UTF-8")); os.close();
        int code = c.getResponseCode();
        InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
        if (in == null) throw new DlEx("net", "Server YouTube tidak merespons (" + code + ")");
        return new JSONObject(readText(in));
    }

    // ------------------------------------------------------------------ formats
    static final class Fmt {
        int itag, height, fps, bitrate; long len; String mime, codecs, url, ql; boolean video, hdr, drc, defAudio = true, prog; // 248
        boolean lenEst; // 250: len hasil taksiran bitrate x durasi (itag 18 tanpa contentLength), bukan ukuran pasti
        String container() { return mime != null && mime.endsWith("webm") ? "webm" : "mp4"; }
        String vcodec() { String c = codecs == null ? "" : codecs; if (c.startsWith("avc1")) return "avc1"; if (c.startsWith("vp9") || c.startsWith("vp09")) return "vp9"; if (c.startsWith("av01")) return "av01"; return c; }
    }

    static final class Info {
        String vid, title, channel, thumb; long durMs; boolean live; List<Fmt> fmts = new ArrayList<Fmt>(); Client client; long at;
    }

    static final Map<String, Info> CACHE = new HashMap<String, Info>();

    static Fmt parseFmt(JSONObject f) {
        if (!f.has("url")) return null; // signatureCipher -> unusable without JS (never seen for VISIONOS)
        Fmt m = new Fmt();
        m.itag = f.optInt("itag"); m.url = f.optString("url");
        String mt = f.optString("mimeType", "");
        int sc = mt.indexOf(';');
        m.mime = sc > 0 ? mt.substring(0, sc).trim() : mt;
        int q1 = mt.indexOf('"'), q2 = mt.lastIndexOf('"');
        m.codecs = q1 >= 0 && q2 > q1 ? mt.substring(q1 + 1, q2) : "";
        m.video = m.mime.startsWith("video/");
        m.height = f.optInt("height", 0); m.fps = f.optInt("fps", 0); m.bitrate = f.optInt("bitrate", 0);
        try { m.len = Long.parseLong(f.optString("contentLength", "0")); } catch (Throwable t) { m.len = 0; }
        if (m.len <= 0 && m.bitrate > 0) { // 250: format progressive (itag 18) tidak memberi contentLength
            long durMs = 0;
            try { durMs = Long.parseLong(f.optString("approxDurationMs", "0")); } catch (Throwable t) { durMs = 0; }
            if (durMs > 0) { m.len = m.bitrate * durMs / 8000L; m.lenEst = true; }
        }
        m.ql = f.optString("qualityLabel", "");
        m.hdr = m.ql.contains("HDR") || m.codecs.startsWith("vp09.02");
        JSONObject ci = f.optJSONObject("colorInfo");
        if (ci != null && ci.optString("transferCharacteristics", "").contains("2084")) m.hdr = true;
        m.drc = f.optBoolean("isDrc", false);
        JSONObject at = f.optJSONObject("audioTrack");
        if (at != null) m.defAudio = at.optBoolean("audioIsDefault", false);
        return m;
    }

    /** Parse a /player response; null if it has no usable direct video+audio formats. */
    static Info parse(String vid, JSONObject j, Client cl) throws Exception { return parse(vid, j, cl, false); }

    static Info parse(String vid, JSONObject j, Client cl, boolean allowProgOnly) throws Exception {
        JSONObject vd = j.optJSONObject("videoDetails");
        JSONObject sd = j.optJSONObject("streamingData");
        if (sd == null) return null;
        Info in = new Info(); in.vid = vid; in.client = cl; in.at = System.currentTimeMillis();
        if (vd != null) {
            in.title = vd.optString("title"); in.channel = vd.optString("author");
            try { in.durMs = Long.parseLong(vd.optString("lengthSeconds", "0")) * 1000L; } catch (Throwable ignored) {}
            JSONObject th = vd.optJSONObject("thumbnail");
            JSONArray ta = th == null ? null : th.optJSONArray("thumbnails");
            if (ta != null && ta.length() > 0) in.thumb = ta.getJSONObject(ta.length() - 1).optString("url");
        }
        JSONArray pf = sd.optJSONArray("formats"); // 248: progressive (video+audio) untuk fallback
        if (pf != null) for (int i = 0; i < pf.length(); i++) { Fmt f = parseFmt(pf.getJSONObject(i)); if (f != null) { f.prog = true; in.fmts.add(f); } }
        JSONArray af = sd.optJSONArray("adaptiveFormats");
        if (af != null) for (int i = 0; i < af.length(); i++) { Fmt f = parseFmt(af.getJSONObject(i)); if (f != null) in.fmts.add(f); }
        boolean hasV = false, hasA = false, hasProg = false;
        for (Fmt f : in.fmts) { if (f.prog) { hasProg = true; continue; } if (f.video) hasV = true; else hasA = true; } // 248
        if ((!hasV || !hasA) && !(allowProgOnly && hasProg)) return null; // 250
        return in;
    }

    // 249: buktikan URL benar bisa diambil, bukan cuma formatnya ada. Tanpa PO token,
    // googlevideo bisa melayani ~1MB pertama lalu 403 (terbukti ANDROID_VR 1.65.10 di VM
    // 2026-12-16: audio tengah 403, progressive 403 langsung), jadi probe di offset >1MB.
    // Return 1 = bisa (200/206), -1 = ditolak server (401/403/410), 0 = tidak tahu (jaringan).
    static int probeUrl(String url, String ua, long len) {
        if (url == null || url.length() == 0) return -1;
        long start = len > 1_300_000L ? 1_200_000L : 0L;
        HttpURLConnection c = null;
        try {
            c = open(url, ua, 15000);
            c.setRequestProperty("Range", "bytes=" + start + "-" + (start + 65535L));
            int code = c.getResponseCode();
            if (code == 401 || code == 403 || code == 410) return -1;
            if (code == 200 || code == 206) {
                InputStream in = c.getInputStream();
                byte[] b = new byte[8192]; int n = in.read(b); in.close();
                return n > 0 ? 1 : 0;
            }
            return 0;
        } catch (Throwable t) { return 0; }
        finally { if (c != null) try { c.disconnect(); } catch (Throwable ignored) {} }
    }

    /** Probe satu video + satu audio representatif dari Info. -1 bila salah satu ditolak. */
    static int probeInfo(Info in) {
        Fmt v = null, a = null;
        for (Fmt f : in.fmts) {
            if (f.prog) continue;
            if (f.video && f.height > 0 && f.height <= 1080 && (v == null || f.height > v.height)) v = f;
            if (!f.video && !f.drc && (a == null || f.bitrate > a.bitrate)) a = f;
        }
        if (v == null) for (Fmt f : in.fmts) if (!f.prog && f.video) { v = f; break; }
        if (v == null || a == null) return -1;
        int pv = probeUrl(v.url, in.client.ua, v.len);
        if (pv < 0) return -1;
        int pa = probeUrl(a.url, in.client.ua, a.len);
        if (pa < 0) return -1;
        return (pv > 0 && pa > 0) ? 1 : 0;
    }

    /** Resolve direct formats. fresh=true skips the 10-minute cache (used after a 403). */
    static Info resolve(String vid, boolean fresh) throws DlEx { return resolve(vid, fresh, (java.util.Set<String>) null); }

    /** skipKey = client yang URL-nya baru saja 403; coba client lain dulu. */
    static Info resolve(String vid, boolean fresh, String skipKey) throws DlEx {
        java.util.Set<String> skip = null;
        if (skipKey != null) { skip = new java.util.HashSet<String>(); skip.add(skipKey); }
        return resolve(vid, fresh, skip);
    }

    /** skip = kunci "NAMA/versi" atau nama client saja yang sudah terbukti ditolak; jangan diulang. */
    static Info resolve(String vid, boolean fresh, java.util.Set<String> skip) throws DlEx {
        if (!fresh) synchronized (CACHE) {
            Info i = CACHE.get(vid);
            if (i != null && System.currentTimeMillis() - i.at < 10 * 60_000L
                    && (skip == null || !(skip.contains(i.client.key()) || skip.contains(i.client.name)))) return i;
        }
        String lastReason = null; boolean net = false; boolean rejected = false;
        for (Client cl : CLIENTS) {
            if (skip != null && (skip.contains(cl.key()) || skip.contains(cl.name))) continue;
            try {
                JSONObject j = player(vid, cl);
                JSONObject ps = j.optJSONObject("playabilityStatus");
                String st = ps == null ? "" : ps.optString("status");
                JSONObject vd = j.optJSONObject("videoDetails");
                if (vd != null && (vd.optBoolean("isLive") || vd.optBoolean("isUpcoming")))
                    throw new DlEx("live", Nv105T.t("tx152_yt_livedl"));
                if (!"OK".equals(st)) { dbg(cl.ver + " status " + st); lastReason = ps == null ? null : ps.optString("reason", null); continue; }
                Info in = parse(vid, j, cl);
                if (in == null) continue;
                // 249: format ada != URL bisa diambil. Client yang URL-nya ditolak (403/PO token)
                // jangan dikembalikan sebagai sukses; lanjut client berikutnya.
                if (probeInfo(in) < 0) { dbg(cl.key() + " url ditolak"); rejected = true; continue; }
                synchronized (CACHE) { CACHE.put(vid, in); }
                return in;
            } catch (DlEx e) { throw e; }
            catch (java.net.UnknownHostException e) { net = true; }
            catch (java.net.SocketTimeoutException e) { net = true; }
            catch (Throwable t) { dbg(cl.name + " " + cl.ver + ": " + t); if (DBG) t.printStackTrace(); /* try next client */ }
        }
        if (net) throw new DlEx("net", Nv105T.t("tx152_yt_nonet"));
        if (rejected) throw new DlEx("rules", "YouTube menolak stream video ini dari semua jalur yang dicoba. Coba lagi nanti.");
        if (lastReason != null && lastReason.length() > 0) throw new DlEx("rules", "Video tidak bisa diunduh: " + lastReason);
        throw new DlEx("parse", Nv105T.t("tx152_yt_dlrestr"));
    }

    // ------------------------------------------------------------------ quality picks
    static final class Pick {
        int height, fps; Fmt v, a; boolean webm; String label; long bytes;
        String ext() { return webm ? "webm" : "mp4"; }
        String mimeOut() { return webm ? "video/webm" : "video/mp4"; }
    }

    static final int[] HEIGHTS = {1440, 1080, 720, 480, 360, 240, 144};

    static Fmt bestVideo(List<Fmt> fs, int h, String codec, String container) {
        Fmt best = null;
        for (Fmt f : fs) {
            if (f.prog || !f.video || f.hdr || f.height != h || !codec.equals(f.vcodec()) || !container.equals(f.container())) continue; // 248
            if (best == null || f.fps > best.fps || (f.fps == best.fps && f.bitrate > best.bitrate)) best = f;
        }
        return best;
    }

    static Fmt bestAudio(List<Fmt> fs, String container) {
        Fmt best = null;
        for (Fmt f : fs) {
            if (f.prog || f.video || f.drc || !container.equals(f.container())) continue; // 248
            if (container.equals("mp4") && !f.codecs.startsWith("mp4a")) continue;
            if (container.equals("webm") && !f.codecs.startsWith("opus")) continue;
            if (best == null || (f.defAudio && !best.defAudio) || (f.defAudio == best.defAudio && f.bitrate > best.bitrate)) best = f;
        }
        return best;
    }

    /**
     * One pick per height, best first. <=1080p: H.264 mp4 + AAC m4a -> MP4 (plays everywhere).
     * 1440p (2K): YouTube has no H.264 -> VP9 webm + Opus -> WebM (MediaMuxer WebM+Opus needs API 29).
     * If a height has no H.264 (rare), VP9+Opus WebM is used when webmOk.
     */
    static List<Pick> picks(Info in, boolean webmOk) {
        List<Pick> out = new ArrayList<Pick>();
        Fmt aMp4 = bestAudio(in.fmts, "mp4"), aWebm = bestAudio(in.fmts, "webm");
        for (int h : HEIGHTS) {
            Pick p = null;
            Fmt v = h <= 1080 ? bestVideo(in.fmts, h, "avc1", "mp4") : null;
            if (v != null && aMp4 != null) { p = new Pick(); p.v = v; p.a = aMp4; p.webm = false; }
            else if (webmOk && aWebm != null) {
                Fmt w = bestVideo(in.fmts, h, "vp9", "webm");
                if (w != null) { p = new Pick(); p.v = w; p.a = aWebm; p.webm = true; }
            }
            if (p == null) continue;
            p.height = h; p.fps = p.v.fps;
            String base = h + "p" + (p.fps > 30 ? String.valueOf(p.fps) : "");
            p.label = h == 1440 ? "2K (" + base + ")" : base;
            p.bytes = (p.v.len > 0 && p.a.len > 0) ? p.v.len + p.a.len : -1;
            out.add(p);
        }
        return out;
    }

    // 248: format progressive terbaik (sudah ada audio) <= maxH, untuk fallback bila mux tanpa suara
    static Fmt bestProgressive(Info in, int maxH) {
        Fmt best = null;
        for (Fmt f : in.fmts) {
            if (!f.prog || f.height <= 0 || f.height > Math.max(360, maxH)) continue;
            if (best == null || f.height > best.height
                    || (f.height == best.height && "mp4".equals(f.container()) && !"mp4".equals(best.container()))
                    || (f.height == best.height && f.container().equals(best.container()) && f.bitrate > best.bitrate)) best = f; // 250
        }
        return best;
    }

    /**
     * 250: cari format progressive dari client LAIN. Fallback lama hanya melihat
     * Info yang sama; padahal VISIONOS tidak memberi format progressive sama
     * sekali (formats=[]) sedangkan ANDROID_VR/ANDROID memberi itag 18 — jadi
     * bila resolve jatuh ke VISIONOS, fallback mati sebelum dicoba. Di sini
     * semua client yang belum dicoba ditanya, URL progressive-nya di-probe
     * (probe adaptive tidak relevan: yang dipakai file progressive-nya).
     * Hasil tidak di-cache agar tidak meracuni resolve adaptive berikutnya.
     */
    static Info resolveProgressive(String vid, int maxH, java.util.Set<String> skip) {
        for (Client cl : CLIENTS) {
            if (skip != null && (skip.contains(cl.key()) || skip.contains(cl.name))) continue;
            try {
                JSONObject j = player(vid, cl);
                JSONObject ps = j.optJSONObject("playabilityStatus");
                if (!"OK".equals(ps == null ? "" : ps.optString("status"))) continue;
                Info in = parse(vid, j, cl, true);
                if (in == null) continue;
                Fmt prog = bestProgressive(in, maxH);
                if (prog == null) continue;
                if (probeUrl(prog.url, cl.ua, prog.len) < 0) { dbg(cl.key() + " progressive ditolak"); continue; }
                return in;
            } catch (Throwable t) { dbg(cl.key() + " progressive: " + t); }
        }
        return null;
    }

    static Fmt find(Info in, int itag) {
        for (Fmt f : in.fmts) if (f.itag == itag && !f.drc) return f;
        for (Fmt f : in.fmts) if (f.itag == itag) return f;
        return null;
    }

    // ------------------------------------------------------------------ download
    interface Prog { void on(long done, long total); }

    static void checkCancel(AtomicBoolean c) throws DlEx { if (c != null && c.get()) throw new DlEx("cancel", Nv105T.t("tx152_yt_cancel")); }

    /**
     * Sequential 10 MB Range download of one format into out (overwritten). Retries each chunk 4x;
     * a 403/410 re-resolves the video once per chunk (fresh URL for the same itag) and continues at the same offset.
     */
    static void fetch(String vid, Fmt f0, String ua, File out, AtomicBoolean cancel, Prog p) throws IOException {
        fetch(vid, f0, ua, null, out, cancel, p);
    }

    static void fetch(String vid, Fmt f0, String ua0, String clientKey, File out, AtomicBoolean cancel, Prog p) throws IOException {
        Fmt f = f0;
        String ua = ua0; String curClient = clientKey;
        java.util.Set<String> tried = new java.util.HashSet<String>(); // 249: client yang sudah 403 jangan diulang (dulu VR->VISION->VR...)
        long chunk = CHUNK;
        long total = f.len, pos = 0;
        boolean exact = f.len > 0 && !f.lenEst; // 250: ukuran pasti vs taksiran (itag 18)
        boolean eof = false;
        int refreshes = 0;
        byte[] buf = new byte[65536];
        FileOutputStream fo = new FileOutputStream(out, false);
        try {
            while (!eof && (total <= 0 || pos < total)) {
                checkCancel(cancel);
                long end = total > 0 ? Math.min(total, pos + chunk) - 1 : pos + chunk - 1; // 250: selalu Range per chunk, juga bila ukuran belum diketahui
                int attempt = 0; boolean refreshedThisChunk = false;
                while (true) {
                    checkCancel(cancel);
                    HttpURLConnection c = null;
                    try {
                        c = open(f.url, ua, 30000);
                        c.setRequestProperty("Range", "bytes=" + pos + "-" + end);
                        int code = c.getResponseCode();
                        if (code == 403 || code == 410 || code == 401 || (code == 200 && pos > 0)) {
                            // 247: range besar tanpa PO token bisa 403 di tengah; coba range
                            // kecil dulu pada URL yang sama, baru ganti client/URL segar.
                            // 249: 200 di pos>0 = Range diabaikan, sama-sama harus ganti client.
                            if (code != 200 && chunk > (1L << 20)) { chunk = 1L << 20; if (total > 0) end = Math.min(total, pos + chunk) - 1; continue; }
                            if (refreshedThisChunk || refreshes >= CLIENTS.length) throw new DlEx("rules", "YouTube menolak unduhan (" + code + "). Coba lagi nanti.");
                            refreshedThisChunk = true; refreshes++;
                            if (curClient != null) tried.add(curClient);
                            Info ni = resolve(vid, true, tried);
                            Fmt nf = find(ni, f.itag);
                            if (nf == null) throw new DlEx("parse", Nv105T.t("tx152_yt_qgone"));
                            f = nf; ua = ni.client.ua; curClient = ni.client.key();
                            if (!exact && nf.len > 0) { total = nf.len; exact = !nf.lenEst; }
                            if (total > 0) end = Math.min(total, pos + chunk) - 1;
                            continue;
                        }
                        if (code == 416 && pos > 0) { total = pos; exact = true; eof = true; break; } // 250: taksiran ukuran kelebihan, file sebenarnya habis di sini
                        if (code >= 400) throw new IOException("HTTP " + code);
                        if (code == 206) { // 250: ukuran pasti dari Content-Range
                            String cr = c.getHeaderField("Content-Range");
                            if (cr != null) {
                                int slash = cr.lastIndexOf('/');
                                if (slash > 0) try {
                                    long t = Long.parseLong(cr.substring(slash + 1).trim());
                                    if (t > 0) { total = t; exact = true; }
                                } catch (Throwable ignored) {}
                            }
                        }
                        InputStream in = c.getInputStream();
                        long got = 0; int n;
                        while ((n = in.read(buf)) > 0) {
                            fo.write(buf, 0, n); pos += n; got += n;
                            if (p != null) p.on(pos, total);
                            if (cancel != null && cancel.get()) { try { in.close(); } catch (Throwable ignored) {} checkCancel(cancel); }
                        }
                        in.close();
                        if (code == 200 && pos > 0 && got > 0 && !exact) { total = pos; exact = true; eof = true; break; } // 250: Range diabaikan, seluruh file sudah terbaca
                        if (total <= 0) { total = pos; exact = true; break; }
                        if (pos > end) break;          // chunk complete
                        if (got == 0) throw new IOException("empty");
                        // short read: continue the same chunk from pos
                        end = Math.min(total, pos + chunk) - 1;
                    } catch (DlEx e) {
                        throw e;
                    } catch (IOException e) {
                        if (++attempt > 4) {
                            if (e instanceof java.net.UnknownHostException) throw new DlEx("net", Nv105T.t("tx152_yt_nonet"));
                            throw new DlEx("net", Nv105T.t("tx152_yt_lost"));
                        }
                        try { Thread.sleep(1000L << Math.min(3, attempt - 1)); } catch (InterruptedException ie) { throw new DlEx("cancel", Nv105T.t("tx152_yt_cancel")); }
                        end = Math.min(total, pos + chunk) - 1;
                    } finally {
                        if (c != null) try { c.disconnect(); } catch (Throwable ignored) {}
                    }
                }
                if (total <= 0) break;
            }
        } finally {
            try { fo.close(); } catch (Throwable ignored) {}
        }
        if (exact && total > 0 && out.length() != total) throw new DlEx("net", Nv105T.t("tx152_yt_incomplete")); // 250: hanya ukuran pasti yang dicek persis
    }

    static void fetchUrl(String url, String ua, File out) throws IOException {
        HttpURLConnection c = open(url, ua, 20000);
        if (c.getResponseCode() >= 400) throw new IOException("HTTP " + c.getResponseCode());
        InputStream in = c.getInputStream();
        FileOutputStream fo = new FileOutputStream(out);
        try { byte[] b = new byte[16384]; int n; while ((n = in.read(b)) > 0) fo.write(b, 0, n); }
        finally { fo.close(); in.close(); c.disconnect(); }
    }
}
