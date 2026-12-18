package com.novarion.app.nv;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * NovarioN 1.12 vc49 (worker lm): tiny HTTP/1.1 client for WebDAV (pure Java, no Android, unit-tested on the VM).
 * Why not HttpURLConnection: Android's refuses the PROPFIND method and has no Digest auth. OkHttp in the app is R8-shrunk.
 * HTTPS via the platform SSLSocketFactory + default hostname verifier; optional per-server "trust self-signed"
 * (home NAS, LAN-only) with the certificate fingerprint pinned TOFU since 285/1.22 (changed = rejected).
 * One request per connection (Connection: close) — simple and robust; streams reconnect with Range on seek.
 */
final class Nv149LmHttp {
    static final int CONNECT_MS = 12000, READ_MS = 25000;

    /** VM tests only (the sandbox blocks JVM TCP): returns an already "connected" socket. Always null in the app. */
    interface Opener { Socket open(String host, int port) throws IOException; }
    static Opener TEST;

    /**
     * 285 (1.22): pin sidik jari sertifikat self-signed (TOFU), dipasang sisi Android (Nv285Pin.install)
     * supaya kelas ini tetap murni. null di app = jalur trust ditolak (fail closed), bukan trust-all.
     */
    static volatile Nv285PinPure.Store PIN;

    /** Credentials + cached challenge of one server (thread-safe enough: worst case one extra 401 round trip). */
    static final class Auth {
        final String user, pass;
        volatile String challenge;
        int nc;
        Auth(String user, String pass) { this.user = user == null ? "" : user; this.pass = pass == null ? "" : pass; }
        boolean has() { return user.length() > 0 || pass.length() > 0; }
        synchronized String header(String method, String pathAndQuery) {
            String ch = challenge;
            if (ch == null) return null;
            if ("basic".equals(Nv149LmPure.scheme(ch))) return Nv149LmPure.basic(user, pass);
            nc++;
            String cn = Long.toHexString(Double.doubleToLongBits(Math.random())) + Long.toHexString(System.nanoTime());
            return Nv149LmPure.digest(ch, user, pass, method, pathAndQuery, cn, nc);
        }
        synchronized void set(String ch) { challenge = ch; nc = 0; }
    }

    static final class Resp {
        int code; String reason;
        final Map<String, List<String>> h = new LinkedHashMap<String, List<String>>();
        InputStream body; Socket sock; long len = -1;
        String header(String n) { List<String> l = h.get(n.toLowerCase(Locale.ROOT)); return l == null || l.isEmpty() ? null : l.get(0); }
        List<String> headers(String n) { List<String> l = h.get(n.toLowerCase(Locale.ROOT)); return l == null ? new ArrayList<String>() : l; }
        void close() { try { if (sock != null) sock.close(); } catch (Throwable ignored) {} }
        String text() throws IOException {
            try {
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                byte[] b = new byte[8192]; int n; long cap = 8L * 1024 * 1024;
                while ((n = body.read(b)) > 0) { o.write(b, 0, n); if (o.size() > cap) throw new IOException("response too large"); }
                return new String(o.toByteArray(), "UTF-8");
            } finally { close(); }
        }
    }

    static final class HttpException extends IOException { final int code; HttpException(int c, String m) { super("HTTP " + c + (m == null ? "" : " " + m)); code = c; } }

    /** Performs the request; follows up to 5 redirects; answers one 401 with Basic/Digest when auth is given. Caller closes. */
    static Resp req(String method, String url, Map<String, String> headers, byte[] body, Auth auth, boolean trustAll) throws IOException {
        String m = method, u = url;
        boolean retried = false, wasTls = u != null && u.regionMatches(true, 0, "https://", 0, 8);
        for (int hop = 0; hop < 6; hop++) {
            URI uri;
            try { uri = new URI(u); } catch (Exception e) { throw new IOException("bad url"); }
            String pq = uri.getRawPath() == null || uri.getRawPath().length() == 0 ? "/" : uri.getRawPath();
            if (uri.getRawQuery() != null) pq += "?" + uri.getRawQuery();
            // 1.23 r20 (patch173): an https -> http redirect must not carry the credentials down with it.
            boolean downgrade = wasTls && !"https".equalsIgnoreCase(uri.getScheme());
            String ah = !downgrade && auth != null && auth.has() ? auth.header(m, pq) : null;
            Resp r = once(m, uri, pq, headers, body, ah, trustAll);
            if (r.code == 401 && auth != null && auth.has() && !retried) {
                String ch = Nv149LmPure.pickChallenge(r.headers("www-authenticate"));
                r.close();
                if (ch == null) throw new HttpException(401, "unsupported auth");
                auth.set(ch);
                retried = true;
                hop--;
                continue;
            }
            if (r.code == 301 || r.code == 302 || r.code == 303 || r.code == 307 || r.code == 308) {
                String loc = r.header("location");
                r.close();
                if (loc == null) throw new HttpException(r.code, "redirect without location");
                u = uri.resolve(loc).toString();
                if (r.code == 303) { m = "GET"; body = null; }
                continue;
            }
            return r;
        }
        throw new IOException("too many redirects");
    }

