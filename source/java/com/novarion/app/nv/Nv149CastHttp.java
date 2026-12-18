package com.novarion.app.nv;

import android.net.Uri;
import android.util.Log;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSource$Factory;
import androidx.media3.datasource.DataSpec;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.SecureRandom;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/**
 * NovarioN 1.12 vc49 task 11 (worker cast) — tiny HTTP server on the phone that serves the CURRENT song to the Cast device.
 * Why a proxy (always, not a direct googlevideo URL): googlevideo URLs are bound to the phone's IP (IPv6 on many Wi-Fi
 * networks) and many player clients need request headers / bounded Range chunks the receiver can't send.
 * Bytes come from the app's own player DataSource stack (DeviceAwareDataSourceFactory: downloads cache -> player cache ->
 * resolver/StreamUrlCache with headers + range chunks; local MediaStore songs), captured by the smali hook factory().
 * So whatever the phone can play is served, and data already cached by the phone is not downloaded again.
 * Local/SMB/WebDAV songs of worker lm (Nv149LmSrc) and DSD/ALAC via worker ff (Nv149Ff.wav) are used by reflection when present.
 * Bound only to the phone's address on the Cast device's network; every URL carries a random 128-bit token.
 */
public final class Nv149CastHttp {
    private Nv149CastHttp() {}
    static final String TAG = "Nv149Cast";

    // ------------------------------------------------------------------ smali hook (MusicService.onCreate)
    static volatile DataSource$Factory FACTORY;

