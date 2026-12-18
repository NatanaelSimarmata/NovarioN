package com.novarion.app.nv;

import android.content.SharedPreferences;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * NovarioN 1.23 r2 (task 11): worker host resolver for the app (logic in Nv153HostPure).
 *  base(svc)    = current base URL, no network (UI thread safe). Kicks a background check when the choice is stale.
 *  resolve(svc) = background thread only: probes /health (old subdomain first) and returns the base URL to use.
 * Used by Nv107Cfg (Spotify proxy), Nv113 (supporter status) and Nv113Glink (Google login page).
 */
public final class Nv153GateHost {
    private Nv153GateHost() {}

    static final String TAG = "NovarioN";
    static final String P_SUB = "nv153_wsub", P_OLDAT = "nv153_wsub_oldat";
    static final Nv153HostPure.State ST = new Nv153HostPure.State();
    static volatile boolean loaded, kicking;

    static SharedPreferences prefs() {
        try { return NvCtx.prefs(); } catch (Throwable t) { return null; }
    }

    static void load() {
        if (loaded) return;
        synchronized (ST) {
            if (loaded) return;
            SharedPreferences p = prefs();
            if (p != null) {
                try {
                    ST.sub = p.getString(P_SUB, Nv153HostPure.OLD);
                    ST.oldProbeAt = p.getLong(P_OLDAT, 0);
                } catch (Throwable ignored) {}
                loaded = true;
            }
        }
    }

    static void save() {
        SharedPreferences p = prefs();
        if (p == null) return;
        try { p.edit().putString(P_SUB, ST.sub).putLong(P_OLDAT, ST.oldProbeAt).apply(); } catch (Throwable ignored) {}
    }

    /** Current base URL (no network). */
    public static String base(String svc) {
        load();
        String b = Nv153HostPure.base(svc, ST.sub);
        long now = System.currentTimeMillis();
        if (!kicking && (ST.checkedAt == 0 || now - ST.checkedAt > Nv153HostPure.FRESH_MS)) {
            kicking = true;
            final String s = svc;
            Thread t = new Thread(new Runnable() { public void run() {
                try { resolve(s); } catch (Throwable ignored) {} finally { kicking = false; }
            }}, "nv153-host");
            t.setDaemon(true);
            try { t.start(); } catch (Throwable e) { kicking = false; }
        }
        return b;
    }

    /** Background thread: verified/working base URL for svc (old subdomain first). */
    public static String resolve(String svc) {
        load();
        String before, sub;
        synchronized (ST) {
            before = ST.sub;
            long oldAt = ST.oldProbeAt;
            sub = Nv153HostPure.resolve(ST, svc, PROBER, System.currentTimeMillis());
            if (!sub.equals(before) || oldAt != ST.oldProbeAt) save();
        }
        if (!sub.equals(before)) Log.i(TAG, "153 worker host " + before + " -> " + sub);
        return Nv153HostPure.base(svc, sub);
    }

    static final Nv153HostPure.Prober PROBER = new Nv153HostPure.Prober() {
        public int probe(String svc, String sub) {
            HttpURLConnection h = null;
            int code = -1; String body = "";
            try {
                h = (HttpURLConnection) new URL(Nv153HostPure.base(svc, sub) + "/health").openConnection();
                h.setConnectTimeout(5000); h.setReadTimeout(6000);
                h.setInstanceFollowRedirects(false);
                h.setRequestProperty("Accept", "application/json");
                code = h.getResponseCode();
                InputStream in = null;
                try { in = code >= 400 ? h.getErrorStream() : h.getInputStream(); } catch (Throwable ignored) {}
                body = read(in, 4096);
            } catch (Throwable t) {
                if (code <= 0) code = -1;   // DNS / connect / TLS / timeout before any HTTP answer
            } finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
            int r = Nv153HostPure.classify(svc, code, body);
            Log.i(TAG, "153 probe " + svc + "." + sub + " -> " + code + "/" + r);
            return r;
        }
    };

    static String read(InputStream in, int max) {
        if (in == null) return "";
        try {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[1024]; int n;
            while (o.size() < max && (n = in.read(b)) > 0) o.write(b, 0, n);
            return new String(o.toByteArray(), "UTF-8");
        } catch (Throwable t) { return ""; }
        finally { try { in.close(); } catch (Throwable ignored) {} }
    }
}
