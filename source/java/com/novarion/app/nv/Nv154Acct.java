package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.DateFormat;
import java.util.Date;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import org.json.JSONObject;

/**
 * NovarioN 1.23 r3 worker "acct" (item 6): the Google identity survives slow / broken networks.
 *
 *  - auth(): replaces base NvFb.auth() (patch154_acct.py makes NvFb.auth() a one-line call to this). Same contract
 *    (returns the current Firebase uid or null, keeps novarion_fb uid/idt/rt/exp), but:
 *      * a failed refresh is only "dead" when securetoken says so (TOKEN_EXPIRED, USER_DISABLED, USER_NOT_FOUND,
 *        INVALID_REFRESH_TOKEN, MISSING_REFRESH_TOKEN); timeouts / no network / 5xx / 429 / 403 return null and keep
 *        the session for the next try (backoff 3 s .. 60 s) — base auth() signed up a NEW anonymous uid here;
 *      * a Google session is never replaced by accounts:signUp, even when dead: uid + identity stay, the Akun NovarioN
 *        card offers "Masuk ulang dengan Google" (same account back, data kept) — no gate;
 *      * one refresh at a time (lock), never blocking the main thread;
 *      * the Google session (uid + refresh token) is backed up so Nv143Ac.audit can put it back if anything else
 *        ever overwrites uid.
 *  - record()/diagLine(): 'Terakhir keluar akun: <alasan> · <waktu>' (Akun NovarioN, only after such an event).
 */
public final class Nv154Acct {
    private Nv154Acct() {}

    static final String TAG = "Nv154Acct";
    // novarion_fb (not part of .backup): backed-up Google session
    static final String K_GS_UID = "nv154_gs_uid", K_GS_RT = "nv154_gs_rt";
    // nv prefs: diagnostics + "sign in again" flag
    static final String K_OUT_R = "nv154_out_r", K_OUT_T = "nv154_out_t", K_OUT_C = "nv154_out_c", K_REAUTH = "nv154_reauth";

    static final String TOKEN_URL = "https://securetoken.googleapis.com/v1/token?key=";
    static final String SIGNUP_URL = "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=";