    static Resp once(String method, URI uri, String pq, Map<String, String> headers, byte[] body, String authHeader, boolean trustAll) throws IOException {
        boolean tls = "https".equalsIgnoreCase(uri.getScheme());
        if (!tls && !"http".equalsIgnoreCase(uri.getScheme())) throw new IOException("bad scheme");
        String host = uri.getHost();
        if (host == null) throw new IOException("no host");
        int port = uri.getPort() > 0 ? uri.getPort() : (tls ? 443 : 80);
        // 1.23 r20 (patch173) cleartext policy: this raw-socket client is outside Android's
        // network-security-config, so it enforces the same rule itself — plain HTTP only to a
        // local/LAN server the user configured (home NAS), HTTPS for everything on the internet.
        // The name is resolved here and EVERY address must be private; we then connect to a
        // validated address (no DNS-rebinding gap), keeping the hostname for Host/TLS checks.
        // 259-audit: the same LAN-only rule now also gates trustAll (the per-server self-signed
        // opt-in, labelled "home NAS"): a public host must present a CA-valid certificate even
        // if the user ticked the box, so trust-all can never be aimed at the internet.
        java.net.InetAddress[] pinned = null;
        if (!tls || trustAll) {
            String why = tls ? "self-signed trust = local/LAN only, use a valid certificate"
                             : "http = local/LAN only, use https";
            if (TEST != null) {
                if (!Nv149LmPure.localHostName(host)) throw new IOException(why);
            } else {
                pinned = java.net.InetAddress.getAllByName(host);
                if (pinned.length == 0) throw new IOException("no host");
                for (java.net.InetAddress a : pinned)
                    if (!Nv149LmPure.privateIp(a.getAddress()))
                        throw new IOException(why);
            }
        }
        Socket s;
        if (TEST != null) s = TEST.open(host, port);
        else if (pinned == null) {
            s = new Socket();
            try { s.connect(new InetSocketAddress(host, port), CONNECT_MS); }
            catch (IOException e) { try { s.close(); } catch (Throwable ignored) {} throw e; }
        }
        else {
            // try each validated address (dual-stack NAS: first may be unreachable), bounded total wait
            s = null;
            IOException last = null;
            for (java.net.InetAddress a : pinned) {
                Socket c = new Socket();
                try { c.connect(new InetSocketAddress(a, port), Math.min(CONNECT_MS, 6000)); s = c; break; }
                catch (IOException e) { last = e; try { c.close(); } catch (Throwable ignored) {} }
            }
            if (s == null) throw last != null ? last : new IOException("connect failed");
        }
        try {
            s.setSoTimeout(READ_MS);
            if (tls) s = tls(s, host, port, trustAll);
            StringBuilder q = new StringBuilder();
            q.append(method).append(' ').append(pq).append(" HTTP/1.1\r\n");
            boolean defPort = (tls && port == 443) || (!tls && port == 80);
            q.append("Host: ").append(host.contains(":") ? "[" + host + "]" : host).append(defPort ? "" : ":" + port).append("\r\n");
            q.append("User-Agent: NovarioN\r\nAccept-Encoding: identity\r\nConnection: close\r\n");
            if (authHeader != null) q.append("Authorization: ").append(authHeader).append("\r\n");
            if (headers != null) for (Map.Entry<String, String> e : headers.entrySet()) q.append(e.getKey()).append(": ").append(e.getValue()).append("\r\n");
            if (body != null) q.append("Content-Length: ").append(body.length).append("\r\n");
            q.append("\r\n");
            OutputStream o = s.getOutputStream();
            o.write(q.toString().getBytes("UTF-8"));
            if (body != null) o.write(body);
            o.flush();
            InputStream in = new BufferedInputStream(s.getInputStream(), 65536);
            Resp r = new Resp();
            r.sock = s;
            String st = line(in);
            while (st != null && st.length() == 0) st = line(in);
            if (st == null || !st.startsWith("HTTP/")) throw new IOException("bad response");
            String[] sp = st.split(" ", 3);
            r.code = Integer.parseInt(sp[1].trim());
            r.reason = sp.length > 2 ? sp[2] : "";
            String l;
            while ((l = line(in)) != null && l.length() > 0) {
                int c = l.indexOf(':');
                if (c <= 0) continue;
                String k = l.substring(0, c).trim().toLowerCase(Locale.ROOT), v = l.substring(c + 1).trim();
                List<String> vs = r.h.get(k);
                if (vs == null) { vs = new ArrayList<String>(); r.h.put(k, vs); }
                vs.add(v);
            }
            if ("HEAD".equals(method) || r.code == 204 || r.code == 304 || (r.code >= 100 && r.code < 200)) { r.body = new Bounded(in, 0); r.len = 0; }
            else if ("chunked".equalsIgnoreCase(r.header("transfer-encoding"))) r.body = new Chunked(in);
            else {
                String cl = r.header("content-length");
                long n = -1;
                if (cl != null) try { n = Long.parseLong(cl.trim()); } catch (NumberFormatException ignored) {}
                r.len = n;
                r.body = n >= 0 ? new Bounded(in, n) : in;
            }
            return r;
        } catch (IOException e) {
            try { s.close(); } catch (Throwable ignored) {}
            throw e;
        } catch (RuntimeException e) {
            try { s.close(); } catch (Throwable ignored) {}
            throw new IOException(e);
        }
    }

