package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Locale;
import javax.net.ssl.X509TrustManager;

/**
 * 285 (1.22, Nova setuju 2026-12-17): pin sidik jari sertifikat TLS (TOFU) untuk dua jalur
 * self-signed LAN yang dulu trust-all kosong (audit 1.20: Nv149CastNet$1 + Nv149LmHttp$1).
 * Cast memang wajib self-signed (tidak ada CA publik) dan WebDAV NAS rumah opt-in per server;
 * keduanya sudah dikunci LAN-only, jadi menghapus trust-all mentah-mentah mematikan fitur.
 * Sekarang: sambungan pertama menyimpan SHA-256 sertifikat daun, berikutnya checkServerTrusted
 * menolak kalau sidik jari berubah (perangkat/server lain menyamar di LAN yang sama).
 * Pin berubah sah (sertifikat diganti): user konfirmasi ulang eksplisit — Cast ketuk perangkat
 * sekali lagi, WebDAV simpan ulang server (save anyway) — lalu pin lama dilupakan.
 * Pin disimpan di prefs privat "nv285_tls_pin", tidak ikut sinkron/cadangan.
 */
public final class Nv285Pin {
    private Nv285Pin() {}

    static final String TAG = "Nv285Pin";
    static final String PREFS = "nv285_tls_pin";

    static SharedPreferences sp() {
        Context c = NvCtx.ctx();
        if (c == null) return null;
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Pasang hook pin ke klien WebDAV murni (Nv149LmHttp tidak boleh kenal Android). Idempoten. */
    public static void install() {
        if (Nv149LmHttp.PIN != null) return;
        Nv149LmHttp.PIN = new Nv285PinPure.Store() {
            public String get(String key) {
                SharedPreferences p = sp();
                return p == null ? null : p.getString(key, null);
            }
            public void put(String key, String fp) {
                SharedPreferences p = sp();
                if (p != null) p.edit().putString(key, fp).commit();
            }
        };
    }

    /** Kunci pin: jenis + identitas stabil (id perangkat Cast / host:port WebDAV), huruf kecil. */
    static String key(String kind, String id) {
        return kind + "|" + (id == null ? "" : id.trim().toLowerCase(Locale.ROOT));
    }

    static void verify(String key, X509Certificate[] chain) throws CertificateException {
        boolean first = Nv149LmHttp.PIN == null || Nv149LmHttp.PIN.get(key) == null;
        Nv285PinPure.verify(Nv149LmHttp.PIN, key, chain);
        if (first) Log.i(TAG, "pinned " + key);
    }

    /** TrustManager TOFU untuk satu identitas (Cast). checkServerTrusted berisi validasi pin sungguhan. */
    public static X509TrustManager manager(final String kind, final String id) {
        install();
        final String k = key(kind, id);
        return new X509TrustManager() {
            public void checkClientTrusted(X509Certificate[] c, String a) throws CertificateException {
                throw new CertificateException("client certificates not accepted");
            }
            public void checkServerTrusted(X509Certificate[] c, String a) throws CertificateException {
                verify(k, c);
            }
            public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
        };
    }

    /** Lupakan pin (konfirmasi ulang eksplisit user sesudah sertifikat berubah sah). */
    public static void forget(String kind, String id) {
        SharedPreferences p = sp();
        if (p != null) p.edit().remove(key(kind, id)).commit();
        Log.i(TAG, "forgot pin " + key(kind, id));
    }

    /** Lupakan pin WebDAV dari URL server (host:port), dipanggil saat user simpan ulang server. */
    public static void forgetWebDav(String url) {
        try {
            java.net.URI u = new java.net.URI(url);
            String host = u.getHost();
            if (host == null) return;
            int port = u.getPort() > 0 ? u.getPort() : 443;
            forget("webdav", host + ":" + port);
        } catch (Throwable ignored) {}
    }

    static boolean isMismatch(Throwable t) { return Nv285PinPure.isMismatch(t); }
}
