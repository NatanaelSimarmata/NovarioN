package com.novarion.app.nv;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NovarioN 1.12 vc49 (worker lm) — Musik lokal: WebDAV + SMB clients (pure Java; Android-free so the VM tests run them
 * against local test servers). Passwords only ever live in memory here; storage/encryption is Nv149LmStore.
 */
final class Nv149LmNet {
    private Nv149LmNet() {}

    static final class Server {
        String id, name;
        int type;              // Nv149LmPure.WEBDAV / SMB
        String url;            // WebDAV base ("https://nas:5006/music/")
        String host, share, sub, domain;  // SMB
        int port;              // SMB port (0 = 445)
        String user = "";
        transient String pass = "";
        boolean trust;         // WebDAV: accept self-signed certificate

        String label() {
            if (name != null && name.length() > 0) return name;
            return type == Nv149LmPure.SMB ? host + "/" + share : url;
        }

        /** Root path for browsing: WebDAV = decoded path of the base url; SMB = sub folder inside the share ("" = share root). */
        String root() {
            if (type == Nv149LmPure.SMB) return sub == null ? "" : sub;
            try { String p = new java.net.URI(url).getRawPath(); return Nv149LmPure.dec(p == null || p.length() == 0 ? "/" : p); }
            catch (Exception e) { return "/"; }
        }
    }

    static final class Entry {
        String name, path; boolean dir; long size = -1;
    }

    interface Client {
        List<Entry> list(String path) throws IOException;
        Nv149Ra open(String path) throws IOException;
        void close();
    }

    static final Comparator<Entry> ORDER = new Comparator<Entry>() {
        public int compare(Entry a, Entry b) {
            if (a.dir != b.dir) return a.dir ? -1 : 1;
            return Nv149LmPure.NATURAL.compare(a.name, b.name);
        }
    };

    // =================================================================== client cache (one per server, reused by player + browser)
    static final Map<String, Client> CLIENTS = new HashMap<String, Client>();

    static synchronized Client client(Server s) throws IOException {
        Client c = CLIENTS.get(s.id);
        if (c != null) return c;
        c = s.type == Nv149LmPure.SMB ? new Smb(s) : new Dav(s);
        CLIENTS.put(s.id, c);
        return c;
    }

    static synchronized void drop(String id) {
        Client c = CLIENTS.remove(id);
        if (c != null) try { c.close(); } catch (Throwable ignored) {}
    }

    // =================================================================== WebDAV
    static final class Dav implements Client {
        final Server s; final Nv149LmHttp.Auth auth; final String origin;

        Dav(Server s) throws IOException {
            this.s = s;
            auth = new Nv149LmHttp.Auth(s.user, s.pass);
            try {
                java.net.URI u = new java.net.URI(s.url);
                origin = u.getScheme() + "://" + u.getRawAuthority();
            } catch (Exception e) { throw new IOException("bad url"); }
        }

        String url(String path) { return origin + Nv149LmPure.enc(path); }

        public List<Entry> list(String path) throws IOException {
            String p = path.endsWith("/") ? path : path + "/";
            Map<String, String> h = new HashMap<String, String>();
            h.put("Depth", "1");
            h.put("Content-Type", "application/xml; charset=utf-8");
            Nv149LmHttp.Resp r = Nv149LmHttp.req("PROPFIND", url(p), h, Nv149LmPure.PROPFIND_BODY.getBytes("UTF-8"), auth, s.trust);
            if (r.code != 207 && r.code != 200) { r.close(); throw new Nv149LmHttp.HttpException(r.code, r.reason); }
            List<Nv149LmPure.DavEntry> l = Nv149LmPure.parsePropfind(r.text(), p);
            List<Entry> out = new ArrayList<Entry>();
            for (Nv149LmPure.DavEntry d : l) {
                Entry e = new Entry();
                e.name = d.name; e.path = d.href; e.dir = d.dir; e.size = d.size;
                if (e.name != null && e.name.startsWith(".")) continue;   // hidden files
                out.add(e);
            }
            Collections.sort(out, ORDER);
            return out;
        }

        public Nv149Ra open(String path) throws IOException {
            DavRa ra = new DavRa(this, path);
            ra.connect(0);   // fail early (auth / 404) and learn the length
            return ra;
        }

        public void close() {}
    }

    /** Seekable WebDAV/HTTP file: one GET with "Range: bytes=pos-" per position jump; small forward jumps are skipped in-stream. */
    static final class DavRa implements Nv149Ra {
        final Dav d; final String path, nm;
        long total = -1, cur = -1;
        Nv149LmHttp.Resp resp; InputStream in;

