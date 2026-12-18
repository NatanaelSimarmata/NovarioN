package com.novarion.app.nv;

import android.os.SystemClock;
import android.util.Log;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * 1.23 vc23 worker "yt" (C5a + C4 live speed): DVR for YouTube live streams on the platform MediaPlayer (the app has no media3-hls).
 *
 * Research (qa152/yt/dvrprobe.py, 3 public live streams, 2026-12-12): the live HLS media playlists only list the newest ~6 segments
 * (30 s), but every segment URL carries ".../sq/<n>/..." and OLDER sequence numbers stay downloadable for the DVR window
 * (sq-60, sq-600 and sq-3000 = 4 h back answered HTTP 200; one stream 404 at 4 h = its window ended earlier).
 *
 * So: (1) discover() reads one variant playlist, derives the segment URL template + newest sq + segment length and finds the oldest
 * available sq with a byte-range binary search (≤ ~14 tiny requests, once per live video).
 * (2) To play from an older point, a tiny loopback HTTP server (127.0.0.1, random port, random per-session token, only playlists —
 * the video segments still come straight from googlevideo) serves a media playlist that starts at the wanted sq and slides
 * forward with the playback position (r1/r2: EVENT type; r3: time-shifted LIVE type, see Nv154LivePure — EVENT lost audio). EVENT made the platform player
 * start at the first listed segment instead of 3 from the end. Speed changes / seeking restart the player at the new sq.
 * (3) At the live edge the normal (proven) live URL is used, unchanged from 1.22.
 * Never throws to callers; on any failure the live stream simply has no DVR bar (as in 1.22).
 */
final class Nv152YtDvr {
    private Nv152YtDvr() {}

    static final String TAG = "Nv152Dvr";
    static final long MAX_BACK_MS = 12L * 3600 * 1000;      // YouTube's DVR window is at most ~12 h
    static final long MIN_DVR_MS = 60000;                    // shorter windows: no DVR bar
    static final int BACK = 40;
    static final int AUDIO_KEY = 1000;                       // 1.23 r4: cache key offset of the audio renditions

    // ================================================================== discovery
    static final class Info {
        String master, ua, masterText;
        List<String> variants = new ArrayList<String>();
        String[] tpl;
        // 1.23 r4 (live): separate AUDIO renditions of the master (VISIONOS live: video-only variants + audio groups), else empty
        List<Nv155LivePure.Audio> audio = new ArrayList<Nv155LivePure.Audio>();
        boolean sepAudio;
        volatile long headSq, oldestSq, headAt;               // headAt = uptime when headSq was measured
        long segMs = 5000;
        boolean ok;

        /** Newest sq now (the live keeps growing between playlist reads). */
        long headNow() {
            long el = SystemClock.uptimeMillis() - headAt;
            long add = segMs > 0 ? Math.max(0, el / segMs) : 0;
            return headSq + Math.min(add, 12);                // never extrapolate more than ~1 min
        }
        /** Live edge time on the sq timeline: end of the newest segment + time since it was read (capped at 1 min). */
        long headMs() { return (headSq + 1) * segMs + Math.min(60000, SystemClock.uptimeMillis() - headAt); }
        long oldestAt;
        /** Oldest playable sq now: a window that does not start at the stream's beginning slides forward with time. */
        long oldestNow() {
            if (oldestSq <= 3) return oldestSq;
            long el = SystemClock.uptimeMillis() - oldestAt;
            return Math.min(headNow() - 3, oldestSq + (segMs > 0 ? el / segMs : 0));
        }
        long oldestMs() { return oldestNow() * segMs; }
        void head(long sq) { if (sq > headSq) { headSq = sq; headAt = SystemClock.uptimeMillis(); } }
    }

