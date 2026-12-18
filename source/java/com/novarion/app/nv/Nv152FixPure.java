package com.novarion.app.nv;


public final class Nv152FixPure {
    private Nv152FixPure() {}


    public static final long OK_MS = 10 * 60 * 1000L, RETRY_MS = 30 * 1000L;

    public static long nextAt(long now, boolean ok) { return now + (ok ? OK_MS : RETRY_MS); }

    public static boolean mayFetch(long now, long nextAt, boolean fetching) { return !fetching && now >= nextAt; }


    public static String effEngine(String declared, boolean declaredInstalled, String onnxSha, String legacySha, boolean legacyInstalled) {
        if (declaredInstalled || declared == null) return declared;
        if (onnxSha != null && onnxSha.equalsIgnoreCase(legacySha) && legacyInstalled) return "v1";
        return declared;
    }


    public static boolean rtRequired(String local) { return local != null && !local.toLowerCase(java.util.Locale.ROOT).endsWith(".txt"); }
}
