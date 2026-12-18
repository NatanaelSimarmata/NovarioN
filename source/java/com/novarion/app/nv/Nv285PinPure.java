package com.novarion.app.nv;

import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;

/**
 * 285 (1.22) murni: inti pin sidik jari sertifikat TLS (TOFU) untuk Cast + WebDAV self-signed.
 * Dipakai Nv285Pin (Android, simpan di prefs) dan Nv149LmHttp (murni, hook dipasang Android).
 * Aturan: pin kosong -> simpan + terima; sama -> terima; beda -> tolak; store tidak ada -> tolak.
 */
final class Nv285PinPure {
    private Nv285PinPure() {}

    /** Penanda di pesan CertificateException supaya pemanggil tahu ini pin mismatch, bukan TLS rusak. */
    static final String MISMATCH = "pin mismatch";

    interface Store { String get(String key); void put(String key, String fp); }

    /** SHA-256 sertifikat daun, hex kecil. */
    static String fingerprint(X509Certificate cert) throws CertificateException {
        if (cert == null) throw new CertificateException("no certificate");
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(cert.getEncoded());
            StringBuilder b = new StringBuilder(d.length * 2);
            for (byte x : d) b.append(Character.forDigit((x >> 4) & 15, 16)).append(Character.forDigit(x & 15, 16));
            return b.toString();
        } catch (CertificateException e) { throw e; }
        catch (Exception e) { throw new CertificateException("fingerprint failed"); }
    }

    static void verify(Store store, String key, X509Certificate[] chain) throws CertificateException {
        if (chain == null || chain.length == 0 || chain[0] == null)
            throw new CertificateException("no certificate");
        if (store == null) throw new CertificateException("pin store unavailable");
        String fp = fingerprint(chain[0]);
        synchronized (Nv285PinPure.class) {
            String old = store.get(key);
            if (old == null || old.length() == 0) {
                store.put(key, fp);
                // pastikan benar-benar tersimpan; kalau tidak, jangan pura-pura ter-pin
                if (!fp.equals(store.get(key))) throw new CertificateException("pin store unavailable");
                return;
            }
            if (!old.equals(fp))
                throw new CertificateException("certificate changed (" + MISMATCH + ") for " + key);
        }
    }

    /** True kalau rantai sebab kegagalan TLS adalah pin mismatch. */
    static boolean isMismatch(Throwable t) {
        for (Throwable x = t; x != null; x = x.getCause()) {
            String m = x.getMessage();
            if (m != null && m.contains(MISMATCH)) return true;
            if (x.getCause() == x) break;
        }
        return false;
    }
}