    /** Blocking (background thread). null when the stream has no usable DVR. */
    static Info discover(String masterUrl, String ua) {
        try {
            Info in = new Info();
            in.master = masterUrl; in.ua = ua;
            String m = get(masterUrl, ua);
            if (m == null) return null;
            String probe;
            if (m.contains("#EXT-X-STREAM-INF")) {
                in.masterText = m;
                in.variants = Nv152YtPure.masterVariants(m, masterUrl);
                if (in.variants.isEmpty()) return null;
                in.audio = Nv155LivePure.audioGroups(m, masterUrl);           // 1.23 r4
                in.sepAudio = Nv155LivePure.separateAudio(m, masterUrl);
                probe = in.variants.get(0);
            } else { probe = masterUrl; in.variants = Collections.singletonList(masterUrl); }
            Nv152YtPure.Media md = probe.equals(masterUrl) ? Nv152YtPure.parseMedia(m, masterUrl) : Nv152YtPure.parseMedia(get(probe, ua), probe);
            if (md.segs.isEmpty() || md.ended) return null;
            in.tpl = Nv152YtPure.template(md.segs.get(md.segs.size() - 1).url);
            if (in.tpl == null) return null;
            in.segMs = md.segMs();
            in.headSq = md.headSq(); in.headAt = SystemClock.uptimeMillis();
            final String[] tpl = in.tpl; final String fua = ua;
            if (md.spanMs() >= MIN_DVR_MS) {
                // 1.23 r2: the ANDROID_VR 1.65 live playlist is YouTube's DVR playlist ("playlist_type/DVR", verified 2026-12-12:
                // 2905 segments = ~4 h listed) -> the window is read directly, real segment URLs, no probing.
                in.oldestSq = md.firstSq();
            } else {
                long lo = in.headSq - MAX_BACK_MS / in.segMs;
                in.oldestSq = Nv152YtPure.oldest(lo, in.headSq, new Nv152YtPure.Exists() { public boolean at(long sq) { return exists(Nv152YtPure.segUrl(tpl, sq), fua); } });
            }
            in.oldestSq = Math.min(in.headSq, in.oldestSq + 2);  // small margin: the window keeps moving
            in.oldestAt = SystemClock.uptimeMillis();
            in.ok = (in.headSq - in.oldestSq) * in.segMs >= MIN_DVR_MS;
            Log.i(TAG, "dvr sepAudio=" + in.sepAudio + " audioGroups=" + in.audio.size() + " seg=" + in.segMs + " head=" + in.headSq + " oldest=" + in.oldestSq + " ok=" + in.ok);
            return in.ok ? in : null;
        } catch (Throwable t) { Log.w(TAG, "discover", t); return null; }
    }

