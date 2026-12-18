package com.novarion.app.nv;


final class Nv272LoginPure {
    private Nv272LoginPure() {}


    static String intentReturn(String url, String returnPrefix, String ownPackage) {
        if (url == null || returnPrefix == null) return null;
        if (!url.startsWith("intent://")) return null;
        int hash = url.indexOf('#');
        if (hash < 0) return null;
        String body = url.substring("intent://".length(), hash);
        if (body.length() == 0) return null;
        String frag = url.substring(hash + 1);
        if (!frag.startsWith("Intent;") && !frag.equals("Intent")) return null;
        String scheme = null, pkg = null;
        for (String part : frag.split(";")) {
            if (part.startsWith("scheme=")) scheme = part.substring(7);
            else if (part.startsWith("package=")) pkg = part.substring(8);

        }
        if (scheme == null || !scheme.matches("[a-zA-Z][a-zA-Z0-9+.-]*")) return null;
        if (pkg != null && ownPackage != null && !pkg.equals(ownPackage)) return null;
        String out = scheme + "://" + body;
        return out.startsWith(returnPrefix) ? out : null;
    }


    static final int MAX_AUTO_RETRY = 2;

    static boolean isHttp(String url) {
        return url != null && (url.startsWith("http://") || url.startsWith("https://"));
    }


    static boolean isTransient(String desc) {
        if (desc == null) return false;
        return desc.contains("ERR_CONNECTION_ABORTED")
                || desc.contains("ERR_CONNECTION_CLOSED")
                || desc.contains("ERR_CONNECTION_RESET")
                || desc.contains("ERR_CONNECTION_FAILED")
                || desc.contains("ERR_CONNECTION_TIMED_OUT")
                || desc.contains("ERR_TIMED_OUT")
                || desc.contains("ERR_NETWORK_CHANGED")
                || desc.contains("ERR_INTERNET_DISCONNECTED");
    }


    static boolean isPrefetch(java.util.Map<String, String> headers) {
        if (headers == null) return false;
        for (java.util.Map.Entry<String, String> e : headers.entrySet()) {
            String k = e.getKey() == null ? "" : e.getKey().toLowerCase(java.util.Locale.US);
            String v = e.getValue() == null ? "" : e.getValue().toLowerCase(java.util.Locale.US);
            if ((k.equals("sec-purpose") || k.equals("purpose") || k.equals("x-moz"))
                    && v.contains("prefetch")) return true;
        }
        return false;
    }


    static boolean shouldAutoRetry(String desc, String url,
            java.util.Map<String, String> headers, int retriesUsed) {
        return retriesUsed < MAX_AUTO_RETRY && isHttp(url)
                && !isPrefetch(headers) && isTransient(desc);
    }


    static boolean popupForward(String url) {
        return isHttp(url);
    }


    static final int PAGE_BLANK = 0, PAGE_PROCESSING = 1, PAGE_OK = 2;
    static final long BLANK_STUCK_MS = 15000, PROCESSING_STUCK_MS = 18000;


    static int pageState(String js) {
        if (js == null) return PAGE_BLANK;
        String s = js.trim();
        if (s.equals("null")) return PAGE_BLANK;
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\""))
            s = s.substring(1, s.length() - 1);

        s = s.replace("\\n", " ").replace("\\t", " ").replace("\\r", " ")
             .replace("\\\"", "\"").replace("\\\\", "\\").trim();
        if (s.length() == 0) return PAGE_BLANK;
        if (s.contains("Memproses permintaan") || s.contains("Processing your request")
                || s.contains("Traitement de votre demande") || s.contains("feldolgoz")
                || s.contains("処理しています") || s.contains("正在處理"))
            return PAGE_PROCESSING;
        return PAGE_OK;
    }


    static boolean pageStuck(long blankSince, long processingSince, long now) {
        return (blankSince > 0 && now - blankSince > BLANK_STUCK_MS)
                || (processingSince > 0 && now - processingSince > PROCESSING_STUCK_MS);
    }
}
