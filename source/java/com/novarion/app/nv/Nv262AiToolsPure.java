package com.novarion.app.nv;


public final class Nv262AiToolsPure {
    private Nv262AiToolsPure() {}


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


    static String shortSize(long bytes) {
        if (bytes <= 0) return "0 MB";
        if (bytes < 1048576L) return oneDecimal(bytes / 1024.0) + " KB";
        return oneDecimal(bytes / 1048576.0) + " MB";
    }

    private static String oneDecimal(double v) {
        long t = Math.round(v * 10.0);
        return (t / 10) + "," + (t % 10);
    }


    static String exact(long bytes) {
        if (bytes <= 0) return "0 MB (0 byte)";
        return shortSize(bytes) + " (" + group(bytes) + " byte)";
    }


    static long allNeed(long[] modelNeeds, long runtimeNeed) {
        long s = Math.max(0, runtimeNeed);
        if (modelNeeds != null) for (long n : modelNeeds) s += Math.max(0, n);
        return s;
    }


    static boolean canDeleteRuntime(int installedModelFiles, boolean anyDownloadRunning) {
        return installedModelFiles <= 0 && !anyDownloadRunning;
    }
}
