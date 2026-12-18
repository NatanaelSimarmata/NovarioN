package com.novarion.app.nv;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;


public final class Nv114 {
    private Nv114() {}

    static final ExecutorService SOC;
    static {
        final AtomicInteger n = new AtomicInteger();
        ThreadPoolExecutor e = new ThreadPoolExecutor(6, 6, 30, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>(),
                new ThreadFactory() { public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "nv114-soc-" + n.incrementAndGet()); t.setDaemon(true); return t; } });
        e.allowCoreThreadTimeOut(true);
        SOC = e;
        Nv105T.p("ak114_loading", "Loading…", "Memuat…", "Chargement…", "Betöltés…", "読み込み中…", "載入中…");
        Nv105T.p("gl114_connecting", "Connecting…", "Menghubungkan…", "Connexion…", "Csatlakozás…", "接続中…", "連線中…");
        Nv105T.p("gl114_link", "Link with Google", "Tautkan dengan Google", "Associer avec Google", "Összekapcsolás Google-lel", "Google と連携", "連結 Google");
        Nv105T.p("gl114_linked", "Linked with Google ✓", "Tertaut dengan Google ✓", "Associé à Google ✓", "Google-lel összekapcsolva ✓", "Google と連携済み ✓", "已連結 Google ✓");
    }

    static void touch() {}


    public static String tierTogo(String s) {
        try { if (Nv113.lastSecret && !Nv113.supporter()) return ""; } catch (Throwable ignored) {}
        return s;
    }


    static volatile String why = "";
    static void why(String w) { if (w != null && w.length() > 0) why = w; }
    static void resetWhy() { why = ""; }
    static String whyS() { String w = why; return w == null || w.length() == 0 ? "" : " (" + w + ")"; }


    static String seg(String url) {
        try {
            String u = url;
            int q = u.indexOf('?'); if (q >= 0) u = u.substring(0, q);
            String[] p = u.split("/");
            for (int i = p.length - 1; i >= 0; i--) {
                String s = p[i];
                if (s.length() == 0) continue;
                if (s.length() > 18 || s.matches(".*[0-9].*[0-9].*[0-9].*")) continue;
                return s;
            }
        } catch (Throwable ignored) {}
        return "?";
    }

    static String exName(Throwable t) {
        if (t == null) return "";
        if (t instanceof java.net.SocketTimeoutException) return "timeout";
        if (t instanceof java.net.UnknownHostException) return "dns";
        if (t instanceof javax.net.ssl.SSLException) return "ssl";
        if (t instanceof java.net.ConnectException) return "connect";
        return t.getClass().getSimpleName();
    }
}
