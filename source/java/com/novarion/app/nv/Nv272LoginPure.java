package com.novarion.app.nv;

/**
 * 272 — URL balik login Google dari worker glink (murni, tanpa android.*).
 *
 * Root cause layar putih "Tautkan ke Google" (1.17, sesudah uninstall):
 * worker /cb menjawab 302 Location: intent://glink?t=…&s=…&n=…#Intent;
 * scheme=novarion;package=com.NovarioN.app;end — bentuk yang di browser
 * eksternal diterjemahkan Chrome jadi intent ke aplikasi. Di WebView
 * in-app (258) tidak ada yang menerjemahkan: intercept hanya mengenal
 * awalan "novarion://glink", skema "intent" diblokir diam-diam, token
 * tidak pernah sampai ke aplikasi, dan WebView tertinggal di halaman
 * kosong sesudah form_post Google (putih, tanpa error, tanpa jalan keluar
 * selain Tutup). Di sini intent:// itu diterjemahkan balik jadi
 * novarion://glink?… HANYA bila scheme-nya persis awalan balik yang
 * diharapkan dan package-nya (bila ada) persis package aplikasi sendiri;
 * selain itu null = tetap diblokir. Tidak pernah membuka intent asing,
 * S.browser_fallback_url diabaikan total.
 */
final class Nv272LoginPure {
    private Nv272LoginPure() {}

    /** intent://glink?t=…#Intent;scheme=novarion;package=…;end -> novarion://glink?t=…
     *  null bila bukan intent balik yang sah untuk returnPrefix ini. */
    static String intentReturn(String url, String returnPrefix, String ownPackage) {
        if (url == null || returnPrefix == null) return null;
        if (!url.startsWith("intent://")) return null;
        int hash = url.indexOf('#');
        if (hash < 0) return null;
        String body = url.substring("intent://".length(), hash);   // glink?t=…&s=…&n=… (encoding utuh)
        if (body.length() == 0) return null;
        String frag = url.substring(hash + 1);                      // Intent;scheme=…;package=…;end
        if (!frag.startsWith("Intent;") && !frag.equals("Intent")) return null;
        String scheme = null, pkg = null;
        for (String part : frag.split(";")) {
            if (part.startsWith("scheme=")) scheme = part.substring(7);
            else if (part.startsWith("package=")) pkg = part.substring(8);
            // S.browser_fallback_url=… dan extra lain: diabaikan, tidak pernah dibuka.
        }
        if (scheme == null || !scheme.matches("[a-zA-Z][a-zA-Z0-9+.-]*")) return null;
        if (pkg != null && ownPackage != null && !pkg.equals(ownPackage)) return null;
        String out = scheme + "://" + body;
        return out.startsWith(returnPrefix) ? out : null;
    }

    // ---- 277: ERR_CONNECTION_ABORTED di tes 1.18 ----
    // -103 CONNECTION_ABORTED = transport putus (ACK tidak diterima), BUKAN
    // penolakan Google/UA/cookie (itu halaman HTTP) dan BUKAN intercept kita
    // (shouldInterceptRequest selalu return null; tidak ada respons kosong).
    // Yang salah di kode 272: satu abort transien langsung jadi layar error
    // permanen — tidak ada retry otomatis, error prefetch/non-http ikut
    // ditampilkan sebagai kegagalan halaman, dan overlay error tidak pernah
    // dibersihkan navigasi berikutnya yang berhasil. Keputusan murninya di sini.

    static final int MAX_AUTO_RETRY = 2;

    static boolean isHttp(String url) {
        return url != null && (url.startsWith("http://") || url.startsWith("https://"));
    }

    /** Error jaringan transien yang layak diulang otomatis dari awal login. */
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

    /** Prefetch spekulatif (Sec-Purpose/Purpose: prefetch) bukan navigasi yang
     *  terlihat; WebView baru melaporkannya sebagai error main-frame. Abaikan. */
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

    /** true = error ini boleh memicu muat ulang otomatis (bukan layar error). */
    static boolean shouldAutoRetry(String desc, String url,
            java.util.Map<String, String> headers, int retriesUsed) {
        return retriesUsed < MAX_AUTO_RETRY && isHttp(url)
                && !isPrefetch(headers) && isTransient(desc);
    }

    /** Popup hanya boleh meneruskan http/https ke WebView utama. about:blank /
     *  data: dari window.open kosong TIDAK boleh dimuat ke utama — itu
     *  menimpa/meng-abort halaman Google yang sedang jalan jadi putih. */
    static boolean popupForward(String url) {
        return isHttp(url);
    }

    // ---- 286: putih diam sesudah onPageFinished (tes 1.22 Nova) ----
    // Halaman yang "selesai" dimuat tapi kosong (putih) membunuh watchdog
    // 283 (gen naik di onPageFinished) dan detektor 284 hanya mengenal teks
    // "Memproses…" — halaman kosong tidak mengandung teks itu, jadi tick
    // 284 menjadwal ulang dirinya selamanya tanpa overlay. Klasifikasi
    // keadaan halaman dari hasil evaluateJavascript(innerText) di sini:
    // BLANK (kosong/putih), PROCESSING (interstitial Google), OK (ada teks
    // nyata: pilihan akun/password/error Google — jangan diganggu).

    static final int PAGE_BLANK = 0, PAGE_PROCESSING = 1, PAGE_OK = 2;
    static final long BLANK_STUCK_MS = 15000, PROCESSING_STUCK_MS = 18000;

    /** js = hasil evaluateJavascript (string JSON, mis. "\"Pilih akun\""),
     *  null/"null" bila JS tidak menjawab. */
    static int pageState(String js) {
        if (js == null) return PAGE_BLANK;
        String s = js.trim();
        if (s.equals("null")) return PAGE_BLANK;
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\""))
            s = s.substring(1, s.length() - 1);
        // Lepas escape JSON seperlunya untuk uji kosong/frasa.
        s = s.replace("\\n", " ").replace("\\t", " ").replace("\\r", " ")
             .replace("\\\"", "\"").replace("\\\\", "\\").trim();
        if (s.length() == 0) return PAGE_BLANK;
        if (s.contains("Memproses permintaan") || s.contains("Processing your request")
                || s.contains("Traitement de votre demande") || s.contains("feldolgoz")
                || s.contains("処理しています") || s.contains("正在處理"))
            return PAGE_PROCESSING;
        return PAGE_OK;
    }

    /** true = halaman kosong/Memproses sudah terlalu lama: tampilkan overlay
     *  pesan + Coba lagi + Buka di browser (halaman tetap jalan di belakang,
     *  overlay hilang sendiri bila teks nyata akhirnya muncul). */
    static boolean pageStuck(long blankSince, long processingSince, long now) {
        return (blankSince > 0 && now - blankSince > BLANK_STUCK_MS)
                || (processingSince > 0 && now - processingSince > PROCESSING_STUCK_MS);
    }
}
