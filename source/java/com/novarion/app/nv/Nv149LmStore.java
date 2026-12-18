package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import android.util.Log;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.12 vc49 (worker lm) — Musik lokal settings store: prefs file "nv149_lm" (MODE_PRIVATE, excluded from
 * backup + device transfer by patch149_lm.py, never part of Google sync / Cadangkan).
 * Server passwords: AES-256-GCM with a non-exportable Android Keystore key ("nv149_lm_key"); only iv+ciphertext is stored.
 * Passwords are never logged (only exception class names).
 */
final class Nv149LmStore {
    static final String TAG = "Nv149Lm";
    static final String PREFS = "nv149_lm", ALIAS = "nv149_lm_key";

    private Nv149LmStore() {}

    static SharedPreferences sp(Context c) {
        Nv285Pin.install();   // 285: semua jalur WebDAV lewat store ini; hook pin harus terpasang sebelum Dav dipakai
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // =================================================================== servers
    static List<Nv149LmNet.Server> servers(Context c) {
        List<Nv149LmNet.Server> out = new ArrayList<Nv149LmNet.Server>();
        try {
            JSONArray a = new JSONArray(sp(c).getString("servers", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Nv149LmNet.Server s = new Nv149LmNet.Server();
                s.id = o.optString("id"); s.name = o.optString("name"); s.type = o.optInt("type");
                s.url = o.optString("url", null); s.host = o.optString("host", null); s.share = o.optString("share", null);
                s.sub = o.optString("sub", ""); s.domain = o.optString("domain", ""); s.port = o.optInt("port", 0);
                s.user = o.optString("user", ""); s.trust = o.optBoolean("trust", false);
                out.add(s);
            }
        } catch (Throwable t) { Log.w(TAG, "servers: " + t.getClass().getSimpleName()); }
        return out;
    }

    /** Server with its password decrypted (for connecting). null if unknown. */
    static Nv149LmNet.Server server(Context c, String id) {
        for (Nv149LmNet.Server s : servers(c)) if (s.id.equals(id)) { s.pass = pass(c, id); return s; }
        return null;
    }

    static synchronized void save(Context c, Nv149LmNet.Server s, String password) {
        List<Nv149LmNet.Server> all = servers(c);
        boolean found = false;
        for (int i = 0; i < all.size(); i++) if (all.get(i).id.equals(s.id)) { all.set(i, s); found = true; }
        if (!found) all.add(s);
        write(c, all);
        if (password != null) setPass(c, s.id, password);
        Nv149LmNet.drop(s.id);
    }

    static synchronized void remove(Context c, String id) {
        List<Nv149LmNet.Server> all = servers(c);
        for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).id.equals(id)) all.remove(i);
        write(c, all);
        sp(c).edit().remove("pw_" + id).apply();
        Nv149LmNet.drop(id);
    }

    static void write(Context c, List<Nv149LmNet.Server> all) {
        try {
            JSONArray a = new JSONArray();
            for (Nv149LmNet.Server s : all) {
                JSONObject o = new JSONObject();
                o.put("id", s.id); o.put("name", s.name == null ? "" : s.name); o.put("type", s.type);
                if (s.url != null) o.put("url", s.url);
                if (s.host != null) o.put("host", s.host);
                if (s.share != null) o.put("share", s.share);
                o.put("sub", s.sub == null ? "" : s.sub); o.put("domain", s.domain == null ? "" : s.domain);
                o.put("port", s.port); o.put("user", s.user == null ? "" : s.user); o.put("trust", s.trust);
                a.put(o);   // never the password
            }
            sp(c).edit().putString("servers", a.toString()).apply();
        } catch (Throwable t) { Log.w(TAG, "write: " + t.getClass().getSimpleName()); }
    }

    // =================================================================== Keystore AES-GCM
    static javax.crypto.SecretKey key() throws Exception {
        java.security.KeyStore ks = java.security.KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        java.security.Key k = ks.getKey(ALIAS, null);
        if (k instanceof javax.crypto.SecretKey) return (javax.crypto.SecretKey) k;
        javax.crypto.KeyGenerator g = javax.crypto.KeyGenerator.getInstance("AES", "AndroidKeyStore");
        g.init(new android.security.keystore.KeyGenParameterSpec.Builder(ALIAS,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT | android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return g.generateKey();
    }

    static void setPass(Context c, String id, String pw) {
        try {
            if (pw.length() == 0) { sp(c).edit().remove("pw_" + id).apply(); return; }
            javax.crypto.Cipher ci = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
            ci.init(javax.crypto.Cipher.ENCRYPT_MODE, key());
            byte[] iv = ci.getIV(), ct = ci.doFinal(pw.getBytes("UTF-8"));
            byte[] all = new byte[1 + iv.length + ct.length];
            all[0] = (byte) iv.length;
            System.arraycopy(iv, 0, all, 1, iv.length);
            System.arraycopy(ct, 0, all, 1 + iv.length, ct.length);
            sp(c).edit().putString("pw_" + id, Base64.encodeToString(all, Base64.NO_WRAP)).apply();
        } catch (Throwable t) { Log.w(TAG, "enc: " + t.getClass().getSimpleName()); }
    }

    static String pass(Context c, String id) {
        String v = sp(c).getString("pw_" + id, null);
        if (v == null) return "";
        try {
            byte[] all = Base64.decode(v, Base64.NO_WRAP);
            int n = all[0] & 0xff;
            byte[] iv = new byte[n];
            System.arraycopy(all, 1, iv, 0, n);
            javax.crypto.Cipher ci = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
            ci.init(javax.crypto.Cipher.DECRYPT_MODE, key(), new javax.crypto.spec.GCMParameterSpec(128, iv));
            return new String(ci.doFinal(all, 1 + n, all.length - 1 - n), "UTF-8");
        } catch (Throwable t) { Log.w(TAG, "dec: " + t.getClass().getSimpleName()); return ""; }
    }

    static boolean hasPass(Context c, String id) { return sp(c).contains("pw_" + id); }

    // =================================================================== library settings
    static List<String> list(Context c, String k) {
        List<String> out = new ArrayList<String>();
        try { JSONArray a = new JSONArray(sp(c).getString(k, "[]")); for (int i = 0; i < a.length(); i++) out.add(a.getString(i)); } catch (Throwable ignored) {}
        return out;
    }

    static void putList(Context c, String k, List<String> v) {
        JSONArray a = new JSONArray();
        for (String s : v) a.put(s);
        sp(c).edit().putString(k, a.toString()).apply();
    }

    /** Tag overrides (Edit info): id -> {t, a, l}. */
    static JSONObject overrides(Context c) {
        try { return new JSONObject(sp(c).getString("ovr", "{}")); } catch (Throwable t) { return new JSONObject(); }
    }

    static synchronized void setOverride(Context c, String id, String title, String artist, String album) {
        try {
            JSONObject all = overrides(c);
            if (title == null && artist == null && album == null) all.remove(id);
            else {
                JSONObject o = new JSONObject();
                if (title != null) o.put("t", title);
                if (artist != null) o.put("a", artist);
                if (album != null) o.put("l", album);
                all.put(id, o);
            }
            sp(c).edit().putString("ovr", all.toString()).apply();
        } catch (Throwable t) { Log.w(TAG, "ovr: " + t.getClass().getSimpleName()); }
    }
}