    static boolean exists(String url, String ua) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000); c.setReadTimeout(8000);
            c.setRequestProperty("User-Agent", ua == null ? "Mozilla/5.0" : ua);
            c.setRequestProperty("Range", "bytes=0-0");
            int code = c.getResponseCode();
            return code == 200 || code == 206;
        } catch (Throwable t) { return false; }
        finally { if (c != null) try { c.disconnect(); } catch (Throwable ignored) {} }
    }

    static String get(String url, String ua) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(10000); c.setReadTimeout(12000);
            c.setRequestProperty("User-Agent", ua == null ? "Mozilla/5.0" : ua);
            c.setRequestProperty("Accept-Encoding", "gzip");
            if (c.getResponseCode() / 100 != 2) return null;
            InputStream in = c.getInputStream();
            if ("gzip".equalsIgnoreCase(c.getContentEncoding())) in = new GZIPInputStream(in);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384]; int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            return bo.toString("UTF-8");
        } catch (Throwable t) { return null; }
        finally { if (c != null) try { c.disconnect(); } catch (Throwable ignored) {} }
    }

    // ================================================================== proxy session
    static final class Session {
        final String token; final Info info; final long startSq; final int variant;   // variant -1 = master (adaptive)
        volatile long playSq;
        volatile boolean playing;                  // 1.23 r3: set by Nv140PlEngine.tickLive
        volatile float speed = 1f;                 // 1.23 r3: playback speed (the time-shifted playlist grows faster while catching up)
        long t0, lastAt, grownMs;                  // 1.23 r3: growth clock, started at the session's first playlist request
        volatile int masterReqs, videoReqs, audioReqs;   // 1.23 r4: what the platform player really fetched (audio watchdog + log)
        final Map<Integer, Object[]> cache = new LinkedHashMap<Integer, Object[]>();   // variant -> {Media, tpl, fetchedAt}
        Session(String token, Info info, long startSq, int variant) { this.token = token; this.info = info; this.startSq = startSq; this.variant = variant; this.playSq = startSq; }

        /** 1.23 r4: the audio renditions are proxied too (r1-r3 dropped them -> video-only variants = no sound behind live). */
        String master() { masterReqs++; return Nv155LivePure.rewriteMaster(info.masterText, info.master, "/d/" + token + "/", variant); }

        /** True when this session's player must fetch an audio rendition playlist from us. */
        boolean expectsAudio() {
            if (!info.sepAudio || info.masterText == null) return false;
            List<String> infs = Nv155LivePure.streamInfs(info.masterText);
            for (int k = 0; k < infs.size(); k++) {
                if (variant >= 0 && k != variant) continue;
                String r = Nv155LivePure.audioRef(infs.get(k));
                if (r != null && Nv155LivePure.find(info.audio, r) != null) return true;
            }
            return false;
        }

        String audioGroup() {
            if (info.masterText == null || variant < 0) return info.sepAudio ? "adaptive" : "-";
            List<String> infs = Nv155LivePure.streamInfs(info.masterText);
            return variant < infs.size() ? String.valueOf(Nv155LivePure.audioRef(infs.get(variant))) : "-";
        }

        synchronized String media(int i) { videoReqs++; return list(i); }

        /** 1.23 r4: audio rendition j, same time-shifted window (same sq numbers) as the video. */
        synchronized String audio(int j) { if (j < 0 || j >= info.audio.size()) return null; audioReqs++; return list(AUDIO_KEY + j); }

        synchronized String list(int i) {
            boolean isA = i >= AUDIO_KEY;
            if (!isA && (i < 0 || i >= info.variants.size())) return null;
            Object[] c = cache.get(i);
            long now = SystemClock.uptimeMillis();
            if (c == null || now - (Long) c[2] > Math.max(1000, info.segMs / 2)) {
                String url = isA ? info.audio.get(i - AUDIO_KEY).url : info.variants.get(i);
                Nv152YtPure.Media md = Nv152YtPure.parseMedia(get(url, info.ua), url);
                if (!md.segs.isEmpty()) {
                    String[] tpl = Nv152YtPure.template(md.segs.get(md.segs.size() - 1).url);
                    c = new Object[]{md, tpl != null ? tpl : info.tpl, now};
                    cache.put(i, c);
                    if (!isA) info.head(md.headSq());
                } else if (c == null) {
                    if (isA) return null;                       // 1.23 r4: never guess an audio URL from the video template
                    c = new Object[]{new Nv152YtPure.Media(), info.tpl, now};   // read failed: older segments from the template only
                }
            }
            Nv152YtPure.Media md = (Nv152YtPure.Media) c[0];
            long head = Math.max(info.headSq, md.headSq());
            if (isA && !md.segs.isEmpty()) head = md.headSq();  // 1.23 r4: an audio segment newer than its own playlist may not exist yet
            if (md.segs.isEmpty()) md.target = info.segMs / 1000.0;
            // 1.23 r2: 40 segments kept behind the play point (was 6): if the position estimate runs ahead, the platform player must
            // never find its next segment already removed.
            // 1.23 r3 (item 1, no audio behind live): served as a TIME-SHIFTED LIVE playlist (same mode as the live edge, where audio
            // works) instead of EVENT: newest listed = startSq + 3, growing in real time (x max(1, speed)) -> the platform player
            // starts exactly at startSq through its normal live path. See Nv154LivePure.
            if (t0 == 0) { t0 = now; lastAt = now; }
            // 1.23 r4: video and audio playlists share ONE growth clock (grownMs) -> same window [from .. vis] = same sq for both
            if (playing) grownMs += (long) (Math.min(now - lastAt, 30000) * Math.max(1f, speed));   // paused = the delay behind live stays
            lastAt = now;
            long vis = Nv154LivePure.visibleHead(startSq, grownMs, info.segMs, playSq, head);
            return Nv154LivePure.livePlaylist(md, (String[]) c[1], startSq, playSq, vis, BACK);
        }
    }

    // ================================================================== loopback server
    static ServerSocket SS;
    static final Map<String, Session> SESS = Collections.synchronizedMap(new LinkedHashMap<String, Session>());
    static final SecureRandom RND = new SecureRandom();

    static synchronized int port() {
        if (SS != null && !SS.isClosed()) return SS.getLocalPort();
        try {
            SS = new ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"));
            final ServerSocket ss = SS;
            Thread th = new Thread(new Runnable() { public void run() {
                while (!ss.isClosed()) {
                    try {
                        final Socket s = ss.accept();
                        Thread w = new Thread(new Runnable() { public void run() { serve(s); } }, "nv152dvr-w");
                        w.setDaemon(true); w.start();
                    } catch (Throwable t) { if (!ss.isClosed()) Log.w(TAG, "accept", t); }
                }
            }}, "nv152dvr");
            th.setDaemon(true);
            th.start();
            return SS.getLocalPort();
        } catch (Throwable t) { Log.w(TAG, "server", t); SS = null; return -1; }
    }

    /** New playback session from sq; returns the loopback URL for MediaPlayer, or null. variantUrl null = adaptive (master). */
    static Session open(Info in, long startSq, String variantUrl) { return open(in, startSq, variantUrl, -1); }

    /** forceVariant >= 0: a single variant instead of the adaptive master (1.23 r2 fallback when the master path fails). */
    static Session open(Info in, long startSq, String variantUrl, int forceVariant) {
        int p = port();
        if (p <= 0 || in == null) return null;
        int vi = -1;
        if (variantUrl != null) vi = in.variants.indexOf(variantUrl);
        if (vi < 0 && forceVariant >= 0 && forceVariant < in.variants.size()) vi = forceVariant;
        if (in.masterText == null) vi = 0;
        byte[] b = new byte[9]; RND.nextBytes(b);
        StringBuilder tk = new StringBuilder();
        for (byte x : b) tk.append(Integer.toHexString((x & 0xff) | 0x100).substring(1));
        Session s = new Session(tk.toString(), in, startSq, vi);
        synchronized (SESS) {
            SESS.put(s.token, s);
            while (SESS.size() > 4) { String k = SESS.keySet().iterator().next(); SESS.remove(k); }
        }
        return s;
    }

    static String url(Session s) {
        int p = port();
        // 1.23 r4: a single variant of a separate-audio master is served as a one-variant MASTER (variant + its audio rendition)
        return "http://127.0.0.1:" + p + "/d/" + s.token + (s.variant < 0 || s.info.sepAudio ? "/m.m3u8" : "/v" + s.variant + ".m3u8");
    }

    static void close(Session s) { if (s != null) SESS.remove(s.token); }

    // 1.23 r4: fixed playlists (live edge with a chosen quality = one-variant master with absolute source URLs)
    static final Map<String, String> FIXED = Collections.synchronizedMap(new LinkedHashMap<String, String>());

    /** Loopback URL serving text as an HLS master, or null when the server could not start. */
    static String fixedUrl(String text) {
        int p = port();
        if (p <= 0 || text == null) return null;
        byte[] b = new byte[9]; RND.nextBytes(b);
        StringBuilder tk = new StringBuilder();
        for (byte x : b) tk.append(Integer.toHexString((x & 0xff) | 0x100).substring(1));
        synchronized (FIXED) {
            FIXED.put(tk.toString(), text);
            while (FIXED.size() > 4) { String k = FIXED.keySet().iterator().next(); FIXED.remove(k); }
        }
        return "http://127.0.0.1:" + p + "/e/" + tk + "/m.m3u8";
    }

    static void serve(Socket s) {
        try {
            s.setSoTimeout(15000);
            BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), "ISO-8859-1"));
            String line = r.readLine();
            String l;
            while ((l = r.readLine()) != null && l.length() > 0) { /* headers ignored */ }
            String body = null;
            if (line != null && line.startsWith("GET ")) {
                String path = line.split(" ")[1];
                int q = path.indexOf('?'); if (q >= 0) path = path.substring(0, q);
                String[] seg = path.split("/");                     // "", "d", token, file
                if (seg.length == 4 && "d".equals(seg[1])) {
                    Session ss = SESS.get(seg[2]);
                    if (ss != null) {
                        if ("m.m3u8".equals(seg[3]) && ss.info.masterText != null) body = ss.master();
                        else if (seg[3].startsWith("v") && seg[3].endsWith(".m3u8")) {
                            try { body = ss.media(Integer.parseInt(seg[3].substring(1, seg[3].length() - 5))); } catch (NumberFormatException ignored) {}
                        }
                        else if (seg[3].startsWith("a") && seg[3].endsWith(".m3u8")) {   // 1.23 r4: audio rendition
                            try { body = ss.audio(Integer.parseInt(seg[3].substring(1, seg[3].length() - 5))); } catch (NumberFormatException ignored) {}
                        }
                    }
                } else if (seg.length == 4 && "e".equals(seg[1]) && "m.m3u8".equals(seg[3])) {
                    body = FIXED.get(seg[2]);                       // 1.23 r4: one-variant master for the live edge
                }
            }
            OutputStream o = s.getOutputStream();
            if (body == null) {
                o.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".getBytes("ISO-8859-1"));
            } else {
                byte[] bb = body.getBytes("UTF-8");
                o.write(("HTTP/1.1 200 OK\r\nContent-Type: application/vnd.apple.mpegurl\r\nCache-Control: no-cache\r\nContent-Length: " + bb.length
                        + "\r\nConnection: close\r\n\r\n").getBytes("ISO-8859-1"));
                o.write(bb);
            }
            o.flush();
        } catch (Throwable t) { Log.w(TAG, "serve", t); }
        finally { try { s.close(); } catch (Throwable ignored) {} }
    }
}