    static {
        try {
            Nv105T.p("acct154_line", "Last signed out: %1$s · %2$s", "Terakhir keluar akun: %1$s · %2$s",
                    "Dernière déconnexion : %1$s · %2$s", "Utolsó kijelentkezés: %1$s · %2$s",
                    "最後のサインアウト：%1$s · %2$s", "上次登出：%1$s · %2$s");
            Nv105T.p("acct154_r_switch", "switched account", "ganti akun", "changement de compte", "fiókváltás", "アカウント切り替え", "切換帳戶");
            Nv105T.p("acct154_r_adopt", "moved to a Google account", "pindah ke akun Google", "passage à un compte Google",
                    "átváltás Google-fiókra", "Google アカウントへ移行", "移至 Google 帳戶");
            Nv105T.p("acct154_r_guest", "continued as guest", "masuk sebagai tamu", "connexion en invité", "belépés vendégként",
                    "ゲストとして続行", "以訪客身分繼續");
            Nv105T.p("acct154_r_signout", "signed out by you", "keluar oleh kamu", "déconnexion par vous", "te jelentkeztél ki",
                    "あなたがサインアウト", "由你登出");
            Nv105T.p("acct154_r_lost", "Google session rejected by the server", "sesi Google ditolak server",
                    "session Google refusée par le serveur", "a szerver elutasította a Google-munkamenetet",
                    "サーバーが Google セッションを拒否", "伺服器拒絕了 Google 工作階段");
            Nv105T.p("acct154_r_stale", "session mismatch, sign in again", "sesi tidak cocok, perlu masuk ulang",
                    "session incohérente, reconnectez-vous", "eltérő munkamenet, lépj be újra",
                    "セッション不一致、再ログインが必要", "工作階段不符，需要重新登入");
            Nv105T.p("acct154_r_restored", "session lost, restored automatically", "sesi terputus, dipulihkan otomatis",
                    "session perdue, restaurée automatiquement", "megszakadt munkamenet, automatikusan helyreállítva",
                    "セッションが切れたため自動で復元", "工作階段中斷，已自動還原");
            Nv105T.p("acct154_reauth_d", "The Google session on this phone needs a refresh. Your data stays safe.",
                    "Sesi Google di HP ini perlu disegarkan. Data kamu tetap aman.",
                    "La session Google de ce téléphone doit être actualisée. Vos données restent en sécurité.",
                    "A telefon Google-munkamenetét frissíteni kell. Az adataid biztonságban maradnak.",
                    "このスマホの Google セッションを更新する必要があります。データはそのまま安全です。",
                    "這支手機的 Google 工作階段需要重新整理。你的資料仍然安全。");
            Nv105T.p("acct154_reauth_btn", "Sign in again with Google", "Masuk ulang dengan Google", "Se reconnecter avec Google",
                    "Újra belépés Google-lel", "Google で再ログイン", "使用 Google 重新登入");
            Nv105T.p("acct154_toast", "Google session needs a refresh: Settings › NovarioN account › Sign in again with Google",
                    "Sesi Google perlu disegarkan: Pengaturan › Akun NovarioN › Masuk ulang dengan Google",
                    "La session Google doit être actualisée : Paramètres › Compte NovarioN › Se reconnecter avec Google",
                    "A Google-munkamenetet frissíteni kell: Beállítások › NovarioN-fiók › Újra belépés Google-lel",
                    "Google セッションの更新が必要です：設定 › NovarioN アカウント › Google で再ログイン",
                    "Google 工作階段需要重新整理：設定 › NovarioN 帳戶 › 使用 Google 重新登入");
            Nv105T.p("acct154_back", "Back in your account ✓ Your data is still here", "Masuk kembali ke akunmu ✓ Data tetap ada",
                    "De retour dans votre compte ✓ Vos données sont toujours là", "Újra a fiókodban ✓ Az adataid megvannak",
                    "アカウントに戻りました ✓ データはそのままです", "已回到你的帳戶 ✓ 資料都還在");
            Nv105T.p("acct154_other", "This is a different Google account. Sign in with the same Google account as before (%1$s).",
                    "Ini akun Google lain. Masuk dengan akun Google yang sama seperti sebelumnya (%1$s).",
                    "C'est un autre compte Google. Connectez-vous avec le même compte Google qu'avant (%1$s).",
                    "Ez egy másik Google-fiók. Lépj be ugyanazzal a Google-fiókkal, mint korábban (%1$s).",
                    "別の Google アカウントです。以前と同じ Google アカウント（%1$s）でログインしてください。",
                    "這是另一個 Google 帳戶。請使用之前同一個 Google 帳戶（%1$s）登入。");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }

    static SharedPreferences fb() { return NvFb.p(); }
    static SharedPreferences nv() { return NvCtx.prefs(); }

    // ================================================================== auth (replaces NvFb.auth)
    static final ReentrantLock LOCK = new ReentrantLock();
    static volatile long nextTry;      // no network attempt before this (backoff after transient failures)
    static volatile int fails;         // consecutive transient failures
    static volatile boolean toasted;   // "sign in again" toast once per process

    static boolean fresh(String uid, String idt, long exp) {
        return uid != null && idt != null && System.currentTimeMillis() < exp - 120000L;
    }

    /** NvFb.auth(): current Firebase uid with a valid cached ID token (NvFb.token()), or null. Never throws. */
    public static String auth() {
        try {
            SharedPreferences p = fb();
            String uid0 = p.getString("uid", null);
            if (fresh(uid0, p.getString("idt", null), p.getLong("exp", 0L))) return uid0;
            boolean main = Looper.myLooper() == Looper.getMainLooper();
            boolean locked;
            try { locked = main ? LOCK.tryLock() : LOCK.tryLock(40, TimeUnit.SECONDS); } catch (InterruptedException e) { locked = false; }
            if (!locked) return null;
            try { return authLocked(main); } finally { LOCK.unlock(); }
        } catch (Throwable t) { Log.w(TAG, "auth " + t); return null; }
    }

    static String authLocked(boolean main) {
        SharedPreferences p = fb();
        String uid = p.getString("uid", null), idt = p.getString("idt", null), rt = p.getString("rt", null);
        long exp = p.getLong("exp", 0L);
        if (fresh(uid, idt, exp)) return uid;                     // another thread refreshed meanwhile
        if (main) return null;                                     // base auth() also failed on the main thread (no network there)
        long now = System.currentTimeMillis();
        if (now < nextTry) return null;
        Context c = NvCtx.ctx();
        String key = c == null ? null : Nv113Glink.apiKey(c);
        if (key == null) { Log.w(TAG, "no api key"); return null; }
        boolean google = isGoogle(uid);
        int cls = Nv154AcctPure.R_TRANSIENT;
        String err = "";
        if (uid != null && rt != null) {
            Resp r = post(TOKEN_URL + key, "grant_type=refresh_token&refresh_token=" + enc(rt), "application/x-www-form-urlencoded");
            JSONObject j = r == null ? null : r.json;
            boolean tok = j != null && j.has("id_token");
            cls = Nv154AcctPure.classify(r == null ? -1 : r.code, tok, msg(j));
            if (cls == Nv154AcctPure.R_OK) {
                String nu = j.optString("user_id", uid);
                String nrt = j.optString("refresh_token", rt);
                p.edit().putString("uid", nu).putString("idt", j.optString("id_token"))
                        .putString("rt", nrt).putLong("exp", System.currentTimeMillis() + secs(j.optString("expires_in", "3600")) * 1000L).apply();
                fails = 0; nextTry = 0;
                if (google) backup(nu, nrt);
                if (nv().getBoolean(K_REAUTH, false)) { nv().edit().remove(K_REAUTH).apply(); Log.i(TAG, "session works again"); }
                return nu;
            }
            err = r == null ? "net" : msg(j);
            Log.w(TAG, "refresh failed " + (r == null ? "net" : String.valueOf(r.code)) + " " + Nv154AcctPure.code(err) + " google=" + google);
        }
        int a = Nv154AcctPure.afterFail(uid != null, rt != null, google, cls);
        if (a == Nv154AcctPure.A_SIGNUP) return signUp(key);
        if (a == Nv154AcctPure.A_LOST) {
            lost(Nv154AcctPure.code(err));
            nextTry = System.currentTimeMillis() + 10 * 60000L;   // maybe misclassified: try the same token again later
            return null;
        }
        fails++;
        nextTry = System.currentTimeMillis() + Nv154AcctPure.backoffMs(fails);
        return null;
    }

    /** Anonymous account (fresh install / guest with a dead token): unchanged base behaviour. */
    static String signUp(String key) {
        Resp r = post(SIGNUP_URL + key, "{\"returnSecureToken\":true}", "application/json");
        JSONObject j = r == null ? null : r.json;
        if (j == null || !j.has("idToken")) { fails++; nextTry = System.currentTimeMillis() + Nv154AcctPure.backoffMs(fails); return null; }
        String nu = j.optString("localId");
        fb().edit().putString("uid", nu).putString("idt", j.optString("idToken")).putString("rt", j.optString("refreshToken"))
                .putLong("exp", System.currentTimeMillis() + secs(j.optString("expiresIn", "3600")) * 1000L).apply();
        fails = 0; nextTry = 0;
        Log.i(TAG, "anonymous account created");
        return nu;
    }

    static long secs(String s) { try { return Long.parseLong(s); } catch (Throwable t) { return 3600L; } }

    /** The session on this phone belongs to Google (never replaced by an anonymous signUp). */
    static boolean isGoogle(String uid) {
        try {
            SharedPreferences n = nv();
            Nv143AcPure.Claims c = Nv143Ac.current();
            boolean tg = c != null && uid != null && uid.equals(c.sub) && (c.google || (c.email != null && c.email.length() > 0));
            return Nv154AcctPure.googleSession(n.getString("nv113_gmail", null), n.getString(Nv143Ac.K_GUID, null),
                    fb().getString(K_GS_UID, null), uid, tg);
        } catch (Throwable t) { return true; }   // unsure -> never sign up over it
    }

    /** Google session really refused by the server: keep everything, ask once for a fresh Google sign-in. */
    static void lost(String code) {
        try {
            boolean first = !nv().getBoolean(K_REAUTH, false);
            nv().edit().putBoolean(K_REAUTH, true).apply();
            if (first) record(Nv154AcctPure.W_LOST, code);
            Log.w(TAG, "Google session lost (" + code + ") -> identity kept, sign in again offered");
            if (!toasted) {
                toasted = true;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    try { Toast.makeText(NvCtx.ctx(), t("acct154_toast"), Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {}
                }});
            }
        } catch (Throwable t) { Log.w(TAG, "lost " + t); }
    }

