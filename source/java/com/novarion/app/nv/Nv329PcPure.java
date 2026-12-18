package com.novarion.app.nv;

/** 329 PC Connect pure helpers: PIN check, command parsing, HTML escaping. */
final class Nv329PcPure {
    private Nv329PcPure() {}

    static boolean pinOk(String given, String pin) {
        if (given == null || pin == null || pin.length() != 6) return false;
        int diff = given.length() ^ pin.length();
        for (int i = 0; i < pin.length() && i < given.length(); i++) diff |= given.charAt(i) ^ pin.charAt(i);
        return diff == 0;
    }

    /** Query param value (URL-decoded minimally), null when absent. */
    static String param(String query, String key) {
        if (query == null) return null;
        for (String part : query.split("&")) {
            int eq = part.indexOf('=');
            if (eq > 0 && part.substring(0, eq).equals(key)) {
                try { return java.net.URLDecoder.decode(part.substring(eq + 1), "UTF-8"); }
                catch (Throwable t) { return part.substring(eq + 1); }
            }
        }
        return null;
    }

    static boolean knownCmd(String cmd) {
        return "play".equals(cmd) || "pause".equals(cmd) || "next".equals(cmd)
                || "prev".equals(cmd) || "volup".equals(cmd) || "voldown".equals(cmd)
                || "seek".equals(cmd);
    }

    static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    static String mmss(long ms) {
        if (ms < 0) ms = 0;
        long sec = ms / 1000;
        return (sec / 60) + ":" + String.format(java.util.Locale.ROOT, "%02d", sec % 60);
    }
}