    static Socket tls(Socket plain, String host, int port, boolean trustAll) throws IOException {
        javax.net.ssl.SSLSocketFactory f;
        if (trustAll) {
            // 285 (1.22): bukan trust-all kosong lagi — sertifikat self-signed NAS di-pin (TOFU):
            // pertama disimpan, berubah ditolak sampai user simpan ulang server. Tetap LAN-only (once()).
            final Nv285PinPure.Store pin = PIN;
            if (pin == null) throw new IOException("pin store unavailable");
            final String pinKey = "webdav|" + host.toLowerCase(Locale.ROOT) + ":" + port;
            try {
                javax.net.ssl.SSLContext c = javax.net.ssl.SSLContext.getInstance("TLS");
                c.init(null, new javax.net.ssl.TrustManager[]{new javax.net.ssl.X509TrustManager() {
                    public void checkClientTrusted(java.security.cert.X509Certificate[] x, String a)
                            throws java.security.cert.CertificateException {
                        throw new java.security.cert.CertificateException("client certificates not accepted");
                    }
                    public void checkServerTrusted(java.security.cert.X509Certificate[] x, String a)
                            throws java.security.cert.CertificateException {
                        Nv285PinPure.verify(pin, pinKey, x);
                    }
                    public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                        return new java.security.cert.X509Certificate[0];
                    }
                }}, null);
                f = c.getSocketFactory();
            } catch (Exception e) { throw new IOException(e); }
        } else f = (javax.net.ssl.SSLSocketFactory) javax.net.ssl.SSLSocketFactory.getDefault();
        javax.net.ssl.SSLSocket s = (javax.net.ssl.SSLSocket) f.createSocket(plain, host, port, true);
        try {
            javax.net.ssl.SSLParameters p = s.getSSLParameters();
            if (!trustAll) p.setEndpointIdentificationAlgorithm("HTTPS");
            s.setSSLParameters(p);
        } catch (Throwable ignored) {}
        s.startHandshake();
        if (!trustAll) {
            javax.net.ssl.HostnameVerifier hv = javax.net.ssl.HttpsURLConnection.getDefaultHostnameVerifier();
            if (!hv.verify(host, s.getSession())) { s.close(); throw new javax.net.ssl.SSLPeerUnverifiedException("hostname mismatch: " + host); }
        }
        return s;
    }

    static String line(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream(80);
        int c;
        while ((c = in.read()) >= 0) {
            if (c == '\n') break;
            if (c != '\r') b.write(c);
            if (b.size() > 16384) throw new IOException("header too long");
        }
        if (c < 0 && b.size() == 0) return null;
        return new String(b.toByteArray(), "ISO-8859-1");
    }

    static final class Bounded extends FilterInputStream {
        long left; final InputStream src;   // own field: refcheck can't see FilterInputStream.in
        Bounded(InputStream in, long n) { super(in); src = in; left = n; }
        @Override public int read() throws IOException { if (left <= 0) return -1; int c = src.read(); if (c >= 0) left--; return c; }
        @Override public int read(byte[] b, int o, int l) throws IOException {
            if (left <= 0) return -1;
            int n = src.read(b, o, (int) Math.min(l, left));
            if (n > 0) left -= n;
            return n;
        }
        @Override public int available() throws IOException { return (int) Math.min(src.available(), left); }
    }

    static final class Chunked extends InputStream {
        final InputStream in; long left; boolean eof, first = true;
        Chunked(InputStream in) { this.in = in; }
        boolean next() throws IOException {
            if (eof) return false;
            if (!first) line(in);
            first = false;
            String l = line(in);
            if (l == null) { eof = true; return false; }
            int sc = l.indexOf(';');
            left = Long.parseLong((sc < 0 ? l : l.substring(0, sc)).trim(), 16);
            if (left == 0) { eof = true; while ((l = line(in)) != null && l.length() > 0) {} return false; }
            return true;
        }
        @Override public int read() throws IOException { byte[] b = new byte[1]; int n = read(b, 0, 1); return n <= 0 ? -1 : b[0] & 0xff; }
        @Override public int read(byte[] b, int o, int l) throws IOException {
            if (left <= 0 && !next()) return -1;
            int n = in.read(b, o, (int) Math.min(l, left));
            if (n < 0) { eof = true; return -1; }
            left -= n;
            return n;
        }
    }
}