    public static boolean needReauth() { try { return nv().getBoolean(K_REAUTH, false); } catch (Throwable t) { return false; } }
    static void clearReauth() { try { nv().edit().remove(K_REAUTH).apply(); fails = 0; nextTry = 0; } catch (Throwable ignored) {} }

    // ================================================================== Google session backup
    static void backup(String uid, String rt) {
        try {
            if (uid == null || uid.length() == 0 || rt == null || rt.length() == 0) return;
            SharedPreferences p = fb();
            if (uid.equals(p.getString(K_GS_UID, null)) && rt.equals(p.getString(K_GS_RT, null))) return;
            p.edit().putString(K_GS_UID, uid).putString(K_GS_RT, rt).apply();
        } catch (Throwable ignored) {}
    }

    /** Backs up the current session (called right after a Google link / switch saved it). */
    static void backupCurrent() {
        try { backup(fb().getString("uid", null), fb().getString("rt", null)); } catch (Throwable ignored) {}
    }

    static void forgetBackup() { try { fb().edit().remove(K_GS_UID).remove(K_GS_RT).apply(); } catch (Throwable ignored) {} }

    static String backupUid() { try { return fb().getString(K_GS_UID, null); } catch (Throwable t) { return null; } }

    /** Nv143Ac.audit S_STALE: put the backed-up Google session back (uid + refresh token; next auth() refreshes). */
    static boolean restoreBackup() {
        try {
            SharedPreferences p = fb();
            String u = p.getString(K_GS_UID, null), r = p.getString(K_GS_RT, null);
            if (u == null || r == null) return false;
            p.edit().putString("uid", u).putString("rt", r).remove("idt").putLong("exp", 0L).apply();
            fails = 0; nextTry = 0;
            record(Nv154AcctPure.W_RESTORED, "");
            Log.w(TAG, "Firebase uid had changed -> Google session restored from backup");
            return true;
        } catch (Throwable t) { return false; }
    }

