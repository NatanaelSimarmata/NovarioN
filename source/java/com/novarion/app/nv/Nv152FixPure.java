package com.novarion.app.nv;

/**
 * NovarioN 1.23 vc23 C9 (worker fix): pure decisions of the AI model registry (Nv138Ai), no android.* — unit-tested in qa152/fix.
 */
public final class Nv152FixPure {
    private Nv152FixPure() {}

    /** After a successful manifest fetch: next check in 10 min. After a failure: retry after 30 s (was 10 min). */
    public static final long OK_MS = 10 * 60 * 1000L, RETRY_MS = 30 * 1000L;

    public static long nextAt(long now, boolean ok) { return now + (ok ? OK_MS : RETRY_MS); }

    public static boolean mayFetch(long now, long nextAt, boolean fetching) { return !fetching && now >= nextAt; }

    /**
     * Engine a model really runs with. The declared engine when its jar is installed; otherwise the old pack-1 engine "v1" for the
     * identical pack-1 SCNet file (vc32–vc37 installs, Nv132Eng is bit-identical with Nv138Eng for SCNet), when that jar is installed.
     */
    public static String effEngine(String declared, boolean declaredInstalled, String onnxSha, String legacySha, boolean legacyInstalled) {
        if (declaredInstalled || declared == null) return declared;
        if (onnxSha != null && onnxSha.equalsIgnoreCase(legacySha) && legacyInstalled) return "v1";
        return declared;
    }

    /** Runtime files needed to RUN a model: native libraries etc. Licence / notice texts are downloaded too but never block readiness. */
    public static boolean rtRequired(String local) { return local != null && !local.toLowerCase(java.util.Locale.ROOT).endsWith(".txt"); }
}
