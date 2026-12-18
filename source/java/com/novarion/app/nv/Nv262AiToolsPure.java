package com.novarion.app.nv;

/**
 * NovarioN 262 pure helpers for Penyimpanan > Alat AI (Nova 2026-12-16 22:04):
 * exact size formatting and the shared-runtime safety rules. No Android deps,
 * host-tested in qa262.
 */
public final class Nv262AiToolsPure {
    private Nv262AiToolsPure() {}

    /** Grouped integer with '.' thousands separator (id-ID style), deterministic. */
    static String group(long v) {
        String s = Long.toString(Math.abs(v));
        StringBuilder b = new StringBuilder();
        if (v < 0) b.append('-');
        for (int i = 0; i < s.length(); i++) {
            if (i > 0 && (s.length() - i) % 3 == 0) b.append('.');
            b.append(s.charAt(i));
        }
        return b.toString();
    }

    /** Short size, one decimal, decimal comma: "12,3 MB" / "512,0 KB" / "0 MB". */
    static String shortSize(long bytes) {
        if (bytes <= 0) return "0 MB";
        if (bytes < 1048576L) return oneDecimal(bytes / 1024.0) + " KB";
        return oneDecimal(bytes / 1048576.0) + " MB";
    }

    private static String oneDecimal(double v) {
        long t = Math.round(v * 10.0);
        return (t / 10) + "," + (t % 10);
    }

    /** Exact size: short form plus the precise byte count, e.g. "12,3 MB (12.901.344 byte)". */
    static String exact(long bytes) {
        if (bytes <= 0) return "0 MB (0 byte)";
        return shortSize(bytes) + " (" + group(bytes) + " byte)";
    }

    /**
     * Total download still needed for every missing model. The shared runtime
     * (ONNX Runtime + engine jar) is counted ONCE even though each model's own
     * "need" figure includes it when it is missing.
     * modelNeeds[i] = bytes for model i alone (licence included, runtime excluded).
     */
    static long allNeed(long[] modelNeeds, long runtimeNeed) {
        long s = Math.max(0, runtimeNeed);
        if (modelNeeds != null) for (long n : modelNeeds) s += Math.max(0, n);
        return s;
    }

    /**
     * The shared runtime may only be deleted when no installed model file needs
     * it and no download is running. Deleting it under an installed model would
     * silently break that model (it would show downloaded but never run).
     */
    static boolean canDeleteRuntime(int installedModelFiles, boolean anyDownloadRunning) {
        return installedModelFiles <= 0 && !anyDownloadRunning;
    }
}