        DavRa(Dav d, String path) { this.d = d; this.path = path; this.nm = Nv149LmPure.fileName(path).toLowerCase(java.util.Locale.ROOT); }

        synchronized void connect(long pos) throws IOException {
            closeStream();
            Map<String, String> h = new HashMap<String, String>();
            h.put("Range", "bytes=" + pos + "-");
            Nv149LmHttp.Resp r = Nv149LmHttp.req("GET", d.url(path), h, null, d.auth, d.s.trust);
            if (r.code == 416) { r.close(); if (total < 0) total = pos; cur = pos; return; }
            if (r.code != 206 && r.code != 200) { r.close(); throw new Nv149LmHttp.HttpException(r.code, r.reason); }
            InputStream s = r.body;
            if (r.code == 206) {
                String cr = r.header("content-range");
                if (cr != null && cr.lastIndexOf('/') > 0) try { String t = cr.substring(cr.lastIndexOf('/') + 1).trim(); if (!"*".equals(t)) total = Long.parseLong(t); } catch (Throwable ignored) {}
            } else {   // server ignored Range: whole file from 0
                if (r.len >= 0) total = r.len;
                long skip = pos;
                while (skip > 0) { long k = s.skip(skip); if (k <= 0) { int b = s.read(); if (b < 0) break; k = 1; } skip -= k; }
            }
            resp = r; in = s; cur = pos;
        }

        void closeStream() { if (resp != null) resp.close(); resp = null; in = null; }

        public synchronized long length() { return total; }

        public synchronized int read(long pos, byte[] b, int off, int len) throws IOException {
            if (len == 0) return 0;
            if (total >= 0 && pos >= total) return -1;
            if (in == null || pos < cur || pos > cur + 262144) connect(pos);
            else if (pos > cur) {
                long skip = pos - cur;
                while (skip > 0) { long k = in.skip(skip); if (k <= 0) break; skip -= k; cur += k; }
                if (cur != pos) connect(pos);
            }
            if (in == null) return -1;
            int n;
            try { n = in.read(b, off, len); }
            catch (IOException e) { connect(pos); if (in == null) return -1; n = in.read(b, off, len); }   // one reconnect (idle timeout)
            if (n < 0) { closeStream(); return -1; }
            cur += n;
            return n;
        }

        public String name() { return nm; }

        public synchronized void close() { closeStream(); }
    }

    // =================================================================== SMB (smbj, relocated jar lib149/nv149-smbj.jar)
    static final class Smb implements Client {
        final Server s;
        com.hierynomus.smbj.SMBClient client;
        com.hierynomus.smbj.connection.Connection con;
        com.hierynomus.smbj.session.Session ses;
        com.hierynomus.smbj.share.DiskShare share;

        Smb(Server s) { this.s = s; }

        synchronized com.hierynomus.smbj.share.DiskShare share() throws IOException {
            if (share != null && con != null && con.isConnected()) return share;
            closeQuiet();
            com.hierynomus.smbj.SmbConfig cfg = com.hierynomus.smbj.SmbConfig.builder()
                    .withSecurityProvider(new nvlm.smb.NvSec())
                    .withAuthenticators(new com.hierynomus.smbj.auth.NtlmAuthenticator.Factory())
                    .withTimeout(25, java.util.concurrent.TimeUnit.SECONDS)
                    .withSoTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .withMultiProtocolNegotiate(true)
                    .build();
            client = new com.hierynomus.smbj.SMBClient(cfg);
            try {
                con = s.port > 0 ? client.connect(s.host, s.port) : client.connect(s.host);
                com.hierynomus.smbj.auth.AuthenticationContext ac = s.user == null || s.user.length() == 0
                        ? com.hierynomus.smbj.auth.AuthenticationContext.guest()
                        : new com.hierynomus.smbj.auth.AuthenticationContext(s.user, (s.pass == null ? "" : s.pass).toCharArray(), s.domain == null ? "" : s.domain);
                ses = con.authenticate(ac);
                Object sh = ses.connectShare(s.share);
                if (!(sh instanceof com.hierynomus.smbj.share.DiskShare)) throw new IOException("not a disk share: " + s.share);
                share = (com.hierynomus.smbj.share.DiskShare) sh;
                return share;
            } catch (IOException e) { closeQuiet(); throw e; }
            catch (RuntimeException e) { closeQuiet(); throw new IOException(e.getMessage() == null ? e.toString() : e.getMessage(), e); }
        }

