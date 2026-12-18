package com.novarion.app.nv;

import android.util.Log;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.security.SecureRandom;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import org.json.JSONObject;

/**
 * NovarioN 1.12 vc49 task 11 (worker cast) — one CASTV2 channel to a Cast device (TLS, port 8009).
 * Cast devices use self-signed certificates (no public CA). 285 (1.22): the device certificate fingerprint is
 * pinned TOFU (Nv285Pin, keyed by the mDNS device id) — first connect stores it, a changed certificate is
 * rejected until the user taps the device again. 259-audit: this path is LAN-only in code, not just by
 * mDNS convention — connect() resolves the host, refuses unless EVERY address is loopback/private/link-local
 * (Nv149LmPure.privateIp) and connects to a validated address (no DNS-rebinding gap), so a public host can never be
 * reached through this trust-all path even if a bogus discovery result supplied one.
 * Threads: one reader thread (blocking reads -> Listener callbacks, off the main thread), writes are synchronized,
 * heartbeat PING every 5 s; no message for 20 s = dead.
 */
final class Nv149CastNet {
    static final String TAG = "Nv149Cast";

    interface Listener {
        void onMessage(Nv149CastPure.Msg m, JSONObject j);
        void onClosed(String why);
    }

    final String host;
    final int port;
    final String pinId;   // 285: identitas pin stabil (id mDNS perangkat; kosong = host:port)
    final Listener l;
    volatile boolean pinMismatch;
    volatile SSLSocket sock;
    volatile OutputStream out;
    volatile boolean closed;
    volatile long lastRx;
    int reqId = 1;

    Nv149CastNet(String host, int port, String pinId, Listener l) {
        this.host = host; this.port = port; this.pinId = pinId; this.l = l;
    }

    /** 285: TLS dengan pin sidik jari sertifikat perangkat (TOFU), bukan trust-all kosong. */
    SSLContext pinned() throws Exception {
        String id = pinId != null && pinId.length() > 0 ? "id:" + pinId : host + ":" + port;
        SSLContext c = SSLContext.getInstance("TLS");
        c.init(null, new TrustManager[]{Nv285Pin.manager("cast", id)}, new SecureRandom());
        return c;
    }

    /** Blocking connect (call off the main thread). LAN-only: see class doc (259-audit). */
    void connect() throws Exception {
        InetAddress[] addrs = InetAddress.getAllByName(host);
        if (addrs.length == 0) throw new IOException("cast: no host");
        for (InetAddress a : addrs)
            if (!Nv149LmPure.privateIp(a.getAddress()))
                throw new IOException("cast = local/LAN only");
        Socket raw = null;
        IOException last = null;
        for (InetAddress a : addrs) {   // try each validated address (dual-stack device), bounded total wait
            Socket c = new Socket();
            try { c.connect(new InetSocketAddress(a, port), 6000); raw = c; break; }
            catch (IOException e) { last = e; try { c.close(); } catch (Throwable ignored) {} }
        }
        if (raw == null) throw last != null ? last : new IOException("cast connect failed");
        raw.setTcpNoDelay(true);
        SSLSocket s = (SSLSocket) pinned().getSocketFactory().createSocket(raw, host, port, true);
        s.setSoTimeout(0);
        try { s.startHandshake(); }
        catch (Exception e) { pinMismatch = Nv285Pin.isMismatch(e); try { s.close(); } catch (Throwable ignored) {} throw e; }
        sock = s;
        out = s.getOutputStream();
        lastRx = System.currentTimeMillis();
        Thread rd = new Thread(new Runnable() { public void run() { readLoop(); } }, "nv149-cast-rx");
        rd.setDaemon(true);
        rd.start();
        Thread hb = new Thread(new Runnable() { public void run() { heartLoop(); } }, "nv149-cast-hb");
        hb.setDaemon(true);
        hb.start();
    }

    /** Local address of this socket = the phone's address on the network the Cast device is in (for the proxy URL). */
    InetAddress local() { SSLSocket s = sock; return s == null ? null : s.getLocalAddress(); }

    synchronized int nextId() { return reqId++; }

    void send(String src, String dst, String ns, JSONObject payload) {
        if (closed) return;
        try {
            byte[] f = Nv149CastPure.frame(new Nv149CastPure.Msg(src, dst, ns, payload.toString()));
            synchronized (this) {
                OutputStream o = out;
                if (o == null) return;
                o.write(f);
                o.flush();
            }
        } catch (IOException e) {
            close("write " + e.getClass().getSimpleName());
        }
    }

    void readLoop() {
        try {
            DataInputStream in = new DataInputStream(sock.getInputStream());
            byte[] hdr = new byte[4];
            while (!closed) {
                in.readFully(hdr);
                int n = Nv149CastPure.beInt(hdr);
                if (n < 0 || n > Nv149CastPure.MAX_FRAME) throw new IOException("frame " + n);
                byte[] b = new byte[n];
                in.readFully(b);
                lastRx = System.currentTimeMillis();
                Nv149CastPure.Msg m = Nv149CastPure.decode(b, n);
                if (m == null || m.payload == null) continue;
                JSONObject j;
                try { j = new JSONObject(m.payload); } catch (Exception e) { continue; }
                String type = j.optString("type");
                if (Nv149CastPure.NS_HEART.equals(m.ns)) {
                    if ("PING".equals(type)) send(m.dst, m.src, Nv149CastPure.NS_HEART, new JSONObject().put("type", "PONG"));
                    continue;
                }
                try { l.onMessage(m, j); } catch (Throwable t) { Log.w(TAG, "onMessage", t); }
            }
        } catch (Throwable t) {
            close(closed ? "closed" : "read " + t.getClass().getSimpleName());
        }
    }

    void heartLoop() {
        try {
            while (!closed) {
                Thread.sleep(5000);
                if (closed) break;
                if (System.currentTimeMillis() - lastRx > 20000) { close("heartbeat timeout"); break; }
                send("sender-0", "receiver-0", Nv149CastPure.NS_HEART, new JSONObject().put("type", "PING"));
            }
        } catch (Throwable ignored) {}
    }

    void close(String why) {
        boolean first;
        synchronized (this) { first = !closed; closed = true; }
        try { SSLSocket s = sock; if (s != null) s.close(); } catch (Throwable ignored) {}
        if (first) {
            Log.i(TAG, "channel closed: " + why);
            try { l.onClosed(why); } catch (Throwable t) { Log.w(TAG, "onClosed", t); }
        }
    }
}