    // ================================================================== diagnostics
    /** Remember the last sign-out / session event (reason code + time). */
    static void record(String reason, String code) {
        try {
            nv().edit().putString(K_OUT_R, reason).putLong(K_OUT_T, System.currentTimeMillis())
                    .putString(K_OUT_C, code == null ? "" : code).apply();
            Log.i(TAG, "event " + reason + " " + (code == null ? "" : code));
        } catch (Throwable ignored) {}
    }

    /** From Nv143Ac.onAccountSwitch(ctx, reason): record only if a Google identity was really there. */
    static void onSwitch(String reason, String gmailBefore) {
        if (Nv154AcctPure.record(reason, gmailBefore)) record(reason, "");
    }

    /** 'Terakhir keluar akun: <alasan> · <waktu>' or null when nothing happened. */
    public static String diagLine() {
        try {
            SharedPreferences n = nv();
            String r = n.getString(K_OUT_R, null);
            long at = n.getLong(K_OUT_T, 0L);
            if (!Nv154AcctPure.showLine(r, at)) return null;
            String why = t("acct154_r_" + r);
            String c = n.getString(K_OUT_C, "");
            if (c != null && c.length() > 0 && !"net".equals(c)) why = why + " (" + c + ")";
            String when = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(at));
            return Nv105T.f("acct154_line", why, when);
        } catch (Throwable t) { return null; }
    }

    // ================================================================== http (error bodies kept, like Nv113Glink.post)
    static final class Resp { int code; JSONObject json; }

    static String enc(String s) { try { return URLEncoder.encode(s, "UTF-8"); } catch (Throwable t) { return s; } }

    static String msg(JSONObject j) {
        if (j == null) return "";
        JSONObject e = j.optJSONObject("error");
        if (e != null) return e.optString("message", "");
        return j.optString("error", "");   // securetoken may answer {"error":"..."} in old formats
    }

    static Resp post(String url, String body, String type) {
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(url).openConnection();
            h.setConnectTimeout(15000); h.setReadTimeout(20000);
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type", type + "; charset=utf-8");
            h.setRequestProperty("X-Android-Package", "com.NovarioN.app");
            OutputStream o = h.getOutputStream();
            try { o.write(body.getBytes("UTF-8")); } finally { o.close(); }
            Resp r = new Resp();
            r.code = h.getResponseCode();
            InputStream in = r.code >= 400 ? h.getErrorStream() : h.getInputStream();
            String s = "";
            if (in != null) {
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                byte[] buf = new byte[8192]; int n;
                while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
                in.close();
                s = b.toString("UTF-8");
            }
            r.json = s.trim().startsWith("{") ? new JSONObject(s) : new JSONObject();
            return r;
        } catch (Throwable t) { Log.w(TAG, "net " + Nv114.exName(t)); return null; }
        finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
    }
}