    /** smali hook right before `new DefaultMediaSourceFactory(dataSourceFactory, extractors)` in MusicService. Never throws. */
    public static void factory(Object f) {
        try { if (f instanceof DataSource$Factory) FACTORY = (DataSource$Factory) f; } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------ items
    static final class Item {
        final String id, uri, key;
        volatile String mime;
        volatile long total = -1;
        Item(String id, String uri, String key) { this.id = id; this.uri = uri; this.key = key; }
    }

    static final Map<String, Item> ITEMS = Collections.synchronizedMap(new HashMap<String, Item>());

    // ------------------------------------------------------------------ source abstraction
    interface Src {
        /** Opens at pos; returns remaining bytes or -1 if unknown. */
        long open(long pos) throws IOException;
        int read(byte[] b, int off, int len) throws IOException;
        void close();
        long total();
    }

    static final class DsSrc implements Src {
        final Item it; DataSource ds; long tot = -1;
        DsSrc(Item it) { this.it = it; }
        public long open(long pos) throws IOException {
            DataSource$Factory f = FACTORY;
            if (f == null) throw new IOException("no player data source");
            ds = f.createDataSource();
            DataSpec sp = new DataSpec(Uri.parse(it.uri), 0L, 1, null, Collections.emptyMap(), pos, -1L, it.key, 0, null);
            long n = ds.open(sp);
            if (n >= 0) tot = pos + n;
            return n;
        }
        public int read(byte[] b, int off, int len) throws IOException { return ds.read(b, off, len); }
        public void close() { try { if (ds != null) ds.close(); } catch (Throwable ignored) {} ds = null; }
        public long total() { return tot; }
    }

    /** Nv149Ra (lm / ff) over the shared contract; resolved by reflection so the tree compiles without them. */
    static final class RaSrc implements Src {
        final Nv149Ra ra; long p;
        RaSrc(Nv149Ra ra) { this.ra = ra; }
        public long open(long pos) throws IOException { p = pos; long l = ra.length(); return l < 0 ? -1 : Math.max(0, l - pos); }
        public int read(byte[] b, int off, int len) throws IOException { int n = ra.read(p, b, off, len); if (n > 0) p += n; return n; }
        public void close() { try { ra.close(); } catch (Throwable ignored) {} }
        public long total() { try { return ra.length(); } catch (Throwable t) { return -1; } }
    }

    static Object call(String cls, String m, Class<?> pt, Object arg) {
        try {
            Class<?> c = Class.forName("com.novarion.app.nv." + cls);
            Method mm = c.getDeclaredMethod(m, pt);
            mm.setAccessible(true);
            return mm.invoke(null, arg);
        } catch (Throwable t) { return null; }
    }

    /** lm (Musik lokal: file / SMB / WebDAV) source if this song is one of lm's; ff turns DSD/ALAC into seekable WAV. */
    static Src lmSrc(Item it) {
        Object local = call("Nv149LmSrc", "isLocal", String.class, it.id);
        if (!(local instanceof Boolean) || !((Boolean) local)) return null;
        Object ra = call("Nv149LmSrc", "open", String.class, it.uri);
        if (!(ra instanceof Nv149Ra)) ra = call("Nv149LmSrc", "open", String.class, it.id);
        if (!(ra instanceof Nv149Ra)) return null;
        Nv149Ra r = (Nv149Ra) ra;
        Object h = call("Nv149Ff", "handles", String.class, r.name());
        if (h instanceof Boolean && (Boolean) h) {
            Object w = call("Nv149Ff", "wav", Nv149Ra.class, r);
            if (w instanceof Nv149Ra) return new RaSrc((Nv149Ra) w);
        }
        return new RaSrc(r);
    }

    static Src src(Item it) {
        Src s = lmSrc(it);
        return s != null ? s : new DsSrc(it);
    }

    /** First bytes -> mime + total length. Blocking (call off the main thread). Returns null if unreadable. */
    static String probe(Item it) {
        Src s = src(it);
        try {
            s.open(0);
            byte[] b = new byte[64];
            int n = 0;
            while (n < b.length) { int r = s.read(b, n, b.length - n); if (r <= 0) break; n += r; }
            String mime = Nv149CastPure.sniff(b, n);
            it.mime = mime;
            it.total = s.total();
            return mime;
        } catch (Throwable t) {
            Log.w(TAG, "probe " + it.id + " " + t.getClass().getSimpleName() + ": " + t.getMessage());
            return null;
        } finally { s.close(); }
    }

    // ------------------------------------------------------------------ server
    static ServerSocket server;
    static String token, base;
    static final ExecutorService POOL = Executors.newCachedThreadPool(new ThreadFactory() {
        public Thread newThread(Runnable r) { Thread t = new Thread(r, "nv149-cast-http"); t.setDaemon(true); return t; }
    });

    /** Start (or keep) the server on addr. Returns base URL "http://ip:port/token/" or null. */
    static synchronized String start(InetAddress addr) {
        try {
            if (server != null && !server.isClosed() && addr != null && addr.equals(server.getInetAddress())) return base;
            stop();
            byte[] r = new byte[16];
            new SecureRandom().nextBytes(r);
            StringBuilder sb = new StringBuilder();
            for (byte x : r) sb.append(String.format("%02x", x & 0xFF));
            token = sb.toString();
            final ServerSocket ss = new ServerSocket(0, 8, addr);
            server = ss;
            base = "http://" + Nv149CastPure.host(addr.getHostAddress().replaceAll("%.*$", "")) + ":" + ss.getLocalPort() + "/" + token + "/";
            Thread t = new Thread(new Runnable() { public void run() { accept(ss); } }, "nv149-cast-srv");
            t.setDaemon(true);
            t.start();
            return base;
        } catch (Throwable t) { Log.w(TAG, "http start", t); return null; }
    }

    static synchronized void stop() {
        try { if (server != null) server.close(); } catch (Throwable ignored) {}
        server = null;
        ITEMS.clear();
    }

    /** URL for an item (registers it). */
    static String url(Item it) {
        String b = base;
        if (b == null) return null;
        String name = Integer.toHexString(it.id.hashCode() & 0x7FFFFFFF) + "." + Nv149CastPure.ext(it.mime);
        ITEMS.put(name, it);
        return b + name;
    }

    static void accept(ServerSocket ss) {
        while (!ss.isClosed()) {
            try {
                final Socket c = ss.accept();
                POOL.execute(new Runnable() { public void run() { serve(c); } });
            } catch (Throwable t) { if (!ss.isClosed()) Log.w(TAG, "accept " + t); }
        }
    }

    static String line(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        int c;
        while ((c = in.read()) >= 0) {
            if (c == '\n') break;
            if (c != '\r') sb.append((char) c);
            if (sb.length() > 8192) throw new IOException("header too long");
        }
        return c < 0 && sb.length() == 0 ? null : sb.toString();
    }

    static void head(OutputStream o, String status, String mime, long len, String extra) throws IOException {
        StringBuilder h = new StringBuilder("HTTP/1.1 ").append(status).append("\r\n");
        if (mime != null) h.append("Content-Type: ").append(mime).append("\r\n");
        if (len >= 0) h.append("Content-Length: ").append(len).append("\r\n");
        h.append("Accept-Ranges: bytes\r\n");
        h.append("Access-Control-Allow-Origin: *\r\n");
        h.append("Access-Control-Allow-Headers: Range, Content-Type\r\n");
        h.append("Access-Control-Expose-Headers: Content-Length, Content-Range, Accept-Ranges\r\n");
        if (extra != null) h.append(extra);
        h.append("Connection: close\r\n\r\n");
        o.write(h.toString().getBytes(Nv149CastPure.UTF8));
    }

    static void serve(Socket c) {
        Src s = null;
        try {
            c.setSoTimeout(30000);
            InputStream in = new BufferedInputStream(c.getInputStream());
            OutputStream o = c.getOutputStream();
            String req = line(in);
            if (req == null) return;
            String rangeH = null, h;
            while ((h = line(in)) != null && h.length() > 0) {
                int k = h.indexOf(':');
                if (k > 0 && h.substring(0, k).trim().equalsIgnoreCase("range")) rangeH = h.substring(k + 1).trim();
            }
            String[] p = req.split(" ");
            String method = p.length > 0 ? p[0] : "";
            String path = p.length > 1 ? p[1] : "";
            if ("OPTIONS".equals(method)) { head(o, "204 No Content", null, 0, null); o.flush(); return; }
            String tk = token;
            Item it = null;
            if (tk != null && path.startsWith("/" + tk + "/")) it = ITEMS.get(path.substring(tk.length() + 2));
            if (it == null || !("GET".equals(method) || "HEAD".equals(method))) { head(o, "404 Not Found", "text/plain", 0, null); o.flush(); return; }
            String mime = it.mime != null ? it.mime : "application/octet-stream";
            long[] pl = Nv149CastPure.plan(Nv149CastPure.range(rangeH), it.total);
            if (pl[0] == 416) { head(o, "416 Range Not Satisfiable", mime, 0, "Content-Range: bytes */" + it.total + "\r\n"); o.flush(); return; }
            s = src(it);
            long rem = s.open(pl[1]);
            long tot = s.total() >= 0 ? s.total() : it.total;
            if (tot >= 0) it.total = tot;
            long cnt = pl[2] >= 0 ? pl[2] : (rem >= 0 ? rem : -1);
            if (rem >= 0 && cnt > rem) cnt = rem;
            if (pl[0] == 206) {
                String cr = "Content-Range: bytes " + pl[1] + "-" + (cnt >= 0 ? pl[1] + cnt - 1 : (tot >= 0 ? tot - 1 : 0)) + "/" + (tot >= 0 ? String.valueOf(tot) : "*") + "\r\n";
                head(o, "206 Partial Content", mime, cnt, cr);
            } else head(o, "200 OK", mime, cnt, null);
            if ("HEAD".equals(method)) { o.flush(); return; }
            byte[] b = new byte[64 * 1024];
            long left = cnt;
            while (left != 0) {
                int want = left < 0 ? b.length : (int) Math.min(b.length, left);
                int n = s.read(b, 0, want);
                if (n < 0) break;
                if (n == 0) continue;
                o.write(b, 0, n);
                if (left > 0) left -= n;
            }
            o.flush();
        } catch (Throwable t) {
            // receiver closed the connection (seek / next) or source failed: normal for streaming
            Log.d(TAG, "serve " + t.getClass().getSimpleName());
        } finally {
            if (s != null) s.close();
            try { c.close(); } catch (Throwable ignored) {}
        }
    }
}
