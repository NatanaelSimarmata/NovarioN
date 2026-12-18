package com.novarion.app.nv;


public final class Nv107Cfg {
    private Nv107Cfg() {}

    public static final String SPOTIFY_WORKER_BASE = "https://plain-novarion-spotify.natanaelsimarmata77.workers.dev";

    public static String workerBase() {

        String b;
        try { b = Nv153GateHost.base(Nv153HostPure.SPOT); } catch (Throwable t) { b = SPOTIFY_WORKER_BASE; }
        if (b == null) b = "";
        b = b.trim();
        if (b.length() == 0 || b.contains("NOT-SET") || !b.startsWith("https://")) return null;
        while (b.endsWith("/")) b = b.substring(0, b.length() - 1);
        return b;
    }
}
