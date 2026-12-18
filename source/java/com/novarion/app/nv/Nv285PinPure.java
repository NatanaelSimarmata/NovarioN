package com.novarion.app.nv;

import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;


final class Nv285PinPure {
    private Nv285PinPure() {}


    static final String MISMATCH = "pin mismatch";

    interface Store { String get(String key); void put(String key, String fp); }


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

                if (!fp.equals(store.get(key))) throw new CertificateException("pin store unavailable");
                return;
            }
            if (!old.equals(fp))
                throw new CertificateException("certificate changed (" + MISMATCH + ") for " + key);
        }
    }


    static boolean isMismatch(Throwable t) {
        for (Throwable x = t; x != null; x = x.getCause()) {
            String m = x.getMessage();
            if (m != null && m.contains(MISMATCH)) return true;
            if (x.getCause() == x) break;
        }
        return false;
    }
}