        static String win(String p) {
            String x = p == null ? "" : p.replace('/', '\\');
            while (x.startsWith("\\")) x = x.substring(1);
            while (x.endsWith("\\")) x = x.substring(0, x.length() - 1);
            return x;
        }

        public List<Entry> list(String path) throws IOException {
            List<com.hierynomus.msfscc.fileinformation.FileIdBothDirectoryInformation> l;
            try { l = share().list(win(path)); }
            catch (RuntimeException e) { drop(); throw new IOException(e.getMessage() == null ? e.toString() : e.getMessage(), e); }
            List<Entry> out = new ArrayList<Entry>();
            for (com.hierynomus.msfscc.fileinformation.FileIdBothDirectoryInformation f : l) {
                String n = f.getFileName();
                if (n == null || n.equals(".") || n.equals("..") || n.startsWith(".")) continue;
                long at = f.getFileAttributes();
                if ((at & 0x2L) != 0 || (at & 0x4L) != 0) continue;   // hidden / system
                Entry e = new Entry();
                e.name = n;
                e.dir = (at & 0x10L) != 0;
                e.path = Nv149LmPure.join(path == null ? "" : path, n);
                e.size = e.dir ? -1 : f.getEndOfFile();
                out.add(e);
            }
            Collections.sort(out, ORDER);
            return out;
        }

        public Nv149Ra open(String path) throws IOException {
            try {
                com.hierynomus.smbj.share.File f = share().openFile(win(path),
                        EnumSet.of(com.hierynomus.msdtyp.AccessMask.GENERIC_READ), null,
                        EnumSet.of(com.hierynomus.mssmb2.SMB2ShareAccess.FILE_SHARE_READ, com.hierynomus.mssmb2.SMB2ShareAccess.FILE_SHARE_WRITE),
                        com.hierynomus.mssmb2.SMB2CreateDisposition.FILE_OPEN, null);
                long len = -1;
                try { len = f.getFileInformation(com.hierynomus.msfscc.fileinformation.FileStandardInformation.class).getEndOfFile(); } catch (Throwable ignored) {}
                return new SmbRa(this, f, path, len);
            } catch (RuntimeException e) { drop(); throw new IOException(e.getMessage() == null ? e.toString() : e.getMessage(), e); }
        }

        synchronized void drop() { closeQuiet(); }

        synchronized void closeQuiet() {
            try { if (share != null) share.close(); } catch (Throwable ignored) {}
            try { if (ses != null) ses.close(); } catch (Throwable ignored) {}
            try { if (con != null) con.close(); } catch (Throwable ignored) {}
            try { if (client != null) client.close(); } catch (Throwable ignored) {}
            share = null; ses = null; con = null; client = null;
        }

        public void close() { closeQuiet(); }
    }

    static final class SmbRa implements Nv149Ra {
        final Smb c; final String path, nm; final long len;
        com.hierynomus.smbj.share.File f;

        SmbRa(Smb c, com.hierynomus.smbj.share.File f, String path, long len) {
            this.c = c; this.f = f; this.path = path; this.len = len;
            nm = Nv149LmPure.fileName(path).toLowerCase(java.util.Locale.ROOT);
        }

        public long length() { return len; }

        public synchronized int read(long pos, byte[] b, int off, int n) throws IOException {
            if (n == 0) return 0;
            if (len >= 0 && pos >= len) return -1;
            int want = (int) Math.min(n, 1 << 20);
            if (len >= 0) want = (int) Math.min(want, len - pos);
            for (int attempt = 0; ; attempt++) {
                try {
                    if (f == null) {
                        Nv149Ra re = c.open(path);
                        f = ((SmbRa) re).f;
                    }
                    int k = f.read(b, pos, off, want);
                    return k <= 0 ? -1 : k;
                } catch (RuntimeException e) {
                    // connection dropped (Wi-Fi sleep, server restart): reconnect once
                    try { if (f != null) f.closeNoWait(); } catch (Throwable ignored) {}
                    f = null;
                    c.drop();
                    if (attempt >= 1) throw new IOException(e.getMessage() == null ? e.toString() : e.getMessage(), e);
                }
            }
        }

        public String name() { return nm; }

        public synchronized void close() { try { if (f != null) f.closeNoWait(); } catch (Throwable ignored) {} f = null; }
    }
}
