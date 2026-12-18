package com.novarion.app.nv;

/**
 * NovarioN 1.07 configuration.
 *
 * ===================== SET THIS =====================
 * SPOTIFY_WORKER_BASE = base URL of Nova's Cloudflare Worker (Spotify proxy),
 * e.g. "https://novarion-spotify.<account>.workers.dev" (no trailing slash needed).
 * While it still contains "NOT-SET", the Spotify tab falls back to the optional
 * user key (Settings > Account > Spotify) or shows the "needs a key" prompt.
 * ====================================================
 */
public final class Nv107Cfg {
    private Nv107Cfg() {}

    public static final String SPOTIFY_WORKER_BASE = "https://plain-novarion-spotify.natanaelsimarmata77.workers.dev";

    public static String workerBase() {
        // 1.23 r2 (task 11): subdomain chosen by Nv153GateHost (old natanaelsimarmata77 first, novarion only when the old one is gone)
        String b;
        try { b = Nv153GateHost.base(Nv153HostPure.SPOT); } catch (Throwable t) { b = SPOTIFY_WORKER_BASE; }
        if (b == null) b = "";
        b = b.trim();
        if (b.length() == 0 || b.contains("NOT-SET") || !b.startsWith("https://")) return null;
        while (b.endsWith("/")) b = b.substring(0, b.length() - 1);
        return b;
    }
}
