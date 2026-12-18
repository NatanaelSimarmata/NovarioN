package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONObject;

import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * NovarioN 1.06 vc43 — App Check token for the Firebase AI Logic REST call (header X-Firebase-AppCheck).
 *
 * Flow (same as the Firebase Play Integrity provider): firebaseappcheck v1 generatePlayIntegrityChallenge (API key)
 * -> Play Integrity classic request with nonce = challenge + cloud project number -> exchangePlayIntegrityToken
 * {playIntegrityToken} -> {token, ttl}. Token cached in prefs until expiry (5 min margin).
 *
 * The app has NO Play Integrity client library and NO Firebase/GMS SDK (all Firebase use is REST), so the Play
 * Integrity step is called through reflection and is simply unavailable in vc43 -> token() returns null and the
 * request goes out WITHOUT the header (works while App Check for AI Logic is unenforced). What is missing is listed in
 * NOTES-143-ai.md. The Firebase Android app id and the Cloud project number are read from Firestore config/ai
 * (fields acApp, acNum) so they can be filled in without a new build; no hard-coded id exists in the app today.
 */
final class Nv143AiCheck {
    private Nv143AiCheck() {}

    static final String TAG = "Nv143AiCheck";
    static final String HOST = "https://firebaseappcheck.googleapis.com/v1/projects/";
    static final String K_TOK = "ac143_tok", K_EXP = "ac143_exp";
    static volatile long nextTry;   // backoff after a failure / unavailable provider

    static final String DEFAULT_NUM = "724703166448";
    static volatile String cfgApp, cfgNum;   // set by Nv142Ai.readConfig from config/ai

    static SharedPreferences sp() { return NvCtx.prefs(); }

    /** Play Integrity client classes present in this APK? (false in vc43, true from 1.07 vc44). */
    static boolean providerAvailable() {
        try { Class.forName("com.google.android.play.core.integrity.IntegrityManagerFactory"); Class.forName("com.google.android.gms.tasks.Tasks"); return true; }
        catch (Throwable t) { return false; }
    }

    /** Blocking (background thread). Cached / fresh App Check token, or null (then no header is sent). */
    static String token(Context c) {
        long now = System.currentTimeMillis();
        try {
            String t = sp().getString(K_TOK, null);
            long exp = sp().getLong(K_EXP, 0);
            if (Nv143AiPure.tokenValid(t, exp, now)) return t;
        } catch (Throwable ignored) {}
        if (now < nextTry) return null;
        String app = cfgApp, num = cfgNum;
        // 1.07 vc44: Play Integrity library is bundled now. Cloud project number of novarion31 (public, = OAuth client prefix);
        // the Firebase Android app id still comes from config/ai acApp (set after the app is registered in Firebase).
        if (num == null || num.trim().length() == 0) num = DEFAULT_NUM;
        if (app == null || app.length() == 0 || num == null || num.length() == 0 || !providerAvailable()) { nextTry = now + 30 * 60 * 1000L; return null; }
        try {
            String key = Nv113Glink.apiKey(c);
            String base = HOST + Nv142Ai.PROJECT + "/apps/" + app;
            JSONObject ch = post(c, base + ":generatePlayIntegrityChallenge", "{}", key);
            String challenge = ch == null ? null : ch.optString("challenge", null);
            if (challenge == null) { fail("challenge " + (ch == null ? "null" : ch.optInt("_code"))); return null; }
            String it = integrity(c, challenge, Long.parseLong(num.trim()));
            if (it == null) { fail("integrity"); return null; }
            JSONObject ex = post(c, base + ":exchangePlayIntegrityToken", new JSONObject().put("playIntegrityToken", it).toString(), key);
            String tok = ex == null ? null : ex.optString("token", null);
            long ttl = ex == null ? 0 : Nv143AiPure.ttlMs(ex.optString("ttl", null));
            if (tok == null || ttl <= 0) { fail("exchange " + (ex == null ? "null" : ex.optInt("_code"))); return null; }
            sp().edit().putString(K_TOK, tok).putLong(K_EXP, now + ttl).apply();
            return tok;
        } catch (Throwable t) { Log.w(TAG, "token", t); fail("ex"); return null; }
    }

    static void fail(String why) { Log.w(TAG, "no App Check token: " + why); nextTry = System.currentTimeMillis() + 10 * 60 * 1000L; }

    /** Play Integrity classic request via reflection (library not bundled in vc43). */
    static String integrity(Context c, String nonce, long cloudNum) throws Exception {
        Class<?> fac = Class.forName("com.google.android.play.core.integrity.IntegrityManagerFactory");
        Object mgr = fac.getMethod("create", Context.class).invoke(null, c.getApplicationContext());
        Class<?> reqC = Class.forName("com.google.android.play.core.integrity.IntegrityTokenRequest");
        Object b = reqC.getMethod("builder").invoke(null);
        b = b.getClass().getMethod("setNonce", String.class).invoke(b, nonce);
        b = b.getClass().getMethod("setCloudProjectNumber", long.class).invoke(b, cloudNum);
        Object req = b.getClass().getMethod("build").invoke(b);
        Method rq = null;
        for (Method m : mgr.getClass().getMethods()) if (m.getName().equals("requestIntegrityToken") && m.getParameterTypes().length == 1) rq = m;
        if (rq == null) return null;
        Object task = rq.invoke(mgr, req);
        Class<?> tasks = Class.forName("com.google.android.gms.tasks.Tasks");
        Class<?> taskC = Class.forName("com.google.android.gms.tasks.Task");
        Object resp = tasks.getMethod("await", taskC, long.class, TimeUnit.class).invoke(null, task, 30L, TimeUnit.SECONDS);
        Object tok = resp.getClass().getMethod("token").invoke(resp);
        return tok == null ? null : tok.toString();
    }

    static JSONObject post(Context c, String url, String body, String key) {
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(url).openConnection();
            h.setRequestMethod("POST"); h.setConnectTimeout(15000); h.setReadTimeout(30000); h.setDoOutput(true);
            List<String[]> hs = Nv142Ai.headers(c, key, null);
            for (String[] kv : hs) if (!kv[0].equals("x-goog-api-client")) h.setRequestProperty(kv[0], kv[1]);
            OutputStream os = h.getOutputStream(); os.write(body.getBytes("UTF-8")); os.close();
            int code = h.getResponseCode();
            String s = Nv142Ai.read(code < 400 ? h.getInputStream() : h.getErrorStream());
            JSONObject o = s.trim().startsWith("{") ? new JSONObject(s) : new JSONObject();
            o.put("_code", code);
            return o;
        } catch (Throwable t) { Log.w(TAG, "post", t); return null; }
        finally { try { if (h != null) h.disconnect(); } catch (Throwable ignored) {} }
    }

    /** Drop the cached token (e.g. after a 401/403 that mentions App Check). */
    static void clear() { try { sp().edit().remove(K_TOK).remove(K_EXP).apply(); } catch (Throwable ignored) {} nextTry = 0; }
}
